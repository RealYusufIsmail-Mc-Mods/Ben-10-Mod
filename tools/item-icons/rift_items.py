#!/usr/bin/env python3
"""Draws the 16x16 icons of the Rift Key, Ectonurite Shard and Celestialsapien DNA (#122) into
common/src/main/resources/assets/bentenmod/textures/item.

Run from the repo root:  python3 tools/item-icons/rift_items.py
numpy and Pillow, deterministic. Light from the top left and a darkened outline, as on the other
icons: a dark stone and green shard with a glowing slit, a ghostly purple-grey splinter, and a
black vial of white stars between green ends.
"""
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "common/src/main/resources/assets/bentenmod/textures/item"

# h/l/m stone light to shade, g/G/w the slit from dim to white hot, d dark green vein
KEY = [
    "................",
    "...........hhh..",
    "..........hllm..",
    ".........hllgm..",
    "........hllGgm..",
    ".......hllGwdm..",
    "......hllGwGdm..",
    ".....hllGwGlm...",
    "....hdlGwGlm....",
    "....hdgwGllm....",
    "...hddgGllm.....",
    "...hdlllmm......",
    "..hllmmm........",
    "..hlmm..........",
    "..mm............",
    "................",
]
KEY_PAL = {"h": (104, 128, 116), "l": (62, 80, 74), "m": (36, 48, 46), "d": (24, 96, 56),
           "g": (30, 160, 70), "G": (80, 232, 104), "w": (222, 255, 214)}

# a to e run from the pale edge to the deep core; a faint wisp (f) trails off it
SHARD = [
    "................",
    "........a.......",
    ".......abc....f.",
    "......aabcc.....",
    "..f...abbcd.....",
    ".....aabecd.....",
    ".....abbecdd....",
    "....aabeeccd....",
    "....abbeeccd.a..",
    "....abbecccdabd.",
    ".a..abbeccddacd.",
    "abc.abbcccdddd..",
    "abcdabbccdddd...",
    ".bcddbbcddd.....",
    "..ddddddd....f..",
    "................",
]
SHARD_PAL = {"a": (220, 214, 236), "b": (168, 156, 192), "c": (120, 104, 150), "d": (78, 64, 108),
             "e": (196, 170, 240), "f": (190, 176, 224, 120)}

# green caps (1 light to 3 dark), black glass (g rim, k void) full of stars (* bright, + faint)
DNA = [
    "................",
    "..........11....",
    ".........1122...",
    "........g22233..",
    ".......gk*k233..",
    "......gkkkkk3...",
    ".....gk+kkk*g...",
    "....gkkk*kkg....",
    "...gk*kkkkg.....",
    "..1gkkk+kg......",
    ".112kkkkg.......",
    ".1222*kg........",
    "..2223g.........",
    "...333..........",
    "................",
    "................",
]
DNA_PAL = {"1": (150, 255, 150), "2": (57, 215, 90), "3": (18, 116, 48), "g": (112, 118, 150),
           "k": (10, 8, 20), "*": (255, 255, 255), "+": (150, 164, 220)}


def paint(rows, pal):
    assert len(rows) == 16 and all(len(row) == 16 for row in rows), rows
    image = np.zeros((16, 16, 4), dtype=np.uint8)
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                colour = pal[ch]
                image[y, x] = colour if len(colour) == 4 else colour + (255,)
    return image


def outline(image, keep, factor=0.45):
    """Darkens opaque pixels that touch transparency, except the glowing colours in ``keep``."""
    opaque = np.pad(image[..., 3] == 255, 1)
    inside = opaque[:-2, 1:-1] & opaque[2:, 1:-1] & opaque[1:-1, :-2] & opaque[1:-1, 2:]
    edge = opaque[1:-1, 1:-1] & ~inside
    for colour in keep:
        edge &= ~(image[..., :3] == colour).all(axis=-1)
    out = image.copy()
    out[edge, :3] = (image[edge, :3] * factor).astype(np.uint8)
    return out


def main():
    icons = {
        "rift_key": outline(paint(KEY, KEY_PAL), [KEY_PAL["w"], KEY_PAL["G"]]),
        "ectonurite_shard": outline(paint(SHARD, SHARD_PAL), [SHARD_PAL["e"]], 0.55),
        "celestialsapien_dna": outline(paint(DNA, DNA_PAL), [DNA_PAL["*"]], 0.6),
    }
    for name, image in icons.items():
        path = OUT / f"{name}.png"
        Image.fromarray(image, "RGBA").save(path, optimize=True)
        print("wrote", path)


if __name__ == "__main__":
    main()
