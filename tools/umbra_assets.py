#!/usr/bin/env python3
"""Void Magic's art and sounds (the school of the Eclipse): the small white eyes in its dark, the potions' glass, bark,
moss, leaves, crystal and iron, the twenty spell icons, the longsword of the void as it is held, the blurred shape of one gone by, the shaders that bend
space, drain the world of its colours and cut it in two, the effects' icons, the smoke at the edge of sight, the Codex of the Eclipse, its affinity ring, and eighteen sounds
made here from noise and sines. The darkness itself, and its smoke, are not textures but shaders (shaders/core/umbra_dark, umbra_smoke; void_body: what the Chained Phylactery holds).
Called by gen_assets.py (run that one, or this file alone; needs ffmpeg with libvorbis for the sounds). Original art,
INSPIRED by the user's brief (a living darkness, matte black, white eyes) and by the mood of the pictures they sent;
nothing is copied from them.
"""
import json
import math
import os
import subprocess
import tempfile
import wave

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import codex_kit as ck
import gen_assets as g
from alphard_assets import _tile_noise, _ridged, _ramp, _shade, _blend

# A pale, empty world, and black on it
BG = (206, 216, 222)
NIGHT = (78, 86, 98)
PALE = (232, 238, 248)
DIR = "textures/entity/umbra/"


def _img(rgb, alpha=None):
    h, w = rgb.shape[:2]
    a = np.full((h, w), 255.0) if alpha is None else np.clip(alpha, 0, 255)
    return Image.fromarray(np.dstack([np.clip(rgb, 0, 255), a]).astype(np.uint8), "RGBA")


def _grid(w, h):
    yy, xx = np.mgrid[0:h, 0:w].astype(float)
    return (xx + .5) / w * 2 - 1, (yy + .5) / h * 2 - 1


# ---------------------------------------------------------------- light

def eye():
    """An almond of white light, its corners drawn out, a glow round it."""
    x, y = _grid(128, 64)
    lid = .42 * np.clip(1 - np.abs(x / .72) ** 1.7, 0, 1)
    inside = np.clip((lid - np.abs(y)) / .1, 0, 1)
    glow = np.exp(-((x / .62) ** 2 + (y / .5) ** 2) * 1.5) * .5 * np.clip((1 - np.maximum(np.abs(x), np.abs(y))) / .25, 0, 1)
    k = np.maximum(inside, glow)
    return _img(np.dstack([k * 238 + inside * 17, k * 244 + inside * 11, k * 255]))


def point():
    """A point of white, nothing round it but the faintest breath of light: an eye, from far off."""
    x, y = _grid(64, 64)
    d = np.hypot(x, y)
    k = np.clip((.34 - d) / .10, 0, 1) + .30 * np.exp(-(d / .30) ** 2) * np.clip((1 - d) / .3, 0, 1)
    k = np.clip(k, 0, 1)
    return _img(np.dstack([k * 250, k * 252, k * 255]))


def veil(w=512, h=288):
    """What is seen at the edge of sight in the dark: black smoke creeping in, ragged."""
    x, y = _grid(w, h)
    n = np.asarray(Image.fromarray((_tile_noise(256, 4, 906, 5) * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC), float) / 255
    m = np.asarray(Image.fromarray((_tile_noise(256, 7, 908, 4) * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC), float) / 255
    d = np.hypot(x * .92, y * .98) + (n - .5) * .75 + (m - .5) * .25
    a = np.clip((d - .74) / .5, 0, 1) ** 1.3
    return _img(np.full((h, w, 3), 1.0) * (np.clip(m - .5, 0, 1) * 26)[..., None], a * 250)


# ---------------------------------------------------------------- the potions

def iron(size=64):
    """Old silvered iron: brushed, pitted, darker in the pits."""
    n, fine = _tile_noise(size, 4, 919, 4), _tile_noise(size, 16, 920, 2)
    diffuse, spec = _shade(.6 * n + .25 * fine, 3)
    rgb = _ramp(np.clip(.2 + .7 * n, 0, 1), [(0, (62, 62, 72)), (.5, (128, 128, 138)), (1, (206, 206, 210))])
    return _img(rgb * (.6 + .5 * diffuse)[..., None] + spec[..., None] * 60)


# ---------------------------------------------------------------- icons

def _body(img, S, shape, rim=(214, 224, 240), fray=0, seed=1):
    """A black shape, a hairline of cold light round it, {fray} of its edge gone to smoke: {shape}(draw) draws it white on black."""
    m = Image.new("L", (S, S), 0)
    shape(ImageDraw.Draw(m))
    hard = np.asarray(m, float) / 255
    base = np.asarray(img, float)
    if fray:
        soft = np.asarray(m.filter(ImageFilter.GaussianBlur(S / 14)), float) / 255
        n = np.asarray(Image.fromarray((_tile_noise(128, 5, 900 + seed, 4) * 255).astype(np.uint8)).resize((S, S), Image.BICUBIC), float) / 255
        smoke = np.clip((soft * 1.7 - n) * 2.2, 0, 1) * fray
        base[..., :3] *= (1 - smoke[..., None])
    wide = np.asarray(m.filter(ImageFilter.MaxFilter(3)), float) / 255
    edge = np.clip(wide - hard, 0, 1)[..., None] * (.75 if not fray else .3)
    base[..., :3] = base[..., :3] * (1 - edge) + np.array(rim, float) * edge
    base[..., :3] = base[..., :3] * (1 - hard[..., None]) + np.array((3, 3, 5)) * hard[..., None]
    base[..., 3] = np.maximum(base[..., 3], hard * 255)
    img.paste(Image.fromarray(base.astype(np.uint8), "RGBA"))


def _eyes(img, d, S, cx, cy, gap, w, h):
    for s in (-1, 1):
        x = cx + s * gap
        g.glow_spot(img, x * S, cy * S, w * 2.0 * S, PALE, .7)
        d.polygon([((x - w) * S, (cy + s * .01) * S), (x * S, (cy - h) * S), ((x + w) * S, (cy - s * .01) * S), (x * S, (cy + h) * S)], fill=(255, 255, 255, 255))


def _ragged(points, amp, seed, S):
    """A closed outline with its sides made jagged."""
    rng = np.random.default_rng(seed)
    out = []
    for (x0, y0), (x1, y1) in zip(points, points[1:] + points[:1]):
        for k in range(4):
            t = k / 4
            out.append(((x0 + (x1 - x0) * t + (rng.random() - .5) * amp) * S, (y0 + (y1 - y0) * t + (rng.random() - .5) * amp * .5) * S))
    return out


def _tendril(q, S, pts, w0, w1=.01, n=40):
    """A tapering strand through {pts} (a smooth curve)."""
    p = np.array(pts, float)
    for k in range(n):
        t = k / (n - 1) * (len(p) - 1)
        i = min(int(t), len(p) - 2)
        f = t - i
        a, b, c, d = p[max(i - 1, 0)], p[i], p[i + 1], p[min(i + 2, len(p) - 1)]
        x, y = .5 * (2 * b + (c - a) * f + (2 * a - 5 * b + 4 * c - d) * f * f + (3 * b - a - 3 * c + d) * f ** 3)
        r = (w0 + (w1 - w0) * k / (n - 1)) / 2
        q.ellipse(((x - r) * S, (y - r) * S, (x + r) * S, (y + r) * S), fill=255)


def rift_icon():
    def draw(d, img, S):
        gash = _ragged([(.54, .03), (.66, .22), (.72, .46), (.64, .7), (.44, .97), (.40, .74), (.28, .5), (.38, .24)], .05, 11, S)
        def shape(q):
            q.polygon(gash, fill=255)
            for x0, y0, x1, y1, x2, y2 in ((.68, .4, .82, .3, .96, .34), (.68, .58, .84, .66, .93, .62), (.32, .42, .18, .36, .05, .44), (.35, .64, .2, .74, .08, .7), (.6, .18, .74, .1, .8, .13)):
                q.line([(x0 * S, y0 * S), (x1 * S, y1 * S), (x2 * S, y2 * S)], fill=255, width=max(2, int(.035 * S)))
        _body(img, S, shape, fray=.9, seed=11)
        _body(img, S, lambda q: q.polygon(gash, fill=255))
        _eyes(img, d, S, .52, .46, .075, .055, .028)
    return ck.icon(draw, BG, NIGHT)


def erasure_icon():
    def draw(d, img, S):
        d.rectangle((0, .66 * S, S, S), fill=ck.a((150, 154, 164)))
        def shape(q):
            # A pillar come down, and what it has left: a shadow burned on the ground, thorns all round
            q.polygon(_ragged([(.34, -.02), (.66, -.02), (.6, .4), (.62, .74), (.38, .74), (.4, .4)], .03, 12, S), fill=255)
            q.ellipse((.1 * S, .66 * S, .9 * S, .92 * S), fill=255)
            for x, y in ((.02, .44), (.16, .34), (.84, .34), (.98, .44), (.26, .5), (.74, .5)):
                b = .5 + (x - .5) * .62
                q.polygon([((b - .055) * S, .76 * S), ((b + .055) * S, .76 * S), (x * S, y * S)], fill=255)
        _body(img, S, shape, fray=.8, seed=12)
    return ck.icon(draw, BG, NIGHT)


def orb_icon():
    def draw(d, img, S):
        def hand(q):
            q.polygon([(.1 * S, S), (.2 * S, .8 * S), (.42 * S, .75 * S), (.66 * S, .76 * S), (.82 * S, .86 * S), (.86 * S, S)], fill=255)
            for x0, x1, y1 in ((.24, .07, .58), (.42, .36, .65), (.6, .62, .65), (.74, .91, .62)):
                q.line([(x0 * S, .84 * S), (x1 * S, y1 * S)], fill=255, width=int(.09 * S))
        _body(img, S, hand)
        _body(img, S, lambda q: q.ellipse((.25 * S, .07 * S, .75 * S, .57 * S), fill=255), fray=1, seed=13)
        d.ellipse((.25 * S, .07 * S, .75 * S, .57 * S), fill=(2, 2, 4, 255), outline=ck.a(PALE), width=max(2, int(.022 * S)))
        d.ellipse((.27 * S, .085 * S, .755 * S, .57 * S), fill=(2, 2, 4, 255))
    return ck.icon(draw, BG, NIGHT)


def tendrils_icon():
    def draw(d, img, S):
        def shape(q):
            for k, (x, y, cx) in enumerate(((.97, .08, .72), (.98, .34, .8), (.72, .03, .5), (.96, .62, .7), (.42, .05, .34), (.78, .92, .55))):
                side = 1 if k % 2 else -1
                _tendril(q, S, [(.02, .98), (.2, .74 + .03 * side), (.38 + .05 * k / 5, .5 + .05 * side * k / 3), (cx, (y + .42) / 2), (x, y), (x - .1, y + .09 * side)], .15, .025)
            q.ellipse((-.14 * S, .78 * S, .24 * S, 1.14 * S), fill=255)
        _body(img, S, shape, fray=.7, seed=14)
        _body(img, S, shape)
    return ck.icon(draw, BG, NIGHT)


def eclipse_icon():
    def draw(d, img, S):
        x, y = np.meshgrid((np.arange(S) + .5) / S, (np.arange(S) + .5) / S)
        r = np.hypot(x - .5, y - .38)
        a = np.arctan2(y - .38, x - .5)
        side = .35 + .65 * (.5 + .5 * np.cos(a - .9)) ** 2
        k = np.where(r < .27, 0, np.exp(-(r - .27) / .016) + .30 * np.exp(-(r - .27) / .09)) * side
        base = np.asarray(img, float)
        base[..., :3] = np.clip(k[..., None] * np.array(PALE, float) * 1.15, 0, 255)
        img.paste(Image.fromarray(base.astype(np.uint8), "RGBA"))
        def wave(q):
            # The darkness rolling in under it, its crest in claws
            q.polygon([(0, .74 * S), (.2 * S, .66 * S), (.42 * S, .72 * S), (.64 * S, .64 * S), (.86 * S, .7 * S), (S, .64 * S), (S, S), (0, S)], fill=255)
            for i, x0 in enumerate((.12, .3, .48, .66, .84)):
                top = .68 if i % 2 == 0 else .7
                _tendril(q, S, [(x0, top + .06), (x0 + .05, top - .05), (x0 + .13, top - .06), (x0 + .17, top + .02)], .09, .015)
        _body(img, S, wave, rim=(150, 158, 172))
    return ck.icon(draw, (20, 21, 25), (2, 2, 3))


# ---------------------------------------------------------------- the Reflection's icons

def _person(q, S, x, y, h, lean=0, arms=(.8, .8)):
    """Someone standing, their feet at (x, y), {h} tall: head, body, arms, legs, all of one piece."""
    u = h / 8
    def pt(px, py):
        return ((x + px * u + lean * py * u * .12) * S, (y - py * u) * S)
    q.polygon([pt(-.95, 8), pt(.95, 8), pt(.95, 6.15), pt(-.95, 6.15)], fill=255)
    q.polygon([pt(-1.05, 6.2), pt(1.05, 6.2), pt(.85, 3), pt(-.85, 3)], fill=255)
    q.polygon([pt(-.9, 3.1), pt(-.05, 3.1), pt(-.15, 0), pt(-1.05, 0)], fill=255)
    q.polygon([pt(.05, 3.1), pt(.9, 3.1), pt(1.05, 0), pt(.15, 0)], fill=255)
    for side, a in zip((-1, 1), arms):
        q.polygon([pt(side * .95, 6.15), pt(side * 1.75, 6.0), pt(side * (1.5 + a), 3.2), pt(side * (.75 + a), 3.0)], fill=255)


def _pixels(d, S, rows):
    """What is too small to be drawn otherwise, square by square of the icon's 16 by 16: "#" the void, "+" its edge, "e" its eyes, "g" someone
    pale, "w" their eyes, "r" a foe, "-" what is left of a shape gone by."""
    tone = {"#": (5, 5, 8), "+": (70, 75, 88), "-": (128, 136, 152), "e": (255, 255, 255), "g": (250, 252, 255), "w": (92, 98, 112), "r": (206, 70, 62), "k": (150, 40, 38)}
    u = S / 16
    for y, line in enumerate(rows.strip("\n").split("\n")):
        for x, c in enumerate(line):
            if c in tone:
                d.rectangle((x * u, y * u, (x + 1) * u - 1, (y + 1) * u - 1), fill=tone[c] + (255,))


def doppel_icon():
    # The one who casts, pale; their double, black, stepping out of them
    return ck.icon(lambda d, img, S: _pixels(d, S, """
................
..gggg..........
.gggggg.+++++...
.gwggwg+#####+..
.gggggg+#####+..
..gggg.+#e#e#+..
...gg..+#####+..
.ggggggg+###+...
.gggggg+#####+..
.gggggg#######+.
.gg.ggg#######+.
.gg.gg+##+##+#+.
.gg.gg+##+##+#+.
....gg.+#####+..
....gg.+##+##+..
....gg.+##+##+..
"""), BG, NIGHT)


def incarnate_icon():
    # A hole in the shape of someone, cloaked, a hand held out
    return ck.icon(lambda d, img, S: _pixels(d, S, """
................
.#.#..####......
.#.#.######.....
.###.######.....
..##.#e##e#.....
..##.######.....
..###.####......
...#########....
....#########...
....#########...
....##########..
...###########..
..#############.
.##############.
.##.####.###.##.
.#...##...#...#.
"""), BG, NIGHT)


def halo_icon():
    # Someone, and the black sun at their back
    return ck.icon(lambda d, img, S: _pixels(d, S, """
.......#........
.#.....#.....#..
..#..#####..#...
...#########....
..###gggg####...
..###gggg####...
..###gwgw####...
####.gggg.######
..###.gg.####...
..#gggggggg##...
...gggggggg#....
...gggggggg.#...
.#.gggggggg..#..
...gg.gg.gg.....
.....gg.gg......
.....gg.gg......
"""), BG, NIGHT)


def severance_icon():
    # What there was, cut in two and slid apart along the line
    return ck.icon(lambda d, img, S: _pixels(d, S, """
................
......#####.....
....#########..e
...##########.e.
...#########.e..
..#########.e...
..########.e.###
..#######.e.####
..#####..e.#####
..###...e.######
..#..e.e.#######
...e.....#######
.e......#######.
e......#######..
........#####...
................
"""), BG, NIGHT)


def monolith_icon():
    def draw(d, img, S):
        d.polygon([(0, .80 * S), (S, .80 * S), (S, S), (0, S)], fill=(168, 178, 188, 255))
        # Its shadow, long, and as black as it is
        d.polygon([(.36 * S, .83 * S), (.62 * S, .87 * S), (1.02 * S, 1.0 * S), (.72 * S, 1.02 * S)], fill=(12, 12, 16, 255))
        d.polygon([(.36 * S, .06 * S), (.62 * S, .02 * S), (.62 * S, .87 * S), (.36 * S, .83 * S)], fill=(2, 2, 3, 255))
        d.polygon([(.28 * S, .10 * S), (.36 * S, .06 * S), (.36 * S, .83 * S), (.28 * S, .81 * S)], fill=(34, 37, 45, 255))
        d.line([(.36 * S, .06 * S), (.36 * S, .83 * S)], fill=(255, 255, 255, 255), width=max(2, int(.016 * S)))
        d.line([(.28 * S, .10 * S), (.36 * S, .06 * S), (.62 * S, .02 * S)], fill=(226, 234, 244, 255), width=max(1, int(.012 * S)))
    return ck.icon(draw, BG, NIGHT)


def rain_icon():
    def draw(d, img, S):
        def hole(q):
            q.ellipse((.08 * S, .03 * S, .92 * S, .27 * S), fill=255)
        _body(img, S, hole, rim=(255, 255, 255))
        def needles(q):
            for x, y0, y1, w in ((.18, .34, .72, .018), (.28, .24, .55, .014), (.36, .42, .93, .024), (.46, .20, .50, .014), (.53, .50, 1.0, .026), (.62, .26, .66, .018), (.71, .40, .88, .022),
                                 (.80, .22, .52, .014), (.86, .46, .80, .018), (.12, .60, .92, .016)):
                q.polygon([((x - w) * S, (y0 + .10) * S), (x * S, (y0 - .04) * S), ((x + w) * S, (y0 + .10) * S), (x * S, y1 * S)], fill=255)
        _body(img, S, needles, rim=(150, 160, 174))
    return ck.icon(draw, BG, NIGHT)


def nowhere_icon():
    def draw(d, img, S):
        # Someone's shadow, long on the ground; and no one
        shape = lambda q: _person(q, S, .42, .80, .66, 0, (.25, .25))
        m = Image.new("L", (S, S), 0)
        shape(ImageDraw.Draw(m))
        inside = np.asarray(m, float)
        ring = np.asarray(m.filter(ImageFilter.MaxFilter(5)), float) - inside
        yy, xx = np.mgrid[0:S, 0:S]
        ring = ring * (((xx + yy) // max(2, S // 22)) % 2 == 0)
        base = np.asarray(img, float)
        base[..., :3] = base[..., :3] * (1 - inside[..., None] / 255 * .75) + 255 * inside[..., None] / 255 * .75
        base[..., :3] *= 1 - ring[..., None] / 255 * .85
        img.paste(Image.fromarray(base.astype(np.uint8), "RGBA"))
        cast = np.asarray(m.transpose(Image.FLIP_TOP_BOTTOM).transform((S, S), Image.AFFINE, (1, -1.5, 1.21 * S, 0, 2.6, -1.90 * S), Image.BILINEAR), float) / 255
        base = np.asarray(img, float)
        base[..., :3] = base[..., :3] * (1 - cast[..., None]) + 3 * cast[..., None]
        img.paste(Image.fromarray(base.astype(np.uint8), "RGBA"))
    return ck.icon(draw, BG, NIGHT)


def swallowed_icon():
    def draw(d, img, S):
        # What is shot at it, going in
        for y, x0 in ((.18, .02), (.36, -.02), (.66, .0), (.84, .05)):
            ty = .5 + (y - .5) * .35
            d.line([(x0 * S, y * S), (.30 * S, ty * S)], fill=(255, 255, 255, 255), width=max(2, int(.026 * S)))
        def beam(q):
            q.rectangle((.40 * S, .425 * S, 1.02 * S, .575 * S), fill=255)
        def disc(q):
            q.ellipse((.22 * S, .10 * S, .62 * S, .90 * S), fill=255)
        _body(img, S, beam, rim=(255, 255, 255))
        _body(img, S, disc, rim=(255, 255, 255))
        for k in (.72, .86):
            d.ellipse(((k - .035) * S, .30 * S, (k + .035) * S, .70 * S), outline=(2, 2, 3, 255), width=max(2, int(.022 * S)))
    return ck.icon(draw, BG, NIGHT)


def other_icon():
    # The one who casts, pale; and what stands behind them, taller, cloaked, its hand out over their shoulder
    return ck.icon(lambda d, img, S: _pixels(d, S, """
....#####.......
...#######......
...#e###e#......
...#######..#.#.
...#######..###.
....#####..####.
..############..
.###gggg######..
.##gggggg####...
.##gwggwg####...
.##gggggg####...
.###gggg#####...
.#gggggggg###...
.#gggggggg####..
.#gg.gg.gg####..
.#...gg.gg#.##..
"""), BG, NIGHT)


def passing_icon():
    # Someone gone by too quick to be seen: themselves, and where they were
    return ck.icon(lambda d, img, S: _pixels(d, S, """
................
...-....+...###.
..---..+++.#####
..---..+++.###e#
...-....+..#####
.----.++++.###..
-----++++#####..
-.--.+.++.####.#
..--...++..#####
..---..+++.###..
.--.-.++.+######
.-..-.+..+##..##
--..-++..##....#
-...-+...#.....#
................
................
"""), BG, NIGHT)


def pool_icon():
    # A spill of black on the ground, its two eyes, what it leaves behind it
    return ck.icon(lambda d, img, S: _pixels(d, S, """
................
................
................
................
-...............
--.-............
.----...........
..-++-..........
...+++#..#......
...++######.....
....########.#..
.#.##e##e#####..
..#############.
...###########..
.....######.##..
................
"""), BG, NIGHT)


def harrow_icon():
    # One black, flying; one pale under their hand, dragged along the ground
    return ck.icon(lambda d, img, S: _pixels(d, S, """
................
.-..............
--.....###......
.---..#####.....
..++#######.....
-+++####e#......
++#####.##......
..+##..##.......
.+#...##.ggg....
.....##..gwg....
....###ggggg....
...gggggggg.....
.ggggggg.g......
################
#.##.#.##.#.##.#
.#..#....#...#..
"""), BG, NIGHT)


def marionette_icon():
    # A hand above, and someone hung from it by threads
    return ck.icon(lambda d, img, S: _pixels(d, S, """
..##########....
.############...
.#.##.#.##.#....
.#..#.#..#.#....
.+..+.+..+.+....
.+...ggg...+....
.+..gwgwg..+....
.+..ggggg..+....
.+...ggg...+....
.gg.ggggg.gg....
..ggggggggg.....
.....ggg........
....ggggg.......
....g...g.......
...gg...gg......
................
"""), BG, NIGHT)


def possession_icon():
    # Someone pale, half of them gone black, and white eyes
    return ck.icon(lambda d, img, S: _pixels(d, S, """
................
....gggg####....
...ggggg#####...
...ggggg#####...
...gewgg#e#e#...
...ggggg#####...
....gggg####....
......gg##......
..gggggg######..
.ggggggg#######.
.gg.gggg####.##.
.gg.gggg####.##.
.gg.gggg####.##.
....ggg..###....
....ggg..###....
....ggg..###....
"""), BG, NIGHT)


def undying_icon():
    # A hand out of a pool of black
    return ck.icon(lambda d, img, S: _pixels(d, S, """
................
......#.#.......
....#.#.#.#.....
....#.#.#.#.....
....#.#.#.#.....
....#######.#...
....#######.#...
....#########...
.....######.....
.....#####......
......####......
......####......
...#########....
.####e###e####..
################
..############..
"""), BG, NIGHT)


ICONS = (("black_rift", rift_icon), ("erasure", erasure_icon), ("world_in_hand", orb_icon), ("devouring_tendrils", tendrils_icon),
         ("total_eclipse", eclipse_icon), ("black_doppelganger", doppel_icon), ("void_incarnate", incarnate_icon), ("black_halo", halo_icon),
         ("severance", severance_icon), ("monolith", monolith_icon), ("black_rain", rain_icon), ("nowhere", nowhere_icon), ("swallowed_light", swallowed_icon),
         ("the_other", other_icon), ("passing_shadow", passing_icon), ("shadow_pool", pool_icon), ("harrow", harrow_icon),
         ("marionette", marionette_icon), ("possession", possession_icon), ("undying", undying_icon))


def effect_icons():
    """The effects' icons, 18 by 18: held by the void."""
    def held(d, img, S):
        d.ellipse((4, 4, 68, 68), fill=(226, 232, 244, 255))
        d.ellipse((9, 8, 69, 68), fill=(4, 4, 6, 255))
        for x in (27, 47):
            d.polygon([(x - 7, 38), (x, 33), (x + 7, 38), (x, 43)], fill=(255, 255, 255, 255))
    def dread(d, img, S):
        # A heart gone black, and the two eyes that look at it
        d.ellipse((8, 10, 38, 40), fill=(226, 232, 244, 255))
        d.ellipse((34, 10, 64, 40), fill=(226, 232, 244, 255))
        d.polygon([(9, 31), (63, 31), (36, 66)], fill=(226, 232, 244, 255))
        d.ellipse((12, 14, 37, 38), fill=(6, 6, 9, 255))
        d.ellipse((35, 14, 60, 38), fill=(6, 6, 9, 255))
        d.polygon([(14, 31), (58, 31), (36, 60)], fill=(6, 6, 9, 255))
        for x in (28, 44):
            d.ellipse((x - 4, 27, x + 4, 35), fill=(255, 255, 255, 255))
    out = {}
    for name, fn in (("void_held", held), ("dread", dread)):
        img = Image.new("RGBA", (72, 72), (0, 0, 0, 0))
        fn(ImageDraw.Draw(img), img, 72)
        out[name] = img.resize((18, 18), Image.LANCZOS)
    return out


def _cover(d, img, W, H):
    # A black sun, a thin ring of light behind it, its darkness running down the cover
    cx, cy = W / 2, H / 2 - 6
    d.ellipse((cx - 17, cy - 17, cx + 17, cy + 17), fill=(120, 128, 142, 255))
    d.ellipse((cx - 16, cy - 16, cx + 16, cy + 16), fill=(238, 242, 250, 255))
    d.ellipse((cx - 15, cy - 14.5, cx + 14, cy + 14.5), fill=(2, 2, 3, 255))
    rng = np.random.default_rng(931)
    for i in range(9):
        x = cx - 13 + i * 3.2
        top = cy + math.sqrt(max(0, 15 ** 2 - (x - cx) ** 2)) - 2
        d.line((x, top, x + rng.integers(-1, 2), top + 5 + rng.integers(0, 14)), fill=(2, 2, 3, 255), width=2 if i % 2 else 1)


# ---------------------------------------------------------------- sounds

RATE = 44100


def _t(sec):
    return np.arange(int(sec * RATE)) / RATE


def _shape(x, gain):
    f = np.fft.rfftfreq(len(x), 1 / RATE)
    return np.fft.irfft(np.fft.rfft(x) * gain(f), len(x))


def _low(x, fc, order=2):
    return _shape(x, lambda f: 1 / np.sqrt(1 + (f / fc) ** (2 * order)))


def _high(x, fc, order=2):
    return _shape(x, lambda f: 1 / np.sqrt(1 + (fc / np.maximum(f, 1e-3)) ** (2 * order)))


def _band(x, lo, hi):
    return _high(_low(x, hi), lo)


def _noise(sec, seed):
    return np.random.default_rng(seed).standard_normal(int(sec * RATE))


def _hall(x, sec, seed, wet, bright):
    """In a vast place: fading noise folded in (mono: these sounds are heard where they are)."""
    ir = _low(_noise(sec, seed) * np.exp(-_t(sec) * 6.9 / sec), bright, 1)
    ir /= np.sqrt(np.sum(ir * ir)) + 1e-9
    n = len(x) + len(ir) - 1
    m = 1 << (n - 1).bit_length()
    y = np.fft.irfft(np.fft.rfft(x, m) * np.fft.rfft(ir, m), m)[:n]
    return np.concatenate([x, np.zeros(n - len(x))]) * (1 - wet) + y * wet * 2


def _done(s, peak=.9, fade=.05):
    s = np.tanh(s / (np.abs(s).max() + 1e-9) * 1.3)
    k = int(fade * RATE)
    s[-k:] *= np.linspace(1, 0, k)
    return s / (np.abs(s).max() + 1e-9) * peak


def sound_rift():
    """2.6 s: the world torn: a long rip opening, a blow of air sucked in, a hollow tone left hanging."""
    t = _t(2.6)
    rng = np.random.default_rng(941)
    rip = np.zeros_like(t)
    for at in np.sort(rng.random(46)) ** 1.3 * .55:
        s = np.clip(t - at, 0, None)
        rip += _band(_noise(2.6, int(at * 1e6) + 3), 700 + 1800 * rng.random(), 6500) * np.exp(-s / .012) * (t >= at) * (.4 + .6 * rng.random())
    suck = _band(_noise(2.6, 942), 120, 1500) * np.clip((t - .3) / .35, 0, 1) ** 2 * np.exp(-np.clip(t - .65, 0, None) / .3)
    sub = np.sin(2 * np.pi * np.cumsum(30 + 60 * np.exp(-np.clip(t - .5, 0, None) / .12)) / RATE) * np.exp(-np.clip(t - .5, 0, None) / .55) * (t > .5) * 1.5
    hollow = sum(np.sin(2 * np.pi * f * (1 + .003 * np.sin(2 * np.pi * 3.1 * t)) * t) / (i + 1) for i, f in enumerate((73.4, 110.6, 155.6, 233)))
    hollow *= np.clip((t - .55) / .5, 0, 1) * np.clip((2.6 - t) / 1.4, 0, 1) * .4
    return _done(_hall(rip * .9 + suck * .8 + sub + hollow, 1.8, 943, .35, 2600))


def sound_erase():
    """1.9 s: someone there, then not: a short intake, a crushing blow, the ground cracking, dust settling."""
    t = _t(1.9)
    at = .2
    suck = _band(_noise(1.9, 944), 400, 5200) * np.clip(t / at, 0, 1) ** 4 * (t < at)
    hit = np.clip(t - at, 0, None)
    on = t >= at
    thud = np.sin(2 * np.pi * np.cumsum(32 + 130 * np.exp(-hit / .03)) / RATE) * np.exp(-hit / .32) * on * 2.2
    slam = _band(_noise(1.9, 945), 60, 1400) * np.exp(-hit / .07) * on * 1.4
    rng = np.random.default_rng(954)
    cracks = np.zeros_like(t)
    for c in at + rng.random(26) ** 2 * .5:
        s = np.clip(t - c, 0, None)
        cracks += _band(_noise(1.9, int(c * 1e6)), 1200, 7000) * np.exp(-s / .008) * (t >= c) * rng.random()
    dust = _band(_noise(1.9, 946), 700, 4200) * np.exp(-hit / .45) * on * .12
    return _done(_hall(np.tanh((suck * .8 + thud + slam + cracks * .6 + dust) * 1.2), 1.2, 947, .25, 2400), .95)


def sound_orb():
    """1.7 s: the dark closing on someone: a swirl drawn in and in, higher and tighter, shut with a deep dull note."""
    t = _t(1.7)
    k = np.clip(t / .55, 0, 1)
    turn = .5 + .5 * np.sin(2 * np.pi * np.cumsum(4 + 26 * k ** 2) / RATE)
    swirl = _band(_noise(1.7, 948), 250, 2600) * k ** 2 * (t < .56) * (.3 + .7 * turn)
    hit = np.clip(t - .55, 0, None)
    shut = np.sin(2 * np.pi * np.cumsum(48 + 60 * np.exp(-hit / .04)) / RATE) * np.exp(-hit / .45) * (t >= .55) * 1.6
    hum = (np.sin(2 * np.pi * 69 * t) + .6 * np.sin(2 * np.pi * 73.5 * t)) * np.clip(hit / .1, 0, 1) * np.exp(-hit / .6) * .6
    return _done(_hall(swirl * .9 + shut + hum, 1.2, 949, .3, 2200), .85)


def sound_tendrils():
    """2.4 s: something vast sliding over itself: wet coils, dull lashes, a low growl under it (played again and again, overlapped)."""
    t = _t(2.4)
    slide = np.zeros_like(t)
    rng = np.random.default_rng(950)
    for i in range(7):
        f, ph = 1.1 + 2.2 * rng.random(), rng.random() * 6.28
        lo = 140 + 260 * rng.random()
        slide += _band(_noise(2.4, 960 + i), lo, lo * 3.4) * np.clip(np.sin(2 * np.pi * f * t + ph), 0, 1) ** 2
    lash = np.zeros_like(t)
    for at in rng.random(6) * 1.9 + .1:
        s = np.clip(t - at, 0, None)
        lash += _band(_noise(2.4, int(at * 1e5)), 500, 3000) * np.exp(-s / .03) * (t >= at) * .8
    growl = np.tanh(3 * np.sin(2 * np.pi * 41 * t + 2.5 * np.sin(2 * np.pi * 23 * t))) * (.6 + .4 * np.sin(2 * np.pi * 1.3 * t))
    e = np.clip(t / .25, 0, 1) * np.clip((2.4 - t) / .6, 0, 1)
    return _done((slide * .8 + lash * .5 + _low(growl, 260) * .5) * e, .8)


def sound_wave():
    """3.2 s: a breaker of darkness: a roar that rises, topples, and runs out over the land."""
    t = _t(3.2)
    e = np.clip(t / .7, 0, 1) ** 2 * np.exp(-np.clip(t - .7, 0, None) / .8)
    n = np.cumsum(_noise(3.2, 955))
    roar = _band(n, 30, 420)
    roar = roar / np.abs(roar).max() * e * 2.2
    foam = _band(_noise(3.2, 956), 500, 2600) * np.clip((t - .55) / .25, 0, 1) * np.exp(-np.clip(t - .8, 0, None) / .55) * .3
    hit = np.clip(t - .7, 0, None)
    sub = np.sin(2 * np.pi * np.cumsum(27 + 38 * np.exp(-hit / .2)) / RATE) * np.exp(-hit / .7) * (t >= .7) * 1.3
    return _done(_hall(np.tanh(roar + foam + sub), 2.2, 957, .3, 1800), .95, .3)


def sound_eclipse():
    """7 s: the sun going out: a great low horn, bent down as it dies, the ground answering, then nothing but a hollow wind."""
    t = _t(7.0)
    horn = np.zeros_like(t)
    fc = 110 + 1100 * np.exp(-t / .8) * (1 - np.exp(-t / .1))
    sink = np.cumsum(1 - .13 * np.clip(t / 5, 0, 1)) / RATE
    for f in (32.7, 49.0, 65.4, 69.3):
        for h in range(1, 40):
            if f * h > 8000:
                break
            horn += np.sin(2 * np.pi * f * h * sink + h * 1.3) / h / np.sqrt(1 + (f * h / fc) ** 4)
    e = np.clip(t / .08, 0, 1) * np.exp(-t / 2.8)
    wind = _band(_noise(7.0, 951), 180, 700) * (.6 + .4 * np.sin(2 * np.pi * .4 * t)) * np.clip((t - .8) / 2, 0, 1) * np.clip((7 - t) / 3, 0, 1)
    rumble = _low(np.cumsum(_noise(7.0, 952)) * .02, 90) * np.clip((7 - t) / 4, 0, 1)
    rumble = _high(rumble, 18) / (np.abs(rumble).max() + 1e-9)
    return _done(_hall(np.tanh(horn * 1.6) * e * 1.3 + wind * .5 + rumble * .8, 3.0, 953, .4, 1800), .95, .4)


def sound_double():
    """1.3 s: a double steps out of one: cloth drawn off cloth, backwards, then a dull breath let out."""
    t = _t(1.3)
    peel = _band(_noise(1.3, 971), 350, 3800) * np.clip(t / .42, 0, 1) ** 3 * (t < .43) * (.55 + .45 * np.sin(2 * np.pi * np.cumsum(9 + 24 * t) / RATE))
    s = np.clip(t - .42, 0, None)
    out = _band(_noise(1.3, 972), 90, 700) * np.exp(-s / .22) * (t >= .42)
    thud = np.sin(2 * np.pi * np.cumsum(44 + 70 * np.exp(-s / .035)) / RATE) * np.exp(-s / .20) * (t >= .42) * 1.4
    hum = (np.sin(2 * np.pi * 92.5 * t) + .7 * np.sin(2 * np.pi * 98 * t)) * np.clip(s / .06, 0, 1) * np.exp(-s / .4) * .4
    return _done(_hall(peel + out * .8 + thud + hum, 1.0, 973, .3, 2400), .85)


def sound_forge():
    """1.6 s: the mass heaves and takes shape: thick bubbles rising in pitch, a slow drag underneath."""
    t = _t(1.6)
    rng = np.random.default_rng(979)
    s = np.zeros_like(t)
    for i in range(20):
        at, f = rng.random() * 1.25, 70 + 190 * rng.random()
        u = np.clip(t - at, 0, None)
        s += np.sin(2 * np.pi * np.cumsum(f * (1 + 3.2 * np.clip(u / .09, 0, 1))) / RATE) * np.exp(-u / .045) * np.clip(u / .004, 0, 1) * (.4 + .6 * rng.random())
    drag = _band(_noise(1.6, 980), 70, 420) * (.6 + .4 * np.sin(2 * np.pi * 2.3 * t)) * np.clip(t / .3, 0, 1) * np.clip((1.6 - t) / .5, 0, 1)
    return _done(_hall(s * .8 + drag * .9, .9, 981, .25, 1900), .85)


def sound_shift():
    """1.5 s: a distance folded away: a tone drawn in on itself, up and down at once, a snap, the air falling back."""
    t = _t(1.5)
    k = np.clip(t / .34, 0, 1)
    up = np.sin(2 * np.pi * np.cumsum(90 * 2 ** (3.0 * k ** 2)) / RATE) * k ** 1.5 * (t < .35) * .7
    down = np.sin(2 * np.pi * np.cumsum(720 * 2 ** (-3.0 * k ** 2)) / RATE) * k ** 1.5 * (t < .35) * .45
    air = _band(_noise(1.5, 984), 300, 5000) * k ** 3 * (t < .35) * .6
    s = np.clip(t - .345, 0, None)
    snap = _band(_noise(1.5, 985), 900, 7000) * np.exp(-s / .010) * (t >= .345) * 1.1
    fall = _band(_noise(1.5, 986), 60, 900) * np.exp(-s / .22) * (t >= .345) + np.sin(2 * np.pi * np.cumsum(38 + 60 * np.exp(-s / .05)) / RATE) * np.exp(-s / .3) * (t >= .345) * 1.4
    return _done(_hall(up + down + air + snap + fall, 1.3, 987, .32, 2800), .88)


def sound_incarnate():
    """3.4 s: someone, then the lack of them: the air drawn out of the place, a blow with no echo, and a chord as hollow as they are."""
    t = _t(3.4)
    k = np.clip(t / .68, 0, 1)
    drawn = _band(_noise(3.4, 1101), 160, 4800) * k ** 4 * (t < .69)
    s = np.clip(t - .70, 0, None)
    on = t >= .70
    blow = np.sin(2 * np.pi * np.cumsum(27 + 90 * np.exp(-s / .05)) / RATE) * np.exp(-s / .5) * on * 2.2
    chord = sum(np.sin(2 * np.pi * f * (1 + .0025 * np.sin(2 * np.pi * (.5 + .13 * i) * t)) * t + i) / (1 + .5 * i) for i, f in enumerate((49.0, 73.4, 98.0, 110.0, 146.8)))
    chord *= np.clip(s / .7, 0, 1) * np.clip((3.4 - t) / 1.8, 0, 1) * .5
    beat = sum(np.sin(2 * np.pi * np.cumsum(40 + 30 * np.exp(-np.clip(t - at, 0, None) / .03)) / RATE) * np.exp(-np.clip(t - at, 0, None) / .11) * (t >= at) for at in (1.45, 1.70, 2.45, 2.70)) * .8
    return _done(_hall(np.tanh(drawn * .8 + blow + chord + beat), 2.4, 1102, .28, 1500), .95, .3)


def sound_cut():
    """1.7 s: a line drawn: a hair of high metal going away, a quarter of a second of nothing, and the world coming apart along it."""
    t = _t(1.7)
    line = sum(np.sin(2 * np.pi * f * (1 + .05 * t) * t) * a for f, a in ((3170, .5), (4720, .35), (7050, .2))) * np.exp(-t / .045) + _high(_noise(1.7, 1103), 5000) * np.exp(-t / .02) * .5
    s = np.clip(t - .25, 0, None)
    on = t >= .25
    rng = np.random.default_rng(1104)
    split = _band(_noise(1.7, 1105), 900, 9000) * np.exp(-s / .018) * on * 1.4
    for at in .25 + rng.random(14) ** 2 * .22:
        u = np.clip(t - at, 0, None)
        split += _band(_noise(1.7, int(at * 1e6)), 1800, 9000) * np.exp(-u / .006) * (t >= at) * rng.random()
    sub = np.sin(2 * np.pi * np.cumsum(34 + 120 * np.exp(-s / .025)) / RATE) * np.exp(-s / .34) * on * 1.8
    slide = _band(_noise(1.7, 1106), 90, 700) * np.exp(-s / .16) * on * .9
    return _done(_hall(line * .35 + split * .8 + sub + slide, 1.0, 1107, .18, 3200), .95)


def sound_monolith():
    """3.6 s: something without a flaw comes straight down: the air giving way before it, a blow the ground keeps, a low note that will not end."""
    t = _t(3.6)
    at = .45
    k = np.clip(t / at, 0, 1)
    fall = _band(_noise(3.6, 1108), 120, 2600) * k ** 3 * (t < at) * .8 + np.sin(2 * np.pi * np.cumsum(210 - 120 * k) / RATE) * k ** 2 * (t < at) * .3
    s = np.clip(t - at, 0, None)
    on = t >= at
    blow = np.sin(2 * np.pi * np.cumsum(24 + 110 * np.exp(-s / .035)) / RATE) * np.exp(-s / .7) * on * 2.6
    slam = _band(_noise(3.6, 1109), 50, 1600) * np.exp(-s / .06) * on * 1.6
    stone = sum(np.sin(2 * np.pi * f * s) * np.exp(-s / d) * a for f, d, a in ((58.3, 1.6, .6), (87.3, 1.3, .45), (139, .8, .25), (233, .4, .2))) * on
    grit = _band(_noise(3.6, 1110), 700, 4200) * np.exp(-s / .4) * on * .14
    return _done(_hall(np.tanh(fall + blow + slam + stone + grit), 2.6, 1111, .3, 1700), .97, .4)


def sound_rain():
    """5 s: a hole opens in the sky: a note going down out of hearing, a dry wind out of it."""
    t = _t(5.0)
    down = np.sin(2 * np.pi * np.cumsum(30 + 150 * np.exp(-t / .5)) / RATE) * np.clip(t / .05, 0, 1) * np.exp(-t / 1.6) * 1.4
    wind = _band(_noise(5.0, 1112), 260, 1300) * (.55 + .45 * np.sin(2 * np.pi * .7 * t + 2 * np.sin(2 * np.pi * .23 * t))) * np.clip(t / .8, 0, 1) * np.clip((5 - t) / 2, 0, 1) * .4
    drone = sum(np.sin(2 * np.pi * f * t + i) for i, f in enumerate((36.7, 55.0, 58.3))) * np.clip(t / .6, 0, 1) * np.clip((5 - t) / 2.5, 0, 1) * .3
    return _done(_hall(np.tanh(down + wind + drone), 2.2, 1113, .35, 1800), .9, .4)


def sound_needle():
    """0.4 s: a needle of nothing, home: a tick, a short dead knock."""
    t = _t(.4)
    tick = _band(_noise(.4, 1114), 2400, 11000) * np.exp(-t / .004) * 1.2
    knock = np.sin(2 * np.pi * np.cumsum(120 + 240 * np.exp(-t / .012)) / RATE) * np.exp(-t / .05) * 1.1
    ring = np.sin(2 * np.pi * 1870 * t) * np.exp(-t / .03) * .25
    return _done(tick + knock + ring, .85, .03)


def sound_nowhere():
    """1.8 s: everything goes away: the world's noise shut out as by a door of wool, then one's own heart, twice."""
    t = _t(1.8)
    n = _noise(1.8, 1115)
    shut = np.zeros_like(t)
    for i, fc in enumerate((6000, 2600, 1100, 460, 190)):
        shut += _low(n, fc) * np.clip(1 - np.abs(t - .07 * i) / .10, 0, 1) * (1 + .5 * i)
    pull = np.sin(2 * np.pi * np.cumsum(420 * np.exp(-t / .16) + 26) / RATE) * np.exp(-t / .35) * .9
    beat = sum(np.sin(2 * np.pi * np.cumsum(42 + 34 * np.exp(-np.clip(t - at, 0, None) / .025)) / RATE) * np.exp(-np.clip(t - at, 0, None) / .10) * (t >= at) * a
               for at, a in ((.72, 1), (.95, .7), (1.42, .6))) * 1.1
    return _done(_hall(shut * .7 + pull + beat, .9, 1116, .15, 900), .85, .15)


def sound_hush():
    """2.6 s: near it, no sound carries: only a weight on the ears, that comes and goes."""
    t = _t(2.6)
    e = np.sin(np.pi * t / 2.6) ** 1.5
    low = (np.sin(2 * np.pi * 38 * t) + .8 * np.sin(2 * np.pi * 39.4 * t) + .3 * np.sin(2 * np.pi * 76 * t)) * e
    return _done(low + _band(_noise(2.6, 1117), 60, 220) * e * .5, .7, .2)


def sound_disc():
    """1.1 s: a disc of nothing opens: a breath held, one round low note."""
    t = _t(1.1)
    breath = _band(_noise(1.1, 1118), 300, 2600) * np.clip(t / .16, 0, 1) ** 2 * (t < .17) * .8
    s = np.clip(t - .16, 0, None)
    note = (np.sin(2 * np.pi * np.cumsum(62 + 40 * np.exp(-s / .04)) / RATE) + .4 * np.sin(2 * np.pi * 124 * t)) * np.exp(-s / .28) * (t >= .16) * 1.3
    return _done(_hall(breath + note, .8, 1119, .2, 1800), .85, .08)


def sound_ray():
    """1.9 s: all of it given back: a crack with no warning, a flat black roar that stops dead."""
    t = _t(1.9)
    crack = _band(_noise(1.9, 1120), 700, 9000) * np.exp(-t / .012) * 1.6
    e = np.clip(t / .008, 0, 1) * np.clip((.62 - t) / .05, 0, 1)
    roar = np.tanh(5 * np.sin(2 * np.pi * 46.2 * t + 1.6 * np.sin(2 * np.pi * 92.7 * t))) * e
    air = _band(_noise(1.9, 1121), 80, 900) * e * 1.2
    sub = np.sin(2 * np.pi * np.cumsum(26 + 100 * np.exp(-t / .04)) / RATE) * np.exp(-t / .5) * 1.8
    return _done(_hall(np.tanh(crack + _low(roar, 700) * 1.1 + air + sub), 1.3, 1122, .22, 2200), .96, .1)


SOUNDS = {"void.double": sound_double, "void.forge": sound_forge, "void.shift": sound_shift, "void.rift": sound_rift,
          "void.erase": sound_erase, "void.orb": sound_orb, "void.tendrils": sound_tendrils, "void.eclipse": sound_eclipse, "void.wave": sound_wave,
          "void.incarnate": sound_incarnate, "void.cut": sound_cut, "void.monolith": sound_monolith, "void.rain": sound_rain, "void.needle": sound_needle,
          "void.nowhere": sound_nowhere, "void.hush": sound_hush, "void.disc": sound_disc, "void.ray": sound_ray}


def write_ogg(s, rel):
    out = os.path.join(g.ROOT, rel)
    os.makedirs(os.path.dirname(out), exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        src = os.path.join(tmp, "in.wav")
        with wave.open(src, "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(RATE)
            w.writeframes((np.clip(s, -1, 1) * 32767).astype(np.int16).tobytes())
        subprocess.run(["ffmpeg", "-hide_banner", "-loglevel", "error", "-y", "-i", src, "-c:a", "libvorbis", "-q:a", "4", "-map_metadata", "-1",
                        "-fflags", "+bitexact", "-flags:a", "+bitexact", out], check=True)


def write_sounds():
    path = os.path.join(g.ROOT, "sounds.json")
    with open(path, encoding="utf-8") as f:
        events = json.load(f)
    for name, fn in SOUNDS.items():
        file = "umbra/" + name.split(".")[1]
        write_ogg(fn(), f"sounds/{file}.ogg")
        events[name] = {"subtitle": f"subtitles.arcanes_oublies.{name}", "sounds": [{"name": f"arcanes_oublies:{file}"}]}
    g.write_json("sounds.json", events)


# ---------------------------------------------------------------- the longsword of the void

# Its picture, 16 by 16, for the bits that fly off it (in hand and in a slot it is client/render/umbra/AbyssalBlade, in 3D): "#" the
# void, "v" and "w" the violet and its white heat, "T", "t" and "d" its verdigris, light to dark, "c" its crystal
ABYSSAL = {
    "abyssal_blade": """
..............##
............####
...........####.
..........#v###.
.........#vv##..
........#vw##...
.T.....#vwv#....
.Tt...#vwv#.....
..tt.#vwv#......
..dttvwv#.......
...tdwt#........
...ttdtt........
..Tt.dttt.......
.tt....tTT......
ct..............
cc..............""",
}


def _abyssal(rows, seed):
    rng = np.random.default_rng(seed)
    tone = {"#": (9, 9, 12), "o": (176, 188, 208), "+": (52, 56, 66), "g": (30, 32, 39), "v": (104, 34, 146), "w": (226, 128, 246),
            "T": (150, 214, 208), "t": (72, 134, 132), "d": (18, 40, 46), "c": (74, 28, 104)}
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    lines = rows.strip("\n").split("\n")
    for y, line in enumerate(lines):
        for x, c in enumerate(line.ljust(16, ".")[:16]):
            if c in tone:
                k = 1 + (rng.random() - .5) * (.7 if c == "#" else .22)
                img.putpixel((x, y), tuple(int(min(255, v * k)) for v in tone[c]) + (255,))
    return img


def abyssal_items():
    for i, (name, rows) in enumerate(ABYSSAL.items()):
        g.save(_abyssal(rows, 991 + i), f"textures/item/{name}.png")
    # Drawn by the game's code, in 3D, held as any sword is
    third = {"translation": [0, 4, .5], "scale": [.85, .85, .85]}
    # Before its bearer's eyes: turned a little to show its flat, leaning in
    first = {"translation": [1.4, 1, -3.2], "scale": [.66, .66, .66]}
    g.write_json("models/item/abyssal_blade.json", {
        "parent": "minecraft:builtin/entity", "gui_light": "front", "textures": {"particle": "arcanes_oublies:item/abyssal_blade"},
        "display": {
            "ground": {"translation": [0, 2, 0], "scale": [.6, .6, .6]},
            "fixed": {"rotation": [0, 180, 0], "scale": [1.3, 1.3, 1.3]},
            "head": {"rotation": [0, 180, 0], "translation": [0, 13, 7]},
            "thirdperson_righthand": {"rotation": [0, -90, 55], **third}, "thirdperson_lefthand": {"rotation": [0, 90, -55], **third},
            "firstperson_righthand": {"rotation": [24, -60, 66], **first}, "firstperson_lefthand": {"rotation": [24, -60, -24], **first}}})


def shade(size=128):
    """Someone gone by too quick to be seen (Passing Shadow): a shape drawn out sideways, soft all round, more there in its middle."""
    img = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(img)
    def pt(x, y):
        return (size * (.5 + x), size * (.96 - y * .90))
    head, w = pt(0, .87), size * .072
    d.ellipse((head[0] - w, head[1] - w * 1.15, head[0] + w, head[1] + w * 1.15), fill=255)
    d.polygon([pt(-.055, .80), pt(.055, .80), pt(.15, .74), pt(.17, .42), pt(.13, .02), pt(.03, 0), pt(0, .34), pt(-.05, 0), pt(-.15, .02), pt(-.17, .42), pt(-.15, .74)], fill=255)
    a = np.asarray(img, float) / 255
    out = np.zeros_like(a)
    # Where it is, where it was, where it is about to be
    for k in range(-14, 15):
        out += np.roll(a, k * size // 128, 1) * math.exp(-(k / 8) ** 2)
    out /= sum(math.exp(-(k / 8) ** 2) for k in range(-14, 15))
    out = np.asarray(Image.fromarray((out * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(size / 64)), float) / 255
    n = _tile_noise(size, 4, 1711, 4)
    out = np.clip(out * (1.15 - .55 * (1 - out) * n), 0, 1)
    edge = np.clip(np.minimum.reduce([np.arange(size)[None, :].repeat(size, 0), np.arange(size)[::-1][None, :].repeat(size, 0)]) / (size * .08), 0, 1)
    return _img(np.zeros((size, size, 3)), out * edge * 255)


BEND_FSH = """#version 150

// Space bent on the picture (Black Rift, Swallowed Light: client/render/umbra/SpaceBend): up to four places, about each of
// which what is seen is drawn in (Pull) and turned (Turn), less and less out to R (of the picture's height).
// Written by tools/umbra_assets.py.

uniform sampler2D DiffuseSampler;

in vec2 texCoord;
in vec2 oneTexel;

%(uniforms)s
out vec4 fragColor;

vec2 bend(vec2 uv, float aspect, vec2 at, float r, float pull, float turn) {
    if (r < 0.001) {
        return uv;
    }
    vec2 d = (uv - at) * vec2(aspect, 1.0);
    float q = length(d) / r;
    if (q >= 1.0) {
        return uv;
    }
    float k = (1.0 - q) * (1.0 - q);
    float a = turn * k * q * 2.2;
    float c = cos(a), s = sin(a);
    d = vec2(d.x * c - d.y * s, d.x * s + d.y * c) * (1.0 - pull * k * 1.6 * q);
    return at + d / vec2(aspect, 1.0);
}

void main() {
    float aspect = oneTexel.y / max(oneTexel.x, 1e-6);
    vec2 uv = texCoord;
%(bends)s    fragColor = vec4(texture(DiffuseSampler, clamp(uv, oneTexel, 1.0 - oneTexel)).rgb, 1.0);
}
"""

SIGHT = ("Drain", "Pale", "LineX", "LineY", "LineC", "Slip", "Gap", "Clock", "Night", "Fear", "Beat", "ShadeX", "ShadeK")
SIGHT_FSH = """#version 150

// The world as the void leaves it, on the picture (client/render/umbra/VoidSight): its colours gone (Drain); or all of it
// pale and empty, only what is black still there (Pale); and cut in two along a line, its halves slid apart (Slip), nothing
// between them (Gap). The line: the points p where p.x * LineX + p.y * LineY = LineC, p from -1 to 1 up the picture.
// Under a black sun (Night) there is next to no light left, but for what shines white. To one who is afraid (Fear) it is
// darker from the edges in, closer at each beat of their heart (Beat), and something goes by at the edge of their sight:
// a blurred shape (ShadeK) at ShadeX, from -1 to 1 across the picture.
// Written by tools/umbra_assets.py.

uniform sampler2D DiffuseSampler;
uniform sampler2D DiffuseDepthSampler;

in vec2 texCoord;
in vec2 oneTexel;

%s
out vec4 fragColor;

float hash1(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash1(i), hash1(i + vec2(1, 0)), f.x), mix(hash1(i + vec2(0, 1)), hash1(i + vec2(1, 1)), f.x), f.y);
}

float light(vec2 uv) {
    return dot(texture(DiffuseSampler, uv).rgb, vec3(0.299, 0.587, 0.114));
}

// Someone standing there, near, seen as one sees what has just gone by: a head, shoulders, the rest lost
float shade(vec2 p, float aspect) {
    vec2 q = vec2(p.x - ShadeX * aspect, p.y);
    q.x += 0.10 * (noise(vec2(q.y * 2.4, Clock * 2.0)) - 0.5);
    float head = length((q - vec2(0.0, 0.50)) * vec2(1.05, 0.88)) - 0.17;
    float wide = mix(0.52, 0.33, smoothstep(-0.9, 0.12, q.y));
    vec2 b = abs(q - vec2(0.0, -0.75)) - vec2(wide - 0.20, 0.80);
    float body = length(max(b, 0.0)) + min(max(b.x, b.y), 0.0) - 0.20;
    float d = min(head, body), join = clamp(0.5 + 0.5 * (body - head) / 0.16, 0.0, 1.0);
    d = mix(body, head, join) - 0.16 * join * (1.0 - join);
    return 1.0 - smoothstep(-0.13, 0.20, d);
}

void main() {
    float aspect = oneTexel.y / max(oneTexel.x, 1e-6);
    vec2 n = vec2(LineX, LineY), p = (texCoord - 0.5) * vec2(2.0 * aspect, 2.0);
    float off = dot(p, n) - LineC, side = off < 0.0 ? -1.0 : 1.0;
    vec2 uv = texCoord;
    if (Slip != 0.0) {
        uv += vec2(-n.y, n.x) * side * Slip / vec2(2.0 * aspect, 2.0);
    }
    uv = 0.5 + (uv - 0.5) * (1.0 - 0.014 * Beat * Fear);
    uv = clamp(uv, oneTexel, 1.0 - oneTexel);
    vec3 c = texture(DiffuseSampler, uv).rgb;
    float there = 0.0;
    if (ShadeK > 0.001) {
        there = shade(p, aspect) * ShadeK;
        if (there > 0.004) {
            // What is behind it is dragged along
            vec3 all = c;
            for (int i = 1; i < 6; i++) {
                float d = float(i) * 0.011 * there;
                all += texture(DiffuseSampler, clamp(uv + vec2(d, 0.0), oneTexel, 1.0 - oneTexel)).rgb + texture(DiffuseSampler, clamp(uv - vec2(d, 0.0), oneTexel, 1.0 - oneTexel)).rgb;
            }
            c = all / 11.0;
        }
    }
    float lum = dot(c, vec3(0.299, 0.587, 0.114));
    if (Drain > 0.001) {
        vec3 grey = vec3(lum) * vec3(0.95, 0.99, 1.05);
        // What is left of it is harder: its darks darker
        grey = mix(grey, grey * grey * (3.0 - 2.0 * grey), 0.55);
        c = mix(c, grey, Drain);
    }
    if (Night > 0.001) {
        c *= mix(1.0 - Night, 1.0, smoothstep(0.90, 0.99, min(c.r, min(c.g, c.b))));
    }
    if (Fear > 0.001) {
        vec2 e = (texCoord - 0.5) * 2.0;
        float edge = smoothstep(0.10, 1.55, dot(e, e) * (1.0 + 0.35 * Beat));
        c *= 1.0 - Fear * (0.30 + 0.62 * edge);
        c *= 1.0 - 0.94 * there;
    }
    if (Pale > 0.001) {
        bool sky = texture(DiffuseDepthSampler, uv).r > 0.99999;
        float most = max(c.r, max(c.g, c.b));
        float black = sky ? 0.0 : 1.0 - smoothstep(0.030, 0.075, most);
        // An empty sheet, brushed over: broad strokes, all one way; the land only a paler or a darker grey on it, and its lines
        vec2 q = vec2(p.x * 0.80 + p.y * 0.60, p.y * 0.80 - p.x * 0.60);
        float brush = smoothstep(0.42, 0.60, noise(q * vec2(1.1, 4.6) + 3.0) * 0.65 + noise(q * vec2(3.1, 13.0)) * 0.35);
        float land = sky ? 1.0 : 0.62 + 0.38 * smoothstep(0.0, 0.42, sqrt(lum));
        float line = 0.0;
        if (!sky) {
            float a = light(uv + vec2(oneTexel.x * 1.5, 0.0)) - light(uv - vec2(oneTexel.x * 1.5, 0.0)), b = light(uv + vec2(0.0, oneTexel.y * 1.5)) - light(uv - vec2(0.0, oneTexel.y * 1.5));
            line = clamp(length(vec2(a, b)) * 1.6, 0.0, 0.35);
        }
        vec3 sheet = mix(vec3(0.80, 0.86, 0.87), vec3(0.95, 0.99, 1.0), brush) * land * (1.0 - line);
        c = mix(c, mix(sheet, vec3(0.0), black), Pale);
        // The white of eyes stays what it is
        c = mix(c, vec3(1.0), Pale * step(0.97, min(texture(DiffuseSampler, uv).r, texture(DiffuseSampler, uv).b)) * (sky ? 0.0 : 1.0));
    }
    if (Gap > 0.0) {
        // Ragged by a hair, thinner towards its ends
        float wide = Gap * (0.75 + 0.5 * noise(vec2(dot(p, vec2(-n.y, n.x)) * 9.0, Clock))), far = abs(off);
        c = mix(c, vec3(0.95, 0.98, 1.0), smoothstep(wide * 1.9 + 0.006, wide, far) * 0.75);
        c = mix(c, vec3(0.0), smoothstep(wide + 0.0025, wide, far));
    }
    fragColor = vec4(c, 1.0);
}
"""


def _picture_shader(name, source, uniforms, depth=False):
    """A shader over the whole picture: its source, its uniforms (each a number), and the chain that runs it."""
    path = os.path.join(g.ROOT, f"shaders/program/{name}.fsh")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(source)
    unit = [1.0 if i % 5 == 0 else 0.0 for i in range(16)]
    all_ = [{"name": "ProjMat", "type": "matrix4x4", "count": 16, "values": unit}, {"name": "InSize", "type": "float", "count": 2, "values": [1.0, 1.0]},
            {"name": "OutSize", "type": "float", "count": 2, "values": [1.0, 1.0]}]
    all_ += [{"name": n, "type": "float", "count": 1, "values": [0.0]} for n in uniforms]
    samplers = [{"name": "DiffuseSampler"}] + ([{"name": "DiffuseDepthSampler"}] if depth else [])
    g.write_json(f"shaders/program/{name}.json", {"blend": {"func": "add", "srcrgb": "one", "dstrgb": "zero"}, "vertex": "sobel",
                                                  "fragment": f"arcanes_oublies:{name}", "attributes": ["Position"], "samplers": samplers, "uniforms": all_})
    first = {"name": f"arcanes_oublies:{name}", "intarget": "minecraft:main", "outtarget": "swap"}
    if depth:
        first["auxtargets"] = [{"name": "DiffuseDepthSampler", "id": "minecraft:main:depth"}]
    g.write_json(f"shaders/post/{name}.json", {"targets": ["swap"], "passes": [first, {"name": "blit", "intarget": "swap", "outtarget": "minecraft:main"}]})


def picture_shaders(lenses=4):
    names = [f"{n}{i}" for i in range(lenses) for n in ("X", "Y", "R", "Pull", "Turn")]
    _picture_shader("space_bend", BEND_FSH % {"uniforms": "".join(f"uniform float {n};\n" for n in names),
                                              "bends": "".join(f"    uv = bend(uv, aspect, vec2(X{i}, Y{i}), R{i}, Pull{i}, Turn{i});\n" for i in range(lenses))}, names)
    _picture_shader("void_sight", SIGHT_FSH % "".join(f"uniform float {n};\n" for n in SIGHT), SIGHT, True)


def main():
    g.save(Image.new("RGBA", (8, 8), (255, 255, 255, 255)), DIR + "white.png")
    for name, fn in (("eye", eye), ("point", point), ("iron", iron)):
        g.save(fn(), DIR + name + ".png")
    g.save(veil(), "textures/gui/umbra_veil.png")
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    for name, img in effect_icons().items():
        g.save(img, f"textures/mob_effect/{name}.png")
    hide = [(5, 5, 7), (12, 13, 16), (22, 23, 28), (38, 40, 47)]
    tex = ck.codex_texture(hide, (206, 212, 224), (84, 90, 102), (240, 244, 252), _cover, 9310)
    ck.write_book("eclipse_codex", ck.codex_icon((6, 6, 8), (18, 19, 23), (44, 46, 54), (206, 212, 224), (84, 90, 102), (255, 255, 255)), tex)
    ck.write_ring("umbra", ck.ring((8, 8, 10), (84, 90, 102), (206, 212, 224), (56, 60, 70), (18, 19, 23), (240, 244, 252)))
    abyssal_items()
    g.save(shade(), DIR + "shade.png")
    picture_shaders()
    write_sounds()


if __name__ == "__main__":
    main()
