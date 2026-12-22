#!/usr/bin/env python3
"""Illusion Magic's art and sounds: its letters of light and the great seal, the closed eye, the splinters, the wheel one
chooses a mirage or a sound on, the twelve spell icons, the Codex of the Reflection, its affinity ring, and its sounds
(voices among them that are no one's: made here from a buzz and filters), all from scratch.
Called by gen_assets.py (run that one, or this file alone; needs ffmpeg with libvorbis for the sounds). Original art,
INSPIRED by the pictures and the brief the user gave (green and gold, a great ring of runes over one's head); nothing is
copied from them.
"""
import json
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import codex_kit as ck
import gen_assets as g
from alphard_assets import _tile_noise
from umbra_assets import RATE, _band, _done, _grid, _hall, _high, _img, _low, _noise, _shape, _t, write_ogg

DIR = "textures/entity/illusion/"
EMERALD, DEEP, LEAF, PALE = (53, 232, 144, 255), (10, 62, 44, 255), (24, 134, 88, 255), (214, 255, 232, 255)
GOLD, OLD_GOLD, STRAW = (246, 198, 92, 255), (150, 100, 34, 255), (255, 238, 176, 255)
NIGHT = (8, 26, 22, 255)


# ---------------------------------------------------------------- light

def _light(mask, blur, halo):
    """White lines with a glow round them, to be tinted and added."""
    line = np.asarray(mask, float) / 255
    v = np.clip(line + np.asarray(mask.filter(ImageFilter.GaussianBlur(blur)), float) / 255 * halo, 0, 1)
    return _img(np.dstack([v * 255] * 3))


def _letter(d, at, rng, w):
    """A letter no one ever wrote: a stem, a few strokes off it, an arc or a point. {at}: from its own frame to the picture."""
    lines = [[(0, -1), (0, 1)]]
    side = rng.choice([-1, 1])
    y = rng.uniform(-.6, .1)
    lines.append([(0, y), (side * .62, y + rng.choice([-.45, .45]))])
    y = rng.uniform(-.1, .6)
    lines.append([(0, y), (-side * .62, y + rng.choice([-.45, .45]))])
    if rng.random() < .45:
        yy = rng.choice([-1, 1])
        lines.append([(-.5, yy), (.5, yy)])
    if rng.random() < .35:
        lines.append([(math.cos(a) * .42, math.sin(a) * .42) for a in np.linspace(0, 2 * math.pi, 17)])
    for pts in lines:
        d.line([at(*p) for p in pts], fill=255, width=w, joint="curve")


def letters(w=1024, h=128, seed=6100):
    """A band of sixteen letters between two lines, tiling across."""
    img = Image.new("L", (w, h), 0)
    d = ImageDraw.Draw(img)
    rng = np.random.default_rng(seed)
    for k in range(16):
        cx = (k + .5) * w / 16
        _letter(d, lambda x, y, cx=cx: (cx + x * 21, h / 2 - y * 32), rng, 6)
    for y, t in ((9, 4), (h - 10, 4), (19, 2), (h - 20, 2)):
        d.line((0, y, w, y), fill=255 if t == 4 else 170, width=t)
    return _light(img, 7, .75)


def seal(size=1024, seed=6120):
    """The heart of the great ring: stars laid over one another, small circles of letters, an open eye in the middle."""
    S, c = size, size / 2
    img = Image.new("L", (S, S), 0)
    d = ImageDraw.Draw(img)
    rng = np.random.default_rng(seed)

    def circle(r, w, x=0, y=0, fill=255):
        d.ellipse((c + x - r * c, c + y - r * c, c + x + r * c, c + y + r * c), outline=fill, width=w)

    for r, w in ((.97, 7), (.93, 3), (.80, 3), (.52, 3), (.49, 6)):
        circle(r, w)
    for k in range(44):
        a = k / 44 * 2 * math.pi

        def at(x, y, a=a):
            rr, aa = .865 * c + y * 21, a + x * 15 / (.865 * c)
            return c + math.cos(aa) * rr, c + math.sin(aa) * rr
        _letter(d, at, rng, 5)
    for n, turn in ((5, 0), (5, math.pi), (8, .2)):
        step = 2 if n == 5 else 3
        pts = [(c + math.cos(turn - math.pi / 2 + 2 * math.pi * k * step / n) * .80 * c, c + math.sin(turn - math.pi / 2 + 2 * math.pi * k * step / n) * .80 * c) for k in range(n + 1)]
        d.line(pts, fill=255 if n == 5 else 130, width=5 if n == 5 else 2, joint="curve")
    for k in range(10):
        a = math.pi / 2 + 2 * math.pi * k / 10
        x, y = math.cos(a) * .66 * c, math.sin(a) * .66 * c
        d.ellipse((c + x - .075 * c, c + y - .075 * c, c + x + .075 * c, c + y + .075 * c), fill=0)
        circle(.075, 4, x, y)
        _letter(d, lambda u, v, x=x, y=y: (c + x + u * 17, c + y - v * 22), rng, 4)
    d.ellipse((c - .48 * c, c - .48 * c, c + .48 * c, c + .48 * c), fill=0)
    # The eye
    for s in (-1, 1):
        pts = [(c + t * .42 * c, c + s * .20 * c * math.cos(t * math.pi / 2) ** .8) for t in np.linspace(-1, 1, 49)]
        d.line(pts, fill=255, width=7, joint="curve")
    circle(.17, 6), circle(.075, 5)
    for k in range(24):
        a = k / 24 * 2 * math.pi
        d.line((c + math.cos(a) * .085 * c, c + math.sin(a) * .085 * c, c + math.cos(a) * .155 * c, c + math.sin(a) * .155 * c), fill=190, width=3)
    for k in range(-4, 5):
        a = -math.pi / 2 + k * .24
        for s in (-1, 1):
            d.line((c + math.cos(a) * .27 * c, c + s * math.sin(a) * .27 * c, c + math.cos(a) * (.43 - .02 * abs(k)) * c, c + s * math.sin(a) * (.43 - .02 * abs(k)) * c), fill=220, width=4)
    return _light(img, 9, .8)


def shut_eye(size=256):
    """An eye closed on what it should have seen: gold lids, green light."""
    S = size * 4
    img = Image.new("L", (S, S), 0)
    d = ImageDraw.Draw(img)
    c = S / 2

    def lid(t, k):
        return c + t * .40 * S, c - .06 * S + k * .15 * S * math.cos(t * math.pi / 2) ** .8

    d.line([lid(t, 1) for t in np.linspace(-1, 1, 60)], fill=255, width=int(.042 * S), joint="curve")
    d.line([lid(t, -.55) for t in np.linspace(-.9, .9, 60)], fill=140, width=int(.016 * S), joint="curve")
    for k in range(-3, 4):
        t = k * .27
        x, y = lid(t, 1)
        d.line((x, y, x + t * .16 * S, y + (.17 - .035 * abs(k)) * S), fill=255, width=int(.026 * S))
    line = np.asarray(img.resize((size, size), Image.LANCZOS), float) / 255
    halo = np.asarray(img.filter(ImageFilter.GaussianBlur(.035 * S)).resize((size, size), Image.LANCZOS), float) / 255
    out = line[..., None] * np.array([255, 214, 120.]) + halo[..., None] * np.array([40, 205, 120.]) * 1.3
    return _img(out)


def shard(size=64):
    """A splinter: a lopsided sliver of light, its edges bright, a facet across."""
    S = size * 4
    img = Image.new("L", (S, S), 0)
    d = ImageDraw.Draw(img)
    pts = [(.16 * S, .84 * S), (.34 * S, .22 * S), (.62 * S, .10 * S), (.86 * S, .66 * S)]
    d.polygon(pts, fill=70)
    d.polygon([pts[0], pts[1], (.56 * S, .60 * S)], fill=130)
    d.line(pts + [pts[0]], fill=255, width=int(.035 * S), joint="curve")
    d.line([pts[1], (.56 * S, .60 * S), pts[3]], fill=190, width=int(.02 * S))
    d.line([(.56 * S, .60 * S), pts[0]], fill=190, width=int(.02 * S))
    return _light(img.resize((size, size), Image.LANCZOS), 2.5, .5)


def wave(w=256, h=64, seed=6140):
    """A ripple in the air: soft, brightest at its front, in uneven threads (tiles across)."""
    n = _tile_noise(256, 6, seed, 4)[:h, :w]
    m = _tile_noise(256, 14, seed + 1, 3)[:h, :w]
    y = np.linspace(0, 1, h)[:, None]
    front = np.exp(-((y - .86) / .05) ** 2) * (.7 + .6 * n) + np.exp(-((y - .62) / .10) ** 2) * .30 * m
    tail = np.clip((y - .1) / .76, 0, 1) ** 2.4 * (y < .87) * (.16 + .55 * np.clip(n - .4, 0, 1))
    v = np.clip(front + tail, 0, 1) * np.clip((1 - y) / .06, 0, 1)
    return _img(np.dstack([v * 255] * 3))


# ---------------------------------------------------------------- the wheel of choice

def wheel():
    S, Q = 128, 512
    x, y = _grid(Q, Q)
    r = np.hypot(x, y)
    n = np.asarray(Image.fromarray((_tile_noise(256, 5, 6160, 5) * 255).astype(np.uint8)).resize((Q, Q), Image.BICUBIC), float) / 255
    vein = np.exp(-((n - .5) / .025) ** 2)

    def disc(lit):
        a = np.clip((.80 - r) / .012, 0, 1)
        stone = np.array([10, 44, 32.]) + (n * .8 + .5 * (1 - r))[..., None] * np.array([16, 70, 46.]) * (1.75 if lit else 1) + vein[..., None] * np.array([40, 90, 62.]) * .5
        rim = np.exp(-((r - .75) / .028) ** 2)
        sheen = (.62 + .38 * np.clip(-(x + y) / np.maximum(r, .01) * .7, -1, 1))[..., None]
        rgb = stone * (1 - rim[..., None]) + np.array([246, 198, 92.]) * rim[..., None] * sheen * (1.12 if lit else .82)
        thin = np.exp(-((r - .655) / .010) ** 2)[..., None]
        rgb = rgb * (1 - thin * .8) + np.array([90, 230, 150.]) * thin * .8
        alpha = a * 255
        if lit:
            halo = np.exp(-((r - .78) / .09) ** 2) * .75 * np.clip((1 - r) / .08, 0, 1)
            rgb = rgb * a[..., None] + np.array([110, 255, 180.]) * (1 - a[..., None])
            alpha = np.maximum(alpha, halo * 255)
        return _img(rgb, alpha).resize((S, S), Image.LANCZOS)

    def of_light(mask, rgb):
        line = np.asarray(mask, float) / 255
        halo = np.asarray(mask.filter(ImageFilter.GaussianBlur(9)), float) / 255
        return _img(np.ones((Q, Q, 3)) * np.array(rgb, float), np.clip(line + halo * .55, 0, 1) * 255).resize((S * 2, S * 2), Image.LANCZOS)

    ring = Image.new("L", (Q, Q), 0)
    d = ImageDraw.Draw(ring)
    c, rng = Q / 2, np.random.default_rng(6170)
    for rr, w in ((.97, 4), (.80, 3)):
        d.ellipse((c - rr * c, c - rr * c, c + rr * c, c + rr * c), outline=255, width=w)
    for k in range(28):
        a = k / 28 * 2 * math.pi

        def at(u, v, a=a):
            q, aa = .885 * c + v * 14, a + u * 11 / (.885 * c)
            return c + math.cos(aa) * q, c + math.sin(aa) * q
        _letter(d, at, rng, 4)
    heart = Image.new("L", (Q, Q), 0)
    d = ImageDraw.Draw(heart)
    for turn in (0, math.pi / 4):
        d.line([(c + math.cos(turn + k * math.pi / 2) * .91 * c, c + math.sin(turn + k * math.pi / 2) * .91 * c) for k in range(5)], fill=255, width=6, joint="curve")
    d.ellipse((c - .93 * c, c - .93 * c, c + .93 * c, c + .93 * c), outline=255, width=6)
    d.ellipse((c - .42 * c, c - .42 * c, c + .42 * c, c + .42 * c), outline=255, width=5)
    return {"plate": disc(False), "plate_lit": disc(True), "ring": of_light(ring, (246, 206, 110)), "heart": of_light(heart, (80, 240, 156))}


# ---------------------------------------------------------------- icons

BG, DARK = (18, 74, 54), (6, 22, 20)


def _figure(S, x, y, h, fill, edge=None, w=.03, arms=0.0):
    """Someone in a long coat, feet at (x, y), {h} high; {arms}: out from their sides."""
    img = Image.new("RGBA", (int(S), int(S)), (0, 0, 0, 0))
    m = Image.new("L", img.size, 0)
    d = ImageDraw.Draw(m)

    def p(u, v):
        return (x + u * h) * S, (y - v * h) * S
    d.ellipse(p(-.125, 1.0) + p(.125, .75), fill=255)
    d.polygon([p(-.07, .78), p(.07, .78), p(.17, .70), p(.13, .42), p(.23, .0), p(.03, .0), p(0, .22), p(-.03, .0), p(-.23, .0), p(-.13, .42), p(-.17, .70)], fill=255)
    for s in (-1, 1):
        d.line([p(s * .13, .66), p(s * (.20 + .12 * arms), .50 + .10 * arms), p(s * (.20 + .26 * arms), .34 + .34 * arms)], fill=255, width=max(1, int(.085 * h * S)), joint="curve")
    if edge:
        img.paste(Image.new("RGBA", img.size, edge), (0, 0), m.filter(ImageFilter.MaxFilter(int(w * S) // 2 * 2 + 1)))
    if fill:
        img.paste(Image.new("RGBA", img.size, fill), (0, 0), m)
    return img, m


def _put(img, layer, alpha=1.0):
    a = np.asarray(layer, float).copy()
    a[..., 3] *= alpha
    img.alpha_composite(Image.fromarray(a.astype(np.uint8), "RGBA"))


def _icon(draw):
    return ck.icon(draw, BG, DARK)


def doppel_icon():
    def draw(d, img, S):
        g.glow_spot(img, .68 * S, .5 * S, .42 * S, EMERALD, .8)
        _put(img, _figure(S, .69, .95, .84, LEAF, EMERALD, .045)[0], .80)
        _put(img, _figure(S, .33, .97, .90, GOLD, NIGHT, .05)[0])
    return _icon(draw)


def disguise_icon():
    def draw(d, img, S):
        def face(k):
            pts = [(.5 + .34 * math.cos(a) * (1 if math.sin(a) < 0 else 1 - .45 * math.sin(a) ** 2), .47 + (.36 if math.sin(a) < 0 else .46) * math.sin(a)) for a in np.linspace(0, 2 * math.pi, 60)]
            return [((.5 + (px - .5) * k) * S, (.47 + (py - .47) * k) * S) for px, py in pts]
        d.polygon(face(1.13), fill=NIGHT)
        d.polygon(face(1), fill=GOLD)
        half = Image.new("L", img.size, 0)
        ImageDraw.Draw(half).polygon(face(1), fill=255)
        ImageDraw.Draw(half).polygon([(0, 0), (.56 * S, 0), (.44 * S, .30 * S), (.55 * S, .55 * S), (.45 * S, S), (0, S)], fill=0)
        img.paste(Image.new("RGBA", img.size, LEAF), (0, 0), half)
        for s, c in ((-1, NIGHT), (1, PALE)):
            d.polygon([((.5 + s * u) * S, v * S) for u, v in ((.06, .47), (.15, .37), (.26, .41), (.17, .50))], fill=c)
        d.line([(.56 * S, .07 * S), (.44 * S, .30 * S), (.55 * S, .55 * S), (.45 * S, .93 * S)], fill=NIGHT, width=int(.045 * S), joint="curve")
        d.arc((.33 * S, .54 * S, .67 * S, .78 * S), 25, 155, fill=NIGHT, width=int(.045 * S))
    return _icon(draw)


def mirage_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .42 * S, .5 * S, GOLD, .7)
        # A chest that hangs in the heat over nothing
        d.rectangle((.17 * S, .20 * S, .83 * S, .66 * S), fill=(122, 80, 36, 255), outline=NIGHT, width=int(.045 * S))
        d.rectangle((.17 * S, .20 * S, .83 * S, .38 * S), fill=(168, 112, 50, 255), outline=NIGHT, width=int(.045 * S))
        for x in (.25, .70):
            d.rectangle((x * S, .22 * S, (x + .055) * S, .64 * S), fill=GOLD)
        d.rectangle((.44 * S, .32 * S, .56 * S, .48 * S), fill=STRAW, outline=NIGHT, width=int(.03 * S))
        for k, y in enumerate((.76, .87, .97)):
            pts = [(t * S, (y + .028 * math.sin(t * 17 + k * 2)) * S) for t in np.linspace(.06 + .1 * k, .94 - .1 * k, 40)]
            d.line(pts, fill=EMERALD if k != 1 else PALE, width=int(.045 * S), joint="curve")
    return _icon(draw)


def vanish_icon():
    def draw(d, img, S):
        fig, m = _figure(S, .5, .96, .92, EMERALD, NIGHT, .05)
        a = np.asarray(fig).copy()
        rng = np.random.default_rng(5)
        cell = max(1, int(S / 14))
        n = int(S / cell) + 1
        # From the feet it stands; to the right and up, it is gone in squares
        for i in range(n):
            for j in range(n):
                gone = (i / n - .30) * 1.3 + (1 - j / n - .35) * .8
                if rng.random() < gone:
                    a[j * cell:(j + 1) * cell, i * cell:(i + 1) * cell, 3] = 0
        img.alpha_composite(Image.fromarray(a, "RGBA"))
        for x, y, s in ((.72, .20, .07), (.84, .34, .05), (.78, .52, .06), (.90, .16, .04), (.66, .07, .05), (.91, .60, .035)):
            d.rectangle((x * S, y * S, (x + s) * S, (y + s) * S), fill=GOLD)
    return _icon(draw)


def reality_icon():
    def draw(d, img, S):
        dome = Image.new("L", img.size, 0)
        ImageDraw.Draw(dome).pieslice((.06 * S, .10 * S, .94 * S, 1.42 * S), 180, 360, fill=255)
        sky = Image.new("RGBA", img.size, (0, 0, 0, 0))
        q = ImageDraw.Draw(sky)
        for k in range(24):
            t = k / 23
            q.rectangle((0, (.1 + .68 * t) * S, S, (.1 + .68 * (t + .05)) * S), fill=tuple(int(a0 + (b0 - a0) * t) for a0, b0 in zip((16, 92, 92), (255, 176, 84))) + (255,))
        q.ellipse((.36 * S, .38 * S, .64 * S, .66 * S), fill=STRAW)
        for x in (.22, .78):
            q.rectangle(((x - .05) * S, .30 * S, (x + .05) * S, .80 * S), fill=PALE)
            q.rectangle(((x - .085) * S, .30 * S, (x + .085) * S, .36 * S), fill=GOLD)
        img.paste(sky, (0, 0), dome)
        d.arc((.06 * S, .10 * S, .94 * S, 1.42 * S), 180, 360, fill=EMERALD, width=int(.06 * S))
        d.rectangle((.02 * S, .76 * S, .98 * S, .86 * S), fill=GOLD, outline=NIGHT, width=int(.03 * S))
    return _icon(draw)


def distortion_icon():
    def draw(d, img, S):
        for k, (w, c) in enumerate(((.13, NIGHT), (.075, EMERALD))):
            for arm in range(2):
                pts = []
                for t in np.linspace(0, 1, 70):
                    a, r = arm * math.pi + t * 3.9, .05 + .42 * t ** .85
                    pts.append(((.5 + math.cos(a) * r) * S, (.5 + math.sin(a) * r) * S))
                d.line(pts, fill=(GOLD if arm and k else c), width=int(w * S), joint="curve")
        g.glow_spot(img, .5 * S, .5 * S, .2 * S, PALE, 1)
    return _icon(draw)


def sound_icon():
    def draw(d, img, S):
        # Lips no one has, and what they say
        _put(img, _figure(S, .25, 1.02, .98, (18, 92, 64, 255), EMERALD, .035)[0], .75)
        for k, r in enumerate((.17, .32, .47)):
            box = ((.38 - r) * S, (.42 - r) * S, (.38 + r) * S, (.42 + r) * S)
            d.arc(box, -48, 48, fill=NIGHT, width=int(.11 * S))
            box = ((.38 - r + .012) * S, (.42 - r + .012) * S, (.38 + r - .012) * S, (.42 + r - .012) * S)
            d.arc(box, -44, 44, fill=GOLD if k != 1 else STRAW, width=int(.065 * S))
    return _icon(draw)


def blind_icon():
    def draw(d, img, S):
        def lid(t, k):
            return (.5 + t * .43) * S, (.44 + k * .19 * math.cos(t * math.pi / 2) ** .8) * S
        for w, c in ((.17, NIGHT), (.09, GOLD)):
            d.line([lid(t, 1) for t in np.linspace(-1, 1, 40)], fill=c, width=int(w * S), joint="curve")
            for k in range(-2, 3):
                x, y = lid(k * .38, 1)
                d.line((x, y, x + k * .07 * S, y + (.24 - .035 * abs(k)) * S), fill=c, width=int(w * .75 * S))
        d.line([lid(t, -.55) for t in np.linspace(-.85, .85, 40)], fill=EMERALD, width=int(.05 * S), joint="curve")
    return _icon(draw)


def projection_icon():
    def draw(d, img, S):
        beam = Image.new("RGBA", img.size, (0, 0, 0, 0))
        ImageDraw.Draw(beam).polygon([(.30 * S, .88 * S), (.70 * S, .88 * S), (.86 * S, .02 * S), (.14 * S, .02 * S)], fill=(60, 220, 140, 70))
        img.alpha_composite(beam)
        fig = _figure(S, .5, .86, .80, EMERALD, PALE, .03)[0]
        a = np.asarray(fig).copy()
        step = max(2, int(S / 11))
        for y in range(0, a.shape[0], step):
            a[y:y + step // 3, :, 3] = (a[y:y + step // 3, :, 3] * .35).astype(np.uint8)
        img.alpha_composite(Image.fromarray(a, "RGBA"))
        d.ellipse((.18 * S, .80 * S, .82 * S, .97 * S), outline=NIGHT, width=int(.10 * S))
        d.ellipse((.20 * S, .82 * S, .80 * S, .95 * S), outline=GOLD, width=int(.055 * S))
    return _icon(draw)


def reflections_icon():
    def draw(d, img, S):
        for x, y, h, c, e, k in ((.14, .80, .56, LEAF, EMERALD, .75), (.86, .80, .56, LEAF, EMERALD, .75), (.31, .88, .70, EMERALD, NIGHT, .9), (.69, .88, .70, EMERALD, NIGHT, .9), (.5, .98, .88, GOLD, NIGHT, 1)):
            _put(img, _figure(S, x, y, h, c, e, .035)[0], k)
    return _icon(draw)


def echo_icon():
    def draw(d, img, S):
        for x, k, c, e in ((.80, .45, LEAF, EMERALD), (.62, .70, LEAF, EMERALD), (.32, 1, GOLD, NIGHT)):
            _put(img, _figure(S, x, .95, .84, c, e, .04, 1.0 if c == GOLD else .8)[0], k)
        for k, r in enumerate((.30, .40, .50)):
            d.arc(((.32 - r) * S, (.42 - r) * S, (.32 + r) * S, (.42 + r) * S), -30, 24, fill=STRAW, width=int(.028 * S))
    return _icon(draw)


def master_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .24 * S, .55 * S, EMERALD, 1)
        for x, h in ((.16, .40), (.84, .40)):
            _put(img, _figure(S, x, .97, h, LEAF, EMERALD, .03)[0], .85)
        _put(img, _figure(S, .5, .99, .54, GOLD, NIGHT, .05, .9)[0])
        for w, c in ((.13, NIGHT), (.075, EMERALD)):
            d.ellipse((.03 * S, .04 * S, .97 * S, .42 * S), outline=c, width=int(w * S))
        for k in range(8):
            a = (k + .5) / 8 * 2 * math.pi
            x, y = .5 + math.cos(a) * .43, .23 + math.sin(a) * .155
            d.ellipse(((x - .035) * S, (y - .035) * S, (x + .035) * S, (y + .035) * S), fill=STRAW)
        d.ellipse((.40 * S, .19 * S, .60 * S, .27 * S), fill=GOLD)
    return _icon(draw)


ICONS = (("doppelganger", doppel_icon), ("disguise", disguise_icon), ("mirage", mirage_icon), ("vanishing_act", vanish_icon), ("false_reality", reality_icon),
         ("distortion", distortion_icon), ("phantom_sound", sound_icon), ("blind_spot", blind_icon), ("remote_projection", projection_icon),
         ("multiple_reflections", reflections_icon), ("echo", echo_icon), ("master_of_illusions", master_icon))


def distorted_effect():
    S = 144
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    for w, c in ((.16, NIGHT), (.09, EMERALD)):
        for arm in range(2):
            pts = [((.5 + math.cos(arm * math.pi + t * 3.6) * (.05 + .38 * t)) * S, (.5 + math.sin(arm * math.pi + t * 3.6) * (.05 + .38 * t)) * S) for t in np.linspace(0, 1, 60)]
            d.line(pts, fill=GOLD if arm and w < .1 else c, width=int(w * S), joint="curve")
    return img.resize((18, 18), Image.LANCZOS)


def _cover(d, img, W, H):
    # A face, half gold and half green, in a ring of gold: which is the mask?
    k = 8
    big = Image.new("RGBA", (W * k, H * k), (0, 0, 0, 0))
    q = ImageDraw.Draw(big)
    cx, cy, R = W * k / 2, H * k / 2, H * k * .36
    q.ellipse((cx - R * 1.12, cy - R * 1.12, cx + R * 1.12, cy + R * 1.12), outline=GOLD, width=int(R * .10))
    q.ellipse((cx - R * .98, cy - R * .98, cx + R * .98, cy + R * .98), outline=OLD_GOLD, width=int(R * .05))
    for i in range(16):
        a = i / 16 * 2 * math.pi
        q.line((cx + math.cos(a) * R * 1.18, cy + math.sin(a) * R * 1.18, cx + math.cos(a) * R * 1.32, cy + math.sin(a) * R * 1.32), fill=GOLD, width=int(R * .07))
    face = [(cx + R * .56 * math.cos(a), cy - R * .06 + R * (.60 if math.sin(a) < 0 else .74) * math.sin(a)) for a in np.linspace(0, 2 * math.pi, 50)]
    q.polygon(face, fill=GOLD)
    m = Image.new("L", big.size, 0)
    ImageDraw.Draw(m).polygon(face, fill=255)
    ImageDraw.Draw(m).rectangle((0, 0, cx, H * k), fill=0)
    big.paste(Image.new("RGBA", big.size, EMERALD), (0, 0), m)
    for s, c in ((-1, DEEP), (1, PALE)):
        q.ellipse((cx + s * R * .27 - R * .13, cy - R * .16 - R * .08, cx + s * R * .27 + R * .13, cy - R * .16 + R * .08), fill=c)
    q.arc((cx - R * .28, cy + R * .06, cx + R * .28, cy + R * .42), 20, 160, fill=DEEP, width=int(R * .08))
    img.alpha_composite(big.resize((W, H), Image.LANCZOS))


# ---------------------------------------------------------------- sounds

def _env(t, at, rise, fall):
    s = np.clip(t - at, 0, None)
    return np.clip(s / rise, 0, 1) * np.exp(-np.clip(s - rise, 0, None) / fall) * (t >= at)


def _glass(sec, at, seed, n=14, lo=1500, hi=6200, spread=.16, long=.22):
    """Small bells of glass, one after the other."""
    rng = np.random.default_rng(seed)
    t = _t(sec)
    out = np.zeros_like(t)
    for _ in range(n):
        a, f = at + rng.random() * spread, lo * (hi / lo) ** rng.random()
        s = np.clip(t - a, 0, None)
        out += (np.sin(2 * np.pi * f * s) + .4 * np.sin(2 * np.pi * f * 2.76 * s)) * np.exp(-s / (long * (.4 + rng.random()))) * (t >= a) * (.3 + .7 * rng.random())
    return out / math.sqrt(n)


def _chord(sec, notes, rise, fall, seed, at=0.0, shimmer=5.0):
    """A held chord of soft voices, each slightly out with itself."""
    t = _t(sec)
    rng = np.random.default_rng(seed)
    out = np.zeros_like(t)
    for f in notes:
        for k in range(3):
            ph, det = rng.random() * 7, 1 + (rng.random() - .5) * .006
            out += np.sin(2 * np.pi * f * det * t + ph + .5 * np.sin(2 * np.pi * shimmer * (1 + .1 * k) * t)) / 3
    return out / len(notes) * _env(t, at, rise, fall)


def _swept(sec, f0, f1, seed, wide=.5):
    """Air whose pitch runs from f0 to f1."""
    t = _t(sec)
    n = _noise(sec, seed)
    out = np.zeros_like(t)
    steps = 24
    for i in range(steps):
        u = i / (steps - 1)
        f = f0 * (f1 / f0) ** u
        w = np.clip(1 - np.abs(t / sec * (steps - 1) - i), 0, 1)
        out += _band(n, f * (1 - wide * .5), f * (1 + wide * .5)) * w
    return out / (np.abs(out).max() + 1e-9)


def _formants(buzz, points, sec):
    """A buzz shaped as a mouth would: {points}: (at, (f1, f2, f3))."""
    t = _t(sec)
    out = np.zeros_like(t)
    times = [p[0] for p in points]
    for i, (_, fs) in enumerate(points):
        v = _shape(buzz, lambda f, fs=fs: sum(k / (1 + ((f - fc) / bw) ** 2) for fc, bw, k in zip(fs, (90, 130, 200), (1, .62, .34))))
        w = np.interp(t, times, [1.0 if j == i else 0.0 for j in range(len(points))])
        out += v * w
    return out


def _buzz(pitch, seed, breath=.04):
    """What a throat makes, its pitch as given at each sample."""
    rng = np.random.default_rng(seed)
    n = len(pitch)
    wander = _low(rng.standard_normal(n), 9) * 3.2
    ph = np.cumsum(pitch * (1 + .012 * wander)) / RATE
    saw = (ph % 1) * 2 - 1
    return _low(saw, 2600, 1) + rng.standard_normal(n) * breath


def sound_double():
    """1.4 s: a breath drawn, a soft double knock as one becomes two, glass."""
    sec = 1.4
    t = _t(sec)
    x = _swept(sec, 500, 2600, 6200) * np.sin(np.pi * np.clip(t / .55, 0, 1)) * .7
    for at, f in ((.42, 98), (.52, 131)):
        s = np.clip(t - at, 0, None)
        x += np.sin(2 * np.pi * (f * s + 18 * (1 - np.exp(-s / .03)))) * np.exp(-s / .11) * (t >= at)
    x += _glass(sec, .45, 6201, 10, spread=.25) * .6 + _chord(sec, (392, 587, 784), .1, .35, 6202, .42) * .35
    return _done(_hall(x, .9, 6203, .22, 6000), .85)


def sound_mask():
    """1.2 s: silk drawn over a face, then it settles: one low bell."""
    sec = 1.2
    t = _t(sec)
    x = _swept(sec, 3800, 900, 6210, .7) * np.exp(-((t - .28) / .16) ** 2) + _swept(sec, 1200, 4200, 6211, .5) * np.exp(-((t - .62) / .12) ** 2) * .6
    for k, f in enumerate((262, 524, 733, 1108)):
        s = np.clip(t - .66, 0, None)
        x += np.sin(2 * np.pi * f * s) * np.exp(-s / (.30 / (1 + k * .5))) * (t >= .66) * (.5 / (1 + k))
    return _done(_hall(x, .7, 6212, .2, 5200), .8)


def sound_mirage():
    """2 s: heat over sand: a shimmer that rises and does not quite stay in tune."""
    sec = 2.0
    t = _t(sec)
    x = _chord(sec, (440, 554, 659, 988), .5, .7, 6220, 0, 6.5) + _chord(sec, (1318, 1661), .7, .5, 6221, .2, 9) * .35
    x += _swept(sec, 700, 3400, 6222, .35) * np.sin(np.pi * t / sec) * .35 + _glass(sec, .5, 6223, 16, 2200, 7200, .9) * .35
    return _done(_hall(x, 1.1, 6224, .28, 6500), .8)


def sound_vanish():
    """1.1 s: a rush of air closing on where someone was, a pop of nothing, sparkles."""
    sec = 1.1
    t = _t(sec)
    x = _swept(sec, 600, 5200, 6230, .6) * np.clip(t / .34, 0, 1) ** 2.4 * (t < .36)
    s = np.clip(t - .35, 0, None)
    x += np.sin(2 * np.pi * (150 * s + 12 * (1 - np.exp(-s / .015)))) * np.exp(-s / .06) * (t >= .35) * .9
    x += _glass(sec, .37, 6231, 18, 2500, 8000, .3, .16) * .6 + _high(_noise(sec, 6232), 5000) * np.exp(-s / .12) * (t >= .35) * .08
    return _done(_hall(x, .8, 6233, .2, 7000), .85)


def sound_reality():
    """3.4 s: the world folded away: a deep swell, a choir of no one, one great soft bell."""
    sec = 3.4
    t = _t(sec)
    x = np.sin(2 * np.pi * np.cumsum(46 + 18 * np.clip(t / 1.5, 0, 1)) / RATE) * np.sin(np.pi * np.clip(t / 2.6, 0, 1)) * .9
    buzz = sum(_buzz(np.full(len(t), f), 6240 + i, .02) for i, f in enumerate((196, 247, 294, 392)))
    x += _formants(buzz, [(0, (300, 800, 2300)), (1.2, (640, 1100, 2500)), (3.4, (330, 760, 2200))], sec) * _env(t, .25, 1.0, .9) * .5
    x += _swept(sec, 300, 2400, 6244, .5) * np.exp(-((t - .9) / .45) ** 2) * .5
    for k, f in enumerate((130.8, 261.6, 311, 523, 784)):
        s = np.clip(t - 1.15, 0, None)
        x += np.sin(2 * np.pi * f * s) * np.exp(-s / (1.1 / (1 + .5 * k))) * (t >= 1.15) * (.6 / (1 + k * .6))
    return _done(_hall(x, 1.8, 6245, .34, 5200), .9)


def sound_warp():
    """1.5 s: a string drawn out of tune, up and down at once."""
    sec = 1.5
    t = _t(sec)
    x = np.zeros_like(t)
    for f, d in ((220, .7), (224, -.6), (440, .45), (330, -.4)):
        x += np.sin(2 * np.pi * np.cumsum(f * 2 ** (d * np.sin(2 * np.pi * 1.7 * t) * np.exp(-t / .9))) / RATE)
    x = x * _env(t, 0, .05, .5) * .4 + _swept(sec, 2800, 260, 6250, .4) * np.exp(-t / .4) * .8
    return _done(_hall(x, .9, 6251, .24, 4800), .85)


def sound_voice():
    """1.7 s: someone says something, in no tongue, not near enough to make it out."""
    sec = 1.7
    t = _t(sec)
    beats = [(.05, .20, 118, (520, 1100, 2400)), (.27, .13, 126, (330, 1900, 2600)), (.44, .24, 112, (620, 980, 2350)), (.74, .12, 121, (300, 2100, 2800)), (.90, .15, 108, (430, 820, 2250)), (1.10, .34, 98, (570, 1250, 2450))]
    pitch = np.interp(t, [b[0] for b in beats] + [1.6], [b[2] for b in beats] + [84.])
    loud = np.zeros_like(t)
    for at, long, _, _ in beats:
        loud = np.maximum(loud, np.clip((t - at) / .035, 0, 1) * np.clip((at + long - t) / .05, 0, 1))
    pts = [(0, beats[0][3])] + [(b[0] + b[1] * .5, b[3]) for b in beats] + [(sec, beats[-1][3])]
    x = _formants(_buzz(pitch, 6260, .07), pts, sec) * loud
    x /= np.abs(x).max()
    for at in (.24, .72, 1.07):
        x += _band(_noise(sec, int(at * 100)), 2600, 6200) * np.exp(-((t - at) / .022) ** 2) * .10
    return _done(_hall(_low(x, 3000), .6, 6261, .3, 2800), .85)


def sound_scream():
    """1.5 s: a cry, far too high and too long, breaking at the end."""
    sec = 1.5
    t = _t(sec)
    pitch = np.interp(t, [0, .10, .32, .85, 1.15, 1.5], [420, 760, 905, 860, 700, 430.]) * (1 + .018 * np.sin(2 * np.pi * 7.4 * t))
    rough = 1 + .35 * np.sign(np.sin(2 * np.pi * np.cumsum(pitch * .5) / RATE)) * np.clip((t - .5) / .5, 0, 1)
    x = _formants(_buzz(pitch, 6270, .22) * rough, [(0, (700, 1500, 2700)), (.3, (980, 1750, 3100)), (1.0, (900, 1500, 2900)), (sec, (560, 1050, 2500))], sec)
    x = np.tanh(x / np.abs(x).max() * 2.2) * np.clip(t / .05, 0, 1) * np.clip((1.38 - t) / .45, 0, 1)
    return _done(_hall(x, 1.3, 6271, .3, 4200), .9)


def sound_blind():
    """.9 s: a finger to the lips: a hush, and a small bell turned away."""
    sec = .9
    t = _t(sec)
    x = _band(_noise(sec, 6280), 2200, 7000) * np.sin(np.pi * np.clip(t / .5, 0, 1)) ** 2 * .5
    s = np.clip(t - .30, 0, None)
    x += sum(np.sin(2 * np.pi * f * s * (1 - .05 * np.clip(s, 0, 1))) * k for f, k in ((988, .5), (1480, .28), (2217, .14))) * np.exp(-s / .22) * (t >= .30)
    return _done(_hall(x, .7, 6281, .22, 6000), .75)


def sound_project():
    """1.6 s: light thrown far: a rising tone that splits, a hum as it holds."""
    sec = 1.6
    t = _t(sec)
    up = np.cumsum(180 * 2 ** (2.4 * np.clip(t / .6, 0, 1) ** 1.4)) / RATE
    x = (np.sin(2 * np.pi * up) + .5 * np.sin(4 * np.pi * up)) * np.clip(t / .1, 0, 1) * np.exp(-np.clip(t - .55, 0, None) / .12) * .5
    x += _swept(sec, 900, 6000, 6290, .4) * np.exp(-((t - .55) / .16) ** 2) * .7 + _chord(sec, (523, 784, 1047), .08, .45, 6291, .58, 12) * .6 + _glass(sec, .6, 6292, 10, spread=.3) * .4
    return _done(_hall(x, 1.0, 6293, .25, 6500), .85)


def sound_echo():
    """1.7 s: the same soft blow three times, each further off."""
    sec = 1.7
    t = _t(sec)
    x = np.zeros_like(t)
    for k in range(4):
        s = np.clip(t - .05 - .36 * k, 0, None)
        hit = (np.sin(2 * np.pi * 620 * s) + .5 * np.sin(2 * np.pi * 931 * s)) * np.exp(-s / .13) + _band(_noise(sec, 6300), 900, 4200) * np.exp(-s / .05) * .8
        x += _low(hit * (s > 0), 5200 / (1 + k * .9)) * .62 ** k
    return _done(_hall(x, 1.0, 6301, .28, 4200), .85)


def sound_master():
    """4.6 s: the great ring opens: a bell under the ground, a choir that swells, a wheel of light set turning."""
    sec = 4.6
    t = _t(sec)
    x = np.zeros_like(t)
    for k, f in enumerate((65.4, 98, 130.8, 196, 311, 392, 622)):
        x += np.sin(2 * np.pi * f * t + k) * np.exp(-t / (2.2 / (1 + .35 * k))) * (.9 / (1 + .5 * k))
    buzz = sum(_buzz(np.full(len(t), f), 6310 + i, .02) for i, f in enumerate((131, 196, 262, 311, 392, 523)))
    x += _formants(buzz, [(0, (320, 700, 2300)), (1.6, (720, 1150, 2600)), (3.2, (460, 860, 2400)), (sec, (320, 700, 2300))], sec) * np.sin(np.pi * np.clip(t / 4.3, 0, 1)) ** 1.5 * .55
    beat = .5 + .5 * np.sin(2 * np.pi * np.cumsum(2 + 5 * np.clip(t / 2.5, 0, 1)) / RATE)
    x += _swept(sec, 500, 4200, 6316, .4) * beat * np.sin(np.pi * np.clip(t / 4, 0, 1)) * .45 + _glass(sec, 1.2, 6317, 40, 1800, 7200, 2.2, .35) * .5
    s = np.clip(t - 1.5, 0, None)
    x += np.sin(2 * np.pi * np.cumsum(38 + 60 * np.exp(-s / .08)) / RATE) * np.exp(-s / .6) * (t >= 1.5) * 1.2
    return _done(_hall(np.tanh(x * .7), 2.4, 6318, .36, 5600), .92)


def sound_shatter():
    """.9 s: an image breaks: thin glass, all at once, with nothing behind it."""
    sec = .9
    t = _t(sec)
    x = _glass(sec, .01, 6320, 34, 1900, 9000, .05, .12) + _glass(sec, .08, 6321, 26, 2600, 9800, .35, .08) * .6
    x += _high(_noise(sec, 6322), 3500) * np.exp(-t / .035) * .7 + np.sin(2 * np.pi * 210 * t) * np.exp(-t / .05) * .5
    return _done(_hall(x, .6, 6323, .16, 8000), .85)


def sound_miss():
    """.6 s: a blow that goes through nothing: a swish, a soft chime."""
    sec = .6
    t = _t(sec)
    x = _swept(sec, 2600, 700, 6330, .6) * np.exp(-((t - .10) / .06) ** 2) + _glass(sec, .12, 6331, 5, 1800, 4200, .08, .12) * .35
    return _done(_hall(x, .4, 6332, .15, 6000), .7)


SOUNDS = {"double": sound_double, "mask": sound_mask, "mirage": sound_mirage, "vanish": sound_vanish, "reality": sound_reality, "warp": sound_warp, "voice": sound_voice,
          "scream": sound_scream, "blind": sound_blind, "project": sound_project, "echo": sound_echo, "master": sound_master, "shatter": sound_shatter, "miss": sound_miss}


def write_sounds():
    with open(os.path.join(g.ROOT, "sounds.json"), encoding="utf-8") as f:
        events = json.load(f)
    for name, fn in SOUNDS.items():
        write_ogg(fn(), f"sounds/illusion/{name}.ogg")
        events["illusion." + name] = {"subtitle": f"subtitles.arcanes_oublies.illusion.{name}", "sounds": [{"name": f"arcanes_oublies:illusion/{name}"}]}
    g.write_json("sounds.json", events)


def main():
    for name, fn in (("letters", letters), ("ring", seal), ("eye", shut_eye), ("shard", shard), ("wave", wave)):
        g.save(fn(), DIR + name + ".png")
        # Read smoothly: it is light, not blocks
        g.write_json(DIR + name + ".png.mcmeta", {"texture": {"blur": True}})
    for name, img in wheel().items():
        g.save(img, f"textures/gui/illusion/{name}.png")
        g.write_json(f"textures/gui/illusion/{name}.png.mcmeta", {"texture": {"blur": True}})
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    g.save(distorted_effect(), "textures/mob_effect/distorted.png")
    hide = [(6, 26, 20), (12, 46, 34), (20, 72, 52), (34, 104, 74)]
    tex = ck.codex_texture(hide, (246, 198, 92), (150, 100, 34), (53, 232, 144), _cover, 9510)
    ck.write_book("illusion_codex", ck.codex_icon((6, 28, 22), (16, 64, 46), (34, 108, 78), (246, 198, 92), (150, 100, 34), (53, 232, 144)), tex)
    ck.write_ring("illusion", ck.ring((58, 38, 10), (222, 172, 74), (255, 238, 176), (150, 100, 34), (8, 74, 48), (110, 255, 180)))
    write_sounds()


if __name__ == "__main__":
    main()
