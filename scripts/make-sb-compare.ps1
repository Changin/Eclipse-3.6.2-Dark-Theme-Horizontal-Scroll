# Side-by-side crops of the scroll bar areas, before (left) vs after (right), zoomed 2x.
$root = Split-Path -Parent $PSScriptRoot
$r = "$root\research"
$crops = @(
    @{ name = "editor-right"; x = 1560; y = 300; w = 130; h = 560 },
    @{ name = "outline-errorlog"; x = 1740; y = 700; w = 190; h = 310 }
)
Add-Type -AssemblyName System.Drawing
foreach ($c in $crops) {
    foreach ($t in @("sb-before", "sb-after")) {
        & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\crop-zoom.ps1" -Image "$r\shot-$t.png" `
            -Out "$r\crop-$($c.name)-$t.png" -X $c.x -Y $c.y -W $c.w -H $c.h -Zoom 2
    }
    $a = New-Object System.Drawing.Bitmap "$r\crop-$($c.name)-sb-before.png"
    $b = New-Object System.Drawing.Bitmap "$r\crop-$($c.name)-sb-after.png"
    $gap = 16
    $out = New-Object System.Drawing.Bitmap ($a.Width + $gap + $b.Width), ([Math]::Max($a.Height, $b.Height))
    $g = [System.Drawing.Graphics]::FromImage($out)
    $g.Clear([System.Drawing.Color]::Magenta)
    $g.DrawImage($a, 0, 0)
    $g.DrawImage($b, $a.Width + $gap, 0)
    $g.Dispose(); $a.Dispose(); $b.Dispose()
    $out.Save("$r\compare-$($c.name).png", [System.Drawing.Imaging.ImageFormat]::Png)
    $out.Dispose()
}
"done" | Set-Content "$r\compare-done.txt"
