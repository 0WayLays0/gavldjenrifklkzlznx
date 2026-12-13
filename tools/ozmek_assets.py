#!/usr/bin/env python3
"""Ozmek's model and skin: a tall, lean, blue-skinned tribal brawler with pointed ears, white war paint, a wild black
ponytail, a bone and feather necklace, a black wrap skirt edged with white fur, bound forearms and shins and bare feet.
It fights with its fists and feet. Original design (inspired by the user's references, copied from nothing).

    python3 tools/ozmek_assets.py [--preview DIR]

Writes textures/entity/ozmek.png, the spawn egg's model, its sounds in sounds.json and
src/main/java/com/waylays/arcanes/client/model/OzmekMesh.java (cubes on the skeleton of ozmek_rig.py, painted texel by
texel through the point of the part each texel lands on, as goblin_assets.py does). Called by gen_assets.py too.
"""
import argparse
import json
import math
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import ozmek_rig as rig  # noqa: E402
from goblin_assets import _hash, _mix, _cell, _f, _var, _footprint  # noqa: E402


def _jit(c, amount, *key):
    """No speckle: the flat colour (clean_paint lights it)."""
    return tuple(c[:3])

ROOT = os.path.dirname(HERE)
ASSETS = os.path.join(ROOT, "src/main/resources/assets/arcanes_oublies")
JAVA_OUT = os.path.join(ROOT, "src/main/java/com/waylays/arcanes/client/model/OzmekMesh.java")
TEX = 128

SKIN = (74, 102, 152)
SKIN_HI = (104, 134, 184)
SKIN_SH = (50, 70, 110)
PAINT = (228, 234, 242)
HAIR = (26, 28, 36)
HAIR_HI = (58, 62, 78)
CLOTH = (34, 36, 44)
CLOTH_HI = (52, 54, 64)
FUR = (234, 232, 226)
FUR_SH = (184, 182, 178)
WRAP = (42, 44, 54)
WRAP_HI = (74, 76, 90)
BELT = (64, 58, 60)
BONE = (222, 216, 198)
FEATHER = (34, 36, 42)
FEATHER_HI = (128, 130, 140)
EYE = (214, 176, 118)
PUPIL = (30, 22, 18)
INNER_EAR = (178, 140, 170)


def shade(c, face, t, k=1.0):
    """Painted light: bright along a face's top edge, dark toward its bottom, darker still on the back and under."""
    if face == "top":
        return _mix(c, (255, 255, 255), .12 * k)
    if face == "bottom":
        return _mix(c, (0, 0, 0), .35 * k)
    c = _mix(c, (255, 255, 255), max(0, .18 - t * .5) * k) if t < .35 else _mix(c, (0, 0, 0), (t - .35) * .45 * k)
    return _mix(c, (0, 0, 0), .12 * k) if face == "back" else c


def skin(face, p, salt=0, paint=None):
    x, y, z = _cell(p)
    c = SKIN_HI if face == "top" else SKIN_SH if face == "bottom" else SKIN
    if face == "back":
        c = _mix(SKIN, SKIN_SH, .2)
    if paint:
        return _jit(PAINT, 5, x, y, z, salt)
    return _jit(c, 7, x, y, z, salt)


# ------------------------------------------------------------------------------------------------- painters

def paint_torso(face, p, s, t):
    x, y, z = _cell(p)
    if y == -12 + 1 and face in ("front", "back", "left", "right"):
        return BONE if (x + z) % 2 == 0 else _jit(HAIR_HI, 5, x, z)  # the bead necklace
    if face == "front":
        # War paint: stripes over the ribs, a ring on the left breast, a bar down the sternum
        ring = (x - 1.5) ** 2 + (y + 8.5) ** 2
        mark = (y in (-5, -3) and abs(x + .5) >= 1.5) or 2.2 <= ring <= 4.6 or (x in (-1, 0) and y in (-9, -8, -7) and x == -1)
        return skin(face, p, 1, paint=mark)
    if face == "back":
        return skin(face, p, 2, paint=(y in (-9, -6) and abs(x + .5) >= 1) or (x in (-1, 0) and y == -3))
    if face in ("left", "right"):
        return skin(face, p, 3, paint=(y + z) % 4 == 0 and y < -3)
    return skin(face, p, 4)


def paint_pendant(face, p, s, t):
    return BONE if face != "back" else FEATHER


def paint_pelvis(face, p, s, t):
    x, y, z = _cell(p)
    if y == -1:
        return BELT if (x + z) % 3 else BONE  # a studded belt
    return _jit(CLOTH, 5, x, y, z)


def paint_skirt(salt):
    def paint(face, p, s, t):
        x, y, z = _cell(p)
        if face in ("top",):
            return CLOTH
        if y == 5:
            if _hash(x, salt) < .3:
                return None  # a ragged fur hem
            return _jit(FUR if face != "bottom" else FUR_SH, 6, x, salt)
        if y == 4:
            return _jit(FUR_SH if _hash(x, salt, 3) < .4 else CLOTH, 5, x)
        if face == "front" and y == 2 and x in (-3, -1, 1):
            return FUR_SH  # stitched crosses
        return _jit(CLOTH_HI if _hash(x, y, salt) > .85 else CLOTH, 5, x, y, salt)
    return paint


def paint_feathers(face, p, s, t):
    x, y, z = _cell(p)
    if y >= 6:
        return FEATHER_HI if face != "top" else FEATHER
    if y == 0:
        return BONE  # bound with a bone clasp
    return _jit(FEATHER_HI if (y + z) % 3 == 0 else FEATHER, 5, y, z)


def paint_head(face, p, s, t):
    x, y, z = _cell(p)
    i, j = x + 4, y + 8
    if face == "top":
        return _jit(HAIR_HI if _hash(x, z, 1) > .7 else HAIR, 6, x, z)
    if face == "back" or (face in ("left", "right") and (j <= 3 or p[2] > 1.5)):
        return _jit(HAIR_HI if _hash(x, y, z, 2) > .75 else HAIR, 6, x, y, z)
    if face == "front":
        if j <= 1 or (j == 2 and i in (0, 1, 3, 6, 7)):
            return _jit(HAIR, 6, i, j)  # the fringe
        if j == 4 and i in (1, 6):
            return EYE
        if j == 4 and i in (2, 5):
            return PUPIL
        if j == 3 and i in (1, 2, 5, 6):
            return _jit(SKIN_SH, 4, i)  # the brows' shadow
        if j in (5, 6) and i in (1, 6):
            return PAINT  # war paint down the cheeks
        if j == 3 and i in (3, 4):
            return PAINT  # a mark on the brow
        if j == 6 and i in (3, 4):
            return _mix(SKIN, SKIN_SH, .6)  # the mouth
        return skin(face, p, 5)
    return skin(face, p, 6)


def paint_hair_cap(face, p, s, t):
    """A layer of wild hair over the skull: ragged where it ends on the forehead and the temples."""
    x, y, z = _cell(p)
    if face == "bottom":
        return None
    if face == "front" and (y >= -6 or _hash(x, 4) < .35 and y == -7):
        return None
    if face in ("left", "right") and y >= -6 and p[2] < 1:
        return None
    return _jit(HAIR_HI if _hash(x, y, z, 7) > .78 else HAIR, 6, x, y, z)


def paint_hair_tail(face, p, s, t):
    x, y, z = _cell(p)
    if y >= 7 and _hash(x, z, 9) < .4:
        return None
    return _jit(HAIR_HI if (x + y) % 4 == 0 else HAIR, 6, x, y, z)


EAR_SHAPE = ["000011", "111110", "111000"]


def paint_ear(face, p, s, t):
    i = min(5, max(0, int(math.floor(p[0] + 1e-6))))
    j = min(2, max(0, int(math.floor(p[1] + 1.5 + 1e-6))))
    if face == "top":
        j = 0 if i >= 4 else 1
    elif face == "bottom":
        j = 2
    if EAR_SHAPE[j][i] != "1":
        return None
    if face == "front" and j == 1 and i in (1, 2, 3):
        return INNER_EAR
    return skin(face, p, 8)


def paint_upper_arm(face, p, s, t):
    x, y, z = _cell(p)
    return skin(face, p, 10, paint=face in ("front", "back", "left", "right") and y in (1, 3) and (x + z) % 2 == 0)


def paint_forearm(face, p, s, t):
    x, y, z = _cell(p)
    if y >= 4:
        return skin(face, p, 11)  # the fist
    if y == 3:
        return _jit(FUR, 6, x, z) if face != "bottom" else FUR_SH  # a fur cuff at the wrist
    return _jit(WRAP_HI if (y + (x if face in ("front", "back") else z)) % 3 == 0 else WRAP, 5, x, y, z)


def paint_thigh(face, p, s, t):
    x, y, z = _cell(p)
    return _jit(CLOTH_HI if (y + x) % 5 == 0 else CLOTH, 5, x, y, z)


def paint_shin(face, p, s, t):
    x, y, z = _cell(p)
    if face in ("top", "bottom"):
        return WRAP
    if (y + (x if face in ("front", "back") else z)) % 3 == 0:
        return skin(face, p, 12)  # blue skin between the turns of the binding
    return _jit(WRAP_HI if y == 0 else WRAP, 5, x, y, z)


def paint_foot(face, p, s, t):
    x, y, z = _cell(p)
    if face == "bottom":
        return SKIN_SH
    if face == "top" and p[2] > -1:
        return WRAP  # the binding over the instep
    if face == "front" and t > .5:
        return _mix(SKIN, SKIN_SH, .5)
    return skin(face, p, 13)


def paint_fur(face, p, s, t):
    x, y, z = _cell(p)
    return _jit(FUR_SH if face == "bottom" or _hash(x, y, z, 21) < .25 else FUR, 8, x, y, z)


def paint_knuckles(face, p, s, t):
    x, y, z = _cell(p)
    return _jit(SKIN_HI if face in ("front", "top") else SKIN, 6, x, y, z)


def paint_wrap_band(face, p, s, t):
    x, y, z = _cell(p)
    return _jit(WRAP_HI, 6, x, z)


def paint_toes(face, p, s, t):
    x, y, z = _cell(p)
    return _mix(SKIN, SKIN_SH, .5) if x % 2 else SKIN


def paint_belt(face, p, s, t):
    x, y, z = _cell(p)
    if y == -1 and (x + z) % 3 == 0:
        return BONE  # studs
    return _jit(BELT, 6, x, y, z)


def paint_pouch(face, p, s, t):
    x, y, z = _cell(p)
    return _jit((86, 74, 66) if y < 1 else (70, 60, 54), 6, x, y)


def paint_feather_charm(face, p, s, t):
    x, y, z = _cell(p)
    return FUR if y >= 2 else FEATHER_HI if y == 1 else BONE


def paint_muscle(face, p, s, t):
    x, y, z = _cell(p)
    if face == "bottom":
        return SKIN_SH
    return skin(face, p, 31, paint=face == "front" and y == -9 and (x + y) % 2 == 0)


def paint_abs(face, p, s, t):
    x, y, z = _cell(p)
    if face == "front" and (y in (-6, -4) or x == -1 and y < -2):
        return SKIN_SH  # the lines between the muscles
    return skin(face, p, 32)


def paint_beads(face, p, s, t):
    x, y, z = _cell(p)
    return BONE if x % 2 == 0 else (120, 60, 50)


def paint_fang(face, p, s, t):
    return BONE if face != "bottom" else FUR_SH


def paint_nose(face, p, s, t):
    return skin(face, p, 33) if face != "bottom" else SKIN_SH


def paint_jaw(face, p, s, t):
    return skin(face, p, 34) if face != "top" else SKIN_SH


def paint_hair_tuft(face, p, s, t):
    x, y, z = _cell(p)
    return _jit(HAIR_HI if _hash(x, y, z, 41) > .72 else HAIR, 7, x, y, z)


def paint_tie(face, p, s, t):
    return BONE


def strip(colour, alt, salt):
    """A hanging strip (hair, cloth, fur): its own colour streaked lengthwise, its lower end ragged."""
    def paint(face, p, s, t):
        x, y, z = _cell(p)
        if face in ("front", "back", "left", "right") and t > .7 and _hash(x, z, salt, int(t * 10)) < (t - .7) * 2.2:
            return None
        if face == "bottom" and _hash(x, z, salt) < .5:
            return None
        return _jit(alt if (x + z + salt) % 3 == 0 else colour, 7, x, y, z, salt)
    return paint


# ------------------------------------------------------------------------------------------------- cubes

def _c(origin, size, paint, key, grow=0.0, mirror=False):
    return dict(origin=tuple(float(v) for v in origin), size=tuple(int(v) for v in size), paint=paint, key=key, grow=grow, mirror=mirror)


def _mirrored(cubes):
    return [dict(c, mirror=True, origin=(-c["origin"][0] - c["size"][0], c["origin"][1], c["origin"][2])) for c in cubes]


_EAR = [_c((0, -1.5, -.5), (6, 3, 1), paint_ear, "ear")]
_ARM = [_c((-1.5, -1, -1.5), (3, 6, 3), paint_upper_arm, "upper_arm"),
        _c((-2, -1.8, -2), (4, 3, 4), paint_upper_arm, "shoulder")]          # the deltoid, bulging
_FORE = [_c((-1.5, 0, -1.5), (3, 6, 3), paint_forearm, "forearm", grow=.15),
         _c((-2, 2.4, -2), (4, 2, 4), paint_fur, "cuff", grow=.1),            # a fur cuff at the wrist
         _c((-1.7, 4.3, -2.1), (3, 2, 1), paint_knuckles, "knuckles")]       # the knuckles of the fist
_LEG = [_c((-2, 0, -2), (4, 7, 4), paint_thigh, "thigh", grow=.35)]          # baggy cloth
_SHIN = [_c((-2, 0, -2), (4, 5, 4), paint_shin, "shin", grow=.2),
         _c((-2, 0, -2), (4, 1, 4), paint_wrap_band, "shin_band", grow=.45),  # the binding's top turn
         _c((-2, 5, -3.5), (4, 2, 5), paint_foot, "foot"),
         _c((-2, 6, -4.5), (4, 1, 1), paint_toes, "toes")]
_SPIKES = [((-4.6, -10, -3.2), (3, 2, 3)), ((-1, -10.6, -2.4), (3, 2, 4)), ((1.8, -10.2, -3), (3, 2, 3)),
           ((-3, -10, .4), (3, 2, 3)), ((.6, -10.4, .8), (3, 2, 3)), ((-5, -7, -.5), (1, 4, 3)), ((4, -7, -.5), (1, 4, 3)),
           ((-3.4, -7.2, -4.9), (2, 3, 1)), ((1.2, -7.6, -4.9), (2, 2, 1)), ((-.6, -7.4, -4.9), (1, 2, 1))]

CUBES = {
    "root": [],
    "hips": [_c((-4, -1, -2), (8, 3, 4), paint_pelvis, "pelvis"),
             _c((-4, -1.2, -2), (8, 2, 4), paint_belt, "belt", grow=.35),
             _c((-3.8, .6, -3), (2, 2, 1), paint_pouch, "pouch"),
             _c((1.6, .8, -2.9), (1, 3, 1), paint_feather_charm, "charm"),
             _c((2.8, .8, -2.9), (1, 3, 1), paint_feather_charm, "charm")],
    "skirt_front": [_c((-4, 0, -.5), (8, 5, 1), paint_skirt(1), "skirt_front"),
                    _c((-4.5, 4.2, -1), (9, 2, 2), paint_fur, "hem")],
    "skirt_back": [_c((-4, 0, -.5), (8, 5, 1), paint_skirt(2), "skirt_back"),
                   _c((-4.5, 4.2, -1), (9, 2, 2), paint_fur, "hem")],
    "feathers": [_c((-.5, 0, -1), (1, 7, 2), paint_feathers, "feathers"),
                 _c((-.5, 1, 1), (1, 6, 2), paint_feathers, "feathers2"),
                 _c((-.8, -.4, -1.2), (2, 2, 3), paint_fur, "clasp")],
    "torso": [_c((-4, -12, -2), (8, 12, 4), paint_torso, "torso"),
              _c((-3.6, -10.4, -2.6), (3, 3, 1), paint_muscle, "pec"),
              _c((.6, -10.4, -2.6), (3, 3, 1), paint_muscle, "pec", mirror=True),
              _c((-1.5, -6.6, -2.4), (3, 5, 1), paint_abs, "abs"),
              _c((-3, -12.8, -1.2), (6, 1, 3), paint_muscle, "traps"),
              _c((-3.5, -11.6, -2.7), (7, 1, 1), paint_beads, "beads"),
              _c((-1, -10.6, -3), (2, 2, 1), paint_pendant, "pendant"),
              _c((-2.4, -10.4, -2.9), (1, 2, 1), paint_fang, "fang"),
              _c((1.4, -10.4, -2.9), (1, 2, 1), paint_fang, "fang", mirror=True)],
    "head": [_c((-4, -8, -4), (8, 8, 8), paint_head, "head"),
             _c((-1, -4, -4.8), (2, 2, 1), paint_nose, "nose"),
             _c((-3, -1.2, -4.3), (6, 1, 1), paint_jaw, "jaw")]
            ,
    "left_ear": _EAR,
    "right_ear": _mirrored(_EAR),
    "hair_tail": [_c((-1, -.6, -1), (2, 1, 2), paint_tie, "tie", grow=.3),
                  _c((-2, .4, -2), (4, 5, 4), paint_hair_tail, "tail_thick"),
                  _c((-1.5, 5, -1.5), (3, 4, 3), paint_hair_tail, "tail_tip"),
                  _c((-2.5, 2, -1), (1, 4, 2), paint_hair_tail, "tail_lock"),
                  _c((1.5, 1.5, -1), (1, 4, 2), paint_hair_tail, "tail_lock2")],
    "left_arm": _ARM,
    "left_forearm": _FORE,
    "right_arm": _mirrored(_ARM),
    "right_forearm": _mirrored(_FORE),
    "left_leg": _LEG,
    "left_shin": _SHIN,
    "right_leg": _mirrored(_LEG),
    "right_shin": _mirrored(_SHIN),
}



def paint_strand(salt):
    """One lock of hair: a glint near its root, darker toward its tip, the tip thinned out."""
    def paint(face, p, s, t):
        x, y, z = _cell(p)
        if face in ("front", "back", "left", "right") and t > .75 and _hash(x, z, salt) < .5:
            return None
        if face == "bottom":
            return HAIR
        c = HAIR_HI if (t < .3 and (x + z + salt) % 2 == 0) or face == "top" else HAIR
        return _jit(_mix(c, (12, 12, 18), t * .4), 5, x, y, z, salt)
    return paint


def hair_strands():
    """Locks one or two texels wide, of different lengths, all round the head: spiking up and back from the crown,
    falling over the brow in a ragged fringe, down the temples and over the nape; each a little proud of the last."""
    out, k = [], 0

    def lock(o, sz):
        nonlocal k
        out.append(_c(o, sz, paint_strand(k), f"strand{k}"))
        k += 1
    # A thin layer over the skull, so no skin shows between the locks
    out.append(_c((-4, -8, -4), (8, 2, 8), paint_strand(99), "scalp", grow=.25))
    # The top: locks lying front to back over the skull, side by side, each a little higher or lower and longer or
    # shorter than its neighbours, so it reads as hair combed back, not as a cap
    for i, x in enumerate((-4.2, -3.2, -2.2, -1.2, -.2, .8, 1.8, 2.8, 3.6)):
        lift = (.15, .55, .35, .75, .45, .8, .3, .6, .2)[i]
        z0 = (-4.3, -4.5, -4.2, -4.6, -4.4, -4.6, -4.3, -4.5, -4.2)[i]
        length = (7, 8, 9, 9, 9, 9, 9, 8, 7)[i]
        lock((x, -8.3 - lift, z0), (1, 1, length))
    # The fringe: ragged locks of 2 to 4 over the brow
    for x, h in ((-4.2, 4), (-3.1, 3), (-2, 2), (-.9, 3), (.2, 2), (1.3, 4), (2.4, 3), (3.4, 4)):
        lock((x, -8.1, -4.6 - (k % 2) * .3), (1, h, 1))
    # Down the temples and over the ears' roots
    for z, h in ((-3.4, 5), (-2.2, 6), (-1, 5), (.2, 6), (1.4, 5), (2.6, 4)):
        lock((-4.7, -8, z), (1, h, 1))
        lock((3.7, -8, z), (1, h, 1))
    # Over the nape, the longest
    for x, h in ((-3.8, 6), (-2.6, 7), (-1.4, 8), (-.2, 7), (1, 8), (2.2, 7), (3.2, 6)):
        lock((x, -8, 4.1 + (k % 2) * .3), (1, h, 1))
    return out


def _add_relief():
    """Layers that hang and overlap, each a little in front of or behind the last: the locks of the fringe and the
    ponytail, the strips of the skirt and its fur, the loose ends of the bindings, a strap across the chest."""
    hair, hair2, cloth, fur, wrap = HAIR, HAIR_HI, CLOTH, FUR, WRAP
    CUBES["head"] += hair_strands()
    CUBES["hair_tail"] += [
        *[_c((x, y0, z), (1, h, 1), paint_strand(60 + i), f"tail_strand{i}")
          for i, (x, y0, z, h) in enumerate(((-2.4, 3, 1.4, 7), (-1.2, 4, 1.8, 8), (0, 3.5, 1.6, 9), (1.2, 4, 1.8, 7), (2.2, 3, 1.4, 6),
                                             (-1.8, 6, -2.4, 5), (.6, 7, -2.3, 5), (-.5, 8, -.5, 4)))],
    ]
    for part, salt, z in (("skirt_front", 10, -1.2), ("skirt_back", 20, .4)):
        CUBES[part] += [
            _c((-4.4, 0, z), (3, 7, 1), strip(cloth, CLOTH_HI, salt), f"{part}_a"),
            _c((-1.2, 0, z - .3), (3, 8, 1), strip(cloth, CLOTH_HI, salt + 1), f"{part}_b"),
            _c((1.8, 0, z), (3, 7, 1), strip(cloth, CLOTH_HI, salt + 2), f"{part}_c"),
            _c((-4.8, 5.6, z - .6), (10, 2, 1), strip(fur, FUR_SH, salt + 3), f"{part}_fur"),
        ]
    CUBES["torso"] += [
        _c((-4.4, -12.2, -2.4), (2, 13, 1), strip(BELT, BONE, 30), "strap"),
        _c((-.5, -9, -3.4), (1, 4, 1), strip(FEATHER, FEATHER_HI, 31), "pendant_feather"),
    ]
    for side in ("left_forearm", "right_forearm"):
        CUBES[side] += [_c((1.6 if side == "left_forearm" else -2.6, 1, -.5), (1, 4, 1), strip(wrap, WRAP_HI, 40), "wrap_end",
                           mirror=side == "right_forearm")]
    for side in ("left_shin", "right_shin"):
        CUBES[side] += [_c((-2.6 if side == "left_shin" else 1.6, .5, 1.6), (1, 3, 1), strip(wrap, WRAP_HI, 41), "shin_end",
                           mirror=side == "right_shin")]
    CUBES["feathers"] += [_c((-.6, 2, 2.6), (1, 6, 2), paint_feathers, "feathers3")]


_add_relief()


# Faces of two cubes on one plane flicker in game: the later cube is grown off them
from coplanar import separate  # noqa: E402
separate(CUBES)

def pack():
    keys = {}
    for lst in CUBES.values():
        for c in lst:
            keys.setdefault(c["key"], c["size"])
    order = sorted(keys, key=lambda k: (-_footprint(keys[k])[1], -_footprint(keys[k])[0], k))
    places, x, y, row = {}, 0, 0, 0
    for k in order:
        w, h = _footprint(keys[k])
        if x + w > TEX:
            x, y, row = 0, y + row, 0
        if y + h > TEX:
            raise ValueError("Ozmek's texture is full")
        places[k] = (x, y)
        x += w
        row = max(row, h)
    for lst in CUBES.values():
        for c in lst:
            c["uv"] = places[c["key"]]


def paint_texture():
    from clean_paint import bevel
    img = np.zeros((TEX, TEX, 4), np.uint8)
    done = set()
    for lst in CUBES.values():
        for c in lst:
            if c["mirror"] or c["key"] in done:
                continue
            done.add(c["key"])
            for f in rig.cube_faces(c):
                u0, v0, u1, v1 = f["rect"]
                if u1 - u0 < .5 or v1 - v0 < .5:
                    continue
                for v in range(int(round(v0)), int(round(v1))):
                    for u in range(int(round(u0)), int(round(u1))):
                        s = (u + .5 - f["uv0"][0]) / f["du"][0]
                        t = (v + .5 - f["uv0"][1]) / f["dv"][1]
                        col = c["paint"](f["name"], f["o"] + s * f["es"] + t * f["et"], s, t)
                        if col is not None:
                            w, h = int(round(u1 - u0)), int(round(v1 - v0))
                            i, j = min(w - 1, int(s * w)), min(h - 1, int(t * h))
                            img[v, u] = (*bevel(col[:3], f["name"], i, j, w, h), 255)
    return Image.fromarray(img, "RGBA")


def java_mesh():
    lines = []
    for name, spec in rig.SKELETON.items():
        if spec["parent"] is None:
            continue
        b, mirror = "CubeListBuilder.create()", False
        for c in CUBES.get(name, []):
            if c["mirror"] != mirror:
                b += ".mirror()" if c["mirror"] else ".mirror(false)"
                mirror = c["mirror"]
            o, sz = c["origin"], c["size"]
            args = f"{_f(o[0])}, {_f(o[1])}, {_f(o[2])}, {_f(sz[0])}, {_f(sz[1])}, {_f(sz[2])}"
            if c["grow"]:
                args += f", new CubeDeformation({_f(c['grow'])})"
            b += f".texOffs({c['uv'][0]}, {c['uv'][1]}).addBox({args})"
        if mirror:
            b += ".mirror(false)"
        px, py, pz = spec["pivot"]
        rx, ry, rz = spec["rot"]
        pose = (f"PartPose.offsetAndRotation({_f(px)}, {_f(py)}, {_f(pz)}, {_f(rx)}, {_f(ry)}, {_f(rz)})"
                if any(abs(r) > 1e-9 for r in (rx, ry, rz)) else f"PartPose.offset({_f(px)}, {_f(py)}, {_f(pz)})")
        parent = "root" if spec["parent"] == "root" else _var(spec["parent"])
        lines.append(f"        PartDefinition {_var(name)} = {parent}.addOrReplaceChild(\"{name}\", {b},\n                {pose});")
    body = "\n".join(lines)
    return f"""package com.waylays.arcanes.client.model;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Ozmek's mesh: its parts, their rest pose and their cubes on its 64 x 64 skin. Written by tools/ozmek_assets.py from
 * the skeleton in tools/ozmek_rig.py; change those, not this.
 */
@SuppressWarnings("unused")
public final class OzmekMesh {{
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArcanesOublies.id("ozmek"), "main");

    private OzmekMesh() {{}}

    public static LayerDefinition createBodyLayer() {{
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
{body}
        return LayerDefinition.create(mesh, {TEX}, {TEX});
    }}
}}
"""


SOUND_EVENTS = {
    "ozmek.ambient": [("entity.pillager.ambient", 1.15), ("entity.vindicator.ambient", 1.25)],
    "ozmek.hurt": [("entity.pillager.hurt", 1.15), ("entity.vindicator.hurt", 1.2)],
    "ozmek.death": [("entity.pillager.death", 1.1), ("entity.vindicator.death", 1.15)],
    "ozmek.shout": [("entity.vindicator.celebrate", 1.3), ("entity.pillager.celebrate", 1.25)],
    "ozmek.whoosh": [("entity.player.attack.sweep", 1.5), ("item.trident.throw", 1.6)],
}


def _write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)
        f.write("\n")
    print("wrote", os.path.relpath(path))


def write_data():
    path = os.path.join(ASSETS, "sounds.json")
    events = {}
    if os.path.exists(path):
        with open(path, encoding="utf-8") as f:
            events = json.load(f)
    for name, sounds in SOUND_EVENTS.items():
        events[name] = {"subtitle": f"subtitles.arcanes_oublies.{name}",
                        "sounds": [{"name": f"minecraft:{s}", "type": "event", "pitch": p} for s, p in sounds]}
    _write_json(path, events)
    _write_json(os.path.join(ASSETS, "models/item/ozmek_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})


def preview(out_dir, skin_img):
    os.makedirs(out_dir, exist_ok=True)
    views = [(0, 6, "face"), (35, 12, "3/4"), (90, 4, "side"), (180, 8, "back"), (-40, 28, "above")]
    imgs = [rig.render(CUBES, skin_img, yaw_deg=y, pitch_deg=pt, size=(340, 440)) for y, pt, _ in views]
    rig.contact_sheet(imgs, 5, labels=[v[2] for v in views]).save(os.path.join(out_dir, "ozmek_model.png"))
    skin_img.resize((512, 512), Image.NEAREST).save(os.path.join(out_dir, "ozmek_texture.png"))
    print("previews in", out_dir)


def main(preview_dir=None):
    pack()
    skin_img = paint_texture()
    path = os.path.join(ASSETS, "textures/entity/ozmek.png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    skin_img.save(path, optimize=True)
    print("wrote", os.path.relpath(path))
    with open(JAVA_OUT, "w", encoding="utf-8") as f:
        f.write(java_mesh())
    print("wrote", os.path.relpath(JAVA_OUT))
    write_data()
    low, who = rig.lowest_y(CUBES)
    if abs(low - rig.GROUND_Y) > .01:
        raise SystemExit(f"Ozmek's lowest point is at y {low:.3f} ({who}), not on the ground")
    if preview_dir:
        preview(preview_dir, skin_img)


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--preview")
    main(ap.parse_args().preview)
