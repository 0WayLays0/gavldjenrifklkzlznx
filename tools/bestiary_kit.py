#!/usr/bin/env python3
"""The bestiary's shared kit: what each of its creatures (tools/bestiary_*.py) is built with.

A creature is a skeleton (``{part: dict(parent, pivot, rot)}``, vanilla ModelPart space: pixels, x to the creature's
left, y down, z to its back, feet on y = 24, facing -Z), its cubes (``{part: [cube]}``, each painted texel by texel by
its own painter, as tools/goblin_assets.py does) and its keyframe clips. From them the kit writes:

- its skin, textures/entity/<name>.png, and what burns in it drawn again at full brightness, <name>_glow.png;
- its mesh, client/model/<Class>Mesh.java (parts, rest pose, cubes, box UV packed on the skin);
- its clips, client/model/<Class>Animations.java (vanilla AnimationDefinitions by name, as the creatures' common model
  plays them: IDLE, CALM, CALM_ARMS, WALK, WALK_BACK, STRAFE_LEFT, STRAFE_RIGHT, RUN, AIR, PREPARE_<move>, <move>,
  CAST, DODGE, HURT, DEATH);
- its spawn egg's item model;
- previews (contact sheets) when asked, drawn by the same software renderer as the Umbrelins'.

Clips are written as key poses: at each key time, a pose ``{part: {"rot": (x, y, z) degrees, "pos": (x, y, z) pixels,
y down}}`` offset from the rest pose; a channel a pose leaves out is at rest there. Original art and motion.
"""
import importlib.util
import json
import math
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
ASSETS = os.path.join(ROOT, "src/main/resources/assets/arcanes_oublies")
MODEL_DIR = os.path.join(ROOT, "src/main/java/com/waylays/arcanes/client/model")
sys.path.insert(0, HERE)
from goblin_assets import _hash, _mix, _jit, _cell, _f, _var, _footprint  # noqa: E402,F401
from clean_paint import bevel  # noqa: E402
from coplanar import separate  # noqa: E402

CAT, LIN = "CATMULLROM", "LINEAR"


def load_rig(skeleton):
    """A private copy of the software renderer, bound to {@code skeleton}."""
    spec = importlib.util.spec_from_file_location("bestiary_rig_%d" % id(skeleton), os.path.join(HERE, "umbrelin_fighter_rig.py"))
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    mod.SKELETON = skeleton
    return mod


# ---------------------------------------------------------------------------------------------------- painting

class Palette:
    """The colours that burn: drawn again in the glow texture, never shaded."""

    def __init__(self):
        self.glow = set()

    def burn(self, c):
        self.glow.add(tuple(c))
        return tuple(c)


def mottled(base, amount=10, salt=0, under=None, over=None):
    """A painter: {@code base} jittered texel by texel, darker underneath ({@code under}), lighter on top ({@code over})."""
    def paint(face, p, s, t):
        x, y, z = _cell(p)
        c = _jit(base, amount, x, y, z, salt)
        if face == "bottom" and under is not None:
            c = _mix(c, under, .5)
        if face == "top" and over is not None:
            c = _mix(c, over, .35)
        return c
    return paint


def scaled(base, dark, salt=0, every=2):
    """Scales: a grid of lighter rims round darker hearts."""
    def paint(face, p, s, t):
        x, y, z = _cell(p)
        a, b = (x + z, y) if face in ("front", "back", "left", "right") else (x, z)
        rim = (a + (b // every) % 2) % every == 0 or b % every == 0
        c = base if rim else dark
        return _jit(c, 8, x, y, z, salt)
    return paint


def striped(a, b, every=2, axis=1, salt=0):
    """Bands of {@code a} and {@code b} along an axis (wraps, leather straps)."""
    def paint(face, p, s, t):
        cell = _cell(p)
        return _jit(a if (cell[axis] // every) % 2 == 0 else b, 7, *cell, salt)
    return paint


def fur(light, dark, salt=0):
    """Fur: streaks running down, lighter at their tips."""
    def paint(face, p, s, t):
        x, y, z = _cell(p)
        streak = _hash(x * 3 + z * 7, salt) < .35
        c = _mix(light, dark, .2 + .5 * _hash(x, z, salt + 1)) if streak else light
        return _jit(c, 12, x, y, z, salt)
    return paint


def metal(base, edge, salt=0):
    """Metal: a bright edge round each face, a little noise."""
    def paint(face, p, s, t):
        x, y, z = _cell(p)
        rim = s < .12 or s > .88 or t < .12 or t > .88
        return _jit(edge if rim else base, 5, x, y, z, salt)
    return paint


def face_with(base, features, salt=0):
    """A painter for a head: {@code base} everywhere, and on its front the features: a list of
    (s0, t0, s1, t1, colour) rectangles in the face's 0 to 1 coordinates (s across from its left as seen, t down)."""
    plain = mottled(base, 8, salt)

    def paint(face, p, s, t):
        if face == "front":
            for s0, t0, s1, t1, c in features:
                if s0 <= s < s1 and t0 <= t < t1:
                    return c
        return plain(face, p, s, t)
    return paint


def _side(face):
    return face in ("front", "back", "left", "right")


def shaded(base, light=None, dark=None, amount=7, salt=0):
    """A painter: lit from above, each side face running from {@code light} at its top to {@code dark} at its foot, a
    fine grain over it; tops lighter, undersides darker."""
    light = light or _mix(base, (255, 255, 255), .12)
    dark = dark or _mix(base, (0, 0, 0), .3)

    def paint(face, p, s, t):
        x, y, z = _cell(p)
        if face == "top":
            c = light
        elif face == "bottom":
            c = dark
        else:
            c = _mix(light, base, min(1, t * 2)) if t < .5 else _mix(base, dark, (t - .5) * 2)
        return _jit(c, amount, x, y, z, salt)
    return paint


def cloth(base, dark=None, trim=None, trim_from=.82, folds=3, salt=0):
    """Cloth: shaded, folds running down it (darker columns), an embroidered trim along its hem."""
    dark = dark or _mix(base, (0, 0, 0), .35)
    under = shaded(base, None, dark, 6, salt)

    def paint(face, p, s, t):
        x, y, z = _cell(p)
        if trim is not None and _side(face) and t >= trim_from:
            return _jit(trim if (x + z + y) % 3 else _mix(trim, (255, 255, 255), .25), 6, x, y, z, salt)
        c = under(face, p, s, t)
        if _side(face):
            col = x if face in ("front", "back") else z
            if _hash(col // max(1, folds), salt + 9) < .35 or col % folds == 0 and _hash(col, salt) < .5:
                c = _mix(c, dark, .45)
        return c
    return paint


def strands(light, mid, dark, salt=0):
    """Hair: strands running down, each its own shade, shining near the top, darker at their tips."""
    def paint(face, p, s, t):
        x, y, z = _cell(p)
        col = (x * 3 + z * 5) if face in ("front", "back", "left", "right") else (x * 3 + z * 7 + y)
        r = _hash(col, salt)
        c = light if r > .62 else (mid if r > .22 else dark)
        if _side(face):
            if t < .2 and r > .3:
                c = _mix(c, (255, 255, 255), .25)
            if t > .8:
                c = _mix(c, dark, .45)
        if face == "bottom":
            c = _mix(c, dark, .5)
        return _jit(c, 5, x, y, z, salt)
    return paint


def engraved(base, hi, lo, salt=0):
    """Gold or bright metal: a gleam along the top edge of each face, shadow at its foot, engraved dots along its middle."""
    def paint(face, p, s, t):
        x, y, z = _cell(p)
        if face == "top" or (_side(face) and t < .2):
            c = hi
        elif face == "bottom" or (_side(face) and t > .8):
            c = lo
        else:
            c = base
            if _side(face) and .4 < t < .6 and (x + z) % 2 == 0:
                c = _mix(base, lo, .5)
        return _jit(c, 4, x, y, z, salt)
    return paint


def pixel_face(rows, legend, rest):
    """A head's painter: its front face drawn texel by texel from {@code rows} (one string a row, one character a
    texel, as seen from the front, its left edge on the creature's right), the characters coloured by
    {@code legend} ('.' or a character not in it: the {@code rest} painter); every other face painted by {@code rest}."""
    h = len(rows)
    w = len(rows[0])

    def paint(face, p, s, t):
        if face == "front":
            i, j = min(w - 1, int(s * w)), min(h - 1, int(t * h))
            ch = rows[j][i]
            if ch in legend:
                return legend[ch]
        return rest(face, p, s, t)
    return paint


# ---------------------------------------------------------------------------------------------------- flat painters
# The Umbrelins' way: each texel a flat colour, the cube's own light (bevel) giving it its volume; details drawn on
# purpose (a line, a seam, a pattern), never random speckle.

def flat(c):
    def paint(face, p, s, t):
        return c
    return paint


def under_shade(top, low, from_t=.68):
    """{@code top} over most of each side face, {@code low} along its foot (a shadow or a darker hem); tops {@code top}."""
    def paint(face, p, s, t):
        if face == "bottom" or (_side(face) and t >= from_t):
            return low
        return top
    return paint


def hemmed(c, hem, from_t=.8, seam=None, seam_every=3):
    """Cloth: {@code c}, a {@code hem} along its foot, and down its front a seam stitched every few texels."""
    def paint(face, p, s, t):
        x, y, z = _cell(p)
        if _side(face) and t >= from_t:
            return hem
        if seam is not None and face == "front" and x == 0 and y % seam_every == 1:
            return seam
        return c
    return paint


def hair_locks(light, shadow, from_t=.62):
    """Hair: light, its locks parted by shadow lines down every third texel, the shadow pooling at their ends."""
    def paint(face, p, s, t):
        x, y, z = _cell(p)
        if face == "bottom" or (_side(face) and t >= from_t):
            return shadow
        col = x if face in ("front", "back", "top") else z
        if _side(face) and col % 3 == 0 and t > .25:
            return shadow
        return light
    return paint


def ringed(c, ring, every=3, axis=2):
    """A haft or a horn: {@code c}, banded with {@code ring} every few texels along {@code axis}."""
    def paint(face, p, s, t):
        return ring if _cell(p)[axis] % every == 0 else c
    return paint


# ---------------------------------------------------------------------------------------------------- hand-painted ramps
# The way of the best creature skins: each material a ramp of a few tones (dark to light), each texel one of them,
# chosen from its light: lit from above, a highlight along each face's top edge and a dark line along its foot, the
# far side a little darker, the material's own drawing (folds, strands, scales, cracks, plates) on top; ordered
# dithering where a gradient falls between two tones; frayed edges cut out (transparent). Nothing random.

BAYER = ((0, 8, 2, 10), (12, 4, 14, 6), (3, 11, 1, 9), (15, 7, 13, 5))
FACE_LIGHT = {"top": 1.2, "bottom": -2.2, "front": 0.0, "back": -.7, "left": -.35, "right": -.15}


def ramp(*colours):
    return [tuple(c) for c in colours]


def make_ramp(base, steps=6, dark=.55, light=.42, hue=None):
    """A ramp from {@code base}: darker tones shifted towards {@code hue} (cool shadows), lighter ones towards white."""
    hue = hue or (20, 16, 40)
    out = []
    mid = (steps - 1) / 2
    for k in range(steps):
        f = (k - mid) / mid
        out.append(_mix(base, hue, -f * dark) if f < 0 else _mix(base, (255, 250, 236), f * light))
    return out


class Painted:
    """A painter that lights itself: {@code level(face, p, s, t, i, j, w, h)} gives a level on its ramp (fractions
    dithered), {@code cut} (optional) says which texels are holes."""

    def __init__(self, tones, base, level=None, cut=None, edges=1.0):
        self.tones, self.base, self.level_fn, self.cut, self.edges = tones, base, level, cut, edges

    def lit(self, face, p, s, t, i, j, w, h):
        if self.cut is not None and self.cut(face, p, s, t, i, j, w, h):
            return None
        lv = self.base + FACE_LIGHT[face]
        if face in ("front", "back", "left", "right"):
            lv += .9 * (.5 - t) * self.edges
            if h > 2 and j == 0:
                lv += 1.0 * self.edges
            if h > 2 and j == h - 1:
                lv -= 1.3 * self.edges
            if w > 2 and i == w - 1:
                lv -= .5 * self.edges
            if w > 2 and i == 0:
                lv += .25 * self.edges
        elif face == "top" and (i in (0, w - 1) or j in (0, h - 1)):
            lv -= .3
        if self.level_fn is not None:
            lv += self.level_fn(face, p, s, t, i, j, w, h)
        k = int(math.floor(lv + .5))
        k = max(0, min(len(self.tones) - 1, k))
        return self.tones[k]

    def __call__(self, face, p, s, t):
        return self.tones[int(self.base)]


def _across(face, p):
    """The texel's place across its face, in part space (x for front/back/top/bottom, z for the sides)."""
    x, y, z = _cell(p)
    return x if face in ("front", "back", "top", "bottom") else z


def p_plain(tones, base=3, edges=1.0):
    return Painted(tones, base, None, None, edges)


def p_cloth(tones, base=3, period=4, amp=.9, ragged=0, salt=0, hem=None, hem_rows=1):
    """Cloth: folds falling down it (a soft wave across, each fold its own depth), darker towards its foot, its hem
    frayed (up to {@code ragged} texels cut out, by column) or trimmed with the {@code hem} ramp level."""
    def level(face, p, s, t, i, j, w, h):
        a = _across(face, p)
        if face not in ("front", "back", "left", "right"):
            return 0.0
        q = (a + int(_hash(salt) * period)) % period
        fold = a // period
        lv = 0.0
        if q == 0:
            lv -= 1.4 * amp                      # the crease between two folds
        elif q == period // 2:
            lv += .9 * amp                       # the crest of a fold
        if _hash(fold, salt + 1) < .35:
            lv -= .5                             # a fold set back
        lv -= .9 * max(0.0, t - .45)
        if hem is not None and j >= h - hem_rows - ragged:
            lv += hem
        return lv

    def cut(face, p, s, t, i, j, w, h):
        if ragged <= 0 or face not in ("front", "back", "left", "right", "bottom"):
            return False
        if face == "bottom":
            return _hash(*_cell(p), salt + 3) < .5
        a = _across(face, p)
        frayed = int(_hash(a, salt + 5) * (ragged + 1))
        return j >= h - frayed
    return Painted(tones, base, level, cut if ragged else None)


def p_hair(tones, base=3, salt=0, ragged=0, sheen=(.18, .34)):
    """Hair or fur: locks running down, each a tone of its own, a band of sheen high up, shadowed between the locks
    and at their tips; the tips frayed by lock."""
    def level(face, p, s, t, i, j, w, h):
        a = _across(face, p)
        if face not in ("front", "back", "left", "right"):
            return (_hash(*_cell(p), salt) - .5) * .8
        lock = _hash(a, salt)
        lv = 0.0
        if lock < .32:
            lv -= 1.7                            # the shadow between two locks
        elif lock > .72:
            lv += .9                             # a lock catching the light
        if sheen[0] <= t <= sheen[1] and lock >= .3:
            lv += 1.1
        if t > .7:
            lv -= (t - .7) * 3.5
        return lv

    def cut(face, p, s, t, i, j, w, h):
        if face == "bottom":
            return _hash(*_cell(p), salt + 3) < .4
        if face not in ("front", "back", "left", "right"):
            return False
        a = _across(face, p)
        return j >= h - int(_hash(a, salt + 6) * (ragged + 1))
    return Painted(tones, base, level, cut if ragged else None)


def p_gold(tones, base=3, salt=0):
    """Gold: a bright bevel, gleams running down it now and then, engraving in the middle of wide faces."""
    def level(face, p, s, t, i, j, w, h):
        a = _across(face, p)
        lv = 0.0
        if face in ("front", "back", "left", "right"):
            if j == 0:
                lv += .9
            if _hash(a, salt) > .78:
                lv += .9
            if w >= 4 and h >= 3 and 0 < j < h - 1 and (a + j) % 4 == 0:
                lv -= 1.1
        return lv
    return Painted(tones, base, level, None, 1.2)


def p_plate(tones, base=3, rivets=False, trim=False, salt=0):
    """Plate (metal, gold, polished horn): a strong bevel (bright top edge, second row lit, dark foot and far edge),
    a line engraved one texel in from its rim, rivets at its corners."""
    def level(face, p, s, t, i, j, w, h):
        lv = 0.0
        if face in ("front", "back", "left", "right"):
            if j == 0:
                lv += .8
            elif j == 1 and h > 3:
                lv += .5
            if trim and w > 4 and h > 4 and (i in (1, w - 2) and 0 < j < h - 1 or j in (1, h - 2) and 0 < i < w - 1):
                lv -= 1.2
            if rivets and w > 3 and h > 3 and (i, j) in ((1, 1), (w - 2, 1), (1, h - 2), (w - 2, h - 2)):
                lv += 1.6
        return lv
    return Painted(tones, base, level, None, 1.3)


def p_scales(tones, base=3, salt=0, size=2):
    """Scales: rows of little plates, each lit at its top and shadowed at its foot, every other row half a scale over."""
    def level(face, p, s, t, i, j, w, h):
        x, y, z = _cell(p)
        a = _across(face, p)
        b = y if face in ("front", "back", "left", "right") else (z if face in ("top", "bottom") else y)
        row = b // size
        col = (a + (row % 2) * (size // 2 or 1)) % size
        k = b % size
        lv = .7 if k == 0 else (-.8 if k == size - 1 else 0)
        if col == 0:
            lv -= .5
        return lv + (_hash(a // size, row, salt) - .5) * .5
    return Painted(tones, base, level)


def p_bone(tones, base=3, salt=0):
    """Bone: pale, cracked here and there (thin dark lines), its crevices dark."""
    def level(face, p, s, t, i, j, w, h):
        x, y, z = _cell(p)
        a = _across(face, p)
        crack = _hash(a // 3, y // 4, salt) < .22 and (a + y) % 3 == 0
        return (-1.6 if crack else 0) + (.4 if (a + 2 * y) % 7 == 0 else 0)
    return Painted(tones, base, level)


def p_skin(tones, base=3, salt=0, lines=None):
    """Skin: smooth, lit from above; {@code lines(face, x, y, z)} gives the creases drawn on it (-1 to darken a
    texel, +1 to light it)."""
    def level(face, p, s, t, i, j, w, h):
        x, y, z = _cell(p)
        return (lines(face, x, y, z) if lines else 0)
    return Painted(tones, base, level, None, .8)


def p_wood(tones, base=3, salt=0, axis=2):
    """Wood: grain along {@code axis}, a knot now and then."""
    def level(face, p, s, t, i, j, w, h):
        c = _cell(p)
        along, across = c[axis], (c[0] + c[1] + c[2] - c[axis])
        lv = -.7 if (across + along // 5) % 2 == 0 else .2
        if _hash(along // 4, across, salt) < .08:
            lv -= 1.2
        return lv
    return Painted(tones, base, level)


def p_strap(tones, base=3, salt=0):
    """Leather: dark edges, a stitched line down its middle."""
    def level(face, p, s, t, i, j, w, h):
        if face in ("front", "back", "left", "right") and h >= 3:
            if j == h // 2 and (i % 2 == 0):
                return 1.2
        return 0
    return Painted(tones, base, level, None, 1.1)


def p_map(tones, rows, legend, rest):
    """A face drawn texel by texel (the front only): {@code rows} as seen from the front, each character a ramp
    level ('0' to '9'), or a colour from {@code legend}; '.' leaves it to {@code rest}."""
    hgt, wid = len(rows), len(rows[0])

    class _Map(Painted):
        def lit(self, face, p, s, t, i, j, w, h):
            if face == "front":
                ch = rows[min(hgt - 1, int(t * hgt))][min(wid - 1, int(s * wid))]
                if ch in legend:
                    return legend[ch]
                if ch.isdigit():
                    return tones[min(len(tones) - 1, int(ch))]
            return rest.lit(face, p, s, t, i, j, w, h)
    return _Map(tones, rest.base)


# ---------------------------------------------------------------------------------------------------- cubes

def cube(origin, size, paint, key, grow=0.0, mirror=False):
    return dict(origin=tuple(float(v) for v in origin), size=tuple(int(v) for v in size), paint=paint, key=key, grow=grow, mirror=mirror)


def mirrored(cubes):
    """The same cubes on the other side (x flipped), sharing their texture."""
    return [dict(c, mirror=True, origin=(-c["origin"][0] - c["size"][0], c["origin"][1], c["origin"][2])) for c in cubes]


class Creature:
    def __init__(self, name, cls, skeleton, cubes, palette, tex=128, center=(0, 6, 0), head_center=None):
        self.name, self.cls, self.skeleton, self.cubes, self.palette, self.tex = name, cls, skeleton, cubes, palette, tex
        self.center = center
        self.head_center = head_center
        self.rig = load_rig(skeleton)
        self.rig.DEFAULT_CENTER = center
        separate(self.cubes)

    # ---------------------------------------------------------------- texture

    def pack(self):
        keys = {}
        for lst in self.cubes.values():
            for c in lst:
                keys.setdefault(c["key"], c["size"])
        order = sorted(keys, key=lambda k: (-_footprint(keys[k])[1], -_footprint(keys[k])[0], k))
        places, x, y, row = {}, 0, 0, 0
        for k in order:
            w, h = _footprint(keys[k])
            if x + w > self.tex:
                x, y, row = 0, y + row, 0
            if y + h > self.tex:
                raise ValueError(f"{self.name}: the texture is full")
            places[k] = (x, y)
            x += w
            row = max(row, h)
        for lst in self.cubes.values():
            for c in lst:
                c["uv"] = places[c["key"]]

    def paint(self):
        img = np.zeros((self.tex, self.tex, 4), np.uint8)
        lit = np.zeros((self.tex, self.tex, 4), np.uint8)
        done = set()
        for lst in self.cubes.values():
            for c in lst:
                if c["mirror"] or c["key"] in done:
                    continue
                done.add(c["key"])
                for f in self.rig.cube_faces(c):
                    u0, v0, u1, v1 = f["rect"]
                    if u1 - u0 < .5 or v1 - v0 < .5:
                        continue
                    us = list(range(int(round(u0)), int(round(u1))))
                    vs = list(range(int(round(v0)), int(round(v1))))
                    for v in vs:
                        for u in us:
                            s = (u + .5 - f["uv0"][0]) / f["du"][0]
                            t = (v + .5 - f["uv0"][1]) / f["dv"][1]
                            w, h = len(us), len(vs)
                            i, j = min(w - 1, int(s * w)), min(h - 1, int(t * h))
                            point = f["o"] + s * f["es"] + t * f["et"]
                            painter = c["paint"]
                            if getattr(painter, "lit", None) is not None:
                                col = painter.lit(f["name"], point, s, t, i, j, w, h)
                            else:
                                col = painter(f["name"], point, s, t)
                            if col is None:
                                continue
                            if tuple(col[:3]) in self.palette.glow:
                                img[v, u] = (*col[:3], 255)
                                lit[v, u] = (*col[:3], 255)
                            elif getattr(painter, "lit", None) is not None:
                                img[v, u] = (*col[:3], 255)
                            else:
                                img[v, u] = (*bevel(col[:3], f["name"], i, j, w, h), 255)
        return Image.fromarray(img, "RGBA"), Image.fromarray(lit, "RGBA")

    # ---------------------------------------------------------------- Java

    def java_mesh(self, doc):
        lines = []
        for name, spec in self.skeleton.items():
            if spec["parent"] is None:
                continue
            b, mirror = "CubeListBuilder.create()", False
            for c in self.cubes.get(name, []):
                if c["mirror"] != mirror:
                    b += ".mirror()" if c["mirror"] else ".mirror(false)"
                    mirror = c["mirror"]
                o, sz = c["origin"], c["size"]
                args = f"{_f(o[0])}, {_f(o[1])}, {_f(o[2])}, {_f(sz[0])}, {_f(sz[1])}, {_f(sz[2])}"
                g = c["grow"]
                if g:
                    if isinstance(g, (tuple, list)):
                        args += f", new CubeDeformation({_f(g[0])}, {_f(g[1])}, {_f(g[2])})"
                    else:
                        args += f", new CubeDeformation({_f(g)})"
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
        cls = self.cls + "Mesh"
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
 * {doc} Its parts, their rest pose and their cubes on its {self.tex} x {self.tex} skin. Written by
 * tools/bestiary_{self.name}.py with tools/bestiary_kit.py; change those, not this.
 */
@SuppressWarnings("unused")
public final class {cls} {{
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArcanesOublies.id("{self.name}"), "main");

    private {cls}() {{}}

    public static LayerDefinition createBodyLayer() {{
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
{body}
        return LayerDefinition.create(mesh, {self.tex}, {self.tex});
    }}
}}
"""

    def build(self, doc, preview_dir=None):
        self.pack()
        skin, lit = self.paint()
        for img, suffix in ((skin, ""), (lit, "_glow")):
            path = os.path.join(ASSETS, f"textures/entity/{self.name}{suffix}.png")
            os.makedirs(os.path.dirname(path), exist_ok=True)
            img.save(path)
            print("wrote", os.path.relpath(path, ROOT))
        path = os.path.join(MODEL_DIR, self.cls + "Mesh.java")
        with open(path, "w", encoding="utf-8") as f:
            f.write(self.java_mesh(doc))
        print("wrote", os.path.relpath(path, ROOT))
        egg = os.path.join(ASSETS, f"models/item/{self.name}_spawn_egg.json")
        with open(egg, "w", encoding="utf-8") as f:
            json.dump({"parent": "minecraft:item/template_spawn_egg"}, f, indent=2)
            f.write("\n")
        if preview_dir:
            os.makedirs(preview_dir, exist_ok=True)
            views = [(0, 6, "face"), (35, 12, "3/4"), (90, 4, "side"), (180, 8, "back"), (-35, 20, "3/4 left")]
            imgs = [self.rig.render(self.cubes, skin, yaw_deg=y, pitch_deg=pt, size=(340, 500)) for y, pt, _ in views]
            if self.head_center is not None:
                for y, pt in ((15, 5), (60, 10)):
                    imgs.append(self.rig.render(self.cubes, skin, yaw_deg=y, pitch_deg=pt, size=(340, 500), center=self.head_center,
                                                scale=500 * .8 / 16))
            self.rig.contact_sheet(imgs, 4, labels=[v[2] for v in views] + ["head", "head 3/4"]).save(
                os.path.join(preview_dir, f"{self.name}_model.png"))
        return skin

    # ---------------------------------------------------------------- clips

    def write_clips(self, clips, doc, walk=(1.0, 1.0), run=(1.0, 1.0), preview_dir=None, skin=None, preview_names=()):
        parts = [p for p in self.skeleton if p != "root"]
        blocks = []
        for c in clips:
            chans = c.channels(parts)
            method = "".join(w.capitalize() for w in c.name.lower().split("_"))
            method = method[0].lower() + method[1:] + "Clip"
            lines = [f"    /** {c.doc} */",
                     f"    public static final AnimationDefinition {c.name} = {method}();",
                     "",
                     f"    private static AnimationDefinition {method}() {{",
                     f"        return AnimationDefinition.Builder.withLength({_fl(c.length)})" + (".looping()" if c.loop else "")]
            for (part, ch), frames in chans.items():
                target = {"rot": "ROTATION", "pos": "POSITION", "scale": "SCALE"}[ch]
                kfs = []
                for t, v, interp in frames:
                    if ch == "rot":
                        vec = f"KeyframeAnimations.degreeVec({_fl(v[0])}, {_fl(v[1])}, {_fl(v[2])})"
                    elif ch == "pos":
                        vec = f"KeyframeAnimations.posVec({_fl(v[0])}, {_fl(-v[1])}, {_fl(v[2])})"
                    else:
                        vec = f"KeyframeAnimations.scaleVec({_fl(v[0])}, {_fl(v[1])}, {_fl(v[2])})"
                    kfs.append(f"                    new Keyframe({_fl(t)}, {vec}, AnimationChannel.Interpolations.{interp})")
                lines.append(f"            .addAnimation(\"{part}\", new AnimationChannel(AnimationChannel.Targets.{target},\n" + ",\n".join(kfs) + "))")
            lines[-1] += "\n            .build();\n    }"
            blocks.append("\n".join(lines))
        body = "\n\n".join(blocks)
        puts = "\n".join(f'        m.put("{c.name}", {c.name});' for c in clips)
        cls = self.cls + "Animations"
        src = f"""package com.waylays.arcanes.client.model;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * {doc} Each clip is an offset from the rest pose of {self.cls}Mesh; {{@link #ALL}} has them by name, as the creatures'
 * common model plays them. Each is built by its own method. Written by tools/bestiary_{self.name}.py with
 * tools/bestiary_kit.py; change those, not this.
 */
public final class {cls} {{
    /** HierarchicalModel.animateWalk's last two arguments for the walk and the run, matched to its steps. */
    public static final float WALK_SPEED = {_fl(walk[0])};
    public static final float WALK_SCALE = {_fl(walk[1])};
    public static final float RUN_SPEED = {_fl(run[0])};
    public static final float RUN_SCALE = {_fl(run[1])};

    private {cls}() {{}}

{body}

    /** Every clip by name, in order (the model plays them by name; the /creature viewer lists them). */
    public static final Map<String, AnimationDefinition> ALL = all();

    private static Map<String, AnimationDefinition> all() {{
        Map<String, AnimationDefinition> m = new LinkedHashMap<>();
{puts}
        return Collections.unmodifiableMap(m);
    }}
}}
"""
        path = os.path.join(MODEL_DIR, cls + ".java")
        with open(path, "w", encoding="utf-8") as f:
            f.write(src)
        print("wrote", os.path.relpath(path, ROOT))
        if preview_dir and skin is not None:
            os.makedirs(preview_dir, exist_ok=True)
            for c in clips:
                if preview_names and c.name not in preview_names:
                    continue
                times = [round(c.length * k / 5, 3) for k in range(6)]
                imgs = [self.rig.render(self.cubes, skin, offsets=c.rig_offsets(t, parts), yaw_deg=40, pitch_deg=12, size=(170, 220), ss=1) for t in times]
                self.rig.contact_sheet(imgs, 6, labels=[f"{t:.2f}" for t in times]).save(os.path.join(preview_dir, f"{self.name}_{c.name.lower()}.png"))


def _fl(v):
    v = round(float(v), 4)
    if abs(v) < 5e-5:
        v = 0.0
    s = f"{v:.4f}".rstrip("0").rstrip(".")
    return (s if s not in ("-0", "") else "0") + "F"


# ---------------------------------------------------------------------------------------------------- clips

def P(**parts):
    """A pose: part=(rx, ry, rz) in degrees, or part=dict(rot=..., pos=...)."""
    out = {}
    for part, v in parts.items():
        out[part] = v if isinstance(v, dict) else {"rot": tuple(v)}
    return out


def merge(*poses):
    out = {}
    for p in poses:
        for part, chans in p.items():
            d = out.setdefault(part, {})
            for ch, v in chans.items():
                if ch in d:
                    d[ch] = tuple(a + b for a, b in zip(d[ch], v))
                else:
                    d[ch] = tuple(v)
    return out


def scale_pose(p, k):
    return {part: {ch: tuple(x * k for x in v) for ch, v in chans.items()} for part, chans in p.items()}


class Clip:
    """A vanilla AnimationDefinition being authored: key poses at times."""

    def __init__(self, name, length, loop=False, doc=""):
        self.name, self.length, self.loop, self.doc = name, float(length), loop, doc
        self.keys = []

    def key(self, t, pose, interp=CAT):
        self.keys.append((round(float(t), 4), pose, interp))
        return self

    def channels(self, parts):
        used = set()
        for _, p, _ in self.keys:
            for part, chans in p.items():
                if part not in parts:
                    raise ValueError(f"{self.name}: no part {part}")
                for ch in chans:
                    used.add((part, ch))
        out = {}
        for part, ch in sorted(used, key=lambda pc: (parts.index(pc[0]), ("rot", "pos", "scale").index(pc[1]))):
            rest = (1., 1., 1.) if ch == "scale" else (0., 0., 0.)
            frames = []
            for t, p, interp in sorted(self.keys, key=lambda k: k[0]):
                frames.append((t, tuple(p.get(part, {}).get(ch, rest)), interp))
            if all(np.allclose(f[1], rest, atol=1e-4) for f in frames):
                continue
            ts = [f[0] for f in frames]
            if any(b <= a for a, b in zip(ts, ts[1:])):
                raise ValueError(f"{self.name}: key times not increasing: {ts}")
            if ts[0] < 0 or ts[-1] > self.length + 1e-6:
                raise ValueError(f"{self.name}: key outside the clip")
            out[(part, ch)] = frames
        return out

    def rig_offsets(self, t, parts):
        """The pose at {@code t} as the preview renderer takes it (radians, rotations ZYX as vanilla)."""
        chans = self.channels(parts)
        out = {}
        for (part, ch), frames in chans.items():
            v = _sample(frames, t)
            d = out.setdefault(part, {})
            if ch == "rot":
                d["rot"] = tuple(math.radians(a) for a in v)
            elif ch == "pos":
                d["pos"] = tuple(v)
            else:
                d["scale"] = tuple(v)
        return out


def _sample(frames, t):
    if t <= frames[0][0]:
        return frames[0][1]
    for (t0, v0, _), (t1, v1, _) in zip(frames, frames[1:]):
        if t0 <= t <= t1:
            k = (t - t0) / max(1e-6, t1 - t0)
            return tuple(a + (b - a) * k for a, b in zip(v0, v1))
    return frames[-1][1]


def loop_clip(name, length, poses, doc):
    """A looping clip through {@code poses} evenly spaced, back to the first."""
    c = Clip(name, length, loop=True, doc=doc)
    n = len(poses)
    for i, p in enumerate(poses):
        c.key(length * i / n, p)
    c.key(length, poses[0])
    return c


def move_clips(move, guard, loaded, hit, after=None, prep_len=.5, hit_len=.45, doc_prep="", doc_hit=""):
    """A move's two clips: its wind-up from guard to loaded, its blow from loaded through hit back to guard."""
    prep = Clip("PREPARE_" + move, prep_len, doc=doc_prep or f"The wind-up of {move.lower().replace('_', ' ')}.")
    prep.key(0, guard).key(prep_len * .7, merge(loaded, scale_pose(merge(loaded, scale_pose(guard, -1)), .08))).key(prep_len, loaded)
    blow = Clip(move, hit_len, doc=doc_hit or f"The blow of {move.lower().replace('_', ' ')}.")
    blow.key(0, loaded).key(hit_len * .3, hit, LIN)
    if after is not None:
        blow.key(hit_len * .6, after)
    blow.key(hit_len, guard)
    return [prep, blow]
