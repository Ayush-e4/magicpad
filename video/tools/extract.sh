#!/bin/sh
# Turns the raw recordings in video/footage/ into the image sequences film.html plays.
# (The page is drawn in Playwright's Chromium, which can't decode H.264, so the clips
# become 30 fps JPEG sequences.) The recordings themselves are not in the repo.
#
#   footage/phone-onboarding-tabs-settings.mp4   adb screenrecord: first launch, setup, tabs, Settings
#   footage/phone-pairing.mp4                    adb screenrecord: Pair and start, the code screen
#   footage/mac-pair.mov                         screencapture -v of the Mac; only used heavily blurred
set -e
cd "$(dirname "$0")/.."
F=footage
S=site
mkdir -p $S/frames/onb $S/frames/pair $S/bg
ffmpeg -v error -y -i $F/phone-onboarding-tabs-settings.mp4 -t 100 -vf "fps=30,scale=720:-2" -q:v 3 $S/frames/onb/%05d.jpg
ffmpeg -v error -y -i $F/phone-pairing.mp4 -t 14 -vf "fps=30,scale=720:-2" -q:v 3 $S/frames/pair/%05d.jpg
# Blurred until nothing on the Mac screen can be read.
ffmpeg -v error -y -i $F/mac-pair.mov -t 10 -vf "fps=15,scale=960:540,gblur=sigma=28,eq=brightness=-0.08:saturation=1.3" -q:v 4 $S/bg/%04d.jpg
echo "frames: $(ls $S/frames/onb | wc -l) onboarding, $(ls $S/frames/pair | wc -l) pairing, $(ls $S/bg | wc -l) background"
