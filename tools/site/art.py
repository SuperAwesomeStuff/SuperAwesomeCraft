"""Draws the wiki's background: the strip of sky, grass and earth along the top, and the dark stone under it.

    uv run --with pillow python tools/site/art.py

Writes site/header.png and site/stone.png. They are the wiki's own pixels, not Minecraft's textures.
"""
import os
import random

from PIL import Image

SITE = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))), 'site')
SCALE = 4   # screen pixels for each drawn one


def shade(colour, by):
    return tuple(max(0, min(255, c + by)) for c in colour)


def header(rng):
    width, height = 128, 34
    image = Image.new('RGB', (width, height))
    for x in range(width):
        grass = 15 + rng.choice([0, 0, 1, 1, 2])
        earth = grass + 3 + rng.choice([0, 1, 1, 2])
        for y in range(height):
            if y < grass:
                colour = shade((106, 150, 226), y * 4)
            elif y < earth:
                colour = shade((96, 158, 60), rng.choice([-18, -8, 0, 8, 16]))
            else:
                dark = (y - earth) * 3
                colour = shade((121, 85, 58), rng.choice([-20, -10, 0, 6, 14]) - dark)
            image.putpixel((x, y), colour)
    # A few square clouds.
    for left, top, long in ((8, 3, 18), (14, 2, 8), (58, 6, 14), (62, 5, 6), (96, 2, 20), (102, 1, 9)):
        for x in range(left, left + long):
            for y in (top, top + 1):
                image.putpixel((x, y), (236, 243, 252))
    return image


def stone(rng):
    size = 32
    image = Image.new('RGB', (size, size))
    for y in range(size):
        for x in range(size):
            image.putpixel((x, y), shade((50, 50, 54), rng.choice([-6, -3, 0, 0, 3, 6])))
    for _ in range(26):
        x, y, long, by = rng.randrange(size), rng.randrange(size), rng.randrange(3, 8), rng.choice([-9, 8])
        for i in range(long):
            at = ((x + i) % size, y)
            image.putpixel(at, shade(image.getpixel(at), by))
    return image


def main():
    rng = random.Random(26)
    for name, image in (('header', header(rng)), ('stone', stone(rng))):
        image.resize((image.width * SCALE, image.height * SCALE), Image.NEAREST).quantize(64).save(os.path.join(SITE, name + '.png'), optimize=True)


if __name__ == '__main__':
    main()
