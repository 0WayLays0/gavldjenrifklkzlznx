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
from goblin_assets import _hash, _mix, _jit, _cell, _f, _var, _footprint  # noqa: E402

ROOT = os.path.dirname(HERE)
ASSETS = os.path.join(ROOT, "src/main/resources/assets/arcanes_oublies")
NAME = "umbrelin_fighter"
CLASS = "UmbrelinFighterMesh"
JAVA_OUT = os.path.join(ROOT, f"src/main/java/com/waylays/arcanes/client/model/{CLASS}.java")
TEX = 128

ARMOR = (34, 32, 44)
ARMOR_HI = (84, 80, 104)
ARMOR_DK = (16, 14, 22)
SEAM = (176, 92, 255)
RUNE = (226, 176, 255)
CLOTH = (34, 20, 46)
CLOTH_HI = (62, 40, 84)
FLAME = (172, 90, 255)
FLAME_HI = (236, 196, 255)
HAFT = (40, 30, 46)
BLADE = (58, 46, 78)

GLOW = set()  # colours that burn (drawn again in the glow texture)


def glow(c):
    GLOW.add(tuple(c))
    return c


def shade(c, face, t, k=1.0):
    if face == "top":
        return _mix(c, (255, 255, 255), .12 * k)
    if face == "bottom":
        return _mix(c, (0, 0, 0), .35 * k)
    c = _mix(c, (255, 255, 255), max(0, .18 - t * .5) * k) if t < .35 else _mix(c, (0, 0, 0), (t - .35) * .45 * k)
    return _mix(c, (0, 0, 0), .12 * k) if face == "back" else c


def plate(face, p, salt=0, seam_every=0):
    """Black plate: hammered, its edges catching the light, a seam of violet fire every few texels if asked."""
    x, y, z = _cell(p)
    if seam_every and face in ("front", "back", "left", "right") and y % seam_every == 0:
        return glow(SEAM)
    c = ARMOR_HI if face == "top" else ARMOR_DK if face == "bottom" else ARMOR
    h = _hash(x, y, z, salt)
    if h > .9:
        c = _mix(c, ARMOR_HI, .5)
    elif h < .08:
        c = ARMOR_DK
    return _jit(c, 5, x, y, z, salt)


# ------------------------------------------------------------------------------------------------- painters

def paint_cuirass(face, p, s, t):
    x, y, z = _cell(p)
    if face == "front":
        if x in (-1, 0) and -12 <= y <= -2 and y % 3 != 0:
            return glow(SEAM)  # a burning seam down the breastbone
        if y in (-7,) and abs(x + .5) > 1.5:
            return glow(SEAM)
    if face == "back" and y in (-10, -6):
        return glow(SEAM)
    return plate(face, p, 1)


def paint_chest_plate(face, p, s, t):
    x, y, z = _cell(p)
    if face == "front" and (x + y) % 5 == 0:
        return ARMOR_HI
    return plate(face, p, 2)


def paint_pelvis(face, p, s, t):
    x, y, z = _cell(p)
    if y == -1 and face in ("front", "back", "left", "right"):
        return glow(SEAM) if x in (-1, 0) and face == "front" else _jit((60, 50, 70), 5, x, z)
    return plate(face, p, 3)


def paint_cloth(salt):
    def paint(face, p, s, t):
        x, y, z = _cell(p)
        if face in ("front", "back", "left", "right") and t > .72 and _hash(x, z, salt, int(t * 12)) < (t - .72) * 2.6:
            return None
        if face == "bottom" and _hash(x, z, salt) < .6:
            return None
        if face == "front" and x == 0 and y % 4 == 1 and t < .7:
            return glow(RUNE)  # a rune sewn down the middle
        return _jit(CLOTH_HI if (x + z + salt) % 4 == 0 else CLOTH, 6, x, y, z, salt)
    return paint


def paint_helm(face, p, s, t):
    x, y, z = _cell(p)
    if face == "front" and y == -4 and -3 <= x <= 2:
        return glow(RUNE)  # the visor slit, burning
    if face == "front" and y in (-3, -2) and x in (-1, 0):
        return ARMOR_DK  # breathing holes
    return plate(face, p, 4)


def paint_spike(face, p, s, t):
    x, y, z = _cell(p)
    return ARMOR_HI if face in ("front", "left") else ARMOR


def paint_flame(salt):
    """A tongue of violet fire: cut out of its box, white at its heart."""
    def paint(face, p, s, t):
        x, y, z = _cell(p)
        if face in ("top", "bottom"):
            return None
        u = s if face in ("front", "left") else 1 - s
        # Narrower toward the top (t = 0), flickering at its edges
        half = .15 + .35 * t
        if abs(u - .5) > half or _hash(x, y, salt) < .1:
            return None
        return glow(FLAME_HI) if abs(u - .5) < half * .4 and t > .4 else glow(FLAME)
    return paint


def paint_pauldron(face, p, s, t):
    x, y, z = _cell(p)
    if face in ("front", "back", "left", "right") and y == -1:
        return glow(SEAM)
    return plate(face, p, 5)


def paint_limb(face, p, s, t):
    return plate(face, p, 6)


def paint_gauntlet(face, p, s, t):
    x, y, z = _cell(p)
    if face in ("front", "back", "left", "right") and y == 2:
        return glow(SEAM)
    return plate(face, p, 7)


def paint_haft(face, p, s, t):
    x, y, z = _cell(p)
    if z % 5 == 0:
        return glow(SEAM) if z < -4 else (70, 60, 80)  # bands
    return _jit(HAFT, 5, z)


# The glaive's blade, seen from the side: column 0 is its point (z = -24), row 0 its cutting edge (y = -3.5)
BLADE_SHAPE = [
    "00110000",
    "01111100",
    "11111110",
    "11111111",
    "11111111",
    "01101111",
]


def paint_blade(face, p, s, t):
    x, y, z = _cell(p)
    col = min(7, max(0, int(math.floor(p[2] + 24 + 1e-6))))
    row = min(5, max(0, int(math.floor(p[1] + 3.5 + 1e-6))))
    if face == "top":
        row = 0
    elif face == "bottom":
        row = 5
    if BLADE_SHAPE[row][col] != "1":
        return None
    if face in ("left", "right"):
        if row == 0 or (row > 0 and BLADE_SHAPE[row - 1][col] != "1") or col == 0 or BLADE_SHAPE[row][col - 1] != "1":
            return glow(RUNE)  # the edge, burning
        if row == 3 and col % 2 == 1:
            return glow(SEAM)  # a line of runes along the blade
        return _jit(BLADE, 5, y, z)
    return glow(SEAM)


def paint_guard(face, p, s, t):
    return glow(RUNE) if face in ("left", "right") else ARMOR_HI


def paint_greave(face, p, s, t):
    x, y, z = _cell(p)
    if face == "front" and y == 1:
        return glow(SEAM)
    return plate(face, p, 8)


def paint_sabaton(face, p, s, t):
    return plate(face, p, 9)


# ------------------------------------------------------------------------------------------------- cubes

def _c(origin, size, paint, key, grow=0.0, mirror=False):
    return dict(origin=tuple(float(v) for v in origin), size=tuple(int(v) for v in size), paint=paint, key=key, grow=grow, mirror=mirror)


def _mirrored(cubes):
    return [dict(c, mirror=True, origin=(-c["origin"][0] - c["size"][0], c["origin"][1], c["origin"][2])) for c in cubes]


def _foot_y():
    m = rig.part_matrices()
    return rig.GROUND_Y - m["left_shin"][1, 3] - 2.0


FOOT_Y = _foot_y()

_ARM = [_c((-2, -1, -2), (4, 7, 4), paint_limb, "upper_arm"),
        _c((-3, -2.6, -3), (6, 4, 6), paint_pauldron, "pauldron"),
        _c((1.6, -4.4, -.5), (1, 3, 1), paint_spike, "pauldron_spike"),
        _c((.2, -4, -1.8), (1, 2, 1), paint_spike, "pauldron_spike2")]
_FORE = [_c((-2, 0, -2), (4, 6, 4), paint_gauntlet, "forearm", grow=.2),
         _c((-2.2, 5, -2.4), (4, 2, 4), paint_limb, "fist")]
_LEG = [_c((-2.2, 0, -2.2), (4, 8, 4), paint_limb, "thigh", grow=.2),
        _c((-2.4, 6, -3.2), (5, 3, 1), paint_greave, "knee")]
_SHIN = [_c((-2.2, 0, -2.2), (4, 6, 4), paint_greave, "greave", grow=.2),
         _c((-2.4, FOOT_Y, -4.2), (5, 2, 6), paint_sabaton, "sabaton")]
_FLAME = [_c((-1.5, -7, -1), (3, 7, 1), paint_flame(1), "flame_a"),
          _c((-1, -9, .2), (2, 9, 1), paint_flame(2), "flame_b"),
          _c((-2.2, -5, .8), (3, 5, 1), paint_flame(3), "flame_c")]

CUBES = {
    "root": [],
    "hips": [_c((-4.5, -1, -2.5), (9, 3, 5), paint_pelvis, "pelvis")],
    "tabard_front": [_c((-3, 0, -.5), (6, 10, 1), paint_cloth(1), "tabard_front")],
    "tabard_back": [_c((-3.5, 0, -.5), (7, 11, 1), paint_cloth(2), "tabard_back")],
    "torso": [_c((-4.5, -13, -2.5), (9, 13, 5), paint_cuirass, "cuirass"),
              _c((-4, -12.5, -3.2), (8, 6, 1), paint_chest_plate, "chest_plate"),
              _c((-3.5, -6, -3), (7, 2, 1), paint_chest_plate, "belly_plate"),
              _c((-3, -14, -2), (6, 2, 4), paint_limb, "gorget")],
    "cape": [_c((-5, 0, -.5), (10, 18, 1), paint_cloth(3), "cape"),
             _c((-5.6, 0, .6), (3, 15, 1), paint_cloth(4), "cape_strip_l"),
             _c((2.6, 0, .6), (3, 16, 1), paint_cloth(5), "cape_strip_r")],
    "head": [_c((-4, -9, -4), (8, 9, 8), paint_helm, "helm"),
             _c((-3.6, -6, -4.8), (7, 5, 1), paint_helm, "visor")]
            + [_c((x, -11.5 - (1 if abs(x + .5) < 1.5 else 0), -1), (1, 3, 1), paint_spike, f"crown{i}")
               for i, x in enumerate((-3.5, -1.5, 0, 1.5, 3))],
    "left_flame": _FLAME,
    "right_flame": _mirrored(_FLAME),
    "left_arm": _ARM,
    "left_forearm": _FORE,
    "right_arm": _mirrored(_ARM),
    "right_forearm": _mirrored(_FORE),
    "glaive": [_c((-.5, -.5, -16), (1, 1, 25), paint_haft, "haft"),
               _c((-.6, -3.5, -24), (1, 6, 8), paint_blade, "blade"),
               _c((-.6, -4, -16.6), (1, 8, 1), paint_guard, "guard"),
               _c((-.6, 2.5, -18), (1, 2, 1), paint_guard, "back_spike")],
    "left_leg": _LEG,
    "left_shin": _SHIN,
    "right_leg": _mirrored(_LEG),
    "right_shin": _mirrored(_SHIN),
}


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
                for v in range(int(round(v0)), int(round(v1))):
                    for u in range(int(round(u0)), int(round(u1))):
                        s = (u + .5 - f["uv0"][0]) / f["du"][0]
                        t = (v + .5 - f["uv0"][1]) / f["dv"][1]
                        col = c["paint"](f["name"], f["o"] + s * f["es"] + t * f["et"], s, t)
                        if col is None:
                            continue
                        if tuple(col[:3]) in GLOW:
                            img[v, u] = (*col[:3], 255)
                            lit[v, u] = (*col[:3], 255)
                        else:
                            tt = t if f["name"] in ("front", "back", "left", "right") else .3
                            img[v, u] = (*shade(col[:3], f["name"], tt), 255)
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
