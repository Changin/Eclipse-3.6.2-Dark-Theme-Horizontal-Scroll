package eclip.ssverify;

import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider;
import org.eclipse.jface.viewers.IColorProvider;
import org.eclipse.jface.viewers.ILabelProviderListener;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.TextStyle;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.ISharedImages;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.part.ViewPart;

/**
 * TEST ONLY (never shipped). Two trees with coloured text that a label decorator
 * cannot produce: a JFace tree with styled labels (a blue range, a blue range on a
 * light highlight, a qualifier) and an IColorProvider colour, and a plain SWT tree
 * with item-level and cell-level colours.
 */
public class ColorTestView extends ViewPart {

	static final String[] ROWS = { "styled-range", "styled-highlight", "styled-qualifier", "provider-blue", "normal" }; //$NON-NLS-1$

	private Color blue, navy, light, yellow;

	public void createPartControl(Composite parent) {
		blue = new Color(parent.getDisplay(), 0, 0, 255);
		navy = new Color(parent.getDisplay(), 0, 0, 128);
		light = new Color(parent.getDisplay(), 120, 200, 255);
		yellow = new Color(parent.getDisplay(), 255, 255, 128);
		Image file = PlatformUI.getWorkbench().getSharedImages().getImage(ISharedImages.IMG_OBJ_FILE);

		SashForm sash = new SashForm(parent, SWT.VERTICAL);
		TreeViewer v = new TreeViewer(sash, SWT.SINGLE | SWT.H_SCROLL | SWT.V_SCROLL);
		v.setContentProvider(new Content());
		v.setLabelProvider(new DelegatingStyledCellLabelProvider(new Labels(file)));
		v.setInput(ROWS);
		v.getTree().setData("eclip.test.view", "colorView-jface"); //$NON-NLS-1$ //$NON-NLS-2$

		Tree raw = new Tree(sash, SWT.SINGLE | SWT.V_SCROLL);
		raw.setData("eclip.test.view", "colorView-raw"); //$NON-NLS-1$ //$NON-NLS-2$
		TreeItem a = new TreeItem(raw, SWT.NONE);
		a.setText("raw item-level Blue"); //$NON-NLS-1$
		a.setImage(file);
		a.setForeground(blue);
		TreeItem b = new TreeItem(raw, SWT.NONE);
		b.setText("raw cell-level Navy"); //$NON-NLS-1$
		b.setImage(file);
		b.setForeground(0, navy);
		TreeItem c = new TreeItem(raw, SWT.NONE);
		c.setText("raw LightBlue (readable)"); //$NON-NLS-1$
		c.setImage(file);
		c.setForeground(light);
		TreeItem d = new TreeItem(raw, SWT.NONE);
		d.setText("raw Normal"); //$NON-NLS-1$
		d.setImage(file);
		getSite().setSelectionProvider(v);
	}

	public void setFocus() {
	}

	public void dispose() {
		Color[] all = { blue, navy, light, yellow };
		for (int i = 0; i < all.length; i++) {
			if (all[i] != null) {
				all[i].dispose();
			}
		}
		super.dispose();
	}

	private static StyledString.Styler styler(final Color fg, final Color bg) {
		return new StyledString.Styler() {
			public void applyStyles(TextStyle t) {
				t.foreground = fg;
				t.background = bg;
			}
		};
	}

	static class Content implements ITreeContentProvider {
		public Object[] getElements(Object input) {
			return ROWS;
		}

		public Object[] getChildren(Object e) {
			return new Object[0];
		}

		public Object getParent(Object e) {
			return null;
		}

		public boolean hasChildren(Object e) {
			return false;
		}

		public void dispose() {
		}

		public void inputChanged(Viewer viewer, Object oldInput, Object newInput) {
		}
	}

	class Labels implements DelegatingStyledCellLabelProvider.IStyledLabelProvider, IColorProvider {
		private final Image image;

		Labels(Image image) {
			this.image = image;
		}

		public StyledString getStyledText(Object e) {
			if ("styled-range".equals(e)) { //$NON-NLS-1$
				StyledString s = new StyledString("styled "); //$NON-NLS-1$
				s.append("BlueRange", styler(blue, null)); //$NON-NLS-1$
				s.append(" + normal"); //$NON-NLS-1$
				return s;
			}
			if ("styled-highlight".equals(e)) { //$NON-NLS-1$
				StyledString s = new StyledString("styled "); //$NON-NLS-1$
				s.append("Blue on yellow", styler(blue, yellow)); //$NON-NLS-1$
				return s;
			}
			if ("styled-qualifier".equals(e)) { //$NON-NLS-1$
				StyledString s = new StyledString("styled name"); //$NON-NLS-1$
				s.append(" - qualifier", StyledString.QUALIFIER_STYLER); //$NON-NLS-1$
				return s;
			}
			if ("provider-blue".equals(e)) { //$NON-NLS-1$
				return new StyledString("IColorProvider Blue"); //$NON-NLS-1$
			}
			return new StyledString("Normal"); //$NON-NLS-1$
		}

		public Image getImage(Object e) {
			return image;
		}

		public Color getForeground(Object e) {
			return "provider-blue".equals(e) ? blue : null; //$NON-NLS-1$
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
