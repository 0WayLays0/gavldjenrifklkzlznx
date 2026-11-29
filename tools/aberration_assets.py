#!/usr/bin/env python3
"""Aberration's art: the real cracking open. Light split into its colours, the picture breaking into pixels, and the
void beyond, black, looking back. A pixel to build glitches with, an eye drawn as in a comic (lavender lids and ink
lines, a white with faint swirls, an iris of blue rings) in four stages of opening, the iridescent sheen of melting
ground, black-and-white static, the band of a spectrum, the void's black disc, the spell icons, the Codex of
Aberration (black cloth split by a prismatic crack, an eye at its heart) and its affinity ring; and the screen's own
effect, a post shader (light split into its colours, the picture's slices slipping, the colour drained, a radiance).

Called by gen_assets.py (run that one, or this file alone). Original art, drawn here (after references the user gave
for the mood; nothing copied from them).
"""
import colorsys
import math
import os

import numpy as np
from PIL import Image

import codex_kit as ck
import gen_assets as g

WHITE = (250, 250, 255)
LAVENDER = (190, 160, 240)
VIOLET = (120, 70, 220)
INK = (24, 16, 48)
IRIS = (60, 120, 255)
IRIS_LIGHT = (140, 220, 255)
NIGHT = (8, 8, 14)
BG = (24, 20, 40)


def _hue(h, s=1.0, v=1.0):
    r, gg, b = colorsys.hsv_to_rgb(h % 1.0, s, v)
    return int(r * 255), int(gg * 255), int(b * 255)


def pixel_texture():
    """8 x 8: a pixel, white, a little dimmer at its rim; coloured by the vertices."""
    out = np.zeros((8, 8, 4), np.uint8)
    for y in range(8):
        for x in range(8):
            edge = x in (0, 7) or y in (0, 7)
            out[y, x] = (220, 220, 220, 255) if edge else (255, 255, 255, 255)
    return Image.fromarray(out, "RGBA")


def _eye(open_k, rng):
    """One eye, 64 x 64 with the eye 60 wide, open by {@code open_k} (0 shut, 1 wide)."""
    s = 64
    out = np.zeros((s, s, 4), np.uint8)
    cx, cy = s / 2, s / 2
    half_w = 29
    half_h = 15 * open_k
    for y in range(s):
        for x in range(s):
            u = (x - cx) / half_w
            if abs(u) > 1:
                continue
            # The almond: lids curving to sharp corners
            lid = (1 - u * u) ** .9
            top = cy - half_h * lid - 1.5
            bottom = cy + half_h * lid * .85 + 1.5
            ink = 2.2
            if top - 3.5 <= y < top or bottom < y <= bottom + 3.5:
                # The lids, lavender with ink edges and hatching
                c = LAVENDER if (x + y) % 5 else (150, 120, 210)
                if y < top - 2.6 or y > bottom + 2.6:
                    c = INK
                out[y, x] = c + (255,)
                continue
            if open_k < .08:
                if abs(y - cy) < 1.5:
                    out[y, x] = INK + (255,)
                continue
            if not top <= y <= bottom:
                continue
            if y - top < ink * .6 or bottom - y < ink * .6:
                out[y, x] = INK + (255,)
                continue
            # The white, with faint swirls
            c = np.array(WHITE, np.float32)
            dx, dy = x - cx, y - cy
            r = math.sqrt(dx * dx + dy * dy)
            swirl = math.sin(r * .9 + math.atan2(dy, dx) * 3)
            if swirl > .8:
                c = c * .86 + np.array(LAVENDER) * .14
            # The iris: rings of blue round a black pupil, a highlight
            ir = 11 * min(1, open_k * 1.3)
            if r < ir:
                k = r / max(1, ir)
                if k < .32:
                    c = np.array(NIGHT, np.float32)
                elif k < .45:
                    c = np.array(IRIS_LIGHT, np.float32)
                else:
                    ring = math.sin(k * 26) * .5 + .5
                    c = np.array(IRIS, np.float32) * (.7 + .3 * ring) + np.array(IRIS_LIGHT, np.float32) * .3 * ring
                if k > .92:
                    c = np.array(INK, np.float32)
                if (dx + 4) ** 2 + (dy + 4) ** 2 < 5:
                    c = np.array(WHITE, np.float32)
            out[y, x] = np.clip(c, 0, 255).astype(np.uint8).tolist() + [255]
    return out


def eye_texture():
    """256 x 256, a 4 x 4 sheet: the eye shut, a third open, two thirds, wide open (cells 0 to 3)."""
    rng = np.random.default_rng(5401)
    sheet = np.zeros((256, 256, 4), np.uint8)
    for k, open_k in enumerate((0, .35, .7, 1)):
        sheet[0:64, k * 64:(k + 1) * 64] = _eye(open_k, rng)
    return Image.fromarray(sheet, "RGBA")


def oil_texture():
    """128 x 128, tiling: the sheen of melting ground, every colour sliding into the next, thin black threads curling
    through it."""
    n = 128
    out = np.zeros((n, n, 4), np.uint8)
    for y in range(n):
        for x in range(n):
            a = 2 * math.pi * x / n
            b = 2 * math.pi * y / n
            w = math.sin(a * 2 + math.sin(b * 3) * 1.5) + math.sin(b * 2 + math.cos(a * 3) * 1.4) + .5 * math.sin((a + b) * 4)
            hue = (w * .18 + .5) % 1
            thread = abs(math.sin(a * 3 + b * 2 + w * 1.7))
            if thread < .07:
                out[y, x] = (10, 8, 16, 255)
            else:
                out[y, x] = _hue(hue, .75, .95) + (255,)
    return Image.fromarray(out, "RGBA")


def static_texture():
    """64 x 64: black-and-white static in streaked rows, with holes in it."""
    rng = np.random.default_rng(5402)
    out = np.zeros((64, 64, 4), np.uint8)
    for y in range(64):
        row = rng.uniform(.3, 1)
        for x in range(64):
            v = rng.uniform(0, 1) * row
            if rng.uniform(0, 1) < .38:
                continue
            g8 = int(255 * (v ** .7))
            out[y, x] = (g8, g8, g8, 255)
    return Image.fromarray(out, "RGBA")


def spectrum_texture():
    """64 x 8, drawn as light: the colours of a spectrum along U (tiling), brightest down the middle of V."""
    out = np.zeros((8, 64, 4), np.uint8)
    for y in range(8):
        k = math.exp(-((y - 3.5) ** 2) / 5)
        for x in range(64):
            r, gg, b = _hue(x / 64)
            out[y, x] = (int(r * k), int(gg * k), int(b * k), 255)
    return Image.fromarray(out, "RGBA")


def void_texture():
    """64 x 64: the void's disc, flat black with a hard edge (drawn solid: nothing shows through it)."""
    out = np.zeros((64, 64, 4), np.uint8)
    for y in range(64):
        for x in range(64):
            if (x - 31.5) ** 2 + (y - 31.5) ** 2 < 31 ** 2:
                out[y, x] = (4, 2, 8, 255)
    return Image.fromarray(out, "RGBA")


# ---------------------------------------------------------------- icons

def _icon(draw):
    return ck.icon(draw, BG, NIGHT)


def _pix(d, S, x, y, size, c):
    d.rectangle((x * S, y * S, (x + size) * S, (y + size) * S), fill=ck.a(c))


FRINGE = ((0, 229, 255), (255, 43, 214), (255, 230, 0))


def _shard(d, S, pts, split=.025):
    """A black shard with cyan, magenta and yellow slipping off its edges."""
    for (dx, dy), c in zip(((-split, split * .4), (split, -split * .3), (split * .3, split)), FRINGE):
        d.polygon([((x + dx) * S, (y + dy) * S) for x, y in pts], fill=ck.a(c))
    d.polygon([(x * S, y * S) for x, y in pts], fill=ck.a((5, 3, 8)))


def pixel_shards_icon():
    def draw(d, img, S):
        d.ellipse((.08 * S, .1 * S, .92 * S, .9 * S), fill=ck.a((232, 232, 242)))
        for k in range(5):
            a = math.radians(-60 + k * 30)
            cx, cy = .5 + math.cos(a) * .3, .55 + math.sin(a) * .3 - .12
            _shard(d, S, [(cx - .09, cy + .07), (cx + .08, cy + .08), (cx + math.cos(a) * .2, cy + math.sin(a) * .2 - .06)], .035)
        for k in range(4):
            _pix(d, S, .2 + k * .17, .78 + (k % 2) * .06, .05, _hue(k / 4))
    return _icon(draw)


def light_corridor_icon():
    def draw(d, img, S):
        for k in range(14):
            a = k / 14 * 2 * math.pi
            d.line((.5 * S + math.cos(a) * .1 * S, .5 * S + math.sin(a) * .1 * S, .5 * S + math.cos(a) * .48 * S, .5 * S + math.sin(a) * .48 * S),
                   fill=ck.a(_hue(k / 14)), width=1)
        d.rectangle((.44 * S, .38 * S, .56 * S, .62 * S), fill=ck.a(WHITE))
    return _icon(draw)


def reality_melt_icon():
    def draw(d, img, S):
        for k in range(6):
            r = .42 - k * .06
            d.ellipse(((.5 - r) * S, (.62 - r * .45) * S, (.5 + r) * S, (.62 + r * .45) * S), outline=ck.a(_hue(k / 6)), width=max(1, S // 20))
        for x in (.32, .5, .66):
            d.line((x * S, .2 * S, x * S, .45 * S), fill=ck.a(_hue(x)), width=max(1, S // 22))
    return _icon(draw)


def rift_icon():
    def draw(d, img, S):
        # A black sun, shards of black glass breaking out of it, their edges split into colours, on a white glow
        d.ellipse((.04 * S, .04 * S, .96 * S, .96 * S), fill=ck.a((236, 236, 244)))
        for k in range(12):
            a = k * math.pi / 6 + (.15 if k % 2 else -.1)
            half = .14
            r0, r1 = .17, .3 + (.14 if k % 3 == 0 else .05)
            _shard(d, S, [(.5 + math.cos(a - half) * r0, .5 + math.sin(a - half) * r0), (.5 + math.cos(a + half) * r0, .5 + math.sin(a + half) * r0),
                          (.5 + math.cos(a) * r1, .5 + math.sin(a) * r1)], .02)
        d.ellipse((.31 * S, .31 * S, .69 * S, .69 * S), fill=ck.a((4, 2, 8)))
    return _icon(draw)


def eyes_beyond_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .4 * S, VIOLET, .7)
        for (x, y, r) in ((.5, .5, .2), (.22, .26, .09), (.78, .28, .1), (.24, .76, .08), (.78, .74, .09)):
            d.ellipse(((x - r) * S, (y - r * .55) * S, (x + r) * S, (y + r * .55) * S), fill=ck.a(WHITE), outline=ck.a(INK))
            d.ellipse(((x - r * .45) * S, (y - r * .45) * S, (x + r * .45) * S, (y + r * .45) * S), fill=ck.a(IRIS))
            d.ellipse(((x - r * .18) * S, (y - r * .18) * S, (x + r * .18) * S, (y + r * .18) * S), fill=ck.a(NIGHT))
    return _icon(draw)


def colorless_world_icon():
    def draw(d, img, S):
        d.rectangle((0, 0, S, S), fill=ck.a((70, 70, 70)))
        for k in range(10):
            y = .08 + k * .09
            gv = 40 + (k * 37) % 180
            d.rectangle((.06 * S, y * S, .94 * S, (y + .045) * S), fill=ck.a((gv, gv, gv)))
        for k in range(3):
            y = .25 + k * .25
            d.line((.1 * S, y * S, .9 * S, y * S), fill=ck.a(_hue(k / 3)), width=1)
        d.ellipse((.42 * S, .4 * S, .58 * S, .6 * S), fill=ck.a(WHITE))
    return _icon(draw)


def pixel_cascade_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .3 * S, .35 * S, VIOLET, .8)
        for k in range(13):
            t = k / 12
            x = .1 + .8 * t
            y = .3 - .18 * math.sin(t * math.pi)
            _pix(d, S, x - .035, y - .035, .07, _hue(t))
        for k in range(6):
            x = .2 + k * .12
            for j in range(3 + k % 3):
                _pix(d, S, x, .42 + j * .1, .04, _hue(k / 6 + j * .05))
        d.line((.5 * S, .3 * S, .5 * S, .92 * S), fill=ck.a(WHITE), width=max(1, S // 22))
    return _icon(draw)


def transcendence_icon():
    def draw(d, img, S):
        for k in range(7):
            x = .2 + k * .1
            d.line((x * S, 0, x * S, S), fill=ck.a(_hue(k / 7, .5, 1)), width=max(1, S // 14))
        g.glow_spot(img, .5 * S, .5 * S, .3 * S, WHITE, 1)
        # A body afloat, arms open
        d.ellipse((.46 * S, .3 * S, .54 * S, .38 * S), fill=ck.a(WHITE))
        d.line((.5 * S, .38 * S, .5 * S, .6 * S), fill=ck.a(WHITE), width=max(1, S // 16))
        d.line((.34 * S, .4 * S, .66 * S, .4 * S), fill=ck.a(WHITE), width=max(1, S // 22))
        d.line((.5 * S, .6 * S, .42 * S, .76 * S), fill=ck.a(WHITE), width=max(1, S // 22))
        d.line((.5 * S, .6 * S, .58 * S, .76 * S), fill=ck.a(WHITE), width=max(1, S // 22))
    return _icon(draw)


ICONS = (("pixel_shards", pixel_shards_icon), ("light_corridor", light_corridor_icon), ("reality_melt", reality_melt_icon), ("rift", rift_icon),
         ("eyes_beyond", eyes_beyond_icon), ("colorless_world", colorless_world_icon), ("pixel_cascade", pixel_cascade_icon),
         ("transcendence", transcendence_icon))


def _cover(d, img, W, H):
    # A prismatic crack down the cover, an eye at its heart
    cx, cy = W / 2, H / 2
    pts = [(cx + 3 * math.sin(k * 1.7), 6 + k * (H - 12) / 10) for k in range(11)]
    for i in range(len(pts) - 1):
        d.line((pts[i], pts[i + 1]), fill=_hue(i / 10) + (255,), width=3)
        d.line((pts[i], pts[i + 1]), fill=(255, 255, 255, 255), width=1)
    d.ellipse((cx - 7, cy - 4, cx + 7, cy + 4), fill=WHITE + (255,), outline=INK + (255,))
    d.ellipse((cx - 3, cy - 3, cx + 3, cy + 3), fill=IRIS + (255,))
    d.ellipse((cx - 1, cy - 1, cx + 1, cy + 1), fill=NIGHT + (255,))


SHADER_POST = {
    "targets": ["swap"],
    "passes": [
        {"name": "arcanes_oublies:aberration", "intarget": "minecraft:main", "outtarget": "swap"},
        {"name": "blit", "intarget": "swap", "outtarget": "minecraft:main"},
    ],
}

SHADER_PROGRAM = {
    "blend": {"func": "add", "srcrgb": "one", "dstrgb": "zero"},
    "vertex": "sobel",
    "fragment": "arcanes_oublies:aberration",
    "attributes": ["Position"],
    "samplers": [{"name": "DiffuseSampler"}],
    "uniforms": [
        {"name": "ProjMat", "type": "matrix4x4", "count": 16, "values": [1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0]},
        {"name": "InSize", "type": "float", "count": 2, "values": [1.0, 1.0]},
        {"name": "OutSize", "type": "float", "count": 2, "values": [1.0, 1.0]},
        {"name": "Clock", "type": "float", "count": 1, "values": [0.0]},
        {"name": "Aberrate", "type": "float", "count": 1, "values": [0.0]},
        {"name": "Drain", "type": "float", "count": 1, "values": [0.0]},
        {"name": "Radiance", "type": "float", "count": 1, "values": [0.0]},
    ],
}

SHADER_FRAGMENT = """#version 150

// Aberration's effect on the screen (arcanes_oublies): the light split into its colours, slices of the picture
// slipping sideways now and then, the colour drained out of the world with thin streaks of colour left in it, and a
// white radiance. Written by tools/aberration_assets.py.

uniform sampler2D DiffuseSampler;

in vec2 texCoord;
in vec2 oneTexel;

uniform vec2 InSize;
uniform float Clock;
uniform float Aberrate;
uniform float Drain;
uniform float Radiance;

out vec4 fragColor;

float hash(float n) {
    return fract(sin(n) * 43758.5453);
}

void main() {
    vec2 uv = texCoord;
    float tick = floor(Clock * 12.0);
    float band = floor(uv.y * 48.0);
    float slip = (hash(band * 13.1 + tick * 7.7) - 0.5) * step(0.88, hash(band * 3.3 + tick)) * 0.05 * Aberrate;
    uv.x = clamp(uv.x + slip, 0.0, 1.0);
    vec2 fromCentre = uv - 0.5;
    vec2 split = fromCentre * 0.02 * Aberrate + vec2(0.003 * Aberrate, 0.0);
    float r = texture(DiffuseSampler, clamp(uv + split, 0.0, 1.0)).r;
    float g = texture(DiffuseSampler, uv).g;
    float b = texture(DiffuseSampler, clamp(uv - split, 0.0, 1.0)).b;
    vec3 c = vec3(r, g, b);
    float grey = dot(c, vec3(0.299, 0.587, 0.114));
    c = mix(c, vec3(grey), Drain);
    float streak = step(0.988, hash(floor(uv.y * 200.0) + tick * 0.37)) * Drain;
    vec3 rainbow = 0.5 + 0.5 * cos(6.2831 * (uv.x * 1.5 + Clock * 0.3 + vec3(0.0, 0.33, 0.67)));
    c = mix(c, rainbow, streak * 0.85);
    float glow = Radiance * (1.0 - smoothstep(0.0, 0.8, length(fromCentre)));
    c = mix(c, vec3(1.0), glow * 0.5);
    fragColor = vec4(c, 1.0);
}
"""


def _write_text(rel, text):
    path = os.path.join(g.ROOT, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(text)
    print("wrote", os.path.relpath(path))


def main():
    g.save(pixel_texture(), "textures/entity/aberration/pixel.png")
    g.save(eye_texture(), "textures/entity/aberration/eye.png")
    g.save(oil_texture(), "textures/entity/aberration/oil.png")
    g.save(static_texture(), "textures/entity/aberration/static.png")
    g.save(spectrum_texture(), "textures/entity/aberration/spectrum.png")
    g.save(void_texture(), "textures/entity/aberration/void.png")
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    hide = [(8, 8, 14), (18, 16, 28), (32, 28, 50), (54, 48, 84)]
    tex = ck.codex_texture(hide, (230, 230, 245), (120, 120, 150), IRIS, _cover, 5403)
    ck.write_book("aberration_codex", ck.codex_icon((8, 8, 14), (26, 24, 42), (60, 56, 96), (230, 230, 245), (120, 120, 150), IRIS), tex)
    ck.write_ring("aberration", ck.ring((10, 10, 16), (230, 230, 245), WHITE, (120, 120, 150), (255, 106, 213), IRIS_LIGHT))
    g.write_json("shaders/post/aberration.json", SHADER_POST)
    g.write_json("shaders/program/aberration.json", SHADER_PROGRAM)
    _write_text("shaders/program/aberration.fsh", SHADER_FRAGMENT)


if __name__ == "__main__":
    main()
