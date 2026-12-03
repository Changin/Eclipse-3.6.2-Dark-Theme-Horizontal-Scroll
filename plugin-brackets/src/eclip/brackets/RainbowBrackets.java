package eclip.brackets;

import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.DocumentEvent;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentListener;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.ITextInputListener;
import org.eclipse.jface.text.ITextPresentationListener;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.ITextViewerExtension4;
import org.eclipse.jface.text.ITextViewerExtension5;
import org.eclipse.jface.text.TextPresentation;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.events.DisposeEvent;
import org.eclipse.swt.events.DisposeListener;
import org.eclipse.swt.graphics.Color;

/**
 * Colours the brackets ( ) [ ] { } of one editor by nesting depth.
 *
 * <p>The colours go into the editor's own text presentation (as its syntax colours do), so
 * nothing is painted over the text. Brackets inside comments, strings and character
 * literals do not count. When an edit changes the nesting of the text after it, the
 * brackets further down whose colour changes are recoloured directly in the text widget.</p>
 */
final class RainbowBrackets implements ITextPresentationListener, ITextInputListener, IDocumentListener {

	private final ITextViewer viewer;
	/** Colours by depth for a dark and for a light editor background. */
	private final Color[] dark;
	private final Color[] light;
	private IDocument document;

	/** Bracket offsets in the document and their depth (0 = outermost), valid unless dirty. */
	private int[] offsets = new int[256];
	private int[] depths = new int[256];
	private int count;
	private boolean dirty = true;
	/** The pending edit may change the depth of brackets after it. */
	private boolean nestingChanges;
	private int applies;

	/**
	 * The colours are chosen each time from the editor's background at that time: a theme may
	 * set the background after the editor opened.
	 */
	RainbowBrackets(ITextViewer viewer, Color[] dark, Color[] light) {
		this.viewer = viewer;
		this.dark = dark;
		this.light = light;
		((ITextViewerExtension4) viewer).addTextPresentationListener(this);
		viewer.addTextInputListener(this);
		setDocument(viewer.getDocument());
		final StyledText text = viewer.getTextWidget();
		text.addDisposeListener(new DisposeListener() {
			public void widgetDisposed(DisposeEvent e) {
				setDocument(null);
			}
		});
		viewer.invalidateTextPresentation(); // colour what the editor shows already
	}

	private void setDocument(IDocument d) {
		if (document != null) {
			document.removeDocumentListener(this);
		}
		document = d;
		dirty = true;
		if (document != null) {
			document.addDocumentListener(this);
		}
	}

	/* ---------------------------------------------------------------- presentation */

	public void applyTextPresentation(TextPresentation presentation) {
		try {
			if (document == null) {
				return;
			}
			update();
			Color[] colors = colors();
			IRegion extent = presentation.getExtent();
			int start = extent.getOffset();
			int end = start + extent.getLength();
			int merged = 0;
			for (int i = firstAtOrAfter(start); i < count && offsets[i] < end; i++) {
				presentation.mergeStyleRange(new StyleRange(offsets[i], 1, colors[depths[i] % colors.length], null));
				merged++;
			}
			if (applies++ < 3) {
				BracketsStartup.debug("presentation " + start + "+" + extent.getLength() + " brackets " + count + " merged " + merged, null); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
			}
		} catch (Throwable t) {
			BracketsStartup.debug("apply", t); // the brackets keep the editor's colour
		}
	}

	/* ---------------------------------------------------------------- document */

	public void documentAboutToBeChanged(DocumentEvent e) {
		dirty = true;
		try {
			nestingChanges = affectsNesting(e.getText())
					|| affectsNesting(e.getDocument().get(e.getOffset(), e.getLength()));
		} catch (BadLocationException x) {
			nestingChanges = true;
		}
	}

	public void documentChanged(final DocumentEvent e) {
		dirty = true;
		if (!nestingChanges) {
			return;
		}
		final StyledText text = viewer.getTextWidget();
		if (text == null || text.isDisposed()) {
			return;
		}
		final int from = e.getOffset();
		// after the editor has repaired the changed lines
		text.getDisplay().asyncExec(new Runnable() {
			public void run() {
				recolourFrom(from);
			}
		});
	}

	public void inputDocumentAboutToBeChanged(IDocument oldInput, IDocument newInput) {
		setDocument(null);
	}

	public void inputDocumentChanged(IDocument oldInput, IDocument newInput) {
		setDocument(newInput);
	}

	/** Brackets after the given offset whose depth changed get their new colour in the widget. */
	private void recolourFrom(int from) {
		try {
			StyledText text = viewer.getTextWidget();
			if (document == null || text == null || text.isDisposed()) {
				return;
			}
			update();
			Color[] colors = colors();
			int chars = text.getCharCount();
			for (int i = firstAtOrAfter(from); i < count; i++) {
				int w = offsets[i];
				if (viewer instanceof ITextViewerExtension5) {
					w = ((ITextViewerExtension5) viewer).modelOffset2WidgetOffset(w);
				}
				if (w < 0 || w >= chars) {
					continue; // folded away
				}
				Color want = colors[depths[i] % colors.length];
				StyleRange r = text.getStyleRangeAtOffset(w);
				if (r != null && want.equals(r.foreground)) {
					continue;
				}
				StyleRange s = r != null ? (StyleRange) r.clone() : new StyleRange();
				s.start = w;
				s.length = 1;
				s.foreground = want;
				text.setStyleRange(s);
			}
		} catch (Throwable t) {
			// the next repair of those lines colours them
		}
	}

	private Color[] colors() {
		StyledText text = viewer.getTextWidget();
		if (text == null || text.isDisposed()) {
			return dark;
		}
		org.eclipse.swt.graphics.RGB c = text.getBackground().getRGB();
		int max = Math.max(c.red, Math.max(c.green, c.blue));
		int min = Math.min(c.red, Math.min(c.green, c.blue));
		return (max + min) / 510f < 0.5f ? dark : light;
	}

	/* ---------------------------------------------------------------- scanning */

	private static boolean affectsNesting(String s) {
		if (s == null) {
			return false;
		}
		for (int i = 0; i < s.length(); i++) {
			switch (s.charAt(i)) {
			case '(': case ')': case '[': case ']': case '{': case '}':
			case '/': case '*': case '"': case '\'': case '\n': case '\r': case '\\':
				return true;
			default:
			}
		}
		return false;
	}

	/** Finds every bracket outside comments, strings and character literals (C, C++, Java). */
	private void update() {
		if (!dirty || document == null) {
			return;
		}
		String s = document.get();
		int n = s.length();
		count = 0;
		int depth = 0;
		int i = 0;
		while (i < n) {
			char c = s.charAt(i);
			char next = i + 1 < n ? s.charAt(i + 1) : 0;
			if (c == '/' && next == '/') {
				i = s.indexOf('\n', i);
				if (i < 0) {
					break;
				}
			} else if (c == '/' && next == '*') {
				int e = s.indexOf("*/", i + 2); //$NON-NLS-1$
				if (e < 0) {
					break;
				}
				i = e + 2;
				continue;
			} else if (c == '"' || c == '\'') {
				i = skipLiteral(s, i, c);
				continue;
			} else if (c == '(' || c == '[' || c == '{') {
				add(i, depth);
				depth++;
			} else if (c == ')' || c == ']' || c == '}') {
				depth = depth > 0 ? depth - 1 : 0;
				add(i, depth);
			}
			i++;
		}
		dirty = false;
	}

	/** The offset after a string or character literal starting at i (it ends at its line end at the latest). */
	private static int skipLiteral(String s, int i, char quote) {
		int n = s.length();
		for (int j = i + 1; j < n; j++) {
			char c = s.charAt(j);
			if (c == '\\') {
				j++;
			} else if (c == quote || c == '\n') {
				return j + 1;
			}
		}
		return n;
	}

	private void add(int offset, int depth) {
		if (count == offsets.length) {
			int[] o = new int[count * 2];
			int[] d = new int[count * 2];
			System.arraycopy(offsets, 0, o, 0, count);
			System.arraycopy(depths, 0, d, 0, count);
			offsets = o;
			depths = d;
		}
		offsets[count] = offset;
		depths[count] = depth;
		count++;
	}

	private int firstAtOrAfter(int offset) {
		int lo = 0;
		int hi = count;
		while (lo < hi) {
			int mid = (lo + hi) >>> 1;
			if (offsets[mid] < offset) {
				lo = mid + 1;
			} else {
				hi = mid;
			}
		}
		return lo;
	}
}
