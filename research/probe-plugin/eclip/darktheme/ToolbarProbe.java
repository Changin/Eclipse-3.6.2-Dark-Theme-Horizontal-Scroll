package eclip.darktheme;

import java.io.FileWriter;
import java.io.PrintWriter;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.ImageLoader;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.internal.Callback;
import org.eclipse.swt.internal.win32.OS;
import org.eclipse.swt.internal.win32.RECT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;

/**
 * Research probe (not shipped): text colour of tool bar buttons with text (e.g. the perspective
 * bar) on a dark panel. Row 0: as SWT draws it. Rows 1-3: the panel window answers the tool
 * bar's NM_CUSTOMDRAW: 1 = clrText only, 2 = clrText + TBCDRF_USECDCOLORS, 3 = SetTextColor on
 * the item DC. Each row: a normal item, a checked item, a disabled item.
 */
public class ToolbarProbe {

	static PrintWriter log;
	static String dir;
	static int[] oldProc = new int[4];
	static int[] panels = new int[4];
	static int[] bars = new int[4];
	static final int TBCDRF_USECDCOLORS = 0x00800000;

	public static int windowProc(int hwnd, int msg, int wParam, int lParam) {
		int row = -1;
		for (int i = 1; i < 4; i++) {
			if (panels[i] == hwnd) {
				row = i;
			}
		}
		if (row < 0) {
			return OS.DefWindowProc(hwnd, msg, wParam, lParam);
		}
		if (msg == OS.WM_NOTIFY && lParam != 0) {
			int[] nm = new int[5];
			OS.MoveMemory(nm, lParam, 20);
			if (nm[0] == bars[row] && nm[2] == OS.NM_CUSTOMDRAW) {
				int result = OS.CallWindowProc(oldProc[row], hwnd, msg, wParam, lParam);
				if (nm[3] == OS.CDDS_PREPAINT) {
					return result | OS.CDRF_NOTIFYITEMDRAW;
				}
				if (nm[3] == OS.CDDS_ITEMPREPAINT) {
					int light = 220 | (220 << 8) | (220 << 16);
					if (row == 3) {
						OS.SetTextColor(nm[4], light);
						return result;
					}
					// NMTBCUSTOMDRAW.clrText at offset 60, clrTextHighlight at 68
					OS.MoveMemory(lParam + 60, new int[] { light }, 4);
					OS.MoveMemory(lParam + 68, new int[] { light }, 4);
					return row == 2 ? (result | TBCDRF_USECDCOLORS) : result;
				}
				return result;
			}
		}
		return OS.CallWindowProc(oldProc[row], hwnd, msg, wParam, lParam);
	}

	public static void main(String[] args) throws Exception {
		dir = new java.io.File(args[1]).getAbsoluteFile().getParent() + java.io.File.separator;
		log = new PrintWriter(new FileWriter(args[1], true));
		log.println("=== mode=" + args[0]);
		final Display d = new Display();
		final Color bg = new Color(d, 43, 43, 43), fg = new Color(d, 220, 220, 220);
		final Shell s = new Shell(d, SWT.SHELL_TRIM);
		s.setText("ToolbarProbe");
		s.setBackground(bg);
		s.setLayout(new GridLayout(2, false));
		Callback cb = new Callback(ToolbarProbe.class, "windowProc", 4);
		int address = cb.getAddress();
		String[] names = { "as SWT draws it", "clrText", "clrText + USECDCOLORS", "SetTextColor" };
		final ToolBar[] tbs = new ToolBar[4];
		for (int i = 0; i < 4; i++) {
			Label l = new Label(s, SWT.NONE);
			l.setText(i + ": " + names[i]);
			l.setBackground(bg);
			l.setForeground(fg);
			Composite panel = new Composite(s, SWT.NONE);
			panel.setBackground(bg);
			panel.setLayout(new GridLayout(1, false));
			panel.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
			ToolBar tb = new ToolBar(panel, SWT.FLAT | SWT.RIGHT);
			tb.setBackground(bg);
			tb.setForeground(fg);
			ToolItem a = new ToolItem(tb, SWT.PUSH);
			a.setText("Java EE");
			ToolItem b = new ToolItem(tb, SWT.CHECK);
			b.setText("Java (checked)");
			b.setSelection(true);
			ToolItem c = new ToolItem(tb, SWT.PUSH);
			c.setText("Debug (disabled)");
			c.setEnabled(false);
			ToolItem e = new ToolItem(tb, SWT.PUSH);
			e.setText("Team");
			tbs[i] = tb;
			panels[i] = panel.handle;
			bars[i] = tb.handle;
			if (i > 0) {
				oldProc[i] = OS.GetWindowLongPtr(panel.handle, OS.GWLP_WNDPROC);
				OS.SetWindowLongPtr(panel.handle, OS.GWLP_WNDPROC, address);
			}
		}
		s.setBounds(60, 60, 640, 260);
		s.open();
		d.timerExec(1500, new Runnable() {
			public void run() {
				Image img = capture(s, "toolbarprobe.png");
				if (img != null) {
					ImageData data = img.getImageData();
					RECT sr = new RECT();
					OS.GetWindowRect(s.handle, sr);
					for (int i = 0; i < 4; i++) {
						ToolItem[] items = tbs[i].getItems();
						StringBuffer sb = new StringBuffer("row " + i + ":");
						for (int k = 0; k < items.length; k++) {
							Rectangle b = items[k].getBounds();
							org.eclipse.swt.graphics.Point p = tbs[i].toDisplay(b.x, b.y);
							sb.append(" [" + items[k].getText() + " " + band(data, p.x - sr.left, p.y - sr.top, b.width, b.height) + "]");
						}
						log.println(sb);
					}
					img.dispose();
				}
				log.flush();
				s.dispose();
			}
		});
		while (!s.isDisposed()) {
			if (!d.readAndDispatch()) {
				d.sleep();
			}
		}
		log.println("end");
		log.close();
		d.dispose();
	}

	/** Lightest pixel, and the number of pixels at least as light as 160 luma. */
	static String band(ImageData data, int x, int y, int w, int h) {
		int max = -1, light = 0, min = 999;
		RGB maxC = null, minC = null;
		for (int yy = y; yy < y + h && yy < data.height; yy++) {
			for (int xx = x; xx < x + w && xx < data.width; xx++) {
				RGB c = data.palette.getRGB(data.getPixel(xx, yy));
				int l = (c.red * 299 + c.green * 587 + c.blue * 114) / 1000;
				if (l >= 160) {
					light++;
				}
				if (l > max) {
					max = l;
					maxC = c;
				}
				if (l < min) {
					min = l;
					minC = c;
				}
			}
		}
		return "lightest " + maxC + " darkest " + minC + " light>=160: " + light;
	}

	static Image capture(Shell s, String file) {
		try {
			RECT r = new RECT();
			OS.GetWindowRect(s.handle, r);
			int w = r.right - r.left, h = r.bottom - r.top;
			Image img = new Image(Display.getCurrent(), w, h);
			GC gc = new GC(img);
			boolean ok = OS.PrintWindow(s.handle, gc.handle, 2);
			gc.dispose();
			ImageLoader loader = new ImageLoader();
			loader.data = new ImageData[] { img.getImageData() };
			loader.save(dir + file, SWT.IMAGE_PNG);
			log.println("captured " + file + " " + w + "x" + h + " ok=" + ok);
			return img;
		} catch (Throwable t) {
			log.println("capture failed " + file + ": " + t);
			return null;
		}
	}
}
