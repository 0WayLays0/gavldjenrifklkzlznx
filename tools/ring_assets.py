#!/usr/bin/env python3
"""The Rings' art: the metal of the eight rings (dark bronze, gold inlaid bands, fine incised lines and the wear of
use), the crimson-gold light that runs in them, the band of a shockwave, the spell icons, the Codex of the Eight Rings
(red lacquered leather, gold fittings, eight rings round a flame on its covers, a carnelian at its heart) and its
affinity ring.

Called by gen_assets.py (run that one, or this file alone). Original art, drawn here.
"""
import math

import numpy as np
from PIL import Image

import codex_kit as ck
import gen_assets as g

BRONZE = (176, 118, 58)
BRONZE_DARK = (86, 52, 24)
GOLD = (255, 210, 122)
CRIMSON = (255, 74, 52)
EMBER = (255, 160, 70)
HOT = (255, 240, 210)
NIGHT = (20, 8, 6)
BG = (64, 20, 16)


def metal_texture():
    """64 x 16: a ring's metal, U round the ring (tiling), V round its tube. Dark bronze, a band of inlaid gold round
    the middle of the tube with a fine incised line each side of it, short notches all round at even steps, and the
    wear of use: brighter where it rubs, darker in its grooves."""
    w, h = 64, 16
    rng = np.random.default_rng(5201)
    out = np.zeros((h, w, 4), np.float32)
    grain = rng.uniform(-1, 1, size=(h, w))
    for y in range(h):
        v = y / h
        for x in range(w):
            c = np.array(BRONZE, np.float32) * (.92 + .1 * grain[y, x])
            band = abs(v - .5) < .12
            if band:
                c = np.array(GOLD, np.float32) * (.88 + .12 * grain[y, x])
                # The inlay's pattern: small lozenges along it
                if (x + (y * 2)) % 8 in (0, 1) and abs(v - .5) < .06:
                    c = np.array(BRONZE_DARK, np.float32) * 1.2
            if abs(abs(v - .5) - .18) < .035:
                c = np.array(BRONZE_DARK, np.float32)
            # Notches all round, on the outer side of the tube
            if x % 8 == 0 and (v < .22 or v > .78):
                c = np.array(BRONZE_DARK, np.float32) * .9
            # Worn bright along the ridges
            if v < .08 or v > .92:
                c = c * .8
            out[y, x, :3] = c
            out[y, x, 3] = 255
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGBA")


def energy_texture():
    """64 x 8, drawn as light (black adds nothing): the crimson-gold light running in a ring, U round it (tiling), V
    across: hottest in its middle, pulses travelling along it."""
    w, h = 64, 8
    out = np.zeros((h, w, 4), np.float32)
    for y in range(h):
        v = (y + .5) / h
        across = math.exp(-((v - .5) ** 2) / .03)
        for x in range(w):
            pulse = .55 + .45 * math.sin(2 * math.pi * x / w * 4) ** 2
            k = across * pulse
            c = np.array(CRIMSON, np.float32) * k + (np.array(HOT, np.float32) - np.array(CRIMSON, np.float32)) * k ** 3
            out[y, x, :3] = c
            out[y, x, 3] = 255
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGBA")


def wave_texture():
    """64 x 16, drawn as light: the band of a shockwave of rings, U round it (tiling), V from its leading edge (top) to
    its tail: a hot edge, then streaks fading behind."""
    w, h = 64, 16
    rng = np.random.default_rng(5202)
    streak = rng.uniform(.5, 1, size=w)
    out = np.zeros((h, w, 4), np.float32)
    for y in range(h):
        v = y / (h - 1)
        edge = math.exp(-((v - .12) ** 2) / .004)
        tail = max(0.0, 1 - v) ** 2 * .7
        for x in range(w):
            k = min(1.0, edge + tail * streak[x] * (.6 + .4 * math.sin(x * .7) ** 2))
            c = np.array(EMBER, np.float32) * k + (np.array(HOT, np.float32) - np.array(EMBER, np.float32)) * edge
            out[y, x, :3] = c
            out[y, x, 3] = 255
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGBA")


# ---------------------------------------------------------------- icons

def _icon(draw):
    return ck.icon(draw, BG, NIGHT)


def _ring(d, S, cx, cy, rx, ry, c, width, glow=None):
    if glow is not None:
        d.ellipse(((cx - rx) * S - 1, (cy - ry) * S - 1, (cx + rx) * S + 1, (cy + ry) * S + 1), outline=ck.a(glow), width=width + 2)
    d.ellipse(((cx - rx) * S, (cy - ry) * S, (cx + rx) * S, (cy + ry) * S), outline=ck.a(c), width=width)


def ring_throw_icon():
    def draw(d, img, S):
        g.glow_spot(img, .62 * S, .42 * S, .3 * S, CRIMSON, .6)
        for k in range(3):
            a0 = 150 + k * 12
            pts = [((.62 + math.cos(math.radians(a)) * (.32 + k * .06)) * S, (.42 + math.sin(math.radians(a)) * (.2 + k * .04)) * S)
                   for a in np.linspace(a0, a0 + 70, 12)]
            d.line(pts, fill=ck.a(EMBER), width=1)
        _ring(d, S, .62, .42, .22, .12, GOLD, max(1, S // 12), CRIMSON)
    return _icon(draw)


def ring_volley_icon():
    def draw(d, img, S):
        for k, (x, y, r) in enumerate(((.78, .24, .12), (.58, .42, .1), (.4, .58, .08), (.24, .74, .06))):
            g.glow_spot(img, x * S, y * S, r * 2 * S, CRIMSON, .6)
            _ring(d, S, x, y, r, r * .55, GOLD, max(1, S // 18), CRIMSON)
    return _icon(draw)


def ring_lash_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .4 * S, CRIMSON, .5)
        for k in range(7):
            t = k / 6
            x = .14 + .72 * t
            y = .5 + .24 * math.sin(t * math.pi * 1.6)
            _ring(d, S, x, y, .08, .06 if k % 2 else .08, GOLD if k % 2 else EMBER, 1)
    return _icon(draw)


def ring_bulwark_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .34 * S, CRIMSON, .7)
        _ring(d, S, .5, .5, .38, .14, EMBER, max(1, S // 22))
        _ring(d, S, .5, .5, .14, .38, EMBER, max(1, S // 22))
        _ring(d, S, .5, .5, .34, .34, GOLD, max(1, S // 14), CRIMSON)
        d.ellipse((.45 * S, .45 * S, .55 * S, .55 * S), fill=ck.a(HOT))
    return _icon(draw)


def ring_strike_icon():
    def draw(d, img, S):
        g.glow_spot(img, .3 * S, .5 * S, .22 * S, CRIMSON, .9)
        for k in range(4):
            r = .14 + k * .1
            d.arc(((.3 - r) * S, (.5 - r * 1.3) * S, (.3 + r) * S, (.5 + r * 1.3) * S), -60, 60, fill=ck.a(GOLD if k % 2 == 0 else EMBER),
                  width=max(1, S // 20))
        for k in range(3):
            _ring(d, S, .24 + k * .04, .5, .06, .14, GOLD, 1)
    return _icon(draw)


def ring_ascent_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .78 * S, .3 * S, CRIMSON, .8)
        for k in range(3):
            _ring(d, S, .5, .84 - k * .09, .26 - k * .04, .05, GOLD if k == 1 else EMBER, max(1, S // 22))
        for x in (.38, .5, .62):
            d.line((x * S, .62 * S, x * S, .16 * S), fill=ck.a(EMBER if x != .5 else HOT), width=1)
        d.polygon([(.4 * S, .26 * S), (.6 * S, .26 * S), (.5 * S, .1 * S)], fill=ck.a(HOT))
    return _icon(draw)


def ring_maelstrom_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .44 * S, CRIMSON, .9)
        for k in range(8):
            t = k / 7
            a = t * math.pi * 3
            r = .08 + .3 * t
            x, y = .5 + math.cos(a) * r, .55 - .4 * t + math.sin(a) * r * .3
            _ring(d, S, x, y, .05 + .07 * t, .03 + .03 * t, GOLD if k % 2 else EMBER, 1)
        d.ellipse((.46 * S, .5 * S, .54 * S, .58 * S), fill=ck.a(HOT))
    return _icon(draw)


ICONS = (("ring_throw", ring_throw_icon), ("ring_volley", ring_volley_icon), ("ring_lash", ring_lash_icon),
         ("ring_bulwark", ring_bulwark_icon), ("ring_strike", ring_strike_icon), ("ring_ascent", ring_ascent_icon),
         ("ring_maelstrom", ring_maelstrom_icon))


def _cover(d, img, W, H):
    # Eight rings round a flame (a carnelian at its heart), a gold fretwork border
    cx, cy = W / 2, H / 2
    for k in range(8):
        a = k * math.pi / 4
        x, y = cx + math.cos(a) * 15, cy + math.sin(a) * 15
        d.ellipse((x - 4, y - 4, x + 4, y + 4), outline=GOLD + (255,), width=2)
    d.polygon([(cx, cy - 9), (cx + 5, cy + 2), (cx, cy + 7), (cx - 5, cy + 2)], fill=EMBER + (255,))
    d.ellipse((cx - 3, cy - 2, cx + 3, cy + 4), fill=CRIMSON + (255,))
    d.ellipse((cx - 1, cy - 1, cx + 1, cy + 1), fill=(255, 255, 255, 255))
    for x, y in ((8, 8), (W - 9, 8), (8, H - 9), (W - 9, H - 9)):
        d.rectangle((x - 2, y - 2, x + 2, y + 2), outline=GOLD + (255,), width=1)


def main():
    g.save(metal_texture(), "textures/entity/rings/metal.png")
    g.save(energy_texture(), "textures/entity/rings/energy.png")
    g.save(wave_texture(), "textures/entity/rings/wave.png")
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    hide = [(46, 10, 10), (86, 20, 18), (138, 34, 26), (186, 58, 40)]
    tex = ck.codex_texture(hide, GOLD, (150, 100, 40), CRIMSON, _cover, 5203)
    ck.write_book("eight_rings_codex", ck.codex_icon((46, 10, 10), (110, 26, 20), (180, 52, 36), GOLD, (150, 100, 40), CRIMSON), tex)
    ck.write_ring("rings", ck.ring((40, 16, 8), BRONZE, GOLD, BRONZE_DARK, CRIMSON, EMBER))


if __name__ == "__main__":
    main()
