"""Bake the boss/mob models and write GeckoLib assets (geo, animations, textures, glow masks).

Writes only geo/entity, animations/entity and textures/entity; alien and Omnitrix assets are not touched.
Usage: python3 export_creatures.py [--clips] [assets_dir] [id ...]   (no ids: every creature)
--clips writes the animations only, which skips the slow texture bake.
"""
import json
import re
import sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
CLIPS_ONLY = "--clips" in sys.argv
ARGS = [a for a in sys.argv[1:] if a != "--clips"]
sys.argv = sys.argv[:1]  # export.py reads argv[1] at import; this script has its own path handling
import clips
import creatures
import kraab as kraab_model

_PATHS = [a for a in ARGS if "/" in a]
IDS = [a for a in ARGS if "/" not in a]
ASSETS = Path(_PATHS[0]) if _PATHS else HERE.parents[1] / "common/src/main/resources/assets/bentenmod"


def anim_json(name, spec):
    anims = {}
    for an, (length, looping, bones) in spec.items():
        entry = {"animation_length": length, "bones": bones}
        if looping:
            entry = {"loop": True, **entry}
        anims[f"animation.{name}.{an}"] = entry
    return {"format_version": "1.8.0", "animations": anims}


def anim_text(name, spec):
    """The clip file with one line per bone channel: dense keys stay readable and the file stays small."""
    text = json.dumps(anim_json(name, spec), indent="\t")
    return re.sub(r"\[\s+([^\[\]]+?)\s+\]", lambda m: "[" + re.sub(r"\s+", "", m.group(1)) + "]", text).replace(
        "],\n\t\t\t\t\t\t", "], ")


def write(name, assets, clips_only):
    geo, anim, tex = (assets / d / "entity" for d in ("geo", "animations", "textures"))
    (anim / f"{name}.animation.json").write_text(anim_text(name, clips.ANIMATIONS[name]()))
    if clips_only:
        return f"{name:20s} clips"
    if name == "kraab":  # the Kraab keeps its hand-drawn texture, so only geo and clips are written
        kraab_model.save_geo(geo / "kraab.geo.json")
        return f"{'kraab':20s} {len(kraab_model.PARTS):3d} cubes  64x64  (texture textures/model/entities/kraab.png)"
    m = creatures.CREATURES[name]()
    m.bake()
    m.save_geo(geo / f"{name}.geo.json")
    glowing = m.save_textures(tex / f"{name}.png", tex / f"{name}_glowmask.png")
    top = max(c.hi[1] for c in m.cubes)
    return f"{name:20s} {len(m.cubes):3d} cubes  {m.tex_w}x{m.tex_h}  height={top:.1f}px  glow={glowing}"


def main():
    for d in ("geo", "animations", "textures"):
        (ASSETS / d / "entity").mkdir(parents=True, exist_ok=True)
    names = [n for n in (*creatures.CREATURES, "kraab") if not IDS or n in IDS]
    with ProcessPoolExecutor(4) as pool:
        for line in pool.map(write, names, [ASSETS] * len(names), [CLIPS_ONLY] * len(names)):
            print(line, flush=True)


if __name__ == "__main__":
    main()
