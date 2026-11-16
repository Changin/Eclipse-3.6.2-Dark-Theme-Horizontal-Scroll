package eclip.darktheme;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CLabel;
import org.eclipse.swt.custom.LineStyleEvent;
import org.eclipse.swt.custom.LineStyleListener;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;

/**
 * Keeps text readable that is drawn black, or in another colour chosen for a white
 * background, on the dark panels, also when its owner sets that colour again after the
 * theme coloured it (off with -Declip.darktext=off):
 * <ul>
 * <li>CLabel, e.g. the status line ("Writable", "Smart Insert", "433 : 1" and the message
 * at the left): the text editor sets these to the system text colour, which is black,
 * every time their text changes. Checked just before each paint, so the new colour is
 * used in that same paint.</li>
 * <li>Text areas (StyledText: editors, and the SQL or log viewers of other plugins): their
 * text colour and the coloured ranges of the lines being painted, just before they are
 * painted; for text areas that colour their lines through a LineStyleListener, while each
 * line is laid out. Only colours far too dark for the background (below 3:1) change. The
 * theme's own editor colours are all above that (the darkest, the grey of comments, has
 * 3.6:1) and stay exactly as they are. Consoles keep their own rule (ReadableColors).</li>
 * <li>Labels, text fields, combo boxes, spinners and lists (native controls): checked after
 * each paint; a change shows in the paint that follows at once.</li>
 * <li>Tool bar buttons with text (e.g. the perspective names at the top right): Windows
 * draws their text black on any tool bar. They get the light text colour while a button
 * is shown normally; hot, pressed and checked buttons keep the light Windows highlight
 * with dark text (see WindowHooks).</li>
 * </ul>
 * A replacement keeps the hue (blue stays blue) and reaches 4.5:1; black becomes the
 * normal light text colour. Text on a light background is never changed. A control whose
 * owner keeps setting its colour back many times a second is given up, so the two never
 * repaint each other endlessly.
 */
final class DarkText {

	private static final String MARK = "eclip.darktheme.darkText"; //$NON-NLS-1$
	private static final String LINE_MARK = "eclip.darktheme.darkText.lines"; //$NON-NLS-1$
	private static final String BAR_MARK = "eclip.darktheme.darkText.toolBar"; //$NON-NLS-1$
	private static final String BAR_WAIT = "eclip.darktheme.darkText.toolBarWait"; //$NON-NLS-1$
	private static final String FIXES = "eclip.darktheme.darkText.fixes"; //$NON-NLS-1$
	private static final String GAVE_UP = "eclip.darktheme.darkText.gaveUp"; //$NON-NLS-1$

	/** StyledText's (package private) event type for LineStyleListener (StyledText.LineGetStyle). */
	private static final int LINE_GET_STYLE = 3002;

	/** Labels and fields: a text colour below 4.5:1 is changed (as for lists and consoles). */
	static final double LABEL_TRIGGER = 4.5;
	/** Text areas, editors included: only colours below 3:1 are changed (see the class comment). */
	static final double TEXT_TRIGGER = 3.0;

	/** Backgrounds up to this relative luminance count as dark (as in ReadableColors). */
	private static final double DARK_BACKGROUND = 0.18;
	/**
	 * More fixes than this within FIX_WINDOW ms: the owner sets its colour back on every paint
	 * and the two would repaint each other endlessly, so the control is left alone. People
	 * cause far fewer (typing, moving the caret; scrolling a text area through new coloured
	 * lines fixes at most once per screen refresh, about 120 in 2 s).
	 */
	private static final int MAX_FIXES = 400;
	private static final long FIX_WINDOW = 2000;
	private static final int MAX_CACHE = 4096;
	private static final Object NO_CHANGE = new Object();

	private static Field gradientField, imageField;
	private static boolean noLabelFields;

	private final RGB normal;
	/** Window procedure hooks for tool bar text (null: tool bars stay as Windows draws them). */
	private WindowHooks hooks;
	/** Console colours (null or off: consoles are left alone here too). */
	private final ReadableColors consoles;
	private final int normalRef; // the normal text colour as a Windows COLORREF
	private final Map colors = new HashMap(); // RGB -> Color we allocated
	private final Map fixes = new HashMap(); // Long(fg, bg, rule) -> RGB or NO_CHANGE

	DarkText(Display display, RGB normal, WindowHooks hooks, ReadableColors consoles) {
		this.normal = normal;
		this.hooks = hooks;
		this.consoles = consoles;
		this.normalRef = normal.red | (normal.green << 8) | (normal.blue << 16);
		display.disposeExec(new Runnable() {
			public void run() {
				for (Iterator it = colors.values().iterator(); it.hasNext();) {
					((Color) it.next()).dispose();
				}
				colors.clear();
			}
		});
	}

	/* ------------------------------------------------------------------ text areas */

	/** Starts checking a text area before each paint (once). */
	void install(StyledText t) {
		if (t.getData(MARK) != null) {
			return;
		}
		t.setData(MARK, Boolean.TRUE);
		first(t, textPaint);
		if (t.isListening(LINE_GET_STYLE)) {
			installLines(t);
		}
	}

	/** SWT.Paint of a text area, before the text area paints itself. */
	private final Listener textPaint = new Listener() {
		public void handleEvent(Event e) {
			try {
				StyledText t = (StyledText) e.widget;
				if (t.isDisposed() || t.getData(GAVE_UP) != null) {
					return;
				}
				RGB bg = t.getBackground().getRGB();
				if (!dark(bg)) {
					return; // a light text area: its colours were made for it
				}
				RGB fixed = fix(t.getForeground().getRGB(), bg, TEXT_TRIGGER);
				if (fixed != null) {
					if (!allow(t)) {
						return;
					}
					t.setForeground(color(t.getDisplay(), fixed)); // used by this paint already
				}
				if (t.isListening(LINE_GET_STYLE)) {
					installLines(t); // e.g. its owner added a LineStyleListener after it was coloured
				} else {
					fixRanges(t, e.y, e.height, bg);
				}
			} catch (Throwable x) {
				// a colour problem must never break painting
			}
		}
	};

	/**
	 * Coloured ranges of the lines in [y, y + h): unreadable ones are replaced in one go,
	 * with copies (the text area keeps some of its own range objects; they are not touched).
	 * The replacement is used by this paint, which comes right after.
	 */
	private void fixRanges(StyledText t, int y, int h, RGB bg) {
		int chars = t.getCharCount();
		if (chars == 0 || h <= 0) {
			return;
		}
		int lines = t.getLineCount();
		int firstLine = t.getLineIndex(Math.max(0, y));
		int lastLine = Math.max(firstLine, t.getLineIndex(Math.max(0, y + h - 1)));
		int start = t.getOffsetAtLine(firstLine);
		int end = lastLine + 1 < lines ? t.getOffsetAtLine(lastLine + 1) : chars;
		if (end <= start) {
			return;
		}
		StyleRange[] ranges = t.getStyleRanges(start, end - start, true);
		if (ranges == null || ranges.length == 0) {
			return;
		}
		StyleRange[] changed = null;
		for (int i = 0; i < ranges.length; i++) {
			StyleRange copy = fixedCopy(ranges[i], bg, t.getDisplay());
			if (copy != null) {
				if (changed == null) {
					changed = new StyleRange[ranges.length];
				}
				changed[i] = copy;
			}
		}
		if (changed == null || !allow(t)) {
			return;
		}
		for (int i = 0; i < ranges.length; i++) {
			if (changed[i] == null) {
				changed[i] = (StyleRange) ranges[i].clone();
			}
		}
		t.replaceStyleRanges(start, end - start, changed);
	}

	/** A copy of r with a readable text colour, or null when r is readable (or has no colour of its own). */
	private StyleRange fixedCopy(StyleRange r, RGB bg, Display display) {
		if (r == null || r.foreground == null || r.foreground.isDisposed()) {
			return null; // no colour of its own: the text area's colour, checked above
		}
		RGB rangeBg = r.background != null && !r.background.isDisposed() ? r.background.getRGB() : bg;
		RGB fixed = fix(r.foreground.getRGB(), rangeBg, TEXT_TRIGGER);
		if (fixed == null) {
			return null;
		}
		StyleRange copy = (StyleRange) r.clone();
		copy.foreground = color(display, fixed);
		return copy;
	}

	/**
	 * A text area that colours its lines through a LineStyleListener: one more listener
	 * after the owner's adjusts the colours of each line while it is laid out. Consoles are
	 * left to ReadableColors. Adding it never changes the text area's mode (it is in
	 * listener mode already).
	 */
	private void installLines(StyledText t) {
		if (t.getData(LINE_MARK) != null) {
			return;
		}
		t.setData(LINE_MARK, Boolean.TRUE);
		if (ReadableColors.isConsole(t)) {
			if (consoles != null) {
				consoles.installConsole(t); // (does nothing with -Declip.readablecolors=off)
			}
			return;
		}
		t.addLineStyleListener(lineStyles); // runs after the owner's listener
		// drop the lines laid out so far, so this paint lays them out with the new colours
		t.redrawRange(0, t.getCharCount(), false);
	}

	private final LineStyleListener lineStyles = new LineStyleListener() {
		public void lineGetStyle(LineStyleEvent e) {
			try {
				if (e.styles == null || e.styles.length == 0 || !(e.widget instanceof StyledText)) {
					return;
				}
				StyledText t = (StyledText) e.widget;
				RGB bg = t.getBackground().getRGB();
				if (!dark(bg)) {
					return;
				}
				StyleRange[] changed = null;
				for (int i = 0; i < e.styles.length; i++) {
					StyleRange copy = fixedCopy(e.styles[i], bg, t.getDisplay());
					if (copy != null) {
						if (changed == null) {
							changed = (StyleRange[]) e.styles.clone();
						}
						changed[i] = copy;
					}
				}
				if (changed != null) {
					e.styles = changed; // same order and count: e.ranges (if any) still match
				}
			} catch (Throwable x) {
				// a colour problem must never break painting
			}
		}
	};

	/* ------------------------------------------------------------------ labels and fields */

	/** CLabel: checked just before each paint (once). */
	void install(CLabel l) {
		if (l.getData(MARK) != null) {
			return;
		}
		l.setData(MARK, Boolean.TRUE);
		first(l, labelPaint);
	}

	private final Listener labelPaint = new Listener() {
		public void handleEvent(Event e) {
			try {
				CLabel l = (CLabel) e.widget;
				if (!l.isDisposed() && !paintsOwnBackground(l)) {
					fixForeground(l);
				}
			} catch (Throwable x) {
				// a colour problem must never break painting
			}
		}
	};

	/**
	 * Native label (not a separator), text field, combo box, spinner or list: checked after
	 * each paint (once). Setting a colour repaints these controls (a combo box and a spinner
	 * also repaint their own window, not only the text field inside), so the check runs.
	 */
	void installNative(Control c) {
		if (c.getData(MARK) != null || (c instanceof Label && (c.getStyle() & SWT.SEPARATOR) != 0)) {
			return;
		}
		c.setData(MARK, Boolean.TRUE);
		c.addListener(SWT.Paint, nativePaint);
	}

	private final Listener nativePaint = new Listener() {
		public void handleEvent(Event e) {
			try {
				Control c = (Control) e.widget;
				if (!c.isDisposed()) {
					fixForeground(c); // the change repaints the control
				}
			} catch (Throwable x) {
				// a colour problem must never break painting
			}
		}
	};

	private void fixForeground(Control c) {
		if (c.getData(GAVE_UP) != null) {
			return;
		}
		RGB bg = c.getBackground().getRGB();
		if (!dark(bg)) {
			return;
		}
		RGB fixed = fix(c.getForeground().getRGB(), bg, LABEL_TRIGGER);
		if (fixed != null && allow(c)) {
			c.setForeground(color(c.getDisplay(), fixed));
		}
	}

	/**
	 * True when the label paints a gradient or an image of its owner's behind its text:
	 * its text colour was chosen for those, not for the plain background.
	 */
	private static boolean paintsOwnBackground(CLabel l) {
		if (noLabelFields) {
			return false;
		}
		try {
			if (gradientField == null) {
				Field g = CLabel.class.getDeclaredField("gradientColors"); //$NON-NLS-1$
				Field i = CLabel.class.getDeclaredField("backgroundImage"); //$NON-NLS-1$
				g.setAccessible(true);
				i.setAccessible(true);
				imageField = i;
				gradientField = g;
			}
			return gradientField.get(l) != null || imageField.get(l) != null;
		} catch (Throwable t) {
			noLabelFields = true; // another SWT version: plain backgrounds assumed
			return false;
		}
	}

	/* ------------------------------------------------------------------ tool bars */

	/**
	 * Tool bar: buttons with text get light text (once). A tool bar without text yet (e.g. a
	 * perspective bar before its first named button) is looked at again when it paints.
	 */
	void install(ToolBar t) {
		if (hooks == null || t.getData(BAR_MARK) != null) {
			return;
		}
		if (!hasText(t)) {
			if (t.getData(BAR_WAIT) == null) {
				t.setData(BAR_WAIT, Boolean.TRUE);
				t.addListener(SWT.Paint, barWait);
			}
			return;
		}
		t.setData(BAR_MARK, Boolean.TRUE);
		try {
			hooks.toolBarText(t, normalRef);
		} catch (Throwable x) {
			hooks = null; // e.g. a 64-bit SWT: tool bar text stays as Windows draws it
		}
	}

	private final Listener barWait = new Listener() {
		public void handleEvent(Event e) {
			try {
				ToolBar t = (ToolBar) e.widget;
				if (t.isDisposed() || !hasText(t)) {
					return;
				}
				t.removeListener(SWT.Paint, this);
				t.setData(BAR_WAIT, null);
				install(t);
				t.redraw();
			} catch (Throwable x) {
				// a colour problem must never break painting
			}
		}
	};

	private static boolean hasText(ToolBar t) {
		ToolItem[] items = t.getItems();
		for (int i = 0; i < items.length; i++) {
			if ((items[i].getStyle() & SWT.SEPARATOR) == 0 && items[i].getText().length() > 0) {
				return true;
			}
		}
		return false;
	}

	/* ------------------------------------------------------------------ shared */

	/** Puts the listener in front of the control's other paint listeners (its own painting included). */
	private static void first(Control c, Listener ours) {
		Listener[] others = c.getListeners(SWT.Paint);
		for (int i = 0; i < others.length; i++) {
			c.removeListener(SWT.Paint, others[i]);
		}
		c.addListener(SWT.Paint, ours);
		for (int i = 0; i < others.length; i++) {
			c.addListener(SWT.Paint, others[i]);
		}
	}

	/**
	 * True when another fix of this control is fine: its owner has not set the colour back
	 * more than MAX_FIXES times within FIX_WINDOW ms. Otherwise the control is left alone.
	 */
	private static boolean allow(Control c) {
		long now = System.currentTimeMillis();
		Object o = c.getData(FIXES);
		long[] w = o instanceof long[] ? (long[]) o : null;
		if (w == null || now - w[0] > FIX_WINDOW) {
			w = new long[] { now, 0 };
			c.setData(FIXES, w);
		}
		if (++w[1] > MAX_FIXES) {
			c.setData(GAVE_UP, Boolean.TRUE);
			return false;
		}
		return true;
	}

	private static boolean dark(RGB bg) {
		return ReadableColors.luminance(bg) <= DARK_BACKGROUND;
	}

	/** The readable replacement of fg on bg under the given rule, or null when fg may stay. */
	private RGB fix(RGB fg, RGB bg, double trigger) {
		long key = ((long) pack(fg) << 25) | ((long) pack(bg) << 1) | (trigger == TEXT_TRIGGER ? 1 : 0);
		Long k = new Long(key);
		Object cached = fixes.get(k);
		if (cached == null) {
			RGB computed = ReadableColors.readable(fg, bg, normal, trigger);
			cached = computed == null ? NO_CHANGE : (Object) computed;
			if (fixes.size() >= MAX_CACHE) {
				fixes.clear();
			}
			fixes.put(k, cached);
		}
		return cached == NO_CHANGE ? null : (RGB) cached;
	}

	private static int pack(RGB c) {
		return (c.red << 16) | (c.green << 8) | c.blue;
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
