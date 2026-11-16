# Probe archive.eclipse.org for CDT releases built for Eclipse 3.6 (Helios).
$out = "$(Split-Path -Parent $PSScriptRoot)\research\cdt-probe.txt"
"PROBE $(Get-Date -Format o)" | Set-Content $out
foreach ($u in @(
    "https://archive.eclipse.org/tools/cdt/releases/helios/dist/cdt-master-7.0.2.zip",
    "https://archive.eclipse.org/tools/cdt/releases/helios/dist/cdt-master-7.0.1.zip",
    "https://archive.eclipse.org/tools/cdt/releases/helios/dist/cdt-master-7.0.0.zip"
)) {
    $h = & curl.exe --ssl-no-revoke -sS -I -L $u 2>&1 | Out-String
    $status = ($h -split "`n" | Where-Object { $_ -match '^HTTP/' }) -join ' | '
    $len = ($h -split "`n" | Where-Object { $_ -match '^Content-Length' }) -join ' | '
    "$u`n  $status`n  $len" | Add-Content $out
}
"END" | Add-Content $out
