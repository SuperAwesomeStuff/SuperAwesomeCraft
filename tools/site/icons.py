"""Draws the item icons the wiki uses, from the models and textures of the game and the mod.

    uv run --with pillow python tools/site/icons.py          # the icons that are missing
    uv run --with pillow python tools/site/icons.py --all    # every icon again, after a texture changes

Writes site/icons/<namespace>/<item>.png. Flat items keep their own 16x16 pixels. Blocks are drawn from the side the
inventory shows them, 300 pixels wide, and the page scales both. The game's files come from the jar that building the
mod downloads.
"""
import glob
import io
import json
import math
import os
import re
import sys
import zipfile

from PIL import Image, ImageChops

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build

RESOURCES = os.path.join(build.ROOT, 'mod', 'src', 'main', 'resources', 'assets')
SIZE = 300
LIGHT = {'up': 1.0, 'left': 0.8, 'right': 0.55}


class Assets:
    def __init__(self):
        with open(os.path.join(build.ROOT, 'mod', 'gradle.properties'), encoding='utf-8') as f:
            version = re.search(r'^minecraft_version=(.+)$', f.read(), re.M).group(1).strip()
        jars = glob.glob(os.path.expanduser('~/.gradle/caches/fabric-loom/%s/minecraft-client.jar' % version))
        if not jars:
            sys.exit('No Minecraft %s jar yet. Run ./gradlew build in mod/ first.' % version)
        self.jar = zipfile.ZipFile(jars[0])

    def read(self, kind, name, suffix):
        space, _, path = name.rpartition(':')
        relative = '%s/%s/%s%s' % (space or 'minecraft', kind, path, suffix)
        own = os.path.join(RESOURCES, relative)
        if os.path.exists(own):
            with open(own, 'rb') as f:
                return f.read()
        return self.jar.read('assets/' + relative)

    def json(self, kind, name):
        return json.loads(self.read(kind, name, '.json'))

    def texture(self, name):
        image = Image.open(io.BytesIO(self.read('textures', name, '.png'))).convert('RGBA')
        # An animated texture is a strip of frames. Entity textures aren't, whatever their shape.
        return image if name.split(':')[-1].startswith('entity/') else image.crop((0, 0, image.width, min(image.width, image.height)))


def model(assets, name):
    """The model with its parents' elements and textures."""
    merged, textures = {}, {}
    while name and not name.split(':')[-1].startswith('builtin/'):
        part = assets.json('models', name)
        textures = {**part.get('textures', {}), **textures}
        merged = {**part, **merged}
        name = part.get('parent')
    merged['textures'] = textures
    merged['flat'] = 'elements' not in merged
    return merged


def texture_name(textures, ref):
    while isinstance(ref, str) and ref.startswith('#'):
        ref = textures[ref[1:]]
    return ref['sprite'] if isinstance(ref, dict) else ref


def tinted(image, colour):
    solid = Image.new('RGB', image.size, ((colour >> 16) & 255, (colour >> 8) & 255, colour & 255))
    rgb = ImageChops.multiply(image.convert('RGB'), solid)
    return Image.merge('RGBA', (*rgb.split(), image.getchannel('A')))


# The inventory turns a block 225 degrees and tips it 30, which shows its top, its east side (left) and its north (right).
def project(x, y, z):
    a, b = math.radians(225), math.radians(30)
    x, y, z = x - 8, y - 8, z - 8
    x, z = x * math.cos(a) + z * math.sin(a), -x * math.sin(a) + z * math.cos(a)
    y, z = y * math.cos(b) - z * math.sin(b), y * math.sin(b) + z * math.cos(b)
    scale = SIZE * 2 / 25.7
    return SIZE + x * scale, SIZE - y * scale, z


def faces(element):
    """Each face we see: its name, the light on it, and its corners from the texture's top left, clockwise."""
    (x0, y0, z0), (x1, y1, z1) = element['from'], element['to']
    return [('up', 'up', [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], [x0, z0, x1, z1]),
            ('east', 'left', [(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)], [16 - z1, 16 - y1, 16 - z0, 16 - y0]),
            ('north', 'right', [(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)], [16 - x1, 16 - y1, 16 - x0, 16 - y0])]


def draw_face(canvas, image, corners, light):
    (ax, ay, _), (bx, by, _), _, (dx, dy, _) = [project(*c) for c in corners]
    ux, uy, vx, vy = (bx - ax) / image.width, (by - ay) / image.width, (dx - ax) / image.height, (dy - ay) / image.height
    det = ux * vy - vx * uy
    if abs(det) < 1e-9:
        return
    inverse = (vy / det, -vx / det, (vx * ay - vy * ax) / det, -uy / det, ux / det, (uy * ax - ux * ay) / det)
    layer = image.transform(canvas.size, Image.AFFINE, inverse, Image.NEAREST)
    shade = Image.new('RGB', canvas.size, tuple([int(255 * light)] * 3))
    layer = Image.merge('RGBA', (*ImageChops.multiply(layer.convert('RGB'), shade).split(), layer.getchannel('A')))
    canvas.alpha_composite(layer)


def draw_block(assets, elements, textures):
    canvas = Image.new('RGBA', (SIZE * 2, SIZE * 2))
    cache = {}
    visible = []
    for element in elements:
        for name, side, corners, default_uv in faces(element):
            face = element['faces'].get(name)
            if not face:
                continue
            texture = texture_name(textures, face['texture'])
            if texture not in cache:
                cache[texture] = assets.texture(texture)
            image = cache[texture]
            u0, v0, u1, v1 = face.get('uv', default_uv)
            box = [min(u0, u1) / 16 * image.width, min(v0, v1) / 16 * image.height, max(u0, u1) / 16 * image.width, max(v0, v1) / 16 * image.height]
            part = image.crop([round(b) for b in box])
            if not part.width or not part.height:
                continue
            if u0 > u1:
                part = part.transpose(Image.FLIP_LEFT_RIGHT)
            if v0 > v1:
                part = part.transpose(Image.FLIP_TOP_BOTTOM)
            if face.get('rotation'):
                part = part.rotate(-face['rotation'], expand=True)
            visible.append((sum(project(*c)[2] for c in corners) / 4, corners, part, LIGHT[side]))
    for _, corners, part, light in sorted(visible, key=lambda f: f[0]):
        draw_face(canvas, part, corners, light)
    return canvas.resize((SIZE, SIZE), Image.LANCZOS)


def chest(texture):
    """A chest is drawn by code in the game. Its texture is a 64x64 sheet, upside down."""
    def box(x0, y0, x1, y1):
        return [x0 / 4, y1 / 4, x1 / 4, y0 / 4]   # flipped top to bottom
    t = {'texture': '#t'}
    lid = {'from': [1, 9, 1], 'to': [15, 14, 15], 'faces': {
        'up': {**t, 'uv': [28 / 4, 0, 42 / 4, 14 / 4]}, 'east': {**t, 'uv': box(0, 14, 14, 19)}, 'north': {**t, 'uv': box(42, 14, 56, 19)}}}
    body = {'from': [1, 0, 1], 'to': [15, 10, 15], 'faces': {
        'east': {**t, 'uv': box(0, 33, 14, 43)}, 'north': {**t, 'uv': box(42, 33, 56, 43)}}}
    latch = {'from': [7, 7, 0], 'to': [9, 11, 1], 'faces': {
        'up': {**t, 'uv': [3 / 4, 0, 5 / 4, 1 / 4]}, 'east': {**t, 'uv': box(0, 1, 1, 5)}, 'north': {**t, 'uv': box(4, 1, 6, 5)}}}
    return [body, lid, latch], {'t': texture}


def head(texture, height):
    """A mob's head, from the mob's own texture. Its face goes on the brighter side."""
    def box(x, y):
        return {'texture': '#t', 'uv': [x / 4, y * 16 / height, (x + 8) / 4, (y + 8) * 16 / height]}
    return [{'from': [2, 1, 2], 'to': [14, 13, 14], 'faces': {'up': box(8, 0), 'east': box(8, 8), 'north': box(0, 8)}}], {'t': texture}


def potion(assets, colour):
    image = Image.new('RGBA', (16, 16))
    image.alpha_composite(tinted(assets.texture('item/potion_overlay'), colour))
    image.alpha_composite(assets.texture('item/potion'))
    return image


def colour_in(java, pattern):
    with open(os.path.join(build.ROOT, 'mod', 'src', 'main', 'java', 'com', 'superawesomestuff', 'craft', java), encoding='utf-8') as f:
        return int(re.search(pattern, f.read()).group(1), 16)


def draw(assets, item):
    if item == 'minecraft:chest':
        return draw_block(assets, *chest('entity/chest/normal'))
    if item == 'minecraft:creeper_head':
        return draw_block(assets, *head('entity/creeper/creeper', 32))
    if item == 'minecraft:skeleton_skull':
        return draw_block(assets, *head('entity/skeleton/skeleton', 32))
    if item == 'minecraft:potion_awkward':
        return potion(assets, 0x385DC6)
    if item == 'superawesomecraft:potion_of_teleportation':
        return potion(assets, colour_in('teleport/Teleportation.java', r'MobEffectCategory\.\w+,\s*0x([0-9A-Fa-f]{6})'))
    definition = assets.json('items', item)['model']
    while definition['type'] != 'minecraft:model':
        # A clock or compass has no plain look, so it shows its first position.
        options = definition.get('entries') or definition.get('cases') or [{'model': (definition.get('models') or [None])[0]}]
        definition = definition.get('fallback') or definition.get('on_false') or options[0]['model']
    parts = model(assets, definition['model'])
    if not parts['flat']:
        return draw_block(assets, parts['elements'], parts['textures'])
    image = Image.new('RGBA', (16, 16))
    for i, name in enumerate(sorted(k for k in parts['textures'] if k.startswith('layer'))):
        layer = assets.texture(texture_name(parts['textures'], parts['textures'][name]))
        tints = definition.get('tints', [])
        if i < len(tints) and 'value' in tints[i]:
            layer = tinted(layer, tints[i]['value'] & 0xFFFFFF)
        image.alpha_composite(layer)
    return image


def main():
    assets = Assets()
    wanted = build.icons_used()
    for item in sorted(wanted):
        path = build.icon_path(item)
        if os.path.exists(path) and '--all' not in sys.argv:
            continue
        image = draw(assets, item)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        image.save(path, optimize=True)
        print(item)
    for path in glob.glob(os.path.join(build.SITE, 'icons', '*', '*.png')):
        item = '%s:%s' % (os.path.basename(os.path.dirname(path)), os.path.basename(path)[:-4])
        if item not in wanted:
            os.remove(path)
            print('removed', item)


if __name__ == '__main__':
    main()
