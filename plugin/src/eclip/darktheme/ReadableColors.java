package eclip.darktheme;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.LineStyleEvent;
import org.eclipse.swt.custom.LineStyleListener;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Item;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.part.PageBook;

/**
 * Keeps text readable on the dark background where plugins and frameworks
 * choose their own text colours: items of trees and tables (e.g. file names that a
 * label decorator colours blue) and the output of consoles (e.g. the Ant console's
 * blue and black messages, or a framework's console streams). Those colours were
 * picked for a white background and are nearly invisible on a dark one.
 *
 * <p>A text colour whose contrast with its background is below 4.5:1 (the WCAG AA
 * level for normal text) is replaced by the same hue made lighter until it reaches
 * 4.5:1, so blue stays blue. Near-black text becomes the normal light text colour.
 * Colours that are already readable, and anything drawn on a light background, are
 * left alone.</p>
 *
 * <p>Trees and tables: three places a colour can come from are covered: the whole
 * item ({@code setForeground(Color)}), one cell (JFace viewers, label decorators,
 * {@code IColorProvider}) and coloured ranges of a JFace styled label
 * ({@code StyledCellLabelProvider}). The replacement is written back at the level the
 * colour came from, so the next colour the owner sets still wins. Owner-drawn
 * controls are fixed in EraseItem, just before each item is drawn; natively drawn
 * ones are checked after each paint instead, because adding an EraseItem listener
 * would switch them to SWT's own item drawing.</p>
 *
 * <p>Consoles: the colours a console computes for each line (its streams, links) are
 * adjusted while the line is drawn; nothing is stored, so changing the console colour
 * preferences still works. Only text areas that already colour their lines through a
 * LineStyleListener and sit in a page-book view (the Console view) are touched: text
 * editors keep their syntax colours exactly as set.</p>
 *
 * <p>Backgrounds (with {@link DarkBackgrounds}): a light background that the owner gave a
 * cell, a whole item or a coloured range of a styled label, on a dark table or tree (white
 * for cells that can be edited, grey, yellow, pink ...), is replaced by its dark counterpart
 * before the text colour is checked, again at the level the owner set it. These are the
 * colours SWT draws the cell with, however the owner set them (item or cell colours, JFace
 * colour providers, styled labels). Text on a background darkened this way is always made
 * readable, also when the text colour fixes are switched off.</p>
 */
final class ReadableColors implements Listener {

	private static final String MARK = "eclip.darktheme.readableColors"; //$NON-NLS-1$

	/** StyledText's (package private) event type for LineStyleListener (StyledText.LineGetStyle). */
	private static final int LINE_GET_STYLE = 3002;

	/**
	 * Item data key under which JFace keeps a cell's StyleRange[] (ViewerRow, 3.4+):
	 * Policy.JFACE + "styled_label_key_" + column index, with no dot in between.
	 */
	private static final String STYLE_KEY = "org.eclipse.jfacestyled_label_key_"; //$NON-NLS-1$
	private static final String[] STYLE_KEYS = new String[16];

	private static final double MIN_CONTRAST = 4.5;
	/** Backgrounds up to this relative luminance count as dark (the panels, #2B2D30, are 0.026). */
	private static final double DARK_BACKGROUND = 0.18;
	private static final int MAX_CACHE = 4096;
	/** Upper bound of rows checked per paint (a screen holds far fewer). */
	private static final int MAX_ROWS = 1000;
	private static final Object NO_CHANGE = new Object();

	private final RGB normal;                       // the theme's normal text colour
	/** Text colours are made readable (off with -Declip.readablecolors=off). */
	private final boolean text;
	/** Light cell backgrounds become dark (null: off with -Declip.darkcells=off). */
	private final DarkBackgrounds backgrounds;
	private boolean nativeRows = true;              // NativeTreeRows works on this SWT
	private final Map colors = new HashMap();       // RGB -> Color we allocated
	private final Map fixes = new HashMap();        // Long(fg,bg) -> RGB or NO_CHANGE

	ReadableColors(Display display, RGB normal, boolean text, DarkBackgrounds backgrounds) {
		this.normal = normal;
		this.text = text;
		this.backgrounds = backgrounds;
		display.disposeExec(new Runnable() {
			public void run() {
				for (Iterator it = colors.values().iterator(); it.hasNext();) {
					((Color) it.next()).dispose();
				}
				colors.clear();
			}
		});
	}

	/* ------------------------------------------------------------------ trees and tables */

	/**
	 * Natively drawn trees and tables: checks the rows that were just painted. The
	 * fixed colour shows on the next paint, which the colour change itself requests.
	 */
	private final Listener paintCheck = new Listener() {
		public void handleEvent(Event e) {
			try {
				if (e.widget.isDisposed()) {
					return;
				}
				if (e.widget instanceof Tree) {
					fixTreeRows((Tree) e.widget, e.y, e.y + e.height);
				} else if (e.widget instanceof Table) {
					fixTableRows((Table) e.widget, e.y, e.y + e.height);
				} else {
					return;
				}
				Control c = (Control) e.widget;
				if (c.isListening(SWT.EraseItem)) {
					// Someone made the control owner-drawn since (e.g. a styled label
					// provider): from now on fix each item before it is drawn.
					c.removeListener(SWT.Paint, this);
					c.addListener(SWT.EraseItem, ReadableColors.this);
				}
			} catch (Throwable t) {
				// a colour problem must never break painting
			}
		}
	};

	/** Starts watching one tree (once). */
	void install(Tree tree) {
		installItems(tree);
	}

	/** Starts watching one table (once). */
	void install(Table table) {
		installItems(table);
	}

	private void installItems(Control c) {
		if (c.getData(MARK) != null) {
			return;
		}
		c.setData(MARK, Boolean.TRUE);
		if (c.isListening(SWT.EraseItem)) {
			// Owner-drawn (JFace styled labels: Package/Project Explorer): fix each
			// item just before it is drawn, so the new colour is used at once.
			c.addListener(SWT.EraseItem, this);
		} else {
			// Natively drawn (e.g. Navigator): an EraseItem listener would make SWT draw
			// the items itself, which moves icons and text. Check the painted rows
			// afterwards instead, which leaves the drawing untouched.
			c.addListener(SWT.Paint, paintCheck);
		}
	}

	/** EraseItem: one cell is about to be drawn. */
	public void handleEvent(Event e) {
		try {
			if (e.item instanceof TreeItem && !e.item.isDisposed()) {
				fixItem((TreeItem) e.item, e.index);
			} else if (e.item instanceof TableItem && !e.item.isDisposed()) {
				fixItem((TableItem) e.item, e.index);
			}
		} catch (Throwable t) {
			// a colour problem must never break painting
		}
	}

	/** Fixes every cell of the visible tree rows that overlap y range [top, bottom). */
	private void fixTreeRows(Tree tree, int top, int bottom) {
		TreeItem item = tree.getTopItem();
		int columns = Math.max(1, tree.getColumnCount());
		Map children = null; // parent -> TreeItem[], portable walk only, this pass only
		for (int n = 0; item != null && n < MAX_ROWS; n++) {
			Rectangle b = item.getBounds();
			if (b.height > 0 && b.y >= bottom) {
				break;
			}
			if (b.y + b.height > top) {
				for (int i = 0; i < columns; i++) {
					fixItem(item, i);
				}
			}
			TreeItem next = null;
			if (nativeRows) {
				try {
					next = NativeTreeRows.nextVisible(tree, item);
				} catch (Throwable t) {
					nativeRows = false; // e.g. another SWT port: use the public API from now on
				}
			}
			if (!nativeRows) {
				if (children == null) {
					children = new HashMap();
				}
				next = nextVisible(tree, item, children);
			}
			item = next;
		}
	}

	/** Fixes every cell of the visible table rows that overlap y range [top, bottom). */
	private void fixTableRows(Table table, int top, int bottom) {
		int count = table.getItemCount();
		if (count == 0) {
			return;
		}
		int first = Math.max(0, table.getTopIndex());
		int rowHeight = Math.max(1, table.getItemHeight());
		int last = Math.min(count - 1, first + table.getClientArea().height / rowHeight + 1);
		int columns = Math.max(1, table.getColumnCount());
		for (int r = first; r <= last && r - first < MAX_ROWS; r++) {
			TableItem item = table.getItem(r);
			Rectangle b = item.getBounds();
			if (b.y >= bottom) {
				break;
			}
			if (b.y + b.height > top) {
				for (int i = 0; i < columns; i++) {
					fixItem(item, i);
				}
			}
		}
	}

	/** Portable version: the row shown below item (depth-first through expanded items), or null. */
	private static TreeItem nextVisible(Tree tree, TreeItem item, Map children) {
		if (item.getExpanded()) {
			TreeItem[] kids = children(tree, item, children);
			if (kids.length > 0) {
				return kids[0];
			}
		}
		for (TreeItem cur = item; cur != null; cur = cur.getParentItem()) {
			TreeItem[] siblings = children(tree, cur.getParentItem(), children);
			for (int i = 0; i < siblings.length - 1; i++) {
				if (siblings[i] == cur) {
					return siblings[i + 1];
				}
			}
		}
		return null;
	}

	private static TreeItem[] children(Tree tree, TreeItem parent, Map cache) {
		Object key = parent == null ? (Object) tree : parent;
		TreeItem[] kids = (TreeItem[]) cache.get(key);
		if (kids == null) {
			kids = parent == null ? tree.getItems() : parent.getItems();
			cache.put(key, kids);
		}
		return kids;
	}

	/** One cell of a TreeItem or TableItem (the two have the same colour API). */
	private void fixItem(Item item, int index) {
		boolean tree = item instanceof TreeItem;
		TreeItem ti = tree ? (TreeItem) item : null;
		TableItem ta = tree ? null : (TableItem) item;
		RGB bg = (tree ? ti.getBackground(index) : ta.getBackground(index)).getRGB();
		boolean darkened = false;

		// 0) A light background the owner gave this cell or the whole item, on a dark table
		//    or tree: its dark counterpart, written where the owner set it (so the owner's
		//    next colour still wins and is checked again). A table reads the colour again
		//    after EraseItem, so there it shows in this same paint; otherwise the change
		//    repaints the row.
		if (backgrounds != null) {
			Control parent = tree ? (Control) ti.getParent() : (Control) ta.getParent();
			RGB own = parent.getBackground().getRGB();
			if (!bg.equals(own)) {
				RGB dark = backgrounds.dark(bg, own);
				if (dark != null) {
					Color c = color(item.getDisplay(), dark);
					RGB whole = (tree ? ti.getBackground() : ta.getBackground()).getRGB();
					if (bg.equals(whole)) {
						if (tree) {
							ti.setBackground(c); // the colour comes from the whole item
						} else {
							ta.setBackground(c);
						}
					} else if (tree) {
						ti.setBackground(index, c); // this cell has its own colour
					} else {
						ta.setBackground(index, c);
					}
					bg = dark;
					darkened = true;
				}
			}
		}

		// 1) The cell's text colour. In EraseItem SWT reads it again after the event,
		//    so the new colour is used in this same paint; after a native paint the
		//    change itself repaints the row. On a background darkened in 0) the text is
		//    always made readable (the owner chose it for the light one), also with the
		//    text colour fixes switched off.
		RGB fg = (tree ? ti.getForeground(index) : ta.getForeground(index)).getRGB();
		RGB fixed = text || darkened ? fixFor(fg, bg) : null;
		if (fixed != null) {
			Color c = color(item.getDisplay(), fixed);
			RGB whole = (tree ? ti.getForeground() : ta.getForeground()).getRGB();
			if (fg.equals(whole)) {
				// the colour comes from the whole item
				if (tree) {
					ti.setForeground(c);
				} else {
					ta.setForeground(c);
				}
			} else if (tree) {
				ti.setForeground(index, c); // this cell has its own colour (JFace viewers)
			} else {
				ta.setForeground(index, c);
			}
		}

		// 2) Coloured ranges of a JFace styled label (e.g. a blue part of the name).
		String key = styleKey(index);
		Object data = item.getData(key);
		if (!(data instanceof StyleRange[])) {
			return;
		}
		StyleRange[] changed = fixRanges((StyleRange[]) data, bg, null, item.getDisplay());
		if (changed != null) {
			item.setData(key, changed);
			// JFace laid the text out (MeasureItem) before this event, so paint the row again.
			Control parent = tree ? (Control) ti.getParent() : (Control) ta.getParent();
			Rectangle b = tree ? ti.getBounds(index) : ta.getBounds(index);
			int width = Math.max(((Composite) parent).getClientArea().width, b.x + b.width);
			parent.redraw(0, b.y, width, b.height, false);
		}
	}

	/* ------------------------------------------------------------------ form text */

	private static final String FORM_TEXT = "org.eclipse.ui.forms.widgets.FormText"; //$NON-NLS-1$

	/**
	 * Form text (the rich text of form pages: PDE editors, cheat sheets, help) paints
	 * its text itself in its foreground colour, which the form toolkit sets to the
	 * list text colour (black). The dark theme gives it the dark panel background, so
	 * that colour is made readable here. Its links keep the hyperlink colours.
	 */
	void fixFormText(Control c) {
		if (!text || !isFormText(c.getClass())) {
			return;
		}
		RGB fixed = fixFor(c.getForeground().getRGB(), c.getBackground().getRGB());
		if (fixed != null) {
			c.setForeground(color(c.getDisplay(), fixed));
		}
	}

	private static boolean isFormText(Class k) {
		for (; k != null; k = k.getSuperclass()) {
			if (FORM_TEXT.equals(k.getName())) {
				return true;
			}
		}
		return false;
	}

	/* ------------------------------------------------------------------ consoles */

	/** Adjusts the colours a console computed for one line, just before it is drawn. */
	private final LineStyleListener consoleStyles = new LineStyleListener() {
		public void lineGetStyle(LineStyleEvent e) {
			try {
				if (e.styles == null || e.styles.length == 0 || !(e.widget instanceof StyledText)) {
					return;
				}
				StyledText console = (StyledText) e.widget;
				StyleRange[] changed = fixRanges(e.styles, console.getBackground().getRGB(),
						console.getForeground().getRGB(), console.getDisplay());
				if (changed != null) {
					e.styles = changed;
				}
			} catch (Throwable t) {
				// a colour problem must never break painting
			}
		}
	};

	/**
	 * Starts adjusting a console's output colours (once). Only for text areas that
	 * already colour their lines with a LineStyleListener, inside a page-book view:
	 * adding the first LineStyleListener to any other text area would switch off its
	 * own colours (StyledText then ignores setStyleRanges).
	 */
	void installConsole(StyledText console) {
		if (!text || console.getData(MARK) != null || !console.isListening(LINE_GET_STYLE) || !inPageBook(console)) {
			return;
		}
		console.setData(MARK, Boolean.TRUE);
		console.addLineStyleListener(consoleStyles); // runs after the console's own listener
		console.redraw();
	}

	/**
	 * True when the text area is a console (its line colours are this class's, and stay as they
	 * are when the console fixes are switched off).
	 */
	static boolean isConsole(StyledText t) {
		return inPageBook(t);
	}

	private static boolean inPageBook(Control c) {
		for (Composite p = c.getParent(); p != null; p = p.getParent()) {
			if (p instanceof PageBook) {
				return true;
			}
		}
		return false;
	}

	/* ------------------------------------------------------------------ shared */

	/**
	 * Copies of the ranges with unreadable text colours (and light backgrounds on a dark
	 * widget) replaced, or null when there is nothing to change. A range without a text
	 * colour uses {@code defaultFg} (the widget's text colour) when given, and keeps its
	 * text colour otherwise.
	 */
	private StyleRange[] fixRanges(StyleRange[] ranges, RGB bg, RGB defaultFg, Display display) {
		StyleRange[] changed = null;
		for (int i = 0; i < ranges.length; i++) {
			StyleRange r = ranges[i];
			if (r == null) {
				continue;
			}
			RGB rangeBg = bg;
			Color newBg = null;
			if (r.background != null && !r.background.isDisposed()) {
				rangeBg = r.background.getRGB();
				RGB dark = backgrounds == null ? null : backgrounds.dark(rangeBg, bg);
				if (dark != null) {
					newBg = color(display, dark);
					rangeBg = dark;
				}
			}
			RGB rf = null;
			if (r.foreground != null && !r.foreground.isDisposed()) {
				rf = r.foreground.getRGB();
			} else if (r.foreground == null && defaultFg != null) {
				rf = defaultFg;
			}
			// (on a background darkened here the text is made readable in any case)
			RGB fixed = (text || newBg != null) && rf != null ? fixFor(rf, rangeBg) : null;
			if (fixed != null || newBg != null) {
				if (changed == null) {
					changed = (StyleRange[]) ranges.clone();
				}
				StyleRange copy = (StyleRange) r.clone();
				if (fixed != null) {
					copy.foreground = color(display, fixed);
				}
				if (newBg != null) {
					copy.background = newBg;
				}
				changed[i] = copy;
			}
		}
		return changed;
	}

	private static String styleKey(int index) {
		if (index < 0 || index >= STYLE_KEYS.length) {
			return STYLE_KEY + index;
		}
		String k = STYLE_KEYS[index];
		if (k == null) {
			k = STYLE_KEY + index;
			STYLE_KEYS[index] = k;
		}
		return k;
	}

	private RGB fixFor(RGB fg, RGB bg) {
		Long key = new Long(((long) pack(fg) << 24) | pack(bg));
		Object cached = fixes.get(key);
		if (cached == null) {
			RGB computed = readable(fg, bg, normal);
			cached = computed == null ? NO_CHANGE : (Object) computed;
			if (fixes.size() >= MAX_CACHE) {
				fixes.clear();
			}
			fixes.put(key, cached);
		}
		return cached == NO_CHANGE ? null : (RGB) cached;
	}

	private Color color(Display display, RGB rgb) {
		Color c = (Color) colors.get(rgb);
		if (c == null) {
			c = new Color(display, rgb);
			colors.put(rgb, c);
		}
		return c;
	}

	/** Replacement colour for fg on bg, or null when fg is readable already. */
	static RGB readable(RGB fg, RGB bg, RGB normal) {
		return readable(fg, bg, normal, MIN_CONTRAST);
	}

	/**
	 * Replacement colour for fg on bg when its contrast is below {@code trigger}, or null.
	 * A replacement always reaches 4.5:1, whatever the trigger.
	 */
	static RGB readable(RGB fg, RGB bg, RGB normal, double trigger) {
		double lb = luminance(bg);
		if (lb > DARK_BACKGROUND) {
			return null; // light background: the colour was made for it
		}
		if (contrast(luminance(fg), lb) >= trigger) {
			return null;
		}
		float[] hsl = toHsl(fg);
		if (hsl[1] < 0.1f && Math.max(fg.red, Math.max(fg.green, fg.blue)) < 64
				&& contrast(luminance(normal), lb) >= MIN_CONTRAST) {
			return normal; // black / near-black means "normal text" on a white theme
		}
		for (float l = hsl[2]; l <= 1.0f; l += 0.01f) {
			RGB c = fromHsl(hsl[0], hsl[1], l);
			if (contrast(luminance(c), lb) >= MIN_CONTRAST) {
				return c;
			}
		}
		return new RGB(255, 255, 255);
	}

	private static int pack(RGB c) {
		return (c.red << 16) | (c.green << 8) | c.blue;
	}

	static double luminance(RGB c) {
		return 0.2126 * linear(c.red) + 0.7152 * linear(c.green) + 0.0722 * linear(c.blue);
	}

	private static double linear(int v) {
		double s = v / 255.0;
		return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
	}

	static double contrast(double l1, double l2) {
		return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
	}

	private static float[] toHsl(RGB c) {
		float r = c.red / 255f, g = c.green / 255f, b = c.blue / 255f;
		float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
		float l = (max + min) / 2f, h = 0f, s = 0f;
		float d = max - min;
		if (d > 0f) {
			s = l > 0.5f ? d / (2f - max - min) : d / (max + min);
			if (max == r) {
				h = (g - b) / d + (g < b ? 6f : 0f);
			} else if (max == g) {
				h = (b - r) / d + 2f;
			} else {
				h = (r - g) / d + 4f;
			}
			h /= 6f;
		}
		return new float[] { h, s, l };
	}

	private static RGB fromHsl(float h, float s, float l) {
		if (l > 1f) {
			l = 1f;
		}
		if (s == 0f) {
			int v = Math.round(l * 255f);
			return new RGB(v, v, v);
		}
		float q = l < 0.5f ? l * (1f + s) : l + s - l * s;
		float p = 2f * l - q;
		return new RGB(channel(p, q, h + 1f / 3f), channel(p, q, h), channel(p, q, h - 1f / 3f));
	}

	private static int channel(float p, float q, float t) {
		if (t < 0f) {
			t += 1f;
		}
		if (t > 1f) {
			t -= 1f;
		}
		float v;
		if (t < 1f / 6f) {
			v = p + (q - p) * 6f * t;
		} else if (t < 0.5f) {
			v = q;
		} else if (t < 2f / 3f) {
			v = p + (q - p) * (2f / 3f - t) * 6f;
		} else {
			v = p;
		}
		return Math.max(0, Math.min(255, Math.round(v * 255f)));
	}
}
