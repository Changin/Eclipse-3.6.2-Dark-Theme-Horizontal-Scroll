# Research: compiles and runs one standalone SWT probe from research\probe-swt (the same 32-bit
# SWT 3.6.2 as Eclipse) once per mode and screenshots its window ("<Class> <mode>").
#   run-probe.ps1 -Class WidgetProbe -Modes native,dark
# Output: research\<class>.txt (the probe's own report) and research\<class>-<mode>.png
param([string]$Class = "WidgetProbe", [string[]]$Modes = @("native", "dark"), [int]$Wait = 5)
$root = Split-Path -Parent $PSScriptRoot
$jdk = "$env:USERPROFILE\.jdks\jdk-21.0.4"
$swt = (Get-ChildItem "$root\xsql-test\eclipse\plugins" -Filter "org.eclipse.swt.win32.win32.x86_*.jar" | Select-Object -First 1).FullName
$src = "$root\research\probe-swt"
$bin = "$src\bin-$Class"
$name = $Class.ToLower()
$rep = "$root\research\$name.txt"
"PROBE $Class $(Get-Date -Format o)" | Set-Content $rep
if (Test-Path $bin) { Remove-Item -Recurse -Force $bin }
New-Item -ItemType Directory -Force -Path $bin | Out-Null
$o = & "$jdk\bin\javac.exe" --release 8 -nowarn -cp $swt -d $bin "$src\$Class.java" 2>&1
"javac exit=$LASTEXITCODE $($o | Out-String)" | Add-Content $rep
if ($LASTEXITCODE -ne 0) { exit 1 }
foreach ($mode in @($Modes | ForEach-Object { $_ -split ',' } | Where-Object { $_ -ne '' })) {
    $p = Start-Process -FilePath "$jdk\bin\javaw.exe" -ArgumentList @("-cp", "`"$swt;$bin`"", $Class, $mode, "`"$rep`"") `
        -PassThru -RedirectStandardError "$root\research\$name-err-$mode.txt"
    Start-Sleep -Seconds $Wait
    & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\screenshot.ps1" -TitleLike "$Class $mode" `
        -Out "$root\research\$name-$mode.png" *> "$root\research\$name-shot-$mode.txt"
    $p.WaitForExit(20000) | Out-Null
    if (-not $p.HasExited) { Stop-Process -Id $p.Id -Force }
}
"END $(Get-Date -Format o)" | Add-Content "$root\research\$name-done.txt"
