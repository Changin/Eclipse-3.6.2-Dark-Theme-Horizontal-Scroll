# Extracts the sources needed for the status line / group / text colour investigation.
$root = Split-Path -Parent $PSScriptRoot
$s = "$root\scripts\extract-src.ps1"
$r = "$root\research\extract-src.txt"
"EXTRACT $(Get-Date -Format o)" | Set-Content $r
& $s -Jar 'org.eclipse.ui.workbench.texteditor.source_3.6.1.r361_v20100714-0800.jar' -Match 'StatusLineContributionItem|StatusTextEditor|InfoForm'
& $s -Jar 'org.eclipse.jface.source_3.6.2.M20110210-1200.jar' -Match 'org/eclipse/jface/action/(StatusLine|StatusLineManager|StatusLineLayoutData|StatusLineContributionItem)\.java|org/eclipse/jface/resource/JFaceColors\.java'
& $s -Jar 'org.eclipse.ui.workbench.source_3.6.2.M20110210-1200.jar' -Match 'org/eclipse/ui/internal/(HeapStatus|WorkbenchWindow|TrimFrame|StandardTrim|progress/ProgressRegion|progress/ProgressAnimationItem|layout/TrimCommonUIHandle)\.java'
& $s -Jar 'org.eclipse.ui.forms.source_3.5.2.r36_v20100702.jar' -Match 'org/eclipse/ui/forms/widgets/(Section|ExpandableComposite|Form|FormToolkit|ScrolledForm)\.java|org/eclipse/ui/internal/forms/widgets/(FormHeading|TitleRegion)\.java|org/eclipse/ui/forms/FormColors\.java'
& $s -Jar 'org.eclipse.swt.win32.win32.x86.source_3.6.2.v3659c.jar' -Match 'org/eclipse/swt/custom/(StyledText|StyledTextRenderer|CLabel)\.java|org/eclipse/swt/widgets/(Control|Button|Label|Text|Composite|Display)\.java|org/eclipse/swt/graphics/GC\.java'
"BATCH DONE" | Add-Content $r
