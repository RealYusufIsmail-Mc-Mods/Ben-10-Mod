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
package io.github.realyusufismail.bentenmod.entity;

import io.github.realyusufismail.bentenmod.rift.RiftFight;
import io.github.realyusufismail.bentenmod.rift.RiftSavedData;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import org.joml.Vector3f;

import java.util.List;
import java.util.UUID;

/**
 * A way into or out of the Diagon rift. A Rift Key opens a temporary one; the exit gate on the
 * arrival platform stays for as long as its fight is the current one.
 */
public class RiftPortalEntity extends Entity {
    public static final int LIFETIME_TICKS = 200;
    private static final int OPEN_TICKS = 10;
    /** Refreshed while a player stands in a portal, so they have to step out to travel again. */
    public static final int TRAVEL_DELAY_TICKS = 40;
    private static final EntityDataAccessor<Boolean> EXIT_GATE =
            SynchedEntityData.defineId(RiftPortalEntity.class, EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions GREEN_DUST =
            new DustParticleOptions(new Vector3f(0.2F, 0.95F, 0.4F), 1.0F);

    private UUID ownerId;
    private int fightId;
    private long openedAt = -1;

    public RiftPortalEntity(EntityType<? extends RiftPortalEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public void open(UUID owner) {
        ownerId = owner;
        openedAt = level().getGameTime();
    }

    public void makeExitGate(int fight) {
        entityData.set(EXIT_GATE, true);
        fightId = fight;
    }

    public boolean isExitGate() {
        return entityData.get(EXIT_GATE);
    }

    public int fightId() {
        return fightId;
    }

    /** Whether this is a temporary portal of that player's which has not closed yet. */
    public boolean isOpenFor(UUID player) {
        return !isRemoved() && !isExitGate() && player.equals(ownerId)
                && level().getGameTime() - openedAt < LIFETIME_TICKS;
    }

    public float visualScale(float partialTick) {
        float age = tickCount + partialTick;
        float opening = Math.min(1.0F, age / OPEN_TICKS);
        float closing = isExitGate() ? 1.0F
                : Math.min(1.0F, Math.max(0.0F, (LIFETIME_TICKS - age) / OPEN_TICKS));
        float pulse = 0.96F + 0.04F * (float) Math.sin(age * 0.16F);
        return Math.min(opening, closing) * pulse;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(EXIT_GATE, false);
    }

    /** A temporary portal does not outlive an unload. */
    @Override
    public boolean shouldBeSaved() {
        return isExitGate() && super.shouldBeSaved();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(EXIT_GATE, tag.getBoolean("exit_gate"));
        fightId = tag.getInt("fight_id");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("exit_gate", isExitGate());
        tag.putInt("fight_id", fightId);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            clientParticles();
            return;
        }
        if (isExitGate()) {
            if (RiftFight.isStale(level, fightId)) {
                discard();
                return;
            }
        } else {
            if (openedAt < 0) {
                openedAt = level.getGameTime();
            }
            if (level.getGameTime() - openedAt >= LIFETIME_TICKS) {
                level.playSound(null, blockPosition(), SoundEvents.PORTAL_TRAVEL,
                        SoundSource.BLOCKS, 0.5F, 1.2F);
                discard();
                return;
            }
        }
        if (tickCount <= OPEN_TICKS) {
            return;
        }
        if (tickCount % 40 == 0) {
            level.playSound(null, blockPosition(), SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS,
                    0.3F, 1.2F + random.nextFloat() * 0.2F);
        }
        // a copy: travelling takes the player out of the level's list
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (!player.isAlive() || player.isSpectator()
                    || !player.getBoundingBox().intersects(getBoundingBox())) {
                continue;
            }
            if (isExitGate() && !player.isShiftKeyDown()
                    && RiftSavedData.get(level).state() == RiftSavedData.State.ACTIVE) {
                // a knock into the gate would end the fight for a lone player
                player.displayClientMessage(
                        Component.translatable("message.bentenmod.rift_leave_fight",
                                Component.keybind("key.sneak")),
                        true);
                continue;
            }
            boolean ready = !player.isOnPortalCooldown();
            player.setPortalCooldown(TRAVEL_DELAY_TICKS);
            if (ready) {
                travel(player);
            }
        }
    }

    protected void travel(ServerPlayer player) {
        if (RiftFight.isRift(level())) {
            RiftFight.leave(player);
        } else {
            RiftFight.enter(player);
        }
    }

    private void clientParticles() {
        if (random.nextInt(2) == 0) {
            double x = getX() + (random.nextDouble() - 0.5) * 2.2;
            double y = getY() + random.nextDouble() * 3.0;
            double z = getZ() + (random.nextDouble() - 0.5) * 0.18;
            level().addParticle(GREEN_DUST, x, y, z, 0.0, 0.0, 0.0);
            if (random.nextInt(4) == 0) {
                level().addParticle(ParticleTypes.COMPOSTER, x, y, z, 0.0, 0.0, 0.0);
            }
        }
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
