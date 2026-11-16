# Locates the table / tree grid lines in research\widgetprobe-native.png (window coordinates).
# Table client origin = window (15,38); tree client origin = window (354,62) (from widgetprobe.txt).
$root = Split-Path -Parent $PSScriptRoot
$img = "$root\research\widgetprobe-native.png"
$o = "$root\research\gridlines.txt"
"GRIDLINES $(Get-Date -Format o)" | Set-Content $o
Add-Type -AssemblyName System.Drawing
$b = New-Object System.Drawing.Bitmap $img
function Run([string]$label, [int]$x1, [int]$y1, [int]$x2, [int]$y2) {
    "== $label" | Add-Content $o
    $lines = @()
    if ($x1 -eq $x2) { for ($y = $y1; $y -le $y2; $y++) { $p = $b.GetPixel($x1, $y); $lines += "  x=$x1 y=$y : $($p.R),$($p.G),$($p.B)" } }
    else { for ($x = $x1; $x -le $x2; $x++) { $p = $b.GetPixel($x, $y1); $lines += "  x=$x y=$y1 : $($p.R),$($p.G),$($p.B)" } }
    $lines | Add-Content $o
}
try {
    Run "table vertical run inside column 0 (client x=15)" 30 58 30 105
    Run "table horizontal run across the col0/col1 boundary (client y=32)" 128 70 142 70
    Run "table horizontal run across the col1/col2 boundary" 208 70 222 70
    Run "tree vertical run inside column 0 (client x=26)" 380 58 380 105
    Run "tree horizontal run across the col0/col1 boundary (client y=10)" 466 72 480 72
} finally { $b.Dispose() }
