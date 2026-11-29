#!/usr/bin/env python3
"""The three weapons' Epic Fight movesets, keyed with the rig of ef_rig.py: all new animations.

- The Soldier's Longsword: a plain two-handed sword fought the old way, cuts from the shoulder through the body, a
  cross-cut at head height, a lunging thrust; its art, the Murder-Stroke, turns it round and swings the hilt as a
  hammer.
- The Glitch Blade: a black shard of a sword that does not keep to time; its blows stutter, skip frames, rewind and
  start again; it steps out of one place into another; its art, Desync, is three such blinks through those in front.
- The Ring Chakrams: a ring blade in each hand, after the Rings' fighting art: back-hand and fore-hand cuts, a
  scissor cut, a spin, a ring of light thrown; its art, Orbit, a whirl of three spins flinging two rings of light.

Units and axes are ef_rig.py's: blocks and degrees; x to the body's right, y forward, z up; feet on z = 0. Each move
gives its keys as (time in seconds, pose values, ease into the key); the timings of the blows (when they can land) are
written beside each move and must match the ones the Java side gives Epic Fight (compat/epicfight/EfAnimations).

Called by gen_assets.py, or run alone: writes the animations into
assets/arcanes_oublies/animmodels/animations/biped/combat/ and their trail data next to them; with --preview <dir>
it also draws each one as a contact sheet there.
"""
import json
import os
import sys

import ef_rig as rig

OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "arcanes_oublies",
                   "animmodels", "animations", "biped", "combat")

# --- stances ------------------------------------------------------------------------------------------------------------

#: A fencer's stance: left foot forward, right foot back and turned out.
LEFT_FWD = {"foot_l": (-0.14, 0.24, 0.0), "foot_r": (0.2, -0.18, 0.0), "toe_l": -6.0, "toe_r": 35.0}
#: The other way round: right foot forward.
RIGHT_FWD = {"foot_l": (-0.2, -0.18, 0.0), "foot_r": (0.14, 0.26, 0.0), "toe_l": -35.0, "toe_r": 6.0}
#: Feet apart, square.
WIDE = {"foot_l": (-0.24, 0.02, 0.0), "foot_r": (0.24, 0.02, 0.0), "toe_l": -15.0, "toe_r": 15.0}
#: A deep lunge: right foot far forward, left leg stretched back.
LUNGE_R = {"foot_l": (-0.18, -0.42, 0.0), "foot_r": (0.12, 0.5, 0.0), "toe_l": -40.0, "toe_r": 4.0}


def pose(*parts, **values):
    out = {}
    for p in parts:
        out.update(p)
    out.update(values)
    return out


def two(hand, blade, edge, **values):
    """Both hands on the longsword's hilt: the right one at {@code hand}, the left one below it."""
    return pose({"hand_r": hand, "blade_r": blade, "edge_r": edge, "grip": "two"}, values)


# --- the Soldier's Longsword (two hands) --------------------------------------------------------------------------------

#: The guard the longsword's moves start from and come back to: the hilt by the right hip, the point at the eyes.
LS_GUARD = two((0.16, 0.26, 1.02), (0.05, 1.0, 0.62), (0.0, 0.45, -1.0), yaw=22, twist=18, drop=0.06,
               **LEFT_FWD)


def longsword_moves():
    moves = []
    # 1. Oberhau: from the right shoulder down through the body to the left knee, a step in on the right foot
    moves.append((rig.Move("longsword_auto1", 0.8, [
        (0.0, LS_GUARD),
        (0.18, two((0.34, -0.02, 1.62), (0.18, -0.55, 0.82), (0.05, 0.9, 0.42), yaw=30, twist=34, drop=0.04,
                   lean=-4, **LEFT_FWD), "out"),
        (0.26, two((0.18, 0.4, 1.34), (-0.42, 0.86, 0.3), (-0.55, 0.15, -0.82), yaw=12, twist=6, drop=0.1, lean=6,
                   move=(0.0, 0.18), **RIGHT_FWD), "in"),
        (0.34, two((-0.12, 0.42, 0.98), (-0.72, 0.38, -0.58), (-0.42, -0.3, -0.85), yaw=-8, twist=-26, drop=0.16,
                   lean=12, move=(0.0, 0.36), **RIGHT_FWD), "linear"),
        (0.48, two((-0.22, 0.26, 0.86), (-0.6, -0.25, -0.76), (0.1, -0.85, -0.5), yaw=-14, twist=-36, drop=0.16,
                   lean=12, move=(0.0, 0.4), **RIGHT_FWD), "out"),
        (0.8, two((-0.05, 0.3, 0.95), (-0.25, 0.85, 0.45), (0.1, 0.4, -0.9), yaw=0, twist=-10, drop=0.1, lean=6,
                  move=(0.0, 0.4), **RIGHT_FWD), "inout"),
    ]), {"hits": [(0.2, 0.36)], "weapon": "blade:1.25"}))
    # 2. Unterhau: from low on the left up through the body to high on the right, stepping in on the left foot
    moves.append((rig.Move("longsword_auto2", 0.75, [
        (0.0, two((-0.05, 0.3, 0.95), (-0.25, 0.85, 0.45), (0.1, 0.4, -0.9), twist=-10, drop=0.1, lean=6,
                  **RIGHT_FWD)),
        (0.13, two((-0.24, 0.12, 0.86), (-0.55, -0.4, -0.73), (0.45, 0.55, 0.7), yaw=-18, twist=-42, drop=0.14,
                   lean=8, **RIGHT_FWD), "out"),
        (0.21, two((0.0, 0.42, 1.1), (0.15, 0.98, -0.1), (0.6, -0.05, 0.8), yaw=-2, twist=-4, drop=0.12, lean=6,
                   move=(0.0, 0.16), **LEFT_FWD), "in"),
        (0.29, two((0.3, 0.32, 1.42), (0.66, 0.36, 0.66), (0.25, -0.6, 0.75), yaw=14, twist=30, drop=0.08, lean=2,
                   move=(0.0, 0.3), **LEFT_FWD), "linear"),
        (0.42, two((0.32, 0.04, 1.6), (0.32, -0.52, 0.8), (-0.05, -0.85, 0.5), yaw=18, twist=36, drop=0.06,
                   move=(0.0, 0.32), **LEFT_FWD), "out"),
        (0.75, two((0.3, 0.06, 1.56), (0.2, -0.42, 0.88), (0.1, 0.9, 0.35), yaw=14, twist=28, drop=0.05,
                   move=(0.0, 0.32), **LEFT_FWD), "inout"),
    ]), {"hits": [(0.15, 0.31)], "weapon": "blade:1.25"}))
    # 3. Zwerchhau: hands high, the blade flat, a cut across at head height from the right
    moves.append((rig.Move("longsword_auto3", 0.8, [
        (0.0, two((0.3, 0.06, 1.56), (0.2, -0.42, 0.88), (0.1, 0.9, 0.35), yaw=14, twist=28, drop=0.05,
                  **LEFT_FWD)),
        (0.14, two((0.36, 0.1, 1.6), (0.75, -0.65, 0.12), (0.65, 0.75, 0.0), yaw=26, twist=44, drop=0.07,
                   **LEFT_FWD), "out"),
        (0.21, two((0.3, 0.32, 1.58), (0.86, 0.5, 0.06), (-0.5, 0.86, 0.0), yaw=14, twist=20, drop=0.08,
                   move=(0.0, 0.14), **LEFT_FWD), "in"),
        (0.28, two((0.08, 0.44, 1.54), (-0.4, 0.92, 0.0), (-0.92, -0.4, 0.0), yaw=-6, twist=-16, drop=0.1, lean=6,
                   move=(0.0, 0.3), **RIGHT_FWD), "linear"),
        (0.37, two((-0.14, 0.3, 1.44), (-0.86, -0.3, -0.16), (0.3, -0.92, 0.0), yaw=-16, twist=-40, drop=0.1,
                   lean=6, move=(0.0, 0.34), **RIGHT_FWD), "out"),
        (0.8, two((0.02, 0.3, 1.12), (-0.1, 0.9, 0.5), (0.0, 0.45, -1.0), yaw=-4, twist=-8, drop=0.08, lean=4,
                  move=(0.0, 0.34), **RIGHT_FWD), "inout"),
    ]), {"hits": [(0.16, 0.33)], "weapon": "blade:1.25"}))
    # 4. Stich: gathered into the ox guard, the point at the face, then a long lunge
    moves.append((rig.Move("longsword_auto4", 1.0, [
        (0.0, two((0.02, 0.3, 1.12), (-0.1, 0.9, 0.5), (0.0, 0.45, -1.0), yaw=-4, twist=-8, drop=0.08, lean=4,
                  **RIGHT_FWD)),
        (0.16, two((0.2, 0.1, 1.58), (-0.05, 1.0, -0.22), (0.0, 0.2, 1.0), yaw=30, twist=44, drop=0.06,
                   **LEFT_FWD), "out"),
        (0.24, two((0.2, 0.02, 1.56), (-0.05, 1.0, -0.2), (0.0, 0.2, 1.0), yaw=32, twist=46, drop=0.12, lean=-4,
                   **LEFT_FWD), "inout"),
        (0.33, two((0.1, 0.55, 1.42), (-0.02, 1.0, -0.08), (0.0, 0.08, 1.0), yaw=16, twist=16, drop=0.2, lean=16,
                   move=(0.0, 0.85), **LUNGE_R), "in"),
        (0.48, two((0.1, 0.57, 1.4), (-0.02, 1.0, -0.1), (0.0, 0.1, 1.0), yaw=16, twist=16, drop=0.22, lean=17,
                   move=(0.0, 0.92), **LUNGE_R), "out"),
        (1.0, two((0.12, 0.28, 1.04), (0.05, 1.0, 0.62), (0.0, 0.45, -1.0), yaw=16, twist=14, drop=0.08, lean=4,
                  move=(0.0, 0.92), **LEFT_FWD), "inout"),
    ]), {"hits": [(0.27, 0.42)], "weapon": "blade:1.25"}))
    # Dash: a leap with the sword raised, landing in a cut straight down
    moves.append((rig.Move("longsword_dash", 0.9, [
        (0.0, two((0.28, 0.0, 1.62), (0.15, -0.55, 0.82), (0.0, 0.9, 0.4), yaw=16, twist=24, lean=10, drop=0.06,
                  **RIGHT_FWD)),
        (0.16, two((0.2, -0.1, 1.86), (0.05, -0.7, 0.7), (0.0, 0.7, 0.7), yaw=10, twist=16, lean=4, drop=-0.16,
                   move=(0.0, 0.9), foot_r=(0.12, 0.16, 0.24), foot_l=(-0.15, -0.22, 0.16), toe_r=6.0,
                   toe_l=-20.0), "out"),
        (0.28, two((0.08, 0.6, 1.0), (0.0, 0.6, -0.8), (0.0, 0.3, -0.95), yaw=4, twist=4, lean=22, drop=0.3,
                   move=(0.0, 1.6), **LUNGE_R), "in"),
        (0.42, two((0.02, 0.46, 0.82), (0.0, 0.3, -0.95), (0.0, -0.95, -0.3), yaw=2, twist=0, lean=24, drop=0.32,
                   move=(0.0, 1.66), **LUNGE_R), "out"),
        (0.9, two((0.14, 0.26, 1.02), (0.05, 1.0, 0.6), (0.0, 0.45, -1.0), yaw=18, twist=14, lean=6, drop=0.08,
                  move=(0.0, 1.66), **LEFT_FWD), "inout"),
    ]), {"hits": [(0.2, 0.36)], "weapon": "blade:1.25"}))
    # In the air: a cut straight down
    moves.append((rig.Move("longsword_air", 0.7, [
        (0.0, two((0.15, -0.05, 1.8), (0.0, -0.5, 0.86), (0.0, 0.86, 0.5), lean=-4, drop=-0.05,
                  foot_l=(-0.15, 0.05, 0.25), foot_r=(0.15, -0.1, 0.35))),
        (0.15, two((0.05, 0.56, 1.15), (0.0, 0.7, -0.7), (0.0, 0.7, -0.7), lean=20, drop=0.0,
                   foot_l=(-0.15, 0.1, 0.18), foot_r=(0.15, -0.05, 0.26)), "in"),
        (0.3, two((0.0, 0.42, 0.92), (0.0, 0.2, -0.98), (0.0, -0.98, -0.2), lean=22, drop=0.12, **LEFT_FWD), "out"),
        (0.7, two((0.12, 0.28, 1.04), (0.05, 1.0, 0.6), (0.0, 0.45, -1.0), lean=6, drop=0.08, yaw=16, twist=14,
                  **LEFT_FWD), "inout"),
    ]), {"hits": [(0.08, 0.26)], "weapon": "blade:1.25"}))
    # The Murder-Stroke: both hands slide up onto the blade, the sword turned round, the hilt swung as a hammer
    flip = dict(slide_r=0.62)
    moves.append((rig.Move("longsword_murder_stroke", 1.3, [
        (0.0, LS_GUARD),
        (0.2, two((0.16, 0.16, 1.44), (-0.1, 0.4, -0.9), (1.0, 0.0, 0.0), yaw=24, twist=34, drop=0.06, **flip,
                  **LEFT_FWD), "inout"),
        (0.45, two((0.18, 0.0, 1.7), (-0.05, 0.7, -0.7), (1.0, 0.0, 0.0), yaw=34, twist=48, drop=0.02, lean=-6,
                   **flip, **LEFT_FWD), "out"),
        (0.58, two((0.06, 0.5, 1.32), (0.0, -0.85, 0.5), (1.0, 0.0, 0.0), yaw=-2, twist=-10, drop=0.24, lean=20,
                   move=(0.0, 0.55), **flip, **LUNGE_R), "in"),
        (0.72, two((0.02, 0.5, 1.06), (0.0, -0.5, 0.85), (1.0, 0.0, 0.0), yaw=-4, twist=-12, drop=0.28, lean=24,
                   move=(0.0, 0.6), **flip, **LUNGE_R), "out"),
        (1.0, two((0.16, 0.24, 1.2), (-0.1, 0.4, -0.9), (1.0, 0.0, 0.0), yaw=12, twist=10, drop=0.12, lean=8,
                  move=(0.0, 0.6), **flip, **LEFT_FWD), "inout"),
        (1.3, pose(LS_GUARD, move=(0.0, 0.6), slide_r=0.0), "inout"),
    ]), {"hits": [(0.5, 0.64)], "weapon": "blade:1.25"}))
    return moves


# --- the Glitch Blade (one hand) ----------------------------------------------------------------------------------------

def gb(hand, blade, edge, left=(-0.22, 0.26, 1.18), **values):
    """The blade in the right hand; the left hand held up in front of the chest (or where asked)."""
    return pose({"hand_r": hand, "blade_r": blade, "edge_r": edge, "hand_l": left}, values)


GB_GUARD = gb((0.28, 0.32, 1.05), (0.0, 1.0, 0.25), (0.0, 0.25, -1.0), yaw=12, twist=10, drop=0.05, **RIGHT_FWD)
GB_HIGH = gb((0.4, 0.05, 1.55), (0.35, -0.3, 0.9), (0.0, 0.9, 0.3), left=(-0.28, 0.32, 1.1), yaw=18, twist=35,
             drop=0.04, **RIGHT_FWD)
GB_LOW_LEFT = gb((-0.15, 0.4, 1.0), (-0.6, 0.5, -0.6), (-0.4, -0.3, -0.85), left=(-0.38, 0.1, 1.05), yaw=-12,
                 twist=-30, drop=0.12, lean=8, **RIGHT_FWD)


def glitch_moves():
    moves = []
    # 1. A cut across from the right whose middle is skipped: the blade is back, then it is through
    moves.append((rig.Move("glitch_auto1", 0.65, [
        (0.0, GB_GUARD),
        (0.1, gb((0.45, 0.05, 1.3), (0.8, -0.5, 0.2), (0.5, 0.8, 0.0), left=(-0.25, 0.3, 1.15), yaw=20, twist=40,
                 drop=0.06, **RIGHT_FWD), "out"),
        (0.1333, gb((0.25, 0.45, 1.25), (0.4, 0.9, 0.05), (-0.9, 0.4, 0.0), left=(-0.3, 0.2, 1.1), yaw=4, twist=6,
                    drop=0.08, lean=4, **RIGHT_FWD), "step"),
        (0.1667, gb((-0.2, 0.4, 1.15), (-0.85, 0.45, -0.1), (-0.45, -0.85, 0.0), left=(-0.4, 0.05, 1.05), yaw=-15,
                    twist=-40, drop=0.1, lean=6, **RIGHT_FWD), "step"),
        (0.24, gb((-0.3, 0.3, 1.1), (-0.9, 0.0, -0.3), (0.0, -0.95, -0.2), left=(-0.4, 0.0, 1.05), yaw=-18,
                  twist=-46, drop=0.1, lean=6, **RIGHT_FWD), "out"),
        (0.65, pose(GB_GUARD), "inout"),
    ]), {"hits": [(0.1, 0.22)], "weapon": "blade:1.0"}))
    # 2. A rising back-hand cut in three jerks, each a little too far, as frames dropped from a film
    moves.append((rig.Move("glitch_auto2", 0.65, [
        (0.0, GB_GUARD),
        (0.08, gb((-0.25, 0.2, 0.95), (-0.75, -0.2, -0.6), (0.5, 0.6, 0.6), left=(-0.38, 0.1, 1.05), yaw=-16,
                  twist=-45, drop=0.12, lean=6, **RIGHT_FWD), "out"),
        (0.1167, gb((0.0, 0.45, 1.1), (-0.2, 0.9, -0.3), (0.9, 0.1, 0.4), left=(-0.32, 0.18, 1.1), yaw=-4,
                    twist=-10, drop=0.1, lean=6, **RIGHT_FWD), "step"),
        (0.15, gb((0.3, 0.45, 1.36), (0.7, 0.6, 0.3), (0.3, -0.6, 0.75), left=(-0.26, 0.28, 1.15), yaw=10, twist=22,
                  drop=0.08, lean=4, **RIGHT_FWD), "step"),
        (0.1833, gb((0.36, 0.3, 1.5), (0.75, 0.2, 0.65), (-0.3, -0.8, 0.5), left=(-0.24, 0.32, 1.18), yaw=14,
                    twist=36, drop=0.06, **RIGHT_FWD), "step"),
        (0.3, gb((0.36, 0.24, 1.46), (0.72, 0.1, 0.68), (-0.3, -0.85, 0.4), left=(-0.24, 0.3, 1.16), yaw=14,
                 twist=34, drop=0.06, **RIGHT_FWD), "out"),
        (0.65, pose(GB_GUARD), "inout"),
    ]), {"hits": [(0.09, 0.22)], "weapon": "blade:1.0"}))
    # 3. Blink: crouched with the point drawn back, gone, then a thrust a block and a half further on
    moves.append((rig.Move("glitch_auto3", 0.8, [
        (0.0, GB_GUARD),
        (0.12, gb((0.3, -0.08, 1.05), (0.05, 1.0, 0.05), (0.0, 0.05, -1.0), left=(-0.2, 0.32, 1.1), yaw=22,
                  twist=26, drop=0.16, lean=10, **RIGHT_FWD), "out"),
        (0.1667, gb((0.15, 0.62, 1.25), (-0.02, 1.0, 0.02), (0.0, 0.0, -1.0), left=(-0.34, -0.1, 1.0), yaw=4,
                    twist=-10, drop=0.14, lean=16, move=(0.0, 1.6), **LUNGE_R), "step"),
        (0.3, gb((0.15, 0.64, 1.24), (-0.02, 1.0, 0.0), (0.0, 0.0, -1.0), left=(-0.34, -0.12, 1.0), yaw=4,
                 twist=-10, drop=0.15, lean=17, move=(0.0, 1.62), **LUNGE_R), "out"),
        (0.8, pose(GB_GUARD, move=(0.0, 1.62)), "inout"),
    ]), {"hits": [(0.16, 0.28)], "weapon": "blade:1.0"}))
    # 4. Rewind: a cut, then the body snaps back to before it, freezes, and cuts again
    cut_end = gb((-0.15, 0.42, 1.0), (-0.6, 0.5, -0.6), (-0.4, -0.3, -0.85), left=(-0.38, 0.1, 1.05), yaw=-12,
                 twist=-30, drop=0.12, lean=8, **RIGHT_FWD)
    moves.append((rig.Move("glitch_auto4", 1.0, [
        (0.0, GB_GUARD),
        (0.08, GB_HIGH, "out"),
        (0.18, cut_end, "in"),
        (0.27, pose(cut_end, hand_r=(-0.2, 0.36, 0.96)), "out"),
        (0.3, GB_HIGH, "step"),
        (0.36, GB_HIGH),
        (0.42, cut_end, "in"),
        (0.55, pose(cut_end, hand_r=(-0.24, 0.3, 0.92), twist=-38), "out"),
        (1.0, pose(GB_GUARD), "inout"),
    ]), {"hits": [(0.1, 0.2), (0.36, 0.45)], "weapon": "blade:1.0"}))
    # Dash: the blade held back low, the body leaning in; then it is three blocks on, the cut already through
    moves.append((rig.Move("glitch_dash", 0.85, [
        (0.0, gb((0.35, 0.0, 1.0), (0.6, -0.7, -0.2), (0.6, 0.6, 0.4), left=(-0.3, 0.3, 1.1), yaw=20, twist=30,
                 lean=18, drop=0.15, **RIGHT_FWD)),
        (0.1, gb((0.38, -0.08, 0.98), (0.65, -0.72, -0.2), (0.6, 0.6, 0.4), left=(-0.3, 0.32, 1.1), yaw=22,
                 twist=34, lean=20, drop=0.18, **RIGHT_FWD), "out"),
        (0.1333, gb((-0.25, 0.35, 1.1), (-0.9, 0.3, -0.1), (-0.3, -0.92, 0.0), left=(-0.42, -0.05, 1.0), yaw=-20,
                    twist=-45, lean=10, drop=0.14, move=(0.0, 2.8), **LEFT_FWD), "step"),
        (0.26, gb((-0.3, 0.28, 1.06), (-0.92, 0.1, -0.2), (-0.1, -0.95, -0.1), left=(-0.42, -0.06, 1.0), yaw=-22,
                  twist=-48, lean=10, drop=0.15, move=(0.0, 2.85), **LEFT_FWD), "out"),
        (0.85, pose(GB_GUARD, move=(0.0, 2.85)), "inout"),
    ]), {"hits": [(0.13, 0.25)], "weapon": "blade:1.0"}))
    # In the air: the blade over the head, a frame skipped, the blade down in front
    moves.append((rig.Move("glitch_air", 0.6, [
        (0.0, gb((0.2, 0.0, 1.75), (0.1, -0.4, 0.9), (0.0, 0.9, 0.4), left=(-0.3, 0.2, 1.3), lean=-4,
                 foot_l=(-0.15, 0.05, 0.25), foot_r=(0.15, -0.1, 0.35))),
        (0.08, gb((0.22, -0.04, 1.8), (0.1, -0.5, 0.86), (0.0, 0.86, 0.5), left=(-0.3, 0.2, 1.3), lean=-6,
                  foot_l=(-0.15, 0.05, 0.25), foot_r=(0.15, -0.1, 0.35)), "out"),
        (0.1167, gb((0.05, 0.55, 1.0), (0.0, 0.6, -0.8), (0.0, 0.3, -0.95), left=(-0.32, 0.0, 1.05), lean=20,
                    drop=0.06, foot_l=(-0.15, 0.1, 0.15), foot_r=(0.15, -0.05, 0.22)), "step"),
        (0.3, gb((0.02, 0.42, 0.92), (0.0, 0.25, -0.97), (0.0, -0.97, -0.25), left=(-0.32, -0.02, 1.02), lean=22,
                 drop=0.14, **RIGHT_FWD), "out"),
        (0.6, pose(GB_GUARD), "inout"),
    ]), {"hits": [(0.08, 0.24)], "weapon": "blade:1.0"}))
    # Desync: three blinks, ahead to the right, ahead to the left, straight on, a cut at each
    right_cut = gb((-0.2, 0.4, 1.15), (-0.85, 0.45, -0.1), (-0.45, -0.85, 0.0), left=(-0.4, 0.05, 1.05), yaw=-15,
                   twist=-40, drop=0.1, lean=6, **RIGHT_FWD)
    left_cut = gb((0.36, 0.3, 1.5), (0.75, 0.2, 0.65), (-0.3, -0.8, 0.5), left=(-0.24, 0.32, 1.18), yaw=14,
                  twist=36, drop=0.06, **LEFT_FWD)
    down_cut = gb((0.02, 0.5, 0.95), (0.0, 0.35, -0.94), (0.0, -0.94, -0.35), left=(-0.32, -0.05, 1.0), lean=18,
                  drop=0.2, **LUNGE_R)
    moves.append((rig.Move("glitch_desync", 1.4, [
        (0.0, GB_GUARD),
        (0.1, pose(GB_GUARD, drop=0.16, lean=12, twist=20), "out"),
        (0.1333, pose(right_cut, move=(0.9, 1.2)), "step"),
        (0.36, pose(right_cut, move=(0.9, 1.2), drop=0.14), "out"),
        (0.4333, pose(left_cut, move=(-0.9, 2.4)), "step"),
        (0.66, pose(left_cut, move=(-0.9, 2.4), hand_r=(0.3, 0.06, 1.6), blade_r=(0.3, -0.3, 0.9),
                    edge_r=(0.0, 0.95, 0.3)), "out"),
        (0.7333, pose(down_cut, move=(0.0, 3.4)), "step"),
        (0.92, pose(down_cut, move=(0.0, 3.45), drop=0.24, lean=22), "out"),
        (1.4, pose(GB_GUARD, move=(0.0, 3.45)), "inout"),
    ]), {"hits": [(0.13, 0.27), (0.43, 0.57), (0.73, 0.88)], "weapon": "blade:1.0", "columns": 14}))
    return moves


# --- the Ring Chakrams (a ring in each hand) ----------------------------------------------------------------------------

def rings(right, left, **values):
    """((hand, blade, edge), (hand, blade, edge)) for the right and the left ring."""
    out = {}
    if right is not None:
        out.update({"hand_r": right[0], "blade_r": right[1], "edge_r": right[2]})
    if left is not None:
        out.update({"hand_l": left[0], "blade_l": left[1], "edge_l": left[2]})
    out.update(values)
    return out


CK_R = ((0.3, 0.26, 1.02), (0.15, 0.55, 0.82), (0.0, 0.85, -0.5))
CK_L = ((-0.3, 0.26, 1.02), (-0.15, 0.55, 0.82), (0.0, 0.85, -0.5))
CK_GUARD = rings(CK_R, CK_L, drop=0.1, **WIDE)


def chakram_moves():
    moves = []
    # 1. Unfurl: the right ring from the left shoulder out to the right, back-handed
    moves.append((rig.Move("chakram_auto1", 0.6, [
        (0.0, CK_GUARD),
        (0.1, rings(((-0.12, 0.24, 1.36), (-0.75, 0.3, 0.6), (0.6, 0.5, 0.6)), ((-0.36, 0.1, 1.05), (-0.3, 0.4, 0.86),
                    (0.0, 0.9, -0.4)), yaw=-20, twist=-34, drop=0.12, **LEFT_FWD), "out"),
        (0.2, rings(((0.46, 0.4, 1.22), (0.92, 0.3, -0.1), (0.3, -0.95, 0.0)), ((-0.32, 0.05, 1.05),
                    (-0.4, 0.3, 0.86), (0.0, 0.9, -0.4)), yaw=16, twist=30, drop=0.14, lean=4, move=(0.0, 0.25),
                    **LEFT_FWD), "in"),
        (0.3, rings(((0.48, 0.2, 1.18), (0.85, -0.3, -0.2), (-0.3, -0.9, 0.1)), ((-0.3, 0.05, 1.05),
                    (-0.4, 0.3, 0.86), (0.0, 0.9, -0.4)), yaw=20, twist=36, drop=0.14, lean=4, move=(0.0, 0.28),
                    **LEFT_FWD), "out"),
        (0.6, pose(CK_GUARD, move=(0.0, 0.28)), "inout"),
    ]), {"hits": [(0.1, 0.24)], "weapon": "ring:0.22", "left": "ring:0.22"}))
    # 2. Answer: the left ring from the right shoulder out to the left
    moves.append((rig.Move("chakram_auto2", 0.6, [
        (0.0, CK_GUARD),
        (0.1, rings(((0.36, 0.1, 1.05), (0.3, 0.4, 0.86), (0.0, 0.9, -0.4)), ((0.12, 0.24, 1.36), (0.75, 0.3, 0.6),
                    (-0.6, 0.5, 0.6)), yaw=20, twist=34, drop=0.12, **RIGHT_FWD), "out"),
        (0.2, rings(((0.32, 0.05, 1.05), (0.4, 0.3, 0.86), (0.0, 0.9, -0.4)), ((-0.46, 0.4, 1.22),
                    (-0.92, 0.3, -0.1), (-0.3, -0.95, 0.0)), yaw=-16, twist=-30, drop=0.14, lean=4,
                    move=(0.0, 0.25), **RIGHT_FWD), "in"),
        (0.3, rings(((0.3, 0.05, 1.05), (0.4, 0.3, 0.86), (0.0, 0.9, -0.4)), ((-0.48, 0.2, 1.18), (-0.85, -0.3, -0.2),
                    (0.3, -0.9, 0.1)), yaw=-20, twist=-36, drop=0.14, lean=4, move=(0.0, 0.28), **RIGHT_FWD), "out"),
        (0.6, pose(CK_GUARD, move=(0.0, 0.28)), "inout"),
    ]), {"hits": [(0.1, 0.24)], "weapon": "ring:0.22", "left": "ring:0.22",
         "trails": [(0.1, 0.24, "Tool_L", "off_hand")]}))
    # 3. Scissor: both arms flung wide and high, then crossed down in front
    moves.append((rig.Move("chakram_auto3", 0.7, [
        (0.0, CK_GUARD),
        (0.14, rings(((0.52, 0.05, 1.52), (0.6, 0.2, 0.78), (-0.5, 0.6, -0.3)), ((-0.52, 0.05, 1.52),
                     (-0.6, 0.2, 0.78), (0.5, 0.6, -0.3)), drop=0.04, lean=-8, **WIDE), "out"),
        (0.22, rings(((0.1, 0.5, 1.2), (-0.4, 0.8, -0.3), (-0.6, -0.1, -0.8)), ((-0.1, 0.5, 1.22),
                     (0.4, 0.8, -0.3), (0.6, -0.1, -0.8)), drop=0.16, lean=12, move=(0.0, 0.3), **LEFT_FWD), "in"),
        (0.3, rings(((-0.2, 0.42, 0.98), (-0.75, 0.3, -0.6), (-0.4, -0.3, -0.85)), ((0.2, 0.42, 1.02),
                    (0.75, 0.3, -0.6), (0.4, -0.3, -0.85)), drop=0.2, lean=16, move=(0.0, 0.36), **LEFT_FWD), "out"),
        (0.7, pose(CK_GUARD, move=(0.0, 0.36)), "inout"),
    ]), {"hits": [(0.15, 0.3)], "weapon": "ring:0.22", "left": "ring:0.22",
         "trails": [(0.15, 0.3, "Tool_R", "main_hand"), (0.15, 0.3, "Tool_L", "off_hand")]}))
    # 4. Gyre: a full turn on the spot, both arms out, the rings cutting round
    arms_out = {"space_r": "chest", "space_l": "chest", "hand_r": (0.62, 0.12, 0.12), "blade_r": (0.85, 0.3, 0.3),
                "edge_r": (0.3, -0.95, 0.0), "hand_l": (-0.62, 0.12, 0.12), "blade_l": (-0.85, 0.3, 0.3),
                "edge_l": (-0.3, 0.95, 0.0)}
    spin = []
    for i, (t, yaw) in enumerate([(0.0, 0), (0.12, -20), (0.24, 110), (0.36, 230), (0.48, 345), (0.8, 360)]):
        p = pose(arms_out, WIDE, yaw=yaw, feet_yaw=yaw * 0.9, look=(yaw, 0.0), drop=0.16, lean=6,
                 move=(0.0, 0.5 * min(1.0, t / 0.48)))
        spin.append((t, p, "out" if i == 1 else ("linear" if i < 5 else "inout")))
    spin[0] = (0.0, pose(CK_GUARD, space_r="chest", space_l="chest", hand_r=(0.3, 0.26, -0.1),
                         blade_r=(0.15, 0.55, 0.82), edge_r=(0.0, 0.85, -0.5), hand_l=(-0.3, 0.26, -0.1),
                         blade_l=(-0.15, 0.55, 0.82), edge_l=(0.0, 0.85, -0.5)))
    spin[-1] = (0.8, pose(spin[-1][1], hand_r=(0.3, 0.26, -0.1), blade_r=(0.15, 0.55, 0.82),
                          edge_r=(0.0, 0.85, -0.5), hand_l=(-0.3, 0.26, -0.1), blade_l=(-0.15, 0.55, 0.82),
                          edge_l=(0.0, 0.85, -0.5), drop=0.1, lean=0), "inout")
    moves.append((rig.Move("chakram_auto4", 0.8, spin), {"hits": [(0.14, 0.3), (0.3, 0.48)], "weapon": "ring:0.22",
                                                          "left": "ring:0.22",
                                                          "trails": [(0.14, 0.48, "Tool_R", "main_hand"),
                                                                     (0.14, 0.48, "Tool_L", "off_hand")]}))
    # 5. Ring Cast: both rings drawn back to the hips, then thrust out together; a ring of light flies
    moves.append((rig.Move("chakram_auto5", 0.8, [
        (0.0, CK_GUARD),
        (0.16, rings(((0.32, -0.12, 1.0), (0.1, 0.3, 0.95), (0.0, 0.95, -0.3)), ((-0.32, -0.12, 1.0),
                     (-0.1, 0.3, 0.95), (0.0, 0.95, -0.3)), drop=0.16, lean=-4, **LEFT_FWD), "out"),
        (0.28, rings(((0.14, 0.6, 1.3), (0.2, 0.2, 0.96), (0.0, 0.98, -0.2)), ((-0.14, 0.6, 1.3), (-0.2, 0.2, 0.96),
                     (0.0, 0.98, -0.2)), drop=0.14, lean=14, move=(0.0, 0.35), **RIGHT_FWD), "in"),
        (0.42, rings(((0.14, 0.62, 1.3), (0.2, 0.2, 0.96), (0.0, 0.98, -0.2)), ((-0.14, 0.62, 1.3),
                     (-0.2, 0.2, 0.96), (0.0, 0.98, -0.2)), drop=0.15, lean=15, move=(0.0, 0.38), **RIGHT_FWD),
         "out"),
        (0.8, pose(CK_GUARD, move=(0.0, 0.38)), "inout"),
    ]), {"hits": [(0.24, 0.36)], "weapon": "ring:0.22", "left": "ring:0.22",
         "trails": [(0.24, 0.36, "Tool_R", "main_hand"), (0.24, 0.36, "Tool_L", "off_hand")]}))
    # Single ring, second blow: a fore-hand cut back across from the right
    moves.append((rig.Move("chakram_solo2", 0.6, [
        (0.0, CK_GUARD),
        (0.1, rings(((0.48, 0.12, 1.3), (0.85, -0.3, 0.4), (-0.4, 0.9, 0.0)), None, yaw=18, twist=34, drop=0.12,
                    **RIGHT_FWD), "out"),
        (0.2, rings(((-0.1, 0.45, 1.2), (-0.7, 0.7, -0.1), (-0.7, -0.7, 0.0)), None, yaw=-14, twist=-26, drop=0.14,
                    lean=6, move=(0.0, 0.25), **RIGHT_FWD), "in"),
        (0.3, rings(((-0.2, 0.3, 1.15), (-0.9, 0.1, -0.3), (0.1, -0.95, 0.0)), None, yaw=-18, twist=-34,
                    drop=0.14, lean=6, move=(0.0, 0.28), **RIGHT_FWD), "out"),
        (0.6, pose(CK_GUARD, move=(0.0, 0.28)), "inout"),
    ]), {"hits": [(0.1, 0.24)], "weapon": "ring:0.22", "left": "ring:0.22"}))
    # Dash: dropped low, a turn while sliding on, the rings out low
    low_out = {"space_r": "chest", "space_l": "chest", "hand_r": (0.6, 0.15, 0.0), "blade_r": (0.85, 0.35, 0.1),
               "edge_r": (0.35, -0.9, 0.0), "hand_l": (-0.6, 0.15, 0.0), "blade_l": (-0.85, 0.35, 0.1),
               "edge_l": (-0.35, 0.9, 0.0)}
    slide = [(0.0, pose(CK_GUARD, space_r="chest", space_l="chest", hand_r=(0.3, 0.26, -0.1),
                        blade_r=(0.15, 0.55, 0.82), edge_r=(0.0, 0.85, -0.5), hand_l=(-0.3, 0.26, -0.1),
                        blade_l=(-0.15, 0.55, 0.82), edge_l=(0.0, 0.85, -0.5), lean=12))]
    for t, yaw, d in [(0.12, 10, 0.4), (0.26, 130, 1.1), (0.4, 250, 1.7), (0.52, 360, 2.1)]:
        slide.append((t, pose(low_out, WIDE, yaw=yaw, feet_yaw=yaw * 0.9, look=(yaw, 0.0), drop=0.34, lean=18,
                              move=(0.0, d)), "linear"))
    slide.append((0.9, pose(CK_GUARD, move=(0.0, 2.2), space_r="chest", space_l="chest", hand_r=(0.3, 0.26, -0.1),
                            blade_r=(0.15, 0.55, 0.82), edge_r=(0.0, 0.85, -0.5), hand_l=(-0.3, 0.26, -0.1),
                            blade_l=(-0.15, 0.55, 0.82), edge_l=(0.0, 0.85, -0.5), yaw=360, feet_yaw=360,
                            look=(360, 0.0)), "inout"))
    moves.append((rig.Move("chakram_dash", 0.9, slide), {"hits": [(0.12, 0.32), (0.32, 0.52)],
                                                          "weapon": "ring:0.22", "left": "ring:0.22",
                                                          "trails": [(0.12, 0.52, "Tool_R", "main_hand"),
                                                                     (0.12, 0.52, "Tool_L", "off_hand")]}))
    # In the air: a forward somersault, the rings held out, cutting down the front
    tuck = {"feet_space": "hips", "foot_r": (0.14, 0.22, -0.42), "foot_l": (-0.14, 0.18, -0.46), "toe_r": 0.0,
            "toe_l": 0.0}
    flip = [(0.0, pose(arms_out, tuck, lean=0, drop=-0.05))]
    for t, lean in [(0.12, 70), (0.24, 170), (0.36, 270), (0.48, 360)]:
        flip.append((t, pose(arms_out, tuck, lean=lean, drop=-0.1, look=(0.0, 0.0)), "linear"))
    landed = {"feet_space": "hips", "foot_r": (0.18, -0.12, -0.6), "foot_l": (-0.16, 0.2, -0.6), "toe_r": 25.0,
              "toe_l": -8.0}
    flip.append((0.75, pose(arms_out, landed, lean=360, drop=0.14), "inout"))
    moves.append((rig.Move("chakram_air", 0.75, flip), {"hits": [(0.1, 0.42)], "weapon": "ring:0.22",
                                                         "left": "ring:0.22",
                                                         "trails": [(0.1, 0.42, "Tool_R", "main_hand"),
                                                                    (0.1, 0.42, "Tool_L", "off_hand")]}))
    # Orbit: three whirling turns, then both rings thrust out (two rings of light fly)
    orbit = [(0.0, pose(CK_GUARD, space_r="chest", space_l="chest", hand_r=(0.3, 0.26, -0.1),
                        blade_r=(0.15, 0.55, 0.82), edge_r=(0.0, 0.85, -0.5), hand_l=(-0.3, 0.26, -0.1),
                        blade_l=(-0.15, 0.55, 0.82), edge_l=(0.0, 0.85, -0.5)))]
    steps = [(0.1, -15), (0.2, 90)]
    for k in range(1, 10):
        steps.append((0.2 + k * 0.08, 90 + k * 110))
    for i, (t, yaw) in enumerate(steps):
        orbit.append((t, pose(arms_out, WIDE, yaw=yaw, feet_yaw=yaw * 0.9, look=(yaw, 0.0), drop=0.12 + 0.04 * (i % 2),
                              lean=4, move=(0.0, 0.08 * i)), "out" if i == 0 else "linear"))
    end_yaw = steps[-1][1]
    final = 1080 if end_yaw < 1080 else end_yaw
    orbit.append((1.06, pose(arms_out, WIDE, yaw=final, feet_yaw=final, look=(final, 0.0), drop=0.14, lean=6,
                             move=(0.0, 1.0)), "out"))
    thrust = rings(((0.1, 0.6, 0.2), (0.15, 0.2, 0.97), (0.0, 0.98, -0.2)),
                   ((-0.1, 0.6, 0.2), (-0.15, 0.2, 0.97), (0.0, 0.98, -0.2)))
    orbit.append((1.18, pose(thrust, RIGHT_FWD, yaw=final, feet_yaw=final, look=(final, 0.0), drop=0.14, lean=14,
                             move=(0.0, 1.2)), "in"))
    guard_chest = rings(((0.3, 0.26, -0.1), (0.15, 0.55, 0.82), (0.0, 0.85, -0.5)),
                        ((-0.3, 0.26, -0.1), (-0.15, 0.55, 0.82), (0.0, 0.85, -0.5)))
    moves.append((rig.Move("chakram_orbit", 1.6, orbit + [
        (1.6, pose(guard_chest, WIDE, yaw=final, feet_yaw=final, look=(final, 0.0), drop=0.1,
                   move=(0.0, 1.22)), "inout")]),
        {"hits": [(0.2, 0.5), (0.5, 0.8), (0.8, 1.06)], "weapon": "ring:0.22", "left": "ring:0.22", "columns": 14,
         "trails": [(0.2, 1.06, "Tool_R", "main_hand"), (0.2, 1.06, "Tool_L", "off_hand")]}))
    return moves


# --- holding still (looping) --------------------------------------------------------------------------------------------

def idle_moves():
    """Each weapon held at rest, breathing: loops (the last key is the first)."""
    moves = []
    breath = lambda base, **d: [(0.0, base), (1.2, pose(base, **d), "inout"), (2.4, base, "inout")]
    moves.append((rig.Move("longsword_idle", 2.4, breath(
        pose(LS_GUARD, drop=0.05), drop=0.08, hand_r=(0.16, 0.25, 1.0), twist=20)), {"weapon": "blade:1.25"}))
    glitch_rest = gb((0.3, 0.3, 1.0), (0.05, 1.0, -0.1), (0.0, 0.1, -1.0), left=(-0.3, 0.1, 1.0), yaw=10, twist=8,
                     drop=0.05, **RIGHT_FWD)
    twitch = pose(glitch_rest, hand_r=(0.33, 0.34, 1.06), blade_r=(0.3, 0.95, 0.0), twist=14)
    moves.append((rig.Move("glitch_idle", 2.4, [
        (0.0, glitch_rest),
        (1.0, pose(glitch_rest, drop=0.07), "inout"),
        (1.0333, twitch, "step"),
        (1.1, twitch),
        (1.1333, pose(glitch_rest, drop=0.07), "step"),
        (2.4, glitch_rest, "inout"),
    ]), {"weapon": "blade:1.0"}))
    ring_rest = rings(((0.36, 0.12, 0.98), (0.2, 0.4, 0.9), (0.0, 0.9, -0.4)),
                      ((-0.36, 0.12, 0.98), (-0.2, 0.4, 0.9), (0.0, 0.9, -0.4)), drop=0.06, **WIDE)
    moves.append((rig.Move("chakram_idle", 2.4, breath(ring_rest, drop=0.09,
                                                       hand_r=(0.37, 0.14, 0.96), hand_l=(-0.37, 0.14, 0.96))),
                  {"weapon": "ring:0.22", "left": "ring:0.22"}))
    return moves


ALL = {"longsword": longsword_moves, "glitch": glitch_moves, "chakram": chakram_moves, "idle": idle_moves}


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
        if trails:
            with open(os.path.join(OUT, "data", move.name + ".json"), "w", encoding="utf-8") as f:
                json.dump({"trail_effects": [{"start_time": round(a - 0.03, 3), "end_time": round(b + 0.02, 3),
                                              "joint": j, "item_skin_hand": h} for a, b, j, h in trails]}, f, indent=2)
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
