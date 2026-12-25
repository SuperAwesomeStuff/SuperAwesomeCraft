"""Renders a look in Blender, from the front and from behind. The game's own light is flatter.

    blender -b --factory-startup -P tools/necromancer/preview.py -- shepherd|hollow <output folder>
"""
import math, pathlib, sys
sys.path.insert(0, str(pathlib.Path(__file__).parent))
import bpy
import numpy as np
from mathutils import Vector
import looks
from kit import turn

name, out = sys.argv[sys.argv.index("--")+1:]
out = pathlib.Path(out).resolve(); out.mkdir(parents=True, exist_ok=True)
look = getattr(looks, name)().bake(); W, H = look.size
scene = bpy.context.scene
for ob in list(bpy.data.objects): bpy.data.objects.remove(ob)
scene.render.engine = "BLENDER_EEVEE"; scene.render.resolution_x, scene.render.resolution_y = 720, 860; scene.view_settings.view_transform = "Standard"

# Standing, with the staff upright: the same sums as NecromancerModel.
torso, arm = turn(look.lean, 0, 0), turn(-.42-look.lean, 0, .42)
pose = {"torso": torso, "head": turn(-look.lean, 0, 0), "right_arm": arm, "left_arm": turn(-.12-look.lean, 0, -.14), "crook": (torso @ arm).T @ turn(0, -.5, 0)}

def image(label, a):
    im = bpy.data.images.new(label, W, H, alpha=True); px = np.concatenate([a[..., :3]/255, a[..., 3:4]], 2).astype(np.float32)
    im.pixels.foreach_set(px[::-1].ravel()); im.pack(); return im
glow = look.atlas.copy(); glow[glow[..., 4] == 0] = 0
mat = bpy.data.materials.new("m"); mat.use_nodes = True; tree = mat.node_tree; skin = tree.nodes["Principled BSDF"]
skin.inputs["Roughness"].default_value = 1; skin.inputs["Specular IOR Level"].default_value = 0; skin.inputs["Emission Strength"].default_value = .8
for label, a, links in (("tex", look.atlas, (("Color", "Base Color"), ("Alpha", "Alpha"))), ("glow", glow, (("Color", "Emission Color"),))):
    node = tree.nodes.new("ShaderNodeTexImage"); node.image = image(label, a); node.interpolation = "Closest"
    for a, b in links: tree.links.new(node.outputs[a], skin.inputs[b])

to_blender = lambda p: Vector((p[0]/16, p[2]/16, (24-p[1])/16))
quads = look.quads(pose); me = bpy.data.meshes.new("mob")
me.from_pydata([to_blender(p) for f, _ in quads for p in f], [], [tuple(range(i*4, i*4+4)) for i in range(len(quads))])
me.uv_layers.new().data.foreach_set("uv", [c for _, uvs in quads for u, v in uvs for c in (u, 1-v)]); me.materials.append(mat)
scene.collection.objects.link(bpy.data.objects.new("mob", me))
scene.world = bpy.data.worlds.new("w"); scene.world.use_nodes = True; sky = scene.world.node_tree.nodes["Background"]; sky.inputs[0].default_value = (.15, .13, .145, 1)

def aim(ob, at): ob.rotation_euler = (at-ob.location).to_track_quat("-Z", "Y").to_euler()
def light(energy, at):
    data = bpy.data.lights.new("light", "AREA"); data.energy = energy; data.size = 2
    ob = bpy.data.objects.new("light", data); scene.collection.objects.link(ob); ob.location = at; aim(ob, Vector((0, 0, 1)))
light(110, (-2, -3, 3.4)); light(110, (2, 3, 3.4))
camera = bpy.data.objects.new("camera", bpy.data.cameras.new("camera")); scene.collection.objects.link(camera); scene.camera = camera; camera.data.lens = 60
for shot, yaw in (("front", 28), ("back", 152)):
    y = math.radians(yaw); camera.location = (-math.sin(y)*6.4, -math.cos(y)*6.4, 2.2); aim(camera, Vector((0, 0, 1.35)))
    scene.render.filepath = str(out / f"{name}_{shot}.png"); bpy.ops.render.render(write_still=True)
