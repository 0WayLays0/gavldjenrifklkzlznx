#!/usr/bin/env python3
"""Every spellbook of the mod (made in tome_forge.py). All of them are plain books: the same upright shape, a hide, four corners of metal, one emblem in the middle that says
what school it is of. Original designs. gen_assets.book_models(name) calls forge(name); run this file alone to make them all again.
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


#: The cover of them all, and half of a corner piece (the other half is its image).
COVER = [(.45, .30, .15), (7.25, .30, .42), (7.25, 9.70, .42), (.45, 9.70, .15)]
CORNER = [(-.08, -.08), (1.40, -.08), (1.18, .34), (.58, .58)]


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


def stone(s, r=1.05, m="gem", metal="A", cut=0, h=.55):
    """A stone in a plain ring: polished, or cut in {cut} sides."""
    s.ring((CX, CY), r + .22, .22, .38, metal)
    s.gem((CX, CY), r, h, cut, m) if cut else s.dome((CX, CY), r, h=h, m=m)


# ---------------------------------------------------------------- how hides are worked (all of it faint)

def _tone(fn):
    def work(w, h, seed):
        ys, xs = np.mgrid[0:h, 0:w]
        return fn(xs / f.PX - .2, 10 - ys / f.PX, lambda n, k=0, o=4: f.fbm(w, h, n, seed + 40 + k, o))
    return work


scales = _tone(lambda x, y, n: .16 * (np.hypot(((x * 1.6 + (np.floor(y * 2.2) % 2) * .5) % 1) - .5, ((y * 2.2) % 1) - .15) - .55))
wood = _tone(lambda x, y, n: .07 * np.sin((x + .9 * n(3)) * 15) + .10 * (n(18, 1, 2) - .5))
rocky = _tone(lambda x, y, n: .45 * (n(7, 4) - .5) - .30 * (np.abs(n(3, 5, 3) - .5) < .012))
bricks = _tone(lambda x, y, n: -.18 * ((((y * 1.15) % 1) < .10) | (((x * .62 + (np.floor(y * 1.15) % 2) * .5) % 1) < .06)) + .2 * (n(8, 6) - .5))
quilted = _tone(lambda x, y, n: .12 * np.abs(np.sin((x + y) * 2.1)) * np.abs(np.sin((x - y) * 2.1)) - .08)
waved = _tone(lambda x, y, n: .08 * np.sin(y * 5 + 1.6 * np.sin(x * 1.5 + 2 * n(3))))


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


def book(name, hide, metal, gem, **spec):
    def keep(make):
        BOOKS[name] = (dict(spec, hide=hide, metal=metal, gem=gem), make)
        return make
    return keep


# ================================================================ the books

@book("golden_grimoire", ((34, 8, 12), (84, 20, 26), (134, 42, 40), (186, 88, 66)), GOLD, AMBER)
def golden(s):
    s.about((CX, CY), 12, leaf(1.0, 2.3, .28), .22)
    stone(s, .85)


@book("detonation_codex", ((14, 10, 10), (40, 30, 28), (72, 54, 48), (118, 88, 74)), IRON, AMBER, glow=((160, 30, 0), (255, 110, 10), (255, 214, 120)), worked="hammered")
def detonation(s):
    s.about((CX, CY), 8, spike(1.0, 2.2, .26), .26, .10)
    s.ring((CX, CY), 1.07, .22, .40)
    s.dome((CX, CY), .88, h=.55, m="glow", shines=True)


@book("living_grimoire", ((26, 12, 28), (70, 34, 66), (116, 66, 100), (172, 118, 142)), OLD_GOLD, AMBER)
def living(s):
    eye(s, (CX, CY), 1.25, 1.0)


@book("elder_rune_codex", ((20, 24, 32), (52, 60, 74), (88, 98, 114), (140, 150, 162)), STONE, AZURE, glow=((10, 60, 160), (60, 160, 255), (214, 244, 255)), work=rocky, worked="stone")
def elder(s):
    s.plate([V(CX, CY) + polar(1.75, TAU * i / 8 + TAU / 16) for i in range(8)], .28, .18)
    for p in ([(3.85, 6.1), (3.85, 3.9)], [(3.85, 6.0), (4.70, 5.3)], [(4.70, 5.3), (3.85, 4.7)]):
        s.tube([(x, y, .30) for x, y in p], .09, "glow", 6, shines=True)


@book("six_inks_codex", ((96, 82, 60), (168, 150, 116), (212, 196, 160), (244, 234, 206)), OLD_GOLD, RUBY, inlay=(120, 78, 34))
def inks(s):
    s.ring((CX, CY), 1.62, .10, .20, segs=30)
    for i in range(6):
        c = V(CX, CY) + polar(1.62, i * TAU / 6 + math.pi / 2)
        s.ring(c, .46, .12, .32, segs=16)
        s.dome(c, .38, h=.36, m="d%d" % i, rows=3, segs=14, lift=.06)


@book("soul_ledger", ((8, 26, 30), (20, 62, 66), (44, 104, 104), (104, 164, 154)), OLD_GOLD, TEAL, glow=((0, 90, 90), (40, 220, 200), (214, 255, 246)))
def ledger(s):
    s.ring((CX, CY), 1.70, .20, .34, segs=32)
    s.plate([V(CX, CY) + polar(1.55, TAU * i / 24) for i in range(24)], .16, .10)
    s.plate(soft([(CX - .50, 4.35), (CX, 4.05), (CX + .50, 4.35), (CX + .56, 5.0), (CX + .06, 6.1), (CX - .06, 6.1), (CX - .56, 5.0)], .24), .26, .12, .12, "glow", shines=True)


@book("rusted_codex", ((26, 34, 30), (58, 78, 68), (96, 122, 106), (150, 176, 154)), COPPER, TEAL, worked="patina")
def rusted(s):
    s.plate(gear((CX, CY), 1.95, 10), .28, .10)
    stone(s, .85)


@book("rampart_codex", ((40, 36, 34), (92, 84, 78), (136, 126, 116), (188, 178, 164)), IRON, AMBER, second=STONE, work=bricks, worked="hammered", worked2="stone")
def rampart(s):
    s.plate(soft([(CX - 1.6, 6.8), (CX + 1.6, 6.8), (CX + 1.5, 4.6), (CX, 2.8), (CX - 1.5, 4.6)], .3), .26, .16)
    s.plate([(CX - .80, 4.2), (CX + .80, 4.2), (CX + .80, 6.1), (CX + .42, 6.1), (CX + .42, 5.75), (CX + .20, 5.75), (CX + .20, 6.1), (CX - .20, 6.1), (CX - .20, 5.75), (CX - .42, 5.75), (CX - .42, 6.1), (CX - .80, 6.1)], .24, .06, .22, "B")


@book("jewellers_codex", ((8, 10, 44), (22, 30, 98), (48, 66, 154), (110, 134, 214)), GOLD, AZURE, work=quilted)
def jeweller(s):
    stone(s, 1.10, cut=10, h=.70)
    for i in range(6):
        c = V(CX, CY) + polar(2.05, i * TAU / 6 + math.pi / 2)
        s.ring(c, .29, .09, .22, segs=12)
        s.gem(c, .25, .26, 6, "d%d" % i, .04)


@book("codex_out_of_time", ((8, 8, 26), (22, 24, 62), (46, 50, 104), (104, 108, 166)), OLD_GOLD, AMBER, gem2=((3, 5, 20), (12, 16, 48), (30, 36, 84), (92, 102, 164)))
def cosmos(s):
    # The face of its clock (its hands are light: see CodexOutOfTimeRenderer)
    s.ring((CX, CY), 2.55, .20, .26, segs=36)
    s.plate([V(CX, CY) + polar(2.38, TAU * i / 30) for i in range(30)], .12, .08, top="gem2")
    s.about((CX, CY), 12, ((1.85, -.07), (2.18, -.07), (2.18, .07), (1.85, .07)), .06, .02, .10)


@book("ossuary_codex", ((22, 18, 18), (58, 48, 44), (96, 82, 72), (148, 132, 114)), BONE, RUBY, second=BONE, worked="bone", worked2="bone")
def ossuary(s):
    skull(s, (CX, CY + .25), 1.15, lit=False)


@book("sylvan_codex", ((18, 26, 12), (44, 62, 26), (78, 104, 46), (134, 158, 84)), BARK, EMERALD, second=((18, 48, 14), (50, 112, 34), (100, 174, 64), (188, 230, 126)), worked="grain", worked2="grain", work=wood)
def sylvan(s):
    s.about((CX, CY), 6, leaf(.95, 2.2, .42), .20, .10, 0, "B", TAU / 12)
    stone(s, .85)


@book("tide_codex", ((4, 26, 44), (12, 70, 98), (34, 122, 146), (118, 198, 206)), SILVER, PEARL, work=waved)
def tide(s):
    stone(s, 1.10)


@book("starfire_codex", ((8, 10, 28), (22, 28, 70), (44, 56, 118), (98, 118, 186)), GOLD, AZURE, glow=((0, 60, 190), (60, 170, 255), (226, 250, 255)))
def starfire(s):
    s.about((CX, CY), 4, spike(.80, 2.5, .34), .30, .12, phase=math.pi / 2)
    s.about((CX, CY), 4, spike(.80, 1.75, .30), .22, .10, phase=math.pi / 4)
    s.ring((CX, CY), .92, .20, .42)
    s.dome((CX, CY), .75, h=.55, m="glow", shines=True)


@book("lotus_codex", ((52, 18, 40), (126, 52, 92), (190, 104, 146), (244, 188, 212)), GOLD, EMERALD, second=((120, 30, 74), (214, 96, 146), (250, 170, 200), (255, 236, 244)), worked2="grain")
def lotus(s):
    s.about((CX, CY), 8, leaf(.6, 2.15, .52, .55), .20, .14, 0, "B")
    s.about((CX, CY), 8, leaf(.5, 1.45, .38, .55), .18, .12, .16, "B", TAU / 16)
    s.ring((CX, CY), .55, .15, .44, segs=18)
    s.dome((CX, CY), .46, h=.56)


@book("codex_of_mending", ((120, 104, 78), (190, 174, 142), (228, 216, 188), (252, 246, 228)), GOLD, EMERALD)
def mending(s):
    w, l = .42, 1.75
    s.plate(soft([(CX - w, CY + l), (CX - w, CY + w), (CX - l, CY + w), (CX - l, CY - w), (CX - w, CY - w), (CX - w, CY - l), (CX + w, CY - l), (CX + w, CY - w), (CX + l, CY - w), (CX + l, CY + w), (CX + w, CY + w), (CX + w, CY + l)], .10), .26, .12)
    s.ring((CX, CY), .80, .17, .46, segs=22)
    s.dome((CX, CY), .66, h=.62)


@book("violet_gale_codex", ((22, 12, 40), (62, 42, 104), (112, 88, 164), (184, 164, 222)), SILVER, VIOLET)
def gale(s):
    for i in range(3):
        a = i * TAU / 3 + .5
        s.tube([(*(V(CX, CY) + polar(.75 + 1.45 * t, a + 1.9 * t)), .18 * (1 - t) + .10) for t in np.linspace(0, 1, 14)], [.24, .20, .13, .03], "A")
    s.ring((CX, CY), .80, .17, .42, segs=22)
    s.gem((CX, CY), .70, .60, 8, lift=.05)


@book("other_codex", ((4, 4, 10), (18, 18, 32), (42, 42, 66), (100, 100, 140)), SILVER, ((30, 0, 60), (60, 90, 190), (90, 230, 210), (255, 230, 250)))
def other(s):
    stone(s, 1.10)
    s.dome((CX, CY), .16, .72, h=.16, m="hide", rows=3, segs=12, lift=.46)


@book("spirit_fists_codex", ((4, 34, 30), (14, 84, 68), (40, 136, 106), (120, 204, 164)), SILVER, TEAL)
def fists(s):
    stone(s, 1.10, cut=8, h=.68)


@book("polluted_codex", ((10, 4, 6), (34, 12, 16), (62, 24, 28), (110, 56, 54)), IRON, RUBY, glow=((130, 0, 6), (255, 30, 34), (255, 196, 180)), worked="hammered")
def polluted(s):
    s.ring((CX, CY), 1.32, .24, .40)
    s.dome((CX, CY), 1.12, h=.55, m="glow", shines=True)


@book("plague_claws_codex", ((28, 4, 10), (74, 14, 24), (120, 36, 42), (178, 88, 80)), BRONZE, EMERALD, glow=((20, 110, 0), (130, 240, 40), (240, 255, 196)), work=scales)
def claws(s):
    for i in range(3):
        a, b = V(CX - 1.5 + i * 1.05, 3.3), V(CX - .6 + i * 1.05, 6.7)
        d = unit(b - a)
        n, m = V(-d[1], d[0]), (a + b) / 2
        s.plate([a, m - n * .22, b, m + n * .22], .14, .05, 0, "glow", shines=True)


@book("disaster_obsidian_codex", ((6, 2, 12), (24, 10, 38), (52, 26, 76), (122, 82, 160)), ((8, 4, 14), (38, 22, 58), (92, 62, 128), (214, 184, 244)), ((40, 0, 44), (150, 10, 140), (246, 70, 220), (255, 206, 250)), worked="ice")
def obsidian(s):
    stone(s, 1.10, cut=7, h=.80)


@book("arithmancy_codex", ((8, 7, 8), (28, 24, 22), (54, 46, 38), (106, 92, 70)), GOLD, PEARL)
def arithmancy(s):
    s.ring((CX, CY), 1.95, .12, .24, segs=36)
    for i in range(2):
        p = [V(CX, CY) + polar(1.85, math.pi / 2 + i * math.pi + k * TAU / 3) for k in range(3)]
        for a, b in zip(p, p[1:] + p[:1]):
            s.tube([(*a, .16 + .04 * i), (*b, .16 + .04 * i)], .09, "A", 6)
    s.dome((CX, CY), .52, h=.42)


@book("chronomancy_codex", ((34, 18, 8), (84, 52, 24), (132, 90, 46), (190, 146, 88)), BRONZE, AZURE, second=GOLD)
def chronos(s):
    s.ring((CX, CY), 1.95, .16, .28, segs=34)
    for e in (1, -1):
        s.plate(soft([(CX - .85, CY + 1.30 * e), (CX + .85, CY + 1.30 * e), (CX + .85, CY + 1.05 * e), (CX - .85, CY + 1.05 * e)][::e], .06), .40, .08, 0, "B")
        s.dome((CX, CY + .54 * e), .56, .50, h=.42, rows=4, segs=16)


@book("scriptomancy_codex", ((132, 116, 86), (196, 182, 150), (232, 222, 196), (254, 250, 236)), GOLD, VIOLET, second=((40, 24, 92), (98, 74, 190), (166, 146, 240), (232, 224, 255)), worked2="grain", inlay=(128, 92, 180))
def scripts(s):
    # A quill
    a, d = V(CX - 1.0, 3.0), unit(V(2.0, 4.2))
    n = V(-d[1], d[0])
    s.plate([a + d * x + n * y for x, y in soft([(1.2, -.10), (2.2, -.60), (4.2, -.36), (4.75, 0), (4.2, .36), (2.2, .60), (1.2, .10)], .35)], .20, .10, 0, "B")
    s.tube([(*(a + d * x), z) for x, z in ((0, .10), (1.2, .18), (3.0, .26), (4.6, .22))], [.05, .09, .08, .03], "A")


@book("eclipse_codex", ((3, 3, 4), (12, 12, 15), (28, 29, 34), (74, 78, 90)), SILVER, NIGHT, glow=((90, 96, 110), (230, 236, 246), (255, 255, 255)), tooled=.35)
def eclipse(s):
    # A black sun, two eyes
    s.ring((CX, CY), 1.62, .17, .32, segs=36)
    s.dome((CX, CY), 1.50, h=.60, rows=5, segs=26)
    for e in (-1, 1):
        s.plate([(CX + .22 * e, CY + .02), (CX + .90 * e, CY + .38), (CX + .68 * e, CY + .02), (CX + .42 * e, CY - .10)][::-e], .10, .03, .48, "glow", shines=True)


@book("steam_codex", ((30, 8, 14), (74, 24, 36), (118, 50, 58), (178, 100, 96)), GOLD, VIOLET)
def steam(s):
    s.plate(gear((CX, CY), 1.95, 12, .28), .28, .10)
    stone(s, .85)


@book("magnet_codex", ((26, 8, 14), (66, 18, 30), (108, 36, 48), (166, 84, 88)), SILVER, RUBY, second=((60, 4, 14), (160, 20, 36), (228, 62, 70), (255, 170, 160)), worked="hammered")
def magnet(s):
    way = [(CX - 1.05, 5.6)] + [tuple(V(CX, 4.6) + polar(1.05, a)) for a in np.linspace(math.pi, TAU, 15)] + [(CX + 1.05, 5.6)]
    s.tube([(x, y, .20) for x, y in way], .38, "B", 9, flat=.8)
    for e in (-1, 1):
        s.tube([(CX + 1.05 * e, 5.55, .20), (CX + 1.05 * e, 6.45, .20)], .40, "A", 9, flat=.8)


@book("nightmare_codex", ((8, 5, 18), (28, 20, 52), (56, 42, 96), (116, 98, 170)), SILVER, VIOLET)
def nightmare(s):
    eye(s, (CX, CY), 1.30, .95)


@book("rift_codex", ((14, 10, 34), (42, 28, 84), (78, 56, 140), (142, 118, 206)), SILVER, VIOLET, glow=((130, 30, 190), (232, 120, 255), (255, 232, 255)))
def rift(s):
    # A gate between two halves of a bolt
    s.ring((CX, CY), 1.42, .20, .34, segs=30)
    s.dome((CX, CY), 1.24, h=.30)
    for e in (-1, 1):
        s.plate([(CX + .62 * e, CY + 2.35 * e), (CX - .20 * e, CY - .28 * e), (CX + .16 * e, CY + .10 * e)], .12, .03, .44, "glow", shines=True)


@book("frost_codex", ((22, 48, 80), (72, 118, 160), (142, 188, 220), (222, 242, 252)), SILVER, AZURE, glow=((10, 90, 170), (90, 214, 255), (240, 255, 255)))
def frost(s):
    # A snowflake of six arms, alight, over a hexagon of silver
    s.plate([V(CX, CY) + polar(1.75, TAU * i / 6) for i in range(6)], .24, .16)
    for i in range(6):
        u, v = polar(1, TAU * i / 6 + TAU / 12), polar(1, TAU * i / 6 + TAU / 12 + TAU / 4)
        at = lambda r, o: tuple(V(CX, CY) + u * r + v * o)
        s.plate([at(.18, -.09), at(2.05, -.05), at(2.05, .05), at(.18, .09)], .12, .03, .30, "glow", shines=True)
        for e in (-1, 1):
            s.plate([at(1.05, 0), at(1.55, .46 * e), at(1.66, .36 * e), at(1.24, 0)], .12, .03, .30, "glow", shines=True)
    s.gem((CX, CY), .50, .50, 6, lift=.30)


@book("vigil_codex", ((12, 12, 20), (34, 34, 50), (60, 60, 82), (108, 110, 140)), IRON, AZURE, second=((58, 50, 38), (132, 120, 94), (200, 190, 160), (240, 234, 212)),
      glow=((20, 60, 180), (110, 170, 255), (232, 242, 255)))
def vigil(s):
    # A lantern under an arch
    s.ring((CX, CY + .15), 1.62, .20, .30, segs=28)
    s.plate([(CX - .62, CY - 1.05), (CX + .62, CY - 1.05), (CX + .62, CY + .85), (CX - .62, CY + .85)], .30, .10)
    s.plate([(CX - .40, CY - .78), (CX + .40, CY - .78), (CX + .40, CY + .58), (CX - .40, CY + .58)], .14, .03, .30, "glow", shines=True)
    for y in (-1.22, 1.02):
        s.plate([(CX - .80, CY + y - .14), (CX + .80, CY + y - .14), (CX + .80, CY + y + .14), (CX - .80, CY + y + .14)], .42, .08, 0, "B")


@book("terra_codex", ((34, 24, 18), (84, 62, 44), (130, 100, 72), (188, 156, 116)), STONE, TEAL, worked="stone", work=rocky)
def terra(s):
    s.plate([V(CX, CY) + polar(1.80, TAU * i / 6) for i in range(6)], .30, .20)
    s.gem((CX, CY), 1.05, .60, 6, lift=.28)


@book("alphard_codex", ((30, 8, 12), (78, 24, 30), (124, 50, 52), (178, 100, 92)), BONE, RUBY, second=((14, 30, 22), (46, 84, 58), (92, 138, 92), (170, 206, 142)), worked="bone", work=scales)
def alphard(s):
    # A serpent about its stone
    way = [(*(V(CX, CY) + polar(1.62, a)), .20) for a in np.linspace(math.pi * .62, math.pi * 2.42, 30)]
    s.tube(way, [.06, .20, .26, .26, .24], "B", 8)
    p, d = V(*way[-1][:2]), unit(V(*way[-1][:2]) - V(*way[-3][:2]))
    n = V(-d[1], d[0])
    s.plate(soft([p - d * .2 - n * .24, p + d * .2 - n * .34, p + d * .8 - n * .10, p + d * .8 + n * .10, p + d * .2 + n * .34, p - d * .2 + n * .24], .14), .42, .14, 0, "B")
    s.ring((CX, CY), .90, .16, .34, segs=22)
    s.dome((CX, CY), .76, h=.50)


@book("eight_rings_codex", ((40, 6, 8), (100, 18, 20), (156, 44, 38), (212, 104, 82)), GOLD, RUBY)
def rings(s):
    for i in range(8):
        s.ring(V(CX, CY) + polar(1.28, i * TAU / 8 + TAU / 16), .74, .11, .22 + .05 * (i % 2), segs=22, lift=.04 * (i % 2))
    s.gem((CX, CY), .46, .50, 8)


@book("trappers_codex", ((20, 14, 12), (54, 38, 30), (90, 66, 50), (142, 110, 82)), BRONZE, EMERALD, second=IRON, worked="hammered", worked2="hammered")
def trapper(s):
    # Jaws, set
    s.ring((CX, CY), 1.80, .20, .32, "B", 34)
    s.about((CX, CY), 12, ((1.72, -.26), (1.72, .26), (1.18, .02), (1.18, -.02)), .28, .08, .04, "B")
    s.ring((CX, CY), .70, .15, .32, segs=20)
    s.dome((CX, CY), .58, h=.42)


@book("winds_codex", ((52, 74, 96), (112, 146, 172), (170, 202, 220), (232, 246, 252)), SILVER, AZURE, second=((120, 140, 160), (190, 208, 224), (232, 242, 250), (255, 255, 255)), worked2="grain", inlay=(248, 252, 255))
def winds(s):
    for e in (-1, 1):
        for i in range(4):
            a, p = math.pi / 2 - e * (.75 + .42 * i), V(CX + .55 * e, CY - .25)
            s.plate([p + polar(1, a) * x + polar(1, a + math.pi / 2) * y for x, y in leaf(.2, 1.95 - .25 * i, .26, .7)], .16, .08, .03 * (4 - i), "B")
    s.ring((CX, CY), .80, .17, .46, segs=22)
    s.gem((CX, CY), .70, .64, 8, lift=.05)


@book("boreal_codex", ((6, 22, 44), (20, 62, 96), (52, 116, 146), (136, 204, 214)), ((60, 92, 124), (142, 186, 212), (204, 234, 246), (255, 255, 255)), TEAL, worked="ice")
def boreal(s):
    c = V(CX, CY)
    for i in range(6):
        a = i * TAU / 6 + math.pi / 2
        e, n = polar(1, a), polar(1, a + math.pi / 2)
        s.plate([c + e * x + n * y for x, y in ((.4, -.15), (1.9, -.13), (2.25, 0), (1.9, .13), (.4, .15))], .26, .09)
        for q in (1, -1):
            b = polar(1, a + q * 1.05)
            w, p = V(-b[1], b[0]), c + e * 1.25
            s.plate([p - w * .11, p + b * .5 - w * .11, p + b * .72, p + b * .5 + w * .11, p + w * .11], .20, .07)
    s.gem(c, .60, .56, 6, turn=math.pi / 6)


# ================================================================ made

DYES = ((214, 34, 46), (240, 150, 26), (62, 186, 74), (34, 150, 226), (124, 64, 216), (238, 96, 170))


def make(name):
    """The book, and its texture."""
    spec, dress = BOOKS[name]
    seed = 1000 + 37 * sorted(BOOKS).index(name)
    s = Tome(dense(rounded(COVER)), seed)
    for i in range(6):
        f.CELL["d%d" % i] = (f.DYES[0] + 14 * (i % 3), f.DYES[1] + 14 * (i // 3))
    whole = s.cap
    s.cap = lambda cell, n: (f.CELL[cell][0] + 7 + n[0] * 5.6, f.CELL[cell][1] + 7 - n[1] * 5.6) if cell[0] == "d" and cell[1:].isdigit() else whole(cell, n)
    s.body()
    s.corner(CORNER, ((7.12, .43, -1, 1), (7.12, 9.57, -1, -1), (.98, .43, 1, 1), (.98, 9.57, 1, -1)), .24, .12, "A")
    dress(s)
    # Its back: a smaller mark of the same metal
    s.back(lambda: (s.ring((CX, CY), .95, .14, .20, segs=22), s.dome((CX, CY), .80, h=.26)))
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
