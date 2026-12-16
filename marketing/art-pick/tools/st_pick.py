# Pick-a-card scenes on top of ../art-redblack/tools/st_iching.py: shuffle, countdown, card flips.
import math, shutil, wave
from functools import lru_cache
import numpy as np
from PIL import Image, ImageDraw, ImageFont
import d5core as c
import preview5 as P5
from clean_style import F, W, H, ease
import st_editorial as E
import st_iching as I
from st_iching import RED, CREAM, BLK, WHITE, YEL, base, slam_text, tape_label, transition, caption, CAP_FONT, CAP_W, TR, lower, pic

GOLD = (232, 186, 92)
PAUSE = 3.0                # silence after the "pick" beat so viewers can choose
CW, CH = 330, 520
CJK = '/System/Library/Fonts/Supplemental/Songti.ttc'


# ---------------- timing: the voice is timed without the pause (tight/), then everything after "pick" moves by PAUSE ----------------
_timing = c.xe.timing
def timing():
    root = c.G['ROOT']; c.G['ROOT'] = root / 'tight'
    try: toks, starts, total = _timing()
    finally: c.G['ROOT'] = root
    names = [b['id'] for b in c.G['C'].BEATS]; late = names[names.index('pick') + 1:]; cut = starts[late[0]]
    src = root / 'tight/clip/voice/voice.wav'
    if src.exists():
        with wave.open(str(src)) as w: p = w.getparams(); a = np.frombuffer(w.readframes(p.nframes), np.int16)
        i = int(cut * p.framerate)
        with wave.open(str(root / 'clip/voice/voice.wav'), 'w') as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(p.framerate)
            w.writeframes(np.concatenate([a[:i], np.zeros(int(PAUSE * p.framerate), np.int16), a[i:]]).tobytes())
    for k in toks:
        if k['beat'] in late: k['t'] += PAUSE
    c.G['CUT'] = cut
    return toks, {n: t + (PAUSE if n in late else 0) for n, t in starts.items()}, round(total + PAUSE, 2)
c.xe.timing = timing


# ---------------- cards ----------------
def card_base(col, edge):
    im = Image.new('RGBA', (CW * 2, CH * 2)); d = ImageDraw.Draw(im)
    d.rounded_rectangle((0, 0, CW * 2 - 1, CH * 2 - 1), 56, fill=WHITE); d.rounded_rectangle((18, 18, CW * 2 - 19, CH * 2 - 19), 42, fill=col)
    d.rounded_rectangle((44, 44, CW * 2 - 45, CH * 2 - 45), 28, outline=edge, width=6)
    return im, d


@lru_cache(maxsize=None)
def back(no=0):
    im, d = card_base((150, 12, 18), GOLD)
    for x, y in ((90, 90), (CW * 2 - 90, 90), (90, CH * 2 - 90), (CW * 2 - 90, CH * 2 - 90)): d.ellipse((x - 14, y - 14, x + 14, y + 14), fill=GOLD)
    im = im.resize((CW, CH), Image.LANCZOS); h = pic('heads')
    im.alpha_composite(h, ((CW - h.width) // 2, (CH - h.height) // 2 - (60 if no else 0)))
    if no: P5.T(ImageDraw.Draw(im), (CW / 2, 405), str(no), F('Black', 130), WHITE)
    return im


@lru_cache(maxsize=None)
def front(i):
    cd = c.G['C'].CARDS[i]; im, d = card_base(CREAM, RED); im = im.resize((CW, CH), Image.LANCZOS); d = ImageDraw.Draw(im)
    d.ellipse((34, 34, 94, 94), fill=RED); d.text((64, 63), str(cd['no']), font=F('Black', 42), fill=WHITE, anchor='mm')
    d.text((CW / 2, 140), cd['cn'], font=ImageFont.truetype(CJK, 150, index=2), fill=BLK, anchor='mm')
    P5.T(d, (CW / 2, 258), cd['name'], F('Black', 48), RED)
    for j, ch in enumerate(cd['pattern']):      # bottom line first
        y = 474 - j * 33
        for x, w in ([(CW / 2, 210)] if ch == '1' else [(CW / 2 - 58, 94), (CW / 2 + 58, 94)]):
            s = pic('yang').resize((w, 26), Image.LANCZOS); im.alpha_composite(s, (int(x - w / 2), y - 13))
    return im


@lru_cache(maxsize=None)
def shadowed(kind, i):
    im = back(i) if kind == 'b' else front(i); out = Image.new('RGBA', (CW + 60, CH + 60))
    sh = Image.new('L', out.size); ImageDraw.Draw(sh).rounded_rectangle((36, 44, 36 + CW, 44 + CH), 28, fill=120)
    from PIL import ImageFilter
    out.paste((0, 0, 0, 255), (0, 0), sh.filter(ImageFilter.GaussianBlur(10))); out.alpha_composite(im, (30, 30)); return out


XS = (205, 540, 875)
SWAPS = [(0, 1), (1, 2), (0, 2), (0, 1), (1, 2), (0, 2), (0, 1)]


def sc_q(t, sc):
    t0 = sc['t0']; img = base('red', t)
    P5.T(ImageDraw.Draw(img), (70, 285), 'เลือกการ์ด 1 ใบ แล้วฟังคำทำนาย', F('Bold', 42), (255, 225, 225), align='l')
    slam_text(img, t, t0 + 0.05, (70, 400), 'ไปต่อ', 168, WHITE)
    slam_text(img, t, t0 + 0.3, (70, 560), 'หรือพอแค่นี้?', 128, YEL)
    c.place(img, c.stick('puzzled', 12), 290, 875 + math.sin(t * 1.5) * 5, c.k_pop(t, t0 + 0.2) * 0.84, -3)
    c.place(img, c.stick('decide', 12), 800, 865 + math.sin(t * 1.3) * 6, c.k_pop(t, c.wt(sc, 'ไปต่อ')), 5 + math.sin(t * 2) * 2)
    return img


def swap_times(sc):
    a = sc['t0'] + 0.9; b = sc['t1'] - 0.15; n = len(SWAPS); return a, (b - a) / n


def sc_shuffle(t, sc):
    t0 = sc['t0']; img = base('black', t); a, step = swap_times(sc)
    slam_text(img, t, t0 + 0.05, (540, 330), 'นึกถึงเรื่องในใจ', 108, WHITE, (110, 0, 0), align='c')
    at = [0, 1, 2]      # at[slot] = card
    i = int((t - a) // step) if t >= a else -1
    for s in SWAPS[:max(min(i, len(SWAPS)), 0)]: at[s[0]], at[s[1]] = at[s[1]], at[s[0]]
    pos = {}
    for slot, cardno in enumerate(at): pos[cardno] = [XS[slot], 0, 0]
    if 0 <= i < len(SWAPS):
        l, r = SWAPS[i]; u = (t - a - i * step) / step; u = u * u * (3 - 2 * u); arc = math.sin(u * math.pi)
        pos[at[l]] = [XS[l] + (XS[r] - XS[l]) * u, 55 * arc, 1]; pos[at[r]] = [XS[r] + (XS[l] - XS[r]) * u, -55 * arc, -1]
    for cardno, (x, dy, z) in sorted(pos.items(), key=lambda p: p[1][2]):
        c.place(img, shadowed('b', 0), x, 760 + dy, c.k_pop(t, t0 + 0.15 + cardno * 0.12) * (0.92 + 0.0012 * dy), (x - 540) / 110)
    return img


def sc_pick(t, sc):
    t0 = sc['t0']; img = base('red', t); t1 = sc['t1']; t3 = t1 - PAUSE
    slam_text(img, t, t0 + 0.05, (540, 315), 'เลือก 1 ใบ', 130, WHITE, (90, 0, 0), align='c')
    for j in range(3):
        tn = c.wt(sc, str(j + 1)); k = 0.92
        if t >= tn: k *= 1 + 0.1 * math.sin(min((t - tn) / 0.35, 1) * math.pi)
        c.place(img, shadowed('b', j + 1 if t >= tn else 0), XS[j], 760 + (math.sin(t * 2.4 + j * 1.3) * 9 if t > t3 else 0), k, (j - 1) * 3)
    if t >= t3:      # countdown, one number per second
        n = min(int((t - t3) / (PAUSE / 3)), 2); f = (t - t3) / (PAUSE / 3) - n
        d = ImageDraw.Draw(img); d.ellipse((455, 415, 625, 585), fill=BLK); d.arc((466, 426, 614, 574), -90, -90 + 360 * (1 - min(f, 1)), fill=YEL, width=12)
        d.text((540, 498), str(3 - n), font=F('Black', int(100 * (1 + 0.25 * (1 - ease(f / 0.25))))), fill=WHITE, anchor='mm')
    return img


def sc_reveal(t, sc):
    v = sc['v']; t0 = sc['t0']; bg = v['bg']; img = base(bg, t); i = v['card']
    ink, sh = {'cream': (BLK, None), 'black': (WHITE, (110, 0, 0)), 'red': (WHITE, (90, 0, 0))}[bg]; hot = RED if bg == 'cream' else YEL
    lab = (RED, WHITE) if bg != 'red' else (WHITE, RED)
    u = min(max((t - t0 - 0.45) / 0.5, 0), 1); s = abs(math.cos(u * math.pi))      # flip around the vertical axis
    sp = shadowed('b', i + 1) if u < 0.5 else shadowed('f', i)
    if s < 0.995: sp = sp.resize((max(10, int(sp.width * s)), sp.height), Image.BILINEAR)
    c.place(img, sp, 265, 575 + math.sin(t * 1.4) * 4, 1.15 * (0.9 + 0.1 * c.k_in(t, t0)), -2)
    tt = c.wt(sc, v['theme'][1]); tb = c.wt(sc, v['big'][1])
    c.place(img, c.stick(v['icon'], 12), 775, 415 + math.sin(t * 1.5) * 5, c.k_pop(t, tt), 3)
    tape_label(img, t, tt + 0.1, 775, 605, v['theme'][0], -3, BLK if bg != 'black' else WHITE, WHITE if bg != 'black' else BLK, 48)
    slam_text(img, t, tb, (775, 765), v['big'][0], 136 if len(v['big'][0]) < 7 else 120, hot, sh, align='c')
    for j, (label, trig) in enumerate(v['rows']):
        tape_label(img, t, c.wt(sc, trig), 540, 948 + j * 116, label, (-1, 1)[j], *lab, 50)
    return img


def sc_comment(t, sc):
    t0 = sc['t0']; img = base('black', t)
    slam_text(img, t, t0 + 0.05, (540, 330), 'คุณได้ใบไหน?', 128, WHITE, (110, 0, 0), align='c')
    for j in range(3): c.place(img, shadowed('f', j), XS[j], 710 + math.sin(t * 2 + j) * 6, c.k_pop(t, t0 + 0.1 + j * 0.13) * 0.92, (j - 1) * 4)
    tape_label(img, t, c.wt(sc, 'คอมเมนต์'), 540, 1040, 'คอมเมนต์ 1, 2 หรือ 3', -2, RED, WHITE, 60)
    return img


def sc_own(t, sc):
    t0 = sc['t0']; img = base('red', t); td = c.wt(sc, 'โหลด')
    slam_text(img, t, t0 + 0.05, (540, 320), 'ถามเรื่องของคุณเอง', 96, WHITE, (90, 0, 0), align='c')
    I.phone(img, 's_cast', t, c.wt(sc, 'โยนเหรียญ') - 0.15, 270, 750, -3, 12)
    c.place(img, c.stick('icon', 12), 755, 530, c.k_pop(t, c.wt(sc, 'อี้จิง')), 4)
    slam_text(img, t, c.wt(sc, 'อี้จิง') + 0.1, (755, 715), 'อี้จิง Ai', 92, WHITE, (90, 0, 0), align='c')
    c.cta_pill(img, t, td, 755, 850, txt='โหลดฟรี', bg=WHITE, fg=RED, size=68)
    tape_label(img, t, c.wt(sc, 'App'), 755, 968, 'App Store', -2, BLK, WHITE, 50)
    tape_label(img, t, c.wt(sc, 'Play'), 755, 1078, 'Google Play', 2, BLK, WHITE, 50)
    P5.T(ImageDraw.Draw(img), (540, 1285), 'คำทำนายเพื่อความบันเทิงและทบทวนใจ', F('Medium', 32), (255, 225, 225))
    return img


SC = {k: lower(f) for k, f in dict(q=sc_q, shuffle=sc_shuffle, pick=sc_pick, reveal=sc_reveal, comment=sc_comment, own=sc_own).items()}


def sfx(sc):
    t0 = sc['t0']; k = sc['kind']; v = sc['v']; w = lambda s: c.wt(sc, s)
    if k == 'q': return [('slam', t0 + 0.05, 0.7), ('slam', t0 + 0.3, 0.7), ('pop', w('ไปต่อ'), 0.5)]
    if k == 'shuffle': a, st = swap_times(sc); return [('pop', t0 + 0.15 + j * 0.12, 0.45) for j in range(3)] + [('swoosh', a + j * st, 0.45) for j in range(len(SWAPS))]
    if k == 'pick': return [('slam', t0 + 0.05, 0.7)] + [('pop', w(str(j)), 0.6) for j in (1, 2, 3)] + [('bell', sc['t1'] - PAUSE + j * PAUSE / 3, 0.5) for j in range(3)]
    if k == 'reveal': return [('whoosh', t0 + 0.45, 0.6), ('sparkle', t0 + 0.75, 0.4), ('pop', w(v['theme'][1]), 0.5), ('slam', w(v['big'][1]), 0.8)] + [('pop', w(r[1]), 0.5) for r in v['rows']]
    if k == 'comment': return [('slam', t0 + 0.05, 0.6), ('pop', w('คอมเมนต์'), 0.6)]
    return [('slam', t0 + 0.05, 0.6), ('pop', w('โยนเหรียญ'), 0.5), ('pop', w('อี้จิง'), 0.5), ('bell', w('โหลด'), 0.7), ('sparkle', w('โหลด') + 0.05, 0.4), ('pop', w('App'), 0.6), ('pop', w('Play'), 0.6)]
