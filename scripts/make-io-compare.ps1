# Before/after picture for the README: the four test tables of the IO table test view (A and B
# at the top, C and D below; header and filled rows only) from shot-io-light.png (stock light
# Eclipse: the colours the "framework" chose), shot-io-prev.png and shot-io-after.png.
# Labels: research\io-labels.txt (UTF-8, 3 lines). Output: research\io-compare.png
$root = Split-Path -Parent $PSScriptRoot
$r = "$root\research"
Add-Type -AssemblyName System.Drawing
$labels = [System.IO.File]::ReadAllLines("$r\io-labels.txt", [System.Text.Encoding]::UTF8)
# bands of each screenshot (same columns): tables A + B with their captions, then C + D
$x0 = 14; $w = 812
$bands = @(@{ y = 112; h = 146 }, @{ y = 560; h = 152 })
$gap = 6; $head = 26
[int]$caseH = $head + [int]($bands | ForEach-Object { $_.h } | Measure-Object -Sum).Sum + $gap * ($bands.Count - 1)
$rows = @(@{ img = "io-light"; label = $labels[0] }, @{ img = "io-prev"; label = $labels[1] },
    @{ img = "io-after"; label = $labels[2] })
[int]$outH = $rows.Count * ($caseH + $gap)
$out = New-Object System.Drawing.Bitmap -ArgumentList $w, $outH
$g = [System.Drawing.Graphics]::FromImage($out)
$g.Clear([System.Drawing.Color]::FromArgb(60, 63, 65))
$g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::ClearTypeGridFit
$font = New-Object System.Drawing.Font "Malgun Gothic", 11, ([System.Drawing.FontStyle]::Bold)
$brush = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(230, 230, 230))
for ($i = 0; $i -lt $rows.Count; $i++) {
    $top = $i * ($caseH + $gap)
    $g.DrawString($rows[$i].label, $font, $brush, [single]6, [single]($top + 3))
    $src = New-Object System.Drawing.Bitmap "$r\shot-$($rows[$i].img).png"
    $dy = $top + $head
    foreach ($b in $bands) {
        $g.DrawImage($src, (New-Object System.Drawing.Rectangle 0, $dy, $w, $b.h),
            (New-Object System.Drawing.Rectangle $x0, $b.y, $w, $b.h), [System.Drawing.GraphicsUnit]::Pixel)
        $dy += $b.h + $gap
    }
    $src.Dispose()
}
$g.Dispose(); $font.Dispose(); $brush.Dispose()
$out.Save("$r\io-compare.png", [System.Drawing.Imaging.ImageFormat]::Png)
$out.Dispose()
"done $(Get-Date -Format o)" | Set-Content "$r\io-compare-done.txt"
