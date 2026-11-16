package eclip.hscroll;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.PlatformUI;

/**
 * Installs {@link ShiftWheelScroller} once the workbench is up.
 *
 * <p>Eclipse lists this plug-in under Window &gt; Preferences &gt; General &gt;
 * Startup and Shutdown, where it can be switched off without removing the jar.</p>
 */
public class ShiftWheelStartup implements IStartup {

	public void earlyStartup() {
		final Display display;
		try {
			display = PlatformUI.getWorkbench().getDisplay();
		} catch (Throwable t) {
			return;
		}
		if (display == null || display.isDisposed()) {
			return;
		}
		display.asyncExec(new Runnable() {
			public void run() {
				try {
					if (!display.isDisposed()) {
						display.addFilter(SWT.MouseWheel, new ShiftWheelScroller());
					}
				} catch (Throwable t) {
					// without the filter Eclipse keeps its normal wheel behaviour
				}
			}
		});
	}
}
