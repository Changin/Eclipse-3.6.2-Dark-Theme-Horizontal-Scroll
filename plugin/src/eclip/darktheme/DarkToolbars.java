package eclip.darktheme;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.internal.win32.OS;
import org.eclipse.swt.internal.win32.RECT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;

/**
 * Windows only: draws the drop-down arrow of tool bar buttons (the small triangle
 * right of an icon, e.g. New, Run, Debug, Back) light on dark tool bars.
 *
 * <p>The native tool bar draws that arrow in a fixed dark grey (40,40,40 on
 * Windows 11), which is the same as the dark background, and its hover highlight
 * of the arrow part is dark as well, so the arrow cannot be seen. Switching the
 * tool bar to the Windows dark tool bar style does not help: that style paints a
 * grey box without any arrow. So after the tool bar has painted itself, the arrow
 * of every enabled drop-down button is painted again on top, with the light arrow
 * image of the Windows dark style when this Windows has one, otherwise as a
 * triangle of the same size. Disabled buttons keep their native grey arrow, which
 * is readable. Nothing else of the tool bar is touched.</p>
 *
 * <p>Uses SWT's internal win32 bindings (32-bit signatures). Callers must catch
 * Throwable: on another SWT port or a 64-bit SWT this class fails to link, and the
 * caller then simply stops using it.</p>
 */
final class DarkToolbars implements Listener {

	private static final String MARK = "eclip.darktheme.toolbarArrows"; //$NON-NLS-1$
	/** Rectangle of a button's drop-down part (Windows Vista+): WM_USER + 103. */
	private static final int TB_GETITEMDROPDOWNRECT = 0x0400 + 103;
	private static final int TP_DROPDOWNBUTTONGLYPH = 7;
	private static final int TS_NORMAL = 1;
	private static final char[] DARK_TOOLBAR = "DarkMode::Toolbar\0".toCharArray(); //$NON-NLS-1$

	private final Color arrow;
	/** True when the dark style's arrow image really is light on this Windows. */
	private final boolean themeArrow;

	DarkToolbars(Display display, Color arrow) {
		this.arrow = arrow;
		this.themeArrow = themeArrowIsLight(display);
	}

	/** Starts painting the arrows of one tool bar (once). */
	void install(ToolBar t) {
		if (t.getData(MARK) != null) {
			return;
		}
		t.setData(MARK, Boolean.TRUE);
		t.addListener(SWT.Paint, this);
		t.redraw();
	}

	/** SWT.Paint: the native tool bar has just painted the area e.x/y/width/height. */
	public void handleEvent(Event e) {
		try {
			ToolBar t = (ToolBar) e.widget;
			RGB bg = t.getBackground().getRGB();
			if ((bg.red * 299 + bg.green * 587 + bg.blue * 114) / 1000 >= 128) {
				return; // light tool bar: the native arrow is readable
			}
			ToolItem[] items = t.getItems();
			Rectangle area = t.getClientArea();
			int theme = 0;
			try {
				for (int i = 0; i < items.length; i++) {
					ToolItem item = items[i];
					if ((item.getStyle() & SWT.DROP_DOWN) == 0 || !item.getEnabled()) {
						continue;
					}
					Rectangle b = item.getBounds();
					if (b.x < 0 || b.y < 0 || b.x + b.width > area.width || b.y + b.height > area.height) {
						continue; // cut off by a narrow tool bar: Windows hides such buttons
					}
					RECT r = new RECT();
					if (OS.SendMessage(t.handle, TB_GETITEMDROPDOWNRECT, i, r) == 0
							|| r.right <= r.left || r.bottom <= r.top) {
						continue;
					}
					if (r.right <= e.x || r.left >= e.x + e.width || r.bottom <= e.y || r.top >= e.y + e.height) {
						continue; // outside the painted area
					}
					if (themeArrow) {
						if (theme == 0) {
							theme = OS.OpenThemeData(t.handle, DARK_TOOLBAR);
						}
						if (theme != 0) {
							OS.DrawThemeBackground(theme, e.gc.handle, TP_DROPDOWNBUTTONGLYPH, TS_NORMAL, r, null);
							continue;
						}
					}
					drawTriangle(e.gc, r);
				}
			} finally {
				if (theme != 0) {
					OS.CloseThemeData(theme);
				}
			}
		} catch (Throwable x) {
			// an arrow problem must never break painting
		}
	}

	/** The Windows 11 arrow at 96 dpi: rows of 7, 5, 3 and 1 pixels, centred in r. */
	private void drawTriangle(GC gc, RECT r) {
		int h = 4, w = 2 * h - 1;
		int x = r.left + (r.right - r.left - w) / 2;
		int y = r.top + (r.bottom - r.top - h) / 2;
		gc.setForeground(arrow);
		for (int k = 0; k < h; k++) {
			gc.drawLine(x + k, y + k, x + w - 1 - k, y + k);
		}
	}

	/**
	 * Draws the dark style's arrow once on a dark square and looks at it: on
	 * Windows versions without that style the call falls back to the normal (dark)
	 * arrow, and the plain triangle is used instead.
	 */
	private static boolean themeArrowIsLight(Display display) {
		Image image = new Image(display, 15, 22);
		try {
			GC gc = new GC(image);
			int theme = 0;
			try {
				Color dark = new Color(display, Palette.PANEL);
				gc.setBackground(dark);
				gc.fillRectangle(0, 0, 15, 22);
				dark.dispose();
				theme = OS.OpenThemeData(0, DARK_TOOLBAR);
				if (theme == 0) {
					return false;
				}
				RECT r = new RECT();
				OS.SetRect(r, 0, 0, 15, 22);
				OS.DrawThemeBackground(theme, gc.handle, TP_DROPDOWNBUTTONGLYPH, TS_NORMAL, r, null);
			} finally {
				if (theme != 0) {
					OS.CloseThemeData(theme);
				}
				gc.dispose();
			}
			ImageData data = image.getImageData();
			for (int y = 0; y < data.height; y++) {
				for (int x = 0; x < data.width; x++) {
					RGB p = data.palette.getRGB(data.getPixel(x, y));
					if ((p.red * 299 + p.green * 587 + p.blue * 114) / 1000 >= 150) {
						return true;
					}
				}
			}
			return false;
		} finally {
			image.dispose();
		}
	}
}
