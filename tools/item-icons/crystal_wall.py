"""Draw Diamondhead's crystal wall: a 16x16 see-through block texture of angled crystal facets.

Run from the repository root: python3 tools/item-icons/crystal_wall.py
"""
from pathlib import Path

from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/bentenmod/textures/block"

PALE = (140, 244, 140, 125)
MID = (58, 204, 92, 140)
DARK = (30, 158, 66, 170)
DEEP = (16, 118, 52, 190)
EDGE = (214, 255, 214, 215)
RIM = (18, 126, 54, 205)

# corner points run over the tile so that neighbouring blocks read as one cluster
FACETS = (
    ([(0, 0), (6, 0), (0, 9)], MID),
    ([(6, 0), (9, 6), (0, 9)], PALE),
    ([(6, 0), (15, 0), (9, 6)], DARK),
    ([(15, 0), (15, 10), (9, 6)], MID),
    ([(0, 9), (9, 6), (5, 15), (0, 15)], DEEP),
    ([(9, 6), (15, 10), (11, 15)], PALE),
    ([(9, 6), (11, 15), (5, 15)], MID),
    ([(15, 10), (15, 15), (11, 15)], DARK),
)


def main():
    im = Image.new("RGBA", (16, 16), MID)
    d = ImageDraw.Draw(im)
    for points, colour in FACETS:
        d.polygon(points, fill=colour)
    d.rectangle([0, 0, 15, 15], outline=RIM)
    for line in (((1, 8), (5, 1)), ((9, 6), (6, 2)), ((9, 6), (14, 10)), ((8, 9), (6, 13))):
        d.line(line, fill=EDGE)
    for point in ((2, 2), (3, 2), (2, 3), (12, 3)):
        im.putpixel(point, EDGE)
    im.save(OUT / "crystal_wall.png")


if __name__ == "__main__":
    main()
