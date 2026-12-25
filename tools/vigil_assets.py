#!/usr/bin/env python3
"""Necromancy, the Order of the Vigil: its spells' icons, its codex and ring, the pixel textures its scenes are built with (sixteen pixels to the block). Original
drawings.

Called by gen_assets.py (run that one). Spectral blue for a memory that is read, sickly green for what is spent, dark violet for a law, ghostly white for one who is there.
"""
import math

import numpy as np
from PIL import Image, ImageDraw

import codex_kit as ck
import gen_assets as g
from bone_assets import _cracks, _noise
from frost_assets import _poly

GHOST, BLUE, GREEN, VIOLET, NIGHT, STONE, IVORY = (234, 242, 255, 255), (112, 168, 255, 255), (132, 226, 118, 255), (138, 84, 214, 255), (16, 14, 34, 255), (122, 124, 152, 255), (232, 224, 200, 255)
LIGHT, DARK = (74, 78, 128), (20, 18, 46)


# ---------------------------------------------------------------- textures

def tomb_texture():
    """16 x 16 black stone, dressed and old: near blacks, a vein of violet, a chipped edge. Repeats."""
    rnd = np.random.default_rng(301)
    tones = [(22, 21, 30), (32, 31, 42), (42, 41, 54), (56, 55, 70)]
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            k = int(rnd.choice([0, 1, 1, 1, 2, 2])) - (1 if y in (7, 15) or x == (3 if y < 8 else 11) else 0)
            img.putpixel((x, y), tones[max(0, k)] + (255,))
    for x, y in ((5, 2), (6, 3), (6, 4), (13, 10), (12, 11), (12, 12)):
        img.putpixel((x, y), (74, 54, 112, 255))
    for x, y in ((9, 0), (1, 8), (14, 8)):
        img.putpixel((x, y), tones[3] + (255,))
    return img


def shroud_texture():
    """16 x 16 thin cloth hanging in folds, white (see-through and tinted in game). Repeats."""
    rnd = np.random.default_rng(302)
    img = Image.new("RGBA", (16, 16))
    folds = [230, 244, 255, 250, 226, 208, 222, 242, 255, 246, 228, 206, 216, 238, 252, 240]
    for x in range(16):
        for y in range(16):
            v = folds[x] - int(rnd.integers(0, 10))
            img.putpixel((x, y), (v, v, min(255, v + 6), 255))
    return img


def plot_texture():
    """64 x 64 (four blocks): old hallowed ground: grey grass, bare earth, violet flowers of the dead."""
    S = 64
    rnd = np.random.default_rng(303)
    n = _noise(S, S, (9, 9), 304) * .6 + _noise(S, S, (22, 22), 305) * .4
    yy, xx = np.mgrid[0:S, 0:S]
    d = np.hypot(xx - S / 2 + .5, yy - S / 2 + .5) / (S / 2)
    tones = [(52, 52, 58), (70, 72, 74), (90, 94, 92), (116, 120, 114)]
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    for y in range(S):
        for x in range(S):
            if d[y, x] + (n[y, x] - .5) * .7 < .76 or d[y, x] < .97 and rnd.random() < .05:
                img.putpixel((x, y), tones[int(np.clip(n[y, x] * 6 - 1.4 + rnd.integers(-1, 2) * .7, 0, 3))] + (255,))
    for _ in range(12):
        a, r = rnd.random() * math.tau, math.sqrt(rnd.random()) * S * .32
        x, y = int(S / 2 + math.cos(a) * r), int(S / 2 + math.sin(a) * r)
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            img.putpixel((x + dx, y + dy), (126, 84, 190, 255))
        img.putpixel((x, y), (224, 206, 255, 255))
    return img


def seal_texture():
    """96 x 96, see-through: an old funeral seal in pixels: two rings, letters of no language between them, a lantern's star at its heart."""
    S = 96
    rnd = np.random.default_rng(306)
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    yy, xx = np.mgrid[0:S, 0:S]
    d, a = np.hypot(xx - S / 2 + .5, yy - S / 2 + .5), np.arctan2(yy - S / 2 + .5, xx - S / 2 + .5)
    glyphs = rnd.random((28, 3, 5)) < .52
    for y in range(S):
        for x in range(S):
            r, t = d[y, x], a[y, x] / math.tau * 28 % 28
            if 44.6 < r < 46.4 or 34.4 < r < 35.6 or 14.2 < r < 15.4:
                img.putpixel((x, y), (150, 96, 230, 255))
            elif 37 <= r < 43 and t % 1 < .72 and glyphs[int(t), int(t % 1 / .24), min(4, int((r - 37) / 1.2))]:
                img.putpixel((x, y), (206, 170, 255, 255))
            elif r < 34 and r > 15:
                k = abs(math.sin(a[y, x] * 4)) * 34
                if abs(k * .55 + 14.5 - r) < .8:
                    img.putpixel((x, y), (118, 72, 196, 255))
    return img


# ---------------------------------------------------------------- icons

def _lantern(d, S, x, y, k, light=BLUE):
    d.rectangle(((x - .10 * k) * S, (y - .12 * k) * S, (x + .10 * k) * S, (y + .12 * k) * S), fill=NIGHT)
    d.rectangle(((x - .065 * k) * S, (y - .085 * k) * S, (x + .065 * k) * S, (y + .085 * k) * S), fill=light)
    d.rectangle(((x - .025 * k) * S, (y - .05 * k) * S, (x + .025 * k) * S, (y + .05 * k) * S), fill=GHOST)
    d.rectangle(((x - .05 * k) * S, (y - .17 * k) * S, (x + .05 * k) * S, (y - .12 * k) * S), fill=NIGHT)


def _veiled(d, S, x, y, k, c=GHOST):
    _poly(d, S, [(x, y - .30 * k), (x + .10 * k, y - .22 * k), (x + .15 * k, y), (x + .20 * k, y + .32 * k), (x - .20 * k, y + .32 * k), (x - .15 * k, y), (x - .10 * k, y - .22 * k)], c, w=.02)
    d.ellipse(((x - .055 * k) * S, (y - .22 * k) * S, (x + .055 * k) * S, (y - .08 * k) * S), fill=NIGHT)


def _flame(d, S, x, y, k, c=BLUE):
    _poly(d, S, [(x, y - .24 * k), (x + .11 * k, y - .02 * k), (x + .09 * k, y + .13 * k), (x, y + .19 * k), (x - .09 * k, y + .13 * k), (x - .11 * k, y - .02 * k)], c, w=0)
    _poly(d, S, [(x, y - .08 * k), (x + .05 * k, y + .05 * k), (x, y + .14 * k), (x - .05 * k, y + .05 * k)], GHOST, w=0)


def knell_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .55 * S, .5 * S, VIOLET[:3], .8)
        _poly(d, S, [(.42, .16), (.58, .16), (.68, .30), (.72, .58), (.86, .74), (.14, .74), (.28, .58), (.32, .30)], (112, 100, 142, 255))
        d.line((.34 * S, .34 * S, .30 * S, .62 * S), fill=(206, 196, 230, 255), width=int(.045 * S))
        d.rectangle((.44 * S, .74 * S, .56 * S, .86 * S), fill=VIOLET)
        for y in (.42, .50, .58):
            d.line((.40 * S, y * S, .62 * S, y * S), fill=VIOLET, width=int(.025 * S))
    return ck.icon(draw, LIGHT, DARK)


def bearers_icon():
    def draw(d, img, S):
        for x, y, k in ((.26, .46, .9), (.74, .46, .9), (.14, .62, 1.05), (.86, .62, 1.05)):
            _veiled(d, S, x, y, k)
        _poly(d, S, [(.36, .52), (.64, .52), (.70, .92), (.30, .92)], NIGHT)
        _lantern(d, S, .5, .72, 1.1)
    return ck.icon(draw, LIGHT, DARK)


def guest_icon():
    def draw(d, img, S):
        d.rectangle((.24 * S, .10 * S, .76 * S, .92 * S), fill=NIGHT)
        g.glow_spot(img, .5 * S, .5 * S, .42 * S, BLUE[:3], 1)
        _veiled(ImageDraw.Draw(img), S, .5, .56, 1.15)
        ImageDraw.Draw(img).rectangle((.18 * S, .90 * S, .82 * S, .96 * S), fill=STONE)
    return ck.icon(draw, LIGHT, DARK)


def step_icon():
    def draw(d, img, S):
        for i, (x, y, r) in enumerate(((.20, .84, 0), (.40, .72, 1), (.34, .54, 0), (.56, .44, 1), (.52, .26, 0), (.76, .16, 1))):
            c = tuple(int(DARK[k] + (BLUE[k] - DARK[k]) * (i + 4) / 9) for k in range(3)) + (255,)
            d.ellipse(((x - .06) * S, (y - .09) * S, (x + .06) * S, (y + .05) * S), fill=c)
            d.ellipse(((x - .045) * S, (y + .045) * S, (x + .045) * S, (y + .11) * S), fill=c)
    return ck.icon(draw, LIGHT, DARK)


def plot_icon():
    def draw(d, img, S):
        for x, y, k in ((.24, .60, .8), (.76, .60, .8), (.5, .50, 1.15)):
            _poly(d, S, [(x - .13 * k, y + .30 * k), (x - .13 * k, y - .20 * k), (x, y - .32 * k), (x + .13 * k, y - .20 * k), (x + .13 * k, y + .30 * k)], STONE)
            for j in range(3):
                d.line(((x - .07 * k) * S, (y - .10 * k + j * .09 * k) * S, (x + .07 * k) * S, (y - .10 * k + j * .09 * k) * S), fill=VIOLET, width=int(.022 * S))
        d.rectangle((.04 * S, .84 * S, .96 * S, .93 * S), fill=(92, 96, 94, 255))
    return ck.icon(draw, LIGHT, DARK)


def graft_icon():
    def draw(d, img, S):
        d.line((.5 * S, .10 * S, .5 * S, .90 * S), fill=NIGHT, width=int(.13 * S))
        d.line((.5 * S, .12 * S, .5 * S, .88 * S), fill=IVORY, width=int(.08 * S))
        for i, y in enumerate((.24, .40, .56, .72)):
            for s in (-1, 1):
                w = [.30, .36, .34, .26][i]
                p = [(.5 * S, y * S), ((.5 + s * w) * S, (y + .01) * S), ((.5 + s * (w + .04)) * S, (y + .13) * S)]
                d.line(p, fill=NIGHT, width=int(.10 * S), joint="curve")
                d.line(p, fill=IVORY, width=int(.055 * S), joint="curve")
            d.rectangle((.47 * S, (y - .03) * S, .53 * S, (y + .03) * S), fill=BLUE)
    return ck.icon(draw, LIGHT, DARK)


def vigil_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .44 * S, .55 * S, BLUE[:3], .9)
        _lantern(d, S, .5, .56, 2.6)
        _flame(d, S, .5, .54, .75)
        d.arc((.36 * S, .02 * S, .64 * S, .30 * S), 180, 360, fill=NIGHT, width=int(.05 * S))
    return ck.icon(draw, LIGHT, DARK)


def procession_icon():
    def draw(d, img, S):
        _poly(d, S, [(.12, .94), (.12, .24), (.32, .08), (.68, .08), (.88, .24), (.88, .94)], (36, 34, 48, 255))
        d.rectangle((.27 * S, .30 * S, .73 * S, .94 * S), fill=(150, 176, 240, 255))
        d.pieslice((.27 * S, .14 * S, .73 * S, .60 * S), 180, 360, fill=(150, 176, 240, 255))
        for x, y, k in ((.40, .62, .55), (.60, .62, .55), (.50, .74, .8)):
            _veiled(d, S, x, y, k)
        _lantern(d, S, .62, .80, .6, GREEN)
        for x in (.19, .81):
            d.rectangle(((x - .025) * S, .40 * S, (x + .025) * S, .80 * S), fill=VIOLET)
    return ck.icon(draw, LIGHT, DARK)


ICONS = [("the_knell", knell_icon), ("pallbearers", bearers_icon), ("the_guest", guest_icon), ("last_step", step_icon), ("perpetual_plot", plot_icon), ("ivory_graft", graft_icon), ("the_vigil", vigil_icon),
         ("grand_procession", procession_icon)]


def main():
    for name, art in (("tomb", tomb_texture), ("shroud", shroud_texture), ("plot", plot_texture), ("seal", seal_texture)):
        g.save(art(), f"textures/entity/vigil/{name}.png")
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    ck.write_book("vigil_codex", None, None)
    ck.write_ring("vigil", ck.ring((14, 14, 28), (84, 86, 112), (176, 180, 214), (46, 46, 70), (84, 130, 240), (222, 236, 255)))


if __name__ == "__main__":
    main()
