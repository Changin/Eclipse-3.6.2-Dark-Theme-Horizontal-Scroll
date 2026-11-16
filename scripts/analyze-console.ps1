# Measures what was really painted for the console / table / input field tests.
# Reads the last colour dump of each tag (research\colors-<tag>.txt) and its screenshot
# (research\shot-<tag>.png) and writes, per console line, table row and input field:
#   - bg      : the most frequent colour in the area (the background actually painted)
#   - text    : the most frequent colour clearly different from bg (the text colour)
#   - contrast: WCAG contrast ratio of text against bg
# Output: research\console-pixels.txt
param([string[]]$Tags = @("ci-before", "ci-after"))
$root = Split-Path -Parent $PSScriptRoot
$out = "$root\research\console-pixels.txt"
"CONSOLE/TABLE/INPUT PIXELS $(Get-Date -Format o)" | Set-Content $out
Add-Type -AssemblyName System.Drawing
Add-Type -ReferencedAssemblies System.Drawing @"
using System;
using System.Collections.Generic;
using System.Drawing;
using System.Drawing.Imaging;
using System.Runtime.InteropServices;
public class Px {
    public int W, H; int[] p;
    public Px(string path) {
        Bitmap b = new Bitmap(path);
        try {
            W = b.Width; H = b.Height;
            BitmapData d = b.LockBits(new Rectangle(0, 0, W, H), ImageLockMode.ReadOnly, PixelFormat.Format32bppArgb);
            p = new int[W * H];
            Marshal.Copy(d.Scan0, p, 0, p.Length);
            b.UnlockBits(d);
        } finally { b.Dispose(); }
    }
    public int At(int x, int y) { if (x < 0 || y < 0 || x >= W || y >= H) return -1; return p[y * W + x] & 0xFFFFFF; }
    static int Dist(int a, int b) {
        return Math.Max(Math.Abs(((a >> 16) & 255) - ((b >> 16) & 255)),
            Math.Max(Math.Abs(((a >> 8) & 255) - ((b >> 8) & 255)), Math.Abs((a & 255) - (b & 255))));
    }
    // Colours in the box ordered by count; only those at least minDist away from 'from'
    // (from = -1: all). Returns "r,g,b xN; ..." for the first 'top' entries.
    public string Top(int x, int y, int w, int h, int from, int minDist, int top) {
        Dictionary<int, int> c = new Dictionary<int, int>();
        for (int yy = Math.Max(0, y); yy < Math.Min(H, y + h); yy++)
            for (int xx = Math.Max(0, x); xx < Math.Min(W, x + w); xx++) {
                int v = p[yy * W + xx] & 0xFFFFFF;
                if (from >= 0 && Dist(v, from) < minDist) continue;
                int n; c.TryGetValue(v, out n); c[v] = n + 1;
            }
        return Format(c, top);
    }
    // The text colour: ClearType draws most glyph pixels as blends between text and
    // background, so take the most frequent colour among the pixels farthest from the
    // background (at least 85% of the largest distance found in the box).
    public string Ink(int x, int y, int w, int h, int from, int top) {
        int maxd = 0;
        for (int yy = Math.Max(0, y); yy < Math.Min(H, y + h); yy++)
            for (int xx = Math.Max(0, x); xx < Math.Min(W, x + w); xx++)
                maxd = Math.Max(maxd, Dist(p[yy * W + xx] & 0xFFFFFF, from));
        Dictionary<int, int> c = new Dictionary<int, int>();
        if (maxd < 12) return "";
        int min = maxd * 85 / 100;
        for (int yy = Math.Max(0, y); yy < Math.Min(H, y + h); yy++)
            for (int xx = Math.Max(0, x); xx < Math.Min(W, x + w); xx++) {
                int v = p[yy * W + xx] & 0xFFFFFF;
                if (Dist(v, from) < min) continue;
                int n; c.TryGetValue(v, out n); c[v] = n + 1;
            }
        return Format(c, top);
    }
    static string Format(Dictionary<int, int> c, int top) {
        List<KeyValuePair<int, int>> l = new List<KeyValuePair<int, int>>(c);
        l.Sort(delegate(KeyValuePair<int, int> a, KeyValuePair<int, int> b) { return b.Value.CompareTo(a.Value); });
        System.Text.StringBuilder sb = new System.Text.StringBuilder();
        for (int i = 0; i < l.Count && i < top; i++) {
            if (i > 0) sb.Append("; ");
            int v = l[i].Key;
            sb.Append(((v >> 16) & 255) + "," + ((v >> 8) & 255) + "," + (v & 255) + " x" + l[i].Value);
        }
        return sb.ToString();
    }
}
"@

function Lin([int]$v) { $s = $v / 255.0; if ($s -le 0.03928) { $s / 12.92 } else { [Math]::Pow(($s + 0.055) / 1.055, 2.4) } }
function Lum([string]$rgb) { $c = $rgb -split ','; 0.2126 * (Lin $c[0]) + 0.7152 * (Lin $c[1]) + 0.0722 * (Lin $c[2]) }
function Contrast([string]$a, [string]$b) {
    $la = Lum $a; $lb = Lum $b
    [Math]::Round(([Math]::Max($la, $lb) + 0.05) / ([Math]::Min($la, $lb) + 0.05), 2)
}
function Pack([string]$rgb) { $c = $rgb -split ','; ([int]$c[0] -shl 16) -bor ([int]$c[1] -shl 8) -bor [int]$c[2] }
function First([string]$top) { if ($top -eq '') { '' } else { (($top -split ';')[0].Trim() -split ' ')[0] } }

# bg = most frequent colour of the box; text = most frequent colour at least 30 away from it.
function MeasureBox([Px]$img, [int]$x, [int]$y, [int]$w, [int]$h) {
    $bgTop = $img.Top($x, $y, $w, $h, -1, 0, 1)
    $bg = First $bgTop
    $txtTop = if ($bg -ne '') { $img.Ink($x, $y, $w, $h, (Pack $bg), 2) } else { '' }
    $txt = First $txtTop
    $cr = if ($bg -ne '' -and $txt -ne '') { Contrast $txt $bg } else { '-' }
    "bg=$bg text=$txt contrast=$cr  (text candidates: $txtTop)"
}

foreach ($tag in $Tags) {
    $dumpFile = "$root\research\colors-$tag.txt"
    $png = "$root\research\shot-$tag.png"
    if (-not (Test-Path $dumpFile) -or -not (Test-Path $png)) { "== $tag : missing dump or screenshot" | Add-Content $out; continue }
    $lines = Get-Content $dumpFile
    $last = 0
    for ($i = 0; $i -lt $lines.Count; $i++) { if ($lines[$i] -like '=== *') { $last = $i } }
    $sec = $lines[$last..($lines.Count - 1)]
    $m = [regex]::Match($sec[0], 'shell=(-?\d+),(-?\d+),')
    $ox = [int]$m.Groups[1].Value; $oy = [int]$m.Groups[2].Value
    "" | Add-Content $out
    "== $tag ($($sec[0]))" | Add-Content $out
    $img = New-Object Px $png
    $kind = ""
    foreach ($l in $sec) {
        if ($l -like 'STYLEDTEXT *') {
            $kind = if ($l -match 'lineStyleListener=true') { "console" } else { "editor" }
            "  $l" | Add-Content $out
            continue
        }
        if ($l -like 'TABLE *') { $kind = "table"; "  $l" | Add-Content $out; continue }
        if ($l -like 'TREE *') { $kind = "tree"; continue }
        if ($l -like '  styles via*') { "  $l" | Add-Content $out; continue }
        if ($l -like 'INPUT *') {
            $kind = "input"
            $im = [regex]::Match($l, '^INPUT (\S+) (\S+) at=(-?\d+),(-?\d+) size=(\d+)x(\d+) .*parentAt=(-?\d+),(-?\d+) parentSize=(\d+)x(\d+)')
            if (-not $im.Success) { "  ? $l" | Add-Content $out; continue }
            $cls = $im.Groups[1].Value; $name = $im.Groups[2].Value
            $x = [int]$im.Groups[3].Value - $ox; $y = [int]$im.Groups[4].Value - $oy
            $w = [int]$im.Groups[5].Value; $h = [int]$im.Groups[6].Value
            "  $l" | Add-Content $out
            # inside the frame (3 px in), the frame itself (left edge, middle row), and for
            # combo boxes / spinners the button area (right 17 px)
            $iw = if ($cls -eq 'Combo' -or $cls -eq 'Spinner') { $w - 6 - 18 } else { $w - 6 }
            "      inside: $(MeasureBox $img ($x + 3) ($y + 3) $iw ($h - 6))" | Add-Content $out
            $edge = $img.At($x, $y + [int]($h / 2))
            $edge1 = $img.At($x + 1, $y + [int]($h / 2))
            "      frame pixels (left edge, 1 px in): $(($edge -shr 16) -band 255),$(($edge -shr 8) -band 255),$($edge -band 255) / $(($edge1 -shr 16) -band 255),$(($edge1 -shr 8) -band 255),$($edge1 -band 255)" | Add-Content $out
            if ($cls -eq 'Combo' -or $cls -eq 'Spinner') {
                "      button area: $($img.Top($x + $w - 18, $y + 2, 16, $h - 4, -1, 0, 3))" | Add-Content $out
            }
            if ($name -eq 'filteredtree-text') {
                $px = [int]$im.Groups[7].Value - $ox; $py = [int]$im.Groups[8].Value - $oy
                $pw = [int]$im.Groups[9].Value; $ph = [int]$im.Groups[10].Value
                "      search box host: $(MeasureBox $img ($px + 2) ($py + 2) ($pw - 4) ($ph - 4))" | Add-Content $out
            }
            continue
        }
        if ($l -like 'BUTTON *') {
            $kind = "button"
            $bm = [regex]::Match($l, '^BUTTON (\S+) at=(-?\d+),(-?\d+) size=(\d+)x(\d+) kind=(\S+)')
            if (-not $bm.Success -or $bm.Groups[1].Value -eq 'null') { continue }
            $x = [int]$bm.Groups[2].Value - $ox; $y = [int]$bm.Groups[3].Value - $oy
            $w = [int]$bm.Groups[4].Value; $h = [int]$bm.Groups[5].Value
            "  $l" | Add-Content $out
            # check box / radio: the label right of the 13-16 px glyph; push button: inside the frame
            if ($bm.Groups[6].Value -eq 'push') { $tx = $x + 4; $tw = $w - 8 } else { $tx = $x + 18; $tw = $w - 18 }
            "      label: $(MeasureBox $img $tx ($y + 2) $tw ($h - 4))" | Add-Content $out
            if ($bm.Groups[6].Value -ne 'push') {
                "      glyph: $($img.Top($x, $y + 2, 16, $h - 4, -1, 0, 3))" | Add-Content $out
            }
            continue
        }
        $rm = [regex]::Match($l, '^\s*"(.*)" at=(-?\d+),(-?\d+) size=(\d+)x(\d+)(.*)$')
        if (-not $rm.Success -or ($kind -ne "console" -and $kind -ne "table")) { continue }
        $text = $rm.Groups[1].Value
        $x = [int]$rm.Groups[2].Value - $ox; $y = [int]$rm.Groups[3].Value - $oy
        $w = [int]$rm.Groups[4].Value; $h = [int]$rm.Groups[5].Value
        $rest = $rm.Groups[6].Value
        if ($kind -eq "table") { $x += 22; $w -= 22 } # skip the icon (16 px + margins)
        "    `"$text`"$rest" | Add-Content $out
        "        painted: $(MeasureBox $img $x $y $w $h)" | Add-Content $out
    }
}
"END" | Add-Content $out
