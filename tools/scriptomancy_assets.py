#!/usr/bin/env python3
"""Scriptomancy's art: the spell icons (letters of light given a body), the Codex of Scriptomancy (ivory covers, gold
fittings, a quill through a circle of ancient characters, a violet gem) and its affinity ring. Its letters in the game
are the game's own font, drawn in light.
Called by gen_assets.py (run that one, or this file alone). Original art, drawn here (the colours after the user's
moodboard: luminous white, gold, violet and electric blue; the shapes are this file's own). The letters are set in the
DejaVu Serif font (free licence) found on the machine that runs this.
"""
import math

from PIL import ImageFont

import codex_kit as ck
import gen_assets as g

WHITE = (244, 248, 255)
GOLD = (242, 199, 92)
VIOLET = (160, 112, 255)
BLUE = (79, 168, 255)
IVORY = (232, 222, 196)
BG = (14, 10, 24)
NIGHT = (4, 3, 10)
FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf"


def _icon(draw):
    return ck.icon(draw, BG, NIGHT)


def _letters(d, S, text, pts, colours, size):
    font = ImageFont.truetype(FONT, max(5, int(S * size)))
    for i, (x, y) in enumerate(pts):
        d.text((x * S, y * S), text[i % len(text)], font=font, fill=ck.a(colours[i % len(colours)]), anchor="mm")


def verbum_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .35 * S, BLUE, .6)
        pts = [(.2 + t * .62, .82 - t * .64) for t in [i / 7 for i in range(8)]]
        _letters(d, S, "CREARE", pts, [WHITE, GOLD], .2)
        d.line((.18 * S, .66 * S, .36 * S, .84 * S), fill=ck.a(GOLD), width=max(1, S // 16))
    return _icon(draw)


def vinculum_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .3 * S, VIOLET, .6)
        pts = [(.5 + .3 * math.cos(t * 4.5), .12 + t * .76 / 3.2) for t in [i * .4 for i in range(9)]]
        _letters(d, S, "NONMOVERE", pts, [GOLD, VIOLET, BLUE], .18)
    return _icon(draw)


def detonatio_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .3 * S, WHITE, .9)
        pts = [(.5 + .34 * math.cos(k * math.pi / 4), .5 + .34 * math.sin(k * math.pi / 4)) for k in range(8)]
        _letters(d, S, "RUPTURA!", pts, [WHITE, GOLD, VIOLET, BLUE], .18)
    return _icon(draw)


def penetratio_icon():
    def draw(d, img, S):
        g.glow_spot(img, .78 * S, .22 * S, .25 * S, BLUE, .8)
        d.polygon([(.1 * S, .9 * S), (.26 * S, .7 * S), (.88 * S, .12 * S), (.3 * S, .74 * S)], fill=ck.a(VIOLET))
        pts = [(.2 + t * .6, .8 - t * .6) for t in [i / 5 for i in range(6)]]
        _letters(d, S, "TRANSF", pts, [WHITE], .14)
    return _icon(draw)


ICONS = (("verbum", verbum_icon), ("vinculum", vinculum_icon), ("detonatio", detonatio_icon), ("penetratio", penetratio_icon))


def _cover(d, img, W, H):
    # A circle of ancient characters, a quill through it, gold corners
    cx, cy = W / 2, H / 2
    d.ellipse((cx - 13, cy - 13, cx + 13, cy + 13), outline=GOLD + (255,), width=1)
    for k in range(16):
        a = k * math.pi / 8
        x, y = cx + math.cos(a) * 10.5, cy + math.sin(a) * 10.5
        d.rectangle((x - .5, y - 1, x + .5, y + 1), fill=VIOLET + (255,))
    d.line((cx - 12, cy + 14, cx + 12, cy - 14), fill=WHITE + (255,), width=2)
    d.polygon([(cx + 12, cy - 14), (cx + 4, cy - 8), (cx + 8, cy - 4)], fill=BLUE + (255,))
    for x, y in ((8, 8), (W - 9, 8), (8, H - 9), (W - 9, H - 9)):
        d.ellipse((x - 2, y - 2, x + 2, y + 2), outline=GOLD + (255,), width=1)


def main():
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    hide = [(150, 136, 110), (190, 176, 148), (220, 208, 180), (240, 232, 210)]
    tex = ck.codex_texture(hide, GOLD, (150, 104, 36), VIOLET, _cover, 7510)
    ck.write_book("scriptomancy_codex", ck.codex_icon((170, 156, 128), (210, 198, 170), IVORY, GOLD, (150, 104, 36), VIOLET), tex)
    ck.write_ring("scriptomancy", ck.ring((40, 30, 60), GOLD, WHITE, (150, 104, 36), VIOLET, BLUE))


if __name__ == "__main__":
    main()
