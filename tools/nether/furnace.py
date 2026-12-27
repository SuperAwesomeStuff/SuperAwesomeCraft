"""Draws the Nether furnace. It has the build of vanilla's blast furnace, with nether bricks for the iron, crimson wood on the
corners and an open hearth.

    python -I tools/nether/furnace.py
"""
import pathlib, struct, zlib

FOLDER = pathlib.Path(__file__).parents[2] / "mod/src/main/resources/assets/superawesomecraft/textures/block"

KEY = {
    # Nether bricks, from dark to light.
    "0": "190d10", "1": "211114", "2": "291519", "3": "30181c", "4": "38181e", "5": "3e1e24", "6": "44242a",
    # Stone and the dark inside, from dark to light.
    "a": "111111", "b": "272727", "c": "3c3b3b", "d": "595858", "e": "686868", "f": "747474", "g": "777777", "h": "7f7f7f",
    "i": "888788", "j": "8f8f8f", "k": "919191", "l": "9c9c9c", "m": "a8a8a8", "n": "b5b5b5", "o": "c5c5c5",
    # Crimson wood, from dark to light.
    "q": "4b2737", "r": "5c3042", "s": "6a344b", "t": "863e5a", "u": "963e62",
    # Fire and its glow, from dark to light.
    "G": "c35d1b", "H": "ff8f00", "I": "ffd800", "J": "ffff97", "K": "ffffff",
}
FRONT = [
    "utts64666646utts",
    "us1r43333340us1r",
    "t11r33223321t11r",
    "srrq10000011srrq",
    "3666gkkkkkkg5543",
    "343kommmmmmok333",
    "33kombbbbbbmok23",
    "30kmbaaaaaabmk13",
    "31kmaaaaaaaamk43",
    "jnkmaaaaaaaamknj",
    "eikmaaaaaaaamkje",
    "eikmaabaabaamkje",
    "eikmbbbbbbbbmkhe",
    "dhgkkkkkkkkkkgfd",
    "dfccccccccccccfd",
    "dddddddddddddddd",
]
# What changes in the front when it's lit.
LIT = {
    8: ".......H........",
    9: "....GH..GH.G....",
    10: "....HIHGHIHH....",
    11: "....IJIHIJJI....",
    12: "....JKJIJKKJ....",
}
SIDE = [
    "utts64666646utts",
    "us1r43333340us1r",
    "t11r33223321t11r",
    "srrq10000011srrq",
    "3666544155545543",
    "3433333064333333",
    "3333322143324323",
    "3000001110000013",
    "3166416441644143",
    "jnnnnnnnnnnnnnnj",
    "eiljlljljjiiijje",
    "eijiljijjijijhje",
    "eihijijihiiihihe",
    "dhihhihiihihfhfd",
    "dfhhfhffhhfhfffd",
    "dddddddddddddddd",
]
TOP = [
    "stts66666666stts",
    "t34043333340533t",
    "t32133223321333t",
    "s01110000011100s",
    "6666544155545546",
    "6433333064333336",
    "6333322143324326",
    "6000001110000016",
    "6166416441644146",
    "6043306330433046",
    "6143314321333146",
    "6110111011101116",
    "s44146666441664s",
    "t33043334430333t",
    "t22033333330333t",
    "stts66666666stts",
]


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
    for name, rows in {"front": FRONT, "front_on": lit, "side": SIDE, "top": TOP}.items():
        png(FOLDER / f"nether_furnace_{name}.png", rows)
