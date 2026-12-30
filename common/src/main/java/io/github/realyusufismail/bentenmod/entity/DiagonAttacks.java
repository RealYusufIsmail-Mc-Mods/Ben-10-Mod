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

import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.core.init.ItemInit;
import io.github.realyusufismail.bentenmod.entity.DiagonEntity.AttackKind;
import io.github.realyusufismail.bentenmod.rift.RiftArena;
import io.github.realyusufismail.bentenmod.rift.RiftMob;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * What Diagon does in a fight: his attacks, the tentacles and minions he raises and what he draws
 * from the heart shrines. One for each boss. Distances are from the arena centre.
 */
public final class DiagonAttacks {
    public static final float SLAM_DAMAGE = 12.0F;
    public static final double SLAM_RANGE = 11.0;
    public static final double SLAM_SHAKE_RANGE = 24.0;
    public static final float WAVE_DAMAGE = 8.0F;
    public static final double WAVE_START = 4.0;
    public static final double WAVE_END = 34.0;
    public static final double WAVE_SPEED = 0.7;
    public static final double WAVE_THICKNESS = 1.2;
    public static final double WAVE_CLEARANCE = 0.6;
    public static final float LIGHTNING_DAMAGE = 8.0F;
    public static final double LIGHTNING_RADIUS = 2.5;
    public static final double LIGHTNING_RANGE = 40.0;
    public static final int VOLLEY_WARNING_TICKS = 20;
    public static final int VOLLEY_GAP_TICKS = 12;
    public static final float REFLECTED_DAMAGE = 20.0F;
    public static final float BITE_DAMAGE = 14.0F;
    public static final double BITE_RANGE = 4.5;
    public static final double LUNGE = 2.0;
    public static final double BLINK_MIN = 3.0;
    public static final double BLINK_MAX = 6.0;
    public static final int BLINK_COOLDOWN = 200;
    public static final int RAIN_TICKS = 160;
    public static final int RAIN_PERIOD = 10;
    public static final int RAIN_COOLDOWN = 600;
    public static final float RAIN_DAMAGE = 1.5F;
    public static final int BASE_TENTACLES = 2;
    public static final int MAX_TENTACLES = 5;
    public static final double TENTACLE_MIN_DISTANCE = 13.0;
    public static final double TENTACLE_MAX_DISTANCE = 24.0;
    public static final double TENTACLE_REACH = 9.0;
    public static final int REPLACE_TICKS = 300;
    public static final float SEVER_DAMAGE = 25.0F;
    public static final int STAGGER_TICKS = 60;
    public static final double SHRINE_RANGE = 40.0;
    public static final int MAX_LUCUBRA = 6;
    public static final int MAX_ESOTERICA = 4;
    public static final int MINION_WARNING_TICKS = 20;
    public static final double FIGHT_RANGE = 64.0;
    public static final int GIVE_UP_TICKS = 200;

    /** A mark is redrawn once, with this long left: its first dust lasts until then. */
    private static final int MARK_REDRAW_TICKS = 14;
    private static final int MARK_ARCS = 6;
    private static final int BOLT_STRETCHES = 3;
    private static final double BOLT_STRETCH_HEIGHT = 7.0;
    private static final double TENTACLE_SPACING = 6.0;
    private static final double TENTACLE_CLEARANCE = 3.0;
    private static final double TENTACLE_ROOM = 7.0;
    private static final int TENTACLE_SLAM_PERIOD = 50;
    private static final int OUT_OF_REACH_TICKS = 100;
    private static final double MINION_MIN_DISTANCE = 14.0;
    private static final double MINION_MAX_DISTANCE = 26.0;
    private static final int LUCUBRA_PERIOD = 400;
    private static final int ESOTERICA_PERIOD = 500;
    private static final double BLINK_WHEN_FURTHER = 12.0;
    private static final int PAUSE = 50;
    private static final int HURRIED_PAUSE = 40;
    private static final int FIRST_PAUSE = 40;
    private static final int LOAD_GRACE_TICKS = 100;
    private static final double GREETING_RANGE = 48.0;
    private static final ChatFormatting NAME_COLOUR = ChatFormatting.DARK_GREEN;
    private static final DustParticleOptions MARK =
            new DustParticleOptions(new Vector3f(0.62F, 1.0F, 0.23F), 1.6F);
    private static final DustParticleOptions RED =
            new DustParticleOptions(new Vector3f(1.0F, 0.05F, 0.05F), 2.2F);
    private static final DustParticleOptions THREAD =
            new DustParticleOptions(new Vector3f(0.8F, 0.0F, 0.05F), 0.7F);
    private static final DustParticleOptions ACID =
            new DustParticleOptions(new Vector3f(0.45F, 0.95F, 0.1F), 1.0F);

    /** One set of marks: a target is dealt with once, however many of them it stands in. */
    private record Volley(Set<UUID> done) {
    }

    private static final class Strike {
        private final Vec3 at;
        /** How high the marked player was, which is not the floor's height if they hovered. */
        private final double height;
        private final Volley volley;
        private int ticks;

        private Strike(Vec3 at, double height, Volley volley, int ticks) {
            this.at = at;
            this.height = height;
            this.volley = volley;
            this.ticks = ticks;
        }
    }

    private static final class Arm {
        private final DiagonTentacleEntity tentacle;
        private int outOfReach;

        private Arm(DiagonTentacleEntity tentacle) {
            this.tentacle = tentacle;
        }
    }

    private static final class Arrival {
        private final EntityType<? extends Monster> type;
        private final Vec3 at;
        private int ticks = MINION_WARNING_TICKS;

        private Arrival(EntityType<? extends Monster> type, Vec3 at) {
            this.type = type;
            this.at = at;
        }
    }

    private final DiagonEntity boss;
    private final List<Strike> strikes = new ArrayList<>();
    private final List<Arm> arms = new ArrayList<>();
    /** Ticks left until each severed tentacle may be replaced. */
    private final List<Integer> replacements = new ArrayList<>();
    private final List<Arrival> arrivals = new ArrayList<>();
    private final Set<UUID> ringHit = new HashSet<>();
    /** Ticks since the ring set out, or -1 with no ring running. */
    private int ringTicks = -1;
    private int rainTicks;
    private int rainCooldown;
    private int blinkCooldown;
    @Nullable
    private Vec3 blinkTo;
    @Nullable
    private Vec3 lungeTo;
    private float aim;
    @Nullable
    private AttackKind lastKind;
    @Nullable
    private AttackKind kindBefore;
    private boolean busy;
    private int pause = FIRST_PAUSE;
    private int staggerTicks;
    private int idleTicks;
    private int unreachedTicks;
    private int slamClock = TENTACLE_SLAM_PERIOD;
    private int minionClock;
    private int loadGrace;
    private boolean greeted;
    private boolean lowHealthSaid;

    DiagonAttacks(DiagonEntity boss) {
        this.boss = boss;
    }

    public boolean isStaggered() {
        return this.staggerTicks > 0;
    }

    /** Nobody has been near for long enough that he has given up. */
    public boolean isIdle() {
        return this.idleTicks >= GIVE_UP_TICKS;
    }

    public boolean isRaining() {
        return this.rainTicks > 0;
    }

    /** Where the blink under way will put him, or null. */
    @Nullable
    public Vec3 getBlinkDestination() {
        return this.blinkTo;
    }

    /** The tentacles he commands now. */
    public List<DiagonTentacleEntity> getTentacles() {
        return this.arms.stream().map(arm -> arm.tentacle).toList();
    }

    // ------------------------------------------------------------------ tick

    void tick(ServerLevel level) {
        countDown();
        // ones that loaded late: his to command again, or to send down if their time is over
        if (boss.tickCount % 20 == 1) {
            if (boss.getPhase() == 1 && !isIdle()) {
                adoptTentacles(level);
            } else {
                submergeTentacles(level);
            }
            // a shrine that loaded after the change
            if (boss.getPhase() == 2) {
                stopHearts(level);
            }
        }
        tickStrikes(level);
        if (boss.isTransitioning() || !boss.isAlive()) {
            return;
        }
        tickRing(level);
        tickRain(level);
        tickWindUp(level);
        tickArrivals(level);
        if (boss.getPhase() == 1 && boss.tickCount % 10 == 0) {
            drawFromShrines(level);
        }
        if (boss.isNoAi()) {
            return;
        }
        List<ServerPlayer> players = players(level, FIGHT_RANGE);
        if (players.isEmpty()) {
            if (this.idleTicks < GIVE_UP_TICKS && ++this.idleTicks == GIVE_UP_TICKS) {
                giveUp(level);
            }
            return;
        }
        this.idleTicks = 0;
        chatter(players);
        if (boss.getPhase() == 1) {
            tickTentacles(level, players);
        }
        tickMinionClock(level);
        chooseAttack(level, players);
    }

    private void countDown() {
        if (this.staggerTicks > 0) {
            this.staggerTicks--;
        }
        if (this.rainCooldown > 0) {
            this.rainCooldown--;
        }
        if (this.blinkCooldown > 0) {
            this.blinkCooldown--;
        }
        if (this.loadGrace > 0) {
            this.loadGrace--;
        }
        this.replacements.replaceAll(ticks -> ticks - 1);
        this.replacements.removeIf(ticks -> ticks <= 0);
    }

    // ------------------------------------------------------------------ choosing

    private void chooseAttack(ServerLevel level, List<ServerPlayer> players) {
        LivingEntity target = boss.getPhase() == 2 ? prey(level) : null;
        if (target != null) {
            boolean inReach = flatDistance(boss.position(), target.position()) <= BITE_RANGE + LUNGE
                    && Math.abs(target.getY() - boss.getY()) <= 3.0;
            this.unreachedTicks = inReach ? 0 : this.unreachedTicks + 1;
        }
        if (boss.isAttacking()) {
            this.busy = true;
            return;
        }
        if (this.busy) {
            this.busy = false;
            this.pause = pauseBetweenAttacks();
        }
        if (this.pause > 0) {
            this.pause--;
            return;
        }
        if (isStaggered() || boss.isEmerging()) {
            return;
        }
        List<AttackKind> options = boss.getPhase() == 1 ? colossusOptions(level, players)
                : serpentOptions(level, players, target);
        if (options.isEmpty()) {
            // looking for somewhere to blink to is not worth doing every tick
            this.pause = 10;
            return;
        }
        if (this.lastKind != null && this.lastKind == this.kindBefore
                && options.remove(this.lastKind) && options.isEmpty()) {
            // a swing at the air, so a target only one thing can reach is not safe after two of it
            AttackKind spare = boss.getPhase() == 1 ? AttackKind.SLAM : AttackKind.BITE;
            AttackKind other = boss.getPhase() == 1 ? AttackKind.WAVE : AttackKind.LIGHTNING;
            options.add(this.lastKind == spare ? other : spare);
        }
        AttackKind kind = options.get(boss.getRandom().nextInt(options.size()));
        if (kind == AttackKind.SLAM) {
            players.stream()
                .filter(player -> flatDistance(centre(), player.position()) <= SLAM_RANGE)
                .findAny()
                .ifPresent(player -> boss.face(yawTo(player.position())));
        } else if (kind == AttackKind.BITE && target != null) {
            boss.face(yawTo(target.position()));
        }
        if (boss.startAttack(kind) && (kind == AttackKind.LIGHTNING || kind == AttackKind.BLINK)) {
            this.unreachedTicks = 0;
        }
    }

    private int pauseBetweenAttacks() {
        float health = boss.getHealth() / boss.getMaxHealth();
        int ticks = health < 0.6F ? HURRIED_PAUSE : PAUSE;
        return health < 0.25F ? Math.round(ticks * 0.7F) : ticks;
    }

    private List<AttackKind> colossusOptions(ServerLevel level, List<ServerPlayer> players) {
        double nearest = players.stream()
            .mapToDouble(player -> flatDistance(centre(), player.position()))
            .min()
            .orElse(Double.MAX_VALUE);
        List<AttackKind> options = new ArrayList<>();
        if (nearest <= SLAM_RANGE) {
            options.add(AttackKind.SLAM);
        }
        if (nearest <= WAVE_END && this.ringTicks < 0) {
            options.add(AttackKind.WAVE);
        }
        if (!players(level, LIGHTNING_RANGE).isEmpty()) {
            options.add(AttackKind.LIGHTNING);
        }
        return options;
    }

    private List<AttackKind> serpentOptions(ServerLevel level, List<ServerPlayer> players,
            @Nullable LivingEntity target) {
        List<AttackKind> options = new ArrayList<>();
        boolean stuck = this.unreachedTicks >= OUT_OF_REACH_TICKS;
        if (!players(level, LIGHTNING_RANGE).isEmpty()) {
            options.add(AttackKind.LIGHTNING);
        }
        if (target == null) {
            return options;
        }
        double distance = flatDistance(boss.position(), target.position());
        if (this.blinkCooldown == 0 && this.rainTicks == 0
                && (stuck || distance > BLINK_WHEN_FURTHER)
                && findBlinkSpot(level, target) != null) {
            options.add(AttackKind.BLINK);
        }
        if (!stuck) {
            if (distance <= BITE_RANGE + LUNGE) {
                options.add(AttackKind.BITE);
            }
            if (this.rainTicks == 0 && this.rainCooldown == 0 && players.stream()
                .anyMatch(
                        player -> flatDistance(centre(), player.position()) <= RiftArena.RADIUS)) {
                options.add(AttackKind.RAIN);
            }
        }
        return options;
    }

    /** Who the serpent is after. */
    @Nullable
    private LivingEntity prey(ServerLevel level) {
        LivingEntity target = boss.getTarget();
        if (target != null && isFair(target)) {
            return target;
        }
        return nearest(players(level, FIGHT_RANGE), boss.position());
    }

    // ------------------------------------------------------------------ wind-up

    /** Whether an attack can begin; a blink also picks where it will go. */
    boolean prepare(AttackKind kind) {
        if (isStaggered()) {
            return false;
        }
        if (kind != AttackKind.BLINK) {
            return true;
        }
        if (!(boss.level() instanceof ServerLevel level) || isRaining()) {
            return false;
        }
        LivingEntity target = prey(level);
        this.blinkTo = target == null ? null : findBlinkSpot(level, target);
        return this.blinkTo != null;
    }

    void windUp(AttackKind kind) {
        ServerLevel level = (ServerLevel) boss.level();
        this.kindBefore = this.lastKind;
        this.lastKind = kind;
        this.aim = boss.getYRot();
        switch (kind) {
            case SLAM -> boss.playSound(SoundEvents.RAVAGER_ROAR, 4.0F, 0.6F);
            case WAVE -> boss.playSound(SoundEvents.WARDEN_SONIC_CHARGE, 4.0F, 0.6F);
            case LIGHTNING -> {
                boss.playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 4.0F, 0.5F);
                if (boss.getPhase() == 1) {
                    markPlayers(level, kind.windUpTicks);
                }
            }
            case BITE -> {
                boss.playSound(SoundEvents.WARDEN_ANGRY, 4.0F, 0.8F);
                this.lungeTo = lungeSpot(level);
            }
            case RAIN -> {
                boss.playSound(SoundEvents.ELDER_GUARDIAN_CURSE, 4.0F, 0.8F);
                this.rainCooldown = RAIN_COOLDOWN;
                BossChatter.sayVariant(boss, NAME_COLOUR, "diagon.acid_rain", 2);
                warnOfRain(level);
            }
            case BLINK -> {
                this.blinkCooldown = BLINK_COOLDOWN;
                sound(level, this.blinkTo, SoundEvents.ENDERMAN_TELEPORT, 2.0F, 0.5F);
            }
            case NONE -> {
            }
        }
        showWindUp(level, kind);
    }

    private void tickWindUp(ServerLevel level) {
        AttackKind kind = boss.getAttackKind();
        int ticks = boss.getAttackTicks();
        if (kind == AttackKind.LIGHTNING && boss.getPhase() == 2) {
            int first = kind.windUpTicks - VOLLEY_WARNING_TICKS;
            if (ticks >= first && ticks <= first + 2 * VOLLEY_GAP_TICKS
                    && (ticks - first) % VOLLEY_GAP_TICKS == 0) {
                markPlayers(level, VOLLEY_WARNING_TICKS);
            }
        }
        if (kind != AttackKind.NONE && ticks < kind.windUpTicks && ticks % 4 == 0) {
            showWindUp(level, kind);
        }
    }

    private void showWindUp(ServerLevel level, AttackKind kind) {
        switch (kind) {
            case SLAM -> showArc(level, centre(), SLAM_RANGE, this.aim);
            case WAVE -> {
                showCircle(level, MARK, centre(), WAVE_START, 24);
                showCircle(level, MARK, centre(), WAVE_END, 72);
            }
            case BITE -> {
                Vec3 from = this.lungeTo == null ? boss.position() : this.lungeTo;
                showArc(level, from, BITE_RANGE, this.aim);
            }
            case RAIN -> drip(level);
            case BLINK -> {
                if (this.blinkTo != null) {
                    emit(level, ParticleTypes.REVERSE_PORTAL, this.blinkTo.add(0, 2.0, 0), 30, 0.6);
                    showCircle(level, MARK, this.blinkTo, 1.5, 16);
                }
            }
            case LIGHTNING, NONE -> {
            }
        }
    }

    // ------------------------------------------------------------------ impacts

    void impact(AttackKind kind) {
        if (!(boss.level() instanceof ServerLevel level)) {
            return;
        }
        switch (kind) {
            case SLAM -> slam(level);
            case WAVE -> {
                this.ringTicks = 0;
                this.ringHit.clear();
                boss.playSound(SoundEvents.GENERIC_EXPLODE, 4.0F, 0.5F);
            }
            case BITE -> bite(level);
            case RAIN -> this.rainTicks = RAIN_TICKS;
            case BLINK -> blink(level);
            case LIGHTNING, NONE -> {
            }
        }
    }

    private void slam(ServerLevel level) {
        Vec3 centre = centre();
        Vec3 forward = Vec3.directionFromRotation(0.0F, this.aim);
        Vec3 from = centre.add(0, 2.5, 0);
        for (LivingEntity victim : fairWithin(level, centre, SLAM_RANGE + 2.0)) {
            double dy = victim.getY() - centre.y;
            if (!inCone(centre, forward, victim, SLAM_RANGE) || dy < -3.0 || dy > 5.0
                    || isSheltered(level, from, victim)) {
                continue;
            }
            if (victim.hurt(boss.damageSources().mobAttack(boss), SLAM_DAMAGE)) {
                victim.knockback(1.5, centre.x - victim.getX(), centre.z - victim.getZ());
                victim.hurtMarked = true;
            }
        }
        for (double out = 4.0; out <= SLAM_RANGE; out += 3.5) {
            for (int turn = -60; turn <= 60; turn += 20) {
                Vec3 at = centre.add(Vec3.directionFromRotation(0.0F, this.aim + turn).scale(out));
                emit(level, ParticleTypes.EXPLOSION, at.add(0, 0.3, 0), 1, 0.2);
            }
        }
        boss.playSound(SoundEvents.GENERIC_EXPLODE, 4.0F, 0.6F);
        level.broadcastEntityEvent(boss, DiagonEntity.SLAM_EVENT);
    }

    private void tickRing(ServerLevel level) {
        if (this.ringTicks < 0) {
            return;
        }
        double radius = WAVE_START + WAVE_SPEED * this.ringTicks;
        if (radius > WAVE_END) {
            this.ringTicks = -1;
            return;
        }
        Vec3 centre = centre();
        int points = Mth.clamp((int) (radius * 2.0), 12, 48);
        for (int i = 0; i < points; i++) {
            double angle = Mth.TWO_PI * i / points;
            Vec3 at = centre.add(Math.cos(angle) * radius, 0.2, Math.sin(angle) * radius);
            emit(level, MARK, at, 3, 0.4);
        }
        for (LivingEntity victim : fairWithin(level, centre, radius + 2.0)) {
            double girth = victim.getBbWidth() / 2.0;
            double off = Math.abs(flatDistance(centre, victim.position()) - radius);
            double height = victim.getY() - centre.y;
            if (off > WAVE_THICKNESS / 2.0 + girth || height >= WAVE_CLEARANCE || height < -1.5
                    || this.ringHit.contains(victim.getUUID()) || isBehindWall(level, victim)) {
                continue;
            }
            this.ringHit.add(victim.getUUID());
            if (victim.hurt(boss.damageSources().mobAttack(boss), WAVE_DAMAGE)) {
                double lift = 0.7 * Math.max(0.0,
                        1.0 - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
                Vec3 motion = victim.getDeltaMovement();
                victim.setDeltaMovement(motion.x, Math.max(motion.y, lift), motion.z);
                victim.hurtMarked = true;
            }
        }
        // a thorned victim may have pushed him into the change, which ends the ring
        if (this.ringTicks >= 0) {
            this.ringTicks++;
        }
    }

    /** A block at foot height between him and the target. */
    private boolean isBehindWall(ServerLevel level, LivingEntity victim) {
        Vec3 centre = centre();
        Vec3 offset = victim.position().subtract(centre).multiply(1, 0, 1);
        double distance = offset.length();
        BlockPos own = BlockPos.containing(victim.getX(), centre.y + 0.1, victim.getZ());
        for (double out = 2.0; out < distance; out += 0.4) {
            BlockPos at = BlockPos.containing(centre.x + offset.x * out / distance, centre.y + 0.1,
                    centre.z + offset.z * out / distance);
            if (at.equals(own)) {
                return false;
            }
            if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private void markPlayers(ServerLevel level, int ticks) {
        Volley volley = new Volley(new HashSet<>());
        for (ServerPlayer player : players(level, LIGHTNING_RANGE)) {
            Vec3 floor = floorSpot(level, player.getX(), player.getZ(), player.getY());
            Vec3 at = floor == null ? player.position() : floor;
            this.strikes.add(new Strike(at, player.getY(), volley, ticks));
            showMark(level, at);
            sound(level, at, SoundEvents.BEACON_POWER_SELECT, 1.0F, 1.8F);
        }
    }

    private void tickStrikes(ServerLevel level) {
        List<Strike> landing = new ArrayList<>();
        for (Iterator<Strike> all = this.strikes.iterator(); all.hasNext();) {
            Strike strike = all.next();
            if (--strike.ticks <= 0) {
                all.remove();
                landing.add(strike);
            } else if (strike.ticks == MARK_REDRAW_TICKS) {
                showMark(level, strike.at);
            }
        }
        // a sent-back strike can end the fight's shape, and with it the rest of these
        for (Strike strike : landing) {
            if (!boss.isAlive() || boss.isTransitioning()) {
                return;
            }
            land(level, strike);
        }
    }

    private void land(ServerLevel level, Strike strike) {
        showBolt(level, strike.at);
        float damage = boss.isWounded() ? LIGHTNING_DAMAGE / 2.0F : LIGHTNING_DAMAGE;
        DamageSource source = boss.damageSources().indirectMagic(boss, boss);
        for (LivingEntity victim : fairWithin(level, strike.at, LIGHTNING_RADIUS + 2.0)) {
            double reach = LIGHTNING_RADIUS + victim.getBbWidth() / 2.0;
            if (flatDistance(strike.at, victim.position()) > reach
                    || Math.abs(victim.getY() - strike.at.y) > 4.0
                            && Math.abs(victim.getY() - strike.height) > 4.0
                    || !strike.volley.done().add(victim.getUUID())) {
                continue;
            }
            if (victim instanceof ServerPlayer player && player.isBlocking()
                    && player.getMainHandItem().is(ItemInit.SWORD.get())) {
                sendBack(level, player);
            } else {
                victim.hurt(source, damage);
            }
        }
    }

    private void sendBack(ServerLevel level, ServerPlayer player) {
        Vec3 from = player.position().add(0, 1.2, 0);
        Vec3 to = boss.position().add(0, boss.getPhase() == 1 ? 8.0 : 3.0, 0);
        showLine(level, RED, from, to);
        sound(level, player.position(), SoundEvents.SHIELD_BLOCK, 2.0F, 0.6F);
        boss.invulnerableTime = 0;
        boss.hurt(boss.damageSources().indirectMagic(player, player), REFLECTED_DAMAGE);
    }

    // every player is sent every strike: a packet for each stretch or arc, not for each particle
    private void showBolt(ServerLevel level, Vec3 at) {
        for (int stretch = 0; stretch < BOLT_STRETCHES; stretch++) {
            Vec3 middle = at.add((boss.getRandom().nextDouble() - 0.5) * 1.2,
                    (stretch + 0.5) * BOLT_STRETCH_HEIGHT,
                    (boss.getRandom().nextDouble() - 0.5) * 1.2);
            emit(level, RED, middle, 22, 0.12, BOLT_STRETCH_HEIGHT / 3.5, 0.12);
        }
        emit(level, ParticleTypes.FLASH, at.add(0, 0.5, 0), 1, 0.0);
        sound(level, at, SoundEvents.LIGHTNING_BOLT_IMPACT, 2.0F, 0.8F);
        sound(level, at, SoundEvents.LIGHTNING_BOLT_THUNDER, 2.0F, 1.0F);
    }

    /** The warning circle of one strike, scattered along the ring. */
    private void showMark(ServerLevel level, Vec3 at) {
        for (int arc = 0; arc < MARK_ARCS; arc++) {
            double angle = Mth.TWO_PI * arc / MARK_ARCS;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            emit(level, RED, at.add(cos * LIGHTNING_RADIUS, 0.2, sin * LIGHTNING_RADIUS), 4,
                    0.05 + 0.4 * Math.abs(sin), 0.05, 0.05 + 0.4 * Math.abs(cos));
        }
    }

    private Vec3 lungeSpot(ServerLevel level) {
        Vec3 forward = Vec3.directionFromRotation(0.0F, this.aim);
        LivingEntity target = prey(level);
        Vec3 spot = boss.position();
        for (double out = 0.25; out <= LUNGE; out += 0.25) {
            Vec3 next = boss.position().add(forward.scale(out));
            if (!boss.canStandAt(next)
                    || target != null && flatDistance(next, target.position()) < 2.0) {
                break;
            }
            spot = next;
        }
        return spot;
    }

    private void bite(ServerLevel level) {
        if (this.lungeTo != null && boss.canStandAt(this.lungeTo)) {
            boss.setPos(this.lungeTo);
        }
        this.lungeTo = null;
        Vec3 forward = Vec3.directionFromRotation(0.0F, this.aim);
        Vec3 from = boss.position().add(0, 1.5, 0);
        for (LivingEntity victim : fairWithin(level, boss.position(), BITE_RANGE + 2.0)) {
            if (inCone(boss.position(), forward, victim, BITE_RANGE)
                    && Math.abs(victim.getY() - boss.getY()) <= 3.0
                    && !isSheltered(level, from, victim)) {
                victim.hurt(boss.damageSources().mobAttack(boss), BITE_DAMAGE);
            }
        }
        emit(level, ParticleTypes.SWEEP_ATTACK, from.add(forward.scale(2.5)), 8, 1.0);
        boss.playSound(SoundEvents.PHANTOM_BITE, 4.0F, 0.5F);
    }

    @Nullable
    private Vec3 findBlinkSpot(ServerLevel level, LivingEntity target) {
        for (int attempt = 0; attempt < 32; attempt++) {
            // behind them first
            float yaw = attempt < 16
                    ? target.getYRot() + 180.0F + Mth.nextFloat(boss.getRandom(), -60.0F, 60.0F)
                    : boss.getRandom().nextFloat() * 360.0F;
            Vec3 at = target.position()
                .add(Vec3.directionFromRotation(0.0F, yaw)
                    .scale(Mth.nextDouble(boss.getRandom(), BLINK_MIN, BLINK_MAX)));
            Vec3 spot = floorSpot(level, at.x, at.z, target.getY());
            if (spot != null && flatDistance(centre(), spot) <= RiftArena.RADIUS
                    && boss.canStandAt(spot)) {
                return spot;
            }
        }
        return null;
    }

    private void blink(ServerLevel level) {
        Vec3 spot = this.blinkTo;
        this.blinkTo = null;
        if (spot == null || !boss.canStandAt(spot)) {
            return;
        }
        emit(level, ParticleTypes.REVERSE_PORTAL, boss.position().add(0, 2.0, 0), 40, 0.8);
        boss.setPos(spot);
        LivingEntity target = prey(level);
        if (target != null) {
            boss.face(yawTo(target.position()));
        }
        emit(level, ParticleTypes.EXPLOSION, spot.add(0, 1.0, 0), 4, 0.8);
        sound(level, spot, SoundEvents.ENDERMAN_TELEPORT, 3.0F, 0.6F);
    }

    // ------------------------------------------------------------------ acid rain

    private void tickRain(ServerLevel level) {
        boolean gathering = boss.getAttackKind() == AttackKind.RAIN
                && boss.getAttackTicks() < AttackKind.RAIN.windUpTicks;
        if (this.rainTicks <= 0 && !gathering) {
            return;
        }
        if (boss.tickCount % 20 == 0) {
            warnOfRain(level);
        }
        if (this.rainTicks <= 0) {
            return;
        }
        if (boss.tickCount % 2 == 0) {
            drip(level);
        }
        if (this.rainTicks % RAIN_PERIOD == 0) {
            DamageSource source = boss.damageSources().indirectMagic(boss, boss);
            for (ServerPlayer player : players(level, FIGHT_RANGE)) {
                if (flatDistance(centre(), player.position()) <= RiftArena.RADIUS
                        && isUnderOpenSky(level, player)) {
                    soak(player, source);
                }
            }
        }
        this.rainTicks--;
    }

    // no knock-back: being shoved every half second would make cover hard to reach
    private static void soak(ServerPlayer player, DamageSource source) {
        Vec3 motion = player.getDeltaMovement();
        if (player.hurt(source, RAIN_DAMAGE)) {
            player.setDeltaMovement(motion);
            player.hurtMarked = false;
        }
    }

    private static boolean isUnderOpenSky(ServerLevel level, ServerPlayer player) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, player.getBlockX(),
                player.getBlockZ()) <= Mth.floor(player.getEyeY());
    }

    private void warnOfRain(ServerLevel level) {
        Component line = Component.translatable("message." + BenTenMod.MOD_ID + ".diagon_acid_rain")
            .withStyle(ChatFormatting.GREEN);
        for (ServerPlayer player : players(level, FIGHT_RANGE)) {
            player.displayClientMessage(line, true);
        }
    }

    private void drip(ServerLevel level) {
        for (ServerPlayer player : players(level, FIGHT_RANGE)) {
            if (flatDistance(centre(), player.position()) > RiftArena.RADIUS) {
                continue;
            }
            Vec3 above = player.position().add(0, 5.0, 0);
            level.sendParticles(player, ParticleTypes.FALLING_WATER, true, above.x, above.y,
                    above.z, 30, 6.0, 1.5, 6.0, 0.0);
            level.sendParticles(player, ACID, true, above.x, above.y - 2.0, above.z, 20, 6.0, 2.0,
                    6.0, 0.0);
            if (boss.tickCount % 6 == 0) {
                sound(level, player.position(), SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, 1.0F,
                        0.7F);
            }
        }
    }

    // ------------------------------------------------------------------ tentacles

    private void tickTentacles(ServerLevel level, List<ServerPlayer> players) {
        this.arms.removeIf(arm -> arm.tentacle.isRemoved()
                || arm.tentacle.getState() == DiagonTentacleEntity.State.SUBMERGE);
        int wanted = Math.min(MAX_TENTACLES, BASE_TENTACLES + players.size() - 1);
        int missing = wanted - this.arms.size() - this.replacements.size();
        if (this.loadGrace == 0 && boss.tickCount % 10 == 2) {
            for (int i = 0; i < missing; i++) {
                raiseTentacle(level, null);
            }
        }
        for (Arm arm : List.copyOf(this.arms)) {
            DiagonTentacleEntity tentacle = arm.tentacle;
            if (this.arms.size() > wanted && tentacle.isFree()) {
                tentacle.submerge();
                this.arms.remove(arm);
                continue;
            }
            ServerPlayer near = nearest(players, tentacle.position());
            boolean inReach =
                    near != null && tentacle.distanceToSqr(near) <= TENTACLE_REACH * TENTACLE_REACH;
            tentacle.setTarget(inReach ? near : null);
            arm.outOfReach = inReach ? 0 : arm.outOfReach + 1;
            if (arm.outOfReach >= OUT_OF_REACH_TICKS && tentacle.isFree() && near != null) {
                arm.outOfReach = 0;
                if (raiseTentacle(level, near)) {
                    tentacle.submerge();
                    this.arms.remove(arm);
                }
            }
        }
        if (this.slamClock > 0) {
            this.slamClock--;
        }
        if (this.slamClock == 0 && !isStaggered()) {
            for (Arm arm : this.arms) {
                LivingEntity target = arm.tentacle.getTarget();
                if (target != null && arm.tentacle.startSlam(target)) {
                    this.slamClock = TENTACLE_SLAM_PERIOD;
                    break;
                }
            }
        }
    }

    /** Brings one up anywhere in the ring, or in reach of {@code near} if one is given. */
    private boolean raiseTentacle(ServerLevel level, @Nullable ServerPlayer near) {
        Vec3 centre = centre();
        for (int attempt = 0; attempt < 32; attempt++) {
            Vec3 from = near == null ? centre : near.position();
            double out = near == null
                    ? Mth.nextDouble(boss.getRandom(), TENTACLE_MIN_DISTANCE, TENTACLE_MAX_DISTANCE)
                    : Mth.nextDouble(boss.getRandom(), TENTACLE_CLEARANCE, TENTACLE_REACH - 0.5);
            Vec3 at =
                    from.add(Vec3.directionFromRotation(0.0F, boss.getRandom().nextFloat() * 360.0F)
                        .scale(out));
            Vec3 spot = floorSpot(level, at.x, at.z, centre.y);
            if (spot == null || !isRoomForTentacle(level, spot)) {
                continue;
            }
            DiagonTentacleEntity tentacle = EntityTypesInit.DIAGON_TENTACLE.get().create(level);
            if (tentacle == null) {
                return false;
            }
            tentacle.setFightId(boss.getFightId());
            tentacle.moveTo(spot.x, spot.y, spot.z, yawTo(spot) + 180.0F, 0.0F);
            if (!level.addFreshEntity(tentacle)) {
                return false;
            }
            command(tentacle);
            return true;
        }
        return false;
    }

    private boolean isRoomForTentacle(ServerLevel level, Vec3 spot) {
        double distance = flatDistance(centre(), spot);
        if (distance < TENTACLE_MIN_DISTANCE || distance > TENTACLE_MAX_DISTANCE
                || !level.isPositionEntityTicking(BlockPos.containing(spot))) {
            return false;
        }
        if (this.arms.stream()
            .anyMatch(arm -> flatDistance(arm.tentacle.position(), spot) < TENTACLE_SPACING)) {
            return false;
        }
        if (level.players()
            .stream()
            .anyMatch(player -> !player.isSpectator()
                    && flatDistance(player.position(), spot) < TENTACLE_CLEARANCE)) {
            return false;
        }
        return level.noCollision(new AABB(spot.x - 0.8, spot.y + 0.01, spot.z - 0.8, spot.x + 0.8,
                spot.y + TENTACLE_ROOM, spot.z + 0.8));
    }

    private void command(DiagonTentacleEntity tentacle) {
        tentacle.setControlled(true);
        tentacle.setOnSevered(() -> onSevered(tentacle));
        this.arms.add(new Arm(tentacle));
    }

    /** Takes back the ones that outlived a reload, which forgets the list and their hooks. */
    private void adoptTentacles(ServerLevel level) {
        Set<DiagonTentacleEntity> held = new HashSet<>(getTentacles());
        AABB around = new AABB(centre(), centre()).inflate(TENTACLE_MAX_DISTANCE + 4.0, 8.0,
                TENTACLE_MAX_DISTANCE + 4.0);
        level
            .getEntitiesOfClass(DiagonTentacleEntity.class, around,
                    tentacle -> tentacle.isAlive() && tentacle.isControlled()
                            && tentacle.getFightId() == boss.getFightId()
                            && tentacle.getState() != DiagonTentacleEntity.State.SUBMERGE
                            && !held.contains(tentacle))
            .forEach(this::command);
    }

    private void onSevered(DiagonTentacleEntity tentacle) {
        if (!boss.isAlive() || boss.isRemoved()
                || !this.arms.removeIf(arm -> arm.tentacle == tentacle)) {
            return;
        }
        this.replacements.add(REPLACE_TICKS);
        this.staggerTicks = STAGGER_TICKS;
        boss.cancelAttack();
        stopEffects();
        boss.playSound(SoundEvents.ENDER_DRAGON_GROWL, 5.0F, 0.5F);
        boss.invulnerableTime = 0;
        // a source of its own: the shared one would make two cuts in one tick count as one hit
        boss.hurt(new DamageSource(boss.damageSources().generic().typeHolder()), SEVER_DAMAGE);
        BossChatter.sayVariant(boss, NAME_COLOUR, "diagon.severed", 3);
    }

    private void submergeTentacles(ServerLevel level) {
        adoptTentacles(level);
        this.arms.forEach(arm -> arm.tentacle.submerge());
        this.arms.clear();
        this.replacements.clear();
    }

    // ------------------------------------------------------------------ minions and shrines

    private void tickMinionClock(ServerLevel level) {
        int period = boss.getPhase() == 1 ? LUCUBRA_PERIOD : ESOTERICA_PERIOD;
        if (++this.minionClock >= period) {
            this.minionClock = 0;
            summonWave(level);
        }
    }

    /** Calls up this shape's next wave: it arrives after the warning, as far as the cap allows. */
    public void summonWave(ServerLevel level) {
        int players = players(level, FIGHT_RANGE).size();
        boolean colossus = boss.getPhase() == 1;
        EntityType<? extends Monster> type =
                colossus ? EntityTypesInit.LUCUBRA.get() : EntityTypesInit.ESOTERICA.get();
        int size = colossus ? 3 + Math.max(0, players - 1) : 2 + Math.max(0, players - 2);
        int alive = level
            .getEntitiesOfClass(Mob.class, new AABB(centre(), centre()).inflate(FIGHT_RANGE),
                    mob -> mob.getType() == type && mob.isAlive()
                            && ((RiftMob) mob).getFightId() == boss.getFightId())
            .size();
        long coming = this.arrivals.stream().filter(arrival -> arrival.type == type).count();
        int room = (colossus ? MAX_LUCUBRA : MAX_ESOTERICA) - alive - (int) coming;
        for (int i = 0; i < Math.min(size, room); i++) {
            Vec3 spot = minionSpot(level, type);
            if (spot != null) {
                this.arrivals.add(new Arrival(type, spot));
                sound(level, spot, SoundEvents.ROOTED_DIRT_BREAK, 2.0F, 0.5F);
            }
        }
    }

    @Nullable
    private Vec3 minionSpot(ServerLevel level, EntityType<?> type) {
        Vec3 centre = centre();
        Vec3 eyes = centre.add(0, 8.0, 0);
        for (int attempt = 0; attempt < 32; attempt++) {
            Vec3 at = centre.add(Vec3
                .directionFromRotation(0.0F, boss.getRandom().nextFloat() * 360.0F)
                .scale(Mth.nextDouble(boss.getRandom(), MINION_MIN_DISTANCE, MINION_MAX_DISTANCE)));
            Vec3 spot = floorSpot(level, at.x, at.z, centre.y);
            if (spot != null && level.isPositionEntityTicking(BlockPos.containing(spot))
                    && level.noCollision(type.getAABB(spot.x, spot.y, spot.z))
                    && clear(level, eyes, spot.add(0, 0.5, 0))) {
                return spot;
            }
        }
        return null;
    }

    private void tickArrivals(ServerLevel level) {
        for (Iterator<Arrival> all = this.arrivals.iterator(); all.hasNext();) {
            Arrival arrival = all.next();
            if (--arrival.ticks > 0) {
                if (arrival.ticks % 4 == 0) {
                    emit(level, ParticleTypes.WITCH, arrival.at.add(0, 0.8, 0), 12, 0.4);
                    showCircle(level, MARK, arrival.at, 0.8, 8);
                }
                continue;
            }
            all.remove();
            Monster minion = arrival.type.create(level);
            if (minion != null) {
                ((RiftMob) minion).setFightId(boss.getFightId());
                minion.moveTo(arrival.at.x, arrival.at.y, arrival.at.z, yawTo(arrival.at) + 180.0F,
                        0.0F);
                level.addFreshEntity(minion);
                minion.setTarget(nearest(players(level, FIGHT_RANGE), arrival.at));
            }
        }
    }

    private void drawFromShrines(ServerLevel level) {
        if (boss.isWounded() || isStaggered()) {
            return;
        }
        Vec3 centre = centre();
        List<HeartShrineEntity> shrines = beatingShrines(level);
        if (shrines.isEmpty()) {
            return;
        }
        boss.heal(shrines.size());
        if (boss.tickCount % 20 == 0) {
            for (HeartShrineEntity shrine : shrines) {
                showLine(level, THREAD, shrine.position().add(0, 1.8, 0), centre.add(0, 8.0, 0));
            }
        }
    }

    private List<HeartShrineEntity> beatingShrines(ServerLevel level) {
        Vec3 centre = centre();
        return level.getEntitiesOfClass(HeartShrineEntity.class,
                new AABB(centre, centre).inflate(SHRINE_RANGE),
                shrine -> shrine.isBeating() && shrine.getFightId() == boss.getFightId()
                        && shrine.distanceToSqr(centre) <= SHRINE_RANGE * SHRINE_RANGE);
    }

    /** The serpent can't draw on them, so nothing is left to hit for no reason. */
    private void stopHearts(ServerLevel level) {
        beatingShrines(level).forEach(HeartShrineEntity::kill);
    }

    // ------------------------------------------------------------------ the fight's turns

    private void chatter(List<ServerPlayer> players) {
        if (!this.greeted && players.stream()
            .anyMatch(player -> player.distanceToSqr(boss) <= GREETING_RANGE * GREETING_RANGE)) {
            this.greeted = BossChatter.sayVariant(boss, NAME_COLOUR, "diagon.arrival", 3);
        }
        if (!this.lowHealthSaid && boss.getHealth() < boss.getMaxHealth() / 4.0F) {
            this.lowHealthSaid = BossChatter.sayVariant(boss, NAME_COLOUR, "diagon.desperate", 2);
        }
    }

    private void stopEffects() {
        this.strikes.clear();
        this.ringTicks = -1;
        this.blinkTo = null;
        this.lungeTo = null;
    }

    private void giveUp(ServerLevel level) {
        boss.cancelAttack();
        stopEffects();
        this.rainTicks = 0;
        this.arrivals.clear();
        this.unreachedTicks = 0;
        submergeTentacles(level);
    }

    void onChange() {
        if (boss.level() instanceof ServerLevel level) {
            stopEffects();
            this.arrivals.clear();
            this.minionClock = 0;
            this.unreachedTicks = 0;
            this.staggerTicks = 0;
            this.busy = false;
            this.pause = FIRST_PAUSE;
            submergeTentacles(level);
            stopHearts(level);
            BossChatter.sayVariant(boss, NAME_COLOUR, "diagon.phase_two", 2);
        }
    }

    void farewell() {
        BossChatter.sayLast(boss, NAME_COLOUR, "diagon.death", 2);
    }

    /** He has died or been taken out of the world: nothing of his keeps going. */
    void end() {
        if (boss.level() instanceof ServerLevel level) {
            stopEffects();
            this.rainTicks = 0;
            this.arrivals.clear();
            submergeTentacles(level);
        }
    }

    // ------------------------------------------------------------------ save

    void save(CompoundTag tag) {
        tag.putBoolean("Greeted", this.greeted);
        tag.putBoolean("LowHealthSaid", this.lowHealthSaid);
    }

    void load(CompoundTag tag) {
        this.greeted = tag.getBoolean("Greeted");
        this.lowHealthSaid = tag.getBoolean("LowHealthSaid");
        // his tentacles' chunks may load after his: raising new ones at once would double them
        this.loadGrace = LOAD_GRACE_TICKS;
    }

    // ------------------------------------------------------------------ targets and places

    private Vec3 centre() {
        return Vec3.atBottomCenterOf(boss.getArenaCentre());
    }

    private List<ServerPlayer> players(ServerLevel level, double range) {
        Vec3 centre = centre();
        return level.players()
            .stream()
            .filter(player -> isFair(player) && player.distanceToSqr(centre) <= range * range)
            .toList();
    }

    @Nullable
    private static ServerPlayer nearest(List<ServerPlayer> players, Vec3 to) {
        ServerPlayer nearest = null;
        for (ServerPlayer player : players) {
            if (nearest == null || player.distanceToSqr(to) < nearest.distanceToSqr(to)) {
                nearest = player;
            }
        }
        return nearest;
    }

    private boolean isFair(LivingEntity victim) {
        return victim != boss && victim.isAlive() && !(victim instanceof RiftMob)
                && !victim.isSpectator()
                && !(victim instanceof Player player && player.isCreative());
    }

    private List<LivingEntity> fairWithin(ServerLevel level, Vec3 at, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class,
                new AABB(at, at).inflate(radius, 8.0, radius), this::isFair);
    }

    private static boolean inCone(Vec3 from, Vec3 forward, LivingEntity victim, double range) {
        Vec3 offset = victim.position().subtract(from).multiply(1, 0, 1);
        double distance = offset.length();
        return distance <= range + victim.getBbWidth() / 2.0
                && offset.dot(forward) >= distance * 0.5;
    }

    private boolean isSheltered(ServerLevel level, Vec3 from, LivingEntity victim) {
        return !clear(level, from, victim.getEyePosition())
                && !clear(level, from, victim.getBoundingBox().getCenter());
    }

    private boolean clear(ServerLevel level, Vec3 from, Vec3 to) {
        return level
            .clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                    boss))
            .getType() == HitResult.Type.MISS;
    }

    /** Where feet would rest in this column, within a few blocks of a height, or null. */
    @Nullable
    private static Vec3 floorSpot(ServerLevel level, double x, double z, double y) {
        for (int feet = Mth.floor(y) + 2; feet >= Mth.floor(y) - 3; feet--) {
            BlockPos under = BlockPos.containing(x, feet - 1, z);
            VoxelShape shape = level.getBlockState(under).getCollisionShape(level, under);
            if (shape.isEmpty()) {
                continue;
            }
            double top = under.getY() + shape.max(Direction.Axis.Y);
            BlockPos at = BlockPos.containing(x, top + 0.01, z);
            if (at.equals(under)
                    || level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
                return new Vec3(x, top, z);
            }
        }
        return null;
    }

    private static double flatDistance(Vec3 a, Vec3 b) {
        return Math.sqrt((a.x - b.x) * (a.x - b.x) + (a.z - b.z) * (a.z - b.z));
    }

    private float yawTo(Vec3 at) {
        return (float) (Mth.atan2(at.z - boss.getZ(), at.x - boss.getX()) * Mth.RAD_TO_DEG) - 90.0F;
    }

    // ------------------------------------------------------------------ looks and sounds

    private void emit(ServerLevel level, ParticleOptions particle, Vec3 at, int count,
            double spread) {
        emit(level, particle, at, count, spread, 0.05, spread);
    }

    private void emit(ServerLevel level, ParticleOptions particle, Vec3 at, int count,
            double spreadX, double spreadY, double spreadZ) {
        Vec3 centre = centre();
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(centre) <= FIGHT_RANGE * FIGHT_RANGE) {
                level.sendParticles(player, particle, true, at.x, at.y, at.z, count, spreadX,
                        spreadY, spreadZ, 0.0);
            }
        }
    }

    private void showCircle(ServerLevel level, ParticleOptions particle, Vec3 middle, double radius,
            int points) {
        for (int i = 0; i < points; i++) {
            double angle = Mth.TWO_PI * i / points;
            emit(level, particle,
                    middle.add(Math.cos(angle) * radius, 0.2, Math.sin(angle) * radius), 1, 0.05);
        }
    }

    /** The edge of a 120 degree fan: its arc and both sides. */
    private void showArc(ServerLevel level, Vec3 from, double range, float yaw) {
        for (int turn = -60; turn <= 60; turn += 6) {
            Vec3 way = Vec3.directionFromRotation(0.0F, yaw + turn);
            emit(level, MARK, from.add(way.scale(range)).add(0, 0.2, 0), 1, 0.05);
        }
        for (int turn = -60; turn <= 60; turn += 120) {
            Vec3 way = Vec3.directionFromRotation(0.0F, yaw + turn);
            for (double out = 1.0; out < range; out += 1.0) {
                emit(level, MARK, from.add(way.scale(out)).add(0, 0.2, 0), 1, 0.05);
            }
        }
    }

    private void showLine(ServerLevel level, ParticleOptions particle, Vec3 from, Vec3 to) {
        Vec3 along = to.subtract(from);
        int points = Mth.clamp((int) along.length(), 4, 40);
        for (int i = 0; i <= points; i++) {
            emit(level, particle, from.add(along.scale((double) i / points)), 1, 0.0);
        }
    }

    private static void sound(ServerLevel level, @Nullable Vec3 at, SoundEvent sound, float volume,
            float pitch) {
        if (at != null) {
            level.playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch);
        }
    }
}
