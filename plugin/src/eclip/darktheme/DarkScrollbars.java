package eclip.darktheme;

import org.eclipse.swt.internal.win32.OS;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Tree;

/**
 * Windows only: gives a control's native scroll bars the dark style Windows uses
 * itself (File Explorer, Notepad++, Windows Terminal) by switching the window to
 * the "DarkMode_Explorer" visual style with SetWindowTheme. That style is part of
 * Windows 10 version 1809 (build 17763) and later, including Windows 11; older
 * Windows has no dark scroll bars, so nothing is changed there.
 *
 * <p>Uses SWT's internal win32 bindings (32-bit signatures). Callers must catch
 * Throwable: on another SWT port or a 64-bit SWT this class fails to link, and the
 * caller then simply stops using it.</p>
 */
final class DarkScrollbars {

	/** First Windows build with the DarkMode_Explorer style (Windows 10 1809). */
	private static final int FIRST_DARK_BUILD = 17763;
	private static final char[] DARK_STYLE = "DarkMode_Explorer\0".toCharArray(); //$NON-NLS-1$
	private static final int KEY_WOW64_64KEY = 0x0100;

	private DarkScrollbars() {
	}

	/** True when this Windows version has dark scroll bars. */
	static boolean supported() {
		return windowsBuild() >= FIRST_DARK_BUILD;
	}

	/** Switches the scroll bars of {@code c} to the dark style and repaints them. */
	static void apply(Control c) {
		int hwnd = c.handle;
		darken(hwnd);
		if (c instanceof Tree) {
			// A Tree with columns keeps its scroll bars on an extra parent window
			// that SWT creates between the tree and its real parent.
			int owner = OS.GetParent(hwnd);
			Composite parent = c.getParent();
			if (owner != 0 && parent != null && owner != parent.handle) {
				darken(owner);
			}
		}
	}

	private static void darken(int hwnd) {
		if (hwnd == 0) {
			return;
		}
		OS.SetWindowTheme(hwnd, DARK_STYLE, null);
		OS.RedrawWindow(hwnd, null, 0, OS.RDW_FRAME | OS.RDW_INVALIDATE);
	}

	/**
	 * Windows build number from the registry. Unlike os.version, this is right
	 * even on old JREs that report Windows 10 as 6.2. Returns -1 when unknown.
	 */
	private static int windowsBuild() {
		char[] subKey = "SOFTWARE\\Microsoft\\Windows NT\\CurrentVersion\0".toCharArray(); //$NON-NLS-1$
		int[] key = new int[1];
		if (OS.RegOpenKeyExW(OS.HKEY_LOCAL_MACHINE, subKey, 0, OS.KEY_READ | KEY_WOW64_64KEY, key) != 0
				&& OS.RegOpenKeyExW(OS.HKEY_LOCAL_MACHINE, subKey, 0, OS.KEY_READ, key) != 0) {
			return -1;
		}
		try {
			char[] name = "CurrentBuildNumber\0".toCharArray(); //$NON-NLS-1$
			char[] data = new char[32];
			int[] type = new int[1];
			int[] size = new int[] { data.length * 2 };
			if (OS.RegQueryValueExW(key[0], name, 0, type, data, size) != 0) {
				return -1;
			}
			int build = 0;
			boolean digits = false;
			for (int i = 0; i < data.length && data[i] >= '0' && data[i] <= '9'; i++) {
				build = build * 10 + (data[i] - '0');
				digits = true;
			}
			return digits ? build : -1;
		} finally {
			OS.RegCloseKey(key[0]);
		}
	}
}
