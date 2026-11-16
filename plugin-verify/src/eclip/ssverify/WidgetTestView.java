package eclip.ssverify;

import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.DateTime;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Scale;
import org.eclipse.swt.widgets.Slider;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeColumn;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.part.ViewPart;

/**
 * TEST ONLY (never shipped). Native widgets of this change: a table and trees with
 * column titles and grid lines (one tree bordered, one getting its columns only after
 * it is shown), date / time fields, a calendar, a scale, a slider, push and toggle
 * buttons and a bordered search-box panel.
 */
public class WidgetTestView extends ViewPart {

	public void createPartControl(Composite parent) {
		Composite root = new Composite(parent, SWT.NONE);
		root.setLayout(new GridLayout(2, false));

		final Table table = new Table(root, SWT.BORDER | SWT.FULL_SELECTION | SWT.MULTI);
		tag(table, "table-header"); //$NON-NLS-1$
		table.setHeaderVisible(true);
		table.setLinesVisible(true);
		String[] cols = { "Description", "Resource", "Path" }; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
		for (int i = 0; i < cols.length; i++) {
			TableColumn c = new TableColumn(table, SWT.LEFT);
			c.setText(cols[i]);
			c.setWidth(i == 0 ? 150 : 80);
		}
		table.setSortColumn(table.getColumn(0));
		table.setSortDirection(SWT.UP);
		for (int r = 0; r < 4; r++) {
			new TableItem(table, SWT.NONE).setText(new String[] { "table row " + r, "res" + r, "/p" + r }); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
		}
		span(table, 2, 110);

		Tree tree = new Tree(root, SWT.BORDER | SWT.FULL_SELECTION);
		tag(tree, "tree-columns"); //$NON-NLS-1$
		tree.setHeaderVisible(true);
		tree.setLinesVisible(true);
		for (int i = 0; i < cols.length; i++) {
			TreeColumn c = new TreeColumn(tree, SWT.LEFT);
			c.setText(cols[i]);
			c.setWidth(i == 0 ? 150 : 80);
		}
		TreeItem cat = new TreeItem(tree, SWT.NONE);
		cat.setText(new String[] { "Errors (2 items)", "", "" }); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
		for (int r = 0; r < 2; r++) {
			new TreeItem(cat, SWT.NONE).setText(new String[] { "tree row " + r, "res" + r, "/p" + r }); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
		}
		cat.setExpanded(true);
		span(tree, 2, 100);

		// columns added after the tree was shown (its header and extra parent window come late)
		final Tree late = new Tree(root, SWT.FULL_SELECTION);
		tag(late, "tree-late"); //$NON-NLS-1$
		span(late, 2, 80);
		final Display display = parent.getDisplay();
		display.timerExec(2500, new Runnable() {
			public void run() {
				if (late.isDisposed()) {
					return;
				}
				late.setHeaderVisible(true);
				late.setLinesVisible(true);
				String[] names = { "Late column", "Second" }; //$NON-NLS-1$ //$NON-NLS-2$
				for (int i = 0; i < names.length; i++) {
					TreeColumn c = new TreeColumn(late, SWT.LEFT);
					c.setText(names[i]);
					c.setWidth(i == 0 ? 150 : 100);
				}
				new TreeItem(late, SWT.NONE).setText(new String[] { "late row 0", "x" }); //$NON-NLS-1$ //$NON-NLS-2$
				new TreeItem(late, SWT.NONE).setText(new String[] { "late row 1", "y" }); //$NON-NLS-1$ //$NON-NLS-2$
			}
		});

		label(root, "Date (drop-down):"); //$NON-NLS-1$
		tag(new DateTime(root, SWT.DATE | SWT.DROP_DOWN | SWT.BORDER), "date-dropdown"); //$NON-NLS-1$
		label(root, "Time:"); //$NON-NLS-1$
		tag(new DateTime(root, SWT.TIME | SWT.BORDER), "time"); //$NON-NLS-1$
		label(root, "Date (arrows):"); //$NON-NLS-1$
		tag(new DateTime(root, SWT.DATE | SWT.MEDIUM | SWT.BORDER), "date-medium"); //$NON-NLS-1$
		label(root, "Calendar:"); //$NON-NLS-1$
		tag(new DateTime(root, SWT.CALENDAR | SWT.BORDER), "calendar"); //$NON-NLS-1$

		label(root, "Scale:"); //$NON-NLS-1$
		Scale scale = new Scale(root, SWT.HORIZONTAL);
		scale.setMaximum(10);
		scale.setSelection(3);
		tag(scale, "scale"); //$NON-NLS-1$
		scale.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		label(root, "Slider:"); //$NON-NLS-1$
		Slider slider = new Slider(root, SWT.HORIZONTAL);
		tag(slider, "slider"); //$NON-NLS-1$
		slider.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		label(root, "Buttons:"); //$NON-NLS-1$
		Composite buttons = new Composite(root, SWT.NONE);
		buttons.setLayout(new GridLayout(3, false));
		Button push = new Button(buttons, SWT.PUSH);
		push.setText("Browse..."); //$NON-NLS-1$
		tag(push, "push-browse"); //$NON-NLS-1$
		Button toggle = new Button(buttons, SWT.TOGGLE);
		toggle.setText("Toggle"); //$NON-NLS-1$
		toggle.setSelection(true);
		tag(toggle, "toggle"); //$NON-NLS-1$
		Button off = new Button(buttons, SWT.PUSH);
		off.setText("Disabled"); //$NON-NLS-1$
		off.setEnabled(false);
		tag(off, "push-disabled"); //$NON-NLS-1$

		label(root, "Search panel:"); //$NON-NLS-1$
		Composite search = new Composite(root, SWT.BORDER);
		search.setLayout(new FillLayout());
		tag(search, "search-panel"); //$NON-NLS-1$
		Text inner = new Text(search, SWT.NONE);
		inner.setText("bordered panel with a text"); //$NON-NLS-1$
		tag(inner, "search-panel-text"); //$NON-NLS-1$
		search.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
	}

	private static void label(Composite parent, String text) {
		Label l = new Label(parent, SWT.NONE);
		l.setText(text);
	}

	private static void span(Control c, int columns, int height) {
		GridData g = new GridData(SWT.FILL, SWT.FILL, true, false, columns, 1);
		g.heightHint = height;
		c.setLayoutData(g);
	}

	private static void tag(Control c, String name) {
		c.setData("eclip.test.view", name); //$NON-NLS-1$
	}

	public void setFocus() {
	}
}
