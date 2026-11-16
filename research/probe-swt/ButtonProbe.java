import java.io.FileWriter;
import java.io.PrintWriter;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.internal.win32.OS;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;

/**
 * Research probe (not shipped): how check boxes, radio buttons and group titles look on
 * the dark panel colour with SWT 3.6.2 (the dark theme sets panel bg 43, text 220), and
 * with a few Windows visual styles. One row per variant:
 *   native     : untouched (as the dark theme leaves buttons today)
 *   fg         : setForeground(220)
 *   explorer   : fg + SetWindowTheme DarkMode_Explorer
 *   darktheme  : fg + SetWindowTheme DarkMode_DarkTheme (Windows 11)
 *   cfd        : fg + SetWindowTheme DarkMode_CFD
 *   classic    : fg + theme switched off (SetWindowTheme "", "")
 * Also writes the theme text colours of check box / radio parts to the report.
 */
public class ButtonProbe {

	public static void main(String[] args) throws Exception {
		PrintWriter log = new PrintWriter(new FileWriter(args[0], true));
		Display d = new Display();
		Color bg = new Color(d, 43, 43, 43), fg = new Color(d, 220, 220, 220);
		Shell s = new Shell(d, SWT.SHELL_TRIM);
		s.setText("ButtonProbe");
		s.setBackground(bg);
		s.setLayout(new GridLayout(1, false));
		String[] variants = { "native", "fg", "explorer", "darktheme", "cfd", "classic" };
		for (int i = 0; i < variants.length; i++) {
			String v = variants[i];
			Composite row = new Composite(s, SWT.NONE);
			row.setBackground(bg);
			row.setLayout(new GridLayout(5, false));
			Label l = new Label(row, SWT.NONE);
			l.setText(v);
			l.setBackground(bg);
			l.setForeground(fg);
			Button check = new Button(row, SWT.CHECK);
			check.setText("check box");
			check.setSelection(true);
			Button radio = new Button(row, SWT.RADIO);
			radio.setText("radio");
			radio.setSelection(true);
			Button push = new Button(row, SWT.PUSH);
			push.setText("Push");
			Group g = new Group(row, SWT.NONE);
			g.setText("group title");
			g.setLayout(new GridLayout(1, false));
			new Label(g, SWT.NONE).setText("in group");
			Button[] bs = { check, radio, push };
			for (int k = 0; k < bs.length; k++) {
				bs[k].setBackground(bg);
				if (!"native".equals(v)) {
					bs[k].setForeground(fg);
				}
				String theme = "explorer".equals(v) ? "DarkMode_Explorer" : "darktheme".equals(v) ? "DarkMode_DarkTheme"
						: "cfd".equals(v) ? "DarkMode_CFD" : "classic".equals(v) ? "" : null;
				if (theme != null) {
					OS.SetWindowTheme(bs[k].handle, (theme + "\0").toCharArray(), "classic".equals(v) ? "\0".toCharArray() : null);
				}
			}
			g.setBackground(bg);
			if (!"native".equals(v)) {
				g.setForeground(fg);
			}
			Label in = (Label) g.getChildren()[0];
			in.setBackground(bg);
			in.setForeground(fg);
		}
		String[] classes = { "Button", "DarkMode_Explorer::Button", "DarkMode_DarkTheme::Button", "DarkMode_CFD::Button" };
		int[][] parts = { { 3, 1 }, { 2, 1 }, { 1, 1 }, { 4, 1 } }; // CHECKBOX, RADIOBUTTON, PUSHBUTTON, GROUPBOX
		for (int i = 0; i < classes.length; i++) {
			int h = OS.OpenThemeData(0, (classes[i] + "\0").toCharArray());
			StringBuffer sb = new StringBuffer(classes[i]).append(':');
			for (int k = 0; k < parts.length; k++) {
				int[] c = new int[1];
				int hr = h == 0 ? -1 : OS.GetThemeColor(h, parts[k][0], parts[k][1], 3803, c);
				sb.append(" part").append(parts[k][0]).append('=')
						.append(hr == 0 ? ((c[0] & 255) + "," + ((c[0] >> 8) & 255) + "," + ((c[0] >> 16) & 255)) : "none");
			}
			if (h != 0) {
				OS.CloseThemeData(h);
			}
			log.println(sb.toString());
		}
		log.flush();
		s.pack();
		s.setLocation(100, 100);
		s.open();
		final Shell shell = s;
		d.timerExec(6000, new Runnable() {
			public void run() {
				shell.dispose();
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
}
