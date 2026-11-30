# Launch a TEST copy of Eclipse, open a sample file with the test-only opener plugin, and
# screenshot to research\shot-<Tag>.png. Writes research\run-<Tag>.txt.
#   -Ecl <dir>              Eclipse test copy (default: xsql-test\eclipse)
#   -File <path>            sample file to open (default: testproj\sample.xsql)
#   -EditorId <id>          open with this editor (default: the file's default editor)
#   -Project                put a copy of the file in a plain workspace project first
#   -ReuseWorkspaceOf <tag> reuse an earlier run's workspace (plugin upgrade path)
#   -Reveal <text>          maximize window + editor and scroll to <text> (no spaces)
#   -Jar <path>             dark theme jar to deploy; "none" = run without it
#   -ShowViews <ids>        comma-separated view ids to open (editor is then not maximized)
#   -ExtraVm <args>         extra JVM arguments separated by ';' (no spaces), e.g. -Declip.darkscrollbars=off
#   -ConsoleTest            open the two test consoles (ConsoleTest) in two Console views
#   -ProjectFrom <dir>      with -Project: copy every file of <dir> into the project
#   -Perspective <id>       switch to this perspective before opening the file
#   -SelectIn <ids>         comma-separated view ids: select the opened file there
#   -DumpColors             write tree item colours to research\colors-<Tag>.txt
#   -Maximize               maximize the window (without maximizing the editor)
#   -WaitSeconds <n>        seconds between launch and screenshot (default 75)
#   -AddFile <name>         create this file in the project ~35 s after opening (late colour)
#   -DumpToolbars           show one drop-down button hot and write tool bar items to
#                           research\toolbars-<Tag>.txt
#   -HScroll <path>         Shift+wheel plugin jar to deploy; "none" (default) = run without it
#   -WheelTest              run scripts\wheel-test.ps1 on the editor text (research\wheel-<Tag>.txt)
#   -WheelExpect <mode>     plugin (default) or baseline: what wheel-test.ps1 should expect
#   -WheelTrees <ids>       with -WheelTest: test these views' trees (comma-separated view ids) with
#                           scripts\wheel-tree-test.ps1 instead of the editor text
#   -PluginCustomization <f> preference defaults file (default scripts\pc.ini)
#   -CompareTest            open a maximized Text Compare editor (CompareTest) and write its colours
#                           and part positions to research\compare-<Tag>.txt
#   -Compare3               with -CompareTest: a three-way compare (outgoing, incoming, conflict)
#   -JavaProject            with -Project: make the project a Java project (source and output in the
#                           project folder, minimal java.lang from testproj\jre-stub, Java 5 compliance),
#                           so the Java editor shows semantic highlighting
param([string]$Tag = "xsql-before",
    [string]$Ecl = "$(Split-Path -Parent $PSScriptRoot)\xsql-test\eclipse",
    [string]$File = "$(Split-Path -Parent $PSScriptRoot)\testproj\sample.xsql",
    [string]$EditorId = "", [switch]$Project, [string]$ReuseWorkspaceOf = "", [string]$Reveal = "",
    [string]$Jar = "$(Split-Path -Parent $PSScriptRoot)\dist\eclip.intellijtheme_1.0.0.jar",
    [string]$ShowViews = "", [string]$ExtraVm = "", [string]$ProjectFrom = "",
    [string]$Perspective = "", [string]$SelectIn = "", [switch]$DumpColors, [switch]$Maximize,
    [int]$WaitSeconds = 75, [string]$AddFile = "", [switch]$DumpToolbars,
    [string]$HScroll = "none", [switch]$WheelTest, [string]$WheelExpect = "plugin", [string]$WheelTrees = "",
    [string]$PluginCustomization = "$(Split-Path -Parent $PSScriptRoot)\scripts\pc.ini", [switch]$ConsoleTest,
    [switch]$CompareTest, [switch]$Compare3, [switch]$JavaProject)
$root = Split-Path -Parent $PSScriptRoot
$jdk = "$env:USERPROFILE\.jdks\jdk-21.0.4"
$plugins = "$Ecl\plugins"
$log = "$root\research\run-$Tag.txt"
"RUN $Tag $(Get-Date -Format o)" | Set-Content $log

# 1) Stop any running TEST Eclipse so jars in dropins are not locked. Only processes started
#    from a test copy or with a test workspace are stopped, never the real installation.
Get-CimInstance Win32_Process -Filter "Name='javaw.exe' OR Name='eclipse.exe' OR Name='eclipsec.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'eclip\\(xsql|cdt)-test|test-ws-' -or $_.ExecutablePath -match 'eclip\\(xsql|cdt)-test' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
Start-Sleep -Seconds 3

# 2) Build the test-only opener into this copy's dropins (never shipped).
$vb = "$root\plugin-verify\build"
if (Test-Path $vb) { Remove-Item -Recurse -Force $vb }
New-Item -ItemType Directory -Force -Path $vb | Out-Null
$need = @('org.eclipse.ui.workbench_*.jar','org.eclipse.ui_*.jar','org.eclipse.ui.ide_*.jar',
    'org.eclipse.swt.win32.win32.x86_*.jar','org.eclipse.core.runtime_*.jar',
    'org.eclipse.core.filesystem_*.jar','org.eclipse.equinox.common_*.jar',
    'org.eclipse.osgi_*.jar','org.eclipse.jface_*.jar',
    'org.eclipse.ui.workbench.texteditor_*.jar','org.eclipse.jface.text_*.jar',
    'org.eclipse.text_*.jar','org.eclipse.core.commands_*.jar','org.eclipse.core.resources_*.jar',
    'org.eclipse.core.jobs_*.jar','org.eclipse.equinox.registry_*.jar','org.eclipse.ui.console_*.jar',
    'org.eclipse.ui.forms_*.jar', 'org.eclipse.compare_*.jar', 'org.eclipse.compare.core_*.jar')
$cp = (@($need | ForEach-Object { (Get-ChildItem $plugins -Filter $_ | Select-Object -First 1).FullName }) -join ';')
$srcs = @(Get-ChildItem "$root\plugin-verify\src" -Recurse -Filter *.java | ForEach-Object { $_.FullName })
& "$jdk\bin\javac.exe" --release 8 -nowarn -cp $cp -d $vb @srcs *>> $log
$javacExit = $LASTEXITCODE
"verify javac exit=$javacExit" | Add-Content $log
if ($javacExit -ne 0) { "ABORT: test opener did not compile" | Add-Content $log; exit 1 }
Copy-Item "$root\plugin-verify\plugin.xml" "$vb\plugin.xml" -Force
& "$jdk\bin\jar.exe" cfm "$Ecl\dropins\eclip.ssverify_1.0.0.jar" "$root\plugin-verify\META-INF\MANIFEST.MF" -C $vb . *>> $log
"verify jar exit=$LASTEXITCODE" | Add-Content $log

# 3) Dark theme jar under test (or none for a stock baseline). The old file name of the same
#    plugin (eclip.darktheme_1.0.0.jar) is removed so that only one copy is installed.
Remove-Item "$Ecl\dropins\eclip.darktheme_1.0.0.jar" -Force -ErrorAction SilentlyContinue
if ($Jar -eq "none") {
    Remove-Item "$Ecl\dropins\eclip.intellijtheme_1.0.0.jar" -Force -ErrorAction SilentlyContinue
    "darktheme jar: none" | Add-Content $log
} else {
    Copy-Item $Jar "$Ecl\dropins\eclip.intellijtheme_1.0.0.jar" -Force
    "darktheme jar deployed from $Jar ($((Get-Item "$Ecl\dropins\eclip.intellijtheme_1.0.0.jar").Length) bytes)" | Add-Content $log
}
# 3b) Shift+wheel horizontal scroll jar under test (separate plugin; none by default).
if ($HScroll -eq "none") {
    Remove-Item "$Ecl\dropins\eclip.hscroll_1.0.0.jar" -Force -ErrorAction SilentlyContinue
    "hscroll jar: none" | Add-Content $log
} else {
    Copy-Item $HScroll "$Ecl\dropins\eclip.hscroll_1.0.0.jar" -Force
    "hscroll jar deployed from $HScroll ($((Get-Item "$Ecl\dropins\eclip.hscroll_1.0.0.jar").Length) bytes)" | Add-Content $log
}
"dropins: $((Get-ChildItem "$Ecl\dropins" -Name) -join ', ')" | Add-Content $log

# 4) Workspace
if ($ReuseWorkspaceOf -ne "") {
    $ws = "$root\test-ws-$ReuseWorkspaceOf"
    "reusing workspace $ws" | Add-Content $log
} else {
    $ws = "$root\test-ws-$Tag"
    if (Test-Path $ws) { Remove-Item -Recurse -Force $ws }
}

# 5) Launch. Command-line -vmargs REPLACES the ini vmargs, so re-add those here.
$ini = Get-Content "$Ecl\eclipse.ini"
$idx = [Array]::IndexOf($ini, '-vmargs')
$iniVm = $ini[($idx + 1)..($ini.Length - 1)] | Where-Object { $_ -ne '' }
$extra = @("-Declip.openfile=$File")
if ($EditorId -ne "") { $extra += "-Declip.editorid=$EditorId" }
if ($Reveal -ne "") { $extra += "-Declip.reveal=$Reveal" }
if ($ShowViews -ne "") { $extra += "-Declip.showviews=$ShowViews" }
if ($ExtraVm -ne "") { $extra += @($ExtraVm -split ';' | Where-Object { $_ -ne '' }) }
if ($Perspective -ne "") { $extra += "-Declip.perspective=$Perspective" }
if ($SelectIn -ne "") { $extra += "-Declip.selectin=$SelectIn" }
if ($Maximize) { $extra += "-Declip.maximize=true" }
if ($AddFile -ne "") { $extra += "-Declip.addfile=$AddFile" }
if ($ConsoleTest) { $extra += "-Declip.consoletest=true" }
$extra += "-Declip.widgetchecks=$root\research\widget-checks.txt"
if ($CompareTest) {
    $cmpFile = "$root\research\compare-$Tag.txt"
    Remove-Item $cmpFile -Force -ErrorAction SilentlyContinue
    $extra += "-Declip.comparetest=$cmpFile"
    if ($Compare3) { $extra += "-Declip.compare3=true" }
}
if ($DumpToolbars) {
    $tbFile = "$root\research\toolbars-$Tag.txt"
    Remove-Item $tbFile -Force -ErrorAction SilentlyContinue
    $extra += "-Declip.dumptoolbars=$tbFile"
}
$wheelTarget = "$root\research\wheel-$Tag-target.txt"
if ($WheelTest) {
    foreach ($f in @($wheelTarget, "$wheelTarget.done", "$wheelTarget.final", "$root\research\wheel-$Tag.txt")) {
        Remove-Item $f -Force -ErrorAction SilentlyContinue
    }
    $extra += "-Declip.wheeltarget=$wheelTarget"
    if ($WheelTrees -ne "") { $extra += "-Declip.wheeltrees=$WheelTrees" }
}
$colors = "$root\research\colors-$Tag.txt"
if ($DumpColors) {
    Remove-Item $colors -Force -ErrorAction SilentlyContinue
    $extra += "-Declip.dumpcolors=$colors"
}
if ($Project) {
    $pd = "$root\xsql-test\proj-$Tag"
    if (Test-Path $pd) { Remove-Item -Recurse -Force $pd }
    New-Item -ItemType Directory -Force -Path $pd | Out-Null
    if ($ProjectFrom -ne "") { Copy-Item "$ProjectFrom\*" $pd } else { Copy-Item $File $pd }
    if ($JavaProject) {
        # JDT 3.6 cannot read the class library of Java 21, so the project gets minimal java.lang
        # stand-ins instead (testproj\jre-stub, compiled with ECJ to Java 5 class files): enough for
        # bindings, and so for semantic highlighting, in a file that uses only its own types.
        $stubOut = "$pd\.jre-stub-classes"
        $emptyBoot = "$pd\.jre-stub-boot"
        New-Item -ItemType Directory -Force -Path $stubOut, $emptyBoot | Out-Null
        $stubSrc = @(Get-ChildItem "$root\testproj\jre-stub" -Recurse -Filter *.java | ForEach-Object { $_.FullName })
        & "$jdk\bin\java.exe" -jar "$root\tools\ecj-3.33.0.jar" -1.5 -nowarn -bootclasspath $emptyBoot -d $stubOut @stubSrc *>> $log
        "jre stub ecj exit=$LASTEXITCODE" | Add-Content $log
        & "$jdk\bin\jar.exe" cf "$pd\jre-stub.jar" -C $stubOut . *>> $log
        Remove-Item -Recurse -Force $stubOut, $emptyBoot
        $cpXml = '<?xml version="1.0" encoding="UTF-8"?>' + "`r`n<classpath>`r`n" +
            "`t<classpathentry kind=`"src`" path=`"`"/>`r`n`t<classpathentry kind=`"lib`" path=`"jre-stub.jar`"/>`r`n" +
            "`t<classpathentry kind=`"output`" path=`"`"/>`r`n</classpath>`r`n"
        [System.IO.File]::WriteAllText("$pd\.classpath", $cpXml)
        # JDT 3.6 does not know Java 21 and keeps its own default compliance (1.4), which rejects
        # generics and annotations: the project compiles as Java 5 instead.
        New-Item -ItemType Directory -Force -Path "$pd\.settings" | Out-Null
        [System.IO.File]::WriteAllText("$pd\.settings\org.eclipse.jdt.core.prefs",
            "eclipse.preferences.version=1`r`norg.eclipse.jdt.core.compiler.codegen.targetPlatform=1.5`r`n" +
            "org.eclipse.jdt.core.compiler.compliance=1.5`r`norg.eclipse.jdt.core.compiler.source=1.5`r`n")
    }
    "project files: $((Get-ChildItem $pd -Name -Force) -join ', ')" | Add-Content $log
    if ($JavaProject) { $extra += "-Declip.javaproject=$pd" } else { $extra += "-Declip.project=$pd" }
}
"plugin customization: $PluginCustomization" | Add-Content $log
$la = @("-data", $ws, "-clean", "-nosplash", "-pluginCustomization", $PluginCustomization, "-vmargs") +
    $iniVm + $extra
Start-Process -FilePath "$Ecl\eclipse.exe" -ArgumentList $la -WorkingDirectory $Ecl
"launched $(Get-Date -Format o)" | Add-Content $log

if ($WheelTest) {
    # The test plugin writes the editor text's window handle ~25 s after start; then send the
    # wheel messages, let the plugin record the final state, and take the screenshot.
    $deadline = (Get-Date).AddSeconds($WaitSeconds)
    while (-not (Test-Path $wheelTarget) -and (Get-Date) -lt $deadline) { Start-Sleep -Seconds 2 }
    if (Test-Path $wheelTarget) {
        Start-Sleep -Seconds 2
        "wheel test start $(Get-Date -Format o)" | Add-Content $log
        if ($WheelTrees -ne "") {
            # 32-bit PowerShell: it reads row positions inside the 32-bit Eclipse process
            & "$env:WINDIR\SysWOW64\WindowsPowerShell\v1.0\powershell.exe" -NoProfile -ExecutionPolicy Bypass `
                -File "$root\scripts\wheel-tree-test.ps1" -Target $wheelTarget `
                -Out "$root\research\wheel-$Tag.txt" -Expect $WheelExpect *>> $log
        } else {
            & powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\wheel-test.ps1" -Target $wheelTarget `
                -Out "$root\research\wheel-$Tag.txt" -Expect $WheelExpect *>> $log
        }
        "wheel test end $(Get-Date -Format o)" | Add-Content $log
        New-Item -ItemType File -Force -Path "$wheelTarget.done" | Out-Null
        $deadline2 = (Get-Date).AddSeconds(20)
        while (-not (Test-Path "$wheelTarget.final") -and (Get-Date) -lt $deadline2) { Start-Sleep -Seconds 1 }
        Start-Sleep -Seconds 3
    } else {
        "wheel test: no target file after $WaitSeconds s" | Add-Content $log
    }
} else {
    Start-Sleep -Seconds $WaitSeconds
}
& powershell -NoProfile -ExecutionPolicy Bypass -File "$root\scripts\screenshot.ps1" -Out "$root\research\shot-$Tag.png" *>> $log
# CPU used by the test Eclipse over 5 idle seconds (a repaint loop would show up here).
$jpId = (Get-CimInstance Win32_Process -Filter "Name='javaw.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -like "*$ws*" } | Select-Object -First 1).ProcessId
$jp = if ($jpId) { Get-Process -Id $jpId -ErrorAction SilentlyContinue } else { $null }
if ($jp) {
    $c1 = $jp.TotalProcessorTime.TotalMilliseconds
    Start-Sleep -Seconds 5
    $jp.Refresh()
    $c2 = $jp.TotalProcessorTime.TotalMilliseconds
    "idle cpu over 5 s: $([math]::Round($c2 - $c1)) ms" | Add-Content $log
}
$settings = "$ws\.metadata\.plugins\org.eclipse.core.runtime\.settings"
foreach ($f in @("eclip.darktheme.prefs", "org.eclipse.wst.xml.ui.prefs", "org.eclipse.wst.sse.ui.prefs",
        "org.eclipse.datatools.sqltools.sqleditor.prefs", "org.eclipse.ui.editors.prefs")) {
    "--- $f ---" | Add-Content $log
    if (Test-Path "$settings\$f") { Get-Content "$settings\$f" | Add-Content $log } else { "(missing)" | Add-Content $log }
}
if (Test-Path "$ws\.metadata\.log") {
    $mine = @(Select-String -Path "$ws\.metadata\.log" -Pattern "eclip\.")
    "eclip mentions in workspace .log: $($mine.Count)" | Add-Content $log
    $mine | Select-Object -First 20 | ForEach-Object { "  $($_.Line)" } | Add-Content $log
    "--- first 40 lines of workspace .log ---" | Add-Content $log
    Get-Content "$ws\.metadata\.log" | Select-Object -First 40 | Add-Content $log
} else { "no workspace .log" | Add-Content $log }
"RUN END" | Add-Content $log
