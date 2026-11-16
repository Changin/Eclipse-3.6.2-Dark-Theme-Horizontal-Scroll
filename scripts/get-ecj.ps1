# Download a standalone ECJ (Eclipse Java compiler) from Maven Central that runs on
# JDK 21 and can still emit Java 1.5 bytecode. Verifies the published SHA-1.
$root = Split-Path -Parent $PSScriptRoot
$log = "$root\research\ecj.txt"
"ECJ $(Get-Date -Format o)" | Set-Content $log
New-Item -ItemType Directory -Force -Path "$root\tools" | Out-Null
foreach ($v in @("3.33.0", "3.26.0")) {
    $url = "https://repo1.maven.org/maven2/org/eclipse/jdt/ecj/$v/ecj-$v.jar"
    $out = "$root\tools\ecj-$v.jar"
    & curl.exe --ssl-no-revoke -L -sS -f -o $out $url 2>&1 | Out-String | Add-Content $log
    if (Test-Path $out) {
        $pub = (& curl.exe --ssl-no-revoke -L -sS -f "$url.sha1" 2>&1 | Out-String).Trim()
        $act = (Get-FileHash $out -Algorithm SHA1).Hash.ToLower()
        "ecj $v size=$((Get-Item $out).Length) sha1=$act published=$pub match=$($pub.StartsWith($act))" | Add-Content $log
    } else { "ecj $v download failed" | Add-Content $log }
}
"END" | Add-Content $log
