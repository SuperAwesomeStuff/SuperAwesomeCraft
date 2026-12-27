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

# How many veins of each ore a chunk tries to place in every biome, on average. They're placed as vanilla's ore is, anywhere in the
# rock. About 4 in 10 start in the air and place nothing.
EVERYWHERE = {"coal": 2, "iron": 2, "copper": 2, "redstone": 2, "lapis": 2, "diamond": 1}

# The ores each biome has extra of. These veins are on a surface that players can get to. Gold is only here, so vanilla's amount stays
# as it is in the other biomes.
FAVOURS = {
    "basalt_deltas": ["diamond"],
    "crimson_forest": ["iron", "redstone"],
    "warped_forest": ["copper", "lapis"],
    "soul_sand_valley": ["coal"],
    "nether_wastes": ["gold"],
}
# How many extra veins of each of them a chunk tries to place.
SURFACE_TRIES = 2

# What the veins replace. Vanilla's quartz and gold only replace netherrack.
ROCK = ["#minecraft:base_stone_nether", "minecraft:soul_sand", "minecraft:soul_soil", "minecraft:crimson_nylium", "minecraft:warped_nylium"]

# The same heights as vanilla's quartz and gold in the Nether.
HEIGHT = {"type": "minecraft:uniform", "min_inclusive": {"above_bottom": 10}, "max_inclusive": {"below_top": 10}}
# Where the extra veins look for a surface: most often at y 64, and never by the roof at y 104 to 111, or below the lava sea at 31.
SURFACE_HEIGHT = {"type": "minecraft:trapezoid", "min_inclusive": {"absolute": 32}, "max_inclusive": {"absolute": 96}}
# There has to be ground at most this many blocks below. Lava doesn't count.
GROUND = 8


def placed(tries, where, vanilla):
    """Picks one of the ores for each try. where is what sets the height."""
    return {
        "feature": {"type": "minecraft:weighted_random_selector", "features": [
            {"data": {"feature": f"{MOD}:ore_vein/{ore}", "placement": []}, "weight": count} for ore, count in tries.items()]},
        "placement": [
            {"type": "minecraft:count", "count": 0 if vanilla else sum(tries.values())},
            {"type": "minecraft:in_square"},
            where,
            {"type": "minecraft:biome"},
            {"type": f"{MOD}:outside_structures"}]}


def files(vanilla=False):
    """Every file by its path under data/. With vanilla, no vein ever generates."""
    out = {f"{MOD}/tags/block/nether_ore_replaceables.json": {"values": ROCK}}
    for ore, size in SIZES.items():
        block = "minecraft:nether_gold_ore" if ore == "gold" else f"{MOD}:nether_{ore}_ore"
        out[f"{MOD}/worldgen/feature/ore_vein/{ore}.json"] = {
            "type": "minecraft:ore", "size": size, "discard_chance_on_air_exposure": 0.0,
            "targets": [{"state": block, "target": {"predicate_type": "minecraft:tag_match", "tag": f"{MOD}:nether_ore_replaceables"}}]}
    folder = f"{MOD}/worldgen/placed_feature/ore_veins"
    out[f"{folder}/everywhere.json"] = placed(EVERYWHERE, {"type": "minecraft:height_range", "height": HEIGHT}, vanilla)
    for biome, ores in FAVOURS.items():
        out[f"{folder}/{biome}.json"] = placed(dict.fromkeys(ores, SURFACE_TRIES), {"type": f"{MOD}:on_reachable_surface", "height": SURFACE_HEIGHT, "ground": GROUND}, vanilla)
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
