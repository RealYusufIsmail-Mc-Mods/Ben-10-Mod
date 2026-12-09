/*
 * Copyright 2026 Yusuf Ismail
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.github.realyusufismail.bentenmod.data.lang;

import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.common.LangKeys;
import io.github.realyusufismail.bentenmod.core.init.BlockInit;
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.core.init.ItemInit;
import net.minecraftforge.common.data.LanguageProvider;
import net.minecraft.data.DataGenerator;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import io.github.realyusufismail.bentenmod.platform.registry.RegistryObject;

public class ModEnLangProvider extends LanguageProvider {

    public ModEnLangProvider(DataGenerator gen) {
        super(gen.getPackOutput(), BenTenMod.MOD_ID, "en_us");
    }

    @Override
    protected void addTranslations() {
        // block
        block(BlockInit.LEGENDARY_BLOCK, "Legendary Block");
        block(BlockInit.OMNITRIX_BLOCK, "Omnitrix Block");
        block(BlockInit.BLACK_DIAMOND_BLOCK, "Black Diamond Block");
        block(BlockInit.INFINITUM_BLOCK, "Infinitun Block");
        block(BlockInit.FIRE_BLOCK, "FIre Block");
        block(BlockInit.SPEED_BLOCK, "Speed Block");
        block(BlockInit.RUBY_BLOCK, "Ruby Block");
        block(BlockInit.IMPERIUM_BLOCK, "Imperium Block");
        block(BlockInit.NULL_VOID_STONE, "Null Void Stone");
        block(BlockInit.NULL_VOID_STONE_BRICKS, "Null Void Stone Bricks");
        block(BlockInit.TAYDENITE_BLOCK, "Taydenite Block");
        block(BlockInit.PRISON_WALL, "Prison Wall");
        block(BlockInit.PLUMBER_HULL, "Plumber Hull");
        block(BlockInit.PRISON_VAULT, "Prison Vault");
        block(BlockInit.OmnitrixCrafter, "Omntrix Crafter");
        block(BlockInit.OMNITRIX_POD, "Omnitrix Pod");

        // ores
        block(BlockInit.IMPERIUM_ORE, "Imperium Ore");
        block(BlockInit.LEGENDARY_ORE, "Legendary Ore");
        block(BlockInit.BLACK_DIAMOND_ORE, "Black Diamond Ore");
        block(BlockInit.OMNITRIX_ORE, "Omnitrix Ore");
        block(BlockInit.FIRE_ORE, "Fire Ore");
        block(BlockInit.SPEED_ORE, "Speed Ore");
        block(BlockInit.RUBY_ORE, "Ruby Ore");
        block(BlockInit.INFINITUM_ORE, "Infinitun Ore");
        block(BlockInit.NULL_CRYSTAL_ORE, "Null Crystal Ore");
        block(BlockInit.TAYDENITE_ORE, "Taydenite Ore");

        // deepslate ores
        block(BlockInit.DEEPSLATE_IMPERIUM_ORE, "Deepslate Imperium Ore");
        block(BlockInit.DEEPSLATE_LEGENDARY_ORE, "Deepslate Legendary Ore");
        block(BlockInit.DEEPSLATE_BLACK_DIAMOND_ORE, "Deepslate Black Diamond Ore");
        block(BlockInit.DEEPSLATE_OMNITRIX_ORE, "Deepslate Omnitrix Ore");
        block(BlockInit.DEEPSLATE_SPEED_ORE, "Deepslate Speed Ore");
        block(BlockInit.DEEPSLATE_RUBY_ORE, "Deepslate Ruby Ore");
        // ingots
        item(ItemInit.LEGENDARY, "Legendary");
        item(ItemInit.OMNITRIX, "Omnitrix Ingot");
        item(ItemInit.FIRE, "Fire(ingot)");
        item(ItemInit.RUBY, "Ruby");
        item(ItemInit.SPEED, "Speed");
        item(ItemInit.BLACK_DIAMOND, "Black Diamond");
        item(ItemInit.BLACK_DIAMOND_SCRAP, "Black Diamond scrap");
        item(ItemInit.INFINITUM, "Infinitum");
        item(ItemInit.IMPERIUM, "Imperium");
        item(ItemInit.INFINITUM_SCRAP, "Infinitum scrap");
        item(ItemInit.RAW_IMPERIUM, "Raw Imperium");
        item(ItemInit.RAW_LEGENDARY, "Raw Legendaryy");
        item(ItemInit.RAW_OMNITRIX, "Raw Omnitrix");
        item(ItemInit.OMNITRIX_CORE, "Omnitrix Core");
        item(ItemInit.LEGENDARY_CASING, "Legendary Casing");
        item(ItemInit.BLACK_DIAMOND_LENS, "Black Diamond Lens");
        item(ItemInit.TAYDENITE, "Taydenite");

        add(Component.translatable("message.bentenmod.dna_already_sampled"), "DNA already sampled");
        add(Component.translatable("message.bentenmod.dna_sampled"), "DNA sampled: %s");
        add(Component.translatable("message.bentenmod.omnitrix_equipped"),
                "The Omnitrix locks onto your wrist");
        add(Component.translatable("message.bentenmod.omnitrix_already_equipped"),
                "Already wearing an Omnitrix");

        // tools
        item(ItemInit.SWORD, "ASCALON");
        item(ItemInit.AXE, "AXE SLAYER");
        item(ItemInit.HEATBLAST_SWORD, "Heatblast Sword");
        item(ItemInit.BLACK_DIAMOND_SWORD, "Black Diamond Sword");
        item(ItemInit.BLACK_DIAMOND_AXE, "Black Diamond Axe");
        item(ItemInit.BLACK_DIAMOND_PICKAXE, "Black Diamond Pickaxe");
        item(ItemInit.BLACK_DIAMOND_SHOVEL, "Black Diamond Shovel");
        item(ItemInit.BLACK_DIAMOND_HOE, "Black Diamond Hoe");
        item(ItemInit.INFINITUM_SWORD, "Infinitum Sword");
        item(ItemInit.INFINITUM_AXE, "Infinitum Axe");
        item(ItemInit.INFINITUM_PICKAXE, "Infinitum Pickaxe");
        item(ItemInit.INFINITUM_SHOVEL, "Infinitum Shovel");
        item(ItemInit.INFINITUM_HOE, "Infinitum Hoe");
        item(ItemInit.IMPERIUM_SWORD, "Imperium Sword");
        item(ItemInit.IMPERIUM_PICKAXE, "Imperium Pickaxe");
        item(ItemInit.IMPERIUM_PICKAXE_UPGRADED, "Ultamte Imperium Pickaxe");
        item(ItemInit.IMPERIUM_AXE, "Imperium Axe");

        // armour
        item(ItemInit.HELMET, "Knight helmet");
        item(ItemInit.CHESTPLATE, "Knight Chestplate");
        item(ItemInit.LEGGINGS, "Knight leggings");
        item(ItemInit.BOOTS, "Knight Boots");
        item(ItemInit.HEATBLAST_HELMET, "Heatblast helmet");
        item(ItemInit.HEATBLAST_CHESTPLATE, "Heatblast chestplate");
        item(ItemInit.HEATBLAST_LEGGINGS, "Heatblast leggings");
        item(ItemInit.HEATBLAST_BOOTS, "Heatblast boots");
        item(ItemInit.XLR8_HELMET, "xlr8 helmet");
        item(ItemInit.XLR8_CHESTPLATE, "xlr8 chestplate");
        item(ItemInit.XLR8_LEGGINGS, "xlr8 legging");
        item(ItemInit.XLR8_BOOTS, "xlr8 boots");
        item(ItemInit.FOURARMS_HELMET, "4Arms helmet");
        item(ItemInit.FOURARMS_CHESTPLATE, "4Arms chestplate");
        item(ItemInit.FOURARMS_LEGGINGS, "4Arms legging");
        item(ItemInit.FOURARMS_BOOT, "4Arms boots");
        item(ItemInit.INFINITUM_HELMET, "Infinitum helmet");
        item(ItemInit.INFINITUM_CHESTPLATE, "Infinitum chestplate");
        item(ItemInit.INFINITUM_LEGGINGS, "Infinitum legging");
        item(ItemInit.INFINITUM_BOOTS, "Infinitum boots");
        item(ItemInit.BLACK_DIAMOND_HELMET, "Black Diamond helmet");
        item(ItemInit.BLACK_DIAMOND_CHESTPLATE, "Black Diamond chestplate");
        item(ItemInit.BLACK_DIAMOND_LEGGINGS, "Black Diamond legging");
        item(ItemInit.BLACK_DIAMOND_BOOTS, "Black Diamond boots");

        // food
        item(ItemInit.OMNITRIX_APPLE, "Omnitrix Apple");
        item(ItemInit.ENCHANTED_OMNITRIX_APPLE, "Enchanted Omnitrix Apple");
        item(ItemInit.FIRE_APPLE, "Fire Apple");
        item(ItemInit.RUBY_APPLE, "Ruby Apple");

        // other items
        item(ItemInit.OMNITRIX_WATCH, "Omnitrix");
        item(ItemInit.KRAAB_CLAW, "Kraab Claw");
        item(ItemInit.VILGAX_CORE, "Vilgax Core");
        item(ItemInit.VILGAX_BEACON, "Vilgax Beacon");
        item(ItemInit.NULL_CRYSTAL, "Null Crystal");
        item(ItemInit.NULL_VOID_PROJECTOR, "Null Void Projector");
        item(ItemInit.MASTER_CONTROL, "Master Control");
        item(ItemInit.OMNITRIX_GUIDE, "Omnitrix Field Guide");
        item(ItemInit.NULL_GUARDIAN_MEMBRANE, "Null Guardian Membrane");
        item(ItemInit.PRISONER_CUFFS, "Prisoner Cuffs");
        item(ItemInit.CELL_KEY, "Cell Key");
        item(ItemInit.PLUMBER_BADGE, "Plumber Badge");
        item(ItemInit.PLUMBER_BLASTER, "Plumber Blaster");
        item(ItemInit.NULL_VOID_GLIDER, "Null Void Glider");
        item(ItemInit.PLUMBER_HELMET, "Plumber Helmet");
        item(ItemInit.PLUMBER_CHESTPLATE, "Plumber Chestplate");
        item(ItemInit.PLUMBER_LEGGINGS, "Plumber Leggings");
        item(ItemInit.PLUMBER_BOOTS, "Plumber Boots");
        add("tooltip.bentenmod.plumber_badge", "Missions arrive in a future update");
        add("message.bentenmod.prison_vault_key_required", "A cell key is required");
        add("biome.bentenmod.null_void", "Null Void");
        add("message.bentenmod.null_void_projector_failed",
                "The Null Void projector could not find a safe destination.");
        add("message.bentenmod.null_void_first_arrival",
                "The Null Void is a field of floating islands; a fall can be deadly. Use the Null Void Glider to control your descent.");
        add("message.bentenmod.null_void_rescued",
                "The Null Void currents throw you back to solid ground.");
        add("message.bentenmod.null_void_way_home",
                "To leave, use the Null Void Projector again and walk through the portal.");
        add("message.bentenmod.null_void_glider_given",
                "The Plumbers left you a Null Void Glider. Hold it while falling to glide.");
        add("message.bentenmod.null_void_glider_chest",
                "Your inventory is full, so a Null Void Glider is waiting in the chest beside you.");
        add("message.bentenmod.warden_defeated",
                "The warden dropped a Cell Key. Use it on the Prison Vault by the south door; the cells hold loot chests too.");
        add("message.bentenmod.null_void_nearest_island",
                "Nearest island: %s, about %s blocks %s of the lighted pad. Follow the particle trail.");
        add("message.bentenmod.null_void_no_island_nearby",
                "No island was found nearby. The lighted pad is safe; explore carefully and watch your footing.");
        add("direction.bentenmod.north", "north");
        add("direction.bentenmod.south", "south");
        add("direction.bentenmod.east", "east");
        add("direction.bentenmod.west", "west");
        add("direction.bentenmod.above", "above");
        add("direction.bentenmod.below", "below");
        add("message.bentenmod.master_control_requires_watch",
                "Equip the Omnitrix before activating Master Control.");
        add("message.bentenmod.master_control_applied",
                "Master Control unlocked every alien and removed the transformation timeout.");
        add("tooltip.bentenmod.master_control",
                "Unlocks all aliens and removes timeout and recharge; requires an equipped Omnitrix.");
        add("message.bentenmod.power_recharging", "Power recharging");
        add("message.bentenmod.power_ready_in", "%s ready in %s s");
        add("power.bentenmod.fireball", "Fireball");
        add("power.bentenmod.ground_slam", "Ground Slam");
        add("power.bentenmod.dash", "Dash");
        add("power.bentenmod.crystal_shard_volley", "Crystal Shards");
        add("power.bentenmod.slime_spit", "Slime Spit");
        add("power.bentenmod.pounce", "Pounce");
        add("power.bentenmod.lunge_bite", "Lunge Bite");
        add("power.bentenmod.emp_pulse", "EMP Pulse");
        add("power.bentenmod.phase", "Phase");
        add("power.bentenmod.analyse", "Analyse");
        add("power.bentenmod.cannon_roll", "Cannon Roll");
        add("power.bentenmod.vine_grab", "Vine Grab");
        add("power.bentenmod.ditto_split", "Split");
        add("power.bentenmod.eye_beam", "Eye Beam");
        add("power.bentenmod.thunder_clap", "Thunder Clap");
        add("message.bentenmod.omnitrix_recharging", "Recharging %s");
        add("message.bentenmod.omnitrix_timeout", "Omnitrix timed out. Recharging.");
        add("message.bentenmod.omnitrix_fail_safe",
                "Omnitrix fail-safe! Critical damage, changed back to human.");
        add("screen.bentenmod.omnitrix", "Omnitrix Dial");
        add("screen.bentenmod.guide", "Omnitrix Field Guide");
        add("screen.bentenmod.recharging", "Recharging %s");
        add("guide.bentenmod.page", "%s / %s");
        add("screen.bentenmod.revert", "Revert");
        add("screen.bentenmod.no_dna", "No alien DNA");
        add("message.bentenmod.omnitrix_not_equipped", "Equip an Omnitrix first: right-click it.");
        add("screen.bentenmod.dial_hint",
                "Scroll to turn the dial. Click or press Enter to transform.");
        add("screen.bentenmod.dial_hint_transformed",
                "Scroll to turn the dial. Enter to transform. H to revert, V to use power.");
        add("key.bentenmod.omnitrix", "Open Omnitrix Dial");
        add("key.bentenmod.use_alien_power", "Use Alien Power");
        add("key.bentenmod.use_alien_secondary_power", "Use Alien Second Power");
        add("key.bentenmod.revert_to_human", "Revert to Human");
        add("key.bentenmod.toggle_alien_panel", "Toggle Alien Panel");
        add("key.categories.bentenmod", "Ben 10 Mod");
        add("hud.bentenmod.power_line", "[%s] %s");
        add("hud.bentenmod.power_short", "[%s] %s");
        add("hud.bentenmod.ready", "Ready");
        add("hud.bentenmod.cooldown", "%ss");
        add("hud.bentenmod.ability.attribute", "%s %s");
        add("hud.bentenmod.ability.attribute_percent", "%s%% %s");
        add("hud.bentenmod.ability.effect", "%s %s");
        add("hud.bentenmod.ability.effect_plain", "%s");
        add("hud.bentenmod.ability.flight", "Flight");
        add("hud.bentenmod.ability.no_fall_damage", "No fall damage");
        add("hint.bentenmod.fourarms.guard", "Sneak: guard");
        add("hint.bentenmod.fourarms.combo", "4-hit combo");
        add("alien.bentenmod.heatblast", "Heatblast");
        add("alien.bentenmod.wildmutt", "Wildmutt");
        add("alien.bentenmod.diamondhead", "Diamondhead");
        add("alien.bentenmod.xlr8", "XLR8");
        add("alien.bentenmod.greymatter", "Grey Matter");
        add("alien.bentenmod.fourarms", "Four Arms");
        add("alien.bentenmod.stinkfly", "Stinkfly");
        add("alien.bentenmod.ripjaws", "Ripjaws");
        add("alien.bentenmod.upgrade", "Upgrade");
        add("alien.bentenmod.ghostfreak", "Ghostfreak");
        add("alien.bentenmod.cannonbolt", "Cannonbolt");
        add("alien.bentenmod.wildvine", "Wildvine");
        add("alien.bentenmod.ditto", "Ditto");
        add("alien.bentenmod.eyeguy", "Eye Guy");
        add("dialogue.bentenmod.vilgax.arrival.1", "The Omnitrix is finally within my reach, %s.");
        add("dialogue.bentenmod.vilgax.arrival.2",
                "I crossed the stars for that watch, %s. Surrender it.");
        add("dialogue.bentenmod.vilgax.phase_two.1", "Enough restraint. I will take it by force.");
        add("dialogue.bentenmod.vilgax.phase_two.2",
                "You have tested my patience. Now face my strength.");
        add("dialogue.bentenmod.vilgax.drone_wave.1", "Drones, close every escape route.");
        add("dialogue.bentenmod.vilgax.drone_wave.2", "Swarm the field. Leave no opening.");
        add("dialogue.bentenmod.vilgax.drone_wave.3", "Reinforcements, pin them down.");
        add("dialogue.bentenmod.vilgax.desperate.1",
                "I have conquered worlds. I will not fall here.");
        add("dialogue.bentenmod.vilgax.desperate.2",
                "This battle will not be the end of my campaign.");
        add("dialogue.bentenmod.vilgax.player_kill.1", "Your weakness has bought me time.");
        add("dialogue.bentenmod.vilgax.player_kill.2",
                "One less obstacle between me and the Omnitrix.");
        add("dialogue.bentenmod.vilgax.death.1", "Remember this defeat. I will return stronger.");
        add("dialogue.bentenmod.vilgax.death.2", "You have delayed me, not ended me.");
        add("dialogue.bentenmod.kraab.arrival.1",
                "Your watch has a price, and I collect in full, %s.");
        add("dialogue.bentenmod.kraab.arrival.2", "No place to hide, %s. I have your trail.");
        add("dialogue.bentenmod.kraab.low_health.1",
                "I have crawled out of worse fights than this.");
        add("dialogue.bentenmod.kraab.low_health.2",
                "You will have to work harder to put me down.");
        add("dialogue.bentenmod.kraab.death.1", "The contract ends here. The hunt does not.");
        add("dialogue.bentenmod.kraab.death.2", "Keep the prize. Someone will come asking for it.");
        add("dialogue.bentenmod.zsskayr.sighting.1", "You wandered too close to the dark, %s.");
        add("dialogue.bentenmod.zsskayr.sighting.2", "I felt you cross the threshold, %s.");
        add("dialogue.bentenmod.zsskayr.summon.1", "Prisoners, the gates are open. Answer me.");
        add("dialogue.bentenmod.zsskayr.summon.2", "The cells are yours. Make this world afraid.");
        add("dialogue.bentenmod.zsskayr.blink.1", "You cannot strike a shadow twice.");
        add("dialogue.bentenmod.zsskayr.blink.2", "Look again. I am already elsewhere.");
        add("dialogue.bentenmod.zsskayr.death.1", "The void keeps what it claims. I will return.");
        add("dialogue.bentenmod.zsskayr.death.2", "This body fades. The darkness remains.");
        add("dialogue.bentenmod.warden.sighting.1", "Unauthorized presence detected, %s.");
        add("dialogue.bentenmod.warden.sighting.2",
                "Intruder recorded, %s. Compliance is required.");
        add("dialogue.bentenmod.warden.summon.1",
                "Cells open. Return the intruders to their chains.");
        add("dialogue.bentenmod.warden.summon.2",
                "Security response active. Prisoners, contain them.");
        add("dialogue.bentenmod.warden.death.1", "Containment has failed. The prison will endure.");
        add("dialogue.bentenmod.warden.death.2", "Security unit offline. The cells remain sealed.");
        add("guide.bentenmod.chapter.getting_started.title", "Getting started");
        add("guide.bentenmod.chapter.getting_started.body",
                "The Omnitrix transforms you into an alien. Find or craft the watch, then right-click it once to equip it. Your first forms are Heatblast, Four Arms and XLR8.");
        add("guide.bentenmod.chapter.finding_the_omnitrix.title", "Finding the Omnitrix");
        add("guide.bentenmod.chapter.finding_the_omnitrix.body",
                "Search for a crash site and break its pod to get the watch. Or use the Omnitrix Crafter: make Legendary Casing from Legendary ingots and iron, and a Black Diamond Lens from glass and Black Diamond. Combine both with Omnitrix ingots for an Omnitrix Core, then craft the watch from the core, leather and iron nuggets.");
        add("guide.bentenmod.chapter.equipping_the_dial.title", "Equipping and the dial");
        add("guide.bentenmod.chapter.equipping_the_dial.body",
                "Right-click the watch once to bind it permanently. Press G or right-click air with an empty hand to open the dial. Turn the wheel and select a form. Press H to revert to human, or V to use your alien's active power.");
        add("guide.bentenmod.chapter.aliens_and_dna.title", "Aliens and DNA");
        add("guide.bentenmod.chapter.aliens_and_dna.body",
                "Heatblast: Fireball, starter. Four Arms: Ground Slam, starter. XLR8: Dash, starter. Diamondhead: Crystal Shard Volley, budding amethyst. Stinkfly: Slime Spit, bee. Wildmutt: Pounce, wolf. Ripjaws: Lunge Bite, guardian. Upgrade: EMP Pulse, iron golem. Ghostfreak: Phase, phantom. Grey Matter: Analyse, frog.");
        add("guide.bentenmod.chapter.more_aliens.title", "More aliens");
        add("guide.bentenmod.chapter.more_aliens.body",
                "Cannonbolt: Cannon Roll, turtle. Wildvine: Vine Grab, vines or flowering azalea. Ditto: Split, slime. Eye Guy: Eye Beam, spider. Cannonbolt bowls mobs over, Wildvine pulls mobs or swings to blocks, Ditto's clones draw enemies off, and Eye Guy's beam sets targets alight.");
        add("guide.bentenmod.chapter.timeout_and_recharge.title", "Timeout and recharge");
        add("guide.bentenmod.chapter.timeout_and_recharge.body",
                "A normal transformation lasts five minutes. The countdown appears near your hotbar and warns you during the final ten seconds. When time runs out, the watch reverts and recharges for one minute. Reverting early avoids recharge. Master Control removes both limits.");
        add("guide.bentenmod.chapter.ores_and_armour.title", "Ores and armour");
        add("guide.bentenmod.chapter.ores_and_armour.body",
                "Mine Speed, Ruby, Black Diamond, Imperium, Omnitrix and Legendary ores in the Overworld. Fire and Infinitum ores are in the Nether. Smelt ores into ingots, then use the Crafter for Ben 10 tools, the Omnitrix parts and alien armour sets.");
        add("guide.bentenmod.chapter.bosses.title", "Bosses");
        add("guide.bentenmod.chapter.bosses.body",
                "Kraab is a bounty hunter that can track an equipped Omnitrix. Defeat him for a claw. Craft the Vilgax Beacon from the claw and rare materials to summon Vilgax; his second phase calls in drones.");
        add("guide.bentenmod.chapter.null_void.title", "The Null Void");
        add("guide.bentenmod.chapter.null_void.body",
                "Defeat Vilgax for a Vilgax Core. The Omnitrix Crafter combines it with Infinitum into a Null Void Projector. Use the projector to open a portal to the Null Void; use it again there to open a portal home. Search its rare fortress for Zs'Skayr. Floating prisons hold loot chests, and the warden's Cell Key opens the Prison Vault.");
        add("guide.bentenmod.chapter.master_control.title", "Master Control");
        add("guide.bentenmod.chapter.master_control.body",
                "Zs'Skayr drops Master Control. Equip the Omnitrix, then right-click the item. Master Control unlocks every alien and permanently removes transformation timeout and recharge.");
        item(EntityTypesInit.CRAB_SPAWN_EGG, "Crab Spawn Egg");
        item(EntityTypesInit.VILGAX_SPAWN_EGG, "Vilgax Spawn Egg");
        item(EntityTypesInit.VILGAX_DRONE_SPAWN_EGG, "Vilgax Drone Spawn Egg");
        add("message.bentenmod.vilgax_beacon_failed",
                "The beacon can only summon Vilgax in a clear space in the Overworld.");
        add("creativetab.bentenmod", "Ben Ten Item Group");
        add(LangKeys.OMNITRIX_DESCRIPTION,
                "A custom crafting table used to create special items such as the Omnitrix.");
        add(LangKeys.OMNITRIX_SCREEN, "Omnitrix Craftier");
        entity(EntityTypesInit.CRAB_ENTITY.get(), "crab");
        entity(EntityTypesInit.VILGAX_ENTITY.get(), "Vilgax");
        entity(EntityTypesInit.VILGAX_DRONE_ENTITY.get(), "Vilgax Drone");
        entity(EntityTypesInit.NULL_VOID_PRISONER.get(), "Null Void Prisoner");
        entity(EntityTypesInit.ZS_SKAYR_ENTITY.get(), "Zs'Skayr");
        entity(EntityTypesInit.NULL_GUARDIAN.get(), "Null Guardian");
        entity(EntityTypesInit.LEPIDOPTERAN.get(), "Lepidopterran Scout");
        entity(EntityTypesInit.PRISON_WARDEN.get(), "Prison Warden");
        entity(EntityTypesInit.DITTO_CLONE.get(), "Ditto Clone");

        // advancements
        add(Component.translatable("advancements.bentenmod.root.title"), "Download Ben ten mod");
        add(Component.translatable("advancements.bentenmod.root.description"),
                "Thank you for downloading my mod");
        // black diamond advancements
        add(Component.translatable("advancements.bentenmod.black_diamond_block.title"),
                "Made Black Diamond Block");
        add(Component.translatable("advancements.bentenmod.black_diamond_block.description"),
                "You have made a Black Diamond block using nine Black Diamond ingot.");
        add(Component.translatable("advancements.bentenmod.black_diamond_ingot.title"),
                "Made Black Diamond Ingo");
        add(Component.translatable("advancements.bentenmod.black_diamond_ingot.description"),
                "You have made an Black Diamond ingot which means you can use a smithing table to convert diamond tool or armour to black diamond.");
        add(Component.translatable("advancements.bentenmod.black_diamond_scrap.title"),
                "Mined Black Diamond and received Black Diamond scrap");
        add(Component.translatable("advancements.bentenmod.black_diamond_scrap.description"),
                "Get 3 more to be able to make an ingot to make armour and tools in smithing table.");
        add(Component.translatable("advancements.bentenmod.black_diamond_tools.title"),
                "Made all the black diamond Tools");
        add(Component.translatable("advancements.bentenmod.black_diamond_tools.description"),
                "You have made all the black diamond tool set which is better than diamond");
        add(Component.translatable("advancements.bentenmod.black_diamond_armour.title"),
                "Made all the black diamond armour set");
        add(Component.translatable("advancements.bentenmod.black_diamond_armour.description"),
                "You have made all the black diamond armour set which is better than diamond.");
        // legendary advancements
        add(Component.translatable("advancements.bentenmod.legendary_block.title"),
                "Made a Legendary block");
        add(Component.translatable("advancements.bentenmod.legendary_block.description"),
                "You are rich enough to make a Legendary Block");
        add(Component.translatable("advancements.bentenmod.knight_armour.title"),
                "Made knight armour");
        add(Component.translatable("advancements.bentenmod.knight_armour.description"),
                "You have the most powerful armour. All hall the strongest knight");
        add(Component.translatable("advancements.bentenmod.legendary_ingot.title"),
                "Smelted Legendary ore");
        add(Component.translatable("advancements.bentenmod.legendary_ingot.description"),
                "You smelted legendary ore and now you can make a sword and armour");
        add(Component.translatable("advancements.bentenmod.legendary_ore.title"),
                "Mined Legendary ore");
        add(Component.translatable("advancements.bentenmod.legendary_ore.description"),
                "You just mined one of the most OP ores in the game");
        // speed advancements
        add(Component.translatable("advancements.bentenmod.speed_ingot.title"),
                "You have mined speed ore and can now craft XLR8");
        add(Component.translatable("advancements.bentenmod.speed_ingot.description"),
                "you have speed");
        add(Component.translatable("advancements.bentenmod.speed_block.title"),
                "You have made a Speed Block");
        add(Component.translatable("advancements.bentenmod.speed_block.description"),
                "You have made a Speed Block using nine speed ingots");
        add(Component.translatable("advancements.bentenmod.xlr8_armour.title"), "you are now XLR8");
        add(Component.translatable("advancements.bentenmod.xlr8_armour.description"),
                "You are now the fastest player/entity in the game WOW!");
        // imperium advancements
        add(Component.translatable("advancements.bentenmod.imperium_ore.title"),
                "Mined Imperium ore");
        add(Component.translatable("advancements.bentenmod.imperium_ore.description"),
                "You have mined an ore which is better than iron ore.");
        add(Component.translatable("advancements.bentenmod.imperium_ingot.title"),
                "Smelted Imperium ore");
        add(Component.translatable("advancements.bentenmod.imperium_ingot.description"),
                "You have smelted imperium ore and now can craft armour and items");
        add(Component.translatable("advancements.bentenmod.imperium_block.title"),
                "Smelted Legendary ore");
        add(Component.translatable("advancements.bentenmod.imperium_block.description"),
                "You smelted legendary ore and now you can make a sword and armour");
        add(Component.translatable("advancements.bentenmod.imperium_tools.title"),
                "Made all the Imperium Tools");
        add(Component.translatable("advancements.bentenmod.imperium_tools.description"),
                "You have made all the imperium tool set which is better than iron");
        add(Component.translatable("advancements.bentenmod.upgraded_imperium_pickaxe.title"),
                "Made the Upgraded Imperium Pickaxe");
        add(Component.translatable("advancements.bentenmod.upgraded_imperium_pickaxe.description"),
                "You have made the Upgraded Imperium Pickaxe which is better than the normal Imperium Pickaxe");
        // ruby advancements
        add(Component.translatable("advancements.bentenmod.ruby_ore.title"), "Mined Ruby ore");
        add(Component.translatable("advancements.bentenmod.ruby_ore.description"),
                "You just mined one of the most OP ores in the game which gives you the ability to craft an apple which gives you ultimate regeneration.");
        add(Component.translatable("advancements.bentenmod.ruby_ingot.title"), "Smelted Ruby ore");
        add(Component.translatable("advancements.bentenmod.ruby_ingot.description"),
                "you smelted Ruby ore");
        add(Component.translatable("advancements.bentenmod.ruby_block.title"), "Made Ruby block");
        add(Component.translatable("advancements.bentenmod.ruby_block.description"),
                "you made a ruby block and can now make a ruby apple which gives you regeneration for a long time");
        add(Component.translatable("advancements.bentenmod.ruby_apple.title"), "Made Ruby Apple");
        add(Component.translatable("advancements.bentenmod.ruby_apple.description"),
                "you have a made a very op apple. Which gives regeneration for a long time");
        add(Component.translatable("advancements.bentenmod.ruby_axe.title"),
                "Made the fastest axe in the game");
        add(Component.translatable("advancements.bentenmod.ruby_axe.description"),
                "you have made the fastest axe in the game. Nice");
        // omnitrix advancements
        add(Component.translatable("advancements.bentenmod.omnitrix_ore.title"),
                "Mined Omnitrix ore");
        add(Component.translatable("advancements.bentenmod.omnitrix_ore.description"),
                "You just mined one of the most OP ores in the game which gives you the ability to craft certain apples.");
        add(Component.translatable("advancements.bentenmod.omnitrix_ingot.title"),
                "Smelted Omnitrix ore");
        add(Component.translatable("advancements.bentenmod.omnitrix_ingot.description"),
                "You smelted Omnitrix ore and now you can make an the omnitrix apple which will give unbelievable power.");
        add(Component.translatable("advancements.bentenmod.omnitrix_block.title"),
                "Made a Omnitrix block");
        add(Component.translatable("advancements.bentenmod.omnitrix_block.description"),
                "you have made omnitrix block which unlocks a certain enchanted apple.");
        add(Component.translatable("advancements.bentenmod.omnitrix_apple.title"),
                "Made an Omnitrix apple");
        add(Component.translatable("advancements.bentenmod.omnitrix_apple.description"),
                "You have a made an apple stronger than a normal golden apple");
        add(Component.translatable("advancements.bentenmod.enchanted_omnitrix_apple.title"),
                "You have a made an apple stronger than a normal golden apple.");
        add(Component.translatable("advancements.bentenmod.enchanted_omnitrix_apple.description"),
                "You have a made an apple stronger than no other apart from a secrete apple.");
        // fire advancements
        add(Component.translatable("advancements.bentenmod.fire_ore.title"), "Mined fire ore");
        add(Component.translatable("advancements.bentenmod.fire_ore.description"),
                "You just mined one of the most OP ores in the game.");
        add(Component.translatable("advancements.bentenmod.fire_ingot.title"), "Smelted Fire Ore");
        add(Component.translatable("advancements.bentenmod.fire_ingot.description"),
                "You are now able to make a fire apple and Heatblast.");
        add(Component.translatable("advancements.bentenmod.fire_block.title"), "Made a Fire block");
        add(Component.translatable("advancements.bentenmod.fire_block.description"),
                "You have crafted a fire block.");
        add(Component.translatable("advancements.bentenmod.fire_apple.title"), "Made a Fire Apple");
        add(Component.translatable("advancements.bentenmod.fire_apple.description"),
                "You are immunte to fire now.");
        add(Component.translatable("advancements.bentenmod.heatblast_armour.title"),
                "you are now Heatblast");
        add(Component.translatable("advancements.bentenmod.heatblast_armour.description"),
                "You are now able to fly and are resistant to fire");
        add(Component.translatable("advancements.bentenmod.heatblast_sword.title"),
                "you have made Heatblast sword");
        add(Component.translatable("advancements.bentenmod.heatblast_sword.description"),
                "You have made a sword which gives you the ability to set a mob/entity on fire by hitting it.");
        // copper
        add(Component.translatable("advancements.bentenmod.copper_ingot.title"),
                "Obtained Copper inogt");
        add(Component.translatable("advancements.bentenmod.copper_ingot.description"),
                "You have obtained copper ingot by slaying Kraab");
        add(Component.translatable("advancements.bentenmod.copper_block.title"),
                "Made a Copper block");
        add(Component.translatable("advancements.bentenmod.copper_block.description"),
                "You just made a copper block");
        // ininitum advancements
        add(Component.translatable("advancements.bentenmod.infinitum_scrap.title"),
                "Mined Infinitum and received Infinitum scrap");
        add(Component.translatable("advancements.bentenmod.infinitum_scrap.description"),
                "Get 3 more to be able to make an ingot to make armour and tools in smithing table.");
        add(Component.translatable("advancements.bentenmod.infinitum_ingot.title"),
                "Made an Infinitum Ingot");
        add(Component.translatable("advancements.bentenmod.infinitum_ingot.description"),
                "You have made an Infinitum ingot which means you can use a smithing table to convert netherite tool or armour to infinitum.");
        add(Component.translatable("advancements.bentenmod.infinitum_block.title"),
                "Made an Infinitum block");
        add(Component.translatable("advancements.bentenmod.infinitum_block.description"),
                "You have crafted an Infinitum block.");
        add(Component.translatable("advancements.bentenmod.infinitum_armour.title"),
                "Made all the Infinitum armour set");
        add(Component.translatable("advancements.bentenmod.infinitum_armour.description"),
                "You have made all the Infinitum armour set which is better than Black diamond and netherite.");
        add(Component.translatable("advancements.bentenmod.infinitum_tools.title"),
                "Made all the Infinitum Tools");
        add(Component.translatable("advancements.bentenmod.infinitum_tools.description"),
                "You have made all the Infinitum tool set which is better than Black Diamond and Netherite.");
    }

    protected <T extends Item> void item(RegistryObject<T> entry, String name) {
        add(entry.get(), name);
    }

    protected <T extends Block> void block(RegistryObject<T> entry, String name) {
        add(entry.get(), name);
    }

    protected <T extends Entity> void entity(EntityType<?> key, String name) {
        add(key.getDescriptionId(), name);
    }

    protected void add(Component translatableComponent, String lang) {
        super.add(translatableComponent.getString(), lang);
    }
}
