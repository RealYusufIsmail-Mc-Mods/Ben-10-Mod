"""Renders front and 3/4 views of each creature next to a 32 px Ben for scale, plus a sheet, into out/.

Usage: python3 preview_creatures.py [id ...]
"""
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import aliens
import creatures
from engine import Scene

OUT = HERE / "out"


# too big for the usual frame: canvas, where Ben stands and the framed (height, centre)
LARGE = {"diagon_colossus": ((840, 800), (-112, 0, -50), (272, (-8, 128, 0))),
         "diagon_serpent": ((620, 640), (-48, 0, -14), (104, (-6, 46, 0)))}


def hidden(m):
    """Bones the game hides until the phase change (the serpent inside the colossus, and his cracks)."""
    return {b: (0.0, 0.0, 0.0) for b in m.bones if b == "core" or b.startswith("c_crack")}


def render(name, yaw, pose=None, scale_ref=True, model=None, size=None):
    if model is None:
        model = creatures.CREATURES[name]()
        model.bake()
    ref = aliens.ben()
    ref.bake()
    if name in LARGE:
        (w, h), at, (tall, centre) = LARGE[name]
        w, h = size or (w, h)
        zoom = min(h * 0.94 / tall, w * 0.94 / (tall * 0.92))
        sc = Scene(w, h, ss=2, yaw=yaw, pitch=-6, zoom=zoom, center=centre)
    else:
        top = max(c.hi[1] for c in model.cubes)
        at = (-18, 0, 0)
        sc = Scene(420, 560, yaw=yaw, pitch=-6, zoom=470 / (max(top, 36) + 8), center=(-3, max(top, 36) / 2, 0))
    if pose is None:
        pose = {"_scl": hidden(model)}
    sc.draw(model, pose)
    if scale_ref:
        sc.draw(ref, {"_root": (at, 1.0, 0)})
    return sc.image()


def main(names):
    OUT.mkdir(exist_ok=True)
    rows = []
    for n in names:
        m = creatures.CREATURES[n]()
        m.bake()
        views = [render(n, y, model=m) for y in (0, -35)]
        w, h = views[0].size
        row = Image.new("RGB", (w * 2, h))
        for i, v in enumerate(views):
            row.paste(v, (i * w, 0))
        row.save(OUT / f"{n}.png")
        rows.append(row)
        print("rendered", n)
    sheet = Image.new("RGB", (max(r.width for r in rows), sum(r.height for r in rows)))
    y = 0
    for r in rows:
        sheet.paste(r, (0, y))
        y += r.height
    sheet.save(OUT / "creatures_sheet.png")


if __name__ == "__main__":
    main(sys.argv[1:] or list(creatures.CREATURES))
