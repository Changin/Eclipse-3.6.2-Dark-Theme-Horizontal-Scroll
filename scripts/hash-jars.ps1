# Sizes and SHA-1 of the shipped jars (dist) and the ones in the real installation.
$root = Split-Path -Parent $PSScriptRoot
$real = "$env:USERPROFILE\Downloads\eclipse-SDK-3.6.2-win32\eclipse"
$out = "$root\research\tmp-hashes.txt"
"HASHES $(Get-Date -Format o)" | Set-Content $out
foreach ($f in @("$root\dist\eclip.darktheme_1.0.0.jar",
        "$root\dist\eclip.hscroll_1.0.0.jar",
        "$real\dropins\eclip.darktheme_1.0.0.jar",
        "$real\dropins\eclip.hscroll_1.0.0.jar")) {
    if (Test-Path $f) {
        $i = Get-Item $f
        "$f $($i.Length) $((Get-FileHash $f -Algorithm SHA1).Hash)" | Add-Content $out
    } else { "$f MISSING" | Add-Content $out }
}
