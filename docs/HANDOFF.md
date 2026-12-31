# LLM handoff log

Read this first when you start, resume, or come back from a context compaction. It records what has been done, what was decided, and what comes next, so work can continue without the original conversation. Keep it current: update it after every milestone (see "How to update" at the bottom). `CLAUDE.md` has the stable project rules; this file has the moving state.

## Current state (2026-12-31)

- **Branches:** every 2.3.0 PR is merged into `1.20.1`. The release itself is `release/2.3.0` (#225).
- **Next release: 3.0.0 "Alien Force"**, from February 2027. It includes the alien polish pass (#128). Alien X needs the Celestialsapien DNA that Diagon drops since 2.3.0.
- **Routing (2026-12-08):** Opus plans and reviews; Sonnet writes the code; Haiku scouts and checks diffs; Gemini gives optional reviews. See skill `build-loop`. Exception: the user asked for Opus to do the #133 animation work itself.
- **Latest release:** 2.3.0 "Diagon" (2026-12-31; the user gave the go for CurseForge). `publishCurseForge` reads `CURSEFORGE_TOKEN` from `~/.zshenv` (run through `zsh -c`); uploads need the `Client`/`Server` game versions.
- **Client check:** 2.3.0 and the open 2.2.0 checklists were played by a script in the dev client on both loaders (see the 2.3.0 release entry). No person has played 2.3.0. NeoForge: the Forge jar runs on a NeoForge 47.1.106 server (2026-12-27: loads, all 15 mobs spawn, Null Void, loot, clean stop). The NeoForge client is untested.
- **GitHub:** `1.20.1` is the default branch since 2026-12-27, so `Closes #N` works again. `main` is old and only has two Dependabot bumps of its own.

## Done (newest first)

### 2026-12-31: release 2.3.0 (#225), branch `release/2.3.0`

- Version 2.3.0, changelog date, roadmap rows (2.3.0 released, 3.0.0 in progress).
- Played by a script in the dev client on GitHub's machines, both loaders, no errors from the mod: Diagon's fight, the missions, both powers of all 18 aliens, every Field Guide page, the new advancements, and the 2.2.0 checklists of #121, #131-#134, #138, #140, #141 and #163 (closed, each with a note on what was seen).
- Found and fixed there: the transformation flash came as many small bursts, and quick taps on the power keys were lost (#218); the Null Void portal could leave you facing the island's edge, and the alien panel cut its words in a small window (#222, #223).
- Shader packs (#199): Complementary Reimagined r5.10.1 with Iris on Fabric, and with Oculus 1.8.0 and Embeddium 0.3.31 on Forge. On Forge 16 mobs, a heart shrine and the Rustbucket were filmed in front of red and white stripes: all solid by day and night, and the lit parts still glow with shaders off. Diagon himself and Ditto's clones were not filmed with shaders; they use the same `GlowLayer`. Oculus runs in the dev client with two `modRuntimeOnly` lines from the Modrinth maven, on GitHub's software renderer.
- Not checked by anybody: sound, a second player's view, the NeoForge client.
- On a server you have joined, the Field Guide lists the 18 aliens in the jar, not a data pack's.

### 2026-12-31: advancements that match the Field Guide (#213), branch `t3/213-advancements`

- Nine new `story/` advancements, each on a book entry (`FieldGuide.GOALS`); wrong advancement texts corrected, ids unchanged.
- GitHub: Forge 497 and Fabric 486 GameTests passed, three runs each; data run clean.
- Not seen in a client: the tab's layout, the toasts, and the goal lines on the book pages.

### 2026-12-31: the Field Guide is an open book (#212), branch `t3/212-field-guide`

- `omnitrix/FieldGuide` holds the tabs, entries, facts and goals; `client/omnitrix/OmnitrixGuideScreen` only draws them. `GuidePages` and the `chapter.*` keys are gone. Text keys are `guide.bentenmod.entry.<id>.*`, shared labels `guide.bentenmod.fact.*`.
- Goals: an advancement goes on an entry with one line in `FieldGuide.GOALS`. Done or not comes from the client's own advancements (`ClientAdvancements.Listener`). A test fails if a `story/` advancement is on no entry.
- Limits, tested: a lead or fact is at most 3 lines of 128 GUI pixels with the default keys, an entry's name 103.
- `Aliens.DATA` is server data. A client with no server of its own shows `FieldGuide.shippedAliens()`, the jar's JSON, so another pack's aliens and changes are not in the book there.
- The wiki takes its getting started, timer, Master Control and Null Void text from the new keys, and power names from `power.bentenmod.*` (Diamondhead's is now "Crystal Shards", as in game).
- Not seen in a client. Check on both loaders: every tab and entry at GUI scales 2 to 4 and at 320 x 240; mouse, wheel, arrows, WASD, Tab, Escape and the inventory key; reopening; the page sound; the narrator; each alien's hologram (Way Big, Cannonbolt, Ripjaws) and locked or unlocked; a goal ticking while the book is open, its tooltip, and the list's tick; a rebound key; a dedicated server.

### 2026-12-31: 2.3.0 played in a real client on GitHub (#124, #128, #199, #203), branch `t3/124-client-fixes`

- A script plays the dev client on GitHub's machines with key presses, on a virtual screen, both loaders, and keeps screenshots and recordings. The runs are on temporary `ci/verify-*` branches and are never merged. Two things to know: start Gradle with `env -u CI`, or Loom puts the Fabric client on a hidden screen of its own; and the prompt for a world with its own dimensions is vanilla's on Fabric (right button) and Forge's own on Forge (left button).
- Seen on Forge and Fabric, and the same on both: the Rustbucket from every side, in and out of the seat, over ledges and leaning, beam, missiles, ram, wreck, repair and lights at night, its display at GUI scales 2 to 4; an alien at the wheel; the camera at a wall; transforming, changing alien and turning back, frame by frame (#203); the red flash on glowing mobs (#199) and on a glowing alien; glow by day and at night, in first person, in the inventory, on the dial, on Ditto's clones, on Way Big, and none while invisible.
- Found and fixed there: the revert key did nothing while the dial was open, though the dial's hint names it; the alien panel cut off a name's last letter; the held Omnitrix filled the corner of the screen; the Field Guide's page number sat on the frame.
- Still not seen by anybody: shader packs (Iris, Oculus), sound, a second player's view, Diagon and the missions.

### 2026-12-31: the player's aliens glow (#128), branch `t3/128-glow`

- `GlowLayer` is on the player's replacement renderer (body and, drawn by hand, the first-person arm), on the dial's hologram and, as before, on the Ditto clone. No glow while the player is invisible; a hurt player's glow is dimmed as vanilla's red overlay dims the rest.
- All 18 alien textures are now darkened under their masks (`under_layer=True` in `export.py`), so anything new that draws an alien texture must draw its mask too. `ditto_clone.png` is gone. Masks, geometry and animations are unchanged. Resource packs that replace an alien's texture should replace its mask as well.
- `wiki/viewer.js` adds the mask's own colour. Before, it made the glow from the texture, which left the Rustbucket's lights dim there.
- `GlowLayer` looks its mask up again when the baked model changes, because the player and hologram renderers outlive a resource reload. An alien with no mask has no layer.
- `GeoObjectRenderer.preRender` moves the model on every pass, so `AlienHologram` skips it on a layer's pass.
- With it: the alien panel drops its two power rows at a Rustbucket's wheel, and a long Field Guide chapter runs on to a second page (`GuidePages`).
- The committed dial portraits in `gui/omnitrix.png` no longer match what the generator paints (stale before this change); left as they were.
- Not seen in a client. Check on both loaders:
  - Heatblast, Upgrade and Ditto at night and in a cave: lit parts shine, colours as before by day, nothing washed out or black.
  - First-person arm (Heatblast, Upgrade), also Way Big's.
  - With a shader pack: bodies solid.
  - Invisibility potion (own view in third person, and a second player, also a spectator and a team-mate): no floating glow.
  - Red hit flash, transforming and reverting (glow grows and shrinks with the body), Way Big at full size, a seated alien in the Rustbucket, the inventory's player preview.
  - The dial's holograms: green, fading in and out, the glow on the model and not beside it.
  - A Ditto clone beside the player's Ditto.
  - Alien panel at the wheel and on foot again, expanded and collapsed.
  - Field Guide: page through all chapters at several GUI scales; the long ones continue on a second page.

### 2026-12-31: Rustbucket, build 6, feel and release content (#124), branch `t3/124-release`

- Inventory key from a seat: `RustbucketInventoryKey.beforeKeys` (start of the client tick, both loaders) takes the key when `RustbucketEntity.keepsOwnInventory` and opens the player's own inventory. No mixin. The client can decide: owner and sharing are synced, and it knows its own permission level. The server still refuses the storage.
- HUD (`client/rustbucket/RustbucketHud`, numbers in `RustbucketReadout`), driver only: health, energy, speed, and the missile with a pod. Right of the Omnitrix timer, or top left where the window is under 425 GUI pixels wide. The missile's wait is synced in whole seconds, as only the server has it.
- Camera: `util/CameraDistance` for the vehicle (6) and giants (10), used by the Fabric mixin and Forge's camera event. Forge now zooms once, from the eye, so walls are checked along the whole way.
- Sound: `RustbucketSounds` loops vanilla `MINECART_INSIDE` and `ELYTRA_FLYING`, one per vehicle and kind, stopped by `RustbucketNoise.plays`, a change of level or a reset.
- Getting it: Crafter recipes for the vehicle and the Missile Pod, "Road Trip" (`story/road_trip`, for travelling with a driver, not turning on the spot), both in the creative tab, four Field Guide pages, wiki `rustbucket.html` and `missile-pod.html`. `hiddenItems` and `UNRELEASED_ITEMS` are gone.
- Found, not changed: six older Field Guide pages are longer than the 12 lines the screen shows, so their ends are cut off (`aliens_and_dna`, `more_aliens`, `animos_mutants`, `forever_knights`, `sixsix`, `techadon`).
- Nothing of the whole vehicle has been seen in a client. Check on both loaders:
  - Getting it: both recipes in the Crafter, the two creative tab entries, the icons, the advancement toast on first driving, the four Field Guide pages.
  - Parking and packing: it parks facing away with a fitting message when there is no room; sneak-hit packs it; the packed item keeps health, energy, pod and name.
  - Looks, with and without a shader pack: wheels on the ground; all four seats in first person, human and several alien forms, no heads through the roof or feet through the floor; a lean climbing, descending and over a one-block step, level over a ditch and on water; wheels, steering wheel and front wheels turning the right way; thrusters, panels and ram sliding; a wreck slumps and doesn't glow; the pod shows only when fitted; two vehicles side by side keep their own wheels; it doesn't vanish at the screen's edge.
  - Driving: acceleration, coasting, turning, Sprint and FOV, stairs, bridging ditches, beside walls, a tall drop, no rubber-banding also at 150 ms or more and on a loaded server, getting out at speed, the wheel passing to a passenger, the return from the void, a world border and unloaded chunks, lily pads on a dedicated server, portal overlays.
  - Water and lava: floating height, rider feet and camera, the climb out up a bank, no flames on anyone crossing lava (a rider who boarded burning still burns).
  - A second player: sees the same lean, wheels and flames; walking against it and standing on it while it moves; with PvP off, driving at a player by a drop.
  - Weapons: V and B at the wheel as human and alien, a passenger refused, on foot unchanged; both beams meet the crosshair from the leaning emitters, also on slopes and beside a wall; the missile leaves the pod and curves onto the target; ram at cruise and on thrusters; death messages; PvP, a team-mate and a pet.
  - E: from a seat it opens the storage for the owner, and the player's own inventory for a guest in a locked one, with the key rebound too; riders' crosshairs reach through the walls.
  - HUD at GUI scales 1 to 4, with the alien panel, a boss bar, chat, subtitles, a narrow window and F1 and F3; the missile's countdown.
  - Camera: third person both ways, beside walls and under a roof; giants too.
  - Sound: the engine follows speed and the thrusters join it; both stop on getting out, wrecking, packing, unloading, leaving the world and changing dimension, and never pile up after getting in and out quickly.
  - Logging out while seated, then back in.

### 2026-12-31: Rustbucket, build 5b, missiles and the Missile Pod (#124), branch `t3/124-missiles`

- `missile_pod` (stacks to 1, no recipe until build 6, hidden from the creative tab like the vehicle): the owner, or an operator, uses it on a Rustbucket, without sneaking, to fit it. Others, and a second pod, get a message. It already stayed with the packed vehicle (`MissilePod`).
- Missile (second power key, `RustbucketWeapons.launch`): needs the pod, 35 energy, 100 ticks between shots. The wait is saved with the vehicle and in the packed item, so packing or reloading doesn't ready it. Refused where a block is at the launch point or between it and the driver's eye. It starts just over the roof, above the leaning pod.
- Homing: of what the beam would hurt, attackable and not invisible to the driver, within 32 blocks and 30 degrees of the crosshair, whose box middle or top he can see: the one nearest the crosshair, then nearest him. Limbs count. Without one it flies at what the crosshair is on. Losing sight does not break the lock; ceasing to be a fair target does.
- `RustbucketMissileEntity` extends `SixSixMissileEntity`, whose numbers, target rule, blast reach, damage source and strike are now overridable; SixSix's missile is unchanged. 14 damage once to each within 3 blocks that no block shelters, damage type `bentenmod:rustbucket`, no block is changed or told it was hit, no portal or gateway takes it, and it ends about 2 blocks short of an unloaded chunk.
- It passes over what `canBeSeenAsEnemy` rules out (creative players, invulnerable mobs) and sets off no tripwire or pressure plate.
- Review fix, older than 5b: the blast or projectile that wrecks a vehicle now lands on it alone for every rider it reaches, also when it makes a new source for each (`isThisTicksBlow`). This covers SixSix's missile.
- Friends are judged at each look and at the blast, for the player who fired as he is then (respawned, elsewhere or logged out). One loaded with nobody to judge it for hurts nobody, and one more than 3 s old is dropped.
- It goes through its own vehicle and riders and anyone spared, and goes off on anything else, including another Rustbucket, whose riders' shield then takes it once.
- Renderer: `FlightRenderer` with SixSix's missile model on both loaders.
- Tests: `gametest/RustbucketMissileTestChecks` (22). Missiles are ticked by hand, except in `rustbucketMissileFliesByItself`.
- Verified on GitHub: `build`, the data run without a diff, and both suites 24 times each (Forge 477, Fabric 466). Guards were switched off one at a time, 17 on the first build and 4 on the review fixes, and each failed a test. The first run found that a turn of 0.2 a tick could not hit anybody walking across; it is 0.35. Nothing has been seen in a client.
- Client check: the build 6 entry has the whole list for the vehicle.

### 2026-12-31: Rustbucket, build 5a, beam and ram (#124), branch `t3/124-weapons`

- `entity/rustbucket/RustbucketWeapons`, one per vehicle, server side. No new packet or protocol change: `OmnitrixPowerService.use` hands the driver's power requests to it, transformed or not, and returns false. Both clients send them through `ClientOmnitrixState.sendsPowerKeys`. The second key fires 5b's missiles.
- Beam (power key): 8 damage, range 40, from the driver's eye on the leaning body along his look, stopped by collision blocks (and by a pane, which vanilla's 0.3 leniency would reach past); 8 energy, 10 ticks between shots, refused in a wreck or without energy (a message at most once a second), restarts the refill wait. It is seen leaving both emitters (`RustbucketStance.muzzles`); the driver sees the whole line, others what is within 32 blocks. It passes through other vehicles, as only blocks stop it, and ends at the first chunk that isn't loaded (`RustbucketEdges.loadedTo`).
- The lean is the server's own: it ticks a `RustbucketStance` while somebody is at the wheel (its position, yaw and blocks) and uses it for the beam's origin and the muzzles. Seats, boxes and the look stay level. The leaning eye can come out about 0.11 outside the boxes, so where the way to it from the level eye is blocked the beam starts at the level eye.
- Ram: only with the thrusters lit, going forwards at over 0.3 blocks a tick: 18 x speed / 0.8, each target once in 20 ticks, thrown ahead and aside. The speed is the average of the last 4 ticks of what the server let the vehicle move, rising no faster than the thrusters make it (0.03 a tick), so hopping or jittering it from rest does nothing. It falls no faster either, so one late packet costs no run-up, except below 0.3, where it drops at once. With the thrusters out it counts no more than a cruise (0.5), or what coasting has left of a run (0.012 less a tick), so driving unlit at the thrust speed and lighting them on contact does cruise damage. What it may not hurt is pushed aside as before.
- Both spare anyone aboard, spectators, what `OmnitrixPowerService.protects` covers, any player the PvP rules stop the driver harming, and a mount carrying either, as hurting or throwing it moves the rider. Riders of another Rustbucket are shielded by it, which takes the beam.
- Accepted: a parked Rustbucket is no cover from the beam, and hitting another vehicle's rider costs that vehicle health.
- Damage type `bentenmod:rustbucket` (hand-written JSON): direct entity the vehicle, causing entity the driver, so kills, drops and boss credit are his and no alien's melee bonus applies. No tags: shields can block it, armour and enchantments work as usual.
- Synced `panels` flag (not saved): out for 40 ticks after a shot, shut on a wreck or a change of driver. The `panels` and `ram` controllers (the latter follows `thrusting`) replace `weapons`.
- Tests: `gametest/RustbucketWeaponTestChecks` (31). The chunk limit is checked by firing from 20 blocks inside the loaded area and asserting the chunk beyond is still not loaded.
- Verified on GitHub: `build`, the data run without a diff, and both suites 24 times each (Forge 446, Fabric 435). 23 guards were switched off one at a time and each failed a test. Nothing has been seen in a client.
- A flake already in `1.20.1` is fixed here: `takeOverFinishesAFurnace` pays out experience as it replaces furnaces. The batch order differs between runs, and when it lands just before `diagonFinishesDyingAfterAReload`, 12 blocks along at the same height, an orb at the edge of its floor failed that test. A test that leaves orbs, items or projectiles should discard them in `atEnd`, as its neighbours in the grid can see them.
- Accepted at review: a modified client can still back off at the full travel limit and run in again, which the once-a-second limit per target bounds; lag only ever costs the driver.
- Client check: the build 6 entry has the whole list for the vehicle.

### 2026-12-31: Rustbucket, build 4b, both loaders draw it (#124), branch `t3/124-renderer`

- `RustbucketRenderer` and `RustbucketGeoModel` replace `NoopRenderer` (the parts keep it). The entity is a `GeoEntity`: `idle` with somebody at the wheel, `thrusters_out` from a new synced `thrusting` flag, `wreck` while wrecked. `panels_open` and `ram_out` are triggerable on the `weapons` controller and nothing triggers them.
- `RustbucketStance` (looks only, ticked by the client, one per entity): the body leans to the ground under the four wheels, within one step; level afloat, in the air, or where a wheel has nothing within a step. It eases halfway a tick, takes climbs out of the height and snaps on a move over 3 blocks. It also turns the wheels and steering. On a client `positionRider` sits riders on the leaning body; the server's boxes, position, seats and exits are unchanged.
- Not run by any test: the renderer, the model and the client branch of `positionRider`. Nothing has been seen in a client.
- Client check: the build 6 entry has the whole list for the vehicle.
- Next: build 5, weapons.

### 2026-12-31: the alien at full size before it grows (#203), branch `t3/203-full-size`

- `AlienMovementController` blended into every clip over 3 ticks, also into `transform`, which starts at 5% size: GeckoLib showed the new alien at full size and shrank it first. That clip now starts without a blend. Seen on a 2.3.0 build with Heatblast, Four Arms and XLR8; the fix has not been seen in a client.
- #199 seen in a client on Fabric with Iris (five mobs, noon and midnight, shaders on and off): solid, glow right. Still to see: Forge with Oculus, the red flash when hit, a clone with shaders off.
- The player's own aliens draw no glow; noted on #128.

### 2026-12-31: Rustbucket, build 4a, model, texture, glow mask and clips (#124), branch `t3/124-model` (on top of `t3/199-glow`)

- Art only, no Java: `tools/alien-gen/rustbucket.py` (369 cubes, 1024x1024 palette texture at density 3), clips in `clips.py`, new item icon. `engine.py` gained a fixed per-cube tilt (GeckoLib cube `rotation`), and clips can be `hold_on_last_frame`.
- For the renderer: besides the brief's bones there is `thruster_rear_lid` (moved by `thrusters_out`). Emitters' pivots are at the muzzles (+-19.3, 28, 16), the ram's at (0, 18.5, -58.6), the pod's at (0, 47, 14), the axles at (+-18.6, 8, -41 and 32), wheel radius 8 (generator px, +X right). Entity culling needs a box as long as the model, not the middle hit box.
- Not run: Gradle, Minecraft. Nothing has been seen in a client.

### 2026-12-31: mobs see-through with a shader pack (#199), branch `t3/199-glow`

- Cause, read in GeckoLib 4.8.6 and the shipped PNGs: the glow masks held material colour in texels with alpha 0, and `GeoGlowingTextureMeta.fromExistingImage` takes any non-zero texel as part of the glow. So for every mask but Diagon's three, GeckoLib moved nearly the whole model out of the base texture into its glow pass (translucent, full bright, writes depth). Not confirmed in a client.
- `client/renderer/GlowLayer` replaces `AutoGlowingGeoLayer` in all 18 renderers: `RenderType.eyes` with the mask as an ordinary texture, nothing edited. `save_textures` now multiplies the mask's colour by its alpha, and the 39 masks were regenerated (equal to the old ones premultiplied). `glowMasksMatchTheirTextures` checks the listed textures; add a new glowing mob to it.
- `eyes` adds to what is under it, so the 19 textures under a `GlowLayer` are darkened by the mask's alpha (black where fully lit) and base plus glow is the designed colour, never above 255. A new glowing mob goes in `GLOW_LAYER` (`export_creatures.py`) and in the GameTest. Ditto clones use `alien/ditto_clone.png`, because the player's Ditto shares `ditto.png` and has no layer. Previews and page images render from the generator's memory and are unchanged.
- With shaders off, the unlit parts of these mobs are now lit by the world (darker at night, red when hit). While hit, a glow gets up to 77 of 255 red added. An invisible mob draws neither body nor glow.
- Verified on GitHub: `build`, the data run, and both GameTest suites 24 times each (Forge 392, Fabric 381). Not verified: nothing has been seen in a client, with a shader pack or without. Look at Vilgax, a Forever Knight, Zs'Skayr, the Plumber, a Null Guardian and a Ditto clone beside a player Ditto, by day and night, shaders on and off.

### 2026-12-30: Rustbucket, build 3b of 6, water, lava, falls and edges (#124), branch `t3/124-terrain`

- Verified on GitHub with the review fixes in: `build`, the data run, and both GameTest suites 24 times each (Forge 416, Fabric 405). Each fix was switched off once and failed its test. Nothing seen in a client.
- Water and lava (`RustbucketLiquid`): one surface for all three boxes, draft 0.8, rise 0.1 a tick, crawl at a quarter of cruise, climbs banks up to 1.2 above the surface. Falling water never lifts it. Lava costs 4 a second; riders of a working vehicle don't burn.
- Falls (`RustbucketFall`): counted by the server from what it accepted, lands within a step of the ground, (drop - 8) x 3.75. Liquid under it breaks the fall.
- Edges (`RustbucketEdges`): holds at chunks the client lacks (`getChunkSource().hasChunk`; `ClientLevel.hasChunk` is always true) and at the world border.
- Odd blocks: tag `powder_snow_walkable_mobs` keeps it on powder snow; honey, slime, cobwebs and berry bushes do nothing to it; bubble columns are water; ladders are a thin wall; nether and end portals are driven into and take nothing (neither it nor a rider can change dimension); an end gateway is refused by portal cooldown.
- Riders of a working vehicle: the damage type tag `bentenmod:rustbucket_cabin_keeps_out` (lava, fire, hot floor, cactus, sweet berry bush) is turned away, also for invulnerable riders, and a fire brought aboard stays. `positionRider` thaws them in powder snow, clears the client's own fire, and puts out new fire on the server where no hit reaches the hook (fire damage off, spawn protection).
- Wither roses still wither riders: the rose adds an effect, and stopping it takes Forge's effect event (Fabric has none without a mixin) or stripping the effect afterwards, which flickers and can't tell it from another wither.
- Lily pads (`RustbucketLilies`) are broken with their drop where the boxes touch them, whatever `mobGriefing` says, as a boat does. A driver's client removes them from its own level.
- Server: in water or lava each block of travel costs more, so a modified client gets the same 25% over an honest one as on land; a driver running in fast may lose 0.03 a tick (his game loses 0.04). The floating rise allowance is 0.12 a tick for a rise of 0.1.
- Getting out goes to a dry side, then to the surface of water two or more deep, then the roof. A climb from under water is capped at draft plus bank (2.0).
- Known limits: a water source at the foot of a two-block wall lets a floating vehicle climb it; with fire damage off or in spawn protection the server's fire flag still shows flames on a rider in lava; a move the server refuses can leave the driver's game without a lily pad that is still there.
- Client check: the build 6 entry has the whole list for the vehicle.
- Refactor before build 5 (weapons), as its own change: packet judging (`Claim`, the allowances, `ceiling`, `judge`) in one class; rider shielding, fire and exits in another; weapons later in their own.
- Split done, no behaviour change (branch `t3/124-split`): `RustbucketJudge` (what a driver may claim), `RustbucketCabin` (what reaches riders), `RustbucketExits` (getting out). Next: the rest of build 4, the renderer.

### 2026-12-30: Rustbucket, build 3a of 6, driving on land (#124), branch `t3/124-driving` (on top of `t3/124-riding`)

- `RustbucketDrive.step` (velocity, yaw, throttle, steer, thrust) is the side-neutral tick; `RustbucketEntity.drive` collides it and is what the driver's client and the tests call. Cruise 0.5, thrust 0.8, reverse 0.2 blocks a tick; acceleration 0.02 (0.03 on thrusters), coasting 0.012, braking 0.04; turning 1.5 degrees on the spot up to 4.5 at cruise. Steering is boat-like: left is left in reverse too.
- `getControllingPassenger` is `driver()`, so the driver's client moves it. `move` collides all three boxes and steps up 1.0. It moves first and turns after, and a turn that would swing an end box into something is refused. Cobwebs and the like are ignored, and it makes no step sounds.
- Server checks (`RustbucketAllowance`): travel 1.0 block, rise 1.0 block and turn 5.5 degrees (the drive's 4.5 and headroom) per 50 ms of real time, banked for 10, so a server below 20 TPS doesn't correct an honest client. The clock is injectable (`setClock`). The single-player host isn't judged on travel or rise. `handleMoveVehicle` calls `move` and then `absMoveTo`, which sets the claimed position and yaw, so `absMoveTo` is overridden to judge both and to send the correction itself. Refused: an end box entering a block, a height more than 0.5 from where the server's own `move` ended (through a floor or roof), and a rise with nothing under it within a step (so nothing is climbed on air or on a wall).
- Flying check: `verticalCollisionBelow` is set by anything under any box that would carry it (blocks, another vehicle, a shulker; `noCollision`), and by any claim that drops more than 0.03125, so bridging, standing on a vehicle and falling don't kick the driver. Hovering still counts as floating.
- `velocity` is still the only thing that moves it: `lerpMotion` does nothing.
- Hand-over: the server keeps the last packet's speed and brakes from it. A client that drove has a stale packet position base, so it is sent a teleport packet after it lets go and again at rest. A rider who takes the wheel at speed starts from the followed target, at the last followed speed.
- `lastGround` is recorded while driven too (blocks only). Back from the void it takes a 30 s chunk ticket, moves its riders at once and updates their chunk tracking; without that an unloaded destination stopped ticking it and left the riders behind. Starting to drive clears `adrift`.
- A one-block ledge is climbed also from just above the ground (anything within a step below counts).
- Thrusters: 1.5 energy a tick while the driver sprints going forwards, 0.5 back a tick after 40 idle ticks (plan). Chosen here: once empty they stay out until 15. Build 5's weapons must reset `unusedTicks` when they spend energy.
- Living things in the way are moved sideways while it moves, unhurt, against blocks only; players are given speed. `unshakable` targets are left where they are. With PvP off a player is only shoved where there is ground and no lava or fire along the whole slide; otherwise he stops the vehicle (claims refused; an unmanned one stops rolling).
- Other clients follow through `lerpTo` (`RustbucketFollow`): a packet that repeats the current position or yaw keeps the old target, and the yaw stays wrapped. Boxes turn in the 1/256 steps packets carry; seats turn with the true yaw.
- Tests: in `gametest/RustbucketTestChecks`, the driver has his own copy of the client's vehicle and a fake clock. All synchronous except `rustbucketReturnsToUnloadedGround`, which waits for the chunk.
- Nothing has been seen in a client. The client's own `tickClient` branch is only tested through `follow` and `drive`.
- Client check: the build 6 entry has the whole list for the vehicle.
- Left open: a modified client can do 1.0 block a tick with or without energy, can hold itself up to a block above the ground, and can glide down slowly (more than 0.03125 a tick isn't floating, as for a player in vanilla).
- Next: build 3b. Water (crawl at 25% and float), lava at 4 damage a second (the type is fire immune, so the vehicle applies it), falls over 8 blocks hurting the vehicle and never the riders, the client holding still when a box touches an unloaded chunk, and tall forms' feet reaching about 0.3 below the base. Today water and lava drive like land. Floating will need the server to allow a rise in water, which it now refuses without ground within a step. Don't use vanilla `fallDistance` for the vehicle: `move` clips before `super.move`, so vanilla never sees a landing and a driven vehicle only adds to it; ten one-block drops would read as a ten-block fall.

### 2026-12-30: Rustbucket, build 2 of 6, riding (#124), branch `t3/124-riding` (on top of `t3/124-parked`)

- Right-click to get in, sneak to get out. Four seats (`entity/rustbucket/RustbucketSeats`), eyes 2.25 above the base for every form, only Way Big (over 3.0 tall or 1.7 wide) is refused or put out. Players only, also against `/ride`.
- The wheel is synced as an entity id (`driver()`), so both sides agree without knowing who is an operator. The driver's seat is kept for someone who may drive: at most three riders who may not.
- Shielding: `RustbucketEntity.shields`, from `DamageHooks.allowsDamage(victim, source, amount)` on both loaders, so both pass on the hit before difficulty scaling. Blows, projectiles, blasts and lightning go to the vehicle; damage with no attacker, from another rider, or bypassing invulnerability does not.
- Logout: `hasExactlyOnePlayerPassenger` is false and riders get out before they are saved (Forge logout event, Fabric `PlayerListMixin`, and server stopping on both). Fabric's `DISCONNECT` can run on the network thread, so it isn't used.
- Boarding calls `cancelOngoing`; `OmnitrixPowerService.use` refuses from a seat. Transforming there skips the room check.
- Review fixes: getting out goes by a side with footing, then the roof, then the vehicle's own floor inside its boxes (he walks out; vanilla lets an entity leave a box it starts in), so never into blocks. Hits redirected from a rider are paced per attacker as a player's invulnerability frames would (10 ticks), the blast that wrecks it still misses the riders, and fire lit by a shielded hit is put out. Switching sharing off puts guests out, and the owner boarding a full vehicle puts out the last guest. Fabric now asks `DamageHooks.allowsDamage(victim, source, amount)` from `Player.hurt`, as Forge does, and its `ALLOW_DAMAGE` skips players.
- For build 3: `getControllingPassenger` is not overridden yet (override it with `driver()`), the vehicle still settles by itself with riders aboard, and tall forms' feet reach about 0.3 below the base, so check fire and lava there.
- For build 6: must be solved before 2.3.0 ships. A guest in a locked vehicle can't open their own inventory while seated (E key): the client sends the key to the vehicle, because `MultiPlayerGameMode.isServerControlledInventory` decides from the `HasCustomInventoryScreen` interface alone, and the server then refuses.
- Tests: 25 more in `gametest/RustbucketTestChecks`. Nothing has been seen in a client.
- Next: build 3, driving.

### 2026-12-30: Rustbucket, build 1 of 6, the parked vehicle (#124), branch `t3/124-parked`

- `entity/rustbucket/`: `RustbucketEntity` (plain `Entity`), `RustbucketPartEntity` (front and rear) and `RustbucketBoxes` (the three boxes, no level access). `core/item/RustbucketItem` parks it.
- Health 200, wreck until repaired to 50 (iron ingot, 20 each), 54-slot storage, energy and missile pod saved and synced for build 5, owner and Plumber Badge sharing, packing by sneak-hit with an empty hand, return from the void.
- Operators (permission level 2) may do whatever the owner may; creative mode alone does not count. A summoned vehicle has no owner, so only they can use it.
- Out of reach until build 6: no recipe, hidden from the creative tab (`BenTenModItemGroup.hiddenItems`) and from the wiki (`UNRELEASED_ITEMS` in `tools/wiki/build.py`). Both are to be removed then. No CHANGELOG entry yet.
- Back from the void with no ground under it, it hangs in place until it has ground again (`adrift`).
- Review fixes: only the vehicle's own `velocity` field moves it (build 2 drives through that, not `deltaMovement`), the boxes use the packet's yaw, a piercing arrow counts once, the last ground is kept per dimension, and creative mode or Weakness no longer changes who can use or pack it.
- For build 3: the entity type is fire immune, so lava damage has to be applied by the vehicle itself. `move` collides all three boxes, without stepping.
- For build 2: parts must stop being pickable for a rider of their vehicle, and `hasExactlyOnePlayerPassenger` isn't overridden yet (`/ride` is the only way on).
- Tests: `gametest/RustbucketTestChecks` (21, each in its own batch). Invisible in game (`NoopRenderer` until build 4) and nothing has been seen in a client.
- Next: build 2, riding.

### 2026-12-30: second powers, build C of three (#164), branch `t3/164-rest`

- Crystal Wall (Diamondhead), Scent Track (Wildmutt), Scare (Ghostfreak), Take Over (Upgrade) and Recall (Ditto). Every alien now has two powers; a GameTest checks it.
- `omnitrix/CrystalWall`, `SenseMoves` and `TakeOver`. The `crystal_wall` block has no item; it removes itself by scheduled tick, with a random tick as the fallback if that tick is lost.
- A taken-over mob is only held in the running `LastingPower` (never on the entity or on disk), and `TakeOver` steers it through its target and navigation. It can't hurt its owner through `DamageHooks.allowsDamage` and counts as protected from his powers. A taken drone still counts towards Vilgax's drone cap and is removed with him.
- What may be taken is the entity type tag `bentenmod:controllable_machines` (Vilgax drone, iron golem). The golem is taken despite its knockback resistance; only the `unshakable` tag blocks it.
- An arrow or throwable he launches while Slip Past or Climb and Hide runs now ends it when it hits.
- Clips: `crystal_wall`, `scent_track`, `scare`, `take_over`, `recall_clones`. Ghostfreak's model has no tentacles, so Scare is pose only.
- `./gradlew build` and both GameTest suites pass (Forge 318, Fabric 307).
- Scare's flight: each search draws 10 spots, paths to the furthest (two tries at most) and keeps a path that is still taking the mob away, looking again every 10 ticks. It replaced one random spot every 20 ticks, which left mobs shuffling (CI: 2 of 48 Forge runs). 1000 timed flights: 21 under +2 blocks before, 0 after. `scareSendsMobsRunning` still draws random spots, so a rare failure can't be ruled out.
- Review and CI fixes, same day: target goals are switched off (`MobTargets`) while a mob is taken over or scared, since `setTarget(null)` doesn't clear what a running goal remembers; power effects are given and taken back through `LentEffect`; a taken drone strikes as soon as it is in reach. Fabric CI failures were the drone never getting its first hit in time (its player, left in the level, then failed three other tests) and `diagonGivesUpWithNobodyNear` letting its arena's chunks stop ticking. GameTest players and `GameTestChecks.spawn` mobs are now removed when a test ends, failed or not.
- Nothing has been seen in a client: clips, the wall's see-through texture on either loader, particles, sounds.

### 2026-12-30: second powers, build B of three (#164), branch `t3/164-moves`

- Leap (Blitzwolfer), Dive (Stinkfly), Shell Guard (Cannonbolt), Climb and Hide (Grey Matter), Slip Past (Snare-oh) and Magnetic Pull (Frankenstrike). Build C (Diamondhead, Wildmutt, Ghostfreak, Upgrade, Ditto) follows.
- `OmnitrixSnapshot.secondPowerUntil` tells the client a second power is running (Forge protocol 8). The client does the moving: `omnitrix/WallClimbing` and `client/alien/SecondPowerClientEffects` (holds Cannonbolt still). A `LastingPower` that returns true from `announced()` is synced when it starts and when it ends early.
- `omnitrix/DamageHooks` is what both loaders call for damage: `allowsDamage` before a hit (Forge `LivingAttackEvent`, Fabric `ALLOW_DAMAGE`), `onHurt` for accepted hits, `passesThrough` for projectiles (Forge `ProjectileImpactEvent`, Fabric `ProjectilePassMixin`). Melee means mob_attack, mob_attack_no_aggro, player_attack and sting.
- Magnetic Pull moves iron golems and `war_machines` despite their knockback resistance; only the `unshakable` tag stops it. Mob metal is the new item tag `bentenmod:magnetic`.
- Ending an open shell by pressing B again is told apart from a held key on the server: a request within 5 ticks of the last one counts as held.
- Server code during Forge's player tick sees the player one step ahead of the client, so the leap reads `xo/yo/zo` (where the client last said it is). Dive still uses the simulated position, so on Forge its burst can come up to a block early.
- Forge has no hook to skip a hit that also works on 47.1 and NeoForge: `onProjectileImpact` cancels and holds the projectile short of a block behind the player. `setImpactResult` and `AddLayers.getPlayerSkin` are newer than Forge 47.1 and must not be used. `-Pforge_version=47.1.0` on `:forge:runGameTestServer` checks the mod against the oldest Forge it accepts.
- GameTests: `GameTestChecks.awaitTicking` waits for chunks to tick (`prepareArena`, `spawn`, the second-power arenas and the rift arrival use it). A failed test can leave its players in the level, which then fails later tests (rift loot count, Diagon tentacles).
- Nothing has been seen in a client: climbing, the leap and dive under real movement, the shell's stillness, the HUD line, clips, particles and sounds.

### 2026-12-30: second powers, build A of three (#164), branch `t3/164-strikes`

- Flame Jet (Heatblast), Tail Sweep (Ripjaws), Stomp (Way Big), Ice Beam (Eye Guy), Seed Bombs (Wildvine) and Tornado Spin (XLR8). Builds B (movement and defence) and C (the rest) follow.
- Lasting powers: `omnitrix/LastingPowers` holds at most one per player, steps it from `OmnitrixPowerService.tick` and ends it exactly once; `cancelOngoing` (now also called on a dimension change) and `forget` cut it short. `end(player, release)` has `release` false on death, logout or another level. A blow that waits for its clip uses `LastingPowers.after`. Every loop over several targets in a step goes through `LastingPowers.whileRunning`: a hit can hurt back and end the power in the middle of it. A thrown seed is not a running power.
- `PowerTargets`: `unshakable` (entity type tag `bentenmod:unshakable`, or knockback resistance 1 or more), `hit` and `shove`. New powers should damage and move through these, and measure range to the nearest point of a box. `shove` blends with the target's own motion by its knockback resistance.
- Flame jet follows the crosshair while it runs. All but the tornado land a few ticks after the key so the clip can wind up; a revert in that time cancels the blow and keeps the cooldown spent.
- GameTests are in `gametest/SecondPowerTestChecks`, each in its own batch high above the grid. A multi-hit test starts stepping one tick after the press (`thenIdle(1)`), as in play, or a hit 10 ticks later is refused.
- `./gradlew build` and both GameTest suites pass (Forge 293, Fabric 282).
- Nothing has been seen in a client: clips, particles (above all the stomp's ring at Way Big's size), sounds, screen shake, the thrown seeds.

### 2026-12-30: a flat test world for Forge (#182, PR #190), branch `t3/182-terrain`

- Forge's GameTests ran in a normal world with a random seed that was kept between runs, so terrain and leftovers got into the tests. `runGameTestServer` now makes a new flat world each time (`forge/build.gradle`), like Fabric's.
- Three of about 40 Forge runs on GitHub ended after about 35 seconds with no test result. If it happens again, the temporary workflow has to print the end of the log: that is where the cause will be.

### 2026-12-30: Plumber NPC and missions (#123, PR #189), branch `t3/123-missions`

- Branched from `t3/122-fight`. `PlumberEntity` (one per wrecked outpost, adopted once for old outposts), 8 JSON missions (`data/bentenmod/missions`, [data-missions.md](data-missions.md)), vanilla-menu mission screen (no new packets), per-player progress in `MissionSavedData`, `plumber_data_core`, two story advancements, guide page, wiki page.
- An old outpost gets no Plumber if its chest is gone or its floor mostly removed. A killed Plumber is not replaced.
- No DNA reward: the only DNA item is the Diagon boss drop.
- An independent review found ten problems, all fixed: air in a mission file hung the server, a second chest brought another Plumber, helpers got no credit unless the killer had the mission too, and smaller ones. Each count is now saved with a key for its objective, so a changed mission file resets it.
- Verified: `build`, Forge 277 and Fabric 266 GameTests, `test_motion.py`. Fabric's test server loads no custom dimensions, so `missionVisitDimension` is Forge only.
- Nothing has been seen in a client: screen, renderer, animations. Previews were rendered with `tools/alien-gen`.

### 2026-12-30: the whole Diagon fight (#122), last part on branch `t3/122-fight`, uncommitted

- Parts, in order: rift, key and travel (#183); Heart Shrine, Lucubra and Esoterica (#184); hit box parts and the tentacle (#185); Diagon's body, shapes and damage rules (#186); his attacks (`t3/122-attacks`); and this part: spawning, resets, death, reward, story step, guide, wiki and docs.
- Fight rules are all in `rift/RiftFight`. A new fight starts when the first player enters an empty rift, or when the boss has been missing from a loaded arena for 100 ticks. It is won at the end of his death clip: one Celestialsapien DNA per non-spectator player at the centre, a second exit gate 60 ticks later, `story/defeat_diagon`.
- Loot is owed from the killing blow (`RiftSavedData.unpaidLoot`, which never shrinks), so a stop or an abandoned death still pays once: at the centre if the fight was won, else on the arrival platform when the next fight starts. The level is saved before the debt is cleared; at a fight start that save waits for unloaded chunks (`flush`).
- Limit: a hard crash in the moment between that level save and the data save could pay twice. After a win the save at the centre doesn't wait for the disk, so a hard crash right after it could still lose the drop.
- On Peaceful a due fight is put off (`RiftSavedData.putOff`, state `IDLE`) and starts 100 ticks after the difficulty goes up with a player in the rift. Diagon can't be hurt on Peaceful, or by anything living more than 40 blocks (3D) from the arena centre.
- `build`, data run, both GameTest suites (Forge 249, Fabric 239) and the wiki build and link check pass. `tentacleSlamHitsOnlyItsStrip` (Forge) and `zsSkayrBoltLeavesOnlyAfterWindUp` (Fabric) each failed once and passed on the next run.
- Nothing of the Diagon fight has been seen in a client on either loader. To check there: the rift and both gates, both shapes and every attack, tentacles, minions, the boss bar, the death clip, the DNA drop, the lines, the advancement and the three guide pages (text must fit).
- Next in 2.3.0: #123, #164, #124, #128, #182.

### 2026-12-30: hit box parts and Diagon's tentacle (#122), branch `t3/122-tentacles`

- `entity/part` is the mod's own multipart system ([hitbox-parts.md](hitbox-parts.md)); `diagon_tentacle` uses it. Its boxes and clips both come from `data/bentenmod/diagon_tentacle/arc.json`, checked by `tools/alien-gen/test_motion.py`.
- Follow-up (uncommitted on top of `099c2667`): player powers reach parts through `entity/part/PartSearch`, the stuck bonus applies to any box, the Null Void leaves `RiftMob`s alone, and the texture is a palette PNG (415 KB; `Model.palette`).
- `build`, both GameTest suites (Forge 212, Fabric 203) and `test_motion.py` pass. `riftLeaveFallsBackSafely` failed ("landed inside blocks") in 2 of 7 Forge runs. Not yet seen in a client on either loader.
- Next: Diagon drives the tentacles with `setControlled(true)`, `isFree()`, `startSlam`, `submerge()` and `setOnSevered` (hooks aren't saved, so set them again after a reload).

### 2026-12-30: Diagon fight mobs (#122), branch `t3/122-minions`, uncommitted

- Heart Shrine, Lucubra and Esoterica (entities, models, clips, renderers, loot, eggs, GameTests); shared `rift/RiftMob` for fight ids. The boss is next; he reads `HeartShrineEntity.isBeating()`.
- Build passes; GameTests: Forge 198/198, Fabric 189/189. `sixSixCirclesThenAttacks` failed once in three Forge runs after the last test fix. No `runClient` pass yet.

### 2026-12-30: Ben 10 research (#177), branch `t3/177-ben10-research`

- `docs/research/` covers every series: aliens, watches, villains, world, and `mod-notes.md` with suggestions for 2.3.0 to 5.1.0. Facts come from the Ben 10 Wiki through its API, not from rewatching episodes.
- `mod-notes.md` lists where the roadmap differs from the shows (for example, Alien X's third mind is Ben). The roadmap itself is unchanged: the user decides.

### 2026-12-30: build update (#175, PR #176), branch `t3/175-build-update`

- Gradle 9.9.4 on JDK 25, Loom 1.20.2, ModDevGradle 2.0.152, Forge 47.4.32, Loader 0.20.1, Fabric API 0.92.13, GeckoLib 4.8.6. The mod stays on Java 17. Configuration cache, build cache and parallel builds are on.
- Checked on GitHub: data run without a diff, build, Fabric 156/156, Forge 161/161 on the second try (the first hit the flaky SixSix test, #172). The jars hold the same files as 2.2.0. Fabric mixins no longer use a refmap: the names are remapped in the classes, and all 21 targets were checked in the built jar.
- Not started in a client with the new versions yet. No local build finished: the Mac ran out of memory, so heavy runs go through temporary `ci/verify-*` branches.

### 2026-12-27: release 2.2.0 (#170), branch `release/2.2.0`

- Version 2.2.0, changelog date, roadmap rows (2.2.0 released, 2.3.0 in progress).
- Checked on the release commit: data run gives no diff, build, Forge 161/161, Fabric 156/156, wiki links.
- Both files uploaded to CurseForge, tag `v1.20.1-2.2.0` pushed. `main` gets the same code through #173, which is left for the user to merge (merge commit, not squash). `main` requires the `build` check, so `gradle.yml` runs on PRs into `main` too.
- To start both clients on GitHub again: branch `ci/client-check-2.2.0` has the workflow and script. It runs on a push to any `ci/client-check-*` branch and is not merged.
- The in-game checklists in #121, #131-#134, #138, #140, #141 and #163 are still open: nobody has ticked them off. The lag after a death (#163) was never explained; only the lost clicks were fixed.
- Both clients were started on a GitHub Linux runner with a virtual screen (temporary branch, not merged): join a world, wear the Omnitrix, open the dial, transform into Heatblast, creative inventory, summon Vilgax. No crashes. Local clients can't start while the Mac's screen is locked.
- That run also showed `vilgaxMeleeCancelsWhenTargetLeavesReach` failing on Linux every time: the golem lands in a neighbouring Vilgax test and gets hit by that Vilgax. The Vilgax tests now ignore damage from other tests' mobs. `sixsixCirclesThenAttacks` failed in 2 of 18 Linux runs, cause not found (#172).
- The primary worktree lost its `.gradle` (cache and `gradle-locked.sh`) when it was recreated. `alien-animations/.gradle/user-home` is the cache now.

### 2026-12-27: dial memory and CI branches, branch `t3/168-dial-memory`

- The dial opens on the last alien picked (`OmnitrixDialScreen.lastPicked`, kept until the game closes).
- CodeQL and "Java CI with Gradle" now run on `1.20.1`; they only ran on `main`.

### 2026-12-27: release polish (#166), branch `t3/166-release-polish`

- Carries the three commits that missed #165. Kraab is named Kraab (id still `crab`) and follows `BountyHunt.isFairGame`: not in Creative or Spectator, not with `doMobSpawning` off. Armour names use title case.
- GameTests: each loader's test world is now `build/gametest/world` and is deleted before every run. Forge used to keep `forge/run/world`, so the mobs of one failed run failed the next few. `spawn` in `GameTestChecks` waits until the mob's chunk is loaded. `sixsixCirclesThenAttacks` gets 240 ticks.
- Checked: Forge 161/161 six times and Fabric 156/156 eight times in a row, wiki build and links. Not seen in game.

### 2026-12-27: dial access, HUD hint and dial sections (#163), branch `t3/163-dial-access`

- User's playtest: after a death, right-clicking was laggy and the dial did not open. PRs #158, #159 and #161 are merged into `1.20.1` (the user asked for it).
- `client/omnitrix/DialAccess` replaces the copy in each loader's client class. The use key is reported from inside `startUseItem` (Forge `InteractionKeyMappingTriggered`, Fabric `UseKeyMixin`), because sampling `isDown` at the end of a tick lost quick clicks in slow frames. Right-click works on air only, with both hands empty, and only while human: a first version also took plain blocks, but beds, chiseled bookshelves and flower pots give the client no sign that they used the click. G is the main way in. Queued G presses open the dial once.
- `AlienPanelHud` shows the dial key and recharge while human, in full for 5 seconds after joining, respawning or reverting.
- `omnitrix/DialSections`: ten aliens per section, fixed order (also the icon atlas order). Add new aliens at the end of `ORDER`.
- Second powers for the other 17 aliens are #164, planned for 2.3.0. The slot, key and HUD line already exist.
- An Opus review of #162 and #163 found six defects, all fixed: shots aimed at a mob's feet (`rayEntity`), crystal shards drew a glow layer with no glowmask (likely black), item clicks could open the dial, shards lost ally protection after a reload (now `noSave`, protection from the owner), burning and poison ignored PvP rules, and attack clips could freeze after changing server.
- `CHANGELOG.md` has its 2.2.0 entry (Unreleased). Left before release: the in-game pass on both loaders, merging the #166 PR, the release PR (version, dates, roadmap), then the user's go to publish.
- Checked: build, GameTests Forge 160/160 and Fabric 155/155, hook points in both client jars. **Not reproduced or seen in game**: the Mac was locked. The cause of the lag itself was not found; the server log shows no overload after the death.

### 2026-12-27: alien shooting and animation (#162), merged into `t3/2.2.0-test`

- User's playtest: Diamondhead shot arrows, and the aliens looked stiff next to the mobs.
- `CrystalShardEntity` replaces the arrows (same 10 damage). `aimFrom` in `OmnitrixPowerService` starts shots at the hand or mouth and converges on the crosshair. Stinkfly now spits slime instead of llama spit.
- `tools/alien-gen/joints.py` adds pelvis, elbows, knees and ankles; `alien_clips.py` holds every alien clip. `test_motion.py` now checks the aliens too.
- Client: `AlienMovementController`, `AlienActionController`, `AlienPlayerGeoModel`. Root cause of the stiffness: alien poses only updated 20 times a second (`getTick` lacked the partial tick) and heads never turned.
- Checked: Forge 158/158, Fabric 153/153, `test_motion.py` 34 models, and a headless run of the real controllers for all 18 aliens. **Not seen in game**: the Mac was locked.

### 2026-12-27: aliens batch 2 (#119), creative tab (#160) and review fixes, branch `t3/2.2.0-test`

- Way Big (2.4 x 8.0, `omnitrix/GiantForm`: room check, step height, 6 blocks more reach, camera), Blitzwolfer, Snare-oh, Frankenstrike. Built by Sonnet, merged here.
- Fabric now applies alien hitboxes (it never did before).
- Creative tab order lives in `BenTenModItemGroup.sortedItems()`. The GameTest `creativeTabListsEveryItemOnce` fails when a new item has no place.
- An Opus review found no blockers and 8 other defects, all fixed: any form taller or wider than the player is refused where it doesn't fit; client hitbox after a dimension change; Fabric reach for `handleUseItemOn` and `Item.getPlayerPOVHitResult`; Way Big in boats; secondary Cosmic Ray; SixSix's speed (`getFlyingSpeed`), targets in another dimension, missile blast through walls.
- Checked: GameTests Forge 157/157 and Fabric 152/152, `test_motion.py`, wiki build and links. `dittoSplitSpawnsClonesThatExpire` failed once on Fabric and then passed three times in a row; its message now says where the clones were.
- Known: containers more than 8 blocks from Way Big's feet close at once (vanilla rule, both loaders).

### 2026-12-27: SixSix (#135 part 4), branch `t3/135-sixsix`

- `entity/SixSixEntity`: 90 health, 8 armour, purple boss bar. He always flies: `CircleTargetGoal` keeps him 8 blocks out and 3.5 up. Attacks: `BLADES` (12 + 14 ticks; the dive direction is fixed at the strike) and `MISSILES` (16 + 20 ticks; three pairs, 3 ticks apart). Gravity comes back in `die`, so the body drops.
- `entity/SixSixMissileEntity`: turns by a limited amount each tick, 6 damage within 1.8 blocks, never breaks blocks. Has its own generated model.
- `omnitrix/BountyHunt`: called each player tick by both loaders. First hunt 1 to 2 days after equipping, then every 4 to 7 days. Needs open sky, Survival, `doMobSpawning` and a non-peaceful difficulty. The date is saved as `sixsix_hunt_at`. He has no biome spawns.
- He targets only players who wear the watch, plus anyone who hits him. Guaranteed drop: `sixsix_wrist_blade` (diamond tier, 6 damage, faster than a sword).
- Checked: `test_motion.py` OK, contact sheets of every clip, build, GameTests Forge 145/145 and Fabric 139/139, wiki build and links. Not checked: in game (look, flight feel, difficulty, sounds).

### 2026-12-27: transformation cut-in (#121), branch `t3/121-transform-cut-in`

- Picking an alien from human form plays 15 ticks of cut-in before the request goes to the server: the watch arm rises, the dial pops up, the other hand slams it, and the flash lands on the slam. A fresh press of sneak or attack skips it. Switching between aliens doesn't play it.
- `omnitrix/TransformCutIn` is the timeline (no client classes, GameTested); `client/omnitrix/TransformCutInView` draws it. Hooks: Forge `RenderHandEvent` and a custom `ArmPose`; Fabric `ItemInHandRendererMixin` and `HumanoidModelMixin`.
- Only the transforming player sees it. Others still see the burst and the morph, because the cut-in never reaches the server (the issue asks for client-side).
- **Checks:** build and GameTests pass (Forge 138, Fabric 132). The poses were tuned in an offline render of the same maths. No in-game look yet.

### 2026-12-26: realistic motion for Vilgax and every mob (#133), branch `t3/133-animation-realism`

- **Why it looked wrong:** the generator's preview mirrored yaw and roll compared with GeckoLib, so poses came out backwards in game. Walk clips also jumped when the speed changed, feet slid, strikes landed after the damage tick, a `hurt` clip cut attacks off, and nothing looked at its target.
- **Clips:** all 13 creatures rebuilt in `tools/alien-gen/clips.py` on `motion.py` (planted feet through IK, weight shift, follow-through). `review.py` draws contact sheets, `test_motion.py` checks the exported JSON. The sign rule and the controllers are in `docs/assets.md`, "Creature motion".
- **Models:** ten creatures were re-rigged (extra joints; Kraab's legs no longer fold inwards). Textures changed only for the Forever Knight, the prisoner and the cow.
- **Java:** `entity/animation/` has `EntityClockController` (each mob runs on its own time, because GeckoLib's shared clock froze or skipped clips after a pause), `LocomotionController`, `ActionController` and `DeathCollapse`. `CreatureGeoModel` adds head tracking, lean and flinch; `CollapsingRenderer` replaces vanilla's tip-over for Vilgax, the Techadon, the knight, the warden and the prisoner.
- **Behaviour change:** those five leave a body for 1.5 to 2 seconds, which can't be hit. No mob finishes an attack after dying any more. The cow has a `gallop` clip for when it panics.
- **Same sign mistake elsewhere:** every alien's transformation flourish (arms went through the body), Four Arms' guard and clap, and the wiki's 3D viewer.
- **Mutant bat (user, 2026-12-27):** spawns in every overworld cave (8 or more blocks below the surface), and still on the surface of dark forests and old-growth taigas. Not in the deep dark or mushroom fields. `MutantBatSpawns.livesAt` decides; the biome modifier now uses `#minecraft:is_overworld`.
- **Checks:** `./gradlew build` passes; GameTests Forge 137, Fabric 131, all passing (three new ones: a killed Vilgax or Kraab does not land its attack, and Vilgax's body lasts for his collapse); `test_motion.py`, wiki build and links OK. A fresh Opus review found nine issues, all fixed and rechecked. No in-game look yet.

### 2026-12-09: Animo's mutants (#135 part 3), branch `t3/135-animo-mutants` (built on `t3/135-techadon`)

- Two entities, both `Monster` + GeckoLib, models/textures/glow masks/clips from `tools/alien-gen` (`creatures.py` `mutant_frog`, `mutant_bat`; `export_creatures.py`). Both wear Animo's cyan tech (headset and implant) and have glowing eyes.
- `mutant_frog` (`MutantFrogEntity`), 1.2 x 1.0, 24 health, speed 0.24, 6 attack damage. Walking is hops (a push-off every 12 ticks, matching the 0.6 s `hop` clip; the clip speed follows the walk speed). `AttackKind`: LEAP 12 ticks wind-up (crouch) + 22 recovery: on tick 12 it launches toward a target 3-8 blocks away, aiming 1 block short of it, and when it lands within about 2.9 blocks it deals the 6 damage (`doHurtTarget`). TONGUE 10 + 12: on tick 10, within 5.5 blocks, 4 damage and a pull toward the frog (the tongue bone is scaled along Z in the clip). Cooldowns 60 (leap) and 50 (tongue).
- `mutant_bat` (`MutantBatEntity`), 1.0 x 0.9, 16 health, speed 0.4, flying speed 0.8, 5 attack damage. Flying setup copied from the Lepidopterran (`FlyingMoveControl`, `FlyingPathNavigation`, no gravity). `AttackKind`: SWOOP 10 + 12: hovers, on tick 10 dives at the target and deals 5 if it comes in reach within 8 ticks. SCREECH 14 + 14: on tick 14 every player within 6 blocks gets Slowness I for 60 ticks, with a sonic boom and rings of cloud particles. Cooldowns 40 (swoop) and 140 (screech).
- Spawns: frog in swamp and mangrove swamp, weight 5, groups 1-2; bat in dark forest, old-growth pine and spruce taiga, lush caves and dripstone caves, weight 4, groups 1-3 (the deep dark is not listed). Both `Monster.checkMonsterSpawnRules` (night or dark), ON_GROUND. Forge: generated `add_mutant_frog_spawns` and `add_mutant_bat_spawns`; Fabric: `BiomeModifications` in `BenTenModFabric`.
- Loot: frog slime balls 0-2 (looting) and `animo_mutagen` at 8% (+3% a looting level); bat leather 0-1 and `animo_mutagen` at 6%. New item `animo_mutagen` (glowing vial, icon from `tools/item-icons/animo_mutagen.py`), spawn eggs, lang, Field Guide chapter `animos_mutants`, two wiki sections on the Bosses page (`render_animos_mutants`).
- Ten GameTests on both loaders: `mutantFrogHasAttributes`, `mutantFrogLeapHurtsOnlyAfterWindUp`, `mutantFrogTongueHurtsOnlyAfterWindUp`, `mutantFrogLootDrops`, `mutantFrogSpawnRulesAreRegistered`, `mutantBatHasAttributes`, `mutantBatSwoopHurtsOnlyAfterWindUp`, `mutantBatScreechSlowsOnlyAfterWindUp`, `mutantBatLootDrops`, `mutantBatSpawnRulesAreRegistered`. The bat is also in `flyingMobsCanFly`.
- Gotchas: a `noAI` mob does not move at all (its velocity is never applied), so the leap test lets the frog keep its AI (the wind-up stops its navigation anyway). The screech test adds a `helper.makeMockPlayer()` to the level so `getEntitiesOfClass(Player.class, ...)` finds it.
- Not verified: `runClient` on each loader (model, hop and wing timing, the tongue length against real distances, the sonic particles), a real night spawn, how the hop impulse feels on slopes and in water.

### 2026-12-09: Techadon robot (#135 part 2), branch `t3/135-techadon` (built on `t3/135-forever-knights`)

- Entity `techadon` (`TechadonEntity extends Monster`, GeckoLib), 1.4 x 3.2, 120 health, 10 armour, 0.9 knockback resistance, speed 0.2, 10 attack damage attribute. Boss bar (`ServerBossEvent`, white, notched) like Kraab. Model, texture, glow mask (visor, cannon muzzle, charge cube) and clips (`idle`, `walk`, `cannon`, `stomp`, `hurt`) come from `tools/alien-gen` (`creatures.techadon`, `export_creatures.techadon`). No death clip: a mob only lives 20 ticks after dying.
- `AttackKind` state machine: CANNON 16 ticks wind-up + 12 recovery (charge particles during the wind-up; on tick 16 a `CrabBoltEntity` with base damage 8 at speed 1.0 leaves the muzzle, only if the target is within 24 blocks and in line of sight), STOMP 14 + 12 (on tick 14 the target and any player within 3.5 blocks take 10 damage and knockback 1.4, with block-crack particles). Attacks are started from `tick()` (stomp within 4 blocks, 50 tick cooldown; cannon between 5 and 24 blocks, 70 tick cooldown); the melee goal only walks the robot to its target.
- Spawns (`TechadonSpawns`): Overworld desert and the three badlands, weight 1, single, `Monster.checkMonsterSpawnRules` (night or dark); Null Void through `worldgen/biome/null_void.json` at weight 1, same placement but `checkAnyLightMonsterSpawnRules` there. Wrecked Plumber outposts are a Null Void feature (`bentenmod:plumber_outpost`), so the Null Void entry covers them; no Overworld structure spawn. Forge: generated `add_techadon_spawns` modifier; Fabric: `BiomeModifications`.
- Loot: a guaranteed `techadon_core` (new item, 16x16 icon from `tools/item-icons/techadon_core.py`), 1-3 iron ingots (looting), Taydenite at 30%. Spawn egg, lang, Field Guide chapter `techadon`, a Techadon section on the wiki Bosses page (`render_techadon`).
- Five GameTests on both loaders: `techadonHasAttributes`, `techadonCannonFiresOnlyAfterWindUp`, `techadonStompHurtsOnlyAfterWindUp`, `techadonLootAlwaysDropsCore`, `techadonSpawnRulesAreRegistered`.
- Known: `tools/wiki/check_links.py` fails on `bentenmod:forever_knight` (the Forever Knight wiki section from #154 is not in `build.py`); not caused by this branch.
- Not verified: `runClient` on each loader (model, muzzle charge scale, clip timing), a real night spawn, the boss bar, the cannon's muzzle position against the raised arm.

### 2026-12-09: Forever Knights (#135 part 1), branch `t3/135-forever-knights`

- Entity `forever_knight` (`ForeverKnightEntity extends Monster`, GeckoLib), 0.6 x 1.95, 30 health, 4 armour, speed 0.23, 6 damage. Model, texture, glow mask and clips (`idle`, `walk`, `run`, `slash`, `block`, `hurt`) come from `tools/alien-gen` (`creatures.py`, `export_creatures.py`).
- `AttackKind` state machine: SLASH 10 ticks wind-up + 10 recovery (damage lands on tick 10 if the target is still in reach), BLOCK 30 ticks with no recovery. While the shield is up (`isShieldUp()`, not `isBlocking()`, which vanilla reads), frontal melee and projectile damage is multiplied by 0.4 in `hurt`; a 100-tick cooldown follows each block. A knight starts a block at random (1 in 30 ticks) when a target is within 6 blocks and it is free.
- Patrol: the first knight of a spawn group leads (`PatrolGroup` spawn data); the others follow it (`FollowLeaderGoal`) when they have no target.
- Spawns: `ForeverKnightSpawns` (plains, forest, birch forest, dark forest; weight 6; groups 2-3; `Monster.checkMonsterSpawnRules`, so night or darkness only). Forge: generated `add_forever_knight_spawns` modifier. Fabric: `BiomeModifications` in `BenTenModFabric`.
- Loot (`ModEntityLootTables`): 0-2 iron nuggets (looting), an iron ingot at 30%, `forever_knight_sword` at 5% (looting +2% a level). The sword is an iron-tier `SwordItem` (-2.2 attack speed), 16x16 texture from `tools/item-icons/forever_knight_source.py` plus `tools.py --only forever_knight_sword`.
- Spawn egg, lang, a Field Guide chapter `forever_knights`, a wiki section on the Bosses page. Five GameTests on both loaders: `foreverKnightHasAttributes`, `foreverKnightSlashesOnlyAfterWindUp`, `foreverKnightBlockCutsFrontalDamage`, `foreverKnightLootDropsIron`, `foreverKnightSpawnRulesAreRegistered`.
- Gotcha (solved 2026-12-09): the duplicated lines in `OmnitrixTriggers`, `IPlatformHelper` and both `*PlatformHelper` files were not Spotless. A leftover helper script named `platform.py` in the shared session scratchpad shadowed Python's `platform` module, so any scratchpad script that imported numpy or Pillow re-ran it and re-inserted `registerCriterion` into the current worktree. Never name helper scripts after standard modules, and run scratchpad Python with `-I`.
- Not verified: `runClient` on each loader (model, animation timing, shield pose), a real night spawn, the guard-start frequency. The block pose tilts the shield across the chest; check it in game.

### 2026-12-09: Omnitrix cow (#134), branch `t3/134-omnitrix-cow`

- Entity `omnitrix_cow` (`OmnitrixCowEntity extends Cow`, GeckoLib), so bucket milking and wheat breeding are vanilla; `getBreedOffspring` gives an Omnitrix calf. Type is `CREATURE`, 0.9 x 1.4. Random `GrazeGoal` (about 1 in 1000 ticks, only on dirt-tag blocks) stops it and plays the `graze` clip. Model, texture and clips (`idle`, `walk`, `graze`) come from `creatures.py` / `export_creatures.py` (`omnitrix_cow`): black hide, noise-driven green patches, an Omnitrix hourglass plate on each flank, glowing green eyes. Renderer `OmnitrixCowRenderer` (calves drawn at half size) is registered in both client entry points.
- Loot (Forge data run): Omnitrix Apple 0-2 plus looting, Enchanted Omnitrix Apple 1% (+1% per looting level), leather and beef like a cow.
- Spawns: `OmnitrixCowSpawns` holds the biomes (plains, sunflower plains, meadow), weight 4, groups 2-3. Forge: generated `forge:add_spawns` biome modifier `add_omnitrix_cow_spawns`. Fabric: `BiomeModifications.addSpawn` in `BenTenModFabric.addOres`. Spawn placement (on ground, `Animal.checkAnimalSpawnRules`) registers through `BenTenMod.registerSpawnPlacements` with a small registrar interface: Forge via `SpawnPlacementRegisterEvent`, Fabric via `SpawnPlacements.register` (public there), so no new `IPlatformHelper` method.
- Spawn egg (black and green) in the creative tab, lang, a new Field Guide chapter `omnitrix_cow`, and an "Omnitrix Cow" section on the wiki Bosses page (read from the loot table and biome modifier JSON).
- GameTests on both loaders: `omnitrixCowHasAttributes`, `omnitrixCowLootDropsApples`, `omnitrixCowSpawnRulesAreRegistered` (placement type and heightmap, stone floor refused, spawner entry with weight and group size in the three biomes, absent in desert). Forge 105 and Fabric 99 tests pass.
- Not verified: how the model, texture and the three clips look and play in game (needs `runClient` on each loader), real natural spawning rates, calf scale, and the new Field Guide page layout.

### 2026-12-09: Tool polish (#140), branch `t3/140-tool-polish`

- Textures: `tools/item-icons/tools.py` regenerates all 17 tool PNGs from the originals kept in `tools/item-icons/tool-src/` (documented in docs/assets.md). 15 tools stay 16x16 with a tidier ramp, no orphan pixels, top-left light and a shared handle ramp. ASCALON and the Heatblast Sword are redrawn at 32x32 on the same silhouette, with a bevelled blade and fuller, a drawn guard, grip and pommel, and a 1px outline. `tools_sheet.py` builds the before/after sheet.
- Models: `ModItemModelProvider.bigTool` gives the two swords 1.19x (third person) and 0.95x (first person) held scale, 1.4x vanilla, with the translation shifted to keep the hilt in the hand. The generated model JSON changed only for `sword` and `heatblast_sword`.
- Not verified: how the hold looks in game (hilt position and size in first and third person, both hands) needs `runClient`; the translation was computed, not eyeballed.

### 2026-12-09: Mob animation pass B (#133 part 2B: Null Void mobs), branch `t3/133-mob-animation-b` (built on `t3/133-mob-animation-a`)

- Prisoner, Null Guardian, Lepidopterran and Prison Warden get new clips from `export_creatures.py`: `idle`, `walk`/`fly` (clip speed scaled by real speed; ground walk cycles sized to the 0.6 x speed-attribute estimate, flyer clip speeds are estimates) and attack clips with wind-up, strike, recovery. New bones (cubes and UVs unchanged): `right_forearm`/`left_forearm` (prisoner, warden), `baton` (warden), `stalks` (lepidopterran).
- Attack state machines (`AttackKind`, clip triggered at wind-up start, effect on the last wind-up tick): prisoner melee 8 + 12 ticks; guardian bump 8 + 12 and tractor beam (pull starts after a 12 tick wind-up, then the unchanged 40 tick pull and 100 tick cooldown); lepidopterran bite 6 + 14 and spit 10 + 12 (cooldown 60 counted from the shot); warden baton 12 + 8 and summon 23 + 7 (guards appear on the slam).
- GameTests on both loaders: `prisonerSwingsOnlyAfterWindUp`, `wardenBatonLandsOnlyAfterWindUp`, `wardenGuardsAppearOnlyAfterWindUp`, `lepidopterranSpitLeavesOnlyAfterWindUp`, `guardianBeamPullsOnlyAfterWindUp`.
- Not verified: the look in game (`runClient` on both loaders), flyer clip speeds, and the removal of the Lepidopterran's cosmetic dive clip (the dive impulse itself is unchanged).

### 2026-12-09: Mob animation pass A (#133 part 2A: Kraab, drone, Zs'Skayr), branch `t3/133-mob-animation-a`

- Kraab is now a GeckoLib entity: `tools/alien-gen/kraab.py` converts the old Tabula part tree (`KraabModel`, deleted along with `ModModelLayers`) to `geo/entity/kraab.geo.json` with box UVs into the original hand-drawn `textures/model/entities/kraab.png` (kept in place; `KraabRenderer` points at it). Clips: `idle`, `walk` (0.3 s scuttle, speed-scaled), `claw`, `shoot`, `hurt`.
- Drone: new `antenna` bone (cubes and texture unchanged). Clips `idle`, `fly` (speed-scaled), `strike`, `dash`. Zs'Skayr: new `cloak` and `shawl` bones for follow-through. Clips `idle`, `fly`, `bolt` (replaces `attack`), `summon`.
- Attack state machines (`AttackKind`, server triggers the clip at wind-up start, effect on the last wind-up tick): Kraab claw 8 + 12 ticks (damage only if still in reach, vanilla reach times 1.2), Kraab bolt 14 + 10 (bolt leaves at tick 14, aimed at the target then); drone strike 8 + 8 and dash 8 + 10 (the lunge impulse at tick 8); Zs'Skayr bolt 12 + 8 and summon 14 + 16 (prisoners appear at tick 14). Damage numbers, ranges and cooldowns are unchanged; `MeleeAttackGoal` is kept on the Kraab and drone but its swing now starts the state machine.
- GameTests on both loaders: `kraabAttacksOnlyAfterWindUp`, `kraabBoltLeavesOnlyAfterWindUp`, `droneStrikesOnlyAfterWindUp`, `zsSkayrBoltLeavesOnlyAfterWindUp`.
- Not verified: the look in game (needs `runClient` on both loaders): especially the Kraab geo conversion (rest-rotation signs, UVs) and the leg gait, which is a scuttle that cannot match the 0.16 blocks/tick estimate exactly. The Kraab walk speed is an estimate, not measured. The Null Void mobs are still stiff (another PR). Regenerating textures here changes the unmodified creature PNGs byte-wise (different numpy/Pillow), so the committed PNGs were kept.

### 2026-12-09: Vilgax rework (#133 part 1), branch `t3/133-vilgax-animation`

- Model: Vilgax redesigned in `tools/alien-gen/creatures.py` (broader armour, layered spiked pauldrons, chest core, raised back collar, seven squid-beard tentacles). Bone hierarchy: `pelvis` > `body` > `head`, `right_arm`/`left_arm` > `*_forearm`, legs > `*_shin`, and each beard tentacle is a chain `tent<i>_a/_b/_c`. Hitbox untouched (1.4 x 3.4).
- Clips (export_creatures.py, never hand-edited): `idle`, `walk` (0.86 s), `run` (0.84 s), `melee`, `slam`, `summon`, `hurt`. Walk and run cycles are sized to the speeds measured in a GameTest (0.17 blocks/tick phase one, about 0.24 with phase two Speed); the client scales the clip speed by real speed.
- Attacks are a state machine in `VilgaxEntity` (`AttackKind`): melee 10 ticks wind-up + 14 recovery (damage on tick 10 only if the target is still within 3.8 blocks), slam 16 + 24 (area damage at tick 16), summon 14 + 16 (drones appear at tick 14). The server calls `triggerAnim("attack", ...)` when the wind-up starts, so the clip plays before the damage. `VilgaxAttackGoal` replaces `MeleeAttackGoal`. Three GeckoLib controllers: `move` (locomotion, speed-scaled), `attack` (triggered, layers over movement), `reaction` (hurt flinch).
- GameTests: `vilgaxMeleeDamagesOnlyAfterWindUp`, `vilgaxMeleeCancelsWhenTargetLeavesReach`, `vilgaxSlamLandsAfterWindUp` on both loaders.
- Not verified: how it looks and feels in game (needs `runClient` on both loaders), and the custom death clip (Vilgax still uses the vanilla death tip-over). Part 2 (other mobs) is still to do.

### 2026-12-08: Alien HUD panel (#132), branch `t3/132-alien-hud-panel`
- Top-right panel while transformed: alien name, up to 4 passive lines, the primary and secondary power with the live key name (`KeyMapping.getTranslatedKeyMessage()`, so rebinding is followed) and Ready or seconds left, then move hints. Dark translucent box with an Omnitrix green edge. `client/omnitrix/AlienPanelHud` draws it from `OmnitrixHud.render`, so neither loader's render hook changed.
- Sync choice: the display data rides in `OmnitrixSnapshot` as a new last field `AlienHud` (power ids, ability lang keys with args, hint lang keys), built on the server by `AlienHud.of(definition)` and written and read by `AlienHud.write/read` in common, called from both loaders' snapshot encode and decode. Chosen over syncing alien definitions because it is a few strings sent only to the owner, with no new packet, no reload hook and no client-side `Aliens.DATA`. Tracking snapshots carry `AlienHud.EMPTY`. Forge protocol bumped 6 to 7. All older snapshot constructors still work.
- `Ability.hudLine()` (default empty) gives each ability its line: attribute, effect, flight, no fall damage. An arg starting with `t:` is a lang key the client translates (attribute and effect names, enchantment level numerals). New optional alien JSON field `hints` (list of lang keys); `fourarms.json` has "Sneak: guard" and "4-hit combo".
- Behaviour: expands for 5 s after a form change, then collapses to one line (name, `[V]` and cooldown). New key `J` (`key.bentenmod.toggle_alien_panel`, both loaders) cycles expanded, collapsed, hidden. Hidden with F1, F3 or any screen open. It sits below vanilla effect icons (28 px with beneficial effects, 54 px with harmful ones) and keeps right of the boss bar by narrowing and clipping text. The old countdown and cooldown bars by the hotbar are unchanged.
- GameTest `alienHudSnapshotCarriesFourArms` (both loaders, body in `GameTestChecks`): human and tracking snapshots carry none, Four Arms carries the two power ids, 4 passive lines (`+6`, jump boost level II), 2 hints, and the data survives a buffer round trip. Wiki controls table and getting-started text now mention J.
- Verified: `:forge:runData` (only 12 new lang keys), `build`, both GameTest suites (Forge 91, Fabric 87), wiki `build.py` and `check_links.py`.
- Not verified: how the panel looks and sits at GUI scales 1-4, with effects and a boss bar, and the `J` key, need `runClient` on each loader. The real Forge and Fabric network paths were not exercised (no client in GameTests).

### 2026-12-08: Advancements overhaul (#141), branch `t3/141-advancements`
- Two advancement tabs. **Ben 10** (`bentenmod:story/*`, root icon the Omnitrix watch, `omnitrix_block` background): 18 story advancements covering the watch, first transformation, DNA scan, 5 and all aliens, Four Arms haymaker and thunder clap, Cannonbolt roll, fail-safe, Kraab, summoning and beating Vilgax, the Null Void, glider, going home, Zs'Skayr and Master Control. **Alien Tech** (the old `bentenmod:root`, `black_diamond_block` background): the 42 old ids kept, text rewritten, gear is goal (50 XP), top-tier gear and the enchanted apple are challenge (100 XP). Two fixes: `black_diamond_block` now hangs off the ingot, the enchanted apple off the plain apple, and the Knight armour icon was a Heatblast chestplate.
- New triggers in `common/.../advancement/OmnitrixTriggers.java`: `bentenmod:transformed`, `dna_scanned`, `power_used` (also fires `haymaker`), `aliens_unlocked` (`count` or `all`, so adding an alien needs no edit) and `event` (`fail_safe`, `master_control`, `vilgax_summoned`, `null_void_glide`, `null_void_return`). Registered from `BenTenMod.commonSetup()` through the new `IPlatformHelper.registerCriterion` (vanilla's `CriteriaTriggers.register` is private in common; Forge calls it, Fabric uses `CriterionRegistry`). Fired from `OmnitrixService`, `OmnitrixPowerService`, `FourArmsMoves`, `OmnitrixInteractions`, `VilgaxBeaconItem`, `NullVoidGliderItem` and `NullVoidProjectorItem.returnPlayer`. Boss kills use vanilla `player_killed_entity`, entering the void uses `changed_dimension`.
- Data: `StoryAdvancements.java` beside `Advancements.java`; every title and description is in `ModEnLangProvider.advancement(...)`. Wiki: `advancements.html` generated from the advancement JSON plus lang.
- Tests: `advancementTreesLoad`, `advancementsHaveText`, `storyAdvancementsFromOmnitrixHooks`, `storyAdvancementsFromWorldHooks` on both loaders. They use a plain `ServerPlayer` with a packet-dropping connection, because Forge's `PlayerAdvancements.award` refuses `FakePlayer`s. Fabric's GameTest server has no datapack dimensions, so the Null Void step fires vanilla's `CHANGED_DIMENSION` trigger by hand there and returns through the overworld-spawn path.
- Not checked: the toasts and the advancement screen (both tabs, backgrounds, hidden challenges) need a `runClient` pass. Old advancements that hang off the changed root keep their ids; the root's criterion changed from a crafting table to the tick trigger, so it now unlocks both tabs straight away.

### 2026-12-08: Null Void landing and spawns (#138), branch `t3/138-null-void-landing`
- Cause, from the saved playtest world (`forge/run/saves/New World` of the #131 worktree), read with anvil-parser2: the player's last pos was `bentenmod:null_void` (4.44, -26.6, 36.0), still falling at -0.49 b/t with the glider (FallDistance 0). The landing itself was valid on the server: the arrival column (1, 6) holds `null_void_stone` at y 61-65, so `safeFeet` returned (1, 66, 6) and the heightmap matched the blocks (no stale or zero heightmap; checked all 256 columns of chunk 0,0). Terrain is thin plateaus (5 blocks thick near the origin, 47-71 further out) with open void under them, and the arrival spot was 3 blocks from the rim of a 16-wide strip, so one step east is a fall with nothing below to stop it.
- Mobs in empty space: all 71 saved entities sit below the terrain (y -138 to 43, ground below them: none). Nothing in the mod registers a `SpawnPlacements` entry for `null_void_prisoner`, `null_guardian` or `lepidopterran`, so vanilla's default is no restriction. The monster spawner picks a random y from the world floor to the surface, so they spawn in void air under the islands (flyers hover there, prisoners fall).
- Fix: `entity/NullVoidSpawns.hasGroundBelow` plus a `checkSpawnRules` override in the three entities (natural and chunk-generation spawns only; spawners, eggs and commands are untouched; flyers may hover up to 6 blocks above ground). `NullVoidProjectorItem.findSafeLanding` now prefers a spot with solid footing within 2 blocks every way (`hasFooting`), and falls back to the old rule if no island is that wide.
- GameTests: `nullVoidLandingIsSolid` (Forge: real projector `transferPlayer` from the overworld, solid ground, air at feet and head, footing, and a zombie placed there stays put for 40 ticks), `nullVoidMobsNeedGround` and `nullVoidLandingKeepsFromEdges` (both loaders). `nullVoidMobsNeedGround` fails without the fix (a prisoner passes the spawn rules in mid-air). `nullVoidLandingUsesNearbySurface` now builds a 5x5 platform, since the landing wants footing. Fabric cannot run the projector test: its GameTest server never loads datapack dimensions.
- Rescue (coordinator request): `worldgen/NullVoidRescue`, ticked from `OmnitrixService.tick` (both loaders), forgotten on logout on both. A non-spectator player in the Null Void below y 0 (the noise settings' min_y, so under every island) is teleported to the last sturdy, on-ground, non-fluid spot they stood on (kept in memory per player, dropped on leaving the dimension or logging out), else the arrival landing, else the fallback pad. Fall distance and motion are zeroed, with enderman sound, portal particles and the `message.bentenmod.null_void_rescued` action-bar text. Non-creative players take 4 magic damage (2 hearts) unless health is 4 or less. Mobs get nothing. GameTest `nullVoidRescuesFallenPlayers` is Forge only (Fabric cannot load the dimension). Wiki Null Void page has a paragraph on it. The glider needs no exception: it only slows a fall, and the rescue line sits far under every island.
- Not checked in game: that islands render and the landing feels solid on a client (issue acceptance criterion 5). The thin plateaus with void underneath are a design question, not changed here.

### 2026-12-08: Omnitrix item icons (#131), branch `t3/131-omnitrix-item-icons`
- New generator `tools/item-icons/generate.py` redraws `omnitrix` (Ingot, vanilla ingot silhouette, gunmetal with a green inlay), `raw_omnitrix` (raw_iron silhouette, dark stone, green flecks), `omnitrix_core` (hexagon casing with a green crystal) and adds `omnitrix_watch_icon` (strap, bezel, hourglass). `tools/item-icons/sheet.py` builds the before/after sheet. Documented in `docs/assets.md`.
- The watch keeps its `builtin/entity` model. `client/renderer/OmnitrixWatchItemRenderer` (shared by `ForgeOmnitrixWatchItem` and `FabricOmnitrixWatchItem`) draws a flat quad of the icon in GUI, GROUND (half size) and FIXED, and the GeckoLib model otherwise; it falls back to the 3D model if the texture is missing. No loader-specific model registration.
- Creative tab icon is now the watch (`BenTenModItemGroup`).
- Not checked in game: the flat icon's size, position and lighting in the slot, the ground and item-frame look, on both loaders (needs `runClient`).

### 2026-12-08: Wiki interactive 3D viewer and home cleanup (#139), branch `t3/139-wiki-3d-viewer`
- `wiki/viewer.js` (new) draws each alien from the mod's real assets: `geo/alien/<id>.geo.json`, `textures/entity/alien/<id>.png` (+ `_glowmask.png` as the emission map) and `animations/<id>.animation.json`, copied by `build.py` into `assets/models/`. three.js r128 from cdnjs with an SRI hash, loaded only when a viewer scrolls within 300 px. No build step.
- Conventions match `tools/alien-gen`: geo x negated, per-face uv with signed `uv_size`, face table copied from `engine.py`, pose `(-rx, ry, -rz)` Z*Y*X about the pivot, position `(-px, py, pz)`. Linear and catmullrom keyframes, `loop`, scale channel (the root scale in `transform`). Non-looping clips play once, hold 0.7 s, replay.
- Controls: drag orbit, wheel and pinch zoom, double-click reset, arrow keys, a clip button per animation in the JSON, Play/Pause, Spin. Canvas uses `touch-action: pan-y` so a vertical swipe scrolls the page on phones (horizontal drag rotates, pitch is mouse only on touch).
- Fallback: no WebGL, a failed load or a lost context leave the poster and WebP tabs. Under `prefers-reduced-motion` the model is static until Play or a clip is pressed.
- Home and site-wide: nav trimmed to six links plus a Reference menu (Menu drawer under 768 px), two-column footer, green ramp (`--accent-solid/-text/-tint/-border`), quiet link underlines, mono kickers instead of the hourglass before each H2, hero viewer capped at 4:3 with a name and link bar, first-steps cards with `<kbd>`, 3 x 3 field guide tiles, download callout, phone hero order (title, buttons, viewer, facts).
- Checked headless (Playwright) at 1280 and 375 for cannonbolt, fourarms, stinkfly and home: canvas renders, drag, clip, zoom, reset, reduced motion and the three.js-blocked fallback work, no console errors. Not checked: a real phone, Safari.
- Also fixed the Gemini option name in the `build-loop` and `alien-assets` skills (`thought_level`, not `thinking_level`).

### 2026-12-08: Wiki animated previews and refresh (#127), branch `t3/127-wiki-animated-previews`
- `tools/alien-gen/animate.py` renders, for all 14 aliens, a turntable, idle, walk and the special clip (Fly for Heatblast and Stinkfly, Float for Ghostfreak, Run for XLR8, Roll for Cannonbolt, Combo for Four Arms) as animated WebP (360 px, 12.5 fps) plus a PNG poster, still and review sheet, into `tools/alien-gen/out/anim/` (gitignored, CI-generated). It samples the keyframes from `export.animations(model)` and poses them through `Scene.draw`; nothing is re-authored. Engine pose is `(-rx, ry, -rz)` of a clip value, and `engine.bone_transforms` gained a `_pos` key for bone translations. Clips shorter than 0.5 s are time-stretched (run x3, roll x2.5, Four Arms combo x1.4).
- `wiki.yaml` runs `animate.py` before `build.py`. `build.py` copies the clips into `assets/aliens/`, shows a tabbed viewer on each alien page (`<picture>` serves the poster under `prefers-reduced-motion`; `site.js` swaps stills instead of clips for those users), and falls back to the static render if the clips were not generated. Alien counts in the copy now come from the data.
- `wiki/style.css` refreshed (flat panels, no glow, mono labels, auto-fill alien cards). `tools/page-assets/generate.py` reads `ALIENS`; `docs/images/aliens.png` and `banner.png` regenerated for 14.
- Home page redone: copy left, a live Four Arms clip viewer right, numbered first-steps list and a ruled guide index instead of cards. Wide tables scroll in their own box on phones. Checked at 1280 and 375 px with no horizontal overflow on any page, and with `prefers-reduced-motion` emulated no animated WebP loads.
- Not done: boss animations (`creatures.py`, see Next), an in-browser check on a real phone.

### 2026-12-08: Four Arms moveset (#120), branch `t3/120-four-arms-moveset`
- Server logic is one class, `omnitrix/FourArmsMoves`: four-hit combo (arms upper right, lower right, upper left, then a haymaker x1.5 with extra knockback applied a tick later, because vanilla knockback runs after the damage hook and halves earlier velocity), one combo step per game tick, 30-tick pause or a swing with no hit resets it, guard (sneaking, frontal 70 degree arc, not for `BYPASSES_ARMOR` damage, x0.4), `thunderClap` (6-block 60 degree cone, 10 damage, knockback, slowness 7 for 2 s, breaks glass and leaves where `mayInteract`). Power damage goes through `hurtWithoutCombo` so it does not step the combo.
- Damage hook: Forge `LivingHurtEvent` in `BenTenModForge`; Fabric has no amount-changing event, so `LivingEntityHurtMixin` and `PlayerHurtMixin` modify the `actuallyHurt` argument (Player overrides it without calling super). Both call `FourArmsMoves.onHurt`.
- Second power: `secondary_power` in `AlienDefinition`, `PowerTypes.THUNDER_CLAP`, `OmnitrixPowerService.use(player, secondary)`, `OmnitrixSnapshot.secondaryCooldownUntil` (13th component, a 12-argument constructor is kept), second HUD bar, key `key.bentenmod.use_alien_secondary_power` (default B; G is the dial, V power, H revert). `PowerRequest` now carries a boolean on both loaders; Forge protocol "6".
- Arm sync: `IPlatformHelper.sendFourArmsAction` (Forge message 4, Fabric `four_arms_action`) to the player and trackers, handled through `OmnitrixClientHooks.playFourArmsAction` into `client/alien/FourArmsActions`, which the new `alien_guard` and `alien_arms` controllers in `AlienPlayerAnimatable` read. While guarding, a lower-arm punch is sent as the upper arm. `ScreenShake` (ticked from `OmnitrixHud.tick`) shakes the local view on a haymaker or clap.
- Animations: `fourarms_animations()` in `tools/alien-gen/export.py` (punch x4, haymaker, guard loop, clap), written with `export.py --animations-only fourarms`, only additions to the existing JSON.
- Build note: the repo wrapper is Gradle 9.8.1 and the foojay resolver 0.8.0 crashes on Gradle 9 when no JDK 17 is installed. Copy a provisioned `jdks/eclipse_adoptium-17-aarch64-os_x.2` folder (with `provisioned.ok`) from another worktree's `.gradle/user-home/jdks` into this one.
- Verified: `:forge:runData` (lang only: the new key and power name), `build`, Forge 90/90, Fabric 86/86 (5 new GameTests per loader: combo and haymaker maths, real hit through the loader damage hook, guard maths, guard through a real survival `ServerPlayer.hurt` (a `new ServerPlayer` plus an unconnected `ServerGamePacketListenerImpl`; Forge's mock-player helper has no netty channel), thunder clap and second cooldown). Review fixes: clap respects `mayBuild`, mob griefing and the loaders' break hooks (`IPlatformHelper.canBreak`) and never breaks the floor; HUD bars read cooldown totals from the snapshot.
- Not checked in game: all animation clips, especially the sign of the guard's crossed arms (inferred, see the comment in `fourarms_animations`), the screen shake feel, the HUD bar, the key. Real swing detection (`swinging && swingTime == 0` on a `ServerPlayer`) is only exercised through `onSwing` in GameTests; the 1.5 s timeout is the fallback.

### 2026-12-08: Aliens batch 1 (#118), branch `t3/118-aliens-batch-1`
- Cannonbolt, Wildvine, Ditto and Eye Guy: models in `tools/alien-gen/aliens.py` (appended to `ALIENS`, so dial icon slots 10-13; `ATLAS_ORDER` in `OmnitrixDialScreen` matches), `roll_animation()` in `export.py`, JSON in `data/bentenmod/aliens/`, lang, a new Field Guide chapter `more_aliens`, `GameTestChecks.aliensLoaded` now 14 ids.
- Powers in `OmnitrixPowerService`: `cannon_roll` (30 ticks of forced forward velocity in `tick`, hits each mob once, stops at walls via `noCollision`), `vine_grab` (16-block ray; mob pulled by velocity, block grapples the player; returns false and keeps the cooldown when nothing is hit), `ditto_split` (two `DittoCloneEntity`, owner-allied, expire after 300 ticks, taunt idle or owner-hunting `Enemy` mobs every 10 ticks), `eye_beam` (24-block hitscan, 12 damage, 5 s fire, red dust line). New entity `bentenmod:ditto_clone` (attributes in `BenTenMod.registerEntityAttributes`, `DittoCloneRenderer` registered in both client entry points).
- Client: `AlienFlight.shouldPlayRoll` plays `roll` when horizontal speed > 0.6 b/t; the server sends the motion with `hurtMarked`.
- GameTests (9, wrappers in both loaders): DNA scans, roll move+hit, roll wall stop, vine mob pull, vine block grapple, vine miss keeps cooldown, ditto clones + taunt + expiry, eye beam damage+fire, eye beam blocked by a wall. Fabric lesson: `setPos`/`refreshDimensions` reset a fake player's hitbox to vanilla on Fabric until the next `OmnitrixService.tick`, and parallel tests share a world (an Iron Golem from another test stole a Zombie's target; use Endermite/Polar Bear targets).
- Re-exporting all aliens changes the baked textures of the existing ten (non-deterministic shading), so only the new files and `gui/omnitrix.png` icon slots 10-13 were kept; run `export.py` for new aliens only if you can avoid touching the old textures.
- Verified: `:forge:runData` (lang only), `build`, Forge 79/79, Fabric 75/75. Not checked in game: all four models, textures, the roll spin, the clone render, particles, the dial icons and the guide page fit.
- Not done: `tools/page-assets/generate.py` still lists 10 aliens (wiki images), CHANGELOG entry (written at release).

### 2026-12-08: Omnitrix fail-safe (#117), release plan, routing skills
- `OmnitrixService.tryFailSafe`: lethal damage while transformed reverts to human with 6 HP, a red timeout flash, the totem sound and a 5-minute recharge (1 minute with Master Control). Skipped for `BYPASSES_INVULNERABILITY` (void, `/kill`) and while a Totem of Undying is held (Forge uses the totem before its death event; Fabric's ALLOW_DEATH runs first, so both loaders now match). Hooks: Forge `LivingDeathEvent` at `HIGHEST`, Fabric `ServerLivingEntityEvents.ALLOW_DEATH`; both send the snapshot and sync trackers. Lang `message.bentenmod.omnitrix_fail_safe`.
- GameTests `failSafeCancelsLethalHit` (service) and `failSafeLoaderHook` (posts each loader's own death event; covers /kill, totem, Master Control recharge). Forge's FakePlayer ignores damage, so real `hurt()` isn't tested.
- Opus review (fresh agent): no blocking issues; totem order, listener priority and test coverage fixed.
- Verified: `:forge:runData` (only the new lang line), `build`, Forge 70/70, Fabric 66/66. Not checked in game.
- Roadmap: 2.2.0 row rewritten for the combined release, 2.3.0 row removed, 3.0.0 "from February 2027".
- Skills: new `.claude/skills/build-loop` (seats, builder brief, Gemini recipe: content inline, read-only, JSON only, one diff or image per run), T3 thread lookup in `handoff`, a Gemini image-review step in `alien-assets`; the `CLAUDE.md` routing line updated (Codex removed).
- Gradle: worktrees share `GRADLE_USER_HOME` from `t3-74735a92/.gradle/user-home`.


### 2026-10-15: Released 2.1.0
- Release branch `release/2.1.0` from `1.20.1` at `4befe544`: changelog dated, roadmap 2.1.0 `Released 15 Oct 2026`, 2.2.0 `In progress`, Phase A heading marked released.
- Verified: `:forge:runData` (no generated diff), `build`, Forge 68/68, Fabric 64/64; wiki build (115 items, 116 recipes) and link check pass. The network dropped mid-run, so the checks ran `--offline` with the Gradle home from worktree `t3-74735a92` (a fresh worktree's empty Gradle home can't resolve Loom 1.9-SNAPSHOT offline).
- Uploaded to CurseForge (Forge + Fabric) and tagged `v1.20.1-2.1.0`.

### 2026-10-15: Null Void rewards and playtest fixes (branch `t3/2.1.0-void-rewards`)
- User playtest: warden reward felt missing, Stinkfly wings didn't visibly flap, the end-rod pillar on the fallback pad looked like it should do something, and there was no obvious way out of the Null Void.
- Prison cells get two loot chests (`chests/prison_cell`); `chests/prison_vault` is richer (diamonds, 4-8 taydenite, two Plumber armour pieces, blaster or glider, golden/enchanted apple). Warden death sends a gold hint about the Cell Key and vault; every Null Void arrival shows an action-bar hint to use the projector again; guide chapter updated.
- Fallback pad: end rods replaced with corner sea lanterns (the particle trail to the nearest island stays).
- Stinkfly `fly` wingbeat: 4 beats per 0.8 s at 58 degrees (was 8 at 42, too fast to see). Changed in `tools/alien-gen/export.py`; only `stinkfly.animation.json` was regenerated.
- GameTests: the projector round trip and warden cap were failing on `1.20.1` too. The round trip's fake player was never moved (`teleportTo` is deferred), and the Null Void chunks never become entity-ticking for a fake player, so the return leg now calls `NullVoidProjectorItem.transferPlayer` directly and the test runs in its own batch (its portal pushed the boss-resist test's mobs). The warden cap test calls `summonPrisoners` directly and checks no new prisoner appears. New `prisonChestLoot` test. Forge 64/64 twice, Fabric 61/61.
- Also added the Apache headers missing from the #106 files (spotless).
- XLR8 sprint: `run_animation` in `tools/alien-gen/export.py` adds `animation.xlr8.run` (0.3 s loop, 32 degree lean); only `xlr8.animation.json` was regenerated. `AlienFlight.shouldPlayRun` plays it while sprinting on foot for any alien with a `run` clip; `AlienFlightEffects` adds a blue dust streak and cloud puffs behind a sprinting XLR8. Needs an in-game look (third person).
- Bug (user): V did nothing after respawning. The client throttled power requests with `player.tickCount`, which restarts at 0 for the new player entity after respawn or dimension change, so `tickCount - lastSent` stayed negative. Now `PowerKeyRepeat` (common, shared by both loaders) uses `level.getGameTime()`. `PlayerAnimationStateCache` and `AlienPlayerAnimatable.getTick` moved to game time for the same reason (transform animation could stick after a dimension change). GameTest `powerKeyRepeatsAfterRespawn`. Forge 65/65, Fabric 62/62.
- User asked for XLR8 water running in 2.1.0 (moved from the 2.2.0 roadmap). `omnitrix/WaterRunning.keepOnSurface` lifts a sprinting player moving at 0.2+ blocks/tick back onto the topmost water surface and marks them on ground; the local client calls it at the end of each client tick when the form is XLR8 (`AlienFlightEffects`), with splash particles. No mixin (Forge has none). Sneak, slow down or stop sprinting to sink. GameTest `xlr8RunsOnWater`.
- Bug (user): "no island spawning" in the Null Void. Two causes. (1) `noise_settings/null_void.json` used `minecraft:end_islands`, which leaves an empty ring from ~150 to ~1000 blocks around 0,0 (probe: 0 solid columns at r=160..800). Replaced with `worldgen/density_function/null_void_islands.json`: 2D island noise (`noise/null_void_islands`, wavelength ~128, threshold -0.05 => ~42% coverage), flat tops (falloff /6 above, /22 below a centre of y=70 +/- 25 from `noise/null_void_island_height`) plus 3D detail (`noise/null_void_detail`). (2) `safeFeet` used `Level#getHeightmapPos`, which returns min height for unloaded chunks, so arrivals almost always built the fallback pad; it now reads the heightmap from `level.getChunk(cx, cz)` (generates). Landings found 40/40 vs 7/40 before. Also the island hint ran after building the pad and found the pad itself. GameTest `nullVoidHasIslandsWherePlayersArrive` (own batch: it generates chunks). Already generated chunks keep the old (empty) terrain. Forge 68/68 twice, Fabric 64/64.
- Null Void starter glider: the first arrival (new saved flag `null_void_glider_given`) gives a Null Void Glider; full inventory puts it in a chest beside the player, else drops it. GameTest `starterGliderFallsBackToChest`. Players who already visited also get one on their next arrival, since the flag is new.
- Roadmap: a Null Void research list for 2.3.0 (show structures and creatures: D'Void's Citadel, the mine, the resistance camp, Max's Hovel, Galvan prison ruins, D'Void/Animo boss, mutant animals, settlers). For the user to choose from later; not scheduled.
- Roadmap (user decision): 2.2.0 gains a Four Arms moveset (four-hit combo, guard stance, thunder clap) and the Omnitrix fail-safe (lethal hit while transformed reverts you instead, then a ~5 min recharge). Details in `docs/design/roadmap.md`, section "Alien movesets and the Omnitrix fail-safe". Not built yet; 2.1.0 is still in progress.

### 2026-10-15: Released 2.0.1
- Hotfix from tag `v1.20.1-2.0.0` on branch `release/2.0.1`: `flying_speed` for Zs'Skayr and Vilgax drones (FlyingMoveControl crashed without it). Forge 45/45, Fabric 43/43.
- Uploaded to CurseForge (Forge + Fabric) and GitHub release `v1.20.1-2.0.1` created with both jars (the 2.0.0-based tree still has the old RELEASE_TOKEN workflow, so the release was made with `gh`).
- Roadmap row and changelog section added on `1.20.1`; wiki rebuilt.

### 2026-10-15: Fix six failed 2.1.0 playtest GameTests
- Corrected test setup in `common/src/main/java/io/github/realyusufismail/bentenmod/gametest/GameTestChecks.java`: positions now use the GameTest structure origin, projector checks select their own portal, and the round-trip fake player is registered in the level and transferred through normal scheduled ticks.
- The failures were test issues. Portal pull and boss-resistance tests had moved helper-spawned portals to absolute coordinates; the Four Arms player was likewise outside its helper-spawned Vilgax's structure-relative radius. The Plumber Bolt test now clears the Zombie's armour before asserting six effective damage. Boss resistance coverage includes Vilgax, Zs'Skayr, the prison warden and Kraab (`CrabEntity`). No game code changed.
- Verification: `git diff --check` passed. Did not run Gradle or the game; root verification is pending.

### 2026-10-15: Playtest follow-up — alien camera, effects, powers and portals
- Added shared pose-aware camera height scaling for transformed players, client-side transformation bursts and third-person morphs, held-power repeat, cooldown HUD sync, and tuned cooldowns/damage. Heatblast now hits fire-immune bosses with non-fire damage.
- Added the fixed six-damage Plumber energy bolt, namespaced armour material paths and relocated legacy layer textures, plus shared tests for camera height, boss damage, bolt damage and armour resources.
- The Null Void Projector now spawns a walkable portal with pull, boss resistance, lifetime, travel effects, wider island search, a lit fallback pad, and arrival hints. Added boss chatter and shared tests for portal behavior and chatter cooldown; Forge retains the dimension round trip and adds a landing-surface test.
- Added generated bolt and portal textures and documented them in `docs/assets.md`. Updated power cooldown docs and the 2.1.0 changelog. The requested `git mv` was blocked by worktree index permissions; textures were moved inside the writable workspace and Git can detect them as renames.
- Validation: not run (sandbox). Root should run Forge `runData`, `build` and both GameTest servers. Do not run the game; in-world camera, morph, particle, sound and portal visuals still need review.

### 2026-10-15: Cleanup and modernisation
- Removed dead `EntitySpawingInit`/`OmnitrixScreen` classes, obsolete commented smithing recipes and a commented superclass call, two stale TODOs, and tracked root runtime logs. Removed unused copper/emerald block textures, the obsolete Infinitum ore front texture, four replaced Crafter/recipe-book GUI textures, unused backpack/Omnitrix glowmask/copper/Vilgax spawn-egg item textures, and the legacy Vilgax texture path. Kept wiki `placeholder.png`, source `.bbmodel` files, entity glow masks and `OmnitrixPowerService` dispatch data because they still serve tooling/rendering/data use or are ambiguous.
- Moved client screens under `client`, `PlumberArmorMaterial` under `core/material`, and advancement sources into the correctly spelled `data/advancements` package. Corrected the Crafter recipe class name and private typos (`toghness`, `creterionId`, `OMNTRIX` constants); behavior and IDs are unchanged.
- Simplified item model provider classification, modernized recipe category and target pattern matching, removed the unused common Sponge/Mixin dependency and its repositories (Fabric mixin classes come from `fabric-loader`), and removed unused imports. Generated resources were not edited.
- Static reference, legacy-name and import checks passed; `git diff --check` passed. Forge `runData`, builds and both GameTest servers remain pending root verification.

### 2026-10-14: 2.1.0 integrated and verified
- Merged three workstreams: Luna (gameplay), Sonnet (art in `b10-art`: three GeckoLib mobs, items, blocks, Plumber armour layers, `fly` animations for Heatblast/Stinkfly/Ghostfreak, `AlienFlight`/`AlienFlightEffects`), Haiku (#99 balance in `b10-balance`).
- Root fixes: Luna's compile errors (`levelgen.feature.Feature`, `loot.parameters.LootContextParamSets`, `SpawnerBlockEntity.setEntityId(type, random)`, `SoundEvents.BLAZE_SHOOT` is not a holder); Plumber leggings recipe didn't use Taydenite; armour durability now uses vanilla's base table (11/16/15/13 x multiplier) in `CustomArmorMaterial` and `PlumberArmorMaterial` (was multiplier x defense, about half of vanilla).
- Verified: `runData`, `build`, Forge 51/51, Fabric 49/49; wiki builds (115 items, 116 recipes) and links check.
- Not seen in game: new mobs and their glow/translucency, flight animation direction, Heatblast flame trail, Plumber armour on the player model, glider feel, prison and outpost structures.

### 2026-10-14: 2.1.0 Living Null Void gameplay implementation
- Added prisoner pack/flank/flee behavior, neutral tractor-beam Null Guardians, Lepidopterran slime spitters and the persistent prison warden. Added rare floating prison and Plumber outpost features, Taydenite ore, the key-locked prison vault, Plumber equipment, loot, recipes, tags, translations and render registration on Forge/Fabric.
- Added shared GameTests and both loader wrappers for mob attributes, drops, vault use, glider, blaster recipe, Taydenite drops, structure features and the warden summon cap. Updated `tools/wiki/build.py` and marked Phase A gameplay complete; Plumber missions remain deferred.
- Validation: not run (sandbox). Root should run data generation, builds and both GameTest servers after integrating the art worker's assets. Do not launch `runClient` for this task.

### 2026-10-14: Release prep for 2.0.0
- Fixed: dying while transformed kept the alien form (`OmnitrixService.onRespawn`, called from both loaders' respawn events; returning from the End keeps the form). GameTest `deathRevertsToHuman`.
- Fixed: the four new GeckoLib renderers passed `entity/<id>` to `DefaultedEntityGeoModel`, which adds `entity/` itself; any of the new mobs crashed the client when seen. GameTests can't catch this (no rendering).
- Fixed Luna's compile errors: `ClipContext` is in `net.minecraft.world.level`, Haste is `MobEffects.DIG_SPEED`, `SoundEvents.NOTE_BLOCK_PLING` is a `Holder` (`.value()`).
- Sonnet: new creative-tab icon, guide book textures, wrist-mounted Omnitrix model (`OmnitrixWristLayer`, code-built `ModelPart`, glowing dial), generator `tools/ui-assets/generate.py`.
- Version 2.0.0; `publishCurseForge` uploads only the newest changelog section with a display name; token from the `curseforge.token` property or `CURSEFORGE_TOKEN`.
- Page: new README, `docs/curseforge/description.md` (paste into CurseForge; images load from the `1.20.1` branch after merge), images in `docs/images/` from `tools/page-assets/generate.py`.
- Plans: `docs/design/roadmap.md` (release plan 2.0.0 to 5.1.0, Null Void, Diagon, Alien X, Azmuth and the watch upgrades). User decisions: Diagon in its own rift dimension, Plumber NPC missions.
- Verified: `runData`, `build`, Forge 45/45, Fabric 43/43. Not seen in game yet: powers, HUD timer, guide screen, wrist model, icon.

### 2026-10-14: QA round 1 implementation (verified in the entry above)
- Added dispatched JSON active-power definitions for all ten aliens, server-side power execution/cooldowns, safe projectile and AoE targeting, and V/H keybind packets on Forge and Fabric. Creative snapshots expose every alien without saving unlocks.
- Timeout now starts the configured recharge period; snapshots sync its end time. Added the countdown HUD, final-ten-second beeps, timeout flash, recharge refusal and Master Control bypass.
- Added the Omnitrix Field Guide item, first-join delivery flag, vanilla shapeless recipe, client page screen, generated language/model entries and Master Control tooltip.
- Added shared GameTests with wrappers on both loaders for power parsing/use/cooldown, creative transforms, timeout/recharge, Master Control and one-time guide delivery. Updated the alien data reference and progression decisions.
- Validation: not run (sandbox). Next run `:forge:runData`, both builds and both GameTest servers; art files remain owned by the other worker.

### 2026-10-14: Steps 6 and 7 verified, review fixes, PR
- Root fixes so the chain passes: `public` save-data overrides on Vilgax/drone; `getHeightmapPos` for hunter spawns; projector uses `durability(16)` without `stacksTo` (Item.Properties rejects both); no loot table for `crab_bolt` (not a living entity); biome uses `has_precipitation`.
- Sol review (read-only) found three issues, fixed by Haiku: Zs'Skayr fired exploding wither skulls (now `CrabBoltEntity`, damage 8); the projector could return players into blocks (`isSafeReturn`/`findUpwardReturn` with heightmap fallback); prisoner summons were uncapped (max 6 within 32 blocks). Fortress rarity is now 1 in 400 chunks.
- Fabric GameTests can't load datapack dimensions (vanilla's GameTestServer builds its world from an empty LevelStem registry), so Fabric checks `nullVoidWorldgenDataLoaded` (dimension type, biome, noise settings registered) instead of the dimension and projector round trip; Forge runs all three.
- Art (Sonnet): `tools/boss-assets/generate.py` and `tools/alien-gen/creatures.py` generate Vilgax, drone, Zs'Skayr and prisoner GeckoLib models/animations/textures plus the new item and block textures.
- Verified: `:forge:runData`, `./gradlew build`, Forge 37/37, Fabric 35/35. No client run.
- Routing: Luna max (steps 6-7 code), Sonnet (art), Haiku (brief check, review fixes), Sol medium (review), Opus (integration, build fixes).

### 2026-10-14: Progression step 6 implementation
- Upgraded `CrabEntity` (id `crab`) to an 80-health mini-boss with armour, knockback resistance, boss bar, close melee and a `RangedAttackGoal` firing damaging `crab_bolt`s. Hunter scheduling is stored with the Omnitrix player's saved data, starts on first bind, retries after peaceful/no-safe-position cases, and marks a successful spawn as one-shot; hunters are persistent.
- Added `VilgaxEntity` and flying/dashing `VilgaxDroneEntity` with GeckoLib controllers, phase-synced boss health logic, slam, capped drone waves, boss bars and the Vilgax glow renderer. Added the Overworld `vilgax_beacon` use flow with a 3-second delayed reveal.
- Registered entities, attributes, spawn eggs and items across both loaders; added Forge provider entries for item models, language, boss loot and the Crafter beacon recipe. Added shared GameTests and wrappers for attributes, phase switch, loot, recipe and hunter schedule persistence. Updated progression decisions: beacon only (ship deferred), Kraab claw as an ingredient.
- Verified later by the root (see the entry above).

### 2026-10-14: Progression step 7 implementation and step 6 review fixes
- Added the data-driven Null Void dimension type, dimension, End-island noise settings and prisoner biome, plus Null Void Stone, bricks, crystal ore generation, and a bounded rare fortress feature with loot chests and one persistent Zs'Skayr. Added the 500-health flying boss, Null Void Prisoner, both GeckoLib renderers, projector return-point storage and travel, and Master Control unlock/timeout state synced through the Omnitrix snapshot.
- Added Forge data-provider entries for models, language, block tags, ore and entity loot, fortress chest loot, and the stone brick/projector recipes. Added nine shared GameTests with Forge and Fabric wrappers, including fortress loot and the previously equipped player migration. Updated progression decisions and this handoff.
- Fixed the review findings in step 6: Vilgax persists through Peaceful and beacon summoning, its synced phase drives summon animation and slams skip Vilgax drones, Kraab clears its boss bar on death/removal, and login schedules a missing Kraab hunter for previously equipped players.
- Verified later by the root (see the newest entry).

### 2026-10-14: Progression steps 4 and 5, equip, wheel dial, arms, attack swing
- **First-person alien arms:** `AlienPlayerReplacementRenderer.renderFirstPersonArm` draws the alien's `right_arm`/`left_arm` (+ `*_arm_lower` for Four Arms) bones at rest pose, shoulder aligned to vanilla's. Hooks: Forge `RenderArmEvent`; Fabric `mixin/PlayerRendererMixin` (`renderRightHand`/`renderLeftHand`).
- **Attack swing:** every alien has `animation.<id>.attack` (0.3 s, from `tools/alien-gen/export.py`); `AlienPlayerAnimatable` plays it on a second controller while `player.swinging`.
- **Wheel dial:** `OmnitrixDialScreen` rewritten: turning bezel (scroll, arrows/A-D), icons on a rotating ring, selected alien pops up as a green spinning 3D hologram (`client/alien/AlienHologram`, a `GeoObjectRenderer`). Click/Enter transforms, R or right-click reverts. Opens only when equipped. Texture from `tools/alien-gen/dial.py` → `textures/gui/omnitrix_wheel.png`.
- **Equip:** right-click the watch binds it for good (`equipped` in `OmnitrixSavedData`, synced to owner and trackers); empty-hand right-click on air opens the dial; `G` still works; wrist render layer on both loaders.
- **Acquisition and DNA (steps 4-5):** procedural crash-site crater with `omnitrix_pod` (drops the watch); Crafter recipe chain (`legendary_casing`, `black_diamond_lens`, `omnitrix_core` → watch) and Ben 10 gear moved into the Crafter; `dna_sources` in alien JSON; sneak + empty-hand right-click a source to unlock (`OmnitrixInteractions`, cooldown-gated).
- **Balance and ore ladder:** armour nerfed (XLR8 Speed III; Four Arms Strength II + Jump II; Heatblast fire res + flight; Legendary Strength I + Resistance II; jacket Resistance I). Ore rarity follows power (`ModOreFeatures`, `ModOrePlacements`; numbers in `docs/design/progression.md` §1). Fixed deepslate ruby/black diamond silk-touch loot.
- **Tests:** GameTest players now get a random UUID per run (the persisted GameTest world leaked Omnitrix state between runs). Scans use `isShiftKeyDown()`, not pose-based `isCrouching()`.
- **Review:** Sol (read-only) found nothing high-severity; fixed its dial-on-block and missing-cooldown findings. Crater writes stay within the 3x3 feature region.
- Routing: Opus (arms, dial, integration), Sonnet (balance/ore data, attack anims), Haiku (scout, diff check), Luna max (steps 4-5, equip), Sol medium (review).

### 2026-10-13: Step 3, Omnitrix transformation
- Added a GeckoLib `omnitrix_watch` item, dial screen and keybind, local green flash, and third-person alien player replacement renderer in `common/src/main/java/.../core`, `.../client/alien`, and `.../omnitrix`.
- Added server-authoritative saved unlocks, transformation, revert and timeout, plus JSON-defined alien dimensions and abilities. Forge and Fabric now sync owners/trackers and refresh hitboxes across login, tracking, dimension changes, and respawn. Tracker packets omit the owner's unlock list; the client cache clears on disconnect.
- Generated the watch item model and translations. Added shared GameTests for watch/unlock validation, dimensions/abilities, timeout/revert, and independent animation state for two transformed players, with wrappers on both loaders.
- Pushed implementation commit `891fc1c9` and opened PR #91 against `1.20.1`. Verified `:forge:runData`, `./gradlew build`, and 11/11 GameTests on each loader. Both client startup checks reached resource reload without a crash or mixin error before the final animation-state fix. First-person hands still use vanilla rendering, and transformed-player visuals were not checked in a live world.

### 2026-10-13: Omnitrix Crafter visual redesign
- Replaced the cube model with an eight-element console with an armored base, corner pylons, and raised dial (`models/block/omnitrix_crafter_device.json`). The Forge data provider now points the generated block and item model at it.
- Added `tools/crafter-assets/generate.py` for the block, GUI, recipe-button pixel art, and `docs/omnitrix-crafter-preview.png`, with the command documented in `docs/assets.md`. The screen now uses those assets instead of Minecraft's crafting-table textures and draws readable labels on the dark panel.
- Pushed commit `33f231a9` and opened PR #90 stacked on #89. Verified: `:forge:runData`, `build`, and both GameTest servers (8/8 each). Forge and Fabric clients reached resource loading. Visual inspection inside the game is still pending.

### 2026-10-13: Handoff follow-up PR
- PR #88 merged. Opened PR #89 for the four-file handoff commit `f46b1be5`; no game code or assets are in that PR.
- The user requested a more distinct, space-themed Ben 10 Omnitrix Crafter appearance. Visual work has not started.

### 2026-10-13: PR, version branch
- Opened PR #88 with three commits: port + multi-loader + data-driven aliens; 3D assets + generator; docs + skills.
- Fixed `.github/workflows/releases.yaml` (was calling a non-existent `shadowJar`; now uploads both loader jars).

### 2026-10-13: Step 2, data-driven aliens and abilities
- Ability system in `common/.../ability/`: types `effect`, `flight`, `attribute`, `no_fall_damage`; `AbilityTicker` starts/ticks/stops per player. Codec dispatch lives in `AbilityTypes.ABILITY_CODEC`, *not* on the `Ability` interface (class-init cycle).
- `CodecJsonReloadListener` loads `data/<ns>/aliens/*.json` and `data/<ns>/armor_sets/*.json`. Reference: `docs/data-aliens-and-abilities.md`.
- 10 alien JSONs (3 starters: Heatblast, Four Arms, XLR8). 5 armour-set JSONs replace 5 armour classes (items are plain `ArmorItem` now, ids unchanged). Armour values copy the old code exactly, only bugs fixed.
- `client/alien/AlienGeoModel` resolves geo/texture/animation paths by alien id. Common compiles against GeckoLib via `modCompileOnly` of the Forge artifact.
- GameTests use loader fake players (`FakePlayerFactory` / Fabric `FakePlayer`): vanilla's mock server player crashes on Forge and reports creative mode on Fabric.
- Wrote `docs/design/progression.md` (proposal only).

### 2026-10-13: Step 1, multi-loader layout
- `common/` (vanilla-only), `forge/` (ModDevGradle legacyforge 2.0.77), `fabric/` (Loom 1.9), `buildSrc/` conventions from MultiLoader-Template 1.20.1, Gradle 8.11.
- `RegistrationProvider`/`RegistryObject` + `IPlatformHelper` (ServiceLoader). Forge-only: Omnitrix Crafter recipe book; Fabric hides the button.
- Forge data run outputs to `common/src/generated/resources`, shipped in both jars.
- Fixed: duplicate creative-tab entries; ores never added to biomes (Forge biome modifiers + Fabric `BiomeModifications`).

### 2026-10-13: 1.19.4 → 1.20.1 port
- Forge 47.4.28, GeckoLib 4.8.4, Parchment 2023.09.03. Removed `realyusufismailcore` (user: "just a hassle"), Lombok, Logback.
- Fixed a dedicated-server crash (client classes in the mod class). Details: `docs/porting-1.20.1.md`.

### 2026-10-13: 3D assets
- `tools/alien-gen/` generates the 10 original aliens and the Omnitrix as GeckoLib models, baked textures (AO, bevels), glow masks, animations, dial icons and the flash. Docs: `docs/assets.md`. Preview renders go to `tools/alien-gen/out/` (gitignored).

## Decisions (with the user)

| Decision | Choice |
|---|---|
| Minecraft version | 1.20.1 |
| Loaders | Forge (jar also meant for NeoForge 1.20.1) + Fabric, one codebase |
| Shared-code approach | MultiLoader-Template + small platform interfaces; no Architectury API dependency |
| Alien definitions | JSON |
| Core library | removed for good in this mod; may revisit for other MC projects |
| Model routing | Opus does the Minecraft modding itself; Sonnet subagents apply bulk edits; Haiku scouts; Codex Luna max only for big detached jobs when asked |
| Git | branch per Minecraft version; PRs to `main`; commit/push only when asked |
| Omnitrix acquisition | Both the rare crash site and crafting give the same `omnitrix_watch` item |
| Equipping | Right-click the watch once to bind it permanently; it survives death and cannot be unequipped |
| Alien armour | Keep the sets for non-transformed players, nerfed (2026-10-14) |
| DNA unlocks | With the watch equipped, sneak and right-click a source with an empty main hand: wolf, budding amethyst, frog, bee, guardian, iron golem or phantom |
| Later progression | Null Void is the first dimension, built as endgame after the ore ladder and DNA unlocks; bosses (Kraab, Vilgax) come first |
| Step 6 summon route | Crafted Overworld beacon only; Chimera ship structure deferred; Kraab claw is a beacon ingredient (2026-10-14) |
| Step 7 Null Void | End-style floating islands, projector return point per player, 1/400-chunk fortress, permanent Master Control timeout removal (2026-10-14) |

## Next

1. 2.3.0: review and merge `t3/124-release` (Rustbucket, closes #124), then alien polish (#128).
2. In-game check on both loaders of everything in 2.3.0 so far (rift, Diagon, missions), and of the open 2.2.0 checklists (#121, #131-#134, #138, #140, #141, #163).
3. Wiki: boss previews (Vilgax, drone, Zs'Skayr, prisoner) as clips from `creatures.py`/`export_creatures.py`, same approach as `animate.py` (left out of #127).
4. For the user: whether to ship a 2.2.1 for the tool bug in 2.2.0 (swords deal 1 damage, the mod's pickaxes can't break stone; fixed in `1.20.1` by #180).

## Open questions

- Which of the old 2.3.0 Null Void research items (roadmap) to build.
- Does the NeoForge 1.20.1 client work? The server does.

## Gotchas

- Build with JDK 21 and an in-repo Gradle home: `export JAVA_HOME="$(/usr/libexec/java_home -v 21)" GRADLE_USER_HOME="$PWD/.gradle/user-home"`. A new worktree without a JDK 17 toolchain fails with `JvmVendorSpec IBM_SEMERU`: copy `jdks` and the caches from another worktree's `.gradle/user-home`.
- `common` can't see Forge/Fabric classes. Vanilla equivalents: `TagKey.create` (not `BlockTags.create`); anonymous `RecipeType` (not `RecipeType.simple`); `inventoryTick` (not `onArmorTick`); subclass protected tool constructors (`ModTools`).
- GeckoLib's Fabric build needs `com.eliotlash.mclib` from the GeckoLib Maven (allowed in `buildSrc/.../multiloader-common.gradle`).
- Fabric's GameTest server refuses to start with zero tests.
- GameTest saved data persists in `run/`; give test players fresh UUIDs (done in both wrappers).
- An old `run/` world can report "unidentified mappings" after items are removed; delete the GameTest world.
- `spotlessApply` runs before every compile and reformats Java.
- Fabric's GameTest server ignores datapack dimensions; test dimension travel on Forge only.
- `Item.Properties` can't have both `durability` and `stacksTo`; entity loot providers reject tables for non-living entities.

## How to update this file

- After each milestone (a step done, a PR opened, a decision made, a blocker found), add a dated entry at the top of **Done** with what changed, where (paths), and how it was verified. Update **Current state**, **Open questions** and **Next**.
- Record facts, not intentions: commands that passed, commit hashes, PR numbers. If something wasn't verified, say so.
- Keep it under about 250 lines: fold old entries into one-line summaries once they're merged.
- Durable rules belong in `CLAUDE.md`, data formats in `docs/`, this file holds the moving state.
