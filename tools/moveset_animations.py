#!/usr/bin/env python3
"""The three weapons' Epic Fight movesets, keyed with the rig of ef_rig.py: all new animations.

They are keyed the way fight animation is drawn: every blow has its wind-up, its strike at full stretch and its
follow-through. The arms work away from the body: the weapon arm reaches out along the whole arc, the free arm
swings the other way (pointing at the foe on the wind-up, flung back on the strike), as a fencer's or a thrower's
does. The stances are wide and low, the lunges deep, and the hips and the spine turn into every blow.

- The Soldier's Longsword: a hand-and-a-half sword, fought mostly in the right hand with the left arm free, as Epic
  Fight's own longsword is, and in both hands for its heaviest blows: a great diagonal cut from over the shoulder, a
  rising cut, a cut across at head height, a lunging thrust aimed along the blade, a leaping two-handed slam; its art,
  the Murder-Stroke, turns it round and swings the hilt as a hammer.
- The Glitch Blade: a black shard of a sword that does not keep to time; its blows stutter, skip frames, rewind and
  start again; it steps out of one place into another; its art, Desync, is three such blinks through those in front.
- The Ring Chakrams: a ring blade in each hand, the arms spread like wings: back-hand and fore-hand cuts flung wide, a
  scissor cut, a spin with both arms out, a ring of light thrown; its art, Orbit, a whirl of three spins flinging two
  rings of light.

Units and axes are ef_rig.py's: blocks and degrees; x to the body's right, y forward, z up; feet on z = 0. Hands are
mostly given in the chest's own frame, by the direction the arm points from its shoulder (an azimuth, 0 straight ahead
of the chest and positive to its right, and an elevation) and how far the hand is from the shoulder (0.57 is a
straight arm). Each move gives its keys as (time in seconds, pose values, ease into the key); the timings of the blows
(when they can land) are written beside each move and must match the ones the Java side gives Epic Fight
(compat/epicfight/EfAnimations).

Called by gen_assets.py, or run alone: writes the animations into
assets/arcanes_oublies/animmodels/animations/biped/combat/ and their data (layers, trails) next to them; with
--preview <dir> it also draws each one as a contact sheet there.
"""
import json
import math
import os
import sys

import numpy as np

import ef_rig as rig

OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "arcanes_oublies",
                   "animmodels", "animations", "biped", "combat")

# --- stances ------------------------------------------------------------------------------------------------------------
# Where the feet stand from the hips' spot on the ground; each wants the hips lowered by about the drop noted.

#: On guard, the left foot forward, the feet wide, the knees bent (drop 0.1 - 0.16).
READY_L = {"foot_l": (-0.2, 0.3, 0.0), "foot_r": (0.3, -0.24, 0.0), "toe_l": -10.0, "toe_r": 55.0}
#: On guard, the right foot forward.
READY_R = {"foot_l": (-0.3, -0.24, 0.0), "foot_r": (0.2, 0.3, 0.0), "toe_l": -55.0, "toe_r": 10.0}
#: Feet wide and square (up to 0.2).
WIDE = {"foot_l": (-0.32, 0.04, 0.0), "foot_r": (0.32, 0.0, 0.0), "toe_l": -22.0, "toe_r": 22.0}
#: A deep squat, the knees out over the toes (0.24 - 0.34).
HORSE = {"foot_l": (-0.42, 0.04, 0.0), "foot_r": (0.42, -0.04, 0.0), "toe_l": -35.0, "toe_r": 35.0}
#: Deep lunges: the front knee well bent, the back leg stretched straight (0.26 - 0.32).
LUNGE_R = {"foot_r": (0.2, 0.45, 0.0), "foot_l": (-0.24, -0.58, 0.0), "toe_r": 8.0, "toe_l": -55.0}
LUNGE_L = {"foot_l": (-0.2, 0.45, 0.0), "foot_r": (0.24, -0.58, 0.0), "toe_l": -8.0, "toe_r": 55.0}
#: Off the ground: the knees drawn up.
TUCKED = {"foot_l": (-0.15, 0.08, 0.3), "foot_r": (0.15, -0.12, 0.38), "toe_l": -10.0, "toe_r": 10.0}

#: The shoulders in the chest's frame (right, forward, up from the chest joint).
SHOULDER_R = (0.375, 0.0, 0.28)
SHOULDER_L = (-0.375, 0.0, 0.28)
#: Where an elbow points by default (the chest's frame): down, a little out and back.
ELBOW_R = (0.6, -0.3, -1.0)
ELBOW_L = (-0.6, -0.3, -1.0)
#: An elbow raised and out, leading a blow from over the shoulder.
ELBOW_UP = (1.0, -0.15, 0.45)


# --- small helpers ------------------------------------------------------------------------------------------------------

def pose(*parts, **values):
    out = {}
    for p in parts:
        out.update(p)
    out.update(values)
    return out


def d3(az, el):
    """A direction in the chest's frame from an azimuth (degrees, 0 straight ahead, positive to the right) and an
    elevation (degrees up)."""
    a, e = math.radians(az), math.radians(el)
    return (math.sin(a) * math.cos(e), math.cos(a) * math.cos(e), math.sin(e))


def reach(shoulder, az, el, r=0.55):
    """Where a hand is with the arm out towards (az, el) from that shoulder, {@code r} from it (0.57 is straight)."""
    d = d3(az, el)
    return tuple(shoulder[i] + r * d[i] for i in range(3))


def R(az, el, r=0.55):
    """The right hand, the arm out towards (az, el)."""
    return reach(SHOULDER_R, az, el, r)


def L(az, el, r=0.55):
    """The left hand, the arm out towards (az, el) (to the left is a negative azimuth)."""
    return reach(SHOULDER_L, az, el, r)


def lerp(a, b, u):
    if isinstance(a, tuple):
        return tuple(a[i] + (b[i] - a[i]) * u for i in range(len(a)))
    return a + (b - a) * u


def smooth(u):
    return u * u * (3 - 2 * u)


def path(points, u):
    """A point along a polyline of points (tuples) at u in [0, 1] (evenly by segment)."""
    n = len(points) - 1
    k = min(n - 1, int(u * n))
    return lerp(points[k], points[k + 1], u * n - k)


def dpath(dirs, u):
    """A direction along a chain of directions at u in [0, 1] (slerp between them)."""
    n = len(dirs) - 1
    k = min(n - 1, int(u * n))
    return tuple(rig._turn(np.array(dirs[k], float), np.array(dirs[k + 1], float), u * n - k))


def body(u, frm, to):
    """Body values (twist, yaw, lean, drop, move...) blended from {@code frm} to {@code to}."""
    out = {}
    for k in frm:
        out[k] = lerp(frm[k], to[k], u) if k in to else frm[k]
    return out


def stance(frm, to, u, lift=0.1):
    """The feet stepping from one stance to the other (u in [0, 1]); the foot that travels most leaves the ground on
    the way."""
    v = smooth(min(1.0, max(0.0, u)))
    travel = {s: math.dist(frm["foot_" + s][:2], to["foot_" + s][:2]) for s in "rl"}
    out = {}
    for s in "rl":
        f = list(lerp(frm["foot_" + s], to["foot_" + s], v))
        if travel[s] > 0.08 and travel[s] >= travel["l" if s == "r" else "r"]:
            f[2] += lift * math.sin(math.pi * v)
        out["foot_" + s] = tuple(f)
        out["toe_" + s] = lerp(frm["toe_" + s], to["toe_" + s], v)
    return out


def hilt(hand, blade):
    """Where the left hand grips, just below the right one, on a hilt held at {@code hand} pointing {@code blade}."""
    b = np.array(blade, float)
    b /= np.linalg.norm(b)
    return tuple(np.array(hand, float) - 0.16 * b)


# --- poses --------------------------------------------------------------------------------------------------------------

def one(hand, blade, left=None, edge=None, elbow=None, **values):
    """The weapon in the right hand; the left hand free where asked (None: hanging). All in the chest's frame."""
    out = {"space_r": "chest", "hand_r": hand, "blade_r": blade, "edge_r": edge, "elbow_r": elbow or ELBOW_R,
           "space_l": "chest", "hand_l": left, "blade_l": None, "edge_l": None, "elbow_l": ELBOW_L, "grip": "one"}
    out.update(values)
    return out


def two(hand, blade, edge=None, elbow=None, **values):
    """Both hands on the hilt: the right one at {@code hand}, the left one just below it."""
    out = {"space_r": "chest", "hand_r": hand, "blade_r": blade, "edge_r": edge, "elbow_r": elbow or ELBOW_R,
           "space_l": "chest", "hand_l": hilt(hand, blade), "blade_l": blade, "edge_l": None, "elbow_l": ELBOW_L,
           "grip": "two"}
    out.update(values)
    return out


def let_go(two_handed):
    """The same pose with the left hand let go of the hilt (to swing free from there)."""
    return pose(two_handed, grip="one", blade_l=None)


def rings(right, left, **values):
    """((hand, ring), (hand, ring)) for the right and the left ring, in the chest's frame."""
    out = {"space_r": "chest", "space_l": "chest", "grip": "one", "elbow_r": ELBOW_R, "elbow_l": ELBOW_L,
           "hand_r": right[0], "blade_r": right[1], "hand_l": left[0], "blade_l": left[1]}
    out.update(values)
    return out


# --- arcs ---------------------------------------------------------------------------------------------------------------

def swing(shoulder, frm, to, r=(0.55, 0.57), lag=(25.0, -15.0), lift=35.0):
    """A one-handed arc: the arm sweeps from (az, el) {@code frm} to {@code to} round its shoulder, {@code r} out; the
    blade stands {@code lift} degrees above the arm's line and lags {@code lag} degrees behind it along the sweep
    (behind at the start, ahead at the end: the whip of a cut)."""
    sweep = 1.0 if to[0] >= frm[0] else -1.0

    def at(u):
        az, el = lerp(frm[0], to[0], u), lerp(frm[1], to[1], u)
        hand = reach(shoulder, az, el, lerp(r[0], r[1], u))
        blade = d3(az - sweep * lerp(lag[0], lag[1], u), min(80.0, el + lift))
        return hand, blade
    return at


def along(hands, blades):
    """A blow through given points and blade directions."""
    return lambda u: (path(hands, u), dpath(blades, u))


def free(frm, to, r=(0.55, 0.55)):
    """The free left arm swinging from (az, el) to (az, el)."""
    return lambda u: L(lerp(frm[0], to[0], u), lerp(frm[1], to[1], u), lerp(r[0], r[1], u))


def with_left(at, left):
    """A right-hand arc and the free left arm with it: (hand, blade, left hand)."""
    return lambda u: (*at(u), left(u) if callable(left) else left)


def ring_pair(right, left):
    """Two rings' arcs, each (hand, ring) at u."""
    return lambda u: (right(u), left(u))


def mirror(at):
    """The same arc for the left arm."""
    def m(u):
        hand, blade = at(u)
        return (-hand[0], hand[1], hand[2]), (-blade[0], blade[1], blade[2])
    return m


def arc_keys(t0, t1, n, at, accel=0.55, first_ease="inout"):
    """{@code n + 1} keys from {@code t0} to {@code t1}, {@code at(u)} giving the pose at u in [0, 1]; they come faster
    towards the end (the blow speeds up into the hit)."""
    keys = []
    for i in range(n + 1):
        u = i / n
        g = u + accel * u * (1 - u)
        keys.append((t0 + (t1 - t0) * g, at(u), first_ease if i == 0 else "linear"))
    return keys


def sweep(t0, t1, n, at, b0, b1, st0, st1, make, step=(0.0, 1.0), glitch=()):
    """A blow along an arc from t0 to t1: {@code at(u)} gives what {@code make} takes for the hands and weapons, the
    body goes from b0 to b1 and the feet step from st0 to st1 over the stretch {@code step} of it. {@code glitch}:
    stretches (u0, u1) of it skipped, the pose holding then jumping over them (frames dropped)."""
    def pose_at(u):
        v = (u - step[0]) / max(1e-6, step[1] - step[0])
        return make(*at(u), **body(u, b0, b1), **stance(st0, st1, v))
    keys = arc_keys(t0, t1, n, pose_at)
    for ua, ub in glitch:
        keep = [k for k in keys if not ua < (k[0] - t0) / (t1 - t0) < ub]
        tb = t0 + (t1 - t0) * ub
        keep += [(tb - 0.001, pose_at(ua), "linear"), (tb, pose_at(ub), "step")]
        keys = sorted(keep, key=lambda k: k[0])
    return keys


def loop(name, length, base, breath, info, twitch=None):
    """A held stance that breathes (and, for the glitch, twitches): starts and ends on {@code base}."""
    keys = [(0.0, base), (length / 2, pose(base, **breath), "inout")]
    if twitch:
        keys = [(0.0, base), (1.0, pose(base, **breath), "inout"), (1.0333, twitch, "step"), (1.1, twitch),
                (1.1333, pose(base, **breath), "step")]
    keys.append((length, base, "inout"))
    return rig.Move(name, length, keys), info


#: How a held stance plays: over the whole body when idle, on the arms only (a layer over Epic Fight's own walk, run,
#: jump, sneak...) otherwise, as Epic Fight's own hold animations do.
HOLD_LAYER = {"layer": "COMPOSITE_LAYER", "priority": "LOWEST",
              "masks": [{"livingmotion": "IDLE", "type": "none"}, {"livingmotion": "ALL", "type": "arms"}]}
#: How a guard plays while blocking: over the hips and the upper body, the legs going on with whatever they do (standing,
#: walking), as Epic Fight's own guards do. The hips are hardly lowered in a guard: the legs are not the guard's, and
#: a lower hip over straight legs would squash the body.
GUARD_LAYER = {"layer": "COMPOSITE_LAYER", "priority": "HIGH",
               "masks": [{"livingmotion": "ALL", "type": "root_upper_joints"}]}


# --- the Soldier's Longsword (mostly one hand, both for the heaviest blows) --------------------------------------------

#: On guard: the sword up before the body in the right hand, the left arm out towards the foe.
LS_READY = one(R(30, -8, 0.52), d3(10, 60), L(-38, -8, 0.5), elbow=(1.0, -0.3, -0.4), yaw=18, twist=8, drop=0.12, lean=3,
               **READY_L)
LS = {"weapon": "blade:1.25"}


def longsword_moves():
    moves = []
    # 1. The great cut: the sword drawn back over the right shoulder, the elbow high and the left arm aimed at the foe;
    # then down through the body at full stretch, stepping into a deep lunge, the left arm flung back
    b0 = dict(yaw=28, twist=32, lean=-8, drop=0.14, move=(0.0, 0.0))
    b1 = dict(yaw=-24, twist=-46, lean=22, drop=0.3, move=(0.0, 0.55))
    wind = ((0.5, -0.06, 0.6), d3(165, 42))
    cut = along([wind[0], R(55, 45, 0.5), R(15, 12, 0.57), R(-25, -25, 0.57), R(-38, -38, 0.56)],
                [wind[1], d3(60, 70), d3(5, 22), d3(-45, -35), d3(-75, -50)])
    keys = [(0.0, LS_READY), (0.16, one(*wind, L(-60, 15), elbow=ELBOW_UP, **b0, **READY_L), "out")]
    keys += sweep(0.19, 0.34, 7, with_left(cut, free((-60, 15), (-115, 8))), b0, b1, READY_L, LUNGE_R, one, step=(0.15, 0.7))
    keys += [(0.48, one(R(-42, -40, 0.55), d3(-95, -50), L(-118, 6), **dict(b1, yaw=-26, twist=-50, lean=24, drop=0.31,
                                                                                 move=(0.0, 0.58)), **LUNGE_R), "out"),
             (0.85, pose(LS_READY, move=(0.0, 0.58)), "inout")]
    moves.append((rig.Move("longsword_auto1", 0.85, keys), dict(LS, hits=[(0.22, 0.36)])))

    # 2. The rising cut: from low on the left up through the body to high over the right shoulder, the left arm
    # swinging back as the body unwinds
    b0 = dict(yaw=-22, twist=-46, lean=14, drop=0.27, move=(0.0, 0.0))
    b1 = dict(yaw=24, twist=44, lean=-4, drop=0.12, move=(0.0, 0.42))
    coil = one(R(-30, -50, 0.5), d3(-130, -25), L(-65, -5, 0.52), **b0, **LUNGE_R)
    rise = along([R(-30, -50, 0.5), R(-5, -15, 0.56), R(35, 25, 0.57), R(75, 55, 0.56)],
                 [d3(-130, -25), d3(-30, 0), d3(40, 40), d3(110, 72)])
    keys = [(0.0, one(R(-42, -40, 0.55), d3(-95, -50), L(-118, 6), **dict(b0, yaw=-26, twist=-50), **LUNGE_R)),
            (0.12, coil, "out")]
    keys += sweep(0.15, 0.3, 7, with_left(rise, free((-65, -5), (-130, 28))), b0, b1, LUNGE_R, READY_L, one, step=(0.2, 0.8))
    keys += [(0.44, one(R(82, 60, 0.55), d3(135, 72), L(-132, 28), **dict(b1, yaw=26, twist=46, lean=-5, move=(0.0, 0.44)),
                        **READY_L), "out"),
             (0.8, pose(LS_READY, move=(0.0, 0.44)), "inout")]
    moves.append((rig.Move("longsword_auto2", 0.8, keys), dict(LS, hits=[(0.17, 0.32)])))

    # 3. The cut across: the arm cocked far back at the right, the left arm aimed; one flat sweep at head height, the
    # arm straight, the body turning right round to the left, the left arm flung back
    b0 = dict(yaw=30, twist=44, lean=-4, drop=0.14, move=(0.0, 0.0))
    b1 = dict(yaw=-26, twist=-48, lean=12, drop=0.2, move=(0.0, 0.45))
    across = swing(SHOULDER_R, (110, 28), (-48, 8), r=(0.5, 0.57), lag=(55, -30), lift=12)
    keys = [(0.0, LS_READY), (0.13, one(*across(0.0), L(-75, 15), **b0, **READY_L), "out")]
    keys += sweep(0.16, 0.31, 7, with_left(across, free((-75, 15), (-150, 12))), b0, b1, READY_L, LUNGE_R, one,
                  step=(0.2, 0.75))
    keys += [(0.45, one(R(-55, 4, 0.55), d3(-100, 6), L(-152, 10), **dict(b1, yaw=-28, twist=-50, drop=0.21,
                                                                            move=(0.0, 0.47)), **LUNGE_R), "out"),
             (0.85, pose(LS_READY, move=(0.0, 0.47)), "inout")]
    moves.append((rig.Move("longsword_auto3", 0.85, keys), dict(LS, hits=[(0.18, 0.33)])))

    # 4. The thrust: the hilt drawn up by the right temple, the point at the foe's face, the left hand out along the
    # blade aiming it; then a long lunge, the sword arm straight out, the left arm flung back
    ox_hand, ox_blade = (0.12, 0.1, 0.42), d3(-8, -4)
    aim = tuple(np.array(ox_hand) + 0.25 * np.array(ox_blade))
    ox = one(ox_hand, ox_blade, aim, elbow=ELBOW_UP, yaw=30, twist=36, drop=0.16, lean=-4, **READY_L)
    thrust = one(R(-4, 6, 0.57), d3(-3, 4), L(-160, 14), yaw=-12, twist=-22, lean=20, drop=0.32, move=(0.0, 0.95), **LUNGE_R)
    keys = [(0.0, LS_READY), (0.2, ox, "out"), (0.26, pose(ox, drop=0.2, lean=-8), "inout"),
            (0.36, thrust, "in"), (0.52, pose(thrust, move=(0.0, 1.0), drop=0.33), "out"),
            (1.0, pose(LS_READY, move=(0.0, 1.0)), "inout")]
    moves.append((rig.Move("longsword_auto4", 1.0, keys), dict(LS, hits=[(0.29, 0.44)])))

    # Dash: crouched, then a leap with the sword up over the head in both hands, landing in a squat with a slam
    airborne = dict(foot_r=(0.16, 0.2, 0.32), foot_l=(-0.16, -0.28, 0.2), toe_r=6.0, toe_l=-20.0)
    up = ((0.05, 0.05, 0.72), (0.0, -0.77, 0.64))
    b0 = dict(yaw=0, twist=0, lean=-12, drop=-0.22, move=(0.0, 0.85))
    b1 = dict(yaw=-6, twist=-8, lean=30, drop=0.36, move=(0.0, 1.7))
    slam = along([up[0], (0.03, 0.42, 0.48), (0.02, 0.42, 0.04)], [up[1], d3(0, 55), d3(0, -5)])
    keys = [(0.0, LS_READY), (0.1, two((0.12, 0.3, 0.05), d3(10, 55), yaw=14, twist=10, lean=18, drop=0.28, **HORSE), "out"),
            (0.18, two(*up, elbow=ELBOW_UP, **b0, **airborne), "out")]
    keys += sweep(0.2, 0.32, 6, slam, b0, b1, airborne, HORSE, two, step=(0.5, 0.9))
    landed = two((0.02, 0.4, 0.02), d3(0, -8), **dict(b1, lean=30, drop=0.37))
    keys += [(0.45, landed, "out"), (0.451, let_go(landed)), (0.9, pose(LS_READY, move=(0.0, 1.7)), "inout")]
    moves.append((rig.Move("longsword_dash", 0.9, keys), dict(LS, hits=[(0.22, 0.36)])))

    # In the air: both hands, the sword over the head, then straight down in front
    b0 = dict(lean=-10, drop=-0.05)
    b1 = dict(lean=26, drop=0.12)
    down = along([up[0], (0.03, 0.42, 0.45), (0.02, 0.42, 0.04)], [up[1], d3(0, 50), d3(0, -8)])
    keys = [(0.0, two(*up, elbow=ELBOW_UP, **b0, **TUCKED))]
    keys += sweep(0.06, 0.18, 5, down, b0, b1, TUCKED, READY_L, two, step=(0.6, 1.0))
    landed = two((0.02, 0.4, 0.02), d3(0, -12), **b1, **READY_L)
    keys += [(0.34, landed, "out"), (0.341, let_go(landed)), (0.7, LS_READY, "inout")]
    moves.append((rig.Move("longsword_air", 0.7, keys), dict(LS, hits=[(0.06, 0.24)])))

    # The Murder-Stroke: both hands slide up onto the blade, the sword turned round and raised high over the head, the
    # hilt swung down as a hammer into a deep lunge
    flip = dict(slide_r=0.62)
    keys = [(0.0, LS_READY),
            (0.22, two((0.12, 0.22, 0.28), (-0.25, 0.3, -0.92), yaw=20, twist=26, drop=0.1, **flip, **READY_L), "inout"),
            (0.46, two((0.08, 0.0, 0.66), (-0.1, 0.55, -0.83), yaw=24, twist=34, drop=0.06, lean=-12, elbow=ELBOW_UP,
                       **flip, **READY_L), "out"),
            (0.56, two((0.05, 0.38, 0.5), (-0.2, -0.3, -0.93), yaw=8, twist=6, drop=0.18, lean=10, move=(0.0, 0.3), **flip,
                       **LUNGE_R), "in"),
            (0.62, two((0.02, 0.45, 0.08), (-0.25, -0.72, 0.65), yaw=-4, twist=-10, drop=0.33, lean=28, move=(0.0, 0.6),
                       **flip, **LUNGE_R), "linear"),
            (0.76, two((0.0, 0.44, 0.0), (-0.25, -0.5, 0.83), yaw=-6, twist=-12, drop=0.34, lean=28, move=(0.0, 0.62),
                       **flip, **LUNGE_R), "out"),
            (1.05, two((0.1, 0.25, 0.2), (-0.25, 0.3, -0.92), yaw=12, twist=12, drop=0.14, lean=8, move=(0.0, 0.62), **flip,
                       **READY_L), "inout")]
    keys += [(1.051, let_go(keys[-1][1])), (1.35, pose(LS_READY, move=(0.0, 0.62), slide_r=0.0), "inout")]
    moves.append((rig.Move("longsword_murder_stroke", 1.35, keys), dict(LS, hits=[(0.54, 0.66)])))

    # Held: on guard, breathing; blocking: both hands on the hilt before the face, the blade slanting up across it to
    # the right, its point standing high over the right shoulder (seen from behind as much as from in front)
    moves.append(loop("longsword_hold", 2.4, LS_READY, dict(drop=0.14, twist=10), dict(LS, data=HOLD_LAYER)))
    cross = two((0.0, 0.4, 0.45), d3(50, 45), elbow=(1.0, -0.2, -0.2), yaw=-6, twist=-8, drop=0.03, lean=-2, **WIDE)
    moves.append(loop("longsword_guard", 1.6, cross, dict(drop=0.045), dict(LS, data=GUARD_LAYER)))
    return moves


# --- the Glitch Blade (one hand) ----------------------------------------------------------------------------------------

#: On guard: the right foot forward, the blade held out at the foe, the left arm back.
GB_READY = one(R(30, -8, 0.52), d3(15, 2), L(-118, -12, 0.5), yaw=-16, twist=-8, drop=0.14, lean=6, **READY_R)
GB = {"weapon": "blade:1.0"}


def glitch_moves():
    moves = []
    # 1. A cut across from far back on the right whose middle is skipped: the blade is back, then it is through; the
    # left arm points at the foe, then is flung back
    b0 = dict(yaw=24, twist=30, lean=-4, drop=0.15, move=(0.0, 0.0))
    b1 = dict(yaw=-22, twist=-34, lean=14, drop=0.25, move=(0.0, 0.38))
    cut = swing(SHOULDER_R, (72, 18), (-50, -6), r=(0.52, 0.57), lag=(35, -22), lift=20)
    left = free((-55, 15), (-125, 6))
    keys = [(0.0, GB_READY), (0.1, one(*cut(0.0), left(0.0), **b0, **READY_R), "out")]
    keys += sweep(0.12, 0.24, 6, with_left(cut, left), b0, b1, READY_R, LUNGE_R, one, step=(0.1, 0.6), glitch=[(0.25, 0.65)])
    keys += [(0.36, one(R(-58, -10, 0.55), d3(-95, 0), L(-130, 4), **dict(b1, yaw=-25, twist=-38, move=(0.0, 0.4)),
                        **LUNGE_R), "out"),
             (0.7, pose(GB_READY, move=(0.0, 0.4)), "inout")]
    moves.append((rig.Move("glitch_auto1", 0.7, keys), dict(GB, hits=[(0.12, 0.26)])))

    # 2. A rising back-hand cut in three jerks, from low on the left to high on the right, each jerk a little too far
    # (frames dropped from a film); the left arm comes round to point at the foe
    b0 = dict(yaw=-20, twist=-30, lean=10, drop=0.22, move=(0.0, 0.0))
    b1 = dict(yaw=22, twist=34, lean=-3, drop=0.13, move=(0.0, 0.36))
    cut = swing(SHOULDER_R, (-55, -38), (62, 48), r=(0.5, 0.57), lag=(32, -12), lift=22)
    left = free((-110, -5), (-65, 18))
    keys = [(0.0, GB_READY), (0.1, one(*cut(0.0), left(0.0), **b0, **READY_R), "out")]
    keys += sweep(0.12, 0.24, 6, with_left(cut, left), b0, b1, READY_R, LUNGE_R, one, step=(0.15, 0.7),
                  glitch=[(0.1, 0.4), (0.45, 0.8)])
    keys += [(0.36, one(R(70, 55, 0.55), d3(95, 72), L(-62, 20), **dict(b1, move=(0.0, 0.38)), **LUNGE_R), "out"),
             (0.7, pose(GB_READY, move=(0.0, 0.38)), "inout")]
    moves.append((rig.Move("glitch_auto2", 0.7, keys), dict(GB, hits=[(0.11, 0.25)])))

    # 3. Blink: crouched low, the blade drawn back by the hip and the left arm aimed at the foe; gone, then a thrust at
    # full stretch a block and a half further on, the left arm flung back
    drawn = one(R(130, -32, 0.45), d3(10, 0), L(-64, 10), yaw=34, twist=30, lean=20, drop=0.3, **HORSE)
    thrust = one(R(-4, 8, 0.57), d3(-2, 6), L(-165, 14), yaw=-12, twist=-24, lean=22, drop=0.3, move=(0.0, 1.6), **LUNGE_R)
    keys = [(0.0, GB_READY), (0.14, drawn, "out"), (0.1667, thrust, "step"),
            (0.3, pose(thrust, move=(0.0, 1.66), drop=0.32), "out"), (0.8, pose(GB_READY, move=(0.0, 1.66)), "inout")]
    moves.append((rig.Move("glitch_auto3", 0.8, keys), dict(GB, hits=[(0.16, 0.3)])))

    # 4. Rewind: a cut down from high over the right shoulder, then the body snaps back to before it, freezes, and cuts
    # again
    b0 = dict(yaw=22, twist=34, lean=-6, drop=0.12, move=(0.0, 0.0))
    b1 = dict(yaw=-18, twist=-34, lean=18, drop=0.28, move=(0.0, 0.3))
    cut = swing(SHOULDER_R, (30, 70), (-38, -30), r=(0.52, 0.57), lag=(20, -12), lift=30)
    left = free((-62, 18), (-140, 2))
    high = one(*cut(0.0), left(0.0), elbow=ELBOW_UP, **b0, **READY_R)
    low = one(*cut(1.0), left(1.0), **b1, **LUNGE_R)
    keys = [(0.0, GB_READY), (0.08, high, "out")]
    keys += sweep(0.1, 0.2, 5, with_left(cut, left), b0, b1, READY_R, LUNGE_R, one, step=(0.1, 0.6))
    keys += [(0.28, low, "out"), (0.3, high, "step"), (0.36, pose(high, drop=0.13))]
    keys += sweep(0.37, 0.45, 5, with_left(cut, left), dict(b0, drop=0.13), dict(b1, move=(0.0, 0.55)), READY_R, LUNGE_R, one,
                  step=(0.1, 0.6))
    keys += [(0.58, pose(low, move=(0.0, 0.55)), "out"), (1.0, pose(GB_READY, move=(0.0, 0.55)), "inout")]
    moves.append((rig.Move("glitch_auto4", 1.0, keys), dict(GB, hits=[(0.1, 0.21), (0.37, 0.47)])))

    # Dash: crouched like a sprinter, the blade trailing low behind, the left arm reaching ahead; then three blocks on,
    # the cut already through, the left arm flung back
    back = one(R(110, -25, 0.55), d3(150, -10), L(-70, -8), yaw=26, twist=34, lean=28, drop=0.3, **LUNGE_R)
    through = one(R(-55, -6, 0.57), d3(-95, -2), L(-150, 12), yaw=-30, twist=-46, lean=14, drop=0.26, move=(0.0, 2.8),
                  **LUNGE_L)
    keys = [(0.0, GB_READY), (0.1, back, "out"), (0.1333, through, "step"),
            (0.28, pose(through, move=(0.0, 2.86), drop=0.28), "out"), (0.85, pose(GB_READY, move=(0.0, 2.86)), "inout")]
    moves.append((rig.Move("glitch_dash", 0.85, keys), dict(GB, hits=[(0.13, 0.27)])))

    # In the air: the blade high over the head, a frame skipped, the blade down in front
    b0 = dict(lean=-10, drop=-0.05, yaw=10, twist=14)
    b1 = dict(lean=26, drop=0.14, yaw=-6, twist=-12)
    cut = swing(SHOULDER_R, (20, 78), (-10, -30), r=(0.5, 0.57), lag=(10, -10), lift=28)
    left = free((-85, 35), (-140, 15))
    keys = [(0.0, one(*cut(0.0), left(0.0), elbow=ELBOW_UP, **b0, **TUCKED))]
    keys += sweep(0.06, 0.18, 5, with_left(cut, left), b0, b1, TUCKED, READY_R, one, step=(0.5, 0.9), glitch=[(0.2, 0.7)])
    keys += [(0.32, one(*cut(1.0), left(1.0), **b1, **READY_R), "out"), (0.6, GB_READY, "inout")]
    moves.append((rig.Move("glitch_air", 0.6, keys), dict(GB, hits=[(0.06, 0.22)])))

    # Desync: three blinks, ahead to the right, ahead to the left, straight on, a cut at each
    right_cut = one(R(-55, -6, 0.57), d3(-90, 0), L(-150, 12), yaw=-22, twist=-40, drop=0.24, lean=12, **LUNGE_R)
    left_cut = one(R(68, 50, 0.57), d3(100, 70), L(-62, 18), yaw=24, twist=40, drop=0.12, lean=-4, **READY_L)
    raised = one(R(30, 70, 0.52), d3(20, 80), L(-62, 20), elbow=ELBOW_UP, yaw=20, twist=30, drop=0.1, lean=-6, **READY_L)
    down_cut = one(R(-30, -45, 0.57), d3(-60, -60), L(-130, 25), yaw=-12, twist=-24, drop=0.32, lean=24, **LUNGE_R)
    keys = [(0.0, GB_READY), (0.1, pose(GB_READY, drop=0.22, lean=16, twist=20), "out"),
            (0.1333, pose(right_cut, move=(0.9, 1.2)), "step"), (0.36, pose(right_cut, move=(0.9, 1.25), drop=0.25), "out"),
            (0.4333, pose(left_cut, move=(-0.9, 2.4)), "step"), (0.66, pose(raised, move=(-0.9, 2.45)), "out"),
            (0.7333, pose(down_cut, move=(0.0, 3.4)), "step"), (0.92, pose(down_cut, move=(0.0, 3.45), drop=0.33), "out"),
            (1.4, pose(GB_READY, move=(0.0, 3.45)), "inout")]
    moves.append((rig.Move("glitch_desync", 1.4, keys), dict(GB, hits=[(0.13, 0.27), (0.43, 0.57), (0.73, 0.88)])))

    # Held: on guard, a twitch now and then (a frame out of place); blocking: the blade held up across the face, its
    # point high over the left shoulder, the left arm out to the side
    twitch = pose(GB_READY, hand_r=R(42, -8, 0.5), blade_r=d3(40, 12), twist=-2)
    moves.append(loop("glitch_hold", 2.4, GB_READY, dict(drop=0.16), dict(GB, data=HOLD_LAYER), twitch=twitch))
    block = one(R(-10, 30, 0.5), d3(-70, 40), L(-95, 15), yaw=8, twist=8, drop=0.03, **WIDE)
    moves.append(loop("glitch_guard", 1.6, block, dict(drop=0.045), dict(GB, data=GUARD_LAYER)))
    return moves


# --- the Ring Chakrams (a ring in each hand) ----------------------------------------------------------------------------

#: On guard: the arms spread out forward like wings, a ring in each hand.
CK_R = (R(55, -12, 0.5), d3(55, 30))
CK_L = (L(-55, -12, 0.5), d3(-55, 30))
CK_READY = rings(CK_R, CK_L, drop=0.14, lean=4, **WIDE)
#: Both arms straight out to the sides (spins).
OUT_R = (R(92, 10, 0.56), d3(105, 40))
OUT_L = (L(-92, 2, 0.56), d3(-105, 40))
CK = {"weapon": "ring:0.22", "left": "ring:0.22"}


def both_trails(a, b):
    return [(a, b, "Tool_R", "main_hand"), (a, b, "Tool_L", "off_hand")]


def chakram_moves():
    moves = []
    still = lambda pair: (lambda u: pair)

    # 1. Unfurl: the right ring from across the body out to the right, back-handed, the arm straight at the end; the
    # left arm swings out forward the other way
    b0 = dict(yaw=-24, twist=-30, drop=0.16, lean=4, move=(0.0, 0.0))
    b1 = dict(yaw=12, twist=16, drop=0.18, lean=8, move=(0.0, 0.32))
    cut = swing(SHOULDER_R, (-50, 20), (80, 4), r=(0.45, 0.57), lag=(30, -15), lift=40)
    left = lambda u: (L(lerp(-100, -40, u), lerp(-5, 12, u)), d3(lerp(-100, -40, u), 40))
    keys = [(0.0, CK_READY), (0.1, rings(cut(0.0), left(0.0), **b0, **READY_L), "out")]
    keys += sweep(0.12, 0.24, 6, ring_pair(cut, left), b0, b1, READY_L, READY_L, rings)
    keys += [(0.34, rings(cut(1.0), left(1.0), **b1, **READY_L), "out"), (0.6, pose(CK_READY, move=(0.0, 0.32)), "inout")]
    moves.append((rig.Move("chakram_auto1", 0.6, keys), dict(CK, hits=[(0.12, 0.26)])))

    # 2. Answer: the left ring the same way out to the left, the right arm swinging out forward
    b0 = dict(yaw=24, twist=30, drop=0.16, lean=4, move=(0.0, 0.0))
    b1 = dict(yaw=-12, twist=-16, drop=0.18, lean=8, move=(0.0, 0.32))
    cut_l = mirror(swing(SHOULDER_R, (-50, 20), (80, 4), r=(0.45, 0.57), lag=(30, -15), lift=40))
    right = lambda u: (R(lerp(100, 40, u), lerp(-5, 12, u)), d3(lerp(100, 40, u), 40))
    keys = [(0.0, CK_READY), (0.1, rings(right(0.0), cut_l(0.0), **b0, **READY_R), "out")]
    keys += sweep(0.12, 0.24, 6, ring_pair(right, cut_l), b0, b1, READY_R, READY_R, rings)
    keys += [(0.34, rings(right(1.0), cut_l(1.0), **b1, **READY_R), "out"), (0.6, pose(CK_READY, move=(0.0, 0.32)), "inout")]
    moves.append((rig.Move("chakram_auto2", 0.6, keys), dict(CK, hits=[(0.12, 0.26)], trails=[(0.12, 0.26, "Tool_L", "off_hand")])))

    # 3. Scissor: both arms flung wide and high, then crossed down in front at full stretch, dropping into a lunge
    cut_r = swing(SHOULDER_R, (95, 55), (-32, -30), r=(0.56, 0.57), lag=(20, -10), lift=40)
    cut_l = mirror(cut_r)
    b0 = dict(drop=0.06, lean=-10, move=(0.0, 0.0))
    b1 = dict(drop=0.3, lean=18, move=(0.0, 0.4))
    keys = [(0.0, CK_READY), (0.14, rings(cut_r(0.0), cut_l(0.0), **b0, **WIDE), "out")]
    keys += sweep(0.17, 0.3, 6, ring_pair(cut_r, cut_l), b0, b1, WIDE, LUNGE_L, rings, step=(0.2, 0.8))
    keys += [(0.42, rings(cut_r(1.0), cut_l(1.0), **b1, **LUNGE_L), "out"), (0.7, pose(CK_READY, move=(0.0, 0.4)), "inout")]
    moves.append((rig.Move("chakram_auto3", 0.7, keys), dict(CK, hits=[(0.17, 0.32)], trails=both_trails(0.17, 0.32))))

    # 4. Gyre: a full turn on the spot, both arms straight out, tilted like a wheel, the rings cutting round
    spin = [(0.0, CK_READY)]
    for i, (t, yaw) in enumerate([(0.1, -30), (0.22, 100), (0.34, 220), (0.46, 345)]):
        spin.append((t, rings(OUT_R, OUT_L, yaw=yaw, feet_yaw=yaw * 0.9, look=(yaw, 0.0), drop=0.2 + 0.04 * (i % 2), lean=8,
                              side=-12, move=(0.0, 0.55 * t / 0.46), **WIDE), "out" if i == 0 else "linear"))
    spin.append((0.8, pose(CK_READY, yaw=360, feet_yaw=360, look=(360, 0.0), side=0, move=(0.0, 0.55)), "inout"))
    moves.append((rig.Move("chakram_auto4", 0.8, spin), dict(CK, hits=[(0.12, 0.3), (0.3, 0.48)], trails=both_trails(0.12, 0.48))))

    # 5. Ring Cast: both rings drawn far back by the hips, then thrust out together at full stretch into a lunge; a
    # ring of light flies
    drawn = rings((R(145, -30, 0.45), d3(60, 70)), (L(-145, -30, 0.45), d3(-60, 70)), drop=0.2, lean=-8, **WIDE)
    thrown = rings((R(-8, 10, 0.57), d3(0, 85)), (L(8, 10, 0.57), d3(0, 85)), drop=0.28, lean=20, move=(0.0, 0.4), **LUNGE_R)
    keys = [(0.0, CK_READY), (0.18, drawn, "out"), (0.28, thrown, "in"), (0.42, pose(thrown, move=(0.0, 0.44)), "out"),
            (0.8, pose(CK_READY, move=(0.0, 0.44)), "inout")]
    moves.append((rig.Move("chakram_auto5", 0.8, keys), dict(CK, hits=[(0.24, 0.38)], trails=both_trails(0.24, 0.38))))

    # A single ring, second blow: a fore-hand cut back across from far out on the right, the free arm swinging back
    b0 = dict(yaw=22, twist=30, drop=0.16, move=(0.0, 0.0))
    b1 = dict(yaw=-16, twist=-26, drop=0.18, lean=8, move=(0.0, 0.3))
    cut = swing(SHOULDER_R, (95, 10), (-50, -8), r=(0.55, 0.57), lag=(30, -15), lift=40)
    left = lambda u: (L(lerp(-50, -125, u), lerp(10, 5, u)), None)
    keys = [(0.0, CK_READY), (0.1, rings(cut(0.0), left(0.0), **b0, **READY_R), "out")]
    keys += sweep(0.12, 0.24, 6, ring_pair(cut, left), b0, b1, READY_R, READY_R, rings)
    keys += [(0.34, rings(cut(1.0), left(1.0), **b1, **READY_R), "out"), (0.6, pose(CK_READY, move=(0.0, 0.3)), "inout")]
    moves.append((rig.Move("chakram_solo2", 0.6, keys), dict(CK, hits=[(0.12, 0.26)])))

    # Dash: dropped into a squat, a turn while sliding on, both arms straight out low
    low_r = (R(95, -15, 0.56), d3(110, 30))
    low_l = (L(-95, -15, 0.56), d3(-110, 30))
    slide = [(0.0, pose(CK_READY, lean=14))]
    for t, yaw, d in [(0.12, 10, 0.4), (0.26, 130, 1.1), (0.4, 250, 1.7), (0.52, 360, 2.1)]:
        slide.append((t, rings(low_r, low_l, yaw=yaw, feet_yaw=yaw * 0.9, look=(yaw, 0.0), drop=0.34, lean=18, move=(0.0, d),
                               **HORSE), "linear"))
    slide.append((0.9, pose(CK_READY, move=(0.0, 2.2), yaw=360, feet_yaw=360, look=(360, 0.0)), "inout"))
    moves.append((rig.Move("chakram_dash", 0.9, slide), dict(CK, hits=[(0.12, 0.32), (0.32, 0.52)], trails=both_trails(0.12, 0.52))))

    # In the air: a forward somersault, both arms straight out, the rings cutting down the front
    tuck = {"feet_space": "hips", "foot_r": (0.14, 0.22, -0.42), "foot_l": (-0.14, 0.18, -0.46), "toe_r": 0.0, "toe_l": 0.0}
    flip = [(0.0, rings(OUT_R, OUT_L, lean=0, drop=-0.05, **tuck))]
    for t, lean in [(0.12, 70), (0.24, 170), (0.36, 270), (0.48, 360)]:
        flip.append((t, rings(OUT_R, OUT_L, lean=lean, drop=-0.1, **tuck), "linear"))
    landed = {"feet_space": "hips", "foot_r": (0.2, -0.12, -0.6), "foot_l": (-0.2, 0.2, -0.6), "toe_r": 25.0, "toe_l": -8.0}
    flip.append((0.75, rings(CK_R, CK_L, lean=360, drop=0.14, **landed), "inout"))
    moves.append((rig.Move("chakram_air", 0.75, flip), dict(CK, hits=[(0.1, 0.42)], trails=both_trails(0.1, 0.42))))

    # Orbit: three whirling turns with both arms out, then both rings thrust out (two rings of light fly)
    orbit = [(0.0, CK_READY)]
    steps = [(0.1, -15), (0.2, 90)] + [(0.2 + k * 0.08, 90 + k * 110) for k in range(1, 10)]
    for i, (t, yaw) in enumerate(steps):
        orbit.append((t, rings(OUT_R, OUT_L, yaw=yaw, feet_yaw=yaw * 0.9, look=(yaw, 0.0), drop=0.16 + 0.05 * (i % 2), lean=6,
                               side=-10, move=(0.0, 0.08 * i), **WIDE), "out" if i == 0 else "linear"))
    final = max(1080, steps[-1][1])
    orbit.append((1.06, rings(OUT_R, OUT_L, yaw=final, feet_yaw=final, look=(final, 0.0), drop=0.18, lean=6, side=-10,
                              move=(0.0, 1.0), **WIDE), "out"))
    orbit.append((1.18, pose(thrown, yaw=final, feet_yaw=final, look=(final, 0.0), side=0, move=(0.0, 1.2)), "in"))
    orbit.append((1.6, pose(CK_READY, yaw=final, feet_yaw=final, look=(final, 0.0), move=(0.0, 1.22)), "inout"))
    moves.append((rig.Move("chakram_orbit", 1.6, orbit), dict(CK, hits=[(0.2, 0.5), (0.5, 0.8), (0.8, 1.06)],
                                                              trails=both_trails(0.2, 1.06))))

    # Held: on guard, breathing; blocking: the rings crossed before the face at arm's length
    moves.append(loop("chakram_hold", 2.4, CK_READY, dict(drop=0.16), dict(CK, data=HOLD_LAYER)))
    cross = rings((R(-28, 24, 0.5), d3(-20, 75)), (L(28, 24, 0.5), d3(20, 75)), drop=0.03, lean=3, **WIDE)
    moves.append(loop("chakram_guard", 1.6, cross, dict(drop=0.045), dict(CK, data=GUARD_LAYER)))
    return moves


ALL = {"longsword": longsword_moves, "glitch": glitch_moves, "chakram": chakram_moves}


def write(moves, preview=None):
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(os.path.join(OUT, "data"), exist_ok=True)
    for move, info in moves:
        frames = rig.bake(move)
        worst = {"R": 0.0, "L": 0.0}
        for t in move.times():
            rig.solve(move.pose(t))
            for k, v in rig.solve.misses.items():
                worst[k] = max(worst[k], v)
        path = os.path.join(OUT, move.name + ".json")
        with open(path, "w", encoding="utf-8") as f:
            json.dump(rig.to_json(frames), f, separators=(",", ":"))
        trails = info.get("trails", [(a, b, "Tool_R", "main_hand") for a, b in info.get("hits", [])])
        data = dict(info.get("data", {}))
        if trails:
            data["trail_effects"] = [{"start_time": round(a - 0.03, 3), "end_time": round(b + 0.02, 3), "joint": j,
                                      "item_skin_hand": h} for a, b, j, h in trails]
        if data:
            with open(os.path.join(OUT, "data", move.name + ".json"), "w", encoding="utf-8") as f:
                json.dump(data, f, indent=2)
        print("%-24s %.2fs  reach misses R %.3f L %.3f" % (move.name, move.length, worst["R"], worst["L"]))
        if preview:
            import ef_preview
            os.makedirs(preview, exist_ok=True)
            ef_preview.sheet(path, os.path.join(preview, move.name + ".png"), info.get("weapon", "blade:1.0"),
                             info.get("left"), info.get("hits", []), info.get("columns", 10))


def main(argv=None):
    argv = sys.argv[1:] if argv is None else argv
    preview = None
    names = list(ALL)
    if "--preview" in argv:
        preview = argv[argv.index("--preview") + 1]
    if "--only" in argv:
        names = argv[argv.index("--only") + 1].split(",")
    for n in names:
        write(ALL[n](), preview)


if __name__ == "__main__":
    main()
