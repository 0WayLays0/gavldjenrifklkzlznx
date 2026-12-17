#!/usr/bin/env python3
"""Disaster Obsidian's art: the obsidian's skin (wrapped round the faceted horns that draw its spikes, opaque: greyscale
facets, a pale edge down each, glassy streaks and glints, so the game tints it near black like real obsidian), the ring of its glow on the ground, the spell
icons, the Codex of Disaster Obsidian (black-violet glass covers, iron fittings, a cluster of magenta-lit spikes on its
covers, a magenta gem) and its affinity ring.

Called by gen_assets.py (run that one, or this file alone). Original art, drawn here (the colours after the user's
moodboard: deep black, dark violet and magenta, sharp spikes; the shapes are this file's own).
"""
import math

import numpy as np
from PIL import Image

import codex_kit as ck
import gen_assets as g

BLACK = (20, 8, 28)
VIOLET = (92, 42, 128)
PURPLE = (138, 60, 200)
MAGENTA = (255, 47, 160)
PINK = (255, 150, 210)
IRON = (96, 92, 104)
IRON_DARK = (40, 36, 46)
BG = (24, 8, 32)
NIGHT = (8, 2, 12)


def shard_texture():
    """30 x 64, wrapped round a five-sided spike (U round it, V from the point at 0 to the root at 1), opaque: like real
    obsidian, each facet dark, a paler edge where two meet, a faint glassy streak and scattered glints (the game tints it
    near black)."""
    w, h = 30, 64
    rng = np.random.default_rng(9201)
    img = np.zeros((h, w, 4), np.uint8)
    for y in range(h):
        for x in range(w):
            f = (x % 6) / 6.0
            edge = math.exp(-((f - 0.0) / .12) ** 2) + math.exp(-((f - 1.0) / .12) ** 2)
            body = .32 + .18 * (1 - abs(f - .5) * 2)
            streak = .1 * max(0.0, math.sin(x * 1.7 + y * .11)) ** 6
            glint = .45 if rng.random() < .05 else 0.0
            v = min(1, body + .5 * edge + streak + glint + rng.normal(0, .02))
            c = int(255 * max(0, v))
            img[y, x] = (c, c, c, 255)
    return Image.fromarray(img, "RGBA")


def ring_texture():
    """64 x 64: a soft ring of glow with jagged spikes of light round its rim (greyscale, drawn added)."""
    s = 64
    img = np.zeros((s, s, 4), np.uint8)
    for y in range(s):
        for x in range(s):
            dx, dy = (x + .5) / s * 2 - 1, (y + .5) / s * 2 - 1
            d = math.hypot(dx, dy)
            a = math.atan2(dy, dx)
            spike = .08 * max(0.0, math.cos(a * 7)) ** 12
            k = math.exp(-((d - .8 - spike) / .06) ** 2) + .4 * math.exp(-((d - .5) / .25) ** 2)
            c = int(255 * min(1, k))
            img[y, x] = (c, c, c, 255)
    return Image.fromarray(img, "RGBA")


# ---------------------------------------------------------------- icons

def _icon(draw):
    return ck.icon(draw, BG, NIGHT)


def _spike(d, S, x, y, w, hgt, lean=0.0):
    """A spike of obsidian standing on (x, y), w wide, hgt high, leaning: dark faces, a violet lit side, a magenta root."""
    tip = ((x + lean) * S, (y - hgt) * S)
    left, right, mid = ((x - w / 2) * S, y * S), ((x + w / 2) * S, y * S), (x * S, y * S)
    d.polygon([left, tip, right], fill=ck.a(BLACK), outline=ck.a(VIOLET))
    d.polygon([mid, tip, right], fill=ck.a(VIOLET))
    d.line([((x - w / 3) * S, (y - .02) * S), ((x + w / 3) * S, (y - .02) * S)], fill=ck.a(MAGENTA), width=max(1, S // 24))


def obsidian_eruption_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .85 * S, .4 * S, MAGENTA, .9)
        for x, w, hg, ln in ((.24, .14, .36, -.06), (.76, .14, .4, .08), (.38, .16, .55, -.03), (.62, .16, .6, .04), (.5, .2, .78, 0)):
            _spike(d, S, x, .9, w, hg, ln)
    return _icon(draw)


def dark_bastion_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .8 * S, .45 * S, MAGENTA, .7)
        for k in range(7):
            x = .12 + k * .127
            lean = (x - .5) * .3
            _spike(d, S, x, .9, .13, .5 + .25 * (1 - abs(x - .5) * 2) * (k % 2), lean)
        d.ellipse((.43 * S, .62 * S, .57 * S, .76 * S), fill=ck.a(PINK))
    return _icon(draw)


def torment_circle_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .55 * S, .3 * S, MAGENTA, .8)
        for k in range(8):
            a = k * math.pi / 4
            x, y = .5 + math.cos(a) * .36, .55 + math.sin(a) * .28
            lean = (.5 - x) * .5
            _spike(d, S, x, y + .12, .1, .28, lean)
    return _icon(draw)


def cataclysm_lance_icon():
    def draw(d, img, S):
        g.glow_spot(img, .78 * S, .22 * S, .3 * S, MAGENTA, .9)
        pts = [(.12 * S, .88 * S), (.2 * S, .78 * S), (.86 * S, .14 * S), (.78 * S, .26 * S)]
        d.polygon([pts[0], pts[2], pts[1]], fill=ck.a(VIOLET))
        d.polygon([pts[0], pts[3], pts[2]], fill=ck.a(BLACK), outline=ck.a(PURPLE))
        for k in range(6):
            a = k * math.pi / 3
            x, y = .8 + math.cos(a) * .12, .2 + math.sin(a) * .12
            d.line((.8 * S, .2 * S, x * S, y * S), fill=ck.a(PINK), width=1)
    return _icon(draw)


ICONS = (("obsidian_eruption", obsidian_eruption_icon), ("dark_bastion", dark_bastion_icon), ("torment_circle", torment_circle_icon),
         ("cataclysm_lance", cataclysm_lance_icon))


def _cover(d, img, W, H):
    # A cluster of obsidian spikes lit magenta from below, iron corners
    cx, cy = W / 2, H / 2 + 8
    for dx, hg, w in ((-9, 12, 6), (9, 13, 6), (-4, 18, 7), (4, 19, 7), (0, 24, 8)):
        x = cx + dx
        d.polygon([(x - w / 2, cy), (x, cy - hg), (x + w / 2, cy)], fill=BLACK + (255,), outline=PURPLE + (255,))
        d.polygon([(x, cy), (x, cy - hg), (x + w / 2, cy)], fill=VIOLET + (255,))
    d.line([(cx - 13, cy), (cx + 13, cy)], fill=MAGENTA + (255,), width=2)
    for x, y in ((8, 8), (W - 9, 8), (8, H - 9), (W - 9, H - 9)):
        d.ellipse((x - 2, y - 2, x + 2, y + 2), outline=IRON + (255,), width=1)


def main():
    g.save(shard_texture(), "textures/entity/obsidian/shard.png")
    g.save(ring_texture(), "textures/entity/obsidian/ring.png")
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    hide = [(10, 4, 16), (28, 10, 40), (52, 22, 72), (78, 36, 108)]
    tex = ck.codex_texture(hide, IRON, IRON_DARK, MAGENTA, _cover, 9220)
    ck.write_book("disaster_obsidian_codex", ck.codex_icon((10, 4, 16), (36, 14, 52), (72, 32, 100), IRON, IRON_DARK, MAGENTA), tex)
    ck.write_ring("obsidian", ck.ring((10, 4, 16), IRON, (150, 144, 160), IRON_DARK, MAGENTA, PINK))


if __name__ == "__main__":
    main()
