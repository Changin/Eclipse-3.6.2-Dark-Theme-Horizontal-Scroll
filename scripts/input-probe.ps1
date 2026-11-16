# Research: runs research\probe-swt\InputProbe.java (standalone SWT, the same 32-bit SWT as
# Eclipse 3.6.2) in several modes and screenshots each window.
# Output: research\input-probe.txt and research\input-probe-<mode>.png
param([string[]]$Modes = @("none", "cfd", "cfd-sel", "cfd-defer", "cfd-multi", "hint"))
$root = Split-Path -Parent $PSScriptRoot
$jdk = "$env:USERPROFILE\.jdks\jdk-21.0.4"
$swt = (Get-ChildItem "$root\xsql-test\eclipse\plugins" -Filter "org.eclipse.swt.win32.win32.x86_*.jar" | Select-Object -First 1).FullName
$src = "$root\research\probe-swt"
$bin = "$src\bin"
$rep = "$root\research\input-probe.txt"
"INPUT PROBE $(Get-Date -Format o) swt=$swt" | Set-Content $rep
if (Test-Path $bin) { Remove-Item -Recurse -Force $bin }
New-Item -ItemType Directory -Force -Path $bin | Out-Null
$o = & "$jdk\bin\javac.exe" --release 8 -nowarn -cp $swt -d $bin "$src\InputProbe.java" 2>&1
"javac exit=$LASTEXITCODE $($o | Out-String)" | Add-Content $rep
if ($LASTEXITCODE -ne 0) { exit 1 }
foreach ($mode in @($Modes | ForEach-Object { $_ -split ',' } | Where-Object { $_ -ne '' })) {
    $p = Start-Process -FilePath "$jdk\bin\javaw.exe" -ArgumentList @("-cp", "`"$swt;$bin`"", "InputProbe", $mode, "`"$rep`"") `
        -PassThru -RedirectStandardError "$root\research\input-probe-err-$mode.txt"
    Start-Sleep -Seconds 4
    & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\screenshot.ps1" -TitleLike "InputProbe $mode" `
        -Out "$root\research\input-probe-$mode.png" *>> "$root\research\input-probe-shots.txt"
    $p.WaitForExit(15000) | Out-Null
    if (-not $p.HasExited) { Stop-Process -Id $p.Id -Force }
}
"END $(Get-Date -Format o)" | Add-Content $rep
