package eclip.brackets;

import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.ITextViewerExtension4;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.PlatformUI;

/**
 * Rainbow brackets: in C, C++ and Java editors each bracket pair gets a colour by its
 * nesting depth (gold, orchid, blue, repeating), so matching pairs are easy to see.
 *
 * <p>Off without removing the jar: Window &gt; Preferences &gt; General &gt; Startup and
 * Shutdown, or {@code -Declip.brackets=off}.</p>
 */
public class BracketsStartup implements IStartup {

	/** File name endings of the editors that get coloured brackets. */
	private static final String[] TYPES = { ".c", ".h", ".cpp", ".cc", ".cxx", ".hpp", ".hh", ".hxx", ".inl", ".java" }; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$ //$NON-NLS-7$ //$NON-NLS-8$ //$NON-NLS-9$ //$NON-NLS-10$

	/** On a dark editor: gold, orchid, blue (the bracket pair colours of VS Code). */
	private static final RGB[] DARK = { new RGB(255, 215, 0), new RGB(218, 112, 214), new RGB(23, 159, 255) };
	/** On a light editor: darker shades of the same three. */
	private static final RGB[] LIGHT = { new RGB(175, 130, 0), new RGB(160, 50, 160), new RGB(0, 100, 200) };

	public void earlyStartup() {
		if ("off".equalsIgnoreCase(System.getProperty("eclip.brackets"))) { //$NON-NLS-1$ //$NON-NLS-2$
			return;
		}
		final IWorkbench workbench;
		final Display display;
		try {
			workbench = PlatformUI.getWorkbench();
			display = workbench.getDisplay();
		} catch (Throwable t) {
			return;
		}
		if (display == null || display.isDisposed()) {
			return;
		}
		display.asyncExec(new Runnable() {
			public void run() {
				try {
					final Color[] dark = allocate(display, DARK);
					final Color[] light = allocate(display, LIGHT);
					new EditorWatcher() {
						void install(ITextViewer viewer, String name) {
							if (!colouredType(name) || !(viewer instanceof ITextViewerExtension4)) {
								return;
							}
							boolean darkEditor = lightness(viewer.getTextWidget().getBackground().getRGB()) < 0.5f;
							new RainbowBrackets(viewer, darkEditor ? dark : light);
							debug("installed " + name + " " + viewer.getClass().getName(), null); //$NON-NLS-1$ //$NON-NLS-2$
						}
					}.start(workbench);
				} catch (Throwable t) {
					// editors keep their own bracket colour
				}
			}
		});
	}

	/** -Declip.brackets.debug=&lt;file&gt; : appends what happened (for testing). */
	static void debug(String what, Object detail) {
		String file = System.getProperty("eclip.brackets.debug"); //$NON-NLS-1$
		if (file == null || file.length() == 0) {
			return;
		}
		try {
			java.io.FileWriter w = new java.io.FileWriter(file, true);
			w.write(what + ": " + detail + "\n"); //$NON-NLS-1$ //$NON-NLS-2$
			if (detail instanceof Throwable) {
				((Throwable) detail).printStackTrace(new java.io.PrintWriter(w));
			}
			w.close();
		} catch (Throwable t) {
			// debugging only
		}
	}

	private static boolean colouredType(String name) {
		String n = name == null ? "" : name.toLowerCase(); //$NON-NLS-1$
		for (int i = 0; i < TYPES.length; i++) {
			if (n.endsWith(TYPES[i])) {
				return true;
			}
		}
		return false;
	}

	private static Color[] allocate(Display display, RGB[] rgbs) {
		final Color[] c = new Color[rgbs.length];
		for (int i = 0; i < rgbs.length; i++) {
			c[i] = new Color(display, rgbs[i]);
		}
		display.disposeExec(new Runnable() {
			public void run() {
				for (int i = 0; i < c.length; i++) {
					c[i].dispose();
				}
			}
		});
		return c;
	}

	private static float lightness(RGB c) {
		int max = Math.max(c.red, Math.max(c.green, c.blue));
		int min = Math.min(c.red, Math.min(c.green, c.blue));
		return (max + min) / 510f;
	}
}
