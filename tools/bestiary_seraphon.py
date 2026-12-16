#!/usr/bin/env python3
"""The Séraphon: tall and slender, blue-skinned, long white hair falling down its back, two horns sweeping back from its
brow ringed with gold, pointed ears, eyes burning yellow, a gold collar round its throat and gold crescents at its ears,
dark violet cloth, and a long spear. Slow, thoughtful in a fight (it keeps its spear's length between itself and its
prey, steps back when crowded, strikes from afar), not very strong. Original design (inspired by the user's
reference, copied from nothing).

    python3 tools/bestiary_seraphon.py [--preview DIR]
"""
import argparse

import bestiary_kit as kit
from bestiary_kit import P, merge, cube, Clip, loop_clip, move_clips

NAME, CLS = "seraphon", "Seraphon"
pal = kit.Palette()
SKIN = kit.make_ramp((66, 100, 180), 6, .55, .38, (16, 18, 58))
HAIR = kit.make_ramp((220, 224, 246), 6, .6, .22, (64, 66, 128))
CLOTH = kit.make_ramp((88, 44, 132), 6, .55, .4, (16, 8, 36))
GOLD = kit.ramp((96, 52, 12), (156, 98, 24), (210, 150, 42), (240, 192, 74), (255, 226, 132), (255, 248, 206))
HORN = kit.make_ramp((54, 58, 108), 6, .55, .38, (8, 8, 26))
STEEL = kit.make_ramp((170, 178, 198), 6, .5, .4, (30, 34, 60))
WOOD = kit.make_ramp((92, 62, 44), 6, .5, .35, (24, 14, 14))
RIBBON = kit.make_ramp((170, 40, 66), 6, .55, .35, (40, 6, 26))
WRAP = kit.make_ramp((70, 60, 92), 6, .5, .3, (14, 10, 26))
EYE = pal.burn((255, 214, 80))
EYE_CORE = pal.burn((255, 250, 204))
GEM = pal.burn((110, 224, 255))

skin = kit.p_skin(SKIN, 2.4)
hair = kit.p_hair(HAIR, 3, 1, 0)
hair_frayed = kit.p_hair(HAIR, 3, 2, 3)
robe = kit.p_cloth(CLOTH, 3, 4, 1.0, 0, 3)
robe_frayed = kit.p_cloth(CLOTH, 3, 4, 1.0, 3, 4)
robe_dark = kit.p_cloth(CLOTH, 2, 3, 1.0, 0, 5)
gold = kit.p_gold(GOLD, 2.3, 6)
horn = kit.p_plain(HORN, 2.2, .35)
steel = kit.p_plate(STEEL, 3)
wood = kit.p_wood(WOOD, 3, 7, 2)
ribbon = kit.p_cloth(RIBBON, 3, 2, .8, 2, 8)
wrap = kit.p_strap(WRAP, 3)
gem = kit.flat(GEM)


def chest_lines(face, x, y, z):
    """The chest's muscles: the pectorals' under-line, the sternum, the belly's ridges."""
    if face != "front":
        return 0
    if y == -9 and x not in (-1, 0):
        return -1.4
    if x in (-1, 0) and -12 <= y <= -2 and x == 0:
        return -1.0
    if y in (-6, -4) and x in (-2, -1, 1, 2):
        return -.9
    if y == -11 and x in (-3, 2):
        return .8
    return 0


chest = kit.p_skin(SKIN, 2.4, 0, chest_lines)
face = kit.p_map(SKIN, [
    "HHHHHHHH",
    "HH3HHH3H",
    "20022002",
    "2EW22WE2",
    "21233212",
    "22233222",
    "22200222",
    "11222211",
], {"H": HAIR[4], "E": EYE, "W": EYE_CORE}, skin)

SKELETON = {
    "root": dict(parent=None, pivot=(0, 0, 0), rot=(0, 0, 0)),
    "hips": dict(parent="root", pivot=(0, 9, 0), rot=(0, 0, 0)),
    "tabard_front": dict(parent="hips", pivot=(0, 1, -2.6), rot=(-.04, 0, 0)),
    "tabard_back": dict(parent="hips", pivot=(0, 1, 2.6), rot=(.06, 0, 0)),
    "torso": dict(parent="hips", pivot=(0, 0, 0), rot=(.03, 0, 0)),
    "cape": dict(parent="torso", pivot=(0, -12.6, 2.6), rot=(.1, 0, 0)),
    "head": dict(parent="torso", pivot=(0, -14.4, -.3), rot=(-.03, 0, 0)),
    "hair": dict(parent="head", pivot=(0, -7.2, 4.5), rot=(.12, 0, 0)),
    "left_ear": dict(parent="head", pivot=(4, -4.4, .2), rot=(.25, -.45, -.35)),
    "right_ear": dict(parent="head", pivot=(-4, -4.4, .2), rot=(.25, .45, .35)),
    "left_earring": dict(parent="head", pivot=(4.5, -3, .4), rot=(0, 0, 0)),
    "right_earring": dict(parent="head", pivot=(-4.5, -3, .4), rot=(0, 0, 0)),
    "left_horn": dict(parent="head", pivot=(2.7, -8.2, -2.4), rot=(-.3, 0, .52)),
    "left_horn2": dict(parent="left_horn", pivot=(0, -3, 0), rot=(-.45, 0, .05)),
    "left_horn3": dict(parent="left_horn2", pivot=(0, -3, 0), rot=(-.55, 0, 0)),
    "left_horn4": dict(parent="left_horn3", pivot=(0, -3, 0), rot=(-.6, 0, 0)),
    "right_horn": dict(parent="head", pivot=(-2.7, -8.2, -2.4), rot=(-.3, 0, -.52)),
    "right_horn2": dict(parent="right_horn", pivot=(0, -3, 0), rot=(-.45, 0, -.05)),
    "right_horn3": dict(parent="right_horn2", pivot=(0, -3, 0), rot=(-.55, 0, 0)),
    "right_horn4": dict(parent="right_horn3", pivot=(0, -3, 0), rot=(-.6, 0, 0)),
    "left_arm": dict(parent="torso", pivot=(5.6, -11.8, 0), rot=(-.1, 0, -.08)),
    "left_forearm": dict(parent="left_arm", pivot=(0, 6, 0), rot=(-.3, 0, 0)),
    "right_arm": dict(parent="torso", pivot=(-5.6, -11.8, 0), rot=(-.4, 0, .08)),
    "right_forearm": dict(parent="right_arm", pivot=(0, 6, 0), rot=(-.6, 0, 0)),
    "spear": dict(parent="right_forearm", pivot=(0, 6, -.5), rot=(-.5, 0, 0)),
    "left_leg": dict(parent="hips", pivot=(2.3, 0, 0), rot=(0, 0, -.03)),
    "left_shin": dict(parent="left_leg", pivot=(0, 7.5, 0), rot=(0, 0, .03)),
    "right_leg": dict(parent="hips", pivot=(-2.3, 0, 0), rot=(0, 0, .03)),
    "right_shin": dict(parent="right_leg", pivot=(0, 7.5, 0), rot=(0, 0, -.03)),
}

# The arm: bare blue skin, a mantle of two cloth lames over the shoulder edged in gold, an armband
_ARM = [cube((-1.5, -1, -1.5), (3, 7, 3), skin, "arm"),
        cube((-2.6, -2.6, -2.6), (5, 2, 5), robe, "mantle1"),
        cube((-2.2, -1, -2.8), (6, 2, 5), robe_dark, "mantle2", .05),
        cube((-2.2, .7, -2.8), (6, 1, 5), gold, "mantle_rim", .1),
        cube((-1.5, 3.2, -1.5), (3, 1, 3), gold, "armband", .22)]
_FORE = [cube((-1.5, 0, -1.5), (3, 6, 3), skin, "fore"),
         cube((-1.5, 1.2, -1.5), (3, 1, 3), gold, "bracer1", .3),
         cube((-1.5, 2.4, -1.5), (3, 2, 3), gold, "bracer2", .2),
         cube((-1.5, 5.4, -1.5), (3, 2, 3), skin, "hand", .06)]
_LEG = [cube((-2, 0, -2), (4, 8, 4), robe, "thigh"),
        cube((-2.2, 6.6, -2.6), (4, 2, 1), gold, "knee")]
_SHIN = [cube((-1.6, 0, -1.6), (3, 6, 3), wrap, "shin"),
         cube((-1.6, .8, -1.6), (3, 1, 3), robe_dark, "wrap1", .25),
         cube((-1.6, 3, -1.6), (3, 1, 3), robe_dark, "wrap2", .25),
         cube((-1.6, 5.5, -3.6), (3, 2, 5), skin, "foot", .04),
         cube((-1.6, 5.2, -1.6), (3, 1, 3), gold, "anklet", .2)]
_EAR = [cube((0, -1, -.5), (3, 2, 1), skin, "ear"), cube((2.4, -2.2, -.5), (2, 2, 1), skin, "ear_tip")]
_EARRING = [cube((-.5, 0, -.5), (1, 1, 1), gold, "ering1"), cube((-1.2, .8, -.5), (1, 2, 1), gold, "ering2"),
            cube((-.9, 2.6, -.5), (1, 1, 1), gold, "ering3"), cube((.1, 3.3, -.5), (1, 1, 1), gold, "ering4"),
            cube((.9, 2.9, -.5), (1, 1, 1), gold, "ering5")]
_H1 = [cube((-1, -3, -1), (2, 3, 2), horn, "horn1"), cube((-1, -1, -1), (2, 1, 2), gold, "hring1", .25)]
_H2 = [cube((-1, -3, -1), (2, 3, 2), horn, "horn2", .0)]
_H3 = [cube((-.5, -3, -.5), (1, 3, 1), horn, "horn3"), cube((-.5, -.6, -.5), (1, 1, 1), gold, "hring3", .2)]
_H4 = [cube((-.5, -2.5, -.5), (1, 3, 1), horn, "horn4")]
_SIDE_LOCK = [cube((-4.9, -7.6, -3.4), (1, 12, 5), hair_frayed, "side_lock")]

CUBES = {
    "hips": [cube((-4, -1, -2.2), (8, 3, 4), robe_dark, "pelvis"),
             cube((-4.3, -1.4, -2.6), (9, 2, 5), gold, "belt"),
             cube((-1, -1.6, -3.2), (2, 2, 1), gold, "buckle"), cube((-.5, -1.2, -3.5), (1, 1, 1), gem, "buckle_gem"),
             cube((-4.6, .4, -2.8), (9, 2, 6), robe, "fauld", .1),
             cube((3.4, -.6, -1.2), (1, 8, 2), ribbon, "sash")],
    "tabard_front": [cube((-3, 0, -.5), (6, 11, 1), robe_frayed, "tabard_f"), cube((-3, 0, -.9), (6, 1, 1), gold, "tabard_f_rim")],
    "tabard_back": [cube((-3.5, 0, -.5), (7, 12, 1), robe_frayed, "tabard_b")],
    "torso": [cube((-4, -13, -2), (8, 13, 4), chest, "chest"),
              cube((-4, -7.2, -2), (8, 7, 4), robe, "wrap", .35),
              cube((-4, -7.6, -2), (8, 1, 4), gold, "wrap_rim", .45),
              cube((-1.5, -14.6, -1.5), (3, 2, 3), skin, "neck"),
              cube((-3, -14.2, -2.9), (6, 1, 6), gold, "torc1"),
              cube((-3.6, -13.4, -3.2), (7, 1, 6), gold, "torc2"),
              cube((-4.2, -12.6, -3.4), (8, 1, 7), gold, "torc3"),
              cube((-.5, -11.8, -3.7), (1, 2, 1), gold, "pendant1"),
              cube((-.5, -10.1, -3.8), (1, 1, 1), gem, "pendant_gem"),
              cube((-2.6, -11.8, -3.6), (1, 1, 1), gold, "pendant2"), cube((1.6, -11.8, -3.6), (1, 1, 1), gold, "pendant2"),
              cube((-3.8, -12, -3.4), (1, 1, 1), gold, "pendant3"), cube((2.8, -12, -3.4), (1, 1, 1), gold, "pendant3")],
    "cape": [cube((-4.5, 0, -.5), (9, 20, 1), robe_frayed, "cape"), cube((-5.2, 0, -.2), (2, 18, 1), robe_frayed, "cape_side"),
             cube((3.2, 0, -.2), (2, 18, 1), robe_frayed, "cape_side")],
    "head": [cube((-4, -8, -4), (8, 8, 8), face, "head"),
             cube((-.5, -4.2, -4.8), (1, 2, 1), skin, "nose"),
             cube((-4.5, -9, -4.5), (9, 2, 9), hair, "hair_cap"),
             cube((-4.4, -8, -4.9), (3, 2, 1), hair_frayed, "fringe1"),
             cube((-1.2, -8, -4.95), (2, 3, 1), hair_frayed, "fringe2"),
             cube((1.4, -8, -4.9), (3, 3, 1), hair_frayed, "fringe3"),
             cube((-.5, -6.9, -4.3), (1, 1, 1), gem, "brow_gem"),
             cube((-3.6, -10, -3.4), (3, 1, 4), hair, "tuft1"), cube((.4, -9.8, -1.6), (3, 1, 4), hair, "tuft2"),
             cube((-2.2, -10.2, .6), (4, 1, 3), hair, "tuft3"), cube((2.4, -9.6, -4.2), (2, 1, 2), hair, "tuft4")]
            + _SIDE_LOCK + kit.mirrored(_SIDE_LOCK),
    "hair": [cube((-4.6, 0, -.5), (9, 11, 1), hair_frayed, "hair_back"),
             cube((-4.2, 0, -1.4), (8, 6, 1), hair, "hair_inner"),
             cube((-4.8, 8, .4), (3, 9, 1), hair_frayed, "lock1"),
             cube((-1.6, 9, .5), (3, 11, 1), hair_frayed, "lock2"),
             cube((1.6, 8, .4), (3, 8, 1), hair_frayed, "lock3")],
    "left_ear": _EAR, "right_ear": kit.mirrored(_EAR),
    "left_earring": _EARRING, "right_earring": kit.mirrored(_EARRING),
    "left_horn": _H1, "left_horn2": _H2, "left_horn3": _H3, "left_horn4": _H4,
    "right_horn": kit.mirrored(_H1), "right_horn2": kit.mirrored(_H2), "right_horn3": kit.mirrored(_H3), "right_horn4": kit.mirrored(_H4),
    "left_arm": _ARM, "left_forearm": _FORE, "right_arm": kit.mirrored(_ARM), "right_forearm": kit.mirrored(_FORE),
    "spear": [cube((-.5, -.5, -20), (1, 1, 31), wood, "shaft"),
              cube((-.5, -.5, -21.5), (1, 1, 2), gold, "socket", .28),
              cube((-.5, -.5, -22.6), (1, 1, 1), gold, "collar", .45),
              cube((-.5, -1, -24.5), (1, 2, 2), steel, "blade1"),
              cube((-.5, -2, -27), (1, 4, 3), steel, "blade2"),
              cube((-.5, -1.5, -29), (1, 3, 2), steel, "blade3"),
              cube((-.5, -1, -31), (1, 2, 2), steel, "blade4"),
              cube((-.5, -.5, -32.5), (1, 1, 2), steel, "point"),
              cube((-.5, -2.8, -23), (1, 1, 1), steel, "wing"), cube((-.5, 1.8, -23), (1, 1, 1), steel, "wing"),
              cube((-.5, .6, -20.4), (1, 6, 1), ribbon, "ribbon"),
              cube((-.5, -.5, -11), (1, 1, 1), gold, "band", .2), cube((-.5, -.5, -8), (1, 1, 1), gold, "band", .2),
              cube((-.5, -.5, 9.5), (1, 1, 2), gold, "butt", .25)],
    "left_leg": _LEG, "left_shin": _SHIN, "right_leg": kit.mirrored(_LEG), "right_shin": kit.mirrored(_SHIN),
}

# ---------------------------------------------------------------------------------------------------- clips
GUARD = P(torso=(4, 12, 0), head=(-3, -10, 0), right_arm=(-10, 0, 8), right_forearm=(-10, 0, 0), spear=(48, 0, 0),
          left_arm=(-38, -24, 0), left_forearm=(-38, 0, 0))
CALM = P(left_arm=(6, 0, -3), left_forearm=(8, 0, 0))


def legs(a, k=1.0):
    """The legs a step into the stride (a from -1 to 1)."""
    return P(left_leg=(-36 * a * k, 0, 0), right_leg=(36 * a * k, 0, 0), left_shin=(max(0, a) * 34 * k, 0, 0), right_shin=(max(0, -a) * 34 * k, 0, 0))


def clips():
    out = []
    out.append(loop_clip("IDLE", 2.6, [GUARD, merge(GUARD, P(torso=(2, 0, 0), spear=(4, 0, 0), head=(-1, 4, 0)))],
                         "On guard, the spear levelled at its prey, breathing slowly, the point dipping and rising."))
    out.append(loop_clip("CALM", 4.0, [CALM, merge(CALM, P(head=(4, -16, 0), torso=(1, 0, 0))), CALM, merge(CALM, P(head=(2, 14, 0)))],
                         "At ease: standing tall, the spear upright at its side, looking round."))
    out.append(loop_clip("CALM_ARMS", 1.0, [P(left_arm=(-14, 0, 0)), P(left_arm=(14, 0, 0))], "Walking at ease: the free arm swinging."))
    walk = [merge(legs(1), P(hips={"pos": (0, .3, 0)}, torso=(0, -4, 0))), merge(legs(0), P(hips={"pos": (0, -.4, 0)})),
            merge(legs(-1), P(hips={"pos": (0, .3, 0)}, torso=(0, 4, 0))), merge(legs(0), P(hips={"pos": (0, -.4, 0)}))]
    out.append(loop_clip("WALK", 1.2, walk, "A long, unhurried stride, the body turning a little against the hips."))
    out.append(loop_clip("WALK_BACK", 1.2, [merge(legs(-1, .7)), merge(legs(1, .7))], "Stepping back on guard, the spear kept between."))
    out.append(loop_clip("STRAFE_LEFT", 1.0, [P(left_leg=(0, 0, -16), right_leg=(0, 0, -6)), P(left_leg=(0, 0, 4), right_leg=(0, 0, 10))],
                         "Circling to its left, on guard."))
    out.append(loop_clip("STRAFE_RIGHT", 1.0, [P(left_leg=(0, 0, -10), right_leg=(0, 0, -4)), P(left_leg=(0, 0, 6), right_leg=(0, 0, 16))],
                         "Circling to its right, on guard."))
    run = [merge(legs(1, 1.5), P(torso=(14, -6, 0))), merge(legs(-1, 1.5), P(torso=(14, 6, 0)))]
    out.append(loop_clip("RUN", .7, run, "Running, bent forward, the spear trailing."))
    out.append(loop_clip("AIR", .6, [P(left_leg=(-30, 0, 0), right_leg=(20, 0, 0), left_shin=(40, 0, 0), right_shin=(30, 0, 0))],
                         "In the air, the legs drawn up."))
    # Thrust: the spear drawn back, then driven straight out
    out += move_clips("THRUST", GUARD,
                      merge(GUARD, P(torso=(0, 24, 0), right_arm=(30, 0, 6), right_forearm=(-30, 0, 0), spear=(-8, 0, 0), left_arm=(-10, 0, 0))),
                      merge(GUARD, P(torso=(10, -18, 0), right_arm=(-62, 0, 4), right_forearm=(26, 0, 0), spear=(8, 0, 0), left_arm=(-50, 10, 0),
                                     left_leg=(-20, 0, 0), right_leg=(18, 0, 0))),
                      prep_len=.6, hit_len=.5, doc_prep="Drawing the spear back to thrust.", doc_hit="A straight thrust of the spear.")
    # Sweep: the spear swung round in front, low
    out += move_clips("SWEEP", GUARD,
                      merge(GUARD, P(torso=(6, 60, 0), right_arm=(-40, 0, 30), spear=(0, 40, 0))),
                      merge(GUARD, P(torso=(10, -55, 0), right_arm=(-50, 0, -10), spear=(0, -40, 0))),
                      prep_len=.7, hit_len=.55, doc_prep="Winding up a sweep.", doc_hit="The spear swung round in front, low.")
    # Vault: a spring back out of reach
    out += move_clips("VAULT", GUARD, merge(GUARD, P(torso=(10, 0, 0), left_leg=(-20, 0, 0), right_leg=(-20, 0, 0), left_shin=(30, 0, 0),
                                                       right_shin=(30, 0, 0))),
                      merge(GUARD, P(torso=(-12, 0, 0), left_leg=(10, 0, 0), right_leg=(10, 0, 0))),
                      prep_len=.3, hit_len=.5, doc_prep="Crouching to spring back.", doc_hit="Springing back out of reach.")
    # Lunge: a long step, the spear driven far
    out += move_clips("LUNGE", GUARD, merge(GUARD, P(torso=(14, 20, 0), right_arm=(20, 0, 6), right_forearm=(-20, 0, 0), right_leg=(-20, 0, 0),
                                                       right_shin=(30, 0, 0))),
                      merge(GUARD, P(torso=(22, -10, 0), right_arm=(-70, 0, 4), right_forearm=(20, 0, 0), spear=(10, 0, 0), left_leg=(-40, 0, 0),
                                     right_leg=(30, 0, 0), left_shin=(20, 0, 0))),
                      prep_len=.5, hit_len=.6, doc_prep="Gathering itself to lunge.", doc_hit="A long lunge, the spear driven far.")
    cast = Clip("CAST", .8, doc="Raising its free hand.")
    cast.key(0, GUARD).key(.3, merge(GUARD, P(left_arm=(-150, 0, -10), left_forearm=(-10, 0, 0)))).key(.8, GUARD)
    out.append(cast)
    dodge = Clip("DODGE", .4, doc="Slipping aside.")
    dodge.key(0, GUARD).key(.15, merge(GUARD, P(torso=(0, 0, 18), hips={"pos": (2, 1, 0)}))).key(.4, GUARD)
    out.append(dodge)
    hurt = Clip("HURT", .35, doc="Flinching back.")
    hurt.key(0, P()).key(.1, P(torso=(-14, 0, 6), head=(-12, 0, 0))).key(.35, P())
    out.append(hurt)
    death = Clip("DEATH", 1.6, doc="Falling back, the spear dropping.")
    death.key(0, P()).key(.5, P(hips={"rot": (-30, 0, 0), "pos": (0, 4, 2)}, torso=(-10, 0, 0), spear=(40, 0, 0), left_shin=(30, 0, 0),
                                 right_shin=(30, 0, 0)))
    death.key(1.0, P(hips={"rot": (-88, 0, 0), "pos": (0, 9, 6)}, torso=(-4, 0, 0), head=(-10, 0, 0), spear=(70, 0, 0), left_arm=(-60, 0, -30),
                     right_arm=(-60, 0, 30))).key(1.6, P(hips={"rot": (-90, 0, 0), "pos": (0, 9.5, 6)}, head=(-12, 0, 0), spear=(70, 0, 0),
                                                         left_arm=(-60, 0, -30), right_arm=(-60, 0, 30)))
    out.append(death)
    return out


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--preview")
    a = ap.parse_args()
    c = kit.Creature(NAME, CLS, SKELETON, CUBES, pal, head_center=(0, -9, 0))
    skin_img = c.build("The Séraphon's mesh: tall and slender, blue-skinned, white-haired, horned, with a long spear.", a.preview)
    c.write_clips(clips(), "The Séraphon's keyframe clips.", walk=(1.0, 1.4), run=(1.4, 1.2), preview_dir=a.preview, skin=skin_img,
                  preview_names=("IDLE", "THRUST", "PREPARE_THRUST", "WALK", "DEATH"))


if __name__ == "__main__":
    main()
