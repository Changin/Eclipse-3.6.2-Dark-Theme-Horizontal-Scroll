# Regression runs for the black text change (DarkText, group box titles, tool bar text):
# the same scenes with the jar deployed before it (research\prev-text: the table cell version) and
# with the new jar, so that diff-widgets.ps1 can show where the window changed.
#   tr-wt-*  : widget test perspective (Problems with test markers, Properties, forms view, Java editor)
#   tr-pf-*  : PDE plug-in manifest editor (form pages with tables and trees)
#   tr-ci-*  : console test perspective
#   tr-xs-*  : WTP XML editor (.xsql), Source page
#   tr-nav-* : Package Explorer / Navigator / Project Explorer with coloured (decorated) files
#   tr-xd-*  : WTP XML editor (.xsql), Design page (a tree with columns and cell editors)
# Each: research\shot-<tag>.png, research\colors-<tag>.txt, research\run-<tag>.txt
# Results: research\text-regression.txt. Pass case tags as arguments to run only those.
$root = Split-Path -Parent $PSScriptRoot
$res = "$root\research\text-regression.txt"
"TEXT REGRESSION $(Get-Date -Format o) cases: $($args -join ' ')" | Add-Content $res
$jars = @{ prev = "$root\research\prev-text\eclip.darktheme_1.0.0.jar"; new = "$root\dist\eclip.darktheme_1.0.0.jar" }
$sel = "org.eclipse.jdt.ui.PackageExplorer,org.eclipse.ui.views.ResourceNavigator,org.eclipse.ui.navigator.ProjectExplorer"
$only = $args
foreach ($scene in @("wt", "pf", "ci", "xs", "nav", "xd")) {
    foreach ($which in @("prev", "new")) {
        $tag = "tr-$scene-$which"
        if ($only.Count -gt 0 -and -not ($only -contains $tag)) { continue }
        $a = @("-NoProfile", "-ExecutionPolicy", "Bypass", "-File", "$root\scripts\run-editor-test.ps1",
            "-Tag", $tag, "-Ecl", "$root\xsql-test\eclipse", "-Project", "-Jar", $jars[$which], "-HScroll", "none",
            "-DumpColors", "-Maximize")
        switch ($scene) {
            "wt" {
                $a += @("-File", "$root\testproj\Long.java", "-Perspective", "eclip.ssverify.widgetPerspective",
                    "-WaitSeconds", "80", "-ExtraVm", "-Declip.markers=true")
            }
            "pf" {
                $a += @("-File", "$root\testproj\forms\plugin.xml", "-EditorId", "org.eclipse.pde.ui.manifestEditor",
                    "-WaitSeconds", "75", "-ExtraVm", "-Declip.markers=true")
            }
            "ci" {
                $a += @("-File", "$root\testproj\Long.java", "-Perspective", "eclip.ssverify.consolePerspective",
                    "-ConsoleTest", "-WaitSeconds", "95", "-ExtraVm", "-Declip.none=1")
            }
            { $_ -eq "xs" -or $_ -eq "xd" } {
                # workspace seeded like a real .xsql setup (.xsql = XML); xs: Source page, xd: Design page
                # (a tree with columns and cell editors)
                $ws = "$root\test-ws-$tag"
                if (Test-Path $ws) { Remove-Item -Recurse -Force $ws }
                $s = "$ws\.metadata\.plugins\org.eclipse.core.runtime\.settings"
                New-Item -ItemType Directory -Force -Path $s | Out-Null
                "content-types/org.eclipse.core.runtime.xml/file-extensions=xsql`r`neclipse.preferences.version=1" |
                    Set-Content "$s\org.eclipse.core.runtime.prefs" -Encoding ASCII
                $page = if ($scene -eq "xd") { "0" } else { "1" }
                "eclipse.preferences.version=1`r`nlastActivePage=$page" | Set-Content "$s\org.eclipse.wst.xml.ui.prefs" -Encoding ASCII
                $a += @("-File", "$root\testproj\sample.xsql", "-ReuseWorkspaceOf", $tag, "-WaitSeconds", "70",
                    "-EditorId", "org.eclipse.wst.xml.ui.internal.tabletree.XMLMultiPageEditorPart", "-ExtraVm", "-Declip.none=1")
            }
            "nav" {
                $a += @("-File", "$root\testproj\navcolors\Normal.txt", "-ProjectFrom", "$root\testproj\navcolors",
                    "-Perspective", "eclip.ssverify.perspective", "-SelectIn", $sel, "-WaitSeconds", "95",
                    "-AddFile", "Blue3.txt", "-ExtraVm", "-Declip.none=1")
            }
        }
        & powershell @a | Out-Null
        "== $tag (jar: $($jars[$which]))" | Add-Content $res
        Get-Content "$root\research\run-$tag.txt" |
            Where-Object { $_ -match 'dropins:|darktheme jar|eclip mentions|saved|verify javac|ABORT|idle cpu' } |
            ForEach-Object { "  $_" } | Add-Content $res
        $cf = "$root\research\colors-$tag.txt"
        if (Test-Path $cf) { "  colours: $((Get-Content $cf).Count) lines" | Add-Content $res } else { "  (missing colours file)" | Add-Content $res }
    }
}
# Leave no test Eclipse running (the real installation is never touched).
Get-CimInstance Win32_Process -Filter "Name='javaw.exe' OR Name='eclipse.exe' OR Name='eclipsec.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'eclip\\(xsql|cdt)-test|test-ws-' -or $_.ExecutablePath -match 'eclip\\(xsql|cdt)-test' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
"ALL DONE $(Get-Date -Format o)" | Add-Content $res

