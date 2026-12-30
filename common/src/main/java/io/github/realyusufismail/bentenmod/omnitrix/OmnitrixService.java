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
package io.github.realyusufismail.bentenmod.omnitrix;

import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketEntity;
import io.github.realyusufismail.bentenmod.advancement.OmnitrixTriggers;
import io.github.realyusufismail.bentenmod.alien.AlienDefinition;
import io.github.realyusufismail.bentenmod.alien.Aliens;
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.core.init.ItemInit;
import io.github.realyusufismail.bentenmod.entity.CrabEntity;
import io.github.realyusufismail.bentenmod.entity.BossChatter;
import io.github.realyusufismail.bentenmod.rift.RiftFight;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.ChatFormatting;

import java.util.List;
import java.util.Optional;

/** Server-authoritative transformation and unlock operations. */
public final class OmnitrixService {
    private OmnitrixService() {}

    public static OmnitrixSnapshot snapshot(ServerPlayer player) {
        OmnitrixSavedData.PlayerState state = state(player);
        AlienDefinition definition = state.currentAlien() == null ? null
                : Aliens.DATA.get(state.currentAlien()).orElse(null);
        OmnitrixSnapshot saved = state.snapshot(player.getUUID());
        List<ResourceLocation> unlocked = player.getAbilities().instabuild
                ? Aliens.DATA.all().keySet().stream().sorted().toList()
                : saved.unlockedAlienIds();
        return new OmnitrixSnapshot(saved.playerId(), saved.currentAlien(), saved.expiresAt(),
                saved.equipped(), unlocked, definition == null ? 0 : definition.width(),
                definition == null ? 0 : definition.height(), saved.timeoutDisabled(),
                saved.rechargeUntil(), OmnitrixPowerService.cooldownUntil(player),
                saved.transitionId(), saved.transitionKind(),
                OmnitrixPowerService.secondaryCooldownUntil(player),
                definition == null ? 0
                        : definition.power().map(power -> power.cooldownTicks()).orElse(0),
                definition == null ? 0
                        : definition.secondaryPower().map(power -> power.cooldownTicks()).orElse(0),
                AlienHud.of(definition), OmnitrixPowerService.secondPowerUntil(player));
    }

    /** Tracking clients need appearance and dimensions, while unlocks belong to the owner. */
    public static OmnitrixSnapshot trackingSnapshot(ServerPlayer player) {
        OmnitrixSnapshot state = snapshot(player);
        return new OmnitrixSnapshot(state.playerId(), state.currentAlien(), state.expiresAt(),
                state.equipped(), List.of(), state.width(), state.height(), state.timeoutDisabled(),
                state.rechargeUntil(), 0, state.transitionId(), state.transitionKind(), 0, 0, 0,
                AlienHud.EMPTY, state.secondPowerUntil());
    }

    public static Optional<AlienDefinition> activeDefinition(ServerPlayer player) {
        OmnitrixSavedData.PlayerState state = state(player);
        if (state.currentAlien() == null) {
            return Optional.empty();
        }
        return Aliens.DATA.get(state.currentAlien());
    }

    /** Initializes the player's starter unlocks and reapplies saved dimensions after reconnect. */
    public static OmnitrixSnapshot onJoin(ServerPlayer player) {
        OmnitrixSavedData data = OmnitrixSavedData.get(player.serverLevel());
        OmnitrixSavedData.PlayerState state = data.getOrCreate(player);
        long now = player.serverLevel().getServer().overworld().getGameTime();
        tick(player, now);
        if (!state.guideGiven()) {
            ItemStack guide = new ItemStack(ItemInit.OMNITRIX_GUIDE.get());
            if (!player.getInventory().add(guide)) {
                player.drop(guide, false);
            }
            state.markGuideGiven();
            data.setDirty();
        }
        if (state.equipped() && !data.hasSpawnedHunter(player.getUUID())
                && data.hunterSpawnAt(player.getUUID()) < 0) {
            long delay = 2_400L + player.getRandom().nextInt(3_601);
            data.scheduleHunterSpawn(player.getUUID(), now + delay);
        }
        if (state.currentAlien() != null) {
            reapplyForm(player);
        }
        return snapshot(player);
    }

    /** Starts a form if the server confirms the equipped Omnitrix, definition and unlock. */
    public static boolean transform(ServerPlayer player, ResourceLocation alien) {
        if (!isEquipped(player)) {
            return false;
        }
        AlienDefinition definition = Aliens.DATA.get(alien).orElse(null);
        if (definition == null) {
            return false;
        }
        OmnitrixSavedData data = OmnitrixSavedData.get(player.serverLevel());
        OmnitrixSavedData.PlayerState state = data.getOrCreate(player);
        long now = player.serverLevel().getServer().overworld().getGameTime();
        if (state.rechargeUntil() > now) {
            player.displayClientMessage(
                    Component.translatable("message.bentenmod.omnitrix_recharging",
                            formatTicks(state.rechargeUntil() - now)),
                    true);
            return false;
        }
        if (!player.getAbilities().instabuild && !state.isUnlocked(alien)) {
            return false;
        }
        // forms no bigger than the player always fit; the rest would end up stuck in a low tunnel.
        // In the Rustbucket there is no room to judge: it puts a rider who is too big outside
        if ((definition.height() > player.getBbHeight() || definition.width() > player.getBbWidth())
                && !player.isSpectator() && !(player.getVehicle() instanceof RustbucketEntity)) {
            Vec3 room = GiantForm.findRoom(player, definition, 0.001);
            if (room == null) {
                player.displayClientMessage(
                        Component.translatable("message.bentenmod.omnitrix_no_room"), true);
                return false;
            }
            moveTo(player, room);
        }
        state.transform(alien,
                state.timeoutDisabled() ? Long.MAX_VALUE : now + definition.durationTicks());
        state.markTransition(OmnitrixSnapshot.TRANSITION_FORM);
        data.setDirty();
        player.refreshDimensions();
        applyDimensions(player, definition);
        GiantForm.applyStepHeight(player, GiantForm.isGiant(definition.height()));
        OmnitrixTriggers.TRANSFORMED.trigger(player, alien);
        return true;
    }

    /** Reverting requires the permanently equipped Omnitrix. */
    public static boolean revert(ServerPlayer player) {
        if (!isEquipped(player)) {
            return false;
        }
        OmnitrixSavedData data = OmnitrixSavedData.get(player.serverLevel());
        OmnitrixSavedData.PlayerState state = data.getOrCreate(player);
        if (state.currentAlien() == null) {
            return false;
        }
        OmnitrixPowerService.cancelOngoing(player);
        state.revert();
        state.markTransition(OmnitrixSnapshot.TRANSITION_REVERT);
        data.setDirty();
        restoreHumanSize(player);
        return true;
    }

    /** Death changes the player back; returning from the End keeps the current form. */
    public static OmnitrixSnapshot onRespawn(ServerPlayer player, boolean alive) {
        OmnitrixPowerService.cancelOngoing(player);
        if (!alive) {
            revert(player);
            RiftFight.onRespawn(player);
        } else {
            reapplyForm(player);
        }
        return snapshot(player);
    }

    /** A new dimension may not have room for a giant where the player arrives. */
    public static void onDimensionChange(ServerPlayer player) {
        OmnitrixPowerService.cancelOngoing(player);
        reapplyForm(player);
        resyncClient(player);
    }

    /**
     * A change of dimension gives the client a new player without abilities or effects, and
     * {@code ServerPlayer.teleportTo} does not send them again.
     */
    private static void resyncClient(ServerPlayer player) {
        player.onUpdateAbilities();
        player.getActiveEffects()
            .forEach(effect -> player.connection
                .send(new ClientboundUpdateMobEffectPacket(player.getId(), effect)));
    }

    private static void reapplyForm(ServerPlayer player) {
        ensureRoom(player);
        activeDefinition(player).ifPresent(definition -> {
            player.refreshDimensions();
            applyDimensions(player, definition);
            GiantForm.applyStepHeight(player, GiantForm.isGiant(definition.height()));
        });
    }

    /**
     * Keeps a giant out of blocks (after a login, teleport or dimension change): shifts them to a
     * free spot close by, or changes them back without using up the watch.
     *
     * @return true when the player was changed back
     */
    private static boolean ensureRoom(ServerPlayer player) {
        AlienDefinition definition = activeDefinition(player).orElse(null);
        if (definition == null || !GiantForm.isGiant(definition.height()) || player.isSpectator()
                || player.isSleeping() || player.isPassenger() // a boat moves its rider back
                // a looser margin than at transformation, so brushing a wall is not a squeeze
                || GiantForm.fits(player, definition, player.position(), 0.05)) {
            return false;
        }
        Vec3 room = GiantForm.findRoom(player, definition, 0.05);
        if (room != null) {
            moveTo(player, room);
            return false;
        }
        OmnitrixSavedData data = OmnitrixSavedData.get(player.serverLevel());
        OmnitrixSavedData.PlayerState state = data.getOrCreate(player);
        OmnitrixPowerService.cancelOngoing(player);
        state.revert();
        state.markTransition(OmnitrixSnapshot.TRANSITION_REVERT);
        data.setDirty();
        restoreHumanSize(player);
        player.displayClientMessage(
                Component.translatable("message.bentenmod.omnitrix_no_room_reverted"), true);
        return true;
    }

    private static void moveTo(ServerPlayer player, Vec3 position) {
        if (position.equals(player.position())) {
            return;
        }
        player.setPos(position.x, position.y, position.z);
        player.teleportTo(position.x, position.y, position.z);
    }

    private static void restoreHumanSize(ServerPlayer player) {
        player.refreshDimensions();
        GiantForm.applyStepHeight(player, false);
    }

    /** Recharge after the fail-safe fires: 5 minutes, or 1 minute with Master Control. */
    public static final long FAIL_SAFE_RECHARGE_TICKS = 6_000L;
    public static final long FAIL_SAFE_MASTER_CONTROL_RECHARGE_TICKS = 1_200L;
    public static final float FAIL_SAFE_HEALTH = 6.0F;

    /**
     * Omnitrix fail-safe: a hit that would kill a transformed player drops them back to human with
     * a few hearts and starts a long recharge. Returns true when the death was cancelled. Damage
     * that bypasses invulnerability (the void, {@code /kill}) is never stopped. A held Totem of
     * Undying wins: on Forge vanilla uses the totem before the death event fires, so Fabric (whose
     * ALLOW_DEATH runs before the totem check) skips the fail-safe too and both loaders match.
     */
    public static boolean tryFailSafe(ServerPlayer player, DamageSource source) {
        boolean totem = player.getMainHandItem().is(Items.TOTEM_OF_UNDYING)
                || player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
        if (totem) {
            return false;
        }
        OmnitrixSavedData data = OmnitrixSavedData.get(player.serverLevel());
        OmnitrixSavedData.PlayerState state = data.getOrCreate(player);
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !state.equipped()
                || state.currentAlien() == null) {
            // the player dies, which ends anything a power had running
            OmnitrixPowerService.cancelOngoing(player);
            return false;
        }
        long now = player.serverLevel().getServer().overworld().getGameTime();
        state.timeout(now + (state.timeoutDisabled() ? FAIL_SAFE_MASTER_CONTROL_RECHARGE_TICKS
                : FAIL_SAFE_RECHARGE_TICKS));
        state.markTransition(OmnitrixSnapshot.TRANSITION_TIMEOUT);
        data.setDirty();
        restoreHumanSize(player);
        player.setHealth(FAIL_SAFE_HEALTH);
        // after the health: the player lives, so a power that was running may still let go
        OmnitrixPowerService.cancelOngoing(player);
        // Like a totem: clears poison/wither so the player isn't killed straight after. Effects
        // granted by the alien form are dropped with it.
        player.removeAllEffects();
        player.clearFire();
        // Vanilla blocks hits while invulnerableTime > 10, so this is 1.5 s of protection.
        player.invulnerableTime = 40;
        player.level()
            .playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TOTEM_USE,
                    SoundSource.PLAYERS, 0.6F, 1.6F);
        player.displayClientMessage(Component.translatable("message.bentenmod.omnitrix_fail_safe")
            .withStyle(ChatFormatting.RED), true);
        OmnitrixTriggers.EVENT.trigger(player, OmnitrixTriggers.EVENT_FAIL_SAFE);
        return true;
    }

    /** Expires forms and reapplies their JSON hitbox after vanilla pose/dimension refreshes. */
    public static boolean tick(ServerPlayer player, long overworldTime) {
        io.github.realyusufismail.bentenmod.worldgen.NullVoidRescue.tick(player);
        RiftFight.tick(player);
        OmnitrixSavedData data = OmnitrixSavedData.get(player.serverLevel());
        OmnitrixSavedData.PlayerState state = data.getOrCreate(player);
        OmnitrixPowerService.tick(player, overworldTime);
        FourArmsMoves.tick(player, overworldTime);
        ResourceLocation alien = state.currentAlien();
        if (alien == null) {
            OmnitrixPowerService.cancelOngoing(player);
            GiantForm.applyStepHeight(player, false);
            return false;
        }
        if (Aliens.DATA.get(alien).isEmpty()) {
            OmnitrixPowerService.cancelOngoing(player);
            state.revert();
            state.markTransition(OmnitrixSnapshot.TRANSITION_REVERT);
            data.setDirty();
            restoreHumanSize(player);
            return true;
        }
        AlienDefinition definition = Aliens.DATA.get(alien).orElseThrow();
        if (!state.timeoutDisabled() && state.expiresAt() <= overworldTime) {
            OmnitrixPowerService.cancelOngoing(player);
            state.timeout(overworldTime + definition.rechargeTicks());
            state.markTransition(OmnitrixSnapshot.TRANSITION_TIMEOUT);
            data.setDirty();
            restoreHumanSize(player);
            player.displayClientMessage(
                    Component.translatable("message.bentenmod.omnitrix_timeout"), true);
            return true;
        }
        if (ensureRoom(player)) {
            return true;
        }
        applyDimensions(player, definition);
        GiantForm.applyStepHeight(player, GiantForm.isGiant(definition.height()));
        return false;
    }

    public static boolean usePower(ServerPlayer player) {
        return OmnitrixPowerService.use(player, false);
    }

    /** Uses the alien's second power (the second power key), if it has one. */
    public static boolean useSecondaryPower(ServerPlayer player) {
        return OmnitrixPowerService.use(player, true);
    }

    public static void forgetTransient(ServerPlayer player) {
        OmnitrixPowerService.forget(player);
        FourArmsMoves.forget(player);
    }

    /** Adds a discovered alien to an existing Omnitrix and persists the unlock. */
    public static boolean unlock(ServerPlayer player, ResourceLocation alien) {
        if (Aliens.DATA.get(alien).isEmpty()) {
            return false;
        }
        OmnitrixSavedData data = OmnitrixSavedData.get(player.serverLevel());
        OmnitrixSavedData.PlayerState state = data.getOrCreate(player);
        boolean changed = state.unlock(alien);
        if (changed) {
            data.setDirty();
            OmnitrixTriggers.ALIENS_UNLOCKED.trigger(player, state.unlockedCount());
        }
        return changed;
    }

    public static boolean applyMasterControl(ServerPlayer player) {
        if (!isEquipped(player)) {
            return false;
        }
        OmnitrixSavedData data = OmnitrixSavedData.get(player.serverLevel());
        OmnitrixSavedData.PlayerState state = data.getOrCreate(player);
        state.disableTimeout();
        Aliens.DATA.all().keySet().forEach(state::unlock);
        data.setDirty();
        OmnitrixTriggers.ALIENS_UNLOCKED.trigger(player, state.unlockedCount());
        OmnitrixTriggers.EVENT.trigger(player, OmnitrixTriggers.EVENT_MASTER_CONTROL);
        return true;
    }

    /** Permanently binds a watch to the player's saved UUID state. */
    public static boolean equip(ServerPlayer player) {
        OmnitrixSavedData data = OmnitrixSavedData.get(player.serverLevel());
        boolean changed = data.getOrCreate(player).equip();
        if (changed) {
            long now = player.serverLevel().getServer().overworld().getGameTime();
            long delay = 2_400L + player.getRandom().nextInt(3_601);
            data.scheduleHunterSpawn(player.getUUID(), now + delay);
            data.setDirty();
        }
        return changed;
    }

    public static void tickHunterSpawn(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        OmnitrixSavedData data = OmnitrixSavedData.get(level);
        long now = level.getServer().overworld().getGameTime();
        long spawnAt = data.hunterSpawnAt(player.getUUID());
        if (spawnAt < 0 || now < spawnAt) {
            return;
        }
        if (!BountyHunt.isFairGame(player, level)) {
            data.rescheduleHunterSpawn(player.getUUID(), now + 1_200L);
            return;
        }

        BlockPos spawnPos = findHunterSpawnPosition(level, player);
        if (spawnPos == null) {
            data.rescheduleHunterSpawn(player.getUUID(), now + 1_200L);
            return;
        }

        CrabEntity hunter = EntityTypesInit.CRAB_ENTITY.get().create(level);
        if (hunter == null) {
            data.rescheduleHunterSpawn(player.getUUID(), now + 1_200L);
            return;
        }
        hunter.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5,
                level.getRandom().nextFloat() * 360.0F, 0.0F);
        hunter.setPersistenceRequired();
        if (level.addFreshEntity(hunter)) {
            data.completeHunterSpawn(player.getUUID());
            BossChatter.sayVariant(hunter, ChatFormatting.GOLD, "kraab.arrival", 2,
                    player.getName());
        } else {
            data.rescheduleHunterSpawn(player.getUUID(), now + 1_200L);
        }
    }

    private static BlockPos findHunterSpawnPosition(ServerLevel level, ServerPlayer player) {
        for (int attempt = 0; attempt < 32; attempt++) {
            double angle = player.getRandom().nextDouble() * Math.PI * 2.0;
            int distance = 16 + player.getRandom().nextInt(17);
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * distance);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * distance);
            double dx = x + 0.5 - player.getX();
            double dz = z + 0.5 - player.getZ();
            double distanceSqr = dx * dx + dz * dz;
            if (distanceSqr < 256.0 || distanceSqr > 1_024.0) {
                continue;
            }
            BlockPos feet = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    new BlockPos(x, 0, z));
            BlockPos ground = feet.below();
            if (!level.getWorldBorder().isWithinBounds(feet)
                    || feet.getY() <= level.getMinBuildHeight()
                    || feet.getY() + 1 >= level.getMaxBuildHeight()
                    || !level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)
                    || !level.getBlockState(feet).isAir()
                    || !level.getBlockState(feet.above()).isAir()
                    || !level.getFluidState(feet).isEmpty()
                    || !level.getFluidState(feet.above()).isEmpty()) {
                continue;
            }
            CrabEntity candidate = EntityTypesInit.CRAB_ENTITY.get().create(level);
            if (candidate == null) {
                return null;
            }
            candidate.setPos(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
            boolean clear = level.getWorldBorder().isWithinBounds(candidate.getBoundingBox())
                    && level.noCollision(candidate);
            candidate.discard();
            if (clear) {
                return feet;
            }
        }
        return null;
    }

    public static boolean isEquipped(ServerPlayer player) {
        return state(player).equipped();
    }

    private static OmnitrixSavedData.PlayerState state(ServerPlayer player) {
        return OmnitrixSavedData.get(player.serverLevel()).getOrCreate(player);
    }

    private static void applyDimensions(ServerPlayer player, AlienDefinition definition) {
        if (definition == null) {
            return;
        }
        double width = definition.width();
        double height = definition.height();
        AABB current = player.getBoundingBox();
        if (Math.abs(current.getXsize() - width) < 0.001
                && Math.abs(current.getZsize() - width) < 0.001
                && Math.abs(current.getYsize() - height) < 0.001) {
            return;
        }
        player.setBoundingBox(
                AABB.ofSize(player.position().add(0, height / 2, 0), width, height, width));
    }

    private static String formatTicks(long ticks) {
        long seconds = Math.max(0, (ticks + 19) / 20);
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }
}
