"""Draws the crate's two textures: a frame of warped wood round darker slats, with a brace across each side.

    python -I tools/crate/textures.py            # writes them into the mod
    python -I tools/crate/textures.py out.png    # and a big picture of both, to look at
"""
import struct, sys, zlib
from pathlib import Path

# Vanilla's warped planks from dark to light, then two of stripped warped stem for the lit edges.
SEAM, SHADOW, DEEP, SLAT, SLAT_LIT, WOOD, WOOD_LIT, EDGE, GLINT = [
    bytes.fromhex(c) for c in "113835 1e4340 1f5752 287067 2e7a72 398382 3a8e8c 44a19f 5cb8b2".split()]


def slats(along, across):
    """Slats three pixels wide, with a seam between them and a little grain."""
    lane, edge = divmod(across - 2, 3)
    if edge == 2:
        return SEAM
    if (along * 5 + lane * 7) % 11 == 0:
        return DEEP
    return SLAT_LIT if edge == 0 else SLAT


def frame(x, y):
    """The frame's two-pixel border, lit from above, with a nail in each corner. None inside it."""
    if x in (1, 14) and y in (1, 14):
        return SEAM
    if y == 0:
        return GLINT if x % 7 == 3 else EDGE
    if y == 15:
        return DEEP
    if y == 1 or y == 14:
        return WOOD if (x * 3 + y) % 7 else WOOD_LIT
    if x == 0:
        return EDGE
    if x == 15:
        return DEEP
    if x == 1 or x == 14:
        return WOOD if (y * 3 + x) % 7 else WOOD_LIT
    return None


def side(x, y):
    edge = frame(x, y)
    if edge:
        return edge
    # The brace runs from the bottom left corner to the top right one.
    brace = {-2: SEAM, -1: EDGE, 0: WOOD_LIT, 1: WOOD, 2: SEAM}.get(x + y - 15)
    if brace:
        return brace
    return SHADOW if y == 2 or x == 2 else slats(y, x)


def top(x, y):
    edge = frame(x, y)
    if edge:
        return edge
    # Two battens across the lid's boards.
    batten = {4: EDGE, 5: WOOD, 6: SEAM, 9: EDGE, 10: WOOD, 11: SEAM}.get(x)
    if batten:
        return SEAM if batten == WOOD and y in (3, 12) else batten
    return SHADOW if y == 2 or x == 2 else slats(x, y)


def png(path, rows):
    raw = b"".join(b"\0" + b"".join(row) for row in rows)
    chunk = lambda kind, data: struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))
    header = struct.pack(">IIBBBBB", len(rows[0]), len(rows), 8, 2, 0, 0, 0)
    Path(path).write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def draw(face):
    return [[face(x, y) for x in range(16)] for y in range(16)]


if __name__ == "__main__":
    folder = Path(__file__).resolve().parents[2] / "mod/src/main/resources/assets/superawesomecraft/textures/block"
    faces = draw(side), draw(top)
    png(folder / "crate_side.png", faces[0])
    png(folder / "crate_top.png", faces[1])
    if len(sys.argv) > 1:
        png(sys.argv[1], [[pixel for face in faces for pixel in face[y // 24] for _ in range(24)] for y in range(16 * 24)])
