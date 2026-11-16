import java.io.FileWriter;
import java.io.PrintWriter;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.internal.win32.OS;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.DateTime;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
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
 * Research probe (not shipped): tables / trees with headers and grid lines, date pickers,
 * scales, sliders and push buttons on the dark panel, plain and with Windows 11 dark
 * styles, to choose how the dark theme should draw them.
 * args: mode (native | dark), report file
 */
public class WidgetProbe {

	static Color bg, fg, field;
	static PrintWriter log;
	static String mode;

	public static void main(String[] args) throws Exception {
		mode = args[0];
		log = new PrintWriter(new FileWriter(args[1], true));
		log.println("=== mode=" + mode);
		Display d = new Display();
		bg = new Color(d, 43, 43, 43);
		fg = new Color(d, 220, 220, 220);
		field = new Color(d, 56, 56, 56);
		final Shell s = new Shell(d, SWT.SHELL_TRIM);
		s.setText("WidgetProbe " + mode);
		s.setBackground(bg);
		s.setLayout(new GridLayout(2, true));

		Table table = new Table(s, SWT.BORDER | SWT.FULL_SELECTION);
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
			TableItem it = new TableItem(table, SWT.NONE);
			it.setText(new String[] { "table row " + r, "res" + r, "/p" + r });
		}
		table.setSelection(1);
		table.setLayoutData(gd(150));
		Tree tree = new Tree(s, SWT.BORDER | SWT.FULL_SELECTION);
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
			TreeItem it = new TreeItem(cat, SWT.NONE);
			it.setText(new String[] { "tree row " + r, "res" + r, "/p" + r });
		}
		cat.setExpanded(true);
		tree.setLayoutData(gd(150));

		DateTime date = new DateTime(s, SWT.DATE | SWT.DROP_DOWN | SWT.BORDER);
		DateTime time = new DateTime(s, SWT.TIME | SWT.BORDER);
		DateTime medium = new DateTime(s, SWT.DATE | SWT.MEDIUM | SWT.BORDER);
		Scale scale = new Scale(s, SWT.HORIZONTAL);
		scale.setMaximum(10);
		scale.setSelection(3);
		scale.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		Slider slider = new Slider(s, SWT.HORIZONTAL);
		slider.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		Button push = new Button(s, SWT.PUSH);
		push.setText("Browse...");
		DateTime cal = new DateTime(s, SWT.CALENDAR | SWT.BORDER);
		Label l = new Label(s, SWT.NONE);
		l.setText("label");
		l.setBackground(bg);
		l.setForeground(fg);

		Control[] all = { table, tree };
		for (int i = 0; i < all.length; i++) {
			all[i].setBackground(bg);
			all[i].setForeground(fg);
		}
		if ("dark".equals(mode)) {
			theme(table.handle, "DarkMode_Explorer");
			theme(OS.SendMessage(table.handle, OS.LVM_GETHEADER, 0, 0), "DarkMode_ItemsView");
			theme(tree.handle, "DarkMode_Explorer");
			int parent = OS.GetParent(tree.handle);
			for (int h = OS.GetWindow(parent, OS.GW_CHILD); h != 0; h = OS.GetWindow(h, OS.GW_HWNDNEXT)) {
				char[] name = new char[64];
				int n = OS.GetClassNameW(h, name, name.length);
				String cls = new String(name, 0, n);
				log.println("tree parent child: " + cls);
				if ("SysHeader32".equalsIgnoreCase(cls)) {
					theme(h, "DarkMode_DarkTheme");
				}
			}
			theme(parent, "DarkMode_Explorer");
			// date pickers: visual style off, then colours
			DateTime[] dts = { date, time, medium, cal };
			for (int i = 0; i < dts.length; i++) {
				theme(dts[i].handle, "");
				dts[i].setBackground(field);
				dts[i].setForeground(fg);
			}
			// month calendar colours (only used without visual style)
			int[] which = { 0, 1, 2, 3, 4, 5 }; // BACKGROUND TEXT TITLEBK TITLETEXT MONTHBK TRAILINGTEXT
			int[] cols2 = { rgb(43), rgb(220), rgb(70), rgb(230), rgb(56), rgb(130) };
			for (int i = 0; i < which.length; i++) {
				OS.SendMessage(cal.handle, 0x100A /* MCM_SETCOLOR */, which[i], cols2[i]);
				OS.SendMessage(date.handle, 0x1006 /* DTM_SETMCCOLOR */, which[i], cols2[i]);
			}
			scale.setBackground(bg);
			theme(slider.handle, "DarkMode_Explorer");
			theme(push.handle, "DarkMode_DarkTheme");
			push.setBackground(bg);
		} else {
			scale.setBackground(bg);
		}
		s.setBounds(80, 80, 700, 640);
		s.open();
		s.layout(true, true);
		// grid line geometry for the measurement
		Rectangle ca = table.getClientArea();
		log.println("table at " + table.toDisplay(0, 0) + " client=" + ca + " header=" + table.getHeaderHeight()
				+ " itemHeight=" + table.getItemHeight());
		for (int r = 0; r < table.getItemCount(); r++) {
			log.println("  table row " + r + " bounds(0)=" + table.getItem(r).getBounds(0) + " bounds(1)=" + table.getItem(r).getBounds(1));
		}
		log.println("tree at " + tree.toDisplay(0, 0) + " client=" + tree.getClientArea() + " header=" + tree.getHeaderHeight()
				+ " itemHeight=" + tree.getItemHeight());
		log.println("  tree row 0 bounds(0)=" + cat.getBounds(0) + " bounds(1)=" + cat.getBounds(1));
		log.println("date at " + date.toDisplay(0, 0) + " size=" + date.getSize() + "; scale at " + scale.toDisplay(0, 0)
				+ " size=" + scale.getSize() + "; slider at " + slider.toDisplay(0, 0) + "; push at " + push.toDisplay(0, 0)
				+ " size=" + push.getSize() + "; cal at " + cal.toDisplay(0, 0) + " size=" + cal.getSize());
		log.println("shell at " + s.getBounds());
		log.flush();
		d.timerExec(7000, new Runnable() {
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

	static int rgb(int v) {
		return v | (v << 8) | (v << 16);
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
