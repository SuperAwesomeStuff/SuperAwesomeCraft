"""Adds a screenshot to the wiki, cropped if you like, as a small WebP.

    uv run --with pillow python tools/site/pictures.py <screenshot.png> <name> [left,top,right,bottom]

Writes site/images/<name>.webp. The client tests take most of the screenshots: tools/clienttest.sh wiki
copies them to mod/build/clientgametest.
"""
import os
import sys

from PIL import Image

SITE = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))), 'site')


def main():
    if len(sys.argv) < 3:
        sys.exit(__doc__)
    image = Image.open(sys.argv[1]).convert('RGB')
    if len(sys.argv) > 3:
        image = image.crop([int(n) for n in sys.argv[3].split(',')])
    path = os.path.join(SITE, 'images', sys.argv[2] + '.webp')
    image.save(path, quality=84, method=6)
    print('%s, %dx%d, %d KB' % (path, image.width, image.height, os.path.getsize(path) // 1024))


if __name__ == '__main__':
    main()
