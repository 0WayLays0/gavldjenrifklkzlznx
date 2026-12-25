#!/usr/bin/env python3
"""Ice magic, the White Silence: its spells' icons, its codex and ring, the pixel textures its scenes are built with (sixteen pixels to the block). Original drawings.

Called by gen_assets.py (run that one). White, silver and cyan; one warm thing only, the ember of Heat Debt.
"""
import math

import numpy as np
from PIL import Image, ImageDraw

import codex_kit as ck
import gen_assets as g
from bone_assets import _noise

WHITE, SILVER, CYAN, DEEP, NIGHT = (248, 253, 255, 255), (186, 204, 220, 255), (112, 220, 255, 255), (28, 92, 168, 255), (10, 28, 58, 255)
EMBER, HOT = (255, 122, 72, 255), (255, 214, 140, 255)
LIGHT, DARK = (92, 150, 196), (18, 44, 86)


# ---------------------------------------------------------------- textures

def ice_texture():
    """16 x 16 old ice, clear and deep (see-through in game): blues in long facets, white scratches, a few bubbles. Repeats."""
    rnd = np.random.default_rng(201)
    tones = [(120, 178, 232), (150, 202, 244), (182, 222, 250), (214, 240, 255)]
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            k = [1, 1, 2, 2, 1, 0, 0, 1][((x + y) // 2) % 8] + (1 if rnd.random() < .10 else 0)
            img.putpixel((x, y), tones[k] + (255,))
    for x0, y0, n in ((2, 11, 5), (9, 5, 4), (12, 14, 3)):
        for i in range(n):
            img.putpixel(((x0 + i) % 16, (y0 - i) % 16), (244, 252, 255, 255))
    for x, y in ((5, 3), (13, 9), (7, 13)):
        img.putpixel((x, y), (255, 255, 255, 255))
    return img


def rime_texture():
    """16 x 16 rime: white frost in clumps, silver in its hollows. Repeats."""
    rnd = np.random.default_rng(202)
    tones = [(196, 214, 230), (222, 236, 246), (240, 249, 255), (255, 255, 255)]
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), tones[int(rnd.choice([0, 1, 1, 2, 2, 2, 3]))] + (255,))
    return img


def _flake(S, seed, arms=6):
    """A snowflake's pixels: how bright each is (0 to 1), alike in its six arms."""
    rnd = np.random.default_rng(seed)
    big = Image.new("L", (S * 4, S * 4), 0)
    d = ImageDraw.Draw(big)
    c = S * 2
    barbs = [(r, rnd.uniform(.16, .30) * (1.15 - r)) for r in (.26, .42, .58, .74, .88)]
    for k in range(arms):
        a = k * math.tau / arms
        p = lambda r, o=0: (c + (math.cos(a) * r - math.sin(a) * o) * c * .97, c + (math.sin(a) * r + math.cos(a) * o) * c * .97)
        d.line((p(0), p(1)), fill=255, width=6)
        for r, w in barbs:
            for s in (-1, 1):
                d.line((p(r), p(r + w * .9, s * w)), fill=230, width=5)
        d.line((p(.20), (c + math.cos(a + math.tau / arms) * .20 * c * .97, c + math.sin(a + math.tau / arms) * .20 * c * .97)), fill=230, width=5)
    return np.asarray(big.resize((S, S), Image.BOX)) / 255


def flake_texture(S=64):
    """64 x 64: a snowflake in pixels, see-through round it."""
    k = _flake(S, 203)
    img = np.zeros((S, S, 4), np.uint8)
    img[..., :3] = np.where(k[..., None] > .62, (255, 255, 255), np.where(k[..., None] > .4, (190, 238, 255), (112, 208, 250)))
    img[..., 3] = np.where(k > .22, 255, 0)
    return Image.fromarray(img, "RGBA")


def fern_texture():
    """64 x 64 (four blocks): frost grown over the ground as it grows on a pane: ferns out from the middle, thinner to the edge."""
    S = 64
    rnd = np.random.default_rng(204)
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))

    def put(x, y, t):
        x, y = int(x), int(y)
        if 0 <= x < S and 0 <= y < S:
            img.putpixel((x, y), (255, 255, 255, 255) if t < .35 else (206, 236, 252, 255) if t < .7 else (146, 206, 240, 255))

    for k in range(11):
        a, x, y = k * math.tau / 11 + rnd.uniform(-.2, .2), S / 2, S / 2
        long = rnd.uniform(.66, .98) * S / 2
        for i in range(int(long)):
            a += rnd.uniform(-.10, .10)
            x, y = x + math.cos(a), y + math.sin(a)
            t = i / long
            put(x, y, t * .6)
            if i % 3 == 0 and i > 2:
                for s in (-1, 1):
                    b, w = a + s * 1.0, (1 - t) * 7 + 1.5
                    for j in range(1, int(w)):
                        put(x + math.cos(b) * j, y + math.sin(b) * j, t * .5 + j / w * .5)
    return img


def crack_texture():
    """16 x 16, see-through: cracks alight, cyan and white, a pixel wide."""
    rnd = np.random.default_rng(205)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for x0, y0, a in ((2, 0, 1.2), (12, 0, 1.9), (0, 9, .3), (15, 14, 3.4)):
        x, y = x0, y0
        for i in range(13):
            img.putpixel((int(x) % 16, int(y) % 16), (236, 255, 255, 255) if rnd.random() < .4 else (96, 226, 255, 255))
            a += rnd.uniform(-.6, .6)
            x, y = x + math.cos(a), y + math.sin(a)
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


def keep_icon():
    def draw(d, img, S):
        d.ellipse((.12 * S, .12 * S, .88 * S, .88 * S), fill=(60, 120, 190, 255), outline=NIGHT, width=int(.04 * S))
        for k in range(12):
            a = k * math.tau / 12
            x, y = .5 + .31 * math.cos(a), .5 + .31 * math.sin(a)
            r = .035 if k % 3 == 0 else .02
            d.rectangle(((x - r) * S, (y - r) * S, (x + r) * S, (y + r) * S), fill=WHITE)
        d.line((.5 * S, .5 * S, .5 * S, .26 * S), fill=WHITE, width=int(.06 * S))
        d.line((.5 * S, .5 * S, .66 * S, .60 * S), fill=CYAN, width=int(.06 * S))
        _snow(d, S, .5, .5, .10, WHITE, .03, ())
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
         ("intimate_rime", rime_icon), ("preservation", keep_icon), ("supercooling", cool_icon), ("great_silence", silence_icon)]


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
    for name, art in (("ice", ice_texture), ("rime", rime_texture), ("flake", flake_texture), ("fern", fern_texture), ("crack", crack_texture)):
        g.save(art(), f"textures/entity/frost/{name}.png")
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    g.save(warmed_icon(), "textures/mob_effect/warmed.png")
    ck.write_book("frost_codex", None, None)
    ck.write_ring("frost", ck.ring((14, 34, 62), (146, 176, 204), (236, 248, 255), (74, 104, 140), (70, 190, 250), (232, 255, 255)))


if __name__ == "__main__":
    main()
