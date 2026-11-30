package eclip.recentfiles;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.Path;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IFileEditorInput;
import org.eclipse.ui.IPathEditorInput;
import org.osgi.service.prefs.BackingStoreException;
import org.osgi.service.prefs.Preferences;

/**
 * The files opened lately, newest first, kept per workspace (instance preferences of this
 * plug-in, so the list survives a restart). An entry is "w:" + the workspace path of a file
 * in a project, or "f:" + the file system path of a file outside the workspace.
 */
final class RecentFiles {

	static final int MAX = 50;
	private static final String NODE = "eclip.recentfiles"; //$NON-NLS-1$
	private static final String KEY = "files"; //$NON-NLS-1$

	private static List entries;

	private RecentFiles() {
	}

	/** The current list (a copy), newest first. */
	static synchronized List get() {
		load();
		return new ArrayList(entries);
	}

	/** Puts the editor's file at the top of the list. */
	static synchronized void record(IEditorPart editor) {
		String entry = entryOf(editor.getEditorInput());
		if (entry == null) {
			return;
		}
		load();
		if (!entries.isEmpty() && entry.equals(entries.get(0))) {
			return;
		}
		entries.remove(entry);
		entries.add(0, entry);
		while (entries.size() > MAX) {
			entries.remove(entries.size() - 1);
		}
		save();
	}

	static synchronized void remove(String entry) {
		load();
		if (entries.remove(entry)) {
			save();
		}
	}

	/** The workspace file of a "w:" entry, or null. */
	static IFile workspaceFile(String entry) {
		if (!entry.startsWith("w:")) { //$NON-NLS-1$
			return null;
		}
		return ResourcesPlugin.getWorkspace().getRoot().getFile(new Path(entry.substring(2)));
	}

	/** The file of an "f:" entry, or null. */
	static File externalFile(String entry) {
		return entry.startsWith("f:") ? new File(entry.substring(2)) : null; //$NON-NLS-1$
	}

	static boolean exists(String entry) {
		IFile f = workspaceFile(entry);
		if (f != null) {
			return f.exists();
		}
		File e = externalFile(entry);
		return e != null && e.isFile();
	}

	/** File name of an entry. */
	static String name(String entry) {
		String p = entry.substring(2);
		int slash = Math.max(p.lastIndexOf('/'), p.lastIndexOf('\\'));
		return slash >= 0 ? p.substring(slash + 1) : p;
	}

	/** Where the file is: its project folder path, or its folder on disk. */
	static String folder(String entry) {
		String p = entry.substring(2);
		int slash = Math.max(p.lastIndexOf('/'), p.lastIndexOf('\\'));
		String dir = slash > 0 ? p.substring(0, slash) : ""; //$NON-NLS-1$
		return entry.startsWith("w:") && dir.startsWith("/") ? dir.substring(1) : dir; //$NON-NLS-1$ //$NON-NLS-2$
	}

	private static String entryOf(IEditorInput input) {
		if (input instanceof IFileEditorInput) {
			return "w:" + ((IFileEditorInput) input).getFile().getFullPath().toString(); //$NON-NLS-1$
		}
		if (input instanceof IPathEditorInput) {
			try {
				return "f:" + ((IPathEditorInput) input).getPath().toOSString(); //$NON-NLS-1$
			} catch (Throwable t) {
				return null;
			}
		}
		return null;
	}

	private static void load() {
		if (entries != null) {
			return;
		}
		entries = new ArrayList();
		String saved = node().get(KEY, ""); //$NON-NLS-1$
		String[] lines = saved.split("\n"); //$NON-NLS-1$
		for (int i = 0; i < lines.length && entries.size() < MAX; i++) {
			if (lines[i].length() > 2 && !entries.contains(lines[i])) {
				entries.add(lines[i]);
			}
		}
	}

	private static void save() {
		StringBuffer b = new StringBuffer();
		for (int i = 0; i < entries.size(); i++) {
			if (i > 0) {
				b.append('\n');
			}
			b.append(entries.get(i));
		}
		Preferences node = node();
		node.put(KEY, b.toString());
		try {
			node.flush();
		} catch (BackingStoreException e) {
			// kept in memory for this session
		}
	}

	private static Preferences node() {
		return new InstanceScope().getNode(NODE);
	}
}
