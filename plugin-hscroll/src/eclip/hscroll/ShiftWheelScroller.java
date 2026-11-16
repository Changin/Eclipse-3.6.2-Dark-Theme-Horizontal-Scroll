package eclip.hscroll;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.ScrollBar;
import org.eclipse.swt.widgets.Tree;

/**
 * Display filter for {@link SWT#MouseWheel}: Shift + mouse wheel scrolls a text area or a
 * tree sideways. Wheel up scrolls left, wheel down scrolls right.
 *
 * <p>Text areas are {@link StyledText} widgets: the text editors (Java, C, XML, plain
 * text, ...) and other views built on the same widget, such as the Console. Trees are
 * {@link Tree} widgets: the Package Explorer, Project Explorer, Navigator and the other
 * tree views. A text area that cannot scroll sideways (no horizontal scroll bar showing,
 * or word wrap) is left alone; in a tree, Shift + wheel is always taken, because the
 * Windows tree control would otherwise select the row under the pointer on Shift + wheel
 * up. Every other modifier combination is left alone, so Eclipse's own Ctrl + wheel
 * (scroll a page) keeps working. Without this filter SWT 3.6 ignores Shift + wheel in
 * text areas, and the explorers do not scroll sideways either.</p>
 *
 * <p>One notch moves as far sideways as it would move down: the Windows setting
 * "lines to scroll per notch" times the line height (the row height in a tree), or one
 * page width when Windows scrolls a page per notch. High-resolution wheels and touch pads
 * move in proportion, because SWT adds their small steps up into whole lines.</p>
 *
 * <p>After scrolling, the scroll bar's selection listeners are notified the same way
 * SWT notifies them after its own scrolling, so code that follows the scroll bar reacts
 * as usual (compare panes scroll together, hover pop-ups close, editors placed over tree
 * rows move with them).</p>
 */
final class ShiftWheelScroller implements Listener {

	/** Cleared when a tree could not be scrolled: trees then keep Eclipse's own handling. */
	private boolean trees = true;

	public void handleEvent(Event e) {
		try {
			if (!e.doit || (e.stateMask & SWT.MODIFIER_MASK) != SWT.SHIFT) {
				return;
			}
			if (e.widget instanceof StyledText) {
				scroll((StyledText) e.widget, e);
			} else if (trees && e.widget instanceof Tree) {
				scroll((Tree) e.widget, e);
			}
		} catch (Throwable t) {
			// a scrolling problem must never break mouse handling
		}
	}

	private static void scroll(StyledText text, Event e) {
		if (text.isDisposed()) {
			return;
		}
		ScrollBar bar = text.getHorizontalBar();
		if (bar == null || !bar.getVisible() || text.getWordWrap()) {
			return; // this text cannot scroll sideways: leave the wheel event alone
		}
		e.doit = false; // Shift + wheel scrolls sideways only, never down
		if (e.count == 0) {
			return; // part of a notch from a high-resolution wheel; SWT keeps the rest
		}
		int step = e.detail == SWT.SCROLL_PAGE ? bar.getPageIncrement() : text.getLineHeight();
		int before = text.getHorizontalPixel();
		long target = (long) before - (long) e.count * step; // count > 0 is wheel up: left
		text.setHorizontalPixel((int) Math.max(0L, Math.min(Integer.MAX_VALUE, target)));
		if (text.getHorizontalPixel() != before) {
			bar.notifyListeners(SWT.Selection, new Event());
		}
	}

	private void scroll(Tree tree, Event e) {
		if (tree.isDisposed()) {
			return;
		}
		// Shift + wheel never reaches the Windows tree control, even when there is nothing
		// to scroll sideways: on Shift + wheel up that control selects the row under the
		// pointer (seen on Windows 11), which a scrolling gesture must not do.
		e.doit = false;
		ScrollBar bar = tree.getHorizontalBar();
		if (bar == null || !bar.getVisible()) {
			return; // nothing to scroll sideways
		}
		if (e.count == 0) {
			return; // part of a notch from a high-resolution wheel; SWT keeps the rest
		}
		int page = Math.max(1, bar.getThumb()); // the visible width
		int step = e.detail == SWT.SCROLL_PAGE ? page : tree.getItemHeight();
		int before = bar.getSelection();
		int max = Math.max(0, bar.getMaximum() - bar.getThumb());
		long target = (long) before - (long) e.count * step; // count > 0 is wheel up: left
		int x = (int) Math.max(0L, Math.min(max, target));
		if (x == before) {
			return; // already at the left or right end
		}
		try {
			TreeScroll.scrollTo(tree, bar, x);
		} catch (Throwable t) {
			trees = false; // for example a 64-bit SWT: leave trees to Eclipse from now on
		}
	}
}
