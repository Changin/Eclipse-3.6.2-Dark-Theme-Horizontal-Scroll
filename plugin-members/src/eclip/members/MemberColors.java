package eclip.members;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

import org.eclipse.jface.text.DocumentEvent;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentListener;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.ITextInputListener;
import org.eclipse.jface.text.ITextPresentationListener;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.ITextViewerExtension4;
import org.eclipse.jface.text.TextPresentation;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.events.DisposeEvent;
import org.eclipse.swt.events.DisposeListener;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.RGB;

/**
 * Colours the member names and ALL_CAPS names of one C/C++ editor from the shape of the code.
 *
 * <ul>
 * <li>A name right after {@code .} or {@code ->} that is not followed by {@code (} is a data
 * member: field colour. With {@code (} it is a call and keeps the editor's colour.</li>
 * <li>A name of two or more characters in capitals, digits and underscores ({@code MAX_LEN},
 * {@code NULL}, {@code _WIN32}) is taken for a macro: macro colour, but only where the editor
 * left it in the plain text colour, so names CDT knows better (an enum value from a header it
 * can read, for example) keep CDT's colour. ALL_CAPS names used as types are left out: one
 * followed by a name ({@code ORDER_REQ req;}), or by {@code *} and then a name or {@code )}
 * where a declaration or cast can start ({@code (ORDER_REQ *req}, {@code (SESSION *)p},
 * {@code ; ORDER_ITEM *item}), and well-known type names ({@code FILE}, {@code DWORD}, ...).</li>
 * </ul>
 *
 * <p>Comments, string and character literals, numbers and the file names of {@code #include}
 * lines are skipped. The colours go into the editor's own text presentation, as the syntax
 * colours do, so nothing is painted over the text and the font style (italic, ...) stays.</p>
 */
final class MemberColors implements ITextPresentationListener, ITextInputListener, IDocumentListener {

	private static final int FIELD = 0;
	private static final int MACRO = 1;

	/** ALL_CAPS names that are types, not macros (C library and Windows). */
	private static final Set<String> TYPES = new HashSet<String>(java.util.Arrays.asList(new String[] {
			"FILE", "DIR", "BOOL", "BOOLEAN", "BYTE", "WORD", "DWORD", "QWORD", "UINT", "ULONG", "LONG", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$ //$NON-NLS-7$ //$NON-NLS-8$ //$NON-NLS-9$ //$NON-NLS-10$ //$NON-NLS-11$
			"SHORT", "USHORT", "INT", "CHAR", "UCHAR", "WCHAR", "TCHAR", "FLOAT", "DOUBLE", "SIZE_T", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$ //$NON-NLS-7$ //$NON-NLS-8$ //$NON-NLS-9$ //$NON-NLS-10$
			"HANDLE", "HWND", "HINSTANCE", "HMODULE", "HKEY", "HRESULT", "LRESULT", "WPARAM", "LPARAM", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$ //$NON-NLS-7$ //$NON-NLS-8$ //$NON-NLS-9$
			"LPSTR", "LPCSTR", "LPWSTR", "LPCWSTR", "LPTSTR", "LPCTSTR", "LPVOID", "LPCVOID", "PVOID" })); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$ //$NON-NLS-7$ //$NON-NLS-8$ //$NON-NLS-9$

	/** Words before an ALL_CAPS name that make "NAME *x" a declaration rather than a product. */
	private static final Set<String> DECL_WORDS = new HashSet<String>(java.util.Arrays.asList(new String[] {
			"static", "const", "extern", "register", "volatile", "inline", "typedef", "unsigned", "signed" })); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$ //$NON-NLS-7$ //$NON-NLS-8$ //$NON-NLS-9$

	/** Directives that name a macro: the name after them is a macro even when a name follows. */
	private static final Set<String> MACRO_DIRECTIVES = new HashSet<String>(java.util.Arrays.asList(new String[] {
			"define", "undef", "ifdef", "ifndef" })); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$

	/** Directives whose rest of line is not code (file names, messages). */
	private static final Set<String> TEXT_DIRECTIVES = new HashSet<String>(java.util.Arrays.asList(new String[] {
			"include", "include_next", "import", "pragma", "error", "warning", "line", "ident" })); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$ //$NON-NLS-7$ //$NON-NLS-8$

	private final ITextViewer viewer;
	/** Field and macro colours for a dark [0] and a light [1] editor background; macro null: off. */
	private final Color[] field;
	private final Color[] macro;
	private IDocument document;

	/** Names found in the document: offset, length and kind, sorted by offset; valid unless dirty. */
	private int[] offsets = new int[256];
	private int[] lengths = new int[256];
	private int[] kinds = new int[256];
	private int count;
	private boolean dirty = true;
	private int applies;

	/**
	 * The colours are chosen each time from the editor's background at that time: a theme may
	 * set the background after the editor opened.
	 */
	MemberColors(ITextViewer viewer, Color[] field, Color[] macro) {
		this.viewer = viewer;
		this.field = field;
		this.macro = macro;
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
			IRegion extent = presentation.getExtent();
			int start = extent.getOffset();
			int end = start + extent.getLength();
			StyledText text = viewer.getTextWidget();
			if (text == null || text.isDisposed()) {
				return;
			}
			RGB plain = text.getForeground().getRGB();
			int shade = lightness(text.getBackground().getRGB()) < 0.5f ? 0 : 1;
			StyleRange[] ranges = null;
			int fields = 0;
			int macros = 0;
			for (int i = firstAtOrAfter(start); i < count && offsets[i] < end; i++) {
				if (kinds[i] == FIELD) {
					presentation.mergeStyleRange(new StyleRange(offsets[i], lengths[i], field[shade], null));
					fields++;
				} else if (macro != null) {
					if (ranges == null) {
						ranges = ranges(presentation);
					}
					if (plain(ranges, offsets[i], plain)) {
						presentation.mergeStyleRange(new StyleRange(offsets[i], lengths[i], macro[shade], null));
						macros++;
					}
				}
			}
			if (applies++ < 3) {
				MembersStartup.debug("presentation " + start + "+" + extent.getLength() + " names " + count //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
						+ " fields " + fields + " macros " + macros, null); //$NON-NLS-1$ //$NON-NLS-2$
			}
		} catch (Throwable t) {
			MembersStartup.debug("apply", t); // the names keep the editor's colour
		}
	}

	private static float lightness(RGB c) {
		int max = Math.max(c.red, Math.max(c.green, c.blue));
		int min = Math.min(c.red, Math.min(c.green, c.blue));
		return (max + min) / 510f;
	}

	private static StyleRange[] ranges(TextPresentation presentation) {
		java.util.List<StyleRange> list = new java.util.ArrayList<StyleRange>();
		for (Iterator<?> it = presentation.getAllStyleRangeIterator(); it.hasNext();) {
			list.add((StyleRange) it.next());
		}
		return list.toArray(new StyleRange[list.size()]);
	}

	/** Whether the editor left the text at offset in the plain text colour (or no colour). */
	private static boolean plain(StyleRange[] ranges, int offset, RGB plain) {
		int lo = 0;
		int hi = ranges.length - 1;
		while (lo <= hi) {
			int mid = (lo + hi) >>> 1;
			StyleRange r = ranges[mid];
			if (offset < r.start) {
				hi = mid - 1;
			} else if (offset >= r.start + r.length) {
				lo = mid + 1;
			} else {
				return r.foreground == null || r.foreground.isDisposed() || r.foreground.getRGB().equals(plain);
			}
		}
		return true;
	}

	/* ---------------------------------------------------------------- document */

	public void documentAboutToBeChanged(DocumentEvent e) {
		dirty = true;
	}

	public void documentChanged(DocumentEvent e) {
		dirty = true; // the editor repairs the changed lines, which brings them here again
	}

	public void inputDocumentAboutToBeChanged(IDocument oldInput, IDocument newInput) {
		setDocument(null);
	}

	public void inputDocumentChanged(IDocument oldInput, IDocument newInput) {
		setDocument(newInput);
	}

	/* ---------------------------------------------------------------- scanning */

	/** Finds the member and ALL_CAPS names outside comments, literals and directive text. */
	private void update() {
		if (!dirty || document == null) {
			return;
		}
		count = 0;
		scan(document.get());
		dirty = false;
	}

	private void scan(String s) {
		int n = s.length();
		boolean lineStart = true; // only whitespace so far on this line
		boolean member = false; // the last token was . or ->
		// the last token: a punctuation character, a name, "#define", "0" (number), "\"" (literal)
		String prev = ";"; //$NON-NLS-1$
		int i = 0;
		while (i < n) {
			char c = s.charAt(i);
			char next = i + 1 < n ? s.charAt(i + 1) : 0;
			if (c == '\n') {
				lineStart = true;
				i++;
				continue;
			}
			if (c == ' ' || c == '\t' || c == '\r' || c == '\f') {
				i++;
				continue;
			}
			if (c == '/' && next == '/') {
				i = endOfLine(s, i);
				continue;
			}
			if (c == '/' && next == '*') {
				int e = s.indexOf("*/", i + 2); //$NON-NLS-1$
				i = e < 0 ? n : e + 2;
				continue;
			}
			boolean wasLineStart = lineStart;
			lineStart = false;
			if (c == '"' || c == '\'') {
				i = skipLiteral(s, i, c);
				member = false;
				prev = "\""; //$NON-NLS-1$
			} else if (c == '#' && wasLineStart) {
				int j = skipBlanks(s, i + 1);
				int e = identifierEnd(s, j);
				String directive = s.substring(j, e);
				if (TEXT_DIRECTIVES.contains(directive)) {
					i = endOfLine(s, i);
					prev = ";"; //$NON-NLS-1$
				} else {
					i = e;
					prev = "#" + directive; //$NON-NLS-1$
				}
				member = false;
			} else if (isDigit(c) || c == '.' && isDigit(next)) {
				i = numberEnd(s, i);
				member = false;
				prev = "0"; //$NON-NLS-1$
			} else if (c == '.') {
				member = !(next == '.' || i > 0 && s.charAt(i - 1) == '.');
				i++;
				prev = "."; //$NON-NLS-1$
			} else if (c == '-' && next == '>') {
				member = true;
				i += 2;
				prev = "->"; //$NON-NLS-1$
			} else if (Character.isJavaIdentifierStart(c)) {
				int e = identifierEnd(s, i);
				String name = s.substring(i, e);
				if (member) {
					int after = skipBlanks(s, e);
					if (after >= n || s.charAt(after) != '(') {
						add(i, e - i, FIELD);
					}
				} else if (macro != null && e - i >= 2 && allCaps(s, i, e) && !TYPES.contains(name)
						&& (afterMacroDirective(prev) || !usedAsType(s, e, prev))) {
					add(i, e - i, MACRO);
				}
				member = false;
				i = e;
				prev = name;
			} else {
				member = false;
				prev = String.valueOf(c);
				i++;
			}
		}
	}

	private static boolean afterMacroDirective(String prev) {
		return prev.startsWith("#") && MACRO_DIRECTIVES.contains(prev.substring(1)); //$NON-NLS-1$
	}

	/**
	 * Whether an ALL_CAPS name ending at e is used as a type: followed by a name
	 * ({@code ORDER_REQ req}), or by {@code *}s and then a name or {@code )} where a declaration
	 * or cast can start (after {@code ; { } ( ,}, or a word such as {@code static}).
	 */
	private static boolean usedAsType(String s, int e, String prev) {
		int n = s.length();
		int j = skipSpace(s, e);
		if (j >= n) {
			return false;
		}
		char c = s.charAt(j);
		if (Character.isJavaIdentifierStart(c)) {
			return true;
		}
		if (c != '*') {
			return false;
		}
		boolean declStart = prev.length() == 1 && ";{}(,".indexOf(prev.charAt(0)) >= 0 || DECL_WORDS.contains(prev); //$NON-NLS-1$
		if (!declStart) {
			return false;
		}
		while (j < n && (s.charAt(j) == '*' || s.charAt(j) == ' ' || s.charAt(j) == '\t')) {
			j++;
		}
		return j < n && (Character.isJavaIdentifierStart(s.charAt(j)) || s.charAt(j) == ')');
	}

	/** Skips spaces, tabs and line breaks. */
	private static int skipSpace(String s, int i) {
		int n = s.length();
		while (i < n && Character.isWhitespace(s.charAt(i))) {
			i++;
		}
		return i;
	}

	/** The end of the line (at its line break), following backslash continuations. */
	private static int endOfLine(String s, int i) {
		int n = s.length();
		while (i < n) {
			char c = s.charAt(i);
			if (c == '\\' && i + 1 < n && (s.charAt(i + 1) == '\n' || s.charAt(i + 1) == '\r')) {
				i += s.charAt(i + 1) == '\r' && i + 2 < n && s.charAt(i + 2) == '\n' ? 3 : 2;
				continue;
			}
			if (c == '\n') {
				return i;
			}
			i++;
		}
		return n;
	}

	private static int skipBlanks(String s, int i) {
		int n = s.length();
		while (i < n && (s.charAt(i) == ' ' || s.charAt(i) == '\t')) {
			i++;
		}
		return i;
	}

	private static int identifierEnd(String s, int i) {
		int n = s.length();
		while (i < n && Character.isJavaIdentifierPart(s.charAt(i))) {
			i++;
		}
		return i;
	}

	/** The end of a number such as 42, 0x1Fu, 1.5f, .5, 1e-5, 0x1p+3. */
	private static int numberEnd(String s, int i) {
		int n = s.length();
		while (i < n) {
			char c = s.charAt(i);
			if (Character.isLetterOrDigit(c) || c == '_' || c == '.') {
				i++;
			} else if ((c == '+' || c == '-') && i > 0 && "eEpP".indexOf(s.charAt(i - 1)) >= 0) { //$NON-NLS-1$
				i++;
			} else {
				break;
			}
		}
		return i;
	}

	private static boolean isDigit(char c) {
		return c >= '0' && c <= '9';
	}

	/** Capitals, digits and underscores only, with at least one capital. */
	private static boolean allCaps(String s, int from, int to) {
		boolean letter = false;
		for (int i = from; i < to; i++) {
			char c = s.charAt(i);
			if (c >= 'A' && c <= 'Z') {
				letter = true;
			} else if (!(c == '_' || isDigit(c))) {
				return false;
			}
		}
		return letter;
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

	private void add(int offset, int length, int kind) {
		if (count == offsets.length) {
			offsets = grow(offsets);
			lengths = grow(lengths);
			kinds = grow(kinds);
		}
		offsets[count] = offset;
		lengths[count] = length;
		kinds[count] = kind;
		count++;
	}

	private static int[] grow(int[] a) {
		int[] b = new int[a.length * 2];
		System.arraycopy(a, 0, b, 0, a.length);
		return b;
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
