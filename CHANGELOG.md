# Changelog

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/), and this project adheres
to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.20.1-2.3.1] - Unreleased

### Fixed
- Joining a server could fail because Omnitrix Crafter recipes were sent without their category (#232). Broken since
  2.1.0. Only the server needs the update.
- Forge: joining a server failed because the server didn't know about the Omnitrix Crafter's recipe book. Broken since
  2.0.0. Only the server needs the update.

## [1.20.1-2.3.0] - 31/12/2026

### Added
- The Plumber, a friendly officer who stands in wrecked outposts in the Null Void and hands out missions.
  - Right-click him to accept a mission, turn it in or drop it. You can have 3 at a time, and progress shows above the
    hotbar. The Plumber Badge opens the same list anywhere, for checking progress.
  - Eight missions, from securing the outpost to beating Diagon. Some can be done again. Rewards are Taydenite,
    Plumber gear and experience.
  - Missions are JSON, so data packs can add their own.
  - A Plumber data core item, found in outpost and prison vault chests.
  - "Deputised" and "Officer of the Year" advancements for your first mission and for all of them, and a Field
    Guide page.
- Nine advancements that go with the Field Guide (#213): reading the guide, using a second power, turning into Way Big,
  defeating a Forever Knight, a Techadon, SixSix and both of Animo's mutants, opening the Prison Vault, and firing a
  Rustbucket missile. Each is shown on its page in the book. Nothing done before the update counts.
- Second powers on the second power key (B) for six more aliens. Bosses take the damage but stay put.
  - Heatblast: Flame Jet, a stream of fire from both hands. It does not work under water.
  - Ripjaws: Tail Sweep, which knocks away everything around him, further in water.
  - Way Big: Stomp, a shock through the ground that throws up whatever stands near.
  - Eye Guy: Ice Beam, which freezes and slows what it hits and puts out fire.
  - Wildvine: Seed Bombs, three seeds thrown from his back that burst.
  - XLR8: Tornado Spin, which drags enemies round him and flings them out.
- Second powers for six more aliens, built round movement and defence.
  - Blitzwolfer: Leap, a long jump that hits what he lands among.
  - Stinkfly: Dive, a headfirst swoop that bursts into slime on whatever it meets.
  - Cannonbolt: Shell Guard, which shuts him in his shell, soaks most damage and throws attackers back.
  - Grey Matter: Climb and Hide, which lets him climb walls, and turn invisible while sneaking.
  - Snare-oh: Slip Past, which lets blows and arrows go through him.
  - Frankenstrike: Magnetic Pull, which drags in dropped items, mobs wearing metal and machines, and knocks arrows
    out of the air.
- Second powers for the last five aliens, so every alien now has two.
  - Diamondhead: Crystal Wall, a wall of crystal in front of him that crumbles after 10 seconds.
  - Wildmutt: Scent Track, which makes every living thing within 32 blocks glow, even behind walls.
  - Ghostfreak: Scare, which sends mobs running and leaves other players slowed and in the dark.
  - Upgrade: Take Over, which turns a Vilgax drone or an iron golem to his side for 20 seconds, or finishes an item in
    a furnace at once.
  - Ditto: Recall, which brings his clones back and heals him for each.
- Diagon, the last fight of the original series, in his own rift.
  - A Rift Key opens a green portal to the rift, and an exit gate brings you home. Falling off puts you back on the
    arrival platform, and dying there does not cost you the key.
  - Diagon starts as a colossus healed by four heart shrines: he slams, sends rings across the floor, calls down red
    lightning and raises tentacles. At half health he becomes a serpent that bites, blinks and rains acid. Hold Ascalon
    with a shield raised to send his lightning back. He can't be shot from further away than his lightning reaches.
  - He calls up the Lucubra, which climbs walls and leaps onto your head unless you wear a helmet, and the Esoterica,
    cultists who step between dimensions to come back behind you.
  - Diagon won't wake in Peaceful: the rift and its exit gate are there, and the fight starts once the difficulty is
    turned up. Turning it down during a fight makes him unhurtable until it is turned back up.
  - When he falls, one Celestialsapien DNA drops for each player in the rift and a second exit gate opens near the
    middle. Nothing uses the DNA yet. If everyone leaves or dies first, the next visit starts the fight over.
  - A "The Heart Stops" advancement, Field Guide pages, and spawn eggs for Diagon, the Lucubra and the Esoterica. A
    Diagon from a spawn egg drops no DNA.
- The Rustbucket, Grandpa Max's RV, which you can drive.
  - Craft it in the Omnitrix Crafter: three iron blocks on top; glass, Legendary Casing, glass; coal block, blast
    furnace, coal block. Right-click the ground to park it.
  - Four seats. Right-click to get in and sneak to get out. The third-person camera sits further back while you are
    aboard.
  - Drive with your movement keys, and sprint for thrusters. It climbs one-block ledges and floats on water and lava.
    The driver sees its health, energy and speed on screen.
  - At the wheel, the power key (V) fires laser cannons and ramming with the thrusters lit hurts. A Missile Pod (a
    Techadon Core, two TNT, two iron blocks and a dispenser) adds homing missiles on the second power key (B).
  - It is locked to you: others can ride, but not drive or open its 54 storage slots until you share it by
    right-clicking it with a Plumber Badge. Your inventory key (E) opens the storage from a seat, or your own
    inventory if you aren't allowed in the storage.
  - Iron ingots repair it. At no health it is a wreck until repaired, not destroyed. To pack it up, empty its storage, have
    everyone get out, then sneak and hit it with an empty hand.
  - A "Road Trip" advancement, Field Guide pages and engine sounds.

### Changed
- The Omnitrix Field Guide is rebuilt as an open book (#212). Six tabs down the side (Start here, Aliens, Items and
  crafting, Enemies, Bosses and places, Plumbers & Rustbucket), a list on the left page and one entry on the right,
  with short labelled facts instead of blocks of text.
  - Every alien has its own entry: the turning alien, both powers with your own keys, where its DNA comes from and
    whether you have unlocked it. On a server you have joined, the book shows the aliens that come with the mod.
  - Click, use the mouse wheel, or use the arrow keys or WASD. The book reopens where you left it.
  - Entries show the advancements that belong to them as Goals, ticked off as you earn them.

### Fixed
- The green flash when you transform fills the screen as one burst instead of repeating as small ones, and the sparks no
  longer hang in front of your eyes in first person (#218).
- A quick tap of a power key always counts, also when the game stutters (#220).
- You arrive in the Null Void facing over the island, not its edge, so walking on out of the portal is safe (#222).
- The powers panel no longer cuts its words off in a small window (#223).
- Advancement texts that did not match the game (#213): the Omnitrix Watch and both Omnitrix Apples can be found as
  well as crafted, Black Diamond and Infinitum are crafted from scrap and gold, not smelted, Ruby Ore needs Silk Touch,
  the "Ruby axe" is the Axe Slayer, and two mission texts have their full stop.
- Wildvine and Snare-oh now tell you when there is nothing to grab, instead of doing nothing without a word.
- Your alien's glowing parts, such as Heatblast's flames, Upgrade's circuits and the Omnitrix badge, now glow in the
  dark, as Ditto's clones already did. This includes the arm you see in first person.
- Aliens that fly can still fly, and potion effects still work, after travelling to or from the Null Void.
- The mod's own swords, axes, pickaxes, shovels and hoes now do the damage, swing and mine like diamond or netherite
  tools. Before, swords dealt 1 damage and pickaxes could not break stone.
- The key for turning back into a human (H) now works while the dial is open, as its hint says, and the hint shows the
  key you have set.
- The Omnitrix no longer fills the corner of the screen while you hold it.
- Blocking Vilgax's slam or a mutant frog's tongue now stops you being thrown or dragged.
- Fixed the alien showing at full size for a moment before it grows when you transform.
- Changed how mobs with glowing parts, such as Vilgax and the Forever Knight, are drawn, so that shader packs don't
  show them see-through. Their glowing parts still shine, and the rest of them now gets darker at night and flashes red
  when hit, like other mobs.

## [1.20.1-2.2.0] - 27/12/2026

All of the original series' aliens, a watch that saves your life, and new enemies who want to take it.

### Added
- Eight aliens: Cannonbolt, Wildvine, Ditto, Eye Guy, Way Big, Blitzwolfer, Snare-oh and Frankenstrike. Way Big is
  8 blocks tall and needs room to transform.
- Fail-safe: a hit that would kill you as an alien turns you human with 3 hearts instead. The watch then recharges for
  5 minutes, or 1 minute with Master Control.
- Four Arms has a four-hit combo, a guard stance that cuts damage from the front, and a thunder clap on a second power
  key.
- A transformation scene: you raise the watch, the dial pops up and you slam it. Sneak or attack to skip it.
- New enemies: Forever Knights, the Techadon robot, Animo's mutant frog and bat, and SixSix, a flying bounty hunter who
  comes for anyone wearing the Omnitrix.
- The Omnitrix cow, which drops Omnitrix apples.
- A panel at the top right shows your alien's powers, keys and cooldowns. While you are human it shows how to open the
  dial and whether the watch is ready. J changes or hides it.
- A new advancement tree that follows the Omnitrix story, with a second tab for materials.

### Changed
- Every alien has elbows, knees and new movement, attack and power animations.
- Vilgax and the other mobs move with weight, plant their feet, look at their target and collapse when they die.
  Vilgax's attacks are easier to read.
- The dial shows ten aliens at a time, the original ten first. Up, Down, the number keys or the tabs change section.
  It opens on the last alien you picked.
- Right-clicking the air opens the dial only while you are human with both hands empty. As an alien, press G.
- Diamondhead fires crystal shards instead of arrows, Stinkfly spits slime, and shots leave the hand or mouth.
- The creative tab is sorted, with the Omnitrix first. Omnitrix items have new icons, and tools have cleaner textures.

### Fixed
- The dial did not always open on a quick right-click when the game was slow, for example after a respawn.
- Arriving in the Null Void could drop you into an endless fall, and mobs could spawn in empty space.
- Heatblast's fire and Stinkfly's poison no longer affect other players when PvP is off.
- Kraab no longer comes for players in Creative, or when mob spawning is off. His name is no longer "crab".
- On Fabric, aliens now have their own hitbox size.

## [1.20.1-2.1.0] - 15/10/2026

The Null Void is now a more dangerous place to explore, with new creatures, prison structures and Plumber gear.

### Added
- Null Void prisoners hunt in packs, flank players, flee when badly hurt and sometimes fight each other.
- Null Guardians patrol the islands and pull targets in with a tractor beam. Lepidopterran scouts dive-bomb and spit
  slowing slime.
- Floating prison blocks hold prisoner spawners, a prison warden and a key-locked loot vault. Wrecked Plumber outposts
  contain supply chests.
- Taydenite ore and storage blocks, guardian membranes, prisoner cuffs, cell keys and Plumber loot.
- A Plumber blaster, Null Void glider and full Plumber armour set, with recipes and set bonuses.
- Flight animations: Heatblast flies like a rocket with a flame trail, Stinkfly beats his wings, Ghostfreak drifts.
- XLR8 has a sprint animation (leaned forward, legs a blur, arms swept back, tail streaming) with a blue speed streak
  and kicked-up dust behind him. Sprinting fast enough, he runs across water; slow down or sneak and he drops in.
- Transformed camera height now follows each alien's hitbox. Every transformation has a green particle burst and a
  third-person morph; reverts use green or red bursts.
- Holding the power key repeats powers when they are ready. Alien powers have tuned cooldowns and a cooldown bar.
- The Null Void Projector opens a walkable portal that pulls in nearby creatures and items, with arrival guidance for
  the Null Void's floating islands.
- Vilgax, Kraab, Zs'Skayr and the prison warden speak to nearby players during fights.
- The Plumber blaster fires a fixed-damage energy bolt instead of an arrow.
- Prison cells hold loot chests. The Prison Vault now gives diamonds, more taydenite, Null Crystals and Infinitum, two
  Plumber armour pieces, a blaster or glider, and golden apples (sometimes an enchanted one).
- Your first trip to the Null Void hands you a Null Void Glider (in a chest beside you if your inventory is full).
- Beating the prison warden tells nearby players to use its Cell Key on the vault. Every Null Void arrival shows how to
  get home (use the projector again), and the guide book explains it.

### Changed
- Stinkfly's flying wingbeat is slower and wider, so the flap is visible.
- The Null Void landing pad is lit by sea lanterns at its corners instead of a tall end-rod pillar.
- Armour and tool stats follow the ore ladder. Starter sets are around iron, Legendary and Black Diamond around
  diamond, Infinitum around netherite; no armour piece gives more than 8 points. Black Diamond tools are diamond tier,
  Infinitum and Imperium netherite tier.

### Fixed
- The Null Void had no islands between about 150 and 1,000 blocks from its centre (it reused the End's island layout),
  and the projector ignored islands in chunks that hadn't loaded yet, so most trips ended on the emergency pad. The
  Null Void now has its own floating islands everywhere, and arrivals land on the nearest one. Chunks generated
  before this update stay empty, so explore new areas or use a new world.
- The "nearest island" hint pointed at the emergency pad itself ("about 0 blocks").
- Flying mobs (Zs'Skayr, Vilgax drones, Null Guardians, Lepidopterrans) crashed the game when they took off.
- Leggings gave more armour than chestplates (values were in the wrong slot order).
- Mod armour wore out about twice as fast as vanilla armour of the same tier.
- Heatblast fireballs now damage fire-immune bosses, and Plumber armour resolves its namespaced textures.
- The power key (V) stopped working after dying or changing dimension, and the transformation animation could stick
  after changing dimension as an alien.

## [1.20.1-2.0.1] - 15/10/2026

### Fixed
- The game crashed when Zs'Skayr or a Vilgax drone took off from the ground.

## [1.20.1-2.0.0] - 14/10/2026

A rebuild of the mod for Minecraft 1.20.1 on Forge and Fabric, with a working Omnitrix.

### Added
- **Fabric support.** One mod for Forge (and NeoForge 1.20.1) and Fabric. Requires GeckoLib.
- **The Omnitrix.** Find it in a rare crash-site crater or build it in the Omnitrix Crafter. Right-click to strap it
  on for good. Open the dial with `G` or by right-clicking the air with an empty hand.
- **10 aliens in 3D:** Heatblast, Four Arms, XLR8, Diamondhead, Grey Matter, Ripjaws, Stinkfly, Upgrade, Wildmutt and
  Ghostfreak. Each has its own size, abilities, first-person arms and attack animation.
- **Alien powers on `V`:** Heatblast's fireballs, Four Arms' ground slam, XLR8's dash and more.
- **`H` to change back** to human.
- **DNA scanning:** unlock aliens by sneaking and right-clicking creatures and blocks with an empty hand.
- **Transformation timer:** 5 minutes per transformation with an on-screen countdown, then a 60-second recharge.
- **Omnitrix Field Guide:** a book every new player gets that explains the mod.
- **Bosses:**
  - **Kraab** hunts you down after you first equip the watch.
  - **Vilgax** comes when you use a Vilgax Beacon. He has two phases and sends drones.
  - **Zs'Skayr** waits in the Null Void.
- **The Null Void:** a new dimension of floating islands with escaped prisoners, null crystals and rare fortresses.
  Get there with the Null Void Projector.
- **Master Control:** dropped by Zs'Skayr. Unlocks every alien and removes the time limit.
- In creative mode, every alien is on the dial.

### Changed
- Alien armour sets are weaker. Ores are rarer the more powerful they are.
- The Omnitrix Crafter has a new look, and Ben 10 gear is crafted in it.
- New Omnitrix icon and a watch model on the player's wrist.

### Fixed
- Ores now generate in the world.
- Deepslate ruby and black diamond ores drop correctly with Silk Touch.
- Dying while transformed no longer leaves you stuck as the alien.

## [1.19.4-1.0.0] - 20/08/2023

### Ported to 1.19.4
### Fixed issue with a recipe book
### Fixed issue with omnitrix crafter
### Smiting table recipies removed till I make my own smiting table
### Fixed issue with omnitrix crafter

## [1.19.3-1.0.4] - 25/02/2023

### Fixed an issue where blocks where unminable

## [1.19.3-1.0.3] - 22/01/2023

## updated updateJSONURL

## [1.19.3-1.0.2] - 22/01/2023

## Fixed some bugs.
## Added custom recipe book

## [1.19.3-1.0.1] - 25/12/2022

### Tweaked some things with recipes
### Update RealYusufIsmail core version

## [1.19.3-1.0.0] - 22/12/2022

### Ported to 1.19.3
### Re Coded Ore Generation
### Removed vilgax. Will be added back in the future

## [1.19.1-1.0.0]
### Ported to 1.19.1. Some changes include:
#### TranslationTextComponent changed to Component.translatable
#### The way ore generation works has changed massively

## [1.17.1-1.10] - 25/09/2021

### Ported to 1.17.1. Everything works apart from the custom table. Will be fixed in the next version. Does not require Patchouli for 1.17.1 but will in 1.18. Still requires my core mod RealYusufIsmail Core.

## [1.16.5-1.17] - 19/06/2021

### Fixed some models and added a custom smithing table. Removed experimental features and four arms. Added Jei support still in beta. New alien coming soon. 1.17 forge coming soon which means i can start making 1.17. New alien table coming soon. Final release for another week or 2 weeks. Changes can be seen on GitHub in my 1.17-beta brach. I am working really hard on this so please consider supporting me by donating to my goFundMe. The omnitrix idea has been delayed might come out in 2022 or in December while i learn how to make it plus i am learning Java and i do this in my spare time and consider joining my discord. The link is https://discord.gg/kbVDCfvVKe. Thats all for this update.
