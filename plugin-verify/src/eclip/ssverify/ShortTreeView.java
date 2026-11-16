package eclip.ssverify;

import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.part.ViewPart;

/**
 * TEST ONLY (never shipped). A tree whose rows are narrower than the view (no horizontal
 * scroll bar) but taller (vertical scrolling), drawn by Windows, for the Shift + wheel
 * tree test: Shift + wheel must not scroll it at all.
 */
public class ShortTreeView extends ViewPart {

	static final String ID = "eclip.ssverify.shortTreeView"; //$NON-NLS-1$

	public void createPartControl(Composite parent) {
		TreeViewer v = new TreeViewer(parent, SWT.SINGLE | SWT.H_SCROLL | SWT.V_SCROLL);
		v.setContentProvider(new ITreeContentProvider() {
			public Object[] getElements(Object input) {
				String[] rows = new String[60];
				for (int i = 0; i < rows.length; i++) {
					rows[i] = (i < 9 ? "row 0" : "row ") + (i + 1); //$NON-NLS-1$ //$NON-NLS-2$
				}
				return rows;
			}

			public Object[] getChildren(Object e) {
				return new Object[0];
			}

			public Object getParent(Object e) {
				return null;
			}

			public boolean hasChildren(Object e) {
				return false;
			}

			public void dispose() {
			}

			public void inputChanged(Viewer viewer, Object oldInput, Object newInput) {
			}
		});
		v.setLabelProvider(new LabelProvider());
		v.setInput(this);
		getSite().setSelectionProvider(v);
	}

	public void setFocus() {
	}
}
