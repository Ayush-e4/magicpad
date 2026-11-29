"""Render video/site/film.html frame by frame (Playwright + ffmpeg).

    python render.py --stills 1 5 9 14 ...     # contact sheet of single moments -> out/stills.png
    python render.py --fps 30                  # whole film -> out/magicpad-sample.mp4
"""
import argparse
import subprocess
from pathlib import Path

from playwright.sync_api import sync_playwright

SITE = Path(__file__).resolve().parent.parent / "site"
OUT = Path(__file__).resolve().parent.parent / "out"
OUT.mkdir(exist_ok=True)

ap = argparse.ArgumentParser()
ap.add_argument("--fps", type=int, default=30)
ap.add_argument("--start", type=float, default=0.0)
ap.add_argument("--end", type=float, default=None)
ap.add_argument("--out", default=str(OUT / "magicpad-sample-silent.mp4"))
ap.add_argument("--stills", type=float, nargs="*")
a = ap.parse_args()

with sync_playwright() as p:
    b = p.chromium.launch(args=["--force-color-profile=srgb"])
    page = b.new_page(viewport={"width": 1920, "height": 1080})
    page.goto((SITE / "film.html").as_uri())
    page.evaluate("document.fonts.ready")
    page.wait_for_function("window.seek !== undefined")
    page.wait_for_timeout(500)
    total = page.evaluate("window.DURATION")

    def shot(t, **kw):
        page.evaluate("t => window.seek(t)", t)
        page.evaluate("() => new Promise(r => requestAnimationFrame(() => requestAnimationFrame(r)))")
        return page.screenshot(**kw)

    if a.stills is not None:
        files = []
        for t in a.stills:
            f = OUT / f"still-{t:06.2f}.png"
            shot(t, path=str(f))
            files.append(f)
        n, cols = len(files), 4
        rows = (n + cols - 1) // cols
        inputs = [x for f in files for x in ("-i", str(f))]
        scale = "".join(f"[{k}:v]scale=640:360[s{k}];" for k in range(n))
        pad = "".join(f"color=black:640x360:d=1[e{k}];" for k in range(n, rows * cols))
        layout = "|".join(f"{(k % cols) * 640}_{(k // cols) * 360}" for k in range(rows * cols))
        streams = "".join(f"[s{k}]" for k in range(n)) + "".join(f"[e{k}]" for k in range(n, rows * cols))
        subprocess.run(["ffmpeg", "-y", "-v", "error", *inputs, "-filter_complex",
                        f"{scale}{pad}{streams}xstack=inputs={rows * cols}:layout={layout}",
                        "-frames:v", "1", str(OUT / "stills.png")], check=True)
        for f in files:
            f.unlink()
        print(OUT / "stills.png")
    else:
        end = a.end if a.end is not None else total
        frames = int(round((end - a.start) * a.fps))
        enc = subprocess.Popen(["ffmpeg", "-y", "-v", "error", "-f", "image2pipe", "-framerate", str(a.fps),
                                "-c:v", "mjpeg", "-i", "-", "-c:v", "libx264", "-preset", "medium", "-crf", "16",
                                "-pix_fmt", "yuv420p", "-movflags", "+faststart", a.out], stdin=subprocess.PIPE)
        for i in range(frames):
            enc.stdin.write(shot(a.start + i / a.fps, type="jpeg", quality=94))
            if i % 150 == 0:
                print(f"{i}/{frames}", flush=True)
        enc.stdin.close()
        enc.wait()
        print(a.out)
    b.close()
