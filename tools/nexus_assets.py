#!/usr/bin/env python3
"""The Appropriation of the Nexus (a spell of the Other school that plays a film): its surfaces, its signs, the uniform of a guard of the Bureau, its icon; and its soundtrack, two minutes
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
from frost_assets import facet_texture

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


def guard_texture():
    """64 x 64, laid out as a player's skin: a guard of the Bureau, whom no one looks at twice. A long grey-blue coat, a peaked cap, a dark visor, one pale orange band; nothing of anyone's."""
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    rnd = np.random.default_rng(790)
    COAT, SEAM, LIGHT, BLACK, SKIN, SHADE, WHITE, AMBER = (62, 70, 86), (46, 52, 66), (80, 90, 108), (24, 26, 32), (206, 164, 134), (176, 134, 108), (222, 226, 232), (240, 170, 104)

    def box(u, v, w, h, dep, side, top=None, bottom=None):
        # All round it, then its top and its bottom
        d.rectangle([u, v + dep, u + 2 * (w + dep) - 1, v + dep + h - 1], fill=side)
        d.rectangle([u + dep, v, u + dep + w - 1, v + dep - 1], fill=top or side)
        d.rectangle([u + dep + w, v, u + dep + 2 * w - 1, v + dep - 1], fill=bottom or side)

    def rows(u, v, n, y0, y1, c):
        d.rectangle([u, v + y0, u + n - 1, v + y1], fill=c)

    # The head: a face half in shade; short dark hair behind
    box(0, 0, 8, 8, 8, SKIN, BLACK, SHADE)
    rows(24, 8, 8, 0, 6, (52, 42, 38))
    for u in (0, 16):
        rows(u, 8, 8, 0, 3, (52, 42, 38))
        d.rectangle([u + 3, 11, u + 4, 13], fill=SHADE)
    rows(8, 8, 8, 6, 7, SHADE)
    d.rectangle([10, 14, 13, 14], fill=(132, 88, 76))
    d.rectangle([11, 13, 12, 13], fill=SHADE)
    # The cap over it, and its visor down to the nose
    box(32, 0, 8, 8, 8, (0, 0, 0, 0), COAT, (0, 0, 0, 0))
    for u in range(32, 64, 8):
        rows(u, 8, 8, 0, 2, COAT)
        rows(u, 8, 8, 2, 2, SEAM)
    d.rectangle([43, 9, 44, 10], fill=AMBER)
    rows(40, 8, 8, 3, 5, BLACK)
    d.rectangle([41, 11, 46, 11], fill=(58, 66, 80))
    # The coat: lapels, a row of buttons, a belt, a badge
    box(16, 16, 8, 12, 4, COAT, LIGHT, SEAM)
    d.rectangle([23, 20, 24, 31], fill=SEAM)
    d.polygon([(21, 20), (26, 20), (24, 23), (23, 23)], fill=WHITE)
    d.rectangle([23, 21, 24, 23], fill=BLACK)
    for y in (25, 27):
        im.putpixel((25, y), (*WHITE, 255))
    d.rectangle([16, 29, 39, 29], fill=BLACK)
    d.rectangle([23, 29, 24, 29], fill=AMBER)
    d.rectangle([26, 23, 26, 24], fill=WHITE)
    # Its skirts, worn over
    box(16, 32, 8, 12, 4, (0, 0, 0, 0), (0, 0, 0, 0), (0, 0, 0, 0))
    d.rectangle([16, 46, 39, 47], fill=COAT)
    d.rectangle([23, 46, 24, 47], fill=(0, 0, 0, 0))
    # Arms: a band, a cuff, black gloves
    for u, v in ((40, 16), (32, 48)):
        box(u, v, 4, 12, 4, COAT, LIGHT, BLACK)
        rows(u, v + 4, 16, 3, 3, AMBER)
        rows(u, v + 4, 16, 8, 8, SEAM)
        rows(u, v + 4, 16, 9, 11, BLACK)
    # Legs: dark cloth, boots
    for u, v in ((0, 16), (16, 48)):
        box(u, v, 4, 12, 4, (44, 48, 60), (44, 48, 60), BLACK)
        rows(u, v + 4, 16, 7, 11, BLACK)
        rows(u, v + 4, 16, 7, 7, (52, 54, 62))
    a = np.asarray(im).astype(np.float64)
    # Cloth is never of one shade
    k = 1 + rnd.uniform(-.055, .045, (64, 64))
    a[..., :3] *= k[..., None]
    return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA")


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
LONG = 122.5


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


def ting(f, sec, seed=0, soft=.5):
    """A small coin struck: a few partials that are not quite in tune."""
    t = _t(sec)
    return sum(np.sin(2 * np.pi * f * r * t + r) * np.exp(-t / (soft / r ** .7)) * k for r, k in ((1, 1), (1.51, .6), (2.31, .5), (3.18, .28), (4.6, .15)))


def voice(name):
    """One of the lines of whoever plays it, as they said it (tools/voices): their own voice, cleaned beforehand."""
    src = os.path.join(os.path.dirname(os.path.abspath(__file__)), "voices", name + ".ogg")
    raw = subprocess.run(["ffmpeg", "-hide_banner", "-loglevel", "error", "-i", src, "-ac", "1", "-ar", str(RATE), "-f", "s16le", "-"], check=True, capture_output=True).stdout
    return np.frombuffer(raw, np.int16) / 32768.0


# When each chain leaves the Nexus, and how long it takes: Film.CHAINS, Film.REACH
CHAINS, REACH = (37, 38.9, 40.8, 41.7, 43.5, 58.9, 59.5), .55


def soundtrack():
    """The two minutes, in stereo: one thing at a time, and room between them."""
    M = Mix()
    # 0 - 30: a low note; it murmurs, and no one knows what; steps; a coin
    M.add(pad([D2, A2, D3], 15.5, 320, 5, 4, 810), 0, .20, 0, .5)
    M.add(pad([D2, A2, F3], 16.5, 380, 5, .05, 811), 13.5, .22, 0, .5)
    for i, at in enumerate((1.4, 5.6, 9.6, 14.2, 18.6, 23.0, 26.2)):
        M.add(whispers(3.4 if i < 6 else 3.2, 820 + i, .7), at, .11 + .012 * i, -.4 + .13 * i, .6)
    for i, at in enumerate((3.47, 4.58, 5.67, 6.78, 7.95, 18.7, 19.5, 20.6)):
        M.add((_band(_noise(.16, 830 + i), 180, 1500) * np.exp(-_t(.16) / .028), drum(840 + i, .6)[:int(.3 * RATE)] * .25), at, .30, -.12 if i % 2 else .12, .6)
    for i, at in enumerate((1.3, 4.9, 6.5)):
        M.add(ting(3150, 1.1, i, .16), at, .055, -.25, .5)
        M.add(_band(_noise(.05, 850 + i), 500, 3500) * np.exp(-_t(.05) / .010), at + .85, .16, -.25, .3)
    # 9.4: who they were comes off them
    t = _t(2.5)
    M.add(sum(_band(_noise(2.5, 860 + k), c, c * 1.5) * np.exp(-((t - 2.1 + k * .28) / .32) ** 2) for k, c in enumerate((900, 1300, 1900, 2700, 3900, 5600, 7800))), 9.35, .16, 0, .6)
    for i in range(7):
        M.add(ting((D4 * 4, F4 * 4, A4 * 4)[i % 3] * (.5 if i > 4 else 1), .9, i, .14), 9.5 + i * .3, .022, .5 - i * .15, .8)
    # 15.6: it comes down to them
    t = _t(5.6)
    M.add(np.sin(2 * np.pi * np.cumsum(92 - 24 * (t / 5.6)) / RATE) * np.sin(np.pi * t / 5.6) ** 1.5, 15.5, .30, 0, .4)
    # 22.9: a smile that is not theirs
    M.add(saw(D4 * 2 * 1.0595, 2.6, 1800, 870, .004) * np.sin(np.pi * _t(2.6) / 2.6) ** 2 + saw(D4 * 2, 2.6, 1800, 871, .004) * np.sin(np.pi * _t(2.6) / 2.6) ** 2, 22.7, .045, .3, .8)
    # 27.4: a finger's breadth; all of it draws in, then is cut
    t = _t(2.6)
    M.add(sum(saw(f, 2.6, 1500, 875 + i) for i, f in enumerate((D3, D3 * 1.0595, A3))) * (t / 2.6) ** 2 * (.7 + .3 * np.sin(2 * np.pi * 11 * t)), 27.4, .13, 0, .15)
    # The Nexus beats, from when they step towards it, quicker and quicker (Film.beats)
    n, x = 0, 0.0
    while x < 17.9:
        x += .002
        if .55 * x + 1.75 * x ** 3 / 972 >= n:
            M.add(heart(880 + n), 12 + x, _ramp(x, ((0, .12), (8, .30), (17.9, .72))), 0, .20)
            n += 1
    M.add(ting(3150, .55, 9, .16), 29.45, .06, -.25, .1)
    # 30: all goes out
    M.add((boom(1.1, 90, 26, .5, 890), clank(891, 160, .8, .10) * .5), 30.0, .85, 0, .05)
    for i, at in enumerate((30.9, 31.55, 32.1)):
        M.add(heart(895 + i), at, .75 + .1 * i, 0, .3)
    # 32.6: it breaks, from there
    M.add(crack(900, 2.0), 32.6, .75, .1, .5)
    for i in range(6):
        M.add(crack(901 + i, .7), 32.85 + .2 * i, .22, -.4 + .16 * i, .4)
    M.add(riser(1.6, 910, 150, 6000), 32.6, .45, 0, .2)
    M.add(boom(3.2, 150, 25, 1.0, 911), 34.2, 1.2, 0, .35)
    M.add((brass(D2, 2.2, 912), brass(A2, 2.2, 913) * .6), 34.2, .40, 0, .5)
    M.add(_band(_noise(1.5, 914), 250, 2600) * _ramp(_t(1.5), ((0, 0), (.15, 1), (1.5, 0))), 34.4, .26, .4, .4)
    # 36 - 45: a chain, then another; strings that go on under them
    at, step, k = 36.3, .30, 0
    scale = [D3, D3, F3, D3, A3, D3, AS3, A3]
    while at < 47.9:
        n = saw(scale[k % 8], step * 1.5, 1100 + 20 * min(k, 60), 920 + k) * np.exp(-_t(step * 1.5) / (step * .7)) * np.clip(_t(step * 1.5) / .006, 0, 1)
        M.add(n, at, _ramp(at, ((36, .07), (44, .15), (46.5, .11), (47.9, .04))), .3 if k % 2 else -.3, .35)
        if k % 8 == 0:
            M.add(drum(960 + k, .9), at, .36, 0, .3)
        at += step
        k += 1
    for i, born in enumerate(CHAINS):
        side = (.35, -.35, .3, -.3, 0, .4, .3)[i]
        t = _t(.8)
        M.add(_band(_noise(.8, 970 + i), 700, 5200) * (t / .8) ** 2.5, born - .8, .20, side * .3, .5)
        M.add((rattle(.45, 980 + i, 42, .9), _band(_noise(1.0, 985 + i), 120, 900) * np.sin(np.pi * _t(1.0)) ** 2 * .8), born, .30, side * .6, .4)
        M.add((boom(1.3, 130, 38, .8, 990 + i), clank(1000 + i, 300 + 25 * i, 1.2, .2) * .8), born + REACH, .62, side, .5)
    for i in range(12):
        f = (587.3, 698.5, 880, 932.3)[i % 4]
        t = _t(1.1)
        M.add(np.sin(2 * np.pi * f * t) * np.exp(-t / .25) + np.sin(4 * np.pi * f * t) * np.exp(-t / .12) * .4, 45.45 + i * .17, .042, math.sin(i * 2.1) * .7, .8)
    for i, at in enumerate((33.0, 36.2, 40.0, 44.0, 47.6, 51.4, 55.2, 59.8, 64.6, 68.2, 71.0, 76.2, 80.4, 84.4)):
        M.add(whispers(3.8 if i % 2 else 3.0, 1010 + i, .75), at, .10, -.5 + .5 * (i % 3), .6)
    # 48: nothing weighs
    t = _t(3.2)
    M.add(np.sin(2 * np.pi * np.cumsum(74 * np.exp(-t / 1.5) + 24) / RATE) * np.exp(-t / 1.4), 48.0, .95, 0, .3)
    M.add(choir([D3, A3, D4, F4], 6.4, 2.4, 1.6, 1030, 1.05), 48.1, .22, 0, .8)
    M.add(_band(_noise(3.6, 1031), 200, 1600) * np.sin(np.pi * _t(3.6) / 3.6) ** 2, 48.0, .13, 0, .7)
    # 53 - 60: they pull
    for i in range(16):
        M.add(drum(1040 + i, .8 if i % 4 == 0 else 1.25), 53.2 + i * .24, _ramp(i, ((0, .20), (15, .60))), .2 * (-1) ** i, .25)
    M.add(pad([D2, A2, D3, F3], 4.1, 900, 3.4, .05, 1060), 53.0, .30, 0, .35)
    for at in (54.3, 55.8, 56.3, 56.7):
        M.add(_band(_noise(.7, int(at * 10)), 260, 900) * np.sin(np.pi * _t(.7) / .7) * (.5 + .5 * np.sign(np.sin(2 * np.pi * 37 * _t(.7)))), at, .16, .2, .4)
    M.add((crack(1070, 1.2), clank(1071, 520, 1.6, .3), boom(1.6, 160, 40, 1.0, 1072)), 57.0, .75, .2, .5)
    M.add(choir([D4, F4, A4], 1.9, .05, 1.6, 1073, 1.1), 57.0, .30, 0, .8)
    # (time drags: all of it slides down, then catches up)
    t = _t(1.7)
    M.add(np.sin(2 * np.pi * np.cumsum(_ramp(t, ((0, 150), (.8, 46), (1.05, 46), (1.7, 170)))) / RATE) * np.sin(np.pi * t / 1.7), 57.0, .42, 0, .4)
    # 61.5: a black climbs them; they push it back; it comes again
    def climbs(sec, seed):
        t = _t(sec)
        return sum(saw(f, sec, 700 + 160 * i, seed + i, .002 * i) for i, f in enumerate((D2, D2 * 1.0595, A2, D3 * 1.0595))) * (t / sec) ** 1.6 + _low(_noise(sec, seed + 9), 260) * (t / sec) * 5
    M.add(climbs(4.9, 1080), 61.5, .20, 0, .35)
    M.add((boom(2.0, 170, 34, 1.0, 1090), brass(D2, 1.8, 1091) * .9, brass(D3, 1.8, 1092) * .6), 66.4, .62, 0, .45)
    M.add((_band(_noise(2.2, 1093), 200, 3200) * np.exp(-_t(2.2) / .8)), 66.5, .28, 0, .5)
    for i in range(5):
        # Five of them
        M.add(_band(_noise(1.1, 1100 + i), 220, 2000) * np.sin(np.pi * _t(1.1) / 1.1) ** 2, 69.4 + .45 * i, .22, (-.4, -.8, .1, .8, .4)[i], .7)
    M.add(choir([D3, F3, A3], 8.8, 3.2, 1.0, 1110, .85), 69.6, .20, 0, .7)
    t = _t(1.4)
    M.add(np.sign(np.sin(2 * np.pi * 880 * t)) * (np.sin(2 * np.pi * 17 * t + 3 * np.sin(2 * np.pi * 5 * t)) > .55) * np.sin(np.pi * t / 1.4), 71.95, .028, .7, .3)
    M.add(boom(2.6, 60, 28, 0, 1115), 73.6, .55, 0, .5)
    # They all say it
    for i in range(4):
        M.add(boom(1.6, 66 + 4 * i, 30, 0, 1116 + i), 74.7 + .11 * i, .26, (-.8, .8, -.6, .6)[i], .6)
    M.add(choir([D3, D3 * 1.0595, A3], 2.0, .15, 1.2, 1125, .75), 74.7, .26, 0, .8)
    # One of them comes to help: the only thing in it that is gentle
    M.add(choir([D4, A4], 2.9, 1.3, .05, 1126, 1.2), 79.2, .20, .3, .8)
    M.add(rattle(1.0, 1127, 20, 1.1), 80.8, .16, .3, .4)
    M.add(climbs(6.0, 1120), 74.8, .22, 0, .35)
    # 78.4: a ball in which there is nothing; it takes them
    M.add(boom(3.6, 66, 22, .2, 1130), 78.4, 1.05, 0, .35)
    M.add(rumble(6.2, 1131, 62) * _ramp(_t(6.2), ((0, 0), (1.5, 1), (4.8, .9), (6.2, 0))), 78.4, .60, 0, .2)
    for i, at in enumerate((81.9, 82.6, 82.92, 83.24, 83.55)):
        t = _t(.8)
        M.add(_band(_noise(.8, 1140 + i), 200, 2600) * (t / .8) ** 2.2, at, .44 if i == 0 else .30, (.6, .7, 0, -.6, -.5)[i], .4)
        M.add(boom(.8, 84 - 6 * i, 30, .1, 1150 + i), at + .75, .60, 0, .3)
    # 84.4: the last one, head down
    t = _t(2.2)
    M.add(sum(np.sin(2 * np.pi * np.cumsum(f * 2 ** (-t / 2.2 * .5)) / RATE) for f in (1244.5, 1318.5)) * np.sin(np.pi * t / 2.2) ** 1.5, 84.3, .05, 0, .9)
    M.add(pad([D2, D2 * 1.0595], 5.2, 240, 1.5, .3, 1160), 84.4, .22, 0, .4)
    for i in range(4):
        M.add(heart(1165 + i), 85.9 + .95 * i, .45 + .05 * i, 0, .25)
    # 89.3: in; and all there is, to the brim
    M.add(_band(_noise(.9, 1170), 300, 3800) * (_t(.9) / .9) ** 1.5, 89.0, .32, 0, .3)
    M.add(riser(2.15, 1171, 120, 8000), 89.35, .75, 0, .15)
    M.add(choir([D3, F3, A3, D4], 2.15, 1.9, .01, 1172), 89.35, .45, 0, .2)
    for i in range(12):
        M.add(drum(1180 + i, .8), 89.4 + .175 * i, .22 + .045 * i, 0, .1)
    # 91.5 - 101.6: nothing but a heart (see below). Then the ground
    M.add((boom(1.5, 120, 36, 1.0, 1200), stones(.2, 1201, 12) * .5), 101.7, .85, 0, .4)
    M.add(stones(.9, 1202, 11), 101.55, .16, 0, .5)
    for i in range(7):
        M.add(ting(1300 + 270 * (i * 3 % 7), .7, i, .10) + _high(_noise(.7, 1205 + i), 3000) * np.exp(-_t(.7) / .02) * .6, 101.65 + .10 * i, .085, -.5 + .16 * i, .5)
    M.add((clank(1215, 170, 2.6, .55), clank(1216, 233, 2.0, .4) * .5), 102.15, .24, -.5, .6)
    M.add(pad([D2, A2, D3], 9.5, 280, 3.0, 1.5, 1220), 102.8, .085, 0, .6)
    # 111.8: two walls; a door that shuts; no one
    t = _t(2.6)
    M.add(np.sin(2 * np.pi * np.cumsum(32 + 26 * (t / 2.6) ** 2) / RATE) * (t / 2.6) + _band(_noise(2.6, 1230), 90, 700) * (t / 2.6) ** 1.5 * .8, 111.8, .55, 0, .35)
    M.add(whispers(1.9, 1231, 1.0), 112.3, .15, 0, .5)
    M.add((boom(1.8, 110, 30, .8, 1240), clank(1241, 120, .7, .08) * .5), 114.4, .95, 0, .35)
    M.add(_band(_noise(1.9, 1242), 180, 2400) * _ramp(_t(1.9), ((0, 0), (.10, 1), (1.9, 0))) ** 1.5, 115.0, .30, 0, .7)
    # 116.5: a coin
    for at, k in ((117.06, 1), (117.42, .6), (117.62, .4)):
        M.add(ting(3150, 1.4, 5, .22), at, .10 * k, -.1, .6)
    spin, at = .10, 117.72
    while spin > .014:
        M.add(ting(2900, .2, 6, .035), at, .045 * (spin / .10) ** .35, -.1, .5)
        at += spin
        spin *= .885
    # 118: all begins to give way; something opens, takes back what was forgotten, and shuts
    M.add(rumble(3.1, 1250, 90) * _ramp(_t(3.1), ((0, 0), (1.0, .7), (2.8, 1.2), (3.1, 1.2))), 117.8, .85, 0, .25)
    M.add(stones(2.2, 1251, 6, 1.2), 118.3, .16, .3, .5)
    t = _t(1.1)
    M.add(np.sin(2 * np.pi * np.cumsum(40 + 34 * (1 - t / 1.1)) / RATE) * np.sin(np.pi * t / 1.1) + _band(_noise(1.1, 1252), 160, 900) * np.sin(np.pi * t / 1.1) ** 2 * .5, 118.85, .60, 0, .4)
    t = _t(.5)
    M.add(np.sin(2 * np.pi * np.cumsum(330 * np.exp(-t / .16) + 60) / RATE) * np.exp(-t / .12), 119.55, .30, 0, .5)
    M.add(boom(.7, 74, 34, .05, 1253), 120.35, .55, 0, .3)
    wet = np.stack([hall(M.wet[0], 1500), hall(M.wet[1], 1501)])
    out = M.dry + wet * 1.1
    # Where it is cut: at 30 as the light is; from 91.5 to the ground there is no music at all
    t = _t(LONG)
    out *= _ramp(t, ((0, 1.5), (27, 1.5), (29.98, 1.5), (30.0, 1), (30.5, .5), (30.88, .9), (36, 1), (47.9, 1), (91.47, 1), (91.5, 0), (101.5, 0), (101.56, 1), (120.72, 1), (120.95, 0), (122.5, 0)))
    out = np.tanh(out / (np.percentile(np.abs(out), 99.85) + 1e-9) * 1.1)
    out = out / np.abs(out).max() * .90
    # While there is no sound, their heart; and on each memory that comes back (Visions.COMES), a beat that is nearer
    for i, (when, k) in enumerate([(92.3, .36), (93.5, .40), (94.6, .44)] + [(c, .62 + .05 * n) for n, c in enumerate((95.9, 96.62, 97.32, 98.0, 98.64, 99.26, 99.88))] + [(100.62, .5)]):
        x, j = heart(1600 + i), int(when * RATE)
        if when > 95:
            # (it strikes: air torn, and torn away)
            t = _t(.30)
            x[:len(t)] += _band(_noise(.30, 1640 + i), 700, 6500) * (np.exp(-t / .035) + .5 * np.exp(-((t - .24) / .02) ** 2)) * .55
        out[:, j:j + len(x)] += x[:out.shape[1] - j] * k
    # In the dark, at the very end: a coin tossed, and caught
    for x, when, k in ((ting(3150, .85, 2, .16), 121.15, .10), (_band(_noise(.05, 1660), 500, 3500) * np.exp(-_t(.05) / .010), 122.0, .30)):
        j = int(when * RATE)
        out[:, j:j + len(x)] += x[:out.shape[1] - j] * k
    # Over it all, clear of it, their own voice: a breath in, a breath out, then
    said, i = voice("nexus_end"), int(104.05 * RATE)
    said = said[:out.shape[1] - i] * .82
    out[:, i:i + len(said)] = out[:, i:i + len(said)] * .7 + said
    echo = hall(np.pad(said, (0, RATE)), 1510, 1.6, 2600) * .10
    out[:, i:i + len(echo)] += echo[:out.shape[1] - i]
    return np.clip(out, -.98, .98)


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
    # (streamed: two minutes of it are not kept whole in memory)
    events["nexus.film"] = {"subtitle": "subtitles.arcanes_oublies.nexus.film", "sounds": [{"name": "arcanes_oublies:nexus/film", "stream": True}]}
    g.write_json("sounds.json", events)


DARK_FSH = """#version 150

// The light of a place put out, and that of the Nexus in its stead (client/render/nexus/NexusShow): each point of the picture is found again where it is (from its depth), turned as its neighbours say
// it is, and lit from the heart of the Nexus, over the origin: the same sums as Stage.lit, so that what is drawn after is lit alike.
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
        vec3 to = vec3(0.0, High, 0.0) - p;
        float far = length(to) + 0.001, turned = max(dot(n, to) / far, 0.0) * 0.8 + 0.2, k = Heart * turned * 2.3 / (1.0 + far * far / 60.0);
        vec3 light = Dusk * vec3(0.86, 0.89, 1.0) + k * vec3(HeartR, HeartG, 1.0);
        lit = seen.rgb * Gain * light + (seen.rgb * 0.75 + 0.12) * Flash * (0.5 + 0.5 * turned) / (1.0 + far / 26.0);
    }
    // Past white it rolls over
    lit = mix(lit, 0.745 + 0.255 * (1.0 - exp((0.745 - lit) / 0.255)), step(0.745, lit));
    fragColor = vec4(mix(seen.rgb, mix(lit, seen.rgb, Day), Near), 1.0);
}
"""
DARK = ["TanX", "TanY", "DepthA", "DepthB"] + [n + a for n in ("Eye", "On", "Up", "Right") for a in "XYZ"] + ["Day", "Dusk", "Heart", "HeartR", "HeartG", "High", "Flash", "Gain", "Near"]


def _grey(im):
    """The same with next to no colour: what the Nexus makes is black, and nothing else."""
    a = np.asarray(im.convert("RGBA")).astype(np.float64)
    l = a[..., :3] @ (.30, .59, .11)
    a[..., :3] = a[..., :3] * .15 + np.dstack([l * .97, l * .985, l * 1.05]) * .85
    return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA")


def pictures():
    for name, img in (("iron", _grey(iron_texture())), ("rune", rune_texture()), ("ink", ink_texture()), ("glow", glow_texture()), ("halo", halo_texture()),
                      ("guard", guard_texture()), ("facet", facet_texture()), ("white", Image.new("RGBA", (4, 4), (255, 255, 255, 255)))):
        g.save(img, D + name + ".png")
    g.save(icon(), "textures/gui/spell_icons/nexus_appropriation.png")
    from umbra_assets import _picture_shader
    _picture_shader("nexus_dark", DARK_FSH % "".join(f"uniform float {n};\n" for n in DARK), DARK, True)


def main():
    pictures()
    write_sounds()


if __name__ == "__main__":
    main()
