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

import io.github.realyusufismail.bentenmod.alien.power.PowerTypes;
import io.github.realyusufismail.bentenmod.entity.part.PartSearch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Second powers that send something out: Heatblast's fire, Eye Guy's ice and Wildvine's seeds. */
final class ElementMoves {
    /** Ticks from the key to the flames leaving the palms. */
    static final int JET_DELAY = 4;
    static final int JET_TICKS = 30;
    private static final double JET_RANGE = 7.0;
    /** The cosine of 25 degrees, the half angle of the cone. */
    private static final double JET_SPREAD = 0.906;
    static final int ICE_DELAY = 5;
    static final double ICE_RANGE = 20.0;
    private static final int ICE_SLOW_TICKS = 60;
    static final int SEED_DELAY = 6;
    private static final double SEED_BURST = 2.5;

    private ElementMoves() {}

    static boolean flameJet(ServerPlayer player) {
        if (eyesUnderWater(player)) {
            player.displayClientMessage(Component.translatable("message.bentenmod.flame_jet_wet"),
                    true);
            return false;
        }
        LastingPowers.start(player, PowerTypes.FLAME_JET, JET_DELAY + JET_TICKS, (who, age) -> {
            if (eyesUnderWater(who)) {
                return false;
            }
            if (age >= JET_DELAY) {
                jet(who, age - JET_DELAY);
            }
            return true;
        });
        return true;
    }

    /** Read from the world rather than the player's own flag, which lags a tick behind. */
    private static boolean eyesUnderWater(ServerPlayer player) {
        // vanilla measures a little below the eyes; an unticked player has no fluid state to ask
        Vec3 eye = player.getEyePosition().subtract(0, 1.0 / 9, 0);
        BlockPos pos = BlockPos.containing(eye);
        FluidState fluid = player.serverLevel().getFluidState(pos);
        return fluid.is(FluidTags.WATER)
                && eye.y < pos.getY() + fluid.getHeight(player.serverLevel(), pos);
    }

    private static void jet(ServerPlayer player, int tick) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        if (tick % 10 == 0) {
            AABB area = player.getBoundingBox().inflate(JET_RANGE);
            var cone = PartSearch.living(level, area,
                    entity -> entity.isAlive() && !OmnitrixPowerService.protects(player, entity),
                    found -> {
                        double along =
                                Mth.clamp(found.centre().subtract(eye).dot(look), 0, JET_RANGE);
                        Vec3 point = PowerTargets.nearest(found.box(), eye.add(look.scale(along)));
                        Vec3 toward = point.subtract(eye);
                        return toward.length() <= JET_RANGE
                                && toward.normalize().dot(look) >= JET_SPREAD
                                && OmnitrixPowerService.sees(player, eye, point);
                    });
            LastingPowers.whileRunning(player, cone, reached -> {
                LivingEntity target = reached.target();
                if (PowerTargets.hit(player, target, 4.0F) && !target.fireImmune()) {
                    target.setSecondsOnFire(4);
                }
            });
        }
        BlockHitResult wall = level.clip(new ClipContext(eye, eye.add(look.scale(JET_RANGE)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        // flames that stop short of a wall rather than showing through it
        double reach = Math.max(0.15, eye.distanceTo(wall.getLocation()) / JET_RANGE);
        for (double side : new double[] {-0.32, 0.32}) {
            OmnitrixPowerService.Aim aim = OmnitrixPowerService.aimFrom(player, side, 0.5);
            Vec3 from = aim.from();
            for (int i = 0; i < 4; i++) {
                Vec3 direction = aim.direction()
                    .add(level.random.nextGaussian() * 0.14, level.random.nextGaussian() * 0.14,
                            level.random.nextGaussian() * 0.14)
                    .normalize();
                // a count of 0 makes the offsets the particle's velocity
                level.sendParticles(ParticleTypes.FLAME, from.x, from.y, from.z, 0, direction.x,
                        direction.y, direction.z, (0.35 + 0.3 * level.random.nextDouble()) * reach);
            }
        }
        if (tick == 0) {
            sound(level, eye, SoundEvents.BLAZE_SHOOT, 1.0F, 0.7F);
        }
        if (tick % 5 == 0) {
            sound(level, eye, SoundEvents.FIRE_AMBIENT, 2.0F, 0.8F);
        }
    }

    static void iceBeam(ServerPlayer player) {
        LastingPowers.after(player, PowerTypes.ICE_BEAM, ICE_DELAY, ElementMoves::beam);
        sound(player.serverLevel(), player.position(), SoundEvents.SNOW_GOLEM_SHOOT, 1.0F, 0.6F);
    }

    private static void beam(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(ICE_RANGE));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        Vec3 limit = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
        PartSearch.Struck struck = OmnitrixPowerService.rayEntity(player, eye, limit);
        Vec3 impact = struck != null ? struck.point() : limit;
        Vec3 chest = eye.add(look.scale(0.4)).add(0, -0.6, 0);
        OmnitrixPowerService.particleLine(level, chest, impact,
                new DustParticleOptions(new Vector3f(0.62F, 0.85F, 1.0F), 1.6F));
        OmnitrixPowerService.particleLine(level, chest.add(0, 0.12, 0), impact,
                ParticleTypes.SNOWFLAKE);
        if (struck != null) {
            LivingEntity target = struck.target();
            if (PowerTargets.hit(player, target, 5.0F)) {
                target.clearFire();
                if (!PowerTargets.unshakable(target)) {
                    target.addEffect(
                            new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ICE_SLOW_TICKS, 3),
                            player);
                    if (target.canFreeze()) {
                        // thaws by 2 a tick: frozen solid now, clear after about 70
                        target.setTicksFrozen(target.getTicksRequiredToFreeze());
                    }
                }
            }
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, impact.x, impact.y, impact.z, 20, 0.2, 0.3,
                0.2, 0.05);
        sound(level, impact, SoundEvents.PLAYER_HURT_FREEZE, 1.2F, 1.0F);
    }

    static void seedBombs(ServerPlayer player) {
        LastingPowers.after(player, PowerTypes.SEED_BOMBS, SEED_DELAY, ElementMoves::lob);
    }

    private static void lob(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 right = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw));
        Vec3 from = eye.add(forward.scale(-0.3)).add(right.scale(0.35)).add(0, 0.35, 0);
        if (!OmnitrixPowerService.sees(player, eye, from)) {
            from = eye;
        }
        for (double spread : new double[] {-0.25, 0, 0.25}) {
            Vec3 direction =
                    player.getLookAngle().add(0, 0.35, 0).add(right.scale(spread)).normalize();
            SeedBomb seed = new SeedBomb(level, player);
            seed.setPos(from.x, from.y, from.z);
            seed.shoot(direction.x, direction.y, direction.z, 0.65F, 0.0F);
            level.addFreshEntity(seed);
        }
        sound(level, from, SoundEvents.SNOWBALL_THROW, 1.0F, 0.5F);
        sound(level, from, SoundEvents.CROP_BREAK, 1.5F, 0.8F);
    }

    private static void burst(ServerPlayer owner, Vec3 at) {
        ServerLevel level = owner.serverLevel();
        for (var reached : PartSearch.living(level, new AABB(at, at).inflate(SEED_BURST),
                entity -> entity.isAlive() && !OmnitrixPowerService.protects(owner, entity),
                found -> PowerTargets.nearest(found.box(), at).distanceTo(at) <= SEED_BURST
                        && OmnitrixPowerService.sees(owner, at, found.centre()))) {
            PowerTargets.hit(owner, reached.target(), 5.0F);
        }
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume,
            float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    /**
     * A snowball that shows a seed and bursts. It is never written to disk and never changes
     * dimension, both of which would bring it back as a plain snowball.
     */
    private static final class SeedBomb extends Snowball {
        private static final int LIFETIME_TICKS = 100;

        private SeedBomb(ServerLevel level, ServerPlayer owner) {
            super(level, owner);
            setItem(new ItemStack(Items.PUMPKIN_SEEDS));
        }

        @Override
        public void tick() {
            super.tick();
            if (!level().isClientSide && tickCount >= LIFETIME_TICKS) {
                discard();
            }
        }

        @Override
        protected boolean canHitEntity(Entity entity) {
            return !(getOwner() instanceof ServerPlayer player
                    && OmnitrixPowerService.protects(player, entity)) && super.canHitEntity(entity);
        }

        /** Without the vanilla block and entity reactions, so that it changes no block. */
        @Override
        protected void onHit(HitResult hit) {
            if (level().isClientSide) {
                return;
            }
            Vec3 at = hit.getLocation();
            if (hit instanceof BlockHitResult block) {
                // just short of the surface, so the burst can't reach through it
                at = at.add(Vec3.atLowerCornerOf(block.getDirection().getNormal()).scale(0.1));
            } else if (hit instanceof EntityHitResult entity) {
                // vanilla reports the entity's feet as the place it was hit
                at = entity.getEntity().getBoundingBox().getCenter();
            }
            if (getOwner() instanceof ServerPlayer owner && owner.isAlive()
                    && owner.level() == level()) {
                burst(owner, at);
            }
            ServerLevel level = (ServerLevel) level();
            level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y, at.z, 24, 1.0, 0.6, 1.0,
                    0);
            sound(level, at, SoundEvents.GENERIC_EXPLODE, 0.6F, 1.7F);
            discard();
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }

        @Override
        public boolean canChangeDimensions() {
            return false;
        }
    }
}
