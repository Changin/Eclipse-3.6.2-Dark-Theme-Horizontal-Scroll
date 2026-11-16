# Measures the text the black text tests are about (run-text-tests.ps1), in the last colour dump of
# each tag and its screenshot:
#   CLABEL   : status line labels ("Writable", "Smart Insert", "line : column", messages) and others
#   GROUP    : the title of each group box (the title row, as wide as the title text)
#   TOOLITEM : tool bar buttons with text (perspective bar, the test view's tool bar)
#   TAG      : the tagged controls of the test view (text areas, text field, label)
# Per box: bg (most frequent colour), black = pixels darker than 30 in every channel, inks = the most
# frequent colours at least 40 away from bg with their contrast, low = the lowest contrast among
# inks with 15+ pixels. Output: research\text-pixels.txt
param([string[]]$Tags = @("bt-prev", "bt-after"))
$Tags = @($Tags | ForEach-Object { $_ -split ',' } | Where-Object { $_ -ne '' })
$root = Split-Path -Parent $PSScriptRoot
$out = "$root\research\text-pixels.txt"
"TEXT PIXELS $(Get-Date -Format o)" | Set-Content $out -Encoding UTF8
$src = Get-Content "$root\scripts\analyze-console.ps1" -Raw
$start = $src.IndexOf('Add-Type -AssemblyName System.Drawing')
$end = $src.IndexOf('foreach ($tag in $Tags)')
Invoke-Expression $src.Substring($start, $end - $start)

function Rgb([int]$v) { "$(($v -shr 16) -band 255),$(($v -shr 8) -band 255),$($v -band 255)" }

function MeasureText([Px]$img, [int]$x, [int]$y, [int]$w, [int]$h) {
    $bg = First ($img.Top($x, $y, $w, $h, -1, 0, 1))
    if ($bg -eq '') { return "empty box" }
    $black = 0
    for ($yy = [Math]::Max(0, $y); $yy -lt [Math]::Min($img.H, $y + $h); $yy++) {
        for ($xx = [Math]::Max(0, $x); $xx -lt [Math]::Min($img.W, $x + $w); $xx++) {
            $v = $img.At($xx, $yy)
            if ((($v -shr 16) -band 255) -lt 30 -and (($v -shr 8) -band 255) -lt 30 -and ($v -band 255) -lt 30) { $black++ }
        }
    }
    $top = $img.Top($x, $y, $w, $h, (Pack $bg), 40, 4)
    $inks = @()
    $low = $null
    foreach ($part in ($top -split ';')) {
        $p = $part.Trim()
        if ($p -eq '') { continue }
        $c = ($p -split ' ')[0]; $n = [int](($p -split ' x')[1])
        $cr = Contrast $c $bg
        $inks += "$c x$n ($cr)"
        if ($n -ge 15 -and ($low -eq $null -or $cr -lt $low)) { $low = $cr }
    }
    "bg=$bg black=$black low=$(if ($low -eq $null) { '-' } else { $low }) inks: $($inks -join '; ')"
}

foreach ($tag in $Tags) {
    $dumpFile = "$root\research\colors-$tag.txt"
    $png = "$root\research\shot-$tag.png"
    if (-not (Test-Path $dumpFile) -or -not (Test-Path $png)) { "== $tag : missing dump or screenshot" | Add-Content $out -Encoding UTF8; continue }
    $lines = Get-Content $dumpFile -Encoding UTF8
    $last = 0
    for ($i = 0; $i -lt $lines.Count; $i++) { if ($lines[$i] -like '=== *') { $last = $i } }
    $sec = $lines[$last..($lines.Count - 1)]
    $m = [regex]::Match($sec[0], 'shell=(-?\d+),(-?\d+),')
    $ox = [int]$m.Groups[1].Value; $oy = [int]$m.Groups[2].Value
    "" | Add-Content $out -Encoding UTF8
    "== $tag ($($sec[0]))" | Add-Content $out -Encoding UTF8
    $img = New-Object Px $png
    foreach ($l in $sec) {
        $cm = [regex]::Match($l, '^CLABEL "(.*)" at=(-?\d+),(-?\d+) size=(\d+)x(\d+) fg=(\S+) bg=(\S+) parent=(\S+)')
        if ($cm.Success) {
            $x = [int]$cm.Groups[2].Value - $ox; $y = [int]$cm.Groups[3].Value - $oy
            $w = [int]$cm.Groups[4].Value; $h = [int]$cm.Groups[5].Value
            if ($w -lt 6 -or $h -lt 6 -or $cm.Groups[1].Value -eq '') { continue }
            $parent = $cm.Groups[8].Value.Substring($cm.Groups[8].Value.LastIndexOf('.') + 1)
            "  CLABEL `"$($cm.Groups[1].Value)`" ($parent, fg=$($cm.Groups[6].Value)) at $x,$y ${w}x${h}: $(MeasureText $img ($x + 2) ($y + 2) ($w - 4) ($h - 4))" | Add-Content $out -Encoding UTF8
            continue
        }
        $gm = [regex]::Match($l, '^GROUP "(.*)" at=(-?\d+),(-?\d+) size=(\d+)x(\d+) title=(\d+)x(\d+)')
        if ($gm.Success) {
            $x = [int]$gm.Groups[2].Value - $ox; $y = [int]$gm.Groups[3].Value - $oy
            $tw = [int]$gm.Groups[6].Value; $th = [int]$gm.Groups[7].Value
            "  GROUP `"$($gm.Groups[1].Value)`" at $x,$y title ${tw}x${th}: $(MeasureText $img ($x + 6) $y ($tw + 8) $th)" | Add-Content $out -Encoding UTF8
            continue
        }
        $tm = [regex]::Match($l, '^TOOLITEM "(.*)" at=(-?\d+),(-?\d+) size=(\d+)x(\d+) selected=(\S+) enabled=(\S+) barBg=(\S+) bar=(\S+)')
        if ($tm.Success) {
            $x = [int]$tm.Groups[2].Value - $ox; $y = [int]$tm.Groups[3].Value - $oy
            $w = [int]$tm.Groups[4].Value; $h = [int]$tm.Groups[5].Value
            if ($x -lt 0 -or $y -lt 0) { continue }
            "  TOOLITEM `"$($tm.Groups[1].Value)`" (bar $($tm.Groups[9].Value), selected=$($tm.Groups[6].Value), enabled=$($tm.Groups[7].Value)) at $x,$y ${w}x${h}: $(MeasureText $img ($x + 3) ($y + 3) ($w - 6) ($h - 6))" | Add-Content $out -Encoding UTF8
            continue
        }
        $am = [regex]::Match($l, '^TAG (\S+) (\S+) at=(-?\d+),(-?\d+) size=(\d+)x(\d+) bg=(\S+) fg=(\S+)')
        if ($am.Success) {
            $name = $am.Groups[1].Value; $cls = $am.Groups[2].Value
            if ($cls -eq 'Group' -or $cls -eq 'ToolBar') { continue }
            $x = [int]$am.Groups[3].Value - $ox; $y = [int]$am.Groups[4].Value - $oy
            $w = [int]$am.Groups[5].Value; $h = [int]$am.Groups[6].Value
            # inside the 2 px frame and away from the vertical scroll bar of text areas
            $iw = if ($cls -eq 'StyledText' -or $cls -eq 'Combo') { $w - 6 - 20 } else { $w - 6 }
            "  TAG $name $cls (bg=$($am.Groups[7].Value) fg=$($am.Groups[8].Value)) at $x,$y ${w}x${h}: $(MeasureText $img ($x + 3) ($y + 3) $iw ($h - 6))" | Add-Content $out -Encoding UTF8
        }
    }
}
"END" | Add-Content $out -Encoding UTF8

