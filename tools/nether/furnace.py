"""Draws the Nether furnace's textures: vanilla's stone furnace framed in crimson planks.

    python -I tools/nether/furnace.py
"""
import pathlib, struct, zlib

FOLDER = pathlib.Path(__file__).parents[2] / "mod/src/main/resources/assets/superawesomecraft/textures/block"

KEY = {
    # The furnace's stone, from dark to light. 0 and 1 are the inside of its mouths.
    "0": "111111", "1": "212121", "2": "3c3b3b", "3": "504e4e", "4": "5d5b5b", "5": "686868", "6": "777777", "7": "858585",
    "8": "919191", "9": "9d9d9d", "a": "a8a8a8", "b": "b0b0b0", "c": "c5c5c5",
    # Crimson planks, from dark to light.
    "p": "3f1e2d", "q": "4b2737", "r": "5c3042", "s": "6a344b", "t": "7e3a56", "u": "863e5a", "v": "963e62",
    # Fire from dark to light, and its glow on the back of the upper mouth.
    "E": "3a1712", "F": "62261a", "G": "c35d1b", "H": "ff8f00", "I": "ffd800", "J": "ffff97", "K": "ffffff",
}
FRONT = [
    "vuuvuutuuvuuutut",
    "rqrrsrrqrrqrrsrq",
    "ur445666666544tq",
    "ts567211112764tq",
    "ur680000000086sq",
    "ur780000000086tq",
    "ts780122221086tp",
    "ur69aabbbbaa95tq",
    "vuutuuvuutuuvuts",
    "rrqrrrqrrqrsrrqq",
    "ur456777777654tq",
    "ts688211112885tq",
    "ur7810000001 6tq".replace(" ", "8"),
    "ur7a000000009 tq".replace(" ", "6"),
    "ts7a001001009 sq".replace(" ", "6"),
    "qp450111111054pp",
]
# What changes in the front when it's lit.
LIT = {
    5: "....0EEFFEE0....",
    6: "....EFFGGFFE....",
    7: "......cccc......",
    12: "....01H00G10....",
    13: "....GHIHGIHG....",
    14: "....HIJIIJIH....",
    15: "....IJKJJKJI....",
}
SIDE = [
    "uuvuutuuvuuutuut",
    "rqrrrqrrsrrqrrrq",
    "ur344544434543tq",
    "ts587746887645tq",
    "ur688857998863sq",
    "ur477645788754tq",
    "ts543577546644tp",
    "ur678865357763tq",
    "uuvuuuvtuuvuuuts",
    "rqrrrsrrrqrrqrrq",
    "ur445444544454tq",
    "ts9abaabbaaba8tq",
    "ur89a99a99a987tq",
    "ur789899889887sq",
    "ts678778778776tq",
    "qp333433343333pp",
]
TOP = [
    "uuvuutuuuvuuuuts",
    "ussrsssrsssrsssr",
    "vs345544543454ts",
    "ur577864688753tr",
    "us688875799864ur",
    "ts588864789865ts",
    "ur467544577543tr",
    "us344567544565ur",
    "ur567787567886ts",
    "ts688898678887tr",
    "vr678986568875ur",
    "us466754347754ts",
    "ur345446754345tr",
    "ts567635875665ur",
    "usssrssssrssssts",
    "srrsrrqrrsrrrsrq",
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
