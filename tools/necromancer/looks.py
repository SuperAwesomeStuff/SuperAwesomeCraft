"""How he looks. shepherd() is in the game. hollow() is kept for the harder fight that players summon (docs/design-map.md)."""
import math
from kit import *

FLESH = pal("6e3f38 8f5546 ad6f57 c98a6c dba383")
ROT   = pal("3f4a2a 55632f 6d7a3b 85904d")
BONE  = pal("6f6350 978a6f b9ac8b d6cba9 ebe3c6")
DARK  = pal("120d10 1c1518 281e20")
GOLD  = pal("6e4210 a06a18 d29a2a f0c348 fce98a")
WOOD  = pal("3a271c 523828 6b4b35 876145 a47a58")
IRON  = pal("23262f 343945 494f5e 626a7b")
SOUL  = [glow("0f7f86"), glow("1fb9bd"), glow("5fe8e2"), glow("c8fffa")]
K = {"d": rgb("1c1216"), "D": rgb("0c080b"), "f": FLESH[2], "F": FLESH[3], "g": ROT[2], "G": ROT[1], "h": FLESH[1], "H": FLESH[0], "b": BONE[3], "B": BONE[4], "n": BONE[2], "m": BONE[1], "M": BONE[0],
     "w": rgb("efe6c4"), "r": rgb("7a2320"), "R": rgb("4d1416"), "1": SOUL[0], "2": SOUL[1], "3": SOUL[2], "4": SOUL[3], ".": None, "y": GOLD[2], "Y": GOLD[3], "o": GOLD[1]}

def crook(L, metal, frame):
    """The pose has to keep this and the lantern upright. The lantern hangs off the end of the hook."""
    L.part("crook", "right_arm", (0, 12, -0.5))
    L.box("crook", (-0.5, -21, -0.5), (1, 33, 1), solid(metal, amp=1.2), band(18, frame, 2), band(24, frame, 2), grow=0.25)
    for at, size in (((-1.5, -23, -0.5), (1, 3, 1)), ((-3.5, -24, -0.5), (3, 1, 1)), ((-6.5, -25, -0.5), (4, 1, 1)), ((-7.5, -24, -0.5), (1, 3, 1)), ((-6.5, -22, -0.5), (1, 1, 1))):
        L.box("crook", at, size, solid(metal, amp=1.2), grow=0.25)
    L.part("lantern", "crook", (-7, -20.5, 0))
    L.box("lantern", (-0.5, 0, -0.5), (1, 2, 1), solid(IRON))
    L.box("lantern", (-1.5, 2, -1.5), (3, 1, 3), solid(frame, amp=1.4))
    key = {**K, "m": frame[1]}
    L.box("lantern", (-2.5, 3, -2.5), (5, 6, 5), solid(frame, amp=1.4), *[art(["m121m", "12321", "23432", "12321"], key, f, (0, 1)) for f in ("west", "north", "east", "south")],
          *[edge(frame, ("west", "north", "east", "south"), "lrtb")])

def head(L, parent, at, ears=("flesh", "bone")):
    """His right half still has skin on it. The left is down to the bone, with a soul where the eye was."""
    L.part("head", parent, at)
    front = ["FFfFgbBBbb", "FfFggfbBbb", "HHHHfgmmmm", "HwDhfnD12D", "fhhffnD23D", "gffffnnDDn", "Gfff  mbbb", "HdhH  wdwd"]
    west = ["gfffFFFF", "ffgfFFfH", "fgGgffHH", "ffgfffhh", "fffhffff", "gGfffffg", "ggfffhfG", "Hhggfhhh"]
    east = ["bbBBbbnb", "bBbbbmbb", "mmnbbbbn", "Dnbbmbbn", "DnbmMmbn", "nnbbmbnm", "bbbnnbmM", "dwdnbnmM"]
    top = ["ffgbbnbBbb", "fgFgbbBBbn", "FFffgbbbBb", "gFFfbBbmbb", "GgFfgbbMbb", "fFFFfbBbbb", "FFfFgbbBbb", "FFFFfbBBbb"]
    back = ["bbBbbfFfgf", "bBbbgfffgg", "bbnbbgffff", "nbbmbfgfff", "bbmMbffhff", "nbbbffGGff", "mnbbfgghhf", "MmnnfhhHhH"]
    L.box("head", (-5, -8, -4), (10, 8, 8), solid(FLESH), art(front, K), art(west, K, "west"), art(east, K, "east"), art(top, K, "top"), art(back, K, "south"), tint(DARK, ("bottom",)))
    L.box("head", (-2, -4, -6), (4, 4, 2), solid(FLESH, amp=.6), art(["Fffb", "hdnd", "hdnd", "HhMm"], K), art(["bn", "bm", "nm", "Mm"], K, "east"), art(["Ffbb", "FfBb"], K, "top"))
    L.box("head", (2, -3, -6), (1, 3, 1), solid(BONE, 3, .6)); L.box("head", (-3, -3, -6), (1, 3, 1), solid(BONE, 3, .6))
    if ears[0]:
        L.part("right_ear", "head", (-4.8, -6, 0), (0, 0, math.radians(32)))
        L.box("right_ear", (-1, 0, -2), (1, 6, 4), solid(FLESH, 2.4), art(["Ffff", "fghf", "fhhg", "fhHf", "gfhf", "Gff."], K, "west"), art(["ffff", "hhhf", "hHhf", "fhhf", "ffgf", ".ffG"], K, "east"))
    if ears[1]:
        L.part("left_ear", "head", (4.8, -6, 0), (0, 0, math.radians(-26)))
        L.box("left_ear", (0, 0, -2), (1, 4, 4), solid(ROT, amp=1.2), art(["gGgG", "GggG", ".Gg.", "..G."], K, "east"), art(["GgGg", "GggG", ".gG.", ".G.."], K, "west"), art(["....", "....", "....", "...."], K, "north"), clear("bottom"))

def hand(L, arm, y, p, x=-1.5):
    L.box(arm, (x, y, -1.5), (3, 3, 3), solid(p, amp=.8), art(["   ", "d d"], K, "north", (0, 1)))

# ---- a stooped old shepherd in a hood
def shepherd():
    L = Look("shepherd", lean=0.36)
    C = pal("2c2338 41345a 574877 6f5e93 8c7ab0"); T = pal("8a5c24 b98535 e0b055"); I = pal("571a20 7d272b a33a38")
    L.part("hips", None, (0, 10, 0.5))
    for side, s in (("right", -1), ("left", 1)):
        L.part(f"{side}_leg", None, (2.5*s, 10, 0.5))
        L.box(f"{side}_leg", (-2.5, -0.5, -2.5), (5, 8, 5), cloth(C))
        L.box(f"{side}_leg", (-3 if s < 0 else -2.5, 6, -3.5), (5, 8, 7), cloth(C, shift=-.3), band(-3, T), tatter(2), grow=0.3, shell=True)
        L.box(f"{side}_leg", (-1.5, 11.8, -3), (3, 2, 5), solid(DARK if s < 0 else BONE))
    L.part("torso", "hips", (0, 0, 0))
    L.box("torso", (-4, -12, -2.5), (8, 13, 5), cloth(C), band(-3, I, 2), art([" b ", "bnb", " b "], K, "north", (2, 9)), shell=True)
    L.part("sash", "hips", (0, 0, -2.9), (-.09, 0, 0)); L.box("sash", (-1.5, -1, -0.5), (3, 12, 1), cloth(I, folds=(1, 2, 1)), tatter(2), band(-4, T))
    # A heavy mantle, two layers deep.
    L.part("mantle", "torso", (0, -12, 0))
    L.box("mantle", (-6, -0.5, -3.5), (12, 6, 7), cloth(C, shift=.7), band(-3, T), tatter(2), shell=True)
    L.box("mantle", (-5, -2, -4), (10, 4, 8), cloth(C, shift=1.2, fall=.4), tatter(1), grow=0.2)
    head(L, "torso", (0, -12, -2.5), ears=("flesh", "bone"))
    # The hood is open at the front and hangs in a point behind.
    L.box("head", (-6, -9, -4), (12, 9, 10), cloth(C, shift=.6), clear("bottom"), art(["            ", "            ", "  ........  "] + [" .......... "]*5 + ["  ........  "], K), grow=0.15, shell=True)
    for at, size in (((-6, -9.6, -6), (12, 2, 2)), ((-6.2, -7.6, -5.5), (1, 8, 2)), ((5.2, -7.6, -5.5), (1, 8, 2)), ((-3.5, -10.6, -5), (7, 1, 6))): L.box("head", at, size, cloth(C, shift=.9), *([edge(T, ("north",), "b")] if size[0] == 12 else []))
    L.part("hood", "head", (0, -9, 5), (0.5, 0, 0)); L.box("hood", (-4, 0, 0), (8, 5, 3), cloth(C, shift=.6)); L.box("hood", (-2.5, 4, 0.8), (5, 5, 2), cloth(C, shift=.3)); L.box("hood", (-1, 8, 1), (2, 4, 1), cloth(C), tatter(1))
    for side, s in (("right", -1), ("left", 1)):
        L.part(f"{side}_arm", "torso", (6*s, -10, 0))
        L.box(f"{side}_arm", (-1.5, 6, -1.5), (3, 5, 3), solid(ROT if s < 0 else BONE))
        L.box(f"{side}_arm", (-2, -1.5, -2), (4, 5, 4), cloth(C))
        L.box(f"{side}_arm", (-2.5, 3, -2.5), (5, 6, 5), cloth(C, shift=-.2), band(-2, T), tatter(2), shell=True)
        hand(L, f"{side}_arm", 10.5, FLESH if s < 0 else BONE)
    crook(L, WOOD, IRON)
    return L

# ---- hardly anything left but bones, and the souls inside
def hollow():
    L = Look("hollow", lean=0.12)
    C = pal("0d1718 142426 1d3335 2a4648 3a5c5c")
    L.part("hips", None, (0, 10, 0))
    L.box("hips", (-3, -1, -2), (6, 2, 4), solid(BONE, 1.8))
    # No feet: the robe just ends in rags.
    for side, s in (("right", -1), ("left", 1)):
        L.part(f"{side}_leg", None, (2.2*s, 10, 0))
        L.box(f"{side}_leg", (-2.8 if s < 0 else -2.2, 0, -3), (5, 8, 6), cloth(C), tatter(3))
        L.box(f"{side}_leg", (-2.8 if s < 0 else -2.2, 3, -3), (5, 11, 6), cloth(C, shift=-.6), tatter(6, .8), grow=-0.35)
    L.part("sash", "hips", (0, 0, -3.2)); L.box("sash", (-1.5, 0, -0.5), (3, 11, 1), cloth(C, folds=(2, 3, 2), shift=.8), tatter(4), art(["mbm", "bDb", "mbm"], K))
    L.part("torso", "hips", (0, 0, 0))
    rows = ["nbbmmbbn", "...mb...", "bbbmmbbb", "...mb...", "bbbmmbbb", "...mb...", ".bbmmbb.", "...mb...", "..bmmb.."]
    side = ["nbbn", "....", "bbbb", "....", "bbbb", "....", ".bb.", "....", "...."]
    L.box("torso", (-4, -12, -2), (8, 9, 4), solid(BONE), art(rows, K), art(rows, K, "south"), art(side, K, "west"), art(side, K, "east"), clear("bottom"))
    L.box("torso", (-0.5, -4, -0.5), (1, 4, 1), solid(BONE, 2, 1.4))
    L.part("souls", "torso", (0, -7.5, 0)); fire = [r.replace(" ", ".") for r in ("  3 ", " 34 ", "3443", "2342", "1231", " 12 ")]
    L.box("souls", (-2, -3, -1), (4, 6, 2), solid(DARK), *[art(fire, K, f) for f in ("north", "south")], *[art([r[1:3] for r in fire], K, f) for f in ("west", "east")], clear("top", "bottom"))
    L.part("mantle", "torso", (0, -12, 0))
    L.box("mantle", (-6.5, -1, -3), (13, 3, 6), cloth(C, shift=1), tatter(2), grow=0.1)
    L.part("cape", "torso", (0, -11, 2.6), (0.16, 0, 0)); L.box("cape", (-6, 0, 0), (12, 23, 1), cloth(C, fall=1.0), tatter(9, .85))
    # Bones stand out of his back like a broken halo.
    for i, (a, n) in enumerate(((-62, 8), (-38, 11), (-13, 13), (13, 10), (38, 12), (62, 7))):
        r = math.radians(a); L.part(f"spike{i}", "torso", (3.2*math.sin(r), -9.5-1.5*math.cos(r), 3), (-0.25, 0, r))
        L.box(f"spike{i}", (-0.5, -n, -0.5), (1, n, 1), solid(BONE, 2.2, 1, 1.4), grow=0.15)
        L.box(f"spike{i}", (-1, -(n//2), -1), (2, n//2, 2), solid(BONE, 1.5, 1.1, .4))
    L.part("head", "torso", (0, -12, -1.5))
    front = ["nbBBbbBBbn", "bbbBnbBbbb", "mMMmbnmMMm", "MD2DbnD2DM", "MD3DnnD3DM", "nDDMbbMDDn", "bmbb  bbmb", "wdwd  dwdw"]
    sd = ["bbBBbbnb", "bBbbbmbb", "mmnbbbbn", "Dnbbmbbn", "DnbmMmbn", "nnbbmbnm", "bbbnnbmM", "dwdnbnmM"]
    L.box("head", (-5, -8, -4), (10, 8, 8), solid(BONE, 2.6), art(front, K), art(sd, K, "east"), art([r[::-1] for r in sd], K, "west"), specks(BONE[:2], 7, ("top", "south")), tint(DARK, ("bottom",)))
    L.box("head", (-2, -4, -6), (4, 4, 2), solid(BONE, 2.8, .7), art(["bBBb", "nddn", "mDDm", "MmmM"], K))
    for s in (-1, 1):   # tusks that curl up past his snout
        x = 3 if s > 0 else -4
        L.box("head", (x, -1.6, -6.4), (1, 1, 3), solid(BONE, 3.2, .7)); L.box("head", (x+.6*s, -3.8, -6.9), (1, 3, 1), solid(BONE, 3.6, .7), grow=-.05)
    L.part("right_ear", "head", (-4.8, -6, 0), (0, 0, math.radians(32))); L.box("right_ear", (-1, 0, -2), (1, 6, 4), solid(FLESH[:3]+ROT[1:3], amp=2), tatter(3))
    L.part("left_ear", "head", (4.8, -6, 0), (0, 0, math.radians(-30))); L.box("left_ear", (0, 0, -2), (1, 3, 4), solid(FLESH[:3]+ROT[1:3], amp=2), tatter(2))
    for side, s in (("right", -1), ("left", 1)):
        L.part(f"{side}_arm", "torso", (5.5*s, -10.5, 0))
        L.box(f"{side}_arm", (-1, -1, -1), (2, 12, 2), solid(BONE, 2, 1.2), art(["MM"], K, "north", (0, 6)))
        L.box(f"{side}_arm", (-2, -1.5, -2), (4, 7, 4), cloth(C, shift=.3), tatter(4))
        hand(L, f"{side}_arm", 10.5, BONE)
    crook(L, BONE, IRON)
    return L
