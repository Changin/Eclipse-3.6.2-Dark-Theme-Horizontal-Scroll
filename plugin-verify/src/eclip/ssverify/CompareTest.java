package eclip.ssverify;

import java.io.ByteArrayInputStream;
import java.io.FileWriter;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.UnsupportedEncodingException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import org.eclipse.compare.CompareConfiguration;
import org.eclipse.compare.CompareEditorInput;
import org.eclipse.compare.CompareUI;
import org.eclipse.compare.IEncodedStreamContentAccessor;
import org.eclipse.compare.ITypedElement;
import org.eclipse.compare.structuremergeviewer.DiffNode;
import org.eclipse.compare.structuremergeviewer.Differencer;
import org.eclipse.compare.structuremergeviewer.ICompareInput;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.jface.resource.ColorRegistry;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.themes.ITheme;

/**
 * TEST ONLY (never shipped). -Declip.comparetest=&lt;file&gt; opens a "Text Compare" editor on
 * two in-memory texts, maximizes it and appends to &lt;file&gt; the change colours the
 * TextMergeViewer computed and where its parts are on screen (for pixel measurement).
 * -Declip.compare3=true: a three-way compare instead (base + local + remote, local editable and
 * "left is local" like a team synchronize), so outgoing, incoming and conflicting changes all show.
 */
final class CompareTest {

	private CompareTest() {
	}

	static void open(final Display d, final IWorkbenchPage page, final String dumpPath, boolean threeWay) {
		final Input input = new Input(threeWay);
		// -Declip.compareadd=true : one side missing, like the compare of an added file
		input.added = "true".equals(System.getProperty("eclip.compareadd")); //$NON-NLS-1$
		CompareUI.openCompareEditorOnPage(input, page);
		d.timerExec(3000, new Runnable() {
			public void run() {
				try {
					IEditorPart ed = page.findEditor(input);
					if (ed != null) {
						page.activate(ed);
						page.setPartState(page.getReference(ed), IWorkbenchPage.STATE_MAXIMIZED);
					}
				} catch (Throwable t) {
					// test helper only
				}
			}
		});
		final Shell shell = page.getWorkbenchWindow().getShell();
		int[] delays = { 15000, 40000 };
		for (int i = 0; i < delays.length; i++) {
			final String label = "t+" + (4 + delays[i] / 1000) + "s"; //$NON-NLS-1$ //$NON-NLS-2$
			d.timerExec(delays[i], new Runnable() {
				public void run() {
					dump(input, shell, dumpPath, label);
				}
			});
		}
	}

	// ------------------------------------------------------------------ texts

	private static final String[] FILLER = new String[56];
	static {
		for (int i = 0; i < FILLER.length; i++) {
			FILLER[i] = "-- unchanged line " + (i + 1); //$NON-NLS-1$
		}
	}

	private static String join(String[] head, String[] tail) {
		StringBuffer sb = new StringBuffer();
		for (int i = 0; i < head.length; i++) {
			sb.append(head[i]).append('\n');
		}
		for (int i = 0; i < FILLER.length; i++) {
			sb.append(FILLER[i]).append('\n');
		}
		for (int i = 0; i < tail.length; i++) {
			sb.append(tail[i]).append('\n');
		}
		return sb.toString();
	}

	/** Two-way: changed lines, a line only on the right (deletion), a line only on the left (addition), 1 line vs 2 lines, a change below the fold. */
	static final String LEFT2 = join(new String[] {
			"-- eclip compare test: left.sql", //$NON-NLS-1$
			"select emp_no, emp_name", //$NON-NLS-1$
			"  from emp", //$NON-NLS-1$
			" where dept_no = 10", //$NON-NLS-1$
			"   and status = 'A'", //$NON-NLS-1$
			" order by emp_no;", //$NON-NLS-1$
			"", //$NON-NLS-1$
			"select count(*) from dept;", //$NON-NLS-1$
			"grant select on emp to app_user;", //$NON-NLS-1$ (only left: an addition)
			"select max(sal) from emp;", //$NON-NLS-1$
			"delete from tmp_emp where id = 1;", //$NON-NLS-1$
			"commit;", //$NON-NLS-1$
	}, new String[] {
			"update emp set sal = sal * 1.05 where grade = 'B';", //$NON-NLS-1$
			"-- end of file", //$NON-NLS-1$
	});

	static final String RIGHT2 = join(new String[] {
			"-- eclip compare test: right.sql", //$NON-NLS-1$
			"select emp_no, emp_name, hire_date", //$NON-NLS-1$
			"  from emp", //$NON-NLS-1$
			" where dept_no = 20", //$NON-NLS-1$
			"   and status = 'A'", //$NON-NLS-1$
			"   and retired = 'N'", //$NON-NLS-1$ (only right: a deletion)
			" order by emp_no;", //$NON-NLS-1$
			"", //$NON-NLS-1$
			"select count(*) from dept;", //$NON-NLS-1$
			"select max(sal) from emp;", //$NON-NLS-1$
			"insert into log_tab values (1, 'compare');", //$NON-NLS-1$
			"insert into log_tab values (2, 'colours');", //$NON-NLS-1$
			"commit;", //$NON-NLS-1$
	}, new String[] {
			"update emp set sal = sal * 1.10 where grade = 'B';", //$NON-NLS-1$
			"-- end of file", //$NON-NLS-1$
	});

	/** Three-way: local-only (outgoing), remote-only (incoming) and both (conflict) changes. */
	static final String BASE3 = join(new String[] {
			"-- eclip 3-way compare test", //$NON-NLS-1$
			"select emp_no, emp_name", //$NON-NLS-1$
			"  from emp", //$NON-NLS-1$
			" where dept_no = 10", //$NON-NLS-1$
			"   and status = 'A'", //$NON-NLS-1$
			" order by emp_no;", //$NON-NLS-1$
			"", //$NON-NLS-1$
			"select count(*) from dept;", //$NON-NLS-1$
			"select max(sal) from emp;", //$NON-NLS-1$
			"commit;", //$NON-NLS-1$
	}, new String[] {
			"update emp set sal = sal * 1.05 where grade = 'B';", //$NON-NLS-1$
			"-- end of file", //$NON-NLS-1$
	});

	static final String LOCAL3 = join(new String[] {
			"-- eclip 3-way compare test", //$NON-NLS-1$
			"select emp_no, emp_name, hire_date", //$NON-NLS-1$
			"  from emp", //$NON-NLS-1$
			" where dept_no = 10", //$NON-NLS-1$
			"   and status = 'A'", //$NON-NLS-1$
			" order by emp_name;", //$NON-NLS-1$
			"", //$NON-NLS-1$
			"select count(*) from dept;", //$NON-NLS-1$
			"select max(sal) from emp;", //$NON-NLS-1$
			"commit;", //$NON-NLS-1$
	}, new String[] {
			"update emp set sal = sal * 1.05 where grade = 'B';", //$NON-NLS-1$
			"-- end of file", //$NON-NLS-1$
	});

	static final String REMOTE3 = join(new String[] {
			"-- eclip 3-way compare test", //$NON-NLS-1$
			"select emp_no, emp_name", //$NON-NLS-1$
			"  from emp", //$NON-NLS-1$
			" where dept_no = 20", //$NON-NLS-1$
			"   and status = 'A'", //$NON-NLS-1$
			" order by hire_date desc;", //$NON-NLS-1$
			"", //$NON-NLS-1$
			"select count(*) from dept;", //$NON-NLS-1$
			"select max(sal) from emp;", //$NON-NLS-1$
			"commit;", //$NON-NLS-1$
	}, new String[] {
			"update emp set sal = sal * 1.10 where grade = 'B';", //$NON-NLS-1$
			"-- end of file", //$NON-NLS-1$
	});

	private static final class Text implements ITypedElement, IEncodedStreamContentAccessor {
		private final String name;
		private final String content;

		Text(String name, String content) {
			this.name = name;
			this.content = content;
		}

		public String getName() {
			return name;
		}

		public Image getImage() {
			return null;
		}

		public String getType() {
			return ITypedElement.TEXT_TYPE; // "txt" -> the plain Text Compare viewer
		}

		public InputStream getContents() {
			try {
				return new ByteArrayInputStream(content.getBytes("UTF-8")); //$NON-NLS-1$
			} catch (UnsupportedEncodingException e) {
				return new ByteArrayInputStream(content.getBytes());
			}
		}

		public String getCharset() {
			return "UTF-8"; //$NON-NLS-1$
		}
	}

	private static final class Input extends CompareEditorInput {
		private final boolean threeWay;
		boolean added;
		Viewer contentViewer;

		Input(boolean threeWay) {
			super(config(threeWay));
			this.threeWay = threeWay;
			setTitle(threeWay ? "Eclip 3-way compare test" : "Eclip compare test"); //$NON-NLS-1$ //$NON-NLS-2$
		}

		private static CompareConfiguration config(boolean threeWay) {
			CompareConfiguration cc = new CompareConfiguration();
			cc.setLeftLabel(threeWay ? "Local: sample.sql" : "left.sql"); //$NON-NLS-1$ //$NON-NLS-2$
			cc.setRightLabel(threeWay ? "Remote: sample.sql" : "right.sql"); //$NON-NLS-1$ //$NON-NLS-2$
			cc.setAncestorLabel("Base: sample.sql"); //$NON-NLS-1$
			cc.setLeftEditable(threeWay);
			cc.setRightEditable(false);
			if (threeWay) {
				cc.setProperty("LEFT_IS_LOCAL", Boolean.TRUE); //$NON-NLS-1$
			}
			return cc;
		}

		protected Object prepareInput(IProgressMonitor monitor) {
			if (added) {
				return new DiffNode(null, Differencer.ADDITION, null, new Text("left", LEFT2), null); //$NON-NLS-1$
			}
			if (threeWay) {
				return new DiffNode(null, Differencer.CONFLICTING | Differencer.CHANGE,
						new Text("base", BASE3), new Text("local", LOCAL3), new Text("remote", REMOTE3)); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
			}
			return new DiffNode(new Text("left", LEFT2), new Text("right", RIGHT2)); //$NON-NLS-1$ //$NON-NLS-2$
		}

		public Viewer findContentViewer(Viewer oldViewer, ICompareInput in, Composite parent) {
			Viewer v = super.findContentViewer(oldViewer, in, parent);
			if (v != null) {
				contentViewer = v;
			}
			return v;
		}
	}

	// ------------------------------------------------------------------ dump

	private static final String[] COLOR_IDS = { "OUTGOING_COLOR", "INCOMING_COLOR", "CONFLICTING_COLOR", "RESOLVED_COLOR" }; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$

	private static final String[] RGB_FIELDS = { "fBackground", "fForeground", //$NON-NLS-1$ //$NON-NLS-2$
			"SELECTED_OUTGOING", "OUTGOING", "OUTGOING_FILL", "OUTGOING_TEXT_FILL", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
			"SELECTED_INCOMING", "INCOMING", "INCOMING_FILL", "INCOMING_TEXT_FILL", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
			"SELECTED_CONFLICT", "CONFLICT", "CONFLICT_FILL", "CONFLICT_TEXT_FILL", "RESOLVED" }; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$

	private static final String[] FLAG_FIELDS = { "fHighlightTokenChanges", "fUseSingleLine", "fLeftIsLocal", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
			"fSynchronizedScrolling", "fIsUsingSystemBackground" }; //$NON-NLS-1$ //$NON-NLS-2$

	private static void dump(Input input, Shell shell, String path, String label) {
		try {
			PrintWriter w = new PrintWriter(new FileWriter(path, true));
			try {
				Rectangle sb = shell.getBounds();
				w.println("=== " + label + " shell=" + sb.x + "," + sb.y + "," + sb.width + "," + sb.height); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
				ITheme theme = PlatformUI.getWorkbench().getThemeManager().getCurrentTheme();
				w.println("THEME " + theme.getId()); //$NON-NLS-1$
				ColorRegistry jface = JFaceResources.getColorRegistry();
				for (int i = 0; i < COLOR_IDS.length; i++) {
					w.println("COLOR " + COLOR_IDS[i] + " jface=" + rgb(jface.getRGB(COLOR_IDS[i])) //$NON-NLS-1$ //$NON-NLS-2$
							+ " theme=" + rgb(theme.getColorRegistry().getRGB(COLOR_IDS[i]))); //$NON-NLS-1$
				}
				Viewer v = input.contentViewer;
				w.println("VIEWER " + (v == null ? "null" : v.getClass().getName()) //$NON-NLS-1$ //$NON-NLS-2$
						+ " title=\"" + (v == null ? "" : invokeString(v, "getTitle")) + "\""); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
				if (v == null) {
					return;
				}
				for (int i = 0; i < RGB_FIELDS.length; i++) {
					Object o = field(v, RGB_FIELDS[i]);
					w.println("FIELD " + RGB_FIELDS[i] + "=" + (o instanceof RGB ? rgb((RGB) o) : String.valueOf(o))); //$NON-NLS-1$ //$NON-NLS-2$
				}
				for (int i = 0; i < FLAG_FIELDS.length; i++) {
					w.println("FLAG " + FLAG_FIELDS[i] + "=" + field(v, FLAG_FIELDS[i])); //$NON-NLS-1$ //$NON-NLS-2$
				}
				text(w, "LEFT", field(v, "fLeft")); //$NON-NLS-1$ //$NON-NLS-2$
				text(w, "RIGHT", field(v, "fRight")); //$NON-NLS-1$ //$NON-NLS-2$
				text(w, "ANCESTOR", field(v, "fAncestor")); //$NON-NLS-1$ //$NON-NLS-2$
				control(w, "CENTER", field(v, "fCenter")); //$NON-NLS-1$ //$NON-NLS-2$
				control(w, "LEFTCANVAS", field(v, "fLeftCanvas")); //$NON-NLS-1$ //$NON-NLS-2$
				control(w, "RIGHTCANVAS", field(v, "fRightCanvas")); //$NON-NLS-1$ //$NON-NLS-2$
				control(w, "BIRDSEYE", field(v, "fBirdsEyeCanvas")); //$NON-NLS-1$ //$NON-NLS-2$
				control(w, "SUMMARY", field(v, "fSummaryHeader")); //$NON-NLS-1$ //$NON-NLS-2$
				control(w, "SCROLL", field(v, "fScrollCanvas")); //$NON-NLS-1$ //$NON-NLS-2$
				control(w, "LEFTLABEL", field(v, "fLeftLabel")); //$NON-NLS-1$ //$NON-NLS-2$
				control(w, "RIGHTLABEL", field(v, "fRightLabel")); //$NON-NLS-1$ //$NON-NLS-2$
				control(w, "COMPOSITE", field(v, "fComposite")); //$NON-NLS-1$ //$NON-NLS-2$
			} finally {
				w.close();
			}
		} catch (Throwable t) {
			// test helper only
		}
	}

	/** A MergeSourceViewer: its text widget, visible lines and the coloured (token) ranges. */
	private static void text(PrintWriter w, String name, Object mergeSourceViewer) {
		if (mergeSourceViewer == null) {
			w.println(name + " null"); //$NON-NLS-1$
			return;
		}
		StyledText st;
		try {
			Method m = mergeSourceViewer.getClass().getMethod("getSourceViewer", new Class[0]); //$NON-NLS-1$
			st = ((ITextViewer) m.invoke(mergeSourceViewer, new Object[0])).getTextWidget();
		} catch (Throwable t) {
			w.println(name + " (no text widget: " + t + ")"); //$NON-NLS-1$ //$NON-NLS-2$
			return;
		}
		if (st == null || st.isDisposed() || !st.isVisible()) {
			w.println(name + " not visible"); //$NON-NLS-1$
			return;
		}
		Point p = st.toDisplay(0, 0);
		Rectangle ca = st.getClientArea();
		w.println(name + " at=" + p.x + "," + p.y + " size=" + ca.width + "x" + ca.height //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
				+ " bg=" + rgb(st.getBackground()) + " fg=" + rgb(st.getForeground()) //$NON-NLS-1$ //$NON-NLS-2$
				+ " lineHeight=" + st.getLineHeight() + " topPixel=" + st.getTopPixel() //$NON-NLS-1$ //$NON-NLS-2$
				+ " lines=" + st.getLineCount() + " lineBg0=" + rgb(st.getLineBackground(0))); //$NON-NLS-1$ //$NON-NLS-2$
		int n = Math.min(st.getLineCount(), 16);
		for (int i = 0; i < n; i++) {
			Point q = st.toDisplay(0, st.getLinePixel(i));
			w.println("  LINE " + i + " y=" + q.y + " \"" + st.getLine(i) + "\""); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
		}
		StyleRange[] ranges = st.getStyleRanges();
		Color own = st.getBackground();
		int shown = 0;
		for (int i = 0; i < ranges.length && shown < 40; i++) {
			StyleRange r = ranges[i];
			if (r.background == null || r.background.equals(own) || r.length <= 0) {
				continue;
			}
			shown++;
			Rectangle b = st.getTextBounds(r.start, r.start + r.length - 1);
			Point q = st.toDisplay(b.x, b.y);
			String txt = st.getTextRange(r.start, r.length).replace('\n', ' ');
			w.println("  RANGE " + r.start + "+" + r.length + " bg=" + rgb(r.background) + " fg=" + rgb(r.foreground) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
					+ " at=" + q.x + "," + q.y + " size=" + b.width + "x" + b.height + " \"" + txt + "\""); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
		}
		w.println("  ranges with own background: " + shown); //$NON-NLS-1$
	}

	private static void control(PrintWriter w, String name, Object o) {
		if (!(o instanceof Control) || ((Control) o).isDisposed()) {
			w.println(name + " " + (o == null ? "null" : o.getClass().getName())); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
			return;
		}
		Control c = (Control) o;
		Point p = c.toDisplay(0, 0);
		Point s = c.getSize();
		w.println(name + " at=" + p.x + "," + p.y + " size=" + s.x + "x" + s.y + " visible=" + c.isVisible() //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
				+ " bg=" + rgb(c.getBackground()) + " fg=" + rgb(c.getForeground())); //$NON-NLS-1$ //$NON-NLS-2$
	}

	private static Object field(Object o, String name) {
		for (Class k = o.getClass(); k != null; k = k.getSuperclass()) {
			try {
				Field f = k.getDeclaredField(name);
				f.setAccessible(true);
				return f.get(o);
			} catch (NoSuchFieldException e) {
				// try the superclass
			} catch (Throwable t) {
				return "(" + t + ")"; //$NON-NLS-1$ //$NON-NLS-2$
			}
		}
		return "(no field)"; //$NON-NLS-1$
	}

	private static String invokeString(Object o, String method) {
		try {
			Object r = o.getClass().getMethod(method, new Class[0]).invoke(o, new Object[0]);
			return String.valueOf(r);
		} catch (Throwable t) {
			return "(" + t + ")"; //$NON-NLS-1$ //$NON-NLS-2$
		}
	}

	private static String rgb(Color c) {
		return c == null ? "null" : rgb(c.getRGB()); //$NON-NLS-1$
	}

	private static String rgb(RGB r) {
		return r == null ? "null" : r.red + "," + r.green + "," + r.blue; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
	}
}
