package eclip.darktheme;

import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.ArrayList;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CLabel;
import org.eclipse.swt.custom.LineStyleEvent;
import org.eclipse.swt.custom.LineStyleListener;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.ImageLoader;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.internal.win32.OS;
import org.eclipse.swt.internal.win32.RECT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;

/**
 * Research probe (not shipped): the real DarkText / DarkInputs / WindowHooks classes on a plain
 * SWT shell. Owners set black text after the theme coloured everything (at 600 ms) and once more
 * at 1800 ms, like a framework view that shows a statement or the status line that updates.
 * mode "off": the theme colours everything but DarkText is not used (the state before the fix).
 * Captures at 1200 ms and 2600 ms: research\fixprobe-<mode>-1.png / -2.png, measurements in the report.
 */
public class FixProbe {

	static PrintWriter log;
	static String dir;
	static String mode;
	static final ArrayList boxes = new ArrayList(); // Object[] {name, Control}

	static final String SQL = "SELECT USER_ID, USER_NM, DEPT_CD\n  FROM TB_USER\n WHERE USE_YN = 'Y'\n   AND DEPT_CD = #deptCd#\n ORDER BY USER_NM";
	static final String[] KEYWORDS = { "SELECT", "FROM", "WHERE", "AND", "ORDER", "BY" };

	public static void main(String[] args) throws Exception {
		dir = new java.io.File(args[1]).getAbsoluteFile().getParent() + java.io.File.separator;
		log = new PrintWriter(new FileWriter(args[1], true));
		mode = args[0];
		log.println("=== mode=" + mode);
		final Display d = new Display();
		final Color bg = new Color(d, 43, 43, 43), fg = new Color(d, 220, 220, 220), field = new Color(d, 56, 56, 56);
		final Color black = d.getSystemColor(SWT.COLOR_BLACK);
		final Color blue = new Color(d, 0, 0, 255), red = new Color(d, 128, 0, 0), green = new Color(d, 63, 127, 95);
		final Shell s = new Shell(d, SWT.SHELL_TRIM);
		s.setText("FixProbe " + mode);
		s.setBackground(bg);
		s.setLayout(new GridLayout(2, true));

		Group sql = new Group(s, SWT.NONE);
		sql.setText("SQL 문장정보");
		sql.setLayout(new GridLayout(1, false));
		sql.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		final StyledText styled = new StyledText(sql, SWT.BORDER | SWT.MULTI | SWT.READ_ONLY);
		styled.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, false));
		final StyledText own = new StyledText(sql, SWT.BORDER | SWT.MULTI | SWT.READ_ONLY);
		own.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, false));
		final StyledText lines = new StyledText(sql, SWT.BORDER | SWT.MULTI | SWT.READ_ONLY);
		lines.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, false));
		final Text plain = new Text(sql, SWT.BORDER | SWT.MULTI | SWT.READ_ONLY);
		plain.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, false));
		final Label note = new Label(sql, SWT.NONE);
		note.setText("label set black again by its owner");

		Group unit = new Group(s, SWT.NONE);
		unit.setText("단위테스트 입력값");
		unit.setLayout(new GridLayout(2, false));
		unit.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		new Label(unit, SWT.NONE).setText("서비스 ID:");
		Text svc = new Text(unit, SWT.BORDER);
		svc.setText("UserService.selectUserList");
		svc.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		new Label(unit, SWT.NONE).setText("부서 코드:");
		Text dept = new Text(unit, SWT.BORDER);
		dept.setText("D100");
		dept.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		final CLabel status = new CLabel(unit, SWT.SHADOW_NONE);
		status.setText("Writable   Smart Insert   433 : 1");
		GridData sd = new GridData(SWT.FILL, SWT.CENTER, true, false);
		sd.horizontalSpan = 2;
		status.setLayoutData(sd);
		Composite barHost = new Composite(unit, SWT.NONE);
		barHost.setLayout(new GridLayout(1, false));
		GridData bd = new GridData(SWT.FILL, SWT.CENTER, true, false);
		bd.horizontalSpan = 2;
		barHost.setLayoutData(bd);
		final ToolBar bar = new ToolBar(barHost, SWT.FLAT | SWT.RIGHT);
		ToolItem run = new ToolItem(bar, SWT.PUSH);
		run.setText("실행");
		ToolItem save = new ToolItem(bar, SWT.CHECK);
		save.setText("Java EE (checked)");
		save.setSelection(true);
		ToolItem close = new ToolItem(bar, SWT.PUSH);
		close.setText("닫기 (disabled)");
		close.setEnabled(false);
		ToolItem debug = new ToolItem(bar, SWT.PUSH);
		debug.setText("Debug");

		// the line-style text area: its owner colours each line (keywords blue, the rest black)
		lines.addLineStyleListener(new LineStyleListener() {
			public void lineGetStyle(LineStyleEvent e) {
				e.styles = sqlRanges(e.lineText, e.lineOffset, black, blue, red);
			}
		});
		// the "own" text area: its owner set the editor background and black text itself
		own.setBackground(new Color(d, 43, 43, 43));
		own.setForeground(black);

		// what DarkThemeStartup.colorize does, in the same order
		WindowHooks hooks = new WindowHooks();
		DarkInputs inputs = new DarkInputs(d, true);
		DarkText text = "off".equals(mode) ? null : new DarkText(d, fg.getRGB(), hooks, null);
		colorAll(s, bg, fg, field, inputs, text);

		final Runnable ownerUpdate = new Runnable() {
			public void run() {
				styled.setText(SQL);
				styled.setStyleRanges(sqlRanges(SQL, 0, black, blue, red));
				own.setText(SQL);
				lines.setText(SQL);
				plain.setText(SQL);
				plain.setForeground(black);
				note.setForeground(black);
				status.setForeground(d.getSystemColor(SWT.COLOR_WIDGET_FOREGROUND)); // as StatusLineContributionItem
				status.setText("Writable   Smart Insert   " + (System.currentTimeMillis() % 2 == 0 ? "433 : 1" : "433 : 2"));
			}
		};
		boxes.add(new Object[] { "group-sql-title", sql });
		boxes.add(new Object[] { "group-unit-title", unit });
		boxes.add(new Object[] { "sql-styled", styled });
		boxes.add(new Object[] { "sql-own", own });
		boxes.add(new Object[] { "sql-lines", lines });
		boxes.add(new Object[] { "sql-text", plain });
		boxes.add(new Object[] { "sql-label", note });
		boxes.add(new Object[] { "status-clabel", status });
		s.setBounds(40, 40, 900, 560);
		s.open();
		d.timerExec(600, ownerUpdate);
		d.timerExec(1200, new Runnable() {
			public void run() {
				measure(s, bar, "fixprobe-" + mode + "-1.png");
				ownerUpdate.run();
				d.timerExec(800, new Runnable() {
					public void run() {
						measure(s, bar, "fixprobe-" + mode + "-2.png");
						log.flush();
						s.dispose();
					}
				});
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

	static void colorAll(Control c, Color bg, Color fg, Color field, DarkInputs inputs, DarkText text) {
		if (c instanceof StyledText) {
			StyledText t = (StyledText) c;
			if (t.getBackground() != t.getBackground()) { // no own background (see DarkThemeStartup)
				c.setBackground(bg);
				c.setForeground(fg);
			}
			if (text != null) {
				text.install(t);
			}
		} else if (c instanceof Text) {
			c.setBackground(field);
			c.setForeground(fg);
			inputs.applyText((Text) c);
			if (text != null) {
				text.installNative(c);
			}
		} else if (c instanceof Group || c instanceof Label || c instanceof CLabel) {
			c.setBackground(bg);
			c.setForeground(fg);
			if (text != null) {
				if (c instanceof CLabel) {
					text.install((CLabel) c);
				} else if (c instanceof Label) {
					text.installNative(c);
				} else {
					inputs.applyGroup((Group) c);
				}
			}
		} else if (c instanceof ToolBar) {
			c.setBackground(bg);
			if (text != null) {
				text.install((ToolBar) c);
			}
		} else if (c instanceof Composite) {
			c.setBackground(bg);
		}
		if (c instanceof Composite) {
			Control[] kids = ((Composite) c).getChildren();
			for (int i = 0; i < kids.length; i++) {
				colorAll(kids[i], bg, fg, field, inputs, text);
			}
		}
	}

	/** Keywords blue, the quoted value dark red, the rest black, for a text starting at offset. */
	static StyleRange[] sqlRanges(String s, int offset, Color black, Color blue, Color red) {
		ArrayList l = new ArrayList();
		int i = 0;
		while (i < s.length()) {
			char ch = s.charAt(i);
			int j = i;
			if (Character.isLetter(ch)) {
				while (j < s.length() && (Character.isLetterOrDigit(s.charAt(j)) || s.charAt(j) == '_')) {
					j++;
				}
				String w = s.substring(i, j);
				boolean kw = false;
				for (int k = 0; k < KEYWORDS.length; k++) {
					kw |= KEYWORDS[k].equals(w);
				}
				StyleRange r = new StyleRange(offset + i, j - i, kw ? blue : black, null);
				if (kw) {
					r.fontStyle = SWT.BOLD;
				}
				l.add(r);
			} else if (ch == '\'') {
				j = s.indexOf('\'', i + 1);
				j = j < 0 ? s.length() : j + 1;
				l.add(new StyleRange(offset + i, j - i, red, null));
			} else {
				j = i + 1;
				if (!Character.isWhitespace(ch)) {
					l.add(new StyleRange(offset + i, 1, black, null));
				}
			}
			i = j;
		}
		return (StyleRange[]) l.toArray(new StyleRange[l.size()]);
	}

	static void measure(Shell s, ToolBar bar, String file) {
		Image img = capture(s, file);
		if (img == null) {
			return;
		}
		ImageData data = img.getImageData();
		RECT sr = new RECT();
		OS.GetWindowRect(s.handle, sr);
		log.println("-- " + file);
		for (int i = 0; i < boxes.size(); i++) {
			Object[] b = (Object[]) boxes.get(i);
			Control c = (Control) b[1];
			Point p = c.toDisplay(0, 0);
			Point z = c.getSize();
			int x = p.x - sr.left, y = p.y - sr.top, w = z.x, h = z.y;
			String name = (String) b[0];
			if (name.startsWith("group-")) {
				h = 16; // the title row
				x += 6;
				w = Math.min(w - 12, 160);
			} else {
				x += 3;
				y += 3;
				w -= 6;
				h -= 6;
			}
			log.println("  " + name + " fg=" + c.getForeground().getRGB() + " bg=" + c.getBackground().getRGB() + " : " + measureBox(data, x, y, w, h));
		}
		ToolItem[] items = bar.getItems();
		for (int k = 0; k < items.length; k++) {
			Rectangle r = items[k].getBounds();
			Point p = bar.toDisplay(r.x, r.y);
			log.println("  toolitem \"" + items[k].getText() + "\" : " + measureBox(data, p.x - sr.left + 2, p.y - sr.top + 2, r.width - 4, r.height - 4));
		}
		img.dispose();
		log.flush();
	}

	/** bg = most frequent colour, text = the colour farthest from it, and their WCAG contrast. */
	static String measureBox(ImageData data, int x, int y, int w, int h) {
		java.util.HashMap counts = new java.util.HashMap();
		for (int yy = Math.max(0, y); yy < Math.min(data.height, y + h); yy++) {
			for (int xx = Math.max(0, x); xx < Math.min(data.width, x + w); xx++) {
				RGB c = data.palette.getRGB(data.getPixel(xx, yy));
				Integer k = new Integer((c.red << 16) | (c.green << 8) | c.blue);
				Integer n = (Integer) counts.get(k);
				counts.put(k, new Integer(n == null ? 1 : n.intValue() + 1));
			}
		}
		int bgv = -1, bc = 0;
		for (java.util.Iterator it = counts.entrySet().iterator(); it.hasNext();) {
			java.util.Map.Entry e = (java.util.Map.Entry) it.next();
			if (((Integer) e.getValue()).intValue() > bc) {
				bc = ((Integer) e.getValue()).intValue();
				bgv = ((Integer) e.getKey()).intValue();
			}
		}
		if (bgv < 0) {
			return "empty";
		}
		RGB b = new RGB((bgv >> 16) & 255, (bgv >> 8) & 255, bgv & 255);
		// text: the most frequent colour among those at least 85% of the largest distance from bg
		int maxd = 0;
		for (java.util.Iterator it = counts.keySet().iterator(); it.hasNext();) {
			int v = ((Integer) it.next()).intValue();
			maxd = Math.max(maxd, dist(v, bgv));
		}
		int best = -1, bn = 0;
		for (java.util.Iterator it = counts.entrySet().iterator(); it.hasNext();) {
			java.util.Map.Entry e = (java.util.Map.Entry) it.next();
			int v = ((Integer) e.getKey()).intValue();
			if (dist(v, bgv) >= maxd * 85 / 100 && ((Integer) e.getValue()).intValue() > bn) {
				bn = ((Integer) e.getValue()).intValue();
				best = v;
			}
		}
		if (best < 0 || maxd < 12) {
			return "bg=" + b + " no text";
		}
		RGB t = new RGB((best >> 16) & 255, (best >> 8) & 255, best & 255);
		double cr = ReadableColors.contrast(ReadableColors.luminance(t), ReadableColors.luminance(b));
		return "bg=" + b.red + "," + b.green + "," + b.blue + " text=" + t.red + "," + t.green + "," + t.blue
				+ " contrast=" + Math.round(cr * 100) / 100.0;
	}

	static int dist(int a, int b) {
		return Math.max(Math.abs(((a >> 16) & 255) - ((b >> 16) & 255)),
				Math.max(Math.abs(((a >> 8) & 255) - ((b >> 8) & 255)), Math.abs((a & 255) - (b & 255))));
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
