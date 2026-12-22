#!/usr/bin/env python3
"""Rune Magic art: the runes (a sheet of glyphs, the carved and glowing circles, a path tile), the light effects
(pulse ring, glow, lightning arc, the ward's curtain), the newer spells' pieces (crows, slash, the circle and
mark of transmutation, the dome's lattice), the runes of Alchemy's (a band of runic writing, a puff of smoke, the
portal's whirl), spell icons, the Elder Rune Codex, its affinity ring and the effect icons.

Called by gen_assets.py (run that one). All art is original: the runes are drawn here, stave and branches, after no
real alphabet. Additive textures (drawn with RenderType.eyes) are greyscale on black, tinted by the renderers. Carved
textures (drawn alpha-blended, lit by the world) are dark grooves with a pale rim, on transparent.
"""
import math
import random

from PIL import Image, ImageChops, ImageDraw, ImageFilter

import gen_assets as g
from explosion_assets import bloom, fbm

# Rune palette
NIGHT = (16, 10, 24)
STONE_DARK = (58, 62, 70)
STONE = (104, 108, 116)
STONE_LIGHT = (150, 154, 162)
STONE_HIGH = (190, 194, 200)
GLOW = (181, 123, 255)
GLOW_DEEP = (106, 47, 200)
GLOW_WHITE = (242, 230, 255)
MEND = (242, 156, 255)
MEND_DARK = (150, 60, 170)
MEND_WHITE = (255, 222, 255)
STEEL = (222, 228, 236)
STEEL_DARK = (130, 138, 150)
HILT = (112, 74, 44)

S = 512  # working size of the big textures, drawn then scaled down


# ---------------------------------------------------------------- runes

#: Branches a rune can grow from its stave (top, middle and foot of the stave; ends in units of the stave's height)
BRANCHES = [
    ((0, 0), (.38, .3)), ((0, 0), (-.38, .3)),          # from the top, down to the right / left
    ((0, .5), (.38, .2)), ((0, .5), (-.38, .2)),        # from the middle, up
    ((0, .5), (.38, .8)), ((0, .5), (-.38, .8)),        # from the middle, down
    ((0, 1), (.38, .7)), ((0, 1), (-.38, .7)),          # from the foot, up
    ((0, .15), (.38, .45)), ((.38, .45), (0, .75)),     # a pointed bow on the right
    ((0, .15), (-.38, .45)), ((-.38, .45), (0, .75)),   # and on the left
]


def rune(d, cx, cy, h, seed, width, col=255):
    """A rune: an upright stave and two to four straight branches off it, sometimes a second stave."""
    rnd = random.Random(seed)
    top = cy - h / 2

    def p(pt, ox=0):
        return cx + (pt[0] + ox) * h, top + pt[1] * h

    d.line([p((0, 0)), p((0, 1))], fill=col, width=width)
    second = rnd.random() < .25
    if second:
        d.line([p((0, 0), .38), p((0, 1), .38)], fill=col, width=width)
    chosen = rnd.sample(range(len(BRANCHES)), rnd.randint(2, 3 if second else 4))
    for k in chosen:
        a, b = BRANCHES[k]
        d.line([p(a), p(b)], fill=col, width=width)
    # Rounded joints so the strokes read as carved
    for k in chosen:
        for pt in BRANCHES[k]:
            x, y = p(pt)
            r = width * .45
            d.ellipse((x - r, y - r, x + r, y + r), fill=col)


def _rune_ring(mask, c, r0, r1, count, seed, width):
    """Runes standing between two circles, their feet toward the centre."""
    mid = (r0 + r1) / 2
    h = (r1 - r0) * .72
    for k in range(count):
        a = k * math.tau / count
        cell = Image.new("L", (int(h * 2), int(h * 2)), 0)
        rune(ImageDraw.Draw(cell), h, h, h, seed * 100 + k, width)
        cell = cell.rotate(-math.degrees(a) - 90, resample=Image.BICUBIC)
        x, y = c + math.cos(a) * mid, c + math.sin(a) * mid
        mask.paste(255, (int(x - h), int(y - h)), cell)


def _circle(d, c, r, w, col=255):
    d.ellipse((c - r, c - r, c + r, c + r), outline=col, width=w)


def circle_mask():
    """The lines of the rune circle (white on black, working size): a rim, a band of runes, an eight-pointed knot of
    straight lines, notches and a small ring at the heart."""
    mask = Image.new("L", (S, S), 0)
    d = ImageDraw.Draw(mask)
    c = S / 2
    _circle(d, c, .97 * c, 10)
    _circle(d, c, .90 * c, 4)
    _rune_ring(mask, c, .70 * c, .90 * c, 16, 7, 7)
    _circle(d, c, .70 * c, 6)
    # Two squares turned an eighth of a turn: an eight-pointed knot
    for rot in (0, math.pi / 4):
        pts = [(c + math.cos(rot + k * math.pi / 2) * .68 * c, c + math.sin(rot + k * math.pi / 2) * .68 * c) for k in range(4)]
        d.line(pts + [pts[0]], fill=255, width=5)
    _circle(d, c, .36 * c, 5)
    for k in range(8):
        a = k * math.tau / 8 + math.pi / 8
        d.line([(c + math.cos(a) * .36 * c, c + math.sin(a) * .36 * c), (c + math.cos(a) * .48 * c, c + math.sin(a) * .48 * c)], fill=255, width=5)
    rune(d, c, c, .34 * c, 4242, 9)
    return mask


def ring_glow():
    """The circle's lines glowing (additive)."""
    rgb = Image.merge("RGB", [circle_mask()] * 3).resize((256, 256), Image.LANCZOS)
    return bloom(rgb, 2.5, 1.0)


def ring_carved():
    """The circle cut into the ground: dark grooves with a pale rim on their lower edge, on transparent."""
    mask = circle_mask().filter(ImageFilter.MaxFilter(3))
    rim = ImageChops.subtract(ImageChops.offset(mask, 4, 4), mask)
    out = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    groove = Image.new("RGBA", (S, S), (24, 26, 32, 255))
    light = Image.new("RGBA", (S, S), (176, 182, 192, 255))
    out.paste(light, (0, 0), rim.point(lambda v: v * 5 // 10))
    out.paste(groove, (0, 0), mask.point(lambda v: v * 22 // 25))
    return out.resize((256, 256), Image.LANCZOS)


def glyph_sheet():
    """Sixteen runes, 4 x 4 (64 pixels each), glowing (additive)."""
    big = Image.new("L", (1024, 1024), 0)
    d = ImageDraw.Draw(big)
    for k in range(16):
        cx, cy = (k % 4) * 256 + 128, (k // 4) * 256 + 128
        rune(d, cx, cy, 170, 300 + k * 7, 22)
    rgb = Image.merge("RGB", [big] * 3).resize((256, 256), Image.LANCZOS)
    return bloom(rgb, 3, 1.1)


def tile_carved():
    """A path tile cut into the ground: a square groove with notched corners and a pale rim, on transparent."""
    W = 256
    mask = Image.new("L", (W, W), 0)
    d = ImageDraw.Draw(mask)
    m = 18
    d.rectangle((m, m, W - m, W - m), outline=255, width=14)
    for x, y in ((m, m), (W - m, m), (m, W - m), (W - m, W - m)):
        d.ellipse((x - 16, y - 16, x + 16, y + 16), fill=255)
    d.rectangle((m + 30, m + 30, W - m - 30, W - m - 30), outline=255, width=5)
    rim = ImageChops.subtract(ImageChops.offset(mask, 4, 4), mask)
    out = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    # A faint wash of dust over the tile
    dust = Image.new("RGBA", (W, W), (40, 42, 48, 255))
    out.paste(dust, (0, 0), Image.new("L", (W, W), 38))
    out.paste(Image.new("RGBA", (W, W), (176, 182, 192, 255)), (0, 0), rim.point(lambda v: v // 2))
    out.paste(Image.new("RGBA", (W, W), (24, 26, 32, 255)), (0, 0), mask.point(lambda v: v * 9 // 10))
    return out.resize((64, 64), Image.LANCZOS)


def pulse():
    """A soft ring of light, bright on its outer edge (additive)."""
    img = Image.new("RGB", (128, 128))
    px = img.load()
    for y in range(128):
        for x in range(128):
            r = math.hypot(x + .5 - 64, y + .5 - 64) / 64
            v = math.exp(-((r - .9) / .06) ** 2) + .25 * math.exp(-((r - .78) / .12) ** 2) if r < 1 else 0
            px[x, y] = (int(min(1, v) * 255),) * 3
    return img.convert("RGBA")


def glow():
    """A round glow (additive)."""
    img = Image.new("RGB", (64, 64))
    px = img.load()
    for y in range(64):
        for x in range(64):
            r = math.hypot(x + .5 - 32, y + .5 - 32) / 32
            v = max(0.0, 1 - r) ** 2.2
            px[x, y] = (int(v * 255),) * 3
    return img.convert("RGBA")


def arc():
    """A strand of lightning, along the texture's height: a white core in a soft glow (additive)."""
    img = Image.new("RGB", (32, 128))
    px = img.load()
    for y in range(128):
        flicker = .8 + .2 * fbm(0, y / 9, 2, 61)
        for x in range(32):
            d = abs(x + .5 - 16) / 16
            v = (math.exp(-(d / .14) ** 2) + .45 * math.exp(-(d / .5) ** 2)) * flicker
            px[x, y] = (int(min(1, v) * 255),) * 3
    return img.convert("RGBA")


def curtain():
    """The ward's curtain: faint streaks rising, tiling both ways; the renderer fades it towards its top (additive)."""
    img = Image.new("RGB", (64, 64))
    px = img.load()
    for y in range(64):
        for x in range(64):
            # Periodic noise, so the curtain tiles around the circle and as it scrolls
            u, v = x / 64 * math.tau, y / 64 * math.tau
            n = (.5 + .5 * math.sin(u * 3 + math.sin(v) * 1.3)) * (.6 + .4 * math.sin(v * 2 + u))
            streak = .5 + .5 * math.sin(u * 7 + 2 * math.sin(v))
            val = .35 + .4 * n * streak
            px[x, y] = (int(val * 255),) * 3
    return img.convert("RGBA")


# ---------------------------------------------------------------- icons

def _icon_base(inner, outer, cx=8, cy=8):
    return g.spell_background(cx, cy, inner, outer)


def _px(img, x, y, col):
    if 0 <= x < 16 and 0 <= y < 16:
        img.putpixel((x, y), col + (255,))


def _grid(img, rows, legend, ox=0, oy=0):
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                _px(img, x + ox, y + oy, legend[ch])
    return img


def ward_rune_icon():
    """A ring of light on stone with a shield of runes in it."""
    img = _icon_base((72, 40, 104), NIGHT)
    d = ImageDraw.Draw(img)
    d.ellipse((1, 3, 14, 14), outline=GLOW_DEEP + (255,))
    d.ellipse((2, 4, 13, 13), outline=GLOW + (255,))
    return _grid(img, [
        "......oooo......",
        ".....oWWWWo.....",
        "....oWgGGgWo....",
        "....oWGwwGWo....",
        "....oWgwgGWo....",
        "....oWGwGgWo....",
        ".....oWGGWo.....",
        "......oWWo......",
        ".......oo.......",
    ], {"o": NIGHT, "W": STEEL, "g": GLOW_DEEP, "G": GLOW, "w": GLOW_WHITE}, 0, 3)


def mending_runestone_icon():
    """A standing stone, orchid runes glowing down its face, a spark of healing over it."""
    img = _icon_base((84, 34, 90), NIGHT, 8, 9)
    return _grid(img, [
        "...........m....",
        "..........mMm...",
        "......ooo..m....",
        ".....oHLLo......",
        ".....oLmLo......",
        ".....oLMso......",
        "....oHLmLso.....",
        "....oLLLLso.....",
        "....oLMmLso.....",
        "....oLLMLso.....",
        "....oLmLLso.....",
        "...oHLLLLsso....",
        "...oLLLLLLso....",
        "..ddddddddddd...",
        "................",
        "................",
    ], {"o": NIGHT, "H": STONE_HIGH, "L": STONE_LIGHT, "s": STONE_DARK, "m": MEND, "M": MEND_WHITE, "d": (36, 30, 40)}, 0, 1)


def edge_rune_icon():
    """A sword, a rune glowing on its blade."""
    img = _icon_base((66, 36, 96), NIGHT, 9, 7)
    return _grid(img, [
        "..............o.",
        ".............oWo",
        "............oWwo",
        "...........oWwo.",
        "..........oWGo..",
        ".........oGwGo..",
        "........oWGGo...",
        ".......oWwGo....",
        "...o..oWwo......",
        "...oooWwo.......",
        "....oyoo........",
        "...oyhyo........",
        "..ohoooyo.......",
        ".oho....o.......",
        ".oo.............",
        "................",
    ], {"o": NIGHT, "W": STEEL, "w": STEEL_DARK, "G": GLOW, "y": (200, 160, 70), "h": HILT})


def runic_path_icon():
    """Rune tiles leading away to the upper right, each lit, light streaming along them."""
    img = _icon_base((60, 30, 90), NIGHT, 6, 10)
    d = ImageDraw.Draw(img)
    for i, (x, y, r) in enumerate(((3.5, 12.5, 3), (7.5, 8.5, 2.5), (11, 5, 2), (13.5, 2.5, 1.5))):
        pts = [(x, y - r), (x + r, y), (x, y + r), (x - r, y)]
        d.polygon(pts, fill=STONE_DARK + (255,), outline=STONE_LIGHT + (255,))
        _px(img, round(x - .5), round(y - .5), g.lerp(GLOW_WHITE, GLOW_DEEP, i / 4))
        if r >= 2.5:
            _px(img, round(x + .5), round(y - .5), GLOW)
    # Light streaming along the path
    for k in range(5):
        _px(img, 2 + k * 2, 9 - k * 2, g.lerp(GLOW, NIGHT, .45))
    return img


def runic_bulwark_icon():
    """A wall of carved slabs, a great rune on it, an arrow glancing off."""
    img = _icon_base((60, 34, 86), NIGHT, 8, 10)
    return _grid(img, [
        "..............w.",
        ".............w..",
        "......y.....w...",
        ".......y...w....",
        "........yo......",
        ".oooooooooooooo.",
        ".oLLLLLsLLLLLLo.",
        ".oLLLGLsLLGLLso.",
        ".ossGGssssGGsso.",
        ".oLLLGLLsLLGLLo.",
        ".oLLGLGLsLGLGso.",
        ".osssssssssssso.",
        ".oLLLsLLLLLsLLo.",
        ".oLLLsLLLLLsLso.",
        ".oooooooooooooo.",
        "................",
    ], {"o": NIGHT, "L": STONE, "s": STONE_DARK, "G": GLOW, "y": STEEL_DARK, "w": (200, 180, 140)})


def snare_rune_icon():
    """Stone spikes bursting out of a rune on the ground."""
    img = _icon_base((60, 40, 84), NIGHT, 8, 11)
    d = ImageDraw.Draw(img)
    d.ellipse((1, 10, 14, 15), outline=GLOW + (255,))
    return _grid(img, [
        ".......o........",
        "......oHo.......",
        "..o...oLo...o...",
        ".oHo..oLo..oHo..",
        ".oLo.oLLso.oLo..",
        ".oLso.oLso.oLso.",
        "oLLso.oLso.oLLso",
        "oLLsooLLLsooLLso",
        "oLLLsoLLLsoLLLso",
    ], {"o": NIGHT, "H": STONE_HIGH, "L": STONE_LIGHT, "s": STONE_DARK}, 0, 2)


def rune_shards_icon():
    """Three carved shards flying, each trailing light."""
    img = _icon_base((64, 34, 96), NIGHT, 6, 10)
    d = ImageDraw.Draw(img)
    for (x, y) in ((10, 3), (12, 8), (8, 11)):
        for k in range(1, 6):
            col = g.lerp(GLOW, NIGHT, k / 6)
            _px(img, x - k, y + k // 2, col)
        d.polygon([(x - 1, y), (x + 2, y - 1), (x + 3, y + 1), (x, y + 2)], fill=STONE_LIGHT + (255,), outline=NIGHT + (255,))
        _px(img, x + 1, y, GLOW_WHITE)
    return img


def petrifying_rune_icon():
    """A figure turned to stone up to the waist, a rune glowing under its feet."""
    img = _icon_base((60, 40, 80), NIGHT, 8, 12)
    d = ImageDraw.Draw(img)
    d.ellipse((2, 12, 13, 15), outline=GLOW + (255,))
    return _grid(img, [
        "......ooo.......",
        ".....offfo......",
        ".....offfo......",
        "......ofo.......",
        "....ooffooo.....",
        "...ofofffofo....",
        "...of.fff.fo....",
        "...oo.LLL.oo....",
        "....oLLLsLo.....",
        "....oLsLLso.....",
        "...oLLLsLLso....",
        "...oLsLLLsso....",
        "....ooooooo.....",
    ], {"o": NIGHT, "f": (200, 170, 140), "L": STONE_LIGHT, "s": STONE_DARK}, 0, 1)


def menhir_surge_icon():
    """A line of menhirs bursting out of the ground, each taller than the last."""
    img = _icon_base((64, 40, 90), NIGHT, 10, 8)
    return _grid(img, [
        "............oo..",
        "...........oLLo.",
        "...........oLGo.",
        "...........oLLo.",
        ".......oo..oGLs.",
        "......oLLo.oLLs.",
        "......oLGo.oLGs.",
        "......oGLs.oLLs.",
        "..oo..oLLs.oLLs.",
        ".oLLo.oLGs.oGLs.",
        ".oGLs.oLLs.oLLs.",
        ".oLLs.oLLs.oLLs.",
        "dddddddddddddddd",
        "..d.....d.....d.",
    ], {"o": NIGHT, "L": STONE_LIGHT, "s": STONE_DARK, "G": GLOW, "d": (34, 30, 30)}, 0, 1)


def circle_of_elders_icon():
    """A ring of standing stones seen from above, lightning leaping in it."""
    img = _icon_base((90, 50, 130), NIGHT)
    d = ImageDraw.Draw(img)
    d.ellipse((2, 2, 13, 13), outline=GLOW_DEEP + (255,))
    for k in range(8):
        a = k * math.tau / 8
        x, y = 8 + math.cos(a) * 6, 8 + math.sin(a) * 6
        d.rectangle((round(x) - 1, round(y) - 1, round(x), round(y)), fill=STONE_LIGHT + (255,), outline=NIGHT + (255,))
        _px(img, round(x) - 1, round(y) - 1, STONE_HIGH)
    d.line([(4, 5), (7, 8), (6, 9), (11, 11)], fill=GLOW_WHITE + (255,))
    d.line([(8, 3), (9, 7), (8, 8)], fill=GLOW + (255,))
    return img


def affinity_ring_rune():
    return g.from_grid([
        "................",
        "......oooo......",
        ".....ogwgo......",
        ".....oGGGo......",
        "....oooooooo....",
        "...ohllllbbso...",
        "..ohlo....obso..",
        "..olo......oso..",
        "..olo......oso..",
        "..olo......oso..",
        "..obso....osso..",
        "...obbbbbssso...",
        "....oooooooo....",
        "................",
        "................",
        "................",
    ], {"o": NIGHT, "h": STEEL, "l": (196, 202, 212), "b": STEEL_DARK, "s": (84, 90, 100),
        "G": GLOW, "g": GLOW_DEEP, "w": GLOW_WHITE})


def elder_rune_codex_icon():
    """A book bound between two carved stone plates, a rune glowing on the cover."""
    return g.from_grid([
        "................",
        "...oooooooooo...",
        "..ohhLLLLLLsco..",
        "..ohoooooooocco.",
        "..oLo..GG..oLco.",
        "..oLo.GwwG.oLco.",
        "..oLo..Gg..oLcco",
        "..oLo..gG..oLcco",
        "..oLo.Gg.G.oLcco",
        "..oLo......oLcco",
        "..oLoooooooosco.",
        "..oLsssssssssco.",
        "..osssssssssxco.",
        "...ooooooooooo..",
        "................",
        "................",
    ], {"o": NIGHT, "h": STONE_HIGH, "L": STONE_LIGHT, "s": STONE_DARK, "c": g.CREAM, "x": g.CREAM_SHADE,
        "G": GLOW, "g": GLOW_DEEP, "w": GLOW_WHITE})


def elder_rune_codex_model_texture():
    """64x64 texture of the 3D codex, laid out like the other books: covers of carved grey stone with a glowing rune
    circle, iron corners, old pages, a violet gem."""
    s = 4
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    def box(u0, v0, u1, v1, fill):
        d.rectangle((u0 * s, v0 * s, u1 * s - 1, v1 * s - 1), fill=fill + (255,))

    W, H = 12 * s, 9 * s
    for y in range(H):
        for x in range(W):
            n = fbm(x / 4, y / 4, 3, 21)
            img.putpixel((x, y), g.lerp(STONE_DARK, STONE_LIGHT, n) + (255,))
    # Cracks and chisel marks
    rnd = random.Random(5)
    for _ in range(6):
        x, y = rnd.randrange(W), rnd.randrange(H)
        for _ in range(5):
            img.putpixel((x % W, y % H), (44, 46, 52, 255))
            x += rnd.choice((-1, 0, 1))
            y += 1
    # The rune circle cut into the cover, glowing
    cover = Image.new("L", (W * 4, H * 4), 0)
    cd = ImageDraw.Draw(cover)
    cx, cy, r = W * 2, H * 2, H * 1.6
    cd.ellipse((cx - r, cy - r, cx + r, cy + r), outline=255, width=4)
    rune(cd, cx, cy, r * 1.1, 77, 6)
    cover = cover.resize((W, H), Image.LANCZOS)
    halo = cover.filter(ImageFilter.GaussianBlur(1))
    cp, hp = cover.load(), halo.load()
    for y in range(H):
        for x in range(W):
            v = min(255, cp[x, y] + hp[x, y] * .8)
            if v > 20:
                base = img.getpixel((x, y))
                t = v / 255
                img.putpixel((x, y), g.lerp(base[:3], GLOW_WHITE if t > .7 else GLOW, min(1, t * 1.3)) + (255,))
    d.rectangle((0, 0, W - 1, H - 1), outline=NIGHT + (255,))
    d.rectangle((1, 1, W - 2, H - 2), outline=STONE_DARK + (255,))
    # Iron corners
    for x0, y0 in ((2, 2), (W - 6, 2), (2, H - 6), (W - 6, H - 6)):
        d.rectangle((x0, y0, x0 + 3, y0 + 3), fill=STEEL_DARK + (255,))
        img.putpixel((x0, y0), STEEL + (255,))
    box(12, 0, 13, 9, STONE_DARK)
    d.line((12 * s, 0, 12 * s, H - 1), fill=STEEL_DARK + (255,))
    # Pages
    for y in range(0, 8 * s):
        for x in range(13 * s, 16 * s):
            img.putpixel((x, y), g.lerp(g.CREAM, (180, 165, 140), fbm(x / 3, y / 3, 2, 9) * .7) + (255,))
    for y in range(1, 8 * s, 2):
        d.line((13 * s, y, 16 * s - 1, y), fill=g.CREAM_SHADE + (255,))
    # Spine: stone, a band of runes
    for y in range(9 * s, 12 * s):
        for x in range(0, 12 * s):
            t = abs(y - 10.5 * s) / (1.5 * s)
            img.putpixel((x, y), g.lerp(STONE, STONE_DARK, t) + (255,))
    for x in range(2, 12 * s - 2, 4):
        img.putpixel((x, 10 * s + 1), GLOW + (255,))
        img.putpixel((x + 1, 10 * s), GLOW_DEEP + (255,))
    # Page edges
    box(0, 12, 12, 15, g.CREAM)
    for x in range(0, 12 * s, 2):
        d.line((x, 12 * s, x, 15 * s - 1), fill=g.CREAM_SHADE + (255,))
    # Fittings: iron
    box(12, 9, 14, 11, STEEL_DARK)
    d.line((12 * s + 1, 9 * s + 1, 14 * s - 2, 9 * s + 1), fill=STEEL + (255,))
    # Violet gem
    for y in range(9 * s, 11 * s):
        for x in range(14 * s, 16 * s):
            t = math.hypot(x - 14.8 * s, y - 9.8 * s) / (1.4 * s)
            img.putpixel((x, y), g.lerp(GLOW_WHITE, GLOW_DEEP, t ** .8) + (255,))
    # Strap with iron studs
    box(12, 11, 16, 12, (44, 48, 56))
    for x in range(12 * s + 1, 16 * s, 3):
        img.putpixel((x, 11 * s + 1), STEEL + (255,))
        img.putpixel((x, 12 * s - 2), STEEL + (255,))
    return img


def petrified_effect_icon():
    """18x18: a boot set in stone."""
    img = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    return _grid_any(img, [
        "..................",
        "......oooo........",
        ".....obbbbo.......",
        ".....obbbbo.......",
        ".....obbbbo.......",
        ".....obbbbo.......",
        "....oLLLLLLoo.....",
        "...oLLsLLLLLLoo...",
        "..oLLLLLsLLLLLLo..",
        "..oLsLLLLLLsLLLo..",
        "..oLLLLsLLLLLLso..",
        "..oLLLLLLLLsLLLo..",
        "...oooooooooooo...",
    ], {"o": NIGHT, "b": (110, 74, 44), "L": STONE_LIGHT, "s": STONE_DARK}, 0, 3)


def rune_edge_effect_icon():
    """18x18: a blade, a rune glowing on it."""
    img = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    return _grid_any(img, [
        "...............oo.",
        "..............oWo.",
        ".............oWwo.",
        "............oWwo..",
        "...........oGwo...",
        "..........oGGo....",
        ".........oWGo.....",
        "........oWwo......",
        "...o...oWwo.......",
        "...oo.oWwo........",
        "....ooWwo.........",
        ".....yoo..........",
        "....yhyo..........",
        "...ohoo.o.........",
        "..oho.............",
        "..oo..............",
    ], {"o": NIGHT, "W": STEEL, "w": STEEL_DARK, "G": GLOW, "y": (200, 160, 70), "h": HILT}, 0, 1)


def _grid_any(img, rows, legend, ox=0, oy=0):
    w, h = img.size
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != "." and 0 <= x + ox < w and 0 <= y + oy < h:
                img.putpixel((x + ox, y + oy), legend[ch] + (255,))
    return img


# ---------------------------------------------------------------- the newer spells (RuneArtRenderer)

def _crow(up):
    """64 x 64 crow seen from the side, wings up or down: a white silhouette (tinted dark in game), feathered wing tips."""
    S2 = 256
    img = Image.new("L", (S2, S2), 0)
    d = ImageDraw.Draw(img)
    # Body and head, a beak, a wedge tail
    d.ellipse((92, 118, 176, 150), fill=255)
    d.ellipse((160, 108, 192, 136), fill=255)
    d.polygon([(188, 120), (214, 126), (188, 130)], fill=255)
    d.polygon([(96, 124), (40, 112), (36, 132), (96, 142)], fill=255)
    for k in range(5):
        y0 = (60 if up else 150) + k * (6 if up else 8)
        tip_y = 20 + k * 10 if up else 228 - k * 8
        d.polygon([(110 + k * 8, 128), (150 + k * 4, 128), (64 + k * 18, tip_y), (52 + k * 18, tip_y + (10 if up else -10))], fill=255)
    img = img.filter(ImageFilter.GaussianBlur(1.2)).resize((64, 64), Image.LANCZOS)
    out = Image.new("RGBA", (64, 64), (255, 255, 255, 0))
    out.putalpha(img.point(lambda v: 255 if v > 110 else int(v * 1.6)))
    return out


def slash_texture():
    """128 x 64 crescent slash: thick in its middle, drawn to two points (alpha; tinted dark, its glow magenta)."""
    W, H = 128, 64
    big = Image.new("L", (W * 4, H * 4), 0)
    d = ImageDraw.Draw(big)
    d.ellipse((8, 20, W * 4 - 8, H * 4 + 160), fill=255)
    d.ellipse((40, 70, W * 4 - 40, H * 4 + 220), fill=0)
    big = big.filter(ImageFilter.GaussianBlur(3)).resize((W, H), Image.LANCZOS)
    out = Image.new("RGBA", (W, H), (255, 255, 255, 0))
    out.putalpha(big)
    return out


def _alchemy(size, seed):
    """A circle of transmutation: two circles, a ring of runes, two triangles, a square, small circles at the points."""
    big = Image.new("L", (size * 2, size * 2), 0)
    d = ImageDraw.Draw(big)
    c, R = size, size * .96
    w = max(2, size // 48)
    for r in (R, R * .9, R * .62):
        d.ellipse((c - r, c - r, c + r, c + r), outline=255, width=w)
    rng = random.Random(seed)
    for k in range(24):
        a = k * math.tau / 24
        rune(d, c + math.cos(a) * R * .8, c + math.sin(a) * R * .8, R * .07, rng.randint(0, 999), max(2, w - 1))
    for off in (0, math.pi):
        pts = [(c + math.cos(off + i * math.tau / 3 - math.pi / 2) * R * .62, c + math.sin(off + i * math.tau / 3 - math.pi / 2) * R * .62) for i in range(3)]
        d.polygon(pts, outline=255, width=w)
        for x, y in pts:
            d.ellipse((x - R * .06, y - R * .06, x + R * .06, y + R * .06), outline=255, width=w)
    q = R * .44
    d.polygon([(c - q, c), (c, c - q), (c + q, c), (c, c + q)], outline=255, width=w)
    d.ellipse((c - R * .12, c - R * .12, c + R * .12, c + R * .12), outline=255, width=w)
    img = big.resize((size, size), Image.LANCZOS)
    return Image.merge("RGB", (img, img, img)).convert("RGBA")


def mark_texture():
    """128 x 128 mark of transmutation: a circle, a triangle with its bar (the old sign of air), four runes round it."""
    S2 = 512
    big = Image.new("L", (S2, S2), 0)
    d = ImageDraw.Draw(big)
    c = S2 / 2
    d.ellipse((20, 20, S2 - 20, S2 - 20), outline=255, width=14)
    pts = [(c, 70), (S2 - 90, S2 - 140), (90, S2 - 140)]
    d.polygon(pts, outline=255, width=14)
    d.line((150, c + 40, S2 - 150, c + 40), fill=255, width=14)
    for k, (x, y) in enumerate(((c, 40), (S2 - 40, c), (c, S2 - 40), (40, c))):
        rune(d, x, y, 22, 600 + k, 8)
    img = big.filter(ImageFilter.GaussianBlur(2)).resize((128, 128), Image.LANCZOS)
    return Image.merge("RGB", (img, img, img)).convert("RGBA")


def dome_texture():
    """128 x 64 lattice of runes for the sphere and the dome: hexagon lines, a few glyph strokes (greyscale on black)."""
    W, H = 512, 256
    big = Image.new("L", (W, H), 0)
    d = ImageDraw.Draw(big)
    step = 64
    for row in range(-1, H // 37 + 2):
        for col in range(-1, W // step + 2):
            cx = col * step + (step / 2 if row % 2 else 0)
            cy = row * 37
            pts = [(cx + math.cos(a) * 36, cy + math.sin(a) * 36) for a in [i * math.tau / 6 + math.pi / 6 for i in range(6)]]
            d.polygon(pts, outline=200, width=4)
    rng = random.Random(77)
    for k in range(18):
        rune(d, rng.uniform(20, W - 20), rng.uniform(20, H - 20), 14, rng.randint(0, 999), 4)
    img = big.filter(ImageFilter.GaussianBlur(1.5)).resize((128, 64), Image.LANCZOS)
    return Image.merge("RGB", (img, img, img)).convert("RGBA")


def band_texture():
    """8 x 16 band, bright along its middle (the chains' links, the streaks)."""
    img = Image.new("RGB", (8, 16))
    for y in range(16):
        v = int(255 * max(0, 1 - abs(y - 7.5) / 7.5) ** 1.2)
        for x in range(8):
            img.putpixel((x, y), (v, v, v))
    return img.convert("RGBA")


def fill_texture():
    return Image.new("RGBA", (4, 4), (255, 255, 255, 255))


# Icons of the newer spells
ROSE = (255, 63, 176)
PINK = (255, 155, 224)
VIO = (154, 77, 255)
DEEPV = (42, 8, 64)
GOLDC = (240, 192, 96)
GOLD_DARK = (150, 100, 30)
MINTC = (140, 240, 192)
CRIM = (255, 32, 80)
RUNE_RED = (255, 34, 56)


def rune_crows_icon():
    img = _icon_base((70, 20, 70), NIGHT)
    return _grid(img, [
        "................",
        "..........w.....",
        ".........ddw....",
        "..r.....dddd....",
        "...rr..dddd.....",
        "....rrdddd..d...",
        ".....dddd..ddw..",
        "..r..ddd..dddd..",
        "...rrdd..dddd...",
        "....rd..dddd....",
        ".......dddd.....",
        "......dddd......",
        ".....rrr........",
        "....rr..........",
        "...r............",
        "................",
    ], {"d": DEEPV, "r": ROSE, "w": PINK})


def spectral_chains_icon():
    img = _icon_base((60, 20, 90), NIGHT)
    return _grid(img, [
        "................",
        ".....oo..oo.....",
        "....o..oo..o....",
        "....o..oo..o....",
        ".....oo..oo.....",
        "......o..o......",
        ".....oo..oo.....",
        "....o..oo..o....",
        "....o..oo..o....",
        ".....oo..oo.....",
        "................",
        "..pppppppppppp..",
        ".p............p.",
        "..pppppppppppp..",
        "................",
        "................",
    ], {"o": (200, 140, 255), "p": ROSE})


def rune_rupture_icon():
    img = _icon_base((80, 20, 70), NIGHT, 8, 11)
    return _grid(img, [
        "................",
        ".......w........",
        "......wp........",
        "......pp...w....",
        "..w...pr..wp....",
        "..pw..rr..pr....",
        "..pr..rr..rr..w.",
        ".prr.rrd.rrd.wp.",
        ".rrd.rdd.rdd.pr.",
        ".rdd.ddd.ddd.rd.",
        "gggggggggggggggg",
        "ggsgggsgggggsggg",
        "................",
        "................",
        "................",
        "................",
    ], {"w": (150, 148, 160), "p": (104, 102, 114), "r": (70, 68, 80), "d": (38, 36, 44), "g": (60, 50, 70), "s": VIO})


def rune_aegis_icon():
    img = _icon_base((40, 30, 100), NIGHT)
    d = ImageDraw.Draw(img)
    d.ellipse((1, 1, 14, 14), outline=VIO + (255,))
    d.ellipse((2, 2, 13, 13), outline=(190, 150, 255, 255))
    return _grid(img, [
        "................",
        "................",
        "................",
        "......w.........",
        ".....w..........",
        "................",
        ".......pp.......",
        "......pRRp......",
        "......pRRp......",
        ".......pp.......",
        "................",
    ], {"w": (255, 255, 255), "p": PINK, "R": ROSE})


def chain_ward_icon():
    img = _icon_base((50, 20, 80), NIGHT)
    return _grid(img, [
        "................",
        "....oo.oo.oo....",
        "...o..o..o..o...",
        "..o..........o..",
        ".o.....pp.....o.",
        ".o....pRRp....o.",
        "o.....pRRp.....o",
        "o......pp......o",
        ".o............o.",
        ".o............o.",
        "..o..........o..",
        "...o..o..o..o...",
        "....oo.oo.oo....",
        "................",
    ], {"o": (200, 140, 255), "p": PINK, "R": ROSE}, 0, 1)


def counter_rune_icon():
    img = _icon_base((70, 20, 80), NIGHT)
    d = ImageDraw.Draw(img)
    d.ellipse((3, 3, 12, 12), outline=VIO + (255,))
    return _grid(img, [
        "w..............w",
        ".r............r.",
        "..r..........r..",
        "...r........r...",
        "....r..ww..r....",
        ".......wRw......",
        "......wRRw......",
        ".......ww.......",
        "....r......r....",
        "...r........r...",
        "..r..........r..",
        ".r............r.",
        "w..............w",
    ], {"w": PINK, "r": ROSE, "R": ROSE}, 0, 1)


def soul_link_icon():
    img = _icon_base((30, 60, 60), NIGHT)
    return _grid(img, [
        "................",
        "..mm........mm..",
        ".mMMm......mMMm.",
        ".mMMm......mMMm.",
        "..mm........mm..",
        "...o........o...",
        "....oo....oo....",
        "......oooo......",
        "................",
        "..pp........pp..",
        ".pppp......pppp.",
        ".pppp......pppp.",
        ".pppp......pppp.",
    ], {"m": MINTC, "M": (230, 255, 240), "o": PINK, "p": (110, 90, 140)}, 0, 1)


def haste_rune_icon():
    img = _icon_base((30, 60, 60), NIGHT)
    return _grid(img, [
        "................",
        ".........mm.....",
        "........mMm.....",
        ".......mMm......",
        "......mMMmmm....",
        ".....mMMMMMm....",
        "....mmmMMMm.....",
        "......mMMm......",
        ".....mMm........",
        "....mMm.........",
        "....mm..........",
        "................",
        "..pppppppppppp..",
        "................",
    ], {"m": MINTC, "M": (230, 255, 240), "p": PINK}, 0, 1)


def rune_beacon_icon():
    img = _icon_base((80, 30, 90), NIGHT, 8, 7)
    return _grid(img, [
        ".......w........",
        "......wpw.......",
        "......ppp.......",
        "...w..prp..w....",
        "..wp..rrr..pw...",
        "..pr..rrr..rp...",
        "..rr.rdddr.rr...",
        "..rd.ddddd.dr...",
        "...ddddddddd....",
        "................",
        ".vvvvvvvvvvvvv..",
        "..vv.......vv...",
    ], {"w": PINK, "p": (110, 108, 120), "r": (72, 70, 82), "d": (40, 38, 46), "v": VIO}, 0, 2)


def arcane_dome_icon():
    """The dome: a violet lattice over the ground, its runes red."""
    img = _icon_base((70, 14, 60), NIGHT, 8, 10)
    return _grid(img, [
        "................",
        "......vvvv......",
        "....vv.rr.vv....",
        "...v..r..r..v...",
        "..v.r..vv..r.v..",
        "..v..r....r..v..",
        ".v..v.r..r.v..v.",
        ".v.r..v..v..r.v.",
        ".v..r......r..v.",
        "dRdddRddddRdddR.",
        ".R.....R.....R..",
    ], {"v": VIO, "r": RUNE_RED, "d": DEEPV, "R": RUNE_RED}, 0, 2)


def sacrifice_icon():
    """Spider legs of rune-stone fanning out of a back, red at their claws."""
    img = _icon_base((60, 10, 40), NIGHT, 8, 8)
    return _grid(img, [
        "..r..........r..",
        "...s........s...",
        "r..s.s....s.s..r",
        ".s..s.s..s.s..s.",
        "..s..sVVVVs..s..",
        "...ss.VvvV.ss...",
        ".....sVvvVs.....",
        "...ss.VvvV.ss...",
        "..s..sVVVVs..s..",
        ".s..s......s..s.",
        "r..s........s..r",
        "...r........r...",
    ], {"s": (96, 92, 110), "V": VIO, "v": (60, 20, 90), "r": RUNE_RED}, 0, 2)


def judgement_portal_icon():
    """A portal on the void: a black hole in a violet ring, runes round it, smoke rising."""
    img = _icon_base((40, 8, 60), NIGHT)
    d = ImageDraw.Draw(img)
    d.ellipse((2, 3, 13, 14), fill=(6, 2, 10, 255), outline=VIO + (255,))
    d.arc((4, 5, 11, 12), 200, 470, fill=(120, 60, 200, 255))
    for x, y in ((1, 8), (14, 8), (7, 1), (8, 15), (3, 3), (12, 3)):
        img.putpixel((x, y), RUNE_RED + (255,))
    img.putpixel((7, 0), (120, 90, 140, 255))
    img.putpixel((9, 1), (120, 90, 140, 255))
    return img


def philosophers_stone_icon():
    """A violet sphere with rune-stones in it, red lightning round it."""
    img = _icon_base((60, 10, 50), NIGHT)
    return _grid(img, [
        "..r..........r..",
        "...r..VVVV..r...",
        "....VVvvvvVV....",
        "...VvsSvvsSvV...",
        "..rVvSSvvSSvVr..",
        "..VvvvvsSvvvvV..",
        "..VvsSvSSvsSvV..",
        "..VvSSvvvvSSvV..",
        "...VvvvsSvvvV...",
        "..r.VVvvvvVV.r..",
        ".r....VVVV....r.",
    ], {"V": VIO, "v": (70, 24, 110), "s": (88, 86, 98), "S": (130, 128, 140), "r": RUNE_RED}, 0, 2)


def paralysed_effect_icon():
    """18x18: red lightning round a figure that cannot move."""
    img = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    return _grid_any(img, [
        "..r...............",
        "...r.....oo....r..",
        "..r.....oSSo..r...",
        "...r....oSSo...r..",
        ".........oo.......",
        "......ooSSSSoo....",
        ".r...oSSSSSSSSo.r.",
        "..r..oSoSSSSoSo..r",
        ".r...oSooSSooSo.r.",
        ".........SS.......",
        "........oSSo......",
        ".......oS..So.....",
        "..r...oS....So..r.",
        "...r..oo....oo.r..",
    ], {"o": NIGHT, "S": (150, 140, 160), "r": RUNE_RED}, 0, 2)


def stone_price_effect_icon():
    """18x18: an eye closed under a red rune."""
    img = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    return _grid_any(img, [
        "........r.........",
        ".......rrr........",
        "........r.........",
        "......r.r.r.......",
        "..................",
        "...oooooooooooo...",
        "..oVVVVVVVVVVVVo..",
        ".oVVoooooooooVVVo.",
        "..oo.o.o.o.o.ooo..",
    ], {"o": NIGHT, "V": VIO, "r": RUNE_RED}, 0, 4)


def void_bound_effect_icon():
    """18x18: a black hole ringed with violet, a red rune in it."""
    img = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse((2, 2, 15, 15), fill=(6, 2, 10, 255), outline=VIO + (255,))
    d.arc((4, 4, 13, 13), 30, 300, fill=(110, 50, 180, 255))
    for y in range(6, 12):
        img.putpixel((8, y), RUNE_RED + (255,))
    img.putpixel((9, 7), RUNE_RED + (255,))
    img.putpixel((10, 8), RUNE_RED + (255,))
    return img


def script_texture():
    """512 x 128 band of runic writing: four rows of runes, tiling along its length (greyscale on black, additive)."""
    W, H = 2048, 512
    big = Image.new("L", (W, H), 0)
    d = ImageDraw.Draw(big)
    rng = random.Random(9090)
    rows = 4
    for row in range(rows):
        cy = (row + .5) * H / rows
        x = 30
        while x < W - 60:
            h = rng.uniform(70, 95)
            rune(d, x, cy, h, rng.randint(0, 99999), 11)
            x += h * rng.uniform(.62, .85)
            if rng.random() < .12:
                x += 40
    img = big.filter(ImageFilter.GaussianBlur(2)).resize((512, 128), Image.LANCZOS)
    rgb = Image.merge("RGB", [img] * 3)
    return bloom(rgb, 2, .9)


def smoke_texture():
    """64 x 64 puff of smoke: white, its alpha a soft cloud (drawn see-through, tinted by the renderer)."""
    n = 64
    img = Image.new("RGBA", (n, n))
    px = img.load()
    for y in range(n):
        for x in range(n):
            r = math.hypot(x + .5 - n / 2, y + .5 - n / 2) / (n / 2)
            cloud = .55 + .45 * fbm(x / 14, y / 14, 4, 4242)
            a = max(0.0, 1 - r) ** 1.4 * cloud
            px[x, y] = (255, 255, 255, int(min(1, a * 1.3) * 255))
    return img


def vortex_texture():
    """128 x 128 whirl: arms of light curling into the middle (greyscale on black, additive)."""
    n = 128
    img = Image.new("RGB", (n, n))
    px = img.load()
    for y in range(n):
        for x in range(n):
            dx, dy = (x + .5 - n / 2) / (n / 2), (y + .5 - n / 2) / (n / 2)
            r = math.hypot(dx, dy)
            if r > 1:
                continue
            a = math.atan2(dy, dx)
            arms = .5 + .5 * math.cos(3 * a + 7 * r)
            v = arms ** 3 * (1 - r) ** .6 * min(1, r * 3) + .25 * (1 - r) ** 4
            px[x, y] = (int(min(1, v) * 255),) * 3
    return img.convert("RGBA")


NEW_ICONS = (("rune_crows", rune_crows_icon), ("spectral_chains", spectral_chains_icon), ("rune_rupture", rune_rupture_icon),
             ("rune_aegis", rune_aegis_icon), ("chain_ward", chain_ward_icon), ("counter_rune", counter_rune_icon),
             ("soul_link", soul_link_icon), ("haste_rune", haste_rune_icon), ("rune_beacon", rune_beacon_icon),
             ("arcane_dome", arcane_dome_icon), ("sacrifice", sacrifice_icon), ("judgement_portal", judgement_portal_icon),
             ("philosophers_stone", philosophers_stone_icon))


def leg_texture(w=64, h=128):
    """The Sacrifice's legs, wrapped round them (U round, V along): plates of dark violet chitin, a ridge at each joint,
    lit as a rounded limb, thin red rune cracks running down them, violet specks (original art)."""
    import numpy as np
    rng = np.random.default_rng(9101)
    u = (np.arange(w) + .5) / w
    v = (np.arange(h) + .5) / h
    U, V = np.meshgrid(u, v)
    # Rounded: lit along one side of the limb, dark on the other
    shade = .35 + .65 * np.clip(np.cos((U - .3) * 2 * np.pi) * .5 + .5, 0, 1) ** 1.5
    seg = (V * 4) % 1
    ridge = np.exp(-((seg - .04) / .05) ** 2) + .6 * np.exp(-((seg - .96) / .03) ** 2)
    plate = .75 + .25 * np.sin(seg * np.pi)
    base = np.array((14, 6, 22), float)
    light = np.array((78, 44, 112), float)
    rgb = base + (light - base) * (shade * plate)[..., None]
    rgb = rgb * (1 - .55 * ridge[..., None]) + np.array((10, 4, 16)) * .55 * ridge[..., None]
    # A glossy streak
    rgb += np.array((150, 120, 190)) * (np.exp(-((U - .22) / .03) ** 2) * plate * .45)[..., None]
    # Red rune cracks: jagged lines down each plate
    img = np.zeros((h, w))
    for k in range(6):
        x = rng.random() * w
        y0 = rng.integers(0, 4) * h / 4 + 3
        for y in range(int(y0), int(y0 + h / 4 - 6)):
            x += rng.normal(0, .8)
            xi = int(x) % w
            img[y % h, xi] = .85
            img[y % h, (xi + 1) % w] = max(img[y % h, (xi + 1) % w], .3)
    rgb = rgb * (1 - img[..., None]) + np.array((225, 30, 50)) * img[..., None]
    specks = rng.random((h, w)) > .996
    rgb[specks] = (170, 110, 255)
    out = np.dstack([np.clip(rgb, 0, 255), np.full((h, w), 255)]).astype(np.uint8)
    from PIL import Image as _I
    return _I.fromarray(out, "RGBA")


def art_main():
    g.save(_crow(True), "textures/entity/rune/crow_up.png")
    g.save(_crow(False), "textures/entity/rune/crow_down.png")
    g.save(slash_texture(), "textures/entity/rune/slash.png")
    g.save(_alchemy(256, 4040), "textures/entity/rune/alchemy.png")
    g.save(mark_texture(), "textures/entity/rune/mark.png")
    g.save(dome_texture(), "textures/entity/rune/dome.png")
    g.save(band_texture(), "textures/entity/rune/band.png")
    g.save(fill_texture(), "textures/entity/rune/fill.png")
    g.save(script_texture(), "textures/entity/rune/script.png")
    g.save(smoke_texture(), "textures/entity/rune/smoke.png")
    g.save(vortex_texture(), "textures/entity/rune/vortex.png")
    g.save(leg_texture(), "textures/entity/rune/leg.png")
    g.save(paralysed_effect_icon(), "textures/mob_effect/paralysed.png")
    g.save(stone_price_effect_icon(), "textures/mob_effect/stone_price.png")
    g.save(void_bound_effect_icon(), "textures/mob_effect/void_bound.png")
    for name, icon in NEW_ICONS:
        g.save(icon(), f"textures/gui/spell_icons/{name}.png")


def main():
    g.save(glyph_sheet(), "textures/entity/rune/glyphs.png")
    g.save(ring_glow(), "textures/entity/rune/ring_glow.png")
    g.save(ring_carved(), "textures/entity/rune/ring_carved.png")
    g.save(tile_carved(), "textures/entity/rune/tile_carved.png")
    g.save(pulse(), "textures/entity/rune/pulse.png")
    g.save(glow(), "textures/entity/rune/glow.png")
    g.save(arc(), "textures/entity/rune/arc.png")
    g.save(curtain(), "textures/entity/rune/curtain.png")
    for name, icon in (("ward_rune", ward_rune_icon), ("mending_runestone", mending_runestone_icon), ("edge_rune", edge_rune_icon),
                       ("runic_path", runic_path_icon), ("runic_bulwark", runic_bulwark_icon), ("snare_rune", snare_rune_icon),
                       ("rune_shards", rune_shards_icon), ("petrifying_rune", petrifying_rune_icon),
                       ("menhir_surge", menhir_surge_icon), ("circle_of_elders", circle_of_elders_icon)):
        g.save(icon(), f"textures/gui/spell_icons/{name}.png")
    g.save(petrified_effect_icon(), "textures/mob_effect/petrified.png")
    g.save(rune_edge_effect_icon(), "textures/mob_effect/rune_edge.png")
    g.save(affinity_ring_rune(), "textures/item/affinity_ring_rune.png")
    g.save(elder_rune_codex_icon(), "textures/item/elder_rune_codex.png")
    g.save(elder_rune_codex_model_texture(), "textures/item/elder_rune_codex_3d.png")
    g.write_json("models/item/affinity_ring_rune.json", {"parent": "item/generated", "textures": {"layer0": "arcanes_oublies:item/affinity_ring_rune"}})
    g.book_models("elder_rune_codex")
    art_main()
