package eclip.darktheme;

import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CCombo;
import org.eclipse.swt.custom.CLabel;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.CoolBar;
import org.eclipse.swt.widgets.DateTime;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Link;
import org.eclipse.swt.widgets.List;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.ProgressBar;
import org.eclipse.swt.widgets.Sash;
import org.eclipse.swt.widgets.Scale;
import org.eclipse.swt.widgets.Scrollable;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Slider;
import org.eclipse.swt.widgets.Spinner;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.Widget;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.osgi.service.prefs.BackingStoreException;
import org.osgi.service.prefs.Preferences;

/**
 * Early-startup hook for the Eclip Dark theme.
 *
 * <p>On the first run it switches the workbench to the "Eclip Dark" theme and
 * turns off the text editor's "system default" background/foreground flags so
 * the dark editor colours actually take effect (otherwise SWT keeps painting the
 * editor white). On every run it darkens the native workbench widgets that the
 * theme system cannot reach (trees, tables, lists, view backgrounds, tab areas), with
 * helper classes for the parts that need more than a colour: readable text colours,
 * input fields and buttons, column titles and grid lines, date fields and form pages.</p>
 *
 * <p>Everything is wrapped in try/catch so a theming problem can never stop the
 * workbench from starting. To disable without removing the jar, launch Eclipse
 * with {@code -Declip.darktheme=off}.</p>
 */
public class DarkThemeStartup implements IStartup {

	private static final String THEME_ID = "eclip.darktheme.dark"; //$NON-NLS-1$
	private static final int APPLIED_VERSION = 4;

	/**
	 * XML editor (WTP) highlight band for the tag matching the one under the cursor.
	 * Its default (212,212,212) makes light text unreadable on a dark editor. The XML
	 * syntax colours themselves come from the theme (plugin.xml), not from here.
	 */
	private static final String[][] XML_ANNOTATION_COLORS = {
		{ "matchingTagIndicationColor", "64,80,64" }, //$NON-NLS-1$ //$NON-NLS-2$
	};

	/**
	 * C/C++ (CDT) editor colours. CDT stores these as plain preferences with
	 * light-theme defaults (black identifiers, dark purple keywords, dark blue
	 * strings) and does not read them from the workbench theme, so they must be
	 * written explicitly. Harmless when CDT is not installed.
	 */
	private static final String[][] CDT_COLORS = {
		// syntax colouring (org.eclipse.cdt.ui.text.ICColorConstants)
		{ "c_default", "220,220,220" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "c_keyword", "204,120,50" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "c_type", "204,120,50" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "c_string", "106,168,79" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "c_operators", "220,220,220" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "c_braces", "220,220,220" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "c_numbers", "104,151,187" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "c_single_line_comment", "128,128,128" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "c_multi_line_comment", "128,128,128" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "c_comment_task_tag", "160,180,210" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "pp_directive", "187,181,41" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "pp_header", "106,168,79" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "pp_default", "220,220,220" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "asm_directive", "204,120,50" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "asm_label", "204,120,50" }, //$NON-NLS-1$ //$NON-NLS-2$
		// semantic highlighting (all of them, so enabling any stays readable)
		{ "semanticHighlighting.field.color", "152,118,170" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.staticField.color", "152,118,170" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.methodDeclaration.color", "255,198,109" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.functionDeclaration.color", "255,198,109" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.staticMethod.color", "220,220,220" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.method.color", "255,198,109" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.function.color", "255,198,109" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.localVariableDeclaration.color", "220,220,220" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.localVariable.color", "220,220,220" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.globalVariable.color", "152,118,170" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.parameterVariable.color", "220,220,220" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.templateParameter.color", "180,140,100" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.class.color", "120,190,160" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.enum.color", "120,190,160" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.typedef.color", "120,190,160" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.enumerator.color", "152,118,170" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.macroSubstitution.color", "187,181,41" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.macroDefinition.color", "187,181,41" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.namespace.color", "220,220,220" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.label.color", "220,220,220" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.problem.color", "255,110,110" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.externalSDK.color", "180,140,220" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "semanticHighlighting.overloadedOperator.color", "204,120,50" }, //$NON-NLS-1$ //$NON-NLS-2$
		// #if 0 blocks are painted with this background (default light gray)
		{ "inactiveCodeColor", "55,55,55" }, //$NON-NLS-1$ //$NON-NLS-2$
		// content assist popup
		{ "content_assist_proposals_background", "43,43,43" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "content_assist_proposals_foreground", "220,220,220" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "content_assist_parameters_background", "60,63,65" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "content_assist_parameters_foreground", "220,220,220" }, //$NON-NLS-1$ //$NON-NLS-2$
		// CDT build console (make/gcc output)
		{ "buildConsoleBackgroundColor", "43,43,43" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "buildConsoleOutputStreamColor", "210,210,210" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "buildConsoleInfoStreamColor", "120,160,220" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "buildConsoleErrorStreamColor", "255,110,110" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "buildConsoleProblemBackgroundColor", "80,40,40" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "buildConsoleProblemHighlightedColor", "255,110,110" }, //$NON-NLS-1$ //$NON-NLS-2$
	};

	/**
	 * Editor highlight bands shared by the C and Java editors (mark occurrences,
	 * search hits, debugger current line, linked/rename mode). Their light
	 * defaults turn light text unreadable on a dark editor.
	 */
	private static final String[][] ANNOTATION_COLORS = {
		{ "org.eclipse.cdt.ui.occurrenceIndicationColor", "64,80,64" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "occurrenceIndicationColor", "64,80,64" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "writeOccurrenceIndicationColor", "95,70,45" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "searchResultIndicationColor", "100,85,40" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "currentIPColor", "45,85,60" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "secondaryIPColor", "40,65,50" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "linked.slave.color", "45,65,95" }, //$NON-NLS-1$ //$NON-NLS-2$
		{ "jdt.linked.slave.color", "45,65,95" }, //$NON-NLS-1$ //$NON-NLS-2$
	};

	private Color bg;
	private Color fg;

	/** Native scroll bars get the Windows dark style (Windows 10 1809+ / 11 only). */
	private boolean darkScrollbars;

	/** Paints the drop-down arrows of tool bar buttons light (Windows only). */
	private DarkToolbars toolbarArrows;

	/** Lightens tree, table and console text colours that are unreadable on the dark background. */
	private ReadableColors readableColors;

	/** Input fields (text boxes, combo boxes, spinners) get a dark field and light text. */
	private boolean darkInputs;

	/** ... and the Windows dark field style (dark border / combo face; Windows 10 1809+ / 11). */
	private DarkInputs inputStyle;

	/** Background of input fields: a little lighter than the panels so fields stand out. */
	private Color fieldBg;

	/**
	 * Tables and trees: dark column titles and grid lines (-Declip.darktables=off); dark
	 * frames of trees with columns and of bordered panels (-Declip.darkframes=off).
	 * Windows 10 1809+ / 11 only.
	 */
	private DarkLists lists;

	/** Date / time fields, calendars, sliders, scales and push buttons get dark too (-Declip.darkcontrols=off). */
	private boolean darkControls;

	/** Date / time fields and calendars (Windows only). */
	private DarkPickers pickers;

	/** Form pages coloured again once built, with dark headings and section title bars (-Declip.darkforms=off). */
	private DarkForms forms;

	/**
	 * Tables and trees kept dark when their owner colours them, their cells or the controls in
	 * their cells light (-Declip.darkcells=off): with ReadableColors for the cells.
	 */
	private DarkCellControls cells;

	/**
	 * Text that its owner draws black (or in another colour made for white) is kept readable,
	 * also when the owner sets it again later: status line, text areas, labels, text fields,
	 * tool bar button text and group box titles (-Declip.darktext=off).
	 */
	private DarkText darkText;

	/** Data key: composite that draws the frame of a borderless text box (a search box). */
	private static final String FIELD_HOST = "eclip.darktheme.fieldHost"; //$NON-NLS-1$

	public void earlyStartup() {
		if ("off".equalsIgnoreCase(System.getProperty("eclip.darktheme", "on"))) { //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
			return;
		}
		final IWorkbench workbench;
		try {
			workbench = PlatformUI.getWorkbench();
		} catch (Throwable t) {
			return;
		}
		final Display display = workbench.getDisplay();
		if (display == null || display.isDisposed()) {
			return;
		}
		display.asyncExec(new Runnable() {
			public void run() {
				try {
					applyPreferencesOnce(workbench);
				} catch (Throwable t) {
					// theming must never break startup
				}
				try {
					installSkinning(display);
				} catch (Throwable t) {
					// theming must never break startup
				}
			}
		});
	}

	/**
	 * Writes the editor instance preferences and selects the theme, but only the
	 * first time (tracked by a version marker) so later user customisation is kept.
	 */
	private void applyPreferencesOnce(IWorkbench workbench) {
		InstanceScope scope = new InstanceScope();
		Preferences marker = scope.getNode("eclip.darktheme"); //$NON-NLS-1$
		int applied = marker.getInt("appliedVersion", 0); //$NON-NLS-1$
		if (applied >= APPLIED_VERSION) {
			return;
		}

		// Each step runs once per workspace, so upgrading the plugin only adds the
		// new colours and never overwrites what an earlier version already set.
		if (applied < 1) {
			Preferences editors = scope.getNode("org.eclipse.ui.editors"); //$NON-NLS-1$
			editors.putBoolean("AbstractTextEditor.Color.Background.SystemDefault", false); //$NON-NLS-1$
			editors.put("AbstractTextEditor.Color.Background", "43,43,43"); //$NON-NLS-1$ //$NON-NLS-2$
			editors.putBoolean("AbstractTextEditor.Color.Foreground.SystemDefault", false); //$NON-NLS-1$
			editors.put("AbstractTextEditor.Color.Foreground", "220,220,220"); //$NON-NLS-1$ //$NON-NLS-2$
			editors.putBoolean("AbstractTextEditor.Color.SelectionBackground.SystemDefault", false); //$NON-NLS-1$
			editors.put("AbstractTextEditor.Color.SelectionBackground", "55,85,120"); //$NON-NLS-1$ //$NON-NLS-2$
			flush(editors);
			try {
				workbench.getThemeManager().setCurrentTheme(THEME_ID);
			} catch (Throwable t) {
				// if the theme is missing, editor prefs above still darken the editor
			}
		}

		if (applied < 2) {
			// The content-assist (autocomplete) proposal popup colours are plain JDT
			// preferences, not theme colour definitions, so the theme cannot reach them.
			Preferences jdt = scope.getNode("org.eclipse.jdt.ui"); //$NON-NLS-1$
			jdt.put("content_assist_proposals_background", "43,43,43"); //$NON-NLS-1$ //$NON-NLS-2$
			jdt.put("content_assist_proposals_foreground", "220,220,220"); //$NON-NLS-1$ //$NON-NLS-2$
			flush(jdt);
		}

		if (applied < 3) {
			putAll(scope.getNode("org.eclipse.cdt.ui"), CDT_COLORS); //$NON-NLS-1$
			putAll(scope.getNode("org.eclipse.ui.editors"), ANNOTATION_COLORS); //$NON-NLS-1$
		}

		if (applied < 4) {
			putAll(scope.getNode("org.eclipse.ui.editors"), XML_ANNOTATION_COLORS); //$NON-NLS-1$
		}

		marker.putInt("appliedVersion", APPLIED_VERSION); //$NON-NLS-1$
		flush(marker);
	}

	private static void putAll(Preferences node, String[][] pairs) {
		for (int i = 0; i < pairs.length; i++) {
			node.put(pairs[i][0], pairs[i][1]);
		}
		flush(node);
	}

	private static void flush(Preferences node) {
		try {
			node.flush();
		} catch (BackingStoreException e) {
			// ignore; values are still set in memory for this session
		}
	}

	/** Darkens existing workbench widgets and registers a listener for future ones. */
	private void installSkinning(Display display) {
		bg = new Color(display, 43, 43, 43);
		fg = new Color(display, 220, 220, 220);
		darkScrollbars = canUseDarkStyle("eclip.darkscrollbars"); //$NON-NLS-1$
		if (!"off".equalsIgnoreCase(System.getProperty("eclip.darktoolbars", "on")) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
				&& "win32".equals(SWT.getPlatform())) { //$NON-NLS-1$
			try {
				toolbarArrows = new DarkToolbars(display, fg);
			} catch (Throwable t) {
				toolbarArrows = null; // e.g. a 64-bit SWT: keep the native arrows
			}
		}
		fieldBg = new Color(display, 56, 56, 56);
		boolean readableText = isOn("eclip.readablecolors"); //$NON-NLS-1$
		DarkBackgrounds backgrounds = isOn("eclip.darkcells") ? new DarkBackgrounds() : null; //$NON-NLS-1$
		if (readableText || backgrounds != null) {
			readableColors = new ReadableColors(display, fg.getRGB(), readableText, backgrounds);
		}
		if (backgrounds != null) {
			cells = new DarkCellControls(display, backgrounds, fg.getRGB(), bg.getRGB(), fieldBg.getRGB());
		}
		darkInputs = isOn("eclip.darkinputs"); //$NON-NLS-1$
		darkControls = isOn("eclip.darkcontrols"); //$NON-NLS-1$
		boolean textFixes = isOn("eclip.darktext"); //$NON-NLS-1$
		boolean darkStyles = canUseDarkStyle(null);
		if ((darkInputs || darkControls || textFixes) && darkStyles) {
			try {
				inputStyle = new DarkInputs(display, darkScrollbars);
			} catch (Throwable t) {
				inputStyle = null; // e.g. a 64-bit SWT: dark field colours only
			}
		}
		boolean tables = isOn("eclip.darktables"), frames = isOn("eclip.darkframes"); //$NON-NLS-1$ //$NON-NLS-2$
		WindowHooks hooks = null;
		if (darkStyles && (tables || frames || darkControls || textFixes)) {
			try {
				hooks = new WindowHooks();
			} catch (Throwable t) {
				hooks = null; // e.g. a 64-bit SWT: no header text colour, frames, drop-down calendar or tool bar text
			}
		}
		if (darkStyles && (tables || frames)) {
			try {
				lists = new DarkLists(display, hooks, tables, frames, fg.getRGB());
			} catch (Throwable t) {
				lists = null;
			}
		}
		if (darkControls && "win32".equals(SWT.getPlatform())) { //$NON-NLS-1$
			try {
				pickers = new DarkPickers(display, hooks, frames);
			} catch (Throwable t) {
				pickers = null;
			}
		}
		if (isOn("eclip.darkforms")) { //$NON-NLS-1$
			try {
				forms = new DarkForms(this, display, fg.getRGB(), bg.getRGB());
			} catch (Throwable t) {
				forms = null; // no forms bundle: nothing to do
			}
		}
		if (textFixes) {
			try {
				darkText = new DarkText(display, fg.getRGB(), hooks, readableColors);
			} catch (Throwable t) {
				darkText = null;
			}
		}

		display.addListener(SWT.Skin, new Listener() {
			public void handleEvent(Event event) {
				if (event.widget instanceof Control) {
					Control c = (Control) event.widget;
					if (!c.isDisposed() && inWorkbenchWindow(c)) {
						skinOne(c);
					}
				}
			}
		});

		IWorkbenchWindow[] windows = PlatformUI.getWorkbench().getWorkbenchWindows();
		for (int i = 0; i < windows.length; i++) {
			Shell shell = windows[i].getShell();
			if (shell != null && !shell.isDisposed()) {
				skinTree(shell);
			}
		}
	}

	/** True when the control lives inside one of the main workbench windows (not a dialog). */
	private boolean inWorkbenchWindow(Control c) {
		Shell shell = c.getShell();
		IWorkbenchWindow[] windows = PlatformUI.getWorkbench().getWorkbenchWindows();
		for (int i = 0; i < windows.length; i++) {
			if (windows[i].getShell() == shell) {
				return true;
			}
		}
		return false;
	}

	private void skinTree(Control c) {
		if (c == null || c.isDisposed()) {
			return;
		}
		skinOne(c);
		if (c instanceof Composite) {
			Control[] children = ((Composite) c).getChildren();
			for (int i = 0; i < children.length; i++) {
				skinTree(children[i]);
			}
		}
	}

	private void skinOne(Control c) {
		if (forms != null) {
			try {
				if (forms.owns(c)) {
					// a control of a form page that was coloured already: see DarkForms
					forms.skinEvent(c);
					return;
				}
			} catch (Throwable t) {
				forms = null; // form pages keep the colours they get
			}
		}
		colorize(c);
		if (forms != null) {
			try {
				forms.skinned(c);
			} catch (Throwable t) {
				forms = null;
			}
		}
		if (cells != null) {
			try {
				// tables, trees and the controls in their cells: kept dark if their owner
				// colours them light later (cell editors, framework input fields)
				if (DarkCellControls.applies(c)) {
					cells.watch(c);
				}
			} catch (Throwable t) {
				cells = null;
			}
		}
	}

	/** Gives one control the theme's colours (DarkForms calls it again for form pages). */
	void colorize(Control c) {
		try {
			// Text areas: an owner that chose its own colours keeps them (text editors
			// follow the editor preferences, which colour theme plugins and the user
			// change; consoles have their own settings). Only text areas still on the
			// OS default are darkened, and none while the editor background is set to
			// "System Default", i.e. the user asked for the light editor back.
			if (c instanceof StyledText) {
				if (!hasOwnBackground((StyledText) c) && !editorUsesSystemDefault()) {
					c.setBackground(bg);
					c.setForeground(fg);
				}
				darkenScrollbars(c);
				if (readableColors != null) {
					// consoles only: their blue / black output becomes readable
					readableColors.installConsole((StyledText) c);
				}
				darkenFrame(c); // a bordered text area
				if (darkText != null) {
					try {
						// black text and black ranges (e.g. a SQL viewer's), also when set again later
						darkText.install((StyledText) c);
					} catch (Throwable t) {
						darkText = null;
					}
				}
				return;
			}
			// Content widgets: dark background, light text.
			if (c instanceof Tree || c instanceof Table || c instanceof List) {
				c.setBackground(bg);
				c.setForeground(fg);
				darkenScrollbars(c);
				if (darkText != null && c instanceof List) {
					try {
						darkText.installNative(c); // its items take the list's text colour
					} catch (Throwable t) {
						darkText = null;
					}
				}
				if (readableColors != null) {
					if (c instanceof Tree) {
						readableColors.install((Tree) c);
					} else if (c instanceof Table) {
						readableColors.install((Table) c);
					}
				}
				if (lists != null && !(c instanceof List)) {
					// column titles, grid lines and frame (Problems, Properties, form pages, ...)
					try {
						if (c instanceof Tree) {
							lists.install((Tree) c);
						} else {
							lists.install((Table) c);
						}
					} catch (Throwable t) {
						lists = null; // e.g. a 64-bit SWT: tables keep their light titles and lines
					}
				}
				return;
			}
			if (c instanceof Label || c instanceof CLabel || c instanceof Link || c instanceof Group) {
				// a label inside a search box (e.g. its clear icon) takes the field colour
				boolean inField = darkInputs && c.getParent() != null && c.getParent().getData(FIELD_HOST) != null;
				c.setBackground(inField ? fieldBg : bg);
				c.setForeground(fg);
				if (darkText != null) {
					try {
						// owners that set the text black again (the status line does on every change)
						if (c instanceof CLabel) {
							darkText.install((CLabel) c);
						} else if (c instanceof Label) {
							darkText.installNative(c);
						}
					} catch (Throwable t) {
						darkText = null;
					}
					if (c instanceof Group && inputStyle != null) {
						try {
							// Windows draws a group box title black whatever colour is set
							inputStyle.applyGroup((Group) c);
						} catch (Throwable t) {
							inputStyle = null;
						}
					}
				}
				return;
			}
			if (c instanceof CTabFolder) {
				c.setBackground(bg);
				c.setForeground(fg);
				return;
			}
			if (c instanceof ToolBar || c instanceof CoolBar || c instanceof Sash) {
				c.setBackground(bg);
				if (c instanceof ToolBar) {
					darkenToolbar((ToolBar) c);
					if (darkText != null) {
						try {
							darkText.install((ToolBar) c); // button text, e.g. the perspective names
						} catch (Throwable t) {
							darkText = null;
						}
					}
				}
				return;
			}
			// Input fields: dark field, light text (off with -Declip.darkinputs=off).
			if (c instanceof Text || c instanceof Combo || c instanceof Spinner) {
				if (darkInputs) {
					darkenInput(c);
				}
				return;
			}
			// Check boxes and radio buttons: Windows draws them as a light grey box with
			// black text in the middle of the dark panel. With a dark button style they get
			// the panel colour and light text (off with -Declip.darkinputs=off). Push and
			// toggle buttons get the dark button style (off with -Declip.darkcontrols=off).
			if (c instanceof Button) {
				Color panel = c.getParent() == null ? null : c.getParent().getBackground();
				boolean darkPanel = panel != null && isDark(panel.getRGB());
				int style = c.getStyle();
				if ((style & (SWT.CHECK | SWT.RADIO)) != 0) {
					if (darkInputs && inputStyle != null && darkPanel) {
						try {
							// style first: a themed button ignores the text colour, so without
							// the style the colours below would give black text on dark
							inputStyle.applyChoice((Button) c);
							// the panel colour as its own background: with a text colour set,
							// SWT would otherwise fill the button with the default light grey
							c.setBackground(panel);
							c.setForeground(fg);
						} catch (Throwable t) {
							inputStyle = null; // e.g. a 64-bit SWT: leave buttons native
						}
					}
				} else if ((style & (SWT.PUSH | SWT.TOGGLE)) != 0) {
					if (darkControls && inputStyle != null && darkPanel) {
						try {
							// the panel colour fills the rounded corners of the dark button
							if (inputStyle.applyPush((Button) c)) {
								c.setBackground(panel);
							}
						} catch (Throwable t) {
							inputStyle = null; // e.g. a 64-bit SWT: leave buttons native
						}
					}
				} else if ((style & SWT.ARROW) != 0) {
					// e.g. the drop-down button of a CCombo (JFace's combo box cell editor)
					if (darkInputs && inputStyle != null && darkPanel) {
						try {
							inputStyle.applyArrow((Button) c);
						} catch (Throwable t) {
							inputStyle = null;
						}
					}
				}
				return;
			}
			// Date / time fields and calendars, sliders and scales (off with -Declip.darkcontrols=off).
			if (c instanceof DateTime) {
				if (darkControls && pickers != null) {
					try {
						pickers.install((DateTime) c);
					} catch (Throwable t) {
						pickers = null; // e.g. a 64-bit SWT: native date fields
					}
				}
				return;
			}
			if (c instanceof Scale || c instanceof Slider) {
				Color panel = c.getParent() == null ? null : c.getParent().getBackground();
				if (darkControls && panel != null && isDark(panel.getRGB())) {
					if (c instanceof Scale) {
						// the scale paints its background in its own colour (default light grey)
						c.setBackground(panel);
					} else if (inputStyle != null) {
						try {
							inputStyle.applySlider((Slider) c);
						} catch (Throwable t) {
							inputStyle = null;
						}
					}
				}
				return;
			}
			if (c instanceof ProgressBar) {
				return;
			}
			// A custom combo box (CCombo, also JFace's combo box cell editor): an input field.
			// It passes its colours on to its text, drop-down list and arrow button.
			if (c instanceof CCombo && darkInputs) {
				c.setBackground(fieldBg);
				c.setForeground(fg);
				darkenComboList((CCombo) c);
				darkenFrame(c);
				return;
			}
			// Everything else is a panel (Composite, SashForm, ViewForm, Canvas, ...).
			if (c instanceof Composite) {
				c.setBackground(darkInputs && c.getData(FIELD_HOST) != null ? fieldBg : bg);
				darkenScrollbars(c);
				if (readableColors != null) {
					// form pages (PDE editors): their rich text is black by default
					readableColors.fixFormText(c);
				}
				darkenFrame(c); // a bordered panel, e.g. the frame of a search box
			}
		} catch (Throwable t) {
			// ignore a single widget that refuses the colour
		}
	}

	/**
	 * Gives the control's native scroll bars the Windows dark style, but only when
	 * the control has scroll bars and its background really is dark (an editor
	 * shown light by the user or a colour theme keeps light scroll bars).
	 */
	private void darkenScrollbars(Control c) {
		if (!darkScrollbars || !(c instanceof Scrollable)) {
			return;
		}
		Scrollable s = (Scrollable) c;
		if (s.getVerticalBar() == null && s.getHorizontalBar() == null) {
			return;
		}
		RGB rgb = c.getBackground().getRGB();
		if ((rgb.red * 299 + rgb.green * 587 + rgb.blue * 114) / 1000 >= 128) {
			return;
		}
		try {
			DarkScrollbars.apply(c);
		} catch (Throwable t) {
			darkScrollbars = false; // e.g. a non-Windows or 64-bit SWT: stop trying
		}
	}

	/**
	 * Dark input field: text boxes, combo boxes and spinners get the field colour and
	 * light text; on Windows 10 1809+ / 11 they also get the Windows dark field style
	 * (dark border, dark combo face and button, readable hint text, see DarkInputs).
	 * A read-only text without a border is a label in disguise and gets the panel
	 * colour instead. A borderless text inside a bordered composite is a search box
	 * (the composite draws the frame, e.g. the filter boxes of views): the composite
	 * and its other parts (the clear icon) take the field colour too.
	 */
	private void darkenInput(Control c) {
		int style = c.getStyle();
		Composite parent = c.getParent();
		// (the read-only text of a CCombo is its field, not a label)
		boolean plainLabel = c instanceof Text && (style & SWT.READ_ONLY) != 0 && (style & SWT.BORDER) == 0
				&& !(parent instanceof CCombo);
		c.setBackground(plainLabel ? bg : fieldBg);
		c.setForeground(fg);
		if (darkText != null) {
			try {
				darkText.installNative(c); // an owner that sets the text black again later
			} catch (Throwable t) {
				darkText = null;
			}
		}
		if (c instanceof Text && (style & SWT.BORDER) == 0 && !plainLabel) {
			Composite host = parent;
			// A table or tree is never a search box: a borderless text in it is a cell editor,
			// and the whole table would otherwise take the field colour.
			if (host != null && !(host instanceof Table) && !(host instanceof Tree)
					&& (host.getStyle() & SWT.BORDER) != 0 && host.getChildren().length <= 3) {
				host.setData(FIELD_HOST, Boolean.TRUE);
				host.setBackground(fieldBg);
				Control[] parts = host.getChildren();
				for (int i = 0; i < parts.length; i++) {
					if (parts[i] != c && !(parts[i] instanceof Text)) {
						parts[i].setBackground(fieldBg);
					}
				}
			}
		}
		if (inputStyle != null && !plainLabel) {
			try {
				if (c instanceof Text) {
					inputStyle.applyText((Text) c);
				} else if (c instanceof Combo) {
					inputStyle.applyCombo((Combo) c);
				} else if (c instanceof Spinner) {
					inputStyle.applySpinner((Spinner) c);
				}
			} catch (Throwable t) {
				inputStyle = null; // e.g. a non-Windows or 64-bit SWT: keep the colours only
			}
		}
	}

	/**
	 * The drop-down list of a CCombo lives in a pop-up window of its own, which the theme does
	 * not colour; it takes the combo box's colours, and here its scroll bar the dark style.
	 */
	private void darkenComboList(CCombo combo) {
		if (!darkScrollbars) {
			return;
		}
		try {
			java.lang.reflect.Field f = CCombo.class.getDeclaredField("list"); //$NON-NLS-1$
			f.setAccessible(true);
			Object list = f.get(combo);
			if (list instanceof List && !((List) list).isDisposed()) {
				darkenScrollbars((List) list);
			}
		} catch (Throwable t) {
			// another SWT version: the list keeps light scroll bars
		}
	}

	/**
	 * The 2-pixel frame SWT paints around a bordered panel or text area has a white inner
	 * line; it gets the control's dark background instead (see DarkLists).
	 */
	private void darkenFrame(Control c) {
		if (lists == null || !(c instanceof Composite)) {
			return;
		}
		try {
			lists.installFrame((Composite) c);
		} catch (Throwable t) {
			// the frame stays light
		}
	}

	/**
	 * Lets the tool bar's drop-down arrows (next to icons such as New, Run, Back)
	 * be painted light. Light tool bars are left alone when they paint.
	 */
	private void darkenToolbar(ToolBar t) {
		if (toolbarArrows == null) {
			return;
		}
		try {
			toolbarArrows.install(t);
		} catch (Throwable e) {
			toolbarArrows = null; // e.g. a non-Windows or 64-bit SWT: stop trying
		}
	}

	private static boolean isDark(RGB rgb) {
		return (rgb.red * 299 + rgb.green * 587 + rgb.blue * 114) / 1000 < 128;
	}

	/** False when started with -D&lt;property&gt;=off. */
	private static boolean isOn(String property) {
		return !"off".equalsIgnoreCase(System.getProperty(property, "on")); //$NON-NLS-1$ //$NON-NLS-2$
	}

	/**
	 * Windows (10 1809+) only, and not turned off with -D&lt;property&gt;=off (eclip.darkscrollbars;
	 * null: no switch to check).
	 */
	private static boolean canUseDarkStyle(String property) {
		if ((property != null && !isOn(property)) || !"win32".equals(SWT.getPlatform())) { //$NON-NLS-1$
			return false;
		}
		try {
			return DarkScrollbars.supported();
		} catch (Throwable t) {
			return false;
		}
	}

	/**
	 * True when the text area's owner set a background colour. StyledText returns
	 * its stored Color in that case, but a new system Color object on every call
	 * when none was set (SWT 3.6 win32), so only an owner-set colour comes back as
	 * the same object twice.
	 */
	private static boolean hasOwnBackground(StyledText text) {
		return text.getBackground() == text.getBackground();
	}

	/** True when Text Editors > Background colour has "System Default" checked. */
	private static boolean editorUsesSystemDefault() {
		return Platform.getPreferencesService().getBoolean("org.eclipse.ui.editors", //$NON-NLS-1$
				"AbstractTextEditor.Color.Background.SystemDefault", true, null); //$NON-NLS-1$
	}
}
