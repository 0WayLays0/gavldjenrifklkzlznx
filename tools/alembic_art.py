#!/usr/bin/env python3
"""The Alembic's model and its one texture, made together: the still's parts are boxes, but each of their pixels is lit as
the round thing they stand for would be (its real slope at that point), in a few tones of polished copper, brass, iron
and dark wood. So the light runs on from one box to the next, and the stepped pot reads as round.

Used by station_assets.py. INSPIRED by a picture of the user's (a small copper still on a wooden board); original shapes.
"""
import math
import random

from PIL import Image

SIZE, DENSITY = 128, 2          # the texture's side; pixels for a sixteenth of a block
COPPER = [(54, 20, 14), (90, 36, 23), (130, 56, 34), (170, 82, 49), (204, 112, 70), (229, 146, 98), (247, 190, 144), (255, 233, 208)]
BRASS = [(74, 46, 14), (112, 74, 24), (150, 104, 38), (190, 140, 58), (222, 178, 88), (244, 212, 130), (255, 240, 186)]
IRON = [(34, 34, 40), (50, 50, 58), (70, 70, 80), (96, 96, 108), (128, 128, 142), (168, 168, 182)]
WOOD = [(34, 17, 11), (50, 25, 15), (68, 34, 20), (88, 46, 26), (110, 60, 34), (138, 80, 46)]
FACES = {"north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}


def pick(ramp, v):
    """{v} from 0 to 1 along {ramp}."""
    return ramp[max(0, min(len(ramp) - 1, int(v * len(ramp))))]


def norm(v):
    n = math.sqrt(sum(c * c for c in v)) or 1
    return tuple(c / n for c in v)


def metal(n):
    """How bright polished metal is where it faces {n}: lit broadly from one side (and, dimmer, from the one opposite), one
    clean streak of a window on it, darker as it turns away, the sky above, a soft dark line where the ground begins."""
    x, y, z = n
    flat = math.sqrt(x * x + z * z)
    turn = math.degrees(math.atan2(z, x))

    def off(at):
        return abs((turn - at + 180) % 360 - 180)
    v = .35 + .24 * y
    # From the front and its left, where who uses it stands; from behind, the other way about
    v += flat * (.30 * math.cos(math.radians(min(180, off(-62) * 1.25))) if off(-62) < off(118) else .24 * math.cos(math.radians(min(180, off(118) * 1.25))))
    v += flat * (.36 * math.exp(-(off(-72) / 9) ** 2) + .30 * math.exp(-(off(108) / 9) ** 2) + .16 * math.exp(-(off(-14) / 6) ** 2) + .14 * math.exp(-(off(166) / 6) ** 2))
    v -= .13 * math.exp(-((y + .3) / .14) ** 2) * flat
    v += .10 * math.exp(-((y + .62) / .16) ** 2)
    return max(.06, v)


class Sheet:
    """The texture: the faces' pictures, the same ones kept once, put side by side at the end ({@link #pack})."""

    def __init__(self):
        self.pictures = {}

    def picture(self, w, h, pixels, face):
        self.pictures.setdefault((w, h, pixels), []).append(face)

    def pack(self):
        img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
        x = y = row = 0
        for (w, h, pixels), faces in sorted(self.pictures.items(), key=lambda p: (-p[0][1], -p[0][0])):
            if x + w + 2 > SIZE:
                x, y, row = 0, y + row, 0
            assert y + h + 2 <= SIZE, "the sheet is full"
            for i, c in enumerate(pixels):
                img.putpixel((x + i % (w + 2), y + i // (w + 2)), c + (255,))
            k = 16 / SIZE
            for f in faces:
                f["uv"] = [(x + 1) * k, (y + 1) * k, (x + 1 + w) * k, (y + 1 + h) * k]
            x += w + 2
            row = max(row, h + 2)
        return img

    def box(self, frm, to, shade, rot=None):
        """A box, each of its pixels coloured by {shade}(point, the face's direction)."""
        faces = {}
        for name, out in FACES.items():
            # The face's width and height, and where its picture's corner and sides lie (as the game lays a texture on it)
            (x0, y0, z0), (x1, y1, z1) = frm, to
            corner, right, down = {
                "north": ((x1, y1, z0), (x0 - x1, 0, 0), (0, y0 - y1, 0)), "south": ((x0, y1, z1), (x1 - x0, 0, 0), (0, y0 - y1, 0)),
                "west": ((x0, y1, z0), (0, 0, z1 - z0), (0, y0 - y1, 0)), "east": ((x1, y1, z1), (0, 0, z0 - z1), (0, y0 - y1, 0)),
                "up": ((x0, y1, z0), (x1 - x0, 0, 0), (0, 0, z1 - z0)), "down": ((x0, y0, z1), (x1 - x0, 0, 0), (0, 0, z0 - z1))}[name]
            w = max(1, round(sum(abs(c) for c in right) * DENSITY))
            h = max(1, round(sum(abs(c) for c in down) * DENSITY))
            pixels = []
            for j in range(-1, h + 1):          # with an edge of its own colours round it, for the game's smaller copies
                for i in range(-1, w + 1):
                    a, b = (min(w - 1, max(0, i)) + .5) / w, (min(h - 1, max(0, j)) + .5) / h
                    pixels.append(shade(tuple(corner[k] + right[k] * a + down[k] * b for k in range(3)), out))
            faces[name] = {"texture": "#still"}
            self.picture(w, h, tuple(pixels), faces[name])
        out = {"from": [round(c, 3) for c in frm], "to": [round(c, 3) for c in to], "shade": False, "faces": faces}
        if rot:
            out["rotation"] = {"angle": rot[0], "axis": rot[1], "origin": rot[2]}
        return out


def turned(ramp, cx, cz, profile, dim=1.0):
    """The shading of something turned on a lathe round (cx, cz): {profile} its radius at each height."""
    def shade(p, out):
        x, y, z = p[0] - cx, p[1], p[2] - cz
        e = .3
        slope = (profile(y + e) - profile(y - e)) / (2 * e)
        r = math.hypot(x, z)
        if r < .05 or out[1] and abs(slope) < .05:
            # A flat top: plain, its rim catching the light
            return pick(ramp, (.60 + (.14 if r > profile(y) - .55 else 0) if out[1] > 0 else .15) * dim)
        n = norm((x / r, -slope, z / r))
        return pick(ramp, metal(n) * dim)
    return shade


def round_parts(sheet, shade, cx, cz, y0, y1, r):
    """A slice of something round: boxes across each other, its corners cut in steps."""
    if r < 1.2:
        return [sheet.box([cx - r, y0, cz - r], [cx + r, y1, cz + r], shade)]
    out = []
    for i, (a, b) in enumerate(((1, .42), (.76, .76), (.42, 1))):
        d = i * .012           # never two faces in the same place
        out.append(sheet.box([cx - r * a, y0 + d, cz - r * b], [cx + r * a, y1 - d, cz + r * b], shade))
    return out


def along(ramp, axis_y, axis_z, dim=1.0):
    """The shading of a pipe lying along x."""
    def shade(p, out):
        y, z = p[1] - axis_y, p[2] - axis_z
        if out[0]:
            return pick(ramp, .45 * dim)
        n = norm((0, y, z))
        v = .42 + .42 * math.exp(-((n[1] - .62) / .22) ** 2) - .22 * math.exp(-((n[1] + .1) / .25) ** 2) + .12 * (n[1] < -.6) + .08 * (n[1] > .9)
        return pick(ramp, v * dim)
    return shade


def faceted(ramp, base=.5):
    """The shading of a nut: each face its own tone, its upper edge catching the light."""
    tones = {"up": .8, "north": .62, "south": .62, "west": .45, "east": .45, "down": .2}

    def shade(p, out):
        name = next(k for k, v in FACES.items() if v == out)
        edge = .16 if (p[1] * DENSITY) % 3 > 2 and not out[1] else 0
        return pick(ramp, tones[name] + edge + (base - .5))
    return shade


def rod(p, out):
    return pick(IRON, {1: .62, 0: .36 if out[0] else .5, -1: .15}[out[1]] + (.14 if p[1] % 1.7 < .5 else 0))


def board_shade():
    rnd = random.Random(5104)
    lines = [(rnd.random() * 15, rnd.random(), .4 + rnd.random() * .9, rnd.random() * 6) for _ in range(46)]

    def shade(p, out):
        x, y, z = p
        across = z if out[1] else z + (1.5 - y) * 2 if out[0] == 0 else z
        v = .44 + .05 * math.sin(across * 2.2)
        for at, strong, wide, phase in lines:
            d = abs((across + .35 * math.sin(x * .55 + phase)) - at)
            if d < wide * .28:
                v += (-.26 if strong < .6 else .2) * (1 - d / (wide * .28)) * (.6 + .4 * math.sin(x * .8 + phase * 3))
        if out[0]:                    # the planks' ends: rings
            v = .34 + .1 * math.sin(math.hypot(z - 8, (y + 3) * 3) * 3.2)
        if out[1] == 1:
            edge = min(x - .5, 15.5 - x, z - 2, 14 - z)
            v += .16 if edge < .5 else 0
        elif out[1] == 0:
            v += .1 if y > 1 else -.12 if y < .5 else -.03
        return pick(WOOD, v)
    return shade


def model():
    """The model's elements and its texture."""
    s = Sheet()
    pot, still, z = 4.8, 12.1, 8
    # The pot's outline: a ball drawn out into a neck
    ball_y, ball_r, ball_h = 7.5, 3.6, 2.7

    def outline(y):
        if y < 9.6:
            return ball_r * math.sqrt(max(.02, 1 - ((y - ball_y) / ball_h) ** 2))
        if y < 10.1:
            return 1.95
        if y < 11.3:
            return 1.35 + .5 * math.sqrt(max(0, 1 - ((y - 10.7) / .75) ** 2))
        return 1.25 - (y - 11.3) * .135
    copper = turned(COPPER, pot, z, outline)
    e = [s.box([.5, 0, 2], [15.5, 1.5, 14], board_shade())]

    def slices(shade, cx, *all_):
        for y0, y1, r in all_:
            e.extend(round_parts(s, shade, cx, z, y0, y1, r))
    slices(copper, pot, (4.9, 5.5, 2.2), (5.5, 6.3, 3.05), (6.3, 8.7, 3.6), (8.7, 9.5, 2.95), (9.5, 10, 2), (10, 11.2, 1.7), (11.2, 12.6, 1.12),
           (12.6, 14.1, .92), (14.1, 15.9, .74))
    # Its iron stand, the burner under it: a squat copper lamp, its wick's flame
    for dx in (-2.3, 1.9):
        for dz in (-2.3, 1.9):
            e.append(s.box([pot + dx, 1.5, z + dz], [pot + dx + .4, 5.6, z + dz + .4], rod))
    lamp = turned(COPPER, pot, z, lambda y: 1.7 if y < 2.4 else 1.7 - (y - 2.4) * 1.4, .92)
    slices(lamp, pot, (1.5, 2.5, 1.7), (2.5, 3, 1.2))
    e.append(s.box([pot - .3, 3, z - .3], [pot + .3, 3.4, z + .3], faceted(BRASS)))
    for frm, to, only in (([pot - .8, 3.3, z], [pot + .8, 4.9, z], ("north", "south")), ([pot, 3.3, z - .8], [pot, 4.9, z + .8], ("east", "west"))):
        e.append({"from": frm, "to": to, "shade": False, "faces": {f: {"texture": "#flame", "uv": [3, 6, 13, 16]} for f in only}})
    # The filling cap on its shoulder
    e.append(s.box([pot - 4, 8.2, z - .8], [pot - 2, 9.4, z + .8], faceted(BRASS, .55), rot=(22.5, "z", [pot - 3, 8.8, z])))
    # The pipe down to the condenser through its brass valve, the nut where it goes in
    pivot = [pot, 15.2, z]
    e.append(s.box([pot, 14.75, z - .45], [pot + 7.7, 15.65, z + .45], along(COPPER, 15.2, z), rot=(-22.5, "z", pivot)))
    e.append(s.box([pot + 2.9, 14.45, z - .75], [pot + 4.3, 15.95, z + .75], along(BRASS, 15.2, z), rot=(-22.5, "z", pivot)))
    e.append(s.box([pot + 3.35, 15.95, z - .25], [pot + 3.85, 16.9, z + .25], faceted(BRASS, .6), rot=(-22.5, "z", pivot)))
    e.append(s.box([pot + 2.9, 16.4, z - .2], [pot + 4.3, 16.8, z + .2], faceted(BRASS, .62), rot=(-22.5, "z", pivot)))
    # The condenser: a drum between two rims, on its stand, its tap in front
    rim = turned(COPPER, still, z, lambda y: 2.8, 1.12)
    drum = turned(COPPER, still, z, lambda y: 2.5)
    for dx in (-1.9, 1.5):
        for dz in (-1.9, 1.5):
            e.append(s.box([still + dx, 1.5, z + dz], [still + dx + .4, 3.7, z + dz + .4], rod))
    slices(rim, still, (3.5, 4.1, 2.8))
    slices(drum, still, (4.1, 9, 2.5))
    slices(rim, still, (9, 9.6, 2.8))
    down = turned(COPPER, still, z, lambda y: .45)
    e.append(s.box([still - .45, 9.6, z - .45], [still + .45, 12.6, z + .45], down))
    nut = turned(BRASS, still, z, lambda y: .95)
    slices(nut, still, (9.6, 10.2, 1.15), (10.5, 11.3, .95))
    e.append(s.box([still - .4, 4.9, z - 4], [still + .4, 5.7, z - 2.3], along_z(BRASS, still, 5.3)))
    e.append(s.box([still - .25, 4.3, z - 4], [still + .25, 4.9, z - 3.5], faceted(BRASS)))
    # A little cap left on the board
    cap = turned(COPPER, 2.3, 12, lambda y: 1.15 if y < 2.4 else 1.15 - (y - 2.4) * 1.8)
    e.append(s.box([1.15, 1.5, 10.85], [3.45, 2.5, 13.15], cap))
    e.append(s.box([1.55, 2.5, 11.25], [3.05, 2.8, 12.75], cap))
    return e, s.pack()


def along_z(ramp, cx, cy):
    """The shading of a pipe lying along z."""
    lying = along(ramp, cy, cx)
    return lambda p, out: lying((p[2], p[1], p[0]), (out[2], out[1], out[0]))
