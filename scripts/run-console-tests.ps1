# Console / table / input field tests (dark theme jar only, no hscroll jar).
#   ci-before : readable colours and dark inputs switched off (-Declip.readablecolors=off,
#               -Declip.darkinputs=off) -> how it looked before this change
#   ci-after  : default settings
# Both open Long.java in the console test perspective (Task List + Error Log on the left,
# input/table test view on the right, two Console views at the bottom), write the colour
# dump twice (research\colors-<tag>.txt) and take a screenshot (research\shot-<tag>.png).
# Results: research\console-results.txt
$root = Split-Path -Parent $PSScriptRoot
$res = "$root\research\console-results.txt"
"CONSOLE TESTS $(Get-Date -Format o) cases: $($args -join ' ')" | Add-Content $res
$dark = "$root\dist\eclip.darktheme_1.0.0.jar"
$only = $args
foreach ($c in @(
        @{ tag = "ci-before"; vm = "-Declip.readablecolors=off;-Declip.darkinputs=off" },
        @{ tag = "ci-after";  vm = "" },
        @{ tag = "forms-before"; vm = "-Declip.readablecolors=off;-Declip.darkinputs=off"; forms = $true },
        @{ tag = "forms-after";  vm = ""; forms = $true },
        @{ tag = "xs-before"; vm = "-Declip.readablecolors=off;-Declip.darkinputs=off"; xsql = $true },
        @{ tag = "xs-after";  vm = ""; xsql = $true })) {
    if ($only.Count -gt 0 -and -not ($only -contains $c.tag)) { continue }
    $a = @("-NoProfile", "-ExecutionPolicy", "Bypass", "-File", "$root\scripts\run-editor-test.ps1",
        "-Tag", $c.tag, "-Ecl", "$root\xsql-test\eclipse", "-Project", "-Jar", $dark, "-HScroll", "none",
        "-DumpColors", "-Maximize")
    if ($c.xsql) {
        # WTP XML editor (its Highlighter is a LineStyleListener too: must stay untouched).
        # Workspace seeded like a real .xsql setup: *.xsql = XML, XML editor on its Source tab.
        $ws = "$root\test-ws-$($c.tag)"
        if (Test-Path $ws) { Remove-Item -Recurse -Force $ws }
        $s = "$ws\.metadata\.plugins\org.eclipse.core.runtime\.settings"
        New-Item -ItemType Directory -Force -Path $s | Out-Null
        "content-types/org.eclipse.core.runtime.xml/file-extensions=xsql`r`neclipse.preferences.version=1" |
            Set-Content "$s\org.eclipse.core.runtime.prefs" -Encoding ASCII
        "eclipse.preferences.version=1`r`nlastActivePage=1" | Set-Content "$s\org.eclipse.wst.xml.ui.prefs" -Encoding ASCII
        $a += @("-File", "$root\testproj\sample.xsql", "-ReuseWorkspaceOf", $c.tag, "-WaitSeconds", "70",
            "-EditorId", "org.eclipse.wst.xml.ui.internal.tabletree.XMLMultiPageEditorPart")
    } elseif ($c.forms) {
        # PDE plug-in manifest editor: a forms editor (sections, form text, links, text fields)
        $a += @("-File", "$root\testproj\forms\plugin.xml", "-EditorId", "org.eclipse.pde.ui.manifestEditor",
            "-WaitSeconds", "70")
    } else {
        $a += @("-File", "$root\testproj\Long.java", "-Perspective", "eclip.ssverify.consolePerspective",
            "-ConsoleTest", "-WaitSeconds", "95")
    }
    # PowerShell 5.1 drops empty arguments, so pass -ExtraVm only when there is one.
    if ($c.vm -ne "") { $a += @("-ExtraVm", $c.vm) }
    & powershell @a | Out-Null
    "== $($c.tag) (extra vm: '$($c.vm)')" | Add-Content $res
    Get-Content "$root\research\run-$($c.tag).txt" |
        Where-Object { $_ -match 'dropins:|eclip mentions|saved|verify javac|ABORT|idle cpu' } |
        ForEach-Object { "  $_" } | Add-Content $res
    $cf = "$root\research\colors-$($c.tag).txt"
    if (Test-Path $cf) { "  colours: $((Get-Content $cf).Count) lines" | Add-Content $res } else { "  (missing colours file)" | Add-Content $res }
}
# Leave no test Eclipse running (the real installation is never touched).
Get-CimInstance Win32_Process -Filter "Name='javaw.exe' OR Name='eclipse.exe' OR Name='eclipsec.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'eclip\\(xsql|cdt)-test|test-ws-' -or $_.ExecutablePath -match 'eclip\\(xsql|cdt)-test' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
"ALL DONE $(Get-Date -Format o)" | Add-Content $res
