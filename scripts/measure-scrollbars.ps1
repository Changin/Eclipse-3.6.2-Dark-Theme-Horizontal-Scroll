# Measure the dominant colours of each scroll bar region in the before/after screenshots
# (1936x1048 maximized window; regions read off shot-sb-before.png).
$root = Split-Path -Parent $PSScriptRoot
$out = "$root\research\scrollbar-pixels.txt"
"PIXELS $(Get-Date -Format o)" | Set-Content $out
$regions = @(
    @{ name = "editor vertical bar";   x1 = 1650; y1 = 115; x2 = 1662; y2 = 820 },
    @{ name = "editor horizontal bar"; x1 = 300;  y1 = 827; x2 = 1640; y2 = 838 },
    @{ name = "outline vertical bar";  x1 = 1906; y1 = 520; x2 = 1916; y2 = 838 },
    @{ name = "error log vertical bar"; x1 = 1906; y1 = 935; x2 = 1916; y2 = 1003 },
    @{ name = "editor text area";      x1 = 900;  y1 = 120; x2 = 1600; y2 = 800 }
)
foreach ($tag in @("sb-before", "sb-after")) {
    $img = "$root\research\shot-$tag.png"
    if (-not (Test-Path $img)) { "$tag : screenshot missing" | Add-Content $out; continue }
    foreach ($r in $regions) {
        & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\dominant-color.ps1" -Image $img `
            -X1 $r.x1 -Y1 $r.y1 -X2 $r.x2 -Y2 $r.y2 -Step 2 -Label "$tag $($r.name)" -Out $out
    }
}
"END" | Add-Content $out
