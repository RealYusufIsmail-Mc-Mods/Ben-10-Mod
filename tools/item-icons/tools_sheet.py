#!/usr/bin/env python3
"""Before/after sheet of the polished tools at 1x, 2x and 8x (nearest neighbour).

  python3 tools/item-icons/tools_sheet.py --out sheet.png

Before = tools/item-icons/tool-src, after = the shipped textures. A 32x32 texture is shown at the same
on-screen size as a 16x16 one, so 1x is how it reads in the hotbar. Not part of the build.
"""
import argparse
from pathlib import Path

from PIL import Image, ImageDraw

import tools as T

GREY = (198, 198, 198, 255)
SLOT = (139, 139, 139, 255)
PAD = 4
GAP = 8
LABEL_W = 150
PER_COL = 9


def slot(img, px):
    s = px + PAD * 2
    tile = Image.new("RGBA", (s, s), SLOT)
    d = ImageDraw.Draw(tile)
    d.rectangle([0, 0, s - 1, 1], fill=(55, 55, 55, 255))
    d.rectangle([0, 0, 1, s - 1], fill=(55, 55, 55, 255))
    d.rectangle([0, s - 2, s - 1, s - 1], fill=(255, 255, 255, 255))
    d.rectangle([s - 2, 0, s - 1, s - 1], fill=(255, 255, 255, 255))
    big = img.resize((px, px), Image.NEAREST)
    tile.paste(big, (PAD, PAD), big)
    return tile


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", required=True)
    a = ap.parse_args()
    names = list(T.BIG) + [n for n in T.SMALL]
    sizes = (16, 32, 128)
    pair_w = sum(s + PAD * 2 for s in sizes) + GAP * 2
    col_w = LABEL_W + pair_w * 2 + GAP * 2
    row_h = 128 + PAD * 2 + 6
    cols = (len(names) + PER_COL - 1) // PER_COL
    sheet = Image.new("RGBA", (col_w * cols + GAP, 24 + row_h * PER_COL + GAP), GREY)
    d = ImageDraw.Draw(sheet)
    for i, n in enumerate(names):
        c, r = divmod(i, PER_COL)
        x0 = GAP + c * col_w
        y0 = 24 + r * row_h
        if r == 0:
            d.text((x0 + LABEL_W, 6), "BEFORE (1x 2x 8x)", fill=(0, 0, 0, 255))
            d.text((x0 + LABEL_W + pair_w + GAP, 6), "AFTER (1x 2x 8x)", fill=(0, 0, 0, 255))
        d.text((x0, y0 + row_h // 2 - 6), n + (" (32px)" if n in T.BIG else ""), fill=(0, 0, 0, 255))
        for half, path in enumerate((T.SRC / f"{n}.png", T.OUT / f"{n}.png")):
            im = Image.open(path).convert("RGBA")
            x = x0 + LABEL_W + half * (pair_w + GAP)
            for s in sizes:
                t = slot(im, s)
                sheet.paste(t, (x, y0 + (row_h - t.height) // 2))
                x += t.width + GAP
    Path(a.out).parent.mkdir(parents=True, exist_ok=True)
    sheet.convert("RGB").save(a.out)
    print("wrote", a.out)


if __name__ == "__main__":
    main()
