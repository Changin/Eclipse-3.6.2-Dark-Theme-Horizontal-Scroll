# Screenshots for the README before/after table, same scene in both:
# Eclipse SDK test copy (cdt-test), fresh workspace, testproj\Main.java opened from a "demo"
# project and selected in Package Explorer, default window size.
#   readme-before : no plugins (stock white Eclipse 3.6.2)
#   readme-after  : current dist\ jars (dark theme + Shift+wheel)
# Output: research\shot-readme-<before|after>.png, copied to dist\screenshots\before-white.png /
# after-editor.png. The test copy's dropins end with the dist jars again and without the test plugin.
$root = Split-Path -Parent $PSScriptRoot
$ecl = "$root\cdt-test\eclipse"
$done = "$root\research\readme-shots-done.txt"
"START $(Get-Date -Format o)" | Set-Content $done
$common = @("-Ecl", $ecl, "-File", "$root\testproj\Main.java", "-Project",
    "-SelectIn", "org.eclipse.jdt.ui.PackageExplorer", "-WaitSeconds", "70")
foreach ($c in @(
        @{ tag = "readme-before"; jar = "none"; hs = "none" },
        @{ tag = "readme-after"; jar = "$root\dist\eclip.darktheme_1.0.0.jar"; hs = "$root\dist\eclip.hscroll_1.0.0.jar" })) {
    & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\run-editor-test.ps1" -Tag $c.tag `
        -Jar $c.jar -HScroll $c.hs @common *>> $done
    "$($c.tag) finished $(Get-Date -Format o) shot=$(Test-Path "$root\research\shot-$($c.tag).png")" | Add-Content $done
}
# stop the test Eclipse, remove the test-only plugin, keep the dist jars in the test copy
Get-CimInstance Win32_Process -Filter "Name='javaw.exe' OR Name='eclipse.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'eclip\\(xsql|cdt)-test|test-ws-' -or $_.ExecutablePath -match 'eclip\\(xsql|cdt)-test' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
Start-Sleep -Seconds 3
Remove-Item "$ecl\dropins\eclip.ssverify_1.0.0.jar" -Force -ErrorAction SilentlyContinue
"dropins: $((Get-ChildItem "$ecl\dropins" -Name) -join ', ')" | Add-Content $done
foreach ($t in "readme-before", "readme-after") {
    Remove-Item -Recurse -Force "$root\test-ws-$t", "$root\xsql-test\proj-$t" -ErrorAction SilentlyContinue
}
"END $(Get-Date -Format o)" | Add-Content $done
