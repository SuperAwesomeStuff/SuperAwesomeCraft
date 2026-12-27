"""Draws the Nether furnace's front, cold and lit, and its sides: a furnace's stone mouth in nether bricks, under a beam of
crimson planks. Its top and bottom are vanilla's crimson planks and nether bricks.

    python -I tools/nether/furnace.py
"""
import pathlib, struct, zlib

FOLDER = pathlib.Path(__file__).parents[2] / "mod/src/main/resources/assets/superawesomecraft/textures/block"

KEY = {
    # Nether bricks, from their mortar to their lightest edge.
    "0": "190d10", "1": "211114", "3": "30181c", "4": "38181e", "5": "3e1e24", "6": "44242a",
    # The stone round the openings, from dark to light, and the dark inside.
    "a": "504e4e", "b": "686868", "c": "858585", "d": "a8a8a8", "n": "0e0a0b", "m": "211111",
    # Crimson planks, from dark to light.
    "q": "4b2737", "r": "5c3042", "s": "6a344b", "t": "7e3a56", "u": "863e5a",
    # Fire from dark to light, and its glow on the back of the upper mouth.
    "E": "3a1712", "F": "62261a", "G": "c35d1b", "H": "ff8f00", "I": "ffd800", "J": "ffff97", "K": "ffffff",
}
FRONT = [
    "tutuutqttuttutuu",
    "ssssttqttsssssst",
    "qrqqrqqqrqrqrqqr",
    "0000000000000000",
    "656cddcddcddc651",
    "444cbmmmmmmbb440",
    "334bnnnnnnnna430",
    "001bnnnnnnnna110",
    "565ddcddcddcd555",
    "433bbabbabbab343",
    "433cbmmmmmmba333",
    "000bnnnnnnnna010",
    "555bnnnnnnnna551",
    "343bnnnnnnnna330",
    "333bnnmnnmnna330",
    "100bmmmmmmmma000",
]
SIDE = [
    "tutuutqttuttutuu",
    "ssssttqttsssssst",
    "qrqqrqqqrqrqrqqr",
    "0000000000000000",
    "6565555156565651",
    "4444333033344440",
    "3343343033433430",
    "0011000010000110",
    "5651565566516555",
    "4330333433403343",
    "4330344333403333",
    "0001001001000010",
    "5555566165555551",
    "3433334043434330",
    "3333333033333330",
    "1000000101010000",
]
# What changes in the front when it's lit.
LIT = {
    6: "....mEFFFFEm....",
    7: "....EFFGGFFE....",
    12: "....nmHnnGmn....",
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
    for name, rows in {"front": FRONT, "front_on": lit, "side": SIDE}.items():
        png(FOLDER / f"nether_furnace_{name}.png", rows)
