#!/usr/bin/env python3
"""Chronomancy's art: the spell icons, the Codex of Chronomancy (bronze covers, a gold clock dial in concentric circles, an
amber gem) and its affinity ring, in Time Loop's colours: gold, amber, orange, cream. (Its spells are drawn from plain
strokes of light and the clock's face of cosmos_assets.py.)
Called by gen_assets.py (run that one, or this file alone). Original art, drawn here.
"""
import math

import codex_kit as ck
import gen_assets as g

GOLD = (255, 215, 122)
PALE = (255, 231, 194)
BRONZE = (232, 128, 40)
DARK_BRONZE = (96, 58, 28)
EMBER = (255, 158, 48)
BG = (52, 28, 12)
NIGHT = (6, 6, 10)


# ---------------------------------------------------------------- icons

def _icon(draw):
    return ck.icon(draw, BG, NIGHT)


def _dial(d, S, cx, cy, r, colour):
    d.ellipse(((cx - r) * S, (cy - r) * S, (cx + r) * S, (cy + r) * S), outline=ck.a(colour), width=max(1, S // 16))
    for k in range(12):
        a = k * math.pi / 6
        d.point(((cx + math.cos(a) * r * .8) * S, (cy + math.sin(a) * r * .8) * S), fill=ck.a(PALE))


def chronos_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .65 * S, .35 * S, EMBER, .7)
        d.ellipse((.1 * S, .5 * S, .9 * S, .86 * S), outline=ck.a(GOLD), width=max(1, S // 16))
        d.ellipse((.25 * S, .58 * S, .75 * S, .78 * S), outline=ck.a(BRONZE), width=1)
        d.line((.5 * S, .68 * S, .66 * S, .62 * S), fill=ck.a(PALE), width=1)
        d.polygon([(.4 * S, .1 * S), (.6 * S, .1 * S), (.5 * S, .3 * S)], fill=ck.a(GOLD))
        d.polygon([(.4 * S, .5 * S), (.6 * S, .5 * S), (.5 * S, .3 * S)], outline=ck.a(GOLD))
    return _icon(draw)


def tempus_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .3 * S, GOLD, .7)
        _dial(d, S, .5, .5, .38, GOLD)
        d.line((.5 * S, .5 * S, .5 * S, .18 * S), fill=ck.a(PALE), width=max(1, S // 20))
        d.line((.5 * S, .5 * S, .74 * S, .5 * S), fill=ck.a(EMBER), width=1)
        for k in range(3):
            d.line(((.04 + k * .06) * S, (.6 + k * .08) * S, (.2 + k * .06) * S, (.6 + k * .08) * S), fill=ck.a(EMBER), width=1)
    return _icon(draw)


def ruptura_icon():
    def draw(d, img, S):
        g.glow_spot(img, .5 * S, .5 * S, .35 * S, EMBER, .9)
        pts = [(.5, .05), (.44, .25), (.56, .4), (.42, .6), (.55, .75), (.48, .95)]
        d.line([(x * S, y * S) for x, y in pts], fill=ck.a(PALE), width=max(1, S // 16))
        for r in (.25, .38):
            d.arc(((.5 - r) * S, (.5 - r) * S, (.5 + r) * S, (.5 + r) * S), -60, 60, fill=ck.a(GOLD), width=1)
    return _icon(draw)


def vestigium_icon():
    def draw(d, img, S):
        for k, (x, a) in enumerate(((.25, 90), (.42, 150), (.6, 255))):
            col = tuple(int(c * a / 255) for c in EMBER) if k < 2 else GOLD
            d.ellipse(((x - .06) * S, .18 * S, (x + .06) * S, .3 * S), fill=ck.a(col))
            d.polygon([((x - .1) * S, .85 * S), (x * S, .32 * S), ((x + .1) * S, .85 * S)], fill=ck.a(col))
    return _icon(draw)


ICONS = (("chronos", chronos_icon), ("tempus", tempus_icon), ("ruptura", ruptura_icon), ("vestigium", vestigium_icon))


def _cover(d, img, W, H):
    # A gold clock dial in concentric circles, its hands, an amber heart; bronze corners
    cx, cy = W / 2, H / 2
    for r, col in ((14, GOLD), (11, BRONZE), (8, GOLD)):
        d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=col + (255,), width=1)
    for k in range(12):
        a = k * math.pi / 6
        d.point((cx + math.cos(a) * 12.5, cy + math.sin(a) * 12.5), fill=PALE + (255,))
    d.line((cx, cy, cx, cy - 7), fill=PALE + (255,), width=1)
    d.line((cx, cy, cx + 5, cy), fill=PALE + (255,), width=1)
    d.ellipse((cx - 1.5, cy - 1.5, cx + 1.5, cy + 1.5), fill=EMBER + (255,))
    for x, y in ((8, 8), (W - 9, 8), (8, H - 9), (W - 9, H - 9)):
        d.ellipse((x - 2, y - 2, x + 2, y + 2), outline=BRONZE + (255,), width=1)


def main():
    for name, fn in ICONS:
        g.save(fn(), f"textures/gui/spell_icons/{name}.png")
    hide = [(30, 18, 8), (60, 38, 18), (96, 62, 30), (140, 92, 48)]
    tex = ck.codex_texture(hide, GOLD, DARK_BRONZE, EMBER, _cover, 7410)
    ck.write_book("chronomancy_codex", ck.codex_icon((40, 24, 10), (96, 62, 30), (150, 100, 50), GOLD, DARK_BRONZE, EMBER), tex)
    ck.write_ring("chronomancy", ck.ring((40, 24, 10), BRONZE, GOLD, DARK_BRONZE, EMBER, PALE))


if __name__ == "__main__":
    main()
