#!/usr/bin/env python3
"""Arcane Steampunk's art and sounds: the metals and enamel its machines are made of (their colour, and in alpha their
relief: under a half, the enamel or the ground of a plate; over it, the metal standing out of it: see
shaders/core/steam_metal), its runes and circuits of light, the six spell icons, the arm's panel, the Codex of the
Gearwright, its affinity ring, and its sounds, made here from noise and sines.
Called by gen_assets.py (run that one, or this file alone; needs ffmpeg with libvorbis for the sounds). Original art,
INSPIRED by the pictures and the brief the user gave (an arm of violet enamel and chased gold; brass arms on a back);
nothing is copied from them.
"""
import json
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import codex_kit as ck
import gen_assets as g
from alphard_assets import _tile_noise, _ramp
import steam_tome
from umbra_assets import RATE, _band, _done, _hall, _high, _low, _noise, _t, write_ogg

DIR = "textures/entity/steam/"
VIOLET = [(0, (34, 12, 62)), (.35, (78, 32, 132)), (.7, (132, 66, 196)), (1, (186, 124, 236))]
GOLD = [(0, (92, 54, 18)), (.4, (188, 128, 46)), (.75, (240, 192, 96)), (1, (255, 236, 168))]
NEUTRAL = [(0, (110, 104, 98)), (.5, (196, 190, 182)), (1, (255, 252, 246))]


def _save(rgb, height):
    """Colour and relief (0 to 1) as one picture."""
    out = np.empty(height.shape + (4,), np.uint8)
    out[..., :3] = np.clip(rgb, 0, 255)
    out[..., 3] = np.clip(height * 255, 1, 255)
    return Image.fromarray(out, "RGBA")


class Relief:
    """A height map chiselled by strokes: rounded ridges, tapering, tiling across (x) and, if asked, down (y)."""

    def __init__(self, w, h, tile_y=False):
        self.w, self.h, self.tile_y = w, h, tile_y
        self.z = np.zeros((h, w))

    def dot(self, x, y, r, top=1.0, flat=1.0):
        w, h = self.w, self.h
        R = int(math.ceil(r)) + 1
        ix, iy = int(math.floor(x)), int(math.floor(y))
        xs, ys = np.arange(ix - R, ix + R + 1), np.arange(iy - R, iy + R + 1)
        if not self.tile_y:
            ys = ys[(ys >= 0) & (ys < h)]
        if len(ys) == 0:
            return
        d = np.hypot(xs[None, :] - x, ys[:, None] - y) / max(r, .01)
        v = np.where(d < 1, np.sqrt(np.clip(1 - d ** 2 / flat, 0, 1)) if flat == 1 else np.clip((1 - d) * flat, 0, 1), 0) * top
        sel = np.ix_(ys % h, xs % w)
        self.z[sel] = np.maximum(self.z[sel], v)

    def stroke(self, pts, r0, r1=None, top=1.0):
        r1 = r0 if r1 is None else r1
        p = np.array(pts, float)
        seg = np.hypot(*np.diff(p, axis=0).T)
        total = seg.sum()
        n = max(2, int(total / max(.6, min(r0, max(r1, .8)) * .35)))
        cum = np.concatenate([[0], np.cumsum(seg)])
        for t in np.linspace(0, total, n):
            i = min(np.searchsorted(cum, t, side="right") - 1, len(seg) - 1)
            f = (t - cum[i]) / max(seg[i], 1e-6)
            q = p[i] + (p[i + 1] - p[i]) * f
            k = t / total
            r = r0 + (r1 - r0) * k
            self.dot(q[0], q[1], r, top * (.55 + .45 * min(1, r / max(r0, .01))))

    def spiral(self, cx, cy, R, a0, turns, r0, r1=1.0, hand=1):
        """A volute: from its rim at angle {a0}, winding in, ending in a bead."""
        pts = []
        for i in range(int(40 * turns) + 1):
            t = i / (40 * turns)
            a = a0 + hand * t * turns * 2 * math.pi
            r = R * (1 - t) ** .8 + R * .12 * t
            pts.append((cx + math.cos(a) * r, cy + math.sin(a) * r))
        self.stroke(pts, r0, max(r1, r0 * .55))
        self.dot(cx, cy, r0 * 1.35)
        return pts[0]

    def leaf(self, x, y, a, size, bend=.6):
        """An acanthus lobe: a fat stroke that curls and tapers."""
        pts = [(x + math.cos(a + bend * t) * size * t, y + math.sin(a + bend * t) * size * t) for t in np.linspace(0, 1, 9)]
        self.stroke(pts, size * .24, size * .05)

    def rinceau(self, y, amp, waves, thick):
        """A running scroll: a stem that waves across the whole width, a volute with leaves in each of its bays."""
        w = self.w
        step = w / (2 * waves)
        self.stroke([(x, y + amp * math.cos(math.pi * x / step)) for x in np.linspace(-4, w + 4, 40 * waves)], thick)
        for k in range(2 * waves):
            up = 1 if k % 2 == 0 else -1
            # In the hollow of the wave
            cx, cy = k * step, y - up * amp * .22
            self.spiral(cx, cy, amp * .82, math.pi / 2 * up + .35 * up, 1.45, thick * .92, thick * .5, hand=up)
            for s in (-1, 1):
                self.leaf(cx + s * step * .52, y + up * amp * .05, (math.pi / 2 * -up) + s * .9, amp * .55, .8 * s)
            self.dot(cx + step * .5, y, thick * 1.5)

    def beads(self, y, r, n):
        for k in range(n):
            self.dot((k + .5) * self.w / n, y, r)

    def bar(self, y0, y1, top=1.0):
        """A raised band right across, its edges rounded."""
        yy = np.arange(self.h)[:, None] + .5
        k = np.clip(np.minimum(yy - y0, y1 - yy) / max(1, (y1 - y0) * .22), 0, 1)
        self.z = np.maximum(self.z, np.sqrt(np.clip(1 - (1 - k) ** 2, 0, 1)) * (k > 0) * top)

    def rib(self, x0, x1, y0, y1, top=1.0):
        """The same, down it."""
        xx = (np.arange(self.w)[None, :] + .5)
        yy = np.arange(self.h)[:, None] + .5
        for off in (-self.w, 0, self.w):
            k = np.clip(np.minimum(xx + off - x0, x1 - xx - off) / max(1, (x1 - x0) * .3), 0, 1)
            self.z = np.maximum(self.z, np.sqrt(np.clip(1 - (1 - k) ** 2, 0, 1)) * (k > 0) * ((yy > y0) & (yy < y1)) * top)


def _gilt(z, seed, field=None, ground=.25):
    """Gold (its hollows dark) where {z} rises; {field} (a colour picture) or a dark ground where it does not."""
    h, w = z.shape
    n = np.asarray(Image.fromarray((_tile_noise(256, 6, seed, 5) * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC), float) / 255
    metal = _ramp(np.clip(.18 + .72 * z + .25 * (n - .5), 0, 1), GOLD)
    on = np.clip((z - .10) / .14, 0, 1)[..., None]
    # The ground darkens in the shadow of what stands on it
    soft = np.asarray(Image.fromarray((np.clip(z, 0, 1) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(3)), float) / 255
    base = field if field is not None else _ramp(np.clip(.10 + .2 * n, 0, 1), GOLD)
    base = base * (1 - .62 * np.clip(soft * 1.6, 0, 1))[..., None]
    height = np.where(z > .12, .56 + .44 * z, ground + .1 * n)
    return base * (1 - on) + metal * on, height


def _enamel_field(w, h, seed):
    """Violet enamel: deep, clouded, tiny flecks caught in it."""
    n = np.asarray(Image.fromarray((_tile_noise(256, 3, seed, 5) * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC), float) / 255
    f = np.asarray(Image.fromarray((_tile_noise(256, 24, seed + 1, 2) * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC), float) / 255
    t = np.clip(.28 + .62 * n + np.clip(f - .74, 0, 1) * 1.6, 0, 1)
    return _ramp(t, VIOLET)


def limb(w=512, h=512, seed=4100):
    """The shell of a limb (U round it, V down it): three long violet panels framed in gold, scrollwork at both ends."""
    r = Relief(w, h)
    r.bar(0, 20), r.bar(h - 20, h)
    r.beads(29, 5, 40), r.beads(h - 29, 5, 40)
    for k in range(4):
        x = k * w / 4
        r.rib(x - 7, x + 7, 0, h)
        r.rib(x - 13, x - 10, 30, h - 30, .55), r.rib(x + 10, x + 13, 30, h - 30, .55)
        c = x + w / 8
        for end, s in ((44, 1), (h - 44, -1)):
            for side in (-1, 1):
                r.spiral(c + side * 26, end + s * 22, 19, -math.pi / 2 * s + side * .2, 1.4, 5, 2.4, hand=-side * s)
                r.leaf(c + side * 6, end + s * 34, s * math.pi / 2 - side * .35, 46, -.5 * side * s)
                r.leaf(c + side * 34, end + s * 40, s * math.pi / 2 + side * -.1, 30, .9 * side * s)
            r.leaf(c, end + s * 30, s * math.pi / 2, 74, 0)
            r.dot(c, end + s * 20, 8)
        # A slender flourish in the middle of the panel
        r.stroke([(c, h * .36), (c, h * .64)], 2.2, 2.2, .7)
        r.dot(c, h * .5, 7)
        for s in (-1, 1):
            r.spiral(c + 11, h * .5 + s * 22, 9, math.pi, 1.2, 2.6, 1.4, hand=s)
            r.spiral(c - 11, h * .5 - s * 22, 9, 0, 1.2, 2.6, 1.4, hand=s)
    return _save(*_gilt(r.z, seed, _enamel_field(w, h, seed)))


def chased(w=512, h=256, seed=4120):
    """Gold worked all over: a running scroll between beaded borders."""
    r = Relief(w, h)
    for y in (0, h - 22):
        r.bar(y, y + 22)
    r.beads(33, 7, 28), r.beads(h - 33, 7, 28)
    r.rinceau(h / 2, 52, 3, 8)
    return _save(*_gilt(r.z, seed, ground=.3))


def lame(w=512, h=128, seed=4130):
    """A band of violet enamel between gold edges, a thin running scroll on it: overlapping plates, the backs of hands."""
    r = Relief(w, h)
    r.bar(0, 15), r.bar(h - 15, h)
    r.rinceau(h / 2, 27, 4, 4.2)
    return _save(*_gilt(r.z, seed, _enamel_field(w, h, seed)))


def plate(size=256, seed=4140, tint=None):
    """A square plate: a frame, rivets at its corners, enamel (or plain metal) within, a rosette in the middle."""
    r = Relief(size, size)
    for a, b in ((0, 16), (size - 16, size)):
        r.bar(a, b), r.rib(a, b, 0, size)
    for x in (30, size - 30):
        for y in (30, size - 30):
            r.dot(x, y, 8)
            r.spiral(x + (18 if x < size / 2 else -18), y + (18 if y < size / 2 else -18), 20, math.atan2(y - size / 2, x - size / 2), 1.3, 5, 2,
                     hand=1 if (x < size / 2) == (y < size / 2) else -1)
    for k in range(8):
        a = k * math.pi / 4
        r.leaf(size / 2 + math.cos(a) * 10, size / 2 + math.sin(a) * 10, a, 40, .35)
    r.dot(size / 2, size / 2, 13)
    return _save(*_gilt(r.z, seed, _enamel_field(size, size, seed)))


def brushed(size=256, seed=4160):
    """Plain metal, to be tinted: drawn along U, rubbed bright, pitted, a few scratches."""
    fine = np.asarray(Image.fromarray((_tile_noise(256, 32, seed, 3) * 255).astype(np.uint8)), float) / 255
    streak = np.asarray(Image.fromarray((_tile_noise(256, 48, seed + 1, 2) * 255).astype(np.uint8)).resize((2048, 256)).crop((0, 0, 256, 256)), float) / 255
    streak = (streak + streak[:, ::-1]) / 2
    broad = _tile_noise(size, 3, seed + 2, 5)
    t = np.clip(.52 + .3 * (broad - .3) + .10 * (streak - .5) + .06 * (fine - .5), 0, 1)
    h = np.clip(.80 + .035 * (streak - .5) + .05 * (fine - .5) - .2 * np.clip(broad - .72, 0, 1), .58, 1)
    return _save(_ramp(t, NEUTRAL), h)


def dial(size=512, seed=4180):
    """The face of a wheel, to be tinted: turned in rings, a circle of runes inlaid in violet, rivets; the middle is its hub."""
    yy, xx = (np.mgrid[0:size, 0:size] + .5) / size * 2 - 1
    r, a = np.hypot(xx, yy), np.arctan2(yy, xx)
    z = .8 + .004 * np.sin(r * 260)
    for at, w in ((.985, .03), (.86, .012), (.62, .012), (.40, .02), (.20, .014)):
        z -= .3 * np.exp(-((r - at) / w) ** 2)
    img = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(img)
    rng = np.random.default_rng(seed)
    for k in range(24):
        _rune(d, size / 2, size / 2, size / 2 * .74, k / 24 * 2 * math.pi, size * .045, rng, 5)
    cut = np.asarray(img.filter(ImageFilter.GaussianBlur(1)), float) / 255
    for k in range(12):
        t = (k + .5) / 12 * 2 * math.pi
        z = np.maximum(z, .72 + .28 * np.sqrt(np.clip(1 - np.hypot(xx - math.cos(t) * .92, yy - math.sin(t) * .92) ** 2 / .0011, 0, 1)))
    n = np.asarray(Image.fromarray((_tile_noise(256, 5, seed, 5) * 255).astype(np.uint8)).resize((size, size), Image.BICUBIC), float) / 255
    # Turned metal: the light lies across it in bright sectors, and a fine grain of rings
    shine = .5 + .5 * np.cos(2 * a + .6) + .35 * (.5 + .5 * np.cos(6 * a - 1.1))
    t = np.clip(.36 + .46 * shine + .08 * (n - .5) + .35 * (z - .8) + .015 * np.sin(r * 190), 0, 1)
    rgb = _ramp(t, NEUTRAL) * (.45 + .55 * np.clip((z - .4) / .35, 0, 1))[..., None]
    k = np.clip(cut * 1.3, 0, 1)[..., None]
    rgb = rgb * (1 - k) + np.array([150, 84, 255]) * (rgb.max() / 255 if rgb.max() > 2 else 1 / 255) * k
    z = np.clip(z, .58, 1) * (1 - k[..., 0]) + .30 * k[..., 0]
    return _save(rgb, z)


def _rune(d, cx, cy, R, a, s, rng, w):
    """One made-up sign (a stave, its branches) set upright on a circle, at angle {a}."""
    def at(x, y):
        rr = R + y * s
        ang = a + x * s / R
        return cx + math.cos(ang) * rr, cy + math.sin(ang) * rr
    lines = [((0, -1), (0, 1))]
    for _ in range(int(rng.integers(2, 4))):
        y = rng.choice([-1, -.4, .2, .8])
        side = rng.choice([-1, 1])
        lines.append(((0, y), (side * .75, y + rng.choice([-.7, .7, 0]))))
    if rng.random() < .4:
        lines.append(((-.75, -.8), (-.75, .8)))
    for p, q in lines:
        d.line([at(*p), at(*q)], fill=255, width=w)


def ring_of_runes(size=512, seed=4200):
    """A circuit of light, for the ground and the air: rings, runes, and traces that run from node to node."""
    S = size
    img = Image.new("L", (S, S), 0)
    d = ImageDraw.Draw(img)
    c = S / 2
    rng = np.random.default_rng(seed)
    for r, w in ((.97, 4), (.93, 2), (.74, 3), (.42, 2), (.38, 4)):
        d.ellipse((c - r * c, c - r * c, c + r * c, c + r * c), outline=255, width=w)
    for k in range(32):
        _rune(d, c, c, c * .835, k / 32 * 2 * math.pi, S * .026, rng, 4)
    # The traces: out from the inner ring, bent once along a circle, into a node by the outer
    for k in range(18):
        a = k / 18 * 2 * math.pi + rng.random() * .12
        r0, r1, bend = .42, .74 if k % 3 else .66, rng.choice([-1, 1]) * (.08 + .1 * rng.random())
        mid = .50 + .14 * rng.random()
        pts = [(c + math.cos(a) * r0 * c, c + math.sin(a) * r0 * c), (c + math.cos(a) * mid * c, c + math.sin(a) * mid * c)]
        pts += [(c + math.cos(a + bend * t) * mid * c, c + math.sin(a + bend * t) * mid * c) for t in (.33, .66, 1)]
        pts.append((c + math.cos(a + bend) * r1 * c, c + math.sin(a + bend) * r1 * c))
        d.line(pts, fill=230, width=3)
        x, y = pts[-1]
        if k % 3 == 0:
            d.ellipse((x - 7, y - 7, x + 7, y + 7), outline=255, width=3)
    for k in range(6):
        a = k / 6 * 2 * math.pi
        d.line((c + math.cos(a) * .38 * c, c + math.sin(a) * .38 * c, c + math.cos(a + 2 * math.pi / 3) * .38 * c, c + math.sin(a + 2 * math.pi / 3) * .38 * c), fill=200, width=3)
    line = np.asarray(img, float) / 255
    halo = np.asarray(img.filter(ImageFilter.GaussianBlur(7)), float) / 255
    v = np.clip(line + halo * .9, 0, 1)
    out = np.empty((S, S, 4), np.uint8)
    out[..., 0] = out[..., 1] = out[..., 2] = v * 255
    out[..., 3] = 255
    return Image.fromarray(out, "RGBA")


def script(w=512, h=64, seed=4220):
    """A line of runes of light, tiling across."""
    img = Image.new("L", (w, h), 0)
    d = ImageDraw.Draw(img)
    rng = np.random.default_rng(seed)
    for k in range(16):
        x, y, s = (k + .5) * w / 16, h / 2, h * .3
        d.line((x, y - s, x, y + s), fill=255, width=4)
        for _ in range(int(rng.integers(2, 4))):
            yy, side = y + rng.choice([-.9, -.3, .3, .9]) * s, rng.choice([-1, 1])
            d.line((x, yy, x + side * 9, yy + rng.choice([-10, 0, 10])), fill=255, width=4)
    d.line((0, 3, w, 3), fill=150, width=2), d.line((0, h - 4, w, h - 4), fill=150, width=2)
    v = np.clip(np.asarray(img, float) / 255 + np.asarray(img.filter(ImageFilter.GaussianBlur(5)), float) / 255 * .8, 0, 1)
    out = np.empty((h, w, 4), np.uint8)
    out[..., 0] = out[..., 1] = out[..., 2] = v * 255
    out[..., 3] = 255
    return Image.fromarray(out, "RGBA")


def tome(size=256, seed=4240):
    """A cover: wine-red leather, gold corners and frame, a wheel on it."""
    r = Relief(size, size)
    for a, b in ((8, 16), (size - 16, size - 8)):
        r.bar(a, b, .8), r.rib(a, b, 0, size, .8)
    for x in (0, size):
        for y in (0, size):
            for k in range(3):
                r.dot(x, y, 46 - k * 12, .7 + .1 * k)
    for k in range(48):
        a = k / 48 * 2 * math.pi
        r.dot(size / 2 + math.cos(a) * 46, size / 2 + math.sin(a) * 46, 6 if k % 4 else 11)
    for k in range(6):
        a = k / 6 * 2 * math.pi
        r.stroke([(size / 2, size / 2), (size / 2 + math.cos(a) * 44, size / 2 + math.sin(a) * 44)], 4)
    r.dot(size / 2, size / 2, 13)
    n = _tile_noise(size, 10, seed, 4)
    field = _ramp(np.clip(.2 + .7 * n, 0, 1), [(0, (42, 6, 14)), (.5, (104, 18, 34)), (1, (150, 38, 52))])
    return _save(*_gilt(r.z, seed, field))


def gem(size=64, seed=4260):
    """A round violet stone: clouded, lighter to one side (the shader gives it its gloss)."""
    n = _tile_noise(size, 3, seed, 4)
    yy = np.linspace(0, 1, size)[:, None]
    rgb = _ramp(np.clip(.25 + .5 * n + .35 * (1 - yy), 0, 1), [(0, (52, 18, 104)), (.5, (134, 70, 216)), (1, (222, 176, 255))])
    return _save(rgb, np.full((size, size), .3) + .08 * n)


# ---------------------------------------------------------------- the arms built in blocks

VIOLETS = [(48, 20, 78), (78, 34, 128), (106, 48, 170), (128, 62, 200), (156, 92, 226), (192, 140, 246)]
GOLDS = [(92, 54, 16), (138, 88, 28), (184, 126, 48), (218, 166, 76), (242, 204, 116), (255, 236, 176)]
STEELS = [(58, 54, 72), (92, 88, 108), (128, 124, 146), (166, 162, 184), (206, 204, 222), (240, 240, 250)]
IRONS = [(30, 26, 36), (46, 42, 54), (62, 58, 72), (82, 76, 92), (106, 100, 118), (136, 130, 150)]
COPPERS = [(88, 40, 22), (130, 62, 36), (172, 88, 54), (206, 118, 78), (234, 156, 112), (252, 204, 166)]
BRONZES = [(54, 32, 20), (82, 50, 32), (112, 70, 44), (144, 94, 60), (174, 122, 82), (206, 158, 116)]
LEATHERS = [(44, 22, 26), (66, 34, 38), (90, 48, 50), (112, 64, 62), (138, 86, 80), (166, 112, 102)]
ROSES = [(92, 22, 72), (142, 40, 106), (194, 66, 144), (232, 102, 178), (250, 152, 210), (255, 210, 236)]
GEMS = [(98, 44, 176), (138, 72, 224), (176, 108, 250), (208, 152, 255), (234, 200, 255), (255, 244, 255)]


PATINA = [(40, 92, 84), (62, 128, 114), (96, 166, 146)]



def _emblem():
    """Inlaid at the middle of the great plates, 9 x 7: a lozenge of gold (g lit, G in shadow) in a line cut dark (d)."""
    return ("....d....", "..ddgdd..", ".dggdgGd.", "dggd.dGGd", ".dggdGGd.", "..ddGdd..", "....d....")


def blocks():
    """128 x 128: the materials of the arms built in blocks (client/render/steam/Skin), 32 x 32 each, painted as metal: an
    edge that catches the light above and on the left and falls into shadow below and on the right, a second line within it,
    rivets in the corners, a sheen across, and what is particular to each (engraving, hammer marks, brushing, patina). Their
    edge is kept as it is round a face of any size; what is in their middle stays in the middle of it."""
    rng = np.random.default_rng(4400)
    img = Image.new("RGB", (128, 128), VIOLETS[1])

    def tile(tx, ty, ramp, rivets=None, sheen=1.0, hammer=0, brush=0, art=None, colours=None, patina=0, line=False):
        lvl = np.full((32, 32), 2.75)
        yy, xx = np.mgrid[0:32, 0:32]
        # Two streaks of light across it, darker towards its lower right corner
        d = xx + yy * .8
        lvl += sheen * (.95 * np.exp(-((d - 18) / 4.2) ** 2) + .55 * np.exp(-((d - 30) / 1.8) ** 2)) - .55 * np.clip((d - 34) / 18, 0, 1)
        if hammer:
            for _ in range(hammer):
                x, y = rng.integers(3, 28, 2)
                lvl[y, x] += .8
                lvl[y + 1, x + 1] -= .8
                lvl[y, x + 1] += .3
        if brush:
            lvl += np.repeat(rng.normal(0, brush, (32, 1)), 32, 1) + rng.normal(0, brush * .4, (32, 32))
        if line:
            # A line cut along the border, its lower lip lit
            for i in range(5, 27):
                for (x, y, v) in ((i, 5, 1.0), (i, 26, 1.0), (5, i, 1.0), (26, i, 1.0)):
                    lvl[y, x] = v
                for (x, y) in ((i, 6), (6, i)):
                    if 5 < i < 26:
                        lvl[y, x] = max(lvl[y, x], 4)
        # The edges last
        lvl[0, :], lvl[:, 0] = 4.9, 4.7
        lvl[1, 1:31], lvl[1:31, 1] = 3.9, 3.7
        lvl[31, :], lvl[:, 31] = .6, .9
        lvl[30, 1:31], lvl[1:31, 30] = 1.6, 1.8
        lvl[0, 31] = lvl[31, 0] = 2.4
        lvl[0, 0] = 5.4
        rgb = np.array([[ramp[int(np.clip(round(v), 0, 5))] for v in row] for row in lvl], dtype=np.uint8)
        if patina:
            for _ in range(patina):
                x, y = int(rng.integers(2, 30)), int(27 + rng.integers(0, 4)) if rng.random() < .7 else int(rng.integers(2, 30))
                rgb[min(y, 30), x] = PATINA[int(rng.integers(0, 3))]
        if rivets is not None:
            for (x, y) in ((3, 3), (27, 3), (3, 27), (27, 27)):
                rgb[y:y + 2, x:x + 2] = rivets[4]
                rgb[y, x] = rivets[5]
                rgb[y + 1, x + 1] = rivets[2]
                rgb[y + 2, x:x + 3] = ramp[1]
                rgb[y:y + 2, x + 2] = ramp[1]
        if art:
            oy, ox = 16 - len(art) // 2, 16 - len(art[0]) // 2
            for y, row in enumerate(art):
                for x, k in enumerate(row):
                    if k != ".":
                        rgb[oy + y, ox + x] = colours[k]
        img.paste(Image.fromarray(rgb), (tx, ty))

    inlay = {"g": GOLDS[5], "G": GOLDS[3], "d": BRONZES[0]}
    # Violet enamel in a gold frame; polished gold; bronze engraved and inlaid; brushed steel
    tile(0, 0, VIOLETS, sheen=1.5)
    frame = np.array(img.crop((0, 0, 32, 32)))
    for i in range(32):
        for (x, y, c) in ((i, 0, 5), (0, i, 4), (i, 31, 1), (31, i, 2), (i, 1, 3), (1, i, 3), (i, 30, 2), (30, i, 2)):
            frame[y, x] = GOLDS[c]
        if 1 < i < 30:
            for (x, y) in ((i, 2), (2, i), (i, 29), (29, i)):
                frame[y, x] = VIOLETS[0]
    img.paste(Image.fromarray(frame), (0, 0))
    tile(32, 0, GOLDS, sheen=1.25)
    tile(64, 0, BRONZES, rivets=GOLDS, art=_emblem(), colours=inlay, brush=.16)
    tile(96, 0, STEELS, sheen=.4, brush=.22)
    # Dark iron; hammered copper with its patina; a violet stone and a pink one, cut in facets
    tile(0, 32, IRONS, rivets=STEELS, brush=.2)
    tile(32, 32, COPPERS, rivets=GOLDS, hammer=16, patina=11)
    for tx, ty, ramp in ((64, 32, GEMS), (96, 32, ROSES)):
        for y in range(32):
            for x in range(32):
                e = min(x, y, 31 - x, 31 - y)
                if e < 9:
                    v = 5 if y == e and x != e else 3.6 if x == e else 1 if 31 - y == e else 1.9
                    v += .7 if e in (0, 8) and v > 3 else 0
                else:
                    v = 3.2 + (1.4 if x + y < 27 else 0) - (.8 if x + y > 37 else 0)
                img.putpixel((tx + x, ty + y), ramp[max(0, min(5, round(v)))])
        for (x, y) in ((11, 11), (12, 11), (11, 12), (13, 11), (12, 12), (18, 19)):
            img.putpixel((tx + x, ty + y), (255, 255, 255))
    # A wheel's face: its rim, its spokes, its hub, the dark between them
    for y in range(32):
        for x in range(32):
            dx, dy = x - 15.5, y - 15.5
            r, turn = math.hypot(dx, dy), math.degrees(math.atan2(dy, dx)) % 60
            spoke = min(turn, 60 - turn) * r < 105
            v = (3.4 if r < 4 else 1.2 if r < 5 else (2.9 if spoke else .2) if r < 10.5 else 3.2) - .055 * (dx + dy) + (1 if 13 < r < 14.2 else 0)
            img.putpixel((x, 64 + y), GOLDS[max(0, min(5, round(v)))] if v > .4 or r < 5 else IRONS[0])
    # Wine leather, stitched; plain bronze, brushed and riveted; violet enamel alone
    tile(32, 64, LEATHERS, sheen=.4, hammer=26)
    for i in range(3, 29, 3):
        for (x, y) in ((i, 3), (i, 28), (3, i), (28, i)):
            img.putpixel((32 + x, 64 + y), GOLDS[4])
    tile(64, 64, BRONZES, rivets=GOLDS, brush=.24, sheen=.9)
    tile(96, 64, VIOLETS, sheen=1.7)
    # A beaded edge of gold, for thin lines: bead after bead, lit above, dark between
    for y in range(32):
        for x in range(32):
            k = x % 4
            up = min(y, 31 - y)
            v = (4.8, 4.2, 3.0, 1.2)[k] if 0 < up else (5.2, 4.4, 3.4, 2.2)[k]
            v -= 0 if y < 16 else 1.3 if y < 31 else 2.2
            img.putpixel((x, 96 + y), GOLDS[max(0, min(5, round(v)))])
    # The links of the harness's arms, 9 x 6: a shell of enamel between two edges of gold; the dark neck between two shells
    shell = ("545454543", None, None, None, None, "323232321")
    for y, row in enumerate(shell):
        for x in range(9):
            glint = 2 if (x, y) in ((1, 1), (2, 1), (1, 2)) else 0
            img.putpixel((32 + x, 96 + y), GOLDS[int(row[x])] if row else VIOLETS[max(0, min(5, (4, 3, 3, 4, 3, 3, 3, 2, 1)[x] - (y - 1) // 2 + glint))])
    for y in range(6):
        for x in range(9):
            img.putpixel((48 + x, 96 + y), BRONZES[max(0, (3, 1, 3, 1, 2, 0)[y] - (1 if x > 6 else 0) + (1 if x == 1 else 0))])
    # The energy that runs through the prosthesis, 4 x 4: nearly white, for the colour it is drawn in (SteamArm#flow)
    for y in range(4):
        for x in range(4):
            img.putpixel((64 + x, 96 + y), (255, 255, 255) if x in (1, 2) else (214, 186, 208))
    g.save(img, "textures/entity/steam/blocks.png")


def textures():
    blocks()
    return {"limb": limb(), "chased": chased(), "lame": lame(), "plate": plate(), "brushed": brushed(), "dial": dial(), "circuit": ring_of_runes(), "script": script(), "tome": tome(),
            "gem": gem(), **{f"tome_{n}": steam_tome.spread(n, _tile_noise) for n in range(4)}}


# ---------------------------------------------------------------- pictures: wheels, hands, tools

SSG = (232, 178, 84, 255)
DARK, BRASS, LIGHT = (78, 44, 16, 255), (206, 146, 62, 255), (255, 226, 150, 255)
COPPER, COPPER_DARK = (208, 112, 68, 255), (92, 40, 22, 255)
PURPLE, PURPLE_DARK, PURPLE_LIGHT = (124, 58, 190, 255), (46, 18, 84, 255), (206, 160, 255, 255)
STEEL, STEEL_DARK, STEEL_LIGHT = (164, 160, 184, 255), (62, 58, 80, 255), (240, 240, 255, 255)


def _gear_points(cx, cy, r, teeth, depth, turn=0):
    out = []
    for k in range(teeth):
        for f, rr in ((-.30, r), (-.20, r + depth), (.20, r + depth), (.30, r)):
            a = (k + f) / teeth * 2 * math.pi + turn
            out.append((cx + math.cos(a) * rr, cy + math.sin(a) * rr))
    return out


def _gear(d, S, cx, cy, r, teeth, depth, light=LIGHT, mid=BRASS, dark=DARK, spokes=5, hub=.30, turn=0, hole=(0, 0, 0, 0), gem=True, w=.02):
    """A wheel at (cx, cy), all in parts of the picture: outlined, lit from above, hollow between its spokes."""
    cx, cy, r, depth, w = cx * S, cy * S, r * S, depth * S, w * S
    d.polygon(_gear_points(cx, cy, r + w, teeth, depth, turn), fill=dark)
    d.polygon(_gear_points(cx - w * .2, cy - w * .4, r - w * .2, teeth, depth, turn), fill=mid)
    d.arc((cx - r * .93, cy - r * .93, cx + r * .93, cy + r * .93), 190, 320, fill=light, width=max(1, int(w * .8)))
    inner = r * .70
    d.ellipse((cx - inner, cy - inner, cx + inner, cy + inner), fill=dark)
    k = inner - w
    d.ellipse((cx - k, cy - k, cx + k, cy + k), fill=hole)
    for i in range(spokes):
        a = i / spokes * 2 * math.pi + turn + .3
        d.line((cx, cy, cx + math.cos(a) * r * .74, cy + math.sin(a) * r * .74), fill=dark, width=max(2, int(r * .26)))
        d.line((cx, cy, cx + math.cos(a) * r * .76, cy + math.sin(a) * r * .76), fill=mid, width=max(1, int(r * .15)))
    h = r * hub
    d.ellipse((cx - h - w, cy - h - w, cx + h + w, cy + h + w), fill=dark)
    d.ellipse((cx - h, cy - h, cx + h, cy + h), fill=mid)
    if gem:
        _stone(d, cx, cy, h * .72)


def _stone(d, cx, cy, r):
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=PURPLE_DARK)
    d.ellipse((cx - r * .84, cy - r * .84, cx + r * .84, cy + r * .84), fill=PURPLE)
    d.ellipse((cx - r * .62, cy - r * .70, cx + r * .30, cy + r * .12), fill=PURPLE_LIGHT)
    d.ellipse((cx - r * .42, cy - r * .56, cx - r * .06, cy - r * .22), fill=(255, 250, 255, 255))


def _slab(d, S, pts, fill, edge, w=.02, light=None):
    q = [(x * S, y * S) for x, y in pts]
    d.polygon(q, fill=fill)
    d.line(q + [q[0], q[1]], fill=edge, width=max(1, int(w * S)), joint="curve")
    if light:
        d.line([(q[0][0] + w * S, q[0][1] + w * S), (q[1][0] - w * S, q[1][1] + w * S)], fill=light, width=max(1, int(w * S * .7)))


def _turned(d, S, a, b, wa, wb, fill, edge=DARK, light=None, w=.02):
    """A round length of something from {a} to {b}, {wa} and {wb} thick at its ends."""
    ax, ay, bx, by = a[0], a[1], b[0], b[1]
    n = math.hypot(bx - ax, by - ay)
    nx, ny = -(by - ay) / n, (bx - ax) / n
    pts = [(ax + nx * wa / 2, ay + ny * wa / 2), (bx + nx * wb / 2, by + ny * wb / 2), (bx - nx * wb / 2, by - ny * wb / 2), (ax - nx * wa / 2, ay - ny * wa / 2)]
    _slab(d, S, pts, fill, edge, w)
    if light:
        k = -.22 if ny > 0 else .22
        d.line([((ax + nx * wa * k) * S, (ay + ny * wa * k) * S), ((bx + nx * wb * k) * S, (by + ny * wb * k) * S)], fill=light, width=max(1, int(min(wa, wb) * .16 * S)))


# Each of the arm's hands, pointing up, about (.5, .5): on its panel, and in small on the spell's icon

def draw_hand(d, S, o=1.0):
    _slab(d, S, [(.32, .54), (.66, .52), (.64, .80), (.38, .80)], PURPLE, DARK)
    for x, tip, dx in ((.355, .24, -.05), (.455, .14, -.015), (.555, .17, .02), (.645, .28, .06)):
        _turned(d, S, (x, .56), (x + dx * .5, (.56 + tip) / 2 + .02), .085, .075, PURPLE, DARK, PURPLE_LIGHT)
        _slab(d, S, [(x + dx * .5 - .038, (.56 + tip) / 2 + .02), (x + dx * .5 + .038, (.56 + tip) / 2 + .02), (x + dx, tip)], BRASS, DARK)
        for y in (.55, (.56 + tip) / 2 + .02):
            k = .5 * (1 if y > .5 else 1) * dx if y < .5 else 0
            d.ellipse(((x + k - .045) * S, (y - .04) * S, (x + k + .045) * S, (y + .04) * S), fill=BRASS, outline=DARK, width=max(1, int(.012 * S)))
    _turned(d, S, (.36, .70), (.20, .54), .10, .08, PURPLE, DARK, PURPLE_LIGHT)
    _slab(d, S, [(.23, .50), (.16, .57), (.11, .40)], BRASS, DARK)
    _slab(d, S, [(.32, .78), (.70, .78), (.74, .90), (.28, .90)], BRASS, DARK, light=LIGHT)
    _stone(d, .5 * S, .66 * S, .085 * S)


def draw_cannon(d, S, o=1.0):
    _turned(d, S, (.5, .92), (.5, .70), .42, .36, BRASS, DARK, LIGHT)
    _turned(d, S, (.5, .70), (.5, .28), .30, .24, PURPLE, DARK, PURPLE_LIGHT)
    for y in (.60, .49, .38):
        _turned(d, S, (.5, y + .03), (.5, y - .03), .36, .35, COPPER, COPPER_DARK)
    _slab(d, S, [(.37, .30), (.63, .30), (.72, .12), (.28, .12)], BRASS, DARK)
    d.ellipse((.28 * S, .06 * S, .72 * S, .19 * S), fill=LIGHT, outline=DARK, width=max(1, int(.018 * S)))
    d.ellipse((.36 * S, .085 * S, .64 * S, .165 * S), fill=PURPLE_LIGHT, outline=PURPLE_DARK, width=max(1, int(.018 * S)))
    _stone(d, .5 * S, .80 * S, .085 * S)


def draw_lamp(d, S, o=1.0):
    # A street lamp: its foot, its post, its scrolls, and the lantern alight
    _slab(d, S, [(.34, .84), (.66, .84), (.72, .95), (.28, .95)], BRASS, DARK, light=LIGHT)
    _turned(d, S, (.5, .86), (.5, .56), .115, .085, (70, 62, 84, 255), DARK, (122, 112, 142, 255))
    _slab(d, S, [(.41, .69), (.59, .69), (.59, .74), (.41, .74)], BRASS, DARK)
    for s in (-1, 1):
        for w, c in ((.050, DARK), (.026, SSG)):
            d.line([((.5 + s * .05) * S, .66 * S), ((.5 + s * .15) * S, .63 * S), ((.5 + s * .17) * S, .565 * S)], fill=c, width=max(2, int(w * S)), joint="curve")
    _slab(d, S, [(.35, .20), (.65, .20), (.60, .54), (.40, .54)], (255, 196, 92, 255), DARK)
    _slab(d, S, [(.42, .23), (.58, .23), (.55, .52), (.45, .52)], (255, 232, 160, 255), (255, 214, 120, 255), .01)
    _slab(d, S, [(.5, .26), (.545, .41), (.5, .50), (.455, .41)], (255, 255, 240, 255), (255, 170, 60, 255), .014)
    for a, e in (((.35, .20), (.40, .54)), ((.65, .20), (.60, .54))):
        d.line([(a[0] * S, a[1] * S), (e[0] * S, e[1] * S)], fill=DARK, width=max(2, int(.052 * S)))
        d.line([(a[0] * S, a[1] * S), (e[0] * S, e[1] * S)], fill=SSG, width=max(1, int(.026 * S)))
    _slab(d, S, [(.385, .53), (.615, .53), (.575, .585), (.425, .585)], BRASS, DARK, light=LIGHT)
    _slab(d, S, [(.28, .21), (.36, .13), (.44, .075), (.56, .075), (.64, .13), (.72, .21)], PURPLE, DARK, light=PURPLE_LIGHT)
    _slab(d, S, [(.27, .19), (.73, .19), (.73, .225), (.27, .225)], BRASS, DARK, .014)
    _stone(d, .5 * S, .055 * S, .038 * S)


def draw_pincer(d, S, o=1.0):
    for s in (-1, 1):
        q = lambda x, y: ((.5 + s * x) * S, y * S)
        for w, c in ((.135, DARK), (.095, PURPLE)):
            d.line([q(.10, .70), q(.27, .54), q(.29, .36)], fill=c, width=max(2, int(w * S)), joint="curve")
        for w, c in ((.115, DARK), (.075, SSG)):
            d.line([q(.29, .36), q(.24, .20), q(.11, .10)], fill=c, width=max(2, int(w * S)), joint="curve")
        d.polygon([q(.17, .17), q(.13, .06), q(.015, .11)], fill=SSG, outline=DARK)
        for y in (.32, .24):
            d.polygon([q(.24, y - .03), q(.24, y + .035), q(.14, y + .01)], fill=STEEL_LIGHT, outline=STEEL_DARK)
        d.ellipse((*[v - .055 * S for v in q(.29, .37)], *[v + .055 * S for v in q(.29, .37)]), fill=BRASS, outline=DARK, width=max(1, int(.016 * S)))
    _gear(d, S, .5, .76, .155, 10, .035, hub=.55, spokes=0, hole=BRASS)


def draw_spring(d, S, o=1.0):
    _slab(d, S, [(.24, .84), (.76, .84), (.72, .94), (.28, .94)], BRASS, DARK, light=LIGHT)
    for i in range(5):
        y = .82 - i * .095
        d.line([(.30 * S, y * S), (.70 * S, (y - .055) * S)], fill=DARK, width=max(2, int(.085 * S)))
        d.line([(.31 * S, y * S), (.69 * S, (y - .055) * S)], fill=SSG if i % 2 == 0 else COPPER, width=max(1, int(.05 * S)))
    _slab(d, S, [(.22, .26), (.78, .26), (.80, .38), (.20, .38)], PURPLE, DARK, light=PURPLE_LIGHT)
    _slab(d, S, [(.28, .18), (.72, .18), (.78, .26), (.22, .26)], BRASS, DARK, light=LIGHT)
    for x in (.34, .5, .66):
        _slab(d, S, [(x - .055, .19), (x + .055, .19), (x, .05)], SSG, DARK)
    _stone(d, .5 * S, .32 * S, .05 * S)


FORMS = {"hand": draw_hand, "cannon": draw_cannon, "lamp": draw_lamp, "pincer": draw_pincer, "spring": draw_spring}


def panel():
    """The arm's panel: its great wheel, the medallions meshed with it, their light, the middle, and the five hands."""
    S, out = 1024, {}
    def picture(fn):
        img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        fn(ImageDraw.Draw(img), img)
        return img.resize((256, 256), Image.LANCZOS)
    def wheel(d, img):
        c = S / 2
        d.polygon(_gear_points(c, c, .455 * S, 36, .040 * S), fill=DARK)
        d.polygon(_gear_points(c, c - .003 * S, .445 * S, 36, .038 * S), fill=BRASS)
        for r, w, col in ((.44, .008, LIGHT), (.345, .010, DARK), (.335, .008, LIGHT)):
            d.ellipse((c - r * S, c - r * S, c + r * S, c + r * S), outline=col, width=int(w * S))
        rng = np.random.default_rng(4300)
        for k in range(22):
            _rune(d, c, c, .39 * S, k / 22 * 2 * math.pi, .030 * S, rng, 9)
        # The runes were drawn in a flat 255: made violet, with the rest left as it is
        a = np.asarray(img).copy()
        lit = (a[..., :3] == np.array([255, 0, 0])).all(-1)
        a[lit] = (150, 84, 240, 255)
        img.paste(Image.fromarray(a, "RGBA"))
        d.ellipse((c - .30 * S, c - .30 * S, c + .30 * S, c + .30 * S), fill=(0, 0, 0, 0))
        for k in range(8):
            t = k / 8 * 2 * math.pi
            for w, col in ((.060, DARK), (.040, BRASS), (.010, LIGHT)):
                d.line((c + math.cos(t) * .12 * S, c + math.sin(t) * .12 * S, c + math.cos(t) * .315 * S, c + math.sin(t) * .315 * S), fill=col, width=int(w * S))
        d.ellipse((c - .30 * S, c - .30 * S, c + .30 * S, c + .30 * S), outline=DARK, width=int(.012 * S))
    def medal(d, img):
        c = S / 2
        d.polygon(_gear_points(c, c, .435 * S, 18, .058 * S), fill=COPPER_DARK)
        d.polygon(_gear_points(c, c - .005 * S, .422 * S, 18, .054 * S), fill=COPPER)
        for r, w, col in ((.405, .012, (255, 196, 160, 255)), (.375, .012, COPPER_DARK), (.362, .030, BRASS), (.335, .010, DARK)):
            d.ellipse((c - r * S, c - r * S, c + r * S, c + r * S), outline=col, width=int(w * S))
        d.ellipse((c - .325 * S, c - .325 * S, c + .325 * S, c + .325 * S), fill=(34, 18, 58, 235))
        for k in range(12):
            t = k / 12 * 2 * math.pi
            x, y = c + math.cos(t) * .348 * S, c + math.sin(t) * .348 * S
            d.ellipse((x - .012 * S, y - .012 * S, x + .012 * S, y + .012 * S), fill=LIGHT)
    def medal_lit(d, img):
        x, y = np.meshgrid((np.arange(S) + .5) / S - .5, (np.arange(S) + .5) / S - .5)
        r = np.hypot(x, y)
        k = np.exp(-((r - .345) / .022) ** 2) + .55 * np.clip(1 - r / .33, 0, 1) ** .6 + .5 * np.exp(-np.clip(r - .36, 0, None) / .05) * (r > .36)
        a = np.dstack([np.full_like(k, 196), np.full_like(k, 136), np.full_like(k, 255), np.clip(k * 200 * np.clip((.5 - r) / .06, 0, 1), 0, 255)])
        img.paste(Image.fromarray(a.astype(np.uint8), "RGBA"))
    def hub(d, img):
        c = S / 2
        for r, col in ((.47, DARK), (.455, BRASS), (.40, DARK), (.385, (40, 22, 66, 255))):
            d.ellipse((c - r * S, c - r * S, c + r * S, c + r * S), fill=col)
        d.arc((c - .435 * S, c - .435 * S, c + .435 * S, c + .435 * S), 190, 330, fill=LIGHT, width=int(.02 * S))
    for name, fn in (("wheel", wheel), ("medal", medal), ("medal_lit", medal_lit), ("hub", hub)):
        out[name] = picture(fn)
    for name, fn in FORMS.items():
        out[name] = picture(lambda d, img: fn(d, S))
    return out


# ---------------------------------------------------------------- icons

BG, NIGHT = (92, 62, 40), (26, 14, 30)


def arm_icon():
    def draw(d, img, S):
        # The forearm, its cuff, and the open hand: few parts and large, to be read at sixteen pixels
        _turned(d, S, (-.06, 1.06), (.34, .66), .46, .36, PURPLE, DARK, PURPLE_LIGHT, .03)
        _turned(d, S, (.29, .71), (.41, .59), .50, .48, SSG, DARK, LIGHT, .03)
        for a, b, c, w in (((.40, .44), (.36, .24), (.47, .09), .13), ((.50, .40), (.56, .20), (.70, .08), .13), ((.60, .48), (.76, .32), (.91, .26), .13), ((.56, .60), (.76, .60), (.86, .50), .12)):
            _turned(d, S, a, b, w, w * .9, PURPLE, DARK, PURPLE_LIGHT, .025)
            _turned(d, S, b, c, w * .95, .02, SSG, DARK, None, .025)
        d.ellipse((.34 * S, .36 * S, .66 * S, .68 * S), fill=PURPLE, outline=DARK, width=int(.03 * S))
        _stone(d, .5 * S, .52 * S, .10 * S)
    return ck.icon(draw, BG, NIGHT)


def aegis_icon():
    def draw(d, img, S):
        d.ellipse((.05 * S, .05 * S, .95 * S, .95 * S), fill=(120, 70, 190, 90), outline=DARK, width=int(.12 * S))
        d.ellipse((.07 * S, .07 * S, .93 * S, .93 * S), outline=SSG, width=int(.075 * S))
        _gear(d, S, .5, .5, .21, 10, .05, spokes=0, hub=.55, hole=BRASS, w=.025)
        for k in range(4):
            a = k * math.pi / 2 + .785
            _gear(d, S, .5 + math.cos(a) * .30, .5 + math.sin(a) * .30, .085, 8, .03, light=(255, 200, 160, 255), mid=COPPER, dark=COPPER_DARK, spokes=0, hub=.4, hole=COPPER, gem=False, w=.02)
    return ck.icon(draw, BG, NIGHT)


def circuit_icon():
    def draw(d, img, S):
        # A pylon, and the lightning it strikes with on either side
        g.glow_spot(img, .5 * S, .30 * S, .40 * S, (190, 120, 255), 1)
        for pts in ([(.56, .30), (.72, .22), (.70, .38), (.95, .34)], [(.44, .28), (.27, .34), (.31, .18), (.05, .22)], [(.56, .36), (.74, .52), (.68, .60), (.92, .80)], [(.44, .36), (.28, .50), (.33, .60), (.09, .78)]):
            q = [(x * S, y * S) for x, y in pts]
            for w, c in ((.105, (120, 60, 220, 220)), (.045, (244, 228, 255, 255))):
                d.line(q, fill=c, width=int(w * S), joint="curve")
        _slab(d, S, [(.30, .84), (.70, .84), (.78, .97), (.22, .97)], SSG, DARK, .03, LIGHT)
        _turned(d, S, (.5, .86), (.5, .50), .20, .13, PURPLE, DARK, PURPLE_LIGHT, .03)
        for s in (-1, 1):
            for w, c in ((.105, DARK), (.060, SSG)):
                d.line([((.5 + s * .06) * S, .56 * S), ((.5 + s * .19) * S, .42 * S), ((.5 + s * .13) * S, .20 * S)], fill=c, width=int(w * S), joint="curve")
        _slab(d, S, [(.5, .06), (.605, .27), (.5, .47), (.395, .27)], PURPLE_LIGHT, PURPLE_DARK, .03)
        _slab(d, S, [(.5, .10), (.5, .44), (.43, .27)], (244, 226, 255, 255), PURPLE_LIGHT, .01)
    return ck.icon(draw, BG, NIGHT)


def harness_icon():
    def draw(d, img, S):
        for s in (-1, 1):
            for y0, x1, y1, x2, y2 in ((.42, .33, .20, .40, .08), (.58, .36, .66, .40, .88)):
                for w, c in ((.12, DARK), (.07, PURPLE if y0 < .5 else COPPER)):
                    d.line([(.5 * S, y0 * S), ((.5 + s * x1) * S, y1 * S), ((.5 + s * x2) * S, y2 * S)], fill=c, width=int(w * S), joint="curve")
                for x, y, r in ((x1, y1, .065), (x2, y2, .085)):
                    d.ellipse(((.5 + s * x - r) * S, (y - r) * S, (.5 + s * x + r) * S, (y + r) * S), fill=SSG, outline=DARK, width=int(.025 * S))
        _gear(d, S, .5, .5, .20, 10, .05, spokes=0, hub=.55, hole=BRASS, w=.025)
    return ck.icon(draw, BG, NIGHT)


def walk_icon():
    def draw(d, img, S):
        for x, y, r, c in ((.22, .84, .13, 0), (.52, .72, .15, 1), (.80, .50, .13, 0)):
            _gear(d, S, x, y, r, 9, .045, light=LIGHT if c else (255, 200, 160, 255), mid=BRASS if c else COPPER, dark=DARK if c else COPPER_DARK, spokes=0, hub=.45, hole=BRASS if c else COPPER, w=.022)
        _slab(d, S, [(.36, .10), (.56, .10), (.58, .34), (.84, .40), (.84, .52), (.34, .52)], PURPLE, DARK, .03)
        _slab(d, S, [(.33, .06), (.59, .06), (.59, .16), (.33, .16)], SSG, DARK, .025)
        d.line([(.36 * S, .47 * S), (.82 * S, .47 * S)], fill=SSG, width=int(.05 * S))
    return ck.icon(draw, BG, NIGHT)


def machine_icon():
    def draw(d, img, S):
        _gear(d, S, .24, .74, .24, 11, .06, light=(255, 200, 160, 255), mid=COPPER, dark=COPPER_DARK, spokes=4, hub=.35, w=.022, hole=NIGHT + (255,))
        _gear(d, S, .78, .76, .22, 11, .06, spokes=4, hub=.35, w=.022, hole=NIGHT + (255,))
        g.glow_spot(img, .5 * S, .36 * S, .42 * S, (190, 120, 255), 1)
        _slab(d, S, [(.5, .03), (.65, .34), (.5, .72), (.35, .34)], PURPLE_LIGHT, PURPLE_DARK, .03)
        _slab(d, S, [(.5, .06), (.5, .70), (.38, .34)], (238, 216, 255, 255), PURPLE_LIGHT, .01)
        for s in (-1, 1):
            for w, c in ((.10, DARK), (.055, SSG)):
                d.line([((.5 + s * .10) * S, .84 * S), ((.5 + s * .27) * S, .52 * S), ((.5 + s * .22) * S, .20 * S)], fill=c, width=int(w * S), joint="curve")
        _slab(d, S, [(.32, .78), (.68, .78), (.74, .94), (.26, .94)], SSG, DARK, .03, LIGHT)
    return ck.icon(draw, BG, NIGHT)


ICONS = (("arcane_prosthesis", arm_icon), ("clockwork_aegis", aegis_icon), ("runic_circuit", circuit_icon), ("gearwrights_harness", harness_icon),
         ("cogwalk", walk_icon), ("great_machine", machine_icon))


def cogwalk_effect():
    img = Image.new("RGBA", (144, 144), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    _gear(d, 144, .5, .66, .24, 10, .06, hub=.45, spokes=0, hole=BRASS, w=.022)
    _slab(d, 144, [(.34, .06), (.54, .06), (.56, .26), (.80, .32), (.80, .42), (.32, .42)], PURPLE, DARK, .03)
    return img.resize((18, 18), Image.LANCZOS)


def _cover(d, img, W, H):
    # A wheel of brass let into the leather, a violet stone at its heart, lesser wheels meshed with it
    big = Image.new("RGBA", (W * 8, H * 8), (0, 0, 0, 0))
    q = ImageDraw.Draw(big)
    S = H * 8
    ox = W / H / 2
    leather = (52, 18, 26, 255)
    for x, y, r, t in ((-.36, -.20, .10, 9), (.38, .20, .12, 10), (.36, -.24, .08, 8), (-.38, .24, .08, 8)):
        _gear(q, S, ox + x, .5 + y, r, t, .035, light=(255, 200, 160, 255), mid=COPPER, dark=COPPER_DARK, spokes=0, hub=.4, hole=COPPER, gem=False, w=.014)
    _gear(q, S, ox, .5, .27, 14, .055, spokes=6, hub=.42, w=.016, hole=leather)
    img.alpha_composite(big.resize((W, H), Image.LANCZOS))


# ---------------------------------------------------------------- sounds

def _ring_of(sec, at, partials, decay, seed=0):
    """Metal struck at {at}: {partials} (pitch, loudness), dying {decay} long."""
    t = _t(sec)
    s = np.clip(t - at, 0, None)
    out = np.zeros_like(t)
    for i, (f, k) in enumerate(partials):
        out += np.sin(2 * np.pi * f * s + i) * k * np.exp(-s / (decay / (1 + i * .35)))
    return out * (t >= at)


def _tick(sec, at, seed, lo=1800, hi=8000, long=.006, k=1.0):
    t = _t(sec)
    s = np.clip(t - at, 0, None)
    return _band(_noise(sec, seed), lo, hi) * np.exp(-s / long) * (t >= at) * k


def _ticks(sec, times, seed, lo=1500, hi=7500, long=.006, ring=2600):
    """A wheel's teeth going by: a click and a little ring at each of {times}."""
    rng = np.random.default_rng(seed)
    t = _t(sec)
    n = _band(_noise(sec, seed + 1), lo, hi)
    out = np.zeros_like(t)
    for at in times:
        i = int(at * RATE)
        s = t[i:] - at
        s = s[:int(.12 * RATE)]
        k, f = .5 + .5 * rng.random(), ring * (1 + .12 * (rng.random() - .5))
        out[i:i + len(s)] += (n[i:i + len(s)] * np.exp(-s / long) * 2 + np.sin(2 * np.pi * f * s) * np.exp(-s / .022) * .45) * k
    return out


def _hiss(sec, at, long, seed, lo=1800, hi=9000):
    t = _t(sec)
    s = np.clip(t - at, 0, None)
    return _band(_noise(sec, seed), lo, hi) * np.clip(s / .02, 0, 1) * np.exp(-s / long) * (t >= at)


def _thump(sec, at, f0, f1, drop, long):
    t = _t(sec)
    s = np.clip(t - at, 0, None)
    return np.sin(2 * np.pi * np.cumsum(f1 + (f0 - f1) * np.exp(-s / drop)) / RATE * (t >= at)) * np.exp(-s / long) * (t >= at)


CLANK = ((311, 1), (742, .7), (1190, .5), (1987, .35), (2890, .2))


def sound_assemble():
    """1.5 s: plates locking one over another, quicker and quicker, a wheel spun up, a last clank and a breath of steam."""
    sec = 1.5
    x = _ticks(sec, [.9 * (1 - (1 - k / 26) ** 1.6) for k in range(26)], 4400)
    for i, at in enumerate((.06, .24, .40, .54, .66, .76)):
        x += _ring_of(sec, at, [(f * (1 + .10 * i), k) for f, k in CLANK], .10) * .28 + _tick(sec, at, 4410 + i, 500, 5000, .012, 1.1)
    x += _ring_of(sec, .90, CLANK, .28) * .55 + _thump(sec, .90, 160, 62, .03, .12) + _hiss(sec, .93, .16, 4420) * .4
    return _done(_hall(np.tanh(x), .8, 4401, .16, 5200), .85)


def sound_fold():
    """1.1 s: the same undone: steam let out, plates sliding home, each lower than the last, a latch."""
    sec = 1.1
    x = _hiss(sec, .02, .12, 4430) * .5 + _ticks(sec, [.75 * (k / 20) ** 1.3 for k in range(20)], 4431, ring=2100)
    for i, at in enumerate((.08, .22, .36, .52)):
        x += _ring_of(sec, at, [(f * (1.25 - .12 * i), k) for f, k in CLANK], .09) * .3 + _tick(sec, at, 4433 + i, 400, 4200, .012, 1)
    x += _tick(sec, .78, 4440, 600, 6000, .01, 1.6) + _thump(sec, .78, 130, 70, .02, .07)
    return _done(_hall(np.tanh(x), .7, 4402, .14, 4600), .8)


def sound_turn():
    """.7 s: the hand going in and another coming out: a ratchet, a clack."""
    sec = .7
    x = _ticks(sec, np.linspace(.01, .30, 13), 4450, ring=3000) + _tick(sec, .34, 4451, 500, 6500, .012, 1.8) + _ring_of(sec, .34, [(f * 1.4, k) for f, k in CLANK], .14) * .5
    return _done(_hall(np.tanh(x + _hiss(sec, .36, .06, 4452) * .25), .5, 4403, .12, 5600), .8)


def sound_laser():
    """1.3 s: a rising whine for an instant, then a hard clear beam that falls in pitch, humming, crackling, metal ringing after it."""
    sec = 1.3
    t = _t(sec)
    s = np.clip(t - .05, 0, None)
    f = 180 + 1500 * np.exp(-s / .16)
    ph = 2 * np.pi * np.cumsum(f) / RATE
    beam = (np.sin(ph) + .5 * np.sin(2.01 * ph) + .35 * np.sign(np.sin(.5 * ph))) * np.exp(-s / .20) * (t >= .05)
    hum = np.tanh(2 * np.sin(2 * np.pi * 92 * t + 1.5 * np.sin(2 * np.pi * 184 * t))) * np.exp(-s / .26) * (t >= .05)
    crack = _band(_noise(sec, 4460), 1500, 9000) * (np.exp(-s / .03) * 1.6 + .18 * np.exp(-s / .22)) * (t >= .05)
    rise = np.sin(2 * np.pi * np.cumsum(600 + 30000 * t) / RATE) * (t < .05) * .4
    return _done(_hall(np.tanh(beam * .8 + hum * .5 + crack * .7 + rise + _thump(sec, .05, 220, 46, .04, .16) * 1.2) + _ring_of(sec, .06, [(1480, .5), (2220, .4), (3710, .2)], .5) * .18, 1.4, 4404, .22, 5200), .9)


def sound_charge():
    """1.6 s, as long as the cannon takes to be armed: its breech drawn back in three notches, let slam home, then a whine that climbs
    and swells, shaking, till the shot."""
    sec = 1.6
    t = _t(sec)
    x = np.zeros_like(t)
    for i, at in enumerate((.18, .33, .48)):
        x += _ticks(sec, np.linspace(at - .06, at, 4), 4600 + i * 9, ring=1800 + 260 * i) * .55 + _tick(sec, at, 4604 + i * 9, 350, 5200, .014, 1.3)
        x += _ring_of(sec, at, [(f * (.85 + .12 * i), k) for f, k in CLANK], .09) * .4
    x += _tick(sec, .70, 4640, 250, 5200, .02, 2.0) + _thump(sec, .70, 170, 56, .03, .13) * 1.3 + _ring_of(sec, .70, CLANK, .24) * .5
    s = np.clip((t - .72) / (1.5 - .72), 0, 1)
    f = 150 + 1150 * s ** 2.1
    ph = 2 * np.pi * np.cumsum(f * (1 + .012 * s * np.sin(2 * np.pi * 17 * t))) / RATE
    whine = (np.sin(ph) + .45 * np.sin(2.005 * ph) + .22 * np.sin(3.01 * ph)) * s ** 1.4 * np.clip((1.56 - t) / .05, 0, 1)
    hum = np.tanh(3 * np.sin(2 * np.pi * 58 * t + np.sin(2 * np.pi * 116 * t))) * s * np.clip((1.56 - t) / .05, 0, 1)
    fizz = _band(_noise(sec, 4650), 2500, 9500) * s ** 3 * (.6 + .4 * np.sign(np.sin(2 * np.pi * 31 * t))) * np.clip((1.56 - t) / .05, 0, 1)
    return _done(_hall(np.tanh(x + whine * .55 + hum * .35 + fizz * .30), .6, 4405, .14, 5600), .88, .02)


def sound_smash():
    """1.5 s: a lantern broken on someone: iron, panes bursting and raining down, its oil catching with a great soft breath."""
    sec = 1.5
    t = _t(sec)
    rng = np.random.default_rng(4470)
    x = _thump(sec, .0, 190, 52, .03, .12) * 1.3 + _ring_of(sec, .0, [(f * .8, k) for f, k in CLANK], .20) * .6 + _band(_noise(sec, 4471), 1800, 11000) * np.exp(-t / .045) * 1.7
    for i in range(44):
        at = .01 + .75 * rng.random() ** 2.2
        k = (.55 - .45 * at) * (.4 + .6 * rng.random())
        x += _ring_of(sec, at, [(2600 + 5200 * rng.random(), k), (5200 + 4800 * rng.random(), k * .5)], .022 + .04 * rng.random()) * .55
    fire = _band(_noise(sec, 4472), 90, 1500) * np.clip((t - .05) / .12, 0, 1) * np.exp(-np.clip(t - .17, 0, None) / .42)
    crackle = sum(_tick(sec, .25 + 1.1 * rng.random(), 4480 + i, 900, 6000, .004, .35 + .4 * rng.random()) for i in range(16))
    return _done(_hall(np.tanh(x + fire * 1.5 + crackle), 1.0, 4412, .18, 6500), .9)


def sound_pincer():
    """1.0 s: tubes shooting out of one another, the claw snapping shut."""
    sec = 1.0
    x = _hiss(sec, .0, .05, 4480) * .7 + _ticks(sec, [.02, .05, .08, .11], 4481, ring=1700) * 1.3
    x += _tick(sec, .17, 4482, 400, 6000, .012, 1.9) + _ring_of(sec, .17, [(f * 1.15, k) for f, k in CLANK], .18) * .6 + _thump(sec, .17, 170, 80, .02, .06)
    x += _ticks(sec, np.linspace(.36, .66, 10), 4483, ring=2500) * .5
    return _done(_hall(np.tanh(x), .7, 4406, .15, 5200), .85)


def sound_spring():
    """1.2 s: a great coil let go: a blow, and its wire singing up and down after it."""
    sec = 1.2
    t = _t(sec)
    wob = 1 + .10 * np.sin(2 * np.pi * 13 * t) * np.exp(-t / .3)
    ph = np.cumsum(wob) / RATE
    coil = sum(np.sin(2 * np.pi * f * ph + i) * k for i, (f, k) in enumerate(((138, 1), (217, .7), (362, .6), (548, .45), (811, .3), (1240, .18)))) * np.exp(-t / .26)
    x = coil * .55 + _thump(sec, 0, 260, 48, .03, .14) * 1.7 + _band(_noise(sec, 4490), 200, 5000) * np.exp(-t / .02) * 1.2 + _hiss(sec, .02, .1, 4491) * .3
    return _done(_hall(np.tanh(x), .9, 4407, .18, 4800), .92)


def sound_clang():
    """1.4 s: a blow on a shield of wheels: a bell of brass, a few teeth going round."""
    sec = 1.4
    x = _ring_of(sec, .0, ((418, 1), (633, .8), (1101, .7), (1743, .45), (2610, .3), (3920, .15)), .42) * .5
    x += _tick(sec, 0, 4500, 700, 8000, .01, 1.5) + _ticks(sec, (.05, .10, .16, .23, .32), 4501) * .6
    return _done(_hall(np.tanh(x), 1.2, 4408, .24, 5600), .85)


def sound_pylon():
    """1.8 s: a foot of brass set hard on the ground, a shaft screwed up out of it, a stone lighting."""
    sec = 1.8
    t = _t(sec)
    x = _thump(sec, 0, 150, 44, .04, .20) * 1.6 + _tick(sec, 0, 4510, 200, 4000, .02, 1.4) + _ticks(sec, np.linspace(.14, .58, 15), 4511, ring=2000) * .8
    s = np.clip(t - .6, 0, None)
    tone = sum(np.sin(2 * np.pi * f * (1 + .004 * np.sin(2 * np.pi * 5 * t)) * t) * k for f, k in ((293.7, .7), (440, .6), (587.3, .5), (880, .3), (1318, .15))) * np.clip(s / .15, 0, 1) * np.exp(-s / .5)
    return _done(_hall(np.tanh(x + tone * .4 + _tick(sec, .6, 4512, 1500, 9000, .02, .7)), 1.6, 4409, .28, 5000), .85)


def sound_arc():
    """1.1 s: lightning between three points: snaps, a fizzing hum."""
    sec = 1.1
    t = _t(sec)
    rng = np.random.default_rng(4520)
    x = np.zeros_like(t)
    for i, at in enumerate(np.sort(rng.random(16)) ** 1.6 * .5):
        x += _tick(sec, at, 4521 + i, 1200, 9500, .010, .6 + .8 * rng.random())
    buzz = np.tanh(4 * np.sin(2 * np.pi * 110 * t + 3 * np.sin(2 * np.pi * 55 * t))) * _low(np.abs(_noise(sec, 4540)), 40) * np.exp(-t / .28)
    return _done(_hall(np.tanh(x + _band(buzz, 100, 4000) * 1.6 + _thump(sec, 0, 120, 60, .03, .1) * .7), .9, 4410, .2, 6000), .8)


def sound_punch():
    """.6 s: a fist of brass on the end of a piston."""
    sec = .6
    x = _hiss(sec, 0, .03, 4550) * .5 + _thump(sec, .03, 210, 58, .02, .09) * 1.8 + _tick(sec, .03, 4551, 300, 5000, .012, 1.5) + _ring_of(sec, .03, CLANK, .10) * .35
    return _done(_hall(np.tanh(x), .5, 4411, .12, 4600), .9)


def sound_cog():
    """.45 s: a small wheel turning up and catching."""
    sec = .45
    x = _ticks(sec, (.0, .035, .065, .09, .11), 4560, ring=3200) + _ring_of(sec, .12, ((1244, .6), (1865, .5), (3112, .25)), .12) * .5 + _tick(sec, .12, 4561, 1200, 8000, .008, .8)
    return _done(_hall(np.tanh(x), .5, 4412, .14, 6500), .7)


def sound_ram():
    """1.2 s: steam let into a great cylinder, its head slammed home."""
    sec = 1.2
    x = _hiss(sec, 0, .18, 4570, 700, 7000) * .8 + _thump(sec, .06, 190, 36, .04, .22) * 2 + _tick(sec, .06, 4571, 150, 3000, .02, 1.5) + _ring_of(sec, .06, [(f * .6, k) for f, k in CLANK], .22) * .5
    return _done(_hall(np.tanh(x), 1.1, 4413, .2, 4000), .92)


def _works(sec, seed, speed=1.0):
    """A machine at work: great teeth, small ones, a heavy turn under them."""
    t = _t(sec)
    slow, fast = np.arange(.1, sec - .15, .34 / speed), np.arange(.05, sec - .1, .085 / speed)
    x = _ticks(sec, fast, seed, ring=1500) * .35
    for i, at in enumerate(slow):
        x += _tick(sec, at, seed + 10 + i, 150, 2600, .025, .9) + _thump(sec, at, 110, 46, .03, .10) * .8
    grind = _band(np.cumsum(_noise(sec, seed + 2)) * .02, 60, 600)
    grind /= np.abs(grind).max()
    return x + grind * (.5 + .3 * np.sin(2 * np.pi * 1.47 * speed * t)) * .8


def sound_machine():
    """4.5 s: the ground opening on a great machine: a rumble, wheels taking up their load, a chord of its crystal's."""
    sec = 4.5
    t = _t(sec)
    rumble = _low(np.cumsum(_noise(sec, 4580)) * .02, 80)
    rumble = rumble / np.abs(rumble).max() * np.exp(-t / 1.4) * 1.6
    works = _works(sec, 4590) * np.clip((t - .5) / 1.2, 0, 1) * np.clip((sec - t) / 1.4, 0, 1)
    chord = sum(np.sin(2 * np.pi * f * (1 + .003 * np.sin(2 * np.pi * (3 + i) * t)) * t) / (i + 1.5) for i, f in enumerate((73.4, 110, 146.8, 220, 277.2, 440))) * np.clip((t - 1) / .8, 0, 1) * np.clip((sec - t) / 2, 0, 1)
    return _done(_hall(np.tanh(rumble + works * .9 + chord * .45 + _hiss(sec, .35, .5, 4581, 900, 7000) * .35), 2.4, 4414, .28, 3600), .95, .3)


def sound_overload():
    """1.7 s: its heart running away: the wheels faster and faster, a whine climbing, up to the breaking point."""
    sec = 1.7
    t = _t(sec)
    k = t / 1.5
    ats, at, gap = [], .0, .11
    while at < 1.5:
        ats.append(at)
        at += gap
        gap = max(.014, gap * .945)
    ph = 2 * np.pi * np.cumsum(140 + 900 * np.clip(k, 0, 1) ** 2.2) / RATE
    whine = (np.sin(ph) + .5 * np.sin(1.5 * ph) + .3 * np.sin(2.02 * ph)) * np.clip(k, 0, 1) ** 1.5 * np.clip((1.62 - t) / .08, 0, 1)
    shake = _low(np.cumsum(_noise(sec, 4600)) * .02, 90)
    shake = shake / np.abs(shake).max() * np.clip(k, 0, 1)
    return _done(_hall(np.tanh(_ticks(sec, ats, 4601, ring=1900) * .8 + whine * .7 + shake), 1.0, 4415, .2, 5000), .92, .06)


SOUNDS = {"assemble": sound_assemble, "fold": sound_fold, "turn": sound_turn, "laser": sound_laser, "charge": sound_charge, "smash": sound_smash, "pincer": sound_pincer, "spring": sound_spring,
          "clang": sound_clang, "pylon": sound_pylon, "arc": sound_arc, "punch": sound_punch, "cog": sound_cog, "ram": sound_ram, "machine": sound_machine,
          "overload": sound_overload}


def write_sounds():
    with open(os.path.join(g.ROOT, "sounds.json"), encoding="utf-8") as f:
        events = json.load(f)
    # Those it no longer makes
    for event in [e for e in events if e.startswith("steam.") and e[6:] not in SOUNDS]:
        del events[event]
    for name, fn in SOUNDS.items():
        write_ogg(fn(), f"sounds/steam/{name}.ogg")
        events["steam." + name] = {"subtitle": f"subtitles.arcanes_oublies.steam.{name}", "sounds": [{"name": f"arcanes_oublies:steam/{name}"}]}
    g.write_json("sounds.json", events)


def main():
    for name, img in textures().items():
        g.save(img, DIR + name + ".png")
    for name, img in panel().items():
        g.save(img, f"textures/gui/arm/{name}.png")
        # Read smoothly: it is drawn turned, and at any size
        g.write_json(f"textures/gui/arm/{name}.png.mcmeta", {"texture": {"blur": True}})
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    g.save(cogwalk_effect(), "textures/mob_effect/cogwalk.png")
    hide = [(26, 8, 14), (46, 16, 24), (70, 26, 34), (98, 42, 48)]
    tex = ck.codex_texture(hide, (240, 192, 96), (128, 78, 30), (186, 124, 255), _cover, 9410)
    ck.write_book("steam_codex", ck.codex_icon((30, 10, 16), (62, 22, 32), (98, 40, 48), (232, 178, 84), (128, 78, 30), (186, 124, 255)), tex)
    ck.write_ring("steam", ck.ring((52, 28, 10), (206, 146, 62), (255, 226, 150), (128, 78, 30), (46, 18, 84), (206, 160, 255)))
    # The lamp's light is neither seen nor felt: nothing to draw
    g.write_json("blockstates/lamplight.json", {"variants": {"": {"model": "minecraft:block/air"}}})
    write_sounds()


if __name__ == "__main__":
    main()
