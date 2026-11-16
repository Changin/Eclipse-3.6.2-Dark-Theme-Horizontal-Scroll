# Prints the colours of boxes of screenshots: bg (most frequent) and the most frequent colours at least
# 40 away from it, with their contrast against bg.
#   sample-box.ps1 -Specs "shot-sq-after.png|label|x|y|w|h;..."  (paths relative to research\)
# Output: research\sample-box.txt
param([string]$Specs)
$root = Split-Path -Parent $PSScriptRoot
$out = "$root\research\sample-box.txt"
"SAMPLE $(Get-Date -Format o)" | Set-Content $out -Encoding UTF8
$src = Get-Content "$root\scripts\analyze-console.ps1" -Raw
$start = $src.IndexOf('Add-Type -AssemblyName System.Drawing')
$end = $src.IndexOf('foreach ($tag in $Tags)')
Invoke-Expression $src.Substring($start, $end - $start)
$cache = @{}
foreach ($s in ($Specs -split ';')) {
    if ($s -eq '') { continue }
    $p = $s -split '\|'
    if (-not $cache.ContainsKey($p[0])) { $cache[$p[0]] = New-Object Px "$root\research\$($p[0])" }
    $img = $cache[$p[0]]
    $x = [int]$p[2]; $y = [int]$p[3]; $w = [int]$p[4]; $h = [int]$p[5]
    $bg = First ($img.Top($x, $y, $w, $h, -1, 0, 1))
    $top = $img.Top($x, $y, $w, $h, (Pack $bg), 40, 5)
    $inks = @()
    foreach ($part in ($top -split ';')) {
        $q = $part.Trim(); if ($q -eq '') { continue }
        $c = ($q -split ' ')[0]
        $inks += "$q ($(Contrast $c $bg))"
    }
    "$($p[0]) $($p[1]) [$x,$y ${w}x$h]: bg=$bg inks: $($inks -join '; ')" | Add-Content $out -Encoding UTF8
}
"END" | Add-Content $out -Encoding UTF8
