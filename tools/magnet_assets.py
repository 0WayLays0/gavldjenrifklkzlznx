#!/usr/bin/env python3
"""Magnetomancy's art and sounds: riveted steel, rusted beams, torn scrap, iron filings lying along a field, the Iron Wall's
block, the eight spell icons, two effect icons, the Codex of the Lodestone, its affinity ring, and its sounds (struck iron, a
hum that draws, chains), all from scratch.
Called by gen_assets.py (run that one, or this file alone; needs ffmpeg with libvorbis for the sounds). Original art,
INSPIRED by the brief and the picture the user gave (dark crimson, steel girders in the air); nothing is copied from them.
"""
import json
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import codex_kit as ck
import gen_assets as g
from alphard_assets import _tile_noise
from umbra_assets import RATE, _band, _done, _hall, _high, _img, _low, _noise, _t, write_ogg

DIR = "textures/entity/magnet/"
CRIMSON, WINE, EMBER, PALE = (224, 48, 79, 255), (110, 18, 38, 255), (255, 122, 60, 255), (255, 214, 200, 255)
STEEL, IRON, SHADE, WHITE = (176, 184, 198, 255), (108, 114, 128, 255), (52, 54, 66, 255), (236, 240, 248, 255)
NIGHT = (22, 10, 16, 255)
BG, DARK = (74, 20, 34), (20, 8, 14)


# ---------------------------------------------------------------- iron (colour, and in the alpha its relief: over a half, metal)

def _metal(rgb, height):
    return _img(np.clip(rgb, 0, 255), np.clip(height, 0, 1) * 255)


def _mix(a, b, t):
    return a + (b - a) * t[..., None]


def _scratches(size, n, seed, w=1):
    img = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(img)
    rng = np.random.default_rng(seed)
    for _ in range(n):
        x, y, a, l = rng.random() * size, rng.random() * size, rng.normal(.5, .5), size * (.08 + .3 * rng.random())
        d.line((x, y, x + math.cos(a) * l, y + math.sin(a) * l), fill=int(90 + 150 * rng.random()), width=w)
    return np.asarray(img.filter(ImageFilter.GaussianBlur(.6)), float) / 255


def plate(size=256, seed=9600):
    """Riveted steel: a raised panel in a frame, rubbed bright along its edges, rust in its corners."""
    broad, fine = _tile_noise(size, 4, seed, 5), _tile_noise(size, 28, seed + 1, 3)
    ys, xs = np.mgrid[0:size, 0:size] / size
    edge = np.minimum(np.minimum(xs, 1 - xs), np.minimum(ys, 1 - ys))
    base = _mix(np.array([104, 110, 124.]), np.array([164, 170, 184.]), np.clip(.5 + 1.2 * (broad - .5) + .4 * (fine - .5), 0, 1))
    h = .72 + .06 * (fine - .5)
    # A groove round the panel, and a bevel inside it
    groove = np.exp(-((edge - .10) / .012) ** 2)
    h += .10 * np.clip((edge - .11) / .03, 0, 1) - .14 * groove
    base *= (1 - .55 * groove)[..., None]
    worn = np.exp(-((edge - .145) / .012) ** 2) * np.clip(broad * 1.6 - .3, 0, 1)
    base = _mix(base, np.array([222, 226, 236.]), worn * .8)
    # Two ribs across it
    for y in (.36, .64):
        rib = np.exp(-((ys - y) / .016) ** 2) * (edge > .16)
        h += .10 * rib
        base = _mix(base, np.array([198, 204, 216.]), rib * .45)
    rust = np.clip((broad * .75 + fine * .5 - .66 + .22 * np.exp(-edge / .05)) * 3.2, 0, 1)
    base = _mix(base, np.array([134, 70, 40.]) * (.7 + .6 * fine[..., None]), rust * .75)
    h -= .06 * rust
    s = _scratches(size, 46, seed + 2)
    base = _mix(base, np.array([226, 230, 240.]), s * .55)
    h -= .05 * s
    for cx in (.055, .5, .945):
        for cy in (.055, .5, .945):
            if cx == .5 and cy == .5:
                continue
            r = np.hypot(xs - cx, ys - cy) / .026
            dome = np.sqrt(np.clip(1 - r * r, 0, 1))
            h += .22 * dome - .10 * np.exp(-((r - 1.15) / .18) ** 2)
            base = _mix(base, np.array([190, 196, 208.]), np.clip(dome, 0, 1) * .7)
    return _metal(base, np.clip(h, .56, 1))


def girder(size=256, seed=9620):
    """A beam long left in the rain: old red paint, steel showing through, rust running down."""
    broad, fine = _tile_noise(size, 5, seed, 5), _tile_noise(size, 30, seed + 1, 3)
    run = np.asarray(Image.fromarray((_tile_noise(256, 30, seed + 2, 3) * 255).astype(np.uint8)).resize((256, 1024)).crop((0, 0, 256, 256)), float) / 255
    base = _mix(np.array([92, 42, 40.]), np.array([128, 58, 46.]), fine)
    h = .76 + .05 * (fine - .5)
    bare = np.clip((broad - .52) * 6, 0, 1)
    base = _mix(base, _mix(np.array([92, 96, 108.]), np.array([146, 150, 164.]), fine), bare)
    h -= .05 * bare
    rust = np.clip((run * .8 + broad * .5 - .68) * 4, 0, 1)
    base = _mix(base, _mix(np.array([120, 58, 28.]), np.array([186, 98, 48.]), fine), rust * .85)
    h += .05 * (rust - .5) * fine
    return _metal(base, np.clip(h, .56, 1))


def scrap(size=128, seed=9640):
    """Torn iron: dark, scored all over, blued where it was hot."""
    broad, fine = _tile_noise(size, 4, seed, 5), _tile_noise(size, 20, seed + 1, 3)
    base = _mix(np.array([66, 68, 80.]), np.array([138, 142, 156.]), np.clip(broad * .8 + fine * .3, 0, 1))
    hot = np.clip((_tile_noise(size, 3, seed + 3, 3) - .6) * 4, 0, 1)
    base = _mix(base, _mix(np.array([150, 92, 60.]), np.array([90, 88, 140.]), fine), hot * .7)
    s = _scratches(size, 60, seed + 2)
    return _metal(_mix(base, np.array([214, 218, 230.]), s * .7), np.clip(.80 + .10 * (fine - .5) - .12 * s, .58, 1))


def core(size=32, seed=9650):
    """What is magnetised through and through: crimson, glowing from within (no metal in it)."""
    n = _tile_noise(size, 4, seed, 3)
    return _metal(_mix(np.array([200, 26, 52.]), np.array([255, 116, 92.]), np.clip(n * 1.4 - .3, 0, 1)), np.full((size, size), .3))


def filings(size=512, seed=9660):
    """Iron filings on a sheet over a magnet: each lying along the field, gathered at the two poles."""
    rng = np.random.default_rng(seed)
    noise = (rng.random((size, size)) > .72).astype(float)
    ys, xs = np.mgrid[0:size, 0:size] / (size / 2) - 1 + 1 / size
    vx = vy = 0
    for px, q in ((-.24, 1), (.24, -1)):
        dx, dy = xs - px, ys
        r3 = (dx * dx + dy * dy + 1e-3) ** 1.5
        vx, vy = vx + q * dx / r3, vy + q * dy / r3
    l = np.hypot(vx, vy)
    ux, uy = vx / l, vy / l
    # Smeared along the field: walk both ways from each point, adding up what lies there
    out = np.zeros_like(noise)
    for way in (1, -1):
        x, y = np.meshgrid(np.arange(size, dtype=float), np.arange(size, dtype=float))
        for _ in range(13):
            i, j = np.clip(y.round().astype(int), 0, size - 1), np.clip(x.round().astype(int), 0, size - 1)
            out += noise[i, j]
            x += way * ux[i, j] * 1.1
            y += way * uy[i, j] * 1.1
    out = (out / 26 - out.mean() / 26) / out.std() * 26 * .23 + .34
    r = np.hypot(xs, ys)
    clump = .55 + .75 * _tile_noise(size, 9, seed + 1, 3)
    near = sum(np.exp(-np.hypot(xs - px, ys) / .16) for px in (-.24, .24))
    v = np.clip(out, 0, 1) ** 1.6 * clump * (.75 + .9 * near) * np.clip((1 - r) / .45, 0, 1) ** 1.1
    halo = np.asarray(Image.fromarray((np.clip(v, 0, 1) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(5)), float) / 255
    return _img(np.dstack([np.clip(v * 1.15 + halo * .45, 0, 1) * 255] * 3))


def plating(seed):
    """The Iron Wall's block: sixteen pixels, as the game's own are."""
    rng = np.random.default_rng(seed)
    a = np.zeros((16, 16, 3))
    tone = np.array([[116, 121, 133], [126, 131, 143], [136, 141, 153], [146, 151, 162]], float)
    k = _tile_noise(16, 4, seed + 1, 2)
    for y in range(16):
        for x in range(16):
            a[y, x] = tone[min(3, int(np.clip(k[y, x] * 3 + rng.random() * 1.2, 0, 3.99)))]
    a[0, :], a[:, 0] = (178, 183, 194), (168, 173, 185)
    a[15, :], a[:, 15] = (70, 73, 84), (80, 83, 95)
    a[2, 2:14], a[2:14, 2] = (84, 88, 100), (88, 92, 104)
    a[13, 2:14], a[2:14, 13] = (160, 165, 177), (156, 161, 173)
    for y in (1, 14):
        for x in (1, 14):
            a[y, x] = (206, 210, 220)
            a[min(15, y + 1), x] = (64, 66, 78)
    a[7, 3:13], a[8, 3:13] = (164, 169, 181), (92, 96, 108)
    for _ in range(int(rng.integers(7, 14))):
        x, y = int(rng.integers(3, 13)), int(rng.integers(3, 13))
        for i in range(int(rng.integers(1, 4))):
            if y + i < 13:
                a[y + i, x] = a[y + i, x] * .35 + np.array([150, 82, 46]) * .65
    return _img(a)


# ---------------------------------------------------------------- the icons

def _magnet(d, S, x, y, r, turn, w=.17, edge=.035, tips=STEEL):
    """A horseshoe magnet: its bend at (x, y), its poles towards {turn}."""
    u = np.array([math.cos(turn), math.sin(turn)])
    v = np.array([-u[1], u[0]])

    def path(a, b, k):
        arc = [np.array([x, y]) - u * math.cos(t) * r + v * math.sin(t) * r for t in np.linspace(-math.pi / 2, math.pi / 2, 30)]
        legs = [arc[0] + u * r * k * t for t in (b, a)], [arc[-1] + u * r * k * t for t in (a, b)]
        return legs, arc
    (one, two), arc = path(0, 1, 1.15)
    whole = [tuple(p * S) for p in [one[0], one[1], *arc, two[0], two[1]]]

    def butt(p, q, width, fill):
        d.line([tuple(p * S), tuple(q * S)], fill=fill, width=int(width * S))
    for width, fill, more in ((w + 2 * edge, NIGHT, edge), (w, CRIMSON, 0)):
        d.line(whole, fill=fill, width=int(width * S), joint="curve")
        butt(one[0], one[0] + u * (.20 * r + more), width, fill)
        butt(two[1], two[1] + u * (.20 * r + more), width, fill)
    for end in (one[0], two[1]):
        butt(end - u * .22 * r, end + u * .20 * r, w, tips)
        butt(end - u * .22 * r, end - u * .15 * r, w, NIGHT)
    d.line([tuple((p + u * w * .22) * S) for p in arc[6:24]], fill=(255, 132, 138, 255), width=int(w * .2 * S), joint="curve")


def _bit(d, S, pts, fill=STEEL, edge=.035):
    pts = [(px * S, py * S) for px, py in pts]
    d.line(pts + pts[:2], fill=NIGHT, width=int(2 * edge * S), joint="curve")
    d.polygon(pts, fill=fill)


def _splinter(d, S, x, y, a, l, w, fill=STEEL):
    u, v = (math.cos(a), math.sin(a)), (-math.sin(a), math.cos(a))
    at = lambda s, t: (x + u[0] * s * l + v[0] * t * w, y + u[1] * s * l + v[1] * t * w)
    _bit(d, S, [at(.5, 0), at(-.2, .5), at(-.5, .1), at(-.25, -.5)], fill)
    d.polygon([tuple(c * S for c in p) for p in (at(.5, 0), at(-.25, -.5), at(-.3, -.05))], fill=WHITE)


def _nut(d, S, x, y, r, turn=0.0):
    _bit(d, S, [(x + math.cos(turn + k * math.pi / 3) * r, y + math.sin(turn + k * math.pi / 3) * r) for k in range(6)])
    d.ellipse(((x - r * .45) * S, (y - r * .45) * S, (x + r * .45) * S, (y + r * .45) * S), fill=NIGHT)


def _arc(d, S, cx, cy, r, a0, a1, w, fill, squash=1.0):
    pts = [((cx + math.cos(t) * r) * S, (cy + math.sin(t) * r * squash) * S) for t in np.linspace(a0, a1, 40)]
    d.line(pts, fill=fill, width=int(w * S), joint="curve")


def pull_icon():
    def draw(d, img, S):
        g.glow_spot(img, .60 * S, .42 * S, .40 * S, EMBER, .6)
        _magnet(d, S, .33, .66, .21, -math.pi / 4)
        for k in (-1, 0, 1):
            a = -math.pi / 4 + k * .42
            p, q = (.62 + math.cos(a) * .02 - .06 * k * .7, .37 + math.sin(a) * .02 - .06 * k * .7), (.62 + math.cos(a) * .19, .37 + math.sin(a) * .19)
            d.line((p[0] * S, p[1] * S, q[0] * S, q[1] * S), fill=EMBER, width=int(.045 * S))
        _nut(d, S, .82, .19, .125, .3)
    return ck.icon(draw, BG, DARK)


def push_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .42 * S, CRIMSON, .7)
        _magnet(d, S, .24, .76, .155, -math.pi / 4, .13)
        for r, c in ((.36, PALE), (.56, EMBER)):
            _arc(d, S, .30, .70, r, -math.pi / 4 - .66, -math.pi / 4 + .66, .15, NIGHT)
            _arc(d, S, .30, .70, r, -math.pi / 4 - .60, -math.pi / 4 + .60, .075, c)
        _splinter(d, S, .85, .15, -math.pi / 4, .30, .17)
    return ck.icon(draw, BG, DARK)


def orbit_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .46 * S, CRIMSON, .8)
        _arc(d, S, .5, .5, .39, math.pi, 2 * math.pi, .055, WINE, .42)
        d.ellipse((.33 * S, .33 * S, .67 * S, .67 * S), fill=NIGHT)
        d.ellipse((.37 * S, .37 * S, .63 * S, .63 * S), fill=CRIMSON)
        d.ellipse((.41 * S, .40 * S, .52 * S, .51 * S), fill=PALE)
        _arc(d, S, .5, .5, .39, 0, math.pi, .055, EMBER, .42)
        _nut(d, S, .15, .56, .125, .2)
        _splinter(d, S, .83, .42, .9, .30, .17)
        _bit(d, S, [(.47, .57), (.68, .62), (.64, .80), (.44, .75)], IRON)
        d.polygon([(.47 * S, .57 * S), (.68 * S, .62 * S), (.665 * S, .67 * S), (.46 * S, .62 * S)], fill=WHITE)
    return ck.icon(draw, BG, DARK)


def shrapnel_icon():
    def draw(d, img, S):
        g.glow_spot(img, .16 * S, .84 * S, .5 * S, EMBER, .95)
        for k in range(5):
            a = -math.pi / 4 + (k - 2) * .30
            r = .70 if k % 2 == 0 else .50
            x, y = .12 + math.cos(a) * r, .88 + math.sin(a) * r
            d.line((.12 * S, .88 * S, x * S, y * S), fill=EMBER if k % 2 else CRIMSON, width=int(.035 * S))
            _splinter(d, S, x, y, a, .34, .16)
    return ck.icon(draw, BG, DARK)


def assembly_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .52 * S, .44 * S, CRIMSON, .8)
        for s in (-1, 1):
            m = lambda pts, s=s: [(.5 + s * (x - .5), y) for x, y in pts]
            _bit(d, S, m([(.53, .30), (.64, .22), (.78, .28), (.77, .52), (.68, .62), (.53, .62)]), STEEL)
            _bit(d, S, m([(.53, .66), (.69, .65), (.66, .84), (.53, .90)]), IRON)
            _bit(d, S, m([(.76, .10), (.93, .20), (.94, .38), (.82, .34)]), IRON)
            d.polygon([(x * S, y * S) for x, y in m([(.55, .32), (.65, .25), (.74, .29), (.57, .38)])], fill=WHITE)
        d.line((.5 * S, .30 * S, .5 * S, .60 * S), fill=EMBER, width=int(.05 * S))
    return ck.icon(draw, BG, DARK)


def _links(d, S, x0, y0, x1, y1, n, w=.17, l=.26, t=.055, light=STEEL, dark=IRON):
    a = math.atan2(y1 - y0, x1 - x0)
    u, v = (math.cos(a), math.sin(a)), (-math.sin(a), math.cos(a))
    for flat in (True, False):
        for k in range(n):
            if (k % 2 == 1) != flat:
                continue
            f = k / (n - 1)
            x, y = x0 + (x1 - x0) * f, y0 + (y1 - y0) * f
            if flat:
                p = [(x - u[0] * l * .42, y - u[1] * l * .42), (x + u[0] * l * .42, y + u[1] * l * .42)]
                for width, fill in ((t * 2.6, NIGHT), (t * 1.4, dark)):
                    d.line([(q[0] * S, q[1] * S) for q in p], fill=fill, width=int(width * S))
                continue
            pts = [((x + u[0] * math.cos(q) * l * .5 + v[0] * math.sin(q) * w * .5) * S, (y + u[1] * math.cos(q) * l * .5 + v[1] * math.sin(q) * w * .5) * S) for q in np.linspace(0, 2 * math.pi, 40)]
            d.line(pts, fill=NIGHT, width=int(t * 2.3 * S), joint="curve")
            d.line(pts, fill=light, width=int(t * S), joint="curve")


def chains_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .46 * S, CRIMSON, .9)
        _links(d, S, .06, .10, .94, .90, 6, .24, .27, .075, IRON, SHADE)
        _links(d, S, .06, .90, .94, .10, 6, .24, .27, .075)
        d.ellipse((.39 * S, .39 * S, .61 * S, .61 * S), fill=NIGHT)
        d.ellipse((.43 * S, .43 * S, .57 * S, .57 * S), fill=EMBER)
    return ck.icon(draw, BG, DARK)


def wall_icon():
    def draw(d, img, S):
        d.rectangle((.05 * S, .16 * S, .95 * S, .93 * S), fill=EMBER)
        for r in range(3):
            for k in range(3):
                x0, y0 = .06 + k * .30 + (0 if r else .02), .17 + r * .255
                if r == 0 and k == 2:
                    y0, x0 = y0 - .11, x0 + .035
                fill = (STEEL, IRON)[(r + k) % 2]
                x1, y1 = x0 + .275, y0 + .23
                d.rectangle(((x0 - .02) * S, (y0 - .02) * S, (x1 + .02) * S, (y1 + .02) * S), fill=NIGHT)
                d.rectangle((x0 * S, y0 * S, x1 * S, y1 * S), fill=fill)
                d.rectangle((x0 * S, y0 * S, x1 * S, (y0 + .05) * S), fill=WHITE if fill == STEEL else STEEL)
                d.rectangle(((x0 + .11) * S, (y0 + .10) * S, (x0 + .17) * S, (y0 + .16) * S), fill=SHADE)
    return ck.icon(draw, BG, DARK)


def flight_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .82 * S, .42 * S, EMBER, .9)
        for y, r, c in ((.74, .20, PALE), (.83, .31, EMBER), (.93, .42, CRIMSON)):
            _arc(d, S, .5, y, r, 0, 2 * math.pi, .09, NIGHT, .20)
            _arc(d, S, .5, y, r, 0, 2 * math.pi, .05, c, .20)
        # One in the air, arms wide
        body = [(.50, .06), (.50, .06)]
        for grow, fill in ((.045, NIGHT), (0, WHITE)):
            w = lambda t: int((t + 2 * grow) * S)
            d.line([(.13 * S, .22 * S), (.36 * S, .34 * S), (.64 * S, .34 * S), (.87 * S, .22 * S)], fill=fill, width=w(.085), joint="curve")
            d.polygon([((x + (grow if x > .5 else -grow)) * S, y * S) for x, y in ((.36, .30 - grow), (.64, .30 - grow), (.58, .56), (.53, .74 + grow), (.47, .74 + grow), (.42, .56))], fill=fill)
            d.ellipse(((.405 - grow) * S, (.07 - grow) * S, (.595 + grow) * S, (.27 + grow) * S), fill=fill)
        d.polygon([(x * S, y * S) for x, y in ((.36, .30), (.64, .30), (.60, .48), (.40, .48))], fill=CRIMSON)
    return ck.icon(draw, BG, DARK)


ICONS = [("magnetic_pull", pull_icon), ("repulsion", push_icon), ("iron_orbit", orbit_icon), ("shrapnel", shrapnel_icon), ("iron_assembly", assembly_icon),
         ("magnetic_chains", chains_icon), ("iron_wall", wall_icon), ("magnetic_flight", flight_icon)]


def effect_icons():
    S = 144
    out = {}
    for name in ("magnetized", "iron_bound"):
        img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        if name == "magnetized":
            _magnet(d, S, .5, .42, .25, math.pi / 2, .20, .05)
        else:
            _links(d, S, .10, .12, .90, .88, 5, .30, .32, .10)
        out[name] = img.resize((18, 18), Image.LANCZOS)
    return out


def _cover(d, img, W, H):
    # A lodestone's horseshoe of steel and crimson, the lines of its field about it
    k = 8
    big = Image.new("RGBA", (W * k, H * k), (0, 0, 0, 0))
    q = ImageDraw.Draw(big)
    S = H * k
    ox = (W * k - S) / 2
    for r, c in ((.44, WINE), (.36, CRIMSON), (.28, WINE)):
        for s in (-1, 1):
            pts = [(ox + (.5 + s * r * math.sin(t) ** 2 * math.sin(t) * 1.25) * S, (.5 - r * 1.05 * math.sin(t) ** 2 * math.cos(t) * 1.5) * S) for t in np.linspace(.1, math.pi - .1, 50)]
            q.line(pts, fill=c, width=int(.018 * S), joint="curve")
    sub = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    _magnet(ImageDraw.Draw(sub), S, .5, .47, .15, -math.pi / 2, .115, .02)
    big.alpha_composite(sub, (int(ox), 0))
    img.alpha_composite(big.resize((W, H), Image.LANCZOS))


# ---------------------------------------------------------------- sounds

def _clank(sec, at, f, seed, long=.35, hard=1.0):
    """A piece of iron struck: partials that do not agree, a knock at the start."""
    rng = np.random.default_rng(seed)
    t = _t(sec)
    s = np.clip(t - at, 0, None)
    out = np.zeros_like(t)
    for i, r in enumerate((1, 1.59, 2.14, 2.76, 3.41, 4.63, 5.40, 6.87, 8.93)):
        ff = f * r * (1 + rng.normal(0, .012))
        if ff < 15000:
            out += np.sin(2 * np.pi * ff * s + rng.random() * 6) * np.exp(-s / (long * (1.1 - .1 * i) * (.6 + .6 * rng.random()))) / (1 + .35 * i)
    knock = _band(_noise(sec, seed + 1), 900, 7000) * np.exp(-s / .006) * hard * 1.6
    return (out * .5 + knock) * (t >= at)


def _hum(sec, f0, f1, seed, rough=.5):
    """The field: a low hum running from f0 to f1, beating with itself."""
    t = _t(sec)
    f = f0 * (f1 / f0) ** np.clip(t / sec, 0, 1)
    ph = 2 * np.pi * np.cumsum(f) / RATE
    x = np.sin(ph) + .55 * np.sin(2 * ph + .4) + .32 * np.sin(3.01 * ph) + rough * .3 * np.sign(np.sin(ph * 1.005)) * (.6 + .4 * np.sin(2 * np.pi * 11 * t))
    return _low(x, 900) * (1 + .25 * np.sin(2 * np.pi * 7.3 * t + seed))


def _thump(sec, at, f0, f1, fall):
    t = _t(sec)
    s = np.clip(t - at, 0, None)
    return np.sin(2 * np.pi * np.cumsum(f1 + (f0 - f1) * np.exp(-s / .035)) / RATE) * np.exp(-s / fall) * (t >= at)


def _rise(sec, up, down):
    t = _t(sec)
    return np.clip(t / up, 0, 1) ** 1.5 * np.clip((sec - t) / down, 0, 1)


def _rattle(sec, at, over, n, lo, hi, seed, long=.06):
    rng = np.random.default_rng(seed)
    return sum(_clank(sec, at + over * rng.random(), lo * (hi / lo) ** rng.random(), seed + 10 * i, long * (.5 + rng.random()), .6) * (.3 + .7 * rng.random()) for i in range(n))


def sound_pull():
    """1.9 s: a hum that climbs and draws, small iron coming with it."""
    sec = 1.9
    x = _hum(sec, 52, 118, 1) * _rise(sec, .5, .5) * .9 + _rattle(sec, .25, 1.2, 12, 900, 3400, 9700) * .22 + _band(_noise(sec, 9701), 200, 1400) * _rise(sec, 1.2, .3) * .25
    return _done(_hall(x, .9, 9702, .2, 4200), .85)


def sound_push():
    """1.5 s: the field let go: a blow in the chest, a ringing of all the iron about."""
    sec = 1.5
    t = _t(sec)
    x = _thump(sec, .02, 170, 38, .28) * 2.2 + _band(_noise(sec, 9710), 80, 1800) * np.exp(-t / .10) * 1.2 + _hum(sec, 130, 46, 2) * np.exp(-t / .4) * .7
    x += _clank(sec, .03, 310, 9711, .5) * .4 + _rattle(sec, .06, .4, 8, 700, 2600, 9712) * .2
    return _done(_hall(np.tanh(x * 1.1), 1.0, 9713, .24, 4200), .95)


def sound_gather():
    """1.6 s: things of iron lifting off the ground, one after another, into a hum."""
    sec = 1.6
    x = _hum(sec, 60, 92, 3, .3) * _rise(sec, .7, .6) * .6 + sum(_clank(sec, .08 + .15 * i, 520 * 1.17 ** i, 9720 + i, .20, .8) * .5 for i in range(7))
    return _done(_hall(x, .9, 9729, .22, 5000), .8)


def sound_hurl():
    """1.2 s: a mass of metal thrown: a rush, a hum dropping away."""
    sec = 1.2
    t = _t(sec)
    x = _band(_noise(sec, 9730), 300, 3600) * np.exp(-((t - .18) / .13) ** 2) * 1.2 + _hum(sec, 160, 58, 4) * np.exp(-t / .3) * .8 + _rattle(sec, 0, .25, 7, 600, 2400, 9731, .1) * .35
    return _done(_hall(x, .7, 9732, .2, 5000), .9)


def sound_clang():
    """.8 s: iron on iron."""
    sec = .8
    return _done(_hall(_clank(sec, .004, 640, 9740, .22, 1.3) + _clank(sec, .012, 1130, 9741, .12) * .5 + _thump(sec, .004, 200, 90, .05) * .6, .5, 9742, .15, 7000), .85)


def sound_shrapnel():
    """1.1 s: a hard crack, splinters singing off."""
    sec = 1.1
    t = _t(sec)
    x = _band(_noise(sec, 9750), 300, 8000) * np.exp(-t / .03) * 2 + _thump(sec, 0, 240, 60, .10) * 1.6
    for i in range(6):
        s = np.clip(t - .03 - .02 * i, 0, None)
        f = 2100 * 1.17 ** i * np.exp(-s * 1.4)
        x += np.sin(2 * np.pi * np.cumsum(f) / RATE) * np.exp(-s / .13) * (t > .03 + .02 * i) * .16
    return _done(_hall(np.tanh(x), .7, 9751, .18, 7000), .9)


def sound_recall():
    """1.1 s: the same, backwards: splinters pulled out, singing, all home at once."""
    sec = 1.1
    t = _t(sec)
    home = .72
    x = _hum(sec, 70, 190, 5) * np.clip(t / home, 0, 1) ** 2 * (t < home) * .8 + _band(_noise(sec, 9760), 900, 7000) * np.clip(t / home, 0, 1) ** 4 * (t < home) * .5
    x += _rattle(sec, .02, .2, 6, 1400, 3800, 9761, .05) * .3 + _rattle(sec, home - .05, .12, 9, 900, 2600, 9762, .08) * .6
    return _done(_hall(x, .6, 9763, .18, 6000), .85)


def sound_plate():
    """.7 s: a heavy plate shut into its place."""
    sec = .7
    return _done(_hall(_thump(sec, .01, 190, 62, .09) * 1.6 + _clank(sec, .01, 290, 9770, .16, 1.1) * .9 + _clank(sec, .055, 760, 9771, .06) * .35, .4, 9772, .14, 5000), .9)


def sound_chain():
    """1.3 s: chain run out and snapped tight."""
    sec = 1.3
    x = sum(_clank(sec, .02 + .034 * i + .008 * (i % 3), 1150 + 260 * ((i * 7) % 5), 9780 + i, .05, .7) * (.35 + .02 * i) for i in range(21))
    x += _clank(sec, .78, 420, 9790, .3, 1.4) * 1.2 + _thump(sec, .78, 150, 60, .1)
    return _done(_hall(x, .6, 9791, .17, 6500), .85)


def sound_haul():
    """1.3 s: chains drawn in, groaning."""
    sec = 1.3
    t = _t(sec)
    groan = _low(np.sign(np.sin(2 * np.pi * np.cumsum(58 + 26 * t + 5 * np.sin(2 * np.pi * 5 * t)) / RATE)), 700) * _rise(sec, .1, .5) * .5
    x = _clank(sec, .01, 340, 9800, .3, 1.5) * 1.2 + _thump(sec, .01, 180, 52, .16) * 1.5 + groan
    x += sum(_clank(sec, .10 + .046 * i, 980 + 210 * ((i * 3) % 4), 9801 + i, .045, .7) * .4 for i in range(16))
    return _done(_hall(x, .6, 9820, .18, 5500), .9)


def sound_wall():
    """2 s: plate after plate, faster and faster, and the last one home."""
    sec = 2
    at = [.16 + 1.0 * (1 - (1 - i / 9) ** 1.6) for i in range(10)]
    x = _hum(sec, 48, 84, 6) * _rise(sec, .3, .8) * .5
    for i, a in enumerate(at):
        x += _clank(sec, a, 250 + 37 * ((i * 3) % 5), 9830 + i, .15, 1) * .6 + _thump(sec, a, 170, 60, .07) * .8
    x += _clank(sec, 1.30, 190, 9845, .5, 1.5) + _thump(sec, 1.30, 160, 42, .2) * 1.6
    return _done(_hall(x, .9, 9846, .2, 4600), .92)


def sound_lift():
    """1.7 s: weight taken off: a hum that swells and opens."""
    sec = 1.7
    x = _hum(sec, 44, 132, 7, .3) * _rise(sec, .5, .7) + _band(_noise(sec, 9850), 150, 1100) * _rise(sec, .6, .8) * .3 + _rattle(sec, .15, .8, 8, 700, 2200, 9851, .09) * .16
    return _done(_hall(x, 1.1, 9852, .28, 3600), .85)


def sound_hum():
    """2.4 s: the field, holding (played over and over, overlapped)."""
    sec = 2.4
    return _done(_hall(_hum(sec, 66, 68, 8, .25) * _rise(sec, .7, .9), 1.0, 9860, .25, 2400), .6)


def sound_thrust():
    """1.1 s: thrown on: a pulse of the field, air torn past."""
    sec = 1.1
    t = _t(sec)
    x = _thump(sec, .01, 210, 48, .16) * 1.7 + _band(_noise(sec, 9870), 260, 3000) * np.exp(-((t - .16) / .16) ** 2) + _hum(sec, 190, 70, 9) * np.exp(-t / .25) * .8
    return _done(_hall(x, .7, 9871, .2, 4600), .9)


SOUNDS = {"pull": sound_pull, "push": sound_push, "gather": sound_gather, "hurl": sound_hurl, "clang": sound_clang, "shrapnel": sound_shrapnel, "recall": sound_recall,
          "plate": sound_plate, "chain": sound_chain, "haul": sound_haul, "wall": sound_wall, "lift": sound_lift, "hum": sound_hum, "thrust": sound_thrust}


def write_sounds():
    with open(os.path.join(g.ROOT, "sounds.json"), encoding="utf-8") as f:
        events = json.load(f)
    for name, fn in SOUNDS.items():
        write_ogg(fn(), f"sounds/magnet/{name}.ogg")
        events["magnet." + name] = {"subtitle": f"subtitles.arcanes_oublies.magnet.{name}", "sounds": [{"name": f"arcanes_oublies:magnet/{name}"}]}
    g.write_json("sounds.json", events)


def write_block():
    """The Iron Wall's plate: a panel four pixels thick, a brace across it; three of them, chosen by where they stand."""
    side = {"uv": [6, 0, 10, 16], "texture": "#plate"}
    for i in range(3):
        g.save(plating(9680 + 10 * i), f"textures/block/iron_plating_{i}.png")
        faces = {f: {"uv": [0, 0, 16, 16], "texture": "#plate"} for f in ("north", "south")}
        faces |= {"west": side, "east": side, "up": {"uv": [0, 0, 16, 4], "texture": "#plate"}, "down": {"uv": [0, 12, 16, 16], "texture": "#plate"}}
        brace = {f: {"uv": [0, 7, 16, 9], "texture": "#plate"} for f in ("north", "south", "up", "down")}
        brace |= {f: {"uv": [5, 7, 11, 9], "texture": "#plate"} for f in ("west", "east")}
        g.write_json(f"models/block/iron_plating_{i}.json", {"parent": "minecraft:block/block", "textures": {"plate": f"arcanes_oublies:block/iron_plating_{i}", "particle": f"arcanes_oublies:block/iron_plating_{i}"},
                                                           "elements": [{"from": [0, 0, 6], "to": [16, 16, 10], "faces": faces}, {"from": [0, 7, 5], "to": [16, 9, 11], "faces": brace}]})
    g.write_json("blockstates/iron_plating.json", {"variants": {
        "axis=z": [{"model": f"arcanes_oublies:block/iron_plating_{i}"} for i in range(3)],
        "axis=x": [{"model": f"arcanes_oublies:block/iron_plating_{i}", "y": 90} for i in range(3)]}})


def main():
    for name, fn in (("plate", plate), ("girder", girder), ("scrap", scrap), ("core", core), ("filings", filings)):
        g.save(fn(), DIR + name + ".png")
        g.write_json(DIR + name + ".png.mcmeta", {"texture": {"blur": True}})
    write_block()
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    for name, img in effect_icons().items():
        g.save(img, f"textures/mob_effect/{name}.png")
    hide = [(26, 10, 16), (44, 14, 24), (70, 20, 34), (98, 30, 46)]
    tex = ck.codex_texture(hide, (184, 190, 204), (84, 88, 102), (240, 62, 84), _cover, 9890)
    ck.write_book("magnet_codex", ck.codex_icon((26, 10, 16), (70, 20, 34), (104, 34, 50), (184, 190, 204), (84, 88, 102), (240, 62, 84)), tex)
    ck.write_ring("magnet", ck.ring((34, 36, 44), (150, 156, 170), (226, 230, 240), (84, 88, 102), (122, 16, 36), (255, 130, 120)))
    write_sounds()


if __name__ == "__main__":
    main()
