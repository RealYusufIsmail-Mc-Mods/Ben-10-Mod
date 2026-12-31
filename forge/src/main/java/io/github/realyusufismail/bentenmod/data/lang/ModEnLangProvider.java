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
        block(BlockInit.INFINITUM_BLOCK, "Infinitum Block");
        block(BlockInit.FIRE_BLOCK, "Fire Block");
        block(BlockInit.SPEED_BLOCK, "Speed Block");
        block(BlockInit.RUBY_BLOCK, "Ruby Block");
        block(BlockInit.IMPERIUM_BLOCK, "Imperium Block");
        block(BlockInit.NULL_VOID_STONE, "Null Void Stone");
        block(BlockInit.NULL_VOID_STONE_BRICKS, "Null Void Stone Bricks");
        block(BlockInit.TAYDENITE_BLOCK, "Taydenite Block");
        block(BlockInit.PRISON_WALL, "Prison Wall");
        block(BlockInit.PLUMBER_HULL, "Plumber Hull");
        block(BlockInit.CRYSTAL_WALL, "Crystal Wall");
        block(BlockInit.PRISON_VAULT, "Prison Vault");
        block(BlockInit.OmnitrixCrafter, "Omnitrix Crafter");
        block(BlockInit.OMNITRIX_POD, "Omnitrix Pod");

        // ores
        block(BlockInit.IMPERIUM_ORE, "Imperium Ore");
        block(BlockInit.LEGENDARY_ORE, "Legendary Ore");
        block(BlockInit.BLACK_DIAMOND_ORE, "Black Diamond Ore");
        block(BlockInit.OMNITRIX_ORE, "Omnitrix Ore");
        block(BlockInit.FIRE_ORE, "Fire Ore");
        block(BlockInit.SPEED_ORE, "Speed Ore");
        block(BlockInit.RUBY_ORE, "Ruby Ore");
        block(BlockInit.INFINITUM_ORE, "Infinitum Ore");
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
        item(ItemInit.RAW_LEGENDARY, "Raw Legendary");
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
        item(ItemInit.FOREVER_KNIGHT_SWORD, "Forever Knight Sword");
        item(ItemInit.TECHADON_CORE, "Techadon Core");
        item(ItemInit.SIXSIX_WRIST_BLADE, "SixSix's Wrist Blade");
        item(ItemInit.RUSTBUCKET, "Rustbucket");
        item(ItemInit.MISSILE_POD, "Missile Pod");
        item(ItemInit.ANIMO_MUTAGEN, "Animo Mutagen");
        item(ItemInit.IMPERIUM_PICKAXE, "Imperium Pickaxe");
        item(ItemInit.IMPERIUM_PICKAXE_UPGRADED, "Ultimate Imperium Pickaxe");
        item(ItemInit.IMPERIUM_AXE, "Imperium Axe");

        // armour
        item(ItemInit.HELMET, "Knight Helmet");
        item(ItemInit.CHESTPLATE, "Knight Chestplate");
        item(ItemInit.LEGGINGS, "Knight Leggings");
        item(ItemInit.BOOTS, "Knight Boots");
        item(ItemInit.HEATBLAST_HELMET, "Heatblast Helmet");
        item(ItemInit.HEATBLAST_CHESTPLATE, "Heatblast Chestplate");
        item(ItemInit.HEATBLAST_LEGGINGS, "Heatblast Leggings");
        item(ItemInit.HEATBLAST_BOOTS, "Heatblast Boots");
        item(ItemInit.XLR8_HELMET, "XLR8 Helmet");
        item(ItemInit.XLR8_CHESTPLATE, "XLR8 Chestplate");
        item(ItemInit.XLR8_LEGGINGS, "XLR8 Leggings");
        item(ItemInit.XLR8_BOOTS, "XLR8 Boots");
        item(ItemInit.FOURARMS_HELMET, "Four Arms Helmet");
        item(ItemInit.FOURARMS_CHESTPLATE, "Four Arms Chestplate");
        item(ItemInit.FOURARMS_LEGGINGS, "Four Arms Leggings");
        item(ItemInit.FOURARMS_BOOT, "Four Arms Boots");
        item(ItemInit.INFINITUM_HELMET, "Infinitum Helmet");
        item(ItemInit.INFINITUM_CHESTPLATE, "Infinitum Chestplate");
        item(ItemInit.INFINITUM_LEGGINGS, "Infinitum Leggings");
        item(ItemInit.INFINITUM_BOOTS, "Infinitum Boots");
        item(ItemInit.BLACK_DIAMOND_HELMET, "Black Diamond Helmet");
        item(ItemInit.BLACK_DIAMOND_CHESTPLATE, "Black Diamond Chestplate");
        item(ItemInit.BLACK_DIAMOND_LEGGINGS, "Black Diamond Leggings");
        item(ItemInit.BLACK_DIAMOND_BOOTS, "Black Diamond Boots");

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
        item(ItemInit.RIFT_KEY, "Rift Key");
        item(ItemInit.ECTONURITE_SHARD, "Ectonurite Shard");
        item(ItemInit.CELESTIALSAPIEN_DNA, "Celestialsapien DNA");
        add("tooltip.bentenmod.rift_key", "Opens the way to Diagon's rift");
        add("message.bentenmod.rift_key_no_room", "There is no room for a rift portal here.");
        add("message.bentenmod.rift_portal_open", "Your last rift portal is still open.");
        add("message.bentenmod.rift_key_returned", "The rift gives your Rift Key back.");
        add("message.bentenmod.grab_missed", "There is nothing here you can grab.");
        add("message.bentenmod.recall_no_clones", "You have no clones to recall.");
        add("message.bentenmod.rift_leave_fight", "Hold %s to leave the fight.");
        add("message.bentenmod.rift_rescued", "The rift pulls you back to the arrival platform.");
        add("message.bentenmod.rift_peaceful", "Diagon won't wake in Peaceful.");
        add("message.bentenmod.diagon_too_far", "Diagon is too far away to feel that.");
        add("message.bentenmod.rustbucket_no_room", "No room to park here");
        add("message.bentenmod.rustbucket_locked", "This Rustbucket is locked");
        add("message.bentenmod.rustbucket_not_owner", "Only the owner can share it");
        add("message.bentenmod.rustbucket_shared", "Anyone can use your Rustbucket now");
        add("message.bentenmod.rustbucket_private", "Only you can use your Rustbucket now");
        add("message.bentenmod.rustbucket_storage_full", "Empty the storage first");
        add("message.bentenmod.rustbucket_riders", "Everyone has to get out first");
        add("message.bentenmod.rustbucket_wreck", "It's a wreck. Repair it first");
        add("message.bentenmod.rustbucket_too_big", "You're too big for the Rustbucket");
        add("message.bentenmod.rustbucket_full", "No seat free");
        add("message.bentenmod.rustbucket_no_powers", "Not from in here");
        add("message.bentenmod.rustbucket_no_energy", "Not enough energy");
        add("message.bentenmod.rustbucket_no_pod", "No Missile Pod fitted");
        add("message.bentenmod.rustbucket_has_pod", "It already has a Missile Pod");
        add("message.bentenmod.rustbucket_pod_not_owner", "Only the owner can fit it");
        add("message.bentenmod.rustbucket_pod_blocked", "Something is in the pod's way");
        // the second is for a driver holding a renamed item
        add("death.attack.bentenmod.rustbucket", "%1$s was taken out by %2$s's Rustbucket");
        add("death.attack.bentenmod.rustbucket.item", "%1$s was taken out by %2$s's Rustbucket");
        add("message.bentenmod.rustbucket_health", "Rustbucket health: %s / %s");
        add("hud.bentenmod.rustbucket.health", "HP");
        add("hud.bentenmod.rustbucket.energy", "EN");
        add("hud.bentenmod.rustbucket.speed", "SPD");
        add("hud.bentenmod.rustbucket.missile", "MSL");
        add("hud.bentenmod.rustbucket.blocks_a_second", "%sm/s");
        add("hud.bentenmod.rustbucket.seconds", "%ss");
        add("hud.bentenmod.rustbucket.ready", "READY");
        add("hud.bentenmod.rustbucket.low", "LOW");
        add("hud.bentenmod.rustbucket.wreck", "WRECK");
        add("message.bentenmod.rift_projector_refused",
                "The Null Void Projector does not work inside the rift.");
        add("message.bentenmod.rift_beacon_refused",
                "The Vilgax Beacon's signal cannot leave the rift.");
        add("tooltip.bentenmod.ectonurite_shard", "A cold splinter of Zs'Skayr");
        add("tooltip.bentenmod.celestialsapien_dna", "For later. Nothing uses it yet.");
        add("biome.bentenmod.diagon_rift", "Diagon Rift");
        item(ItemInit.PLUMBER_BADGE, "Plumber Badge");
        item(ItemInit.PLUMBER_DATA_CORE, "Plumber Data Core");
        item(ItemInit.PLUMBER_BLASTER, "Plumber Blaster");
        item(ItemInit.NULL_VOID_GLIDER, "Null Void Glider");
        item(ItemInit.PLUMBER_HELMET, "Plumber Helmet");
        item(ItemInit.PLUMBER_CHESTPLATE, "Plumber Chestplate");
        item(ItemInit.PLUMBER_LEGGINGS, "Plumber Leggings");
        item(ItemInit.PLUMBER_BOOTS, "Plumber Boots");
        addMissions();
        add("tooltip.bentenmod.plumber_badge", "Right-click to check your missions");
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
        add("power.bentenmod.cosmic_ray", "Cosmic Ray");
        add("power.bentenmod.howl", "Sonic Howl");
        add("power.bentenmod.bandage_grab", "Bandage Grab");
        add("power.bentenmod.lightning_strike", "Lightning Strike");
        add("power.bentenmod.flame_jet", "Flame Jet");
        add("power.bentenmod.tail_sweep", "Tail Sweep");
        add("power.bentenmod.stomp", "Stomp");
        add("power.bentenmod.ice_beam", "Ice Beam");
        add("power.bentenmod.seed_bombs", "Seed Bombs");
        add("power.bentenmod.tornado_spin", "Tornado Spin");
        add("message.bentenmod.flame_jet_wet", "Too wet for fire here.");
        add("message.bentenmod.stomp_airborne", "You can only stomp on the ground.");
        add("power.bentenmod.leap", "Leap");
        add("power.bentenmod.dive", "Dive");
        add("power.bentenmod.shell_guard", "Shell Guard");
        add("power.bentenmod.climb_and_hide", "Climb and Hide");
        add("power.bentenmod.slip_past", "Slip Past");
        add("power.bentenmod.magnetic_pull", "Magnetic Pull");
        add("power.bentenmod.crystal_wall", "Crystal Wall");
        add("power.bentenmod.scent_track", "Scent Track");
        add("power.bentenmod.scare", "Scare");
        add("power.bentenmod.take_over", "Take Over");
        add("power.bentenmod.recall_clones", "Recall");
        add("message.bentenmod.crystal_wall_no_room", "There is no room for a wall there.");
        add("message.bentenmod.scent_track", "Living things nearby: %s");
        add("message.bentenmod.scent_track_none", "You smell nothing.");
        add("message.bentenmod.take_over_refused", "There is no machine there to take over.");
        add("message.bentenmod.take_over_furnace", "There is nothing in there to smelt.");
        add("message.bentenmod.leap_airborne", "You can only leap from the ground.");
        add("message.bentenmod.dive_grounded", "You can only dive in the air.");
        add("message.bentenmod.omnitrix_no_room",
                "Not enough room for that form. Find open ground.");
        add("message.bentenmod.omnitrix_no_room_reverted",
                "No room here for that form, so the watch changed you back.");
        add("message.bentenmod.omnitrix_recharging", "Recharging %s");
        add("message.bentenmod.omnitrix_timeout", "Omnitrix timed out. Recharging.");
        add("message.bentenmod.omnitrix_fail_safe",
                "Omnitrix fail-safe! Critical damage, changed back to human.");
        add("screen.bentenmod.omnitrix", "Omnitrix Dial");
        add("screen.bentenmod.guide", "Omnitrix Field Guide");
        add("screen.bentenmod.recharging", "Recharging %s");
        add("screen.bentenmod.revert", "Revert");
        add("screen.bentenmod.no_dna", "No alien DNA");
        add("message.bentenmod.omnitrix_not_equipped", "Equip an Omnitrix first: right-click it.");
        add("screen.bentenmod.dial_hint",
                "Scroll to turn the dial. Click or press Enter to transform.");
        add("screen.bentenmod.dial_hint_transformed",
                "Scroll to turn the dial. Enter to transform, %s to revert.");
        add("screen.bentenmod.dial_hint_sections",
                "Scroll to turn. Up and Down change section. Click or Enter to transform.");
        add("screen.bentenmod.dial_hint_transformed_sections",
                "Scroll to turn. Up and Down change section. Enter to transform, %s to revert.");
        add("key.bentenmod.omnitrix", "Open Omnitrix Dial");
        add("key.bentenmod.use_alien_power", "Use Alien Power");
        add("key.bentenmod.use_alien_secondary_power", "Use Alien Second Power");
        add("key.bentenmod.revert_to_human", "Revert to Human");
        add("key.bentenmod.toggle_alien_panel", "Toggle Alien Panel");
        add("key.categories.bentenmod", "Ben 10 Mod");
        add("hud.bentenmod.power_line", "[%s] %s");
        add("hud.bentenmod.power_short", "[%s] %s");
        add("hud.bentenmod.ready", "Ready");
        add("hud.bentenmod.open_dial", "Open the dial");
        add("hud.bentenmod.open_dial_use", "or %s");
        add("hud.bentenmod.open_dial_empty_hand", "empty hands, at air");
        add("hud.bentenmod.cooldown", "%ss");
        add("hud.bentenmod.active", "Active %ss");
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
        add("alien.bentenmod.waybig", "Way Big");
        add("alien.bentenmod.blitzwolfer", "Blitzwolfer");
        add("alien.bentenmod.snareoh", "Snare-oh");
        add("alien.bentenmod.frankenstrike", "Frankenstrike");
        add("dialogue.bentenmod.diagon.arrival.1", "A speck, come to be swallowed. How kind.");
        add("dialogue.bentenmod.diagon.arrival.2",
                "I was old before your sun was lit. Kneel, or be stepped on.");
        add("dialogue.bentenmod.diagon.arrival.3", "Another little hero. I have eaten so many.");
        add("dialogue.bentenmod.diagon.severed.1", "Cut it. I have eternity to grow more.");
        add("dialogue.bentenmod.diagon.severed.2", "You dare bleed a god?");
        add("dialogue.bentenmod.diagon.severed.3", "A scratch. You will pay for it in years.");
        add("dialogue.bentenmod.diagon.phase_two.1",
                "That shell was for worship. This shape is for eating.");
        add("dialogue.bentenmod.diagon.phase_two.2", "You wished to see me. Now look.");
        add("dialogue.bentenmod.diagon.acid_rain.1", "Let the sky digest you.");
        add("dialogue.bentenmod.diagon.acid_rain.2", "Run for your little roofs.");
        add("dialogue.bentenmod.diagon.death.1", "An ending. So that is what one feels like.");
        add("dialogue.bentenmod.diagon.death.2", "Small thing. You have shut a very old mouth.");
        add("dialogue.bentenmod.diagon.desperate.1", "I cannot lose. I have not yet ended.");
        add("dialogue.bentenmod.diagon.desperate.2",
                "This is nothing. Gods do not fall to specks.");
        add("message.bentenmod.diagon_acid_rain", "Get under cover!");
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
        add("dialogue.bentenmod.sixsix.arrival.1", "Contract: one Omnitrix. Holder: %s.");
        add("dialogue.bentenmod.sixsix.arrival.2",
                "Target found, %s. The watch pays the same with or without the arm.");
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
        add("guide.bentenmod.unlocked", "Unlocked");
        add("guide.bentenmod.locked", "Not unlocked yet");
        add("guide.bentenmod.power_line", "%s (%s)");
        add("guide.bentenmod.dna_start", "Yours from the start");
        add("guide.bentenmod.dna_or", "%s or %s");
        add("guide.bentenmod.dna_none", "No DNA to scan");
        add("guide.bentenmod.category.start", "Start here");
        add("guide.bentenmod.category.aliens", "Aliens");
        add("guide.bentenmod.category.items", "Items and crafting");
        add("guide.bentenmod.category.enemies", "Enemies");
        add("guide.bentenmod.category.bosses", "Bosses and places");
        add("guide.bentenmod.category.rustbucket", "Plumbers & Rustbucket");
        add("guide.bentenmod.fact.power", "Power");
        add("guide.bentenmod.fact.second_power", "Second power");
        add("guide.bentenmod.fact.dna", "DNA");
        add("guide.bentenmod.fact.tip", "Tip");
        add("guide.bentenmod.fact.goals", "Goals");
        add("guide.bentenmod.fact.how", "How");
        add("guide.bentenmod.fact.keys", "Keys");
        add("guide.bentenmod.fact.where", "Where");
        add("guide.bentenmod.fact.step1", "Step 1");
        add("guide.bentenmod.fact.step2", "Step 2");
        add("guide.bentenmod.fact.step3", "Step 3");
        add("guide.bentenmod.fact.overworld", "Overworld");
        add("guide.bentenmod.fact.nether", "Nether");
        add("guide.bentenmod.fact.craft", "Craft it");
        add("guide.bentenmod.fact.drops", "Drops");
        add("guide.bentenmod.fact.beat", "Beat it");
        add("guide.bentenmod.fact.lucubra", "Lucubra");
        add("guide.bentenmod.fact.esoterica", "Esoterica");
        add("guide.bentenmod.fact.tentacles", "Tentacles");
        add("guide.bentenmod.fact.repair", "Repair");
        add("guide.bentenmod.fact.pack", "Pack it up");
        add("guide.bentenmod.entry.getting_started.title", "Getting started");
        add("guide.bentenmod.entry.getting_started.lead",
                "The Omnitrix is a watch that turns you into an alien.");
        add("guide.bentenmod.entry.getting_started.fact.how",
                "Find or craft one. Right-click it once and it is yours for good.");
        add("guide.bentenmod.entry.getting_started.fact.tip",
                "You start with Heatblast, Four Arms and XLR8.");
        add("guide.bentenmod.entry.using_the_dial.title", "Using the dial");
        add("guide.bentenmod.entry.using_the_dial.lead", "Pick your alien.");
        add("guide.bentenmod.entry.using_the_dial.fact.keys",
                "Press %s, or right-click the air with empty hands, as a human.");
        add("guide.bentenmod.entry.using_the_dial.fact.how",
                "Turn the wheel, pick an alien and click it.");
        add("guide.bentenmod.entry.using_the_dial.fact.tip", "Up and Down show more aliens.");
        add("guide.bentenmod.entry.your_powers.title", "Your powers");
        add("guide.bentenmod.entry.your_powers.lead", "Every alien has two powers of its own.");
        add("guide.bentenmod.entry.your_powers.fact.keys",
                "%s uses the first power. %s uses the second.");
        add("guide.bentenmod.entry.your_powers.fact.how", "Press %s to turn back into a human.");
        add("guide.bentenmod.entry.time_and_recharge.title", "Time and recharge");
        add("guide.bentenmod.entry.time_and_recharge.lead",
                "Most aliens last five minutes. A countdown sits by your hotbar.");
        add("guide.bentenmod.entry.time_and_recharge.fact.how",
                "Ten seconds' warning, then you turn back and recharge a minute.");
        add("guide.bentenmod.entry.time_and_recharge.fact.tip",
                "Turn back early to skip the wait. Master Control ends the limit.");
        add("guide.bentenmod.entry.dna.title", "DNA and new aliens");
        add("guide.bentenmod.entry.dna.lead", "New aliens come from the DNA of mobs and blocks.");
        add("guide.bentenmod.entry.dna.fact.how",
                "Hold %s and right-click one with an empty hand, as a human.");
        add("guide.bentenmod.entry.dna.fact.where", "Each alien's page says whose DNA it needs.");
        add("guide.bentenmod.entry.finding_the_omnitrix.title", "Finding the Omnitrix");
        add("guide.bentenmod.entry.finding_the_omnitrix.lead",
                "Watches fall from space. Look for a crash site.");
        add("guide.bentenmod.entry.finding_the_omnitrix.fact.where",
                "Forests, plains, taigas and savannas.");
        add("guide.bentenmod.entry.finding_the_omnitrix.fact.how",
                "Break the pod at the crash site to get the watch.");
        add("guide.bentenmod.entry.crafting_the_omnitrix.title", "Crafting the Omnitrix");
        add("guide.bentenmod.entry.crafting_the_omnitrix.lead",
                "Build it in the Omnitrix Crafter.");
        add("guide.bentenmod.entry.crafting_the_omnitrix.fact.step1",
                "Casing: Legendary ingots and iron. Lens: glass and Black Diamond.");
        add("guide.bentenmod.entry.crafting_the_omnitrix.fact.step2",
                "Casing, lens and Omnitrix ingots make an Omnitrix Core.");
        add("guide.bentenmod.entry.crafting_the_omnitrix.fact.step3",
                "Core, leather and iron nuggets make the watch.");
        add("guide.bentenmod.entry.ores.title", "Ores");
        add("guide.bentenmod.entry.ores.lead", "Dig up new ores and smelt them into ingots.");
        add("guide.bentenmod.entry.ores.fact.overworld",
                "Speed, Ruby, Black Diamond, Imperium, Omnitrix, Legendary.");
        add("guide.bentenmod.entry.ores.fact.nether", "Fire and Infinitum.");
        add("guide.bentenmod.entry.tools_and_armour.title", "Tools and armour");
        add("guide.bentenmod.entry.tools_and_armour.lead", "Turn your ingots into Ben 10 gear.");
        add("guide.bentenmod.entry.tools_and_armour.fact.craft",
                "Tools, Omnitrix parts and alien armour sets, in the Omnitrix Crafter.");
        add("guide.bentenmod.entry.omnitrix_cows.title", "Omnitrix cows");
        add("guide.bentenmod.entry.omnitrix_cows.lead",
                "Gentle green and black cows. Milk them, or breed them with wheat.");
        add("guide.bentenmod.entry.omnitrix_cows.fact.where",
                "Plains, sunflower plains and meadows.");
        add("guide.bentenmod.entry.omnitrix_cows.fact.drops",
                "Up to two Omnitrix Apples. Very rarely an Enchanted one.");
        add("guide.bentenmod.entry.omnitrix_cows.fact.tip", "Looting gets you more of both.");
        add("guide.bentenmod.entry.master_control.title", "Master Control");
        add("guide.bentenmod.entry.master_control.lead",
                "Unlocks every alien and ends the time limit.");
        add("guide.bentenmod.entry.master_control.fact.where", "Zs'Skayr drops it.");
        add("guide.bentenmod.entry.master_control.fact.how",
                "Wear the Omnitrix, then right-click the item.");
        add("guide.bentenmod.entry.master_control.fact.tip",
                "No more recharge, unless the watch has to save your life.");
        add("guide.bentenmod.entry.forever_knights.title", "Forever Knights");
        add("guide.bentenmod.entry.forever_knights.lead",
                "Armoured patrols of two or three. Plains and forests, at night.");
        add("guide.bentenmod.entry.forever_knights.fact.beat",
                "Step back when the sword rises after its short wind-up.");
        add("guide.bentenmod.entry.forever_knights.fact.tip",
                "A raised shield weakens front hits and arrows. Go round or wait.");
        add("guide.bentenmod.entry.forever_knights.fact.drops",
                "Iron, and rarely a Forever Knight Sword.");
        add("guide.bentenmod.entry.techadon.title", "Techadon");
        add("guide.bentenmod.entry.techadon.lead",
                "A rare, heavy robot of deserts, badlands and the Null Void.");
        add("guide.bentenmod.entry.techadon.fact.beat",
                "Arm raised? Get out of sight. Up close, dodge its stomp.");
        add("guide.bentenmod.entry.techadon.fact.tip",
                "It is slow, has 120 health and barely gets knocked back.");
        add("guide.bentenmod.entry.techadon.fact.drops", "Always a Techadon Core.");
        add("guide.bentenmod.entry.mutant_frogs.title", "Mutant frogs");
        add("guide.bentenmod.entry.mutant_frogs.lead", "Animo's experiments. They roam at night.");
        add("guide.bentenmod.entry.mutant_frogs.fact.where", "Swamps and mangrove swamps.");
        add("guide.bentenmod.entry.mutant_frogs.fact.beat",
                "Move sideways when it crouches. Its tongue winds up, then pulls.");
        add("guide.bentenmod.entry.mutant_frogs.fact.drops", "Sometimes an Animo Mutagen.");
        add("guide.bentenmod.entry.mutant_bats.title", "Mutant bats");
        add("guide.bentenmod.entry.mutant_bats.lead", "More of Animo's experiments, out at night.");
        add("guide.bentenmod.entry.mutant_bats.fact.where",
                "Dark forests, old-growth taigas and caves.");
        add("guide.bentenmod.entry.mutant_bats.fact.beat",
                "It hovers before it dives. Its screech slows you, so keep moving.");
        add("guide.bentenmod.entry.mutant_bats.fact.drops", "Sometimes an Animo Mutagen.");
        add("guide.bentenmod.entry.sixsix.title", "SixSix");
        add("guide.bentenmod.entry.sixsix.lead",
                "A hunter after your Omnitrix. Under open sky, he visits every few days.");
        add("guide.bentenmod.entry.sixsix.fact.beat",
                "When his blades slide out, sidestep: he dives where you stood.");
        add("guide.bentenmod.entry.sixsix.fact.tip",
                "When his racks tip, six missiles come. Run sideways or hide.");
        add("guide.bentenmod.entry.sixsix.fact.drops", "Always one of his wrist blades.");
        add("guide.bentenmod.entry.kraab.title", "Kraab");
        add("guide.bentenmod.entry.kraab.lead", "A bounty hunter who can track your Omnitrix.");
        add("guide.bentenmod.entry.kraab.fact.where", "He comes for you once you wear the watch.");
        add("guide.bentenmod.entry.kraab.fact.drops", "Kraab Claw.");
        add("guide.bentenmod.entry.kraab.fact.craft",
                "The claw and rare materials make a Vilgax Beacon.");
        add("guide.bentenmod.entry.vilgax.title", "Vilgax");
        add("guide.bentenmod.entry.vilgax.lead",
                "A warlord. In his second phase he calls in drones.");
        add("guide.bentenmod.entry.vilgax.fact.how", "Summon him with a Vilgax Beacon.");
        add("guide.bentenmod.entry.vilgax.fact.drops", "Vilgax Core.");
        add("guide.bentenmod.entry.null_void.title", "The Null Void");
        add("guide.bentenmod.entry.null_void.lead", "Floating islands and a rare fortress.");
        add("guide.bentenmod.entry.null_void.fact.craft",
                "Null Void Projector: a Vilgax Core and Infinitum, in the Omnitrix Crafter.");
        add("guide.bentenmod.entry.null_void.fact.how",
                "Use the Projector to open a portal. Use it there again to go home.");
        add("guide.bentenmod.entry.sky_prisons.title", "Sky prisons");
        add("guide.bentenmod.entry.sky_prisons.lead",
                "Prisons float in the Null Void, with chests of loot inside.");
        add("guide.bentenmod.entry.sky_prisons.fact.how",
                "Beat the warden for the Cell Key. It opens the Prison Vault.");
        add("guide.bentenmod.entry.zs_skayr.title", "Zs'Skayr");
        add("guide.bentenmod.entry.zs_skayr.lead", "The dark ghost who rules the fortress.");
        add("guide.bentenmod.entry.zs_skayr.fact.where", "The rare fortress in the Null Void.");
        add("guide.bentenmod.entry.zs_skayr.fact.drops", "Master Control.");
        add("guide.bentenmod.entry.diagons_rift.title", "Diagon's rift");
        add("guide.bentenmod.entry.diagons_rift.lead",
                "A Rift Key from the Omnitrix Crafter opens the way to Diagon.");
        add("guide.bentenmod.entry.diagons_rift.fact.craft",
                "Vilgax Core, Ectonurite Shard, Infinitum and a Null Crystal.");
        add("guide.bentenmod.entry.diagons_rift.fact.how",
                "The arrival pad's gate leads home. In a fight, hold %s.");
        add("guide.bentenmod.entry.diagons_rift.fact.tip",
                "If everyone leaves or dies, the fight starts over.");
        add("guide.bentenmod.entry.diagon.title", "Diagon");
        add("guide.bentenmod.entry.diagon.lead",
                "At half health this giant turns serpent: bites, blinks, acid rain.");
        add("guide.bentenmod.entry.diagon.fact.beat",
                "Break his four heart shrines. Hide under a tower from acid.");
        add("guide.bentenmod.entry.diagon.fact.how",
                "Hold Ascalon and raise a shield to send his lightning back.");
        add("guide.bentenmod.entry.diagon.fact.drops", "Celestialsapien DNA for each player.");
        add("guide.bentenmod.entry.diagons_servants.title", "Diagon's servants");
        add("guide.bentenmod.entry.diagons_servants.lead", "Creatures that fight for Diagon.");
        add("guide.bentenmod.entry.diagons_servants.fact.lucubra",
                "They climb walls and leap onto your head. Wear a helmet.");
        add("guide.bentenmod.entry.diagons_servants.fact.esoterica",
                "They step behind you to strike.");
        add("guide.bentenmod.entry.diagons_servants.fact.tentacles",
                "They slam a marked strip. Hit them there: cut one, stagger Diagon.");
        add("guide.bentenmod.entry.plumber_missions.title", "Plumber missions");
        add("guide.bentenmod.entry.plumber_missions.lead",
                "A Plumber guards each wrecked outpost.");
        add("guide.bentenmod.entry.plumber_missions.fact.how",
                "Right-click him to take up to 3 missions, then go back to turn them in.");
        add("guide.bentenmod.entry.plumber_missions.fact.tip",
                "A Plumber Badge shows progress anywhere. Some repeat.");
        add("guide.bentenmod.entry.the_rustbucket.title", "The Rustbucket");
        add("guide.bentenmod.entry.the_rustbucket.lead",
                "Grandpa Max's RV for four. Made in the Omnitrix Crafter.");
        add("guide.bentenmod.entry.the_rustbucket.fact.craft",
                "Iron and coal blocks, glass, blast furnace, Legendary Casing.");
        add("guide.bentenmod.entry.the_rustbucket.fact.how",
                "Place it, then right-click it to get in.");
        add("guide.bentenmod.entry.the_rustbucket.fact.keys", "%s gets you out.");
        add("guide.bentenmod.entry.at_the_wheel.title", "At the wheel");
        add("guide.bentenmod.entry.at_the_wheel.lead", "The driver drives and shoots.");
        add("guide.bentenmod.entry.at_the_wheel.fact.keys",
                "Move to drive. %s: thrusters, which use energy.");
        add("guide.bentenmod.entry.at_the_wheel.fact.how",
                "%s fires the lasers. Ramming on thrusters hurts.");
        add("guide.bentenmod.entry.at_the_wheel.fact.craft",
                "Missile Pod: Techadon Core, TNT, iron blocks, dispenser. Fires on %s.");
        add("guide.bentenmod.entry.locks_and_storage.title", "Locks and storage");
        add("guide.bentenmod.entry.locks_and_storage.lead", "It has 54 storage slots.");
        add("guide.bentenmod.entry.locks_and_storage.fact.keys",
                "%s and right-click it, or press %s in a seat.");
        add("guide.bentenmod.entry.locks_and_storage.fact.how",
                "Right-click it with a Plumber Badge to share or lock it.");
        add("guide.bentenmod.entry.locks_and_storage.fact.tip",
                "Guests may ride a locked one, but only you may drive it.");
        add("guide.bentenmod.entry.repairs_and_packing.title", "Repairs and packing");
        add("guide.bentenmod.entry.repairs_and_packing.lead", "At zero health it is a wreck.");
        add("guide.bentenmod.entry.repairs_and_packing.fact.repair",
                "Use iron ingots on it. It runs again at 50 health.");
        add("guide.bentenmod.entry.repairs_and_packing.fact.pack",
                "Empty it, get everyone out, then hold %s and punch it.");
        add("guide.bentenmod.entry.alien_cannonbolt.fact.tip",
                "Press %s again to open the shell early.");
        add("guide.bentenmod.entry.alien_wildvine.fact.tip",
                "Pulls mobs to you, or swings you to blocks.");
        add("guide.bentenmod.entry.alien_ditto.fact.tip",
                "Clones draw enemies off until you recall them to heal.");
        add("guide.bentenmod.entry.alien_eyeguy.fact.tip", "The eye beam sets targets alight.");
        add("guide.bentenmod.entry.alien_waybig.fact.tip",
                "Needs open space. Lasts two minutes and recharges for two.");
        item(EntityTypesInit.CRAB_SPAWN_EGG, "Kraab Spawn Egg");
        item(EntityTypesInit.VILGAX_SPAWN_EGG, "Vilgax Spawn Egg");
        item(EntityTypesInit.VILGAX_DRONE_SPAWN_EGG, "Vilgax Drone Spawn Egg");
        item(EntityTypesInit.OMNITRIX_COW_SPAWN_EGG, "Omnitrix Cow Spawn Egg");
        item(EntityTypesInit.FOREVER_KNIGHT_SPAWN_EGG, "Forever Knight Spawn Egg");
        item(EntityTypesInit.TECHADON_SPAWN_EGG, "Techadon Spawn Egg");
        item(EntityTypesInit.SIXSIX_SPAWN_EGG, "SixSix Spawn Egg");
        item(EntityTypesInit.MUTANT_FROG_SPAWN_EGG, "Mutant Frog Spawn Egg");
        item(EntityTypesInit.MUTANT_BAT_SPAWN_EGG, "Mutant Bat Spawn Egg");
        item(EntityTypesInit.LUCUBRA_SPAWN_EGG, "Lucubra Spawn Egg");
        item(EntityTypesInit.ESOTERICA_SPAWN_EGG, "Esoterica Spawn Egg");
        item(EntityTypesInit.DIAGON_SPAWN_EGG, "Diagon Spawn Egg");
        add("message.bentenmod.vilgax_beacon_failed",
                "The beacon can only summon Vilgax in a clear space in the Overworld.");
        add("creativetab.bentenmod", "Ben Ten Item Group");
        add(LangKeys.OMNITRIX_DESCRIPTION,
                "A custom crafting table used to create special items such as the Omnitrix.");
        add(LangKeys.OMNITRIX_SCREEN, "Omnitrix Craftier");
        entity(EntityTypesInit.CRAB_ENTITY.get(), "Kraab");
        entity(EntityTypesInit.VILGAX_ENTITY.get(), "Vilgax");
        entity(EntityTypesInit.PLUMBER.get(), "Plumber");
        entity(EntityTypesInit.VILGAX_DRONE_ENTITY.get(), "Vilgax Drone");
        entity(EntityTypesInit.NULL_VOID_PRISONER.get(), "Null Void Prisoner");
        entity(EntityTypesInit.ZS_SKAYR_ENTITY.get(), "Zs'Skayr");
        entity(EntityTypesInit.NULL_GUARDIAN.get(), "Null Guardian");
        entity(EntityTypesInit.LEPIDOPTERAN.get(), "Lepidopterran Scout");
        entity(EntityTypesInit.PRISON_WARDEN.get(), "Prison Warden");
        entity(EntityTypesInit.DITTO_CLONE.get(), "Ditto Clone");
        entity(EntityTypesInit.OMNITRIX_COW.get(), "Omnitrix Cow");
        entity(EntityTypesInit.FOREVER_KNIGHT.get(), "Forever Knight");
        entity(EntityTypesInit.TECHADON.get(), "Techadon");
        entity(EntityTypesInit.SIXSIX.get(), "SixSix");
        entity(EntityTypesInit.SIXSIX_MISSILE.get(), "SixSix's Missile");
        entity(EntityTypesInit.CRYSTAL_SHARD.get(), "Crystal Shard");
        entity(EntityTypesInit.MUTANT_FROG.get(), "Mutant Frog");
        entity(EntityTypesInit.MUTANT_BAT.get(), "Mutant Bat");
        entity(EntityTypesInit.HEART_SHRINE.get(), "Heart Shrine");
        entity(EntityTypesInit.DIAGON.get(), "Diagon");
        entity(EntityTypesInit.DIAGON_TENTACLE.get(), "Diagon Tentacle");
        entity(EntityTypesInit.HITBOX_PART.get(), "Hitbox Part");
        entity(EntityTypesInit.RUSTBUCKET.get(), "Rustbucket");
        entity(EntityTypesInit.RUSTBUCKET_MISSILE.get(), "Rustbucket Missile");
        entity(EntityTypesInit.RUSTBUCKET_PART.get(), "Rustbucket");
        entity(EntityTypesInit.LUCUBRA.get(), "Lucubra");
        entity(EntityTypesInit.ESOTERICA.get(), "Esoterica");
        entity(EntityTypesInit.ESOTERIC_BOLT.get(), "Dark Bolt");
        entity(EntityTypesInit.RIFT_PORTAL.get(), "Rift Portal");

        // advancements: the Alien Tech tab (bentenmod:<name>), then the Ben 10 story tab
        advancement("root", "Alien Tech", "Mine the metals behind the Omnitrix.");
        advancement("black_diamond_scrap", "Dark Debris", "Collect Black Diamond scrap.");
        advancement("black_diamond_ingot", "Black Diamond Forged",
                "Craft a Black Diamond from 4 scrap and 4 gold ingots.");
        advancement("black_diamond_block", "Pitch Black Block", "Craft a Black Diamond block.");
        advancement("black_diamond_armour", "Suited in Black",
                "Craft any piece of Black Diamond armour.");
        advancement("black_diamond_tools", "Black Diamond Toolbox",
                "Craft any Black Diamond tool or sword.");
        advancement("copper_ingot", "Copper Cache", "Smelt a copper ingot.");
        advancement("copper_block", "Copper Bank", "Craft a block of copper.");
        advancement("fire_ore", "Feel the Heat", "Mine Fire ore.");
        advancement("fire_ingot", "Forged in Flames", "Smelt a Fire ingot.");
        advancement("fire_apple", "Hot Snack", "Craft a Fire Apple.");
        advancement("fire_block", "Block on Fire", "Craft a Fire block.");
        advancement("heatblast_armour", "Dressed to Burn", "Craft any piece of Heatblast armour.");
        advancement("heatblast_sword", "Heatblast Blade", "Craft the Heatblast sword.");
        advancement("omnitrix_ore", "Alien Metal", "Mine raw Omnitrix ore.");
        advancement("omnitrix_ingot", "Omnitrix Alloy", "Smelt an Omnitrix ingot.");
        advancement("omnitrix_block", "Solid Alloy", "Craft an Omnitrix block.");
        advancement("omnitrix_apple", "Hero Snack", "Craft an Omnitrix Apple, or get one from an Omnitrix Cow.");
        advancement("enchanted_omnitrix_apple", "Ultimate Snack",
                "Craft an Enchanted Omnitrix Apple, or get one from an Omnitrix Cow.");
        advancement("ruby_ore", "Red Gem Rush", "Mine Ruby ore with Silk Touch.");
        advancement("ruby_ingot", "Ruby Refined", "Get a Ruby from Ruby ore.");
        advancement("ruby_block", "Seeing Red", "Craft a Ruby block.");
        advancement("ruby_apple", "Ruby Snack", "Craft a Ruby Apple.");
        advancement("ruby_axe", "Ruby Chopper", "Craft the Axe Slayer.");
        advancement("imperium_ore", "Imperium Strike", "Mine raw Imperium ore.");
        advancement("imperium_ingot", "Imperium Smelted", "Smelt an Imperium ingot.");
        advancement("imperium_block", "Imperial Block", "Craft an Imperium block.");
        advancement("imperium_tools", "Imperial Arsenal",
                "Craft an Imperium pickaxe, sword or axe.");
        advancement("upgraded_imperium_pickaxe", "Upgrade Complete",
                "Craft an upgraded Imperium pickaxe.");
        advancement("speed_ingot", "Speed Metal", "Get a Speed ingot.");
        advancement("speed_block", "Need for Speed", "Craft a Speed block.");
        advancement("xlr8_armour", "Gotta Go Fast", "Craft any piece of XLR8 armour.");
        advancement("legendary_ore", "Legend Below", "Mine raw Legendary ore.");
        advancement("legendary_ingot", "Legend Refined", "Smelt a Legendary ingot.");
        advancement("legendary_block", "Block of Legend", "Craft a Legendary block.");
        advancement("ascalon", "Ascalon Rises", "Craft the Ascalon sword.");
        advancement("knight_armour", "Armour of Legend", "Craft any piece of Knight armour.");
        advancement("infinitum_scrap", "Infinite Debris", "Collect Infinitum scrap.");
        advancement("infinitum_ingot", "Infinitum Forged", "Craft Infinitum from 4 scrap and 4 gold ingots.");
        advancement("infinitum_block", "Infinite Mass", "Craft an Infinitum block.");
        advancement("infinitum_armour", "Infinite Defence", "Craft any piece of Infinitum armour.");
        advancement("infinitum_tools", "Infinite Toolkit", "Craft any Infinitum tool or sword.");
        // story advancements (bentenmod:story/<name>)
        advancement("story.root", "Ben 10",
                "Something strange fell from the sky. Find the Omnitrix.");
        advancement("story.road_trip", "Road Trip", "Drive the Rustbucket.");
        advancement("story.get_omnitrix", "It's Hero Time!",
                "Craft an Omnitrix Watch, or find one at a crash site.");
        advancement("story.first_transformation", "Go Hero!",
                "Wear the Omnitrix and transform into an alien.");
        advancement("story.first_scan", "DNA Sample",
                "Sneak and click a mob or block with an empty hand to scan its DNA.");
        advancement("story.five_aliens", "Growing Roster", "Unlock 5 aliens on your Omnitrix.");
        advancement("story.all_aliens", "Master of the Dial",
                "Unlock every alien on your Omnitrix.");
        advancement("story.haymaker", "Haymaker!", "As Four Arms, land the fourth hit of a combo.");
        advancement("story.thunder_clap", "Thunder Clap",
                "As Four Arms, slam your hands together with the clap power.");
        advancement("story.cannonbolt_roll", "Rolling Thunder",
                "As Cannonbolt, use the roll power.");
        advancement("story.fail_safe", "Not Today",
                "Take a lethal hit as an alien and let the fail-safe save you.");
        advancement("story.defeat_kraab", "Shell Shocked", "Defeat the Kraab mini-boss.");
        advancement("story.summon_vilgax", "Look Who's Calling",
                "Use a Vilgax Beacon on solid ground in the Overworld.");
        advancement("story.defeat_vilgax", "Conqueror Conquered", "Defeat Vilgax.");
        advancement("story.enter_null_void", "Into the Null Void",
                "Open a portal with the Null Void Projector and step through.");
        advancement("story.null_void_glider", "Void Surfer",
                "Hold the Null Void Glider while falling.");
        advancement("story.return_home", "Home Sweet Home",
                "Leave the Null Void with the Projector and return home.");
        advancement("story.defeat_zs_skayr", "Ghost of a Chance",
                "Defeat Zs'Skayr in the Null Void.");
        advancement("story.enter_diagon_rift", "Into the Rift", "Enter Diagon's rift.");
        advancement("story.defeat_diagon", "The Heart Stops", "Defeat Diagon in his rift.");
        advancement("story.master_control", "Master Control",
                "Use Master Control on your Omnitrix.");
        advancement("story.read_guide", "Do Your Homework", "Open the Omnitrix Field Guide.");
        advancement("story.second_power", "Double Trouble", "Use an alien's second power.");
        advancement("story.way_big", "Sky High", "Transform into Way Big.");
        advancement("story.defeat_forever_knight", "Good Knight", "Defeat a Forever Knight.");
        advancement("story.defeat_techadon", "Scrap Metal", "Defeat a Techadon.");
        advancement("story.defeat_sixsix", "Bounty Cancelled", "Defeat SixSix.");
        advancement("story.animo_mutants", "Back to the Lab",
                "Defeat a Mutant Frog and a Mutant Bat.");
        advancement("story.prison_vault", "Inside Job", "Open the Prison Vault with a Cell Key.");
        advancement("story.missile_away", "Special Delivery",
                "Fire a missile from the Rustbucket.");
    }

    private void advancement(String key, String title, String description) {
        add("advancements.bentenmod." + key + ".title", title);
        add("advancements.bentenmod." + key + ".description", description);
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

    private void addMissions() {
        add("mission.bentenmod.clear_the_landing.objective", "Void creatures");
        add("mission.bentenmod.clear_the_landing.title", "Secure the Outpost");
        add("mission.bentenmod.clear_the_landing.description",
                "The local wildlife keeps testing our walls. Thin them out.");
        add("mission.bentenmod.escaped_prisoners.objective", "Escaped prisoners");
        add("mission.bentenmod.escaped_prisoners.title", "Escaped Prisoners");
        add("mission.bentenmod.escaped_prisoners.description",
                "Five prisoners are loose. Send them through a Null Void portal to catch them.");
        add("mission.bentenmod.lost_records.objective", "Plumber data core");
        add("mission.bentenmod.lost_records.title", "Lost Records");
        add("mission.bentenmod.lost_records.description",
                "Retrieve a Plumber data core. Try a prison vault or another outpost's chest.");
        add("mission.bentenmod.prison_block.objective", "Prison blocks cleared");
        add("mission.bentenmod.prison_block.title", "Clear a Prison Block");
        add("mission.bentenmod.prison_block.description",
                "A warden has taken over one of the floating blocks. Take it back.");
        add("mission.bentenmod.heavy_hitter.objective", "Knights beaten as Four Arms");
        add("mission.bentenmod.heavy_hitter.title", "Heavy Hitter");
        add("mission.bentenmod.heavy_hitter.description",
                "Forever Knights are raiding Plumber caches back home. Show them Four Arms.");
        add("mission.bentenmod.war_machines.objective", "War machines scrapped");
        add("mission.bentenmod.war_machines.title", "Machines of War");
        add("mission.bentenmod.war_machines.description",
                "Vilgax left his machines behind. Scrap Techadons or his drones on Earth.");
        add("mission.bentenmod.ghost_in_the_fortress.objective.1", "Find Zs'Skayr");
        add("mission.bentenmod.ghost_in_the_fortress.objective.2", "Zs'Skayr defeated");
        add("mission.bentenmod.ghost_in_the_fortress.title", "The Ghost in the Fortress");
        add("mission.bentenmod.ghost_in_the_fortress.description",
                "Zs'Skayr hides in the Null Void fortress. End his haunting.");
        add("mission.bentenmod.diagon.objective.1", "Reach Diagon's rift");
        add("mission.bentenmod.diagon.objective.2", "Diagon defeated");
        add("mission.bentenmod.diagon.title", "The Sleeper");
        add("mission.bentenmod.diagon.description",
                "Diagon is stirring. Open the way to his rift and stop him for good.");

        add("mission.bentenmod.objective.kill", "Defeat %s");
        add("mission.bentenmod.objective.banish", "Banish %s");
        add("mission.bentenmod.objective.collect", "Hand over %s");
        add("mission.bentenmod.objective.clear_prison_block", "Prison blocks cleared");
        add("mission.bentenmod.objective.visit", "Visit %s");
        add("mission.bentenmod.objective.transform_kill", "Defeat %s as %s");
        add("mission.bentenmod.objective.transform_kill.any", "Defeat %s as any alien");
        add("mission.bentenmod.objective.transform_kill.enemies", "monsters");
        add("dimension.bentenmod.null_void", "the Null Void");
        add("dimension.bentenmod.diagon_rift", "Diagon's rift");
        add("entity_tag.bentenmod.null_void_fauna", "Void creatures");
        add("entity_tag.bentenmod.war_machines", "war machines");

        add("screen.bentenmod.missions", "Plumber Missions");
        add("screen.bentenmod.missions.accept", "Accept");
        add("screen.bentenmod.missions.turn_in", "Turn in");
        add("screen.bentenmod.missions.drop", "Drop");
        add("screen.bentenmod.missions.objectives", "Objectives");
        add("screen.bentenmod.missions.rewards", "Rewards");
        add("screen.bentenmod.missions.experience", "%s experience");
        add("screen.bentenmod.missions.requires", "First finish: %s");
        add("screen.bentenmod.missions.again_in", "Available again in %s");
        add("screen.bentenmod.missions.repeatable", "Can be repeated");
        add("screen.bentenmod.missions.status.open", "Open");
        add("screen.bentenmod.missions.status.active", "In progress");
        add("screen.bentenmod.missions.status.ready", "Ready to turn in");
        add("screen.bentenmod.missions.status.locked", "Locked");
        add("screen.bentenmod.missions.status.cooldown", "Come back later");
        add("screen.bentenmod.missions.status.done", "Done");
        add("message.bentenmod.mission_ready", "%s: ready to turn in");
        add("message.bentenmod.mission_limit", "You can only take %s missions at once");

        add("dialogue.bentenmod.plumber.greet.1", "Plumber on duty. I help whoever asks.");
        add("dialogue.bentenmod.plumber.greet.2",
                "You made it out here in one piece. Need something?");
        add("dialogue.bentenmod.plumber.greet.3",
                "Good to see a friendly face. There's work, if you want it.");
        add("dialogue.bentenmod.plumber.accept.1", "Good. Watch your step out there.");
        add("dialogue.bentenmod.plumber.accept.2", "It's yours. Come back when it's done.");
        add("dialogue.bentenmod.plumber.accept.3", "Thanks. That takes a weight off.");
        add("dialogue.bentenmod.plumber.turn_in.1", "Nice work. Here's what I can spare.");
        add("dialogue.bentenmod.plumber.turn_in.2", "That's one less problem. Take this.");
        add("dialogue.bentenmod.plumber.turn_in.3", "Well done. You've earned it.");

        add("advancements.bentenmod.story.first_mission.title", "Deputised");
        add("advancements.bentenmod.story.first_mission.description",
                "Finish a mission for a Plumber.");
        add("advancements.bentenmod.story.all_missions.title", "Officer of the Year");
        add("advancements.bentenmod.story.all_missions.description",
                "Finish every Plumber mission.");

    }
}
