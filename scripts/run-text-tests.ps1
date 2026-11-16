# Tests for text drawn black on the dark panels (DarkText, group box titles, tool bar text).
#   bt-prev  : the jar deployed before this change (research\prev-text: the table cell version)
#   bt-off   : the new jar with -Declip.darktext=off
#   bt-after : the new jar
#     (black text test perspective: BlackTextTestView left, Long.java right with the caret moved to
#      line 200 and 12 s later 201, so the editor's status fields change after the theme; the Java
#      and Debug perspectives are opened first so the perspective bar has inactive buttons with text)
#   bt-life  : the new jar; the test view is closed and opened again (36 / 39 s), the workbench
#              closes itself (75 s): process exit, crash reports, .log
#   sq-prev / sq-after : sample.sql in the SQL editor of the Data Tools Platform (its own syntax colours)
# Each: research\shot-<tag>.png, research\colors-<tag>.txt, research\run-<tag>.txt
# Results: research\text-results.txt. Pass case tags as arguments to run only those.
$root = Split-Path -Parent $PSScriptRoot
$res = "$root\research\text-results.txt"
"TEXT TESTS $(Get-Date -Format o) cases: $($args -join ' ')" | Add-Content $res
$new = "$root\dist\eclip.darktheme_1.0.0.jar"
$prev = "$root\research\prev-text\eclip.darktheme_1.0.0.jar"
$scene = "-Declip.extraperspectives=org.eclipse.jdt.ui.JavaPerspective,org.eclipse.debug.ui.DebugPerspective;-Declip.caretline=200;-Declip.perspectivebarwidth=700"
# The DTP SQL editor needs java.sql, which Equinox 3.6 on Java 9+ only sees through the platform class loader
$sqlVm = "-Declip.none=1;-Dosgi.parentClassloader=ext"
$only = $args
foreach ($c in @(
        @{ tag = "bt-prev";  jar = $prev; vm = $scene },
        @{ tag = "bt-off";   jar = $new;  vm = "$scene;-Declip.darktext=off" },
        @{ tag = "bt-after"; jar = $new;  vm = $scene },
        @{ tag = "bt-life";  jar = $new;  life = $true;
           vm = "$scene;-Declip.reopenviews=true;-Declip.reopenids=eclip.ssverify.blackTextView;-Declip.closeafter=75" },
        @{ tag = "sq-prev";  jar = $prev; vm = $sqlVm; sql = $true },
        @{ tag = "sq-after"; jar = $new;  vm = $sqlVm; sql = $true })) {
    if ($only.Count -gt 0 -and -not ($only -contains $c.tag)) { continue }
    $a = @("-NoProfile", "-ExecutionPolicy", "Bypass", "-File", "$root\scripts\run-editor-test.ps1",
        "-Tag", $c.tag, "-Ecl", "$root\xsql-test\eclipse", "-Project", "-Jar", $c.jar, "-HScroll", "none",
        "-DumpColors", "-Maximize")
    if ($c.sql) {
        $a += @("-File", "$root\testproj\sample.sql", "-WaitSeconds", "70")
    } else {
        # (life: the view opened again at about 53 s gets its owner colours about 9 s later)
        $wait = if ($c.life) { "72" } else { "70" }
        $a += @("-File", "$root\testproj\Long.java", "-Perspective", "eclip.ssverify.textPerspective", "-WaitSeconds", $wait)
    }
    $a += @("-ExtraVm", $c.vm)
    if ($c.life) { Remove-Item "$root\research\widget-checks.txt" -Force -ErrorAction SilentlyContinue }
    & powershell @a | Out-Null
    "== $($c.tag) (jar: $($c.jar); extra vm: '$($c.vm)')" | Add-Content $res
    if ($c.life) {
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
