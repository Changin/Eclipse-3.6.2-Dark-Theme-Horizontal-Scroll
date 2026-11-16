# Upgrade-path test: a workspace configured by plugin v2 where the user then customised the
# editor background (30,30,30). Launching with v3 must add the C colours, keep 30,30,30.
$root = Split-Path -Parent $PSScriptRoot
Start-Transcript -Path "$root\research\upgrade-transcript.txt" -Force | Out-Null
Get-Process javaw, eclipsec, eclipse -ErrorAction SilentlyContinue |
    Where-Object { $_.Path -like '*jdk-21.0.4*' -or $_.Path -like '*cdt-test*' -or $_.Path -like '*eclipse-SDK-3.6.2*' } |
    Stop-Process -Force -ErrorAction SilentlyContinue
Start-Sleep -Seconds 4

$ws = "$root\test-ws-c-upgrade2"
if (Test-Path $ws) { Remove-Item -Recurse -Force $ws }
$s = "$ws\.metadata\.plugins\org.eclipse.core.runtime\.settings"
New-Item -ItemType Directory -Force -Path $s | Out-Null
# State exactly as plugin v2 leaves it, plus one user customisation (Background=30,30,30).
@"
appliedVersion=2
eclipse.preferences.version=1
"@ | Set-Content "$s\eclip.darktheme.prefs" -Encoding ASCII
@"
AbstractTextEditor.Color.Background=30,30,30
AbstractTextEditor.Color.Background.SystemDefault=false
AbstractTextEditor.Color.Foreground=220,220,220
AbstractTextEditor.Color.Foreground.SystemDefault=false
AbstractTextEditor.Color.SelectionBackground=55,85,120
AbstractTextEditor.Color.SelectionBackground.SystemDefault=false
eclipse.preferences.version=1
"@ | Set-Content "$s\org.eclipse.ui.editors.prefs" -Encoding ASCII
@"
CURRENT_THEME_ID=eclip.darktheme.dark
eclipse.preferences.version=1
"@ | Set-Content "$s\org.eclipse.ui.prefs" -Encoding ASCII

& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\run-cdt-test.ps1" -Tag upgrade2 -ReuseWorkspaceOf upgrade2
Stop-Transcript | Out-Null
