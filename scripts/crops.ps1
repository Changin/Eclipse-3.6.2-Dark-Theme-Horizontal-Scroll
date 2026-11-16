# Several crop-zoom pictures in one go.
#   crops.ps1 -Specs "image.png|out.png|x|y|w|h|zoom;..."   (paths relative to research\)
param([string]$Specs)
$root = Split-Path -Parent $PSScriptRoot
foreach ($s in ($Specs -split ';')) {
    if ($s -eq '') { continue }
    $p = $s -split '\|'
    & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\crop-zoom.ps1" -Image "$root\research\$($p[0])" `
        -Out "$root\research\$($p[1])" -X $p[2] -Y $p[3] -W $p[4] -H $p[5] -Zoom $p[6]
}
"crops done $(Get-Date -Format o)" | Set-Content "$root\research\crops-done.txt"
