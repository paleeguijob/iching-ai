# st_editorial (skill shopee-style-redblack) plus scenes for the app: coin toss, hexagram building, phone screens, siamsi, download CTA.
import math
from functools import lru_cache
from pathlib import Path
from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageOps
import d5core as c
import preview5 as P5
from clean_style import F, W, H, ease
import st_editorial as E
from st_editorial import RED, CREAM, BLK, WHITE, base, slam_text, transition, CAP_FONT, CAP_W, TR

YEL = (255, 214, 64)


def tape_label(img, t, t0, cx, cy, s, ang=-4, bgc=WHITE, fg=RED, size=36):
    """E.tape_label drawn left-anchored: the centred anchor puts stacked Thai tone marks on the wrong letter."""
    k = c.k_pop(t, t0, 0.3)
    if k <= 0: return
    f = F('Black', size); w = f.getlength(s) + 44
    lay = Image.new('RGBA', (int(w) + 20, size * 2 + 20)); d = ImageDraw.Draw(lay)
    d.rectangle((10, 10, 10 + w, 10 + size * 2), fill=bgc)
    P5.T(d, (32, 10 + size), s, f, fg, align='l')
    c.place(img, lay, cx, cy, k, ang)


E.tape_label = tape_label


def raw(key):
    """MEDIA here points at a file in the repo and keeps its own alpha. r = rounded corners for screenshots and the icon."""
    m = c.G['C'].MEDIA[key]; im = Image.open(Path(c.G['C'].SRC) / m['p']).convert('RGBA')
    if 'r' not in m: im = im.crop(im.getchannel('A').point(lambda a: 255 if a > 12 else 0).getbbox())
    if m.get('blob'):      # keep only the character, not the loose confetti around it
        a = im.getchannel('A').point(lambda v: 255 if v > 40 else 0); ImageDraw.floodfill(a, (im.width // 2, im.height // 2), 128)
        im.putalpha(ImageChops.multiply(im.getchannel('A'), a.point(lambda v: 255 if v == 128 else 0).filter(ImageFilter.MaxFilter(3))))
        im = im.crop(im.getbbox())
    im = c.fit_to(im, *m['size'])
    if 'r' in m:
        mk = Image.new('L', (im.width * 3, im.height * 3))
        ImageDraw.Draw(mk).rounded_rectangle((0, 0, mk.width - 1, mk.height - 1), m['r'] * 3, fill=255)
        im.putalpha(mk.resize(im.size, Image.LANCZOS))
    return im


c.raw = raw
pic = lru_cache(maxsize=None)(raw)


def nth(sc, sub, n):
    """time of the nth caption word containing sub in this scene"""
    return [k['t'] for k in c.G['TOK'] if k['beat'] in sc['beats'] and sub in k['w']][n]


def phone(img, key, t, t0, cx, cy, ang, b=14): c.place(img, c.stick(key, b), cx, cy, c.k_pop(t, t0, 0.4), ang + math.sin(t * 1.1) * 0.6)


def sc_book(t, sc):
    t0 = sc['t0']; img = base('black', t)
    slam_text(img, t, t0 + 0.05, (540, 330), 'ลองถามอี้จิง', 104, WHITE, (110, 0, 0), align='c')
    c.place(img, c.stick('puzzled', 14), 300, 750 + math.sin(t * 1.5) * 6, c.k_pop(t, t0 + 0.1, 0.4), -3)
    ty = c.wt(sc, '3,000')
    tape_label(img, t, c.wt(sc, 'ตำรา'), 800, 560, 'ตำราจีน', 4, RED, WHITE, 52)
    slam_text(img, t, ty, (800, 740), '3,000', 138, YEL, (110, 0, 0), align='c')
    slam_text(img, t, ty + 0.15, (800, 880), 'กว่าปี', 92, WHITE, (110, 0, 0), align='c')
    return img


def sc_ask(t, sc):
    t0 = sc['t0']; img = base('cream', t)
    phone(img, 's_ask', t, t0 + 0.05, 290, 675, -3)
    slam_text(img, t, c.wt(sc, 'พิมพ์'), (755, 370), 'พิมพ์\nเรื่องที่\nอยากรู้', 100, RED, None, align='c')
    tq = c.wt(sc, 'ปีหน้า'); k = c.k_pop(t, tq)
    if k > 0:
        lay = Image.new('RGBA', (500, 250)); d = ImageDraw.Draw(lay)
        d.polygon([(40, 150), (4, 232), (130, 190)], fill=BLK); d.rectangle((14, 14, 486, 194), fill=BLK)
        P5.T(d, (250, 72), '“ปีหน้าควรเปลี่ยน\nงานใหม่ดีไหม”', F('Bold', 50), WHITE)
        c.place(img, lay, 775, 880, k, 2)
    return img


LINES = 'yang yang yin yang yang yin'.split()      # bottom to top: hexagram 58 ตุ้ย, the same one the store screenshots show
def line_times(sc):
    a, b = c.wt(sc, 'เหรียญ') + 0.15, nth(sc, '6', 1) + 0.1
    return [a + (b - a) * j / 5 for j in range(6)]


def sc_cast(t, sc):
    t0 = sc['t0']; img = base('red', t); tl = line_times(sc)
    slam_text(img, t, t0 + 0.05, (540, 310), 'โยน 3 เหรียญ', 112, WHITE, (90, 0, 0), align='c')
    n = sum(t >= x for x in tl)
    for j in range(3):      # coins spin around their vertical axis while tossing and settle after the sixth line
        x = 235 + j * 305; k = c.k_pop(t, t0 + 0.1 + j * 0.1)
        if k <= 0: continue
        run = min(max(t - t0 - 0.2, 0), tl[-1] - t0 - 0.2); left = max(tl[-1] - t, 0)
        ph = run * 7 + j * 0.9 if left > 0 else 0.0
        s = abs(math.cos(ph)); up = abs(math.sin(ph * 0.5)) * 30 * min(left * 2, 1)
        sp = c.stick('heads' if math.cos(ph) >= 0 and (left > 0 or j < 2) else 'tails', 10)
        sp = sp.resize((max(14, int(sp.width * s)), sp.height), Image.BILINEAR)
        c.place(img, sp, x, 575 - up, k)
    d = ImageDraw.Draw(img); kp = c.k_in(t, t0 + 0.1)
    if kp > 0:
        d.rectangle((250, 720, 250 + 580 * kp, 1090), fill=CREAM)
        if kp > 0.9:
            for j in range(6):
                y = 1056 - j * 60
                if t < tl[j]: d.rounded_rectangle((330, y - 16, 750, y + 16), 16, outline=(215, 190, 180), width=3)
            for j in range(n):
                kl = c.k_pop(t, tl[j], 0.22); y = 1056 - j * 60
                if LINES[j] == 'yang': c.place(img, pic('yang').resize((420, 50), Image.LANCZOS), 540, y, kl)
                else:      # broken line: two short bars with a clear gap, as in the app
                    for x in (424, 656): c.place(img, pic('yang').resize((188, 50), Image.LANCZOS), x, y, kl)
    if n: tape_label(img, t, tl[0], 900, 800, f'{n}/6', 5, BLK, WHITE, 56)
    tape_label(img, t, nth(sc, 'กวา', 0), 900, 980, '“กวา”', -5, YEL, BLK, 58)
    return img


def sc_read(t, sc):
    t0 = sc['t0']; img = base('cream', t)
    phone(img, 's_card', t, t0 + 0.05, 775, 675, 3)
    slam_text(img, t, c.wt(sc, 'นักพรต'), (300, 350), 'นักพรต AI', 100, RED, None, align='c')
    c.place(img, c.stick('writing', 12), 290, 660 + math.sin(t * 1.6) * 5, c.k_pop(t, c.wt(sc, 'นักพรต')), -3)
    tape_label(img, t, c.wt(sc, 'เข้าใจ'), 290, 925, 'อธิบายเข้าใจง่าย', -3, RED, WHITE, 46)
    tape_label(img, t, c.wt(sc, 'อ้างอิง'), 290, 1045, 'อ้างอิงตัวบทคัมภีร์', 2, BLK, WHITE, 44)
    return img


def sc_siam(t, sc):
    t0 = sc['t0']; img = base('red', t); ts = c.wt(sc, 'เขย่า'); tb = c.wt(sc, 'ใบ')
    slam_text(img, t, t0 + 0.05, (540, 325), 'เซียมซีก็มี', 124, WHITE, (90, 0, 0), align='c')
    shake = math.sin((t - ts) * 26) * 9 if ts <= t < tb else 0
    x = 540 - 270 * c.k_in(t, tb, 0.35)
    c.place(img, c.stick('cylinder', 12), x, 740 - abs(shake) * 2, c.k_pop(t, t0 + 0.1), shake)
    if t >= tb:
        sp = c.stick('s_slip', 12); k = c.k_pop(t, tb, 0.4) * 0.86; c.place(img, sp, 775, 745, k, 4)
    tape_label(img, t, c.wt(sc, 'คำแปล'), 280, 1050, 'พร้อมคำแปลไทย', -3, WHITE, RED, 48)
    return img


def sc_dl(t, sc):
    t0 = sc['t0']; img = base('red', t); td = c.wt(sc, 'โหลด')
    slam_text(img, t, t0 + 0.05, (540, 325), 'แล้วคุณล่ะ?', 124, WHITE, (90, 0, 0), align='c')
    c.place(img, c.stick('cheer' if t >= td else 'puzzled', 12), 300, (650 if t >= td else 765) + math.sin(t * 2) * 7,
            c.k_pop(t, td if t >= td else t0 + 0.1), -3)
    if t < td: tape_label(img, t, c.wt(sc, 'ไหน'), 790, 660, 'เรื่องไหนค้างใจ?', 4, WHITE, RED, 52)
    else:
        c.place(img, c.stick('icon', 12), 790, 570, c.k_pop(t, td), 4)
        slam_text(img, t, td + 0.1, (790, 785), 'อี้จิง Ai', 92, WHITE, (90, 0, 0), align='c')
        c.cta_pill(img, t, c.wt(sc, 'ฟรี'), 540, 945, txt='โหลดฟรี', bg=WHITE, fg=RED, size=68)
        tape_label(img, t, c.wt(sc, 'App'), 310, 1058, 'App Store', -2, BLK, WHITE, 50)
        tape_label(img, t, c.wt(sc, 'Play'), 770, 1058, 'Google Play', 2, BLK, WHITE, 50)
    return img


DY = 130      # no pinned-product card on an app promo: sit lower, still above the TikTok/Reels caption area (y < 1460)


def lower(fn):
    def scene(t, sc):
        img = fn(t, sc).convert('RGBA'); out = Image.new('RGBA', (W, H)); out.paste(img, (0, DY))
        out.paste(ImageOps.flip(img.crop((0, 0, W, DY))), (0, 0)); return out
    return scene


SC = {k: lower(f) for k, f in dict(E.SC, book=sc_book, ask=sc_ask, cast=sc_cast, read=sc_read, siam=sc_siam, dl=sc_dl).items()}


def caption(im, t): c.draw_caption(im, t, CAP_FONT, 1232 + DY, E._box, WHITE, (255, 70, 70))


def sfx(sc):
    t0 = sc['t0']; k = sc['kind']; w = lambda s: c.wt(sc, s)
    if k == 'book': return [('thump', t0 + 0.05, 0.8), ('pop', w('ตำรา'), 0.5), ('slam', w('3,000'), 0.8)]
    if k == 'ask': return [('pop', t0 + 0.05, 0.5), ('slam', w('พิมพ์'), 0.6), ('pop', w('ปีหน้า'), 0.6)]
    if k == 'cast': return [('slam', t0 + 0.05, 0.6)] + [('tick', x, 0.7) for x in line_times(sc)] + [('bell', nth(sc, 'กวา', 0), 0.5)]
    if k == 'read': return [('pop', t0 + 0.05, 0.4), ('slam', w('นักพรต'), 0.6), ('pop', w('เข้าใจ'), 0.5), ('pop', w('อ้างอิง'), 0.5)]
    if k == 'siam': return [('slam', t0 + 0.05, 0.6), ('whoosh', w('ใบ') - 0.05, 0.5), ('pop', w('คำแปล'), 0.5)]
    if k == 'dl': return [('thump', t0 + 0.05, 0.7), ('pop', w('ไหน'), 0.5), ('slam', w('โหลด'), 0.7), ('bell', w('ฟรี'), 0.7), ('sparkle', w('ฟรี') + 0.05, 0.4), ('pop', w('App'), 0.6), ('pop', w('Play'), 0.6)]
    return E.sfx(sc)
