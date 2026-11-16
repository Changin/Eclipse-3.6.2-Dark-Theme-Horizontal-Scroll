# Shift + wheel in the explorer trees (eclip.hscroll_1.0.0.jar). A test perspective shows Package
# Explorer, Project Explorer, Navigator (and C/C++ Projects in the CDT copy) side by side; the test
# project holds 60 files whose names are much wider than those views, and the opened file is selected
# in every view (project expanded). Without CDT a fourth tree has short rows only (nothing to scroll
# sideways); under the editor a tree with four 600 px columns (like Problems) is wider than its view.
# scripts\wheel-tree-test.ps1 then sends the same 12 wheel steps as the editor test to every
# tree and checks scroll positions, where the rows really are, and the selected row. The test plugin
# logs every wheel, click, key and selection event the trees get, with times, so input that did not
# come from the script (someone using the PC) shows up (scripts\analyze-hscroll-tree.ps1).
#   ht-prev  : previous hscroll jar (editors only) + dark theme   -> trees must not scroll sideways
#   ht-after : new hscroll jar + dark theme                       -> trees scroll sideways
#   ht-alone : new hscroll jar only (no dark theme)               -> same as ht-after
#   ht-off   : new jar switched off in Startup and Shutdown       -> same as ht-prev
#   ht-cdt   : CDT test copy, C project, + C/C++ Projects view    -> same as ht-after
# Results: research\hscroll-tree-results.txt (+ run-, wheel-, wheel-*-target(.final), shot-<tag>)
$root = Split-Path -Parent $PSScriptRoot
$res = "$root\research\hscroll-tree-results.txt"
"HSCROLL TREE TESTS $(Get-Date -Format o) cases: $($args -join ' ')" | Add-Content $res
$dark = "$root\dist\eclip.darktheme_1.0.0.jar"
$hs = "$root\dist\eclip.hscroll_1.0.0.jar"
$prev = "$root\research\prev-hscroll\eclip.hscroll_1.0.0.jar"
$views = "org.eclipse.jdt.ui.PackageExplorer,org.eclipse.ui.navigator.ProjectExplorer,org.eclipse.ui.views.ResourceNavigator"
$cview = "org.eclipse.cdt.ui.CView"
$short = "eclip.ssverify.shortTreeView"   # rows narrower than the view: nothing to scroll sideways
$columns = "eclip.ssverify.columnTreeView" # a tree with columns (like Problems), wider than its view

# Test project: 40 files whose names are far wider than an explorer view.
$proj = "$root\testproj\hscroll-tree"
if (-not (Test-Path $proj)) { New-Item -ItemType Directory -Force -Path $proj | Out-Null }
$names = @(1..60 | ForEach-Object {
        "{0:D2}_this_is_a_test_file_whose_name_is_much_longer_than_the_explorer_view_is_wide_so_that_shift_and_the_mouse_wheel_have_to_scroll_the_tree_sideways_to_read_it_{0:D2}.txt" -f $_ })
foreach ($n in $names) {
    if (-not (Test-Path "$proj\$n")) { "Shift + wheel tree test file`r`n" | Set-Content "$proj\$n" -Encoding ASCII }
}
$first = "$proj\$($names[0])"

$only = $args
foreach ($c in @(
        @{ tag = "ht-prev";  jar = $dark;  hs = $prev; expect = "baseline"; ecl = "xsql-test"; trees = "$views,$short,$columns" },
        @{ tag = "ht-after"; jar = $dark;  hs = $hs;   expect = "plugin";   ecl = "xsql-test"; trees = "$views,$short,$columns" },
        @{ tag = "ht-alone"; jar = "none"; hs = $hs;   expect = "plugin";   ecl = "xsql-test"; trees = "$views,$short,$columns" },
        @{ tag = "ht-off";   jar = $dark;  hs = $hs;   expect = "baseline"; ecl = "xsql-test"; trees = "$views,$short,$columns"; pc = "$root\scripts\pc-hscroll-off.ini" },
        @{ tag = "ht-cdt";   jar = $dark;  hs = $hs;   expect = "plugin";   ecl = "cdt-test";  trees = "$views,$cview,$columns"; cproject = $true })) {
    if ($only.Count -gt 0 -and -not ($only -contains $c.tag)) { continue }
    $a = @("-NoProfile", "-ExecutionPolicy", "Bypass", "-File", "$root\scripts\run-editor-test.ps1",
        "-Tag", $c.tag, "-Ecl", "$root\$($c.ecl)\eclipse", "-File", $first, "-Project", "-ProjectFrom", $proj,
        "-Perspective", "eclip.ssverify.treePerspective", "-SelectIn", $c.trees,
        "-Jar", $c.jar, "-HScroll", $c.hs, "-Maximize", "-WheelTest", "-WheelTrees", $c.trees,
        "-WheelExpect", $c.expect, "-WaitSeconds", "150")
    # a C project (C nature) so that C/C++ Projects shows it; same folder run-editor-test fills
    if ($c.cproject) { $a += @("-ExtraVm", "-Declip.cproject=$root\xsql-test\proj-$($c.tag)") }
    if ($c.pc) { $a += @("-PluginCustomization", $c.pc) }
    & powershell @a | Out-Null
    "== $($c.tag) (expect $($c.expect), $($c.ecl))" | Add-Content $res
    Get-Content "$root\research\run-$($c.tag).txt" |
        Where-Object { $_ -match 'dropins:|plugin customization|eclip mentions|s a v e d|saved|verify javac|ABORT|idle cpu|wheel test' } |
        ForEach-Object { "  $_" } | Add-Content $res
    $wheel = "$root\research\wheel-$($c.tag).txt"
    $final = "$root\research\wheel-$($c.tag)-target.txt.final"
    foreach ($f in @($wheel, $final)) {
        if (Test-Path $f) {
            "  --- $(Split-Path $f -Leaf) ---" | Add-Content $res
            Get-Content $f | ForEach-Object { "  $_" } | Add-Content $res
        } else { "  (missing $(Split-Path $f -Leaf))" | Add-Content $res }
    }
    & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\analyze-hscroll-tree.ps1" -Tag $c.tag |
        Add-Content $res
    # Scroll bar selection events seen by the tree's listeners vs. the number of sideways moves.
    if ((Test-Path $wheel) -and (Test-Path $final)) {
        $fin = @{}
        Get-Content $final | ForEach-Object { if ($_ -match '^([\w.]+)=(.*)$') { $fin[$matches[1]] = $matches[2] } }
        Get-Content $wheel | Where-Object { $_ -match '^EXPECTED_EVENTS (t\d+)=(\d+)' } | ForEach-Object {
            $t = $matches[1]; $want = [int]$matches[2]; $got = $fin["$t.hSelectionEvents"]
            "  $t scroll bar selection events: expected $want, got $got -> $(if ("$want" -eq "$got") { 'OK' } else { 'MISMATCH' })" |
                Add-Content $res
        }
    }
}
# Leave no test Eclipse running (the real installation is never touched).
Get-CimInstance Win32_Process -Filter "Name='javaw.exe' OR Name='eclipse.exe' OR Name='eclipsec.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'eclip\\(xsql|cdt)-test|test-ws-' -or $_.ExecutablePath -match 'eclip\\(xsql|cdt)-test' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
"ALL DONE $(Get-Date -Format o)" | Add-Content $res
