package eclip.ssverify;

import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider;
import org.eclipse.jface.viewers.IColorProvider;
import org.eclipse.jface.viewers.ILabelProviderListener;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.TextStyle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Spinner;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.ISharedImages;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.dialogs.FilteredTree;
import org.eclipse.ui.dialogs.PatternFilter;
import org.eclipse.ui.part.ViewPart;

/**
 * TEST ONLY (never shipped). Tables with coloured rows (plain SWT and a JFace table
 * with an IColorProvider and a styled label) and the usual input fields: text boxes
 * (bordered, search, read-only, multi-line), combo boxes (editable, read-only), a
 * spinner and a real workbench filter box (FilteredTree, new look).
 */
public class InputTestView extends ViewPart {

	private Color blue, navy, black, light;

	public void createPartControl(Composite parent) {
		blue = new Color(parent.getDisplay(), 0, 0, 255);
		navy = new Color(parent.getDisplay(), 0, 0, 128);
		black = new Color(parent.getDisplay(), 0, 0, 0);
		light = new Color(parent.getDisplay(), 120, 200, 255);
		Image file = PlatformUI.getWorkbench().getSharedImages().getImage(ISharedImages.IMG_OBJ_FILE);

		Composite root = new Composite(parent, SWT.NONE);
		root.setLayout(new GridLayout(1, false));

		Table raw = new Table(root, SWT.SINGLE | SWT.BORDER | SWT.V_SCROLL);
		tag(raw, "table-raw"); //$NON-NLS-1$
		raw.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
		row(raw, "table item-level Blue", file, blue, -1); //$NON-NLS-1$
		row(raw, "table cell-level Navy", file, null, 0).setForeground(0, navy); //$NON-NLS-1$
		row(raw, "table Black", file, black, -1); //$NON-NLS-1$
		row(raw, "table LightBlue (readable)", file, light, -1); //$NON-NLS-1$
		row(raw, "table Normal", file, null, -1); //$NON-NLS-1$

		TableViewer v = new TableViewer(root, SWT.SINGLE | SWT.BORDER | SWT.V_SCROLL);
		tag(v.getTable(), "table-jface"); //$NON-NLS-1$
		v.getTable().setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
		v.setContentProvider(new ArrayContentProvider());
		v.setLabelProvider(new DelegatingStyledCellLabelProvider(new Labels(file)));
		v.setInput(new String[] { "styled", "provider", "plain" }); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$

		Text bordered = new Text(root, SWT.SINGLE | SWT.BORDER);
		bordered.setText("bordered text box"); //$NON-NLS-1$
		field(bordered, "text-border"); //$NON-NLS-1$
		Text search = new Text(root, SWT.SINGLE | SWT.BORDER | SWT.SEARCH | SWT.ICON_CANCEL);
		search.setMessage("Find"); //$NON-NLS-1$
		field(search, "text-search"); //$NON-NLS-1$
		Text readOnly = new Text(root, SWT.SINGLE | SWT.BORDER | SWT.READ_ONLY);
		readOnly.setText("read-only text box"); //$NON-NLS-1$
		field(readOnly, "text-readonly"); //$NON-NLS-1$
		Text plain = new Text(root, SWT.SINGLE | SWT.READ_ONLY);
		plain.setText("read-only text without border (a label)"); //$NON-NLS-1$
		field(plain, "text-label"); //$NON-NLS-1$
		Text multi = new Text(root, SWT.MULTI | SWT.BORDER | SWT.V_SCROLL | SWT.H_SCROLL);
		StringBuffer sb = new StringBuffer();
		for (int i = 1; i <= 12; i++) {
			sb.append("multi-line text box, line ").append(i).append('\n'); //$NON-NLS-1$
		}
		multi.setText(sb.toString());
		tag(multi, "text-multi"); //$NON-NLS-1$
		GridData md = new GridData(SWT.FILL, SWT.TOP, true, false);
		md.heightHint = 60;
		multi.setLayoutData(md);

		Combo editable = new Combo(root, SWT.DROP_DOWN);
		editable.setItems(new String[] { "editable combo", "second item" }); //$NON-NLS-1$ //$NON-NLS-2$
		editable.select(0);
		field(editable, "combo-editable"); //$NON-NLS-1$
		Combo readOnlyCombo = new Combo(root, SWT.READ_ONLY);
		readOnlyCombo.setItems(new String[] { "read-only combo", "second item" }); //$NON-NLS-1$ //$NON-NLS-2$
		readOnlyCombo.select(0);
		field(readOnlyCombo, "combo-readonly"); //$NON-NLS-1$
		Spinner spinner = new Spinner(root, SWT.BORDER);
		spinner.setSelection(42);
		tag(spinner, "spinner");

		Composite buttons = new Composite(root, SWT.NONE);
		buttons.setLayout(new GridLayout(2, false));
		Button check = new Button(buttons, SWT.CHECK);
		check.setText("check box"); //$NON-NLS-1$
		check.setSelection(true);
		tag(check, "check"); //$NON-NLS-1$
		Button checkOff = new Button(buttons, SWT.CHECK);
		checkOff.setText("disabled"); //$NON-NLS-1$
		checkOff.setEnabled(false);
		tag(checkOff, "check-disabled"); //$NON-NLS-1$
		Button radio = new Button(buttons, SWT.RADIO);
		radio.setText("radio button"); //$NON-NLS-1$
		radio.setSelection(true);
		tag(radio, "radio"); //$NON-NLS-1$
		Button push = new Button(buttons, SWT.PUSH);
		push.setText("push button"); //$NON-NLS-1$
		tag(push, "push"); //$NON-NLS-1$ //$NON-NLS-1$

		Label caption = new Label(root, SWT.NONE);
		caption.setText("FilteredTree (workbench filter box):"); //$NON-NLS-1$
		FilteredTree filtered = new FilteredTree(root, SWT.SINGLE | SWT.V_SCROLL, new PatternFilter(), true);
		tag(filtered, "filteredtree"); //$NON-NLS-1$
		GridData fd = new GridData(SWT.FILL, SWT.FILL, true, true);
		fd.heightHint = 80;
		filtered.setLayoutData(fd);
		filtered.getViewer().setContentProvider(new ITreeContentProvider() {
			public Object[] getChildren(Object e) {
				return new Object[0];
			}

			public Object getParent(Object e) {
				return null;
			}

			public boolean hasChildren(Object e) {
				return false;
			}

			public Object[] getElements(Object input) {
				return (Object[]) input;
			}

			public void dispose() {
			}

			public void inputChanged(Viewer viewer, Object oldInput, Object newInput) {
			}
		});
		filtered.getViewer().setInput(new String[] { "alpha", "beta", "gamma" }); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
		tag(filtered.getFilterControl(), "filteredtree-text"); //$NON-NLS-1$
	}

	private static TableItem row(Table t, String text, Image image, Color fg, int dummy) {
		TableItem it = new TableItem(t, SWT.NONE);
		it.setText(text);
		it.setImage(image);
		if (fg != null) {
			it.setForeground(fg);
		}
		return it;
	}

	private static void field(Control c, String name) {
		tag(c, name);
		c.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
	}

	private static void tag(Control c, String name) {
		c.setData("eclip.test.view", name); //$NON-NLS-1$
	}

	public void setFocus() {
	}

	public void dispose() {
		Color[] all = { blue, navy, black, light };
		for (int i = 0; i < all.length; i++) {
			if (all[i] != null) {
				all[i].dispose();
			}
		}
		super.dispose();
	}

	private static StyledString.Styler styler(final Color fg) {
		return new StyledString.Styler() {
			public void applyStyles(TextStyle t) {
				t.foreground = fg;
			}
		};
	}

	class Labels implements DelegatingStyledCellLabelProvider.IStyledLabelProvider, IColorProvider {
		private final Image image;

		Labels(Image image) {
			this.image = image;
		}

		public StyledString getStyledText(Object e) {
			if ("styled".equals(e)) { //$NON-NLS-1$
				StyledString s = new StyledString("jface styled "); //$NON-NLS-1$
				s.append("BlueRange", styler(blue)); //$NON-NLS-1$
				return s;
			}
			if ("provider".equals(e)) { //$NON-NLS-1$
				return new StyledString("jface IColorProvider Blue"); //$NON-NLS-1$
			}
			return new StyledString("jface Normal"); //$NON-NLS-1$
		}

		public Image getImage(Object e) {
			return image;
		}

		public Color getForeground(Object e) {
			return "provider".equals(e) ? blue : null; //$NON-NLS-1$
		}

		public Color getBackground(Object e) {
			return null;
		}

		public void addListener(ILabelProviderListener listener) {
		}

		public void dispose() {
		}

		public boolean isLabelProperty(Object element, String property) {
			return false;
		}

		public void removeListener(ILabelProviderListener listener) {
		}
	}
}
