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
    # The Eye: its plum shell from dark to light, the pupil, the red iris from dark to light, and a glint.
    "f": "321229", "g": "441737", "h": "571a44", "i": "752058", "j": "932c65",
    "u": "2d0d14", "l": "4e1822", "w": "a61d2f", "m": "c4252e", "x": "dc302c", "k": "e74936", "y": "f46e4f", "z": "e9becd",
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
# Vanilla's Eye of Ender, pixel for pixel, in our colours.
EYE_OF_NETHER = [
    "................",
    "................",
    ".......hgg......",
    ".....hhiiigg....",
    "....hijjjjjhg...",
    "...gijzyxmjjhg..",
    "...gjzyklwmjjf..",
    "..ghjyklulwmjhf.",
    "..ghmmxlulwmjhf.",
    "..ghjmwlulxmmhf.",
    "...gijmxlkmijf..",
    "...ghijmwmimhf..",
    "....fhiiiijhf...",
    ".....ffhhhff....",
    ".......fff......",
    "................",
]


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
    png(folder / "eye_of_nether.png", draw(EYE_OF_NETHER))
    print("Wrote two item textures")
