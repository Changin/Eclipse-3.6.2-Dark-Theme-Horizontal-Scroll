# Re-runs the cases whose captures were taken while another window had the focus (title bar inactive),
# with the final jar, then measures and diffs everything again. Marker: research\final-text-done2.txt
$root = Split-Path -Parent $PSScriptRoot
$done = "$root\research\final-text-done2.txt"
"START $(Get-Date -Format o)" | Set-Content $done
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\stop-harness.ps1"
"jar $((Get-Item "$root\dist\eclip.darktheme_1.0.0.jar").Length) $((Get-FileHash "$root\dist\eclip.darktheme_1.0.0.jar" -Algorithm SHA1).Hash)" | Add-Content $done
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\run-text-tests.ps1" bt-prev bt-off bt-after
"TEXT TESTS DONE $(Get-Date -Format o)" | Add-Content $done
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\run-text-regression.ps1" tr-nav-prev tr-nav-new tr-xd-prev tr-xd-new
"REGRESSION DONE $(Get-Date -Format o)" | Add-Content $done
& powershell -NoProfile -ExecutionPolicy Bypass -Command "& '$root\scripts\analyze-text.ps1' -Tags 'bt-prev','bt-off','bt-after','sq-prev','sq-after' *> '$root\research\analyze-text-err.txt'"
& powershell -NoProfile -ExecutionPolicy Bypass -Command "& '$root\scripts\diff-widgets.ps1' -Pairs 'bt-prev:bt-after','bt-prev:bt-off','sq-prev:sq-after','tr-wt-prev:tr-wt-new','tr-pf-prev:tr-pf-new','tr-ci-prev:tr-ci-new','tr-xs-prev:tr-xs-new','tr-nav-prev:tr-nav-new','tr-xd-prev:tr-xd-new' -Report 'text-regression-diff2.txt' *> '$root\research\diff-text-err.txt'"
"ALL DONE $(Get-Date -Format o)" | Add-Content $done
