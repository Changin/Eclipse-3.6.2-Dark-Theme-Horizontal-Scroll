package eclip.recentfiles;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.eclipse.core.filesystem.EFS;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.Path;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Font;
import org.eclipse.swt.graphics.FontData;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IFileEditorInput;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.ide.IDE;

/**
 * The Recent Files pop-up: a filter field over the list of recently opened files (name and
 * folder). Typing filters (every word must appear in the name or folder), Up/Down move,
 * Enter or a double click opens the file, Esc or clicking elsewhere closes it. The previous
 * file is selected first, so Ctrl+Alt+E, Enter switches back and forth between two files.
 * Holding Ctrl, each further E moves to the next file (Shift+E back, wrapping around), and
 * letting go of Ctrl opens it.
 */
final class RecentFilesPopup {

	private static final int[] PANEL = { 43, 45, 48 };
	private static final int[] FIELD = { 30, 31, 34 };
	private static final int[] TEXT = { 223, 225, 229 };
	private static final int[] HINT = { 134, 138, 145 };

	private final IWorkbenchWindow window;
	private Shell shell;
	private Text filter;
	private Table table;
	private final List all = new ArrayList();
	private final List shown = new ArrayList();
	private final Map images = new HashMap(); // ImageDescriptor -> Image
	private final List resources = new ArrayList(); // colours and fonts to dispose
	/** Ctrl+E was pressed again in the pop-up: letting go of Ctrl opens the selected file. */
	private boolean cycling;

	RecentFilesPopup(IWorkbenchWindow window) {
		this.window = window;
	}

	void open() {
		List entries = RecentFiles.get();
		for (int i = 0; i < entries.size(); i++) {
			String e = (String) entries.get(i);
			if (RecentFiles.exists(e)) {
				all.add(e);
			} else {
				RecentFiles.remove(e);
			}
		}
		Shell parent = window.getShell();
		shell = new Shell(parent, SWT.ON_TOP | SWT.TOOL | SWT.RESIZE);
		shell.setText("Recent Files"); //$NON-NLS-1$
		Color panel = color(PANEL);
		Color field = color(FIELD);
		Color text = color(TEXT);
		Color hint = color(HINT);
		shell.setBackground(panel);
		GridLayout layout = new GridLayout(1, false);
		layout.marginWidth = 8;
		layout.marginHeight = 8;
		layout.verticalSpacing = 6;
		shell.setLayout(layout);

		Label title = new Label(shell, SWT.NONE);
		title.setText("Recent Files   (type to filter, Enter opens, Ctrl+E next, Esc closes)"); //$NON-NLS-1$
		title.setBackground(panel);
		title.setForeground(hint);

		filter = new Text(shell, SWT.SINGLE | SWT.BORDER);
		filter.setLayoutData(new GridData(GridData.FILL_HORIZONTAL));
		filter.setBackground(field);
		filter.setForeground(text);

		table = new Table(shell, SWT.SINGLE | SWT.FULL_SELECTION | SWT.V_SCROLL);
		table.setLayoutData(new GridData(GridData.FILL_BOTH));
		table.setBackground(panel);
		table.setForeground(text);
		table.setHeaderVisible(false);
		table.setLinesVisible(false);
		new TableColumn(table, SWT.LEFT);
		new TableColumn(table, SWT.LEFT);
		FontData[] fd = table.getFont().getFontData();
		for (int i = 0; i < fd.length; i++) {
			fd[i].setHeight(fd[i].getHeight() + 1);
		}
		Font font = new Font(shell.getDisplay(), fd);
		resources.add(font);
		table.setFont(font);
		final Color folderColor = hint;

		fill(folderColor);
		select(firstSelection());

		filter.addListener(SWT.Modify, new Listener() {
			public void handleEvent(Event e) {
				fill(folderColor);
				select(0);
			}
		});
		// Ctrl+E again (with or without Alt): next file, Ctrl+Shift+E: previous one; letting go of
		// Ctrl after that opens the selected file (as Ctrl+Tab in other editors)
		Listener cycle = new Listener() {
			public void handleEvent(Event e) {
				if (e.type == SWT.KeyDown && (e.stateMask & SWT.CTRL) != 0 && (e.keyCode == 'e' || e.keyCode == 'E')) {
					int n = table.getItemCount();
					if (n > 0) {
						int dir = (e.stateMask & SWT.SHIFT) != 0 ? -1 : 1;
						table.setSelection(((table.getSelectionIndex() + dir) % n + n) % n);
						table.showSelection();
					}
					cycling = true;
					e.doit = false;
				} else if (e.type == SWT.KeyUp && e.keyCode == SWT.CTRL && cycling) {
					openSelected();
				}
			}
		};
		filter.addListener(SWT.KeyDown, cycle);
		filter.addListener(SWT.KeyUp, cycle);
		table.addListener(SWT.KeyDown, cycle);
		table.addListener(SWT.KeyUp, cycle);
		filter.addListener(SWT.KeyDown, new Listener() {
			public void handleEvent(Event e) {
				if (!e.doit) {
					return; // taken by Ctrl+E above
				}
				if (e.keyCode == SWT.ARROW_DOWN || e.keyCode == SWT.ARROW_UP
						|| e.keyCode == SWT.PAGE_DOWN || e.keyCode == SWT.PAGE_UP) {
					int step = e.keyCode == SWT.PAGE_DOWN || e.keyCode == SWT.PAGE_UP ? 10 : 1;
					int dir = e.keyCode == SWT.ARROW_UP || e.keyCode == SWT.PAGE_UP ? -1 : 1;
					select(table.getSelectionIndex() + dir * step);
					e.doit = false;
				} else if (e.character == SWT.CR || e.keyCode == SWT.KEYPAD_CR) {
					openSelected();
					e.doit = false;
				} else if (e.character == SWT.ESC) {
					close();
					e.doit = false;
				}
			}
		});
		table.addListener(SWT.DefaultSelection, new Listener() {
			public void handleEvent(Event e) {
				openSelected();
			}
		});
		table.addListener(SWT.KeyDown, new Listener() {
			public void handleEvent(Event e) {
				if (e.character == SWT.ESC) {
					close();
				}
			}
		});
		if (!"true".equals(System.getProperty("eclip.recentfiles.keepopen"))) { //$NON-NLS-1$ //$NON-NLS-2$
			shell.addListener(SWT.Deactivate, new Listener() {
				public void handleEvent(Event e) {
					shell.getDisplay().asyncExec(new Runnable() {
						public void run() {
							close();
						}
					});
				}
			});
		}
		shell.addListener(SWT.Dispose, new Listener() {
			public void handleEvent(Event e) {
				for (Iterator it = images.values().iterator(); it.hasNext();) {
					((Image) it.next()).dispose();
				}
				for (int i = 0; i < resources.size(); i++) {
					Object r = resources.get(i);
					if (r instanceof Color) {
						((Color) r).dispose();
					} else if (r instanceof Font) {
						((Font) r).dispose();
					}
				}
			}
		});
		table.addListener(SWT.Resize, new Listener() {
			public void handleEvent(Event e) {
				sizeColumns();
			}
		});

		Rectangle p = parent.getBounds();
		int w = Math.min(640, p.width - 40);
		int h = Math.min(460, p.height - 40);
		shell.setBounds(p.x + (p.width - w) / 2, p.y + Math.max(60, (p.height - h) / 3), w, h);
		shell.open();
		filter.setFocus();
		sizeColumns();
	}

	/** The previous file (the second entry) when the first one is the file being edited. */
	private int firstSelection() {
		if (shown.size() < 2) {
			return 0;
		}
		IWorkbenchPage page = window.getActivePage();
		IEditorPart active = page == null ? null : page.getActiveEditor();
		if (active != null && active.getEditorInput() instanceof IFileEditorInput) {
			String path = "w:" + ((IFileEditorInput) active.getEditorInput()).getFile().getFullPath().toString(); //$NON-NLS-1$
			if (path.equals(shown.get(0))) {
				return 1;
			}
		}
		return 0;
	}

	private void fill(Color folderColor) {
		table.removeAll();
		shown.clear();
		String[] words = filter.getText().trim().toLowerCase().split("\\s+"); //$NON-NLS-1$
		for (int i = 0; i < all.size(); i++) {
			String e = (String) all.get(i);
			String name = RecentFiles.name(e);
			String folder = RecentFiles.folder(e);
			String hay = (name + " " + folder).toLowerCase(); //$NON-NLS-1$
			boolean match = true;
			for (int k = 0; k < words.length && match; k++) {
				match = words[k].length() == 0 || hay.indexOf(words[k]) >= 0;
			}
			if (!match) {
				continue;
			}
			shown.add(e);
			TableItem item = new TableItem(table, SWT.NONE);
			item.setText(new String[] { name, folder });
			item.setForeground(1, folderColor);
			item.setImage(0, image(name));
		}
	}

	private void select(int index) {
		int n = table.getItemCount();
		if (n == 0) {
			return;
		}
		index = Math.max(0, Math.min(n - 1, index));
		table.setSelection(index);
		table.showSelection();
	}

	private void sizeColumns() {
		if (table == null || table.isDisposed()) {
			return;
		}
		int width = table.getClientArea().width;
		TableColumn[] cols = table.getColumns();
		cols[0].pack();
		int first = Math.min(Math.max(cols[0].getWidth() + 16, width / 3), width * 2 / 3);
		cols[0].setWidth(first);
		cols[1].setWidth(Math.max(40, width - first));
	}

	private void openSelected() {
		int i = table.getSelectionIndex();
		if (i < 0 || i >= shown.size()) {
			return;
		}
		String entry = (String) shown.get(i);
		IWorkbenchPage page = window.getActivePage();
		close();
		if (page == null) {
			return;
		}
		try {
			IFile f = RecentFiles.workspaceFile(entry);
			if (f != null) {
				IDE.openEditor(page, f, true);
			} else {
				File ext = RecentFiles.externalFile(entry);
				IDE.openEditorOnFileStore(page, EFS.getLocalFileSystem().getStore(new Path(ext.getAbsolutePath())));
			}
		} catch (Throwable t) {
			RecentFiles.remove(entry);
		}
	}

	private void close() {
		if (shell != null && !shell.isDisposed()) {
			shell.dispose();
		}
	}

	private Image image(String name) {
		try {
			ImageDescriptor d = PlatformUI.getWorkbench().getEditorRegistry().getImageDescriptor(name);
			if (d == null) {
				return null;
			}
			Image img = (Image) images.get(d);
			if (img == null) {
				img = d.createImage(false);
				if (img != null) {
					images.put(d, img);
				}
			}
			return img;
		} catch (Throwable t) {
			return null;
		}
	}

	private Color color(int[] rgb) {
		Color c = new Color(window.getShell().getDisplay(), rgb[0], rgb[1], rgb[2]);
		resources.add(c);
		return c;
	}
}
