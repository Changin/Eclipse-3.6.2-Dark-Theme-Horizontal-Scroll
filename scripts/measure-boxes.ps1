# Measures background, text colour and contrast in given boxes of screenshots.
#   measure-boxes.ps1 -Images a.png,b.png -Boxes "name:x,y,w,h;name2:x,y,w,h" -Out report.txt
# (window pixel coordinates; same method as analyze-console.ps1)
param([string[]]$Images, [string]$Boxes, [string]$Out)
$images = @($Images | ForEach-Object { $_ -split ',' } | Where-Object { $_ -ne '' })
$src = Get-Content "$(Split-Path -Parent $PSScriptRoot)\scripts\analyze-console.ps1" -Raw
# reuse the Px class and helper functions from analyze-console.ps1
$start = $src.IndexOf('Add-Type -AssemblyName System.Drawing')
$end = $src.IndexOf('foreach ($tag in $Tags)')
Invoke-Expression $src.Substring($start, $end - $start)
"BOXES $(Get-Date -Format o)" | Set-Content $Out
foreach ($imgPath in $images) {
    "== $(Split-Path $imgPath -Leaf)" | Add-Content $Out
    $img = New-Object Px $imgPath
    foreach ($b in ($Boxes -split ';')) {
        if ($b -eq '') { continue }
        $name, $rect = $b -split ':'
        $x, $y, $w, $h = ($rect -split ',') | ForEach-Object { [int]$_ }
        "  $name ($x,$y ${w}x$h): $(MeasureBox $img $x $y $w $h)" | Add-Content $Out
    }
}
"END" | Add-Content $Out
