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
package io.github.realyusufismail.bentenmod.gametest;

import io.github.realyusufismail.bentenmod.core.blocks.PrisonVaultBlock;
import io.github.realyusufismail.bentenmod.core.init.BlockInit;
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.core.init.ItemInit;
import io.github.realyusufismail.bentenmod.entity.DittoCloneEntity;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketEntity;
import io.github.realyusufismail.bentenmod.omnitrix.FourArmsMoves;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixPowerService;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixService;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The advancements of #213: each is earned by what it names, and not by something close. */
public final class AdvancementTestChecks {
    private AdvancementTestChecks() {}

    public static void readingTheGuideDoesYourHomework(GameTestHelper helper,
            ServerPlayer player) {
        ItemStack guide = new ItemStack(ItemInit.OMNITRIX_GUIDE.get());
        player.getInventory().add(guide.copy());
        CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), guide);
        assertNotEarned(helper, player, "read_guide", "carrying the guide");

        player.setItemInHand(InteractionHand.MAIN_HAND, guide);
        ItemInit.OMNITRIX_GUIDE.get()
            .use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        assertEarned(helper, player, "read_guide");
        GameTestChecks.finish(helper);
    }

    public static void onlyASecondPowerThatWentOffIsDoubleTrouble(GameTestHelper helper,
            ServerPlayer player) {
        forgetAtEnd(helper, player);
        BlockPos feet = SecondPowerTestChecks.arena(helper, 4, 4, 4, 6);
        GameTestChecks.standAt(helper, player, feet);
        RustbucketTestChecks.wear(player);

        transform(helper, player, "ditto");
        helper.assertFalse(OmnitrixService.useSecondaryPower(player),
                "a recall with no clones was not refused");
        assertNotEarned(helper, player, "second_power", "a refused second power");

        helper.assertTrue(OmnitrixService.revert(player), "could not revert");
        transform(helper, player, "fourarms");
        helper.assertTrue(OmnitrixService.usePower(player), "the ground slam was refused");
        assertNotEarned(helper, player, "second_power", "a first power");

        helper.assertTrue(OmnitrixService.useSecondaryPower(player), "the clap was refused");
        assertEarned(helper, player, "second_power");

        revoke(player, "second_power");
        helper.assertFalse(OmnitrixService.useSecondaryPower(player),
                "the clap went off twice running");
        assertNotEarned(helper, player, "second_power", "a second power on cooldown");
        GameTestChecks.finish(helper);
    }

    public static void onlyWayBigIsSkyHigh(GameTestHelper helper, ServerPlayer player) {
        forgetAtEnd(helper, player);
        BlockPos feet = SecondPowerTestChecks.arena(helper, 4, 4, 4, 10);
        GameTestChecks.standAt(helper, player, feet);
        RustbucketTestChecks.wear(player);

        transform(helper, player, "fourarms");
        assertNotEarned(helper, player, "way_big", "turning into Four Arms");
        helper.assertTrue(OmnitrixService.revert(player), "could not revert");
        transform(helper, player, "waybig");
        assertEarned(helper, player, "way_big");
        helper.assertTrue(OmnitrixService.revert(player), "could not revert");
        GameTestChecks.finish(helper);
    }

    /** The player's own blow, a power's projectile after a clone, and the Rustbucket's damage. */
    public static void defeatingTheHuntersCounts(GameTestHelper helper, ServerPlayer player) {
        arena(helper);
        String[] names = {"defeat_forever_knight", "defeat_techadon", "defeat_sixsix"};

        Mob unaided = victim(helper, EntityTypesInit.FOREVER_KNIGHT.get());
        kill(helper, unaided, helper.getLevel().damageSources().generic());
        assertNotEarned(helper, player, names[0], "a knight that died on its own");

        // the clone lands the last blow of a fight the player joined
        Mob knight = victim(helper, EntityTypesInit.FOREVER_KNIGHT.get());
        knight.hurt(player.damageSources().playerAttack(player), 1.0F);
        DittoCloneEntity clone =
                GameTestChecks.still(helper, EntityTypesInit.DITTO_CLONE.get(), new BlockPos(3, 2, 1));
        clone.setOwner(player.getUUID());
        knight.invulnerableTime = 0;
        kill(helper, knight, clone.damageSources().mobAttack(clone));
        assertEarned(helper, player, names[0]);
        assertNotEarned(helper, player, names[1], "a Forever Knight");
        assertNotEarned(helper, player, names[2], "a Forever Knight");

        Arrow shot = GameTestChecks.spawn(helper, EntityType.ARROW, new BlockPos(3, 3, 1));
        kill(helper, victim(helper, EntityTypesInit.TECHADON.get()),
                player.damageSources().mobProjectile(shot, player));
        assertEarned(helper, player, names[1]);
        assertNotEarned(helper, player, names[2], "a Techadon");

        var types = helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        kill(helper, victim(helper, EntityTypesInit.SIXSIX.get()), new DamageSource(
                types.getHolderOrThrow(RustbucketEntity.DAMAGE_TYPE), shot, player));
        assertEarned(helper, player, names[2]);
        GameTestChecks.finish(helper);
    }

    public static void backToTheLabNeedsBothMutants(GameTestHelper helper, ServerPlayer frogs,
            ServerPlayer both) {
        arena(helper);
        killAs(helper, EntityTypesInit.MUTANT_FROG.get(), frogs);
        killAs(helper, EntityTypesInit.MUTANT_FROG.get(), frogs);
        assertNotEarned(helper, frogs, "animo_mutants", "two frogs and no bat");

        killAs(helper, EntityTypesInit.MUTANT_BAT.get(), both);
        assertNotEarned(helper, both, "animo_mutants", "a bat and no frog");
        killAs(helper, EntityTypesInit.MUTANT_FROG.get(), both);
        assertEarned(helper, both, "animo_mutants");
        GameTestChecks.finish(helper);
    }

    public static void insideJobNeedsTheKey(GameTestHelper helper, ServerPlayer opener,
            ServerPlayer late) {
        BlockPos relative = new BlockPos(3, 2, 3);
        helper.setBlock(relative, BlockInit.PRISON_VAULT.get());
        opener.getAbilities().instabuild = false;

        useVault(helper, opener, relative, ItemStack.EMPTY);
        useVault(helper, opener, relative, new ItemStack(Items.TRIPWIRE_HOOK));
        helper.assertFalse(helper.getBlockState(relative).getValue(PrisonVaultBlock.OPEN),
                "the vault opened without a cell key");
        assertNotEarned(helper, opener, "prison_vault", "trying it without the key");

        useVault(helper, opener, relative, new ItemStack(ItemInit.CELL_KEY.get()));
        assertEarned(helper, opener, "prison_vault");
        useVault(helper, late, relative, new ItemStack(ItemInit.CELL_KEY.get()));
        assertNotEarned(helper, late, "prison_vault", "using a vault that is already open");
        GameTestChecks.finish(helper);
    }

    private static void useVault(GameTestHelper helper, ServerPlayer player, BlockPos relative,
            ItemStack held) {
        BlockPos pos = helper.absolutePos(relative);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        BlockInit.PRISON_VAULT.get()
            .use(helper.getLevel().getBlockState(pos), helper.getLevel(), pos, player,
                    InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private static void arena(GameTestHelper helper) {
        GameTestChecks.prepareArena(helper, 0, 0, 4, 4, 4);
    }

    private static Mob victim(GameTestHelper helper, EntityType<? extends Mob> type) {
        return GameTestChecks.still(helper, type, new BlockPos(1, 2, 1));
    }

    private static void kill(GameTestHelper helper, LivingEntity victim, DamageSource source) {
        victim.hurt(source, victim.getMaxHealth() * 100.0F);
        helper.assertTrue(victim.isDeadOrDying(), victim.getType() + " did not die");
    }

    private static void killAs(GameTestHelper helper, EntityType<? extends Mob> type,
            ServerPlayer player) {
        kill(helper, victim(helper, type), player.damageSources().playerAttack(player));
    }

    private static void transform(GameTestHelper helper, ServerPlayer player, String alien) {
        helper.assertTrue(GameTestChecks.turnInto(player, alien), alien + " transformation failed");
    }

    private static void forgetAtEnd(GameTestHelper helper, ServerPlayer player) {
        GameTestChecks.atEnd(helper, () -> {
            OmnitrixPowerService.forget(player);
            FourArmsMoves.forget(player);
        });
    }

    private static void revoke(ServerPlayer player, String name) {
        var advancement = player.getServer()
            .getAdvancements()
            .getAdvancement(io.github.realyusufismail.bentenmod.BenTenMod
                .getModIdAndName("story/" + name));
        for (String criterion : advancement.getCriteria().keySet()) {
            player.getAdvancements().revoke(advancement, criterion);
        }
    }

    static void assertEarned(GameTestHelper helper, ServerPlayer player, String name) {
        GameTestChecks.assertAdvancement(helper, player, "story/" + name);
    }

    static void assertNotEarned(GameTestHelper helper, ServerPlayer player, String name,
            String after) {
        helper.assertFalse(GameTestChecks.advancementDone(player, "story/" + name),
                name + " was granted for " + after);
    }
}
