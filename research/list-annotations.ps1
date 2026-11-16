# List markerAnnotationSpecification color preference keys/defaults from all plugin.xml files.
$dir = Join-Path $PSScriptRoot "pluginxml"
$rows = @()
Get-ChildItem $dir -Filter "*.xml" | ForEach-Object {
    $plugin = ($_.Name -replace '\.(plugin|fragment)\.xml$', '') -replace '_[0-9].*$', ''
    try { [xml]$x = Get-Content $_.FullName -Raw -Encoding UTF8 } catch { return }
    foreach ($s in $x.SelectNodes("//extension[@point='org.eclipse.ui.editors.markerAnnotationSpecification']/specification")) {
        $rows += [pscustomobject]@{
            plugin = $plugin; type = $s.annotationType; colorKey = $s.colorPreferenceKey; color = $s.colorPreferenceValue
            textStyle = $s.textStylePreferenceValue; text = $s.textPreferenceValue; highlight = $s.highlightPreferenceValue
        }
    }
}
$rows | Sort-Object plugin, type | Format-Table -AutoSize plugin, type, colorKey, color, text, highlight, textStyle | Out-String -Width 260 | Set-Content (Join-Path $PSScriptRoot "annotations.txt") -Encoding UTF8
