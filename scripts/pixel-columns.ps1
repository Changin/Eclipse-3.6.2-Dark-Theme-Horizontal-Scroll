# Prints pixel colours of an image along a vertical or horizontal run, to locate thin lines.
#   pixel-columns.ps1 -Image x.png -X 135 -Y1 60 -Y2 110          (vertical run at x)
#   pixel-columns.ps1 -Image x.png -Y 80 -X1 100 -X2 160          (horizontal run at y)
param([string]$Image, [int]$X = -1, [int]$Y = -1, [int]$X1 = 0, [int]$X2 = 0, [int]$Y1 = 0, [int]$Y2 = 0, [string]$Out)
Add-Type -AssemblyName System.Drawing
$b = New-Object System.Drawing.Bitmap $Image
$lines = @()
try {
    if ($X -ge 0) {
        for ($yy = $Y1; $yy -le $Y2; $yy++) { $p = $b.GetPixel($X, $yy); $lines += "x=$X y=$yy : $($p.R),$($p.G),$($p.B)" }
    } else {
        for ($xx = $X1; $xx -le $X2; $xx++) { $p = $b.GetPixel($xx, $Y); $lines += "x=$xx y=$Y : $($p.R),$($p.G),$($p.B)" }
    }
} finally { $b.Dispose() }
$lines | Add-Content $Out
