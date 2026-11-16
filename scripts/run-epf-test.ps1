# Check the .epf fallback without the plugin: turn every /instance/<node>/<key>=<value> line
# of dist\eclip-dark.epf into the workspace's <node>.prefs (what File > Import > Preferences
# does), then open sample.xsql in the XML editor with NO dark theme jar installed.
$root = Split-Path -Parent $PSScriptRoot
$tag = "xsql-epf"
$ws = "$root\test-ws-$tag"
if (Test-Path $ws) { Remove-Item -Recurse -Force $ws }
$s = "$ws\.metadata\.plugins\org.eclipse.core.runtime\.settings"
New-Item -ItemType Directory -Force -Path $s | Out-Null

$nodes = @{}
foreach ($line in Get-Content "$root\dist\eclip-dark.epf") {
    if ($line -match '^/instance/([^/]+)/([^=]+)=(.*)$') {
        $node = $Matches[1]; $key = $Matches[2]; $val = $Matches[3]
        if (-not $nodes.ContainsKey($node)) { $nodes[$node] = New-Object System.Collections.ArrayList }
        # .prefs files are Java properties: escape ':' '=' '#' '!' in values the way Eclipse writes them
        $esc = $val -replace '\\', '\\' -replace ':', '\:' -replace '#', '\#'
        [void]$nodes[$node].Add("$key=$esc")
    }
}
# *.xsql as XML + Source tab, same as the plugin tests
if (-not $nodes.ContainsKey("org.eclipse.wst.xml.ui")) { $nodes["org.eclipse.wst.xml.ui"] = New-Object System.Collections.ArrayList }
[void]$nodes["org.eclipse.wst.xml.ui"].Add("lastActivePage=1")
$nodes["org.eclipse.core.runtime"] = New-Object System.Collections.ArrayList
[void]$nodes["org.eclipse.core.runtime"].Add("content-types/org.eclipse.core.runtime.xml/file-extensions=xsql")
foreach ($n in $nodes.Keys) {
    (@($nodes[$n]) + "eclipse.preferences.version=1") | Set-Content "$s\$n.prefs" -Encoding ASCII
}

& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\run-editor-test.ps1" -Tag $tag `
    -ReuseWorkspaceOf $tag -Project -Reveal "xsql:query" `
    -EditorId "org.eclipse.wst.xml.ui.internal.tabletree.XMLMultiPageEditorPart" -Jar none | Out-Null
