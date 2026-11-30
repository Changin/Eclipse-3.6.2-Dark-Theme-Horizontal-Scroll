package eclip.ssverify;

import java.io.BufferedReader;
import java.io.FileReader;

import org.eclipse.core.filesystem.EFS;
import org.eclipse.core.filesystem.IFileStore;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IProjectDescription;
import org.eclipse.core.resources.IWorkspace;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.Path;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.ide.IDE;
import org.eclipse.ui.part.ISetSelectionTarget;
import org.eclipse.ui.texteditor.ITextEditor;

/**
 * TEST ONLY (never shipped). Opens a file so the dark editor can be screenshotted.
 * <ul>
 * <li>-Declip.openfile=&lt;path&gt;  file to open</li>
 * <li>-Declip.cproject=&lt;dir&gt;   instead, create a C project at dir (C nature, so CDT
 *     semantic highlighting runs; a C++ file also gets the C++ nature) and open
 *     dir/&lt;name of openfile&gt; inside it</li>
 * <li>-Declip.reveal=&lt;text&gt;     maximize window + editor, scroll to text</li>
 * <li>-Declip.cdthover=&lt;s&gt;       with reveal: s seconds later show CDT's source hover pop-up with C++</li>
 * <li>-Declip.perspective=&lt;id&gt;  switch to this perspective first</li>
 * <li>-Declip.maximize=true       maximize the window only</li>
 * <li>-Declip.selectin=&lt;ids&gt;    select the opened file in these views</li>
 * <li>-Declip.dumpcolors=&lt;file&gt; write tree item colours (TreeColorDump)</li>
 * <li>-Declip.wheeltarget=&lt;file&gt; Shift+wheel test target (WheelTarget)</li>
 * <li>-Declip.wheeltrees=&lt;ids&gt;  with wheeltarget: test these views' trees instead of the editor</li>
 * <li>-Declip.comparetest=&lt;file&gt; open a Text Compare editor and dump its colours (CompareTest)</li>
 * </ul>
 */
public class OpenFileStartup implements IStartup {

	public void earlyStartup() {
		final String path = System.getProperty("eclip.openfile"); //$NON-NLS-1$
		if (path == null || path.length() == 0) {
			return;
		}
		final IWorkbench wb = PlatformUI.getWorkbench();
		final Display d = wb.getDisplay();
		if (d == null || d.isDisposed()) {
			return;
		}
		// -Declip.paintlog=<file> : the colours each form part has when it is painted first
		final String paintLog = System.getProperty("eclip.paintlog"); //$NON-NLS-1$
		if (paintLog != null && paintLog.length() > 0) {
			d.asyncExec(new Runnable() {
				public void run() {
					FirstPaintLog.start(d, paintLog);
				}
			});
		}
		d.asyncExec(new Runnable() {
			public void run() {
				tryOpen(wb, d, path, 30);
			}
		});
	}

	private void tryOpen(final IWorkbench wb, final Display d, final String path, final int retries) {
		try {
			IWorkbenchWindow w = wb.getActiveWorkbenchWindow();
			IWorkbenchPage startPage = (w == null) ? null : w.getActivePage();
			if (startPage == null) {
				retry(wb, d, path, retries);
				return;
			}
			closeIntro(wb);
			// -Declip.extraperspectives=<id1,id2> : open these perspectives first, so the
			// perspective bar shows inactive buttons with text
			String extra = System.getProperty("eclip.extraperspectives"); //$NON-NLS-1$
			if (extra != null && extra.length() > 0) {
				String[] ids = extra.split(","); //$NON-NLS-1$
				for (int i = 0; i < ids.length; i++) {
					try {
						wb.showPerspective(ids[i].trim(), w);
					} catch (Throwable t) {
						// test helper only
					}
				}
			}
			// -Declip.perspective=<id> : switch to this perspective first
			String perspective = System.getProperty("eclip.perspective"); //$NON-NLS-1$
			if (perspective != null && perspective.length() > 0) {
				try {
					IWorkbenchPage switched = wb.showPerspective(perspective, w);
					if (switched != null) {
						startPage = switched;
					}
				} catch (Throwable t) {
					// test helper only
				}
			}
			final IWorkbenchPage page = startPage;
			final String reveal = System.getProperty("eclip.reveal"); //$NON-NLS-1$
			if ((reveal != null && reveal.length() > 0) || "true".equals(System.getProperty("eclip.maximize"))) { //$NON-NLS-1$ //$NON-NLS-2$
				w.getShell().setMaximized(true);
			}
			IEditorPart opened;
			IFile openedFile = null;
			String name = new Path(path).lastSegment();
			String editorId = System.getProperty("eclip.editorid"); //$NON-NLS-1$
			String projDir = System.getProperty("eclip.cproject"); //$NON-NLS-1$
			String plainDir = System.getProperty("eclip.project"); //$NON-NLS-1$
			// a Java project (its .classpath is written by the test script), for semantic highlighting
			String javaDir = System.getProperty("eclip.javaproject"); //$NON-NLS-1$
			if (projDir != null && projDir.length() > 0) {
				// a C++ file gets a C++ project (CDT: C nature plus C++ nature)
				String[] cNatures = name.matches(".*\\.(cpp|cc|cxx|hpp|hh)") //$NON-NLS-1$
					? new String[] { "org.eclipse.cdt.core.cnature", "org.eclipse.cdt.core.ccnature" } //$NON-NLS-1$ //$NON-NLS-2$
					: new String[] { "org.eclipse.cdt.core.cnature" }; //$NON-NLS-1$
				IFile file = projectFile(projDir, name, cNatures);
				openedFile = file;
				opened = open(page, file, editorId);
			} else if (javaDir != null && javaDir.length() > 0) {
				IFile file = projectFile(javaDir, name, new String[] { "org.eclipse.jdt.core.javanature" }); //$NON-NLS-1$
				openedFile = file;
				opened = open(page, file, editorId);
			} else if (plainDir != null && plainDir.length() > 0) {
				IFile file = projectFile(plainDir, name, new String[0]);
				openedFile = file;
				opened = open(page, file, editorId);
			} else {
				IFileStore fs = EFS.getLocalFileSystem().getStore(new Path(path));
				opened = IDE.openEditorOnFileStore(page, fs);
			}
			final IEditorPart part = opened;
			final IFile fileRef = openedFile;
			// Welcome can be re-shown by new intro content (CDT); close it once more later,
			// then optionally maximize the editor and reveal the requested text.
			d.timerExec(4000, new Runnable() {
				public void run() {
					try {
						closeIntro(wb);
						ITextEditor te = null;
						if (part instanceof ITextEditor) {
							te = (ITextEditor) part;
						} else if (part != null) {
							Object a = part.getAdapter(ITextEditor.class);
							if (a instanceof ITextEditor) {
								te = (ITextEditor) a;
							} else if (part instanceof org.eclipse.ui.part.MultiPageEditorPart) {
								// e.g. the WTP XML editor: use its selected (Source) page
								Object sel = ((org.eclipse.ui.part.MultiPageEditorPart) part).getSelectedPage();
								if (sel instanceof ITextEditor) {
									te = (ITextEditor) sel;
								}
							}
						}
						// -Declip.caretline=<n> : put the caret on line n (the status line shows "n : 1"),
						// and 12 s later on line n + 1, so the editor's status fields change after the theme
						String caretLine = System.getProperty("eclip.caretline"); //$NON-NLS-1$
						if (caretLine != null && caretLine.length() > 0 && te != null) {
							final ITextEditor editor = te;
							final int line = Integer.parseInt(caretLine);
							moveCaret(page, part, editor, line);
							// a second Java file in the same kind of editor (9 s), then back (12 s): switching
							// between editors of one kind sets all status fields ("Writable", "Smart Insert",
							// position) again on the same labels, as when the user changes editor tabs
							d.timerExec(9000, new Runnable() {
								public void run() {
									try {
										if (fileRef != null) {
											IFile other = fileRef.getProject().getFile("Other.java"); //$NON-NLS-1$
											if (!other.exists()) {
												other.create(new java.io.ByteArrayInputStream(
														"public class Other {\n\tint value;\n}\n".getBytes()), true, null); //$NON-NLS-1$
											}
											IDE.openEditor(page, other, part.getSite().getId(), true);
										}
									} catch (Throwable t) {
										// test helper only
									}
								}
							});
							d.timerExec(12000, new Runnable() {
								public void run() {
									moveCaret(page, part, editor, line + 1);
								}
							});
						}
						// -Declip.perspectivebarwidth=<px> : a wider perspective bar, so the buttons of
						// inactive perspectives show their names
						String barWidth = System.getProperty("eclip.perspectivebarwidth"); //$NON-NLS-1$
						if (barWidth != null && barWidth.length() > 0) {
							widenPerspectiveBar(page.getWorkbenchWindow().getShell(), Integer.parseInt(barWidth));
						}
						// -Declip.consoletest=true : two test consoles in two Console views
						if ("true".equals(System.getProperty("eclip.consoletest"))) { //$NON-NLS-1$ //$NON-NLS-2$
							try {
								ConsoleTest.open(page);
							} catch (Throwable t) {
								// test helper only
							}
						}
						// -Declip.markers=true : problem markers on the opened file (Problems view rows)
						if ("true".equals(System.getProperty("eclip.markers")) && fileRef != null) { //$NON-NLS-1$ //$NON-NLS-2$
							try {
								String[] msgs = { "Test error: unresolved symbol", "Test error: missing bracket", //$NON-NLS-1$ //$NON-NLS-2$
										"Test warning: unused value", "Test warning: deprecated call" }; //$NON-NLS-1$ //$NON-NLS-2$
								for (int i = 0; i < msgs.length; i++) {
									org.eclipse.core.resources.IMarker m = fileRef.createMarker(org.eclipse.core.resources.IMarker.PROBLEM);
									m.setAttribute(org.eclipse.core.resources.IMarker.MESSAGE, msgs[i]);
									m.setAttribute(org.eclipse.core.resources.IMarker.SEVERITY, i < 2
											? org.eclipse.core.resources.IMarker.SEVERITY_ERROR
											: org.eclipse.core.resources.IMarker.SEVERITY_WARNING);
									m.setAttribute(org.eclipse.core.resources.IMarker.LINE_NUMBER, i + 3);
								}
							} catch (Throwable t) {
								// test helper only
							}
						}
						// -Declip.iotest=true : in the IO table test view, start editing a cell (6 s) and
						// let the "framework" set its colours again (12 s), see IoTableTestView
						if ("true".equals(System.getProperty("eclip.iotest"))) { //$NON-NLS-1$ //$NON-NLS-2$
							final IViewPart io = page.findView(IoTableTestView.ID);
							if (io instanceof IoTableTestView) {
								d.timerExec(6000, new Runnable() {
									public void run() {
										try {
											page.activate(io);
											((IoTableTestView) io).editA();
										} catch (Throwable t) {
											// test helper only
										}
									}
								});
								d.timerExec(12000, new Runnable() {
									public void run() {
										try {
											((IoTableTestView) io).refreshB();
										} catch (Throwable t) {
											// test helper only
										}
									}
								});
								// -Declip.iolist=<png> : open the drop-down list of table B's last combo box
								// (36 s), save its colours and a picture of it (39 s), close it again
								final String listShot = System.getProperty("eclip.iolist"); //$NON-NLS-1$
								if (listShot != null && listShot.length() > 0) {
									d.timerExec(36000, new Runnable() {
										public void run() {
											try {
												((IoTableTestView) io).dropB(true);
											} catch (Throwable t) {
												// test helper only
											}
										}
									});
									d.timerExec(39000, new Runnable() {
										public void run() {
											try {
												((IoTableTestView) io).saveListB(listShot);
											} catch (Throwable t) {
												// test helper only
											} finally {
												try {
													((IoTableTestView) io).dropB(false);
												} catch (Throwable t) {
													// test helper only
												}
											}
										}
									});
								}
							}
						}
						// -Declip.comparetest=<file> : a maximized Text Compare editor (see CompareTest)
						String compareDump = System.getProperty("eclip.comparetest"); //$NON-NLS-1$
						if (compareDump != null && compareDump.length() > 0) {
							try {
								CompareTest.open(d, page, compareDump, "true".equals(System.getProperty("eclip.compare3"))); //$NON-NLS-1$ //$NON-NLS-2$
							} catch (Throwable t) {
								// test helper only
							}
						}
						// -Declip.dropdown / reopenviews / closeafter (see WidgetChecks)
						try {
							WidgetChecks.start(d, page);
						} catch (Throwable t) {
							// test helper only
						}
						// -Declip.showviews=id1,id2 : open these views and keep them visible
						// (the editor is then not maximized).
						String views = System.getProperty("eclip.showviews"); //$NON-NLS-1$
						boolean showViews = views != null && views.length() > 0;
						if (showViews) {
							String[] ids = views.split(","); //$NON-NLS-1$
							for (int i = 0; i < ids.length; i++) {
								try {
									page.showView(ids[i].trim(), null, IWorkbenchPage.VIEW_VISIBLE);
								} catch (Throwable t) {
									// test helper only
								}
							}
						}
						if (reveal != null && reveal.length() > 0 && te != null) {
							if (!showViews) {
								page.setPartState(page.getReference(part), IWorkbenchPage.STATE_MAXIMIZED);
							}
							page.activate(part);
							int offset = indexOf(path, reveal);
							if (offset >= 0) {
								te.selectAndReveal(offset, 0);
							}
						}
						// -Declip.openmore=<name>,<name> : open these files of the project too, then the first
						// file again (so they are the recent files before it)
						String more = System.getProperty("eclip.openmore"); //$NON-NLS-1$
						if (more != null && more.length() > 0 && fileRef != null) {
							String[] names = more.split(","); //$NON-NLS-1$
							for (int i = 0; i < names.length; i++) {
								try {
									IDE.openEditor(page, fileRef.getProject().getFile(names[i].trim()), true);
								} catch (Throwable t) {
									// test helper only
								}
							}
							if (part != null) {
								page.activate(part);
							}
						}
						// -Declip.command=<id>@<seconds> : run this command that many seconds later
						String cmd = System.getProperty("eclip.command"); //$NON-NLS-1$
						if (cmd != null && cmd.indexOf('@') > 0) {
							final String cmdId = cmd.substring(0, cmd.indexOf('@'));
							d.timerExec(Integer.parseInt(cmd.substring(cmd.indexOf('@') + 1)) * 1000, new Runnable() {
								public void run() {
									try {
										org.eclipse.ui.handlers.IHandlerService hs = (org.eclipse.ui.handlers.IHandlerService)
											wb.getService(org.eclipse.ui.handlers.IHandlerService.class);
										hs.executeCommand(cmdId, null);
										hoverLog("command ran: " + cmdId); //$NON-NLS-1$
									} catch (Throwable t) {
										hoverLog("command failed: " + t); //$NON-NLS-1$
									}
								}
							});
						}
						// -Declip.cycletest=<seconds> : in the "Recent Files" pop-up press Ctrl+E twice, then
						// let go of Ctrl, and write what is selected and which editor is active after that
						String cycleTest = System.getProperty("eclip.cycletest"); //$NON-NLS-1$
						if (cycleTest != null && cycleTest.length() > 0) {
							d.timerExec(Integer.parseInt(cycleTest) * 1000, new Runnable() {
								public void run() {
									runCycleTest(d, page);
								}
							});
						}
						// -Declip.realhover=<text>|<text>... : -Declip.realhoverdelay seconds later (default 30),
						// show the editor's own hover for each text, as when the mouse rests on it: the hover
						// the editor picks, its information and its pop-up control (the hover manager is left
						// out, so the pop-ups stay open for the screenshot also when the window is not active)
						final String realHover = System.getProperty("eclip.realhover"); //$NON-NLS-1$
						if (realHover != null && realHover.length() > 0 && te != null) {
							final ITextEditor hoverEditor = te;
							d.timerExec(Integer.getInteger("eclip.realhoverdelay", 30).intValue() * 1000, new Runnable() { //$NON-NLS-1$
								public void run() {
									showRealHovers(hoverEditor, realHover.split("\\|")); //$NON-NLS-1$
								}
							});
						}
						// -Declip.cdthover=<seconds> : that many seconds later, show the pop-up that the C/C++
						// editor shows when the mouse rests on a name (CDT's source hover control) with a piece
						// of C++. Made directly, without the hover manager, so it stays open for the screenshot
						// also when the test window is not the active window (a real hover closes then).
						String cdtHover = System.getProperty("eclip.cdthover"); //$NON-NLS-1$
						if (cdtHover != null && cdtHover.length() > 0) {
							hoverLog("scheduled " + System.currentTimeMillis()); //$NON-NLS-1$
							final Shell hoverParent = page.getWorkbenchWindow().getShell();
							d.timerExec(Integer.parseInt(cdtHover) * 1000, new Runnable() {
								public void run() {
									try {
										Class c = org.eclipse.core.runtime.Platform.getBundle("org.eclipse.cdt.ui").loadClass( //$NON-NLS-1$
											"org.eclipse.cdt.internal.ui.text.c.hover.SourceViewerInformationControl"); //$NON-NLS-1$
										org.eclipse.jface.text.IInformationControl ic = (org.eclipse.jface.text.IInformationControl)
											c.getConstructor(new Class[] { Shell.class, boolean.class, int.class, String.class })
												.newInstance(new Object[] { hoverParent, Boolean.FALSE,
													Integer.valueOf(org.eclipse.swt.SWT.LEFT_TO_RIGHT), "Press 'F2' for focus" }); //$NON-NLS-1$
										ic.setInformation("static int add_item(u32 id, const char *name) {\n" //$NON-NLS-1$
											+ "    if (g_total >= MAX_ITEMS) {\n" //$NON-NLS-1$
											+ "        return -1;               // TODO: grow the buffer\n" //$NON-NLS-1$
											+ "    }\n    sdk_print(name);\n" //$NON-NLS-1$
											+ "    g_total += SQUARE(id) + 0x1F;  /* sum */\n" //$NON-NLS-1$
											+ "    return g_total;\n}"); //$NON-NLS-1$
										ic.setSize(600, 200);
										ic.setLocation(new org.eclipse.swt.graphics.Point(700, 560));
										ic.setVisible(true);
										hoverLog("shown " + System.currentTimeMillis()); //$NON-NLS-1$
									} catch (Throwable t) {
										hoverLog("failed: " + t); //$NON-NLS-1$
									}
								}
							});
						}
						// -Declip.selectin=id1,id2 : select the opened file in these views
						// (expands the project) and tag their trees for the colour dump.
						String selectIn = System.getProperty("eclip.selectin"); //$NON-NLS-1$
						final String[] selectIds = selectIn == null || selectIn.length() == 0
								? new String[0] : selectIn.split(","); //$NON-NLS-1$
						for (int i = 0; i < selectIds.length; i++) {
							try {
								IViewPart v = page.findView(selectIds[i].trim());
								if (v instanceof ISetSelectionTarget && fileRef != null) {
									((ISetSelectionTarget) v).selectReveal(new StructuredSelection(fileRef));
								}
							} catch (Throwable t) {
								// test helper only
							}
						}
						// -Declip.addfile=<name> : create this file in the project later on, so
						// a colour that arrives after the trees are shown is checked too.
						final String addFile = System.getProperty("eclip.addfile"); //$NON-NLS-1$
						if (addFile != null && addFile.length() > 0 && fileRef != null) {
							d.timerExec(31000, new Runnable() {
								public void run() {
									try {
										IFile f = fileRef.getProject().getFile(addFile);
										if (!f.exists()) {
											f.create(new java.io.ByteArrayInputStream("added later\n".getBytes()), true, null); //$NON-NLS-1$
										}
									} catch (Throwable t) {
										// test helper only
									}
								}
							});
						}
						// -Declip.wheeltarget=<file> : Shift+wheel test target (see WheelTarget);
						// with -Declip.wheeltrees=<view ids> the targets are those views' trees
						final String wheelPath = System.getProperty("eclip.wheeltarget"); //$NON-NLS-1$
						if (wheelPath != null && wheelPath.length() > 0) {
							final Shell wheelShell = page.getWorkbenchWindow().getShell();
							final String wheelTrees = System.getProperty("eclip.wheeltrees"); //$NON-NLS-1$
							d.timerExec(20000, new Runnable() {
								public void run() {
									if (wheelTrees != null && wheelTrees.length() > 0) {
										WheelTarget.startTrees(d, page, wheelPath, wheelTrees);
									} else {
										WheelTarget.start(d, wheelShell, wheelPath);
									}
								}
							});
						}
						// -Declip.dumptoolbars=<file> : show one drop-down button as hot (no mouse
						// needed) and write the tool bars' item positions twice
						final String tbPath = System.getProperty("eclip.dumptoolbars"); //$NON-NLS-1$
						if (tbPath != null && tbPath.length() > 0) {
							final Shell tbShell = page.getWorkbenchWindow().getShell();
							int[] tbDelays = { 25000, 55000 };
							for (int i = 0; i < tbDelays.length; i++) {
								final String label = "t+" + (4 + tbDelays[i] / 1000) + "s"; //$NON-NLS-1$ //$NON-NLS-2$
								d.timerExec(tbDelays[i], new Runnable() {
									public void run() {
										String hot = ToolBarDump.setHot(tbShell);
										ToolBarDump.dump(tbShell, tbPath, label + " " + hot); //$NON-NLS-1$
									}
								});
							}
						}
						// -Declip.dumpcolors=<file> : write the trees' item colours twice
						final String dumpPath = System.getProperty("eclip.dumpcolors"); //$NON-NLS-1$
						if (dumpPath != null && dumpPath.length() > 0) {
							final Shell shell = page.getWorkbenchWindow().getShell();
							int[] delays = { 25000, 55000 };
							for (int i = 0; i < delays.length; i++) {
								final String label = "t+" + (4 + delays[i] / 1000) + "s"; //$NON-NLS-1$ //$NON-NLS-2$
								d.timerExec(delays[i], new Runnable() {
									public void run() {
										tagTrees(page, selectIds);
										TreeColorDump.dump(shell, dumpPath, label);
									}
								});
							}
						}
					} catch (Throwable t) {
						// test helper only
					}
				}
			});
		} catch (Throwable t) {
			retry(wb, d, path, retries);
		}
	}

	/** Gives the right part of the top trim (the perspective bar) the width px. */
	private static void widenPerspectiveBar(Control c, int px) {
		if (c instanceof org.eclipse.swt.custom.CBanner) {
			((org.eclipse.swt.custom.CBanner) c).setRightWidth(px);
			((org.eclipse.swt.custom.CBanner) c).layout(true, true);
			return;
		}
		if (c instanceof org.eclipse.swt.widgets.Composite) {
			Control[] kids = ((org.eclipse.swt.widgets.Composite) c).getChildren();
			for (int i = 0; i < kids.length; i++) {
				widenPerspectiveBar(kids[i], px);
			}
		}
	}

	/** Activates the editor and puts its caret at the start of line (1-based). */
	private static void moveCaret(IWorkbenchPage page, IEditorPart part, ITextEditor editor, int line) {
		try {
			page.activate(part);
			org.eclipse.jface.text.IDocument doc = editor.getDocumentProvider().getDocument(editor.getEditorInput());
			editor.selectAndReveal(doc.getLineOffset(Math.min(line, doc.getNumberOfLines()) - 1), 0);
		} catch (Throwable t) {
			// test helper only
		}
	}

	/** Marks each view's tree with the view id (data key eclip.test.view). */
	private static void tagTrees(IWorkbenchPage page, String[] ids) {
		for (int i = 0; i < ids.length; i++) {
			try {
				IViewPart v = page.findView(ids[i].trim());
				ISelectionProvider sp = v == null ? null : v.getSite().getSelectionProvider();
				if (sp instanceof Viewer) {
					Control c = ((Viewer) sp).getControl();
					if (c != null && !c.isDisposed()) {
						c.setData("eclip.test.view", ids[i].trim()); //$NON-NLS-1$
					}
				}
			} catch (Throwable t) {
				// test helper only
			}
		}
	}

	private static IEditorPart open(IWorkbenchPage page, IFile file, String editorId) throws Exception {
		if (editorId != null && editorId.length() > 0) {
			return IDE.openEditor(page, file, editorId);
		}
		return IDE.openEditor(page, file);
	}

	/** See -Declip.cycletest. */
	private static void runCycleTest(Display d, IWorkbenchPage page) {
		try {
			Shell[] shells = d.getShells();
			Shell popup = null;
			for (int i = 0; i < shells.length; i++) {
				if ("Recent Files".equals(shells[i].getText()) && !shells[i].isDisposed()) { //$NON-NLS-1$
					popup = shells[i];
				}
			}
			if (popup == null) {
				hoverLog("cycle: no pop-up"); //$NON-NLS-1$
				return;
			}
			org.eclipse.swt.widgets.Text field = null;
			org.eclipse.swt.widgets.Table table = null;
			Control[] kids = popup.getChildren();
			for (int i = 0; i < kids.length; i++) {
				if (kids[i] instanceof org.eclipse.swt.widgets.Text) {
					field = (org.eclipse.swt.widgets.Text) kids[i];
				} else if (kids[i] instanceof org.eclipse.swt.widgets.Table) {
					table = (org.eclipse.swt.widgets.Table) kids[i];
				}
			}
			hoverLog("cycle: start selection " + selected(table)); //$NON-NLS-1$
			for (int k = 0; k < 2; k++) {
				org.eclipse.swt.widgets.Event e = new org.eclipse.swt.widgets.Event();
				e.keyCode = 'e';
				e.character = (char) 5; // Ctrl+E
				e.stateMask = org.eclipse.swt.SWT.CTRL;
				field.notifyListeners(org.eclipse.swt.SWT.KeyDown, e);
				hoverLog("cycle: after Ctrl+E selection " + selected(table)); //$NON-NLS-1$
			}
			org.eclipse.swt.widgets.Event up = new org.eclipse.swt.widgets.Event();
			up.keyCode = org.eclipse.swt.SWT.CTRL;
			up.stateMask = org.eclipse.swt.SWT.CTRL;
			field.notifyListeners(org.eclipse.swt.SWT.KeyUp, up);
			IEditorPart active = page.getActiveEditor();
			hoverLog("cycle: pop-up closed " + popup.isDisposed() + ", active editor " //$NON-NLS-1$
				+ (active == null ? "none" : active.getTitle())); //$NON-NLS-1$
		} catch (Throwable t) {
			hoverLog("cycle: failed " + t); //$NON-NLS-1$
		}
	}

	private static String selected(org.eclipse.swt.widgets.Table table) {
		int i = table.getSelectionIndex();
		return i + " " + (i >= 0 ? table.getItem(i).getText() : ""); //$NON-NLS-1$ //$NON-NLS-2$
	}

	/** Shows the editor's own hover pop-up for the first occurrence of each text (see -Declip.realhover). */
	private static void showRealHovers(ITextEditor editor, String[] texts) {
		try {
			Object target = editor.getAdapter(org.eclipse.jface.text.ITextOperationTarget.class);
			if (!(target instanceof org.eclipse.jface.text.TextViewer)) {
				hoverLog("no text viewer: " + target); //$NON-NLS-1$
				return;
			}
			org.eclipse.jface.text.TextViewer viewer = (org.eclipse.jface.text.TextViewer) target;
			String content = viewer.getDocument().get();
			java.lang.reflect.Method getHover = org.eclipse.jface.text.TextViewer.class.getDeclaredMethod(
				"getTextHover", new Class[] { int.class, int.class }); //$NON-NLS-1$
			getHover.setAccessible(true);
			int y = 100;
			for (int i = 0; i < texts.length; i++) {
				// "Counter::^create": the hover is asked for at the ^ inside the text (default: its start)
				int mark = texts[i].indexOf('^');
				int offset = content.indexOf(texts[i].replace("^", "")); //$NON-NLS-1$ //$NON-NLS-2$
				if (offset >= 0 && mark > 0) {
					offset += mark;
				}
				if (offset < 0) {
					hoverLog("not found: " + texts[i]); //$NON-NLS-1$
					continue;
				}
				// the hover for no modifier key (CDT registers it for state mask 0), else the default one
				org.eclipse.jface.text.ITextHover hover = (org.eclipse.jface.text.ITextHover) getHover.invoke(viewer,
					new Object[] { Integer.valueOf(offset), Integer.valueOf(0) });
				if (hover == null) {
					hover = (org.eclipse.jface.text.ITextHover) getHover.invoke(viewer,
						new Object[] { Integer.valueOf(offset), Integer.valueOf(org.eclipse.jface.text.ITextViewerExtension2.DEFAULT_HOVER_STATE_MASK) });
				}
				if (hover == null) {
					hoverLog("no hover: " + texts[i]); //$NON-NLS-1$
					continue;
				}
				org.eclipse.jface.text.IRegion region = hover.getHoverRegion(viewer, offset);
				Object info = hover instanceof org.eclipse.jface.text.ITextHoverExtension2
					? ((org.eclipse.jface.text.ITextHoverExtension2) hover).getHoverInfo2(viewer, region)
					: hover.getHoverInfo(viewer, region);
				if (info == null) {
					hoverLog("no information: " + texts[i]); //$NON-NLS-1$
					continue;
				}
				org.eclipse.jface.text.IInformationControlCreator creator = hover instanceof org.eclipse.jface.text.ITextHoverExtension
					? ((org.eclipse.jface.text.ITextHoverExtension) hover).getHoverControlCreator() : null;
				Shell shell = viewer.getControl().getShell();
				org.eclipse.jface.text.IInformationControl ic = creator != null ? creator.createInformationControl(shell)
					: new org.eclipse.jface.text.DefaultInformationControl(shell);
				if (ic instanceof org.eclipse.jface.text.IInformationControlExtension2) {
					((org.eclipse.jface.text.IInformationControlExtension2) ic).setInput(info);
				} else {
					ic.setInformation(info.toString());
				}
				org.eclipse.swt.graphics.Point size = ic.computeSizeHint();
				int w = Math.min(Math.max(size.x, 200), 760);
				int h = Math.min(Math.max(size.y, 40), 320);
				ic.setSize(w, h);
				ic.setLocation(new org.eclipse.swt.graphics.Point(900, y));
				ic.setVisible(true);
				hoverLog("shown '" + texts[i] + "' by " + hover.getClass().getName() + " in " + ic.getClass().getName() //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
					+ " at 900," + y + " " + w + "x" + h); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
				y += h + 20;
			}
		} catch (Throwable t) {
			hoverLog("failed: " + t); //$NON-NLS-1$
		}
	}

	/** -Declip.cdthoverlog=&lt;file&gt; : what became of the -Declip.cdthover pop-up. */
	private static void hoverLog(String line) {
		String file = System.getProperty("eclip.cdthoverlog"); //$NON-NLS-1$
		if (file == null || file.length() == 0) {
			return;
		}
		try {
			java.io.FileWriter w = new java.io.FileWriter(file, true);
			w.write(line + "\n"); //$NON-NLS-1$
			w.close();
		} catch (Throwable t) {
			// test helper only
		}
	}

	/** Creates (once) project "demo" located at dir with the given natures and returns dir/name. */
	private static IFile projectFile(String dir, String name, String[] natures) throws Exception {
		IWorkspace ws = ResourcesPlugin.getWorkspace();
		IProject p = ws.getRoot().getProject("demo"); //$NON-NLS-1$
		if (!p.exists()) {
			IProjectDescription desc = ws.newProjectDescription("demo"); //$NON-NLS-1$
			desc.setLocation(new Path(dir));
			desc.setNatureIds(natures);
			p.create(desc, null);
		}
		if (!p.isOpen()) {
			p.open(null);
		}
		// A workspace reused after a test run that was stopped (not shut down) can come back with
		// the project but without its natures: set them again.
		if (natures.length > 0) {
			IProjectDescription desc = p.getDescription();
			if (!java.util.Arrays.asList(desc.getNatureIds()).containsAll(java.util.Arrays.asList(natures))) {
				desc.setNatureIds(natures);
				p.setDescription(desc, null);
			}
		}
		return p.getFile(name);
	}

	private void retry(final IWorkbench wb, final Display d, final String path, final int retries) {
		if (retries > 0) {
			d.timerExec(500, new Runnable() {
				public void run() {
					tryOpen(wb, d, path, retries - 1);
				}
			});
		}
	}

	private static void closeIntro(IWorkbench wb) {
		org.eclipse.ui.intro.IIntroPart intro = wb.getIntroManager().getIntro();
		if (intro != null) {
			wb.getIntroManager().closeIntro(intro);
		}
	}

	/** Character offset of {@code text} in the file (the editor document matches the file). */
	private static int indexOf(String path, String text) throws Exception {
		StringBuffer sb = new StringBuffer();
		BufferedReader r = new BufferedReader(new FileReader(path));
		try {
			int c;
			while ((c = r.read()) != -1) {
				sb.append((char) c);
			}
		} finally {
			r.close();
		}
		return sb.toString().indexOf(text);
	}
}
