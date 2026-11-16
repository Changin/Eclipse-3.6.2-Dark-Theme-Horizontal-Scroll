param(
    [string]$Image,
    [int]$Y,
    [int]$X0,
    [int]$X1,
    [int]$Step = 1,
    [string]$Out
)
# Prints the colours of one pixel row (x0..x1 at y) of a screenshot, for checking what a
# control really painted.
Add-Type -AssemblyName System.Drawing
$bmp = [System.Drawing.Bitmap]::FromFile($Image)
try {
    $lines = @()
    for ($x = $X0; $x -le $X1; $x += $Step) {
        $c = $bmp.GetPixel($x, $Y)
        $lines += ("{0},{1}: {2},{3},{4}" -f $x, $Y, $c.R, $c.G, $c.B)
    }
    $lines | Out-File -Encoding utf8 -Append $Out
} finally {
    $bmp.Dispose()
}
