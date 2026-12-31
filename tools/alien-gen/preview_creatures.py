"""Renders front and 3/4 views of each creature next to a 32 px Ben for scale, plus a sheet, into out/.

Usage: python3 preview_creatures.py [id ...]
       python3 preview_creatures.py --vehicle   (every state of the Rustbucket, and the driver's view)
"""
import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import aliens
import animate
import clips
import creatures
import rustbucket
from engine import FACES, Scene, bone_transforms, hexrgb
from motion import anim_text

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


def eye_view(model, pose=None, yaw=0.0, pitch=0.0, eye=None, size=(960, 540), fov=70.0):
    """What a rider sees: a perspective render from a point inside the model. yaw > 0 looks to his right,
    pitch > 0 looks down; fov is the vertical one, as Minecraft states it."""
    eye = np.array(eye or (rustbucket.SEATS[0][0], rustbucket.EYE, rustbucket.SEATS[0][1]), float)
    w, h = size
    k = np.tan(np.radians(fov) / 2) / (h / 2)
    xs, ys = np.meshgrid((np.arange(w) + 0.5 - w / 2) * k, (h / 2 - np.arange(h) - 0.5) * k)
    a, b = np.radians(pitch), np.radians(yaw)
    forward = np.array([np.sin(b) * np.cos(a), -np.sin(a), -np.cos(b) * np.cos(a)])
    right = np.array([np.cos(b), 0.0, np.sin(b)])
    rays = (forward + xs[..., None] * right + ys[..., None] * np.cross(right, forward)).reshape(-1, 3)
    depth = np.full(len(rays), np.inf)
    t = np.clip(np.linspace(-0.2, 1.0, h), 0, 1)[:, None, None]
    colour = np.broadcast_to(hexrgb("9cc4ee") * (1 - t) + hexrgb("d5e6f2") * t, (h, w, 3)).reshape(-1, 3).copy()
    down = rays[:, 1] < -1e-6
    colour[down] = hexrgb("6f7f52")
    light = np.array([-0.45, 0.75, -0.55]) / np.linalg.norm([-0.45, 0.75, -0.55])
    xf = bone_transforms(model, pose or {})
    for c in model.cubes:
        R, at = xf[c.bone]
        if c.rot:
            turn, move = c.turn()
            R, at = R @ turn, R @ move + at
        if abs(np.linalg.det(R)) < 1e-9:  # a bone scaled away is hidden
            continue
        inverse = np.linalg.inv(R)
        start = inverse @ (eye - at)
        aim = rays @ inverse.T
        aim = np.where(np.abs(aim) < 1e-9, 1e-9, aim)
        t1, t2 = (c.lo - start) / aim, (c.hi - start) / aim
        near, far = np.minimum(t1, t2).max(1), np.maximum(t1, t2).min(1)
        hit = np.nonzero((near <= far) & (near > 0) & (near < depth))[0]
        if not len(hit):
            continue
        P = start + aim[hit] * near[hit, None]
        for name, (n, corner, u, v, ui, vi) in FACES.items():
            if name not in c.uv:
                continue
            axis = int(np.flatnonzero(n)[0])
            on = np.abs(P[:, axis] - (c.hi if n[axis] > 0 else c.lo)[axis]) < 1e-5
            if not on.any():
                continue
            tx, ty, pw, ph = c.uv[name]
            off = P[on] - np.array(corner(c.lo, c.hi), float)
            i = np.clip((off @ u / c.size[ui] * pw).astype(int), 0, pw - 1) + tx
            j = np.clip((off @ v / c.size[vi] * ph).astype(int), 0, ph - 1) + ty
            normal = R @ np.array(n, float)
            lit = 0.55 + 0.35 * max(0.0, float(normal @ light)) + 0.12 * (0.5 + 0.5 * normal[1])
            e = model.gm[j, i, 3:4]
            colour[hit[on]] = model.tex[j, i, :3] * lit * (1 - e) + model.tex[j, i, :3] * e
            depth[hit[on]] = near[hit[on]]
    return Image.fromarray((np.clip(colour, 0, 1) * 255).astype(np.uint8).reshape(h, w, 3))


def vehicle_pose(*names, at=1.0):
    """The pose a clip (or several at once) has reached at the fraction `at`, from the generator."""
    specs = json.loads(anim_text("rustbucket", clips.ANIMATIONS["rustbucket"]()))["animations"]
    pose = {"_pos": {}, "_scl": {}}
    for name in names:
        clip = specs[f"animation.rustbucket.{name}"]
        got = animate.sample(clip, clip["animation_length"] * at, False)
        pos, scl = got.pop("_pos", {}), got.pop("_scl", {})
        for bone, p in pos.items():
            pose["_pos"][bone] = np.array(p, float)
        pose["_scl"].update(scl)
        for bone, r in got.items():
            pose[bone] = (-r[0], -r[1], r[2])
    return pose


def studio(model, yaw, pitch, pose=None, zoom=6.2, size=(1000, 620), ben=None, centre=(0, 25, 0)):
    """The whole vehicle, with a 32 px Ben standing where `ben` says."""
    sc = Scene(*size, ss=2, yaw=yaw, pitch=pitch, zoom=zoom, center=centre)
    sc.draw(model, pose)
    if ben:
        kid = aliens.ben()
        kid.bake()
        sc.draw(kid, {"_root": (ben, 1.0, 0)})
    return sc.image(shadow=False)


def vehicle(only=()):
    model = creatures.CREATURES["rustbucket"]()
    model.bake()
    body = {b: (0.0, 0.0, 0.0) for b in model.bones if b == "missile_pod"}
    bare = {"_scl": body}

    def shown(*names, pod=False, at=1.0):
        pose = vehicle_pose(*names, at=at) if names else {"_pos": {}, "_scl": {}}
        if not pod:
            pose["_scl"].update(body)
        return pose

    turned = shown()
    turned.update({"steer_fl": (0, 28, 0), "steer_fr": (0, 28, 0), "steering_wheel": (0, 0, 70),
                   **{f"wheel_{n}": (37, 0, 0) for n in ("fl", "fr", "rl", "rr")}})
    views = {
        "front": lambda: studio(model, -35, -14, bare, ben=(-36, 0, -52)),
        "rear": lambda: studio(model, 145, -16, bare, ben=(36, 0, 52)),
        "side": lambda: studio(model, 90, -2, bare, zoom=7.0, ben=(30, 0, -73), centre=(0, 27, -6)),
        "left": lambda: studio(model, -90, -2, bare, zoom=7.0, ben=(-30, 0, -73), centre=(0, 27, -6)),
        "top": lambda: studio(model, 90, -89.9, bare, zoom=7.0, ben=(-34, 0, 4), centre=(0, 25, 0)),
        "panels": lambda: studio(model, -48, -12, shown("panels_open"), ben=(-44, 0, -52)),
        "ram": lambda: studio(model, -30, -10, shown("ram_out"), ben=(-36, 0, -60)),
        "thrusters": lambda: studio(model, 128, -18, shown("thrusters_out"), ben=(40, 0, -10)),
        "wreck": lambda: studio(model, 24, -8, shown("wreck"), ben=(40, 0, -56)),
        "pod": lambda: studio(model, -40, -32, shown("idle", pod=True, at=0.1), ben=(-38, 0, -52)),
        "steering": lambda: studio(model, -22, -18, turned, ben=(-38, 0, -52)),
        "driver-ahead": lambda: eye_view(model, bare, pitch=6),
        "driver-side": lambda: eye_view(model, bare, yaw=80, pitch=10),
        "driver-back": lambda: eye_view(model, bare, yaw=155, pitch=14),
    }
    for name, view in views.items():
        if not only or name in only:
            view().save(OUT / f"rustbucket-{name}.png")
            print("rendered", name, flush=True)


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
    if sys.argv[1:2] == ["--vehicle"]:
        OUT.mkdir(exist_ok=True)
        vehicle(sys.argv[2:])
    else:
        main(sys.argv[1:] or list(creatures.CREATURES))
