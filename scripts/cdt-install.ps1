# Install CDT 7.0.2 into the TEST copy of Eclipse with the p2 director (headless).
# Logs to research\cdt-install.txt
$root = Split-Path -Parent $PSScriptRoot
$log = "$root\research\cdt-install.txt"
"INSTALL $(Get-Date -Format o)" | Set-Content $log
$ecl = "$root\cdt-test\eclipse"
$zip = "$root\cdt-test\cdt-master-7.0.2.zip"
$repo = "jar:file:/" + ($zip -replace '\\', '/') + "!/"

# List the feature IUs available in the repo (for the log).
Add-Type -AssemblyName System.IO.Compression.FileSystem
$z = [System.IO.Compression.ZipFile]::OpenRead($zip)
"repo entries: $($z.Entries.Count)" | Add-Content $log
$z.Entries | Where-Object { $_.FullName -like 'features/*' } | ForEach-Object { "  $($_.FullName)" } | Add-Content $log
$z.Dispose()

$args2 = @("-nosplash", "-consoleLog",
    "-application", "org.eclipse.equinox.p2.director",
    "-repository", $repo,
    "-installIU", "org.eclipse.cdt.feature.group",
    "-destination", $ecl,
    "-profile", "SDKProfile")
$p = Start-Process -FilePath "$ecl\eclipsec.exe" -ArgumentList $args2 -WorkingDirectory $ecl `
    -NoNewWindow -Wait -PassThru `
    -RedirectStandardOutput "$root\research\cdt-director-out.txt" `
    -RedirectStandardError "$root\research\cdt-director-err.txt"
"director exit: $($p.ExitCode)" | Add-Content $log
"cdt plugins now in copy: $((Get-ChildItem "$ecl\plugins" -Filter 'org.eclipse.cdt*' | Measure-Object).Count)" | Add-Content $log
Get-ChildItem "$ecl\plugins" -Filter 'org.eclipse.cdt.ui_*' | ForEach-Object { "  $($_.Name)" } | Add-Content $log
"INSTALL END" | Add-Content $log
