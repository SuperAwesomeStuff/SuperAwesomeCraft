"""Boxes, UVs and pixel painting the way Minecraft's ModelPart does it. y points down, the front is -z, minX is his right."""
import math, zlib
import numpy as np

FACES = ("west", "north", "east", "south", "top", "bottom")

def rgb(h):
    h = h.lstrip("#"); return tuple(int(h[i:i+2], 16) for i in (0, 2, 4))
def pal(s): return [rgb(x) for x in s.split()]

class Paint:
    """One box's faces. rgb 0-255, a 0/1, glow 0/1. The four sides are one strip, so folds run round corners."""
    def __init__(s, w, h, d, seed):
        s.w, s.h, s.d = w, h, d
        s.rng = np.random.default_rng(seed)
        s.strip = np.zeros((h, 2*(w+d), 5)); s.strip[..., 3] = 1
        s.top = np.zeros((d, w, 5)); s.top[..., 3] = 1
        s.bottom = np.zeros((d, w, 5)); s.bottom[..., 3] = 1
    def face(s, n):
        w, d = s.w, s.d
        return {"west": s.strip[:, :d], "north": s.strip[:, d:d+w], "east": s.strip[:, d+w:2*d+w], "south": s.strip[:, 2*d+w:],
                "top": s.top, "bottom": s.bottom}[n]
    def noise(s, shape, amp=1.0):
        """Blobs two pixels wide with a little grain."""
        h, w = shape
        big = s.rng.random((h//2+2, w//2+2)).repeat(2, 0).repeat(2, 1)[:h, :w]
        return ((big*0.7 + s.rng.random(shape)*0.3) - 0.5)*2*amp
    def put(s, arr, idx, p):
        i = np.clip(np.rint(idx), 0, len(p)-1).astype(int)
        arr[..., :3] = np.array(p)[i]

def art(rows, key, face="north", at=(0, 0)):
    def f(P):
        a = P.face(face)
        for r, row in enumerate(rows):
            for c, ch in enumerate(row):
                y, x = r+at[1], c+at[0]
                if ch == " " or y >= a.shape[0] or x >= a.shape[1]: continue
                v = key[ch]
                if v is None: a[y, x, 3] = 0
                elif isinstance(v, tuple) and len(v) == 2: a[y, x, :3] = v[0]; a[y, x, 3:] = 1
                else: a[y, x, :3] = v; a[y, x, 3] = 1; a[y, x, 4] = 0
    return f
def glow(h): return (rgb(h), 1)

def solid(p, base=None, amp=0.9, fall=0.5):
    """Stone, bone, metal, skin: blotches, lit from above."""
    def f(P):
        b = (len(p)-1)/2 if base is None else base
        for arr in (P.strip, P.top, P.bottom):
            h, w = arr.shape[:2]
            if h == 0 or w == 0: continue
            g = np.linspace(fall, -fall, h)[:, None] if arr is P.strip and h > 1 else np.full((h, 1), 0.6 if arr is P.top else -0.8)
            P.put(arr, b + g + P.noise((h, w), amp), p)
    return f

def cloth(p, folds=(2, 3, 2, 1, 2, 2, 3, 1, 1, 2), fall=0.9, amp=0.35, shift=0):
    """Vertical folds that run round the corners, now and then slipping a pixel sideways."""
    def f(P):
        h, n = P.strip.shape[:2]
        mid = (len(p)-1)/2 - 2 + shift
        off = P.rng.integers(len(folds)); idx = np.zeros((h, n))
        for y in range(h):
            if y and P.rng.random() < 0.12: off += P.rng.choice((-1, 1))
            idx[y] = [folds[(x+off) % len(folds)] for x in range(n)]
        P.put(P.strip, idx + mid + np.linspace(fall, -fall, h)[:, None] + P.noise((h, n), amp), p)
        for arr, b in ((P.top, 2.8), (P.bottom, 0)):
            if arr.size: P.put(arr, b + mid + P.noise(arr.shape[:2], 0.6), p)
    return f

def band(y, p, h=1, faces=("west", "north", "east", "south"), base=None):
    """A row of trim. A negative y counts from the bottom."""
    def f(P):
        for n in faces:
            a = P.face(n); r = y if y >= 0 else a.shape[0]+y
            P.put(a[r:r+h], ((len(p)-1)/2 if base is None else base) + P.noise((h, a.shape[1]), 0.9), p)
    return f
def edge(p, faces, sides="lr"):
    def f(P):
        for n in faces:
            a = P.face(n)
            for k, sl in (("l", np.s_[:, :1]), ("r", np.s_[:, -1:]), ("t", np.s_[:1, :]), ("b", np.s_[-1:, :])):
                if k in sides: P.put(a[sl], (len(p)-1)/2 + P.noise(a[sl].shape[:2], 0.9), p)
    return f
def tatter(depth, chance=0.6, faces=("west", "north", "east", "south")):
    """Bites out of the hem, in runs, deepest in the middle of a run."""
    def f(P):
        for n in faces:
            a = P.face(n); h, w = a.shape[:2]; cut = 0
            for x in range(w):
                cut = int(np.clip(cut + P.rng.integers(-2, 3), 0, depth)) if P.rng.random() < chance else cut
                if cut: a[h-cut:, x, 3] = 0
        P.bottom[..., 3] = 0
    return f
def clear(*faces):
    def f(P):
        for n in faces: P.face(n)[..., 3] = 0
    return f
def specks(p, n, faces=("north", "west", "east", "south")):
    def f(P):
        for _ in range(n):
            a = P.face(faces[P.rng.integers(len(faces))]); h, w = a.shape[:2]
            if h and w:
                y, x = P.rng.integers(h), P.rng.integers(w); a[y, x, :3] = p[P.rng.integers(len(p))]
    return f
def tint(p, faces):
    """Repaints whole faces in another material."""
    def f(P):
        for n in faces:
            a = P.face(n); P.put(a, (len(p)-1)/2 + np.linspace(.5, -.5, a.shape[0])[:, None] + P.noise(a.shape[:2], 0.9), p)
    return f

def turn(x, y, z):
    """The same order as ModelPart: x first, z last."""
    c, q = math.cos, math.sin
    return (np.array([[c(z), -q(z), 0], [q(z), c(z), 0], [0, 0, 1]]) @ np.array([[c(y), 0, q(y)], [0, 1, 0], [-q(y), 0, c(y)]])
            @ np.array([[1, 0, 0], [0, c(x), -q(x)], [0, q(x), c(x)]]))

class Look:
    def __init__(s, name, lean, size=(128, 96)):
        s.name, s.lean, s.size, s.parts, s.boxes = name, lean, size, {}, []
    def part(s, name, parent, pivot, rot=(0, 0, 0)):
        s.parts[name] = dict(parent=parent, pivot=pivot, rot=rot); return name
    def box(s, part, at, size, *paint, grow=0.0, shell=False):
        """shell: the shield is drawn round this one."""
        s.boxes.append(dict(part=part, at=at, size=size, paint=paint, grow=grow, shell=shell))
    def bake(s):
        W, H = s.size; atlas = np.zeros((H, W, 5)); x = y = row = 0
        for i, b in sorted(enumerate(s.boxes), key=lambda t: -(t[1]["size"][1]+t[1]["size"][2])):
            w, h, d = b["size"]; tw, th = 2*(w+d), h+d
            if x+tw > W: x, y, row = 0, y+row, 0
            assert y+th <= H, f"{s.name}: texture full"
            P = Paint(w, h, d, zlib.crc32(f"{s.name}{i}".encode()))
            for f in b["paint"]: f(P)
            b["uv"] = (x, y)
            atlas[y+d:y+d+h, x:x+tw] = P.strip
            atlas[y:y+d, x+d:x+d+w] = P.top
            atlas[y:y+d, x+d+w:x+d+2*w] = P.bottom
            x += tw; row = max(row, th)
        atlas[atlas[..., 3] == 0] = 0
        s.atlas = atlas
        return s
    def matrices(s, pose):
        out = {}
        def m(n):
            if n is None: return np.eye(4)
            if n in out: return out[n]
            p = s.parts[n]; v = pose.get(n)
            R = v if isinstance(v, np.ndarray) else turn(*(v or p["rot"]))
            M = np.eye(4); M[:3, :3] = R; M[:3, 3] = p["pivot"]
            out[n] = m(p["parent"]) @ M; return out[n]
        for n in s.parts: m(n)
        return out
    def quads(s, pose):
        """[(4 points in model space, 4 uvs)], the same corners and UVs as ModelPart.Cube."""
        ms, res = s.matrices(pose), []
        W, H = s.size
        for b in s.boxes:
            (x0, y0, z0), (w, h, d), g = b["at"], b["size"], b["grow"]; u, v = b["uv"]
            x1, y1, z1 = x0+w+g, y0+h+g, z0+d+g; x0 -= g; y0 -= g; z0 -= g
            t0, t1, t2, t3 = (x0,y0,z0), (x1,y0,z0), (x1,y1,z0), (x0,y1,z0); l0, l1, l2, l3 = (x0,y0,z1), (x1,y0,z1), (x1,y1,z1), (x0,y1,z1)
            for c, a0, b0, a1, b1 in (((l1,l0,t0,t1), u+d, v, u+d+w, v+d), ((t2,t3,l3,l2), u+d+w, v+d, u+d+2*w, v), ((t0,l0,l3,t3), u, v+d, u+d, v+d+h),
                                  ((t1,t0,t3,t2), u+d, v+d, u+d+w, v+d+h), ((l1,t1,t2,l2), u+d+w, v+d, u+2*d+w, v+d+h), ((l0,l1,l2,l3), u+2*d+w, v+d, u+2*d+2*w, v+d+h)):
                if a0 == a1 or b0 == b1: continue
                pts = [(ms[b["part"]] @ np.array([*p, 1]))[:3] for p in c]
                res.append((pts, [(a1/W, b0/H), (a0/W, b0/H), (a0/W, b1/H), (a1/W, b1/H)]))
        return res
