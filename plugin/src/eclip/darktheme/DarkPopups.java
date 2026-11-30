package eclip.darktheme;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CLabel;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Shell;

/**
 * Pop-ups of the editors (hovers, descriptions) that would show the theme's light syntax
 * colours on a light background get the panel tone instead (off with -Declip.darkpopups=off).
 *
 * <p>Code pop-ups colour their text with the editor's syntax colours but some take their
 * background from the system tooltip colour (light yellow), e.g. the macro expansion hover of
 * the C/C++ editor (CDT 7 sets its title and parts of it to the system colours whatever the
 * source hover setting is) or a source hover where that setting is still "System Default".
 * Light text on a light background can hardly be read. Just before such a text area paints,
 * when its background is light and some of its text is below 3:1 on it, the whole pop-up
 * (its window, panels, title and status labels and the text area) gets the panel background
 * {@link Palette#PANEL} and light text, as IntelliJ's pop-ups. Pop-ups whose text is readable
 * on their light background (black on yellow, HTML documentation) are left as they are.</p>
 */
final class DarkPopups {

	private static final String MARK = "eclip.darktheme.darkPopups"; //$NON-NLS-1$
	private static final String DONE = "eclip.darktheme.darkPopups.done"; //$NON-NLS-1$
	/** Text below this contrast counts as unreadable (the rule DarkText uses for text areas). */
	private static final double TRIGGER = 3.0;
	/** Backgrounds above this relative luminance count as light. */
	private static final double LIGHT = 0.5;
	/** A pop-up coloured more often than this (its owner keeps setting it back) is left alone. */
	private static final int MAX_TIMES = 20;

	private final Color panel;
	private final Color text;
	private final Color editorText;
	private final Color hint;

	DarkPopups(Display display) {
		panel = new Color(display, Palette.PANEL);
		text = new Color(display, Palette.TEXT);
		editorText = new Color(display, Palette.EDITOR_TEXT);
		hint = new Color(display, Palette.HINT);
		display.disposeExec(new Runnable() {
			public void run() {
				panel.dispose();
				text.dispose();
				editorText.dispose();
				hint.dispose();
			}
		});
	}

	/**
	 * True for a control in a pop-up window (tool / on-top window, not a dialog) that belongs to
	 * the given main window shell, directly or through another pop-up (the description beside
	 * the content assist list).
	 */
	static boolean inPopupOf(Control c, Shell[] mainShells) {
		Shell shell = c.getShell();
		if ((shell.getStyle() & (SWT.TOOL | SWT.ON_TOP)) == 0) {
			return false;
		}
		Composite p = shell.getParent();
		for (int depth = 0; p != null && depth < 4; depth++) {
			Shell s = p.getShell();
			for (int i = 0; i < mainShells.length; i++) {
				if (mainShells[i] == s) {
					return true;
				}
			}
			p = s.getParent();
		}
		return false;
	}

	/** Starts checking a text area of a pop-up just before it paints (once per text area). */
	void watch(StyledText t) {
		if (t.getData(MARK) != null) {
			return;
		}
		t.setData(MARK, Boolean.TRUE);
		Listener[] others = t.getListeners(SWT.Paint);
		for (int i = 0; i < others.length; i++) {
			t.removeListener(SWT.Paint, others[i]);
		}
		t.addListener(SWT.Paint, check);
		for (int i = 0; i < others.length; i++) {
			t.addListener(SWT.Paint, others[i]);
		}
	}

	private final Listener check = new Listener() {
		public void handleEvent(Event e) {
			try {
				StyledText t = (StyledText) e.widget;
				if (t.isDisposed()) {
					return;
				}
				RGB bg = t.getBackground().getRGB();
				Shell shell = t.getShell();
				boolean lightText = ReadableColors.luminance(bg) > LIGHT;
				if (lightText ? !unreadable(t, bg) : !lightAround(t, shell)) {
					// readable on its light background, or a dark text area in a dark pop-up
					return;
				}
				Object times = shell.getData(DONE);
				int n = times instanceof Integer ? ((Integer) times).intValue() : 0;
				if (n >= MAX_TIMES) {
					return;
				}
				shell.setData(DONE, new Integer(n + 1));
				darken(shell);
			} catch (Throwable x) {
				// a colour problem must never break painting
			}
		}
	};

	/** True when the text area's own text colour or one of its coloured ranges is below 3:1 on bg. */
	private static boolean unreadable(StyledText t, RGB bg) {
		double lb = ReadableColors.luminance(bg);
		if (ReadableColors.contrast(ReadableColors.luminance(t.getForeground().getRGB()), lb) < TRIGGER
				&& t.getCharCount() > 0) {
			return true;
		}
		StyleRange[] ranges = t.getStyleRanges();
		for (int i = 0; i < ranges.length; i++) {
			Color fg = ranges[i].foreground;
			if (fg != null && !fg.isDisposed() && ranges[i].length > 0
					&& ReadableColors.contrast(ReadableColors.luminance(fg.getRGB()), lb) < TRIGGER) {
				return true;
			}
		}
		return false;
	}

	/**
	 * True when a dark text area sits in a light pop-up: e.g. the macro expansion hover of CDT 7
	 * takes its code background from the source hover setting (dark) but paints its title
	 * ("Macro Expansion") and status line in the system tooltip colours (light yellow).
	 */
	private static boolean lightAround(StyledText t, Shell shell) {
		if (ReadableColors.luminance(shell.getBackground().getRGB()) > LIGHT) {
			return true;
		}
		Control[] siblings = t.getParent().getChildren();
		for (int i = 0; i < siblings.length; i++) {
			if ((siblings[i] instanceof Label || siblings[i] instanceof CLabel)
					&& ReadableColors.luminance(siblings[i].getBackground().getRGB()) > LIGHT) {
				return true;
			}
		}
		return false;
	}

	/** The pop-up window and everything in it on the panel tone, its text light. */
	private void darken(Control c) {
		if (c.isDisposed()) {
			return;
		}
		if (c instanceof StyledText) {
			c.setBackground(panel);
			if (!readable(c.getForeground().getRGB())) {
				c.setForeground(editorText); // unstyled text, as in the editor
			}
		} else if (c instanceof Label || c instanceof CLabel) {
			c.setBackground(panel);
			if (!readable(c.getForeground().getRGB())) {
				// titles light, the grey status text ("Press 'F2' for focus") as a hint
				RGB fg = c.getForeground().getRGB();
				c.setForeground(ReadableColors.luminance(fg) > 0.05 ? hint : text);
			}
		} else if (c instanceof Composite) {
			c.setBackground(panel);
		}
		if (c instanceof Composite) {
			Control[] children = ((Composite) c).getChildren();
			for (int i = 0; i < children.length; i++) {
				darken(children[i]);
			}
		}
		c.redraw();
	}

	/** True when fg can be read on the panel tone (4.5:1). */
	private static boolean readable(RGB fg) {
		return ReadableColors.contrast(ReadableColors.luminance(fg), ReadableColors.luminance(Palette.PANEL)) >= 4.5;
	}
}
