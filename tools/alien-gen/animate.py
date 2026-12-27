"""Renders animated wiki previews of every alien: a turntable, idle, walk and the special clip.

The poses come from the same keyframes export.py writes for GeckoLib (alien_clips.py),
sampled and applied through `engine.Scene.draw(model, pose)`. Nothing is re-authored here.

Usage: python3 animate.py [--gif] [ids ...]     (default: every alien, animated WebP)

Writes, per alien, into out/anim/ (gitignored):
  <id>_poster.png, <id>_turntable.webp, <id>_idle.webp, <id>_walk.webp, <id>_<special>.webp
and out/anim/manifest.json, which tools/wiki/build.py reads.

Rotation signs: GeckoLib 4.8.4 negates X and Y when it reads a clip and keeps Z (BakedAnimationsAdapter),
and undoes the X mirror of the geo file, so the engine pose is (-rx, -ry, rz) for a clip value (rx, ry, rz).
Clips shorter than ~0.5 s (run, roll, combo punches) are time-stretched so 12.5 fps can show them.
"""
import json
import math
import sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np
from PIL import Image

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import aliens
import alien_clips
from motion import anim_json
from engine import Scene, bone_transforms

OUT = HERE / "out" / "anim"
SIZE = 360          # square output, px
SS = 2              # supersampling inside Scene
FRAME_MS = 80       # 12.5 fps
QUALITY = 62

# alien id -> (tab label, special clip names in play order, time stretch, loops)
SPECIAL = {
    "heatblast": ("Fireball", ["fire"], 1.6, 2),
    "wildmutt": ("Pounce", ["pounce"], 1.4, 2),
    "diamondhead": ("Shard Volley", ["shoot"], 1.6, 2),
    "xlr8": ("Run", ["run"], 3.0, 3),
    "greymatter": ("Analyse", ["analyse"], 1.0, 1),
    "fourarms": ("Combo", ["punch_upper_right", "punch_lower_left", "punch_upper_left",
                           "punch_lower_right", "haymaker", "clap", "slam"], 1.4, 1),
    "stinkfly": ("Fly", ["fly"], 1.0, 3),
    "ripjaws": ("Bite", ["bite"], 1.6, 2),
    "upgrade": ("EMP Pulse", ["pulse"], 1.4, 2),
    "ghostfreak": ("Float", ["fly"], 1.0, 1),
    "cannonbolt": ("Roll", ["roll"], 2.5, 2),
    "wildvine": ("Vine Grab", ["whip"], 1.6, 2),
    "ditto": ("Split", ["split"], 1.6, 2),
    "eyeguy": ("Eye Beam", ["beam"], 1.6, 2),
    "waybig": ("Cosmic Ray", ["charge"], 1.0, 1),
    "blitzwolfer": ("Howl", ["howl"], 1.4, 1),
    "snareoh": ("Grab", ["grab"], 1.6, 2),
    "frankenstrike": ("Strike", ["strike"], 1.6, 2),
}


# ------------------------------------------------------------------ keyframe sampling
def _channel(kfs, t, wrap):
    """Linear interpolation of {"0.00": [x, y, z]} keyframes, as GeckoLib lerps them."""
    keys = sorted((float(k), v) for k, v in kfs.items())
    end = keys[-1][0]
    if wrap and end > 0:
        t = t % end
    if t <= keys[0][0]:
        return np.array(keys[0][1], float)
    if t >= end:
        return np.array(keys[-1][1], float)
    for (t0, v0), (t1, v1) in zip(keys, keys[1:]):
        if t0 <= t <= t1:
            k = (t - t0) / (t1 - t0) if t1 > t0 else 0.0
            return np.array(v0, float) * (1 - k) + np.array(v1, float) * k
    return np.array(keys[-1][1], float)


def sample(clip, t, loop):
    """Engine pose for a clip at time t. Looping clips wrap each channel on its own last keyframe."""
    pose, pos, scl = {}, {}, {}
    for bone, ch in clip["bones"].items():
        if "rotation" in ch:
            rx, ry, rz = _channel(ch["rotation"], t, loop)
            pose[bone] = (-rx, -ry, rz)
        if "position" in ch:
            px, py, pz = _channel(ch["position"], t, loop)
            pos[bone] = (-px, py, pz)
        if "scale" in ch:
            scl[bone] = tuple(_channel(ch["scale"], t, loop))
    pose["_pos"] = pos
    pose["_scl"] = scl
    return pose


def merge(*poses):
    out = {"_pos": {}, "_scl": {}}
    for p in poses:
        for k, v in p.items():
            if k in ("_pos", "_scl"):
                out[k].update(v)
            else:
                out[k] = v
    return out


# ------------------------------------------------------------------ clip definitions
def timelines(m, anims):
    """{name: (label, [pose, ...])}: poses are per-frame dicts; yaw is added by the caller."""
    n = m.name
    clip = lambda k: anims["animations"][f"animation.{n}.{k}"]
    frame_s = FRAME_MS / 1000.0
    out = {}

    out["turntable"] = ("Turntable", [{"_root": ((0, 0, 0), 1.0, 360.0 * i / 36), "_pos": {}} for i in range(36)])

    idle, walk = clip("idle"), clip("walk")
    def cycle(c, least):
        steps = max(least, round(c["animation_length"] / frame_s))
        return [sample(c, c["animation_length"] * i / steps, True) for i in range(steps)]

    out["idle"] = ("Idle", cycle(idle, 40))
    # at the player's real speed a stride lasts well under a second: slow it to 10 frames, show about 2.4 s
    step = cycle(walk, 10)
    out["walk"] = ("Walk", step * max(1, round(30 / len(step))))

    if n in SPECIAL:
        label, names, stretch, loops = SPECIAL[n]
        frames = []
        for _ in range(loops):
            for name in names:
                c = clip(name)
                looping = c.get("loop", False)
                length = c["animation_length"]
                steps = max(1, round(length * stretch / frame_s))
                frames += [sample(c, length * i / steps, looping) for i in range(steps)]
                if not looping:
                    frames += [sample(c, length, False)] * 1  # brief hold on the finished pose
        out["special"] = (label, frames)
    return out


# ------------------------------------------------------------------ framing and rendering
def framing(m, all_poses):
    """One fixed camera per alien: a cylinder around the vertical axis that holds every pose."""
    corners = []
    for c in m.cubes:
        lo, hi = c.lo - c.inflate, c.hi + c.inflate
        corners += [(x, y, z) for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for z in (lo[2], hi[2])]
    corners = np.array(corners, float)
    pts = [np.array([[0, 0, 0.0]])]
    step = max(1, len(all_poses) // 40)
    for pose in all_poses[::step]:
        xf = bone_transforms(m, pose)
        for bone in {c.bone for c in m.cubes}:
            R, t = xf[bone]
            sel = np.array([corners[i * 8:(i + 1) * 8] for i, c in enumerate(m.cubes) if c.bone == bone]).reshape(-1, 3)
            pts.append((R @ sel.T).T + t)
    P = np.concatenate(pts)
    ymin, ymax = P[:, 1].min(), P[:, 1].max()
    cy = (ymin + ymax) / 2
    rh = np.hypot(P[:, 0], P[:, 2]).max()  # the turntable spins about Y, so only the horizontal radius matters
    return cy, max(rh, (ymax - ymin) / 2 + 0.15 * rh)


def render_frames(m, poses, cy, r):
    zoom = SIZE * 0.5 * 0.94 / r
    frames = []
    for pose in poses:
        sc = Scene(SIZE, SIZE, ss=SS, yaw=-28, pitch=-8, zoom=zoom, center=(0, cy, 0))
        sc.draw(m, pose)
        frames.append(sc.image().convert("RGB"))
    return frames


def save_anim(frames, path, as_gif):
    if as_gif:
        pal = [f.quantize(colors=128, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE) for f in frames]
        pal[0].save(path, save_all=True, append_images=pal[1:], duration=FRAME_MS, loop=0, optimize=True)
    else:
        frames[0].save(path, save_all=True, append_images=frames[1:], duration=FRAME_MS, loop=0,
                       format="WEBP", quality=QUALITY, method=4, minimize_size=True)


def build(name, as_gif):
    m = aliens.ALIENS[name]()
    m.bake()
    anims = anim_json(name, alien_clips.specs(name))
    tl = timelines(m, anims)
    # the standing clips share a tight camera; the special clip widens it only if the pose needs it
    base = framing(m, [p for k, (_, ps) in tl.items() if k != "special" for p in ps])
    wide = framing(m, [p for _, ps in tl.values() for p in ps])
    ext = "gif" if as_gif else "webp"
    info = {"clips": []}
    poster_done = False
    rows = []
    for key, (label, poses) in tl.items():
        cy, r = wide if key == "special" else base
        frames = render_frames(m, poses, cy, r)
        if not poster_done:  # the poster is the turntable's first frame: a clean 3/4 view
            frames[0].save(OUT / f"{name}_poster.png", optimize=True)
            poster_done = True
        fname = f"{name}_{key}.{ext}"
        save_anim(frames, OUT / fname, as_gif)
        size = (OUT / fname).stat().st_size
        info["clips"].append({"key": key, "label": label, "file": fname, "frames": len(frames),
                              "ms": FRAME_MS, "bytes": size})
        print(f"  {fname}: {len(frames)} frames, {size / 1024:.0f} KB")
        # a still per clip for the reduced-motion swap and review sheets
        mid = frames[len(frames) // 3]
        mid.save(OUT / f"{name}_{key}_still.png", optimize=True)
        rows.append([frames[i * len(frames) // 6] for i in range(6)])
    info["poster"] = f"{name}_poster.png"
    cell = 180  # review sheet: one row per clip, six evenly spaced frames
    sheet = Image.new("RGB", (6 * cell, len(rows) * cell))
    for y, row in enumerate(rows):
        for x, f in enumerate(row):
            sheet.paste(f.resize((cell, cell), Image.LANCZOS), (x * cell, y * cell))
    sheet.save(OUT / f"{name}_sheet.png", optimize=True)
    return info


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    as_gif = "--gif" in sys.argv or not _webp_ok()
    if as_gif and "--gif" not in sys.argv:
        print("Pillow has no WebP animation support: falling back to GIF")
    OUT.mkdir(parents=True, exist_ok=True)
    mf = OUT / "manifest.json"
    manifest = json.loads(mf.read_text()) if mf.exists() and args else {}
    total = 0
    names = args or list(aliens.ALIENS)
    with ProcessPoolExecutor(4) as pool:
        for name, entry in zip(names, pool.map(build, names, [as_gif] * len(names))):
            print("rendered", name, flush=True)
            manifest[name] = entry
            total += sum(c["bytes"] for c in entry["clips"])
            mf.write_text(json.dumps(manifest, indent=1))
    print(f"done: {total / 1024:.0f} KB this run")


def _webp_ok():
    """Pillow 11 folded the old "webp_anim" feature into "webp", so try a tiny save instead."""
    import io
    from PIL import Image
    try:
        frames = [Image.new("RGB", (2, 2), c) for c in ("red", "blue")]
        frames[0].save(io.BytesIO(), "WEBP", save_all=True, append_images=frames[1:])
        return True
    except (OSError, ValueError, KeyError):
        return False


if __name__ == "__main__":
    main()
