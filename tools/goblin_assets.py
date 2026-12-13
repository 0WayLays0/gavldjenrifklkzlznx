#!/usr/bin/env python3
"""The goblin's model and skin: its cubes on the skeleton of goblin_rig.py, its 64 x 64 texture painted texel by texel
on those cubes (box UV), the texture of its eyes alone (drawn again at full brightness so they shine in the dark), and
the generated Java mesh (GoblinMesh).

    python3 tools/goblin_assets.py [--preview DIR]

Writes textures/entity/goblin.png, textures/entity/goblin_eyes.png and
src/main/java/com/waylays/arcanes/client/model/GoblinMesh.java; with --preview, also draws the goblin from several sides
(through goblin_rig.render, which draws cubes the way vanilla does) into DIR. Called by gen_assets.py too.

The design is original: a small hunched goblin skirmisher, mossy olive skin, amber eyes under a heavy brow, very long
swept-back ears, a hooked nose and an underbite with two small tusks, a scraggly topknot; a scuffed leather vest with a
bandolier of throwing knives across the chest, a belt and a pouch, a ragged russet loincloth, cloth-wrapped forearms,
big knobbly hands and bare feet; a crude notched dagger in the right hand. The left hand shows one throwing knife (a
throw, a pin) or five fanned (a fan) only while the goblin holds them (the model toggles them).

Every cube is painted through the point of the part it stands for (a function of the face and of that point), so a
detail lands where it belongs whatever the texture layout; the layout itself is packed here, once.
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
import goblin_rig as rig  # noqa: E402

ROOT = os.path.dirname(HERE)
ASSETS = os.path.join(ROOT, "src/main/resources/assets/arcanes_oublies")
DATA = os.path.join(ROOT, "src/main/resources/data/arcanes_oublies")
JAVA_OUT = os.path.join(ROOT, "src/main/java/com/waylays/arcanes/client/model/GoblinMesh.java")
TEX = 64

# ------------------------------------------------------------------------------------------------------- colours

SKIN = (104, 138, 56)
SKIN_HI = (150, 176, 74)
SKIN_SH = (70, 98, 40)
SKIN_DK = (48, 68, 30)
WART = (124, 128, 58)
LEATHER = (112, 74, 44)
LEATHER_HI = (146, 102, 62)
LEATHER_DK = (72, 46, 28)
STRAP = (60, 38, 24)
STITCH = (176, 150, 104)
BRASS = (196, 154, 62)
CLOTH = (116, 50, 36)
CLOTH_DK = (78, 32, 24)
CLOTH_HI = (146, 70, 48)
WRAP = (172, 152, 114)
WRAP_DK = (124, 104, 76)
STEEL = (170, 176, 186)
STEEL_HI = (226, 230, 236)
STEEL_DK = (102, 108, 120)
RUST = (128, 78, 46)
IRON = (86, 86, 92)
BONE = (214, 200, 162)
GRIP = (66, 40, 26)
CORD = (122, 44, 36)
HAIR = (40, 32, 30)
HAIR_HI = (70, 58, 50)
EYE = (255, 186, 44)
EYE_HI = (255, 226, 120)
PUPIL = (34, 16, 8)
MOUTH = (46, 26, 20)
GUMS = (110, 40, 38)
TUSK = (232, 222, 190)
TUSK_SH = (186, 174, 140)
INNER_EAR = (212, 126, 104)
INNER_EAR_DK = (168, 92, 80)
NAIL = (54, 42, 32)
SOLE = (86, 100, 48)


def _hash(*k):
    h = 2166136261
    for x in k:
        h = ((h ^ (int(x) & 0xFFFFFFFF)) * 16777619) & 0xFFFFFFFF
    h ^= h >> 13
    h = (h * 1274126177) & 0xFFFFFFFF
    return (h ^ (h >> 16)) / 0xFFFFFFFF


def _mix(a, b, k):
    return tuple(int(round(x + (y - x) * k)) for x, y in zip(a, b))


def _jit(c, amount, *key):
    d = (_hash(*key) - .5) * 2 * amount
    return tuple(max(0, min(255, int(round(x + d)))) for x in c)


def _cell(p):
    """The texel a point falls in, as integers (part space)."""
    return int(math.floor(p[0] + 1e-6)), int(math.floor(p[1] + 1e-6)), int(math.floor(p[2] + 1e-6))


def skin(face, p, salt=0, top_light=True):
    """Mottled olive skin, lighter on top and darker underneath, with a wart here and there."""
    x, y, z = _cell(p)
    c = SKIN
    if face == "top":
        c = _mix(SKIN, SKIN_HI, .45)
    elif face == "bottom":
        c = SKIN_SH
    elif face == "back":
        c = _mix(SKIN, SKIN_SH, .25)
    h = _hash(x, y, z, salt, 7)
    if h < .07:
        c = WART
    elif h > .93:
        c = _mix(c, SKIN_SH, .5)
    return _jit(c, 9, x, y, z, salt)


def leather(face, p, salt=0):
    x, y, z = _cell(p)
    c = LEATHER
    if face == "top":
        c = LEATHER_HI
    elif face in ("bottom", "back"):
        c = _mix(LEATHER, LEATHER_DK, .4)
    h = _hash(x, y, z, salt, 3)
    if h < .12:
        c = _mix(c, LEATHER_HI, .6)  # scuffs
    elif h > .9:
        c = LEATHER_DK
    return _jit(c, 7, x, y, z, salt)


# ------------------------------------------------------------------------------------------------------- painters
# Each takes (face, p, s, t): the face's name, the texel's middle in part space, and where it is on the face (0 to 1
# along the face's two texture directions). It returns an RGB or RGBA colour, or None for a hole.


def paint_pelvis(face, p, s, t):
    x, y, z = _cell(p)
    if face in ("front", "back", "left", "right"):
        if y == -2:  # the belt (its top row: y from -1.5)
            if face == "front" and x in (-1, 0):
                return BRASS if (x, y) != (0, -2) else _mix(BRASS, LEATHER_DK, .4)
            return _jit(STRAP, 6, x, z)
        return _jit(CLOTH if (x + z + y) % 4 else CLOTH_DK, 8, x, y, z)
    if face == "top":
        return leather(face, p, 11)
    return _jit(CLOTH_DK, 6, x, z)


def paint_pouch(face, p, s, t):
    x, y, z = _cell(p)
    if face == "front" and t < .45:
        return LEATHER_HI if s > .2 else LEATHER
    if face == "front" and abs(s - .5) < .3 and .45 <= t < .7:
        return BRASS
    return leather(face, p, 5)


def paint_cloth(salt):
    """A ragged flap: holes along its hem and a few worn through, the same seen from either side (its two faces lie in
    one plane, and whichever the game draws last is the one seen)."""
    def paint(face, p, s, t):
        if face not in ("front", "back"):
            return None
        x, y, _ = _cell(p)
        if (y == 4 and _hash(x, salt) < .5) or (y == 3 and _hash(x, salt, 9) < .12):
            return None
        c = CLOTH if y % 3 else CLOTH_DK
        if _hash(x, y, salt) > .85:
            c = CLOTH_HI
        return _jit(_mix(c, CLOTH_DK, y * .07), 6, x, y, salt)
    return paint


def _on_strap(p):
    # The bandolier runs from the right shoulder (x -3.5, y -7) down to the left hip (x 3.5, y 0)
    return abs((p[0] + 3.5) - (p[1] + 7)) < .75


def paint_torso(face, p, s, t):
    x, y, z = _cell(p)
    if face in ("front", "back") and _on_strap(p):
        return STITCH if (x + y) % 3 == 0 else _jit(STRAP, 5, x, y)
    if face == "front":
        # The vest hangs open over the belly: skin down the middle, widening downward
        if abs(p[0]) < .5 + max(0, (p[1] + 5)) * .3 and y >= -5:
            return skin(face, p, 3)
        if abs(abs(p[0]) - (.5 + max(0, (p[1] + 5)) * .3)) < .6 and y >= -5:
            return STITCH if y % 2 == 0 else LEATHER_DK  # the vest's laced edges
        return leather(face, p, 1)
    if face == "top":
        if abs(p[0]) < 1.6 and p[2] < 1:
            return skin(face, p, 4)  # the neck
        return leather(face, p, 2)
    if face == "bottom":
        return skin(face, p, 5)
    return leather(face, p, 3)


def paint_hunch(face, p, s, t):
    return leather(face, p, 9)


def paint_handle(face, p, s, t):
    x, y, z = _cell(p)
    if face == "front":
        return _mix(STEEL, STEEL_HI, .3)  # the pommel
    return _jit(CORD if (y + x) % 2 else GRIP, 6, x, y, z)


def paint_head(face, p, s, t):
    x, y, z = _cell(p)
    i, j = x + 4, y + 6  # i from the head's right (the viewer's left when it faces him), j from the top
    if face == "front":
        if j == 3 and i in (1, 6):
            return EYE
        if j == 3 and i in (2, 5):
            return PUPIL
        if j == 2:
            return _jit(SKIN_DK, 5, i)  # in the brow's shadow
        if j == 4 and i in (1, 2, 5, 6):
            return _jit(SKIN_SH, 6, i, j)  # bags under the eyes
        if j == 5:
            return MOUTH if 1 <= i <= 6 else _jit(SKIN_SH, 5, i)
        if j == 4 and i in (0, 7):
            return MOUTH if _hash(i, 5) > .5 else _jit(SKIN_SH, 4, i)  # the grin's corners
        return skin(face, p, 1)
    if face == "top":
        if p[2] > .5 and _hash(x, z, 21) < .55:
            return _jit(HAIR, 8, x, z)  # scraggly hair at the back of the skull
        return skin(face, p, 2)
    if face == "bottom":
        return _jit(GUMS if p[2] < -1 else SKIN_DK, 6, x, z)  # the roof of the mouth shows when the jaw drops
    if face == "back":
        if y == -6 and _hash(x, y, 22) < .45:
            return _jit(HAIR, 8, x, y)
        return skin(face, p, 3)
    return skin(face, p, 4)


def paint_brow(face, p, s, t):
    x, y, z = _cell(p)
    if face == "bottom":
        return SKIN_DK
    if face == "front":
        return _jit(_mix(SKIN, SKIN_SH, .45 if abs(p[0]) < 1 else .2), 7, x)  # knitted in the middle
    return skin(face, p, 12)


def paint_nose(face, p, s, t):
    x, y, z = _cell(p)
    if face == "bottom":
        return MOUTH if abs(p[0]) < .9 and p[2] < -4.5 else SKIN_DK  # nostrils
    if face == "front":
        if y == -1:
            return SKIN_SH
        return _jit(_mix(SKIN, SKIN_HI, .35 if y == -3 else .15), 6, x, y)
    return skin(face, p, 13)


def paint_nose_tip(face, p, s, t):
    if face == "bottom":
        return SKIN_DK
    return _jit(_mix(SKIN, SKIN_HI, .2), 5, *_cell(p))


def paint_jaw(face, p, s, t):
    x, y, z = _cell(p)
    if face == "top":
        if p[2] < -.3:
            return _jit(TUSK_SH, 8, x)  # the lower teeth along the front
        return _jit(GUMS, 8, x, z)
    if face == "front":
        if y == 1:
            return _jit(_mix(SKIN, SKIN_SH, .35), 5, x)  # the jutting lower lip
        return skin(face, p, 14)
    return skin(face, p, 15)


def paint_tusk(face, p, s, t):
    if face in ("top", "front"):
        return TUSK
    return TUSK_SH


def paint_topknot(face, p, s, t):
    x, y, z = _cell(p)
    return _jit(HAIR_HI if _hash(x, y, z, 31) > .7 else HAIR, 8, x, y, z)


def paint_ear_base(face, p, s, t):
    return skin(face, p, 16)


# The ear, flat: its texels by row (from the top) and column (from the head out), 1 where there is ear
EAR_SHAPE = [
    "11111011",
    "11111100",
    "11110000",
    "11000000",
]


def paint_ear(face, p, s, t):
    """One texel thick, the ear's outline cut out of every face (its top edge, its tip, the lowest row near the head)."""
    i = int(math.floor(p[0] + 1e-6))
    j = int(math.floor(p[1] + 2.5 + 1e-6))
    if face == "top":
        j = 0
    elif face == "bottom":
        j = 3
    elif face in ("left", "right"):
        i = 7 if face == "left" else 0
    i, j = min(7, max(0, i)), min(3, max(0, j))
    if EAR_SHAPE[j][i] != "1":
        return None
    if face not in ("front", "back"):
        return skin(face, p, 30)
    if face == "front":
        # The inside of the ear, pink, inside a rim of skin
        rim = j == 0 or i == 0 or EAR_SHAPE[j][min(7, i + 1)] != "1" or j == 3 or (j + 1 < 4 and EAR_SHAPE[j + 1][i] != "1")
        if not rim:
            return _jit(INNER_EAR if i > 1 else INNER_EAR_DK, 6, i, j)
    return skin(face, p, 17 + j)


def paint_upper_arm(face, p, s, t):
    x, y, z = _cell(p)
    c = skin(face, p, 18)
    if face in ("front", "back", "left", "right") and y >= 3:
        c = _mix(c, SKIN_SH, .25)  # the elbow
    return c


def paint_forearm(face, p, s, t):
    x, y, z = _cell(p)
    if face in ("top", "bottom"):
        return skin(face, p, 19)
    # Cloth wound round it, the turns slanting
    return _jit(WRAP_DK if (y + (x if face in ("front", "back") else z)) % 3 == 0 else WRAP, 7, x, y, z)


def paint_hand(face, p, s, t):
    x, y, z = _cell(p)
    if face == "front":
        if t < .34:
            return _jit(SKIN_HI, 6, x)  # knuckles
        if t > .66:
            return NAIL if (x % 2 == 0) else SKIN_SH  # claws curled under
        return _mix(SKIN, SKIN_SH, .5) if (x + 2) % 1 == 0 and s in (1 / 3, 2 / 3) else skin(face, p, 20)
    if face == "bottom":
        return _jit(SKIN_SH, 6, x, z)
    if face == "left" and t > .3:
        return _jit(_mix(SKIN, SKIN_HI, .2), 5, y, z)
    return skin(face, p, 21)


def paint_thigh(face, p, s, t):
    x, y, z = _cell(p)
    if face == "front" and y >= 3:
        return _jit(SKIN_HI, 6, x, y)  # the knobbly knee
    return skin(face, p, 22)


def paint_shin(face, p, s, t):
    return skin(face, p, 23)


def paint_foot(face, p, s, t):
    x, y, z = _cell(p)
    if face == "bottom":
        return _jit(SOLE, 6, x, z)
    if face == "front":
        if t > .5:
            return NAIL  # toenails
        return _jit(SKIN, 6, x)
    if face == "top":
        if p[2] < -3:
            return _jit(SKIN_SH if (x % 2) else SKIN, 6, x, z)  # the toes, apart
        return skin(face, p, 24)
    return skin(face, p, 25)


def paint_blade(notched):
    def paint(face, p, s, t):
        x, y, z = _cell(p)
        zz = p[2]
        top = p[1] < (-.0 if not notched else 0)  # the upper row of a two-texel blade
        if face in ("left", "right"):
            if notched and top and (_hash(int(math.floor(zz)), 41) < .35 or zz < -7):
                return None  # notches along the back, and the point
            if notched:
                if top:
                    return _jit(STEEL_DK if _hash(int(zz), 43) > .3 else RUST, 6, int(zz))
                return _jit(STEEL_HI if zz < -3 else STEEL, 5, int(zz))
            return _jit(STEEL_HI if face == "left" else STEEL, 4, int(zz))
        if face == "front":
            if notched and top:
                return None
            return STEEL_HI
        if face == "top":
            if notched and _hash(int(math.floor(zz)), 41) < .35:
                return None
            return STEEL_DK
        if face == "bottom":
            return STEEL_HI
        return STEEL_DK
    return paint


def paint_grip(face, p, s, t):
    x, y, z = _cell(p)
    if face == "back":
        return BONE  # the pommel
    return _jit(GRIP if z % 2 else _mix(GRIP, BONE, .35), 6, x, y, z)


def paint_guard(face, p, s, t):
    x, y, z = _cell(p)
    return _jit(RUST if _hash(x, y, z, 51) > .6 else IRON, 6, x, y, z)


def paint_knife_grip(face, p, s, t):
    x, y, z = _cell(p)
    return _jit(CORD if z % 2 else GRIP, 6, x, y, z)


# ------------------------------------------------------------------------------------------------------- the cubes

def _c(origin, size, paint, key=None, grow=0.0, mirror=False):
    return dict(origin=tuple(float(v) for v in origin), size=tuple(int(v) for v in size), paint=paint,
                key=key, grow=grow, mirror=mirror)


def _sole_offset():
    """The foot's origin y in the shin's space that puts its sole exactly on the ground (y = 24) at rest."""
    m = rig.part_matrices()
    shin = m["left_shin"]
    # The shin's y axis is upright at rest (the thigh and shin bows cancel), so a local y maps straight down
    return rig.GROUND_Y - shin[1, 3] - 2.0


FOOT_Y = _sole_offset()

KNIFE = [_c((-.5, -.5, -.5), (1, 1, 2), paint_knife_grip, "knife_grip"),
         _c((-.5, -.5, -4.5), (1, 1, 4), paint_blade(False), "knife_blade")]
FAN_KNIFE = [_c((-.5, -.5, -1.0), (1, 1, 2), paint_knife_grip, "knife_grip"),
             _c((-.5, -.5, -5.0), (1, 1, 4), paint_blade(False), "knife_blade")]


def _mirrored(cubes):
    return [dict(c, mirror=True, origin=(-c["origin"][0] - c["size"][0], c["origin"][1], c["origin"][2])) for c in cubes]


_ARM_UPPER = [_c((-1, -.5, -1), (2, 5, 2), paint_upper_arm, "upper_arm")]
_ARM_FORE = [_c((-1, 0, -1), (2, 5, 2), paint_forearm, "forearm"),
             _c((-1.5, 4.5, -1.5), (3, 3, 3), paint_hand, "hand")]
_LEG = [_c((-1, -.5, -1), (2, 5, 2), paint_thigh, "thigh")]
_SHIN = [_c((-1, 0, -1), (2, 2, 2), paint_shin, "shin"),
         _c((-1.5, FOOT_Y, -4.5), (3, 2, 5), paint_foot, "foot")]
_EAR = [_c((0, -1, -.5), (2, 2, 1), paint_ear_base, "ear_base"),
        _c((0, -2.5, -.5), (8, 4, 1), paint_ear, "ear")]

CUBES = {
    "root": [],
    "hips": [_c((-3, -1.5, -2), (6, 3, 4), paint_pelvis, "pelvis"),
             _c((2.5, -.5, -2.6), (2, 2, 1), paint_pouch, "pouch")],
    "cloth_front": [_c((-2, 0, 0), (4, 5, 0), paint_cloth(1), "cloth_front")],
    "cloth_back": [_c((-2, 0, 0), (4, 5, 0), paint_cloth(2), "cloth_back")],
    "torso": [_c((-3.5, -7, -2), (7, 7, 4), paint_torso, "torso"),
              _c((-2.5, -6.5, 1.5), (5, 3, 1), paint_hunch, "hunch"),
              _c((-2.5, -6.0, -2.8), (1, 1, 1), paint_handle, "handle"),
              _c((-1.0, -4.5, -2.8), (1, 1, 1), paint_handle, "handle"),
              _c((0.5, -3.0, -2.8), (1, 1, 1), paint_handle, "handle")],
    "head": [_c((-4, -6, -3.5), (8, 6, 6), paint_head, "head"),
             _c((-4, -4, -4.5), (8, 1, 1), paint_brow, "brow"),
             _c((-1, -3, -5.5), (2, 3, 2), paint_nose, "nose"),
             _c((-.5, -1.2, -6.2), (1, 1, 1), paint_nose_tip, "nose_tip"),
             _c((-1, -8, -.5), (2, 2, 2), paint_topknot, "topknot"),
             _c((-.5, -7.5, 1.5), (1, 1, 2), paint_topknot, "topknot_tail")],
    "jaw": [_c((-3.5, 1, -1.3), (7, 2, 4), paint_jaw, "jaw"),
            _c((-2.5, 0, -1.8), (1, 1, 1), paint_tusk, "tusk"),
            _c((1.5, 0, -1.8), (1, 1, 1), paint_tusk, "tusk", mirror=True)],
    "left_ear": _EAR,
    "right_ear": _mirrored(_EAR),
    "left_arm": _ARM_UPPER,
    "left_forearm": _ARM_FORE,
    "left_knife": KNIFE,
    "left_fan": [],
    "left_fan_0": FAN_KNIFE,
    "left_fan_1": FAN_KNIFE,
    "left_fan_2": FAN_KNIFE,
    "left_fan_3": FAN_KNIFE,
    "left_fan_4": FAN_KNIFE,
    "right_arm": _mirrored(_ARM_UPPER),
    "right_forearm": _mirrored(_ARM_FORE),
    "dagger": [_c((-.5, -.5, -1), (1, 1, 3), paint_grip, "dagger_grip"),
               _c((-1.5, -.5, -2.5), (3, 1, 1), paint_guard, "dagger_guard"),
               _c((-.5, -1, -7.5), (1, 2, 5), paint_blade(True), "dagger_blade")],
    "left_leg": _LEG,
    "left_shin": _SHIN,
    "right_leg": _mirrored(_LEG),
    "right_shin": _mirrored(_SHIN),
}


def _footprint(size):
    w, h, d = size
    return 2 * d + 2 * w, d + h



# Faces of two cubes on one plane flicker in game: the later cube is grown off them
from coplanar import separate  # noqa: E402
separate(CUBES)

def pack():
    """Gives every texture key a place on the 64 x 64 sheet (tallest first, row by row) and sets each cube's uv."""
    keys = {}
    for lst in CUBES.values():
        for c in lst:
            k = c["key"]
            if k in keys:
                if keys[k] != c["size"]:
                    raise ValueError(f"{k} is used with two sizes")
                continue
            keys[k] = c["size"]
    order = sorted(keys, key=lambda k: (-_footprint(keys[k])[1], -_footprint(keys[k])[0], k))
    places = {}
    x = y = row = 0
    for k in order:
        w, h = _footprint(keys[k])
        if x + w > TEX:
            x, y, row = 0, y + row, 0
        if y + h > TEX:
            raise ValueError("the goblin's texture is full")
        places[k] = (x, y)
        x += w
        row = max(row, h)
    for lst in CUBES.values():
        for c in lst:
            c["uv"] = places[c["key"]]
    return places


def paint_texture():
    """The skin, and the eyes alone."""
    img = np.zeros((TEX, TEX, 4), np.uint8)
    done = set()
    for part, lst in CUBES.items():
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
                        p = f["o"] + s * f["es"] + t * f["et"]
                        col = c["paint"](f["name"], p, s, t)
                        if col is None:
                            continue
                        img[v, u] = (*col[:3], col[3] if len(col) > 3 else 255)
    eyes = np.zeros_like(img)
    mask = np.all(img[:, :, :3] == np.array(EYE, np.uint8), axis=2) & (img[:, :, 3] > 0)
    eyes[mask] = (*EYE_HI, 255)
    return Image.fromarray(img, "RGBA"), Image.fromarray(eyes, "RGBA")


# ------------------------------------------------------------------------------------------------------- the Java

def _f(v):
    s = f"{float(v):.4f}".rstrip("0").rstrip(".")
    if s in ("-0", ""):
        s = "0"
    return s + "F"


def java_mesh():
    lines = []
    for name, spec in rig.SKELETON.items():
        if spec["parent"] is None:
            continue
        cubes = CUBES.get(name, [])
        b = "CubeListBuilder.create()"
        mirror = False
        for c in cubes:
            if c["mirror"] != mirror:
                b += ".mirror()" if c["mirror"] else ".mirror(false)"
                mirror = c["mirror"]
            o, s = c["origin"], c["size"]
            grow = f", new CubeDeformation({_f(c['grow'])})" if c.get("grow") else ""
            b += f".texOffs({c['uv'][0]}, {c['uv'][1]}).addBox({_f(o[0])}, {_f(o[1])}, {_f(o[2])}, {_f(s[0])}, {_f(s[1])}, {_f(s[2])}{grow})"
        if mirror:
            b += ".mirror(false)"
        px, py, pz = spec["pivot"]
        rx, ry, rz = spec["rot"]
        if any(abs(r) > 1e-9 for r in (rx, ry, rz)):
            pose = f"PartPose.offsetAndRotation({_f(px)}, {_f(py)}, {_f(pz)}, {_f(rx)}, {_f(ry)}, {_f(rz)})"
        else:
            pose = f"PartPose.offset({_f(px)}, {_f(py)}, {_f(pz)})"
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
 * The goblin's mesh: its parts, their rest pose (a hunched stance) and their cubes on its 64 x 64 skin. Written by
 * tools/goblin_assets.py from the skeleton in tools/goblin_rig.py; change those, not this.
 */
@SuppressWarnings("unused")
public final class GoblinMesh {{
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArcanesOublies.id("goblin"), "main");

    private GoblinMesh() {{}}

    public static LayerDefinition createBodyLayer() {{
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
{body}
        return LayerDefinition.create(mesh, {TEX}, {TEX});
    }}
}}
"""


def _var(name):
    parts = name.split("_")
    return parts[0] + "".join(p.capitalize() for p in parts[1:])


# ------------------------------------------------------------------------------------------------------- data

# The goblin's voice: vanilla sounds pitched up to its size, each with its subtitle (ModSounds registers the events)
SOUND_EVENTS = {
    "goblin.ambient": [("entity.vindicator.ambient", 1.55), ("entity.witch.ambient", 1.45), ("entity.piglin.ambient", 1.6)],
    "goblin.hurt": [("entity.vindicator.hurt", 1.6), ("entity.piglin.hurt", 1.55)],
    "goblin.death": [("entity.vindicator.death", 1.5), ("entity.piglin.death", 1.45)],
    "goblin.cackle": [("entity.witch.celebrate", 1.5), ("entity.vindicator.celebrate", 1.65)],
    "goblin.snarl": [("entity.piglin.angry", 1.5), ("entity.vindicator.ambient", 1.25)],
    "goblin.draw": [("item.armor.equip_chain", 1.7), ("entity.player.attack.sweep", 2.0)],
}


def _write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)
        f.write("\n")
    print("wrote", os.path.relpath(path))


def write_sounds():
    """Adds the goblin's events to sounds.json, leaving the others there as they are."""
    path = os.path.join(ASSETS, "sounds.json")
    events = {}
    if os.path.exists(path):
        with open(path, encoding="utf-8") as f:
            events = json.load(f)
    for name, sounds in SOUND_EVENTS.items():
        events[name] = {"subtitle": f"subtitles.arcanes_oublies.{name}",
                        "sounds": [{"name": f"minecraft:{s}", "type": "event", "pitch": p} for s, p in sounds]}
    _write_json(path, events)


def write_data():
    _write_json(os.path.join(ASSETS, "models/item/goblin_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})
    # What a goblin drops: the iron of its knives, scraps of its leather, now and then something shiny it stole
    _write_json(os.path.join(DATA, "loot_table/entities/goblin.json"), {
        "type": "minecraft:entity",
        "pools": [
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "minecraft:iron_nugget", "functions": [
                {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 0, "max": 3}},
                {"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting",
                 "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}]}]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "minecraft:leather", "functions": [
                {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}},
                {"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting",
                 "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}]}]},
            {"rolls": 1, "conditions": [{"condition": "minecraft:killed_by_player"},
                                        {"condition": "minecraft:random_chance_with_enchanted_bonus", "enchantment": "minecraft:looting",
                                         "unenchanted_chance": .05, "enchanted_chance": {"type": "minecraft:linear", "base": .07, "per_level_above_first": .02}}],
             "entries": [{"type": "minecraft:item", "name": "minecraft:emerald"}]},
        ],
    })
    # Where goblins live: forests, taigas and swamps, at night or underground (they spawn as monsters do)
    _write_json(os.path.join(DATA, "tags/worldgen/biome/has_goblins.json"), {"values": [
        "#minecraft:is_forest", "#minecraft:is_taiga", "minecraft:swamp", "minecraft:mangrove_swamp", "minecraft:old_growth_birch_forest"]})
    _write_json(os.path.join(DATA, "neoforge/biome_modifier/add_goblins.json"), {
        "type": "neoforge:add_spawns", "biomes": "#arcanes_oublies:has_goblins",
        "spawners": {"type": "arcanes_oublies:goblin", "weight": 40, "minCount": 1, "maxCount": 3}})


# ------------------------------------------------------------------------------------------------------- previews

def preview(out_dir, skin_img):
    os.makedirs(out_dir, exist_ok=True)
    views = [(0, 8, "face"), (35, 15, "3/4"), (90, 5, "left"), (180, 10, "back"), (-35, 30, "above")]
    imgs = [rig.render(CUBES, skin_img, yaw_deg=y, pitch_deg=pt, size=(360, 420)) for y, pt, _ in views]
    knives = {"left_knife": {"visible": True}, "left_arm": {"rot": (-1.6, 0, -.3)}}
    imgs.append(rig.render(CUBES, skin_img, offsets=knives, yaw_deg=40, pitch_deg=10, size=(360, 420)))
    fan = {"left_fan": {"visible": True}, "left_arm": {"rot": (-1.2, .4, 0)}}
    imgs.append(rig.render(CUBES, skin_img, offsets=fan, yaw_deg=-20, pitch_deg=40, size=(360, 420)))
    sheet = rig.contact_sheet(imgs, 4, labels=[v[2] for v in views] + ["knife", "fan"])
    sheet.save(os.path.join(out_dir, "goblin_model.png"))
    big = skin_img.resize((512, 512), Image.NEAREST)
    big.save(os.path.join(out_dir, "goblin_texture.png"))
    print("previews in", out_dir)


def main(preview_dir=None):
    pack()
    skin_img, eyes_img = paint_texture()
    for img, rel in ((skin_img, "textures/entity/goblin.png"), (eyes_img, "textures/entity/goblin_eyes.png")):
        path = os.path.join(ASSETS, rel)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        img.save(path, optimize=True)
        print("wrote", os.path.relpath(path))
    with open(JAVA_OUT, "w", encoding="utf-8") as f:
        f.write(java_mesh())
    print("wrote", os.path.relpath(JAVA_OUT))
    write_sounds()
    write_data()
    low, who = rig.lowest_y(CUBES)
    if abs(low - rig.GROUND_Y) > .01:
        raise SystemExit(f"the goblin's lowest point is at y {low:.3f} ({who}), not on the ground")
    if preview_dir:
        preview(preview_dir, skin_img)


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--preview")
    a = ap.parse_args()
    main(a.preview)
