package eclip.ssverify;

import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.TreeViewerColumn;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.part.ViewPart;

/**
 * TEST ONLY (never shipped). A tree with columns (like Problems) that is wider than its
 * view, for the Shift + wheel tree test: SWT keeps its scroll bars on an extra window
 * and moves the tree and the column titles inside it.
 */
public class ColumnTreeView extends ViewPart {

	static final String ID = "eclip.ssverify.columnTreeView"; //$NON-NLS-1$

	public void createPartControl(Composite parent) {
		TreeViewer v = new TreeViewer(parent, SWT.SINGLE | SWT.H_SCROLL | SWT.V_SCROLL | SWT.FULL_SELECTION);
		v.getTree().setHeaderVisible(true);
		v.getTree().setLinesVisible(true);
		String[] titles = { "Description", "Resource", "Path", "Location" }; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
		for (int i = 0; i < titles.length; i++) {
			final int col = i;
			TreeViewerColumn c = new TreeViewerColumn(v, SWT.LEFT);
			c.getColumn().setText(titles[i]);
			c.getColumn().setWidth(600);
			c.setLabelProvider(new ColumnLabelProvider() {
				public String getText(Object e) {
					return e + " column " + (col + 1); //$NON-NLS-1$
				}
			});
		}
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
		v.setInput(this);
		getSite().setSelectionProvider(v);
	}

	public void setFocus() {
	}
}
