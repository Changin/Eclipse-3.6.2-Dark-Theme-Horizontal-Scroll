# Research: what does the Windows tree control (SysTreeView32, comctl32 v6, Explorer style + hot
# tracking like SWT's trees) do with WM_MOUSEWHEEL when Shift / Ctrl are down? No Eclipse, no SWT:
# a WinForms TreeView in this process. For each case the selection is reset to item 01, the wheel
# message is sent with the key state set on this thread, and the selected item and scroll positions
# are reported. Output: research\treeview-wheel-probe.txt
$out = "$PSScriptRoot\treeview-wheel-probe.txt"
Add-Type -AssemblyName System.Windows.Forms
Add-Type @"
using System;
using System.Runtime.InteropServices;
public static class TvProbe {
    [DllImport("user32.dll")] public static extern bool GetKeyboardState(byte[] s);
    [DllImport("user32.dll")] public static extern bool SetKeyboardState(byte[] s);
    [DllImport("user32.dll")] public static extern IntPtr SendMessage(IntPtr h, int msg, IntPtr w, IntPtr l);
    [DllImport("user32.dll")] public static extern int GetScrollPos(IntPtr h, int bar);
    [DllImport("uxtheme.dll", CharSet = CharSet.Unicode)] public static extern int SetWindowTheme(IntPtr h, string app, string id);
    public static void Mods(bool shift, bool ctrl) {
        byte[] ks = new byte[256];
        GetKeyboardState(ks);
        byte s = (byte) (shift ? 0x80 : 0), c = (byte) (ctrl ? 0x80 : 0);
        ks[0x10] = s; ks[0xA0] = s; ks[0xA1] = 0;
        ks[0x11] = c; ks[0xA2] = c; ks[0xA3] = 0;
        SetKeyboardState(ks);
    }
}
"@
[System.Windows.Forms.Application]::EnableVisualStyles()
$f = New-Object System.Windows.Forms.Form
$f.Text = "TreeView wheel probe"; $f.Width = 260; $f.Height = 600
$f.StartPosition = 'Manual'; $f.Left = 20; $f.Top = 20
$tv = New-Object System.Windows.Forms.TreeView
$tv.Dock = 'Fill'; $tv.HotTracking = $true; $tv.HideSelection = $false; $tv.FullRowSelect = $false
$root = $tv.Nodes.Add("demo")
foreach ($i in 1..60) { [void]$root.Nodes.Add(("{0:D2}_a_long_item_name_that_is_wider_than_this_small_tree_view_so_it_can_scroll_sideways_{0:D2}" -f $i)) }
$f.Controls.Add($tv)
$f.Show(); $root.Expand()
[void][TvProbe]::SetWindowTheme($tv.Handle, "Explorer", $null)
[System.Windows.Forms.Application]::DoEvents()
"TREEVIEW WHEEL PROBE $(Get-Date -Format o) ($([IntPtr]::Size * 8)-bit)" | Set-Content $out
$row = $tv.ItemHeight
$pt = $tv.PointToScreen((New-Object System.Drawing.Point 60, ([int](11.5 * $row))))
"item height $row; message point (screen) $($pt.X),$($pt.Y) = row 11 at the top position" | Add-Content $out
$lParam = [IntPtr](($pt.Y -shl 16) -bor ($pt.X -band 0xFFFF))
foreach ($case in @(
        @('plain wheel down', -120, $false, $false), @('plain wheel up', 120, $false, $false),
        @('Shift + wheel down', -120, $true, $false), @('Shift + wheel up', 120, $true, $false),
        @('Ctrl + wheel up', 120, $false, $true), @('Ctrl+Shift + wheel up', 120, $true, $true))) {
    $tv.SelectedNode = $root.Nodes[0]
    $tv.TopNode = $root
    [System.Windows.Forms.Application]::DoEvents()
    $mk = ($(if ($case[2]) { 4 } else { 0 })) -bor ($(if ($case[3]) { 8 } else { 0 }))
    $wParam = [IntPtr](([int]$case[1] -shl 16) -bor $mk)
    [TvProbe]::Mods($case[2], $case[3])
    [void][TvProbe]::SendMessage($tv.Handle, 0x020A, $wParam, $lParam)
    [TvProbe]::Mods($false, $false)
    [System.Windows.Forms.Application]::DoEvents()
    Start-Sleep -Milliseconds 300
    [System.Windows.Forms.Application]::DoEvents()
    "{0,-24} selected={1,-6} top={2,-6} h={3} v={4}" -f $case[0], $tv.SelectedNode.Text.Substring(0, [Math]::Min(6, $tv.SelectedNode.Text.Length)),
        $tv.TopNode.Text.Substring(0, [Math]::Min(6, $tv.TopNode.Text.Length)),
        [TvProbe]::GetScrollPos($tv.Handle, 0), [TvProbe]::GetScrollPos($tv.Handle, 1) | Add-Content $out
}
$f.Close()
"END" | Add-Content $out
