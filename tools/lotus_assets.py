#!/usr/bin/env python3
"""Lotus Magic art, all of it in square pixels: the petal and the gold that trims it, the round leaf, the top of the seed
head, fibre for stems and stamens, the knotted root's skin, mud and the mire, the pond and the light on it, the mandalas,
the halo, the star a jewel throws, flames and pillars of light, the spell icons, the Lotus Codex (icon and 3D book texture) and its affinity ring.

Called by gen_assets.py (run that one). Original art, drawn here from noise and strokes.
"""
import math
import random

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import gen_assets as g
import pixel_kit as pk

#: Petal white, blush, the school's pink, deep rose, the gold of the heart, leaf greens, mud.
WHITE = (255, 248, 250)
BLUSH = (255, 214, 232)
PINK = (245, 138, 192)
ROSE = (216, 65, 127)
GOLD = (255, 211, 110)
LEAF = (72, 134, 84)
LEAF_LIGHT = (128, 176, 104)
LEAF_DARK = (34, 78, 52)
JADE = (63, 184, 168)
NIGHT = (46, 18, 38)
MUD = (52, 38, 26)


# ------------------------------------------------------------------------------------------------------ textures
# Drawn pixel by pixel from short ramps, as the game draws its own: hard edges, no blur.

PETAL_RAMP = pk.ramp("a3275f", "c83c7a", "e35a97", "f283b4", "f9a9cd", "fdcbe1", "ffe4ef", "fff6f2", "fdf3d6")
GOLD_RAMP = pk.ramp("7a4312", "a9671c", "d0922c", "f0bd4a", "ffe07c", "fff6c4")
LEAF_RAMP = pk.ramp("12352b", "1b4a34", "27633d", "378048", "52a058", "86c46e", "c6e69a")
WATER_RAMP = pk.ramp("155a66", "1d7680", "2b959a", "46b4b0", "7fd6cb", "c4f4e6")
MUD_RAMP = pk.ramp("1c130d", "2b1d13", "3b291a", "4c3622", "62472d", "80613f")
ROOT_RAMP = pk.ramp("6b4a34", "8c6547", "ae8560", "cda67c", "e6c89c", "f6e4c0")
LILAC_RAMP = pk.ramp("7d2a63", "b84488", "e36bae", "f79dcb", "ffcde4", "fff2f8")


def _put(img, x, y, c, a=255):
    img.putpixel((x, y), tuple(int(k) for k in c[:3]) + (a,))


def petal_texture():
    """32 x 32. The left half is a petal, its root at the top: cream, white, then pink deepening by steps to its tip, a pale
    keel down its middle and a vein on either side. The right half is the gold its edge is trimmed with."""
    img = Image.new("RGBA", (32, 32))
    rng = random.Random(1501)
    # Which colour of the ramp each row is
    rows = [8, 8, 7, 7, 7, 7, 6, 7, 6, 6, 6, 5, 6, 5, 5, 5, 4, 5, 4, 4, 4, 3, 4, 3, 3, 3, 2, 3, 2, 2, 1, 1]
    for y in range(32):
        for x in range(16):
            far = abs(x - 7.5)
            k = rows[min(31, y + (1 if far > 5 else 0) + (1 if far > 6.5 else 0))]
            if far < 1:
                k += 1
            elif int(far) == 3 and y > 5 and (y + x) % 7 != 0:
                k -= 1
            elif rng.random() < .10:
                k += rng.choice((-1, 1))
            _put(img, x, y, PETAL_RAMP[max(0, min(7 if y > 4 else 8, k))])
        for x in range(16, 32):
            k = 3 + (1 if (x + y) % 5 == 0 else 0) + (1 if (x * 3 + y) % 16 == 0 else 0) - (1 if rng.random() < .16 else 0)
            _put(img, x, y, GOLD_RAMP[k])
    return img


def leaf_texture():
    """32 x 32: a round lotus leaf from above, a notch cut to its heart, veins of paler green forking to its lifted rim."""
    n = 32
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    grain = pk.face([(i, 0, 0) for i in range(7)], 1511, 32, 6, .5, 1.0, .42)
    for y in range(n):
        for x in range(n):
            u, v = x - 15.5, y - 15.5
            r, a = math.hypot(u, v), math.atan2(v, u)
            edge = 15.4 + .5 * math.sin(a * 9)
            if r > edge or (abs(a) < .16 and r > 2.5):
                continue
            k = max(1, min(4, grain.getpixel((x, y))[0]))
            spoke = (a / math.tau * 14) % 1
            if min(spoke, 1 - spoke) * r * math.tau / 14 < .52 and r > 2:
                k = 5 if r < 11 else 4
            if r > edge - 1.4:
                k = 5 if (v < 0) == (u < 4) else 2
            elif r > edge - 2.6:
                k = 1
            if r < 2.4:
                k = 6
            _put(img, x, y, LEAF_RAMP[k])
    return img


def pod_texture():
    """16 x 16: the flat top of a seed head, yellow-green, its seeds in their dark pits."""
    r = pk.ramp("3f4a1c", "6d7d2c", "9aab42", "c2cd62", "e2e78e", "f7f6c0")
    img = pk.face(r[2:5], 1521, 16, 4, .4)
    for x, y in ((7, 7), (3, 3), (11, 3), (3, 11), (11, 11), (7, 2), (7, 12), (2, 7), (12, 7)):
        for j in range(3):
            for i in range(3):
                corner = i != 1 and j != 1
                _put(img, x + i, y + j, r[0] if not corner and (i, j) != (1, 1) else r[4] if (i, j) == (1, 1) else r[1])
    for k in range(16):
        for q in ((k, 0), (0, k)):
            _put(img, *q, r[5])
        for q in ((k, 15), (15, k)):
            _put(img, *q, r[1])
    return img


def fibre_texture():
    """16 x 16: near-white fibres running down it, for stems, stamens and seeds, tinted in game."""
    img = Image.new("RGBA", (16, 16))
    rng = random.Random(1531)
    cols = [rng.choice((206, 224, 240, 252)) for _ in range(16)]
    for y in range(16):
        for x in range(16):
            v = cols[x] - (22 if rng.random() < .16 else 0)
            _put(img, x, y, (v, v, v))
    return img


def root_texture():
    """16 x 16: the skin of the lotus root, pale, ringed with brown scars, a hair root's mark here and there."""
    img = pk.face(ROOT_RAMP[2:6], 1541, 16, 5, .4, 1.1, .55)
    rng = random.Random(1542)
    for x in range(16):
        for y, k in ((0, 0), (1, 1), (8, 2)):
            if y != 8 or x % 5 != 0:
                _put(img, x, y, ROOT_RAMP[k + (1 if rng.random() < .25 else 0)])
    for _ in range(5):
        x, y = rng.randrange(16), rng.randrange(3, 15)
        _put(img, x, y, ROOT_RAMP[0])
    return img


def mud_texture():
    """16 x 16: wet black mud."""
    return pk.face(MUD_RAMP[:5], 1551, 16, 4, .45, 1.1, .45)


def _blob(n, seed, ragged, colour):
    """A pool seen from above, n x n, its rim ragged by whole pixels: ``colour(x, y, r)`` with r from 0 at its middle to 1 at
    its rim, or None."""
    rng = random.Random(seed)
    waves = [(k, rng.random() * math.tau, ragged / k ** .5) for k in (3, 5, 8, 13)]
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    c = n / 2 - .5
    for y in range(n):
        for x in range(n):
            u, v = (x - c) / c, (y - c) / c
            a = math.atan2(v, u)
            edge = 1 - 2 * ragged + sum(w * math.sin(k * a + q) for k, q, w in waves) * .55
            r = math.hypot(u, v) / edge
            if r <= 1:
                got = colour(x, y, r)
                if got:
                    img.putpixel((x, y), tuple(got[0]) + (got[1],))
    return img


def mire_texture():
    """96 x 96: the pool of mud, darker and wetter to its middle, its rim crusted paler."""
    n = 96
    grain = np.kron(np.ones((3, 3)), pk._smooth(32, 8, np.random.default_rng(1552)))
    rng = random.Random(1553)

    def colour(x, y, r):
        k = 1 + int(grain[y, x] * 3.2 + (rng.random() - .5) * .9)
        if r > .94:
            return MUD_RAMP[5 if rng.random() < .5 else 4], 255
        if r > .88:
            return MUD_RAMP[1], 255
        if r < .7 and grain[y, x] > .72:
            return ((92, 104, 92), 255) if rng.random() < .16 else (MUD_RAMP[0], 255)
        return MUD_RAMP[max(0, min(4, k))], 255
    return _blob(n, 1554, .05, colour)


def pond_texture():
    """128 x 128: still water from above: deep jade at its middle, stepping paler to its rim, a line of foam at the edge."""
    n = 128
    grain = np.kron(np.ones((4, 4)), pk._smooth(32, 8, np.random.default_rng(1561)))

    def colour(x, y, r):
        if r > .965:
            return WATER_RAMP[5], 235
        if r > .93:
            return WATER_RAMP[4], 215
        k = int(max(0, min(3, r * 3.4 + (grain[y, x] - .5) * 2.0)))
        return WATER_RAMP[k], 205 - 12 * k
    return _blob(n, 1562, .028, colour)


def ripples_texture(seed):
    """128 x 128, near-white on nothing: the net of light that lies on still water, in short stepped lines."""
    n = 128
    a, b = pk._smooth(n, 11, np.random.default_rng(seed)), pk._smooth(n, 11, np.random.default_rng(seed + 9))
    d = np.abs(a - b)

    def colour(x, y, r):
        if r > .92 or d[y, x] > .035:
            return None
        return (255, 255, 255), 230 if d[y, x] < .016 else 120
    return _blob(n, 1562, .028, colour)


def _petal_points(m, r0, r1, a, half):
    """The outline of a petal of a mandala: from r0 out to r1 (fractions), at angle a, half as wide as ``half`` radians."""
    left, right = [], []
    for i in range(13):
        t = i / 12
        w = half * math.sin(math.pi * t ** .8) ** .8
        r = r0 + (r1 - r0) * t
        left.append(m.at(r, a - w))
        right.append(m.at(r, a + w))
    return left + right[::-1]


def mandala_texture():
    """160 x 160: the mandala of the lotus: three crowns of petals one outside the other, rings of beads between them."""
    m = pk.Mark(160)
    for count, r0, r1, half, turn, fill in ((16, .70, .97, .17, 0, 90), (16, .62, .86, .15, .5, 60), (12, .40, .64, .22, 0, 90), (8, .14, .40, .34, 0, 110)):
        for k in range(count):
            pts = _petal_points(m, r0, r1, (k + turn) * math.tau / count, half)
            m.fill(pts, fill)
            m.line(pts, 1, 255, closed=True)
            a = (k + turn) * math.tau / count
            m.line([m.at(r0 + (r1 - r0) * .25, a), m.at(r0 + (r1 - r0) * .7, a)], 1, 200)
    for r, beads in ((.655, 48), (.40, 32)):
        m.ring(r, 1, 230)
        for k in range(beads):
            m.dot(*m.at(r + .022, (k + .5) * math.tau / beads), 2, 255)
    m.ring(.985, 1, 255)
    return m.done(LILAC_RAMP)


def heart_mandala_texture():
    """96 x 96: the golden mandala that turns the other way at its heart: a flower of eight, a star, a ring of beads."""
    m = pk.Mark(96)
    for k in range(8):
        pts = _petal_points(m, .34, .94, k * math.tau / 8, .30)
        m.line(pts, 1, 255, closed=True)
        m.line(_petal_points(m, .44, .78, k * math.tau / 8, .14), 1, 190, closed=True)
        m.dot(*m.at(.86, (k + .5) * math.tau / 8), 3, 255)
    m.ring(.32, 1, 255)
    m.ring(.97, 1, 255)
    m.poly(4, .29, 0, 1, 230)
    m.poly(4, .29, math.pi / 4, 1, 230)
    return m.done(GOLD_RAMP)


def halo_texture():
    """64 x 64: the halo: a ring of gold, twelve long rays and twelve small petals round it, beads between."""
    m = pk.Mark(64)
    m.ring(.52, 2, 255)
    m.ring(.42, 1, 190)
    for k in range(12):
        a = k * math.tau / 12
        pts = _petal_points(m, .58, .98 if k % 2 == 0 else .82, a, .13)
        m.fill(pts, 150)
        m.line(pts, 1, 255, closed=True)
        m.dot(*m.at(.66, a + math.pi / 12), 2, 255)
    return m.done(GOLD_RAMP)


def ring_texture():
    """96 x 96, white: a ring one pixel thick, a fainter one inside it, for ripples and shocks."""
    n = 96
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    for y in range(n):
        for x in range(n):
            r = math.hypot(x - 47.5, y - 47.5)
            a = 255 if 46.2 < r <= 47.5 else 110 if 45 < r <= 46.2 else 90 if 41.5 < r <= 42.6 else 0
            if a:
                img.putpixel((x, y), (255, 255, 255, a))
    return img


def glint_texture():
    """11 x 11, white: a star of four points, as a jewel throws one."""
    img = Image.new("RGBA", (11, 11), (0, 0, 0, 0))
    for y in range(11):
        for x in range(11):
            u, v = abs(x - 5), abs(y - 5)
            if u == 0 or v == 0:
                a = (255, 255, 255, 220, 150, 70)[max(u, v)]
            elif u + v == 2:
                a = 200
            elif u + v == 3:
                a = 70
            else:
                continue
            img.putpixel((x, y), (255, 255, 255, a))
    return img


def shine_texture():
    """16 x 16: near white, for beams of light."""
    return pk.face(pk.ramp("e4e4e4", "f2f2f2", "ffffff"), 1571, 16, 5, .5)


def pillar_texture():
    """16 x 32, white: a side of a pillar of light, whole at its foot (the bottom) and thinning by steps toward its top."""
    img = Image.new("RGBA", (16, 32), (0, 0, 0, 0))
    rng = random.Random(1572)
    tall = [rng.random() for _ in range(16)]
    for y in range(32):
        for x in range(16):
            up = 1 - y / 31
            a = 1 - max(0, up - .15 * tall[x]) * (1.02 + .35 * tall[x])
            a = round(max(0, min(1, a)) * 7) / 7
            if a > 0:
                img.putpixel((x, y), (255, 255, 255, int(255 * a)))
    return img


def flame_texture():
    """16 x 32: a small flame, two frames of it one over the other: rose at its edge, gold, white at its heart."""
    ramp = pk.ramp("c83c7a", "ff7a4a", "ffb03c", "ffe07c", "fffbe0")
    img = Image.new("RGBA", (16, 32), (0, 0, 0, 0))
    shapes = ([(1, 1), (1, 1), (0, 2), (0, 2), (-1, 3), (-1, 4), (0, 4), (0, 5), (1, 5), (0, 5), (0, 4), (0, 3)],
              [(-1, 1), (-1, 2), (0, 2), (1, 3), (1, 3), (0, 4), (0, 5), (0, 5), (-1, 5), (0, 5), (0, 4), (0, 3)])
    for f, rows in enumerate(shapes):
        for j, (shift, half) in enumerate(rows):
            y = f * 16 + 3 + j
            for x in range(16):
                d = abs(x - 7.5 - shift)
                if d < half:
                    inner = (half - d) * 1.1 + (j - 5) * .16
                    _put(img, x, y, ramp[max(0, min(4, int(inner)))])
    return img


# ------------------------------------------------------------------------------------------------------- icons

def _icon(draw, cx=.5, cy=.5, bg=(70, 30, 60)):
    return g.painted(64, draw, (cx, cy, bg, NIGHT), 16)


def _a(c, a=255):
    return tuple(int(x) for x in c) + (a,)


def _petal(d, S, x, y, length, width, angle, fill, outline=None):
    """A petal from (x, y) (its root), {length} long toward {angle} (radians, 0 = right, pi/2 = down)."""
    ca, sa = math.cos(angle), math.sin(angle)
    pts = []
    for side in (1, -1):
        rng = range(13) if side == 1 else range(12, -1, -1)
        for i in rng:
            t = i / 12
            w = width * .5 * math.sin(math.pi * t ** .8) ** .7 * side
            px, py = t * length, w
            pts.append(((x + px * ca - py * sa) * S, (y + px * sa + py * ca) * S))
    d.polygon(pts, fill=_a(fill), outline=_a(outline) if outline else None)


def _lotus(d, img, S, cx, cy, size, open_=1.0, tip=PINK):
    """A lotus seen from the side: outer petals spread, inner ones cupped, the heart glowing."""
    for k, (ang, ln, col) in enumerate(((-150, .9, BLUSH), (-30, .9, BLUSH), (-125, 1.0, PINK), (-55, 1.0, PINK), (-105, 1.05, tip), (-75, 1.05, tip),
                                        (-90, 1.0, WHITE))):
        a = math.radians(-90 + (ang + 90) * open_)
        _petal(d, S, cx, cy, size * ln, size * .55, a, col, ROSE)


def razor_petals_icon():
    def draw(d, img, S):
        for k, (x, y, a) in enumerate(((.18, .78, -.75), (.3, .62, -.55), (.22, .45, -.35))):
            d.line([(x * S - .12 * S, y * S + .1 * S), (x * S + .05 * S, y * S - .02 * S)], fill=_a((255, 230, 240), 150), width=max(1, S // 40))
            _petal(d, S, x, y, .55, .2, a, (PINK, BLUSH, ROSE)[k], ROSE)
        g.glow_spot(img, .8 * S, .2 * S, .14 * S, (255, 200, 230), .8)
    return _icon(draw)


def lotus_bud_icon():
    def draw(d, img, S):
        d.pieslice((-.1 * S, .76 * S, 1.1 * S, 1.3 * S), 180, 360, fill=_a((60, 46, 34)))
        for x, a in ((.24, 3.4), (.76, -.25)):
            d.ellipse(((x - .17) * S, .74 * S, (x + .17) * S, .86 * S), fill=_a(LEAF), outline=_a(LEAF_DARK))
        for k, (a, col) in enumerate(((-1.85, PINK), (-1.29, PINK), (-1.62, BLUSH), (-1.52, WHITE))):
            _petal(d, S, .5, .8, .62, .3 if k < 2 else .22, a, col, ROSE)
        g.glow_spot(img, .5 * S, .16 * S, .18 * S, GOLD, 1)
    return _icon(draw, .5, .3)


def sacred_pond_icon():
    def draw(d, img, S):
        d.ellipse((.04 * S, .45 * S, .96 * S, .95 * S), fill=_a(JADE), outline=_a((140, 230, 220)), width=max(1, S // 32))
        for x, y, r in ((.25, .62, .12), (.72, .8, .1), (.68, .58, .08)):
            d.ellipse(((x - r) * S, (y - r * .45) * S, (x + r) * S, (y + r * .45) * S), fill=_a(LEAF), outline=_a(LEAF_DARK))
        _lotus(d, img, S, .48, .7, .3, .9)
        g.glow_spot(img, .5 * S, .55 * S, .2 * S, GOLD, .6)
    return _icon(draw, .5, .7, (40, 60, 70))


def lotus_throne_icon():
    def draw(d, img, S):
        d.ellipse((.28 * S, .06 * S, .72 * S, .5 * S), outline=_a(GOLD), width=max(2, S // 16))
        g.glow_spot(img, .5 * S, .28 * S, .26 * S, GOLD, .7)
        d.ellipse((.4 * S, .2 * S, .6 * S, .4 * S), fill=_a((90, 60, 120)))
        _lotus(d, img, S, .5, .86, .38, 1.15)
    return _icon(draw, .5, .4)


def mire_roots_icon():
    def draw(d, img, S):
        d.ellipse((-.1 * S, .66 * S, 1.1 * S, 1.2 * S), fill=_a(MUD))
        d.ellipse((.1 * S, .7 * S, .9 * S, .86 * S), fill=_a((84, 64, 44)))
        for x0, side in ((.2, -1), (.8, 1)):
            pts = [((x0 + side * .1 * math.sin(t * 2.4)) * S, (.8 - t * .5) * S) for t in [i / 10 for i in range(11)]]
            for i in range(len(pts) - 1):
                w = int(S * (.12 - .05 * i / 10)) if i % 3 != 2 else int(S * .05)
                d.line([pts[i], pts[i + 1]], fill=_a((240, 222, 188)), width=w)
            hx, hy = pts[-1]
            d.ellipse((hx - .03 * S, hy - .03 * S, hx + .03 * S, hy + .03 * S), fill=_a((200, 170, 130)))
        d.line((.5 * S, .78 * S, .5 * S, .5 * S), fill=_a((110, 158, 74)), width=max(2, S // 22))
        _lotus(d, img, S, .5, .52, .22, .7)
        g.glow_spot(img, .5 * S, .4 * S, .14 * S, GOLD, .5)
    return _icon(draw, .5, .5, (50, 40, 50))


#: The pits of the seed head (in pairs, fractions of its radius).
PITS = [(0.0, 0.0)] + [(math.cos(i * math.tau / 6) * .38, math.sin(i * math.tau / 6) * .38) for i in range(6)] + \
       [(math.cos((i + .5) * math.tau / 10) * .74, math.sin((i + .5) * math.tau / 10) * .74) for i in range(10)]


def seed_pod_icon():
    def draw(d, img, S):
        d.line([(.5 * S, .62 * S), (.42 * S, .95 * S)], fill=_a((110, 150, 70)), width=max(2, S // 14))
        d.polygon([(.18 * S, .3 * S), (.82 * S, .3 * S), (.58 * S, .66 * S), (.42 * S, .66 * S)], fill=_a((150, 180, 90)), outline=_a(LEAF_DARK))
        d.ellipse((.16 * S, .18 * S, .84 * S, .42 * S), fill=_a((214, 220, 128)), outline=_a((120, 140, 60)), width=max(1, S // 40))
        for px, py in PITS:
            x, y = .5 + px * .3, .3 + py * .1
            d.ellipse(((x - .035) * S, (y - .02) * S, (x + .035) * S, (y + .02) * S), fill=_a((90, 120, 50)))
        g.glow_spot(img, .5 * S, .25 * S, .2 * S, GOLD, .5)
    return _icon(draw, .5, .4, (50, 60, 40))


def lotus_mandala_icon():
    def draw(d, img, S):
        c = .5 * S
        for r, w in ((.44, 2), (.3, 2), (.12, 3)):
            d.ellipse((c - r * S, c - r * S, c + r * S, c + r * S), outline=_a(PINK), width=max(1, S // (16 * w)))
        for k in range(8):
            a = k * math.tau / 8
            _petal(d, S, .5 + math.cos(a) * .12, .5 + math.sin(a) * .12, .2, .12, a, BLUSH, PINK)
        for k in range(16):
            a = (k + .5) * math.tau / 16
            _petal(d, S, .5 + math.cos(a) * .31, .5 + math.sin(a) * .31, .12, .08, a, PINK)
        g.glow_spot(img, c, c, .14 * S, GOLD, 1)
    return _icon(draw, .5, .5, (80, 30, 70))


def lotus_lanterns_icon():
    def draw(d, img, S):
        for cx, cy, s in ((.62, .58, .3), (.26, .34, .18)):
            g.glow_spot(img, cx * S, (cy - s * .3) * S, s * 1.3 * S, (255, 170, 90), .8)
            d.ellipse(((cx - s * .8) * S, (cy - s * .06) * S, (cx + s * .8) * S, (cy + s * .2) * S), fill=_a(LEAF))
            _lotus(d, img, S, cx, cy, s, .55, PINK)
            g.glow_spot(img, cx * S, (cy - s * .45) * S, s * .4 * S, (255, 240, 200), 1)
    return _icon(draw, .5, .5, (40, 30, 70))


def petal_storm_icon():
    def draw(d, img, S):
        for k, (y, r) in enumerate(((.82, .14), (.66, .24), (.5, .34), (.32, .42))):
            d.arc(((.5 - r) * S, (y - r * .3) * S, (.5 + r) * S, (y + r * .3) * S), 0, 360, fill=_a((255, 200, 225), 110), width=max(1, S // 40))
        for k in range(16):
            t = k / 15
            a = t * math.tau * 2.2
            r = .14 + .3 * t
            y = .84 - .54 * t
            x = .5 + math.cos(a) * r
            yy = y + math.sin(a) * r * .3
            _petal(d, S, x, yy, .13 + .04 * t, .08, a + 1.7, (WHITE, PINK, ROSE)[k % 3], ROSE)
        g.glow_spot(img, .5 * S, .6 * S, .16 * S, (255, 190, 225), .5)
    return _icon(draw, .5, .55)


def thousand_petal_lotus_icon():
    def draw(d, img, S):
        for k in range(16):
            a = k * math.tau / 16
            d.line([(.5 * S, .5 * S), ((.5 + math.cos(a) * .5) * S, (.5 + math.sin(a) * .5) * S)], fill=_a(GOLD, 140), width=max(1, S // 48))
        g.glow_spot(img, .5 * S, .45 * S, .4 * S, GOLD, .9)
        for ring, (n, ln, col) in enumerate(((10, .4, ROSE), (8, .34, PINK), (6, .26, BLUSH), (5, .18, WHITE))):
            for k in range(n):
                a = math.pi + (k + .5) / n * math.pi + (ring % 2) * .1
                _petal(d, S, .5, .66, ln, ln * .5, a, col, ROSE)
        g.glow_spot(img, .5 * S, .56 * S, .1 * S, (255, 250, 220), 1)
        d.ellipse((.14 * S, .68 * S, .86 * S, .82 * S), fill=_a(JADE, 200))
    return _icon(draw, .5, .5, (90, 40, 80))


ICONS = (("razor_petals", razor_petals_icon), ("lotus_bud", lotus_bud_icon), ("sacred_pond", sacred_pond_icon), ("lotus_throne", lotus_throne_icon),
         ("mire_roots", mire_roots_icon), ("seed_pod", seed_pod_icon), ("lotus_mandala", lotus_mandala_icon), ("lotus_lanterns", lotus_lanterns_icon),
         ("petal_storm", petal_storm_icon), ("thousand_petal_lotus", thousand_petal_lotus_icon))


# --------------------------------------------------------------------------------------------------- the spellbook

COVER = (196, 92, 142)
COVER_LIGHT = (232, 140, 184)
COVER_DARK = (122, 44, 86)


def affinity_ring_lotus():
    return g.from_grid([
        "................",
        "......oooo......",
        ".....oPWWPo.....",
        ".....oWYYWo.....",
        "....oooooooo....",
        "...ohllllbbso...",
        "..ohlo....obso..",
        "..olo......oso..",
        "..ovo......oso..",
        "..olo......ovo..",
        "..obso....osso..",
        "...obbvbbssso...",
        "....oooooooo....",
        "................",
        "................",
        "................",
    ], {"o": NIGHT, "h": (255, 244, 220), "l": GOLD, "b": (210, 150, 60), "s": (130, 80, 30), "v": PINK, "P": ROSE, "W": PINK, "Y": GOLD})


def _lit(img):
    """The same picture for light, which is added to what lies behind it: what was faint is made dark."""
    a = np.asarray(img).astype(float)
    out = np.dstack([a[..., :3] * a[..., 3:] / 255, np.where(a[..., 3] > 0, 255, 0)])
    return Image.fromarray(out.astype(np.uint8), "RGBA")


def main():
    g.save(petal_texture(), "textures/entity/lotus/petal.png")
    g.save(leaf_texture(), "textures/entity/lotus/leaf.png")
    g.save(pod_texture(), "textures/entity/lotus/pod.png")
    g.save(fibre_texture(), "textures/entity/lotus/fibre.png")
    g.save(root_texture(), "textures/entity/lotus/root.png")
    g.save(mud_texture(), "textures/entity/lotus/mud.png")
    g.save(mandala_texture(), "textures/entity/lotus/mandala.png")
    g.save(heart_mandala_texture(), "textures/entity/lotus/heart_mandala.png")
    g.save(mire_texture(), "textures/entity/lotus/mire.png")
    g.save(pond_texture(), "textures/entity/lotus/pond.png")
    g.save(_lit(ripples_texture(1563)), "textures/entity/lotus/ripples_0.png")
    g.save(_lit(ripples_texture(1583)), "textures/entity/lotus/ripples_1.png")
    g.save(halo_texture(), "textures/entity/lotus/halo.png")
    g.save(_lit(ring_texture()), "textures/entity/lotus/ring.png")
    g.save(_lit(glint_texture()), "textures/entity/lotus/glint.png")
    g.save(shine_texture(), "textures/entity/lotus/shine.png")
    g.save(pillar_texture(), "textures/entity/lotus/pillar.png")
    g.save(flame_texture(), "textures/entity/lotus/flame.png")
    for name, icon in ICONS:
        g.save(icon(), f"textures/gui/spell_icons/{name}.png")
    g.save(affinity_ring_lotus(), "textures/item/affinity_ring_lotus.png")
    g.write_json("models/item/affinity_ring_lotus.json", {"parent": "item/generated", "textures": {"layer0": "arcanes_oublies:item/affinity_ring_lotus"}})
    g.book_models("lotus_codex")


if __name__ == "__main__":
    main()
