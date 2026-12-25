#!/usr/bin/env python3
"""Ice magic, the White Silence: its spells' icons, its codex and ring, the pixel textures its scenes are built with (sixteen pixels to the block). Original drawings.

Called by gen_assets.py (run that one). White, silver and cyan; one warm thing only, the ember of Heat Debt.
"""
import math

import numpy as np
from PIL import Image, ImageDraw

import codex_kit as ck
import gen_assets as g

WHITE, SILVER, CYAN, DEEP, NIGHT = (248, 253, 255, 255), (186, 204, 220, 255), (112, 220, 255, 255), (28, 92, 168, 255), (10, 28, 58, 255)
EMBER, HOT = (255, 122, 72, 255), (255, 214, 140, 255)
LIGHT, DARK = (92, 150, 196), (18, 44, 86)


# ---------------------------------------------------------------- textures
#
# The jeweller of the cold: all is built on six; a sapphire heart, a glacier's body, white rime on the edges that catch the light, and one accent, lilac, seldom.

SNOW_C, PALE, AQUA, GLACIER, SAPPHIRE, ABYSS, LILAC = (255, 255, 255), (226, 243, 255), (168, 222, 248), (104, 178, 232), (48, 110, 204), (24, 62, 142), (222, 208, 255)


def _tones(k, stops):
    """The colour at each of {@code k} (0 to 1) along {@code stops}, in as many flat tones as there are stops (pixel art, no gradients)."""
    k = np.clip((np.asarray(k) * len(stops)).astype(int), 0, len(stops) - 1)
    return np.asarray(stops, np.float64)[k]


def _cells(S, n, seed):
    """Broken ice that repeats: for each pixel, which of {@code n} plates it is of and how far from the nearest crack."""
    rnd = np.random.default_rng(seed)
    pts = rnd.uniform(0, S, (n, 2))
    y, x = np.mgrid[0:S, 0:S] + .5
    d = np.full((n, S, S), 1e9)
    for i, (px, py) in enumerate(pts):
        dx, dy = np.abs(x - px), np.abs(y - py)
        d[i] = np.hypot(np.minimum(dx, S - dx), np.minimum(dy, S - dy) * .8)
    o, i = np.sort(d, 0), np.argsort(d, 0)
    # (how far from the crack itself: the nearer two plates' middles, the faster their distances part)
    a, b = pts[i[0]], pts[i[1]]
    gx, gy = np.abs(a[..., 0] - b[..., 0]), np.abs(a[..., 1] - b[..., 1])
    return i[0], (o[1] ** 2 - o[0] ** 2) / (2 * np.maximum(1, np.hypot(np.minimum(gx, S - gx), np.minimum(gy, S - gy) * .8)))


def glacier_texture():
    """32 x 32 (two blocks): the ice of an old lake: dark plates parted by white cracks, a paler vein beside each, strings of bubbles rising. Repeats."""
    S = 32
    rnd = np.random.default_rng(211)
    which, far = _cells(S, 9, 212)
    fine, thin = _cells(S, 26, 213)
    y, x = np.mgrid[0:S, 0:S]
    k = .46 + .16 * np.sin(which * 2.4) + .10 * np.sin((x + y * 2) / S * math.tau * 2) + rnd.uniform(-.05, .05, (S, S))
    img = _tones(k, [(70, 134, 212), (92, 158, 226), (114, 178, 236), (138, 198, 244), (164, 216, 250)])
    img[(thin < .45) & (rnd.random((S, S)) < .5)] = (176, 222, 252)
    img[far < 1.5] = (186, 226, 253)
    img[far < .62] = (255, 255, 255)
    for x0, y0, n in ((5, 28, 5), (19, 15, 4), (27, 25, 3)):
        for i in range(n):
            img[(y0 - i * 3) % S, (x0 + (i % 2)) % S] = (250, 254, 255)
    return Image.fromarray(np.dstack([img, np.full((S, S), 255)]).astype(np.uint8), "RGBA")


def facet_texture():
    """32 x 32 (two blocks): one face of a cut crystal, next to white (its colour is given in game): long planes going up aslant, hair-thin lights, a lilac glint. Repeats."""
    S = 32
    rnd = np.random.default_rng(221)
    y, x = np.mgrid[0:S, 0:S]
    planes = ((x * 3 + y) % 32) / 32
    k = np.select([planes < .22, planes < .30, planes < .62, planes < .70], [.55, .95, .30, .72], .12) + rnd.uniform(-.06, .06, (S, S))
    img = _tones(k, [(196, 216, 236), (212, 230, 246), (228, 242, 253), (242, 250, 255), (255, 255, 255)])
    for x0, y0, n in ((3, 6, 7), (14, 20, 9), (24, 10, 6)):
        for i in range(n):
            img[(y0 + i) % S, (x0 - i // 3) % S] = (255, 255, 255)
    for x0, y0 in ((9, 3), (10, 3), (21, 26), (28, 17)):
        img[y0, x0] = LILAC
    return Image.fromarray(np.dstack([img, np.full((S, S), 255)]).astype(np.uint8), "RGBA")


def rime_texture():
    """16 x 16: rime, white, in little shelves that catch the light above and are lilac grey beneath. Repeats."""
    rnd = np.random.default_rng(202)
    img = np.full((16, 16, 3), (240, 248, 255), np.float64)
    for _ in range(26):
        x, y, n = int(rnd.integers(0, 16)), int(rnd.integers(0, 16)), int(rnd.integers(2, 6))
        for i in range(n):
            img[y, (x + i) % 16] = (255, 255, 255)
            img[(y + 1) % 16, (x + i) % 16] = (214, 224, 244) if i % 3 else (222, 214, 246)
    return Image.fromarray(np.dstack([img, np.full((16, 16), 255)]).astype(np.uint8), "RGBA")


def silver_texture():
    """16 x 16: a band of engraved silver: a row of lozenges between two threads. Repeats along both ways."""
    rows = ["################", "hhhhhhhhhhhhhhhh", "ssssssssssssssss", "mmmmwmmmmmmmwmmm", "mmmwbwmmmmmwbwmm", "mmwbcbwmmmwbcbwm", "mwbccccwmwbccccw", "wbccccccwbcccccc",
            "mwbccccwmwbccccw", "mmwbcbwmmmwbcbwm", "mmmwbwmmmmmwbwmm", "mmmmwmmmmmmmwmmm", "hhhhhhhhhhhhhhhh", "ssssssssssssssss", "################", "################"]
    tone = {"#": (150, 172, 202), "h": (255, 255, 255), "s": (178, 198, 224), "m": (214, 228, 244), "w": (250, 253, 255), "b": (126, 178, 226), "c": (176, 232, 255)}
    img = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            img.putpixel((x, y), tone[ch] + (255,))
    return img


def _six(S, draw, over=4):
    """How bright each pixel is (0 to 1) of what {@code draw(line, plate)} draws on one arm, its mirror and five turns of them. Lengths go from 0 (the middle) to 1 (the edge)."""
    big = Image.new("L", (S * over, S * over), 0)
    d = ImageDraw.Draw(big)
    c = S * over / 2
    for k in range(6):
        a = k * math.tau / 6 + math.tau / 12
        for m in (-1, 1):
            at = lambda r, o=0: (c + (math.cos(a) * r - math.sin(a) * o * m) * c * .98, c + (math.sin(a) * r + math.cos(a) * o * m) * c * .98)
            draw(lambda r0, o0, r1, o1, w, f=255: d.line((at(r0, o0), at(r1, o1)), fill=f, width=max(1, int(w * over))), lambda pts, f: d.polygon([at(*q) for q in pts], fill=f))
    return np.asarray(big.resize((S, S), Image.BOX)) / 255


def _dendrite(line, plate):
    line(0, 0, .99, 0, 1.7)
    for r, w, barbs in ((.27, .13, ()), (.45, .27, (.5,)), (.66, .22, (.55,)), (.83, .11, ())):
        line(r, 0, r + w * .5, w * .866, 1.3, 240)
        for q in barbs:
            line(r + w * .5 * q, w * .866 * q, r + w * .5 * q + w * .36, w * .866 * q, 1.1, 215)
    plate([(0, 0), (.13, 0), (.113, .065)], 255)
    plate([(.95, 0), (.98, .022), (1.02, 0)], 255)


def _plated(line, plate):
    # A sectored plate: six leaves of clear ice with a rib in each
    plate([(0, 0), (.40, 0), (.56, .14), (.62, .30), (.42, .243)], 120)
    line(0, 0, .97, 0, 2.0)
    line(.56, .14, .62, .30, 1.4)
    line(.40, 0, .56, .14, 1.3, 230)
    line(.62, .30, .42, .243, 1.3, 230)
    line(.20, 0, .34, .15, 1.2, 215)
    line(.72, 0, .82, .10, 1.4, 235)
    line(.84, 0, .92, .08, 1.4, 235)
    plate([(.93, 0), (1.0, .035), (1.06, 0)], 255)


def _starry(line, plate):
    # Jewels strung on six threads round a hexagon
    line(0, 0, .99, 0, 1.3)
    line(.34, 0, .2944, .17, 1.6)
    plate([(0, 0), (.34, 0), (.2944, .17)], 105)
    for r, w in ((.50, .055), (.70, .075), (.90, .05)):
        plate([(r - w * 1.5, 0), (r, w), (r + w * 1.5, 0)], 255)
    line(.50, 0, .59, .156, 1.2, 230)
    plate([(.57, .125), (.592, .162), (.632, .196), (.622, .15)], 235)
    plate([(0, 0), (.11, 0), (.095, .055)], 255)


def _inked(k, low=.20):
    """A snowflake's pixels: white at its thickest, aqua, then glacier blue; clear round it."""
    img = np.zeros(k.shape + (4,), np.uint8)
    img[..., :3] = _tones((k - low) / (1 - low), [(126, 196, 240), (170, 224, 250), (214, 242, 255), (255, 255, 255)])
    img[..., 3] = np.where(k > low, np.clip(120 + 200 * k, 0, 255), 0)
    return Image.fromarray(img, "RGBA")


def fern_texture():
    """96 x 96: the frost a spell leaves on the ground: a great snowflake laid flat, ferns between its arms, thinner to the edge."""
    S = 96
    rnd = np.random.default_rng(204)
    k = _six(S, _dendrite)
    y, x = np.mgrid[0:S, 0:S] + .5
    d = np.hypot(x - S / 2, y - S / 2) / (S / 2)
    a = (np.arctan2(y - S / 2, x - S / 2) % (math.tau / 6)) / (math.tau / 6)
    between = (np.abs(a - .5) < .30 - .16 * d) & (d > .16) & (d < .62) & (rnd.random((S, S)) < .62 - .8 * d)
    k = np.maximum(k, np.where(between, .42, 0))
    k = np.where(rnd.random((S, S)) < np.clip(d - .70, 0, 1), 0, k)
    return _inked(k, .17)


def pane_texture():
    """48 x 48: a pane of the vault, whole in its hexagon: clear in the middle, frost growing in ferns from its lead to the light."""
    S = 48
    rnd = np.random.default_rng(231)
    y, x = (np.mgrid[0:S, 0:S] + .5 - S / 2) / (S / 2)
    far = 1 - np.max([np.abs(x * math.cos(a) + y * math.sin(a)) for a in (0, math.tau / 6, math.tau / 3)], 0) / .866
    a = np.full((S, S), .16) + .10 * (((x * 3 + y) * 4 % 1) < .16)
    img = np.full((S, S, 3), (206, 236, 255), np.float64)
    for _ in range(64):
        t, r = rnd.uniform(0, math.tau), .96
        px, py, w = math.cos(t) * r, math.sin(t) * r, t + math.pi + rnd.uniform(-.5, .5)
        n = int(rnd.uniform(5, 15))
        for i in range(n):
            w += rnd.uniform(-.16, .16)
            px, py = px + math.cos(w) * .042, py + math.sin(w) * .042
            for side in ((0,) if i % 2 else (0, -1, 1, -2, 2)):
                q = side * (1 - i / n) * .045
                ix, iy = int((px - math.sin(w) * q + 1) * S / 2), int((py + math.cos(w) * q + 1) * S / 2)
                if 0 <= ix < S and 0 <= iy < S:
                    a[iy, ix] = max(a[iy, ix], .92 - .55 * i / n)
                    img[iy, ix] = (255, 255, 255) if side == 0 else (232, 246, 255)
    a = np.maximum(a, np.where(far < .045, .85, np.where(far < .11, .4, 0)))
    img[far < .045] = (246, 252, 255)
    a = np.where(far < -.12, 0, a)
    return Image.fromarray(np.dstack([img, np.round(a * 8) / 8 * 255]).astype(np.uint8), "RGBA")


def curtain_texture():
    """64 x 32: the northern lights, hung: rays side by side, bright at the hem, aqua then lilac as they go up into nothing. Repeats sideways."""
    rnd = np.random.default_rng(241)
    ray = np.convolve(np.tile(rnd.uniform(.45, 1.25, 64), 3), [.25, .5, .25], "same")[64:128]
    tall = np.convolve(np.tile(rnd.uniform(.55, 1, 64), 3), [.2, .2, .2, .2, .2], "same")[64:128]
    img = np.zeros((32, 64, 4), np.uint8)
    for x in range(64):
        for y in range(32):
            up = (31 - y) / 31
            k = min(1, ray[x]) * (min(1, up * 9 + .2) * max(0, 1 - up / tall[x]) ** 1.3)
            img[y, x, :3] = _tones(up * 1.15, [(214, 255, 250), (150, 246, 240), (130, 216, 252), (168, 190, 255), (208, 178, 255)])
            img[y, x, 3] = int(round(k * 10) / 10 * 255)
    return Image.fromarray(img, "RGBA")


def crack_texture():
    """32 x 32, see-through: a body about to break: cracks alight, white at the heart, aqua at the end. Repeats."""
    S = 32
    which, far = _cells(S, 8, 251)
    img = np.zeros((S, S, 4), np.uint8)
    img[far < 1.3] = (120, 214, 255, 120)
    img[far < .6] = (240, 253, 255, 255)
    return Image.fromarray(img, "RGBA")


def mote_texture():
    """9 x 9: one flake of falling snow."""
    rows = ["....#....", ".#..#..#.", "..#.#.#..", "...###...", "####w####", "...###...", "..#.#.#..", ".#..#..#.", "....#...."]
    img = Image.new("RGBA", (9, 9), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                img.putpixel((x, y), (255, 255, 255, 255) if ch == "w" else (232, 247, 255, 255))
    return img


# ---------------------------------------------------------------- icons

def _snow(d, S, cx, cy, r, c, w=.05, barbs=(.45, .7), arms=6, turn=0):
    for k in range(arms):
        a = turn + k * math.tau / arms
        p = lambda q, o=0: ((cx + math.cos(a) * r * q - math.sin(a) * r * o) * S, (cy + math.sin(a) * r * q + math.cos(a) * r * o) * S)
        d.line((p(0), p(1)), fill=c, width=int(w * S))
        for q in barbs:
            for s in (-1, 1):
                d.line((p(q), p(q + .22, s * .24)), fill=c, width=int(w * S * .8))


def _poly(d, S, pts, fill, line=NIGHT, w=.03):
    p = [(x * S, y * S) for x, y in pts]
    d.polygon(p, fill=fill)
    if w:
        d.line(p + [p[0]], fill=line, width=int(w * S), joint="curve")


def debt_icon():
    def draw(d, img, S):
        g.glow_spot(img, .70 * S, .32 * S, .40 * S, EMBER[:3], 1)
        for i in range(8):
            t = i / 7
            x, y = .16 + .46 * t, .82 - .42 * t + .06 * math.sin(t * 9)
            c = tuple(int(CYAN[k] + (EMBER[k] - CYAN[k]) * t) for k in range(3)) + (255,)
            r = .035 + .03 * t
            d.rectangle(((x - r) * S, (y - r) * S, (x + r) * S, (y + r) * S), fill=c)
        _poly(d, S, [(.70, .14), (.86, .30), (.82, .46), (.66, .50), (.54, .36)], EMBER)
        _poly(d, S, [(.70, .23), (.78, .32), (.72, .42), (.63, .35)], HOT, w=0)
    return ck.icon(draw, LIGHT, DARK)


def seed_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .5 * S, CYAN[:3], .8)
        for k in range(6):
            a = k * math.tau / 6 - math.pi / 2
            u, v = (math.cos(a), math.sin(a)), (-math.sin(a), math.cos(a))
            q = lambda r, o: (.5 + u[0] * r + v[0] * o, .5 + u[1] * r + v[1] * o)
            _poly(d, S, [q(.12, -.03), q(.28, -.10), q(.44, 0), q(.28, .10), q(.12, .03)], CYAN if k < 4 else DEEP)
        _poly(d, S, [(.5 + .11 * math.cos(k * math.tau / 6), .5 + .11 * math.sin(k * math.tau / 6)) for k in range(6)], WHITE)
    return ck.icon(draw, LIGHT, DARK)


def vault_icon():
    def draw(d, img, S):
        d.pieslice((.08 * S, .16 * S, .92 * S, 1.14 * S), 180, 360, fill=NIGHT)
        d.pieslice((.12 * S, .20 * S, .88 * S, 1.10 * S), 180, 360, fill=(70, 150, 224, 255))
        for a, b in (((.5, .2), (.36, .65)), ((.5, .2), (.66, .65)), ((.18, .47), (.82, .47)), ((.30, .28), (.30, .65)), ((.70, .28), (.70, .65))):
            d.line((a[0] * S, a[1] * S, b[0] * S, b[1] * S), fill=CYAN, width=int(.035 * S))
        d.arc((.20 * S, .28 * S, .80 * S, 1.02 * S), 200, 250, fill=WHITE, width=int(.05 * S))
        d.rectangle((.06 * S, .64 * S, .94 * S, .74 * S), fill=SILVER)
    return ck.icon(draw, LIGHT, DARK)


def mist_icon():
    def draw(d, img, S):
        for x, y, r, c in ((.30, .62, .22, SILVER), (.62, .66, .26, SILVER), (.46, .48, .24, WHITE), (.72, .50, .18, WHITE), (.22, .48, .15, WHITE)):
            d.ellipse(((x - r) * S, (y - r) * S, (x + r) * S, (y + r) * S), fill=c)
        for x in (.42, .60):
            d.rectangle(((x - .035) * S, .44 * S, (x + .035) * S, .54 * S), fill=DEEP)
        for x, y in ((.15, .2), (.8, .18), (.5, .14), (.9, .8), (.1, .84)):
            d.rectangle(((x - .025) * S, (y - .025) * S, (x + .025) * S, (y + .025) * S), fill=CYAN)
    return ck.icon(draw, LIGHT, DARK)


def tide_icon():
    def draw(d, img, S):
        _poly(d, S, [(.06, .90), (.10, .62), (.24, .36), (.48, .18), (.74, .18), (.90, .32), (.92, .48), (.80, .42), (.66, .44), (.60, .58), (.70, .74), (.94, .90)], (62, 150, 226, 255))
        _poly(d, S, [(.24, .36), (.48, .18), (.74, .18), (.90, .32), (.92, .48), (.84, .36), (.70, .30), (.50, .32), (.34, .46)], WHITE, w=0)
        d.line((.20 * S, .84 * S, .34 * S, .58 * S, .50 * S, .46 * S), fill=CYAN, width=int(.045 * S))
        for x, y in ((.30, .74), (.44, .66), (.52, .80)):
            d.rectangle(((x - .02) * S, (y - .02) * S, (x + .02) * S, (y + .02) * S), fill=WHITE)
    return ck.icon(draw, LIGHT, DARK)


def wake_icon():
    def draw(d, img, S):
        _poly(d, S, [(.10, .94), (.44, .94), (.60, .70), (.46, .52), (.60, .34), (.90, .14), (.82, .10), (.46, .28), (.28, .50), (.40, .70)], CYAN)
        d.line([(.10 * S, .94 * S), (.40 * S, .70 * S), (.28 * S, .50 * S), (.46 * S, .28 * S), (.82 * S, .10 * S)], fill=WHITE, width=int(.05 * S), joint="curve")
        for x, y in ((.70, .62), (.78, .52), (.74, .74), (.16, .40), (.14, .56)):
            d.rectangle(((x - .03) * S, (y - .03) * S, (x + .03) * S, (y + .03) * S), fill=WHITE)
    return ck.icon(draw, LIGHT, DARK)


def rime_icon():
    def draw(d, img, S):
        for x, t in ((.32, -.12), (.68, .12)):
            _poly(d, S, [(x - .12 + t, .16), (x + .12 + t, .16), (x + .13, .52), (x + .11 - t, .80), (x - .11 - t, .80), (x - .13, .52)], (40, 58, 92, 255))
            d.arc(((x - .24) * S, .58 * S, (x + .24) * S, .98 * S), 10, 170, fill=CYAN, width=int(.07 * S))
        d.line((.06 * S, .93 * S, .94 * S, .93 * S), fill=WHITE, width=int(.04 * S))
    return ck.icon(draw, LIGHT, DARK)


def cool_icon():
    def draw(d, img, S):
        pts = [(.22, .30), (.62, .20), (.80, .54), (.42, .64), (.24, .84)]
        for a, b in ((0, 1), (1, 2), (2, 3), (3, 4)):
            d.line((pts[a][0] * S, pts[a][1] * S, pts[b][0] * S, pts[b][1] * S), fill=CYAN, width=int(.05 * S))
        for i, (x, y) in enumerate(pts):
            _snow(d, S, x, y, .17 if i == 0 else .13, WHITE, .045, (.55,), turn=i * .3)
    return ck.icon(draw, LIGHT, DARK)


def silence_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .42 * S, .6 * S, WHITE[:3], .7)
        _snow(d, S, .5, .42, .40, WHITE, .055, (.36, .60, .82), turn=math.pi / 6)
        _snow(d, S, .5, .42, .16, CYAN, .04, ())
        d.rectangle((.08 * S, .90 * S, .92 * S, .95 * S), fill=SILVER)
    return ck.icon(draw, (150, 190, 220), DARK)


ICONS = [("heat_debt", debt_icon), ("hexagonal_seed", seed_icon), ("blue_vault", vault_icon), ("whiteout", mist_icon), ("arrested_tide", tide_icon), ("silver_wake", wake_icon),
         ("intimate_rime", rime_icon), ("supercooling", cool_icon), ("great_silence", silence_icon)]


def warmed_icon():
    """18 x 18: a flame in a hand of frost."""
    rows = ["..................", "........o.........", ".......oeo........", "......oeeo........", "......oeheo.......", ".....oehheo.......", ".....oehhheo......", "....oeehhheo......",
            "....oehhwheo......", "....oehwwheo......", "....oehwwheo......", ".....oehheo.......", "...s..oeeo..s.....", "...ss..oo..ss.....", "....ss....ss......", ".....ssssss.......",
            "......cccc........", ".................."]
    colors = {"o": (120, 30, 14, 255), "e": EMBER, "h": (255, 170, 90, 255), "w": (255, 236, 180, 255), "s": SILVER, "c": CYAN}
    img = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in colors:
                img.putpixel((x, y), colors[ch])
    return img


def main():
    for name, art in (("glacier", glacier_texture), ("facet", facet_texture), ("rime", rime_texture), ("silver", silver_texture), ("fern", fern_texture), ("pane", pane_texture),
                      ("curtain", curtain_texture), ("crack", crack_texture), ("mote", mote_texture)):
        g.save(art(), f"textures/entity/frost/{name}.png")
    for name, arm in (("dendrite", _dendrite), ("plated", _plated), ("starry", _starry)):
        g.save(_inked(_six(64, arm)), f"textures/entity/frost/{name}.png")
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    g.save(warmed_icon(), "textures/mob_effect/warmed.png")
    ck.write_book("frost_codex", None, None)
    ck.write_ring("frost", ck.ring((14, 34, 62), (146, 176, 204), (236, 248, 255), (74, 104, 140), (70, 190, 250), (232, 255, 255)))


if __name__ == "__main__":
    main()
