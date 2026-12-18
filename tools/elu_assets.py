"""Art and sounds for an incursion's chosen one (arcanes_oublies:fin_des_temps): INSPIRED by the series Loki, every
picture and sound made here. Its builds are tools/elu_structures.py.

Textures (textures/environment/elu/): the green threads creeping over the chosen one's screen before the impact, a
thread of the multiverse (its light flowing along it), film grain for the title cards, the horns' gold, the Horloger's
hologram (a man in a suit, from the neck down); the horned crown's icon. Sounds (sounds/elu/): the loom's hum, the alarm, a clock's tick, the time slip, the great door, the loom
exploding, time rewinding, the green surge, the branches gathering, the throne's chord, the strain of holding on.

Run by tools/gen_assets.py.
"""
import json
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import gen_assets as g
import incursion_assets as ia
import elu_structures

TEX = "textures/environment/elu/"
RATE = ia.RATE


# ================================================================================================ pictures

def creep(w=640, h=360):
    """Green threads creeping in from the screen's edges (white-green, on alpha; the screen's middle left clear)."""
    rng = np.random.default_rng(1200)
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    for k in range(170):
        edge = rng.integers(0, 4)
        if edge == 0:
            x, y, ang = rng.uniform(0, w), 0, np.pi / 2
        elif edge == 1:
            x, y, ang = rng.uniform(0, w), h, -np.pi / 2
        elif edge == 2:
            x, y, ang = 0, rng.uniform(0, h), 0
        else:
            x, y, ang = w, rng.uniform(0, h), np.pi
        ang += rng.uniform(-.7, .7)
        length = rng.uniform(.12, .42) * min(w, h)
        steps = 24
        pts = [(x, y)]
        for s in range(steps):
            ang += rng.uniform(-.35, .35)
            x += np.cos(ang) * length / steps
            y += np.sin(ang) * length / steps
            pts.append((x, y))
        bright = int(rng.uniform(140, 255))
        width = int(rng.integers(1, 4))
        d.line(pts, fill=(90, 255, 140, bright), width=width)
        if rng.random() < .3:
            bx, by = pts[rng.integers(4, steps)]
            bang = ang + rng.choice([-1, 1]) * rng.uniform(.6, 1.2)
            bp = [(bx, by)]
            for s in range(10):
                bang += rng.uniform(-.4, .4)
                bx += np.cos(bang) * length / 30
                by += np.sin(bang) * length / 30
                bp.append((bx, by))
            d.line(bp, fill=(120, 255, 160, bright // 2), width=1)
    glow = img.filter(ImageFilter.GaussianBlur(4))
    out = Image.alpha_composite(glow, img)
    a = np.asarray(out).astype(float)
    # Strongest at the edges
    yy, xx = np.mgrid[0:h, 0:w]
    edge = np.minimum(np.minimum(xx, w - xx) / (w * .5), np.minimum(yy, h - yy) / (h * .5))
    a[..., 3] *= np.clip(1.15 - edge * 1.6, 0, 1)
    return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA")


def thread():
    """A thread of the multiverse (U across, V along, repeating along V): a bright fibre, finer fibres about it,
    knots of light travelling along it."""
    w, h = 32, 256
    u = np.linspace(-1, 1, w)[None, :]
    v = np.arange(h)[:, None] / h
    core = np.exp(-(u / .16) ** 2)
    fibres = np.zeros((h, w))
    rng = np.random.default_rng(1210)
    for k in range(5):
        off = rng.uniform(-.6, .6)
        wave = off + .12 * np.sin(2 * np.pi * (v * rng.integers(1, 4) + rng.random()))
        fibres += np.exp(-((u - wave) / .05) ** 2) * rng.uniform(.3, .7)
    knots = np.clip(np.sin(2 * np.pi * (v * 3 + .1)) * 1.2 - .2, 0, 1) ** 3
    a = np.clip(core * (.65 + .35 * knots) + fibres * .6 + np.exp(-(u / .5) ** 2) * .18, 0, 1)
    img = np.zeros((h, w, 4), np.uint8)
    img[..., :3] = 255
    img[..., 3] = (a * 255).astype(np.uint8)
    return Image.fromarray(img, "RGBA")


def grain(n=256):
    """Film grain (white specks on alpha, repeating), for the title cards."""
    rng = np.random.default_rng(1220)
    a = rng.random((n, n)) ** 6
    img = np.zeros((n, n, 4), np.uint8)
    img[..., :3] = 255
    img[..., 3] = (a * 255).astype(np.uint8)
    return Image.fromarray(img, "RGBA")


def horns():
    """The horns' gold (U round them, V from root to tip): ridged, darker at the root, bright at the tip."""
    w, h = 32, 128
    v = np.arange(h)[:, None] / h
    u = np.arange(w)[None, :] / w
    ridge = .5 + .5 * np.sin(2 * np.pi * v * 14)
    shade = .55 + .45 * np.cos(2 * np.pi * u) ** 2
    base = np.array([196, 150, 52]) / 255
    tip = np.array([255, 226, 140]) / 255
    col = base[None, None] * (1 - v[..., None]) + tip[None, None] * v[..., None]
    col = col * (shade[..., None] * (.8 + .2 * ridge[..., None]))
    img = (np.clip(col, 0, 1) * 255).astype(np.uint8)
    out = np.zeros((h, w, 4), np.uint8)
    out[..., :3] = np.broadcast_to(img, (h, w, 3))
    out[..., 3] = 255
    return Image.fromarray(out, "RGBA")


def crown_icon():
    """The horned crown's icon (16 x 16): two great golden horns over a dark band set with a green stone."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    p = img.load()
    gold, light, dark = (226, 176, 58, 255), (255, 226, 130, 255), (130, 90, 30, 255)
    band, green = (40, 36, 44, 255), (70, 230, 120, 255)
    for x in range(3, 13):
        p[x, 12] = band
        p[x, 13] = band
    p[7, 12] = p[8, 12] = green
    p[7, 13] = p[8, 13] = (40, 160, 80, 255)
    horn = [(4, 11), (4, 10), (3, 9), (3, 8), (3, 7), (2, 6), (2, 5), (2, 4), (3, 3), (3, 2), (4, 1)]
    for i, (x, y) in enumerate(horn):
        for side in (0, 1):
            xx = x if side == 0 else 15 - x
            p[xx, y] = light if i % 3 == 0 else gold
            nx = xx + (1 if side == 0 else -1)
            if i < 8:
                p[nx, y] = dark if i % 2 else gold
    return img


def horloger(w=96, h=144):
    """The Horloger's hologram, from the neck down (his face, a clock, is drawn by the game): an old man in a three-piece
    suit, standing straight, his hands at his sides; white on alpha (tinted orange in the game), brighter at his edges,
    his lapels, tie and buttons darker lines in him, faint scan lines across."""
    k = 4
    W, H = w * k, h * k
    shape = Image.new("L", (W, H), 0)
    d = ImageDraw.Draw(shape)

    def box(u0, v0, u1, v1, fill=255):
        d.rectangle([u0 * W, v0 * H, u1 * W, v1 * H], fill=fill)

    def poly(pts, fill=255):
        d.polygon([(u * W, v * H) for u, v in pts], fill=fill)
    # The neck, the shoulders (rounded), the jacket narrowing to the waist and flaring a little below it
    box(.44, 0, .56, .06)
    d.ellipse([.13 * W, .035 * H, .87 * W, .115 * H], fill=255)
    poly([(.24, .08), (.76, .08), (.71, .5), (.73, .62), (.27, .62), (.29, .5)])
    # The arms down his sides (a little apart from him), the hands
    poly([(.12, .07), (.25, .09), (.235, .55), (.135, .55)])
    poly([(.75, .09), (.88, .07), (.865, .55), (.765, .55)])
    for x0 in (.125, .755):
        d.ellipse([x0 * W, .53 * H, (x0 + .12) * W, .6 * H], fill=255)
    # The legs (a gap between them), the shoes
    box(.27, .6, .48, .96)
    box(.52, .6, .73, .96)
    box(.24, .95, .49, 1)
    box(.51, .95, .76, 1)
    detail = Image.new("L", (W, H), 0)
    dd = ImageDraw.Draw(detail)
    # The lapels, the waistcoat's V, the tie, the buttons, a pocket square, the arms' seams
    lw = int(1.2 * k)
    dd.line([(.3 * W, .09 * H), (.5 * W, .33 * H), (.7 * W, .09 * H)], fill=255, width=lw)
    dd.line([(.38 * W, .09 * H), (.5 * W, .22 * H), (.62 * W, .09 * H)], fill=200, width=lw)
    dd.polygon([(.48 * W, .07 * H), (.52 * W, .07 * H), (.535 * W, .3 * H), (.5 * W, .33 * H), (.465 * W, .3 * H)], fill=150)
    for v in (.37, .43):
        dd.ellipse([.485 * W, v * H, .515 * W, (v + .018) * H], fill=255)
    dd.rectangle([.62 * W, .17 * H, .7 * W, .19 * H], fill=220)
    dd.line([(.5 * W, .33 * H), (.5 * W, .62 * H)], fill=170, width=lw)
    dd.line([(.29 * W, .5 * H), (.71 * W, .5 * H)], fill=120, width=lw)
    a = np.asarray(shape.resize((w, h), Image.LANCZOS)).astype(float) / 255
    det = np.asarray(detail.resize((w, h), Image.LANCZOS)).astype(float) / 255
    # Brighter at his edges (a hologram's rim): what is near the outside of him
    inner = np.asarray(shape.filter(ImageFilter.MinFilter(4 * k + 1)).resize((w, h), Image.LANCZOS)).astype(float) / 255
    rim = np.clip(a - inner, 0, 1)
    alpha = a * (.55 - .35 * det) + rim * .45
    rows = np.arange(h)[:, None]
    alpha *= np.where(rows % 3 == 0, .62, 1)
    glow = np.asarray(Image.fromarray((np.clip(alpha, 0, 1) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(3))).astype(float) / 255
    alpha = np.clip(alpha + glow * .35, 0, 1)
    img = np.zeros((h, w, 4), np.uint8)
    img[..., :3] = 255
    img[..., 3] = (alpha * 255).astype(np.uint8)
    return Image.fromarray(img, "RGBA")


# ================================================================================================ sounds

def tt(sec):
    return ia.tt(sec)


def hum():
    """12 s, looped: the loom's hum (deep, beating, a shimmer of high strings over it)."""
    sec, fade = 12.0, 1.5
    t = tt(sec + fade)
    low = np.sin(2 * np.pi * 55 * t) * .5 + np.sin(2 * np.pi * 55.4 * t) * .4 + np.sin(2 * np.pi * 110.3 * t) * .25
    shimmer = ia.bandpass(ia.noise(sec + fade, 1300), 2500, 6000) * (.3 + .2 * np.sin(2 * np.pi * t / 3))
    pad = sum(np.sin(2 * np.pi * f * t + k) * .08 for k, f in enumerate((220, 277.2, 329.6, 440.5)))
    m = low + shimmer * .5 + pad
    s = ia.stereo(m, .6)
    n, f = int(sec * RATE), int(fade * RATE)
    w = np.linspace(0, 1, f)[:, None]
    out = s[:n].copy()
    out[:f] = s[:f] * w + s[n:n + f] * (1 - w)
    return ia.finish(out, .7)


def alarm():
    """2 s: the bureau's alarm (two tones, old and brassy, echoing)."""
    sec = 2.0
    t = tt(sec)
    tone = np.where(t % .5 < .25, 466.2, 349.2)
    m = np.sign(np.sin(2 * np.pi * np.cumsum(tone) / RATE)) * .4
    m = ia.lowpass(m, 1800, 2) * ia.env(len(t), .02, .3)
    return ia.finish(ia.reverb(m, 1.5, 1310, .4, 3000), .75)


def tick():
    """0.4 s: one tick of a great clock (wood and brass)."""
    sec = .4
    t = tt(sec)
    click = ia.highpass(ia.noise(sec, 1320), 1500, 2) * np.exp(-t / .006)
    body = np.sin(2 * np.pi * 820 * t) * np.exp(-t / .05) * .4 + np.sin(2 * np.pi * 1230 * t) * np.exp(-t / .03) * .2
    return ia.finish(ia.reverb(click + body, .6, 1321, .35, 5000), .7)


def glitch():
    """1.2 s: time slipping (a stutter, a drop, a breath drawn backwards)."""
    sec = 1.2
    t = tt(sec)
    n = ia.noise(sec, 1330)
    stutter = (np.floor(t * 28) % 2 == 0) * ia.bandpass(n, 400, 4000) * np.exp(-t / .5)
    drop = np.sin(2 * np.pi * np.cumsum(900 * np.exp(-t * 3) + 60) / RATE) * .5 * np.exp(-t / .6)
    back = ia.lowpass(ia.noise(sec, 1331), 3000, 2) * (t / sec) ** 3 * .6
    return ia.finish(ia.stereo(stutter + drop + back, .8), .8)


def door():
    """6 s: the great door opening (a vault's bolts, a deep grinding, air rushing in from the void)."""
    sec = 6.0
    t = tt(sec)
    m = np.zeros(len(t))
    for k, at in enumerate((.1, .45, .8, 1.15)):
        i = int(at * RATE)
        n = int(.25 * RATE)
        kk = np.arange(n) / RATE
        m[i:i + n] += (np.sin(2 * np.pi * 140 * kk) * np.exp(-kk / .05) + ia.noise(.25, 1340 + k) * np.exp(-kk / .02) * .5)[:len(m[i:i + n])]
    grind = ia.lowpass(ia.noise(sec, 1345), 300, 2) * ia.env(len(t), 1.2, 1.5) * (1 + .4 * np.sin(2 * np.pi * 7 * t)) * 1.2
    air = ia.bandpass(ia.noise(sec, 1346), 300, 2500) * np.clip((t - 2.5) / 1.5, 0, 1) * np.exp(-np.clip(t - 4, 0, None)) * .7
    return ia.finish(ia.reverb(m + grind + air, 2.5, 1347, .45, 2500), .9)


def explosion():
    """9 s: the loom exploding (a blinding crack, a boom that does not end, the threads whipping away)."""
    sec = 9.0
    t = tt(sec)
    snap = ia.noise(sec, 1350) * np.exp(-t / .015) * 2
    boom = np.sin(2 * np.pi * np.cumsum(60 * np.exp(-t / .8) + 24) / RATE) * np.exp(-t / 2.4) * 2.2
    roar = ia.lowpass(ia.noise(sec, 1351), 700, 2) * np.exp(-t / 2) * 1.6
    whips = np.zeros(len(t))
    rng = np.random.default_rng(1352)
    for k in range(14):
        at = rng.uniform(.2, 4)
        i = int(at * RATE)
        n = int(.6 * RATE)
        kk = np.arange(n) / RATE
        f = rng.uniform(800, 3000) * np.exp(-kk * 4)
        whips[i:i + n] += (np.sin(2 * np.pi * np.cumsum(f) / RATE) * np.exp(-kk / .15) * .35)[:len(whips[i:i + n])]
    return ia.finish(ia.reverb(np.tanh((snap + boom + roar + whips) * 1.3), 4, 1353, .5, 3000), .95)


def rewind():
    """5 s: time wound back (a tape's whirr rising, chirps running backwards, a swell sucked in)."""
    sec = 5.0
    t = tt(sec)
    f = 300 + 2600 * (t / sec) ** 2
    whirr = np.sin(2 * np.pi * np.cumsum(f) / RATE) * .25 + ia.bandpass(ia.noise(sec, 1360), 1000, 5000) * .25
    chirp_t = (t * 12) % 1
    chirps = np.sin(2 * np.pi * (2000 - 1500 * chirp_t) * chirp_t / 12) * (chirp_t < .5) * .2
    swell = ia.lowpass(ia.noise(sec, 1361), 2000, 2) * (t / sec) ** 4 * 1.2
    m = (whirr + chirps + swell) * ia.env(len(t), .1, .05)
    return ia.finish(ia.stereo(m, .9), .85)


def _saw(freq, t, harmonics=30):
    """A band-limited saw whose pitch may change over time (freq: a number or an array over t)."""
    freq = np.broadcast_to(np.asarray(freq, float), t.shape)
    phase = 2 * np.pi * np.cumsum(freq) / RATE
    top = float(np.max(freq))
    out = np.zeros(len(t))
    for k in range(1, harmonics + 1):
        if top * k > RATE / 2.2:
            break
        out += np.sin(k * phase + k * 1.3) / k
    return out


def _choir(t, freqs, seed):
    out = np.zeros(len(t))
    for k, f in enumerate(freqs):
        for d in (-.6, 0, .6):
            out += _saw(np.asarray(f) * (1 + d / 100), t, 30)
    out /= len(freqs) * 3
    # Vowel-like: two resonances
    return ia.bandpass(out, 300, 900) * .9 + ia.bandpass(out, 1000, 2600) * .5


def surge():
    """9 s: the threads turning green in one's hands (a rising swell, voices climbing, a great breath)."""
    sec = 9.0
    t = tt(sec)
    rise = 1 + .5 * (t / sec) ** 2
    m = _choir(t, (146.8 * rise, 220 * rise, 293.7 * rise), 1370) * ia.env(len(t), 2, 1.5) * 1.4
    sub = np.sin(2 * np.pi * np.cumsum(40 + 30 * t / sec) / RATE) * ia.env(len(t), 3, 1) * .6
    air = ia.bandpass(ia.noise(sec, 1371), 2000, 7000) * (t / sec) ** 2 * .4
    return ia.finish(ia.reverb(m + sub + air, 3.5, 1372, .5, 4000), .9)


def branches():
    """7 s: the branches gathered (creaking like living wood, energy crackling, long whooshes)."""
    sec = 7.0
    t = tt(sec)
    creak = ia.bandpass(ia.noise(sec, 1380), 200, 900) * (ia.lowpass(ia.noise(sec, 1381), 6, 1) > .3) * 1.2
    crackle = ia.highpass(ia.noise(sec, 1382), 3000, 2) * (ia.noise(sec, 1383) > 2.2) * .8
    whoosh = ia.bandpass(ia.noise(sec, 1384), 300, 1800) * (.5 + .5 * np.sin(2 * np.pi * t / 2.3) ** 2) * .9
    return ia.finish(ia.reverb((creak + crackle + whoosh) * ia.env(len(t), .5, 2), 3, 1385, .45, 3500), .85)


def throne():
    """16 s: the throne's chord (warm and vast, a low horn, a shimmer, slowly swelling and dying away)."""
    sec = 16.0
    t = tt(sec)
    chord = _choir(t, (98, 146.8, 196, 246.9, 293.7), 1390) * 1.6
    horn = ia.lowpass(ia.saw(73.4, t, 25), 600, 2) * .5
    shimmer = sum(np.sin(2 * np.pi * f * t) * .05 * (1 + np.sin(2 * np.pi * t / (3 + k))) for k, f in enumerate((987.8, 1174.7, 1480)))
    m = (chord + horn + shimmer) * ia.env(len(t), 4, 6)
    return ia.finish(ia.reverb(m, 5, 1391, .55, 3500), .9)


def strain():
    """6 s, looped: holding on (strings trembling, rising, a heart in them)."""
    sec, fade = 6.0, 1.0
    t = tt(sec + fade)
    trem = .6 + .4 * np.sin(2 * np.pi * 9 * t)
    strings = (ia.saw(196, t, 30) + ia.saw(207.7, t, 30) + ia.saw(293.7, t, 30)) * trem * .2
    strings = ia.lowpass(strings, 2400, 2)
    beat = np.zeros(len(t))
    for at in np.arange(.2, sec + fade, .75):
        i = int(at * RATE)
        n = int(.2 * RATE)
        kk = np.arange(n) / RATE
        beat[i:i + n] += (np.sin(2 * np.pi * 50 * kk) * np.exp(-kk / .05))[:len(beat[i:i + n])]
    s = ia.stereo(strings + beat * .7, .7)
    n, f = int(sec * RATE), int(fade * RATE)
    w = np.linspace(0, 1, f)[:, None]
    out = s[:n].copy()
    out[:f] = s[:f] * w + s[n:n + f] * (1 - w)
    return ia.finish(out, .8)


SOUNDS = {"hum": hum, "alarm": alarm, "tick": tick, "glitch": glitch, "door": door, "explosion": explosion,
          "rewind": rewind, "surge": surge, "branches": branches, "throne": throne, "strain": strain}


def write_sounds():
    for name, fn in SOUNDS.items():
        ia.write_ogg(fn(), "sounds/elu/%s.ogg" % name)
    path = os.path.join(g.ROOT, "sounds.json")
    with open(path, encoding="utf-8") as f:
        events = json.load(f)
    for name in SOUNDS:
        events["elu." + name] = {"subtitle": "subtitles.arcanes_oublies.elu." + name, "sounds": [{"name": "arcanes_oublies:elu/" + name}]}
    g.write_json("sounds.json", events)


def main():
    g.save(creep(), TEX + "creep.png")
    g.save(thread(), TEX + "thread.png")
    g.save(grain(), TEX + "grain.png")
    g.save(horns(), TEX + "horns.png")
    g.save(horloger(), TEX + "horloger.png")
    g.save(crown_icon(), "textures/item/horned_crown.png")
    g.write_json("models/item/horned_crown.json", {
        "parent": "minecraft:item/generated", "textures": {"layer0": "arcanes_oublies:item/horned_crown"},
        # Not drawn on the head: its horns are drawn there instead
        "display": {"head": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0, 0, 0]}}})
    write_sounds()
    elu_structures.main()


if __name__ == "__main__":
    main()
