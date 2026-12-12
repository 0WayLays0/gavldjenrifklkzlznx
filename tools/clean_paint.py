#!/usr/bin/env python3
"""Clean painted shading for the creatures' generated skins, in place of random speckle: each face a flat colour, lit
from above (a bright rim along its top edge, a soft fall to a darker bottom edge, its sides a little darker so the
part reads round), tops lighter, undersides darker. The painters give the flat colour of a texel; this gives it its
light from where the texel sits on its face (column i of w, row j of h).

Used by the paint_texture of umbrelin_fighter_assets.py, umbrelin_protector_assets.py and ozmek_assets.py.
"""


def mix(a, b, k):
    k = max(0.0, min(1.0, k))
    return tuple(int(round(x + (y - x) * k)) for x, y in zip(a, b))


def light(c, k):
    return mix(c, (255, 255, 255), k)


def dark(c, k):
    return mix(c, (0, 0, 0), k)


def bevel(c, face, i, j, w, h, strength=1.0):
    """The flat colour {@code c} of texel (i, j) on a face w x h texels, lit."""
    k = strength
    if face == "top":
        rim = i in (0, w - 1) or j in (0, h - 1)
        return light(c, (.16 if rim else .24) * k)
    if face == "bottom":
        return dark(c, .42 * k)
    f = j / (h - 1) if h > 1 else .5
    if j == 0 and h > 2:
        out = light(c, .30 * k)
    elif j == h - 1 and h > 2:
        out = dark(c, .34 * k)
    elif f < .45:
        out = light(c, (.12 - f * .2) * k)
    else:
        out = dark(c, (f - .45) * .32 * k)
    if w > 2 and i in (0, w - 1):
        out = dark(out, .10 * k)
    if face == "back":
        out = dark(out, .08 * k)
    return out
