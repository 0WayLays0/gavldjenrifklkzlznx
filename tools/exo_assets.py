#!/usr/bin/env python3
"""The Arachnid Exoskeleton's art: the dark plate it is cut from (tinted anthracite, black or worn steel in game; its relief in
its alpha, as shaders/core/steam_metal reads it), its cables, the red light in its seams, its item. Called by gen_assets.py.
ORIGINAL design, INSPIRED by the brief and the mood of the pictures the user gave (long segmented legs, black metal, pistons,
red lights); nothing is copied from them.
"""
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import gen_assets as g
from alphard_assets import _tile_noise, _ramp
from steam_assets import NEUTRAL, _save

DIR = "textures/entity/exo/"


def plate(size=256, seed=8800):
    """Worn metal: broad shades, fine scratches, its edge rubbed bright, a panel line a little inside."""
    fine = np.asarray(Image.fromarray((_tile_noise(256, 40, seed, 3) * 255).astype(np.uint8)), float) / 255
    broad = _tile_noise(size, 4, seed + 1, 5)
    ys, xs = np.mgrid[0:size, 0:size] / (size - 1)
    edge = np.minimum(np.minimum(xs, 1 - xs), np.minimum(ys, 1 - ys))
    cuts = Image.new("L", (size, size), 0)
    d, rng = ImageDraw.Draw(cuts), np.random.default_rng(seed)
    for _ in range(46):
        x, y, a, l = rng.uniform(0, size), rng.uniform(0, size), rng.normal(1.2, .35), rng.uniform(8, 46)
        d.line([(x, y), (x + math.cos(a) * l, y + math.sin(a) * l)], fill=int(rng.uniform(70, 210)), width=1)
    cuts = np.asarray(cuts.filter(ImageFilter.GaussianBlur(.5)), float) / 255
    worn = np.exp(-edge / .024) * (.45 + .8 * fine)
    seam = np.exp(-((edge - .11) / .008) ** 2)
    t = np.clip(.46 + .30 * (broad - .4) + .07 * (fine - .5) + .50 * worn + .26 * cuts - .34 * seam, 0, 1)
    h = np.clip(.84 + .03 * (fine - .5) + .05 * cuts - .15 * seam, .60, 1)
    return _save(_ramp(t, NEUTRAL), h)


def cable(size=64):
    """A sheathed cable: rings of black rubber."""
    ys = np.arange(size, dtype=float)[:, None].repeat(size, 1)
    k = .5 + .5 * np.sin(ys * 2 * np.pi * 12 / size)
    return _save(np.dstack([20 + 22 * k, 21 + 23 * k, 25 + 28 * k]), .60 + .05 * k)


def light(size=64):
    """Red light: hot at its middle."""
    xs = np.abs(np.linspace(-1, 1, size))[None, :].repeat(size, 0)
    k = np.clip(1.2 - xs, 0, 1)[..., None]
    return _save(np.array([210, 14, 18]) * (1 - k) + np.array([255, 96, 74]) * k, np.full((size, size), .30))


def item():
    """The pack seen from behind, its six legs half open."""
    S = 512
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    out, dark, mid, edge, red = (10, 10, 14, 255), (38, 41, 49, 255), (74, 80, 92, 255), (168, 176, 190, 255), (255, 58, 48, 255)
    for s in (-1, 1):
        for hip, knee, ankle, tip in (((.10, .40), (.30, .08), (.45, .30), (.40, .52)), ((.12, .50), (.36, .30), (.47, .56), (.41, .78)), ((.10, .60), (.27, .52), (.36, .78), (.27, .97))):
            p = [((.5 + s * x) * S, y * S) for x, y in (hip, knee, ankle, tip)]
            for a, b, w in ((p[0], p[1], .075), (p[1], p[2], .062)):
                d.line([a, b], fill=out, width=int((w + .035) * S))
                d.line([a, b], fill=mid, width=int(w * S))
                d.line([(a[0], a[1] + .012 * S), (b[0], b[1] + .012 * S)], fill=dark, width=int(w * .45 * S))
            dx, dy = p[3][0] - p[2][0], p[3][1] - p[2][1]
            l = math.hypot(dx, dy)
            nx, ny = -dy / l * .035 * S, dx / l * .035 * S
            d.polygon([(p[2][0] + nx * 1.5, p[2][1] + ny * 1.5), (p[3][0], p[3][1] + .015 * S), (p[2][0] - nx * 1.5, p[2][1] - ny * 1.5)], fill=out)
            d.polygon([(p[2][0] + nx, p[2][1] + ny), p[3], (p[2][0] - nx, p[2][1] - ny)], fill=edge)
            for q in p[1:3]:
                d.ellipse((q[0] - .05 * S, q[1] - .05 * S, q[0] + .05 * S, q[1] + .05 * S), fill=dark, outline=out, width=int(.014 * S))
                d.ellipse((q[0] - .018 * S, q[1] - .018 * S, q[0] + .018 * S, q[1] + .018 * S), fill=red)
    d.polygon([(x * S, y * S) for x, y in ((.5, .24), (.66, .36), (.68, .56), (.5, .78), (.32, .56), (.34, .36))], fill=dark, outline=out, width=int(.022 * S))
    d.polygon([(x * S, y * S) for x, y in ((.5, .29), (.60, .38), (.5, .47), (.40, .38))], fill=mid)
    d.rounded_rectangle((.475 * S, .42 * S, .525 * S, .60 * S), int(.02 * S), fill=red, outline=out, width=int(.010 * S))
    return im.resize((64, 64), Image.LANCZOS)


def main():
    g.save(plate(), DIR + "plate.png")
    g.save(cable(), DIR + "cable.png")
    g.save(light(), DIR + "light.png")
    g.save(item(), "textures/item/arachnid_exoskeleton.png")
    data = os.path.join("..", "..", "data")
    i = lambda name: {"item": "minecraft:" + name}
    g.write_json(os.path.join(data, "arcanes_oublies", "recipe", "arachnid_exoskeleton.json"), {
        "type": "minecraft:crafting_shaped", "category": "equipment", "pattern": ["BPB", "NEN", "BRB"],
        "key": {"B": i("iron_block"), "P": i("piston"), "N": i("netherite_scrap"), "E": i("fermented_spider_eye"), "R": i("redstone_block")},
        "result": {"id": "arcanes_oublies:arachnid_exoskeleton", "count": 1}})
    # Where it is worn: Curios' belt, that players are given
    g.write_json(os.path.join(data, "curios", "tags", "item", "belt.json"), {"replace": False, "values": ["arcanes_oublies:arachnid_exoskeleton"]})
    g.write_json(os.path.join(data, "arcanes_oublies", "curios", "slots", "belt.json"), {"size": 1, "icon": "curios:slot/empty_belt_slot"})
    g.write_json(os.path.join(data, "arcanes_oublies", "curios", "entities", "exoskeleton.json"), {"entities": ["minecraft:player"], "slots": ["belt"]})
    g.write_json("models/item/arachnid_exoskeleton.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "arcanes_oublies:item/arachnid_exoskeleton"}})


if __name__ == "__main__":
    main()
