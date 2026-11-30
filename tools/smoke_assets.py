#!/usr/bin/env python3
"""Dispersement's art: smoke drawn as in a painting, solid, hard-edged and jagged, never a see-through veil (a veil hid
the spells): a deep night-blue outline, a body of royal blue, brighter blue within, cyan where it is hottest, flecks of
pink; each wisp in four stages, whole, then torn, then in shreds, then a few last scraps as it disperses. Also the
billows of Dispersal Form's great mist (heaped round lobes, lit from above, in the same four stages), its
sparks (a cyan flame, pink flecks, shards), a jagged ribbon of smoke for its swirls, the spell icons, the Codex of
Dispersement (night-blue cloth, silver fittings, a swirl of smoke round a cyan flame on its covers) and its affinity ring.

Called by gen_assets.py (run that one, or this file alone). Original art, drawn here (the colours after a reference the
user gave; the shapes are this file's own).
"""
import math

import numpy as np
from PIL import Image

import codex_kit as ck
import gen_assets as g

NAVY = (22, 20, 92)
DEEP = (40, 40, 170)
BLUE = (48, 66, 222)
BRIGHT = (70, 110, 255)
CYAN = (88, 232, 255)
PINK = (244, 162, 236)
VIOLET = (120, 70, 220)
SILVER = (220, 226, 245)
SILVER_DARK = (110, 118, 160)
NIGHT = (10, 10, 34)
BG = (34, 30, 90)

CELL = 64


def _noise(rng, h, w, scales=((8, 1.0), (16, .5), (32, .25))):
    """Smooth value noise, about -1 to 1."""
    out = np.zeros((h, w), np.float32)
    for s, amp in scales:
        gh, gw = h // s + 2, w // s + 2
        grid = rng.uniform(-1, 1, size=(gh, gw)).astype(np.float32)
        ys = np.linspace(0, gh - 1.001, h)
        xs = np.linspace(0, gw - 1.001, w)
        y0 = ys.astype(int)
        x0 = xs.astype(int)
        fy = (ys - y0)[:, None]
        fx = (xs - x0)[None, :]
        fy = fy * fy * (3 - 2 * fy)
        fx = fx * fx * (3 - 2 * fx)
        a = grid[y0][:, x0]
        b = grid[y0][:, x0 + 1]
        c = grid[y0 + 1][:, x0]
        d = grid[y0 + 1][:, x0 + 1]
        out += amp * ((a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy)
    return out / sum(a for _, a in scales)


def _erode(mask, n):
    m = mask.copy()
    for _ in range(n):
        e = m.copy()
        e[1:, :] &= m[:-1, :]
        e[:-1, :] &= m[1:, :]
        e[:, 1:] &= m[:, :-1]
        e[:, :-1] &= m[:, 1:]
        m = e
    return m


def _depth(mask, steps=12):
    """How deep inside the shape each pixel lies, in pixels (up to steps)."""
    d = np.zeros(mask.shape, np.int32)
    m = mask.copy()
    for k in range(steps):
        d[m] += 1
        m = _erode(m, 1)
    return d


def _stroke(x, y, curve, r0, power=1.3, samples=48):
    """A brush stroke along {@code curve} (t from 0 to 1 to a point (cx, cy)), {@code r0} thick at its start and tapering
    to a sharp point at its end: a field positive inside."""
    f = np.full(x.shape, -9.0, np.float32)
    for k in range(samples):
        t = k / (samples - 1)
        cx, cy = curve(t)
        r = r0 * (1 - t) ** power + .004
        f = np.maximum(f, r - np.sqrt((x - cx) ** 2 + (y - cy) ** 2))
    return f


def _hook(x0, y0, ang, length, bend):
    """A curve leaving (x0, y0) heading {@code ang} (radians), {@code length} long, curling by {@code bend}."""
    def c(t):
        a = ang + bend * t * t
        # integrate the turning heading roughly: sum small steps
        n = 8
        px, py = x0, y0
        for i in range(n):
            ti = t * (i + .5) / n
            ai = ang + bend * ti * ti
            px += math.cos(ai) * length * t / n
            py += math.sin(ai) * length * t / n
        return px, py
    return c


def _wisp_field(kind, rng):
    """A signed field for one wisp's shape (positive inside), 64 x 64: a body and tapering, curling tongues, like smoke
    or a flame blown sideways, its edges jagged."""
    h = w = CELL
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    x = (xx - w / 2) / (w / 2)
    y = (yy - h / 2) / (h / 2)
    if kind == 0:
        # A billow with tongues curling up and over to the right, two flicking out low on the left
        f = .34 - np.sqrt(((x + .05) * 1.05) ** 2 + ((y - .2) * 1.3) ** 2)
        for x0, y0, ang, ln, bend, r0 in ((-.25, .0, -1.9, .85, 2.2, .2), (.0, -.05, -1.5, .9, 2.6, .22), (.25, .05, -1.1, .7, 2.4, .16),
                                         (-.3, .35, 2.9, .6, -1.6, .14), (.2, .4, .3, .55, 1.4, .12)):
            f = np.maximum(f, _stroke(x, y, _hook(x0, y0, ang, ln, bend), r0))
    elif kind == 1:
        # A curl: a body with a thick tongue sweeping out and curling back over it, a thin one flicking off
        f = .27 - np.sqrt(((x + .12) * 1.1) ** 2 + ((y - .12) * 1.2) ** 2)
        f = np.maximum(f, _stroke(x, y, _hook(.05, .32, -.2, 1.3, -4.2), .24, 1.2))
        f = np.maximum(f, _stroke(x, y, _hook(-.35, -.05, -2.3, .7, 2.2), .13))
        f = np.maximum(f, _stroke(x, y, _hook(-.4, .35, 2.6, .5, 1.5), .1))
    else:
        # A flame of smoke: a low body and three tongues rising, swaying
        f = .3 - np.sqrt((x * .95) ** 2 + ((y - .45) * 1.6) ** 2)
        for x0, ang, ln, bend, r0 in ((-.3, -1.75, .95, .9, .17), (.0, -1.55, 1.25, -.8, .22), (.3, -1.35, .85, -1.1, .15)):
            f = np.maximum(f, _stroke(x, y, _hook(x0, .35, ang, ln, bend), r0))
    # Jagged edges: a fine noise nibbling at them
    f += .05 * _noise(rng, h, w, ((4, 1.0), (8, .6)))
    f -= np.clip(np.maximum(np.abs(x), np.abs(y)) - .94, 0, 1) * 4
    return f


def _paint(mask, rng, pink=True):
    """Colours a shape as the painted smoke: outline, body, brighter core, cyan hottest, pink flecks."""
    h, w = mask.shape
    out = np.zeros((h, w, 4), np.uint8)
    depth = _depth(mask)
    hot = _noise(rng, h, w, ((8, 1.0), (16, .6)))
    for yy in range(h):
        for xx in range(w):
            if not mask[yy, xx]:
                continue
            d = depth[yy, xx]
            n = hot[yy, xx]
            if d <= 1:
                c = NAVY
            elif d <= 3:
                c = DEEP if n < .15 else BLUE
            elif d <= 5:
                c = BLUE if n < 0 else BRIGHT
            else:
                c = BRIGHT if n < -.1 else CYAN
            if pink and d >= 3 and n > .42 and (xx * 7 + yy * 3) % 4 == 0:
                c = PINK
            out[yy, xx] = c + (255,)
    return out


def wisps_texture():
    """256 x 256: a 4 x 4 sheet. Rows 0 to 2: three wisps, each in four stages (whole, torn, in shreds, last scraps).
    Row 3: a cyan flame, a cluster of pink flecks, a jagged shard of smoke, a bright spark."""
    sheet = np.zeros((CELL * 4, CELL * 4, 4), np.uint8)
    for kind in range(3):
        rng = np.random.default_rng(5301 + kind)
        field = _wisp_field(kind, rng)
        holes = _noise(np.random.default_rng(5311 + kind), CELL, CELL, ((6, 1.0), (12, .5)))
        for stage in range(4):
            # Torn more at each stage: the shape thins and holes open in it, then only shreds are left
            mask = (field > stage * .035) & (holes < .7 - stage * .3)
            img = _paint(mask, np.random.default_rng(5321 + kind * 4 + stage))
            sheet[kind * CELL:(kind + 1) * CELL, stage * CELL:(stage + 1) * CELL] = img
    rng = np.random.default_rng(5340)
    yy, xx = np.mgrid[0:CELL, 0:CELL].astype(np.float32)
    x = (xx - CELL / 2) / (CELL / 2)
    y = (yy - CELL / 2) / (CELL / 2)
    # A cyan flame: spikes rising from a base
    f = .35 - np.sqrt((x * 1.6) ** 2 + ((y - .55) * 2) ** 2)
    for cx, top, wd in ((0, -.9, .18), (-.28, -.4, .12), (.27, -.55, .12), (-.12, -.65, .1), (.14, -.75, .1)):
        f = np.maximum(f, wd - np.abs(x - cx) * (1 + (y - top) * -0 + 1.5) - np.clip(top - y, 0, 9) * 9 - np.clip(y - .6, 0, 9) * 9)
    f += .05 * _noise(rng, CELL, CELL)
    mask = f > 0
    flame = np.zeros((CELL, CELL, 4), np.uint8)
    depth = _depth(mask)
    for j in range(CELL):
        for i in range(CELL):
            if mask[j, i]:
                d = depth[j, i]
                flame[j, i] = (BLUE if d <= 1 else CYAN if d <= 4 else (210, 252, 255)) + (255,)
    sheet[3 * CELL:4 * CELL, 0:CELL] = flame
    # Pink flecks
    flecks = np.zeros((CELL, CELL, 4), np.uint8)
    for k in range(9):
        cx, cy = rng.uniform(12, 52), rng.uniform(12, 52)
        r = rng.uniform(3, 7)
        ang = rng.uniform(0, math.pi)
        for j in range(CELL):
            for i in range(CELL):
                dx, dy = i - cx, j - cy
                u = dx * math.cos(ang) + dy * math.sin(ang)
                v = -dx * math.sin(ang) + dy * math.cos(ang)
                if (u / r) ** 2 + (v / (r * .45)) ** 2 < 1:
                    flecks[j, i] = (PINK if (u / r) ** 2 + (v / (r * .45)) ** 2 > .35 else (255, 220, 250)) + (255,)
    sheet[3 * CELL:4 * CELL, CELL:2 * CELL] = flecks
    # A jagged shard of smoke
    f = .5 - np.abs(x + y * .2) * 2.4 - np.abs(y) * .6 + .2 * _noise(rng, CELL, CELL)
    sheet[3 * CELL:4 * CELL, 2 * CELL:3 * CELL] = _paint(f > 0, rng, pink=False)
    # A bright spark: a four-pointed star
    star = np.zeros((CELL, CELL, 4), np.uint8)
    s = np.abs(x) * np.abs(y) * 40 + np.sqrt(x * x + y * y) * 1.2
    star[s < .55] = CYAN + (255,)
    star[s < .25] = (230, 255, 255, 255)
    sheet[3 * CELL:4 * CELL, 3 * CELL:4 * CELL] = star
    return Image.fromarray(sheet, "RGBA")


# Billows of mist, lobes as (x, y, radius) in -1 to 1, listed back to front (the lower ones in front)
_PUFFS = (
    ((-.16, .04, .4), (.32, .1, .36), (-.54, .3, .3), (.62, .36, .26), (.06, .46, .34), (-.34, .54, .26)),
    ((0, -.3, .34), (-.34, .04, .34), (.34, .0, .36), (.02, .34, .42), (-.5, .46, .22), (.46, .5, .22)),
    ((-.62, .36, .22), (-.3, .2, .3), (.06, .16, .32), (.42, .24, .28), (.7, .42, .18), (-.12, .48, .28), (.26, .52, .26)),
    ((-.24, -.22, .3), (.16, -.02, .32), (-.44, .16, .3), (-.06, .3, .38), (.4, .38, .26), (-.56, .52, .2)),
)


def _puff(kind, rng):
    """One billow of mist, 64 x 64: round lobes heaped together as a bank of smoke rolls, its edges jagged. Returns its
    field (positive inside), the light on each pixel (-1 to 1, from above and the left, each lobe rounded) and the
    seams where a lobe in front overlaps one behind. Kinds: a low, wide bank; a taller heap; a long drift; a heap
    leaning over."""
    h = w = CELL
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    x = (xx - w / 2) / (w / 2)
    y = (yy - h / 2) / (h / 2)
    jag = .05 * _noise(rng, h, w, ((4, 1.0), (8, .6)))
    f = np.full(x.shape, -9.0, np.float32)
    light = np.zeros(x.shape, np.float32)
    seam = np.zeros(x.shape, bool)
    for cx, cy, r in _PUFFS[kind]:
        # A little wider than tall, as smoke rolls
        g = r - np.sqrt(((x - cx) * .92) ** 2 + ((y - cy) * 1.08) ** 2) + jag
        inside = g > 0
        # In front of what is already there: its rim over the lobes behind is a seam
        # (only along its upper rim, and broken here and there, as a painter's line)
        seam = (seam & ~inside) | (inside & (g < .05) & (f > .02) & (y - cy < r * .3) & (jag > -.025))
        lit = np.clip(-(y - cy) / r * .8 - (x - cx) / r * .35 + .15, -1, 1)
        light = np.where(inside, lit, light)
        f = np.maximum(f, g)
    f -= np.clip(np.maximum(np.abs(x), np.abs(y)) - .94, 0, 1) * 4
    return f, light, seam


def _paint_mist(mask, light, seam, rng):
    """Colours a billow of mist as the painted smoke, quieter than a wisp: a night-blue outline and seams, each lobe
    rounded by the light (bright blue on top, royal blue, deep blue below), a rare speck of cyan, no pink."""
    h, w = mask.shape
    out = np.zeros((h, w, 4), np.uint8)
    depth = _depth(mask)
    n = _noise(rng, h, w, ((4, 1.0), (8, .5)))
    for yy in range(h):
        for xx in range(w):
            if not mask[yy, xx]:
                continue
            l = light[yy, xx] + .12 * n[yy, xx]
            if depth[yy, xx] <= 1 or seam[yy, xx]:
                c = NAVY
            elif l > .62:
                c = CYAN if n[yy, xx] > .55 else BRIGHT
            elif l > .2:
                c = BRIGHT if l > .42 else BLUE
            elif l > -.35:
                c = BLUE
            else:
                c = DEEP
            out[yy, xx] = c + (255,)
    return out


def mist_texture():
    """256 x 256: a 4 x 4 sheet of billows of mist (Dispersal Form's great mist), four shapes (a bank, a heap, a long
    drift, a leaning heap), one a row, each in four stages: whole, holed, in shreds, last scraps as it disperses."""
    sheet = np.zeros((CELL * 4, CELL * 4, 4), np.uint8)
    for kind in range(4):
        field, light, seam = _puff(kind, np.random.default_rng(5371 + kind))
        holes = _noise(np.random.default_rng(5381 + kind), CELL, CELL, ((6, 1.0), (12, .5)))
        for stage in range(4):
            mask = (field > stage * .04) & (holes < .78 - stage * .32)
            img = _paint_mist(mask, light, seam, np.random.default_rng(5391 + kind * 4 + stage))
            sheet[kind * CELL:(kind + 1) * CELL, stage * CELL:(stage + 1) * CELL] = img
    return Image.fromarray(sheet, "RGBA")


def ribbon_texture():
    """16 x 64: a jagged ribbon of smoke, U across it, V along it (tiling): night-blue torn edges, royal blue, a cyan
    streak down its middle."""
    w, h = 64, 16
    rng = np.random.default_rng(5350)
    top = 2 + 3 * (.5 + .5 * _noise(rng, 1, w * 4, ((8, 1.0), (16, .5)))[0, ::4])
    bottom = 13 - 3 * (.5 + .5 * _noise(rng, 1, w * 4, ((8, 1.0), (16, .5)))[0, ::4])
    out = np.zeros((h, w, 4), np.uint8)
    for x in range(w):
        for y in range(h):
            if top[x] <= y <= bottom[x]:
                d = min(y - top[x], bottom[x] - y)
                c = NAVY if d < 1.2 else BLUE if d < 2.6 else BRIGHT if d < 3.6 else CYAN
                out[y, x] = c + (255,)
    return Image.fromarray(out, "RGBA").transpose(Image.Transpose.TRANSPOSE)


# ---------------------------------------------------------------- icons

def _icon(draw):
    return ck.icon(draw, BG, NIGHT)


def _blob(d, S, cx, cy, r, c, edge=NAVY):
    d.ellipse(((cx - r) * S - 1, (cy - r) * S - 1, (cx + r) * S + 1, (cy + r) * S + 1), fill=ck.a(edge))
    d.ellipse(((cx - r) * S, (cy - r) * S, (cx + r) * S, (cy + r) * S), fill=ck.a(c))


def wisp_shot_icon():
    def draw(d, img, S):
        g.glow_spot(img, .66 * S, .36 * S, .26 * S, VIOLET, .8)
        for k, (x, y, r) in enumerate(((.24, .74, .06), (.36, .62, .08), (.5, .5, .1))):
            _blob(d, S, x, y, r, BLUE)
        _blob(d, S, .66, .36, .16, BRIGHT)
        _blob(d, S, .66, .36, .07, CYAN, CYAN)
    return _icon(draw)


def smoke_step_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .4 * S, VIOLET, .6)
        for x in (.22, .78):
            for k in range(3):
                _blob(d, S, x + (k - 1) * .07, .62 - k * .1, .09 - k * .015, BLUE if k else BRIGHT)
        for k in range(4):
            x = .32 + k * .1
            d.line((x * S, .5 * S, (x + .06) * S, .5 * S), fill=ck.a(CYAN), width=1)
    return _icon(draw)


def smoke_nova_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .55 * S, .4 * S, VIOLET, .8)
        for k in range(8):
            a = k * math.pi / 4
            _blob(d, S, .5 + math.cos(a) * .32, .55 + math.sin(a) * .2, .08, BLUE if k % 2 else BRIGHT)
        d.polygon([(.44 * S, .66 * S), (.5 * S, .3 * S), (.56 * S, .66 * S)], fill=ck.a(CYAN))
    return _icon(draw)


def smoke_cyclone_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .3 * S, CYAN, .7)
        for k in range(3):
            r = .18 + k * .1
            d.arc(((.5 - r) * S, (.5 - r * .8) * S, (.5 + r) * S, (.5 + r * .8) * S), k * 60, k * 60 + 250, fill=ck.a(NAVY), width=max(1, S // 10))
            d.arc(((.5 - r) * S, (.5 - r * .8) * S, (.5 + r) * S, (.5 + r * .8) * S), k * 60 + 20, k * 60 + 230, fill=ck.a(BRIGHT if k else CYAN),
                  width=max(1, S // 20))
        _blob(d, S, .62, .3, .04, PINK, PINK)
    return _icon(draw)


def dispersal_form_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .4 * S, VIOLET, .8)
        _blob(d, S, .5, .28, .13, BLUE)
        _blob(d, S, .5, .56, .2, BLUE)
        _blob(d, S, .42, .8, .1, DEEP)
        _blob(d, S, .62, .84, .07, DEEP)
        d.ellipse((.43 * S, .26 * S, .47 * S, .3 * S), fill=ck.a(CYAN))
        d.ellipse((.53 * S, .26 * S, .57 * S, .3 * S), fill=ck.a(CYAN))
        _blob(d, S, .5, .56, .08, CYAN, BRIGHT)
    return _icon(draw)


ICONS = (("wisp_shot", wisp_shot_icon), ("smoke_step", smoke_step_icon), ("smoke_nova", smoke_nova_icon),
         ("smoke_cyclone", smoke_cyclone_icon), ("dispersal_form", dispersal_form_icon))


def _cover(d, img, W, H):
    # A swirl of smoke round a cyan flame, silver corners
    cx, cy = W / 2, H / 2
    for k in range(3):
        r = 8 + k * 5
        d.arc((cx - r, cy - r, cx + r, cy + r), k * 70, k * 70 + 240, fill=(BRIGHT if k else CYAN) + (255,), width=2)
    d.polygon([(cx - 3, cy + 4), (cx, cy - 7), (cx + 3, cy + 4)], fill=CYAN + (255,))
    d.ellipse((cx - 1, cy, cx + 1, cy + 2), fill=(255, 255, 255, 255))
    for x, y in ((8, 8), (W - 9, 8), (8, H - 9), (W - 9, H - 9)):
        d.ellipse((x - 2, y - 2, x + 2, y + 2), outline=SILVER + (255,), width=1)


def main():
    g.save(wisps_texture(), "textures/entity/smoke/wisps.png")
    g.save(ribbon_texture(), "textures/entity/smoke/ribbon.png")
    g.save(mist_texture(), "textures/entity/smoke/mist.png")
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    hide = [(14, 14, 48), (26, 26, 88), (44, 48, 150), (70, 90, 210)]
    tex = ck.codex_texture(hide, SILVER, SILVER_DARK, CYAN, _cover, 5360)
    ck.write_book("dispersement_codex", ck.codex_icon((14, 14, 48), (34, 36, 120), (60, 80, 200), SILVER, SILVER_DARK, CYAN), tex)
    ck.write_ring("dispersement", ck.ring((14, 14, 48), SILVER, (255, 255, 255), SILVER_DARK, BLUE, CYAN))


if __name__ == "__main__":
    main()
