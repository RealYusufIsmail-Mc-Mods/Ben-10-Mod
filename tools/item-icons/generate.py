#!/usr/bin/env python3
"""Draws the 16x16 Omnitrix item icons into common/src/main/resources/assets/bentenmod/textures/item.

Run from the repo root:  python3 tools/item-icons/generate.py
Writes (overwrites): omnitrix_watch_icon.png, omnitrix.png (Omnitrix Ingot), raw_omnitrix.png,
omnitrix_core.png. Pillow only. The apple and guide icons are left as they are.
"""
import math
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "common/src/main/resources/assets/bentenmod/textures/item"

# Omnitrix palette.
OUTLINE = (10, 14, 13)
GUN_D = (30, 36, 38)
GUN_M = (52, 60, 63)
GUN_L = (84, 96, 101)
GUN_H = (132, 146, 152)
GREEN = (57, 231, 95)
GREEN_M = (30, 170, 66)
GREEN_D = (14, 96, 40)
WHITE = (232, 255, 238)
STONE_D = (38, 41, 44)
STONE_M = (62, 67, 72)
STONE_L = (88, 95, 101)


def canvas():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def put(im, x, y, c):
    if 0 <= x < 16 and 0 <= y < 16:
        im.putpixel((x, y), tuple(c[:3]) + (255,))


def darken(c, f):
    return tuple(int(v * f) for v in c[:3])


def outline(im, factor=0.4):
    """Darkens every opaque pixel that touches transparency (4-neighbourhood)."""
    src = im.copy()
    for y in range(16):
        for x in range(16):
            if src.getpixel((x, y))[3] == 0:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if not (0 <= nx < 16 and 0 <= ny < 16) or src.getpixel((nx, ny))[3] == 0:
                    put(im, x, y, darken(src.getpixel((x, y)), factor))
                    break


def paint(rows, pal):
    im = canvas()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in pal:
                put(im, x, y, pal[ch])
    return im


# Vanilla ingot silhouette, with the shading baked into the rows.
INGOT = [
    "................",
    "................",
    "..........hh....",
    ".......hhhhhl...",
    "....hhhhhhhhll..",
    ".hhhhhhhhhhhlll.",
    "hhhhhhlllllllllm",
    "mmmmmmmmmmmmmmmd",
    "mgggggggggggggGd",
    "mGGGGGGGGGGGGGGd",
    "mmmmmmmmmmmmmmd.",
    ".mmmmmmmmmmmdd..",
    "..ddddddddd.....",
    "...dddd.........",
    "................",
    "................",
]


def ingot():
    pal = {"h": GUN_H, "l": GUN_L, "m": GUN_M, "d": GUN_D, "g": GREEN, "G": GREEN_D}
    im = paint(INGOT, pal)
    outline(im, 0.45)
    put(im, 11, 3, (190, 205, 210))
    put(im, 5, 5, (190, 205, 210))
    return im


# Vanilla raw-ore silhouette in dark stone with green flecks and metal glints.
RAW = [
    "................",
    "..#####.........",
    ".#########......",
    ".############...",
    "##############..",
    "###############.",
    "###############.",
    "###############.",
    "###############.",
    "###############.",
    "################",
    ".###############",
    "..####..########",
    ".........######.",
    "..........####..",
    "................",
]
RAW_GREEN = [(4, 4), (5, 4), (4, 5), (9, 3), (10, 3), (10, 4), (7, 8), (8, 8), (7, 9), (12, 9), (13, 10),
             (12, 11), (3, 8), (11, 6), (3, 7)]
RAW_METAL = [(6, 3), (2, 5), (8, 6), (5, 9), (10, 8), (13, 12), (11, 13)]
RAW_PIT = [(7, 5), (5, 7), (9, 10), (3, 4), (12, 7), (6, 11), (11, 12)]


def raw():
    im = canvas()
    for y, row in enumerate(RAW):
        for x, ch in enumerate(row):
            if ch != "#":
                continue
            # Light from the top left: lighter on the upper left, darker to the lower right.
            t = (x + y * 1.2) / (15 + 14 * 1.2)
            c = STONE_L if t < 0.30 else STONE_M if t < 0.62 else STONE_D
            if (x * 7 + y * 13) % 5 == 0:
                c = STONE_M if c == STONE_D else STONE_D if c == STONE_L else c
            put(im, x, y, c)
    for p in RAW_PIT:
        put(im, p[0], p[1], STONE_D)
    for p in RAW_METAL:
        put(im, p[0], p[1], GUN_H)
    for p in RAW_GREEN:
        put(im, p[0], p[1], GREEN)
    for x, y in RAW_GREEN:
        if (x, y + 1) not in RAW_GREEN and RAW[y + 1][x] == "#":
            put(im, x, y + 1, GREEN_D)
    outline(im, 0.4)
    return im


def core():
    """A green diamond crystal inside a pointy-top hexagonal dark casing."""
    im = canvas()
    cx, cy = 7.5, 7.5
    for y in range(16):
        for x in range(16):
            dx, dy = abs(x - cx), abs(y - cy)
            if dx <= 6.1 and dy + dx * 0.5 <= 7.1:
                put(im, x, y, GUN_L if (x + y) < 11 else GUN_M if (x + y) < 17 else GUN_D)
            if dx + dy * 0.85 <= 4.6:
                put(im, x, y, GREEN if (x + y) <= 15 else GREEN_M if (x + y) <= 18 else GREEN_D)
    for p in ((6, 5), (7, 4), (6, 6), (7, 5)):
        put(im, p[0], p[1], WHITE)
    for p in ((7, 1), (8, 1), (7, 14), (8, 14), (2, 5), (13, 5), (2, 10), (13, 10)):
        put(im, p[0], p[1], GUN_H)
    outline(im, 0.4)
    return im


HOURGLASS = [
    "WWWWWWW",
    ".WWWWW.",
    "..WWW..",
    "...W...",
    "..WWW..",
    ".WWWWW.",
    "WWWWWWW",
]


def watch():
    """Top-down watch: vertical green and black strap, round bezel, white hourglass."""
    im = canvas()
    for y in range(16):
        for x in range(4, 12):
            c = GUN_D
            if x in (4, 11):
                c = OUTLINE
            elif x in (5, 10):
                c = GUN_M
            if x in (7, 8):
                c = GREEN if (y <= 2 or y >= 13) else GUN_D
            put(im, x, y, c)
    for x in (7, 8):
        put(im, x, 0, GREEN_M)
        put(im, x, 15, GREEN_M)
    cx = cy = 7.5
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d <= 7.0:
                if d > 6.0:
                    c = OUTLINE
                elif d > 4.9:
                    c = GREEN if (x + y) < 15 else GREEN_M
                elif d > 4.3:
                    c = OUTLINE
                else:
                    c = (11, 24, 17)
                put(im, x, y, c)
    for j, row in enumerate(HOURGLASS):
        for i, ch in enumerate(row):
            if ch == "W":
                put(im, 4 + i, 4 + j, GREEN if j in (1, 5) else WHITE)
    put(im, 3, 4, WHITE)
    put(im, 4, 3, WHITE)
    return im


ITEMS = {
    "omnitrix_watch_icon": watch,
    "omnitrix": ingot,
    "raw_omnitrix": raw,
    "omnitrix_core": core,
}


def main():
    for name, fn in ITEMS.items():
        fn().save(OUT / f"{name}.png")
        print("wrote", name)


if __name__ == "__main__":
    main()
