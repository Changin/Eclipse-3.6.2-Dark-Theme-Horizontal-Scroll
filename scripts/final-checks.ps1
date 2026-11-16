# Final checks after the clean batch: regression diffs (previous jar vs new jar), pixel measurements of
# the final screenshots, then the life-cycle case again (drop-down calendar with the click fallback).
# Marker: research\final-checks-done.txt
$root = Split-Path -Parent $PSScriptRoot
$done = "$root\research\final-checks-done.txt"
"START $(Get-Date -Format o)" | Set-Content $done
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\stop-harness.ps1"
& "$root\scripts\diff-widgets.ps1" -Pairs 'wt-prev:wt-after', 'pf-prev:pf-after', 'ci-prev:ci-new', 'xs-prev:xs-new' *> "$root\research\diff-widgets-err.txt"
"DIFF DONE $(Get-Date -Format o)" | Add-Content $done
& "$root\scripts\analyze-widgets.ps1" -Tags 'wt-after', 'pf-after', 'ci-prev', 'ci-new' *> "$root\research\analyze-widgets-err.txt"
"ANALYSIS DONE $(Get-Date -Format o)" | Add-Content $done
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\run-widget-tests.ps1" wt-life
"WT-LIFE DONE $(Get-Date -Format o)" | Add-Content $done
