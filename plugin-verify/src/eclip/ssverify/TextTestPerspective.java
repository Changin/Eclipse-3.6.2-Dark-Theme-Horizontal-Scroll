package eclip.ssverify;

import org.eclipse.ui.IFolderLayout;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IPerspectiveFactory;

/**
 * TEST ONLY (never shipped). The black text test view on the left, the editor (and with it the
 * status line fields "Writable", "Smart Insert", "line : column") on the right.
 */
public class TextTestPerspective implements IPerspectiveFactory {

	public void createInitialLayout(IPageLayout layout) {
		String editor = layout.getEditorArea();
		IFolderLayout left = layout.createFolder("eclip.tleft", IPageLayout.LEFT, 0.42f, editor); //$NON-NLS-1$
		left.addView(BlackTextTestView.ID);
	}
}
