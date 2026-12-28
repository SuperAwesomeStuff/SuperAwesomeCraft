"""Writes the piglin necromancer's texture, glow and boxes into the mod from looks.py. Needs numpy.

    python tools/necromancer/build.py

Then look at him with preview.py, or in the game with NecromancerClientTest, which takes a picture of every pose.
"""
import pathlib, struct, sys, zlib
sys.path.insert(0, str(pathlib.Path(__file__).parent))
import numpy as np
import looks

MOD = pathlib.Path(__file__).parents[2] / "mod/src"
TEXTURES = MOD / "main/resources/assets/superawesomecraft/textures/entity/piglin_necromancer"
JAVA = MOD / "client/java/com/superawesomestuff/craft/client/stronghold/NecromancerMesh.java"
SHIELD_GAP = 0.9

def png(path, a):
    h, w = a.shape[:2]
    px = np.concatenate([a[..., :3], a[..., 3:4]*255], 2).astype(np.uint8)
    raw = b"".join(b"\0" + row.tobytes() for row in px)
    chunk = lambda kind, data: struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind+data))
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))

def variable(name):
    first, *rest = name.split("_"); return first + "".join(w.title() for w in rest)

def num(*values): return ", ".join(f"{v:.4f}".rstrip("0").rstrip(".") + "F" for v in values)

def mesh(look, shield):
    lines = []
    for name, p in look.parts.items():
        parent = variable(p["parent"] or "root")
        cubes = "CubeListBuilder.create()"
        for b in look.boxes:
            if b["part"] == name and (b["shell"] or not shield):
                grow = b["grow"] + (SHIELD_GAP if shield else 0)
                cubes += f"\n\t\t\t.texOffs({b['uv'][0]}, {b['uv'][1]}).addBox({num(*b['at'], *b['size'])}" + (f", new CubeDeformation({num(grow)})" if grow else "") + ")"
        pose = f"PartPose.offsetAndRotation({num(*p['pivot'], *p['rot'])})" if any(p["rot"]) else f"PartPose.offset({num(*p['pivot'])})"
        keep = f"PartDefinition {variable(name)} = " if any(q["parent"] == name for q in look.parts.values()) else ""
        lines.append(f'\t\t{keep}{parent}.addOrReplaceChild("{name}", {cubes}, {pose});')
    return "\n".join(lines)

def java(look):
    w, h = look.size
    body = lambda shield: f"\t\tMeshDefinition mesh = new MeshDefinition();\n\t\tPartDefinition root = mesh.getRoot();\n{mesh(look, shield)}\n\t\treturn LayerDefinition.create(mesh, {'64, 32' if shield else f'{w}, {h}'});"
    return f'''package com.superawesomestuff.craft.client.stronghold;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The piglin necromancer's boxes. tools/necromancer/build.py writes this file and his texture together, so change him there. */
final class NecromancerMesh {{
	private NecromancerMesh() {{
	}}

	static LayerDefinition body() {{
{body(False)}
	}}

	/** Only his outline, a little further out. */
	static LayerDefinition shield() {{
{body(True)}
	}}
}}
'''

if __name__ == "__main__":
    look = looks.shepherd().bake()
    glow = look.atlas.copy(); glow[glow[..., 4] == 0] = 0
    TEXTURES.mkdir(parents=True, exist_ok=True)
    png(TEXTURES / "piglin_necromancer.png", look.atlas)
    png(TEXTURES / "piglin_necromancer_glow.png", glow)
    JAVA.write_text(java(look), encoding="utf-8", newline="\n")
    print("Wrote", JAVA.name, "and two textures")
