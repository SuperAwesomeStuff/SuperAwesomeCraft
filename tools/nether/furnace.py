"""Draws the front of the Nether furnace, cold and lit: vanilla's stone furnace with frames of crimson planks round its openings.
The other sides are vanilla's.

    python -I tools/nether/furnace.py
"""
import pathlib, struct, zlib

FOLDER = pathlib.Path(__file__).parents[2] / "mod/src/main/resources/assets/superawesomecraft/textures/block"

KEY = {
    # The furnace's stone, from dark to light. 0 and 1 are the inside of its mouths.
    "0": "111111", "1": "212121", "2": "3c3b3b", "3": "504e4e", "4": "5d5b5b", "5": "686868", "6": "777777", "7": "858585",
    # Crimson planks, from dark to light.
    "p": "3f1e2d", "q": "4b2737", "r": "5c3042", "s": "6a344b", "t": "7e3a56", "u": "863e5a",
    # Fire from dark to light, and its glow on the back of the upper mouth.
    "E": "3a1712", "F": "62261a", "G": "c35d1b", "H": "ff8f00", "I": "ffd800", "J": "ffff97", "K": "ffffff",
}
# Square, with jointed beams that stick out past the posts. Rounded frames looked like lips.
FRONT = [
    "3233233323332332",
    "3tuutsuutuutsut3",
    "3rqrrqrrrqrrqrq3",
    "35pp11111111pp43",
    "36ts00000000sr53",
    "36sr00000000rq43",
    "35ts01222210sr53",
    "3srrsrqsrrsqrrq3",
    "3567667766776543",
    "3uttuustuutsutt3",
    "3qrrqrrqrrqrrqr3",
    "35pp11111111pp43",
    "36ts00000000sr53",
    "36sr00000000rq43",
    "36ts00100100sr53",
    "32rq01111110qp23",
]
# What changes in the front when it's lit.
LIT = {
    5: "....0EEFFEE0....",
    6: "....EFFGGFFE....",
    12: "....01H00G10....",
    13: "....GHIHGIHG....",
    14: "....HIJIIJIH....",
    15: "....IJKJJKJI....",
}


def png(path, rows):
    assert len(rows) == 16 and all(len(row) == 16 for row in rows), (path.name, [len(row) for row in rows])
    chunk = lambda kind, data: struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))
    raw = b"".join(b"\0" + b"".join(bytes.fromhex(KEY[key]) for key in row) for row in rows)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 2, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def over(row, change):
    return "".join(old if new == "." else new for old, new in zip(row, change, strict=True))


if __name__ == "__main__":
    lit = [over(row, LIT.get(y, "." * 16)) for y, row in enumerate(FRONT)]
    for name, rows in {"front": FRONT, "front_on": lit}.items():
        png(FOLDER / f"nether_furnace_{name}.png", rows)
