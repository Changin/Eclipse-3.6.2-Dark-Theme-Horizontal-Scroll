# Before/after picture for the README: build console and framework console (Ant / framework
# colours), the input test view (tables, input fields, buttons) and a PDE form page, from
# shot-ci-before/after.png and shot-forms-before/after.png. Labels: research\console-labels.txt (UTF-8).
# Output: research\compare-console-inputs.png
$root = Split-Path -Parent $PSScriptRoot
$r = "$root\research"
Add-Type -AssemblyName System.Drawing
$labels = [System.IO.File]::ReadAllLines("$r\console-labels.txt", [System.Text.Encoding]::UTF8)
$colW = 700; $gap = 20; $head = 28
# (source image key, source rect, destination x, y inside the column)
$parts = @(
    @{ img = "ci"; x = 258; y = 697; w = 700; h = 145; dx = 0; dy = 0 },      # build console
    @{ img = "ci"; x = 981; y = 697; w = 700; h = 95; dx = 0; dy = 151 },     # framework console
    @{ img = "ci"; x = 1700; y = 105; w = 218; h = 640; dx = 0; dy = 252 },   # tables, inputs, buttons
    @{ img = "forms"; x = 872; y = 155; w = 470; h = 245; dx = 230; dy = 252 }, # PDE form text + links
    @{ img = "forms"; x = 274; y = 155; w = 470; h = 160; dx = 230; dy = 503 }) # PDE fields + description
$colH = $head + 252 + 640
$out = New-Object System.Drawing.Bitmap (2 * $colW + $gap), $colH
$g = [System.Drawing.Graphics]::FromImage($out)
$g.Clear([System.Drawing.Color]::FromArgb(60, 63, 65))
$g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::ClearTypeGridFit
$font = New-Object System.Drawing.Font "Malgun Gothic", 11, ([System.Drawing.FontStyle]::Bold)
$brush = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(230, 230, 230))
$tags = @("before", "after")
for ($i = 0; $i -lt 2; $i++) {
    $x0 = $i * ($colW + $gap)
    $src = @{ ci = (New-Object System.Drawing.Bitmap "$r\shot-ci-$($tags[$i]).png");
        forms = (New-Object System.Drawing.Bitmap "$r\shot-forms-$($tags[$i]).png") }
    $g.DrawString($labels[$i], $font, $brush, [single]($x0 + 6), [single]4)
    foreach ($p in $parts) {
        $g.DrawImage($src[$p.img], (New-Object System.Drawing.Rectangle ($x0 + $p.dx), ($head + $p.dy), $p.w, $p.h),
            (New-Object System.Drawing.Rectangle $p.x, $p.y, $p.w, $p.h), [System.Drawing.GraphicsUnit]::Pixel)
    }
    $src.ci.Dispose(); $src.forms.Dispose()
}
$g.Dispose(); $font.Dispose(); $brush.Dispose()
$out.Save("$r\compare-console-inputs.png", [System.Drawing.Imaging.ImageFormat]::Png)
$out.Dispose()
"done $(Get-Date -Format o)" | Set-Content "$r\compare-console-done.txt"
