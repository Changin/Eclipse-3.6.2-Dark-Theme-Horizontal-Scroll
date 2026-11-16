# Before/after picture of the Java editor for the README: the top lines of the editor and its
# horizontal scroll bar, from shot-hs-base.png (no plugin) and shot-hs-java.png (plugin), after
# the same "Shift + wheel down x8" step. Labels come from research\hscroll-labels.txt (UTF-8).
# Output: research\compare-hscroll.png
param([string]$A = "hs-base", [string]$B = "hs-java")
$root = Split-Path -Parent $PSScriptRoot
$r = "$root\research"
Add-Type -AssemblyName System.Drawing
$labels = [System.IO.File]::ReadAllLines("$r\hscroll-labels.txt", [System.Text.Encoding]::UTF8)
# editor text area (image coordinates of the 1936x1048 maximized window)
$x = 268; $w = 1395
$top = @{ y = 108; h = 250 }     # first lines (incl. the long WIDE string)
$bar = @{ y = 822; h = 22 }      # horizontal scroll bar under the text
$head = 26; $gap = 6
$rowH = $head + $top.h + $gap + $bar.h + 10
$out = New-Object System.Drawing.Bitmap $w, (2 * $rowH)
$g = [System.Drawing.Graphics]::FromImage($out)
$g.Clear([System.Drawing.Color]::FromArgb(60, 63, 65))
$g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::ClearTypeGridFit
$font = New-Object System.Drawing.Font "Malgun Gothic", 11, ([System.Drawing.FontStyle]::Bold)
$brush = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(230, 230, 230))
$tags = @($A, $B)
for ($i = 0; $i -lt 2; $i++) {
    $src = New-Object System.Drawing.Bitmap "$r\shot-$($tags[$i]).png"
    $y0 = $i * $rowH
    $g.DrawString($labels[$i], $font, $brush, [single]6, [single]($y0 + 3))
    $g.DrawImage($src, (New-Object System.Drawing.Rectangle 0, ($y0 + $head), $w, $top.h),
        (New-Object System.Drawing.Rectangle $x, $top.y, $w, $top.h), [System.Drawing.GraphicsUnit]::Pixel)
    $g.DrawImage($src, (New-Object System.Drawing.Rectangle 0, ($y0 + $head + $top.h + $gap), $w, $bar.h),
        (New-Object System.Drawing.Rectangle $x, $bar.y, $w, $bar.h), [System.Drawing.GraphicsUnit]::Pixel)
    $src.Dispose()
}
$g.Dispose(); $font.Dispose(); $brush.Dispose()
$out.Save("$r\compare-hscroll.png", [System.Drawing.Imaging.ImageFormat]::Png)
$out.Dispose()
"done $(Get-Date -Format o)" | Set-Content "$r\compare-hscroll-done.txt"
