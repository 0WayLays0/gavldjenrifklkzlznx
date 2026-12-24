#!/usr/bin/env python3
"""Earth and Stone's art and sounds: the eight spell icons and the rocks they are drawn with, the effects' icons, the veins
on a colossus's skin, the Terra Codex, its affinity ring, and six sounds made here from noise and sines. In the world the
school is drawn with the game's own block textures, which stay the game's (client/render/terra/TerraLook).
Called by gen_assets.py (run that one, or this file alone; needs ffmpeg with libvorbis for the sounds). Original art,
drawn here from noise and shapes after the user's brief.
"""
import json
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import codex_kit as ck
import gen_assets as g
from alphard_assets import _tile_noise, _ridged, _ramp, _shade, _blend, _cells
from umbra_assets import RATE, _band, _done, _hall, _high, _img, _low, _noise, _t, write_ogg

DIR = "textures/entity/terra/"
BG = (54, 42, 34)
NIGHT = (16, 12, 10)
GOLD = (255, 208, 96)
DUST = (214, 200, 176)
CRACK = (26, 19, 16)
VIOLET = (170, 96, 255)


def _grid(size):
    yy, xx = np.mgrid[0:size, 0:size].astype(float)
    return xx, yy


# ---------------------------------------------------------------- rock (each tiles; a tile is two blocks)

def granite(size=64):
    """Granite: grains of pale feldspar, rose, grey quartz and black mica, packed together."""
    rng = np.random.default_rng(1001)
    d1, d2 = _cells(size, 260, 1002)
    pts = np.random.default_rng(1002).random((260, 2)) * size
    kinds = np.array([(196, 172, 158), (168, 128, 112), (142, 138, 138), (214, 200, 188), (74, 66, 66), (152, 112, 98)], float)
    pick = rng.choice(len(kinds), 260, p=[.24, .24, .2, .12, .08, .12])
    xx, yy = _grid(size)
    best, who = np.full((size, size), 1e9), np.zeros((size, size), int)
    for i, (px, py) in enumerate(pts):
        dx, dy = np.abs(xx - px), np.abs(yy - py)
        d = np.hypot(np.minimum(dx, size - dx), np.minimum(dy, size - dy))
        who = np.where(d < best, i, who)
        best = np.minimum(best, d)
    rgb = kinds[pick[who]]
    seam = np.clip(1 - (d2 - d1) / 1.1, 0, 1)
    n = _tile_noise(size, 4, 1003, 4)
    diffuse, _ = _shade(.7 * n + .3 * np.clip(1 - d1 / 4, 0, 1), 3)
    return _img(rgb * (.72 + .4 * diffuse)[..., None] * (1 - .28 * seam)[..., None])


def schist(size=64):
    """Schist: thin leaves of blue-grey stone laid one on the other (across V), mica glinting on some."""
    xx, yy = _grid(size)
    w = _tile_noise(size, 3, 1011, 4)
    leaf = (yy + (w - .5) * 9) / size * 16
    f = leaf - np.floor(leaf)
    shade = np.random.default_rng(1012).random(17)[np.floor(leaf).astype(int) % 16]
    edge = np.clip(1 - f / .22, 0, 1)
    grain = _tile_noise(size, 16, 1013, 2)
    t = np.clip(.2 + .5 * shade + .3 * grain, 0, 1)
    rgb = _ramp(t, [(0, (44, 50, 62)), (.45, (78, 88, 104)), (.8, (112, 122, 138)), (1, (150, 158, 170))])
    rgb *= (1 - .5 * edge)[..., None]
    rgb = _blend(rgb, (206, 216, 226), np.clip((f - .8) / .2, 0, 1) * .35)
    glint = (np.random.default_rng(1014).random((size, size)) > .985) & (shade > .4)
    rgb = _blend(rgb, (232, 240, 248), glint * .8)
    return _img(rgb)


def deep(size=64):
    """The rock of the depths: dark, cracked in blocks, layered."""
    n, fine = _tile_noise(size, 3, 1021, 5), _tile_noise(size, 16, 1022, 2)
    d1, d2 = _cells(size, 22, 1023)
    crack = np.clip(1 - (d2 - d1) / 1.6, 0, 1)
    xx, yy = _grid(size)
    band = .5 + .5 * np.sin((yy + (n - .5) * 12) / size * 2 * math.pi * 5)
    height = .6 * n + .2 * fine + .2 * band - .5 * crack
    diffuse, spec = _shade(height, 4)
    rgb = _ramp(np.clip(.1 + .45 * n + .25 * band + .2 * fine, 0, 1), [(0, (44, 42, 48)), (.5, (84, 80, 86)), (1, (130, 124, 124))])
    rgb *= (.5 + .62 * diffuse)[..., None] * (1 - .55 * crack)[..., None]
    return _img(rgb + spec[..., None] * 16)


def basalt(size=64):
    """Basalt: nearly black, fluted along its height (V), pitted."""
    xx, yy = _grid(size)
    w = _tile_noise(size, 2, 1031, 3)
    flute = np.abs(np.sin((xx + (w - .5) * 5) / size * math.pi * 6)) ** .5
    pits = np.clip((_tile_noise(size, 14, 1032, 2) - .66) / .1, 0, 1)
    fine = _tile_noise(size, 10, 1033, 3)
    height = .7 * flute + .3 * fine - .5 * pits
    diffuse, _ = _shade(height, 3.2)
    rgb = _ramp(np.clip(.15 + .45 * flute * fine + .4 * fine, 0, 1), [(0, (24, 24, 30)), (.5, (54, 54, 62)), (1, (98, 98, 106))])
    return _img(rgb * (.55 + .6 * diffuse)[..., None] * (1 - .5 * pits)[..., None])


def titan(size=64):
    """A titan's rock: weathered brown-grey, broken in slabs, moss and lichen in its hollows."""
    n, m, fine = _tile_noise(size, 3, 1041, 5), _tile_noise(size, 4, 1042, 4), _tile_noise(size, 16, 1043, 2)
    d1, d2 = _cells(size, 16, 1044)
    crack = np.clip(1 - (d2 - d1) / 1.8, 0, 1)
    height = .65 * n + .25 * fine - .5 * crack
    diffuse, _ = _shade(height, 4)
    rgb = _ramp(np.clip(.08 + .7 * n + .25 * fine, 0, 1), [(0, (66, 56, 48)), (.45, (118, 102, 86)), (.8, (160, 144, 122)), (1, (196, 182, 158))])
    rgb = _blend(rgb, (92, 104, 58), np.clip((m - .56) / .1, 0, 1) * .55)
    return _img(rgb * (.52 + .62 * diffuse)[..., None] * (1 - .5 * crack)[..., None])


def obsidian(size=64):
    """Obsidian: black glass, violet deep in it, the ripples of a break across it."""
    n, m = _tile_noise(size, 2, 1051, 4), _tile_noise(size, 4, 1052, 3)
    ripple = .5 + .5 * np.sin(n * 34)
    rgb = _ramp(np.clip(.1 + .55 * m + .35 * ripple * m, 0, 1), [(0, (6, 4, 12)), (.5, (20, 12, 34)), (.85, (48, 26, 84)), (1, (96, 60, 150))])
    return _img(rgb)


def _light(k, colour=(255, 255, 255)):
    """Light to be added: {k} (0 to 1) of {colour} on black."""
    return _img(np.clip(k, 0, 1)[..., None] * np.array(colour, float))


def skin_veins():
    """Mineral veins over a player's skin (laid out as one: 64 by 64, a pixel for each of the skin's), light on black."""
    size = 64
    n = np.clip((_ridged(size, 5, 1081, 3) - .90) / .05, 0, 1)
    f = np.clip((_ridged(size, 9, 1082, 2) - .93) / .04, 0, 1) * .4
    k = np.maximum(n, f)
    # Most on the arms and legs, fading over the chest, hardly any on the face
    keep = np.ones((size, size)) * .9
    keep[0:16, :] = .25
    keep[16:32, 16:40] = .55
    # In four steps, like a texture drawn by hand
    return _light(np.round(np.clip(k * keep, 0, 1) * 4) / 4)


# ---------------------------------------------------------------- icons

_TEX = {}
_ROCKS = {"granite": granite, "schist": schist, "deep": deep, "basalt": basalt, "titan": titan, "obsidian": obsidian}
_BRIGHT = {"granite": 1.25, "schist": 1.25, "deep": 1.35, "basalt": 1.5, "titan": 1.3, "obsidian": 1.1}


def _rock(img, S, kind, poly, face=1.0, edge=(12, 9, 8)):
    """A facet of rock: the polygon (corners 0 to 1) filled with its stuff, {face} times as bright, edged in dark, its
    upper edges catching the light."""
    if (kind, S) not in _TEX:
        src = _ROCKS[kind]().convert("RGB").resize((S, S), Image.LANCZOS).filter(ImageFilter.GaussianBlur(S / 40))
        _TEX[kind, S] = np.asarray(src, float) * _BRIGHT[kind]
    m = Image.new("L", (S, S), 0)
    pts = [(x * S, y * S) for x, y in poly]
    ImageDraw.Draw(m).polygon(pts, fill=255)
    mask = np.asarray(m, float)[..., None] / 255
    base = np.asarray(img, float).copy()
    base[..., :3] = base[..., :3] * (1 - mask) + np.clip(_TEX[kind, S] * face, 0, 255) * mask
    base[..., 3] = np.maximum(base[..., 3], mask[..., 0] * 255)
    img.paste(Image.fromarray(base.astype(np.uint8), "RGBA"))
    d = ImageDraw.Draw(img)
    d.line(pts + [pts[0]], fill=edge + (255,), width=max(1, S // 40))
    for (x0, y0), (x1, y1) in zip(pts, pts[1:] + pts[:1]):
        if (x1 - x0) * -.6 + (y1 - y0) * .1 < 0 and abs(x1 - x0) > abs(y1 - y0) * .4 and y0 < sum(p[1] for p in pts) / len(pts):
            d.line((x0, y0 + S / 40, x1, y1 + S / 40), fill=(255, 246, 226, 150), width=max(1, S // 46))


def _gem(d, S, x, y, w, h, colour, lean=0.0):
    """A crystal standing at (x, y), {h} tall: a lit face, a shaded one, its point."""
    tip, sh = (x + lean, y - h), y - h * .78
    lx = lean * .78
    dark, light = tuple(int(c * .42) for c in colour), tuple(int(c + (255 - c) * .5) for c in colour)
    P = lambda pts: [(px * S, py * S) for px, py in pts]
    d.polygon(P([(x - w, y), (x - w * .1, y), (x - w * .1 + lx, sh + h * .05), (x - w + lx, sh)]), fill=ck.a(light))
    d.polygon(P([(x - w * .1, y), (x + w, y), (x + w + lx, sh), (x - w * .1 + lx, sh + h * .05)]), fill=ck.a(colour))
    d.polygon(P([(x + w * .5, y), (x + w, y), (x + w + lx, sh), (x + w * .5 + lx, sh + h * .02)]), fill=ck.a(dark))
    d.polygon(P([(x - w + lx, sh), (x - w * .1 + lx, sh + h * .05), tip]), fill=(255, 255, 255, 255))
    d.polygon(P([(x - w * .1 + lx, sh + h * .05), (x + w + lx, sh), tip]), fill=ck.a(light))


def _zig(d, S, pts, colour, w):
    d.line([(x * S, y * S) for x, y in pts], fill=ck.a(colour), width=max(1, int(w * S)), joint="curve")


def _icon(draw):
    return ck.icon(draw, BG, NIGHT)


def strike_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .66 * S, .62 * S, DUST, .8)
        # The ground broken in slabs, tipped up round the blow
        _rock(img, S, "titan", [(0, .72), (.3, .58), (.42, .8), (.3, 1), (0, 1)], 1.05)
        _rock(img, S, "titan", [(1, .7), (.72, .56), (.58, .8), (.7, 1), (1, 1)], .85)
        _rock(img, S, "titan", [(.36, .86), (.5, .78), (.66, .86), (.7, 1), (.3, 1)], .7)
        for pts in ([(.5, .74), (.4, .84), (.3, .8), (.16, .9)], [(.5, .74), (.62, .86), (.74, .8), (.9, .92)]):
            _zig(d, S, pts, DUST, .06)
            _zig(d, S, pts, CRACK, .036)
        # A fist of stone coming down
        _rock(img, S, "granite", [(.36, .02), (.64, .02), (.62, .24), (.38, .24)], .85)
        _rock(img, S, "granite", [(.28, .22), (.72, .22), (.78, .42), (.7, .62), (.3, .62), (.22, .42)], 1.1)
        for x in (.4, .5, .6):
            d.line((x * S, .44 * S, x * S, .61 * S), fill=(40, 26, 22, 255), width=max(1, S // 32))
        for x, y in ((.12, .4), (.88, .36), (.16, .18), (.84, .14)):
            _rock(img, S, "titan", [(x - .05, y), (x, y - .06), (x + .06, y - .01), (x + .02, y + .06)], 1.1)
    return _icon(draw)


def bastion_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .46 * S, .6 * S, (200, 170, 140), .7)
        # A breast of overlapping plates
        _rock(img, S, "granite", [(.04, .24), (.28, .1), (.36, .3), (.24, .5), (.06, .46)], 1.15)
        _rock(img, S, "granite", [(.96, .24), (.72, .1), (.64, .3), (.76, .5), (.94, .46)], .9)
        _rock(img, S, "granite", [(.3, .16), (.5, .22), (.5, .52), (.3, .46)], 1.2)
        _rock(img, S, "granite", [(.7, .16), (.5, .22), (.5, .52), (.7, .46)], .95)
        _rock(img, S, "granite", [(.28, .46), (.5, .52), (.5, .74), (.32, .68)], 1.0)
        _rock(img, S, "granite", [(.72, .46), (.5, .52), (.5, .74), (.68, .68)], .78)
        _rock(img, S, "granite", [(.33, .68), (.5, .74), (.67, .68), (.6, .88), (.5, .96), (.4, .88)], .85)
    return _icon(draw)


def lance_icon():
    def draw(d, img, S):
        g.glow_spot(img, .74 * S, .26 * S, .5 * S, (170, 196, 230), .8)
        # Slabs set end to end, up to the right
        def along(t, o):
            return .06 + .84 * t + o * .707, .94 - .84 * t + o * .707
        widths = [(0, .05, .06), (.14, .06, .1), (.3, .1, .13), (.46, .13, .15), (.6, .15, .16)]
        for i, (t, w0, w1) in enumerate(widths):
            t1 = t + .2
            _rock(img, S, "schist", [along(t, -w0), along(t1, -w1), along(t1 + .02, 0), along(t, 0)], 1.3 - .06 * (i % 2))
            _rock(img, S, "schist", [along(t, 0), along(t1 + .02, 0), along(t1, w1), along(t, w0)], .8 + .06 * (i % 2))
        _rock(img, S, "schist", [along(.76, -.19), along(1.06, 0), along(.76, 0)], 1.45)
        _rock(img, S, "schist", [along(.76, 0), along(1.06, 0), along(.76, .19)], .9)
    return _icon(draw)


def prison_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .6 * S, .4 * S, DUST, .9)
        d.ellipse((.42 * S, .4 * S, .58 * S, .56 * S), fill=(20, 14, 12, 255))
        d.rounded_rectangle((.38 * S, .54 * S, .62 * S, .92 * S), radius=int(.05 * S), fill=(20, 14, 12, 255))
        for x0, x1, f in ((.02, .32, 1.2), (.98, .66, .85), (.26, .43, 1.05), (.74, .58, .8)):
            w = .09 if f in (1.2, .85) else .055
            _rock(img, S, "deep", [(x0 - w, 1), (x0 + w, 1), (x1 + w * .8, .3), (x1 + w * .2, .1), (x1 - w * .7, .22)], f)
        _rock(img, S, "deep", [(.3, .2), (.5, .02), (.7, .2), (.6, .32), (.4, .32)], 1.3)
        _rock(img, S, "deep", [(0, .9), (.5, .84), (1, .9), (1, 1), (0, 1)], .8)
    return _icon(draw)


def dance_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .6 * S, VIOLET, .9)
        for k in range(5):
            a = k * 2 * math.pi / 5 - math.pi / 2
            cx, cy = .5 + .27 * math.cos(a), .5 + .27 * math.sin(a)
            d.arc((.16 * S, .16 * S, .84 * S, .84 * S), math.degrees(a) - 58, math.degrees(a) - 12, fill=ck.a((206, 150, 255)), width=max(1, S // 26))
            ux, uy = math.cos(a + 1.15), math.sin(a + 1.15)
            px, py = -uy, ux
            P = lambda t, o: (cx + ux * t + px * o, cy + uy * t + py * o)
            _rock(img, S, "obsidian", [P(-.17, 0), P(-.03, .075), P(.2, 0), P(-.03, 0)], 2.6, (150, 100, 230))
            _rock(img, S, "obsidian", [P(-.17, 0), P(-.03, 0), P(.2, 0), P(-.03, -.075)], .8, (150, 100, 230))
        g.glow_spot(img, .5 * S, .5 * S, .16 * S, (230, 200, 255), 1.0)
    return _icon(draw)


def stride_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .9 * S, .5 * S, GOLD, .7)
        # A leg of stone coming down, veins alight in it
        _rock(img, S, "basalt", [(.34, .0), (.72, .0), (.7, .34), (.38, .36)], 1.25)
        _rock(img, S, "basalt", [(.32, .3), (.74, .28), (.76, .62), (.36, .64)], 1.6)
        _rock(img, S, "basalt", [(.36, .6), (.76, .58), (.8, .84), (.1, .84), (.14, .7)], 1.3)
        for pts in ([(.5, .02), (.56, .16), (.48, .3), (.58, .44), (.5, .58)], [(.58, .44), (.68, .52)], [(.5, .62), (.4, .74), (.24, .76)]):
            _zig(d, S, pts, GOLD, .045)
            _zig(d, S, pts, (255, 238, 190), .018)
        for pts in ([(.44, .86), (.3, .94), (.1, .92)], [(.6, .86), (.76, .95), (.94, .9)]):
            _zig(d, S, pts, DUST, .05)
    return _icon(draw)


def judgment_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .62 * S, GOLD, .8)
        # An open hand of rock
        _rock(img, S, "titan", [(.36, .84), (.66, .84), (.7, 1), (.3, 1)], .8)
        _rock(img, S, "titan", [(.26, .5), (.76, .46), (.74, .8), (.62, .88), (.36, .88), (.26, .76)], 1.15)
        for x0, x1, top in ((.27, .24, .16), (.4, .39, .05), (.54, .55, .06), (.68, .72, .17)):
            _rock(img, S, "titan", [(x0 - .055, .52), (x0 + .065, .5), (x1 + .055, top + .03), (x1, top), (x1 - .055, top + .04)], 1.25 - .5 * (x0 - .27))
        _rock(img, S, "titan", [(.72, .72), (.76, .56), (.93, .36), (.98, .44), (.88, .64)], .85)
        for pts in ([(.5, .98), (.48, .8), (.54, .68), (.42, .58), (.4, .34), (.39, .14)], [(.54, .68), (.66, .56), (.7, .3)], [(.42, .58), (.3, .5), (.26, .28)]):
            _zig(d, S, pts, GOLD, .042)
            _zig(d, S, pts, (255, 250, 220), .018)
    return _icon(draw)


# The land's own spells, square by square of the icon's 16 by 16, in the colours of what lies underfoot
_LAND = {"g": (104, 156, 64), "G": (132, 188, 84), "d": (134, 96, 67), "D": (104, 72, 50), "s": (128, 128, 128), "S": (158, 158, 158), "x": (88, 88, 92), "b": (22, 18, 16),
         "y": (222, 208, 160), "Y": (240, 230, 190), "o": (188, 168, 118), "O": (152, 132, 90), "p": (214, 190, 150), "w": (250, 246, 232), "k": (60, 50, 44)}


def _squares(rows):
    def draw(d, img, S):
        u = S / 16
        for y, line in enumerate(rows.strip("\n").split("\n")):
            for x, c in enumerate(line):
                if c in _LAND:
                    d.rectangle((x * u, y * u, (x + 1) * u - 1, (y + 1) * u - 1), fill=_LAND[c] + (255,))
    return _icon(draw)


def burrow_icon():
    # A mound that runs, two eyes in it, and what it throws up behind
    return _squares("""
................
................
...........d....
.d....d.........
....D......D....
..d.............
......GGgG...d..
....GGggggGg....
...GgddddddgG...
..GgddbddbddgG..
GGgdddbddbdddgGG
ggddddddddddddgg
dddDdddddddDdddd
ddddddDddddddddd
DdddddddddDdddDd
dDddDddddddddddd
""")


def uproot_icon():
    # A piece of the ground over its hole
    return _squares("""
...GgGGgGGgG....
...ggdggdggd....
...dddDdddDd....
...ddddddddd....
....dsddsdd.....
....ssddssd.....
.....ssxs.......
......sx........
.......x........
................
....d.....d.....
GgG..........GgG
gggG..k..k..Gggg
dddgkkbbbbkkgddd
dDdddbbbbbbdddDd
ddddddbbbbdddddd
""")


def quicksand_icon():
    # It goes round, and someone is going down in it
    return _squares("""
................
......wwww......
......wkwk......
......wwww......
...w..pppp..w...
...pp.pppp.pp...
....pppppppp....
.YYYooppppooYYY.
YYyyooooooooyyYY
yyooOOOooOOOooyy
yoOOYYOOOOYYOOoy
yoOYyyYYYYyyYOoy
yooOOOyyyyOOOooy
YyyooooooooooyyY
.YYyyyyyyyyyyYY.
...YYYYYYYYYY...
""")


def petrify_icon():
    # Someone, half of them stone already
    return _squares("""
....pppppppp....
....pkppkppp....
....pppppppp....
....pppSpppp....
....SpSSSpSp....
..ppSSSsSSSSpp..
..pSSsSSSsSSSp..
..SSsSSxSSSsSS..
..SsSSxSSSsSSS..
..SSsSxxSsSSsS..
..ssSSSxSSSsSS..
....SsSSxSSS....
....SSs..SsS....
....sSS..SSs....
....SSs..sSS....
...xxxx..xxxx...
""")


def rockslide_icon():
    # Boulders, coming
    return _squares("""
................
.....SSss.......
....SSssss......
....Sssxss..SS..
.S..ssssxs.SSss.
SSs..sxss..Ssxs.
Ssx...xx....ss..
.x..............
......SSSSss....
.....SSsssssx...
..d.SSsssxsssx..
....SssssssssxdS
.d..SsxsssssxxSs
gGg.ssssxsssxxsx
dgGg.sxssssxx.xg
dddgGgxxxxxgGgGd
""")


def pillar_icon():
    # A pillar of the ground shot up, and someone gone up off it
    return _squares("""
.......w........
......www.......
.......w........
.....w...w......
................
.....GgGGg......
.....ggdgg......
.....ddddD......
.....dDddd......
.....sddss......
.....ssxss.d....
..d..sxsss......
gGg.kssssxk.GgGg
dggkksxssskkggdd
dddddkkkkkkddddd
dDdddddDddddddDd
""")


ICONS = (("seismic_strike", strike_icon), ("granite_bastion", bastion_icon), ("schist_lance", lance_icon), ("telluric_prison", prison_icon),
         ("obsidian_dance", dance_icon), ("colossus_stride", stride_icon), ("titan_judgment", judgment_icon), ("burrow", burrow_icon),
         ("uproot", uproot_icon), ("quicksand", quicksand_icon), ("petrify", petrify_icon), ("rockslide", rockslide_icon), ("rising_pillar", pillar_icon))


def effect_icons():
    """The effects' icons, 18 by 18: a granite shield, one held in stone, a stone fist, one rooted, one spent."""
    S = 72

    def bastion(d, img):
        _rock(img, S, "granite", [(.1, .16), (.5, .04), (.5, .96), (.16, .66)], 1.25)
        _rock(img, S, "granite", [(.9, .16), (.5, .04), (.5, .96), (.84, .66)], .85)
        d.line((.12 * S, .46 * S, .88 * S, .46 * S), fill=(48, 34, 30, 255), width=3)

    def held(d, img):
        d.ellipse((28, 14, 44, 30), fill=(236, 214, 180, 255))
        d.rounded_rectangle((24, 30, 48, 62), radius=5, fill=(236, 214, 180, 255))
        for x, f in ((.14, 1.4), (.44, 1.1), (.76, .9)):
            _rock(img, S, "deep", [(x - .1, 1), (x + .12, 1), (x + .1, .2), (x, .06), (x - .1, .16)], f)

    def colossus(d, img):
        _rock(img, S, "basalt", [(.14, .3), (.5, .1), (.88, .3), (.88, .66), (.6, .92), (.2, .84)], 1.7)
        for pts in ([(.5, .14), (.44, .36), (.58, .52), (.46, .86)], [(.58, .52), (.84, .46)], [(.44, .36), (.18, .44)]):
            _zig(d, S, pts, GOLD, .07)

    def anchored(d, img):
        _rock(img, S, "basalt", [(.36, .02), (.64, .02), (.64, .5), (.36, .5)], 1.7)
        _rock(img, S, "titan", [(.06, .62), (.3, .42), (.7, .42), (.94, .62), (.8, .74), (.2, .74)], 1.2)
        for pts in ([(.5, .72), (.5, .98)], [(.3, .72), (.14, .94)], [(.7, .72), (.86, .94)]):
            _zig(d, S, pts, GOLD, .08)

    def fatigue(d, img):
        _rock(img, S, "titan", [(.2, .3), (.44, .12), (.5, .4), (.36, .64), (.5, .92), (.2, .78)], 1.0)
        _rock(img, S, "titan", [(.8, .3), (.54, .12), (.62, .42), (.5, .64), (.62, .92), (.84, .74)], .75)
        _zig(d, S, [(.48, .1), (.56, .42), (.43, .64), (.56, .94)], (120, 70, 200), .07)
    out = {}
    for name, fn in (("granite_bastion", bastion), ("stone_held", held), ("colossus", colossus), ("anchored", anchored), ("telluric_fatigue", fatigue)):
        img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        fn(ImageDraw.Draw(img), img)
        out[name] = img.resize((18, 18), Image.LANCZOS)
    return out


def _cover(d, img, W, H):
    # A mountain cut open: its layers, a vein of gold up through them, a crystal at its heart
    layers = ((96, 74, 58), (124, 98, 76), (84, 78, 80), (60, 54, 58))
    for i, c in enumerate(layers):
        y = H * (.36 + .15 * i)
        d.polygon([(8, H - 8)] + [(8 + (W - 16) * k / 12, y + 5 * math.sin(k * 1.7 + i) + abs(k - 6) * (3.4 - i * .7)) for k in range(13)] + [(W - 8, H - 8)], fill=c + (255,))
    pts = [(W * .5, H - 9), (W * .46, H * .78), (W * .55, H * .64), (W * .47, H * .5), (W * .52, H * .38)]
    d.line(pts, fill=(200, 130, 40, 255), width=4)
    d.line(pts, fill=(255, 226, 140, 255), width=2)
    cx, cy = W * .52, H * .3
    d.polygon([(cx, cy - 15), (cx + 7, cy - 4), (cx + 4, cy + 9), (cx - 4, cy + 9), (cx - 7, cy - 4)], fill=(70, 200, 200, 255), outline=(230, 255, 250, 255))
    d.polygon([(cx, cy - 15), (cx + 7, cy - 4), (cx + 4, cy + 9), (cx, cy + 9)], fill=(150, 90, 230, 255))


# ---------------------------------------------------------------- sounds

def _grains(sec, seed, n, first, last, lo, hi, short):
    """Stones knocking together: {n} short dull blows between {first} and {last} seconds."""
    rng = np.random.default_rng(seed)
    t = _t(sec)
    out = np.zeros_like(t)
    for _ in range(n):
        at = first + (last - first) * rng.random() ** 1.4
        i = int(at * RATE)
        length = int(RATE * short * (.5 + rng.random()))
        m = min(length, len(t) - i)
        if m < 40:
            continue
        s = np.arange(m) / RATE
        f = lo + (hi - lo) * rng.random() ** 2
        hit = rng.standard_normal(m) * np.exp(-s / .006) * .8 + np.sin(2 * np.pi * f * s) * np.exp(-s / (short * .25)) + .5 * np.sin(2 * np.pi * f * 2.37 * s) * np.exp(-s / (short * .12))
        out[i:i + m] += hit * (.3 + .7 * rng.random())
    return out


def _rumble(sec, seed, fc):
    r = _high(_low(np.cumsum(_noise(sec, seed)) * .02, fc), 22)
    return r / (np.abs(r).max() + 1e-9)


def _boom(t, at, f0, f1, fall, long):
    s = np.clip(t - at, 0, None)
    return np.sin(2 * np.pi * np.cumsum(f1 + (f0 - f1) * np.exp(-s / fall)) / RATE) * np.exp(-s / long) * (t >= at)


def sound_quake():
    """2.4 s: a blow on the ground, and the ground breaking open away from it."""
    t = _t(2.4)
    hit = _boom(t, .01, 120, 34, .05, .42) * 1.5 + _band(_noise(2.4, 1201), 200, 2600) * np.exp(-t / .05) * .9
    roll = _rumble(2.4, 1202, 130) * np.clip(t / .1, 0, 1) * np.exp(-t / .9) * 1.2
    return _done(_hall(hit + roll + _grains(2.4, 1203, 46, .05, 1.5, 120, 700, .09) * .55, 1.0, 1204, .22, 1800))


def sound_slabs():
    """1.5 s: slabs of stone sliding, then locking one after the other."""
    t = _t(1.5)
    scrape = _band(_noise(1.5, 1211), 300, 1800) * (.6 + .4 * np.sin(2 * np.pi * 31 * t + 3 * np.sin(2 * np.pi * 5 * t))) * np.exp(-((t - .3) / .26) ** 2) * .55
    lock = np.zeros_like(t)
    for at, f in ((.22, 210), (.36, 170), (.52, 240), (.7, 140), (.92, 100)):
        lock += _boom(t, at, f * 1.8, f, .012, .07) + _band(_noise(1.5, int(at * 1e4)), 600, 4200) * np.exp(-np.clip(t - at, 0, None) / .012) * (t >= at) * .7
    return _done(_hall(scrape + lock, .7, 1214, .18, 2600))


def sound_shards():
    """1.3 s: blades of volcanic glass sliding through the air, ringing against each other."""
    t = _t(1.3)
    out = _band(_noise(1.3, 1221), 1500, 7000) * np.exp(-((t - .18) / .1) ** 2) * .4
    rng = np.random.default_rng(1222)
    for _ in range(11):
        at, f = .05 + .5 * rng.random(), 1300 + 2600 * rng.random()
        s = np.clip(t - at, 0, None)
        for p, a in ((1, 1), (2.31, .6), (3.87, .35)):
            out += np.sin(2 * np.pi * f * p * s) * np.exp(-s / (.16 / p)) * (t >= at) * a * .3
    return _done(_hall(out, .9, 1223, .3, 6500), .8)


def sound_titan():
    """4.2 s: something vast rising: the ground groans, tears, rocks grind up over each other."""
    t = _t(4.2)
    swell = np.clip(t / 1.2, 0, 1) ** 1.5 * np.clip((4.2 - t) / 1.2, 0, 1)
    groan = np.zeros_like(t)
    f = 41 + 11 * np.clip(t / 3.4, 0, 1) + 1.6 * np.sin(2 * np.pi * .7 * t)
    ph = 2 * np.pi * np.cumsum(f) / RATE
    for h in range(1, 22):
        groan += np.sin(h * ph + h * .7) / h / np.sqrt(1 + (h * 45 / 420) ** 4)
    grind = _band(_noise(4.2, 1241), 90, 900) * (.5 + .5 * np.abs(np.sin(2 * np.pi * 9 * t + 5 * np.sin(2 * np.pi * .8 * t)))) * swell
    return _done(_hall(groan * swell * 1.1 + grind * .7 + _rumble(4.2, 1242, 90) * swell + _grains(4.2, 1243, 90, .2, 3.8, 80, 480, .14) * .5, 1.8, 1244, .3, 1500), .95, .3)


def sound_impact():
    """4 s: a mountain coming down flat: the blow, the shock rolling away, stones raining after it."""
    t = _t(4.0)
    hit = _boom(t, 0, 150, 26, .07, .9) * 2 + _band(_noise(4.0, 1251), 120, 3800) * np.exp(-t / .09) * 1.4
    roll = _rumble(4.0, 1252, 110) * np.exp(-t / 1.4) * 1.5
    return _done(_hall(np.tanh((hit + roll) * 1.4) + _grains(4.0, 1253, 90, .25, 3.0, 110, 900, .09) * .35, 2.4, 1254, .32, 1700), .97, .3)


SOUNDS = {"terra.quake": sound_quake, "terra.slabs": sound_slabs, "terra.shards": sound_shards, "terra.titan": sound_titan,
          "terra.impact": sound_impact}


def write_sounds():
    path = os.path.join(g.ROOT, "sounds.json")
    with open(path, encoding="utf-8") as f:
        events = json.load(f)
    for name, fn in SOUNDS.items():
        file = "terra/" + name.split(".")[1]
        write_ogg(fn(), f"sounds/{file}.ogg")
        events[name] = {"subtitle": f"subtitles.arcanes_oublies.{name}", "sounds": [{"name": f"arcanes_oublies:{file}"}]}
    g.write_json("sounds.json", events)


def main():
    # In the world the school is drawn with the game's own blocks (client/render/terra/TerraLook): only the veins on the skin are ours
    g.save(skin_veins(), DIR + "skin_veins.png")
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    for name, img in effect_icons().items():
        g.save(img, f"textures/mob_effect/{name}.png")
    hide = [(38, 28, 22), (62, 46, 34), (88, 66, 48), (120, 92, 66)]
    tex = ck.codex_texture(hide, (222, 178, 96), (130, 92, 44), (70, 214, 204), _cover, 1310)
    ck.write_book("terra_codex", ck.codex_icon((36, 26, 20), (92, 68, 48), (134, 104, 74), (222, 178, 96), (130, 92, 44), (70, 214, 204)), tex)
    ck.write_ring("terra", ck.ring((34, 26, 20), (150, 116, 84), (206, 172, 128), (92, 66, 46), (70, 200, 192), (214, 255, 248)))
    write_sounds()


if __name__ == "__main__":
    main()
