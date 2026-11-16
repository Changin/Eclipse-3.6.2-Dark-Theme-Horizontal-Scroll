# Tables with framework colours and controls in their cells (test-only IoTableTestView, like a
# data-entry table), in the IO table test perspective.
#   io-prev  : the jar deployed before this change (research\prev-io)
#   io-after : the new jar
#   io-off   : the new jar with the new parts switched off (-Declip.darkcells=off)
#   io-notext: the new jar with the text colour fixes switched off (-Declip.readablecolors=off):
#              text on the cells it darkens must still be readable
#   io-light : no dark theme jar (stock light Eclipse): the colours the "framework" chose
#   io-list-prev / io-list : previous / new jar, the drop-down list of table B's last combo box
#              opened at 36 s: research\list-<tag>.png (+ .txt with its colours)
# 6 s after opening a cell editor is started (table A), at 12 s the "framework" sets its colours
# again (table B). Each case: research\shot-<tag>.png, research\colors-<tag>.txt, research\run-<tag>.txt.
# Results: research\io-results.txt. Pass case tags as arguments to run only those.
$root = Split-Path -Parent $PSScriptRoot
$res = "$root\research\io-results.txt"
"IO TESTS $(Get-Date -Format o) cases: $($args -join ' ')" | Add-Content $res
$new = "$root\dist\eclip.darktheme_1.0.0.jar"
$prev = "$root\research\prev-io\eclip.darktheme_1.0.0.jar"
$only = $args
foreach ($c in @(
        @{ tag = "io-prev";  jar = $prev; vm = "" },
        @{ tag = "io-after"; jar = $new;  vm = "" },
        @{ tag = "io-off";   jar = $new;  vm = "-Declip.darkcells=off" },
        @{ tag = "io-notext"; jar = $new; vm = "-Declip.readablecolors=off" },
        @{ tag = "io-light"; jar = "none"; vm = "" },
        @{ tag = "io-list-prev"; jar = $prev; vm = "-Declip.iolist=$root\research\list-io-list-prev.png" },
        @{ tag = "io-list";  jar = $new;  vm = "-Declip.iolist=$root\research\list-io-list.png" })) {
    if ($only.Count -gt 0 -and -not ($only -contains $c.tag)) { continue }
    Remove-Item "$root\research\list-$($c.tag).png", "$root\research\list-$($c.tag).png.txt" -Force -ErrorAction SilentlyContinue
    $vm = "-Declip.iotest=true"
    if ($c.vm -ne "") { $vm = "$vm;$($c.vm)" }
    $a = @("-NoProfile", "-ExecutionPolicy", "Bypass", "-File", "$root\scripts\run-editor-test.ps1",
        "-Tag", $c.tag, "-Ecl", "$root\xsql-test\eclipse", "-Jar", $c.jar, "-HScroll", "none",
        "-File", "$root\testproj\Long.java", "-Project", "-Maximize", "-DumpColors",
        "-Perspective", "eclip.ssverify.ioPerspective", "-WaitSeconds", "80", "-ExtraVm", $vm)
    & powershell @a | Out-Null
    "== $($c.tag) (jar: $($c.jar); extra vm: '$vm')" | Add-Content $res
    Get-Content "$root\research\run-$($c.tag).txt" |
        Where-Object { $_ -match 'dropins:|darktheme jar|eclip mentions|saved|verify javac|ABORT|idle cpu' } |
        ForEach-Object { "  $_" } | Add-Content $res
    $cf = "$root\research\colors-$($c.tag).txt"
    if (Test-Path $cf) { "  colours: $((Get-Content $cf).Count) lines" | Add-Content $res } else { "  (missing colours file)" | Add-Content $res }
    $lf = "$root\research\list-$($c.tag).png.txt"
    if (Test-Path $lf) { Get-Content $lf | ForEach-Object { "  $_" } | Add-Content $res }
}
# Leave no test Eclipse running (the real installation is never touched).
Get-CimInstance Win32_Process -Filter "Name='javaw.exe' OR Name='eclipse.exe' OR Name='eclipsec.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'eclip\\(xsql|cdt)-test|test-ws-' -or $_.ExecutablePath -match 'eclip\\(xsql|cdt)-test' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
"ALL DONE $(Get-Date -Format o)" | Add-Content $res
