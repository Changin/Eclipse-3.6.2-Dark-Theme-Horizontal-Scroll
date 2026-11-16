# Renders combo box and edit parts of several Windows visual-style classes on the dark
# background, to see which class gives dark input fields. Output: research\theme-probe2.png
# (rows = classes, columns = part/state) and research\theme-probe2.txt (luminance per cell).
$root = Split-Path -Parent $PSScriptRoot
Add-Type -AssemblyName System.Drawing
Add-Type -ReferencedAssemblies System.Drawing @"
using System;
using System.Drawing;
using System.Drawing.Imaging;
using System.Runtime.InteropServices;
using System.Text;
public static class ThemeProbe2 {
    [DllImport("uxtheme.dll", CharSet = CharSet.Unicode)] static extern IntPtr OpenThemeData(IntPtr hwnd, string classList);
    [DllImport("uxtheme.dll")] static extern int CloseThemeData(IntPtr h);
    [DllImport("uxtheme.dll")] static extern int DrawThemeBackground(IntPtr h, IntPtr hdc, int part, int state, ref RECT r, IntPtr clip);
    [DllImport("uxtheme.dll")] static extern int GetThemeColor(IntPtr h, int part, int state, int prop, out int color);
    [StructLayout(LayoutKind.Sequential)] public struct RECT { public int l, t, r, b; }
    const int CW = 70, CH = 30;
    public static string Run(string[] classes, int[][] cells, string outPng) {
        StringBuilder sb = new StringBuilder();
        Bitmap bm = new Bitmap(CW * cells.Length + 260, CH * classes.Length, PixelFormat.Format24bppRgb);
        using (Graphics g = Graphics.FromImage(bm)) {
            g.Clear(Color.FromArgb(43, 43, 43));
            using (Font f = new Font("Segoe UI", 8)) {
                for (int i = 0; i < classes.Length; i++) g.DrawString(classes[i], f, Brushes.White, CW * cells.Length + 4, i * CH + 8);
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
                    r.l = c * CW + 4; r.t = i * CH + 4; r.r = r.l + CW - 8; r.b = r.t + 22;
                    int hr;
                    using (Graphics g = Graphics.FromImage(bm)) {
                        IntPtr hdc = g.GetHdc();
                        hr = DrawThemeBackground(h, hdc, part, state, ref r, IntPtr.Zero);
                        g.ReleaseHdc(hdc);
                    }
                    // centre pixel (face) and an edge pixel (border)
                    Color mid = bm.GetPixel((r.l + r.r) / 2, (r.t + r.b) / 2);
                    Color edge = bm.GetPixel(r.l, (r.t + r.b) / 2);
                    int text;
                    int th = GetThemeColor(h, part, state, 3803, out text); // TMT_TEXTCOLOR
                    sb.Append("  part ").Append(part).Append(" state ").Append(state).Append(" hr=0x").Append(hr.ToString("X"))
                      .Append(" face=").Append(mid.R).Append(",").Append(mid.G).Append(",").Append(mid.B)
                      .Append(" edge=").Append(edge.R).Append(",").Append(edge.G).Append(",").Append(edge.B)
                      .Append(th == 0 ? " text=" + (text & 255) + "," + ((text >> 8) & 255) + "," + ((text >> 16) & 255) : "")
                      .Append("\n");
                }
            } finally { CloseThemeData(h); }
        }
        bm.Save(outPng, ImageFormat.Png);
        bm.Dispose();
        return sb.ToString();
    }
}
"@
# Combobox parts: 1 DROPDOWNBUTTON, 4 BORDER, 5 READONLY ; Edit parts: 6 EDITBORDER_NOSCROLL, 9 EDITBORDER_HVSCROLL
$combo = @([int[]](5, 1), [int[]](5, 2), [int[]](4, 1), [int[]](1, 1), [int[]](6, 1))
$edit = @([int[]](6, 1), [int[]](6, 3), [int[]](9, 1), [int[]](3, 1), [int[]](1, 1))
"THEME PROBE 2 $(Get-Date -Format o)" | Set-Content "$root\research\theme-probe2.txt"
[ThemeProbe2]::Run(@("Combobox", "DarkMode_CFD::Combobox", "DarkMode_Explorer::Combobox", "DarkMode::Combobox"), $combo,
    "$root\research\theme-probe2-combo.png") | Add-Content "$root\research\theme-probe2.txt"
[ThemeProbe2]::Run(@("Edit", "DarkMode_CFD::Edit", "DarkMode_Explorer::Edit", "DarkMode::Edit"), $edit,
    "$root\research\theme-probe2-edit.png") | Add-Content "$root\research\theme-probe2.txt"
"END" | Add-Content "$root\research\theme-probe2.txt"
