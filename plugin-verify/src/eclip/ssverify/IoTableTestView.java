package eclip.ssverify;

import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.ColumnViewer;
import org.eclipse.jface.viewers.ComboBoxCellEditor;
import org.eclipse.jface.viewers.EditingSupport;
import org.eclipse.jface.viewers.ILabelProviderListener;
import org.eclipse.jface.viewers.ITableColorProvider;
import org.eclipse.jface.viewers.ITableLabelProvider;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.StyledCellLabelProvider;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.viewers.TextCellEditor;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.TreeViewerColumn;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerCell;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CCombo;
import org.eclipse.swt.custom.TableEditor;
import org.eclipse.swt.events.FocusAdapter;
import org.eclipse.swt.events.FocusEvent;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.part.ViewPart;

/**
 * TEST ONLY (never shipped). Data-entry tables whose cells a plugin colours:
 * <ul>
 * <li>A: JFace table, colours from an ITableColorProvider: editable cells white with black
 * text, the read-only column grey, a key field light blue / blue, a required empty field
 * yellow, an error row pink / red, one row with no colours at all; text and combo cell
 * editors, the text editor of one cell is active.</li>
 * <li>B: plain SWT table with controls in its cells (TableEditor: text, CCombo, check box)
 * that the "framework" colours white, and recolours some seconds later (a refresh: the text
 * yellow as when it has the focus, the others white again, the row colours again).</li>
 * <li>C: JFace tree with columns (group rows grey, editable cells white, a yellow cell).</li>
 * <li>D: owner-drawn JFace table (StyledCellLabelProvider) whose cells get white / yellow
 * backgrounds and black / blue text.</li>
 * </ul>
 */
public class IoTableTestView extends ViewPart {

	static final String ID = "eclip.ssverify.ioView"; //$NON-NLS-1$

	private Color white, black, gray240, gray128, lightBlue, blue, yellow, pink, red, group, rowGray;
	private TableViewer viewerA;
	private Field[] fieldsA;

	static final class Field {
		final int no;
		String id, name, type, length, required, desc;
		final boolean key, error;

		Field(int no, String id, String name, String type, String length, String required, String desc, boolean key, boolean error) {
			this.no = no;
			this.id = id;
			this.name = name;
			this.type = type;
			this.length = length;
			this.required = required;
			this.desc = desc;
			this.key = key;
			this.error = error;
		}

		String get(int col) {
			switch (col) {
			case 0: return String.valueOf(no);
			case 1: return id;
			case 2: return name;
			case 3: return type;
			case 4: return length;
			case 5: return required;
			default: return desc;
			}
		}

		void set(int col, String v) {
			switch (col) {
			case 1: id = v; break;
			case 2: name = v; break;
			case 3: type = v; break;
			case 4: length = v; break;
			case 5: required = v; break;
			case 6: desc = v; break;
			default: break;
			}
		}
	}

	static final String[] TYPES = { "String", "Number", "Date" }; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
	static final String[] TITLES = { "No", "필드 ID", "필드명", "타입", "길이", "필수", "설명" }; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$ //$NON-NLS-7$
	static final int[] WIDTHS = { 40, 110, 110, 80, 50, 45, 140 };

	public void createPartControl(Composite parent) {
		Display d = parent.getDisplay();
		white = new Color(d, 255, 255, 255);
		black = new Color(d, 0, 0, 0);
		gray240 = new Color(d, 240, 240, 240);
		gray128 = new Color(d, 128, 128, 128);
		lightBlue = new Color(d, 220, 235, 255);
		blue = new Color(d, 0, 0, 255);
		yellow = new Color(d, 255, 255, 200);
		pink = new Color(d, 255, 220, 220);
		red = new Color(d, 255, 0, 0);
		group = new Color(d, 230, 230, 230);
		rowGray = new Color(d, 245, 245, 245);

		Composite root = new Composite(parent, SWT.NONE);
		root.setLayout(new GridLayout(2, true));
		caption(root, "A: JFace 표 (ITableColorProvider + 셀 편집기)"); //$NON-NLS-1$
		caption(root, "B: SWT 표 + 칸 안의 입력 컨트롤 (TableEditor)"); //$NON-NLS-1$
		createA(root);
		createB(root);
		caption(root, "C: JFace 트리 표 (열 있음)"); //$NON-NLS-1$
		caption(root, "D: 직접 그리는 JFace 표 (StyledCellLabelProvider)"); //$NON-NLS-1$
		createC(root);
		createD(root);
	}

	private static void caption(Composite root, String text) {
		Label l = new Label(root, SWT.NONE);
		l.setText(text);
	}

	private static GridData fill() {
		GridData gd = new GridData(SWT.FILL, SWT.FILL, true, true);
		gd.heightHint = 150;
		return gd;
	}

	private static void columns(Table t) {
		t.setHeaderVisible(true);
		t.setLinesVisible(true);
	}

	// ------------------------------------------------------------------ A

	private void createA(Composite root) {
		viewerA = new TableViewer(root, SWT.BORDER | SWT.FULL_SELECTION);
		Table t = viewerA.getTable();
		tag(t, "io-a"); //$NON-NLS-1$
		columns(t);
		t.setLayoutData(fill());
		for (int i = 0; i < TITLES.length; i++) {
			TableViewerColumn c = new TableViewerColumn(viewerA, SWT.NONE);
			c.getColumn().setText(TITLES[i]);
			c.getColumn().setWidth(WIDTHS[i]);
			if (i > 0) {
				c.setEditingSupport(new Editing(viewerA, i));
			}
		}
		viewerA.setContentProvider(new ArrayContentProvider());
		viewerA.setLabelProvider(new ColorLabels());
		fieldsA = new Field[] {
				new Field(1, "CUST_ID", "고객번호", "String", "10", "Y", "키 필드 (파랑)", true, false), //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
				new Field(2, "CUST_NM", "고객명", "String", "50", "Y", "편집 중인 칸", false, false), //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
				new Field(3, "BIRTH_DT", "생년월일", "Date", "", "Y", "필수인데 비어 있음 (노랑)", false, false), //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
				new Field(4, "AMT", "금액", "Number", "abc", "N", "오류 행 (분홍 / 빨강)", false, true), //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
				new Field(5, "REMARK", "비고", "String", "200", "N", "색 없음", false, false), //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
		};
		viewerA.setInput(fieldsA);
	}

	/** Colours like a framework that marks which cells can be edited. */
	class ColorLabels implements ITableLabelProvider, ITableColorProvider {
		public Image getColumnImage(Object element, int columnIndex) {
			return null;
		}

		public String getColumnText(Object element, int columnIndex) {
			return ((Field) element).get(columnIndex);
		}

		public Color getForeground(Object element, int col) {
			Field f = (Field) element;
			if (f.no == 5) {
				return null; // a row the framework leaves alone
			}
			if (f.error) {
				return red;
			}
			if (f.key && col == 1) {
				return blue;
			}
			return col == 0 ? gray128 : black;
		}

		public Color getBackground(Object element, int col) {
			Field f = (Field) element;
			if (f.no == 5) {
				return null;
			}
			if (f.error) {
				return pink;
			}
			if (f.key && col == 1) {
				return lightBlue;
			}
			if (col == 4 && f.length.length() == 0) {
				return yellow;
			}
			return col == 0 ? gray240 : white;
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

	class Editing extends EditingSupport {
		private final int col;
		private final CellEditor editor;

		Editing(ColumnViewer v, int col) {
			super(v);
			this.col = col;
			Composite parent = (Composite) v.getControl();
			editor = col == 3 ? (CellEditor) new ComboBoxCellEditor(parent, TYPES, SWT.READ_ONLY) : new TextCellEditor(parent);
			tag(editor.getControl(), "io-a-editor-" + col); //$NON-NLS-1$
		}

		protected boolean canEdit(Object element) {
			return true;
		}

		protected CellEditor getCellEditor(Object element) {
			return editor;
		}

		protected Object getValue(Object element) {
			String v = ((Field) element).get(col);
			if (col == 3) {
				for (int i = 0; i < TYPES.length; i++) {
					if (TYPES[i].equals(v)) {
						return new Integer(i);
					}
				}
				return new Integer(0);
			}
			return v;
		}

		protected void setValue(Object element, Object value) {
			Field f = (Field) element;
			f.set(col, col == 3 ? TYPES[((Integer) value).intValue()] : String.valueOf(value));
			getViewer().update(element, null);
		}
	}

	/** Starts editing the name of row 2 (shows the text cell editor). */
	void editA() {
		if (viewerA != null && !viewerA.getTable().isDisposed()) {
			viewerA.editElement(fieldsA[1], 2);
		}
	}

	// ------------------------------------------------------------------ B

	private Table tableB;
	private Text[] textsB;
	private CCombo[] combosB;
	private Button[] checksB;

	private void createB(Composite root) {
		tableB = new Table(root, SWT.BORDER | SWT.FULL_SELECTION);
		tag(tableB, "io-b"); //$NON-NLS-1$
		columns(tableB);
		tableB.setLayoutData(fill());
		String[] titles = { "필드", "값 (Text)", "타입 (CCombo)", "사용" }; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
		int[] widths = { 110, 150, 130, 50 };
		for (int i = 0; i < titles.length; i++) {
			TableColumn c = new TableColumn(tableB, SWT.NONE);
			c.setText(titles[i]);
			c.setWidth(widths[i]);
		}
		String[] names = { "IN_CUST_ID", "IN_CUST_NM", "IN_AMT", "IN_FLAG" }; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
		textsB = new Text[names.length];
		combosB = new CCombo[names.length];
		checksB = new Button[names.length];
		for (int r = 0; r < names.length; r++) {
			TableItem item = new TableItem(tableB, SWT.NONE);
			item.setText(0, names[r]);
			colourRowB(item, r);

			Text text = new Text(tableB, SWT.NONE);
			text.setText("value " + (r + 1)); //$NON-NLS-1$
			text.setBackground(white);
			text.setForeground(black);
			tag(text, "io-b-text-" + r); //$NON-NLS-1$
			final int row = r;
			text.addFocusListener(new FocusAdapter() {
				public void focusGained(FocusEvent e) {
					textsB[row].setBackground(yellow); // "the field being edited"
				}

				public void focusLost(FocusEvent e) {
					textsB[row].setBackground(white);
				}
			});
			place(item, 1, text);
			textsB[r] = text;

			CCombo combo = new CCombo(tableB, SWT.READ_ONLY);
			combo.setItems(TYPES);
			combo.select(r % TYPES.length);
			combo.setBackground(white);
			tag(combo, "io-b-combo-" + r); //$NON-NLS-1$
			place(item, 2, combo);
			combosB[r] = combo;

			Button check = new Button(tableB, SWT.CHECK);
			check.setSelection(r % 2 == 0);
			check.setBackground(white);
			tag(check, "io-b-check-" + r); //$NON-NLS-1$
			place(item, 3, check);
			checksB[r] = check;
		}
	}

	private void colourRowB(TableItem item, int r) {
		if (r % 2 == 1) {
			item.setBackground(rowGray); // item-level: alternating rows
		}
		item.setBackground(1, white); // cell-level: the editor columns
		item.setBackground(2, white);
		item.setForeground(0, black);
	}

	private void place(TableItem item, int col, Control c) {
		TableEditor ed = new TableEditor(tableB);
		ed.grabHorizontal = true;
		ed.grabVertical = true;
		if (c instanceof Button) {
			ed.grabHorizontal = false;
			ed.minimumWidth = 20;
		}
		ed.setEditor(c, item, col);
	}

	/** A framework refresh after the view is shown: its colours once more. */
	void refreshB() {
		if (tableB == null || tableB.isDisposed()) {
			return;
		}
		TableItem[] items = tableB.getItems();
		for (int r = 0; r < items.length; r++) {
			colourRowB(items[r], r);
			textsB[r].setBackground(r == 0 ? yellow : white); // row 0: as if it had the focus
			textsB[r].setForeground(black);
			combosB[r].setBackground(white);
			combosB[r].setForeground(black);
			checksB[r].setBackground(white);
		}
	}

	/** Opens or closes the drop-down list of the last row's combo box, as a user would. */
	void dropB(boolean show) {
		if (combosB != null && !combosB[combosB.length - 1].isDisposed()) {
			combosB[combosB.length - 1].setListVisible(show);
		}
	}

	/**
	 * The open drop-down list of the last row's combo box: its colours (path + ".txt") and a
	 * picture of it as painted (path, PNG, via Control.print).
	 */
	void saveListB(String path) throws Exception {
		CCombo combo = combosB[combosB.length - 1];
		java.lang.reflect.Field f = CCombo.class.getDeclaredField("list"); //$NON-NLS-1$
		f.setAccessible(true);
		org.eclipse.swt.widgets.List list = (org.eclipse.swt.widgets.List) f.get(combo);
		org.eclipse.swt.graphics.Point size = list.getSize();
		java.io.PrintWriter w = new java.io.PrintWriter(new java.io.OutputStreamWriter(
				new java.io.FileOutputStream(path + ".txt"), "UTF-8")); //$NON-NLS-1$ //$NON-NLS-2$
		try {
			w.println("LIST io-b-combo-" + (combosB.length - 1) + " visible=" + list.isVisible() //$NON-NLS-1$ //$NON-NLS-2$
					+ " size=" + size.x + "x" + size.y + " bg=" + rgb(list.getBackground()) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
					+ " fg=" + rgb(list.getForeground()) + " combo=" + rgb(combo.getBackground()) + "/" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
					+ rgb(combo.getForeground()) + " items=" + list.getItemCount() //$NON-NLS-1$
					+ " selection=" + list.getSelectionIndex()); //$NON-NLS-1$
			if (size.x > 0 && size.y > 0) {
				Image img = new Image(list.getDisplay(), size.x, size.y);
				org.eclipse.swt.graphics.GC gc = new org.eclipse.swt.graphics.GC(img);
				boolean printed;
				try {
					printed = list.print(gc);
				} finally {
					gc.dispose();
				}
				org.eclipse.swt.graphics.ImageLoader loader = new org.eclipse.swt.graphics.ImageLoader();
				loader.data = new org.eclipse.swt.graphics.ImageData[] { img.getImageData() };
				loader.save(path, SWT.IMAGE_PNG);
				img.dispose();
				w.println("printed=" + printed); //$NON-NLS-1$
			}
		} finally {
			w.close();
		}
	}

	private static String rgb(Color c) {
		return c == null ? "null" : c.getRed() + "," + c.getGreen() + "," + c.getBlue(); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
	}

	// ------------------------------------------------------------------ C

	static final class Node {
		final String name, type;
		final Node[] kids;
		final boolean groupRow, missing;

		Node(String name, String type, boolean groupRow, boolean missing, Node[] kids) {
			this.name = name;
			this.type = type;
			this.groupRow = groupRow;
			this.missing = missing;
			this.kids = kids;
		}
	}

	private void createC(Composite root) {
		TreeViewer v = new TreeViewer(root, SWT.BORDER | SWT.FULL_SELECTION);
		tag(v.getTree(), "io-c"); //$NON-NLS-1$
		v.getTree().setHeaderVisible(true);
		v.getTree().setLinesVisible(true);
		v.getTree().setLayoutData(fill());
		String[] titles = { "IO 항목", "타입", "길이" }; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
		int[] widths = { 180, 100, 80 };
		for (int i = 0; i < titles.length; i++) {
			TreeViewerColumn c = new TreeViewerColumn(v, SWT.NONE);
			c.getColumn().setText(titles[i]);
			c.getColumn().setWidth(widths[i]);
		}
		v.setContentProvider(new ITreeContentProvider() {
			public Object[] getChildren(Object e) {
				return ((Node) e).kids;
			}

			public Object getParent(Object e) {
				return null;
			}

			public boolean hasChildren(Object e) {
				return ((Node) e).kids.length > 0;
			}

			public Object[] getElements(Object input) {
				return (Object[]) input;
			}

			public void dispose() {
			}

			public void inputChanged(Viewer viewer, Object o, Object n) {
			}
		});
		v.setLabelProvider(new TreeLabels());
		Node[] none = new Node[0];
		Node in = new Node("INPUT (입력)", "Group", true, false, new Node[] { //$NON-NLS-1$ //$NON-NLS-2$
				new Node("CUST_ID", "String", false, false, none), //$NON-NLS-1$ //$NON-NLS-2$
				new Node("ORDER_DT", "Date", false, true, none), //$NON-NLS-1$ //$NON-NLS-2$
				new Node("AMT", "Number", false, false, none) }); //$NON-NLS-1$ //$NON-NLS-2$
		Node out = new Node("OUTPUT (출력)", "Group", true, false, new Node[] { //$NON-NLS-1$ //$NON-NLS-2$
				new Node("RESULT_CD", "String", false, false, none) }); //$NON-NLS-1$ //$NON-NLS-2$
		v.setInput(new Node[] { in, out });
		v.expandAll();
	}

	class TreeLabels implements ITableLabelProvider, ITableColorProvider {
		public Image getColumnImage(Object element, int columnIndex) {
			return null;
		}

		public String getColumnText(Object element, int col) {
			Node n = (Node) element;
			return col == 0 ? n.name : col == 1 ? n.type : n.groupRow ? "" : n.missing ? "" : "10"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
		}

		public Color getForeground(Object element, int col) {
			return black;
		}

		public Color getBackground(Object element, int col) {
			Node n = (Node) element;
			if (n.groupRow) {
				return group;
			}
			if (n.missing && col == 2) {
				return yellow;
			}
			return col == 0 ? null : white;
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

	// ------------------------------------------------------------------ D

	private void createD(Composite root) {
		TableViewer v = new TableViewer(root, SWT.BORDER | SWT.FULL_SELECTION);
		Table t = v.getTable();
		tag(t, "io-d"); //$NON-NLS-1$
		columns(t);
		t.setLayoutData(fill());
		String[] titles = { "필드", "값" }; //$NON-NLS-1$ //$NON-NLS-2$
		for (int i = 0; i < titles.length; i++) {
			TableViewerColumn c = new TableViewerColumn(v, SWT.NONE);
			c.getColumn().setText(titles[i]);
			c.getColumn().setWidth(160);
			final int col = i;
			c.setLabelProvider(new StyledCellLabelProvider() {
				public void update(ViewerCell cell) {
					String s = (String) cell.getElement();
					cell.setText(col == 0 ? s : "값 " + s); //$NON-NLS-1$
					boolean warn = s.startsWith("W"); //$NON-NLS-1$
					cell.setBackground(warn ? yellow : white);
					cell.setForeground(col == 1 && warn ? blue : black);
					super.update(cell);
				}
			});
		}
		v.setContentProvider(new ArrayContentProvider());
		v.setInput(new String[] { "D_FIELD_1", "W_FIELD_2", "D_FIELD_3" }); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
	}

	private static void tag(Control c, String name) {
		c.setData("eclip.test.view", name); //$NON-NLS-1$
	}

	public void setFocus() {
		if (viewerA != null) {
			viewerA.getTable().setFocus();
		}
	}

	public void dispose() {
		Color[] all = { white, black, gray240, gray128, lightBlue, blue, yellow, pink, red, group, rowGray };
		for (int i = 0; i < all.length; i++) {
			if (all[i] != null) {
				all[i].dispose();
			}
		}
		super.dispose();
	}
}
