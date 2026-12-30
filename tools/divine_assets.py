#!/usr/bin/env python3
"""The sky of /arcanes créaturedivine: two layers of clouds that repeat, in square pixels and a handful of tones, as the game
paints its own: a heavy ceiling, dark violet grey, and torn wisps that pass under it.

Called by gen_assets.py (run that one, or this file alone). Original art, drawn here from noise.
"""
import numpy as np
from PIL import Image

import gen_assets as g
import pixel_kit as pk
from tile_noise import _tile_noise

CEILING = pk.ramp("120e19", "1f1a2a", "322c40", "4b4459", "6a6177", "8e8497", "b9aebb")
WISP = pk.ramp("2d2736", "4a4354", "6e6576", "978c9a", "c4b9c0")


def _billow(n, cells, seed):
    """Heaped clouds: rounded above, creased where they meet."""
    a = _tile_noise(n, cells, seed, 5)
    b = np.abs(_tile_noise(n, cells * 2, seed + 7, 4) - .5) * 2
    v = a * .65 + (1 - (1 - b) ** 2) * .35
    v = (v - v.min()) / (v.max() - v.min())
    return v


def ceiling():
    n = 256
    v = _billow(n, 4, 7401)
    # Lit a little from one side, so that they have a belly
    lit = np.roll(v, (2, 2), (0, 1)) - v
    k = np.clip(v * .95 + lit * 1.6, 0, .999)
    img = Image.new("RGBA", (n, n))
    for y in range(n):
        for x in range(n):
            img.putpixel((x, y), CEILING[int(k[y, x] * len(CEILING))] + (255,))
    return img


def wisps():
    n = 256
    v = _billow(n, 3, 7433)
    edge = np.quantile(v, .62)
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    for y in range(n):
        for x in range(n):
            t = (v[y, x] - edge) / (1 - edge)
            if t > 0:
                img.putpixel((x, y), WISP[min(len(WISP) - 1, int(t * len(WISP) * 1.1))] + ((110, 160, 205)[min(2, int(t * 6))],))
    return img


def main():
    g.save(ceiling(), "textures/environment/divine_ceiling.png")
    g.save(wisps(), "textures/environment/divine_wisps.png")


if __name__ == "__main__":
    main()
