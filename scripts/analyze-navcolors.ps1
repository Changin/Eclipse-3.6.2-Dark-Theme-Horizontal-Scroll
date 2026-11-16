# Reads the colour dumps of nav-before / nav-after (last dump of each), finds every tree
# item on both screenshots and reports the text colour actually painted (most frequent
# pixel colour that is far from the item background) next to the colour the item carries.
# Output: research\navcolor-pixels.txt
param([string[]]$Tags = @("nav-before", "nav-after"))
$root = Split-Path -Parent $PSScriptRoot
$out = "$root\research\navcolor-pixels.txt"
"NAVCOLOR PIXELS $(Get-Date -Format o)" | Set-Content $out
Add-Type -AssemblyName System.Drawing
foreach ($tag in $Tags) {
    $dumpFile = "$root\research\colors-$tag.txt"
    $png = "$root\research\shot-$tag.png"
    if (-not (Test-Path $dumpFile) -or -not (Test-Path $png)) { "== $tag : missing dump or screenshot" | Add-Content $out; continue }
    $lines = Get-Content $dumpFile
    # keep only the last dump section
    $last = 0
    for ($i = 0; $i -lt $lines.Count; $i++) { if ($lines[$i] -like '=== *') { $last = $i } }
    $sec = $lines[$last..($lines.Count - 1)]
    $m = [regex]::Match($sec[0], 'shell=(-?\d+),(-?\d+),')
    $ox = [int]$m.Groups[1].Value; $oy = [int]$m.Groups[2].Value
    "== $tag ($($sec[0]))" | Add-Content $out
    $bmp = New-Object System.Drawing.Bitmap $png
    try {
        $tree = ""
        foreach ($l in $sec) {
            if ($l -like 'TREE *') { $tree = ($l -split ' ')[1]; "  $l" | Add-Content $out; continue }
            $im = [regex]::Match($l, '^\s*"(.*)" at=(-?\d+),(-?\d+) size=(\d+)x(\d+) item=(\S+) cell0=(\S+) bg0=(\S+)(.*)$')
            if (-not $im.Success) { continue }
            $text = $im.Groups[1].Value
            $x = [int]$im.Groups[2].Value - $ox; $y = [int]$im.Groups[3].Value - $oy
            $w = [int]$im.Groups[4].Value; $h = [int]$im.Groups[5].Value
            $bg = $im.Groups[8].Value -split ','
            $counts = @{}
            for ($yy = $y; $yy -lt $y + $h -and $yy -lt $bmp.Height; $yy++) {
                for ($xx = $x; $xx -lt $x + $w -and $xx -lt $bmp.Width; $xx++) {
                    if ($xx -lt 0 -or $yy -lt 0) { continue }
                    $p = $bmp.GetPixel($xx, $yy)
                    $d = [Math]::Max([Math]::Abs($p.R - [int]$bg[0]), [Math]::Max([Math]::Abs($p.G - [int]$bg[1]), [Math]::Abs($p.B - [int]$bg[2])))
                    if ($d -lt 60) { continue }
                    $k = "$($p.R),$($p.G),$($p.B)"
                    if ($counts.ContainsKey($k)) { $counts[$k]++ } else { $counts[$k] = 1 }
                }
            }
            $top = $counts.GetEnumerator() | Sort-Object Value -Descending | Select-Object -First 2 |
                ForEach-Object { "$($_.Key) x$($_.Value)" }
            "    [$tree] `"$text`" img=$x,$y ${w}x$h cell0=$($im.Groups[7].Value) item=$($im.Groups[6].Value)$($im.Groups[9].Value) -> painted: $($top -join '; ')" | Add-Content $out
        }
    } finally { $bmp.Dispose() }
}
"END" | Add-Content $out
