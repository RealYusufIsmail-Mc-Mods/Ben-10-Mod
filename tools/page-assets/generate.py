"""Builds the README and CurseForge images in docs/images/ from the mod's own models, clips and textures.

Usage: python3 tools/page-assets/generate.py [banner aliens bosses crafter]     (default: all four)

Rerun it after changing a model or texture. The first run paints every model, which takes about a minute; they are
then cached in tools/alien-gen/out/review/. CurseForge loads these files from the 1.20.1 branch, so keep their names.
"""
import json
import sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "common/src/main/resources/assets/bentenmod"
TEXTURES = ASSETS / "textures"
RECIPES = ROOT / "common/src/generated/resources/data/bentenmod/recipes"
LANG = json.loads((ROOT / "common/src/generated/resources/assets/bentenmod/lang/en_us.json").read_text())
OUT = ROOT / "docs" / "images"

sys.path.insert(0, str(ROOT / "tools" / "alien-gen"))
ARGV, sys.argv = sys.argv[1:], sys.argv[:1]  # the alien-gen modules read argv at import
import aliens
import animate
import kraab
import review
from engine import Model, Scene, flat

INK = (13, 17, 15)
PANEL = (31, 42, 36)
LIME = (120, 226, 40)
MOSS = (50, 84, 44)
PAPER = (238, 243, 234)
GREY = (158, 172, 160)
FONT = "/System/Library/Fonts/Supplemental/DIN Condensed Bold.ttf"

# the clip and how far through it (0 to 1) each alien is shown
POSES = {
    "heatblast": ("fire", 0.4), "wildmutt": ("pounce", 0.6), "diamondhead": ("shoot", 0.4), "xlr8": ("run", 0.8),
    "greymatter": ("analyse", 0.6), "fourarms": ("haymaker", 0.2), "stinkfly": ("fly", 0.35), "ripjaws": ("bite", 0.8),
    "upgrade": ("pulse", 0.8), "ghostfreak": ("fly", 0.4), "cannonbolt": ("attack", 0.8), "wildvine": ("whip", 0.4),
    "ditto": ("split", 0.4), "eyeguy": ("beam", 0.4), "waybig": ("charge", 0.4), "blitzwolfer": ("run", 0.4),
    "snareoh": ("grab", 0.4), "frankenstrike": ("strike", 0.4), "vilgax": ("melee", 0.9), "zs_skayr": ("summon", 0.8),
    "prison_warden": ("attack", 0.8),
}


HOVER = ("stinkfly", "ghostfreak")  # shown off the ground


def font(size):
    return ImageFont.truetype(FONT, size)


def label(d, cx, y, text, size, fill=PAPER):
    d.text((cx, y), text, font=font(size), fill=fill, anchor="ms")


def hourglass(d, cx, cy, r, fill, waist=0.16):
    """The Omnitrix symbol: two wedges that almost meet, filling a circle of radius r."""
    w, h = r * 0.80, r * 0.60
    n = r * waist
    d.polygon([(cx - w, cy - h), (cx + w, cy - h), (cx + n, cy), (cx + w, cy + h), (cx - w, cy + h), (cx - n, cy)],
              fill=fill)


# ------------------------------------------------------------------ models
def pose_of(name):
    if name not in POSES:
        return {}
    clip_name, at = POSES[name]
    path = ASSETS / "animations" / f"{name}.animation.json"
    if not path.exists():
        path = ASSETS / "animations" / "entity" / path.name
    clips = {k.split(".")[-1]: v for k, v in json.loads(path.read_text())["animations"].items()}
    clip = clips[clip_name]
    return animate.sample(clip, at * clip["animation_length"], False)


def textured(name, sheet):
    """An empty model that shows an existing texture instead of a painted one."""
    m = Model(name)
    m.tex = np.asarray(sheet.convert("RGBA"), float) / 255
    m.gm = np.zeros_like(m.tex)
    return m


def kraab_model():
    """The Kraab with its hand-drawn texture, laid out on each cube as vanilla box UVs."""
    painted = review.crab()
    m = textured("kraab", Image.open(TEXTURES / "model/entities/kraab.png"))
    m.bones, m.cubes = painted.bones, painted.cubes
    bones = kraab.geo()["minecraft:geometry"][0]["bones"]
    for cube, bone in zip(m.cubes, bones):
        box = bone["cubes"][0]
        (u, v), (w, h, d) = box["uv"], [round(s) for s in box["size"]]
        cube.uv = {"east": (u, v + d, d, h), "north": (u + d, v + d, w, h), "west": (u + d + w, v + d, d, h),
                   "south": (u + 2 * d + w, v + d, w, h), "up": (u + d, v, w, d), "down": (u + d + w, v, w, d)}
    return m, dict(painted.rest)


def model(name):
    if name == "kraab":
        return kraab_model()
    if name == "ben":
        m = aliens.ben()
        m.bake()
        return m, {"left_arm": (70, 0, 20), "right_arm": (42, 0, -38)}
    return review.baked(name), pose_of(name)


def cutout(scene, glow=0.5):
    """The scene as (colour with alpha, light it gives off), without the engine's studio background."""
    lit = 1 - np.exp(-scene.color * 1.3)
    rgb = np.clip(lit / (1 - np.exp(-1.3)), 0, 1)
    body = Image.fromarray((np.dstack([rgb, scene.alpha]) * 255).astype(np.uint8), "RGBA")
    emit = Image.fromarray((np.clip(scene.emit, 0, 1) * 255 * glow).astype(np.uint8))
    size = (scene.W // scene.ss, scene.H // scene.ss)
    halo = emit.filter(ImageFilter.GaussianBlur(7 * scene.ss)).resize(size, Image.LANCZOS)
    # premultiplied, or the empty black round the model darkens its outline
    return body.convert("RGBa").resize(size, Image.LANCZOS).convert("RGBA"), halo


def figure(name, zoom, yaw=-32.0, pitch=-6.0):
    """A posed model at `zoom` px per model unit, cropped, with where its feet are in that crop."""
    m, pose = model(name)
    top = max(c.hi[1] for c in m.cubes)
    side = int(top * 2.6 * zoom) + 80
    scene = Scene(side, side, ss=2, yaw=yaw, pitch=pitch, zoom=zoom, center=(0, top / 2, 0))
    scene.draw(m, pose)
    body, halo = cutout(scene)
    feet = scene.project(np.array([[0, 0, 0.0]]))[0][0]
    x0, y0, x1, y1 = body.getchannel("A").getbbox()
    pad = 30
    box = (x0 - pad, y0 - pad, x1 + pad, y1 + pad)
    return body.crop(box), halo.crop(box), (feet[0] / 2 - box[0], feet[1] / 2 - box[1]), pad


def fitted(name, w, h, yaw=-32.0):
    """A posed model as large as fits in w by h."""
    m, _ = model(name)
    zoom = 3.0
    body, _, _, pad = figure(name, zoom, yaw)
    return figure(name, zoom * min(w / (body.width - 2 * pad), h / (body.height - 2 * pad)), yaw)


def place(img, fig, x, y, on_feet=False):
    """Pastes a figure centred on x with its lowest point (or its feet) at y, then adds its light."""
    body, halo, feet, pad = fig
    at = (round(x - (feet[0] if on_feet else body.width / 2)), round(y - (feet[1] if on_feet else body.height - pad)))
    img.paste(body, at, body)
    layer = Image.new("RGB", img.size)
    layer.paste(halo, at)
    lit = 255 - (255 - np.asarray(img, float)) * (255 - np.asarray(layer, float)) / 255
    img.paste(Image.fromarray(lit.astype(np.uint8)))


def shadow(img, x, y, w, strength=130):
    s = Image.new("L", img.size)
    ImageDraw.Draw(s).ellipse((x - w / 2, y - w * 0.09, x + w / 2, y + w * 0.09), fill=strength)
    img.paste((0, 0, 0), (0, 0), s.filter(ImageFilter.GaussianBlur(8)))


def _fitted(args):
    return fitted(*args)


def _figure(args):
    return figure(*args)


def ground(img, y, cols, tile, seed=4):
    """A strip of blocks from the block textures in `cols`, picked at random, one block tall per entry."""
    rng = np.random.default_rng(seed)
    faces = [[Image.open(TEXTURES / "block" / f"{n}.png").convert("RGB").crop((0, 0, 16, 16))
              .resize((tile, tile), Image.NEAREST) for n in row] for row in cols]
    for r, row in enumerate(faces):
        for x in range(0, img.width, tile):
            face = row[0] if rng.random() < 0.86 else row[rng.integers(len(row))]
            img.paste(face.point(lambda v, k=0.9 - r * 0.3: int(v * k)), (x, y + r * tile))


# ------------------------------------------------------------------ images
LETTERS = {
    "B": ("####.", "#...#", "####.", "#...#", "####."), "E": ("#####", "#....", "####.", "#....", "#####"),
    "N": ("#...#", "##..#", "#.#.#", "#..##", "#...#"), "1": (".##", "###", ".##", ".##", ".##"),
    "0": ("#####", "#...#", "#...#", "#...#", "#####"), " ": ("..",) * 5,
    "M": ("#...#", "##.##", "#.#.#", "#...#", "#...#"), "O": ("#####", "#...#", "#...#", "#...#", "#####"),
    "D": ("####.", "#...#", "#...#", "#...#", "####."),
}


def title(text, zoom):
    """The text built out of blocks, digits in green."""
    m = Model("title", 512, 512)
    x = 0.0
    spans = []
    for ch in text:
        rows = LETTERS[ch]
        mat = flat("7be02a" if ch.isdigit() else "eef3ea", noise=0.05)
        for r, row in enumerate(rows):
            for c, on in enumerate(row):
                if on == "#":
                    spans.append((x + c, 4 - r, mat))
        x += len(rows[0]) + (0 if ch == " " else 1)
    for bx, by, mat in spans:  # the model's x runs to the viewer's left
        m.box("root", ((x / 2 - bx - 1) * 4, by * 4, 0), (4, 4, 5), mat)
    m.cull_hidden = True
    m.bake()
    scene = Scene(int(x * 4 * zoom) + 160, int(20 * zoom) + 160, ss=2, yaw=12, pitch=10, zoom=zoom, center=(0, 10, 2))
    scene.draw(m)
    body, _ = cutout(scene)
    return body.crop(body.getchannel("A").getbbox())


def banner(pool):
    w, h, floor = 1600, 640, 552
    big = Image.new("RGB", (w * 2, h * 2), INK)
    d = ImageDraw.Draw(big)
    cx, cy = 2220, 590
    for r, fill in ((570, (104, 118, 108)), (524, (52, 62, 56)), (480, (16, 22, 18))):
        d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=fill)
    # the green shows between the dial's two dark wedges, inside the ring
    d.pieslice((cx - 450, cy - 450, cx + 450, cy + 450), 218, 322, fill=LIME)
    d.pieslice((cx - 450, cy - 450, cx + 450, cy + 450), 38, 142, fill=LIME)
    d.rectangle((cx - 40, cy - 60, cx + 40, cy + 60), fill=LIME)
    img = big.resize((w, h), Image.LANCZOS)
    ground(img, floor, [["null_void_stone"], ["null_void_stone"]], 48)
    # back row first: name, zoom, yaw, x, feet
    team = [("waybig", 4.2, -20.0, 1110, floor + 4), ("stinkfly", 5.2, -40.0, 772, 214),
            ("ghostfreak", 5.4, 26.0, 1452, 250),
            ("diamondhead", 7.0, -34.0, 838, floor + 8), ("wildvine", 6.2, 30.0, 1330, floor + 8),
            ("fourarms", 7.4, -24.0, 966, floor + 24), ("cannonbolt", 6.4, 28.0, 1470, floor + 26),
            ("xlr8", 6.6, -44.0, 742, floor + 40), ("heatblast", 7.4, 24.0, 1232, floor + 40)]
    for (name, _, _, x, y), fig in zip(team, pool.map(_figure, [(n, z, a) for n, z, a, _, _ in team])):
        if y > floor:
            shadow(img, x, y, 170)
        place(img, fig, x, y, on_feet=True)
    for text, y in (("BEN 10", 84), ("MOD", 224)):
        logo = title(text, 5.0)
        img.paste(logo, (62, y), logo)
    d = ImageDraw.Draw(img)
    d.text((66, 392), f"All {len(aliens.ALIENS)} aliens from the original series", font=font(46), fill=PAPER)
    d.text((66, 450), "Minecraft 1.20.1 for Forge and Fabric", font=font(36), fill=GREY)
    img.save(OUT / "banner.png", optimize=True)


def aliens_page(pool):
    cols, tw, th, gap = 6, 250, 292, 14
    names = list(aliens.ALIENS)
    rows = -(-len(names) // cols)
    img = Image.new("RGB", (cols * tw + (cols + 1) * gap, rows * th + (rows + 1) * gap), INK)
    d = ImageDraw.Draw(img)
    spots = [(gap + i % cols * (tw + gap), gap + i // cols * (th + gap)) for i in range(len(names))]
    for (x, y), n in zip(spots, names):
        d.rectangle((x, y, x + tw - 1, y + th - 1), fill=PANEL)
        hourglass(d, x + tw / 2, y + 122, 128, MOSS)
        d.rectangle((x, y + th - 52, x + tw - 1, y + th - 1), fill=LIME)
        label(d, x + tw / 2, y + th - 13, LANG[f"alien.bentenmod.{n}"].upper(), 38, INK)
    for (x, y), n, fig in zip(spots, names, pool.map(_fitted, [(n, tw - 26, th - 78) for n in names])):
        shadow(img, x + tw / 2, y + th - 66, 130, 110)
        lift = (th - 18 - fig[0].height) / 2 if n in HOVER else 0
        place(img, fig, x + tw / 2, y + th - 62 - lift)
    img.save(OUT / "aliens.png", optimize=True)


def bosses(pool):
    w, h, floor = 1600, 640, 500
    img = Image.new("RGB", (w, h), (30, 20, 44))
    d = ImageDraw.Draw(img)
    rng = np.random.default_rng(12)
    for _ in range(26):  # islands of the Null Void, far off
        x, y, s = rng.integers(0, w), rng.integers(20, 380), rng.integers(1, 4)
        for k in range(3):
            d.rectangle((x + k * 12 * s, y + k * 8 * s, x + (9 - k) * 12 * s, y + (k + 1) * 8 * s), fill=(44, 31, 62))
    ground(img, floor, [["null_void_stone", "null_crystal_ore", "taydenite_ore"], ["null_void_stone"],
                        ["null_void_stone"]], 64)
    d.rectangle((0, floor + 60, w, h), fill=INK)
    cast = [("kraab", -30.0, 170, "KRAAB", "Hunts you for the Omnitrix"),
            ("vilgax", -26.0, 500, "VILGAX", "Summoned with a beacon"),
            ("ben", -10.0, 800, "BEN", "For scale"),
            ("prison_warden", 24.0, 1090, "PRISON WARDEN", "Guards the prison vault"),
            ("zs_skayr", 30.0, 1400, "ZS'SKAYR", "Drops Master Control")]
    d = ImageDraw.Draw(img)
    for (n, _, x, name, note), fig in zip(cast, pool.map(_figure, [(n, 7.4, yaw) for n, yaw, *_ in cast])):
        shadow(img, x, floor + 14, 190)
        place(img, fig, x, floor + 14)
        label(d, x, h - 38, name, 40, GREY if n == "ben" else LIME)
        label(d, x, h - 9, note, 27, GREY)
    img.save(OUT / "bosses.png", optimize=True)


def crafter_block(zoom):
    """The Omnitrix Crafter from its block model and textures."""
    block = json.loads((ASSETS / "models/block/omnitrix_crafter_device.json").read_text())
    names = {k: v.split("/")[-1] for k, v in block["textures"].items()}
    faces = sorted(set(names.values()))
    sheet = Image.new("RGBA", (16 * len(faces), 16))
    for i, n in enumerate(faces):
        sheet.paste(Image.open(TEXTURES / "block" / f"{n}.png").convert("RGBA").crop((0, 0, 16, 16)), (16 * i, 0))
    m = textured("crafter", sheet)
    for i, e in enumerate(block["elements"]):
        lo, hi = np.array(e["from"], float), np.array(e["to"], float)
        cube = m.box("root", lo - (8, 0, 8), hi - lo, None, inflate=i * 0.004)  # its posts and lid share planes
        for side, f in e["faces"].items():
            a, b = (2, 1) if side in ("east", "west") else (0, 2) if side in ("up", "down") else (0, 1)
            near = (lo[a], lo[b] if b == 2 else 16 - hi[b], hi[a], hi[b] if b == 2 else 16 - lo[b])
            u0, v0, u1, v1 = (int(v) for v in f.get("uv", near))
            cube.uv[side] = (16 * faces.index(names[f["texture"][1:]]) + u0, v0, u1 - u0, v1 - v0)
    scene = Scene(int(26 * zoom), int(26 * zoom), ss=2, yaw=-38, pitch=-28, zoom=zoom, center=(0, 7, 0))
    scene.draw(m)
    body, _ = cutout(scene)
    return body.crop(body.getchannel("A").getbbox())


def item(name, size):
    return Image.open(TEXTURES / "item" / f"{name}.png").convert("RGBA").crop((0, 0, 16, 16)).resize(
        (size, size), Image.NEAREST)


def crafter(_):
    w, h, k = 1600, 640, 3
    img = Image.new("RGB", (w, h), INK)
    d = ImageDraw.Draw(img)
    d.rectangle((0, 0, 799, h), fill=PANEL)
    hourglass(d, 400, 300, 330, MOSS)
    block = crafter_block(22)
    shadow(img, 400, 300 + block.height / 2 - 40, 430, 170)
    img.paste(block, (400 - block.width // 2, 300 - block.height // 2), block)
    label(d, 400, h - 26, "OMNITRIX CRAFTER", 50, PAPER)

    screen = Image.open(TEXTURES / "gui/omnitrix_crafter.png").convert("RGBA").crop((0, 0, 176, 166))
    screen = screen.resize((176 * k, 166 * k), Image.NEAREST)
    x, y = 800 + (800 - screen.width) // 2, 34
    img.paste(screen, (x, y), screen)
    recipe = json.loads((RECIPES / "omnitrix_core.json").read_text())
    icons = {c: (v.get("item") or v["tag"]).split("/")[-1].split(":")[-1] for c, v in recipe["key"].items()}
    slots = [(icons[c], 30 + 18 * i, 17 + 18 * r) for r, row in enumerate(recipe["pattern"])
             for i, c in enumerate(row) if c != " "]
    result = recipe["result"]["item"].split(":")[-1]
    for name, sx, sy in [*slots, (result, 124, 35)]:  # where OmnitrixCrafterMenu puts its slots
        icon = item(name, 16 * k)
        img.paste(icon, (x + sx * k, y + sy * k), icon)
    label(d, x + screen.width / 2, h - 26, f"BUILDS THE {LANG[f'item.bentenmod.{result}'].upper()}", 50, PAPER)
    img.save(OUT / "crafter.png", optimize=True)


PAGES = {"banner": banner, "aliens": aliens_page, "bosses": bosses, "crafter": crafter}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    with ProcessPoolExecutor(3) as workers:
        for page in ARGV or PAGES:
            PAGES[page](workers)
            print("wrote", (OUT / f"{page}.png").relative_to(ROOT))
