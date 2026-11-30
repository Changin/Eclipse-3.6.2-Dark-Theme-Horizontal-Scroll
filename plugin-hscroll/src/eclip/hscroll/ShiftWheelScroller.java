package eclip.hscroll;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.ScrollBar;
import org.eclipse.swt.widgets.Tree;

/**
 * Display filter for {@link SWT#MouseWheel}:
 * <ul>
 *   <li>Shift + wheel: scrolls a text area or tree <em>sideways</em> (left/right).
 *   <li>Ctrl + wheel: scrolls a text area or tree <em>vertically</em>, faster than normal.
 * </ul>
 * In both cases wheel up = left / up, wheel down = right / down.
 *
 * <p>Text areas are {@link StyledText} widgets: the text editors (Java, C, XML, plain
 * text, ...) and other views built on the same widget, such as the Console. Trees are
 * {@link Tree} widgets: the Package Explorer, Project Explorer, Navigator, nexcore
 * explorer and the other tree views.</p>
 *
 * <p>For sideways scrolling, a text area that cannot scroll sideways (no horizontal
 * scroll bar showing, or word wrap) is left alone. In a tree, Shift + wheel is always
 * taken, because the Windows tree control would otherwise select the row under the
 * pointer on Shift + wheel up. Every other modifier combination is left alone.</p>
 *
 * <p>One normal notch is the Windows "lines to scroll per notch" setting times the line
 * height. Ctrl + wheel adds {@value #FAST_EXTRA} extra lines per notch on top of the
 * normal step, so the feel is faster while still moving in proportion to the wheel setting.</p>
 *
 * <p>After scrolling, the scroll bar's selection listeners are notified the same way
 * SWT notifies them after its own scrolling, so code that follows the scroll bar reacts
 * as usual (compare panes scroll together, hover pop-ups close, etc.).</p>
 */
final class ShiftWheelScroller implements Listener {

	/**
	 * Extra lines added per wheel notch for Ctrl + wheel in text editors.
	 * Total = Windows lines/notch + FAST_EXTRA_TEXT.
	 */
	private static final int FAST_EXTRA_TEXT = 12;

	/**
	 * Extra rows added per wheel notch for Ctrl + wheel in tree views
	 * (Navigator, nexcore explorer, Package Explorer, ...).
	 * Total = Windows lines/notch + FAST_EXTRA_TREE.
	 */
	private static final int FAST_EXTRA_TREE = 37;

	/** Cleared when a tree could not be scrolled sideways: trees then keep Eclipse's own handling. */
	private boolean trees = true;

	public void handleEvent(Event e) {
		try {
			if (!e.doit) {
				return;
			}
			int mods = e.stateMask & SWT.MODIFIER_MASK;
			if (mods == SWT.SHIFT) {
				// Shift + wheel: horizontal scroll
				if (e.widget instanceof StyledText) {
					scrollH((StyledText) e.widget, e);
				} else if (trees && e.widget instanceof Tree) {
					scrollH((Tree) e.widget, e);
				}
			} else if (mods == SWT.CTRL) {
				// Ctrl + wheel: fast vertical scroll
				if (e.widget instanceof StyledText) {
					scrollV((StyledText) e.widget, e);
				} else if (e.widget instanceof Tree) {
					scrollV((Tree) e.widget, e);
				}
			}
			// any other modifier combo: leave it alone
		} catch (Throwable t) {
			// a scrolling problem must never break mouse handling
		}
	}

	// ---- horizontal (Shift + wheel) ----

	private static void scrollH(StyledText text, Event e) {
		if (text.isDisposed()) {
			return;
		}
		ScrollBar bar = text.getHorizontalBar();
		if (bar == null || !bar.getVisible() || text.getWordWrap()) {
			return; // cannot scroll sideways: leave the event alone
		}
		e.doit = false;
		if (e.count == 0) {
			return;
		}
		int step = e.detail == SWT.SCROLL_PAGE ? bar.getPageIncrement() : text.getLineHeight();
		int before = text.getHorizontalPixel();
		long target = (long) before - (long) e.count * step; // count > 0 = wheel up = left
		text.setHorizontalPixel((int) Math.max(0L, Math.min(Integer.MAX_VALUE, target)));
		if (text.getHorizontalPixel() != before) {
			bar.notifyListeners(SWT.Selection, new Event());
		}
	}

	private void scrollH(Tree tree, Event e) {
		if (tree.isDisposed()) {
			return;
		}
		// Always take the event: Shift + wheel up would select a row in the native control.
		e.doit = false;
		ScrollBar bar = tree.getHorizontalBar();
		if (bar == null || !bar.getVisible()) {
			return;
		}
		if (e.count == 0) {
			return;
		}
		int step = e.detail == SWT.SCROLL_PAGE ? Math.max(1, bar.getThumb()) : tree.getItemHeight();
		int before = bar.getSelection();
		int max = Math.max(0, bar.getMaximum() - bar.getThumb());
		long target = (long) before - (long) e.count * step;
		int x = (int) Math.max(0L, Math.min(max, target));
		if (x == before) {
			return;
		}
		try {
			TreeScroll.scrollTo(tree, bar, x);
		} catch (Throwable t) {
			trees = false;
		}
	}

	// ---- vertical fast (Ctrl + wheel) ----

	private static void scrollV(StyledText text, Event e) {
		if (text.isDisposed()) {
			return;
		}
		ScrollBar bar = text.getVerticalBar();
		if (bar == null || !bar.getVisible()) {
			return;
		}
		e.doit = false;
		if (e.count == 0) {
			return;
		}
		// Normal step (what SWT would do without this filter), then add FAST_EXTRA_TEXT lines.
		int lineH = text.getLineHeight();
		int normalStep = e.detail == SWT.SCROLL_PAGE ? bar.getPageIncrement() : lineH * Math.abs(e.count);
		int fastStep = normalStep + FAST_EXTRA_TEXT * lineH;
		int before = text.getTopPixel();
		int max = Math.max(0, bar.getMaximum() - bar.getThumb());
		// e.count > 0 = wheel up = scroll toward top (smaller topPixel)
		long target = (long) before - (long) (e.count > 0 ? 1 : -1) * fastStep;
		text.setTopPixel((int) Math.max(0L, Math.min(max, target)));
		if (text.getTopPixel() != before) {
			bar.notifyListeners(SWT.Selection, new Event());
		}
	}

	private void scrollV(Tree tree, Event e) {
		if (tree.isDisposed()) {
			return;
		}
		ScrollBar bar = tree.getVerticalBar();
		if (bar == null || !bar.getVisible()) {
			return;
		}
		e.doit = false;
		if (e.count == 0) {
			return;
		}
		// Tree vertical scroll bar is in item units (one unit = one row).
		// Normal step = lines-per-notch (abs(count)), fast = normal + FAST_EXTRA_TREE rows.
		int normalStep = Math.abs(e.count);
		int fastStep = normalStep + FAST_EXTRA_TREE;
		int before = bar.getSelection();
		int max = Math.max(0, bar.getMaximum() - bar.getThumb());
		int next = (int) Math.max(0, Math.min(max,
				(long) before - (long) (e.count > 0 ? 1 : -1) * fastStep));
		if (next == before) {
			return;
		}
		try {
			TreeScroll.scrollVTo(tree, bar, next);
		} catch (Throwable t) {
			trees = false;
		}
	}
}
