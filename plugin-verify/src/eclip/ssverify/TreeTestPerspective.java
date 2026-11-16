package eclip.ssverify;

import org.eclipse.ui.IFolderLayout;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IPerspectiveFactory;
import org.eclipse.ui.PlatformUI;

/**
 * TEST ONLY (never shipped). The explorer trees side by side for the Shift + wheel tree
 * test: [Package Explorer / Navigator] [Project Explorer / C/C++ Projects] [editor over a
 * tree with columns]. Without CDT a tree with short rows (narrower than its view,
 * {@link ShortTreeView}) takes the place of C/C++ Projects.
 */
public class TreeTestPerspective implements IPerspectiveFactory {

	static final String CVIEW = "org.eclipse.cdt.ui.CView"; //$NON-NLS-1$

	public void createInitialLayout(IPageLayout layout) {
		String editor = layout.getEditorArea();
		IFolderLayout left = layout.createFolder("eclip.tleft", IPageLayout.LEFT, 0.2f, editor); //$NON-NLS-1$
		left.addView("org.eclipse.jdt.ui.PackageExplorer"); //$NON-NLS-1$
		IFolderLayout mid = layout.createFolder("eclip.tmid", IPageLayout.LEFT, 0.25f, editor); //$NON-NLS-1$
		mid.addView("org.eclipse.ui.navigator.ProjectExplorer"); //$NON-NLS-1$
		IFolderLayout leftBottom = layout.createFolder("eclip.tleftBottom", IPageLayout.BOTTOM, 0.5f, "eclip.tleft"); //$NON-NLS-1$ //$NON-NLS-2$
		leftBottom.addView("org.eclipse.ui.views.ResourceNavigator"); //$NON-NLS-1$
		IFolderLayout midBottom = layout.createFolder("eclip.tmidBottom", IPageLayout.BOTTOM, 0.5f, "eclip.tmid"); //$NON-NLS-1$ //$NON-NLS-2$
		if (PlatformUI.getWorkbench().getViewRegistry().find(CVIEW) != null) {
			midBottom.addView(CVIEW);
		} else {
			midBottom.addView(ShortTreeView.ID);
		}
		IFolderLayout bottom = layout.createFolder("eclip.tbottom", IPageLayout.BOTTOM, 0.55f, editor); //$NON-NLS-1$
		bottom.addView(ColumnTreeView.ID);
	}
}
