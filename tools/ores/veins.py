#!/usr/bin/env python3
"""The Nether's ore veins: how big and how common they are, and which ores each biome favours.

  python -I tools/ores/veins.py    write them into the mod's worldgen data. Do this after changing a number here

measure.py counts what they come to in generated chunks.
"""
import json
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
MOD = "superawesomecraft"

# Vanilla's own vein sizes, for its ordinary Coal, Iron, Copper, Redstone and Lapis veins, its medium Diamond one and its gold in the
# Nether. The size isn't a count of blocks: a vein comes out at about half to all of it.
SIZES = {"coal": 17, "iron": 9, "copper": 10, "redstone": 8, "lapis": 7, "diamond": 8, "gold": 10}

# How many veins of each ore a chunk tries to place, on average. About 4 in 10 start in the air and place nothing. Gold is
# only in the wastes, so vanilla's amount stays as it is elsewhere.
TRIES = {
    "basalt_deltas": {"diamond": 8, "coal": 2, "iron": 2, "copper": 2, "redstone": 2, "lapis": 2},
    "crimson_forest": {"iron": 8, "redstone": 8, "coal": 2, "copper": 2, "lapis": 2, "diamond": 1},
    "warped_forest": {"copper": 8, "lapis": 8, "coal": 2, "iron": 2, "redstone": 2, "diamond": 1},
    "soul_sand_valley": {"coal": 8, "iron": 2, "copper": 2, "redstone": 2, "lapis": 2, "diamond": 1},
    "nether_wastes": {"gold": 8, "coal": 2, "iron": 2, "copper": 2, "redstone": 2, "lapis": 2, "diamond": 1},
}

# What the veins replace. Vanilla's quartz and gold only replace netherrack.
ROCK = ["#minecraft:base_stone_nether", "minecraft:soul_sand", "minecraft:soul_soil", "minecraft:crimson_nylium", "minecraft:warped_nylium"]

# The same heights as vanilla's quartz and gold in the Nether.
HEIGHT = {"type": "minecraft:uniform", "min_inclusive": {"above_bottom": 10}, "max_inclusive": {"below_top": 10}}


def files(vanilla=False):
    """Every file by its path under data/. With vanilla, no vein ever generates."""
    out = {f"{MOD}/tags/block/nether_ore_replaceables.json": {"values": ROCK}}
    for ore, size in SIZES.items():
        block = "minecraft:nether_gold_ore" if ore == "gold" else f"{MOD}:nether_{ore}_ore"
        out[f"{MOD}/worldgen/feature/ore_vein/{ore}.json"] = {
            "type": "minecraft:ore", "size": size, "discard_chance_on_air_exposure": 0.0,
            "targets": [{"state": block, "target": {"predicate_type": "minecraft:tag_match", "tag": f"{MOD}:nether_ore_replaceables"}}]}
    for biome, tries in TRIES.items():
        out[f"{MOD}/worldgen/placed_feature/ore_veins/{biome}.json"] = {
            "feature": {"type": "minecraft:weighted_random_selector", "features": [
                {"data": {"feature": f"{MOD}:ore_vein/{ore}", "placement": []}, "weight": count} for ore, count in tries.items()]},
            "placement": [
                {"type": "minecraft:count", "count": 0 if vanilla else sum(tries.values())},
                {"type": "minecraft:in_square"},
                {"type": "minecraft:height_range", "height": HEIGHT},
                {"type": "minecraft:biome"},
                {"type": f"{MOD}:outside_structures"}]}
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
