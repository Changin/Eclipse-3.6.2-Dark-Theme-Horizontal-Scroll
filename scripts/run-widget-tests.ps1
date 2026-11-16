# Tests for dark column titles / grid lines / frames, date fields, sliders, buttons and forms.
#   wt-prev  : the jar deployed before this change (research\prev) -> how it looked before
#   wt-off   : the new jar with all new parts switched off (-Declip.darktables=off ...)
#   wt-after : the new jar, default settings
#     (widget test perspective: widget view left, forms view right, Problems with test
#      markers and Properties under the Java editor showing Long.java)
#   pf-prev / pf-after : PDE plug-in manifest editor (a real form page) + Problems view
# Each: research\shot-<tag>.png, research\colors-<tag>.txt, research\run-<tag>.txt
# Results: research\widget-results.txt. Pass case tags as arguments to run only those.
$root = Split-Path -Parent $PSScriptRoot
$res = "$root\research\widget-results.txt"
"WIDGET TESTS $(Get-Date -Format o) cases: $($args -join ' ')" | Add-Content $res
$new = "$root\dist\eclip.darktheme_1.0.0.jar"
$prev = "$root\research\prev\eclip.darktheme_1.0.0.jar"
$offVm = "-Declip.darktables=off;-Declip.darkframes=off;-Declip.darkcontrols=off;-Declip.darkforms=off"
$only = $args
foreach ($c in @(
        @{ tag = "wt-prev";  jar = $prev; vm = "" },
        @{ tag = "wt-off";   jar = $new;  vm = $offVm },
        @{ tag = "wt-after"; jar = $new;  vm = "" },
        @{ tag = "pf-prev";  jar = $prev; vm = ""; forms = $true },
        @{ tag = "pf-after"; jar = $new;  vm = ""; forms = $true },
        # first paint of every form part (research\paints-<tag>.txt): is a page ever painted white?
        @{ tag = "pp-prev";  jar = $prev; vm = "-Declip.paintlog=$root\research\paints-pp-prev.txt"; forms = $true },
        @{ tag = "pp-after"; jar = $new;  vm = "-Declip.paintlog=$root\research\paints-pp-after.txt"; forms = $true },
        # life cycle: drop-down calendar captured at 30 s, the hooked views closed and opened again
        # (36 / 39 s), screenshot at 62 s, then the workbench closes itself normally (75 s)
        @{ tag = "wt-life"; jar = $new; life = $true;
           vm = "-Declip.dropdown=$root\research\dropdown-wt-life.png;-Declip.reopenviews=true;-Declip.closeafter=75" },
        # regression: the console test perspective and the WTP XML editor, previous jar vs new jar
        @{ tag = "ci-prev";  jar = $prev; vm = ""; console = $true },
        @{ tag = "ci-new";   jar = $new;  vm = ""; console = $true },
        @{ tag = "xs-prev";  jar = $prev; vm = ""; xsql = $true },
        @{ tag = "xs-new";   jar = $new;  vm = ""; xsql = $true })) {
    if ($only.Count -gt 0 -and -not ($only -contains $c.tag)) { continue }
    Remove-Item "$root\research\paints-$($c.tag).txt" -Force -ErrorAction SilentlyContinue
    $a = @("-NoProfile", "-ExecutionPolicy", "Bypass", "-File", "$root\scripts\run-editor-test.ps1",
        "-Tag", $c.tag, "-Ecl", "$root\xsql-test\eclipse", "-Project", "-Jar", $c.jar, "-HScroll", "none",
        "-DumpColors", "-Maximize")
    $vm = "-Declip.markers=true"
    if ($c.vm -ne "") { $vm = "$vm;$($c.vm)" }
    if ($c.console) {
        # same scene as run-console-tests.ps1 ci-* (no markers)
        $vm = "-Declip.none=1"
        $a += @("-File", "$root\testproj\Long.java", "-Perspective", "eclip.ssverify.consolePerspective",
            "-ConsoleTest", "-WaitSeconds", "95")
    } elseif ($c.xsql) {
        # same scene as run-console-tests.ps1 xs-* (no markers): workspace seeded like a real .xsql setup
        $vm = "-Declip.none=1"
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
        $a += @("-File", "$root\testproj\forms\plugin.xml", "-EditorId", "org.eclipse.pde.ui.manifestEditor",
            "-WaitSeconds", "75")
    } else {
        $wait = if ($c.life) { "62" } else { "80" }
        $a += @("-File", "$root\testproj\Long.java", "-Perspective", "eclip.ssverify.widgetPerspective",
            "-WaitSeconds", $wait)
    }
    $a += @("-ExtraVm", $vm)
    if ($c.life) { Remove-Item "$root\research\widget-checks.txt", "$root\research\dropdown-wt-life.png" -Force -ErrorAction SilentlyContinue }
    & powershell @a | Out-Null
    "== $($c.tag) (jar: $($c.jar); extra vm: '$vm')" | Add-Content $res
    if ($c.life) {
        # did the test Eclipse close by itself, and without a JVM crash report?
        $ws = "$root\test-ws-$($c.tag)"
        $alive = $true
        for ($k = 0; $k -lt 20 -and $alive; $k++) {
            Start-Sleep -Seconds 2
            $alive = @(Get-CimInstance Win32_Process -Filter "Name='javaw.exe'" -ErrorAction SilentlyContinue |
                Where-Object { $_.CommandLine -like "*$ws*" }).Count -gt 0
        }
        "  test Eclipse still running 40 s after its close request: $alive" | Add-Content $res
        $crash = @(Get-ChildItem "$root\xsql-test\eclipse", $ws -Filter "hs_err_pid*.log" -ErrorAction SilentlyContinue)
        "  JVM crash reports: $($crash.Count)" | Add-Content $res
        if (Test-Path "$ws\.metadata\.log") {
            $log = Get-Content "$ws\.metadata\.log"
            "  workspace .log after closing: $($log.Count) lines, eclip mentions: $(@($log | Where-Object { $_ -match 'eclip\.' }).Count), !ENTRY: $(@($log | Where-Object { $_ -like '!ENTRY*' }).Count)" | Add-Content $res
        } else { "  workspace .log after closing: none" | Add-Content $res }
        if (Test-Path "$root\research\widget-checks.txt") {
            Get-Content "$root\research\widget-checks.txt" | ForEach-Object { "  check: $_" } | Add-Content $res
        }
    }
    Get-Content "$root\research\run-$($c.tag).txt" |
        Where-Object { $_ -match 'dropins:|darktheme jar|eclip mentions|saved|verify javac|ABORT|idle cpu' } |
        ForEach-Object { "  $_" } | Add-Content $res
    $cf = "$root\research\colors-$($c.tag).txt"
    if (Test-Path $cf) { "  colours: $((Get-Content $cf).Count) lines" | Add-Content $res } else { "  (missing colours file)" | Add-Content $res }
}
# Leave no test Eclipse running (the real installation is never touched).
Get-CimInstance Win32_Process -Filter "Name='javaw.exe' OR Name='eclipse.exe' OR Name='eclipsec.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'eclip\\(xsql|cdt)-test|test-ws-' -or $_.ExecutablePath -match 'eclip\\(xsql|cdt)-test' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
"ALL DONE $(Get-Date -Format o)" | Add-Content $res
