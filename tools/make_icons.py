#!/usr/bin/env python3
"""Build My Style launcher icon + splash resources from assets-src/icon-raw.jpg.

- Removes any white outer background by cropping to the artwork.
- Composites on pure black for the adaptive icon foreground (safe zone).
- Writes legacy mipmaps, adaptive foregrounds, and the splash logo.
"""
import os
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "assets-src", "icon-raw.jpg")
RES = os.path.join(ROOT, "app", "src", "main", "res")


def crop_white_border(im: Image.Image) -> Image.Image:
    rgb = im.convert("RGB")
    w, h = rgb.size
    px = rgb.load()

    def near_white(c):
        return c[0] > 238 and c[1] > 238 and c[2] > 238

    minx, miny, maxx, maxy = w, h, 0, 0
    for y in range(0, h, 2):
        for x in range(0, w, 2):
            if not near_white(px[x, y]):
                if x < minx: minx = x
                if y < miny: miny = y
                if x > maxx: maxx = x
                if y > maxy: maxy = y
    if maxx <= minx or maxy <= miny:
        return rgb
    # Keep a square crop around the artwork, then ignore white margins.
    side = max(maxx - minx, maxy - miny) + 1
    cx, cy = (minx + maxx) // 2, (miny + maxy) // 2
    left = max(0, cx - side // 2)
    top = max(0, cy - side // 2)
    right = min(w, left + side)
    bottom = min(h, top + side)
    return rgb.crop((left, top, right, bottom))


def black_canvas(size: int, art: Image.Image, fraction: float) -> Image.Image:
    canvas = Image.new("RGB", (size, size), (0, 0, 0))
    inner = max(1, int(size * fraction))
    resized = art.resize((inner, inner), Image.LANCZOS)
    off = (size - inner) // 2
    canvas.paste(resized, (off, off))
    return canvas


def rounded(im: Image.Image, radius_ratio: float) -> Image.Image:
    size = im.size[0]
    mask = Image.new("L", (size * 4, size * 4), 0)
    d = ImageDraw.Draw(mask)
    r = int(size * 4 * radius_ratio)
    d.rounded_rectangle([0, 0, size * 4 - 1, size * 4 - 1], radius=r, fill=255)
    mask = mask.resize((size, size), Image.LANCZOS)
    out = im.convert("RGBA")
    out.putalpha(mask)
    return out


def circle(im: Image.Image) -> Image.Image:
    size = im.size[0]
    mask = Image.new("L", (size * 4, size * 4), 0)
    d = ImageDraw.Draw(mask)
    d.ellipse([0, 0, size * 4 - 1, size * 4 - 1], fill=255)
    mask = mask.resize((size, size), Image.LANCZOS)
    out = im.convert("RGBA")
    out.putalpha(mask)
    return out


def main():
    raw = Image.open(SRC)
    art = crop_white_border(raw)
    # Full-bleed square artwork (for legacy icons and splash).
    full = black_canvas(max(art.size), art, 1.0)

    mipmaps = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    foreground = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}
    for dpi, px in mipmaps.items():
        d = os.path.join(RES, f"mipmap-{dpi}")
        os.makedirs(d, exist_ok=True)
        legacy = rounded(full.resize((px, px), Image.LANCZOS), 0.22)
        legacy.save(os.path.join(d, "ic_launcher.png"))
        rnd = circle(full.resize((px, px), Image.LANCZOS))
        rnd.save(os.path.join(d, "ic_launcher_round.png"))
        fg = black_canvas(foreground[dpi], art, 0.70)
        fg.save(os.path.join(d, "ic_launcher_foreground.png"))

    nodpi = os.path.join(RES, "drawable-nodpi")
    os.makedirs(nodpi, exist_ok=True)
    # Splash logo: icon on black, centered with margin.
    black_canvas(512, art, 0.82).save(os.path.join(nodpi, "ic_splash_logo.png"))
    # Logo used on the in-app branded splash (transparent-free, black bg).
    full.resize((512, 512), Image.LANCZOS).save(os.path.join(nodpi, "ic_brand.png"))
    print("icons written to", RES)


if __name__ == "__main__":
    main()
