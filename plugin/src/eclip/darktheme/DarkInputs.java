package eclip.darktheme;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.internal.win32.OS;
import org.eclipse.swt.internal.win32.RECT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Slider;
import org.eclipse.swt.widgets.Spinner;
import org.eclipse.swt.widgets.Text;

/**
 * Windows only (10 1809+ / 11): gives input fields the dark field style of Windows,
 * on top of the dark field and text colours SWT already sets.
 * <ul>
 * <li>Text boxes and combo boxes: "DarkMode_CFD", the style of the file dialogs in
 * dark mode: dark border, dark combo face and drop-down button (read-only combo
 * boxes ignore the colours SWT sets, so they need it most).</li>
 * <li>Text areas with scroll bars: the Windows 11 dark style ("DarkMode_DarkTheme":
 * dark border and dark scroll bars) when this Windows has it, otherwise dark scroll
 * bars only ("DarkMode_Explorer"), which matter more than the thin frame.</li>
 * <li>Spinners: dark frame for the number field, dark arrow buttons.</li>
 * <li>Check boxes and radio buttons: Windows draws their text black, which cannot be
 * read on the dark panels; the dark styles draw it light (Windows 11 both, Windows 10
 * check boxes only); where no dark style does, the style is switched off for them so
 * the light text colour SWT sets is used.</li>
 * <li>Hint text (the grey "type filter text" shown while a box is empty): Windows
 * draws it in a fixed dark grey (87,87,87) that cannot be read on a dark field, so
 * it is painted again on top in a readable grey.</li>
 * <li>Push and toggle buttons (e.g. "Browse..." on form pages): the dark button style
 * (dark face, light text) where this Windows has one; otherwise they stay light.</li>
 * <li>Sliders: they are scroll bar controls and take the dark scroll bar style.</li>
 * <li>Group boxes: Windows draws their title black whatever colour SWT sets; the Windows 11
 * dark style draws it light.</li>
 * </ul>
 *
 * <p>Uses SWT's internal win32 bindings (32-bit signatures). Callers must catch
 * Throwable: on another SWT port or a 64-bit SWT this class fails to link, and the
 * caller then simply stops using it.</p>
 */
final class DarkInputs {

	private static final char[] FIELD = "DarkMode_CFD\0".toCharArray(); //$NON-NLS-1$
	private static final char[] WIN11 = "DarkMode_DarkTheme\0".toCharArray(); //$NON-NLS-1$
	private static final char[] EXPLORER = "DarkMode_Explorer\0".toCharArray(); //$NON-NLS-1$
	private static final int EP_EDITTEXT = 1;
	private static final int ETS_CUEBANNER = 8;
	private static final int TMT_TEXTCOLOR = 3803;
	private static final int SBP_LOWERTRACKVERT = 7;
	private static final int EM_GETRECT = 0x00B2;

	/** Visual style switched off (classic drawing, which uses the colours SWT sets). */
	private static final char[] CLASSIC = "\0".toCharArray(); //$NON-NLS-1$
	private static final int BP_PUSHBUTTON = 1;
	private static final int BP_RADIOBUTTON = 2;
	private static final int BP_CHECKBOX = 3;
	private static final int BP_GROUPBOX = 4;
	/** Data key: the group box has its style already (a control is coloured again on form pages). */
	private static final String GROUP_MARK = "eclip.darktheme.group"; //$NON-NLS-1$

	/** Data keys: hint painter added / combo box style deferred (a control is coloured again on form pages). */
	private static final String HINT_MARK = "eclip.darktheme.hint"; //$NON-NLS-1$
	private static final String COMBO_MARK = "eclip.darktheme.deferredCombo"; //$NON-NLS-1$
	private static final String ARROW_MARK = "eclip.darktheme.arrow"; //$NON-NLS-1$

	/** Arrow buttons: scroll bar arrow part and states (vsstyle.h), button state message. */
	private static final int SBP_ARROWBTN = 1;
	private static final int ABS_UPNORMAL = 1, ABS_DOWNNORMAL = 5, ABS_LEFTNORMAL = 9, ABS_RIGHTNORMAL = 13;
	private static final int ABS_PRESSED = 2, ABS_DISABLED = 3; // added to the normal state
	private static final int BM_GETSTATE = 0x00F2, BST_PUSHED = 0x0004;

	/** Theme data of the dark scroll bars, for arrow buttons (0: not opened yet, -1: not available). */
	private int arrowTheme;

	private final Color hint;
	/** Windows 11 dark style with dark scroll bars present. */
	private final boolean win11;
	/** Dark scroll bars wanted (not switched off with -Declip.darkscrollbars=off). */
	private final boolean darkScrollbars;
	/** Styles that draw the text of check boxes / radio buttons light. */
	private final char[] checkStyle, radioStyle;
	/** Dark push button style with light text, or null when this Windows has none. */
	private final char[] pushStyle;
	/** Style that draws the title of a group box light (classic drawing where no dark style does). */
	private final char[] groupStyle;

	DarkInputs(Display display, boolean darkScrollbars) {
		this.darkScrollbars = darkScrollbars;
		this.win11 = hasWin11Style(display);
		// Check box and radio button text: Windows draws it in the style's text colour
		// (black) whatever colour SWT sets. The Windows 11 dark style draws both light;
		// the Windows 10 one only check boxes. Otherwise the style is switched off for
		// them, so they draw their text in the light colour SWT sets.
		boolean darkButtons = hasLightText("DarkMode_DarkTheme::Button", BP_CHECKBOX) //$NON-NLS-1$
				&& hasLightText("DarkMode_DarkTheme::Button", BP_RADIOBUTTON); //$NON-NLS-1$
		checkStyle = darkButtons ? WIN11 : hasLightText("DarkMode_Explorer::Button", BP_CHECKBOX) ? EXPLORER : CLASSIC; //$NON-NLS-1$
		radioStyle = darkButtons ? WIN11 : hasLightText("DarkMode_Explorer::Button", BP_RADIOBUTTON) ? EXPLORER : CLASSIC; //$NON-NLS-1$
		// Push buttons are readable when light, so they only change where a dark style
		// with light text exists (no classic fallback: a classic button is grey and flat).
		pushStyle = hasLightText("DarkMode_DarkTheme::Button", BP_PUSHBUTTON) ? WIN11 //$NON-NLS-1$
				: hasLightText("DarkMode_Explorer::Button", BP_PUSHBUTTON) ? EXPLORER : null; //$NON-NLS-1$
		// Group box title: black in the normal and the Explorer style whatever colour SWT sets;
		// the Windows 11 dark style draws it white with a dark grey frame (82,82,82). Without
		// such a style the group is drawn classic, in the light text colour SWT sets.
		groupStyle = hasLightText("DarkMode_DarkTheme::Button", BP_GROUPBOX) ? WIN11 //$NON-NLS-1$
				: hasLightText("DarkMode_Explorer::Button", BP_GROUPBOX) ? EXPLORER : CLASSIC; //$NON-NLS-1$
		final Color c = new Color(display, 160, 160, 160); // 4.5:1 on the field colour 56
		hint = c;
		display.disposeExec(new Runnable() {
			public void run() {
				c.dispose();
				if (arrowTheme > 0) {
					OS.CloseThemeData(arrowTheme);
				}
				arrowTheme = -1;
			}
		});
	}

	/**
	 * Arrow button (e.g. the drop-down button of a CCombo, the combo box JFace uses to edit
	 * table cells): SWT draws it in the light scroll bar style of the whole program whatever
	 * the button's style, so after each paint it is drawn again with the arrow button of the
	 * dark scroll bars (normal, pressed or disabled, as SWT does).
	 */
	void applyArrow(Button b) {
		if (b.getData(ARROW_MARK) != null) {
			return;
		}
		b.setData(ARROW_MARK, Boolean.TRUE);
		b.addListener(SWT.Paint, arrowPainter);
		b.redraw();
	}

	private final Listener arrowPainter = new Listener() {
		public void handleEvent(Event e) {
			try {
				Button b = (Button) e.widget;
				if (arrowTheme == 0) {
					arrowTheme = OS.OpenThemeData(b.handle, "DarkMode_Explorer::ScrollBar\0".toCharArray()); //$NON-NLS-1$
					if (arrowTheme == 0) {
						arrowTheme = -1;
					}
				}
				if (arrowTheme <= 0) {
					return;
				}
				int direction = b.getAlignment();
				int state = direction == SWT.UP ? ABS_UPNORMAL : direction == SWT.LEFT ? ABS_LEFTNORMAL
						: direction == SWT.RIGHT ? ABS_RIGHTNORMAL : ABS_DOWNNORMAL;
				if (!b.getEnabled()) {
					state += ABS_DISABLED;
				} else if ((OS.SendMessage(b.handle, BM_GETSTATE, 0, 0) & BST_PUSHED) != 0) {
					state += ABS_PRESSED;
				}
				RECT r = new RECT();
				OS.GetClientRect(b.handle, r);
				if (r.right <= r.left || r.bottom <= r.top) {
					return;
				}
				OS.DrawThemeBackground(arrowTheme, e.gc.handle, SBP_ARROWBTN, state, r, null);
			} catch (Throwable t) {
				// an arrow problem must never break painting
			}
		}
	};

	/** Text box or text area (not a read-only borderless "label" text). */
	void applyText(Text t) {
		int style = t.getStyle();
		if ((style & (SWT.V_SCROLL | SWT.H_SCROLL)) != 0) {
			setTheme(t.handle, !darkScrollbars ? FIELD : win11 ? WIN11 : EXPLORER);
			return;
		}
		setTheme(t.handle, FIELD);
		if ((style & SWT.SINGLE) != 0 && (style & (SWT.CENTER | SWT.RIGHT | SWT.RIGHT_TO_LEFT)) == 0
				&& ((style & SWT.SEARCH) != 0 || t.getMessage().length() > 0) && t.getData(HINT_MARK) == null) {
			t.setData(HINT_MARK, Boolean.TRUE);
			t.addListener(SWT.Paint, hintPainter);
			t.redraw();
		}
	}

	/**
	 * Combo box. Skin events come just before the first layout, while the combo box
	 * is still 0 pixels wide. Restyling an editable one then lays out its text field
	 * again at that width, which scrolls the text: after the layout its first
	 * characters stay hidden ("ditable combo"). So an editable combo box that is
	 * still 0 wide gets the style once it has its real width.
	 */
	void applyCombo(Combo c) {
		if ((c.getStyle() & SWT.READ_ONLY) != 0 || c.getSize().x > 0) {
			setTheme(c.handle, FIELD);
		} else if (c.getData(COMBO_MARK) == null) {
			c.setData(COMBO_MARK, Boolean.TRUE);
			c.addListener(SWT.Resize, deferredCombo);
		}
	}

	private final Listener deferredCombo = new Listener() {
		public void handleEvent(Event e) {
			try {
				Combo c = (Combo) e.widget;
				if (c.isDisposed() || c.getSize().x <= 0) {
					return;
				}
				c.removeListener(SWT.Resize, this);
				c.setData(COMBO_MARK, null);
				setTheme(c.handle, FIELD);
			} catch (Throwable t) {
				// a style problem must never break layout
			}
		}
	};

	/** Check box or radio button. */
	void applyChoice(Button b) {
		int style = b.getStyle();
		if ((style & SWT.CHECK) != 0) {
			setTheme(b.handle, checkStyle, checkStyle == CLASSIC);
		} else if ((style & SWT.RADIO) != 0) {
			setTheme(b.handle, radioStyle, radioStyle == CLASSIC);
		}
	}

	/**
	 * Push or toggle button: the dark button style (dark face, light text). Returns false
	 * when this Windows has no such style; the button then stays as it is.
	 */
	boolean applyPush(Button b) {
		if (pushStyle == null) {
			return false;
		}
		setTheme(b.handle, pushStyle);
		return true;
	}

	/**
	 * Group box (a frame with a title around other controls): the style that draws its title
	 * light, while its background is dark. An owner may paint the group light later (a white
	 * form): it then gets the normal style back, with its dark title, so the group is looked
	 * at again after each paint (once installed).
	 */
	void applyGroup(Group g) {
		if (g.getData(GROUP_MARK) != null) {
			return;
		}
		g.setData(GROUP_MARK, Boolean.FALSE);
		updateGroup(g);
		g.addListener(SWT.Paint, groupCheck);
	}

	private final Listener groupCheck = new Listener() {
		public void handleEvent(Event e) {
			try {
				Group g = (Group) e.widget;
				if (!g.isDisposed()) {
					updateGroup(g);
				}
			} catch (Throwable t) {
				// a style problem must never break painting
			}
		}
	};

	/** Dark style while the group is dark, the normal style while it is light (only on a change). */
	private void updateGroup(Group g) {
		RGB bg = g.getBackground().getRGB();
		boolean dark = (bg.red * 299 + bg.green * 587 + bg.blue * 114) / 1000 < 128;
		if (Boolean.valueOf(dark).equals(g.getData(GROUP_MARK))) {
			return;
		}
		g.setData(GROUP_MARK, Boolean.valueOf(dark));
		if (dark) {
			setTheme(g.handle, groupStyle, groupStyle == CLASSIC);
		} else {
			OS.SetWindowTheme(g.handle, null, null); // the normal style of the program
			OS.RedrawWindow(g.handle, null, 0, OS.RDW_ERASE | OS.RDW_FRAME | OS.RDW_INVALIDATE | OS.RDW_ALLCHILDREN);
		}
	}

	/** Slider: it is a scroll bar control, so it takes the dark scroll bar style. */
	void applySlider(Slider s) {
		setTheme(s.handle, EXPLORER);
	}

	/** Spinner: its number field and arrow buttons are child windows of its own. */
	void applySpinner(Spinner s) {
		char[] name = new char[32];
		for (int h = OS.GetWindow(s.handle, OS.GW_CHILD); h != 0; h = OS.GetWindow(h, OS.GW_HWNDNEXT)) {
			int n = OS.GetClassNameW(h, name, name.length);
			String cls = n > 0 ? new String(name, 0, n) : ""; //$NON-NLS-1$
			if ("Edit".equalsIgnoreCase(cls)) { //$NON-NLS-1$
				setTheme(h, FIELD);
			} else if ("msctls_updown32".equalsIgnoreCase(cls)) { //$NON-NLS-1$
				setTheme(h, EXPLORER);
			}
		}
	}

	/**
	 * Paints the hint text again, readable, while Windows shows it: the box is empty,
	 * enabled and does not have the focus. Windows draws it at the top left of the
	 * box's formatting rectangle, so the same place is used.
	 */
	private final Listener hintPainter = new Listener() {
		public void handleEvent(Event e) {
			try {
				Text t = (Text) e.widget;
				String message = t.getMessage();
				if (message == null || message.length() == 0 || t.getCharCount() > 0
						|| t.isFocusControl() || !t.isEnabled()) {
					return;
				}
				RECT r = new RECT();
				OS.SendMessage(t.handle, EM_GETRECT, 0, r);
				int w = r.right - r.left, h = r.bottom - r.top;
				if (w <= 0 || h <= 0) {
					return;
				}
				e.gc.setClipping(r.left, r.top, w, h);
				e.gc.setBackground(t.getBackground());
				e.gc.fillRectangle(r.left, r.top, w, h);
				e.gc.setForeground(hint);
				e.gc.drawString(message, r.left, r.top, true);
			} catch (Throwable x) {
				// a hint problem must never break painting
			}
		}
	};

	private static void setTheme(int hwnd, char[] style) {
		setTheme(hwnd, style, false);
	}

	/** off: switch the visual style off (both names empty) instead of choosing one. */
	private static void setTheme(int hwnd, char[] style, boolean off) {
		if (hwnd == 0) {
			return;
		}
		OS.SetWindowTheme(hwnd, style, off ? CLASSIC : null);
		OS.RedrawWindow(hwnd, null, 0, OS.RDW_ERASE | OS.RDW_FRAME | OS.RDW_INVALIDATE | OS.RDW_ALLCHILDREN);
	}

	/** True when the style defines a light text colour for the part (normal state). */
	private static boolean hasLightText(String classList, int part) {
		int theme = OS.OpenThemeData(0, (classList + "\0").toCharArray()); //$NON-NLS-1$
		if (theme == 0) {
			return false;
		}
		try {
			int[] color = new int[1];
			if (OS.GetThemeColor(theme, part, 1, TMT_TEXTCOLOR, color) != 0) {
				return false; // not defined: Windows draws the text black
			}
			int c = color[0]; // COLORREF 0x00BBGGRR
			return ((c & 0xFF) * 299 + ((c >> 8) & 0xFF) * 587 + ((c >> 16) & 0xFF) * 114) / 1000 >= 128;
		} finally {
			OS.CloseThemeData(theme);
		}
	}

	/**
	 * True when this Windows has the Windows 11 dark style for text boxes and its
	 * dark scroll bars. Windows without it falls back to the light style, whose hint
	 * text is dark grey and whose scroll bar track is light, which is what is checked.
	 */
	private static boolean hasWin11Style(Display display) {
		int theme = OS.OpenThemeData(0, "DarkMode_DarkTheme::Edit\0".toCharArray()); //$NON-NLS-1$
		if (theme == 0) {
			return false;
		}
		try {
			int[] color = new int[1];
			if (OS.GetThemeColor(theme, EP_EDITTEXT, ETS_CUEBANNER, TMT_TEXTCOLOR, color) != 0) {
				return false;
			}
			int c = color[0]; // COLORREF 0x00BBGGRR
			if (((c & 0xFF) * 299 + ((c >> 8) & 0xFF) * 587 + ((c >> 16) & 0xFF) * 114) / 1000 < 128) {
				return false;
			}
		} finally {
			OS.CloseThemeData(theme);
		}
		theme = OS.OpenThemeData(0, "DarkMode_DarkTheme::ScrollBar\0".toCharArray()); //$NON-NLS-1$
		if (theme == 0) {
			return false;
		}
		Image image = new Image(display, 17, 40);
		try {
			GC gc = new GC(image);
			try {
				gc.setBackground(display.getSystemColor(SWT.COLOR_WHITE));
				gc.fillRectangle(0, 0, 17, 40);
				RECT r = new RECT();
				OS.SetRect(r, 0, 0, 17, 40);
				OS.DrawThemeBackground(theme, gc.handle, SBP_LOWERTRACKVERT, 1, r, null);
			} finally {
				gc.dispose();
			}
			ImageData data = image.getImageData();
			RGB p = data.palette.getRGB(data.getPixel(8, 20));
			return (p.red * 299 + p.green * 587 + p.blue * 114) / 1000 < 100;
		} finally {
			image.dispose();
			OS.CloseThemeData(theme);
		}
	}
}
