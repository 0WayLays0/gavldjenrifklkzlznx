#!/usr/bin/env python3
"""Alphard's art (Hydra's arsenal of transfiguration): living flesh (dark, creased, veined in red, with pale nodules),
ridged bone, a band of glowing veins, a maw (lips, a ring of teeth, a dark throat), the ten spell icons, the Codex of
Alphard (a cover of dark hide grown over with bone, a red eye-gem) and its affinity ring.
Called by gen_assets.py (run that one, or this file alone). Original art, drawn here from noise and shapes: the
look follows the user's brief (organic mutations, bone growths, dark flesh, living textures, brutal transformations);
the shapes and colours are this file's own.
"""
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import codex_kit as ck
import gen_assets as g

FLESH_DARK = (40, 10, 16)
FLESH = (92, 26, 36)
FLESH_LIGHT = (150, 58, 66)
VEIN = (220, 52, 64)
BONE = (226, 212, 184)
BONE_DARK = (150, 128, 100)
BG = (26, 8, 12)
NIGHT = (8, 2, 4)


def _tile_noise(size, cells, seed, octaves=4):
    """Smooth noise that tiles, 0 to 1 (value noise on a wrapping grid, octaves added)."""
    rng = np.random.default_rng(seed)
    out = np.zeros((size, size))
    amp, total = 1.0, 0.0
    for o in range(octaves):
        n = cells * 2 ** o
        grid = rng.random((n, n))
        ys = np.arange(size) / size * n
        y0 = np.floor(ys).astype(int)
        fy = ys - y0
        fy = fy * fy * (3 - 2 * fy)
        x0, fx = y0, fy
        a = grid[y0 % n][:, x0 % n]
        b = grid[y0 % n][:, (x0 + 1) % n]
        c = grid[(y0 + 1) % n][:, x0 % n]
        d = grid[(y0 + 1) % n][:, (x0 + 1) % n]
        top = a + (b - a) * fx[None, :]
        bot = c + (d - c) * fx[None, :]
        out += amp * (top + (bot - top) * fy[:, None])
        total += amp
        amp *= .5
    return out / total


def _cells(size, count, seed):
    """Distance to the nearest and second nearest of {count} points scattered on a wrapping square (for creases)."""
    rng = np.random.default_rng(seed)
    pts = rng.random((count, 2)) * size
    yy, xx = np.mgrid[0:size, 0:size].astype(float)
    d1 = np.full((size, size), 1e9)
    d2 = np.full((size, size), 1e9)
    for px, py in pts:
        dx = np.abs(xx - px)
        dy = np.abs(yy - py)
        dx = np.minimum(dx, size - dx)
        dy = np.minimum(dy, size - dy)
        d = np.hypot(dx, dy)
        d2 = np.where(d < d1, d1, np.minimum(d2, d))
        d1 = np.minimum(d1, d)
    return d1, d2


def _ramp(t, stops):
    """Colours along t (0 to 1) between the stops [(t, (r, g, b)), ...]."""
    out = np.zeros(t.shape + (3,))
    for (t0, c0), (t1, c1) in zip(stops, stops[1:]):
        m = (t >= t0) & (t <= t1)
        k = ((t - t0) / max(1e-6, t1 - t0))[m]
        out[m] = np.array(c0) + (np.array(c1) - np.array(c0)) * k[:, None]
    return out


def _ridged(size, cells, seed, octaves=4):
    """Ridged noise that tiles (1 where the noise crosses its middle): networks of thin lines, like veins."""
    n = _tile_noise(size, cells, seed, octaves)
    return 1 - np.abs(n * 2 - 1)


def _warp_stripes(size, freq, seed, warp=18.0):
    """Fibres that tile: fine stripes along x, bent and pulled about by a smooth warp (0 to 1)."""
    w1 = _tile_noise(size, 2, seed, 3)
    w2 = _tile_noise(size, 3, seed + 1, 3)
    yy, xx = np.mgrid[0:size, 0:size].astype(float)
    phase = (yy + (w1 - .5) * warp * 2 + (w2 - .5) * warp) / size * freq * 2 * math.pi
    return .5 + .5 * np.sin(phase)


def _shade(height, strength=2.2, light=(-.6, -.7, .9)):
    """Light falling on a height field (tiling): (diffuse 0 to 1, a wet highlight 0 to 1)."""
    gx = (np.roll(height, -1, 1) - np.roll(height, 1, 1)) * strength
    gy = (np.roll(height, -1, 0) - np.roll(height, 1, 0)) * strength
    n = np.dstack([-gx, -gy, np.ones_like(height)])
    n /= np.linalg.norm(n, axis=2, keepdims=True)
    l = np.array(light) / np.linalg.norm(light)
    diffuse = np.clip((n * l).sum(2), 0, 1)
    h = l + np.array((0, 0, 1.0))
    h /= np.linalg.norm(h)
    spec = np.clip((n * h).sum(2), 0, 1) ** 40
    return diffuse, spec


def _blend(rgb, colour, k):
    return rgb * (1 - k[..., None]) + np.array(colour, float) * k[..., None]


def flesh_texture(size=128):
    """Living flesh that tiles: dark wet muscle swollen in lumps, faint fibres running through it, pale sinew showing
    through here and there, a fine net of dark violet veins with red capillaries, and a wet sheen on the swellings."""
    fibres = _warp_stripes(size, 30, 601, 16)
    swell = _tile_noise(size, 3, 602, 4)
    lumps = _tile_noise(size, 5, 603, 3)
    veins = np.clip((_ridged(size, 3, 604, 5) - .93) / .05, 0, 1)
    veins2 = np.clip((_ridged(size, 5, 608, 4) - .95) / .04, 0, 1) * .6
    capill = np.clip((_ridged(size, 8, 605, 3) - .94) / .05, 0, 1) * .45
    height = .5 * swell + .35 * lumps + .025 * fibres + .06 * (veins + veins2)
    diffuse, spec = _shade(height, 7.0)
    t = np.clip(.1 + .55 * swell + .35 * lumps, 0, 1)
    rgb = _ramp(t, [(0, (24, 7, 10)), (.35, (52, 13, 19)), (.65, (84, 22, 29)), (1, (118, 40, 44))])
    rgb *= (.93 + .07 * fibres)[..., None]
    # Sinew: a pale, pinkish film over some of it
    sinew = np.clip((_tile_noise(size, 4, 606, 4) - .64) / .14, 0, 1) * (.6 + .4 * _warp_stripes(size, 44, 607, 8))
    rgb = _blend(rgb, (170, 116, 112), sinew * .4)
    # Veins, dark violet, raised; capillaries, red
    rgb = _blend(rgb, (38, 12, 34), np.maximum(veins, veins2) * .8)
    rgb = _blend(rgb, (150, 26, 38), capill * (1 - veins))
    # Light, and the wet sheen
    rgb *= (.5 + .65 * diffuse)[..., None]
    rgb += np.array((255, 214, 210)) * (spec * .5 * (.3 + .7 * lumps))[..., None]
    out = np.dstack([np.clip(rgb, 0, 255), np.full((size, size), 255)]).astype(np.uint8)
    return Image.fromarray(out, "RGBA")


def bone_texture(size=64):
    """Bone that tiles: old ivory yellowed in patches, a faint grain running along it (V), small pits, a few hairline
    cracks, lit from above."""
    grain = _warp_stripes(size, 14, 611, 5).T
    patch = _tile_noise(size, 3, 612, 4)
    fine = _tile_noise(size, 10, 613, 2)
    pores = np.clip((_tile_noise(size, 24, 614, 1) - .84) / .08, 0, 1)
    cracks = np.clip((_ridged(size, 2, 615, 4) - .965) / .03, 0, 1)
    height = .55 * patch + .08 * grain + .12 * fine - .15 * pores - .12 * cracks
    diffuse, spec = _shade(height, 3.0)
    t = np.clip(.35 + .5 * patch + .15 * (fine - .5), 0, 1)
    rgb = _ramp(t, [(0, (164, 142, 108)), (.4, (200, 184, 148)), (.75, (226, 216, 190)), (1, (240, 234, 218))])
    rgb *= (.96 + .04 * grain)[..., None]
    rgb = _blend(rgb, (112, 88, 64), pores * .6)
    rgb = _blend(rgb, (96, 74, 56), cracks * .5)
    rgb *= (.7 + .38 * diffuse)[..., None]
    rgb += np.array((255, 250, 235)) * (spec * .12)[..., None]
    out = np.dstack([np.clip(rgb, 0, 255), np.full((size, size), 255)]).astype(np.uint8)
    return Image.fromarray(out, "RGBA")


def vein_band(w=128, h=16):
    """A band of glowing veins (U along it, V across): a bright wandering line with branches, drawn added (white on
    black: the game tints it)."""
    img = np.zeros((h, w))
    rng = np.random.default_rng(521)
    yy, xx = np.mgrid[0:h, 0:w].astype(float)
    for k in range(3):
        phase, amp, freq, width = rng.random() * 6.28, 2 + rng.random() * 3, 2 + k, .9 + .5 * (k == 0)
        y = h / 2 + amp * np.sin(xx / w * 2 * math.pi * freq + phase) * (1 if k == 0 else .6)
        img = np.maximum(img, np.exp(-((yy - y) / width) ** 2) * (1 if k == 0 else .6))
    img = np.maximum(img, .35 * np.exp(-((yy - h / 2) / (h * .28)) ** 2))
    c = (np.clip(img, 0, 1) * 255).astype(np.uint8)
    out = np.dstack([c, c, c, np.full((h, w), 255, np.uint8)])
    return Image.fromarray(out, "RGBA")


def maw_texture(size=128):
    """A maw seen from the front, on a disc (its middle at the centre): swollen wet lips of the flesh, two rings of
    yellowed teeth pointing in (shaded from root to tip), a throat going down into the dark, folds along it. Outside the
    lips: clear."""
    flesh = np.asarray(flesh_texture(size).convert("RGB"), float)
    yy, xx = np.mgrid[0:size, 0:size].astype(float)
    c = size / 2 - .5
    r = np.hypot(xx - c, yy - c) / (size / 2)
    a = np.arctan2(yy - c, xx - c)
    # Lips: a swollen ring, lit from above; then the gullet, darker and darker towards the middle
    lip = np.clip(1 - np.abs(r - .84) / .14, 0, 1)
    depth = np.clip((r - .05) / .7, 0, 1)
    folds = .5 + .5 * np.sin(a * 11 + r * 9)
    rgb = flesh * (.25 + .75 * depth ** 1.6)[..., None] * (.75 + .25 * folds)[..., None]
    lit = np.clip(.6 - .5 * np.sin(a) * (r - .84) / .14, 0, 1.2)
    rgb = np.where((lip > 0)[..., None], flesh * (.7 + .6 * lip * lit)[..., None], rgb)
    rgb += (np.array((255, 220, 220)) * (np.clip(lip - .75, 0, 1) * 1.6 * np.clip(-np.sin(a), 0, 1))[..., None])
    alpha = np.where(r <= .98, 255, 0)
    img = Image.fromarray(np.dstack([np.clip(rgb, 0, 255), alpha]).astype(np.uint8), "RGBA")
    # Teeth, drawn larger then shrunk: shaded from a dark root to a pale tip
    k = 4
    S = size * k
    big = img.resize((S, S), Image.LANCZOS)
    d = ImageDraw.Draw(big)
    C = S / 2
    rng = np.random.default_rng(531)
    for ring, (r0, r1, n) in enumerate(((.74, .5, 20), (.62, .42, 14))):
        for i in range(n):
            ang = (i + .5 * ring) / n * 2 * math.pi + rng.random() * .1
            half = math.pi / n * .75
            tip_r = r1 - rng.random() * .06
            steps = 8
            for s_ in range(steps):
                t0, t1 = s_ / steps, (s_ + 1) / steps
                ra, rb = r0 + (tip_r - r0) * t0, r0 + (tip_r - r0) * t1
                wa, wb = half * (1 - t0), half * (1 - t1)
                col = tuple(int(v) for v in np.array((96, 74, 54)) + (np.array((236, 226, 196)) - np.array((96, 74, 54))) * (t0 ** .6))
                if ring:
                    col = tuple(int(v * .8) for v in col)
                pts = [(C + math.cos(ang - wa) * S / 2 * ra, C + math.sin(ang - wa) * S / 2 * ra),
                       (C + math.cos(ang - wb) * S / 2 * rb, C + math.sin(ang - wb) * S / 2 * rb),
                       (C + math.cos(ang + wb) * S / 2 * rb, C + math.sin(ang + wb) * S / 2 * rb),
                       (C + math.cos(ang + wa) * S / 2 * ra, C + math.sin(ang + wa) * S / 2 * ra)]
                d.polygon(pts, fill=col + (255,))
            d.line([(C + math.cos(ang - half * .3) * S / 2 * r0, C + math.sin(ang - half * .3) * S / 2 * r0),
                    (C + math.cos(ang) * S / 2 * tip_r, C + math.sin(ang) * S / 2 * tip_r)], fill=(255, 250, 236, 200), width=k)
    return big.resize((size, size), Image.LANCZOS)


# ---------------------------------------------------------------- icons
# Drawn at 64 with the textures themselves (flesh, bone), each shape lit as if raised and edged in dark, then shrunk.

_TEX = {}


def _tex(name, S):
    """The material's colour for an icon: its texture blurred to its broad shading (fine detail is lost at 16 pixels
    and only muddies the shape)."""
    key = (name, S)
    if key not in _TEX:
        src = {"flesh": flesh_texture, "bone": bone_texture}[name]().convert("RGB").resize((S, S), Image.LANCZOS)
        soft = np.asarray(src.filter(ImageFilter.GaussianBlur(S / 9)), float)
        mean = soft.reshape(-1, 3).mean(0)
        base = np.array((118, 32, 42) if name == "flesh" else (228, 216, 188), float)
        _TEX[key] = np.clip(base + (soft - mean) * 1.6, 0, 255)
    return _TEX[key]


def _mat(img, S, material, shape, tint=1.0, edge=(10, 2, 4)):
    """Paints {material} ("flesh" or "bone") through the shape {shape}(draw) draws (white on black), raised and edged."""
    m = Image.new("L", (S, S), 0)
    shape(ImageDraw.Draw(m))
    mask = np.asarray(m, float) / 255
    blur = np.asarray(m.filter(ImageFilter.GaussianBlur(S / 22)), float) / 255
    lit = np.roll(np.roll(blur, 2, 0), 2, 1) - np.roll(np.roll(blur, -2, 0), -2, 1)
    light = np.clip(1 + lit * 2.4 - (1 - blur) * .7, .3, 1.9)
    tex = _tex(material, S) * light[..., None] * tint
    grown = np.asarray(m.filter(ImageFilter.MaxFilter(5)), float) / 255
    base = np.asarray(img, float)
    out = base.copy()
    ring = np.clip(grown - mask, 0, 1)
    out[..., :3] = out[..., :3] * (1 - ring[..., None]) + np.array(edge, float) * ring[..., None]
    out[..., :3] = out[..., :3] * (1 - mask[..., None]) + np.clip(tex, 0, 255) * mask[..., None]
    out[..., 3] = np.maximum(base[..., 3], np.maximum(mask, ring) * 255)
    img.paste(Image.fromarray(out.astype(np.uint8), "RGBA"))


def _worm(pts, w0, w1, S):
    """A shape: a worm along the points (x, y in 0 to 1), {w0} thick at its start and {w1} at its end."""
    def shape(d):
        n = 40
        for i in range(n + 1):
            t = i / n
            seg = t * (len(pts) - 1)
            k = min(len(pts) - 2, int(seg))
            f = seg - k
            x = pts[k][0] + (pts[k + 1][0] - pts[k][0]) * f
            y = pts[k][1] + (pts[k + 1][1] - pts[k][1]) * f
            r = (w0 + (w1 - w0) * t) * S / 2
            d.ellipse((x * S - r, y * S - r, x * S + r, y * S + r), fill=255)
    return shape


def _horn(x0, y0, x1, y1, w, S):
    """A shape: a horn from a root {w} wide at (x0, y0) to a point at (x1, y1)."""
    def shape(d):
        dx, dy = x1 - x0, y1 - y0
        n = math.hypot(dx, dy) or 1
        px, py = -dy / n * w / 2, dx / n * w / 2
        d.polygon([((x0 + px) * S, (y0 + py) * S), ((x0 - px) * S, (y0 - py) * S), (x1 * S, y1 * S)], fill=255)
        d.ellipse(((x0 - w / 2) * S, (y0 - w / 2) * S, (x0 + w / 2) * S, (y0 + w / 2) * S), fill=255)
    return shape


def _oval(x0, y0, x1, y1, S):
    return lambda d: d.ellipse((x0 * S, y0 * S, x1 * S, y1 * S), fill=255)


def _icon(draw):
    return ck.icon(draw, BG, NIGHT)


def parasite_limb_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .9 * S, .4 * S, VEIN, .7)
        _mat(img, S, "flesh", _oval(.14, .8, .86, 1.02, S), .9)
        _mat(img, S, "bone", _horn(.56, .2, .82, .06, .09, S))
        _mat(img, S, "bone", _horn(.56, .2, .7, .02, .08, S))
        _mat(img, S, "bone", _horn(.47, .52, .24, .46, .07, S))
        _mat(img, S, "flesh", _worm([(.5, .9), (.38, .7), (.56, .48), (.44, .32), (.58, .18)], .22, .1, S), 1.3)
    return _icon(draw)


def twisted_spine_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .88 * S, .35 * S, VEIN, .8)
        _mat(img, S, "bone", _horn(.3, .9, .16, .42, .12, S), .8)
        _mat(img, S, "bone", _horn(.7, .9, .86, .48, .12, S), .8)
        _mat(img, S, "bone", _horn(.5, .92, .54, .06, .24, S), 1.1)
        _mat(img, S, "flesh", _oval(.08, .8, .92, 1.04, S), 1.1)
    return _icon(draw)


def malleable_flesh_icon():
    def draw(d, img, S):
        d.ellipse((.4 * S, .06 * S, .6 * S, .26 * S), fill=ck.a((30, 24, 28)))
        d.rounded_rectangle((.32 * S, .24 * S, .68 * S, .96 * S), radius=int(.1 * S), fill=ck.a((30, 24, 28)))
        for k, y in enumerate((.32, .52, .72, .9)):
            _mat(img, S, "flesh", _worm([(.2, y + .06), (.5, y - .03), (.8, y + .05)], .14, .12, S), 1.2 - .1 * k)
    return _icon(draw)


def carnivorous_ground_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .78 * S, .45 * S, VEIN, .6)
        for k, (x, h) in enumerate(((.2, .36), (.4, .2), (.62, .28), (.82, .4))):
            _mat(img, S, "bone", _horn(x + .03, h + .08, x + .08, h - .06, .06, S))
            _mat(img, S, "flesh", _worm([(x, .82), (x - .06, h + .25), (x + .04, h + .08)], .12, .06, S), 1.2)
        _mat(img, S, "flesh", _oval(.02, .7, .98, 1.04, S), .9)
    return _icon(draw)


def reinterpretation_icon():
    def draw(d, img, S):
        d.rectangle((0, 0, S, S), fill=ck.a((70, 66, 64)))
        for row, y in enumerate((0, .25, .5, .75)):
            d.line((0, y * S, S, y * S), fill=ck.a((44, 42, 40)), width=2)
            for x in ((.0, .5) if row % 2 == 0 else (.25, .75)):
                d.line((x * S, y * S, x * S, (y + .25) * S), fill=ck.a((44, 42, 40)), width=2)
        _mat(img, S, "flesh", _oval(.12, .12, .88, .88, S), 1.1)
        maw = maw_texture(S).resize((int(S * .62), int(S * .62)), Image.LANCZOS)
        img.alpha_composite(maw, (int(S * .19), int(S * .19)))
    return _icon(draw)


def forced_mutation_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .42 * S, VEIN, .8)
        _mat(img, S, "flesh", _oval(.2, .06, .8, .96, S), 1.1)
        d.line([(.5 * S, .1 * S), (.44 * S, .3 * S), (.55 * S, .52 * S), (.46 * S, .72 * S), (.52 * S, .92 * S)], fill=ck.a((255, 90, 100)), width=max(2, S // 22))
        g.glow_spot(img, .5 * S, .5 * S, .15 * S, (255, 120, 120), .8)
    return _icon(draw)


def aberrant_carapace_icon():
    def draw(d, img, S):
        _mat(img, S, "bone", _horn(.2, .3, .02, .1, .1, S))
        _mat(img, S, "bone", _horn(.8, .3, .98, .1, .1, S))
        _mat(img, S, "bone", _horn(.5, .14, .5, .0, .1, S))
        _mat(img, S, "flesh", lambda q: q.polygon([(.5 * S, .1 * S), (.86 * S, .26 * S), (.8 * S, .78 * S), (.5 * S, .96 * S), (.2 * S, .78 * S),
                                                    (.14 * S, .26 * S)], fill=255), .9)
        for y in (.28, .48, .68):
            _mat(img, S, "bone", _worm([(.24, y + .04), (.5, y - .02), (.76, y + .04)], .09, .09, S))
    return _icon(draw)


def garden_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .7 * S, .45 * S, VEIN, .6)
        for k, x in enumerate((.12, .3, .5, .7, .88)):
            top = .12 + abs(x - .5) * .9
            _mat(img, S, "flesh", _worm([(x, .9), ((x + .5) / 2, top + .06), (.5, .1)], .1, .05, S), 1 - .08 * abs(k - 2))
        for x in (.3, .5, .7):
            g.glow_spot(img, x * S, .78 * S, .1 * S, (255, 70, 80), 1.2)
            _mat(img, S, "flesh", _oval(x - .06, .72, x + .06, .86, S), 1.5)
    return _icon(draw)


def bloom_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .35 * S, VEIN, .9)
        for i in range(6):
            ang = i / 6 * 2 * math.pi - math.pi / 2
            x, y = .5 + math.cos(ang) * .25, .5 + math.sin(ang) * .25
            _mat(img, S, "flesh", _oval(x - .17, y - .17, x + .17, y + .17, S), 1 + .1 * (i % 2))
        d.ellipse((.34 * S, .34 * S, .66 * S, .66 * S), fill=ck.a((14, 2, 4)))
        for i in range(7):
            ang = i / 7 * 2 * math.pi
            _mat(img, S, "bone", _horn(.5 + math.cos(ang) * .16, .5 + math.sin(ang) * .16, .5 + math.cos(ang) * .06, .5 + math.sin(ang) * .06, .06, S))
    return _icon(draw)


def world_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .35 * S, .5 * S, (170, 20, 30), .7)
        for x, h in ((.12, .22), (.32, .36), (.62, .14), (.86, .3)):
            _mat(img, S, "bone", _horn(x, .66, x + .06, h, .12, S))
        _mat(img, S, "flesh", _worm([(.48, .66), (.4, .46), (.54, .28), (.46, .16)], .12, .05, S), 1.2)
        _mat(img, S, "flesh", lambda q: q.polygon([(0, .62 * S), (.3 * S, .58 * S), (.6 * S, .64 * S), (S, .58 * S), (S, S), (0, S)], fill=255), 1)
        g.glow_spot(img, .5 * S, .8 * S, .14 * S, (255, 60, 70), 1)
    return _icon(draw)


ICONS = (("parasite_limb", parasite_limb_icon), ("twisted_spine", twisted_spine_icon), ("malleable_flesh", malleable_flesh_icon),
         ("carnivorous_ground", carnivorous_ground_icon), ("reinterpretation", reinterpretation_icon), ("forced_mutation", forced_mutation_icon),
         ("aberrant_carapace", aberrant_carapace_icon), ("garden_of_aberrations", garden_icon), ("monstrous_bloom", bloom_icon),
         ("incoherent_world", world_icon))


def _cover(d, img, W, H):
    # Bone grown over dark hide: ribs across, a red eye in the middle, spurs at the corners
    cx, cy = W / 2, H / 2
    for k in range(-2, 3):
        y = cy + k * 4
        d.arc((cx - 12, y - 3, cx + 12, y + 3), 200, 340, fill=BONE + (255,), width=1)
    d.ellipse((cx - 4, cy - 3, cx + 4, cy + 3), fill=FLESH_LIGHT + (255,))
    d.ellipse((cx - 2, cy - 2, cx + 2, cy + 2), fill=VEIN + (255,))
    d.point((cx, cy), fill=(10, 0, 0, 255))
    for x, y, dx, dy in ((6, 6, -1, -1), (W - 7, 6, 1, -1), (6, H - 7, -1, 1), (W - 7, H - 7, 1, 1)):
        d.line((x, y, x + 3 * dx, y + 3 * dy), fill=BONE + (255,), width=1)


def _effect_icon(draw):
    img = Image.new("RGBA", (72, 72), (0, 0, 0, 0))
    draw(ImageDraw.Draw(img), 72)
    return img.resize((18, 18), Image.LANCZOS)


def effect_icons():
    """The effects' icons, 18 by 18: engulfed (a body wrapped in flesh), bloated, shrunk, twisted."""
    def engulfed(d, S):
        d.ellipse((22, 4, 50, 30), fill=(60, 50, 56, 255))
        d.rounded_rectangle((18, 26, 54, 70), radius=10, fill=(60, 50, 56, 255))
        for y in (32, 46, 60):
            d.line([(10, y + 6), (36, y - 4), (62, y + 4)], fill=FLESH_LIGHT + (255,), width=9)
    def bloat(d, S):
        d.ellipse((8, 14, 64, 70), fill=FLESH_LIGHT + (255,), outline=FLESH_DARK + (255,), width=4)
        d.ellipse((24, 2, 48, 26), fill=FLESH_LIGHT + (255,), outline=FLESH_DARK + (255,), width=4)
    def shrink(d, S):
        d.ellipse((28, 30, 44, 46), fill=FLESH_LIGHT + (255,), outline=FLESH_DARK + (255,), width=3)
        d.rounded_rectangle((26, 44, 46, 68), radius=5, fill=FLESH_LIGHT + (255,), outline=FLESH_DARK + (255,), width=3)
        for x0, x1 in ((6, 20), (66, 52)):
            d.line([(x0, 20), (x1, 34)], fill=VEIN + (255,), width=5)
    def twist(d, S):
        pts = [(36 + 18 * math.sin(i * .5), 6 + i * 4.2) for i in range(16)]
        d.line(pts, fill=FLESH_LIGHT + (255,), width=14)
        d.line(pts, fill=VEIN + (255,), width=4)
    return {"engulfed": engulfed, "mutation_bloat": bloat, "mutation_shrink": shrink, "mutation_twist": twist}


def main():
    for name, fn in effect_icons().items():
        g.save(_effect_icon(fn), f"textures/mob_effect/{name}.png")
    g.save(flesh_texture(), "textures/entity/alphard/flesh.png")
    g.save(bone_texture(), "textures/entity/alphard/bone.png")
    g.save(vein_band(), "textures/entity/alphard/vein.png")
    g.save(maw_texture(), "textures/entity/alphard/maw.png")
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    hide = [(26, 8, 12), (52, 16, 22), (84, 26, 34), (120, 40, 48)]
    tex = ck.codex_texture(hide, BONE, BONE_DARK, VEIN, _cover, 8120)
    ck.write_book("alphard_codex", ck.codex_icon((30, 8, 12), (84, 26, 34), (130, 46, 54), BONE, BONE_DARK, VEIN), tex)
    ck.write_ring("alphard", ck.ring((30, 8, 12), BONE_DARK, BONE, (110, 90, 70), VEIN, (255, 160, 160)))


if __name__ == "__main__":
    main()
