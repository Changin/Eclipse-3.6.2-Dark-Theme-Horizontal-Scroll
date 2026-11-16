# After the forms / column titles / date fields / sliders work: deploy the new eclip.darktheme_1.0.0.jar
# to the real installation and both test copies (the Shift+wheel jar stays in all three), keep the
# before/after screenshots, remove the test-only plugin, throwaway workspaces and build output.
# The real installation is only updated when its Eclipse is not running (the jar would be locked).
$root = Split-Path -Parent $PSScriptRoot
$real = "$env:USERPROFILE\Downloads\eclipse-SDK-3.6.2-win32\eclipse"
$log = "$root\research\finalize-widgets.txt"
"FINALIZE $(Get-Date -Format o)" | Set-Content $log

$procs = @(Get-CimInstance Win32_Process -Filter "Name='javaw.exe' OR Name='eclipse.exe' OR Name='eclipsec.exe'" -ErrorAction SilentlyContinue)
$procs | Where-Object { $_.CommandLine -match 'eclip\\(xsql|cdt)-test|test-ws-' -or $_.ExecutablePath -match 'eclip\\(xsql|cdt)-test' } |
    ForEach-Object { "stopping test process $($_.ProcessId)" | Add-Content $log; Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
$realRunning = @($procs | Where-Object { $_.CommandLine -match 'eclipse-SDK-3\.6\.2-win32' -or $_.ExecutablePath -match 'eclipse-SDK-3\.6\.2-win32' })
"real Eclipse running: $($realRunning.Count)" | Add-Content $log
Start-Sleep -Seconds 4

$jar = "$root\dist\eclip.darktheme_1.0.0.jar"
$h1 = (Get-FileHash $jar -Algorithm SHA1).Hash
"dist jar $((Get-Item $jar).Length) bytes sha1=$h1" | Add-Content $log
$hs = (Get-FileHash "$root\dist\eclip.hscroll_1.0.0.jar" -Algorithm SHA1).Hash
"hscroll jar $((Get-Item "$root\dist\eclip.hscroll_1.0.0.jar").Length) bytes sha1=$hs" | Add-Content $log
$targets = @("$root\cdt-test\eclipse\dropins", "$root\xsql-test\eclipse\dropins")
if ($realRunning.Count -eq 0) { $targets = @("$real\dropins") + $targets } else { "SKIPPED real install (Eclipse is running)" | Add-Content $log }
foreach ($dst in $targets) {
    try {
        Copy-Item $jar "$dst\eclip.darktheme_1.0.0.jar" -Force -ErrorAction Stop
        $h2 = (Get-FileHash "$dst\eclip.darktheme_1.0.0.jar" -Algorithm SHA1).Hash
        "$dst : dark theme copied, matches=$($h1 -eq $h2)" | Add-Content $log
    } catch { "$dst : COPY FAILED $($_.Exception.Message)" | Add-Content $log }
    # the Shift+wheel plugin belongs in every copy as well (the tests run without it)
    if (-not (Test-Path "$dst\eclip.hscroll_1.0.0.jar")) {
        Copy-Item "$root\dist\eclip.hscroll_1.0.0.jar" "$dst\eclip.hscroll_1.0.0.jar" -Force
        "$dst : hscroll jar was missing, copied" | Add-Content $log
    }
    $h3 = (Get-FileHash "$dst\eclip.hscroll_1.0.0.jar" -Algorithm SHA1).Hash
    "$dst : hscroll matches=$($hs -eq $h3)" | Add-Content $log
    Remove-Item "$dst\eclip.ssverify_1.0.0.jar" -Force -ErrorAction SilentlyContinue
    "$dst : $((Get-ChildItem $dst -Name) -join ', ')" | Add-Content $log
}

$shots = "$root\dist\screenshots"
Copy-Item "$root\research\shot-wt-prev.png" "$shots\widgets-before.png" -Force
Copy-Item "$root\research\shot-wt-after.png" "$shots\widgets-after.png" -Force
Copy-Item "$root\research\shot-pf-prev.png" "$shots\forms2-before.png" -Force
Copy-Item "$root\research\shot-pf-after.png" "$shots\forms2-after.png" -Force
Copy-Item "$root\research\compare-widgets.png" "$shots\widgets-compare.png" -Force
"screenshots: $((Get-ChildItem $shots -Name) -join ', ')" | Add-Content $log

Get-ChildItem $root -Directory -Filter 'test-ws-*' | Remove-Item -Recurse -Force -ErrorAction SilentlyContinue
Get-ChildItem "$root\xsql-test" -Directory -Filter 'proj-*' | Remove-Item -Recurse -Force -ErrorAction SilentlyContinue
foreach ($d in @("plugin\build", "plugin-hscroll\build", "plugin-verify\build", "research\probe-plugin\bin")) {
    $p = Join-Path $root $d
    if (Test-Path $p) { Remove-Item -Recurse -Force $p }
}
Get-ChildItem "$root\research\probe-swt" -Directory -Filter 'bin*' -ErrorAction SilentlyContinue | Remove-Item -Recurse -Force -ErrorAction SilentlyContinue
"dist: $((Get-ChildItem "$root\dist" -File -Name) -join ', ')" | Add-Content $log
"left test workspaces: $(@(Get-ChildItem $root -Directory -Filter 'test-ws*').Count)" | Add-Content $log
"FINALIZE END" | Add-Content $log
