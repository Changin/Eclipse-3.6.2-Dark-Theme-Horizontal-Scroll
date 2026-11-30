package eclip.darktheme;

import java.lang.reflect.Field;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.internal.win32.OS;
import org.eclipse.swt.internal.win32.RECT;
import org.eclipse.swt.internal.win32.SCROLLINFO;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.Widget;

/**
 * Windows only (10 1809+ / 11): dark tables and trees beyond their rows (Problems,
 * Tasks, Properties, form pages, ...).
 * <ul>
 * <li>Column titles: the header gets the dark Windows list style ("DarkMode_ItemsView",
 * the column titles of File Explorer in dark mode). That style leaves the title text
 * black, so the text colour is set while the header draws each title (see
 * WindowHooks). Without that hook the header is left light, as it is readable.</li>
 * <li>Grid lines: Windows (tables) and SWT (trees) draw them in light grey, made for a
 * white background. After each paint they are drawn again at the same places in a
 * dark grey, but only while the background is dark.</li>
 * <li>Frames: SWT paints the 2-pixel frame of bordered panels (search boxes, bordered
 * text areas) and of trees with columns itself, with a white inner line. That frame
 * is painted again with the control's dark background as inner line; trees get the
 * same outer line as dark tables.</li>
 * </ul>
 *
 * <p>Uses SWT's internal win32 bindings (32-bit signatures). Callers must catch
 * Throwable: on another SWT port or a 64-bit SWT this class fails to link, and the
 * caller then simply stops using it.</p>
 */
final class DarkLists {

	private static final String MARK = "eclip.darktheme.darkLists"; //$NON-NLS-1$
	/** Data key: the extra parent window of a tree with columns has been dealt with. */
	private static final String PARENT_MARK = "eclip.darktheme.darkLists.parent"; //$NON-NLS-1$
	private static final String FRAME_MARK = "eclip.darktheme.darkFrame"; //$NON-NLS-1$
	private static final char[] HEADER_STYLE = "DarkMode_ItemsView\0".toCharArray(); //$NON-NLS-1$

	/** Null when the window procedure hook is not available: no header text colour, no frames. */
	private final WindowHooks hooks;
	/** Column titles and grid lines (-Declip.darktables=off). */
	private final boolean tables;
	/** Frames (-Declip.darkframes=off). */
	private boolean frames;
	private final Color grid;
	/** COLORREF of the column title text. */
	private final int headerText;

	private Field stateField;
	private int canvasFlag;

	DarkLists(Display display, WindowHooks hooks, boolean tables, boolean frames, RGB text) {
		this.hooks = hooks;
		this.tables = tables;
		this.frames = frames && hooks != null;
		this.headerText = text.red | (text.green << 8) | (text.blue << 16);
		final Color c = new Color(display, Palette.GRID);
		grid = c;
		display.disposeExec(new Runnable() {
			public void run() {
				c.dispose();
			}
		});
	}

	/** A table: dark column titles and grid lines (once). */
	void install(Table t) {
		if (!tables || t.getData(MARK) != null) {
			return;
		}
		t.setData(MARK, Boolean.TRUE);
		int header = OS.SendMessage(t.handle, OS.LVM_GETHEADER, 0, 0);
		if (header != 0 && hooks != null) {
			// The header of a list view reports to the list view itself.
			WindowHooks.Hook h = hooks.hook(t, t.handle);
			if (h != null) {
				h.header = header;
				h.headerText = headerText;
				setTheme(header, HEADER_STYLE);
			}
		}
		t.addListener(SWT.Paint, gridPainter);
		if (t.getLinesVisible()) {
			t.redraw();
		}
	}

	/**
	 * A tree: dark column titles, grid lines and frame. A tree only gets its header (and
	 * the extra parent window SWT puts around the tree and the header) with its first
	 * column, often after it was coloured, so this is tried again whenever it paints.
	 */
	void install(Tree t) {
		if ((tables || frames) && t.getData(MARK) == null) {
			t.setData(MARK, Boolean.TRUE);
			t.addListener(SWT.Paint, gridPainter);
			if (tables && t.getLinesVisible()) {
				t.redraw();
			}
		}
		hookTreeParent(t);
	}

	private void hookTreeParent(Tree t) {
		if (hooks == null || (!tables && !frames) || t.getData(PARENT_MARK) != null) {
			return;
		}
		Composite p = t.getParent();
		int parent = OS.GetParent(t.handle);
		if (parent == 0 || p == null || parent == p.handle) {
			return; // no columns yet
		}
		t.setData(PARENT_MARK, Boolean.TRUE);
		// The header of a tree reports to the extra parent window, which also has the frame.
		WindowHooks.Hook h = hooks.hook(t, parent);
		if (h == null) {
			return;
		}
		if (tables) {
			int header = child(parent, "SysHeader32"); //$NON-NLS-1$
			if (header != 0) {
				h.header = header;
				h.headerText = headerText;
				setTheme(header, HEADER_STYLE);
			}
		}
		if (frames) {
			h.frameOwner = t;
			h.frameLine = WindowHooks.LIST_FRAME;
			OS.RedrawWindow(parent, null, 0, OS.RDW_FRAME | OS.RDW_INVALIDATE);
		}
	}

	/**
	 * A bordered panel whose frame SWT paints itself (search boxes, bordered text areas,
	 * other bordered composites): the white inner line of its frame becomes its own
	 * background colour (once).
	 */
	void installFrame(Composite c) {
		if (!frames || c.getData(FRAME_MARK) != null
				|| (OS.GetWindowLong(c.handle, OS.GWL_EXSTYLE) & OS.WS_EX_CLIENTEDGE) == 0
				|| !paintsOwnFrame(c)) {
			return;
		}
		c.setData(FRAME_MARK, Boolean.TRUE);
		WindowHooks.Hook h = hooks.hook(c, c.handle);
		if (h != null) {
			h.frameOwner = c;
			OS.RedrawWindow(c.handle, null, 0, OS.RDW_FRAME | OS.RDW_INVALIDATE);
		}
	}

	/**
	 * True when SWT paints the control's frame itself: only its own drawn panels (state
	 * flag CANVAS); native controls such as tables draw their own, dark, frame.
	 */
	private boolean paintsOwnFrame(Control c) {
		try {
			if (stateField == null) {
				Field k = Widget.class.getDeclaredField("CANVAS"); //$NON-NLS-1$
				k.setAccessible(true);
				canvasFlag = k.getInt(null);
				Field f = Widget.class.getDeclaredField("state"); //$NON-NLS-1$
				f.setAccessible(true);
				stateField = f;
			}
			return (stateField.getInt(c) & canvasFlag) != 0;
		} catch (Throwable t) {
			frames = false; // another SWT version: leave the frames alone
			return false;
		}
	}

	/** SWT.Paint of tables and trees: the grid lines again, dark. */
	private final Listener gridPainter = new Listener() {
		public void handleEvent(Event e) {
			try {
				if (e.widget instanceof Tree) {
					Tree t = (Tree) e.widget;
					hookTreeParent(t);
					if (tables) {
						paintTreeLines(t, e.gc);
					}
				} else if (e.widget instanceof Table) {
					paintTableLines((Table) e.widget, e.gc);
				}
			} catch (Throwable x) {
				// a line problem must never break painting
			}
		}
	};

	/**
	 * Windows draws a table's grid lines at the bottom of every row (also below the last
	 * one) and at the right edge of every column, whose place the header knows.
	 */
	private void paintTableLines(Table t, GC gc) {
		if (!t.getLinesVisible() || !isDark(t.getBackground().getRGB())) {
			return;
		}
		RECT client = new RECT();
		OS.GetClientRect(t.handle, client);
		int h = t.getItemHeight();
		if (h <= 0 || client.right <= 0 || client.bottom <= 0) {
			return;
		}
		int top = t.getHeaderVisible() ? t.getHeaderHeight() : 0;
		gc.setForeground(grid);
		for (int y = top + h - 1; y < client.bottom; y += h) {
			gc.drawLine(0, y, client.right - 1, y);
		}
		int header = OS.SendMessage(t.handle, OS.LVM_GETHEADER, 0, 0);
		int n = header == 0 ? 0 : OS.SendMessage(header, OS.HDM_GETITEMCOUNT, 0, 0);
		if (n <= 0) {
			return;
		}
		SCROLLINFO info = new SCROLLINFO();
		info.cbSize = SCROLLINFO.sizeof;
		info.fMask = OS.SIF_POS;
		int scroll = OS.GetScrollInfo(t.handle, OS.SB_HORZ, info) ? info.nPos : 0;
		RECT r = new RECT();
		for (int i = 0; i < n; i++) {
			if (OS.SendMessage(header, OS.HDM_GETITEMRECT, i, r) != 0) {
				int x = r.right - scroll;
				if (x >= 0 && x < client.right) {
					gc.drawLine(x, top, x, client.bottom - 1);
				}
			}
		}
	}

	/**
	 * SWT draws a tree's grid lines at the bottom of every row (also below the last one)
	 * and at the right edge of every column, adding up the column widths in display order.
	 */
	private void paintTreeLines(Tree t, GC gc) {
		if (!t.getLinesVisible() || !isDark(t.getBackground().getRGB())) {
			return;
		}
		RECT client = new RECT();
		OS.GetClientRect(t.handle, client);
		int h = t.getItemHeight();
		if (h <= 0 || client.right <= 0 || client.bottom <= 0) {
			return;
		}
		gc.setForeground(grid);
		for (int y = h - 1; y < client.bottom; y += h) {
			gc.drawLine(0, y, client.right - 1, y);
		}
		if (t.getColumnCount() == 0) {
			return;
		}
		int[] order = t.getColumnOrder();
		int x = 0;
		for (int i = 0; i < order.length; i++) {
			x += t.getColumn(order[i]).getWidth();
			if (x - 1 >= client.right) {
				break;
			}
			if (x > 0) {
				gc.drawLine(x - 1, 0, x - 1, client.bottom - 1);
			}
		}
	}

	private static int child(int parent, String className) {
		char[] name = new char[64];
		for (int h = OS.GetWindow(parent, OS.GW_CHILD); h != 0; h = OS.GetWindow(h, OS.GW_HWNDNEXT)) {
			int n = OS.GetClassNameW(h, name, name.length);
			if (n > 0 && className.equalsIgnoreCase(new String(name, 0, n))) {
				return h;
			}
		}
		return 0;
	}

	private static void setTheme(int hwnd, char[] style) {
		OS.SetWindowTheme(hwnd, style, null);
		OS.InvalidateRect(hwnd, null, true);
	}

	private static boolean isDark(RGB rgb) {
		return (rgb.red * 299 + rgb.green * 587 + rgb.blue * 114) / 1000 < 128;
	}
}
