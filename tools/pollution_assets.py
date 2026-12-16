#!/usr/bin/env python3
"""Polluted Magic's art: a thick smoke painted solid and hard-edged, like Dispersement's but foul (black outlines and
seams, a body of soot and dried blood, crimson where the light catches its lobes, rare specks of red), four billows
each in four stages (whole, holed, in shreds, last scraps); the spell icons; the Codex of Polluted Mana (black and
crimson leather, blackened iron fittings, a red bolt out of a cloud of smoke on its covers, a ruby at its heart) and
its affinity ring. Its red lightning is drawn in the game (the glyph stroke, tinted).

Called by gen_assets.py (run that one, or this file alone). Original art, drawn here (the colours after the user's
references: thick red and black swirling smoke, red lightning; the shapes are this file's own).
"""
import math

import numpy as np
from PIL import Image

import codex_kit as ck
import gen_assets as g
import smoke_assets as sm

OUTLINE = (12, 4, 6)
SOOT = (22, 14, 16)
DRIED = (40, 18, 22)
BLOOD = (78, 16, 24)
CRIMSON = (168, 28, 40)
RED = (236, 44, 56)
EMBER = (255, 132, 104)
IRON = (120, 112, 118)
IRON_DARK = (54, 48, 54)
BG = (44, 8, 14)
NIGHT = (10, 2, 4)
CELL = sm.CELL


def _paint_smog(mask, light, seam, rng):
    """Colours a billow as the polluted smoke: black outline and seams, each lobe rounded by the light (a crimson rim on top,
    dried blood, mostly soot below), a rare speck of red."""
    h, w = mask.shape
    out = np.zeros((h, w, 4), np.uint8)
    depth = sm._depth(mask)
    n = sm._noise(rng, h, w, ((4, 1.0), (8, .5)))
    for yy in range(h):
        for xx in range(w):
            if not mask[yy, xx]:
                continue
            l = light[yy, xx] + .12 * n[yy, xx]
            if depth[yy, xx] <= 1 or seam[yy, xx]:
                c = OUTLINE
            elif l > .72:
                c = RED if n[yy, xx] > .62 else CRIMSON
            elif l > .4:
                c = BLOOD
            elif l > -.05:
                c = DRIED
            else:
                c = SOOT
            if depth[yy, xx] >= 4 and n[yy, xx] > .5 and (xx * 7 + yy * 3) % 13 == 0:
                c = EMBER
            out[yy, xx] = c + (255,)
    return out


def smog_texture():
    """256 x 256: a 4 x 4 sheet, four billows (a bank, a heap, a long drift, a leaning heap), one a row, each in four
    stages: whole, holed, in shreds, last scraps."""
    sheet = np.zeros((CELL * 4, CELL * 4, 4), np.uint8)
    for kind in range(4):
        field, light, seam = sm._puff(kind, np.random.default_rng(8371 + kind))
        holes = sm._noise(np.random.default_rng(8381 + kind), CELL, CELL, ((6, 1.0), (12, .5)))
        for stage in range(4):
            mask = (field > stage * .04) & (holes < .78 - stage * .32)
            img = _paint_smog(mask, light, seam, np.random.default_rng(8391 + kind * 4 + stage))
            sheet[kind * CELL:(kind + 1) * CELL, stage * CELL:(stage + 1) * CELL] = img
    return Image.fromarray(sheet, "RGBA")


# ---------------------------------------------------------------- icons

def _icon(draw):
    return ck.icon(draw, BG, NIGHT)


def _blob(d, S, cx, cy, r, c, edge=OUTLINE):
    d.ellipse(((cx - r) * S - 1, (cy - r) * S - 1, (cx + r) * S + 1, (cy + r) * S + 1), fill=ck.a(edge))
    d.ellipse(((cx - r) * S, (cy - r) * S, (cx + r) * S, (cy + r) * S), fill=ck.a(c))


def _bolt(d, S, pts, width=2, core=True):
    """A jagged bolt through {@code pts} (0 to 1): a red stroke, a pale core."""
    xy = [(x * S, y * S) for x, y in pts]
    d.line(xy, fill=ck.a(RED), width=max(1, S * width // 32), joint="curve")
    if core:
        d.line(xy, fill=ck.a(EMBER), width=1)


def _zig(x0, y0, x1, y1, n, amp, seed):
    rng = np.random.default_rng(seed)
    pts = [(x0, y0)]
    for i in range(1, n):
        t = i / n
        dx, dy = x1 - x0, y1 - y0
        ln = math.hypot(dx, dy) or 1
        ox, oy = -dy / ln, dx / ln
        k = (rng.uniform(-1, 1)) * amp
        pts.append((x0 + dx * t + ox * k, y0 + dy * t + oy * k))
    pts.append((x1, y1))
    return pts


def red_miasma_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .62 * S, .42 * S, CRIMSON, .7)
        for x, y, r, c in ((.24, .62, .14, DRIED), (.76, .6, .15, DRIED), (.5, .5, .2, BLOOD), (.36, .42, .13, BLOOD),
                           (.64, .4, .14, CRIMSON), (.5, .72, .16, SOOT), (.3, .76, .1, SOOT), (.72, .78, .1, SOOT)):
            _blob(d, S, x, y, r, c)
        _bolt(d, S, _zig(.56, .36, .44, .9, 5, .06, 11))
    return _icon(draw)


def contagion_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .4 * S, CRIMSON, .6)
        spots = ((.22, .72), (.5, .34), (.8, .66))
        _bolt(d, S, _zig(.22, .72, .5, .34, 4, .05, 21), 2)
        _bolt(d, S, _zig(.5, .34, .8, .66, 4, .05, 22), 2)
        for x, y in spots:
            _blob(d, S, x, y, .13, BLOOD)
            _blob(d, S, x - .03, y - .03, .06, CRIMSON, CRIMSON)
            d.ellipse(((x - .02) * S, (y - .02) * S, (x + .02) * S, (y + .02) * S), fill=ck.a(EMBER))
    return _icon(draw)


def crimson_storm_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .3 * S, RED, .8)
        for k in range(3):
            r = .2 + k * .1
            box = ((.5 - r) * S, (.5 - r * .75) * S, (.5 + r) * S, (.5 + r * .75) * S)
            d.arc(box, k * 70, k * 70 + 230, fill=ck.a(OUTLINE), width=max(2, S // 9))
            d.arc(box, k * 70 + 15, k * 70 + 215, fill=ck.a(BLOOD if k else CRIMSON), width=max(1, S // 18))
        for k in range(3):
            a0 = k * 2.1 + .4
            pts = [(.5 + math.cos(a0 + t * .9) * .3, .5 + math.sin(a0 + t * .9) * .22) for t in np.linspace(0, 1, 5)]
            _bolt(d, S, pts, 1)
        _blob(d, S, .5, .5, .06, RED, CRIMSON)
    return _icon(draw)


def scarlet_collapse_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .45 * S, RED, .9)
        for k in range(10):
            a = k * math.pi / 5
            _blob(d, S, .5 + math.cos(a) * .36, .5 + math.sin(a) * .36, .08, SOOT if k % 2 else DRIED)
        for k in range(6):
            a = k * math.pi / 3 + .3
            _bolt(d, S, _zig(.5, .5, .5 + math.cos(a) * .3, .5 + math.sin(a) * .3, 3, .04, 40 + k), 1, False)
        _blob(d, S, .5, .5, .15, CRIMSON, OUTLINE)
        _blob(d, S, .5, .5, .08, RED, RED)
        d.ellipse((.47 * S, .47 * S, .53 * S, .53 * S), fill=ck.a(EMBER))
    return _icon(draw)


ICONS = (("red_miasma", red_miasma_icon), ("contagion", contagion_icon), ("crimson_storm", crimson_storm_icon),
         ("scarlet_collapse", scarlet_collapse_icon))


def _cover(d, img, W, H):
    # A cloud of smoke with a red bolt falling out of it, blackened iron corners
    cx, cy = W / 2, H / 2
    for x, y, r, c in ((-8, -6, 6, DRIED), (8, -6, 6, DRIED), (0, -9, 8, BLOOD), (-3, -4, 6, BLOOD), (4, -3, 5, CRIMSON)):
        d.ellipse((cx + x - r - 1, cy + y - r - 1, cx + x + r + 1, cy + y + r + 1), fill=OUTLINE + (255,))
        d.ellipse((cx + x - r, cy + y - r, cx + x + r, cy + y + r), fill=c + (255,))
    pts = [(cx + 2, cy), (cx - 2, cy + 5), (cx + 2, cy + 6), (cx - 3, cy + 13)]
    d.line(pts, fill=RED + (255,), width=2)
    d.line(pts, fill=EMBER + (255,), width=1)
    for x, y in ((8, 8), (W - 9, 8), (8, H - 9), (W - 9, H - 9)):
        d.ellipse((x - 2, y - 2, x + 2, y + 2), outline=IRON + (255,), width=1)


def main():
    g.save(smog_texture(), "textures/entity/polluted/smog.png")
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    hide = [(14, 4, 6), (36, 8, 12), (64, 12, 20), (96, 18, 28)]
    tex = ck.codex_texture(hide, IRON, IRON_DARK, RED, _cover, 8120)
    ck.write_book("polluted_codex", ck.codex_icon((14, 4, 6), (50, 10, 16), (96, 18, 28), IRON, IRON_DARK, RED), tex)
    ck.write_ring("polluted", ck.ring((14, 4, 6), IRON, (176, 168, 172), IRON_DARK, CRIMSON, RED))


if __name__ == "__main__":
    main()
