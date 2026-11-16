package eclip.darktheme;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CCombo;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Spinner;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.Tree;

/**
 * Keeps tables, trees and the controls in their cells dark when their owner colours them
 * again later: the editors JFace shows while a cell is edited (text, combo box, the label of
 * a dialog cell editor) and the text boxes, combo boxes and check boxes that frameworks place
 * in cells with TableEditor / TreeEditor. The theme colours them once, when they are created;
 * afterwards an editor may take a cell's light background when editing starts, a framework
 * may paint a required field yellow while it has the focus or white again on each refresh.
 *
 * <p>So every time such a control paints, its colours as they are now (the ones it is drawn
 * with) are checked: a light background becomes its dark counterpart (see DarkBackgrounds:
 * white becomes the input field colour for fields, the table's colour for the rest, other
 * colours keep their hue) and the text colour is made readable on it. A colour change
 * repaints the control, which then finds nothing to change. A control whose owner keeps
 * changing its colours back at once is left alone after a while.</p>
 */
final class DarkCellControls implements Listener {

	/** Data key: watched, with the kind of base colour (field or panel). */
	private static final String MARK = "eclip.darktheme.cellControl"; //$NON-NLS-1$
	private static final String FIELD = "field", PANEL = "panel"; //$NON-NLS-1$ //$NON-NLS-2$
	/** Data key: long[] { start of the current second, colour changes in it, paused until }. */
	private static final String RATE = "eclip.darktheme.cellControl.rate"; //$NON-NLS-1$
	/** More colour changes than this within one second: the owner fights back; pause. */
	private static final int MAX_PER_SECOND = 10;
	private static final long PAUSE = 5000;

	private final DarkBackgrounds backgrounds;
	/** The theme's text, panel and input field colours. */
	private final RGB normal, panel, field;
	private final Map colors = new HashMap(); // RGB -> Color we allocated

	DarkCellControls(Display display, DarkBackgrounds backgrounds, RGB normal, RGB panel, RGB field) {
		this.backgrounds = backgrounds;
		this.normal = normal;
		this.panel = panel;
		this.field = field;
		display.disposeExec(new Runnable() {
			public void run() {
				for (Iterator it = colors.values().iterator(); it.hasNext();) {
					((Color) it.next()).dispose();
				}
				colors.clear();
			}
		});
	}

	/** True when c is a table or tree, or sits in one (its parent, or up to two levels above, is one). */
	static boolean applies(Control c) {
		if (c instanceof Table || c instanceof Tree) {
			return true;
		}
		Control k = c;
		for (int depth = 0; depth < 3 && k != null; depth++) {
			Composite p = k.getParent();
			if (p instanceof Table || p instanceof Tree) {
				return true;
			}
			if (p == null || p instanceof Shell) {
				return false;
			}
			k = p;
		}
		return false;
	}

	/** Input fields take the field colour; everything else the colour of the panel / table. */
	static boolean isField(Control c) {
		if (c instanceof Combo || c instanceof CCombo || c instanceof Spinner) {
			return true;
		}
		if (c instanceof Text) {
			int style = c.getStyle();
			// a read-only text without border is a label, except the text of a CCombo
			return c.getParent() instanceof CCombo || (style & SWT.READ_ONLY) == 0 || (style & SWT.BORDER) != 0;
		}
		return false;
	}

	/** Starts watching a control the theme has just coloured (once). */
	void watch(Control c) {
		if (c.getData(MARK) != null) {
			return;
		}
		c.setData(MARK, isField(c) ? FIELD : PANEL);
		c.addListener(SWT.Paint, this);
		check(c);
	}

	/** SWT.Paint of a watched control. */
	public void handleEvent(Event e) {
		try {
			if (e.widget instanceof Control && !e.widget.isDisposed()) {
				check((Control) e.widget);
			}
		} catch (Throwable t) {
			// a colour problem must never break painting
		}
	}

	private void check(Control c) {
		Composite parent = c.getParent();
		if (parent instanceof CCombo && fix(parent, FIELD)) {
			// The text or arrow of a custom combo box: its owner colours the combo box, which
			// passes the colours on to its text, drop-down list and arrow. The combo box itself
			// never paints (its parts cover it), so it is checked when a part paints; fixed
			// there, the dark colours reach all parts, the drop-down list too.
			return;
		}
		fix(c, c.getData(MARK));
	}

	/** Makes c's colours dark and readable (kind: FIELD or PANEL); true when it changed them. */
	private boolean fix(Control c, Object kind) {
		RGB bg = c.getBackground().getRGB();
		RGB base = kind == FIELD ? field : hostBackground(c);
		RGB dark = backgrounds.dark(bg, base);
		RGB fixedFg = ReadableColors.readable(c.getForeground().getRGB(), dark != null ? dark : bg, normal);
		if (dark == null && fixedFg == null) {
			return false; // dark and readable: nothing to do
		}
		if (tooOften(c)) {
			return false;
		}
		Display display = c.getDisplay();
		if (dark != null) {
			c.setBackground(color(display, dark)); // a CCombo passes it on to its text, list and arrow
		}
		if (fixedFg != null) {
			c.setForeground(color(display, fixedFg));
		}
		return true;
	}

	/**
	 * The dark colour a light background of c is turned into for white: the table or tree c
	 * sits in (when that is dark), else the theme's panel colour.
	 */
	private RGB hostBackground(Control c) {
		if (c instanceof Table || c instanceof Tree) {
			return panel;
		}
		for (Composite p = c.getParent(); p != null && !(p instanceof Shell); p = p.getParent()) {
			if (p instanceof Table || p instanceof Tree) {
				RGB own = p.getBackground().getRGB();
				return ReadableColors.luminance(own) <= DarkBackgrounds.DARK ? own : panel;
			}
		}
		return panel;
	}

	/**
	 * Counts a colour change; true when the control is paused because its owner changed the
	 * colours back too often (more than MAX_PER_SECOND changes in one second: a repaint loop).
	 */
	private static boolean tooOften(Control c) {
		long now = System.currentTimeMillis();
		long[] rate = (long[]) c.getData(RATE);
		if (rate == null) {
			rate = new long[] { now, 0, 0 };
			c.setData(RATE, rate);
		}
		if (now < rate[2]) {
			return true;
		}
		if (now - rate[0] >= 1000) {
			rate[0] = now;
			rate[1] = 0;
		}
		if (++rate[1] > MAX_PER_SECOND) {
			rate[2] = now + PAUSE;
			return true;
		}
		return false;
	}

	private Color color(Display display, RGB rgb) {
		Color c = (Color) colors.get(rgb);
		if (c == null) {
			c = new Color(display, rgb);
			colors.put(rgb, c);
		}
		return c;
	}
}
