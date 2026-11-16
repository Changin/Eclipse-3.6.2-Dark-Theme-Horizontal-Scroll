# Groups the !ENTRY / !MESSAGE lines of test workspaces' .log files (timestamps removed), to compare runs.
#   log-summary.ps1 -Tags "wt-life,wt-prev,wt-after"   -> research\log-summary.txt
param([string]$Tags)
$root = Split-Path -Parent $PSScriptRoot
$out = "$root\research\log-summary.txt"
"LOG SUMMARY $(Get-Date -Format o)" | Set-Content $out
foreach ($t in ($Tags -split ',')) {
    $f = "$root\test-ws-$t\.metadata\.log"
    if (-not (Test-Path $f)) { "=== $t : no log" | Add-Content $out; continue }
    $lines = Get-Content $f
    "=== $t : $($lines.Count) lines" | Add-Content $out
    $groups = $lines | Where-Object { $_ -like '!ENTRY*' -or $_ -like '!MESSAGE*' } |
        ForEach-Object { $_ -replace '\d{4}-\d\d-\d\d \d\d:\d\d:\d\d\.\d+', '' } | Group-Object | Sort-Object Count -Descending
    foreach ($g in $groups) { ("{0,3} {1}" -f $g.Count, $g.Name) | Add-Content $out }
}
"END" | Add-Content $out
