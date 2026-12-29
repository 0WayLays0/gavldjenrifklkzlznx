#!/usr/bin/env python3
"""Arithmancy's art: a fine line of light (the strokes its figures are drawn with), two bands of mathematical symbols
and equations (wrapped round its circles), the spell icons, the Codex of Arithmancy (black covers, gold fittings, a
golden diagram of circles and polygons on its cover) and its affinity ring.
Called by gen_assets.py (run that one, or this file alone). Original art, drawn here (the colours after the user's
moodboard: gold on black, circles, polygons and equations; the shapes are this file's own). The symbols are set in the
DejaVu Serif font (free licence) found on the machine that runs this.
"""
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFont

import codex_kit as ck
import gen_assets as g

GOLD = (242, 199, 92)
PALE = (255, 241, 200)
DEEP = (150, 104, 36)
BLACK = (10, 8, 6)
BG = (16, 12, 6)
NIGHT = (4, 3, 2)
FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSerif.ttf"


def line_texture():
    """64 x 16: a fine bright stroke across the middle (V), soft at its edges, even along U (greyscale, drawn added)."""
    w, h = 64, 16
    img = np.zeros((h, w, 4), np.uint8)
    for y in range(h):
        v = (y + .5) / h * 2 - 1
        k = math.exp(-(v / .18) ** 2) + .35 * math.exp(-(v / .55) ** 2)
        c = int(255 * min(1, k))
        img[y, :] = (c, c, c, 255)
    return Image.fromarray(img, "RGBA")


def glyph_band(texts, seed, w=1024, h=64):
    """A band of symbols and equations (U along it, V across), white on black (drawn added), a fine rule above and below."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 255))
    d = ImageDraw.Draw(img)
    font = ImageFont.truetype(FONT, int(h * .52))
    small = ImageFont.truetype(FONT, int(h * .3))
    x = 6
    rng = np.random.default_rng(seed)
    k = 0
    while x < w - 10:
        t = texts[k % len(texts)]
        f = font if len(t) <= 3 else small
        tw = d.textlength(t, font=f)
        if x + tw > w - 6:
            break
        d.text((x, h * .5), t, font=f, fill=(255, 255, 255, 255), anchor="lm")
        x += tw + rng.integers(14, 30)
        k += 1
    d.line([(0, 4), (w, 4)], fill=(200, 200, 200, 255), width=2)
    d.line([(0, h - 5), (w, h - 5)], fill=(200, 200, 200, 255), width=2)
    for xx in range(0, w, 16):
        d.line([(xx, 4), (xx, 9)], fill=(160, 160, 160, 255), width=1)
    return img


SYMBOLS = ["π", "Σ", "∞", "∫", "√", "Δ", "θ", "φ", "∂", "λ", "Ω", "e", "i", "ζ", "∇", "ℵ", "∮", "±", "≡", "÷", "×"]
EQUATIONS = ["e^iπ+1=0", "a²+b²=c²", "Σ1/n²=π²/6", "∫e^-x²=√π", "φ=(1+√5)/2", "∇·E=ρ/ε", "lim 1/x=0", "x=(-b±√Δ)/2a",
             "ζ(s)=Σn^-s", "A=πr²", "∮f dz=0", "n!≈√(2πn)"]


# ---------------------------------------------------------------- icons

def _icon(draw):
    return ck.icon(draw, BG, NIGHT)


def _circle(d, S, cx, cy, r, colour, width=1):
    d.ellipse(((cx - r) * S, (cy - r) * S, (cx + r) * S, (cy + r) * S), outline=ck.a(colour), width=max(1, int(width * S / 16)))


def _polygon(d, S, cx, cy, r, n, turn, colour):
    pts = [((cx + r * math.cos(turn + k * 2 * math.pi / n)) * S, (cy + r * math.sin(turn + k * 2 * math.pi / n)) * S) for k in range(n)]
    d.polygon(pts, outline=ck.a(colour))


def singularity_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .32 * S, PALE, 1)
        for r in (.42, .34):
            _circle(d, S, .5, .5, r, GOLD)
        _polygon(d, S, .5, .5, .34, 3, -math.pi / 2, DEEP)
        d.ellipse((.44 * S, .44 * S, .56 * S, .56 * S), fill=ck.a(PALE))
    return _icon(draw)


def euclid_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .55 * S, .4 * S, GOLD, .55)
        _circle(d, S, .5, .55, .38, GOLD)
        _polygon(d, S, .5, .55, .38, 3, -math.pi / 2, PALE)
        _polygon(d, S, .5, .55, .38, 6, 0, DEEP)
        _polygon(d, S, .5, .55, .19, 3, math.pi / 2, GOLD)
    return _icon(draw)


def infinity_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .8 * S, .25 * S, PALE, 1)
        d.ellipse((.12 * S, .06 * S, .88 * S, .34 * S), outline=ck.a(GOLD), width=max(1, S // 16))
        for k in range(5):
            x = .25 + k * .125
            d.line((x * S, .3 * S, .5 * S, .8 * S), fill=ck.a(PALE), width=1)
        font = ImageFont.truetype(FONT, max(6, int(S * .3)))
        d.text((.5 * S, .2 * S), "∞", font=font, fill=ck.a(PALE), anchor="mm")
    return _icon(draw)


def tangent_icon():
    def draw(d, img, S):
        d.line((.08 * S, .92 * S, .08 * S, .08 * S), fill=ck.a(DEEP), width=max(1, S // 20))
        pts = [(.92 * S, .14 * S), (.10 * S, .52 * S), (.86 * S, .90 * S)]
        d.line(pts, fill=ck.a(GOLD, 120), width=max(2, S // 9))
        d.line(pts, fill=ck.a(PALE), width=max(1, S // 22))
        g.glow_spot(img, .10 * S, .52 * S, .16 * S, PALE, .9)
        d.arc((-.12 * S, .30 * S, .32 * S, .74 * S), -28, 28, fill=ck.a(GOLD), width=max(1, S // 26))
    return _icon(draw)


def perimeter_icon():
    def draw(d, img, S):
        w = max(1, S // 20)
        d.rectangle((.14 * S, .14 * S, .86 * S, .86 * S), outline=ck.a(GOLD), width=w)
        d.rectangle((.34 * S, .34 * S, .66 * S, .66 * S), outline=ck.a(PALE), width=w)
        for x, y in ((.14, .14), (.86, .14), (.14, .86), (.86, .86)):
            d.line((x * S, y * S, (.5 + (x - .5) * .45) * S, (.5 + (y - .5) * .45) * S), fill=ck.a(DEEP), width=w)
            d.rectangle(((x - .05) * S, (y - .05) * S, (x + .05) * S, (y + .05) * S), fill=ck.a(PALE))
        g.glow_spot(img, .5 * S, .5 * S, .2 * S, PALE, .7)
    return _icon(draw)


def prime_numbers_icon():
    def draw(d, img, S):
        _circle(d, S, .5, .5, .36, GOLD, 1)
        for k in range(7):
            a = -math.pi / 2 + k * math.tau / 7
            big = k + 1 in (2, 3, 5, 7)
            _polygon(d, S, .5 + math.cos(a) * .36, .5 + math.sin(a) * .36, .12 if big else .06, 3 if big else 4, a, PALE if big else DEEP)
        g.glow_spot(img, .5 * S, .5 * S, .18 * S, PALE, 1)
    return _icon(draw)


def remainder_icon():
    def draw(d, img, S):
        w = max(1, S // 14)
        d.arc((.14 * S, .14 * S, .86 * S, .86 * S), -90, 200, fill=ck.a(GOLD), width=w)
        d.arc((.14 * S, .14 * S, .86 * S, .86 * S), 215, 255, fill=ck.a((150, 240, 150)), width=w)
        d.rectangle((.44 * S, .28 * S, .56 * S, .72 * S), fill=ck.a((150, 240, 150)))
        d.rectangle((.28 * S, .44 * S, .72 * S, .56 * S), fill=ck.a((150, 240, 150)))
        g.glow_spot(img, .5 * S, .5 * S, .22 * S, (150, 240, 150), .6)
    return _icon(draw)


ICONS = (("tangent", tangent_icon), ("perimeter", perimeter_icon), ("prime_numbers", prime_numbers_icon), ("remainder", remainder_icon),
         ("singularity", singularity_icon), ("euclid_theorem", euclid_icon), ("infinity", infinity_icon))


def _cover(d, img, W, H):
    # A golden diagram: circles, a triangle and a hexagon, a point of light at its heart; gold corners
    cx, cy = W / 2, H / 2
    for r in (13, 10):
        d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=GOLD + (255,), width=1)
    for n, rr, turn in ((3, 10, -math.pi / 2), (6, 10, 0), (3, 10, math.pi / 2)):
        pts = [(cx + rr * math.cos(turn + k * 2 * math.pi / n), cy + rr * math.sin(turn + k * 2 * math.pi / n)) for k in range(n)]
        d.polygon(pts, outline=DEEP + (255,))
    d.ellipse((cx - 2, cy - 2, cx + 2, cy + 2), fill=PALE + (255,))
    for x, y in ((8, 8), (W - 9, 8), (8, H - 9), (W - 9, H - 9)):
        d.ellipse((x - 2, y - 2, x + 2, y + 2), outline=GOLD + (255,), width=1)


def main():
    g.save(line_texture(), "textures/entity/arithmancy/line.png")
    g.save(glyph_band(SYMBOLS, 7301), "textures/entity/arithmancy/symbols.png")
    g.save(glyph_band(EQUATIONS, 7302), "textures/entity/arithmancy/equations.png")
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    hide = [(6, 5, 4), (16, 13, 10), (30, 24, 16), (48, 38, 24)]
    tex = ck.codex_texture(hide, GOLD, DEEP, PALE, _cover, 7310)
    ck.write_book("arithmancy_codex", ck.codex_icon((8, 6, 4), (26, 20, 12), (60, 46, 24), GOLD, DEEP, PALE), tex)
    ck.write_ring("arithmancy", ck.ring((10, 8, 6), GOLD, PALE, DEEP, PALE, (255, 255, 240)))


if __name__ == "__main__":
    main()
