import java.io.FileWriter;
import java.io.PrintWriter;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.internal.win32.OS;
import org.eclipse.swt.internal.win32.RECT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

/**
 * Research probe (not shipped): input fields skinned the way the dark theme does it.
 * Skin events come just before the first layout (Composite.updateLayout runs them), so
 * the fields are still 0 pixels wide at that point.
 * args: mode, report file. Modes:
 *   none      : untouched
 *   colors    : field colours only
 *   cfd       : colours + DarkMode_CFD at skin time (as the plugin did), multi-line text
 *               DarkMode_Explorer
 *   cfd-sel   : cfd, then the editable combo's caret moved to 0 right after the theme
 *   cfd-defer : cfd, but an editable combo still 0 wide gets its theme at its first real size
 *   cfd-multi : cfd-defer, multi-line text DarkMode_CFD as well
 *   hint      : cfd-defer + hint text (cue banner) painted over in a readable grey
 */
public class InputProbe {

	static String mode;
	static Color bg, field, fg, hintColor;
	static PrintWriter log;
	static Combo[] combos;

	public static void main(String[] args) throws Exception {
		mode = args[0];
		log = new PrintWriter(new FileWriter(args[1], true));
		log.println("=== mode=" + mode);
		final Display d = new Display();
		bg = new Color(d, 43, 43, 43);
		field = new Color(d, 56, 56, 56);
		fg = new Color(d, 220, 220, 220);
		hintColor = new Color(d, 160, 160, 160);
		final Shell s = new Shell(d, SWT.SHELL_TRIM);
		s.setText("InputProbe " + mode);
		s.setBackground(bg);
		s.setLayout(new GridLayout(1, false));
		d.addListener(SWT.Skin, new Listener() {
			public void handleEvent(Event e) {
				if (e.widget instanceof Control) {
					skin((Control) e.widget);
				}
			}
		});
		s.setBounds(100, 100, 320, 470);
		s.open();
		Combo editable = combo(s, SWT.DROP_DOWN, "editable combo");
		Combo longText = combo(s, SWT.DROP_DOWN, "editable combo with a text that is much longer than the field");
		Combo readOnly = combo(s, SWT.READ_ONLY, "read-only combo");
		combos = new Combo[] { editable, longText, readOnly };
		Text bordered = new Text(s, SWT.SINGLE | SWT.BORDER);
		bordered.setText("bordered text box");
		bordered.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		Text search = new Text(s, SWT.SINGLE | SWT.BORDER | SWT.SEARCH | SWT.ICON_CANCEL);
		search.setMessage("Find");
		search.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		Composite host = new Composite(s, SWT.BORDER);
		GridLayout hl = new GridLayout(2, false);
		hl.marginHeight = 0;
		hl.marginWidth = 0;
		host.setLayout(hl);
		host.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		Text hint = new Text(host, SWT.SINGLE);
		hint.setMessage("type filter text");
		hint.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		new Label(host, SWT.NONE).setText("x");
		Text multi = new Text(s, SWT.MULTI | SWT.BORDER | SWT.V_SCROLL | SWT.H_SCROLL);
		StringBuffer sb = new StringBuffer();
		for (int i = 1; i <= 12; i++) {
			sb.append("multi-line text box, line ").append(i).append(" with some more words").append('\n');
		}
		multi.setText(sb.toString());
		GridData md = new GridData(SWT.FILL, SWT.TOP, true, false);
		md.heightHint = 70;
		multi.setLayoutData(md);
		Text focused = new Text(s, SWT.SINGLE | SWT.BORDER);
		focused.setMessage("hint of the focused box (hidden while focused)");
		focused.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		s.layout(true, true);
		focused.setFocus();
		report("after layout");
		d.timerExec(1500, new Runnable() {
			public void run() {
				report("t+1.5s");
				log.flush();
			}
		});
		d.timerExec(6000, new Runnable() {
			public void run() {
				s.dispose();
			}
		});
		while (!s.isDisposed()) {
			if (!d.readAndDispatch()) {
				d.sleep();
			}
		}
		d.dispose();
		log.close();
	}

	static Combo combo(Composite parent, int style, String text) {
		Combo c = new Combo(parent, style);
		c.setItems(new String[] { text, "second item" });
		c.select(0);
		c.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		return c;
	}

	static void report(String when) {
		StringBuffer sb = new StringBuffer(when);
		for (int i = 0; i < combos.length; i++) {
			sb.append(" | combo").append(i).append(" w=").append(combos[i].getSize().x)
					.append(" first=").append(firstVisible(combos[i])).append(" sel=").append(combos[i].getSelection());
		}
		log.println(sb.toString());
	}

	/** Index of the first character shown at the left of the combo's edit field (-2: no edit). */
	static int firstVisible(Combo c) {
		int edit = OS.GetWindow(c.handle, OS.GW_CHILD);
		if (edit == 0) {
			return -2;
		}
		RECT r = new RECT();
		OS.GetClientRect(edit, r);
		int res = OS.SendMessage(edit, 0x00D7 /* EM_CHARFROMPOS */, 0, OS.MAKELPARAM(1, (r.bottom - r.top) / 2));
		return (short) (res & 0xFFFF);
	}

	static void theme(Control c, String name) {
		OS.SetWindowTheme(c.handle, (name + "\0").toCharArray(), null);
		OS.RedrawWindow(c.handle, null, 0, OS.RDW_ERASE | OS.RDW_FRAME | OS.RDW_INVALIDATE | OS.RDW_ALLCHILDREN);
	}

	static void skin(Control c) {
		if ("none".equals(mode) || c instanceof Shell) {
			return;
		}
		if (!(c instanceof Text) && !(c instanceof Combo)) {
			c.setBackground(c.getParent() != null && (c.getParent().getStyle() & SWT.BORDER) != 0 ? field : bg);
			c.setForeground(fg);
			return;
		}
		c.setBackground(field);
		c.setForeground(fg);
		if ("colors".equals(mode)) {
			return;
		}
		boolean defer = !"cfd".equals(mode) && !"cfd-sel".equals(mode);
		if (c instanceof Combo) {
			Combo combo = (Combo) c;
			boolean editable = (c.getStyle() & SWT.READ_ONLY) == 0;
			log.println("skin combo w=" + c.getSize().x + " first=" + firstVisible(combo) + " sel=" + combo.getSelection());
			if (editable && defer && c.getSize().x == 0) {
				c.addListener(SWT.Resize, new Listener() {
					public void handleEvent(Event e) {
						Combo cc = (Combo) e.widget;
						if (cc.getSize().x <= 0) {
							return;
						}
						cc.removeListener(SWT.Resize, this);
						log.println("  deferred theme at w=" + cc.getSize().x + " first=" + firstVisible(cc));
						theme(cc, "dark-all".equals(mode) ? "DarkMode_DarkTheme" : "DarkMode_CFD");
						log.println("  after deferred theme first=" + firstVisible(cc) + " sel=" + cc.getSelection());
					}
				});
				return;
			}
			theme(c, "dark-all".equals(mode) ? "DarkMode_DarkTheme" : "DarkMode_CFD");
			log.println("  after theme first=" + firstVisible(combo));
			if (editable && "cfd-sel".equals(mode)) {
				int edit = OS.GetWindow(c.handle, OS.GW_CHILD);
				OS.SendMessage(edit, OS.EM_SETSEL, 0, 0);
				log.println("  after caret 0 first=" + firstVisible(combo) + " sel=" + combo.getSelection());
			}
			return;
		}
		Text t = (Text) c;
		boolean scrolls = (c.getStyle() & (SWT.V_SCROLL | SWT.H_SCROLL)) != 0;
		if ("dark".equals(mode) || "dark-all".equals(mode)) {
			theme(c, "DarkMode_DarkTheme"); // Windows 11: dark border, dark scroll bars, light hint text
			return;
		}
		theme(c, scrolls && !"cfd-multi".equals(mode) && !"hint".equals(mode) ? "DarkMode_Explorer" : "DarkMode_CFD");
		if ("hint".equals(mode) && (t.getStyle() & SWT.SINGLE) != 0) {
			t.addListener(SWT.Paint, new Listener() {
				public void handleEvent(Event e) {
					Text tt = (Text) e.widget;
					String m = tt.getMessage();
					if (m == null || m.length() == 0 || tt.getCharCount() > 0 || tt.isFocusControl()) {
						return;
					}
					RECT r = new RECT();
					OS.SendMessage(tt.handle, 0x00B2 /* EM_GETRECT */, 0, r);
					e.gc.setBackground(tt.getBackground());
					e.gc.fillRectangle(r.left, r.top, r.right - r.left, r.bottom - r.top);
					e.gc.setForeground(hintColor);
					e.gc.drawString(m, r.left, r.top, true);
				}
			});
		}
	}
}
