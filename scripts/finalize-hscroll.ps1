# After the Shift+wheel work: deploy eclip.hscroll_1.0.0.jar next to the dark theme, keep the
# before/after screenshots, remove the test-only plugin, throwaway workspaces and build output.
# The real installation is only updated when its Eclipse is not running (the jar would be locked).
$root = Split-Path -Parent $PSScriptRoot
$real = "$env:USERPROFILE\Downloads\eclipse-SDK-3.6.2-win32\eclipse"
$log = "$root\research\finalize-hscroll.txt"
"FINALIZE $(Get-Date -Format o)" | Set-Content $log

$procs = @(Get-CimInstance Win32_Process -Filter "Name='javaw.exe' OR Name='eclipse.exe' OR Name='eclipsec.exe'" -ErrorAction SilentlyContinue)
$procs | Where-Object { $_.CommandLine -match 'eclip\\(xsql|cdt)-test|test-ws-' -or $_.ExecutablePath -match 'eclip\\(xsql|cdt)-test' } |
    ForEach-Object { "stopping test process $($_.ProcessId)" | Add-Content $log; Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
$realRunning = @($procs | Where-Object { $_.CommandLine -match 'eclipse-SDK-3\.6\.2-win32' -or $_.ExecutablePath -match 'eclipse-SDK-3\.6\.2-win32' })
"real Eclipse running: $($realRunning.Count)" | Add-Content $log
Start-Sleep -Seconds 4

$jar = "$root\dist\eclip.hscroll_1.0.0.jar"
$h1 = (Get-FileHash $jar -Algorithm SHA1).Hash
"dist jar $((Get-Item $jar).Length) bytes sha1=$h1" | Add-Content $log
$targets = @("$root\cdt-test\eclipse\dropins", "$root\xsql-test\eclipse\dropins")
if ($realRunning.Count -eq 0) { $targets = @("$real\dropins") + $targets } else { "SKIPPED real install (Eclipse is running)" | Add-Content $log }
foreach ($dst in $targets) {
    try {
        Copy-Item $jar "$dst\eclip.hscroll_1.0.0.jar" -Force -ErrorAction Stop
        $h2 = (Get-FileHash "$dst\eclip.hscroll_1.0.0.jar" -Algorithm SHA1).Hash
        "$dst : copied, matches=$($h1 -eq $h2)" | Add-Content $log
    } catch { "$dst : COPY FAILED $($_.Exception.Message)" | Add-Content $log }
    Remove-Item "$dst\eclip.ssverify_1.0.0.jar" -Force -ErrorAction SilentlyContinue
    "$dst : $((Get-ChildItem $dst -Name) -join ', ')" | Add-Content $log
}
# the dark theme jar in the real install must still be the current one
$d1 = (Get-FileHash "$root\dist\eclip.darktheme_1.0.0.jar" -Algorithm SHA1).Hash
$d2 = (Get-FileHash "$real\dropins\eclip.darktheme_1.0.0.jar" -Algorithm SHA1).Hash
"dark theme jar in real install matches dist: $($d1 -eq $d2)" | Add-Content $log

$shots = "$root\dist\screenshots"
Copy-Item "$root\research\shot-hs-base.png" "$shots\hscroll-before.png" -Force
Copy-Item "$root\research\shot-hs-java.png" "$shots\hscroll-after.png" -Force
Copy-Item "$root\research\compare-hscroll.png" "$shots\hscroll-compare.png" -Force
"screenshots: $((Get-ChildItem $shots -Name) -join ', ')" | Add-Content $log

Remove-Item "$root\dist\eclip.darktheme-buildcheck.jar" -Force -ErrorAction SilentlyContinue
Get-ChildItem $root -Directory -Filter 'test-ws-*' | Remove-Item -Recurse -Force -ErrorAction SilentlyContinue
Get-ChildItem "$root\xsql-test" -Directory -Filter 'proj-*' | Remove-Item -Recurse -Force -ErrorAction SilentlyContinue
foreach ($d in @("plugin\build", "plugin-hscroll\build", "plugin-verify\build")) {
    $p = Join-Path $root $d
    if (Test-Path $p) { Remove-Item -Recurse -Force $p }
}
"dist: $((Get-ChildItem "$root\dist" -File -Name) -join ', ')" | Add-Content $log
"left test workspaces: $(@(Get-ChildItem $root -Directory -Filter 'test-ws*').Count)" | Add-Content $log
"FINALIZE END" | Add-Content $log
