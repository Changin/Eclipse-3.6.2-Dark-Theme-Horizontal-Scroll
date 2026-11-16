# Capture a top-level window (default: the Eclipse workbench window) to a PNG using PrintWindow.
param(
    [string]$TitleLike = "*Eclipse*",
    [string]$Out = "$(Split-Path -Parent $PSScriptRoot)\research\shot.png",
    [switch]$Foreground,
    [switch]$AnyWindow   # capture the foreground window of javaw instead of the title match
)
Add-Type -AssemblyName System.Drawing
Add-Type @"
using System;
using System.Text;
using System.Runtime.InteropServices;
public class Win {
    public delegate bool EnumWindowsProc(IntPtr hWnd, IntPtr lParam);
    [DllImport("user32.dll")] public static extern bool EnumWindows(EnumWindowsProc cb, IntPtr lParam);
    [DllImport("user32.dll")] public static extern int GetWindowText(IntPtr hWnd, StringBuilder sb, int max);
    [DllImport("user32.dll")] public static extern bool IsWindowVisible(IntPtr hWnd);
    [DllImport("user32.dll")] public static extern uint GetWindowThreadProcessId(IntPtr hWnd, out uint pid);
    [DllImport("user32.dll")] public static extern bool GetWindowRect(IntPtr hWnd, out RECT r);
    [DllImport("user32.dll")] public static extern bool PrintWindow(IntPtr hWnd, IntPtr hdc, uint flags);
    [DllImport("user32.dll")] public static extern bool SetForegroundWindow(IntPtr hWnd);
    [DllImport("user32.dll")] public static extern bool ShowWindow(IntPtr hWnd, int cmd);
    [StructLayout(LayoutKind.Sequential)] public struct RECT { public int Left, Top, Right, Bottom; }
}
"@
$javaPids = @(Get-Process -Name javaw, java -ErrorAction SilentlyContinue | ForEach-Object { $_.Id })
$found = New-Object System.Collections.ArrayList
$cb = [Win+EnumWindowsProc]{
    param($h, $l)
    if ([Win]::IsWindowVisible($h)) {
        $sb = New-Object System.Text.StringBuilder 512
        [void][Win]::GetWindowText($h, $sb, 512)
        [uint32]$procId = 0
        [void][Win]::GetWindowThreadProcessId($h, [ref]$procId)
        if ($javaPids -contains [int]$procId) { [void]$found.Add(@{ h = $h; t = $sb.ToString() }) }
    }
    return $true
}
[void][Win]::EnumWindows($cb, [IntPtr]::Zero)
$target = $found | Where-Object { $_.t -like $TitleLike } | Select-Object -First 1
if (-not $target) { Write-Output ("no window; java windows: " + (($found | ForEach-Object { $_.t }) -join " | ")); exit 1 }
$h = $target.h
if ($Foreground) { [void][Win]::SetForegroundWindow($h); Start-Sleep -Milliseconds 700 }
$r = New-Object Win+RECT
[void][Win]::GetWindowRect($h, [ref]$r)
$w = $r.Right - $r.Left; $hgt = $r.Bottom - $r.Top
$bmp = New-Object System.Drawing.Bitmap $w, $hgt
$g = [System.Drawing.Graphics]::FromImage($bmp)
$hdc = $g.GetHdc()
[void][Win]::PrintWindow($h, $hdc, 2)   # PW_RENDERFULLCONTENT
$g.ReleaseHdc($hdc); $g.Dispose()
$bmp.Save($Out, [System.Drawing.Imaging.ImageFormat]::Png); $bmp.Dispose()
Write-Output ("saved " + $Out + " (" + $w + "x" + $hgt + ") title=" + $target.t + " ; all=" + (($found | ForEach-Object { $_.t }) -join " | "))
