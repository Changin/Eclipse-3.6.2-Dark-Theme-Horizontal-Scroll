# Prints the public members of SWT classes (from the test Eclipse's SWT jar) to research\javap-swt.txt.
#   javap-swt.ps1 -Classes "org.eclipse.swt.graphics.FontData,org.eclipse.swt.internal.win32.LOGFONT"
param([string]$Classes)
$root = Split-Path -Parent $PSScriptRoot
$jdk = "$env:USERPROFILE\.jdks\jdk-21.0.4"
$swt = (Get-ChildItem "$root\xsql-test\eclipse\plugins" -Filter "org.eclipse.swt.win32.win32.x86_*.jar" | Select-Object -First 1).FullName
$out = "$root\research\javap-swt.txt"
"JAVAP $(Get-Date -Format o) $swt" | Set-Content $out
foreach ($c in ($Classes -split ',')) {
    & "$jdk\bin\javap.exe" -cp $swt -public -constants $c 2>&1 | Out-String | Add-Content $out
}
"END" | Add-Content $out
