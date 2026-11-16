# Measures the drop-down arrow of every DROP_DOWN tool item on shot-<tag>.png, using the
# item positions in toolbars-<tag>.txt (last dump). The arrow sits in the right-hand part
# of the item. Also checks that item positions are the same in both runs.
# Output: research\toolbar-pixels.txt
param([string[]]$Tags = @("tb-before", "tb-after"))
$root = Split-Path -Parent $PSScriptRoot
$out = "$root\research\toolbar-pixels.txt"
"TOOLBAR PIXELS $(Get-Date -Format o)" | Set-Content $out
Add-Type -AssemblyName System.Drawing
$layouts = @{}
foreach ($tag in $Tags) {
    $dumpFile = "$root\research\toolbars-$tag.txt"
    $png = "$root\research\shot-$tag.png"
    if (-not (Test-Path $dumpFile) -or -not (Test-Path $png)) { "== $tag : missing dump or screenshot" | Add-Content $out; continue }
    $lines = Get-Content $dumpFile
    $last = 0
    for ($i = 0; $i -lt $lines.Count; $i++) { if ($lines[$i] -like '=== *') { $last = $i } }
    $sec = $lines[$last..($lines.Count - 1)]
    $m = [regex]::Match($sec[0], 'shell=(-?\d+),(-?\d+),')
    $ox = [int]$m.Groups[1].Value; $oy = [int]$m.Groups[2].Value
    "== $tag ($($sec[0]))" | Add-Content $out
    $layout = New-Object System.Collections.ArrayList
    $bmp = New-Object System.Drawing.Bitmap $png
    try {
        $tbLine = ""
        foreach ($l in $sec) {
            if ($l -like 'TOOLBAR *') { $tbLine = $l; continue }
            $im = [regex]::Match($l, '^\s*\[(\d+)\] (\S+) at=(-?\d+),(-?\d+) size=(\d+)x(\d+) enabled=(\S+) tip=''(.*)'' text=''(.*)''$')
            if (-not $im.Success) { continue }
            $kind = $im.Groups[2].Value
            $x = [int]$im.Groups[3].Value - $ox; $y = [int]$im.Groups[4].Value - $oy
            $w = [int]$im.Groups[5].Value; $h = [int]$im.Groups[6].Value
            [void]$layout.Add("$($im.Groups[8].Value)|$kind|$x,$y,${w}x$h")
            if ($kind -ne "DROP_DOWN") { continue }
            $x2 = $x + $w - 1; $x1 = $x2 - 13
            $maxL = -1; $light = 0; $counts = @{}
            for ($yy = $y; $yy -lt $y + $h; $yy++) {
                for ($xx = $x1; $xx -le $x2; $xx++) {
                    if ($xx -lt 0 -or $yy -lt 0 -or $xx -ge $bmp.Width -or $yy -ge $bmp.Height) { continue }
                    $p = $bmp.GetPixel($xx, $yy)
                    $lum = [int](($p.R * 299 + $p.G * 587 + $p.B * 114) / 1000)
                    if ($lum -gt $maxL) { $maxL = $lum }
                    if ($lum -ge 150) { $light++ }
                    $k = "$($p.R),$($p.G),$($p.B)"
                    if ($counts.ContainsKey($k)) { $counts[$k]++ } else { $counts[$k] = 1 }
                }
            }
            $top = $counts.GetEnumerator() | Sort-Object Value -Descending | Select-Object -First 3 |
                ForEach-Object { "$($_.Key) x$($_.Value)" }
            "  '$($im.Groups[8].Value)' enabled=$($im.Groups[7].Value) arrow box=$x1,$y-$x2,$($y + $h - 1): brightest lum=$maxL, light px(lum>=150)=$light; top: $($top -join '; ')" | Add-Content $out
        }
    } finally { $bmp.Dispose() }
    $layouts[$tag] = $layout
}
if ($layouts.Count -eq 2) {
    $a = $layouts[$Tags[0]]; $b = $layouts[$Tags[1]]
    $same = ($a.Count -eq $b.Count)
    if ($same) { for ($i = 0; $i -lt $a.Count; $i++) { if ($a[$i] -ne $b[$i]) { $same = $false; "  layout differs: $($a[$i])  vs  $($b[$i])" | Add-Content $out } } }
    "tool item layout identical in both runs: $same ($($a.Count) vs $($b.Count) items)" | Add-Content $out
}
"END" | Add-Content $out
