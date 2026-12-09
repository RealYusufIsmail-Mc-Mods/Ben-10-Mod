#!/usr/bin/env python3
"""Draws the 16x16 Techadon Core icon (#135) into common/src/main/resources/assets/bentenmod/textures/item.

Run from the repo root:  python3 tools/item-icons/techadon_core.py
Pillow only, deterministic. Same gunmetal ramp and outline rule as the Omnitrix icons in generate.py
(light from the top left), with a red glowing heart instead of the Omnitrix green: a hexagonal
gunmetal casing with four rivets around a red reactor.
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "common/src/main/resources/assets/bentenmod/textures/item/techadon_core.png"

GUN_D = (30, 36, 38)
GUN_M = (52, 60, 63)
GUN_L = (84, 96, 101)
GUN_H = (132, 146, 152)
RED_D = (120, 16, 16)
RED = (214, 34, 28)
RED_L = (255, 96, 60)
HOT = (255, 214, 170)

# h light edge, l base, m shade, d dark, r rivet, 1-4 reactor ramp (dark to hot)
ROWS = [
    "................",
    "....hhhhhhhh....",
    "...hlllllllll...",
    "..hlrllllllrlm..",
    ".hllllddddllllm.",
    ".hlllddrrdddllm.",
    ".hlldr1222rdllm.",
    ".hlld2233322dlm.",
    ".hlld2334432dlm.",
    ".hlld2233322dlm.",
    ".hlldr1222rdllm.",
    ".hlllddrrdddllm.",
    "..hlrlddddllrmm.",
    "...mlllllllllm..",
    "....mmmmmmmm....",
    "................",
]
PAL = {"h": GUN_H, "l": GUN_L, "m": GUN_M, "d": GUN_D, "r": GUN_H,
       "1": RED_D, "2": RED, "3": RED_L, "4": HOT}


def main():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(ROWS):
        for x, ch in enumerate(row):
            if ch in PAL:
                im.putpixel((x, y), PAL[ch] + (255,))
    src = im.copy()
    for y in range(16):
        for x in range(16):
            if src.getpixel((x, y))[3] == 0:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if not (0 <= nx < 16 and 0 <= ny < 16) or src.getpixel((nx, ny))[3] == 0:
                    c = src.getpixel((x, y))
                    im.putpixel((x, y), tuple(int(v * 0.45) for v in c[:3]) + (255,))
                    break
    im.save(OUT, optimize=True)
    print("wrote", OUT)


if __name__ == "__main__":
    main()
