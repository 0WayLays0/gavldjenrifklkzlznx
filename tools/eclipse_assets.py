#!/usr/bin/env python3
"""The Eclipse Frame's art and sounds: the plate its armour is cut from (tinted crimson, black steel, silver or black glass in game; its
relief in its alpha, as shaders/core/steam_metal reads it), the weave under it, the light in its seams, its spell icon, and its
sounds, made here from noise and sines. Called by gen_assets.py (run that one, or this file alone; needs ffmpeg with
libvorbis for the sounds). ORIGINAL design: a black sun ringed with light on the breast, a crescent for a visor, a broken
ring of blades behind the shoulders.
"""
import json
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import codex_kit as ck
import gen_assets as g
from alphard_assets import _tile_noise, _ramp
from steam_assets import CLANK, NEUTRAL, _hiss, _ring_of, _save, _thump, _tick, _ticks
from umbra_assets import RATE, _band, _done, _hall, _noise, _t, write_ogg

DIR = "textures/entity/eclipse/"


def plate(size=256, seed=7700):
    """One plate over the whole picture: clean metal, broad soft shades, the finest grain, its edge worn bright."""
    fine = np.asarray(Image.fromarray((_tile_noise(256, 40, seed, 3) * 255).astype(np.uint8)), float) / 255
    broad = _tile_noise(size, 3, seed + 1, 5)
    ys, xs = np.mgrid[0:size, 0:size] / (size - 1)
    edge = np.minimum(np.minimum(xs, 1 - xs), np.minimum(ys, 1 - ys))
    worn = np.exp(-edge / .022) * (.7 + .3 * fine)
    t = np.clip(.52 + .14 * (broad - .4) + .035 * (fine - .5) + .40 * worn, 0, 1)
    h = np.clip(.86 + .008 * (fine - .5), .60, 1)
    return _save(_ramp(t, NEUTRAL), h)


def weave(size=128):
    """What is under the plates: a black hide in fine ribs, one under the other."""
    ys = np.arange(size, dtype=float)[:, None].repeat(size, 1)
    k = .5 + .5 * np.sin(ys * 2 * np.pi * 22 / size)
    rgb = np.dstack([13 + 15 * k, 14 + 16 * k, 18 + 20 * k])
    return _save(rgb, .60 + .05 * k)


def light(size=64):
    """The light in its seams: white, cold blue at its sides."""
    xs = np.abs(np.linspace(-1, 1, size))[None, :].repeat(size, 0)
    k = np.clip(1.25 - xs, 0, 1)[..., None]
    rgb = np.array([120, 205, 255]) * (1 - k) + np.array([236, 250, 255]) * k
    return _save(rgb, np.full((size, size), .30))


def icon():
    def draw(d, img, S):
        c = .5 * S
        for k in range(12):
            a = k * math.pi / 6 + .26
            r = (.47 if k % 2 else .41) * S
            d.polygon([(c + math.cos(a - .10) * .30 * S, c + math.sin(a - .10) * .30 * S), (c + math.cos(a) * r, c + math.sin(a) * r),
                       (c + math.cos(a + .10) * .30 * S, c + math.sin(a + .10) * .30 * S)], fill=(196, 208, 222, 255))
        d.ellipse((.17 * S, .17 * S, .83 * S, .83 * S), fill=(110, 205, 255, 255))
        d.ellipse((.20 * S, .20 * S, .80 * S, .80 * S), fill=(240, 252, 255, 255))
        d.ellipse((.25 * S, .25 * S, .75 * S, .75 * S), fill=(14, 16, 22, 255))
        # The crescent of its visor
        d.pieslice((.30 * S, .30 * S, .70 * S, .72 * S), 20, 160, fill=(226, 246, 255, 255))
        d.ellipse((.28 * S, .16 * S, .72 * S, .61 * S), fill=(14, 16, 22, 255))
    return ck.icon(draw, (58, 70, 88), (16, 20, 30))


def _hum(sec, f0, f1, curve=1.0):
    t = _t(sec)
    f = f0 + (f1 - f0) * (t / sec) ** curve
    ph = 2 * np.pi * np.cumsum(f) / RATE
    return np.sin(ph) + .5 * np.sin(2 * ph + .4) + .25 * np.sin(3.01 * ph)


def sound_wake():
    """4.4 s, as long as it takes to put it on: a deep hum that wakes and climbs, a shimmer over it."""
    sec = 4.4
    t = _t(sec) / sec
    x = _hum(sec, 46, 118, 1.6) * (.15 + .85 * t) * .5 + _hum(sec, 184, 940, 2.4) * t ** 2 * .22
    x += _band(_noise(sec, 7710), 2500, 9000) * t ** 3 * .22
    x *= np.clip(t / .05, 0, 1) * np.clip((1 - t) / .03, 0, 1)
    return _done(_hall(np.tanh(x * 1.2), .8, 7711, .15, 5000), .75)


def sound_lock():
    """.5 s: a small motor, and a plate that locks."""
    sec = .5
    t = _t(sec)
    x = _hum(sec, 420, 900) * (t < .13) * .16 + _ticks(sec, np.linspace(.0, .11, 7), 7720, ring=3300) * .5
    x += _tick(sec, .14, 7721, 400, 6000, .014, 1.7) + _ring_of(sec, .14, [(f * 1.5, k) for f, k in CLANK], .10) * .45 + _thump(sec, .14, 170, 70, .02, .06)
    return _done(_hall(np.tanh(x), .4, 7722, .12, 6000), .8)


def sound_seal():
    """.9 s: the helmet shuts: two clacks, a breath of air."""
    sec = .9
    x = _tick(sec, .05, 7730, 400, 5200, .014, 1.5) + _tick(sec, .20, 7731, 300, 4200, .02, 1.8) + _thump(sec, .20, 140, 52, .03, .10)
    x += _ring_of(sec, .20, CLANK, .16) * .4 + _hiss(sec, .26, .18, 7732) * .5
    return _done(_hall(np.tanh(x), .5, 7733, .14, 5200), .85)


def sound_online():
    """2.2 s: it is whole: a blow of light, a wide clear chord that fades."""
    sec = 2.2
    t = _t(sec)
    x = _thump(sec, .02, 150, 34, .06, .35) * 1.5 + _band(_noise(sec, 7740), 300, 6000) * np.exp(-t / .16) * .8
    for f, k in ((196, .5), (293.7, .4), (440, .35), (659.3, .25), (987.8, .15)):
        x += np.sin(2 * np.pi * f * t + .6 * np.sin(2 * np.pi * 5 * t)) * np.exp(-t / .75) * k * np.clip(t / .03, 0, 1)
    return _done(_hall(np.tanh(x), 1.6, 7741, .26, 6000), .9)


def sound_visor():
    """.45 s: the visor slides."""
    sec = .45
    t = _t(sec)
    x = _hum(sec, 500, 1100) * (t < .22) * .2 + _band(_noise(sec, 7750), 1800, 8000) * (t < .22) * .14 + _tick(sec, .23, 7751, 600, 6500, .01, 1.6)
    return _done(_hall(np.tanh(x), .3, 7752, .1, 6000), .7)


def sound_step():
    """.35 s: a step: a joint that turns, a sole of metal."""
    sec = .35
    t = _t(sec)
    x = _hum(sec, 260, 380) * np.exp(-((t - .06) / .04) ** 2) * .22 + _tick(sec, .10, 7760, 200, 2600, .016, 1) + _thump(sec, .10, 110, 55, .02, .05)
    return _done(np.tanh(x), .6)


def sound_doff():
    """1.5 s: it lets go: the hum falls, plates come away one after another."""
    sec = 1.5
    t = _t(sec)
    x = _hum(sec, 210, 52, .6) * np.exp(-t / .7) * .4 + _hiss(sec, .02, .2, 7770) * .4
    for i, at in enumerate((.10, .22, .33, .43, .56, .72, .9)):
        x += _tick(sec, at, 7771 + i, 400, 5000, .012, 1.1) + _ring_of(sec, at, [(f * (1.4 - .08 * i), k) for f, k in CLANK], .09) * .3
    return _done(_hall(np.tanh(x), .8, 7780, .16, 5000), .8)


def sound_thrust():
    """2 s, without a seam: the thrusters, a low roar and the hum under it."""
    sec = 2.0
    n = int(sec * RATE)
    f = np.fft.rfftfreq(n, 1 / RATE)
    rng = np.random.default_rng(7790)
    # Noise made in the frequencies themselves comes round on itself exactly
    shape = np.exp(-((np.log(f + 1) - np.log(260)) / .9) ** 2) + .16 * np.exp(-((np.log(f + 1) - np.log(2600)) / .6) ** 2)
    roar = np.fft.irfft(shape * np.exp(2j * np.pi * rng.random(len(f))), n)
    t = np.arange(n) / RATE
    hum = np.sin(2 * np.pi * 58 * t) + .5 * np.sin(2 * np.pi * 116 * t + .5) + .3 * np.sin(2 * np.pi * 174 * t)
    x = roar / np.abs(roar).max() * .75 + hum * .16 * (1 + .2 * np.sin(2 * np.pi * 3 * t))
    return x / np.abs(x).max() * .8


def sound_takeoff():
    """1.4 s: a blow of air, the thrusters that open and settle."""
    sec = 1.4
    t = _t(sec)
    x = _thump(sec, .02, 130, 38, .06, .25) * 1.2 + _band(_noise(sec, 7800), 180, 4200) * np.clip(t / .06, 0, 1) * np.exp(-t / .42) * 1.1 + _hum(sec, 70, 190, .5) * np.exp(-t / .5) * .3
    return _done(_hall(np.tanh(x), .8, 7801, .16, 4800), .9)


def sound_boost():
    """1.5 s: a crack, and it is gone."""
    sec = 1.5
    t = _t(sec)
    x = _thump(sec, .01, 220, 30, .05, .30) * 1.5 + _band(_noise(sec, 7810), 250, 7000) * np.exp(-t / .30) * 1.1 + _hum(sec, 160, 520, .4) * np.exp(-t / .5) * .25
    return _done(_hall(np.tanh(1.3 * x), 1.2, 7811, .22, 5200), .95)


def sound_land():
    """.8 s: a weight set down, joints that take it."""
    sec = .8
    x = _thump(sec, .02, 120, 34, .05, .16) * 1.4 + _tick(sec, .03, 7820, 200, 3000, .02, 1.4) + _ring_of(sec, .04, [(f * .8, k) for f, k in CLANK], .14) * .35 + _hiss(sec, .12, .14, 7821) * .35
    return _done(_hall(np.tanh(x), .6, 7822, .16, 4600), .9)


def _sweep(sec, f0, f1, fall):
    """A tone that drops from {f0} to {f1}, quickly at first."""
    t = _t(sec)
    ph = 2 * np.pi * np.cumsum(f1 + (f0 - f1) * np.exp(-t / fall)) / RATE
    return np.sin(ph) + .4 * np.sin(2.02 * ph) + .2 * np.sin(3.05 * ph)


def sound_shot():
    """.55 s: a palm lets go: a snap, a falling note, a breath after it."""
    sec = .55
    t = _t(sec)
    x = _sweep(sec, 1500, 210, .05) * np.exp(-t / .09) * .8 + _band(_noise(sec, 7830), 900, 9000) * np.exp(-t / .035) * .8 + _thump(sec, .0, 190, 60, .03, .08) * .9
    return _done(_hall(np.tanh(1.3 * x), .5, 7831, .16, 6000), .85)


def sound_fill():
    """1.6 s: both palms fill: a whine that climbs and trembles."""
    sec = 1.6
    t = _t(sec) / sec
    x = _hum(sec, 150, 860, 1.5) * (.1 + .9 * t) * (1 + .25 * np.sin(2 * np.pi * (6 + 16 * t) * t * sec)) * .4 + _band(_noise(sec, 7840), 2500, 9000) * t ** 2 * .2
    return _done(_hall(np.tanh(x) * np.clip((1 - t) / .06, 0, 1) * np.clip(t / .03, 0, 1), .4, 7841, .12, 6000), .7)


def sound_blast():
    """1.3 s: both palms at once: a blow that shakes the ground."""
    sec = 1.3
    t = _t(sec)
    x = _thump(sec, .0, 170, 30, .05, .32) * 1.6 + _sweep(sec, 1100, 90, .08) * np.exp(-t / .16) * .7 + _band(_noise(sec, 7850), 200, 7000) * np.exp(-t / .12) * 1.1
    return _done(_hall(np.tanh(1.5 * x), 1.1, 7851, .24, 5000), .95)


def sound_sun():
    """3.2 s: the sun gathers, opens, burns, and shuts."""
    sec = 3.2
    t = _t(sec)
    gather = np.clip(t / .7, 0, 1) ** 2 * (t < .7)
    burn = np.clip((t - .7) / .04, 0, 1) * np.clip((3.0 - t) / .25, 0, 1)
    x = _hum(sec, 90, 900, .5) * gather * .4 + (np.tanh(2.2 * _hum(sec, 74, 78)) * .55 + _band(_noise(sec, 7860), 400, 5200) * .5 + np.sin(2 * np.pi * 620 * t + 3 * np.sin(2 * np.pi * 31 * t)) * .22) * burn
    x += _thump(sec, .70, 160, 30, .06, .3) * 1.4
    return _done(_hall(np.tanh(x), 1.0, 7861, .2, 5200), .95)


def sound_shield():
    """.8 s: a sheet of light drawn round: a ring of glass, a hum under it."""
    sec = .8
    t = _t(sec)
    x = _ring_of(sec, .01, ((523, .8), (784, .6), (1175, .5), (1760, .3)), .28) * .7 + _hum(sec, 120, 240, .5) * np.exp(-t / .3) * .3 + _band(_noise(sec, 7870), 3000, 9000) * np.exp(-t / .06) * .3
    return _done(_hall(np.tanh(x), .9, 7871, .22, 6500), .8)


def sound_missiles():
    """1.1 s: doors on the shoulders, then one hiss after another."""
    sec = 1.1
    t = _t(sec)
    x = _tick(sec, .01, 7880, 500, 5000, .01, 1.4) + _tick(sec, .07, 7881, 500, 5000, .01, 1.2)
    for i in range(5):
        s = np.clip(t - .10 - .07 * i, 0, None)
        x += _band(_noise(sec, 7882 + i), 700, 7000) * (s > 0) * np.exp(-s / .16) * .55
    return _done(_hall(np.tanh(x), .5, 7889, .14, 6000), .85)


def sound_burst():
    """1 s: a small charge goes off."""
    sec = 1.0
    t = _t(sec)
    x = _thump(sec, .0, 150, 34, .04, .22) * 1.5 + _band(_noise(sec, 7890), 150, 5000) * np.exp(-t / .13) * 1.3
    return _done(_hall(np.tanh(1.5 * x), .9, 7891, .22, 4200), .9)


def sound_mark():
    """.14 s: a foe is marked: two short notes."""
    sec = .14
    t = _t(sec)
    return _done(np.sin(2 * np.pi * np.where(t < .05, 1320, 1980) * t) * np.exp(-t / .05), .5)


SOUNDS = {"wake": sound_wake, "lock": sound_lock, "seal": sound_seal, "online": sound_online, "visor": sound_visor, "step": sound_step, "doff": sound_doff,
          "thrust": sound_thrust, "takeoff": sound_takeoff, "boost": sound_boost, "land": sound_land,
          "shot": sound_shot, "fill": sound_fill, "blast": sound_blast, "sun": sound_sun, "shield": sound_shield, "missiles": sound_missiles, "burst": sound_burst, "mark": sound_mark}


def write_sounds():
    with open(os.path.join(g.ROOT, "sounds.json"), encoding="utf-8") as f:
        events = json.load(f)
    for event in [e for e in events if e.startswith("eclipse.") and e[8:] not in SOUNDS]:
        del events[event]
    for name, fn in SOUNDS.items():
        write_ogg(fn(), f"sounds/eclipse/{name}.ogg")
        events["eclipse." + name] = {"subtitle": f"subtitles.arcanes_oublies.eclipse.{name}", "sounds": [{"name": f"arcanes_oublies:eclipse/{name}"}]}
    g.write_json("sounds.json", events)


def main():
    g.save(plate(), DIR + "plate.png")
    g.save(weave(), DIR + "weave.png")
    g.save(light(), DIR + "light.png")
    g.save(icon(), "textures/gui/spell_icons/eclipse_frame.png")
    write_sounds()


if __name__ == "__main__":
    main()
