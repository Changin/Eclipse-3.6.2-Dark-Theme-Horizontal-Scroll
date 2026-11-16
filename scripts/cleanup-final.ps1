# Tidy up: stop test Eclipse, keep before/after screenshots with the deliverables,
# and remove throwaway test workspaces, build output and the test-only plugin.
$root = Split-Path -Parent $PSScriptRoot
$log = "$root\research\cleanup-final.txt"
"CLEANUP $(Get-Date -Format o)" | Set-Content $log

Get-Process javaw, eclipsec -ErrorAction SilentlyContinue |
    Where-Object { $_.Path -like '*jdk-21.0.4*' -or $_.Path -like '*eclipse-SDK-3.6.2*' } |
    Stop-Process -Force -ErrorAction SilentlyContinue
Start-Sleep -Seconds 3

# Preserve the key screenshots next to the deliverables.
$shots = Join-Path $root "dist\screenshots"
New-Item -ItemType Directory -Force -Path $shots | Out-Null
Copy-Item "$root\research\shot-default.png" "$shots\before-white.png" -Force -ErrorAction SilentlyContinue
Copy-Item "$root\research\shot-code.png"    "$shots\after-editor.png" -Force -ErrorAction SilentlyContinue
Copy-Item "$root\research\shot-final.png"   "$shots\after-workbench.png" -Force -ErrorAction SilentlyContinue

# Remove the test-only verify plugin jar from dist (never shipped).
Remove-Item "$root\dist\eclip.ssverify_1.0.0.jar" -Force -ErrorAction SilentlyContinue

# Remove throwaway workspaces and build scratch.
foreach ($d in @("test-ws", "test-ws2", "test-ws-verify", "test-ws-final",
        "plugin\build", "plugin-verify\build")) {
    $p = Join-Path $root $d
    if (Test-Path $p) { Remove-Item -Recurse -Force $p }
}

"remaining in dist:" | Add-Content $log
Get-ChildItem "$root\dist" -Recurse | ForEach-Object { "  $($_.FullName.Substring($root.Length))" } | Add-Content $log
"CLEANUP END" | Add-Content $log
