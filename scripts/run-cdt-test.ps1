# Launch the CDT TEST copy of Eclipse, auto-open sample.c via the test-only opener plugin,
# and screenshot to research\shot-c-<Tag>.png. Writes research\cdt-run-<Tag>.txt.
#   -Jar <path>             dark theme jar to deploy (default: dist\eclip.intellijtheme_1.0.0.jar)
#   -ReuseWorkspaceOf <tag> reuse an earlier run's workspace (plugin upgrade path)
#   -Reveal <text>          maximize the editor and scroll to the first occurrence of <text>
param([string]$Tag = "before", [string]$ReuseWorkspaceOf = "", [string]$Reveal = "",
    [string]$Jar = "$(Split-Path -Parent $PSScriptRoot)\dist\eclip.intellijtheme_1.0.0.jar",
    [switch]$CProject)
$root = Split-Path -Parent $PSScriptRoot
$ecl = "$root\cdt-test\eclipse"
$jdk = "$env:USERPROFILE\.jdks\jdk-21.0.4"
$plugins = "$ecl\plugins"
$log = "$root\research\cdt-run-$Tag.txt"
"RUN $Tag $(Get-Date -Format o)" | Set-Content $log

# 1) Stop any running test Eclipse first so jars in dropins are not locked.
Get-Process javaw, eclipsec, eclipse -ErrorAction SilentlyContinue |
    Where-Object { $_.Path -like '*jdk-21.0.4*' -or $_.Path -like '*cdt-test*' -or $_.Path -like '*eclipse-SDK-3.6.2*' } |
    Stop-Process -Force -ErrorAction SilentlyContinue
Start-Sleep -Seconds 3

# 2) Build the test-only opener into the test copy's dropins (never shipped).
$vb = "$root\plugin-verify\build"
if (Test-Path $vb) { Remove-Item -Recurse -Force $vb }
New-Item -ItemType Directory -Force -Path $vb | Out-Null
$need = @('org.eclipse.ui.workbench_*.jar','org.eclipse.ui_*.jar','org.eclipse.ui.ide_*.jar',
    'org.eclipse.swt.win32.win32.x86_*.jar','org.eclipse.core.runtime_*.jar',
    'org.eclipse.core.filesystem_*.jar','org.eclipse.equinox.common_*.jar',
    'org.eclipse.osgi_*.jar','org.eclipse.jface_*.jar',
    'org.eclipse.ui.workbench.texteditor_*.jar','org.eclipse.jface.text_*.jar',
    'org.eclipse.text_*.jar','org.eclipse.core.commands_*.jar','org.eclipse.core.resources_*.jar',
    'org.eclipse.core.jobs_*.jar')
$cp = (@($need | ForEach-Object { (Get-ChildItem $plugins -Filter $_ | Select-Object -First 1).FullName }) -join ';')
$srcs = @(Get-ChildItem "$root\plugin-verify\src" -Recurse -Filter *.java | ForEach-Object { $_.FullName })
& "$jdk\bin\javac.exe" --release 8 -nowarn -cp $cp -d $vb @srcs *>> $log
"verify javac exit=$LASTEXITCODE" | Add-Content $log
Copy-Item "$root\plugin-verify\plugin.xml" "$vb\plugin.xml" -Force
& "$jdk\bin\jar.exe" cfm "$ecl\dropins\eclip.ssverify_1.0.0.jar" "$root\plugin-verify\META-INF\MANIFEST.MF" -C $vb . *>> $log
"verify jar exit=$LASTEXITCODE" | Add-Content $log

# 3) Deploy the dark theme jar under test (old file name of the same plugin removed first).
Remove-Item "$ecl\dropins\eclip.darktheme_1.0.0.jar" -Force -ErrorAction SilentlyContinue
Copy-Item $Jar "$ecl\dropins\eclip.intellijtheme_1.0.0.jar" -Force
"darktheme jar deployed from $Jar ($((Get-Item "$ecl\dropins\eclip.intellijtheme_1.0.0.jar").Length) bytes)" | Add-Content $log
"dropins: $((Get-ChildItem "$ecl\dropins" -Name) -join ', ')" | Add-Content $log

# 4) Workspace
if ($ReuseWorkspaceOf -ne "") {
    $ws = "$root\test-ws-c-$ReuseWorkspaceOf"
    "reusing workspace $ws" | Add-Content $log
} else {
    $ws = "$root\test-ws-c-$Tag"
    if (Test-Path $ws) { Remove-Item -Recurse -Force $ws }
}

# 5) Launch. eclipse.exe reads -vm from the copy's eclipse.ini, but command-line -vmargs
# REPLACES the ini vmargs, so re-add those here.
$ini = Get-Content "$ecl\eclipse.ini"
$idx = [Array]::IndexOf($ini, '-vmargs')
$iniVm = $ini[($idx + 1)..($ini.Length - 1)] | Where-Object { $_ -ne '' }
$extra = @("-Declip.openfile=$root\testproj\sample.c")
if ($Reveal -ne "") { $extra += "-Declip.reveal=$Reveal" }
if ($CProject) {
    # Fresh C project folder holding a copy of sample.c (+ the header it includes).
    $pd = "$root\cdt-test\cproj-$Tag"
    if (Test-Path $pd) { Remove-Item -Recurse -Force $pd }
    New-Item -ItemType Directory -Force -Path $pd | Out-Null
    Copy-Item "$root\testproj\sample.c" $pd
    "#define CONFIG_VERSION 1" | Set-Content "$pd\config.h"
    $extra += "-Declip.cproject=$pd"
}
$la = @("-data", $ws, "-clean", "-nosplash", "-pluginCustomization", "$root\scripts\pc.ini", "-vmargs") +
    $iniVm + $extra
Start-Process -FilePath "$ecl\eclipse.exe" -ArgumentList $la -WorkingDirectory $ecl
"launched $(Get-Date -Format o)" | Add-Content $log

Start-Sleep -Seconds 60
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\screenshot.ps1" -Out "$root\research\shot-c-$Tag.png" *>> $log
$settings = "$ws\.metadata\.plugins\org.eclipse.core.runtime\.settings"
foreach ($f in @("eclip.darktheme.prefs", "org.eclipse.cdt.ui.prefs", "org.eclipse.ui.editors.prefs")) {
    "--- $f ---" | Add-Content $log
    if (Test-Path "$settings\$f") { Get-Content "$settings\$f" | Add-Content $log } else { "(missing)" | Add-Content $log }
}
# Only report log entries that mention our plugin (CDT's scripting bundle fails on Java 21; unrelated).
if (Test-Path "$ws\.metadata\.log") {
    $mine = @(Select-String -Path "$ws\.metadata\.log" -Pattern "eclip\.darktheme")
    "darktheme mentions in workspace .log: $($mine.Count)" | Add-Content $log
    $mine | ForEach-Object { "  $($_.Line)" } | Add-Content $log
} else { "no workspace .log" | Add-Content $log }
"RUN END" | Add-Content $log
