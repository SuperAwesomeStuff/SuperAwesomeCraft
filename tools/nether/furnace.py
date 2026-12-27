"""Draws the front of the Nether furnace, cold and lit: vanilla's stone furnace with crimson planks round its openings.
The other sides are vanilla's.

    python -I tools/nether/furnace.py
"""
import pathlib, struct, zlib

FOLDER = pathlib.Path(__file__).parents[2] / "mod/src/main/resources/assets/superawesomecraft/textures/block"

KEY = {
    # The furnace's stone, from dark to light. 0 and 1 are the inside of its mouths.
    "0": "111111", "1": "212121", "2": "3c3b3b", "3": "504e4e", "4": "5d5b5b", "5": "686868", "6": "777777", "7": "858585",
    # Crimson planks, from dark to light.
    "q": "4b2737", "r": "5c3042", "s": "6a344b", "t": "7e3a56", "u": "863e5a", "v": "963e62",
    # Fire from dark to light, and its glow on the back of the upper mouth.
    "E": "3a1712", "F": "62261a", "G": "c35d1b", "H": "ff8f00", "I": "ffd800", "J": "ffff97", "K": "ffffff",
}
FRONT = [
    "3233233323332332",
    "3456tuvuuvut6543",
    "346utssrssstu643",
    "35ut01111110ts53",
    "35vs00000000ur43",
    "36us00000000tr53",
    "36ts01222210us43",
    "35uuvuutuuvuut53",
    "34srrsrrqrrsrq43",
    "3567tuuvuuvt6543",
    "346utssrsrstu643",
    "35ut01111110ts53",
    "35vs00000000ur43",
    "36us00000000tr53",
    "36ut00100100ts43",
    "32sr01111110rq23",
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
