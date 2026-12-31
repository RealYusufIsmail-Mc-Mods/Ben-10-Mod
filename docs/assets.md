# 3D assets: aliens and the Omnitrix

Every alien model, texture, glow mask and animation, the Omnitrix watch model, and the Omnitrix dial and flash textures come from the Python generator in `tools/alien-gen/`. Edit the generator, not the PNGs: a re-export overwrites them.

The Omnitrix Crafter has a separate pixel-art generator: `python3 tools/crafter-assets/generate.py`. It writes the block face textures, screen and recipe button. Its authored block geometry is `models/block/omnitrix_crafter_device.json`; the Forge data provider generates the blockstate and item model for both loaders. Change the generator when changing its palette or pixel layout.

The README and CurseForge images in `docs/images/` come from `python3 tools/page-assets/generate.py`, which poses the models with their own clips. Rerun it after changing a model or texture. It needs macOS for its font. CurseForge loads the images from the `1.20.1` branch, so a merge changes that page too: show only released content.

## Setup

```bash
python3 -m pip install -r tools/alien-gen/requirements.txt
```

## Commands

| Command | Writes |
|---|---|
| `python3 tools/alien-gen/gui_base.py` | `textures/gui/omnitrix.png` (dial and selection frame, icon rows empty), `textures/misc/omnitrix_flash.png` |
| `python3 tools/alien-gen/dial.py` | `textures/gui/omnitrix_wheel.png`: the turning bezel (left half) and hourglass core (right half) of the wheel dial |
| `python3 tools/alien-gen/export.py` | all `geo/`, `animations/`, alien and Omnitrix textures, and the hologram icon rows in `gui/omnitrix.png` |
| `python3 tools/alien-gen/export.py <ids>` | only those aliens' `geo/`, animation, textures and dial icon; every other file stays as it is |
| `python3 tools/alien-gen/export.py --animations-only [ids]` | only `animations/<id>.animation.json` for the given aliens (no baking, seconds); use after editing `animations()` or `fly_animation()` in `export.py` |
| `python3 tools/alien-gen/preview.py [ids]` | studio renders and `sheet.png` in `tools/alien-gen/out/` (gitignored) |
| `python3 tools/alien-gen/animate.py [--gif] [ids]` | wiki previews in `tools/alien-gen/out/anim/`: per alien a turntable, idle, walk and special-clip animated WebP (`--gif` forces GIF), `<id>_poster.png`, per-clip stills, a review `<id>_sheet.png`, and `manifest.json` (a few minutes and several MB for all of them). The poses are the keyframes `export.py` writes, so a changed animation shows up here without extra work. The wiki workflow runs it; `tools/wiki/build.py` reads the output |
| `python3 tools/alien-gen/gif.py [ids]` | Ben-to-alien transformation clip in `tools/alien-gen/out/` |

Run `gui_base.py` before `export.py` if the dial PNG doesn't exist yet. `export.py` takes about a minute, mostly baking ambient occlusion.

## How it works

- `engine.py` holds the box-model authoring API (`Model.bone`, `Model.box`, `Model.sym` for mirrored pairs, `Model.decal`), procedural materials (`skin`, `magma`, `flame`, `crystal`, `metal`, `glow`, `circuitry`, `flat`), texture baking, GeckoLib export and a small software renderer used for previews.
- `aliens.py` defines one function per model. `ALIENS` lists the aliens that get exported.
- Baking packs every cube face into one atlas at 4 texels per model unit (`D` in `engine.py`). Each texel is shaded by its material, then by baked ambient occlusion, a height gradient and edge bevels, which gives the "rendered" look.
- Emissive texels (lava, flames, eyes, Omnitrix symbols, Upgrade's circuits) also go into `<id>_glowmask.png`, which `client/renderer/GlowLayer` adds on top of the model with `RenderType.eyes`. The add ignores alpha and adds to what is under it, so `save_textures` blacks out unlit mask texels and, for the textures a `GlowLayer` covers (`GLOW_LAYER` in `export_creatures.py`), takes the same share of colour out of the base: black under a fully lit texel. Every alien's texture is one of these, so whatever draws one draws its mask as well: the player's body and first-person arm, the dial's hologram, the Ditto clone and the wiki's viewer. An alien with no mask has no layer. GeckoLib's `AutoGlowingGeoLayer` is not used: it writes depth over the whole model and cuts the glow out of the base texture, and shader packs drew mobs see-through (#199).
- Cubes with `alpha < 1` (Stinkfly's wings, Ghostfreak) need a translucent render type in the renderer.

## Conventions

- Units are model pixels (16 = one block). `+Y` is up, and the model faces north (`-Z`). The model's right side is `+X`.
- Draw limbs as one bone each (`right_arm`, `left_arm`, `right_leg`, `left_leg`, `right_arm_lower`, `left_arm_lower`, plus `root`, `body`, `head`, `tail`, wings). `joints.py` then adds `pelvis` and cuts in the elbows, knees and ankles at the heights in its `JOINTS` table, so a new alien needs a row there.
- Clips live in `alien_clips.py`, built with the same tools as the creatures' (`motion.py`). A new two-legged alien needs a row in `STYLE` and, for its power, an entry in `powers()`, `FourArmsActions` and `POWER_CLIPS` in `test_motion.py`. Heatblast, Stinkfly and Ghostfreak also have `fly`.
- Cannonbolt has a looping `roll`: his `pelvis` is the centre of the shell, so turning it turns the whole ball.
- `idle`, `walk`, `run`, `jump`, `fly`, `roll` and `transform` move the whole body (`AlienMovementController`, played at the speed the player really moves). `attack`, `attack2` and the powers are laid over them (`AlienActionController`), so they open on their first pose. `AlienPlayerGeoModel` turns the head and points a shooting arm at the crosshair. Run `test_motion.py` after changing any clip.
- Use `chest_omnitrix(...)` or the `omnitrix_symbol()` decal so every alien shows the Omnitrix.

## Omnitrix item icons

`python3 tools/item-icons/generate.py` (Pillow only) draws four 16x16 icons by pixel art: `omnitrix_watch_icon.png` (the flat GUI icon of the watch), `omnitrix.png` (Omnitrix Ingot), `raw_omnitrix.png` and `omnitrix_core.png`. The Ingot and Raw Omnitrix use the vanilla `iron_ingot` and `raw_iron` silhouettes, the Core is a hexagon casing around a green crystal, and the watch icon is a green and black strap with a round bezel and hourglass. The apples and guide are untouched. `tools/item-icons/sheet.py --before DIR --vanilla DIR --out FILE` builds the before/after sheet for a PR.

The watch's item model is `builtin/entity`, so `client/renderer/OmnitrixWatchItemRenderer` (a `GeoItemRenderer`) draws a flat quad with `omnitrix_watch_icon.png` for the GUI, GROUND and FIXED contexts and the GeckoLib model for everything else. If the icon texture is missing it falls back to the 3D model. Both loaders create this renderer; no extra baked model is registered, so there is no loader-specific model loading code.

## Tool textures (#140)

`python3 tools/item-icons/tools.py` (numpy and Pillow) writes the 17 tool textures: ASCALON (`sword`), `heatblast_sword`, `axe`, and the black_diamond, imperium and infinitum sets. It is deterministic and re-runnable because it never reads its own output: the original 16x16 PNGs live in `tools/item-icons/tool-src/` and are the source of every silhouette and palette. To change a tool's design, edit its PNG in `tool-src/`, not the shipped one.

- 15 tools stay 16x16. Their palette is snapped to a small ramp, orphan pixels are removed, edges facing up or left get a rim light and edges facing down or right a shade (light from the top-left), and every handle uses one shared brown ramp with a dark end cap.
- ASCALON and the Heatblast Sword are 32x32. The blade comes from the upscaled source silhouette (Scale2x) and is shaded one diagonal line at a time: light edge, fuller groove, shaded edge. The guard, grip and pommel are drawn on the same layout as the source with rim light, shade, wrap lines and a gem, and a 1px outline is rebuilt around the whole sword. The Heatblast fuller runs hotter (yellow-orange) toward the guard.
- The 32x32 swords are held about 1.4x larger. `ModItemModelProvider.bigTool` sets the four held transforms in the item model `display` block (scale is vanilla handheld times 1.4, translation shifted so the hilt stays in the hand); GUI, ground and fixed transforms come from `item/handheld`, so the icon still reads at 1x. Run `:forge:runData` after changing it. Check the hold in `runClient`, first and third person.
- `python3 tools/item-icons/tools_sheet.py --out FILE` builds the before/after sheet (1x, 2x, 8x) for a PR.

The Plumber (#123) is `plumber()` in `tools/alien-gen/creatures.py` with its clips (idle, walk, talk, salute) in `clips.py`; export with `python3 tools/alien-gen/export_creatures.py plumber`. The Plumber data core icon is `python3 tools/item-icons/plumber_data_core.py`.

## Bosses, mobs and boss-progression items

Vilgax, the Vilgax drone, Zs'Skayr, the Null Void prisoner and the 2.1 Null Void mobs (Null Guardian, Lepidopterran scout, prison warden) use the same engine. Their models are in `tools/alien-gen/creatures.py` (`CREATURES`), their animations in `tools/alien-gen/clips.py` (built with `motion.py`) and `export_creatures.py` writes both. Paths and animation names follow the asset contract: `geo/entity/<id>.geo.json`, `animations/entity/<id>.animation.json`, `textures/entity/<id>.png` and `<id>_glowmask.png`. The aliens and Omnitrix files are never touched by this exporter.

| Command | Writes |
|---|---|
| `python3 tools/alien-gen/export_creatures.py [ids]` | the creatures' geo, animations, textures and glow masks (about 3 minutes for all seven; pass ids to export only those) |
| `python3 tools/alien-gen/export_creatures.py --clips [ids]` | only the animation JSON (seconds); use after editing `clips.py` |
| `python3 tools/alien-gen/review.py <id> [clip ...] [--frames 8] [--yaw 62]` | contact sheets of a creature's or alien's exported clips in `out/review/`, posed the way GeckoLib poses them |
| `python3 tools/alien-gen/test_motion.py` | nothing; checks every exported creature clip for sliding or sunken feet, loop seams, snapping joints and strikes that miss their damage tick (about a second) |
| `python3 tools/alien-gen/preview_creatures.py [ids]` | front and 3/4 renders next to a 32 px Ben for scale, plus `creatures_sheet.png`, in `tools/alien-gen/out/` |
| `python3 tools/boss-assets/generate.py` | 16x16 item textures (`kraab_claw`, `vilgax_core`, `vilgax_beacon`, `null_void_projector`, `null_crystal`, `master_control`, and for 2.1 `taydenite`, `null_guardian_membrane`, `prisoner_cuffs`, `cell_key`, `plumber_badge`, `plumber_blaster`, `null_void_glider`, `plumber_helmet`/`chestplate`/`leggings`/`boots`), block textures (`null_void_stone`, `null_void_stone_bricks`, `null_crystal_ore`, and `taydenite_ore`, `taydenite_block`, `prison_wall`, `prison_vault_front`/`side`/`top`, `plumber_hull`), the 64x32 Plumber armour layers `textures/models/armor/plumber_layer_1.png` and `plumber_layer_2.png`, plus NumPy/Pillow energy textures `textures/entity/plumber_bolt.png`, `null_void_portal_swirl.png` and `null_void_portal_rim.png`. It writes `tools/boss-assets/out/` (gitignored) previews: `sheet.png` (tiles on a checker, every tile repeated 3x3 to check seams), `sheet_actual_size.png` (1x and 2x on an inventory grey) and `armor.png` (the two layers at 8x). |

Scale: a player is 32 px tall; Vilgax is about 54 px, Zs'Skayr 48 px, the prisoner 32 px, the drone about 12 px, the Null Guardian 32 px (35 wide), the Lepidopterran about 21 px, the prison warden about 47 px. The guardian's bones are `body` and `tentacle_0`..`tentacle_11`; the Lepidopterran's wings are upright sheets flapped about Y. Looping animations are `idle`, `walk`, `fly` (Vilgax also has `run`); `attack` (0.5 s) and `summon` (1.5 s) play once. Vilgax has no `attack` clip: he has `melee`, `slam` and `summon`, triggered from the server by `VilgaxEntity`'s attack state machine. Zs'Skayr's pale parts are opaque, not translucent, so no translucent render type is needed.

### Creature motion

**Signs.** For a clip or rest rotation `(rx, ry, rz)`, GeckoLib applies `(-rx, -ry, +rz)` in a space where the creature faces -Z and its right hand is at +X. So positive X leans a torso forward and swings a hanging limb back, positive Y turns to the creature's right, and positive Z moves a hanging limb towards its right. The generator, `review.py` and the wiki's `viewer.js` all use this rule. Before 2026-12-26 they mirrored Y and Z, so clips tuned in the old preview came out mirrored in game.

**Clips.** `motion.py` plants feet with IK, so walk clips are authored for one ground speed. If you change a stride or cycle length, change the speed constant in the entity too. Strikes are timed against the entity's wind-up ticks, which `test_motion.py` checks.

**The Rustbucket** (`tools/alien-gen/rustbucket.py`) is a vehicle riders sit in: thin walls, open windows, the driver at -X. Code turns `wheel_*` (about X), `steer_fl`/`steer_fr` (about Y) and `steering_wheel` (about Z); `idle`, `panels_open`, `ram_out`, `thrusters_out` and `wreck` are clips. Its cubes can carry a fixed tilt (`rot`/`pivot` in `engine.py`). `preview_creatures.py --vehicle [view ...]` renders every state beside Ben, plus the driver's view in perspective (`eye_view`); `test_motion.py` checks its size, seat room and view ahead.

**In the game.** Every controller extends `EntityClockController`, which uses the entity's own time; GeckoLib's shared clock is wrong while the game is paused. `LocomotionController` advances the walk by distance covered, so feet don't slide when the speed changes. `ActionController` plays triggered attacks and blends back out of them. `CreatureGeoModel` adds head tracking, leaning into turns and the flinch on top of any clip, so there are no `hurt` clips. Vilgax, the Techadon, the Forever Knight, the warden and the prisoner play a `death` clip through `DeathCollapse` and `CollapsingRenderer`; its length has to match `DEATH_TICKS` in the entity.

## Not yet verified in game

The previews come from the generator's own renderer. Check in a real client that:
- models are not mirrored (the export negates X for Bedrock/GeckoLib geometry);
- glow masks and translucency render with the chosen render types.

If one of these is wrong, fix it once in `engine.py`/`export.py` and re-export everything.

## Omnitrix UI art and wrist model

`python3 tools/ui-assets/generate.py` (numpy + Pillow) draws these procedurally; edit the script, not the PNGs.

| File | What |
|---|---|
| `textures/item/omnitrix.png` | 16x16 creative tab icon: 3/4 view Omnitrix, grey casing, black dial, green hourglass |
| `textures/item/omnitrix_guide.png` | 16x16 guide book, dark green cover, lime hourglass |
| `textures/gui/omnitrix_guide.png` | 512x256: the open Field Guide, 288x200, at (0,0) with its fold at x 138; closed tab 28x24 (292,0); open tab 32x24 (324,0); alien window 128x56 (292,28); portrait chip 14x14 (292,94); chip for an alien without a portrait (310,94); padlock 7x8 (328,94); goal box 7x7, empty (338,94) and ticked (346,94); list tick 7x7 for paper (354,94) and the dark row (362,94). Drawn by `build_guide_gui` in `tools/ui-assets/generate.py`; the screen's text is in `omnitrix/FieldGuide.java` and the lang file |
| `textures/entity/omnitrix_wrist.png`, `omnitrix_wrist_glow.png` | 32x32 UV atlas for `OmnitrixWristLayer` (band wide at (0,0), band slim at (0,8), dial at (0,16)); the glow copy has only the hourglass lit and is drawn with `RenderType.eyes` |

`OmnitrixWristLayer` builds its `ModelPart` in code (`LayerDefinition.bakeRoot()`), so no model-layer registration is needed. If you move a cube, change the UV numbers in both the script and the layer. Previews (16x icons, GUI sheet, wrist cube layout) are written to `tools/ui-assets/out/` (gitignored). The wrist model and glow still need a `runClient` look on each loader, including slim-arm skins.
