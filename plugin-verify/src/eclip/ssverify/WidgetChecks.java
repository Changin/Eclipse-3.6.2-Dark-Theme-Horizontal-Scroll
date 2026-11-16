package eclip.ssverify;

import java.io.FileWriter;
import java.io.PrintWriter;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.ImageLoader;
import org.eclipse.swt.internal.win32.OS;
import org.eclipse.swt.internal.win32.RECT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.DateTime;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;

/**
 * TEST ONLY (never shipped). Checks for the widget test perspective:
 * <ul>
 * <li>-Declip.dropdown=&lt;png&gt; : opens the drop-down calendar of the "date-dropdown"
 * field (F4) and captures it with PrintWindow, then closes it;</li>
 * <li>-Declip.reopenviews=true : closes the widget, forms, Problems and Properties views and
 * opens them again (their windows are released and made again);</li>
 * <li>-Declip.closeafter=&lt;seconds&gt; : closes the workbench normally.</li>
 * </ul>
 * Results are appended to the file in -Declip.widgetchecks (research\widget-checks.txt).
 */
final class WidgetChecks {

	// -Declip.widgetchecks=<file> (run-editor-test.ps1 passes research\widget-checks.txt)
	private static final String REPORT = System.getProperty("eclip.widgetchecks", //$NON-NLS-1$
			System.getProperty("java.io.tmpdir") + java.io.File.separator + "widget-checks.txt"); //$NON-NLS-1$ //$NON-NLS-2$

	static void start(final Display d, final IWorkbenchPage page) {
		final String dropPng = System.getProperty("eclip.dropdown"); //$NON-NLS-1$
		if (dropPng != null && dropPng.length() > 0) {
			d.timerExec(30000, new Runnable() {
				public void run() {
					dropDown(d, page.getWorkbenchWindow().getShell(), dropPng);
				}
			});
		}
		if ("true".equals(System.getProperty("eclip.reopenviews"))) { //$NON-NLS-1$ //$NON-NLS-2$
			// -Declip.reopenids=<id1,id2> : these views instead of the widget test ones
			String reopen = System.getProperty("eclip.reopenids"); //$NON-NLS-1$
			final String[] ids = reopen != null && reopen.length() > 0 ? reopen.split(",") //$NON-NLS-1$
					: new String[] { "eclip.ssverify.widgetView", "eclip.ssverify.formsView", //$NON-NLS-1$ //$NON-NLS-2$
							"org.eclipse.ui.views.ProblemView", "org.eclipse.ui.views.PropertySheet" }; //$NON-NLS-1$ //$NON-NLS-2$
			d.timerExec(36000, new Runnable() {
				public void run() {
					for (int i = 0; i < ids.length; i++) {
						try {
							org.eclipse.ui.IViewPart v = page.findView(ids[i]);
							if (v != null) {
								page.hideView(v);
							}
						} catch (Throwable t) {
							log("hide " + ids[i] + " failed: " + t); //$NON-NLS-1$ //$NON-NLS-2$
						}
					}
					log("views closed"); //$NON-NLS-1$
				}
			});
			d.timerExec(39000, new Runnable() {
				public void run() {
					for (int i = 0; i < ids.length; i++) {
						try {
							page.showView(ids[i]);
						} catch (Throwable t) {
							log("show " + ids[i] + " failed: " + t); //$NON-NLS-1$ //$NON-NLS-2$
						}
					}
					log("views opened again"); //$NON-NLS-1$
				}
			});
		}
		String close = System.getProperty("eclip.closeafter"); //$NON-NLS-1$
		if (close != null && close.length() > 0) {
			d.timerExec(Integer.parseInt(close) * 1000, new Runnable() {
				public void run() {
					log("closing the workbench"); //$NON-NLS-1$
					boolean ok = PlatformUI.getWorkbench().close();
					log("workbench close returned " + ok); //$NON-NLS-1$
				}
			});
		}
	}

	private static void dropDown(final Display d, Shell shell, final String png) {
		final DateTime date = (DateTime) find(shell, "date-dropdown"); //$NON-NLS-1$
		if (date == null) {
			log("date-dropdown not found"); //$NON-NLS-1$
			return;
		}
		date.setFocus();
		d.timerExec(900, new Runnable() {
			public void run() {
				int mc = OS.SendMessage(date.handle, 0x1008 /* DTM_GETMONTHCAL */, 0, 0);
				log("drop-down calendar after F4 " + (mc != 0 ? "open" : "not open")); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
				if (mc != 0) {
					capture(d, OS.GetParent(mc), png);
					OS.SendMessage(date.handle, 0x100D /* DTM_CLOSEMONTHCAL */, 0, 0);
					return;
				}
				// F4 needs the keyboard focus, which a window in the background may not get:
				// click the drop-down button instead (DTM_GETDATETIMEPICKERINFO: rcButton)
				int[] info = new int[15];
				info[0] = 60;
				OS.SendMessage(date.handle, 0x100E, 0, info);
				final int x = (info[6] + info[8]) / 2, y = (info[7] + info[9]) / 2;
				d.timerExec(900, new Runnable() {
					public void run() {
						int mc2 = OS.SendMessage(date.handle, 0x1008, 0, 0);
						log("drop-down calendar after a click at " + x + "," + y + " " + (mc2 != 0 ? "open" : "not open")); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
						if (mc2 != 0) {
							capture(d, OS.GetParent(mc2), png);
							OS.SendMessage(date.handle, 0x100D, 0, 0);
						}
					}
				});
				OS.SendMessage(date.handle, OS.WM_LBUTTONDOWN, 1, x | (y << 16));
				OS.SendMessage(date.handle, OS.WM_LBUTTONUP, 0, x | (y << 16));
			}
		});
		OS.SendMessage(date.handle, OS.WM_KEYDOWN, OS.VK_F4, 0);
	}

	private static void capture(Display d, int hwnd, String file) {
		try {
			RECT r = new RECT();
			OS.GetWindowRect(hwnd, r);
			int w = r.right - r.left, h = r.bottom - r.top;
			Image img = new Image(d, w, h);
			GC gc = new GC(img);
			boolean ok = OS.PrintWindow(hwnd, gc.handle, 2);
			gc.dispose();
			ImageLoader loader = new ImageLoader();
			loader.data = new ImageData[] { img.getImageData() };
			loader.save(file, SWT.IMAGE_PNG);
			img.dispose();
			log("captured " + file + " " + w + "x" + h + " ok=" + ok); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
		} catch (Throwable t) {
			log("capture failed: " + t); //$NON-NLS-1$
		}
	}

	private static Control find(Control c, String tag) {
		if (tag.equals(c.getData("eclip.test.view"))) { //$NON-NLS-1$
			return c;
		}
		if (c instanceof Composite) {
			Control[] kids = ((Composite) c).getChildren();
			for (int i = 0; i < kids.length; i++) {
				Control f = find(kids[i], tag);
				if (f != null) {
					return f;
				}
			}
		}
		return null;
	}

	static void log(String s) {
		try {
			PrintWriter w = new PrintWriter(new FileWriter(REPORT, true));
			w.println(new java.util.Date() + " " + s); //$NON-NLS-1$
			w.close();
		} catch (Throwable t) {
			// test helper only
		}
	}
}
