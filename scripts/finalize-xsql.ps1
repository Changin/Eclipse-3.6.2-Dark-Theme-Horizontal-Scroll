# After the .xsql (XML editor) work: stop test Eclipse, deploy the new jar to the real
# install and the CDT test copy, keep before/after screenshots, remove the test-only
# opener plugin and throwaway workspaces. Logs to research\finalize-xsql.txt
$root = Split-Path -Parent $PSScriptRoot
$real = "$env:USERPROFILE\Downloads\eclipse-SDK-3.6.2-win32\eclipse"
$log = "$root\research\finalize-xsql.txt"
"FINALIZE $(Get-Date -Format o)" | Set-Content $log

Get-Process javaw, eclipsec, eclipse -ErrorAction SilentlyContinue |
    Where-Object { $_.Path -like '*jdk-21.0.4*' -or $_.Path -like '*-test*' -or $_.Path -like '*eclipse-SDK-3.6.2*' } |
    Stop-Process -Force -ErrorAction SilentlyContinue
Start-Sleep -Seconds 4

$jar = "$root\dist\eclip.darktheme_1.0.0.jar"
foreach ($dst in @("$real\dropins", "$root\cdt-test\eclipse\dropins", "$root\xsql-test\eclipse\dropins")) {
    Copy-Item $jar "$dst\eclip.darktheme_1.0.0.jar" -Force
    Remove-Item "$dst\eclip.ssverify_1.0.0.jar" -Force -ErrorAction SilentlyContinue
    "$dst : $((Get-ChildItem $dst -Name) -join ', ')" | Add-Content $log
}
$h1 = (Get-FileHash $jar -Algorithm SHA1).Hash
$h2 = (Get-FileHash "$real\dropins\eclip.darktheme_1.0.0.jar" -Algorithm SHA1).Hash
"dist jar $((Get-Item $jar).Length) bytes sha1=$h1; real install matches: $($h1 -eq $h2)" | Add-Content $log

$shots = "$root\dist\screenshots"
Copy-Item "$root\research\shot-xsql-before.png" "$shots\xsql-before-fix.png" -Force
Copy-Item "$root\research\shot-xsql-after-upgrade.png" "$shots\xsql-after-fix.png" -Force
"screenshots: $((Get-ChildItem $shots -Name) -join ', ')" | Add-Content $log

Get-ChildItem $root -Directory -Filter 'test-ws-*' | Remove-Item -Recurse -Force
Get-ChildItem "$root\xsql-test" -Directory -Filter 'proj-*' | Remove-Item -Recurse -Force
foreach ($d in @("plugin\build", "plugin-verify\build")) {
    $p = Join-Path $root $d
    if (Test-Path $p) { Remove-Item -Recurse -Force $p }
}
Remove-Item "$root\xsql-test\eclipse-jee-helios-SR2-win32.zip" -Force -ErrorAction SilentlyContinue
$size = (Get-ChildItem "$root\xsql-test" -Recurse -File | Measure-Object Length -Sum).Sum
"xsql-test size MB: $([math]::Round($size / 1MB))" | Add-Content $log
"FINALIZE END" | Add-Content $log
