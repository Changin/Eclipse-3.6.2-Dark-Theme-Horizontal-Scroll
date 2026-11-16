package eclip.darktheme;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.DateTime;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.List;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Spinner;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.ui.forms.IFormColors;
import org.eclipse.ui.forms.widgets.ExpandableComposite;
import org.eclipse.ui.forms.widgets.Form;
import org.eclipse.ui.forms.widgets.FormText;
import org.eclipse.ui.forms.widgets.ScrolledForm;
import org.eclipse.ui.forms.widgets.Section;
import org.eclipse.ui.forms.widgets.SharedScrolledComposite;
import org.eclipse.ui.forms.widgets.ToggleHyperlink;

/**
 * Dark form pages (Eclipse Forms: the PDE plug-in manifest editor, Mylyn task editors,
 * cheat sheets, ...).
 *
 * <p>A form toolkit colours every widget it makes white right after making it. The
 * theme colours widgets later, just before their first layout, which normally comes
 * after the toolkit. But a form lays itself out while it is still being built (a
 * scrolled form does so as soon as it exists), so for part of its widgets the toolkit's
 * white comes after the theme's colour; that left the page background outside the
 * sections white. So the widgets of a form are checked again at every following skin
 * run (SWT runs one before it handles each event, so before the page is first painted)
 * until the event loop is idle, and coloured again when their colours were changed.</p>
 *
 * <p>The parts a form paints from colours of its own get dark ones through the forms
 * API, again whenever the toolkit set its own: the heading (gradient, separator lines,
 * title text), the section title bars (gradient, border, title text) and the expand
 * arrows. Title texts keep their blue, made light enough to read. The title bar shows
 * through the controls on it (title, arrow, title tool bar), as in the light design.</p>
 *
 * <p>Needs the org.eclipse.ui.forms bundle (an optional dependency): when it is
 * missing this class cannot load and the caller does without it.</p>
 */
final class DarkForms {

	/** Data key: {@link #WATCHED} while the control is checked again, then {@link #DONE}. */
	private static final String STATE = "eclip.darktheme.forms"; //$NON-NLS-1$
	/** Data key: background and text colour (packed in a Long) after the theme coloured the control. */
	private static final String EXPECT = "eclip.darktheme.forms.colors"; //$NON-NLS-1$
	private static final String WATCHED = "watched", DONE = "done"; //$NON-NLS-1$ //$NON-NLS-2$
	/** Data key: how often the control was coloured again. */
	private static final String RECOLOURS = "eclip.darktheme.forms.recolours"; //$NON-NLS-1$
	private static final int MAX_RECOLOURS = 10;

	/** Heading: gradient from top to bottom, separator lines, hover backgrounds of the title. */
	private static final RGB HEAD_TOP = new RGB(60, 63, 65);
	private static final RGB HEAD_BOTTOM = new RGB(43, 43, 43);
	private static final RGB KEYLINE1 = new RGB(75, 75, 75);
	private static final RGB KEYLINE2 = new RGB(30, 30, 30);
	private static final RGB HOVER_LIGHT = new RGB(66, 70, 74);
	private static final RGB HOVER_FULL = new RGB(80, 84, 88);
	/** Section title bar: gradient end colour (the start is the section background) and border. */
	private static final RGB TITLE_BAR = new RGB(60, 63, 66);
	private static final RGB TITLE_BORDER = new RGB(85, 90, 96);

	private static Field titleField, labelField;
	private static boolean noTitleField, noLabelField;

	private final DarkThemeStartup theme;
	private final Display display;
	/** The theme's normal text colour and panel colour. */
	private final RGB normal, panel;
	private final java.util.List watched = new ArrayList();
	private boolean scheduled;
	private final Map colors = new HashMap(); // RGB -> Color we allocated

	DarkForms(DarkThemeStartup theme, Display display, RGB normal, RGB panel) {
		this.theme = theme;
		this.display = display;
		this.normal = normal;
		this.panel = panel;
		// load the forms classes now, so that a missing forms bundle shows here
		Class[] used = { Form.class, ScrolledForm.class, Section.class, ExpandableComposite.class,
				SharedScrolledComposite.class, FormText.class, ToggleHyperlink.class, IFormColors.class };
		if (used.length == 0) {
			throw new IllegalStateException();
		}
		display.disposeExec(new Runnable() {
			public void run() {
				for (Iterator it = colors.values().iterator(); it.hasNext();) {
					((Color) it.next()).dispose();
				}
				colors.clear();
			}
		});
	}

	/** True when c is a control of a form that the theme coloured already. */
	boolean owns(Control c) {
		return c.getData(STATE) != null;
	}

	/** The theme has just coloured c (its first skin event). */
	void skinned(Control c) {
		if (!inForm(c)) {
			return;
		}
		c.setData(STATE, WATCHED);
		expect(c);
		watched.add(c);
		c.reskin(SWT.NONE); // check it again at the next skin run
		if (!scheduled) {
			scheduled = true;
			display.asyncExec(finish);
		}
	}

	/** Another skin event of a control of a form (one this class asked for, or someone's reskin). */
	void skinEvent(Control c) {
		if (c.getData(STATE) != WATCHED) {
			return; // checked until the event loop was idle: nothing to do
		}
		check(c);
		c.reskin(SWT.NONE);
	}

	/** Runs when the event loop is idle: the last check, then the controls are left alone. */
	private final Runnable finish = new Runnable() {
		public void run() {
			scheduled = false;
			Control[] batch = (Control[]) watched.toArray(new Control[watched.size()]);
			watched.clear();
			for (int i = 0; i < batch.length; i++) {
				Control c = batch[i];
				if (!c.isDisposed()) {
					check(c);
				}
			}
			for (int i = 0; i < batch.length; i++) {
				if (!batch[i].isDisposed()) {
					batch[i].setData(STATE, DONE);
				}
			}
		}
	};

	/**
	 * Colours c again when its colours were changed since the theme coloured it (by the
	 * form toolkit), and gives the heading and title bars dark colours again when the
	 * toolkit set its own. Changes nothing (and so repaints nothing) otherwise.
	 */
	private void check(Control c) {
		try {
			Object was = c.getData(EXPECT);
			boolean recoloured = was == null || !was.equals(colorsOf(c));
			if (recoloured) {
				// a control whose owner keeps changing its colours is given up after a while
				Integer n = (Integer) c.getData(RECOLOURS);
				int count = n == null ? 1 : n.intValue() + 1;
				c.setData(RECOLOURS, new Integer(count));
				if (count > MAX_RECOLOURS) {
					c.setData(STATE, DONE);
					return;
				}
				theme.colorize(c);
				if (onTitleBar(c)) {
					showTitleBar(c, 0); // not the panel colour there, see decorateSection
				}
				expect(c);
			}
			// colouring a form or section passes the colour on to its parts: decorate again
			if (c instanceof ScrolledForm) {
				Form f = ((ScrolledForm) c).getForm();
				if (f != null && !f.isDisposed() && (recoloured || needsDecoration(f))) {
					decorateForm(f);
				}
			} else if (c instanceof Form) {
				if (recoloured || needsDecoration((Form) c)) {
					decorateForm((Form) c);
				}
			} else if (c instanceof ExpandableComposite) {
				if (recoloured || needsDecoration((ExpandableComposite) c)) {
					decorateSection((ExpandableComposite) c);
				}
			}
			// a new control on a title bar (e.g. its tool bar) needs the section's colours too
			Composite p = c.getParent();
			if (p instanceof ExpandableComposite && needsDecoration((ExpandableComposite) p)) {
				decorateSection((ExpandableComposite) p);
			}
			// The colours as they are now are the ones to keep: the next check must find
			// nothing to do, or it would repaint the page over and over.
			expect(c);
		} catch (Throwable t) {
			// leave this one as it is
		}
	}

	private boolean needsDecoration(Form f) {
		if (!isDark(f.getBackground().getRGB())) {
			return false;
		}
		Color line = f.getHeadColor(IFormColors.H_BOTTOM_KEYLINE2);
		return (line != null && !ours(line)) || !ours(f.getForeground());
	}

	/** Heading of a form: dark gradient and separator lines (when it has them), readable title. */
	private void decorateForm(Form f) {
		if (!isDark(f.getBackground().getRGB())) {
			return; // not a page the theme darkened
		}
		// The toolkit's decorateFormHeading sets the separator lines with the gradient.
		boolean decorated = f.getHeadColor(IFormColors.H_BOTTOM_KEYLINE2) != null && f.getBackgroundImage() == null;
		if (decorated) {
			f.setTextBackground(new Color[] { color(HEAD_TOP), color(HEAD_BOTTOM) }, new int[] { 100 }, true);
			f.setHeadColor(IFormColors.H_BOTTOM_KEYLINE1, color(KEYLINE1));
			f.setHeadColor(IFormColors.H_BOTTOM_KEYLINE2, color(KEYLINE2));
			f.setHeadColor(IFormColors.H_HOVER_LIGHT, color(HOVER_LIGHT));
			f.setHeadColor(IFormColors.H_HOVER_FULL, color(HOVER_FULL));
		}
		RGB headBg = decorated ? HEAD_TOP : f.getBackground().getRGB();
		Color title = color(readable(f.getForeground().getRGB(), headBg));
		f.setForeground(title); // the title and the message of the heading
		if (decorated) {
			f.setHeadColor(IFormColors.TB_TOGGLE, title);
			f.setHeadColor(IFormColors.TB_TOGGLE_HOVER, color(normal));
		}
		f.getHead().redraw();
		expect(f);
		expectTree(f.getHead(), 0); // the heading's parts now show its gradient
	}

	private boolean needsDecoration(ExpandableComposite ec) {
		if (!isDark(ec.getBackground().getRGB())) {
			return false;
		}
		int style = ec.getExpansionStyle();
		boolean titleBar = (style & (ExpandableComposite.TITLE_BAR | ExpandableComposite.SHORT_TITLE_BAR)) != 0;
		if (titleBar && ec instanceof Section && !ours(((Section) ec).getTitleBarBackground())) {
			return true;
		}
		ToggleHyperlink toggle = toggle(ec);
		if ((titleBar || (toggle != null && !noTitleField)) && !ours(ec.getTitleBarForeground())) {
			return true;
		}
		return toggle != null && (!ours(toggle.getDecorationColor()) || !ours(toggle.getHoverDecorationColor()));
	}

	/** Section or other expandable part: title bar, title text and expand arrow colours. */
	private void decorateSection(ExpandableComposite ec) {
		if (!isDark(ec.getBackground().getRGB())) {
			return; // not a part the theme darkened
		}
		int style = ec.getExpansionStyle();
		boolean titleBar = (style & (ExpandableComposite.TITLE_BAR | ExpandableComposite.SHORT_TITLE_BAR)) != 0;
		RGB titleBg = ec.getBackground().getRGB();
		if (titleBar && ec instanceof Section) {
			Section s = (Section) ec;
			titleBg = TITLE_BAR;
			s.setTitleBarBackground(color(TITLE_BAR));
			s.setTitleBarGradientBackground(color(TITLE_BAR));
			s.setTitleBarBorderColor(color(TITLE_BORDER));
			if (s.getBackgroundImage() != null) {
				// the section keeps its title bar gradient as an image; it drops it on resize
				s.notifyListeners(SWT.Resize, new Event());
			}
		}
		ToggleHyperlink toggle = toggle(ec);
		// Title text: the toolkit gives it the (dark) blue of the expand arrow.
		Color current = ec.getTitleBarForeground();
		RGB base = current != null ? current.getRGB()
				: toggle != null && toggle.getDecorationColor() != null ? toggle.getDecorationColor().getRGB()
						: ec.getForeground().getRGB();
		Color title = color(readable(base, titleBg));
		ec.setTitleBarForeground(title);
		if (!titleBar && toggle != null) {
			// Without a title bar the colour is not kept, and the arrow sets the title to
			// it on every repaint (no colour: black), so it is kept here instead.
			setTitleColor(ec, title);
		}
		if (toggle != null) {
			Color arrow = toggle.getDecorationColor();
			ec.setToggleColor(color(readable(arrow != null ? arrow.getRGB() : toggle.getForeground().getRGB(), titleBg)));
			Color hover = toggle.getHoverDecorationColor();
			ec.setActiveToggleColor(hover != null ? color(readable(hover.getRGB(), titleBg)) : title);
		}
		if ((style & ExpandableComposite.TITLE_BAR) != 0) {
			// The title, the arrow and the title tool bar are meant to show the title bar
			// through them (they inherit the section's background), but the theme gave
			// them the panel colour, which leaves dark boxes on the bar. Only these: the
			// client would show the title bar's gradient image tiled over the whole section.
			Control[] parts = titleBarParts(ec);
			for (int i = 0; i < parts.length; i++) {
				if (parts[i] != null && !parts[i].isDisposed()) {
					showTitleBar(parts[i], 0);
				}
			}
		}
		ec.redraw();
		expect(ec);
	}

	/** The controls on the title bar of ec: its expand arrow, its title and its title tool bar. */
	private static Control[] titleBarParts(ExpandableComposite ec) {
		Control label = null;
		if (!noLabelField) {
			try {
				if (labelField == null) {
					Field f = ExpandableComposite.class.getDeclaredField("textLabel"); //$NON-NLS-1$
					f.setAccessible(true);
					labelField = f;
				}
				label = (Control) labelField.get(ec);
			} catch (Throwable t) {
				noLabelField = true; // another forms version: the title keeps a box of the panel colour
			}
		}
		return new Control[] { toggle(ec), label, ec.getTextClient() };
	}

	/** Lets a control on a title bar inherit the title bar, if it has the theme's panel colour. */
	private void showTitleBar(Control k, int depth) {
		if (k instanceof Text || k instanceof Combo || k instanceof Spinner || k instanceof Table || k instanceof Tree
				|| k instanceof List || k instanceof StyledText || k instanceof DateTime
				|| (k instanceof Button && (k.getStyle() & (SWT.CHECK | SWT.RADIO)) == 0)) {
			return; // fields and push buttons keep their own face
		}
		if (panel.equals(k.getBackground().getRGB())) {
			k.setBackground(null);
		} else if (k.getData(EXPECT) == null) {
			return; // a colour of the owner's choice
		}
		expect(k);
		if (k instanceof Composite && depth < 3) {
			Control[] kids = ((Composite) k).getChildren();
			for (int i = 0; i < kids.length; i++) {
				showTitleBar(kids[i], depth + 1);
			}
		}
	}

	/** True when c sits on the title bar of a section (title, arrow, title tool bar and its parts). */
	private static boolean onTitleBar(Control c) {
		Control k = c;
		for (int depth = 0; depth < 4 && k != null; depth++) {
			Composite p = k.getParent();
			if (p instanceof ExpandableComposite) {
				ExpandableComposite ec = (ExpandableComposite) p;
				if ((ec.getExpansionStyle() & ExpandableComposite.TITLE_BAR) == 0) {
					return false;
				}
				Control[] parts = titleBarParts(ec);
				for (int i = 0; i < parts.length; i++) {
					if (parts[i] == k) {
						return true;
					}
				}
				return false;
			}
			if (p instanceof Shell) {
				return false;
			}
			k = p;
		}
		return false;
	}

	private static ToggleHyperlink toggle(ExpandableComposite ec) {
		Control[] kids = ec.getChildren();
		for (int i = 0; i < kids.length; i++) {
			if (kids[i] instanceof ToggleHyperlink) {
				return (ToggleHyperlink) kids[i];
			}
		}
		return null;
	}

	/** Sets the title colour field of an expandable part without title bar (see decorateSection). */
	private static void setTitleColor(ExpandableComposite ec, Color c) {
		if (noTitleField) {
			return;
		}
		try {
			if (titleField == null) {
				Field f = ExpandableComposite.class.getDeclaredField("titleBarForeground"); //$NON-NLS-1$
				f.setAccessible(true);
				titleField = f;
			}
			titleField.set(ec, c);
		} catch (Throwable t) {
			noTitleField = true; // another forms version: the title may get dark again when hovered
		}
	}

	/** True when the control is part of a form (or is one). */
	private static boolean inForm(Control c) {
		for (Control k = c; k != null; k = k.getParent()) {
			if (k instanceof Form || k instanceof SharedScrolledComposite || k instanceof ExpandableComposite
					|| k instanceof FormText) {
				return true;
			}
			if (k instanceof Shell) {
				return false;
			}
		}
		return false;
	}

	/** Remembers the control's colours as the ones it should keep. */
	private static void expect(Control c) {
		if (c.getData(STATE) != null) {
			c.setData(EXPECT, colorsOf(c));
		}
	}

	private static void expectTree(Control c, int depth) {
		expect(c);
		if (c instanceof Composite && depth < 4) {
			Control[] kids = ((Composite) c).getChildren();
			for (int i = 0; i < kids.length; i++) {
				expectTree(kids[i], depth + 1);
			}
		}
	}

	private static Long colorsOf(Control c) {
		RGB b = c.getBackground().getRGB(), f = c.getForeground().getRGB();
		long packed = ((long) ((b.red << 16) | (b.green << 8) | b.blue) << 24) | ((f.red << 16) | (f.green << 8) | f.blue);
		return new Long(packed);
	}

	/**
	 * True when the colour is one this class set. Compared by value: a control returns a
	 * new Color object for its colours every time.
	 */
	private boolean ours(Color c) {
		return c != null && colors.containsKey(c.getRGB());
	}

	private RGB readable(RGB fg, RGB bg) {
		RGB fixed = ReadableColors.readable(fg, bg, normal);
		return fixed != null ? fixed : fg;
	}

	private Color color(RGB rgb) {
		Color c = (Color) colors.get(rgb);
		if (c == null) {
			c = new Color(display, rgb);
			colors.put(rgb, c);
		}
		return c;
	}

	private static boolean isDark(RGB rgb) {
		return (rgb.red * 299 + rgb.green * 587 + rgb.blue * 114) / 1000 < 128;
	}
}
