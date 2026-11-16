# Measures what was painted for the widget / forms tests (run-widget-tests.ps1).
# Reads the last colour dump of each tag (research\colors-<tag>.txt: TREE / TABLE lines with
# header, line and column data, TAG lines with positions) and its screenshot, and writes:
#   - lists : column title row (bg, text, contrast), grid line pixels (most frequent colours
#             on the horizontal and vertical grid lines, and how many of them are light),
#             frame pixels (outer / inner line) of bordered ones
#   - tags  : bg / text / contrast of each tagged control, frames of bordered panels
# Output: research\widget-pixels.txt
param([string[]]$Tags = @("wt-prev", "wt-after"))
$root = Split-Path -Parent $PSScriptRoot
$out = "$root\research\widget-pixels.txt"
"WIDGET PIXELS $(Get-Date -Format o)" | Set-Content $out
$src = Get-Content "$root\scripts\analyze-console.ps1" -Raw
$start = $src.IndexOf('Add-Type -AssemblyName System.Drawing')
$end = $src.IndexOf('foreach ($tag in $Tags)')
Invoke-Expression $src.Substring($start, $end - $start)

function Rgb([int]$v) { "$(($v -shr 16) -band 255),$(($v -shr 8) -band 255),$($v -band 255)" }
function IsLight([int]$v) { ((($v -shr 16) -band 255) * 299 + (($v -shr 8) -band 255) * 587 + ($v -band 255) * 114) / 1000 -ge 160 }

# Colours along a horizontal or vertical run, most frequent first, and the number of light pixels.
function Run([Px]$img, [string]$kind, [int]$a, [int]$p1, [int]$p2) {
    $counts = @{}; $light = 0; $n = 0
    for ($i = $p1; $i -le $p2; $i++) {
        $v = if ($kind -eq 'h') { $img.At($i, $a) } else { $img.At($a, $i) }
        if ($v -lt 0) { continue }
        $n++
        if (IsLight $v) { $light++ }
        $k = Rgb $v
        if ($counts.ContainsKey($k)) { $counts[$k]++ } else { $counts[$k] = 1 }
    }
    $top = ($counts.GetEnumerator() | Sort-Object Value -Descending | Select-Object -First 3 | ForEach-Object { "$($_.Key) x$($_.Value)" }) -join '; '
    "$top (light $light of $n)"
}

foreach ($tag in $Tags) {
    $dumpFile = "$root\research\colors-$tag.txt"
    $png = "$root\research\shot-$tag.png"
    if (-not (Test-Path $dumpFile) -or -not (Test-Path $png)) { "== $tag : missing dump or screenshot" | Add-Content $out; continue }
    $lines = Get-Content $dumpFile
    $last = 0
    for ($i = 0; $i -lt $lines.Count; $i++) { if ($lines[$i] -like '=== *') { $last = $i } }
    $sec = $lines[$last..($lines.Count - 1)]
    $m = [regex]::Match($sec[0], 'shell=(-?\d+),(-?\d+),')
    $ox = [int]$m.Groups[1].Value; $oy = [int]$m.Groups[2].Value
    "" | Add-Content $out
    "== $tag ($($sec[0]))" | Add-Content $out
    $img = New-Object Px $png
    foreach ($l in $sec) {
        $lm = [regex]::Match($l, '^(TREE|TABLE) (\S+) at=(-?\d+),(-?\d+) size=(\d+)x(\d+) bg=(\S+) .* header=(true|false)/(\d+) lines=(true|false) itemH=(\d+) border=(true|false) cols=(\S*)')
        if ($lm.Success) {
            $isTree = $lm.Groups[1].Value -eq 'TREE'
            $name = $lm.Groups[2].Value
            $x = [int]$lm.Groups[3].Value - $ox; $y = [int]$lm.Groups[4].Value - $oy
            $w = [int]$lm.Groups[5].Value; $h = [int]$lm.Groups[6].Value
            $hv = $lm.Groups[8].Value -eq 'true'; $hh = [int]$lm.Groups[9].Value
            $lv = $lm.Groups[10].Value -eq 'true'; $ih = [int]$lm.Groups[11].Value
            $border = $lm.Groups[12].Value -eq 'true'
            $cols = @($lm.Groups[13].Value -split '\|' | Where-Object { $_ -ne '' } | ForEach-Object { [int]$_ })
            if (-not $hv -and -not $lv) { continue }
            "  $($lm.Groups[1].Value) $name at window $x,$y size ${w}x$h header=$hv/$hh lines=$lv itemH=$ih border=$border cols=$($cols -join ',')" | Add-Content $out
            # rows start below the header (tables: inside the client area; trees: the header is above it)
            if ($isTree) { $hy = $y - $hh; $rowTop = $y } else { $hy = $y; $rowTop = $y + $hh }
            if ($hv -and $hh -gt 0) {
                "      title row: $(MeasureBox $img ($x + 2) ($hy + 1) ([Math]::Min($w, 400) - 4) ($hh - 2))" | Add-Content $out
            }
            if ($lv -and $ih -gt 0) {
                $hz = @(); $yy = $rowTop + $ih - 1
                $bottom = $y + $h - 1
                $runs = @()
                while ($yy -le $bottom) { $runs += $yy; $yy += $ih }
                # the last two horizontal lines (below the rows: empty area) and the first one
                foreach ($ly in @($runs | Select-Object -First 1) + @($runs | Select-Object -Last 2)) {
                    "      grid row y=${ly}: $(Run $img 'h' $ly ($x + 1) ($x + [Math]::Min($w, 600) - 2))" | Add-Content $out
                }
                $cx = $x
                foreach ($cw in $cols) {
                    $cx += $cw
                    $lx = if ($isTree) { $cx - 1 } else { $cx }
                    if ($lx -ge $x + $w) { break }
                    "      grid col x=${lx}: $(Run $img 'v' $lx ($rowTop + 1) ($y + $h - 2))" | Add-Content $out
                }
            }
            if ($border) {
                $fy = if ($isTree) { $y - $hh } else { $y }
                $mid = [int]($y + $h / 2)
                "      frame outer/inner (left, middle): $(Rgb ($img.At($x - 2, $mid))) / $(Rgb ($img.At($x - 1, $mid)))" | Add-Content $out
                "      frame left outer line: $(Run $img 'v' ($x - 2) ($fy + 2) ($y + $h - 2))" | Add-Content $out
                "      frame left inner line: $(Run $img 'v' ($x - 1) ($fy + 1) ($y + $h - 1))" | Add-Content $out
            }
            continue
        }
        $tm = [regex]::Match($l, '^TAG (\S+) (\S+) at=(-?\d+),(-?\d+) size=(\d+)x(\d+)')
        if ($tm.Success) {
            $name = $tm.Groups[1].Value; $cls = $tm.Groups[2].Value
            $x = [int]$tm.Groups[3].Value - $ox; $y = [int]$tm.Groups[4].Value - $oy
            $w = [int]$tm.Groups[5].Value; $h = [int]$tm.Groups[6].Value
            if ($cls -eq 'Table' -or $cls -eq 'Tree') { continue }
            "  TAG $name $cls at window $x,$y size ${w}x$h" | Add-Content $out
            switch -Wildcard ($name) {
                'forms-scrolledform' {
                    # the heading is a gradient: its colours down the right edge (no text there),
                    # the title colour = most frequent colour of the title area
                    "      heading gradient (top to bottom, right edge): $(Run $img 'v' ($x + $w - 6) ($y) ($y + 34))" | Add-Content $out
                    $title = First ($img.Top($x + 4, $y + 4, 200, 22, -1, 0, 1))
                    $top = Rgb ($img.At($x + $w - 6, $y + 2))
                    "      heading title colour: $title, contrast with the lightest heading colour ($top): $(Contrast $title $top)" | Add-Content $out
                    "      page below the parts (bottom 40 px): $(MeasureBox $img ($x + 2) ($y + $h - 42) ($w - 4) 40)" | Add-Content $out
                }
                'date-*' {
                    "      field (without the button): $(MeasureBox $img ($x + 3) ($y + 3) ($w - 28) ($h - 6))" | Add-Content $out
                }
                'time' {
                    "      field (without the arrows): $(MeasureBox $img ($x + 3) ($y + 3) ($w - 26) ($h - 6))" | Add-Content $out
                }
                'section-*' {
                    "      title bar (top 22 px): $(MeasureBox $img ($x + 4) ($y + 2) ([Math]::Min($w, 260) - 8) 20)" | Add-Content $out
                }
                'ec-twistie' {
                    "      title (top 18 px): $(MeasureBox $img ($x) ($y) ([Math]::Min($w, 220)) 18)" | Add-Content $out
                }
                'search-panel' {
                    $mid = [int]($y + $h / 2)
                    "      inside: $(MeasureBox $img ($x + 2) ($y + 1) ($w - 4) ($h - 2))" | Add-Content $out
                    "      frame outer/inner (left, middle): $(Rgb ($img.At($x - 2, $mid))) / $(Rgb ($img.At($x - 1, $mid)))" | Add-Content $out
                    "      frame top inner line: $(Run $img 'h' ($y - 1) ($x) ($x + $w - 1))" | Add-Content $out
                }
                'calendar' {
                    $mid = [int]($y + $h / 2)
                    "      calendar: $(MeasureBox $img ($x + 2) ($y + 30) ($w - 4) ($h - 34))" | Add-Content $out
                    "      title: $(MeasureBox $img ($x + 30) ($y + 4) ($w - 60) 18)" | Add-Content $out
                    "      frame outer/inner (left, middle): $(Rgb ($img.At($x - 2, $mid))) / $(Rgb ($img.At($x - 1, $mid)))" | Add-Content $out
                    "      frame right inner/outer: $(Rgb ($img.At($x + $w, $mid))) / $(Rgb ($img.At($x + $w + 1, $mid)))" | Add-Content $out
                }
                default {
                    "      box: $(MeasureBox $img ($x + 3) ($y + 3) ($w - 6) ($h - 6))" | Add-Content $out
                }
            }
            continue
        }
    }
}
"END" | Add-Content $out
