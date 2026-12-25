"""Writes the block models and texture of the necromancer's head, the trophy for beating him, from the head in looks.py. Needs numpy.

    python tools/necromancer/head.py

His model counts down from his neck with his front at -z and his right at -x. A block counts up, with east at +x, so the head
that looks north is his model turned half round the z axis.
"""
import json, math
import numpy as np
import looks
from build import MOD, png

ASSETS = MOD / "main/resources/assets/superawesomecraft"
SIZE = 64
FACES = {"north": "north", "west": "east", "east": "west", "south": "south", "top": "up", "bottom": "down"}


def boxes():
    """Everything on his head, but not the point his hood ends in, which would reach through the floor."""
    look = looks.shepherd().bake()
    kept = [b for b in look.boxes if b["part"] in ("head", "left_ear", "right_ear", "hood")]
    point = [b for b in kept if b["part"] == "hood"][-1]
    return look, [b for b in kept if b is not point]


def pack(look, parts):
    """Only the head's part of his texture, as small as it goes."""
    out, x, y, row = np.zeros((SIZE, SIZE, 5)), 0, 0, 0
    for b in sorted(parts, key=lambda b: -(b["size"][1] + b["size"][2])):
        w, h, d = b["size"]
        wide, high = 2 * (w + d), h + d
        if x + wide > SIZE:
            x, y, row = 0, y + row, 0
        assert y + high <= SIZE, "the texture is full"
        u, v = b["uv"]
        out[y:y + high, x:x + wide] = look.atlas[v:v + high, u:u + wide]
        b["at_texture"] = (x, y)
        x, row = x + wide, max(row, high)
    return out


def uv(b):
    """Of each side of a block, seen from outside with its top up."""
    (w, h, d), (u, v) = b["size"], b["at_texture"]
    side = lambda left, wide: [left, v + d, left + wide, v + d + h]
    return {
        "east": side(u, d), "north": side(u + d, w), "west": side(u + d + w, d), "south": side(u + 2 * d + w, w),
        "up": [u + d + w, v + d, u + d, v], "down": [u + d + 2 * w, v, u + d + w, v + d],
    }


def element(look, b, move, atlas):
    part = look.parts[b["part"]]
    pivot = np.array(part["pivot"], float) if b["part"] != "head" else np.zeros(3)
    at, size, grow = np.array(b["at"], float) + pivot, np.array(b["size"], float), b["grow"]
    turned = lambda p: np.array([-p[0], -p[1], p[2]]) + move
    one, two = turned(at - grow), turned(at + size + grow)
    faces = {}
    for name, (x0, y0, x1, y1) in uv(b).items():
        cut = atlas[min(y0, y1):max(y0, y1), min(x0, x1):max(x0, x1)]
        if cut.size and cut[..., 3].any():
            faces[name] = {"uv": [round(c * 16 / SIZE, 4) for c in (x0, y0, x1, y1)], "texture": "#head"}
    out = {"from": np.minimum(one, two).round(3).tolist(), "to": np.maximum(one, two).round(3).tolist()}
    if b["part"].endswith("_ear"):
        out["rotation"] = {"origin": turned(pivot).round(3).tolist(), "axis": "z", "angle": round(math.degrees(part["rot"][2]), 2)}
    return {**out, "faces": faces}


def eye(b, move):
    """What glows, just in front of the rest. It's painted on his head's front, two pixels high and two wide."""
    x, y = b["at"][0] + 7, b["at"][1] + 3
    u, v = b["at_texture"][0] + b["size"][2] + 7, b["at_texture"][1] + b["size"][2] + 3
    one, two = np.array([-x - 2, -y - 2, b["at"][2] - 0.03]) + move, np.array([-x, -y, b["at"][2]]) + move
    return {"from": one.round(3).tolist(), "to": two.round(3).tolist(), "light_emission": 15,
            "faces": {"north": {"uv": [c * 16 / SIZE for c in (u, v, u + 2, v + 2)], "texture": "#head"}}}


DISPLAY = {
    "gui": {"rotation": [20, 205, 0], "translation": [0, 1.5, 0], "scale": [0.85, 0.85, 0.85]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 2, 0], "scale": [0.75, 0.75, 0.75]},
    "ground": {"translation": [0, 3, 0], "scale": [0.45, 0.45, 0.45]},
    "on_shelf": {"rotation": [0, 180, 0], "translation": [0, 3, 0], "scale": [1, 1, 1]},
    # As much bigger than the head under it as vanilla's mob heads are, with its chin on the same neck.
    "head": {"translation": [0, 8.4, 1.1], "scale": [1.9, 1.9, 1.9]},
    "thirdperson_righthand": {"rotation": [45, 45, 0], "translation": [0, 3, 0], "scale": [0.5, 0.5, 0.5]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 3, 0], "scale": [0.45, 0.45, 0.45]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 3, 0], "scale": [0.45, 0.45, 0.45]},
}

if __name__ == "__main__":
    look, parts = boxes()
    atlas = pack(look, parts)
    front = next(b for b in parts if b["part"] == "head")
    folder = ASSETS / "models/block"
    for name, move, display in (("necromancer_head", (8, 0.2, 7.4), DISPLAY), ("necromancer_wall_head", (8, 3, 9.7), None)):
        shown = [b for b in parts if display or b["part"] != "hood"]
        model = {"textures": {"head": "superawesomecraft:block/necromancer_head", "particle": "superawesomecraft:block/necromancer_head"},
                 "elements": [element(look, b, np.array(move), atlas) for b in shown] + [eye(front, np.array(move))]}
        if display:
            model = {"parent": "minecraft:block/block", **model, "display": display}
        (folder / f"{name}.json").write_text(json.dumps(model, indent=1) + "\n", encoding="utf-8", newline="\n")
    png(ASSETS / "textures/block/necromancer_head.png", atlas)
    turns = {"north": 0, "east": 90, "south": 180, "west": 270}
    states = {f"facing={way},hanging={str(hanging).lower()}": {"model": f"superawesomecraft:block/necromancer_{'wall_' if hanging else ''}head", "y": turn}
              for hanging in (False, True) for way, turn in turns.items()}
    (ASSETS / "blockstates/necromancer_head.json").write_text(json.dumps({"variants": states}, indent=1) + "\n", encoding="utf-8", newline="\n")
    print("Wrote two models, their states and a texture")
