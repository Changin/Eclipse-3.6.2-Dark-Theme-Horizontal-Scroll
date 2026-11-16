# Compatibility test with editor colour schemes. Eclipse Color Theme applies a theme by
# writing the text editor preferences, so each case seeds those preferences into a
# workspace that the plugin already configured (appliedVersion=3), opens sample.c in the
# CDT test copy, and measures the editor and Package Explorer background colours.
# Results: research\compat-results.txt
$root = Split-Path -Parent $PSScriptRoot
$res = "$root\research\compat-results.txt"
"COMPAT $(Get-Date -Format o)" | Set-Content $res

& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\build-plugin.ps1" | Out-Null
$b = Get-Content "$root\research\build-log.txt" | Where-Object { $_ -match '^ECJ exit|^OK ->|major=|FAILED' }
"build: $($b -join ' | ')" | Add-Content $res

$cases = [ordered]@{
    # Obsidian (Eclipse Color Theme): background #293134, foreground #E0E2E4
    "obsidian"   = "AbstractTextEditor.Color.Background=41,49,52`r`nAbstractTextEditor.Color.Background.SystemDefault=false`r`nAbstractTextEditor.Color.Foreground=224,226,228`r`nAbstractTextEditor.Color.Foreground.SystemDefault=false`r`neclipse.preferences.version=1"
    # User re-checked "System Default" to get the light editor back (no explicit colours)
    "sysdefault" = "eclipse.preferences.version=1"
}
foreach ($name in $cases.Keys) {
    $tag = "compat-$name"
    $ws = "$root\test-ws-c-$tag"
    if (Test-Path $ws) { Remove-Item -Recurse -Force $ws }
    $s = "$ws\.metadata\.plugins\org.eclipse.core.runtime\.settings"
    New-Item -ItemType Directory -Force -Path $s | Out-Null
    "appliedVersion=3`r`neclipse.preferences.version=1" | Set-Content "$s\eclip.darktheme.prefs" -Encoding ASCII
    "CURRENT_THEME_ID=eclip.darktheme.dark`r`neclipse.preferences.version=1" | Set-Content "$s\org.eclipse.ui.prefs" -Encoding ASCII
    $cases[$name] | Set-Content "$s\org.eclipse.ui.editors.prefs" -Encoding ASCII

    & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\run-cdt-test.ps1" -Tag $tag -ReuseWorkspaceOf $tag | Out-Null
    $img = "$root\research\shot-c-$tag.png"
    & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\dominant-color.ps1" -Image $img -X1 300 -Y1 115 -X2 780 -Y2 540 -Label "$name editor" -Out $res
    & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\dominant-color.ps1" -Image $img -X1 20 -Y1 140 -X2 250 -Y2 700 -Label "$name package explorer" -Out $res
    $err = Get-Content "$root\research\cdt-run-$tag.txt" | Where-Object { $_ -match 'darktheme mentions|no workspace .log' }
    "$name log: $($err -join ' | ')" | Add-Content $res
}
"ALL DONE $(Get-Date -Format o)" | Add-Content $res
