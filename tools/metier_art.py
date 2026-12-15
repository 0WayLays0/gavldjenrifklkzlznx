#!/usr/bin/env python3
"""Trades' minigame art: the crafting slot and the soft sprites the effects are made of (glow, disc, ring, flame, star).
The scenes behind the minigames are no longer painted here: they are built in game from the block textures
(src/main/java/.../client/metier/PixelScene.java), in Minecraft's own pixel look.

Called by metier_assets.py. Original art, painted from noise and strokes.
"""
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import gen_assets as g
from boss_materials import fbm, image, mix, noise, ramp, smooth

OUT = "textures/gui/metier/"


def _grid(w, h):
    ys, xs = np.mgrid[0:h, 0:w].astype(float)
    return xs, ys


def _mask(w, h, draw, blur=0):
    img = Image.new("L", (w, h), 0)
    draw(ImageDraw.Draw(img))
    if blur:
        img = img.filter(ImageFilter.GaussianBlur(blur))
    return np.asarray(img, dtype=float) / 255


def _glow(xs, ys, cx, cy, r):
    return np.exp(-((xs - cx) ** 2 + (ys - cy) ** 2) / (2 * r * r))


def _vignette(rgb, strength=.55):
    xs, ys = _grid(rgb.shape[1], rgb.shape[0])
    u, v = xs / rgb.shape[1] - .5, ys / rgb.shape[0] - .5
    d = np.clip(1 - (u * u * 1.6 + v * v * 2.2) * strength * 2, .25, 1)
    return rgb * d[..., None]


def _wood(w, h, seed, dark=(58, 34, 20), mid=(110, 72, 42), light=(156, 108, 64), along_x=True):
    """Wood grain running across (or down)."""
    grain = fbm(w, h, 6, 5, seed, stretch=10) if along_x else fbm(h, w, 6, 5, seed, stretch=10).T
    rings = .5 + .5 * np.sin(grain * 38)
    t = .55 * grain + .3 * rings + .15 * noise(w, h, (w // 3 + 1, h // 3 + 1), seed + 5)
    return ramp(t, [(0, dark), (.5, mid), (1, light)])


# ---------------------------------------------------------------- sprites

def soft():
    xs, ys = _grid(64, 64)
    d = np.hypot(xs - 31.5, ys - 31.5) / 32
    a = np.clip(1 - d, 0, 1) ** 2.2
    return image(np.full((64, 64, 3), 255.0), a * 255)


def disc():
    """A smooth-edged white disc (4x supersampled)."""
    big = Image.new("L", (256, 256), 0)
    ImageDraw.Draw(big).ellipse((6, 6, 249, 249), fill=255)
    a = np.asarray(big.resize((64, 64), Image.LANCZOS), dtype=float)
    return image(np.full((64, 64, 3), 255.0), a)


def ring():
    big = Image.new("L", (512, 512), 0)
    d = ImageDraw.Draw(big)
    d.ellipse((8, 8, 503, 503), fill=255)
    d.ellipse((44, 44, 467, 467), fill=0)
    a = np.asarray(big.resize((128, 128), Image.LANCZOS), dtype=float)
    return image(np.full((128, 128, 3), 255.0), a)


def flame():
    """A tongue of flame, point up, soft at its edge (tinted and drawn additively in game)."""
    xs, ys = _grid(64, 96)
    u = (xs - 31.5) / 32
    v = ys / 96
    # Width along its height: round at the foot, drawn to a point at the top
    width = np.where(v > .62, np.sqrt(np.clip(1 - ((v - .62) / .38) ** 2, 0, 1)) * .95, (v / .62) ** 1.6 * .95)
    width = np.maximum(width, .02)
    d = np.abs(u) / width
    a = np.clip(1 - d, 0, 1) ** 1.3 * np.clip(v * 4, 0, 1)
    core = np.clip(1 - d * 1.6, 0, 1) * np.clip((v - .4) * 3, 0, 1)
    a = np.clip(a * .8 + core * .5, 0, 1)
    return image(np.full((96, 64, 3), 255.0), a * 255)


def star():
    xs, ys = _grid(64, 64)
    u, v = (xs - 31.5) / 32, (ys - 31.5) / 32
    r = np.hypot(u, v)
    rays = np.exp(-np.abs(u) * 14) * np.exp(-np.abs(v) * 1.6) + np.exp(-np.abs(v) * 14) * np.exp(-np.abs(u) * 1.6)
    a = np.clip(rays + np.exp(-r * r * 30), 0, 1) * np.clip(1 - r, 0, 1)
    return image(np.full((64, 64, 3), 255.0), a * 255)


# ---------------------------------------------------------------- mining


# ---------------------------------------------------------------- crafting


def slot():
    """A crafting slot carved in the bench: dark inset, its lower and right edges catching the light, iron corners."""
    s = 72
    xs, ys = _grid(s, s)
    rgb = np.zeros((s, s, 3)) + (34, 22, 14)
    inner = fbm(s, s, 4, 3, 550)
    rgb = rgb + (inner[..., None] - .5) * 18
    top = smooth(8, 2, ys) * (ys < 8)
    left = smooth(8, 2, xs) * (xs < 8)
    bottom = smooth(s - 8, s - 2, ys) * (ys > s - 8)
    right = smooth(s - 8, s - 2, xs) * (xs > s - 8)
    rgb = mix(rgb, (14, 8, 4), np.maximum(top, left) * .8)
    rgb = mix(rgb, (176, 128, 80), np.maximum(bottom, right) * .7)
    # Rounded corners and iron corner plates
    a = np.ones((s, s)) * 255
    corner = 6
    for cx, cy in ((corner, corner), (s - corner - 1, corner), (corner, s - corner - 1), (s - corner - 1, s - corner - 1)):
        box = (np.abs(xs - cx) >= 0) & ((xs - cx) * np.sign(cx - s / 2) >= 0) & ((ys - cy) * np.sign(cy - s / 2) >= 0)
        out = box & (np.hypot(xs - cx, ys - cy) > corner)
        a = np.where(out, 0, a)
    img = image(rgb, a)
    d = ImageDraw.Draw(img)
    for x, y in ((3, 3), (s - 13, 3), (3, s - 13), (s - 13, s - 13)):
        d.rectangle((x, y, x + 9, y + 9), fill=(70, 70, 78))
        d.rectangle((x + 1, y + 1, x + 8, y + 2), fill=(140, 140, 150))
        d.ellipse((x + 3, y + 3, x + 6, y + 6), fill=(40, 40, 46))
    return img


# ---------------------------------------------------------------- forging

HEARTH = (40, 150, 220, 320)


# ---------------------------------------------------------------- distilling


def main():
    # The minigames' scenes are drawn in game from the block textures (PixelScene.java): only the soft sprites and the slot here
    g.save(soft(), OUT + "soft.png")
    g.save(disc(), OUT + "disc.png")
    g.save(ring(), OUT + "ring.png")
    g.save(flame(), OUT + "flame.png")
    g.save(star(), OUT + "star.png")
    g.save(slot(), OUT + "slot.png")

if __name__ == "__main__":
    main()
