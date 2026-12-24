#!/usr/bin/env python3
"""Trades' art: the minigames' (metier_art.py), the Alembic and the Medical Table (station_assets.py: textures, models,
blockstates), the healers' items (medical_assets.py); and the two stations' loot tables and recipes.

Called by gen_assets.py (run that one). Pixel style, shaded in bands. Original art.
"""
import json
import os

import gen_assets as g

DATA = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "data", "arcanes_oublies")

def write_data(rel, data):
    path = os.path.join(DATA, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)
        f.write("\n")
    print("wrote", os.path.relpath(path))


def main():
    import metier_art
    metier_art.main()
    import station_assets
    station_assets.main()
    import medical_assets
    medical_assets.main()
    write_data("loot_table/blocks/alembic.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "entries": [{"type": "minecraft:item", "name": "arcanes_oublies:alembic"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    write_data("recipe/alembic.json", {
        "type": "minecraft:crafting_shaped", "category": "misc",
        "pattern": [" C ", "CGC", "BFB"],
        "key": {"C": {"item": "minecraft:copper_ingot"}, "G": {"item": "minecraft:glass_bottle"}, "B": {"item": "minecraft:bricks"},
                "F": {"item": "minecraft:furnace"}},
        "result": {"id": "arcanes_oublies:alembic", "count": 1}})
    write_data("loot_table/blocks/medical_table.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "entries": [{"type": "minecraft:item", "name": "arcanes_oublies:medical_table"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    write_data("recipe/medical_table.json", {
        "type": "minecraft:crafting_shaped", "category": "misc",
        "pattern": ["WRW", "PPP", "S S"],
        "key": {"W": {"item": "minecraft:white_wool"}, "R": {"item": "minecraft:red_dye"}, "P": {"tag": "minecraft:planks"},
                "S": {"item": "minecraft:stick"}},
        "result": {"id": "arcanes_oublies:medical_table", "count": 1}})


if __name__ == "__main__":
    main()
