# Side-by-side picture of the left trees, before (off switch) vs after, for the README.
# Output: research\compare-navcolors.png
$root = Split-Path -Parent $PSScriptRoot
$r = "$root\research"
Add-Type -AssemblyName System.Drawing
$x = 12; $y = 85; $w = 404; $h = 785; $gap = 16; $head = 30
$src = @{ before = New-Object System.Drawing.Bitmap "$r\shot-nav-before.png"; after = New-Object System.Drawing.Bitmap "$r\shot-nav-after.png" }
$out = New-Object System.Drawing.Bitmap ($w * 2 + $gap), ($h + $head)
$g = [System.Drawing.Graphics]::FromImage($out)
$g.Clear([System.Drawing.Color]::FromArgb(60, 63, 65))
$g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::ClearTypeGridFit
$font = New-Object System.Drawing.Font "Malgun Gothic", 11, ([System.Drawing.FontStyle]::Bold)
$brush = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(230, 230, 230))
# Korean labels built from code points: Windows PowerShell 5.1 reads a BOM-less script as ANSI.
$kBefore = -join [char[]](0xBCC0, 0xACBD, 0x20, 0xC804)   # "변경 전"
$kAfter = -join [char[]](0xBCC0, 0xACBD, 0x20, 0xD6C4)    # "변경 후"
$kDefault = -join [char[]](0xAE30, 0xBCF8, 0xAC12)        # "기본값"
$labels = @(@{ k = "before"; t = "$kBefore (-Declip.readablecolors=off)"; dx = 0 },
            @{ k = "after";  t = "$kAfter ($kDefault)"; dx = $w + $gap })
foreach ($l in $labels) {
    $g.DrawString($l.t, $font, $brush, [single]($l.dx + 6), [single]5)
    $g.DrawImage($src[$l.k], (New-Object System.Drawing.Rectangle $l.dx, $head, $w, $h),
        (New-Object System.Drawing.Rectangle $x, $y, $w, $h), [System.Drawing.GraphicsUnit]::Pixel)
}
$g.Dispose(); $font.Dispose(); $brush.Dispose()
$src.before.Dispose(); $src.after.Dispose()
$out.Save("$r\compare-navcolors.png", [System.Drawing.Imaging.ImageFormat]::Png)
$out.Dispose()
"done $(Get-Date -Format o)" | Set-Content "$r\compare-navcolors-done.txt"
