# Inspect the WTP XML editor and DTP SQL editor in the Java EE test copy: dump plugin.xml
# and disassemble the classes that define syntax colour preference keys and defaults.
# Output: research\inspect\*.txt
$root = Split-Path -Parent $PSScriptRoot
$plugins = "$root\xsql-test\eclipse\plugins"
$out = "$root\research\inspect"
$javap = "$env:USERPROFILE\.jdks\jdk-21.0.4\bin\javap.exe"
New-Item -ItemType Directory -Force -Path $out | Out-Null
$log = "$out\_log.txt"
"INSPECT $(Get-Date -Format o)" | Set-Content $log
Add-Type -AssemblyName System.IO.Compression.FileSystem

$targets = @(
    @{ jar = 'org.eclipse.wst.xml.ui_*.jar'; tag = 'xmlui';
       classes = 'internal/style/IStyleConstantsXML\.class$|internal/preferences/XMLUIPreferenceInitializer\.class$|internal/preferences/XMLUIPreferenceNames\.class$' },
    @{ jar = 'org.eclipse.wst.sse.ui_*.jar'; tag = 'sseui';
       classes = 'internal/util/EditorUtility\.class$|internal/preferences/EditorPreferenceNames\.class$|internal/preferences/ui/StyledTextColorPicker\.class$|internal/SSEUIPreferenceInitializer\.class$|ColorHelper\.class$|internal/provisional/style/AbstractLineStyleProvider\.class$' },
    @{ jar = 'org.eclipse.datatools.sqltools.sqleditor_*.jar'; tag = 'sqleditor';
       classes = 'PreferenceConstants\.class$|PreferenceInitializer\.class$|SQLColorProvider\.class$|ISQLColorConstants\.class$|SQLEditorPreferenceInitializer\.class$' }
)
foreach ($t in $targets) {
    $jarFile = Get-ChildItem $plugins -Filter $t.jar | Select-Object -First 1
    "== $($t.tag): $($jarFile.Name)" | Add-Content $log
    $dst = "$out\$($t.tag)"
    if (Test-Path $dst) { Remove-Item -Recurse -Force $dst }
    New-Item -ItemType Directory -Force -Path $dst | Out-Null
    $z = [System.IO.Compression.ZipFile]::OpenRead($jarFile.FullName)
    try {
        foreach ($e in $z.Entries) {
            if ($e.FullName -eq 'plugin.xml' -or $e.FullName -eq 'plugin.properties' -or
                ($e.FullName -like '*.class' -and $e.FullName -match $t.classes)) {
                $d = Join-Path $dst ($e.FullName -replace '/', '\')
                New-Item -ItemType Directory -Force -Path (Split-Path $d) | Out-Null
                [System.IO.Compression.ZipFileExtensions]::ExtractToFile($e, $d, $true)
                "  extracted $($e.FullName)" | Add-Content $log
            }
        }
        # list every class whose name mentions colour/style/preference (for discovery)
        $z.Entries | Where-Object { $_.FullName -like '*.class' -and $_.Name -match 'Color|Style|Prefer' } |
            ForEach-Object { "  class: $($_.FullName)" } | Add-Content $log
    } finally { $z.Dispose() }
    foreach ($c in Get-ChildItem $dst -Recurse -Filter *.class) {
        $txt = "$out\$($t.tag)-$($c.BaseName).javap.txt"
        & $javap -c -constants -p $c.FullName *> $txt
    }
}
"INSPECT END" | Add-Content $log
