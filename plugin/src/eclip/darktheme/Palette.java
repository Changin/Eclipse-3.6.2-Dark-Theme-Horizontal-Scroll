package eclip.darktheme;

import org.eclipse.swt.graphics.RGB;

/**
 * The colours of the theme in one place: the IntelliJ "New UI" dark theme
 * (IntelliJ Dark.ectheme, JetBrains intellij-community 536da82, Apache-2.0).
 *
 * <p>Two background tones as in IntelliJ: the editor, consoles and input fields on
 * {@link #EDITOR}, views and panels (IntelliJ's tool windows) on {@link #PANEL}. The other
 * greys are steps of the same grey scale, used for raised parts, lines and hover.</p>
 *
 * <p>plugin.xml (theme colours) and dist/eclip-dark.epf hold the same values as text:
 * change them together.</p>
 */
final class Palette {

	private Palette() {
	}

	/* ------------------------------------------------------------ workbench */

	/** #1E1F22: editor, consoles, text areas and input fields (workbench "background"). */
	static final RGB EDITOR = new RGB(30, 31, 34);
	/** #2B2D30: views and panels, tab rows, pop-ups (workbench "surface"). */
	static final RGB PANEL = new RGB(43, 45, 48);
	/** #393B40: raised parts: form headings, section title bars, table grid lines. */
	static final RGB RAISED = new RGB(57, 59, 64);
	/** #43454A: hover. */
	static final RGB HOVER = new RGB(67, 69, 74);
	/** #4E5157: separator lines. */
	static final RGB LINE = new RGB(78, 81, 87);
	/** #5A5D63: borders (section title bars). */
	static final RGB BORDER = new RGB(90, 93, 99);
	/** #868A91: hint text in empty fields, days of other months (4.7:1 on {@link #FIELD}). */
	static final RGB HINT = new RGB(134, 138, 145);
	/** #DFE1E5: text of views, panels and fields (workbench "foreground"). */
	static final RGB TEXT = new RGB(223, 225, 229);
	/** #2E436E: selection (workbench "selection"); also the debugger's current line. */
	static final RGB SELECTION = new RGB(46, 67, 110);
	/** #263148: halfway from {@link #SELECTION} to {@link #EDITOR}: the debugger's other stack frames. */
	static final RGB SELECTION_DIM = new RGB(38, 49, 72);
	/** #6B9BFA: links, information text (workbench "accent"). */
	static final RGB ACCENT = new RGB(107, 155, 250);

	/** #393B40: the selected row of a tree or table that does not have the focus. */
	static final RGB SELECTION_INACTIVE = new RGB(57, 59, 64);

	/** Input fields: the editor tone, set into the panels as in IntelliJ. */
	static final RGB FIELD = EDITOR;
	/** Separator lines and borders between panels (workbench "border": the editor tone). */
	static final RGB SEPARATOR = EDITOR;
	/** Raised parts: form headings, section title bars (workbench "surfaceRaised": the editor tone). */
	static final RGB SURFACE_RAISED = EDITOR;
	/** Grid lines of tables and trees. */
	static final RGB GRID = SEPARATOR;

	/* ------------------------------------------------------------ editor */

	/** #BCBEC4: editor text (editor "foreground"). */
	static final RGB EDITOR_TEXT = new RGB(188, 190, 196);
	/** #214283: selected text in the editor. */
	static final RGB EDITOR_SELECTION = new RGB(33, 66, 131);

	/* ------------------------------------------------------------ syntax */

	/** #CF8E6D */
	static final RGB KEYWORD = new RGB(207, 142, 109);
	/** #6AAB73 */
	static final RGB STRING = new RGB(106, 171, 115);
	/** #2AACB8 */
	static final RGB NUMBER = new RGB(42, 172, 184);
	/** #7A7E85 */
	static final RGB COMMENT = new RGB(122, 126, 133);
	/** #8BB33D: TODO and other task tags. */
	static final RGB TASK_TAG = new RGB(139, 179, 61);
	/** #C77DBB: fields, constants, global variables. */
	static final RGB FIELD_NAME = new RGB(199, 125, 187);
	/** #56A8F5 */
	static final RGB METHOD_DECLARATION = new RGB(86, 168, 245);
	/** #57AAF7 */
	static final RGB STATIC_METHOD = new RGB(87, 170, 247);
	/** #B3AE60: annotations; also preprocessor directives and macros (C/C++). */
	static final RGB ANNOTATION = new RGB(179, 174, 96);
	/** #16BAAC: type and template parameters. */
	static final RGB TYPE_PARAMETER = new RGB(22, 186, 172);
	/** #5F826B: documentation comments (Javadoc, Doxygen), in italics. */
	static final RGB DOC = new RGB(95, 130, 107);
	/** #67A37C: tags in documentation comments (@param). */
	static final RGB DOC_TAG = new RGB(103, 163, 124);
	/** #6F737A: the box around the bracket that matches the one at the cursor. */
	static final RGB MATCHING_BRACKET = new RGB(111, 115, 122);
	/** #F75464: errors (not in the theme file; IntelliJ's error red). */
	static final RGB ERROR = new RGB(247, 84, 100);

	/* ------------------------------------------------------------ editor highlight bands */

	/** #373B39: other occurrences of the element under the cursor, the matching XML tag. */
	static final RGB OCCURRENCE = new RGB(55, 59, 57);
	/** #402F33: occurrences that write; problem lines in the build console. */
	static final RGB WRITE_OCCURRENCE = new RGB(64, 47, 51);
	/** #2D543F: search hits. */
	static final RGB SEARCH_RESULT = new RGB(45, 84, 63);

	/** "r,g,b", the format of Eclipse colour preferences. */
	static String pref(RGB c) {
		return c.red + "," + c.green + "," + c.blue; //$NON-NLS-1$ //$NON-NLS-2$
	}

	/** HSL lightness, 0 (black) to 1 (white). */
	static float lightness(RGB c) {
		int max = Math.max(c.red, Math.max(c.green, c.blue));
		int min = Math.min(c.red, Math.min(c.green, c.blue));
		return (max + min) / 510f;
	}
}
