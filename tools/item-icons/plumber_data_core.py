#!/usr/bin/env python3
"""Draws the 16x16 icon of the Plumber Data Core (#123) into
common/src/main/resources/assets/bentenmod/textures/item.

Run from the repo root:  python3 tools/item-icons/plumber_data_core.py
numpy and Pillow, deterministic. A steel-capped data drum with a lit green window and the Plumber
hourglass, in the charcoal and green of the Plumber gear. Light from the top left.
"""
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "common/src/main/resources/assets/bentenmod/textures/item"

# a to c steel light to shade, d to f casing, g G w the window from dim to white hot, k outline
CORE = [
    "................",
    ".....kkkkkk.....",
    "....kaaabbbk....",
    "...kaabbbbcck...",
    "...kbccccccck...",
    "...kkkkkkkkkk...",
    "...kdwGGGGgfk...",
    "...kdeGwGgefk...",
    "...kdeeGGeefk...",
    "...kdeGggGefk...",
    "...kdGgggggfk...",
    "...kkkkkkkkkk...",
    "...kaabbbbcck...",
    "....kbbbccck....",
    ".....kkkkkk.....",
    "................",
]
PALETTE = {"a": (214, 218, 226), "b": (154, 160, 171), "c": (109, 114, 124), "d": (74, 79, 91),
           "e": (47, 51, 60), "f": (31, 34, 41), "g": (29, 138, 60), "G": (47, 208, 90),
           "w": (184, 255, 200), "k": (18, 20, 25)}


def main():
    image = np.zeros((16, 16, 4), np.uint8)
    for y, row in enumerate(CORE):
        for x, key in enumerate(row):
            if key != ".":
                image[y, x] = (*PALETTE[key], 255)
    Image.fromarray(image).save(OUT / "plumber_data_core.png")


if __name__ == "__main__":
    main()
