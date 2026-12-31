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
package io.github.realyusufismail.bentenmod.entity.rustbucket;

import io.github.realyusufismail.bentenmod.entity.part.PartSearch;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixPowerService;
import io.github.realyusufismail.bentenmod.omnitrix.PowerTargets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * What a {@link RustbucketEntity} fights with, on the server: the beam from its side panels, which
 * the driver fires, and the ram, which hurts what he drives into with the thrusters lit. Nothing
 * here takes a position, a speed or a rate from a client.
 */
final class RustbucketWeapons {
    private static final float BEAM_DAMAGE = 8.0F;
    private static final double BEAM_RANGE = 40.0;
    private static final float BEAM_COST = 8.0F;
    private static final int BEAM_WAIT = 10;
    private static final int PANELS_STAY = 40;
    private static final int MESSAGE_WAIT = 20;
    private static final DustParticleOptions BEAM =
            new DustParticleOptions(new Vector3f(0.23F, 0.9F, 1.0F), 1.0F);
    private static final double PARTICLE_SPACING = 0.8;

    /** At the thrusters' top speed, and in proportion below it. */
    private static final float RAM_DAMAGE = 18.0F;
    private static final double RAM_SPEED = 0.3;
    private static final int RAM_WAIT = 20;
    /** How long one it has thrown keeps the ram's shove, rather than being pushed aside. */
    private static final int THROWN_TICKS = 10;
    private static final double SHOVE_AHEAD = 0.3;
    private static final double SHOVE_ASIDE = 0.6;
    private static final double SHOVE_UP = 0.35;
    /** A driver's packets arrive unevenly, so the speed is taken over this many ticks. */
    private static final int SPEED_TICKS = 4;

    private final RustbucketEntity vehicle;
    private int age;
    private int beamWait;
    private int messageWait;
    private int panelsLeft;
    @Nullable
    private Player shooter;

    @Nullable
    private Vec3 last;
    private final double[] advances = new double[SPEED_TICKS];
    /** How far ahead it went in the last tick. */
    private double advance;
    /** What the thrusters could have it doing by now, which its speed is never counted above. */
    private double ramp;
    /** What the ram counts it as doing. */
    private double speed;
    private final Map<UUID, Ram> rams = new HashMap<>();

    private record Ram(int at, boolean thrown) {
    }

    RustbucketWeapons(RustbucketEntity vehicle) {
        this.vehicle = vehicle;
    }

    void tick() {
        this.age++;
        if (this.beamWait > 0) {
            this.beamWait--;
        }
        if (this.messageWait > 0) {
            this.messageWait--;
        }
        if (this.panelsLeft > 0
                && (--this.panelsLeft == 0 || this.vehicle.driver() != this.shooter)) {
            closePanels();
        }
        this.rams.values().removeIf(ram -> this.age - ram.at() >= RAM_WAIT);
    }

    private void closePanels() {
        this.panelsLeft = 0;
        this.shooter = null;
        this.vehicle.setPanelsOpen(false);
    }

    /**
     * From where the server has had the vehicle. It picks up no faster than the thrusters make it,
     * so a client that hops or jitters it gets no more out of the ram than one that drives. The
     * ramp falls no faster either, so that one late packet doesn't cost an honest driver a run-up,
     * but all at once below the ram's speed: one that has stopped starts again from there. With the
     * thrusters out it is never counted as doing more than a cruise, or than coasting down from
     * what it was, as a client may drive as fast unlit and light them only to hit.
     */
    private void measure() {
        Vec3 now = this.vehicle.position();
        Vec3 ahead = RustbucketBoxes.heading(this.vehicle.getYRot());
        this.advance = this.last == null ? 0.0
                : (now.x - this.last.x) * ahead.x + (now.z - this.last.z) * ahead.z;
        this.last = now;
        // only forwards is cut short, so it never counts as doing more than it did
        this.advances[this.age % SPEED_TICKS] = Math.min(this.advance, 2 * RustbucketDrive.THRUST);
        double average = Arrays.stream(this.advances).sum() / SPEED_TICKS;
        double change = RustbucketDrive.THRUST_ACCELERATION;
        double slowest = average < RAM_SPEED ? average : this.ramp - change;
        double most = this.vehicle.isThrusting() ? RustbucketDrive.THRUST
                : Math.max(RustbucketDrive.CRUISE, this.ramp - RustbucketDrive.COASTING);
        this.ramp = Mth.clamp(Math.min(Math.max(average, slowest), this.ramp + change), 0.0, most);
        this.speed = Mth.clamp(average, 0.0, this.ramp);
    }

    /** The one at the wheel has asked for a shot. */
    void fire(ServerPlayer driver) {
        if (this.vehicle.isWreck()) {
            refuse(driver, "message.bentenmod.rustbucket_wreck");
            return;
        }
        if (this.vehicle.driver() != driver) {
            return;
        }
        if (this.beamWait > 0) {
            return;
        }
        if (!this.vehicle.drawEnergy(BEAM_COST)) {
            refuse(driver, "message.bentenmod.rustbucket_no_energy");
            return;
        }
        this.beamWait = BEAM_WAIT;
        this.panelsLeft = PANELS_STAY;
        this.shooter = driver;
        this.vehicle.setPanelsOpen(true);
        shoot(driver);
    }

    private void refuse(ServerPlayer driver, String key) {
        if (this.messageWait == 0) {
            RustbucketEntity.tell(driver, key);
            this.messageWait = MESSAGE_WAIT;
        }
    }

    private void shoot(ServerPlayer driver) {
        ServerLevel level = driver.serverLevel();
        RustbucketStance.Pose pose = this.vehicle.stance().pose(1.0F);
        Vec3 eye = eye(driver, pose);
        Vec3 end = RustbucketEdges.loadedTo(level, eye,
                eye.add(driver.getLookAngle().scale(BEAM_RANGE)));
        BlockHitResult wall = clip(driver, eye, end);
        Vec3 limit = wall.getType() == HitResult.Type.MISS ? end : wall.getLocation();
        PartSearch.Struck struck =
                PartSearch.ray(driver, eye, limit, living -> isTarget(driver, living));
        // a ray takes a little more than the box, which would reach one behind a pane
        if (struck != null && clip(driver, eye, PowerTargets.nearest(struck.box(), struck.point()))
            .getType() != HitResult.Type.MISS) {
            struck = null;
        }
        Vec3 impact = struck == null ? limit : struck.point();
        for (Vec3 muzzle : RustbucketStance.muzzles(this.vehicle.position(), this.vehicle.getYRot(),
                pose)) {
            line(level, driver, muzzle, impact);
            level.playSound(null, muzzle.x, muzzle.y, muzzle.z, SoundEvents.SHULKER_SHOOT,
                    SoundSource.NEUTRAL, 1.0F, 1.6F);
        }
        send(level, driver, ParticleTypes.ELECTRIC_SPARK, impact, 8, 0.1);
        if (struck != null) {
            PowerTargets.hit(struck.target(), source(driver), BEAM_DAMAGE);
        }
    }

    /**
     * Where his eyes are on the body as it leans, which is where his own screen has them. Beside a
     * wall that can be inside a block, and then they are where they are on a level one.
     */
    private Vec3 eye(ServerPlayer driver, RustbucketStance.Pose pose) {
        Vec3 level = driver.getEyePosition();
        Vec3 leaning = RustbucketStance.seat(this.vehicle.position(), this.vehicle.getYRot(),
                this.vehicle.seatOf(driver), 0.0F, pose);
        return clip(driver, level, leaning).getType() == HitResult.Type.MISS ? leaning : level;
    }

    /** As far as the chunks are loaded, since a ray would load the ones it went into. */
    private static BlockHitResult clip(ServerPlayer driver, Vec3 from, Vec3 to) {
        return driver.level()
            .clip(new ClipContext(from, RustbucketEdges.loadedTo(driver.level(), from, to),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, driver));
    }

    private static void line(ServerLevel level, ServerPlayer driver, Vec3 from, Vec3 to) {
        Vec3 step = to.subtract(from);
        double length = step.length();
        for (double at = 0.0; at < length; at += PARTICLE_SPACING) {
            send(level, driver, BEAM, from.add(step.scale(at / length)), 1, 0.0);
        }
    }

    /** The driver sees it to the end of its range, others as far as particles usually show. */
    private static void send(ServerLevel level, ServerPlayer driver, ParticleOptions particle,
            Vec3 at, int count, double spread) {
        for (ServerPlayer viewer : level.players()) {
            level.sendParticles(viewer, particle, viewer == driver, at.x, at.y, at.z, count, spread,
                    spread, spread, 0.0);
        }
    }

    /**
     * Hurts what the front box has run into. Called every tick after the thrusters, so that the
     * speed is judged by whether they are lit now, and before what is in the way is pushed aside.
     */
    void ram() {
        measure();
        if (!this.vehicle.isThrusting() || this.advance <= 0.0 || this.speed <= RAM_SPEED
                || !(this.vehicle.driver() instanceof ServerPlayer driver)) {
            return;
        }
        float damage = (float) (RAM_DAMAGE * this.speed / RustbucketDrive.THRUST);
        Vec3 position = this.vehicle.position();
        AABB front = RustbucketBoxes.box(position, this.vehicle.getYRot(), RustbucketBoxes.FRONT);
        Vec3 ahead = RustbucketBoxes.heading(this.vehicle.getYRot());
        Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
        for (PartSearch.Reached reached : PartSearch.living(this.vehicle.level(), front,
                living -> isTarget(driver, living) && !living.isPassenger()
                        && !this.rams.containsKey(living.getUUID()))) {
            LivingEntity target = reached.target();
            // a hit that is turned away counts too, or a raised shield would be worn out at once
            boolean hurt = PowerTargets.hit(target, source(driver), damage);
            this.rams.put(target.getUUID(), new Ram(this.age, hurt));
            if (hurt) {
                double side = reached.position().subtract(position).dot(right) < 0.0 ? -SHOVE_ASIDE
                        : SHOVE_ASIDE;
                PowerTargets.shove(target,
                        ahead.scale(this.speed + SHOVE_AHEAD)
                            .add(right.scale(side))
                            .add(0.0, SHOVE_UP, 0.0));
            }
        }
    }

    boolean hasThrown(Entity entity) {
        Ram ram = this.rams.get(entity.getUUID());
        return ram != null && ram.thrown() && this.age - ram.at() < THROWN_TICKS;
    }

    /**
     * Never anyone aboard, nor what is spared, nor what carries one who is: a blow to a mount would
     * throw its rider with it.
     */
    private boolean isTarget(ServerPlayer driver, LivingEntity living) {
        if (!living.isAlive() || living.isSpectator() || living.getVehicle() == this.vehicle
                || isSpared(driver, living)) {
            return false;
        }
        for (Entity rider : living.getIndirectPassengers()) {
            if (isSpared(driver, rider)) {
                return false;
            }
        }
        return true;
    }

    /** What the driver's own powers would spare, and players the PvP rules do. */
    private static boolean isSpared(ServerPlayer driver, Entity entity) {
        return OmnitrixPowerService.protects(driver, entity)
                || entity instanceof Player player && !driver.canHarmPlayer(player);
    }

    private DamageSource source(ServerPlayer driver) {
        var types = this.vehicle.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        return new DamageSource(types.getHolderOrThrow(RustbucketEntity.DAMAGE_TYPE), this.vehicle,
                driver);
    }
}
