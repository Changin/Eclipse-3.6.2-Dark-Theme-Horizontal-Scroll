# After the colour-scheme compatibility fix: stop test Eclipse, put the fixed jar into the
# real install, remove the test-only opener plugin and throwaway workspaces/build output.
$root = Split-Path -Parent $PSScriptRoot
$real = "$env:USERPROFILE\Downloads\eclipse-SDK-3.6.2-win32\eclipse"
$log = "$root\research\finalize-compat.txt"
"FINALIZE $(Get-Date -Format o)" | Set-Content $log

Get-Process javaw, eclipsec, eclipse -ErrorAction SilentlyContinue |
    Where-Object { $_.Path -like '*jdk-21.0.4*' -or $_.Path -like '*cdt-test*' -or $_.Path -like '*eclipse-SDK-3.6.2*' } |
    Stop-Process -Force -ErrorAction SilentlyContinue
Start-Sleep -Seconds 4

$jar = "$root\dist\eclip.darktheme_1.0.0.jar"
Copy-Item $jar "$real\dropins\eclip.darktheme_1.0.0.jar" -Force
Copy-Item $jar "$root\cdt-test\eclipse\dropins\eclip.darktheme_1.0.0.jar" -Force
$h1 = (Get-FileHash $jar -Algorithm SHA1).Hash
$h2 = (Get-FileHash "$real\dropins\eclip.darktheme_1.0.0.jar" -Algorithm SHA1).Hash
"dist jar: $((Get-Item $jar).Length) bytes sha1=$h1" | Add-Content $log
"real jar matches dist: $($h1 -eq $h2)" | Add-Content $log
"real dropins: $((Get-ChildItem "$real\dropins" -Name) -join ', ')" | Add-Content $log

Remove-Item "$root\cdt-test\eclipse\dropins\eclip.ssverify_1.0.0.jar" -Force -ErrorAction SilentlyContinue
"cdt-test dropins: $((Get-ChildItem "$root\cdt-test\eclipse\dropins" -Name) -join ', ')" | Add-Content $log

Get-ChildItem $root -Directory -Filter 'test-ws-c-*' | Remove-Item -Recurse -Force
foreach ($d in @("plugin\build", "plugin-verify\build")) {
    $p = Join-Path $root $d
    if (Test-Path $p) { Remove-Item -Recurse -Force $p }
}
"left test workspaces: $(@(Get-ChildItem $root -Directory -Filter 'test-ws*').Count)" | Add-Content $log
"FINALIZE END" | Add-Content $log
