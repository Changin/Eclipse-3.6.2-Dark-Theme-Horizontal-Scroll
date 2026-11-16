# Stops every running test harness (run-*-tests, run-*-regression, run-editor-test, final-*-batch /
# final-checks scripts) and the test Eclipse processes they started, except the scripts that called
# this one (its parent chain). Never touches the real installation. Report: research\stop-harness.txt
$out = "$(Split-Path -Parent $PSScriptRoot)\research\stop-harness.txt"
"STOP $(Get-Date -Format o)" | Set-Content $out
$all = @(Get-CimInstance Win32_Process -ErrorAction SilentlyContinue)
# this script and the scripts that started it stay
$keep = @{}
$id = $PID
for ($i = 0; $i -lt 10 -and $id; $i++) {
    $keep[[int]$id] = $true
    $p = $all | Where-Object { $_.ProcessId -eq $id } | Select-Object -First 1
    if (-not $p) { break }
    $id = $p.ParentProcessId
}
$pattern = 'run-[a-z0-9-]+-tests|run-[a-z0-9-]+-regression|run-editor-test|final-[a-z0-9-]+-batch|final-checks'
$all | Where-Object { $_.Name -eq 'powershell.exe' -and -not $keep.ContainsKey([int]$_.ProcessId) -and $_.CommandLine -match $pattern } |
    ForEach-Object { "stopping harness $($_.ProcessId): $($_.CommandLine)" | Add-Content $out; Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
Get-CimInstance Win32_Process -Filter "Name='javaw.exe' OR Name='eclipse.exe' OR Name='eclipsec.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'eclip\\(xsql|cdt)-test|test-ws-' -or $_.ExecutablePath -match 'eclip\\(xsql|cdt)-test' } |
    ForEach-Object { "stopping test eclipse $($_.ProcessId)" | Add-Content $out; Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
Start-Sleep -Seconds 3
$left = @(Get-CimInstance Win32_Process -Filter "Name='powershell.exe'" -ErrorAction SilentlyContinue |
    Where-Object { -not $keep.ContainsKey([int]$_.ProcessId) -and $_.CommandLine -match $pattern }).Count
"harness processes left: $left" | Add-Content $out
"END" | Add-Content $out
