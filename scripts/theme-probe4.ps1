# Does the Windows 11 "DarkMode_DarkTheme" style also cover combo boxes and spin buttons?
# Output: research\theme-probe4.txt (+ png); also records the Windows build.
$root = Split-Path -Parent $PSScriptRoot
. "$root\scripts\theme-probe2.ps1" *> $null
$out = "$root\research\theme-probe4.txt"
$cv = Get-ItemProperty "HKLM:\SOFTWARE\Microsoft\Windows NT\CurrentVersion"
"THEME PROBE 4 $(Get-Date -Format o) build=$($cv.CurrentBuild).$($cv.UBR) display=$($cv.DisplayVersion) product=$($cv.ProductName)" | Set-Content $out
# Combobox parts: 5 READONLY (states 1 normal, 2 hot), 4 BORDER, 1 DROPDOWNBUTTON, 6 CUEBANNER?
$combo = @([int[]](5, 1), [int[]](5, 2), [int[]](4, 1), [int[]](1, 1))
[ThemeProbe2]::Run(@("Combobox", "DarkMode_CFD::Combobox", "DarkMode_DarkTheme::Combobox"), $combo,
    "$root\research\theme-probe4-combo.png") | Add-Content $out
# Spin parts: 1 UP, 2 DOWN (state 1 normal)
$spin = @([int[]](1, 1), [int[]](2, 1))
[ThemeProbe2]::Run(@("Spin", "DarkMode_Explorer::Spin", "DarkMode_CFD::Spin", "DarkMode_DarkTheme::Spin"), $spin,
    "$root\research\theme-probe4-spin.png") | Add-Content $out
# Edit focused / hot / disabled / read-only border states (EP_EDITBORDER_NOSCROLL 6: 1 normal 2 hot 3 focused 4 disabled)
$edit = @([int[]](6, 1), [int[]](6, 2), [int[]](6, 3), [int[]](6, 4), [int[]](9, 3))
[ThemeProbe2]::Run(@("DarkMode_CFD::Edit", "DarkMode_DarkTheme::Edit"), $edit, "$root\research\theme-probe4-edit.png") | Add-Content $out
"END" | Add-Content $out
