"""Bake every model and write GeckoLib assets into the mod, plus the dial icons and a transformation clip."""
import json
import sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np
from PIL import Image

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import alien_clips
import aliens
from engine import Scene
from motion import anim_text

_PATH_ARGS = [a for a in sys.argv[1:] if not a.startswith("--") and "/" in a]
ASSETS = Path(_PATH_ARGS[0]) if _PATH_ARGS else HERE.parents[1] / "common/src/main/resources/assets/bentenmod"
PREVIEW = HERE / "out"


def kf(*pairs):
    return {f"{t:.2f}": list(v) for t, v in pairs}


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
    if m.name == "ditto":  # his clones have a GlowLayer and the player's Ditto has none
        m.save_textures(tex_dir / "ditto_clone.png", tex_dir / "ditto_clone_glowmask.png", under_layer=True)
    (ASSETS / "animations" / f"{m.name}.animation.json").write_text(anim)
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


def paste_icons(icons):
    """Put the portraits of the given aliens ({index: portrait}) into their cells of the dial atlas."""
    gui_path = ASSETS / "textures" / "gui" / "omnitrix.png"
    gui = Image.open(gui_path).convert("RGBA")
    for i, icon in icons.items():
        cell = ((i % 8) * 32, 128 + (i // 8) * 32)
        gui.paste(Image.new("RGBA", (32, 32)), cell)
        gui.alpha_composite(icon, cell)
    gui.save(gui_path)
    gui.resize((512, 512), Image.NEAREST).save(PREVIEW / "omnitrix_gui.png")


def bake_alien(name):
    m = aliens.ALIENS[name]()
    m.bake()
    g = write(m, ASSETS / "geo" / "alien", ASSETS / "textures" / "entity" / "alien", anim_text(name, alien_clips.specs(name)))
    size = f"{len(m.cubes):3d} cubes  {m.tex_w}x{m.tex_h}  glow={g}"
    return name, size, portrait(m)


def export_only(ids):
    """Bake and write just these aliens, leaving every other asset as it is."""
    PREVIEW.mkdir(exist_ok=True)
    unknown = [i for i in ids if i not in aliens.ALIENS]
    if unknown:
        raise SystemExit("unknown alien id: " + ", ".join(unknown))
    order = list(aliens.ALIENS)
    icons = {}
    with ProcessPoolExecutor(4) as pool:
        for name, size, icon in pool.map(bake_alien, ids):
            print(f"{name:14s} {size}", flush=True)
            icons[order.index(name)] = icon
    paste_icons(icons)


def main():
    export_only(list(aliens.ALIENS))
    om = aliens.omnitrix()
    om.bake()
    write(om, ASSETS / "geo" / "item", ASSETS / "textures" / "item", json.dumps(omnitrix_animations(), indent="\t"))
    print("omnitrix device written")


def animations_only(ids):
    """Rewrite just the animation JSON (no baking): python3 export.py --animations-only [ids]."""
    (ASSETS / "animations").mkdir(exist_ok=True)
    for name in ids or aliens.ALIENS:
        (ASSETS / "animations" / f"{name}.animation.json").write_text(anim_text(name, alien_clips.specs(name)))
        print("animations", name)


if __name__ == "__main__":
    if "--animations-only" in sys.argv:
        animations_only([a for a in sys.argv[1:] if not a.startswith("--") and "/" not in a])
    elif [a for a in sys.argv[1:] if not a.startswith("--") and "/" not in a]:
        export_only([a for a in sys.argv[1:] if not a.startswith("--") and "/" not in a])
    else:
        main()
