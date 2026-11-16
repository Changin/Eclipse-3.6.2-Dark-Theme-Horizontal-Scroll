# Probe archive.eclipse.org for the Helios SR2 (Eclipse 3.6.2) Java EE package, which
# contains the WTP XML editor (and DTP SQL editor) needed to test .xsql files.
$out = "$(Split-Path -Parent $PSScriptRoot)\research\xsql-probe.txt"
"PROBE $(Get-Date -Format o)" | Set-Content $out
foreach ($u in @(
    "https://archive.eclipse.org/technology/epp/downloads/release/helios/SR2/eclipse-jee-helios-SR2-win32.zip",
    "https://archive.eclipse.org/technology/epp/downloads/release/helios/SR2/eclipse-jee-helios-SR2-win32.zip.sha1",
    "https://archive.eclipse.org/technology/epp/downloads/release/helios/SR2/eclipse-jee-helios-SR2-win32.zip.md5"
)) {
    $h = & curl.exe --ssl-no-revoke -sS -I -L $u 2>&1 | Out-String
    $status = ($h -split "`n" | Where-Object { $_ -match '^HTTP/' }) -join ' | '
    $len = ($h -split "`n" | Where-Object { $_ -match '^Content-Length' }) -join ' | '
    "$u`n  $status`n  $len" | Add-Content $out
}
$sha = & curl.exe --ssl-no-revoke -sS -L "https://archive.eclipse.org/technology/epp/downloads/release/helios/SR2/eclipse-jee-helios-SR2-win32.zip.sha1" 2>&1 | Out-String
"sha1 file (first 200 chars): $($sha.Substring(0, [Math]::Min(200, $sha.Length)))" | Add-Content $out
"END" | Add-Content $out
