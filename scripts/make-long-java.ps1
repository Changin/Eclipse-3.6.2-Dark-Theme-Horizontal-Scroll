# Generate testproj\Long.java: long enough for the editor's vertical scroll bar, one very
# long line for the horizontal one, and 80 methods so the Outline tree overflows too.
$root = Split-Path -Parent $PSScriptRoot
$sb = New-Object System.Text.StringBuilder
[void]$sb.AppendLine("package com.example.demo;")
[void]$sb.AppendLine("")
[void]$sb.AppendLine("/** Scroll bar preview for the Eclip Dark theme. */")
[void]$sb.AppendLine("public class Long {")
[void]$sb.AppendLine("    private static final String WIDE = `"" + ("0123456789abcdefghij" * 12) + "`";")
for ($i = 1; $i -le 80; $i++) {
    [void]$sb.AppendLine("")
    [void]$sb.AppendLine("    /** Method number $i. */")
    [void]$sb.AppendLine("    public int method$i(int value) {")
    [void]$sb.AppendLine("        return value * $i + WIDE.length(); // keep the compiler busy")
    [void]$sb.AppendLine("    }")
}
[void]$sb.AppendLine("}")
[System.IO.File]::WriteAllText("$root\testproj\Long.java", $sb.ToString())
"lines: $(($sb.ToString() -split "`n").Count)"
