package eclip.ssverify;

import java.io.IOException;

import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.console.ConsolePlugin;
import org.eclipse.ui.console.IConsole;
import org.eclipse.ui.console.IConsoleView;
import org.eclipse.ui.console.MessageConsole;
import org.eclipse.ui.console.MessageConsoleStream;

/**
 * TEST ONLY (never shipped). Two consoles written the way plug-ins write them:
 * <ul>
 * <li>"build console": its own dark background like the debug consoles (which get it
 * from the Console preferences), with the Ant console's default message colours:
 * information blue (0,0,255), debug black (0,0,0), error red, warning orange,
 * verbose green, plus a stream without a colour;</li>
 * <li>"framework console": no background of its own (like a framework's
 * MessageConsole), streams in blue, navy, black and without a colour.</li>
 * </ul>
 * Each is shown in its own Console view (primary and secondary) and pinned.
 */
final class ConsoleTest {

	static void open(IWorkbenchPage page) throws Exception {
		Display d = Display.getCurrent();
		MessageConsole build = new MessageConsole("build console (Ant colours)", null); //$NON-NLS-1$
		build.setBackground(new Color(d, 43, 43, 43));
		MessageConsole framework = new MessageConsole("framework console", null); //$NON-NLS-1$
		ConsolePlugin.getDefault().getConsoleManager().addConsoles(new IConsole[] { build, framework });

		write(build, null, new int[] { 0, 0, 255 }, "Buildfile: C:\\work\\demo\\build.xml"); //$NON-NLS-1$
		write(build, null, new int[] { 0, 0, 0 }, "Detected Java version: 1.6 in: C:\\Java\\jre6 (debug)"); //$NON-NLS-1$
		write(build, null, new int[] { 0, 0, 255 }, "compile:    [javac] Compiling 12 source files (info)"); //$NON-NLS-1$
		write(build, null, new int[] { 250, 100, 0 }, "    [javac] warning: [deprecation] Date(String) (warning)"); //$NON-NLS-1$
		write(build, null, new int[] { 255, 0, 0 }, "    [javac] error: cannot find symbol (error)"); //$NON-NLS-1$
		write(build, null, new int[] { 0, 200, 125 }, "    [copy] Copying 3 files (verbose)"); //$NON-NLS-1$
		write(build, null, null, "stream without a colour of its own"); //$NON-NLS-1$
		write(build, null, new int[] { 0, 0, 255 }, "BUILD SUCCESSFUL (info)"); //$NON-NLS-1$

		write(framework, null, new int[] { 0, 0, 255 }, "[framework] blue message (0,0,255)"); //$NON-NLS-1$
		write(framework, null, new int[] { 0, 0, 128 }, "[framework] navy message (0,0,128)"); //$NON-NLS-1$
		write(framework, null, new int[] { 0, 0, 0 }, "[framework] black message (0,0,0)"); //$NON-NLS-1$
		write(framework, null, null, "[framework] message without a colour"); //$NON-NLS-1$
		write(framework, null, new int[] { 120, 200, 255 }, "[framework] light blue message (already readable)"); //$NON-NLS-1$

		final IConsoleView first = (IConsoleView) page.showView(ConsoleTestPerspective.CONSOLE);
		final IConsoleView second = (IConsoleView) page.showView(ConsoleTestPerspective.CONSOLE, "eclip2", //$NON-NLS-1$
				IWorkbenchPage.VIEW_VISIBLE);
		// A Console view creates its pages for new consoles asynchronously, and display()
		// does nothing for a console without a page yet: choose and pin a little later.
		final MessageConsole buildRef = build, frameworkRef = framework;
		d.timerExec(1500, new Runnable() {
			public void run() {
				try {
					first.display(buildRef);
					first.setPinned(true);
					second.display(frameworkRef);
					second.setPinned(true);
				} catch (Throwable t) {
					// test helper only
				}
			}
		});
	}

	private static void write(MessageConsole console, Object unused, int[] rgb, String text) throws IOException {
		MessageConsoleStream s = console.newMessageStream();
		if (rgb != null) {
			s.setColor(new Color(Display.getCurrent(), rgb[0], rgb[1], rgb[2]));
		}
		s.println(text);
		s.close();
	}
}
