#!/usr/bin/env python3
"""The metals other spells' scenes still draw with (once Clockwork Magic's, which is gone): brushed brass, blued steel and
oiled canvas (client/render/clockwork/ClockMesh).

Called by gen_assets.py (run that one). Original art, drawn here from noise and strokes.
"""
import numpy as np
from PIL import ImageDraw

import gen_assets as g
from water_assets import _tnoise, _rgba, _ramp

BRASS = (222, 170, 80)
BRASS_LIGHT = (255, 228, 152)
BRASS_DARK = (118, 76, 30)
STEEL = (112, 120, 134)
STEEL_LIGHT = (186, 196, 210)
STEEL_DARK = (38, 42, 52)


# ------------------------------------------------------------------------------------------------- the metals

def _brushed(seed, stops, S=64):
    """S x S, tiling: metal brushed along U, with broad soft sheen and fine streaks."""
    broad = _tnoise(S, S, (4, 4), seed)
    streak = _tnoise(S, S, (2, 32), seed + 1)
    fine = _tnoise(S, S, (4, 64), seed + 2)
    t = np.clip(.18 + .55 * broad + .3 * (streak - .5) + .15 * (fine - .5), 0, 1)
    return _ramp(t, stops)


def brass_texture():
    return _rgba(_brushed(1801, [BRASS_DARK, (176, 120, 46), BRASS, (242, 202, 112), BRASS_LIGHT]), np.full((64, 64), 255.0))


def steel_texture():
    return _rgba(_brushed(1821, [STEEL_DARK, (66, 74, 90), STEEL, (150, 160, 178), STEEL_LIGHT]), np.full((64, 64), 255.0))


def canvas_texture():
    """64 x 64, tiling: oiled canvas in long gores (U round the envelope), a stitched seam between each."""
    S = 64
    weave = _tnoise(S, S, (32, 32), 1861) * .5 + _tnoise(S, S, (6, 6), 1862) * .5
    rgb = _ramp(np.clip(.3 + .5 * weave, 0, 1), [(150, 126, 90), (196, 174, 130), (224, 206, 162), (240, 228, 194)])
    img = _rgba(rgb, np.full((S, S), 255.0))
    d = ImageDraw.Draw(img)
    for x in (0, 32):
        d.line((x, 0, x, 63), fill=(110, 86, 56, 255))
        d.line((x + 1, 0, x + 1, 63), fill=(250, 238, 206, 255))
        for y in range(2, 64, 6):
            d.point((x + 3, y), fill=(120, 92, 60, 255))
    return img


def main():
    g.save(brass_texture(), "textures/entity/clockwork/brass.png")
    g.save(steel_texture(), "textures/entity/clockwork/steel.png")
    g.save(canvas_texture(), "textures/entity/clockwork/canvas.png")


if __name__ == "__main__":
    main()
