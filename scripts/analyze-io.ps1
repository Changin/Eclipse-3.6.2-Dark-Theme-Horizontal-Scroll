# What was really painted in the IO table test view (IoTableTestView), per cell and per control
# in a cell. Reads the last colour dump of each tag (research\colors-<tag>.txt, written by
# TreeColorDump: cells as c<i>=fg/bg@x,y,w,h"text"; INPUT / CCOMBO / BUTTON lines) and the
# screenshot (research\shot-<tag>.png):
#   bg       : the most frequent colour in the cell (the background actually painted)
#   text     : the text colour (most frequent among the pixels farthest from bg)
#   contrast : WCAG contrast ratio of text against bg
# and per table the number of cells whose painted background is light (relative luminance
# above 0.18) and the lowest text contrast. Output: research\io-pixels.txt
param([string[]]$Tags = @("io-prev", "io-after"))
# (powershell -File passes "a,b" as one string)
$Tags = @($Tags | ForEach-Object { $_ -split ',' } | Where-Object { $_ -ne '' })
$root = Split-Path -Parent $PSScriptRoot
$out = "$root\research\io-pixels.txt"
"IO TABLE PIXELS $(Get-Date -Format o)" | Set-Content $out
Add-Type -AssemblyName System.Drawing
Add-Type -ReferencedAssemblies System.Drawing @"
using System;
using System.Collections.Generic;
using System.Drawing;
using System.Drawing.Imaging;
using System.Runtime.InteropServices;
public class IoPx {
    public int W, H; int[] p;
    public IoPx(string path) {
        Bitmap b = new Bitmap(path);
        try {
            W = b.Width; H = b.Height;
            BitmapData d = b.LockBits(new Rectangle(0, 0, W, H), ImageLockMode.ReadOnly, PixelFormat.Format32bppArgb);
            p = new int[W * H];
            Marshal.Copy(d.Scan0, p, 0, p.Length);
            b.UnlockBits(d);
        } finally { b.Dispose(); }
    }
    static int Dist(int a, int b) {
        return Math.Max(Math.Abs(((a >> 16) & 255) - ((b >> 16) & 255)),
            Math.Max(Math.Abs(((a >> 8) & 255) - ((b >> 8) & 255)), Math.Abs((a & 255) - (b & 255))));
    }
    public int Bg(int x, int y, int w, int h) {
        Dictionary<int, int> c = new Dictionary<int, int>();
        int best = -1, bestN = 0;
        for (int yy = Math.Max(0, y); yy < Math.Min(H, y + h); yy++)
            for (int xx = Math.Max(0, x); xx < Math.Min(W, x + w); xx++) {
                int v = p[yy * W + xx] & 0xFFFFFF;
                int n; c.TryGetValue(v, out n); n++; c[v] = n;
                if (n > bestN) { bestN = n; best = v; }
            }
        return best;
    }
    // the longest band of rows (in x..x+w) whose most frequent colour is bg: { first row, rows }
    // (in a list: the items that are not selected)
    public int[] Band(int x, int y, int w, int h, int bg) {
        int bestS = -1, bestN = 0, s = -1;
        for (int yy = y; yy <= y + h; yy++) {
            bool ok = yy < y + h && Bg(x, yy, w, 1) == bg;
            if (ok) { if (s < 0) s = yy; }
            else if (s >= 0) { if (yy - s > bestN) { bestN = yy - s; bestS = s; } s = -1; }
        }
        return new int[] { bestS, bestN };
    }
    // most frequent colour among the pixels at least 85% of the largest distance from bg; -1: none
    public int Ink(int x, int y, int w, int h, int bg) {
        int maxd = 0;
        for (int yy = Math.Max(0, y); yy < Math.Min(H, y + h); yy++)
            for (int xx = Math.Max(0, x); xx < Math.Min(W, x + w); xx++)
                maxd = Math.Max(maxd, Dist(p[yy * W + xx] & 0xFFFFFF, bg));
        if (maxd < 12) return -1;
        int min = maxd * 85 / 100, best = -1, bestN = 0;
        Dictionary<int, int> c = new Dictionary<int, int>();
        for (int yy = Math.Max(0, y); yy < Math.Min(H, y + h); yy++)
            for (int xx = Math.Max(0, x); xx < Math.Min(W, x + w); xx++) {
                int v = p[yy * W + xx] & 0xFFFFFF;
                if (Dist(v, bg) < min) continue;
                int n; c.TryGetValue(v, out n); n++; c[v] = n;
                if (n > bestN) { bestN = n; best = v; }
            }
        return best;
    }
}
"@

function Lin([double]$v) { $s = $v / 255.0; if ($s -le 0.03928) { $s / 12.92 } else { [Math]::Pow(($s + 0.055) / 1.055, 2.4) } }
function LumP([int]$v) { 0.2126 * (Lin (($v -shr 16) -band 255)) + 0.7152 * (Lin (($v -shr 8) -band 255)) + 0.0722 * (Lin ($v -band 255)) }
function Rgb([int]$v) { if ($v -lt 0) { '-' } else { "$(($v -shr 16) -band 255),$(($v -shr 8) -band 255),$($v -band 255)" } }
function FromRgb([string]$s) { $p = $s -split ','; ([int]$p[0] -shl 16) -bor ([int]$p[1] -shl 8) -bor [int]$p[2] }
function Contrast([int]$a, [int]$b) {
    $la = LumP $a; $lb = LumP $b
    [Math]::Round(([Math]::Max($la, $lb) + 0.05) / ([Math]::Min($la, $lb) + 0.05), 2)
}

foreach ($tag in $Tags) {
    $dumpFile = "$root\research\colors-$tag.txt"
    $png = "$root\research\shot-$tag.png"
    if (-not (Test-Path $dumpFile) -or -not (Test-Path $png)) { "== $tag : missing dump or screenshot" | Add-Content $out; continue }
    $lines = Get-Content $dumpFile -Encoding UTF8
    $last = 0
    for ($i = 0; $i -lt $lines.Count; $i++) { if ($lines[$i] -like '=== *') { $last = $i } }
    $sec = $lines[$last..($lines.Count - 1)]
    $m = [regex]::Match($sec[0], 'shell=(-?\d+),(-?\d+),')
    $ox = [int]$m.Groups[1].Value; $oy = [int]$m.Groups[2].Value
    "" | Add-Content $out
    "== $tag ($($sec[0]))" | Add-Content $out
    $img = New-Object IoPx $png
    $table = $null
    $stats = @{}
    foreach ($l in $sec) {
        $tm = [regex]::Match($l, '^(TABLE|TREE) (io-\S+) at=(-?\d+),(-?\d+) size=(\d+)x(\d+)')
        if ($tm.Success) {
            $table = $tm.Groups[2].Value
            $stats[$table] = @{ cells = 0; light = 0; minC = 99.0; minSet = 99.0 }
            # visible client area: cells (or parts) outside it are not measured
            $vx1 = [int]$tm.Groups[3].Value - $ox; $vy1 = [int]$tm.Groups[4].Value - $oy
            $vx2 = $vx1 + [int]$tm.Groups[5].Value; $vy2 = $vy1 + [int]$tm.Groups[6].Value
            "  $l" | Add-Content $out
            continue
        }
        if ($l -match '^(TABLE|TREE) ') { $table = $null; continue }
        if ($l -match '^(INPUT|CCOMBO|BUTTON) (\S+) (\S+ )?at=') {
            $table = $null
            $cm = [regex]::Match($l, '^(INPUT \S+|CCOMBO|BUTTON) (\S+) at=(-?\d+),(-?\d+) size=(\d+)x(\d+)')
            if (-not $cm.Success -or -not $cm.Groups[2].Value.StartsWith('io-')) { continue }
            $x = [int]$cm.Groups[3].Value - $ox; $y = [int]$cm.Groups[4].Value - $oy
            $w = [int]$cm.Groups[5].Value; $h = [int]$cm.Groups[6].Value
            $kind = $cm.Groups[1].Value
            $iw = if ($kind -eq 'CCOMBO') { $w - 20 } else { $w - 2 }
            $bg = $img.Bg($x + 1, $y + 1, $iw, $h - 2)
            $ink = $img.Ink($x + 1, $y + 1, $iw, $h - 2, $bg)
            $cr = if ($ink -ge 0) { Contrast $ink $bg } else { '-' }
            $light = if ((LumP $bg) -gt 0.18) { ' LIGHT' } else { '' }
            "  $($kind) $($cm.Groups[2].Value): painted bg=$(Rgb $bg)$light text=$(Rgb $ink) contrast=$cr   [$l]" | Add-Content $out
            if ($kind -eq 'CCOMBO') {
                $abg = $img.Bg($x + $w - 18, $y + 1, 17, $h - 2)
                $aink = $img.Ink($x + $w - 18, $y + 1, 17, $h - 2, $abg)
                $alight = if ((LumP $abg) -gt 0.18) { ' LIGHT' } else { '' }
                "      arrow button: bg=$(Rgb $abg)$alight glyph=$(Rgb $aink)" | Add-Content $out
            }
            continue
        }
        if ($null -eq $table) { continue }
        $cells = [regex]::Matches($l, ' c(\d+)=([\d,]+)/([\d,]+)@(-?\d+),(-?\d+),(\d+),(\d+)"([^"]*)"')
        if ($cells.Count -eq 0) { continue }
        $parts = @()
        foreach ($c in $cells) {
            $x = [int]$c.Groups[4].Value - $ox; $y = [int]$c.Groups[5].Value - $oy
            $w = [int]$c.Groups[6].Value; $h = [int]$c.Groups[7].Value
            $x2 = [Math]::Min($x + $w, $vx2); $y2 = [Math]::Min($y + $h, $vy2)
            $x = [Math]::Max($x, $vx1); $y = [Math]::Max($y, $vy1)
            $w = $x2 - $x; $h = $y2 - $y
            if ($w -le 8 -or $h -le 4) { continue } # (mostly) outside the visible table
            $bg = $img.Bg($x + 2, $y + 2, $w - 4, $h - 4)
            $ink = $img.Ink($x + 2, $y + 2, $w - 4, $h - 4, $bg)
            $st = $stats[$table]
            $st.cells++
            if ((LumP $bg) -gt 0.18) { $st.light++ }
            $cr = '-'
            if ($ink -ge 0) { $cr = Contrast $ink $bg; if ($cr -lt $st.minC) { $st.minC = $cr } }
            # contrast of the colours the cell is drawn with (thin glyphs measured on screen show
            # ClearType colour fringes instead of the text colour); only for cells with text
            if ($c.Groups[8].Value -ne '') {
                $sc = Contrast (FromRgb $c.Groups[2].Value) (FromRgb $c.Groups[3].Value)
                if ($sc -lt $st.minSet) { $st.minSet = $sc }
            }
            $flag = if ((LumP $bg) -gt 0.18) { '!' } else { '' }
            $parts += "c$($c.Groups[1].Value) `"$($c.Groups[8].Value)`" set $($c.Groups[2].Value)/$($c.Groups[3].Value) painted $(Rgb $ink)/$(Rgb $bg)$flag $cr"
        }
        "    " + ($parts -join ' | ') | Add-Content $out
    }
    foreach ($k in ($stats.Keys | Sort-Object)) {
        $st = $stats[$k]
        "  SUMMARY $k : cells=$($st.cells) light painted backgrounds=$($st.light) lowest text contrast=$($st.minC) (painted) / $($st.minSet) (drawing colours)" | Add-Content $out
    }
    # the opened drop-down list of a combo box in table B (io-list cases): its picture
    $lp = "$root\research\list-$tag.png"
    if (Test-Path $lp) {
        $li = New-Object IoPx $lp
        $lbg = $li.Bg(1, 1, $li.W - 2, $li.H - 2)
        # text of the items that are not selected (the selected one has the system highlight)
        $band = $li.Band(1, 1, $li.W - 2, $li.H - 2, $lbg)
        $link = if ($band[1] -gt 2) { $li.Ink(1, $band[0], $li.W - 2, $band[1], $lbg) } else { -1 }
        $lcr = if ($link -ge 0) { Contrast $link $lbg } else { '-' }
        $llight = if ((LumP $lbg) -gt 0.18) { ' LIGHT' } else { '' }
        $ltxt = if (Test-Path "$lp.txt") { (Get-Content "$lp.txt" -Encoding UTF8) -join ' ; ' } else { '' }
        "  DROP-DOWN LIST: painted bg=$(Rgb $lbg)$llight text=$(Rgb $link) contrast=$lcr (picture $($li.W)x$($li.H), unselected rows $($band[0])+$($band[1]))   [$ltxt]" | Add-Content $out
    }
}
"END $(Get-Date -Format o)" | Add-Content $out
