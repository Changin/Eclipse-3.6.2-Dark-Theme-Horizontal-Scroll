# Runs FixProbe without (off) and with (on) DarkText, one after the other.
$root = Split-Path -Parent $PSScriptRoot
Remove-Item "$root\research\fixprobe.txt", "$root\research\fixprobe-done.txt" -Force -ErrorAction SilentlyContinue
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\run-plugin-probe.ps1" -Class FixProbe -Mode off
Copy-Item "$root\research\fixprobe.txt" "$root\research\fixprobe-off.txt" -Force
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\run-plugin-probe.ps1" -Class FixProbe -Mode on
Copy-Item "$root\research\fixprobe.txt" "$root\research\fixprobe-on.txt" -Force
"BOTH DONE $(Get-Date -Format o)" | Set-Content "$root\research\fixprobe-both.txt"
