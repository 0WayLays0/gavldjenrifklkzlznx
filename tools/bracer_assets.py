#!/usr/bin/env python3
"""The staff's bracer: a small rugged casing strapped to the back of the forearm, no screen but a lens. ORIGINAL model and texture (INSPIRED by the two pictures it was
asked with: a field terminal with knobs, keys and an antenna; a wrist device whose panes unfold).
"""
import os

import numpy as np
from PIL import Image

import gen_assets as g

#: Each stuff: its cell in the texture (8 x 8 pixels), its colour.
STUFF = {"dark": (0, (34, 31, 44)), "case": (1, (74, 69, 94)), "light": (2, (128, 122, 152)), "strap": (3, (26, 24, 32)),
         "lens": (4, (120, 224, 255)), "core": (8, (232, 252, 255)), "keys": (5, (48, 45, 62)), "dial": (6, (168, 160, 192)), "gauge": (7, (214, 206, 236))}


def texture():
    rng = np.random.default_rng(4471)
    a = np.zeros((32, 32, 4), np.uint8)
    a[..., 3] = 255
    for name, (i, c) in STUFF.items():
        x, y = 8 * (i % 4), 8 * (i // 4)
        cell = np.array(c, float) * (1 + .05 * rng.standard_normal((8, 8, 1)))
        if name in ("case", "light", "dark"):
            cell[0] *= 1.28
            cell[:, 0] *= 1.14
            cell[-1] *= .74
            cell[:, -1] *= .84
        if name == "strap":
            cell[::2] *= 1.25
        if name == "keys":
            cell[1:7, 1:7] *= 1.55
            cell[3, 2:6] = (206, 200, 230)
        if name == "dial":
            cell[:, ::2] *= .62
        if name == "gauge":
            cell[:] = (22, 20, 30)
            for k in range(8):
                cell[1 if 1 < k < 6 else 2 if k in (1, 6) else 4, k] = c
            cell[5, 4] = cell[4, 4] = cell[3, 5] = (255, 120, 150)
        if name == "lens":
            yy, xx = np.mgrid[0:8, 0:8] - 3.5
            cell *= np.clip(1.35 - .10 * np.hypot(xx, yy)[..., None], .7, 1.4) * (1 + .16 * np.sign(xx * yy)[..., None])
        a[y:y + 8, x:x + 8, :3] = np.clip(cell, 0, 255)
    return Image.fromarray(a)


def box(a, b, stuff, **faces):
    i = STUFF[stuff][0]
    out = {}
    for side in ("north", "south", "east", "west", "up", "down"):
        j = STUFF[faces[side]][0] if side in faces else i
        u, v = 4 * (j % 4), 4 * (j // 4)
        out[side] = {"uv": [u, v, u + 4, v + 4], "texture": "#0"}
    return {"from": [round(x, 3) for x in a], "to": [round(x, 3) for x in b], "faces": out}


def lit(element):
    """It shines by itself, in the dark too."""
    return dict(element, neoforge_data={"block_light": 15, "sky_light": 15, "ambient_occlusion": False})


def model():
    """An arm goes up through the middle, 4 thick, its hand at the top; the casing is on its east side."""
    e = [box((5.8, 5.4, 5.8), (10.2, 6.5, 10.2), "strap"), box((5.8, 9.3, 5.8), (10.2, 10.4, 10.2), "strap"),
         box((10.1, 5.0, 6.3), (10.6, 10.9, 9.7), "dark"), box((10.5, 5.3, 6.6), (11.3, 10.6, 9.4), "case"),
         # The crystal the light comes out of, cut in two steps, in its collar
         box((11.25, 7.0, 7.15), (11.6, 8.7, 8.85), "light"), lit(box((11.55, 7.2, 7.35), (11.85, 8.5, 8.65), "lens")), lit(box((11.8, 7.5, 7.65), (12.15, 8.2, 8.35), "core")),
         # Two gauges, three keys
         box((11.25, 9.15, 6.85), (11.4, 10.2, 7.9), "case", east="gauge"), box((11.25, 9.35, 8.15), (11.38, 10.1, 8.9), "case", east="gauge")]
    e += [box((11.25, 5.6, 6.95 + .75 * k), (11.45, 6.35, 7.55 + .75 * k), "dark", east="keys") for k in range(3)]
    # Knobs on one side, a bar on the other, a stub of an antenna
    e += [box((10.7, 8.6, 9.35), (11.15, 9.3, 9.75), "dial"), box((10.7, 7.5, 9.35), (11.15, 8.2, 9.75), "dial"),
          box((10.55, 5.2, 6.05), (10.9, 5.6, 6.65), "light"), box((10.55, 9.0, 6.05), (10.9, 9.4, 6.65), "light"), box((10.55, 5.2, 5.95), (10.9, 9.4, 6.2), "light"),
          box((10.65, 10.5, 6.75), (11.0, 11.3, 7.1), "dark"), box((10.74, 11.3, 6.84), (10.91, 12.5, 7.01), "light"), box((10.68, 12.5, 6.78), (10.97, 12.7, 7.07), "dial")]
    turn = lambda r, t, s: {"rotation": r, "translation": t, "scale": [s] * 3}
    return {"credit": "tools/bracer_assets.py", "textures": {"0": "arcanes_oublies:item/overseer_bracer", "particle": "arcanes_oublies:item/overseer_bracer"}, "elements": e,
            "display": {"gui": turn([28, -58, -18], [-1.2, 0, 0], 1.75), "ground": turn([0, 0, 90], [0, 2, 0], .8), "fixed": turn([0, 90, 0], [0, 0, 0], 1.5),
                        "thirdperson_righthand": turn([0, 0, 0], [0, 2, 1], .9), "thirdperson_lefthand": turn([0, 0, 0], [0, 2, 1], .9),
                        "firstperson_righthand": turn([0, -70, 0], [0, 3, 0], .9), "firstperson_lefthand": turn([0, 70, 0], [0, 3, 0], .9)}}


def main():
    g.save(texture(), "textures/item/overseer_bracer.png")
    g.write_json("models/item/overseer_bracer.json", model())
    data = os.path.join(g.ROOT, "..", "..", "data")
    g.write_json(os.path.join(data, "curios", "tags", "item", "bracelet.json"), {"replace": False, "values": ["arcanes_oublies:overseer_bracer"]})
    g.write_json(os.path.join(data, "arcanes_oublies", "curios", "slots", "bracelet.json"), {"size": 1, "icon": "curios:slot/empty_bracelet_slot"})
    g.write_json(os.path.join(data, "arcanes_oublies", "curios", "entities", "overseer_bracer.json"), {"entities": ["minecraft:player"], "slots": ["bracelet"]})


if __name__ == "__main__":
    main()
