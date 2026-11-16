# Shift + wheel horizontal scroll tests (separate plugin eclip.hscroll_1.0.0.jar).
#   hs-base  : Java editor, dark theme only (no hscroll jar)  -> Shift+wheel must do nothing
#   hs-java  : Java editor, dark theme + hscroll              -> sideways scrolling
#   hs-alone : Java editor, hscroll only (no dark theme)      -> works without the dark theme
#   hs-xsql  : .xsql in the WTP XML editor, dark + hscroll    (workspace seeded like a real .xsql
#              setup: *.xsql registered as XML, XML editor opens on its Source tab)
#   hs-c     : .c in the CDT editor (cdt-test copy), dark + hscroll
#   hs-off   : hscroll jar present but switched off the way Preferences > General > Startup and
#              Shutdown does it (PLUGINS_NOT_ACTIVATED_ON_STARTUP) -> must behave like hs-base
# Results: research\hscroll-results.txt (+ run-, wheel-, wheel-*-target/final, shot-<tag>)
$root = Split-Path -Parent $PSScriptRoot
$res = "$root\research\hscroll-results.txt"
"HSCROLL TESTS $(Get-Date -Format o) cases: $($args -join ' ')" | Add-Content $res
$dark = "$root\dist\eclip.darktheme_1.0.0.jar"
$hs = "$root\dist\eclip.hscroll_1.0.0.jar"
$xml = "org.eclipse.wst.xml.ui.internal.tabletree.XMLMultiPageEditorPart"

function SeedXsql([string]$tag) {
    $ws = "$root\test-ws-$tag"
    if (Test-Path $ws) { Remove-Item -Recurse -Force $ws }
    $s = "$ws\.metadata\.plugins\org.eclipse.core.runtime\.settings"
    New-Item -ItemType Directory -Force -Path $s | Out-Null
    "content-types/org.eclipse.core.runtime.xml/file-extensions=xsql`r`neclipse.preferences.version=1" |
        Set-Content "$s\org.eclipse.core.runtime.prefs" -Encoding ASCII
    "eclipse.preferences.version=1`r`nlastActivePage=1" | Set-Content "$s\org.eclipse.wst.xml.ui.prefs" -Encoding ASCII
}

$only = $args
foreach ($c in @(
        @{ tag = "hs-base";  file = "Long.java"; jar = $dark;  hs = "none"; expect = "baseline"; ecl = "xsql-test" },
        @{ tag = "hs-java";  file = "Long.java"; jar = $dark;  hs = $hs;    expect = "plugin";   ecl = "xsql-test" },
        @{ tag = "hs-alone"; file = "Long.java"; jar = "none"; hs = $hs;    expect = "plugin";   ecl = "xsql-test" },
        @{ tag = "hs-xsql";  file = "wide.xsql"; jar = $dark;  hs = $hs;    expect = "plugin";   ecl = "xsql-test"; editor = $xml; seed = $true },
        @{ tag = "hs-c";     file = "wide.c";    jar = $dark;  hs = $hs;    expect = "plugin";   ecl = "cdt-test" },
        @{ tag = "hs-off";   file = "Long.java"; jar = $dark;  hs = $hs;    expect = "baseline"; ecl = "xsql-test"; pc = "$root\scripts\pc-hscroll-off.ini" })) {
    if ($only.Count -gt 0 -and -not ($only -contains $c.tag)) { continue }
    $a = @("-NoProfile", "-ExecutionPolicy", "Bypass", "-File", "$root\scripts\run-editor-test.ps1",
        "-Tag", $c.tag, "-Ecl", "$root\$($c.ecl)\eclipse", "-File", "$root\testproj\$($c.file)", "-Project",
        "-Jar", $c.jar, "-HScroll", $c.hs, "-Maximize", "-WheelTest", "-WheelExpect", $c.expect, "-WaitSeconds", "120")
    if ($c.editor) { $a += @("-EditorId", $c.editor) }
    if ($c.seed) { SeedXsql $c.tag; $a += @("-ReuseWorkspaceOf", $c.tag) }
    if ($c.pc) { $a += @("-PluginCustomization", $c.pc) }
    & powershell @a | Out-Null
    "== $($c.tag) ($($c.file), expect $($c.expect))" | Add-Content $res
    Get-Content "$root\research\run-$($c.tag).txt" |
        Where-Object { $_ -match 'dropins:|plugin customization|eclip mentions|s a v e d|saved|verify javac|ABORT|idle cpu|wheel test' } |
        ForEach-Object { "  $_" } | Add-Content $res
    foreach ($f in @("$root\research\wheel-$($c.tag).txt", "$root\research\wheel-$($c.tag)-target.txt.final")) {
        if (Test-Path $f) {
            "  --- $(Split-Path $f -Leaf) ---" | Add-Content $res
            Get-Content $f | ForEach-Object { "  $_" } | Add-Content $res
        } else { "  (missing $(Split-Path $f -Leaf))" | Add-Content $res }
    }
}
# Leave no test Eclipse running (the real installation is never touched).
Get-CimInstance Win32_Process -Filter "Name='javaw.exe' OR Name='eclipse.exe' OR Name='eclipsec.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'eclip\\(xsql|cdt)-test|test-ws-' -or $_.ExecutablePath -match 'eclip\\(xsql|cdt)-test' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
"ALL DONE $(Get-Date -Format o)" | Add-Content $res
