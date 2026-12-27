#!/usr/bin/env python3
"""The sizes of the Nether's ore veins that we're choosing between, and which ores each biome favours.

  python -I tools/ores/candidates.py                       list the candidates
  python -I tools/ores/candidates.py use medium            write one into the mod
  python -I tools/ores/candidates.py pack large <folder>   or into a datapack, to try it in a world without building the mod

A datapack has to be in the world's datapacks folder before its Nether generates. measure.py uses them to compare candidates.
"""
import json, sys
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
MOD = "superawesomecraft"

# Blocks of ore in a vein, from and to, before the candidate's size. Nether Gold Ore only drops nuggets, about 4 to a block, so its veins are twice as big.
BLOCKS = {"coal": (40, 70), "iron": (30, 50), "copper": (40, 70), "redstone": (24, 40), "lapis": (16, 28), "diamond": (8, 14), "gold": (70, 110)}

# How often each ore is picked when a vein generates. Gold is only in the wastes, so vanilla's amount stays as it is elsewhere.
BIOMES = {
    "basalt_deltas": {"diamond": 30, "coal": 2, "iron": 2, "copper": 2, "redstone": 2, "lapis": 2},
    "crimson_forest": {"iron": 11, "redstone": 11, "coal": 2, "copper": 2, "lapis": 2, "diamond": 1},
    "warped_forest": {"copper": 11, "lapis": 11, "coal": 2, "iron": 2, "redstone": 2, "diamond": 1},
    "soul_sand_valley": {"coal": 27, "iron": 2, "copper": 2, "redstone": 2, "lapis": 2, "diamond": 1},
    "nether_wastes": {"gold": 33, "coal": 2, "iron": 2, "copper": 2, "redstone": 2, "lapis": 2, "diamond": 1},
}

# size multiplies BLOCKS. small, medium and rare hold the same ore in total, spread differently, and large holds twice as much.
# vanilla has no veins, to compare with.
CANDIDATES = {
    "small": {"size": 0.5, "chunks_per_vein": 4},
    "medium": {"size": 1, "chunks_per_vein": 8},
    "large": {"size": 2, "chunks_per_vein": 8},
    "rare": {"size": 4, "chunks_per_vein": 32},
    "vanilla": {"size": 1, "chunks_per_vein": None},
}


def files(candidate):
    """Every file of a candidate, by its path under data/."""
    size, chunks = CANDIDATES[candidate]["size"], CANDIDATES[candidate]["chunks_per_vein"]
    out = {}
    for ore, (low, high) in BLOCKS.items():
        block = "minecraft:nether_gold_ore" if ore == "gold" else f"{MOD}:nether_{ore}_ore"
        out[f"{MOD}/worldgen/feature/ore_vein/{ore}.json"] = {
            "type": f"{MOD}:ore_vein", "ore": block,
            "blocks": {"type": "minecraft:uniform", "min_inclusive": round(low * size), "max_inclusive": round(high * size)},
            "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": 32}, "max_inclusive": {"below_top": 10}}}
    for biome, weights in BIOMES.items():
        out[f"{MOD}/worldgen/placed_feature/ore_veins/{biome}.json"] = {
            "feature": {"type": "minecraft:weighted_random_selector", "features": [
                {"data": {"feature": f"{MOD}:ore_vein/{ore}", "placement": []}, "weight": weight} for ore, weight in weights.items()]},
            "placement": [
                {"type": "minecraft:rarity_filter", "chance": chunks} if chunks else {"type": "minecraft:count", "count": 0},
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
            for name, candidate in CANDIDATES.items():
                print(f"{name:8} size x{candidate['size']}, one vein in {candidate['chunks_per_vein']} chunks")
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
