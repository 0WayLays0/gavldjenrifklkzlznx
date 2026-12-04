#!/usr/bin/env python3
"""Minecraft-style art for the spells drawn in cubes: 16 x 16 pixel materials, no blur, few shades per material.

    textures/entity/vox/materials.png       the materials, 8 per row, 16 x 16 each (client/render/vox/VoxMat.java)
    textures/entity/vox/materials_glow.png  what of them glows (additive, black is dark), same layout
    textures/entity/vox/fire.png            pixel flames, 8 frames of 16 x 16 one under the other (additive, grey)
    textures/entity/vox/halo.png            a stepped halo of light (additive, grey)
    textures/entity/vox/beam.png            a beam of light, like a beacon's (additive, grey, tiles along v)
    textures/entity/vox/ring.png            a pixel ring for shockwaves and flashes (additive, grey)
    textures/entity/vox/cell.png            one block of a warning zone (white with alpha, tinted)
    textures/entity/vox/cell_edge.png       one block of a warning zone's edge
    textures/particle/vox_cube.png          the face of a small cube particle (white, tinted)

Called by gen_assets.py (run that one). All art is original.
"""
import math
import random

from PIL import Image

import gen_assets as g

T = 16

# Material order: must match VoxMat.java (index = row * 8 + column)
MATERIALS = [
    "iron", "steel", "gold", "blackstone", "magma", "obsidian", "voidstone", "bone",
    "marble", "marble_trim", "crimson", "cloth", "runestone", "moon", "crystal", "wood",
    "bronze", "spectral", "heat", "storm", "light", "tile_red", "tile_black", "earth",
    "gold_ornate", "white", "ember", "feather", "flesh", "teeth", "rust", "glass",
]


def _rnd(seed):
    return random.Random(seed * 7919 + 13)


def _mul(c, k):
    return tuple(max(0, min(255, int(round(v * k)))) for v in c[:3])


def _cells(seed, cell=4):
    """Blotchy value noise on the 16 x 16 tile, wrapping, in 0..1: clusters like Minecraft stone."""
    r = _rnd(seed)
    n = T // cell
    grid = [[r.random() for _ in range(n)] for _ in range(n)]
    out = [[0.0] * T for _ in range(T)]
    for y in range(T):
        for x in range(T):
            gx, gy = x / cell, y / cell
            x0, y0 = int(gx) % n, int(gy) % n
            x1, y1 = (x0 + 1) % n, (y0 + 1) % n
            fx, fy = gx - int(gx), gy - int(gy)
            a = grid[y0][x0] * (1 - fx) + grid[y0][x1] * fx
            b = grid[y1][x0] * (1 - fx) + grid[y1][x1] * fx
            out[y][x] = a * (1 - fy) + b * fy
    return out


def _noisy(palette, seed, cell=4, grain=.35):
    """Each pixel one of the palette's shades (darkest first), picked from blotchy noise plus grain."""
    r = _rnd(seed + 1)
    v = _cells(seed, cell)
    img = Image.new("RGBA", (T, T))
    for y in range(T):
        for x in range(T):
            t = v[y][x] * (1 - grain) + r.random() * grain
            i = min(len(palette) - 1, int(t * len(palette)))
            img.putpixel((x, y), palette[i] + (255,))
    return img


def _bevel(img, light=1.18, dark=.72, width=1):
    """A lighter top-left rim and a darker bottom-right one: how a Minecraft block's face reads as a block."""
    px = img.load()
    for y in range(T):
        for x in range(T):
            c = px[x, y]
            if c[3] == 0:
                continue
            if x < width or y < width:
                px[x, y] = _mul(c, light) + (c[3],)
            elif x >= T - width or y >= T - width:
                px[x, y] = _mul(c, dark) + (c[3],)
    return img


def _blank():
    return Image.new("RGBA", (T, T), (0, 0, 0, 255))


# ---------------------------------------------------------------- materials (base, glow)

def iron():
    img = _noisy([(40, 35, 42), (52, 46, 54), (62, 55, 64), (72, 65, 74)], 1)
    img = _bevel(img, 1.35, .6)
    px = img.load()
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        px[x, y] = (150, 140, 150, 255)
        px[x + 1, y + 1] = (26, 22, 28, 255)
    return img, _blank()


def steel():
    img = Image.new("RGBA", (T, T))
    r = _rnd(2)
    for y in range(T):
        base = 190 + int(14 * math.sin(y * .9)) + r.randrange(-6, 7)
        for x in range(T):
            v = base + r.randrange(-5, 6)
            img.putpixel((x, y), (v - 6, v - 2, v + 8, 255))
    return _bevel(img, 1.12, .72), _blank()


def gold():
    pal = [(170, 100, 14), (214, 150, 26), (236, 182, 44), (252, 214, 90)]
    img = Image.new("RGBA", (T, T))
    r = _rnd(3)
    for y in range(T):
        for x in range(T):
            # Diagonal sheen, as on a polished gold block
            t = ((x + y) % 11) / 10
            i = 1 + (1 if t > .55 else 0) + (1 if (x + y) % 11 in (2, 3) else 0)
            if r.random() < .12:
                i = max(0, i - 1)
            img.putpixel((x, y), pal[min(3, i)] + (255,))
    return _bevel(img, 1.12, .62), _blank()


def blackstone():
    img = _noisy([(26, 22, 28), (36, 31, 38), (46, 40, 48), (58, 51, 60)], 4, cell=4, grain=.45)
    return _bevel(img, 1.2, .75), _blank()


def magma():
    base = _noisy([(52, 22, 14), (70, 30, 18), (88, 40, 22)], 5, cell=4, grain=.3)
    glow = _blank()
    bp, gp = base.load(), glow.load()
    # Cracks: the borders of a few irregular cells
    r = _rnd(5)
    seeds = [(r.uniform(0, T), r.uniform(0, T)) for _ in range(5)]
    for y in range(T):
        for x in range(T):
            ds = sorted(min((x - sx) % T, (sx - x) % T) ** 2 + min((y - sy) % T, (sy - y) % T) ** 2 for sx, sy in seeds)
            edge = math.sqrt(ds[1]) - math.sqrt(ds[0])
            if edge < 1.1:
                hot = edge < .55
                bp[x, y] = (255, 170, 60, 255) if hot else (230, 90, 30, 255)
                gp[x, y] = (255, 190, 90, 255) if hot else (190, 70, 20, 255)
    return base, glow


def obsidian():
    img = _noisy([(14, 9, 24), (22, 14, 36), (34, 20, 54), (52, 30, 82)], 6, cell=4, grain=.25)
    px = img.load()
    r = _rnd(6)
    for _ in range(5):
        x, y = r.randrange(T), r.randrange(T)
        for k in range(r.randrange(2, 5)):
            px[(x + k) % T, (y + k // 2) % T] = (86, 52, 130, 255)
    return _bevel(img, 1.3, .8), _blank()


def voidstone():
    img = _noisy([(20, 8, 34), (30, 12, 50), (42, 18, 70)], 7, cell=4, grain=.4)
    glow = _blank()
    px, gp = img.load(), glow.load()
    r = _rnd(7)
    for _ in range(6):
        x, y = r.randrange(T), r.randrange(T)
        px[x, y] = (200, 150, 255, 255)
        gp[x, y] = (170, 110, 255, 255)
    return _bevel(img, 1.25, .8), glow


def bone():
    img = _noisy([(196, 186, 156), (214, 205, 176), (230, 222, 196), (242, 236, 214)], 8, cell=8, grain=.25)
    px = img.load()
    for x, y in ((4, 5), (5, 6), (6, 6), (11, 10), (12, 11)):
        px[x, y] = (160, 150, 120, 255)
    return _bevel(img, 1.06, .78), _blank()


def marble():
    img = _noisy([(214, 210, 204), (226, 223, 217), (236, 234, 229), (246, 245, 241)], 9, cell=8, grain=.2)
    px = img.load()
    # A vein running across
    y = 3.0
    for x in range(T):
        y += math.sin(x * .7) * .7
        px[x, int(y) % T] = (176, 172, 168, 255)
        if x % 3 == 0:
            px[x, (int(y) + 1) % T] = (196, 192, 188, 255)
    return _bevel(img, 1.04, .82), _blank()


def marble_trim():
    img, _ = marble()
    gimg, _ = gold()
    px, gp = img.load(), gimg.load()
    for y in list(range(0, 3)) + list(range(13, 16)):
        for x in range(T):
            px[x, y] = gp[x, y]
    return img, _blank()


def crimson():
    img = _noisy([(96, 10, 24), (122, 14, 30), (148, 20, 38), (176, 32, 48)], 10, cell=4, grain=.4)
    return _bevel(img, 1.15, .75), _blank()


def cloth():
    img = Image.new("RGBA", (T, T))
    for y in range(T):
        for x in range(T):
            weave = (x + (y // 2) * 2) % 4 < 2
            c = (44, 32, 52) if weave else (36, 26, 44)
            if y % 4 == 3:
                c = _mul(c, .8)
            img.putpixel((x, y), c + (255,))
    return _bevel(img, 1.15, .8), _blank()


RUNE = ["................",
        "................",
        "....########....",
        "....#......#....",
        ".......##.......",
        ".......##.......",
        "...#...##...#...",
        "...##########...",
        "...#...##...#...",
        ".......##.......",
        ".......##.......",
        "......####......",
        ".....#....#.....",
        "................",
        "................",
        "................"]


def runestone():
    img = _noisy([(70, 68, 76), (84, 82, 90), (98, 96, 104), (112, 110, 118)], 12, cell=4, grain=.35)
    img = _bevel(img, 1.2, .7)
    glow = _blank()
    px, gp = img.load(), glow.load()
    for y, row in enumerate(RUNE):
        for x, ch in enumerate(row):
            if ch == "#":
                px[x, y] = (40, 38, 46, 255)
                gp[x, y] = (255, 255, 255, 255)
    return img, glow


def moon():
    img = _noisy([(168, 164, 150), (186, 182, 168), (202, 198, 186), (216, 213, 202)], 13, cell=8, grain=.3)
    px = img.load()
    for cx, cy, r in ((4, 5, 3), (11, 11, 2), (12, 3, 1)):
        for y in range(T):
            for x in range(T):
                d = math.hypot(x - cx, y - cy)
                if d < r:
                    px[x, y] = _mul(px[x, y], .78) + (255,)
                elif d < r + 1 and (x - cx) + (y - cy) > 0:
                    px[x, y] = _mul(px[x, y], 1.1) + (255,)
    return img, _blank()


def crystal():
    img = Image.new("RGBA", (T, T))
    glow = _blank()
    gp = glow.load()
    for y in range(T):
        for x in range(T):
            facet = ((x - y) % 16) < 8
            c = (150, 220, 250) if facet else (110, 190, 240)
            if (x + y) % 8 == 0:
                c = (230, 250, 255)
                gp[x, y] = (120, 170, 200, 255)
            img.putpixel((x, y), c + (255,))
    for x, y in ((3, 3), (12, 9)):
        gp[x, y] = (255, 255, 255, 255)
        img.putpixel((x, y), (255, 255, 255, 255))
    return _bevel(img, 1.1, .75), glow


def wood():
    img = Image.new("RGBA", (T, T))
    r = _rnd(15)
    for y in range(T):
        plank = y // 4
        for x in range(T):
            c = (74, 50, 28) if (x + plank * 5) % 9 else (58, 38, 20)
            if y % 4 == 3:
                c = (44, 28, 14)
            if r.random() < .1:
                c = _mul(c, 1.12)
            img.putpixel((x, y), c + (255,))
    return img, _blank()


def bronze():
    img = _noisy([(120, 72, 30), (150, 96, 40), (180, 122, 54), (206, 150, 72)], 16, cell=4, grain=.3)
    px = img.load()
    r = _rnd(16)
    for _ in range(6):
        px[r.randrange(T), r.randrange(T)] = (70, 140, 110, 255)
    return _bevel(img, 1.12, .7), _blank()


def spectral():
    img = _noisy([(70, 120, 200), (96, 156, 230), (130, 192, 250), (190, 230, 255)], 17, cell=4, grain=.2)
    glow = Image.new("RGBA", (T, T))
    px, gp = img.load(), glow.load()
    for y in range(T):
        for x in range(T):
            c = px[x, y]
            gp[x, y] = _mul(c, .45) + (255,)
    return img, glow


def heat():
    img = _noisy([(255, 210, 120), (255, 232, 170), (255, 246, 214)], 18, cell=4, grain=.3)
    return img, img.copy()


def storm():
    img = _noisy([(52, 54, 66), (64, 66, 80), (78, 80, 94), (96, 98, 112)], 19, cell=8, grain=.25)
    return _bevel(img, 1.15, .8), _blank()


def light():
    img = Image.new("RGBA", (T, T), (255, 255, 255, 255))
    px = img.load()
    for i in range(T):
        for j in (0, T - 1):
            px[i, j] = (225, 225, 225, 255)
            px[j, i] = (225, 225, 225, 255)
    return img, img.copy()


def tile_red():
    img = _noisy([(140, 22, 32), (166, 28, 40), (190, 40, 50)], 21, cell=4, grain=.3)
    img = _bevel(img, 1.25, .6, 2)
    glow = Image.new("RGBA", (T, T))
    px, gp = img.load(), glow.load()
    for y in range(T):
        for x in range(T):
            gp[x, y] = _mul(px[x, y], .25) + (255,)
    return img, glow


def tile_black():
    img = _noisy([(20, 16, 24), (28, 22, 32), (36, 30, 42)], 22, cell=4, grain=.3)
    return _bevel(img, 1.5, .6, 2), _blank()


def earth():
    img = _noisy([(92, 66, 44), (110, 80, 54), (128, 94, 64), (146, 110, 76)], 23, cell=4, grain=.45)
    px = img.load()
    r = _rnd(23)
    for _ in range(5):
        px[r.randrange(T), r.randrange(T)] = (70, 70, 74, 255)
    return _bevel(img, 1.15, .75), _blank()


def gold_ornate():
    img, _ = gold()
    px = img.load()
    for i in range(T):
        # An engraved lozenge
        d = abs(i - 7.5)
        for x in (int(7.5 - (7 - d)), int(7.5 + (7 - d))):
            if 0 <= x < T:
                px[x, i] = (150, 88, 12, 255)
    return img, _blank()


def white():
    img = Image.new("RGBA", (T, T), (240, 240, 240, 255))
    r = _rnd(25)
    px = img.load()
    for y in range(T):
        for x in range(T):
            v = 236 + r.randrange(-6, 7)
            px[x, y] = (v, v, v, 255)
    return _bevel(img, 1.06, .82), _blank()


def ember():
    img = _noisy([(30, 14, 10), (44, 20, 12), (60, 26, 14)], 26, cell=4, grain=.4)
    glow = _blank()
    px, gp = img.load(), glow.load()
    r = _rnd(26)
    for _ in range(9):
        x, y = r.randrange(T), r.randrange(T)
        px[x, y] = (255, 150, 60, 255)
        gp[x, y] = (255, 130, 40, 255)
    return img, glow


def feather():
    img = Image.new("RGBA", (T, T))
    for y in range(T):
        for x in range(T):
            barb = (x + y // 2) % 4
            c = (246, 242, 230) if barb else (214, 206, 186)
            if x == 7 or x == 8:
                c = (200, 186, 150)
            img.putpixel((x, y), c + (255,))
    return img, _blank()


def flesh():
    img = _noisy([(110, 24, 40), (140, 36, 54), (170, 56, 70), (196, 86, 96)], 28, cell=4, grain=.35)
    px = img.load()
    x = 3
    for y in range(T):
        x += (1 if y % 3 == 0 else 0)
        px[x % T, y] = (90, 14, 30, 255)
    return img, _blank()


def teeth():
    img = Image.new("RGBA", (T, T))
    for y in range(T):
        for x in range(T):
            c = (244, 238, 220) if y < 12 else (214, 200, 168)
            if x in (0, 15):
                c = _mul(c, .85)
            img.putpixel((x, y), c + (255,))
    return _bevel(img, 1.04, .8), _blank()


def rust():
    img = _noisy([(84, 40, 26), (106, 52, 30), (130, 66, 36), (70, 60, 62)], 30, cell=4, grain=.45)
    return _bevel(img, 1.15, .7), _blank()


def glass():
    img = Image.new("RGBA", (T, T), (200, 230, 255, 70))
    px = img.load()
    for i in range(T):
        for j in (0, T - 1):
            px[i, j] = (230, 245, 255, 220)
            px[j, i] = (230, 245, 255, 220)
    for k in range(3, 7):
        px[k, k - 1] = (255, 255, 255, 180)
    return img, _blank()


PAINTERS = {name: globals()[name] for name in MATERIALS}


def materials():
    cols = 8
    rows = (len(MATERIALS) + cols - 1) // cols
    base = Image.new("RGBA", (cols * T, rows * T), (0, 0, 0, 0))
    glow = Image.new("RGBA", (cols * T, rows * T), (0, 0, 0, 255))
    for i, name in enumerate(MATERIALS):
        b, gl = PAINTERS[name]()
        x, y = (i % cols) * T, (i // cols) * T
        base.paste(b, (x, y))
        glow.paste(gl.convert("RGBA"), (x, y))
    return base, glow


# ---------------------------------------------------------------- effects

FIRE_LEVELS = [0, 70, 130, 190, 240, 255]


def fire():
    """Pixel flames, 8 frames: three tongues licking up and swaying, a white core, a dim rim, loose bits above."""
    frames = 8
    r = _rnd(40)
    out = Image.new("RGBA", (T, T * frames), (0, 0, 0, 255))
    tongues = [(4.0, 9.0, 2.4), (8.0, 14.5, 3.2), (12.0, 10.5, 2.4)]
    for f in range(frames):
        ph = f * math.tau / frames
        px = out.load()
        for x in range(T):
            # Height of the flame over this column: the tongues, swaying with the frame
            h = 0.0
            for i, (cx, top, w) in enumerate(tongues):
                sway = cx + 1.1 * math.sin(ph + i * 2.1)
                hh = top * (.82 + .18 * math.sin(ph * 2 + i)) * math.exp(-((x - sway) / w) ** 2)
                h = max(h, hh)
            h += r.uniform(-.6, .6)
            for yb in range(T):
                y = T - 1 - yb
                if yb >= h:
                    continue
                t = yb / max(h, .01)
                centre = abs(x - 7.5) < 4.5
                v = 255 if (t < .45 and centre) else 200 if t < .7 else 130 if t < .9 else 80
                if t > .75 and r.random() < .18:
                    v = 0
                px[x, f * T + y] = (v, v, v, 255)
        # A couple of loose bits rising above the tongues
        for _ in range(2):
            x, y = r.randrange(3, 13), r.randrange(0, 4)
            px[x, f * T + y] = (150, 150, 150, 255)
    return out


def halo():
    """Light falling off in steps, not smoothly: the Minecraft way to draw a glow."""
    img = Image.new("RGBA", (T, T))
    steps = [(2.2, 255), (3.6, 170), (5.2, 100), (6.6, 52), (8.0, 20)]
    for y in range(T):
        for x in range(T):
            d = math.hypot(x - 7.5, y - 7.5)
            v = 0
            for rad, lvl in steps:
                if d <= rad:
                    v = lvl
                    break
            img.putpixel((x, y), (v, v, v, 255))
    return img


def beam():
    """A beacon-like beam: a bright core, banded sides, streaks along it (v tiles)."""
    img = Image.new("RGBA", (T, T))
    r = _rnd(42)
    for y in range(T):
        for x in range(T):
            d = abs(x - 7.5)
            v = 255 if d < 2 else 180 if d < 4 else 110 if d < 6 else 50
            if (y + (x * 5) % 7) % 8 < 2 and d >= 2:
                v = min(255, v + 50)
            if r.random() < .05:
                v = max(0, v - 40)
            img.putpixel((x, y), (v, v, v, 255))
    return img


def ring():
    """A ring of light, 32 x 32, two pixels thick with a fainter step either side."""
    S = 32
    img = Image.new("RGBA", (S, S))
    for y in range(S):
        for x in range(S):
            d = math.hypot(x - 15.5, y - 15.5)
            e = abs(d - 13.5)
            v = 255 if e < 1.1 else 130 if e < 2.2 else 40 if e < 3.3 else 0
            img.putpixel((x, y), (v, v, v, 255))
    return img


def cell(edge):
    """One block of a warning zone: a border and hazard stripes, white with alpha (tinted by the zone's colour)."""
    img = Image.new("RGBA", (T, T))
    for y in range(T):
        for x in range(T):
            border = x == 0 or y == 0 or x == T - 1 or y == T - 1
            inner = x == 1 or y == 1 or x == T - 2 or y == T - 2
            stripe = (x + y) % 8 < 3
            if edge:
                a = 255 if border or inner else (200 if stripe else 130)
            else:
                a = 150 if border else (110 if stripe else 70)
            img.putpixel((x, y), (255, 255, 255, a))
    return img


def cube_particle():
    img = Image.new("RGBA", (T, T), (255, 255, 255, 255))
    r = _rnd(50)
    px = img.load()
    for y in range(T):
        for x in range(T):
            v = 240 + r.randrange(-10, 11)
            px[x, y] = (v, v, v, 255)
    return _bevel(img, 1.05, .78, 2)


def main():
    base, glow = materials()
    g.save(base, "textures/entity/vox/materials.png")
    g.save(glow, "textures/entity/vox/materials_glow.png")
    g.save(fire(), "textures/entity/vox/fire.png")
    g.save(halo(), "textures/entity/vox/halo.png")
    g.save(beam(), "textures/entity/vox/beam.png")
    g.save(ring(), "textures/entity/vox/ring.png")
    g.save(cell(False), "textures/entity/vox/cell.png")
    g.save(cell(True), "textures/entity/vox/cell_edge.png")
    g.save(cube_particle(), "textures/particle/vox_cube.png")


if __name__ == "__main__":
    main()
