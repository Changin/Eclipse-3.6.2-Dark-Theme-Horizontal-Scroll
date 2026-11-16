package eclip.darktheme;

import java.io.FileWriter;
import java.io.PrintWriter;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CLabel;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.ImageLoader;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.internal.win32.OS;
import org.eclipse.swt.internal.win32.RECT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

/**
 * Research probe (not shipped): how Windows draws the title of a group box (SWT Group) on a dark
 * panel with each visual style, and which text colour each style defines for it.
 * args: mode, report file. Images: research\textprobe-<mode>.png
 */
public class TextProbe {

	static PrintWriter log;
	static String dir;

	static final int BP_PUSHBUTTON = 1, BP_RADIOBUTTON = 2, BP_CHECKBOX = 3, BP_GROUPBOX = 4;
	static final int TMT_TEXTCOLOR = 3803, TMT_BORDERCOLOR = 3801, TMT_EDGEDKSHADOWCOLOR = 3825, TMT_FILLCOLOR = 3802;

	public static void main(String[] args) throws Exception {
		dir = new java.io.File(args[1]).getAbsoluteFile().getParent() + java.io.File.separator;
		log = new PrintWriter(new FileWriter(args[1], true));
		final String mode = args[0];
		log.println("=== mode=" + mode + " os.version=" + System.getProperty("os.version"));
		final Display d = new Display();
		String[] classes = { "Button", "DarkMode_Explorer::Button", "DarkMode_DarkTheme::Button", "DarkMode_CFD::Button" };
		int[] parts = { BP_PUSHBUTTON, BP_RADIOBUTTON, BP_CHECKBOX, BP_GROUPBOX };
		String[] partNames = { "push", "radio", "check", "group" };
		for (int i = 0; i < classes.length; i++) {
			int theme = OS.OpenThemeData(0, (classes[i] + "\0").toCharArray());
			StringBuffer sb = new StringBuffer(classes[i] + " theme=" + (theme != 0));
			if (theme != 0) {
				for (int p = 0; p < parts.length; p++) {
					sb.append(" ").append(partNames[p]).append(":");
					for (int state = 1; state <= 2; state++) {
						int[] c = new int[1];
						int hr = OS.GetThemeColor(theme, parts[p], state, TMT_TEXTCOLOR, c);
						sb.append(state == 1 ? "n=" : " d=").append(hr == 0 ? rgb(c[0]) : "none");
					}
				}
				OS.CloseThemeData(theme);
			}
			log.println(sb);
		}
		log.flush();

		final Color bg = new Color(d, 43, 43, 43), fg = new Color(d, 220, 220, 220), field = new Color(d, 56, 56, 56);
		final Shell s = new Shell(d, SWT.SHELL_TRIM);
		s.setText("TextProbe " + mode);
		s.setBackground(bg);
		s.setLayout(new GridLayout(2, true));
		String[] names = { "native (fg set)", "DarkMode_Explorer", "DarkMode_DarkTheme", "classic (no style)", "DarkMode_CFD", "disabled DarkTheme" };
		final Group[] groups = new Group[names.length];
		for (int i = 0; i < names.length; i++) {
			Group g = new Group(s, SWT.NONE);
			g.setText("Title " + i + ": " + names[i]);
			g.setLayout(new GridLayout(2, false));
			g.setBackground(bg);
			g.setForeground(fg);
			Label l = new Label(g, SWT.NONE);
			l.setText("Name:");
			l.setBackground(bg);
			l.setForeground(fg);
			Text t = new Text(g, SWT.BORDER);
			t.setText("value " + i);
			t.setBackground(field);
			t.setForeground(fg);
			t.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
			g.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, false));
			groups[i] = g;
		}
		set(groups[1].handle, "DarkMode_Explorer", null);
		set(groups[2].handle, "DarkMode_DarkTheme", null);
		set(groups[3].handle, "", "");
		set(groups[4].handle, "DarkMode_CFD", null);
		set(groups[5].handle, "DarkMode_DarkTheme", null);
		groups[5].setEnabled(false);

		// a CLabel whose owner resets its colour as the editor status fields do
		final CLabel status = new CLabel(s, SWT.SHADOW_NONE);
		status.setText("433 : 1   (CLabel, fg reset to COLOR_WIDGET_FOREGROUND)");
		status.setBackground(bg);
		status.setForeground(d.getSystemColor(SWT.COLOR_WIDGET_FOREGROUND));
		GridData sd = new GridData(SWT.FILL, SWT.CENTER, true, false);
		sd.horizontalSpan = 2;
		status.setLayoutData(sd);
		log.println("COLOR_WIDGET_FOREGROUND=" + d.getSystemColor(SWT.COLOR_WIDGET_FOREGROUND).getRGB()
				+ " COLOR_LIST_FOREGROUND=" + d.getSystemColor(SWT.COLOR_LIST_FOREGROUND).getRGB()
				+ " COLOR_WIDGET_BACKGROUND=" + d.getSystemColor(SWT.COLOR_WIDGET_BACKGROUND).getRGB()
				+ " default composite fg=" + s.getForeground().getRGB());

		s.setBounds(60, 60, 760, 420);
		s.open();
		d.timerExec(1500, new Runnable() {
			public void run() {
				Image img = capture(s, "textprobe-" + mode + ".png");
				if (img != null) {
					ImageData data = img.getImageData();
					RECT sr = new RECT();
					OS.GetWindowRect(s.handle, sr);
					for (int i = 0; i < groups.length; i++) {
						org.eclipse.swt.graphics.Point p = groups[i].toDisplay(0, 0);
						int x0 = p.x - sr.left, y0 = p.y - sr.top;
						GC gc = new GC(groups[i]);
						org.eclipse.swt.graphics.Point ext = gc.textExtent(groups[i].getText());
						gc.dispose();
						// title band: the first text-height rows, from x 4 to text width + 16
						log.println("group " + i + " at " + x0 + "," + y0 + " size " + groups[i].getSize() + " text " + ext
								+ " title band: " + band(data, x0 + 2, y0, ext.x + 20, ext.y)
								+ " | left frame line: " + band(data, x0, y0 + ext.y, 3, 30));
					}
					org.eclipse.swt.graphics.Point p = status.toDisplay(0, 0);
					log.println("status CLabel: " + band(data, p.x - sr.left, p.y - sr.top, status.getSize().x, status.getSize().y));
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

	static void set(int hwnd, String app, String list) {
		char[] a = (app + "\0").toCharArray();
		char[] l = list == null ? null : (list + "\0").toCharArray();
		int hr = OS.SetWindowTheme(hwnd, a, l);
		OS.RedrawWindow(hwnd, null, 0, OS.RDW_ERASE | OS.RDW_FRAME | OS.RDW_INVALIDATE | OS.RDW_ALLCHILDREN);
		log.println("SetWindowTheme " + app + "/" + list + " hr=" + hr);
	}

	/** Darkest and lightest pixel and the count of light (luma >= 128) pixels in a box. */
	static String band(ImageData data, int x, int y, int w, int h) {
		int min = 999, max = -1, light = 0, n = 0;
		RGB minC = null, maxC = null;
		java.util.Map counts = new java.util.HashMap();
		for (int yy = y; yy < y + h && yy < data.height; yy++) {
			for (int xx = x; xx < x + w && xx < data.width; xx++) {
				if (xx < 0 || yy < 0) {
					continue;
				}
				RGB c = data.palette.getRGB(data.getPixel(xx, yy));
				int l = (c.red * 299 + c.green * 587 + c.blue * 114) / 1000;
				n++;
				if (l >= 128) {
					light++;
				}
				if (l < min) {
					min = l;
					minC = c;
				}
				if (l > max) {
					max = l;
					maxC = c;
				}
				String k = c.red + "," + c.green + "," + c.blue;
				Integer old = (Integer) counts.get(k);
				counts.put(k, new Integer(old == null ? 1 : old.intValue() + 1));
			}
		}
		// the three most frequent colours
		StringBuffer top = new StringBuffer();
		for (int k = 0; k < 3; k++) {
			String best = null;
			int bc = 0;
			for (java.util.Iterator it = counts.entrySet().iterator(); it.hasNext();) {
				java.util.Map.Entry e = (java.util.Map.Entry) it.next();
				int v = ((Integer) e.getValue()).intValue();
				if (v > bc) {
					bc = v;
					best = (String) e.getKey();
				}
			}
			if (best == null) {
				break;
			}
			top.append(k > 0 ? "; " : "").append(best).append(" x").append(bc);
			counts.remove(best);
		}
		return "darkest " + minC + " lightest " + maxC + " light " + light + "/" + n + " top " + top;
	}

	static String rgb(int colorref) {
		return (colorref & 0xFF) + "," + ((colorref >> 8) & 0xFF) + "," + ((colorref >> 16) & 0xFF);
	}

	static Image capture(Shell s, String file) {
		try {
			RECT r = new RECT();
			OS.GetWindowRect(s.handle, r);
			int w = r.right - r.left, h = r.bottom - r.top;
			Display d = Display.getCurrent();
			Image img = new Image(d, w, h);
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
