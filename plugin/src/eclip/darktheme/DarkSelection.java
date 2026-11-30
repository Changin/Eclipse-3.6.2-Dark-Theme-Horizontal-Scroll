package eclip.darktheme;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;

/**
 * The selected row of trees and tables in IntelliJ's selection colour (off with
 * -Declip.darkselection=off): {@link Palette#SELECTION} while the control has the focus,
 * {@link Palette#SELECTION_INACTIVE} otherwise, instead of the bright Windows highlight.
 * The hover highlight of Windows is left out too.
 *
 * <p>Only controls whose items SWT draws already (owner-drawn: the Package Explorer, Project
 * Explorer, Outline and other views with styled labels) get it, just before each item is
 * drawn. Adding the item-drawing listener to a natively drawn tree would make SWT draw its
 * items itself, which moves icons and text, so those keep the Windows highlight, unless their
 * owner makes them owner-drawn later (checked on paint). The proposal list of content assist
 * pop-ups gets it in any case ({@link #force}).</p>
 */
final class DarkSelection implements Listener {

	private static final String MARK = "eclip.darktheme.darkSelection"; //$NON-NLS-1$

	private final Color focused;
	private final Color unfocused;

	DarkSelection(Display display) {
		focused = new Color(display, Palette.SELECTION);
		unfocused = new Color(display, Palette.SELECTION_INACTIVE);
		display.disposeExec(new Runnable() {
			public void run() {
				focused.dispose();
				unfocused.dispose();
			}
		});
	}

	/** A tree or table of the workbench window: owner-drawn ones now, others once they become so. */
	void install(Control c) {
		if (c.getData(MARK) != null) {
			return;
		}
		c.setData(MARK, Boolean.TRUE);
		if (c.isListening(SWT.EraseItem)) {
			c.addListener(SWT.EraseItem, this);
		} else {
			c.addListener(SWT.Paint, lateCheck);
		}
	}

	/** A list of a pop-up (content assist proposals): its own selection colour in any case. */
	void force(Control c) {
		if (c.getData(MARK) != null) {
			return;
		}
		c.setData(MARK, Boolean.TRUE);
		c.addListener(SWT.EraseItem, this);
		c.redraw();
	}

	/** Paint of a natively drawn control: once its owner made it owner-drawn, colour its selection. */
	private final Listener lateCheck = new Listener() {
		public void handleEvent(Event e) {
			Control c = (Control) e.widget;
			if (c.isListening(SWT.EraseItem)) {
				c.removeListener(SWT.Paint, this);
				c.addListener(SWT.EraseItem, DarkSelection.this);
				c.redraw();
			}
		}
	};

	/** EraseItem: paints the selection band of one cell and keeps Windows from painting its own. */
	public void handleEvent(Event e) {
		try {
			if ((e.detail & SWT.SELECTED) != 0) {
				GC gc = e.gc;
				Color old = gc.getBackground();
				gc.setBackground(((Control) e.widget).isFocusControl() ? focused : unfocused);
				gc.fillRectangle(e.x, e.y, e.width, e.height);
				gc.setBackground(old);
				e.detail &= ~(SWT.SELECTED | SWT.BACKGROUND | SWT.HOT);
			} else if ((e.detail & SWT.HOT) != 0) {
				e.detail &= ~SWT.HOT;
			}
		} catch (Throwable t) {
			// Windows paints the selection
		}
	}
}
