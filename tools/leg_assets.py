#!/usr/bin/env python3
"""The Galvanic Leg's art and sounds (Arcane Steampunk): chased silver, black lacquer inlaid with silver, glass the blue-green of a storm, its icon, its sounds
(a spring let go, a landing, a kick, a step of lightning). Called by gen_assets.py after steam_assets.py. Original art, INSPIRED by the picture the user gave
(silver, black, blue-green glass); nothing is copied from it. As for all of the school's metals, a texture's alpha is its relief: under a half, enamel.
"""
import json
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import codex_kit as ck
import gen_assets as g
from alphard_assets import _tile_noise
from umbra_assets import RATE, _band, _done, _hall, _high, _low, _noise, _t, write_ogg

DIR = "textures/entity/leg/"


def _save(rgb, a, name):
    img = Image.fromarray(np.dstack([np.clip(rgb, 0, 255), np.clip(a, 0, 255)]).astype(np.uint8), "RGBA")
    g.save(img, DIR + name + ".png")
    g.write_json(DIR + name + ".png.mcmeta", {"texture": {"blur": True}})


def _scroll(d, S, x, y, r, turn, way, w):
    """A leaf that curls in on itself, a smaller one off its back."""
    pts = [(x + math.cos(turn + way * t * 5.2) * r * (1 - t) ** .8 * S, y + math.sin(turn + way * t * 5.2) * r * (1 - t) ** .8 * S) for t in np.linspace(0, .93, 40)]
    for i in range(len(pts) - 1):
        k = w * S * (1 - .75 * i / len(pts))
        d.line((*pts[i], *pts[i + 1]), fill=255, width=max(1, int(k)))
        d.ellipse((pts[i][0] - k / 2, pts[i][1] - k / 2, pts[i][0] + k / 2, pts[i][1] + k / 2), fill=255)
    d.ellipse((pts[-1][0] - w * S * .55, pts[-1][1] - w * S * .55, pts[-1][0] + w * S * .55, pts[-1][1] + w * S * .55), fill=255)


def silver(size=256):
    """Scrolls that chase one another, standing out of a ground gone black: the whole of it repeats."""
    k = 2
    S = size * k
    big = Image.new("L", (S * 3, S * 3), 0)
    d = ImageDraw.Draw(big)
    for ox in range(3):
        for oy in range(3):
            for i, (x, y, r, t, w) in enumerate(((.25, .25, .23, .4, 1), (.75, .25, .23, 2.7, -1), (.25, .75, .23, -2.7, -1), (.75, .75, .23, -.4, 1), (.5, .5, .12, 1.6, 1), (0, .5, .12, 1.6, -1), (.5, 0, .12, -1.6, -1), (0, 0, .12, -1.6, 1))):
                _scroll(d, S, (ox + x) * S, (oy + y) * S, r, t, w, .052 if r > .2 else .036)
    m = big.crop((S, S, 2 * S, 2 * S))
    ring = np.asarray(big.filter(ImageFilter.GaussianBlur(5 * k)).crop((S, S, 2 * S, 2 * S)).resize((size, size), Image.LANCZOS), float) / 255
    h = np.asarray(m.resize((size, size), Image.LANCZOS), float) / 255
    round_ = np.asarray(big.filter(ImageFilter.GaussianBlur(2.2 * k)).crop((S, S, 2 * S, 2 * S)).resize((size, size), Image.LANCZOS), float) / 255
    h = np.clip(h * .35 + round_ * .75, 0, 1)
    grain = _tile_noise(size, 24, 8900, 3)
    rgb = np.array([132, 140, 156.]) + (np.array([232, 238, 248.]) - np.array([132, 140, 156.])) * (h ** .7)[..., None] * (.92 + .14 * grain[..., None])
    rgb *= (1 - .50 * np.clip(ring - h, 0, 1))[..., None]
    _save(rgb, 255 * (.74 + .24 * h), "silver")


def lacquer(size=256):
    """Black with the blue of night in it, hairlines of silver let into it, a panel."""
    ys, xs = np.mgrid[0:size, 0:size] / size
    n = _tile_noise(size, 5, 8910, 4)
    rgb = np.array([15, 18, 30.]) + np.array([20, 25, 42.]) * n[..., None]
    a = np.full((size, size), .16)
    u = (xs * 4) % 1
    line = np.maximum(np.exp(-((u - .06) / .016) ** 2), np.exp(-((u - .94) / .016) ** 2))
    edge = np.minimum(ys, 1 - ys)
    line = np.maximum(line * (edge > .07), np.exp(-((edge - .07) / .010) ** 2))
    v = np.exp(-(np.abs(np.abs(u - .5) * .30 - (ys - .34)) / .010) ** 2) * (np.abs(u - .5) < .44)
    line = np.clip(np.maximum(line, v * .9), 0, 1)
    rgb = rgb * (1 - line[..., None]) + np.array([196, 206, 220.]) * line[..., None]
    _save(rgb, 255 * (a + (.86 - a) * line), "lacquer")


def glass(size=128):
    """Storm glass: deep blue-green, paler veins that never quite join, a light in its depth."""
    n, m = _tile_noise(size, 4, 8920, 4), _tile_noise(size, 7, 8921, 3)
    vein = np.exp(-((n - .5) / .035) ** 2) * .9 + np.exp(-((m - .5) / .025) ** 2) * .5
    rgb = np.array([14, 96, 122.]) + np.array([40, 110, 118.]) * n[..., None] + np.array([150, 130, 120.]) * np.clip(vein, 0, 1)[..., None]
    _save(rgb, np.full((size, size), 40.), "glass")


def shell(size=128):
    """The clear glass round it all: almost nothing but its edges and the windows it mirrors."""
    ys, xs = np.mgrid[0:size, 0:size] / size
    n = _tile_noise(size, 5, 8930, 3)
    shine = np.exp(-((((xs * 2) % 1) - .30 - .05 * np.sin(ys * 5)) / .05) ** 2) + .5 * np.exp(-((((xs * 2) % 1) - .47) / .02) ** 2)
    a = 70 + 26 * n + 135 * np.clip(shine, 0, 1)
    rgb = np.array([92, 206, 222.]) + np.array([150, 48, 33.]) * np.clip(shine, 0, 1)[..., None]
    _save(rgb, a, "shell")


# ---------------------------------------------------------------- icon

def icon():
    SIL, DIM, NIGHT, TEAL, PALE, LAC = (206, 214, 228, 255), (118, 126, 146, 255), (10, 9, 18, 255), (52, 178, 196, 255), (206, 252, 255, 255), (34, 38, 60, 255)

    def draw(d, img, S):
        g.glow_spot(img, .45 * S, .55 * S, .5 * S, (60, 190, 210), .8)

        def poly(pts, fill, w=.03):
            pts = [(x * S, y * S) for x, y in pts]
            d.line(pts + pts[:2], fill=NIGHT, width=int(w * 2 * S), joint="curve")
            d.polygon(pts, fill=fill)
        # A leg that kicks: thigh, knee, shin of glass, a clawed foot
        poly([(.08, .16), (.30, .06), (.50, .30), (.34, .46)], LAC)
        poly([(.36, .28), (.52, .22), (.60, .34), (.40, .50), (.30, .42)], SIL)
        poly([(.36, .46), (.54, .40), (.56, .66), (.44, .70)], TEAL)
        d.line([(.44 * S, .46 * S), (.49 * S, .66 * S)], fill=PALE, width=int(.05 * S))
        d.ellipse((.37 * S, .28 * S, .55 * S, .46 * S), fill=NIGHT)
        d.ellipse((.40 * S, .31 * S, .52 * S, .43 * S), fill=PALE)
        poly([(.41, .66), (.59, .62), (.60, .74), (.44, .78)], SIL)
        poly([(.46, .76), (.60, .72), (.78, .82), (.95, .80), (.84, .92), (.60, .90)], DIM)
        poly([(.44, .76), (.36, .94), (.50, .84)], SIL, .02)
        for pts in (((.72, .10), (.62, .24), (.72, .26), (.60, .46)), ((.90, .34), (.78, .46), (.88, .50), (.74, .66))):
            d.line([(x * S, y * S) for x, y in pts], fill=(60, 200, 220, 255), width=int(.075 * S), joint="curve")
            d.line([(x * S, y * S) for x, y in pts], fill=(240, 255, 255, 255), width=int(.032 * S), joint="curve")
    return ck.icon(draw, (28, 58, 78), (8, 12, 24))


# ---------------------------------------------------------------- sounds

def _ping(sec, at, f, long, seed):
    rng = np.random.default_rng(seed)
    t = _t(sec)
    s = np.clip(t - at, 0, None)
    return sum(np.sin(2 * np.pi * f * r * s + rng.random() * 6) * np.exp(-s / (long / (1 + .5 * i))) / (1 + i) for i, r in enumerate((1, 2.76, 5.4, 8.9)) if f * r < 15000) * (t >= at)


def _thump(sec, at, f0, f1, fall):
    t = _t(sec)
    s = np.clip(t - at, 0, None)
    return np.sin(2 * np.pi * np.cumsum(f1 + (f0 - f1) * np.exp(-s / .03)) / RATE) * np.exp(-s / fall) * (t >= at)


def _crackle(sec, at, over, n, seed):
    rng = np.random.default_rng(seed)
    t = _t(sec)
    x = np.zeros_like(t)
    for _ in range(n):
        a = at + over * rng.random() ** 1.6
        x += np.exp(-np.clip(t - a, 0, None) / (.0015 + .004 * rng.random())) * (t >= a) * (.2 + .8 * rng.random())
    return _high(x * _noise(sec, seed + 1), 1400)


def sound_spring():
    """.8 s: a coil let go: a hiss of steam, a note that wobbles as it settles."""
    sec = .8
    t = _t(sec)
    f = 210 + 330 * np.exp(-t / .10) + 34 * np.sin(2 * np.pi * 21 * t) * np.exp(-t / .22)
    x = np.sin(2 * np.pi * np.cumsum(f) / RATE) * np.exp(-t / .19) * .9 + _thump(sec, .005, 170, 60, .07) * 1.3 + _high(_noise(sec, 8951), 2600) * np.exp(-t / .09) * .30 + _ping(sec, .01, 980, .14, 8952) * .28
    return _done(_hall(x, .4, 8953, .13, 6500), .85)


def sound_land():
    """.9 s: a claw of silver driven into the ground, sparks round it."""
    sec = .9
    x = _thump(sec, .004, 150, 40, .16) * 2 + _ping(sec, .004, 410, .20, 8960) * .7 + _band(_noise(sec, 8961), 120, 1500) * np.exp(-_t(sec) / .05) * 1.1 + _crackle(sec, .02, .5, 34, 8962) * .7
    return _done(_hall(np.tanh(x), .6, 8963, .18, 5000), .92)


def sound_kick():
    """.8 s: air cut all the way round, a hard blow, a snap of lightning."""
    sec = .8
    t = _t(sec)
    x = _band(_noise(sec, 8970), 350, 5200) * np.exp(-((t - .12) / .07) ** 2) * 1.2 + _thump(sec, .15, 210, 52, .10) * 1.9 + _ping(sec, .15, 620, .13, 8971) * .5 + _crackle(sec, .15, .25, 40, 8972) * 1.1
    return _done(_hall(np.tanh(x), .5, 8973, .15, 6500), .92)


def sound_dash():
    """1 s: a step of lightning: the crack, close by, and its tail going off."""
    sec = 1.0
    t = _t(sec)
    x = _high(_noise(sec, 8980), 700) * np.exp(-t / .012) * 2.6 + _band(_noise(sec, 8981), 180, 5200) * np.exp(-t / .07) * 1.5 + _thump(sec, .002, 190, 44, .13) * 1.5 + _crackle(sec, .02, .7, 90, 8982) * 1.5
    x += np.sin(2 * np.pi * np.cumsum(2400 * np.exp(-t * 6) + 120) / RATE) * np.exp(-t / .10) * .3
    return _done(_hall(np.tanh(x * .9), .8, 8983, .2, 5600), .95)


SOUNDS = {"spring": sound_spring, "land": sound_land, "kick": sound_kick, "dash": sound_dash}


def main():
    silver()
    lacquer()
    glass()
    shell()
    g.save(icon(), "textures/gui/spell_icons/galvanic_leg.png")
    with open(os.path.join(g.ROOT, "sounds.json"), encoding="utf-8") as f:
        events = json.load(f)
    for name, fn in SOUNDS.items():
        write_ogg(fn(), f"sounds/leg/{name}.ogg")
        events["leg." + name] = {"subtitle": f"subtitles.arcanes_oublies.leg.{name}", "sounds": [{"name": f"arcanes_oublies:leg/{name}"}]}
    g.write_json("sounds.json", events)


if __name__ == "__main__":
    main()
