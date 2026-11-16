# Zoomed crops of the console test screenshots for close inspection.
#   crops-ci.ps1 -Tag ci-before   -> research\crop-<region>-<tag>.png
param([string]$Tag = "ci-before")
$root = Split-Path -Parent $PSScriptRoot
$img = "$root\research\shot-$Tag.png"
$regions = @(
    @{ n = "console1"; x = 258; y = 697; w = 470; h = 140; z = 2 },
    @{ n = "console2"; x = 981; y = 697; w = 470; h = 140; z = 2 },
    @{ n = "tables";   x = 1700; y = 105; w = 218; h = 205; z = 2 },
    @{ n = "inputs";   x = 1700; y = 310; w = 218; h = 320; z = 2 },
    @{ n = "tasklist"; x = 5;   y = 120; w = 250; h = 70;  z = 3 },
    @{ n = "errorlog"; x = 5;   y = 570; w = 250; h = 110; z = 3 })
foreach ($r in $regions) {
    & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\crop-zoom.ps1" -Image $img `
        -Out "$root\research\crop-$($r.n)-$Tag.png" -X $r.x -Y $r.y -W $r.w -H $r.h -Zoom $r.z
}
"crops done $Tag $(Get-Date -Format o)" | Add-Content "$root\research\crop-done.txt"
