package eclip.ssverify;

import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;
import org.eclipse.ui.ISharedImages;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.forms.widgets.ExpandableComposite;
import org.eclipse.ui.forms.widgets.FormText;
import org.eclipse.ui.forms.widgets.FormToolkit;
import org.eclipse.ui.forms.widgets.Hyperlink;
import org.eclipse.ui.forms.widgets.ScrolledForm;
import org.eclipse.ui.forms.widgets.Section;
import org.eclipse.ui.part.ViewPart;

/**
 * TEST ONLY (never shipped). A form page made the usual way with a form toolkit: a
 * decorated heading, a section with title bar, twistie, description, title tool bar and
 * fields, a title bar section with a table, an expandable part without title bar, and
 * form text with a link.
 */
public class FormsTestView extends ViewPart {

	private FormToolkit toolkit;

	public void createPartControl(Composite parent) {
		toolkit = new FormToolkit(parent.getDisplay());
		ScrolledForm form = toolkit.createScrolledForm(parent);
		form.setText("Forms test heading"); //$NON-NLS-1$
		toolkit.decorateFormHeading(form.getForm());
		tag(form, "forms-scrolledform"); //$NON-NLS-1$
		Composite body = form.getBody();
		body.setLayout(new GridLayout(1, false));

		Section s1 = toolkit.createSection(body, Section.TITLE_BAR | Section.TWISTIE | Section.DESCRIPTION
				| Section.EXPANDED);
		s1.setText("Title bar section"); //$NON-NLS-1$
		s1.setDescription("A section with title bar, twistie, description and a title tool bar."); //$NON-NLS-1$
		tag(s1, "section-titlebar"); //$NON-NLS-1$
		s1.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
		Composite c1 = toolkit.createComposite(s1);
		c1.setLayout(new GridLayout(3, false));
		toolkit.createLabel(c1, "Name:"); //$NON-NLS-1$
		Text text = toolkit.createText(c1, "form text field"); //$NON-NLS-1$
		text.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		tag(text, "forms-text"); //$NON-NLS-1$
		Button browse = toolkit.createButton(c1, "Browse...", SWT.PUSH); //$NON-NLS-1$
		tag(browse, "forms-browse"); //$NON-NLS-1$
		Button check = toolkit.createButton(c1, "form check box", SWT.CHECK); //$NON-NLS-1$
		check.setSelection(true);
		tag(check, "forms-check"); //$NON-NLS-1$
		Hyperlink link = toolkit.createHyperlink(c1, "A form hyperlink", SWT.NONE); //$NON-NLS-1$
		tag(link, "forms-hyperlink"); //$NON-NLS-1$
		toolkit.paintBordersFor(c1);
		s1.setClient(c1);
		ToolBar bar = new ToolBar(s1, SWT.FLAT);
		ToolItem item = new ToolItem(bar, SWT.PUSH);
		item.setImage(PlatformUI.getWorkbench().getSharedImages().getImage(ISharedImages.IMG_TOOL_DELETE));
		tag(bar, "section-toolbar"); //$NON-NLS-1$
		s1.setTextClient(bar);

		Section s2 = toolkit.createSection(body, Section.TITLE_BAR);
		s2.setText("Plain title bar section"); //$NON-NLS-1$
		tag(s2, "section-plain"); //$NON-NLS-1$
		s2.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
		Composite c2 = toolkit.createComposite(s2);
		c2.setLayout(new GridLayout(1, false));
		Table table = toolkit.createTable(c2, SWT.FULL_SELECTION);
		table.setHeaderVisible(true);
		table.setLinesVisible(true);
		String[] cols = { "Name", "Value" }; //$NON-NLS-1$ //$NON-NLS-2$
		for (int i = 0; i < cols.length; i++) {
			TableColumn c = new TableColumn(table, SWT.LEFT);
			c.setText(cols[i]);
			c.setWidth(120);
		}
		for (int r = 0; r < 3; r++) {
			new TableItem(table, SWT.NONE).setText(new String[] { "form row " + r, "value " + r }); //$NON-NLS-1$ //$NON-NLS-2$
		}
		GridData td = new GridData(SWT.FILL, SWT.TOP, true, false);
		td.heightHint = 80;
		table.setLayoutData(td);
		tag(table, "forms-table"); //$NON-NLS-1$
		toolkit.paintBordersFor(c2);
		s2.setClient(c2);

		ExpandableComposite ec = toolkit.createExpandableComposite(body, ExpandableComposite.TWISTIE
				| ExpandableComposite.EXPANDED);
		ec.setText("Twistie without title bar"); //$NON-NLS-1$
		tag(ec, "ec-twistie"); //$NON-NLS-1$
		Label inside = toolkit.createLabel(ec, "Client of the expandable part"); //$NON-NLS-1$
		ec.setClient(inside);

		FormText ft = toolkit.createFormText(body, true);
		ft.setText("<form><p>Form text with a <a href=\"x\">link</a> and <b>bold</b> words.</p></form>", true, false); //$NON-NLS-1$
		tag(ft, "forms-formtext"); //$NON-NLS-1$
		ft.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
		form.reflow(true);
	}

	private static void tag(Control c, String name) {
		c.setData("eclip.test.view", name); //$NON-NLS-1$
	}

	public void setFocus() {
	}

	public void dispose() {
		if (toolkit != null) {
			toolkit.dispose();
		}
		super.dispose();
	}
}
