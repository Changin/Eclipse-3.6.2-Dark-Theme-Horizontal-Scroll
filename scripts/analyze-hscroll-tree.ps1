# For one tree wheel test run (-Tag): which test step each tree selection change happened in, and
# whether a mouse button or key event reached a tree (the script sends neither, so such an event
# means someone used the PC during the run). Uses the step times in research\wheel-<tag>.txt and
# the event log the test plugin wrote to research\wheel-<tag>-target.txt.final.
# Prints the findings (run-hscroll-tree-tests.ps1 appends them to its results file).
param([Parameter(Mandatory = $true)][string]$Tag)
$root = Split-Path -Parent $PSScriptRoot
$wheel = "$root\research\wheel-$Tag.txt"
$final = "$root\research\wheel-$Tag-target.txt.final"
if (-not (Test-Path $wheel) -or -not (Test-Path $final)) { "  (no wheel result or event log for $Tag)"; exit }
$steps = @{}
$view = @{}
$cur = $null
foreach ($line in Get-Content $wheel) {
    if ($line -match '^== (t\d+) (\S+):') { $cur = $matches[1]; $view[$cur] = $matches[2]; $steps[$cur] = @() }
    elseif ($cur -and $line -match '^\s*(\d+)\. (.+?)\s+expect\s.*\[(\d+)-(\d+)\]\s*$') {
        $steps[$cur] += , @([int]$matches[1], $matches[2].Trim(), [long]$matches[3], [long]$matches[4])
    }
}
$changes = 0; $foreign = 0
foreach ($line in Get-Content $final) {
    if ($line -match '^(t\d+)\.log\.\d+=(\d+) tree\.Selection (.*)$') {
        $t = $matches[1]; $ms = [long]$matches[2]; $row = $matches[3]
        $hit = @($steps[$t] | Where-Object { $ms -ge $_[2] -and $ms -le $_[3] }) | Select-Object -First 1
        $where = if ($hit) { "step $($hit[0]) ($($hit[1]))" } else { "outside the test steps" }
        "  $t $($view[$t]): selection changed to row $row during $where"
        $changes++
    } elseif ($line -match '^(t\d+)\.log\.\d+=\d+ event ') {
        "  $($matches[1]) mouse button or key event (not sent by the script): $line"
        $foreign++
    }
}
"  selection changes: $changes; mouse button / key events: $foreign"
