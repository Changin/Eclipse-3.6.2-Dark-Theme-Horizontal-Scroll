# Before/after picture for the README (black text change): the black text test view, the perspective
# bar and the status line from shot-bt-prev/after.png, the top of the DTP SQL editor from
# shot-sq-prev/after.png. Labels: research\text-labels.txt (UTF-8, 2 lines). Output: research\text-compare.png
$root = Split-Path -Parent $PSScriptRoot
$r = "$root\research"
Add-Type -AssemblyName System.Drawing
$labels = [System.IO.File]::ReadAllLines("$r\text-labels.txt", [System.Text.Encoding]::UTF8)
$colW = 720; $gap = 16; $head = 28
# (source image key, source rect, destination x, y inside the column)
$parts = @(
    @{ img = "bt"; x = 12; y = 108; w = 420; h = 785; dx = 0; dy = 0 },        # test view
    @{ img = "bt"; x = 1180; y = 52; w = 420; h = 34; dx = 0; dy = 791 },      # perspective bar
    @{ img = "bt"; x = 1330; y = 1008; w = 320; h = 32; dx = 0; dy = 831 },    # status line fields
    @{ img = "sq"; x = 270; y = 110; w = 720; h = 290; dx = 0; dy = 869 },     # SQL editor: group + text
    @{ img = "sq"; x = 14; y = 1010; w = 720; h = 28; dx = 0; dy = 1165 })     # SQL editor: status message
$colH = $head + 1165 + 28
$out = New-Object System.Drawing.Bitmap (2 * $colW + $gap), $colH
$g = [System.Drawing.Graphics]::FromImage($out)
$g.Clear([System.Drawing.Color]::FromArgb(60, 63, 65))
$g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::ClearTypeGridFit
$font = New-Object System.Drawing.Font "Malgun Gothic", 11, ([System.Drawing.FontStyle]::Bold)
$brush = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(230, 230, 230))
$tags = @("prev", "after")
for ($i = 0; $i -lt 2; $i++) {
    $x0 = $i * ($colW + $gap)
    $src = @{ bt = (New-Object System.Drawing.Bitmap "$r\shot-bt-$($tags[$i]).png");
        sq = (New-Object System.Drawing.Bitmap "$r\shot-sq-$($tags[$i]).png") }
    $g.DrawString($labels[$i], $font, $brush, [single]($x0 + 6), [single]4)
    foreach ($p in $parts) {
        $g.DrawImage($src[$p.img], (New-Object System.Drawing.Rectangle ($x0 + $p.dx), ($head + $p.dy), $p.w, $p.h),
            (New-Object System.Drawing.Rectangle $p.x, $p.y, $p.w, $p.h), [System.Drawing.GraphicsUnit]::Pixel)
    }
    $src.bt.Dispose(); $src.sq.Dispose()
}
$g.Dispose(); $font.Dispose(); $brush.Dispose()
$out.Save("$r\text-compare.png", [System.Drawing.Imaging.ImageFormat]::Png)
$out.Dispose()
"done $(Get-Date -Format o)" | Set-Content "$r\text-compare-done.txt"
