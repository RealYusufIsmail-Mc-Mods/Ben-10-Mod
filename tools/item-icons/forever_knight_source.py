#!/usr/bin/env python3
"""Draws the 16x16 source silhouette of the Forever Knight Sword (#135) into tool-src/.

Run from the repo root:  python3 tools/item-icons/forever_knight_source.py
Then run `python3 tools/item-icons/tools.py --only forever_knight_sword` to polish it into the item
texture with the same ramp, light and handle as every other tool. Deterministic and numpy/Pillow only.

A plain arming sword, point to the top right like the other swords: a straight steel blade with a
fuller, a dark crossguard, a brown grip and a steel pommel.
"""
from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parent / "tool-src" / "forever_knight_sword.png"

OUTLINE = (30, 32, 40, 255)
STEEL_HI = (214, 220, 232, 255)
STEEL = (160, 166, 180, 255)
STEEL_LO = (104, 110, 126, 255)
GUARD = (120, 126, 142, 255)
GUARD_HI = (190, 196, 210, 255)
GRIP = (104, 78, 30, 255)
JEWEL = (150, 150, 168, 255)


def main():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = im.load()

    def put(x, y, c):
        if 0 <= x < 16 and 0 <= y < 16:
            px[x, y] = c

    # blade: a 2 px wide diagonal from the guard up to the tip, light along the top-left edge
    for i in range(9):
        x, y = 5 + i, 10 - i
        put(x, y, STEEL_HI)
        put(x + 1, y, STEEL)
        put(x + 2, y, STEEL_LO if i < 8 else OUTLINE)
        put(x + 1, y + 1, STEEL_LO)
    put(14, 1, STEEL_HI)
    put(15, 0, STEEL)
    put(15, 1, STEEL_LO)
    # crossguard: perpendicular to the blade, two steps wide
    for k in range(-3, 4):
        x, y = 4 + k, 11 + k
        put(x, y, GUARD_HI if k < 0 else GUARD)
        put(x + 1, y, GUARD)
    # grip and pommel
    for k in range(3):
        put(3 - k, 12 + k + 1, GRIP)
        put(2 - k, 12 + k + 1, GRIP)
    put(0, 15, JEWEL)
    put(1, 15, JEWEL)
    OUT.parent.mkdir(exist_ok=True)
    im.save(OUT, optimize=True)
    for y in range(16):
        print("".join("#" if px[x, y][3] else "." for x in range(16)))


if __name__ == "__main__":
    main()
