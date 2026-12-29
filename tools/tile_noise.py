"""Noise that tiles, and what is made of it: creases, ridges, colours along a ramp, shading. Imported by the schools' generators."""
import numpy as np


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
