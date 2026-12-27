#!/usr/bin/env python3
"""Makes the Nether ores' textures and writes their data: models, loot tables, recipes and tags. Needs Pillow.

  uv run --with pillow python tools/ores/build.py

Everything about an ore comes from vanilla's files for the deepslate one, so it looks, drops, smelts and needs a tool just as
it does at home. Run it again after a Minecraft update. The blocks themselves are registered in NetherOres.
"""
import json, re, zipfile
from io import BytesIO
from pathlib import Path
from PIL import Image

REPO = Path(__file__).resolve().parents[2]
RESOURCES = REPO / "mod/src/main/resources"
MOD = "superawesomecraft"

ORES = ["coal", "iron", "copper", "redstone", "lapis", "diamond"]
NEEDS = {"iron": "stone", "copper": "stone", "lapis": "stone", "redstone": "iron", "diamond": "iron"}
DENSE = ["copper", "lapis", "redstone"]


def vanilla():
    version = re.search(r"^minecraft_version=(.*)$", (REPO / "mod/gradle.properties").read_text(), re.M).group(1).strip()
    folder = Path.home() / ".gradle/caches/fabric-loom" / version
    return zipfile.ZipFile(folder / "minecraft-common.jar"), zipfile.ZipFile(folder / "minecraft-client-only.jar")


def write(path, data):
    path = RESOURCES / path
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


def tag(namespace, name, values):
    for kind in ("block", "item"):
        write(f"data/{namespace}/tags/{kind}/{name}.json", {"values": values})


def picture(client, ore):
    """Vanilla's own ore on netherrack. Its textures have the rock painted in, so this takes the pixels that are ore: the ones with a
    strong colour, or that are the same in stone and deepslate. Coal is so dark that it keeps its light edges as well, or it can
    hardly be seen."""
    def block(name):
        return Image.open(BytesIO(client.read(f"assets/minecraft/textures/block/{name}.png"))).convert("RGB")
    in_stone, in_deepslate, deepslate, out = block(f"{ore}_ore"), block(f"deepslate_{ore}_ore"), block("deepslate"), block("netherrack")
    for x in range(16):
        for y in range(16):
            pixel = in_deepslate.getpixel((x, y))
            if pixel != deepslate.getpixel((x, y)) if ore == "coal" else pixel == in_stone.getpixel((x, y)) or max(pixel) - min(pixel) >= 40:
                out.putpixel((x, y), pixel)
    return out


def main():
    common, client = vanilla()
    names = {ore: f"{MOD}:nether_{ore}_ore" for ore in ORES}
    for ore in ORES:
        name = f"nether_{ore}_ore"
        home = f"minecraft:deepslate_{ore}_ore"
        texture = RESOURCES / f"assets/{MOD}/textures/block/{name}.png"
        texture.parent.mkdir(parents=True, exist_ok=True)
        picture(client, ore).save(texture)
        write(f"assets/{MOD}/blockstates/{name}.json", {"variants": {"": {"model": f"{MOD}:block/{name}"}}})
        write(f"assets/{MOD}/models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{MOD}:block/{name}"}})
        write(f"assets/{MOD}/items/{name}.json", {"model": {"type": "minecraft:model", "model": f"{MOD}:block/{name}"}})

        loot = common.read(f"data/minecraft/loot_table/blocks/deepslate_{ore}_ore.json").decode()
        write(f"data/{MOD}/loot_table/blocks/{name}.json",
              json.loads(loot.replace(home, names[ore]).replace(f"minecraft:blocks/deepslate_{ore}_ore", f"{MOD}:blocks/{name}")))
        recipes = [n for n in common.namelist() if re.fullmatch(rf"data/minecraft/(recipe|advancement/recipes/\w+)/\w+_from_\w+_deepslate_{ore}_ore\.json", n)]
        assert len(recipes) == 4, recipes
        for path in recipes:
            text = common.read(path).decode().replace(home, names[ore]).replace(f"deepslate_{ore}_ore", name)
            text = re.sub(rf"minecraft:(\w+_from_\w+_{name})", rf"{MOD}:\1", text)
            write(path.replace("data/minecraft", f"data/{MOD}").replace(f"deepslate_{ore}_ore", name), json.loads(text))
        tag("minecraft", f"{ore}_ores", [names[ore]])

    for tool in sorted(set(NEEDS.values())):
        write(f"data/minecraft/tags/block/needs_{tool}_tool.json", {"values": [names[ore] for ore in ORES if NEEDS.get(ore) == tool]})
    tag("c", "ores_in_ground/netherrack", list(names.values()))
    tag("c", "ore_rates/dense", [names[ore] for ore in DENSE])
    tag("c", "ore_rates/singular", [names[ore] for ore in ORES if ore not in DENSE])
    print(f"Wrote {len(ORES)} ores")


if __name__ == "__main__":
    main()
