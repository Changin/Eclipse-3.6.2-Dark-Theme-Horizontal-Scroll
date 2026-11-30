# Build a plugin jar into dist\ using the JDK 21 (32-bit) and the standalone ECJ compiler
# (so the output is Java 1.5 bytecode that loads on any JRE 5+). Falls back to javac
# --release 8 if ECJ fails. Defaults build the dark theme (plugin\ -> eclip.intellijtheme_1.0.0.jar,
# log research\build-log.txt); the Shift+wheel plugin is built with
#   -PluginDir plugin-hscroll -JarName eclip.hscroll_1.0.0.jar -LogName build-hscroll-log.txt
param(
    [string]$EclipseHome = "$env:USERPROFILE\Downloads\eclipse-SDK-3.6.2-win32\eclipse",
    [string]$Jdk = "$env:USERPROFILE\.jdks\jdk-21.0.4",
    [string]$Root = (Split-Path -Parent $PSScriptRoot),
    [string]$PluginDir = "plugin",
    [string]$JarName = "eclip.intellijtheme_1.0.0.jar",
    [string]$LogName = "build-log.txt"
)
$log = Join-Path $Root "research\$LogName"
"BUILD $PluginDir -> $JarName $(Get-Date -Format o)" | Set-Content $log

$src = Join-Path $Root "$PluginDir\src"
$build = Join-Path $Root "$PluginDir\build"
$dist = Join-Path $Root "dist"
$plugins = Join-Path $EclipseHome "plugins"
$java = Join-Path $Jdk "bin\java.exe"
$jar = Join-Path $Jdk "bin\jar.exe"

if (Test-Path $build) { Remove-Item -Recurse -Force $build }
New-Item -ItemType Directory -Force -Path $build | Out-Null
New-Item -ItemType Directory -Force -Path $dist | Out-Null

# Compile classpath = just the API jars the plugin references.
$need = @(
    'org.eclipse.ui.workbench_*.jar', 'org.eclipse.ui_*.jar',
    'org.eclipse.swt.win32.win32.x86_*.jar', 'org.eclipse.equinox.preferences_*.jar',
    'org.eclipse.equinox.common_*.jar', 'org.eclipse.core.runtime_*.jar',
    'org.eclipse.osgi_*.jar', 'org.eclipse.jface_*.jar', 'org.eclipse.ui.forms_*.jar',
    # editor plugins (eclip.brackets, eclip.indentguides, eclip.recentfiles)
    'org.eclipse.jface.text_*.jar', 'org.eclipse.text_*.jar', 'org.eclipse.ui.workbench.texteditor_*.jar',
    'org.eclipse.core.commands_*.jar', 'org.eclipse.core.resources_*.jar', 'org.eclipse.ui.ide_*.jar',
    'org.eclipse.core.filesystem_*.jar', 'org.eclipse.equinox.registry_*.jar', 'org.eclipse.core.jobs_*.jar'
)
$cpJars = @()
foreach ($pat in $need) {
    $j = Get-ChildItem $plugins -Filter $pat | Select-Object -First 1
    if ($j) { $cpJars += $j.FullName } else { "MISSING cp jar: $pat" | Add-Content $log }
}
$cp = $cpJars -join ';'
$sources = @(Get-ChildItem $src -Recurse -Filter *.java | ForEach-Object { $_.FullName })
"classpath jars: $($cpJars.Count); sources: $($sources.Count)" | Add-Content $log

# Standalone ECJ (tools\ecj-3.33.0.jar, from Maven Central) runs on JDK 21 and still
# emits Java 1.5 bytecode, so the plugin loads on whatever JRE (5..21) runs Eclipse.
# The ECJ inside Eclipse 3.6 cannot read JDK 21's class library, so it is not used.
$ecj = Get-Item (Join-Path $Root "tools\ecj-3.33.0.jar") -ErrorAction SilentlyContinue
$compiled = $false
if ($ecj) {
    "--- ECJ $($ecj.Name) -> 1.5 bytecode ---" | Add-Content $log
    $ecjArgs = @('-jar', $ecj.FullName,
        '-source', '1.5', '-target', '1.5', '-nowarn',
        '-classpath', $cp, '-d', $build) + $sources
    $outp = & $java @ecjArgs 2>&1
    $code = $LASTEXITCODE
    $outp | Out-String | Add-Content $log
    "ECJ exit=$code" | Add-Content $log
    if ($code -eq 0) { $compiled = $true }
}
if (-not $compiled) {
    $javac = Join-Path $Jdk "bin\javac.exe"
    "--- javac --release 8 (fallback) ---" | Add-Content $log
    $jcArgs = @('--release', '8', '-nowarn', '-cp', $cp, '-d', $build) + $sources
    $outp = & $javac @jcArgs 2>&1
    $code = $LASTEXITCODE
    $outp | Out-String | Add-Content $log
    "javac exit=$code" | Add-Content $log
    if ($code -ne 0) { "COMPILE FAILED" | Add-Content $log; Write-Output "COMPILE FAILED"; exit 1 }
}

# Stage plugin.xml beside the compiled classes (manifest passed to jar separately).
Copy-Item (Join-Path $Root "$PluginDir\plugin.xml") (Join-Path $build "plugin.xml") -Force

$out = Join-Path $dist $JarName
if (Test-Path $out) { Remove-Item -Force $out }
$jarArgs = @('cfm', $out, (Join-Path $Root "$PluginDir\META-INF\MANIFEST.MF"), '-C', $build, '.')
$outp = & $jar @jarArgs 2>&1
"jar exit=$LASTEXITCODE" | Add-Content $log
$outp | Out-String | Add-Content $log

"--- jar contents ---" | Add-Content $log
(& $jar tf $out 2>&1) | Out-String | Add-Content $log

# Report the class-file major version (49 = Java 5, 52 = Java 8).
foreach ($cf in Get-ChildItem $build -Recurse -Filter *.class) {
    $b = [System.IO.File]::ReadAllBytes($cf.FullName)
    $major = $b[6] * 256 + $b[7]
    "class $($cf.Name) major=$major" | Add-Content $log
}
if (Test-Path $out) {
    "OK -> $out ($((Get-Item $out).Length) bytes)" | Add-Content $log
    Write-Output "BUILD OK"
} else {
    "JAR MISSING" | Add-Content $log; Write-Output "JAR MISSING"; exit 1
}
