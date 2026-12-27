#!/usr/bin/env python3
"""The Nether's ore veins: how big and how common they are, which ores each biome favours, and the heights we're choosing between.

  python -I tools/ores/candidates.py                       list the candidates
  python -I tools/ores/candidates.py use even              write one into the mod
  python -I tools/ores/candidates.py pack layered <folder> or into a datapack, to try it in a world without building the mod

A datapack has to be in the world's datapacks folder before its Nether generates. measure.py uses them to compare candidates.
"""
import json, sys
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
MOD = "superawesomecraft"

# Blocks of ore in a vein, from and to. Nether Gold Ore only drops nuggets, about 4 to a block, so its veins are twice as big.
BLOCKS = {"coal": (40, 70), "iron": (30, 50), "copper": (40, 70), "redstone": (24, 40), "lapis": (16, 28), "diamond": (8, 14), "gold": (70, 110)}

CHUNKS_PER_VEIN = 8

# How often each ore is picked when a vein generates. Gold is only in the wastes, so vanilla's amount stays as it is elsewhere.
BIOMES = {
    "basalt_deltas": {"diamond": 30, "coal": 2, "iron": 2, "copper": 2, "redstone": 2, "lapis": 2},
    "crimson_forest": {"iron": 11, "redstone": 11, "coal": 2, "copper": 2, "lapis": 2, "diamond": 1},
    "warped_forest": {"copper": 11, "lapis": 11, "coal": 2, "iron": 2, "redstone": 2, "diamond": 1},
    "soul_sand_valley": {"coal": 27, "iron": 2, "copper": 2, "redstone": 2, "lapis": 2, "diamond": 1},
    "nether_wastes": {"gold": 33, "coal": 2, "iron": 2, "copper": 2, "redstone": 2, "lapis": 2, "diamond": 1},
}

# Where veins may be. The lava sea is at 31, and veins stay clear of the bedrock ceiling as vanilla's gold and quartz do.
EVEN = {"type": "minecraft:uniform", "min_inclusive": {"absolute": 32}, "max_inclusive": {"below_top": 10}}


def around(middle):
    """Most common at one height, and rarer the further from it, up to 40 blocks away. Vanilla does the same at home."""
    return {"type": "minecraft:trapezoid", "min_inclusive": {"absolute": middle - 40}, "max_inclusive": {"absolute": middle + 40}}


LOW, MIDDLE, HIGH = around(32), around(75), around(117)

# Which heights each ore gets. Ores that aren't listed can be at any. vanilla has no veins, to compare with.
CANDIDATES = {
    "even": {},
    "deep": {"diamond": LOW, "redstone": LOW},
    "layered": {"diamond": LOW, "redstone": LOW, "lapis": MIDDLE, "iron": MIDDLE, "copper": HIGH, "coal": HIGH},
    "reversed": {"diamond": HIGH, "redstone": HIGH, "lapis": MIDDLE, "iron": MIDDLE, "copper": LOW, "coal": LOW},
    "vanilla": {},
}


def files(candidate):
    """Every file of a candidate, by its path under data/."""
    heights = CANDIDATES[candidate]
    out = {}
    for ore, (low, high) in BLOCKS.items():
        block = "minecraft:nether_gold_ore" if ore == "gold" else f"{MOD}:nether_{ore}_ore"
        out[f"{MOD}/worldgen/feature/ore_vein/{ore}.json"] = {
            "type": f"{MOD}:ore_vein", "ore": block,
            "blocks": {"type": "minecraft:uniform", "min_inclusive": low, "max_inclusive": high},
            "height": heights.get(ore, EVEN)}
    for biome, weights in BIOMES.items():
        out[f"{MOD}/worldgen/placed_feature/ore_veins/{biome}.json"] = {
            "feature": {"type": "minecraft:weighted_random_selector", "features": [
                {"data": {"feature": f"{MOD}:ore_vein/{ore}", "placement": []}, "weight": weight} for ore, weight in weights.items()]},
            "placement": [
                {"type": "minecraft:count", "count": 0} if candidate == "vanilla" else {"type": "minecraft:rarity_filter", "chance": CHUNKS_PER_VEIN},
                {"type": "minecraft:in_square"},
                {"type": "minecraft:biome"}]}
    return out


def write(folder, contents):
    for path, data in contents.items():
        path = folder / path
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


def pack(candidate, folder):
    """A datapack that swaps this candidate in for the mod's own."""
    write(Path(folder) / "data", files(candidate))
    write(Path(folder), {"pack.mcmeta": {"pack": {"description": f"Nether ore veins: {candidate}", "min_format": 129, "max_format": 999}}})


def main():
    match sys.argv[1:]:
        case []:
            for name, heights in CANDIDATES.items():
                levels = {"low": LOW, "middle": MIDDLE, "high": HIGH}
                print(f"{name:9}", ", ".join(f"{level}: {' '.join(ore for ore in heights if heights[ore] == at)}" for level, at in levels.items() if heights) or "any height")
        case ["use", candidate] if candidate in CANDIDATES:
            write(REPO / "mod/src/main/resources/data", files(candidate))
            print(f"The mod now has the {candidate} veins")
        case ["pack", candidate, folder] if candidate in CANDIDATES:
            pack(candidate, folder)
            print(f"Wrote the {candidate} veins to {folder}")
        case _:
            sys.exit(__doc__)


if __name__ == "__main__":
    main()
