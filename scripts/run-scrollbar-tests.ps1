# Scroll bar before/after in the Java EE test copy: Long.java in a project, window maximized,
# Outline (tree) and Error Log (tree with columns) visible. "before" uses the kill switch
# -Declip.darkscrollbars=off, "after" the default. Results: research\scrollbar-results.txt
$root = Split-Path -Parent $PSScriptRoot
$res = "$root\research\scrollbar-results.txt"
"SCROLLBAR TESTS $(Get-Date -Format o)" | Set-Content $res
$views = "org.eclipse.ui.views.ContentOutline,org.eclipse.pde.runtime.LogView"
$only = $args
foreach ($c in @(
        @{ tag = "sb-before"; vm = "-Declip.darkscrollbars=off" },
        @{ tag = "sb-after";  vm = "" })) {
    if ($only.Count -gt 0 -and -not ($only -contains $c.tag)) { continue }
    # PowerShell 5.1 drops empty arguments to native commands, so pass -ExtraVm only when set.
    $a = @("-NoProfile", "-ExecutionPolicy", "Bypass", "-File", "$root\scripts\run-editor-test.ps1",
        "-Tag", $c.tag, "-File", "$root\testproj\Long.java", "-Project", "-Reveal", "method40(int",
        "-ShowViews", $views)
    if ($c.vm -ne "") { $a += @("-ExtraVm", $c.vm) }
    & powershell @a | Out-Null
    "== $($c.tag)" | Add-Content $res
    Get-Content "$root\research\run-$($c.tag).txt" |
        Where-Object { $_ -match 'appliedVersion|eclip mentions|s a v e d|verify javac|ABORT' } |
        ForEach-Object { "  $_" } | Add-Content $res
}
"ALL DONE $(Get-Date -Format o)" | Add-Content $res
