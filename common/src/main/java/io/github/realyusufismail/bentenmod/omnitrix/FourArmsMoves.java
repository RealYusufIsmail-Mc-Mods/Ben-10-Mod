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

import io.github.realyusufismail.bentenmod.advancement.OmnitrixTriggers;
import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.entity.part.PartSearch;
import io.github.realyusufismail.bentenmod.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.AbstractGlassBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server-side Four Arms moveset: the four-hit combo, the guard stance and the thunder clap. Both
 * loaders call {@link #onHurt} from their damage hook, so the maths lives here once.
 */
public final class FourArmsMoves {
    public static final ResourceLocation ALIEN_ID = BenTenMod.getModIdAndName("fourarms");

    /** Arm actions sent to clients: 0-3 are the arms in combo order, then the two big moves. */
    public static final int ACTION_UPPER_RIGHT = 0;
    public static final int ACTION_LOWER_RIGHT = 1;
    public static final int ACTION_UPPER_LEFT = 2;
    public static final int ACTION_LOWER_LEFT = 3;
    public static final int ACTION_HAYMAKER = 4;
    public static final int ACTION_CLAP = 5;

    /** A pause longer than 1.5 seconds between hits resets the combo. */
    public static final int COMBO_TIMEOUT_TICKS = 30;
    public static final float HAYMAKER_MULTIPLIER = 1.5F;
    public static final float HAYMAKER_EXTRA_KNOCKBACK = 1.1F;
    /** Guarding cuts frontal damage to 40%. */
    public static final float GUARD_MULTIPLIER = 0.4F;
    public static final double CLAP_RANGE = 6.0;
    public static final float CLAP_DAMAGE = 10.0F;

    private static final class State {
        private int step;
        private long lastHitTick = -1000;
        private long lastCountedTick = -1000;
        private UUID pendingVictim;
        private long pendingTick;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();
    private static int suppressDepth;

    private FourArmsMoves() {}

    /** Whether the player is currently Four Arms. */
    public static boolean isFourArms(ServerPlayer player) {
        return ALIEN_ID
            .equals(OmnitrixSavedData.get(player.serverLevel()).getOrCreate(player).currentAlien());
    }

    /** The next combo step (0-3) for the player. Exposed for GameTests. */
    public static int comboStep(ServerPlayer player) {
        State state = STATES.get(player.getUUID());
        return state == null ? 0 : state.step;
    }

    /**
     * Called from the loader damage hook before damage is applied. Returns the amount to apply.
     */
    public static float onHurt(LivingEntity victim, DamageSource source, float amount) {
        if (victim.level().isClientSide) {
            return amount;
        }
        return onHurt(victim, source, amount,
                ((ServerLevel) victim.level()).getServer().overworld().getGameTime());
    }

    public static float onHurt(LivingEntity victim, DamageSource source, float amount, long now) {
        if (victim.level().isClientSide) {
            return amount;
        }
        if (victim instanceof ServerPlayer guarding) {
            amount = applyGuard(guarding, source, amount);
        }
        if (suppressDepth == 0 && source.getEntity() instanceof ServerPlayer attacker
                && attacker != victim && source.getDirectEntity() == attacker
                && source.is(DamageTypes.PLAYER_ATTACK) && isFourArms(attacker)) {
            amount = applyCombo(attacker, victim, amount, now);
        }
        return amount;
    }

    /** Hurts a target for a power without advancing the attacker's punch combo. */
    public static boolean hurtWithoutCombo(LivingEntity target, DamageSource source, float amount) {
        suppressDepth++;
        try {
            return target.hurt(source, amount);
        } finally {
            suppressDepth--;
        }
    }

    private static float applyCombo(ServerPlayer attacker, LivingEntity victim, float amount,
            long now) {
        State state = STATES.computeIfAbsent(attacker.getUUID(), id -> new State());
        if (state.lastCountedTick == now) {
            // a sweep hitting several mobs is still one punch
            return amount;
        }
        if (now - state.lastHitTick > COMBO_TIMEOUT_TICKS) {
            state.step = 0;
        }
        state.lastCountedTick = now;
        state.lastHitTick = now;
        int step = state.step;
        state.step = (step + 1) % 4;
        if (step == 3) {
            state.pendingVictim = victim.getUUID();
            state.pendingTick = now;
            send(attacker, ACTION_HAYMAKER);
            OmnitrixTriggers.POWER_USED.trigger(attacker, OmnitrixTriggers.POWER_HAYMAKER);
            return amount * HAYMAKER_MULTIPLIER;
        }
        // lower arms stay crossed over the chest while guarding, so the upper arm throws it
        send(attacker, attacker.isShiftKeyDown() && step == 1 ? ACTION_UPPER_RIGHT : step);
        return amount;
    }

    private static float applyGuard(ServerPlayer player, DamageSource source, float amount) {
        if (!player.isShiftKeyDown() || source.is(DamageTypeTags.BYPASSES_ARMOR)
                || !isFourArms(player)) {
            return amount;
        }
        Vec3 from = source.getSourcePosition();
        if (from == null) {
            return amount;
        }
        Vec3 toSource = new Vec3(from.x - player.getX(), 0, from.z - player.getZ());
        if (toSource.lengthSqr() < 1.0e-6) {
            return amount;
        }
        Vec3 facing = Vec3.directionFromRotation(0, player.getYRot());
        if (toSource.normalize().dot(facing) < 0.34) {
            return amount;
        }
        player.serverLevel()
            .playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SHIELD_BLOCK,
                    SoundSource.PLAYERS, 0.6F, 0.7F);
        return amount * GUARD_MULTIPLIER;
    }

    /** Applies the delayed haymaker knockback and resets the combo on a swing that hit nothing. */
    public static void tick(ServerPlayer player, long now) {
        State state = STATES.get(player.getUUID());
        if (state == null) {
            return;
        }
        if (state.pendingVictim != null && now > state.pendingTick) {
            // Vanilla knockback runs after the damage hook and halves earlier velocity, so the
            // extra push waits a tick and only applies if the victim was really hurt.
            Entity entity = player.serverLevel().getEntity(state.pendingVictim);
            if (entity instanceof LivingEntity victim && victim.isAlive() && victim.hurtTime > 0) {
                push(player, victim, HAYMAKER_EXTRA_KNOCKBACK);
            }
            state.pendingVictim = null;
        }
        if (player.swinging && player.swingTime == 0) {
            onSwing(player, now);
        }
    }

    /** A new swing started: if no hit landed with it, the combo is over. */
    public static void onSwing(ServerPlayer player, long now) {
        State state = STATES.get(player.getUUID());
        if (state != null && state.step != 0 && now - state.lastHitTick > 1) {
            state.step = 0;
        }
    }

    public static void forget(ServerPlayer player) {
        STATES.remove(player.getUUID());
    }

    private static void push(ServerPlayer player, LivingEntity victim, double strength) {
        double pushX = player.getX() - victim.getX();
        double pushZ = player.getZ() - victim.getZ();
        if (pushX * pushX + pushZ * pushZ < 1.0e-4) {
            Vec3 look = player.getLookAngle();
            pushX = -look.x;
            pushZ = -look.z;
        }
        victim.knockback(strength, pushX, pushZ);
        victim.hurtMarked = true;
    }

    private static void send(ServerPlayer player, int action) {
        Services.PLATFORM.sendFourArmsAction(player, action);
    }

    /**
     * The thunder clap: a forward cone that damages, knocks back and briefly stuns living things
     * and breaks glass and leaves.
     */
    static void thunderClap(ServerPlayer player, ServerLevel level) {
        Vec3 facing = Vec3.directionFromRotation(0, player.getYRot());
        AABB bounds = player.getBoundingBox().inflate(CLAP_RANGE, 1.5, CLAP_RANGE);
        for (var reached : PartSearch.living(level, bounds,
                entity -> entity.isAlive() && !OmnitrixPowerService.protects(player, entity),
                found -> inCone(player, found.position().x, found.position().z, facing, true))) {
            LivingEntity target = reached.target();
            if (hurtWithoutCombo(target, player.damageSources().playerAttack(player),
                    CLAP_DAMAGE)) {
                push(player, target, 1.8);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 6),
                        player);
            }
        }
        if (player.mayBuild() && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            breakGlassAndLeaves(player, level, facing);
        }
        Vec3 front = player.position().add(facing.scale(2.0));
        level.sendParticles(ParticleTypes.EXPLOSION, front.x, player.getY() + 1.4, front.z, 3, 0.6,
                0.4, 0.6, 0.0);
        level.sendParticles(ParticleTypes.CLOUD, front.x, player.getY() + 1.2, front.z, 30, 1.8,
                0.5, 1.8, 0.08);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.5F, 1.8F);
        send(player, ACTION_CLAP);
    }

    private static void breakGlassAndLeaves(ServerPlayer player, ServerLevel level, Vec3 facing) {
        BlockPos center = player.blockPosition();
        int reach = (int) Math.ceil(CLAP_RANGE);
        // from the player's feet up, so the floor they stand on is never touched
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-reach, 0, -reach),
                center.offset(reach, 2, reach))) {
            if (!inCone(player, pos.getX() + 0.5, pos.getZ() + 0.5, facing, false)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            boolean glass = isGlass(state);
            if ((glass || state.is(BlockTags.LEAVES)) && level.mayInteract(player, pos)
                    && Services.PLATFORM.canBreak(player, pos, state)) {
                level.destroyBlock(pos.immutable(), !glass, player);
            }
        }
    }

    /** Within the clap's range and 60 degrees either side of where the player faces. */
    private static boolean inCone(ServerPlayer player, double x, double z, Vec3 facing,
            boolean entity) {
        double dx = x - player.getX();
        double dz = z - player.getZ();
        double distSqr = dx * dx + dz * dz;
        if (distSqr > CLAP_RANGE * CLAP_RANGE) {
            return false;
        }
        if (distSqr < 1.0e-6) {
            return entity;
        }
        if (entity && distSqr < 1.0) {
            return true;
        }
        double length = Math.sqrt(distSqr);
        return (dx / length) * facing.x + (dz / length) * facing.z >= 0.5;
    }

    private static boolean isGlass(BlockState state) {
        return state.getBlock() instanceof AbstractGlassBlock
                || state.getBlock() instanceof StainedGlassPaneBlock || state.is(Blocks.GLASS_PANE);
    }
}
