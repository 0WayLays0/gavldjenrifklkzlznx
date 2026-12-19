#!/usr/bin/env python3
"""Chronomancy's art: a fine line of light, a ring of roman numerals (a clock's dial, wrapped round its circles), a
gear, an hourglass, the spell icons, the Codex of Chronomancy (bronze covers, a gold clock dial in concentric circles,
a pale blue gem) and its affinity ring.
Called by gen_assets.py (run that one, or this file alone). Original art, drawn here (the colours after the user's
moodboard: gold, white, bronze and pale blue; clocks, hands, gears, hourglasses and circles of time; the shapes are this
file's own). The numerals are set in the DejaVu Serif font (free licence) found on the machine that runs this.
"""
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFont

import codex_kit as ck
import gen_assets as g

GOLD = (233, 196, 106)
PALE = (255, 248, 230)
BRONZE = (176, 112, 58)
DARK_BRONZE = (96, 58, 28)
BLUE = (159, 216, 240)
BG = (20, 16, 12)
NIGHT = (6, 6, 10)
FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSerif.ttf"
ROMAN = ["XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI"]


def line_texture():
    """64 x 16: a fine bright stroke across the middle (V), soft at its edges (greyscale, drawn added)."""
    w, h = 64, 16
    img = np.zeros((h, w, 4), np.uint8)
    for y in range(h):
        v = (y + .5) / h * 2 - 1
        k = math.exp(-(v / .18) ** 2) + .35 * math.exp(-(v / .55) ** 2)
        c = int(255 * min(1, k))
        img[y, :] = (c, c, c, 255)
    return Image.fromarray(img, "RGBA")


def numerals_band(w=1024, h=64):
    """A clock's dial as a band (U round it, V across): twelve roman numerals evenly spaced, minute ticks between, a rule
    above and below (white on black, drawn added)."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 255))
    d = ImageDraw.Draw(img)
    font = ImageFont.truetype(FONT, int(h * .5))
    for k, n in enumerate(ROMAN):
        x = (k + .5) * w / 12
        d.text((x, h * .52), n, font=font, fill=(255, 255, 255, 255), anchor="mm")
    for m in range(60):
        x = m * w / 60
        big = m % 5 == 0
        d.line([(x, 3), (x, 12 if big else 8)], fill=(230, 230, 230, 255), width=2 if big else 1)
    d.line([(0, 2), (w, 2)], fill=(210, 210, 210, 255), width=2)
    d.line([(0, h - 3), (w, h - 3)], fill=(210, 210, 210, 255), width=2)
    return img


def gear_texture(s=128, teeth=14):
    """A gear seen flat: toothed rim, spokes, a hub (white on black, drawn added: the game tints it bronze or gold)."""
    k = 4
    S = s * k
    img = Image.new("L", (S, S), 0)
    d = ImageDraw.Draw(img)
    c = S / 2
    pts = []
    for i in range(teeth * 4):
        a = i / (teeth * 4) * 2 * math.pi
        r = S * (.48 if (i % 4) in (1, 2) else .4)
        pts.append((c + r * math.cos(a), c + r * math.sin(a)))
    d.polygon(pts, fill=255)
    d.ellipse((c - S * .3, c - S * .3, c + S * .3, c + S * .3), fill=0)
    for i in range(6):
        a = i / 6 * 2 * math.pi
        dx, dy = math.cos(a), math.sin(a)
        d.line([(c, c), (c + dx * S * .31, c + dy * S * .31)], fill=255, width=int(S * .06))
    d.ellipse((c - S * .09, c - S * .09, c + S * .09, c + S * .09), fill=255)
    d.ellipse((c - S * .04, c - S * .04, c + S * .04, c + S * .04), fill=0)
    a = np.asarray(img.resize((s, s), Image.LANCZOS))
    out = np.zeros((s, s, 4), np.uint8)
    # Drawn added (alpha ignored): its brightness carries its shape
    out[..., 0] = out[..., 1] = out[..., 2] = a
    out[..., 3] = 255
    return Image.fromarray(out, "RGBA")


def hourglass_texture(w=64, h=128):
    """An hourglass: two glass bulbs (faint), sand in them (bright), a frame of turned posts and caps (white on black, drawn
    added)."""
    k = 4
    W, H = w * k, h * k
    img = Image.new("L", (W, H), 0)
    d = ImageDraw.Draw(img)
    cx = W / 2
    # Caps and posts
    d.rectangle((W * .08, H * .02, W * .92, H * .08), fill=255)
    d.rectangle((W * .08, H * .92, W * .92, H * .98), fill=255)
    for x in (W * .12, W * .82):
        d.rectangle((x, H * .08, x + W * .06, H * .92), fill=220)
    # The bulbs: an outline
    bulb = []
    for i in range(41):
        t = i / 40
        y = H * (.1 + .8 * t)
        half = W * (.34 * abs(math.cos(t * math.pi)) ** .8 + .03)
        bulb.append((cx - half, y))
    right = [(2 * cx - x, y) for x, y in reversed(bulb)]
    d.polygon(bulb + right, fill=60, outline=200)
    # Sand: low in the top bulb, a heap in the bottom one, a thread between
    for i in range(20):
        t = i / 40
        y = H * (.1 + .8 * t)
        if t > .28:
            half = W * (.34 * abs(math.cos(t * math.pi)) ** .8)
            d.line([(cx - half, y), (cx + half, y)], fill=255, width=k * 2)
    d.line([(cx, H * .5), (cx, H * .86)], fill=255, width=k)
    d.polygon([(cx - W * .3, H * .9), (cx, H * .74), (cx + W * .3, H * .9)], fill=255)
    a = np.asarray(img.resize((w, h), Image.LANCZOS))
    out = np.zeros((h, w, 4), np.uint8)
    # Drawn added (alpha ignored): its brightness carries its shape
    out[..., 0] = out[..., 1] = out[..., 2] = a
    out[..., 3] = 255
    return Image.fromarray(out, "RGBA")


# ---------------------------------------------------------------- icons

def _icon(draw):
    return ck.icon(draw, BG, NIGHT)


def _dial(d, S, cx, cy, r, colour):
    d.ellipse(((cx - r) * S, (cy - r) * S, (cx + r) * S, (cy + r) * S), outline=ck.a(colour), width=max(1, S // 16))
    for k in range(12):
        a = k * math.pi / 6
        d.point(((cx + math.cos(a) * r * .8) * S, (cy + math.sin(a) * r * .8) * S), fill=ck.a(PALE))


def chronos_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .65 * S, .35 * S, BLUE, .7)
        d.ellipse((.1 * S, .5 * S, .9 * S, .86 * S), outline=ck.a(GOLD), width=max(1, S // 16))
        d.ellipse((.25 * S, .58 * S, .75 * S, .78 * S), outline=ck.a(BRONZE), width=1)
        d.line((.5 * S, .68 * S, .66 * S, .62 * S), fill=ck.a(PALE), width=1)
        d.polygon([(.4 * S, .1 * S), (.6 * S, .1 * S), (.5 * S, .3 * S)], fill=ck.a(GOLD))
        d.polygon([(.4 * S, .5 * S), (.6 * S, .5 * S), (.5 * S, .3 * S)], outline=ck.a(GOLD))
    return _icon(draw)


def tempus_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .3 * S, GOLD, .7)
        _dial(d, S, .5, .5, .38, GOLD)
        d.line((.5 * S, .5 * S, .5 * S, .18 * S), fill=ck.a(PALE), width=max(1, S // 20))
        d.line((.5 * S, .5 * S, .74 * S, .5 * S), fill=ck.a(BLUE), width=1)
        for k in range(3):
            d.line(((.04 + k * .06) * S, (.6 + k * .08) * S, (.2 + k * .06) * S, (.6 + k * .08) * S), fill=ck.a(BLUE), width=1)
    return _icon(draw)


def ruptura_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .35 * S, BLUE, .9)
        pts = [(.5, .05), (.44, .25), (.56, .4), (.42, .6), (.55, .75), (.48, .95)]
        d.line([(x * S, y * S) for x, y in pts], fill=ck.a(PALE), width=max(1, S // 16))
        for r in (.25, .38):
            d.arc(((.5 - r) * S, (.5 - r) * S, (.5 + r) * S, (.5 + r) * S), -60, 60, fill=ck.a(GOLD), width=1)
    return _icon(draw)


def vestigium_icon():
    def draw(d, img, S):
        for k, (x, a) in enumerate(((.25, 90), (.42, 150), (.6, 255))):
            col = tuple(int(c * a / 255) for c in BLUE) if k < 2 else GOLD
            d.ellipse(((x - .06) * S, .18 * S, (x + .06) * S, .3 * S), fill=ck.a(col))
            d.polygon([((x - .1) * S, .85 * S), (x * S, .32 * S), ((x + .1) * S, .85 * S)], fill=ck.a(col))
    return _icon(draw)


ICONS = (("chronos", chronos_icon), ("tempus", tempus_icon), ("ruptura", ruptura_icon), ("vestigium", vestigium_icon))


def _cover(d, img, W, H):
    # A gold clock dial in concentric circles, its hands, a pale blue heart; bronze corners
    cx, cy = W / 2, H / 2
    for r, col in ((14, GOLD), (11, BRONZE), (8, GOLD)):
        d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=col + (255,), width=1)
    for k in range(12):
        a = k * math.pi / 6
        d.point((cx + math.cos(a) * 12.5, cy + math.sin(a) * 12.5), fill=PALE + (255,))
    d.line((cx, cy, cx, cy - 7), fill=PALE + (255,), width=1)
    d.line((cx, cy, cx + 5, cy), fill=PALE + (255,), width=1)
    d.ellipse((cx - 1.5, cy - 1.5, cx + 1.5, cy + 1.5), fill=BLUE + (255,))
    for x, y in ((8, 8), (W - 9, 8), (8, H - 9), (W - 9, H - 9)):
        d.ellipse((x - 2, y - 2, x + 2, y + 2), outline=BRONZE + (255,), width=1)


def main():
    g.save(line_texture(), "textures/entity/chronomancy/line.png")
    g.save(numerals_band(), "textures/entity/chronomancy/numerals.png")
    g.save(gear_texture(), "textures/entity/chronomancy/gear.png")
    g.save(hourglass_texture(), "textures/entity/chronomancy/hourglass.png")
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    hide = [(30, 18, 8), (60, 38, 18), (96, 62, 30), (140, 92, 48)]
    tex = ck.codex_texture(hide, GOLD, DARK_BRONZE, BLUE, _cover, 7410)
    ck.write_book("chronomancy_codex", ck.codex_icon((40, 24, 10), (96, 62, 30), (150, 100, 50), GOLD, DARK_BRONZE, BLUE), tex)
    ck.write_ring("chronomancy", ck.ring((40, 24, 10), BRONZE, GOLD, DARK_BRONZE, BLUE, PALE))


if __name__ == "__main__":
    main()
