# Pixel diff of two same-size PNGs. Writes a picture (changed pixels red on a dimmed copy
# of B) and a text report with the changed y-ranges (and x extent) inside an optional box.
param(
    [Parameter(Mandatory = $true)][string]$A,
    [Parameter(Mandatory = $true)][string]$B,
    [Parameter(Mandatory = $true)][string]$Out,
    [Parameter(Mandatory = $true)][string]$Report,
    [int]$X1 = 0, [int]$Y1 = 0, [int]$X2 = 100000, [int]$Y2 = 100000,
    [string]$Label = ""
)
Add-Type -AssemblyName System.Drawing
Add-Type -ReferencedAssemblies System.Drawing @"
using System;
using System.Drawing;
using System.Drawing.Imaging;
using System.Runtime.InteropServices;
using System.Text;
public static class PixDiff {
    public static string Run(string a, string b, string outPng, int x1, int y1, int x2, int y2) {
        Bitmap ba = new Bitmap(a), bb = new Bitmap(b);
        try {
            if (ba.Width != bb.Width || ba.Height != bb.Height) return "size differs " + ba.Width + "x" + ba.Height + " vs " + bb.Width + "x" + bb.Height;
            int w = ba.Width, h = ba.Height;
            x2 = Math.Min(x2, w - 1); y2 = Math.Min(y2, h - 1);
            int[] pa = Read(ba), pb = Read(bb);
            int[] po = new int[w * h];
            long changed = 0; int maxd = 0;
            int[] rowMin = new int[h], rowMax = new int[h], rowCnt = new int[h];
            for (int y = 0; y < h; y++) { rowMin[y] = int.MaxValue; rowMax[y] = -1; }
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int i = y * w + x;
                    int ca = pa[i], cb = pb[i];
                    bool inBox = x >= x1 && x <= x2 && y >= y1 && y <= y2;
                    int d = Math.Max(Math.Abs(((ca >> 16) & 255) - ((cb >> 16) & 255)),
                            Math.Max(Math.Abs(((ca >> 8) & 255) - ((cb >> 8) & 255)), Math.Abs((ca & 255) - (cb & 255))));
                    if (d > 0 && inBox) {
                        changed++; if (d > maxd) maxd = d;
                        rowCnt[y]++; if (x < rowMin[y]) rowMin[y] = x; if (x > rowMax[y]) rowMax[y] = x;
                        po[i] = unchecked((int)0xFFFF0000);
                    } else {
                        int g = (((cb >> 16) & 255) + ((cb >> 8) & 255) + (cb & 255)) / 6;
                        po[i] = unchecked((int)0xFF000000) | (g << 16) | (g << 8) | g;
                    }
                }
            }
            Bitmap bo = new Bitmap(w, h, PixelFormat.Format32bppArgb);
            BitmapData d2 = bo.LockBits(new Rectangle(0, 0, w, h), ImageLockMode.WriteOnly, PixelFormat.Format32bppArgb);
            Marshal.Copy(po, 0, d2.Scan0, po.Length);
            bo.UnlockBits(d2);
            bo.Save(outPng, ImageFormat.Png);
            bo.Dispose();
            StringBuilder sb = new StringBuilder();
            sb.Append("changed pixels in box: " + changed + " (max channel diff " + maxd + ")\n");
            int start = -1, mn = int.MaxValue, mx = -1, cnt = 0;
            for (int y = 0; y <= h; y++) {
                bool has = y < h && rowCnt[y] > 0;
                if (has) {
                    if (start < 0) { start = y; mn = int.MaxValue; mx = -1; cnt = 0; }
                    mn = Math.Min(mn, rowMin[y]); mx = Math.Max(mx, rowMax[y]); cnt += rowCnt[y];
                } else if (start >= 0) {
                    sb.Append("  rows " + start + "-" + (y - 1) + " x " + mn + "-" + mx + " (" + cnt + " px)\n");
                    start = -1;
                }
            }
            return sb.ToString();
        } finally { ba.Dispose(); bb.Dispose(); }
    }
    static int[] Read(Bitmap bm) {
        BitmapData d = bm.LockBits(new Rectangle(0, 0, bm.Width, bm.Height), ImageLockMode.ReadOnly, PixelFormat.Format32bppArgb);
        int[] p = new int[bm.Width * bm.Height];
        // rows are contiguous for 32bpp (stride = width * 4)
        Marshal.Copy(d.Scan0, p, 0, p.Length);
        bm.UnlockBits(d);
        return p;
    }
}
"@
$r = [PixDiff]::Run($A, $B, $Out, $X1, $Y1, $X2, $Y2)
"== $Label ($(Split-Path $A -Leaf) vs $(Split-Path $B -Leaf), box $X1,$Y1-$X2,$Y2)" | Add-Content $Report
$r | Add-Content $Report
