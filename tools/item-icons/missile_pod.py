#!/usr/bin/env python3
"""Draws the 16x16 Missile Pod icon (#124) into common/src/main/resources/assets/bentenmod/textures/item.

Run from the repo root:  python3 tools/item-icons/missile_pod.py
Pillow only, deterministic. The pod on the Rustbucket's roof from above and to one side: four olive
tubes with red warheads, held by two dark straps.
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "common/src/main/resources/assets/bentenmod/textures/item/missile_pod.png"

# o outline, r red, R red shade, g olive, G olive shade, d dark, D dark shade
ROWS = [
    "................",
    "...........oo...",
    "........oo.orro.",
    ".....oo.orroorR.",
    "..oo.orroorgoogo",
    ".orroorRoogggoGo",
    ".orRoogdddddddGo",
    "..oggoDDDDDDDgo.",
    "..ogggogggoggGo.",
    "..odddddddddGGo.",
    "..oDDDDDDDDDGo..",
    "..ogGoogGogGGo..",
    "..oGGooGGoGGoo..",
    "..odddddddddo...",
    "...ooooooooo....",
    "................",
]
PAL = {"o": (30, 32, 28), "r": (192, 57, 43), "R": (138, 40, 32), "g": (108, 122, 92),
       "G": (78, 90, 68), "d": (74, 78, 86), "D": (48, 50, 56)}


def main():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(ROWS):
        assert len(row) == 16, row
        for x, ch in enumerate(row):
            if ch in PAL:
                im.putpixel((x, y), PAL[ch] + (255,))
    im.save(OUT, optimize=True)
    print("wrote", OUT)


if __name__ == "__main__":
    main()
