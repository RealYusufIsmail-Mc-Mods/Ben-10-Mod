# Aliens, armour sets and abilities (data reference)

Aliens and armour-set bonuses are data, not Java. Files live in `common/src/main/resources/data/bentenmod/` (or any data pack) and reload with `/reload`. A file that fails to parse is logged (`Skipping aliens bentenmod:foo: ...`) and skipped; the rest still load.

## Abilities

Passive powers, used by both aliens and armour sets. Each is an object with a `type`:

| type | Fields | Effect |
|---|---|---|
| `bentenmod:effect` | `effect` (e.g. `minecraft:speed`), `amplifier` (default 0 = level I) | keeps the potion effect on the player, hidden particles, icon shown |
| `bentenmod:flight` | `speed` (default 0.05 = creative speed) | creative-style flight; removed when the source ends (unless creative/spectator) |
| `bentenmod:attribute` | `attribute` (e.g. `minecraft:generic.attack_damage`), `operation` (`addition`, `multiply_base`, `multiply_total`; default `addition`), `amount` | attribute modifier while active; health is clamped when it ends |
| `bentenmod:no_fall_damage` | no fields | cancels fall damage |

Abilities start when their source becomes active, tick every server tick, and stop when it ends (`AbilityTicker`). New types go in `common/.../ability/type/` and are listed in `AbilityTypes`.

## Armour sets: `data/<ns>/armor_sets/<name>.json`

```json
{
  "pieces": {
    "head": "bentenmod:heatblast_helmet",
    "chest": "bentenmod:heatblast_chestplate",
    "legs": "bentenmod:heatblast_leggings",
    "feet": "bentenmod:heatblast_boots"
  },
  "abilities": [
    { "type": "bentenmod:effect", "effect": "minecraft:fire_resistance" },
    { "type": "bentenmod:flight", "speed": 0.1 }
  ]
}
```

Every listed piece must be worn. A set can list fewer slots (the jacket lists only `chest`). Armour items themselves are plain `ArmorItem`s; all behaviour is here.

## Aliens: `data/<ns>/aliens/<id>.json`

```json
{
  "width": 0.7,
  "height": 2.1,
  "unlocked_by_default": true,
  "duration_ticks": 6000,
  "recharge_ticks": 1200,
  "power": { "type": "bentenmod:fireball", "cooldown_ticks": 5 },
  "secondary_power": { "type": "bentenmod:thunder_clap", "cooldown_ticks": 160 },
  "dna_sources": {
    "entities": ["minecraft:wolf"],
    "blocks": ["minecraft:budding_amethyst"]
  },
  "abilities": [
    { "type": "bentenmod:effect", "effect": "minecraft:fire_resistance" },
    { "type": "bentenmod:flight", "speed": 0.06 }
  ]
}
```

| Field | Default | Meaning |
|---|---|---|
| `width`, `height` | required | hitbox in blocks while transformed |
| `abilities` | `[]` | passive abilities while transformed |
| `unlocked_by_default` | `false` | a new Omnitrix starts with this alien (currently Heatblast, Four Arms, XLR8) |
| `duration_ticks` | `6000` (5 min) | how long a transformation lasts before the Omnitrix times out |
| `recharge_ticks` | `1200` (60 s) | how long the Omnitrix blocks another transformation after a timeout |
| `power` | absent | optional active power used by the V key; its codec is dispatched by `type` |
| `dna_sources` | empty entity and block lists | entity type and block ids that can be scanned to unlock this alien |

Active powers use `data/<ns>/aliens/<id>.json` and share the same dispatched codec pattern as
passive abilities. The optional `cooldown_ticks` field is measured in server ticks.

| type | Default cooldown | Effect |
|---|---:|---|
| `bentenmod:fireball` | 5 | launches a damaging fireball |
| `bentenmod:ground_slam` | 40 | damages and knocks back nearby enemies |
| `bentenmod:dash` | 10 | bursts forward and prevents fall damage briefly |
| `bentenmod:crystal_shard_volley` | 8 | fires three non-pickup shards |
| `bentenmod:slime_spit` | 8 | fires a slowing, poisoning spit projectile |
| `bentenmod:pounce` | 20 | leaps forward, damages close enemies and reveals nearby mobs |
| `bentenmod:lunge_bite` | 15 | bites a mob in reach, with extra damage in water |
| `bentenmod:emp_pulse` | 100 | damages, slows and weakens hostile mobs and golems |
| `bentenmod:phase` | 100 | turns invisible and clears nearby mob targets briefly |
| `bentenmod:analyse` | 100 | reveals nearby mobs and grants Haste and Night Vision |
| `bentenmod:cannon_roll` | 60 | rolls forward for 1.5 s at high speed, hitting and knocking back mobs, and stops at walls |
| `bentenmod:vine_grab` | 40 | raycast 16 blocks: pulls a mob to you, or pulls you to a block; no cooldown if nothing is hit |
| `bentenmod:ditto_split` | 300 | spawns two 15 s Ditto clones that hostile mobs target and that punch weakly |
| `bentenmod:eye_beam` | 30 | hitscan laser up to 24 blocks that damages and ignites its target |
| `bentenmod:cosmic_ray` | 200 | after a 1 s charge, a ray up to 48 blocks: 20 damage, plus 8 within 3 blocks of where it lands; breaks no blocks |
| `bentenmod:howl` | 80 | a 12-block sonic cone: 6 damage, strong knockback and short Slowness |
| `bentenmod:bandage_grab` | 60 | 16 blocks: pulls a mob in, 4 damage and 3 s of heavy Slowness; never pulls the player; no cooldown if nothing is caught |
| `bentenmod:lightning_strike` | 40 | 20 blocks: 8 damage, then jumps to up to 3 more hostile mobs within 5 blocks for 6, 4 and 3 |
| `bentenmod:thunder_clap` | 160 | a 6-block cone: 10 damage, knockback and 2 s of heavy Slowness; breaks glass and leaves with mob griefing on |
| `bentenmod:flame_jet` | 120 | 1.5 s of fire from both palms, following the crosshair: a 7-block cone, 4 damage three times and 4 s of fire; lights no blocks; not under water |
| `bentenmod:tail_sweep` | 60 | everything within 3.5 blocks (5 in water, above and below too): 10 damage, knocked away |
| `bentenmod:stomp` | 160 | only from the ground: what stands on ground within 10 blocks (3 up or down) takes 14 damage and is thrown up; goes through walls, breaks nothing |
| `bentenmod:ice_beam` | 100 | hitscan beam up to 20 blocks: 5 damage, puts out fire, 3 s of heavy Slowness and vanilla freezing |
| `bentenmod:seed_bombs` | 100 | three lobbed seeds, each bursting for 5 damage within 2.5 blocks; breaks no blocks; gone after 100 ticks |
| `bentenmod:tornado_spin` | 140 | 2 s whirl while still able to run: pulls in what is within 5 blocks, 3 damage every half second, then throws it out |
| `bentenmod:leap` | 80 | only from the ground: a long leap where he looks (about 12 blocks on flat ground), then 8 damage and a push within 3 blocks of the landing; no fall damage until he is down again; a jump that goes nowhere lands where he is; water or 60 ticks in the air end it without a hit |
| `bentenmod:dive` | 100 | only in the air: up to 25 ticks where he looks; the first mob or block ends it with 12 damage and Slowness within 2.5 blocks; he comes out hovering |
| `bentenmod:shell_guard` | 160 | up to 3 s shut in the shell: cannot walk or jump, takes 80% less damage (not of damage that gets past armour or invulnerability) and throws melee attackers back; the key again opens it early, and Cannon Roll rolls out of it |
| `bentenmod:climb_and_hide` | 240 | 10 s: climbs walls he walks into, holds on while sneaking, no fall damage; sneaking also hides him and mobs lose track; a hit he deals ends it, as does an arrow or thrown thing he launches during it |
| `bentenmod:slip_past` | 200 | 3 s: melee and projectiles pass through him, arrows fly on; explosions, magic, fire, falls and the void still hurt (the blast of SixSix's missile counts as a projectile, so it misses him too); a hit he deals by hand or power, a hit from something he shoots or throws during it, or Bandage Grab, ends it |
| `bentenmod:magnetic_pull` | 120 | 12 blocks, in sight: pulls dropped items, experience, mobs wearing or holding the item tag `bentenmod:magnetic`, iron golems and the `bentenmod:war_machines` tag; arrows in flight drop; no damage; no cooldown if there is nothing to move |
| `bentenmod:crystal_wall` | 240 | a wall 5 wide and 3 high, 3 blocks ahead and square to the nearest compass direction, 7 ticks after the key; each column starts at the floor within 2 blocks of his feet; fills only air, plants and a single layer of snow, never fluids or where something stands; no column on farmland or a dirt path, and no block beside a cactus; needs permission to build; the `bentenmod:crystal_wall` blocks drop nothing and crumble after 200 ticks; no cooldown if not one block fits |
| `bentenmod:scent_track` | 200 | every living thing within 32 blocks, walls or not, glows for 8 s and a message says how many; his own pets don't count; the glow goes if he leaves the form; no cooldown if there is nothing |
| `bentenmod:scare` | 160 | mobs within 8 blocks that he can see forget their target and run for 5 s, primed creepers calm down (one lit with flint and steel still explodes, as he can't put it out); a sitting pet or a leashed animal only loses its target; other players he may harm get 3 s of Darkness and Slowness; leaving the form ends it all, taking off only what this scare gave; no damage; mobs that don't path on foot (slimes, shulkers, flying mobs) only lose their target; no cooldown if nobody is there |
| `bentenmod:take_over` | 300 | what he looks at within 8 blocks. A mob in the entity type tag `bentenmod:controllable_machines` fights for him for 20 s: what he last hit, else what last hit him, else the nearest hostile within 16 that it or he can see, and follows him otherwise; it can't hurt him; using it on another frees the first. A furnace, smoker or blast furnace finishes one item at once, with or without fuel. Anything else is refused without cooldown |
| `bentenmod:recall_clones` | 100 | every clone of his within 64 blocks jumps back and gives up to 3 health, in proportion to what the clone had; no cooldown with no clones |

`power` is used with V and `secondary_power` with B; either field takes any type. Bosses and fixed things (the
entity type tag `bentenmod:unshakable`, or knockback resistance 1 or more) take the damage of the powers from
`flame_jet` on, but are not moved, stunned or frozen by them, and Vine Grab and Bandage Grab can't pull them.
Magnetic Pull is the one exception: it moves iron golems and war machines whatever their knockback resistance,
unless they are tagged `bentenmod:unshakable`. Take Over does the same for what is in `controllable_machines`, and
Scare leaves unshakable mobs alone.

`dna_sources` is optional. A player holding the Omnitrix can scan a listed living entity or block
while not transformed. The server persists and syncs the unlock; repeated scans do not add a second
unlock.

The built-in scan sources are Wildmutt (`minecraft:wolf`), Diamondhead
(`minecraft:budding_amethyst`), Grey Matter (`minecraft:frog`), Stinkfly (`minecraft:bee`), Ripjaws
(`minecraft:guardian`), Upgrade (`minecraft:iron_golem`), Ghostfreak (`minecraft:phantom`), Cannonbolt (`minecraft:turtle`), Wildvine
(`minecraft:vine`, `minecraft:flowering_azalea`), Ditto (`minecraft:slime`), Eye Guy (`minecraft:spider`), Way Big (`minecraft:warden`), Blitzwolfer
(`minecraft:fox`), Snare-oh (`minecraft:husk`) and Frankenstrike (`minecraft:zombie_villager`,
`minecraft:lightning_rod`).

The alien's id (`bentenmod:heatblast`) also selects its client assets through `AlienGeoModel`: `geo/alien/<id>.geo.json`, `textures/entity/alien/<id>.png` (+ `_glowmask`), `animations/<id>.animation.json`. Those come from `tools/alien-gen` (see `docs/assets.md`).

Aliens and transformation are implemented in step 3. Their DNA sources are loaded with the alien
definitions and checked by the GameTests.

## Giant forms

A form taller than 4 blocks (Way Big, 8) is handled by `omnitrix/GiantForm`: the watch refuses to
transform where the hitbox doesn't fit (shifting the player up to 0.9 sideways or 1 up first), and
changes them back without a recharge if a login or dimension change leaves them without room. While
in the form they step up 1.25 blocks, reach 6 blocks further and have the third-person camera 10
blocks further back. Forge does reach with its attributes and Fabric with mixins.

## Current values

Armour sets are gear for non-transformed players and were nerfed on 2026-10-14 (XLR8 Speed III, Four Arms Strength II + Jump Boost II, Heatblast fire resistance + flight + no fall damage, Legendary Strength I + Resistance II, Jacket Resistance I). Three old bugs are fixed: the Four Arms set works, the Legendary set needs every piece, and Heatblast flight ends when the armour comes off. Rationale is in `docs/design/progression.md`.
