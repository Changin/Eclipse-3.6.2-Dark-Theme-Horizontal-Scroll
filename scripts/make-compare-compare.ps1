# Before/after picture for the README: the top of the Text Compare editor (left pane, centre
# connector + right pane, overview ruler) for the two-way and the three-way compare, from
# shot-cmp2-prev/after.png and shot-cmp3-prev/after.png. Labels: research\compare-labels.txt
# (UTF-8, 4 lines). Output: research\compare-compare.png
$root = Split-Path -Parent $PSScriptRoot
$r = "$root\research"
Add-Type -AssemblyName System.Drawing
$labels = [System.IO.File]::ReadAllLines("$r\compare-labels.txt", [System.Text.Encoding]::UTF8)
# slices of each screenshot (x, w) over the same rows: left pane, centre + right pane, overview ruler
$slices = @(@{ x = 35; w = 365 }, @{ x = 900; w = 440 }, @{ x = 1835; w = 55 })
$y0 = 133; $h = 222; $gap = 6; $head = 26
[int]$rowW = [int]($slices | ForEach-Object { $_.w } | Measure-Object -Sum).Sum + $gap * ($slices.Count - 1)
$rows = @(@{ img = "cmp2-prev"; label = $labels[0] }, @{ img = "cmp2-after"; label = $labels[1] },
    @{ img = "cmp3-prev"; label = $labels[2] }, @{ img = "cmp3-after"; label = $labels[3] })
[int]$outH = $rows.Count * ($head + $h + $gap)
$out = New-Object System.Drawing.Bitmap -ArgumentList $rowW, $outH
$g = [System.Drawing.Graphics]::FromImage($out)
$g.Clear([System.Drawing.Color]::FromArgb(60, 63, 65))
$g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::ClearTypeGridFit
$font = New-Object System.Drawing.Font "Malgun Gothic", 11, ([System.Drawing.FontStyle]::Bold)
$brush = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(230, 230, 230))
for ($i = 0; $i -lt $rows.Count; $i++) {
    $top = $i * ($head + $h + $gap)
    $g.DrawString($rows[$i].label, $font, $brush, [single]6, [single]($top + 3))
    $src = New-Object System.Drawing.Bitmap "$r\shot-$($rows[$i].img).png"
    $dx = 0
    foreach ($s in $slices) {
        $g.DrawImage($src, (New-Object System.Drawing.Rectangle $dx, ($top + $head), $s.w, $h),
            (New-Object System.Drawing.Rectangle $s.x, $y0, $s.w, $h), [System.Drawing.GraphicsUnit]::Pixel)
        $dx += $s.w + $gap
    }
    $src.Dispose()
}
$g.Dispose(); $font.Dispose(); $brush.Dispose()
$out.Save("$r\compare-compare.png", [System.Drawing.Imaging.ImageFormat]::Png)
$out.Dispose()
"done $(Get-Date -Format o)" | Set-Content "$r\compare-compare-done.txt"
