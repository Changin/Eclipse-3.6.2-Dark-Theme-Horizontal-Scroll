param(
    [string]$Image,
    [int]$X0,
    [int]$Y0,
    [int]$X1,
    [int]$Y1,
    [string]$Out
)
# Prints a block of a screenshot as grey levels (0-9 per pixel, by luminance) plus the
# distinct colours, for checking small glyphs (e.g. the arrow of a drop-down button).
Add-Type -AssemblyName System.Drawing
$bmp = [System.Drawing.Bitmap]::FromFile($Image)
try {
    $lines = @("$Image  x=$X0..$X1 y=$Y0..$Y1")
    $colours = @{}
    for ($y = $Y0; $y -le $Y1; $y++) {
        $row = ""
        for ($x = $X0; $x -le $X1; $x++) {
            $c = $bmp.GetPixel($x, $y)
            $l = [int](($c.R * 299 + $c.G * 587 + $c.B * 114) / 1000)
            $row += [string][Math]::Min(9, [int]($l / 26))
            $k = "{0},{1},{2}" -f $c.R, $c.G, $c.B
            if ($colours.ContainsKey($k)) { $colours[$k]++ } else { $colours[$k] = 1 }
        }
        $lines += ("{0,4}: {1}" -f $y, $row)
    }
    $lines += "colours:"
    foreach ($k in ($colours.Keys | Sort-Object { -$colours[$_] })) { $lines += ("  {0} x{1}" -f $k, $colours[$k]) }
    $lines | Out-File -Encoding utf8 $Out
} finally {
    $bmp.Dispose()
}
