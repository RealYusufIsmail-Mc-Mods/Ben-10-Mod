#!/usr/bin/env python3
"""Draws the 16x16 icon of SixSix's Wrist Blade (#135) into common/src/main/resources/assets/bentenmod/textures/item.

Run from the repo root:  python3 tools/item-icons/sixsix_wrist_blade.py
Pillow only, deterministic. A steel blade (light from the top left) sliding out of a purple gauntlet
with an amber stud, on the same diagonal as every other hand-held tool.
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "common/src/main/resources/assets/bentenmod/textures/item/sixsix_wrist_blade.png"

# o outline, w edge, s steel, d steel shade, k housing, p/P/q gauntlet light/mid/dark, a amber
ROWS = [
    ".............ooo",
    "............owso",
    "...........owwso",
    "..........owwsdo",
    ".........owwsdo.",
    "........owwsdo..",
    ".......owwsdo...",
    "......owwsdo....",
    "...oookwsdo.....",
    "..opppkkdo......",
    ".oppPPqkko......",
    ".opPaaPqko......",
    ".opPaaPqo.......",
    ".oPPPPqqo.......",
    "..oqqqqo........",
    "...oooo.........",
]
PAL = {"o": (22, 19, 30), "w": (238, 242, 250), "s": (178, 184, 200), "d": (112, 118, 136), "k": (44, 40, 58),
       "p": (147, 122, 208), "P": (99, 76, 156), "q": (64, 48, 106), "a": (255, 172, 52)}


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
