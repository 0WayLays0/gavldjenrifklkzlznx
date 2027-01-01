#!/usr/bin/env python3
"""Draws every texture of the addon and writes the item models that go with them.

All art is original (Iron's Spells' license forbids reusing its assets). Run from the repository root:
    python3 tools/gen_assets.py
Needs Pillow. Re-running overwrites the files it writes (see main() here and in explosion_assets.py, book_assets.py,
errethys_assets.py, physical_assets.py, boss_assets.py, rune_assets.py, glyph_assets.py,
token_assets.py, verdigris_assets.py, wall_assets.py, ritual_assets.py, gem_assets.py, gold_assets.py, cosmos_assets.py,
bone_assets.py, wood_assets.py, water_assets.py, fire_assets.py, wind_assets.py, sand_assets.py, lotus_assets.py, aurora_assets.py, clockwork_assets.py, mend_assets.py, trap_assets.py, plant_assets.py, music_assets.py, creative_assets.py, scroll_assets.py, metier_assets.py (with alembic_art.py, station_assets.py and medical_assets.py), piege_assets.py, gale_assets.py, ring_assets.py, smoke_assets.py, aberration_assets.py, fist_assets.py, pollution_assets.py, claw_assets.py, obsidian_assets.py, arithmancy_assets.py, chronomancy_assets.py, umbra_assets.py, steam_assets.py, magnet_assets.py, nightmare_assets.py, leg_assets.py, tomes.py (every spellbook), terra_assets.py, screen_fx_assets.py, screen_assets.py, divine_assets.py, loot_box_assets.py, goblin_assets.py and ozmek_assets.py) and nothing else.
"""
import json
import math
import os

from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "arcanes_oublies")

# Gold palette, darkest to brightest
OUTLINE = (78, 42, 6)
SHADOW = (160, 96, 14)
BASE = (226, 160, 30)
LIGHT = (250, 206, 66)
HIGH = (255, 240, 160)
GLINT = (255, 255, 236)

CREAM = (243, 229, 190)
CREAM_SHADE = (206, 184, 132)
PARCH_LINE = (118, 84, 42)
TOPAZ = (255, 214, 40)
TOPAZ_DARK = (196, 120, 0)
TOPAZ_LIGHT = (255, 250, 200)


def save(img, rel):
    path = os.path.join(ROOT, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path, optimize=True)
    print("wrote", os.path.relpath(path))


def write_json(rel, data):
    path = os.path.join(ROOT, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)
        f.write("\n")
    print("wrote", os.path.relpath(path))


def lerp(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(len(a)))


def from_grid(rows, legend, size=16):
    """Pixel art from a character grid; '.' is transparent."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        assert len(row) == size, (y, row, len(row))
        for x, ch in enumerate(row):
            if ch != ".":
                c = legend[ch]
                img.putpixel((x, y), c + (255,) if len(c) == 3 else c)
    return img


def spell_background(cx, cy, inner, outer, radius=11.0):
    """Opaque 16x16 icon background: a soft glow around (cx, cy) fading to a dark rim."""
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            d = math.hypot(x + .5 - cx, y + .5 - cy) / radius
            img.putpixel((x, y), lerp(inner, outer, d) + (255,))
    return img


def outline_pass(img, color):
    """Adds a 1px outline around opaque pixels of a transparent sprite."""
    out = img.copy()
    w, h = img.size
    for y in range(h):
        for x in range(w):
            if img.getpixel((x, y))[3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < w and 0 <= ny < h and img.getpixel((nx, ny))[3] > 0:
                        out.putpixel((x, y), color + (255,))
                        break
    return out


# ---------------------------------------------------------------- spell icons

def gold_bolt_icon():
    # Comet flying toward the bottom-left: a glowing ingot head and a tapering tail of molten gold
    img = spell_background(4.5, 11.5, (112, 66, 10), (26, 14, 6), 13)
    head = (4.6, 11.4)
    tail_dir = (1 / math.sqrt(2), -1 / math.sqrt(2))
    perp = (1 / math.sqrt(2), 1 / math.sqrt(2))
    sprite = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            px, py = x + .5 - head[0], y + .5 - head[1]
            s = px * tail_dir[0] + py * tail_dir[1]
            r = px * perp[0] + py * perp[1]
            if -2.6 <= s <= 2.2 and abs(r) <= 1.75:
                # Ingot: lit top-left face, shaded bottom-right face, bright ridge
                if r < -0.9:
                    c = HIGH
                elif r < 0.1:
                    c = LIGHT
                elif r < 0.9:
                    c = BASE
                else:
                    c = SHADOW
                if s < -2.0 and r < 0.5:
                    c = GLINT
                sprite.putpixel((x, y), c + (255,))
            elif s > 2.2 and abs(r) <= max(0.0, 2.3 - (s - 2.2) * .19):
                t = (s - 2.2) / 12.0
                if abs(r) < 0.8:
                    c = lerp(GLINT, LIGHT, t * 1.4)
                elif abs(r) < 1.5:
                    c = lerp(LIGHT, BASE, t * 1.2)
                else:
                    c = lerp(BASE, SHADOW, t)
                sprite.putpixel((x, y), c + (255,))
    sprite = outline_pass(sprite, OUTLINE)
    # Keep the tail end soft: no outline on the last stretch of the tail
    for y in range(16):
        for x in range(16):
            px, py = x + .5 - head[0], y + .5 - head[1]
            s = px * tail_dir[0] + py * tail_dir[1]
            if s > 7 and sprite.getpixel((x, y))[:3] == OUTLINE:
                sprite.putpixel((x, y), (0, 0, 0, 0))
    img.alpha_composite(sprite)
    for (x, y) in ((1, 8), (8, 14), (11, 9), (6, 2)):
        img.putpixel((x, y), GLINT + (255,))
    for (x, y) in ((1, 7), (1, 9), (0, 8), (2, 8)):
        img.putpixel((x, y), lerp(img.getpixel((x, y))[:3], LIGHT, .6) + (255,))
    return img


def gilded_chains_icon():
    img = spell_background(8, 8, (94, 58, 12), (22, 12, 10), 11)
    sprite = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    # Two thick chains crossing in an X: bright link faces alternate with shaded joints every 2 px
    for k in range(1, 15):
        joint = (k // 2) % 2 == 1
        for (x, y) in ((k, k), (k + 1, k), (15 - k, k), (14 - k, k)):
            if 0 <= x < 16:
                if joint:
                    c = SHADOW
                else:
                    c = HIGH if (x + y) % 3 == 0 else LIGHT
                sprite.putpixel((x, y), c + (255,))
    sprite = outline_pass(sprite, OUTLINE)
    img.alpha_composite(sprite)
    # Small padlock where the chains cross
    lock = from_grid([
        "................",
        "................",
        "................",
        "................",
        "................",
        "......oooo......",
        ".....ohoohs.....",
        ".....oo..oo.....",
        ".....oooooo.....",
        ".....ohlllo.....",
        ".....olbobo.....",
        ".....obbsso.....",
        ".....oooooo.....",
        "................",
        "................",
        "................",
    ], {"o": OUTLINE, "h": HIGH, "l": LIGHT, "b": BASE, "s": SHADOW})
    img.alpha_composite(lock)
    return img


# ---------------------------------------------------------------- items

def affinity_ring_gold():
    return from_grid([
        "................",
        "......oooo......",
        ".....oghgo......",
        ".....ogtgo......",
        "....oooooooo....",
        "...ohllllbbso...",
        "..ohlo....obso..",
        "..olo......oso..",
        "..olo......oso..",
        "..olo......oso..",
        "..obso....osso..",
        "...obbbbbssso...",
        "....oooooooo....",
        "................",
        "................",
        "................",
    ], {"o": OUTLINE, "h": HIGH, "l": LIGHT, "b": BASE, "s": SHADOW,
        "g": TOPAZ, "t": TOPAZ_DARK})


# ---------------------------------------------------------------- painted icons (drawn large, scaled down)

def painted(size, draw, background=None, final=16):
    """Draws at {size}x{size} with draw(d, img), then scales down to final x final (soft, painterly like Iron's icons)."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    if background is not None:
        cx, cy, inner, outer = background
        bg = Image.new("RGBA", (size, size))
        for y in range(size):
            for x in range(size):
                t = math.hypot(x - cx * size, y - cy * size) / (size * .75)
                bg.putpixel((x, y), lerp(inner, outer, t) + (255,))
        img = bg
    d = ImageDraw.Draw(img)
    draw(d, img, size)
    small = img.resize((final, final), Image.LANCZOS)
    # Bring back crisp edges lost in the downscale
    return small.filter(ImageFilter.UnsharpMask(radius=1, percent=90, threshold=0))


def glow_spot(img, cx, cy, radius, color, strength=1.0):
    """Adds light around (cx, cy) (additive)."""
    w, h = img.size
    px = img.load()
    for y in range(max(0, int(cy - radius)), min(h, int(cy + radius) + 1)):
        for x in range(max(0, int(cx - radius)), min(w, int(cx + radius) + 1)):
            t = math.hypot(x - cx, y - cy) / radius
            if t < 1:
                k = (1 - t) ** 2 * strength
                r, g, b, a = px[x, y]
                px[x, y] = (min(255, int(r + color[0] * k)), min(255, int(g + color[1] * k)), min(255, int(b + color[2] * k)), max(a, int(255 * min(1, k * 2))))


def ingot_poly(cx, cy, length, width, angle):
    """Top face of an ingot as a parallelogram-ish trapezoid, rotated."""
    ca, sa = math.cos(angle), math.sin(angle)
    pts = [(-length / 2, -width / 2), (length / 2, -width / 2), (length / 2 + width * .3, width / 2), (-length / 2 - width * .3, width / 2)]
    return [(cx + x * ca - y * sa, cy + x * sa + y * ca) for x, y in pts]


def goldfall_icon():
    def draw(d, img, S):
        for i, (x, y, l) in enumerate(((.3, .3, .2), (.62, .2, .16), (.5, .58, .24))):
            # falling streak
            d.line((x * S + S * .15, y * S - S * .25, x * S, y * S), fill=(255, 200, 80, 140), width=int(S * .08))
            poly = ingot_poly(x * S, y * S, l * S, l * S * .45, math.radians(-20))
            d.polygon(poly, fill=BASE + (255,), outline=OUTLINE + (255,))
            d.line(poly[0:2], fill=HIGH + (255,), width=max(1, S // 40))
        glow_spot(img, .5 * S, .9 * S, .45 * S, (255, 170, 40), 1.2)
        d.line((0, .93 * S, S, .93 * S), fill=(60, 30, 8, 255), width=int(S * .1))
    return painted(64, draw, (.5, .9, (90, 54, 14), (14, 10, 26)))


def golden_spikes_icon():
    def draw(d, img, S):
        glow_spot(img, .5 * S, .85 * S, .6 * S, (255, 180, 50), .9)
        for x, h, w in ((.18, .35, .14), (.42, .55, .17), (.7, .78, .2)):
            base = .9 * S
            tip = (x * S, base - h * S)
            left = (x * S - w * S / 2, base)
            right = (x * S + w * S / 2, base)
            d.polygon([left, tip, (x * S, base)], fill=HIGH + (255,))
            d.polygon([(x * S, base), tip, right], fill=SHADOW + (255,))
            d.line([left, tip, right], fill=OUTLINE + (255,), width=max(1, S // 40))
        d.rectangle((0, .9 * S, S, S), fill=(50, 26, 8, 255))
    return painted(64, draw, (.5, .8, (80, 46, 10), (16, 10, 8)))


def midas_curse_icon():
    def draw(d, img, S):
        glow_spot(img, .5 * S, .45 * S, .55 * S, (255, 190, 60), .7)
        # Golden bust: head and shoulders
        d.ellipse((.33 * S, .16 * S, .67 * S, .54 * S), fill=BASE + (255,), outline=OUTLINE + (255,), width=max(1, S // 32))
        d.pieslice((.12 * S, .5 * S, .88 * S, 1.3 * S), 180, 360, fill=SHADOW + (255,), outline=OUTLINE + (255,), width=max(1, S // 32))
        d.ellipse((.38 * S, .2 * S, .52 * S, .36 * S), fill=HIGH + (255,))
        # Cracks of the shattering statue
        crack = (40, 16, 4, 255)
        w = max(1, S // 40)
        d.line([(.55 * S, .2 * S), (.5 * S, .32 * S), (.58 * S, .42 * S), (.52 * S, .54 * S)], fill=crack, width=w)
        d.line([(.5 * S, .62 * S), (.4 * S, .74 * S), (.45 * S, .86 * S)], fill=crack, width=w)
        d.line([(.6 * S, .66 * S), (.7 * S, .8 * S)], fill=crack, width=w)
    return painted(64, draw, (.5, .4, (70, 40, 12), (18, 10, 6)))


def aurum_blade_icon():
    def draw(d, img, S):
        glow_spot(img, .5 * S, .55 * S, .55 * S, (255, 200, 80), .9)
        w = max(1, S // 40)
        # Blade pointing down
        d.polygon([(.43 * S, .3 * S), (.57 * S, .3 * S), (.57 * S, .82 * S), (.5 * S, .97 * S), (.43 * S, .82 * S)], fill=LIGHT + (255,), outline=OUTLINE + (255,))
        d.line((.5 * S, .32 * S, .5 * S, .92 * S), fill=GLINT + (255,), width=w)
        # Crossguard, grip and pommel
        d.rectangle((.24 * S, .22 * S, .76 * S, .3 * S), fill=BASE + (255,), outline=OUTLINE + (255,))
        d.rectangle((.45 * S, .08 * S, .55 * S, .22 * S), fill=(120, 60, 16, 255), outline=OUTLINE + (255,))
        d.ellipse((.42 * S, .01 * S, .58 * S, .12 * S), fill=TOPAZ + (255,), outline=OUTLINE + (255,))
    return painted(64, draw, (.5, .55, (84, 52, 14), (12, 10, 22)))


def molten_torrent_icon():
    def draw(d, img, S):
        glow_spot(img, .75 * S, .85 * S, .5 * S, (255, 110, 10), 1.2)
        w = int(S * .16)
        pts = [(.1 * S, .1 * S), (.35 * S, .3 * S), (.55 * S, .55 * S), (.72 * S, .82 * S)]
        d.line(pts, fill=(230, 110, 10, 255), width=w, joint="curve")
        d.line(pts, fill=(255, 190, 40, 255), width=int(w * .55), joint="curve")
        d.line(pts[:3], fill=(255, 240, 160, 255), width=int(w * .2), joint="curve")
        d.ellipse((.5 * S, .82 * S, .98 * S, .98 * S), fill=(255, 150, 20, 255))
        for x, y in ((.25 * S, .5 * S), (.45 * S, .78 * S), (.85 * S, .62 * S)):
            d.ellipse((x - .04 * S, y - .04 * S, x + .04 * S, y + .04 * S), fill=(255, 200, 60, 255))
    return painted(64, draw, (.6, .8, (70, 30, 6), (14, 8, 6)))


def chestplate_shape(d, S, ox=0.0, oy=0.0, scale=1.0):
    def p(x, y):
        return (ox * S + x * S * scale, oy * S + y * S * scale)
    body = [p(.2, .18), p(.38, .12), p(.5, .2), p(.62, .12), p(.8, .18), p(.92, .4), p(.8, .46), p(.78, .9), p(.22, .9), p(.2, .46), p(.08, .4)]
    d.polygon(body, fill=BASE + (255,), outline=OUTLINE + (255,))
    d.polygon([p(.3, .25), p(.5, .3), p(.5, .85), p(.3, .85)], fill=LIGHT + (255,))
    d.line([p(.5, .22), p(.5, .88)], fill=SHADOW + (255,), width=max(1, int(S * scale) // 40))
    d.line([p(.25, .55), p(.75, .55)], fill=SHADOW + (255,), width=max(1, int(S * scale) // 50))
    d.line([p(.32, .27), p(.32, .8)], fill=HIGH + (255,), width=max(1, int(S * scale) // 40))


def gilded_armor_icon():
    def draw(d, img, S):
        glow_spot(img, .5 * S, .5 * S, .6 * S, (255, 190, 60), .8)
        chestplate_shape(d, S)
        for x, y in ((.15 * S, .75 * S), (.85 * S, .7 * S), (.12 * S, .25 * S)):
            d.line((x - .05 * S, y, x + .05 * S, y), fill=GLINT + (255,), width=max(1, S // 32))
            d.line((x, y - .05 * S, x, y + .05 * S), fill=GLINT + (255,), width=max(1, S // 32))
    return painted(64, draw, (.5, .5, (76, 46, 12), (14, 10, 10)))


def helmet_shape(d, S):
    w = max(1, S // 32)
    d.chord((.18 * S, .1 * S, .82 * S, .8 * S), 180, 360, fill=BASE + (255,), outline=OUTLINE + (255,), width=w)
    d.rectangle((.18 * S, .44 * S, .82 * S, .86 * S), fill=BASE + (255,), outline=OUTLINE + (255,), width=w)
    d.rectangle((.26 * S, .2 * S, .4 * S, .8 * S), fill=LIGHT + (255,))
    d.rectangle((.47 * S, .08 * S, .53 * S, .5 * S), fill=HIGH + (255,))
    # Glowing visor slit
    d.rectangle((.24 * S, .5 * S, .76 * S, .58 * S), fill=(30, 14, 4, 255))
    d.rectangle((.3 * S, .52 * S, .42 * S, .56 * S), fill=GLINT + (255,))
    d.rectangle((.58 * S, .52 * S, .7 * S, .56 * S), fill=GLINT + (255,))


def golden_sentinels_icon():
    def draw(d, img, S):
        glow_spot(img, .5 * S, .45 * S, .6 * S, (255, 190, 60), .8)
        helmet_shape(d, S)
    return painted(64, draw, (.5, .45, (70, 44, 12), (12, 10, 18)))


def sun_of_eldorado_icon():
    def draw(d, img, S):
        c = S / 2
        for k in range(16):
            ang = k * math.pi / 8
            r = (.47 if k % 2 == 0 else .34) * S
            half = math.pi / 22
            d.polygon([(c + math.cos(ang - half) * .2 * S, c + math.sin(ang - half) * .2 * S),
                       (c + math.cos(ang) * r, c + math.sin(ang) * r),
                       (c + math.cos(ang + half) * .2 * S, c + math.sin(ang + half) * .2 * S)], fill=LIGHT + (255,))
        d.ellipse((c - .22 * S, c - .22 * S, c + .22 * S, c + .22 * S), fill=BASE + (255,), outline=OUTLINE + (255,), width=max(1, S // 40))
        glow_spot(img, c, c, .5 * S, (255, 220, 120), 1.0)
        d.ellipse((c - .1 * S, c - .1 * S, c + .1 * S, c + .1 * S), fill=GLINT + (255,))
    return painted(64, draw, (.5, .5, (110, 60, 10), (20, 10, 30)))


def midas_curse_effect_icon():
    def draw(d, img, S):
        d.ellipse((.12 * S, .12 * S, .88 * S, .88 * S), fill=BASE + (255,), outline=OUTLINE + (255,), width=max(1, S // 24))
        d.ellipse((.22 * S, .22 * S, .78 * S, .78 * S), outline=SHADOW + (255,), width=max(1, S // 30))
        d.ellipse((.3 * S, .26 * S, .5 * S, .44 * S), fill=HIGH + (255,))
        d.line([(.58 * S, .2 * S), (.5 * S, .45 * S), (.6 * S, .6 * S), (.48 * S, .82 * S)], fill=(40, 16, 4, 255), width=max(1, S // 24))
    return painted(72, draw, None, 18)


def gilded_armor_effect_icon():
    def draw(d, img, S):
        chestplate_shape(d, S, .02, 0.0, .96)
    return painted(72, draw, None, 18)


def molten_pool():
    """Additive (black = invisible): a ragged pool, white-hot centre, orange rim."""
    size = 64
    img = Image.new("RGBA", (size, size))
    c = size / 2
    for y in range(size):
        for x in range(size):
            ang = math.atan2(y - c, x - c)
            edge = .82 + .1 * math.sin(ang * 5) + .06 * math.sin(ang * 11 + 1.3)
            t = math.hypot(x - c, y - c) / (c * edge)
            if t >= 1:
                img.putpixel((x, y), (0, 0, 0, 255))
                continue
            swirl = .5 + .5 * math.sin(t * 9 + ang * 3)
            col = lerp((255, 245, 190), (255, 140, 15), t ** .8)
            col = lerp(col, (255, 200, 60), swirl * .3)
            k = min(1, (1 - t) * 3)
            img.putpixel((x, y), tuple(int(v * k) for v in col) + (255,))
    return img


def golden_sentinel_skin():
    """64x64 humanoid skin (zombie layout): dark bronze body under the armor, gold mask with a dark visor."""
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    for y in range(64):
        for x in range(64):
            n = ((x * 13 + y * 7) % 9) / 9
            img.putpixel((x, y), lerp((120, 72, 14), (90, 50, 10), n) + (255,))
    d = ImageDraw.Draw(img)
    # Head front (8..16, 8..16): gold mask with a visor slit
    d.rectangle((8, 8, 15, 15), fill=BASE + (255,))
    d.rectangle((8, 8, 15, 8), fill=HIGH + (255,))
    d.rectangle((8, 11, 15, 12), fill=(30, 14, 4, 255))
    d.line((11, 13, 12, 15), fill=SHADOW + (255,))
    # Hat layer (40..64, 0..16) left empty
    d.rectangle((32, 0, 63, 15), fill=(0, 0, 0, 0))
    return img


def golden_sentinel_eyes():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    for x in (9, 10, 13, 14):
        img.putpixel((x, 11), (255, 240, 150, 255))
        img.putpixel((x, 12), (255, 200, 60, 255))
    return img


# ---------------------------------------------------------------- models

def item_models():
    write_json("models/item/affinity_ring_gold.json", {"parent": "item/generated", "textures": {"layer0": "arcanes_oublies:item/affinity_ring_gold"}})
    book_models("golden_grimoire")


def book_models(name):
    """A spellbook: its icon in the GUI, the 3D book everywhere else. Its shape, its texture and its icon are made in tomes.py."""
    import tomes
    write_json(f"models/item/{name}.json", {
        "parent": "minecraft:item/handheld",
        "loader": "neoforge:separate_transforms",
        "base": {"parent": f"arcanes_oublies:item/{name}_3d"},
        "perspectives": {"gui": {"parent": f"arcanes_oublies:item/{name}_gui"}},
    })
    write_json(f"models/item/{name}_gui.json", {"parent": "item/generated", "textures": {"layer0": f"arcanes_oublies:item/{name}"}})
    tomes.forge(name)


def main():
    save(gold_bolt_icon(), "textures/gui/spell_icons/gold_bolt.png")
    save(gilded_chains_icon(), "textures/gui/spell_icons/gilded_chains.png")
    save(affinity_ring_gold(), "textures/item/affinity_ring_gold.png")
    save(goldfall_icon(), "textures/gui/spell_icons/goldfall.png")
    save(golden_spikes_icon(), "textures/gui/spell_icons/golden_spikes.png")
    save(midas_curse_icon(), "textures/gui/spell_icons/midas_curse.png")
    save(aurum_blade_icon(), "textures/gui/spell_icons/aurum_blade.png")
    save(molten_torrent_icon(), "textures/gui/spell_icons/molten_torrent.png")
    save(gilded_armor_icon(), "textures/gui/spell_icons/gilded_armor.png")
    save(golden_sentinels_icon(), "textures/gui/spell_icons/golden_sentinels.png")
    save(sun_of_eldorado_icon(), "textures/gui/spell_icons/sun_of_eldorado.png")
    save(midas_curse_effect_icon(), "textures/mob_effect/midas_curse.png")
    save(gilded_armor_effect_icon(), "textures/mob_effect/gilded_armor.png")
    save(molten_pool(), "textures/entity/molten_pool.png")
    save(golden_sentinel_skin(), "textures/entity/golden_sentinel.png")
    save(golden_sentinel_eyes(), "textures/entity/golden_sentinel_eyes.png")
    item_models()
    import explosion_assets
    explosion_assets.main()
    import book_assets
    book_assets.main()
    import errethys_assets
    errethys_assets.main()
    import physical_assets
    physical_assets.main()
    import boss_assets
    boss_assets.main()
    import rune_assets
    rune_assets.main()
    import rune_stones
    rune_stones.main()
    import glyph_assets
    glyph_assets.main()
    import token_assets
    token_assets.main()
    import verdigris_assets
    verdigris_assets.main()
    import wall_assets
    wall_assets.main()
    import ritual_assets
    ritual_assets.main()
    import gem_assets
    gem_assets.main()
    import gold_assets
    gold_assets.main()
    import cosmos_assets
    cosmos_assets.main()
    import bone_assets
    bone_assets.main()
    import wood_assets
    wood_assets.main()
    import water_assets
    water_assets.main()
    import fire_assets
    fire_assets.main()
    import wind_assets
    wind_assets.main()
    import sand_assets
    sand_assets.main()
    import lotus_assets
    lotus_assets.main()
    import aurora_assets
    aurora_assets.main()
    import clockwork_assets
    clockwork_assets.main()
    import mend_assets
    mend_assets.main()
    import trap_assets
    trap_assets.main()
    import plant_assets
    plant_assets.main()
    import music_assets
    music_assets.main()
    import creative_assets
    creative_assets.main()
    import scroll_assets
    scroll_assets.main()
    import metier_assets
    metier_assets.main()
    import piege_assets
    piege_assets.main()
    import gale_assets
    gale_assets.main()
    import ring_assets
    ring_assets.main()
    import smoke_assets
    smoke_assets.main()
    import aberration_assets
    aberration_assets.main()
    import fist_assets
    fist_assets.main()
    import pollution_assets
    pollution_assets.main()
    import claw_assets
    claw_assets.main()
    import obsidian_assets
    obsidian_assets.main()
    import arithmancy_assets
    arithmancy_assets.main()
    import chronomancy_assets
    chronomancy_assets.main()
    import umbra_assets
    umbra_assets.main()
    import divine_assets
    divine_assets.main()
    import addon_tomes
    addon_tomes.main()
    import mycelian_assets
    mycelian_assets.main()
    import loot_box_assets
    loot_box_assets.main()
    import steam_assets
    steam_assets.main()
    import leg_assets
    leg_assets.main()
    import magnet_assets
    magnet_assets.main()
    import nightmare_assets
    nightmare_assets.main()
    import teleport_assets
    teleport_assets.main()
    import frost_assets
    frost_assets.main()
    import nexus_assets
    nexus_assets.main()
    import bracer_assets
    bracer_assets.main()
    import terra_assets
    terra_assets.main()
    import screen_fx_assets
    screen_fx_assets.main()
    import screen_assets
    screen_assets.main()
    import goblin_assets
    goblin_assets.main()
    import ozmek_assets
    ozmek_assets.main()


if __name__ == "__main__":
    main()
