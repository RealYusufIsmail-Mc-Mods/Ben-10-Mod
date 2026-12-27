#!/usr/bin/env python3
"""Before/after sheet of the Omnitrix item icons on a vanilla-grey inventory background.

  python3 tools/item-icons/sheet.py --before DIR --vanilla DIR --out sheet.png

--before holds the old PNGs (omnitrix, omnitrix_core, raw_omnitrix, omnitrix_guide, omnitrix_apple,
enchanted_omnitrix_apple); --vanilla holds iron_ingot, raw_iron and diamond. Not part of the build.
"""
import argparse
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
ITEMS = ROOT / "common/src/main/resources/assets/bentenmod/textures/item"
GREY = (198, 198, 198, 255)
SLOT = (139, 139, 139, 255)

ROWS = [  # (label, before file, after file)
    ("Omnitrix watch", None, "omnitrix_watch_icon"),
    ("Omnitrix Ingot", "omnitrix", "omnitrix"),
    ("Raw Omnitrix", "raw_omnitrix", "raw_omnitrix"),
    ("Omnitrix Core", "omnitrix_core", "omnitrix_core"),
    ("Field Guide", "omnitrix_guide", "omnitrix_guide"),
    ("Omnitrix Apple", "omnitrix_apple", "omnitrix_apple"),
    ("Ench. Apple", "enchanted_omnitrix_apple", "enchanted_omnitrix_apple"),
]


def load(path):
    return Image.open(path).convert("RGBA")


def slot(img, scale, pad):
    s = 16 * scale + pad * 2
    tile = Image.new("RGBA", (s, s), SLOT)
    d = ImageDraw.Draw(tile)
    d.rectangle([0, 0, s - 1, 1], fill=(55, 55, 55, 255))
    d.rectangle([0, 0, 1, s - 1], fill=(55, 55, 55, 255))
    d.rectangle([0, s - 2, s - 1, s - 1], fill=(255, 255, 255, 255))
    d.rectangle([s - 2, 0, s - 1, s - 1], fill=(255, 255, 255, 255))
    if img is not None:
        big = img.resize((16 * scale, 16 * scale), Image.NEAREST)
        tile.paste(big, (pad, pad), big)
    else:
        d.text((pad + 2, pad + 2), "3D\nmodel", fill=(60, 60, 60, 255))
    return tile


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--before", required=True)
    ap.add_argument("--vanilla", required=True)
    ap.add_argument("--out", required=True)
    a = ap.parse_args()
    before, van = Path(a.before), Path(a.vanilla)
    scales = [1, 2, 8]
    pad = 4
    col_w = [16 + pad * 2, 32 + pad * 2, 128 + pad * 2]
    gap = 10
    label_w = 110
    pair_w = sum(col_w) + gap * 2
    row_h = 128 + pad * 2 + 8
    top = 36
    w = label_w + pair_w * 2 + gap * 3
    h = top + row_h * len(ROWS) + 20 + 40 + 130
    sheet = Image.new("RGBA", (w, h), GREY)
    d = ImageDraw.Draw(sheet)
    d.text((label_w + gap, 6), "BEFORE (1x, 2x, 8x)", fill=(0, 0, 0, 255))
    d.text((label_w + pair_w + gap * 2, 6), "AFTER (1x, 2x, 8x)", fill=(0, 0, 0, 255))
    for r, (label, b, af) in enumerate(ROWS):
        y = top + r * row_h
        d.text((6, y + row_h // 2 - 8), label, fill=(0, 0, 0, 255))
        for half, (name, folder) in enumerate(((b, before), (af, ITEMS))):
            x = label_w + gap + half * (pair_w + gap)
            img = load(folder / f"{name}.png") if name else None
            for s, cw in zip(scales, col_w):
                t = slot(img, s, pad)
                sheet.paste(t, (x, y + (row_h - t.height) // 2))
                x += cw + gap
    # Scale check: the four crafted items next to vanilla, 3x, as they sit in a hotbar.
    y = top + row_h * len(ROWS) + 20
    d.text((6, y), "Next to vanilla (3x): watch, ingot, raw, core | iron ingot, raw iron, diamond", fill=(0, 0, 0, 255))
    row = [ITEMS / f"{n}.png" for n in ("omnitrix_watch_icon", "omnitrix", "raw_omnitrix", "omnitrix_core")]
    row += [van / f"{n}.png" for n in ("iron_ingot", "raw_iron", "diamond")]
    x = 6
    for p in row:
        t = slot(load(p), 3, 3)
        sheet.paste(t, (x, y + 16))
        x += t.width + 6
    # Same row at 1x, as in the hotbar.
    x = 6
    for p in row:
        t = slot(load(p), 1, 3)
        sheet.paste(t, (x, y + 16 + 60))
        x += t.width + 6
    Path(a.out).parent.mkdir(parents=True, exist_ok=True)
    sheet.convert("RGB").save(a.out)
    print("wrote", a.out)


if __name__ == "__main__":
    main()
