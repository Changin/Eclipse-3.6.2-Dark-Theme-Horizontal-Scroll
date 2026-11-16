# Navigator text colour before/after in the Java EE test copy. A test-only decorator colours
# files by name (Blue*, Navy*, Black*, Gray*, LightBlue*); a test perspective shows Package
# Explorer, Navigator, Project Explorer and a styled-label / plain-tree test view side by side.
# "nav-before" uses the off switch -Declip.readablecolors=off, "nav-after" the default.
# Results: research\navcolor-results.txt (+ run-<tag>.txt, colors-<tag>.txt, shot-<tag>.png)
$root = Split-Path -Parent $PSScriptRoot
$res = "$root\research\navcolor-results.txt"
"NAVCOLOR TESTS $(Get-Date -Format o) cases: $($args -join ' ')" | Add-Content $res
$sel = "org.eclipse.jdt.ui.PackageExplorer,org.eclipse.ui.views.ResourceNavigator,org.eclipse.ui.navigator.ProjectExplorer"
$only = $args
foreach ($c in @(
        @{ tag = "nav-before"; vm = "-Declip.readablecolors=off" },
        @{ tag = "nav-after";  vm = "" })) {
    if ($only.Count -gt 0 -and -not ($only -contains $c.tag)) { continue }
    # PowerShell 5.1 drops empty arguments to native commands, so pass -ExtraVm only when set.
    $a = @("-NoProfile", "-ExecutionPolicy", "Bypass", "-File", "$root\scripts\run-editor-test.ps1",
        "-Tag", $c.tag, "-File", "$root\testproj\navcolors\Normal.txt", "-Project",
        "-ProjectFrom", "$root\testproj\navcolors", "-Perspective", "eclip.ssverify.perspective",
        "-SelectIn", $sel, "-DumpColors", "-Maximize", "-WaitSeconds", "95", "-AddFile", "Blue3.txt")
    if ($c.vm -ne "") { $a += @("-ExtraVm", $c.vm) }
    & powershell @a | Out-Null
    "== $($c.tag)" | Add-Content $res
    Get-Content "$root\research\run-$($c.tag).txt" |
        Where-Object { $_ -match 'eclip mentions|saved|s a v e d|verify javac|ABORT|idle cpu|project files' } |
        ForEach-Object { "  $_" } | Add-Content $res
}
# Leave no test Eclipse running (the real installation is never touched).
Get-CimInstance Win32_Process -Filter "Name='javaw.exe' OR Name='eclipse.exe' OR Name='eclipsec.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'eclip\\(xsql|cdt)-test|test-ws-' -or $_.ExecutablePath -match 'eclip\\(xsql|cdt)-test' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
"ALL DONE $(Get-Date -Format o)" | Add-Content $res
