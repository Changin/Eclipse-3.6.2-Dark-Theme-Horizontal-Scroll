# Extract entries whose path matches a regex from plugin (source) jars into research\src\<jar>\...
# Usage: extract-src.ps1 -JarPattern 'org.eclipse.ui.editors.source_*' -EntryRegex 'ThemeListener|PreferenceConstants'
param(
    [Parameter(Mandatory = $true)][string]$JarPattern,
    [Parameter(Mandatory = $true)][string]$EntryRegex,
    [string]$EclipseHome = "$env:USERPROFILE\Downloads\eclipse-SDK-3.6.2-win32\eclipse"
)
Add-Type -AssemblyName System.IO.Compression.FileSystem
$outRoot = Join-Path $PSScriptRoot "src"
foreach ($jar in Get-ChildItem (Join-Path $EclipseHome "plugins") -Filter $JarPattern) {
    $zip = [System.IO.Compression.ZipFile]::OpenRead($jar.FullName)
    try {
        foreach ($entry in $zip.Entries) {
            if ($entry.Name -ne '' -and $entry.FullName -match $EntryRegex) {
                $dest = Join-Path (Join-Path $outRoot ($jar.BaseName -replace '_[0-9].*$', '')) $entry.FullName
                New-Item -ItemType Directory -Force -Path (Split-Path $dest) | Out-Null
                [System.IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $dest, $true)
                Write-Output $dest
            }
        }
    } finally { $zip.Dispose() }
}
