"""The addon's spell scrolls: Iron's Spells' own scroll, recoloured per school when the game loads.

Iron's license forbids reusing its assets, so no scroll picture ships with the addon. Instead the block atlas gets a
"paletted_permutations" source (the way armor trims are coloured): the game itself recolours Iron's
irons_spellbooks:item/scroll into irons_spellbooks:item/scroll_arcanes_<school>, swapping each of its eleven colours
(KEY) for the school's (PALETTES). Only those colours ship with the addon. Called from gen_assets.main().
"""
import json
import os

from PIL import Image

import gen_assets as g

ASSETS = os.path.join(g.ROOT, "..")

#: The eleven colours of Iron's scroll, in the order the palettes follow: the paper (mid, light, highlight, shadow,
#: mid-dark), the writing (bright, mid, dark) and the rod ends (light, mid, dark).
KEY = ["b2a684", "dad2bc", "ebebeb", "847651", "968b6c", "524b39", "423c2d", "393325", "7c4b34", "5b3523", "492c1e"]

PALETTES = {
    # A sheet of gold leaf, the writing engraved in dark gold, white-gold rod ends
    "gold": ["d4a432", "e8bf48", "f8de78", "a87818", "bf8e25", "6b3e04", "5a3203", "472802", "fff6c8", "f4d060", "c08a1c"],
    # Charred paper, the writing glowing like embers
    "explosion": ["3d3330", "4a3e3a", "5c4d46", "241e1c", "302826", "ffd36a", "ff8a2a", "e0501a", "ffd36a", "ff8a2a", "c2401a"],
    # Old parchment written in violet ink
    "book": ["cdbb94", "e2d3ae", "f1e8cf", "a8936a", "b9a47a", "9a5cff", "7a3ee0", "5a28b0", "b88cff", "8a52e8", "5a28b0"],
    # Night-blue paper, the writing in sky-blue mana
    "errethys": ["1f3550", "27425f", "31526f", "142339", "1a2c44", "e6fbff", "87ceeb", "4fa3d8", "e6fbff", "87ceeb", "3d86c0"],
    # Tanned leather, steel rod ends
    "physical": ["8a5a36", "9c6a42", "b07c50", "5e3a20", "74492a", "f2dcc0", "d9b48a", "b88a5a", "e0e4e8", "a8b0b8", "6c757e"],
    # Grey stone, the runes glowing violet, silver rod ends
    "rune": ["6e6a64", "807b74", "948f87", "46433f", "5a5752", "f2e6ff", "b57bff", "7a3fd8", "e6eaee", "b2b9c1", "737b85"],
    # Ivory paper, the writing in three of the six inks (flame, tide, gale), gold rod ends
    "glyph": ["d9cfb2", "ebe3cb", "f8f4e8", "a89d80", "c0b597", "ff8a3a", "3f9bff", "4fd49a", "ffe08a", "d8a840", "9a6c1c"],
    # Pale ledger paper, the writing in cyan soul ink, silver rod ends
    "token": ["a9c4cc", "c4dce2", "e2f1f4", "7d98a1", "92afb8", "4fe4ff", "1aa9d6", "0e6f96", "e6f6fa", "a8d4de", "5f8e9a"],
    # A sheet of green copper foil, the writing in rust, bright copper rod ends
    "verdigris": ["5fa88a", "74bf9f", "9ad8bc", "3d7a62", "4e8f74", "d8814a", "a0451e", "6a2a10", "f6b278", "d8814a", "8a4a22"],
    # Grey stone paper, the writing in moss green, stone brick rod ends
    "wall": ["8e8d8e", "a3a2a3", "bcbbbc", "626162", "777677", "9cc05a", "5c7834", "3a4e20", "c9c8c9", "8a898a", "4e4d4e"],
    # Deep violet paper, the writing in ruby, gold rod ends
    "gem": ["5a3a78", "6e4a90", "8a64aa", "3a2450", "4a3064", "e01848", "a01034", "60081c", "f2c33c", "c4961e", "7a5a10"],
    # Night-blue paper sown with stars, the writing in the TVA's orange, bronze rod ends
    "cosmos": ["1c1f4a", "252a5e", "2f3672", "121433", "181b40", "ffe7c2", "ff8a1e", "c85a10", "ffb347", "b8702a", "5c3416"],
    # Ivory paper like old bone, the writing in crimson marrow, bone rod ends
    "bone": ["d6caa9", "e4dabf", "f2ecdc", "a39678", "b8ac8d", "e0283c", "a8142a", "640a18", "f4eedf", "cfc3a4", "857a5e"],
    # Birch bark paper, the writing in leaf green, oak rod ends
    "wood": ["d9c9a3", "e8dcbc", "f5efdc", "a8936a", "bfac83", "8fd14f", "4f9a2a", "2c5a16", "c8955a", "9a6b3c", "5e3e20"],
    # Pale sea-foam paper, the writing in deep sea blue, pearl rod ends
    "water": ["bfe4ef", "d2eef6", "e8f8fc", "8cc0d2", "a6d2e2", "2e9fe0", "1f6fb8", "0e3a66", "f4f1ea", "cfcac0", "8e887c"],
    # Smoke-blackened paper, the writing in fire orange, brass rod ends
    "starfire": ["4a3a34", "5c4840", "76605a", "2e2420", "3c2e2a", "ff9a3a", "f0401c", "7e1206", "e6bc72", "c4964a", "7a5a26"],
    "wind": ["d6ece6", "e6f6f2", "f4fcfa", "a8cdc4", "bfdcd6", "9ee8cf", "46b09c", "1e5c58", "f4f1ea", "cfcac0", "8e887c"],
    # Sculk-dark paper, the writing in the deep dark's cyan, bone rod ends
    # Blush paper, the writing in deep rose, jade rod ends
    "lotus": ["f2d8e4", "f8e6ee", "fff4f8", "d4b0c2", "e4c4d4", "f58ac0", "c8467e", "6e1e44", "7fd6b0", "3f9a72", "1f5a40"],
    # Night-blue paper, the writing in aurora green, silver rod ends
    "aurora": ["1c2a5a", "24346a", "2e4280", "141e44", "18244e", "6cf5c2", "3fc8a0", "1e6a5a", "e6eef8", "aab8cc", "6a7890"],
    # Brass-tinted parchment, the writing in the cores' blue, brass rod ends
    # Rose-cream paper, the writing in plum and rose, gold rod ends
    # Ivory paper, the writing in emerald, gold rod ends
    "mend": ["f0ecdc", "f6f2e6", "fffcf2", "d6ceb2", "e6dfc8", "52d68e", "1f9a5a", "0c5030", "ffe8a0", "e0b050", "8a6018"],
    # Dark hide-brown paper, the writing in poison green, brass rod ends
    "trap": ["5a4640", "66504a", "745e56", "463630", "503e38", "a0ff60", "4ec040", "1e6a1e", "f0d890", "d6aa50", "785624"],
    # Pale lavender paper, the writing in deep violet, silver rod ends
    "gale": ["e8e0f4", "f0eafa", "faf6ff", "cbbfe0", "dad0ec", "c9a8ff", "8a64d8", "3c2470", "f4f0fa", "c8c0dc", "7a6c9a"],
    # Ivory paper, the writing in crimson, gold rod ends
    "rings": ["f2e6d2", "f8eedc", "fffaf0", "d6c4a6", "e6d6ba", "ff6a4a", "c8321e", "6e1610", "ffd27a", "e0a040", "8a5a14"],
    # Black paper, the writing in a prism's colours, silver rod ends
    "other": ["1a1a22", "22222c", "2c2c38", "121218", "16161e", "ff6ad5", "8a5cff", "3ad7ff", "f4f4ff", "c8c8dc", "7a7a96"],
    # Jade paper, the writing in violet, silver rod ends
    "spirit_fists": ["cfeee0", "dcf5ea", "eefcf6", "a8d8c2", "bce4d2", "9a4dff", "6a2ad0", "2c1060", "dce2f5", "a8b0cc", "6e76a0"],
    # Soot-grey paper stained red, the writing in blood red, blackened iron rod ends
    "polluted": ["5a4a4c", "6a5658", "7c6668", "3e3234", "4c3e40", "ff3a48", "c81e2c", "640a14", "b0a8ac", "787074", "3e383c"],
    # Dark blood-red paper, the writing in toxic green, bronze rod ends
    "claws": ["6a1a22", "7c222c", "8e2c36", "4e1018", "5c161e", "c8ff60", "8cd83a", "3e6a14", "c8a070", "9a7848", "5c4422"],
    # Black-violet paper, the writing in magenta, iron rod ends
    "obsidian": ["2a1838", "342044", "402a52", "1c1026", "241430", "ff5ab8", "d02890", "6a0c48", "a09aa8", "6e6878", "3c3844"],
    # Black paper, the writing in gold, gold rod ends
    "arithmancy": ["1c1812", "26201a", "302a20", "12100c", "18140e", "fff1c8", "f2c75c", "96682a", "f2c75c", "c8963c", "7a5820"],
    # Pale parchment, the writing in pale blue and gold, bronze rod ends
    "chronomancy": ["e8dcc0", "f0e6cc", "f8f0dc", "cfc0a0", "dccfb0", "9fd8f0", "5aa8d0", "2a5878", "c88a48", "b0703a", "603a1c"],
    # Ivory paper, the writing in violet and electric blue, gold rod ends
    "scriptomancy": ["ece4d0", "f4eedc", "fcf8ec", "d8ccb0", "e4dac0", "a070ff", "4fa8ff", "3a2a80", "f2c75c", "c8963c", "7a5820"],
    # Dark flesh-coloured paper veined in red, the writing in blood red and bone, bone rod ends
    "alphard": ["5c2a30", "6a3238", "7a3c42", "441c22", "50242a", "ff4a5a", "c82838", "5a0a14", "e2d4b8", "b0a080", "6e5a40"],
    # Paper black as the void, the writing in starlight, silver rod ends
    "umbra": ["12142a", "181b36", "20244a", "0a0b1a", "0e1022", "f0f6ff", "a8c0ff", "4a5a9a", "dee6f4", "9aa4c0", "545c7c"],
    # Wine-dark paper, the writing in violet light and gold, brass rod ends
    "steam": ["4a2430", "582c38", "683642", "381a24", "421f2a", "e6c8ff", "a55cff", "4a1c86", "f0be62", "c8923c", "6e4618"],
    "magnet": ["4a1c26", "58222e", "6a2c3a", "30121a", "3c1820", "ffd2c8", "ff4a62", "7a1428", "c8ccd6", "8a90a0", "4a4e5c"],
    # Paper the blue-black of deep sleep, the writing in lilac light, tarnished silver rod ends
    "teleport": ["221644", "2e1e5c", "3c2a76", "160e2e", "1c1238", "ffe2fb", "d08cff", "5a34a8", "cabcf0", "9484c0", "56448a"],
    # Paper white with frost, the writing in cyan, silver rod ends
    "frost": ["c4dcec", "d8ebf6", "eef8fd", "9cbcd2", "b2cee0", "1c8cd0", "56c4f4", "0e3c6e", "eaf4fa", "b4c8d8", "6a849c"],
    # Paper grey as ash, the writing in spectral blue, black iron rod ends
    "vigil": ["7c7c90", "9292a6", "acacc0", "5c5c72", "6c6c80", "dcecff", "78a8ff", "2a2a6a", "7c7e94", "4e5066", "26283a"],
    "nightmare": ["1e1630", "281e40", "342852", "130d20", "191228", "e8deff", "b096ff", "4a3490", "c4bcdc", "9288b4", "544a76"],
    # Clay-brown paper, the writing in amber, granite rod ends
    "terra": ["b08a64", "c09a72", "d2b08a", "8e6c4c", "a07c58", "ffd070", "d88a28", "5a3010", "d8b8a4", "a07c6c", "5c4238"],
}


def _strip(colors):
    img = Image.new("RGBA", (len(colors), 1))
    for i, c in enumerate(colors):
        img.putpixel((i, 0), (int(c[0:2], 16), int(c[2:4], 16), int(c[4:6], 16), 255))
    return img


def recolour(base, school):
    """What the game makes of Iron's scroll for a school (for previews: the game does it itself)."""
    mapping = {tuple(int(k[i:i + 2], 16) for i in (0, 2, 4)): tuple(int(v[i:i + 2], 16) for i in (0, 2, 4))
               for k, v in zip(KEY, PALETTES[school])}
    out = base.convert("RGBA").copy()
    for y in range(out.height):
        for x in range(out.width):
            r, gr, b, a = out.getpixel((x, y))
            if a and (r, gr, b) in mapping:
                out.putpixel((x, y), mapping[(r, gr, b)] + (a,))
    return out


def main():
    g.save(_strip(KEY), "textures/item/scroll_palettes/key.png")
    for school, colors in PALETTES.items():
        assert len(colors) == len(KEY), school
        g.save(_strip(colors), "textures/item/scroll_palettes/%s.png" % school)
        g.write_json("models/item/scroll_%s.json" % school,
                     {"parent": "item/generated", "textures": {"layer0": "irons_spellbooks:item/scroll_arcanes_%s" % school}})
    path = os.path.join(ASSETS, "minecraft", "atlases", "blocks.json")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump({"sources": [{
            "type": "paletted_permutations",
            "textures": ["irons_spellbooks:item/scroll"],
            "palette_key": "arcanes_oublies:item/scroll_palettes/key",
            "permutations": {"arcanes_" + s: "arcanes_oublies:item/scroll_palettes/" + s for s in PALETTES},
        }]}, f, indent=2)
        f.write("\n")
    print("wrote", os.path.relpath(path))
