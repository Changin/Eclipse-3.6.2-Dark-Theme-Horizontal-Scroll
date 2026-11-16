# Finalize the C/C++ verification: stop test Eclipse, deploy the fixed jar to the real
# install, keep before/after screenshots, remove throwaway test workspaces and the
# test-only opener plugin. Logs to research\finalize-c.txt
$root = Split-Path -Parent $PSScriptRoot
$real = "$env:USERPROFILE\Downloads\eclipse-SDK-3.6.2-win32\eclipse"
$log = "$root\research\finalize-c.txt"
"FINALIZE $(Get-Date -Format o)" | Set-Content $log

Get-Process javaw, eclipsec, eclipse -ErrorAction SilentlyContinue |
    Where-Object { $_.Path -like '*jdk-21.0.4*' -or $_.Path -like '*cdt-test*' -or $_.Path -like '*eclipse-SDK-3.6.2*' } |
    Stop-Process -Force -ErrorAction SilentlyContinue
Start-Sleep -Seconds 4

# Fixed jar (v3, Java 5 bytecode) into the real install.
Copy-Item "$root\dist\eclip.darktheme_1.0.0.jar" "$real\dropins\eclip.darktheme_1.0.0.jar" -Force
"real dropins: $((Get-ChildItem "$real\dropins" -Name) -join ', ')" | Add-Content $log
"real jar size: $((Get-Item "$real\dropins\eclip.darktheme_1.0.0.jar").Length)" | Add-Content $log

# Screenshots for the user.
$shots = "$root\dist\screenshots"
Copy-Item "$root\research\shot-c-before.png" "$shots\c-before-fix.png" -Force
Copy-Item "$root\research\shot-c-after-proj.png" "$shots\c-after-fix.png" -Force
"screenshots: $((Get-ChildItem $shots -Name) -join ', ')" | Add-Content $log

# Test-only opener plugin out of the CDT test copy; keep the copy itself (Eclipse + CDT).
Remove-Item "$root\cdt-test\eclipse\dropins\eclip.ssverify_1.0.0.jar" -Force -ErrorAction SilentlyContinue
foreach ($d in @("test-ws-c-before", "test-ws-c-after", "test-ws-c-after-proj", "test-ws-c-upgrade",
        "test-ws-c-upgrade2", "plugin\build", "plugin-verify\build",
        "cdt-test\cproj-after-proj", "cdt-test\cdt-ui-source.jar", "cdt-test\cdt-ui.jar")) {
    $p = Join-Path $root $d
    if (Test-Path $p) { Remove-Item -Recurse -Force $p }
}
"cdt-test copy dropins: $((Get-ChildItem "$root\cdt-test\eclipse\dropins" -Name) -join ', ')" | Add-Content $log
$size = (Get-ChildItem "$root\cdt-test" -Recurse -File | Measure-Object Length -Sum).Sum
"cdt-test size MB: $([math]::Round($size / 1MB))" | Add-Content $log
"FINALIZE END" | Add-Content $log
