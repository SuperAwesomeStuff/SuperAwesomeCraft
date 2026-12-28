#!/usr/bin/env python3
"""Writes the stonecutter's wood recipes: cutting wood into shapes, and stripping logs.

  python -I tools/wood/build.py

The woods, and the logs in each, come from vanilla's own planks recipes and log tags. Run it again after a Minecraft update.
"""
import json, re, zipfile
from pathlib import Path
from typing import NamedTuple

REPO = Path(__file__).resolve().parents[2]
RESOURCES = REPO / "mod/src/main/resources"
MOD = "superawesomecraft"


def vanilla():
    version = re.search(r"^minecraft_version=(.*)$", (REPO / "mod/gradle.properties").read_text(), re.M).group(1).strip()
    folder = Path.home() / ".gradle/caches/fabric-loom" / version
    return zipfile.ZipFile(folder / "minecraft-common.jar")


def write(path, data):
    path = RESOURCES / path
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


class Wood(NamedTuple):
    planks: str
    log_tag: str
    logs: list
    planks_per_log: int


def woods(common):
    for path in sorted(common.namelist()):
        if re.fullmatch(r"data/minecraft/recipe/\w+_planks\.json", path):
            recipe = json.loads(common.read(path))
            [tag] = recipe["ingredients"]
            logs = json.loads(common.read(f"data/minecraft/tags/item/{tag.removeprefix('#minecraft:')}.json"))["values"]
            yield Wood(recipe["result"]["id"], tag, logs, recipe["result"]["count"])


def stonecutting(folder, name, ingredient, result, count=1):
    made = {"id": result} if count == 1 else {"count": count, "id": result}
    write(f"data/{MOD}/recipe/{folder}/{name}.json", {"type": "minecraft:stonecutting", "ingredient": ingredient, "result": made})


def stripping_and_back_to_logs(logs):
    for item in logs:
        name = item.removeprefix("minecraft:")
        if name.startswith("stripped_"):
            continue
        stonecutting("stripping", name, item, f"minecraft:stripped_{name}")
        for wood, log in (("_wood", "_log"), ("_hyphae", "_stem")):
            if name.endswith(wood):
                stonecutting("stripping", f"{name}_to{log}", item, item.removesuffix(wood) + log)


def cut(source, ingredient, times, shapes):
    for result, count in shapes:
        stonecutting("woodcutting", f"{result.removeprefix('minecraft:')}_from_{source}", ingredient, result, count * times)


def woodcutting(planks, log_tag, planks_per_log):
    wood = planks.removesuffix("_planks")
    shapes = [(f"{wood}_stairs", 1), (f"{wood}_slab", 2), (f"{wood}_fence", 1)]
    logs = log_tag.removeprefix("#minecraft:")
    cut(planks.removeprefix("minecraft:"), planks, 1, shapes)
    cut(logs, log_tag, planks_per_log, [(planks, 1), *shapes])
    # These cost several planks each on the crafting table, so only a log is worth one.
    for shape, price in (("door", 2), ("fence_gate", 4), ("trapdoor", 3)):
        cut(logs, log_tag, max(1, planks_per_log // price), [(f"{wood}_{shape}", 1)])
    if wood == "minecraft:bamboo":
        # Mosaic is a second material made from bamboo, with no fence.
        mosaic = [(f"{wood}_mosaic", 1), (f"{wood}_mosaic_stairs", 1), (f"{wood}_mosaic_slab", 2)]
        cut(planks.removeprefix("minecraft:"), planks, 1, mosaic)
        cut(logs, log_tag, planks_per_log, mosaic)
        cut("bamboo_mosaic", f"{wood}_mosaic", 1, mosaic[1:])


def main():
    found = list(woods(vanilla()))
    for wood in found:
        stripping_and_back_to_logs(wood.logs)
        woodcutting(wood.planks, wood.log_tag, wood.planks_per_log)
    print(f"Wrote the recipes for {len(found)} woods")


if __name__ == "__main__":
    main()
