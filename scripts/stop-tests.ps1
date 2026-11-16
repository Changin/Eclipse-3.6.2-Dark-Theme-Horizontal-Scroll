# Stops any running TEST Eclipse (test copies / test workspaces only, never the real installation).
Get-CimInstance Win32_Process -Filter "Name='javaw.exe' OR Name='eclipse.exe' OR Name='eclipsec.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'eclip\\(xsql|cdt)-test|test-ws-' -or $_.ExecutablePath -match 'eclip\\(xsql|cdt)-test' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
Start-Sleep -Seconds 3
"stopped $(Get-Date -Format o)" | Set-Content "$(Split-Path -Parent $PSScriptRoot)\research\stop-tests.txt"
