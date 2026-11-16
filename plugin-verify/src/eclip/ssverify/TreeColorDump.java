package eclip.ssverify;

import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Map;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.LineStyleEvent;
import org.eclipse.swt.custom.LineStyleListener;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Spinner;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;

/**
 * TEST ONLY (never shipped). Writes every visible tree of a shell with the text
 * colours its items currently carry (item level, cell level, styled ranges) and
 * their screen positions, so screenshots can be measured at the right pixels.
 */
final class TreeColorDump {

	private static final String STYLE_KEY_0 = "org.eclipse.jfacestyled_label_key_0"; //$NON-NLS-1$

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

	private static void walk(Control c, PrintWriter w) {
		Object tag = c.getData("eclip.test.view"); //$NON-NLS-1$
		if (tag != null && c.isVisible()) {
			// every tagged control: where it is, so screenshots can be measured there
			Point p = c.toDisplay(0, 0);
			Point z = c.getSize();
			String cls = c.getClass().getName();
			w.println("TAG " + tag + " " + cls.substring(cls.lastIndexOf('.') + 1) //$NON-NLS-1$ //$NON-NLS-2$
					+ " at=" + p.x + "," + p.y + " size=" + z.x + "x" + z.y //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
					+ " bg=" + rgb(c.getBackground()) + " fg=" + rgb(c.getForeground())); //$NON-NLS-1$ //$NON-NLS-2$
		}
		// text the owner may draw black: status line labels, group titles, tool bar button text
		if (c instanceof org.eclipse.swt.custom.CLabel && c.isVisible()) {
			Point p = c.toDisplay(0, 0);
			Point z = c.getSize();
			w.println("CLABEL \"" + ((org.eclipse.swt.custom.CLabel) c).getText() + "\" at=" + p.x + "," + p.y //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
					+ " size=" + z.x + "x" + z.y + " fg=" + rgb(c.getForeground()) + " bg=" + rgb(c.getBackground()) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
					+ " parent=" + c.getParent().getClass().getName()); //$NON-NLS-1$
		} else if (c instanceof org.eclipse.swt.widgets.Group && c.isVisible()) {
			Point p = c.toDisplay(0, 0);
			Point z = c.getSize();
			String text = ((org.eclipse.swt.widgets.Group) c).getText();
			org.eclipse.swt.graphics.GC gc = new org.eclipse.swt.graphics.GC(c);
			gc.setFont(c.getFont());
			Point e = gc.textExtent(text);
			gc.dispose();
			w.println("GROUP \"" + text + "\" at=" + p.x + "," + p.y + " size=" + z.x + "x" + z.y //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
					+ " title=" + e.x + "x" + e.y + " fg=" + rgb(c.getForeground()) + " bg=" + rgb(c.getBackground())); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
		} else if (c instanceof org.eclipse.swt.widgets.ToolBar && c.isVisible()) {
			org.eclipse.swt.widgets.ToolItem[] items = ((org.eclipse.swt.widgets.ToolBar) c).getItems();
			// where its NM_CUSTOMDRAW goes (window procedure of the parent window) and the theme's marks
			int parentHwnd = org.eclipse.swt.internal.win32.OS.GetParent(c.handle);
			w.println("TOOLBAR " + c.getData("eclip.test.view") + " items=" + items.length //$NON-NLS-1$ //$NON-NLS-2$
					+ " mark=" + c.getData("eclip.darktheme.darkText.toolBar") //$NON-NLS-1$ //$NON-NLS-2$
					+ " wait=" + c.getData("eclip.darktheme.darkText.toolBarWait") //$NON-NLS-1$ //$NON-NLS-2$
					+ " parent=" + c.getParent().getClass().getName() //$NON-NLS-1$
					+ " parentIsWindowParent=" + (parentHwnd == c.getParent().handle) //$NON-NLS-1$
					+ " parentProc=" + Integer.toHexString(org.eclipse.swt.internal.win32.OS.GetWindowLongPtr(parentHwnd, //$NON-NLS-1$
							org.eclipse.swt.internal.win32.OS.GWLP_WNDPROC))
					+ " style=" + Integer.toHexString(org.eclipse.swt.internal.win32.OS.GetWindowLong(c.handle, //$NON-NLS-1$
							org.eclipse.swt.internal.win32.OS.GWL_STYLE)));
			for (int i = 0; i < items.length; i++) {
				if (items[i].getText().length() == 0) {
					continue;
				}
				Rectangle b = items[i].getBounds();
				Point p = c.toDisplay(b.x, b.y);
				w.println("TOOLITEM \"" + items[i].getText() + "\" at=" + p.x + "," + p.y + " size=" + b.width + "x" + b.height //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
						+ " selected=" + items[i].getSelection() + " enabled=" + items[i].getEnabled() //$NON-NLS-1$ //$NON-NLS-2$
						+ " barBg=" + rgb(c.getBackground()) + " bar=" + c.getData("eclip.test.view")); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
			}
		}
		if (c instanceof Tree) {
			dumpTree((Tree) c, w);
		} else if (c instanceof Table) {
			dumpTable((Table) c, w);
		} else if (c instanceof StyledText) {
			dumpStyledText((StyledText) c, w);
		} else if (c instanceof Text || c instanceof Combo || c instanceof Spinner) {
			dumpInput(c, w);
		} else if (c instanceof org.eclipse.swt.custom.CCombo && c.isVisible()) {
			Point p = c.toDisplay(0, 0);
			Point z = c.getSize();
			String list = "?"; //$NON-NLS-1$
			try {
				java.lang.reflect.Field f = org.eclipse.swt.custom.CCombo.class.getDeclaredField("list"); //$NON-NLS-1$
				f.setAccessible(true);
				Control l = (Control) f.get(c);
				list = l == null ? "null" : rgb(l.getBackground()) + "/" + rgb(l.getForeground()); //$NON-NLS-1$ //$NON-NLS-2$
			} catch (Throwable t) {
				list = "(" + t + ")"; //$NON-NLS-1$ //$NON-NLS-2$
			}
			String parts = ""; //$NON-NLS-1$
			String[] names = { "text", "arrow" }; //$NON-NLS-1$ //$NON-NLS-2$
			for (int i = 0; i < names.length; i++) {
				try {
					java.lang.reflect.Field f = org.eclipse.swt.custom.CCombo.class.getDeclaredField(names[i]);
					f.setAccessible(true);
					Control k = (Control) f.get(c);
					parts += " " + names[i] + "=" + rgb(k.getBackground()) + "/" + rgb(k.getForeground()) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
							+ " watched=" + k.getData("eclip.darktheme.cellControl") + " paintHooked=" + k.isListening(SWT.Paint) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
							+ " visible=" + k.isVisible(); //$NON-NLS-1$
				} catch (Throwable t) {
					parts += " " + names[i] + "=(" + t + ")"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
				}
			}
			w.println("CCOMBO " + c.getData("eclip.test.view") //$NON-NLS-1$ //$NON-NLS-2$
					+ " at=" + p.x + "," + p.y + " size=" + z.x + "x" + z.y //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
					+ " bg=" + rgb(c.getBackground()) + " fg=" + rgb(c.getForeground()) + " listBg/Fg=" + list //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
					+ " watched=" + c.getData("eclip.darktheme.cellControl") + parts); //$NON-NLS-1$ //$NON-NLS-2$
		} else if (c instanceof Button && c.isVisible()) {
			int s = c.getStyle();
			Point p = c.toDisplay(0, 0);
			Point z = c.getSize();
			w.println("BUTTON " + c.getData("eclip.test.view") //$NON-NLS-1$ //$NON-NLS-2$
					+ " at=" + p.x + "," + p.y + " size=" + z.x + "x" + z.y //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
					+ " kind=" + ((s & SWT.CHECK) != 0 ? "check" : (s & SWT.RADIO) != 0 ? "radio" : (s & SWT.PUSH) != 0 ? "push" : (s & SWT.ARROW) != 0 ? "arrow" : "other") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
					+ " enabled=" + c.isEnabled() + " fg=" + rgb(c.getForeground()) + " bg=" + rgb(c.getBackground()) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
					+ " text=\"" + ((Button) c).getText() + "\""); //$NON-NLS-1$ //$NON-NLS-2$
		}
		if (c instanceof Composite) {
			Control[] kids = ((Composite) c).getChildren();
			for (int i = 0; i < kids.length; i++) {
				walk(kids[i], w);
			}
		}
	}

	private static void dumpTree(Tree t, PrintWriter w) {
		if (!t.isVisible()) {
			return;
		}
		Object name = t.getData("eclip.test.view"); //$NON-NLS-1$
		Point p = t.toDisplay(0, 0);
		Rectangle ca = t.getClientArea();
		StringBuffer cols = new StringBuffer();
		int[] order = t.getColumnOrder();
		for (int i = 0; i < order.length; i++) {
			cols.append(i > 0 ? "|" : "").append(t.getColumn(order[i]).getWidth()); //$NON-NLS-1$ //$NON-NLS-2$
		}
		w.println("TREE " + name + " at=" + p.x + "," + p.y + " size=" + ca.width + "x" + ca.height //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
				+ " bg=" + rgb(t.getBackground()) + " fg=" + rgb(t.getForeground()) //$NON-NLS-1$ //$NON-NLS-2$
				+ " erase=" + t.isListening(SWT.EraseItem) + " paint=" + t.isListening(SWT.PaintItem) //$NON-NLS-1$ //$NON-NLS-2$
				+ " header=" + t.getHeaderVisible() + "/" + t.getHeaderHeight() + " lines=" + t.getLinesVisible() //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
				+ " itemH=" + t.getItemHeight() + " border=" + ((t.getStyle() & SWT.BORDER) != 0) + " cols=" + cols); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
		TreeItem[] items = t.getItems();
		for (int i = 0; i < items.length; i++) {
			dumpItem(t, items[i], w, 1);
		}
	}

	private static void dumpItem(Tree t, TreeItem it, PrintWriter w, int depth) {
		Rectangle b = it.getBounds();
		Point p = t.toDisplay(b.x, b.y);
		StringBuffer sb = new StringBuffer();
		for (int i = 0; i < depth; i++) {
			sb.append("  "); //$NON-NLS-1$
		}
		sb.append('"').append(it.getText()).append('"');
		sb.append(" at=").append(p.x).append(',').append(p.y).append(" size=").append(b.width).append('x').append(b.height); //$NON-NLS-1$ //$NON-NLS-2$
		sb.append(" item=").append(rgb(it.getForeground())); //$NON-NLS-1$
		sb.append(" cell0=").append(rgb(it.getForeground(0))); //$NON-NLS-1$
		sb.append(" bg0=").append(rgb(it.getBackground(0))); //$NON-NLS-1$
		sb.append(" itemBg=").append(rgb(it.getBackground())); //$NON-NLS-1$
		int cols = Math.max(1, t.getColumnCount());
		for (int c = 0; c < cols && t.getColumnCount() > 0; c++) {
			Rectangle cb = it.getBounds(c);
			Point cp = t.toDisplay(cb.x, cb.y);
			sb.append(" c").append(c).append('=').append(rgb(it.getForeground(c))).append('/').append(rgb(it.getBackground(c))) //$NON-NLS-1$
					.append('@').append(cp.x).append(',').append(cp.y).append(',').append(cb.width).append(',').append(cb.height)
					.append("\"").append(it.getText(c)).append("\""); //$NON-NLS-1$ //$NON-NLS-2$
		}
		Object ranges = it.getData(STYLE_KEY_0);
		if (ranges instanceof StyleRange[]) {
			StyleRange[] r = (StyleRange[]) ranges;
			for (int i = 0; i < r.length; i++) {
				sb.append(" [").append(r[i].start).append('+').append(r[i].length); //$NON-NLS-1$
				sb.append(" fg=").append(rgb(r[i].foreground)).append(" bg=").append(rgb(r[i].background)).append(']'); //$NON-NLS-1$ //$NON-NLS-2$
			}
		}
		w.println(sb.toString());
		if (it.getExpanded()) {
			TreeItem[] kids = it.getItems();
			for (int i = 0; i < kids.length; i++) {
				dumpItem(t, kids[i], w, depth + 1);
			}
		}
	}

	private static void dumpTable(Table t, PrintWriter w) {
		if (!t.isVisible()) {
			return;
		}
		Object name = t.getData("eclip.test.view"); //$NON-NLS-1$
		Point p = t.toDisplay(0, 0);
		Rectangle ca = t.getClientArea();
		StringBuffer cols = new StringBuffer();
		int[] order = t.getColumnOrder();
		for (int i = 0; i < order.length; i++) {
			cols.append(i > 0 ? "|" : "").append(t.getColumn(order[i]).getWidth()); //$NON-NLS-1$ //$NON-NLS-2$
		}
		w.println("TABLE " + name + " at=" + p.x + "," + p.y + " size=" + ca.width + "x" + ca.height //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
				+ " bg=" + rgb(t.getBackground()) + " fg=" + rgb(t.getForeground()) //$NON-NLS-1$ //$NON-NLS-2$
				+ " erase=" + t.isListening(SWT.EraseItem) + " paint=" + t.isListening(SWT.PaintItem) //$NON-NLS-1$ //$NON-NLS-2$
				+ " header=" + t.getHeaderVisible() + "/" + t.getHeaderHeight() + " lines=" + t.getLinesVisible() //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
				+ " itemH=" + t.getItemHeight() + " border=" + ((t.getStyle() & SWT.BORDER) != 0) + " cols=" + cols); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
		int n = Math.min(t.getItemCount(), 30);
		for (int i = 0; i < n; i++) {
			TableItem it = t.getItem(i);
			Rectangle b = it.getBounds(0);
			Point q = t.toDisplay(b.x, b.y);
			StringBuffer sb = new StringBuffer("  "); //$NON-NLS-1$
			sb.append('"').append(it.getText()).append('"');
			sb.append(" at=").append(q.x).append(',').append(q.y).append(" size=").append(b.width).append('x').append(b.height); //$NON-NLS-1$ //$NON-NLS-2$
			sb.append(" item=").append(rgb(it.getForeground())); //$NON-NLS-1$
			sb.append(" cell0=").append(rgb(it.getForeground(0))); //$NON-NLS-1$
			sb.append(" bg0=").append(rgb(it.getBackground(0))); //$NON-NLS-1$
			sb.append(" itemBg=").append(rgb(it.getBackground())); //$NON-NLS-1$
			for (int c = 0; c < t.getColumnCount(); c++) {
				Rectangle cb = it.getBounds(c);
				Point cp = t.toDisplay(cb.x, cb.y);
				sb.append(" c").append(c).append('=').append(rgb(it.getForeground(c))).append('/').append(rgb(it.getBackground(c))) //$NON-NLS-1$
						.append('@').append(cp.x).append(',').append(cp.y).append(',').append(cb.width).append(',').append(cb.height)
						.append("\"").append(it.getText(c)).append("\""); //$NON-NLS-1$ //$NON-NLS-2$
			}
			Object ranges = it.getData(STYLE_KEY_0);
			if (ranges instanceof StyleRange[]) {
				StyleRange[] r = (StyleRange[]) ranges;
				for (int k = 0; k < r.length; k++) {
					sb.append(" [").append(r[k].start).append('+').append(r[k].length); //$NON-NLS-1$
					sb.append(" fg=").append(rgb(r[k].foreground)).append(" bg=").append(rgb(r[k].background)).append(']'); //$NON-NLS-1$ //$NON-NLS-2$
				}
			}
			w.println(sb.toString());
		}
	}

	/** Consoles (line-style text areas) line by line with the colours they are drawn in; editors briefly. */
	private static void dumpStyledText(StyledText st, PrintWriter w) {
		if (!st.isVisible()) {
			return;
		}
		boolean lineStyle = st.isListening(3002); // StyledText.LineGetStyle
		Point p = st.toDisplay(0, 0);
		Rectangle ca = st.getClientArea();
		w.println("STYLEDTEXT at=" + p.x + "," + p.y + " size=" + ca.width + "x" + ca.height //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
				+ " bg=" + rgb(st.getBackground()) + " fg=" + rgb(st.getForeground()) //$NON-NLS-1$ //$NON-NLS-2$
				+ " lineStyleListener=" + lineStyle //$NON-NLS-1$
				+ " readableMark=" + (st.getData("eclip.darktheme.readableColors") != null) //$NON-NLS-1$ //$NON-NLS-2$
				+ " lines=" + st.getLineCount()); //$NON-NLS-1$
		if (!lineStyle) {
			return; // an editor: its own colours, not the subject here
		}
		// StyledText has no API for the colours line-style listeners produce. Ask all of
		// them the way the renderer does (package-private getLineStyleData, all listeners
		// in order); if that fails, record them with one more listener during a re-layout
		// (redrawRange drops the cached line layouts, a plain redraw would reuse them).
		final Map recorded = new HashMap();
		int lines = Math.min(st.getLineCount(), 30);
		String how = "getLineStyleData"; //$NON-NLS-1$
		try {
			java.lang.reflect.Method m = StyledText.class.getDeclaredMethod("getLineStyleData", //$NON-NLS-1$
					new Class[] { int.class, String.class });
			m.setAccessible(true);
			java.lang.reflect.Field stylesField = null;
			for (int i = 0; i < lines; i++) {
				int start = st.getOffsetAtLine(i);
				Object ev = m.invoke(st, new Object[] { new Integer(start), st.getLine(i) });
				if (ev == null) {
					continue;
				}
				if (stylesField == null) {
					stylesField = ev.getClass().getDeclaredField("styles"); //$NON-NLS-1$
					stylesField.setAccessible(true);
				}
				StyleRange[] s = (StyleRange[]) stylesField.get(ev);
				recorded.put(new Integer(start), s == null ? new StyleRange[0] : (StyleRange[]) s.clone());
			}
		} catch (Throwable t) {
			how = "recorder (" + t + ")"; //$NON-NLS-1$ //$NON-NLS-2$
			recorded.clear();
			LineStyleListener recorder = new LineStyleListener() {
				public void lineGetStyle(LineStyleEvent e) {
					recorded.put(new Integer(e.lineOffset), e.styles == null ? new StyleRange[0] : (StyleRange[]) e.styles.clone());
				}
			};
			st.addLineStyleListener(recorder);
			try {
				st.redrawRange(0, st.getCharCount(), false);
				st.update();
			} finally {
				st.removeLineStyleListener(recorder);
			}
		}
		w.println("  styles via " + how); //$NON-NLS-1$
		for (int i = 0; i < lines; i++) {
			int start = st.getOffsetAtLine(i);
			String text = st.getLine(i);
			if (text.length() == 0) {
				continue;
			}
			Rectangle tb = st.getTextBounds(start, start + text.length() - 1);
			Point q = st.toDisplay(tb.x, tb.y);
			StringBuffer sb = new StringBuffer("  "); //$NON-NLS-1$
			sb.append('"').append(text).append('"');
			sb.append(" at=").append(q.x).append(',').append(q.y).append(" size=").append(tb.width).append('x').append(tb.height); //$NON-NLS-1$ //$NON-NLS-2$
			StyleRange[] r = (StyleRange[]) recorded.get(new Integer(start));
			if (r == null) {
				sb.append(" (not laid out)"); //$NON-NLS-1$
			} else {
				for (int k = 0; k < r.length; k++) {
					sb.append(" [").append(r[k].start - start).append('+').append(r[k].length); //$NON-NLS-1$
					sb.append(" fg=").append(rgb(r[k].foreground)).append(']'); //$NON-NLS-1$
				}
			}
			w.println(sb.toString());
		}
	}

	private static void dumpInput(Control c, PrintWriter w) {
		if (!c.isVisible()) {
			return;
		}
		Object name = c.getData("eclip.test.view"); //$NON-NLS-1$
		Point p = c.toDisplay(0, 0);
		Point s = c.getSize();
		int style = c.getStyle();
		Composite parent = c.getParent();
		Point pp = parent.toDisplay(0, 0);
		Point ps = parent.getSize();
		w.println("INPUT " + c.getClass().getName().substring(c.getClass().getName().lastIndexOf('.') + 1) + " " + name //$NON-NLS-1$ //$NON-NLS-2$
				+ " at=" + p.x + "," + p.y + " size=" + s.x + "x" + s.y //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
				+ " bg=" + rgb(c.getBackground()) + " fg=" + rgb(c.getForeground()) //$NON-NLS-1$ //$NON-NLS-2$
				+ " border=" + ((style & SWT.BORDER) != 0) + " readOnly=" + ((style & SWT.READ_ONLY) != 0) //$NON-NLS-1$ //$NON-NLS-2$
				+ " parent=" + parent.getClass().getName().substring(parent.getClass().getName().lastIndexOf('.') + 1) //$NON-NLS-1$
				+ " parentAt=" + pp.x + "," + pp.y + " parentSize=" + ps.x + "x" + ps.y //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
				+ " parentBorder=" + ((parent.getStyle() & SWT.BORDER) != 0) + " parentBg=" + rgb(parent.getBackground())); //$NON-NLS-1$ //$NON-NLS-2$
	}

	private static String rgb(Color c) {
		if (c == null) {
			return "null"; //$NON-NLS-1$
		}
		RGB r = c.getRGB();
		return r.red + "," + r.green + "," + r.blue; //$NON-NLS-1$ //$NON-NLS-2$
	}
}
