# Before/after picture for the README: the widget test view (tables, trees, date fields, calendar,
# scale, slider, buttons, bordered panel), the forms test view, the Problems view and the top of the
# PDE plug-in manifest editor, from shot-wt-prev/after.png and shot-pf-prev/after.png.
# Labels: research\widget-labels.txt (UTF-8). Output: research\compare-widgets.png
$root = Split-Path -Parent $PSScriptRoot
$r = "$root\research"
Add-Type -AssemblyName System.Drawing
$labels = [System.IO.File]::ReadAllLines("$r\widget-labels.txt", [System.Text.Encoding]::UTF8)
$colW = 640; $gap = 20; $head = 28
# (source image key, source rect, destination x, y inside the column)
$parts = @(
    @{ img = "wt"; x = 12; y = 108; w = 300; h = 760; dx = 0; dy = 0 },       # widget test view
    @{ img = "wt"; x = 1612; y = 108; w = 312; h = 360; dx = 310; dy = 0 },   # forms test view
    @{ img = "wt"; x = 316; y = 742; w = 640; h = 110; dx = 0; dy = 770 },    # Problems view
    @{ img = "pf"; x = 268; y = 108; w = 600; h = 330; dx = 0; dy = 890 })    # PDE editor page
$colH = $head + 890 + 330
$out = New-Object System.Drawing.Bitmap (2 * $colW + $gap), $colH
$g = [System.Drawing.Graphics]::FromImage($out)
$g.Clear([System.Drawing.Color]::FromArgb(60, 63, 65))
$g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::ClearTypeGridFit
$font = New-Object System.Drawing.Font "Malgun Gothic", 11, ([System.Drawing.FontStyle]::Bold)
$brush = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(230, 230, 230))
$tags = @("prev", "after")
for ($i = 0; $i -lt 2; $i++) {
    $x0 = $i * ($colW + $gap)
    $src = @{ wt = (New-Object System.Drawing.Bitmap "$r\shot-wt-$($tags[$i]).png");
        pf = (New-Object System.Drawing.Bitmap "$r\shot-pf-$($tags[$i]).png") }
    $g.DrawString($labels[$i], $font, $brush, [single]($x0 + 6), [single]4)
    foreach ($p in $parts) {
        $g.DrawImage($src[$p.img], (New-Object System.Drawing.Rectangle ($x0 + $p.dx), ($head + $p.dy), $p.w, $p.h),
            (New-Object System.Drawing.Rectangle $p.x, $p.y, $p.w, $p.h), [System.Drawing.GraphicsUnit]::Pixel)
    }
    $src.wt.Dispose(); $src.pf.Dispose()
}
$g.Dispose(); $font.Dispose(); $brush.Dispose()
$out.Save("$r\compare-widgets.png", [System.Drawing.Imaging.ImageFormat]::Png)
$out.Dispose()
"done $(Get-Date -Format o)" | Set-Content "$r\compare-widgets-done.txt"
