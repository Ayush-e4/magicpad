# Launch video

The MagicPad launch film: a 72-second, 1080p sample cut, without sound for now. Music and a
voiceover come later, and [SCRIPT.md](SCRIPT.md) has the draft voiceover.

The video is attached to the [0.3.0 release](https://github.com/Ayush-e4/magicpad/releases/tag/v0.3.0)
as `MagicPad-demo.mp4`.

## How it's made

- **`site/film.html` and `site/film.js`:** the whole film is one page. `window.seek(t)` draws the
  frame at `t` seconds, so any moment can be rendered on its own.
- **Phone footage:** real `adb shell screenrecord` clips of the app, played inside a CSS phone
  mockup. The gesture scene uses a screenshot of the real pad, with animated fingertips.
- **Mac footage:** used only as a background, blurred until nothing on it can be read.
- **`tools/render.py`:** opens the page in Playwright, seeks to every frame, screenshots it,
  and pipes the frames to ffmpeg.
- **`tools/touch.py`:** plays real multi-finger touches on the phone through Android's
  `uinput` tool, a virtual touchscreen that needs no root. It was used to drive the app for
  the recordings.

## Rendering

You need ffmpeg and Python with Playwright (`pip install playwright && playwright install chromium`).

```sh
cd video
tools/extract.sh                                # recordings -> image sequences (needs footage/)
python tools/render.py --stills 5 14 35 50 70   # contact sheet of single moments -> out/stills.png
python tools/render.py                          # the whole film -> out/magicpad-sample-silent.mp4
```

The raw recordings (`footage/`), the extracted frames (`site/frames/`, `site/bg/`) and the renders
(`out/`) are not in the repo. They are large, and the Mac recording shows a whole desktop.
