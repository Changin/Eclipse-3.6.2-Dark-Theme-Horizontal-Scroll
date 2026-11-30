package eclip.indentguides;

import org.eclipse.swt.SWT;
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
 */
final class IndentGuides implements Listener {

	/** How far up and down an empty line looks for its neighbours. */
	private static final int SEARCH = 200;

	private final StyledText text;
	private final Color color;

	IndentGuides(StyledText text, Color color) {
		this.text = text;
		this.color = color;
		text.addListener(SWT.Paint, this);
		text.redraw();
	}

	public void handleEvent(Event e) {
		try {
			paint(e.gc, e.y, e.height);
		} catch (Throwable t) {
			// no guides in this paint
		}
	}

	private void paint(GC gc, int y, int height) {
		int lineCount = text.getLineCount();
		if (lineCount == 0) {
			return;
		}
		int tab = text.getTabs() > 0 ? text.getTabs() : 4;
		gc.setFont(text.getFont());
		int cw = gc.getAdvanceWidth(' ');
		int lineHeight = text.getLineHeight();
		int x0 = text.getLeftMargin() - text.getHorizontalPixel();
		int first = text.getLineIndex(y);
		int last = text.getLineIndex(y + height);
		gc.setForeground(color);
		gc.setLineWidth(1);
		for (int line = first; line <= last && line < lineCount; line++) {
			int indent = indent(line, tab);
			if (indent < 0) {
				indent = blankIndent(line, tab, lineCount);
			}
			if (indent <= 0) {
				continue;
			}
			int top = text.getLinePixel(line);
			for (int col = 0; col < indent; col += tab) {
				int x = x0 + col * cw;
				if (x >= text.getLeftMargin()) {
					gc.drawLine(x, top, x, top + lineHeight - 1);
				}
			}
		}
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
