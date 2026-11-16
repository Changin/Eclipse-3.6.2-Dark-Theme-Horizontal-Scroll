package eclip.ssverify;

import org.eclipse.ui.IFolderLayout;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IPerspectiveFactory;
import org.eclipse.ui.IPlaceholderFolderLayout;

/**
 * TEST ONLY (never shipped). Real views with input fields (Task List "Find" box,
 * Error Log filter) on the left, the input/table test view on the right and two
 * Console views (a build-tool-like console and a framework-like console) side by side
 * under the editor, so one screenshot covers all of them.
 */
public class ConsoleTestPerspective implements IPerspectiveFactory {

	static final String CONSOLE = "org.eclipse.ui.console.ConsoleView"; //$NON-NLS-1$

	public void createInitialLayout(IPageLayout layout) {
		String editor = layout.getEditorArea();
		IFolderLayout left = layout.createFolder("eclip.left", IPageLayout.LEFT, 0.2f, editor); //$NON-NLS-1$
		left.addView("org.eclipse.mylyn.tasks.ui.views.tasks"); //$NON-NLS-1$
		IFolderLayout leftBottom = layout.createFolder("eclip.leftBottom", IPageLayout.BOTTOM, 0.5f, "eclip.left"); //$NON-NLS-1$ //$NON-NLS-2$
		leftBottom.addView("org.eclipse.pde.runtime.LogView"); //$NON-NLS-1$
		IFolderLayout right = layout.createFolder("eclip.right", IPageLayout.RIGHT, 0.72f, editor); //$NON-NLS-1$
		right.addView("eclip.ssverify.inputView"); //$NON-NLS-1$
		IFolderLayout bottom = layout.createFolder("eclip.bottom", IPageLayout.BOTTOM, 0.45f, editor); //$NON-NLS-1$
		bottom.addView(CONSOLE);
		IPlaceholderFolderLayout bottomRight = layout.createPlaceholderFolder("eclip.bottomRight", //$NON-NLS-1$
				IPageLayout.RIGHT, 0.5f, "eclip.bottom"); //$NON-NLS-1$
		bottomRight.addPlaceholder(CONSOLE + ":*"); //$NON-NLS-1$
	}
}
