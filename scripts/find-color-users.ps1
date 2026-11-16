# Which plug-ins reference the compare colour ids? Scans every .class, plugin.xml and .css inside the
# plug-in jars of an Eclipse for the ASCII strings. Writes research\color-users.txt
param([string]$Ecl = "$(Split-Path -Parent $PSScriptRoot)\xsql-test\eclipse",
    [string[]]$Ids = @("OUTGOING_COLOR", "INCOMING_COLOR", "CONFLICTING_COLOR"))
Add-Type -AssemblyName System.IO.Compression.FileSystem
$out = "$(Split-Path -Parent $PSScriptRoot)\research\color-users.txt"
"SCAN $Ecl $(Get-Date -Format o) ids: $($Ids -join ', ')" | Set-Content $out
$latin1 = [System.Text.Encoding]::GetEncoding(28591)
$jars = @(Get-ChildItem "$Ecl\plugins", "$Ecl\dropins" -Recurse -Filter *.jar -ErrorAction SilentlyContinue)
$classes = 0
foreach ($jar in $jars) {
    try { $zip = [System.IO.Compression.ZipFile]::OpenRead($jar.FullName) } catch { continue }
    try {
        foreach ($e in $zip.Entries) {
            if (-not ($e.FullName -like '*.class' -or $e.FullName -eq 'plugin.xml' -or $e.FullName -like '*.css')) { continue }
            $classes++
            $s = $e.Open(); $ms = New-Object System.IO.MemoryStream
            $s.CopyTo($ms); $s.Dispose(); $text = $latin1.GetString($ms.ToArray()); $ms.Dispose()
            foreach ($id in $Ids) {
                if ($text.Contains($id)) { "$($jar.Name) : $($e.FullName) : $id" | Add-Content $out }
            }
        }
    } finally { $zip.Dispose() }
}
"SCAN END $(Get-Date -Format o) ($($jars.Count) jars, $classes entries)" | Add-Content $out
