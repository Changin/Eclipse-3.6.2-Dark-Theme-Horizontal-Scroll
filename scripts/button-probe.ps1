# Research: runs research\probe-swt\ButtonProbe.java (standalone SWT 3.6.2, 32-bit) and
# screenshots it. Output: research\button-probe.txt and research\button-probe.png
$root = Split-Path -Parent $PSScriptRoot
$jdk = "$env:USERPROFILE\.jdks\jdk-21.0.4"
$swt = (Get-ChildItem "$root\xsql-test\eclipse\plugins" -Filter "org.eclipse.swt.win32.win32.x86_*.jar" | Select-Object -First 1).FullName
$src = "$root\research\probe-swt"
$bin = "$src\bin-button"
$rep = "$root\research\button-probe.txt"
"BUTTON PROBE $(Get-Date -Format o)" | Set-Content $rep
if (Test-Path $bin) { Remove-Item -Recurse -Force $bin }
New-Item -ItemType Directory -Force -Path $bin | Out-Null
$o = & "$jdk\bin\javac.exe" --release 8 -nowarn -cp $swt -d $bin "$src\ButtonProbe.java" 2>&1
"javac exit=$LASTEXITCODE $($o | Out-String)" | Add-Content $rep
if ($LASTEXITCODE -ne 0) { exit 1 }
$p = Start-Process -FilePath "$jdk\bin\javaw.exe" -ArgumentList @("-cp", "`"$swt;$bin`"", "ButtonProbe", "`"$rep`"") `
    -PassThru -RedirectStandardError "$root\research\button-probe-err.txt"
Start-Sleep -Seconds 4
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\screenshot.ps1" -TitleLike "ButtonProbe" `
    -Out "$root\research\button-probe.png" *> "$root\research\button-probe-shot.txt"
$p.WaitForExit(15000) | Out-Null
if (-not $p.HasExited) { Stop-Process -Id $p.Id -Force }
"END $(Get-Date -Format o)" | Add-Content $rep
