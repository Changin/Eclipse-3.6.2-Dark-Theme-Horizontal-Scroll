package eclip.indentguides;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CaretEvent;
import org.eclipse.swt.custom.CaretListener;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;

/**
 * Paints one thin vertical line per indent level into the leading whitespace of each line
 * of a text area (after the text area painted itself, so the lines sit on top of the
 * current-line band but never on text).
 *
 * <p>An indent level is the editor's tab width in columns (tabs count to the next tab stop).
 * An empty line takes the smaller indentation of the nearest non-empty lines above and below,
 * so the guides of a block run through its empty lines.</p>
 *
 * <p>The guide of the block that holds the caret is drawn in a brighter colour, as in
 * IntelliJ: the innermost guide of the caret line, over all the lines around it that are
 * indented deeper than that guide. On a line that opens a block (the next non-empty line,
 * after a lone "{", is indented deeper) it is the guide of that new block.</p>
 */
final class IndentGuides implements Listener, CaretListener {

	/** How far up and down an empty line looks for its neighbours. */
	private static final int SEARCH = 200;
	/** How far up and down the caret's block is followed. */
	private static final int BLOCK_SEARCH = 5000;

	private final StyledText text;
	/** Guide and caret-block guide colours for a dark and for a light editor background. */
	private final Color dark;
	private final Color darkActive;
	private final Color light;
	private final Color lightActive;

	/** The caret's block: guide column and first/last line, or column -1 for none. */
	private int activeCol = -1;
	private int activeFirst;
	private int activeLast;

	/**
	 * The colours are chosen on every paint from the editor's background at that time: a theme
	 * may set the background after the editor opened.
	 */
	IndentGuides(StyledText text, Color dark, Color darkActive, Color light, Color lightActive) {
		this.text = text;
		this.dark = dark;
		this.darkActive = darkActive;
		this.light = light;
		this.lightActive = lightActive;
		text.addListener(SWT.Paint, this);
		text.addListener(SWT.Modify, this);
		text.addCaretListener(this);
		updateActive();
		text.redraw();
	}

	public void handleEvent(Event e) {
		try {
			if (e.type == SWT.Modify) {
				// the caret moves after the text changed: update once both are done
				text.getDisplay().asyncExec(new Runnable() {
					public void run() {
						if (!text.isDisposed()) {
							updateActive();
						}
					}
				});
				return;
			}
			paint(e.gc, e.y, e.height);
		} catch (Throwable t) {
			// no guides in this paint
		}
	}

	public void caretMoved(CaretEvent e) {
		try {
			updateActive();
		} catch (Throwable t) {
			// the highlight stays where it was
		}
	}

	/** Finds the caret's block and repaints the guides when it changed. */
	private void updateActive() {
		int lineCount = text.getLineCount();
		int tab = tab();
		int col = -1;
		int first = 0;
		int last = 0;
		int caretLine = text.getLineAtOffset(text.getCaretOffset());
		int anchor = caretLine;
		int body = lineIndent(caretLine, tab, lineCount);
		int next = nextNonBlank(caretLine + 1, lineCount);
		if (next >= 0 && "{".equals(text.getLine(next).trim())) { //$NON-NLS-1$
			next = nextNonBlank(next + 1, lineCount);
		}
		if (next >= 0 && indent(caretLine, tab) >= 0) {
			int deeper = indent(next, tab);
			if (deeper > body) {
				body = deeper;
				anchor = next;
			}
		}
		if (body > 0) {
			col = (body - 1) / tab * tab;
			first = anchor;
			while (first > 0 && anchor - first < BLOCK_SEARCH && lineIndent(first - 1, tab, lineCount) > col) {
				first--;
			}
			last = anchor;
			while (last + 1 < lineCount && last - anchor < BLOCK_SEARCH && lineIndent(last + 1, tab, lineCount) > col) {
				last++;
			}
		}
		if (col == activeCol && (col < 0 || first == activeFirst && last == activeLast)) {
			return;
		}
		int oldCol = activeCol;
		int oldFirst = activeFirst;
		int oldLast = activeLast;
		activeCol = col;
		activeFirst = first;
		activeLast = last;
		redrawLines(oldCol, oldFirst, oldLast);
		redrawLines(col, first, last);
	}

	private void redrawLines(int col, int first, int last) {
		if (col < 0) {
			return;
		}
		int top = Math.max(text.getLinePixel(first), 0);
		int bottom = Math.min(text.getLinePixel(last) + text.getLineHeight(), text.getClientArea().height);
		if (bottom > top) {
			text.redraw(0, top, text.getClientArea().width, bottom - top, false);
		}
	}

	private void paint(GC gc, int y, int height) {
		int lineCount = text.getLineCount();
		if (lineCount == 0) {
			return;
		}
		int tab = tab();
		gc.setFont(text.getFont());
		int cw = gc.getAdvanceWidth(' ');
		int lineHeight = text.getLineHeight();
		int x0 = text.getLeftMargin() - text.getHorizontalPixel();
		int first = text.getLineIndex(y);
		int last = text.getLineIndex(y + height);
		boolean darkEditor = lightness(text.getBackground().getRGB()) < 0.5f;
		Color color = darkEditor ? dark : light;
		Color active = darkEditor ? darkActive : lightActive;
		gc.setLineWidth(1);
		for (int line = first; line <= last && line < lineCount; line++) {
			int indent = lineIndent(line, tab, lineCount);
			if (indent <= 0) {
				continue;
			}
			boolean inBlock = activeCol >= 0 && line >= activeFirst && line <= activeLast;
			int top = text.getLinePixel(line);
			for (int col = 0; col < indent; col += tab) {
				int x = x0 + col * cw;
				if (x >= text.getLeftMargin()) {
					gc.setForeground(inBlock && col == activeCol ? active : color);
					gc.drawLine(x, top, x, top + lineHeight - 1);
				}
			}
		}
	}

	private static float lightness(org.eclipse.swt.graphics.RGB c) {
		int max = Math.max(c.red, Math.max(c.green, c.blue));
		int min = Math.min(c.red, Math.min(c.green, c.blue));
		return (max + min) / 510f;
	}

	private int tab() {
		return text.getTabs() > 0 ? text.getTabs() : 4;
	}

	/** The indentation the guides of a line follow: its own, or for an empty line its neighbours'. */
	private int lineIndent(int line, int tab, int lineCount) {
		int indent = indent(line, tab);
		return indent >= 0 ? indent : blankIndent(line, tab, lineCount);
	}

	private int nextNonBlank(int from, int lineCount) {
		for (int i = from; i < lineCount && i < from + SEARCH; i++) {
			if (text.getLine(i).trim().length() > 0) {
				return i;
			}
		}
		return -1;
	}

	/** Columns of leading whitespace, or -1 for a line that is empty or only whitespace. */
	private int indent(int line, int tab) {
		String s = text.getLine(line);
		int col = 0;
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (c == ' ') {
				col++;
			} else if (c == '\t') {
				col += tab - col % tab;
			} else {
				return col;
			}
		}
		return -1;
	}

	private int blankIndent(int line, int tab, int lineCount) {
		int above = -1;
		for (int i = line - 1; i >= 0 && i >= line - SEARCH; i--) {
			above = indent(i, tab);
			if (above >= 0) {
				break;
			}
		}
		int below = -1;
		for (int i = line + 1; i < lineCount && i <= line + SEARCH; i++) {
			below = indent(i, tab);
			if (below >= 0) {
				break;
			}
		}
		if (above < 0 || below < 0) {
			return 0;
		}
		return Math.min(above, below);
	}
}
