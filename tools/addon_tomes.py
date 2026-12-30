#!/usr/bin/env python3
"""The spellbooks of the schools that came with the merged addon (addon/), made as every other book of the mod is (tomes.py, tome_forge.py). Their items keep the
addon's names (eclipse_magies:grimoire_...): its models are replaced by these. Original designs, INSPIRED by the marks the addon's own books bore."""
import math
import os
import sys

import numpy as np

import gen_assets as g
import tome_forge as f
import tomes as t
from tome_forge import CX, CY, V, polar, unit
from tomes import AMBER, AZURE, BONE, BRONZE, EMERALD, GOLD, IRON, OLD_GOLD, PEARL, RUBY, SILVER, STONE, TAU, VIOLET, leaf, soft, spike, stone

BOOKS = {}


def book(name, hide, metal, gem, **spec):
    def keep(make):
        BOOKS[name] = (dict(spec, hide=hide, metal=metal, gem=gem), make)
        return make
    return keep


def at(x, y): return V(CX + x, CY + y)


@book("grimoire_de_pollux", ((14, 6, 28), (44, 22, 78), (82, 50, 128), (150, 116, 196)), SILVER, VIOLET, glow=((90, 40, 170), (190, 140, 255), (246, 232, 255)))
def pollux(s):
    # The sign of the Twins
    s.ring((CX, CY), 1.92, .17, .30, segs=36)
    for e in (-1, 1):
        s.tube([(CX + .48 * e, CY - .95, .22), (CX + .48 * e, CY + .95, .22)], .15, "glow", 8, shines=True)
        s.tube([(CX + x, CY + e * (1.28 - .32 * (1 - (x / 1.0) ** 2)), .24) for x in np.linspace(-1.0, 1.0, 11)], .16, "A", 8)


@book("grimoire_du_phantasma", ((6, 16, 44), (18, 48, 108), (40, 88, 164), (112, 164, 222)), GOLD, AZURE, glow=((20, 110, 220), (110, 210, 255), (240, 253, 255)))
def phantasma(s):
    s.ring((CX, CY), 1.80, .24, .36, segs=34)
    s.dome((CX, CY), 1.56, h=.20, m="hide")
    s.plate([at(.62, 1.42), at(-.78, -.18), at(-.10, -.12), at(-.62, -1.42), at(.78, .22), at(.10, .16)], .20, .05, .18, "glow", shines=True)


@book("grimoire_du_mycelius", ((20, 22, 8), (56, 58, 22), (94, 94, 42), (150, 148, 82)), OLD_GOLD, EMERALD, second=((96, 26, 10), (190, 66, 26), (240, 118, 62), (255, 206, 160)), gem2=((96, 80, 50), (188, 170, 126), (236, 222, 184), (255, 250, 230)), worked2="grain")
def mycelius(s):
    # A mushroom, its cap spotted
    s.ring((CX, CY), 1.92, .16, .28, segs=36)
    s.plate(soft([at(-.34, .05), at(.34, .05), at(.46, -1.18), at(-.46, -1.18)], .2), .34, .14, 0, "gem2")
    cap = [at(1.32 * math.cos(a), .02 + 1.18 * math.sin(a)) for a in np.linspace(0, math.pi, 15)]
    s.plate(cap + [at(-.9, -.22), at(.9, -.22)], .56, .26, 0, "B")
    for x, y, r in ((-.55, .42, .21), (.18, .72, .24), (.66, .26, .16)):
        s.dome(at(x, y), r, h=.12, m="gem2", rows=2, segs=12, lift=.52)


@book("grimoire_de_la_causalite", ((26, 10, 38), (68, 34, 92), (112, 66, 140), (178, 132, 200)), GOLD, VIOLET)
def causality(s):
    # The lion's heart: a mane of gold round a cut stone
    s.about((CX, CY), 14, leaf(.95, 2.15, .30, .4), .18, .10)
    s.about((CX, CY), 14, leaf(.85, 1.70, .26, .4), .20, .10, .14, "A", TAU / 28)
    s.ring((CX, CY), .98, .18, .46, segs=26)
    s.gem((CX, CY), .84, .70, 7, lift=.08, turn=math.pi / 2)


@book("grimoire_de_la_transfiguration", ((24, 12, 10), (68, 38, 30), (112, 70, 56), (172, 124, 102)), BONE, RUBY, second=((54, 16, 18), (124, 50, 48), (180, 96, 86), (240, 178, 160)), worked="bone", worked2="grain")
def transfiguration(s):
    # An eye in the middle of what grew round it
    for i in range(7):
        a = i * TAU / 7 + .3
        s.tube([(*(V(CX, CY) + polar(.9 + 1.25 * k, a + .75 * k * k)), .16 * (1 - k) + .08) for k in np.linspace(0, 1, 11)], [.30, .24, .16, .04], "B")
    t.eye(s, (CX, CY), .92, .72)


@book("grimoire_de_la_foudre_noire", ((6, 5, 12), (22, 18, 36), (44, 38, 64), (96, 88, 126)), IRON, VIOLET, glow=((80, 50, 190), (186, 156, 255), (250, 244, 255)), worked="hammered")
def black_lightning(s):
    s.ring((CX, CY), 1.86, .20, .32, segs=34)
    s.dome((CX, CY), 1.64, h=.16, m="gem2")
    crack(s, 1)


def crack(s, k):
    main = [(.55, 1.45), (.02, .62), (.40, .34), (-.22, -.42), (.08, -.62), (-.48, -1.45)]
    for a, b, r in zip(main, main[1:], (.07, .13, .13, .11, .08)):
        s.tube([(CX + a[0] * k, CY + a[1] * k, .24), (CX + b[0] * k, CY + b[1] * k, .24)], r, "glow", 6, shines=True)
    for a, b in (((.02, .62), (-.78, .92)), ((.40, .34), (1.05, -.05)), ((-.22, -.42), (-1.0, -.52)), ((.08, -.62), (.72, -1.08))):
        s.tube([(CX + a[0] * k, CY + a[1] * k, .23), (CX + b[0] * k, CY + b[1] * k, .20)], [.07, .025], "glow", 5, shines=True)


@book("carnet_de_foudre", ((18, 16, 20), (48, 44, 54), (82, 76, 90), (140, 132, 150)), IRON, VIOLET, glow=((80, 50, 190), (186, 156, 255), (250, 244, 255)), worked="hammered")
def storm_notes(s):
    # A notebook: a square of iron, a smaller crack
    s.plate(soft([at(-1.5, -1.7), at(1.5, -1.7), at(1.5, 1.7), at(-1.5, 1.7)], .3), .20, .14)
    s.plate(soft([at(-1.2, -1.4), at(1.2, -1.4), at(1.2, 1.4), at(-1.2, 1.4)], .2), .06, .03, .16, "hide")
    crack(s, .82)


@book("grimoire_de_la_lune", ((8, 14, 36), (24, 40, 84), (52, 76, 130), (124, 150, 196)), SILVER, PEARL)
def moon(s):
    s.ring((CX, CY), 1.92, .13, .24, segs=36)
    way = np.linspace(.95, TAU - .95, 30)
    s.tube([(CX - .02 + 1.10 * math.cos(a), CY + 1.10 * math.sin(a), .12) for a in way], [.04 + .40 * math.sin(math.pi * i / 29) ** .8 for i in range(30)], "gem", 10, flat=.6)
    for x, y, r in ((.72, .10, .24), (.98, .78, .13), (.92, -.66, .15)):
        s.gem(at(x, y), r, .24, 4, turn=math.pi / 2)


@book("grimoire_du_magma", ((16, 10, 10), (46, 30, 28), (78, 54, 50), (128, 94, 86)), STONE, AMBER, second=((36, 26, 26), (92, 72, 68), (140, 112, 104), (196, 166, 154)), glow=((190, 40, 0), (255, 138, 22), (255, 236, 150)), worked="stone", worked2="stone", work=t.rocky)
def magma(s):
    # A mountain that has opened
    s.ring((CX, CY), 1.92, .18, .30, segs=34)
    s.plate(soft([at(-1.42, -1.10), at(1.42, -1.10), at(.52, .62), at(.20, .46), at(-.12, .66), at(-.46, .52)], .12), .34, .18, 0, "B")
    s.plate([at(-.30, .60), at(.34, .60), at(.20, .10), at(.44, -.42), at(.22, -1.02), at(-.26, -1.02), at(-.06, -.46), at(-.26, .06)], .12, .04, .30, "glow", shines=True)
    for x, y, r in ((.02, 1.02, .24), (-.58, 1.16, .13), (.60, 1.20, .15)):
        s.dome(at(x, y), r, h=.24, m="glow", rows=3, segs=12, shines=True)


@book("grimoire_de_l_encre", ((5, 5, 14), (18, 17, 40), (38, 36, 72), (92, 88, 138)), SILVER, RUBY, second=((120, 108, 84), (196, 182, 150), (232, 220, 192), (255, 250, 234)), worked2="grain")
def ink(s):
    # One stroke of the brush, and a seal
    way = np.linspace(2.0, 2.0 + TAU * .90, 34)
    s.tube([(CX + 1.42 * math.cos(a), CY + 1.42 * math.sin(a), .10) for a in way], [.40, .36, .30, .27, .22, .16, .05], "B", 9, flat=.55)
    s.plate(soft([at(-.46, -.46), at(.46, -.46), at(.46, .46), at(-.46, .46)], .08), .34, .10, 0, "gem")
    s.plate([at(-.16, -.26), at(.16, -.26), at(.16, .26), at(-.16, .26)], .06, .02, .32, "B")


@book("grimoire_de_l_amour", ((40, 4, 16), (104, 16, 42), (158, 40, 74), (222, 112, 142)), GOLD, ((70, 0, 26), (200, 20, 78), (255, 96, 146), (255, 220, 232)))
def love(s):
    s.ring((CX, CY), 1.96, .15, .26, segs=36)
    k, top = [], []
    for a in np.linspace(0, TAU, 40, endpoint=False):
        x, y = 16 * math.sin(a) ** 3, 13 * math.cos(a) - 5 * math.cos(2 * a) - 2 * math.cos(3 * a) - math.cos(4 * a)
        k.append(at(x * .083, y * .083 + .12))
        top.append(at(x * .066, y * .066 + .12))
    s.plate(k, .30, .10)
    s.plate(top, .34, .30, .22, "gem")


@book("grimoire_des_objets", ((30, 16, 10), (80, 48, 28), (126, 84, 52), (186, 142, 98)), GOLD, PEARL, second=t.STRAP, worked2="grain")
def objects(s):
    # A hand mirror that has woken
    s.ring((CX, CY + .55), 1.22, .24, .42, segs=30)
    s.dome((CX, CY + .55), 1.04, h=.34)
    s.tube([(CX, CY - .85, .20), (CX, CY - 2.15, .20)], [.20, .26, .20, .28], "A", 9)
    s.dome((CX, CY + .55), .20, .44, h=.10, m="hide", rows=3, segs=12, lift=.32)
    for i in range(5):
        s.dome(V(CX, CY + .55) + polar(1.62, math.pi / 2 + (i - 2) * .62), .17, h=.20, m="d%d" % i, rows=3, segs=10)


def forge(name):
    """The book under our name, and the addon's item made to look like it."""
    s, tex = t.make(name, BOOKS, 7000)
    f.write(s, name, tex)
    g.save(f.icon(s, tex), f"textures/item/{name}.png")
    # The addon's item, whole: what a model of this kind is made of does not come down from its parent
    g.write_json(f"../eclipse_magies/models/item/{name}.json", {"parent": "minecraft:item/handheld", "loader": "neoforge:separate_transforms", "base": {"parent": f"arcanes_oublies:item/{name}_3d"},
                                                                 "perspectives": {"gui": {"parent": f"arcanes_oublies:item/{name}_gui"}}})
    g.write_json(f"models/item/{name}_gui.json", {"parent": "item/generated", "textures": {"layer0": f"arcanes_oublies:item/{name}"}})


def main(names=()):
    from multiprocessing import Pool
    with Pool(min(4, os.cpu_count() or 1)) as pool:
        pool.map(forge, names or sorted(BOOKS), chunksize=1)


if __name__ == "__main__":
    main(sys.argv[1:])
