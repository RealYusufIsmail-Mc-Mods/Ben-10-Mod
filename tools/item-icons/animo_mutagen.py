#!/usr/bin/env python3
"""Draws the 16x16 Animo Mutagen icon (#135) into common/src/main/resources/assets/bentenmod/textures/item.

Run from the repo root:  python3 tools/item-icons/animo_mutagen.py
Pillow only, deterministic. Same outline rule as the Techadon Core icon (light from the top left):
a corked glass vial of glowing green mutagen with a purple swirl.
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "common/src/main/resources/assets/bentenmod/textures/item/animo_mutagen.png"

CORK_D = (96, 64, 34)
CORK = (156, 108, 60)
GLASS_H = (236, 248, 250)
GLASS = (176, 214, 220)
GLASS_S = (96, 126, 140)
LIQ = [(24, 96, 44), (56, 184, 70), (128, 238, 100), (228, 255, 170)]
PURPLE = (150, 70, 200)
PURPLE_L = (206, 140, 244)

# k dark cork, c cork, g glass edge light, G glass, m glass shade, 1-4 liquid ramp, p/P purple swirl
ROWS = [
    "................",
    "......kkkk......",
    "......kcck......",
    "......kcck......",
    ".....gGGGGm.....",
    "......g22m......",
    ".....gG233Gm....",
    "...gGG2233p3Gm..",
    "...gG22p3443GGm.",
    "...gG2p334P43Gm.",
    "...gG22p3433Gmm.",
    "...gG1222p33Gmm.",
    "...mG11222222Gm.",
    "....mGG1111GGm..",
    ".....mmmmmmmm...",
    "................",
]
PAL = {"k": CORK_D, "c": CORK, "g": GLASS_H, "G": GLASS, "m": GLASS_S, "p": PURPLE, "P": PURPLE_L,
       "1": LIQ[0], "2": LIQ[1], "3": LIQ[2], "4": LIQ[3]}


def main():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(ROWS):
        assert len(row) == 16, (y, row)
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
