# XML editor (WTP, *.xsql) must look exactly the same with and without the new features:
# its Highlighter is a LineStyleListener like the consoles, and must not get the console fix.
# Diffs the editor text area (largest STYLEDTEXT of the last dump) of shot-xs-before/after.png.
# Output: research\xs-diff.txt
$root = Split-Path -Parent $PSScriptRoot
$rep = "$root\research\xs-diff.txt"
"XS DIFF $(Get-Date -Format o)" | Set-Content $rep
foreach ($tag in @("xs-before", "xs-after")) {
    $lines = Get-Content "$root\research\colors-$tag.txt"
    $last = 0
    for ($i = 0; $i -lt $lines.Count; $i++) { if ($lines[$i] -like '=== *') { $last = $i } }
    $lines[$last..($lines.Count - 1)] | Where-Object { $_ -like 'STYLEDTEXT *' } | ForEach-Object { "$tag : $_" } | Add-Content $rep
}
$lines = Get-Content "$root\research\colors-xs-after.txt"
$last = 0
for ($i = 0; $i -lt $lines.Count; $i++) { if ($lines[$i] -like '=== *') { $last = $i } }
$sec = $lines[$last..($lines.Count - 1)]
$m = [regex]::Match($sec[0], 'shell=(-?\d+),(-?\d+),')
$ox = [int]$m.Groups[1].Value; $oy = [int]$m.Groups[2].Value
$best = $null; $bestArea = 0
foreach ($l in $sec) {
    $s = [regex]::Match($l, '^STYLEDTEXT at=(-?\d+),(-?\d+) size=(\d+)x(\d+)')
    if ($s.Success) {
        $area = [int]$s.Groups[3].Value * [int]$s.Groups[4].Value
        if ($area -gt $bestArea) { $bestArea = $area; $best = $s }
    }
}
if ($best) {
    $x1 = [int]$best.Groups[1].Value - $ox; $y1 = [int]$best.Groups[2].Value - $oy
    $x2 = $x1 + [int]$best.Groups[3].Value - 1; $y2 = $y1 + [int]$best.Groups[4].Value - 1
    & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\diff-images.ps1" -A "$root\research\shot-xs-before.png" `
        -B "$root\research\shot-xs-after.png" -Out "$root\research\diff-xs-editor.png" -Report $rep `
        -X1 ($x1 - 30) -Y1 $y1 -X2 $x2 -Y2 $y2 -Label "XML editor text + rulers"
} else { "no STYLEDTEXT found" | Add-Content $rep }
"END" | Add-Content $rep
