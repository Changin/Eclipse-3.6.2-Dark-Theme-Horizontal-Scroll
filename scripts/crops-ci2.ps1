# Zoomed crops of areas that changed unexpectedly between ci-before and ci-after.
$root = Split-Path -Parent $PSScriptRoot
foreach ($tag in @("ci-before", "ci-after")) {
    $img = "$root\research\shot-$tag.png"
    foreach ($r in @(
            @{ n = "mylyn"; x = 14; y = 496; w = 238; h = 46 },
            @{ n = "wslog"; x = 12; y = 572; w = 240; h = 22 },
            @{ n = "condesc"; x = 256; y = 678; w = 450; h = 20 },
            @{ n = "title"; x = 0; y = 8; w = 400; h = 24 })) {
        & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\crop-zoom.ps1" -Image $img `
            -Out "$root\research\crop-$($r.n)-$tag.png" -X $r.x -Y $r.y -W $r.w -H $r.h -Zoom 3
    }
}
"crops2 done $(Get-Date -Format o)" | Add-Content "$root\research\crop-done.txt"
