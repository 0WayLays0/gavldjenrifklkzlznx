#!/usr/bin/env python3
"""Void Magic's art and sounds (the school of the Eclipse): the small white eyes in its dark, the potions' glass, bark,
moss, leaves, crystal and iron, the twelve spell icons, the Abyssal Forge's things and its panel, the shader that bends
space, the effects' icons, the smoke at the edge of sight, the Codex of the Eclipse, its affinity ring, and thirteen sounds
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

BG = (124, 130, 142)
NIGHT = (14, 15, 19)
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


def veil(w=512, h=288):
    """What is seen at the edge of sight in the dark: black smoke creeping in, ragged."""
    x, y = _grid(w, h)
    n = np.asarray(Image.fromarray((_tile_noise(256, 4, 906, 5) * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC), float) / 255
    m = np.asarray(Image.fromarray((_tile_noise(256, 7, 908, 4) * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC), float) / 255
    d = np.hypot(x * .92, y * .98) + (n - .5) * .75 + (m - .5) * .25
    a = np.clip((d - .74) / .5, 0, 1) ** 1.3
    return _img(np.full((h, w, 3), 1.0) * (np.clip(m - .5, 0, 1) * 26)[..., None], a * 250)


# ---------------------------------------------------------------- the potions

def glass(size=64):
    """Bottle-green glass: streaked along its height, lighter where it thins, bubbles caught in it."""
    n = _tile_noise(size, 3, 911, 4)
    streak = _tile_noise(size, 6, 912, 3)
    yy, xx = np.mgrid[0:size, 0:size].astype(float)
    band = .5 + .5 * np.sin(xx / size * 2 * math.pi * 3 + (n - .5) * 5)
    t = np.clip(.25 + .45 * band + .3 * streak, 0, 1)
    rgb = _ramp(t, [(0, (18, 70, 26)), (.4, (54, 138, 34)), (.75, (138, 206, 54)), (1, (226, 250, 140))])
    alpha = 150 + 70 * t
    return _img(rgb, alpha)


def bark(size=64):
    """Old root bark: grey-brown, split into long plates along its length (V), fine cracks across them, lichen on some,
    pale where it is worn."""
    yy, xx = np.mgrid[0:size, 0:size].astype(float)
    w = _tile_noise(size, 3, 915, 4)
    plates = np.abs(np.sin(xx / size * 2 * math.pi * 3 + (w - .5) * 7)) ** .6
    fine = _tile_noise(size, 12, 928, 2)
    cracks = np.clip((_ridged(size, 6, 929, 3) - .90) / .08, 0, 1) * (plates > .5)
    knots = _tile_noise(size, 4, 916, 4)
    height = .62 * plates + .22 * knots + .16 * fine - .3 * cracks
    diffuse, _ = _shade(height, 4.5)
    rgb = _ramp(np.clip(.08 + .92 * height, 0, 1), [(0, (40, 36, 34)), (.35, (96, 88, 78)), (.7, (150, 138, 120)), (1, (206, 194, 168))])
    rgb = _blend(rgb, (118, 142, 104), np.clip((knots - .56) / .12, 0, 1) * plates * .5)
    return _img(rgb * (.6 + .65 * diffuse)[..., None])


def crystal(size=64):
    """Cut crystal: nearly clear, lavender, frosted at its edges, flaws running through it."""
    x, y = _grid(size, size)
    edge = np.clip((np.maximum(np.abs(x), np.abs(y)) - .72) / .28, 0, 1)
    flaw = np.clip((_ridged(size, 3, 917, 4) - .94) / .05, 0, 1)
    n = _tile_noise(size, 4, 918, 3)
    rgb = _blend(np.full((size, size, 3), 1.0) * np.array((168, 160, 236)) * (.75 + .4 * n)[..., None], (244, 242, 255), np.maximum(edge, flaw * .7))
    return _img(rgb, 70 + 135 * edge + 70 * flaw + 25 * n)


def iron(size=64):
    """Old silvered iron: brushed, pitted, darker in the pits."""
    n, fine = _tile_noise(size, 4, 919, 4), _tile_noise(size, 16, 920, 2)
    diffuse, spec = _shade(.6 * n + .25 * fine, 3)
    rgb = _ramp(np.clip(.2 + .7 * n, 0, 1), [(0, (62, 62, 72)), (.5, (128, 128, 138)), (1, (206, 206, 210))])
    return _img(rgb * (.6 + .5 * diffuse)[..., None] + spec[..., None] * 60)


def leaf(size=32):
    """A leaf, its stalk at the foot (V 1): toothed, ribbed, yellowing at its edge; clear round it."""
    x, y = _grid(size, size)
    t = (1 - y) / 2
    half = .92 * np.sin(np.clip(t, 0, 1) ** .72 * math.pi) ** .8 * (1 + .07 * np.sin(t * 38))
    inside = np.abs(x) < half
    rib = np.exp(-(x / .06) ** 2) + .6 * np.exp(-((np.sin((t * 7 - np.abs(x) * 1.6) * math.pi)) / .16) ** 2)
    n = _tile_noise(size, 4, 925, 3)
    k = np.clip(np.abs(x) / np.maximum(half, .01), 0, 1)
    rgb = _ramp(np.clip(.35 + .4 * n + .25 * k, 0, 1), [(0, (30, 70, 26)), (.5, (72, 134, 44)), (1, (170, 196, 74))])
    return _img(_blend(rgb, (176, 214, 110), np.clip(rib, 0, 1) * .55), np.where(inside, 255, 0))


def moss(size=32):
    """Moss: a pile of tiny green tufts, lit at their tips."""
    n, f = _tile_noise(size, 5, 926, 3), _tile_noise(size, 14, 927, 2)
    diffuse, _ = _shade(.4 * n + .6 * f, 3)
    rgb = _ramp(np.clip(.2 * n + .85 * f, 0, 1), [(0, (22, 44, 18)), (.5, (66, 108, 38)), (1, (158, 196, 82))])
    return _img(rgb * (.6 + .6 * diffuse)[..., None])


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
    pale, "w" their eyes, "r" a foe."""
    tone = {"#": (5, 5, 8), "+": (70, 75, 88), "e": (255, 255, 255), "g": (214, 220, 232), "w": (92, 98, 112), "r": (206, 70, 62), "k": (150, 40, 38)}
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


def presence_icon():
    # A foe, and round them shapes that watch
    return ck.icon(lambda d, img, S: _pixels(d, S, """
................
.++++......++++.
+####+....+####+
+e##e+.rr.+e##e+
+####+.rr.+####+
.+##+.rrrr.+##+.
+####+rrrr+####+
+#####+rr+#####+
+####++++++####+
+###+######+###+
+##+########+##+
+#+##e####e##+#+
.++##########++.
..+##########+..
...+########+...
.++##########++.
"""), BG, NIGHT)


def grasp_icon():
    # A hand out of the ground, closed on someone
    return ck.icon(lambda d, img, S: _pixels(d, S, """
................
......rrrr......
.++...rrrr...++.
+##+...rr...+##+
+##+.rrrrrr.+##+
+###+rkrrkr+###+
.+##+.krrk.+##+.
.+###+.rr.+###+.
+++###+rr+###+++
##++###++###++##
###+########+###
+##############+
.+############+.
..+##########+..
...+########+...
...+########+...
"""), BG, NIGHT)


def forge_icon():
    def draw(d, img, S):
        def mass(q):
            q.ellipse((.12 * S, .50 * S, .88 * S, 1.08 * S), fill=255)
            for x, y, r in ((.24, .60, .13), (.76, .62, .14), (.5, .55, .15)):
                q.ellipse(((x - r) * S, (y - r) * S, (x + r) * S, (y + r) * S), fill=255)
            for x0, x1, y1 in ((.20, .10, .34), (.80, .92, .36), (.34, .28, .30), (.68, .74, .28)):
                _tendril(q, S, [(x0, .62), ((x0 + x1) / 2 + .02, .48), (x1, y1)], .07, .012)
        def blade(q):
            q.polygon([(.5 * S, .02 * S), (.575 * S, .14 * S), (.56 * S, .52 * S), (.44 * S, .52 * S), (.425 * S, .14 * S)], fill=255)
            q.polygon([(.30 * S, .50 * S), (.70 * S, .50 * S), (.66 * S, .575 * S), (.34 * S, .575 * S)], fill=255)
            q.rectangle((.465 * S, .55 * S, .535 * S, .80 * S), fill=255)
        _body(img, S, mass, fray=1, seed=28)
        _body(img, S, mass, rim=(120, 128, 142))
        _body(img, S, blade)
        d.line([(.5 * S, .07 * S), (.5 * S, .49 * S)], fill=(150, 160, 178, 255), width=max(2, int(.012 * S)))
    return ck.icon(draw, BG, NIGHT)


def shift_icon():
    def draw(d, img, S):
        # Two doors that are one, and a road between them that has been folded
        for k in range(7):
            t = k / 6
            y = .80 + .10 * math.sin(t * math.pi)
            d.line([((.22 + .56 * t) * S, y * S), ((.22 + .56 * min(1, t + .09)) * S, (.80 + .10 * math.sin(min(1, t + .09) * math.pi)) * S)], fill=(236, 240, 250, 255), width=max(2, int(.030 * S)))
        for cx, s, k in ((.27, 1, 31), (.75, -1, 32)):
            box = ((cx - .17) * S, .10 * S, (cx + .17) * S, .82 * S)
            _body(img, S, lambda q, box=box: q.ellipse(box, fill=255), fray=.9, seed=k)
            d.ellipse(box, fill=(3, 3, 5, 255), outline=ck.a(PALE), width=max(2, int(.020 * S)))
            for i in range(1, 4):
                w = 1 - i * .25
                x = cx + s * .035 * i
                v = 170 - 42 * i
                d.ellipse(((x - .17 * w) * S, (.46 - .36 * w) * S, (x + .17 * w) * S, (.46 + .36 * w) * S), outline=(v, v + 6, v + 18, 255), width=max(1, int(.010 * S)))
        shape = lambda q: _person(q, S, .5, .72, .36, 1.2, (.9, .9))
        _body(img, S, shape)
        _eyes(img, d, S, .555, .40, .022, .020, .012)
    return ck.icon(draw, BG, NIGHT)


def oblivion_icon():
    def draw(d, img, S):
        def ball(q):
            q.ellipse((.20 * S, .20 * S, .80 * S, .80 * S), fill=255)
        def drawn(q):
            for i in range(7):
                a = i * math.tau / 7 + .3
                pts = [(.5 + math.cos(a + u * 1.5) * (.30 + .24 * u), .5 + math.sin(a + u * 1.5) * (.30 + .24 * u)) for u in (0, .33, .66, 1)]
                _tendril(q, S, pts, .06, .012, 30)
        _body(img, S, drawn, rim=(120, 128, 142))
        _body(img, S, ball, fray=1, seed=33)
        d.ellipse((.20 * S, .20 * S, .80 * S, .80 * S), fill=(2, 2, 3, 255))
        x, y = np.meshgrid((np.arange(S) + .5) / S, (np.arange(S) + .5) / S)
        rr, a = np.hypot(x - .5, y - .5), np.arctan2(y - .5, x - .5)
        k = np.exp(-((rr - .305) / .009) ** 2) * (.35 + .65 * (.5 + .5 * np.cos(a + 2.2)) ** 2)
        base = np.asarray(img, float)
        base[..., :3] = np.clip(base[..., :3] + k[..., None] * np.array(PALE, float) * 1.1, 0, 255)
        img.paste(Image.fromarray(base.astype(np.uint8), "RGBA"))
        # What goes into it: a spark, a gem, a star of magic, half gone
        for px, py, c in ((.13, .22, (255, 170, 70)), (.88, .28, (110, 200, 255)), (.82, .86, (190, 120, 255)), (.14, .82, (120, 230, 140))):
            g.glow_spot(img, px * S, py * S, .10 * S, c, .8)
            d.polygon([((px - .035) * S, py * S), (px * S, (py - .045) * S), ((px + .035) * S, py * S), (px * S, (py + .045) * S)], fill=c + (255,))
    return ck.icon(draw, BG, NIGHT)


def faces_icon():
    # The same face, over and over
    return ck.icon(lambda d, img, S: _pixels(d, S, """
................
.++++.++++.++++.
+####+####+####+
+e##e+e##e+e##e+
+####+####+####+
.+##+++##+++##+.
.+++++.++.+++++.
+#####+##+#####+
+#####+##+#####+
+#e#e#+##+#e#e#+
+#####+##+#####+
.+###++++++###+.
+###+######+###+
+##+########+##+
+##+#ee##ee#+##+
+##+########+##+
"""), BG, NIGHT)


ICONS = (("black_rift", rift_icon), ("erasure", erasure_icon), ("world_in_hand", orb_icon), ("devouring_tendrils", tendrils_icon),
         ("total_eclipse", eclipse_icon), ("black_doppelganger", doppel_icon), ("false_presence", presence_icon), ("void_grasp", grasp_icon),
         ("abyssal_forge", forge_icon), ("void_shift", shift_icon), ("oblivion", oblivion_icon), ("thousand_faces", faces_icon))


def effect_icons():
    """The effects' icons, 18 by 18: held by the void, rootbound, the chained soul."""
    def held(d, img, S):
        d.ellipse((4, 4, 68, 68), fill=(226, 232, 244, 255))
        d.ellipse((9, 8, 69, 68), fill=(4, 4, 6, 255))
        for x in (27, 47):
            d.polygon([(x - 7, 38), (x, 33), (x + 7, 38), (x, 43)], fill=(255, 255, 255, 255))
    def rooted(d, img, S):
        d.line([(36, 4), (36, 44)], fill=(120, 200, 70, 255), width=10)
        for x0, y0, x1, y1 in ((36, 40, 10, 66), (36, 40, 26, 70), (36, 40, 46, 70), (36, 40, 62, 64), (36, 28, 56, 14), (36, 34, 14, 22)):
            d.line([(x0, y0), (x1, y1)], fill=(130, 132, 120, 255), width=6)
        d.ellipse((26, 2, 46, 20), fill=(160, 230, 90, 255))
    def chained(d, img, S):
        d.polygon([(36, 4), (54, 22), (46, 62), (36, 70), (26, 62), (18, 22)], fill=(92, 64, 214, 255), outline=(214, 206, 255, 255))
        d.line([(40, 14), (30, 32), (42, 36), (32, 58)], fill=(240, 234, 255, 255), width=4)
        for i in range(5):
            d.ellipse((6 + i * 12, 40 - i * 5, 18 + i * 12, 48 - i * 5), outline=(190, 190, 200, 255), width=3)
    out = {}
    for name, fn in (("void_held", held), ("rootbound", rooted), ("chained_soul", chained)):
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


def sound_faces():
    """2.8 s: one becomes a crowd: the same step taken by twenty, spreading, their breaths, a low chord under them."""
    t = _t(2.8)
    rng = np.random.default_rng(974)
    s = np.zeros_like(t)
    for i in range(26):
        at = .12 + rng.random() ** 1.6 * 1.3
        u = np.clip(t - at, 0, None)
        s += (_band(_noise(2.8, 9800 + i), 200 + 200 * rng.random(), 2600) * np.exp(-u / .05) * .5 + np.sin(2 * np.pi * (52 + 30 * rng.random()) * u) * np.exp(-u / .09)) * (t >= at) * (.4 + .6 * rng.random())
    breath = _band(_noise(2.8, 975), 500, 2400) * np.clip(t / .5, 0, 1) * np.clip((2.8 - t) / 1.6, 0, 1) * (.5 + .5 * np.sin(2 * np.pi * 1.7 * t)) * .3
    chord = sum(np.sin(2 * np.pi * f * t + i) for i, f in enumerate((55, 58.3, 82.4, 110, 116.5))) * np.clip(t / .3, 0, 1) * np.exp(-t / 1.1) * .22
    return _done(_hall(s * .8 + breath + chord, 2.0, 976, .4, 2200), .92, .2)


def sound_grasp():
    """1.2 s: arms close on someone: a lash, the creak of something wound tight, a blunt catch."""
    t = _t(1.2)
    lash = _band(_noise(1.2, 977), 600, 5200) * np.clip(t / .09, 0, 1) ** 2 * np.exp(-np.clip(t - .09, 0, None) / .025)
    s = np.clip(t - .10, 0, None)
    hold = np.sin(2 * np.pi * np.cumsum(58 + 90 * np.exp(-s / .03)) / RATE) * np.exp(-s / .16) * (t >= .10) * 1.6
    f = 150 + 60 * np.sin(2 * np.pi * 1.7 * t)
    creak = np.sign(np.sin(2 * np.pi * np.cumsum(22 + 26 * np.clip(s / .6, 0, 1)) / RATE)) * np.sin(2 * np.pi * np.cumsum(f) / RATE)
    creak = _band(creak, 160, 1400) * np.clip(s / .08, 0, 1) * np.clip((1.0 - t) / .5, 0, 1) * .55
    return _done(_hall(lash + hold + creak, .8, 978, .22, 2600), .9)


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


def sound_harden():
    """1.4 s: it sets: a crackle running through it, then a dark ring, as of a black bell struck and held."""
    t = _t(1.4)
    rng = np.random.default_rng(982)
    crackle = np.zeros_like(t)
    for at in np.sort(rng.random(34)) * .30:
        u = np.clip(t - at, 0, None)
        crackle += _band(_noise(1.4, int(at * 1e6) + 7), 1500, 7500) * np.exp(-u / .005) * (t >= at) * rng.random()
    s = np.clip(t - .30, 0, None)
    ring = sum(np.sin(2 * np.pi * f * s) * np.exp(-s / d) * a for f, d, a in ((196, .55, 1), (297, .42, .6), (531, .30, .45), (822, .20, .3), (1391, .10, .2))) * (t >= .30)
    thud = np.sin(2 * np.pi * np.cumsum(50 + 80 * np.exp(-s / .03)) / RATE) * np.exp(-s / .18) * (t >= .30) * 1.3
    return _done(_hall(crackle * .6 + ring * .7 + thud, 1.1, 983, .3, 3000), .88)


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


def sound_oblivion():
    """4.5 s: a globe of nothing opens: every sound drawn down into one low note, and the hush there is about it."""
    t = _t(4.5)
    k = np.clip(t / .8, 0, 1)
    drawn = _band(_noise(4.5, 988), 200, 4200) * k ** 3 * (t < .82) * .7
    s = np.clip(t - .8, 0, None)
    hole = np.sin(2 * np.pi * np.cumsum(29 + 70 * np.exp(-s / .09)) / RATE) * np.exp(-s / 1.2) * (t >= .8) * 2
    drone = sum(np.sin(2 * np.pi * f * (1 + .004 * np.sin(2 * np.pi * (.7 + .2 * i) * t)) * t) / (i + 1.3) for i, f in enumerate((41.2, 61.7, 65.4, 98.6)))
    drone *= np.clip(s / .4, 0, 1) * np.clip((4.5 - t) / 2.4, 0, 1) * .8
    hush = _band(_noise(4.5, 989), 90, 360) * (.6 + .4 * np.sin(2 * np.pi * .6 * t)) * np.clip(s / .6, 0, 1) * np.clip((4.5 - t) / 2, 0, 1) * .5
    return _done(_hall(np.tanh(drawn + hole + drone + hush), 2.4, 990, .35, 1700), .95, .4)


SOUNDS = {"void.double": sound_double, "void.faces": sound_faces, "void.grasp": sound_grasp, "void.forge": sound_forge, "void.harden": sound_harden,
          "void.shift": sound_shift, "void.oblivion": sound_oblivion, "void.rift": sound_rift, "void.erase": sound_erase, "void.orb": sound_orb, "void.tendrils": sound_tendrils, "void.eclipse": sound_eclipse,
          "void.wave": sound_wave}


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


# ---------------------------------------------------------------- the potions' items and blocks

def flask_models():
    """The potions are drawn by the game's code in 3D everywhere (client/render/umbra/FlaskModels, PlainFlasks): their models only
    say so, and how they are held."""
    hand = {"rotation": [10, 45, 0], "translation": [0, 3, 1], "scale": [.62, .62, .62]}
    first = {"rotation": [0, 45, 0], "translation": [1.5, 3.5, 0], "scale": [.72, .72, .72]}
    for name, glassy in (("rootbound_flask", "moss_block"), ("chained_phylactery", "amethyst_block"),
                         ("bloodglass_bottle", "red_stained_glass"), ("nightcut_flacon", "black_concrete")):
        g.write_json(f"models/item/{name}.json", {
            "parent": "minecraft:builtin/entity", "gui_light": "front",
            "display": {
                "gui": {"rotation": [12, 28, 0], "translation": [0, 0, 0], "scale": [1.02, 1.02, 1.02]},
                "ground": {"translation": [0, 2, 0], "scale": [.55, .55, .55]},
                "fixed": {"rotation": [0, 180, 0], "scale": [.9, .9, .9]},
                "head": {"translation": [0, 13, 0]},
                "thirdperson_righthand": hand, "thirdperson_lefthand": hand,
                "firstperson_righthand": first, "firstperson_lefthand": first}})
        g.write_json(f"models/block/{name}.json", {"textures": {"particle": f"minecraft:block/{glassy}"}})
        g.write_json(f"blockstates/{name}.json", {"variants": {"": {"model": f"arcanes_oublies:block/{name}"}}})


# ---------------------------------------------------------------- the Abyssal Forge's things

# Each 16 by 16: "#" the void, "o" its lit edge (a hairline of cold light), "+" an edge half in the dark, "g" the grip. The blade's
# is only its picture on the forge's panel (in hand and in a slot it is client/render/umbra/AbyssalBlade, in 3D): "v" and "w" the
# violet and its white heat, "T", "t" and "d" its verdigris, light to dark, "c" its crystal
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
    "abyssal_axe": """
................
.......oo.......
......o##o......
.....o###+gg....
....o####gg+....
....o###gg##o...
....+##gg+##+...
.....+gg..++....
.....gg.........
....gg..........
...gg...........
..gg............
.gg.............
gg..............
g...............
................""",
    "abyssal_pickaxe": """
................
.....ooooo......
...oo#####o.....
....++++###g....
........+gg#o...
........gg##o...
.......gg+##o...
......gg.+##o...
.....gg...+#o...
....gg....+#o...
...gg.....+#o...
..gg.......+o...
.gg.........+...
gg..............
g...............
................""",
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


def void_matter(size=16, edge=True):
    """A block of the void: next to black, a little smoke in it, its rim a shade less dark."""
    rng = np.random.default_rng(995)
    n = _tile_noise(size, 4, 996, 3)
    a = 7 + 13 * n + rng.random((size, size)) * 4
    if edge:
        rim = np.zeros((size, size), bool)
        rim[0], rim[-1], rim[:, 0], rim[:, -1] = True, True, True, True
        a = np.where(rim, a + 9, a)
    return _img(np.dstack([a, a * 1.03, a * 1.18]))


def shield_texture():
    """64 by 64, the abyssal shield's (models/item/abyssal_shield): its face at the left, a cold rim, a slit of an eye."""
    a = np.asarray(void_matter(64, False), float).copy()
    a[..., :3] *= .9
    img = Image.fromarray(a.astype(np.uint8), "RGBA")
    d = ImageDraw.Draw(img)
    # Face (0..28 by 0..48): ragged cold cracks from the eye out, a hairline rim
    d.rectangle((0, 0, 27, 47), outline=(150, 160, 178, 255))
    d.rectangle((1, 1, 26, 46), outline=(44, 47, 56, 255))
    rng = np.random.default_rng(997)
    for i in range(9):
        t = i * math.tau / 9 + .2
        x, y = 13.5 + 6 * math.cos(t), 21 + 5 * math.sin(t)
        for _ in range(4):
            nx, ny = x + math.cos(t) * 3 + rng.normal() * 1.2, y + math.sin(t) * 4 + rng.normal() * 1.2
            if not (2 < nx < 25 and 2 < ny < 45):
                break
            d.line((x, y, nx, ny), fill=(74, 80, 94, 255))
            x, y = nx, ny
    d.polygon([(6, 21), (13.5, 16), (21, 21), (13.5, 26)], fill=(18, 19, 24, 255), outline=(150, 160, 178, 255))
    d.polygon([(8, 21), (13.5, 19), (19, 21), (13.5, 23)], fill=(244, 247, 255, 255))
    return img


def abyssal_items():
    for i, (name, rows) in enumerate(ABYSSAL.items()):
        g.save(_abyssal(rows, 991 + i), f"textures/item/{name}.png")
        g.write_json(f"models/item/{name}.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": f"arcanes_oublies:item/{name}"}})
    # The blade is drawn by the game's code, in 3D, held as any sword is
    third = {"translation": [0, 4, .5], "scale": [.85, .85, .85]}
    # Before its bearer's eyes: turned a little to show its flat, the whole of it in sight, leaning in
    first = {"translation": [-1, 3.4, -2.6], "scale": [.68, .68, .68]}
    g.write_json("models/item/abyssal_blade.json", {
        "parent": "minecraft:builtin/entity", "gui_light": "front", "textures": {"particle": "arcanes_oublies:block/void_matter"},
        "display": {
            "ground": {"translation": [0, 2, 0], "scale": [.5, .5, .5]},
            "fixed": {"rotation": [0, 180, 0], "scale": [1, 1, 1]},
            "head": {"rotation": [0, 180, 0], "translation": [0, 13, 7]},
            "thirdperson_righthand": {"rotation": [0, -90, 55], **third}, "thirdperson_lefthand": {"rotation": [0, 90, -55], **third},
            "firstperson_righthand": {"rotation": [27.4, -58.1, 45.4], **first}, "firstperson_lefthand": {"rotation": [27.4, -58.1, -44.6], **first}}})
    g.save(shield_texture(), "textures/item/abyssal_shield.png")
    # Held as the game's own shield is, but a model of its own: a slab, its two horned corners, a spike below, a handle
    face = {"uv": [0, 0, 7, 12], "texture": "#0"}
    side = {"uv": [7.5, 0, 8.5, 12], "texture": "#0"}
    cap = {"uv": [7.5, 0, 14.5, 1], "texture": "#0"}
    dark = {"uv": [8, 8, 12, 12], "texture": "#0"}
    def box(a, b, front=None):
        f = {k: dict(dark) for k in ("north", "south", "east", "west", "up", "down")}
        if front:
            f["north"], f["south"] = dict(face), dict(dark)
            f["east"], f["west"], f["up"], f["down"] = dict(side), dict(side), dict(cap), dict(cap)
        return {"from": a, "to": b, "faces": f}
    elements = [box([1, -3, 7], [15, 17, 8.2], True), box([-.4, 11, 6.9], [1, 19.5, 8.1]), box([15, 11, 6.9], [16.4, 19.5, 8.1]),
                box([4.5, -6, 7.05], [11.5, -3, 8.1]), box([6.6, -8.6, 7.1], [9.4, -6, 8.05]), box([7, 5, 8.2], [9, 11, 12.5])]
    hold = {
        "thirdperson_righthand": {"rotation": [0, 90, 0], "translation": [2, 3, 1], "scale": [.95, .95, .95]},
        "thirdperson_lefthand": {"rotation": [0, 90, 0], "translation": [2, 3, 1], "scale": [.95, .95, .95]},
        "firstperson_righthand": {"rotation": [0, 0, 5], "translation": [-3.5, .5, -3], "scale": [.9, .9, .9]},
        "firstperson_lefthand": {"rotation": [0, 0, 5], "translation": [2.5, .5, -3], "scale": [.9, .9, .9]},
        "gui": {"rotation": [12, 200, -4], "translation": [0, 1, 0], "scale": [.60, .60, .60]},
        "fixed": {"rotation": [0, 180, 0], "translation": [0, 1.5, 0], "scale": [.62, .62, .62]},
        "ground": {"translation": [0, 3, 0], "scale": [.4, .4, .4]},
        "head": {"translation": [0, 10, 0]}}
    raised = dict(hold)
    raised["thirdperson_righthand"] = {"rotation": [45, 155, 0], "translation": [-1.5, 3, 1], "scale": [.95, .95, .95]}
    raised["thirdperson_lefthand"] = {"rotation": [45, 155, 0], "translation": [3.5, 3, 1], "scale": [.95, .95, .95]}
    raised["firstperson_righthand"] = {"rotation": [0, 0, -5], "translation": [-9, 3.5, -4], "scale": [.95, .95, .95]}
    raised["firstperson_lefthand"] = {"rotation": [0, 0, -5], "translation": [-3, 3.5, -4], "scale": [.95, .95, .95]}
    textures = {"0": "arcanes_oublies:item/abyssal_shield", "particle": "arcanes_oublies:item/abyssal_shield"}
    g.write_json("models/item/abyssal_shield_blocking.json", {"gui_light": "front", "textures": textures, "elements": elements, "display": raised})
    g.write_json("models/item/abyssal_shield.json", {"gui_light": "front", "textures": textures, "elements": elements, "display": hold,
                                                    "overrides": [{"predicate": {"blocking": 1}, "model": "arcanes_oublies:item/abyssal_shield_blocking"}]})
    g.save(void_matter(), "textures/block/void_matter.png")
    g.write_json("models/block/void_matter.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "arcanes_oublies:block/void_matter"}})
    g.write_json("blockstates/void_matter.json", {"variants": {"": {"model": "arcanes_oublies:block/void_matter"}}})


def _smoke_disc(size, r, rag, seed, soft=.10):
    """A ragged black disc gone to smoke at its rim: how much of it there is at each point."""
    x, y = _grid(size, size)
    a = np.arctan2(y, x)
    n = _tile_noise(size, 4, seed, 5)
    wob = sum(math.sin(seed + k) * np.cos(a * k + seed * k) / k for k in (2, 3, 5, 7))
    d = np.hypot(x, y) + (n - .5) * rag + wob * rag * .22
    return np.clip((r - d) / soft, 0, 1)


def forge_panel():
    """The Abyssal Forge's panel (client/render/umbra/ForgeScreen), 128 by 128 each: the mass, a shard, a shard lit, a strand, the
    six shapes."""
    S = 128
    mass = _smoke_disc(S, .70, .75, 998, .22)
    g.save(_img(np.full((S, S, 3), 3.0), mass * 252), "textures/gui/forge/mass.png")
    k = _smoke_disc(S, .74, .34, 1000, .06)
    soft = _smoke_disc(S, .90, .60, 1000, .34)
    rim = np.clip(k * (1 - k) * 4, 0, 1)
    g.save(_img(np.dstack([6 + rim * 52, 6 + rim * 57, 9 + rim * 68]), np.maximum(k, soft * .7) * 255), "textures/gui/forge/shard.png")
    x, y = _grid(S, S)
    halo = np.exp(-((np.hypot(x, y) - .74) / .10) ** 2) * .55
    g.save(_img(np.dstack([np.full((S, S), 226.0), np.full((S, S), 233.0), np.full((S, S), 246.0)]), np.clip(rim * .95 + halo * .6, 0, 1) * 255), "textures/gui/forge/shard_lit.png")
    strand = np.zeros((S, S))
    for j, (amp, ph, w) in enumerate(((.07, 0, .045), (.10, 2, .026), (.06, 4, .020))):
        line = amp * np.sin(x * 5 + ph) * (1 - x * x)
        strand = np.maximum(strand, np.clip((w * (1 - .45 * np.abs(x)) - np.abs(y - line)) / .018, 0, 1))
    g.save(_img(np.full((S, S, 3), 4.0), strand * 245), "textures/gui/forge/strand.png")
    # What it can be: the things themselves, in the light of the panel
    for name in ("blade", "axe", "pickaxe"):
        img = _abyssal(ABYSSAL["abyssal_" + name], 1)
        lit = np.asarray(img, float).copy()
        lit[..., :3] = np.clip(lit[..., :3] * 1.12 + (22 if name == "blade" else 46), 0, 255)
        g.save(Image.fromarray(lit.astype(np.uint8), "RGBA").resize((S, S), Image.NEAREST), f"textures/gui/forge/{name}.png")
    def flat(draw):
        img = Image.new("RGBA", (S * 4, S * 4), (0, 0, 0, 0))
        draw(ImageDraw.Draw(img), S * 4)
        return img.resize((S, S), Image.LANCZOS)
    lit, mid, low = (226, 233, 246, 255), (96, 102, 116, 255), (40, 43, 51, 255)
    def shield(d, W):
        p = [(.14, .12), (.32, .18), (.5, .12), (.68, .18), (.86, .12), (.84, .52), (.70, .78), (.5, .95), (.30, .78), (.16, .52)]
        d.polygon([(px * W, py * W) for px, py in p], fill=low, outline=lit, width=int(.03 * W))
        d.polygon([(.28 * W, .46 * W), (.5 * W, .33 * W), (.72 * W, .46 * W), (.5 * W, .59 * W)], fill=(14, 15, 19, 255), outline=mid, width=int(.02 * W))
        d.polygon([(.36 * W, .46 * W), (.5 * W, .41 * W), (.64 * W, .46 * W), (.5 * W, .51 * W)], fill=lit)
    def bridge(d, W):
        for k in range(6):
            y0, y1 = .90 - k * .135, .90 - k * .135 - .105
            w0, w1 = .44 - k * .058, .44 - (k + .78) * .058
            d.polygon([((.5 - w0) * W, y0 * W), ((.5 + w0) * W, y0 * W), ((.5 + w1) * W, y1 * W), ((.5 - w1) * W, y1 * W)], fill=low if k % 2 else (56, 60, 70, 255), outline=lit if k == 0 else mid, width=int(.014 * W))
    def wall(d, W):
        for r in range(4):
            y0 = .16 + r * .18
            for c in range(4):
                x0 = .08 + c * .28 - (.14 if r % 2 else 0)
                a, b = max(.08, x0), min(.92, x0 + .26)
                if b - a > .04:
                    d.rectangle((a * W, y0 * W, b * W, (y0 + .16) * W), fill=low if (r + c) % 2 else (56, 60, 70, 255), outline=mid, width=int(.012 * W))
        d.line((.08 * W, .155 * W, .92 * W, .155 * W), fill=lit, width=int(.02 * W))
    for name, fn in (("shield", shield), ("bridge", bridge), ("wall", wall)):
        g.save(flat(fn), f"textures/gui/forge/{name}.png")


BEND_FSH = """#version 150

// Space bent on the picture (Void Shift, Oblivion: client/render/umbra/SpaceBend): up to four places, about each of which
// what is seen is drawn in (Pull) and turned (Turn), less and less out to R (of the picture's height); and the whole of it
// swaying (Sway), for one whom a fold leads astray.
// Written by tools/umbra_assets.py.

uniform sampler2D DiffuseSampler;

in vec2 texCoord;
in vec2 oneTexel;

%(uniforms)suniform float Sway;
uniform float Clock;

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
%(bends)s    if (Sway > 0.001) {
        vec2 p = uv - 0.5;
        float far = dot(p, p) * 2.0;
        uv += Sway * vec2(sin(uv.y * 7.0 + Clock * 1.3) + 0.6 * sin(uv.y * 15.0 - Clock * 2.1), 0.7 * sin(uv.x * 8.0 - Clock * 1.1)) * (0.004 + 0.010 * far);
    }
    fragColor = vec4(texture(DiffuseSampler, clamp(uv, oneTexel, 1.0 - oneTexel)).rgb, 1.0);
}
"""


def bend_shader(lenses=4):
    names = [f"{n}{i}" for i in range(lenses) for n in ("X", "Y", "R", "Pull", "Turn")]
    path = os.path.join(g.ROOT, "shaders/program/space_bend.fsh")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(BEND_FSH % {"uniforms": "".join(f"uniform float {n};\n" for n in names),
                            "bends": "".join(f"    uv = bend(uv, aspect, vec2(X{i}, Y{i}), R{i}, Pull{i}, Turn{i});\n" for i in range(lenses))})
    unit = [1.0 if i % 5 == 0 else 0.0 for i in range(16)]
    uniforms = [{"name": "ProjMat", "type": "matrix4x4", "count": 16, "values": unit}, {"name": "InSize", "type": "float", "count": 2, "values": [1.0, 1.0]},
                {"name": "OutSize", "type": "float", "count": 2, "values": [1.0, 1.0]}]
    uniforms += [{"name": n, "type": "float", "count": 1, "values": [0.0]} for n in names + ["Sway", "Clock"]]
    g.write_json("shaders/program/space_bend.json", {"blend": {"func": "add", "srcrgb": "one", "dstrgb": "zero"}, "vertex": "sobel",
                                                    "fragment": "arcanes_oublies:space_bend", "attributes": ["Position"],
                                                    "samplers": [{"name": "DiffuseSampler"}], "uniforms": uniforms})
    g.write_json("shaders/post/space_bend.json", {"targets": ["swap"], "passes": [
        {"name": "arcanes_oublies:space_bend", "intarget": "minecraft:main", "outtarget": "swap"},
        {"name": "blit", "intarget": "swap", "outtarget": "minecraft:main"}]})


def main():
    g.save(Image.new("RGBA", (8, 8), (255, 255, 255, 255)), DIR + "white.png")
    for name, fn in (("eye", eye), ("glass", glass), ("leaf", leaf), ("moss", moss), ("bark", bark), ("crystal", crystal), ("iron", iron)):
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
    flask_models()
    abyssal_items()
    forge_panel()
    bend_shader()
    write_sounds()


if __name__ == "__main__":
    main()
