#!/usr/bin/env python3
"""The Umbrelin Fighter's model and skin: a tall knight of shadow in heavy black plate, a crown of spikes on its helm,
a visor slit and the seams of its armour burning violet, violet flames on its shoulders, a ragged cape and tabard, and
a long glaive whose blade and rune ring glow. Original design (inspired by the user's references, copied from nothing).

    python3 tools/umbrelin_fighter_assets.py [--preview DIR]

Writes textures/entity/umbrelin_fighter.png, textures/entity/umbrelin_fighter_glow.png (only what burns, drawn again at
full brightness), the spawn egg's model, its sounds in sounds.json and
src/main/java/com/waylays/arcanes/client/model/UmbrelinFighterMesh.java. Painted texel by texel through the point of
the part each texel lands on, as goblin_assets.py does. Called by gen_assets.py too.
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
import umbrelin_fighter_rig as rig  # noqa: E402
from goblin_assets import _hash, _mix, _jit, _cell, _f, _var, _footprint  # noqa: F401  # noqa: E402

ROOT = os.path.dirname(HERE)
ASSETS = os.path.join(ROOT, "src/main/resources/assets/arcanes_oublies")
NAME = "umbrelin_fighter"
CLASS = "UmbrelinFighterMesh"
JAVA_OUT = os.path.join(ROOT, f"src/main/java/com/waylays/arcanes/client/model/{CLASS}.java")
TEX = 128

ARMOR = (62, 58, 78)
ARMOR_DK = (34, 31, 44)
MAIL = (40, 37, 50)
CLOTH = (30, 20, 44)
CLOTH_HI = (58, 38, 86)
SEAM = (176, 92, 255)
RUNE = (226, 176, 255)
FLAME = (172, 90, 255)
FLAME_HI = (236, 196, 255)
HAFT = (44, 34, 52)
HAFT_BAND = (92, 84, 110)
BLADE = (70, 58, 96)

GLOW = set()  # colours that burn (drawn again in the glow texture, not shaded)


def glow(c):
    GLOW.add(tuple(c))
    return c


# ------------------------------------------------------------------------------------------------- painters
# Each gives the flat colour of a texel (or None for a hole); clean_paint.bevel lights it.


def flat(c):
    def paint(face, p, s, t):
        return c
    return paint


def paint_cuirass(face, p, s, t):
    """Black plate round a dark gambeson that shows down the chest, a rune burning on it."""
    x, y, z = _cell(p)
    if face == "front":
        if -2 <= x <= 1 and -11 <= y <= -2:
            # The rune: a stem, two arms, two roots
            rune = (x in (-1, 0) and -11 <= y <= -3) or (y == -9 and x in (-2, 1)) or (y == -6 and x in (-2, 1)) or (y == -3 and x in (-2, 1))
            return glow(RUNE) if rune else MAIL
    return ARMOR_DK


def paint_cloth(salt):
    def paint(face, p, s, t):
        x, y, z = _cell(p)
        if face in ("front", "back", "left", "right") and t > .7 and _hash(x, z, salt) < (t - .7) * 3.2:
            return None
        if face == "bottom" and _hash(x, z, salt) < .6:
            return None
        if face == "front" and x == 0 and y % 3 == 1 and t < .65:
            return glow(SEAM)
        return CLOTH_HI if t < .15 else CLOTH
    return paint


def paint_helm(face, p, s, t):
    return ARMOR


def paint_visor_glow(face, p, s, t):
    """Behind the grille: violet fire, brightest at the eyes."""
    x, y, z = _cell(p)
    if face == "front":
        return glow(RUNE) if y == -6 else glow(SEAM)
    return ARMOR_DK


def paint_bar(face, p, s, t):
    return ARMOR


def paint_lame(face, p, s, t):
    return ARMOR


def paint_dark(face, p, s, t):
    return ARMOR_DK


def paint_mail(face, p, s, t):
    return MAIL


def paint_flame(salt):
    def paint(face, p, s, t):
        x, y, z = _cell(p)
        if face in ("top", "bottom"):
            return None
        u = s if face in ("front", "left") else 1 - s
        half = .15 + .35 * t
        if abs(u - .5) > half:
            return None
        return glow(FLAME_HI) if abs(u - .5) < half * .4 and t > .4 else glow(FLAME)
    return paint


def paint_gauntlet(face, p, s, t):
    x, y, z = _cell(p)
    if face in ("front", "back", "left", "right") and y == 3:
        return glow(SEAM)
    return ARMOR


def paint_haft(face, p, s, t):
    x, y, z = _cell(p)
    return HAFT_BAND if z % 6 == 0 else HAFT


EDGE_HI = (122, 106, 152)
# The blade's profile, from the guard up to the point: (first slice, last slice, lowest y = the cutting edge, y past
# the back). One cube per run of equal slices, each slice 1 px along the haft (z), the edge curving out into a belly
# and the back sweeping down to meet it at the point.
BLADE_RUNS = [(0, 0, -2, 1), (1, 2, -3, 1), (3, 4, -4, 1), (5, 6, -5, 1), (7, 8, -5, 0), (9, 10, -5, -1), (11, 11, -5, -2),
              (12, 12, -5, -3), (13, 13, -5, -4)]
BLADE_BASE = -19  # z of the first slice (next to the guard); slice d spans z [BLADE_BASE - d, BLADE_BASE - d + 1)
FULLER_Y = -2      # the glowing groove down the middle of the blade


def paint_slice(lo, hi):
    """A run of the blade: the cutting edge (lowest y) burning, a bright bevel above it, dark violet steel, the
    groove down the middle burning, the back dark."""
    def paint(face, p, s, t):
        x, y, z = _cell(p)
        if face == "top":
            return glow(RUNE)
        if face == "bottom":
            return ARMOR_DK
        if y <= lo:
            return glow(RUNE)
        if y == lo + 1:
            return EDGE_HI
        if y == FULLER_Y and lo + 1 < FULLER_Y < hi - 1 and face in ("left", "right"):
            return glow(SEAM)
        if y >= hi - 1:
            return ARMOR_DK
        return BLADE
    return paint


def paint_gem(face, p, s, t):
    return glow(RUNE)


def _glaive():
    """The glaive: a long haft banded in steel with a pommel, a collar and a guard set with a burning gem, a hook on
    the back, and a single curved blade with a burning edge and groove and a raised back of dark steel."""
    out = [_c((-.5, -.5, -16), (1, 1, 25), paint_haft, "haft"),
           _c((-1, -1, 8), (2, 2, 2), paint_lame, "pommel"),
           _c((-1, -1, -17), (2, 2, 2), paint_lame, "collar"),
           _c((-1, -3, -18), (2, 6, 1), paint_lame, "guard"),
           _c((-1.5, -.5, -18), (3, 1, 1), paint_gem, "gem", grow=.05),
           # The hook on the back, near the guard
           _c((-.5, 1, -21), (1, 1, 2), paint_dark, "hook"),
           _c((-.5, 2, -20), (1, 1, 1), paint_dark, "hook_tip")]
    for k, (d0, d1, lo, hi) in enumerate(BLADE_RUNS):
        n = d1 - d0 + 1
        z0 = BLADE_BASE - d1
        out.append(_c((-.5, lo, z0), (1, hi - lo, n), paint_slice(lo, hi), f"blade{k}"))
        if hi - lo >= 3:
            # The raised back, a little thicker than the blade
            out.append(_c((-.5, hi - 1, z0), (1, 1, n), paint_dark, f"spine{k}", grow=.2))
    return out


# ------------------------------------------------------------------------------------------------- cubes

def _c(origin, size, paint, key, grow=0.0, mirror=False):
    return dict(origin=tuple(float(v) for v in origin), size=tuple(int(v) for v in size), paint=paint, key=key, grow=grow, mirror=mirror)


def _mirrored(cubes):
    return [dict(c, mirror=True, origin=(-c["origin"][0] - c["size"][0], c["origin"][1], c["origin"][2])) for c in cubes]


def _foot_y():
    m = rig.part_matrices()
    return rig.GROUND_Y - m["left_shin"][1, 3] - 2.0


FOOT_Y = _foot_y()

# The shoulder: three lames, each lower one wider and further out, a spike on top
_ARM = [_c((-1.8, -1, -1.8), (4, 7, 4), paint_mail, "upper_arm"),
        _c((-2.6, -3.2, -3), (6, 2, 6), paint_lame, "pauldron1"),
        _c((-2.2, -1.4, -3.2), (7, 2, 6), paint_lame, "pauldron2", grow=.05),
        _c((-1.6, .4, -3.2), (7, 2, 6), paint_lame, "pauldron3", grow=.1),
        _c((2.6, -6.2, -.5), (1, 3, 1), paint_bar, "spike1"),
        _c((.6, -5.4, -1.8), (1, 2, 1), paint_bar, "spike2"),
        _c((-2.2, 4.6, -2.4), (4, 2, 5), paint_lame, "elbow")]
_FORE = [_c((-2, 0, -2), (4, 6, 4), paint_gauntlet, "forearm"),
         _c((-2.4, 0, -2.4), (5, 2, 5), paint_lame, "cuff"),
         _c((-2.2, 5, -2.2), (4, 2, 4), paint_lame, "fist")]
_LEG = [_c((-2.2, 0, -2.2), (4, 8, 4), paint_mail, "thigh"),
        _c((-2.5, 1, -2.8), (5, 2, 1), paint_lame, "tasset1"),
        _c((-2.5, 3.2, -2.8), (5, 2, 1), paint_lame, "tasset2"),
        _c((-2.6, 6.4, -3.2), (5, 3, 2), paint_lame, "knee")]
_SHIN = [_c((-2.2, 0, -2.2), (4, 6, 4), paint_dark, "greave"),
         _c((-2.5, 1, -2.5), (5, 1, 5), paint_lame, "band1"),
         _c((-2.5, 3.4, -2.5), (5, 1, 5), paint_lame, "band2"),
         _c((-2.4, FOOT_Y, -4.2), (5, 2, 6), paint_lame, "sabaton")]
_FLAME = [_c((-1.5, -7, -1), (3, 7, 1), paint_flame(1), "flame_a"),
          _c((-1, -9, .2), (2, 9, 1), paint_flame(2), "flame_b")]
# Ribs of plate down each side of the chest
_RIBS = [_c((-4.6, -11.6 + k * 2.3, -2.7), (3, 1, 2), paint_lame, f"rib{k}") for k in range(4)]

CUBES = {
    "root": [],
    "hips": [_c((-4.5, -1, -2.5), (9, 3, 5), paint_dark, "pelvis"),
             _c((-4.8, -1.2, -2.9), (10, 2, 6), paint_lame, "fauld1"),
             _c((-5.1, .6, -3.1), (10, 2, 6), paint_lame, "fauld2", grow=.15)],
    "tabard_front": [_c((-3, 0, -.5), (6, 11, 1), paint_cloth(1), "tabard_front")],
    "tabard_back": [_c((-3.5, 0, -.5), (7, 12, 1), paint_cloth(2), "tabard_back")],
    "torso": [_c((-4, -13, -2), (8, 13, 4), paint_cuirass, "cuirass"),
              _c((-4.6, -13.2, -2.8), (9, 3, 6), paint_lame, "collar"),
              _c((-3, -14.4, -1.8), (6, 2, 4), paint_dark, "gorget")]
             + _RIBS + _mirrored(_RIBS),
    "cape": [_c((-5, 0, -.5), (10, 19, 1), paint_cloth(3), "cape"),
             _c((-5.8, 1, .7), (4, 16, 1), paint_cloth(4), "cape_l"),
             _c((1.8, 1, .7), (4, 17, 1), paint_cloth(5), "cape_r")],
    # The helm: a domed plate, a jutting face plate with a grille of bars in relief and violet fire behind it, cheek
    # guards, a band round the brow, a crown of spires (the two in front tallest) and a ridge from front to back
    "head": [_c((-4, -9, -4), (8, 9, 8), paint_helm, "helm"),
             _c((-3.5, -7.5, -4.6), (7, 6, 1), paint_visor_glow, "visor_glow"),
             _c((-4.4, -8.6, -4.6), (9, 1, 1), paint_lame, "brow"),
             _c((-4.4, -1.6, -4.7), (9, 2, 1), paint_lame, "chin"),
             _c((-4.5, -9.6, -4.5), (9, 1, 9), paint_lame, "crown_band"),
             _c((-.5, -10.4, -4.2), (1, 1, 8), paint_lame, "crest")]
            + [_c((x, -7.5, -5.4), (1, 6, 1), paint_bar, f"grille{i}") for i, x in enumerate((-3.5, -2, -.5, 1, 2.5))]
            + [_c((-4.6, -6, -4.4), (1, 5, 3), paint_lame, "cheek"), _c((3.6, -6, -4.4), (1, 5, 3), paint_lame, "cheek", mirror=True)]
            + [_c((x, -9.6 - h, z), (w, h, 1), paint_bar, f"spire{i}")
               for i, (x, z, w, h) in enumerate(((-2.5, -4.5, 2, 6), (.5, -4.5, 2, 6), (-4.5, -4.5, 1, 4), (3.5, -4.5, 1, 4),
                                                  (-4.5, -1, 1, 3), (3.5, -1, 1, 3), (-4.5, 2.5, 1, 4), (3.5, 2.5, 1, 4),
                                                  (-1.5, 3.5, 3, 3)))]
            + [_c((x, -16.6, -4.5), (1, 1, 1), paint_bar, f"spire_tip{i}") for i, x in enumerate((-2, 1))],
    "left_flame": _FLAME,
    "right_flame": _mirrored(_FLAME),
    "left_arm": _ARM,
    "left_forearm": _FORE,
    "right_arm": _mirrored(_ARM),
    "right_forearm": _mirrored(_FORE),
    "glaive": _glaive(),
    "left_leg": _LEG,
    "left_shin": _SHIN,
    "right_leg": _mirrored(_LEG),
    "right_shin": _mirrored(_SHIN),
}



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
            raise ValueError("the texture is full")
        places[k] = (x, y)
        x += w
        row = max(row, h)
    for lst in CUBES.values():
        for c in lst:
            c["uv"] = places[c["key"]]


def paint_texture():
    from clean_paint import bevel
    img = np.zeros((TEX, TEX, 4), np.uint8)
    lit = np.zeros((TEX, TEX, 4), np.uint8)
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
                us = list(range(int(round(u0)), int(round(u1))))
                vs = list(range(int(round(v0)), int(round(v1))))
                for v in vs:
                    for u in us:
                        s = (u + .5 - f["uv0"][0]) / f["du"][0]
                        t = (v + .5 - f["uv0"][1]) / f["dv"][1]
                        col = c["paint"](f["name"], f["o"] + s * f["es"] + t * f["et"], s, t)
                        if col is None:
                            continue
                        if tuple(col[:3]) in GLOW:
                            img[v, u] = (*col[:3], 255)
                            lit[v, u] = (*col[:3], 255)
                        else:
                            w, h = len(us), len(vs)
                            i = min(w - 1, int(s * w)) if f["name"] not in ("top", "bottom") else min(w - 1, int(s * w))
                            j = min(h - 1, int(t * h))
                            img[v, u] = (*bevel(col[:3], f["name"], i, j, w, h), 255)
    return Image.fromarray(img, "RGBA"), Image.fromarray(lit, "RGBA")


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
 * The Umbrelin Fighter's mesh: its parts, their rest pose and their cubes on its {TEX} x {TEX} skin. Written by
 * tools/{NAME}_assets.py from the skeleton in tools/{NAME}_rig.py; change those, not this.
 */
@SuppressWarnings("unused")
public final class {CLASS} {{
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArcanesOublies.id("{NAME}"), "main");

    private {CLASS}() {{}}

    public static LayerDefinition createBodyLayer() {{
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
{body}
        return LayerDefinition.create(mesh, {TEX}, {TEX});
    }}
}}
"""


SOUND_EVENTS = {
    "umbrelin.ambient": [("entity.warden.ambient", 1.4), ("entity.wither_skeleton.ambient", .7)],
    "umbrelin.hurt": [("entity.wither_skeleton.hurt", .7), ("entity.warden.hurt", 1.3)],
    "umbrelin.death": [("entity.wither_skeleton.death", .6), ("entity.warden.death", 1.3)],
    "umbrelin.dodge": [("entity.enderman.teleport", 1.5), ("entity.phantom.flap", 1.4)],
    "umbrelin.roar": [("entity.warden.roar", 1.5), ("entity.ravager.roar", 1.3)],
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
    _write_json(os.path.join(ASSETS, f"models/item/{NAME}_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})


def preview(out_dir, skin_img):
    os.makedirs(out_dir, exist_ok=True)
    views = [(0, 6, "face"), (35, 12, "3/4"), (90, 4, "side"), (180, 8, "back"), (-40, 28, "above")]
    imgs = [rig.render(CUBES, skin_img, yaw_deg=y, pitch_deg=pt, size=(340, 460)) for y, pt, _ in views]
    rig.contact_sheet(imgs, 5, labels=[v[2] for v in views]).save(os.path.join(out_dir, f"{NAME}_model.png"))
    print("previews in", out_dir)


def main(preview_dir=None):
    pack()
    skin_img, glow_img = paint_texture()
    for img, rel in ((skin_img, f"textures/entity/{NAME}.png"), (glow_img, f"textures/entity/{NAME}_glow.png")):
        path = os.path.join(ASSETS, rel)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        img.save(path, optimize=True)
        print("wrote", os.path.relpath(path))
    with open(JAVA_OUT, "w", encoding="utf-8") as f:
        f.write(java_mesh())
    print("wrote", os.path.relpath(JAVA_OUT))
    write_data()
    low, who = rig.lowest_y(CUBES)
    if abs(low - rig.GROUND_Y) > .05:
        raise SystemExit(f"the lowest point is at y {low:.3f} ({who}), not on the ground")
    if preview_dir:
        preview(preview_dir, skin_img)


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--preview")
    main(ap.parse_args().preview)
