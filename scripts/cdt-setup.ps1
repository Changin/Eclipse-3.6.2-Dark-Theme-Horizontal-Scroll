# 1) Download CDT 7.0.2 (p2 repo zip for Eclipse 3.6 Helios)
# 2) Make a SEPARATE copy of the Eclipse install for C testing (the original stays untouched)
# Logs to research\cdt-setup.txt
$root = Split-Path -Parent $PSScriptRoot
$log = "$root\research\cdt-setup.txt"
"SETUP $(Get-Date -Format o)" | Set-Content $log

$zip = "$root\cdt-test\cdt-master-7.0.2.zip"
New-Item -ItemType Directory -Force -Path "$root\cdt-test" | Out-Null
if (-not (Test-Path $zip)) {
    & curl.exe --ssl-no-revoke -L -sS -o $zip "https://archive.eclipse.org/tools/cdt/releases/helios/dist/cdt-master-7.0.2.zip" 2>&1 | Out-String | Add-Content $log
}
"zip size: $((Get-Item $zip).Length) (expected 57424398)" | Add-Content $log
"zip sha1: $((Get-FileHash $zip -Algorithm SHA1).Hash)" | Add-Content $log
# official checksum file, if published
$md5 = & curl.exe --ssl-no-revoke -L -sS "https://archive.eclipse.org/tools/cdt/releases/helios/dist/cdt-master-7.0.2.zip.md5" 2>&1 | Out-String
"published md5 file: $md5" | Add-Content $log
"zip md5:  $((Get-FileHash $zip -Algorithm MD5).Hash)" | Add-Content $log

$src = "$env:USERPROFILE\Downloads\eclipse-SDK-3.6.2-win32\eclipse"
$dst = "$root\cdt-test\eclipse"
if (-not (Test-Path "$dst\eclipse.exe")) {
    & robocopy $src $dst /E /NFL /NDL /NJH /NJS /NP | Out-Null
}
"copy exists: $(Test-Path "$dst\eclipse.exe")" | Add-Content $log
"copy dropins: $((Get-ChildItem "$dst\dropins" -Name) -join ', ')" | Add-Content $log
"SETUP END" | Add-Content $log
