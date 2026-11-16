# Launch the Eclipse 3.6.2 install with the 32-bit JDK 21 against a throw-away test workspace.
# Does not modify eclipse.ini. Extra JVM options are needed because Equinox 3.6 uses reflection
# that Java 9+ blocks by default, and because Java 21 is not mapped to a known EE profile.
param(
    [string]$EclipseHome = "$env:USERPROFILE\Downloads\eclipse-SDK-3.6.2-win32\eclipse",
    [string]$Vm = "$env:USERPROFILE\.jdks\jdk-21.0.4\bin\javaw.exe",
    [string]$Workspace = "$(Split-Path -Parent $PSScriptRoot)\test-ws",
    [string]$Profile = "$(Split-Path -Parent $PSScriptRoot)\scripts\JavaSE-1.7.profile",
    [string]$Pc = "",
    [string]$Open = "",
    [switch]$Clean
)
$opens = @(
    "java.base/java.lang", "java.base/java.lang.reflect", "java.base/java.net", "java.base/java.io",
    "java.base/java.util", "java.base/java.security", "java.base/jdk.internal.loader",
    "java.base/sun.net.www.protocol.file", "java.base/sun.net.www.protocol.jar", "java.base/sun.nio.ch"
) | ForEach-Object { "--add-opens=$_=ALL-UNNAMED" }

$launchArgs = @("-vm", $Vm, "-data", $Workspace, "-consoleLog", "-nosplash")
if ($Clean) { $launchArgs += "-clean" }
if ($Pc -ne "") { $launchArgs += @("-pluginCustomization", $Pc) }
if ($Open -ne "") { $launchArgs += $Open }

# Equinox 3.6 cannot map Java 21 to a known execution environment and otherwise falls back to a
# minimal profile that leaves every bundle unresolved. Point it at the bundled JavaSE-1.7 profile.
$vmargs = @("-Xms40m", "-Xmx384m", "-Dosgi.requiredJavaVersion=1.5")
if (Test-Path $Profile) {
    $url = "file:/" + ($Profile -replace '\\', '/')
    $vmargs += "-Dosgi.java.profile=$url"
}
$launchArgs += @("-vmargs") + $vmargs + $opens

& (Join-Path $EclipseHome "eclipsec.exe") @launchArgs
