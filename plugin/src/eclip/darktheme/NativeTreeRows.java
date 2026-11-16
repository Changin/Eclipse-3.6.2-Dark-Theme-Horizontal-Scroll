package eclip.darktheme;

import org.eclipse.swt.internal.win32.OS;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.swt.widgets.Widget;

/**
 * Windows only: steps through the rows of a tree in screen order by asking the
 * native tree view for the next visible item. Each step costs one message no
 * matter how many siblings an item has, and in virtual trees only the rows that
 * are walked get a TreeItem.
 *
 * <p>Uses SWT's internal win32 bindings (32-bit signatures). Callers must catch
 * Throwable and fall back to the public API when this class fails to link.</p>
 */
final class NativeTreeRows {

	private NativeTreeRows() {
	}

	/** The row shown below {@code item}, or null after the last row. */
	static TreeItem nextVisible(Tree tree, TreeItem item) {
		int next = OS.SendMessage(tree.handle, OS.TVM_GETNEXTITEM, OS.TVGN_NEXTVISIBLE, item.handle);
		if (next == 0) {
			return null;
		}
		Widget w = tree.getDisplay().findWidget(tree.handle, next);
		return w instanceof TreeItem ? (TreeItem) w : null;
	}
}
