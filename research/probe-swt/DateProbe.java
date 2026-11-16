import java.io.FileWriter;
import java.io.PrintWriter;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.internal.win32.OS;
import org.eclipse.swt.internal.win32.RECT;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.DateTime;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;

/**
 * Research probe (not shipped): which settings make the date / time picker field dark?
 * Rows: native, native + colours, Explorer + colours, CFD + colours, DarkTheme + colours,
 * classic + colours. Each row: DATE|DROP_DOWN, TIME, DATE|MEDIUM (up-down).
 * Also logs DTM_GETDATETIMEPICKERINFO (button rect, child windows) of the first picker.
 */
public class DateProbe {

	public static void main(String[] args) throws Exception {
		PrintWriter log = new PrintWriter(new FileWriter(args[1], true));
		Display d = new Display();
		Color bg = new Color(d, 43, 43, 43), fg = new Color(d, 220, 220, 220), field = new Color(d, 56, 56, 56);
		final Shell s = new Shell(d, SWT.SHELL_TRIM);
		s.setText("DateProbe " + args[0]);
		s.setBackground(bg);
		s.setLayout(new GridLayout(4, false));
		String[] rows = { "native", "colours", "explorer", "cfd", "darktheme", "classic" };
		for (int r = 0; r < rows.length; r++) {
			Label l = new Label(s, SWT.NONE);
			l.setText(rows[r]);
			l.setBackground(bg);
			l.setForeground(fg);
			DateTime[] dts = { new DateTime(s, SWT.DATE | SWT.DROP_DOWN | SWT.BORDER), new DateTime(s, SWT.TIME | SWT.BORDER),
					new DateTime(s, SWT.DATE | SWT.MEDIUM | SWT.BORDER) };
			for (int i = 0; i < dts.length; i++) {
				if (r > 0) {
					dts[i].setBackground(field);
					dts[i].setForeground(fg);
				}
				String t = r == 2 ? "DarkMode_Explorer" : r == 3 ? "DarkMode_CFD" : r == 4 ? "DarkMode_DarkTheme" : r == 5 ? "" : null;
				if (t != null) {
					char[] sub = (t + "\0").toCharArray();
					OS.SetWindowTheme(dts[i].handle, sub, t.length() == 0 ? sub : null);
				}
				if (r == 0 && i == 0) {
					// DATETIMEPICKERINFO: cbSize, rcCheck(4), stateCheck, rcButton(4), stateButton, hwndEdit, hwndUD, hwndDropDown
					int[] info = new int[15];
					info[0] = 60;
					int res = OS.SendMessage(dts[i].handle, 0x100E /* DTM_GETDATETIMEPICKERINFO */, 0, info);
					StringBuffer sb = new StringBuffer("pickerinfo res=" + res);
					for (int k = 0; k < info.length; k++) {
						sb.append(' ').append(info[k]);
					}
					log.println(sb.toString());
				}
			}
		}
		s.pack();
		s.setLocation(100, 100);
		s.open();
		log.println("shell " + s.getBounds());
		log.flush();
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
		log.close();
		d.dispose();
	}
}
