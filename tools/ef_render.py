#!/usr/bin/env python3
"""Renders an Epic Fight animation the way the game would show it, closely enough to judge a pose: the player's body as
flat-shaded blocks on the biped skeleton (head, two halves of the body, upper and lower arms, thighs and shins) and the
held weapon's own texture, put in the hand exactly as Epic Fight puts it (the hand joint, then its -0.13 shift and -90
degree turn, then the item's vanilla "handheld" third-person transform).

    python3 tools/ef_render.py <animation.json> <out.png> [--item path/to/texture.png] [--left path/to/texture.png]
                               [--frames 8] [--view front|three|side|back|rear]

Each column is a moment of the move (the root motion is left out, as Epic Fight draws it: the body stays put); the
view is from in front at three quarters by default ("rear" is the game's own third-person camera, behind and above).
"""
import argparse
import math
import sys

import numpy as np
from PIL import Image, ImageDraw

import ef_rig as rig

SKIN = (198, 156, 124)
SHIRT = (64, 150, 168)
PANTS = (58, 62, 140)
HAIR = (70, 48, 30)
SHOE = (60, 60, 64)

# (joint, from y, to y, half width x, half depth z, colour): blocks in each joint's own frame (its bone along y)
BLOCKS = [
    ("Torso", -0.05, 0.3, 0.25, 0.125, SHIRT),
    ("Chest", 0.0, 0.4, 0.25, 0.125, SHIRT),
    ("Arm_R", -0.08, 0.32, 0.125, 0.125, SHIRT),
    ("Hand_R", -0.02, 0.38, 0.12, 0.12, SKIN),
    ("Arm_L", -0.08, 0.32, 0.125, 0.125, SHIRT),
    ("Hand_L", -0.02, 0.38, 0.12, 0.12, SKIN),
    ("Thigh_R", 0.0, 0.38, 0.125, 0.125, PANTS),
    ("Leg_R", 0.0, 0.38, 0.12, 0.12, PANTS),
    ("Thigh_L", 0.0, 0.38, 0.125, 0.125, PANTS),
    ("Leg_L", 0.0, 0.38, 0.12, 0.12, PANTS),
    ("Head", 0.0, 0.5, 0.25, 0.25, SKIN),
]


def _handheld(left):
    """Tool joint frame -> the item model's [0, 1] cube, as Epic Fight and the vanilla handheld model do it."""
    def t(x, y, z):
        m = np.eye(4)
        m[:3, 3] = (x, y, z)
        return m

    def r(m3):
        m = np.eye(4)
        m[:3, :3] = m3
        return m
    rot = r(rig.rx(0) @ rig.ry(-90) @ rig.rz(55))
    s = np.diag([0.85, 0.85, 0.85, 1.0])
    return t(0, 0, -0.13) @ r(rig.rx(-90)) @ t(0, 4 / 16, 0.5 / 16) @ rot @ s @ t(-0.5, -0.5, -0.5)


HANDHELD = _handheld(False)


def _box_faces(m, y0, y1, hx, hz):
    corners = []
    for x in (-hx, hx):
        for y in (y0, y1):
            for z in (-hz, hz):
                corners.append((m @ np.array([x, y, z, 1.0]))[:3])
    c = corners
    # Faces as corner indices (x, y, z bits: x*4 + y*2 + z)
    quads = [(0, 1, 3, 2), (4, 6, 7, 5), (0, 4, 5, 1), (2, 3, 7, 6), (0, 2, 6, 4), (1, 5, 7, 3)]
    return [[c[i] for i in q] for q in quads]


def _sprite_quads(m, texture):
    """The item texture's opaque pixels as little squares in world space, with their colours."""
    out = []
    if texture is None:
        return out
    w, h = texture.size
    px = texture.load()
    for j in range(h):
        for i in range(w):
            r, g, b, a = px[i, j]
            if a < 128:
                continue
            x0, x1 = i / w, (i + 1) / w
            y0, y1 = 1 - (j + 1) / h, 1 - j / h
            pts = [(m @ np.array([x, y, 0.5, 1.0]))[:3] for x, y in ((x0, y0), (x1, y0), (x1, y1), (x0, y1))]
            out.append((pts, (r, g, b)))
    return out


#: Where each view's camera looks (model space: x right, y forward, z up), from where it stands
VIEWS = {
    "front": (0.0, -1.0, -0.2),         # before the body, looking at its face
    "three": (-0.64, -0.77, -0.35),     # before it and to its right, a little from above
    "side": (-1.0, 0.0, -0.1),          # from its right, the body facing the right of the picture
    "back": (0.0, 1.0, -0.2),           # from behind
    "rear": (-0.4, 0.92, -0.38),        # from behind and above to the right: the game's third-person camera
}


def view_basis(view):
    """The picture's right and up, and the camera's line of sight (from the camera into the picture)."""
    look = np.array(VIEWS.get(view, VIEWS["three"]), float)
    look /= np.linalg.norm(look)
    right = np.cross(look, [0, 0, 1.0])
    right /= np.linalg.norm(right)
    up = np.cross(right, look)
    return right, up, look


def render_pose(local, size=260, scale=88.0, view="three", item=None, left_item=None, light=(-0.4, 0.5, 0.75)):
    """One frame: an RGBA image of the body and the held items, root motion taken out."""
    w = rig.world(local)
    # Epic Fight draws the body where the entity is: the hips' sideways and forward shift is left out
    off = np.array([w["Root"][0, 3], w["Root"][1, 3], 0.0])
    right, up, toward = view_basis(view)
    light = np.array(light, float)
    light /= np.linalg.norm(light)
    polys = []
    for joint, y0, y1, hx, hz, col in BLOCKS:
        m = w[joint].copy()
        m[:3, 3] -= off
        for face in _box_faces(m, y0, y1, hx, hz):
            n = np.cross(face[1] - face[0], face[2] - face[0])
            if np.linalg.norm(n) < 1e-9:
                continue
            n /= np.linalg.norm(n)
            shade = 0.55 + 0.45 * abs(float(n @ light))
            c = col
            if joint == "Head" and face is not None:
                c = col
            polys.append((face, tuple(int(v * shade) for v in c)))
    # Eyes on the face (the head's front is its -z)
    hm = w["Head"].copy()
    hm[:3, 3] -= off
    for ex in (-0.12, 0.08):
        pts = [(hm @ np.array([x, y, -0.255, 1.0]))[:3] for x, y in ((ex, 0.2), (ex + 0.06, 0.2), (ex + 0.06, 0.27), (ex, 0.27))]
        polys.append((pts, (30, 30, 60)))
    for side, tex in (("R", item), ("L", left_item)):
        if tex is None:
            continue
        m = w["Tool_" + side].copy()
        m[:3, 3] -= off
        for pts, col in _sprite_quads(m @ HANDHELD, tex):
            polys.append((pts, col))
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    def scr(p):
        return (size / 2 + float(p @ right) * scale, size * 0.86 - float(p @ up) * scale)
    # Painter's order: farthest first (the farthest is the furthest along the line of sight)
    polys.sort(key=lambda pc: -float(np.mean([p @ toward for p in pc[0]])))
    for pts, col in polys:
        d.polygon([scr(p) for p in pts], fill=col + (255,))
    return img


def sheet(path, out, item=None, left=None, frames=8, view="three", hits=()):
    tracks = rig.load_json(path)
    end = max(k[-1][0] for k in tracks.values())
    tex = Image.open(item).convert("RGBA") if item else None
    if tex is not None and tex.height > tex.width:
        tex = tex.crop((0, 0, tex.width, tex.width))
    ltex = Image.open(left).convert("RGBA") if left else None
    if ltex is not None and ltex.height > ltex.width:
        ltex = ltex.crop((0, 0, ltex.width, ltex.width))
    size = 260
    views = [view] if view != "both" else ["three", "side"]
    img = Image.new("RGB", (size * frames, (size + 16) * len(views)), (40, 44, 52))
    d = ImageDraw.Draw(img)
    for row, v in enumerate(views):
        for i in range(frames):
            t = end * i / max(1, frames - 1)
            im = render_pose(rig.sample_json(tracks, t), size, view=v, item=tex, left_item=ltex)
            img.paste(im, (i * size, row * (size + 16) + 16), im)
            hot = any(a <= t <= b for a, b in hits)
            d.text((i * size + 4, row * (size + 16) + 2), "%.2fs%s" % (t, " HIT" if hot else ""),
                   fill=(255, 120, 120) if hot else (225, 225, 230))
    img.save(out)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("json")
    ap.add_argument("out")
    ap.add_argument("--item")
    ap.add_argument("--left")
    ap.add_argument("--frames", type=int, default=8)
    ap.add_argument("--view", default="three")
    a = ap.parse_args()
    sheet(a.json, a.out, a.item, a.left, a.frames, a.view)


if __name__ == "__main__":
    sys.exit(main())
