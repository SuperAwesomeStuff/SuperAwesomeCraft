#!/usr/bin/env python3
"""Writes the stonecutter's wood recipes: stripping logs.

  python -I tools/wood/build.py

The woods, and the logs in each, come from vanilla's own planks recipes and log tags. Run it again after a Minecraft update.
"""
import json, re, zipfile
from pathlib import Path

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


def woods(common):
    """Each wood's planks, the tag of its logs, the logs in that tag and how many planks one gives."""
    for path in sorted(common.namelist()):
        if re.fullmatch(r"data/minecraft/recipe/\w+_planks\.json", path):
            recipe = json.loads(common.read(path))
            [tag] = recipe["ingredients"]
            members = json.loads(common.read(f"data/minecraft/tags/item/{tag.removeprefix('#minecraft:')}.json"))["values"]
            yield recipe["result"]["id"], tag, members, recipe["result"]["count"]


def stonecutting(folder, name, ingredient, result, count=1):
    made = {"id": result} if count == 1 else {"count": count, "id": result}
    write(f"data/{MOD}/recipe/{folder}/{name}.json", {"type": "minecraft:stonecutting", "ingredient": ingredient, "result": made})


def stripping(members):
    """Strips every log and wood, and turns wood back into logs."""
    for member in members:
        name = member.removeprefix("minecraft:")
        if name.startswith("stripped_"):
            continue
        stonecutting("stripping", name, member, f"minecraft:stripped_{name}")
        for wood, log in (("_wood", "_log"), ("_hyphae", "_stem")):
            if name.endswith(wood):
                stonecutting("stripping", f"{name}_to{log}", member, member.removesuffix(wood) + log)


def main():
    found = list(woods(vanilla()))
    for planks, tag, members, per_log in found:
        stripping(members)
    print(f"Wrote the recipes for {len(found)} woods")


if __name__ == "__main__":
    main()
