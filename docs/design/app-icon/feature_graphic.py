# Renders the Play feature graphic from the 3D coin cut-out.
# Usage (needs Pillow with raqm): python feature_graphic.py <repo root> <out.png> <th|en>
import sys, numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter
R, out, lang = sys.argv[1], sys.argv[2], sys.argv[3]
T = {'th': ('อี้จิง AI','เสี่ยงทายตามคัมภีร์อี้จิง','ตัวบท 64 กวา · คำตีความเป็นภาษาไทย'),
     'en': ('I Ching AI','Readings from the Book of Changes','All 64 hexagrams · guidance in plain English')}[lang]
F = R + '/frontend/composeApp/src/commonMain/composeResources/font/'
K = 2; W, H = 1024*K, 500*K
# ground: the icon's cinnabar, lit behind the coins
y, x = np.mgrid[0:H, 0:W]
t = np.clip(np.hypot((x - 300*K)/1.15, y - 240*K) / (760*K), 0, 1)[..., None] ** 0.9
c0 = np.array([0xBB, 0x35, 0x22]); c1 = np.array([0x5E, 0x12, 0x0A])
img = Image.fromarray((c0*(1-t) + c1*t).astype(np.uint8), 'RGB').convert('RGBA')
# warm glow behind the coins
glow = Image.new('L', (W, H), 0); ImageDraw.Draw(glow).ellipse((110*K, 70*K, 500*K, 440*K), fill=90)
glow = glow.filter(ImageFilter.GaussianBlur(70*K))
img.alpha_composite(Image.merge('RGBA', [Image.new('L', (W, H), v) for v in (0xF2, 0xA4, 0x5A)] + [glow]))
# the 3D coins from the app icon
coins = Image.open(R + '/docs/design/app-icon/app_icon_fg.png')
cw = 400*K; ch = round(coins.height * cw / coins.width)
coins = coins.resize((cw, ch), Image.LANCZOS)
img.alpha_composite(coins, (300*K - cw//2, 255*K - ch//2))
# small sparkles, as in the app art
d = ImageDraw.Draw(img)
def spark(cx, cy, r, a=230):
    cx, cy, r = cx*K, cy*K, r*K
    pts = [(cx, cy-r), (cx+r*0.22, cy-r*0.22), (cx+r, cy), (cx+r*0.22, cy+r*0.22),
           (cx, cy+r), (cx-r*0.22, cy+r*0.22), (cx-r, cy), (cx-r*0.22, cy-r*0.22)]
    d.polygon(pts, fill=(0xFF, 0xE3, 0xA0, a))
for s in [(120, 120, 13), (468, 92, 9), (500, 380, 11), (95, 330, 7), (440, 150, 5)]: spark(*s)
# words
gold = (0xF6, 0xCE, 0x6B, 255); cream = (0xFF, 0xF4, 0xEA, 255)
tx = (560 if lang == 'th' else 540)*K
avail = W - tx - 44*K
def fit(path, size, text):
    while True:
        f = ImageFont.truetype(F + path, size*K)
        if f.getlength(text) <= avail or size < 12: return f
        size -= 1
title = fit('charm_700.ttf', 112, T[0])
sub = fit('plex_thai_looped_600.ttf', 38, T[1])
small = fit('plex_thai_looped_400.ttf', 24, T[2])
# soft shadow under the title
sh = Image.new('RGBA', (W, H), (0, 0, 0, 0))
ImageDraw.Draw(sh).text((tx, 228*K), T[0], font=title, fill=(0x3A, 0x08, 0x04, 150), anchor='ls')
img.alpha_composite(sh.filter(ImageFilter.GaussianBlur(6*K)))
d = ImageDraw.Draw(img)
d.text((tx, 222*K), T[0], font=title, fill=gold, anchor='ls')
d.text((tx, 296*K), T[1], font=sub, fill=cream, anchor='ls')
d.line((tx, 326*K, tx + 330*K, 326*K), fill=(0xF6, 0xCE, 0x6B, 150), width=2*K)
d.text((tx, 368*K), T[2], font=small, fill=(0xFF, 0xF4, 0xEA, 215), anchor='ls')
img.convert('RGB').resize((1024, 500), Image.LANCZOS).save(out, optimize=True)
