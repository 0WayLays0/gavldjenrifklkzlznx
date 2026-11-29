#!/usr/bin/env python3
"""Draws an Epic Fight animation back as a contact sheet, to check a move before it ships.

    python3 tools/ef_preview.py <animation.json> <out.png> [--weapon blade:1.0|ring:0.22|none] [--hits 0.1-0.2,...]
                                [--left blade:0.8]

It reads the JSON as Epic Fight plays it (each joint blended between its keys with a slerp) and poses the biped
skeleton of ef_rig.py. Each column is a moment of the move; the rows show the body from the front at three quarters,
from its right side and from above, displaced by the move's root motion as the entity would be. The last column draws
the path of the blade's tip over the whole move, the stretches where the blow can land in red.
"""
import argparse
import math
import sys

import numpy as np
from PIL import Image, ImageDraw

import ef_rig as rig

CELL = 220
SCALE = 64.0
BONES = (("Root", "Thigh_R"), ("Thigh_R", "Leg_R"), ("Root", "Thigh_L"), ("Thigh_L", "Leg_L"), ("Root", "Torso"),
         ("Torso", "Chest"), ("Chest", "Head"), ("Chest", "Shoulder_R"), ("Shoulder_R", "Arm_R"), ("Arm_R", "Hand_R"),
         ("Hand_R", "Tool_R"), ("Chest", "Shoulder_L"), ("Shoulder_L", "Arm_L"), ("Arm_L", "Hand_L"),
         ("Hand_L", "Tool_L"))


def views():
    """(name, screen right, screen up) for each row."""
    out = []
    a = math.radians(35)
    look = np.array([math.sin(a), -math.cos(a), 0.0])   # from in front, a little to the body's right
    right = np.cross(look, [0, 0, 1.0])
    out.append(("3/4", -right, np.array([0, 0, 1.0])))
    out.append(("right", np.array([0, 1.0, 0]), np.array([0, 0, 1.0])))
    out.append(("top", np.array([1.0, 0, 0]), np.array([0, 1.0, 0])))
    return out


def joints_at(tracks, t):
    w = rig.world(rig.sample_json(tracks, t))
    pos = {j: w[j][:3, 3] for j in rig.JOINTS}
    pos["Foot_R"] = w["Leg_R"][:3, 3] + w["Leg_R"][:3, 1] * rig.SHIN
    pos["Foot_L"] = w["Leg_L"][:3, 3] + w["Leg_L"][:3, 1] * rig.SHIN
    pos["Crown"] = w["Head"][:3, 3] + w["Head"][:3, 1] * 0.5
    return w, pos


def weapon_points(w, side, spec):
    """Points of the held weapon drawn at Tool_<side>: a blade (grip to tip) or a ring."""
    if not spec or spec == "none":
        return []
    kind, size = spec.split(":")
    size = float(size)
    m = w["Tool_" + side]
    o, x, y, z = m[:3, 3], m[:3, 0], m[:3, 1], m[:3, 2]
    if kind == "blade":
        return [("line", o + z * 0.12, o - z * size, -y)]
    if kind == "ring":
        c = o - z * size * 0.55
        pts = [c + (x * 0 + y * math.cos(a) + z * math.sin(a)) * size for a in np.linspace(0, 2 * math.pi, 25)]
        return [("poly", pts, None)]
    return []


def tip(w, spec, side="R"):
    if not spec or spec == "none":
        return None
    kind, size = spec.split(":")
    m = w["Tool_" + side]
    return m[:3, 3] - m[:3, 2] * float(size)


def draw_cell(d, ox, oy, pos, w, view, weapons, ground=True):
    name, right, up = view

    def scr(p):
        return ox + CELL / 2 + float(p @ right) * SCALE, oy + CELL * (0.82 if name != "top" else 0.5) - float(p @ up) * SCALE

    if ground and name != "top":
        d.line([scr(np.array([-3, -3, 0.0])) if False else (ox + 6, oy + CELL * 0.82), (ox + CELL - 6, oy + CELL * 0.82)],
               fill=(70, 70, 80), width=1)
    for a, b in BONES:
        col = (230, 90, 80) if a.endswith("_R") or b.endswith("_R") else (90, 140, 240) if a.endswith("_L") or b.endswith("_L") else (210, 210, 210)
        d.line([scr(pos[a]), scr(pos[b])], fill=col, width=3)
    d.line([scr(pos["Leg_R"]), scr(pos["Foot_R"])], fill=(230, 90, 80), width=3)
    d.line([scr(pos["Leg_L"]), scr(pos["Foot_L"])], fill=(90, 140, 240), width=3)
    hx, hy = scr((pos["Head"] + pos["Crown"]) / 2)
    d.ellipse([hx - 9, hy - 9, hx + 9, hy + 9], outline=(230, 230, 230), width=2)
    # The face: a dot towards where the head faces
    face = w["Head"][:3, 3] + w["Head"][:3, 1] * 0.25 - w["Head"][:3, 2] * 0.18
    fx, fy = scr(face)
    d.ellipse([fx - 2, fy - 2, fx + 2, fy + 2], fill=(255, 220, 120))
    for side, spec in weapons:
        for item in weapon_points(w, side, spec):
            if item[0] == "line":
                _, a, b, edge = item
                d.line([scr(a), scr(b)], fill=(250, 210, 90), width=3)
                # The edge side, a short tick at the tip
                d.line([scr(b), scr(b + edge * 0.12)], fill=(90, 250, 220), width=2)
            else:
                d.line([scr(p) for p in item[1]], fill=(250, 210, 90), width=2)


def sheet(path, out, weapon="blade:1.0", left=None, hits=(), columns=10):
    tracks = rig.load_json(path)
    end = max(k[-1][0] for k in tracks.values())
    times = [end * i / (columns - 1) for i in range(columns)]
    vs = views()
    img = Image.new("RGB", (CELL * (columns + 1), CELL * len(vs) + 18), (24, 24, 30))
    d = ImageDraw.Draw(img)
    weapons = [("R", weapon)] + ([("L", left)] if left else [])
    for c, t in enumerate(times):
        w, pos = joints_at(tracks, t)
        hot = any(a <= t <= b for a, b in hits)
        for r, v in enumerate(vs):
            draw_cell(d, c * CELL, r * CELL + 18, pos, w, v, weapons)
        d.text((c * CELL + 4, 2), "%.2fs%s" % (t, " HIT" if hot else ""), fill=(255, 120, 120) if hot else (220, 220, 220))
    # The tip's path
    n = 90
    for side, spec in weapons:
        pts = []
        for i in range(n + 1):
            t = end * i / n
            w, pos = joints_at(tracks, t)
            pts.append((t, tip(w, spec, side)))
        for r, v in enumerate(vs):
            name, right, up = v
            ox, oy = columns * CELL, r * CELL + 18

            def scr(p):
                return ox + CELL / 2 + float(p @ right) * SCALE * 0.7, oy + CELL * (0.82 if name != "top" else 0.5) - float(p @ up) * SCALE * 0.7
            for (t0, a), (t1, b) in zip(pts, pts[1:]):
                if a is None or b is None:
                    continue
                hot = any(x <= t0 <= y for x, y in hits)
                col = (255, 70, 70) if hot else (120 + int(120 * t0 / end), 160, 255 - int(120 * t0 / end))
                d.line([scr(a), scr(b)], fill=col, width=3 if hot else 1)
    d.text((columns * CELL + 4, 2), "tip path", fill=(220, 220, 220))
    img.save(out)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("json")
    ap.add_argument("out")
    ap.add_argument("--weapon", default="blade:1.0")
    ap.add_argument("--left", default=None)
    ap.add_argument("--hits", default="")
    ap.add_argument("--columns", type=int, default=10)
    a = ap.parse_args()
    hits = [tuple(float(x) for x in h.split("-")) for h in a.hits.split(",") if h]
    sheet(a.json, a.out, a.weapon, a.left, hits, a.columns)


if __name__ == "__main__":
    sys.exit(main())
