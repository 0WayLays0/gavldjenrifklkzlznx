#!/usr/bin/env python3
"""A rig for Epic Fight's human skeleton, to write new attack animations in Epic Fight's own JSON format.

Epic Fight draws a player (and every human-shaped mob) on its biped armature: twenty joints, each with a transform
local to its parent. Only what is needed to pose that skeleton is written here: the joints, their parents and their
rest transforms (Epic Fight's own biped armature, so that the animations fit the bodies Epic Fight draws). Every
animation is new, keyed by hand in moveset_animations.py.

Axes (the armature's model space): x toward the body's right, y forward, z up; one unit is one block. Standing, the
soles are at z = 0.012 and the hips at z = 0.764. A joint's transform is a 4 x 4 matrix written row by row, its
translation in the last column; a bone runs along its joint's y axis. Below the root, the hips and the spine have x to
the right, y up and z backward.

The arms: Arm_* is the shoulder (the upper arm, 0.3 long), Hand_* the elbow (the forearm), Tool_* the grip, where the
held item is drawn, its blade along the grip's -z and its cutting edge leading along -y. Elbow_* and Knee_* are helper
joints: they keep their rest turn and slide along the bone as the joint bends.

A pose (see Pose) is written the way a fighter thinks of it: where the hips are and how they turn, how the spine
twists and bends, where each foot stands, where each hand grips and which way its blade points and cuts. The legs and
the arms reach their targets by two-bone IK; each elbow is placed where the wrist bends least for the blade asked.
A move is a list of keyed poses; it is sampled thirty times a second, each sample solved, and every joint written
as a key, so Epic Fight plays back exactly what was solved (it blends between keys with a slerp).

Root motion: the hips' forward and sideways shift (move_x, move_y) is written into the root's translation; Epic Fight
takes it out of the drawn pose and moves the entity by it instead.
"""
import json
import math

import numpy as np

#: (joint, parent, rest rotation row by row, rest translation): Epic Fight's biped armature, in its joint order.
ARMATURE = (
    ("Root", None, (1.0, 0.0, 0.0, 0.0, 0.0, -1.0, 0.0, 1.0, 0.0), (0.0, 0.0009, 0.764)),
    ("Thigh_R", "Root", (1.0, 0.0, 0.0, 0.0, -1.0, 0.0, 0.0, 0.0, -1.0), (0.125, -0.0028, 0.0)),
    ("Leg_R", "Thigh_R", (1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0), (0.0, 0.3747, 0.0)),
    ("Knee_R", "Thigh_R", (1.0, 0.0, 0.0, 0.0, 0.0, -1.0, 0.0, 1.0, 0.0), (0.0, 0.3747, 0.0)),
    ("Thigh_L", "Root", (1.0, 0.0, 0.0, 0.0, -1.0, 0.0, 0.0, 0.0, -1.0), (-0.125, -0.0028, 0.0)),
    ("Leg_L", "Thigh_L", (1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0), (0.0, 0.3747, 0.0)),
    ("Knee_L", "Thigh_L", (1.0, 0.0, 0.0, 0.0, 0.0, -1.0, 0.0, 1.0, 0.0), (0.0, 0.3747, 0.0)),
    ("Torso", "Root", (1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0), (0.0, 0.05, 0.0)),
    ("Chest", "Torso", (1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0), (0.0, 0.3, 0.0)),
    ("Head", "Chest", (1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0), (0.0, 0.4, 0.0)),
    ("Shoulder_R", "Chest", (0.0, 0.9521, 0.3057, 0.0, -0.3057, 0.9521, 1.0, 0.0, 0.0), (0.0, 0.4, 0.0)),
    ("Arm_R", "Shoulder_R", (0.0, 0.0, -1.0, 0.9521, 0.3057, 0.0, 0.3057, -0.9521, 0.0), (0.0, 0.3939, 0.0)),
    ("Hand_R", "Arm_R", (1.0, 0.0, 0.0, 0.0, 0.9939, 0.1099, 0.0, -0.1099, 0.9939), (0.0, 0.3, 0.0)),
    ("Tool_R", "Hand_R", (1.0, 0.0, 0.0, 0.0, -0.9998, 0.0181, 0.0, -0.0181, -0.9992), (0.0, 0.2729, 0.0)),
    ("Elbow_R", "Arm_R", (-1.0, 0.0, 0.0, 0.0, 0.0, -1.0, 0.0, -1.0, 0.0), (0.0, 0.3, 0.0)),
    ("Shoulder_L", "Chest", (0.0, -0.9521, -0.3057, 0.0, -0.3057, 0.9521, -1.0, 0.0, 0.0), (0.0, 0.4, 0.0)),
    ("Arm_L", "Shoulder_L", (0.0, 0.0, 1.0, -0.9521, 0.3057, 0.0, -0.3057, -0.9521, 0.0), (0.0, 0.3939, 0.0)),
    ("Hand_L", "Arm_L", (1.0, 0.0, 0.0, 0.0, 0.9939, 0.1099, 0.0, -0.1099, 0.9939), (0.0, 0.3, 0.0)),
    ("Tool_L", "Hand_L", (1.0, 0.0, 0.0, 0.0, -0.9998, 0.0181, 0.0, -0.0181, -0.9992), (0.0, 0.2729, 0.0)),
    ("Elbow_L", "Arm_L", (-1.0, 0.0, 0.0, 0.0, 0.0, -1.0, 0.0, -1.0, 0.0), (0.0, 0.3, 0.0)),
)

JOINTS = [j[0] for j in ARMATURE]
PARENT = {j[0]: j[1] for j in ARMATURE}
BIND_R = {j[0]: np.array(j[2], float).reshape(3, 3) for j in ARMATURE}
BIND_T = {j[0]: np.array(j[3], float) for j in ARMATURE}

UPPER_ARM = 0.3
FOREARM = 0.2729
THIGH = 0.3747
SHIN = 0.3747
HIP_HEIGHT = 0.764
SOLE = HIP_HEIGHT - 0.0028 - THIGH - SHIN
FPS = 30


# --- small vector and rotation helpers ---------------------------------------------------------------------------------

def v3(*a):
    return np.array(a[0] if len(a) == 1 else a, float)


def unit(v):
    v = np.asarray(v, float)
    n = np.linalg.norm(v)
    return v / n if n > 1e-9 else v * 0


def rx(deg):
    c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg))
    return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])


def ry(deg):
    c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg))
    return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])


def rz(deg):
    c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg))
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def axis_angle(axis, deg):
    """The rotation of {@code deg} degrees about {@code axis} (right-handed)."""
    a = unit(axis)
    c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg))
    k = np.array([[0, -a[2], a[1]], [a[2], 0, -a[0]], [-a[1], a[0], 0]])
    return np.eye(3) + s * k + (1 - c) * (k @ k)


def turn_onto(a, b):
    """The smallest rotation taking direction {@code a} onto direction {@code b}."""
    a, b = unit(a), unit(b)
    c = float(a @ b)
    if c > 0.99999:
        return np.eye(3)
    if c < -0.99999:
        perp = unit(np.cross(a, [0, 0, 1.0])) if abs(a[2]) < .9 else unit(np.cross(a, [1.0, 0, 0]))
        return axis_angle(perp, 180)
    return axis_angle(np.cross(a, b), math.degrees(math.acos(c)))


def frame_yz(y, z_hint):
    """A rotation whose y axis is {@code y} and whose z axis is as near {@code z_hint} as it can be."""
    y = unit(y)
    z = z_hint - (z_hint @ y) * y
    if np.linalg.norm(z) < 1e-6:
        z = np.array([0.0, 0.0, 1.0]) - y[2] * y
        if np.linalg.norm(z) < 1e-6:
            z = np.array([0.0, 1.0, 0.0]) - y[1] * y
    z = unit(z)
    return np.column_stack([np.cross(y, z), y, z])


def frame_xy(x_hint, y):
    """A rotation whose y axis is {@code y} and whose x axis is as near {@code x_hint} as it can be."""
    y = unit(y)
    x = x_hint - (x_hint @ y) * y
    if np.linalg.norm(x) < 1e-6:
        x = np.array([1.0, 0.0, 0.0]) - y[0] * y
    x = unit(x)
    return np.column_stack([x, y, np.cross(x, y)])


def m2q(r):
    t = np.trace(r)
    if t > 0:
        s = math.sqrt(t + 1) * 2
        q = [0.25 * s, (r[2, 1] - r[1, 2]) / s, (r[0, 2] - r[2, 0]) / s, (r[1, 0] - r[0, 1]) / s]
    else:
        i = int(np.argmax([r[0, 0], r[1, 1], r[2, 2]]))
        if i == 0:
            s = math.sqrt(1 + r[0, 0] - r[1, 1] - r[2, 2]) * 2
            q = [(r[2, 1] - r[1, 2]) / s, 0.25 * s, (r[0, 1] + r[1, 0]) / s, (r[0, 2] + r[2, 0]) / s]
        elif i == 1:
            s = math.sqrt(1 + r[1, 1] - r[0, 0] - r[2, 2]) * 2
            q = [(r[0, 2] - r[2, 0]) / s, (r[0, 1] + r[1, 0]) / s, 0.25 * s, (r[1, 2] + r[2, 1]) / s]
        else:
            s = math.sqrt(1 + r[2, 2] - r[0, 0] - r[1, 1]) * 2
            q = [(r[1, 0] - r[0, 1]) / s, (r[0, 2] + r[2, 0]) / s, (r[1, 2] + r[2, 1]) / s, 0.25 * s]
    q = np.array(q)
    return q / np.linalg.norm(q)


def q2m(q):
    w, x, y, z = q / np.linalg.norm(q)
    return np.array([[1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)],
                     [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)],
                     [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)]])


def slerp(q0, q1, k):
    d = float(q0 @ q1)
    if d < 0:
        q1, d = -q1, -d
    if d > 0.9995:
        q = q0 + k * (q1 - q0)
        return q / np.linalg.norm(q)
    th = math.acos(d)
    return (math.sin((1 - k) * th) * q0 + math.sin(k * th) * q1) / math.sin(th)


def angle_between(a, b):
    return math.degrees(math.acos(max(-1.0, min(1.0, float(unit(a) @ unit(b))))))


# --- forward kinematics -------------------------------------------------------------------------------------------------

def world(local):
    """Joint -> 4 x 4 world transform, from joint -> (rotation, translation) local ones."""
    out = {}
    for j in JOINTS:
        r, t = local[j]
        m = np.eye(4)
        m[:3, :3], m[:3, 3] = r, t
        out[j] = out[PARENT[j]] @ m if PARENT[j] else m
    return out


def rest_local():
    return {j: (BIND_R[j].copy(), BIND_T[j].copy()) for j in JOINTS}


# --- two-bone IK --------------------------------------------------------------------------------------------------------

def _reach(a, target, l1, l2):
    d = target - a
    dist = float(np.linalg.norm(d))
    dist = min(max(dist, abs(l1 - l2) + 1e-4), l1 + l2 - 1e-4)
    return unit(d), dist


def two_bone(a, target, l1, l2, pole):
    """Middle and end joint for a chain from {@code a} towards {@code target}, bending towards {@code pole}."""
    dn, dist = _reach(a, target, l1, l2)
    cos_a = (l1 * l1 + dist * dist - l2 * l2) / (2 * l1 * dist)
    sin_a = math.sqrt(max(0.0, 1 - cos_a * cos_a))
    p = pole - (pole @ dn) * dn
    if np.linalg.norm(p) < 1e-6:
        p = np.array([0.0, 0.0, -1.0]) - dn[2] * dn
    p = unit(p)
    mid = a + dn * (l1 * cos_a) + p * (l1 * sin_a)
    return mid, a + dn * dist


# --- poses --------------------------------------------------------------------------------------------------------------

#: What a pose holds, and its value when no key gives it.
DEFAULTS = {
    "move": (0.0, 0.0),      # root motion: (sideways to the right, forward), blocks, from where the move began
    "drop": 0.0,             # the hips lowered (blocks); negative raises them (a jump)
    "yaw": 0.0,              # the hips turned to the right (degrees, about the vertical)
    "lean": 0.0,             # the hips tipped forward
    "tilt": 0.0,             # the hips tipped to the right
    "twist": 0.0,            # the spine twisted to the right (shared by the waist and the chest)
    "bend": 0.0,             # the spine bent forward
    "side": 0.0,             # the spine bent to the right
    "look": (0.0, 0.0),      # where the head looks, (to the right, up), in degrees from straight ahead
    "foot_r": (0.16, 0.0, 0.0),    # where each sole stands (x, y, height above the ground)
    "foot_l": (-0.16, 0.0, 0.0),
    "toe_r": 8.0,            # each foot turned out (degrees); the knee points the same way
    "toe_l": -8.0,
    "hand_r": None,          # where each hand grips (x, y, z); None: hanging at rest
    "hand_l": None,
    "blade_r": None,         # which way the held item's blade points; None: straight out of the fist
    "blade_l": None,
    "edge_r": None,          # which way its cutting edge faces (leads)
    "edge_l": None,
    "slide_r": 0.0,          # the held item slid through the hand towards its pommel (to hold it by the blade)
    "slide_l": 0.0,
    "elbow_r": (0.6, -0.3, -1.0),  # where an elbow prefers to point, as a direction
    "elbow_l": (-0.6, -0.3, -1.0),
    "grip": None,            # "two": the left hand on the right hand's hilt, below it
    "space_r": "model",      # "chest": that arm's hand, blade, edge and elbow given in the chest's frame
    "space_l": "model",
    "feet_yaw": 0.0,         # the whole stance turned about the origin (a pivot, a spin)
    "feet_space": "model",   # "hips": the feet given from the hips and turned with them (a tuck, a flip)
}

VECTORS = {"move", "look", "foot_r", "foot_l", "hand_r", "hand_l", "elbow_r", "elbow_l"}
DIRECTIONS = {"blade_r", "blade_l", "edge_r", "edge_l"}


def solve(pose):
    """Joint -> (local rotation, local translation) for a pose (a dict over DEFAULTS' keys)."""
    p = dict(DEFAULTS)
    p.update({k: v for k, v in pose.items() if v is not None or k in ("hand_r", "hand_l", "grip", "blade_r", "blade_l",
                                                                        "edge_r", "edge_l")})
    loc = rest_local()

    # Hips: turned, tipped, lowered, carried by the root motion
    root_r = rz(-p["yaw"]) @ rx(-p["lean"]) @ ry(p["tilt"]) @ BIND_R["Root"]
    mx, my = p["move"]
    loc["Root"] = (root_r, np.array([mx, my + BIND_T["Root"][1], HIP_HEIGHT - p["drop"]]))

    # Spine: the waist takes 40 % of the twist and half the bends, the chest the rest
    def spine(share_twist, share_bend):
        return ry(-p["twist"] * share_twist) @ rx(-p["bend"] * share_bend) @ rz(-p["side"] * share_bend)
    loc["Torso"] = (BIND_R["Torso"] @ spine(.4, .5), BIND_T["Torso"])
    loc["Chest"] = (BIND_R["Chest"] @ spine(.6, .5), BIND_T["Chest"])
    w = world(loc)

    # Head: looks where asked (straight ahead by default) as far as the neck lets it
    want = rz(-p["look"][0]) @ rx(p["look"][1]) @ BIND_R["Root"]
    head_local = w["Chest"][:3, :3].T @ want
    q = m2q(head_local)
    turn = math.degrees(2 * math.acos(min(1.0, abs(q[0]))))
    if turn > 75:
        q = slerp(np.array([1.0, 0, 0, 0]), q, 75 / turn)
    loc["Head"] = (q2m(q), BIND_T["Head"])

    # Legs: each sole where asked (turned with the stance by feet_yaw), the knee over the toes
    origin = np.array([mx, my, 0.0])
    stance = rz(-p["feet_yaw"])
    hips = rz(-p["yaw"]) @ rx(-p["lean"]) @ ry(p["tilt"])
    for side in ("R", "L"):
        s = side.lower()
        hip = w["Thigh_" + side][:3, 3]
        fx, fy, fz = p["foot_" + s]
        if p["feet_space"] == "hips":
            # Feet held relative to the hips (a tuck, a flip): (x, y, z) from the hips, turned with them
            foot = w["Root"][:3, 3] + hips @ np.array([fx, fy, fz])
            toe = hips @ rz(-p["toe_" + s]) @ np.array([0.0, 1.0, 0.0])
        else:
            foot = origin + stance @ np.array([fx, fy, 0.0]) + np.array([0, 0, SOLE + fz])
            heading = p["feet_yaw"] + p["toe_" + s] + (p["yaw"] - p["feet_yaw"]) * .35
            toe = rz(-heading) @ np.array([0.0, 1.0, 0.0])
        knee, end = two_bone(hip, foot, THIGH, SHIN, toe + np.array([0, 0, 0.15]))
        thigh_dir, shin_dir = unit(knee - hip), unit(end - knee)
        bend = angle_between(thigh_dir, shin_dir)
        if bend > 2:
            z = -(shin_dir - (shin_dir @ thigh_dir) * thigh_dir)
        else:
            z = toe
        thigh_w = frame_yz(thigh_dir, unit(z))
        shin_w = frame_xy(thigh_w[:, 0], shin_dir)
        parent = w["Root"][:3, :3]
        loc["Thigh_" + side] = (parent.T @ thigh_w, BIND_T["Thigh_" + side])
        loc["Leg_" + side] = (thigh_w.T @ shin_w, BIND_T["Leg_" + side])
        slide = 0.11 * min(1.0, max(0.0, (bend - 15) / 95))
        loc["Knee_" + side] = (BIND_R["Knee_" + side], BIND_T["Knee_" + side] + np.array([0, slide, 0]))

    # Arms: targets in model space, or in the chest's own frame (right, forward, up from the chest joint)
    chest_m = w["Chest"]

    def wdir(v, space):
        v = np.array(v, float)
        if space == "chest":
            return chest_m[:3, 0] * v[0] - chest_m[:3, 2] * v[1] + chest_m[:3, 1] * v[2]
        return v

    def wpos(v, space):
        return chest_m[:3, 3] + wdir(v, "chest") if space == "chest" else origin + np.array(v, float)

    aims = {}
    for s in ("r", "l"):
        sp = p["space_" + s]
        aims[s] = {
            "hand": None if p["hand_" + s] is None else wpos(p["hand_" + s], sp),
            "blade": None if p["blade_" + s] is None else unit(wdir(p["blade_" + s], sp)),
            "edge": None if p["edge_" + s] is None else unit(wdir(p["edge_" + s], sp)),
            "elbow": unit(wdir(p["elbow_" + s], sp)),
        }
    if p["grip"] == "two" and aims["r"]["hand"] is not None and aims["r"]["blade"] is not None:
        # Both hands on one hilt: the left one just below the right one, holding the same way
        aims["l"]["hand"] = aims["r"]["hand"] - aims["r"]["blade"] * 0.16
        aims["l"]["blade"], aims["l"]["edge"] = aims["r"]["blade"], aims["r"]["edge"]
    misses = {}
    for side in ("R", "L"):
        s = side.lower()
        a = aims[s]
        chest = chest_m[:3, :3]
        hand = a["hand"]
        if hand is None:
            # Hanging at rest, a little out from the body
            out = 1 if side == "R" else -1
            hand = w["Arm_" + side][:3, 3] + chest @ np.array([0.05 * out, -0.5, -0.06])
        # The collarbone swings the shoulder towards a hand that reaches far (up to 40 degrees, as in Epic Fight's own
        # attacks): an arm stretched out takes its shoulder with it
        neck = w["Shoulder_" + side][:3, 3]
        shoulder = w["Arm_" + side][:3, 3]
        far = float(np.linalg.norm(hand - shoulder))
        if far > 0.4:
            axis = np.cross(shoulder - neck, hand - neck)
            if np.linalg.norm(axis) > 1e-6:
                turn = min(40.0, (far - 0.4) * 150.0)
                clav_w = axis_angle(axis, turn) @ w["Shoulder_" + side][:3, :3]
                loc["Shoulder_" + side] = (chest.T @ clav_w, BIND_T["Shoulder_" + side])
                w = world(loc)
                shoulder = w["Arm_" + side][:3, 3]
        blade, edge, hint = a["blade"], a["edge"], a["elbow"]
        # The elbow is set where the fist, holding the weapon the natural way (its blade out of the thumb side, square to
        # the forearm, the edge leading along the forearm), needs the least turn of the wrist: the forearm is a plain
        # hinge, as in Epic Fight's own animations, and the weapon never spins about its own length in the hand.
        best, best_cost = None, 1e9
        dn, dist = _reach(shoulder, hand, UPPER_ARM, FOREARM)
        perp = unit(np.cross(dn, [0.0, 0.0, 1.0]) if abs(dn[2]) < .95 else np.cross(dn, [1.0, 0.0, 0.0]))
        other = np.cross(dn, perp)
        for k in range(96):
            ang = 2 * math.pi * k / 96
            pole = math.cos(ang) * perp + math.sin(ang) * other
            elbow, end = two_bone(shoulder, hand, UPPER_ARM, FOREARM, pole)
            upper_dir, fore_dir = unit(elbow - shoulder), unit(end - elbow)
            if angle_between(upper_dir, fore_dir) > 3:
                z = fore_dir - (fore_dir @ upper_dir) * upper_dir
            else:
                z = pole - (pole @ upper_dir) * upper_dir
            arm_w = frame_yz(upper_dir, unit(z))
            fore_w = frame_xy(arm_w[:, 0], fore_dir)
            natural = fore_w @ BIND_R["Tool_" + side]
            cost = 1.0 * (1 - float(unit(elbow - shoulder) @ hint))
            if blade is not None:
                cost += 2.5 * math.radians(angle_between(-natural[:, 2], blade))
            if edge is not None:
                cost += 0.6 * (1 - float(fore_dir @ edge))
            # An elbow inside the chest is not one; nor one raised above the shoulder for a hand held low
            inside = chest.T @ (elbow - chest_m[:3, 3])
            if abs(inside[0]) < 0.2 and -0.15 < inside[2] < 0.15 and inside[1] > -0.45:
                cost += 3.0
            if elbow[2] > shoulder[2] + 0.06 and hand[2] < shoulder[2]:
                cost += 1.5
            if cost < best_cost:
                best, best_cost = (elbow, end, arm_w, fore_w, natural), cost
        elbow, end, arm_w, fore_w, natural = best
        misses[side] = float(np.linalg.norm(end - hand))
        bend = angle_between(arm_w[:, 1], fore_w[:, 1])
        shoulder_w = w["Shoulder_" + side][:3, :3]
        loc["Arm_" + side] = (shoulder_w.T @ arm_w, BIND_T["Arm_" + side])
        loc["Hand_" + side] = (arm_w.T @ fore_w, BIND_T["Hand_" + side])
        loc["Elbow_" + side] = (BIND_R["Elbow_" + side],
                                BIND_T["Elbow_" + side] + np.array([0, 0.15 * min(1.0, bend / 85), 0]))
        if blade is not None:
            # From the natural grip, the wrist only tilts the blade to where it is asked to point
            tool_w = turn_onto(-natural[:, 2], blade) @ natural
        else:
            tool_w = natural
        tool_t = BIND_T["Tool_" + side].copy()
        slide = p["slide_" + s]
        if slide:
            tool_t = tool_t + fore_w.T @ (tool_w[:, 2] * slide)
        loc["Tool_" + side] = (fore_w.T @ tool_w, tool_t)
    solve.misses = misses
    return loc


# --- moves --------------------------------------------------------------------------------------------------------------

EASES = {
    "linear": lambda u: u,
    "in": lambda u: u * u * u,
    "out": lambda u: 1 - (1 - u) ** 3,
    "inout": lambda u: 4 * u * u * u if u < .5 else 1 - (-2 * u + 2) ** 3 / 2,
    "step": lambda u: 0.0 if u < 1 else 1.0,
}


class Move:
    """An animation: keyed poses, {@code keys} = [(time, {pose values}, ease into this key)], over {@code length} s.

    A value not given at a key holds from the key before. Positions and angles run through their keys on a
    Catmull-Rom spline, so a hand sweeps in an arc; blades turn by slerp. An ease reshapes the time of the stretch
    that ends at its key; "step" jumps there at the key's time (a glitch).
    """

    def __init__(self, name, length, keys):
        self.name, self.length = name, length
        self.keys = sorted(keys, key=lambda k: k[0])
        names = set()
        for k in self.keys:
            names.update(k[1].keys())
        self.tracks = {}
        for n in names:
            pts = [(k[0], k[1][n], k[2] if len(k) > 2 else "linear") for k in self.keys if n in k[1]]
            self.tracks[n] = pts

    def value(self, name, t):
        pts = self.tracks.get(name)
        if not pts:
            return DEFAULTS.get(name)
        if t <= pts[0][0] or len(pts) == 1:
            return pts[0][1]
        if t >= pts[-1][0]:
            return pts[-1][1]
        i = max(k for k in range(len(pts)) if pts[k][0] <= t)
        t0, v0, _ = pts[i]
        t1, v1, ease = pts[i + 1]
        u = EASES[ease]((t - t0) / (t1 - t0)) if t1 > t0 else 1.0
        if v0 is None or v1 is None:
            return v1 if u >= .5 else v0
        if isinstance(v0, str) or isinstance(v1, str):
            return v1 if u >= 1 else v0
        if name in DIRECTIONS:
            return tuple(_turn(np.array(v0, float), np.array(v1, float), u))
        vm = pts[i - 1][1] if i > 0 and pts[i - 1][1] is not None else v0
        vp = pts[i + 2][1] if i + 2 < len(pts) and pts[i + 2][1] is not None else v1
        if ease == "step":
            return v1 if u >= 1 else v0
        a, b, c, d = (np.array(x, float) for x in (vm, v0, v1, vp))
        out = 0.5 * ((2 * b) + (-a + c) * u + (2 * a - 5 * b + 4 * c - d) * u * u + (-a + 3 * b - 3 * c + d) * u ** 3)
        return float(out) if out.ndim == 0 else tuple(out)

    def pose(self, t):
        names = set(self.tracks)
        out = {n: self.value(n, t) for n in names}
        # A blade and its edge turn together, so the edge stays square to the blade
        return out

    def times(self):
        n = max(1, int(round(self.length * FPS)))
        return [self.length * i / n for i in range(n + 1)]


def _turn(a, b, u):
    """Direction {@code a} turned towards {@code b} by {@code u} (a slerp of directions)."""
    a, b = unit(a), unit(b)
    d = float(a @ b)
    if d > 0.9999:
        return a
    if d < -0.9999:
        perp = unit(np.cross(a, [0, 0, 1.0])) if abs(a[2]) < .9 else unit(np.cross(a, [1.0, 0, 0]))
        return axis_angle(perp, 180 * u) @ a
    axis = np.cross(a, b)
    return axis_angle(axis, math.degrees(math.acos(d)) * u) @ a


def bake(move):
    """[(time, joint -> (rotation, translation))] for every sample of the move."""
    return [(t, solve(move.pose(t))) for t in move.times()]


def to_json(frames):
    """Epic Fight's animation JSON for baked frames."""
    anim = []
    for j in JOINTS:
        times, mats = [], []
        for t, loc in frames:
            r, tr = loc[j]
            m = np.eye(4)
            m[:3, :3], m[:3, 3] = r, tr
            times.append(round(t, 4))
            mats.append([round(float(x), 5) + 0.0 for x in m.reshape(-1)])
        # A joint that never moves needs only its first and last key
        if all(np.allclose(mats[0], m, atol=1e-5) for m in mats):
            times, mats = [times[0], times[-1]], [mats[0], mats[-1]]
        anim.append({"name": j, "time": times, "transform": mats})
    return {"animation": anim}


def load_json(path):
    """joint -> [(time, 4 x 4)] from an Epic Fight animation file (to draw it back). A file whose first track is
    "Coord" (the root motion, as some of Epic Fight's own are) has its root given from that track: it is folded into
    the root here, so that every file draws in the same space."""
    data = json.load(open(path, encoding="utf-8"))
    tracks = {e["name"]: [(t, np.array(m, float).reshape(4, 4)) for t, m in zip(e["time"], e["transform"])]
              for e in data["animation"]}
    coord = tracks.pop("Coord", None)
    if coord and "Root" in tracks:
        def at(keys, t):
            if t <= keys[0][0] or len(keys) == 1:
                return keys[0][1]
            if t >= keys[-1][0]:
                return keys[-1][1]
            i = max(k for k in range(len(keys)) if keys[k][0] <= t)
            (t0, m0), (t1, m1) = keys[i], keys[i + 1]
            u = (t - t0) / (t1 - t0)
            m = np.eye(4)
            m[:3, :3] = q2m(slerp(m2q(m0[:3, :3]), m2q(m1[:3, :3]), u))
            m[:3, 3] = m0[:3, 3] * (1 - u) + m1[:3, 3] * u
            return m
        tracks["Root"] = [(t, at(coord, t) @ m) for t, m in tracks["Root"]]
    return tracks


def sample_json(tracks, t):
    """joint -> (rotation, translation) at time t, blended the way Epic Fight does (slerp, lerp)."""
    out = {}
    for j in JOINTS:
        keys = tracks.get(j)
        if not keys:
            out[j] = (BIND_R[j], BIND_T[j])
            continue
        if t <= keys[0][0]:
            m = keys[0][1]
        elif t >= keys[-1][0]:
            m = keys[-1][1]
        else:
            i = max(k for k in range(len(keys)) if keys[k][0] <= t)
            (t0, m0), (t1, m1) = keys[i], keys[i + 1]
            u = (t - t0) / (t1 - t0)
            r = q2m(slerp(m2q(m0[:3, :3]), m2q(m1[:3, :3]), u))
            m = np.eye(4)
            m[:3, :3], m[:3, 3] = r, m0[:3, 3] * (1 - u) + m1[:3, 3] * u
        out[j] = (m[:3, :3], m[:3, 3])
    return out
