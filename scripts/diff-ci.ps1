# Pixel diffs of the console test screenshots (before vs after) in areas that must not change.
# Output: research\ci-diff.txt and research\diff-ci-*.png
$root = Split-Path -Parent $PSScriptRoot
$a = "$root\research\shot-ci-before.png"
$b = "$root\research\shot-ci-after.png"
$rep = "$root\research\ci-diff.txt"
"CI DIFF $(Get-Date -Format o)" | Set-Content $rep
$boxes = @(
    @{ n = "editor (text + rulers)"; x1 = 258; y1 = 104; x2 = 1680; y2 = 640 },
    @{ n = "task list tree (below the find box)"; x1 = 15; y1 = 162; x2 = 250; y2 = 490 },
    @{ n = "error log tree"; x1 = 15; y1 = 650; x2 = 250; y2 = 1005 },
    @{ n = "main tool bar"; x1 = 10; y1 = 54; x2 = 1930; y2 = 80 },
    @{ n = "whole window"; x1 = 0; y1 = 0; x2 = 1935; y2 = 1047 })
foreach ($bx in $boxes) {
    $tag = ($bx.n -replace '[^a-z]+', '-').Trim('-')
    & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\diff-images.ps1" -A $a -B $b `
        -Out "$root\research\diff-ci-$tag.png" -Report $rep -X1 $bx.x1 -Y1 $bx.y1 -X2 $bx.x2 -Y2 $bx.y2 -Label $bx.n
}
"END" | Add-Content $rep
