package eclip.ssverify;

import java.io.FileWriter;
import java.io.PrintWriter;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;

/**
 * TEST ONLY (never shipped). Records, for every part of a form (forms classes and the
 * controls inside a form), the background and text colour it has when it is painted
 * for the first time, and how many of them were painted light. Shows whether a form
 * page is ever painted white before the theme darkens it.
 */
final class FirstPaintLog implements Listener {

	private static final String SEEN = "eclip.test.firstPaint"; //$NON-NLS-1$
	private final PrintWriter out;
	private final long start = System.currentTimeMillis();
	private int painted, light;

	private FirstPaintLog(PrintWriter out) {
		this.out = out;
	}

	static void start(Display d, String file) {
		try {
			PrintWriter w = new PrintWriter(new FileWriter(file, true));
			w.println("=== first paints " + new java.util.Date()); //$NON-NLS-1$
			w.flush();
			d.addFilter(SWT.Paint, new FirstPaintLog(w));
		} catch (Throwable t) {
			// test helper only
		}
	}

	public void handleEvent(Event e) {
		try {
			if (!(e.widget instanceof Control)) {
				return;
			}
			Control c = (Control) e.widget;
			if (c.getData(SEEN) != null || !inForm(c)) {
				return;
			}
			c.setData(SEEN, Boolean.TRUE);
			RGB bg = c.getBackground().getRGB(), fg = c.getForeground().getRGB();
			boolean isLight = (bg.red * 299 + bg.green * 587 + bg.blue * 114) / 1000 >= 128;
			painted++;
			if (isLight) {
				light++;
			}
			String cls = c.getClass().getName();
			out.println("+" + (System.currentTimeMillis() - start) + "ms " + cls.substring(cls.lastIndexOf('.') + 1) //$NON-NLS-1$ //$NON-NLS-2$
					+ " bg=" + bg.red + "," + bg.green + "," + bg.blue + " fg=" + fg.red + "," + fg.green + "," + fg.blue //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
					+ (isLight ? " LIGHT" : "") + " (painted " + painted + ", light " + light + ")"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
			out.flush();
		} catch (Throwable t) {
			// test helper only
		}
	}

	private static boolean inForm(Control c) {
		for (Control k = c; k != null; k = k.getParent()) {
			String n = k.getClass().getName();
			if (n.startsWith("org.eclipse.ui.forms.") || n.startsWith("org.eclipse.ui.internal.forms.")) { //$NON-NLS-1$ //$NON-NLS-2$
				return true;
			}
		}
		return false;
	}
}
