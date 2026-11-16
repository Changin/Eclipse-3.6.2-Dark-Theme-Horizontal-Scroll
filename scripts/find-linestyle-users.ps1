# Lists the classes in the test Eclipse's plug-ins that call StyledText.addLineStyleListener
# (found by the method name in the class constant pool). Those widgets render their colours
# per line through a LineStyleListener (consoles), unlike editors that store style ranges.
# Output: research\linestyle-users.txt
param([string[]]$Ecl = @("$(Split-Path -Parent $PSScriptRoot)\xsql-test\eclipse", "$(Split-Path -Parent $PSScriptRoot)\cdt-test\eclipse"))
$out = "$(Split-Path -Parent $PSScriptRoot)\research\linestyle-users.txt"
"LINE STYLE USERS $(Get-Date -Format o)" | Set-Content $out
Add-Type -AssemblyName System.IO.Compression.FileSystem
$latin1 = [System.Text.Encoding]::GetEncoding(28591)
function Contains([byte[]]$hay) { return $latin1.GetString($hay).Contains("addLineStyleListener") }
$seen = @{}
foreach ($e in $Ecl) {
    $jars = @(Get-ChildItem "$e\plugins" -Filter *.jar) + @(Get-ChildItem "$e\dropins" -Recurse -Filter *.jar -ErrorAction SilentlyContinue)
    foreach ($jar in $jars) {
        if ($jar.Name -match '\.source_|\.tests?_|swt\.win32') { continue }
        if ($seen.ContainsKey($jar.Name)) { continue }
        $seen[$jar.Name] = $true
        try {
            $zip = [System.IO.Compression.ZipFile]::OpenRead($jar.FullName)
            foreach ($entry in $zip.Entries) {
                if (-not $entry.FullName.EndsWith(".class")) { continue }
                $s = $entry.Open(); $ms = New-Object System.IO.MemoryStream; $s.CopyTo($ms); $s.Dispose()
                if (Contains $ms.ToArray()) { "$($jar.Name): $($entry.FullName)" | Add-Content $out }
                $ms.Dispose()
            }
            $zip.Dispose()
        } catch { "$($jar.Name): ERROR $($_.Exception.Message)" | Add-Content $out }
    }
}
"END" | Add-Content $out
