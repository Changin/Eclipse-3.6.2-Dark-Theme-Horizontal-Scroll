# Which Windows visual-style class gives BOTH a dark edit border and dark scroll bars
# (for multi-line text boxes)? Draws scroll bar and edit border parts of several classes.
# A class the system does not have falls back to the light base class.
# Output: research\theme-probe3.txt and research\theme-probe3-*.png
$root = Split-Path -Parent $PSScriptRoot
. "$root\scripts\theme-probe2.ps1" *> $null   # defines [ThemeProbe2] (and re-runs probe 2, harmless)
# ScrollBar parts: 1 ARROWBTN, 3 THUMBBTNVERT, 7 LOWERTRACKVERT ; Edit parts: 9 EDITBORDER_HVSCROLL, 6 EDITBORDER_NOSCROLL
$sb = @([int[]](1, 1), [int[]](3, 1), [int[]](7, 1))
$ed = @([int[]](9, 1), [int[]](6, 1), [int[]](1, 8))
"THEME PROBE 3 $(Get-Date -Format o)" | Set-Content "$root\research\theme-probe3.txt"
[ThemeProbe2]::Run(@("ScrollBar", "DarkMode_Explorer::ScrollBar", "DarkMode_CFD::ScrollBar", "DarkMode_DarkTheme::ScrollBar",
        "DarkMode_ItemsView::ScrollBar", "DarkMode::ScrollBar"), $sb, "$root\research\theme-probe3-sb.png") |
    Add-Content "$root\research\theme-probe3.txt"
[ThemeProbe2]::Run(@("Edit", "DarkMode_CFD::Edit", "DarkMode_DarkTheme::Edit", "DarkMode_Explorer::Edit", "DarkMode_ItemsView::Edit"),
    $ed, "$root\research\theme-probe3-edit.png") | Add-Content "$root\research\theme-probe3.txt"
"END" | Add-Content "$root\research\theme-probe3.txt"
