# Which Windows 11 visual-style classes have dark table headers, date pickers and track bars
# (and do they define a light text colour)? Output: research\theme-probe5.txt (+ png)
$root = Split-Path -Parent $PSScriptRoot
. "$root\scripts\theme-probe2.ps1" *> $null
$out = "$root\research\theme-probe5.txt"
"THEME PROBE 5 $(Get-Date -Format o)" | Set-Content $out
# Header: 1 HEADERITEM (1 normal, 2 hot, 3 pressed), 4 SORTARROW, 5 DROPDOWN
$hdr = @([int[]](1, 1), [int[]](1, 2), [int[]](1, 3), [int[]](4, 1))
[ThemeProbe2]::Run(@("Header", "DarkMode_ItemsView::Header", "DarkMode_Explorer::Header", "DarkMode_DarkTheme::Header",
        "DarkMode_CFD::Header", "ItemsView::Header"), $hdr, "$root\research\theme-probe5-header.png") | Add-Content $out
# DatePicker: 1 DATETEXT, 2 DATEBORDER, 3 SHOWCALENDARBUTTONRIGHT
$dp = @([int[]](1, 1), [int[]](2, 1), [int[]](3, 1))
[ThemeProbe2]::Run(@("DatePicker", "DarkMode_DarkTheme::DatePicker", "DarkMode_CFD::DatePicker", "DarkMode_Explorer::DatePicker"),
    $dp, "$root\research\theme-probe5-date.png") | Add-Content $out
# TrackBar: 1 TRACK, 3 THUMB, 4 THUMBBOTTOM, 9 TICS
$tb = @([int[]](1, 1), [int[]](3, 1), [int[]](4, 1), [int[]](9, 1))
[ThemeProbe2]::Run(@("TrackBar", "DarkMode_DarkTheme::TrackBar", "DarkMode_Explorer::TrackBar", "DarkMode_CFD::TrackBar"),
    $tb, "$root\research\theme-probe5-track.png") | Add-Content $out
# ListView: 1 LISTITEM (1 normal, 2 hot, 3 selected), 6 EXPANDBUTTON?; month calendar 1 BACKGROUND
$lv = @([int[]](1, 1), [int[]](1, 3), [int[]](1, 5))
[ThemeProbe2]::Run(@("ListView", "DarkMode_ItemsView::ListView", "DarkMode_Explorer::ListView", "DarkMode_DarkTheme::ListView"),
    $lv, "$root\research\theme-probe5-listview.png") | Add-Content $out
$mc = @([int[]](1, 1), [int[]](2, 1), [int[]](3, 1))
[ThemeProbe2]::Run(@("MonthCal", "DarkMode_DarkTheme::MonthCal", "DarkMode_CFD::MonthCal", "DarkMode_Explorer::MonthCal"),
    $mc, "$root\research\theme-probe5-monthcal.png") | Add-Content $out
"END" | Add-Content $out
