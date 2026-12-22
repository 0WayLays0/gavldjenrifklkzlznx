#!/usr/bin/env python3
"""Void Magic's art and sounds (the school of the Eclipse): the small white eyes in its dark, the potions' glass, bark,
moss, leaves, crystal and iron, the five spell icons, the effects' icons, the smoke at the edge of sight, the Codex of the
Eclipse, its affinity ring, and six sounds made here from noise and sines. The darkness itself, and its smoke, are not
textures but shaders (shaders/core/umbra_dark, umbra_smoke; void_body: what the Chained Phylactery holds).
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


ICONS = (("black_rift", rift_icon), ("erasure", erasure_icon), ("world_in_hand", orb_icon), ("devouring_tendrils", tendrils_icon),
         ("total_eclipse", eclipse_icon))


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


SOUNDS = {"void.rift": sound_rift, "void.erase": sound_erase, "void.orb": sound_orb, "void.tendrils": sound_tendrils, "void.eclipse": sound_eclipse,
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
    write_sounds()


if __name__ == "__main__":
    main()
