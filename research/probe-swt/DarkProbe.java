import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Map;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.PaletteData;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.internal.Callback;
import org.eclipse.swt.internal.win32.NMCUSTOMDRAW;
import org.eclipse.swt.internal.win32.NMHDR;
import org.eclipse.swt.internal.win32.OS;
import org.eclipse.swt.internal.win32.RECT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.DateTime;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Scale;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Slider;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeColumn;
import org.eclipse.swt.widgets.TreeItem;

/**
 * Research probe (not shipped): prototypes of the dark table header (header theme + light
 * text through the header's NM_CUSTOMDRAW, caught by subclassing its parent), dark grid
 * lines (painted over), a dark date picker (native rendering with inverted lightness),
 * a dark month calendar (no visual style + calendar colours), dark slider and push button.
 * args: mode (header theme: itemsview | darktheme), report file
 */
public class DarkProbe {

	static PrintWriter log;
	static Color bg, fg, field, grid;
	static Callback callback;
	static int callbackAddress;
	static final Map procs = new HashMap(); // Integer hwnd -> int[] { oldProc, headerHwnd }

	public static void main(String[] args) throws Exception {
		String mode = args[0];
		log = new PrintWriter(new FileWriter(args[1], true));
		log.println("=== mode=" + mode);
		Display d = new Display();
		bg = new Color(d, 43, 43, 43);
		fg = new Color(d, 220, 220, 220);
		field = new Color(d, 56, 56, 56);
		grid = new Color(d, 62, 62, 62);
		callback = new Callback(DarkProbe.class, "windowProc", 4);
		callbackAddress = callback.getAddress();
		final Shell s = new Shell(d, SWT.SHELL_TRIM);
		s.setText("DarkProbe " + mode);
		s.setBackground(bg);
		s.setLayout(new GridLayout(2, true));
		String headerTheme = "darktheme".equals(mode) ? "DarkMode_DarkTheme" : "DarkMode_ItemsView";

		final Table table = new Table(s, SWT.BORDER | SWT.FULL_SELECTION);
		table.setHeaderVisible(true);
		table.setLinesVisible(true);
		String[] cols = { "Description", "Resource", "Path" };
		for (int i = 0; i < cols.length; i++) {
			TableColumn c = new TableColumn(table, SWT.LEFT);
			c.setText(cols[i]);
			c.setWidth(i == 0 ? 120 : 80);
		}
		table.setSortColumn(table.getColumn(0));
		table.setSortDirection(SWT.UP);
		for (int r = 0; r < 4; r++) {
			new TableItem(table, SWT.NONE).setText(new String[] { "table row " + r, "res" + r, "/p" + r });
		}
		table.setSelection(1);
		table.setLayoutData(gd(150));
		final Tree tree = new Tree(s, SWT.BORDER | SWT.FULL_SELECTION);
		tree.setHeaderVisible(true);
		tree.setLinesVisible(true);
		for (int i = 0; i < cols.length; i++) {
			TreeColumn c = new TreeColumn(tree, SWT.LEFT);
			c.setText(cols[i]);
			c.setWidth(i == 0 ? 120 : 80);
		}
		TreeItem cat = new TreeItem(tree, SWT.NONE);
		cat.setText(new String[] { "Errors (2 items)", "", "" });
		for (int r = 0; r < 2; r++) {
			new TreeItem(cat, SWT.NONE).setText(new String[] { "tree row " + r, "res" + r, "/p" + r });
		}
		cat.setExpanded(true);
		tree.setLayoutData(gd(150));
		Control[] lists = { table, tree };
		for (int i = 0; i < lists.length; i++) {
			lists[i].setBackground(bg);
			lists[i].setForeground(fg);
		}
		theme(table.handle, "DarkMode_Explorer");
		int tableHeader = OS.SendMessage(table.handle, OS.LVM_GETHEADER, 0, 0);
		theme(tableHeader, headerTheme);
		subclass(table.handle, tableHeader);
		theme(tree.handle, "DarkMode_Explorer");
		int parent = OS.GetParent(tree.handle);
		int treeHeader = 0;
		for (int h = OS.GetWindow(parent, OS.GW_CHILD); h != 0; h = OS.GetWindow(h, OS.GW_HWNDNEXT)) {
			char[] name = new char[64];
			int n = OS.GetClassNameW(h, name, name.length);
			if ("SysHeader32".equalsIgnoreCase(new String(name, 0, n))) {
				treeHeader = h;
			}
		}
		theme(treeHeader, headerTheme);
		theme(parent, "DarkMode_Explorer");
		subclass(parent, treeHeader);
		final int th = tableHeader, trh = treeHeader;
		table.addListener(SWT.Paint, new Listener() {
			public void handleEvent(Event e) {
				Rectangle ca = table.getClientArea();
				int h = table.getItemHeight();
				int top = table.getHeaderVisible() ? table.getHeaderHeight() : 0;
				e.gc.setForeground(grid);
				for (int y = top + h - 1; y < ca.height; y += h) {
					e.gc.drawLine(0, y, ca.width, y);
				}
				RECT r = new RECT();
				int n = OS.SendMessage(th, OS.HDM_GETITEMCOUNT, 0, 0);
				for (int i = 0; i < n; i++) {
					if (OS.SendMessage(th, OS.HDM_GETITEMRECT, i, r) != 0) {
						e.gc.drawLine(r.right, top, r.right, ca.height);
					}
				}
			}
		});
		tree.addListener(SWT.Paint, new Listener() {
			public void handleEvent(Event e) {
				RECT cr = new RECT();
				OS.GetClientRect(tree.handle, cr);
				int h = tree.getItemHeight();
				e.gc.setForeground(grid);
				for (int y = h - 1; y < cr.bottom; y += h) {
					e.gc.drawLine(0, y, cr.right, y);
				}
				RECT r = new RECT();
				int n = OS.SendMessage(trh, OS.HDM_GETITEMCOUNT, 0, 0);
				for (int i = 0; i < n; i++) {
					if (OS.SendMessage(trh, OS.HDM_GETITEMRECT, i, r) != 0) {
						e.gc.drawLine(r.right - 1, 0, r.right - 1, cr.bottom);
					}
				}
			}
		});

		DateTime date = new DateTime(s, SWT.DATE | SWT.DROP_DOWN | SWT.BORDER);
		DateTime time = new DateTime(s, SWT.TIME | SWT.BORDER);
		DateTime medium = new DateTime(s, SWT.DATE | SWT.MEDIUM | SWT.BORDER);
		Scale scale = new Scale(s, SWT.HORIZONTAL);
		scale.setMaximum(10);
		scale.setSelection(3);
		scale.setBackground(bg);
		scale.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		Slider slider = new Slider(s, SWT.HORIZONTAL);
		slider.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		theme(slider.handle, "DarkMode_Explorer");
		Button push = new Button(s, SWT.PUSH);
		push.setText("Browse...");
		push.setBackground(bg);
		theme(push.handle, "DarkMode_DarkTheme");
		DateTime cal = new DateTime(s, SWT.CALENDAR | SWT.BORDER);
		Button disabledPush = new Button(s, SWT.PUSH);
		disabledPush.setText("Disabled");
		disabledPush.setEnabled(false);
		disabledPush.setBackground(bg);
		theme(disabledPush.handle, "DarkMode_DarkTheme");

		DateTime[] pickers = { date, time, medium };
		for (int i = 0; i < pickers.length; i++) {
			darkPicker(pickers[i]);
		}
		theme(cal.handle, "");
		int[] which = { 0, 1, 2, 3, 4, 5 }; // BACKGROUND TEXT TITLEBK TITLETEXT MONTHBK TRAILINGTEXT
		int[] colors = { ref(43, 43, 43), ref(220, 220, 220), ref(120, 160, 210), ref(20, 20, 20), ref(43, 43, 43), ref(130, 130, 130) };
		for (int i = 0; i < which.length; i++) {
			OS.SendMessage(cal.handle, 0x100A /* MCM_SETCOLOR */, which[i], colors[i]);
			OS.SendMessage(date.handle, 0x1006 /* DTM_SETMCCOLOR */, which[i], colors[i]);
		}
		s.setBounds(80, 80, 700, 640);
		s.open();
		s.layout(true, true);
		medium.setFocus();
		log.flush();
		d.timerExec(8000, new Runnable() {
			public void run() {
				s.dispose();
			}
		});
		while (!s.isDisposed()) {
			if (!d.readAndDispatch()) {
				d.sleep();
			}
		}
		log.close();
		d.dispose();
	}

	/** Date / time picker: paint its native rendering again with the lightness inverted. */
	static void darkPicker(final DateTime dt) {
		int ud = 0;
		for (int h = OS.GetWindow(dt.handle, OS.GW_CHILD); h != 0; h = OS.GetWindow(h, OS.GW_HWNDNEXT)) {
			char[] name = new char[64];
			int n = OS.GetClassNameW(h, name, name.length);
			String cls = new String(name, 0, n);
			log.println("picker child: " + cls);
			if ("msctls_updown32".equalsIgnoreCase(cls)) {
				ud = h;
				theme(h, "DarkMode_Explorer");
			}
		}
		final int upDown = ud;
		dt.addListener(SWT.Paint, new Listener() {
			public void handleEvent(Event e) {
				Rectangle ca = dt.getClientArea();
				int w = ca.width;
				if (upDown != 0 && OS.IsWindowVisible(upDown)) {
					RECT r = new RECT();
					OS.GetWindowRect(upDown, r);
					OS.MapWindowPoints(0, dt.handle, r, 2);
					w = Math.min(w, r.left);
				}
				if (w <= 0 || ca.height <= 0) {
					return;
				}
				Image img = new Image(dt.getDisplay(), w, ca.height);
				try {
					e.gc.copyArea(img, 0, 0);
					ImageData data = img.getImageData();
					invert(data);
					Image out = new Image(dt.getDisplay(), data);
					try {
						e.gc.drawImage(out, 0, 0);
					} finally {
						out.dispose();
					}
				} finally {
					img.dispose();
				}
			}
		});
	}

	static final Map cache = new HashMap();

	/** Lightness inverted into the dark range (white -> 56, black -> 220), hue and saturation kept. */
	static void invert(ImageData data) {
		PaletteData pal = data.palette;
		for (int y = 0; y < data.height; y++) {
			for (int x = 0; x < data.width; x++) {
				int p = data.getPixel(x, y);
				RGB c = pal.getRGB(p);
				Integer key = new Integer((c.red << 16) | (c.green << 8) | c.blue);
				RGB out = (RGB) cache.get(key);
				if (out == null) {
					float[] hsb = c.getHSB();
					// work in HSL lightness
					float r = c.red / 255f, g = c.green / 255f, b = c.blue / 255f;
					float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
					float l = (max + min) / 2f;
					float nl = 0.22f + (1f - l) * (0.863f - 0.22f);
					float sat = max == min ? 0f : (l > 0.5f ? (max - min) / (2f - max - min) : (max - min) / (max + min));
					out = hsl(hsb[0] / 360f, sat, nl);
					cache.put(key, out);
				}
				data.setPixel(x, y, pal.getPixel(out));
			}
		}
	}

	static RGB hsl(float h, float s, float l) {
		if (s == 0f) {
			int v = Math.round(l * 255f);
			return new RGB(v, v, v);
		}
		float q = l < 0.5f ? l * (1f + s) : l + s - l * s;
		float p = 2f * l - q;
		return new RGB(ch(p, q, h + 1f / 3f), ch(p, q, h), ch(p, q, h - 1f / 3f));
	}

	static int ch(float p, float q, float t) {
		if (t < 0f) t += 1f;
		if (t > 1f) t -= 1f;
		float v = t < 1f / 6f ? p + (q - p) * 6f * t : t < 0.5f ? q : t < 2f / 3f ? p + (q - p) * (2f / 3f - t) * 6f : p;
		return Math.max(0, Math.min(255, Math.round(v * 255f)));
	}

	static void subclass(int hwnd, int header) {
		if (hwnd == 0 || header == 0) {
			return;
		}
		int old = OS.GetWindowLongPtr(hwnd, OS.GWLP_WNDPROC);
		procs.put(new Integer(hwnd), new int[] { old, header });
		OS.SetWindowLongPtr(hwnd, OS.GWLP_WNDPROC, callbackAddress);
		OS.InvalidateRect(header, null, true);
	}

	/** Subclass window procedure: header text light, everything else to the original procedure. */
	static int windowProc(int hwnd, int msg, int wParam, int lParam) {
		int[] e = (int[]) procs.get(new Integer(hwnd));
		if (e == null) {
			return OS.DefWindowProc(hwnd, msg, wParam, lParam);
		}
		if (msg == OS.WM_NOTIFY) {
			NMHDR hdr = new NMHDR();
			OS.MoveMemory(hdr, lParam, NMHDR.sizeof);
			if (hdr.hwndFrom == e[1] && hdr.code == OS.NM_CUSTOMDRAW) {
				NMCUSTOMDRAW nm = new NMCUSTOMDRAW();
				OS.MoveMemory(nm, lParam, NMCUSTOMDRAW.sizeof);
				if (nm.dwDrawStage == OS.CDDS_PREPAINT) {
					return OS.CDRF_NOTIFYITEMDRAW;
				}
				if (nm.dwDrawStage == OS.CDDS_ITEMPREPAINT) {
					OS.SetTextColor(nm.hdc, ref(220, 220, 220));
					return OS.CDRF_DODEFAULT;
				}
			}
		}
		if (msg == 0x0082 /* WM_NCDESTROY */) {
			procs.remove(new Integer(hwnd));
			OS.SetWindowLongPtr(hwnd, OS.GWLP_WNDPROC, e[0]);
		}
		return OS.CallWindowProc(e[0], hwnd, msg, wParam, lParam);
	}

	static int ref(int r, int g, int b) {
		return r | (g << 8) | (b << 16);
	}

	static GridData gd(int h) {
		GridData g = new GridData(SWT.FILL, SWT.FILL, true, false);
		g.heightHint = h;
		return g;
	}

	static void theme(int hwnd, String name) {
		if (hwnd == 0) {
			return;
		}
		char[] sub = (name + "\0").toCharArray();
		OS.SetWindowTheme(hwnd, sub, name.length() == 0 ? sub : null);
		OS.RedrawWindow(hwnd, null, 0, OS.RDW_ERASE | OS.RDW_FRAME | OS.RDW_INVALIDATE | OS.RDW_ALLCHILDREN);
	}
}
