#!/usr/bin/env python3
"""The Appropriation of the Nexus (a spell of the Other school that plays a film): its hall's stone, the marks on whoever plays it, its signs, its icon; and its soundtrack, sixty seconds
composed here from plain waves, cut on the instants of client/render/nexus/Film.java. Original work.

Called by gen_assets.py (run that one).
"""
import json
import math
import os
import subprocess
import tempfile
import wave

import numpy as np
from PIL import Image, ImageDraw

import gen_assets as g
from frost_assets import crack_texture, facet_texture

D = "textures/entity/nexus/"


# ---------------------------------------------------------------- pictures

def _tile_noise(S, cells, seed):
    """Smooth noise that repeats, -1 to 1."""
    rnd = np.random.default_rng(seed)
    grid = rnd.uniform(-1, 1, (cells, cells))
    y, x = np.mgrid[0:S, 0:S] / S * cells
    i, j = np.floor(y).astype(int), np.floor(x).astype(int)
    fy, fx = y - i, x - j
    fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
    at = lambda a, b: grid[a % cells, b % cells]
    return (at(i, j) * (1 - fx) + at(i, j + 1) * fx) * (1 - fy) + (at(i + 1, j) * (1 - fx) + at(i + 1, j + 1) * fx) * fy


def _flat(k, stops):
    k = np.clip((np.asarray(k) * len(stops)).astype(int), 0, len(stops) - 1)
    return np.asarray(stops, np.float64)[k]


def _rgba(rgb, a=None):
    a = np.full(rgb.shape[:2], 255) if a is None else a
    return Image.fromarray(np.dstack([np.clip(rgb, 0, 255), np.clip(a, 0, 255)]).astype(np.uint8), "RGBA")


def marble_texture():
    """64 x 64 (four blocks): black marble, violet in its depth, pale veins and a fleck of gold here and there. Repeats."""
    S = 64
    rnd = np.random.default_rng(701)
    n = _tile_noise(S, 4, 702) * .6 + _tile_noise(S, 9, 703) * .3 + _tile_noise(S, 20, 704) * .2
    img = _flat(.5 + .45 * n + rnd.uniform(-.05, .05, (S, S)), [(62, 57, 78), (74, 68, 92), (86, 80, 106), (100, 92, 122)])
    warp = _tile_noise(S, 5, 705) * 9
    y, x = np.mgrid[0:S, 0:S]
    for k, (a, b, w, c) in enumerate(((1, 2, .035, (176, 164, 206)), (2, -1, .022, (146, 134, 178)), (-1, 1, .02, (196, 186, 220)))):
        v = np.abs(np.sin(((x * a + y * b) / S + (warp + _tile_noise(S, 11, 710 + k) * 3) / S * 1.6) * math.pi))
        img[v < w * 2.4] = np.asarray(c) * .62 + 24
        img[v < w] = c
    for _ in range(9):
        img[int(rnd.integers(0, S)), int(rnd.integers(0, S))] = (208, 172, 104)
    return _rgba(img)


def stone_texture():
    """64 x 64: the grey-violet stone of pillars and walls, cut in flutes, worn. Repeats."""
    S = 64
    rnd = np.random.default_rng(721)
    y, x = np.mgrid[0:S, 0:S]
    flute = np.asarray([.78, .92, 1.06, 1.14, 1.10, .98, .84, .66])[x % 8]
    n = _tile_noise(S, 8, 722) * .5 + _tile_noise(S, 21, 723) * .4 + rnd.uniform(-.3, .3, (S, S)) * .4
    img = _flat(.5 + .4 * n, [(96, 89, 112), (108, 100, 126), (120, 112, 138), (132, 124, 150)]) * flute[..., None]
    img[(_tile_noise(S, 13, 724) > .72)] *= .72
    return _rgba(img)


def trim_texture():
    """16 x 16: a band of old gold gone dark, a chain of eyes engraved in it. Repeats."""
    rows = ["HHHHHHHHHHHHHHHH", "llllllllllllllll", "dddddddddddddddd", "mmmmmmmmmmmmmmmm", "mmmmmddddddmmmmm", "mmmddllllllddmmm", "mmdllhvvvvhlldmm", "mdllhvVwwVvhlldm", "mdllhvVwwVvhlldm",
            "mmdllhvvvvhlldmm", "mmmddllllllddmmm", "mmmmmddddddmmmmm", "mmmmmmmmmmmmmmmm", "llllllllllllllll", "dddddddddddddddd", "DDDDDDDDDDDDDDDD"]
    tone = {"H": (226, 204, 158), "h": (214, 188, 140), "l": (182, 154, 108), "m": (142, 118, 84), "d": (92, 74, 56), "D": (58, 46, 40), "v": (74, 52, 112), "V": (132, 92, 200), "w": (226, 208, 255)}
    img = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            img.putpixel((x, y), tone[c] + (255,))
    return img


def iron_texture():
    """16 x 16: black iron, its edges rubbed bright. Repeats."""
    rnd = np.random.default_rng(731)
    img = _flat(.5 + .4 * _tile_noise(16, 5, 732) + rnd.uniform(-.2, .2, (16, 16)), [(50, 46, 62), (64, 59, 78), (80, 74, 96)])
    img[:, 0] = (158, 150, 186)
    img[:, 1] = (112, 104, 134)
    img[rnd.random((16, 16)) < .04] = (150, 140, 176)
    return _rgba(img)


def rune_texture():
    """128 x 16: eight signs of one hand, white on nothing: hooks, eyes, forks and moons round an upright."""
    img = Image.new("RGBA", (128 * 4, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    W = (255, 255, 255, 255)

    def sign(k, strokes):
        for s in strokes:
            if s[0] == "l":
                d.line([((k * 16 + x) * 4, y * 4) for x, y in s[1]], fill=W, width=6, joint="curve")
            elif s[0] == "a":
                (x, y, r), a, b = s[1], s[2], s[3]
                d.arc(((k * 16 + x - r) * 4, (y - r) * 4, (k * 16 + x + r) * 4, (y + r) * 4), a, b, fill=W, width=6)
            else:
                x, y, r = s[1]
                d.ellipse(((k * 16 + x - r) * 4, (y - r) * 4, (k * 16 + x + r) * 4, (y + r) * 4), fill=W)
    sign(0, [("l", [(8, 1.5), (8, 14.5)]), ("a", (8, 6, 3.6), 180, 360), ("l", [(4.4, 6), (4.4, 9)]), ("l", [(11.6, 6), (11.6, 9)])])
    sign(1, [("a", (8, 8, 5.4), 0, 360), ("d", (8, 8, 1.6)), ("l", [(8, 1), (8, 3)]), ("l", [(8, 13), (8, 15)])])
    sign(2, [("l", [(3.5, 2), (8, 8), (3.5, 14)]), ("l", [(8, 8), (13, 8)]), ("l", [(13, 5), (13, 11)])])
    sign(3, [("a", (9, 8, 5.2), 70, 290), ("l", [(9, 5), (13.4, 8), (9, 11)]), ("d", (4.4, 2.6, .9))])
    sign(4, [("l", [(8, 1.5), (13, 8), (8, 14.5), (3, 8), (8, 1.5)]), ("l", [(8, 5.4), (8, 10.6)])])
    sign(5, [("l", [(4, 2), (4, 14)]), ("l", [(4, 4), (12, 4), (9, 8), (12, 12), (4, 12)])])
    sign(6, [("l", [(8, 6), (8, 14.5)]), ("l", [(3.5, 1.8), (8, 6), (12.5, 1.8)]), ("l", [(5, 11), (11, 11)])])
    sign(7, [("a", (8, 5.4, 3.6), 0, 360), ("l", [(8, 9), (4, 14.4)]), ("l", [(8, 9), (12, 14.4)]), ("d", (8, 5.4, 1.1))])
    small = np.asarray(img.resize((128, 16), Image.BOX)).astype(np.float64)
    a = small[..., 3]
    out = np.zeros_like(small)
    out[a > 70] = (150, 150, 150, 255)
    out[a > 130] = (255, 255, 255, 255)
    return Image.fromarray(out.astype(np.uint8), "RGBA")


def ink_texture():
    """48 x 48: a puff of smoke in flat steps of see-through, white (its colour is given in game)."""
    S = 48
    rnd = np.random.default_rng(741)
    y, x = (np.mgrid[0:S, 0:S] + .5 - S / 2) / (S / 2)
    k = np.zeros((S, S))
    for _ in range(16):
        a, r, w = rnd.uniform(0, math.tau), rnd.uniform(0, .36), rnd.uniform(.30, .56)
        k = np.maximum(k, 1 - np.hypot(x - math.cos(a) * r, y - math.sin(a) * r) / w)
    k = np.clip(k * 1.5, 0, 1) * np.clip((1 - np.hypot(x, y)) * 4, 0, 1)
    k = np.floor(k * 6) / 6
    return _rgba(np.full((S, S, 3), 255.0), k * 255)


def glow_texture():
    """128 x 128: light round a point, black where there is none (it is added)."""
    S = 128
    y, x = (np.mgrid[0:S, 0:S] + .5 - S / 2) / (S / 2)
    k = np.clip(1 - np.hypot(x, y), 0, 1) ** 2.4
    return _rgba(np.repeat((k * 255)[..., None], 3, 2))


def halo_texture():
    """128 x 128: the ring of light round a black sun: sharp within, frayed without (it is added)."""
    S = 128
    y, x = (np.mgrid[0:S, 0:S] + .5 - S / 2) / (S / 2)
    r, a = np.hypot(x, y), np.arctan2(y, x)
    fray = .5 + .25 * np.sin(a * 7 + 1) + .15 * np.sin(a * 17 + 2) + .10 * np.sin(a * 31)
    k = np.where(r < .60, np.clip((r - .575) / .025, 0, 1), np.exp(-(r - .60) / (.035 + .075 * fray))) * np.clip((1 - r) * 8, 0, 1)
    return _rgba(np.repeat((np.clip(k, 0, 1) * 255)[..., None], 3, 2))


def marks_texture(broken):
    """64 x 64, laid out as a skin (both its layers): the marks of whoever takes the Nexus: a star at the heart, lines from it down the arms, up the neck to one eye, down the legs. {@code broken}: in
    pieces, cracks between them."""
    k = np.zeros((64, 64))

    def put(u, v, pts, f=1.0):
        for x, y in pts:
            k[v + y, u + x] = max(k[v + y, u + x], f)

    star = [(3, 3), (4, 3), (3, 4), (4, 4), (2, 2), (5, 2), (2, 5), (5, 5), (3, 1), (4, 1), (1, 3), (6, 3), (3, 6), (4, 6), (3, 7), (4, 8), (3, 9), (4, 10), (0, 2), (7, 2), (3, 0), (1, 7), (6, 7), (2, 6), (5, 6), (0, 8), (7, 8)]
    back = [(3, 0), (4, 0), (3, 1), (4, 2), (3, 3), (4, 4), (3, 5), (4, 6), (3, 7), (4, 8), (1, 2), (2, 1), (6, 2), (5, 1), (0, 3), (7, 3), (1, 6), (2, 5), (6, 6), (5, 5), (0, 7), (7, 7)]
    for dv in (0, 16):
        put(20, 20 + dv, star)
        put(32, 20 + dv, back)
        put(16, 20 + dv, [(0, 3), (1, 4), (2, 4), (3, 3), (1, 9), (2, 8)], .8)
        put(28, 20 + dv, [(0, 3), (1, 4), (2, 4), (3, 3), (1, 8), (2, 9)], .8)
    # A line that winds down each arm, crossed by thorns: sides in a row, sixteen wide
    arm = [(x, 1 + (x * 5 + 3) // 8) for x in range(16)] + [(x, 5 + x // 5) for x in range(16)] + [(2, 9), (3, 9), (6, 10), (7, 10), (10, 9), (11, 9), (14, 10), (15, 10), (5, 3), (5, 2), (12, 5), (12, 4), (9, 11), (1, 11), (13, 11), (5, 11)]
    for u, v in ((40, 20), (40, 36), (32, 52), (48, 52)):
        put(u, v, [(x, y) for x, y in arm if y < 12])
    leg = [(x, 2 + x // 4) for x in range(16)] + [(5, 5), (5, 6), (6, 7), (6, 8), (5, 9), (13, 6), (13, 7), (12, 8), (12, 9)]
    for u, v in ((0, 20), (0, 36), (16, 52), (0, 52)):
        put(u, v, leg, .9)
    # Up the neck, over one cheek to the eye
    for u in (8, 40):
        put(u, 8, [(6, 7), (6, 6), (7, 5), (6, 4), (6, 3), (7, 3), (5, 6), (7, 1), (6, 0)])
    for u in (16, 48):
        put(u, 8, [(0, 5), (1, 6), (2, 6), (3, 7), (1, 3), (0, 2)], .8)
    if broken:
        rnd = np.random.default_rng(751)
        gaps = rnd.random((64, 64)) < .24
        k = np.where(gaps, 0, k)
        # What was one line runs out of it
        more = np.zeros_like(k)
        for y, x in zip(*np.nonzero(k > .7)):
            if rnd.random() < .42:
                yy, xx = y + int(rnd.integers(-1, 2)), x + int(rnd.integers(-1, 2))
                if 0 <= yy < 64 and 0 <= xx < 64 and (yy // 16, xx // 8) == (y // 16, x // 8):
                    more[yy, xx] = .85
        k = np.maximum(k, more)
    return _rgba(np.repeat((k * 255)[..., None], 3, 2), np.where(k > 0, 255, 0))


def icon():
    """A hand held out to a cracked crystal, a black sun behind it."""
    S = 32 * 8
    img = Image.new("RGBA", (S, S), (10, 6, 20, 255))
    d = ImageDraw.Draw(img)
    u = S / 32
    for r, c in ((15, (26, 12, 52)), (12.6, (54, 22, 104)), (11.2, (164, 98, 255)), (10.5, (236, 218, 255)), (9.9, (4, 2, 8))):
        d.ellipse((S / 2 - r * u, 13 * u - r * u, S / 2 + r * u, 13 * u + r * u), fill=c + (255,))
    p = lambda pts: [(x * u, y * u) for x, y in pts]
    for pts, c in (([(16, 1.5), (11.6, 8), (16, 9.4)], (222, 208, 255)), ([(16, 1.5), (20.4, 8), (16, 9.4)], (150, 104, 232)), ([(11.6, 8), (16, 9.4), (16, 22), (11.6, 17)], (172, 134, 246)),
                   ([(20.4, 8), (16, 9.4), (16, 22), (20.4, 17)], (92, 48, 176)), ([(11.6, 17), (16, 18.6), (16, 23.4)], (122, 82, 214)), ([(20.4, 17), (16, 18.6), (16, 23.4)], (62, 28, 128))):
        d.polygon(p(pts), fill=c + (255,))
    d.line(p([(13, 7), (15.2, 10.6), (14, 13), (17, 15.4), (15.6, 20)]), fill=(255, 255, 255, 255), width=int(.7 * u))
    d.line(p([(15.2, 10.6), (18.6, 9.2)]), fill=(255, 255, 255, 255), width=int(.6 * u))
    # The hand
    skin, dark = (8, 5, 14, 255), (150, 96, 240, 255)
    hand = [(12.4, 32), (12.2, 27.4), (9.6, 25), (8.2, 22.4), (9.6, 21.8), (11.8, 23.8), (12.4, 23.4), (11.6, 18.6), (13, 18.2), (14.2, 22.4), (14.6, 17.2), (16.1, 17.1), (16.4, 22.3), (17.8, 17.8), (19.2, 18.2), (18.7, 23), (20.4, 20),
            (21.6, 20.8), (20.4, 25), (19.4, 28.2), (19.6, 32)]
    d.polygon(p(hand), fill=skin)
    d.line(p(hand), fill=dark, width=int(.55 * u))
    small = img.resize((32, 32), Image.BOX)
    return small


# ---------------------------------------------------------------- the soundtrack

RATE = 44100
LONG = 60.0


def _t(sec):
    return np.arange(int(sec * RATE)) / RATE


def _shape(x, gain):
    f = np.fft.rfftfreq(len(x), 1 / RATE)
    return np.fft.irfft(np.fft.rfft(x) * gain(f), len(x))


def _low(x, fc, o=2):
    return _shape(x, lambda f: 1 / np.sqrt(1 + (f / fc) ** (2 * o)))


def _high(x, fc, o=2):
    return _shape(x, lambda f: 1 / np.sqrt(1 + (fc / np.maximum(f, 1e-3)) ** (2 * o)))


def _band(x, lo, hi, o=2):
    return _high(_low(x, hi, o), lo, o)


def _noise(sec, seed):
    return np.random.default_rng(seed).standard_normal(int(sec * RATE))


def _ramp(t, pts):
    return np.interp(t, [p[0] for p in pts], [p[1] for p in pts])


class Mix:
    def __init__(self):
        n = int(LONG * RATE)
        self.dry, self.wet = np.zeros((2, n)), np.zeros((2, n))

    def add(self, x, at, gain=1.0, pan=0.0, wet=.25):
        if isinstance(x, tuple):
            # Several sounds at once, as long as the longest
            n = max(len(q) for q in x)
            x = sum(np.pad(q, (0, n - len(q))) for q in x)
        """{@code pan} -1 to 1; {@code wet}: how much of it the hall gives back."""
        i = int(at * RATE)
        x = x[:max(0, self.dry.shape[1] - i)]
        if not len(x):
            return
        l, r = math.cos((pan + 1) * math.pi / 4) * 1.414, math.sin((pan + 1) * math.pi / 4) * 1.414
        for c, k in ((0, l), (1, r)):
            self.dry[c, i:i + len(x)] += x * gain * k * (1 - wet * .5)
            self.wet[c, i:i + len(x)] += x * gain * k * wet


def boom(sec=2.2, f0=95, f1=34, click=.25, seed=1):
    t = _t(sec)
    f = f1 + (f0 - f1) * np.exp(-t / .06)
    x = np.sin(2 * np.pi * np.cumsum(f) / RATE) * np.exp(-t / (sec * .28))
    return np.tanh(x * 1.6) + _low(_noise(sec, seed), 900) * np.exp(-t / .03) * click


def heart(seed):
    a, b = boom(.7, 80, 40, .06, seed), boom(.7, 70, 36, .04, seed + 1) * .7
    x = np.zeros(int(1.1 * RATE))
    x[:len(a)] += a
    i = int(.19 * RATE)
    x[i:i + len(b)] += b
    return x


def saw(f, sec, bright, seed=0, vib=0.0):
    """A bowed string: many partials, a little vibrato, darker or brighter."""
    t = _t(sec)
    rnd = np.random.default_rng(seed)
    x = np.zeros_like(t)
    for d in (-.006, 0, .007):
        ph = 2 * np.pi * np.cumsum(f * (1 + d + vib * np.sin(2 * np.pi * 5.3 * t + rnd.uniform(0, 6)))) / RATE + rnd.uniform(0, 6)
        for h in range(1, 26):
            if f * h > 9000:
                break
            x += np.sin(h * ph) / h / math.sqrt(1 + (f * h / bright) ** 2)
    return x / 3


def pad(notes, sec, bright, rise, fall, seed):
    t = _t(sec)
    e = np.clip(t / rise, 0, 1) ** 1.5 * np.clip((sec - t) / fall, 0, 1)
    return sum(saw(f, sec, bright, seed + i, .003) for i, f in enumerate(notes)) * e / math.sqrt(len(notes))


def choir(notes, sec, rise, fall, seed, dark=1.0):
    """Voices on an open vowel: strings through three resonances."""
    x = sum(saw(f, sec, 2600, seed + i, .008) for i, f in enumerate(notes))
    y = sum(_shape(x, lambda f, c=c, w=w: np.exp(-((f - c) / w) ** 2)) * k for c, w, k in ((620 * dark, 130, 1.0), (1080 * dark, 170, .7), (2600, 330, .22)))
    t = _t(sec)
    return (y + _band(_noise(sec, seed + 50), 1800, 5200) * .012) * np.clip(t / rise, 0, 1) ** 1.3 * np.clip((sec - t) / fall, 0, 1) / math.sqrt(len(notes)) * 2.2


def brass(f, sec, seed):
    """Low horns: they open as they swell."""
    t = _t(sec)
    e = np.clip(t / .05, 0, 1) * np.exp(-t / (sec * .55))
    x = saw(f, sec, 260, seed) * .6 + saw(f, sec, 1500, seed + 1) * np.clip(t / .12, 0, 1) * np.exp(-t / (sec * .3))
    return np.tanh(x * 1.8) * e


def drum(seed, size=1.0):
    t = _t(1.4)
    f = 62 * size + 70 * np.exp(-t / .035)
    return np.sin(2 * np.pi * np.cumsum(f) / RATE) * np.exp(-t / .26) + _band(_noise(1.4, seed), 140, 1500) * np.exp(-t / .045) * .5


def clank(seed, f=900.0, sec=.9, soft=.10):
    """Iron on iron."""
    t = _t(sec)
    rnd = np.random.default_rng(seed)
    x = np.zeros_like(t)
    for r in (1, 1.47, 2.09, 2.56, 3.39, 4.08, 5.42):
        x += np.sin(2 * np.pi * f * r * rnd.uniform(.97, 1.03) * t + rnd.uniform(0, 6)) * np.exp(-t / (soft * 2.2 / r ** .5)) / r ** .6
    return x * .35 + _high(_noise(sec, seed + 9), 2500) * np.exp(-t / .012) * .5


def rattle(sec, seed, rate=26, up=1.0):
    """A chain running: links one after the other."""
    x = np.zeros(int((sec + 1) * RATE))
    rnd = np.random.default_rng(seed)
    at = 0.0
    while at < sec:
        c = clank(int(rnd.integers(1 << 30)), rnd.uniform(620, 1500) * up, .35, .035) * rnd.uniform(.35, 1)
        i = int(at * RATE)
        x[i:i + len(c)] += c[:len(x) - i]
        at += rnd.exponential(1 / rate)
    return x


def whispers(sec, seed, thick=1.0):
    """Voices with no voice: breath cut in syllables, each with its own mouth."""
    x = np.zeros(int((sec + 1) * RATE))
    rnd = np.random.default_rng(seed)
    at = 0.0
    while at < sec:
        l = rnd.uniform(.07, .20)
        t = _t(l)
        c, c2 = rnd.uniform(700, 2400), rnd.uniform(2600, 5600)
        n = rnd.standard_normal(len(t))
        s = _shape(n, lambda f: np.exp(-((f - c) / 320) ** 2) + .7 * np.exp(-((f - c2) / 700) ** 2)) * np.sin(np.pi * t / l) ** 1.2
        i = int(at * RATE)
        x[i:i + len(s)] += s[:len(x) - i] * rnd.uniform(.4, 1)
        at += l * rnd.uniform(.5, 1.1) / thick + (rnd.uniform(.2, .5) if rnd.random() < .12 else 0)
    return x


def crack(seed, sec=1.4):
    """Glass and stone giving way."""
    t = _t(sec)
    rnd = np.random.default_rng(seed)
    x = _band(_noise(sec, seed), 300, 7000) * np.exp(-t / .05) * 1.2
    for _ in range(26):
        at = rnd.exponential(.22)
        if at < sec - .1:
            f, s = rnd.uniform(1400, 6200), t - at
            x += np.where(s > 0, np.sin(2 * np.pi * f * s) * np.exp(-np.maximum(s, 0) / rnd.uniform(.01, .07)), 0) * rnd.uniform(.05, .3)
    return x + _band(_noise(sec, seed + 1), 60, 400) * np.exp(-t / .16)


def rumble(sec, seed, fc=85):
    x = _low(_noise(sec, seed), fc, 3)
    return x / (np.abs(x).max() + 1e-9)


def stones(sec, seed, rate, size=1.0):
    """Blocks coming down on blocks."""
    x = np.zeros(int((sec + 2) * RATE))
    rnd = np.random.default_rng(seed)
    at = 0.0
    while at < sec:
        l = rnd.uniform(.25, .8)
        t = _t(l)
        f = rnd.uniform(60, 260) / size
        s = (_band(rnd.standard_normal(len(t)), f, f * 9) * np.exp(-t / (l * .16)) * 2 + np.sin(2 * np.pi * (f * .5 + 40 * np.exp(-t / .03)) * t) * np.exp(-t / (l * .25))) * rnd.uniform(.25, 1)
        i = int(at * RATE)
        x[i:i + len(s)] += s[:len(x) - i]
        at += rnd.exponential(1 / rate)
    return x


def riser(sec, seed, lo=200, hi=7000):
    t = _t(sec)
    n = _noise(sec, seed)
    out = np.zeros_like(t)
    for k in range(12):
        c = lo * (hi / lo) ** ((k + .5) / 12)
        out += _shape(n, lambda f: np.exp(-(np.log(np.maximum(f, 1) / c) / .16) ** 2)) * np.exp(-((t / sec * 12 - k) / 1.6) ** 2)
    tone = sum(np.sin(2 * np.pi * np.cumsum(f0 * 2 ** (t / sec * 1.5)) / RATE) for f0 in (110, 164.8, 220)) * .12
    return (out / (np.abs(out).max() + 1e-9) + tone) * (t / sec) ** 2


def hall(x, seed, sec=3.4, bright=4200):
    t = _t(sec)
    ir = _low(_noise(sec, seed) * np.exp(-t * 6.9 / sec) * np.clip(t / .012, 0, 1), bright, 1)
    ir /= math.sqrt(np.sum(ir * ir))
    m = 1 << (len(x) + len(ir) - 1).bit_length()
    return np.fft.irfft(np.fft.rfft(x, m) * np.fft.rfft(ir, m), m)[:len(x)]


D1, D2, A2, D3, F3, A3, AS3, C4, D4, E4, F4, A4 = 36.71, 73.42, 110.0, 146.83, 174.61, 220.0, 233.08, 261.63, 293.66, 329.63, 349.23, 440.0


def soundtrack():
    """The sixty seconds, in stereo."""
    M = Mix()
    # 0 - 5: something beats; the music comes up under it
    for i, at in enumerate((.35, 1.35, 2.3, 3.0)):
        M.add(heart(800 + i), at, .55 + .08 * i, 0, .35)
    M.add(pad([D2, A2, D3], 5.2, 420, 3.6, .4, 810), 0, .30, 0, .5)
    M.add(pad([D4, F4], 3.2, 900, 2.6, .3, 815), 2.0, .07, .3, .7)
    for i in range(8):
        # Steps on marble
        M.add(_band(_noise(.12, 820 + i), 300, 2600) * np.exp(-_t(.12) / .02), .28 + i * .335, .22, -.15 if i % 2 else .15, .7)
    M.add((clank(830, 220, 1.2, .16), boom(1.2, 60, 30, .3, 831)), 3.6, .42, 0, .8)
    for k in range(2):
        M.add(heart(835 + k), 3.62 + .72 * k, .85, 0, .4)
        M.add(np.sin(2 * np.pi * 1174.7 * _t(1.4)) * np.exp(-_t(1.4) / .35), 3.62 + .72 * k, .05, 0, .8)
    # 5 - 11: it breaks; black goes through the hall
    M.add(crack(840, 2.2), 5.0, .95, 0, .5)
    M.add(boom(3.2, 130, 27, .7, 841), 5.0, 1.0, 0, .4)
    M.add(_band(_noise(3, 842), 90, 900) * _ramp(_t(3), ((0, 0), (.25, 1), (1.2, .5), (3, 0))), 5.15, .55, 0, .6)
    M.add(rumble(6.2, 843) * _ramp(_t(6.2), ((0, .2), (.6, 1), (4, .7), (6.2, .3))), 5.1, .75, 0, .3)
    M.add(whispers(5.2, 844), 6.0, .20, -.6, .6)
    M.add(whispers(4.8, 845), 6.4, .20, .6, .6)
    M.add(stones(4.5, 846, 5), 6.2, .30, .3, .5)
    M.add(crack(847), 7.4, .35, -.5, .6)
    M.add(crack(848), 8.8, .28, .5, .6)
    M.add(pad([D2, A2, D3, F3], 6.2, 620, 1.5, .3, 849), 5.2, .30, 0, .4)
    # 11 - 17: chains; the strings begin to run
    for i in range(6):
        M.add(rattle(.7, 850 + i, 30), 11.0 + .06 * i, .34, -.8 + .32 * i, .4)
    M.add(boom(2, 110, 32, .5, 856), 11.0, .8, 0, .4)
    M.add(rattle(1.8, 857, 16, .8), 12.0, .26, 0, .4)
    for i in range(8):
        at = 14.0 + .13 * i
        M.add(rattle(.32, 860 + i, 46, 1.15), at, .30, (-1) ** i * .8, .4)
        M.add((boom(1.2, 140, 42, .9, 870 + i), clank(880 + i, 340, 1.1, .2) * .7), at + .32, .42, (-1) ** i * .7, .7)
    at, step, k = 11.0, .25, 0
    scale = [D3, D3, F3, D3, A3, D3, AS3, A3]
    while at < 26.95:
        # Each bar a little faster
        n = saw(scale[k % 8] * (2 if k % 16 > 11 else 1), step * 1.5, 1300 + 60 * min(k, 60), 900 + k) * np.exp(-_t(step * 1.5) / (step * .7)) * np.clip(_t(step * 1.5) / .006, 0, 1)
        M.add(n, at, _ramp(at, ((11, .10), (17, .17), (24, .22), (27, .26))), .35 if k % 2 else -.35, .3)
        if k % 4 == 0:
            M.add(drum(1000 + k, 1), at, _ramp(at, ((11, .30), (17, .42), (27, .60))), 0, .3)
        elif k % 4 == 3 and at > 14:
            M.add(drum(1000 + k, 1.5), at, .24, .3, .3)
        at += step
        step = float(_ramp(at, ((11, .25), (17, .19), (24, .155), (27, .125))))
        k += 1
    for i in range(12):
        # Signs lighting one by one
        t = _t(1.1)
        M.add(np.sin(2 * np.pi * (587.3, 698.5, 880, 932.3)[i % 4] * t) * np.exp(-t / .25) + np.sin(2 * np.pi * 2 * (587.3, 698.5, 880, 932.3)[i % 4] * t) * np.exp(-t / .12) * .4, 14.75 + i * .27, .055, math.sin(i * 2.1) * .8, .8)
    M.add(pad([D2, A2, D3, F3, A3], 6.4, 800, .8, .4, 1100), 11, .26, 0, .4)
    # 17 - 24: five others; whispers over whispers
    for i in range(5):
        t = _t(1.3)
        M.add(_band(_noise(1.3, 1110 + i), 200, 2400) * np.sin(np.pi * t / 1.3) ** 2, 17.0 + .55 * i, .30, math.sin(i * 1.7) * .9, .7)
    for i in range(6):
        M.add(whispers(9.6 - i * .5, 1120 + i, 1.2), 17.2 + i * .7, .13 + .02 * i, -.9 + .36 * i, .55)
    M.add(choir([D3, F3, A3], 7.2, 3.0, .5, 1130, .85), 17.0, .20, 0, .6)
    M.add(choir([D3, F3, A3, C4], 3.2, 1.2, .1, 1140), 24.0, .32, 0, .6)
    t = _t(1.8)
    M.add(np.sin(2 * np.pi * np.cumsum(1480 - 90 * t) / RATE) * np.sin(np.pi * t / 1.8) ** 2, 21.7, .05, .5, .8)
    # 24 - 27: the black sun
    M.add(boom(3.4, 70, 22, .3, 1150), 24.0, 1.1, 0, .3)
    M.add(rumble(3.0, 1151, 70) * _ramp(_t(3), ((0, .3), (2.9, 1), (3, 0))), 24.0, .9, 0, .2)
    M.add(sum(saw(f, 3.0, 2200, 1155 + i) for i, f in enumerate((D3, D3 * 1.06, A3, A3 * 1.06))) * _ramp(_t(3), ((0, 0), (2.95, 1), (3, 0))), 24.0, .12, 0, .3)
    M.add(rattle(2.9, 1160, 22, .7), 24.0, .28, -.5, .3)
    M.add(stones(2.6, 1161, 7), 24.3, .32, .5, .4)
    M.add(riser(2.95, 1162), 24.02, .40, 0, .2)
    # 27 - 28.3: nothing (see below); then all of it at once
    M.add((brass(D2, 1.9, 1170), brass(A2, 1.9, 1172) * .7, brass(D2 * 1.0595, 1.9, 1174) * .5), 28.3, .62, 0, .4)
    M.add(boom(2.4, 170, 28, 1.0, 1176), 28.3, 1.15, 0, .3)
    M.add(crack(1177, 2), 28.3, .6, 0, .4)
    M.add(whispers(1.7, 1178, 2.2), 28.3, .30, 0, .4)
    M.add(rumble(1.9, 1179, 110), 28.3, .8, 0, .2)
    for i in range(8):
        M.add(drum(1180 + i, 1 + .1 * (i % 3)), 28.3 + i * .21, .55, .4 * (-1) ** i, .3)
    # 30 - 35.8: a hand closes; slow drums that draw nearer
    M.add(pad([D2, A2, D3, F3], 5.4, 900, 3.5, .15, 1200), 30.2, .36, 0, .35)
    M.add(choir([D3, A3, D4, F4], 5.0, 4.0, .12, 1210), 30.6, .42, 0, .5)
    at, step = 30.2, .72
    while at < 35.45:
        M.add(drum(1220 + int(at * 10), .85), at, _ramp(at, ((30, .42), (35.4, .85))), 0, .3)
        M.add(heart(1230 + int(at * 10)), at, .35, 0, .2)
        at += step
        step = max(.10, step * .88)
    M.add(_band(_noise(1.7, 1240), 500, 3000) * np.sin(np.pi * _t(1.7) / 1.7) ** 2 * (.4 + .6 * np.abs(np.sin(2 * np.pi * 14 * _t(1.7)))), 30.4, .07, .4, .3)
    for i in range(8):
        M.add(rattle(1.4, 1250 + i, 26, 1.1), 31.4 + .05 * i, .17, -.9 + .26 * i, .3)
    M.add(riser(4.1, 1260, 120, 8000), 31.5, .60, 0, .2)
    M.add(crack(1261, 1.0), 34.4, .40, 0, .4)
    M.add(np.sin(2 * np.pi * 1760 * _t(1.2)) * np.exp(-_t(1.2) / .4), 34.4, .06, 0, .6)
    # 35.8: it is theirs
    for f, s in ((D1, 1), (D2, 2), (A2, 3), (D3, 4), (F3, 5)):
        M.add(brass(f, 3.6, 1270 + s), 35.8, .42, (s - 3) * .2, .5)
    M.add(choir([D3, F3, A3, D4, F4, A4], 3.0, .03, 2.4, 1280), 35.8, .60, 0, .7)
    M.add(boom(4.5, 210, 20, 1.6, 1281), 35.8, 1.9, 0, .4)
    M.add(crack(1282, 2.4), 35.8, .9, 0, .5)
    M.add(_low(_noise(2.8, 1283), 2600) * np.exp(-_t(2.8) / .5), 35.8, .55, 0, .6)
    M.add(drum(1284, .8), 36.45, .9, 0, .5)
    M.add(boom(2, 100, 26, .5, 1285), 36.45, .9, 0, .4)
    # 37 - 44: silence; one pulse, far down
    M.add(boom(3.6, 44, 25, 0, 1290), 39.6, .85, 0, .5)
    M.add(boom(3.6, 44, 25, 0, 1291), 41.6, .55, 0, .5)
    t = _t(1.6)
    M.add(_band(_noise(1.6, 1292), 400, 2600) * np.sin(np.pi * t / 1.6) ** 1.6, 42.7, .10, 0, .8)
    # 44 - 52: the ground; a hand; a few words
    M.add((boom(1.4, 120, 38, 1.0, 1300), stones(.2, 1301, 12) * .5), 44.7, .95, 0, .5)
    M.add(rattle(.25, 1302, 14, .8), 44.8, .10, .4, .6)
    M.add(stones(1.2, 1303, 8), 44.35, .22, 0, .6)
    t = _t(1.9)
    M.add(_band(_noise(1.9, 1304), 150, 1300) * _ramp(t, ((0, 0), (.4, 1), (1.3, .7), (1.9, 0))) * (.7 + .3 * np.sin(2 * np.pi * 11 * t)), 46.8, .16, -.1, .5)
    M.add(pad([D2, A2, D3], 6.0, 340, 2.5, 1.0, 1310), 46.3, .20, 0, .5)
    for at, f in ((49.0, D4), (49.45, F4), (50.1, E4), (50.95, A3), (51.4, D4)):
        # A few notes, as if on an old piano far away
        t = _t(2.6)
        M.add(sum(np.sin(2 * np.pi * f * h * (1 + .0004 * h * h) * t) * np.exp(-t / (1.1 / h ** .7)) / h ** 1.5 for h in range(1, 8)), at, .13, .1, .7)
    # 52 - 59.1: what it costs
    M.add(rumble(7.2, 1320, 95) * _ramp(_t(7.2), ((0, .1), (.6, .55), (3, .8), (7.1, 1.25), (7.2, 0))), 52.0, 1.15, 0, .2)
    for i in range(3):
        M.add(clank(1330 + i, 190 - 25 * i, 2.4, .5), 52.7 + .55 * i, .34, (-.5, .4, 0)[i], .7)
        M.add((clank(1335 + i, 130 - 14 * i, 3.0, .7), boom(2, 100, 36, .6, 1340 + i)), 53.55 + .55 * i, .60, (-.5, .4, 0)[i], .7)
    M.add(crack(1345, 2.4), 54.3, 1.0, 0, .6)
    M.add(crack(1346, 2), 55.2, .6, -.5, .6)
    for i, at in enumerate((0, .25, .5, .9, 1.2, 1.5, 1.9, 2.4)):
        M.add((stones(.9, 1350 + i, 9, .7), boom(1.8, 90, 28, .9, 1360 + i)), 54.9 + at + .85, .55, math.sin(i * 2.4) * .7, .5)
    M.add(stones(4.0, 1370, 13), 55.0, .42, 0, .5)
    M.add(pad([D2, A2, D3, F3, A3], 6.1, 1500, 2.5, .02, 1380), 53.0, .40, 0, .4)
    M.add(choir([D3, F3, A3, D4], 4.8, 2.2, .02, 1390), 54.3, .50, 0, .5)
    for i in range(12):
        M.add(drum(1400 + i, .9), 54.3 + i * .4, .62, 0, .3)
        if i % 2 == 0:
            M.add(brass((D2, D2, AS3 / 4, A2 / 2, D2, D1)[i // 2], .9, 1420 + i), 54.3 + i * .4, .40, 0, .4)
    wet = np.stack([hall(M.wet[0], 1500), hall(M.wet[1], 1501)])
    out = M.dry + wet * 1.1
    # Where it is cut: at 27 all stops at once (only an ear that rings); silence from 37 on; at 59.1 a door is shut on it
    t = _t(LONG)
    gate = _ramp(t, ((0, 1), (6.2, 1), (7.5, 1.45), (11, 1.6), (23.9, 1.9), (24.0, 1.25), (26.97, 1.4), (27.0, .015), (28.27, .015), (28.3, 1), (35.62, 1), (35.70, .06), (35.79, .06), (35.8, 1), (37.0, .7), (38.2, .12), (39.55, .12), (39.6, 1), (59.08, 1), (59.13, .12), (59.9, 0), (60, 0)))
    out *= gate
    ring = np.sin(2 * np.pi * 3520 * t) * _ramp(t, ((26.98, 0), (27.05, .03), (28.2, .012), (28.3, 0)))
    out += ring
    out = np.tanh(out / (np.percentile(np.abs(out), 99.9) + 1e-9) * 1.15)
    return out / np.abs(out).max() * .93


def write_stereo(x, rel):
    out = os.path.join(g.ROOT, rel)
    os.makedirs(os.path.dirname(out), exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        src = os.path.join(tmp, "in.wav")
        with wave.open(src, "wb") as w:
            w.setnchannels(2)
            w.setsampwidth(2)
            w.setframerate(RATE)
            w.writeframes((np.clip(x.T, -1, 1) * 32767).astype(np.int16).tobytes())
        subprocess.run(["ffmpeg", "-hide_banner", "-loglevel", "error", "-y", "-i", src, "-c:a", "libvorbis", "-q:a", "4", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", out], check=True)


def write_sounds():
    write_stereo(soundtrack(), "sounds/nexus/film.ogg")
    path = os.path.join(g.ROOT, "sounds.json")
    with open(path, encoding="utf-8") as f:
        events = json.load(f)
    # (streamed: a minute of it is not kept whole in memory)
    events["nexus.film"] = {"subtitle": "subtitles.arcanes_oublies.nexus.film", "sounds": [{"name": "arcanes_oublies:nexus/film", "stream": True}]}
    g.write_json("sounds.json", events)


DARK_FSH = """#version 150

// The light of a place put out, and that of the Nexus in its stead (client/render/nexus/NexusShow): each point of the picture is found again where it is (from its depth), turned as its neighbours say
// it is, and lit from the heart of the Nexus, four blocks over the origin: the same sums as Stage.lit, so that what is drawn after is lit alike.
// Written by tools/nexus_assets.py.

uniform sampler2D DiffuseSampler;
uniform sampler2D DiffuseDepthSampler;

in vec2 texCoord;
in vec2 oneTexel;

%s
out vec4 fragColor;

float deep(vec2 uv) {
    return texture(DiffuseDepthSampler, uv).r;
}

vec3 place(vec2 uv, float d) {
    float far = DepthB / (d * 2.0 - 1.0 + DepthA);
    vec2 n = uv * 2.0 - 1.0;
    return vec3(EyeX, EyeY, EyeZ) + (vec3(OnX, OnY, OnZ) + vec3(RightX, RightY, RightZ) * n.x * TanX + vec3(UpX, UpY, UpZ) * n.y * TanY) * far;
}

// The way from this point to a neighbour of it: to whichever side is the same thing
vec3 along(vec2 uv, vec2 o, float d, vec3 p) {
    float a = deep(uv + o), b = deep(uv - o);
    return abs(a - d) < abs(b - d) ? place(uv + o, a) - p : p - place(uv - o, b);
}

void main() {
    vec4 seen = texture(DiffuseSampler, texCoord);
    float d = deep(texCoord);
    vec3 lit;
    if (d > 0.99999) {
        // The sky: a night with nothing in it
        lit = seen.rgb * Gain * Dusk * 0.42 + seen.rgb * Flash * 0.35;
    } else {
        vec3 p = place(texCoord, d);
        vec3 n = cross(along(texCoord, vec2(oneTexel.x, 0.0), d, p), along(texCoord, vec2(0.0, oneTexel.y), d, p));
        n = length(n) > 0.0 ? normalize(n) : vec3(0.0, 1.0, 0.0);
        if (dot(n, vec3(EyeX, EyeY, EyeZ) - p) < 0.0) {
            n = -n;
        }
        vec3 to = vec3(0.0, 4.0, 0.0) - p;
        float far = length(to) + 0.001, turned = max(dot(n, to) / far, 0.0) * 0.8 + 0.2, k = Heart * turned * 2.3 / (1.0 + far * far / 60.0);
        vec3 light = Dusk * vec3(0.78, 0.72, 1.0) + k * vec3(HeartR, HeartG, 1.0);
        lit = seen.rgb * Gain * light + (seen.rgb * 0.75 + 0.12) * Flash * (0.5 + 0.5 * turned) / (1.0 + far / 26.0);
    }
    // Past white it rolls over
    lit = mix(lit, 0.745 + 0.255 * (1.0 - exp((0.745 - lit) / 0.255)), step(0.745, lit));
    fragColor = vec4(mix(seen.rgb, mix(lit, seen.rgb, Day), Near), 1.0);
}
"""
DARK = ["TanX", "TanY", "DepthA", "DepthB"] + [n + a for n in ("Eye", "On", "Up", "Right") for a in "XYZ"] + ["Day", "Dusk", "Heart", "HeartR", "HeartG", "Flash", "Gain", "Near"]


def pictures():
    for name, img in (("marble", marble_texture()), ("stone", stone_texture()), ("trim", trim_texture()), ("iron", iron_texture()), ("rune", rune_texture()), ("ink", ink_texture()), ("glow", glow_texture()), ("halo", halo_texture()),
                      ("marks", marks_texture(False)), ("marks_broken", marks_texture(True)), ("facet", facet_texture()), ("crack", crack_texture()), ("white", Image.new("RGBA", (4, 4), (255, 255, 255, 255)))):
        g.save(img, D + name + ".png")
    g.save(icon(), "textures/gui/spell_icons/nexus_appropriation.png")
    from umbra_assets import _picture_shader
    _picture_shader("nexus_dark", DARK_FSH % "".join(f"uniform float {n};\n" for n in DARK), DARK, True)


def main():
    pictures()
    write_sounds()


if __name__ == "__main__":
    main()
