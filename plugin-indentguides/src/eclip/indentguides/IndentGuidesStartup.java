package eclip.indentguides;

import org.eclipse.jface.text.ITextViewer;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.PlatformUI;

/**
 * Indent guides: thin vertical lines in the indentation of every text editor, one per
 * indent level, so the extent of nested blocks is easy to follow.
 *
 * <p>Off without removing the jar: Window &gt; Preferences &gt; General &gt; Startup and
 * Shutdown, or {@code -Declip.indentguides=off}.</p>
 */
public class IndentGuidesStartup implements IStartup {

	/** On a dark editor: #393B40, one step above the IntelliJ dark editor background. */
	private static final RGB DARK = new RGB(57, 59, 64);
	/** On a light editor: a light grey. */
	private static final RGB LIGHT = new RGB(220, 220, 220);
	/** The guide of the caret's block on a dark editor: #4E5157, two steps above the background. */
	private static final RGB DARK_ACTIVE = new RGB(78, 81, 87);
	/** The guide of the caret's block on a light editor. */
	private static final RGB LIGHT_ACTIVE = new RGB(170, 170, 170);

	public void earlyStartup() {
		if ("off".equalsIgnoreCase(System.getProperty("eclip.indentguides"))) { //$NON-NLS-1$ //$NON-NLS-2$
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
					final Color dark = new Color(display, DARK);
					final Color light = new Color(display, LIGHT);
					final Color darkActive = new Color(display, DARK_ACTIVE);
					final Color lightActive = new Color(display, LIGHT_ACTIVE);
					display.disposeExec(new Runnable() {
						public void run() {
							dark.dispose();
							light.dispose();
							darkActive.dispose();
							lightActive.dispose();
						}
					});
					new EditorWatcher() {
						void install(ITextViewer viewer, String name) {
							StyledText text = viewer.getTextWidget();
							new IndentGuides(text, dark, darkActive, light, lightActive);
						}
					}.start(workbench);
				} catch (Throwable t) {
					// editors stay without guides
				}
			}
		});
	}
}
