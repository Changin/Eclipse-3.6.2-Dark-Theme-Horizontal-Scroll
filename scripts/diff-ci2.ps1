# Size of the unexpected changes found by diff-ci.ps1 (max channel difference per area).
$root = Split-Path -Parent $PSScriptRoot
$a = "$root\research\shot-ci-before.png"
$b = "$root\research\shot-ci-after.png"
$rep = "$root\research\ci-diff2.txt"
"CI DIFF 2 $(Get-Date -Format o)" | Set-Content $rep
foreach ($bx in @(
        @{ n = "title bar"; x1 = 0; y1 = 8; x2 = 1935; y2 = 30 },
        @{ n = "connect mylyn"; x1 = 14; y1 = 496; x2 = 252; y2 = 542 },
        @{ n = "workspace log label"; x1 = 12; y1 = 572; x2 = 252; y2 = 594 },
        @{ n = "filteredtree caption label"; x1 = 1704; y1 = 646; x2 = 1915; y2 = 664 },
        @{ n = "console 1 description"; x1 = 256; y1 = 678; x2 = 970; y2 = 696 },
        @{ n = "console 2 description"; x1 = 978; y1 = 678; x2 = 1690; y2 = 696 })) {
    $tag = ($bx.n -replace '[^a-z0-9]+', '-').Trim('-')
    & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\diff-images.ps1" -A $a -B $b `
        -Out "$root\research\diff-ci2-$tag.png" -Report $rep -X1 $bx.x1 -Y1 $bx.y1 -X2 $bx.x2 -Y2 $bx.y2 -Label $bx.n
}
"END" | Add-Content $rep
