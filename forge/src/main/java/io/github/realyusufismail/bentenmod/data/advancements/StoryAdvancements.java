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
package io.github.realyusufismail.bentenmod.data.advancements;

import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.advancement.OmnitrixTriggers;
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.core.init.ItemInit;
import io.github.realyusufismail.bentenmod.worldgen.NullVoidWorldgen;
import io.github.realyusufismail.bentenmod.worldgen.RiftWorldgen;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.CriterionTriggerInstance;
import net.minecraft.advancements.FrameType;
import net.minecraft.advancements.critereon.ChangeDimensionTrigger;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.advancements.critereon.KilledTrigger;
import net.minecraft.advancements.critereon.PlayerTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraftforge.common.data.ForgeAdvancementProvider;

import java.util.function.Consumer;

/**
 * The "Ben 10" tab: the Omnitrix story from the first watch to the Null Void. Ids are
 * {@code bentenmod:story/<name>}; lang keys are {@code advancements.bentenmod.story.<name>.*}.
 */
public class StoryAdvancements implements ForgeAdvancementProvider.AdvancementGenerator {
    public static final String ROOT = "story/root";

    private static final ResourceLocation BACKGROUND =
            new ResourceLocation(BenTenMod.MOD_ID, "textures/block/omnitrix_block.png");

    private Consumer<Advancement> consumer;

    private Advancement add(String name, Advancement parent, ItemStack icon, FrameType frame,
            int xp, boolean hidden, String criterion, CriterionTriggerInstance trigger) {
        return save(builder(name, parent, icon, frame, xp, hidden).addCriterion(criterion, trigger),
                name);
    }

    private Advancement.Builder builder(String name, Advancement parent, ItemStack icon,
            FrameType frame, int xp, boolean hidden) {
        Advancement.Builder builder = Advancement.Builder.advancement()
            .parent(parent)
            .display(icon, title(name), description(name), null, frame, true,
                    frame != FrameType.TASK, hidden);
        if (xp > 0) {
            builder.rewards(AdvancementRewards.Builder.experience(xp));
        }
        return builder;
    }

    private Advancement save(Advancement.Builder builder, String name) {
        return builder.save(consumer, BenTenMod.getId("story/" + name).toString());
    }

    private static Component title(String name) {
        return Component.translatable("advancements.bentenmod.story." + name + ".title");
    }

    private static Component description(String name) {
        return Component.translatable("advancements.bentenmod.story." + name + ".description");
    }

    private static CriterionTriggerInstance has(net.minecraft.world.level.ItemLike item) {
        return InventoryChangeTrigger.TriggerInstance.hasItems(item);
    }

    private static CriterionTriggerInstance killed(EntityType<?> type) {
        return KilledTrigger.TriggerInstance
            .playerKilledEntity(EntityPredicate.Builder.entity().of(type));
    }

    private static ResourceLocation alien(String name) {
        return BenTenMod.getModIdAndName(name);
    }

    @Override
    public void generate(HolderLookup.Provider registries, Consumer<Advancement> output,
            ExistingFileHelper existingFileHelper) {
        this.consumer = output;
        ItemStack watch = new ItemStack(ItemInit.OMNITRIX_WATCH.get());

        Advancement root = Advancement.Builder.advancement()
            .display(watch, title("root"), description("root"), BACKGROUND, FrameType.TASK, false,
                    false, false)
            .addCriterion("enter", PlayerTrigger.TriggerInstance.tick())
            .save(output, BenTenMod.getId(ROOT).toString());

        Advancement getWatch = add("get_omnitrix", root, watch, FrameType.TASK, 0, false,
                "get_watch", has(ItemInit.OMNITRIX_WATCH.get()));
        Advancement firstTransform =
                add("first_transformation", getWatch, new ItemStack(ItemInit.OMNITRIX_CORE.get()),
                        FrameType.TASK, 0, false, "transform", OmnitrixTriggers.TRANSFORMED.any());
        Advancement firstScan = add("first_scan", firstTransform,
                new ItemStack(net.minecraft.world.item.Items.SPYGLASS), FrameType.TASK, 0, false,
                "scan", OmnitrixTriggers.DNA_SCANNED.any());
        Advancement fiveAliens = add("five_aliens", firstScan,
                new ItemStack(ItemInit.RAW_OMNITRIX.get()), FrameType.GOAL, 50, false, "unlocked",
                OmnitrixTriggers.ALIENS_UNLOCKED.atLeast(5));
        add("all_aliens", fiveAliens, new ItemStack(ItemInit.OMNITRIX_CORE.get()),
                FrameType.CHALLENGE, 250, true, "unlocked", OmnitrixTriggers.ALIENS_UNLOCKED.all());

        // signature powers
        Advancement haymaker = add("haymaker", firstTransform,
                new ItemStack(net.minecraft.world.item.Items.IRON_SWORD), FrameType.GOAL, 50, false,
                "haymaker", OmnitrixTriggers.POWER_USED.of(OmnitrixTriggers.POWER_HAYMAKER));
        add("thunder_clap", haymaker, new ItemStack(net.minecraft.world.item.Items.GOAT_HORN),
                FrameType.GOAL, 50, false, "clap",
                OmnitrixTriggers.POWER_USED.of(BenTenMod.getModIdAndName("thunder_clap")));
        add("cannonbolt_roll", firstTransform,
                new ItemStack(net.minecraft.world.item.Items.SLIME_BALL), FrameType.GOAL, 50, false,
                "roll", OmnitrixTriggers.POWER_USED.of(BenTenMod.getModIdAndName("cannon_roll")));
        add("fail_safe", firstTransform,
                new ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING), FrameType.GOAL, 50,
                false, "fail_safe", OmnitrixTriggers.EVENT.of(OmnitrixTriggers.EVENT_FAIL_SAFE));

        // bosses
        Advancement kraab = add("defeat_kraab", firstTransform,
                new ItemStack(ItemInit.KRAAB_CLAW.get()), FrameType.GOAL, 50, false, "kill",
                killed(EntityTypesInit.CRAB_ENTITY.get()));
        Advancement summon = add("summon_vilgax", kraab,
                new ItemStack(ItemInit.VILGAX_BEACON.get()), FrameType.GOAL, 50, false, "summon",
                OmnitrixTriggers.EVENT.of(OmnitrixTriggers.EVENT_VILGAX_SUMMONED));
        Advancement vilgax = add("defeat_vilgax", summon, new ItemStack(ItemInit.VILGAX_CORE.get()),
                FrameType.CHALLENGE, 150, false, "kill",
                killed(EntityTypesInit.VILGAX_ENTITY.get()));

        // Null Void
        Advancement enter =
                add("enter_null_void", vilgax, new ItemStack(ItemInit.NULL_VOID_PROJECTOR.get()),
                        FrameType.GOAL, 50, false, "enter", ChangeDimensionTrigger.TriggerInstance
                            .changedDimensionTo(NullVoidWorldgen.DIMENSION));
        add("null_void_glider", enter, new ItemStack(ItemInit.NULL_VOID_GLIDER.get()),
                FrameType.GOAL, 50, false, "glide",
                OmnitrixTriggers.EVENT.of(OmnitrixTriggers.EVENT_GLIDE));
        add("return_home", enter, new ItemStack(net.minecraft.world.item.Items.RECOVERY_COMPASS),
                FrameType.GOAL, 50, false, "return",
                OmnitrixTriggers.EVENT.of(OmnitrixTriggers.EVENT_NULL_VOID_RETURN));
        Advancement zsSkayr = add("defeat_zs_skayr", enter,
                new ItemStack(ItemInit.NULL_CRYSTAL.get()), FrameType.CHALLENGE, 250, true, "kill",
                killed(EntityTypesInit.ZS_SKAYR_ENTITY.get()));
        Advancement rift = add("enter_diagon_rift", zsSkayr, new ItemStack(ItemInit.RIFT_KEY.get()),
                FrameType.GOAL, 50, false, "enter",
                ChangeDimensionTrigger.TriggerInstance.changedDimensionTo(RiftWorldgen.DIMENSION));
        add("defeat_diagon", rift, new ItemStack(ItemInit.CELESTIALSAPIEN_DNA.get()),
                FrameType.CHALLENGE, 250, false, "kill",
                OmnitrixTriggers.EVENT.of(OmnitrixTriggers.EVENT_DIAGON_DEFEATED));
        Advancement firstMission = add("first_mission", enter,
                new ItemStack(ItemInit.PLUMBER_BADGE.get()), FrameType.GOAL, 50, false, "mission",
                OmnitrixTriggers.EVENT.of(OmnitrixTriggers.EVENT_MISSION_COMPLETE));
        add("all_missions", firstMission, new ItemStack(ItemInit.PLUMBER_DATA_CORE.get()),
                FrameType.CHALLENGE, 150, false, "missions",
                OmnitrixTriggers.EVENT.of(OmnitrixTriggers.EVENT_ALL_MISSIONS));
        Advancement roadTrip = add("road_trip", root, new ItemStack(ItemInit.RUSTBUCKET.get()),
                FrameType.GOAL, 50, false, "drive",
                OmnitrixTriggers.EVENT.of(OmnitrixTriggers.EVENT_ROAD_TRIP));
        add("master_control", zsSkayr, new ItemStack(ItemInit.MASTER_CONTROL.get()),
                FrameType.CHALLENGE, 150, false, "use",
                OmnitrixTriggers.EVENT.of(OmnitrixTriggers.EVENT_MASTER_CONTROL));

        // the book, the second powers and what the story walks past
        add("read_guide", root, new ItemStack(ItemInit.OMNITRIX_GUIDE.get()), FrameType.TASK, 0,
                false, "read", OmnitrixTriggers.EVENT.of(OmnitrixTriggers.EVENT_READ_GUIDE));
        add("second_power", firstTransform,
                new ItemStack(net.minecraft.world.item.Items.BLAZE_POWDER), FrameType.TASK, 0,
                false, "use", OmnitrixTriggers.EVENT.of(OmnitrixTriggers.EVENT_SECOND_POWER));
        add("way_big", firstTransform, new ItemStack(net.minecraft.world.item.Items.SCULK_CATALYST),
                FrameType.GOAL, 50, false, "transform",
                OmnitrixTriggers.TRANSFORMED.of(alien("waybig")));
        Advancement knight = add("defeat_forever_knight", firstTransform,
                new ItemStack(ItemInit.FOREVER_KNIGHT_SWORD.get()), FrameType.TASK, 0, false,
                "kill", killed(EntityTypesInit.FOREVER_KNIGHT.get()));
        Advancement techadon =
                add("defeat_techadon", knight, new ItemStack(ItemInit.TECHADON_CORE.get()),
                        FrameType.GOAL, 50, false, "kill", killed(EntityTypesInit.TECHADON.get()));
        add("defeat_sixsix", techadon, new ItemStack(ItemInit.SIXSIX_WRIST_BLADE.get()),
                FrameType.GOAL, 50, false, "kill", killed(EntityTypesInit.SIXSIX.get()));
        save(builder("animo_mutants", firstTransform, new ItemStack(ItemInit.ANIMO_MUTAGEN.get()),
                FrameType.GOAL, 50, false)
                    .addCriterion("frog", killed(EntityTypesInit.MUTANT_FROG.get()))
                    .addCriterion("bat", killed(EntityTypesInit.MUTANT_BAT.get())),
                "animo_mutants");
        add("prison_vault", enter, new ItemStack(ItemInit.CELL_KEY.get()), FrameType.GOAL, 50,
                false, "open", OmnitrixTriggers.EVENT.of(OmnitrixTriggers.EVENT_PRISON_VAULT));
        add("missile_away", roadTrip, new ItemStack(ItemInit.MISSILE_POD.get()), FrameType.GOAL, 50,
                false, "fire", OmnitrixTriggers.EVENT.of(OmnitrixTriggers.EVENT_MISSILE_AWAY));
    }
}
