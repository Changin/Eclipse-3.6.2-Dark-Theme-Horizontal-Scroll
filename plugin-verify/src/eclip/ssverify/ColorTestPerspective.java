package eclip.ssverify;

import org.eclipse.ui.IFolderLayout;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IPerspectiveFactory;

/**
 * TEST ONLY (never shipped). Shows the three resource navigators and the colour
 * test view side by side so one screenshot covers all of them:
 * [Package Explorer / Navigator] [Project Explorer / colour test view] [editor].
 */
public class ColorTestPerspective implements IPerspectiveFactory {

	public void createInitialLayout(IPageLayout layout) {
		String editor = layout.getEditorArea();
		IFolderLayout left = layout.createFolder("eclip.left", IPageLayout.LEFT, 0.2f, editor); //$NON-NLS-1$
		left.addView("org.eclipse.jdt.ui.PackageExplorer"); //$NON-NLS-1$
		IFolderLayout mid = layout.createFolder("eclip.mid", IPageLayout.LEFT, 0.25f, editor); //$NON-NLS-1$
		mid.addView("org.eclipse.ui.navigator.ProjectExplorer"); //$NON-NLS-1$
		IFolderLayout leftBottom = layout.createFolder("eclip.leftBottom", IPageLayout.BOTTOM, 0.5f, "eclip.left"); //$NON-NLS-1$ //$NON-NLS-2$
		leftBottom.addView("org.eclipse.ui.views.ResourceNavigator"); //$NON-NLS-1$
		IFolderLayout midBottom = layout.createFolder("eclip.midBottom", IPageLayout.BOTTOM, 0.5f, "eclip.mid"); //$NON-NLS-1$ //$NON-NLS-2$
		midBottom.addView("eclip.ssverify.colorView"); //$NON-NLS-1$
	}
}
