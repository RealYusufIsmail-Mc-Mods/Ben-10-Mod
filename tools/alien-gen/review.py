"""Contact sheets of creature and alien clips, posed exactly as GeckoLib poses them, for judging motion by eye.

Usage: python3 review.py <id> [clip ...] [--frames 8] [--yaw 62]     -> out/review/<id>_<clip>.png
Reads the exported animation JSON, so run export_creatures.py <id> first.
"""
import json
import pickle
import sys
from concurrent.futures import ProcessPoolExecutor

import numpy as np
from PIL import Image, ImageDraw

ARGV, sys.argv = sys.argv[1:], sys.argv[:1]  # export.py reads argv at import
import aliens
import animate
import creatures
import kraab
from engine import Model, Scene, flat
from export_creatures import ASSETS


SIZE = 250


def baked(name):
    """The painted model, cached under out/ until the model code changes (baking takes several seconds)."""
    src = max((animate.HERE / f).stat().st_mtime for f in ("aliens.py", "joints.py", "creatures.py", "engine.py"))
    cache = animate.HERE / "out" / "review" / f"{name}.pickle"
    if cache.exists() and cache.stat().st_mtime > src:
        return pickle.loads(cache.read_bytes())
    if name == "kraab":
        return crab()
    m = {**aliens.ALIENS, **creatures.CREATURES}[name]()
    m.bake()
    m.decals = []
    for c in m.cubes:
        c.mat = None
    cache.parent.mkdir(parents=True, exist_ok=True)
    cache.write_bytes(pickle.dumps(m))
    return m


def crab():
    """The Kraab from its geo file in plain colours: its texture is hand-drawn and not known to the engine."""
    m = Model("kraab", 256, 256)
    m.rest = {}
    for b in kraab.geo()["minecraft:geometry"][0]["bones"]:
        (x, y, z), n = b["pivot"], b["name"]
        m.bone(n, (-x, y, z), b.get("parent", "root"))
        m.rest[n] = np.array(b.get("rotation", (0, 0, 0))) * (-1, -1, 1)
        (ox, oy, oz), size = b["cubes"][0]["origin"], b["cubes"][0]["size"]
        m.box(n, (-ox - size[0], oy, oz), size, flat({"up": "8a5a34", "lo": "6b4226", "cl": "c08a4a"}.get(n[:2], "9c6a3c")))
    m.bake()
    m.decals = []
    for c in m.cubes:
        c.mat = None
    return m


def sheet(name, short, clip, frames, yaws):
    m = baked(name)
    top = max(c.hi[1] for c in m.cubes)
    loop = bool(clip.get("loop"))
    img = Image.new("RGB", (SIZE * frames, SIZE * len(yaws)))
    for i, t in enumerate(np.linspace(0, clip["animation_length"], frames, endpoint=not loop)):
        pose = animate.sample(clip, float(t), loop)
        for b, r in getattr(m, "rest", {}).items():
            pose[b] = np.array(pose.get(b, (0, 0, 0)), float) + r
        for row, yaw in enumerate(yaws):
            sc = Scene(SIZE, SIZE, ss=2, yaw=yaw, pitch=8, zoom=SIZE / (top * 1.45), center=(0, top * 0.48, 0))
            sc.draw(m, pose)
            cell = sc.image(shadow=False, bloom=0)
            d = ImageDraw.Draw(cell)
            for z in range(-48, 49, 16):  # the floor, one line per block
                (a, b), _ = sc.project(np.array([[-24.0, 0, z], [24.0, 0, z]]))
                d.line([tuple(a / 2), tuple(b / 2)], fill=(70, 84, 92))
            d.text((6, 4), f"{short} {t:.2f}s", fill=(230, 235, 240))
            img.paste(cell, (i * SIZE, row * SIZE))
    path = animate.HERE / "out" / "review" / f"{name}_{short}.png"
    img.save(path)
    return path


def main():
    args, frames, yaws = [], 8, [-62.0, -20.0]
    it = iter(ARGV)
    for a in it:
        if a == "--frames":
            frames = int(next(it))
        elif a == "--yaw":
            yaws = [-float(v) for v in next(it).split(",")]
        else:
            args.append(a)
    name, want = args[0], args[1:]
    baked(name)
    folder = "animations" if name in aliens.ALIENS else "animations/entity"
    anims = json.loads((ASSETS / folder / f"{name}.animation.json").read_text())["animations"]
    jobs = {k.split(".")[-1]: c for k, c in anims.items() if not want or k.split(".")[-1] in want}
    with ProcessPoolExecutor(4) as pool:
        for path in pool.map(sheet, [name] * len(jobs), jobs, jobs.values(), [frames] * len(jobs), [yaws] * len(jobs)):
            print(path)


if __name__ == "__main__":
    main()
