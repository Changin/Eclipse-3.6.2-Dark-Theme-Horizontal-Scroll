# .xsql in the WTP XML editor, three cases. Every workspace is seeded so that *.xsql is
# treated as XML (Content Types) and the XML editor opens on its Source tab, which is how
# a .xsql file shows XML colours in the first place.
#   before        : plugin v3 already applied (existing install), old jar
#   after-upgrade : same workspace state, new jar (upgrade path)
#   after-fresh   : no plugin state yet, new jar (first install)
# Results: research\xsql-results.txt ; screenshots research\shot-xsql-<case>.png
$root = Split-Path -Parent $PSScriptRoot
$res = "$root\research\xsql-results.txt"
"XSQL TESTS $(Get-Date -Format o)" | Set-Content $res

function Seed([string]$tag, [bool]$v3) {
    $ws = "$root\test-ws-$tag"
    if (Test-Path $ws) { Remove-Item -Recurse -Force $ws }
    $s = "$ws\.metadata\.plugins\org.eclipse.core.runtime\.settings"
    New-Item -ItemType Directory -Force -Path $s | Out-Null
    "content-types/org.eclipse.core.runtime.xml/file-extensions=xsql`r`neclipse.preferences.version=1" |
        Set-Content "$s\org.eclipse.core.runtime.prefs" -Encoding ASCII
    "eclipse.preferences.version=1`r`nlastActivePage=1" | Set-Content "$s\org.eclipse.wst.xml.ui.prefs" -Encoding ASCII
    if ($v3) {
        "appliedVersion=3`r`neclipse.preferences.version=1" | Set-Content "$s\eclip.darktheme.prefs" -Encoding ASCII
        "CURRENT_THEME_ID=eclip.darktheme.dark`r`neclipse.preferences.version=1" | Set-Content "$s\org.eclipse.ui.prefs" -Encoding ASCII
        @(
            "AbstractTextEditor.Color.Background=43,43,43",
            "AbstractTextEditor.Color.Background.SystemDefault=false",
            "AbstractTextEditor.Color.Foreground=220,220,220",
            "AbstractTextEditor.Color.Foreground.SystemDefault=false",
            "AbstractTextEditor.Color.SelectionBackground=55,85,120",
            "AbstractTextEditor.Color.SelectionBackground.SystemDefault=false",
            "occurrenceIndicationColor=64,80,64",
            "eclipse.preferences.version=1"
        ) | Set-Content "$s\org.eclipse.ui.editors.prefs" -Encoding ASCII
    }
}

$cases = @(
    @{ tag = "xsql-before";        v3 = $true;  jar = "$root\research\jar-v3.jar" },
    @{ tag = "xsql-after-upgrade"; v3 = $true;  jar = "$root\dist\eclip.darktheme_1.0.0.jar" },
    @{ tag = "xsql-after-fresh";   v3 = $false; jar = "$root\dist\eclip.darktheme_1.0.0.jar" }
)
foreach ($c in $cases) {
    Seed $c.tag $c.v3
    & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\run-editor-test.ps1" -Tag $c.tag `
        -ReuseWorkspaceOf $c.tag -Project -Reveal "xsql:query" `
        -EditorId "org.eclipse.wst.xml.ui.internal.tabletree.XMLMultiPageEditorPart" -Jar $c.jar | Out-Null
    $log = Get-Content "$root\research\run-$($c.tag).txt"
    "== $($c.tag)" | Add-Content $res
    $log | Where-Object { $_ -match 'appliedVersion|matchingTagIndicationColor|AbstractTextEditor\.Color\.Background=|eclip mentions|s a v e d|saved' } |
        ForEach-Object { "  $_" } | Add-Content $res
}
"ALL DONE $(Get-Date -Format o)" | Add-Content $res
