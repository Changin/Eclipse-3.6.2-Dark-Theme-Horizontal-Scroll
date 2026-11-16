package eclip.ssverify;

import org.eclipse.ui.IFolderLayout;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IPerspectiveFactory;

/**
 * TEST ONLY (never shipped). The native widget test view on the left, the form test
 * view on the right and the Problems and Properties views under the editor, so one
 * screenshot covers the column titles, grid lines, date fields, sliders and forms.
 */
public class WidgetTestPerspective implements IPerspectiveFactory {

	public void createInitialLayout(IPageLayout layout) {
		String editor = layout.getEditorArea();
		IFolderLayout left = layout.createFolder("eclip.wleft", IPageLayout.LEFT, 0.3f, editor); //$NON-NLS-1$
		left.addView("eclip.ssverify.widgetView"); //$NON-NLS-1$
		IFolderLayout right = layout.createFolder("eclip.wright", IPageLayout.RIGHT, 0.55f, editor); //$NON-NLS-1$
		right.addView("eclip.ssverify.formsView"); //$NON-NLS-1$
		IFolderLayout bottom = layout.createFolder("eclip.wbottom", IPageLayout.BOTTOM, 0.55f, editor); //$NON-NLS-1$
		bottom.addView(IPageLayout.ID_PROBLEM_VIEW);
		IFolderLayout bottomRight = layout.createFolder("eclip.wbottomRight", IPageLayout.RIGHT, 0.5f, "eclip.wbottom"); //$NON-NLS-1$ //$NON-NLS-2$
		bottomRight.addView(IPageLayout.ID_PROP_SHEET);
	}
}
