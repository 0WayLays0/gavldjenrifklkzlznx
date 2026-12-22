#!/usr/bin/env python3
"""Void Magic's art and sounds (the school of the Eclipse): eyes of white light and their rays, the corona of a black
sun, the threads of a river of stars, a bubble of glass, the potions' glass, bark, moss, leaves, crystal and iron, the five spell
icons, the effects' icons, the Codex of the Eclipse, its affinity ring, and five sounds made here from noise and sines.
The bodies filled with stars are not a texture but a shader (shaders/core/void_body).
Called by gen_assets.py (run that one, or this file alone; needs ffmpeg with libvorbis for the sounds). Original art,
INSPIRED by the user's brief (a being of living darkness, starry skin, white eyes) and by the mood of the pictures they
sent; nothing is copied from them.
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

BG = (22, 26, 52)
NIGHT = (3, 3, 10)
STAR = (236, 242, 255)
BLUE = (120, 160, 255)
VIOLET = (170, 110, 255)
ROSE = (255, 150, 170)
DIR = "textures/entity/umbra/"


def _img(rgb, alpha=None):
    h, w = rgb.shape[:2]
    a = np.full((h, w), 255.0) if alpha is None else np.clip(alpha, 0, 255)
    return Image.fromarray(np.dstack([np.clip(rgb, 0, 255), a]).astype(np.uint8), "RGBA")


def _light(k, colour=(255, 255, 255)):
    """Light to be added: {k} (0 to 1) of {colour} on black."""
    return _img(np.clip(k, 0, 1)[..., None] * np.array(colour, float))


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


def ray():
    """A ray of light: bright at its root (left), drawn out to nothing, soft across."""
    x, y = _grid(256, 32)
    t = (x + 1) / 2
    width = .55 * (1 - t) ** .6 + .04
    k = np.exp(-(y / width) ** 2 * 3) * (1 - t) ** 1.8 * np.clip(t / .02, 0, 1)
    k += np.exp(-(y / (width * .22)) ** 2) * (1 - t) ** 2.6 * .6
    return _light(k * np.clip((1 - np.abs(y)) / .3, 0, 1), (225, 236, 255))


def flare():
    """A star of light: a hot heart, four long points, a faint ring."""
    x, y = _grid(128, 128)
    r = np.hypot(x, y)
    k = np.exp(-r * r * 60) + .45 * np.exp(-r * 7)
    for a, b in ((x, y), (y, x)):
        k += .8 * np.exp(-np.abs(a) * 46) * np.exp(-np.abs(b) * 4.2)
    k += .1 * np.exp(-((r - .52) / .03) ** 2)
    return _light(k * np.clip((1 - r) / .3, 0, 1), (232, 240, 255))


def corona(size=512):
    """The corona of an eclipsed sun: a thin blinding ring, streamers of all lengths thrown out from it, loops of fire at
    its edge. The black disc before it is drawn by the game (its radius: .36 of the half width)."""
    x, y = _grid(size, size)
    r = np.hypot(x, y)
    a = np.arctan2(y, x)
    ro = .36
    rng = np.random.default_rng(901)
    # How far the streamers reach, by angle: a few long ones, many short
    reach = np.zeros_like(a)
    for f, amp in ((2, .30), (3, .2), (5, .16), (9, .12), (17, .1), (31, .08), (57, .06)):
        reach += amp * np.cos(f * a + rng.random() * 6.28)
    reach = .16 + .16 * np.clip(.5 + reach, 0, 1.6)
    out = np.clip(r - ro, 0, None)
    fine = np.zeros_like(a)
    for f in (41, 73, 117, 171):
        fine += np.cos(f * a + rng.random() * 6.28 + 5 * r)
    k = np.exp(-out / reach * 1.7) * (.62 + .1 * fine) * .8
    k += np.exp(-out / .022) * 1.2
    k = np.where(r < ro, np.exp(-(ro - r) / .008) * 1.2, k)
    # Loops of rose fire standing on its edge
    fire = np.zeros_like(r)
    for i in range(7):
        ang, w, h = rng.random() * 6.28, .035 + .03 * rng.random(), .03 + .04 * rng.random()
        px = (x * math.cos(ang) + y * math.sin(ang)) - ro
        py = -x * math.sin(ang) + y * math.cos(ang)
        d = np.abs(np.hypot(px / h, py / w) - 1)
        fire = np.maximum(fire, np.exp(-(d / .22) ** 2) * (px > -.01))
    k *= np.clip((1 - r) / .25, 0, 1)
    cool = np.clip(out / .5, 0, 1)
    rgb = k[..., None] * (np.array((255, 250, 244)) * (1 - cool[..., None]) + np.array((150, 178, 255)) * cool[..., None])
    rgb += fire[..., None] * np.array((255, 96, 120)) * .8
    return _img(rgb)


def stream(w=64, h=256):
    """The threads of a river of light, tiling along it (V): many fine lines of their own brightness, knots of light."""
    rng = np.random.default_rng(902)
    x = (np.arange(w) + .5) / w * 2 - 1
    k = np.zeros((h, w))
    v = np.arange(h) / h * 2 * math.pi
    for _ in range(26):
        c, amp, f, ph = rng.normal(0, .36), rng.random() * .06, rng.integers(1, 3), rng.random() * 6.28
        width, bright = .012 + .03 * rng.random() ** 2, .25 + .75 * rng.random() ** 2
        centre = c + amp * np.sin(f * v + ph)
        beat = .55 + .45 * np.sin(rng.integers(1, 4) * v + rng.random() * 6.28)
        k += np.exp(-((x[None, :] - centre[:, None]) / width) ** 2) * bright * beat[:, None]
    k *= np.clip((1 - np.abs(x)) / .35, 0, 1)[None, :]
    return _light(k)


def bubble(size=256):
    """A bubble seen from the front: a bright thin rim, a wide faint one, two highlights, threads of light inside it."""
    x, y = _grid(size, size)
    r = np.hypot(x, y)
    a = np.arctan2(y, x)
    rim = np.exp(-((r - .9) / .022) ** 2) * (.75 + .25 * np.sin(a * 2 + 1))
    wide = np.clip((r - .35) / .55, 0, 1) ** 4 * (r < .9) * .5
    out = np.exp(-np.clip(r - .9, 0, None) / .02) * (r >= .9) * .5
    hi = np.exp(-(((x + .42) / .2) ** 2 + ((y + .58) / .07) ** 2 + (x * y * 1.2 - .3) ** 2)) * .9
    lo = np.exp(-((r - .8) / .03) ** 2) * np.clip(np.cos(a - .9), 0, 1) ** 6 * .8
    scratch = np.clip((_ridged(size, 4, 903, 4) - .93) / .06, 0, 1) * np.clip((r - .55) / .3, 0, 1) * (r < .9) * .5
    return _light(rim + wide + out + hi + lo + scratch, (214, 232, 255))


def veil(w=512, h=288):
    """What is seen at the edge of sight with the void's eyes: darkness creeping in, ragged, stars in it."""
    x, y = _grid(w, h)
    n = np.asarray(Image.fromarray((_tile_noise(256, 4, 906, 5) * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC), float) / 255
    d = np.hypot(x * .92, y * .98) + (n - .5) * .55
    a = np.clip((d - .78) / .5, 0, 1) ** 1.4
    rgb = np.full((h, w, 3), 1.0) * np.array((4, 6, 16)) + (np.clip(n - .5, 0, 1) * 60)[..., None] * np.array((.5, .6, 1.3))
    img = _img(rgb, a * 245).copy()
    rng = np.random.default_rng(907)
    px = img.load()
    for _ in range(620):
        sx, sy = int(rng.random() * w), int(rng.random() * h)
        k = a[sy, sx]
        if k > .25:
            b = (.3 + .7 * rng.random() ** 3)
            px[sx, sy] = tuple(int(c * b) for c in STAR) + (int(min(1, k * 1.3) * 255),)
    return img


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

def _sky(img, S, seed, n=46, dark=None):
    """Stars over the icon (only where {dark}, a mask, is lit)."""
    rng = np.random.default_rng(seed)
    px = img.load()
    for _ in range(n):
        x, y = int(rng.random() * S), int(rng.random() * S)
        if dark is not None and dark.getpixel((x, y)) < 128:
            continue
        k = .35 + .65 * rng.random()
        r, gg, b, a = px[x, y]
        px[x, y] = tuple(int(c + (s - c) * k) for c, s in zip((r, gg, b), STAR)) + (a,)


def _body(img, S, shape, rim=(150, 184, 255), seed=1, stars=60):
    """A black shape edged in cold light, stars in it: {shape}(draw) draws it white on black."""
    m = Image.new("L", (S, S), 0)
    shape(ImageDraw.Draw(m))
    soft = np.asarray(m.filter(ImageFilter.GaussianBlur(S / 24)), float) / 255
    hard = np.asarray(m, float) / 255
    base = np.asarray(img, float)
    glow = np.clip(soft * (1 - hard) * 1.7, 0, 1)[..., None]
    base[..., :3] = np.clip(base[..., :3] + glow * np.array(rim, float), 0, 255)
    inner = np.clip(hard - np.asarray(m.filter(ImageFilter.MinFilter(3)), float) / 255, 0, 1)[..., None]
    base[..., :3] = base[..., :3] * (1 - hard[..., None]) + np.array((4, 5, 12)) * hard[..., None]
    base[..., :3] = base[..., :3] * (1 - inner * .8) + np.array(rim, float) * inner * .8
    base[..., 3] = np.maximum(base[..., 3], hard * 255)
    img.paste(Image.fromarray(base.astype(np.uint8), "RGBA"))
    _sky(img, S, seed, stars, m)


def _eyes(img, d, S, cx, cy, gap, w, h):
    for s in (-1, 1):
        x = cx + s * gap
        g.glow_spot(img, x * S, cy * S, w * 2.4 * S, STAR, 1.1)
        d.polygon([((x - w) * S, (cy + s * .01) * S), (x * S, (cy - h) * S), ((x + w) * S, (cy - s * .01) * S), (x * S, (cy + h) * S)], fill=(255, 255, 255, 255))


def ascension_icon():
    def draw(d, img, S):
        # Head and shoulders, close: at sixteen pixels a whole figure is a smudge
        g.glow_spot(img, .5 * S, .42 * S, .7 * S, (120, 150, 240), 1.1)
        def bust(q):
            q.ellipse((.26 * S, .14 * S, .74 * S, .76 * S), fill=255)
            for i in range(11):
                a = math.pi * (1.02 + .96 * i / 10)
                x, y = .5 + math.cos(a) * .22, .4 + math.sin(a) * .26
                q.line([(x * S, y * S), ((x + math.cos(a) * .12) * S, (y + math.sin(a) * .1) * S), ((x + math.cos(a) * .17 + .06) * S, (y + math.sin(a) * .08) * S)],
                       fill=255, width=int(.06 * S))
            q.polygon([(0, S), (.06 * S, .84 * S), (.36 * S, .74 * S), (.64 * S, .74 * S), (.94 * S, .84 * S), (S, S)], fill=255)
        _body(img, S, bust, seed=11, stars=36)
        _eyes(img, d, S, .5, .47, .115, .095, .05)
    return ck.icon(draw, (40, 48, 92), NIGHT)


def erasure_icon():
    def draw(d, img, S):
        d.rectangle((0, .6 * S, S, S), fill=ck.a((150, 156, 176)))
        g.glow_spot(img, .3 * S, .62 * S, .5 * S, STAR, .5)
        # A shadow burned on the ground, and no one to cast it
        def shape(q):
            q.ellipse((.62 * S, .7 * S, .9 * S, .84 * S), fill=255)
            q.polygon([(.16 * S, .9 * S), (.36 * S, .8 * S), (.7 * S, .72 * S), (.76 * S, .84 * S), (.4 * S, .92 * S), (.2 * S, .98 * S)], fill=255)
            q.line([(.5 * S, .8 * S), (.56 * S, .66 * S)], fill=255, width=int(.05 * S))
        _body(img, S, shape, rim=(60, 70, 110), seed=12, stars=24)
        d.line([(.28 * S, 0), (.28 * S, .9 * S)], fill=ck.a(STAR), width=max(2, int(.05 * S)))
        g.glow_spot(img, .28 * S, .85 * S, .24 * S, STAR, 1.2)
    return ck.icon(draw, BG, NIGHT)


def orb_icon():
    def draw(d, img, S):
        def hand(q):
            q.polygon([(.1 * S, S), (.2 * S, .78 * S), (.42 * S, .72 * S), (.66 * S, .74 * S), (.82 * S, .84 * S), (.86 * S, S)], fill=255)
            for x0, x1, y1 in ((.24, .08, .56), (.42, .36, .6), (.6, .62, .6), (.74, .9, .62)):
                q.line([(x0 * S, .82 * S), (x1 * S, y1 * S)], fill=255, width=int(.1 * S))
        _body(img, S, hand, seed=13, stars=40)
        d.ellipse((.24 * S, .04 * S, .76 * S, .56 * S), fill=ck.a((8, 14, 26)), outline=ck.a(STAR), width=max(2, int(.03 * S)))
        g.glow_spot(img, .5 * S, .3 * S, .36 * S, BLUE, .35)
        for y, r, c in ((.13, .03, (120, 230, 180)), (.23, .045, (90, 200, 170)), (.34, .055, (150, 170, 255)), (.46, .035, (220, 220, 230))):
            d.ellipse(((.5 - r) * S, (y - r) * S, (.5 + r) * S, (y + r) * S), fill=ck.a(c))
        d.arc((.3 * S, .09 * S, .56 * S, .34 * S), 190, 260, fill=(255, 255, 255, 255), width=max(2, int(.03 * S)))
    return ck.icon(draw, BG, NIGHT)


def river_icon():
    def draw(d, img, S):
        _sky(img, S, 14, 50)
        for i in range(17):
            t = (i - 8) / 8
            c = g.lerp((255, 226, 200), (240, 120, 190) if t < 0 else (110, 130, 255), min(1, abs(t) * 1.4))
            o = t * .17
            pts = [((x / 12), .1 + .8 * x / 12 + o * (.35 + .9 * abs(x / 12 - .42)) + .015 * math.sin(x + i)) for x in range(13)]
            d.line([(x * S, y * S) for x, y in pts], fill=ck.a(c), width=max(1, int((.05 - .03 * abs(t)) * S)))
        g.glow_spot(img, .46 * S, .47 * S, .34 * S, (255, 200, 210), .8)
        def hand(q):
            q.line([(1.0 * S, .12 * S), (.62 * S, .38 * S)], fill=255, width=int(.17 * S))
            for x, y in ((.34, .5), (.42, .62), (.54, .68), (.66, .66)):
                q.line([(.6 * S, .4 * S), (x * S, y * S)], fill=255, width=int(.075 * S))
        _body(img, S, hand, seed=15, stars=26)
    return ck.icon(draw, BG, NIGHT)


def eclipse_icon():
    def draw(d, img, S):
        c = corona(160).resize((S, S), Image.LANCZOS)
        base, add = np.asarray(img, float), np.asarray(c, float)
        base[..., :3] = np.clip(base[..., :3] + add[..., :3], 0, 255)
        img.paste(Image.fromarray(base.astype(np.uint8), "RGBA"))
        d.ellipse((.325 * S, .325 * S, .675 * S, .675 * S), fill=(0, 0, 4, 255))
        def land(q):
            q.polygon([(0, .86 * S), (.3 * S, .8 * S), (.7 * S, .84 * S), (S, .78 * S), (S, S), (0, S)], fill=255)
        _body(img, S, land, seed=16, stars=18)
        g.glow_spot(img, .62 * S, .36 * S, .14 * S, (255, 255, 255), 1.4)
    return ck.icon(draw, (30, 30, 62), NIGHT)


ICONS = (("umbral_ascension", ascension_icon), ("erasure", erasure_icon), ("world_in_hand", orb_icon), ("river_of_stars", river_icon),
         ("total_eclipse", eclipse_icon))


def effect_icons():
    """The effects' icons, 18 by 18: the void's body, held by the void, rootbound, the chained soul."""
    def ascended(d, img, S):
        d.ellipse((20, 4, 52, 40), fill=(8, 10, 24, 255), outline=(150, 184, 255, 255), width=3)
        d.polygon([(10, 70), (22, 38), (50, 38), (62, 70)], fill=(8, 10, 24, 255), outline=(150, 184, 255, 255))
        for x in (29, 43):
            d.polygon([(x - 6, 23), (x, 19), (x + 6, 23), (x, 27)], fill=(255, 255, 255, 255))
    def held(d, img, S):
        d.ellipse((6, 6, 66, 66), fill=(12, 16, 40, 200), outline=(210, 226, 255, 255), width=5)
        d.ellipse((30, 22, 42, 34), fill=(236, 242, 255, 255))
        d.polygon([(27, 54), (31, 35), (41, 35), (45, 54)], fill=(236, 242, 255, 255))
        d.arc((14, 14, 46, 46), 190, 250, fill=(255, 255, 255, 255), width=4)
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
    for name, fn in (("umbral_form", ascended), ("void_held", held), ("rootbound", rooted), ("chained_soul", chained)):
        img = Image.new("RGBA", (72, 72), (0, 0, 0, 0))
        fn(ImageDraw.Draw(img), img, 72)
        out[name] = img.resize((18, 18), Image.LANCZOS)
    return out


def _cover(d, img, W, H):
    # A black sun and its corona over a field of stars
    rng = np.random.default_rng(931)
    for _ in range(90):
        x, y, k = int(rng.random() * W), int(rng.random() * H), rng.random()
        d.point((x, y), fill=tuple(int(c * (.35 + .65 * k)) for c in STAR) + (255,))
    cx, cy = W / 2, H / 2
    for i in range(40):
        a = i / 40 * 2 * math.pi
        r1 = 15 + 9 * rng.random()
        d.line((cx + math.cos(a) * 12, cy + math.sin(a) * 12, cx + math.cos(a) * r1, cy + math.sin(a) * r1), fill=(150, 176, 255, 255))
    d.ellipse((cx - 13, cy - 13, cx + 13, cy + 13), fill=(250, 250, 255, 255))
    d.ellipse((cx - 11, cy - 11, cx + 11, cy + 11), fill=(2, 2, 6, 255))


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


def _choir(t, notes, seed, breath=.35):
    """Voices with no words: each note a few detuned voices, hollow vowels, a breath."""
    rng = np.random.default_rng(seed)
    out = np.zeros_like(t)
    for f in notes:
        for _ in range(4):
            drift = f * (1 + rng.normal(0, .004)) * (1 + .004 * np.sin(2 * np.pi * (4 + rng.random()) * t + rng.random() * 6))
            ph = 2 * np.pi * np.cumsum(drift) / RATE
            for h, amp in ((1, 1), (2, .55), (3, .32), (4, .12), (5, .08)):
                out += amp * np.sin(h * ph + rng.random() * 6)
    air = _band(rng.standard_normal(len(t)), 300, 1100) * breath * len(notes)
    return out / (4 * len(notes)) + air * .3


def sound_rise():
    """3.4 s: a body giving way to the void: a breath drawn in, swelling, then a deep open chord."""
    t = _t(3.4)
    draw = _band(_noise(3.4, 941), 200, 3200) * np.clip(t / 1.0, 0, 1) ** 3 * (t < 1.02)
    after = np.clip((t - 1.0) / .06, 0, 1) * np.exp(-np.clip(t - 1.0, 0, None) / 1.0)
    sub = np.sin(2 * np.pi * np.cumsum(34 + 50 * np.exp(-np.clip(t - 1, 0, None) / .16)) / RATE) * after * 1.7
    return _done(_hall(draw * .55 + sub + _choir(t, (110, 164.8, 220, 233.1), 942) * after * 1.1, 2.2, 943, .4, 2600))


def sound_erase():
    """1.9 s: someone there, then not: a sharp intake that stops dead, a dull blow, dust settling."""
    t = _t(1.9)
    suck = _band(_noise(1.9, 944), 500, 6500) * np.clip(t / .36, 0, 1) ** 4 * (t < .37)
    ring = np.sin(2 * np.pi * np.cumsum(900 + 2600 * np.clip(t / .36, 0, 1) ** 3) / RATE) * np.clip(t / .36, 0, 1) ** 5 * (t < .37) * .3
    hit = np.clip(t - .37, 0, None)
    thud = np.sin(2 * np.pi * np.cumsum(40 + 95 * np.exp(-hit / .035)) / RATE) * np.exp(-hit / .2) * (t >= .37) * 1.6
    dust = _band(_noise(1.9, 945), 1500, 7000) * np.exp(-hit / .4) * (t >= .37) * .12
    return _done(_hall(suck + ring + thud + dust, 1.1, 946, .25, 3000))


def sound_orb():
    """1.8 s: a bubble of glass closing on a world: a rising ring, a clear chime, a shimmer."""
    t = _t(1.8)
    m = np.zeros_like(t)
    for k, (f, at) in enumerate(((523.3, 0), (784, .09), (1174.7, .18), (1568, .27), (2349, .34))):
        s = np.clip(t - at, 0, None)
        for p, a in ((1, 1), (2.76, .4), (5.4, .16)):
            m += np.sin(2 * np.pi * f * p * s) * np.exp(-s / (.5 / p)) * (t >= at) * a * (.9 - .12 * k)
    whoosh = _band(_noise(1.8, 947), 700, 3000) * np.exp(-((t - .22) / .12) ** 2) * .6
    return _done(_hall(m + whoosh, 1.5, 948, .4, 7000), .8)


def sound_river():
    """2.6 s: a torrent of light: rushing water made of glass, thick with harmonics (played again and again, overlapped)."""
    t = _t(2.6)
    flow = _band(_noise(2.6, 949), 350, 2400) * (.7 + .3 * np.sin(2 * np.pi * 7 * t + 2 * np.sin(2 * np.pi * 1.7 * t)))
    rng = np.random.default_rng(950)
    glass_ = np.zeros_like(t)
    for _ in range(60):
        f, at = rng.choice((880, 1108.7, 1318.5, 1760, 2217, 2637)) * rng.choice((1, 1, 2)), rng.random() * 2.3
        s = np.clip(t - at, 0, None)
        glass_ += np.sin(2 * np.pi * f * s) * np.exp(-s / .07) * (t >= at) * rng.random() * .3
    low = sum(np.sin(2 * np.pi * f * t + i) for i, f in enumerate((110, 164.8, 220.9))) * .3
    e = np.clip(t / .35, 0, 1) * np.clip((2.6 - t) / .7, 0, 1)
    return _done((flow * .8 + glass_ + low) * e, .75)


def sound_eclipse():
    """7 s: the sun going out: a great low horn, a choir opening over it, the ground answering."""
    t = _t(7.0)
    horn = np.zeros_like(t)
    fc = 130 + 1500 * np.exp(-t / .9) * (1 - np.exp(-t / .12))
    for f in (36.7, 55.0, 73.4, 77.8):
        for h in range(1, 40):
            if f * h > 9000:
                break
            horn += np.sin(2 * np.pi * f * h * t + h * 1.3) / h / np.sqrt(1 + (f * h / fc) ** 4)
    e = np.clip(t / .12, 0, 1) * np.exp(-t / 3.2)
    voices = _choir(t, (146.8, 174.6, 220, 277.2), 951) * np.clip((t - .6) / 1.8, 0, 1) * np.clip((7 - t) / 3, 0, 1)
    rumble = _low(np.cumsum(_noise(7.0, 952)) * .02, 90) * np.clip((7 - t) / 4, 0, 1)
    rumble = _high(rumble, 18) / (np.abs(rumble).max() + 1e-9)
    return _done(_hall(np.tanh(horn * 1.3) * e * 1.2 + voices * 1.3 + rumble * .6, 3.0, 953, .4, 2400), .95, .4)


SOUNDS = {"void.rise": sound_rise, "void.erase": sound_erase, "void.orb": sound_orb, "void.river": sound_river, "void.eclipse": sound_eclipse}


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


def main():
    g.save(Image.new("RGBA", (8, 8), (255, 255, 255, 255)), DIR + "white.png")
    for name, fn in (("eye", eye), ("ray", ray), ("flare", flare), ("corona", corona), ("stream", stream), ("bubble", bubble), ("glass", glass),
                     ("leaf", leaf), ("moss", moss), ("bark", bark), ("crystal", crystal), ("iron", iron)):
        g.save(fn(), DIR + name + ".png")
    g.save(veil(), "textures/gui/umbra_veil.png")
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    for name, img in effect_icons().items():
        g.save(img, f"textures/mob_effect/{name}.png")
    hide = [(4, 4, 12), (10, 12, 26), (18, 22, 44), (30, 36, 66)]
    tex = ck.codex_texture(hide, (214, 222, 240), (92, 102, 134), (240, 246, 255), _cover, 9310)
    ck.write_book("eclipse_codex", ck.codex_icon((6, 7, 18), (16, 20, 42), (34, 42, 78), (214, 222, 240), (92, 102, 134), (255, 255, 255)), tex)
    ck.write_ring("umbra", ck.ring((8, 8, 20), (92, 102, 134), (214, 222, 240), (60, 66, 92), (20, 22, 50), (240, 246, 255)))
    flask_models()
    write_sounds()


if __name__ == "__main__":
    main()
