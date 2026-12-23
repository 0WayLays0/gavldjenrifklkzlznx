#!/usr/bin/env python3
"""Teleportation: its spells' icons, its codex, ring and sounds. Original drawings and sounds (INSPIRED by the pictures the school was asked with: a figure cut in two
by a bolt, torn gates, a gate that throws people out, an arm that comes out of one). The gates themselves are drawn by shaders/core/teleport_rift.fsh.
"""
import json
import math
import os

import numpy as np
from PIL import Image, ImageDraw

import codex_kit as ck
import gen_assets as g
from nightmare_assets import RATE, _at, _backwards, _band, _done, _hall, _low, _noise, _poly, _swell, _swish, _t, _thump, _tone, write_ogg

NIGHT, PALE, VIOLET, ROSE, BLUE = (20, 16, 40, 255), (238, 230, 255, 255), (164, 92, 255, 255), (255, 138, 230, 255), (98, 160, 255, 255)
LIGHT, DARK = (134, 110, 214), (52, 34, 108)


def _bolt(d, S, x, half, w, fill):
    """The poster's bolt: two long points that miss each other at the middle."""
    for s in (-1, 1):
        d.polygon([((x + s * .19) * S, (.5 - s * half) * S), ((x - s * .035 + s * w) * S, (.5 + s * .06) * S), ((x + s * .03 - s * w) * S, (.5 - s * .04) * S)], fill=fill)


def _figure(d, S, cx, k, fill):
    for x0, y0, x1, y1, r in ((-.095, -.36, .095, -.17, .1), (-.12, -.14, .12, .14, .05), (-.115, .05, -.01, .40, .05), (.01, .05, .115, .40, .05), (-.215, -.13, -.13, .16, .04), (.13, -.13, .215, .16, .04)):
        d.rounded_rectangle(((cx + x0 * k) * S, (.5 + y0 * k) * S, (cx + x1 * k) * S, (.5 + y1 * k) * S), radius=r * k * S, fill=fill)


def _half(img, S, cx, k, side, fill, lean=.31):
    """A figure of which one side of the bolt is left."""
    m = Image.new("L", (S, S), 0)
    _figure(ImageDraw.Draw(m), S, cx, k, 255)
    ys, xs = np.mgrid[0:S, 0:S] / S
    a = np.asarray(m) * ((((xs - cx) + (ys - .5) * lean) * side) > .012)
    img.paste(Image.new("RGBA", (S, S), fill), (0, 0), Image.fromarray(a.astype(np.uint8)))


def _gate(d, img, S, cx, cy, rx, ry, seed=1, torn=.16, core=NIGHT):
    rng = np.random.default_rng(seed)
    ph = rng.random(6) * 7
    rim = lambda k: [(cx + math.cos(t) * rx * k * (1 + torn * (math.sin(3 * t + ph[0]) * .5 + math.sin(7 * t + ph[1]) * .35 + math.sin(13 * t + ph[2]) * .25)),
                      cy + math.sin(t) * ry * k * (1 + torn * (math.sin(3 * t + ph[0]) * .5 + math.sin(7 * t + ph[1]) * .35 + math.sin(13 * t + ph[2]) * .25))) for t in np.linspace(0, math.tau, 90)]
    g.glow_spot(img, cx * S, cy * S, max(rx, ry) * 1.55 * S, VIOLET[:3], .9)
    for k, c in ((1.22, BLUE), (1.13, ROSE), (1.04, PALE), (.90, core)):
        d.polygon([(x * S, y * S) for x, y in rim(k)], fill=c)
    for _ in range(5):
        a, r = rng.random() * math.tau, rng.random() * .6
        x, y = cx + math.cos(a) * rx * r, cy + math.sin(a) * ry * r
        d.ellipse(((x - .012) * S, (y - .012) * S, (x + .012) * S, (y + .012) * S), fill=PALE)


def step_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .55 * S, VIOLET[:3], .8)
        _half(img, S, .34, .92, -1, NIGHT)
        _half(img, S, .66, .92, 1, PALE)
        d = ImageDraw.Draw(img)
        _bolt(d, S, .44, .46, .035, PALE)
        _bolt(d, S, .56, .46, .035, NIGHT)
    return ck.icon(draw, LIGHT, DARK)


def rifts_icon():
    def draw(d, img, S):
        _gate(d, img, S, .29, .52, .17, .33, 3)
        _gate(d, img, S, .72, .48, .17, .33, 8)
    return ck.icon(draw, LIGHT, DARK)


def out_icon():
    def draw(d, img, S):
        _gate(d, img, S, .22, .5, .13, .34, 5, .05)
        for y0, y1, w, c in ((.40, .12, .05, PALE), (.46, .34, .035, NIGHT), (.52, .52, .06, PALE), (.57, .72, .035, NIGHT), (.62, .90, .05, PALE)):
            _poly(d, S, [(.36, y0), (.97, y1 - w), (.93, y1 + w)], c, NIGHT, .008)
        small = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        _figure(ImageDraw.Draw(small), S, .5, .5, NIGHT)
        img.alpha_composite(small.rotate(68, center=(.5 * S, .5 * S)), (int(.20 * S), 0))
    return ck.icon(draw, LIGHT, DARK)


def hand_icon():
    def draw(d, img, S):
        _gate(d, img, S, .80, .5, .13, .36, 6, .10)
        arm = [(.82, .40), (.50, .43), (.40, .36), (.35, .39), (.42, .46), (.20, .40), (.17, .45), (.38, .51), (.13, .50), (.12, .55), (.38, .57), (.17, .62), (.19, .67), (.44, .62), (.82, .62)]
        _poly(d, S, arm, PALE, NIGHT, .03)
    return ck.icon(draw, LIGHT, DARK)


def exchange_icon():
    def draw(d, img, S):
        _half(img, S, .5, 1.05, -1, NIGHT)
        _half(img, S, .5, 1.05, 1, PALE)
        d = ImageDraw.Draw(img)
        _bolt(d, S, .5, .47, .03, ROSE)
        for a0, c in ((200, BLUE), (20, ROSE)):
            d.arc((.05 * S, .05 * S, .95 * S, .95 * S), a0, a0 + 105, fill=c, width=int(.055 * S))
            t = math.radians(a0 + 112)
            x, y = .5 + .425 * math.cos(t), .5 + .425 * math.sin(t)
            u = (-math.sin(t), math.cos(t))
            d.polygon([((x + u[0] * .10) * S, (y + u[1] * .10) * S), ((x - u[1] * .09 - u[0] * .04) * S, (y + u[0] * .09 - u[1] * .04) * S), ((x + u[1] * .09 - u[0] * .04) * S, (y - u[0] * .09 - u[1] * .04) * S)], fill=c)
    return ck.icon(draw, LIGHT, DARK)


def drop_icon():
    def draw(d, img, S):
        _gate(d, img, S, .5, .14, .33, .085, 4, .06)
        _gate(d, img, S, .5, .86, .33, .085, 7, .06)
        small = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        _figure(ImageDraw.Draw(small), S, .5, .62, PALE)
        img.alpha_composite(small.rotate(196, center=(.5 * S, .5 * S)))
        for x in (.24, .76, .15, .85):
            d.line((x * S, .30 * S, x * S, .66 * S), fill=PALE, width=int(.025 * S))
    return ck.icon(draw, LIGHT, DARK)


def mark_icon():
    def draw(d, img, S):
        _gate(d, img, S, .5, .84, .38, .10, 2, .04)
        _half(img, S, .5, .95, -1, PALE)
        m = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        _half(m, S, .5, .95, 1, (164, 92, 255, 110))
        img.alpha_composite(m)
        _bolt(ImageDraw.Draw(img), S, .5, .42, .03, ROSE)
    return ck.icon(draw, LIGHT, DARK)


ICONS = [("severed_step", step_icon), ("twin_rifts", rifts_icon), ("cast_out", out_icon), ("reaching_hand", hand_icon), ("exchange", exchange_icon), ("endless_drop", drop_icon), ("point_of_return", mark_icon)]


# ---------------------------------------------------------------- sounds

def _crack(sec, at, seed, long=.05):
    """The air split."""
    t = _t(sec)
    s = np.clip(t - at, 0, None)
    return (_band(_noise(sec, seed), 900, 9000) * np.exp(-s / .010) * 1.4 + _band(_noise(sec, seed + 1), 250, 2600) * np.exp(-s / long) * .8) * (t >= at)


def _slide(sec, at, f0, f1, long, seed=0):
    t = _t(sec)
    s = np.clip((t - at) / long, 0, 1)
    f = f0 * (f1 / f0) ** s
    return (_tone(sec, f, seed) + .4 * _tone(sec, f * 1.504, seed + 1) + .2 * _tone(sec, f * 2.01, seed + 2)) * np.sin(np.pi * s) ** .7 * (t >= at) * (t <= at + long)


def sound_step():
    """.9 s: drawn in to nothing, a crack, and a half of oneself landing."""
    sec = .9
    x = _at(sec, 0, _backwards(_band(_noise(.13, 10201), 500, 5000) * np.exp(-_t(.13) / .04))) * .8 + _crack(sec, .13, 10202) + _slide(sec, .12, 1900, 240, .22) * .5 + _thump(sec, .20, 150, 52, .10) * 1.1
    return _done(_hall(x, .7, 10203, .2, 6500), .9)


def sound_open():
    """2.2 s: cloth that is not cloth torn slowly, then a held glow."""
    sec = 2.2
    t = _t(sec)
    rng = np.random.default_rng(10210)
    x = sum(_crack(sec, a, 10211 + i, .03) * (.3 + .5 * rng.random()) for i, a in enumerate(np.sort(rng.random(16)) ** 1.2 * .6))
    x += _tone(sec, 34 + 60 * np.clip(t / .7, 0, 1), 0) * _swell(sec, .5, 1.3) * 1.1 + sum(_tone(sec, f, i, .006, 3 + i) for i, f in enumerate((220, 329.6, 415.3, 622.3))) * _swell(sec, .8, 1.1) * .13
    x += _band(_noise(sec, 10240), 300, 3200) * _swell(sec, .5, 1.4) * .5
    return _done(_hall(x, 1.4, 10241, .3, 5200), .9)


def sound_pass():
    """.8 s: gone in here, out there."""
    sec = .8
    x = _slide(sec, 0, 260, 1500, .17) * .6 + _slide(sec, .17, 1500, 200, .26, 3) * .6 + _swish(sec, .15, .07, 400, 4200, 10250) * .9 + _thump(sec, .17, 120, 46, .12)
    return _done(_hall(x, .8, 10251, .25, 5200), .85)


def sound_gale():
    """2.9 s: a door opened on a storm."""
    sec = 2.9
    t = _t(sec)
    gust = .75 + .25 * np.sin(2 * np.pi * 2.3 * t + np.sin(2 * np.pi * .8 * t) * 2)
    x = _band(_noise(sec, 10260), 110, 900) * _swell(sec, .10, 1.4) * gust * 1.9 + _band(_noise(sec, 10261), 900, 4800) * _swell(sec, .06, 1.7) * gust * .7 + _thump(sec, .02, 130, 34, .4) * 1.8
    x += _band(_noise(sec, 10262), 560, 700) * _swell(sec, .3, 1.5) * np.sin(2 * np.pi * .9 * t) ** 2 * 1.2
    return _done(_hall(np.tanh(x), 1.2, 10263, .22, 4200), .95)


def sound_hand():
    """1 s: a small gate, and something that comes out of it to take hold."""
    sec = 1.0
    x = _crack(sec, .02, 10270, .03) * .6 + _slide(sec, .02, 180, 520, .40) * .45 + _swish(sec, .34, .08, 200, 2200, 10271) + _thump(sec, .45, 170, 60, .09) * 1.4 + _crack(sec, .45, 10272, .02) * .5
    return _done(_hall(x, .7, 10273, .2, 4600), .88)


def sound_exchange():
    """1.1 s: two notes that cross."""
    sec = 1.1
    x = _slide(sec, .02, 330, 990, .36) * .55 + _slide(sec, .02, 990, 330, .36, 4) * .55 + _crack(sec, .20, 10280) * .9 + _thump(sec, .22, 140, 50, .14)
    return _done(_hall(x, .9, 10281, .26, 6000), .88)


def sound_drop():
    """1.3 s: thrown out of the sky: a whistle that falls, and the air."""
    sec = 1.3
    t = _t(sec)
    x = _tone(sec, 1250 * np.exp(-t * 1.35), 0, .010, 7) * _swell(sec, .08, .6) * .4 + _band(_noise(sec, 10290), 260, 2400) * np.clip(t / .9, 0, 1) ** 1.6 * np.clip((sec - t) / .15, 0, 1) * 1.1
    return _done(_hall(x, .8, 10291, .2, 4800), .82)


def sound_mark():
    """1.6 s: a glass note set down, that waits."""
    sec = 1.6
    t = _t(sec)
    x = sum(np.sin(2 * np.pi * f * t) * np.exp(-t / d) * a for f, d, a in ((440, .7, .6), (659.3, .55, .5), (1108.7, .35, .3), (1760, .2, .18))) + _crack(sec, 0, 10300, .02) * .4 + _low(_noise(sec, 10301), 200) * _swell(sec, .2, 1.0) * .5
    return _done(_hall(x, 1.3, 10302, .3, 7000), .85)


SOUNDS = {"step": sound_step, "open": sound_open, "pass": sound_pass, "gale": sound_gale, "hand": sound_hand, "exchange": sound_exchange, "drop": sound_drop, "mark": sound_mark}


def main():
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    ck.write_book("rift_codex", None, None)
    ck.write_ring("teleport", ck.ring((22, 16, 44), (128, 110, 176), (222, 212, 250), (72, 56, 112), (150, 70, 230), (255, 190, 246)))
    with open(os.path.join(g.ROOT, "sounds.json"), encoding="utf-8") as f:
        events = json.load(f)
    for name, fn in SOUNDS.items():
        write_ogg(fn(), f"sounds/teleport/{name}.ogg")
        events["teleport." + name] = {"subtitle": f"subtitles.arcanes_oublies.teleport.{name}", "sounds": [{"name": f"arcanes_oublies:teleport/{name}"}]}
    g.write_json("sounds.json", events)


if __name__ == "__main__":
    main()
