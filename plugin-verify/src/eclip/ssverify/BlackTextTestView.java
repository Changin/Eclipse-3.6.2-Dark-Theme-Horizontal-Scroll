package eclip.ssverify;

import java.util.ArrayList;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CLabel;
import org.eclipse.swt.custom.LineStyleEvent;
import org.eclipse.swt.custom.LineStyleListener;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;
import org.eclipse.ui.part.ViewPart;

/**
 * TEST ONLY (never shipped). Text that its owner draws black on the dark panels, the way a
 * framework view might:
 * <ul>
 * <li>"SQL 문장정보": the SQL of a statement in a text area with style ranges (keywords blue, the
 * rest black), in one with its own background (the editor colour) and black text, in one that
 * colours its lines with a LineStyleListener, in a read-only text field and a label that the
 * owner sets black again when it shows a statement;</li>
 * <li>"단위테스트": a form wrapped in group boxes with titles, a CLabel that is set to the
 * system text colour again on every change (as the editor status fields are) and a tool bar
 * with text buttons.</li>
 * </ul>
 * The owner fills / colours them 3 s and 9 s after the view was made (after the theme).
 */
public class BlackTextTestView extends ViewPart {

	public static final String ID = "eclip.ssverify.blackTextView"; //$NON-NLS-1$

	static final String SQL = "SELECT USER_ID, USER_NM, DEPT_CD\n  FROM TB_USER\n WHERE USE_YN = 'Y'\n" //$NON-NLS-1$
			+ "   AND DEPT_CD = #deptCd#\n ORDER BY USER_NM"; //$NON-NLS-1$
	private static final String[] KEYWORDS = { "SELECT", "FROM", "WHERE", "AND", "ORDER", "BY" }; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$

	private Composite top;
	private StyledText styled, own, lines;
	private Text plain;
	private Label note;
	private CLabel status;
	private Combo condition;
	private org.eclipse.swt.widgets.List history;
	private Group white;
	private Label whiteLabel;
	private int updates;

	public void createPartControl(Composite parent) {
		final Display d = parent.getDisplay();
		top = new Composite(parent, SWT.NONE);
		top.setLayout(new GridLayout(1, false));

		Group sql = group(top, "SQL 문장정보", "group-sql"); //$NON-NLS-1$ //$NON-NLS-2$
		label(sql, "문장 ID:"); //$NON-NLS-1$
		Text id = new Text(sql, SWT.BORDER | SWT.READ_ONLY);
		id.setText("selectUserList"); //$NON-NLS-1$
		id.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		styled = area(sql, "sql-styled"); //$NON-NLS-1$
		own = area(sql, "sql-own"); //$NON-NLS-1$
		own.setBackground(new Color(d, 43, 43, 43)); // the editor background, chosen by the owner
		own.setForeground(d.getSystemColor(SWT.COLOR_BLACK));
		lines = area(sql, "sql-lines"); //$NON-NLS-1$
		final Color black = d.getSystemColor(SWT.COLOR_BLACK);
		final Color blue = d.getSystemColor(SWT.COLOR_BLUE);
		final Color red = d.getSystemColor(SWT.COLOR_DARK_RED);
		lines.addLineStyleListener(new LineStyleListener() {
			public void lineGetStyle(LineStyleEvent e) {
				e.styles = sqlRanges(e.lineText, e.lineOffset, black, blue, red);
			}
		});
		label(sql, "쿼리 (텍스트):"); //$NON-NLS-1$
		plain = new Text(sql, SWT.BORDER | SWT.MULTI | SWT.READ_ONLY | SWT.WRAP);
		GridData pd = new GridData(SWT.FILL, SWT.FILL, true, false);
		pd.heightHint = 80;
		plain.setLayoutData(pd);
		tag(plain, "sql-text"); //$NON-NLS-1$
		note = new Label(sql, SWT.NONE);
		note.setText("파라미터: deptCd (String)"); //$NON-NLS-1$
		GridData nd = new GridData(SWT.FILL, SWT.CENTER, true, false);
		nd.horizontalSpan = 2;
		note.setLayoutData(nd);
		tag(note, "sql-label"); //$NON-NLS-1$

		Group unit = group(top, "단위테스트 입력값", "group-unit"); //$NON-NLS-1$ //$NON-NLS-2$
		label(unit, "서비스 ID:"); //$NON-NLS-1$
		field(unit, "UserService.selectUserList"); //$NON-NLS-1$
		label(unit, "부서 코드:"); //$NON-NLS-1$
		field(unit, "D100"); //$NON-NLS-1$
		label(unit, "조회 구분:"); //$NON-NLS-1$
		Combo kind = new Combo(unit, SWT.READ_ONLY);
		kind.setItems(new String[] { "전체", "사용" }); //$NON-NLS-1$ //$NON-NLS-2$
		kind.select(0);
		label(unit, "조건식:"); //$NON-NLS-1$
		condition = new Combo(unit, SWT.DROP_DOWN);
		condition.setItems(new String[] { "USE_YN = 'Y'", "DEPT_CD = 'D100'" }); //$NON-NLS-1$ //$NON-NLS-2$
		condition.setText("USE_YN = 'Y'"); //$NON-NLS-1$
		condition.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		tag(condition, "combo-edit"); //$NON-NLS-1$
		label(unit, "이력:"); //$NON-NLS-1$
		history = new org.eclipse.swt.widgets.List(unit, SWT.BORDER | SWT.SINGLE);
		history.setItems(new String[] { "2026-11-12 selectUserList OK", "2026-11-13 selectUserList OK" }); //$NON-NLS-1$ //$NON-NLS-2$
		GridData hd = new GridData(SWT.FILL, SWT.CENTER, true, false);
		hd.heightHint = 36;
		history.setLayoutData(hd);
		tag(history, "list-history"); //$NON-NLS-1$
		Button check = new Button(unit, SWT.CHECK);
		check.setText("트랜잭션 롤백"); //$NON-NLS-1$
		check.setSelection(true);
		Button run = new Button(unit, SWT.PUSH);
		run.setText("실행"); //$NON-NLS-1$
		Group result = group(unit, "결과", "group-result"); //$NON-NLS-1$ //$NON-NLS-2$
		((GridData) result.getLayoutData()).horizontalSpan = 2;
		status = new CLabel(result, SWT.SHADOW_NONE);
		status.setText("Writable   Smart Insert   433 : 1"); //$NON-NLS-1$
		GridData sd = new GridData(SWT.FILL, SWT.CENTER, true, false);
		sd.horizontalSpan = 2;
		status.setLayoutData(sd);
		tag(status, "clabel-status"); //$NON-NLS-1$
		ToolBar bar = new ToolBar(result, SWT.FLAT | SWT.RIGHT);
		GridData bd = new GridData(SWT.FILL, SWT.CENTER, true, false);
		bd.horizontalSpan = 2;
		bar.setLayoutData(bd);
		item(bar, SWT.PUSH, "실행", true, false); //$NON-NLS-1$
		item(bar, SWT.CHECK, "결과 고정", true, true); //$NON-NLS-1$
		item(bar, SWT.PUSH, "닫기", false, false); //$NON-NLS-1$
		item(bar, SWT.PUSH, "Debug", true, false); //$NON-NLS-1$
		tag(bar, "toolbar-text"); //$NON-NLS-1$

		// a group its owner paints white later (a framework's white form): its title must stay dark
		white = group(top, "흰 배경 그룹", "group-white"); //$NON-NLS-1$ //$NON-NLS-2$
		whiteLabel = new Label(white, SWT.NONE);
		whiteLabel.setText("흰 바탕 위 검정 글씨"); //$NON-NLS-1$

		Runnable update = new Runnable() {
			public void run() {
				try {
					fill(black, blue, red);
				} catch (Throwable t) {
					// test helper only
				}
			}
		};
		d.timerExec(3000, update);
		d.timerExec(9000, update);
	}

	/** What a framework does when it shows a statement: text, style ranges and its text colours. */
	private void fill(Color black, Color blue, Color red) {
		if (top.isDisposed()) {
			return;
		}
		updates++;
		Display d = top.getDisplay();
		styled.setText(SQL);
		styled.setStyleRanges(sqlRanges(SQL, 0, black, blue, red));
		own.setText(SQL);
		own.setForeground(black);
		lines.setText(SQL);
		plain.setText(SQL);
		plain.setForeground(black);
		note.setForeground(black);
		condition.setForeground(black);
		history.setForeground(black);
		// as the text editor's status fields do on every change
		status.setForeground(d.getSystemColor(SWT.COLOR_WIDGET_FOREGROUND));
		status.setText("Writable   Smart Insert   433 : " + updates); //$NON-NLS-1$
		white.setBackground(d.getSystemColor(SWT.COLOR_WHITE));
		whiteLabel.setBackground(d.getSystemColor(SWT.COLOR_WHITE));
		whiteLabel.setForeground(black);
	}

	/** Keywords blue (bold), the quoted value dark red, the rest black, for a text starting at offset. */
	static StyleRange[] sqlRanges(String s, int offset, Color black, Color blue, Color red) {
		ArrayList l = new ArrayList();
		int i = 0;
		while (i < s.length()) {
			char ch = s.charAt(i);
			int j;
			if (Character.isLetter(ch)) {
				j = i;
				while (j < s.length() && (Character.isLetterOrDigit(s.charAt(j)) || s.charAt(j) == '_')) {
					j++;
				}
				String w = s.substring(i, j);
				boolean kw = false;
				for (int k = 0; k < KEYWORDS.length; k++) {
					kw |= KEYWORDS[k].equals(w);
				}
				StyleRange r = new StyleRange(offset + i, j - i, kw ? blue : black, null);
				if (kw) {
					r.fontStyle = SWT.BOLD;
				}
				l.add(r);
			} else if (ch == '\'') {
				j = s.indexOf('\'', i + 1);
				j = j < 0 ? s.length() : j + 1;
				l.add(new StyleRange(offset + i, j - i, red, null));
			} else {
				j = i + 1;
				if (!Character.isWhitespace(ch)) {
					l.add(new StyleRange(offset + i, 1, black, null));
				}
			}
			i = j;
		}
		return (StyleRange[]) l.toArray(new StyleRange[l.size()]);
	}

	private static Group group(Composite parent, String title, String tag) {
		Group g = new Group(parent, SWT.NONE);
		g.setText(title);
		g.setLayout(new GridLayout(2, false));
		g.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, false));
		tag(g, tag);
		return g;
	}

	private static StyledText area(Composite parent, String tag) {
		StyledText t = new StyledText(parent, SWT.BORDER | SWT.MULTI | SWT.READ_ONLY | SWT.V_SCROLL);
		t.setText(SQL);
		GridData gd = new GridData(SWT.FILL, SWT.FILL, true, false);
		gd.horizontalSpan = 2;
		gd.heightHint = 80;
		t.setLayoutData(gd);
		tag(t, tag);
		return t;
	}

	private static void label(Composite parent, String text) {
		new Label(parent, SWT.NONE).setText(text);
	}

	private static void field(Composite parent, String text) {
		Text t = new Text(parent, SWT.BORDER);
		t.setText(text);
		t.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
	}

	private static void item(ToolBar bar, int style, String text, boolean enabled, boolean selected) {
		ToolItem it = new ToolItem(bar, style);
		it.setText(text);
		it.setEnabled(enabled);
		if (selected) {
			it.setSelection(true);
		}
	}

	private static void tag(Control c, String name) {
		c.setData("eclip.test.view", name); //$NON-NLS-1$
	}

	public void setFocus() {
		if (top != null && !top.isDisposed()) {
			top.setFocus();
		}
	}
}
