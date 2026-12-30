#!/usr/bin/env python3
"""Draws the 16x16 Rustbucket icon (#124) into common/src/main/resources/assets/bentenmod/textures/item.

Run from the repo root:  python3 tools/item-icons/rustbucket.py
Pillow only, deterministic. A side view of the camper: cream body, green stripe, dark windows.
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "common/src/main/resources/assets/bentenmod/textures/item/rustbucket.png"

# o outline, c cream, s cream shade, g green, w window, t tyre, h hub, l lamp
ROWS = [
    "................",
    "................",
    "................",
    ".oooooooooooo...",
    ".occccccccccco..",
    ".ocwwcwwccwwwo..",
    ".ocwwcwwccwwwco.",
    ".occcccccccccco.",
    ".oggggggggggggo.",
    ".occcccccccccclo",
    ".osssssssssssso.",
    ".oottoooooottoo.",
    "...thht....thht.",
    "....tt......tt..",
    "................",
    "................",
]
PAL = {"o": (38, 36, 32), "c": (232, 224, 198), "s": (184, 174, 148), "g": (62, 142, 74), "w": (72, 112, 138),
       "t": (30, 30, 34), "h": (150, 154, 160), "l": (255, 196, 64)}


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
