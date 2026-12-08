#!/usr/bin/env python3
"""Feed carousels (1080×1350, 4:5) for Instagram and Facebook, cut from the clips' scenes.

  python3 stills.py <clip> [<clip> ...]

For each scene it captures the settled frame (captions hidden), crops 4:5 around the content,
and adds a "swipe" pill to the first slide. Output: carousels/<clip>/<n>.png
"""
import re
import shutil
import subprocess
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
CLI = Path.home() / ".claude/skills/hyperframes/scripts/plugin-cli.mjs"
FONT = HERE / "coins/assets/fonts/plex_thai_looped_600.ttf"
CROP_TOP = 170
SWIPE = {"coins": "ปัดดูคำตอบ  →", "siamsi3": "ปัดดูคำทำนาย  →", "howto": "ปัดดูทั้ง 3 ข้อ  →", "pick4": "ปัดดูคำตอบ  →"}


def scene_frames(index_html):
    """(scene id, time to capture) for every scene host, in order."""
    out = []
    for m in re.finditer(r'<div id="(\w+)" data-composition-id="\1" data-composition-src="compositions/\1.html"\s+'
                         r'data-start="([\d.]+)" data-duration="([\d.]+)"', index_html):
        sid, start, dur = m.group(1), float(m.group(2)), float(m.group(3))
        if sid == "captions":
            continue
        # the first scene is the hook: take it early, before its own "pick" animation
        t = start + 1.0 if not out else start + dur - 0.25
        out.append((sid, round(t, 2)))
    return out


def pill(img, text):
    d = ImageDraw.Draw(img)
    f = ImageFont.truetype(str(FONT), 46)
    w = d.textlength(text, font=f)
    x0, y0 = (img.width - w) / 2 - 44, 1190
    d.rounded_rectangle((x0, y0, x0 + w + 88, y0 + 96), radius=48, fill=(255, 244, 218))
    d.text((x0 + 44, y0 + 16), text, font=f, fill=(168, 50, 42))


def build(clip):
    src = HERE / clip
    work = HERE / ".stills" / clip
    if work.exists():
        shutil.rmtree(work)
    shutil.copytree(src, work, ignore=shutil.ignore_patterns(".voice", "renders", ".hyperframes"))
    index = (work / "index.html").read_text()
    # hide captions and mute the scroll-zoom on the background so slides match each other
    index = index.replace('data-track-kind="captions"', 'data-track-kind="captions" data-hidden')
    index = re.sub(r'tl\.fromTo\("#bg".*?\n', "", index)
    (work / "index.html").write_text(index)
    frames = scene_frames(index)
    times = ",".join(str(t) for _, t in frames)
    shots = work / "shots"
    subprocess.run(["node", str(CLI), "snapshot", "--at", times, "--no-end", "-o", str(shots)], cwd=work,
                   check=True, capture_output=True)
    out = HERE / "carousels" / clip
    out.mkdir(parents=True, exist_ok=True)
    for old in out.glob("*.png"):
        old.unlink()
    pngs = sorted(shots.glob("frame-*.png"))
    for i, (png, (sid, _)) in enumerate(zip(pngs, frames), 1):
        im = Image.open(png).convert("RGB").crop((0, CROP_TOP, 1080, CROP_TOP + 1350))
        if i == 1 and clip in SWIPE:
            pill(im, SWIPE[clip])
        im.save(out / f"{i:02d}-{sid}.png")
    print(clip, "→", len(pngs), "slides")


if __name__ == "__main__":
    for c in sys.argv[1:]:
        build(c)
