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
import org.eclipse.swt.internal.win32.OS;
import org.eclipse.swt.internal.win32.RECT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.DateTime;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Scale;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Slider;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeColumn;
import org.eclipse.swt.widgets.TreeItem;

/**
 * Research probe (not shipped): runs the real plugin classes (WindowHooks, DarkLists,
 * DarkPickers, DarkInputs) on a plain SWT shell and captures it with PrintWindow at a few
 * steps: after opening, after a key press in the time field, with the drop-down calendar
 * open (captured from inside the date field's own loop), and after it closed.
 * args: mode (unused), report file. Images: research\pluginprobe-<step>.png
 */
public class PluginProbe {

	static PrintWriter log;
	static String dir; // folder of the report file (research\), images go there too

	public static void main(String[] args) throws Exception {
		dir = new java.io.File(args[1]).getAbsoluteFile().getParent() + java.io.File.separator;
		log = new PrintWriter(new FileWriter(args[1], true));
		log.println("=== mode=" + args[0]);
		final Display d = new Display();
		final Color bg = new Color(d, 43, 43, 43), fg = new Color(d, 220, 220, 220), field = new Color(d, 56, 56, 56);
		final Shell s = new Shell(d, SWT.SHELL_TRIM);
		s.setText("PluginProbe " + args[0]);
		s.setBackground(bg);
		s.setLayout(new GridLayout(2, true));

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
		table.setLayoutData(gd(150));

		final Tree tree = new Tree(s, SWT.BORDER | SWT.FULL_SELECTION);
		tree.setLayoutData(gd(150));

		Composite search = new Composite(s, SWT.BORDER);
		search.setLayout(new FillLayout());
		Text inSearch = new Text(search, SWT.NONE);
		inSearch.setText("search box");
		search.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		Text plain = new Text(s, SWT.BORDER);
		plain.setText("text field");
		plain.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		final DateTime date = new DateTime(s, SWT.DATE | SWT.DROP_DOWN | SWT.BORDER);
		final DateTime time = new DateTime(s, SWT.TIME | SWT.BORDER);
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
		Button disabled = new Button(s, SWT.PUSH);
		disabled.setText("Disabled");
		disabled.setEnabled(false);

		// what DarkThemeStartup.skinOne does
		WindowHooks hooks = new WindowHooks();
		DarkLists lists = new DarkLists(d, hooks, true, true, fg.getRGB());
		DarkPickers pickers = new DarkPickers(d, hooks, true);
		DarkInputs styles = new DarkInputs(d, true);
		Control[] all = s.getChildren();
		for (int i = 0; i < all.length; i++) {
			Control c = all[i];
			if (c instanceof Table || c instanceof Tree) {
				c.setBackground(bg);
				c.setForeground(fg);
				DarkScrollbars.apply(c);
				if (c instanceof Table) {
					lists.install((Table) c);
				} else {
					lists.install((Tree) c);
				}
			} else if (c instanceof DateTime) {
				pickers.install((DateTime) c);
			} else if (c instanceof Text) {
				c.setBackground(field);
				c.setForeground(fg);
				styles.applyText((Text) c);
			} else if (c instanceof Scale) {
				c.setBackground(bg);
			} else if (c instanceof Slider) {
				styles.applySlider((Slider) c);
			} else if (c instanceof Button) {
				styles.applyPush((Button) c);
				c.setBackground(bg);
			} else if (c instanceof Composite) {
				c.setBackground(field);
				lists.installFrame((Composite) c);
				Control[] kids = ((Composite) c).getChildren();
				for (int k = 0; k < kids.length; k++) {
					kids[k].setBackground(field);
					kids[k].setForeground(fg);
				}
			}
		}
		// the tree gets its columns (and its extra parent window) after it was coloured, as in views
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

		s.setBounds(80, 80, 700, 660);
		s.open();
		s.layout(true, true);
		log.println("tree parent hooked=" + (tree.getData("eclip.darktheme.darkLists.parent") != null));
		log.flush();

		d.timerExec(1500, new Runnable() {
			public void run() {
				log.println("tree parent hooked after paint=" + (tree.getData("eclip.darktheme.darkLists.parent") != null));
				capture(s, "pluginprobe-1.png");
				time.setFocus();
				OS.SendMessage(time.handle, OS.WM_KEYDOWN, OS.VK_UP, 0);
				OS.SendMessage(time.handle, OS.WM_KEYUP, OS.VK_UP, 0xC0000001);
				d.timerExec(700, new Runnable() {
					public void run() {
						capture(s, "pluginprobe-2.png");
						date.setFocus();
						// timers also run inside the date field's own loop while its calendar is open
						d.timerExec(800, new Runnable() {
							public void run() {
								if (!popup(date, "pluginprobe-popup.png")) {
									// F4 did not open it: click the drop-down button instead
									int[] info = new int[15];
									info[0] = 60;
									OS.SendMessage(date.handle, 0x100E /* DTM_GETDATETIMEPICKERINFO */, 0, info);
									int x = (info[6] + info[8]) / 2, y = (info[7] + info[9]) / 2;
									log.println("button " + info[6] + "," + info[7] + "-" + info[8] + "," + info[9] + " click " + x + "," + y);
									d.timerExec(800, new Runnable() {
										public void run() {
											popup(date, "pluginprobe-popup2.png");
										}
									});
									OS.SendMessage(date.handle, OS.WM_LBUTTONDOWN, 1, x | (y << 16));
									OS.SendMessage(date.handle, OS.WM_LBUTTONUP, 0, x | (y << 16));
									log.println("click returned");
								}
								log.flush();
							}
						});
						d.timerExec(3500, new Runnable() {
							public void run() {
								capture(s, "pluginprobe-3.png");
								log.flush();
								s.dispose();
							}
						});
						OS.SendMessage(date.handle, OS.WM_KEYDOWN, OS.VK_F4, 0);
						log.println("F4 returned");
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

	/** Captures the open drop-down calendar of the date field and closes it; false when none is open. */
	static boolean popup(DateTime date, String file) {
		int mc = OS.SendMessage(date.handle, 0x1008 /* DTM_GETMONTHCAL */, 0, 0);
		log.println("monthcal=" + mc);
		if (mc == 0) {
			return false;
		}
		int popup = OS.GetParent(mc);
		log.println("calendar " + rect(mc) + " popup " + cls(popup) + " " + rect(popup) + " visible=" + OS.IsWindowVisible(popup));
		RECT need = new RECT();
		OS.SendMessage(mc, OS.MCM_GETMINREQRECT, 0, need);
		log.println("min req " + (need.right - need.left) + "x" + (need.bottom - need.top));
		captureWindow(popup, file);
		OS.SendMessage(date.handle, 0x100D /* DTM_CLOSEMONTHCAL */, 0, 0);
		log.flush();
		return true;
	}

	static String rect(int hwnd) {
		RECT r = new RECT();
		OS.GetWindowRect(hwnd, r);
		return "(" + r.left + "," + r.top + " " + (r.right - r.left) + "x" + (r.bottom - r.top) + ")";
	}

	static String cls(int hwnd) {
		char[] name = new char[64];
		int n = OS.GetClassNameW(hwnd, name, name.length);
		return n > 0 ? new String(name, 0, n) : "?";
	}

	static void capture(Shell s, String file) {
		captureWindow(s.handle, file);
	}

	static void captureWindow(int hwnd, String file) {
		try {
			RECT r = new RECT();
			OS.GetWindowRect(hwnd, r);
			int w = r.right - r.left, h = r.bottom - r.top;
			Display d = Display.getCurrent();
			Image img = new Image(d, w, h);
			GC gc = new GC(img);
			boolean ok = OS.PrintWindow(hwnd, gc.handle, 2);
			gc.dispose();
			ImageLoader loader = new ImageLoader();
			loader.data = new ImageData[] { img.getImageData() };
			loader.save(dir + file, SWT.IMAGE_PNG);
			img.dispose();
			log.println("captured " + file + " " + w + "x" + h + " ok=" + ok);
		} catch (Throwable t) {
			log.println("capture failed " + file + ": " + t);
		}
	}

	static GridData gd(int h) {
		GridData g = new GridData(SWT.FILL, SWT.FILL, true, false);
		g.heightHint = h;
		return g;
	}

	static boolean dark(RGB c) {
		return (c.red * 299 + c.green * 587 + c.blue * 114) / 1000 < 128;
	}
}
