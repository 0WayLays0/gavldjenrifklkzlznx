#!/usr/bin/env python3
"""Real smoke, worked out as a volume and lit through: each puff is a cloud of density in a box (billows heaped on billows,
their skin broken by finer and finer noise), light let down through it from above and a glow behind, then seen from the
front. What comes out is a sheet of soft puffs a renderer lays over each other by the dozen.

Used by pollution_assets.py. Original art.
"""
from multiprocessing import Pool

import numpy as np
from PIL import Image, ImageFilter


def _weights(n, cells):
    """How each of {n} places along an axis draws on a grid's points (a cubic B-spline: smooth, no creases)."""
    at = np.linspace(0, cells, n, endpoint=False)
    i = np.floor(at).astype(int)
    f = at - i
    w = np.zeros((n, int(np.ceil(cells)) + 4), np.float32)
    rows = np.arange(n)
    for k, v in enumerate(((1 - f) ** 3 / 6, (3 * f ** 3 - 6 * f ** 2 + 4) / 6, (-3 * f ** 3 + 3 * f ** 2 + 3 * f + 1) / 6, f ** 3 / 6)):
        w[rows, i + k] += v
    return w


def _noise3(rng, shape, cells, octaves=4, gain=.55):
    """Smooth noise over {shape}, {cells} across at its coarsest, 0 to 1."""
    out, amp, total = np.zeros(shape, np.float32), 1.0, 0.0
    longest = max(shape)
    for _ in range(octaves):
        ws = [_weights(s, cells * s / longest) for s in shape]
        grid = rng.random([w.shape[1] for w in ws]).astype(np.float32)
        full = np.einsum("ai,ijk->ajk", ws[0], grid, optimize=True)
        full = np.einsum("bj,ajk->abk", ws[1], full, optimize=True)
        out += amp * np.einsum("ck,abk->abc", ws[2], full, optimize=True)
        total += amp
        cells *= 2.1
        amp *= gain
    out /= total
    lo, hi = np.percentile(out, (1, 99))
    return np.clip((out - lo) / (hi - lo), 0, 1)


def puff(seed, size=256, depth=96, wide=1.0, high=1.0, torn=0.0):
    """One puff: (light 0 to 1, how much of it lights up from behind, thickness 0 to 1), each {size} square."""
    rng = np.random.default_rng(seed)
    shape = (depth, size, size)
    z, y, x = np.meshgrid(np.linspace(-1, 1, depth), np.linspace(-1, 1, size), np.linspace(-1, 1, size), indexing="ij", sparse=True)
    # Billows heaped up: the largest at its heart, lesser ones over its top and sides
    field = np.full(shape, -9.0, np.float32)
    lobes = [(0, .06, 0, .68)]
    for i in range(22):
        a, r = (i + rng.random()) * 2.4, .34 + .32 * rng.random()
        lobes.append((np.cos(a) * r * wide, np.sin(a) * r * .8 * high + .05, (rng.random() - .5) * .6, .22 + .16 * rng.random()))
    warp = _noise3(rng, shape, 5, 2) - .5
    warp2 = _noise3(rng, shape, 5, 2) - .5
    for cx, cy, cz, r in lobes:
        d = np.sqrt(((x - cx) + .16 * warp) ** 2 + ((y - cy) + .16 * warp2) ** 2 + (z - cz) ** 2)
        field = np.maximum(field, 1 - d / r)
    fine = _noise3(rng, shape, 9, 5, .62)
    ridged = 1 - np.abs(_noise3(rng, shape, 6, 4, .55) * 2 - 1)
    edge = np.sqrt(x * x + y * y)
    dens = field * .9 + (fine - .5) * 1.05 + (ridged - .55) * .35 - torn * .45
    dens = np.clip(dens * 2.0, 0, 1) * np.clip((.985 - edge) / .30, 0, 1) ** 1.2
    # Light from above and a little in front, let down through it
    k = 7.5 / size
    above = np.cumsum(dens, axis=1) * k
    front = np.cumsum(dens, axis=0) * (7.5 / depth) * .35
    lit = np.exp(-(above * 1.15 + front * .9))
    # A glow behind it, that its thin parts let through
    step = 9.0 / depth
    a = 1 - np.exp(-dens * step)
    through = np.concatenate([np.ones((1, size, size), np.float32), np.cumprod(1 - a, axis=0)[:-1]], axis=0)
    w = a * through
    alpha = w.sum(0)
    light = (w * lit).sum(0) / np.maximum(alpha, 1e-4)
    thick = dens.sum(0) * step
    behind = np.exp(-thick * .55)
    return light, behind, alpha


def ramp(t, stops):
    """Colour of {t} (0 to 1) along {stops}: [(place, (r, g, b)), ...]."""
    at = [s[0] for s in stops]
    return np.stack([np.interp(t, at, [s[1][i] for s in stops]) for i in range(3)], axis=-1)


def _cell(job):
    seed, i, stops, cell, across = job
    row = i // across
    light, behind, alpha = puff(seed + i, cell, 72, 1.2 if row == 1 else 1, .7 if row == 1 else 1, .5 if row == 3 else 0)
    lo, hi = np.percentile(light[alpha > .5], (2, 98))
    t = np.clip((light - lo) / (hi - lo), 0, 1)
    t = np.clip(.94 * t ** .95 + .14 * behind, 0, 1)
    soft = Image.fromarray((np.clip(alpha, 0, 1) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(.7))
    return np.dstack([np.clip(ramp(t, stops), 0, 255).astype(np.uint8), np.asarray(soft)])


def sheet(seed, stops, cell=256, across=4):
    """{across} by {across} puffs, no two alike, coloured by how lit they are: heaps, long banks (row 1), torn ones (row 3)."""
    out = np.zeros((cell * across, cell * across, 4), np.uint8)
    with Pool() as pool:
        for i, img in enumerate(pool.map(_cell, [(seed, i, stops, cell, across) for i in range(across * across)])):
            row, col = divmod(i, across)
            out[row * cell:(row + 1) * cell, col * cell:(col + 1) * cell] = img
    return Image.fromarray(out, "RGBA")
