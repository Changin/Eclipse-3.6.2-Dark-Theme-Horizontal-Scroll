# After the Shift+wheel tree work: deploy the new eclip.hscroll_1.0.0.jar (editors + trees) to the real
# installation and both test copies, make sure every copy also has the current dark theme jar (the
# ht-alone test removes it from xsql-test), keep the before/after screenshots, remove the test-only
# plugin, throwaway workspaces, test projects and build output.
# The real installation is only updated when its Eclipse is not running (the jar would be locked).
# The previous jar stays in research\prev-hscroll\ (to go back: copy it over dropins\eclip.hscroll_1.0.0.jar).
$root = Split-Path -Parent $PSScriptRoot
$real = "$env:USERPROFILE\Downloads\eclipse-SDK-3.6.2-win32\eclipse"
$log = "$root\research\finalize-hscroll-tree.txt"
"FINALIZE $(Get-Date -Format o)" | Set-Content $log

$procs = @(Get-CimInstance Win32_Process -Filter "Name='javaw.exe' OR Name='eclipse.exe' OR Name='eclipsec.exe'" -ErrorAction SilentlyContinue)
$procs | Where-Object { $_.CommandLine -match 'eclip\\(xsql|cdt)-test|test-ws-' -or $_.ExecutablePath -match 'eclip\\(xsql|cdt)-test' } |
    ForEach-Object { "stopping test process $($_.ProcessId)" | Add-Content $log; Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
$realRunning = @($procs | Where-Object { $_.CommandLine -match 'eclipse-SDK-3\.6\.2-win32' -or $_.ExecutablePath -match 'eclipse-SDK-3\.6\.2-win32' })
"real Eclipse running: $($realRunning.Count)" | Add-Content $log
Start-Sleep -Seconds 4

$hs = "$root\dist\eclip.hscroll_1.0.0.jar"
$dark = "$root\dist\eclip.darktheme_1.0.0.jar"
$hsHash = (Get-FileHash $hs -Algorithm SHA1).Hash
$darkHash = (Get-FileHash $dark -Algorithm SHA1).Hash
"dist hscroll jar $((Get-Item $hs).Length) bytes sha1=$hsHash" | Add-Content $log
"dist dark theme jar $((Get-Item $dark).Length) bytes sha1=$darkHash" | Add-Content $log
$prev = "$root\research\prev-hscroll\eclip.hscroll_1.0.0.jar"
"previous hscroll jar kept: $((Get-Item $prev).Length) bytes sha1=$((Get-FileHash $prev -Algorithm SHA1).Hash)" | Add-Content $log

$targets = @("$root\cdt-test\eclipse\dropins", "$root\xsql-test\eclipse\dropins")
if ($realRunning.Count -eq 0) { $targets = @("$real\dropins") + $targets } else { "SKIPPED real install (Eclipse is running)" | Add-Content $log }
foreach ($dst in $targets) {
    foreach ($pair in @(@($hs, "eclip.hscroll_1.0.0.jar", $hsHash), @($dark, "eclip.darktheme_1.0.0.jar", $darkHash))) {
        $file = Join-Path $dst $pair[1]
        try {
            if (-not (Test-Path $file) -or (Get-FileHash $file -Algorithm SHA1).Hash -ne $pair[2]) {
                Copy-Item $pair[0] $file -Force -ErrorAction Stop
                "$file : copied" | Add-Content $log
            }
            "$file : matches dist=$((Get-FileHash $file -Algorithm SHA1).Hash -eq $pair[2])" | Add-Content $log
        } catch { "$file : COPY FAILED $($_.Exception.Message)" | Add-Content $log }
    }
    Remove-Item "$dst\eclip.ssverify_1.0.0.jar" -Force -ErrorAction SilentlyContinue
    "$dst : $((Get-ChildItem $dst -Name) -join ', ')" | Add-Content $log
}

$shots = "$root\dist\screenshots"
foreach ($pair in @(@("shot-ht-prev.png", "hscroll-tree-before.png"), @("shot-ht-after.png", "hscroll-tree-after.png"),
        @("compare-hscroll-tree.png", "hscroll-tree-compare.png"))) {
    if (Test-Path "$root\research\$($pair[0])") {
        Copy-Item "$root\research\$($pair[0])" "$shots\$($pair[1])" -Force
        "screenshot $($pair[1]) <- $($pair[0])" | Add-Content $log
    } else { "MISSING research\$($pair[0])" | Add-Content $log }
}

Get-ChildItem $root -Directory -Filter 'test-ws-*' | Remove-Item -Recurse -Force -ErrorAction SilentlyContinue
Get-ChildItem "$root\xsql-test" -Directory -Filter 'proj-*' | Remove-Item -Recurse -Force -ErrorAction SilentlyContinue
foreach ($d in @("plugin\build", "plugin-hscroll\build", "plugin-verify\build")) {
    $p = Join-Path $root $d
    if (Test-Path $p) { Remove-Item -Recurse -Force $p }
}
"dist: $((Get-ChildItem "$root\dist" -File -Name) -join ', ')" | Add-Content $log
"left test workspaces: $(@(Get-ChildItem $root -Directory -Filter 'test-ws*').Count), test projects: $(@(Get-ChildItem "$root\xsql-test" -Directory -Filter 'proj-*').Count)" | Add-Content $log
"FINALIZE END" | Add-Content $log
