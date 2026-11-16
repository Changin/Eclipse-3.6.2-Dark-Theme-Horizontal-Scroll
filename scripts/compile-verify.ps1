# Compile check of the test-only plugin (same classpath as run-editor-test.ps1).
# Writes research\verify-compile.txt
$root = Split-Path -Parent $PSScriptRoot
$jdk = "$env:USERPROFILE\.jdks\jdk-21.0.4"
$plugins = "$root\xsql-test\eclipse\plugins"
$out = "$root\research\verify-compile.txt"
"COMPILE $(Get-Date -Format o)" | Set-Content $out
$vb = "$env:TEMP\eclip-verify-check"
if (Test-Path $vb) { Remove-Item -Recurse -Force $vb }
New-Item -ItemType Directory -Force -Path $vb | Out-Null
$need = @('org.eclipse.ui.workbench_*.jar','org.eclipse.ui_*.jar','org.eclipse.ui.ide_*.jar',
    'org.eclipse.swt.win32.win32.x86_*.jar','org.eclipse.core.runtime_*.jar',
    'org.eclipse.core.filesystem_*.jar','org.eclipse.equinox.common_*.jar',
    'org.eclipse.osgi_*.jar','org.eclipse.jface_*.jar',
    'org.eclipse.ui.workbench.texteditor_*.jar','org.eclipse.jface.text_*.jar',
    'org.eclipse.text_*.jar','org.eclipse.core.commands_*.jar','org.eclipse.core.resources_*.jar',
    'org.eclipse.core.jobs_*.jar','org.eclipse.equinox.registry_*.jar','org.eclipse.ui.console_*.jar',
    'org.eclipse.ui.forms_*.jar', 'org.eclipse.compare_*.jar', 'org.eclipse.compare.core_*.jar')
$cp = (@($need | ForEach-Object { (Get-ChildItem $plugins -Filter $_ | Select-Object -First 1).FullName }) -join ';')
$srcs = @(Get-ChildItem "$root\plugin-verify\src" -Recurse -Filter *.java | ForEach-Object { $_.FullName })
$o = & "$jdk\bin\javac.exe" --release 8 -nowarn -cp $cp -d $vb @srcs 2>&1
$o | Out-String | Add-Content $out
"javac exit=$LASTEXITCODE" | Add-Content $out
Get-ChildItem $vb -Recurse -Filter *.class | ForEach-Object { $_.Name } | Add-Content $out
Remove-Item -Recurse -Force $vb
"END" | Add-Content $out
