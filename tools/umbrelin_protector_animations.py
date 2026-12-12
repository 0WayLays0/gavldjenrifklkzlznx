#!/usr/bin/env python3
"""The Umbrelin Protector's keyframe animations, written to UmbrelinProtectorAnimations.java (vanilla AnimationDefinition).

    python3 tools/umbrelin_protector_animations.py [--preview DIR] [--clips IDLE,WALK,...]

The same tools as the Fighter's (tools/umbrelin_fighter_animations.py), without legs: the Protector floats a little above
the ground, its robe trailing, and glides rather than steps. Key poses of offsets from the rest pose (degrees, pixels with
y down); checks that it never sinks into the ground nor drifts off it, and that each wind-up ends where its blow starts.
"""
import argparse
import math
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
JAVA_OUT = os.path.join(ROOT, "src/main/java/com/waylays/arcanes/client/model/UmbrelinProtectorAnimations.java")

LIN, CAT = "LINEAR", "CATMULLROM"
GROUND = 24.0
CHANNELS = ("rot", "pos", "scale")

# ---------------------------------------------------------------------------------------------------- skeleton
# part: (parent, pivot relative to the parent in pixels (Y down), rest rotation in radians), read from
# umbrelin_protector_rig.py (the single source of truth).
sys.path.insert(0, HERE)
import umbrelin_protector_rig as _rig  # noqa: E402


def _load_skeleton():
    sk = {}
    for name, entry in _rig.SKELETON.items():
        sk[name] = (entry.get("parent"), tuple(entry["pivot"]), tuple(entry.get("rot", (0, 0, 0))))
    return sk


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
    """{part: [(origin, size)]} of the real mesh (umbrelin_protector_assets.CUBES, grown boxes)."""
    import umbrelin_protector_assets as assets
    cubes = {}
    for part, lst in assets.CUBES.items():
        for c in lst:
            g = c.get("grow", 0.0)
            g = np.array(g if isinstance(g, (tuple, list)) else (g, g, g), float)
            cubes.setdefault(part, []).append((tuple(np.array(c["origin"], float) - g),
                                               tuple(np.array(c["size"], float) + 2 * g)))
    return cubes


CUBES = _load_cubes()


def _corners(origin, size):
    o, s = np.array(origin, float), np.array(size, float)
    return np.array([o + s * np.array([i, j, k]) for i in (0, 1) for j in (0, 1) for k in (0, 1)])


PART_CORNERS = {p: np.concatenate([_corners(o, s) for o, s in lst]) for p, lst in CUBES.items() if lst}


def part_points(part, xf):
    r, t = xf[part]
    return PART_CORNERS[part] @ r.T + t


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
    """Offsets as sampled (degrees, pixels, scale factors) in umbrelin_protector_rig's form (radians, pixels, scale - 1)."""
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



GUARD = pose(torso=(8, 0, 0), head=(-6, 0, 0), left_arm=(-40, 0, -10), left_forearm=(-30, 0, 0), right_arm=(-40, 0, 10),
             right_forearm=(-30, 0, 0))
REAP_LOADED = pose(torso=(-10, 0, 0), head=(4, 0, 0), left_arm=(-160, 0, -20), left_forearm=(-20, 0, 0), right_arm=(-160, 0, 20),
                   right_forearm=(-20, 0, 0), robe_front=(-6, 0, 0))
REAP_HIT = pose(torso=(26, 0, 0), head=(-18, 0, 0), left_arm=(-50, 0, 30), left_forearm=(-10, 0, 0), right_arm=(-50, 0, -30),
                right_forearm=(-10, 0, 0), robe_back=(14, 0, 0))
WHIRL_ARMS = pose(torso=(4, 0, 0), left_arm=(0, 0, -85), left_forearm=(0, 0, 0), right_arm=(0, 0, 85), right_forearm=(0, 0, 0))
WHIRL_LOADED = merged(pose(torso=(10, 40, 0), head=(-8, -30, 0), left_arm=(-30, 0, -50), left_forearm=(-20, 0, 0), right_arm=(-20, 0, 60),
                           right_forearm=(-10, 0, 0)))
GRASP_LOADED = pose(torso=(4, 30, 0), head=(-4, -24, 0), right_arm=(20, 0, 20), right_forearm=(-60, 0, 0), left_arm=(-30, 0, -14),
                    left_forearm=(-40, 0, 0))
GRASP_HIT = pose(torso=(12, -20, 0), head=(-8, 16, 0), right_arm=(-88, 0, 0), right_forearm=(0, 0, 0), left_arm=(-20, 0, -14),
                 left_forearm=(-40, 0, 0), robe_back=(10, 0, 0))
GRASP_PULL = pose(torso=(-6, 16, 0), head=(-4, -10, 0), right_arm=(-40, 0, 20), right_forearm=(-90, 0, 0), left_arm=(-30, 0, -14),
                  left_forearm=(-40, 0, 0), robe_front=(-8, 0, 0))
WARD_LOADED = pose(torso=(14, 0, 0), head=(4, 0, 0), left_arm=(-90, 0, 40), left_forearm=(-70, 0, 0), right_arm=(-90, 0, -40),
                   right_forearm=(-70, 0, 0))
WARD_OPEN = pose(torso=(-6, 0, 0), head=(-4, 0, 0), left_arm=(-60, 0, -60), left_forearm=(-10, 0, 0), right_arm=(-60, 0, 60),
                 right_forearm=(-10, 0, 0), robe_left=(0, 0, -10), robe_right=(0, 0, 10))
NOVA_LOADED = pose(torso=(24, 0, 0), head=(-10, 0, 0), left_arm=(-60, 0, 30), left_forearm=(-90, 0, 0), right_arm=(-60, 0, -30),
                   right_forearm=(-90, 0, 0))
NOVA_HIT = pose(torso=(-16, 0, 0), head=(-14, 0, 0), left_arm=(-110, 0, -70), left_forearm=(0, 0, 0), right_arm=(-110, 0, 70),
                right_forearm=(0, 0, 0), robe_front=(-16, 0, 0), robe_back=(16, 0, 0), robe_left=(0, 0, -16), robe_right=(0, 0, 16))
CASTING = pose(torso=(-4, 0, 0), head=(-4, 0, 0), right_arm=(-96, 0, 4), right_forearm=(-4, 0, 0), left_arm=(-50, 0, -16),
               left_forearm=(-50, 0, 0))


def lift(p, y):
    """The pose risen `y` pixels (it hovers higher)."""
    return merged(p, {"hips": {"pos": V(0, -y, 0)}})


def flicker(c, length, k=1.0):
    """The shoulder flames licking up, whatever the body does."""
    n = 4
    t = [length * i / n for i in range(n + 1)]
    c.track("left_flame", "rot", [(x, (z * k, 0, -z * k), CAT) for x, z in zip(t, (0, 9, -5, 7, 0))])
    c.track("right_flame", "rot", [(x, (z * k, 0, z * k), CAT) for x, z in zip(t, (0, -7, 7, -5, 0))])


def hover(c, length, k=1.0):
    """The slow rise and fall of a body that does not touch the ground, the robe's hem stirring with it."""
    t = [length * i / 4 for i in range(5)]
    c.track("hips", "pos", [(x, (0, y * k, 0), CAT) for x, y in zip(t, (0, -.6, 0, .4, 0))])
    c.track("robe_front", "rot", [(x, (a * k, 0, 0), CAT) for x, a in zip(t, (0, 3, 0, -2, 0))])
    c.track("robe_back", "rot", [(x, (a * k, 0, 0), CAT) for x, a in zip(t, (0, -2, 0, 3, 0))])
    c.track("robe_left", "rot", [(x, (0, 0, a * k), CAT) for x, a in zip(t, (0, -3, 0, 2, 0))])
    c.track("robe_right", "rot", [(x, (0, 0, a * k), CAT) for x, a in zip(t, (0, 3, 0, -2, 0))])


def held_track(c, base, drift, times):
    """Every part of `base` drifting by `drift` (a pose of extra rotations) and back, over `times` (start, middle, end)."""
    for part, v in base.items():
        r = np.array(v["rot"])
        d = np.array(drift.get(part, {}).get("rot", (0, 0, 0)))
        c.track(part, "rot", [(times[0], tuple(r), CAT), (times[1], tuple(r + d), CAT), (times[2], tuple(r), CAT)])


def glide(name, length, lean, robe, arms=None, doc=""):
    """Gliding one way: the body leaning into it, the robe trailing behind, a slight sway."""
    c = Clip(name, length, loop=True, doc=doc)
    lx, lz = lean
    rf, rb, rl, rr = robe
    c.track("torso", "rot", [(0, (lx, -3, lz), CAT), (length / 2, (lx, 3, lz), CAT), (length, (lx, -3, lz), CAT)])
    c.track("head", "rot", [(0, (-lx * .6, 3, -lz * .6), CAT), (length / 2, (-lx * .6, -3, -lz * .6), CAT), (length, (-lx * .6, 3, -lz * .6), CAT)])
    c.track("robe_front", "rot", [(0, (rf, 0, 2), CAT), (length / 2, (rf * 1.2, 0, -2), CAT), (length, (rf, 0, 2), CAT)])
    c.track("robe_back", "rot", [(0, (rb, 0, -2), CAT), (length / 2, (rb * 1.2, 0, 2), CAT), (length, (rb, 0, -2), CAT)])
    c.track("robe_left", "rot", [(0, (rf * .4, 0, rl), CAT), (length / 2, (rf * .5, 0, rl * 1.2), CAT), (length, (rf * .4, 0, rl), CAT)])
    c.track("robe_right", "rot", [(0, (rf * .4, 0, rr), CAT), (length / 2, (rf * .5, 0, rr * 1.2), CAT), (length, (rf * .4, 0, rr), CAT)])
    for part, v in (arms or {}).items():
        r = np.array(v["rot"])
        c.track(part, "rot", [(0, tuple(r), CAT), (length / 2, tuple(r * 1.1), CAT), (length, tuple(r), CAT)])
    flicker(c, length, 1.4)
    return c


def keys(c, frames, interp=CAT):
    for t, p in frames:
        c.key(t, p, interp)
    return c


def clips():
    out = {}
    G = GUARD

    c = Clip("IDLE", 3.0, loop=True, doc="On guard, hovering: the blades held out, rising and falling slowly, the flames licking.")
    held_track(c, GUARD, pose(torso=(2, 0, 0), head=(-2, 5, 0), left_arm=(-4, 0, -2), right_arm=(-4, 0, 2),
                              left_forearm=(-5, 0, 0), right_forearm=(-5, 0, 0)), (0, 1.5, 3.0))
    hover(c, 3.0)
    flicker(c, 3.0)
    out[c.name] = c

    c = Clip("CALM", 4.0, loop=True, doc="At ease (out of a fight): hovering, arms hanging, the hood turning slowly.")
    held_track(c, pose(torso=(0, 0, 0), head=(0, 0, 0), left_arm=(0, 0, 0), right_arm=(0, 0, 0)),
               pose(torso=(2, 4, 0), head=(-3, -20, 2), left_arm=(-3, 0, -2), right_arm=(-3, 0, 2)), (0, 2.0, 4.0))
    hover(c, 4.0, 1.2)
    flicker(c, 4.0, .7)
    out[c.name] = c

    c = Clip("CALM_ARMS", 1.0, loop=True, doc="Gliding at ease: the arms swaying a little (played with the glide, out of a fight).")
    c.track("left_arm", "rot", [(0, (-8, 0, 0), CAT), (.5, (8, 0, 0), CAT), (1.0, (-8, 0, 0), CAT)])
    c.track("right_arm", "rot", [(0, (8, 0, 0), CAT), (.5, (-8, 0, 0), CAT), (1.0, (8, 0, 0), CAT)])
    out[c.name] = c

    out["WALK"] = glide("WALK", 1.0, (8, 0), (10, 14, -4, 4), doc="Gliding forward: leaning into it, the robe trailing behind.")
    out["WALK_BACK"] = glide("WALK_BACK", 1.0, (-6, 0), (-10, -8, 4, -4), doc="Drifting back on guard: leaning back, the robe trailing ahead.")
    out["STRAFE_LEFT"] = glide("STRAFE_LEFT", 1.0, (2, -8), (3, 3, 10, 10), doc="Drifting to its left on guard, leaning into it, the robe trailing right.")
    out["STRAFE_RIGHT"] = glide("STRAFE_RIGHT", 1.0, (2, 8), (3, 3, -10, -10), doc="Drifting to its right on guard, leaning into it, the robe trailing left.")
    out["RUN"] = glide("RUN", .8, (20, 0), (24, 32, -8, 8), arms=pose(left_arm=(30, 0, -10), right_arm=(30, 0, 10), left_forearm=(-10, 0, 0),
                                                                    right_forearm=(-10, 0, 0)),
                       doc="Rushing in a fast glide: bent forward, the arms swept back, the robe streaming out behind.")

    c = Clip("AIR", 1.0, loop=True, doc="Falling or rising fast: the robe lifting, the arms out.")
    for part, v in (("left_arm", (-16, 0, -36)), ("right_arm", (-16, 0, 36)), ("torso", (4, 0, 0)), ("head", (-6, 0, 0)),
                    ("robe_front", (-18, 0, 0)), ("robe_back", (20, 0, 0)), ("robe_left", (0, 0, -16)), ("robe_right", (0, 0, 16))):
        c.track(part, "rot", [(0, v, CAT), (.5, tuple(x * 1.1 for x in v), CAT), (1.0, v, CAT)])
    out[c.name] = c

    # ------------------------------------------------------------------ REAP: both blades brought down crosswise
    out["PREPARE_REAP"] = keys(Clip("PREPARE_REAP", .6, doc="Both blades raised high over the hood, rearing back."),
                               [(0, G), (.35, blend(G, lift(REAP_LOADED, 1.5), .85)), (.6, lift(REAP_LOADED, 1.5))])
    out["REAP"] = keys(Clip("REAP", .55, doc="Both blades brought down crosswise in front of it, the cut at 0.15.", beats=(.15,)),
                       [(0, lift(REAP_LOADED, 1.5)), (.15, REAP_HIT), (.3, REAP_HIT), (.42, blend(REAP_HIT, G, .6)), (.55, G)])

    # ------------------------------------------------------------------ WHIRL: spins twice, blades out
    c = Clip("PREPARE_WHIRL", .5, doc="Wound round, the blades drawn in.")
    keys(c, [(0, G), (.5, WHIRL_LOADED)])
    out[c.name] = c
    c = Clip("WHIRL", .9, doc="Spins round twice with both blades held out (cuts at 0.30 and 0.60).", beats=(.3, .6))
    c.key(0, WHIRL_LOADED)
    for k, t in enumerate((.12, .24, .36, .48, .6, .72)):
        c.key(t, merged(lift(WHIRL_ARMS, 1.2), {"hips": {"rot": V(0, -120 * (k + 1), 0)}}), LIN)
    c.key(.9, merged(G, {"hips": {"rot": V(0, -720, 0)}}))
    out[c.name] = c

    # ------------------------------------------------------------------ GRASP: a hand of shadow seizes its prey and drags it in
    out["PREPARE_GRASP"] = keys(Clip("PREPARE_GRASP", .5, doc="The right hand drawn back, claws spread."), [(0, G), (.5, GRASP_LOADED)])
    out["GRASP"] = keys(Clip("GRASP", .8, doc="Thrusts the hand out at 0.15 (a hand of shadow seizes its prey), then drags it in by 0.50.",
                             beats=(.15, .5)),
                        [(0, GRASP_LOADED), (.15, GRASP_HIT), (.25, GRASP_HIT), (.5, GRASP_PULL), (.65, blend(GRASP_PULL, G, .5)), (.8, G)])

    # ------------------------------------------------------------------ WARD: a shield of shadow on itself and its allies
    out["PREPARE_WARD"] = keys(Clip("PREPARE_WARD", .4, doc="The blades crossed before the hood."), [(0, G), (.4, WARD_LOADED)])
    out["WARD"] = keys(Clip("WARD", .8, doc="Throws the blades open at 0.20, raising a ward round itself and its allies.", beats=(.2,)),
                       [(0, WARD_LOADED), (.2, lift(WARD_OPEN, 1.0)), (.5, lift(WARD_OPEN, .8)), (.8, G)])

    # ------------------------------------------------------------------ NOVA: rises and bursts in violet flame
    out["PREPARE_NOVA"] = keys(Clip("PREPARE_NOVA", .9, doc="Rises, curled round itself, the blades drawn in to its chest."),
                               [(0, G), (.5, blend(G, lift(NOVA_LOADED, 3), .8)), (.9, lift(NOVA_LOADED, 3.5))])
    out["NOVA"] = keys(Clip("NOVA", .7, doc="Flings itself open at 0.15: a burst of violet flame all round.", beats=(.15,)),
                       [(0, lift(NOVA_LOADED, 3.5)), (.15, lift(NOVA_HIT, 3)), (.35, lift(NOVA_HIT, 2.4)), (.55, blend(lift(NOVA_HIT, 1), G, .6)),
                        (.7, G)])

    # ------------------------------------------------------------------ CAST, DODGE, HURT, DEATH
    c = Clip("CAST", 1.0, doc="Casting: the right hand held out to its prey, the left drawn in, pulsing.")
    keys(c, [(0, G), (.25, lift(CASTING, .6)), (.6, lift(merged(CASTING, pose(right_arm=(-6, 0, 0), right_forearm=(-6, 0, 0))), .9)),
             (1.0, lift(CASTING, .6))])
    out[c.name] = c

    c = Clip("DODGE", .4, doc="Blinks aside: squeezed thin and thrown sideways, then whole again.")
    blink = merged(pose(torso=(-6, 0, 12), head=(4, 0, -8), robe_left=(0, 0, -14), robe_right=(0, 0, -14)),
                   {"hips": {"pos": V(2.5, -.8, .8), "scale": V(.7, 1.08, .7)}})
    c.key(0, {}).key(.08, blink).key(.2, scaled(blink, .5)).key(.4, {})
    out[c.name] = c

    c = Clip("HURT", .35, doc="Recoils, the hood snapping back, the arms flinching.")
    flinch = pose(torso=(-10, 0, 0), head=(-16, 0, 6), left_arm=(12, 0, -12), right_arm=(12, 0, 12), robe_front=(10, 0, 0))
    c.key(0, {}).key(.06, flinch).key(.16, scaled(flinch, .4)).key(.35, {})
    out[c.name] = c

    c = Clip("DEATH", 1.6, doc="Writhes, sags and sinks into its own robe, which crumples to the ground and fades into a heap.")
    writhe = pose(torso=(-18, 10, 8), head=(-26, -10, 10), left_arm=(-120, 0, -40), right_arm=(-40, 0, 50), left_forearm=(-20, 0, 0))
    sag = pose(torso=(36, 0, -6), head=(30, 6, -10), left_arm=(10, 0, -16), right_arm=(14, 0, 18), left_forearm=(-10, 0, 0),
               right_forearm=(-10, 0, 0))
    heap = merged(pose(torso=(50, 0, 0), head=(30, 0, 0), left_arm=(20, 0, -30), right_arm=(20, 0, 30),
                       robe_front=(-40, 0, 0), robe_back=(40, 0, 0), robe_left=(0, 0, -40), robe_right=(0, 0, 40)),
                  {"hips": {"pos": V(0, 9, 0), "scale": V(1.15, .35, 1.15)}})
    c.key(0, {}).key(.3, writhe).key(.7, sag).key(1.2, heap).key(1.6, heap)
    out[c.name] = c
    return out


# ---------------------------------------------------------------------------------------------------- Java

# The last two numbers of HierarchicalModel.animateWalk (ms of clip per unit of limb swing / 50, and how fast the clip's
# weight reaches 1 with the walk's speed): one WALK cycle is two steps, one RUN cycle two long strides
WALK_SPEED, WALK_SCALE = 3.0, 2.5
RUN_SPEED, RUN_SCALE = 2.0, 2.0

MOVES = ["REAP", "WHIRL", "GRASP", "WARD", "NOVA"]
LOOPS = ["IDLE", "CALM", "CALM_ARMS", "WALK", "RUN", "WALK_BACK", "STRAFE_LEFT", "STRAFE_RIGHT", "AIR"]
ORDER = LOOPS + [c for m in MOVES for c in ("PREPARE_" + m, m)] + ["CAST", "DODGE", "HURT", "DEATH"]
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
 * The Umbrelin Protector's keyframe animations, each an offset from the rest pose of UmbrelinProtectorMesh: its guard, its ease,
 * its glide, the wind-up and the blow of each move (each wind-up ends on the pose its blow starts from; each blow ends
 * on guard), its cast, its dodge, the flinch when hurt and the fall when it dies. {{@link #ALL}} has them by name. Each is built by
 * its own method (all the keyframes in one class initialiser would be more code than one method may hold). Written by
 * tools/umbrelin_protector_animations.py; change that, not this.
 */
public final class UmbrelinProtectorAnimations {{
    /** HierarchicalModel.animateWalk's last two arguments for the walk and the run, matched to its steps. */
    public static final float WALK_SPEED = {_fl(WALK_SPEED)};
    public static final float WALK_SCALE = {_fl(WALK_SCALE)};
    public static final float RUN_SPEED = {_fl(RUN_SPEED)};
    public static final float RUN_SCALE = {_fl(RUN_SCALE)};

    private UmbrelinProtectorAnimations() {{}}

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


# How high its lowest point may float above the ground (it hovers; a lunge or a rise lifts it more)
FLOAT_MAX = 6.0


def check(all_clips):
    import umbrelin_protector_assets as assets
    problems = []
    guard = _offsets(all_clips["PREPARE_" + MOVES[0]], 0)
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
    for name in ORDER:
        c = all_clips[name]
        for k in range(int(c.length / .025) + 1):
            t = min(c.length, k * .025)
            low, who = _rig.lowest_y(assets.CUBES, to_rig(_offsets(c, t)))
            if low > GROUND + (.3 if name == "DEATH" else -.1):
                problems.append(f"{name} at {t:.3f} s: {who} touches or sinks into the ground ({low - GROUND:.2f} px)")
                break
            if name != "DEATH" and low < GROUND - FLOAT_MAX:
                problems.append(f"{name} at {t:.3f} s: it drifts {GROUND - low:.2f} px off the ground")
                break
    return problems


# ---------------------------------------------------------------------------------------------------- previews

def preview(all_clips, out_dir, names=None):
    import umbrelin_protector_assets as assets
    from PIL import Image
    os.makedirs(out_dir, exist_ok=True)
    assets.pack()
    skin = Image.open(os.path.join(assets.ASSETS, "textures/entity/umbrelin_protector.png")).convert("RGBA")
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
