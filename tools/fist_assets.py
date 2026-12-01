#!/usr/bin/env python3
"""The Spirit Fists' art: the jade spirit the hands are made of (deep jade at its edges, lighter jade within, paler
streaks running through it, a few bright facets), the crystals that stand out of their backs (mint and white facets),
the linen wraps bound round their palms, wrists and forearms (frayed edges, woven threads), the spell icons, the Codex of the Spirit Fists (jade-green leather, silver fittings, a fist out of a violet portal on its
covers, an amethyst at its heart) and its affinity ring. The portals and rune circles are drawn with the addon's own
swirl and rune textures, tinted.

Called by gen_assets.py (run that one, or this file alone). Original art, drawn here (after the user's references: hands
of spirit out of portals, rune circles on the ground; the shapes and colours are this file's own).
"""
import math

import numpy as np
from PIL import Image

import codex_kit as ck
import gen_assets as g

DEEP = (12, 70, 54)
JADE = (40, 168, 120)
LIGHT = (110, 226, 176)
MINT = (180, 255, 226)
WHITE = (236, 255, 248)
VIOLET = (154, 77, 255)
MAGENTA = (224, 96, 255)
NIGHT = (8, 22, 18)
BG = (16, 48, 40)
LINEN = (234, 224, 198)
LINEN_DARK = (150, 134, 104)


def _noise(rng, h, w, scales=((8, 1.0), (16, .5))):
    out = np.zeros((h, w), np.float32)
    for s, amp in scales:
        gh, gw = h // s + 2, w // s + 2
        grid = rng.uniform(-1, 1, size=(gh, gw)).astype(np.float32)
        ys = np.linspace(0, gh - 1.001, h)
        xs = np.linspace(0, gw - 1.001, w)
        y0, x0 = ys.astype(int), xs.astype(int)
        fy, fx = (ys - y0)[:, None], (xs - x0)[None, :]
        fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
        a, b = grid[y0][:, x0], grid[y0][:, x0 + 1]
        c, d = grid[y0 + 1][:, x0], grid[y0 + 1][:, x0 + 1]
        out += amp * ((a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy)
    return out / sum(a for _, a in scales)


def _mix(c0, c1, t):
    t = np.clip(t, 0, 1)[..., None]
    return np.array(c0, np.float32) * (1 - t) + np.array(c1, np.float32) * t


def spirit_texture():
    """64 x 64: one face of a hand's box (each face shows all of it). Deep jade at the rim, lighter within, paler
    streaks running through it, a few bright facets: painted, solid."""
    n = 64
    rng = np.random.default_rng(7101)
    ys, xs = np.mgrid[0:n, 0:n].astype(np.float32)
    edge = np.minimum(np.minimum(xs, n - 1 - xs), np.minimum(ys, n - 1 - ys))
    inner = np.clip(edge / 10, 0, 1)
    swirl = _noise(rng, n, n, ((16, 1.0), (8, .5)))
    col = _mix(DEEP, JADE, .35 + .65 * inner)
    col = col * (1 - np.clip(swirl * .6 + .3, 0, 1)[..., None] * .0) + 0
    light = np.clip((swirl - .15) * 2.2, 0, 1) * inner
    col = _mix(col.astype(np.uint8), LIGHT, light * .8)
    # Streaks running through it
    streak = np.abs(np.sin((xs * .35 + ys * .18) + swirl * 3.2))
    col = _mix(col.astype(np.uint8), MINT, np.clip((.08 - (1 - streak)) * 8, 0, 1) * inner * .7)
    # A few bright facets
    for k in range(5):
        cx, cy, r = rng.uniform(14, 50), rng.uniform(14, 50), rng.uniform(4, 8)
        m = (np.abs(xs - cx) + np.abs(ys - cy) * 1.3) < r
        col[m] = _mix(col[m].astype(np.uint8), WHITE, np.full(m.sum(), .45))
    col[edge < 1.5] = np.array(DEEP) * .7
    out = np.zeros((n, n, 4), np.uint8)
    out[..., :3] = np.clip(col, 0, 255).astype(np.uint8)
    out[..., 3] = 255
    return Image.fromarray(out, "RGBA")


def crystal_texture():
    """32 x 32: a crystal's facets: mint and white, darker jade toward its edges."""
    n = 32
    ys, xs = np.mgrid[0:n, 0:n].astype(np.float32)
    band = (xs + ys * .4) % 10 / 10
    col = _mix(LIGHT, WHITE, np.clip(band * 1.4 - .2, 0, 1))
    edge = np.minimum(np.minimum(xs, n - 1 - xs), np.minimum(ys, n - 1 - ys))
    col = _mix(col.astype(np.uint8), JADE, np.clip(1 - edge / 5, 0, 1) * .7)
    out = np.zeros((n, n, 4), np.uint8)
    out[..., :3] = np.clip(col, 0, 255).astype(np.uint8)
    out[..., 3] = 255
    return Image.fromarray(out, "RGBA")


def wrap_texture():
    """32 x 32: a strip of old linen bound round the hand and the forearm. Across it (u) its two frayed edges, darker;
    along it (v) the woven threads, soft folds, a turn overlapping the last one, a little wear."""
    n = 32
    rng = np.random.default_rng(7102)
    ys, xs = np.mgrid[0:n, 0:n].astype(np.float32)
    weave = .5 * (np.sin(xs * 2.7) * .5 + .5) + .5 * (np.sin(ys * 3.1 + np.sin(xs * .9)) * .5 + .5)
    folds = _noise(rng, n, n, ((8, 1.0), (4, .35)))
    col = _mix(LINEN_DARK, LINEN, .78 + .18 * weave - .4 * np.clip(folds, 0, 1))
    # The turn under it showing past its edge, a line of shadow along it
    col = _mix(col.astype(np.uint8), LINEN_DARK, np.clip(1 - np.abs(xs - 21.5) / 1.2, 0, 1) * .55)
    # The frayed edges
    fray = rng.uniform(0, 1.6, size=(n, 1)).astype(np.float32)
    edge = np.minimum(xs, n - 1 - xs) - fray
    col = _mix(col.astype(np.uint8), LINEN_DARK, np.clip(1 - edge / 2.2, 0, 1) * .75)
    # Wear: a few darker spots
    for k in range(4):
        cx, cy, r = rng.uniform(4, 28), rng.uniform(2, 30), rng.uniform(1, 2)
        m = (xs - cx) ** 2 + ((ys - cy) * .7) ** 2 < r * r
        col[m] = _mix(col[m].astype(np.uint8), LINEN_DARK, np.full(m.sum(), .18))
    out = np.zeros((n, n, 4), np.uint8)
    out[..., :3] = np.clip(col, 0, 255).astype(np.uint8)
    out[..., 3] = 255
    return Image.fromarray(out, "RGBA")


# ---------------------------------------------------------------- icons

def _icon(draw):
    return ck.icon(draw, BG, NIGHT)


def _fist(d, S, cx, cy, s, c=JADE, hi=MINT, edge=DEEP, side=1):
    """A fist seen from the side, knuckles to the right (side 1) or left (-1), {@code s} its size (0 to 1 of the icon)."""
    k = s * S
    x0, x1 = cx - .5 * k * side, cx + .5 * k * side
    lo, hi_x = min(x0, x1), max(x0, x1)
    d.rounded_rectangle((lo, cy - .38 * k, hi_x, cy + .38 * k), radius=max(1, int(.16 * k)), fill=ck.a(c), outline=ck.a(edge), width=max(1, S // 40))
    for j in range(4):
        y = cy - .3 * k + j * .2 * k
        kx = hi_x - .12 * k if side > 0 else lo + .02 * k
        d.ellipse((kx, y, kx + .14 * k, y + .17 * k), fill=ck.a(hi), outline=ck.a(edge))
    tx = cx - .1 * k * side
    d.rounded_rectangle((min(tx, tx + .32 * k * side), cy + .12 * k, max(tx, tx + .32 * k * side), cy + .3 * k), radius=max(1, int(.06 * k)),
                        fill=ck.a(c), outline=ck.a(edge))


def _portal(d, img, S, cx, cy, rx, ry):
    g.glow_spot(img, cx, cy, max(rx, ry) * 1.4, VIOLET, .7)
    d.ellipse((cx - rx, cy - ry, cx + rx, cy + ry), fill=ck.a((30, 8, 50)), outline=ck.a(MAGENTA), width=max(1, S // 32))
    d.ellipse((cx - rx * .7, cy - ry * .7, cx + rx * .7, cy + ry * .7), outline=ck.a(VIOLET), width=1)


def _runes(d, S, cx, cy, rx, ry):
    d.ellipse((cx - rx, cy - ry, cx + rx, cy + ry), outline=ck.a(LIGHT), width=max(1, S // 32))
    d.ellipse((cx - rx * .72, cy - ry * .72, cx + rx * .72, cy + ry * .72), outline=ck.a(JADE), width=1)
    for k in range(8):
        a = k * math.pi / 4
        x, y = cx + math.cos(a) * rx * .86, cy + math.sin(a) * ry * .86
        d.rectangle((x - 1, y - 1, x + 1, y + 1), fill=ck.a(MINT))


def spirit_jab_icon():
    def draw(d, img, S):
        _portal(d, img, S, .2 * S, .5 * S, .1 * S, .26 * S)
        g.glow_spot(img, .62 * S, .5 * S, .3 * S, JADE, .8)
        d.rectangle((.22 * S, .42 * S, .48 * S, .58 * S), fill=ck.a(JADE), outline=ck.a(DEEP))
        _fist(d, S, .64 * S, .5 * S, .34)
        for y in (.32, .5, .68):
            d.line((.84 * S, y * S, .94 * S, y * S), fill=ck.a(MINT), width=1)
    return _icon(draw)


def portal_barrage_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .3 * S, JADE, .6)
        for k, (x, y, side) in enumerate(((.18, .26, 1), (.82, .3, -1), (.2, .74, 1), (.8, .74, -1))):
            _portal(d, img, S, x * S, y * S, .07 * S, .12 * S)
            _fist(d, S, (x + .16 * side) * S, y * S, .2, side=side)
        d.ellipse((.44 * S, .44 * S, .56 * S, .56 * S), fill=ck.a(WHITE))
    return _icon(draw)


def upheaval_gate_icon():
    def draw(d, img, S):
        _portal(d, img, S, .5 * S, .82 * S, .3 * S, .08 * S)
        g.glow_spot(img, .5 * S, .45 * S, .3 * S, JADE, .8)
        d.rectangle((.42 * S, .5 * S, .58 * S, .82 * S), fill=ck.a(JADE), outline=ck.a(DEEP))
        d.rounded_rectangle((.34 * S, .2 * S, .66 * S, .5 * S), radius=S // 12, fill=ck.a(JADE), outline=ck.a(DEEP))
        for j in range(4):
            x = .36 * S + j * .075 * S
            d.ellipse((x, .16 * S, x + .07 * S, .26 * S), fill=ck.a(MINT), outline=ck.a(DEEP))
        for x in (.22, .78):
            d.line((x * S, .62 * S, x * S, .3 * S), fill=ck.a(MINT), width=1)
    return _icon(draw)


def crushing_palm_icon():
    def draw(d, img, S):
        _portal(d, img, S, .5 * S, .14 * S, .3 * S, .07 * S)
        _runes(d, S, .5 * S, .86 * S, .4 * S, .09 * S)
        g.glow_spot(img, .5 * S, .55 * S, .34 * S, JADE, .7)
        d.rectangle((.44 * S, .16 * S, .56 * S, .42 * S), fill=ck.a(JADE), outline=ck.a(DEEP))
        d.rounded_rectangle((.26 * S, .42 * S, .74 * S, .62 * S), radius=S // 16, fill=ck.a(JADE), outline=ck.a(DEEP))
        for j in range(4):
            x = .28 * S + j * .12 * S
            d.rounded_rectangle((x, .6 * S, x + .09 * S, .74 * S), radius=S // 32, fill=ck.a(LIGHT), outline=ck.a(DEEP))
    return _icon(draw)


def jade_grasp_icon():
    def draw(d, img, S):
        _runes(d, S, .5 * S, .84 * S, .38 * S, .09 * S)
        g.glow_spot(img, .5 * S, .5 * S, .34 * S, JADE, .8)
        d.rounded_rectangle((.3 * S, .5 * S, .7 * S, .82 * S), radius=S // 12, fill=ck.a(JADE), outline=ck.a(DEEP))
        for j, x in enumerate((.3, .4, .5, .6)):
            d.arc((x * S, .14 * S, (x + .22) * S, .62 * S), 180, 330, fill=ck.a(LIGHT), width=max(2, S // 14))
        d.ellipse((.42 * S, .36 * S, .58 * S, .52 * S), fill=ck.a(VIOLET), outline=ck.a(MAGENTA))
    return _icon(draw)


def guardian_fists_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .55 * S, .2 * S, JADE, .5)
        d.ellipse((.44 * S, .3 * S, .56 * S, .44 * S), fill=ck.a((60, 60, 70)))
        d.rectangle((.42 * S, .44 * S, .58 * S, .78 * S), fill=ck.a((60, 60, 70)))
        for side, x in ((1, .2), (-1, .8)):
            g.glow_spot(img, x * S, .44 * S, .18 * S, JADE, .7)
            _fist(d, S, x * S, .44 * S, .26, side=side)
    return _icon(draw)


def colossus_descent_icon():
    def draw(d, img, S):
        _portal(d, img, S, .5 * S, .1 * S, .42 * S, .08 * S)
        g.glow_spot(img, .5 * S, .62 * S, .42 * S, JADE, .9)
        d.rectangle((.38 * S, .1 * S, .62 * S, .36 * S), fill=ck.a(JADE), outline=ck.a(DEEP))
        d.rounded_rectangle((.26 * S, .34 * S, .74 * S, .72 * S), radius=S // 10, fill=ck.a(JADE), outline=ck.a(DEEP))
        for j in range(4):
            x = .28 * S + j * .115 * S
            d.ellipse((x, .66 * S, x + .1 * S, .8 * S), fill=ck.a(MINT), outline=ck.a(DEEP))
        for k in range(6):
            x = .08 + k * .17
            d.polygon([(x * S, .96 * S), ((x + .04) * S, .82 * S), ((x + .08) * S, .96 * S)], fill=ck.a(LIGHT))
    return _icon(draw)


ICONS = (("spirit_jab", spirit_jab_icon), ("portal_barrage", portal_barrage_icon), ("upheaval_gate", upheaval_gate_icon),
         ("crushing_palm", crushing_palm_icon), ("jade_grasp", jade_grasp_icon), ("guardian_fists", guardian_fists_icon),
         ("colossus_descent", colossus_descent_icon))


def _cover(d, img, W, H):
    # A fist out of a violet portal, a ring of runes round it, silver corners
    cx, cy = W / 2, H / 2
    d.ellipse((cx - 22, cy - 22, cx + 22, cy + 22), outline=LIGHT + (255,), width=1)
    for k in range(12):
        a = k * math.pi / 6
        x, y = cx + math.cos(a) * 19, cy + math.sin(a) * 19
        d.rectangle((x - 1, y - 1, x + 1, y + 1), fill=MINT + (255,))
    d.ellipse((cx - 14, cy - 9, cx - 4, cy + 9), fill=(30, 8, 50, 255), outline=MAGENTA + (255,), width=1)
    d.rectangle((cx - 8, cy - 3, cx + 2, cy + 3), fill=JADE + (255,), outline=DEEP + (255,))
    d.rounded_rectangle((cx + 1, cy - 7, cx + 13, cy + 7), radius=3, fill=JADE + (255,), outline=DEEP + (255,))
    for j in range(4):
        d.ellipse((cx + 10, cy - 6 + j * 3, cx + 14, cy - 3 + j * 3), fill=MINT + (255,))
    for x, y in ((8, 8), (W - 9, 8), (8, H - 9), (W - 9, H - 9)):
        d.ellipse((x - 2, y - 2, x + 2, y + 2), outline=(220, 226, 245, 255), width=1)


def main():
    g.save(spirit_texture(), "textures/entity/fists/spirit.png")
    g.save(crystal_texture(), "textures/entity/fists/crystal.png")
    g.save(wrap_texture(), "textures/entity/fists/wrap.png")
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    hide = [(8, 40, 32), (16, 70, 54), (30, 110, 84), (52, 150, 112)]
    tex = ck.codex_texture(hide, (220, 226, 245), (110, 118, 160), VIOLET, _cover, 7120)
    ck.write_book("spirit_fists_codex", ck.codex_icon((8, 40, 32), (24, 96, 72), (44, 150, 110), (220, 226, 245), (110, 118, 160), VIOLET), tex)
    ck.write_ring("spirit_fists", ck.ring((8, 40, 32), (60, 190, 140), MINT, (20, 100, 72), VIOLET, MAGENTA))


if __name__ == "__main__":
    main()
