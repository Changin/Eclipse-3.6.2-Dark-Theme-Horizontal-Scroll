# Shift + wheel test for trees (Package Explorer, Project Explorer, Navigator, ...), outside side.
# Reads the trees from -Target (written by the test plugin's WheelTarget.startTrees: t0.*, t1.*, ...)
# and sends each tree real WM_MOUSEWHEEL messages, the same message Windows sends for the mouse
# wheel. Shift / Ctrl are held only for the test Eclipse's UI thread (AttachThreadInput +
# SetKeyboardState, as in wheel-test.ps1): no key press reaches any other program and the mouse
# pointer is not moved.
# After every step it compares with the expected result:
#   - the horizontal scroll bar position, read from the window that owns the scroll bar
#     (the tree itself, or the extra window SWT puts around owner-drawn / column trees),
#   - the vertical position of the tree (native tree view, rows),
#   - where the rows really are: the screen x of the first visible row's text, asked from the
#     tree view inside the Eclipse process (TVM_GETITEMRECT). The rows must move by exactly as
#     much as the scroll bar, so a scroll box that moves without the rows fails.
# -Expect plugin = the Shift+wheel plugin handles trees, baseline = it does not.
# run-editor-test.ps1 runs this with the 32-bit PowerShell (SysWOW64): the Eclipse under test is
# 32-bit, so row handles and the buffer address used inside that process are 32-bit values here too.
param(
    [Parameter(Mandatory = $true)][string]$Target,
    [Parameter(Mandatory = $true)][string]$Out,
    [ValidateSet('plugin', 'baseline')][string]$Expect = 'plugin'
)
Add-Type @"
using System;
using System.Runtime.InteropServices;
using System.Text;

public static class ShiftWheelTreeTest {
    [DllImport("user32.dll")] static extern uint GetWindowThreadProcessId(IntPtr hWnd, out uint pid);
    [DllImport("kernel32.dll")] static extern uint GetCurrentThreadId();
    [DllImport("user32.dll", SetLastError = true)] static extern bool AttachThreadInput(uint idAttach, uint idAttachTo, bool attach);
    [DllImport("user32.dll")] static extern bool GetKeyboardState(byte[] state);
    [DllImport("user32.dll")] static extern bool SetKeyboardState(byte[] state);
    [DllImport("user32.dll")] static extern IntPtr SendMessageTimeout(IntPtr hWnd, uint msg, IntPtr wParam, IntPtr lParam, uint flags, uint timeout, out IntPtr result);
    [DllImport("user32.dll")] static extern bool GetScrollInfo(IntPtr hwnd, int bar, ref SCROLLINFO si);
    [DllImport("user32.dll")] static extern bool SystemParametersInfo(uint action, uint param, ref int value, uint ini);
    [DllImport("user32.dll")] static extern bool PeekMessage(out MSG msg, IntPtr hwnd, uint min, uint max, uint remove);
    [DllImport("user32.dll")] static extern bool IsWindow(IntPtr hwnd);
    [DllImport("user32.dll")] static extern bool ClientToScreen(IntPtr hwnd, ref POINT pt);
    [DllImport("kernel32.dll", SetLastError = true)] static extern IntPtr OpenProcess(uint access, bool inherit, uint pid);
    [DllImport("kernel32.dll", SetLastError = true)] static extern IntPtr VirtualAllocEx(IntPtr proc, IntPtr addr, UIntPtr size, uint type, uint protect);
    [DllImport("kernel32.dll", SetLastError = true)] static extern bool VirtualFreeEx(IntPtr proc, IntPtr addr, UIntPtr size, uint type);
    [DllImport("kernel32.dll", SetLastError = true)] static extern bool WriteProcessMemory(IntPtr proc, IntPtr addr, byte[] buf, UIntPtr size, out UIntPtr done);
    [DllImport("kernel32.dll", SetLastError = true)] static extern bool ReadProcessMemory(IntPtr proc, IntPtr addr, byte[] buf, UIntPtr size, out UIntPtr done);
    [DllImport("kernel32.dll")] static extern bool CloseHandle(IntPtr h);

    [StructLayout(LayoutKind.Sequential)]
    public struct SCROLLINFO { public uint cbSize; public uint fMask; public int nMin; public int nMax; public uint nPage; public int nPos; public int nTrackPos; }
    [StructLayout(LayoutKind.Sequential)]
    public struct MSG { public IntPtr hwnd; public uint message; public IntPtr wParam; public IntPtr lParam; public uint time; public int x; public int y; }
    [StructLayout(LayoutKind.Sequential)]
    public struct POINT { public int X; public int Y; }

    const int NA = int.MinValue;
    static int rem; // SWT's wheel remainder (Display.scrollRemainder) is shared by all widgets
    public static int ExpectedEvents, Pass, Fail;

    static int[] Bar(IntPtr hwnd, int which) {
        SCROLLINFO si = new SCROLLINFO();
        si.cbSize = (uint) Marshal.SizeOf(typeof(SCROLLINFO));
        si.fMask = 0x17; // SIF_ALL
        if (!GetScrollInfo(hwnd, which, ref si)) return new int[] { -1, 0, 0, 0 };
        return new int[] { si.nPos, si.nMin, si.nMax, (int) si.nPage };
    }

    static int MaxPos(int[] b) { return Math.Max(b[1], b[2] - Math.Max(b[3] - 1, 0)); }

    static void SetMods(bool shift, bool ctrl) {
        byte[] ks = new byte[256];
        GetKeyboardState(ks);
        byte s = (byte) (shift ? 0x80 : 0), c = (byte) (ctrl ? 0x80 : 0);
        ks[0x10] = s; ks[0xA0] = s; ks[0xA1] = 0;   // VK_SHIFT, VK_LSHIFT, VK_RSHIFT
        ks[0x11] = c; ks[0xA2] = c; ks[0xA3] = 0;   // VK_CONTROL, VK_LCONTROL, VK_RCONTROL
        SetKeyboardState(ks);
    }

    [DllImport("user32.dll")] static extern IntPtr GetForegroundWindow();
    [DllImport("user32.dll")] static extern IntPtr GetAncestor(IntPtr hwnd, uint flags);
    [DllImport("user32.dll")] static extern bool GetCursorPos(out POINT pt);
    [DllImport("user32.dll")] static extern IntPtr WindowFromPoint(POINT pt);

    // Is the test Eclipse in front, and is the real mouse pointer over it? (someone using the PC)
    static string Desk(IntPtr tree) {
        IntPtr top = GetAncestor(tree, 2); // GA_ROOT
        POINT p;
        GetCursorPos(out p);
        IntPtr under = WindowFromPoint(p);
        bool overEclipse = under != IntPtr.Zero && GetAncestor(under, 2) == top;
        return "Eclipse in front=" + (GetForegroundWindow() == top) + ", mouse pointer at " + p.X + "," + p.Y
            + (overEclipse ? " (over the test Eclipse)" : " (not over the test Eclipse)")
            + ", time " + DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
    }

    static IntPtr Caret(IntPtr tree) {
        IntPtr res;
        if (SendMessageTimeout(tree, 0x110A, (IntPtr) 9, IntPtr.Zero, 0x2, 5000, out res) == IntPtr.Zero) return IntPtr.Zero;
        return res; // TVM_GETNEXTITEM, TVGN_CARET: the selected row
    }

    static IntPtr FirstVisible(IntPtr tree) {
        IntPtr res;
        if (SendMessageTimeout(tree, 0x110A, (IntPtr) 5, IntPtr.Zero, 0x2, 5000, out res) == IntPtr.Zero) return IntPtr.Zero;
        return res; // TVM_GETNEXTITEM, TVGN_FIRSTVISIBLE
    }

    // Screen x where the text of row 'item' starts, or NA when the row is not visible.
    static int RowX(IntPtr proc, IntPtr buf, IntPtr tree, IntPtr item) {
        if (proc == IntPtr.Zero || buf == IntPtr.Zero || item == IntPtr.Zero) return NA;
        byte[] b = new byte[16];
        BitConverter.GetBytes(unchecked((int) item.ToInt64())).CopyTo(b, 0); // the RECT starts with the item handle
        UIntPtr n;
        if (!WriteProcessMemory(proc, buf, b, (UIntPtr) 16, out n)) return NA;
        IntPtr res;
        if (SendMessageTimeout(tree, 0x1104, (IntPtr) 1, buf, 0x2, 5000, out res) == IntPtr.Zero) return NA;
        if (res == IntPtr.Zero) return NA; // TVM_GETITEMRECT (text only): FALSE = row not visible
        if (!ReadProcessMemory(proc, buf, b, (UIntPtr) 16, out n)) return NA;
        POINT p; p.X = BitConverter.ToInt32(b, 0); p.Y = BitConverter.ToInt32(b, 4);
        ClientToScreen(tree, ref p);
        return p.X;
    }

    // mods: 1 = Shift, 2 = Ctrl. A step sends 'repeats' messages with wheel delta 'deltas'.
    public static string Run(IntPtr tree, IntPtr scroll, int x, int y, int rowHeight, bool plugin,
            string[] names, int[] deltas, int[] repeats, int[] mods) {
        StringBuilder sb = new StringBuilder();
        ExpectedEvents = 0; Pass = 0; Fail = 0;
        if (!IsWindow(tree) || !IsWindow(scroll)) { sb.AppendLine("ERROR: window does not exist"); Fail = 1; return sb.ToString(); }
        MSG m;
        PeekMessage(out m, IntPtr.Zero, 0, 0, 0); // this thread needs a message queue to attach
        uint pid;
        uint ui = GetWindowThreadProcessId(tree, out pid);
        uint me = GetCurrentThreadId();
        bool attached = AttachThreadInput(me, ui, true);
        sb.AppendLine("attach input " + me + " -> " + ui + " (pid " + pid + "): " + attached
            + (attached ? "" : " error " + Marshal.GetLastWin32Error()));
        IntPtr proc = OpenProcess(0x0438, false, pid); // VM_OPERATION | VM_READ | VM_WRITE | QUERY_INFORMATION
        IntPtr buf = proc == IntPtr.Zero ? IntPtr.Zero : VirtualAllocEx(proc, IntPtr.Zero, (UIntPtr) 64, 0x3000, 0x04);
        if (buf != IntPtr.Zero && buf.ToInt64() >= 0x100000000L) {
            VirtualFreeEx(proc, buf, UIntPtr.Zero, 0x8000); // not addressable by the 32-bit tree view
            buf = IntPtr.Zero;
        }
        sb.AppendLine("row position check: " + (buf != IntPtr.Zero ? "on" : "OFF (error " + Marshal.GetLastWin32Error() + ")"));
        int lines = 3;
        SystemParametersInfo(0x68, 0, ref lines, 0); // SPI_GETWHEELSCROLLLINES
        sb.AppendLine("Windows lines per notch: " + lines + "; row height " + rowHeight + " px; expect "
            + (plugin ? "plugin" : "baseline"));
        sb.AppendLine("before: " + Desk(tree));
        try {
            int[] hs = Bar(scroll, 0), vs = Bar(tree, 1);
            sb.AppendLine("start: h=" + hs[0] + " (max " + MaxPos(hs) + ", page " + hs[3] + ") v=" + vs[0]
                + " (max " + MaxPos(vs) + ") first row x=" + RowX(proc, buf, tree, FirstVisible(tree)));
            bool fits = MaxPos(hs) <= 0;
            if (fits) {
                // nothing to scroll sideways: every step must leave h at 0 (the result file says
                // which trees fit, so an explorer that unexpectedly fits is visible there)
                sb.AppendLine("FITS: the tree is not wider than its view (no sideways scrolling expected)");
            }
            for (int i = 0; i < names.Length; i++) {
                bool shift = (mods[i] & 1) != 0, ctrl = (mods[i] & 2) != 0;
                int[] h0 = Bar(scroll, 0), v0 = Bar(tree, 1);
                int hMax = MaxPos(h0), vMax = MaxPos(v0);
                IntPtr row = FirstVisible(tree);
                int x0 = RowX(proc, buf, tree, row);
                IntPtr sel0 = Caret(tree);
                int expH = h0[0];
                int timeouts = 0;
                long t0 = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
                for (int r = 0; r < repeats[i]; r++) {
                    SetMods(shift, ctrl);
                    int wParam = (deltas[i] << 16) | (shift ? 0x4 : 0) | (ctrl ? 0x8 : 0);
                    int lParam = ((y & 0xFFFF) << 16) | (x & 0xFFFF);
                    IntPtr res;
                    IntPtr ok = SendMessageTimeout(tree, 0x020A, (IntPtr) wParam, (IntPtr) lParam, 0x2, 5000, out res);
                    SetMods(false, false);
                    if (ok == IntPtr.Zero) timeouts++;
                    // what SWT 3.6 does with this message (Widget.sendMouseWheelEvent)
                    int dd = deltas[i] * lines;
                    if ((dd ^ rem) >= 0) dd += rem;
                    rem = dd % 120;
                    int count = dd / 120;
                    if (plugin && shift && !ctrl) {
                        int nh = Math.Max(0, Math.Min(hMax, expH - count * rowHeight));
                        if (nh != expH) ExpectedEvents++; // one scroll bar selection event per move
                        expH = nh;
                    }
                }
                int[] h1 = Bar(scroll, 0), v1 = Bar(tree, 1);
                int x1 = RowX(proc, buf, tree, row);
                bool selSame = Caret(tree) == sel0;
                bool rowsKnown = x0 != NA && x1 != NA;
                bool rowsOk = !rowsKnown || x0 - x1 == h1[0] - h0[0];
                string rows = (rowsKnown ? "rows moved " + (x0 - x1) : "rows n/a") + (selSame ? "" : ", SELECTION CHANGED");
                bool good;
                string want;
                if (shift && !ctrl) {
                    if (plugin) {
                        // sideways only: nothing else in the tree may change
                        good = h1[0] == expH && v1[0] == v0[0] && rowsOk && selSame;
                        want = "h=" + expH + " v=" + v0[0];
                    } else {
                        good = h1[0] == h0[0] && rowsOk; // no sideways scrolling without the plugin
                        want = "h=" + h0[0] + " v=any";
                    }
                } else if (!shift && !ctrl) {
                    // plain wheel: the tree scrolls down / up as before, never sideways
                    bool down = deltas[i] < 0;
                    bool edge = down ? v0[0] >= vMax : v0[0] <= 0;
                    bool vOk = edge ? v1[0] == v0[0] : (down ? v1[0] > v0[0] : v1[0] < v0[0]);
                    good = h1[0] == h0[0] && vOk && rowsOk;
                    want = "h=" + h0[0] + " v" + (edge ? "=" + v0[0] : (down ? ">" : "<") + v0[0]);
                } else {
                    // Ctrl + Shift: Eclipse's own handling, never sideways (vertical result recorded)
                    good = h1[0] == h0[0] && rowsOk;
                    want = "h=" + h0[0] + " v=any";
                }
                if (good) Pass++; else Fail++;
                long t1 = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
                sb.AppendLine(String.Format("{0,2}. {1,-50} expect {2,-14} got h={3,-5} v={4,-4} {5,-36} {6}{7}  [{8}-{9}]",
                    i + 1, names[i], want, h1[0], v1[0], rows, good ? "PASS" : "FAIL",
                    timeouts > 0 ? " (" + timeouts + " messages timed out)" : "", t0, t1));
            }
        } finally {
            SetMods(false, false);
            if (attached) AttachThreadInput(me, ui, false);
            if (buf != IntPtr.Zero) VirtualFreeEx(proc, buf, UIntPtr.Zero, 0x8000);
            if (proc != IntPtr.Zero) CloseHandle(proc);
        }
        sb.AppendLine("after: " + Desk(tree));
        sb.AppendLine("expected horizontal scroll bar selection events: " + ExpectedEvents);
        sb.AppendLine("SUMMARY: " + Pass + " PASS, " + Fail + " FAIL");
        return sb.ToString();
    }
}
"@
$kv = @{}
Get-Content $Target | ForEach-Object { if ($_ -match '^([\w.]+)=(.*)$') { $kv[$matches[1]] = $matches[2] } }
"WHEEL TREE TEST $(Get-Date -Format o) expect=$Expect ($([IntPtr]::Size * 8)-bit PowerShell)" | Set-Content $Out
"target: $((Get-Content $Target) -join '; ')" | Add-Content $Out
if ($kv.ContainsKey('error') -or -not $kv.ContainsKey('count') -or [int]$kv['count'] -eq 0) {
    "ABORT: no target trees" | Add-Content $Out; exit 1
}

# name, wheel delta per message (+120 = one notch up), messages, modifiers (1 Shift, 2 Ctrl)
$steps = @(
    @('Shift + wheel down x1',                          -120,   1, 1),
    @('Shift + wheel down x2',                          -120,   2, 1),
    @('Shift + wheel up x1',                             120,   1, 1),
    @('Shift + wheel up x10 (stops at left edge)',       120,  10, 1),
    @('Shift + fine wheel down 6 x 1/3 notch',           -40,   6, 1),
    @('Shift + wheel down x100 (stops at right edge)',  -120, 100, 1),
    @('Shift + wheel up x100',                           120, 100, 1),
    @('wheel down x1 (no Shift: scrolls down)',         -120,   1, 0),
    @('wheel up x1 (no Shift: scrolls up)',              120,   1, 0),
    @('Ctrl+Shift + wheel down x1',                     -120,   1, 3),
    @('Ctrl+Shift + wheel up x1',                        120,   1, 3),
    @('Shift + wheel down x8 (kept for the screenshot)', -120,  8, 1)
)
$names = [string[]]@($steps | ForEach-Object { $_[0] })
$deltas = [int[]]@($steps | ForEach-Object { $_[1] })
$repeats = [int[]]@($steps | ForEach-Object { $_[2] })
$mods = [int[]]@($steps | ForEach-Object { $_[3] })
$pass = 0; $fail = 0
for ($i = 0; $i -lt [int]$kv['count']; $i++) {
    $k = "t$i."
    $owner = if ($kv["${k}hwnd"] -eq $kv["${k}scrollHwnd"]) { "the tree itself" } else { "SWT's extra window around the tree" }
    if ($kv["${k}hVisible"] -ne 'true') { $owner += " (no horizontal scroll bar showing)" }
    "" | Add-Content $Out
    "== t$i $($kv["${k}view"]): ownerDraw=$($kv["${k}ownerDraw"]) columns=$($kv["${k}columns"]) width=$($kv["${k}width"]) scroll bar owner: $owner" | Add-Content $Out
    $report = [ShiftWheelTreeTest]::Run([IntPtr][long]$kv["${k}hwnd"], [IntPtr][long]$kv["${k}scrollHwnd"],
        [int]$kv["${k}x"], [int]$kv["${k}y"], [int]$kv["${k}lineHeight"], ($Expect -eq 'plugin'),
        $names, $deltas, $repeats, $mods)
    $report | Add-Content $Out
    "EXPECTED_EVENTS t$i=$([ShiftWheelTreeTest]::ExpectedEvents)" | Add-Content $Out
    $pass += [ShiftWheelTreeTest]::Pass; $fail += [ShiftWheelTreeTest]::Fail
}
"" | Add-Content $Out
"TOTAL: $pass PASS, $fail FAIL" | Add-Content $Out
