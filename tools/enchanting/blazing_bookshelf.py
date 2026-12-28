"""Draws the side of the Blazing Bookshelf: vanilla's bookshelf in crimson wood, with dark red and gold books and Blaze Rods
standing between them. The top and bottom are vanilla's crimson planks.

    python -I tools/enchanting/blazing_bookshelf.py
"""
import pathlib, struct, zlib

FOLDER = pathlib.Path(__file__).parents[2] / "mod/src/main/resources/assets/superawesomecraft/textures/block"

KEY = {
    # Crimson wood, from dark to light.
    "q": "4b2737", "r": "5c3042", "s": "6a344b", "t": "863e5a", "u": "963e62",
    # The dark behind the books.
    "0": "1c0c10", "1": "2a1217",
    # Dark red, orange-brown and charcoal books, from dark to light.
    "a": "5a1414", "b": "7d1c18", "c": "a32c1e",
    "d": "7a3a12", "e": "a5541a", "f": "c97428",
    "g": "2b2326", "h": "3d3135", "i": "544449",
    # Blaze Rods and their glow, from dark to light.
    "G": "c35d1b", "H": "ff8f00", "I": "ffd800", "J": "ffff97",
}
SIDE = [
    "uttuuttsuuttuutt",
    "t00000000000000s",
    "s0bc00HJ00100der",
    "tabc11HJgh1HJdet",
    "uaIIefGIghbHJdeu",
    "tabcefHIffbHIfft",
    "saabddGIggaGIdds",
    "ttuuttuuttsuuttu",
    "srrssrrqssrrssrr",
    "t00000000000000t",
    "sHJ000ef00001bcs",
    "tHJgh0efbcHJ1bcr",
    "uGIghcdeffHJgbcu",
    "tHIffcefbcGIifft",
    "sGIggbddabGIgabs",
    "ssrrssrqssrrssrr",
]


def png(path, rows):
    assert len(rows) == 16 and all(len(row) == 16 for row in rows), (path.name, [len(row) for row in rows])
    chunk = lambda kind, data: struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))
    raw = b"".join(b"\0" + b"".join(bytes.fromhex(KEY[key]) for key in row) for row in rows)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 2, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


if __name__ == "__main__":
    png(FOLDER / "blazing_bookshelf.png", SIDE)
