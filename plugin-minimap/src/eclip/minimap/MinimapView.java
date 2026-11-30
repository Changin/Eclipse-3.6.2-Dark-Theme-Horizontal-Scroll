package eclip.minimap;

import org.eclipse.jface.text.ITextOperationTarget;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.ScrollBar;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.swt.widgets.Control;
import org.eclipse.ui.part.MultiPageEditorPart;
import org.eclipse.ui.part.ViewPart;
import org.eclipse.ui.texteditor.ITextEditor;

/**
 * Minimap: the whole file of the active text editor scaled down, each line {@value #LINE}
 * pixels high and each character one pixel wide, in the editor's own syntax colours. The part
 * of the file the editor shows is a light band; clicking or dragging scrolls the editor there.
 * A file taller than the view scrolls along with the editor (as the minimap of VS Code).
 */
public class MinimapView extends ViewPart implements IPartListener2, Listener {

	/** Pixels per line in the map (one row of colour, one row of gap). */
	private static final int LINE = 2;
	/** Left margin of the map. */
	private static final int MARGIN = 4;
	/** How long the map waits for more editor changes before it repaints (ms). */
	private static final int DELAY = 120;

	private Canvas canvas;
	private StyledText text;
	private boolean repaintPending;
	private boolean dragging;
	/** First file line drawn at the top of the map in the last paint. */
	private int firstLine;

	public void createPartControl(Composite parent) {
		canvas = new Canvas(parent, SWT.DOUBLE_BUFFERED | SWT.NO_BACKGROUND);
		canvas.addListener(SWT.Paint, this);
		canvas.addListener(SWT.MouseDown, this);
		canvas.addListener(SWT.MouseMove, this);
		canvas.addListener(SWT.MouseUp, this);
		canvas.addListener(SWT.Resize, this);
		IWorkbenchPage page = getSite().getPage();
		page.addPartListener(this);
		follow(page.getActiveEditor());
	}

	public void setFocus() {
		canvas.setFocus();
	}

	public void dispose() {
		getSite().getPage().removePartListener(this);
		follow(null);
		super.dispose();
	}

	/* ---------------------------------------------------------------- following the editor */

	private void follow(IWorkbenchPart part) {
		StyledText next = textOf(part);
		if (next == text) {
			return;
		}
		if (text != null && !text.isDisposed()) {
			text.removeListener(SWT.Modify, this);
			text.removeListener(SWT.Paint, this);
			text.removeListener(SWT.Dispose, this);
			ScrollBar bar = text.getVerticalBar();
			if (bar != null) {
				bar.removeListener(SWT.Selection, this);
			}
		}
		text = next;
		if (text != null) {
			text.addListener(SWT.Modify, this);
			text.addListener(SWT.Paint, this);
			text.addListener(SWT.Dispose, this);
			ScrollBar bar = text.getVerticalBar();
			if (bar != null) {
				bar.addListener(SWT.Selection, this);
			}
		}
		if (canvas != null && !canvas.isDisposed()) {
			canvas.redraw();
		}
	}

	/**
	 * The text area of an editor: a text editor itself, or the text editor inside a multi-page
	 * editor (the XML editor of WTP for .xml / .xsql: its Source page), found through the
	 * editor's adapters or its selected page.
	 */
	private static StyledText textOf(IWorkbenchPart part) {
		if (part == null) {
			return null;
		}
		ITextEditor editor = null;
		if (part instanceof ITextEditor) {
			editor = (ITextEditor) part;
		} else {
			Object a = part.getAdapter(ITextEditor.class);
			if (a instanceof ITextEditor) {
				editor = (ITextEditor) a;
			} else if (part instanceof MultiPageEditorPart) {
				Object page = ((MultiPageEditorPart) part).getSelectedPage();
				if (page instanceof ITextEditor) {
					editor = (ITextEditor) page;
				}
			}
		}
		Object target = editor != null ? editor.getAdapter(ITextOperationTarget.class)
				: part.getAdapter(ITextOperationTarget.class);
		if (target instanceof ITextViewer) {
			StyledText t = ((ITextViewer) target).getTextWidget();
			return t != null && !t.isDisposed() ? t : null;
		}
		Object control = part.getAdapter(Control.class);
		if (control instanceof StyledText && !((StyledText) control).isDisposed()) {
			return (StyledText) control;
		}
		return null;
	}

	public void partActivated(IWorkbenchPartReference ref) {
		IWorkbenchPart part = ref.getPart(false);
		if (part instanceof IEditorPart) {
			follow(part);
		}
	}

	public void partBroughtToTop(IWorkbenchPartReference ref) {
		partActivated(ref);
	}

	public void partInputChanged(IWorkbenchPartReference ref) {
		partActivated(ref);
	}

	public void partClosed(IWorkbenchPartReference ref) {
		IWorkbenchPart part = ref.getPart(false);
		if (part instanceof IEditorPart && textOf(part) == text) {
			follow(getSite().getPage().getActiveEditor());
		}
	}

	public void partOpened(IWorkbenchPartReference ref) {
	}

	public void partDeactivated(IWorkbenchPartReference ref) {
	}

	public void partHidden(IWorkbenchPartReference ref) {
	}

	public void partVisible(IWorkbenchPartReference ref) {
	}

	/* ---------------------------------------------------------------- events */

	public void handleEvent(Event e) {
		try {
			if (e.widget == canvas) {
				switch (e.type) {
				case SWT.Paint:
					paint(e.gc);
					break;
				case SWT.MouseDown:
					if (e.button == 1) {
						dragging = true;
						scrollTo(e.y);
					}
					break;
				case SWT.MouseMove:
					if (dragging) {
						scrollTo(e.y);
					}
					break;
				case SWT.MouseUp:
					dragging = false;
					break;
				default:
					canvas.redraw();
				}
			} else if (e.type == SWT.Dispose) {
				follow(null);
			} else {
				repaintSoon(); // the editor changed: text, colours or scroll position
			}
		} catch (Throwable t) {
			// the map stays as it is
		}
	}

	private void repaintSoon() {
		if (repaintPending || canvas == null || canvas.isDisposed()) {
			return;
		}
		repaintPending = true;
		canvas.getDisplay().timerExec(DELAY, new Runnable() {
			public void run() {
				repaintPending = false;
				if (!canvas.isDisposed()) {
					canvas.redraw();
				}
			}
		});
	}

	/** Centres the editor on the line at map position y. */
	private void scrollTo(int y) {
		if (text == null || text.isDisposed()) {
			return;
		}
		int line = firstLine + y / LINE;
		int visible = Math.max(1, text.getClientArea().height / Math.max(1, text.getLineHeight()));
		int top = Math.max(0, Math.min(text.getLineCount() - 1, line - visible / 2));
		text.setTopIndex(top);
		canvas.redraw();
	}

	/* ---------------------------------------------------------------- painting */

	private void paint(GC gc) {
		Rectangle area = canvas.getClientArea();
		// a multi-page editor may have switched to another page (Design / Source) since
		IEditorPart active = getSite().getPage().getActiveEditor();
		if (active != null && (text == null || text.isDisposed() || !text.isVisible())) {
			StyledText now = textOf(active);
			if (now != text) {
				follow(active);
			}
		}
		if (text == null || text.isDisposed()) {
			gc.setBackground(canvas.getDisplay().getSystemColor(SWT.COLOR_WIDGET_BACKGROUND));
			gc.fillRectangle(area);
			return;
		}
		Color bg = text.getBackground();
		Color fg = text.getForeground();
		gc.setBackground(bg);
		gc.fillRectangle(area);

		int lineCount = text.getLineCount();
		int capacity = Math.max(1, area.height / LINE);
		int top = text.getTopIndex();
		int visible = Math.max(1, text.getClientArea().height / Math.max(1, text.getLineHeight()));
		if (lineCount <= capacity) {
			firstLine = 0;
		} else {
			double ratio = Math.min(1.0, top / (double) Math.max(1, lineCount - visible));
			firstLine = (int) Math.round(ratio * (lineCount - capacity));
		}

		// the band of the lines the editor shows
		int bandY = (top - firstLine) * LINE;
		int bandH = Math.max(LINE * 2, visible * LINE);
		boolean dark = lightness(bg) < 0.5f;
		gc.setBackground(canvas.getDisplay().getSystemColor(dark ? SWT.COLOR_WHITE : SWT.COLOR_BLACK));
		gc.setAlpha(dark ? 22 : 18);
		gc.fillRectangle(0, bandY, area.width, bandH);
		gc.setAlpha(255);

		int tab = text.getTabs() > 0 ? text.getTabs() : 4;
		int maxCols = Math.max(1, area.width - MARGIN);
		gc.setAlpha(200);
		for (int i = 0; i < capacity; i++) {
			int line = firstLine + i;
			if (line >= lineCount) {
				break;
			}
			drawLine(gc, line, MARGIN, i * LINE, tab, maxCols, fg);
		}
		gc.setAlpha(255);
	}

	/** One file line as runs of 1 pixel per character, coloured like the editor shows them. */
	private void drawLine(GC gc, int line, int x0, int y, int tab, int maxCols, Color fg) {
		String s = text.getLine(line);
		if (s.length() == 0) {
			return;
		}
		int offset = text.getOffsetAtLine(line);
		StyleRange[] ranges = text.getStyleRanges(offset, s.length());
		int r = 0;
		int col = 0;
		int runStart = -1;
		Color runColor = null;
		for (int i = 0; i < s.length() && col < maxCols; i++) {
			char c = s.charAt(i);
			int abs = offset + i;
			while (r < ranges.length && ranges[r].start + ranges[r].length <= abs) {
				r++;
			}
			Color color = fg;
			if (r < ranges.length && ranges[r].start <= abs && ranges[r].foreground != null) {
				color = ranges[r].foreground;
			}
			boolean blank = c == ' ' || c == '\t';
			if (blank || color != runColor) {
				if (runStart >= 0) {
					gc.setBackground(runColor);
					gc.fillRectangle(x0 + runStart, y, col - runStart, 1);
				}
				runStart = blank ? -1 : col;
				runColor = blank ? null : color;
			}
			col += c == '\t' ? tab - col % tab : 1;
		}
		if (runStart >= 0) {
			gc.setBackground(runColor);
			gc.fillRectangle(x0 + runStart, y, Math.min(col, maxCols) - runStart, 1);
		}
	}

	private static float lightness(Color c) {
		int max = Math.max(c.getRed(), Math.max(c.getGreen(), c.getBlue()));
		int min = Math.min(c.getRed(), Math.min(c.getGreen(), c.getBlue()));
		return (max + min) / 510f;
	}
}
