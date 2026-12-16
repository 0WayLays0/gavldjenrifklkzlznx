#!/usr/bin/env python3
"""The Plague Claws' art: the claw's skin (wrapped round the horns that draw the claws, greyscale so the game tints it
blood red, toxic green over it: pale ridges down its length, dark grooves between, a bright edge), the trail of energy
(a soft band, brightest along its middle), the ring of a burst, the spell icons, the Codex of the Plague Claws
(blood-red leather, blackened bronze fittings, three green claw marks torn across its covers, a green gem) and its
affinity ring.

Called by gen_assets.py (run that one, or this file alone). Original art, drawn here (the colours after the user's
moodboard: blood red, glowing toxic green, curved claws; the shapes are this file's own).
"""
import math

import numpy as np
from PIL import Image, ImageDraw

import codex_kit as ck
import gen_assets as g

BLOOD = (192, 20, 46)
DEEP = (58, 3, 12)
DARK = (24, 2, 6)
GREEN = (156, 255, 58)
LIME = (226, 255, 154)
BRONZE = (120, 92, 52)
BRONZE_DARK = (54, 40, 22)
BG = (40, 6, 12)
NIGHT = (10, 2, 4)


def claw_texture():
    """32 x 64, wrapped round a claw (U round it, V from the point at 0 to the root at 1): pale ridges down its length,
    dark grooves between, brighter towards the point."""
    w, h = 32, 64
    a = np.zeros((h, w), np.float32)
    rng = np.random.default_rng(9101)
    for y in range(h):
        for x in range(w):
            ridge = .5 + .5 * math.cos(x / w * math.pi * 2 * 3 + math.sin(y * .15) * .8)
            tip = 1 - y / h
            a[y, x] = .45 + .35 * ridge + .25 * tip
    a += rng.normal(0, .04, a.shape)
    a = np.clip(a, 0, 1)
    img = np.zeros((h, w, 4), np.uint8)
    img[..., 0] = img[..., 1] = img[..., 2] = (a * 255).astype(np.uint8)
    img[..., 3] = 255
    return Image.fromarray(img, "RGBA")


def trail_texture():
    """64 x 16 (U along the trail, V across it): a soft band, brightest along its middle (greyscale, drawn added)."""
    w, h = 64, 16
    img = np.zeros((h, w, 4), np.uint8)
    for y in range(h):
        v = abs((y + .5) / h - .5) * 2
        k = max(0.0, 1 - v) ** 1.6
        for x in range(w):
            flick = .85 + .15 * math.sin(x * .7) * math.sin(x * .23 + 1)
            c = int(255 * min(1, k * flick + (.6 if v < .12 else 0) * k))
            img[y, x] = (c, c, c, 255)
    return Image.fromarray(img, "RGBA")


def ring_texture():
    """64 x 64: a soft ring, a thin bright line inside it, ragged claw-like nicks round its rim (greyscale, added)."""
    s = 64
    img = np.zeros((s, s, 4), np.uint8)
    for y in range(s):
        for x in range(s):
            dx, dy = (x + .5) / s * 2 - 1, (y + .5) / s * 2 - 1
            d = math.hypot(dx, dy)
            a = math.atan2(dy, dx)
            nick = .04 * max(0.0, math.sin(a * 9)) ** 8
            k = math.exp(-((d - .82 + nick) / .07) ** 2) + .7 * math.exp(-((d - .66) / .02) ** 2)
            c = int(255 * min(1, k))
            img[y, x] = (c, c, c, 255)
    return Image.fromarray(img, "RGBA")


# ---------------------------------------------------------------- icons

def _icon(draw):
    return ck.icon(draw, BG, NIGHT)


def _claw(d, S, pts, width):
    """A curved claw through pts (0 to 1 coordinates), thick at its first point, sharp at its last: green edge, red body."""
    n = len(pts)
    for i in range(n - 1):
        t = i / (n - 1)
        wdt = max(1, int(width * S / 32 * (1 - t)))
        (x0, y0), (x1, y1) = pts[i], pts[i + 1]
        d.line((x0 * S, y0 * S, x1 * S, y1 * S), fill=ck.a(GREEN), width=wdt + 2)
    for i in range(n - 1):
        t = i / (n - 1)
        wdt = max(1, int(width * S / 32 * (1 - t)))
        (x0, y0), (x1, y1) = pts[i], pts[i + 1]
        d.line((x0 * S, y0 * S, x1 * S, y1 * S), fill=ck.a(BLOOD), width=wdt)


def _arc(cx, cy, r, a0, a1, n=8):
    return [(cx + math.cos(a0 + (a1 - a0) * i / (n - 1)) * r, cy + math.sin(a0 + (a1 - a0) * i / (n - 1)) * r) for i in range(n)]


def predator_rake_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .4 * S, GREEN, .5)
        for k in range(3):
            _claw(d, S, _arc(.1 + k * .14, .95 - k * .14, .62, -1.25, -.1), 4)
    return _icon(draw)


def circular_rend_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .3 * S, GREEN, .6)
        for k in range(4):
            a0 = k * math.pi / 2
            _claw(d, S, _arc(.5, .5, .32, a0, a0 + 1.2), 4)
        d.ellipse((.44 * S, .44 * S, .56 * S, .56 * S), fill=ck.a(LIME))
    return _icon(draw)


def judgment_claw_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .82 * S, .35 * S, GREEN, .8)
        for k in (-1, 0, 1):
            x = .5 + k * .16
            _claw(d, S, [(x, .08), (x + .02, .3), (x + .05 * (1 + abs(k)), .52), (x + .11, .7)], 6)
        d.arc((.2 * S, .74 * S, .8 * S, .94 * S), 0, 360, fill=ck.a(BLOOD), width=max(1, S // 20))
    return _icon(draw)


def laceration_rain_icon():
    def draw(d, img, S):
        g.glow_spot(img, .6 * S, .5 * S, .35 * S, GREEN, .4)
        rng = np.random.default_rng(77)
        for k in range(6):
            x, y = .15 + rng.uniform(0, .6), .15 + rng.uniform(0, .6)
            bend = rng.uniform(-.4, .4)
            _claw(d, S, [(x, y), (x + .08, y + .05 + bend * .05), (x + .18, y + .06 + bend * .08)], 3)
    return _icon(draw)


def void_claws_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .45 * S, GREEN, .9)
        for k in range(5):
            a = k * 2 * math.pi / 5 - math.pi / 2
            x0, y0 = .5 + math.cos(a) * .44, .5 + math.sin(a) * .44
            x1, y1 = .5 + math.cos(a + .5) * .12, .5 + math.sin(a + .5) * .12
            _claw(d, S, [(x0, y0), ((x0 + x1) / 2 + math.cos(a + 1.6) * .08, (y0 + y1) / 2 + math.sin(a + 1.6) * .08), (x1, y1)], 5)
        d.ellipse((.42 * S, .42 * S, .58 * S, .58 * S), fill=ck.a(BLOOD), outline=ck.a(LIME))
    return _icon(draw)


ICONS = (("predator_rake", predator_rake_icon), ("circular_rend", circular_rend_icon), ("judgment_claw", judgment_claw_icon),
         ("laceration_rain", laceration_rain_icon), ("void_claws", void_claws_icon))


def _cover(d, img, W, H):
    # Three green claw marks torn across the cover, a blood-red glow under them, bronze corners
    cx, cy = W / 2, H / 2
    for k in (-1, 0, 1):
        pts = [(cx - 12 + k * 6, cy - 14), (cx - 4 + k * 6, cy - 2), (cx + 6 + k * 6, cy + 14)]
        d.line(pts, fill=DARK + (255,), width=4)
        d.line(pts, fill=GREEN + (255,), width=2)
        d.line(pts, fill=LIME + (255,), width=1)
    for x, y in ((8, 8), (W - 9, 8), (8, H - 9), (W - 9, H - 9)):
        d.ellipse((x - 2, y - 2, x + 2, y + 2), outline=BRONZE + (255,), width=1)


def main():
    g.save(claw_texture(), "textures/entity/claws/claw.png")
    g.save(trail_texture(), "textures/entity/claws/trail.png")
    g.save(ring_texture(), "textures/entity/claws/ring.png")
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    hide = [(30, 2, 8), (70, 6, 16), (120, 12, 28), (160, 18, 36)]
    tex = ck.codex_texture(hide, BRONZE, BRONZE_DARK, GREEN, _cover, 9120)
    ck.write_book("plague_claws_codex", ck.codex_icon((30, 2, 8), (90, 8, 20), (150, 16, 34), BRONZE, BRONZE_DARK, GREEN), tex)
    ck.write_ring("claws", ck.ring((30, 2, 8), BRONZE, (180, 150, 96), BRONZE_DARK, GREEN, LIME))


if __name__ == "__main__":
    main()
