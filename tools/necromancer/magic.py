#!/usr/bin/env python3
"""Draws the textures of the necromancer's magic: the hex on the floor and the layers of his beam.

  python tools/necromancer/magic.py

The hex has the purple of crying obsidian's bright parts, and the beam is red. Teal is only for souls: the shield, the
worshippers, the dead he raises and the circle that brings him back.
"""
import sys
from pathlib import Path
import numpy as np

sys.path.insert(0, str(Path(__file__).parent))
from build import TEXTURES, png  # noqa: E402

# From hot to dark.
RED = np.array([[255, 206, 104.], [255, 36, 14.], [110, 2, 10.]])
PURPLE = np.array([[214, 150, 255.], [131, 8, 228.], [43, 1, 120.]])
TEAL = np.array([[206, 255, 250.], [63, 230, 224.], [3, 84, 92.]])
RUNES = ["101 010 111 010 101", "111 100 110 100 100", "010 111 010 101 101", "110 011 110 011 110", "101 111 001 111 100", "010 101 010 111 010"]


def paint(heat, colours):
    """From how hot each pixel is, 0 to 1, to its colour and how solid it is."""
    hot, mid, dark = colours
    h = np.clip(heat, 0, 1)[..., None]
    colour = np.where(h > 0.6, mid + (hot - mid) * (h - 0.6) / 0.4, dark + (mid - dark) * h / 0.6)
    alpha = np.where(h > 0.04, 0.24 + 0.76 * np.minimum(1, h * 1.4), 0)
    return np.concatenate([colour, alpha], 2)


def rune(i):
    return np.array([[c == "1" for c in row] for row in RUNES[i % len(RUNES)].split()], float)


def circle(colours, n, runes, bold=1):
    """Two rings with runes between them, and a seven-pointed star inside."""
    heat = np.zeros((n, n))
    c = (n - 1) / 2
    j, i = np.mgrid[0:n, 0:n]
    x, y = (i - c) / (n / 2), (j - c) / (n / 2)
    out, line = np.hypot(x, y), 1.8 * bold / n
    for k in range(7):
        # A line from each point to the third one along, given by the middle of the line.
        a = (k + 1.5) * 2 * np.pi / 7 - np.pi / 2
        heat[(np.abs(x * np.cos(a) + y * np.sin(a) - 0.7 * np.cos(3 * np.pi / 7)) < line) & (out < 0.7)] = 0.7
    heat[(np.abs(out - 0.955) < line * 1.4) | (np.abs(out - 0.7) < line)] = 0.85
    # Each pixel looks up which rune it's on, upright towards the outside.
    turn = np.arctan2(y, x) / (2 * np.pi) * runes % runes
    which, across = turn.astype(int), (turn % 1 - 0.5) * 2 * np.pi * out / runes
    pixel = 0.035
    row, column = np.floor((0.915 - out) / pixel).astype(int), np.floor(across / pixel + 1.5).astype(int)
    for k in range(runes):
        on = (which == k) & (row >= 0) & (row < 5) & (column >= 0) & (column < 3)
        heat[on] = np.where(rune(k)[row[on], column[on]] > 0, 1, heat[on])
    return paint(heat, colours)


def fill(colours, n=64):
    """What fills the circle up: a disc that's brightest at its rim."""
    c = (n - 1) / 2
    j, i = np.mgrid[0:n, 0:n]
    out = np.hypot(i - c, j - c) / (n / 2)
    a = paint(np.where(out < 0.98, 0.1 + 0.5 * out ** 5, 0), colours)
    a[..., 3] *= 0.35 + 0.5 * np.clip(out, 0, 1) ** 4
    return a


def streaks(low, high, seed, w=16, h=64):
    """Light that runs along the beam in long, soft streaks. It repeats, and nothing goes across, or it would look like a stripe."""
    rng = np.random.default_rng(seed)
    heat = np.zeros((h, w))
    t = np.arange(h) / h * 2 * np.pi
    for i in range(w):
        heat[:, i] = rng.uniform(0.25, 0.75) + 0.25 * np.sin(t + rng.uniform(0, 7)) * rng.uniform(0.4, 1)
    heat = (heat + np.roll(heat, 1, 1)) / 2
    return paint(low + (high - low) * np.clip(heat, 0, 1), RED)


if __name__ == "__main__":
    folder = TEXTURES.parent / "necromancer_magic"
    folder.mkdir(exist_ok=True)
    for name, art in (("hex", circle(PURPLE, 128, 18)), ("last_hex", circle(PURPLE, 768, 26, 2.4)), ("hex_fill", fill(PURPLE)), ("hex_light", paint(np.full((16, 16), 0.62), PURPLE)), ("sigil", circle(RED, 64, 10)),
                      ("return", circle(TEAL, 768, 26, 2.4)), ("return_fill", fill(TEAL)), ("return_light", paint(np.full((16, 16), 0.62), TEAL)),
                      ("beam", streaks(0.3, 0.62, 5)), ("beam_core", streaks(0.8, 1, 6))):
        png(folder / f"{name}.png", art)
        print(folder / f"{name}.png")
