# Prints pixel colours of an image along several runs, to locate thin lines and frames.
#   sample-runs.ps1 -Image x.png -Runs "label:h,y,x1,x2;label2:v,x,y1,y2" -Out report.txt
# h = horizontal run at row y from x1 to x2, v = vertical run at column x from y1 to y2.
# Consecutive pixels of the same colour are folded into "colour xN".
param([string]$Image, [string]$Runs, [string]$Out)
Add-Type -AssemblyName System.Drawing
$b = New-Object System.Drawing.Bitmap $Image
$lines = @("== $(Split-Path $Image -Leaf)")
try {
    foreach ($r in ($Runs -split ';')) {
        if ($r -eq '') { continue }
        $name, $spec = $r -split ':'
        $kind, $a, $p1, $p2 = $spec -split ','
        $a = [int]$a; $p1 = [int]$p1; $p2 = [int]$p2
        $parts = @(); $last = $null; $count = 0; $startAt = $p1
        for ($i = $p1; $i -le $p2; $i++) {
            if ($kind -eq 'h') { $px = $b.GetPixel($i, $a) } else { $px = $b.GetPixel($a, $i) }
            $c = "$($px.R),$($px.G),$($px.B)"
            if ($c -eq $last) { $count++ } else {
                if ($last -ne $null) { $parts += "[$startAt] $last x$count" }
                $last = $c; $count = 1; $startAt = $i
            }
        }
        if ($last -ne $null) { $parts += "[$startAt] $last x$count" }
        $lines += "  $name ($kind $a, $p1..$p2): $($parts -join ' | ')"
    }
} finally { $b.Dispose() }
$lines | Add-Content $Out
