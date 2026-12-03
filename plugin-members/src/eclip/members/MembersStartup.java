package eclip.members;

import org.eclipse.core.runtime.Platform;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.ITextViewerExtension4;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.PlatformUI;

/**
 * Member and macro colours for C and C++ editors without headers.
 *
 * <p>CDT colours struct members and macros only when its index knows their declarations,
 * so where the headers are not on the machine they stay in the plain text colour. This
 * plugin reads the code alone: a name after {@code .} or {@code ->} that is not called gets
 * the field colour, an ALL_CAPS name gets the macro colour. The colours are CDT's own
 * (Window &gt; Preferences &gt; C/C++ &gt; Editor &gt; Syntax Coloring: Fields, Macro
 * references), so they match what CDT paints where it does know the declaration.</p>
 *
 * <p>Off without removing the jar: Window &gt; Preferences &gt; General &gt; Startup and
 * Shutdown, or {@code -Declip.members=off}; the ALL_CAPS rule alone:
 * {@code -Declip.members.macros=off}.</p>
 */
public class MembersStartup implements IStartup {

	/** File name endings of the C and C++ editors. */
	private static final String[] TYPES = { ".c", ".h", ".cpp", ".cc", ".cxx", ".hpp", ".hh", ".hxx", ".inl" }; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$ //$NON-NLS-7$ //$NON-NLS-8$ //$NON-NLS-9$

	private static final String CDT_UI = "org.eclipse.cdt.ui"; //$NON-NLS-1$
	private static final String FIELD_KEY = "semanticHighlighting.field.color"; //$NON-NLS-1$
	private static final String MACRO_KEY = "semanticHighlighting.macroSubstitution.color"; //$NON-NLS-1$

	/** Without a CDT setting, on a dark editor: the field and macro colours of IntelliJ (#C77DBB, #B3AE60). */
	private static final RGB DARK_FIELD = new RGB(199, 125, 187);
	private static final RGB DARK_MACRO = new RGB(179, 174, 96);
	/** Without a CDT setting, on a light editor: CDT's field blue and a dark olive. */
	private static final RGB LIGHT_FIELD = new RGB(0, 0, 192);
	private static final RGB LIGHT_MACRO = new RGB(128, 96, 0);

	public void earlyStartup() {
		if ("off".equalsIgnoreCase(System.getProperty("eclip.members"))) { //$NON-NLS-1$ //$NON-NLS-2$
			return;
		}
		final boolean macros = !"off".equalsIgnoreCase(System.getProperty("eclip.members.macros")); //$NON-NLS-1$ //$NON-NLS-2$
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
					final ColorCache colors = new ColorCache(display);
					new EditorWatcher() {
						void install(ITextViewer viewer, String name) {
							if (!cType(name) || !(viewer instanceof ITextViewerExtension4)) {
								return;
							}
							// CDT's colour where it has one, else one for a dark and one for a light background
							Color[] field = { colors.get(pref(FIELD_KEY, DARK_FIELD)), colors.get(pref(FIELD_KEY, LIGHT_FIELD)) };
							Color[] macro = macros
									? new Color[] { colors.get(pref(MACRO_KEY, DARK_MACRO)), colors.get(pref(MACRO_KEY, LIGHT_MACRO)) }
									: null;
							new MemberColors(viewer, field, macro);
							debug("installed " + name, null); //$NON-NLS-1$
						}
					}.start(workbench);
				} catch (Throwable t) {
					// editors keep their own colours
				}
			}
		});
	}

	/** A colour of CDT's preferences ("r,g,b"), or the given one if CDT has none. */
	static RGB pref(String key, RGB fallback) {
		try {
			String v = Platform.getPreferencesService().getString(CDT_UI, key, null, null);
			if (v != null) {
				String[] p = v.split(","); //$NON-NLS-1$
				if (p.length == 3) {
					return new RGB(Integer.parseInt(p[0].trim()), Integer.parseInt(p[1].trim()), Integer.parseInt(p[2].trim()));
				}
			}
		} catch (Throwable t) {
			// no CDT, or a value in another form
		}
		return fallback;
	}

	/** -Declip.members.debug=&lt;file&gt; : appends what happened (for testing). */
	static void debug(String what, Object detail) {
		String file = System.getProperty("eclip.members.debug"); //$NON-NLS-1$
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

	private static boolean cType(String name) {
		String n = name == null ? "" : name.toLowerCase(); //$NON-NLS-1$
		for (int i = 0; i < TYPES.length; i++) {
			if (n.endsWith(TYPES[i])) {
				return true;
			}
		}
		return false;
	}

	/** Colours by value, made once and disposed with the display. */
	private static final class ColorCache {
		private final Display display;
		private final java.util.Map<RGB, Color> map = new java.util.HashMap<RGB, Color>();

		ColorCache(Display display) {
			this.display = display;
			display.disposeExec(new Runnable() {
				public void run() {
					for (Color c : map.values()) {
						c.dispose();
					}
				}
			});
		}

		Color get(RGB rgb) {
			Color c = map.get(rgb);
			if (c == null) {
				c = new Color(display, rgb);
				map.put(rgb, c);
			}
			return c;
		}
	}
}
