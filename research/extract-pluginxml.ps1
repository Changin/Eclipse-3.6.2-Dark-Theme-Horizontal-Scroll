# Extract plugin.xml (and plugin.properties) from every plugin jar/dir of the Eclipse install
# into research\pluginxml\<plugin>.xml so they can be searched.
param(
    [string]$EclipseHome = "$env:USERPROFILE\Downloads\eclipse-SDK-3.6.2-win32\eclipse"
)
Add-Type -AssemblyName System.IO.Compression.FileSystem
$outDir = Join-Path $PSScriptRoot "pluginxml"
New-Item -ItemType Directory -Force -Path $outDir | Out-Null

Get-ChildItem (Join-Path $EclipseHome "plugins") | Where-Object { $_.Name -notmatch '\.source_' } | ForEach-Object {
    $name = $_.Name -replace '\.jar$', ''
    if ($_.PSIsContainer) {
        foreach ($f in @('plugin.xml', 'fragment.xml', 'plugin.properties', 'fragment.properties')) {
            $p = Join-Path $_.FullName $f
            if (Test-Path $p) { Copy-Item $p (Join-Path $outDir "$name.$f") }
        }
    } elseif ($_.Extension -eq '.jar') {
        $zip = [System.IO.Compression.ZipFile]::OpenRead($_.FullName)
        try {
            foreach ($entry in $zip.Entries) {
                if (@('plugin.xml', 'fragment.xml', 'plugin.properties', 'fragment.properties') -contains $entry.FullName) {
                    [System.IO.Compression.ZipFileExtensions]::ExtractToFile($entry, (Join-Path $outDir "$name.$($entry.FullName)"), $true)
                }
            }
        } finally { $zip.Dispose() }
    }
}
Write-Output ("extracted: " + (Get-ChildItem $outDir).Count + " files")
