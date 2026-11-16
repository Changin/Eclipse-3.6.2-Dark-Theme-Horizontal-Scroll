# Runs the image comparison, the per-item pixel colour analysis and the README picture,
# then marks completion.
$root = Split-Path -Parent $PSScriptRoot
Remove-Item "$root\research\nav-analyze-done.txt" -Force -ErrorAction SilentlyContinue
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\nav-compare.ps1"
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\analyze-navcolors.ps1"
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\make-nav-compare.ps1"
"done $(Get-Date -Format o)" | Set-Content "$root\research\nav-analyze-done.txt"
