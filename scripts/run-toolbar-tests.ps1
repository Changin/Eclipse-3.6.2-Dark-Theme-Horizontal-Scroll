# Tool bar drop-down arrows before/after in the Java EE test copy: Long.java open in the Java
# perspective, Console view shown (its tool bar has drop-down buttons too), window maximized.
# The test plugin shows the first drop-down button of the main tool bar as hot and dumps
# the tool bar items. "tb-before" uses the off switch -Declip.darktoolbars=off, "tb-after"
# the default. Results: research\toolbar-results.txt (+ run-, toolbars-, shot-<tag>)
$root = Split-Path -Parent $PSScriptRoot
$res = "$root\research\toolbar-results.txt"
"TOOLBAR TESTS $(Get-Date -Format o) cases: $($args -join ' ')" | Add-Content $res
$only = $args
foreach ($c in @(
        @{ tag = "tb-before"; vm = "-Declip.darktoolbars=off" },
        @{ tag = "tb-after";  vm = "" })) {
    if ($only.Count -gt 0 -and -not ($only -contains $c.tag)) { continue }
    # PowerShell 5.1 drops empty arguments to native commands, so pass -ExtraVm only when set.
    $a = @("-NoProfile", "-ExecutionPolicy", "Bypass", "-File", "$root\scripts\run-editor-test.ps1",
        "-Tag", $c.tag, "-File", "$root\testproj\Long.java", "-Project",
        "-ShowViews", "org.eclipse.ui.console.ConsoleView", "-Maximize", "-DumpToolbars", "-WaitSeconds", "95")
    if ($c.vm -ne "") { $a += @("-ExtraVm", $c.vm) }
    & powershell @a | Out-Null
    "== $($c.tag)" | Add-Content $res
    Get-Content "$root\research\run-$($c.tag).txt" |
        Where-Object { $_ -match 'eclip mentions|saved|s a v e d|verify javac|ABORT|idle cpu' } |
        ForEach-Object { "  $_" } | Add-Content $res
}
# Leave no test Eclipse running (the real installation is never touched).
Get-CimInstance Win32_Process -Filter "Name='javaw.exe' OR Name='eclipse.exe' OR Name='eclipsec.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'eclip\\(xsql|cdt)-test|test-ws-' -or $_.ExecutablePath -match 'eclip\\(xsql|cdt)-test' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
"ALL DONE $(Get-Date -Format o)" | Add-Content $res
