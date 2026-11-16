# Measure the compare editor in research\shot-<tag>.png at the positions CompareTest wrote to
# research\compare-<tag>.txt (last dump): the lines the viewer draws around each change in both
# text panes, the background of changed words, the centre connector, the side rulers and the
# overview ruler. Colours are listed with their contrast ratio (WCAG) against the pane
# background. Appends to research\compare-pixels.txt.
#   analyze-compare.ps1 cmp2-prev cmp2-after ...
$root = Split-Path -Parent $PSScriptRoot
$out = "$root\research\compare-pixels.txt"
Add-Type -AssemblyName System.Drawing

function Lin([double]$c) { $s = $c / 255.0; if ($s -le 0.03928) { $s / 12.92 } else { [math]::Pow(($s + 0.055) / 1.055, 2.4) } }
function Lum($c) { 0.2126 * (Lin $c.R) + 0.7152 * (Lin $c.G) + 0.0722 * (Lin $c.B) }
function Contrast($a, $b) {
    $la = Lum $a; $lb = Lum $b
    [math]::Round(([math]::Max($la, $lb) + 0.05) / ([math]::Min($la, $lb) + 0.05), 2)
}
function Key($c) { "$($c.R),$($c.G),$($c.B)" }

# Runs of one colour down a column (image coordinates), skipping the background colour.
function ColumnRuns($bmp, [int]$x, [int]$y0, [int]$y1, $bg) {
    $runs = New-Object System.Collections.ArrayList
    $start = $y0; $prev = $null
    for ($y = $y0; $y -le $y1 + 1; $y++) {
        $k = if ($y -le $y1) { Key ($bmp.GetPixel($x, $y)) } else { "end" }
        if ($k -ne $prev) {
            if ($null -ne $prev -and $prev -ne (Key $bg)) {
                [void]$runs.Add("y=$start" + $(if ($y - $start -gt 1) { "..$($y - 1)" } else { "" }) + " ($prev)")
            }
            $start = $y; $prev = $k
        }
    }
    return $runs
}

function Histogram($bmp, [int]$x0, [int]$y0, [int]$x1, [int]$y1) {
    $h = @{}
    for ($y = $y0; $y -le $y1; $y++) {
        for ($x = $x0; $x -le $x1; $x++) {
            $k = Key ($bmp.GetPixel($x, $y))
            if ($h.ContainsKey($k)) { $h[$k]++ } else { $h[$k] = 1 }
        }
    }
    return $h
}

function ToColor([string]$k) { $p = $k.Split(','); [System.Drawing.Color]::FromArgb([int]$p[0], [int]$p[1], [int]$p[2]) }

foreach ($tag in $args) {
    $dump = "$root\research\compare-$tag.txt"
    $shot = "$root\research\shot-$tag.png"
    if (-not (Test-Path $dump) -or -not (Test-Path $shot)) { "== $tag : missing dump or screenshot" | Add-Content $out; continue }
    $lines = Get-Content $dump
    $last = 0
    for ($i = 0; $i -lt $lines.Count; $i++) { if ($lines[$i] -like '=== *') { $last = $i } }
    $block = $lines[$last..($lines.Count - 1)]
    $sx = 0; $sy = 0
    if ($block[0] -match 'shell=(-?\d+),(-?\d+),') { $sx = [int]$Matches[1]; $sy = [int]$Matches[2] }
    $parts = @{}
    $ranges = @{ LEFT = New-Object System.Collections.ArrayList; RIGHT = New-Object System.Collections.ArrayList }
    $cur = $null
    foreach ($l in $block) {
        if ($l -match '^(LEFT|RIGHT|ANCESTOR|CENTER|LEFTCANVAS|RIGHTCANVAS|BIRDSEYE|SUMMARY) at=(-?\d+),(-?\d+) size=(\d+)x(\d+)') {
            $parts[$Matches[1]] = @{ x = [int]$Matches[2] - $sx; y = [int]$Matches[3] - $sy; w = [int]$Matches[4]; h = [int]$Matches[5] }
            $cur = $Matches[1]
        } elseif ($l -match '^\s+RANGE \S+ bg=(\S+) .* at=(-?\d+),(-?\d+) size=(\d+)x(\d+) "(.*)"$' -and $ranges.ContainsKey($cur)) {
            [void]$ranges[$cur].Add(@{ bg = $Matches[1]; x = [int]$Matches[2] - $sx; y = [int]$Matches[3] - $sy;
                    w = [int]$Matches[4]; h = [int]$Matches[5]; t = $Matches[6] })
        }
    }
    $fields = @($block | Where-Object { $_ -match '^(THEME|COLOR|FIELD (SELECTED_|OUTGOING|INCOMING|CONFLICT|fBackground))' })
    $bmp = New-Object System.Drawing.Bitmap $shot
    try {
        "== $tag ($(Split-Path $shot -Leaf), dump $($block[0]))" | Add-Content $out
        $fields | ForEach-Object { "  $_" } | Add-Content $out
        if (-not $parts.ContainsKey("LEFT")) { "  (no text panes in the dump)" | Add-Content $out; continue }
        $bg = $bmp.GetPixel($parts.LEFT.x + $parts.LEFT.w - 20, $parts.LEFT.y + $parts.LEFT.h - 5)
        "  pane background (measured): $(Key $bg)" | Add-Content $out
        foreach ($p in @("LEFT", "RIGHT")) {
            $r = $parts[$p]
            $x = $r.x + $r.w - 40
            $runs = ColumnRuns $bmp $x $r.y ($r.y + 400) $bg
            "  $p pane, column x=$x, top 400 px: lines and bands that are not background:" | Add-Content $out
            foreach ($run in $runs) {
                $k = ($run -replace '^.*\((.*)\)$', '$1')
                "    $run contrast $(Contrast (ToColor $k) $bg)" | Add-Content $out
            }
            foreach ($t in $ranges[$p]) {
                if ($t.y + $t.h -gt $r.y + $r.h -or $t.h -gt 17) { continue }  # below the fold / two lines
                $h = Histogram $bmp ($t.x + 1) ($t.y + 1) ($t.x + $t.w - 2) ($t.y + $t.h - 2)
                $top = $h.GetEnumerator() | Sort-Object Value -Descending | Select-Object -First 2
                $fill = $top[0].Key
                "    changed word `"$($t.t)`": style bg=$($t.bg); on screen most common $fill (contrast to pane $(Contrast (ToColor $fill) $bg)), next $($top[1].Key)" | Add-Content $out
            }
        }
        foreach ($p in @("CENTER", "LEFTCANVAS", "RIGHTCANVAS", "BIRDSEYE")) {
            if (-not $parts.ContainsKey($p)) { continue }
            $r = $parts[$p]
            $cols = switch ($p) {
                "CENTER" { @(1, [int]($r.w / 2), ($r.w - 2)) }
                "LEFTCANVAS" { @(3, 4) }
                "RIGHTCANVAS" { @(0, 1) }
                "BIRDSEYE" { @(2, [int]($r.w / 2)) }
            }
            foreach ($cx in $cols) {
                $runs = ColumnRuns $bmp ($r.x + $cx) $r.y ($r.y + [math]::Min($r.h - 1, 400)) $bg
                $txt = ($runs | Select-Object -First 12 | ForEach-Object {
                        $k = ($_ -replace '^.*\((.*)\)$', '$1'); "$_ c=$(Contrast (ToColor $k) $bg)" }) -join '; '
                "  $p column +$cx : $txt" | Add-Content $out
            }
        }
    } finally { $bmp.Dispose() }
}
"analysis done $(Get-Date -Format o)" | Add-Content $out
