package eclip.darktheme;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import org.eclipse.jface.text.ITextPresentationListener;
import org.eclipse.jface.text.ITextViewerExtension4;
import org.eclipse.jface.text.TextPresentation;
import org.eclipse.jface.text.TextViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.LineBackgroundEvent;
import org.eclipse.swt.custom.LineBackgroundListener;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;

/**
 * Two-way Text Compare in GitHub style: the changes of the left side (the newer file in
 * Compare With &gt; Local History / HEAD, the first selected file in Compare With &gt; Each
 * Other) are green, the changes of the right side (the older file) are red. A block that is
 * only on the left is an addition, only on the right a deletion, on both sides a change
 * (old text red on the right, new text green on the left).
 *
 * <p>Eclipse 3.6 (org.eclipse.compare 3.5.101 TextMergeViewer) paints every change of a
 * two-way compare in the single "outgoing" colour, for both sides. Nothing there can tell an
 * addition from a deletion, so this class recolours per side, after the viewer:</p>
 * <ul>
 * <li>Changed words: TextMergeViewer's ChangeHighlighter merges style ranges with the
 * background OUTGOING_TEXT_FILL into each text presentation. One more presentation listener,
 * added after it (TextViewer calls them in order), gives those ranges the side's colour.</li>
 * <li>Changed lines: TextMergeViewer's LineBackgroundListener fills the lines of each change
 * (except the caret line, which the current line painter draws). One more listener, after it,
 * fills the same lines (also those of the selected change) in the side's colour.</li>
 * </ul>
 * <p>The lines above and below each change, the centre connectors, side bars and overview bar
 * keep the theme's outgoing colour. Three-way compares (incoming / outgoing / conflict) are
 * left alone. Everything is read by reflection; on any problem the viewer keeps Eclipse's
 * colours. Turn off with {@code -Declip.compareaddremove=off}; with
 * {@code -Declip.compare.leftisold=true} the left side is red and the right side green.</p>
 */
final class CompareColors {

	private static final String TEXT_MERGE_VIEWER = "org.eclipse.compare.contentmergeviewer.TextMergeViewer"; //$NON-NLS-1$
	/** INavigatable.NAVIGATOR_PROPERTY: TextMergeViewer puts its navigator on its composite. */
	private static final String NAVIGATOR = "org.eclipse.compare.internal.Navigator"; //$NON-NLS-1$
	private static final String MARK = "eclip.comparecolors"; //$NON-NLS-1$

	/** GitHub's diff colours, mixed into the text area background. */
	private static final RGB GREEN = new RGB(46, 160, 67);
	private static final RGB RED = new RGB(248, 81, 73);
	/** Share of the diff colour in a changed line / a changed word. */
	private static final double LINE_SHARE = 0.16;
	private static final double WORD_SHARE = 0.42;

	private final Display display;
	private final boolean leftIsOld;
	private final Map colors = new HashMap();

	CompareColors(Display display) {
		this.display = display;
		this.leftIsOld = "true".equalsIgnoreCase(System.getProperty("eclip.compare.leftisold")); //$NON-NLS-1$ //$NON-NLS-2$
		display.addListener(SWT.Dispose, new Listener() {
			public void handleEvent(Event event) {
				for (Iterator it = colors.values().iterator(); it.hasNext();) {
					((Color) it.next()).dispose();
				}
				colors.clear();
			}
		});
	}

	/** A new text area: once the compare viewer around it is built, recolour it if it is one side of a Text Compare. */
	void watch(final StyledText t) {
		if (t.getData(MARK) != null) {
			return;
		}
		display.asyncExec(new Runnable() {
			public void run() {
				try {
					if (!t.isDisposed() && t.getData(MARK) == null) {
						attach(t);
					}
				} catch (Throwable x) {
					// not a compare side, or the compare plugin changed: Eclipse's colours stay
				}
			}
		});
	}

	private void attach(StyledText t) throws Exception {
		Object viewer = textMergeViewer(t);
		if (viewer == null) {
			return;
		}
		Object left = field(viewer, "fLeft"); //$NON-NLS-1$
		Object right = field(viewer, "fRight"); //$NON-NLS-1$
		Object side;
		boolean isLeft;
		if (left != null && sourceViewer(left).getTextWidget() == t) {
			side = left;
			isLeft = true;
		} else if (right != null && sourceViewer(right).getTextWidget() == t) {
			side = right;
			isLeft = false;
		} else {
			return; // the ancestor pane of a three-way compare
		}
		t.setData(MARK, Boolean.TRUE);
		boolean green = isLeft != leftIsOld;
		new Side(viewer, side, sourceViewer(side), t, green ? GREEN : RED).install();
	}

	/** One side of a two-way compare. */
	private final class Side implements ITextPresentationListener, LineBackgroundListener {

		private final Object viewer;
		private final Object mergeSourceViewer;
		private final TextViewer textViewer;
		private final StyledText text;
		private final RGB base;
		private final Method findDiff;
		private final Method updateDiffBackground;
		private final Method isThreeWay;
		private final Method isIgnoreAncestor;
		private final Field textFill;
		private boolean broken;

		Side(Object viewer, Object mergeSourceViewer, TextViewer textViewer, StyledText text, RGB base) throws Exception {
			this.viewer = viewer;
			this.mergeSourceViewer = mergeSourceViewer;
			this.textViewer = textViewer;
			this.text = text;
			this.base = base;
			Class c = viewer.getClass();
			findDiff = findDiff3(c); // findDiff(MergeSourceViewer, int, int)
			Class diff = findDiff.getReturnType();
			updateDiffBackground = method(c, "updateDiffBackground", new Class[] { diff }); //$NON-NLS-1$
			isThreeWay = method(c, "isThreeWay", new Class[0]); //$NON-NLS-1$
			isIgnoreAncestor = method(c, "isIgnoreAncestor", new Class[0]); //$NON-NLS-1$
			textFill = fieldOf(c, "OUTGOING_TEXT_FILL"); //$NON-NLS-1$
		}

		void install() {
			// after TextMergeViewer's own listeners, so these run last
			((ITextViewerExtension4) textViewer).addTextPresentationListener(this);
			text.addLineBackgroundListener(this);
			textViewer.invalidateTextPresentation();
			text.redraw();
		}

		/** True while the viewer shows a plain two-way compare (the only case recoloured). */
		private boolean twoWay() throws Exception {
			return !((Boolean) isThreeWay.invoke(viewer, new Object[0])).booleanValue()
					|| ((Boolean) isIgnoreAncestor.invoke(viewer, new Object[0])).booleanValue();
		}

		/** Changed words: the ranges TextMergeViewer filled with OUTGOING_TEXT_FILL. */
		public void applyTextPresentation(TextPresentation presentation) {
			if (broken) {
				return;
			}
			try {
				if (!twoWay()) {
					return;
				}
				RGB fill = (RGB) textFill.get(viewer);
				if (fill == null) {
					return;
				}
				Color word = null;
				for (Iterator it = presentation.getAllStyleRangeIterator(); it.hasNext();) {
					StyleRange r = (StyleRange) it.next();
					if (r.background != null && !r.background.isDisposed() && fill.equals(r.background.getRGB())) {
						if (word == null) {
							word = color(mix(base, background(), WORD_SHARE));
						}
						r.background = word;
					}
				}
			} catch (Throwable x) {
				broken = true;
			}
		}

		/** Changed lines (also of the selected change; the caret line is the current line painter's). */
		public void lineGetBackground(LineBackgroundEvent event) {
			if (broken) {
				return;
			}
			try {
				int length = event.lineText.length();
				int caret = text.getCaretOffset();
				if (event.lineOffset <= caret && caret <= event.lineOffset + length) {
					return;
				}
				if (!twoWay()) {
					return;
				}
				// the same lookup as TextMergeViewer's own listener (widget line offsets)
				int start = event.lineOffset;
				Object diff = findDiff.invoke(viewer, new Object[] { mergeSourceViewer,
						new Integer(start), new Integer(start + length) });
				if (diff != null && ((Boolean) updateDiffBackground.invoke(viewer, new Object[] { diff })).booleanValue()) {
					event.lineBackground = color(mix(base, background(), LINE_SHARE));
				}
			} catch (Throwable x) {
				broken = true;
			}
		}

		private RGB background() {
			return text.getBackground().getRGB();
		}
	}

	/* ------------------------------------------------------------ helpers */

	/** The TextMergeViewer whose composite contains t, or null. */
	private static Object textMergeViewer(StyledText t) throws Exception {
		for (Composite c = t.getParent(); c != null; c = c.getParent()) {
			Object nav = c.getData(NAVIGATOR);
			if (nav == null) {
				continue;
			}
			// the navigator is an anonymous class inside TextMergeViewer: its outer instance
			Field[] fields = nav.getClass().getDeclaredFields();
			for (int i = 0; i < fields.length; i++) {
				if (isA(fields[i].getType(), TEXT_MERGE_VIEWER)) {
					fields[i].setAccessible(true);
					return fields[i].get(nav);
				}
			}
			return null;
		}
		return null;
	}

	private static boolean isA(Class c, String name) {
		for (; c != null; c = c.getSuperclass()) {
			if (name.equals(c.getName())) {
				return true;
			}
		}
		return false;
	}

	private static TextViewer sourceViewer(Object mergeSourceViewer) throws Exception {
		Method m = mergeSourceViewer.getClass().getMethod("getSourceViewer", new Class[0]); //$NON-NLS-1$
		return (TextViewer) m.invoke(mergeSourceViewer, new Object[0]);
	}

	private static Object field(Object o, String name) throws Exception {
		return fieldOf(o.getClass(), name).get(o);
	}

	private static Field fieldOf(Class c, String name) throws NoSuchFieldException {
		for (Class k = c; k != null; k = k.getSuperclass()) {
			try {
				Field f = k.getDeclaredField(name);
				f.setAccessible(true);
				return f;
			} catch (NoSuchFieldException e) {
				// try the superclass
			}
		}
		throw new NoSuchFieldException(name);
	}

	/** TextMergeViewer.findDiff(MergeSourceViewer, int, int): the only findDiff with three parameters. */
	private static Method findDiff3(Class c) throws NoSuchMethodException {
		for (Class k = c; k != null; k = k.getSuperclass()) {
			Method[] ms = k.getDeclaredMethods();
			for (int i = 0; i < ms.length; i++) {
				Class[] p = ms[i].getParameterTypes();
				if ("findDiff".equals(ms[i].getName()) && p.length == 3 && p[1] == int.class && p[2] == int.class) { //$NON-NLS-1$
					ms[i].setAccessible(true);
					return ms[i];
				}
			}
		}
		throw new NoSuchMethodException("findDiff"); //$NON-NLS-1$
	}

	private static Method method(Class c, String name, Class[] types) throws NoSuchMethodException {
		for (Class k = c; k != null; k = k.getSuperclass()) {
			try {
				Method m = k.getDeclaredMethod(name, types);
				m.setAccessible(true);
				return m;
			} catch (NoSuchMethodException e) {
				// try the superclass
			}
		}
		throw new NoSuchMethodException(name);
	}

	/** share of c, the rest bg. */
	static RGB mix(RGB c, RGB bg, double share) {
		return new RGB((int) Math.round(c.red * share + bg.red * (1 - share)),
				(int) Math.round(c.green * share + bg.green * (1 - share)),
				(int) Math.round(c.blue * share + bg.blue * (1 - share)));
	}

	private Color color(RGB rgb) {
		Color c = (Color) colors.get(rgb);
		if (c == null) {
			c = new Color(display, rgb);
			colors.put(rgb, c);
		}
		return c;
	}
}
