# Zoomed crops of the non-tree areas that differ between nav-before and nav-after
# (menu bar, editor tab) plus the colour of a few pixels there.
$root = Split-Path -Parent $PSScriptRoot
$r = "$root\research"
$out = "$r\nav-crops2.txt"
"CROPS2 $(Get-Date -Format o)" | Set-Content $out
foreach ($t in @("nav-before", "nav-after")) {
    & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\crop-zoom.ps1" -Image "$r\shot-$t.png" `
        -Out "$r\crop-menu-$t.png" -X 10 -Y 30 -W 360 -H 20 -Zoom 3
    & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\crop-zoom.ps1" -Image "$r\shot-$t.png" `
        -Out "$r\crop-edtab-$t.png" -X 418 -Y 84 -W 200 -H 50 -Zoom 3
    foreach ($p in @(@{ l = "menu-bg"; x1 = 380; y1 = 38; x2 = 600; y2 = 46 },
                     @{ l = "menu-text File"; x1 = 14; y1 = 34; x2 = 34; y2 = 47 },
                     @{ l = "editor tab"; x1 = 425; y1 = 88; x2 = 520; y2 = 104 },
                     @{ l = "editor border"; x1 = 418; y1 = 300; x2 = 421; y2 = 600 })) {
        & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\dominant-color.ps1" -Image "$r\shot-$t.png" `
            -X1 $p.x1 -Y1 $p.y1 -X2 $p.x2 -Y2 $p.y2 -Step 1 -Label "$t $($p.l)" -Out $out
    }
}
"END" | Add-Content $out
