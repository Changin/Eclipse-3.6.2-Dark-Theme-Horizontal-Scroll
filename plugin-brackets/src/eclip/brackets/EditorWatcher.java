package eclip.brackets;

import org.eclipse.jface.text.ITextOperationTarget;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IWindowListener;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.texteditor.ITextEditor;

/**
 * Finds the text editors of all workbench windows (open ones and those opened later) and
 * hands each one's text viewer to {@link #install} once.
 */
abstract class EditorWatcher implements IPartListener2, IWindowListener {

	private static final String MARK = "eclip.brackets.installed"; //$NON-NLS-1$

	/** Called once per editor text viewer; name is the editor input's name (file name). */
	abstract void install(ITextViewer viewer, String name);

	void start(IWorkbench workbench) {
		workbench.addWindowListener(this);
		IWorkbenchWindow[] windows = workbench.getWorkbenchWindows();
		for (int i = 0; i < windows.length; i++) {
			hook(windows[i]);
		}
	}

	private void hook(IWorkbenchWindow window) {
		window.getPartService().addPartListener(this);
		IWorkbenchPage[] pages = window.getPages();
		for (int i = 0; i < pages.length; i++) {
			IEditorReference[] refs = pages[i].getEditorReferences();
			for (int j = 0; j < refs.length; j++) {
				IEditorPart e = refs[j].getEditor(false);
				if (e != null) {
					check(e);
				}
			}
		}
	}

	private void check(IWorkbenchPart part) {
		try {
			if (!(part instanceof ITextEditor)) {
				return;
			}
			Object target = ((ITextEditor) part).getAdapter(ITextOperationTarget.class);
			if (!(target instanceof ITextViewer)) {
				return;
			}
			ITextViewer viewer = (ITextViewer) target;
			StyledText text = viewer.getTextWidget();
			if (text == null || text.isDisposed() || text.getData(MARK) != null) {
				return;
			}
			text.setData(MARK, Boolean.TRUE);
			install(viewer, ((IEditorPart) part).getEditorInput().getName());
		} catch (Throwable t) {
			BracketsStartup.debug("install", t); // the editor stays as it is
		}
	}

	private void check(IWorkbenchPartReference ref) {
		IWorkbenchPart part = ref.getPart(false);
		if (part != null) {
			check(part);
		}
	}

	public void partOpened(IWorkbenchPartReference ref) {
		check(ref);
	}

	public void partVisible(IWorkbenchPartReference ref) {
		check(ref);
	}

	public void partActivated(IWorkbenchPartReference ref) {
		check(ref);
	}

	public void partInputChanged(IWorkbenchPartReference ref) {
		check(ref);
	}

	public void partBroughtToTop(IWorkbenchPartReference ref) {
	}

	public void partClosed(IWorkbenchPartReference ref) {
	}

	public void partDeactivated(IWorkbenchPartReference ref) {
	}

	public void partHidden(IWorkbenchPartReference ref) {
	}

	public void windowOpened(IWorkbenchWindow window) {
		hook(window);
	}

	public void windowActivated(IWorkbenchWindow window) {
	}

	public void windowDeactivated(IWorkbenchWindow window) {
	}

	public void windowClosed(IWorkbenchWindow window) {
	}
}
