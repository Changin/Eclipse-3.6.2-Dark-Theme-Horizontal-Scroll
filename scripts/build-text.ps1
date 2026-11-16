# Keeps the deployed jar as the baseline of this change (research\prev-text) and builds the new one.
$root = Split-Path -Parent $PSScriptRoot
$out = "$root\research\build-text.txt"
"BUILD-TEXT $(Get-Date -Format o)" | Set-Content $out
$prev = "$root\research\prev-text"
New-Item -ItemType Directory -Force -Path $prev | Out-Null
$base = "$root\research\prev2\eclip.darktheme_1.0.0.jar"
if (Test-Path $base) {
    Copy-Item $base "$prev\eclip.darktheme_1.0.0.jar" -Force
    Remove-Item -Recurse -Force "$root\research\prev2"
}
$h = (Get-FileHash "$prev\eclip.darktheme_1.0.0.jar" -Algorithm SHA1).Hash
"baseline $((Get-Item "$prev\eclip.darktheme_1.0.0.jar").Length) bytes sha1=$h (expected 904181A019160DF9D0491333ECDD4C5C9EED8BAD)" | Add-Content $out
$r = & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\build-plugin.ps1"
"build: $r" | Add-Content $out
Get-Content "$root\research\build-log.txt" | Where-Object { $_ -match 'ECJ exit|javac exit|ERROR|error:|OK ->|major=' -and $_ -notmatch 'major=49' } | Add-Content $out
$classes = @(Get-Content "$root\research\build-log.txt" | Where-Object { $_ -match '^class ' })
"classes: $($classes.Count), major 49: $(@($classes | Where-Object { $_ -match 'major=49' }).Count)" | Add-Content $out
"END" | Add-Content $out
