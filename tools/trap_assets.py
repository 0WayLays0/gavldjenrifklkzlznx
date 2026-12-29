#!/usr/bin/env python3
"""Trap Magic art: the ground textures of its traps, the spell icons, the Trapper's Codex (dark hide stitched with gut,
brass clasps, a jaw trap of iron and a poison-green eye on its covers) and its affinity ring.

Called by gen_assets.py (run that one). Original art, drawn here.
"""
import math

import numpy as np
from PIL import Image, ImageDraw

import codex_kit as ck
import gen_assets as g
import pixel_kit as pk

TOXIC = (150, 255, 90)
VENOM = (60, 190, 60)
BLOOD = (200, 30, 40)
RUST = (190, 100, 40)
VIOLET = (160, 90, 255)
SOOT = (60, 60, 70)
BRASS = (214, 170, 80)
BRASS_DARK = (120, 86, 36)
IRON = (150, 150, 160)
NIGHT = (14, 10, 18)
BG = (46, 36, 44)


def marks():
    """The magic circle each trap lies under: round, its own signs between its two rings, and in it a figure that says what it does."""
    tau = math.tau
    out = {}
    # Brambles: two thorny stems wound round each other in a wreath
    m = pk.Mark()
    for s in (0, 1):
        m.ring(.70, 2, 255 - 90 * s, wobble=lambda a, s=s: .11 * math.sin(a * 5 + s * math.pi))
    for k in range(10):
        a = (k + .5) * tau / 10
        m.line([m.at(.80, a), m.at(.99, a + (.12 if k % 2 else -.12))], 1, 255)
        m.line([m.at(.60, a), m.at(.44, a - .1)], 1, 170)
    m.line([m.at(.22, 0), m.at(.22, tau / 2)], 1, 170)
    for k in range(4):
        m.line([m.at(0, 0), m.at(.24, k * tau / 4 + tau / 8)], 2, 255)
    out["snare"] = m.circled(pk.ramp("16240c", "2f5a1c", "4f8f2c", "8fd64a"), 713)
    # Weakness: a hexagon, and a triangle hung point down in it, its strength running out by the point
    m = pk.Mark()
    m.poly(6, .97, 0, 2, 255)
    m.poly(6, .80, 0, 1, 150)
    m.poly(3, .72, math.pi, 2, 255)
    for k in range(3):
        y = m.c - 9 + k * 6
        m.line([(m.c - 5 + k, y), (m.c, y + 5 - k), (m.c + 5 - k, y)], 1, 200)
    for k in range(6):
        x, y = m.at(.97, k * tau / 6)
        m.dot(x, y, 3, 255)
    out["hex"] = m.circled(pk.ramp("1c0f36", "4a2a8a", "8a52e0", "d0a8ff"), 726)
    # Bleeding: a star of five blades, a drop at its heart
    m = pk.Mark()
    for k in range(5):
        a = k * tau / 5
        m.fill([m.at(.99, a), m.at(.50, a + .22), m.at(.26, a), m.at(.50, a - .22)], 170)
        m.line([m.at(.96, a), m.at(.28, a)], 1, 255)
        m.line([m.at(.46, a + tau / 10), m.at(.62, a + tau / 10)], 2, 200)
    m.fill([(m.c, m.c - 5), (m.c + 3, m.c + 1), (m.c, m.c + 4), (m.c - 3, m.c + 1)], 255)
    out["bleed"] = m.circled(pk.ramp("2a060a", "74141c", "b82430", "ff6a5e"), 739)
    # Blindness: a great eye, its lashes, shut by a stroke
    m = pk.Mark()
    lid = lambda s: [(m.c + x, m.c + s * 15 * (1 - (abs(x) / 22) ** 1.9)) for x in range(-22, 23)]
    m.line(lid(1), 2, 255)
    m.line(lid(-1), 2, 255)
    m.ring(.34, 2, 200)
    m.fill([m.at(.18, k * tau / 8) for k in range(8)], 255)
    for x in (-16, -8, 0, 8, 16):
        y = 15 * (1 - (abs(x) / 22) ** 1.9)
        m.line([(m.c + x, m.c - y - 2), (m.c + x * 1.18, m.c - y - 7)], 1, 200)
        m.line([(m.c + x, m.c + y + 2), (m.c + x * 1.18, m.c + y + 7)], 1, 140)
    m.line([(m.c - 19, m.c + 19), (m.c + 19, m.c - 19)], 2, 255)
    out["soot"] = m.circled(pk.ramp("0c0b10", "35323e", "6a6678", "b4b0c4"), 752)
    # Rust: the two halves of a jaw, open, tooth to tooth, on their hinges
    m = pk.Mark()
    for s in (-1, 1):
        arc = [(m.c + 21 * math.cos(math.pi * i / 24), m.c + s * (4 + 15 * math.sin(math.pi * i / 24))) for i in range(25)]
        m.line(arc, 3, 200)
        for i in range(3, 24, 3):
            x, y = arc[i]
            m.fill([(x - 2, y), (x + 2, y), (x * .9 + m.c * .1, y - s * 7)], 255)
        m.dot(m.c + s * 20.5, m.c, 5, 255)
    m.poly(4, .20, 0, 1, 170)
    out["rust"] = m.circled(pk.ramp("26120a", "6a3216", "b05a24", "f09a50"), 765)
    # Echo: a square, and the same again inside it, turned, and again
    m = pk.Mark()
    for k, r in enumerate((.98, .70, .48, .28)):
        m.poly(4, r, tau / 8 * (k % 2), 2 if k < 2 else 1, 255 - 45 * k)
    for k in range(4):
        x, y = m.at(.98, k * tau / 4)
        m.dot(x, y, 3, 255)
    m.dot(m.c, m.c, 2, 255)
    out["echo"] = m.circled(pk.ramp("1a1438", "4a3a96", "8a78e6", "dcd2ff"), 778)
    # Plague: three swollen lobes on one stem, spores between them
    m = pk.Mark()
    for k in range(3):
        a = k * tau / 3
        x, y = m.at(.52, a)
        for i in range(48):
            b = i * tau / 48
            m.dot(x + math.sin(b) * 10, y - math.cos(b) * 10, 2, 255)
        for i in range(4):
            b = i * tau / 4 + .6
            m.dot(x + math.sin(b) * 4.5, y - math.cos(b) * 4.5, 2, 160)
        m.line([m.at(.10, a), m.at(.30, a)], 2, 200)
        for r in (.62, .78, .94):
            m.dot(*m.at(r, a + tau / 6), 2 if r < .9 else 1, 220)
    m.dot(m.c, m.c, 4, 255)
    out["plague"] = m.circled(pk.ramp("121c08", "3c5a14", "78a828", "d2f06a"), 791)
    # The leech: a worm coiled on itself, its round mouth at the end
    m = pk.Mark()
    pts = [m.at(.18 + .72 * t, 1.2 + t * tau * 2.1) for t in [i / 90 for i in range(91)]]
    m.line(pts, 3, 190)
    for i in range(4, 90, 4):
        m.dot(*pts[i], 1, 255)
    x, y = m.at(.92, 1.2 + tau * 2.1)
    for k in range(8):
        m.dot(x + math.sin(k * tau / 8) * 3.5, y - math.cos(k * tau / 8) * 3.5, 2, 255)
    for k in range(6):
        a = k * tau / 6
        m.line([m.at(.05, a), m.at(.15, a)], 1, 255)
    out["leech"] = m.circled(pk.ramp("20060c", "5e1220", "a02236", "ff7a86"), 804)
    # A mine: an eight-sided plate, a cross cut in it (tinted in game, by its curse)
    m = pk.Mark(24)
    m.poly(8, .97, tau / 16, 2, 255)
    for k in range(4):
        a = k * tau / 4
        m.line([m.at(.22, a), m.at(.62, a)], 2, 200)
        m.dot(*m.at(.62, a + tau / 8), 2, 150)
    m.dot(m.c, m.c, 4, 255)
    out["mine"] = m.circled(pk.ramp("3a3a3a", "8c8c8c", "c8c8c8", "ffffff"), 817, 12)
    # The web: a spider, its eight legs bent
    m = pk.Mark()
    for s in (-1, 1):
        for k in range(4):
            a = (.24 + k * .17) * math.pi
            hip, knee, foot = m.at(.14, s * a), m.at(.62, s * (a * .86 + .05)), m.at(.97, s * (a * 1.16 - .18))
            m.line([hip, knee, foot], 1 if k in (1, 2) else 2, 255)
    m.fill([m.at(.30, math.pi + k * tau / 10) for k in range(10)], 0)
    m.fill([(m.c + math.sin(k * tau / 10) * 5.5, m.c + 6 - math.cos(k * tau / 10) * 7) for k in range(10)], 200)
    m.fill([(m.c + math.sin(k * tau / 8) * 3.6, m.c - 4 - math.cos(k * tau / 8) * 3.6) for k in range(8)], 255)
    m.dot(m.c, m.c + 5, 2, 255)
    out["web_heart"] = m.circled(pk.ramp("180c28", "4a2c70", "9464c8", "e6ccff"), 830)
    # The dart: a thin arrowhead, pointing up from its hole
    m = pk.Mark(24)
    m.poly(3, .97, 0, 1, 255)
    m.poly(3, .42, math.pi, 1, 160)
    m.dot(m.c, m.c + 1, 2, 255)
    out["dart"] = m.circled(pk.ramp("10241c", "2c6a50", "56b088", "c0ffe0"), 843, 12)
    # The wire's foot: a small crossed peg-hole
    m = pk.Mark(24)
    m.line([m.at(.95, 0), m.at(.30, tau / 4), m.at(.95, tau / 2), m.at(.30, tau * 3 / 4)], 1, 255, closed=True)
    m.dot(m.c, m.c, 2, 200)
    out["wire"] = m.circled(pk.ramp("20180c", "5a4826", "a08850", "f0dca0"), 856, 12)
    return out


FACES = {
    "metal": (("2e3038", "4a4e58", "6c727e", "9298a4", "bcc2cc"), 11),
    "rust": (("3a1a0e", "5e2c14", "8a441c", "b0602a", "cc8440"), 23),
    "flesh": (("3a0c14", "5c141e", "86202c", "ac3440", "d05a60"), 37),
    "venom": (("22380e", "3a5c16", "5a8820", "86b630", "bce05a"), 41),
    "soot": (("0e0d12", "1a191f", "28262e", "3a3842", "524f5c"), 53),
}


def _icon(draw, bg=BG):
    return ck.icon(draw, bg, NIGHT)


def _jaws(d, S, cx, cy, r, c, open_=.5):
    for side in (-1, 1):
        pts = []
        for i in range(9):
            t = i / 8
            a = math.pi * (1 + t) if side < 0 else math.pi * t
            pts.append(((cx + math.cos(a) * r) * S, (cy + side * open_ * .3 * r + math.sin(a) * r * .5) * S))
        d.line(pts, fill=ck.a(c), width=3)
        for i in range(1, 8):
            t = i / 8
            a = math.pi * (1 + t) if side < 0 else math.pi * t
            x, y = cx + math.cos(a) * r, cy + side * open_ * .3 * r + math.sin(a) * r * .5
            d.polygon([(x * S - 2, y * S), (x * S + 2, y * S), (x * S, (y - side * .07) * S)], fill=ck.a(c))


def _circle(d, S, c, r=.36):
    d.ellipse(((.5 - r) * S, (.62 - r * .45) * S, (.5 + r) * S, (.62 + r * .45) * S), outline=ck.a(c), width=3)


def _drop(d, S, x, y, r, c):
    d.polygon([(x * S, (y - r * 1.6) * S), ((x + r) * S, y * S), (x * S, (y + r) * S), ((x - r) * S, y * S)], fill=ck.a(c))


def bramble_snare_icon():
    def draw(d, img, S):
        _circle(d, S, VENOM)
        for k in range(5):
            a = k * math.tau / 5
            d.arc(((.3 + .1 * math.cos(a)) * S, (.3 + .08 * math.sin(a)) * S, (.7 + .1 * math.cos(a)) * S, (.7 + .08 * math.sin(a)) * S),
                  k * 70, k * 70 + 160, fill=ck.a((90, 140, 50)), width=3)
        _drop(d, S, .5, .3, .07, TOXIC)
    return _icon(draw)


def hex_glyph_icon():
    def draw(d, img, S):
        _circle(d, S, VIOLET)
        d.polygon([(.5 * S, .2 * S), (.7 * S, .55 * S), (.3 * S, .55 * S)], outline=ck.a(VIOLET), width=3)
        g.glow_spot(img, .5 * S, .44 * S, .16 * S, VIOLET, .7)
        d.line((.42 * S, .7 * S, .58 * S, .84 * S), fill=ck.a(IRON), width=3)
    return _icon(draw)


def bloodletter_icon():
    def draw(d, img, S):
        _circle(d, S, BLOOD)
        for k in range(5):
            x = .3 + k * .1
            d.polygon([((x - .03) * S, .66 * S), ((x + .03) * S, .66 * S), (x * S, .32 * S)], fill=ck.a(IRON))
        _drop(d, S, .5, .2, .06, BLOOD)
    return _icon(draw)


def soot_mine_icon():
    def draw(d, img, S):
        for k in range(6):
            a = k * math.tau / 6
            g.glow_spot(img, (.5 + math.cos(a) * .2) * S, (.45 + math.sin(a) * .15) * S, .16 * S, (90, 90, 100), .9)
        d.ellipse((.38 * S, .55 * S, .62 * S, .75 * S), fill=ck.a(SOOT))
        d.line((.5 * S, .55 * S, .56 * S, .42 * S), fill=ck.a(BRASS), width=2)
    return _icon(draw)


def rust_jaw_icon():
    def draw(d, img, S):
        _jaws(d, S, .5, .55, .3, RUST)
        g.glow_spot(img, .5 * S, .55 * S, .14 * S, RUST, .5)
    return _icon(draw)


def echo_trap_icon():
    def draw(d, img, S):
        for k, r in enumerate((.18, .28, .38)):
            d.ellipse(((.5 - r) * S, (.62 - r * .45) * S, (.5 + r) * S, (.62 + r * .45) * S), outline=ck.a(VIOLET, 255 - k * 70), width=2)
        for k in range(3):
            d.polygon([((.38 + k * .12) * S, .4 * S), ((.44 + k * .12) * S, .26 * S), ((.5 + k * .12) * S, .4 * S)], fill=ck.a(TOXIC))
    return _icon(draw)


def plague_carrier_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .3 * S, TOXIC, .7)
        d.ellipse((.4 * S, .4 * S, .6 * S, .6 * S), fill=ck.a(VENOM))
        for k in range(6):
            a = k * math.tau / 6
            x, y = .5 + math.cos(a) * .32, .5 + math.sin(a) * .32
            d.ellipse(((x - .05) * S, (y - .05) * S, (x + .05) * S, (y + .05) * S), fill=ck.a(TOXIC))
            d.line((.5 * S, .5 * S, x * S, y * S), fill=ck.a(VENOM), width=2)
    return _icon(draw)


def leech_trap_icon():
    def draw(d, img, S):
        _circle(d, S, BLOOD)
        pts = [((.3 + .4 * t) * S, (.5 + .08 * math.sin(t * 12)) * S) for t in [i / 20 for i in range(21)]]
        d.line(pts, fill=ck.a((70, 30, 40)), width=7)
        d.line(pts, fill=ck.a(BLOOD), width=3)
        g.glow_spot(img, .76 * S, .5 * S, .1 * S, ROSE if False else (255, 120, 140), .8)
    return _icon(draw)


def minefield_icon():
    def draw(d, img, S):
        cols = (TOXIC, VIOLET, BLOOD, RUST, (200, 200, 220), VENOM, BRASS)
        for k in range(7):
            a = k * math.tau / 7
            x, y = .5 + math.cos(a) * .3, .55 + math.sin(a) * .22
            d.ellipse(((x - .07) * S, (y - .04) * S, (x + .07) * S, (y + .04) * S), outline=ck.a(cols[k]), width=2)
            g.glow_spot(img, x * S, y * S, .06 * S, cols[k], .8)
    return _icon(draw)


def cursed_web_icon():
    def draw(d, img, S):
        for k in range(8):
            a = k * math.tau / 8
            d.line((.5 * S, .5 * S, (.5 + math.cos(a) * .42) * S, (.5 + math.sin(a) * .42) * S), fill=ck.a((220, 220, 230)), width=2)
        for r in (.14, .26, .38):
            pts = [((.5 + math.cos(k * math.tau / 8) * r) * S, (.5 + math.sin(k * math.tau / 8) * r) * S) for k in range(9)]
            d.line(pts, fill=ck.a(VIOLET), width=2)
        g.glow_spot(img, .5 * S, .5 * S, .14 * S, TOXIC, .9)
    return _icon(draw, (40, 20, 50))


def _mark_icon(mark, bg):
    """A surprise's icon: its mark, pale, half sunk in the dark."""
    def draw(d, img, S):
        m = marks()[mark].resize((int(S * .74),) * 2, Image.NEAREST)
        img.alpha_composite(m, (int(S * .13), int(S * .13)))
        for k in range(5):
            y = (.24 + k * .13) * S
            d.line((.10 * S, y, .90 * S, y), fill=ck.a(NIGHT, 120), width=max(1, int(S * .025)))
    return _icon(draw, bg)


def unseen_wire_icon():
    return _mark_icon("wire", (52, 44, 30))


def silent_dart_icon():
    return _mark_icon("dart", (22, 44, 40))


ICONS = (("unseen_wire", unseen_wire_icon), ("silent_dart", silent_dart_icon), ("bramble_snare", bramble_snare_icon), ("hex_glyph", hex_glyph_icon), ("bloodletter", bloodletter_icon), ("soot_mine", soot_mine_icon),
         ("rust_jaw", rust_jaw_icon), ("echo_trap", echo_trap_icon), ("plague_carrier", plague_carrier_icon), ("leech_trap", leech_trap_icon),
         ("minefield", minefield_icon), ("cursed_web", cursed_web_icon))


def _cover(d, img, W, H):
    # Stitches of gut along the cover, a jaw trap of iron across the middle, a poison-green eye in it
    for x in range(6, W - 6, 6):
        d.line((x, 6, x + 3, 9), fill=(200, 180, 140, 255))
        d.line((x, H - 9, x + 3, H - 6), fill=(200, 180, 140, 255))
    cx, cy = W / 2, H / 2
    for side in (-1, 1):
        pts = [(cx + math.cos(math.pi * t) * 26 * side * -1, cy + side * (3 + math.sin(math.pi * t) * 14)) for t in [i / 16 for i in range(17)]]
        d.line(pts, fill=IRON + (255,), width=2)
        for i in range(1, 16, 2):
            t = i / 16
            x, y = cx - math.cos(math.pi * t) * 26 * side, cy + side * (3 + math.sin(math.pi * t) * 14)
            d.polygon([(x - 1.5, y), (x + 1.5, y), (x, y - side * 4)], fill=(200, 200, 210, 255))
    d.ellipse((cx - 7, cy - 4, cx + 7, cy + 4), fill=VENOM + (255,))
    d.ellipse((cx - 2, cy - 4, cx + 2, cy + 4), fill=NIGHT + (255,))
    d.ellipse((cx - 30, cy - 2, cx - 26, cy + 2), fill=BRASS + (255,))
    d.ellipse((cx + 26, cy - 2, cx + 30, cy + 2), fill=BRASS + (255,))


def main():
    for name, img in marks().items():
        g.save(img, f"textures/entity/trap/mark_{name}.png")
    for name, (colours, seed) in FACES.items():
        g.save(pk.face(pk.ramp(*colours), seed), f"textures/entity/trap/{name}.png")
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    hide = [(22, 16, 18), (46, 34, 34), (70, 52, 48), (96, 74, 64)]
    tex = ck.codex_texture(hide, BRASS, BRASS_DARK, VENOM, _cover, 3201)
    ck.write_book("trappers_codex", ck.codex_icon((22, 16, 18), (60, 44, 42), (84, 64, 58), BRASS, BRASS_DARK, TOXIC), tex)
    ck.write_ring("trap", ck.ring((30, 20, 20), BRASS, (240, 210, 140), BRASS_DARK, VENOM, TOXIC))


if __name__ == "__main__":
    main()
