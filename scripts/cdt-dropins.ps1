# Put the CDT 7.0.2 bundles into the TEST copy's dropins (no p2 trust prompt), and extract the
# CDT UI sources needed to look up the C colour preference keys. Logs to research\cdt-dropins.txt
$root = Split-Path -Parent $PSScriptRoot
$log = "$root\research\cdt-dropins.txt"
"DROPINS $(Get-Date -Format o)" | Set-Content $log
$ecl = "$root\cdt-test\eclipse"
$zipPath = "$root\cdt-test\cdt-master-7.0.2.zip"

# Remove orphan CDT jars that the failed director run left in plugins\ (not in the profile).
Get-ChildItem "$ecl\plugins" -Filter 'org.eclipse.cdt*' | Remove-Item -Recurse -Force
"orphans removed; left in plugins: $((Get-ChildItem "$ecl\plugins" -Filter 'org.eclipse.cdt*' | Measure-Object).Count)" | Add-Content $log

$dst = "$ecl\dropins\cdt\plugins"
New-Item -ItemType Directory -Force -Path $dst | Out-Null
$skip = 'source|upc|xlc|lrparser|bupc|\.edc|testing|examples|tcf|\.p2_'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$z = [System.IO.Compression.ZipFile]::OpenRead($zipPath)
$n = 0
foreach ($e in $z.Entries) {
    if ($e.FullName -like 'plugins/org.eclipse.cdt*.jar' -and $e.Name -notmatch $skip) {
        [System.IO.Compression.ZipFileExtensions]::ExtractToFile($e, (Join-Path $dst $e.Name), $true); $n++
    }
}
"cdt bundles copied to dropins: $n" | Add-Content $log
Get-ChildItem $dst -Name | ForEach-Object { "  $_" } | Add-Content $log

# CDT UI source bundle -> research\src\cdt-ui-src (colour constants)
$srcEntry = $z.Entries | Where-Object { $_.FullName -like 'plugins/org.eclipse.cdt.ui.source_*.jar' } | Select-Object -First 1
if ($srcEntry) {
    $tmp = "$root\cdt-test\cdt-ui-source.jar"
    [System.IO.Compression.ZipFileExtensions]::ExtractToFile($srcEntry, $tmp, $true)
    $sz = [System.IO.Compression.ZipFile]::OpenRead($tmp)
    $out = "$root\research\src\cdt-ui-src"
    foreach ($e in $sz.Entries) {
        if ($e.Name -ne '' -and $e.FullName -match '(ICColorConstants|PreferenceConstants|SemanticHighlightings|CUIPreferenceInitializer|ICThemeConstants|IPreprocessorColorConstants|IAsmColorConstants)\.java$') {
            $d = Join-Path $out $e.FullName
            New-Item -ItemType Directory -Force -Path (Split-Path $d) | Out-Null
            [System.IO.Compression.ZipFileExtensions]::ExtractToFile($e, $d, $true)
            "  src: $($e.FullName)" | Add-Content $log
        }
    }
    $sz.Dispose()
} else { "NO cdt.ui source bundle in zip" | Add-Content $log }

# CDT UI plugin.xml (to see if it defines theme colorDefinitions)
$uiEntry = $z.Entries | Where-Object { $_.FullName -like 'plugins/org.eclipse.cdt.ui_*.jar' } | Select-Object -First 1
$tmp2 = "$root\cdt-test\cdt-ui.jar"
[System.IO.Compression.ZipFileExtensions]::ExtractToFile($uiEntry, $tmp2, $true)
$uz = [System.IO.Compression.ZipFile]::OpenRead($tmp2)
$px = $uz.Entries | Where-Object { $_.FullName -eq 'plugin.xml' } | Select-Object -First 1
[System.IO.Compression.ZipFileExtensions]::ExtractToFile($px, "$root\research\pluginxml\org.eclipse.cdt.ui.plugin.xml", $true)
$uz.Dispose()
$z.Dispose()
"DROPINS END" | Add-Content $log
