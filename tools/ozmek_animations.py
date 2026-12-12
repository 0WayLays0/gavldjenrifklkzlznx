#!/usr/bin/env python3
"""Ozmek's keyframe animations, authored here and written to OzmekAnimations.java (vanilla AnimationDefinition).

    python3 tools/ozmek_animations.py [--preview DIR] [--clips IDLE,WALK,...]

The same tools as the goblin's (tools/goblin_animations.py): key poses of offsets from the rest pose (degrees, pixels
with y down), the legs of a crouch solved so the feet stay planted, checks on the ground and on each wind-up ending
where its blow starts. Ozmek fights with its fists and feet and moves like an acrobat: its pirouette, its somersault
and its back flip turn the whole body round the waist (in the air, where the ground is not checked).
"""
import argparse
import math
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
JAVA_OUT = os.path.join(ROOT, "src/main/java/com/waylays/arcanes/client/model/OzmekAnimations.java")

LIN, CAT = "LINEAR", "CATMULLROM"
GROUND = 24.0
CHANNELS = ("rot", "pos", "scale")

# ---------------------------------------------------------------------------------------------------- skeleton
# part: (parent, pivot relative to the parent in pixels (Y down), rest rotation in radians). Read from ozmek_rig.py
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

# Rough boxes standing in for the real mesh until ozmek_assets.py exists: (part, origin, size, rgb).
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
    import ozmek_rig as _rig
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
    """{part: [(origin, size)]} of the real mesh (ozmek_assets.CUBES, grown boxes) when it exists, else stand-ins."""
    try:
        import ozmek_assets as assets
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
    """Offsets as sampled (degrees, pixels, scale factors) in ozmek_rig's form (radians, pixels, scale - 1)."""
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



def _pitch(drop, pitch):
    return min(24.0, 6.0 + 6.0 * drop) if pitch is None else pitch


def _cloth(drop):
    """The loincloth's flaps lifted by the thighs as the goblin crouches (the front over the knees, the back out behind)."""
    if drop <= 0:
        return {}
    return pose(skirt_front=(-min(60, drop * 12), 0, 0), skirt_back=(min(50, drop * 10), 0, 0))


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


# ---------------------------------------------------------------------------------------------------- the poses

# Its guard: fists up before the face, the left lead, the body a little side on. IDLE holds it (and breathes); every
# move starts from it and comes back to it (IDLE is stopped while a move plays).
GUARD = pose(torso=(6, -12, 0), head=(-6, 12, 0), left_arm=(-62, 0, -6), left_forearm=(-80, 0, 0),
             right_arm=(-46, 0, 10), right_forearm=(-92, 0, 0))


def g(**parts):
    """The guard with some parts changed (given as offsets from the rest pose, as in pose())."""
    out = {k: dict(v) for k, v in GUARD.items()}
    out.update(pose(**parts))
    return out


JAB_LOADED = g(torso=(8, 2, 0), head=(-8, 2, 0), right_arm=(-36, 0, 14), right_forearm=(-100, 0, 0))
JAB_HIT = g(torso=(12, -26, 0), head=(-10, 22, 0), right_arm=(-92, 0, 4), right_forearm=(-4, 0, 0), left_arm=(-50, 0, -10))
PUNCH_L = g(torso=(10, 20, 0), head=(-8, -16, 0), left_arm=(-94, 0, -2), left_forearm=(-4, 0, 0))
PUNCH_R = g(torso=(10, -22, 0), head=(-8, 18, 0), right_arm=(-94, 0, 2), right_forearm=(-4, 0, 0))
UPPERCUT = g(torso=(-6, -30, 0), head=(-14, 24, 0), right_arm=(-160, 0, 8), right_forearm=(-30, 0, 0), left_arm=(-30, 0, -14))
HEAVY_LOADED = g(torso=(12, 38, 0), head=(-12, -30, 0), right_arm=(44, 0, 34), right_forearm=(-70, 0, 0), left_arm=(-80, 0, -20),
                 left_forearm=(-20, 0, 0))
HEAVY_HIT = g(torso=(22, -34, 0), head=(-18, 28, 0), right_arm=(-98, 0, 0), right_forearm=(-2, 0, 0), left_arm=(30, 0, -18),
              left_forearm=(-40, 0, 0))
SPIN_LOADED = g(torso=(14, 34, 0), head=(-14, -28, 0), left_arm=(-40, 0, -50), right_arm=(-40, 0, 50))
FLIP_LOADED = g(torso=(28, 0, 0), head=(-24, 0, 0), left_arm=(40, 0, -20), left_forearm=(-30, 0, 0), right_arm=(40, 0, 20),
                right_forearm=(-30, 0, 0))
DASH_LOADED = g(torso=(30, 0, 0), head=(-26, 0, 0), left_arm=(36, 0, -16), left_forearm=(-20, 0, 0), right_arm=(36, 0, 16),
                right_forearm=(-20, 0, 0))
TUCK = {"left_leg": {"rot": V(-100, 0, -8)}, "left_shin": {"rot": V(110, 0, 0)},
        "right_leg": {"rot": V(-100, 0, 8)}, "right_shin": {"rot": V(110, 0, 0)}}
TUCK_ARMS = pose(left_arm=(-60, 0, -20), left_forearm=(-60, 0, 0), right_arm=(-60, 0, 20), right_forearm=(-60, 0, 0),
                 torso=(20, 0, 0), head=(-10, 0, 0))


def air(upper, hips_rot=(0, 0, 0), lift=0.0, legs=None):
    """A pose in the air: no foot planted, the whole body turned round the waist and lifted `lift` pixels."""
    return merged(upper, legs or {}, {"hips": {"rot": V(*hips_rot), "pos": V(0, -lift, 0)}})


# @@CLIPS@@

def walk_tracks(c, way):
    """A walk (way 1) or a walk backward (way -1): the legs, the bob and roll of the hips, the counter-turn of the body,
    the level head, the swing of the skirt, the feathers and the ponytail."""
    sw, kn = (24, 30) if way > 0 else (16, 22)
    t = (0, .25, .5, .75, 1.0)
    c.track("left_leg", "rot", [(0, (way * sw, 0, -2), CAT), (.5, (-way * sw, 0, -2), CAT), (1.0, (way * sw, 0, -2), CAT)])
    c.track("right_leg", "rot", [(0, (-way * sw, 0, 2), CAT), (.5, (way * sw, 0, 2), CAT), (1.0, (-way * sw, 0, 2), CAT)])
    c.track("left_shin", "rot", [(0, (4, 0, 0), CAT), (.25, (kn, 0, 0), CAT), (.5, (2, 0, 0), CAT), (1.0, (4, 0, 0), CAT)])
    c.track("right_shin", "rot", [(0, (2, 0, 0), CAT), (.5, (4, 0, 0), CAT), (.75, (kn, 0, 0), CAT), (1.0, (2, 0, 0), CAT)])
    c.track("hips", "pos", [(x, (0, y, 0), CAT) for x, y in zip(t, (.3, -.7, .3, -.7, .3))])
    c.track("hips", "rot", [(0, (0, 6, 3), CAT), (.5, (0, -6, -3), CAT), (1.0, (0, 6, 3), CAT)])
    c.track("torso", "rot", [(0, (-4 if way < 0 else 2, -9, -2), CAT), (.5, (-4 if way < 0 else 2, 9, 2), CAT), (1.0, (-4 if way < 0 else 2, -9, -2), CAT)])
    c.track("head", "rot", [(0, (0, 3, -1), CAT), (.5, (0, -3, 1), CAT), (1.0, (0, 3, -1), CAT)])
    c.track("hair_tail", "rot", [(0, (8, 0, 6), CAT), (.25, (4, 0, 0), CAT), (.5, (8, 0, -6), CAT), (.75, (4, 0, 0), CAT), (1.0, (8, 0, 6), CAT)])
    c.track("skirt_front", "rot", [(0, (-6, 0, 3), CAT), (.5, (-6, 0, -3), CAT), (1.0, (-6, 0, 3), CAT)])
    c.track("skirt_back", "rot", [(0, (6, 0, -3), CAT), (.5, (6, 0, 3), CAT), (1.0, (6, 0, -3), CAT)])
    c.track("feathers", "rot", [(0, (10, 0, 6), CAT), (.25, (4, 0, 2), CAT), (.5, (-6, 0, 6), CAT), (.75, (4, 0, 2), CAT), (1.0, (10, 0, 6), CAT)])
    c.track("left_ear", "rot", [(x, (0, 0, z), CAT) for x, z in zip(t, (3, -3, 3, -3, 3))])
    c.track("right_ear", "rot", [(x, (0, 0, z), CAT) for x, z in zip(t, (-3, 3, -3, 3, -3))])


def strafe_clip():
    """Side-stepping to its left on guard: the left foot reaches out, the right slides in after it, the body low and
    side on, the ponytail and the skirt swinging the other way."""
    c = Clip("STRAFE_LEFT", 1.0, loop=True, doc="Side-stepping to its left on guard, the trailing foot sliding in after the lead.")
    c.track("left_leg", "rot", [(0, (0, 0, -4), CAT), (.25, (-8, 0, -22), CAT), (.5, (0, 0, -10), CAT), (.75, (2, 0, -4), CAT), (1.0, (0, 0, -4), CAT)])
    c.track("left_shin", "rot", [(0, (2, 0, 0), CAT), (.2, (22, 0, 10), CAT), (.5, (4, 0, 4), CAT), (1.0, (2, 0, 0), CAT)])
    c.track("right_leg", "rot", [(0, (0, 0, 10), CAT), (.25, (0, 0, 4), CAT), (.5, (0, 0, 2), CAT), (.75, (-6, 0, -12), CAT), (1.0, (0, 0, 10), CAT)])
    c.track("right_shin", "rot", [(0, (4, 0, -2), CAT), (.6, (4, 0, 0), CAT), (.75, (24, 0, -8), CAT), (1.0, (4, 0, -2), CAT)])
    c.track("hips", "pos", [(0, (0, .4, 0), CAT), (.25, (.6, -.5, 0), CAT), (.5, (0, .4, 0), CAT), (.75, (-.4, -.3, 0), CAT), (1.0, (0, .4, 0), CAT)])
    c.track("hips", "rot", [(0, (0, 0, -3), CAT), (.5, (0, 0, 3), CAT), (1.0, (0, 0, -3), CAT)])
    c.track("torso", "rot", [(0, (4, 6, 4), CAT), (.5, (4, 6, -2), CAT), (1.0, (4, 6, 4), CAT)])
    c.track("head", "rot", [(0, (0, -6, -4), CAT), (.5, (0, -6, 2), CAT), (1.0, (0, -6, -4), CAT)])
    c.track("hair_tail", "rot", [(0, (6, 0, -14), CAT), (.5, (6, 0, -6), CAT), (1.0, (6, 0, -14), CAT)])
    c.track("skirt_front", "rot", [(0, (-4, 0, -8), CAT), (.5, (-4, 0, -3), CAT), (1.0, (-4, 0, -8), CAT)])
    c.track("skirt_back", "rot", [(0, (4, 0, 8), CAT), (.5, (4, 0, 3), CAT), (1.0, (4, 0, 8), CAT)])
    c.track("feathers", "rot", [(0, (0, 0, 14), CAT), (.5, (0, 0, 6), CAT), (1.0, (0, 0, 14), CAT)])
    return c


def mirrored(c, name, doc):
    """The same clip for the other side: left and right swapped, every turn and roll the other way."""
    m = Clip(name, c.length, loop=c.loop, doc=doc)
    for (part, ch), frames in c.tracks.items():
        other = part.replace("left_", "@").replace("right_", "left_").replace("@", "right_")
        flipped = []
        for t, v, i in frames:
            if ch == "rot":
                v = (v[0], -v[1], -v[2])
            elif ch == "pos":
                v = (-v[0], v[1], v[2])
            flipped.append((t, v, i))
        m.track(other, ch, flipped)
    return m


def clips():
    out = {}
    G = stance(0, GUARD)

    c = Clip("IDLE", 2.0, loop=True, doc="On guard: fists up, breathing, the fists rolling a little, a glance aside.")
    for part, v in GUARD.items():
        r = np.array(v["rot"])
        bob = {"torso": (2, 0, 0), "head": (-2, 6, 0), "left_arm": (-4, 0, -2), "right_arm": (-4, 0, 2),
               "left_forearm": (-6, 0, 0), "right_forearm": (-6, 0, 0)}.get(part, (0, 0, 0))
        c.track(part, "rot", [(0, tuple(r), CAT), (1.0, tuple(r + bob), CAT), (2.0, tuple(r), CAT)])
    c.track("hair_tail", "rot", [(0, (0, 0, 0), CAT), (1.0, (4, 0, 3), CAT), (2.0, (0, 0, 0), CAT)])
    out[c.name] = c

    c = Clip("CALM", 4.0, loop=True, doc="At ease (out of a fight): standing loose, arms hanging, breathing slowly, the weight shifting, a look round.")
    calm = pose(left_arm=(-4, 0, 9), right_arm=(6, 0, -9), left_forearm=(8, 0, 0), right_forearm=(6, 0, 0), torso=(-3, -4, 0), head=(4, 6, 0))
    for part, v in calm.items():
        r = np.array(v["rot"])
        drift = {"torso": (1.5, 3, 0), "head": (-2, -16, 2), "left_arm": (-2, 0, 1), "right_arm": (-2, 0, -1),
                 "left_forearm": (-3, 0, 0), "right_forearm": (-3, 0, 0)}.get(part, (0, 0, 0))
        c.track(part, "rot", [(0, tuple(r), CAT), (1.2, tuple(r + np.array(drift) * .5), CAT), (2.2, tuple(r + drift), CAT),
                              (3.2, tuple(r + np.array(drift) * .3), CAT), (4.0, tuple(r), CAT)])
    c.track("hair_tail", "rot", [(0, (0, 0, 0), CAT), (2.0, (3, 0, -3), CAT), (4.0, (0, 0, 0), CAT)])
    c.track("left_ear", "rot", [(0, (0, 0, 0), LIN), (2.9, (0, 0, 0), LIN), (3.0, (0, 0, -10), LIN), (3.12, (0, 0, 2), LIN), (3.25, (0, 0, 0), LIN), (4.0, (0, 0, 0), LIN)])
    out[c.name] = c

    c = Clip("CALM_ARMS", 1.0, loop=True, doc="Walking at ease: the arms swinging against the legs (played with the walk, out of a fight).")
    c.track("left_arm", "rot", [(0, (-20, 0, 0), CAT), (.5, (18, 0, 0), CAT), (1.0, (-20, 0, 0), CAT)])
    c.track("right_arm", "rot", [(0, (18, 0, 0), CAT), (.5, (-20, 0, 0), CAT), (1.0, (18, 0, 0), CAT)])
    c.track("left_forearm", "rot", [(0, (-14, 0, 0), CAT), (.5, (-4, 0, 0), CAT), (1.0, (-14, 0, 0), CAT)])
    c.track("right_forearm", "rot", [(0, (-4, 0, 0), CAT), (.5, (-14, 0, 0), CAT), (1.0, (-4, 0, 0), CAT)])
    out[c.name] = c

    c = Clip("WALK", 1.0, loop=True, doc="A light, springy stride: the hips roll over each step, the body turns against them, the head stays level, the skirt and the feathers swing.")
    walk_tracks(c, 1)
    out[c.name] = c

    c = Clip("WALK_BACK", 1.0, loop=True, doc="Backing away on guard: short steps behind it, leaning back a little.")
    walk_tracks(c, -1)
    out[c.name] = c

    c = strafe_clip()
    out[c.name] = c
    m = mirrored(c, "STRAFE_RIGHT", "Side-stepping to its right on guard, the trailing foot sliding in after the lead.")
    out[m.name] = m

    c = Clip("AIR", 1.0, loop=True, doc="In the air (a jump, a fall): knees drawn up, arms out for balance, the ponytail lifting.")
    for part, v in (("left_leg", (-34, 0, -8)), ("left_shin", (46, 0, 0)), ("right_leg", (-18, 0, 8)), ("right_shin", (30, 0, 0)),
                    ("left_arm", (-20, 0, -40)), ("right_arm", (-20, 0, 40)), ("torso", (6, 0, 0)), ("head", (-8, 0, 0)),
                    ("hair_tail", (-30, 0, 0)), ("skirt_front", (-20, 0, 0)), ("skirt_back", (22, 0, 0))):
        c.track(part, "rot", [(0, v, CAT), (.5, tuple(x * 1.08 for x in v), CAT), (1.0, v, CAT)])
    out[c.name] = c

    c = Clip("RUN", 0.6, loop=True, doc="Sprinting low, the arms pumping, the ponytail streaming out behind.")
    sw, kn = 50, 80
    c.track("left_leg", "rot", [(0, (sw, 0, 0), CAT), (.3, (-sw - 10, 0, 0), CAT), (.6, (sw, 0, 0), CAT)])
    c.track("right_leg", "rot", [(0, (-sw - 10, 0, 0), CAT), (.3, (sw, 0, 0), CAT), (.6, (-sw - 10, 0, 0), CAT)])
    c.track("left_shin", "rot", [(0, (20, 0, 0), CAT), (.15, (kn, 0, 0), CAT), (.3, (10, 0, 0), CAT), (.6, (20, 0, 0), CAT)])
    c.track("right_shin", "rot", [(0, (10, 0, 0), CAT), (.3, (20, 0, 0), CAT), (.45, (kn, 0, 0), CAT), (.6, (10, 0, 0), CAT)])
    c.track("hips", "pos", [(0, (0, .8, 0), CAT), (.15, (0, -1, 0), CAT), (.3, (0, .8, 0), CAT), (.45, (0, -1, 0), CAT), (.6, (0, .8, 0), CAT)])
    c.track("torso", "rot", [(0, (22, -10, 0), CAT), (.3, (22, 10, 0), CAT), (.6, (22, -10, 0), CAT)])
    c.track("head", "rot", [(0, (-20, 6, 0), CAT), (.3, (-20, -6, 0), CAT), (.6, (-20, 6, 0), CAT)])
    c.track("left_arm", "rot", [(0, (-50, 0, -6), CAT), (.3, (44, 0, -10), CAT), (.6, (-50, 0, -6), CAT)])
    c.track("right_arm", "rot", [(0, (44, 0, 10), CAT), (.3, (-50, 0, 6), CAT), (.6, (44, 0, 10), CAT)])
    c.track("left_forearm", "rot", [(0, (-70, 0, 0), CAT), (.3, (-40, 0, 0), CAT), (.6, (-70, 0, 0), CAT)])
    c.track("right_forearm", "rot", [(0, (-40, 0, 0), CAT), (.3, (-70, 0, 0), CAT), (.6, (-40, 0, 0), CAT)])
    c.track("hair_tail", "rot", [(0, (40, 0, 6), CAT), (.3, (46, 0, -6), CAT), (.6, (40, 0, 6), CAT)])
    c.track("skirt_front", "rot", [(0, (-26, 0, 0), CAT), (.15, (-14, 0, 0), CAT), (.3, (-26, 0, 0), CAT), (.45, (-14, 0, 0), CAT), (.6, (-26, 0, 0), CAT)])
    c.track("skirt_back", "rot", [(0, (30, 0, 0), CAT), (.15, (20, 0, 0), CAT), (.3, (30, 0, 0), CAT), (.45, (20, 0, 0), CAT), (.6, (30, 0, 0), CAT)])
    c.track("feathers", "rot", [(0, (30, 0, 10), CAT), (.3, (40, 0, 4), CAT), (.6, (30, 0, 10), CAT)])
    c.track("hips", "rot", [(0, (0, 8, -4), CAT), (.3, (0, -8, 4), CAT), (.6, (0, 8, -4), CAT)])
    c.track("left_ear", "rot", [(0, (0, -14, 6), CAT), (.15, (0, -18, 10), CAT), (.3, (0, -14, 6), CAT), (.45, (0, -18, 10), CAT), (.6, (0, -14, 6), CAT)])
    c.track("right_ear", "rot", [(0, (0, 14, -6), CAT), (.15, (0, 18, -10), CAT), (.3, (0, 14, -6), CAT), (.45, (0, 18, -10), CAT), (.6, (0, 14, -6), CAT)])
    out[c.name] = c

    # ------------------------------------------------------------------ JAB: a straight right
    loaded = stance(.8, JAB_LOADED, pitch=10)
    hit = stance(1.2, JAB_HIT, pitch=24)
    out["PREPARE_JAB"] = stance_keys(Clip("PREPARE_JAB", .15, doc="The right fist drawn back."), [(0, G), (.15, loaded)], sub=1)
    out["JAB"] = stance_keys(Clip("JAB", .3, doc="A quick straight right, landing at 0.10.", beats=(.1,)),
                             [(0, loaded), (.1, hit), (.2, _between(hit, G, .5)), (.3, G)], sub=3)

    # ------------------------------------------------------------------ FLURRY: eight blows, the last an uppercut
    loaded = stance(1.4, g(torso=(14, 10, 0), head=(-12, -6, 0)), pitch=14)
    l, r = stance(1.6, PUNCH_L, pitch=20), stance(1.6, PUNCH_R, pitch=20)
    mid = stance(1.4, GUARD, pitch=16)
    up = stance(.4, UPPERCUT, pitch=12)
    out["PREPARE_FLURRY"] = stance_keys(Clip("PREPARE_FLURRY", .4, doc="Low, the fists drawn in."), [(0, G), (.4, loaded)])
    keys = [(0, loaded)]
    for k, t in enumerate((.15, .25, .35, .45, .55, .65, .75)):
        keys += [(t - .05, mid), (t, l if k % 2 == 0 else r)]
    keys += [(.88, stance(1.8, g(torso=(20, 10, 0), right_arm=(10, 0, 20), right_forearm=(-110, 0, 0)), pitch=16)), (1.0, up),
             (1.1, G)]
    out["FLURRY"] = stance_keys(Clip("FLURRY", 1.1, doc="Seven punches left and right, then an uppercut at 1.00.",
                                     beats=(.15, .25, .35, .45, .55, .65, .75, 1.0)), keys, sub=0)

    # ------------------------------------------------------------------ HEAVY: a wound-up haymaker
    loaded = stance(1.8, HEAVY_LOADED, pitch=8)
    hit = stance(1.4, HEAVY_HIT, pitch=26)
    out["PREPARE_HEAVY"] = stance_keys(Clip("PREPARE_HEAVY", .5, doc="Wound right round, the right fist back."),
                                       [(0, G), (.3, _between(G, loaded, .8)), (.5, loaded)])
    out["HEAVY"] = stance_keys(Clip("HEAVY", .5, doc="The haymaker, landing at 0.20.", beats=(.2,)),
                               [(0, loaded), (.2, hit), (.35, _between(hit, G, .5)), (.5, G)], sub=3)

    # ------------------------------------------------------------------ SPIN: a pirouette kick
    loaded = stance(1.6, SPIN_LOADED, pitch=12)
    c = Clip("PREPARE_SPIN", .3, doc="Wound up for the pirouette.")
    stance_keys(c, [(0, G), (.3, loaded)])
    out[c.name] = c
    kick = {"right_leg": {"rot": V(-20, 0, 85)}, "right_shin": {"rot": V(0, 0, 0)}, "left_leg": {"rot": V(0, 0, -6)},
            "left_shin": {"rot": V(10, 0, 0)}}
    spin_up = pose(torso=(0, 0, -10), head=(0, 0, 0), left_arm=(-30, 0, -70), right_arm=(-30, 0, 70))
    c = Clip("SPIN", .6, doc="A pirouette on one foot, the right leg sweeping round at hip height (the blow at 0.30).", beats=(.3,))
    c.key(0, solve(loaded))
    c.key(.12, air(spin_up, (0, -90, 0), 1.5, kick), LIN)
    c.key(.24, air(spin_up, (0, -180, 0), 2.0, kick), LIN)
    c.key(.36, air(spin_up, (0, -270, 0), 1.8, kick), LIN)
    c.key(.48, air(GUARD, (0, -360, 0), .6, {}), LIN)
    c.key(.6, merged(GUARD, {"hips": {"rot": V(0, -360, 0)}}))
    # The ponytail flung out by the turn, catching up after it
    c.track("hair_tail", "rot", [(0, (0, 0, 0), CAT), (.15, (30, 0, 50), CAT), (.36, (34, 0, 60), CAT), (.5, (10, 0, -20), CAT), (.6, (0, 0, 0), CAT)])
    out[c.name] = c

    # ------------------------------------------------------------------ FLIP: a forward somersault into a heel drop
    loaded = stance(2.4, FLIP_LOADED, pitch=12)
    out["PREPARE_FLIP"] = stance_keys(Clip("PREPARE_FLIP", .4, doc="Crouched to spring, arms swung back."), [(0, G), (.4, loaded)])
    c = Clip("FLIP", .8, doc="Springs up into a forward somersault and comes down heel first on its prey (the blow at 0.60).",
             beats=(.6,))
    c.key(0, solve(loaded))
    c.key(.1, air(TUCK_ARMS, (40, 0, 0), 4, TUCK))
    c.key(.22, air(TUCK_ARMS, (150, 0, 0), 7, TUCK), LIN)
    c.key(.34, air(TUCK_ARMS, (260, 0, 0), 7, TUCK), LIN)
    heel = {"right_leg": {"rot": V(-120, 0, 0)}, "right_shin": {"rot": V(0, 0, 0)}, "left_leg": {"rot": V(-20, 0, 0)},
            "left_shin": {"rot": V(40, 0, 0)}}
    c.key(.48, air(g(torso=(-10, 0, 0), left_arm=(-120, 0, -40), right_arm=(-120, 0, 40)), (360, 0, 0), 4, heel))
    landed = stance(2.6, g(torso=(30, 0, 0), head=(-20, 0, 0), left_arm=(20, 0, -40), right_arm=(20, 0, 40)), pitch=14)
    for t, k in ((.6, 0), (.65, .25), (.7, .5), (.75, .75), (.8, 1)):
        c.key(t, merged(solve(_between(landed, G, k)), {"hips": {"rot": V(360, 0, 0)}}))
    # The ponytail trailing the turn over, whipping down with the heel, settling after
    c.track("hair_tail", "rot", [(0, (0, 0, 0), CAT), (.1, (-40, 0, 0), CAT), (.3, (-60, 0, 0), CAT), (.5, (-20, 0, 0), CAT),
                                 (.6, (50, 0, 0), CAT), (.68, (-10, 0, 0), CAT), (.8, (0, 0, 0), CAT)])
    out[c.name] = c

    # ------------------------------------------------------------------ BACKFLIP: away from its prey
    loaded = stance(2.0, FLIP_LOADED, pitch=10)
    out["PREPARE_BACKFLIP"] = stance_keys(Clip("PREPARE_BACKFLIP", .15, doc="A quick crouch."), [(0, G), (.15, loaded)], sub=1)
    c = Clip("BACKFLIP", .6, doc="A back flip: springs at 0.10, over in the air, lands at 0.50.", beats=(.1, .5))
    c.key(0, solve(loaded))
    c.key(.12, air(TUCK_ARMS, (-60, 0, 0), 4, TUCK))
    c.key(.24, air(TUCK_ARMS, (-180, 0, 0), 6, TUCK), LIN)
    c.key(.36, air(TUCK_ARMS, (-290, 0, 0), 5, TUCK), LIN)
    landed = stance(2.2, FLIP_LOADED, pitch=12)
    for t, k in ((.5, 0), (.53, .3), (.565, .65), (.6, 1)):
        c.key(t, merged(solve(_between(landed, G, k)), {"hips": {"rot": V(-360, 0, 0)}}))
    c.track("hair_tail", "rot", [(0, (0, 0, 0), CAT), (.12, (50, 0, 0), CAT), (.3, (70, 0, 0), CAT), (.45, (20, 0, 0), CAT),
                                 (.52, (-30, 0, 0), CAT), (.6, (0, 0, 0), CAT)])
    out[c.name] = c

    # ------------------------------------------------------------------ DASH: a low glide forward
    loaded = stance(2.0, DASH_LOADED, pitch=20)
    out["PREPARE_DASH"] = stance_keys(Clip("PREPARE_DASH", .2, doc="Leaning in, arms back."), [(0, G), (.2, loaded)], sub=3)
    glide = air(DASH_LOADED, (10, 0, 0), -1.5, {"left_leg": {"rot": V(-40, 0, 0)}, "left_shin": {"rot": V(60, 0, 0)},
                                               "right_leg": {"rot": V(40, 0, 0)}, "right_shin": {"rot": V(20, 0, 0)}})
    c = Clip("DASH", .4, doc="A low glide forward, the arms streaming back.")
    c.key(0, solve(loaded)).key(.12, glide).key(.28, glide).key(.4, GUARD)
    c.track("hair_tail", "rot", [(0, (0, 0, 0), CAT), (.12, (70, 0, 0), CAT), (.28, (74, 0, 4), CAT), (.4, (0, 0, 0), CAT)])
    out[c.name] = c

    # ------------------------------------------------------------------ HURT, DEATH
    c = Clip("HURT", .35, doc="The head snaps back, the arms flinch.")
    flinch = pose(torso=(-10, 0, 0), head=(-22, 0, 8), left_arm=(14, 0, -18), right_arm=(14, 0, 18), hair_tail=(-20, 0, 0))
    c.key(0, {}).key(.06, flinch).key(.16, scaled(flinch, .4)).key(.35, {})
    out[c.name] = c
    out["DEATH"] = death_clip()
    return out


def death_clip():
    """Staggers back, drops to its knees, falls on its back and lies still."""
    c = Clip("DEATH", 1.6, doc="Staggers, the knees give, falls on its back and lies still.")
    stagger = crouch(.6, pose(torso=(-14, 14, 6), head=(-24, -10, 8), left_arm=(-20, 0, -40), right_arm=(10, 0, 34)), roll=2, pitch=8)
    kneel = crouch(3.0, pose(torso=(-4, -6, -6), head=(14, 6, -10), left_arm=(-8, 0, -24), right_arm=(-12, 0, 24)), pitch=12)
    lying = pose(torso=(-4, 0, 0), head=(10, 14, 0), left_arm=(-20, 0, -70), right_arm=(-30, 0, 64),
                 left_forearm=(-30, 0, 0), right_forearm=(-20, 0, 0), left_leg=(40, 0, -12), left_shin=(-10, 0, 0),
                 right_leg=(56, 0, 10), right_shin=(-26, 0, 0), hair_tail=(-50, 0, 0))
    lying = merged(lying, {"hips": {"rot": V(-90, 0, 0)}})
    lying = merged(lying, {"hips": {"pos": V(0, rest_drop(lying), 0)}})
    legs = {k: v for k, v in lying.items() if k in ("left_leg", "left_shin", "right_leg", "right_shin")}
    falling = merged(scaled(_without_legs(lying), .55), legs, {"hips": {"pos": V(0, -2, 2)}})
    c.key(0, {}).key(.3, stagger).key(.65, kneel).key(.95, falling).key(1.18, lying, LIN).key(1.28, merged(lying, {"hips": {"pos": V(0, -.6, 0)}})) \
        .key(1.4, lying).key(1.6, lying)
    return c


def rest_drop(p):
    import ozmek_assets as assets
    low, _ = _rig.lowest_y(assets.CUBES, to_rig(p))
    return GROUND - low


# ---------------------------------------------------------------------------------------------------- Java

# The last two numbers of HierarchicalModel.animateWalk (ms of clip per unit of limb swing / 50, and how fast the clip's
# weight reaches 1 with the walk's speed): one WALK cycle is two steps, one RUN cycle two long strides
WALK_SPEED, WALK_SCALE = 3.0, 2.5
RUN_SPEED, RUN_SCALE = 2.0, 2.0

MOVES = ["JAB", "FLURRY", "HEAVY", "SPIN", "FLIP", "BACKFLIP", "DASH"]
LOOPS = ["IDLE", "CALM", "CALM_ARMS", "WALK", "RUN", "WALK_BACK", "STRAFE_LEFT", "STRAFE_RIGHT", "AIR"]
ORDER = LOOPS + [c for m in MOVES for c in ("PREPARE_" + m, m)] + ["HURT", "DEATH"]
PAIRS = [("PREPARE_" + m, m) for m in MOVES]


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
    puts = "\n".join(f'        m.put("{n}", {n});' for n in ORDER)
    return f"""package com.waylays.arcanes.client.model;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Ozmek's keyframe animations, each an offset from the rest pose of GoblinMesh: the idle (always laid over the
 * rest), the walk and the run (weighted by its speed), the wind-up and the blow of each move (each wind-up ends on the
 * pose its blow starts from; each blow ends at rest), the flinch when hurt and the fall when it dies. Each is built by
 * its own method (all the keyframes in one class initialiser would be more code than one method may hold). Written by
 * tools/ozmek_animations.py; change that, not this.
 */
public final class OzmekAnimations {{
    /** HierarchicalModel.animateWalk's last two arguments for the walk and the run, matched to its steps. */
    public static final float WALK_SPEED = {_fl(WALK_SPEED)};
    public static final float WALK_SCALE = {_fl(WALK_SCALE)};
    public static final float RUN_SPEED = {_fl(RUN_SPEED)};
    public static final float RUN_SCALE = {_fl(RUN_SCALE)};

    private OzmekAnimations() {{}}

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


def _turns(o):
    """The same offsets with every rotation brought within half a turn (a full pirouette ends where it began)."""
    out = {}
    for p, ch in o.items():
        out[p] = dict(ch)
        if "rot" in ch:
            out[p]["rot"] = tuple(((np.array(ch["rot"], float) + 180) % 360) - 180)
    return out


# Times (s) of each clip spent in the air, where the ground is not checked
AIR = {"SPIN": (.08, .5), "FLIP": (0, .66), "BACKFLIP": (0, .56), "DASH": (.0, .4)}


def check(all_clips):
    import ozmek_assets as assets
    problems = []
    guard = GUARD
    for prep, ex in PAIRS:
        a, b = all_clips[prep], all_clips[ex]
        d = _close(_turns(_offsets(a, a.length)), _turns(_offsets(b, 0)))
        if d:
            problems.append(f"{prep} does not end where {ex} starts: {d}")
        d = _close(_turns(_offsets(b, b.length)), guard)
        if d:
            problems.append(f"{ex} does not end on guard: {d}")
        d = _close(_offsets(a, 0), guard)
        if d:
            problems.append(f"{prep} does not start on guard: {d}")
    for name in ("HURT", "IDLE"):
        for (part, ch) in all_clips[name].channels():
            if part in ("hips", "left_leg", "right_leg", "left_shin", "right_shin"):
                problems.append(f"{name} moves {part}, which would lift the feet off the ground under another clip")
    for name in [n for n in ORDER if n not in LOOPS and n != "HURT"]:
        c = all_clips[name]
        for k in range(int(c.length / .025) + 1):
            t = min(c.length, k * .025)
            air = AIR.get(name)
            if air and air[0] < t < air[1]:
                continue
            low, who = _rig.lowest_y(assets.CUBES, to_rig(_offsets(c, t)))
            if low > GROUND + (1.5 if name == "DEATH" and .6 < t < 1.2 else .45):
                problems.append(f"{name} at {t:.3f} s: {who} sinks {low - GROUND:.2f} px into the ground")
                break
            if name != "DEATH" and low < GROUND - .7:
                problems.append(f"{name} at {t:.3f} s: the feet float {GROUND - low:.2f} px above the ground")
                break
    return problems


# ---------------------------------------------------------------------------------------------------- previews

def preview(all_clips, out_dir, names=None):
    import ozmek_assets as assets
    from PIL import Image
    os.makedirs(out_dir, exist_ok=True)
    assets.pack()
    skin = Image.open(os.path.join(assets.ASSETS, "textures/entity/ozmek.png")).convert("RGBA")
    for name in names or ORDER:
        c = all_clips[name]
        step = .05 if c.length <= 1.0 else .1
        times = [round(k * step, 3) for k in range(int(round(c.length / step)) + 1)]
        imgs, labels = [], []
        for t in times:
            offs = to_rig(_offsets(c, t))
            imgs.append(_rig.render(assets.CUBES, skin, offsets=offs, yaw_deg=40, pitch_deg=12, size=(180, 230), ss=1))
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
