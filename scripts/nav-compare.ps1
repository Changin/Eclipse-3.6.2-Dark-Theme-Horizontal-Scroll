# Compare shot-<A>.png and shot-<B>.png: full pixel diff (research\diff-<B>.png +
# research\nav-diff.txt) and zoomed crops of the four trees for close inspection.
param([string]$A = "nav-before", [string]$B = "nav-after")
$root = Split-Path -Parent $PSScriptRoot
$r = "$root\research"
$rep = "$r\nav-diff.txt"
"NAV COMPARE $A vs $B $(Get-Date -Format o)" | Set-Content $rep
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\diff-images.ps1" -A "$r\shot-$A.png" -B "$r\shot-$B.png" `
    -Out "$r\diff-$B.png" -Report $rep -Label "whole window"
$boxes = @(
    @{ n = "pkg";  x = 12;  y = 130; w = 200; h = 150 },
    @{ n = "proj"; x = 216; y = 130; w = 200; h = 150 },
    @{ n = "nav";  x = 12;  y = 595; w = 200; h = 170 },
    @{ n = "view"; x = 216; y = 570; w = 200; h = 300 }
)
# (PowerShell names are case-insensitive: the loop variable must not be called $b, that is $B.)
foreach ($box in $boxes) {
    & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\diff-images.ps1" -A "$r\shot-$A.png" -B "$r\shot-$B.png" `
        -Out "$r\diff-tmp.png" -Report $rep -Label $box.n -X1 $box.x -Y1 $box.y -X2 ($box.x + $box.w) -Y2 ($box.y + $box.h)
    foreach ($t in @($A, $B)) {
        & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\crop-zoom.ps1" -Image "$r\shot-$t.png" `
            -Out "$r\crop-$($box.n)-$t.png" -X $box.x -Y $box.y -W $box.w -H $box.h -Zoom 3
    }
}
Remove-Item "$r\diff-tmp.png" -Force -ErrorAction SilentlyContinue
"END" | Add-Content $rep
