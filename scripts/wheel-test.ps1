# Shift + wheel test, outside side. Reads the editor text's window handle and metrics from
# -Target (written by the test plugin's WheelTarget) and sends real WM_MOUSEWHEEL messages to
# that window, the same message Windows sends for the mouse wheel. Shift / Ctrl are held only
# for the test Eclipse's UI thread: this script attaches to that thread's input state
# (AttachThreadInput) and sets the key state there (SetKeyboardState), so no key press reaches
# any other program and the mouse pointer is not moved.
# After every step the native scroll bar positions (GetScrollInfo) are compared with the
# expected result. -Expect plugin = Shift+wheel plugin installed, baseline = not installed.
param(
    [Parameter(Mandatory = $true)][string]$Target,
    [Parameter(Mandatory = $true)][string]$Out,
    [ValidateSet('plugin', 'baseline')][string]$Expect = 'plugin'
)
Add-Type @"
using System;
using System.Runtime.InteropServices;
using System.Text;

public static class ShiftWheelTest {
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

    [StructLayout(LayoutKind.Sequential)]
    public struct SCROLLINFO { public uint cbSize; public uint fMask; public int nMin; public int nMax; public uint nPage; public int nPos; public int nTrackPos; }
    [StructLayout(LayoutKind.Sequential)]
    public struct MSG { public IntPtr hwnd; public uint message; public IntPtr wParam; public IntPtr lParam; public uint time; public int x; public int y; }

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

    // mods: 1 = Shift, 2 = Ctrl. A step sends 'repeats' messages with wheel delta 'deltas'.
    public static string Run(IntPtr hwnd, int x, int y, int lineHeight, int vIncrement, bool plugin,
            string[] names, int[] deltas, int[] repeats, int[] mods) {
        StringBuilder sb = new StringBuilder();
        if (!IsWindow(hwnd)) { sb.AppendLine("ERROR: window " + hwnd + " does not exist"); return sb.ToString(); }
        MSG m;
        PeekMessage(out m, IntPtr.Zero, 0, 0, 0); // this thread needs a message queue to attach
        uint pid;
        uint ui = GetWindowThreadProcessId(hwnd, out pid);
        uint me = GetCurrentThreadId();
        bool attached = AttachThreadInput(me, ui, true);
        sb.AppendLine("attach input " + me + " -> " + ui + " (pid " + pid + "): " + attached
            + (attached ? "" : " error " + Marshal.GetLastWin32Error()));
        int lines = 3;
        SystemParametersInfo(0x68, 0, ref lines, 0); // SPI_GETWHEELSCROLLLINES
        sb.AppendLine("Windows lines per notch: " + lines + "; line height " + lineHeight
            + " px; vertical increment " + vIncrement + " px; expect " + (plugin ? "plugin" : "baseline"));
        int pass = 0, fail = 0;
        try {
            int[] hs = Bar(hwnd, 0), vs = Bar(hwnd, 1);
            sb.AppendLine("start: h=" + hs[0] + " (max " + MaxPos(hs) + ") v=" + vs[0] + " (max " + MaxPos(vs) + ")");
            int rem = 0; // SWT's wheel remainder (Display.scrollRemainder), simulated
            for (int i = 0; i < names.Length; i++) {
                bool shift = (mods[i] & 1) != 0, ctrl = (mods[i] & 2) != 0;
                int[] h0 = Bar(hwnd, 0), v0 = Bar(hwnd, 1);
                int hMax = MaxPos(h0), vMax = MaxPos(v0);
                int expH = h0[0], expV = v0[0];
                int timeouts = 0;
                for (int r = 0; r < repeats[i]; r++) {
                    SetMods(shift, ctrl);
                    int wParam = (deltas[i] << 16) | (shift ? 0x4 : 0) | (ctrl ? 0x8 : 0);
                    int lParam = ((y & 0xFFFF) << 16) | (x & 0xFFFF);
                    IntPtr res;
                    IntPtr ok = SendMessageTimeout(hwnd, 0x020A, (IntPtr) wParam, (IntPtr) lParam, 0x2, 5000, out res);
                    SetMods(false, false);
                    if (ok == IntPtr.Zero) timeouts++;
                    // what SWT 3.6 does with this message (Widget.sendMouseWheelEvent)
                    int dd = deltas[i] * lines;
                    if ((dd ^ rem) >= 0) dd += rem;
                    rem = dd % 120;
                    int count = dd / 120;
                    if (shift && !ctrl) {
                        if (plugin) expH = Math.Max(0, Math.Min(hMax, expH - count * lineHeight));
                    } else if (!shift && !ctrl) {
                        expV = Math.Max(0, Math.Min(vMax, expV - vIncrement * deltas[i] * lines / 120));
                    }
                }
                int[] h1 = Bar(hwnd, 0), v1 = Bar(hwnd, 1);
                bool good;
                string want;
                if (ctrl && vMax == 0) {
                    // the whole file fits on screen: there is no page to scroll to
                    good = h1[0] == h0[0] && v1[0] == v0[0];
                    want = "h=" + h0[0] + " v=" + v0[0] + " (fits)";
                } else if (ctrl) {
                    // Eclipse's own Ctrl + wheel scrolls a page: only check it still does, sideways stays
                    bool down = deltas[i] < 0;
                    good = h1[0] == h0[0] && (down ? v1[0] > v0[0] : v1[0] < v0[0]);
                    want = "h=" + h0[0] + " v" + (down ? ">" : "<") + v0[0];
                } else {
                    good = h1[0] == expH && v1[0] == expV;
                    want = "h=" + expH + " v=" + expV;
                }
                if (good) pass++; else fail++;
                sb.AppendLine(String.Format("{0,2}. {1,-50} expect {2,-14} got h={3,-5} v={4,-5} {5}{6}",
                    i + 1, names[i], want, h1[0], v1[0], good ? "PASS" : "FAIL",
                    timeouts > 0 ? " (" + timeouts + " messages timed out)" : ""));
            }
        } finally {
            SetMods(false, false);
            if (attached) AttachThreadInput(me, ui, false);
        }
        sb.AppendLine("SUMMARY: " + pass + " PASS, " + fail + " FAIL");
        return sb.ToString();
    }
}
"@
$kv = @{}
Get-Content $Target | ForEach-Object { if ($_ -match '^(\w+)=(.*)$') { $kv[$matches[1]] = $matches[2] } }
"WHEEL TEST $(Get-Date -Format o) expect=$Expect" | Set-Content $Out
"target: $((Get-Content $Target) -join '; ')" | Add-Content $Out
if ($kv.ContainsKey('error') -or -not $kv.ContainsKey('hwnd')) { "ABORT: no target window" | Add-Content $Out; exit 1 }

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
    @('Ctrl+Shift + wheel down x1 (Eclipse page down)', -120,   1, 3),
    @('Ctrl+Shift + wheel up x1 (Eclipse page up)',      120,   1, 3),
    @('Shift + wheel down x8 (kept for the screenshot)', -120,  8, 1)
)
$names = [string[]]@($steps | ForEach-Object { $_[0] })
$deltas = [int[]]@($steps | ForEach-Object { $_[1] })
$repeats = [int[]]@($steps | ForEach-Object { $_[2] })
$mods = [int[]]@($steps | ForEach-Object { $_[3] })
$report = [ShiftWheelTest]::Run([IntPtr][long]$kv['hwnd'], [int]$kv['x'], [int]$kv['y'],
    [int]$kv['lineHeight'], [int]$kv['vIncrement'], ($Expect -eq 'plugin'), $names, $deltas, $repeats, $mods)
$report | Add-Content $Out
