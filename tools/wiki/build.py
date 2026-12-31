#!/usr/bin/env python3
"""Build the static Ben 10 Mod player wiki into build/wiki."""

from __future__ import annotations

import html
import json
import re
import shutil
from collections import defaultdict
from pathlib import Path

from PIL import Image


ROOT = Path(__file__).resolve().parents[2]
COMMON = ROOT / "common" / "src"
MAIN_RESOURCES = COMMON / "main" / "resources"
GENERATED_RESOURCES = COMMON / "generated" / "resources"
LANG_FILE = GENERATED_RESOURCES / "assets" / "bentenmod" / "lang" / "en_us.json"
ALIEN_DIR = MAIN_RESOURCES / "data" / "bentenmod" / "aliens"
RECIPE_DIR = GENERATED_RESOURCES / "data" / "bentenmod" / "recipes"
ARMOR_DIR = MAIN_RESOURCES / "data" / "bentenmod" / "armor_sets"
LOOT_DIR = GENERATED_RESOURCES / "data" / "bentenmod" / "loot_tables"
BIOME_MODIFIER_DIR = GENERATED_RESOURCES / "data" / "bentenmod" / "forge" / "biome_modifier"
PLACED_DIR = GENERATED_RESOURCES / "data" / "bentenmod" / "worldgen" / "placed_feature"
CONFIGURED_DIR = GENERATED_RESOURCES / "data" / "bentenmod" / "worldgen" / "configured_feature"
ADVANCEMENT_DIR = GENERATED_RESOURCES / "data" / "bentenmod" / "advancements"
WIKI_SOURCE = ROOT / "wiki"
OUTPUT = ROOT / "build" / "wiki"

CURSEFORGE_URL = "https://www.curseforge.com/minecraft/mc-mods/ben-ten-mod"
GITHUB_URL = "https://github.com/RealYusufIsmail/Ben-10-Mod"
RELEASES_URL = f"{GITHUB_URL}/releases"

NAV = [
    ("index.html", "Home", "home"),
    ("getting-started.html", "Getting started", "getting-started"),
    ("omnitrix.html", "Omnitrix", "omnitrix"),
    ("aliens.html", "Aliens", "aliens"),
    ("bosses.html", "Bosses", "bosses"),
    ("roadmap.html", "Roadmap", "roadmap"),
]

# Shown in the "Reference" menu: lookup tables rather than the guided path.
NAV_REFERENCE = [
    ("rustbucket.html", "Rustbucket", "rustbucket"),
    ("items.html", "Items & blocks", "items"),
    ("recipes.html", "Recipes", "recipes"),
    ("ores-and-armour.html", "Ores & armour", "ores"),
    ("null-void.html", "Null Void", "null-void"),
    ("missions.html", "Missions", "missions"),
    ("advancements.html", "Advancements", "advancements"),
]

FOOTER_LINKS = [
    ("aliens.html", "Aliens"),
    ("omnitrix.html", "Omnitrix"),
    ("roadmap.html", "Roadmap"),
]

# Per-alien move notes. Numbers come from omnitrix/FourArmsMoves.java (HAYMAKER_MULTIPLIER, GUARD_MULTIPLIER,
# CLAP_RANGE, the 40-tick slowness on the clap); update both together.
ALIEN_MOVES = {
    "fourarms": [
        "Four-hit combo: your punches chain, and the fourth is a haymaker that hits 1.5 times as hard with extra knockback. A pause of 1.5 seconds resets the combo.",
        "Sneak to guard: damage from the front is cut to 40 percent.",
        "Thunder clap: a 6-block cone in front of you that damages, knocks back and stuns for 2 seconds. With mob griefing on, it also breaks glass and leaves.",
    ],
    "waybig": [
        "Cosmic Ray: he crosses his arms for a second, then fires up to 48 blocks. It does 20 damage, splashes what stands near and breaks no blocks.",
        "He is 8 blocks tall: the watch refuses where he doesn't fit, he steps up 1.25 blocks and reaches further, and he recharges for two minutes when his time runs out.",
    ],
}

ENTITY_LABELS = {
    "crab": "Kraab",
    "vilgax": "Vilgax",
    "vilgax_drone": "Vilgax Drone",
    "zs_skayr": "Zs'Skayr",
    "null_void_prisoner": "Null Void Prisoner",
    "null_guardian": "Null Guardian",
    "lepidopterran": "Lepidopterran Scout",
    "prison_warden": "Prison Warden",
}

BOSS_SOURCE = {
    "crab": "entity/CrabEntity.java",
    "vilgax": "entity/VilgaxEntity.java",
    "vilgax_drone": "entity/VilgaxDroneEntity.java",
    "zs_skayr": "entity/ZsSkayrEntity.java",
    "null_guardian": "entity/NullGuardianEntity.java",
    "lepidopterran": "entity/LepidopterranEntity.java",
    "prison_warden": "entity/PrisonWardenEntity.java",
}

BOSS_ATTACKS = {
    "crab": "Kraab closes in for melee attacks and fires bolts at range.",
    "vilgax": "Vilgax uses melee attacks and a ground slam. At half health he enters phase two, gains speed and resistance, and calls in drones.",
    "vilgax_drone": "Drones fly after the player, dash toward nearby targets, and attack at close range.",
    "zs_skayr": "Zs'Skayr fires shadow bolts, summons Null Void Prisoners, and turns invisible briefly as he blinks.",
    "null_guardian": "A neutral flyer uses a tractor beam to pull an attacker close, then strikes with its tentacles.",
    "lepidopterran": "Fast scouts dive at targets and spit slime that slows them.",
    "prison_warden": "The persistent prison boss swings a shock baton, slows its target, and summons prisoner reinforcements.",
}


def read_json(path: Path):
    return json.loads(path.read_text(encoding="utf-8"))


def json_files(path: Path) -> dict[str, dict]:
    return {file.stem: read_json(file) for file in sorted(path.glob("*.json"))}


NUMBER_WORDS = ["zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven",
                "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen", "twenty"]


def number_word(value: int) -> str:
    return NUMBER_WORDS[value] if 0 <= value < len(NUMBER_WORDS) else str(value)


def escaped(value) -> str:
    return html.escape(str(value), quote=True)


def readable_id(value: str) -> str:
    value = value.rsplit(":", 1)[-1].replace("/", " ").replace("_", " ")
    return " ".join(part[:1].upper() + part[1:] for part in value.split())


def resource_parts(resource: str) -> tuple[str, str]:
    if ":" in resource:
        return tuple(resource.split(":", 1))
    return "bentenmod", resource


class WikiBuilder:
    def __init__(self):
        self.lang = read_json(LANG_FILE)
        self.aliens = json_files(ALIEN_DIR)
        self.recipes = json_files(RECIPE_DIR)
        self.armor_sets = json_files(ARMOR_DIR)
        self.entity_loot = json_files(LOOT_DIR / "entities")
        self.block_loot = json_files(LOOT_DIR / "blocks")
        self.placed = json_files(PLACED_DIR)
        self.configured = json_files(CONFIGURED_DIR)
        self.progression = (ROOT / "docs" / "design" / "progression.md").read_text(encoding="utf-8")
        self.roadmap = (ROOT / "docs" / "design" / "roadmap.md").read_text(encoding="utf-8")
        self.changelog = (ROOT / "CHANGELOG.md").read_text(encoding="utf-8")
        self.item_ids = sorted(key.removeprefix("item.bentenmod.") for key in self.lang if key.startswith("item.bentenmod."))
        self.block_ids = sorted(key.removeprefix("block.bentenmod.") for key in self.lang if key.startswith("block.bentenmod."))
        self.recipe_outputs = defaultdict(list)
        self.loot_sources = defaultdict(list)
        self.worldgen = self.load_worldgen()
        self.recipe_rows = self.load_recipes()
        self.item_rows = self.load_item_rows()
        self.boss_rows = self.load_bosses()
        self.release_title, self.release_intro = self.load_release()
        self.key_letters = self.load_key_letters()
        self.default_recharge = self.load_default_recharge()
        self.projector_durability = self.load_projector_durability()

    def name(self, resource: str, kind: str | None = None) -> str:
        namespace, path = resource_parts(resource)
        if namespace == "bentenmod":
            if kind == "block" and f"block.bentenmod.{path}" in self.lang:
                return self.lang[f"block.bentenmod.{path}"]
            if kind == "item" and f"item.bentenmod.{path}" in self.lang:
                return self.lang[f"item.bentenmod.{path}"]
            if f"item.bentenmod.{path}" in self.lang:
                return self.lang[f"item.bentenmod.{path}"]
            if f"block.bentenmod.{path}" in self.lang:
                return self.lang[f"block.bentenmod.{path}"]
        return readable_id(path)

    def guide_text(self, entry: str, *parts: str, keys: tuple[str, ...] = ()) -> str:
        """Parts of a Field Guide entry as one paragraph, its keys shown as the defaults."""
        text = " ".join(self.lang[f"guide.bentenmod.entry.{entry}.{part}"] for part in parts)
        return text % tuple(self.key_letters[f"key.bentenmod.{key}"] if key != "sneak" else "Shift"
                            for key in keys) if keys else text

    def load_release(self) -> tuple[str, str]:
        match = re.search(r"^## \[([^\]]+)\][^\n]*\n\n([^\n]+)", self.changelog, re.MULTILINE)
        if not match:
            raise ValueError("Could not find the current release section in CHANGELOG.md")
        return match.group(1), match.group(2).strip()

    def load_default_recharge(self) -> int:
        definition = (COMMON / "main" / "java" / "io" / "github" / "realyusufismail" / "bentenmod" / "alien" / "AlienDefinition.java").read_text(encoding="utf-8")
        match = re.search(r'optionalFieldOf\("recharge_ticks",\s*(\d+)\)', definition)
        if not match:
            raise ValueError("Could not find the default recharge value in AlienDefinition.java")
        return int(match.group(1))

    @staticmethod
    def load_projector_durability() -> int:
        source = (COMMON / "main" / "java" / "io" / "github" / "realyusufismail" / "bentenmod" / "core" / "init" / "ItemInit.java").read_text(encoding="utf-8")
        match = re.search(r"NULL_VOID_PROJECTOR\s*=.*?\.durability\((\d+)\)", source, re.DOTALL)
        if not match:
            raise ValueError("Could not find Null Void Projector durability in its item class")
        return int(match.group(1))

    def load_key_letters(self) -> dict[str, str]:
        roots = [ROOT / "forge" / "src" / "main" / "java", ROOT / "fabric" / "src" / "main" / "java"]
        found = defaultdict(set)
        pattern = re.compile(r'KeyMapping\(\s*"(key\.bentenmod\.[a-z_]+)"\s*,\s*GLFW\.GLFW_KEY_([A-Z0-9]+)')
        for source_root in roots:
            for source in source_root.rglob("*.java"):
                text = source.read_text(encoding="utf-8")
                for key, letter in pattern.findall(text):
                    found[key].add(letter)
        if any(len(letters) != 1 for letters in found.values()):
            raise ValueError("Forge and Fabric key mappings disagree")
        return {key: next(iter(letters)) for key, letters in found.items()}

    def load_recipes(self) -> list[dict]:
        rows = []
        for slug, recipe in self.recipes.items():
            result = recipe.get("result", {})
            if isinstance(result, dict):
                result_id = result.get("item", result.get("id", ""))
                count = result.get("count", 1)
            elif isinstance(result, str):
                result_id = result
                count = 1
            else:
                result_id = ""
                count = 1
            row = {
                "slug": slug,
                "source_id": f"bentenmod:{slug}",
                "data": recipe,
                "result_id": result_id,
                "result_count": count,
                "group": self.recipe_group(recipe.get("type", "")),
            }
            rows.append(row)
            if result_id:
                self.recipe_outputs[result_id].append(row)
        return rows

    @staticmethod
    def recipe_group(recipe_type: str) -> str:
        if recipe_type.startswith("bentenmod:omnitrix_crafter_"):
            return "Omnitrix Crafter"
        return {
            "minecraft:crafting_shaped": "Crafting table",
            "minecraft:crafting_shapeless": "Crafting table",
            "minecraft:smelting": "Smelting",
            "minecraft:blasting": "Blasting",
        }.get(recipe_type, readable_id(recipe_type))

    def load_item_rows(self) -> list[dict]:
        rows = []
        for kind, ids in (("item", self.item_ids), ("block", self.block_ids)):
            for slug in ids:
                rows.append({
                    "kind": kind,
                    "slug": slug,
                    "source_id": f"bentenmod:{slug}",
                    "name": self.name(f"bentenmod:{slug}", kind),
                })
        rows.sort(key=lambda row: (row["kind"], row["name"].casefold(), row["slug"]))
        return rows

    def load_worldgen(self) -> dict[str, dict]:
        dimensions = {}
        biome_dir = GENERATED_RESOURCES / "data" / "bentenmod" / "forge" / "biome_modifier"
        for modifier in biome_dir.glob("*.json"):
            data = read_json(modifier)
            biome = data.get("biomes", "")
            dimension = "Nether" if "nether" in biome else "Overworld" if "overworld" in biome else "world generation"
            feature_ids = data.get("features", [])
            if isinstance(feature_ids, str):
                feature_ids = [feature_ids]
            for feature in feature_ids:
                dimensions[feature.rsplit(":", 1)[-1]] = dimension

        rows = {}
        for slug, feature in self.placed.items():
            configured = self.configured.get(slug, {})
            config = configured.get("config", {})
            targets = []
            for target in config.get("targets", []):
                block = target.get("state", {}).get("Name")
                if block and block not in targets:
                    targets.append(block)
            placement = feature.get("placement", [])
            count = next((part.get("count") for part in placement if part.get("type") == "minecraft:count"), None)
            chance = next((part.get("chance") for part in placement if part.get("type") == "minecraft:rarity_filter"), None)
            height = next((part.get("height") for part in placement if part.get("type") == "minecraft:height_range"), None)
            dimension = dimensions.get(slug, "Null Void" if slug == "null_crystal_ore" else "world generation")
            rows[slug] = {
                "dimension": dimension,
                "count": count,
                "chance": chance,
                "height": height,
                "vein_size": config.get("size"),
                "targets": targets,
            }
            for target in targets:
                rows.setdefault(target, rows[slug])

        if "omnitrix_crash_site" in rows:
            rows["bentenmod:omnitrix_pod"] = {
                **rows["omnitrix_crash_site"],
                "special": "crash-site pod",
            }
        rows["bentenmod:null_void_stone"] = {"dimension": "Null Void", "special": "terrain"}
        rows["bentenmod:null_void_stone_bricks"] = {"dimension": "Null Void", "special": "fortress"}
        rows["bentenmod:null_crystal_ore"] = rows.get("null_crystal_ore", {"dimension": "Null Void"})
        return rows

    def load_loot(self):
        for entity_id, table in self.entity_loot.items():
            for item_id, minimum, maximum in self.loot_entries(table):
                self.loot_sources[item_id].append({
                    "kind": "entity",
                    "name": ENTITY_LABELS.get(entity_id, self.lang.get(f"entity.bentenmod.{entity_id}", readable_id(entity_id))),
                    "range": (minimum, maximum),
                })
        for block_id, table in self.block_loot.items():
            for item_id, minimum, maximum in self.loot_entries(table):
                self.loot_sources[item_id].append({
                    "kind": "block",
                    "name": self.name(f"bentenmod:{block_id}", "block"),
                    "range": (minimum, maximum),
                })

    @staticmethod
    def loot_entries(value):
        results = []
        if isinstance(value, dict):
            if value.get("type") == "minecraft:item" and value.get("name"):
                minimum = maximum = 1
                for function in value.get("functions", []):
                    if function.get("function") == "minecraft:set_count":
                        count = function.get("count", 1)
                        if isinstance(count, dict):
                            minimum = count.get("min", 1)
                            maximum = count.get("max", minimum)
                        else:
                            minimum = maximum = count
                results.append((value["name"], minimum, maximum))
            for child in value.values():
                results.extend(WikiBuilder.loot_entries(child))
        elif isinstance(value, list):
            for child in value:
                results.extend(WikiBuilder.loot_entries(child))
        return results

    def load_bosses(self) -> list[dict]:
        source_root = COMMON / "main" / "java" / "io" / "github" / "realyusufismail" / "bentenmod"
        rows = []
        for slug, relative in BOSS_SOURCE.items():
            source = (source_root / relative).read_text(encoding="utf-8")
            health = self.java_attribute(source, "MAX_HEALTH")
            damage = self.java_attribute(source, "ATTACK_DAMAGE")
            loot = self.entity_loot.get(slug, {})
            drops = self.loot_entries(loot)
            rows.append({
                "slug": slug,
                "source_id": f"bentenmod:{slug}",
                "name": ENTITY_LABELS[slug],
                "health": health,
                "damage": damage,
                "attacks": BOSS_ATTACKS[slug],
                "drops": drops,
            })
        return rows

    @staticmethod
    def java_attribute(source: str, attribute: str):
        match = re.search(rf"Attributes\.{attribute}\s*,\s*([0-9][0-9_]*(?:\.[0-9]+)?)", source)
        if not match:
            return None
        return float(match.group(1).replace("_", ""))

    @staticmethod
    def ticks(value: int) -> str:
        if value % 20 == 0:
            seconds = value // 20
            if seconds >= 60 and seconds % 60 == 0:
                minutes = seconds // 60
                return f"{value:,} ticks ({minutes} min)"
            return f"{value:,} ticks ({seconds} sec)"
        return f"{value:,} ticks ({value / 20:g} sec)"

    @staticmethod
    def roman(value: int) -> str:
        values = [(10, "X"), (9, "IX"), (5, "V"), (4, "IV"), (1, "I")]
        result = ""
        for amount, numeral in values:
            while value >= amount:
                result += numeral
                value -= amount
        return result

    def ability_text(self, ability: dict) -> str:
        kind = ability.get("type", "").rsplit(":", 1)[-1]
        if kind == "effect":
            effect = readable_id(ability.get("effect", "effect"))
            amplifier = int(ability.get("amplifier", 0))
            return f"{effect} {self.roman(amplifier + 1)}"
        if kind == "flight":
            return f"Flight (speed {ability.get('speed', 0.05)})"
        if kind == "no_fall_damage":
            return "No fall damage"
        if kind == "attribute":
            attribute = ability.get("attribute", "attribute").rsplit(":", 1)[-1]
            attribute = attribute.removeprefix("generic.").replace("_", " ").lower()
            operation = ability.get("operation", "addition")
            amount = float(ability.get("amount", 0))
            if operation in ("multiply_base", "multiply_total"):
                percent = f"{amount * 100:g}"
                return f"{'+' if amount > 0 else ''}{percent}% {attribute}"
            return f"{'+' if amount > 0 else ''}{amount:g} {attribute}"
        return readable_id(kind)

    def ability_list(self, abilities: list[dict]) -> str:
        if not abilities:
            return "<li>No passive abilities are listed in this definition.</li>"
        return "".join(f"<li>{escaped(self.ability_text(ability))}</li>" for ability in abilities)

    def dna_text(self, alien: dict) -> str:
        dna = alien.get("dna_sources", {})
        sources = []
        for kind in ("entities", "blocks"):
            for source in dna.get(kind, []):
                sources.append(self.name(source))
        return ", ".join(escaped(source) for source in sources) if sources else "Starter form; no DNA scan needed"

    def docs_height(self, slug: str) -> str | None:
        alias = slug.removesuffix("_ore").replace("_", " ").casefold()
        for line in self.progression.splitlines():
            if not line.lstrip().startswith("|"):
                continue
            cells = [cell.strip() for cell in line.strip().strip("|").split("|")]
            if len(cells) < 4 or not cells[0] or set(cells[0]) <= {"-", ":"}:
                continue
            if alias in cells[0].casefold() and "y " in cells[3].casefold():
                return cells[3]
        return None

    def height_text(self, slug: str, data: dict) -> str:
        documented = self.docs_height(slug)
        if documented:
            return documented
        height = data.get("height")
        if not height:
            return "Not specified by the placed-feature file"

        def bound(value: dict) -> str:
            if "absolute" in value:
                return str(value["absolute"])
            if "above_bottom" in value:
                return f"world bottom + {value['above_bottom']}"
            if "below_top" in value:
                return f"world top - {value['below_top']}"
            return "?"

        return f"y {bound(height.get('min_inclusive', {}))} to {bound(height.get('max_inclusive', {}))} ({readable_id(height.get('type', 'height range'))})"

    def chance_text(self, data: dict) -> str:
        if data.get("chance"):
            return f"1 in {data['chance']} chunks"
        if data.get("count"):
            return f"{data['count']} placements per chunk"
        return "Placement count not specified"

    def page(self, title: str, description: str, current: str, content: str, depth: int = 0) -> str:
        prefix = "../" * depth

        def link(path: str, label: str, key: str) -> str:
            current_attribute = ' aria-current="page"' if current == key else ""
            return f'<a href="{prefix}{escaped(path)}"{current_attribute}>{escaped(label)}</a>'

        primary = "".join(link(*item) for item in NAV)
        reference_active = any(current == key for _, _, key in NAV_REFERENCE)
        reference_links = "".join(link(*item) for item in NAV_REFERENCE)
        reference_state = ' data-active="true"' if reference_active else ""
        version = self.release_title.rsplit("-", 1)[-1]
        footer_links = "".join(f'<a href="{prefix}{escaped(path)}">{escaped(label)}</a>' for path, label in FOOTER_LINKS)
        viewer_script = f'\n  <script defer src="{prefix}viewer.js"></script>' if "data-alien-viewer" in content else ""
        return f"""<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <meta name="description" content="{escaped(description)}">
  <title>{escaped(title)} | Ben 10 Mod Wiki</title>
  <link rel="icon" href="{prefix}hourglass.svg" type="image/svg+xml">
  <link rel="stylesheet" href="{prefix}style.css">
  <script>document.documentElement.classList.add("js")</script>
  <script defer src="{prefix}site.js"></script>{viewer_script}
</head>
<body>
  <a class="skip-link" href="#main">Skip to content</a>
  <header class="site-header">
    <div class="header-top">
      <a class="brand" href="{prefix}index.html" aria-label="Ben 10 Mod Wiki home">
        <img src="{prefix}hourglass.svg" alt="">
        <span>Ben 10 Mod Wiki</span>
      </a>
      <button class="nav-toggle" type="button" aria-expanded="false" aria-controls="site-nav">Menu</button>
      <nav class="site-nav" id="site-nav" aria-label="Wiki sections">
        {primary}
        <details class="nav-more"{reference_state}>
          <summary>Reference</summary>
          <div class="nav-more-panel">{reference_links}</div>
        </details>
      </nav>
    </div>
  </header>
  <main id="main" class="page-wrap">{content}</main>
  <footer class="site-footer">
    <div class="footer-about">
      <a class="brand footer-brand" href="{prefix}index.html" aria-label="Ben 10 Mod Wiki home"><img src="{prefix}hourglass.svg" alt=""><span>Ben 10 Mod Wiki</span></a>
      <p class="footer-version">{escaped(version)} for Minecraft 1.20.1</p>
      <p class="footer-note">Fan-made guide to a fan-made mod. Not affiliated with Cartoon Network.</p>
    </div>
    <nav class="footer-links" aria-label="Quick links">
      {footer_links}
      <a href="{CURSEFORGE_URL}" rel="noopener">CurseForge</a>
      <a href="{GITHUB_URL}" rel="noopener">GitHub</a>
    </nav>
  </footer>
</body>
</html>
"""

    def page_heading(self, eyebrow: str, title: str, intro: str) -> str:
        return f"""<header class="page-heading">
  <span class="eyebrow">{escaped(eyebrow)}</span>
  <h1>{escaped(title)}</h1>
  <p>{escaped(intro)}</p>
</header>"""

    def section_heading(self, title: str, identifier: str | None = None, kicker: str | None = None) -> str:
        id_attribute = f' id="{escaped(identifier)}"' if identifier else ""
        kicker_html = f'<span class="kicker">{escaped(kicker)}</span>' if kicker else ""
        return f'<div class="section-head">{kicker_html}<h2 class="section-heading"{id_attribute}>{escaped(title)}</h2></div>'

    def image_panel(self, filename: str, alt: str, caption: str = "", size_class: str = "") -> str:
        caption_html = f'<p class="image-caption">{escaped(caption)}</p>' if caption else ""
        classes = " ".join(part for part in ("image-panel", "casing", size_class) if part)
        return f'<figure class="{classes}"><img src="assets/images/{escaped(filename)}" alt="{escaped(alt)}">{caption_html}</figure>'

    def icon_file(self, resource: str, kind: str | None = None) -> str | None:
        namespace, slug = resource_parts(resource)
        if namespace != "bentenmod":
            return None
        if kind is None:
            kind = "block" if slug in self.block_ids else "item"
        source = self.texture_path(slug, kind)
        if not source:
            return None
        target = OUTPUT / "assets" / "icons" / f"{namespace}_{slug}.png"
        target.parent.mkdir(parents=True, exist_ok=True)
        if target.exists():
            return target.relative_to(OUTPUT).as_posix()
        with Image.open(source) as original:
            image = original.convert("RGBA")
        size = 64
        ratio = min(size / image.width, size / image.height)
        dimensions = (max(1, round(image.width * ratio)), max(1, round(image.height * ratio)))
        image = image.resize(dimensions, Image.Resampling.NEAREST)
        canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        canvas.alpha_composite(image, ((size - dimensions[0]) // 2, (size - dimensions[1]) // 2))
        canvas.save(target, format="PNG", optimize=True)
        return target.relative_to(OUTPUT).as_posix()

    def texture_path(self, slug: str, kind: str) -> Path | None:
        texture_root = MAIN_RESOURCES / "assets" / "bentenmod" / "textures"
        folder = "block" if kind == "block" else "item"
        exact = texture_root / folder / f"{slug}.png"
        if exact.exists():
            return exact

        texture_from_model = self.model_texture(slug, kind)
        if texture_from_model and texture_from_model.exists():
            return texture_from_model

        if kind == "block":
            for suffix in ("_front", "_top", "_side", "_base"):
                candidate = texture_root / "block" / f"{slug}{suffix}.png"
                if candidate.exists():
                    return candidate
        else:
            if slug == "omnitrix_watch":
                device = texture_root / "item" / "omnitrix_device.png"
                if device.exists():
                    return device
            placeholder = texture_root / "item" / "placeholder.png"
            if slug.endswith("_spawn_egg") and placeholder.exists():
                return placeholder
        return None

    def model_texture(self, slug: str, kind: str) -> Path | None:
        asset_roots = [MAIN_RESOURCES / "assets" / "bentenmod", GENERATED_RESOURCES / "assets" / "bentenmod"]
        model_kind = "block" if kind == "block" else "item"
        candidate_names = [slug]
        if slug == "omnitrix_watch":
            candidate_names.append("omnitrix_device")
        for candidate in candidate_names:
            for asset_root in asset_roots:
                model_file = asset_root / "models" / model_kind / f"{candidate}.json"
                if not model_file.exists():
                    continue
                model = read_json(model_file)
                textures = model.get("textures", {})
                preferred = ("layer0", "all", "front", "side", "top", "particle", "base")
                for name in preferred:
                    value = textures.get(name)
                    if not value:
                        continue
                    texture = self.texture_from_ref(value, asset_roots)
                    if texture:
                        return texture
        if kind == "block":
            texture_root = MAIN_RESOURCES / "assets" / "bentenmod" / "textures" / "block"
            for asset_root in asset_roots:
                state_file = asset_root / "blockstates" / f"{slug}.json"
                if not state_file.exists():
                    continue
                blockstate = read_json(state_file)
                models = []
                if "variants" in blockstate:
                    models.extend(value.get("model") for value in blockstate["variants"].values() if value.get("model"))
                for multipart in blockstate.get("multipart", []):
                    apply = multipart.get("apply", {})
                    if isinstance(apply, list):
                        models.extend(value.get("model") for value in apply if value.get("model"))
                    elif apply.get("model"):
                        models.append(apply["model"])
                for model_ref in models:
                    model_file = self.model_file(model_ref, asset_roots)
                    if model_file is None:
                        continue
                    textures = read_json(model_file).get("textures", {})
                    for name in ("all", "front", "side", "top", "particle", "base"):
                        value = textures.get(name)
                        if value:
                            texture = self.texture_from_ref(value, asset_roots)
                            if texture:
                                return texture
            if texture_root.exists():
                for candidate in sorted(texture_root.glob(f"{slug}_*.png")):
                    return candidate
        return None

    @staticmethod
    def model_file(model_ref: str, asset_roots: list[Path]) -> Path | None:
        namespace, model_path = resource_parts(model_ref)
        if "/" not in model_path:
            model_path = f"models/block/{model_path}"
        else:
            model_path = f"models/{model_path}"
        for root in asset_roots:
            if root.name == namespace:
                path = root / f"{model_path}.json"
                if path.exists():
                    return path
            path = root.parent / namespace / f"{model_path}.json"
            if path.exists():
                return path
        return None

    @staticmethod
    def texture_from_ref(texture_ref: str, asset_roots: list[Path]) -> Path | None:
        if texture_ref.startswith("#"):
            return None
        namespace, texture_path = resource_parts(texture_ref)
        if not texture_path.startswith("textures/"):
            texture_path = f"textures/{texture_path}"
        if not texture_path.endswith(".png"):
            texture_path += ".png"
        for root in asset_roots:
            if root.name == namespace:
                path = root / texture_path
                if path.exists():
                    return path
            path = root.parent / namespace / texture_path
            if path.exists():
                return path
        return None

    def icon_markup(self, resource: str, kind: str, prefix: str, alt: str = "") -> str:
        source = self.icon_file(resource, kind)
        if source:
            return f'<img class="item-icon" src="{prefix}{escaped(source)}" alt="{escaped(alt)}">'
        return f'<span class="missing-icon" aria-label="No source texture found"><img src="{prefix}hourglass.svg" alt=""></span>'

    def recipe_source(self, recipe: dict) -> str:
        return recipe["group"]

    def get_sources(self, row: dict) -> str:
        resource = row["source_id"]
        prefix = ""
        sources = []
        if resource == "bentenmod:omnitrix_watch":
            sources.append("Crash-site pod; the Crafter chain also has a recipe.")
        if resource == "bentenmod:omnitrix_pod":
            sources.append("Break the pod at an Omnitrix crash site.")
        if resource == "bentenmod:null_void_stone":
            sources.append("Null Void terrain.")
        if resource == "bentenmod:null_void_stone_bricks" and self.worldgen.get(resource, {}).get("special") == "fortress":
            sources.append("Null Void fortress blocks.")

        for recipe in self.recipe_outputs.get(resource, []):
            label = self.recipe_source(recipe)
            if label == "Crafting table":
                sources.append(f'<a href="recipes.html#recipe-{escaped(recipe["slug"])}">Crafting recipe</a>')
            else:
                sources.append(f'<a href="recipes.html#recipe-{escaped(recipe["slug"])}">{escaped(label)} recipe</a>')

        for source in self.loot_sources.get(resource, []):
            quantity = self.quantity_text(source["range"])
            sources.append(f'{escaped(quantity)} from {escaped(source["name"])}')

        world = self.worldgen.get(resource)
        if world and world.get("dimension"):
            location = world["dimension"]
            detail = world.get("special")
            if resource.endswith("_ore") or resource.split(":", 1)[-1].startswith("deepslate_"):
                sources.append(f"Worldgen: {escaped(location)}")
            elif detail == "crash-site pod" and not any("crash site" in item.lower() for item in sources):
                sources.append(f"Worldgen: {escaped(location)} crash site")

        if not sources:
            return "No recipe, loot drop or placed-feature source is listed in the current data."
        return "<br>".join(sources)

    @staticmethod
    def quantity_text(bounds: tuple[int, int]) -> str:
        minimum, maximum = bounds
        if minimum == maximum == 1:
            return "Drop"
        if minimum == maximum:
            return f"{WikiBuilder.number_text(minimum)} drops"
        return f"{WikiBuilder.number_text(minimum)} to {WikiBuilder.number_text(maximum)} drops"

    @staticmethod
    def number_text(value) -> str:
        return str(int(value)) if isinstance(value, float) and value.is_integer() else str(value)

    def ingredient_details(self, ingredient) -> tuple[str, str | None]:
        if isinstance(ingredient, list):
            names = [self.ingredient_details(value)[0] for value in ingredient]
            return " or ".join(names), None
        if not isinstance(ingredient, dict):
            return readable_id(str(ingredient)), None
        if "item" in ingredient:
            resource = ingredient["item"]
            return self.name(resource), resource
        if "tag" in ingredient:
            tag_path = ingredient["tag"].split(":", 1)[-1]
            item_path = tag_path.rsplit("/", 1)[-1]
            if f"item.bentenmod.{item_path}" in self.lang:
                return self.name(f"bentenmod:{item_path}", "item"), f"bentenmod:{item_path}"
            tag = tag_path.replace("/", " / ").replace("_", " ")
            return f"Tag: {tag}", None
        return "Ingredient", None

    def slot(self, ingredient, prefix: str) -> str:
        if ingredient is None:
            return '<span class="recipe-slot empty" aria-hidden="true"></span>'
        name, resource = self.ingredient_details(ingredient)
        if not resource:
            return f'<span class="recipe-slot vanilla-slot" title="{escaped(name)}"><span class="recipe-slot-name">{escaped(name)}</span></span>'
        is_tag = isinstance(ingredient, dict) and "tag" in ingredient
        title = f"{name} (any item in this tag)" if is_tag else name
        kind = "block" if resource_parts(resource)[1] in self.block_ids else "item"
        icon = self.icon_file(resource, kind)
        image = f'<img src="{prefix}{escaped(icon)}" alt="">' if icon else ""
        return f'<span class="recipe-slot" title="{escaped(title)}">{image}<span class="recipe-slot-name">{escaped(name)}</span></span>'

    def recipe_grid(self, recipe: dict, prefix: str) -> str:
        data = recipe["data"]
        cells = [None] * 9
        if "pattern" in data:
            for y, row in enumerate(data["pattern"][:3]):
                for x, marker in enumerate(row[:3]):
                    if marker != " ":
                        cells[y * 3 + x] = data.get("key", {}).get(marker)
        elif "ingredients" in data:
            for index, ingredient in enumerate(data["ingredients"][:9]):
                cells[index] = ingredient
        elif "ingredient" in data:
            cells[4] = data["ingredient"]
        grid = "".join(self.slot(cell, prefix) for cell in cells)
        return f'<div class="recipe-slots" aria-label="Recipe ingredients">{grid}</div>'

    def recipe_card(self, recipe: dict, prefix: str) -> str:
        result = recipe["result_id"]
        result_name = self.name(result) if result else "Result not specified"
        result_kind = "block" if resource_parts(result)[1] in self.block_ids else "item"
        result_icon = self.icon_file(result, result_kind) if result else None
        result_image = f'<img src="{prefix}{escaped(result_icon)}" alt="">' if result_icon else '<span class="missing-icon"><img src="' + prefix + 'hourglass.svg" alt=""></span>'
        count = recipe["result_count"]
        result_count = f'<span class="count">× {escaped(count)}</span>' if count != 1 else ""
        category = recipe["data"].get("category", "")
        category = f'<span>{escaped(readable_id(category))}</span>' if category else ""
        return f"""<article id="recipe-{escaped(recipe['slug'])}" class="recipe-card" data-recipe-id="{escaped(recipe['source_id'])}">
  <h3>{escaped(result_name)}</h3>
  <div class="recipe-card-meta"><span>{escaped(recipe['group'])}</span>{category}<span>{escaped(recipe['slug'].replace('_', ' '))}</span></div>
  <div class="recipe-flow">{self.recipe_grid(recipe, prefix)}<span class="recipe-arrow" aria-hidden="true">›</span>
    <div class="recipe-result">{result_image}<strong>{escaped(result_name)}</strong>{result_count}</div>
  </div>
</article>"""

    def render_home(self) -> str:
        total = number_word(len(self.aliens))
        cards = [
            ("getting-started.html", "Getting started", "Find or build the watch, bind it, and open the dial."),
            ("omnitrix.html", "The Omnitrix", "Transformation time, recharge, Master Control and creative mode."),
            ("aliens.html", f"{total.capitalize()} aliens", "Forms, passive abilities, powers and DNA sources, with 3D previews."),
            ("rustbucket.html", "The Rustbucket", "Grandpa Max's RV: how to get it, drive it, arm it and repair it."),
            ("items.html", "Items & blocks", "The item and block registry with source recipes and drops."),
            ("recipes.html", "Recipes", "Every Crafter, crafting-table, smelting and blasting recipe."),
            ("ores-and-armour.html", "Ores & armour", "Ore placement data and the armour set bonuses."),
            ("bosses.html", "Bosses", "Find Kraab, summon Vilgax and follow the trail to Zs'Skayr."),
            ("null-void.html", "The Null Void", "Enter through the Projector and explore the floating islands."),
            ("roadmap.html", "Roadmap", "Future releases from the project plan, marked as planned."),
        ]
        index_html = "".join(
            f'<li><a href="{escaped(path)}"><strong>{escaped(title)}</strong><span>{escaped(description)}</span></a></li>'
            for path, title, description in cards
        )
        version = self.release_title.rsplit("-", 1)[-1]
        art = self.alien_viewer("fourarms", "Four Arms", prefix="", extra_class="hero-viewer", link="aliens/fourarms.html", primary="idle,walk,haymaker,clap")
        content = f"""<section class="hero" aria-labelledby="home-title">
  <div class="hero-copy">
    <span class="eyebrow">Player field guide</span>
    <h1 id="home-title">The Omnitrix is in your hands.</h1>
    <p class="hero-lede">Find the crashed watch, unlock {total} aliens by scanning their DNA, and follow the trail from a Kraab hunter to the Null Void.</p>
    <div class="hero-actions">
      <a class="button-link" href="{CURSEFORGE_URL}" rel="noopener">Download {escaped(version)} on CurseForge</a>
      <a class="button-link secondary" href="getting-started.html">Start playing</a>
    </div>
    <dl class="hero-facts">
      <div><dt>Release</dt><dd>{escaped(version)}</dd></div>
      <div><dt>Minecraft</dt><dd>1.20.1</dd></div>
      <div><dt>Loaders</dt><dd>Forge, NeoForge, Fabric</dd></div>
      <div><dt>Needs</dt><dd>GeckoLib; Fabric API on Fabric</dd></div>
    </dl>
  </div>
  {art}
</section>

<section class="content-section start-section" aria-labelledby="start-title">
  {self.section_heading('Your first five minutes', 'start-title', '01 / Quickstart')}
  <ol class="start-list">
    <li><span class="step-number" aria-hidden="true">01</span><h3>Find or craft the watch</h3><p>Look for a crash-site pod, or make the Omnitrix Core and watch in the Crafter.</p><a class="step-link" href="getting-started.html">How to get it <span aria-hidden="true">&rarr;</span></a></li>
    <li><span class="step-number" aria-hidden="true">02</span><h3>Bind it to your wrist</h3><p>Right-click the watch once. It stays equipped to your player.</p><a class="step-link" href="omnitrix.html">How the watch works <span aria-hidden="true">&rarr;</span></a></li>
    <li><span class="step-number" aria-hidden="true">03</span><h3>Choose a form</h3><p>Press <kbd>G</kbd>, or right-click the air with empty hands, to open the dial.</p><a class="step-link" href="aliens.html">Browse all {total} aliens <span aria-hidden="true">&rarr;</span></a></li>
  </ol>
</section>

<section class="content-section" aria-labelledby="sections-title">
  {self.section_heading('The field guide', 'sections-title', '02 / Index')}
  <ul class="guide-index">{index_html}</ul>
</section>

<section class="content-section get-section" aria-labelledby="get-title">
  <div class="get-panel">
    <div class="get-copy">
      {self.section_heading('Get the mod', 'get-title', '03 / Download')}
      <p>{escaped(self.release_intro)}</p>
      <ul class="tag-list" aria-label="Supported setups">
        <li>Minecraft 1.20.1</li><li>Forge</li><li>NeoForge</li><li>Fabric</li><li>Needs GeckoLib</li><li>Fabric API on Fabric</li>
      </ul>
    </div>
    <div class="get-actions">
      <a class="button-link" href="{CURSEFORGE_URL}" rel="noopener">Download on CurseForge</a>
      <a class="button-link secondary" href="{RELEASES_URL}" rel="noopener">GitHub releases</a>
    </div>
  </div>
</section>"""
        return self.page("Home", "A player guide to the Ben 10 Mod for Minecraft 1.20.1.", "home", content)

    def render_getting_started(self) -> str:
        guide = self.guide_text("getting_started", "lead", "fact.how", "fact.tip")
        finding = " ".join([
            self.guide_text("finding_the_omnitrix", "lead", "fact.how"),
            self.guide_text("crafting_the_omnitrix", "lead", "fact.step1", "fact.step2", "fact.step3"),
        ])
        controls = " ".join([
            self.guide_text("using_the_dial", "lead", "fact.keys", "fact.how", "fact.tip", keys=("omnitrix",)),
            self.guide_text("your_powers", "lead", "fact.keys", keys=("use_alien_power", "use_alien_secondary_power")),
            self.guide_text("your_powers", "fact.how", keys=("revert_to_human",)),
        ])
        crash = self.worldgen.get("omnitrix_crash_site", {})
        chance = crash.get("chance")
        crash_rate = f"The current placed-feature data attempts a crash site once per {chance} chunks." if chance else "The crash site is a rare world-generation feature."
        key_rows = []
        controls_to_show = [
            ("key.bentenmod.omnitrix", "Open the dial"),
            ("key.bentenmod.use_alien_power", "Use the selected alien power"),
            ("key.bentenmod.use_alien_secondary_power", "Use the alien's second power"),
            ("key.bentenmod.revert_to_human", "Revert to human"),
            ("key.bentenmod.toggle_alien_panel", "Cycle the alien panel: expanded, collapsed, hidden"),
        ]
        for key, action in controls_to_show:
            letter = self.key_letters.get(key, "")
            label = self.lang.get(key, action)
            key_rows.append(f'<tr><th scope="row"><kbd>{escaped(letter)}</kbd></th><td>{escaped(label)}</td><td>{escaped(action)}</td></tr>')
        key_rows.append('<tr><th scope="row">Empty hands</th><td>Right-click the air</td><td>Open the dial</td></tr>')
        field_guide = self.lang.get("item.bentenmod.omnitrix_guide", "Omnitrix Field Guide")
        guide_recipe = next((row for row in self.recipe_rows if row["slug"] == "omnitrix_guide"), None)
        guide_recipe_link = f'<a href="recipes.html#recipe-{escaped(guide_recipe["slug"])}">book and lime dye recipe</a>' if guide_recipe else "book and lime dye recipe"
        content = self.page_heading("First steps", "Getting started", "Find the watch, bind it, and learn the dial controls.")
        content += f"""<div class="article-layout">
  <article class="article-copy">
    <p>{escaped(guide)}</p>
    <section class="content-section" id="find-the-watch"><h2 class="section-heading">Find the watch</h2>
      <div class="casing casing-pad-medium"><p>{escaped(finding)}</p><p>{escaped(crash_rate)}</p></div>
      <p>Crash sites are placed in forests, plains and sunflower plains, taigas, and savannas. Break the Omnitrix Pod to collect the watch.</p>
      <p>The reliable route is the Omnitrix Crafter chain: Legendary Casing and Black Diamond Lens make an Omnitrix Core, then leather and iron nuggets finish the watch.</p>
      <p><a href="recipes.html#recipe-legendary_casing">Legendary Casing recipe</a> · <a href="recipes.html#recipe-black_diamond_lens">Black Diamond Lens recipe</a> · <a href="recipes.html#recipe-omnitrix_core">Omnitrix Core recipe</a> · <a href="recipes.html#recipe-omnitrix_watch">Omnitrix recipe</a></p>
    </section>
    <section class="content-section" id="equip"><h2 class="section-heading">Equip and open the dial</h2>
      <p>{escaped(controls)}</p>
      <div class="table-scroll"><table class="key-table"><thead><tr><th>Key</th><th>Key name</th><th>Action</th></tr></thead><tbody>{''.join(key_rows)}</tbody></table></div>
      <p>Use the mouse wheel or left and right arrow keys to turn the dial. Click the form or press Enter to transform. While transformed, V uses the active power and H returns you to human form.</p>
    </section>
    <section class="content-section" id="field-guide"><h2 class="section-heading">The Field Guide</h2>
      <p>{escaped(field_guide)} is given when you first join. You can also craft it with a book and lime dye using the {guide_recipe_link}.</p>
      <p>The book has a tab each for the basics, every alien, items and crafting, enemies, bosses and places, and the Plumbers and the Rustbucket.</p>
    </section>
  </article>
  <aside class="side-panel casing"><h2>At a glance</h2><ul><li>First three forms: Heatblast, Four Arms and XLR8.</li><li>G opens the dial.</li><li>Scan listed creatures or blocks to unlock the other forms.</li><li>The Field Guide arrives on first join.</li></ul></aside>
</div>"""
        return self.page("Getting started", "Find and equip the Omnitrix, use the dial, and open the Field Guide.", "getting-started", content)

    def render_omnitrix(self) -> str:
        durations = [alien.get("duration_ticks", 6000) for alien in self.aliens.values()]
        same_duration = len(set(durations)) == 1
        duration = self.ticks(durations[0]) if durations else "Not specified"
        timeout_text = f"All {len(durations)} alien definitions set the same transformation duration: {duration}." if same_duration else f"Transformation duration comes from each alien definition. Current values range from {self.ticks(min(durations))} to {self.ticks(max(durations))}."
        recharge_explicit = [alien["recharge_ticks"] for alien in self.aliens.values() if "recharge_ticks" in alien]
        recharge_value = recharge_explicit[0] if recharge_explicit else self.default_recharge
        recharge_text = self.ticks(recharge_value)
        timer_copy = self.guide_text("time_and_recharge", "lead", "fact.how", "fact.tip")
        master_copy = self.guide_text("master_control", "lead", "fact.where", "fact.how", "fact.tip")
        creative_copy = next((line.strip()[2:] for line in self.changelog.splitlines() if line.strip().startswith("- In creative mode,")), "Creative mode puts every alien on the dial.")
        death_copy = "Death changes the player back to human form; the current code applies that revert during respawn."
        content = self.page_heading("Watch systems", "The Omnitrix", "The dial selects a form, the HUD tracks its timer, and the Field Guide explains the limits.")
        content += f"""<div class="article-layout">
  <article class="article-copy">
    <section><h2 class="section-heading">Dial and transformation</h2>
      <p>With the Omnitrix equipped, press G, or right-click the air with empty hands while human. Turn the dial and select an unlocked alien. It shows ten aliens at a time, the original ten first; Up, Down or the tabs change section. Press H to revert to human, or V to activate the selected form's power. Every alien also has a second power on B. A panel in the top-right corner lists your alien's passives, powers and keys; it expands for a few seconds after you transform, then collapses, and J cycles it.</p>
      <p>{escaped(timeout_text)} The countdown appears near the hotbar. The Field Guide says it warns with beeps during the final ten seconds.</p>
    </section>
    <section class="content-section"><h2 class="section-heading">Timeout and recharge</h2>
      <p>{escaped(timer_copy)}</p>
      <div class="stat-list"><div><dt>Transformation</dt><dd>{escaped(duration)}</dd></div><div><dt>Recharge after timeout</dt><dd>{escaped(recharge_text)}</dd></div></div>
      <p>Reverting before the timer expires avoids the timeout recharge. Each alien can override the default recharge in its data file.</p>
    </section>
    <section class="content-section"><h2 class="section-heading">Master Control</h2>
      <p>{escaped(master_copy)}</p>
    </section>
    <section class="content-section"><h2 class="section-heading">Creative mode and death</h2>
      <p>{escaped(creative_copy)}</p>
      <p>{escaped(death_copy)}</p>
    </section>
  </article>
  <aside class="side-panel casing"><h2>What the watch tracks</h2><ul><li>Current alien and its hitbox.</li><li>Remaining transformation time.</li><li>Recharge after timeout.</li><li>Unlocked forms stored for your player.</li></ul></aside>
</div>"""
        return self.page("The Omnitrix", "Transformation, the dial, timer, recharge, Master Control, creative mode and death behavior.", "omnitrix", content)

    def alien_render_path(self, slug: str) -> str | None:
        """The still shown on cards: the animation poster when it exists, else the studio render."""
        for name in (f"anim/{slug}_poster.png", f"{slug}.png"):
            source = ROOT / "tools" / "alien-gen" / "out" / name
            if source.exists():
                target = OUTPUT / "assets" / "aliens" / f"{slug}.png"
                target.parent.mkdir(parents=True, exist_ok=True)
                shutil.copy2(source, target)
                return target.relative_to(OUTPUT).as_posix()
        return None

    def alien_clips(self, slug: str) -> list[dict]:
        """Clips from tools/alien-gen/animate.py, copied into the output. Empty when it hasn't been run."""
        anim = ROOT / "tools" / "alien-gen" / "out" / "anim"
        manifest = anim / "manifest.json"
        if not manifest.exists():
            return []
        entry = json.loads(manifest.read_text(encoding="utf-8")).get(slug)
        if not entry:
            return []
        target = OUTPUT / "assets" / "aliens"
        target.mkdir(parents=True, exist_ok=True)
        shutil.copy2(anim / entry["poster"], target / entry["poster"])
        clips = []
        for clip in entry["clips"]:
            still = f"{slug}_{clip['key']}_still.png"
            for name in (clip["file"], still):
                shutil.copy2(anim / name, target / name)
            clips.append({**clip, "still": still})
        return clips

    @staticmethod
    def clip_alt(name: str, clip: dict) -> str:
        verbs = {"turntable": "turning on a turntable", "idle": "in its idle animation", "walk": "in its walk cycle"}
        return f"{name} {verbs.get(clip['key'], 'playing its ' + clip['label'].lower() + ' animation')}"

    def alien_model_assets(self, slug: str) -> dict[str, str] | None:
        """Copy the mod's real geo, texture, glow mask and animation JSON into assets/models for the 3D viewer."""
        res = MAIN_RESOURCES / "assets" / "bentenmod"
        sources = {
            "geo": res / "geo" / "alien" / f"{slug}.geo.json",
            "anim": res / "animations" / f"{slug}.animation.json",
            "texture": res / "textures" / "entity" / "alien" / f"{slug}.png",
            "glow": res / "textures" / "entity" / "alien" / f"{slug}_glowmask.png",
        }
        if not all(sources[key].exists() for key in ("geo", "anim", "texture")):
            return None
        target = OUTPUT / "assets" / "models"
        target.mkdir(parents=True, exist_ok=True)
        names = {"geo": f"{slug}.geo.json", "anim": f"{slug}.animation.json", "texture": f"{slug}.png", "glow": f"{slug}_glow.png"}
        out = {}
        for key, source in sources.items():
            if source.exists():
                shutil.copy2(source, target / names[key])
                out[key] = f"assets/models/{names[key]}"
        return out

    def alien_viewer(self, slug: str, name: str, prefix: str = "../", extra_class: str = "", link: str | None = None, primary: str = "") -> str:
        """The alien figure: a three.js viewer (viewer.js) over the real model assets, with the pre-rendered WebP clips
        underneath as the fallback for no WebGL, no JavaScript or a load error.

        prefix is the path from the page back to the site root ("" on the home page, "../" on alien pages).
        """
        clips = self.alien_clips(slug)
        render = self.alien_render_path(slug)
        models = self.alien_model_assets(slug)
        assets = f"{prefix}assets/aliens/"
        if clips:
            first = clips[0]
            tabs = []
            for clip in clips:
                current = ' aria-current="true"' if clip is first else ""
                tabs.append(
                    f'<a class="clip-tab" href="{assets}{escaped(clip["file"])}" data-src="{assets}{escaped(clip["file"])}" '
                    f'data-still="{assets}{escaped(clip["still"])}" data-alt="{escaped(self.clip_alt(name, clip))}"{current}>{escaped(clip["label"])}</a>'
                )
            media = f"""<picture>
      <source media="(prefers-reduced-motion: reduce)" srcset="{assets}{escaped(slug)}_poster.png">
      <img class="clip-image" src="{assets}{escaped(first['file'])}" width="360" height="360" loading="lazy" decoding="async" alt="{escaped(self.clip_alt(name, first))}">
    </picture>"""
            tab_strip = f'<div class="clip-tabs" role="group" aria-label="Animation for {escaped(name)}">{"".join(tabs)}</div>'
        elif render:
            media = f'<img class="clip-image" src="{prefix}{escaped(render)}" width="360" height="360" alt="{escaped(name)} render">'
            tab_strip = '<div class="clip-tabs" hidden></div>'
        else:
            media = f'<span class="missing-icon"><img src="{prefix}hourglass.svg" alt=""></span>'
            tab_strip = ""
        attributes = ""
        classes = f"clip-viewer {extra_class}".strip()
        caption = '<figcaption class="image-caption">Pre-rendered from the same keyframes the mod plays in game.</figcaption>'
        if models:
            classes += " has-3d"
            parts = [f'data-alien="{escaped(slug)}"', f'data-name="{escaped(name)}"']
            for key in ("geo", "anim", "texture", "glow"):
                if key in models:
                    parts.append(f'data-{key}="{prefix}{escaped(models[key])}"')
            if primary:
                parts.append(f'data-primary="{escaped(primary)}"')
            attributes = " data-alien-viewer " + " ".join(parts)
            caption = ('<figcaption class="image-caption"><span class="caption-3d">Drag to rotate &middot; scroll to zoom &middot; double-click to reset</span>'
                       '<span class="caption-flat">Pre-rendered from the same keyframes the mod plays in game.</span></figcaption>')
        head = ""
        if link:
            head = f'<div class="viewer-head"><strong>{escaped(name)}</strong><a href="{escaped(link)}">View alien <span aria-hidden="true">&rarr;</span></a></div>'
        return f"""<figure class="{classes}" data-clip-viewer{attributes}>
  {head}
  <div class="clip-stage">
    {media}
  </div>
  {tab_strip}
  {caption}
</figure>"""

    def alien_card(self, slug: str, data: dict) -> str:
        name = self.lang.get(f"alien.bentenmod.{slug}", readable_id(slug))
        render = self.alien_render_path(slug)
        image = (f'<img class="alien-render" src="{escaped(render)}" width="360" height="360" loading="lazy" decoding="async" alt="{escaped(name)}, 3D render">'
                 if render else '<span class="missing-icon" aria-label="No alien render found"><img src="hourglass.svg" alt=""></span>')
        starter = data.get("unlocked_by_default", False)
        status = '<span class="status-tag">Starter form</span>' if starter else '<span class="status-tag locked">Scan DNA</span>'
        dna = self.dna_text(data)
        return (f'<article class="alien-card" data-alien-id="bentenmod:{escaped(slug)}"><a href="aliens/{escaped(slug)}.html">{image}'
                f'<div class="alien-card-body"><h3>{escaped(name)}</h3><p>{"Ready at the start" if starter else "DNA: " + dna}</p>{status}</div></a></article>')

    def render_aliens(self) -> str:
        cards = "".join(self.alien_card(slug, data) for slug, data in sorted(self.aliens.items(), key=lambda item: self.lang.get(f"alien.bentenmod.{item[0]}", item[0]).casefold()))
        total = len(self.aliens)
        starters = sum(1 for data in self.aliens.values() if data.get("unlocked_by_default", False))
        count = number_word(total).capitalize()
        intro = (f"{number_word(starters).capitalize()} forms are ready at the start. Scan the listed DNA sources to unlock the other "
                 f"{number_word(total - starters)}. Open an alien to watch it turn, idle, walk and use its special move.")
        content = self.page_heading("Alien index", f"{count} forms. Two powers each.", intro)
        content += f'<section class="content-section"><div class="alien-grid">{cards}</div></section>'
        content += self.image_panel("aliens.png", f"All {number_word(total)} Ben 10 Mod aliens arranged in a grid", f"The current release includes {number_word(total)} alien definitions.")
        return self.page("Aliens", f"All {number_word(total)} aliens, their animated 3D previews and DNA unlock sources.", "aliens", content)

    def render_alien(self, slug: str, data: dict) -> str:
        name = self.lang.get(f"alien.bentenmod.{slug}", readable_id(slug))
        render = self.alien_render_path(slug)
        figure = self.alien_viewer(slug, name)
        duration = self.ticks(data.get("duration_ticks", 6000))
        power = data.get("power", {})
        power_type = power.get("type", "").rsplit(":", 1)[-1]
        power_name = self.lang.get(f"power.bentenmod.{power_type}", readable_id(power_type))
        cooldown = power.get("cooldown_ticks")
        cooldown_text = self.ticks(cooldown) if cooldown is not None else "No cooldown listed"
        starter = data.get("unlocked_by_default", False)
        status = "Starter form" if starter else f"Scan {self.dna_text(data)} to unlock"
        power_key = self.key_letters.get("key.bentenmod.use_alien_power", "V")
        second_html = ""
        secondary = data.get("secondary_power")
        if secondary:
            second_type = secondary.get("type", "").rsplit(":", 1)[-1]
            second_name = self.lang.get(f"power.bentenmod.{second_type}", readable_id(second_type))
            second_cd = secondary.get("cooldown_ticks")
            second_cd_text = self.ticks(second_cd) if second_cd is not None else "No cooldown listed"
            second_key = self.key_letters.get("key.bentenmod.use_alien_secondary_power", "B")
            second_html = (f'<section class="content-section"><h2 class="section-heading">Second power</h2>'
                           f'<p><strong>{escaped(second_name)}</strong>, cooldown {escaped(second_cd_text)}. Press <kbd>{escaped(second_key)}</kbd>.</p></section>')
        moves = ALIEN_MOVES.get(slug)
        moves_html = ""
        if moves:
            items = "".join(f"<li>{escaped(move)}</li>" for move in moves)
            moves_html = f'<section class="content-section"><h2 class="section-heading">Moves</h2><ul class="ability-list">{items}</ul></section>'
        content = self.page_heading("Alien file", name, status)
        content += f"""<div class="alien-detail">
  {figure}
  <div class="article-copy">
    <dl class="stat-list"><div><dt>Hitbox width</dt><dd>{escaped(data.get('width'))} blocks</dd></div><div><dt>Hitbox height</dt><dd>{escaped(data.get('height'))} blocks</dd></div><div><dt>Form duration</dt><dd>{escaped(duration)}</dd></div><div><dt>Unlock</dt><dd>{escaped(status)}</dd></div></dl>
    <section class="content-section"><h2 class="section-heading">Passive abilities</h2><ul class="ability-list">{self.ability_list(data.get('abilities', []))}</ul></section>
    <section class="content-section"><h2 class="section-heading">Active power</h2><p><strong>{escaped(power_name)}</strong>, cooldown {escaped(cooldown_text)}. Press <kbd>{escaped(power_key)}</kbd>.</p></section>
    {second_html}
    {moves_html}
    <section class="content-section"><h2 class="section-heading">DNA source</h2><p>{self.dna_text(data)}</p></section>
    <p><a href="../aliens.html">Back to all aliens</a></p>
  </div>
</div>"""
        return self.page(name, f"Size, passive abilities, active power and DNA source for {name}, with animated 3D previews.", "aliens", content, depth=1)

    @staticmethod
    def rustbucket_numbers() -> dict[str, float]:
        """The vehicle's numbers, read from the constants in its Java sources."""
        folder = COMMON / "main" / "java" / "io" / "github" / "realyusufismail" / "bentenmod" / "entity" / "rustbucket"
        numbers = {}
        for name, prefix in (("RustbucketEntity", ""), ("RustbucketDrive", ""), ("RustbucketSeats", ""),
                             ("RustbucketWeapons", ""), ("RustbucketMissileEntity", "MISSILE_"), ("RustbucketFall", "FALL_")):
            source = (folder / f"{name}.java").read_text(encoding="utf-8")
            for constant, value in re.findall(r"static final (?:float|double|int) ([A-Z_]+) =\s*([0-9]+(?:\.[0-9]+)?)F?;", source):
                numbers[prefix + constant] = float(value)
            for constant, degrees in re.findall(r"static final double ([A-Z_]+) =\s*Math\.toRadians\(([0-9.]+)\);", source):
                numbers[prefix + constant] = float(degrees)
        return numbers

    def rustbucket_viewer(self) -> str:
        """The mod's own model in the 3D viewer, with the item icon where there's no WebGL."""
        res = MAIN_RESOURCES / "assets" / "bentenmod"
        sources = {
            "geo": (res / "geo" / "entity" / "rustbucket.geo.json", "rustbucket.geo.json"),
            "anim": (res / "animations" / "entity" / "rustbucket.animation.json", "rustbucket.animation.json"),
            "texture": (res / "textures" / "entity" / "rustbucket.png", "rustbucket.png"),
            "glow": (res / "textures" / "entity" / "rustbucket_glowmask.png", "rustbucket_glow.png"),
        }
        target = OUTPUT / "assets" / "models"
        target.mkdir(parents=True, exist_ok=True)
        parts = ['data-alien="rustbucket"', 'data-name="Rustbucket"', 'data-primary="idle,thrusters_out,panels_open,ram_out,wreck"']
        for key, (source, name) in sources.items():
            shutil.copy2(source, target / name)
            parts.append(f'data-{key}="assets/models/{name}"')
        icon = self.icon_file("bentenmod:rustbucket", "item")
        return f'''<figure class="clip-viewer has-3d" data-clip-viewer data-alien-viewer {" ".join(parts)}>
  <div class="clip-stage">
    <img class="clip-image" src="{escaped(icon)}" alt="The Rustbucket's item icon">
  </div>
  <div class="clip-tabs" hidden></div>
  <figcaption class="image-caption"><span class="caption-3d">The model from the mod, with a Missile Pod fitted. Drag to rotate, scroll to zoom, double-click to reset.</span><span class="caption-flat">The item's icon. The 3D model needs JavaScript and WebGL.</span></figcaption>
</figure>'''

    def rustbucket_recipe(self, slug: str) -> str:
        return "".join(self.recipe_card(row, "") for row in self.recipe_rows if row["slug"] == slug)

    def render_rustbucket(self) -> str:
        n = self.rustbucket_numbers()

        def whole(value: float) -> str:
            return f"{value:g}"

        def seconds(ticks: float) -> str:
            return f"{ticks / 20:g}"

        def speed(per_tick: float) -> str:
            return f"{per_tick * 20:g} blocks a second"

        keys = "".join(
            f'<tr><th scope="row">{key}</th><td>{escaped(action)}</td></tr>'
            for key, action in (
                ("Right-click the ground", "Park a packed Rustbucket. It faces away from you and needs room, with ground under it."),
                ("Right-click it", "Get in."),
                ("<kbd>Shift</kbd>", "Get out."),
                ("Movement keys", "Drive and steer."),
                ("Sprint, driving forward", "Thrusters."),
                ("<kbd>V</kbd>", "Laser cannons, from the driver's seat."),
                ("<kbd>B</kbd>", "Missile, from the driver's seat, with a Missile Pod fitted."),
                ("<kbd>E</kbd>", "From a seat: the storage, if you may use it. Otherwise your own inventory."),
                ("Sneak and right-click it", "Open the storage from outside."),
                ("Right-click with a Plumber Badge", "Share it, or lock it again. From outside."),
                ("Right-click with an iron ingot", "Repair it."),
                ("Right-click with a Missile Pod", "Fit the pod."),
                ("Sneak and hit it with an empty hand", "Pack it up."),
            ))
        ram_from = speed(n["RAM_SPEED"])
        content = self.page_heading("Vehicle", "The Rustbucket",
                                    "Grandpa Max's RV: four seats, storage, thrusters, laser cannons and a place for missiles.")
        content += f'''<div class="alien-detail">
  {self.rustbucket_viewer()}
  <div class="article-copy">
    <section id="get"><h2 class="section-heading">Get one</h2>
      <p>Craft it in the Omnitrix Crafter. Right-click the ground to park it: whoever parks it owns it.</p>
      {self.rustbucket_recipe("rustbucket")}
      <p>Driving it for the first time earns the <a href="advancements.html#story-advancements">Road Trip</a> advancement.</p>
    </section>
    <section class="content-section" id="seats"><h2 class="section-heading">Seats</h2>
      <p>It seats {whole(n["COUNT"])} players, two in front and two behind. The wheel, front left, goes to the first rider aboard who may drive. Only players ride. Way Big is too big to get in. While it is locked, guests can take at most {whole(n["COUNT"] - 1)} of the seats, and the owner can always get in: if it is full, the last guest to board is put out.</p>
      <p>In third person the camera sits {whole(n["CAMERA_EXTRA"])} blocks further back for everyone aboard.</p>
    </section>
    <section class="content-section" id="controls"><h2 class="section-heading">Controls</h2>
      <div class="table-scroll"><table class="key-table"><thead><tr><th>Do this</th><th>What happens</th></tr></thead><tbody>{keys}</tbody></table></div>
      <p>Keys are the default ones. The driver sees health, energy, speed and, with a pod, the missile on the screen.</p>
    </section>
    <section class="content-section" id="driving"><h2 class="section-heading">Driving</h2>
      <p>It cruises at {speed(n["CRUISE"])}, reaches {speed(n["THRUST"])} on the thrusters and reverses at {speed(n["REVERSE"])}. It climbs ledges one block high. It floats on water and lava, where it crawls at {speed(n["CRUISE"] / 4)} and the thrusters stay off. It does not go through portals, and it stops at the world border.</p>
      <p>Energy runs up to {whole(n["MAX_ENERGY"])}. The thrusters burn {whole(n["THRUST_COST"] * 20)} a second. After {seconds(n["REFILL_DELAY"])} seconds without the thrusters or a weapon it refills at {whole(n["REFILL"] * 20)} a second. Once it has run dry, the thrusters wait until there is {whole(n["RELIGHT_ENERGY"])} again.</p>
      <p>A drop of more than {whole(n["FALL_SAFE"])} blocks costs {n["FALL_DAMAGE"]:g} health for each block above that. Water and lava break a fall. If it falls out of the world, it comes back to the last place it stood on the ground, as a wreck.</p>
    </section>
    <section class="content-section" id="weapons"><h2 class="section-heading">Weapons</h2>
      <p>The driver's power keys work the weapons, even while transformed. Passengers can't use alien powers from inside.</p>
      <p><strong>Laser cannons</strong> (<kbd>V</kbd>): {whole(n["BEAM_DAMAGE"])} damage, up to {whole(n["BEAM_RANGE"])} blocks along your view, for {whole(n["BEAM_COST"])} energy, every {seconds(n["BEAM_WAIT"])} seconds. Blocks stop the beam.</p>
      <p><strong>Missiles</strong> (<kbd>B</kbd>): see the <a href="missile-pod.html">Missile Pod</a>.</p>
      <p><strong>Ram</strong>: with the thrusters lit and going forward faster than {ram_from}, what you drive into takes up to {whole(n["RAM_DAMAGE"])} damage, more the faster you go, and is shoved aside. Bosses take the damage but are not moved.</p>
      <p>The weapons spare everyone aboard, your team, your own pets and, where PvP rules protect them, other players.</p>
    </section>
    <section class="content-section" id="locking"><h2 class="section-heading">Locking and sharing</h2>
      <p>It starts locked. Others may ride along, but only you (and server operators) can drive it or open its storage. Right-click it from outside with a Plumber Badge to share it, and anyone can drive it and use the storage. Do it again to lock it: riders who aren't allowed are put out.</p>
    </section>
    <section class="content-section" id="storage"><h2 class="section-heading">Storage</h2>
      <p>It holds {whole(n["STORAGE_SIZE"])} stacks, as much as a double chest. Press <kbd>E</kbd> in a seat, or sneak and right-click it. If you may not use it, <kbd>E</kbd> opens your own inventory.</p>
    </section>
    <section class="content-section" id="repair"><h2 class="section-heading">Health, repair and wrecks</h2>
      <p>It has {whole(n["MAX_HEALTH"])} health. While it works, hits, arrows, blasts and lightning aimed at riders land on the vehicle instead. Lava costs it {whole(n["LAVA_DAMAGE"])} health a second without burning the riders. With PvP off, other players can't damage it.</p>
      <p>Each iron ingot repairs {whole(n["REPAIR_PER_INGOT"])} health. At zero it becomes a smoking wreck: it is not destroyed and keeps its storage, but nobody can get in or drive it until it is back to {whole(n["WORKING_HEALTH"])} health.</p>
    </section>
    <section class="content-section" id="packing"><h2 class="section-heading">Packing it up</h2>
      <p>Empty the storage, have everyone get out, then sneak and hit it with an empty hand. Only the owner or an operator can. The item keeps its health, energy, Missile Pod and name. It stops being shared, and whoever parks it next owns it.</p>
    </section>
  </div>
</div>'''
        return self.page("The Rustbucket", "Grandpa Max's RV in the Ben 10 Mod: crafting, seats, controls, weapons, storage and repair.", "rustbucket", content)

    def render_missile_pod(self) -> str:
        n = self.rustbucket_numbers()
        content = self.page_heading("Vehicle upgrade", "Missile Pod", "A rack of homing missiles for the Rustbucket's roof.")
        content += f'''<div class="article-layout">
  <article class="article-copy">
    <section id="get"><h2 class="section-heading">Get one</h2>
      <p>Craft it in the Omnitrix Crafter. The Techadon Core comes from <a href="bosses.html">Techadon</a>.</p>
      {self.rustbucket_recipe("missile_pod")}
    </section>
    <section class="content-section" id="fit"><h2 class="section-heading">Fit it</h2>
      <p>Right-click your <a href="rustbucket.html">Rustbucket</a> with the pod, without sneaking. Only the owner or an operator can, and each vehicle takes one. It stays on when the Rustbucket is packed up, and it doesn't come off.</p>
    </section>
    <section class="content-section" id="fire"><h2 class="section-heading">Fire it</h2>
      <p>From the driver's seat, press <kbd>B</kbd>. Each missile costs {n["MISSILE_COST"]:g} energy, and the next is ready after {n["MISSILE_WAIT"] / 20:g} seconds.</p>
      <p>It homes on the living thing nearest your crosshair that you can see, within {n["HOMING_CONE"]:g} degrees of it and {n["HOMING_RANGE"]:g} blocks. With nothing there, it flies straight.</p>
      <p>The blast does {n["MISSILE_DAMAGE"]:g} damage within {n["MISSILE_BLAST_RADIUS"]:g} blocks. It doesn't reach through walls and never breaks blocks. It spares everyone aboard, your team, your own pets and, where PvP rules protect them, other players.</p>
    </section>
  </article>
  <aside class="side-panel casing"><h2>At a glance</h2><ul><li>One per Rustbucket.</li><li><kbd>B</kbd> at the wheel.</li><li>{n["MISSILE_COST"]:g} energy a shot.</li><li>No block damage.</li></ul></aside>
</div>'''
        return self.page("Missile Pod", "The Rustbucket's Missile Pod: recipe, fitting and what its missiles do.", "rustbucket", content)

    def render_items(self) -> str:
        self.load_loot()
        rows = []
        for row in self.item_rows:
            icon = self.icon_markup(row["source_id"], row["kind"], "")
            searchable = f"{row['name']} {row['source_id']} {row['kind']}".casefold()
            rows.append(f'<tr data-item-row data-registry-id="{escaped(row["source_id"])}" data-search="{escaped(searchable)}"><td>{icon}</td><td><strong>{escaped(row["name"])}</strong><span class="registry-name">{escaped(row["source_id"])}</span></td><td>{"Block" if row["kind"] == "block" else "Item"}</td><td>{self.get_sources(row)}</td></tr>')
        table = f"""<div class="table-scroll"><table class="item-table"><thead><tr><th>Icon</th><th>Name</th><th>Kind</th><th>How to get it</th></tr></thead><tbody>{''.join(rows)}</tbody></table></div>"""
        content = self.page_heading("Registry index", "Items & blocks", f"Search all {len(self.item_rows)} named mod items and blocks. Recipe links point to the matching recipe card.")
        content += f"""<div class="item-tools"><div><label class="search-label" for="item-search">Search by name or registry id</label><input class="search-input" id="item-search" type="search" autocomplete="off" placeholder="Try Vilgax, ore or bentenmod:"></div><p class="search-count" id="item-count" aria-live="polite">{len(self.item_rows)} entries</p></div>
<p class="empty-state" id="item-empty" hidden>No matching items or blocks.</p>
{table}
<p class="article-copy">A source note appears when a recipe, entity or block loot table, or placed feature identifies a way to get an entry. The current data does not provide a source for every registry entry.</p>"""
        return self.page("Items & blocks", "Search the mod's named items and blocks, with icons and recipe or loot sources.", "items", content)

    def render_recipes(self) -> str:
        groups = defaultdict(list)
        for recipe in self.recipe_rows:
            groups[recipe["group"]].append(recipe)
        order = ["Omnitrix Crafter", "Crafting table", "Smelting", "Blasting"]
        sections = []
        for group in order + sorted(set(groups) - set(order)):
            recipes = groups.get(group, [])
            if not recipes:
                continue
            cards = "".join(self.recipe_card(recipe, "") for recipe in recipes)
            sections.append(f'<section class="recipe-group" id="{escaped(group.lower().replace(" ", "-"))}"><h2>{escaped(group)} <span class="recipe-group-count">{len(recipes)} recipes</span></h2><div class="recipe-grid">{cards}</div></section>')
        content = self.page_heading("Recipe archive", "Recipes", f"Every generated recipe in the current data set: {len(self.recipe_rows)} recipes across {len(groups)} work types.")
        content += self.image_panel("crafter.png", "Omnitrix Crafter textures and a sketch of its recipe grid", "Omnitrix Crafter recipes use the custom workstation.", "image-panel-small")
        content += f'<div class="content-section recipe-groups">{"".join(sections)}</div>'
        return self.page("Recipes", "Every current Omnitrix Crafter, crafting-table, smelting and blasting recipe.", "recipes", content)

    def render_ores_armour(self) -> str:
        ore_ids = [slug for slug in self.placed if slug.endswith("_ore")]
        rows = []
        for slug in sorted(ore_ids):
            data = self.worldgen.get(slug, {})
            targets = data.get("targets", [])
            target_names = [self.name(target, "block") for target in targets]
            if not target_names:
                target_names = [self.name(f"bentenmod:{slug}", "block")]
            if slug == "null_crystal_ore":
                dimension = "Null Void"
            else:
                dimension = data.get("dimension", "Overworld")
            height = self.height_text(slug, data)
            vein = data.get("vein_size")
            rows.append(f'<tr data-ore-id="bentenmod:{escaped(slug)}"><td><strong>{escaped(" / ".join(target_names))}</strong><span class="registry-name">{escaped(dimension)}</span></td><td>{escaped(vein if vein is not None else "Not listed")}</td><td>{escaped(self.chance_text(data))}</td><td>{escaped(height)}</td></tr>')
        ore_table = f'<div class="table-scroll"><table class="ore-table"><thead><tr><th>Ore and location</th><th>Vein size</th><th>Placement</th><th>Height range</th></tr></thead><tbody>{"".join(rows)}</tbody></table></div>'
        armor_cards = []
        for slug, data in sorted(self.armor_sets.items()):
            name = self.lang.get(f"alien.bentenmod.{slug}", self.name(f"bentenmod:{slug}"))
            pieces = [self.name(resource, "item") for resource in data.get("pieces", {}).values()]
            bonuses = self.ability_list(data.get("abilities", []))
            armor_cards.append(f'<article class="armor-card"><h3>{escaped(name)} set</h3><p class="armor-pieces">Pieces: {escaped(", ".join(pieces))}</p><ul class="ability-list">{bonuses}</ul></article>')
        content = self.page_heading("World generation and gear", "Ores & armour", "Ore placement comes from the placed and configured feature data. Set bonuses come from the armour set definitions.")
        content += f'<section><h2 class="section-heading">Ores</h2><p class="article-copy">Counts, rarity filters, vein sizes and height ranges are read from world-generation data. Height labels use the current progression table where it gives final Y coordinates.</p>{ore_table}</section>'
        content += f'<section class="content-section"><h2 class="section-heading">Armour set bonuses</h2><div class="armor-grid">{"".join(armor_cards)}</div><p class="article-copy">The set bonus applies while every piece listed for that set is worn.</p></section>'
        return self.page("Ores & armour", "Ore generation and armour set pieces and bonuses.", "ores", content)

    def boss_drop_text(self, drops: list[tuple[str, int, int]]) -> str:
        if not drops:
            return "No drops listed in the entity loot table."
        entries = []
        for resource, minimum, maximum in drops:
            quantity = "" if minimum == maximum == 1 else f" ({self.number_text(minimum)} to {self.number_text(maximum)})"
            entries.append(f"{self.name(resource)}{quantity}")
        return ", ".join(entries)

    def kraab_find_text(self) -> str:
        source = (COMMON / "main" / "java" / "io" / "github" / "realyusufismail" / "bentenmod" / "omnitrix" / "OmnitrixService.java").read_text(encoding="utf-8")
        delay = re.search(r"long delay = ([0-9_]+)L \+ player\.getRandom\(\)\.nextInt\(([0-9_]+)\)", source)
        distance = re.search(r"int distance = ([0-9_]+) \+ player\.getRandom\(\)\.nextInt\(([0-9_]+)\)", source)
        if delay and distance:
            delay_low = int(delay.group(1).replace("_", ""))
            delay_high = delay_low + int(delay.group(2).replace("_", "")) - 1
            low_minutes = delay_low // 1200
            high_minutes = delay_high // 1200
            distance_low = int(distance.group(1).replace("_", ""))
            distance_high = distance_low + int(distance.group(2).replace("_", "")) - 1
            return f"The first watch bind schedules Kraab {low_minutes} to {high_minutes} game minutes later, at a valid spot {distance_low} to {distance_high} blocks away."
        return "Kraab starts hunting after the player first equips the Omnitrix."

    def render_bosses(self) -> str:
        cards = []
        for row in self.boss_rows:
            health = f"{row['health']:g} health" if row["health"] is not None else "Health not found in entity attributes"
            if row["slug"] == "crab":
                how = self.kraab_find_text()
            elif row["slug"] == "vilgax":
                how = "Craft the Vilgax Beacon in the Omnitrix Crafter. Use it on top of a solid block in the Overworld."
            elif row["slug"] == "zs_skayr":
                how = "Search the Null Void fortress. The fortress feature has a 1-in-400-chunks rarity filter."
            elif row["slug"] == "null_guardian":
                how = "Rare natural spawn in the Null Void. It stays neutral until it or a nearby guardian is attacked."
            elif row["slug"] == "lepidopterran":
                how = "Spawns in small groups among the Null Void islands."
            elif row["slug"] == "prison_warden":
                how = "One persistent warden guards each floating prison block; it always drops a Cell Key."
            else:
                how = "Vilgax calls drones during phase two."
            cards.append(f'''<article class="boss-card" data-entity-id="{escaped(row['source_id'])}">
  <h3>{escaped(row['name'])}</h3>
  <p>{escaped(BOSS_ATTACKS[row['slug']])}</p>
  <p class="boss-stats"><strong>{escaped(health)}</strong>{f" · {row['damage']:g} attack damage" if row['damage'] is not None else ""}<br><strong>Drop:</strong> {escaped(self.boss_drop_text(row['drops']))}<br><strong>Find or summon:</strong> {escaped(how)}</p>
</article>''')
        drone_row = next(row for row in self.boss_rows if row["slug"] == "vilgax_drone")
        content = self.page_heading("Boss encounters", "Bosses", "Kraab hunts the watch, Vilgax answers a beacon, Zs'Skayr waits in the Null Void and Diagon waits in his rift.")
        content += self.image_panel("bosses.png", "Vilgax, Zs'Skayr, a Vilgax Drone and a Null Void Prisoner", "The composite illustration shows the Null Void encounter cast.")
        content += f'<section class="content-section"><div class="boss-grid">{"".join(cards)}</div></section>'
        content += f'''<section class="content-section casing casing-pad">
  <h2 class="section-heading">Vilgax Beacon</h2>
  <p class="article-copy">The Beacon recipe uses a Kraab Claw, Black Diamond, Infinitum and a Redstone Block. <a href="recipes.html#recipe-vilgax_beacon">View the recipe</a>. The summon starts after a short beacon animation. Vilgax's loot table lists a Vilgax Core, used with Infinitum to craft the Null Void Projector.</p>
  <p class="article-copy">Vilgax Drones have {drone_row['health']:g} health and {drone_row['damage']:g} attack damage. The Vilgax entity removes its own drones when it dies.</p>
</section>'''
        content += self.render_omnitrix_cow()
        content += self.render_forever_knights()
        content += self.render_techadon()
        content += self.render_sixsix()
        content += self.render_animos_mutants()
        content += self.render_diagon()
        return self.page("Bosses", "Boss health, attacks, drops, and how to find or summon each encounter.", "bosses", content)

    def render_omnitrix_cow(self) -> str:
        """The Omnitrix cow: a peaceful source of Omnitrix Apples, read from its loot table and spawn modifier."""
        drops = self.loot_entries(self.entity_loot.get("omnitrix_cow", {}))
        spawn = read_json(BIOME_MODIFIER_DIR / "add_omnitrix_cow_spawns.json")["spawners"]
        biomes = [self.name(biome) for biome in read_json(BIOME_MODIFIER_DIR / "add_omnitrix_cow_spawns.json")["biomes"]]
        biome_text = ", ".join(biomes[:-1]) + f" and {biomes[-1]}"
        return f'''<section class="content-section casing casing-pad" data-entity-id="bentenmod:omnitrix_cow">
  <h2 class="section-heading">Omnitrix Cow</h2>
  <p class="article-copy">A peaceful green and black cow. It can be milked with a bucket and bred with wheat, like a vanilla cow. It stands with its head down now and then to graze.</p>
  <p class="article-copy"><strong>Drops:</strong> {escaped(self.boss_drop_text(drops))}. Looting raises the Omnitrix Apple count, and the Enchanted Omnitrix Apple is a rare extra drop of about 1 percent.<br><strong>Find it:</strong> it spawns in groups of {spawn['minCount']} to {spawn['maxCount']} in {escaped(biome_text)}. Spawn weight is {spawn['weight']}, so it is much rarer than a vanilla cow. The Omnitrix Cow Spawn Egg is in the creative tab.</p>
</section>'''

    def render_forever_knights(self) -> str:
        """Forever Knights: stats from the entity source, drops from its loot table, spawns from the biome modifier."""
        source = (COMMON / "main" / "java" / "io" / "github" / "realyusufismail" / "bentenmod" / "entity" / "ForeverKnightEntity.java").read_text(encoding="utf-8")
        health = self.java_attribute(source, "MAX_HEALTH")
        armor = self.java_attribute(source, "ARMOR")
        damage = self.java_attribute(source, "ATTACK_DAMAGE")
        drops = self.loot_entries(self.entity_loot.get("forever_knight", {}))
        modifier = read_json(BIOME_MODIFIER_DIR / "add_forever_knight_spawns.json")
        spawn = modifier["spawners"]
        biomes = [self.name(biome) for biome in modifier["biomes"]]
        biome_text = ", ".join(biomes[:-1]) + f" and {biomes[-1]}"
        return f'''<section class="content-section casing casing-pad" data-entity-id="bentenmod:forever_knight">
  <h2 class="section-heading">Forever Knight</h2>
  <p class="article-copy">An armoured human knight in steel plate with a sword, a shield and a red crest. It has {health:g} health, {armor:g} armour and slashes for {damage:g}. The slash has a short wind-up, so step back when the sword rises. Now and then it raises its shield, which cuts melee and projectile hits from the front but not from behind. Knights follow the first one of their patrol.</p>
  <p class="article-copy"><strong>Drops:</strong> {escaped(self.boss_drop_text(drops))}. The Forever Knight Sword is a rare drop of about 5 percent, an iron-tier sword that swings a little faster than a vanilla iron sword.<br><strong>Find it:</strong> at night in patrols of {spawn['minCount']} to {spawn['maxCount']} in {escaped(biome_text)}. The Forever Knight Spawn Egg is in the creative tab.</p>
</section>'''

    def render_techadon(self) -> str:
        """Techadon, the robot mini-boss: stats from the entity source, drops from its loot table, spawns from the biome modifier."""
        source = (COMMON / "main" / "java" / "io" / "github" / "realyusufismail" / "bentenmod" / "entity" / "TechadonEntity.java").read_text(encoding="utf-8")
        health = self.java_attribute(source, "MAX_HEALTH")
        armor = self.java_attribute(source, "ARMOR")
        drops = self.loot_entries(self.entity_loot.get("techadon", {}))
        modifier = read_json(BIOME_MODIFIER_DIR / "add_techadon_spawns.json")
        biomes = [self.name(biome) for biome in modifier["biomes"]]
        biome_text = ", ".join(biomes[:-1]) + f" and {biomes[-1]}"
        return f'''<section class="content-section casing casing-pad" data-entity-id="bentenmod:techadon">
  <h2 class="section-heading">Techadon</h2>
  <p class="article-copy">A heavy combat robot with dark gunmetal plates and one red visor. It is slow ({health:g} health, {armor:g} armour, almost immune to knockback) and has two attacks, each with a clear wind-up. The <strong>arm cannon</strong> raises and charges for 0.8 seconds, then fires an energy bolt for about 8 damage at a target it can see, so break line of sight when the arm lifts. Within four blocks it uses the <strong>stomp</strong>: it lifts a foot for 0.7 seconds, then slams it down for 10 damage and a shove within 3.5 blocks, with cracked blocks flying. It shows a boss bar while you fight it.</p>
  <p class="article-copy"><strong>Drops:</strong> {escaped(self.boss_drop_text(drops))}. The Techadon Core is guaranteed.<br><strong>Find it:</strong> very rarely in the Null Void (spawn weight 1, so the wrecked Plumber outposts there are a good place to look), and as a single monster at night in {escaped(biome_text)}. The Techadon Spawn Egg is in the creative tab.</p>
</section>'''

    def render_sixsix(self) -> str:
        """SixSix, the bounty hunter: stats from the entity source, drops from the loot table, timing from BountyHunt."""
        root = COMMON / "main" / "java" / "io" / "github" / "realyusufismail" / "bentenmod"
        source = (root / "entity" / "SixSixEntity.java").read_text(encoding="utf-8")
        hunt = (root / "omnitrix" / "BountyHunt.java").read_text(encoding="utf-8")
        health = self.java_attribute(source, "MAX_HEALTH")
        armor = self.java_attribute(source, "ARMOR")
        damage = self.java_attribute(source, "ATTACK_DAMAGE")
        low, high = (re.search(rf"NEXT_HUNT_{end} = (\d+) \* DAY", hunt).group(1) for end in ("MIN", "MAX"))
        drops = self.loot_entries(self.entity_loot.get("sixsix", {}))
        return f'''<section class="content-section casing casing-pad" data-entity-id="bentenmod:sixsix">
  <h2 class="section-heading">SixSix</h2>
  <p class="article-copy">A bounty hunter in purple armour with six amber eye slits and a jetpack ({health:g} health, {armor:g} armour). He never lands: he circles above you and uses two attacks, each with a clear wind-up. For the <strong>blade dive</strong> he rears back for 0.6 seconds while his wrist blades slide out, then flies straight through the spot where you were for {damage:g} damage, so sidestep. For the <strong>missile volley</strong> two racks tip over his shoulders for 0.8 seconds, then six missiles leave in three pairs. They turn toward you, but not sharply, so run across their path or put a wall in between. Each blast deals 6 damage and never breaks blocks.</p>
  <p class="article-copy"><strong>Drops:</strong> {escaped(self.boss_drop_text(drops))}. The wrist blade is guaranteed. It deals 6 damage, one less than a diamond sword, and swings faster.<br><strong>Find it:</strong> he finds you. He hunts players who wear the Omnitrix, one or two in-game days after you put it on and then every {low} to {high} days, and only while you stand under open sky in Survival. He leaves players without the watch alone unless they attack him. The SixSix Spawn Egg is in the creative tab.</p>
</section>'''

    def render_animos_mutants(self) -> str:
        """Animo's mutants: stats from the entity sources, drops from the loot tables, spawns from the biome modifiers."""
        entity_dir = COMMON / "main" / "java" / "io" / "github" / "realyusufismail" / "bentenmod" / "entity"
        frog_source = (entity_dir / "MutantFrogEntity.java").read_text(encoding="utf-8")
        bat_source = (entity_dir / "MutantBatEntity.java").read_text(encoding="utf-8")
        frog_drops = self.loot_entries(self.entity_loot.get("mutant_frog", {}))
        bat_drops = self.loot_entries(self.entity_loot.get("mutant_bat", {}))
        frog_modifier = read_json(BIOME_MODIFIER_DIR / "add_mutant_frog_spawns.json")
        bat_modifier = read_json(BIOME_MODIFIER_DIR / "add_mutant_bat_spawns.json")

        def biome_list(modifier):
            names = [self.name(biome) for biome in modifier["biomes"]]
            return ", ".join(names[:-1]) + f" and {names[-1]}"

        frog_spawn, bat_spawn = frog_modifier["spawners"], bat_modifier["spawners"]
        return f'''<section class="content-section casing casing-pad" data-entity-id="bentenmod:mutant_frog">
  <h2 class="section-heading">Mutant Frog</h2>
  <p class="article-copy">One of Animo's mutants: a big frog with warty green and purple skin, bulging glowing eyes and a tech headset. It has {self.java_attribute(frog_source, "MAX_HEALTH"):g} health and moves in hops. It has two attacks, each with a clear wind-up. The <strong>leap</strong> starts with a 0.6 second crouch, then it pounces at a target 3 to 8 blocks away and hits for {self.java_attribute(frog_source, "ATTACK_DAMAGE"):g} damage only if it lands next to you, so step aside while it crouches. The <strong>tongue</strong> winds up for 0.5 seconds, then pulls you in and hits for 4 damage at up to 5 blocks.</p>
  <p class="article-copy"><strong>Drops:</strong> {escaped(self.boss_drop_text(frog_drops))}. The Animo Mutagen is a rare drop of about 8 percent.<br><strong>Find it:</strong> at night in groups of {frog_spawn['minCount']} to {frog_spawn['maxCount']} in {escaped(biome_list(frog_modifier))}. The Mutant Frog Spawn Egg is in the creative tab.</p>
</section>
<section class="content-section casing casing-pad" data-entity-id="bentenmod:mutant_bat">
  <h2 class="section-heading">Mutant Bat</h2>
  <p class="article-copy">One of Animo's mutants: a big bat with leathery purple wings, glowing eyes and a tech implant. It flies, has {self.java_attribute(bat_source, "MAX_HEALTH"):g} health, and has two attacks with a wind-up. The <strong>swoop</strong> hovers for 0.5 seconds, then dives for {self.java_attribute(bat_source, "ATTACK_DAMAGE"):g} damage if you are in reach. The <strong>screech</strong> is a sonic attack: after a 0.7 second wind-up, every player within 6 blocks gets Slowness I for 3 seconds. Keep moving, and put distance between you and the bat when its jaw opens.</p>
  <p class="article-copy"><strong>Drops:</strong> {escaped(self.boss_drop_text(bat_drops))}. The Animo Mutagen is a rare drop of about 6 percent.<br><strong>Find it:</strong> in groups of {bat_spawn['minCount']} to {bat_spawn['maxCount']} in caves all over the overworld, and at night on the surface of dark forests and old-growth taigas. It stays out of the deep dark and mushroom fields. The Mutant Bat Spawn Egg is in the creative tab.</p>
</section>'''

    def render_diagon(self) -> str:
        """The Diagon fight: stats from the entity sources, minion drops from their loot tables."""
        entity_dir = COMMON / "main" / "java" / "io" / "github" / "realyusufismail" / "bentenmod" / "entity"

        def health(class_name: str) -> str:
            source = (entity_dir / f"{class_name}.java").read_text(encoding="utf-8")
            return f"{self.java_attribute(source, 'MAX_HEALTH'):g}"

        def drops(slug: str) -> str:
            return escaped(self.boss_drop_text(self.loot_entries(self.entity_loot.get(slug, {}))))

        dna = escaped(self.name("bentenmod:celestialsapien_dna"))
        return f'''<section class="content-section casing casing-pad" id="diagon">
  <h2 class="section-heading">Diagon and his rift</h2>
  <p class="article-copy">The last fight of the original series, coming in 2.3.0. Craft a <a href="recipes.html#recipe-rift_key">Rift Key</a> from a Vilgax Core, an Ectonurite Shard, Infinitum and a Null Crystal, then use it to open a green portal to Diagon's rift. An exit gate on the arrival platform takes you home. Falling off puts you back on the platform, and dying in the rift does not cost you the key.</p>
  <p class="article-copy">The fight starts when the first player arrives, and others can join it. If everyone leaves or dies, the next visit starts it over with a whole Diagon and all four shrines.</p>
  <p class="article-copy"><strong>{health("DiagonEntity")} health.</strong> First he is a colossus rooted in the middle. He slams the ground in front of him, sends rings across the floor that you can jump or hide behind a wall from, calls down red lightning where you stand, raises tentacles and calls Lucubra. Four heart shrines heal him, so break them. At half health he becomes a serpent that glides, bites, blinks, rains acid (get under a roof) and calls Esoterica.</p>
  <p class="article-copy">Ascalon stops him healing for a few seconds. Hold Ascalon with a shield raised to send his lightning back at him.</p>
  <p class="article-copy"><strong>Reward:</strong> one {dna} for each player in the rift, dropped at the centre, where it stays until picked up. A second exit gate opens nearby. {dna} has no use yet.</p>
  <h3 data-entity-id="bentenmod:diagon">Heart shrines and tentacles</h3>
  <p class="article-copy">A heart shrine has {health("HeartShrineEntity")} health and never moves. A tentacle has {health("DiagonTentacleEntity")} health: it marks a strip, slams it and lies there long enough to be hit. Cutting one off staggers Diagon.</p>
  <h3 data-entity-id="bentenmod:lucubra">Lucubra</h3>
  <p class="article-copy">{health("LucubraEntity")} health. It climbs walls and leaps onto your head unless you wear a helmet. <strong>Drops:</strong> {drops("lucubra")}.</p>
  <h3 data-entity-id="bentenmod:esoterica">Esoterica</h3>
  <p class="article-copy">{health("EsotericaEntity")} health. A cultist who steps between dimensions to come back behind you. <strong>Drops:</strong> {drops("esoterica")}.</p>
</section>'''

    def render_missions(self) -> str:
        """The shipped Plumber missions, read from their JSON and the lang file."""
        folder = ROOT / "common" / "src" / "main" / "resources" / "data" / "bentenmod" / "missions"
        missions = {file.stem: read_json(file) for file in folder.glob("*.json")}

        def text(value: str) -> str:
            return self.lang.get(value, value)

        def title_of(resource: str) -> str:
            return text(missions[resource_parts(resource)[1]]["title"])

        cards = []
        for slug, data in sorted(missions.items(), key=lambda entry: entry[1].get("order", 0)):
            goals = "".join(f"<li>{escaped(text(goal['label']))} ({goal.get('count', 1)})</li>"
                            for goal in data["objectives"])
            rewards = data.get("rewards", {})
            gifts = [f"{item.get('count', 1)} {self.name(item['item'], 'item')}" for item in rewards.get("items", [])]
            if rewards.get("experience"):
                gifts.append(f"{rewards['experience']} experience")
            notes = []
            if data.get("requires"):
                notes.append("Needs " + " and ".join(title_of(required) for required in data["requires"]))
            if data.get("repeatable"):
                minutes = data.get("cooldown", 0) // 1200
                notes.append(f"Can be done again after {minutes} minutes" if minutes else "Can be done again")
            note = f'<p class="article-copy">{escaped(". ".join(notes))}.</p>' if notes else ""
            cards.append(f'''<section class="content-section casing casing-pad" id="{escaped(slug)}">
  <h2 class="section-heading">{escaped(text(data["title"]))}</h2>
  <p class="article-copy">{escaped(text(data["description"]))}</p>
  <ul class="article-copy">{goals}</ul>
  <p class="article-copy">Reward: {escaped(", ".join(gifts))}</p>
  {note}
</section>''')

        content = self.page_heading("Null Void", "Plumber missions",
                                    "A Plumber waits at each wrecked outpost. Right-click him to take up to 3 missions at a time, "
                                    "and go back to him to turn them in. The Plumber Badge shows your progress anywhere.")
        content += "".join(cards)
        return self.page("Missions", "Every Plumber mission, its goals and its rewards.", "missions", content)

    def render_advancements(self) -> str:
        """Both advancement tabs, read from the generated advancement JSON and the lang file."""
        entries = {}
        for file in sorted(ADVANCEMENT_DIR.rglob("*.json")):
            relative = file.relative_to(ADVANCEMENT_DIR).with_suffix("").as_posix()
            if relative.startswith("recipes/"):
                continue
            entries[relative] = read_json(file)

        def text(component) -> str:
            return self.lang.get(component.get("translate", ""), "") if isinstance(component, dict) else ""

        def tab_of(relative: str) -> str:
            return "story" if relative.startswith("story/") else "tech"

        frame_labels = {"task": "Advancement", "goal": "Goal", "challenge": "Challenge"}
        tabs = [
            ("story", "Ben 10", "The Omnitrix story, from the first watch to the Null Void."),
            ("tech", "Alien Tech", "Ores, ingots, blocks and gear, one chain per metal."),
        ]
        content = self.page_heading("Progress", "Advancements",
                                    f"{len(entries)} advancements in two tabs. Challenges and goals give experience.")
        for key, name, blurb in tabs:
            cards = []
            for relative, data in entries.items():
                if tab_of(relative) != key or "display" not in data:
                    continue
                display = data["display"]
                title = text(display.get("title"))
                if not title:
                    continue
                frame = display.get("frame", "task")
                details = [frame_labels.get(frame, frame.capitalize())]
                xp = data.get("rewards", {}).get("experience", 0)
                if xp:
                    details.append(f"{xp} XP")
                if display.get("hidden"):
                    details.append("hidden until earned")
                parent = data.get("parent")
                if parent:
                    parent_key = parent.split(":", 1)[-1]
                    parent_display = entries.get(parent_key, {}).get("display", {})
                    parent_title = text(parent_display.get("title"))
                    if parent_title and parent_key not in ("root", "story/root"):
                        details.append(f"after {parent_title}")
                cards.append(f'''<article class="boss-card" data-advancement-id="bentenmod:{escaped(relative)}">
  <h3>{escaped(title)}</h3>
  <p>{escaped(text(display.get("description")))}</p>
  <p class="boss-stats">{escaped(" · ".join(details))}</p>
</article>''')
            content += f'''<section class="content-section" id="{key}-advancements">
  {self.section_heading(name)}
  <p class="article-copy">{escaped(blurb)}</p>
  <div class="boss-grid">{"".join(cards)}</div>
</section>'''
        return self.page("Advancements", "Every advancement in the Ben 10 and Alien Tech tabs, with what to do and the reward.", "advancements", content)

    def render_null_void(self) -> str:
        guide = " ".join((self.guide_text("null_void", "lead", "fact.craft", "fact.how"),
                          self.guide_text("sky_prisons", "lead", "fact.how")))
        fortress = self.placed.get("null_void_fortress", {})
        chance = next((part.get("chance") for part in fortress.get("placement", []) if part.get("type") == "minecraft:rarity_filter"), None)
        rarity = f"The fortress placement filter is 1 in {chance} chunks." if chance else "The fortress is a rare feature."
        prisoner_table = self.entity_loot.get("null_void_prisoner", {})
        prisoner_drops = self.loot_entries(prisoner_table)
        prisoner_drop_text = self.boss_drop_text(prisoner_drops)
        projector = next((row for row in self.recipe_rows if row["slug"] == "null_void_projector"), None)
        projector_recipe = f'<a href="recipes.html#recipe-{escaped(projector["slug"])}">Projector recipe</a>' if projector else "Projector recipe"
        content = self.page_heading("Beyond the portal", "The Null Void", "A dimension of floating islands, Null Void Stone, prisoners and a rare fortress.")
        content += self.image_panel("bosses.png", "The Null Void boss, Vilgax and an escaped prisoner", "Zs'Skayr appears in the Null Void fortress.")
        content += f"""<div class="article-layout content-section">
  <article class="article-copy">
    <p>{escaped(guide)}</p>
    <section class="content-section"><h2 class="section-heading">Getting there and back</h2>
      <p>Defeat Vilgax for a Vilgax Core, then combine one Core and two Infinitum in the Omnitrix Crafter to make the Null Void Projector. Use it to open a walkable portal; stepping through travels to the Null Void or returns you to your saved entry point. {projector_recipe}</p>
      <p>The islands are thin and the void under them is deep. If you fall below the lowest island, the Null Void currents throw you back to the last solid ground you stood on, and in survival or adventure that costs two hearts (never your last two). Creative and spectator players are not hurt. Mobs get no such rescue.</p>
      <p>The Projector has {self.projector_durability} durability and repairs with Null Crystals. Each portal opening consumes one durability. On a first arrival, the Projector points out nearby islands when it needs to create a fallback pad.</p>
    </section>
    <section class="content-section"><h2 class="section-heading">Islands and creatures</h2>
      <p data-entity-id="bentenmod:null_void_prisoner">The dimension uses floating-island terrain with Null Void Stone and no fluids. Null Void Prisoners spawn there and join nearby fights. Their entity loot table lists: {escaped(prisoner_drop_text)} Null Guardians are rare and use a tractor beam; Lepidopterran scouts spawn in small groups and spit slowing slime.</p>
    </section>
    <section class="content-section"><h2 class="section-heading">Prison blocks and Plumber wrecks</h2>
      <p data-entity-id="bentenmod:prison_warden">Floating prison blocks appear about once per 250 chunks. Cell spawners hold prisoners, and a persistent Prison Warden guards a keyed vault. Wrecked Plumber outposts appear about once per 300 chunks with badges, a blaster, suit pieces and Taydenite.</p>
    </section>
    <section class="content-section"><h2 class="section-heading">Crystals and the fortress</h2>
      <p>Null Crystal Ore and rarer Taydenite Ore generate in Null Void Stone. Null Crystals repair the Projector, while Taydenite is used for Plumber gear and the glider. {escaped(rarity)} The fortress contains loot chests and a persistent Zs'Skayr encounter.</p>
      <p>Zs'Skayr drops Master Control. Use it while the Omnitrix is equipped to unlock every alien and remove timeout and recharge.</p>
    </section>
  </article>
  <aside class="side-panel casing"><h2>Null Void route</h2><ul><li>Vilgax drops the Core.</li><li>Craft a Projector from the Core and two Infinitum.</li><li>Find a fortress and defeat Zs'Skayr.</li><li>Use Master Control to recalibrate the Omnitrix.</li></ul></aside>
</div>"""
        return self.page("The Null Void", "Travel to the Null Void, explore its islands and fortress, and find Zs'Skayr.", "null-void", content)

    def roadmap_rows(self) -> list[tuple[str, str, str, str]]:
        rows = []
        in_table = False
        for line in self.roadmap.splitlines():
            if line.strip().startswith("| Version | Status | Name | Scope |"):
                in_table = True
                continue
            if not in_table:
                continue
            if not line.strip().startswith("|"):
                break
            cells = [cell.strip().replace("**", "").replace("`", "") for cell in line.strip().strip("|").split("|")]
            if len(cells) < 4 or set(cells[0]) <= {"-", ":"}:
                continue
            rows.append((cells[0], cells[1], cells[2], cells[3]))
        return rows

    @staticmethod
    def roadmap_status_class(status: str) -> str:
        lowered = status.casefold()
        if lowered.startswith("released"):
            return "released"
        if lowered.startswith("in progress"):
            return "in-progress"
        return "planned"

    def render_roadmap(self) -> str:
        rows = self.roadmap_rows()
        items = "".join(
            f'<article class="roadmap-row {self.roadmap_status_class(status)}"><div class="roadmap-version">{escaped(version)}</div>'
            f'<div><span class="roadmap-status {self.roadmap_status_class(status)}">{escaped(status)}</span>'
            f'<h3>{escaped(name)}</h3><p>{escaped(scope)}</p></div></article>'
            for version, status, name, scope in rows)
        content = self.page_heading("Project plan", "Roadmap", "What's out, what's being built now, and what comes next.")
        content += f'<div class="callout"><strong>Released</strong> versions are on CurseForge. <strong>In progress</strong> is being built and tested now. <strong>Planned</strong> releases may change.</div><section class="content-section roadmap-list">{items}</section>'
        return self.page("Roadmap", "Released, in-progress and planned Ben 10 Mod releases.", "roadmap", content)

    def prepare_output(self):
        marker = OUTPUT / ".wiki-generated"
        if OUTPUT.exists():
            if marker.exists():
                for child in OUTPUT.iterdir():
                    if child.is_dir():
                        shutil.rmtree(child)
                    else:
                        child.unlink()
            elif any(OUTPUT.iterdir()):
                raise RuntimeError("build/wiki exists and is not marked as wiki output; move it before building")
        OUTPUT.mkdir(parents=True, exist_ok=True)
        marker.write_text("Generated by tools/wiki/build.py\n", encoding="utf-8")
        for source_name in ("style.css", "site.js", "viewer.js", "hourglass.svg", "hourglass-pattern.svg"):
            shutil.copy2(WIKI_SOURCE / source_name, OUTPUT / source_name)
        images = OUTPUT / "assets" / "images"
        images.mkdir(parents=True, exist_ok=True)
        for image in ("banner.png", "aliens.png", "bosses.png", "crafter.png"):
            shutil.copy2(ROOT / "docs" / "images" / image, images / image)
        (OUTPUT / ".nojekyll").write_text("", encoding="utf-8")

    def write(self, relative: str, content: str):
        path = OUTPUT / relative
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(content, encoding="utf-8")

    def build(self):
        self.prepare_output()
        pages = {
            "index.html": self.render_home(),
            "getting-started.html": self.render_getting_started(),
            "omnitrix.html": self.render_omnitrix(),
            "aliens.html": self.render_aliens(),
            "rustbucket.html": self.render_rustbucket(),
            "missile-pod.html": self.render_missile_pod(),
            "items.html": self.render_items(),
            "recipes.html": self.render_recipes(),
            "ores-and-armour.html": self.render_ores_armour(),
            "bosses.html": self.render_bosses(),
            "null-void.html": self.render_null_void(),
            "advancements.html": self.render_advancements(),
            "missions.html": self.render_missions(),
            "roadmap.html": self.render_roadmap(),
        }
        for slug, data in sorted(self.aliens.items()):
            pages[f"aliens/{slug}.html"] = self.render_alien(slug, data)
        for relative, page in pages.items():
            self.write(relative, page)

        print(f"Built {len(pages)} pages in {OUTPUT.relative_to(ROOT)}")
        print(f"Included {len(self.aliens)} aliens, {len(self.item_rows)} items and blocks, {len(self.recipe_rows)} recipes, and {len(self.boss_rows)} boss entities.")


if __name__ == "__main__":
    WikiBuilder().build()
