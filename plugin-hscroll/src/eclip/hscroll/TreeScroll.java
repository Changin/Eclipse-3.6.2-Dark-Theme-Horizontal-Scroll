package eclip.hscroll;

import java.lang.reflect.Method;

import org.eclipse.swt.internal.win32.OS;
import org.eclipse.swt.widgets.ScrollBar;
import org.eclipse.swt.widgets.Scrollable;
import org.eclipse.swt.widgets.Tree;

/**
 * Windows only: scrolls a tree sideways or vertically by sending the same Win32 scroll
 * messages that Windows itself sends when the user moves the scroll box.
 *
 * <p>Which window owns the scroll bars depends on how the tree is drawn. A tree that
 * Windows draws (Navigator) scrolls itself. A tree with columns, or one whose labels
 * the application draws (Package Explorer and Project Explorer, which show styled
 * labels), sits inside an extra window that SWT creates; that window owns the scroll
 * bars and SWT moves the tree inside it. SWT's {@code Scrollable.scrolledHandle()}
 * names that window (it is the window SWT's own ScrollBar methods use); the method is
 * package private, so it is called by reflection. Either way the message goes through
 * SWT's own scroll handling, so the tree moves and the scroll bar's selection
 * listeners are told, exactly as when the user drags the scroll box.</p>
 *
 * <p>Uses SWT's internal win32 bindings (32-bit signatures). Callers must catch
 * Throwable: with a 64-bit SWT the window handle is a long, so this class fails before
 * it changes anything, and the caller then stops using it.</p>
 */
final class TreeScroll {

	private static Method scrolledHandle;

	private TreeScroll() {
	}

	/** Scrolls {@code tree} so that its horizontal scroll bar {@code bar} is at {@code x}. */
	static void scrollTo(Tree tree, ScrollBar bar, int x) throws Exception {
		int hwnd = scrolledHandle(tree);
		// The scroll box goes first: SWT's handler for the extra window reads the new
		// position from the scroll bar, a tree that Windows draws reads it from the message.
		bar.setSelection(x);
		OS.SendMessage(hwnd, OS.WM_HSCROLL, ((x & 0xFFFF) << 16) | OS.SB_THUMBPOSITION, 0);
	}

	/**
	 * Scrolls {@code tree} vertically so that its vertical scroll bar {@code bar} is at
	 * {@code y} (in scroll bar units, i.e. item index for a plain tree).
	 * Sends WM_VSCROLL SB_THUMBPOSITION the same way Windows does when the user drops
	 * the vertical scroll box, so the tree redraws its rows.
	 */
	static void scrollVTo(Tree tree, ScrollBar bar, int y) throws Exception {
		int hwnd = scrolledHandle(tree);
		bar.setSelection(y);
		OS.SendMessage(hwnd, OS.WM_VSCROLL, ((y & 0xFFFF) << 16) | OS.SB_THUMBPOSITION, 0);
	}

	private static int scrolledHandle(Tree tree) throws Exception {
		if (scrolledHandle == null) {
			Method m = Scrollable.class.getDeclaredMethod("scrolledHandle", new Class[0]); //$NON-NLS-1$
			m.setAccessible(true);
			scrolledHandle = m;
		}
		return ((Integer) scrolledHandle.invoke(tree, new Object[0])).intValue();
	}
}
