# Before/after picture of the explorer trees for the README: the left part of the test perspective
# (Package Explorer, Project Explorer, Navigator, short tree) from shot-ht-prev.png (previous jar) and
# shot-ht-after.png (new jar), both after the same "Shift + wheel down x8" step. Labels come from
# research\hscroll-tree-labels.txt (UTF-8). Output: research\compare-hscroll-tree.png
param([string]$A = "ht-prev", [string]$B = "ht-after")
$root = Split-Path -Parent $PSScriptRoot
$r = "$root\research"
Add-Type -AssemblyName System.Drawing
$labels = [System.IO.File]::ReadAllLines("$r\hscroll-tree-labels.txt", [System.Text.Encoding]::UTF8)
# explorer area in the 1936x1048 maximized window
$x = 8; $y = 84; $w = 408; $h = 924
$head = 28; $gap = 12
$out = New-Object System.Drawing.Bitmap (2 * $w + $gap), ($head + $h)
$g = [System.Drawing.Graphics]::FromImage($out)
$g.Clear([System.Drawing.Color]::FromArgb(60, 63, 65))
$g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::ClearTypeGridFit
$font = New-Object System.Drawing.Font "Malgun Gothic", 11, ([System.Drawing.FontStyle]::Bold)
$brush = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(230, 230, 230))
$tags = @($A, $B)
for ($i = 0; $i -lt 2; $i++) {
    $src = New-Object System.Drawing.Bitmap "$r\shot-$($tags[$i]).png"
    $x0 = $i * ($w + $gap)
    $g.DrawString($labels[$i], $font, $brush, [single]($x0 + 6), [single]4)
    $g.DrawImage($src, (New-Object System.Drawing.Rectangle $x0, $head, $w, $h),
        (New-Object System.Drawing.Rectangle $x, $y, $w, $h), [System.Drawing.GraphicsUnit]::Pixel)
    $src.Dispose()
}
$g.Dispose(); $font.Dispose(); $brush.Dispose()
$out.Save("$r\compare-hscroll-tree.png", [System.Drawing.Imaging.ImageFormat]::Png)
$out.Dispose()
"done $(Get-Date -Format o)" | Set-Content "$r\compare-hscroll-tree-done.txt"
