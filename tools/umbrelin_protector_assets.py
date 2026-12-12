#!/usr/bin/env python3
"""The Umbrelin Protector's model and skin: a hooded wraith floating above the ground, its robe of black rags hanging
in strips, its face a void with two burning eyes, a heart of violet fire showing through its chest, violet flames
rising off its shoulders, arms of glowing violet flesh bound in strips of cloth, and a long curved blade of violet
light along each forearm. Original design (inspired by the user's references, copied from nothing).

    python3 tools/umbrelin_protector_assets.py [--preview DIR]

Writes textures/entity/umbrelin_protector.png and its _glow texture, the spawn egg's model and
src/main/java/com/waylays/arcanes/client/model/UmbrelinProtectorMesh.java (its sounds are the Fighter's). Painted texel
by texel through the point of the part each texel lands on, as goblin_assets.py does. Called by gen_assets.py too.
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
import umbrelin_protector_rig as rig  # noqa: E402
from goblin_assets import _hash, _mix, _jit, _cell, _f, _var, _footprint  # noqa: E402

ROOT = os.path.dirname(HERE)
ASSETS = os.path.join(ROOT, "src/main/resources/assets/arcanes_oublies")
NAME = "umbrelin_protector"
CLASS = "UmbrelinProtectorMesh"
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


ROBE = (34, 30, 44)
ROBE_HI = (50, 44, 64)
FLESH = (128, 70, 214)
VEIN = (226, 176, 255)
STRAP = (66, 60, 70)
VOID = (6, 4, 10)

# ------------------------------------------------------------------------------------------------- painters


def rag(salt, ragged=.7):
    """Black rags: streaked lengthwise, their lower ends torn."""
    def paint(face, p, s, t):
        x, y, z = _cell(p)
        if face in ("front", "back", "left", "right") and t > ragged and _hash(x, z, salt, int(t * 14)) < (t - ragged) * 2.4:
            return None
        if face == "bottom" and _hash(x, z, salt) < .7:
            return None
        if face == "top":
            return ROBE
        return ROBE_HI if (x + z + salt) % 5 == 0 else ROBE
    return paint


def paint_torso(face, p, s, t):
    x, y, z = _cell(p)
    if face == "front":
        d = (x + .5) ** 2 + (y + 6.5) ** 2
        if d < 2.5:
            return glow(VEIN)  # the heart of fire
        if d < 7:
            return glow(FLESH)
    return rag(11, 2)(face, p, s, t)


def paint_wrap(face, p, s, t):
    x, y, z = _cell(p)
    return STRAP


def paint_hood(face, p, s, t):
    x, y, z = _cell(p)
    if face == "front":
        # The void under the hood, two eyes burning in it
        if -3 <= x <= 2 and -7 <= y <= -1:
            if y == -4 and x in (-2, 1):
                return glow(VEIN)
            if y in (-5, -3) and x in (-2, 1):
                return glow(FLESH)
            return VOID
    if face == "bottom":
        return VOID
    return ROBE


def paint_hood_tip(face, p, s, t):
    x, y, z = _cell(p)
    return ROBE


def paint_flame(salt):
    def paint(face, p, s, t):
        x, y, z = _cell(p)
        if face in ("top", "bottom"):
            return None
        u = s if face in ("front", "left") else 1 - s
        half = .12 + .38 * t
        if abs(u - .5) > half or _hash(x, y, salt) < .12:
            return None
        return glow(FLAME_HI) if abs(u - .5) < half * .4 and t > .4 else glow(FLAME)
    return paint


def paint_flesh(face, p, s, t):
    """A forearm of glowing violet flesh, a bright vein down its front."""
    if face in ("front", "left") and abs(s - .5) < .2:
        return glow(VEIN)
    return glow(FLESH) if face not in ("back", "bottom") else glow(MASK_DIM)


def paint_claw(face, p, s, t):
    """A long finger ending in a claw: violet flesh, its tip pale."""
    return glow(FLAME_HI) if t > .66 and face != "top" else glow(FLESH)


MASK_DIM = (84, 44, 150)


def paint_mask(face, p, s, t):
    """Inside the hood: darkness, nothing else."""
    return VOID


def paint_rim(face, p, s, t):
    return ROBE_HI


def paint_cowl(face, p, s, t):
    """The hood itself, open in front where the face is (the darkness and the eyes set back inside)."""
    x, y, z = _cell(p)
    if face == "front" and -3 <= x <= 3 and -7 <= y <= -2:
        return None
    return ROBE


def paint_hood_dark(face, p, s, t):
    return ROBE


def paint_seg(face, p, s, t):
    """A piece of an arm blade: violet light, paler toward its outer edge (+x), which is white-hot; the spine darker."""
    if face == "left":
        return glow(FLAME_HI)
    if face == "right":
        return glow(MASK_DIM)
    if face in ("front", "back"):
        u = s if face == "front" else 1 - s
        return glow(VEIN) if u > .66 else glow(FLAME)
    return glow(FLAME)


def paint_bind(face, p, s, t):
    return STRAP


# The blade seen from its flat side: column 0 at the elbow end (y = -3), row 0 on its outer edge (x far from the arm)
BLADE_SHAPE = [
    "000000000001111",
    "000000001111111",
    "000011111111110",
    "011111111111100",
    "111111111110000",
]


def paint_blade(face, p, s, t):
    x, y, z = _cell(p)
    col = min(14, max(0, int(math.floor(p[1] + 3 + 1e-6))))
    row = min(4, max(0, int(math.floor(abs(p[0]) - 0 + 1e-6))))
    row = 4 - row
    if face in ("top", "bottom"):
        return glow(VEIN) if face == "bottom" else None
    if BLADE_SHAPE[row][col] != "1":
        return None
    edge = row == 0 or BLADE_SHAPE[row - 1][col] != "1"
    if face in ("front", "back"):
        return glow(VEIN) if edge else glow(FLAME) if (col + row) % 4 else glow(VEIN)
    return glow(FLAME)


# ------------------------------------------------------------------------------------------------- cubes

def _c(origin, size, paint, key, grow=0.0, mirror=False):
    return dict(origin=tuple(float(v) for v in origin), size=tuple(int(v) for v in size), paint=paint, key=key, grow=grow, mirror=mirror)


def _mirrored(cubes):
    return [dict(c, mirror=True, origin=(-c["origin"][0] - c["size"][0], c["origin"][1], c["origin"][2])) for c in cubes]


_FLAME = [_c((-2, -8, -1), (4, 8, 1), paint_flame(1), "flame_a"),
          _c((-1.5, -10, .2), (3, 10, 1), paint_flame(2), "flame_b"),
          _c((-2.5, -6, .9), (4, 6, 1), paint_flame(3), "flame_c")]
# The arm: a sleeve of black rags to the elbow, the forearm bare violet flesh with one strip bound round it, a long
# hand of three clawed fingers and a thumb
_ARM = [_c((-1.2, -1, -1.2), (2, 7, 2), paint_flesh, "upper_arm"),
        _c((-2, -2, -2), (4, 8, 4), rag(5, .55), "sleeve"),
        _c((-2.3, -2.4, -2.3), (4, 3, 4), rag(6, 2), "shoulder_rag", grow=.3)]
_FORE = [_c((-1, 0, -1), (2, 6, 2), paint_flesh, "forearm"),
         _c((-1.2, 2, -1.2), (2, 1, 2), paint_bind, "wrist_strap", grow=.2),
         _c((-1.3, 5.6, -1.3), (3, 2, 2), paint_flesh, "palm"),
         _c((-1.4, 7.4, -1.6), (1, 3, 1), paint_claw, "finger"),
         _c((-.2, 7.6, -1.7), (1, 4, 1), paint_claw, "finger_long"),
         _c((1, 7.4, -1.6), (1, 3, 1), paint_claw, "finger"),
         _c((-1.6, 6.4, -.2), (1, 2, 1), paint_claw, "thumb")]
# The blade: a thin plane along the outside of the forearm, curving out past the hand
_BLADE = ([_c((-.6, -1.2, -1.2), (2, 3, 2), paint_bind, "bind")]
          + [_c((dx, -2 + k * 2.4, -.5), (w, 3, 1), paint_seg, f"seg{k}")
             for k, (dx, w) in enumerate(((0, 2), (.3, 3), (.8, 4), (1.4, 4), (2.0, 4), (2.6, 3), (3.0, 2), (3.1, 1)))]
          + [_c((-.2, 0, -.5), (1, 9, 1), paint_bind, "spine", grow=.15)])

CUBES = {
    "root": [],
    "hips": [_c((-4, -1, -2.5), (8, 3, 5), rag(1, 2), "waist"),
             _c((-4.2, -.6, -2.7), (8, 1, 5), paint_wrap, "sash", grow=.3)],
    "robe_front": [_c((-4, 0, -.5), (8, 15, 1), rag(2), "robe_front"),
                   _c((-4.6, 0, -1.4), (3, 13, 1), rag(3), "robe_front_l"),
                   _c((1.8, 0, -1.3), (3, 14, 1), rag(4), "robe_front_r"),
                   _c((-1, 0, -1.2), (2, 16, 1), rag(5), "robe_front_m")],
    "robe_back": [_c((-4.5, 0, -.5), (9, 16, 1), rag(6), "robe_back"),
                  _c((-3, 0, .6), (3, 15, 1), rag(7), "robe_back_l"),
                  _c((.6, 0, .7), (3, 14, 1), rag(8), "robe_back_r")],
    "robe_left": [_c((-.5, 0, -2.5), (1, 14, 5), rag(9), "robe_side")],
    "robe_right": [_c((-.5, 0, -2.5), (1, 14, 5), rag(9), "robe_side", mirror=True)],
    "torso": [_c((-4, -12, -2.5), (8, 12, 5), paint_torso, "torso"),
              _c((-4.6, -12.4, -3), (9, 4, 6), rag(10, 2), "mantle"),
              _c((-3, -11, -3.2), (2, 9, 1), paint_wrap, "strap_l"),
              _c((-4, -5, -3.1), (8, 1, 1), paint_wrap, "strap_belt")],
    # The hood: a deep cowl, a thick rim framing the face, a peak leaning forward over it, folds down the back and the
    # sides; inside, a mask of cracked violet crystal set back in the dark
    # The hood: a deep cowl rounded over the top, its tip falling down behind; a thick rim framing the face; folds down
    # the back and the sides; inside, darkness and two burning eyes, set back
    "head": [_c((-4.5, -9, -4.5), (9, 9, 9), paint_cowl, "hood"),
             _c((-3.5, -7.5, -2.5), (7, 7, 1), paint_mask, "mask"),
             _c((-3.6, -9.8, -3.8), (7, 1, 8), paint_hood_dark, "hood_round"),
             _c((-4.9, -9.4, -5.3), (10, 2, 1), paint_rim, "rim_top"),
             _c((-4.9, -7.4, -5.3), (2, 8, 1), paint_rim, "rim_side"),
             _c((2.9, -7.4, -5.3), (2, 8, 1), paint_rim, "rim_side", mirror=True),
             _c((-2.5, -8.6, 4.2), (5, 5, 2), paint_hood_dark, "tip"),
             _c((-1.5, -4.6, 5.4), (3, 4, 1), paint_hood_dark, "tip_end"),
             _c((-4, -4, 4.2), (8, 7, 1), rag(31, .55), "drape_back"),
             _c((-5.2, -5, -2.5), (1, 8, 6), rag(32, .6), "drape_side"),
             _c((4.2, -5, -2.5), (1, 8, 6), rag(32, .6), "drape_side", mirror=True)],
    "left_flame": _FLAME,
    "right_flame": _mirrored(_FLAME),
    "left_arm": _ARM,
    "left_forearm": _FORE,
    "left_blade": _BLADE,
    "right_arm": _mirrored(_ARM),
    "right_forearm": _mirrored(_FORE),
    "right_blade": _mirrored(_BLADE),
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
 * The Umbrelin Protector's mesh: its parts, their rest pose and their cubes on its {TEX} x {TEX} skin. Written by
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
    _write_json(os.path.join(ASSETS, f"models/item/{NAME}_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})
    low, who = rig.lowest_y(CUBES)
    if not rig.GROUND_Y - 3.5 < low < rig.GROUND_Y - .5:
        raise SystemExit(f"the lowest point is at y {low:.3f} ({who}): it should float just above the ground")
    if preview_dir:
        preview(preview_dir, skin_img)


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--preview")
    main(ap.parse_args().preview)
