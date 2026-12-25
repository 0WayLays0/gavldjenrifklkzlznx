#!/usr/bin/env python3
"""The casters' body animations (player_animation/cast_gestures.json), written with the rig in anim_rig.py.

Every spell a player casts is charged (a second at least, see spells/CastTimeFloor), then goes off: each gesture is two
animations, NAME_charge, that brings the body into the stance and keeps it alive there for as long as the charge can
last, and NAME, that starts from that stance as the spell goes off. Which spell makes which gesture: spells/Gesture.java.

Angles in degrees, positions in model pixels; see anim_rig.py. In short: an arm at x -90 points ahead, -180 up; a positive y
turns it to the player's right (the right arm outward, the left arm inward); a positive z swings the right arm out and the
left arm in; an arm that points straight ahead is turned about itself by z (the palm up). A positive body x leans forward.

    python3 tools/cast_gestures.py            writes the json
    python3 tools/anim_preview.py src/main/resources/assets/arcanes_oublies/player_animation/cast_gestures.json cast_slice out.png
"""
import json
import math
import os

from anim_rig import Anim, to_json

REST = (0, 0, 0)
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../src/main/resources/assets/arcanes_oublies/player_animation/cast_gestures.json")
#: How long a charge is kept alive, and how long it takes to come into it.
LONG, IN = 120, 9


def _held(stance, alive, ticks=LONG, into=IN):
    """A charge: from rest into {@code stance} in {@code into} ticks, then {@code alive(t)} added to it, channel by channel."""
    tracks = {}
    for name, pose in stance.items():
        rest = REST if isinstance(pose, tuple) else 0
        keys = [(0, rest), (into, pose, "out")]
        for t in range(into + 1, ticks + 1):
            add = alive(t).get(name)
            if add is None:
                continue
            soft = min(1., (t - into) / 8)
            keys.append((t, tuple(a + b * soft for a, b in zip(pose, add)) if isinstance(pose, tuple) else pose + add * soft, "linear"))
        if len(keys) == 2:
            keys.append((ticks, pose))
        tracks[name] = keys
    return Anim(ticks, **tracks)


def _s(t, period, phase=0):
    return math.sin(2 * math.pi * (t / period + phase))


def _shiver(k=1., *names):
    """The strain of holding it: small, quick, never the same on both arms; and slow breath."""
    def alive(t):
        grow = k * min(1.6, .5 + t / 45)
        out = {"right_arm": (1.6 * grow * _s(t, 5), 1.1 * grow * _s(t, 7, .3), 0), "left_arm": (1.6 * grow * _s(t, 6, .4), 1.1 * grow * _s(t, 5, .1), 0),
               "body": (.8 * _s(t, 34), 0, 0), "body_pos": (0, .18 * _s(t, 34, .25), 0)}
        return {n: v for n, v in out.items() if not names or n in names}
    return alive


#: Feet planted wide, the left one ahead: they do not leave the ground.
WIDE_L, WIDE_R = (-24, -14, -7), (24, 24, 8)


def _planted(drop=-1.6):
    return {"left_leg": WIDE_L, "right_leg": WIDE_R, "body_pos": (0, drop, 0)}


def slice_():
    """A cut, from over the right shoulder down across to the left hip; the feet anchored, the hand itself the blade."""
    charge = _held({**_planted(), "twist": 38, "body": (-3, 0, -3), "right_arm": (-158, -20, 34), "left_arm": (-58, -8, -16)}, _shiver(.8))
    return charge, Anim(13, **{
        "left_leg": [(0, WIDE_L), (9, WIDE_L), (13, REST)], "right_leg": [(0, WIDE_R), (9, WIDE_R), (13, REST)],
        "body_pos": [(0, (0, -1.6, 0)), (3, (0, -2.4, -1.4), "out3"), (8, (0, -2.1, -1)), (13, REST)],
        "twist": [(0, 42), (3.5, -44, "inout3"), (8, -38), (13, 0)],
        "body": [(0, (-5, 0, -3)), (3.5, (17, 0, 5), "inout3"), (8, (14, 0, 4)), (13, REST)],
        "right_arm": [(0, (-164, -24, 38)), (3.5, (-34, -30, -20), "inout3"), (6, (-24, -30, -24)), (13, REST)],
        "right_arm_shift": [(0, (0, 0, 1)), (3.5, (0, 0, -2), "inout3"), (13, REST)],
        "left_arm": [(0, (-58, -8, -16)), (3.5, (34, 0, -30), "out"), (8, (28, 0, -24)), (13, REST)],
    })


def sweep():
    """A level cut, from the left hip out to the right, the arm at full reach."""
    charge = _held({**_planted(), "twist": -36, "body": (6, 0, 3), "right_arm": (-72, -52, 0), "right_arm_shift": (0, 0, -1), "left_arm": (-20, 0, -26)}, _shiver(.8))
    return charge, Anim(13, **{
        "left_leg": [(0, WIDE_L), (9, WIDE_L), (13, REST)], "right_leg": [(0, WIDE_R), (9, WIDE_R), (13, REST)],
        "body_pos": [(0, (0, -1.6, 0)), (4, (0, -2.6, -.8), "out3"), (8, (0, -2.2, -.6)), (13, REST)],
        "twist": [(0, -40), (4, 40, "inout3"), (8, 34), (13, 0)],
        "body": [(0, (7, 0, 3)), (4, (9, 0, -5), "inout3"), (8, (7, 0, -4)), (13, REST)],
        "right_arm": [(0, (-76, -58, 0)), (4, (-88, 52, 0), "inout3"), (7, (-84, 58, 0)), (13, REST)],
        "right_arm_shift": [(0, (0, 0, -1)), (4, (0, 0, -1.6)), (13, REST)],
        "left_arm": [(0, (-20, 0, -26)), (4, (-62, 40, 0), "out"), (8, (-52, 34, 0)), (13, REST)],
    })


def cleave():
    """Both hands joined over the head, then down with the whole back."""
    charge = _held({**_planted(-1.2), "body": (-11, 0, 0), "right_arm": (-176, -14, 0), "left_arm": (-176, 14, 0)}, _shiver(1.1))
    return charge, Anim(15, **{
        "left_leg": [(0, WIDE_L), (10, (-34, -14, -7)), (15, REST)], "right_leg": [(0, WIDE_R), (10, (32, 24, 8)), (15, REST)],
        "body_pos": [(0, (0, -1.2, .6)), (4, (0, -3.4, -1.8), "in3"), (10, (0, -3.1, -1.6)), (15, REST)],
        "body": [(0, (-15, 0, 0)), (4, (34, 0, 0), "in3"), (10, (30, 0, 0)), (15, REST)],
        "right_arm": [(0, (-184, -14, 0)), (4, (-52, -16, 0), "in3"), (6, (-46, -16, 0)), (10, (-48, -15, 0)), (15, REST)],
        "left_arm": [(0, (-184, 14, 0)), (4, (-52, 16, 0), "in3"), (6, (-46, 16, 0)), (10, (-48, 15, 0)), (15, REST)],
    })


def shot():
    """The hand drawn back to the chest, the other pointing the way; then out before them, palm first, and a little recoil."""
    left, right = (-14, -8, -3), (14, 16, 4)
    charge = _held({"left_leg": left, "right_leg": right, "body_pos": (0, -.6, .4), "twist": 26, "body": (2, 0, 0),
                    "right_arm": (-58, 8, 8), "right_arm_shift": (0, 0, 2.4), "left_arm": (-86, 24, 0)}, _shiver(.6))
    return charge, Anim(11, **{
        "left_leg": [(0, left), (7, left), (11, REST)], "right_leg": [(0, right), (7, right), (11, REST)],
        "body_pos": [(0, (0, -.6, .6)), (2, (0, -.9, -1.4), "out3"), (4, (0, -.8, -.6)), (11, REST)],
        "twist": [(0, 30), (2, -30, "out3"), (4, -22), (7, -22), (11, 0)],
        "body": [(0, (0, 0, 0)), (2, (9, 0, 0), "out3"), (4, (3, 0, 0)), (11, REST)],
        "right_arm": [(0, (-56, 8, 8)), (2, (-94, 28, 0), "out3"), (4, (-108, 22, 0), "out"), (7, (-96, 22, 0)), (11, REST)],
        "right_arm_shift": [(0, (0, 0, 2.8)), (2, (0, 0, -3), "out3"), (4, (0, 0, -.6)), (11, REST)],
        "left_arm": [(0, (-86, 24, 0)), (2, (26, 0, -12), "out"), (7, (20, 0, -10)), (11, REST)],
    })


def throw():
    """Something held behind the ear, then let go with a snap of the whole arm."""
    left, right = (-18, -8, -3), (18, 18, 4)
    charge = _held({"left_leg": left, "right_leg": right, "body_pos": (0, -.7, .6), "twist": 34, "body": (-7, 0, -2),
                    "right_arm": (-128, 34, 30), "right_arm_shift": (0, 0, 1.4), "left_arm": (-78, 14, 0)}, _shiver(.5))
    return charge, Anim(12, **{
        "left_leg": [(0, left), (8, (-28, -8, -3)), (12, REST)], "right_leg": [(0, right), (8, (26, 18, 4)), (12, REST)],
        "body_pos": [(0, (0, -.7, .8)), (3, (0, -1.6, -1.8), "out3"), (8, (0, -1.4, -1.4)), (12, REST)],
        "twist": [(0, 38), (3, -32, "inout3"), (8, -26), (12, 0)],
        "body": [(0, (-9, 0, -2)), (3, (18, 0, 3), "inout3"), (8, (14, 0, 2)), (12, REST)],
        "right_arm": [(0, (-136, 36, 34)), (2, (-120, 24, 6), "in"), (3.5, (-66, 6, -8), "out"), (6, (-34, -14, -14)), (12, REST)],
        "right_arm_shift": [(0, (0, 0, 1.6)), (3, (0, 0, -2.6), "out3"), (12, REST)],
        "left_arm": [(0, (-78, 14, 0)), (3, (32, 0, -18), "out"), (8, (26, 0, -14)), (12, REST)],
    })


def great():
    """A great attack: the left hand held out before them, its palm to the sky; over it the right hand turns and turns, and
    what it stirs there grows (client/render/ManaPalmLayer: a pale blue mana). Then it is pushed away, with both hands."""
    left, right = (-20, -10, -4), (20, 18, 5)
    stance = {"left_leg": left, "right_leg": right, "body_pos": (0, -1.2, 0), "twist": 6, "body": (6, 0, 0),
              "left_arm": (-68, 16, 62), "left_arm_shift": (-1, 0, -1), "right_arm": (-116, -26, 0), "right_arm_shift": (0, 0, -1)}

    def alive(t):
        # Round over the palm, wider and quicker as it grows
        k = min(1., t / 60)
        turn = 2 * math.pi * (t / 15 + .35 * k * t / 15)
        r = 9 + 5 * k
        return {"right_arm": (r * math.sin(turn) - 5 * k, r * math.cos(turn), 0), "left_arm": (.9 * _s(t, 6) * (1 + k), .6 * _s(t, 5, .2), 0),
                "twist": 3 * math.cos(turn), "body": (3 * k + .8 * _s(t, 34), 0, 0), "body_pos": (0, -.9 * k + .15 * _s(t, 34, .3), .4 * k)}
    return _held(stance, alive), Anim(17, **{
        "left_leg": [(0, left), (5, (-36, -10, -4), "out3"), (12, (-33, -10, -4)), (17, REST)], "right_leg": [(0, right), (5, (34, 18, 5), "out3"), (12, (31, 18, 5)), (17, REST)],
        "body_pos": [(0, (0, -2, .4)), (2.5, (0, -2.2, 2), "out"), (5, (0, -3.2, -3), "out3"), (12, (0, -2.9, -2.4)), (17, REST)],
        "twist": [(0, 6), (2.5, 34, "out"), (5, -12, "out3"), (12, -9), (17, 0)],
        "body": [(0, (9, 0, 0)), (2.5, (-4, 0, 0), "out"), (5, (21, 0, 0), "out3"), (12, (17, 0, 0)), (17, REST)],
        "right_arm": [(0, (-118, -26, 0)), (2.5, (-62, 10, 10), "out"), (5, (-98, 0, 0), "out3"), (7, (-104, 1, 0)), (12, (-98, 1, 0)), (17, REST)],
        "right_arm_shift": [(0, (0, 0, -1)), (2.5, (0, 0, 2.6), "out"), (5, (0, 0, -3.4), "out3"), (12, (0, 0, -2.8)), (17, REST)],
        "left_arm": [(0, (-68, 16, 62)), (2.5, (-76, 14, 40), "out"), (5, (-98, 14, 0), "out3"), (7, (-104, 13, 0)), (12, (-98, 13, 0)), (17, REST)],
        "left_arm_shift": [(0, (-1, 0, -1)), (2.5, (-1, 0, 1), "out"), (5, (0, 0, -2.6), "out3"), (12, (0, 0, -2.2)), (17, REST)],
    })


def blink():
    """Gathered into themselves, arms crossed on the chest, knees bent, trembling; then, there, flung open."""
    legs_l, legs_r = (-34, -6, -4), (30, 10, 4)
    charge = _held({"left_leg": legs_l, "right_leg": legs_r, "body_pos": (0, -2.4, 0), "body": (20, 0, 0),
                    "right_arm": (-78, -50, 0), "left_arm": (-70, 50, 0), "right_arm_shift": (0, 0, -.6)}, _shiver(1.5))
    return charge, Anim(12, **{
        "left_leg": [(0, legs_l), (2, (8, 0, -7), "out3"), (6, (-10, 0, -4)), (12, REST)], "right_leg": [(0, legs_r), (2, (-6, 0, 7), "out3"), (6, (12, 0, 4)), (12, REST)],
        "body_pos": [(0, (0, -2.8, 0)), (2, (0, 2.6, 0), "out3"), (6, (0, -.8, 0), "in"), (12, REST)],
        "body": [(0, (24, 0, 0)), (2, (-13, 0, 0), "out3"), (6, (6, 0, 0)), (12, REST)],
        "right_arm": [(0, (-82, -54, 0)), (2, (-14, 0, 84), "out3"), (6, (-6, 0, 52)), (12, REST)],
        "left_arm": [(0, (-74, 54, 0)), (2, (-14, 0, -84), "out3"), (6, (-6, 0, -52)), (12, REST)],
    })


#: Down on one knee, as far as legs of one piece can.
KNEEL_L, KNEEL_R = (-58, -8, -5), (52, 12, 5)


def ground():
    """Down on one knee, a hand raised; then the palm driven into the ground."""
    charge = _held({"left_leg": KNEEL_L, "right_leg": KNEEL_R, "body_pos": (0, -5, 0), "body": (14, 0, 0), "twist": 24,
                    "right_arm": (-142, 6, 16), "left_arm": (-46, 20, 0)}, _shiver(.8))
    return charge, Anim(16, **{
        "left_leg": [(0, KNEEL_L), (11, KNEEL_L), (16, REST)], "right_leg": [(0, KNEEL_R), (11, KNEEL_R), (16, REST)],
        "body_pos": [(0, (0, -4.6, 0)), (3, (0, -5.8, -1.6), "in3"), (11, (0, -5.6, -1.5)), (16, REST)],
        "body": [(0, (10, 0, 0)), (3, (44, 0, 0), "in3"), (5, (40, 0, 0)), (11, (40, 0, 0)), (16, REST)],
        "twist": [(0, 30), (3, -26, "in3"), (11, -24), (16, 0)],
        "right_arm": [(0, (-154, 6, 18)), (3, (-42, 14, 0), "in3"), (11, (-42, 14, 0)), (16, REST)],
        "right_arm_shift": [(0, REST), (3, (0, 1.6, -1.6), "in3"), (11, (0, 1.6, -1.6)), (16, REST)],
        "left_arm": [(0, (-46, 20, 0)), (3, (30, 0, -34), "out"), (11, (24, 0, -28)), (16, REST)],
    })


def raise_():
    """Both hands low, as if under something heavy; then all of it lifted out of the ground."""
    left, right = (-20, -8, -6), (18, 12, 6)
    charge = _held({"left_leg": left, "right_leg": right, "body_pos": (0, -2, 0), "body": (22, 0, 0),
                    "right_arm": (-46, -4, 18), "left_arm": (-46, 4, -18)}, _shiver(1.2))
    return charge, Anim(17, **{
        "left_leg": [(0, left), (5, (-8, -8, -6)), (12, (-8, -8, -6)), (17, REST)], "right_leg": [(0, right), (5, (8, 12, 6)), (12, (8, 12, 6)), (17, REST)],
        "body_pos": [(0, (0, -2.6, 0)), (5, (0, .2, .6), "back_soft"), (12, (0, 0, .5)), (17, REST)],
        "body": [(0, (27, 0, 0)), (5, (-13, 0, 0), "back_soft"), (12, (-10, 0, 0)), (17, REST)],
        "right_arm": [(0, (-38, -4, 18)), (5, (-152, 6, 16), "back_soft"), (12, (-146, 6, 16)), (17, REST)],
        "left_arm": [(0, (-38, 4, -18)), (5, (-152, -6, -16), "back_soft"), (12, (-146, -6, -16)), (17, REST)],
    })


def sky():
    """A hand held up to the sky, the other open towards the ground; then what is up there pulled down."""
    left, right = (-14, -8, -4), (14, 14, 4)
    charge = _held({"left_leg": left, "right_leg": right, "body_pos": (0, -.4, .3), "body": (-9, 0, 0), "twist": 12,
                    "right_arm": (-176, 8, 10), "right_arm_shift": (0, -1, 0), "left_arm": (-18, 0, -40)}, _shiver(.9))
    return charge, Anim(15, **{
        "left_leg": [(0, left), (10, (-28, -8, -4)), (15, REST)], "right_leg": [(0, right), (10, (26, 14, 4)), (15, REST)],
        "body_pos": [(0, (0, 0, .4)), (4, (0, -2.6, -1.4), "in3"), (10, (0, -2.4, -1.2)), (15, REST)],
        "body": [(0, (-13, 0, 0)), (4, (24, 0, 0), "in3"), (10, (21, 0, 0)), (15, REST)],
        "twist": [(0, 16), (4, -26, "in3"), (10, -22), (15, 0)],
        "right_arm": [(0, (-184, 8, 10)), (4, (-36, 4, 6), "in3"), (6, (-28, 4, 8)), (10, (-30, 4, 8)), (15, REST)],
        "right_arm_shift": [(0, (0, -1.4, 0)), (4, REST, "in3"), (15, REST)],
        "left_arm": [(0, (-18, 0, -40)), (4, (22, 0, -34), "out"), (10, (18, 0, -28)), (15, REST)],
    })


def ward():
    """Forearms crossed before the face; then thrown open, the chest out: it is on them."""
    left, right = (-10, -6, -5), (10, 10, 5)
    charge = _held({"left_leg": left, "right_leg": right, "body_pos": (0, -1, 0), "body": (11, 0, 0),
                    "right_arm": (-112, -44, 0), "left_arm": (-104, 44, 0), "right_arm_shift": (0, 0, -.6)}, _shiver(1))
    return charge, Anim(15, **{
        "left_leg": [(0, left), (10, left), (15, REST)], "right_leg": [(0, right), (10, right), (15, REST)],
        "body_pos": [(0, (0, -1.4, 0)), (4, (0, .3, 0), "back_soft"), (10, (0, .2, 0)), (15, REST)],
        "body": [(0, (15, 0, 0)), (4, (-11, 0, 0), "back_soft"), (10, (-9, 0, 0)), (15, REST)],
        "right_arm": [(0, (-116, -48, 0)), (4, (-26, 18, 58), "back_soft"), (10, (-22, 16, 50)), (15, REST)],
        "left_arm": [(0, (-108, 48, 0)), (4, (-26, -18, -58), "back_soft"), (10, (-22, -16, -50)), (15, REST)],
    })


def seize():
    """An open hand reaching for someone; it closes on them, and is drawn back to the hip."""
    left, right = (-18, -10, -4), (18, 18, 5)
    charge = _held({"left_leg": left, "right_leg": right, "body_pos": (0, -1, -.6), "twist": -20, "body": (9, 0, 0),
                    "right_arm": (-90, 18, 0), "right_arm_shift": (0, 0, -1.6), "left_arm": (16, 0, -16)}, _shiver(1.1))
    return charge, Anim(15, **{
        "left_leg": [(0, left), (10, left), (15, REST)], "right_leg": [(0, right), (10, (24, 18, 5)), (15, REST)],
        "body_pos": [(0, (0, -1.2, -1)), (2, (0, -1.4, -1.8), "out3"), (6, (0, -2, 1.6), "inout3"), (10, (0, -1.8, 1.4)), (15, REST)],
        "twist": [(0, -24), (2, -34, "out3"), (6, 34, "inout3"), (10, 29), (15, 0)],
        "body": [(0, (10, 0, 0)), (2, (14, 0, 0), "out3"), (6, (-9, 0, -3), "inout3"), (10, (-7, 0, -2)), (15, REST)],
        "right_arm": [(0, (-92, 20, 0)), (2, (-94, 30, 0), "out3"), (6, (-26, -14, 14), "inout3"), (10, (-24, -12, 14)), (15, REST)],
        "right_arm_shift": [(0, (0, 0, -1.8)), (2, (0, 0, -3.2), "out3"), (6, (0, 0, 2), "inout3"), (15, REST)],
        "left_arm": [(0, (16, 0, -16)), (6, (-58, 10, 0), "out"), (10, (-48, 8, 0)), (15, REST)],
    })


def summon():
    """A circle drawn in the air, and drawn again; then both arms opened to what comes through it."""
    left, right = (-10, -6, -3), (10, 12, 4)
    stance = {"left_leg": left, "right_leg": right, "body_pos": (0, -.4, 0), "body": (3, 0, 0), "twist": -4, "right_arm": (-100, 4, 0), "right_arm_shift": (0, 0, -1),
              "left_arm": (-52, 16, 40)}

    def alive(t):
        turn = 2 * math.pi * t / 22
        return {"right_arm": (24 * math.sin(turn), 24 * math.cos(turn), 0), "twist": 7 * math.cos(turn), "left_arm": (2 * _s(t, 30), 0, 0), "body": (2 * math.sin(turn), 0, 0)}
    return _held(stance, alive), Anim(18, **{
        "left_leg": [(0, left), (13, left), (18, REST)], "right_leg": [(0, right), (13, right), (18, REST)],
        "body_pos": [(0, (0, -.6, 0)), (3, (0, -1.4, 0), "out"), (7, (0, .1, .4), "inout"), (18, REST)],
        "body": [(0, (4, 0, 0)), (3, (12, 0, 0), "out"), (7, (-9, 0, 0), "inout"), (13, (-7, 0, 0)), (18, REST)],
        "right_arm": [(0, (-92, 0, 0)), (3, (-72, -30, 0), "out"), (7, (-124, 26, 24), "back_soft"), (13, (-116, 24, 24)), (18, REST)],
        "left_arm": [(0, (-52, 16, 40)), (3, (-72, 30, 0), "out"), (7, (-124, -26, -24), "back_soft"), (13, (-116, -24, -24)), (18, REST)],
    })


def offer():
    """Hands cupped against the heart; then held out, open."""
    left, right = (-8, -6, -3), (8, 10, 3)
    charge = _held({"left_leg": left, "right_leg": right, "body_pos": (0, -.6, 0), "body": (12, 0, 0),
                    "right_arm": (-66, -34, 0), "left_arm": (-66, 34, 0), "right_arm_shift": (0, 0, .4), "left_arm_shift": (0, 0, .4)},
                   lambda t: {"right_arm": (3 * _s(t, 26), 0, 0), "left_arm": (3 * _s(t, 26), 0, 0), "body": (1.6 * _s(t, 26, .2), 0, 0)})
    return charge, Anim(18, **{
        "left_leg": [(0, left), (6, (-20, -6, -3)), (13, (-20, -6, -3)), (18, REST)], "right_leg": [(0, right), (6, (18, 10, 3)), (13, (18, 10, 3)), (18, REST)],
        "body_pos": [(0, (0, -.8, .4)), (6, (0, -1.4, -1), "inout"), (13, (0, -1.3, -.9)), (18, REST)],
        "body": [(0, (14, 0, 0)), (6, (9, 0, 0)), (13, (8, 0, 0)), (18, REST)],
        "right_arm": [(0, (-62, -38, 0)), (6, (-84, 6, -40), "inout"), (13, (-82, 9, -46)), (18, REST)],
        "left_arm": [(0, (-62, 38, 0)), (6, (-84, -6, 40), "inout"), (13, (-82, -9, 46)), (18, REST)],
        "right_arm_shift": [(0, (0, 0, .6)), (6, (0, 0, -2)), (13, (0, 0, -1.8)), (18, REST)],
        "left_arm_shift": [(0, (0, 0, .6)), (6, (0, 0, -2)), (13, (0, 0, -1.8)), (18, REST)],
    })


def write():
    """Signs traced in the air with two fingers, quick and sure, as on a page; then the palm set to them, and they go."""
    left, right = (-10, -6, -3), (10, 14, 4)
    stance = {"left_leg": left, "right_leg": right, "body_pos": (0, -.4, 0), "body": (5, 0, 0), "twist": -10, "right_arm": (-94, 6, 0), "right_arm_shift": (0, 0, -1.2),
              "left_arm": (-62, 26, 20)}

    def alive(t):
        # Strokes: down, across, round, never quite the same
        x = 13 * _s(t, 9) * (.6 + .4 * _s(t, 31)) + 5 * _s(t, 4.3, .2)
        y = 19 * _s(t, 23, .1) + 6 * _s(t, 6.1)
        return {"right_arm": (x, y, 0), "twist": y * .12, "left_arm": (1.2 * _s(t, 28), 0, 0)}
    return _held(stance, alive), Anim(13, **{
        "left_leg": [(0, left), (8, (-20, -6, -3)), (13, REST)], "right_leg": [(0, right), (8, (20, 14, 4)), (13, REST)],
        "body_pos": [(0, (0, -.5, .3)), (3, (0, -1.2, -1.4), "out3"), (8, (0, -1, -1.1)), (13, REST)],
        "twist": [(0, 6), (1.5, 18, "out"), (3.5, -26, "out3"), (8, -22), (13, 0)],
        "body": [(0, (4, 0, 0)), (3.5, (10, 0, 0), "out3"), (8, (8, 0, 0)), (13, REST)],
        "right_arm": [(0, (-94, 2, 0)), (1.5, (-70, 0, 6), "out"), (3.5, (-94, 24, 0), "out3"), (8, (-92, 22, 0)), (13, REST)],
        "right_arm_shift": [(0, (0, 0, -1)), (1.5, (0, 0, 1.6), "out"), (3.5, (0, 0, -3), "out3"), (8, (0, 0, -2.6)), (13, REST)],
        "left_arm": [(0, (-62, 26, 20)), (3.5, (-20, 10, 0), "out"), (13, REST)],
    })


def tear():
    """Fingers set in the air as in cloth; it is torn open."""
    charge = _held({**_planted(-1.2), "body": (12, 0, 0), "right_arm": (-92, -22, 0), "left_arm": (-92, 22, 0), "right_arm_shift": (0, 0, -1), "left_arm_shift": (0, 0, -1)}, _shiver(1.5))
    return charge, Anim(15, **{
        "left_leg": [(0, WIDE_L), (10, WIDE_L), (15, REST)], "right_leg": [(0, WIDE_R), (10, WIDE_R), (15, REST)],
        "body_pos": [(0, (0, -1.4, -.4)), (4, (0, -1.8, .8), "out3"), (10, (0, -1.6, .7)), (15, REST)],
        "body": [(0, (15, 0, 0)), (4, (-7, 0, 0), "out3"), (10, (-5, 0, 0)), (15, REST)],
        "right_arm": [(0, (-94, -26, 0)), (4, (-88, 72, 6), "inout3"), (10, (-80, 70, 8)), (15, REST)],
        "left_arm": [(0, (-94, 26, 0)), (4, (-88, -72, -6), "inout3"), (10, (-80, -70, -8)), (15, REST)],
        "right_arm_shift": [(0, (0, 0, -1)), (4, (-.6, 0, 0)), (15, REST)], "left_arm_shift": [(0, (0, 0, -1)), (4, (.6, 0, 0)), (15, REST)],
    })


def beam():
    """Both hands out, one over the other, and all their weight behind them for as long as it pours."""
    left, right = (-30, -10, -4), (30, 18, 5)
    charge = _held({"left_leg": left, "right_leg": right, "body_pos": (0, -2.4, -1), "body": (15, 0, 0), "right_arm": (-104, -9, 0), "left_arm": (-98, 9, 0),
                    "right_arm_shift": (0, 0, -1.6), "left_arm_shift": (0, 0, -1.6)},
                   lambda t: {"right_arm": (2.2 * _s(t, 4), 1.4 * _s(t, 5, .3), 0), "left_arm": (2.2 * _s(t, 5, .5), 1.4 * _s(t, 4, .1), 0),
                              "body_pos": (0, .3 * _s(t, 6), .5 * _s(t, 9)), "body": (1.4 * _s(t, 21), 0, 0)}, ticks=200, into=6)
    return charge, None


def storm():
    """Drawn in, low and turned; then round on themselves, arms out: it goes from them on every side."""
    left, right = (-24, -10, -5), (24, 16, 5)
    charge = _held({"left_leg": left, "right_leg": right, "body_pos": (0, -2, 0), "body": (16, 0, 0), "twist": 40,
                    "right_arm": (-30, -30, 20), "left_arm": (-74, 52, 0)}, _shiver(1.1))
    return charge, Anim(16, **{
        "left_leg": [(0, left), (9, (-12, -10, -8)), (12, (-12, -10, -8)), (16, REST)], "right_leg": [(0, right), (9, (12, 16, 8)), (12, (12, 16, 8)), (16, REST)],
        "body_pos": [(0, (0, -2.2, 0)), (3, (0, .6, 0), "out"), (9, (0, -1, 0)), (16, REST)],
        "body": [(0, (16, 0, 0)), (9, (4, -360, 0), "inout"), (12, (3, -360, 0)), (16, (0, -360, 0))],
        "twist": [(0, 40), (3, 0, "out"), (16, 0)],
        "right_arm": [(0, (-30, -30, 20)), (3, (-12, 0, 86), "out"), (10, (-10, 0, 82)), (16, REST)],
        "left_arm": [(0, (-74, 52, 0)), (3, (-12, 0, -86), "out"), (10, (-10, 0, -82)), (16, REST)],
    })


GESTURES = {"slice": slice_, "sweep": sweep, "cleave": cleave, "shot": shot, "throw": throw, "great": great, "blink": blink, "ground": ground, "raise": raise_,
            "sky": sky, "ward": ward, "seize": seize, "summon": summon, "offer": offer, "write": write, "tear": tear, "beam": beam, "storm": storm}


def _thin(a):
    """Every tick while it comes, then every other one: it moves slowly enough there."""
    for bone in a["bones"].values():
        for channel, keys in bone.items():
            items = list(keys.items())
            bone[channel] = dict(kv for i, kv in enumerate(items) if i <= IN + 2 or i % 2 == 0 or i == len(items) - 1)
    return a


def animations():
    out = {}
    for name, make in GESTURES.items():
        charge, release = make()
        out["cast_" + name + "_charge"] = _thin(to_json(charge))
        if release is not None:
            out["cast_" + name] = to_json(release)
    return {"format_version": "1.8.0", "animations": out}


if __name__ == "__main__":
    with open(OUT, "w", encoding="utf-8") as f:
        json.dump(animations(), f, separators=(",", ":"))
    print(os.path.getsize(OUT) // 1024, "KB")
