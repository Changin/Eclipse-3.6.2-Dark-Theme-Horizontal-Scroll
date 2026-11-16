# Regression diffs for this change (previous jar vs new jar, same scene):
#   - every text area of the scene (editors and consoles: STYLEDTEXT of the last dump, plus 30 px of
#     ruler on the left) must be unchanged
#   - the whole window: where it changed (expected: tables, buttons, date fields, frames, forms)
# Pairs are "before:after" tags. Output: research\widget-diff.txt (or -Report <name> in research\),
# research\diff-<after>-*.png
param([string[]]$Pairs = @("wt-prev:wt-after", "wt-prev:wt-off", "pf-prev:pf-after", "ci-prev:ci-new", "xs-prev:xs-new"),
    [string]$Report = "widget-diff.txt")
# (powershell -File passes "a,b" as one string)
$Pairs = @($Pairs | ForEach-Object { $_ -split ',' } | Where-Object { $_ -ne '' })
$root = Split-Path -Parent $PSScriptRoot
$rep = "$root\research\$Report"
"WIDGET DIFF $(Get-Date -Format o)" | Set-Content $rep
foreach ($pair in $Pairs) {
    $a, $b = $pair -split ':'
    $pa = "$root\research\shot-$a.png"; $pb = "$root\research\shot-$b.png"
    if (-not (Test-Path $pa) -or -not (Test-Path $pb)) { "== $pair : missing screenshot" | Add-Content $rep; continue }
    "" | Add-Content $rep
    "######## $a -> $b" | Add-Content $rep
    $lines = Get-Content "$root\research\colors-$b.txt"
    $last = 0
    for ($i = 0; $i -lt $lines.Count; $i++) { if ($lines[$i] -like '=== *') { $last = $i } }
    $sec = $lines[$last..($lines.Count - 1)]
    $m = [regex]::Match($sec[0], 'shell=(-?\d+),(-?\d+),')
    $ox = [int]$m.Groups[1].Value; $oy = [int]$m.Groups[2].Value
    $n = 0
    foreach ($l in $sec) {
        $s = [regex]::Match($l, '^STYLEDTEXT at=(-?\d+),(-?\d+) size=(\d+)x(\d+) .*lineStyleListener=(\S+)')
        if (-not $s.Success) { continue }
        $w = [int]$s.Groups[3].Value; $h = [int]$s.Groups[4].Value
        if ($w -lt 50 -or $h -lt 30) { continue }
        $n++
        $x1 = [int]$s.Groups[1].Value - $ox; $y1 = [int]$s.Groups[2].Value - $oy
        $kind = if ($s.Groups[5].Value -eq 'true') { "text area with line styles (console / XML editor)" } else { "editor" }
        & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\diff-images.ps1" -A $pa -B $pb `
            -Out "$root\research\diff-$b-text$n.png" -Report $rep -X1 ([Math]::Max(0, $x1 - 30)) -Y1 $y1 `
            -X2 ($x1 + $w - 1) -Y2 ($y1 + $h - 1) -Label "$kind $n (${w}x$h at $x1,$y1)"
    }
    & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\diff-images.ps1" -A $pa -B $pb `
        -Out "$root\research\diff-$b-window.png" -Report $rep -Label "whole window"
}
"END" | Add-Content $rep
