package eclip.ssverify;

import java.io.FileWriter;
import java.io.PrintWriter;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.internal.win32.OS;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;

/**
 * TEST ONLY (never shipped). Writes every visible tool bar of a shell with the
 * screen position, style and state of its items, so the drop-down arrows can be
 * measured on screenshots. Can also show one drop-down button as hot (hovered)
 * without moving the mouse, via TB_SETHOTITEM.
 */
final class ToolBarDump {

	static void dump(Shell shell, String path, String label) {
		try {
			PrintWriter w = new PrintWriter(new FileWriter(path, true));
			try {
				Rectangle sb = shell.getBounds();
				w.println("=== " + label + " shell=" + sb.x + "," + sb.y + "," + sb.width + "," + sb.height); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
				walk(shell, w);
			} finally {
				w.close();
			}
		} catch (Throwable t) {
			// test helper only
		}
	}

	/** Makes the first drop-down button of the top-most, left-most tool bar hot. Returns a description. */
	static String setHot(Shell shell) {
		ToolBar[] best = new ToolBar[1];
		find(shell, best);
		if (best[0] == null) {
			return "no tool bar with a drop-down item"; //$NON-NLS-1$
		}
		ToolItem[] items = best[0].getItems();
		for (int i = 0; i < items.length; i++) {
			if ((items[i].getStyle() & SWT.DROP_DOWN) != 0) {
				OS.SendMessage(best[0].handle, OS.TB_SETHOTITEM, i, 0);
				return "hot: index " + i + " '" + items[i].getToolTipText() + "'"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
			}
		}
		return "none"; //$NON-NLS-1$
	}

	private static void find(Control c, ToolBar[] best) {
		if (c instanceof ToolBar && c.isVisible() && hasDropDown((ToolBar) c)) {
			Point p = c.toDisplay(0, 0);
			if (best[0] == null) {
				best[0] = (ToolBar) c;
			} else {
				Point q = best[0].toDisplay(0, 0);
				if (p.y < q.y || (p.y == q.y && p.x < q.x)) {
					best[0] = (ToolBar) c;
				}
			}
		}
		if (c instanceof Composite) {
			Control[] kids = ((Composite) c).getChildren();
			for (int i = 0; i < kids.length; i++) {
				find(kids[i], best);
			}
		}
	}

	private static boolean hasDropDown(ToolBar t) {
		ToolItem[] items = t.getItems();
		for (int i = 0; i < items.length; i++) {
			if ((items[i].getStyle() & SWT.DROP_DOWN) != 0) {
				return true;
			}
		}
		return false;
	}

	private static void walk(Control c, PrintWriter w) {
		if (c instanceof ToolBar && c.isVisible()) {
			ToolBar t = (ToolBar) c;
			Point p = t.toDisplay(0, 0);
			Rectangle ca = t.getClientArea();
			RGB bg = t.getBackground().getRGB();
			int hot = OS.SendMessage(t.handle, OS.TB_GETHOTITEM, 0, 0);
			w.println("TOOLBAR at=" + p.x + "," + p.y + " size=" + ca.width + "x" + ca.height //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
					+ " bg=" + bg.red + "," + bg.green + "," + bg.blue + " hot=" + hot); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
			ToolItem[] items = t.getItems();
			for (int i = 0; i < items.length; i++) {
				ToolItem it = items[i];
				int s = it.getStyle();
				String kind = (s & SWT.DROP_DOWN) != 0 ? "DROP_DOWN" : (s & SWT.SEPARATOR) != 0 ? "SEPARATOR" //$NON-NLS-1$ //$NON-NLS-2$
						: (s & SWT.CHECK) != 0 ? "CHECK" : (s & SWT.RADIO) != 0 ? "RADIO" : "PUSH"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
				Rectangle b = it.getBounds();
				Point q = t.toDisplay(b.x, b.y);
				w.println("  [" + i + "] " + kind + " at=" + q.x + "," + q.y + " size=" + b.width + "x" + b.height //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
						+ " enabled=" + it.getEnabled() + " tip='" + it.getToolTipText() + "' text='" + it.getText() + "'"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
			}
		}
		if (c instanceof Composite) {
			Control[] kids = ((Composite) c).getChildren();
			for (int i = 0; i < kids.length; i++) {
				walk(kids[i], w);
			}
		}
	}
}
