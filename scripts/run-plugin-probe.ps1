# Research: compiles a probe from research\probe-plugin together with the real plugin classes it
# uses (plugin\src on the source path) against the 32-bit SWT 3.6.2 of the test Eclipse, runs it
# and waits until it exits. The probe captures its own images (PrintWindow).
#   run-plugin-probe.ps1 -Class PluginProbe -Mode a
# Output: research\<class>.txt (the probe's report), research\<class>-err.txt (stderr)
param([string]$Class = "PluginProbe", [string]$Mode = "a", [int]$Timeout = 40)
$root = Split-Path -Parent $PSScriptRoot
$jdk = "$env:USERPROFILE\.jdks\jdk-21.0.4"
$swt = (Get-ChildItem "$root\xsql-test\eclipse\plugins" -Filter "org.eclipse.swt.win32.win32.x86_*.jar" | Select-Object -First 1).FullName
# ReadableColors refers to org.eclipse.ui.part.PageBook: the workbench jar is needed to compile it
$wb = (Get-ChildItem "$root\xsql-test\eclipse\plugins" -Filter "org.eclipse.ui.workbench_*.jar" | Select-Object -First 1).FullName
$swt = "$swt;$wb"
$src = "$root\research\probe-plugin"
$bin = "$src\bin"
$name = $Class.ToLower()
$rep = "$root\research\$name.txt"
"PROBE $Class $(Get-Date -Format o)" | Set-Content $rep
if (Test-Path $bin) { Remove-Item -Recurse -Force $bin }
New-Item -ItemType Directory -Force -Path $bin | Out-Null
$o = & "$jdk\bin\javac.exe" --release 8 -nowarn -cp $swt -sourcepath "$root\plugin\src;$src" -d $bin "$src\eclip\darktheme\$Class.java" 2>&1
"javac exit=$LASTEXITCODE $($o | Out-String)" | Add-Content $rep
if ($LASTEXITCODE -ne 0) { "END compile failed" | Add-Content "$root\research\$name-done.txt"; exit 1 }
$p = Start-Process -FilePath "$jdk\bin\javaw.exe" -ArgumentList @("-cp", "`"$swt;$bin`"", "eclip.darktheme.$Class", $Mode, "`"$rep`"") `
    -PassThru -RedirectStandardError "$root\research\$name-err.txt"
$p.WaitForExit($Timeout * 1000) | Out-Null
if (-not $p.HasExited) { Stop-Process -Id $p.Id -Force; "killed after $Timeout s" | Add-Content $rep }
"END $(Get-Date -Format o)" | Add-Content "$root\research\$name-done.txt"
