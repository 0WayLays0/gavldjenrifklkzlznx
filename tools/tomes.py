#!/usr/bin/env python3
"""Every spellbook of the mod, each with a shape, a hide, metals and an emblem of its own (made in tome_forge.py). Original designs, INSPIRED by the four pictures the user
gave (sculpted corners, medallions, straps, light in the cracks); nothing is copied from them.
gen_assets.book_models(name) calls forge(name) once a school has written the rest of what is its own; run this file alone to make them all again.
"""
import math
import os
import sys

import numpy as np

import gen_assets as g
import tome_forge as f
from tome_forge import CX, CY, Tome, V, polar, unit

TAU = math.tau


def rounded(pts):
    """A polygon whose corners are eased, each by its own third number."""
    n, out = len(pts), []
    for i in range(n):
        a, b, c = V(*pts[i - 1][:2]), V(*pts[i][:2]), V(*pts[(i + 1) % n][:2])
        r = pts[i][2] if len(pts[i]) > 2 else .05
        la, lc = np.linalg.norm(a - b), np.linalg.norm(c - b)
        p, q = b + (a - b) / la * min(r, la * .46), b + (c - b) / lc * min(r, lc * .46)
        k = 1 if r < .12 else 2 if r < .4 else 3 if r < 1 else 4
        out += [p * (1 - t) ** 2 + b * 2 * t * (1 - t) + q * t * t for t in np.linspace(0, 1, k + 1)] if k > 1 else [b]
    return out


def dense(p, most=.85):
    """Its long sides cut into shorter ones, so that they follow what is under them."""
    out = []
    for a, b in zip(p, p[1:] + p[:1]):
        n = max(1, math.ceil(np.linalg.norm(b - a) / most))
        out += [a + (b - a) * i / n for i in range(n)]
    return out


def soft(poly, r=.16): return rounded([(x, y, r) for x, y in poly])


def _fan():
    pts = [(.45, .35, .2), (3.2, .1, 1)]
    for i in range(5):
        a = math.radians(-62 + 31 * i)
        for da, r in ((-13, 5.75), (0, 6.35), (13, 5.75)):
            b = a + math.radians(da)
            pts.append((1.55 + math.cos(b) * r, 5 + math.sin(b) * r * .93, .15 if da else .9))
    return pts + [(3.2, 9.9, 1), (.45, 9.65, .2)]


def _cog():
    pts = [(.45, .3, .2), (2.2, .3, .1), (2.4, -.15, .1), (3.6, -.15, .1), (3.8, .3, .1), (5.2, .3, .1), (5.4, -.1, .1), (6.7, .05, .5)]
    for y in (1.3, 3.5, 5.7, 7.9):
        pts += [(7.15, y - .25, .1), (7.75, y, .1), (7.75, y + 1.05, .1), (7.15, y + 1.3, .1)] if y > 1.3 else [(7.7, 1.0, .1), (7.7, 2.05, .1), (7.15, 2.3, .1)]
    return pts + [(6.7, 9.95, .5), (5.4, 10.1, .1), (5.2, 9.7, .1), (3.8, 9.7, .1), (3.6, 10.15, .1), (2.4, 10.15, .1), (2.2, 9.7, .1), (.45, 9.7, .2)]


OUTLINES = {
    "gentle": [(.45, .35, .3), (6.4, .02, 1.0), (7.65, 1.3, 1.1), (7.2, 5, 3), (7.65, 8.7, 1.1), (6.4, 9.98, 1.0), (.45, 9.65, .3)],
    "gothic": [(.45, .5, .2), (2.2, .75, .9), (3.9, -.15, .12), (5.6, .75, .9), (7.75, -.1, .1), (7.0, 2.0, 1.0), (7.55, 5, .25), (7.0, 8.0, 1.0), (7.75, 10.1, .1), (5.6, 9.25, .9), (3.9, 10.15, .12), (2.2, 9.25, .9), (.45, 9.5, .2)],
    "scallop": [(.45, .3, .2), (6.2, .02, .8), (7.55, .9, .9), (6.95, 2.55, .2), (7.95, 3.75, 1.0), (6.95, 5, .2), (7.95, 6.25, 1.0), (6.95, 7.45, .2), (7.55, 9.1, .9), (6.2, 9.98, .8), (.45, 9.7, .2)],
    "shield": [(.45, .3, .2), (4.7, -.05, 1.2), (6.9, 1.6, 1.4), (8.05, 5, .5), (6.9, 8.4, 1.4), (4.7, 10.05, 1.2), (.45, 9.7, .2)],
    "claw": [(.45, .4, .2), (3.8, .7, 2), (6.2, .4, .9), (8.2, -.55, .06), (7.15, 1.9, 1.1), (6.95, 5, 2.4), (7.15, 8.1, 1.1), (8.2, 10.55, .06), (6.2, 9.6, .9), (3.8, 9.3, 2), (.45, 9.6, .2)],
    "broken": [(.45, .3), (2.1, .6), (2.8, .15), (5.1, .3), (5.9, .8), (7.5, .1), (6.95, 1.7), (7.65, 2.6), (7.0, 3.9), (7.75, 5.4), (7.1, 6.4), (7.6, 8.1), (6.8, 8.8), (7.4, 9.95), (4.7, 9.45), (3.8, 9.95), (.45, 9.6)],
    "leaf": [(.45, 1.0, .5), (2.2, .4, 1.2), (4.6, -.1, 1.2), (8.1, -.55, .08), (7.8, 2.6, 1.6), (7.35, 5.5, 1.6), (6.6, 8.2, 1.6), (4.9, 9.8, 1.3), (2.2, 9.85, 1), (.45, 9.6, .2)],
    "crystal": [(.45, .3), (5.2, .0), (7.75, 1.9), (7.1, 4.4), (7.95, 6.4), (6.3, 9.95), (2.4, 10.2), (.45, 9.6)],
    "shell": _fan(),
    "flame": [(.45, .3, .2), (5.4, .0, .9), (6.9, .8, .6), (7.95, 2.7, .06), (6.95, 2.75, .35), (7.15, 3.9, .5), (8.2, 5.9, .06), (7.0, 5.75, .35), (7.15, 6.9, .5), (7.9, 8.9, .06), (6.6, 8.75, .4), (6.4, 10.4, .08), (5.1, 9.75, .5), (.45, 9.65, .2)],
    "cog": _cog(),
    "arch": [(.45, .3, .2), (6.7, .25, .7), (7.35, 1.3, .7), (7.35, 6.4, 2.2), (6.5, 9.2, 1.9), (3.9, 10.45, 2.2), (1.5, 9.75, 1), (.45, 9.35, .4)],
    "wave": [(.45, .35, .2), (3, .0, 1.5), (5.4, .65, 1.4), (7.75, -.2, .3), (7.1, 2.4, 1.4), (7.85, 4.8, 1.4), (7.05, 7.2, 1.4), (7.9, 9.9, .3), (5.4, 9.4, 1.4), (3, 10.1, 1.4), (.45, 9.65, .2)],
}
#: Half of a corner piece: out from the corner along one side, back to the diagonal; the other half is its image.
CORNERS = {
    "leafy": [(-.24, -.24), (.6, -.34), (1.35, -.2), (2.3, -.22), (1.95, .12), (1.45, .28), (1.75, .75), (1.15, .66), (.95, .62), (1.15, 1.15)],
    "stepped": [(-.26, -.26), (2.0, -.26), (2.0, .16), (1.45, .16), (1.45, .55), (.85, .55), (.85, .85)],
    "talon": [(-.62, -.62), (.15, -.34), (1.1, -.32), (2.2, -.14), (1.3, .2), (1.55, .62), (.8, .46), (.72, .72)],
    "petal": [(-.18, -.18), (.55, -.34), (1.35, -.18), (1.85, .22), (1.25, .5), (.8, .42), (1.2, 1.2)],
    "shard": [(-.42, -.42), (.6, -.32), (1.5, -.5), (1.15, .12), (2.3, .3), (.95, .62), (.72, .72)],
    "wing": [(-.42, -.42), (.4, -.24), (2.4, -.36), (1.75, .1), (1.95, .62), (1.25, .45), (1.35, 1.0), (1.0, 1.0)],
    "clasped": [(-.28, -.28), (1.5, -.28), (1.85, .1), (1.5, .48), (.7, .55), (.55, .55)],
}


# ---------------------------------------------------------------- shapes that serve again

def leaf(r0, r1, w, at=.45): return soft([(r0, -w * .45), (r0 + (r1 - r0) * at, -w), (r1, -.02), (r1, .02), (r0 + (r1 - r0) * at, w), (r0, w * .45)], .3)
def spike(r0, r1, w): return [(r0, -w), (r1, -.02), (r1, .02), (r0, w)]


def gear(c, r, n, deep=.22):
    out = []
    for i in range(n):
        a = TAU * i / n
        for da, q in ((-.30, r - deep), (-.20, r), (.20, r), (.30, r - deep)):
            out.append(V(*c) + polar(q, a + da * TAU / n))
    return out


def spiral(c, r, turns, a0=0.0, way=1, tip=.12, n=26, z=.16):
    return [(*(V(*c) + polar(r * (1 - t) + tip * t, a0 + way * turns * TAU * t)), z + .10 * t) for t in np.linspace(0, 1, n)]


def curve(pts, n=16, z=.12):
    """A line through points, eased; {z}: how far out it lies."""
    P = [V(*p[:2]) for p in pts]
    P = [2 * P[0] - P[1]] + P + [2 * P[-1] - P[-2]]
    out = []
    for i in range(1, len(P) - 2):
        a, b, c, d = P[i - 1:i + 3]
        for t in np.linspace(0, 1, max(2, n // (len(P) - 3)), endpoint=i == len(P) - 3):
            out.append((*(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3)), z))
    return out


def skull(s, c, k=1.0, m="B", lit=True):
    x, y = c
    s.dome((x, y + .28 * k), .95 * k, .88 * k, h=.75 * k, m=m, rows=5, segs=18)
    s.plate(soft([(x - .62 * k, y - .25 * k), (x + .62 * k, y - .25 * k), (x + .46 * k, y - 1.12 * k), (x - .46 * k, y - 1.12 * k)], .2), .42 * k, .14, 0, m)
    for e in (-1, 1):
        s.dome((x + .38 * k * e, y + .12 * k), .27 * k, .25 * k, h=.16 * k, m="glow" if lit else "hide", rows=2, segs=10, lift=.66 * k, shines=lit)
    s.plate([(x - .12 * k, y - .42 * k), (x + .12 * k, y - .42 * k), (x, y - .12 * k)], .10, .03, .60 * k, "hide")
    for i in range(-2, 3):
        s.tube([(x + i * .17 * k, y - .72 * k, .44 * k), (x + i * .16 * k, y - 1.10 * k, .42 * k)], .055 * k, "hide", 5)


def eye(s, c, rx, ry, m="gem", lids="A", slit=True):
    x, y = c
    s.dome(c, rx, ry, h=.62, m=m, rows=5, segs=22)
    if slit:
        s.dome(c, .10 * rx + .05, ry * .66, h=.20, m="hide", rows=3, segs=12, lift=.52)
    for e in (1, -1):
        p = [(x + rx * 1.45 * math.cos(a), y + e * (ry * 1.25 * math.sin(a))) for a in np.linspace(0, math.pi, 13)]
        q = [(x + rx * 1.02 * math.cos(a), y + e * (ry * .80 * math.sin(a))) for a in np.linspace(math.pi, 0, 13)][1:-1]
        s.plate(p + q, .46, .10, 0, lids)


def bookmark(s, x=3.2, m="B", way=1):
    """A ribbon out of its pages, curling as it hangs."""
    y0 = min(p[1] for p in s.outline if abs(p[0] - x) < 1.2)
    pts = [(x, y0 + 1.0, 0), (x + .05 * way, y0 - .1, .1), (x + .35 * way, y0 - .8, .3), (x + .15 * way, y0 - 1.5, .1), (x + .55 * way, y0 - 2.0, -.1)]
    for (xa, ya, za), (xb, yb, zb) in zip(pts, pts[1:]):
        for sgn in (1, -1):
            q = [(xa - .24, ya, za), (xb - .24, yb, zb), (xb + .24, yb, zb), (xa + .24, ya, za)]
            n = V(0, .2, 1) * sgn
            s.add(q if sgn > 0 else q[::-1], [s.cap(m, V((p[0] - xa) * 1.6, .3, .8)) for p in (q if sgn > 0 else q[::-1])], [n] * 4)


# ---------------------------------------------------------------- how hides are worked

def _tone(fn):
    def work(w, h, seed):
        ys, xs = np.mgrid[0:h, 0:w]
        return fn(xs / f.PX - .2, 10 - ys / f.PX, lambda n, k=0, o=4: f.fbm(w, h, n, seed + 40 + k, o))
    return work


scales = _tone(lambda x, y, n: .30 * (np.hypot(((x * 1.6 + (np.floor(y * 2.2) % 2) * .5) % 1) - .5, ((y * 2.2) % 1) - .15) - .55))
wood = _tone(lambda x, y, n: .20 * np.sin((x + .9 * n(3)) * 15) + .16 * (n(18, 1, 2) - .5))
cracked = _tone(lambda x, y, n: -.42 * (np.abs(n(4, 2, 3) - .5) < .012) - .30 * (np.abs(n(6, 3, 3) - .5) < .010))
rocky = _tone(lambda x, y, n: .85 * (n(7, 4) - .5) - .30 * (np.abs(n(3, 5, 3) - .5) < .012))
bricks = _tone(lambda x, y, n: -.34 * ((((y * 1.15) % 1) < .10) | (((x * .62 + (np.floor(y * 1.15) % 2) * .5) % 1) < .06)) + .34 * (n(8, 6) - .5))
quilted = _tone(lambda x, y, n: .20 * np.abs(np.sin((x + y) * 2.1)) * np.abs(np.sin((x - y) * 2.1)) - .08)
waved = _tone(lambda x, y, n: .16 * np.sin(y * 5 + 1.6 * np.sin(x * 1.5 + 2 * n(3))))
fleshy = _tone(lambda x, y, n: .55 * (n(5, 7, 3) - .5) + .24 * (np.abs(n(4, 8, 3) - .5) < .016))
patchy = _tone(lambda x, y, n: .9 * np.clip(n(4, 9) - .55, 0, 1) * 1.6)


def veins(seeds, wide=2.0, long=26, fork=.22):
    """Lines of light that wander out from where they are born, and fork."""
    def draw(d, at, k, rng):
        def run(p, a, w, left):
            for _ in range(int(left)):
                a += rng.normal(0, .42)
                q = p + polar(.24, a)
                d.line((*at(*p), *at(*q)), fill=255, width=max(1, int(w)))
                if rng.random() < fork * .4 and left > 6:
                    run(q, a + rng.choice((-1, 1)) * .8, w * .7, left * .45)
                p, w = q, w * .965
        for x, y, a in seeds:
            run(V(x, y), a, wide * 1.6, long)
    return draw


def round_veins(n=9, r=1.6, **kw): return veins([(CX + math.cos(TAU * i / n + .2) * r, CY + math.sin(TAU * i / n + .2) * r, TAU * i / n + .2) for i in range(n)], **kw)


def rays(n, r0, r1, w=2, turn=0.0):
    def draw(d, at, k, rng):
        for i in range(n):
            a = turn + TAU * i / n
            d.line((*at(*(V(CX, CY) + polar(r0, a))), *at(*(V(CX, CY) + polar(r1, a)))), fill=230, width=w)
    return draw


def circles(*rs, w=2):
    def draw(d, at, k, rng):
        for r in rs:
            x, y = at(CX, CY)
            d.ellipse((x - r * k, y - r * k, x + r * k, y + r * k), outline=230, width=w)
    return draw


def runes(r, n=12, size=.34):
    """Signs of our own in a round."""
    def draw(d, at, k, rng):
        for i in range(n):
            a = TAU * i / n
            c, u, v = V(CX, CY) + polar(r, a), polar(1, a), polar(1, a + math.pi / 2)
            for _ in range(3):
                p, q = (c + u * rng.choice((-1, 0, 1)) * size * .6 + v * rng.choice((-1, 0, 1)) * size * .5 for _ in range(2))
                d.line((*at(*p), *at(*q)), fill=255, width=5)
            d.line((*at(*(c - u * size * .7)), *at(*(c + u * size * .7))), fill=255, width=5)
    return draw


def curls(places, w=4):
    def draw(d, at, k, rng):
        for x, y, r, a0, way in places:
            d.line([at(*(V(x, y) + polar(r * (1 - t) ** .85, a0 + way * t * 6.6))) for t in np.linspace(0, .95, 34)], fill=235, width=w, joint="curve")
    return draw


def both(*fns): return lambda *a: [q(*a) for q in fns] and None
FLOURISH = [(2.1, 8.2, .8, 4.7, 1), (5.7, 8.2, .8, 4.7, -1), (2.1, 1.8, .8, 1.6, -1), (5.7, 1.8, .8, 1.6, 1), (1.7, 6.7, .45, 1.6, -1), (6.1, 6.7, .45, 1.6, 1), (1.7, 3.3, .45, 4.7, 1), (6.1, 3.3, .45, 4.7, -1)]

# ---------------------------------------------------------------- stuffs (from their dark to their light)
GOLD = ((58, 30, 8), (146, 92, 26), (224, 168, 62), (255, 232, 152))
OLD_GOLD = ((44, 26, 10), (112, 74, 28), (184, 134, 58), (238, 206, 132))
SILVER = ((34, 38, 50), (108, 116, 134), (186, 194, 210), (248, 250, 255))
IRON = ((16, 17, 22), (54, 57, 66), (104, 108, 120), (186, 190, 204))
BRONZE = ((40, 20, 10), (112, 64, 30), (176, 112, 58), (238, 190, 124))
COPPER = ((56, 20, 10), (150, 72, 38), (214, 124, 74), (255, 206, 158))
BONE = ((64, 48, 34), (150, 128, 96), (212, 194, 158), (250, 242, 218))
STONE = ((36, 38, 42), (92, 96, 100), (142, 146, 148), (206, 208, 206))
BARK = ((26, 16, 8), (78, 52, 28), (124, 88, 50), (182, 142, 90))
STRAP = ((26, 12, 8), (78, 38, 22), (128, 70, 42), (190, 124, 80))


def ramp(dark, mid, light, shine): return (dark, mid, light, shine)


RUBY, EMERALD = ((40, 0, 8), (140, 6, 26), (236, 44, 60), (255, 176, 170)), ((0, 30, 16), (6, 104, 56), (52, 206, 116), (196, 255, 214))
AMBER, VIOLET = ((62, 20, 0), (176, 78, 8), (255, 170, 48), (255, 240, 180)), ((22, 6, 50), (92, 34, 170), (172, 104, 255), (234, 212, 255))
AZURE, TEAL = ((4, 16, 56), (18, 74, 172), (78, 162, 255), (212, 240, 255)), ((0, 34, 40), (6, 110, 116), (60, 214, 206), (208, 255, 248))
PEARL, NIGHT = ((92, 96, 118), (170, 176, 200), (226, 230, 244), (255, 255, 255)), ((0, 0, 0), (8, 8, 12), (22, 23, 30), (70, 74, 90))
BOOKS = {}


def book(name, outline, corners, hide, metal, gem, **spec):
    def keep(make):
        BOOKS[name] = (outline, corners, dict(spec, hide=hide, metal=metal, gem=gem), make)
        return make
    return keep


def corners_of(s):
    """Where its corner pieces go: the two far corners, and two smaller by the spine."""
    out = []
    for dy in (1, -1):
        p = max(s.outline, key=lambda q: q[0] * 1.0 + q[1] * dy)
        out.append((p[0] - .16, p[1] - .16 * dy, -1, -dy, 1.0))
        q = max((q for q in s.outline if q[0] < 1.6), key=lambda q: q[1] * dy - q[0] * .3)
        out.append((max(.95, q[0] + .2), q[1] - .2 * dy, 1, -dy, .74))
    return out


# ================================================================ the books

@book("golden_grimoire", "gentle", "leafy", ((34, 8, 12), (84, 20, 26), (134, 42, 40), (186, 88, 66)), GOLD, AMBER, draw=curls(FLOURISH))
def golden(s):
    s.about((CX, CY), 12, leaf(1.0, 2.55, .30), .22, phase=.26)
    s.about((CX, CY), 12, leaf(1.0, 2.05, .24), .32)
    s.ring((CX, CY), 1.12, .24, .44)
    s.dome((CX, CY), .92, h=.60)
    s.strap(5, .62, "B", 6.35)


@book("detonation_codex", "flame", "shard", ((14, 10, 10), (40, 30, 28), (72, 54, 48), (118, 88, 74)), IRON, AMBER, glow=((160, 30, 0), (255, 110, 10), (255, 214, 120)), work=cracked, lights=round_veins(11, 1.3, wide=2.4, long=17), worked="hammered")
def detonation(s):
    for i, (l, w) in enumerate(((2.7, .34), (1.9, .30), (2.9, .36), (2.0, .28), (2.5, .34), (1.8, .30), (3.0, .34), (2.1, .30), (2.6, .32))):
        a = i * TAU / 9 + .3
        s.plate([V(CX, CY) + polar(1, a) * x + polar(1, a + math.pi / 2) * y for x, y in spike(.9, l, w)], .42 - .08 * (i % 2), .12, 0, "A")
    s.ring((CX, CY), 1.10, .26, .50)
    s.dome((CX, CY), .90, h=.66, m="glow", shines=True)
    s.about((CX, CY), 5, spike(.30, 1.0, .10), .14, .04, .56, "A", .5)


@book("living_grimoire", "scallop", "talon", ((26, 12, 28), (70, 34, 66), (116, 66, 100), (172, 118, 142)), BONE, AMBER, second=((40, 14, 22), (110, 44, 56), (166, 84, 90), (216, 146, 140)), second_is="hide", work=fleshy, worked="bone",
      draw=veins([(1.2, 8.8, -1), (6.4, 8.8, -2), (1.2, 1.2, 1), (6.4, 1.2, 2)], wide=3), inlay=(150, 60, 84))
def living(s):
    eye(s, (CX, CY + .1), 1.35, 1.15, lids="B")
    s.dome((CX, CY + .1), .30, .74, h=.24, m="hide", rows=3, segs=14, lift=.50)
    # Its teeth, along the edge it opens by
    for i in range(9):
        y = 1.6 + i * .85
        x = max(p[0] for p in s.outline if abs(p[1] - y) < .7)
        for k in (1, -1):
            s.k = k
            s.tube([(x - .45, y, f.FACE - .28), (x - .05, y, f.FACE - .42), (x + .12, y + .04, f.FACE - 1.15)], [.17, .15, .02], "A", 6, on=False)
    s.k = 1
    bookmark(s, 3.0, "B")


@book("elder_rune_codex", "crystal", "stepped", ((20, 24, 32), (52, 60, 74), (88, 98, 114), (140, 150, 162)), STONE, AZURE, glow=((10, 60, 160), (60, 160, 255), (214, 244, 255)), work=rocky, worked="stone", lights=runes(3.05, 14, .32))
def elder(s):
    s.ring((CX, CY), 2.25, .20, .30, segs=32)
    s.plate([V(CX, CY) + polar(1.75, TAU * i / 8 + TAU / 16) for i in range(8)], .30, .20)
    for i in range(8):
        s.gem(V(CX, CY) + polar(2.25, i * TAU / 8), .17, .22, 6, "glow", .20, shines=True)
    # The sign in the middle of it
    for p in ([(3.85, 6.25), (3.85, 3.75)], [(3.85, 6.1), (4.75, 5.35)], [(3.85, 5.2), (2.95, 4.45)], [(4.75, 5.35), (3.85, 4.7)]):
        s.tube([(x, y, .32) for x, y in p], .085, "glow", 6, shines=True)


@book("six_inks_codex", "arch", "petal", ((96, 82, 60), (168, 150, 116), (212, 196, 160), (244, 234, 206)), OLD_GOLD, RUBY, gem2=NIGHT, draw=curls(FLOURISH[2:]), inlay=(120, 78, 34))
def inks(s):
    s.ring((CX, CY - .1), 2.0, .13, .24, segs=32)
    dyes = ("d0", "d1", "d2", "d3", "d4", "d5")
    for i, m in enumerate(dyes):
        c = V(CX, CY - .1) + polar(2.0, i * TAU / 6 + math.pi / 2)
        s.ring(c, .50, .13, .36, segs=16)
        s.dome(c, .42, h=.42, m=m, rows=3, segs=14, lift=.06)
    # A nib, its slit and its hole
    s.plate(soft([(CX, 3.0), (CX + .52, 4.5), (CX + .40, 5.9), (CX - .40, 5.9), (CX - .52, 4.5)], .22), .36, .14)
    s.dome((CX, 4.75), .15, h=.08, m="hide", rows=2, segs=10, lift=.36)
    s.tube([(CX, 4.6, .37), (CX, 3.25, .33)], .035, "hide", 5)


@book("soul_ledger", "gothic", "clasped", ((8, 26, 30), (20, 62, 66), (44, 104, 104), (104, 164, 154)), OLD_GOLD, TEAL, second=STRAP, second_is="hide", glow=((0, 90, 90), (40, 220, 200), (214, 255, 246)), draw=circles(3.1, w=3))
def ledger(s):
    s.ring((CX, CY), 1.95, .24, .40, segs=34)
    s.ring((CX, CY), 1.60, .07, .28, segs=30)
    s.plate([V(CX, CY) + polar(1.62, TAU * i / 24) for i in range(24)], .16, .10, top="Ae")
    s.about((CX, CY), 24, spike(1.98, 2.16, .06), .30, .02)
    # A small flame for a soul, on the coin
    s.plate(soft([(CX - .52, 4.3), (CX, 4.0), (CX + .52, 4.3), (CX + .60, 5.0), (CX + .18, 5.5), (CX + .22, 6.25), (CX - .28, 5.65), (CX - .60, 5.0)], .24), .26, .14, .14, "glow", shines=True)
    for y in (2.1, 7.9):
        s.strap(y, .58, "B", 5.6)


@book("rusted_codex", "broken", "clasped", ((26, 34, 30), (58, 78, 68), (96, 122, 106), (150, 176, 154)), COPPER, TEAL, worked="patina", second=((20, 52, 46), (52, 120, 104), (104, 182, 158), (184, 232, 210)), worked2="hammered", work=patchy)
def rusted(s):
    s.plate(gear((CX, CY), 2.2, 11), .34, .11)
    s.ring((CX, CY), 1.30, .24, .56, "B")
    s.gem((CX, CY), 1.02, .52, 9, lift=.12)
    for i in range(6):
        s.dome(V(CX, CY) + polar(1.78, i * TAU / 6 + .2), .16, h=.16, m="B", rows=2, segs=8, lift=.32)
    s.tube(curve([(1.4, 7.6), (2.6, 8.3), (4.4, 7.9), (6.4, 8.4)], 14, .14), .15, "A")
    s.tube(curve([(1.4, 2.4), (3.0, 1.7), (4.8, 2.2), (6.3, 1.7)], 14, .14), .15, "B")


@book("rampart_codex", "cog", "stepped", ((40, 36, 34), (92, 84, 78), (136, 126, 116), (188, 178, 164)), IRON, AMBER, second=STONE, work=bricks, worked="hammered", worked2="stone", tooled=.25)
def rampart(s):
    # A keep on a shield
    s.plate(soft([(CX - 1.9, 7.2), (CX + 1.9, 7.2), (CX + 1.8, 4.6), (CX + 1.0, 3.1), (CX, 2.35), (CX - 1.0, 3.1), (CX - 1.8, 4.6)], .22), .26, .17, 0, "A")
    s.plate([(CX - 1.0, 3.9), (CX + 1.0, 3.9), (CX + .86, 5.6), (CX + 1.16, 5.6), (CX + 1.16, 6.5), (CX + .70, 6.5), (CX + .70, 6.1), (CX + .26, 6.1), (CX + .26, 6.5), (CX - .26, 6.5), (CX - .26, 6.1), (CX - .70, 6.1), (CX - .70, 6.5), (CX - 1.16, 6.5),
             (CX - 1.16, 5.6), (CX - .86, 5.6)], .30, .08, .24, "B")
    s.plate(soft([(CX - .32, 3.95), (CX + .32, 3.95), (CX + .32, 4.7), (CX, 5.1), (CX - .32, 4.7)], .15), .10, .06, .52, "gem")
    for y in (1.35, 8.65):
        s.strap(y, .6, "A", 5.9, None)


@book("jewellers_codex", "gentle", "leafy", ((8, 10, 44), (22, 30, 98), (48, 66, 154), (110, 134, 214)), GOLD, AZURE, work=quilted, draw=curls(FLOURISH[:4], 3))
def jeweller(s):
    s.about((CX, CY), 8, leaf(1.45, 2.35, .34, .55), .26, phase=TAU / 16)
    s.ring((CX, CY), 1.45, .20, .36)
    s.gem((CX, CY), 1.32, .78, 10, table=.52)
    for i in range(8):
        c = V(CX, CY) + polar(2.55, i * TAU / 8)
        s.ring(c, .34, .10, .24, segs=12)
        s.gem(c, .30, .30, 6, "d%d" % (i % 6), .04)


@book("codex_out_of_time", "shell", "petal", ((8, 8, 26), (22, 24, 62), (46, 50, 104), (104, 108, 166)), OLD_GOLD, AMBER, gem2=((3, 5, 20), (12, 16, 48), (30, 36, 84), (92, 102, 164)), glow=((160, 60, 0), (255, 150, 30), (255, 236, 170)), draw=circles(2.95, 3.1, w=2), worked="hammered", lights=lambda d, at, k, rng: [d.ellipse((*(np.array(at(x, y)) - r), *(np.array(at(x, y)) + r)), fill=255) for x, y, r in ((rng.uniform(1, 6.9), rng.uniform(.8, 9.2), rng.choice((1.5, 2, 3))) for _ in range(46))])
def cosmos(s):
    # The face of its clock (its hands are light: see CodexOutOfTimeRenderer)
    s.ring((CX, CY), 2.55, .22, .26, segs=36)
    s.plate([V(CX, CY) + polar(2.36, TAU * i / 30) for i in range(30)], .12, .08, top="gem2")
    for i in range(12):
        a = i * TAU / 12
        s.plate([V(CX, CY) + polar(1, a) * x + polar(1, a + math.pi / 2) * y for x, y in ((1.85 if i % 3 else 1.6, -.07), (2.18, -.10), (2.18, .10), (1.85 if i % 3 else 1.6, .07))], .06, .02, .10, "A")


@book("ossuary_codex", "claw", "talon", ((22, 18, 18), (58, 48, 44), (96, 82, 72), (148, 132, 114)), BONE, RUBY, second=BONE, worked="bone", worked2="bone", glow=((20, 90, 60), (90, 220, 150), (230, 255, 236)), draw=curls(FLOURISH[4:]))
def ossuary(s):
    skull(s, (CX, CY + .35), 1.12)
    # Ribs that hold the cover shut
    for e in (-1, 1):
        for i, y in enumerate((7.9, 7.05)):
            s.tube(curve([(CX + .25 * e, y - .15), (CX + 1.6 * e, y + .42 - .1 * i), (CX + 2.75 * e, y - .05), (CX + 3.05 * e, y - .95)], 14, .16), [.20, .19, .16, .06], "B")
            s.tube(curve([(CX + .25 * e, 10 - y + .15), (CX + 1.6 * e, 10 - y - .42 + .1 * i), (CX + 2.75 * e, 10 - y + .05), (CX + 3.05 * e, 10 - y + .95)], 14, .16), [.20, .19, .16, .06], "B")
    for y in (8.15, 7.45, 2.55, 1.85):
        s.dome((CX, y), .34, .28, h=.34, m="B", rows=3, segs=10)


@book("sylvan_codex", "leaf", "petal", ((18, 26, 12), (44, 62, 26), (78, 104, 46), (134, 158, 84)), BARK, EMERALD, second=((18, 48, 14), (50, 112, 34), (100, 174, 64), (188, 230, 126)), worked="grain", worked2="grain", work=wood)
def sylvan(s):
    # A tree: roots, trunk, boughs, and its leaves round a stone
    for pts, r in ((((3.8, 1.2), (3.65, 2.8), (3.85, 4.2)), (.42, .30, .26)), (((3.7, 2.4), (2.6, 1.7), (1.7, 1.75)), (.24, .15, .05)), (((3.8, 2.3), (5.0, 1.5), (6.0, 1.65)), (.24, .15, .05)),
                   (((3.75, 3.8), (2.4, 4.6), (1.75, 6.2), (2.2, 7.6)), (.24, .18, .13, .06)), (((3.85, 3.8), (5.2, 4.6), (5.95, 6.2), (5.4, 7.6)), (.24, .18, .13, .06))):
        s.tube(curve(pts, 12, .14), r, "A")
    s.ring((CX, 5.75), 1.08, .18, .32)
    s.dome((CX, 5.75), .95, h=.60)
    for x, y, a, l in ((2.0, 7.7, 1.9, 1.0), (1.6, 6.2, 2.8, .9), (2.3, 4.8, 3.6, .8), (5.6, 7.7, 1.2, 1.0), (6.1, 6.2, .3, .9), (5.4, 4.8, -.5, .8), (3.0, 7.9, 1.8, .95), (4.7, 7.9, 1.3, .95), (CX, 7.6, 1.57, 1.15), (1.75, 1.8, 2.6, .7), (5.9, 1.7, .4, .7)):
        s.plate([V(x, y) + polar(1, a) * p + polar(1, a + math.pi / 2) * q for p, q in leaf(-.15, l, .27)], .22, .10, .05, "B")


@book("tide_codex", "wave", "petal", ((4, 26, 44), (12, 70, 98), (34, 122, 146), (118, 198, 206)), SILVER, PEARL, second=((10, 60, 74), (40, 140, 150), (110, 208, 206), (214, 250, 244)), work=waved, draw=curls([(1.9, 8.1, .9, 4.7, 1), (6.0, 2.0, .9, 1.6, 1), (5.9, 8.3, .55, 4.7, -1), (1.9, 1.9, .55, 1.6, -1)]))
def tide(s):
    # A shell open on its pearl
    for i in range(9):
        a = math.radians(18 + 18 * i)
        s.tube([(*(V(CX, 3.6) + polar(r, a)), .16 + .12 * math.sin(min(1, (r - .5) / 2.2) * math.pi)) for r in np.linspace(.45, 3.05 - .22 * abs(i - 4) / 2, 7)], [.10, .20, .27, .24], "B")
    s.plate(soft([V(CX, 3.6) + polar(r, math.radians(a)) for r, a in ((.55, 200), (.85, 235), (.85, 305), (.55, -20), (.6, 40), (.6, 140))], .2), .30, .14, .05, "A")
    s.dome((CX, 4.0), .62, h=.72, lift=.12)
    for e in (-1, 1):
        s.tube(spiral((CX + 2.0 * e, 2.6), .62, 1.3, math.pi / 2, e), [.13, .10, .05], "A")


@book("starfire_codex", "flame", "leafy", ((8, 10, 28), (22, 28, 70), (44, 56, 118), (98, 118, 186)), GOLD, AZURE, glow=((0, 60, 190), (60, 170, 255), (226, 250, 255)), lights=rays(16, 2.9, 3.5, 5, .2))
def starfire(s):
    s.about((CX, CY), 8, spike(.85, 2.85, .30), .34, .13)
    s.about((CX, CY), 8, spike(.85, 2.05, .26), .24, .10, phase=TAU / 16)
    s.ring((CX, CY), 1.05, .22, .46)
    s.dome((CX, CY), .86, h=.62, m="glow", shines=True)
    # Flames that lick its foot
    for x, h in ((2.0, 1.5), (3.2, 1.05), (4.5, 1.05), (5.7, 1.5)):
        s.plate(soft([(x - .32, .75), (x + .32, .75), (x + .30, .75 + h * .5), (x + .04, .75 + h), (x - .06, .75 + h), (x - .30, .75 + h * .45)], .16), .22, .11, 0, "glow", shines=True)


@book("lotus_codex", "scallop", "petal", ((52, 18, 40), (126, 52, 92), (190, 104, 146), (244, 188, 212)), GOLD, EMERALD, second=((120, 30, 74), (214, 96, 146), (250, 170, 200), (255, 236, 244)), second_is="metal", worked2="grain", draw=curls(FLOURISH[:4], 3))
def lotus(s):
    c = (CX, CY - .2)
    s.about(c, 10, leaf(.8, 2.7, .52, .55), .20, .16, 0, "B", TAU / 20)
    s.about(c, 8, leaf(.7, 2.1, .46, .55), .20, .15, .16, "B")
    s.about(c, 7, leaf(.5, 1.5, .38, .55), .20, .13, .32, "B", .2)
    s.ring(c, .58, .16, .62, segs=18)
    s.dome(c, .50, h=.78)


@book("codex_of_mending", "arch", "leafy", ((120, 104, 78), (190, 174, 142), (228, 216, 188), (252, 246, 228)), GOLD, EMERALD, second=((24, 66, 30), (66, 136, 62), (124, 194, 104), (206, 240, 176)), worked2="grain", glow=((20, 130, 70), (110, 240, 160), (236, 255, 240)))
def mending(s):
    s.ring((CX, CY + .2), 1.30, .22, .40)
    s.dome((CX, CY + .2), 1.10, h=.66)
    # Two boughs that close round it
    for e in (-1, 1):
        s.tube(curve([(CX, 2.1), (CX + 1.7 * e, 3.0), (CX + 2.35 * e, 5.2), (CX + 1.75 * e, 7.3)], 18, .10), [.11, .10, .05], "A")
        for i in range(7):
            t = i / 6
            x, y = CX + e * (1.15 + 1.25 * math.sin(math.pi * (.12 + .72 * t))), 2.55 + 4.6 * t
            for q in (1, -1):
                a = math.pi / 2 - e * (.75 * q + .15 - .5 * (t - .5))
                s.plate([V(x, y) + polar(1, a) * p + polar(1, a + math.pi / 2) * r for p, r in leaf(0, .82, .20)], .16, .08, .05, "B")
    s.plate(soft([(CX - .22, 7.35), (CX + .22, 7.35), (CX + .22, 7.75), (CX + .62, 7.75), (CX + .62, 8.15), (CX + .22, 8.15), (CX + .22, 8.55), (CX - .22, 8.55), (CX - .22, 8.15), (CX - .62, 8.15), (CX - .62, 7.75), (CX - .22, 7.75)], .06), .26, .09)


@book("violet_gale_codex", "wave", "wing", ((22, 12, 40), (62, 42, 104), (112, 88, 164), (184, 164, 222)), SILVER, VIOLET, glow=((80, 20, 190), (170, 110, 255), (240, 226, 255)), draw=curls(FLOURISH, 3))
def gale(s):
    for i in range(3):
        a = i * TAU / 3 + .5
        s.tube([(*(V(CX, CY) + polar(.75 + 2.0 * t, a + 2.3 * t)), .22 * (1 - t) + .10) for t in np.linspace(0, 1, 16)], [.30, .24, .15, .03], "A")
        s.tube([(*(V(CX, CY) + polar(.75 + 1.5 * t, a + .75 + 2.1 * t)), .16 * (1 - t) + .08) for t in np.linspace(0, 1, 14)], [.17, .14, .08, .02], "gem")
    s.ring((CX, CY), .92, .19, .50, segs=22)
    s.gem((CX, CY), .82, .74, 8, lift=.05)


@book("other_codex", "claw", "talon", ((4, 4, 10), (18, 18, 32), (42, 42, 66), (100, 100, 140)), ((26, 20, 44), (88, 74, 140), (150, 170, 214), (222, 250, 246)), ((30, 0, 60), (60, 90, 190), (90, 230, 210), (255, 230, 250)), glow=((60, 20, 140), (110, 220, 230), (255, 240, 255)), work=fleshy,
      worked="ice")
def other(s):
    s.dome((CX + .1, CY + .2), 1.15, h=.72, m="gem")
    s.dome((CX + .1, CY + .2), .32, .62, h=.20, m="hide", rows=3, segs=12, lift=.62)
    # What should have a shape and has not: arms that come up out of the cover and hold it
    for i in range(7):
        a, w = i * TAU / 7 + .3, 1 if i % 2 else -1
        p = [V(CX + .1, CY + .2) + polar(r, a + w * q) for r, q in ((1.05, .55), (1.75, .30), (2.35, .55), (2.75, 1.0), (2.35, 1.35), (2.05, 1.15))]
        s.tube(curve(p, 20, .15), [.13, .24, .20, .15, .09, .03], "A")
    for x, y, r in ((1.55, 7.9, .30), (6.0, 7.6, .24), (1.7, 2.2, .24), (5.9, 2.0, .32), (4.6, 8.5, .18), (2.9, 1.4, .17)):
        s.dome((x, y), r, r * .8, h=r, m="gem", rows=3, segs=12)
        s.dome((x, y), r * .22, r * .5, h=.06, m="hide", rows=2, segs=8, lift=r * .92)


@book("spirit_fists_codex", "shield", "stepped", ((4, 34, 30), (14, 84, 68), (40, 136, 106), (120, 204, 164)), SILVER, TEAL, glow=((0, 120, 110), (60, 236, 214), (226, 255, 250)), worked="hammered", draw=circles(2.9, 3.05, w=3))
def fists(s):
    # A fist in its gauntlet, seen from before
    s.plate(soft([(CX - 1.45, 3.4), (CX + 1.35, 3.4), (CX + 1.55, 4.6), (CX + 1.45, 5.4), (CX - 1.5, 5.4), (CX - 1.6, 4.6)], .3), .40, .2)
    for i in range(4):
        x = CX - 1.10 + i * .74
        s.plate(soft([(x - .34, 5.1), (x + .34, 5.1), (x + .32, 6.35 - .1 * abs(i - 1.5)), (x - .32, 6.35 - .1 * abs(i - 1.5))], .2), .62, .20)
        s.dome((x, 5.35), .25, h=.26, m="glow", rows=3, segs=10, lift=.52, shines=True)
    s.plate(soft([(CX - 1.75, 3.9), (CX - .2, 3.75), (CX + .35, 4.25), (CX - .1, 4.75), (CX - 1.6, 4.85)], .28), .74, .22)
    s.plate(soft([(CX - 1.2, 2.2), (CX + 1.1, 2.2), (CX + 1.4, 3.2), (CX - 1.5, 3.2)], .15), .30, .14)
    s.about((CX, 4.55), 9, spike(2.35, 3.0, .15), .16, .06, 0, "glow", shines=True)


@book("polluted_codex", "broken", "shard", ((10, 4, 6), (34, 12, 16), (62, 24, 28), (110, 56, 54)), IRON, RUBY, glow=((130, 0, 6), (255, 30, 34), (255, 196, 180)), work=cracked, lights=both(round_veins(9, 1.2, wide=2.6, long=22), veins([(.9, 9.2, -.9), (6.9, .9, 2.4), (6.8, 8.9, -2.4)], wide=2, long=14)), worked="hammered")
def polluted(s):
    s.dome((CX, CY), 1.0, 1.1, h=.64, m="glow", shines=True)
    # Clamps driven in to keep it shut
    for i in range(5):
        a = i * TAU / 5 + .3
        s.plate([V(CX, CY) + polar(1, a) * x + polar(1, a + math.pi / 2) * y for x, y in ((.45, -.12), (1.0, -.34), (1.9, -.40), (2.35, -.14), (2.35, .14), (1.9, .40), (1.0, .34), (.45, .12))], .50, .14)
        s.dome(V(CX, CY) + polar(1.85, a), .15, h=.14, m="A", rows=2, segs=8, lift=.50)
    s.strap(7.9, .5, "A", 5.2, None)
    s.strap(2.1, .5, "A", 5.2, None)


@book("plague_claws_codex", "claw", "talon", ((28, 4, 10), (74, 14, 24), (120, 36, 42), (178, 88, 80)), BRONZE, EMERALD, glow=((20, 110, 0), (130, 240, 40), (240, 255, 196)), work=scales)
def claws(s):
    # Three wounds across it, something green in them, and the claws that made them
    for i in range(3):
        x = CX - 1.35 + i * 1.35
        a, b = V(x - .55, 2.2 + .35 * abs(i - 1)), V(x + .55, 7.9 - .35 * abs(i - 1))
        d = unit(b - a)
        n = V(-d[1], d[0])
        m = (a + b) / 2
        s.plate([a, m - n * .24 - d * .6, m - n * .22 + d * .8, b, m + n * .22 + d * .8, m + n * .24 - d * .6], .12, .06, 0, "glow", shines=True)
        s.tube([(*(b + d * .1), .10), (*(b - d * .35), .62), (*(b - d * 1.15 + n * .05), .72), (*(b - d * 2.0), .34)], [.30, .28, .19, .02], "A")
        s.ring(b + d * .05, .30, .10, .30, segs=12)
    s.strap(5, .55, "B", 6.2)


@book("disaster_obsidian_codex", "crystal", "shard", ((6, 2, 12), (24, 10, 38), (52, 26, 76), (122, 82, 160)), ((8, 4, 14), (38, 22, 58), (92, 62, 128), (214, 184, 244)), ((40, 0, 44), (150, 10, 140), (246, 70, 220), (255, 206, 250)), glow=((120, 0, 110), (255, 60, 220), (255, 220, 252)),
      worked="ice", work=cracked, lights=round_veins(6, 1.7, wide=1.6, long=16))
def obsidian(s):
    # A burst of black glass about a stone
    for i, (l, w) in enumerate(((2.8, .42), (1.9, .36), (2.5, .44), (3.0, .40), (1.8, .34), (2.6, .42), (2.1, .36))):
        a = i * TAU / 7 + .15
        e, n = polar(1, a), polar(1, a + math.pi / 2)
        s.plate([V(CX, CY) + e * x + n * y for x, y in ((.5, -w * .6), (l * .62, -w), (l, -.05), (l * .9, .12), (l * .55, w * .8), (.5, w * .6))], .52 - .06 * (i % 3), .24)
    s.gem((CX, CY), .98, .98, 7, lift=.16, table=.40, turn=.2)
    s.gem((CX + .85, CY - .75), .42, .62, 6, lift=.18, table=.3)


@book("arithmancy_codex", "gothic", "stepped", ((8, 7, 8), (28, 24, 22), (54, 46, 38), (106, 92, 70)), GOLD, PEARL, draw=both(circles(2.6, 1.9, w=2), rays(24, 2.6, 2.85, 3)))
def arithmancy(s):
    s.ring((CX, CY), 2.25, .13, .26, segs=36)
    for i in range(2):
        p = [V(CX, CY) + polar(2.12, math.pi / 2 + i * math.pi + k * TAU / 3) for k in range(3)]
        for a, b in zip(p, p[1:] + p[:1]):
            s.tube([(*a, .20 + .05 * i), (*b, .20 + .05 * i)], .10, "A", 6)
    s.ring((CX, CY), .98, .12, .30, segs=24)
    s.dome((CX, CY), .62, h=.52)
    for i in range(6):
        s.dome(V(CX, CY) + polar(2.25, math.pi / 2 + i * TAU / 6), .22, h=.34, m="gem", rows=3, segs=10, lift=.08)


@book("chronomancy_codex", "gentle", "leafy", ((34, 18, 8), (84, 52, 24), (132, 90, 46), (190, 146, 88)), BRONZE, AZURE, second=GOLD, glow=((10, 90, 190), (90, 190, 255), (230, 248, 255)), draw=rays(60, 2.95, 3.1, 2))
def chronos(s):
    s.plate(gear((CX, CY), 2.7, 18, .18), .16, .06)
    s.ring((CX, CY), 2.18, .16, .34, "B", 34)
    # An hourglass, its sand still running
    for e in (1, -1):
        s.plate(soft([(CX - 1.0, CY + 1.55 * e), (CX + 1.0, CY + 1.55 * e), (CX + 1.0, CY + 1.25 * e), (CX - 1.0, CY + 1.25 * e)][::e], .08), .56, .10, 0, "B")
        s.dome((CX, CY + .68 * e), .68, .62, h=.56, m="gem", rows=4, segs=16, lift=.06)
        s.dome((CX, CY + (.36 if e > 0 else -.95)), .36, .26, h=.10, m="B", rows=2, segs=10, lift=.54)
    s.ring((CX, CY), .20, .10, .56, "B", 12)
    for e in (-1, 1):
        s.tube([(CX + .92 * e, CY - 1.3, .28), (CX + .80 * e, CY, .34), (CX + .92 * e, CY + 1.3, .28)], .09, "B")


@book("scriptomancy_codex", "arch", "leafy", ((132, 116, 86), (196, 182, 150), (232, 222, 196), (254, 250, 236)), GOLD, VIOLET, second=((40, 24, 92), (98, 74, 190), (166, 146, 240), (232, 224, 255)), worked2="grain", inlay=(128, 92, 180), draw=lambda d, at, k, rng: [d.line((*at(1.7, y), *at(1.7 + rng.uniform(2.2, 4.4), y)), fill=120, width=3) for y in np.arange(1.7, 8.9, .42)])
def scripts(s):
    s.ring((3.15, 3.3), .92, .20, .40, segs=22)
    s.dome((3.15, 3.3), .74, h=.52)
    # A quill across it, laid in its ink
    way = curve([(3.2, 3.4), (4.0, 5.0), (4.9, 6.6), (6.0, 8.6)], 22, .30)
    s.tube(way, [.09, .10, .08, .03], "A")
    for i in range(6, len(way) - 1):
        p, d = V(*way[i][:2]), unit(V(*way[i + 1][:2]) - V(*way[i][:2]))
        n, t = V(-d[1], d[0]), (i - 6) / (len(way) - 7)
        w = .92 * math.sin(math.pi * (.16 + .80 * t)) ** .7
        for e in (1, -1):
            q = [p, p + n * e * w * .55 + d * .18, p + n * e * w + d * .72, p + n * e * w * .42 + d * .62, p + d * .30]
            s.plate(q if e < 0 else q[::-1], .12, .04, .20 - .004 * i, "B")


@book("eclipse_codex", "claw", "talon", ((3, 3, 4), (12, 12, 15), (28, 29, 34), (74, 78, 90)), SILVER, NIGHT, glow=((90, 96, 110), (230, 236, 246), (255, 255, 255)), tooled=.35)
def eclipse(s):
    # A black sun, the light behind it, two eyes
    s.about((CX, CY), 18, spike(1.72, 2.35, .15), .12, .05, 0, "glow", shines=True)
    s.about((CX, CY), 6, spike(1.72, 3.05, .17), .14, .05, 0, "glow", phase=TAU / 12, shines=True)
    s.ring((CX, CY), 1.72, .17, .32, segs=36)
    s.dome((CX, CY), 1.60, h=.74, rows=5, segs=26)
    for e in (-1, 1):
        s.plate([(CX + .22 * e, CY + .02), (CX + .95 * e, CY + .42), (CX + .72 * e, CY + .02), (CX + .42 * e, CY - .12)][::-e], .10, .03, .60, "glow", shines=True)


@book("steam_codex", "cog", "stepped", ((30, 8, 14), (74, 24, 36), (118, 50, 58), (178, 100, 96)), GOLD, VIOLET, second=COPPER, glow=((80, 20, 170), (170, 100, 255), (240, 220, 255)), worked="curls", worked2="hammered")
def steam(s):
    s.plate(gear((CX, CY), 2.05, 14, .28), .30, .10)
    s.ring((CX, CY), 1.18, .20, .46)
    s.dome((CX, CY), 1.0, h=.68)
    s.plate(gear((5.85, 7.35), 1.02, 10, .2), .24, .08, 0, "B")
    s.dome((5.85, 7.35), .34, h=.34, m="A", rows=3, segs=12, lift=.12)
    s.plate(gear((1.95, 2.55), .92, 9, .2), .24, .08, 0, "B")
    s.dome((1.95, 2.55), .30, h=.34, m="A", rows=3, segs=12, lift=.12)
    s.tube(curve([(1.4, 5.2), (1.5, 7.2), (2.7, 8.6), (4.6, 8.7)], 16, .15), .14, "B")
    s.tube(curve([(6.4, 4.8), (6.3, 2.8), (5.1, 1.4), (3.2, 1.3)], 16, .15), .14, "B")


@book("magnet_codex", "shield", "clasped", ((26, 8, 14), (66, 18, 30), (108, 36, 48), (166, 84, 88)), SILVER, RUBY, second=((60, 4, 14), (160, 20, 36), (228, 62, 70), (255, 170, 160)), glow=((130, 0, 30), (255, 60, 84), (255, 210, 206)), worked="hammered", worked2="hammered",
      draw=lambda d, at, k, rng: [d.line([at(CX + e * r * math.sin(t) ** 3 * 1.5, CY + .4 - r * 1.25 * math.cos(t)) for t in np.linspace(.12, 3.02, 40)], fill=200, width=3) for r in (1.6, 2.1, 2.6, 3.1) for e in (-1, 1)])
def magnet(s):
    s.tube([(*(V(CX, 4.6) + polar(1.25, a)), .24) for a in np.linspace(math.pi, TAU, 15)], .46, "B", 9, flat=.8)
    for e in (-1, 1):
        s.tube([(CX + 1.25 * e, 4.6, .24), (CX + 1.25 * e, 5.75, .24)], .46, "B", 9, flat=.8)
        s.tube([(CX + 1.25 * e, 5.7, .24), (CX + 1.25 * e, 6.75, .24)], .48, "A", 9, flat=.8)
        s.ring((CX + 1.25 * e, 5.72), .0, .01, .0, segs=3)
    s.gem((CX, 6.7), .46, .56, 8)
    s.ring((CX, 6.7), .54, .11, .32, segs=16)


@book("nightmare_codex", "claw", "petal", ((8, 5, 18), (28, 20, 52), (56, 42, 96), (116, 98, 170)), SILVER, VIOLET, second=((16, 8, 30), (58, 38, 100), (104, 78, 160), (180, 160, 226)), second_is="hide", glow=((70, 30, 180), (176, 140, 255), (246, 236, 255)), work=fleshy, draw=curls(FLOURISH[4:], 3))
def nightmare(s):
    eye(s, (CX, CY + .15), 1.45, 1.05, lids="A")
    # Its lashes, and one more eye that sleeps
    for i in range(9):
        a = math.radians(22 + 17 * i)
        p = V(CX, CY + .15)
        s.tube([(*(p + polar(1, a) * V(2.05, 1.45)), .20), (*(p + polar(1, a + .06) * V(2.5, 2.05)), .26), (*(p + polar(1, a + .16) * V(2.75, 2.6)), .10)], [.10, .08, .015], "A", 5)
    s.tube(curve([(CX - 1.0, 2.35), (CX, 1.95), (CX + 1.0, 2.35)], 12, .10), [.04, .11, .04], "glow", shines=True)
    for i in range(5):
        x = CX - .8 + i * .4
        s.tube([(x, 2.06 + .18 * abs(i - 2) / 2, .10), (x + .08 * (i - 2), 1.62 + .18 * abs(i - 2) / 2, .08)], [.05, .012], "A", 5)
    bookmark(s, 3.4, "B", -1)


@book("terra_codex", "broken", "shard", ((34, 24, 18), (84, 62, 44), (130, 100, 72), (188, 156, 116)), STONE, TEAL, second=((60, 30, 8), (160, 96, 30), (226, 158, 62), (255, 226, 150)), worked="stone", worked2="hammered", work=rocky, tooled=.3)
def terra(s):
    # A stone broken open on its crystals
    s.plate([(CX - 2.0, 4.2), (CX - 1.3, 3.0), (CX + .4, 2.6), (CX + 1.7, 3.3), (CX + 2.1, 4.9), (CX + 1.5, 6.6), (CX + .2, 7.3), (CX - 1.3, 6.8), (CX - 2.1, 5.7)], .44, .30)
    s.plate([(CX - 1.2, 4.4), (CX - .5, 3.6), (CX + .7, 3.6), (CX + 1.35, 4.8), (CX + .8, 6.0), (CX - .3, 6.4), (CX - 1.25, 5.7)], .10, .08, .42, "B")
    for x, y, r, h, t in ((0, .05, .56, 1.05, .1), (.66, -.45, .36, .7, .5), (-.62, -.30, .38, .75, .9), (.42, .72, .36, .72, .3), (-.52, .66, .34, .62, .7), (.05, -.78, .30, .52, .2)):
        s.gem((CX + x, CY + y), r, h, 6, lift=.44, table=.30, turn=t)


@book("alphard_codex", "claw", "talon", ((30, 8, 12), (78, 24, 30), (124, 50, 52), (178, 100, 92)), BONE, RUBY, second=((14, 30, 22), (46, 84, 58), (92, 138, 92), (170, 206, 142)), second_is="metal", worked="bone", worked2="hammered", glow=((130, 0, 10), (255, 50, 50), (255, 206, 180)), work=scales)
def alphard(s):
    s.ring((CX, CY), .92, .20, .46, segs=22)
    s.dome((CX, CY), .78, h=.62)
    # Three necks of one hydra, wound about the stone
    for i in range(3):
        a = i * TAU / 3 + math.pi / 2
        way = [(*(V(CX, CY) + polar(1.15 + 1.55 * t + .16 * math.sin(t * 9), a - 1.9 + 2.5 * t)), .22 + .12 * math.sin(t * math.pi)) for t in np.linspace(0, 1, 22)]
        s.tube(way, [.12, .25, .29, .25, .20], "B", 8)
        p, d = V(*way[-1][:2]), unit(V(*way[-1][:2]) - V(*way[-3][:2]))
        n = V(-d[1], d[0])
        s.plate(soft([p - d * .25 - n * .26, p + d * .25 - n * .36, p + d * .92 - n * .10, p + d * .92 + n * .10, p + d * .25 + n * .36, p - d * .25 + n * .26][::1], .14), .46, .16, .02, "B")
        for e in (-1, 1):
            s.dome(p + d * .28 + n * .19 * e, .09, h=.08, m="glow", rows=2, segs=8, lift=.42, shines=True)
            s.tube([(*(p - d * .05 + n * .22 * e), .36), (*(p - d * .55 + n * .42 * e), .40)], [.09, .015], "A", 5)


@book("eight_rings_codex", "shell", "petal", ((40, 6, 8), (100, 18, 20), (156, 44, 38), (212, 104, 82)), GOLD, RUBY, worked="hammered", draw=circles(3.2, w=3))
def rings(s):
    for i in range(8):
        s.ring(V(CX, CY) + polar(1.62, i * TAU / 8 + TAU / 16), .92, .13, .26 + .05 * (i % 2), segs=24, lift=.05 * (i % 2))
    s.ring((CX, CY), .62, .14, .50, segs=18)
    s.gem((CX, CY), .54, .66, 8)


@book("trappers_codex", "cog", "clasped", ((20, 14, 12), (54, 38, 30), (90, 66, 50), (142, 110, 82)), BRONZE, EMERALD, second=IRON, worked="hammered", worked2="hammered", glow=((40, 110, 0), (150, 230, 40), (240, 255, 190)))
def trapper(s):
    # Jaws, wide open, set
    s.ring((CX, CY), 2.15, .24, .36, "B", 34)
    for i in range(16):
        a = i * TAU / 16 + TAU / 32
        s.plate([V(CX, CY) + polar(1, a) * x + polar(1, a + math.pi / 2) * y for x, y in ((2.05, .24), (1.38, .02), (1.38, -.02), (2.05, -.24))][::-1], .34, .09, .06, "B")
    for e in (-1, 1):
        s.dome((CX + 2.25 * e, CY), .36, h=.46, m="A", rows=3, segs=12)
        s.tube([(CX + .7 * e, CY, .14), (CX + 2.0 * e, CY, .14)], .15, "A")
    s.ring((CX, CY), .78, .16, .34, segs=20)
    s.dome((CX, CY), .66, h=.46)
    for y in (1.6, 8.4):
        s.strap(y, .56, "B", 5.8, "A")


@book("winds_codex", "scallop", "wing", ((52, 74, 96), (112, 146, 172), (170, 202, 220), (232, 246, 252)), SILVER, AZURE, second=((120, 140, 160), (190, 208, 224), (232, 242, 250), (255, 255, 255)), worked2="grain", draw=curls(FLOURISH, 3), inlay=(248, 252, 255))
def winds(s):
    # Two wings about a stone of sky
    for e in (-1, 1):
        for row, (n, l0, l1, up) in enumerate(((6, 2.5, 1.5, 0), (5, 1.75, 1.05, .14), (4, 1.05, .7, .28))):
            for i in range(n):
                t = i / (n - 1)
                a = math.pi / 2 - e * (.32 + 1.75 * t)
                p = V(CX + .62 * e, CY - .55 + .35 * row)
                s.plate([p + polar(1, a) * x + polar(1, a + math.pi / 2) * y for x, y in leaf(.2, l0 + (l1 - l0) * t, .25, .7)], .14, .08, up + .02 * (n - i), "B")
    s.ring((CX, CY - .1), .92, .20, .62, segs=22)
    s.gem((CX, CY - .1), .82, .86, 8, lift=.08)


@book("boreal_codex", "crystal", "shard", ((6, 22, 44), (20, 62, 96), (52, 116, 146), (136, 204, 214)), ((60, 92, 124), (142, 186, 212), (204, 234, 246), (255, 255, 255)), TEAL, glow=((0, 120, 120), (70, 240, 190), (230, 255, 244)), worked="ice", lights=lambda d, at, k, rng: [d.line([at(1.2 + t * 5.6, 8.2 - q * .32 + .42 * math.sin(t * 5 + q * .7)) for t in np.linspace(0, 1, 30)], fill=int(170 - 34 * q), width=5) for q in range(4)])
def boreal(s):
    # A flake of ice, each arm with its branches
    c = V(CX, CY - .2)
    for i in range(6):
        a = i * TAU / 6 + math.pi / 2
        e, n = polar(1, a), polar(1, a + math.pi / 2)
        s.plate([c + e * x + n * y for x, y in ((.4, -.17), (2.2, -.15), (2.75, 0), (2.2, .15), (.4, .17))], .30, .10)
        for x, l in ((1.05, .62), (1.65, .82), (2.15, .42)):
            for q in (1, -1):
                b = polar(1, a + q * 1.05)
                w = V(-b[1], b[0])
                p = c + e * x
                poly = [p - w * .11, p + b * l * .7 - w * .11, p + b * l, p + b * l * .7 + w * .11, p + w * .11]
                s.plate(poly, .22, .07)
    s.gem(c, .72, .74, 6, turn=math.pi / 6)


# ================================================================ made

DYES = ((214, 34, 46), (240, 150, 26), (62, 186, 74), (34, 150, 226), (124, 64, 216), (238, 96, 170))


def make(name):
    """The book, and its texture."""
    outline, corners, spec, dress = BOOKS[name]
    seed = 1000 + 37 * sorted(BOOKS).index(name)
    s = Tome(dense(rounded(OUTLINES[outline])), seed)
    for i in range(6):
        f.CELL["d%d" % i] = (f.DYES[0] + 14 * (i % 3), f.DYES[1] + 14 * (i // 3))
    whole = s.cap
    s.cap = lambda cell, n: (f.CELL[cell][0] + 7 + n[0] * 5.6, f.CELL[cell][1] + 7 - n[1] * 5.6) if cell[0] == "d" and cell[1:].isdigit() else whole(cell, n)
    s.body()
    half = soft(CORNERS[corners][1:-1], .20)
    half = [V(*CORNERS[corners][0])] + [V(*p) for p in half] + [V(*CORNERS[corners][-1])]
    for x, y, dx, dy, size in corners_of(s):
        s.corner(half, ((x, y, dx, dy),), .32, .15, "A", size)
        if corners in ("clasped", "stepped"):
            for q in (1, -1):
                s.k = q
                s.dome((x + .55 * dx * size, y + .12 * dy * size), .13, h=.13, m="A", rows=2, segs=8, lift=.30)
            s.k = 1
    dress(s)
    # Its back: a smaller mark of the same metal
    s.back(lambda: (s.ring((CX, CY), 1.15, .15, .22, segs=22), s.gem((CX, CY), .62, .36, 8), s.about((CX, CY), 4, leaf(1.25, 2.1, .24), .18, .09)))
    tex = f.paint(s, spec)
    px = np.asarray(tex).copy()
    for i, c in enumerate(DYES):
        x, y = f.CELL["d%d" % i]
        ball = f.ball(tuple(tuple(int(q * k + a) for q in c) for k, a in ((.22, 0), (.62, 0), (1.0, 8), (.5, 128))), "gem")
        px[y:y + 14, x:x + 14, :3] = np.asarray(f.Image.fromarray(ball.astype(np.uint8)).resize((14, 14), f.Image.BOX))
    return s, f.Image.fromarray(px, "RGBA")


def forge(name):
    """Writes the book's model, texture and icon."""
    s, tex = make(name)
    f.write(s, name, tex)
    g.save(f.icon(s, tex), f"textures/item/{name}.png")


def main(names=()):
    from multiprocessing import Pool
    with Pool(min(4, os.cpu_count() or 1)) as pool:
        pool.map(forge, names or sorted(BOOKS), chunksize=1)


if __name__ == "__main__":
    main(sys.argv[1:])
