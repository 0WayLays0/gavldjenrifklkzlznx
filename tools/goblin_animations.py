#!/usr/bin/env python3
"""The goblin's keyframe animations, authored here and written to GoblinAnimations.java (vanilla AnimationDefinition).

    python3 tools/goblin_animations.py [--preview DIR] [--clips IDLE,WALK,...]

Writes src/main/java/com/waylays/arcanes/client/model/GoblinAnimations.java; with --preview, also draws one contact
sheet per clip into DIR (frames every 0.05 s, the goblin from the front at three quarters and from its left side).

Every clip is a list of key poses. A pose maps a part to its offsets from the rest pose: a rotation in degrees (added to
the part's xRot/yRot/zRot), a position in model pixels with Y pointing DOWN as in the mesh (the writer negates y for
KeyframeAnimations.posVec) and a scale. Conventions, from the skeleton in tools/goblin_rig.py: a negative x swings a
hanging limb forward, a positive x leans the torso forward and tips the head down, a positive x opens the jaw; for the
left arm a negative z lifts it out to the side (positive for the right arm); a positive y turns a part toward the
goblin's right. The legs are never posed by hand while a foot is on the ground: `plant` solves the thigh and shin
angles so that each sole stays flat where it stands (or where it steps), whatever the hips do.

The clips are played the vanilla way and summed: IDLE always runs, WALK or RUN is weighted by the walk speed through
animateWalk, one action clip at a time, HURT on top. So IDLE and HURT never touch the hips or legs, and each prepare
clip ends on a held "loaded" pose that its execute clip starts from exactly; execute clips end at rest. The checks at
the end of the run hold the clips to that, to the beat times of the moves and to the ground.
"""
import argparse
import math
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
JAVA_OUT = os.path.join(ROOT, "src/main/java/com/waylays/arcanes/client/model/GoblinAnimations.java")

LIN, CAT = "LINEAR", "CATMULLROM"
GROUND = 24.0
CHANNELS = ("rot", "pos", "scale")

# ---------------------------------------------------------------------------------------------------- skeleton
# part: (parent, pivot relative to the parent in pixels (Y down), rest rotation in radians). Read from goblin_rig.py
# when it is there (it is the single source of truth); this copy of the shared contract is the fallback.
_SPEC_SKELETON = {
    "root": (None, (0, 0, 0), (0, 0, 0)),
    "hips": ("root", (0, 16, 0), (0, 0, 0)),
    "cloth_front": ("hips", (0, .5, -2.3), (0, 0, 0)),
    "cloth_back": ("hips", (0, .5, 2.3), (0, 0, 0)),
    "torso": ("hips", (0, -1, 0), (.30, 0, 0)),
    "head": ("torso", (0, -7, -.5), (-.30, 0, 0)),
    "jaw": ("head", (0, -1, -2.5), (0, 0, 0)),
    "left_ear": ("head", (3.5, -3.5, 0), (0, -.35, -.30)),
    "right_ear": ("head", (-3.5, -3.5, 0), (0, .35, .30)),
    "left_arm": ("torso", (4.5, -6, 0), (-.45, 0, -.10)),
    "left_forearm": ("left_arm", (0, 4, 0), (-.25, 0, 0)),
    "left_knife": ("left_forearm", (0, 6, -.5), (0, 0, 0)),
    "left_fan": ("left_forearm", (0, 6, -.5), (0, 0, 0)),
    "right_arm": ("torso", (-4.5, -6, 0), (-.45, 0, .10)),
    "right_forearm": ("right_arm", (0, 4, 0), (-.25, 0, 0)),
    "dagger": ("right_forearm", (0, 6, 0), (0, 0, 0)),
    "left_leg": ("hips", (2, .5, 0), (0, 0, -.08)),
    "left_shin": ("left_leg", (0, 4, 0), (0, 0, .08)),
    "right_leg": ("hips", (-2, .5, 0), (0, 0, .08)),
    "right_shin": ("right_leg", (0, 4, 0), (0, 0, -.08)),
}

# Rough boxes standing in for the real mesh until goblin_assets.py exists: (part, origin, size, rgb).
_FALLBACK_CUBES = [
    ("hips", (-3, -1.5, -2.5), (6, 3.5, 5), (110, 70, 45)),
    ("cloth_front", (-2, 0, -.3), (4, 4, .6), (120, 50, 40)),
    ("cloth_back", (-2, 0, -.3), (4, 4, .6), (120, 50, 40)),
    ("torso", (-3.5, -7, -2.5), (7, 7, 5), (120, 85, 55)),
    ("head", (-3.5, -6, -3.5), (7, 6, 6.5), (110, 150, 60)),
    ("head", (-1, -3.5, -5.5), (2, 3, 2), (100, 140, 55)),
    ("jaw", (-3, 0, 0), (6, 1.5, 3.5), (95, 130, 50)),
    ("left_ear", (0, -1.5, -.5), (6.5, 3, 1), (120, 160, 70)),
    ("right_ear", (-6.5, -1.5, -.5), (6.5, 3, 1), (120, 160, 70)),
    ("left_arm", (-1, 0, -1), (2, 4, 2), (110, 150, 60)),
    ("left_forearm", (-1, 0, -1), (2, 5, 2), (150, 130, 100)),
    ("left_forearm", (-1.5, 4.5, -1.5), (3, 2.5, 3), (110, 150, 60)),
    ("right_arm", (-1, 0, -1), (2, 4, 2), (110, 150, 60)),
    ("right_forearm", (-1, 0, -1), (2, 5, 2), (150, 130, 100)),
    ("right_forearm", (-1.5, 4.5, -1.5), (3, 2.5, 3), (110, 150, 60)),
    ("dagger", (-.3, -.6, -6), (.6, 1.2, 5), (190, 190, 200)),
    ("dagger", (-.5, -.5, -1), (1, 1, 2.5), (90, 60, 40)),
    ("left_knife", (-.3, -.5, -4), (.6, 1, 4), (200, 200, 210)),
    ("left_leg", (-1.2, 0, -1.2), (2.4, 4, 2.4), (100, 140, 55)),
    ("left_shin", (-1, 0, -1), (2, 3, 2), (100, 140, 55)),
    ("left_shin", (-1.5, 2.513, -3.5), (3, 1, 4.7), (90, 125, 50)),
    ("right_leg", (-1.2, 0, -1.2), (2.4, 4, 2.4), (100, 140, 55)),
    ("right_shin", (-1, 0, -1), (2, 3, 2), (100, 140, 55)),
    ("right_shin", (-1.5, 2.513, -3.5), (3, 1, 4.7), (90, 125, 50)),
]

sys.path.insert(0, HERE)
try:
    import goblin_rig as _rig
except Exception:  # not written yet, or broken: the fallback keeps the keyframes and checks usable
    _rig = None


def _load_skeleton():
    if _rig is not None and hasattr(_rig, "SKELETON"):
        sk = {}
        for name, entry in _rig.SKELETON.items():
            if isinstance(entry, dict):
                sk[name] = (entry.get("parent"), tuple(entry["pivot"]), tuple(entry.get("rot", (0, 0, 0))))
            else:
                sk[name] = (entry[0], tuple(entry[1]), tuple(entry[2]))
        if "root" not in sk:
            sk["root"] = (None, (0, 0, 0), (0, 0, 0))
        return sk
    return dict(_SPEC_SKELETON)


SKELETON = _load_skeleton()
PARTS = [p for p in SKELETON if p != "root"]

# ---------------------------------------------------------------------------------------------------- matrices


def _rx(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])


def _ry(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])


def _rz(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def euler(x, y, z):
    """Vanilla ModelPart rotation: Quaternionf().rotationZYX(z, y, x), i.e. Rz * Ry * Rx (x applied first)."""
    return _rz(z) @ _ry(y) @ _rx(x)


def world_transforms(offsets):
    """Model-space 3x4 transform (R, t) of every part for a pose given as offsets from the rest pose:
    {part: {"rot": degrees, "pos": pixels Y-down, "scale": factors}}. Mirrors ModelPart.translateAndRotate."""
    out = {"root": (np.eye(3), np.zeros(3))}

    def get(part):
        if part in out:
            return out[part]
        parent, pivot, rest = SKELETON[part]
        pr, pt = get(parent)
        o = offsets.get(part, {})
        pos = np.array(pivot, float) + np.array(o.get("pos", (0, 0, 0)), float)
        rot = np.array(rest, float) + np.radians(np.array(o.get("rot", (0, 0, 0)), float))
        scale = np.array(o.get("scale", (1, 1, 1)), float)
        r = pr @ euler(*rot) @ np.diag(scale)
        t = pt + pr @ pos
        out[part] = (r, t)
        return out[part]

    for p in SKELETON:
        get(p)
    return out


def point(part, local, offsets, xf=None):
    r, t = (xf or world_transforms(offsets))[part]
    return t + r @ np.asarray(local, float)

# ---------------------------------------------------------------------------------------------------- mesh boxes


def _load_cubes():
    """{part: [(origin, size)]} of the real mesh (goblin_assets.CUBES, grown boxes) when it exists, else stand-ins."""
    try:
        import goblin_assets as assets
        cubes = {}
        for part, lst in assets.CUBES.items():
            for c in lst:
                g = c.get("grow", 0.0)
                g = np.array(g if isinstance(g, (tuple, list)) else (g, g, g), float)
                cubes.setdefault(part, []).append((tuple(np.array(c["origin"], float) - g),
                                                   tuple(np.array(c["size"], float) + 2 * g)))
        if cubes:
            return cubes, True
    except ImportError:
        pass
    cubes = {}
    for p, o, s, _ in _FALLBACK_CUBES:
        cubes.setdefault(p, []).append((o, s))
    return cubes, False


CUBES, REAL_MESH = _load_cubes()


def _corners(origin, size):
    o, s = np.array(origin, float), np.array(size, float)
    return np.array([o + s * np.array([i, j, k]) for i in (0, 1) for j in (0, 1) for k in (0, 1)])


PART_CORNERS = {p: np.concatenate([_corners(o, s) for o, s in lst]) for p, lst in CUBES.items() if lst}


def part_points(part, xf):
    r, t = xf[part]
    return PART_CORNERS[part] @ r.T + t


def _foot_box(side):
    """The shin's lowest cube (the foot) in shin space: its corners and its sole points (centre, toe edge, heel edge)."""
    shin = side + "_shin"
    boxes = [_corners(o, s) for o, s in CUBES[shin]]
    xf = world_transforms({})
    r, t = xf[shin]
    lowest = max(boxes, key=lambda b: (b @ r.T + t)[:, 1].max())
    sole = lowest[:, 1].max()
    cx = (lowest[:, 0].min() + lowest[:, 0].max()) / 2
    z0, z1 = lowest[:, 2].min(), lowest[:, 2].max()
    return {"corners": lowest, "centre": np.array([cx, sole, (z0 + z1) / 2]),
            "toe": np.array([cx, sole, z0]), "heel": np.array([cx, sole, z1])}


FOOT = {s: _foot_box(s) for s in ("left", "right")}
REST_XF = world_transforms({})
REST_SOLE = {s: {k: point(s + "_shin", FOOT[s][k], {}, REST_XF) for k in ("centre", "toe", "heel")}
             for s in ("left", "right")}


def shin_pitch(side, xf):
    """Forward lean of a shin in degrees (knee ahead of the ankle > 0): the foot's toes-down pitch."""
    d = xf[side + "_shin"][0][:, 1]
    return math.degrees(math.atan2(d[2], d[1]))


def foot_low(side, xf):
    r, t = xf[side + "_shin"]
    return (FOOT[side]["corners"] @ r.T + t)[:, 1].max()


# ---------------------------------------------------------------------------------------------------- poses


def V(x=0., y=0., z=0.):
    return (float(x), float(y), float(z))


def pose(**parts):
    """A pose: part=(x, y, z) is a rotation in degrees; part=dict(rot=..., pos=..., scale=...) for the others."""
    out = {}
    for part, v in parts.items():
        if part not in SKELETON:
            raise KeyError(f"unknown part {part}")
        out[part] = dict(v) if isinstance(v, dict) else {"rot": V(*v)}
        for ch in out[part]:
            out[part][ch] = V(*out[part][ch])
    return out


def merged(*poses_):
    """Sum of poses (rotations and positions add, scales multiply)."""
    out = {}
    for p in poses_:
        for part, chans in p.items():
            dst = out.setdefault(part, {})
            for ch, v in chans.items():
                if ch == "scale":
                    old = dst.get(ch, (1, 1, 1))
                    dst[ch] = V(*(a * b for a, b in zip(old, v)))
                else:
                    old = dst.get(ch, (0, 0, 0))
                    dst[ch] = V(*(a + b for a, b in zip(old, v)))
    return out


def scaled(p, k):
    out = {}
    for part, chans in p.items():
        out[part] = {}
        for ch, v in chans.items():
            out[part][ch] = V(*((1 + (a - 1) * k) if ch == "scale" else a * k for a in v))
    return out


def blend(a, b, k):
    return merged(scaled(a, 1 - k), scaled(b, k))


def _without_legs(p):
    return {k: v for k, v in p.items() if k not in ("left_leg", "left_shin", "right_leg", "right_shin")}

# ---------------------------------------------------------------------------------------------------- leg IK


def chain_transform(part, offsets):
    """World (R, t) of one part, walking only its ancestors (the IK's hot path)."""
    parent, pivot, rest = SKELETON[part]
    if parent is None:
        return np.eye(3), np.zeros(3)
    pr, pt = chain_transform(parent, offsets)
    o = offsets.get(part, {})
    pos = np.array(pivot, float) + np.array(o.get("pos", (0, 0, 0)), float)
    rot = np.array(rest, float) + np.radians(np.array(o.get("rot", (0, 0, 0)), float))
    r = pr @ euler(*rot)
    if "scale" in o:
        r = r @ np.diag(np.array(o["scale"], float))
    return r, pt + pr @ pos


def _leg_pose(p, side, v, yaw):
    p[side + "_leg"] = {"rot": V(v[0], yaw, v[1])}
    p[side + "_shin"] = {"rot": V(v[2], 0, 0)}


def _planar_seed(side, base, local, target):
    """Knee-forward two-bone solution in the leg's side plane (ignoring the small bow of the legs), as the starting
    point of the exact solve so it never flips to a backward knee."""
    leg = side + "_leg"
    rh, th = chain_transform("hips", base)
    q = rh.T @ (np.asarray(target, float) - (th + rh @ np.array(SKELETON[leg][1], float)))
    a = float(np.linalg.norm(SKELETON[side + "_shin"][1]))
    b = math.hypot(local[1], local[2])
    gam = math.atan2(local[2], local[1])
    c = max(1e-6, math.hypot(q[1], q[2]))
    alpha = math.atan2(q[2], q[1])
    cos_a = max(-1.0, min(1.0, (a * a + c * c - b * b) / (2 * a * c)))
    best = None
    for branch in (-1, 1):
        x1 = alpha + branch * math.acos(cos_a)
        psi = math.atan2(q[2] - a * math.sin(x1), q[1] - a * math.cos(x1))
        x2 = (psi - gam - x1 + math.pi) % (2 * math.pi) - math.pi
        if x2 > -0.03 and (best is None or x2 < best[2]):  # the knee bends forward, as little as it can
            best = (x1, 0.0, x2)
    if best is None:
        best = (alpha - math.acos(cos_a), 0.0, 0.0)
    return math.degrees(best[0]), 0.0, math.degrees(best[2])


def _solve_point(side, base, local, target, knee_yaw, guess=None):
    """Thigh (x, z) and shin x offsets in degrees putting the shin-space point `local` on `target` (model space)."""
    shin = side + "_shin"
    o = dict(base)
    if guess is None:
        guess = _planar_seed(side, base, local, target)

    def err(w):
        _leg_pose(o, side, w, knee_yaw)
        r, t = chain_transform(shin, o)
        return t + r @ local - target

    w = np.array(guess[:3], float)
    for _ in range(80):
        e = err(w)
        if np.linalg.norm(e) < 1e-8:
            break
        jac = np.zeros((3, 3))
        for i in range(3):
            dw = np.zeros(3)
            dw[i] = 1e-4
            jac[:, i] = (err(w + dw) - e) / 1e-4
        step = np.linalg.solve(jac.T @ jac + 1e-7 * np.eye(3), -jac.T @ e)
        n = np.linalg.norm(step)
        if n > 15:
            step *= 15 / n
        w = w + step
    return w, float(np.linalg.norm(err(w)))


def _sole_corners(side, o):
    r, t = chain_transform(side + "_shin", o)
    return FOOT[side]["corners"] @ r.T + t


def _grounded_leg(side, base, d, yaw, contact, seed=None):
    """Leg angles for a foot on the ground moved by d (dx, 0, dz) from its rest place."""
    def solve(key, target_shift=0.0, guess=None):
        target = REST_SOLE[side][key] + d - np.array([0, target_shift, 0])
        v, res = _solve_point(side, base, FOOT[side][key], target, yaw, guess)
        o = dict(base)
        _leg_pose(o, side, v, yaw)
        return v, res, shin_pitch_of(side, o), o

    v, res, pitch, o = solve("toe", guess=seed)
    key = "toe"
    if contact == "heel" or (contact == "auto" and pitch < 0):
        v, res, pitch, o = solve("heel", guess=v)
        key = "heel"
        if contact == "auto" and pitch > 0:
            # Between the two: the sole is nearly flat; pin its centre.
            v, res, pitch, o = solve("centre", guess=v)
            key = "centre"
    # Lift the pinned point by however much the lowest corner sinks (a sole rolled or pitched a few degrees).
    shift = 0.0
    for _ in range(6):
        sink = _sole_corners(side, o)[:, 1].max() - GROUND
        if sink <= 1e-5:
            break
        shift += sink
        v, res, pitch, o = solve(key, shift, v)
    return v, res


def plant(p, left=(0, 0, 0), right=(0, 0, 0), knees=0.0, contact="auto", seed=None):
    """Solve both legs of pose `p` for its hips. Each foot is given as its displacement (dx, dy, dz) from where it
    stands at rest (dy < 0 lifts it), or None to keep what the pose says. A grounded foot (dy == 0) pivots on its toe
    edge when the shin leans forward and on its heel when it leans back (`contact` can force "toe" or "heel"), so its
    sole never sinks below y = 24 (the heel or toes lift instead, as a bare foot rolls); a lifted foot puts its sole
    centre on the target. `knees` turns the knees (and toes) outward, in degrees: the goblin squats bow-legged."""
    p = {k: dict(v) for k, v in p.items()}
    base = _without_legs(p)
    for side, d, sign in (("left", left, -1), ("right", right, 1)):
        if d is None:
            continue
        yaw = sign * knees
        d = np.array(d, float)
        if abs(d[1]) > 1e-9:
            v, res = _solve_point(side, base, FOOT[side]["centre"], REST_SOLE[side]["centre"] + d, yaw)
        else:
            v, res = _grounded_leg(side, base, d, yaw, contact,
                                   None if seed is None else (seed[0], sign * -abs(seed[1]), seed[2]))
        if res > 1e-3:
            raise ValueError(f"{side} foot cannot reach {tuple(d)} with hips {p.get('hips')} (miss {res:.3f} px)")
        _leg_pose(p, side, v, yaw)
    return p


def shin_pitch_of(side, o):
    d = chain_transform(side + "_shin", o)[0][:, 1]
    return math.degrees(math.atan2(d[2], d[1]))


def squat(drop, pitch=None, knees=8.0, extra=None, left=(0, 0, 0), right=(0, 0, 0)):
    """A crouch: the hips lowered by `drop` pixels and sat back just as far as the planted feet need for the shins
    to lean `pitch` degrees forward (the foot is one piece with the shin, so its heel lifts by as much: the goblin on the
    balls of its feet). `extra` (a pose; its hips offsets are added) is posed on top before the legs are set. Built in the
    legs' side plane, both legs alike (the bow of the legs and a small sideways shift or roll of the hips are made up for
    by the thighs' roll), then the whole body raised by whatever a sole still sinks, so nothing goes into the ground.
    `knees` is kept for the callers; the legs keep their rest bow."""
    extra = extra or {}
    if pitch is None:
        pitch = min(24.0, 6.0 + 6.0 * drop)
    lam = math.radians(pitch)
    side = "left"
    toe_local = FOOT[side]["toe"]
    toe = REST_SOLE[side]["toe"] + np.array(left, float)
    knee = toe - _rx(lam) @ toe_local
    leg_pivot = np.array(SKELETON["hips"][1], float) + np.array(SKELETON[side + "_leg"][1], float)
    thigh = float(np.linalg.norm(SKELETON[side + "_shin"][1]))
    xh = extra.get("hips", {})
    hx = xh.get("pos", (0, 0, 0))
    dy = knee[1] - (leg_pivot[1] + drop + hx[1])
    if abs(dy) > thigh:
        raise ValueError(f"squat({drop}, {pitch}): the knee cannot reach")
    hip_z = knee[2] + math.sqrt(thigh * thigh - dy * dy)
    phi = math.degrees(math.atan2(knee[2] - hip_z, dy))  # the thigh's swing (negative: forward)
    # Rx(phi) (0, L, 0) = (0, L cos, L sin): sin < 0 puts the knee ahead of the hip
    phi = -abs(phi) if knee[2] < hip_z else abs(phi)
    shin = pitch - phi
    shift = hx[0]
    leg_len = float(np.linalg.norm(np.array(REST_SOLE[side]["toe"]) - leg_pivot))
    roll = math.degrees(math.atan2(shift, max(1.0, leg_len - drop)))
    p = merged({"hips": {"pos": V(0, drop, hip_z - leg_pivot[2])}}, extra)
    p["left_leg"] = {"rot": V(phi, 0, roll)}
    p["left_shin"] = {"rot": V(shin, 0, -roll)}
    p["right_leg"] = {"rot": V(phi, 0, roll)}
    p["right_shin"] = {"rot": V(shin, 0, -roll)}
    # Whatever still sinks (the bow, the roll), the hips are raised by
    xf = world_transforms(p)
    sink = max(foot_low("left", xf), foot_low("right", xf)) - GROUND
    if abs(sink) > 1e-4:
        p = merged(p, {"hips": {"pos": V(0, -sink, 0)}})
    return p


# ---------------------------------------------------------------------------------------------------- clips


class Clip:
    """A vanilla AnimationDefinition being authored: key poses at times, and per-channel tracks."""

    def __init__(self, name, length, loop=False, doc="", beats=()):
        self.name, self.length, self.loop, self.doc, self.beats = name, float(length), loop, doc, tuple(beats)
        self.keys = []      # (t, pose, interp, {part: interp})
        self.tracks = {}    # (part, channel) -> [(t, vec, interp)]

    def key(self, t, p, interp=CAT, **per_part):
        self.keys.append((round(float(t), 4), p, interp, per_part))
        return self

    def track(self, part, channel, frames):
        self.tracks[(part, channel)] = [(round(float(t), 4), V(*v), i) for t, v, i in frames]
        return self

    def channels(self):
        """{(part, channel): [(t, vec, interp)]} as written to Java: every key pose keys every channel the clip's poses
        use (a channel a pose leaves out is at rest there); channels that never leave rest are dropped."""
        used = set()
        for _, p, _, _ in self.keys:
            for part, chans in p.items():
                for ch in chans:
                    used.add((part, ch))
        out = {}
        for part, ch in sorted(used, key=lambda pc: (PARTS.index(pc[0]), CHANNELS.index(pc[1]))):
            if (part, ch) in self.tracks:
                raise ValueError(f"{self.name}: {part}.{ch} is both keyed and tracked")
            rest = (1., 1., 1.) if ch == "scale" else (0., 0., 0.)
            frames = []
            for t, p, interp, per_part in sorted(self.keys, key=lambda k: k[0]):
                v = p.get(part, {}).get(ch, rest)
                frames.append((t, V(*v), per_part.get(part, interp)))
            if all(np.allclose(f[1], rest, atol=1e-4) for f in frames):
                continue
            out[(part, ch)] = frames
        out.update(self.tracks)
        for (part, ch), frames in out.items():
            ts = [f[0] for f in frames]
            if any(b <= a for a, b in zip(ts, ts[1:])):
                raise ValueError(f"{self.name}: {part}.{ch} keyframe times not increasing: {ts}")
            if ts[0] < 0 or ts[-1] > self.length + 1e-6:
                raise ValueError(f"{self.name}: {part}.{ch} keyframe outside the clip")
        return out


def _catmullrom(t, p0, p1, p2, p3):
    return .5 * (2 * p1 + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t + (-p0 + 3 * p1 - 3 * p2 + p3) * t ** 3)


def sample_channel(frames, t):
    """KeyframeAnimations.animate for one channel at clip time t (already wrapped for loops)."""
    n = len(frames)
    idx = n
    for k in range(n):
        if t <= frames[k][0]:
            idx = k
            break
    i = max(0, idx - 1)
    j = min(n - 1, i + 1)
    f1 = t - frames[i][0]
    f2 = min(max(f1 / (frames[j][0] - frames[i][0]), 0.), 1.) if j != i else 0.
    a, b = np.array(frames[i][1]), np.array(frames[j][1])
    if frames[j][2] == LIN:
        return a + (b - a) * f2
    p0 = np.array(frames[max(0, i - 1)][1])
    p3 = np.array(frames[min(n - 1, j + 1)][1])
    return _catmullrom(f2, p0, a, b, p3)


def sample(channels, t, length=None, loop=False, weight=1.0):
    """The offsets of every part at time t, the way vanilla applies them (scale channels as offsets from 1)."""
    if loop and length:
        t = t % length
    out = {}
    for (part, ch), frames in channels.items():
        v = sample_channel(frames, t)
        if ch == "scale":
            v = 1 + (v - 1) * weight
        else:
            v = v * weight
        out.setdefault(part, {})[ch] = v
    return out


def add_offsets(*offs):
    out = {}
    for o in offs:
        for part, chans in o.items():
            dst = out.setdefault(part, {})
            for ch, v in chans.items():
                if ch == "scale":
                    dst[ch] = dst.get(ch, np.ones(3)) + (np.array(v) - 1)
                else:
                    dst[ch] = dst.get(ch, np.zeros(3)) + np.array(v)
    return out


def to_rig(offsets):
    """Offsets as sampled (degrees, pixels, scale factors) in goblin_rig's form (radians, pixels, scale - 1)."""
    out = {}
    for part, chans in offsets.items():
        o = {}
        if "rot" in chans:
            o["rot"] = tuple(np.radians(np.array(chans["rot"], float)))
        if "pos" in chans:
            o["pos"] = tuple(np.array(chans["pos"], float))
        if "scale" in chans:
            o["scale"] = tuple(np.array(chans["scale"], float) - 1)
        out[part] = o
    return out


# ---------------------------------------------------------------------------------------------------- the poses
# Upper-body poses (no legs: the legs are solved by plant/squat so the feet stay where they stand). Degrees.

# The dagger drawn back to strike: the right shoulder turned away, the blade along the forearm pointing ahead
STRIKE_LOADED = pose(torso=(8, 16, 0), head=(-6, -14, 0), right_arm=(42, 0, 16), right_forearm=(-72, 0, 0),
                     left_arm=(-28, 0, -12), left_forearm=(-15, 0, 0), jaw=(10, 0, 0))
# The blade driven forward at the prey's middle
STRIKE_JAB = pose(torso=(16, -22, 0), head=(-12, 18, 0), right_arm=(-86, 0, 4), right_forearm=(-6, 0, 0), dagger=(82, 0, 0),
                  left_arm=(20, 0, -18), left_forearm=(-25, 0, 0), jaw=(4, 0, 0))

# Crouched, the dagger pulled back to the hip, the free hand out ahead to grab
STABS_LOADED = pose(torso=(20, 12, 0), head=(-20, -10, 0), right_arm=(32, 0, 12), right_forearm=(-96, 0, 0),
                    left_arm=(-58, 0, -14), left_forearm=(-22, 0, 0), jaw=(8, 0, 0),
                    left_ear=(0, -12, 8), right_ear=(0, 12, -8))
STABS_RETRACT = pose(torso=(20, 8, 0), head=(-20, -6, 0), right_arm=(12, 0, 10), right_forearm=(-88, 0, 0), dagger=(20, 0, 0),
                     left_arm=(-50, 0, -14), left_forearm=(-26, 0, 0), jaw=(6, 0, 0))
STABS_JAB = pose(torso=(22, -16, 0), head=(-22, 12, 0), right_arm=(-80, 0, 4), right_forearm=(-10, 0, 0), dagger=(80, 0, 0),
                 left_arm=(-30, 0, -16), left_forearm=(-30, 0, 0), jaw=(14, 0, 0))
# The third, a step in and up at the throat
STABS_THROAT = pose(torso=(10, -24, 0), head=(-14, 18, 0), right_arm=(-112, 0, 2), right_forearm=(-4, 0, 0), dagger=(84, 0, 0),
                    left_arm=(-10, 0, -22), left_forearm=(-35, 0, 0), jaw=(18, 0, 0))

# The left hand at the bandolier on the right of the chest, drawing a knife
DRAW = pose(torso=(6, -10, 0), head=(-6, 8, 0), left_arm=(-48, 0, 38), left_forearm=(-96, 0, 0), right_arm=(-12, 0, 8),
            right_forearm=(-30, 0, 0))
# The knife cocked back overhead, the body twisted, the other arm pointing the way
THROW_LOADED = pose(torso=(-4, -26, 0), head=(4, 24, 0), left_arm=(-165, 0, -18), left_forearm=(-75, 0, 0),
                    right_arm=(-48, 0, 20), right_forearm=(-20, 0, 0), jaw=(6, 0, 0))
THROW_WHIP = pose(torso=(10, -4, 0), head=(-6, 4, 0), left_arm=(-122, 0, -8), left_forearm=(-32, 0, 0),
                  right_arm=(-20, 0, 18), right_forearm=(-25, 0, 0), jaw=(12, 0, 0))
THROW_FOLLOW = pose(torso=(22, 20, 0), head=(-18, -16, 0), left_arm=(-58, 0, 14), left_forearm=(-6, 0, 0),
                    right_arm=(18, 0, 14), right_forearm=(-30, 0, 0), jaw=(14, 0, 0))

# Low, the fan of knives held across the chest to the right, the body wound up
FAN_LOADED = pose(torso=(20, 26, 0), head=(-18, -22, 0), left_arm=(-72, 0, 56), left_forearm=(-32, 0, 0),
                  right_arm=(22, 0, 26), right_forearm=(-50, 0, 0), jaw=(8, 0, 0), left_ear=(0, -10, 6), right_ear=(0, 10, -6))
FAN_MID = pose(torso=(18, 0, 0), head=(-16, 0, 0), left_arm=(-88, 0, 4), left_forearm=(-14, 0, 0),
               right_arm=(14, 0, 22), right_forearm=(-45, 0, 0), jaw=(16, 0, 0))
FAN_SWEPT = pose(torso=(16, -26, 0), head=(-14, 22, 0), left_arm=(-78, 0, -58), left_forearm=(-6, 0, 0),
                 right_arm=(10, 0, 18), right_forearm=(-40, 0, 0), jaw=(20, 0, 0))

# Very low, the knife held back low for an underhand flick at the feet
PIN_LOADED = pose(torso=(24, -14, 0), head=(-22, 12, 0), left_arm=(40, 0, -18), left_forearm=(-40, 0, 0),
                  right_arm=(-30, 0, 16), right_forearm=(-30, 0, 0), jaw=(6, 0, 0))
PIN_FLICK = pose(torso=(22, 10, 0), head=(-20, -8, 0), left_arm=(-58, 0, 6), left_forearm=(-24, 0, 0),
                 right_arm=(8, 0, 16), right_forearm=(-30, 0, 0), jaw=(10, 0, 0))

# Hunched and shifty, eyes darting aside, the dagger low
FLANK_SHIFT = pose(torso=(22, 10, -6), head=(-14, 30, 0), right_arm=(16, 0, 10), right_forearm=(-55, 0, 0),
                   left_arm=(-16, 0, -20), left_forearm=(-20, 0, 0), left_ear=(0, -14, 10), right_ear=(0, 14, -10))
FLANK_LOADED = pose(torso=(26, -6, 4), head=(-22, -18, 0), right_arm=(24, 0, 14), right_forearm=(-64, 0, 0),
                    left_arm=(-22, 0, -24), left_forearm=(-24, 0, 0), jaw=(10, 0, 0), left_ear=(0, -18, 12), right_ear=(0, 18, -12))
FLANK_STAB = pose(torso=(20, -22, 0), head=(-14, 18, 0), right_arm=(-96, 0, 6), right_forearm=(-10, 0, 0), dagger=(82, 0, 0),
                  left_arm=(18, 0, -22), left_forearm=(-30, 0, 0), jaw=(18, 0, 0))

# Crouched to spring, arms back
EVADE_LOADED = pose(torso=(24, 0, 0), head=(-22, 0, 0), left_arm=(22, 0, -18), left_forearm=(-42, 0, 0),
                    right_arm=(22, 0, 18), right_forearm=(-42, 0, 0), left_ear=(0, -16, 10), right_ear=(0, 16, -10))
# In the air, tucked: knees up, arms forward, leaning back
EVADE_TUCK = merged(pose(torso=(-8, 0, 0), head=(4, 0, 0), left_arm=(-50, 0, -20), left_forearm=(-30, 0, 0),
                         right_arm=(-50, 0, 20), right_forearm=(-30, 0, 0), jaw=(12, 0, 0),
                         left_ear=(0, -22, 14), right_ear=(0, 22, -14),
                         left_leg=(-62, 0, -6), left_shin=(78, 0, 0), right_leg=(-62, 0, 6), right_shin=(78, 0, 0)),
                    {"hips": {"rot": V(-10, 0, 0), "pos": V(0, -1.0, 0)}})


def _pitch(drop, pitch):
    return min(24.0, 6.0 + 6.0 * drop) if pitch is None else pitch


def _cloth(drop):
    """The loincloth's flaps lifted by the thighs as the goblin crouches (the front over the knees, the back out behind)."""
    if drop <= 0:
        return {}
    return pose(cloth_front=(-min(70, drop * 16), 0, 0), cloth_back=(min(55, drop * 12), 0, 0))


def crouch(drop, upper, hips_x=0.0, roll=0.0, pitch=None):
    """`upper` on top of a crouch `drop` pixels deep (0: standing), both feet planted where they stand: the hips sit
    back as far as the shins' lean (`pitch`, degrees; more leans the body forward over the toes) needs."""
    up = merged(upper, _cloth(drop), {"hips": {"pos": V(hips_x, 0, 0), "rot": V(0, 0, roll)}})
    if drop <= 0 and not hips_x and not roll:
        return up
    return squat(max(drop, 0.0), pitch=_pitch(drop, pitch), extra=up)


def stance(drop, upper, hips_x=0.0, roll=0.0, pitch=None):
    return dict(drop=float(drop), upper=upper, hips_x=float(hips_x), roll=float(roll), pitch=_pitch(drop, pitch))


REST = stance(0, {})


def _between(a, b, k):
    return stance(a["drop"] + (b["drop"] - a["drop"]) * k, blend(a["upper"], b["upper"], k),
                  a["hips_x"] + (b["hips_x"] - a["hips_x"]) * k, a["roll"] + (b["roll"] - a["roll"]) * k,
                  a["pitch"] + (b["pitch"] - a["pitch"]) * k)


def solve(st):
    return crouch(st["drop"], st["upper"], st["hips_x"], st["roll"], st["pitch"])


def stance_keys(c, frames, sub=2):
    """Keys `c` at each (time, stance), and `sub` more between each two with the legs solved again for the stance
    halfway, so the feet stay planted between the keys too."""
    for (t0, s0), (t1, s1) in zip(frames, frames[1:]):
        c.key(t0, solve(s0))
        for i in range(1, sub + 1):
            k = i / (sub + 1)
            c.key(t0 + (t1 - t0) * k, solve(_between(s0, s1, k)))
    c.key(frames[-1][0], solve(frames[-1][1]))
    return c


def weaker(st, k):
    """The same stance, only part of the way there from rest."""
    return _between(REST, st, k)


# ---------------------------------------------------------------------------------------------------- the clips

def clips():
    out = {}

    # ------------------------------------------------------------------ IDLE: restless, laid over everything
    c = Clip("IDLE", 4.0, loop=True, doc="Breathing, a tilt of the head, an ear twitching, the jaw chattering, the dagger fidgeted with.")
    c.track("torso", "rot", [(0, (0, 0, 0), CAT), (1.0, (2.5, 0, 0), CAT), (2.0, (0, 0, 0), CAT), (3.0, (2.5, 0, 0), CAT), (4.0, (0, 0, 0), CAT)])
    c.track("head", "rot", [(0, (0, 0, 0), CAT), (0.8, (-3, 6, 7), CAT), (1.6, (0, 0, 0), CAT), (2.6, (2, -8, -5), CAT),
                            (3.4, (0, 0, 0), CAT), (4.0, (0, 0, 0), CAT)])
    c.track("left_ear", "rot", [(0, (0, 0, 0), LIN), (1.35, (0, 0, 0), LIN), (1.45, (0, 0, -14), LIN), (1.55, (0, 0, 3), LIN),
                                (1.7, (0, 0, 0), LIN), (4.0, (0, 0, 0), LIN)])
    c.track("right_ear", "rot", [(0, (0, 0, 0), LIN), (2.85, (0, 0, 0), LIN), (2.95, (0, 0, 14), LIN), (3.05, (0, 0, -3), LIN),
                                 (3.2, (0, 0, 0), LIN), (4.0, (0, 0, 0), LIN)])
    c.track("jaw", "rot", [(0, (0, 0, 0), LIN), (3.3, (0, 0, 0), LIN), (3.38, (9, 0, 0), LIN), (3.46, (1, 0, 0), LIN),
                           (3.54, (9, 0, 0), LIN), (3.62, (0, 0, 0), LIN), (4.0, (0, 0, 0), LIN)])
    c.track("dagger", "rot", [(0, (0, 0, 0), CAT), (2.0, (0, 0, 0), CAT), (2.3, (24, 0, 0), CAT), (2.55, (-10, 0, 0), CAT),
                              (2.8, (0, 0, 0), CAT), (4.0, (0, 0, 0), CAT)])
    c.track("left_arm", "rot", [(0, (0, 0, 0), CAT), (2.0, (-4, 0, -2), CAT), (4.0, (0, 0, 0), CAT)])
    c.track("right_arm", "rot", [(0, (0, 0, 0), CAT), (2.0, (-3, 0, 2), CAT), (4.0, (0, 0, 0), CAT)])
    out[c.name] = c

    # ------------------------------------------------------------------ WALK: a bow-legged waddle
    c = Clip("WALK", 1.0, loop=True, doc="A bow-legged waddle: the body sways over each step, the long arms swing.")
    sw, kn = 26, 34
    c.track("left_leg", "rot", [(0, (sw, 0, 0), CAT), (.25, (0, 0, -4), CAT), (.5, (-sw, 0, 0), CAT), (.75, (0, 0, -4), CAT), (1.0, (sw, 0, 0), CAT)])
    c.track("right_leg", "rot", [(0, (-sw, 0, 0), CAT), (.25, (0, 0, 4), CAT), (.5, (sw, 0, 0), CAT), (.75, (0, 0, 4), CAT), (1.0, (-sw, 0, 0), CAT)])
    c.track("left_shin", "rot", [(0, (6, 0, 0), CAT), (.25, (kn, 0, 0), CAT), (.5, (2, 0, 0), CAT), (.75, (4, 0, 0), CAT), (1.0, (6, 0, 0), CAT)])
    c.track("right_shin", "rot", [(0, (2, 0, 0), CAT), (.25, (4, 0, 0), CAT), (.5, (6, 0, 0), CAT), (.75, (kn, 0, 0), CAT), (1.0, (2, 0, 0), CAT)])
    c.track("hips", "pos", [(0, (0, .4, 0), CAT), (.25, (0, -.5, 0), CAT), (.5, (0, .4, 0), CAT), (.75, (0, -.5, 0), CAT), (1.0, (0, .4, 0), CAT)])
    c.track("hips", "rot", [(0, (0, 6, 5), CAT), (.5, (0, -6, -5), CAT), (1.0, (0, 6, 5), CAT)])
    c.track("torso", "rot", [(0, (4, -8, -3), CAT), (.5, (4, 8, 3), CAT), (1.0, (4, -8, -3), CAT)])
    c.track("head", "rot", [(0, (-3, 4, 3), CAT), (.25, (-1, 0, 0), CAT), (.5, (-3, -4, -3), CAT), (.75, (-1, 0, 0), CAT), (1.0, (-3, 4, 3), CAT)])
    c.track("left_arm", "rot", [(0, (-24, 0, -4), CAT), (.5, (22, 0, -8), CAT), (1.0, (-24, 0, -4), CAT)])
    c.track("right_arm", "rot", [(0, (22, 0, 8), CAT), (.5, (-24, 0, 4), CAT), (1.0, (22, 0, 8), CAT)])
    c.track("left_forearm", "rot", [(0, (-16, 0, 0), CAT), (.5, (-4, 0, 0), CAT), (1.0, (-16, 0, 0), CAT)])
    c.track("right_forearm", "rot", [(0, (-4, 0, 0), CAT), (.5, (-16, 0, 0), CAT), (1.0, (-4, 0, 0), CAT)])
    c.track("left_ear", "rot", [(0, (0, 0, 4), CAT), (.25, (0, 0, -3), CAT), (.5, (0, 0, 4), CAT), (.75, (0, 0, -3), CAT), (1.0, (0, 0, 4), CAT)])
    c.track("right_ear", "rot", [(0, (0, 0, -4), CAT), (.25, (0, 0, 3), CAT), (.5, (0, 0, -4), CAT), (.75, (0, 0, 3), CAT), (1.0, (0, 0, -4), CAT)])
    out[c.name] = c

    # ------------------------------------------------------------------ RUN: sprinting low at its prey
    c = Clip("RUN", 0.6, loop=True, doc="A deep forward lean, long strides, the arms pumping, the ears flattened back.")
    sw, kn = 46, 70
    c.track("left_leg", "rot", [(0, (sw, 0, -2), CAT), (.15, (0, 0, -6), CAT), (.3, (-sw - 6, 0, -2), CAT), (.45, (6, 0, -6), CAT), (.6, (sw, 0, -2), CAT)])
    c.track("right_leg", "rot", [(0, (-sw - 6, 0, 2), CAT), (.15, (6, 0, 6), CAT), (.3, (sw, 0, 2), CAT), (.45, (0, 0, 6), CAT), (.6, (-sw - 6, 0, 2), CAT)])
    c.track("left_shin", "rot", [(0, (24, 0, 0), CAT), (.15, (kn, 0, 0), CAT), (.3, (10, 0, 0), CAT), (.45, (16, 0, 0), CAT), (.6, (24, 0, 0), CAT)])
    c.track("right_shin", "rot", [(0, (10, 0, 0), CAT), (.15, (16, 0, 0), CAT), (.3, (24, 0, 0), CAT), (.45, (kn, 0, 0), CAT), (.6, (10, 0, 0), CAT)])
    c.track("hips", "pos", [(0, (0, .6, 0), CAT), (.15, (0, -.8, 0), CAT), (.3, (0, .6, 0), CAT), (.45, (0, -.8, 0), CAT), (.6, (0, .6, 0), CAT)])
    c.track("hips", "rot", [(0, (6, 8, 0), CAT), (.3, (6, -8, 0), CAT), (.6, (6, 8, 0), CAT)])
    c.track("torso", "rot", [(0, (20, -10, 0), CAT), (.3, (20, 10, 0), CAT), (.6, (20, -10, 0), CAT)])
    c.track("head", "rot", [(0, (-22, 8, 0), CAT), (.3, (-22, -8, 0), CAT), (.6, (-22, 8, 0), CAT)])
    c.track("left_arm", "rot", [(0, (-46, 0, -10), CAT), (.3, (40, 0, -14), CAT), (.6, (-46, 0, -10), CAT)])
    c.track("right_arm", "rot", [(0, (40, 0, 14), CAT), (.3, (-46, 0, 10), CAT), (.6, (40, 0, 14), CAT)])
    c.track("left_forearm", "rot", [(0, (-55, 0, 0), CAT), (.3, (-30, 0, 0), CAT), (.6, (-55, 0, 0), CAT)])
    c.track("right_forearm", "rot", [(0, (-30, 0, 0), CAT), (.3, (-55, 0, 0), CAT), (.6, (-30, 0, 0), CAT)])
    c.track("left_ear", "rot", [(0, (0, -28, 12), CAT), (.3, (0, -24, 8), CAT), (.6, (0, -28, 12), CAT)])
    c.track("right_ear", "rot", [(0, (0, 28, -12), CAT), (.3, (0, 24, -8), CAT), (.6, (0, 28, -12), CAT)])
    c.track("jaw", "rot", [(0, (8, 0, 0), CAT), (.3, (12, 0, 0), CAT), (.6, (8, 0, 0), CAT)])
    out[c.name] = c

    # ------------------------------------------------------------------ STRIKE
    loaded = stance(1.0, STRIKE_LOADED, pitch=8)
    jab = stance(1.6, STRIKE_JAB, pitch=24)
    out["PREPARE_STRIKE"] = stance_keys(Clip("PREPARE_STRIKE", 0.25, doc="The dagger arm cocked back."), [(0, REST), (.25, loaded)])
    out["ATTACK"] = stance_keys(Clip("ATTACK", 0.40, doc="A quick jab: the blade forward at 0.15.", beats=(.15,)),
                                [(0, loaded), (.15, jab), (.26, weaker(jab, .55)), (.40, REST)])

    # ------------------------------------------------------------------ STABS
    loaded = stance(2.2, STABS_LOADED, pitch=12)
    retract = stance(2.2, STABS_RETRACT, pitch=14)
    jab = stance(2.0, STABS_JAB, pitch=22)
    throat = stance(1.0, STABS_THROAT, pitch=26)
    out["PREPARE_STABS"] = stance_keys(Clip("PREPARE_STABS", 0.40, doc="Crouched, the dagger pulled to the hip, the free hand forward."),
                                       [(0, REST), (.22, weaker(loaded, .8)), (.40, loaded)])
    out["STABS"] = stance_keys(Clip("STABS", 0.60, doc="Three jabs landing at 0.15, 0.30 and 0.45, the third a step in, at the throat.",
                                    beats=(.15, .30, .45)),
                               [(0, loaded), (.08, retract), (.15, jab), (.22, retract), (.30, jab), (.37, retract), (.45, throat),
                                (.52, weaker(throat, .6)), (.60, REST)], sub=1)

    # ------------------------------------------------------------------ THROW
    draw = stance(.6, DRAW, pitch=10)
    loaded = stance(1.0, THROW_LOADED, pitch=4)
    whip = stance(1.2, THROW_WHIP, pitch=14)
    follow = stance(1.8, THROW_FOLLOW, pitch=24)
    out["PREPARE_THROW"] = stance_keys(Clip("PREPARE_THROW", 0.60, doc="The left hand draws a knife from the bandolier, then cocks it back overhead."),
                                       [(0, REST), (.22, draw), (.45, weaker(loaded, .9)), (.60, loaded)])
    out["THROW"] = stance_keys(Clip("THROW", 0.50, doc="An overhand whip, the knife leaving at 0.25.", beats=(.25,)),
                               [(0, loaded), (.12, whip), (.25, follow), (.36, weaker(follow, .5)), (.50, REST)])

    # ------------------------------------------------------------------ FAN
    draw = stance(1.0, DRAW, pitch=12)
    loaded = stance(2.6, FAN_LOADED, pitch=12)
    mid = stance(2.4, FAN_MID, pitch=18)
    swept = stance(2.2, FAN_SWEPT, pitch=20)
    out["PREPARE_FAN"] = stance_keys(Clip("PREPARE_FAN", 0.80, doc="Low, the fan of knives drawn and held across the chest to the right."),
                                     [(0, REST), (.28, draw), (.6, weaker(loaded, .92)), (.80, loaded)])
    out["FAN"] = stance_keys(Clip("FAN", 0.60, doc="A sweep from the right to the left, the knives leaving at 0.25, 0.30 and 0.35.",
                                  beats=(.25, .30, .35)),
                             [(0, loaded), (.18, _between(loaded, mid, .7)), (.27, mid), (.36, swept), (.48, weaker(swept, .5)), (.60, REST)])

    # ------------------------------------------------------------------ PIN
    draw = stance(1.2, DRAW, pitch=12)
    loaded = stance(2.6, PIN_LOADED, pitch=14)
    flick = stance(2.6, PIN_FLICK, pitch=22)
    out["PREPARE_PIN"] = stance_keys(Clip("PREPARE_PIN", 0.70, doc="Very low, the knife held back low for an underhand throw."),
                                     [(0, REST), (.25, draw), (.52, weaker(loaded, .9)), (.70, loaded)])
    out["PIN"] = stance_keys(Clip("PIN", 0.50, doc="An underhand flick at the feet, the knife leaving at 0.25.", beats=(.25,)),
                             [(0, loaded), (.25, flick), (.38, weaker(flick, .5)), (.50, REST)])

    # ------------------------------------------------------------------ FLANK
    shift = stance(1.6, FLANK_SHIFT, hips_x=.8, roll=-5, pitch=14)
    loaded = stance(2.2, FLANK_LOADED, hips_x=-.5, roll=4, pitch=16)
    landed = stance(2.6, FLANK_LOADED, pitch=12)
    stab = stance(1.8, FLANK_STAB, pitch=26)
    out["PREPARE_FLANK"] = stance_keys(Clip("PREPARE_FLANK", 0.50, doc="Hunched, the weight shifting aside, a shifty look round, the dagger low."),
                                       [(0, REST), (.22, shift), (.50, loaded)])
    out["FLANK"] = stance_keys(Clip("FLANK", 0.50, doc="Just darted behind its prey: lands low, lunges, the stab landing at 0.15.", beats=(.15,)),
                               [(0, loaded), (.05, landed), (.15, stab), (.3, weaker(stab, .5)), (.50, REST)], sub=1)

    # ------------------------------------------------------------------ EVADE
    loaded = stance(2.4, EVADE_LOADED, pitch=12)
    land = stance(2.2, EVADE_LOADED, pitch=16)
    out["PREPARE_EVADE"] = stance_keys(Clip("PREPARE_EVADE", 0.20, doc="A quick crouch to spring."), [(0, REST), (.20, loaded)], sub=3)
    c = Clip("EVADE", 0.60, doc="A spring backward: take-off at 0.10, tucked in the air until 0.50, the landing absorbed.", beats=(.10, .50))
    c.key(0, solve(loaded)).key(.10, scaled(EVADE_TUCK, .45)).key(.22, EVADE_TUCK).key(.42, EVADE_TUCK).key(.50, solve(land)) \
        .key(.53, solve(weaker(land, .75))).key(.565, solve(weaker(land, .45))).key(.60, solve(REST))
    out[c.name] = c

    # ------------------------------------------------------------------ HURT (upper body only)
    c = Clip("HURT", 0.40, doc="The head snaps back, the ears flatten, the arms flinch.")
    flinch = pose(torso=(-8, 0, 0), head=(-24, 0, 6), jaw=(16, 0, 0), left_ear=(0, -24, 16), right_ear=(0, 24, -16),
                  left_arm=(12, 0, -16), right_arm=(12, 0, 16), left_forearm=(-20, 0, 0), right_forearm=(-20, 0, 0))
    c.key(0, {}).key(.06, flinch).key(.18, scaled(flinch, .45)).key(.40, {})
    out[c.name] = c

    # ------------------------------------------------------------------ DEATH
    out["DEATH"] = death_clip()
    return out


def death_clip():
    """Staggers, its knees buckle, it falls on its back and lies still, its body on the ground (held)."""
    c = Clip("DEATH", 1.50, doc="Staggers, the knees buckle, falls on its back and lies still.")
    stagger = crouch(.6, pose(torso=(-12, 10, 6), head=(-22, -10, 8), jaw=(20, 0, 0), left_arm=(-20, 0, -40),
                              right_arm=(10, 0, 34), left_ear=(0, -10, 14), right_ear=(0, 10, -14)), roll=2, pitch=8)
    buckle = crouch(2.8, pose(torso=(-4, -6, -8), head=(-10, 6, -10), jaw=(22, 0, 0), left_arm=(-8, 0, -30),
                              right_arm=(-12, 0, 30), left_forearm=(-30, 0, 0), right_forearm=(-30, 0, 0)), pitch=10)
    lying = pose(torso=(-6, 0, 0), head=(14, 12, 0), jaw=(24, 0, 0),
                 left_arm=(-20, 0, -70), right_arm=(-30, 0, 64), left_forearm=(-40, 0, 0), right_forearm=(-20, 0, 0),
                 left_leg=(48, 0, -14), left_shin=(-12, 0, 0), right_leg=(64, 0, 12), right_shin=(-30, 0, 0),
                 left_ear=(0, 0, 30), right_ear=(0, 0, -30))
    lying = merged(lying, {"hips": {"rot": V(-90, 0, 0)}})
    lying = merged(lying, {"hips": {"pos": V(0, rest_drop(lying), 0)}})
    # Half way down, the legs already kicked up as they will lie
    legs = {k: v for k, v in lying.items() if k in ("left_leg", "left_shin", "right_leg", "right_shin")}
    falling = merged(scaled(_without_legs(lying), .55), legs, {"hips": {"pos": V(0, -1.2, 1.5)}})
    bounce = merged(lying, {"hips": {"pos": V(0, -.6, 0)}})
    tipping = merged(buckle, {"hips": {"pos": V(0, -.5, .4)}})
    # Between the two, the legs lifting as the body tips back, kept off the ground
    mid = merged(blend(tipping, falling, .5), {"hips": {"pos": V(0, -.6, 0)}})
    c.key(0, {}).key(.3, stagger).key(.62, buckle).key(.72, tipping).key(.82, mid).key(.92, falling).key(1.12, lying, LIN).key(1.22, bounce).key(1.34, lying).key(1.5, lying)
    return c


def rest_drop(p):
    """How far to lower the hips of pose `p` (pixels) for its lowest point to lie on the ground."""
    import goblin_assets as assets
    offs = to_rig(p)
    low, _ = _rig.lowest_y(assets.CUBES, offs)
    return GROUND - low


# ---------------------------------------------------------------------------------------------------- Java

# The last two numbers of HierarchicalModel.animateWalk (ms of clip per unit of limb swing / 50, and how fast the clip's
# weight reaches 1 with the walk's speed): one WALK cycle is about two short goblin steps, one RUN cycle two long strides
WALK_SPEED, WALK_SCALE = 4.0, 2.5
RUN_SPEED, RUN_SCALE = 2.6, 2.0

ORDER = ["IDLE", "WALK", "RUN", "PREPARE_STRIKE", "ATTACK", "PREPARE_STABS", "STABS", "PREPARE_THROW", "THROW", "PREPARE_FAN",
         "FAN", "PREPARE_PIN", "PIN", "PREPARE_FLANK", "FLANK", "PREPARE_EVADE", "EVADE", "HURT", "DEATH"]
PAIRS = [("PREPARE_STRIKE", "ATTACK"), ("PREPARE_STABS", "STABS"), ("PREPARE_THROW", "THROW"), ("PREPARE_FAN", "FAN"),
         ("PREPARE_PIN", "PIN"), ("PREPARE_FLANK", "FLANK"), ("PREPARE_EVADE", "EVADE")]


def _fl(v):
    v = round(float(v), 4)
    if abs(v) < 5e-5:
        v = 0.0
    s = f"{v:.4f}".rstrip("0").rstrip(".")
    return (s if s not in ("-0", "") else "0") + "F"


def java(all_clips):
    blocks = []
    for name in ORDER:
        c = all_clips[name]
        chans = c.channels()
        method = "".join(w.capitalize() for w in name.lower().split("_"))
        method = method[0].lower() + method[1:] + "Clip"  # "throw" alone is a Java keyword
        lines = [f"    /** {c.doc} */",
                 f"    public static final AnimationDefinition {name} = {method}();",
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
    # The clips by the names the creature plays them by: a move's blow is named after the move
    puts = "\n".join(f'        m.put("{ {"ATTACK": "STRIKE"}.get(n, n)}", {n});' for n in ORDER)
    return f"""package com.waylays.arcanes.client.model;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The goblin's keyframe animations, each an offset from the rest pose of GoblinMesh: the idle (always laid over the
 * rest), the walk and the run (weighted by its speed), the wind-up and the blow of each move (each wind-up ends on the
 * pose its blow starts from; each blow ends at rest), the flinch when hurt and the fall when it dies. Each is built by
 * its own method (all the keyframes in one class initialiser would be more code than one method may hold). Written by
 * tools/goblin_animations.py; change that, not this.
 */
public final class GoblinAnimations {{
    /** HierarchicalModel.animateWalk's last two arguments for the walk and the run, matched to the goblin's steps. */
    public static final float WALK_SPEED = {_fl(WALK_SPEED)};
    public static final float WALK_SCALE = {_fl(WALK_SCALE)};
    public static final float RUN_SPEED = {_fl(RUN_SPEED)};
    public static final float RUN_SCALE = {_fl(RUN_SCALE)};

    private GoblinAnimations() {{}}

{body}

    /** Every clip by name, in order (the model plays them by name; the /creature viewer lists them). The plain strike's blow is "STRIKE". */
    public static final Map<String, AnimationDefinition> ALL = all();

    private static Map<String, AnimationDefinition> all() {{
        Map<String, AnimationDefinition> m = new LinkedHashMap<>();
{puts}
        return Collections.unmodifiableMap(m);
    }}
}}
"""


# ---------------------------------------------------------------------------------------------------- checks

def _offsets(c, t):
    return sample(c.channels(), t, c.length, c.loop)


def _close(a, b, tol=.05):
    parts = set(a) | set(b)
    for p in parts:
        for ch in CHANNELS:
            rest = np.ones(3) if ch == "scale" else np.zeros(3)
            va = np.array(a.get(p, {}).get(ch, rest), float)
            vb = np.array(b.get(p, {}).get(ch, rest), float)
            if np.abs(va - vb).max() > tol:
                return f"{p}.{ch} {np.round(va, 2)} vs {np.round(vb, 2)}"
    return None


def check(all_clips):
    import goblin_assets as assets
    problems = []
    for prep, ex in PAIRS:
        a, b = all_clips[prep], all_clips[ex]
        d = _close(_offsets(a, a.length), _offsets(b, 0))
        if d:
            problems.append(f"{prep} does not end where {ex} starts: {d}")
        d = _close(_offsets(b, b.length), {})
        if d:
            problems.append(f"{ex} does not end at rest: {d}")
    for name in ("HURT", "IDLE"):
        for (part, ch) in all_clips[name].channels():
            if part in ("hips", "left_leg", "right_leg", "left_shin", "right_shin"):
                problems.append(f"{name} moves {part}, which would lift the feet off the ground under another clip")
    grounded = [n for n in ORDER if n.startswith("PREPARE_") or n in ("ATTACK", "STABS", "THROW", "FAN", "PIN", "FLANK")]
    for name in grounded + ["EVADE", "DEATH"]:
        c = all_clips[name]
        for k in range(int(c.length / .025) + 1):
            t = min(c.length, k * .025)
            if name == "EVADE" and .08 < t < .5:
                continue
            low, who = _rig.lowest_y(assets.CUBES, to_rig(_offsets(c, t)))
            # Falling dead, a leg may brush the ground on the way down
            if low > GROUND + (1.5 if name == "DEATH" and .62 < t < 1.12 else .35):
                problems.append(f"{name} at {t:.3f} s: {who} sinks {low - GROUND:.2f} px into the ground")
                break
            if name != "DEATH" and low < GROUND - .6:
                problems.append(f"{name} at {t:.3f} s: the feet float {GROUND - low:.2f} px above the ground")
                break
    return problems


# ---------------------------------------------------------------------------------------------------- previews

def preview(all_clips, out_dir, names=None):
    import goblin_assets as assets
    from PIL import Image
    os.makedirs(out_dir, exist_ok=True)
    assets.pack()
    skin = Image.open(os.path.join(assets.ASSETS, "textures/entity/goblin.png")).convert("RGBA")
    for name in names or ORDER:
        c = all_clips[name]
        step = .05 if c.length <= 1.0 else .1
        times = [round(k * step, 3) for k in range(int(round(c.length / step)) + 1)]
        imgs, labels = [], []
        for t in times:
            offs = to_rig(_offsets(c, t))
            if name in ("PREPARE_THROW", "THROW", "PREPARE_PIN", "PIN"):
                offs.setdefault("left_knife", {})["visible"] = True
            if name in ("PREPARE_FAN", "FAN"):
                offs.setdefault("left_fan", {})["visible"] = True
            imgs.append(_rig.render(assets.CUBES, skin, offsets=offs, yaw_deg=40, pitch_deg=12, size=(180, 210), ss=1))
            labels.append(f"{t:.2f}")
        sheet = _rig.contact_sheet(imgs, min(len(imgs), 8), labels=labels)
        sheet.save(os.path.join(out_dir, f"anim_{name.lower()}.png"))
    print("previews in", out_dir)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--preview")
    ap.add_argument("--clips")
    a = ap.parse_args()
    all_clips = clips()
    with open(JAVA_OUT, "w", encoding="utf-8") as f:
        f.write(java(all_clips))
    print("wrote", os.path.relpath(JAVA_OUT, ROOT))
    problems = check(all_clips)
    for p in problems:
        print("CHECK:", p)
    if a.preview:
        preview(all_clips, a.preview, a.clips.split(",") if a.clips else None)
    if problems:
        sys.exit(1)


if __name__ == "__main__":
    main()
