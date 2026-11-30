package eclip.recentfiles;

import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWindowListener;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;

/**
 * Starts recording which files are opened (an editor becoming active puts its file at the
 * top of {@link RecentFiles}); the list itself is shown by {@link OpenRecentFilesHandler}.
 *
 * <p>Off without removing the jar: Window &gt; Preferences &gt; General &gt; Startup and
 * Shutdown (Ctrl+Alt+E then lists only what was recorded before).</p>
 */
public class RecentFilesStartup implements IStartup, IPartListener2, IWindowListener {

	public void earlyStartup() {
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
					workbench.addWindowListener(RecentFilesStartup.this);
					IWorkbenchWindow[] windows = workbench.getWorkbenchWindows();
					for (int i = 0; i < windows.length; i++) {
						hook(windows[i]);
					}
				} catch (Throwable t) {
					// nothing is recorded
				}
			}
		});
	}

	private void hook(IWorkbenchWindow window) {
		window.getPartService().addPartListener(this);
		IWorkbenchPage page = window.getActivePage();
		if (page != null && page.getActiveEditor() != null) {
			record(page.getActiveEditor());
		}
	}

	private static void record(IWorkbenchPart part) {
		try {
			if (part instanceof IEditorPart) {
				RecentFiles.record((IEditorPart) part);
			}
		} catch (Throwable t) {
			// not recorded
		}
	}

	public void partActivated(IWorkbenchPartReference ref) {
		record(ref.getPart(false));
	}

	public void partInputChanged(IWorkbenchPartReference ref) {
		IWorkbenchPart part = ref.getPart(false);
		if (part != null && part.getSite().getPage().getActivePart() == part) {
			record(part);
		}
	}

	public void partBroughtToTop(IWorkbenchPartReference ref) {
	}

	public void partClosed(IWorkbenchPartReference ref) {
	}

	public void partDeactivated(IWorkbenchPartReference ref) {
	}

	public void partOpened(IWorkbenchPartReference ref) {
	}

	public void partHidden(IWorkbenchPartReference ref) {
	}

	public void partVisible(IWorkbenchPartReference ref) {
	}

	public void windowOpened(IWorkbenchWindow window) {
		hook(window);
	}

	public void windowActivated(IWorkbenchWindow window) {
	}

	public void windowDeactivated(IWorkbenchWindow window) {
	}

	public void windowClosed(IWorkbenchWindow window) {
	}
}
