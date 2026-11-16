# Renders the Windows visual-style parts a toolbar uses for drop-down arrows (and the button
# highlight) from several theme classes onto the dark background, to find a class whose arrow
# is light. Output: research\theme-probe.png (rows = classes, columns = part/state) and
# research\theme-probe.txt (darkest / lightest arrow pixel per cell).
$root = Split-Path -Parent $PSScriptRoot
Add-Type -AssemblyName System.Drawing
Add-Type -ReferencedAssemblies System.Drawing @"
using System;
using System.Drawing;
using System.Drawing.Imaging;
using System.Runtime.InteropServices;
using System.Text;
public static class ThemeProbe {
    [DllImport("uxtheme.dll", CharSet = CharSet.Unicode)] static extern IntPtr OpenThemeData(IntPtr hwnd, string classList);
    [DllImport("uxtheme.dll")] static extern int CloseThemeData(IntPtr h);
    [DllImport("uxtheme.dll")] static extern int DrawThemeBackground(IntPtr h, IntPtr hdc, int part, int state, ref RECT r, IntPtr clip);
    [DllImport("uxtheme.dll")] static extern bool IsThemePartDefined(IntPtr h, int part, int state);
    [StructLayout(LayoutKind.Sequential)] public struct RECT { public int l, t, r, b; }
    const int CW = 34, CH = 34;
    public static string Run(string[] classes, int[][] cells, string outPng) {
        StringBuilder sb = new StringBuilder();
        Bitmap bm = new Bitmap(CW * cells.Length + 230, CH * classes.Length, PixelFormat.Format24bppRgb);
        using (Graphics g = Graphics.FromImage(bm)) {
            g.Clear(Color.FromArgb(43, 43, 43));
            using (Font f = new Font("Segoe UI", 8)) {
                for (int i = 0; i < classes.Length; i++) {
                    g.DrawString(classes[i], f, Brushes.White, CW * cells.Length + 4, i * CH + 10);
                }
            }
        }
        for (int i = 0; i < classes.Length; i++) {
            IntPtr h = OpenThemeData(IntPtr.Zero, classes[i]);
            sb.Append(classes[i]).Append(h == IntPtr.Zero ? " : no theme\n" : "\n");
            if (h == IntPtr.Zero) continue;
            try {
                for (int c = 0; c < cells.Length; c++) {
                    int part = cells[c][0], state = cells[c][1];
                    RECT r = new RECT();
                    r.l = c * CW + 6; r.t = i * CH + 4; r.r = r.l + (part == 1 ? 24 : 14); r.b = r.t + 24;
                    int hr;
                    using (Graphics g = Graphics.FromImage(bm)) {
                        IntPtr hdc = g.GetHdc();
                        hr = DrawThemeBackground(h, hdc, part, state, ref r, IntPtr.Zero);
                        g.ReleaseHdc(hdc);
                    }
                    int minL = 999, maxL = -1, n = 0;
                    for (int y = r.t; y < r.b; y++) for (int x = r.l; x < r.r; x++) {
                        Color p = bm.GetPixel(x, y);
                        if (Math.Abs(p.R - 43) + Math.Abs(p.G - 43) + Math.Abs(p.B - 43) < 12) continue;
                        int lum = (p.R * 299 + p.G * 587 + p.B * 114) / 1000;
                        n++; if (lum < minL) minL = lum; if (lum > maxL) maxL = lum;
                    }
                    sb.Append("  part ").Append(part).Append(" state ").Append(state)
                      .Append(" defined=").Append(IsThemePartDefined(h, part, 0))
                      .Append(" hr=0x").Append(hr.ToString("X"))
                      .Append(" changedPx=").Append(n)
                      .Append(n > 0 ? " lum " + minL + ".." + maxL : "").Append("\n");
                }
            } finally { CloseThemeData(h); }
        }
        bm.Save(outPng, ImageFormat.Png);
        bm.Dispose();
        return sb.ToString();
    }
}
"@
# Toolbar parts: 1 BUTTON, 2 DROPDOWNBUTTON, 3 SPLITBUTTON, 4 SPLITBUTTONDROPDOWN, 7 DROPDOWNBUTTONGLYPH
# States: 1 normal, 2 hot, 3 pressed, 4 disabled
$cells = @(
    [int[]](4, 1), [int[]](4, 2), [int[]](4, 3), [int[]](4, 4),
    [int[]](7, 1), [int[]](7, 2), [int[]](7, 4),
    [int[]](1, 2), [int[]](1, 3)
)
$classes = @("Toolbar", "Explorer::Toolbar", "DarkMode::Toolbar", "DarkMode_Explorer::Toolbar",
    "DarkMode_DarkTheme::Toolbar", "DarkMode_CFD::Toolbar", "DarkMode_ItemsView::Toolbar",
    "DarkMode_InfoPaneToolbar::Toolbar", "InfoPaneToolbar::Toolbar")
$report = [ThemeProbe]::Run($classes, $cells, "$root\research\theme-probe.png")
"THEME PROBE $(Get-Date -Format o)" | Set-Content "$root\research\theme-probe.txt"
$report | Add-Content "$root\research\theme-probe.txt"
