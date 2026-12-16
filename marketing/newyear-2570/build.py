#!/usr/bin/env python3
"""Builds the three promo clips from spec.py.

  python3 build.py scratch <clip>          make a scratch voice with macOS Kanya, one file per line
  python3 build.py real <clip> <file.wav>  use a recording: lines read in order, split on pauses
  python3 build.py gemini <clip>           use per-line Gemini TTS files from <clip>/.voice/gemini
  python3 build.py html <clip>             write index.html, scenes and captions from timings.json

clip = coins | pick4 | whatis | all
"""
import json
import re
import shutil
import subprocess
import sys
from pathlib import Path

from spec import CLIPS

HERE = Path(__file__).resolve().parent
SHARED = HERE / "_shared"
HEXAGRAMS = HERE.parents[1] / "frontend/core/data/src/commonMain/composeResources/files/hexagrams.json"
LEAD = 0.3      # silence before the first word
GAP = 0.28      # pause between scratch lines
TAIL = 1.4      # hold after the last word

FONTS = """@font-face { font-family: Charm; src: url('assets/fonts/charm_700.ttf'); font-weight: 700; }
    @font-face { font-family: PlexThai; src: url('assets/fonts/plex_thai_looped_400.ttf'); font-weight: 400; }
    @font-face { font-family: PlexThai; src: url('assets/fonts/plex_thai_looped_600.ttf'); font-weight: 600; }"""


def run(*args):
    return subprocess.run(args, check=True, capture_output=True, text=True).stdout


def duration(path):
    return float(run("ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(path)))


# ---------------------------------------------------------------- voice

def scratch(name):
    def make(lid, say, out):
        run("say", "-v", "Kanya", "-r", "200", "-o", str(out), say)
    from_lines(name, make, ".aiff", "scratch: macOS Kanya")


def gemini(name, voice="Sulafat"):
    """Per-line files made by the media-use audio engine in <clip>/.voice/gemini/assets/voice/<id>.wav."""
    src = HERE / name / ".voice" / "gemini" / "assets" / "voice"
    def make(lid, say, out):
        shutil.copy(src / f"{lid}.wav", out)
    from_lines(name, make, ".src.wav", f"Gemini TTS gemini-3.8-flash-tts, voice {voice}")


def from_lines(name, make, ext, source):
    clip, d = CLIPS[name], HERE / name
    work = d / ".voice"
    work.mkdir(exist_ok=True)
    parts, timings, t = [], {}, LEAD
    silence = work / "gap.wav"
    run("ffmpeg", "-y", "-loglevel", "error", "-f", "lavfi", "-i", "anullsrc=r=44100:cl=mono", "-t", str(GAP), str(silence))
    lead = work / "lead.wav"
    run("ffmpeg", "-y", "-loglevel", "error", "-f", "lavfi", "-i", "anullsrc=r=44100:cl=mono", "-t", str(LEAD), str(lead))
    parts.append(lead)
    for lid, say, _ in clip["lines"]:
        aiff, wav = work / f"{lid}{ext}", work / f"{lid}.wav"
        make(lid, say, aiff)
        # trim the synthesiser's own leading/trailing silence
        run("ffmpeg", "-y", "-loglevel", "error", "-i", str(aiff), "-af",
            "silenceremove=start_periods=1:start_threshold=-45dB,areverse,silenceremove=start_periods=1:start_threshold=-45dB,areverse",
            "-ar", "44100", "-ac", "1", str(wav))
        dur = duration(wav)
        timings[lid] = {"start": round(t, 3), "end": round(t + dur, 3)}
        parts += [wav, silence]
        t += dur + GAP
    write_voice(d, parts, timings, source)


def real(name, src):
    """A recording of every line in order. Lines are found as speech runs between pauses."""
    clip, d = CLIPS[name], HERE / name
    n = len(clip["lines"])
    log = subprocess.run(["ffmpeg", "-i", src, "-af", "silencedetect=noise=-38dB:d=0.35", "-f", "null", "-"],
                         capture_output=True, text=True).stderr
    starts = [float(x) for x in re.findall(r"silence_start: ([\d.]+)", log)]
    ends = [float(x) for x in re.findall(r"silence_end: ([\d.]+)", log)]
    total = duration(src)
    # speech runs = gaps between silences
    runs, cur = [], 0.0
    for s, e in zip(starts, ends + [total]):
        if s - cur > 0.15:
            runs.append([cur, s])
        cur = e
    if total - cur > 0.15:
        runs.append([cur, total])
    # merge the closest runs until there is one per line (pauses inside a line are shorter)
    while len(runs) > n:
        gaps = [runs[i + 1][0] - runs[i][1] for i in range(len(runs) - 1)]
        i = gaps.index(min(gaps))
        runs[i] = [runs[i][0], runs[i + 1][1]]
        del runs[i + 1]
    if len(runs) != n:
        sys.exit(f"found {len(runs)} spoken parts but the script has {n} lines: leave a clear pause (~1 s) between lines")
    work = d / ".voice"
    work.mkdir(exist_ok=True)
    pad = 0.08
    parts, timings, t = [], {}, LEAD
    lead = work / "lead.wav"
    run("ffmpeg", "-y", "-loglevel", "error", "-f", "lavfi", "-i", "anullsrc=r=44100:cl=mono", "-t", str(LEAD), str(lead))
    gap = work / "gap.wav"
    run("ffmpeg", "-y", "-loglevel", "error", "-f", "lavfi", "-i", "anullsrc=r=44100:cl=mono", "-t", str(GAP), str(gap))
    parts.append(lead)
    for (lid, _, _), (a, b) in zip(clip["lines"], runs):
        a, b = max(0, a - pad), min(total, b + pad)
        wav = work / f"{lid}.wav"
        run("ffmpeg", "-y", "-loglevel", "error", "-i", src, "-ss", f"{a:.3f}", "-to", f"{b:.3f}", "-ar", "44100", "-ac", "1", str(wav))
        dur = duration(wav)
        timings[lid] = {"start": round(t + pad, 3), "end": round(t + dur - pad, 3)}
        parts += [wav, gap]
        t += dur + GAP
    write_voice(d, parts, timings, f"recording: {Path(src).name}")


def write_voice(d, parts, timings, source):
    lst = d / ".voice" / "list.txt"
    lst.write_text("".join(f"file '{p}'\n" for p in parts))
    (d / "assets").mkdir(exist_ok=True)
    out = d / "assets" / "voice.wav"
    run("ffmpeg", "-y", "-loglevel", "error", "-f", "concat", "-safe", "0", "-i", str(lst),
        "-af", "loudnorm=I=-16:TP=-1.5:LRA=11", "-ar", "44100", "-ac", "1", str(out))
    (d / "timings.json").write_text(json.dumps({"source": source, "lines": timings}, ensure_ascii=False, indent=2))
    print(f"{d.name}: voice {duration(out):.1f}s ({source})")


# ---------------------------------------------------------------- html

def hexlines(pattern, height, gap, rows=6):
    """pattern is bottom→top, 1 = yang. Written bottom-first so a stagger builds upward."""
    out = []
    for i, ch in enumerate(pattern):
        top = (rows - 1 - i) * (height + gap) + (gap if rows == 6 else 0)
        spans = '<span style="width:100%"></span>' if ch == "1" else '<span style="width:43%"></span><span style="width:43%"></span>'
        out.append(f'<div class="ln" style="top:{top}px">{spans}</div>')
    return "".join(out)


def fill(template, values):
    return re.sub(r"\{\{(\w+)\}\}", lambda m: str(values[m.group(1)]), template)


def caption_groups(lines, timings):
    groups = []
    for lid, _, cap in lines:
        t = timings[lid]
        parts = [p.strip() for p in cap.split("|") if p.strip()]
        weights = [max(1, len(p.replace(" ", ""))) for p in parts]
        span, acc = t["end"] - t["start"], 0
        for p, w in zip(parts, weights):
            a = t["start"] + span * acc / sum(weights)
            acc += w
            b = t["start"] + span * acc / sum(weights)
            groups.append((p, a, b))
    return groups


def captions_html(groups):
    divs, tweens = [], []
    for i, (text, a, b) in enumerate(groups):
        nxt = groups[i + 1][1] if i + 1 < len(groups) else b + 0.4
        end = min(max(b + 0.1, a + 0.5), nxt) if nxt > a else b
        gid = f"cap-g{i}"
        base = sum(1 for ch in text if not ("\u0e31" == ch or "\u0e34" <= ch <= "\u0e3a" or "\u0e47" <= ch <= "\u0e4e"))
        size = int(min(48, 600 / (0.56 * max(1, base))))
        divs.append(f'<div class="cap-g" id="{gid}"><span style="font-size:{size}px">{text}</span></div>')
        tweens.append(
            f'tl.set("#{gid}", {{ opacity: 0, visibility: "visible" }}, 0);'
            f'tl.fromTo("#{gid} span", {{ y: 14, scale: 0.94 }}, {{ y: 0, scale: 1, duration: 0.16, ease: "power3.out" }}, {a:.3f});'
            f'tl.to("#{gid}", {{ opacity: 1, duration: 0.08 }}, {a:.3f});'
            f'tl.to("#{gid}", {{ opacity: 0, duration: 0.08, ease: "power2.in" }}, {end - 0.08:.3f});'
            f'tl.set("#{gid}", {{ opacity: 0, visibility: "hidden" }}, {end:.3f});')
    return f"""<template>
  <style>
    {FONTS}
    #captions {{ position: absolute; inset: 0; }}
    .cap-g {{ position: absolute; left: 120px; width: 660px; top: 1000px; height: 248px; display: flex; align-items: flex-end; justify-content: center;
      opacity: 0; overflow: visible; }}
    .cap-g span {{ display: inline-block; max-width: 660px; padding: 8px 30px 14px; border-radius: 26px; background: rgba(30, 14, 18, 0.62);
      color: #FFFFFF; font: 600 48px PlexThai; line-height: 1.35; text-align: center; white-space: nowrap; }}
  </style>
  <div id="captions" data-composition-id="captions" data-width="1080" data-height="1920">
    {"".join(divs)}
  </div>
  <script>
    (() => {{
      const tl = gsap.timeline({{ paused: true }});
      {"".join(tweens)}
      window.__timelines["captions"] = tl;
    }})();
  </script>
</template>
"""


def html(name):
    clip, d = CLIPS[name], HERE / name
    timings = json.loads((d / "timings.json").read_text())["lines"]
    order = [lid for lid, _, _ in clip["lines"]]
    last_end = timings[order[-1]]["end"]
    total = round(last_end + TAIL, 2)
    voice_dur = round(duration(d / "assets" / "voice.wav"), 2)
    shade = clip.get("shade", "70, 8, 6")

    comp_dir = d / "compositions"
    comp_dir.mkdir(exist_ok=True)
    for old in comp_dir.glob("*.html"):
        old.unlink()

    scenes = clip["scenes"]
    hosts = []
    for i, (sid, src, first, last, vars_) in enumerate(scenes):
        start = 0.0 if i == 0 else round(timings[first]["start"] - 0.12, 3)
        end = total if i == len(scenes) - 1 else round(timings[scenes[i + 1][2]]["start"] - 0.12, 3)
        dur = round(end - start, 3)
        v = {"id": sid, "fonts": FONTS, "dur": dur, **{k: val for k, val in vars_.items() if not k.endswith("_line")}}
        if "cue_line" in vars_:
            v["cue"] = round(timings[vars_["cue_line"]]["start"] - start, 3)
        if "cue2_line" in vars_:
            v["cue2"] = round(timings[vars_["cue2_line"]]["start"] - start, 3)
        if "cue3_line" in vars_:
            v["cue3"] = round(timings[vars_["cue3_line"]]["start"] - start, 3)
        line0 = timings[first]["start"] - start
        span0 = timings[first]["end"] - timings[first]["start"]
        for j, lid in enumerate(vars_.get("cue_lines", [])):
            v[f"c{j + 1}"] = round(timings[lid]["start"] - start, 3)
        if "cue_frac" in vars_:
            v["cue"] = round(line0 + span0 * vars_["cue_frac"], 3)
        if src == "pick":
            v.setdefault("kicker", "ดวงปีใหม่ 2570")
        if src == "grid":
            v.setdefault("kicker", "ดวงปีใหม่ 2570")
            v.setdefault("title", "เลือก 1 ภาพ")
            tiles = vars_.get("tiles", [("cat_work", ""), ("cat_love", ""), ("cat_money", ""), ("cat_mind", "")])
            for j, (art, _) in enumerate(tiles):
                v[f"t{j + 1}"] = f"assets/art/{art}.png"
        if src == "faces":
            cl = timings[vars_["cue_line"]]
            v["cue2"] = round(cl["start"] - start + (cl["end"] - cl["start"]) * 0.5, 3)
        if src == "slip":
            v["k1_at"] = round(line0 + span0 * 0.45, 3)
            v["k2_at"] = round(line0 + span0 * 0.7, 3)
        if src == "tip":
            v["sub_at"] = round(line0 + span0 * 0.4, 3)
        if src == "quote":
            v["q_at"] = round(line0 + span0 * 0.3, 3)
        if src == "tri":
            names = [("heaven", "ฟ้า"), ("earth", "ดิน"), ("water", "น้ำ"), ("fire", "ไฟ"),
                     ("thunder", "ฟ้าร้อง"), ("wind", "ลม"), ("mountain", "ภูเขา"), ("lake", "บึง")]
            v["tris"] = "".join(f'<div class="{sid}-t" id="{sid}-{k}"><img src="assets/art/tri_{k}.png" alt="" /><div>{th}</div></div>'
                                for k, th in names)
            v["tripos"] = " ".join(f"#{sid}-{k} {{ left: {130 + (j % 4) * 175}px; top: {440 + (j // 4) * 300}px; }}"
                                   for j, (k, _) in enumerate(names))
        if src == "stack":
            v["top"] = hexlines("000", 36, 36, rows=3)
            v["bot"] = hexlines("111", 36, 36, rows=3)
        if src == "reveal":
            pat = vars_["lines"]
            v["hexlines"] = hexlines(pat, 16, 10) if len(pat) == 6 else hexlines(pat, 26, 18, rows=len(pat))
            span = timings[first]["end"] - timings[first]["start"]
            v["k1_at"] = round(timings[first]["start"] - start + span * 0.45, 3)
            v["k2_at"] = round(timings[first]["start"] - start + span * 0.72, 3)
        if src == "cast":
            v["hexlines"] = hexlines(vars_.get("lines", "101100"), 34, 30)
            v.setdefault("chip", "1 ใน 64 กวา")
        if src == "chat":
            v["bubbles"] = "".join(f'<div class="{sid}-b {side}" id="{sid}-b{j}"><div class="who">{who}</div><div class="tx">{tx}</div></div>'
                                   for j, (side, who, tx, _) in enumerate(vars_["bubbles"]))
            v["btimes"] = json.dumps([round(timings[lid]["start"] - start + 0.15, 3) for *_, lid in vars_["bubbles"]])
        if src == "flash":
            hexes = {h["id"]: h for h in json.loads(HEXAGRAMS.read_text())}
            v["cards"] = "".join(
                f'<div class="{sid}-card" id="{sid}-k{j}"><div class="gl">{hexes[n]["nameCn"]}</div>'
                f'<div class="nm">{hexes[n]["nameTh"].split(" — ")[0]}</div><div class="hx">{hexlines(hexes[n]["pattern"], 16, 10)}</div>'
                f'<div class="ms">{hexes[n]["dailyMessage"]}</div></div>' for j, n in enumerate(vars_["cards"]))
            v["n"] = len(vars_["cards"])
            cd = timings[vars_["count_line"]]
            cs, cspan = cd["start"] - start, cd["end"] - cd["start"]
            v["cd1"], v["cd2"], v["cd3"] = (round(cs + cspan * f, 3) for f in (0.3, 0.52, 0.74))
            v["fs"] = round(cd["end"] - start, 3)
            v["fe"] = round(timings[vars_["stop_line"]]["start"] - start, 3)
        if src == "cta":
            v.setdefault("shot", "assets/shots/04-card.png")
            v.setdefault("store", "ดาวน์โหลดฟรีบน Google Play")
        (comp_dir / f"{sid}.html").write_text(fill((SHARED / f"{src}.html").read_text(), v))
        hosts.append(f'''      <div id="{sid}" data-composition-id="{sid}" data-composition-src="compositions/{sid}.html"
        data-start="{start}" data-duration="{dur}" data-track-index="1" data-track-kind="graphics"
        data-width="1080" data-height="1920" style="z-index:2"></div>''')

    groups = caption_groups(clip["lines"], timings)
    (comp_dir / "captions.html").write_text(captions_html(groups))

    index = f"""<!doctype html>
<html lang="th">
  <head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=1080, height=1920" />
    <script src="https://cdn.jsdelivr.net/npm/gsap@3.15.0/dist/gsap.min.js"></script>
    <style>
      * {{ margin: 0; padding: 0; box-sizing: border-box; }}
      html, body {{ margin: 0; width: 1080px; height: 1920px; overflow: hidden; background: #6E1612; }}
      #root {{ position: relative; width: 1080px; height: 1920px; overflow: hidden; }}
      #bg {{ position: absolute; left: 0; top: 0; width: 1080px; height: 1920px; object-fit: cover; z-index: 0; }}
      #shade {{ position: absolute; left: 0; top: 0; width: 1080px; height: 1920px; z-index: 1;
        background: linear-gradient(180deg, rgba({shade}, 0.55) 0%, rgba({shade}, 0.15) 55%, rgba({shade}, 0) 100%); }}
    </style>
  </head>
  <body>
    <div id="root" data-composition-id="main" data-start="0" data-duration="{total}" data-width="1080" data-height="1920">
      <img id="bg" class="clip" src="{clip.get('bg', 'assets/art/share_bg_newyear.jpg')}" alt="" data-start="0" data-duration="{total}" data-track-index="0" />
      <div id="shade" class="clip" data-start="0" data-duration="{total}" data-track-index="0"></div>
{chr(10).join(hosts)}
      <div id="captions" data-composition-id="captions" data-composition-src="compositions/captions.html"
        data-start="0" data-duration="{total}" data-track-index="2" data-track-kind="captions"
        data-width="1080" data-height="1920" style="z-index:5"></div>
      <audio id="voice" class="clip" src="assets/voice.wav" data-start="0" data-duration="{voice_dur}" data-track-index="3" data-volume="1"></audio>
    </div>
    <script>
      const tl = gsap.timeline({{ paused: true }});
      tl.fromTo("#bg", {{ scale: 1.0 }}, {{ scale: 1.12, duration: {total}, ease: "none" }}, 0);
      window.__timelines["main"] = tl;
    </script>
  </body>
</html>
"""
    (d / "index.html").write_text(index)
    print(f"{name}: {total}s, {len(scenes)} scenes, {len(groups)} caption groups")


if __name__ == "__main__":
    cmd, which = sys.argv[1], sys.argv[2]
    names = list(CLIPS) if which == "all" else [which]
    for n in names:
        if cmd == "scratch":
            scratch(n)
        elif cmd == "gemini":
            gemini(n)
        elif cmd == "real":
            real(n, sys.argv[3])
        elif cmd == "html":
            html(n)
