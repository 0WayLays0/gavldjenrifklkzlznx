#!/usr/bin/env python3
"""Nightmare's art and sounds: the eight signs of the dead and their circle, the block a drawing becomes, the nine spell icons, the Codex of Black Sleep, its
affinity ring, and its sounds (wet blades, a hunger, bells, sighs, a pen of light, lids that open), all from scratch.
Called by gen_assets.py (run that one, or this file alone; needs ffmpeg with libvorbis for the sounds). Original art,
INSPIRED by the brief the user wrote; nothing is copied. The eyes, the pit, the blood, the dreams are drawn by shaders (shaders/core/nightmare_*).
"""
import json
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import codex_kit as ck
import gen_assets as g
from umbra_assets import RATE, _band, _done, _hall, _high, _low, _noise, _t, write_ogg

DIR = "textures/entity/nightmare/"
LILAC, VIOLET, DEEP, PALE = (176, 150, 255, 255), (108, 74, 196, 255), (46, 30, 92, 255), (232, 224, 255, 255)
BLOOD, WINE, SCARLET, GOLD, ASH = (190, 18, 40, 255), (92, 6, 22, 255), (255, 84, 92, 255), (255, 206, 96, 255), (222, 230, 232, 255)
NIGHT, BLACK = (12, 7, 20, 255), (3, 2, 6, 255)
BG, DARK = (52, 34, 84), (12, 7, 22)
INKS = [(92, 232, 255, 255), (255, 106, 213, 255), (255, 216, 74, 255), (140, 255, 122, 255), (255, 143, 74, 255), (165, 140, 255, 255)]


# ---------------------------------------------------------------- the signs of the dead

def _curve(fn, a, b, n=48):
    return [fn(t) for t in np.linspace(a, b, n)]


def _ink(d, S, pts, w=.030, close=False):
    pts = [(x * S, y * S) for x, y in pts]
    if close:
        pts = pts + pts[:2]
    d.line(pts, fill=255, width=max(1, int(w * S)), joint="curve")
    if not close:
        for x, y in (pts[0], pts[-1]):
            r = w * S / 2
            d.ellipse((x - r, y - r, x + r, y + r), fill=255)


def _circle(d, S, x, y, r, w=.030, fill=None):
    d.ellipse(((x - r) * S, (y - r) * S, (x + r) * S, (y + r) * S), outline=255, width=max(1, int(w * S)), fill=fill)


def _hourglass(d, S):
    _ink(d, S, [(.30, .20), (.70, .20)], .045)
    _ink(d, S, [(.30, .80), (.70, .80)], .045)
    for s in (-1, 1):
        _ink(d, S, _curve(lambda t: (.5 + s * (.022 + .15 * abs(math.sin(t)) ** .8), .5 - .28 * math.sin(t)), -math.pi / 2, math.pi / 2))
    d.polygon([(.41 * S, .77 * S), (.59 * S, .77 * S), (.5 * S, .64 * S)], fill=255)
    _ink(d, S, [(.5, .5), (.5, .64)], .014)


def _candle(d, S):
    _ink(d, S, [(.42, .80), (.42, .48), (.58, .45), (.58, .80)], close=True)
    _ink(d, S, [(.30, .82), (.70, .82)], .045)
    _ink(d, S, [(.5, .46), (.51, .39)], .022)
    # Out: only its smoke
    _ink(d, S, _curve(lambda t: (.51 + .07 * math.sin(t * 2.2) * t / 3, .37 - .075 * t), 0, 2.7), .018)
    _ink(d, S, [(.47, .50), (.47, .60)], .018)


def _moth(d, S):
    for s in (-1, 1):
        _ink(d, S, [(.5, .42), (.5 + s * .16, .26), (.5 + s * .33, .27), (.5 + s * .30, .46), (.5 + s * .13, .53)], close=True)
        _ink(d, S, [(.5, .52), (.5 + s * .13, .54), (.5 + s * .22, .68), (.5 + s * .10, .74)], close=True)
        _circle(d, S, .5 + s * .20, .37, .042, .018)
        _ink(d, S, _curve(lambda t: (.5 + s * (.02 + .10 * t), .34 - .15 * t ** .6), 0, 1, 12), .014)
    d.ellipse((.475 * S, .33 * S, .525 * S, .72 * S), fill=255)


def _poppy(d, S):
    _ink(d, S, _curve(lambda t: (.5 + .05 * math.sin(t * 3), .46 + .38 * t), 0, 1))
    _circle(d, S, .5, .35, .115, .030)
    for k in range(-2, 3):
        _ink(d, S, [(.5 + .035 * k, .235), (.5 + .075 * k, .165)], .020)
    _ink(d, S, [(.41, .235), (.59, .235)], .024)
    for s in (-1, 1):
        _ink(d, S, _curve(lambda t: (.52 + s * .19 * math.sin(t), .74 - .13 * t), 0, 2.2, 20), .022)
    _ink(d, S, [(.5, .27), (.5, .44)], .014)


def _lantern(d, S):
    _circle(d, S, .5, .19, .045, .022)
    _ink(d, S, [(.36, .33), (.5, .24), (.64, .33)], close=True)
    _ink(d, S, [(.38, .34), (.35, .72), (.65, .72), (.62, .34)], close=True)
    _ink(d, S, [(.31, .77), (.69, .77)], .045)
    _ink(d, S, [(.5, .46), (.555, .56), (.5, .645), (.445, .56)], .022, True)


def _coffin(d, S):
    _ink(d, S, [(.42, .16), (.58, .16), (.67, .34), (.59, .84), (.41, .84), (.33, .34)], close=True)
    _circle(d, S, .5, .40, .065, .024)
    d.polygon([(.5 * S, .42 * S), (.455 * S, .60 * S), (.545 * S, .60 * S)], fill=255)


def _willow(d, S):
    _ink(d, S, _curve(lambda t: (.5 + .03 * math.sin(t * 5), .84 - .52 * t), 0, 1), .040)
    for i in range(7):
        s = (i - 3) / 3
        _ink(d, S, _curve(lambda t: (.5 + s * .34 * math.sin(min(t, 1) * 1.5), .30 - .13 * math.sin(t * 2.4) * (1 - .4 * abs(s)) + .42 * max(0, t - .35) ** 1.2 * (1.15 - .4 * abs(s))), 0, 1.15, 26), .018)
    _ink(d, S, [(.34, .85), (.66, .85)], .024)


def _bell(d, S):
    _ink(d, S, [(.5, .20), (.41, .25), (.385, .44), (.33, .62), (.27, .70), (.73, .70), (.67, .62), (.615, .44), (.59, .25)], close=True)
    _circle(d, S, .5, .765, .045, .020, 255)
    _circle(d, S, .5, .155, .040, .020)
    _ink(d, S, [(.53, .34), (.49, .43), (.545, .49), (.50, .58)], .016)


def sigils():
    """512 x 256: eight signs, each in its ring, white on nothing."""
    S = 512
    sheet = Image.new("RGBA", (1024 // 2, 256), (0, 0, 0, 0))
    for i, fn in enumerate((_hourglass, _candle, _moth, _poppy, _lantern, _coffin, _willow, _bell)):
        m = Image.new("L", (S, S), 0)
        d = ImageDraw.Draw(m)
        small = Image.new("L", (S, S), 0)
        fn(ImageDraw.Draw(small), S)
        inner = small.resize((int(S * .72), int(S * .72)), Image.LANCZOS)
        m.paste(inner, (int(S * .14), int(S * .13)))
        _circle(d, S, .5, .5, .47, .018)
        _circle(d, S, .5, .5, .425, .008)
        for k in range(24):
            a = k * math.tau / 24
            r0, r1 = .430, .455 if k % 3 else .465
            d.line(((.5 + math.cos(a) * r0) * S, (.5 + math.sin(a) * r0) * S, (.5 + math.cos(a) * r1) * S, (.5 + math.sin(a) * r1) * S), fill=255, width=int(.012 * S))
        soft = np.maximum(np.asarray(m, float), np.asarray(m.filter(ImageFilter.GaussianBlur(9)), float) * .55)
        a = Image.fromarray(np.clip(soft, 0, 255).astype(np.uint8)).resize((128, 128), Image.LANCZOS)
        img = Image.new("RGBA", (128, 128), (255, 255, 255, 0))
        img.putalpha(a)
        sheet.paste(img, (128 * (i % 4), 128 * (i // 4)))
    return sheet


def circle():
    """512 x 512: the ring the mass is said in: a worn double line, tally marks, tears that hang inward, broken here and there."""
    S = 1024
    m = Image.new("L", (S, S), 0)
    d = ImageDraw.Draw(m)
    _circle(d, S, .5, .5, .485, .006)
    _circle(d, S, .5, .5, .468, .0025)
    _circle(d, S, .5, .5, .402, .004)
    rng = np.random.default_rng(9901)
    for k in range(120):
        a = k * math.tau / 120
        long = .018 if k % 5 else .046
        d.line(((.5 + math.cos(a) * .466) * S, (.5 + math.sin(a) * .466) * S, (.5 + math.cos(a) * (.466 - long)) * S, (.5 + math.sin(a) * (.466 - long)) * S), fill=230, width=3)
    for k in range(24):
        a = (k + .5) * math.tau / 24
        u, v = np.array([math.cos(a), math.sin(a)]), np.array([-math.sin(a), math.cos(a)])
        tip, root = .402 - (.075 if k % 2 else .045), .400
        pts = [u * root - v * .011, u * (tip + .016) - v * .008, u * tip, u * (tip + .016) + v * .008, u * root + v * .011]
        d.line([tuple((.5 + p) * S) for p in pts], fill=235, width=3, joint="curve")
    a = np.asarray(m, float)
    ys, xs = np.mgrid[0:S, 0:S] / S - .5
    ang = np.arctan2(ys, xs)
    worn = sum(np.sin(ang * f + rng.random() * 7) * w for f, w in ((3, .5), (7, .4), (17, .35), (41, .25)))
    a *= np.clip(.95 + .5 * worn, .25, 1)
    img = Image.fromarray(np.clip(np.maximum(a, np.asarray(Image.fromarray(a.astype(np.uint8)).filter(ImageFilter.GaussianBlur(6)), float) * .6), 0, 255).astype(np.uint8)).resize((512, 512), Image.LANCZOS)
    out = Image.new("RGBA", (512, 512), (255, 255, 255, 0))
    out.putalpha(img)
    return out


# ---------------------------------------------------------------- the block a drawing becomes

def sketch_block(frames=4, size=32):
    """A pane of thin colour, its frame and its hatching drawn by hand; drawn again on each frame, never the same."""
    strip = Image.new("RGBA", (size, size * frames), (0, 0, 0, 0))
    k = 8
    S = size * k
    for f in range(frames):
        rng = np.random.default_rng(9920 + f)
        img = Image.new("RGBA", (S, S), (150, 120, 235, 74))
        d = ImageDraw.Draw(img)

        def line(a, b, ink, w):
            pts = [(np.array(a) * (1 - t) + np.array(b) * t + rng.normal(0, .010, 2)) * S for t in np.linspace(0, 1, 6)]
            d.line([tuple(p) for p in pts], fill=ink[:3] + (105,), width=int(w * 2.4 * S), joint="curve")
            d.line([tuple(p) for p in pts], fill=tuple(int(c + (255 - c) * .5) for c in ink[:3]) + (240,), width=int(w * S), joint="curve")
        for i, (a, b) in enumerate((((.03, .05), (.98, .04)), ((.96, .02), (.95, .98)), ((.98, .95), (.02, .96)), ((.05, .98), (.04, .02)))):
            line(a, b, INKS[(i + (f // 2)) % 6], .034)
        for i in range(5):
            x = .16 + .15 * i
            line((x, .84), (x + .10 + .05 * i, .62 - .04 * i), INKS[(i + 2) % 6], .016)
        small = img.resize((size, size), Image.LANCZOS)
        strip.paste(small, (0, size * f))
    return strip


def write_block():
    g.save(sketch_block(), "textures/block/sketch.png")
    g.write_json("textures/block/sketch.png.mcmeta", {"animation": {"frametime": 4}})
    g.write_json("models/block/sketch.json", {"parent": "minecraft:block/cube_all", "render_type": "minecraft:translucent", "textures": {"all": "arcanes_oublies:block/sketch"}})
    g.write_json("blockstates/sketch.json", {"variants": {"": {"model": "arcanes_oublies:block/sketch"}}})


# ---------------------------------------------------------------- icons

def _eye(d, img, S, x, y, w, hue=GOLD, gaze=(0, 0), slit=False, open_=.60):
    h = w * open_
    lid = [(x + t * w, y - h * (1 - t * t) ** .75) for t in np.linspace(-1, 1, 30)] + [(x + t * w, y + h * .72 * (1 - t * t) ** .9) for t in np.linspace(1, -1, 30)]
    pts = [(a * S, b * S) for a, b in lid]
    d.line(pts + pts[:2], fill=BLACK, width=int(w * .42 * S), joint="curve")
    d.polygon(pts, fill=(30, 20, 48, 255))
    cx, cy, r = x + gaze[0] * w, y + gaze[1] * w, h * .74
    d.ellipse(((cx - r) * S, (cy - r) * S, (cx + r) * S, (cy + r) * S), fill=hue)
    q = r * .72
    d.ellipse(((cx - q) * S, (cy - q) * S, (cx + q) * S, (cy + q) * S), fill=tuple(int(c * .45) for c in hue[:3]) + (255,))
    pw, ph = (r * .22, r * .85) if slit else (r * .40, r * .40)
    d.ellipse(((cx - pw) * S, (cy - ph) * S, (cx + pw) * S, (cy + ph) * S), fill=(255, 252, 240, 255))
    d.line(pts + pts[:2], fill=hue, width=max(2, int(w * .13 * S)), joint="curve")


def _poly(d, S, pts, fill, edge=NIGHT, w=.035):
    pts = [(x * S, y * S) for x, y in pts]
    d.line(pts + pts[:2], fill=edge, width=int(w * 2 * S), joint="curve")
    d.polygon(pts, fill=fill)


def _arc(d, S, cx, cy, r, a0, a1, w, fill, squash=1.0):
    d.line([((cx + math.cos(t) * r) * S, (cy + math.sin(t) * r * squash) * S) for t in np.linspace(a0, a1, 44)], fill=fill, width=int(w * S), joint="curve")


def fangs_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .5 * S, (190, 20, 40), .9)
        for s in (-1, 1):
            def fang(k, grow):
                out = [(.5 + s * (.40 - .74 * t + .10 * math.sin(t * 3.1)), .10 + .80 * t) for t in np.linspace(0, 1, 24)]
                wide = [.085 * k * (1 - t) ** .6 + grow for t in np.linspace(0, 1, 24)]
                return [(x - w * .75, y - w * s * .5) for (x, y), w in zip(out, wide)] + [(x + w * .75, y + w * s * .5) for (x, y), w in reversed(list(zip(out, wide)))]
            _poly(d, S, fang(1, .008), BLOOD if s < 0 else (150, 10, 30, 255), BLACK, .03)
            d.line([(x * S, y * S) for x, y in fang(.35, 0)[:20]], fill=SCARLET, width=int(.03 * S), joint="curve")
        _arc(d, S, .5, .52, .40, -.5, 1.2, .030, SCARLET)
        _arc(d, S, .5, .52, .40, math.pi - .5, math.pi + 1.2, .030, SCARLET)
    return ck.icon(draw, (70, 14, 28), (16, 4, 10))


def naught_icon():
    def draw(d, img, S):
        for k in range(3):
            for r, w, c in ((.44, .030, (120, 118, 132, 255)), (.35, .036, (214, 212, 224, 255))):
                a = k * math.tau / 3 + (.5 if r < .4 else 0)
                pts = [((.5 + math.cos(a + t * 1.7) * r * (1 - .28 * t)) * S, (.5 + math.sin(a + t * 1.7) * r * (1 - .28 * t)) * S) for t in np.linspace(0, 1, 26)]
                d.line(pts, fill=c, width=int(w * S), joint="curve")
        d.ellipse((.25 * S, .25 * S, .75 * S, .75 * S), fill=(246, 244, 255, 255))
        d.ellipse((.285 * S, .285 * S, .715 * S, .715 * S), fill=BLACK)
    return ck.icon(draw, (74, 72, 84), (14, 13, 18))


def abyss_icon():
    def draw(d, img, S):
        rim = [(.5 + .47 * math.cos(t) * (1 + .06 * math.sin(t * 7)), .74 + .21 * math.sin(t) * (1 + .09 * math.sin(t * 5 + 1))) for t in np.linspace(0, math.tau, 60)]
        _poly(d, S, rim, (74, 52, 158, 255), LILAC, .022)
        for r, c in ((.36, (44, 28, 104, 255)), (.26, (20, 12, 52, 255)), (.17, BLACK)):
            d.ellipse(((.5 - r) * S, (.755 - r * .42) * S, (.5 + r) * S, (.755 + r * .42) * S), fill=c)
        # A hand of shadow, up out of it
        palm = [(.40, .78), (.41, .56), (.36, .45), (.42, .38), (.60, .38), (.66, .47), (.60, .58), (.61, .78)]
        fingers = [((.38, .44), (.24, .34), (.20, .20)), ((.43, .40), (.36, .22), (.38, .08)), ((.51, .39), (.52, .20), (.55, .05)), ((.59, .41), (.68, .24), (.72, .11)), ((.64, .50), (.78, .44), (.86, .33))]
        for fill, w in ((LILAC, .125), (BLACK, .075)):
            _poly(d, S, palm, fill, fill, (w - .075) / 2 + .004)
            for f in fingers:
                d.line([(x * S, y * S) for x, y in f], fill=fill, width=int(w * S), joint="curve")
                for x, y in f:
                    r = w * S / 2
                    d.ellipse((x * S - r, y * S - r, x * S + r, y * S + r), fill=fill)
    return ck.icon(draw, BG, DARK)


def requiem_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .45 * S, .5 * S, (170, 200, 196), .75)
        body = [(.5, .17), (.38, .23), (.345, .46), (.27, .66), (.17, .76), (.83, .76), (.73, .66), (.655, .46), (.62, .23)]
        _poly(d, S, body, (150, 174, 172, 255), NIGHT, .035)
        d.polygon([(x * S, y * S) for x, y in ((.44, .22), (.40, .46), (.33, .68), (.44, .68), (.48, .46), (.49, .20))], fill=(238, 246, 244, 255))
        d.rectangle((.29 * S, .60 * S, .71 * S, .645 * S), fill=(86, 104, 108, 255))
        d.ellipse((.43 * S, .75 * S, .57 * S, .89 * S), fill=(214, 226, 224, 255), outline=NIGHT, width=int(.02 * S))
        for s in (-1, 1):
            for r in (.40, .49):
                _arc(d, S, .5, .46, r, (0 if s > 0 else math.pi) - .42, (0 if s > 0 else math.pi) + .42, .028, ASH if r < .45 else (150, 164, 170, 255))
    return ck.icon(draw, (62, 74, 80), (14, 17, 22))


def despair_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .28 * S, .46 * S, (110, 136, 190), .8)
        # A bowed head under what weighs on it
        _poly(d, S, [(.24, .95), (.28, .70), (.42, .58), (.38, .47), (.42, .36), (.55, .33), (.66, .41), (.66, .53), (.60, .60), (.74, .70), (.80, .95)], (66, 82, 118, 255), NIGHT, .03)
        d.line([(x * S, y * S) for x, y in ((.44, .39), (.55, .355), (.63, .42))], fill=(190, 208, 244, 255), width=int(.03 * S), joint="curve")
        for x, y, r in ((.28, .20, .13), (.46, .15, .16), (.66, .19, .14), (.80, .24, .09)):
            d.ellipse(((x - r) * S, (y - r * .8) * S, (x + r) * S, (y + r * .8) * S), fill=(34, 42, 62, 255))
        for x, l in ((.20, .34), (.33, .20), (.72, .24), (.84, .42)):
            d.line((x * S, .28 * S, x * S, (.28 + l) * S), fill=(143, 170, 214, 255), width=int(.024 * S))
            d.ellipse(((x - .03) * S, (.28 + l) * S, (x + .03) * S, (.34 + l) * S), fill=(216, 230, 255, 255))
    return ck.icon(draw, (54, 68, 100), (12, 15, 26))


def sketch_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .5 * S, (120, 90, 200), .6)

        def ink(pts, c, w=.05):
            p = [(x * S, y * S) for x, y in pts]
            d.line(p, fill=NIGHT, width=int((w + .05) * S), joint="curve")
            d.line(p, fill=c, width=int(w * S), joint="curve")
        ink([(.18, .84), (.74, .28), (.86, .12), (.70, .24)], INKS[0])
        ink([(.26, .92), (.80, .36), (.88, .12)], INKS[1])
        ink([(.14, .58), (.26, .66), (.44, .86)], INKS[2], .06)
        ink([(.30, .74), (.10, .94)], INKS[4], .065)
        ink([(.52, .54), (.66, .42)], (255, 255, 255, 255), .03)
        for x, y, c in ((.30, .22, 3), (.18, .34, 5), (.80, .72, 2), (.66, .86, 0)):
            d.line(((x - .05) * S, y * S, (x + .05) * S, y * S), fill=INKS[c], width=int(.028 * S))
            d.line((x * S, (y - .05) * S, x * S, (y + .05) * S), fill=INKS[c], width=int(.028 * S))
    return ck.icon(draw, (40, 32, 66), (12, 9, 24))


def dream_icon():
    def draw(d, img, S):
        cols = [((255, 184, 190, 255), (226, 120, 168, 255), (150, 70, 140, 255)), ((186, 240, 226, 255), (104, 196, 200, 255), (52, 112, 150, 255)), ((255, 226, 160, 255), (240, 170, 110, 255), (168, 92, 96, 255))]
        r = .255

        def cube(cx, cy, k):
            p = [(cx + math.cos(a) * r, cy + math.sin(a) * r) for a in (math.radians(30 + 60 * i) for i in range(6))]
            faces = ([p[4], p[5], (cx, cy), p[3]], [p[5], p[0], p[1], (cx, cy)], [p[3], (cx, cy), p[1], p[2]])
            for f, c in zip(faces, cols[k]):
                q = [(x * S, y * S) for x, y in f]
                d.polygon(q, fill=c)
                d.line(q + q[:2], fill=NIGHT, width=int(.022 * S), joint="curve")
        h = r * math.sqrt(3) / 2
        cube(.5 - h, .70, 1)
        cube(.5 + h, .70, 2)
        cube(.5, .70 - 1.5 * r, 0)
        _eye(d, img, S, .5, .56, .125, LILAC, open_=.7)
    return ck.icon(draw, (96, 62, 120), (22, 14, 40))


def gaze_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .5 * S, (150, 110, 60), .6)
        for x, y, w, h, gz in ((.20, .20, .125, LILAC, (-.25, -.1)), (.80, .24, .11, (110, 230, 224, 255), (.25, -.1)), (.18, .80, .11, (110, 230, 224, 255), (-.2, .15)), (.80, .80, .13, LILAC, (.25, .12)), (.5, .13, .09, GOLD, (0, -.15)), (.5, .89, .09, GOLD, (0, .15))):
            _eye(d, img, S, x, y, w, h, gz, open_=.68)
        _eye(d, img, S, .5, .5, .27, GOLD, slit=False, open_=.66)
    return ck.icon(draw, BG, DARK)


def sentence_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .34 * S, (255, 70, 80), .9)
        for i in range(6):
            a = i * math.tau / 6 + math.pi / 6
            _eye(d, img, S, .5 + math.cos(a) * .355, .5 + math.sin(a) * .355, .125, [GOLD, LILAC][i % 2], (-math.cos(a) * .32, -math.sin(a) * .26), open_=.70)
        # One in the middle of them, marked
        d.ellipse((.44 * S, .33 * S, .56 * S, .45 * S), fill=ASH, outline=NIGHT, width=int(.018 * S))
        _poly(d, S, [(.41, .47), (.59, .47), (.555, .68), (.445, .68)], ASH, NIGHT, .018)
        _arc(d, S, .5, .5, .205, 0, math.tau, .022, SCARLET)
        for k in range(4):
            a = k * math.pi / 2
            d.line(((.5 + math.cos(a) * .17) * S, (.5 + math.sin(a) * .17) * S, (.5 + math.cos(a) * .25) * S, (.5 + math.sin(a) * .25) * S), fill=SCARLET, width=int(.03 * S))
    return ck.icon(draw, (66, 26, 54), (14, 6, 16))


ICONS = [("crimson_fang_dance", fangs_icon), ("devouring_nothingness", naught_icon), ("abyss_of_a_thousand_shadows", abyss_icon), ("requiem_of_the_departed", requiem_icon),
         ("embrace_of_despair", despair_icon), ("sketch_of_the_impossible", sketch_icon), ("oneiric_world", dream_icon), ("all_seeing_gaze", gaze_icon), ("thousand_gazes", sentence_icon)]


def _cover(d, img, W, H):
    # An eye shut, and another open above it, in a ring of lashes
    k = 8
    big = Image.new("RGBA", (W * k, H * k), (0, 0, 0, 0))
    q = ImageDraw.Draw(big)
    S = H * k
    ox = (W * k - S) / 2 / S
    for i in range(18):
        a = i * math.tau / 18
        r0, r1 = .36, .47 if i % 2 else .42
        q.line(((ox + .5 + math.cos(a) * r0) * S, (.5 + math.sin(a) * r0) * S, (ox + .5 + math.cos(a) * r1) * S, (.5 + math.sin(a) * r1) * S), fill=LILAC, width=int(.018 * S))
    _arc(q, S, ox + .5, .5, .345, 0, math.tau, .022, VIOLET)
    _eye(q, big, S, ox + .5, .46, .25, LILAC, slit=True, open_=.62)
    q.line([((ox + .5 + t * .16) * S, (.70 + .05 * (1 - t * t)) * S) for t in np.linspace(-1, 1, 20)], fill=PALE, width=int(.022 * S), joint="curve")
    img.alpha_composite(big.resize((W, H), Image.LANCZOS))


# ---------------------------------------------------------------- sounds

def _tone(sec, f, seed=0, wob=0.0, rate=5.0):
    t = _t(sec)
    f = np.broadcast_to(np.asarray(f, float), t.shape) * (1 + wob * np.sin(2 * np.pi * rate * t + seed))
    return np.sin(2 * np.pi * np.cumsum(f) / RATE + seed)


def _swell(sec, up, down):
    t = _t(sec)
    return np.clip(t / up, 0, 1) ** 1.5 * np.clip((sec - t) / down, 0, 1) ** 1.2


def _at(sec, at, x):
    """{x} begun at {at} seconds of {sec}."""
    out = np.zeros(int(sec * RATE))
    i = int(at * RATE)
    n = min(len(x), len(out) - i)
    out[i:i + n] = x[:n]
    return out


def _thump(sec, at, f0, f1, fall):
    t = _t(sec)
    s = np.clip(t - at, 0, None)
    return np.sin(2 * np.pi * np.cumsum(f1 + (f0 - f1) * np.exp(-s / .035)) / RATE) * np.exp(-s / fall) * (t >= at)


def _toll(sec, at, f, long, seed, dead=.5):
    """A bell long buried: the partials of a real one (hum, prime, tierce, quint, nominal), dulled, two of them beating."""
    rng = np.random.default_rng(seed)
    t = _t(sec)
    s = np.clip(t - at, 0, None)
    x = np.zeros_like(t)
    for r, a, d in ((.5, .8, 1.0), (1, 1, .8), (1.19, .75, .62), (1.5, .45, .5), (2, .8, .42), (2.52, .3, .25), (3.01, .28, .2), (4.1, .16 * dead, .12), (5.4, .10 * dead, .08)):
        for det in (-.0014, .0014):
            x += a * .5 * np.sin(2 * np.pi * f * r * (1 + det) * s + rng.random() * 6) * np.exp(-s / (long * d))
    x += _band(_noise(sec, seed + 1), 300, 2400) * np.exp(-s / .012) * .7 * dead
    return x * (t >= at)


def _swish(sec, at, wide, lo, hi, seed):
    t = _t(sec)
    return _band(_noise(sec, seed), lo, hi) * np.exp(-((t - at) / wide) ** 2)


def _breath(sec, seed, vowel=(520, 1100, 2500)):
    n = _noise(sec, seed)
    return sum(_band(n, f * .86, f * 1.16) * a for f, a in zip(vowel, (1, .7, .3))) * 2.2


def _drips(sec, at, over, n, seed):
    rng = np.random.default_rng(seed)
    t = _t(sec)
    x = np.zeros_like(t)
    for _ in range(n):
        a, f = at + over * rng.random(), 420 + 900 * rng.random()
        s = np.clip(t - a, 0, None)
        x += np.sin(2 * np.pi * np.cumsum(f * (1 + 1.3 * np.clip(s / .05, 0, 1))) / RATE) * np.exp(-s / .022) * (t >= a) * (.3 + .7 * rng.random())
    return x


def _drum(sec, at, f, seed, skin=1.0):
    """A war drum as wide as a man is tall: its skin, its belly, and the ground under it."""
    t = _t(sec)
    s = np.clip(t - at, 0, None)
    x = _thump(sec, at, f * 2.3, f, .26) * 1.7 + _thump(sec, at, f * 3.4, f * 1.59, .11) * .7 + _thump(sec, at, f, f * .5, .5) * .6
    return x + _band(_noise(sec, seed), 180, 2200) * np.exp(-s / .016) * (t >= at) * skin


def _iron(sec, at, seed, long=.16):
    """Iron on iron: partials that agree on nothing."""
    rng = np.random.default_rng(seed)
    t = _t(sec)
    s = np.clip(t - at, 0, None)
    x = sum(np.sin(2 * np.pi * f * s * (1 + .0015 * rng.standard_normal()) + rng.random() * 6) * np.exp(-s / (long * (1.3 - i * .09))) * (.9 - .07 * i)
            for i, f in enumerate((612, 1097, 1583, 2214, 2890, 3671, 4520, 5903)))
    return (x * .35 + _band(_noise(sec, seed + 1), 2500, 9000) * np.exp(-s / .010) * .8) * (t >= at)


def _horn(sec, at, long, f, seed, rough=1.0):
    """A war horn, blown from far off: it climbs to its note, growls, and falls off it."""
    t = _t(sec)
    s = np.clip((t - at) / long, 0, 1)
    pitch = f * (.90 + .10 * np.clip(s / .16, 0, 1) ** .6 - .05 * np.clip((s - .84) / .16, 0, 1)) * (1 + .004 * np.sin(2 * np.pi * 5.1 * t + seed))
    ph = 2 * np.pi * np.cumsum(pitch) / RATE
    blown = np.clip(s / .12, 0, 1) ** 1.4 * np.clip((1 - s) / .20, 0, 1) * (t >= at) * (t <= at + long)
    x = sum(np.sin(k * ph + .3 * k) * a * blown ** (1 + .22 * k) for k, a in enumerate((1, .95, .8, .62, .46, .34, .24, .17, .11, .07), 1))
    return np.tanh(x * (.8 + .5 * rough * (.5 + .5 * np.sin(2 * np.pi * 27 * t)))) * blown


def _host(sec, seed):
    """Many throats, a long way off."""
    t = _t(sec)
    return sum(_breath(sec, seed + i, v) * (.6 + .4 * np.sin(2 * np.pi * (1.3 + .7 * i) * t + i)) for i, v in enumerate(((430, 870, 2300), (610, 1020, 2500), (350, 760, 2100)))) / 2


def sound_war():
    """2.9 s: the host is called: a low horn, another answering under it, drums that walk."""
    sec = 2.9
    x = _horn(sec, .02, 1.9, 73.4, 1) * .85 + _horn(sec, .30, 1.8, 55.0, 2, 1.5) * .75 + _horn(sec, .34, 1.7, 77.8, 3) * .32
    x += sum(_drum(sec, .05 + .30 * i, 46, 9900 + i, .7) * (.95 if i % 3 == 0 else .5) for i in range(8)) * .75 + _host(sec, 9915) * _swell(sec, 1.0, 1.4) * .35
    return _done(_hall(np.tanh(x * .8), 1.7, 9920, .34, 2600), .95, .3)


def sound_plunge():
    """3 s: nothing under one's feet: air that rushes up, and a note that never stops going down."""
    sec = 3.0
    t = _t(sec)
    rush = _band(_noise(sec, 9925), 140, 900) * np.clip(t / .9, 0, 1) ** 2 * 1.3 + _band(_noise(sec, 9926), 900, 3600) * np.clip(t / 1.6, 0, 1) ** 3 * .35
    down = np.zeros_like(t)
    for k in range(6):
        place = (k / 6 + t / 3.6) % 1
        down += np.sin(2 * np.pi * np.cumsum(880 * 2.0 ** (-6 * place)) / RATE) * np.sin(np.pi * place) ** 2
    x = (rush * (.8 + .2 * np.sin(2 * np.pi * 3.1 * t)) + down * .30) * np.clip((sec - t) / .7, 0, 1) + _thump(sec, 0, 120, 34, .3)
    return _done(_hall(x, 1.2, 9927, .25, 2600), .85, .2)


def sound_fang():
    """1 s: a drum of war, and on its beat a wet blade through the air that meets iron."""
    sec = 1.0
    t = _t(sec)
    x = _drum(sec, .02, 58, 9934) * 1.25 + _iron(sec, .10, 9936, .13) * .42 +  _swish(sec, .10, .05, 700, 6000, 9930) * 1.3 + _swish(sec, .12, .08, 160, 900, 9931) * .9 + _drips(sec, .12, .25, 7, 9932) * .35
    return _done(_hall(np.tanh(x * .9), .7, 9933, .2, 5000), .93)


def sound_fuse():
    """1.5 s: blood drawn together, a roll of drums that swells, and the horn that lets the host go."""
    sec = 1.5
    t = _t(sec)
    x = sum(_thump(sec, .04 + .085 * i, 150 + 32 * i, 80 + 18 * i, .05) * (.5 + .08 * i) for i in range(7)) + _drips(sec, 0, .55, 14, 9940) * .5
    x += _tone(sec, 540, 0, .004, 9) * np.exp(-np.clip(t - .62, 0, None) / .11) * (t > .62) * .25
    x = x * .55 + sum(_drum(sec, .02 + .062 * i, 50 + i * .6, 9943 + i, .8) * (.18 + .055 * i) for i in range(10)) * .8 + _horn(sec, .05, 1.1, 110, 4, 1.4) * .75 + _horn(sec, .08, 1.05, 164.8, 5) * .35
    return _done(_hall(np.tanh(x * .85), 1.1, 9942, .28, 3600), .93)


def sound_scythe():
    """2.8 s: something great and heavy swung all the way round through a host: the ground struck, iron thrown down, a cry, and what is left."""
    sec = 2.8
    x = _swish(sec, .26, .15, 120, 1700, 9950) * 1.7 + _swish(sec, .30, .07, 1500, 8000, 9951) * .9 + _thump(sec, .24, 130, 36, .22) * 1.3 + _drips(sec, .4, .6, 12, 9952) * .3
    x += _tone(sec, 1480 * np.exp(-_t(sec) * .5), 0, .003) * np.exp(-np.clip(_t(sec) - .28, 0, None) / .22) * (_t(sec) > .28) * .10
    x += _drum(sec, .26, 38, 9954) * 2.2 + _drum(sec, .30, 61, 9955) * 1.1 + sum(_iron(sec, .27 + .09 * i ** 1.25, 9956 + 3 * i, .30 - .025 * i) * (.62 - .07 * i) for i in range(7))
    x += _host(sec, 9980) * _swell(sec, .5, 1.9) * .62 + _horn(sec, .34, 1.9, 55, 6, 1.8) * .45 + _drum(sec, 1.15, 40, 9990, .4) * .7 + _drum(sec, 1.75, 40, 9991, .3) * .45
    return _done(_hall(np.tanh(x * .75), 1.9, 9953, .32, 3400), .98, .4)


def _backwards(x):
    return x[::-1].copy()


def sound_naught():
    """1.8 s: all sound drawn into the palm of a hand, then let go."""
    sec = 1.8
    x = _at(sec, 0, _backwards(_hall(_toll(1.1, .0, 92, .5, 9960, .3) + _band(_noise(1.1, 9961), 200, 2600) * np.exp(-_t(1.1) / .2), .1, 9962, .1, 3000))) * 1.1
    x += _thump(sec, 1.12, 74, 30, .3) * 1.8 + _swish(sec, 1.2, .12, 90, 700, 9963)
    return _done(_hall(x, .9, 9964, .2, 2600), .9)


def sound_open():
    """2.4 s: a floor taken out from under the world: a drop, then a held hollow."""
    sec = 2.4
    t = _t(sec)
    x = _tone(sec, 34 + 120 * np.exp(-t / .16)) * np.exp(-t / .9) * 1.8 + _low(_noise(sec, 9970), 240) * _swell(sec, .25, 1.9) * 1.6
    x += _tone(sec, 61.5, 1, .01, .7) * _swell(sec, .5, 1.2) * .5 + _tone(sec, 65.2, 2, .01, .9) * _swell(sec, .5, 1.2) * .5
    return _done(_hall(x, 1.2, 9971, .28, 1600), .95)


def sound_swallow():
    """.6 s: something gone into it."""
    sec = .6
    t = _t(sec)
    x = _tone(sec, 420 * np.exp(-t * 7) + 40) * np.exp(-t / .13) + _backwards(_band(_noise(sec, 9975), 400, 3800) * np.exp(-t / .07)) * (t < .55) * .4
    return _done(_hall(x, .4, 9976, .15, 2600), .8)


def sound_fall():
    """1.1 s: it falls in on itself: everything rushing to one point, higher and higher."""
    sec = 1.1
    t = _t(sec)
    k = np.clip(t / .55, 0, 1)
    x = (_tone(sec, 46 * (1 + 11 * k ** 3), 0, .02, 13) * .8 + _band(_noise(sec, 9980), 300, 5200) * .9) * k ** 2 * (t < .55)
    return _done(_hall(x, .3, 9981, .1, 4000), .9)


def sound_burst():
    """2.3 s: a dark blast: no crack to it, only weight, and air coming back."""
    sec = 2.3
    t = _t(sec)
    x = _thump(sec, .01, 120, 26, .55) * 2.6 + _low(_noise(sec, 9985), 320) * np.exp(-t / .35) * 3 + _swish(sec, .75, .4, 100, 900, 9986) * .7
    x += _band(_noise(sec, 9987), 500, 3000) * np.exp(-t / .05) * .6
    return _done(_hall(np.tanh(x), 1.4, 9988, .3, 2000), .98)


def sound_abyss():
    """2.3 s: ground that goes soft: a long groan going down, whispers in it."""
    sec = 2.3
    t = _t(sec)
    x = _low(np.sign(_tone(sec, 74 * np.exp(-t * .42), 0, .03, 3.1)), 420) * _swell(sec, .35, 1.4) * .8 + _low(_noise(sec, 9990), 180) * _swell(sec, .4, 1.5) * 1.8
    x += _breath(sec, 9991, (430, 900, 2100)) * _swell(sec, .8, 1.0) * (.5 + .5 * np.sin(2 * np.pi * 2.7 * t)) * .5
    return _done(_hall(x, 1.3, 9992, .32, 2200), .9)


def sound_collapse():
    """1 s: a slab of it breaks and does not land."""
    sec = 1.0
    t = _t(sec)
    rng = np.random.default_rng(9995)
    x = _thump(sec, .01, 160, 48, .12) * 1.6 + _band(_noise(sec, 9996), 150, 1700) * np.exp(-t / .05) * 1.4
    for _ in range(9):
        a = .03 + .5 * rng.random() ** 1.5
        x += _band(_noise(sec, int(rng.integers(1 << 30))), 260 + 700 * rng.random(), 2600) * np.exp(-np.clip(t - a, 0, None) / .018) * (t >= a) * (1 - a) * .8
    return _done(_hall(_low(x, 3000), .9, 9997, .3, 1700), .88)


def sound_requiem():
    """5 s: a mass hummed low by no one: four voices, minor, with wind under them."""
    sec = 5.0
    t = _t(sec)
    x = np.zeros_like(t)
    # One slow line over a held fifth (D minor), all our own
    line = [(0, 146.8), (1.15, 174.6), (2.1, 164.8), (3.2, 138.6), (4.0, 146.8)]
    f = np.zeros_like(t) + line[0][1]
    for a, h in line[1:]:
        f += (h - f) * np.clip((t - a) / .12, 0, 1)
    for k, (v, a) in enumerate(((f, .9), (f * 1.5, .22), (np.full_like(t, 73.4), .8), (np.full_like(t, 110.0), .5))):
        for det in (-.004, 0, .005):
            ph = 2 * np.pi * np.cumsum(v * (1 + det + .004 * np.sin(2 * np.pi * (4.6 + .3 * k) * t + k))) / RATE
            x += a * (np.sin(ph) + .45 * np.sin(2 * ph) + .28 * np.sin(3 * ph) + .10 * np.sin(5 * ph)) / 3
    x = _low(x, 760) * _swell(sec, .7, 1.4) + _band(_noise(sec, 10000), 200, 1000) * _swell(sec, 1, 1.5) * .22 + _toll(sec, .05, 110, 1.8, 10001) * .55
    return _done(_hall(x, 1.8, 10002, .4, 2400), .85, .3)


def sound_bell():
    """3.4 s: one bell of a graveyard no one goes to."""
    sec = 3.4
    return _done(_hall(_toll(sec, .01, 176, 1.25, 10010), 1.8, 10011, .36, 2600), .85, .3)


def sound_knell():
    """4 s: the last of them, cracked, all the others under it, and a wave."""
    sec = 4.0
    t = _t(sec)
    x = _toll(sec, .01, 98, 1.7, 10020, .9) * 1.3 + _toll(sec, .05, 146.8, 1.3, 10021) * .6 + _toll(sec, .11, 233, .9, 10022) * .35
    x += _thump(sec, .01, 110, 30, .5) * 1.7 + _swish(sec, .35, .3, 90, 1300, 10023) * .9
    return _done(_hall(np.tanh(x * .8), 2.0, 10024, .36, 2600), .97, .3)


def sound_despair():
    """2.7 s: a long breath out, and two notes that go down and do not come back."""
    sec = 2.7
    t = _t(sec)
    x = _breath(sec, 10030, (480, 860, 2300)) * _swell(sec, .5, 1.9) * .9
    for i, (a, f0, f1) in enumerate(((.15, 392, 370), (.95, 311, 277))):
        s = np.clip(t - a, 0, None)
        x += _tone(sec, f1 + (f0 - f1) * np.exp(-s / .7), i, .006, 4.2) * np.clip(s / .25, 0, 1) * np.exp(-s / .7) * .35
    x += _tone(sec, 55, 3, .01, 1.1) * _swell(sec, .7, 1.5) * .45
    return _done(_hall(x, 1.6, 10031, .4, 2600), .82, .2)


def _pen(sec, at, long, f0, f1, seed):
    """A stroke of a pen that writes with light: a scratch and a glassy note bending with it."""
    t = _t(sec)
    s = np.clip((t - at) / long, 0, 1)
    on = np.sin(np.pi * s) * (t >= at) * (t <= at + long)
    grit = .6 + .4 * np.sign(np.sin(2 * np.pi * 70 * t + seed))
    return _band(_noise(sec, seed), 2200, 7500) * on * grit * .45 + _tone(sec, f0 + (f1 - f0) * s, seed, .004, 11) * on * .45 + _tone(sec, (f0 + (f1 - f0) * s) * 2.01, seed) * on * .15


def sound_sketch():
    """1.4 s: quick strokes in the air, then a small chord as they become a thing."""
    sec = 1.4
    x = _pen(sec, .02, .16, 700, 1150, 10040) + _pen(sec, .20, .11, 1200, 830, 10041) + _pen(sec, .33, .20, 620, 1400, 10042) + _pen(sec, .55, .10, 1500, 1250, 10043)
    t = _t(sec)
    s = np.clip(t - .68, 0, None)
    x += sum(np.sin(2 * np.pi * f * s) * np.exp(-s / .28) for f in (523.3, 659.3, 784, 1174.7)) * (t > .68) * .22
    return _done(_hall(x, .8, 10044, .22, 7500), .8)


def sound_ink():
    """.6 s: one stroke thrown."""
    sec = .6
    return _done(_hall(_pen(sec, .01, .17, 1500, 640, 10050) + _swish(sec, .08, .05, 900, 5000, 10051) * .5 + _tone(sec, 988) * np.exp(-np.clip(_t(sec) - .10, 0, None) / .08) * (_t(sec) > .10) * .25, .5, 10052, .18, 7000), .8)


def sound_dream():
    """3.4 s: a music box heard from under water, out of true."""
    sec = 3.4
    t = _t(sec)
    x = np.zeros_like(t)
    for i, f in enumerate((587.3, 880, 740, 1108.7, 830.6, 659.3, 987.8, 554.4)):
        a = .08 + .31 * i + .03 * ((i * 5) % 3)
        s = np.clip(t - a, 0, None)
        bend = 1 + .012 * np.sin(2 * np.pi * 1.7 * t + i)
        x += np.sin(2 * np.pi * np.cumsum(f * bend) / RATE) * np.exp(-s / .5) * (t >= a) * .5 + np.sin(2 * np.pi * np.cumsum(f * 2.76 * bend) / RATE) * np.exp(-s / .10) * (t >= a) * .14
    x += sum(_tone(sec, f, i, .012, .6 + .2 * i) for i, f in enumerate((146.8, 220, 277.2))) * _swell(sec, 1.1, 1.3) * .16
    return _done(_hall(_low(x, 2600), 1.6, 10060, .42, 3600), .8, .25)


def sound_eyes():
    """1.6 s: lids opening, one, then many: small wet clicks, and a high thin note once they look."""
    sec = 1.6
    t = _t(sec)
    rng = np.random.default_rng(10070)
    x = np.zeros_like(t)
    for i in range(34):
        a = .02 + .95 * (i / 34) ** .55 * (.85 + .3 * rng.random())
        s = np.clip(t - a, 0, None)
        x += (_band(_noise(sec, 10071 + i), 700 + 900 * rng.random(), 4200) * np.exp(-s / .006) + np.sin(2 * np.pi * (320 + 500 * rng.random()) * (1 + s * 9) * s) * np.exp(-s / .014)) * (t >= a) * (.25 + .5 * rng.random())
    x += (_tone(sec, 1244.5, 0, .002, 6) + _tone(sec, 1318.5, 1, .002, 5)) * _swell(sec, .9, .5) * .13 + _low(_noise(sec, 10110), 200) * _swell(sec, .8, .6) * .7
    return _done(_hall(x, 1.0, 10111, .28, 5200), .82)


SOUNDS = {"war": sound_war, "plunge": sound_plunge, "fang": sound_fang, "fuse": sound_fuse, "scythe": sound_scythe, "naught": sound_naught, "open": sound_open, "swallow": sound_swallow, "fall": sound_fall, "burst": sound_burst,
          "abyss": sound_abyss, "collapse": sound_collapse, "requiem": sound_requiem, "bell": sound_bell, "knell": sound_knell, "despair": sound_despair, "sketch": sound_sketch, "ink": sound_ink,
          "dream": sound_dream, "eyes": sound_eyes}


def write_sounds():
    with open(os.path.join(g.ROOT, "sounds.json"), encoding="utf-8") as f:
        events = json.load(f)
    for name, fn in SOUNDS.items():
        write_ogg(fn(), f"sounds/nightmare/{name}.ogg")
        events["nightmare." + name] = {"subtitle": f"subtitles.arcanes_oublies.nightmare.{name}", "sounds": [{"name": f"arcanes_oublies:nightmare/{name}"}]}
    g.write_json("sounds.json", events)


def stunned_icon():
    """18 x 18: a figure falling down a hole, limbs loose."""
    S = 144
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    for r, c in ((70, (92, 74, 160, 255)), (60, (44, 32, 92, 255)), (46, (20, 13, 48, 255)), (30, (6, 4, 16, 255))):
        d.ellipse((72 - r, 72 - r, 72 + r, 72 + r), fill=c)
    for w, c in ((20, (14, 9, 30, 255)), (11, (226, 218, 255, 255))):
        d.line((72, 58, 72, 88), fill=c, width=w + 4)
        for q in ((72, 62, 44, 40), (72, 62, 102, 44), (72, 86, 50, 112), (72, 86, 98, 108)):
            d.line(q, fill=c, width=w)
        d.ellipse((72 - w * .9 - 3, 40 - w * .9 - 3, 72 + w * .9 + 3, 40 + w * .9 + 3), fill=c)
    return img.resize((18, 18), Image.LANCZOS)


def main():
    g.save(stunned_icon(), "textures/mob_effect/stunned.png")
    for name, fn in (("sigils", sigils), ("circle", circle)):
        g.save(fn(), DIR + name + ".png")
        g.write_json(DIR + name + ".png.mcmeta", {"texture": {"blur": True}})
    write_block()
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    hide = [(12, 8, 22), (24, 16, 44), (42, 28, 74), (64, 44, 108)]
    tex = ck.codex_texture(hide, (196, 188, 220), (84, 74, 118), (176, 150, 255), _cover, 9890)
    ck.write_book("nightmare_codex", ck.codex_icon((12, 8, 22), (42, 28, 74), (70, 50, 116), (196, 188, 220), (84, 74, 118), (176, 150, 255)), tex)
    ck.write_ring("nightmare", ck.ring((24, 18, 38), (120, 108, 160), (214, 204, 244), (66, 56, 96), (92, 60, 180), (222, 206, 255)))
    write_sounds()


if __name__ == "__main__":
    main()
