#!/usr/bin/env python3
"""The two healers' and alchemists' stations, as plain block models:

- the Alembic: a polished copper still on a dark wooden board: a round pot on an iron stand over its burner, the neck
  tapering up, a brass valve on the pipe that bends down to the condenser, a copper drum on its own stand with its tap;
- the Medical Table: a trestle table of dark oak under a purple cloth that hangs, frayed, at both ends; on it an open
  book, an inkwell with its quill, two candles on a brass plate, two books, a red potion and a roll of bandage.

Their textures, block and item models and blockstates. Called by metier_assets.py. INSPIRED by two pictures of the
user's (a small copper still, a scribe's table); the shapes, their layout and every pixel are the addon's own.
"""
import random

from PIL import Image

import alembic_art
import gen_assets as g

BRASS = [(110, 74, 24), (162, 116, 44), (208, 162, 74), (240, 206, 120), (255, 240, 184)]
OAK = [(54, 38, 28), (76, 55, 41), (98, 73, 55), (120, 92, 70), (140, 110, 84)]
PURPLE = [(62, 28, 82), (84, 40, 108), (108, 56, 134), (130, 74, 156)]
MAGENTA = [(120, 28, 82), (158, 40, 104), (190, 62, 128)]
LINEN = [(176, 168, 150), (206, 198, 180), (230, 224, 208), (248, 244, 232)]
PAGE = [(196, 176, 126), (226, 208, 158), (244, 232, 190), (254, 248, 218)]


def canvas(fill=None):
    return Image.new("RGBA", (16, 16), (fill + (255,)) if fill else (0, 0, 0, 0))


def tone(ramp, level):
    return ramp[max(0, min(len(ramp) - 1, int(level)))] + (255,)


def grain(ramp, seed, seams=(7, 15), mid=2):
    """Planks: a grain running along x, darker seams, a knot or two."""
    rnd = random.Random(seed)
    img = canvas()
    for y in range(16):
        base, x = mid + rnd.choice((-1, 0, 0, 0, 1)), 0
        while x < 16:
            run, level = rnd.randint(2, 6), base + rnd.choice((-1, 0, 0, 1))
            for i in range(x, min(16, x + run)):
                img.putpixel((i, y), tone(ramp, level - (2 if y in seams else 0)))
            x += run
    for _ in range(2):
        x, y = rnd.randint(1, 13), rnd.randint(1, 13)
        for dx in range(2):
            img.putpixel((x + dx, y), tone(ramp, 0))
    return img


def cloth(top):
    """The purple cloth: its weave and folds, a magenta border; hanging, its hem is torn in points."""
    rnd = random.Random(5200 if top else 5201)
    img = canvas()
    for y in range(16):
        for x in range(16):
            level = 1.6 + (.9 if (x + y // 2) % 5 == 0 else 0) - (.9 if (x * 2 + y) % 7 == 0 else 0) + rnd.choice((-.4, 0, .4))
            img.putpixel((x, y), tone(PURPLE, level))
    if top:
        for x in range(16):
            for y, l in ((0, 1), (1, 0), (14, 0), (15, 1)):
                img.putpixel((x, y), tone(MAGENTA, l + (1 if rnd.random() < .3 else 0)))
    else:
        torn = [12, 14, 11, 9, 13, 15, 12, 10, 14, 13, 10, 12, 15, 11, 9, 13]
        for x in range(16):
            for y in range(16):
                if y > torn[x]:
                    img.putpixel((x, y), (0, 0, 0, 0))
                elif y >= torn[x] - 1 or x in (0, 15):
                    img.putpixel((x, y), tone(MAGENTA, 1 if y % 2 else 0))
    return img


def things():
    """One sheet for the small things on the table, each in its own corner (4 x 4, 8 x 8 ...); see UV below."""
    rnd = random.Random(5300)
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))

    def box(x0, y0, w, h, ramp, mid, noise=.2):
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                level = mid + (1 if y == y0 or x == x0 else 0) - (1 if y == y0 + h - 1 or x == x0 + w - 1 else 0)
                img.putpixel((x, y), tone(ramp, level + (rnd.choice((-1, 1)) if rnd.random() < noise else 0)))

    # 0,0: the open pages (8 x 8), a few lines of writing and a drawing of a leaf
    box(0, 0, 8, 8, PAGE, 2, .1)
    for y, w in ((2, 5), (3, 4), (5, 5), (6, 3)):
        for x in range(1, 1 + w):
            if rnd.random() < .8:
                img.putpixel((x, y), (112, 90, 64, 255))
    box(8, 0, 8, 8, PAGE, 2, .1)
    for (x, y) in ((11, 6), (11, 5), (11, 4), (12, 3), (10, 4), (13, 2), (12, 5), (10, 3)):
        img.putpixel((x, y), (92, 124, 70, 255))
    for x in (13, 14):
        img.putpixel((x, 5), (150, 60, 54, 255))
    # 16,0: the book's leather (orange); 24,0: a teal cover; 16,8: the edges of pages
    box(16, 0, 8, 8, [(120, 58, 20), (168, 88, 32), (212, 122, 48), (238, 158, 78)], 2)
    box(24, 0, 8, 8, [(14, 74, 88), (22, 104, 120), (34, 138, 152), (66, 176, 184)], 2)
    for x in range(26, 30):
        img.putpixel((x, 3), (222, 196, 110, 255))
    for x in range(18, 22):
        img.putpixel((x, 3), (250, 214, 130, 255))
    for y in range(8, 12):
        for x in range(16, 24):
            img.putpixel((x, y), tone(PAGE, 3 if y % 2 else 1))
    # 24,8: the inkwell: dark glass, a parchment label
    for y in range(8, 16):
        for x in range(24, 32):
            c = tone([(16, 24, 32), (28, 42, 54), (50, 70, 84), (92, 118, 132)], 1 + (1 if x == 25 else 0) + (1 if y == 8 else 0) - (1 if x == 31 else 0))
            if 11 <= y <= 13:
                c = tone(PAGE, 2 if x < 30 else 1)
            img.putpixel((x, y), c)
    # 0,8: wax; 4,8: a wick; 8,8: brass
    for y in range(8, 16):
        for x in range(0, 4):
            img.putpixel((x, y), tone(LINEN, 3 - (1 if x == 3 else 0) - (1 if y > 13 else 0)))
        for x in range(4, 8):
            img.putpixel((x, y), (30, 26, 24, 255))
    for x, y in ((1, 9), (1, 10), (2, 9), (0, 11)):
        img.putpixel((x, y), (255, 252, 244, 255))
    box(8, 8, 8, 8, BRASS, 2)
    # 0,16: the potion's glass, red below its neck; 8,16: cork; 12,16: clear glass
    red = [(96, 14, 26), (150, 26, 38), (204, 50, 58), (240, 110, 108)]
    for y in range(16, 24):
        for x in range(0, 8):
            c = tone([(150, 172, 184), (196, 216, 226), (236, 246, 252)], 1 + (1 if x == 1 else 0)) if y < 18 else tone(red, 3 if y == 18 or x == 1 else 1 if x > 5 else 2)
            img.putpixel((x, y), c)
    box(8, 16, 4, 4, [(104, 72, 42), (142, 102, 62), (178, 134, 86), (206, 166, 116)], 2)
    box(12, 16, 4, 4, [(150, 172, 184), (196, 216, 226), (236, 246, 252)], 1)
    # 16,16: the bandage's side (its turns); 24,16: its spiral end
    for y in range(16, 24):
        for x in range(16, 24):
            img.putpixel((x, y), tone(LINEN, 3 - (y % 3 == 0) - (1 if x > 21 else 0)))
        for x in range(24, 32):
            d = max(abs(x - 27.5), abs(y - 19.5))
            img.putpixel((x, y), tone(LINEN, 3 if int(d) % 2 else 1))
    # 0,24: the blue quill (its feather, its shaft), upright, 8 x 8 cut out
    blue = [(38, 36, 104), (58, 58, 148), (88, 92, 190), (130, 138, 220)]
    shape = ["..bbb...", ".bBBBb..", ".bBwBb..", ".bBwBBb.", "..bwBb..", "..bwb...", "...w....", "...w...."]
    for y, row in enumerate(shape):
        for x, c in enumerate(row):
            if c != ".":
                img.putpixel((x, 24 + y), tone(blue, {"b": 1, "B": 2}.get(c, 3)) if c != "w" else (206, 190, 150, 255) if y > 5 else tone(blue, 3))
    return img


# ---------------------------------------------------------------- models

DISPLAY = {
    "gui": {"rotation": [30, 225, 0], "scale": [0.6, 0.6, 0.6]},
    "ground": {"translation": [0, 3, 0], "scale": [0.25, 0.25, 0.25]},
    "fixed": {"scale": [0.5, 0.5, 0.5]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.4, 0.4, 0.4]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "scale": [0.4, 0.4, 0.4]},
}
SIDES = ("north", "south", "east", "west")


def el(frm, to, side, top=None, uv=None, uv_top=None, rot=None, only=None):
    """A box: its {side} texture round it, {top} above and below; their part of the texture, or each face's own size."""
    w, h, d = (to[i] - frm[i] for i in range(3))

    def own(a, b):
        return [0, 0, round(min(16, a), 2), round(min(16, b), 2)]

    faces = {}
    for f in SIDES + ("up", "down"):
        if only and f not in only:
            continue
        flat = f in ("up", "down")
        t = (top or side) if flat else side
        part = (uv_top if uv_top else uv) if flat else uv
        size = own(w, d) if flat else own(d if f in ("east", "west") else w, h)
        faces[f] = {"texture": t, "uv": part or size}
    out = {"from": [round(v, 3) for v in frm], "to": [round(v, 3) for v in to], "faces": faces}
    if rot:
        out["rotation"] = {"angle": rot[0], "axis": rot[1], "origin": rot[2]}
    return out


FULL = [0, 0, 16, 16]


def medical_table_model():
    def uv(x, y, w, h):
        return [x / 2, y / 2, (x + w) / 2, (y + h) / 2]

    e = []
    # The two trestles: a foot, a post, a head across it; the beam between them, wedged through
    for x in (2, 12):
        e.append(el([x, 0, 2.5], [x + 2, 1.5, 13.5], "#oak"))
        e.append(el([x, 1.5, 6], [x + 2, 9.5, 10], "#oak"))
        e.append(el([x - .01, 9.5, 2.5], [x + 2.01, 11, 13.5], "#oak"))
    e.append(el([4, 3.2, 7], [12, 5, 9], "#oak"))
    e.append(el([.9, 3.4, 7.4], [2, 4.8, 8.6], "#oak"))
    e.append(el([14, 3.4, 7.4], [15.1, 4.8, 8.6], "#oak"))
    # The top: two rails and the boards between them, the cloth over it, hanging at both ends
    e.append(el([0, 11, .5], [16, 12.6, 2.5], "#oak"))
    e.append(el([0, 11, 13.5], [16, 12.6, 15.5], "#oak"))
    e.append(el([0, 11, 2.5], [16, 12.4, 13.5], "#oak"))
    e.append(el([-.2, 12.4, 2.5], [16.2, 12.65, 13.5], "#cloth", uv=[0, 0, 16, 1], uv_top=FULL))
    e.append(el([-.2, 5.4, 2.5], [-.2, 12.65, 13.5], "#hang", uv=FULL, only=("west", "east")))
    e.append(el([16.2, 6.4, 2.5], [16.2, 12.65, 13.5], "#hang", uv=[16, 0, 0, 16], only=("west", "east")))
    t = 12.65
    # The open book: its cover, its two pages a little raised
    page = [el([4.6, t, 3], [11.2, t + .3, 7.8], "#things", uv=uv(16, 0, 8, 1), uv_top=uv(16, 0, 8, 8)),
            el([4.9, t + .3, 3.2], [7.9, t + .9, 7.6], "#things", uv=uv(16, 8, 8, 2), uv_top=uv(8, 8, -8, -8)),
            el([7.9, t + .3, 3.2], [10.9, t + .9, 7.6], "#things", uv=uv(16, 8, 8, 2), uv_top=uv(16, 8, -8, -8))]
    e += page
    # The inkwell and its blue quill, leaning
    e.append(el([12.2, t, 3.4], [14.6, t + 1.7, 5.8], "#things", uv=uv(24, 8, 8, 8), uv_top=uv(24, 8, 8, 3)))
    e.append(el([12.8, t + 1.7, 4], [14, t + 2.2, 5.2], "#things", uv=uv(24, 8, 4, 2), uv_top=uv(24, 9, 4, 2)))
    e.append(el([11.2, t + 1.5, 4.6], [15.2, t + 5.3, 4.6], "#things", uv=uv(0, 24, 8, 8), only=("north", "south"),
                rot=(-22.5, "z", [13.3, t + 1.5, 4.6])))
    # Two candles on a brass plate
    e.append(el([10.6, t, 9.4], [15, t + .5, 12.6], "#things", uv=uv(8, 8, 8, 2), uv_top=uv(8, 8, 8, 8)))
    e.append(el([13, t + .5, 10.2], [14.5, t + 3.6, 11.7], "#things", uv=uv(0, 8, 4, 8), uv_top=uv(0, 8, 4, 4)))
    e.append(el([13.6, t + 3.6, 10.8], [13.9, t + 4.1, 11.1], "#things", uv=uv(4, 8, 2, 2)))
    e.append(el([11, t + .5, 10], [12.4, t + 2.2, 11.4], "#things", uv=uv(0, 8, 4, 5), uv_top=uv(0, 8, 4, 4)))
    e.append(el([11.55, t + 2.2, 10.55], [11.85, t + 2.7, 10.85], "#things", uv=uv(4, 8, 2, 2)))
    # Two books, the upper one askew
    e.append(el([1.2, t, 8.8], [5.4, t + .2, 12.8], "#things", uv=uv(24, 0, 8, 1), uv_top=uv(24, 0, 8, 8)))
    e.append(el([1.3, t + .2, 9], [5.2, t + 1, 12.6], "#things", uv=uv(16, 8, 8, 4)))
    e.append(el([1.2, t + 1, 8.8], [5.4, t + 1.2, 12.8], "#things", uv=uv(24, 0, 8, 1), uv_top=uv(24, 0, 8, 8)))
    tilt = (22.5, "y", [3.3, t + 1.2, 10.8])
    e.append(el([1.5, t + 1.2, 9.1], [5.1, t + 1.4, 12.5], "#things", uv=uv(16, 0, 8, 1), uv_top=uv(16, 0, 8, 8), rot=tilt))
    e.append(el([1.6, t + 1.4, 9.2], [4.9, t + 2.2, 12.3], "#things", uv=uv(16, 8, 8, 4), rot=tilt))
    e.append(el([1.5, t + 2.2, 9.1], [5.1, t + 2.4, 12.5], "#things", uv=uv(16, 0, 8, 1), uv_top=uv(16, 0, 8, 8), rot=tilt))
    # The red potion, its neck, its cork
    e.append(el([7, t, 9.8], [9, t + 2.2, 11.8], "#things", uv=uv(0, 16, 8, 8), uv_top=uv(12, 16, 4, 4)))
    e.append(el([7.5, t + 2.2, 10.3], [8.5, t + 3.1, 11.3], "#things", uv=uv(12, 16, 4, 4)))
    e.append(el([7.6, t + 3.1, 10.4], [8.4, t + 3.6, 11.2], "#things", uv=uv(8, 16, 4, 4)))
    # The roll of bandage, its loose end on the cloth
    e.append(el([1.2, t, 3.4], [3.6, t + 1.8, 5.8], "#things", uv=uv(16, 16, 8, 8), uv_top=uv(24, 16, 8, 8)))
    e.append(el([1.6, t, 5.8], [3, t + .12, 7.8], "#things", uv=uv(16, 16, 4, 6)))
    p = "arcanes_oublies:block/medical_"
    return {"parent": "block/block", "render_type": "minecraft:cutout",
            "textures": {"particle": p + "oak", "oak": p + "oak", "cloth": p + "cloth", "hang": p + "cloth_side", "things": p + "things"},
            "elements": e, "display": DISPLAY}


def main():
    for name, img in (("medical_oak", grain(OAK, 5105, (15,))), ("medical_cloth", cloth(True)), ("medical_cloth_side", cloth(False)), ("medical_things", things())):
        g.save(img, f"textures/block/{name}.png")
    parts, still = alembic_art.model()
    g.save(still, "textures/block/alembic.png")
    alembic = {"parent": "block/block", "render_type": "minecraft:cutout",
               "textures": {"particle": "minecraft:block/copper_block", "still": "arcanes_oublies:block/alembic", "flame": "minecraft:block/campfire_fire"},
               "elements": parts, "display": DISPLAY}
    for name, model in (("alembic", alembic), ("medical_table", medical_table_model())):
        g.write_json(f"models/block/{name}.json", model)
        g.write_json(f"models/item/{name}.json", {"parent": f"arcanes_oublies:block/{name}"})
        g.write_json(f"blockstates/{name}.json", {"variants": {
            f"facing={f}": {"model": f"arcanes_oublies:block/{name}", "y": y} for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})


if __name__ == "__main__":
    main()
