package eclip.recentfiles;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;

/** Navigate &gt; Recent Files... (Ctrl+Alt+E): shows {@link RecentFilesPopup}. */
public class OpenRecentFilesHandler extends AbstractHandler {

	public Object execute(ExecutionEvent event) {
		IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
		if (window == null) {
			IWorkbenchWindow[] all = PlatformUI.getWorkbench().getWorkbenchWindows();
			window = all.length > 0 ? all[0] : null;
		}
		if (window != null && window.getActivePage() != null) {
			new RecentFilesPopup(window).open();
		}
		return null;
	}
}
