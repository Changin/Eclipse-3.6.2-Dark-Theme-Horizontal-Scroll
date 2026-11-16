# Final batch for the black text change: build the final jar, run the black text tests and the
# regression scenes with it, measure and diff. Marker: research\final-text-done.txt
$root = Split-Path -Parent $PSScriptRoot
$done = "$root\research\final-text-done.txt"
"START $(Get-Date -Format o)" | Set-Content $done
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\stop-harness.ps1"
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\build-text.ps1"
"BUILD $(Get-Content "$root\research\build-text.txt" | Where-Object { $_ -match 'OK ->|classes:' })" | Add-Content $done
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\run-text-tests.ps1" bt-prev bt-off bt-after bt-life sq-after
"TEXT TESTS DONE $(Get-Date -Format o)" | Add-Content $done
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\run-text-regression.ps1"
"REGRESSION DONE $(Get-Date -Format o)" | Add-Content $done
& powershell -NoProfile -ExecutionPolicy Bypass -Command "& '$root\scripts\analyze-text.ps1' -Tags 'bt-prev','bt-off','bt-after','sq-prev','sq-after' *> '$root\research\analyze-text-err.txt'"
& powershell -NoProfile -ExecutionPolicy Bypass -Command "& '$root\scripts\diff-widgets.ps1' -Pairs 'bt-prev:bt-after','bt-prev:bt-off','sq-prev:sq-after','tr-wt-prev:tr-wt-new','tr-pf-prev:tr-pf-new','tr-ci-prev:tr-ci-new','tr-xs-prev:tr-xs-new','tr-nav-prev:tr-nav-new','tr-xd-prev:tr-xd-new' -Report 'text-regression-diff.txt' *> '$root\research\diff-text-err.txt'"
"ALL DONE $(Get-Date -Format o)" | Add-Content $done
