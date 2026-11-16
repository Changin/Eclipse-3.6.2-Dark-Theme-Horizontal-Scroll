# Extracts source files from an SDK source jar into research\src\<bundle>\ (entries matched by regex).
# Usage: extract-src.ps1 -Jar org.eclipse.jface.source_3.6.2.M20110210-1200.jar -Match 'org/eclipse/jface/action/StatusLine'
param([string]$Jar, [string]$Match, [string]$Report = "$(Split-Path -Parent $PSScriptRoot)\research\extract-src.txt",
    [string]$EclipseHome = "$env:USERPROFILE\Downloads\eclipse-SDK-3.6.2-win32\eclipse")
$root = Split-Path -Parent $PSScriptRoot
$plugins = "$EclipseHome\plugins"
Add-Type -AssemblyName System.IO.Compression.FileSystem
$bundle = ($Jar -split '_')[0]
$out = "$root\research\src\$bundle"
$zip = [System.IO.Compression.ZipFile]::OpenRead("$plugins\$Jar")
$n = 0
try {
    foreach ($e in $zip.Entries) {
        if ($e.FullName -notmatch $Match -or $e.FullName.EndsWith('/')) { continue }
        $dst = Join-Path $out ($e.FullName -replace '/', '\')
        New-Item -ItemType Directory -Force -Path (Split-Path $dst) | Out-Null
        [System.IO.Compression.ZipFileExtensions]::ExtractToFile($e, $dst, $true)
        "$dst" | Add-Content $Report
        $n++
    }
} finally { $zip.Dispose() }
"$Jar /$Match/ -> $n files" | Add-Content $Report
