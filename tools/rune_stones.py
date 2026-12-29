#!/usr/bin/env python3
"""Rune Magic's stones: old standing stones of grey granite, worn and mossed, a serpent's band cut round their edge and
runes of the Elder Futhark (the old northern alphabet) cut in the band and down the middle, as on the stones raised a
thousand years ago; the runes alone, that light up; the rock of their sides; a circle and a flagstone cut the same way.

Every picture is drawn pixel by pixel, sixteen to the block. Run alone, or from gen_assets.py after rune_assets.py. The
outlines of the stones are written into client/render/Menhir.java by ``outlines()`` (paste what it prints). Original art; the
runes are historical letters.
"""
import math

import numpy as np
from PIL import Image

import gen_assets as g
import pixel_kit as pk

# Sixteen letters of the Elder Futhark: f u th a r k g w h n j b m l ng d
RUNES = {
    "f": "x..x x.x. xx.x x.x. xx.. x... x...", "u": "x... xx.. x.x. x..x x..x x..x x..x", "th": "x... x... xx.. x.x. xx.. x... x...",
    "a": "x... xx.. x.x. xx.x x.x. x..x x...", "r": "xx.. x.x. x..x x.x. xx.. x.x. x..x", "k": "...x ..x. .x.. x... .x.. ..x. ...x",
    "g": "x..x x..x .xx. .xx. .xx. x..x x..x", "w": "xx.. x.x. x..x x.x. xx.. x... x...", "h": "x..x x..x xx.x x.xx x..x x..x x..x",
    "n": ".x.. .x.. .x.x .xx. xx.. .x.. .x..", "j": "..x. .x.. x... .x.x ...x ..x. .x..", "b": "xx.. x.x. x.x. xx.. x.x. x.x. xx..",
    "m": "x...x xx.xx x.x.x xx.xx x...x x...x x...x", "l": "x... xx.. x.x. x... x... x... x...", "ng": "..x.. .x.x. x...x x...x .x.x. ..x..",
    "d": "x...x xx.xx x.x.x x.x.x xx.xx x...x x...x",
}
ORDER = list(RUNES)
# The same in three by four, for the bands
SMALL = ["x.x xx. x.. x..", "xx. x.x x.x x.x", "x.. xx. xx. x..", "x.. xxx x.. xx.", "xx. x.x xx. x.x", ".x. x.. x.. .x.", "x.x .x. .x. x.x", "xx. xx. x.. x..", "x.x xxx x.x x.x",
         ".x. xxx .x. .x.", ".xx .x. .x. xx.", "xx. xxx x.x xx.", "x.x xxx x.x x.x", "xx. x.. x.. x..", ".x. x.x x.x .x.", "x.x xxx xxx x.x"]

ROCK = pk.ramp("33363b", "44484d", "565b5f", "6a6f72", "7e8485", "949a98", "a9aea9")
MOSS = pk.ramp("2c3d1a", "3f5722", "55732c", "6f8f3a")
LICHEN = pk.ramp("8a8248", "a8a066", "b9bda0")
CUT, RIM = (30, 31, 36), (172, 178, 176)


def rock(n, seed, m=None):
    """A face of granite n wide and m high (it repeats): broad mottling, a grain of single pixels, a few cracks."""
    m = m or n
    side = max(n, m)
    a = np.asarray(pk.face(ROCK, seed, side, 5, .30, 1.25, .5)).copy()[:m, :n]
    rng = np.random.default_rng(seed + 1)
    img = Image.fromarray(a, "RGBA")
    for _ in range(max(1, n * m // 420)):
        x, y = rng.integers(0, n), rng.integers(0, m)
        dx = rng.choice([-1, 1])
        for _ in range(int(rng.integers(4, 9))):
            img.putpixel((int(x) % n, int(y) % m), ROCK[0] + (255,))
            q = img.getpixel(((int(x) + 1) % n, int(y) % m))
            img.putpixel(((int(x) + 1) % n, int(y) % m), tuple(min(255, c + 22) for c in q[:3]) + (255,))
            y += 1
            x += dx if rng.random() < .55 else 0
    return img


# name: width, height (pixels), where it starts to narrow (0 foot, 1 top), how blunt its top is, how ragged, seeds
STONES = {
    "elder": (24, 62, .62, 2.6, .8, (11, 12, 13)),
    "mending": (18, 40, .60, 2.2, .5, (21,)),
    "rough": (16, 36, .30, 1.5, 1.6, (31, 32, 33)),
    "wall": (23, 42, .84, 4.5, .9, (41, 42)),
    "shard": (9, 13, .35, 1.6, 1.0, (51,)),
}


def outline(name, seed):
    """For each row from the top, the first and last pixel of the stone."""
    w, h, start, blunt, ragged, _ = STONES[name]
    rng = np.random.default_rng(seed * 101)
    rows, jl, jr = [], 0.0, 0.0
    tilt = (rng.random() - .5) * w * .22
    for y in range(h):
        up = 1 - (y + .5) / h
        t = max(0, (up - start) / (1 - start))
        half = w / 2 * (1 - t ** blunt) ** (1 / 1.7) if t < 1 else 0
        half = half * (.90 + .10 * min(1, (1 - up) * 2.4))
        if y % 3 == 0:
            jl, jr = rng.random() * ragged, rng.random() * ragged
        mid = w / 2 + tilt * t
        a, b = int(round(mid - half + jl)), int(round(mid + half - jr)) - 1
        a, b = max(0, a), min(w - 1, b)
        rows.append((a, b) if b - a >= 2 else (int(mid) - 1, int(mid) + 1))
    return rows


def _put(cut, bitmap, x, y):
    for j, row in enumerate(bitmap.split()):
        for i, c in enumerate(row):
            if c == "x" and 0 <= y + j < cut.shape[0] and 0 <= x + i < cut.shape[1]:
                cut[y + j, x + i] = 1


def stone(name, seed):
    """The carved face and, apart, its runes: (face, glow)."""
    w, h = STONES[name][:2]
    rows = outline(name, seed)
    inside = np.zeros((h, w), bool)
    for y, (a, b) in enumerate(rows):
        inside[y, a:b + 1] = True

    def shrink(m, k):
        for _ in range(k):
            p = np.pad(m, 1)
            m = m & p[:-2, 1:-1] & p[2:, 1:-1] & p[1:-1, :-2] & p[1:-1, 2:]
        return m
    rng = np.random.default_rng(seed)
    cut, lit = np.zeros((h, w), int), np.zeros((h, w), int)
    if name == "shard":
        _put(lit, RUNES[ORDER[seed % 16]], w // 2 - 1, 4)
    elif name == "rough":
        # A rough menhir: three great letters down its middle, no band
        for k in range(3):
            _put(lit, RUNES[ORDER[(seed * 5 + k * 3) % 16]], w // 2 - 2, 8 + k * 9)
    else:
        # The serpent's band: two lines round the edge, small letters between, open at the foot; its head on one side, its tail on the other
        a, b = shrink(inside, 2), shrink(inside, 7)
        foot = h - 6
        ring = (a & ~shrink(a, 1)) | (shrink(inside, 6) & ~b)
        ring[foot:, :] = False
        cut |= ring
        band = shrink(inside, 3) & ~shrink(inside, 6)
        k = 0
        for y in range(6, foot - 5, 6):
            l = np.flatnonzero(band[y + 1])
            if len(l) < 2:
                continue
            for x in (l[0], l[-1] - 2):
                _put(lit, SMALL[(seed + k * 7) % 16], int(x), y)
                k += 1
        l = np.flatnonzero(band[foot - 1])
        if len(l) > 2:
            x = int(l[0])
            for i, j in ((0, 0), (1, 0), (2, 0), (0, 1), (2, 1), (0, 2), (1, 2), (3, 1), (3, 0), (-1, 1)):
                if 0 <= x + i < w:
                    cut[foot + j, x + i] = 1
            x = int(l[-1])
            for i, j in ((0, 0), (-1, 1), (-1, 2), (-2, 3)):
                cut[foot + j, x + i] = 1
        n = {"elder": 4, "mending": 2, "wall": 2}[name]
        top = {"elder": 14, "mending": 10, "wall": 10}[name]
        for k in range(n):
            r = RUNES[ORDER[(seed * 3 + k * 5) % 16]]
            ww = len(r.split()[0])
            mid = sum(rows[top + k * 10 + 3]) / 2
            _put(lit, r, int(round(mid - ww / 2 + .5)), top + k * (10 if name != "wall" else 12))
    face = rock(w, seed * 7, h)
    glow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    lit = lit * inside
    cut = cut * inside | lit
    for y in range(h):
        for x in range(w):
            if not inside[y, x]:
                face.putpixel((x, y), (0, 0, 0, 0))
                continue
            c = np.array(face.getpixel((x, y))[:3], float)
            # Lit from above: the crown and left edge pale, the foot and right edge dark, damp at the ground
            edge = (x == rows[y][0]) * 16 - (x == rows[y][1]) * 22 + (y == 0 or not inside[y - 1, x]) * 24
            c = c * (1.06 - .22 * (y / h) ** 2) + edge
            if cut[y, x]:
                c = np.array(CUT, float)
            elif (y and cut[y - 1, x]) or (x and cut[y, x - 1]):
                c = c * .55 + np.array(RIM, float) * .45
            face.putpixel((x, y), tuple(int(max(0, min(255, v))) for v in c) + (255,))
            if lit[y, x]:
                glow.putpixel((x, y), (255, 255, 255, 255))
    # Moss: creeping up from the ground, hanging from the crown, never over a letter; lichen in rings
    field = pk._smooth(max(w, h), 6, rng)
    for y in range(h):
        for x in range(w):
            if not inside[y, x] or lit[y, x]:
                continue
            low, high = (y / h - .80) * 3.2, (.10 - (y - next((j for j in range(h) if inside[j, x]), 0)) / h) * 5
            v = field[y, x] * 1.15 + max(low, high, -.5) * .62
            if v > .86 and not (cut[y, x] and v < 1.02):
                face.putpixel((x, y), MOSS[min(3, int((v - .86) * 9) + int(rng.integers(0, 2)))] + (255,))
    for _ in range(max(1, w * h // 300)):
        cx, cy, r = rng.integers(2, w - 2), rng.integers(3, h - 6), rng.integers(1, 3)
        for j in range(-r, r + 1):
            for i in range(-r, r + 1):
                x, y = int(cx + i), int(cy + j)
                if i * i + j * j <= r * r + 1 and 0 <= x < w and 0 <= y < h and inside[y, x] and not cut[y, x] and rng.random() < .55:
                    face.putpixel((x, y), LICHEN[int(rng.integers(0, 3))] + (255,))
    return face, glow


def outlines():
    """The outlines as Java: for each stone, its rows from the top as "first last" letters (a is 0)."""
    for name, (*_, seeds) in STONES.items():
        for s in seeds:
            print(name, s, "".join(chr(65 + a) + chr(65 + b) for a, b in outline(name, s)))


def glyphs():
    """The sixteen letters, four by four, sixteen pixels each, glowing white (additive)."""
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 255))
    for k, n in enumerate(ORDER):
        rows = RUNES[n].split()
        ox, oy = k % 4 * 16 + 8 - len(rows[0]), k // 4 * 16 + 8 - len(rows)
        for j, row in enumerate(rows):
            for i, c in enumerate(row):
                if c == "x":
                    for q in range(4):
                        img.putpixel((ox + i * 2 + q % 2, oy + j * 2 + q // 2), (255, 255, 255, 255))
    src = img.copy()
    for y in range(64):
        for x in range(64):
            if src.getpixel((x, y))[0] == 0 and any(0 <= x + i < 64 and 0 <= y + j < 64 and (x + i) // 16 == x // 16 and (y + j) // 16 == y // 16
                                                    and src.getpixel((x + i, y + j))[0] == 255 for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                img.putpixel((x, y), (74, 74, 74, 255))
    return img


def circle(n=128):
    """The circle cut in the ground: two rings, the letters round between them, a serpent biting its tail wound eight times inside."""
    m = pk.Mark(n)
    m.ring(.985, 3, 255)
    m.ring(.76, 1, 255)
    for k in range(20):
        a = k * math.tau / 20
        rows = RUNES[ORDER[(k * 7) % 16]].split()
        cx, cy = m.at(.872, a)
        rx, ry, ux, uy = math.cos(a), math.sin(a), math.sin(a), -math.cos(a)
        for j, row in enumerate(rows):
            for i, c in enumerate(row):
                if c == "x":
                    s, t = i - (len(row) - 1) / 2, (len(rows) - 1) / 2 - j
                    m.dot(cx + rx * s + ux * t, cy + ry * s + uy * t, 1, 254)
    for s in (0, 1):
        m.ring(.58, 2, 255 - 60 * s, wobble=lambda a, s=s: .12 * math.sin(a * 4 + s * math.pi))
    for k in range(8):
        a = (k + .5) * math.tau / 8
        m.dot(*m.at(.58, a), 3, 255)
    m.ring(.30, 1, 255)
    for k in range(8):
        a = k * math.tau / 8
        m.line([m.at(.06, a), m.at(.25, a)], 1, 255)
        m.line([m.at(.18, a - .22), m.at(.24, a), m.at(.18, a + .22)], 1, 255)
    return np.asarray(m.img) > 0


def ring_glow():
    on = circle()
    n = len(on)
    img = Image.new("RGBA", (n, n), (0, 0, 0, 255))
    for y in range(n):
        for x in range(n):
            if on[y, x]:
                img.putpixel((x, y), (255, 255, 255, 255))
            elif any(0 <= y + j < n and 0 <= x + i < n and on[y + j, x + i] for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                img.putpixel((x, y), (52, 52, 52, 255))
    return img


def ring_carved():
    on = circle()
    n = len(on)
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    for y in range(n):
        for x in range(n):
            if on[y, x]:
                img.putpixel((x, y), CUT + (232,))
            elif (y and on[y - 1, x]) or (x and on[y, x - 1]):
                img.putpixel((x, y), RIM + (150,))
    return img


def flagstone(n=24):
    """A worn flagstone, its corners broken, a line cut round it, moss in its joints."""
    img = rock(n, 811)
    rng = np.random.default_rng(812)
    for y in range(n):
        for x in range(n):
            e = min(x, y, n - 1 - x, n - 1 - y)
            corner = min(x, n - 1 - x) + min(y, n - 1 - y)
            if corner < 3 or e == 0 and rng.random() < .35:
                img.putpixel((x, y), (0, 0, 0, 0))
            elif e == 0:
                img.putpixel((x, y), (MOSS[int(rng.integers(0, 3))] if rng.random() < .5 else ROCK[0]) + (255,))
            elif e == 3:
                img.putpixel((x, y), CUT + (255,))
            elif e == 4 and (x == 4 or y == 4):
                img.putpixel((x, y), RIM + (255,))
    return img


def main():
    for name, (*_, seeds) in STONES.items():
        for k, s in enumerate(seeds):
            face, glow = stone(name, s)
            g.save(face, f"textures/entity/rune/{name}_{k}.png")
            g.save(glow, f"textures/entity/rune/{name}_{k}_lit.png")
    g.save(rock(32, 801), "textures/entity/rune/rock.png")
    g.save(pk.face(MOSS, 803), "textures/entity/rune/moss.png")
    g.save(glyphs(), "textures/entity/rune/glyphs.png")
    g.save(ring_glow(), "textures/entity/rune/ring_glow.png")
    g.save(ring_carved(), "textures/entity/rune/ring_carved.png")
    g.save(flagstone(), "textures/entity/rune/tile_carved.png")


if __name__ == "__main__":
    main()
