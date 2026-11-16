# Verification run: rebuild the dark theme plugin (v2), build the test-only opener
# plugin, deploy both to dropins, launch a fresh workspace that auto-opens Main.java,
# and screenshot the dark editor. Logs to research\verify-log.txt.
$ErrorActionPreference = "Continue"
$root = Split-Path -Parent $PSScriptRoot
$ecl = "$env:USERPROFILE\Downloads\eclipse-SDK-3.6.2-win32\eclipse"
$jdk = "$env:USERPROFILE\.jdks\jdk-21.0.4"
$plugins = "$ecl\plugins"
$log = "$root\research\verify-log.txt"
"VERIFY $(Get-Date -Format o)" | Set-Content $log

# 1) (re)build the main dark theme plugin
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\build-plugin.ps1" *>> $log

# 2) build the test-only opener plugin with javac (ECJ can't see JDK21 java.base)
$vb = "$root\plugin-verify\build"
if (Test-Path $vb) { Remove-Item -Recurse -Force $vb }
New-Item -ItemType Directory -Force -Path $vb | Out-Null
$need = @('org.eclipse.ui.workbench_*.jar','org.eclipse.ui_*.jar','org.eclipse.ui.ide_*.jar',
    'org.eclipse.swt.win32.win32.x86_*.jar','org.eclipse.core.runtime_*.jar',
    'org.eclipse.core.filesystem_*.jar','org.eclipse.equinox.common_*.jar',
    'org.eclipse.osgi_*.jar','org.eclipse.jface_*.jar','org.eclipse.equinox.preferences_*.jar')
$cp = (@($need | ForEach-Object { (Get-ChildItem $plugins -Filter $_ | Select-Object -First 1).FullName }) -join ';')
$srcs = @(Get-ChildItem "$root\plugin-verify\src" -Recurse -Filter *.java | ForEach-Object { $_.FullName })
& "$jdk\bin\javac.exe" --release 8 -nowarn -cp $cp -d $vb @srcs *>> $log
"verify javac exit=$LASTEXITCODE" | Add-Content $log
Copy-Item "$root\plugin-verify\plugin.xml" "$vb\plugin.xml" -Force
$vjar = "$root\dist\eclip.ssverify_1.0.0.jar"
if (Test-Path $vjar) { Remove-Item -Force $vjar }
& "$jdk\bin\jar.exe" cfm $vjar "$root\plugin-verify\META-INF\MANIFEST.MF" -C $vb . *>> $log

# 3) deploy both jars
Copy-Item "$root\dist\eclip.darktheme_1.0.0.jar" "$ecl\dropins\" -Force
Copy-Item $vjar "$ecl\dropins\" -Force
"dropins:" | Add-Content $log
Get-ChildItem "$ecl\dropins" | ForEach-Object { "  $($_.Name) $($_.Length)" } | Add-Content $log

# 4) stop any running Eclipse, fresh workspace
Get-Process javaw, eclipsec -ErrorAction SilentlyContinue |
    Where-Object { $_.Path -like '*jdk-21.0.4*' -or $_.Path -like '*eclipse-SDK-3.6.2*' } |
    Stop-Process -Force -ErrorAction SilentlyContinue
Start-Sleep -Seconds 3
$ws = "$root\test-ws-verify"
if (Test-Path $ws) { Remove-Item -Recurse -Force $ws }

# 5) launch
$opens = @("java.base/java.lang","java.base/java.lang.reflect","java.base/java.net","java.base/java.io",
    "java.base/java.util","java.base/java.security","java.base/jdk.internal.loader",
    "java.base/sun.net.www.protocol.file","java.base/sun.net.www.protocol.jar","java.base/sun.nio.ch") |
    ForEach-Object { "--add-opens=$_=ALL-UNNAMED" }
$profileUrl = "file:/" + ("$root\scripts\JavaSE-1.7.profile" -replace '\\','/')
$la = @("-vm","$jdk\bin\javaw.exe","-data",$ws,"-nosplash",
    "-pluginCustomization","$root\scripts\pc.ini",
    "-vmargs","-Xms40m","-Xmx384m","-Dosgi.requiredJavaVersion=1.5",
    "-Dosgi.java.profile=$profileUrl","-Declip.openfile=$root\testproj\Main.java") + $opens
Start-Process -FilePath "$ecl\eclipsec.exe" -ArgumentList $la -WorkingDirectory $ecl
"launched $(Get-Date -Format o)" | Add-Content $log

# 6) wait for UI then screenshot
Start-Sleep -Seconds 40
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\screenshot.ps1" -Out "$root\research\shot-code.png" *>> $log
"screenshot done $(Get-Date -Format o)" | Add-Content $log
"VERIFY END" | Add-Content $log
