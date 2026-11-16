# List every org.eclipse.ui.themes colorDefinition / theme in the extracted plugin.xml files.
$dir = Join-Path $PSScriptRoot "pluginxml"
$rows = @()
Get-ChildItem $dir -Filter "*.xml" | ForEach-Object {
    $plugin = $_.Name -replace '\.(plugin|fragment)\.xml$', ''
    try { [xml]$x = Get-Content $_.FullName -Raw -Encoding UTF8 } catch { return }
    foreach ($ext in $x.SelectNodes("//extension[@point='org.eclipse.ui.themes']")) {
        foreach ($cd in $ext.SelectNodes("colorDefinition")) {
            $rows += [pscustomobject]@{
                plugin   = ($plugin -replace '_[0-9].*$', '')
                id       = $cd.id
                value    = $cd.value
                defaults = $cd.defaultsTo
                editable = $cd.isEditable
                label    = $cd.label
            }
        }
        foreach ($t in $ext.SelectNodes("theme")) {
            $rows += [pscustomobject]@{ plugin = ($plugin -replace '_[0-9].*$', ''); id = "THEME:" + $t.id; value = ""; defaults = ""; editable = ""; label = $t.name }
        }
    }
}
$rows | Sort-Object plugin, id | Format-Table -AutoSize plugin, id, value, defaults, editable | Out-String -Width 250 | Set-Content (Join-Path $PSScriptRoot "colordefs.txt") -Encoding UTF8
Write-Output ("rows: " + $rows.Count)
