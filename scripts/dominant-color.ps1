# Report the most frequent colours inside a rectangle of a PNG (e.g. an editor's background).
# Appends one line per call to -Out.
param(
    [Parameter(Mandatory = $true)][string]$Image,
    [int]$X1, [int]$Y1, [int]$X2, [int]$Y2,
    [int]$Step = 4,
    [string]$Label = "",
    [string]$Out = "$(Split-Path -Parent $PSScriptRoot)\research\pixels.txt"
)
Add-Type -AssemblyName System.Drawing
$bmp = New-Object System.Drawing.Bitmap $Image
try {
    $counts = @{}
    for ($y = $Y1; $y -le $Y2 -and $y -lt $bmp.Height; $y += $Step) {
        for ($x = $X1; $x -le $X2 -and $x -lt $bmp.Width; $x += $Step) {
            $p = $bmp.GetPixel($x, $y)
            $k = "$($p.R),$($p.G),$($p.B)"
            if ($counts.ContainsKey($k)) { $counts[$k]++ } else { $counts[$k] = 1 }
        }
    }
    $total = ($counts.Values | Measure-Object -Sum).Sum
    $top = $counts.GetEnumerator() | Sort-Object Value -Descending | Select-Object -First 3 |
        ForEach-Object { "$($_.Key) ($([math]::Round(100.0 * $_.Value / $total))%)" }
    "$Label [$(Split-Path $Image -Leaf) $X1,$Y1-$X2,$Y2]: $($top -join '; ')" | Add-Content $Out
} finally { $bmp.Dispose() }
