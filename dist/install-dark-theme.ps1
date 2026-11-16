# Installs the eclip dark theme plugin into an Eclipse 3.6 install's dropins folder.
# Usage:  powershell -ExecutionPolicy Bypass -File install-dark-theme.ps1 -EclipseHome "D:\path\to\eclipse"
param(
    [Parameter(Mandatory = $true)][string]$EclipseHome
)
$jar = Join-Path $PSScriptRoot "eclip.darktheme_1.0.0.jar"
if (-not (Test-Path $jar)) { Write-Error "eclip.darktheme_1.0.0.jar not found next to this script."; exit 1 }
$exe = Join-Path $EclipseHome "eclipse.exe"
if (-not (Test-Path $exe)) { Write-Error "eclipse.exe not found in $EclipseHome"; exit 1 }

$dropins = Join-Path $EclipseHome "dropins"
New-Item -ItemType Directory -Force -Path $dropins | Out-Null
Copy-Item $jar $dropins -Force
Write-Output "Installed: $(Join-Path $dropins 'eclip.darktheme_1.0.0.jar')"
Write-Output "Close Eclipse if open, then start it once with:  `"$exe`" -clean"
Write-Output "To remove: delete the jar from dropins and run eclipse.exe -clean."
