"""Scripted multi-finger touches for the MagicPad demo, played on the phone through
Android's `uinput` tool (a virtual touchscreen, no root needed).

    python touch.py tap 540 2211            # one tap, in portrait screen pixels
    python touch.py script gestures.py      # a gesture script; `p` is the Player, e.g. p.swipe(...)

`Live` keeps one virtual touchscreen open and streams gestures to it, and `goto` steers the
Mac pointer to a point by reading where it is and correcting, which is how the demo set up
windows on the Mac without anyone touching it. The command line refuses to touch anything
unless MagicPad is the app in front; check `foreground()` yourself before using `Live`.

Coordinates are portrait (natural) screen pixels, 1080 x 2340. Gesture helpers that run on
the landscape pad take landscape pixels (2340 x 1080) and convert them with `rot`.
"""
import json
import math
import os
import shutil
import subprocess
import sys
import tempfile

ADB = os.environ.get("ADB") or shutil.which("adb") or os.path.expanduser("~/Library/Android/sdk/platform-tools/adb")
W, H = 1080, 2340
HZ = 120
DT = 1000 / HZ

REGISTER = {
    "id": 1, "command": "register", "name": "MagicPad Demo Touch", "vid": 6353, "pid": 45056, "bus": "usb",
    "configuration": [
        {"type": 100, "data": [1, 3]},             # EV_KEY, EV_ABS
        {"type": 101, "data": [330, 325]},         # BTN_TOUCH, BTN_TOOL_FINGER
        {"type": 103, "data": [47, 48, 53, 54, 57]},  # SLOT, TOUCH_MAJOR, POSITION_X/Y, TRACKING_ID
        {"type": 110, "data": [1]},                # INPUT_PROP_DIRECT
    ],
    "abs_info": [
        {"code": 47, "info": {"value": 0, "minimum": 0, "maximum": 9, "fuzz": 0, "flat": 0, "resolution": 0}},
        {"code": 48, "info": {"value": 0, "minimum": 0, "maximum": 255, "fuzz": 0, "flat": 0, "resolution": 0}},
        {"code": 53, "info": {"value": 0, "minimum": 0, "maximum": W - 1, "fuzz": 0, "flat": 0, "resolution": 0}},
        {"code": 54, "info": {"value": 0, "minimum": 0, "maximum": H - 1, "fuzz": 0, "flat": 0, "resolution": 0}},
        {"code": 57, "info": {"value": 0, "minimum": 0, "maximum": 65535, "fuzz": 0, "flat": 0, "resolution": 0}},
    ],
}


class Player:
    """Collects frames (lists of finger positions) and turns them into uinput commands."""

    def __init__(self, rotation=0):
        self.cmds = [REGISTER, {"id": 1, "command": "delay", "duration": 1200}]
        self.down = 0
        self.next_id = 1
        self.rotation = rotation  # 1 or 3 when the pad is in landscape

    # --- coordinates ---------------------------------------------------------------
    def rot(self, x, y):
        """Landscape pad pixels (2340 x 1080) -> portrait panel pixels."""
        if self.rotation == 1:
            return (W - 1 - y, x)
        if self.rotation == 3:
            return (y, H - 1 - x)
        return (x, y)

    # --- low level -------------------------------------------------------------------
    def frame(self, pts, ms=DT, landscape=False):
        if landscape:
            pts = [self.rot(x, y) for x, y in pts]
        ev = []
        for i in range(self.down - 1, len(pts) - 1, -1):
            ev += [3, 47, i, 3, 57, -1]
        for i, (x, y) in enumerate(pts):
            ev += [3, 47, i]
            if i >= self.down:
                ev += [3, 57, self.next_id, 3, 48, 10]
                self.next_id += 1
            ev += [3, 53, int(max(0, min(W - 1, x))), 3, 54, int(max(0, min(H - 1, y)))]
        if self.down == 0 and pts:
            ev += [1, 330, 1, 1, 325, 1]
        elif self.down and not pts:
            ev += [1, 330, 0, 1, 325, 0]
        ev += [0, 0, 0]
        self.cmds.append({"id": 1, "command": "inject", "events": ev})
        self.down = len(pts)
        self.wait(ms)

    def wait(self, ms):
        if ms > 0:
            self.cmds.append({"id": 1, "command": "delay", "duration": int(round(ms))})

    def up(self, pause=0):
        if self.down:
            self.frame([], ms=pause)

    # --- gestures ------------------------------------------------------------------------
    def path(self, fn, ms, landscape=True, ease=True):
        """fn(t) -> list of finger points, t from 0 to 1, for `ms` milliseconds."""
        n = max(2, int(ms / DT))
        for k in range(n + 1):
            t = k / n
            if ease:
                t = 0.5 - 0.5 * math.cos(math.pi * t)
            self.frame(fn(t), landscape=landscape)

    def tap(self, x, y, landscape=False, fingers=1, gap=110):
        pts = spread(x, y, fingers, gap)
        self.frame(pts, ms=70, landscape=landscape)
        self.up(0)

    def swipe(self, x0, y0, x1, y1, ms, fingers=1, gap=110, ease=True, landscape=True, hold=0):
        def at(t):
            return spread(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, fingers, gap)
        self.frame(at(0), ms=40 + hold, landscape=landscape)
        self.path(at, ms, landscape=landscape, ease=ease)
        self.up(0)

    def flick(self, x, y, dx, dy, ms=160, fingers=2, gap=120):
        """A quick swipe that lifts while still moving, so momentum carries on."""
        def at(t):
            return spread(x + dx * t, y + dy * t, fingers, gap)
        self.frame(at(0), ms=30, landscape=True)
        self.path(at, ms, landscape=True, ease=False)
        self.up(0)

    def pinch(self, x, y, r0, r1, ms, angle=0.6):
        def at(t):
            r = r0 + (r1 - r0) * t
            return [(x - r * math.cos(angle), y + r * math.sin(angle)),
                    (x + r * math.cos(angle), y - r * math.sin(angle))]
        self.frame(at(0), ms=40, landscape=True)
        self.path(at, ms, landscape=True)
        self.up(0)

    def jsonl(self):
        self.up(0)
        self.wait(400)
        return "\n".join(json.dumps(c, separators=(",", ":")) for c in self.cmds) + "\n"

    def play(self):
        with tempfile.NamedTemporaryFile("w", suffix=".jsonl", delete=False) as f:
            f.write(self.jsonl())
        subprocess.run([ADB, "push", f.name, "/data/local/tmp/play.jsonl"], check=True, capture_output=True)
        subprocess.run([ADB, "shell", "uinput - < /data/local/tmp/play.jsonl"], check=True)


def spread(x, y, n, gap):
    """n fingertips in a gentle arc around (x, y), side by side along x."""
    return [(x + (i - (n - 1) / 2) * gap, y + (18 if 0 < i < n - 1 else 0)) for i in range(n)]


def foreground():
    out = subprocess.run([ADB, "shell", "dumpsys activity activities | grep -m1 topResumedActivity"],
                         capture_output=True, text=True).stdout
    return out


def rotation():
    out = subprocess.run([ADB, "shell", "dumpsys input | grep -m1 'Viewport INTERNAL'"],
                         capture_output=True, text=True).stdout
    return int(out.split("orientation=")[1].split(",")[0]) if "orientation=" in out else 0


def require_magicpad():
    fg = foreground()
    if "app.magicpad" not in fg:
        sys.exit(f"MagicPad is not in front, not touching anything: {fg.strip()}")


if __name__ == "__main__":
    cmd = sys.argv[1]
    require_magicpad()
    if cmd == "tap":
        p = Player()
        p.tap(float(sys.argv[2]), float(sys.argv[3]))
        p.play()
    elif cmd == "script":
        p = Player(rotation())
        exec(open(sys.argv[2]).read(), {"p": p, "math": math})
        p.play()


class Live(Player):
    """One virtual touchscreen kept open; gestures are streamed and run right away."""

    def __init__(self, rotation=1):
        super().__init__(rotation)
        self.proc = subprocess.Popen([ADB, "shell", "uinput -"], stdin=subprocess.PIPE, text=True)
        self.sent = 0
        self.flush(wait=True)

    def flush(self, wait=True):
        import time
        cmds = self.cmds[self.sent:]
        self.sent = len(self.cmds)
        total = sum(c.get("duration", 0) for c in cmds if c["command"] == "delay")
        for c in cmds:
            self.proc.stdin.write(json.dumps(c, separators=(",", ":")) + "\n")
        self.proc.stdin.flush()
        if wait:
            time.sleep(total / 1000 + 0.15)

    def close(self):
        self.up(0)
        self.flush()
        self.proc.stdin.close()
        self.proc.wait()


def pointer():
    """The Mac pointer, top-left origin."""
    out = subprocess.run(["osascript", "-l", "JavaScript", "-e",
                          'ObjC.import("AppKit"); var p=$.NSEvent.mouseLocation; p.x+","+p.y'],
                         capture_output=True, text=True).stdout.strip()
    x, y = map(float, out.split(","))
    return x, 1080 - y


def goto(live, tx, ty, tol=6, tries=8):
    """Steer the Mac pointer to (tx, ty) with slow one-finger drags on the pad."""
    gain = 0.75  # pointer points per phone pixel, refined as we go
    for _ in range(tries):
        x, y = pointer()
        ex, ey = tx - x, ty - y
        if abs(ex) <= tol and abs(ey) <= tol:
            return True
        dx, dy = ex / gain, ey / gain
        # Keep strokes on the pad: at most 1400 x 700 phone pixels per stroke.
        s = max(1, abs(dx) / 1400, abs(dy) / 700)
        dx, dy = dx / s, dy / s
        cx, cy = 1170 - dx / 2, 560 - dy / 2
        ms = max(250, math.hypot(dx, dy) * 1.2)
        live.swipe(cx, cy, cx + dx, cy + dy, ms)
        live.flush()
        nx, ny = pointer()
        moved = math.hypot(nx - x, ny - y)
        if moved > 3:
            gain = max(0.1, min(3.0, moved / math.hypot(dx, dy)))
    return False
