#!/usr/bin/env python3
"""The Nether's ore veins: how big and how common they are, and which ores each biome favours.

  python -I tools/ores/veins.py    write them into the mod's worldgen data. Do this after changing a number here

measure.py counts what they come to in generated chunks.
"""
import json
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
MOD = "superawesomecraft"

# Blocks of ore in a vein, from and to. Nether Gold Ore only drops nuggets, about 4 to a block, so its veins are twice as big.
BLOCKS = {"coal": (40, 70), "iron": (30, 50), "copper": (40, 70), "redstone": (24, 40), "lapis": (16, 28), "diamond": (8, 14), "gold": (70, 110)}

# One chunk in this many tries for a vein. About half find no good spot, so one chunk in 8 gets one.
CHUNKS_PER_VEIN = 4

# How often each ore is picked when a vein generates. Gold is only in the wastes, so vanilla's amount stays as it is elsewhere.
BIOMES = {
    "basalt_deltas": {"diamond": 30, "coal": 2, "iron": 2, "copper": 2, "redstone": 2, "lapis": 2},
    "crimson_forest": {"iron": 11, "redstone": 11, "coal": 2, "copper": 2, "lapis": 2, "diamond": 1},
    "warped_forest": {"copper": 11, "lapis": 11, "coal": 2, "iron": 2, "redstone": 2, "diamond": 1},
    "soul_sand_valley": {"coal": 27, "iron": 2, "copper": 2, "redstone": 2, "lapis": 2, "diamond": 1},
    "nether_wastes": {"gold": 33, "coal": 2, "iron": 2, "copper": 2, "redstone": 2, "lapis": 2, "diamond": 1},
}

# Where a vein looks for a wall or ceiling: most often at y 64, and never by the roof at y 104 to 111, or below the lava sea at 31.
HEIGHT = {"type": "minecraft:trapezoid", "min_inclusive": {"absolute": 32}, "max_inclusive": {"absolute": 96}}
# There has to be ground at most this many blocks below that spot. Lava doesn't count.
GROUND = 8


def files(vanilla=False):
    """Every file by its path under data/. With vanilla, no vein ever generates."""
    out = {}
    for ore, (low, high) in BLOCKS.items():
        block = "minecraft:nether_gold_ore" if ore == "gold" else f"{MOD}:nether_{ore}_ore"
        out[f"{MOD}/worldgen/feature/ore_vein/{ore}.json"] = {
            "type": f"{MOD}:ore_vein", "ore": block,
            "blocks": {"type": "minecraft:uniform", "min_inclusive": low, "max_inclusive": high},
            "height": HEIGHT, "ground": GROUND}
    for biome, weights in BIOMES.items():
        out[f"{MOD}/worldgen/placed_feature/ore_veins/{biome}.json"] = {
            "feature": {"type": "minecraft:weighted_random_selector", "features": [
                {"data": {"feature": f"{MOD}:ore_vein/{ore}", "placement": []}, "weight": weight} for ore, weight in weights.items()]},
            "placement": [
                {"type": "minecraft:count", "count": 0} if vanilla else {"type": "minecraft:rarity_filter", "chance": CHUNKS_PER_VEIN},
                {"type": "minecraft:in_square"},
                {"type": "minecraft:biome"}]}
    return out


def write(folder, contents):
    for path, data in contents.items():
        path = folder / path
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


def pack(folder, vanilla):
    """A datapack that replaces the mod's own files."""
    write(folder / "data", files(vanilla))
    write(folder, {"pack.mcmeta": {"pack": {"description": "Nether ore veins", "min_format": 129, "max_format": 999}}})


if __name__ == "__main__":
    write(REPO / "mod/src/main/resources/data", files())
