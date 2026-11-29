#!/usr/bin/env python3
"""The art and data of the three Epic Fight weapons (their animations are moveset_animations.py's).

- Item textures, 32 x 32, drawn diagonally like a sword (the hand at the bottom left): the Soldier's Longsword (a
  plain steel longsword, leather grip, iron cross-guard and pommel); the Glitch Blade (a shard of black glass, its
  edges split into cyan and magenta, eight frames of it slipping and flickering); the Ring Chakram (a ring blade of
  dark bronze inlaid with gold, held by its leather-wrapped rim, a crimson light running round it in four frames).
- The innate skills' icons, 32 x 32 grey silhouettes in the manner of Epic Fight's own: the Murder-Stroke, Desync,
  Orbit.
- The swing trails Epic Fight draws behind each weapon (item_skins, and the trail textures: steel, split colour,
  crimson-gold).
- Data: each item's Epic Fight weapon type (capabilities/weapons), the skills' cost (skill_parameters), recipes.

Called by gen_assets.py (run that one, or this file alone). Original art, drawn here.
"""
import json
import math
import os

import numpy as np
from PIL import Image

import gen_assets as g
import moveset_animations

DATA = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "data", "arcanes_oublies")


def write_data(rel, data):
    path = os.path.join(DATA, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)
        f.write("\n")
    print("wrote", os.path.relpath(path))


# --- drawing helpers ----------------------------------------------------------------------------------------------------

def _axis(p0, p1):
    p0, p1 = np.array(p0, float), np.array(p1, float)
    d = p1 - p0
    length = float(np.linalg.norm(d))
    return p0, d / length, length


def _coords(size):
    ys, xs = np.mgrid[0:size, 0:size]
    return xs + 0.5, ys + 0.5


def _outline(rgba, color, alpha_min=1):
    """A one-pixel outline round the opaque pixels (4-neighbours)."""
    a = rgba[..., 3] >= alpha_min
    grown = a.copy()
    grown[1:, :] |= a[:-1, :]
    grown[:-1, :] |= a[1:, :]
    grown[:, 1:] |= a[:, :-1]
    grown[:, :-1] |= a[:, 1:]
    ring = grown & ~a
    rgba[ring] = (*color, 255)
    return rgba


def _mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


# --- the Soldier's Longsword --------------------------------------------------------------------------------------------

STEEL_DARK = (74, 80, 92)
STEEL = (150, 158, 172)
STEEL_LIGHT = (206, 212, 222)
STEEL_EDGE = (240, 244, 250)
IRON = (58, 58, 66)
IRON_LIGHT = (112, 112, 124)
LEATHER = (92, 54, 30)
LEATHER_LIGHT = (140, 88, 48)
OUTLINE = (22, 20, 26)


def longsword_texture():
    s = 32
    out = np.zeros((s, s, 4), np.uint8)
    x, y = _coords(s)
    p0, d, length = _axis((3.0, 29.0), (30.0, 2.0))
    n = np.array([d[1], -d[0]])          # across the blade (towards the top left)
    rel_x, rel_y = x - p0[0], y - p0[1]
    t = rel_x * d[0] + rel_y * d[1]      # along the sword, from the pommel
    u = rel_x * n[0] + rel_y * n[1]      # across it

    def put(mask, color):
        out[mask] = (*color, 255)

    # Pommel: a round iron knob
    pommel = (t - 1.2) ** 2 + u ** 2 <= 2.1 ** 2
    put(pommel, IRON)
    put(pommel & (u > 0.3) & (t < 1.6), IRON_LIGHT)
    # Grip: leather wound round, a turn every 1.6 px
    grip = (t > 2.6) & (t < 9.4) & (np.abs(u) <= 1.0)
    put(grip, LEATHER)
    put(grip & (((t - 2.6) % 1.6) < 0.8), LEATHER_LIGHT)
    # Cross-guard: a straight bar
    guard = (np.abs(t - 10.3) <= 0.95) & (np.abs(u) <= 5.2)
    put(guard, IRON)
    put(guard & (t < 10.3), IRON_LIGHT)
    # Blade: straight, tapering in its last 6 px to the point, a fuller down its middle
    blade_len = length - 11.0
    tb = t - 11.2
    half = np.where(tb < blade_len - 6.0, 1.75, 1.75 * np.clip((blade_len - tb) / 6.0, 0, 1))
    blade = (tb >= 0) & (tb <= blade_len) & (np.abs(u) <= half + 0.05)
    put(blade, STEEL)
    put(blade & (u > 0.35), STEEL_LIGHT)
    put(blade & (u < -0.55), STEEL_DARK)
    put(blade & (u > 1.05), STEEL_EDGE)
    fuller = blade & (np.abs(u) < 0.45) & (tb > 1.0) & (tb < blade_len - 9.0)
    put(fuller, STEEL_DARK)
    out = _outline(out, OUTLINE)
    return Image.fromarray(out, "RGBA")


# --- the Glitch Blade ---------------------------------------------------------------------------------------------------

BLACK_GLASS = (12, 11, 20)
FACET = (44, 36, 70)
FACET_LIGHT = (92, 78, 140)
CYAN = (40, 245, 255)
MAGENTA = (255, 40, 220)
CRACK = (250, 250, 255)
GRIP = (36, 18, 56)
GRIP_LIGHT = (86, 52, 128)


def _glitch_base(s=32):
    """The shard blade, still: layers of colour per pixel, and a mask of what is blade (for the slips)."""
    out = np.zeros((s, s, 4), np.uint8)
    x, y = _coords(s)
    p0, d, length = _axis((3.5, 28.5), (30.0, 2.0))
    n = np.array([d[1], -d[0]])
    rel_x, rel_y = x - p0[0], y - p0[1]
    t = rel_x * d[0] + rel_y * d[1]
    u = rel_x * n[0] + rel_y * n[1]

    def put(mask, color):
        out[mask] = (*color, 255)

    # A prism for a pommel, floating a pixel off the grip
    pommel = (np.abs(t - 0.9) + np.abs(u)) <= 1.5
    put(pommel, CYAN)
    put(pommel & (u < 0), MAGENTA)
    grip = (t > 2.6) & (t < 8.6) & (np.abs(u) <= 1.0)
    put(grip, GRIP)
    put(grip & (((t - 2.6) % 2.0) < 0.7), GRIP_LIGHT)
    # The guard: two shards jutting off at a slant, not alike
    g1 = (np.abs((t - 9.6) - 0.35 * u) <= 0.9) & (u >= 0) & (u <= 4.6)
    g2 = (np.abs((t - 9.6) + 0.5 * u) <= 0.9) & (u <= 0) & (u >= -3.4)
    put(g1 | g2, BLACK_GLASS)
    # The blade: a jagged profile, wide at the base, notched, to a long point
    tb = t - 10.4
    blade_len = length - 10.0
    k = np.clip(tb / blade_len, 0, 1)
    notch = 0.55 * (np.sin(tb * 1.9) > 0.55) + 0.35 * (np.sin(tb * 0.83 + 1.1) > 0.7)
    top = (3.2 - 2.3 * k ** 1.3) - notch * (k < 0.85)
    bottom = -(2.7 - 2.6 * k ** 0.9) + 0.4 * (np.sin(tb * 1.3 + 0.4) > 0.6)
    blade = (tb >= 0) & (tb <= blade_len) & (u <= top) & (u >= bottom)
    put(blade, BLACK_GLASS)
    # Facets: slanted bands of dark violet
    facets = blade & (((tb * 0.9 + u * 1.7) % 5.0) < 1.2)
    put(facets, FACET)
    put(blade & (((tb * 0.9 + u * 1.7) % 5.0) < 0.45) & (u > 0), FACET_LIGHT)
    # Cracks of white light down the middle
    crack = blade & (np.abs(u - 0.35 * np.sin(tb * 0.7)) < 0.28) & (tb > 2) & (tb < blade_len - 4)
    put(crack, CRACK)
    # The edges split into colour, in broken runs: cyan along the top, magenta along the bottom
    runs = ((tb * 0.6) % 3.0) < 2.0
    put(blade & (u > top - 0.8) & runs, CYAN)
    put(blade & (u < bottom + 0.8) & ~runs, MAGENTA)
    return out, (g1 | g2 | blade), u


def glitch_frames(count=8):
    """{count} frames of the Glitch Blade: slices of it slip sideways, its colours split further, pixels flicker."""
    rng = np.random.default_rng(4111)
    base, blade, u = _glitch_base()
    frames = []
    for f in range(count):
        img = base.copy()
        if f % 2 == 1:
            # Chromatic split: the cyan edge one pixel further up-left, the magenta one further down-right
            cyan = np.all(base[..., :3] == CYAN, axis=-1)
            mag = np.all(base[..., :3] == MAGENTA, axis=-1)
            shift_c = np.roll(np.roll(cyan, -1, axis=0), -1, axis=1) & ~(base[..., 3] > 0)
            shift_m = np.roll(np.roll(mag, 1, axis=0), 1, axis=1) & ~(base[..., 3] > 0)
            img[shift_c] = (*CYAN, 170)
            img[shift_m] = (*MAGENTA, 170)
        if f in (2, 5, 6):
            # A band of rows slipped sideways
            row = int(rng.integers(4, 26))
            h = int(rng.integers(2, 4))
            dx = int(rng.choice([-2, -1, 1, 2]))
            band = img[row:row + h].copy()
            img[row:row + h] = np.roll(band, dx, axis=1)
        if f in (3, 7):
            # Pixels of the blade flicker white or vanish
            ys, xs = np.nonzero(blade)
            pick = rng.choice(len(ys), size=6, replace=False)
            for i in pick[:3]:
                img[ys[i], xs[i]] = (*CRACK, 255)
            for i in pick[3:]:
                img[ys[i], xs[i]] = (0, 0, 0, 0)
        img = _outline(img, (6, 4, 12), alpha_min=200)
        frames.append(img)
    strip = np.concatenate(frames, axis=0)
    return Image.fromarray(strip, "RGBA")


# --- the Ring Chakram ---------------------------------------------------------------------------------------------------

BRONZE_DARK = (58, 34, 18)
BRONZE = (120, 74, 34)
BRONZE_LIGHT = (176, 116, 52)
GOLD = (236, 190, 74)
GOLD_LIGHT = (255, 236, 150)
CRIMSON = (210, 30, 40)
EMBER = (255, 150, 70)
WRAP = (60, 34, 24)
WRAP_LIGHT = (104, 64, 40)


def chakram_frames(count=4):
    """{count} frames of the Ring Chakram: the crimson light inlaid in it runs round once."""
    s = 32
    x, y = _coords(s)
    cx, cy = 17.0, 15.0
    r = np.hypot(x - cx, y - cy)
    ang = np.arctan2(y - cy, x - cx)            # 0 to the right, pi/2 down (image y)
    frames = []
    for f in range(count):
        out = np.zeros((s, s, 4), np.uint8)

        def put(mask, color, a=255):
            out[mask] = (*color, a)

        # Teeth on the outer edge, sharp and leaning the way it spins (none on the grip)
        tooth_phase = ((ang + math.pi) * 10 / (2 * math.pi)) % 1.0
        grip_side = np.abs(((ang - 2.36 + math.pi) % (2 * math.pi)) - math.pi) < 0.75
        teeth = (r > 12.4) & (r < 12.4 + 2.2 * (1.0 - tooth_phase)) & ~grip_side
        put(teeth, GOLD)
        put(teeth & (tooth_phase < 0.35), GOLD_LIGHT)
        ring = (r >= 6.8) & (r <= 12.4)
        put(ring, BRONZE)
        put(ring & (r > 11.1), GOLD)                      # the honed outer edge
        put(ring & (r > 11.8), GOLD_LIGHT)
        put(ring & (r < 7.8), BRONZE_DARK)                # the inner rim
        # Gold inlay: small diamonds round the ring
        inlay = ring & (np.abs(r - 9.4) < 0.55) & (((ang * 8 / math.pi) % 2.0) < 0.5)
        put(inlay, GOLD)
        # The crimson light in its groove, brightest where the running pulse is
        groove = ring & (np.abs(r - 9.4) < 0.5) & ~inlay
        put(groove, CRIMSON)
        pulse_at = -math.pi + 2 * math.pi * f / count
        dist = np.abs((ang - pulse_at + math.pi) % (2 * math.pi) - math.pi)
        put(groove & (dist < 0.55), EMBER)
        put(ring & (dist < 0.3) & (np.abs(r - 9.4) < 1.1), EMBER)
        # Highlights on the upper left of the metal
        put(ring & (r > 7.8) & (r < 8.6) & (ang < -1.6) & (ang > -2.9), BRONZE_LIGHT)
        # The grip: the rim wrapped in leather at the bottom left, where the hand holds it
        wrap = ring & (np.abs(((ang - 2.36 + math.pi) % (2 * math.pi)) - math.pi) < 0.5)
        put(wrap, WRAP)
        put(wrap & (((ang * 14) % 1.0) < 0.45), WRAP_LIGHT)
        out = _outline(out, (24, 12, 6))
        frames.append(out)
    return Image.fromarray(np.concatenate(frames, axis=0), "RGBA")


# --- skill icons (grey, as Epic Fight's own) ---------------------------------------------------------------------------

def _grey(v, a=255):
    return (v, v, v, a)


def murder_stroke_icon():
    """A longsword upside down, its hilt driving down, lines of the blow behind it."""
    s = 32
    out = np.zeros((s, s, 4), np.uint8)
    x, y = _coords(s)
    p0, d, length = _axis((22.0, 4.0), (9.0, 27.0))    # from the point (top right) to the pommel (bottom left)
    n = np.array([d[1], -d[0]])
    t = (x - p0[0]) * d[0] + (y - p0[1]) * d[1]
    u = (x - p0[0]) * n[0] + (y - p0[1]) * n[1]
    blade = (t >= 0) & (t <= length - 9) & (np.abs(u) <= np.clip(t / 4.0, 0, 1) * 1.6)
    out[blade] = _grey(175)
    out[blade & (u > 0.4)] = _grey(215)
    guard = (np.abs(t - (length - 8.0)) <= 0.9) & (np.abs(u) <= 4.6)
    out[guard] = _grey(235)
    grip = (t > length - 7.2) & (t < length - 2.6) & (np.abs(u) <= 0.9)
    out[grip] = _grey(120)
    pommel = (t - (length - 1.4)) ** 2 + u ** 2 <= 2.0 ** 2
    out[pommel] = _grey(240)
    # The blow: arcs fanning out from where the pommel strikes
    hit = np.array([8.0, 28.0])
    rr = np.hypot(x - hit[0], y - hit[1])
    aa = np.arctan2(y - hit[1], x - hit[0])
    for k, (r0, a) in enumerate([(4.5, 200), (7.0, 150), (9.5, 95)]):
        arc = (np.abs(rr - r0) < 0.6) & (aa < -0.2) & (aa > -1.3) & (out[..., 3] == 0)
        out[arc] = _grey(225, a)
    return Image.fromarray(_outline(out, (30, 30, 34)), "RGBA")


def desync_icon():
    """A blade cut in slices slipping apart, three after-images of it behind."""
    s = 32
    out = np.zeros((s, s, 4), np.uint8)
    x, y = _coords(s)
    for k, (dx, a) in enumerate([(-7.0, 70), (-3.5, 130), (0.0, 255)]):
        p0, d, length = _axis((8.0 + dx, 26.0), (26.0 + dx, 5.0))
        n = np.array([d[1], -d[0]])
        t = (x - p0[0]) * d[0] + (y - p0[1]) * d[1]
        u = (x - p0[0]) * n[0] + (y - p0[1]) * n[1]
        shape = (t >= 0) & (t <= length) & (np.abs(u) <= 2.0 * np.clip((length - t) / 7.0, 0, 1))
        # Slices of the blade slipping sideways
        band = ((y // 4) % 3 == 1)
        shifted = np.roll(shape, 2, axis=1) & band
        shape = (shape & ~band) | shifted
        out[shape & (out[..., 3] < a)] = _grey(200 if k == 2 else 160, a)
    edge = out[..., 3] == 255
    return Image.fromarray(_outline(out, (30, 30, 34), alpha_min=255) if edge.any() else out, "RGBA")


def orbit_icon():
    """Two rings on an orbit round a point, the trails of their turning."""
    s = 32
    out = np.zeros((s, s, 4), np.uint8)
    x, y = _coords(s)
    cx, cy = 16.0, 16.0
    rr = np.hypot(x - cx, y - cy)
    aa = np.arctan2(y - cy, x - cx)
    # The orbit's trails: two arcs fading behind each ring
    for start in (0.4, 0.4 + math.pi):
        for i in range(10):
            a0 = start - i * 0.16
            seg = (np.abs(rr - 11.0) < 1.0) & (np.abs(((aa - a0 + math.pi) % (2 * math.pi)) - math.pi) < 0.09)
            out[seg & (out[..., 3] == 0)] = _grey(210, 230 - i * 20)
    for a in (0.4, 0.4 + math.pi):
        rx, ry = cx + 11.0 * math.cos(a), cy + 11.0 * math.sin(a)
        r = np.hypot(x - rx, y - ry)
        ring = (r >= 2.4) & (r <= 4.6)
        out[ring] = _grey(220)
        out[ring & (r > 3.9)] = _grey(250)
    core = rr <= 2.0
    out[core] = _grey(180)
    return Image.fromarray(_outline(out, (30, 30, 34), alpha_min=255), "RGBA")


# --- swing trails ------------------------------------------------------------------------------------------------------

def trail_texture(kind, size=256):
    """A swing trail as Epic Fight lays it out: x along the swing (the newest at the right), y across the blade's
    reach (its tip at the top). Grey to be tinted (steel), or coloured (split colour, crimson-gold)."""
    x, y = _coords(size)
    u, v = x / size, y / size
    fresh = np.clip(u, 0, 1) ** 1.6
    reach = np.clip(1.0 - v, 0, 1)
    out = np.zeros((size, size, 4), np.float64)
    if kind == "steel":
        alpha = fresh * (0.35 + 0.65 * reach ** 0.6) * (v > 0.04)
        edge = np.exp(-((v - 0.1) / 0.05) ** 2)
        c = 200 + 55 * edge
        out[..., 0] = out[..., 1] = out[..., 2] = c
        out[..., 3] = 255 * np.clip(alpha + 0.4 * edge * fresh, 0, 1)
    elif kind == "glitch":
        rng = np.random.default_rng(77)
        bands = rng.random(64)
        band = bands[(v * 64).astype(int).clip(0, 63)]
        torn = np.where(band > 0.82, 0.0, 1.0)            # rows missing, as torn
        block = ((x // 8 + y // 8) % 7 == 0) * 0.6         # blocks of pixels
        hue = (v * 3.0) % 1.0
        cyan = np.array([40, 245, 255]); mag = np.array([255, 40, 220]); white = np.array([250, 250, 255])
        mix = np.where(hue[..., None] < 0.5, cyan, mag)
        edge = np.exp(-((v - 0.08) / 0.05) ** 2)[..., None]
        col = mix * (1 - edge) + white * edge
        out[..., :3] = col
        out[..., 3] = 255 * np.clip(fresh * (0.25 + 0.75 * reach) * torn + block * fresh * 0.4, 0, 1) * (v > 0.03)
    else:  # rings: crimson-gold
        gold = np.array([255, 214, 120]); crimson = np.array([220, 40, 40])
        k = np.clip(v * 1.6, 0, 1)[..., None]
        out[..., :3] = gold * (1 - k) + crimson * k
        stripes = 0.75 + 0.25 * np.sin(v * 40.0)
        out[..., 3] = 255 * np.clip(fresh * (0.3 + 0.7 * reach) * stripes, 0, 1) * (v > 0.03)
    return Image.fromarray(out.clip(0, 255).astype(np.uint8), "RGBA")


# --- writing ------------------------------------------------------------------------------------------------------------

ITEMS = {
    "soldiers_longsword": {"trail": ("steel", [222, 226, 234], [0.0, 0.0, -0.3], [0.0, 0.0, -1.3], 5)},
    "glitch_blade": {"trail": ("glitch", [255, 255, 255], [0.0, 0.0, -0.2], [0.0, 0.05, -1.05], 3)},
    "ring_chakram": {"trail": ("rings", [255, 230, 200], [0.0, 0.0, -0.02], [0.0, 0.0, -0.48], 4)},
}


def main():
    g.save(longsword_texture(), "textures/item/soldiers_longsword.png")
    g.save(glitch_frames(), "textures/item/glitch_blade.png")
    g.write_json("textures/item/glitch_blade.png.mcmeta", {"animation": {"frametime": 2, "frames": [0, 1, 0, 2, 0, 0, 3, 1, 4, 0, 5, 6, 0, 7]}})
    g.save(chakram_frames(), "textures/item/ring_chakram.png")
    g.write_json("textures/item/ring_chakram.png.mcmeta", {"animation": {"frametime": 4, "interpolate": False}})
    for name in ITEMS:
        g.write_json(f"models/item/{name}.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": f"arcanes_oublies:item/{name}"}})
    g.save(murder_stroke_icon(), "textures/gui/skills/weapon_innate/murder_stroke.png")
    g.save(desync_icon(), "textures/gui/skills/weapon_innate/desync.png")
    g.save(orbit_icon(), "textures/gui/skills/weapon_innate/orbit.png")
    for kind in ("steel", "glitch", "rings"):
        g.save(trail_texture(kind), f"textures/particle/{kind}_trail.png")
    for name, info in ITEMS.items():
        kind, color, begin, end, life = info["trail"]
        g.write_json(f"item_skins/{name}.json", {"trail": {
            "color": color, "begin_pos": begin, "end_pos": end, "lifetime": life, "interpolations": 5,
            "texture_path": f"arcanes_oublies:textures/particle/{kind}_trail.png", "particle_type": "epicfight:swing_trail"}})

    # Epic Fight: each item's weapon type (registered by compat/epicfight/EfWeapons), how hard it hits
    write_data("capabilities/weapons/soldiers_longsword.json", {
        "type": "arcanes_oublies:soldiers_longsword", "attributes": {"common": {"impact": 1.8, "max_strikes": 2, "armor_negation": 10}}})
    write_data("capabilities/weapons/glitch_blade.json", {
        "type": "arcanes_oublies:glitch_blade", "attributes": {"common": {"impact": 0.9, "max_strikes": 2, "armor_negation": 20}}})
    write_data("capabilities/weapons/ring_chakram.json", {
        "type": "arcanes_oublies:ring_chakram", "attributes": {"common": {"impact": 0.6, "max_strikes": 2}}})
    write_data("skill_parameters/murder_stroke.json", {"consumption": 45.0})
    write_data("skill_parameters/desync.json", {"consumption": 40.0})
    write_data("skill_parameters/orbit.json", {"consumption": 40.0})

    # Recipes
    write_data("recipe/soldiers_longsword.json", {
        "type": "minecraft:crafting_shaped", "category": "equipment",
        "pattern": ["  I", " I ", "LS "],
        "key": {"I": {"item": "minecraft:iron_ingot"}, "L": {"item": "minecraft:leather"}, "S": {"item": "minecraft:stick"}},
        "result": {"id": "arcanes_oublies:soldiers_longsword", "count": 1}})
    write_data("recipe/glitch_blade.json", {
        "type": "minecraft:crafting_shaped", "category": "equipment",
        "pattern": [" AE", "OEA", "NO "],
        "key": {"A": {"item": "minecraft:amethyst_shard"}, "E": {"item": "minecraft:echo_shard"},
                "O": {"item": "minecraft:obsidian"}, "N": {"item": "minecraft:netherite_scrap"}},
        "result": {"id": "arcanes_oublies:glitch_blade", "count": 1}})
    write_data("recipe/ring_chakram.json", {
        "type": "minecraft:crafting_shaped", "category": "equipment",
        "pattern": [" C ", "G G", " L "],
        "key": {"C": {"item": "minecraft:copper_ingot"}, "G": {"item": "minecraft:gold_ingot"}, "L": {"item": "minecraft:leather"}},
        "result": {"id": "arcanes_oublies:ring_chakram", "count": 1}})

    moveset_animations.main([])


if __name__ == "__main__":
    main()
