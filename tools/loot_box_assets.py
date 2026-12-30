#!/usr/bin/env python3
"""The loot box (rp/lootbox): the game's own chest, drawn by its renderer; only the small red dot over it is ours. ORIGINAL."""
from PIL import Image

import gen_assets as g


def dot():
    img = Image.new("RGBA", (8, 8), (0, 0, 0, 0))
    rows = ["..dddd..", ".drrrrd.", "drwwrrrd", "drwrrrrd", "drrrrrsd", "drrrrssd", ".drrssd.", "..dddd.."]
    tone = {"d": (110, 8, 14), "r": (232, 34, 34), "w": (255, 150, 140), "s": (176, 18, 22)}
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                img.putpixel((x, y), tone[c] + (255,))
    return img


def main():
    g.save(dot(), "textures/entity/loot_dot.png")
    # Nothing of it is drawn with the ground: these only say what it breaks into, and how the item is held
    g.write_json("blockstates/loot_box.json", {"variants": {"": {"model": "minecraft:block/chest"}}})
    g.write_json("models/item/loot_box.json", {"parent": "minecraft:item/chest"})


if __name__ == "__main__":
    main()
