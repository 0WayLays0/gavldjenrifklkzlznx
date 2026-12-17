#!/usr/bin/env python3
"""The incursion's art: the other world that comes down the sky (an Earth that is not ours: its own seas, continents,
deserts, forests and ice caps, wrapped round a sphere, U round it and V from pole to pole), its clouds (a layer of their
own, turning on their own), and the glow of its air round its edge.

Called by gen_assets.py (run that one, or this file alone). Original art, drawn here from noise.
"""
import math

import numpy as np
from PIL import Image

import gen_assets as g

W, H = 512, 256


def fbm(seed, w, h, octaves, base):
    """Fractal noise on a sphere's map that joins left to right: smooth value noise summed over octaves, 0 to 1."""
    rng = np.random.default_rng(seed)
    out = np.zeros((h, w))
    amp, total = 1.0, 0.0
    for o in range(octaves):
        cells = base * (2 ** o)
        grid = rng.random((cells // 2 + 2, cells + 1))
        grid[:, -1] = grid[:, 0]                     # wraps round
        ys = np.linspace(0, cells // 2, h, endpoint=False)
        xs = np.linspace(0, cells, w, endpoint=False)
        y0, x0 = ys.astype(int), xs.astype(int)
        fy, fx = ys - y0, xs - x0
        fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
        a = grid[y0][:, x0]
        b = grid[y0][:, x0 + 1]
        c = grid[y0 + 1][:, x0]
        d = grid[y0 + 1][:, x0 + 1]
        top = a + (b - a) * fx[None, :]
        bot = c + (d - c) * fx[None, :]
        out += amp * (top + (bot - top) * fy[:, None])
        total += amp
        amp *= .5
    return out / total


def planet_texture():
    land = fbm(7301, W, H, 7, 3) * .8 + fbm(7304, W, H, 4, 8) * .2
    moist = fbm(7302, W, H, 5, 3)
    rough = fbm(7303, W, H, 4, 16)
    lat = np.abs(np.linspace(-1, 1, H))[:, None] * np.ones((1, W))
    sea_level = np.quantile(land, .63)                 # about two thirds sea, like ours
    img = np.zeros((H, W, 3))
    sea = land < sea_level
    depth = np.clip((sea_level - land) / .12, 0, 1)
    deep, shallow = np.array([14, 34, 84]), np.array([34, 96, 150])
    img[sea] = (shallow + (deep - shallow) * depth[..., None])[sea]
    height = np.clip((land - sea_level) / .14, 0, 1)
    forest, grass = np.array([40, 84, 38]), np.array([92, 128, 58])
    desert, rock = np.array([196, 166, 108]), np.array([116, 100, 86])
    dry = np.clip((.55 - moist) / .15, 0, 1) * np.clip(1 - np.abs(lat - .35) / .25, 0, 1)
    green = forest + (grass - forest) * rough[..., None]
    col = green + (desert - green) * dry[..., None]
    col = col + (rock - col) * np.clip((height - .6) / .3, 0, 1)[..., None]
    img[~sea] = col[~sea]
    # Coasts a shade lighter, the ice caps over all at the poles
    coast = (land > sea_level - .012) & (land < sea_level)
    img[coast] = img[coast] * .6 + np.array([70, 140, 170]) * .4
    ice = lat + (rough - .5) * .12 > .84
    img[ice] = np.array([232, 238, 244])
    img = np.clip(img + (rough[..., None] - .5) * 14, 0, 255)
    return Image.fromarray(img.astype(np.uint8), "RGB").convert("RGBA")


def cloud_texture():
    n = fbm(7311, W, H, 6, 6)
    streak = fbm(7312, W, H, 3, 2)
    a = np.clip((n + .25 * (streak - .5) - .5) / .18, 0, 1) ** 1.4
    img = np.zeros((H, W, 4), np.uint8)
    img[..., :3] = 250
    img[..., 3] = (a * 235).astype(np.uint8)
    return Image.fromarray(img, "RGBA")


def glow_texture():
    """The air round the edge: a ring at 0.625 of the square's half (the world's edge), fading out beyond it."""
    s = 128
    y, x = np.mgrid[0:s, 0:s]
    d = np.hypot(x - s / 2 + .5, y - s / 2 + .5) / (s / 2)
    ring = np.exp(-((d - .625) / .07) ** 2) + np.clip(1 - (d - .625) / .35, 0, 1) * (d > .625) * .55
    a = np.clip(ring, 0, 1)
    img = np.zeros((s, s, 4), np.uint8)
    img[..., 0], img[..., 1], img[..., 2] = 150, 200, 255
    img[..., 3] = (a * 255).astype(np.uint8)
    return Image.fromarray(img, "RGBA")


def main():
    g.save(planet_texture(), "textures/environment/incursion/planet.png")
    g.save(cloud_texture(), "textures/environment/incursion/clouds.png")
    g.save(glow_texture(), "textures/environment/incursion/glow.png")


if __name__ == "__main__":
    main()
