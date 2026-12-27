"""Bake every model and write GeckoLib assets into the mod, plus the dial icons and a transformation clip."""
import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import aliens
from engine import Scene

_PATH_ARGS = [a for a in sys.argv[1:] if not a.startswith("--") and "/" in a]
ASSETS = Path(_PATH_ARGS[0]) if _PATH_ARGS else HERE.parents[1] / "common/src/main/resources/assets/bentenmod"
PREVIEW = HERE / "out"


def kf(*pairs):
    return {f"{t:.2f}": list(v) for t, v in pairs}


def loop(length, amp, axis=0, phase=0.0, steps=8):
    """A sine wave as keyframes (GeckoLib keyframes lerp between these)."""
    out = []
    for i in range(steps + 1):
        t = length * i / steps
        v = [0.0, 0.0, 0.0]
        v[axis] = round(amp * np.sin(2 * np.pi * (i / steps + phase)), 3)
        out.append((t, v))
    return kf(*out)


def cycles(length, n, amp, axis=0, phase=0.0, steps_per=4):
    """n full sine cycles across `length` (every channel of a looping clip must span its whole length)."""
    steps = steps_per * n
    out = []
    for i in range(steps + 1):
        v = [0.0, 0.0, 0.0]
        v[axis] = round(amp * np.sin(2 * np.pi * (n * i / steps + phase)), 3)
        out.append((length * i / steps, v))
    return kf(*out)


def fly_animation(m):
    """The looping `fly` pose for the three flyers, or None. Positive X rotation leans forward."""
    b = set(m.bones)
    bones = {}
    if m.name == "heatblast":
        # rocket pose: body pitched ~60 degrees, arms trailing along the body, legs together, head
        # lifted so the crown of flame streams out behind
        length = 1.0
        bones["body"] = {"rotation": kf(*[(length * i / 8, (60 + 3 * np.sin(2 * np.pi * i / 8), 0, 2.5 * np.sin(2 * np.pi * i / 8)))
                                          for i in range(9)]),
                         "position": loop(length, 0.4, axis=1)}
        bones["head"] = {"rotation": kf(*[(length * i / 8, (-32 + 6 * np.sin(2 * np.pi * (i / 8 + 0.25)), 0, 0)) for i in range(9)])}
        bones["right_arm"] = {"rotation": kf(*[(length * i / 8, (8 + 4 * np.sin(2 * np.pi * (i / 8 + 0.2)), 0, -4)) for i in range(9)])}
        bones["left_arm"] = {"rotation": kf(*[(length * i / 8, (8 + 4 * np.sin(2 * np.pi * (i / 8 + 0.2)), 0, 4)) for i in range(9)])}
        for leg, z in (("right_leg", 5), ("left_leg", -5)):
            bones[leg] = {"rotation": kf(*[(length * i / 8, (60 + 5 * np.sin(2 * np.pi * (i / 8 + 0.5)), 0, z)) for i in range(9)]),
                          "position": loop(length, 0.4, axis=1)}
    elif m.name == "stinkfly":
        # level body, wings blurring, legs tucked up under the thorax
        length = 0.8
        bones["body"] = {"position": cycles(length, 2, 0.5, axis=1), "rotation": loop(length, 3, axis=0, steps=4)}
        for wing, sign in (("right_wing", 1), ("left_wing", -1)):
            bones[wing] = {"rotation": cycles(length, 4, 58 * sign, axis=2, steps_per=8)}
        for limb, tuck in (("right_arm", 48), ("left_arm", 48), ("right_leg", 62), ("left_leg", 62)):
            bones[limb] = {"rotation": kf((0, (tuck, 0, 0)), (length, (tuck, 0, 0)))}
        bones["tail"] = {"rotation": loop(length, 7, axis=0, steps=4, phase=0.25)}
        bones["head"] = {"rotation": loop(length, 3, axis=0, steps=4, phase=0.5)}
    elif m.name == "ghostfreak":
        # slow upright drift: tail swaying, arms loose, head lolling
        length = 3.2
        bones["body"] = {"position": loop(length, 1.1, axis=1), "rotation": loop(length, 5, axis=2)}
        bones["tail"] = {"rotation": loop(length, 16, axis=2, phase=0.15)}
        bones["right_arm"] = {"rotation": loop(length, 14, axis=2, phase=0.3)}
        bones["left_arm"] = {"rotation": loop(length, -14, axis=2, phase=0.3)}
        bones["head"] = {"rotation": loop(length, 6, axis=1, phase=0.5)}
    else:
        return None
    return length, {k: v for k, v in bones.items() if k in b}


def run_animation(m):
    """The looping `run` pose played while sprinting, or None. Only speedsters have one."""
    if m.name != "xlr8":
        return None
    # leaned far forward, legs a blur, arms swept back, tail streaming level behind
    length = 0.3
    bones = {
        "body": {"rotation": kf(*[(length * i / 8, (32, 0, 2 * np.sin(4 * np.pi * i / 8))) for i in range(9)]),
                 "position": cycles(length, 2, 0.5, axis=1)},
        "head": {"rotation": kf((0, (-28, 0, 0)), (length, (-28, 0, 0)))},
        "right_arm": {"rotation": kf(*[(length * i / 8, (62 + 6 * np.sin(2 * np.pi * i / 8), 0, -6)) for i in range(9)])},
        "left_arm": {"rotation": kf(*[(length * i / 8, (62 + 6 * np.sin(2 * np.pi * (i / 8 + 0.5)), 0, 6)) for i in range(9)])},
        "right_leg": {"rotation": loop(length, 58, axis=0, phase=0.5)},
        "left_leg": {"rotation": loop(length, 58, axis=0)},
        "tail": {"rotation": kf(*[(length * i / 8, (-30, 8 * np.sin(2 * np.pi * i / 8), 0)) for i in range(9)])},
    }
    return length, bones


def roll_animation(m):
    """The looping `roll` clip played while Cannonbolt rolls, or None. The body bone sits at the
    centre of the shell, so spinning it about X spins the whole ball; limbs and head tuck in."""
    if m.name != "cannonbolt":
        return None
    length = 0.4
    spin = kf(*[(length * i / 4, (360.0 * i / 4, 0, 0)) for i in range(5)])
    bones = {
        "body": {"rotation": spin},
        "head": {"rotation": kf((0, (40, 0, 0)), (length, (40, 0, 0)))},
        "right_arm": {"rotation": kf((0, (-70, 0, -20)), (length, (-70, 0, -20)))},
        "left_arm": {"rotation": kf((0, (-70, 0, 20)), (length, (-70, 0, 20)))},
        "right_leg": {"rotation": kf((0, (-80, 0, 0)), (length, (-80, 0, 0)))},
        "left_leg": {"rotation": kf((0, (-80, 0, 0)), (length, (-80, 0, 0)))},
    }
    return length, {k: v for k, v in bones.items() if k in set(m.bones)}


def fourarms_animations(m):
    """Four Arms' moveset clips: four combo punches, the haymaker, the guard stance and the clap.

    Rotation X is negative to swing an arm forward (as in `attack`). A positive Y turns to the
    alien's right (+x, the side `right_arm` is on), so a forward-pointing right arm crosses the
    chest with a negative Y. See the sign rule in motion.py."""
    if m.name != "fourarms":
        return {}
    b = set(m.bones)

    def punch(arm, side, reach, twist):
        # side is +1 for the +x arms. Wind up, snap forward, recover; the body twists into it.
        bones = {arm: {"rotation": kf((0, (0, 0, 0)), (0.04, (14, 0, 0)), (0.1, (reach, 0, 0)),
                                       (0.18, (reach, 0, 0)), (0.35, (0, 0, 0)))}}
        if "body" in b:
            bones["body"] = {"rotation": kf((0, (0, 0, 0)), (0.1, (0, twist * side, 0)),
                                            (0.35, (0, 0, 0)))}
        return {"animation_length": 0.35, "bones": bones}

    clips = {
        "punch_upper_right": punch("right_arm", 1, -100, -12),
        "punch_lower_right": punch("right_arm_lower", 1, -95, -10),
        "punch_upper_left": punch("left_arm", -1, -100, -12),
        "punch_lower_left": punch("left_arm_lower", -1, -95, -10),
    }
    # haymaker: both upper arms come down from overhead, the body leans into it
    hay = {}
    for arm in ("right_arm", "left_arm"):
        hay[arm] = {"rotation": kf((0, (-160, 0, 0)), (0.1, (-160, 0, 0)), (0.22, (-35, 0, 0)),
                                   (0.3, (-35, 0, 0)), (0.6, (0, 0, 0)))}
    hay["body"] = {"rotation": kf((0, (-10, 0, 0)), (0.1, (-10, 0, 0)), (0.22, (16, 0, 0)),
                                  (0.3, (16, 0, 0)), (0.6, (0, 0, 0)))}
    clips["haymaker"] = {"animation_length": 0.6, "bones": hay}
    # guard: lower arms crossed over the chest, body hunched a little; upper arms stay free
    guard = {}
    # there is no elbow to bend, so the arms move forward to clear the chest, one in front of the other
    for arm, side, lift, out in (("right_arm_lower", 1, -112, -9), ("left_arm_lower", -1, -92, -5)):
        pose, braced = (lift, -50 * side, 0), (lift - 3, -50 * side, 0)
        guard[arm] = {"rotation": kf((0, pose), (0.5, braced), (1.0, pose)),
                      "position": kf((0, (0, 0, out)), (1.0, (0, 0, out)))}
    guard["body"] = {"rotation": kf((0, (8, 0, 0)), (1.0, (8, 0, 0)))}
    clips["guard"] = {"loop": True, "animation_length": 1.0, "bones": guard}
    # clap: all four hands swing out, then slam together in front
    clap = {}
    for arm, side in (("right_arm", 1), ("right_arm_lower", 1), ("left_arm", -1),
                      ("left_arm_lower", -1)):
        clap[arm] = {"rotation": kf((0, (-60, 35 * side, 0)), (0.2, (-85, -30 * side, 0)),
                                    (0.32, (-85, -30 * side, 0)), (0.5, (0, 0, 0)))}
    clap["body"] = {"rotation": kf((0, (-6, 0, 0)), (0.2, (10, 0, 0)), (0.5, (0, 0, 0)))}
    clips["clap"] = {"animation_length": 0.5, "bones": clap}
    return {f"animation.fourarms.{k}": {**v, "bones": {bn: bv for bn, bv in v["bones"].items() if bn in b}}
            for k, v in clips.items()}


def power_animations(m):
    """One-shot clips the server starts when a power is used (see OmnitrixPowerService)."""
    def still(length, poses, rise, fall):
        # ease into a pose, hold it, ease back out
        return {"animation_length": length, "bones": {
            bone: {"rotation": kf((0, (0, 0, 0)), (rise, rot), (fall, rot), (length, (0, 0, 0)))}
            for bone, rot in poses.items()}}

    if m.name == "waybig":
        # arms crossed for the cosmic ray; the beam leaves at 1.0 s. No elbows, so the straight
        # arms cross one above the other.
        clip = ("charge", still(1.5, {"right_arm": (-94, -48, 0), "left_arm": (-70, 48, 0),
                                      "body": (4, 0, 0), "head": (6, 0, 0)}, 0.3, 1.2))
    elif m.name == "blitzwolfer":
        clip = ("howl", still(1.0, {"head": (-28, 0, 0), "body": (-8, 0, 0), "right_arm": (32, 0, 22),
                                    "left_arm": (32, 0, -22)}, 0.15, 0.7))
    elif m.name == "snareoh":
        clip = ("grab", still(0.7, {"right_arm": (-92, -6, 0), "left_arm": (-92, 6, 0),
                                    "body": (8, 0, 0)}, 0.12, 0.45))
    elif m.name == "frankenstrike":
        clip = ("strike", still(0.8, {"right_arm": (-155, 0, 12), "left_arm": (-155, 0, -12),
                                      "body": (-8, 0, 0), "head": (-10, 0, 0)}, 0.12, 0.5))
    else:
        return {}
    return {f"animation.{m.name}.{clip[0]}": clip[1]}


def animations(m):
    b = set(m.bones)
    quad = m.name in ("wildmutt", "stinkfly")
    idle, walk, transform = {}, {}, {}

    if "body" in b:
        idle["body"] = {"position": loop(2.4, 0.35, axis=1)}
        walk["body"] = {"position": loop(0.8, 0.4, axis=1, steps=8)}
    for arm, ph in (("right_arm", 0.0), ("left_arm", 0.5)):
        if arm in b:
            idle[arm] = {"rotation": loop(2.4, 3, axis=2 if not quad else 0, phase=ph)}
            walk[arm] = {"rotation": loop(0.8, 30, axis=0, phase=ph)}
    for leg, ph in (("right_leg", 0.5), ("left_leg", 0.0)):
        if leg in b:
            walk[leg] = {"rotation": loop(0.8, 30, axis=0, phase=ph)}
    for extra, ph in (("right_arm_lower", 0.25), ("left_arm_lower", 0.75)):
        if extra in b:
            idle[extra] = {"rotation": loop(2.4, 4, axis=2, phase=ph)}
            walk[extra] = {"rotation": loop(0.8, 22, axis=0, phase=ph)}
    if "head" in b:
        idle["head"] = {"rotation": loop(4.8, 4, axis=1)}
    if "tail" in b:
        idle["tail"] = {"rotation": loop(1.6, 8, axis=1)}
        walk["tail"] = {"rotation": loop(0.8, 12, axis=1)}
    for wing, sign in (("right_wing", 1), ("left_wing", -1)):
        if wing in b:
            flap = loop(0.2, 28 * sign, axis=2, steps=4)
            idle[wing] = {"rotation": flap}
            walk[wing] = {"rotation": flap}

    # the transformation: rise out of a green flash, spin, settle
    transform["root"] = {
        "scale": kf((0, (0.05, 0.05, 0.05)), (0.35, (1.15, 1.15, 1.15)), (0.55, (0.95, 0.95, 0.95)), (0.7, (1, 1, 1))),
        "rotation": kf((0, (0, 540, 0)), (0.55, (0, 0, 0))),
    }
    for arm, s in (("right_arm", 1), ("left_arm", -1)):
        if arm in b:
            transform[arm] = {"rotation": kf((0, (0, 0, 0)), (0.45, (0, 0, 55 * s)), (0.9, (0, 0, 0)))}
    if "head" in b:
        transform["head"] = {"rotation": kf((0.35, (0, 0, 0)), (0.55, (-15, 0, 0)), (0.9, (0, 0, 0)))}

    # the swing: matches vanilla's 6-tick arm swing
    attack = {}
    punch = -60 if m.name == "wildmutt" else -30 if m.name == "stinkfly" else -100
    if "right_arm" in b:
        attack["right_arm"] = {"rotation": kf((0, (0, 0, 0)), (0.1, (punch, 0, 0)), (0.3, (0, 0, 0)))}
    if "right_arm_lower" in b:
        attack["right_arm_lower"] = {"rotation": kf((0, (0, 0, 0)), (0.15, (-100, 0, 0)), (0.3, (0, 0, 0)))}
    if "body" in b and m.name not in ("wildmutt", "stinkfly"):
        attack["body"] = {"rotation": kf((0, (0, 0, 0)), (0.1, (0, -12, 0)), (0.3, (0, 0, 0)))}
    if "head" in b and m.name == "wildmutt":
        attack["head"] = {"rotation": kf((0, (0, 0, 0)), (0.1, (15, 0, 0)), (0.3, (0, 0, 0)))}

    n = m.name
    # a giant takes slow, long strides
    walk_length = 0.8
    if n == "waybig":
        walk_length = 1.6
        walk = {bone: {"rotation": loop(walk_length, 24, axis=0, phase=ph)} for bone, ph in
                (("right_arm", 0.0), ("left_arm", 0.5), ("right_leg", 0.5), ("left_leg", 0.0))}
        walk["body"] = {"position": loop(walk_length, 1.2, axis=1)}
        # keep the sway small: at this arm length a few degrees is several pixels
        idle["right_arm"] = {"rotation": loop(4.8, 1.2, axis=2)}
        idle["left_arm"] = {"rotation": loop(4.8, 1.2, axis=2, phase=0.5)}
    out = {
        "format_version": "1.8.0",
        "animations": {
            f"animation.{n}.idle": {"loop": True, "animation_length": 4.8, "bones": idle},
            f"animation.{n}.walk": {"loop": True, "animation_length": walk_length, "bones": walk},
            f"animation.{n}.transform": {"animation_length": 1.0, "bones": transform},
            f"animation.{n}.attack": {"animation_length": 0.3, "bones": attack},
        },
    }
    run = run_animation(m)
    if run:
        out["animations"][f"animation.{n}.run"] = {"loop": True, "animation_length": run[0], "bones": run[1]}
    fly = fly_animation(m)
    if fly:
        out["animations"][f"animation.{n}.fly"] = {"loop": True, "animation_length": fly[0], "bones": fly[1]}
    roll = roll_animation(m)
    if roll:
        out["animations"][f"animation.{n}.roll"] = {"loop": True, "animation_length": roll[0], "bones": roll[1]}
    out["animations"].update(fourarms_animations(m))
    out["animations"].update(power_animations(m))
    return out


def omnitrix_animations():
    return {
        "format_version": "1.8.0",
        "animations": {
            "animation.omnitrix.idle": {"loop": True, "animation_length": 2.0, "bones": {}},
            "animation.omnitrix.activate": {
                "animation_length": 0.6,
                "bones": {
                    "dial": {"position": kf((0, (0, 0, 0)), (0.2, (0, 1.2, 0)), (0.6, (0, 1.2, 0)))},
                    "core": {"rotation": kf((0.2, (0, 0, 0)), (0.6, (0, 90, 0)))},
                },
            },
            "animation.omnitrix.deactivate": {
                "animation_length": 0.4,
                "bones": {"dial": {"position": kf((0, (0, 1.2, 0)), (0.4, (0, 0, 0)))}},
            },
        },
    }


def write(m, geo_dir, tex_dir, anim):
    geo_dir.mkdir(parents=True, exist_ok=True)
    tex_dir.mkdir(parents=True, exist_ok=True)
    (ASSETS / "animations").mkdir(exist_ok=True)
    m.save_geo(geo_dir / f"{m.name}.geo.json")
    tex_name = "omnitrix_device" if m.name == "omnitrix" else m.name
    glowing = m.save_textures(tex_dir / f"{tex_name}.png", tex_dir / f"{tex_name}_glowmask.png")
    (ASSETS / "animations" / f"{m.name}.animation.json").write_text(json.dumps(anim, indent="\t"))
    return glowing


def portrait(m):
    """Head-and-shoulders render for the dial, as a green hologram."""
    top = max(c.hi[1] for c in m.cubes)
    low = min(c.lo[1] for c in m.cubes)
    h = top - low
    sc = Scene(96, 96, ss=2, yaw=-20, pitch=-6, zoom=96 / (h * 0.62), center=(0, top - h * 0.3, 0))
    sc.draw(m)
    a = sc.alpha
    lum = (sc.color @ np.array([0.3, 0.59, 0.11]))
    lum = lum / max(lum[a > 0].max(), 1e-3)
    lum = 0.25 + 0.75 * lum ** 0.8
    rows = (np.arange(sc.H) // (2 * sc.ss)) % 2 == 1
    lum[rows] *= 0.78  # scanlines
    rgb = np.stack([0.24 * lum, lum, 0.32 * lum], -1)
    img = np.concatenate([rgb, a[..., None] * 0.95], -1)
    im = Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8))
    return im.resize((32, 32), Image.LANCZOS)


def paste_icons(models):
    """Put the portraits of the given aliens ({index: model}) into their cells of the dial atlas."""
    gui_path = ASSETS / "textures" / "gui" / "omnitrix.png"
    gui = Image.open(gui_path).convert("RGBA")
    for i, m in models.items():
        cell = ((i % 8) * 32, 128 + (i // 8) * 32)
        gui.paste(Image.new("RGBA", (32, 32)), cell)
        gui.alpha_composite(portrait(m), cell)
    gui.save(gui_path)
    gui.resize((512, 512), Image.NEAREST).save(PREVIEW / "omnitrix_gui.png")


def export_only(ids):
    """Bake and write just these aliens, leaving every other asset as it is."""
    PREVIEW.mkdir(exist_ok=True)
    unknown = [i for i in ids if i not in aliens.ALIENS]
    if unknown:
        raise SystemExit("unknown alien id: " + ", ".join(unknown))
    models = {}
    for index, (name, fn) in enumerate(aliens.ALIENS.items()):
        if name not in ids:
            continue
        m = fn()
        m.bake()
        g = write(m, ASSETS / "geo" / "alien", ASSETS / "textures" / "entity" / "alien", animations(m))
        models[index] = m
        print(f"{name:12s} {len(m.cubes):3d} cubes  {m.tex_w}x{m.tex_h}  glow={g}")
    paste_icons(models)


def main():
    PREVIEW.mkdir(exist_ok=True)
    models = {}
    for name, fn in aliens.ALIENS.items():
        m = fn()
        m.bake()
        g = write(m, ASSETS / "geo" / "alien", ASSETS / "textures" / "entity" / "alien", animations(m))
        models[name] = m
        print(f"{name:12s} {len(m.cubes):3d} cubes  {m.tex_w}x{m.tex_h}  glow={g}")
    om = aliens.omnitrix()
    om.bake()
    write(om, ASSETS / "geo" / "item", ASSETS / "textures" / "item", omnitrix_animations())
    print("omnitrix device written")

    # dial GUI: keep the dial + frame, replace the icon rows with 3D portraits
    gui_path = ASSETS / "textures" / "gui" / "omnitrix.png"
    gui = Image.open(gui_path).convert("RGBA")
    gui.paste(Image.new("RGBA", (256, 128)), (0, 128))
    for i, m in enumerate(models.values()):
        gui.alpha_composite(portrait(m), ((i % 8) * 32, 128 + (i // 8) * 32))
    gui.save(gui_path)
    gui.resize((512, 512), Image.NEAREST).save(PREVIEW / "omnitrix_gui.png")
    return models


def animations_only(ids):
    """Rewrite just the animation JSON (no baking): python3 export.py --animations-only [ids]."""
    (ASSETS / "animations").mkdir(exist_ok=True)
    for name, fn in aliens.ALIENS.items():
        if ids and name not in ids:
            continue
        m = fn()
        (ASSETS / "animations" / f"{name}.animation.json").write_text(json.dumps(animations(m), indent="\t"))
        print("animations", name)


if __name__ == "__main__":
    if "--animations-only" in sys.argv:
        animations_only([a for a in sys.argv[1:] if not a.startswith("--") and "/" not in a])
    elif [a for a in sys.argv[1:] if not a.startswith("--") and "/" not in a]:
        export_only([a for a in sys.argv[1:] if not a.startswith("--") and "/" not in a])
    else:
        main()
