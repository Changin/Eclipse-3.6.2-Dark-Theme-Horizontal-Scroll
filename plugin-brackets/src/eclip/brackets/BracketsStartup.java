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
 * nesting depth (amber, blue-violet, mint, repeating), so matching pairs are easy to see.
 *
 * <p>Off without removing the jar: Window &gt; Preferences &gt; General &gt; Startup and
 * Shutdown, or {@code -Declip.brackets=off}.</p>
 */
public class BracketsStartup implements IStartup {

	/** File name endings of the editors that get coloured brackets. */
	private static final String[] TYPES = { ".c", ".h", ".cpp", ".cc", ".cxx", ".hpp", ".hh", ".hxx", ".inl", ".java" }; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$ //$NON-NLS-7$ //$NON-NLS-8$ //$NON-NLS-9$ //$NON-NLS-10$

	/**
	 * On a dark editor: amber #E4A43C, blue-violet #B49CFC, mint #A2FE9C.
	 *
	 * <p>Each at least 14 CIEDE2000 away from every syntax colour of the IntelliJ dark theme
	 * (nearest: macro olive 16.9, field pink 16.1, TODO green 19.3) and 25 from each other, with
	 * enough chroma to stand apart from the plain text. Brackets of thin monospace fonts
	 * (Courier New 10) are one pixel wide and ClearType spreads that stroke over the colour
	 * subpixels, so a red-heavy colour looks much darker than it is: a coral #FF9B9B third colour
	 * peaked at #BC9B88 on screen and was hard to see. Mint is green-heavy, and green carries
	 * most of the brightness, so it stays clear on a thin stroke. The VS Code colours used before
	 * (#FFD700, #DA70D6, #179FFF) had an orchid 6.6 from the field pink #C77DBB.</p>
	 */
	private static final RGB[] DARK = { new RGB(228, 164, 60), new RGB(180, 156, 252), new RGB(162, 254, 156) };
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
							new RainbowBrackets(viewer, dark, light);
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
}
