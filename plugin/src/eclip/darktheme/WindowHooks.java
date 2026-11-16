package eclip.darktheme;

import java.util.HashMap;
import java.util.Map;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.internal.Callback;
import org.eclipse.swt.internal.win32.OS;
import org.eclipse.swt.internal.win32.RECT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.ToolBar;

/**
 * Windows only: a window procedure placed in front of the procedure of a few native
 * windows (window subclassing), for things SWT offers no hook for:
 * <ul>
 * <li>the text colour of the column titles of a table or tree: the header asks its
 * parent window how to draw each title (NM_CUSTOMDRAW notifications), and Windows
 * draws them black whatever the header style;</li>
 * <li>the 2-pixel frame that SWT itself paints around bordered panels and around trees
 * with columns, in the light colours of the Windows text box style, and the old sunken
 * frame of a calendar drawn without visual style (WM_NCPAINT); after it has been
 * painted, it is painted again in dark colours;</li>
 * <li>the moment a date field opens its drop-down calendar (DTN_DROPDOWN);</li>
 * <li>the text colour of tool bar buttons with text: like the column titles, a tool bar
 * asks its parent window (NM_CUSTOMDRAW), and draws the text black otherwise.</li>
 * </ul>
 * Every message goes on to the window's own procedure as before; only the replies
 * named above change. A window is released when its control is disposed or the
 * window is destroyed.
 *
 * <p>Uses SWT's internal win32 bindings (32-bit signatures). Callers must catch
 * Throwable: on another SWT port or a 64-bit SWT this class fails to link, and the
 * caller then simply stops using it.</p>
 */
final class WindowHooks {

	private static final int WM_NCDESTROY = 0x0082;
	/** DTN_FIRST2 (-753) - 1: a date field is about to show its drop-down calendar. */
	private static final int DTN_DROPDOWN = -754;
	/** COLORREF of the outer frame line of a dark table (the list view's own dark border). */
	static final int LIST_FRAME = 130 | (135 << 8) | (144 << 16);

	/** One window with the procedure in front. */
	static final class Hook {
		final int hwnd;
		final int oldProc;
		/** Header whose column titles are drawn in {@link #headerText} (0: none). */
		int header;
		int headerText;
		/** Control whose background fills the inner line of the frame (null: frame left alone). */
		Control frameOwner;
		/** COLORREF of the outer line of the frame, or -1 to keep the line SWT drew. */
		int frameLine = -1;
		/** COLORREF of the inner line, or -1 for the frame owner's background (only while dark). */
		int frameFill = -1;
		/** Date fields among the window's children get dark drop-down calendars (null: none). */
		DarkPickers pickers;
		/** Tool bars among the window's children whose button text is drawn light: Integer hwnd -> ToolBar (null: none). */
		Map toolBars;
		/** COLORREF of that text. */
		int toolBarText;

		Hook(int hwnd, int oldProc) {
			this.hwnd = hwnd;
			this.oldProc = oldProc;
		}
	}

	private final Callback callback;
	private final int address;
	private final Map hooks = new HashMap(); // Integer hwnd -> Hook

	WindowHooks() {
		callback = new Callback(this, "windowProc", 4); //$NON-NLS-1$
		address = callback.getAddress();
		if (address == 0) {
			callback.dispose();
			throw new IllegalStateException("no more callbacks"); //$NON-NLS-1$
		}
		// The callback is never disposed: a window that still points at it would crash.
	}

	/**
	 * Puts the procedure in front of window hwnd (once) and returns its record, or null
	 * when that is not possible. {@code windowOwner} is the control the window belongs
	 * to; when it is disposed, the window gets its own procedure back.
	 */
	Hook hook(Control windowOwner, final int hwnd) {
		if (hwnd == 0) {
			return null;
		}
		Integer key = new Integer(hwnd);
		Hook h = (Hook) hooks.get(key);
		if (h != null) {
			return h;
		}
		int old = OS.GetWindowLongPtr(hwnd, OS.GWLP_WNDPROC);
		if (old == 0 || old == address) {
			return null;
		}
		h = new Hook(hwnd, old);
		hooks.put(key, h);
		OS.SetWindowLongPtr(hwnd, OS.GWLP_WNDPROC, address);
		windowOwner.addListener(SWT.Dispose, new Listener() {
			public void handleEvent(Event e) {
				try {
					release(hwnd);
				} catch (Throwable t) {
					// the window is released at WM_NCDESTROY instead
				}
			}
		});
		return h;
	}

	/** Gives the window its own procedure back, unless someone else has hooked it since. */
	private void release(int hwnd) {
		Integer key = new Integer(hwnd);
		Hook h = (Hook) hooks.get(key);
		if (h == null) {
			return;
		}
		int current = OS.GetWindowLongPtr(hwnd, OS.GWLP_WNDPROC);
		if (current == address) {
			OS.SetWindowLongPtr(hwnd, OS.GWLP_WNDPROC, h.oldProc);
			hooks.remove(key);
		} else if (current == 0) {
			hooks.remove(key); // the window is gone
		}
		// otherwise another procedure sits in front of ours: keep passing messages on
		// until the window is destroyed (WM_NCDESTROY)
	}

	/**
	 * Light text for the buttons of a tool bar (Windows draws tool bar text black, whatever
	 * colour SWT sets): the tool bar's parent window answers its NM_CUSTOMDRAW questions.
	 * The tool bar is forgotten when it is disposed.
	 */
	void toolBarText(final ToolBar bar, int colorRef) {
		Composite parent = bar.getParent();
		int parentHwnd = OS.GetParent(bar.handle);
		if (parent == null || parentHwnd == 0) {
			return;
		}
		final Hook h = hook(parent, parentHwnd);
		if (h == null) {
			return;
		}
		if (h.toolBars == null) {
			h.toolBars = new HashMap();
		}
		final Integer key = new Integer(bar.handle);
		if (h.toolBars.containsKey(key)) {
			return;
		}
		h.toolBarText = colorRef;
		h.toolBars.put(key, bar);
		bar.addListener(SWT.Dispose, new Listener() {
			public void handleEvent(Event e) {
				h.toolBars.remove(key);
			}
		});
		bar.redraw();
	}

	/** The window procedure (called by Windows through the callback). */
	int windowProc(int hwnd, int msg, int wParam, int lParam) {
		Hook h = (Hook) hooks.get(new Integer(hwnd));
		if (h == null) {
			return OS.DefWindowProc(hwnd, msg, wParam, lParam);
		}
		ToolBar bar = null;
		if (msg == OS.WM_NOTIFY && lParam != 0 && (h.header != 0 || h.pickers != null || h.toolBars != null)) {
			try {
				int[] nm = new int[5]; // NMCUSTOMDRAW: hwndFrom, idFrom, code, dwDrawStage, hdc
				OS.MoveMemory(nm, lParam, 12);
				if (h.header != 0 && nm[0] == h.header && nm[2] == OS.NM_CUSTOMDRAW) {
					OS.MoveMemory(nm, lParam, 20);
					if (nm[3] == OS.CDDS_PREPAINT) {
						return OS.CDRF_NOTIFYITEMDRAW;
					}
					if (nm[3] == OS.CDDS_ITEMPREPAINT) {
						OS.SetTextColor(nm[4], h.headerText);
						return OS.CDRF_DODEFAULT;
					}
				} else if (h.pickers != null && nm[2] == DTN_DROPDOWN) {
					h.pickers.dropDown(nm[0]);
				} else if (h.toolBars != null && nm[2] == OS.NM_CUSTOMDRAW) {
					bar = (ToolBar) h.toolBars.get(new Integer(nm[0]));
				}
			} catch (Throwable t) {
				// fall through to the window's own procedure
			}
		} else if (msg == WM_NCDESTROY) {
			hooks.remove(new Integer(hwnd));
			if (OS.GetWindowLongPtr(hwnd, OS.GWLP_WNDPROC) == address) {
				OS.SetWindowLongPtr(hwnd, OS.GWLP_WNDPROC, h.oldProc);
			}
			return OS.CallWindowProc(h.oldProc, hwnd, msg, wParam, lParam);
		}
		int result = OS.CallWindowProc(h.oldProc, hwnd, msg, wParam, lParam);
		if (bar != null) {
			try {
				return toolBarDraw(h, bar, lParam, result);
			} catch (Throwable t) {
				return result; // the button keeps the text colour Windows chose
			}
		}
		if (msg == OS.WM_NCPAINT && h.frameOwner != null) {
			try {
				paintFrame(h);
			} catch (Throwable t) {
				// the light frame stays
			}
		}
		return result;
	}

	/** Item states with a highlight of their own (light in the Windows style): their dark text stays. */
	private static final int HIGHLIGHT_STATES = 0x0001 /* CDIS_SELECTED */ | 0x0002 /* CDIS_GRAYED */
			| 0x0004 /* CDIS_DISABLED */ | 0x0008 /* CDIS_CHECKED */ | 0x0040 /* CDIS_HOT */
			| 0x0080 /* CDIS_MARKED */ | 0x0100 /* CDIS_INDETERMINATE */;
	/** NMTBCUSTOMDRAW.clrText (32-bit layout: NMCUSTOMDRAW 48 bytes, then three handles). */
	private static final int TB_CLR_TEXT = 60;
	/** Tool bar custom draw reply: draw with the colours of the NMTBCUSTOMDRAW structure. */
	private static final int TBCDRF_USECDCOLORS = 0x00800000;

	/**
	 * The tool bar's NM_CUSTOMDRAW after its parent (SWT) answered: asks for each button and
	 * gives a button shown normally the light text colour. Hot, pressed, checked and
	 * disabled buttons keep Windows' colours (a light highlight with dark text, or grey).
	 * Only while the tool bar is dark.
	 */
	private static int toolBarDraw(Hook h, ToolBar bar, int lParam, int result) {
		if (bar.isDisposed() || (result & OS.CDRF_SKIPDEFAULT) != 0) {
			return result;
		}
		RGB bg = bar.getBackground().getRGB();
		if ((bg.red * 299 + bg.green * 587 + bg.blue * 114) / 1000 >= 128) {
			return result;
		}
		int[] nm = new int[11]; // ... dwDrawStage [3], hdc, rc (4), dwItemSpec, uItemState [10]
		OS.MoveMemory(nm, lParam, 44);
		if (nm[3] == OS.CDDS_PREPAINT) {
			return result | OS.CDRF_NOTIFYITEMDRAW;
		}
		if (nm[3] == OS.CDDS_ITEMPREPAINT && (nm[10] & HIGHLIGHT_STATES) == 0) {
			OS.MoveMemory(lParam + TB_CLR_TEXT, new int[] { h.toolBarText }, 4);
			return result | TBCDRF_USECDCOLORS;
		}
		return result;
	}

	/**
	 * Paints the 2-pixel frame of a bordered window again: the outer line in
	 * {@code frameLine} (when set) and the inner line, which SWT paints white, in
	 * {@code frameFill} or else the control's background, then only while that is dark.
	 */
	private static void paintFrame(Hook h) {
		Control owner = h.frameOwner;
		if (owner.isDisposed() || !OS.IsAppThemed()
				|| (OS.GetWindowLong(h.hwnd, OS.GWL_EXSTYLE) & OS.WS_EX_CLIENTEDGE) == 0) {
			return;
		}
		int fill = h.frameFill;
		if (fill == -1) {
			RGB bg = owner.getBackground().getRGB();
			if ((bg.red * 299 + bg.green * 587 + bg.blue * 114) / 1000 >= 128) {
				return;
			}
			fill = bg.red | (bg.green << 8) | (bg.blue << 16);
		}
		RECT r = new RECT();
		OS.GetWindowRect(h.hwnd, r);
		int w = r.right - r.left, ht = r.bottom - r.top;
		int edge = OS.GetSystemMetrics(OS.SM_CXEDGE);
		if (edge < 2 || w <= 2 * edge || ht <= 2 * edge) {
			return;
		}
		int hdc = OS.GetWindowDC(h.hwnd);
		if (hdc == 0) {
			return;
		}
		try {
			OS.ExcludeClipRect(hdc, edge, edge, w - edge, ht - edge);
			RECT all = new RECT();
			if (h.frameLine != -1) {
				OS.SetRect(all, 0, 0, w, ht);
				fill(hdc, all, h.frameLine);
			}
			OS.SetRect(all, 1, 1, w - 1, ht - 1);
			fill(hdc, all, fill);
		} finally {
			OS.ReleaseDC(h.hwnd, hdc);
		}
	}

	private static void fill(int hdc, RECT r, int colorRef) {
		int brush = OS.CreateSolidBrush(colorRef);
		if (brush != 0) {
			OS.FillRect(hdc, r, brush);
			OS.DeleteObject(brush);
		}
	}
}
