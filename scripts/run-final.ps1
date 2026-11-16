# Final check: launch eclipse.exe with NO vm args (everything comes from eclipse.ini)
# against a fresh workspace, then screenshot. Proves the shipped setup works by itself.
$root = Split-Path -Parent $PSScriptRoot
$ecl = "$env:USERPROFILE\Downloads\eclipse-SDK-3.6.2-win32\eclipse"
$log = "$root\research\final-log.txt"
"FINAL $(Get-Date -Format o)" | Set-Content $log

Get-Process javaw, eclipsec -ErrorAction SilentlyContinue |
    Where-Object { $_.Path -like '*jdk-21.0.4*' -or $_.Path -like '*eclipse-SDK-3.6.2*' } |
    Stop-Process -Force -ErrorAction SilentlyContinue
Start-Sleep -Seconds 3
$ws = "$root\test-ws-final"
if (Test-Path $ws) { Remove-Item -Recurse -Force $ws }

Start-Process -FilePath "$ecl\eclipse.exe" `
    -ArgumentList @("-data", $ws, "-clean", "-pluginCustomization", "$root\scripts\pc.ini") `
    -WorkingDirectory $ecl
"launched eclipse.exe (args from eclipse.ini) $(Get-Date -Format o)" | Add-Content $log

Start-Sleep -Seconds 45
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\screenshot.ps1" -Out "$root\research\shot-final.png" *>> $log
(Get-Process -Name javaw -ErrorAction SilentlyContinue | Select-Object Id, MainWindowTitle | Out-String) | Add-Content $log
if (Test-Path "$ws\.metadata\.log") { "WORKSPACE .log EXISTS (warnings/errors):"; Get-Content "$ws\.metadata\.log" | Add-Content $log } else { "no workspace .log (clean start)" | Add-Content $log }
"FINAL END" | Add-Content $log
