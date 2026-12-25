#!/usr/bin/env python3
"""Wood Magic art: the bark, vine, leaf, cut log end, split wood, leaves, moss, earth and amber textures the spells
are drawn with (16 pixels to the block, as the game's own), the spell icons, the Sylvan Codex
(icon and 3D book texture) and its affinity ring.

Called by gen_assets.py (run that one). Oak bark, spring-green leaves, the life in the wood glowing green. The bark, the cut end and the split wood are in
Minecraft's plain blocky style (16 x 16 pixels), drawn here. Original art.
"""
import math

import numpy as np
from PIL import Image, ImageDraw

import gen_assets as g
from bone_assets import _noise

BARK_DARK = (52, 34, 20)
BARK = (104, 72, 44)
BARK_LIGHT = (146, 106, 66)
BARK_HIGH = (184, 142, 96)
WOOD_PALE = (214, 178, 122)
OUTLINE = (30, 20, 12)
LEAF_DARK = (46, 104, 28)
LEAF = (98, 176, 52)
LEAF_LIGHT = (164, 226, 96)
LIFE = (143, 224, 74)
LIFE_CORE = (228, 255, 176)
PINK = (242, 166, 216)
NIGHT = (8, 18, 8)


def _ramp(t, stops):
    stops = np.array(stops, float)
    tt = np.clip(t, 0, 1) * (len(stops) - 1)
    i = np.minimum(tt.astype(int), len(stops) - 2)
    f = (tt - i)[..., None]
    return stops[i] * (1 - f) + stops[i + 1] * f


def bark_texture():
    """16 x 16, u round the wood, v along it, in Minecraft's plain blocky style (like a log's side): vertical streaks of
    browns running along the wood in runs of a few pixels, a darker groove here and there. Drawn here, not copied."""
    rnd = np.random.default_rng(21)
    tones = [(58, 42, 24), (80, 60, 34), (104, 82, 50), (126, 100, 62)]
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        base = rnd.integers(1, 3)
        y = 0
        while y < 16:
            run = int(rnd.integers(2, 6))
            k = int(np.clip(base + rnd.integers(-1, 2), 0, 3))
            if x % 4 == 1 and rnd.random() < .5:
                k = 0
            for yy in range(y, min(16, y + run)):
                img.putpixel((x, yy), tones[k] + (255,))
            y += run
    return img


def vine_texture():
    """16 x 16, u round the stem, v along it, in Minecraft's blocky style: streaks of green a pixel or two wide, a brown
    node now and then. Drawn here."""
    rnd = np.random.default_rng(31)
    tones = [(38, 74, 26), (56, 104, 34), (76, 134, 44), (104, 166, 58)]
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        base = [1, 2, 3, 1, 0, 2, 3, 2, 1, 2, 0, 1, 3, 2, 1, 0][x]
        y = 0
        while y < 16:
            run = int(rnd.integers(2, 5))
            k = int(np.clip(base + rnd.integers(-1, 2) * (rnd.random() < .5), 0, 3))
            for yy in range(y, min(16, y + run)):
                img.putpixel((x, yy), tones[k] + (255,))
            y += run
    for y in (4, 12):
        for x in range(16):
            if rnd.random() < .7:
                img.putpixel((x, y), ((92, 74, 40) if rnd.random() < .5 else (48, 82, 28)) + (255,))
    return img


def _pixels(rows, palette):
    """A picture from rows of letters, each letter a colour (a dot: nothing)."""
    img = Image.new("RGBA", (len(rows[0]), len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                c = palette[ch]
                img.putpixel((x, y), c if len(c) == 4 else c + (255,))
    return img


def leaf_texture():
    """An 8 x 8 leaf as pixel art, pale (it is tinted in game): a point, a vein down its middle, a darker rim."""
    return _pixels(["...ab...", "..accb..", ".accvcb.", ".acvccb.", ".accvcb.", "..avcb..", "...vb...", "...d...."],
                   {"a": (226, 226, 226), "b": (150, 150, 150), "c": (198, 198, 198), "v": (244, 244, 244), "d": (120, 104, 80)})


def blossom_texture():
    """An 8 x 8 azalea blossom seen from the front: five pink petals, a yellow heart."""
    return _pixels(["..lp.p..", ".lppppd.", ".ppdpppd", "lppyodp.", "ppdoyppd", ".ppppdp.", ".dpd.ppd", "..d..d.."],
                   {"l": (255, 214, 240), "p": (244, 156, 214), "d": (206, 98, 170), "y": (255, 232, 120), "o": (240, 178, 60)})


def _foliage(seed, tones, holes, spots=None, spot=None):
    """A block of leaves, 16 x 16, holes in it: small clumps lit from above, as the game draws its leaves."""
    rnd = np.random.default_rng(seed)
    a = np.zeros((16, 16), int) + 1
    for _ in range(26):
        x, y = rnd.integers(0, 16, 2)
        for dx, dy, k in ((0, 0, 3), (1, 0, 2), (-1, 0, 2), (0, 1, 1), (1, 1, 0), (-1, 1, 1), (0, -1, 3)):
            if rnd.random() < .85:
                a[(y + dy) % 16, (x + dx) % 16] = k
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            if a[y, x] == 0 and rnd.random() < holes or rnd.random() < holes * .12:
                continue
            c = tones[a[y, x]]
            j = int(rnd.integers(-6, 7))
            img.putpixel((x, y), tuple(int(np.clip(v + j, 0, 255)) for v in c) + (255,))
    if spots:
        for x, y in spots:
            for dx, dy, k in ((0, 0, 3), (1, 0, 1), (-1, 0, 1), (0, 1, 0), (0, -1, 2), (1, 1, 0), (-1, -1, 2)):
                img.putpixel(((x + dx) % 16, (y + dy) % 16), spot[k] + (255,))
    return img


GREENS = [(34, 62, 24), (58, 102, 34), (84, 138, 46), (122, 178, 64)]


def leaves_texture():
    return _foliage(61, GREENS, .8)


def leaves_bloom_texture():
    """The same leaves in flower: clusters of pink."""
    return _foliage(62, GREENS, .7, [(3, 3), (11, 6), (5, 11), (13, 13)], [(196, 92, 160), (236, 138, 204), (255, 206, 236), (255, 236, 150)])


def leaves_dry_texture():
    """The same leaves in autumn: rust, amber and gold."""
    return _foliage(63, [(96, 40, 14), (164, 74, 22), (214, 122, 34), (244, 180, 62)], .8)


def moss_texture():
    """16 x 16 moss: soft clumps of greens. Repeats."""
    img = _foliage(64, [(58, 82, 28), (78, 106, 36), (96, 128, 44), (124, 156, 60)], 0)
    return img


def moss_fringe_texture():
    """Moss hanging over an edge: 16 x 16, thick along its top, ragged below it. Repeats along u."""
    rnd = np.random.default_rng(65)
    img = moss_texture()
    drop = [5, 6, 4, 3, 5, 8, 6, 4, 3, 4, 7, 9, 6, 4, 5, 3]
    for x in range(16):
        for y in range(16):
            if y >= drop[x]:
                img.putpixel((x, y), (0, 0, 0, 0))
            elif y == drop[x] - 1:
                img.putpixel((x, y), (48, 70, 24, 255) if rnd.random() < .7 else (110, 140, 52, 255))
    return img


def soil_texture():
    """16 x 16 earth torn up: browns, a pebble, a root hair."""
    rnd = np.random.default_rng(66)
    tones = [(88, 60, 40), (112, 78, 52), (134, 96, 66), (150, 112, 82)]
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), tones[int(rnd.choice([0, 1, 1, 2, 2, 3]))] + (255,))
    for x, y in ((3, 4), (4, 4), (11, 10), (12, 10), (12, 11)):
        img.putpixel((x, y), (138, 134, 128, 255))
    return img


def glade_texture():
    """64 x 64 (four blocks): what grows where the magic touches the ground: a patch of moss with a ragged edge, tufts of
    grass, clover and small flowers."""
    rnd = np.random.default_rng(67)
    S = 64
    noise = _noise(S, S, (9, 9), 68) * .6 + _noise(S, S, (22, 22), 69) * .4
    yy, xx = np.mgrid[0:S, 0:S]
    d = np.hypot(xx - S / 2 + .5, yy - S / 2 + .5) / (S / 2)
    body = d + (noise - .5) * .75 < .72
    tones = [(62, 92, 30), (80, 116, 38), (98, 138, 46), (122, 162, 60), (152, 190, 80)]
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    for y in range(S):
        for x in range(S):
            if body[y, x]:
                k = int(np.clip(noise[y, x] * 6 - 1 + rnd.integers(-1, 2) * .7, 0, 4))
                img.putpixel((x, y), tones[k] + (255,))
            elif d[y, x] < .95 and rnd.random() < .05:
                img.putpixel((x, y), tones[int(rnd.integers(0, 4))] + (255,))
    # A darker rim, so that it lies on the ground
    a = np.array(img)[..., 3] > 0
    for y in range(1, S - 1):
        for x in range(1, S - 1):
            if a[y, x] and not (a[y + 1, x] and a[y, x + 1] and a[y - 1, x] and a[y, x - 1]):
                img.putpixel((x, y), (46, 68, 24, 255))
    for _ in range(17):
        an, r = rnd.random() * math.tau, math.sqrt(rnd.random()) * S * .30
        x, y = int(S / 2 + math.cos(an) * r), int(S / 2 + math.sin(an) * r)
        kind = rnd.random()
        c, heart = (((244, 156, 214), (255, 232, 120)) if kind < .45 else ((250, 250, 244), (250, 206, 70)) if kind < .8 else ((150, 190, 255), (255, 255, 255)))
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            img.putpixel((x + dx, y + dy), c + (255,))
        img.putpixel((x, y), heart + (255,))
    return img


def sap_texture():
    """16 x 16, see-through: the life in the wood showing through cracks of the bark, a pixel wide (drawn at full light)."""
    rnd = np.random.default_rng(70)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for x0 in (3, 10, 14):
        x = x0
        for y in range(16):
            if rnd.random() < .82:
                img.putpixel((x % 16, y), ((214, 255, 150) if rnd.random() < .4 else (124, 206, 62)) + (255,))
            if rnd.random() < .3:
                x += int(rnd.choice([-1, 1]))
                img.putpixel((x % 16, y), (84, 150, 40, 255))
    return img


def ring_texture():
    """96 x 96, see-through: a ring of light in pixels, small leaves standing round it."""
    S = 96
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    yy, xx = np.mgrid[0:S, 0:S]
    d = np.hypot(xx - S / 2 + .5, yy - S / 2 + .5)
    a = np.arctan2(yy - S / 2 + .5, xx - S / 2 + .5)
    for y in range(S):
        for x in range(S):
            if 38.6 < d[y, x] < 40.2 or 28.6 < d[y, x] < 29.7 and int(a[y, x] / math.tau * 48) % 3:
                img.putpixel((x, y), (150, 220, 80, 255))
    for k in range(16):
        an = k * math.tau / 16
        for r in range(31, 38):
            w = [0, 1, 2, 2, 1, 1, 0][r - 31]
            for o in range(-w, w + 1):
                x, y = S / 2 + math.cos(an) * r - math.sin(an) * o, S / 2 + math.sin(an) * r + math.cos(an) * o
                img.putpixel((int(x), int(y)), ((210, 255, 150) if o == 0 else (96, 170, 50)) + (255,))
    return img


def log_end_texture():
    """16 x 16 cut end of a log, in Minecraft's plain blocky style (like a log's top): square rings of pale and darker
    wood round the heart, a rim of bark. Drawn here, not copied."""
    rnd = np.random.default_rng(41)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            ring = max(abs(x - 7.5), abs(y - 7.5))
            if ring > 6.5:
                c = (80, 60, 34) if (x + y + int(rnd.integers(0, 2))) % 3 else (58, 42, 24)
            elif int(ring) % 2:
                c = (150, 116, 70)
            else:
                c = (184, 148, 94)
            if ring < 1:
                c = (128, 98, 58)
            img.putpixel((x, y), c + (255,))
    return img


def grain_texture():
    """16 x 16 pale split wood (tinted in game for each wood), in Minecraft's plain blocky style (like a plank): its
    grain in lines along v, a few darker pixels. Drawn here, not copied."""
    rnd = np.random.default_rng(51)
    tones = [(196, 180, 150), (222, 208, 180), (240, 230, 208)]
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        k = 0 if x % 4 == 0 else int(rnd.integers(1, 3))
        for y in range(16):
            kk = k if rnd.random() > .12 else max(0, k - 1)
            img.putpixel((x, y), tones[kk] + (255,))
    return img


def amber_texture():
    """16 x 16 amber as pixel art (see-through in game): warm golds in slanting bands, little bubbles. Repeats."""
    rnd = np.random.default_rng(91)
    tones = [(196, 112, 30), (224, 146, 44), (244, 178, 66), (255, 208, 104)]
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            band = ((x + 2 * y) // 4) % 4
            k = [1, 2, 3, 2][band] - (1 if rnd.random() < .18 else 0)
            img.putpixel((x, y), tones[k] + (255,))
    for x, y in ((3, 5), (11, 2), (8, 11), (13, 13)):
        img.putpixel((x, y), (255, 248, 214, 255))
        img.putpixel((x + 1, y), (255, 232, 160, 255))
        img.putpixel((x, y + 1), (206, 126, 40, 255))
    return img


def strand_texture():
    """16 x 16, two strands of vine hanging, small leaves on either side of each, a pink bud. Repeats along v."""
    rnd = np.random.default_rng(95)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for x0, o in ((4, 0), (11, 2)):
        for y in range(16):
            x = x0 + (1 if (y // 4) % 2 else 0)
            img.putpixel((x, y), (56, 92, 32, 255))
            if (y + o) % 4 < 2:
                side = -1 if ((y + o) // 4) % 2 else 1
                for i in (1, 2):
                    img.putpixel((x + side * i, y), GREENS[3 if (y + o) % 4 == 0 else 2] + (255,))
                if (y + o) % 4 == 0:
                    img.putpixel((x + side * 3, y), GREENS[1] + (255,))
    for x, y in ((3, 14), (13, 7)):
        img.putpixel((x, y), (244, 156, 214, 255))
        img.putpixel((x, (y + 1) % 16), (206, 98, 170, 255))
    return img


def heart_texture():
    """16 x 16: the heart of the great tree, wood turned to light: greens and golds in clumps."""
    return _foliage(96, [(92, 168, 48), (143, 224, 74), (190, 246, 116), (240, 255, 196)], 0)


def gust_texture():
    """64 x 64 (four blocks): wind as pixel art, white and see-through (tinted in game): dashes a pixel or two high, long
    and short, running round; thicker in bands. Repeats."""
    rnd = np.random.default_rng(94)
    S = 64
    a = np.zeros((S, S))
    for _ in range(150):
        y, x, n = int(rnd.integers(0, S)), int(rnd.integers(0, S)), int(rnd.integers(5, 26))
        k = rnd.uniform(.25, .8) * (.5 + .5 * math.sin(y / S * math.tau * 3) ** 2)
        for i in range(n):
            fade = min(1, i / 3 + .3, (n - i) / 3)
            a[y, (x + i) % S] = max(a[y, (x + i) % S], round(k * fade * 5) / 5)
    img = np.zeros((S, S, 4), np.uint8)
    img[..., :3] = 255
    img[..., 3] = (a * 255).astype(np.uint8)
    return Image.fromarray(img, "RGBA")


# ------------------------------------------------------------------------------------------------------- the icons


def _icon(draw, cx=.5, cy=.5):
    return g.painted(64, draw, (cx, cy, (34, 66, 26), NIGHT), 16)


def _rgba(c, a=255):
    return tuple(c) + (a,)


def _log(d, S, x0, y0, x1, y1, w, ring=True):
    """A log lying from (x0, y0) to (x1, y1), {w} thick, its cut end showing rings."""
    W = max(2, int(w * S))
    d.line((x0 * S, y0 * S, x1 * S, y1 * S), fill=_rgba(BARK), width=W)
    dx, dy = x1 - x0, y1 - y0
    L = math.hypot(dx, dy) or 1
    nx, ny = -dy / L, dx / L
    d.line(((x0 + nx * w * .25) * S, (y0 + ny * w * .25) * S, (x1 + nx * w * .25) * S, (y1 + ny * w * .25) * S), fill=_rgba(BARK_LIGHT), width=max(1, W // 4))
    d.line(((x0 - nx * w * .3) * S, (y0 - ny * w * .3) * S, (x1 - nx * w * .3) * S, (y1 - ny * w * .3) * S), fill=_rgba(BARK_DARK), width=max(1, W // 5))
    if ring:
        r = w * .55
        d.ellipse(((x1 - r) * S, (y1 - r) * S, (x1 + r) * S, (y1 + r) * S), fill=_rgba(WOOD_PALE), outline=_rgba(BARK_DARK), width=max(1, S // 48))
        d.ellipse(((x1 - r * .55) * S, (y1 - r * .55) * S, (x1 + r * .55) * S, (y1 + r * .55) * S), outline=_rgba(BARK_LIGHT), width=max(1, S // 64))


def _leaf(d, S, x, y, size, angle, color=LEAF):
    ca, sa = math.cos(angle), math.sin(angle)
    pts = []
    for k in range(9):
        t = k / 8
        wdt = .4 * math.sin(math.pi * t)
        pts.append((t, wdt))
    pts += [(t, -wdt) for t, wdt in reversed(pts)]
    poly = [((x + (px * ca - py * sa) * size) * S, (y + (px * sa + py * ca) * size) * S) for px, py in pts]
    d.polygon(poly, fill=_rgba(color), outline=_rgba(g.lerp(color, OUTLINE, .5)))
    d.line((x * S, y * S, (x + ca * size * .9) * S, (y + sa * size * .9) * S), fill=_rgba(g.lerp(color, OUTLINE, .3)), width=max(1, S // 64))


def _crown(d, S, cx, cy, r, seed, pink=True):
    rnd = np.random.default_rng(seed)
    for k in range(9):
        a = rnd.random() * math.tau
        rr = r * (.35 + .4 * rnd.random())
        x, y = cx + math.cos(a) * rr * .8, cy + math.sin(a) * rr * .6
        q = r * (.45 + .25 * rnd.random())
        col = g.lerp(LEAF_DARK, LEAF_LIGHT, rnd.random())
        d.ellipse(((x - q) * S, (y - q) * S, (x + q) * S, (y + q) * S), fill=_rgba(col), outline=_rgba(LEAF_DARK))
    if pink:
        for k in range(4):
            a = rnd.random() * math.tau
            x, y = cx + math.cos(a) * r * .5, cy + math.sin(a) * r * .35
            q = r * .1
            d.ellipse(((x - q) * S, (y - q) * S, (x + q) * S, (y + q) * S), fill=_rgba(PINK))


def _ground(d, S, y=.86):
    d.rectangle((0, y * S, S, S), fill=(34, 26, 14, 255))
    d.line((0, y * S, S, y * S), fill=_rgba(LIFE), width=max(1, S // 32))


def _thorny(d, S, pts, w):
    d.line([(x * S, y * S) for x, y in pts], fill=_rgba((72, 140, 40)), width=max(2, int(w * S)), joint="curve")
    for i in range(1, len(pts) - 1, 2):
        x, y = pts[i]
        d.polygon([((x - .015) * S, y * S), ((x + .015) * S, y * S), ((x + .02) * S, (y - .06) * S)], fill=_rgba((110, 82, 54)))


def _rings(d, S, cx, cy, r):
    d.ellipse(((cx - r) * S, (cy - r) * S, (cx + r) * S, (cy + r) * S), fill=_rgba(WOOD_PALE), outline=_rgba(BARK_DARK), width=max(1, S // 32))
    for k in (.72, .48, .25):
        d.ellipse(((cx - r * k) * S, (cy - r * k) * S, (cx + r * k) * S, (cy + r * k) * S), outline=_rgba(BARK_LIGHT), width=max(1, S // 64))


def log_hurl_icon():
    def draw(d, img, S):
        _ground(d, S, .84)
        for k in range(4):
            y = .5 + k * .08
            d.line((.04 * S, y * S, (.24 + .05 * k) * S, y * S), fill=_rgba(WOOD_PALE, 110 + 30 * k), width=max(1, S // 28))
        # A log rolling towards the viewer's right: its body and its ringed end
        d.rounded_rectangle((.3 * S, .44 * S, .84 * S, .82 * S), radius=S // 8, fill=_rgba(BARK), outline=_rgba(BARK_DARK), width=max(1, S // 40))
        for x in (.42, .56, .7):
            d.line((x * S, .46 * S, (x - .03) * S, .8 * S), fill=_rgba(BARK_DARK), width=max(1, S // 48))
        d.line((.36 * S, .52 * S, .8 * S, .5 * S), fill=_rgba(LEAF), width=max(1, S // 40))
        _rings(d, S, .78, .63, .19)
        for x in (.36, .55):
            d.ellipse(((x - .03) * S, .86 * S, (x + .05) * S, .92 * S), fill=_rgba((110, 90, 70)))
    return _icon(draw, .6, .55)


def vine_lash_icon():
    def draw(d, img, S):
        pts = [(.12 + .76 * t, .82 - .62 * t + .1 * math.sin(t * math.pi * 3)) for t in [k / 14 for k in range(15)]]
        _thorny(d, S, pts, .05)
        for i in (3, 7, 11):
            x, y = pts[i]
            _leaf(d, S, x, y, .11, -1.2 + i * .4, LEAF_LIGHT if i % 2 else LEAF)
        # The catch: coils round a figure
        d.ellipse((.74 * S, .08 * S, .9 * S, .22 * S), fill=(150, 110, 110, 255))
        d.rectangle((.77 * S, .2 * S, .87 * S, .42 * S), fill=(130, 96, 96, 255))
        for k in range(3):
            y = .24 + k * .06
            d.arc((.72 * S, (y - .03) * S, .92 * S, (y + .04) * S), 0, 180, fill=_rgba((72, 140, 40)), width=max(1, S // 24))
    return _icon(draw, .5, .5)


def ring_saw_icon():
    def draw(d, img, S):
        d.arc((.04 * S, .1 * S, .9 * S, .96 * S), 120, 230, fill=_rgba(LIFE, 160), width=max(1, S // 32))
        cx, cy, r = .56, .48, .3
        for k in range(14):
            a = k * math.tau / 14
            b = a - .4
            d.polygon([((cx + math.cos(a - .14) * r) * S, (cy + math.sin(a - .14) * r) * S), ((cx + math.cos(a + .14) * r) * S, (cy + math.sin(a + .14) * r) * S),
                       ((cx + math.cos(b) * (r + .12)) * S, (cy + math.sin(b) * (r + .12)) * S)], fill=_rgba((94, 58, 38)))
        d.ellipse(((cx - r) * S, (cy - r) * S, (cx + r) * S, (cy + r) * S), fill=_rgba(BARK), outline=_rgba(BARK_DARK))
        _rings(d, S, cx, cy, r * .86)
        g.glow_spot(img, cx * S, cy * S, S * .06, LIFE, 1.2)
    return _icon(draw, .5, .5)


def splinter_storm_icon():
    def draw(d, img, S):
        d.ellipse((.2 * S, .84 * S, .8 * S, .96 * S), fill=(120, 100, 76, 180))
        for k in range(5):
            y = .18 + k * .15
            w = .38 - k * .06
            d.arc(((.5 - w) * S, (y - .04) * S, (.5 + w) * S, (y + .05) * S), 200, 520, fill=(216, 196, 160, 170), width=max(1, S // 40))
        rnd = np.random.default_rng(5)
        for k in range(26):
            t = rnd.random()
            w = .38 - t * .3
            a = rnd.random() * math.tau
            x, y = .5 + math.cos(a) * w * (1 - .7 * t + .6), .2 + t * .66
            x = .5 + (x - .5) * .9
            col = [(244, 234, 210), (232, 196, 140), (154, 112, 72), (192, 138, 88)][k % 4]
            if k % 3 == 0:
                d.arc(((x - .04) * S, (y - .03) * S, (x + .04) * S, (y + .03) * S), 0, 300, fill=_rgba(col), width=max(1, S // 40))
            else:
                dx, dy = math.cos(a + k) * .04, math.sin(a + k) * .025
                d.line(((x - dx) * S, (y - dy) * S, (x + dx) * S, (y + dy) * S), fill=_rgba(col), width=max(1, S // 28))
    return _icon(draw, .5, .5)


def amber_prison_icon():
    def draw(d, img, S):
        _ground(d, S, .88)
        d.ellipse((.2 * S, .82 * S, .8 * S, .94 * S), fill=(220, 140, 40, 200))
        d.ellipse((.42 * S, .26 * S, .58 * S, .42 * S), fill=(140, 100, 100, 255))
        d.rectangle((.44 * S, .4 * S, .56 * S, .84 * S), fill=(120, 88, 88, 255))
        amber = Image.new("RGBA", img.size, (0, 0, 0, 0))
        ad = ImageDraw.Draw(amber)
        ad.ellipse((.2 * S, .14 * S, .8 * S, .9 * S), fill=(236, 150, 34, 150), outline=(255, 214, 120, 230), width=max(1, S // 32))
        ad.ellipse((.28 * S, .2 * S, .42 * S, .4 * S), fill=(255, 236, 180, 110))
        img.alpha_composite(amber)
        d2 = ImageDraw.Draw(img)
        for x, y in ((.3, .62), (.68, .5), (.62, .76)):
            d2.ellipse(((x - .02) * S, (y - .02) * S, (x + .02) * S, (y + .02) * S), fill=(255, 246, 220, 255))
    return _icon(draw, .5, .55)


def grasping_roots_icon():
    def draw(d, img, S):
        _ground(d, S, .88)
        d.ellipse((.4 * S, .26 * S, .6 * S, .44 * S), fill=(140, 100, 100, 255))
        d.rectangle((.42 * S, .42 * S, .58 * S, .86 * S), fill=(120, 86, 86, 255))
        for k in range(3):
            pts = []
            for i in range(14):
                t = i / 13
                a = k * 2.1 + t * 7
                pts.append((.5 + math.cos(a) * (.16 - .03 * t), .88 - t * .5 + math.sin(a) * .03))
            d.line([(x * S, y * S) for x, y in pts], fill=_rgba(BARK_LIGHT if k == 1 else BARK), width=max(2, S // 16), joint="curve")
    return _icon(draw, .5, .6)


def seed_pods_icon():
    def draw(d, img, S):
        for k, (x, y) in enumerate(((.22, .62), (.5, .36), (.78, .6))):
            d.arc(((x - .25) * S, (y - .05) * S, (x + .05) * S, (y + .4) * S), 200, 290, fill=_rgba(LIFE, 140), width=max(1, S // 40))
            d.ellipse(((x - .1) * S, (y - .06) * S, (x + .1) * S, (y + .18) * S), fill=_rgba(WOOD_PALE), outline=_rgba(BARK_DARK))
            d.chord(((x - .12) * S, (y - .1) * S, (x + .12) * S, (y + .08) * S), 180, 360, fill=_rgba(BARK), outline=_rgba(BARK_DARK))
            d.line((x * S, (y - .1) * S, (x + .03) * S, (y - .16) * S), fill=_rgba(BARK_DARK), width=max(1, S // 40))
            d.line((x * S, (y + .0) * S, x * S, (y + .16) * S), fill=_rgba(LIFE_CORE), width=max(1, S // 40))
    return _icon(draw, .5, .5)


def bramble_hedge_icon():
    def draw(d, img, S):
        _ground(d, S, .84)
        for k in range(5):
            x0 = .05 + k * .2
            pts = [(x0 + t * .32, .86 - math.sin(t * math.pi) * (.42 + .1 * (k % 2))) for t in [i / 10 for i in range(11)]]
            _thorny(d, S, pts, .045)
        for x, y in ((.28, .5), (.62, .46), (.86, .56)):
            d.ellipse(((x - .035) * S, (y - .035) * S, (x + .035) * S, (y + .035) * S), fill=_rgba(PINK))
    return _icon(draw, .5, .7)


def wood_guardian_icon():
    def draw(d, img, S):
        d.rounded_rectangle((.26 * S, .34 * S, .74 * S, .96 * S), radius=S // 10, fill=_rgba(BARK), outline=_rgba(BARK_DARK), width=max(1, S // 40))
        for x in (.34, .5, .64):
            d.line((x * S, .72 * S, (x + .02) * S, .94 * S), fill=_rgba(BARK_DARK), width=max(1, S // 40))
        _crown(d, S, .5, .2, .2, 9)
        # Deep sockets, green eyes glowing in them
        for s in (-1, 1):
            ex, ey = .5 + s * .12, .52
            d.ellipse(((ex - .08) * S, (ey - .06) * S, (ex + .08) * S, (ey + .06) * S), fill=_rgba(BARK_DARK))
            g.glow_spot(img, ex * S, ey * S, S * .1, LIFE, 1.6)
            d.ellipse(((ex - .045) * S, (ey - .03) * S, (ex + .045) * S, (ey + .03) * S), fill=_rgba(LIFE_CORE))
        d.line((.38 * S, .68 * S, .62 * S, .7 * S), fill=_rgba(BARK_DARK), width=max(1, S // 28))
        for k in range(5):
            x = .4 + k * .05
            d.line((x * S, .7 * S, (x - .01) * S, (.82 + .04 * (k % 2)) * S), fill=_rgba(LEAF), width=max(1, S // 40))
    return _icon(draw, .5, .5)


def world_tree_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, S * .5, (40, 90, 20), 1)
        _ground(d, S, .9)
        for k in range(7):
            a = math.pi * (.08 + .84 * k / 6)
            d.line((.5 * S, .84 * S, (.5 - math.cos(a) * .47) * S, (.93 + math.sin(a) * .02) * S), fill=_rgba(BARK), width=max(2, S // 22))
        for s in (-1, 0, 1):
            d.line(((.5 + s * .07) * S, .92 * S, (.5 - s * .05) * S, .36 * S), fill=_rgba(BARK if s else BARK_LIGHT), width=max(2, S // 10))
        for k in range(5):
            a = math.pi * (1.1 + .8 * k / 4)
            d.line((.5 * S, .42 * S, (.5 + math.cos(a) * .34) * S, (.34 + math.sin(a) * .14) * S), fill=_rgba(BARK), width=max(1, S // 20))
        _crown(d, S, .5, .2, .3, 11)
        for x in (.18, .82):
            _crown(d, S, x, .3, .13, 12 + int(x * 10))
        g.glow_spot(img, .5 * S, .7 * S, S * .1, LIFE, 1.5)
    return _icon(draw, .5, .4)


ICONS = (("log_hurl", log_hurl_icon), ("grasping_roots", grasping_roots_icon), ("seed_pods", seed_pods_icon),
         ("bramble_hedge", bramble_hedge_icon), ("vine_lash", vine_lash_icon), ("ring_saw", ring_saw_icon),
         ("splinter_storm", splinter_storm_icon), ("amber_prison", amber_prison_icon), ("wood_guardian", wood_guardian_icon),
         ("world_tree", world_tree_icon))


# --------------------------------------------------------------------------------------------------- the spellbook


def affinity_ring_wood():
    return g.from_grid([
        "................",
        "......oooo......",
        ".....oxGGxo.....",
        ".....oGCCGo.....",
        "....oooooooo....",
        "...ohllllbbso...",
        "..ohlo....obso..",
        "..olo......oso..",
        "..ovo......oso..",
        "..olo......ovo..",
        "..obso....osso..",
        "...obbvbbssso...",
        "....oooooooo....",
        "................",
        "................",
        "................",
    ], {"o": OUTLINE, "h": BARK_HIGH, "l": BARK_LIGHT, "b": BARK, "s": BARK_DARK, "v": LEAF,
        "G": LIFE, "C": LIFE_CORE, "x": LEAF_DARK})


def main():
    g.save(bark_texture(), "textures/entity/wood/bark.png")
    g.save(vine_texture(), "textures/entity/wood/vine.png")
    g.save(leaf_texture(), "textures/entity/wood/leaf.png")
    for name, art in (("blossom", blossom_texture), ("leaves", leaves_texture), ("leaves_bloom", leaves_bloom_texture), ("leaves_dry", leaves_dry_texture), ("moss", moss_texture),
                      ("moss_fringe", moss_fringe_texture), ("soil", soil_texture), ("glade", glade_texture), ("sap", sap_texture), ("ring", ring_texture), ("gust", gust_texture), ("strand", strand_texture), ("heart", heart_texture)):
        g.save(art(), f"textures/entity/wood/{name}.png")
    g.save(log_end_texture(), "textures/entity/wood/log_end.png")
    g.save(grain_texture(), "textures/entity/wood/grain.png")
    g.save(amber_texture(), "textures/entity/wood/amber.png")
    for name, icon in ICONS:
        g.save(icon(), f"textures/gui/spell_icons/{name}.png")
    g.save(affinity_ring_wood(), "textures/item/affinity_ring_wood.png")
    g.write_json("models/item/affinity_ring_wood.json", {"parent": "item/generated", "textures": {"layer0": "arcanes_oublies:item/affinity_ring_wood"}})
    g.book_models("sylvan_codex")


if __name__ == "__main__":
    main()
