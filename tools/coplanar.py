"""Keeps the cubes of a model off one another's faces.

Two cubes of the same part with a face on the same plane, facing the same way and overlapping, flicker in game (the
depth buffer cannot tell which is in front: "z-fighting"). separate() goes through each part's cubes in order and grows
a later cube by a hundredth of a pixel or so (as many times as needed) until none of its faces lies on an earlier
cube's face. The growth (vanilla CubeDeformation) moves the faces, not the texture.
"""

EPS = 1e-4
STEP = .012


def _box(c):
    g = c.get("grow", 0.0) or 0.0
    g = g if isinstance(g, (tuple, list)) else (g, g, g)
    lo = [c["origin"][i] - g[i] for i in range(3)]
    hi = [c["origin"][i] + c["size"][i] + g[i] for i in range(3)]
    return lo, hi


def _fights(a, b):
    la, ha = _box(a)
    lb, hb = _box(b)
    for ax in range(3):
        others = [i for i in range(3) if i != ax]
        if not all(min(ha[i], hb[i]) - max(la[i], lb[i]) > EPS for i in others):
            continue
        if abs(la[ax] - lb[ax]) < EPS or abs(ha[ax] - hb[ax]) < EPS:
            return True
    return False


def check_keys(cubes):
    """Each cube's key names its place on the skin: two cubes of different sizes under one key would share a place that
    fits only one of them (the other shows the wrong texels, or none)."""
    sizes = {}
    for part, lst in cubes.items():
        for c in lst:
            size = tuple(c["size"])
            if sizes.setdefault(c["key"], (size, part))[0] != size:
                raise ValueError(f"cube key {c['key']!r} is used for {sizes[c['key']][1]} {sizes[c['key']][0]} and {part} {size}")


def separate(cubes):
    """Grows, in place, the cubes of {part: [cube]} that would flicker against an earlier cube of their part (and checks
    no key is shared by cubes of different sizes)."""
    check_keys(cubes)
    for lst in cubes.values():
        for j, c in enumerate(lst):
            for _ in range(12):
                if not any(_fights(c, lst[i]) for i in range(j)):
                    break
                g = c.get("grow", 0.0) or 0.0
                if isinstance(g, (tuple, list)):
                    c["grow"] = tuple(v + STEP for v in g)
                else:
                    c["grow"] = round(g + STEP, 4)
    return cubes
