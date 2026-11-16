# Compares shot-tb-before.png and shot-tb-after.png: whole-window pixel diff
# (research\diff-tb-after.png + research\tb-diff.txt), zoomed crops of the main tool bar and
# the Console view tool bar, and a before/after picture for the README
# (research\compare-toolbars.png).
$root = Split-Path -Parent $PSScriptRoot
$r = "$root\research"
$rep = "$r\tb-diff.txt"
"TB COMPARE $(Get-Date -Format o)" | Set-Content $rep
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\diff-images.ps1" -A "$r\shot-tb-before.png" -B "$r\shot-tb-after.png" `
    -Out "$r\diff-tb-after.png" -Report $rep -Label "whole window"

# Crop boxes from the tool bar dump of the after run (image coordinates).
$lines = Get-Content "$r\toolbars-tb-after.txt"
$last = 0
for ($i = 0; $i -lt $lines.Count; $i++) { if ($lines[$i] -like '=== *') { $last = $i } }
$sec = $lines[$last..($lines.Count - 1)]
$m = [regex]::Match($sec[0], 'shell=(-?\d+),(-?\d+),')
$ox = [int]$m.Groups[1].Value; $oy = [int]$m.Groups[2].Value
$boxes = @{ main = @(100000, 100000, -1, -1); console = @(100000, 100000, -1, -1) }
$cur = @(); $isConsole = $false
function Add-Box($name, $x, $y, $w, $h) {
    $b = $boxes[$name]
    $b[0] = [Math]::Min($b[0], $x); $b[1] = [Math]::Min($b[1], $y)
    $b[2] = [Math]::Max($b[2], $x + $w); $b[3] = [Math]::Max($b[3], $y + $h)
}
$tbs = @(); $tb = $null
foreach ($l in $sec) {
    if ($l -like 'TOOLBAR *') { $tb = @{ items = @() }; $tbs += $tb; continue }
    $im = [regex]::Match($l, '^\s*\[(\d+)\] (\S+) at=(-?\d+),(-?\d+) size=(\d+)x(\d+) enabled=(\S+) tip=''(.*)''')
    if ($im.Success -and $tb -ne $null) {
        $tb.items += @{ x = [int]$im.Groups[3].Value - $ox; y = [int]$im.Groups[4].Value - $oy;
            w = [int]$im.Groups[5].Value; h = [int]$im.Groups[6].Value; tip = $im.Groups[8].Value }
    }
}
foreach ($t in $tbs) {
    if ($t.items.Count -eq 0) { continue }
    $console = @($t.items | Where-Object { $_.tip -match 'Console' }).Count -gt 0
    foreach ($it in $t.items) {
        # main tool bar only (the perspective bar on the far right has no drop-down arrows)
        if ($it.y -lt 100 -and $it.x -lt 1000) { Add-Box "main" $it.x $it.y $it.w $it.h }
        elseif ($console) { Add-Box "console" $it.x $it.y $it.w $it.h }
    }
}
$crops = @{}
foreach ($name in @("main", "console")) {
    $b = $boxes[$name]
    if ($b[2] -lt 0) { "no $name tool bar found" | Add-Content $rep; continue }
    $x = [Math]::Max(0, $b[0] - 4); $y = [Math]::Max(0, $b[1] - 3); $w = $b[2] - $b[0] + 8; $h = $b[3] - $b[1] + 6
    $crops[$name] = @($x, $y, $w, $h)
    "$name tool bar box: $x,$y ${w}x$h" | Add-Content $rep
    & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\diff-images.ps1" -A "$r\shot-tb-before.png" -B "$r\shot-tb-after.png" `
        -Out "$r\diff-tmp.png" -Report $rep -Label $name -X1 $x -Y1 $y -X2 ($x + $w) -Y2 ($y + $h)
    foreach ($t in @("tb-before", "tb-after")) {
        & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\crop-zoom.ps1" -Image "$r\shot-$t.png" `
            -Out "$r\crop-tb$name-$t.png" -X $x -Y $y -W $w -H $h -Zoom 3
    }
}
Remove-Item "$r\diff-tmp.png" -Force -ErrorAction SilentlyContinue

# README picture: main tool bar before / after, 2x, with labels.
Add-Type -AssemblyName System.Drawing
if ($crops.ContainsKey("main")) {
    $c = $crops["main"]; $z = 2; $head = 24
    $before = New-Object System.Drawing.Bitmap "$r\shot-tb-before.png"
    $after = New-Object System.Drawing.Bitmap "$r\shot-tb-after.png"
    $W = $c[2] * $z; $H = $c[3] * $z
    $out = New-Object System.Drawing.Bitmap $W, (2 * ($H + $head))
    $g = [System.Drawing.Graphics]::FromImage($out)
    $g.Clear([System.Drawing.Color]::FromArgb(60, 63, 65))
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
    $g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::ClearTypeGridFit
    $font = New-Object System.Drawing.Font "Malgun Gothic", 10, ([System.Drawing.FontStyle]::Bold)
    $brush = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(230, 230, 230))
    # Korean labels from code points (Windows PowerShell 5.1 reads BOM-less scripts as ANSI)
    $kBefore = -join [char[]](0xBCC0, 0xACBD, 0x20, 0xC804)   # "변경 전"
    $kAfter = -join [char[]](0xBCC0, 0xACBD, 0x20, 0xD6C4)    # "변경 후"
    $rows = @(@{ img = $before; t = "$kBefore (-Declip.darktoolbars=off)" }, @{ img = $after; t = $kAfter })
    for ($i = 0; $i -lt 2; $i++) {
        $top = $i * ($H + $head)
        $g.DrawString($rows[$i].t, $font, $brush, [single]6, [single]($top + 3))
        $g.DrawImage($rows[$i].img, (New-Object System.Drawing.Rectangle 0, ($top + $head), $W, $H),
            (New-Object System.Drawing.Rectangle $c[0], $c[1], $c[2], $c[3]), [System.Drawing.GraphicsUnit]::Pixel)
    }
    $g.Dispose(); $font.Dispose(); $brush.Dispose(); $before.Dispose(); $after.Dispose()
    $out.Save("$r\compare-toolbars.png", [System.Drawing.Imaging.ImageFormat]::Png)
    $out.Dispose()
}
"END" | Add-Content $rep
