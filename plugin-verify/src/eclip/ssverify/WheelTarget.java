package eclip.ssverify;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.runtime.Platform;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.ScrollBar;
import org.eclipse.swt.widgets.Scrollable;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IWorkbenchPage;
import org.osgi.framework.Bundle;

/**
 * TEST ONLY (never shipped). Shift + wheel test, Eclipse side. Writes the window
 * handle and metrics of the editor text (the largest visible StyledText) to a file
 * for scripts\wheel-test.ps1, which then sends real WM_MOUSEWHEEL messages to that
 * window with Shift held for this UI thread. When the script creates
 * &lt;file&gt;.done, the text's final state is written to &lt;file&gt;.final.
 * {@link #startTrees} does the same for the trees of the explorer views
 * (scripts\wheel-tree-test.ps1).
 */
final class WheelTarget {

	static void start(final Display d, Shell shell, final String path) {
		try {
			final StyledText st = largest(shell, null);
			if (st == null) {
				writeAtomic(path, "error=no visible StyledText\n"); //$NON-NLS-1$
				return;
			}
			final int caret = st.getCaretOffset();
			Rectangle ca = st.getClientArea();
			Point p = st.toDisplay(ca.width / 2, ca.height / 2);
			ScrollBar h = st.getHorizontalBar();
			ScrollBar v = st.getVerticalBar();
			GC gc = new GC(st);
			int charWidth = gc.getFontMetrics().getAverageCharWidth();
			gc.dispose();
			StringBuffer sb = new StringBuffer();
			line(sb, "hwnd", String.valueOf(st.handle)); //$NON-NLS-1$
			line(sb, "x", String.valueOf(p.x)); //$NON-NLS-1$
			line(sb, "y", String.valueOf(p.y)); //$NON-NLS-1$
			line(sb, "lineHeight", String.valueOf(st.getLineHeight())); //$NON-NLS-1$
			line(sb, "charWidth", String.valueOf(charWidth)); //$NON-NLS-1$
			line(sb, "vIncrement", String.valueOf(v == null ? -1 : v.getIncrement())); //$NON-NLS-1$
			line(sb, "hIncrement", String.valueOf(h == null ? -1 : h.getIncrement())); //$NON-NLS-1$
			line(sb, "clientWidth", String.valueOf(ca.width)); //$NON-NLS-1$
			line(sb, "hMaxSel", String.valueOf(h == null ? -1 : h.getMaximum() - h.getThumb())); //$NON-NLS-1$
			line(sb, "hPixel", String.valueOf(st.getHorizontalPixel())); //$NON-NLS-1$
			line(sb, "topIndex", String.valueOf(st.getTopIndex())); //$NON-NLS-1$
			line(sb, "caret", String.valueOf(caret)); //$NON-NLS-1$
			line(sb, "font", st.getFont().getFontData()[0].toString()); //$NON-NLS-1$
			line(sb, "hscrollBundle", bundleState("eclip.hscroll")); //$NON-NLS-1$ //$NON-NLS-2$
			line(sb, "darkthemeBundle", bundleState("eclip.darktheme")); //$NON-NLS-1$ //$NON-NLS-2$
			writeAtomic(path, sb.toString());
			d.timerExec(1000, new Runnable() {
				int tries;

				public void run() {
					if (st.isDisposed()) {
						return;
					}
					if (new File(path + ".done").exists() || ++tries > 240) { //$NON-NLS-1$
						finish(st, caret, path);
					} else {
						d.timerExec(1000, this);
					}
				}
			});
		} catch (Throwable t) {
			writeAtomic(path, "error=" + t + "\n"); //$NON-NLS-1$ //$NON-NLS-2$
		}
	}

	private static void finish(StyledText st, int caret, String path) {
		StringBuffer sb = new StringBuffer();
		ScrollBar h = st.getHorizontalBar();
		line(sb, "hPixel", String.valueOf(st.getHorizontalPixel())); //$NON-NLS-1$
		line(sb, "hBarSelection", String.valueOf(h == null ? -1 : h.getSelection())); //$NON-NLS-1$
		line(sb, "hMaxSel", String.valueOf(h == null ? -1 : h.getMaximum() - h.getThumb())); //$NON-NLS-1$
		line(sb, "topIndex", String.valueOf(st.getTopIndex())); //$NON-NLS-1$
		line(sb, "caret", String.valueOf(st.getCaretOffset())); //$NON-NLS-1$
		line(sb, "caretUnchanged", String.valueOf(st.getCaretOffset() == caret)); //$NON-NLS-1$
		Point sel = st.getSelection();
		line(sb, "selection", sel.x + "-" + sel.y); //$NON-NLS-1$ //$NON-NLS-2$
		writeAtomic(path + ".final", sb.toString()); //$NON-NLS-1$
	}

	/**
	 * Tree mode (-Declip.wheeltrees=id,id,...): one block per view tree (t0.*, t1.*, ...)
	 * for scripts\wheel-tree-test.ps1: the tree's window (gets the wheel messages), the
	 * window that owns its scroll bars, row height, a point inside it and its state. When
	 * the script creates &lt;file&gt;.done, each tree's final state, and how many selection
	 * events its horizontal scroll bar sent meanwhile, goes to &lt;file&gt;.final.
	 */
	static void startTrees(final Display d, IWorkbenchPage page, final String path, String ids) {
		try {
			final List<Tree> trees = new ArrayList<Tree>();
			final List<String> sel0 = new ArrayList<String>();
			final List<Integer> exp0 = new ArrayList<Integer>();
			final List<int[]> events = new ArrayList<int[]>(); // {count, last detail}
			final List<List<String>> logs = new ArrayList<List<String>>();
			StringBuffer sb = new StringBuffer();
			String[] list = ids.split(","); //$NON-NLS-1$
			for (int i = 0; i < list.length; i++) {
				String id = list[i].trim();
				Tree t = treeOf(page, id);
				if (t == null || !t.isVisible()) {
					line(sb, "skipped." + id, t == null ? "no tree" : "not visible"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
					continue;
				}
				String k = "t" + trees.size() + "."; //$NON-NLS-1$ //$NON-NLS-2$
				trees.add(t);
				sel0.add(selectionText(t));
				exp0.add(Integer.valueOf(countExpanded(t.getItems())));
				final int[] ev = { 0, -1 };
				events.add(ev);
				final List<String> log = new ArrayList<String>();
				logs.add(log);
				final ScrollBar h = t.getHorizontalBar();
				if (h != null) {
					h.addListener(SWT.Selection, new Listener() {
						public void handleEvent(Event e) {
							ev[0]++;
							ev[1] = e.detail;
							try {
								note(log, "hbar.Selection detail=" + e.detail + " pos=" + h.getSelection()); //$NON-NLS-1$ //$NON-NLS-2$
							} catch (Throwable t) {
								// test helper only
							}
						}
					});
				}
				// what reaches the tree while the script runs (the script never presses a
				// mouse button or a key, so MouseDown / KeyDown mean someone used the PC)
				Listener watch = new Listener() {
					public void handleEvent(Event e) {
						try {
							switch (e.type) {
							case SWT.MouseWheel:
								note(log, "MouseWheel count=" + e.count + " stateMask=0x" + Integer.toHexString(e.stateMask) //$NON-NLS-1$ //$NON-NLS-2$
										+ " doit=" + e.doit + " at " + e.x + "," + e.y); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
								break;
							case SWT.Selection:
								String s = e.item instanceof TreeItem ? ((TreeItem) e.item).getText() : "-"; //$NON-NLS-1$
								note(log, "tree.Selection " + (s.length() > 6 ? s.substring(0, 6) : s)); //$NON-NLS-1$
								break;
							default:
								note(log, "event " + e.type + " button=" + e.button + " key=" + e.keyCode + " at " + e.x + "," + e.y); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
							}
						} catch (Throwable t) {
							// test helper only
						}
					}
				};
				int[] types = { SWT.MouseWheel, SWT.Selection, SWT.MouseDown, SWT.KeyDown, SWT.DefaultSelection };
				for (int j = 0; j < types.length; j++) {
					t.addListener(types[j], watch);
				}
				Rectangle b = t.getBounds();
				// the wheel messages carry a point over the third row (the Windows tree control
				// reacts to the row under the pointer on Shift + wheel up)
				Point p = t.getParent().toDisplay(b.x + Math.min(b.width / 2, 100), b.y + t.getItemHeight() * 5 / 2);
				line(sb, k + "view", id); //$NON-NLS-1$
				line(sb, k + "hwnd", String.valueOf(t.handle)); //$NON-NLS-1$
				line(sb, k + "scrollHwnd", String.valueOf(scrolledHandle(t))); //$NON-NLS-1$
				line(sb, k + "x", String.valueOf(p.x)); //$NON-NLS-1$
				line(sb, k + "y", String.valueOf(p.y)); //$NON-NLS-1$
				line(sb, k + "lineHeight", String.valueOf(t.getItemHeight())); //$NON-NLS-1$
				line(sb, k + "ownerDraw", String.valueOf(t.isListening(SWT.MeasureItem))); //$NON-NLS-1$
				line(sb, k + "columns", String.valueOf(t.getColumnCount())); //$NON-NLS-1$
				line(sb, k + "width", String.valueOf(b.width)); //$NON-NLS-1$
				line(sb, k + "hVisible", String.valueOf(h != null && h.getVisible())); //$NON-NLS-1$
				line(sb, k + "hPos", String.valueOf(h == null ? -1 : h.getSelection())); //$NON-NLS-1$
				line(sb, k + "hMaxSel", String.valueOf(h == null ? -1 : h.getMaximum() - h.getThumb())); //$NON-NLS-1$
				line(sb, k + "topItem", t.getTopItem() == null ? "" : t.getTopItem().getText()); //$NON-NLS-1$ //$NON-NLS-2$
				line(sb, k + "selection", sel0.get(sel0.size() - 1)); //$NON-NLS-1$
				line(sb, k + "expanded", String.valueOf(exp0.get(exp0.size() - 1))); //$NON-NLS-1$
			}
			line(sb, "count", String.valueOf(trees.size())); //$NON-NLS-1$
			line(sb, "hscrollBundle", bundleState("eclip.hscroll")); //$NON-NLS-1$ //$NON-NLS-2$
			line(sb, "darkthemeBundle", bundleState("eclip.darktheme")); //$NON-NLS-1$ //$NON-NLS-2$
			writeAtomic(path, sb.toString());
			d.timerExec(1000, new Runnable() {
				int tries;

				public void run() {
					if (new File(path + ".done").exists() || ++tries > 240) { //$NON-NLS-1$
						finishTrees(trees, sel0, exp0, events, logs, path);
					} else {
						d.timerExec(1000, this);
					}
				}
			});
		} catch (Throwable t) {
			writeAtomic(path, "error=" + t + "\n"); //$NON-NLS-1$ //$NON-NLS-2$
		}
	}

	/** Adds a time-stamped line (milliseconds since 1970, like the script's step times). */
	private static void note(List<String> log, String s) {
		if (log.size() < 3000) {
			log.add(System.currentTimeMillis() + " " + s); //$NON-NLS-1$
		}
	}

	private static void finishTrees(List<Tree> trees, List<String> sel0, List<Integer> exp0, List<int[]> events,
			List<List<String>> logs, String path) {
		StringBuffer sb = new StringBuffer();
		for (int i = 0; i < trees.size(); i++) {
			Tree t = trees.get(i);
			String k = "t" + i + "."; //$NON-NLS-1$ //$NON-NLS-2$
			if (t.isDisposed()) {
				line(sb, k + "state", "disposed"); //$NON-NLS-1$ //$NON-NLS-2$
				continue;
			}
			ScrollBar h = t.getHorizontalBar();
			String sel = selectionText(t);
			int exp = countExpanded(t.getItems());
			line(sb, k + "hPos", String.valueOf(h == null ? -1 : h.getSelection())); //$NON-NLS-1$
			line(sb, k + "hMaxSel", String.valueOf(h == null ? -1 : h.getMaximum() - h.getThumb())); //$NON-NLS-1$
			line(sb, k + "hSelectionEvents", String.valueOf(events.get(i)[0])); //$NON-NLS-1$
			line(sb, k + "hLastDetail", String.valueOf(events.get(i)[1])); //$NON-NLS-1$
			line(sb, k + "topItem", t.getTopItem() == null ? "" : t.getTopItem().getText()); //$NON-NLS-1$ //$NON-NLS-2$
			line(sb, k + "selection", sel); //$NON-NLS-1$
			line(sb, k + "selectionUnchanged", String.valueOf(sel.equals(sel0.get(i)))); //$NON-NLS-1$
			line(sb, k + "expanded", String.valueOf(exp)); //$NON-NLS-1$
			line(sb, k + "expandedUnchanged", String.valueOf(exp == exp0.get(i).intValue())); //$NON-NLS-1$
			List<String> log = logs.get(i);
			for (int j = 0; j < log.size(); j++) {
				line(sb, k + "log." + j, log.get(j)); //$NON-NLS-1$
			}
		}
		writeAtomic(path + ".final", sb.toString()); //$NON-NLS-1$
	}

	/** The tree of view {@code id} (its viewer is the view's selection provider), or null. */
	private static Tree treeOf(IWorkbenchPage page, String id) {
		IViewPart v = page.findView(id);
		if (v == null) {
			return null;
		}
		ISelectionProvider sp = v.getSite().getSelectionProvider();
		if (sp instanceof Viewer) {
			Control c = ((Viewer) sp).getControl();
			if (c instanceof Tree && !c.isDisposed()) {
				return (Tree) c;
			}
		}
		return null;
	}

	/** The window that owns the tree's scroll bars (SWT's Scrollable.scrolledHandle()). */
	private static int scrolledHandle(Tree t) throws Exception {
		Method m = Scrollable.class.getDeclaredMethod("scrolledHandle", new Class[0]); //$NON-NLS-1$
		m.setAccessible(true);
		return ((Integer) m.invoke(t, new Object[0])).intValue();
	}

	private static String selectionText(Tree t) {
		TreeItem[] s = t.getSelection();
		StringBuffer b = new StringBuffer();
		for (int i = 0; i < s.length; i++) {
			if (i > 0) {
				b.append('|');
			}
			b.append(s[i].getText());
		}
		return b.toString();
	}

	private static int countExpanded(TreeItem[] items) {
		int n = 0;
		for (int i = 0; i < items.length; i++) {
			if (items[i].getExpanded()) {
				n += 1 + countExpanded(items[i].getItems());
			}
		}
		return n;
	}

	/** The visible StyledText with both scroll bars that has the largest area. */
	private static StyledText largest(Control c, StyledText best) {
		if (!c.isVisible()) {
			return best;
		}
		if (c instanceof StyledText && ((StyledText) c).getHorizontalBar() != null
				&& ((StyledText) c).getVerticalBar() != null) {
			Rectangle r = c.getBounds();
			if (best == null || r.width * r.height > best.getBounds().width * best.getBounds().height) {
				best = (StyledText) c;
			}
		}
		if (c instanceof Composite) {
			Control[] kids = ((Composite) c).getChildren();
			for (int i = 0; i < kids.length; i++) {
				best = largest(kids[i], best);
			}
		}
		return best;
	}

	private static String bundleState(String id) {
		Bundle b = Platform.getBundle(id);
		if (b == null) {
			return "none"; //$NON-NLS-1$
		}
		switch (b.getState()) {
		case Bundle.ACTIVE:
			return "ACTIVE"; //$NON-NLS-1$
		case Bundle.STARTING:
			return "STARTING"; //$NON-NLS-1$
		case Bundle.RESOLVED:
			return "RESOLVED"; //$NON-NLS-1$
		default:
			return "state " + b.getState(); //$NON-NLS-1$
		}
	}

	private static void line(StringBuffer sb, String key, String value) {
		sb.append(key).append('=').append(value).append('\n');
	}

	private static void writeAtomic(String path, String text) {
		try {
			File tmp = new File(path + ".tmp"); //$NON-NLS-1$
			PrintWriter w = new PrintWriter(new FileWriter(tmp));
			try {
				w.print(text);
			} finally {
				w.close();
			}
			File dst = new File(path);
			dst.delete();
			tmp.renameTo(dst);
		} catch (Throwable t) {
			// test helper only
		}
	}
}
