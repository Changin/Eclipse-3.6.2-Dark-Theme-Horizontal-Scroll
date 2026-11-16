# Download Eclipse 3.6.2 (Helios SR2) for Java EE Developers into a SEPARATE test folder
# (xsql-test), verify the published SHA-1, extract it, and point it at the 32-bit JDK 21
# the same way as the main install. Logs to research\xsql-setup.txt
$root = Split-Path -Parent $PSScriptRoot
$log = "$root\research\xsql-setup.txt"
"SETUP $(Get-Date -Format o)" | Set-Content $log
$dir = "$root\xsql-test"
New-Item -ItemType Directory -Force -Path $dir | Out-Null
$zip = "$dir\eclipse-jee-helios-SR2-win32.zip"
$expected = "352348f1c5087e74053905712a5eed348364a725"

if (-not (Test-Path $zip) -or (Get-FileHash $zip -Algorithm SHA1).Hash.ToLower() -ne $expected) {
    & curl.exe --ssl-no-revoke -L -sS -o $zip "https://archive.eclipse.org/technology/epp/downloads/release/helios/SR2/eclipse-jee-helios-SR2-win32.zip" 2>&1 | Out-String | Add-Content $log
}
$actual = (Get-FileHash $zip -Algorithm SHA1).Hash.ToLower()
"zip size=$((Get-Item $zip).Length) sha1=$actual expected=$expected match=$($actual -eq $expected)" | Add-Content $log
if ($actual -ne $expected) { "ABORT: checksum mismatch" | Add-Content $log; exit 1 }

if (-not (Test-Path "$dir\eclipse\eclipse.exe")) {
    & tar -xf $zip -C $dir 2>&1 | Out-String | Add-Content $log
}
"eclipse.exe present: $(Test-Path "$dir\eclipse\eclipse.exe")" | Add-Content $log

# Same Java 21 launch settings as the main install (VM path + EE profile + add-opens).
$ini = "$dir\eclipse\eclipse.ini"
if (-not (Test-Path "$ini.eclip-backup")) { Copy-Item $ini "$ini.eclip-backup" }
Copy-Item "$root\scripts\JavaSE-1.7.profile" "$dir\eclipse\JavaSE-1.7.profile" -Force
$orig = Get-Content "$ini.eclip-backup"
"original eclipse.ini:" | Add-Content $log
$orig | ForEach-Object { "  $_" } | Add-Content $log
$vmIdx = [Array]::IndexOf($orig, '-vmargs')
$head = $orig[0..($vmIdx - 1)] | Where-Object { $_ -notmatch '^--launcher\.XXMaxPermSize$' -and $_ -notmatch '^256m$' -and $_ -notmatch '^256M$' }
$profileUrl = "file:/" + ("$dir\eclipse\JavaSE-1.7.profile" -replace '\\', '/')
$opens = @("java.base/java.lang", "java.base/java.lang.reflect", "java.base/java.net", "java.base/java.io",
    "java.base/java.util", "java.base/java.security", "java.base/jdk.internal.loader",
    "java.base/sun.net.www.protocol.file", "java.base/sun.net.www.protocol.jar", "java.base/sun.nio.ch") |
    ForEach-Object { "--add-opens=$_=ALL-UNNAMED" }
$new = @($head) + @("-vm", "$env:USERPROFILE\.jdks\jdk-21.0.4\bin\javaw.exe", "-vmargs", "-Xms40m", "-Xmx512m",
    "-Dosgi.requiredJavaVersion=1.5", "-Dosgi.java.profile=$profileUrl") + $opens
$new | Set-Content $ini -Encoding ASCII
"new eclipse.ini:" | Add-Content $log
$new | ForEach-Object { "  $_" } | Add-Content $log

# Which XML / SQL editor bundles does it have?
Get-ChildItem "$dir\eclipse\plugins" -Name | Where-Object { $_ -match '^org\.eclipse\.(wst\.(xml|sse)\.(ui|core)|datatools\.sqltools\.sqleditor|datatools\.sqltools\.sqlbuilder)_' } |
    ForEach-Object { "  bundle: $_" } | Add-Content $log
"SETUP END" | Add-Content $log
