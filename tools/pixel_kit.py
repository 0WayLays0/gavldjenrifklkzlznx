#!/usr/bin/env python3
"""Pictures drawn pixel by pixel, at the game's own sixteen pixels to the block: block faces worked from a ramp of a few
colours, and marks laid on the ground (lines with hard edges, lit on one side, edged in their darkest colour).

Imported by the schools' generators. Original art.
"""
import math

import numpy as np
from PIL import Image, ImageDraw


def ramp(*hexes):
    return [tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) for h in hexes]


def _smooth(n, cells, rng):
    """Value noise that repeats over n pixels."""
    g = rng.random((cells, cells))
    out = np.zeros((n, n))
    for y in range(n):
        for x in range(n):
            u, v = x / n * cells, y / n * cells
            i, j = int(u), int(v)
            fu, fv = u - i, v - j
            fu, fv = fu * fu * (3 - 2 * fu), fv * fv * (3 - 2 * fv)
            a, b = g[j % cells, i % cells], g[j % cells, (i + 1) % cells]
            c, d = g[(j + 1) % cells, i % cells], g[(j + 1) % cells, (i + 1) % cells]
            out[y, x] = (a * (1 - fu) + b * fu) * (1 - fv) + (c * (1 - fu) + d * fu) * fv
    return out


def face(colours, seed, n=16, cells=4, grain=.45, spread=1.0, middle=.5):
    """An n x n block face that repeats: patches of the ramp (dark to light), broken by single pixels."""
    rng = np.random.default_rng(seed)
    v = _smooth(n, cells, rng) * (1 - grain) + rng.random((n, n)) * grain
    v = (v - v.mean()) / (v.std() + 1e-6) * .22 * spread + middle
    k = np.clip((v * len(colours)).astype(int), 0, len(colours) - 1)
    img = Image.new("RGBA", (n, n))
    for y in range(n):
        for x in range(n):
            img.putpixel((x, y), tuple(colours[k[y, x]]) + (255,))
    return img


class Mark:
    """A mark on the ground: draw on it with hard-edged lines, then ``done`` shades and edges it."""

    def __init__(self, n=48):
        self.n = n
        self.c = n / 2 - .5
        self.img = Image.new("L", (n, n), 0)
        self.d = ImageDraw.Draw(self.img)

    def at(self, r, a):
        """The point at ``r`` (0 to 1) from the middle, at angle ``a`` (0: up, clockwise)."""
        return self.c + math.sin(a) * r * self.c, self.c - math.cos(a) * r * self.c

    def line(self, pts, w=1, v=255, closed=False):
        pts = list(pts)
        if closed:
            pts = pts + [pts[0]]
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            n = max(1, int(max(abs(x1 - x0), abs(y1 - y0)) * 2))
            for i in range(n + 1):
                x, y = x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n
                self.dot(x, y, w, v)

    def dot(self, x, y, w=1, v=255):
        x0, y0 = int(round(x - (w - 1) / 2)), int(round(y - (w - 1) / 2))
        for j in range(w):
            for i in range(w):
                if 0 <= x0 + i < self.n and 0 <= y0 + j < self.n:
                    self.img.putpixel((x0 + i, y0 + j), v)

    def ring(self, r, w=1, v=255, a0=0.0, a1=math.tau, wobble=lambda a: 0):
        n = max(8, int((a1 - a0) * r * self.n))
        self.line([self.at(r + wobble(a0 + (a1 - a0) * i / n), a0 + (a1 - a0) * i / n) for i in range(n + 1)], w, v)

    def poly(self, n, r, turn=0.0, w=1, v=255):
        self.line([self.at(r, turn + k * math.tau / n) for k in range(n)], w, v, closed=True)

    def fill(self, pts, v=255):
        self.d.polygon([(round(x), round(y)) for x, y in pts], fill=v)

    def circled(self, colours, seed, runes=16):
        """What was drawn, set inside a magic circle: two round rings, and between them small signs of its own (``seed``)."""
        m = Mark(self.n + 16)
        m.img.paste(self.img, (8, 8))
        m.d = ImageDraw.Draw(m.img)
        out, inner = .975, 1 - 11.6 / m.n
        m.ring(out, 1, 255)
        m.ring(inner, 1, 220)
        rng = np.random.default_rng(seed)
        mid = (out + inner) / 2
        for k in range(runes):
            a = k * math.tau / runes
            if k % 4 == 0:
                m.line([m.at(out, a), m.at(inner, a)], 2, 255)
                continue
            # A sign of three to five pixels, stood on the ring
            x, y = m.at(mid, a)
            rx, ry = math.cos(a), math.sin(a)
            ux, uy = math.sin(a), -math.cos(a)
            for i, j in {(int(rng.integers(-1, 2)), int(rng.integers(-1, 2))) for _ in range(5)} | {(0, 0)}:
                m.dot(x + rx * i + ux * j, y + ry * i + uy * j, 1, 170)
        return m.done(colours)

    def done(self, colours):
        """Colours dark to light: the first edges it, the others by how strongly each pixel was drawn, lit from the top left."""
        a = np.asarray(self.img).astype(float) / 255
        n = self.n
        out = Image.new("RGBA", (n, n), (0, 0, 0, 0))
        on = a > 0
        for y in range(n):
            for x in range(n):
                if on[y, x]:
                    up = y == 0 or not on[y - 1, x] or x == 0 or not on[y, x - 1]
                    k = 1 + (len(colours) - 2) * a[y, x] - (0 if up else .8)
                    out.putpixel((x, y), tuple(colours[max(1, min(len(colours) - 1, int(round(k))))]) + (255,))
                elif any(0 <= y + j < n and 0 <= x + i < n and on[y + j, x + i] for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    out.putpixel((x, y), tuple(colours[0]) + (255,))
        return out
