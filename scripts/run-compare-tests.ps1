# Text Compare (compare editor) change colours in the dark theme.
#   cmp2-prev / cmp2-after : two-way compare (left.sql vs right.sql), jar before this change / new jar
#   cmp3-prev / cmp3-after : three-way compare (local editable, left is local): outgoing, incoming, conflict
#   cmp2-light             : no dark theme jar at all (stock light Eclipse) as the reference look
#   cmp2-epf               : no jar, workspace seeded from dist\eclip-dark.epf (the .epf fallback)
# The test-only CompareTest opens and maximizes the compare editor; each case writes
# research\shot-<tag>.png, research\compare-<tag>.txt (colours + part positions), research\run-<tag>.txt.
# Results: research\compare-results.txt. Pass case tags as arguments to run only those.
$root = Split-Path -Parent $PSScriptRoot
$res = "$root\research\compare-results.txt"
"COMPARE TESTS $(Get-Date -Format o) cases: $($args -join ' ')" | Add-Content $res
$new = "$root\dist\eclip.darktheme_1.0.0.jar"
$prev = "$root\research\prev-compare\eclip.darktheme_1.0.0.jar"
$only = $args
foreach ($c in @(
        @{ tag = "cmp2-prev";  jar = $prev },
        @{ tag = "cmp2-after"; jar = $new },
        @{ tag = "cmp3-prev";  jar = $prev; three = $true },
        @{ tag = "cmp3-after"; jar = $new;  three = $true },
        @{ tag = "cmp2-light"; jar = "none" },
        # one side missing (compare of an added file): what colour does the empty pane get?
        @{ tag = "cmpadd-after"; jar = $new; vm = "-Declip.compareadd=true" },
        @{ tag = "cmp2-epf";   jar = "none"; epf = $true })) {
    if ($only.Count -gt 0 -and -not ($only -contains $c.tag)) { continue }
    $a = @("-NoProfile", "-ExecutionPolicy", "Bypass", "-File", "$root\scripts\run-editor-test.ps1",
        "-Tag", $c.tag, "-Ecl", "$root\xsql-test\eclipse", "-Jar", $c.jar, "-HScroll", "none",
        "-File", "$root\testproj\Long.java", "-Project", "-Maximize", "-CompareTest", "-WaitSeconds", "80")
    if ($c.three) { $a += "-Compare3" }
    if ($c.vm) { $a += @("-ExtraVm", $c.vm) }
    if ($c.epf) {
        # what File > Import > Preferences does with the .epf: /instance/<node>/<key>=<value> -> <node>.prefs
        $ws = "$root\test-ws-$($c.tag)"
        if (Test-Path $ws) { Remove-Item -Recurse -Force $ws }
        $s = "$ws\.metadata\.plugins\org.eclipse.core.runtime\.settings"
        New-Item -ItemType Directory -Force -Path $s | Out-Null
        $nodes = @{}
        foreach ($line in Get-Content "$root\dist\eclip-dark.epf") {
            if ($line -match '^/instance/([^/]+)/([^=]+)=(.*)$') {
                $node = $Matches[1]; $key = $Matches[2]; $val = $Matches[3]
                if (-not $nodes.ContainsKey($node)) { $nodes[$node] = New-Object System.Collections.ArrayList }
                $esc = $val -replace '\\', '\\' -replace ':', '\:' -replace '#', '\#'
                [void]$nodes[$node].Add("$key=$esc")
            }
        }
        foreach ($n in $nodes.Keys) {
            (@($nodes[$n]) + "eclipse.preferences.version=1") | Set-Content "$s\$n.prefs" -Encoding ASCII
        }
        "  epf nodes: $(($nodes.Keys | Sort-Object) -join ', ')" | Add-Content $res
        $a += @("-ReuseWorkspaceOf", $c.tag)
    }
    & powershell @a | Out-Null
    "== $($c.tag) (jar: $($c.jar))" | Add-Content $res
    Get-Content "$root\research\run-$($c.tag).txt" |
        Where-Object { $_ -match 'dropins:|darktheme jar|eclip mentions|saved|verify javac|ABORT|idle cpu' } |
        ForEach-Object { "  $_" } | Add-Content $res
    $cf = "$root\research\compare-$($c.tag).txt"
    if (Test-Path $cf) {
        Get-Content $cf | Where-Object { $_ -match '^(===|THEME|COLOR|VIEWER|FIELD (SELECTED_|OUTGOING|INCOMING|CONFLICT|fBackground))' } |
            Select-Object -Last 22 | ForEach-Object { "  $_" } | Add-Content $res
    } else { "  (missing compare dump)" | Add-Content $res }
}
# Leave no test Eclipse running (the real installation is never touched).
Get-CimInstance Win32_Process -Filter "Name='javaw.exe' OR Name='eclipse.exe' OR Name='eclipsec.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'eclip\\(xsql|cdt)-test|test-ws-' -or $_.ExecutablePath -match 'eclip\\(xsql|cdt)-test' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
"ALL DONE $(Get-Date -Format o)" | Add-Content $res
