"""TikTok profile pictures (720×720, safe inside the circle TikTok crops to).

Run with the Pillow venv:
  ~/.cache/clipbuild-venv/bin/python marketing/tiktok-profile/make_profile.py
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parents[2]
ART = ROOT / "frontend/composeApp/src/commonMain/composeResources/files/art"
ICON_FG = ROOT / "docs/design/app-icon/app_icon_fg.png"
OUT = Path(__file__).resolve().parent
S = 720
SS = 2  # supersample for smooth edges


def radial(size, inner, outer):
    """Radial gradient, lighter in the middle, like the app icon's red."""
    w = size
    img = Image.new("RGB", (w, w), outer)
    px = img.load()
    c = w / 2
    for y in range(w):
        for x in range(w):
            d = min(1.0, ((x - c) ** 2 + (y - c) ** 2) ** 0.5 / (c * 1.15))
            px[x, y] = tuple(round(inner[i] + (outer[i] - inner[i]) * d) for i in range(3))
    return img


def shadow(layer, offset, blur, alpha):
    a = layer.split()[3].point(lambda v: v * alpha)
    sh = Image.new("RGBA", layer.size, (60, 5, 0, 0))
    sh.putalpha(a)
    sh = sh.filter(ImageFilter.GaussianBlur(blur))
    out = Image.new("RGBA", layer.size, (0, 0, 0, 0))
    out.paste(sh, offset, sh)
    return out


def coins():
    w = S * SS
    bg = radial(w, (214, 66, 48), (122, 20, 14)).convert("RGBA")
    fg = Image.open(ICON_FG).convert("RGBA")
    fw = int(w * 0.74)
    fg = fg.resize((fw, int(fg.height * fw / fg.width)), Image.LANCZOS)
    layer = Image.new("RGBA", (w, w), (0, 0, 0, 0))
    layer.paste(fg, ((w - fg.width) // 2, (w - fg.height) // 2 + int(w * 0.01)), fg)
    bg.alpha_composite(shadow(layer, (0, 18 * SS), 22 * SS, 0.55))
    bg.alpha_composite(layer)
    return bg.resize((S, S), Image.LANCZOS)


def sage():
    w = S * SS
    bg = radial(w, (214, 66, 48), (122, 20, 14)).convert("RGBA")
    d = ImageDraw.Draw(bg)
    r = int(w * 0.405)
    c = w // 2
    ring = int(w * 0.022)
    d.ellipse((c - r - ring, c - r - ring, c + r + ring, c + r + ring), fill=(233, 194, 122))
    d.ellipse((c - r, c - r, c + r, c + r), fill=(251, 243, 236))
    # head and waving hand from the onboarding art
    src = Image.open(ART / "onb_welcome.png").convert("RGBA")
    crop = src.crop((120, 0, 120 + 430, 430))
    cw = int(r * 2 * 1.02)
    crop = crop.resize((cw, cw), Image.LANCZOS)
    layer = Image.new("RGBA", (w, w), (0, 0, 0, 0))
    layer.paste(crop, (c - cw // 2, c - r + int(r * 0.06)), crop)
    mask = Image.new("L", (w, w), 0)
    ImageDraw.Draw(mask).ellipse((c - r, c - r, c + r, c + r), fill=255)
    clipped = Image.new("RGBA", (w, w), (0, 0, 0, 0))
    clipped.paste(layer, (0, 0), Image.composite(layer.split()[3], Image.new("L", (w, w), 0), mask))
    bg.alpha_composite(clipped)
    return bg.resize((S, S), Image.LANCZOS)


if __name__ == "__main__":
    coins().convert("RGB").save(OUT / "tiktok-profile-coins.png")
    sage().convert("RGB").save(OUT / "tiktok-profile-sage.png")
    print("saved", *sorted(p.name for p in OUT.glob("*.png")))
