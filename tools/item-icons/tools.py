#!/usr/bin/env python3
"""Polishes the tool textures (#140) into common/src/main/resources/assets/bentenmod/textures/item.

Run from the repo root:  python3 tools/item-icons/tools.py
Needs numpy and Pillow. Deterministic: the same inputs always give the same PNGs.

The sources are the original 16x16 PNGs kept in tools/item-icons/tool-src/. They are the record of each
tool's silhouette and palette, so the script never reads its own output and can be re-run at any time.

* Every tool except the two swords below stays 16x16: palette snapped to a small ramp, orphan pixels
  removed, a consistent top-left light (rim light on edges facing up or left, shade on edges facing
  down or right) and one shared handle ramp.
* ASCALON (`sword`) and the Heatblast Sword (`heatblast_sword`) are redrawn at 32x32 from the same
  silhouette: the source is upscaled with Scale2x (diagonals stay clean), then the blade gets a bevelled
  ramp with a fuller, the guard and grip get rim light, shade and wrap lines, and a 1px outline is rebuilt.
  The item models for these two get larger in-hand transforms in ModItemModelProvider.

Options: --check lists the files it would write without writing them.
"""
import argparse
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
SRC = ROOT / "tools/item-icons/tool-src"
OUT = ROOT / "common/src/main/resources/assets/bentenmod/textures/item"

BIG = ("sword", "heatblast_sword")  # redrawn at 32x32
SMALL = (
    "axe",
    "black_diamond_axe", "black_diamond_hoe", "black_diamond_pickaxe", "black_diamond_shovel", "black_diamond_sword",
    "imperium_axe", "imperium_pickaxe", "imperium_pickaxe_upgraded", "imperium_sword",
    "infinitum_axe", "infinitum_hoe", "infinitum_pickaxe", "infinitum_shovel", "infinitum_sword",
    "forever_knight_sword",
)

# One handle ramp for every tool: dark end cap, shade, base, light.
HANDLE_CAP = (40, 30, 11)
HANDLE_SHADE = (73, 54, 21)
HANDLE_BASE = (104, 78, 30)
HANDLE_LIGHT = (137, 103, 39)

NEIGH4 = ((0, -1), (-1, 0), (1, 0), (0, 1))  # up, left, right, down
NEIGH8 = tuple((dx, dy) for dy in (-1, 0, 1) for dx in (-1, 0, 1) if dx or dy)


def load(path):
    return np.array(Image.open(path).convert("RGBA"), dtype=np.int32)


def save(arr, path):
    Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA").save(path, optimize=True)


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def opaque(a, x, y):
    h, w = a.shape[:2]
    return 0 <= x < w and 0 <= y < h and a[y, x, 3] > 0


def is_handle(c):
    """The brown wooden handle shared by every tool."""
    r, g, b = int(c[0]), int(c[1]), int(c[2])
    return r > 0 and r <= 150 and abs(g / r - 0.75) < 0.05 and b / r < 0.45 and r - b > 25


def shade_to(c, f):
    return [int(max(0, min(255, v * f))) for v in c[:3]] + [255]


def remove_orphans(a):
    h, w = a.shape[:2]
    out = a.copy()
    for y in range(h):
        for x in range(w):
            if a[y, x, 3] and not any(opaque(a, x + dx, y + dy) for dx, dy in NEIGH8):
                out[y, x] = 0
    return out


def kmeans_snap(colors, k):
    """Deterministic k-means over a list of (r,g,b) with a luminance-quantile start. Returns the centres."""
    pts = np.array(colors, dtype=float)
    uniq = sorted({tuple(c) for c in colors}, key=lum)
    if len(uniq) <= k:
        return [np.array(u, dtype=float) for u in uniq]
    centres = np.array([uniq[int(i * (len(uniq) - 1) / (k - 1))] for i in range(k)], dtype=float)
    for _ in range(20):
        d = ((pts[:, None, :] - centres[None]) ** 2).sum(-1)
        lab = d.argmin(1)
        new = np.array([pts[lab == i].mean(0) if (lab == i).any() else centres[i] for i in range(k)])
        if np.allclose(new, centres):
            break
        centres = new
    return [np.round(c) for c in sorted(centres, key=lum)]


def snap(c, centres):
    d = [sum((float(c[i]) - float(m[i])) ** 2 for i in range(3)) for m in centres]
    m = centres[int(np.argmin(d))]
    return [int(m[0]), int(m[1]), int(m[2]), 255]


def polish_small(a):
    """16x16 finish: ramp snap, orphan removal, top-left light, shared handle ramp."""
    a = remove_orphans(a)
    h, w = a.shape[:2]
    handle = np.zeros((h, w), bool)
    for y in range(h):
        for x in range(w):
            if a[y, x, 3] and is_handle(a[y, x]):
                handle[y, x] = True
    head_px = [tuple(a[y, x, :3]) for y in range(h) for x in range(w) if a[y, x, 3] and not handle[y, x]]
    centres = kmeans_snap(head_px, 5) if head_px else []
    out = np.zeros_like(a)
    dark_cut = 62  # luminance under this is already an outline colour: leave it alone
    for y in range(h):
        for x in range(w):
            if not a[y, x, 3] or handle[y, x]:
                continue
            c = snap(a[y, x], centres)
            if lum(c) >= dark_cut:
                up, left = not opaque(a, x, y - 1), not opaque(a, x - 1, y)
                down, right = not opaque(a, x, y + 1), not opaque(a, x + 1, y)
                lit, shaded = up or left, down or right
                if lit and not shaded:
                    c = shade_to(c, 1.18)
                elif shaded and not lit:
                    c = shade_to(c, 0.78)
            out[y, x] = c
    # Handle: slice by x - y, light on the top-left face, shade on the bottom-right, dark end cap.
    cells = [(x, y) for y in range(h) for x in range(w) if handle[y, x]]
    lowest = max(x - y for x, y in cells) if cells else 0
    by_slice = {}
    for x, y in cells:
        by_slice.setdefault(x - y, []).append((x, y))
    for s, px in by_slice.items():
        px.sort(key=lambda p: p[0] + p[1])
        n = len(px)
        for i, (x, y) in enumerate(px):
            if n == 1:
                c = HANDLE_BASE
            elif i == 0:
                c = HANDLE_LIGHT
            elif i == n - 1:
                c = HANDLE_SHADE
            else:
                c = HANDLE_BASE
            out[y, x] = list(c) + [255]
    lowest_slice = min(by_slice) if by_slice else 0
    for s in (lowest_slice, lowest_slice + 1):
        for x, y in by_slice.get(s, []):
            out[y, x] = list(HANDLE_CAP) + [255]
    return out


# ---------------------------------------------------------------------------------------------------
# 32x32 swords


def epx(a):
    """Scale2x (EPX): doubles the size and keeps diagonal edges clean."""
    h, w = a.shape[:2]
    out = np.zeros((h * 2, w * 2, 4), dtype=np.int32)

    def px(x, y):
        if 0 <= x < w and 0 <= y < h:
            return tuple(a[y, x])
        return (0, 0, 0, 0)

    for y in range(h):
        for x in range(w):
            p = px(x, y)
            up, right, left, down = px(x, y - 1), px(x + 1, y), px(x - 1, y), px(x, y + 1)
            e1 = e2 = e3 = e4 = p
            if left == up and left != down and up != right:
                e1 = up
            if up == right and up != left and right != down:
                e2 = right
            if down == left and down != right and left != up:
                e3 = left
            if right == down and right != up and down != left:
                e4 = down
            out[2 * y, 2 * x], out[2 * y, 2 * x + 1] = e1, e2
            out[2 * y + 1, 2 * x], out[2 * y + 1, 2 * x + 1] = e3, e4
    return out


def smooth_mask(mask):
    """Removes single-pixel nubs and fills single-pixel notches left by the upscale."""
    h, w = mask.shape
    for _ in range(2):
        nxt = mask.copy()
        for y in range(h):
            for x in range(w):
                n4 = sum(
                    1 for dx, dy in NEIGH4 if 0 <= x + dx < w and 0 <= y + dy < h and mask[y + dy, x + dx]
                )
                if mask[y, x] and n4 <= 1:
                    nxt[y, x] = False
                elif not mask[y, x] and n4 == 4:
                    nxt[y, x] = True
        mask = nxt
    return mask


def dist_seg(px, py, ax, ay, bx, by):
    """Distance from a point to a segment, and the position t along it (0..1)."""
    dx, dy = bx - ax, by - ay
    t = max(0.0, min(1.0, ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy)))
    cx, cy = ax + t * dx, ay + t * dy
    return ((px - cx) ** 2 + (py - cy) ** 2) ** 0.5, t


# Hilt geometry on the 32x32 grid, taken from the 16x16 source: a cross guard on the "\" diagonal through
# (10.5, 20.5), a grip running down-left from it and a round pommel in the bottom-left corner.
GUARD_A, GUARD_B, GUARD_C = (4.0, 14.0), (17.0, 27.0), (10.5, 20.5)
GRIP_A, GRIP_B = (9.0, 22.0), (4.5, 26.5)
POMMEL, POMMEL_R = (2.8, 28.2), 3.1
BLADE_LO, BLADE_HI = 26, 36  # blade covers the diagonals a = x + y in this range


def build_big(src, spec):
    """Redraws one sword at 32x32: blade from the upscaled source silhouette, hilt drawn to match it."""
    up = epx(remove_orphans(src))
    sil = smooth_mask(up[:, :, 3] > 0)
    h, w = sil.shape
    out = np.zeros((h, w, 4), dtype=np.int32)
    blade = np.zeros((h, w), bool)
    for y in range(h):
        for x in range(w):
            s, a = x - y, x + y
            if BLADE_LO <= a <= BLADE_HI and (sil[y, x] and s >= -5 or -12 <= s < -5):
                blade[y, x] = True
    # Hilt masks: 1 guard, 2 grip, 3 pommel (drawn in that order, later wins).
    hilt = np.zeros((h, w), np.int8)
    along = np.zeros((h, w))
    across = np.zeros((h, w))
    for y in range(h):
        for x in range(w):
            px, py = x + 0.5, y + 0.5
            d, t = dist_seg(px, py, *GRIP_A, *GRIP_B)
            if d <= 1.7:
                hilt[y, x], along[y, x], across[y, x] = 2, t, ((px - GRIP_A[0]) * 0.707 + (py - GRIP_A[1]) * 0.707)
            d, t = dist_seg(px, py, *GUARD_A, *GUARD_B)
            flare = 3.0 if (t < 0.12 or t > 0.88) else 2.4
            if d <= flare:
                hilt[y, x], along[y, x] = 1, t
                across[y, x] = (px - GUARD_C[0]) * 0.707 - (py - GUARD_C[1]) * 0.707
            if (px - POMMEL[0]) ** 2 + (py - POMMEL[1]) ** 2 <= POMMEL_R ** 2:
                hilt[y, x] = 3
    is_hilt = hilt > 0
    shape = blade | is_hilt

    def inside(x, y):
        return 0 <= x < w and 0 <= y < h and shape[y, x]

    outline = spec["outline"]
    tip = max(x - y for y in range(h) for x in range(w) if blade[y, x])
    # Blade: one diagonal line per value of a, light on the top-left, groove (fuller) in the middle.
    for y in range(h):
        for x in range(w):
            if blade[y, x] and not is_hilt[y, x]:
                k = (x - y + 16) / (tip + 16)  # 0 at the guard, 1 at the tip
                col = spec["lines"][x + y - BLADE_LO](k)
                if x - y >= tip - 2:
                    col = tuple(min(255, int(v * 1.08)) for v in col)
                out[y, x] = list(col) + [255]
    # Hilt shading.
    m = spec["metal"]
    for y in range(h):
        for x in range(w):
            kind = hilt[y, x]
            if not kind:
                continue
            if kind == 1:  # guard: lit on the upper-right face, shaded on the lower-left
                u = across[y, x]
                col = m["hi"] if u > 1.4 else m["base"] if u > -0.9 else m["shade"]
                if along[y, x] < 0.12 or along[y, x] > 0.88:
                    col = m["hi"] if u > 0 else m["base"]  # end caps catch the light
            elif kind == 2:  # grip: wrap lines every three pixels along its length
                wrap = along[y, x] > 0.45 and int(along[y, x] * 15) % 3 == 0
                col = spec["wrap"] if wrap else spec["grip"]
            else:  # pommel: sphere lit from the top-left
                ox, oy = x + 0.5 - POMMEL[0], y + 0.5 - POMMEL[1]
                v = (ox + oy) / (2 * POMMEL_R)
                col = m["hi"] if v < -0.28 else m["shade"] if v > 0.3 else m["base"]
            out[y, x] = list(col) + [255]
    spec["decorate"](out, hilt, is_hilt)
    # 1px outline: around the whole sword, and around the hilt where it overlaps the blade.
    for y in range(h):
        for x in range(w):
            if not shape[y, x]:
                continue
            edge = any(not inside(x + dx, y + dy) for dx, dy in NEIGH4)
            if is_hilt[y, x]:
                edge = edge or any(
                    inside(x + dx, y + dy) and not is_hilt[y + dy, x + dx] for dx, dy in NEIGH4
                )
                # Inside the hilt, a pommel meeting a grip keeps a separating line too.
                edge = edge or any(
                    inside(x + dx, y + dy) and hilt[y + dy, x + dx] == 3 and hilt[y, x] != 3 for dx, dy in NEIGH4
                )
            if edge:
                out[y, x] = list(outline) + [255]
    return out


def put_gem(out, cx, cy, base, hi, lo):
    """A 3x3 diamond gem: lit pixel top-left, shaded pixel bottom-right."""
    for dx, dy in ((0, 0), (-1, 0), (1, 0), (0, -1), (0, 1)):
        out[cy + dy, cx + dx] = list(base) + [255]
    out[cy - 1, cx] = list(hi) + [255]
    out[cy, cx - 1] = list(hi) + [255]
    out[cy + 1, cx] = list(lo) + [255]
    out[cy, cx + 1] = list(lo) + [255]


def ascalon_decorate(out, hilt, is_hilt):
    put_gem(out, 10, 20, (225, 20, 28), (255, 150, 150), (140, 0, 12))


def heat_decorate(out, hilt, is_hilt):
    put_gem(out, 10, 20, (76, 255, 0), (190, 255, 150), (20, 130, 0))
    # Guard: the source's green and black checker. Each source pixel is a 2x2 cell here, so cells run
    # along the guard (cu) and across it (cv); a cell is green when cu + cv is even, black otherwise.
    guard_len = ((GUARD_B[0] - GUARD_A[0]) ** 2 + (GUARD_B[1] - GUARD_A[1]) ** 2) ** 0.5
    for y in range(32):
        for x in range(32):
            if hilt[y, x] != 1 or (x - 10) ** 2 + (y - 20) ** 2 <= 5:
                continue
            px, py = x + 0.5, y + 0.5
            _, t = dist_seg(px, py, *GUARD_A, *GUARD_B)
            across = (px - GUARD_C[0]) * 0.707 - (py - GUARD_C[1]) * 0.707
            cu = int(t * guard_len // 2)
            cv = int((across + 4.0) // 2)
            out[y, x] = [76, 255, 0, 255] if (cu + cv) % 2 == 0 else [0, 0, 0, 255]
    out[28, 3] = [255, 106, 0, 255]  # the orange spark on the pommel


def ramp(*c):
    return lambda k: c


def heat_fuller(bright, dark):
    near, far = np.array(bright), np.array(dark)
    return lambda k: tuple(int(v) for v in near * (1 - k) + far * k)


# Line colours for a = 26..36, top-left to bottom-right; each is a function of k (guard 0 .. tip 1).
ASCALON = {
    "outline": (12, 12, 14),
    "metal": {"hi": (138, 140, 154), "base": (76, 78, 90), "shade": (44, 45, 54)},
    "grip": (46, 46, 54),
    "wrap": (28, 28, 34),
    "lines": [
        ramp(12, 12, 14),
        ramp(255, 255, 255),
        ramp(255, 255, 255),
        ramp(238, 238, 244),
        ramp(205, 207, 216),
        ramp(150, 154, 168),  # fuller
        ramp(178, 182, 194),
        ramp(214, 216, 224),
        ramp(194, 196, 208),
        ramp(168, 171, 184),
        ramp(12, 12, 14),
    ],
}
ASCALON["decorate"] = ascalon_decorate

HEATBLAST = {
    "outline": (14, 14, 14),
    "metal": {"hi": (82, 82, 90), "base": (42, 42, 48), "shade": (24, 24, 28)},
    "grip": (30, 30, 34),
    "wrap": (255, 106, 0),
    "lines": [
        ramp(14, 14, 14),
        ramp(170, 255, 120),
        ramp(76, 255, 0),
        ramp(76, 255, 0),
        ramp(34, 170, 0),
        heat_fuller((255, 190, 20), (255, 96, 0)),
        heat_fuller((255, 140, 0), (230, 80, 0)),
        ramp(58, 214, 0),
        ramp(46, 178, 0),
        ramp(32, 142, 0),
        ramp(14, 14, 14),
    ],
}
HEATBLAST["decorate"] = heat_decorate

SPECS = {"sword": ASCALON, "heatblast_sword": HEATBLAST}


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--check", action="store_true", help="list outputs without writing")
    ap.add_argument("--only", nargs="+", metavar="NAME", help="polish just these tools")
    args = ap.parse_args()
    for name in SMALL + BIG:
        if args.only and name not in args.only:
            continue
        src = load(SRC / f"{name}.png")
        out = build_big(src, SPECS[name]) if name in BIG else polish_small(src)
        path = OUT / f"{name}.png"
        if args.check:
            print("would write", path, out.shape[1], "x", out.shape[0])
            continue
        save(out, path)
        print("wrote", path.relative_to(ROOT), f"{out.shape[1]}x{out.shape[0]}")


if __name__ == "__main__":
    main()
