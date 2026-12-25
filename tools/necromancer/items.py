"""Draws the item textures of the Nether Stronghold: the soul flint and steel and the Eye of Nether. Needs numpy.

    python tools/necromancer/items.py
"""
import numpy as np
from build import MOD, png
from kit import rgb

KEY = {
    # Steel, with the light from the upper left.
    "1": "2b2f3a", "2": "474d5c", "3": "6f7788", "4": "9aa3b3", "5": "c9d1dc",
    # Flint.
    "a": "0c0b10", "b": "1b1922", "c": "2e2b38", "d": "4a4657", "e": "77738a",
    # Soul fire.
    "p": "0b5560", "q": "16939b", "r": "3fd6d6", "s": "a8fbf2", "t": "ffffff",
    # Gold.
    "u": "4a2a08", "v": "7d4a10", "w": "b87a1a", "x": "e8b338", "y": "fbe07a",
    # The eye itself: crying obsidian, with a slit of fire.
    "f": "14081f", "g": "2f1150", "h": "5a1f96", "i": "8b3fe0", "j": "c79bff",
}
SOUL_FLINT_AND_STEEL = [
    "................",
    ".......r........",
    "...1111.r.......",
    "..134421.q......",
    ".1354112r.......",
    ".13421.1rsr.....",
    ".1342..rstsq....",
    ".1342..qrsrp....",
    ".13431.1prp.....",
    ".1244332.b......",
    "..122321bdb.....",
    "...1111bcedb....",
    "......bcdecdb...",
    "......bdecbca...",
    ".......abcbaa...",
    "........aaa.....",
]


def eye_of_nether():
    """A round eye in a gold rim, lit from the upper left, with a slit of soul-dark in the middle."""
    out = np.zeros((16, 16, 4))
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            far, light = np.hypot(dx, dy), (-dx - dy) / 10
            if far > 6.9:
                continue
            if far > 6.1:
                key = "v" if light > 0.3 else "u"
            elif far > 4.6:
                key = "yxwv"[int(np.clip(1.6 - light * 2.2, 0, 3))]
            elif abs(dx) < 1 and abs(dy) < 4 or abs(dx) < 2 and abs(dy) < 2:
                key = "f" if abs(dx) < 1 else "g"
            elif far > 3.9:
                key = "h" if light > 0 else "g"
            else:
                key = "i" if light > -0.25 else "h"
            out[y, x] = (*rgb(KEY[key]), 1)
    for x, y, key in ((5, 5, "t"), (5, 6, "j"), (6, 5, "j"), (10, 9, "j"), (10, 10, "i")):
        out[y, x] = (*rgb(KEY[key]), 1)
    return out


def draw(rows):
    assert len(rows) == 16 and all(len(row) == 16 for row in rows), [len(row) for row in rows]
    out = np.zeros((16, 16, 4))
    for y, row in enumerate(rows):
        for x, key in enumerate(row):
            if key != ".":
                out[y, x] = (*rgb(KEY[key]), 1)
    return out


if __name__ == "__main__":
    folder = MOD / "main/resources/assets/superawesomecraft/textures/item"
    png(folder / "soul_flint_and_steel.png", draw(SOUL_FLINT_AND_STEEL))
    png(folder / "eye_of_nether.png", eye_of_nether())
    print("Wrote two item textures")
