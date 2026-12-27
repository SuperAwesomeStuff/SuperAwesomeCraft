#!/usr/bin/env python3
"""Draws the Nether ores and writes their data: models, loot tables, recipes and tags. Needs Pillow.

  uv run --with pillow python tools/ores/build.py

Everything about an ore but its picture comes from vanilla's files for the deepslate one, so it drops, smelts and needs a
tool just as it does at home. Run it again after a Minecraft update. The blocks themselves are registered in NetherOres.
"""
import json, re, zipfile
from io import BytesIO
from pathlib import Path
from PIL import Image

REPO = Path(__file__).resolve().parents[2]
RESOURCES = REPO / "mod/src/main/resources"
MOD = "superawesomecraft"

# Each letter is one pixel. Shapes run diagonally, as vanilla's Nether Quartz Ore does. Every blob has a dark edge at its lower
# right, so it stands out from netherrack, and light pixels at its upper left, so it shows up next to basalt and blackstone.
ORES = {
    "coal": ({"a": "0f0c10", "b": "1f1b20", "c": "39353c", "d": "68646d"}, [
        "................",
        "..dcb......dcb..",
        ".dcbba....dcbba.",
        ".cbbaa....cbbaa.",
        "..baa......aa...",
        "......dcb.......",
        ".....dcbbba.....",
        ".dc..cbbbaa..dc.",
        "dcba..baaa..dcba",
        "cbaa........cbaa",
        ".aa...........a.",
        "....dcbb...dcb..",
        "...dcbbba.dcbba.",
        "...cbbbaa..baa..",
        "....baaa........",
        "................"]),
    "iron": ({"a": "5e3a28", "b": "a87a5c", "c": "d8ab8b", "d": "f3d3ba"}, [
        "................",
        "...........dcb..",
        "..ddcb....dccba.",
        ".dcccba....baa..",
        "..bbaa..........",
        "........ddcc....",
        ".dcb...dcccbba..",
        "dccba...bbaaa...",
        ".baa..........d.",
        "............ddcb",
        "...ddcb.....ccba",
        "..dcccbba....aa.",
        "...bbbaa........",
        ".........dccb...",
        "........dccbba..",
        ".........baaa..."]),
    "copper": ({"a": "1d4a3f", "b": "3a9277", "c": "58c9a0", "d": "9cf0c9", "n": "8f3f22", "o": "e07a4c", "p": "ffb48b"}, [
        "................",
        "..dcb......po...",
        ".dccba....poon..",
        "..bbaa.....nn...",
        "................",
        ".....po.dcb.....",
        "....poodccba....",
        ".dc..nnnbbaa....",
        "dccb.........po.",
        ".bba........poon",
        "...........dcnn.",
        "....dccb..dccb..",
        "...dccbon..baa..",
        "....bbonn.......",
        ".....aann.......",
        "................"]),
    "redstone": ({"a": "4a0000", "b": "c00505", "c": "ff2a1c", "d": "ff9a86"}, [
        "................",
        "...dcb..........",
        "..dccba.....dcb.",
        "...bba.....dccba",
        "............bba.",
        ".......dcb......",
        "..cb..dcccba....",
        ".dcba.cccbba....",
        "..aa...bbaa..cb.",
        "............dcba",
        "....dcb......ba.",
        "...dccbba.......",
        "....bbba...dcb..",
        "..........dccba.",
        "...........bba..",
        "................"]),
    "lapis": ({"a": "0c1f66", "b": "1f4bc4", "c": "3f78f0", "d": "9dc0ff"}, [
        "................",
        ".........dcb....",
        "..dcb...dcbba...",
        ".dcbba...baa....",
        "..baa........d..",
        "............dcb.",
        ".....dcb....cba.",
        "....dccba....a..",
        ".cb..bba........",
        "dcba.......dcb..",
        ".ba.......dccba.",
        "......dc...bba..",
        "...dcdcba.......",
        "..dccbba.....c..",
        "...bbaa.....dcb.",
        ".............a.."]),
    "diamond": ({"a": "0b4f57", "b": "1fb6bd", "c": "4aedd9", "d": "d9fffa"}, [
        "................",
        "..d.........dc..",
        ".dcb.......dcba.",
        "dccba.......ba..",
        ".cba....d.......",
        "..a....dcb......",
        "......dccba..d..",
        ".......cba..dcb.",
        "..dc....a...ccba",
        ".dcba........ba.",
        "..ba............",
        "......dc..d.....",
        ".....dccbdcb....",
        "......cbaccba...",
        ".......a.cba....",
        "..........a....."]),
}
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


def picture(netherrack, colours, rows):
    assert len(rows) == 16 and all(len(row) == 16 for row in rows), [len(row) for row in rows]
    out = netherrack.copy()
    for y, row in enumerate(rows):
        for x, key in enumerate(row):
            if key != ".":
                out.putpixel((x, y), tuple(bytes.fromhex(colours[key])))
    return out


def main():
    common, client = vanilla()
    netherrack = Image.open(BytesIO(client.read("assets/minecraft/textures/block/netherrack.png"))).convert("RGB")
    names = {ore: f"{MOD}:nether_{ore}_ore" for ore in ORES}
    for ore, (colours, rows) in ORES.items():
        name = f"nether_{ore}_ore"
        home = f"minecraft:deepslate_{ore}_ore"
        texture = RESOURCES / f"assets/{MOD}/textures/block/{name}.png"
        texture.parent.mkdir(parents=True, exist_ok=True)
        picture(netherrack, colours, rows).save(texture)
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
