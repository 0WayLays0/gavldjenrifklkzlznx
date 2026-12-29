#!/usr/bin/env python3
"""The Rings' art, in square pixels: the bronze, the gold and the fire the eight rings are made of, the blade of fire round
one that spins, a shockwave, the seven circles (one for each spell, with as many rings in it as the spell takes), the spell icons, the Codex of the Eight Rings
(red lacquered leather, gold fittings, eight rings round a flame on its covers, a carnelian at its heart) and its
affinity ring.

Called by gen_assets.py (run that one, or this file alone). Original art, drawn here.
"""
import math

import numpy as np
from PIL import Image

import codex_kit as ck
import gen_assets as g
import pixel_kit as pk

BRONZE = (176, 118, 58)
BRONZE_DARK = (86, 52, 24)
GOLD = (255, 210, 122)
CRIMSON = (255, 74, 52)
EMBER = (255, 160, 70)
HOT = (255, 240, 210)
NIGHT = (20, 8, 6)
BG = (64, 20, 16)


BRONZE_RAMP = pk.ramp("24120c", "3d1f12", "5c321a", "7d4a24", "a06834", "c48f4e")
GOLD_RAMP = pk.ramp("6e3c10", "a3661c", "d3962e", "f2c04e", "ffe48a", "fffad2")
EMBER_RAMP = pk.ramp("7a1410", "b82a18", "ec4a26", "ff7c34", "ffb354", "ffe6a4", "fffbe6")


def bronze_texture():
    """16 x 16: dark bronze, hammered, engraved with a broken key pattern in its darkest colour, worn bright along it."""
    img = pk.face(BRONZE_RAMP[1:5], 5201, 16, 4, .35, 1.0, .5)
    for x, y in ((2, 4), (3, 4), (4, 4), (5, 4), (5, 5), (5, 6), (4, 6), (3, 6), (10, 9), (11, 9), (12, 9), (13, 9), (10, 10), (10, 11), (11, 11), (12, 11), (2, 12), (3, 12), (3, 13), (12, 2), (13, 2), (12, 3)):
        img.putpixel((x, y), BRONZE_RAMP[0] + (255,))
        if y + 1 < 16 and img.getpixel((x, y + 1))[:3] != BRONZE_RAMP[0]:
            img.putpixel((x, y + 1), BRONZE_RAMP[5] + (255,))
    return img


def gold_texture():
    """16 x 16: beaten gold."""
    return pk.face(GOLD_RAMP[1:5], 5202, 16, 5, .5, 1.0, .55)


def ember_texture():
    """16 x 16: the fire that runs in the rings, in patches from crimson to white gold."""
    return pk.face(EMBER_RAMP[1:7], 5203, 16, 4, .3, 1.25, .5)


def _lit(img, colours):
    """A mask (0 to 255) as light: black where there is nothing, through the colours to the last where it is strongest."""
    a = np.asarray(img).astype(float) / 255
    out = Image.new("RGBA", img.size, (0, 0, 0, 0))
    for y in range(img.size[1]):
        for x in range(img.size[0]):
            if a[y, x] > .02:
                t = a[y, x] * (len(colours) - 1)
                c = colours[min(len(colours) - 1, int(t + .5))]
                out.putpixel((x, y), tuple(int(k * min(1, a[y, x] * 1.4)) for k in c) + (255,))
    return out


def disc_texture():
    """48 x 48, light: the blade of fire round a spinning ring: twelve teeth raked back, fading inward."""
    m = pk.Mark(48)
    for k in range(12):
        for i in range(9):
            t = i / 8
            a = (k + .55 * t) * math.tau / 12
            m.line([m.at(.72, a), m.at(.99 - .22 * t, a)], 1, int(255 - 190 * t))
    m.ring(.70, 1, 220)
    m.ring(.62, 1, 90)
    return _lit(m.img, EMBER_RAMP)


def shock_texture():
    """96 x 96, light: a shockwave on the ground: a hot edge, short streaks left behind it."""
    n = 96
    m = pk.Mark(n)
    rng = np.random.default_rng(5204)
    for k in range(72):
        a = k * math.tau / 72
        m.line([m.at(.96, a), m.at(.96 - .10 - .24 * rng.random(), a)], 1, int(50 + 90 * rng.random()))
    m.ring(.985, 2, 255)
    m.ring(.93, 1, 150)
    return _lit(m.img, EMBER_RAMP)


def seal_texture(n):
    """96 x 96: the circle of the spell that takes n rings: n small rings set round it, joined by lines, two round bands, marks
    between them; one ring alone stands in the middle."""
    m = pk.Mark(96)
    m.ring(.985, 1, 255)
    m.ring(.90, 1, 255)
    for k in range(28):
        a = k * math.tau / 28
        m.line([m.at(.915, a), m.at(.965, a)], 1 + (k % 7 == 0), 200)
    spots = [(m.c, m.c)] if n == 1 else [m.at(.56, k * math.tau / n) for k in range(n)]
    if n > 1:
        for k in range(n):
            m.line([spots[k], spots[(k + (2 if n > 4 else 1)) % n]], 1, 150)
        m.ring(.24, 1, 220)
        m.ring(.17, 1, 130)
    r = 26 if n == 1 else 11 - (n > 4) - (n > 6)
    for x, y in spots:
        for yy in range(-r - 1, r + 2):
            for xx in range(-r - 1, r + 2):
                d = math.hypot(xx, yy)
                px, py = int(math.floor(x + .5)) + xx, int(math.floor(y + .5)) + yy
                if 0 <= px < 96 and 0 <= py < 96:
                    if d < r - 3:
                        m.img.putpixel((px, py), 0)
                    elif d <= r + .3:
                        m.img.putpixel((px, py), 255 if d > r - .8 or d < r - 2.2 else 140)
        m.dot(x, y, 3, 255)
    if n == 1:
        m.ring(.36, 1, 200)
        for k in range(4):
            m.line([m.at(.62, k * math.tau / 4), m.at(.88, k * math.tau / 4)], 2, 220)
    return m.done(EMBER_RAMP[:1] + EMBER_RAMP[2:6])


# ---------------------------------------------------------------- icons

def _icon(draw):
    return ck.icon(draw, BG, NIGHT)


def _ring(d, S, cx, cy, rx, ry, c, width, glow=None):
    if glow is not None:
        d.ellipse(((cx - rx) * S - 1, (cy - ry) * S - 1, (cx + rx) * S + 1, (cy + ry) * S + 1), outline=ck.a(glow), width=width + 2)
    d.ellipse(((cx - rx) * S, (cy - ry) * S, (cx + rx) * S, (cy + ry) * S), outline=ck.a(c), width=width)


def ring_throw_icon():
    def draw(d, img, S):
        g.glow_spot(img, .62 * S, .42 * S, .3 * S, CRIMSON, .6)
        for k in range(3):
            a0 = 150 + k * 12
            pts = [((.62 + math.cos(math.radians(a)) * (.32 + k * .06)) * S, (.42 + math.sin(math.radians(a)) * (.2 + k * .04)) * S)
                   for a in np.linspace(a0, a0 + 70, 12)]
            d.line(pts, fill=ck.a(EMBER), width=1)
        _ring(d, S, .62, .42, .22, .12, GOLD, max(1, S // 12), CRIMSON)
    return _icon(draw)


def ring_volley_icon():
    def draw(d, img, S):
        # Two rings, crossing
        for x, y, r in ((.34, .62, .19), (.66, .36, .19)):
            g.glow_spot(img, x * S, y * S, r * 1.8 * S, CRIMSON, .6)
            _ring(d, S, x, y, r, r * .72, GOLD, max(1, S // 14), CRIMSON)
    return _icon(draw)


def ring_lash_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .4 * S, CRIMSON, .5)
        for k in range(7):
            t = k / 6
            x = .14 + .72 * t
            y = .5 + .24 * math.sin(t * math.pi * 1.6)
            _ring(d, S, x, y, .08, .06 if k % 2 else .08, GOLD if k % 2 else EMBER, 1)
    return _icon(draw)


def ring_bulwark_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .34 * S, CRIMSON, .7)
        _ring(d, S, .5, .5, .38, .14, EMBER, max(1, S // 22))
        _ring(d, S, .5, .5, .14, .38, EMBER, max(1, S // 22))
        _ring(d, S, .5, .5, .34, .34, GOLD, max(1, S // 14), CRIMSON)
        d.ellipse((.45 * S, .45 * S, .55 * S, .55 * S), fill=ck.a(HOT))
    return _icon(draw)


def ring_strike_icon():
    def draw(d, img, S):
        g.glow_spot(img, .3 * S, .5 * S, .22 * S, CRIMSON, .9)
        for k in range(4):
            r = .14 + k * .1
            d.arc(((.3 - r) * S, (.5 - r * 1.3) * S, (.3 + r) * S, (.5 + r * 1.3) * S), -60, 60, fill=ck.a(GOLD if k % 2 == 0 else EMBER),
                  width=max(1, S // 20))
        for k in range(3):
            _ring(d, S, .24 + k * .04, .5, .06, .14, GOLD, 1)
    return _icon(draw)


def ring_ascent_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .78 * S, .3 * S, CRIMSON, .8)
        for k in range(3):
            _ring(d, S, .5, .84 - k * .09, .26 - k * .04, .05, GOLD if k == 1 else EMBER, max(1, S // 22))
        for x in (.38, .5, .62):
            d.line((x * S, .62 * S, x * S, .16 * S), fill=ck.a(EMBER if x != .5 else HOT), width=1)
        d.polygon([(.4 * S, .26 * S), (.6 * S, .26 * S), (.5 * S, .1 * S)], fill=ck.a(HOT))
    return _icon(draw)


def ring_maelstrom_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .44 * S, CRIMSON, .9)
        for k in range(8):
            t = k / 7
            a = t * math.pi * 3
            r = .08 + .3 * t
            x, y = .5 + math.cos(a) * r, .55 - .4 * t + math.sin(a) * r * .3
            _ring(d, S, x, y, .05 + .07 * t, .03 + .03 * t, GOLD if k % 2 else EMBER, 1)
        d.ellipse((.46 * S, .5 * S, .54 * S, .58 * S), fill=ck.a(HOT))
    return _icon(draw)


ICONS = (("ring_throw", ring_throw_icon), ("ring_volley", ring_volley_icon), ("ring_lash", ring_lash_icon),
         ("ring_bulwark", ring_bulwark_icon), ("ring_strike", ring_strike_icon), ("ring_ascent", ring_ascent_icon),
         ("ring_maelstrom", ring_maelstrom_icon))


def _cover(d, img, W, H):
    # Eight rings round a flame (a carnelian at its heart), a gold fretwork border
    cx, cy = W / 2, H / 2
    for k in range(8):
        a = k * math.pi / 4
        x, y = cx + math.cos(a) * 15, cy + math.sin(a) * 15
        d.ellipse((x - 4, y - 4, x + 4, y + 4), outline=GOLD + (255,), width=2)
    d.polygon([(cx, cy - 9), (cx + 5, cy + 2), (cx, cy + 7), (cx - 5, cy + 2)], fill=EMBER + (255,))
    d.ellipse((cx - 3, cy - 2, cx + 3, cy + 4), fill=CRIMSON + (255,))
    d.ellipse((cx - 1, cy - 1, cx + 1, cy + 1), fill=(255, 255, 255, 255))
    for x, y in ((8, 8), (W - 9, 8), (8, H - 9), (W - 9, H - 9)):
        d.rectangle((x - 2, y - 2, x + 2, y + 2), outline=GOLD + (255,), width=1)


def main():
    g.save(bronze_texture(), "textures/entity/rings/bronze.png")
    g.save(gold_texture(), "textures/entity/rings/gold.png")
    g.save(ember_texture(), "textures/entity/rings/ember.png")
    g.save(disc_texture(), "textures/entity/rings/disc.png")
    g.save(shock_texture(), "textures/entity/rings/shock.png")
    for n in range(1, 8):
        g.save(seal_texture(n), f"textures/entity/rings/seal_{n}.png")
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    hide = [(46, 10, 10), (86, 20, 18), (138, 34, 26), (186, 58, 40)]
    tex = ck.codex_texture(hide, GOLD, (150, 100, 40), CRIMSON, _cover, 5203)
    ck.write_book("eight_rings_codex", ck.codex_icon((46, 10, 10), (110, 26, 20), (180, 52, 36), GOLD, (150, 100, 40), CRIMSON), tex)
    ck.write_ring("rings", ck.ring((40, 16, 8), BRONZE, GOLD, BRONZE_DARK, CRIMSON, EMBER))


if __name__ == "__main__":
    main()
