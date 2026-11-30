package eclip.darktheme;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Font;
import org.eclipse.swt.graphics.FontData;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.PaletteData;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.graphics.Region;
import org.eclipse.swt.internal.win32.OS;
import org.eclipse.swt.internal.win32.RECT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.DateTime;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;

/**
 * Windows only: dark date and time fields and calendars (SWT DateTime).
 * <ul>
 * <li>Date and time fields: Windows has no dark style for them and ignores the colours
 * SWT sets, so they are painted by Windows as usual and then drawn again with their
 * lightness turned around (white becomes the dark field colour, black the light text
 * colour; hues stay, so the selected part stays blue). Their text is drawn with grey
 * instead of ClearType smoothing, whose coloured edges would show as fringes once
 * turned around. Their up-down arrows get the dark arrow style.</li>
 * <li>Calendars: drawn without the visual style, which makes Windows use the calendar
 * colours (dark background, light days, blue title), set here. The drop-down calendar
 * of a date field gets the same when it opens.</li>
 * </ul>
 *
 * <p>Uses SWT's internal win32 bindings (32-bit signatures). Callers must catch
 * Throwable: on another SWT port or a 64-bit SWT this class fails to link, and the
 * caller then simply stops using it.</p>
 */
final class DarkPickers {

	private static final String MARK = "eclip.darktheme.darkPickers"; //$NON-NLS-1$
	private static final int DTM_SETMCCOLOR = 0x1006;
	private static final int DTM_GETMONTHCAL = 0x1008;
	private static final int MCM_SETCOLOR = 0x100A;
	private static final char[] CLASSIC = "\0".toCharArray(); //$NON-NLS-1$
	private static final char[] EXPLORER = "DarkMode_Explorer\0".toCharArray(); //$NON-NLS-1$
	private static final int MAX_CACHE = 4096;
	/** LOGFONT quality: grey smoothing (no ClearType colours). */
	private static final byte ANTIALIASED_QUALITY = 4;

	/**
	 * Calendar colours by MCSC_ index: background, text, title background, title text, month background,
	 * other months' days. The title colours also mark the selected day.
	 */
	private static final int[] CALENDAR_COLORS = { ref(Palette.PANEL), ref(Palette.TEXT), ref(Palette.SELECTION),
			ref(Palette.TEXT), ref(Palette.PANEL), ref(Palette.HINT) };

	/** Lightness range of an inverted field: white becomes the field colour, black the text colour. */
	private static final float DARKEST = Palette.lightness(Palette.FIELD), LIGHTEST = Palette.lightness(Palette.TEXT);

	/** Null when the window procedure hook is not available: the drop-down calendar stays light. */
	private final WindowHooks hooks;
	/** Dark frames wanted (not switched off with -Declip.darkframes=off). */
	private final boolean frames;
	private final Map inverted = new HashMap(); // Integer rgb -> Integer rgb
	/** Fonts of fields, again with grey instead of ClearType smoothing (FontData -> Font). */
	private final Map grayFonts = new HashMap();

	DarkPickers(Display display, WindowHooks hooks, boolean frames) {
		this.hooks = hooks;
		this.frames = frames;
		display.disposeExec(new Runnable() {
			public void run() {
				for (Iterator it = grayFonts.values().iterator(); it.hasNext();) {
					((Font) it.next()).dispose();
				}
				grayFonts.clear();
			}
		});
	}

	/** A date / time field or a calendar (once). */
	void install(DateTime dt) {
		if (dt.getData(MARK) != null) {
			return;
		}
		dt.setData(MARK, Boolean.TRUE);
		if ((dt.getStyle() & SWT.CALENDAR) != 0) {
			darkCalendar(dt.handle);
			if (frames && hooks != null && (OS.GetWindowLong(dt.handle, OS.GWL_EXSTYLE) & OS.WS_EX_CLIENTEDGE) != 0) {
				// without its style the bordered calendar has the old sunken frame with white edges
				WindowHooks.Hook h = hooks.hook(dt, dt.handle);
				if (h != null) {
					h.frameOwner = dt;
					h.frameLine = WindowHooks.LIST_FRAME;
					h.frameFill = CALENDAR_COLORS[0];
					OS.RedrawWindow(dt.handle, null, 0, OS.RDW_FRAME | OS.RDW_INVALIDATE);
				}
			}
			return;
		}
		char[] name = new char[32];
		for (int h = OS.GetWindow(dt.handle, OS.GW_CHILD); h != 0; h = OS.GetWindow(h, OS.GW_HWNDNEXT)) {
			int n = OS.GetClassNameW(h, name, name.length);
			if (n > 0 && "msctls_updown32".equalsIgnoreCase(new String(name, 0, n))) { //$NON-NLS-1$
				OS.SetWindowTheme(h, EXPLORER, null);
				OS.InvalidateRect(h, null, true);
			}
		}
		// colours of the drop-down calendar (used once its visual style is off, see dropDown)
		for (int i = 0; i < CALENDAR_COLORS.length; i++) {
			OS.SendMessage(dt.handle, DTM_SETMCCOLOR, i, CALENDAR_COLORS[i]);
		}
		grayText(dt);
		dt.addListener(SWT.Paint, inverter);
		dt.redraw();
		if (hooks != null && (dt.getStyle() & SWT.DROP_DOWN) != 0) {
			// a date field reports the opening of its calendar to its parent window
			Composite p = dt.getParent();
			if (p != null && OS.GetParent(dt.handle) == p.handle) {
				WindowHooks.Hook h = hooks.hook(p, p.handle);
				if (h != null) {
					h.pickers = this;
				}
			}
		}
	}

	/**
	 * ClearType draws black text on white with coloured edges (one side orange, the other
	 * blue); with the lightness turned around those edges would show as coloured fringes
	 * on light text. The field gets the same font with grey smoothing instead.
	 */
	private void grayText(DateTime dt) {
		Font font = dt.getFont();
		FontData[] original = font.getFontData();
		if (original.length == 0 || original[0].data == null || original[0].data.lfQuality == ANTIALIASED_QUALITY) {
			return;
		}
		Font gray = (Font) grayFonts.get(original[0]);
		if (gray == null) {
			FontData[] changed = font.getFontData(); // copies: the original stays the key
			changed[0].data.lfQuality = ANTIALIASED_QUALITY;
			gray = new Font(dt.getDisplay(), changed[0]);
			grayFonts.put(original[0], gray);
		}
		dt.setFont(gray);
	}

	/** DTN_DROPDOWN: the date field dtp is about to show its calendar. */
	void dropDown(int dtp) {
		int mc = OS.SendMessage(dtp, DTM_GETMONTHCAL, 0, 0);
		if (mc == 0) {
			return;
		}
		darkCalendar(mc);
		fitPopup(mc);
	}

	/** Calendar without visual style, so that Windows uses the dark calendar colours. */
	private static void darkCalendar(int hwnd) {
		OS.SetWindowTheme(hwnd, CLASSIC, CLASSIC);
		for (int i = 0; i < CALENDAR_COLORS.length; i++) {
			OS.SendMessage(hwnd, MCM_SETCOLOR, i, CALENDAR_COLORS[i]);
		}
		OS.InvalidateRect(hwnd, null, true);
	}

	/**
	 * The drop-down window was made for the styled calendar; without the style the
	 * calendar needs another size, so the calendar and its drop-down window get it.
	 */
	private static void fitPopup(int mc) {
		RECT need = new RECT();
		if (OS.SendMessage(mc, OS.MCM_GETMINREQRECT, 0, need) == 0) {
			return;
		}
		int w = need.right - need.left, h = need.bottom - need.top;
		RECT cur = new RECT();
		OS.GetWindowRect(mc, cur);
		int cw = cur.right - cur.left, ch = cur.bottom - cur.top;
		if (w <= 0 || h <= 0 || (w == cw && h == ch)) {
			return;
		}
		int flags = OS.SWP_NOMOVE | OS.SWP_NOZORDER | OS.SWP_NOACTIVATE;
		int popup = OS.GetParent(mc);
		if (popup != 0) {
			RECT pr = new RECT();
			OS.GetWindowRect(popup, pr);
			int extraW = (pr.right - pr.left) - cw, extraH = (pr.bottom - pr.top) - ch;
			if (extraW >= 0 && extraH >= 0 && extraW < 40 && extraH < 40) {
				OS.SetWindowPos(popup, 0, 0, 0, w + extraW, h + extraH, flags);
			}
		}
		OS.SetWindowPos(mc, 0, 0, 0, w, h, flags);
	}

	/** SWT.Paint of date / time fields: Windows has drawn the field light; draw it again inverted. */
	private final Listener inverter = new Listener() {
		public void handleEvent(Event e) {
			try {
				invert((DateTime) e.widget, e.gc);
			} catch (Throwable t) {
				// a field problem must never break painting
			}
		}
	};

	private void invert(DateTime dt, GC gc) {
		Rectangle area = dt.getClientArea();
		int w = area.width, h = area.height;
		if (w <= 0 || h <= 0) {
			return;
		}
		Display display = dt.getDisplay();
		Region clip = new Region(display);
		Image copy = new Image(display, w, h);
		try {
			// Not the up-down arrows: a window of their own, with their own dark style. (The
			// paint stays limited to what was just painted, the rest is inverted already: SWT
			// keeps that area as the device context's meta region, under this clipping.)
			clip.add(0, 0, w, h);
			char[] name = new char[32];
			for (int c = OS.GetWindow(dt.handle, OS.GW_CHILD); c != 0; c = OS.GetWindow(c, OS.GW_HWNDNEXT)) {
				int n = OS.GetClassNameW(c, name, name.length);
				if (n > 0 && OS.IsWindowVisible(c) && "msctls_updown32".equalsIgnoreCase(new String(name, 0, n))) { //$NON-NLS-1$
					RECT r = new RECT();
					OS.GetWindowRect(c, r);
					OS.MapWindowPoints(0, dt.handle, r, 2);
					clip.subtract(new Rectangle(r.left, r.top, r.right - r.left, r.bottom - r.top));
				}
			}
			gc.copyArea(copy, 0, 0);
			ImageData data = copy.getImageData();
			invert(data);
			Image out = new Image(display, data);
			try {
				gc.setClipping(clip);
				gc.drawImage(out, 0, 0);
			} finally {
				out.dispose();
			}
		} finally {
			copy.dispose();
			clip.dispose();
		}
	}

	private void invert(ImageData data) {
		PaletteData palette = data.palette;
		int[] row = new int[data.width];
		for (int y = 0; y < data.height; y++) {
			data.getPixels(0, y, data.width, row, 0);
			for (int x = 0; x < row.length; x++) {
				RGB c = palette.getRGB(row[x]);
				row[x] = palette.getPixel(inverted(c));
			}
			data.setPixels(0, y, data.width, row, 0);
		}
	}

	/** The colour with its lightness turned around into the dark field range; hue and saturation kept. */
	private RGB inverted(RGB c) {
		Integer key = new Integer((c.red << 16) | (c.green << 8) | c.blue);
		Integer cached = (Integer) inverted.get(key);
		if (cached != null) {
			int v = cached.intValue();
			return new RGB((v >> 16) & 0xFF, (v >> 8) & 0xFF, v & 0xFF);
		}
		float r = c.red / 255f, g = c.green / 255f, b = c.blue / 255f;
		float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
		float l = (max + min) / 2f, d = max - min;
		float s = 0f, hue = 0f;
		if (d > 0f) {
			s = l > 0.5f ? d / (2f - max - min) : d / (max + min);
			if (max == r) {
				hue = (g - b) / d + (g < b ? 6f : 0f);
			} else if (max == g) {
				hue = (b - r) / d + 2f;
			} else {
				hue = (r - g) / d + 4f;
			}
			hue /= 6f;
		}
		RGB out = hsl(hue, s, DARKEST + (1f - l) * (LIGHTEST - DARKEST));
		if (inverted.size() >= MAX_CACHE) {
			inverted.clear();
		}
		inverted.put(key, new Integer((out.red << 16) | (out.green << 8) | out.blue));
		return out;
	}

	private static RGB hsl(float h, float s, float l) {
		if (s == 0f) {
			int v = Math.round(l * 255f);
			return new RGB(v, v, v);
		}
		float q = l < 0.5f ? l * (1f + s) : l + s - l * s;
		float p = 2f * l - q;
		return new RGB(channel(p, q, h + 1f / 3f), channel(p, q, h), channel(p, q, h - 1f / 3f));
	}

	private static int channel(float p, float q, float t) {
		if (t < 0f) {
			t += 1f;
		}
		if (t > 1f) {
			t -= 1f;
		}
		float v;
		if (t < 1f / 6f) {
			v = p + (q - p) * 6f * t;
		} else if (t < 0.5f) {
			v = q;
		} else if (t < 2f / 3f) {
			v = p + (q - p) * (2f / 3f - t) * 6f;
		} else {
			v = p;
		}
		return Math.max(0, Math.min(255, Math.round(v * 255f)));
	}

	private static int ref(int r, int g, int b) {
		return r | (g << 8) | (b << 16);
	}

	private static int ref(RGB c) {
		return ref(c.red, c.green, c.blue);
	}
}
