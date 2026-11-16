package eclip.ssverify;

import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IPerspectiveFactory;

/**
 * TEST ONLY (never shipped). The IO table test view over most of the window, the editor
 * at the right, so one screenshot shows all four test tables.
 */
public class IoTestPerspective implements IPerspectiveFactory {

	public void createInitialLayout(IPageLayout layout) {
		layout.addView(IoTableTestView.ID, IPageLayout.LEFT, 0.82f, layout.getEditorArea());
	}
}
