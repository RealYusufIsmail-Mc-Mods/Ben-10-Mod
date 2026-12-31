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

import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.advancement.OmnitrixTriggers;
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.core.init.ItemInit;
import io.github.realyusufismail.bentenmod.entity.animation.EntityLoopController;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixPowerService;
import io.github.realyusufismail.bentenmod.omnitrix.PowerTargets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.LongSupplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Grandpa Max's RV. A plain entity, not a living one, so that powers which search for living things
 * leave it alone. Its own box is the middle one of {@link RustbucketBoxes}; a
 * {@link RustbucketPartEntity} stands in for each of the other two.
 */
public class RustbucketEntity extends Entity implements GeoEntity, HasCustomInventoryScreen {
    public static final RawAnimation IDLE =
            RawAnimation.begin().thenLoop("animation.rustbucket.idle");
    public static final RawAnimation THRUSTERS_OUT =
            RawAnimation.begin().thenPlayAndHold("animation.rustbucket.thrusters_out");
    public static final RawAnimation WRECKED =
            RawAnimation.begin().thenPlayAndHold("animation.rustbucket.wreck");
    public static final RawAnimation PANELS_OPEN =
            RawAnimation.begin().thenPlayAndHold("animation.rustbucket.panels_open");
    public static final RawAnimation RAM_OUT =
            RawAnimation.begin().thenPlayAndHold("animation.rustbucket.ram_out");

    /** The model reaches this far from the position at any yaw, its thrusters out. */
    private static final double CULLING_REACH = 5.0;
    /** A lean on a ledge, or a climb still being eased, takes it this far under its base. */
    private static final double CULLING_BELOW = 3.0;
    private static final double CULLING_ABOVE = 5.0;

    /**
     * What its weapons deal, the driver being the cause and the vehicle, or its missile, the direct
     * one.
     */
    public static final ResourceKey<DamageType> DAMAGE_TYPE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BenTenMod.getModIdAndName("rustbucket"));

    /** Extra blocks the third-person camera sits back for whoever is aboard. */
    public static final double CAMERA_EXTRA = 6.0;

    public static final float MAX_HEALTH = 200.0F;
    /** A wreck works again from here. */
    public static final float WORKING_HEALTH = 50.0F;
    public static final float REPAIR_PER_INGOT = 20.0F;
    public static final float MAX_ENERGY = 100.0F;
    /** Energy the thrusters burn a tick. */
    public static final float THRUST_COST = 1.5F;
    /** Energy that comes back a tick, once nothing has drawn on it for {@link #REFILL_DELAY}. */
    public static final float REFILL = 0.5F;
    public static final int REFILL_DELAY = 40;
    /** Once run dry, the thrusters stay out until there is this much again. */
    public static final float RELIGHT_ENERGY = 15.0F;
    public static final int STORAGE_SIZE = 54;
    /** Under this key on the item of a packed Rustbucket. */
    public static final String ITEM_STATE = "Rustbucket";

    private static final double STORAGE_REACH = 8.0;
    private static final double BRAKE = 0.6;
    private static final double STOPPED = 0.01;
    private static final int GROUND_CHECK_TICKS = 10;
    /** The most seats taken by riders who may not drive, so that someone who may has one. */
    private static final int MOST_PASSENGERS = RustbucketSeats.COUNT - 1;
    /** The most a living thing in the way is moved in a tick, a little over the top speed. */
    private static final double MOST_SHOVE = RustbucketDrive.THRUST + 0.1;
    private static final double MOST_PLAYER_SHOVE = 0.5;
    /** How much vanilla lets a box sink into a block in its own checks. */
    static final double TOUCHING = 0.0625;
    /** A drop in one move that vanilla wouldn't count as floating. */
    private static final double REAL_DROP = 0.03125;
    /** Rounding in the height of one that rests on something. */
    static final double SLACK = 1.0E-3;
    /** Rounding where two faces meet. */
    static final double FACE = 1.0E-5;
    /** Health lava costs it, once however many boxes are in, and the ticks between. */
    private static final float LAVA_DAMAGE = 4.0F;
    private static final int LAVA_PAUSE = 20;
    /** Ticks until the next look for lava after finding none. */
    private static final int LAVA_LOOK = 10;
    /**
     * Holds the chunks it returns to for long enough that its riders' own tickets take over. Ended
     * sooner, the chunk could be unloaded again with them aboard.
     */
    private static final TicketType<Integer> RETURN_TICKET =
            TicketType.create("bentenmod_rustbucket_return", Integer::compareTo, 600);
    private static final int RETURN_RADIUS = 3;

    private static final EntityDataAccessor<Float> HEALTH =
            SynchedEntityData.defineId(RustbucketEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> WRECK =
            SynchedEntityData.defineId(RustbucketEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> ENERGY =
            SynchedEntityData.defineId(RustbucketEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> MISSILE_POD =
            SynchedEntityData.defineId(RustbucketEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SHARED =
            SynchedEntityData.defineId(RustbucketEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(RustbucketEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    // the entity id, as only the server knows who is an operator
    private static final EntityDataAccessor<Integer> WHEEL =
            SynchedEntityData.defineId(RustbucketEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> THRUSTING =
            SynchedEntityData.defineId(RustbucketEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> PANELS =
            SynchedEntityData.defineId(RustbucketEntity.class, EntityDataSerializers.BOOLEAN);

    // the wait is the server's, and whole seconds change seldom enough to send
    private static final EntityDataAccessor<Integer> MISSILE_SECONDS =
            SynchedEntityData.defineId(RustbucketEntity.class, EntityDataSerializers.INT);

    // not a Container itself, or hoppers would empty a locked vehicle
    private final SimpleContainer storage = new SimpleContainer(STORAGE_SIZE) {
        @Override
        public boolean stillValid(Player player) {
            return canReachStorage(player);
        }
    };
    private final RustbucketPartEntity[] parts = new RustbucketPartEntity[2];

    // not the entity's own motion, which blasts, fishing rods and water write to
    private Vec3 velocity = Vec3.ZERO;
    @Nullable
    private Vec3 lastGround;
    /** Back from the void with nothing under it: it hangs there until it has ground again. */
    private boolean adrift;
    /** At rest at its draft, so that it only looks now and then, as one on the ground does. */
    private boolean afloat;

    @Nullable
    private DamageSource lastSource;
    private long lastHurtTick;
    private float lastAmount;

    private final RustbucketFall fall = new RustbucketFall();
    private int lavaWait;
    private final RustbucketJudge judge = new RustbucketJudge(this);
    final RustbucketCabin cabin = new RustbucketCabin(this);
    private final RustbucketWeapons weapons = new RustbucketWeapons(this);
    /** Where it was when the driver's last move packet reached {@link #move}. */
    @Nullable
    private RustbucketJudge.Claim claim;

    private int unusedTicks;
    private boolean ranDry;
    @Nullable
    private Vec3 tickedPosition;
    private float tickedYRot;
    @Nullable
    private ServerPlayer lastDriver;
    /** Let go of the wheel, and not yet told where the vehicle came to rest. */
    @Nullable
    private ServerPlayer formerDriver;
    private boolean toldFormerDriver;

    private final RustbucketFollow follow = new RustbucketFollow();
    private final RustbucketStance stance = new RustbucketStance();
    private final AnimatableInstanceCache animatableCache = GeckoLibUtil.createInstanceCache(this);

    public RustbucketEntity(EntityType<? extends RustbucketEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(HEALTH, MAX_HEALTH);
        this.entityData.define(WRECK, false);
        this.entityData.define(ENERGY, MAX_ENERGY);
        this.entityData.define(MISSILE_POD, false);
        this.entityData.define(SHARED, false);
        this.entityData.define(OWNER, Optional.empty());
        this.entityData.define(WHEEL, -1);
        this.entityData.define(THRUSTING, false);
        this.entityData.define(PANELS, false);
        this.entityData.define(MISSILE_SECONDS, 0);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers
            .add(new EntityLoopController<>(this, "idle", 4, () -> driver() == null ? null : IDLE));
        controllers.add(new EntityLoopController<>(this, "thrusters", 0,
                () -> isThrusting() ? THRUSTERS_OUT : null));
        controllers.add(new EntityLoopController<>(this, "panels", 0,
                () -> arePanelsOpen() ? PANELS_OPEN : null));
        controllers
            .add(new EntityLoopController<>(this, "ram", 0, () -> isThrusting() ? RAM_OUT : null));
        controllers
            .add(new EntityLoopController<>(this, "wreck", 0, () -> isWreck() ? WRECKED : null));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animatableCache;
    }

    /** So that what a stopped clip moved eases back. */
    @Override
    public double getBoneResetTime() {
        return 5.0;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(getX() - CULLING_REACH, getY() - CULLING_BELOW, getZ() - CULLING_REACH,
                getX() + CULLING_REACH, getY() + CULLING_ABOVE, getZ() + CULLING_REACH);
    }

    /** Whether the thrusters are burning, as the server last said. */
    public boolean isThrusting() {
        return this.entityData.get(THRUSTING);
    }

    /** Whether the side panels are out, as they are for a while after a shot. */
    public boolean arePanelsOpen() {
        return this.entityData.get(PANELS);
    }

    void setPanelsOpen(boolean open) {
        this.entityData.set(PANELS, open);
    }

    /** How it lies on the ground, which the server keeps up only while somebody is at the wheel. */
    public RustbucketStance stance() {
        return this.stance;
    }

    public float health() {
        return this.entityData.get(HEALTH);
    }

    public boolean isWreck() {
        return this.entityData.get(WRECK);
    }

    public void setHealth(float health) {
        float clamped = Mth.clamp(health, 0.0F, MAX_HEALTH);
        this.entityData.set(HEALTH, clamped);
        if (clamped <= 0.0F) {
            this.entityData.set(WRECK, true);
        } else if (clamped >= WORKING_HEALTH) {
            this.entityData.set(WRECK, false);
        }
    }

    public float energy() {
        return this.entityData.get(ENERGY);
    }

    public void setEnergy(float energy) {
        this.entityData.set(ENERGY, Mth.clamp(energy, 0.0F, MAX_ENERGY));
    }

    public boolean thrustersReady() {
        return energy() > 0.0F && !this.ranDry;
    }

    /** For a weapon, which holds off the refill as the thrusters do. */
    boolean drawEnergy(float cost) {
        if (energy() < cost) {
            return false;
        }
        setEnergy(energy() - cost);
        this.unusedTicks = 0;
        return true;
    }

    /** What moves it, in place of the entity's own motion. */
    public Vec3 velocity() {
        return this.velocity;
    }

    /** Seconds until the pod can fire again, rounded up, as the server last said. */
    public int missileSeconds() {
        return this.entityData.get(MISSILE_SECONDS);
    }

    void setMissileSeconds(int seconds) {
        this.entityData.set(MISSILE_SECONDS, seconds);
    }

    /** How far along the ground it went in the last tick, on whichever side this is asked. */
    public double groundSpeed() {
        return Math.hypot(getX() - this.xOld, getZ() - this.zOld);
    }

    public boolean hasMissilePod() {
        return this.entityData.get(MISSILE_POD);
    }

    public void setMissilePod(boolean fitted) {
        this.entityData.set(MISSILE_POD, fitted);
    }

    @Nullable
    public UUID owner() {
        return this.entityData.get(OWNER).orElse(null);
    }

    public void setOwner(@Nullable UUID owner) {
        this.entityData.set(OWNER, Optional.ofNullable(owner));
    }

    public boolean isShared() {
        return this.entityData.get(SHARED);
    }

    /** The owner, and operators, who may do whatever he may. */
    public boolean isOwnerOrBypasses(Player player) {
        return player.getUUID().equals(owner()) || player.hasPermissions(2);
    }

    /** Whether he may use what is inside: the owner, or anyone once it is shared. */
    public boolean mayUse(Player player) {
        return isShared() || isOwnerOrBypasses(player);
    }

    /**
     * Whether the inventory key opens the player's own inventory from his seat in a Rustbucket, as
     * he may not use its storage. Asked by his client, which knows the owner, whether it is shared
     * and its own permission level. The server judges the storage for itself.
     */
    public static boolean keepsOwnInventory(Player player) {
        return player.getVehicle() instanceof RustbucketEntity vehicle && !vehicle.mayUse(player);
    }

    /** Who is at the wheel. Nobody drives a wreck. */
    @Nullable
    public Player driver() {
        return isWreck() ? null : wheelHolder();
    }

    /** Whether the player is in the driver's seat, a wreck's included. Asked on both sides. */
    public static boolean isAtWheel(Player player) {
        return player.getVehicle() instanceof RustbucketEntity vehicle
                && vehicle.wheelHolder() == player;
    }

    /** The power keys of the one at the wheel: the beam, and a missile from the pod. */
    public void useWeapon(ServerPlayer driver, boolean secondary) {
        if (secondary) {
            this.weapons.launch(driver);
        } else {
            this.weapons.fire(driver);
        }
    }

    /** His client moves it, as with a boat, and the server checks what it is sent. */
    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return driver();
    }

    /** So that his sprint key works from the seat, which lights the thrusters. */
    @Override
    public boolean canSprint() {
        return true;
    }

    public int seatOf(Entity rider) {
        List<Entity> riders = getPassengers();
        return RustbucketSeats.seat(riders.indexOf(rider), riders.indexOf(wheelHolder()));
    }

    /** Whether the player looking at the screen is aboard. Never true on a server. */
    boolean carriesLocalPlayer() {
        return getPassengers().stream()
            .anyMatch(rider -> rider instanceof Player player && player.isLocalPlayer());
    }

    @Nullable
    private Player wheelHolder() {
        return level().getEntity(this.entityData.get(WHEEL)) instanceof Player player
                && hasPassenger(player) ? player : null;
    }

    /** It stays with whoever has it, and otherwise goes to the first rider who may drive. */
    private void updateWheel() {
        Player holder = wheelHolder();
        if (holder == null || !mayUse(holder)) {
            holder = getPassengers().stream()
                .filter(rider -> rider instanceof Player player && mayUse(player))
                .map(Player.class::cast)
                .findFirst()
                .orElse(null);
        }
        this.entityData.set(WHEEL, holder == null ? -1 : holder.getId());
    }

    public SimpleContainer storage() {
        return this.storage;
    }

    private boolean canReachStorage(Player player) {
        if (isRemoved() || player.level() != level() || !mayUse(player)) {
            return false;
        }
        Vec3 eye = player.getEyePosition();
        return boxes().stream()
            .anyMatch(box -> box.distanceToSqr(eye) <= STORAGE_REACH * STORAGE_REACH);
    }

    public List<AABB> boxes() {
        return RustbucketBoxes.all(position(), getYRot());
    }

    /** The server's entity for the front or rear box, or null before the first tick. */
    @Nullable
    public RustbucketPartEntity part(int box) {
        return box == RustbucketBoxes.MIDDLE ? null : this.parts[slot(box)];
    }

    private static int slot(int box) {
        return box == RustbucketBoxes.FRONT ? 0 : 1;
    }

    @Override
    public void tick() {
        super.tick();
        updateRunDry();
        if (level().isClientSide) {
            tickClient();
            return;
        }
        this.claim = null;
        // an end gateway takes whatever its root vehicle isn't cooling down, parts and riders too
        setPortalCooldown();
        checkRiders();
        if (isRemoved()) {
            return;
        }
        this.weapons.tick();
        if (!RustbucketEdges.areLoaded(level(), boxes())) {
            return;
        }
        burnInLava();
        if (getControllingPassenger() == null) {
            this.judge.claimedSpeed = this.velocity.horizontalDistance();
            if (!isResting()) {
                settle();
            }
            this.judge.ceiling = getY();
        } else {
            this.adrift = false;
            this.afloat = false;
            if (onGround() && hasBlockBelow()) {
                this.lastGround = position();
            }
        }
        runThrusters();
        this.weapons.ram();
        Vec3 before = this.tickedPosition;
        boolean moved =
                before != null && (!position().equals(before) || getYRot() != this.tickedYRot);
        this.tickedPosition = position();
        this.tickedYRot = getYRot();
        if (moved) {
            shoveAside();
            countAsRoadTrip(before);
        }
        if (driver() != null) {
            this.stance.tick(this);
        } else {
            this.stance.reset();
        }
        resyncFormerDriver(moved);
        setDeltaMovement(Vec3.ZERO);
        tickParts();
    }

    /** Turning on the spot isn't driving it anywhere. */
    private void countAsRoadTrip(Vec3 before) {
        if (driver() instanceof ServerPlayer driver
                && position().subtract(before).horizontalDistanceSqr() > STOPPED * STOPPED) {
            OmnitrixTriggers.EVENT.trigger(driver, OmnitrixTriggers.EVENT_ROAD_TRIP);
        }
    }

    private void tickClient() {
        if (isWreck() && this.tickCount % 4 == 0) {
            level().addParticle(ParticleTypes.LARGE_SMOKE, getRandomX(0.5), getY() + getBbHeight(),
                    getRandomZ(0.5), 0.0, 0.05, 0.0);
        }
        if (getControllingPassenger() instanceof Player driver && driver.isLocalPlayer()) {
            drive(Math.signum(driver.zza), Math.signum(driver.xxa), driver.isSprinting());
            // the server's moves are ignored here meanwhile, so they carry on from where it is now
            syncPacketPositionCodec(getX(), getY(), getZ());
        } else {
            this.velocity = Vec3.ZERO;
            follow();
        }
        this.stance.tick(this);
    }

    /**
     * One tick at the wheel: the driver's client calls this, and then sends where it got to. It
     * moves before it turns, so that the server can replay the move with the heading it had.
     *
     * @see RustbucketDrive#step
     */
    public void drive(float throttle, float steer, boolean thrust) {
        takeOver();
        RustbucketLiquid liquid = liquid();
        RustbucketDrive.Step step = RustbucketDrive.step(this.velocity, getYRot(), throttle, steer,
                thrust && thrustersReady(), liquid.wet(getY()));
        double vertical = isNoGravity() ? 0.0 : liquid.vertical(this.velocity.y, getY());
        this.velocity = new Vec3(step.velocity().x, vertical, step.velocity().z);
        move(MoverType.SELF, this.velocity);
        if (mayTurn(step)) {
            turnTo(step.yRot());
        }
    }

    /** A rider who takes the wheel carries on from where it was going, not from where he saw it. */
    private void takeOver() {
        RustbucketFollow.Handover handover = this.follow.handOver(position(), getYRot());
        if (handover != null) {
            setPos(handover.position());
            turnTo(handover.yRot());
            this.velocity = handover.velocity();
        }
    }

    /** No end box may swing into something it isn't in already. */
    private boolean mayTurn(RustbucketDrive.Step step) {
        List<AABB> now = boxes();
        List<AABB> turned = step.boxes(position());
        RustbucketLilies.clear(this, turned);
        for (int box = 0; box < turned.size(); box++) {
            if (RustbucketEdges.leaves(level(), now.get(box), turned.get(box))
                    || !level().noCollision(this, turned.get(box).deflate(FACE))
                            && level().noCollision(this, now.get(box).deflate(FACE))) {
                return false;
            }
        }
        return true;
    }

    private RustbucketLiquid liquid() {
        return RustbucketLiquid.around(level(), boxes(), getY());
    }

    /** A wreck takes no more. Looking is not free, so it only looks when the wait is over. */
    private void burnInLava() {
        if (this.lavaWait > 0 && --this.lavaWait > 0 || isWreck() || isInvulnerable()) {
            return;
        }
        if (RustbucketLiquid.touches(level(), boxes(), FluidTags.LAVA)) {
            setHealth(health() - LAVA_DAMAGE);
            this.lavaWait = LAVA_PAUSE;
        } else {
            this.lavaWait = LAVA_LOOK;
        }
    }

    /** Without the renderer blending the long way round from the last tick. */
    private void turnTo(float yRot) {
        if (Math.abs(yRot - this.yRotO) > 180.0F) {
            this.yRotO += Math.copySign(360.0F, yRot - this.yRotO);
        }
        setYRot(yRot);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps,
            boolean teleport) {
        this.follow.aim(position(), getYRot(), new Vec3(x, y, z), yRot, steps);
    }

    /** One tick of a client that doesn't drive it, towards what {@link #lerpTo} was last told. */
    public void follow() {
        RustbucketFollow.Pose next = this.follow.step(position(), getYRot());
        if (next != null) {
            setPos(next.position());
            turnTo(next.yRot());
        }
    }

    /** Its own velocity moves it, and the server's motion, from blasts and rods, is none of it. */
    @Override
    public void lerpMotion(double x, double y, double z) {}

    private void updateRunDry() {
        if (energy() <= 0.0F) {
            this.ranDry = true;
        } else if (energy() >= RELIGHT_ENERGY) {
            this.ranDry = false;
        }
    }

    /** The server burns the energy, from the keys the driver's client says he holds. */
    private void runThrusters() {
        Player driver = driver();
        boolean thrusting = driver != null && driver.isSprinting() && driver.zza > 0.0F
                && thrustersReady() && !liquid().wet(getY());
        this.entityData.set(THRUSTING, thrusting);
        if (thrusting) {
            setEnergy(energy() - THRUST_COST);
            this.unusedTicks = 0;
        } else if (this.unusedTicks < REFILL_DELAY) {
            this.unusedTicks++;
        } else if (energy() < MAX_ENERGY) {
            setEnergy(energy() + REFILL);
        }
    }

    /**
     * A driver's client keeps no track of the server's moves. Once he lets go, he is told where it
     * is, and told again when it has come to rest.
     */
    private void resyncFormerDriver(boolean moved) {
        ServerPlayer driver = driver() instanceof ServerPlayer player ? player : null;
        if (driver != this.lastDriver) {
            if (this.lastDriver != null) {
                // next tick, after he has heard that he no longer has the wheel
                this.formerDriver = this.lastDriver;
                this.toldFormerDriver = false;
            }
            this.lastDriver = driver;
            return;
        }
        if (this.formerDriver == null || this.toldFormerDriver && moved) {
            return;
        }
        if (this.formerDriver != driver && this.formerDriver.level() == level()) {
            this.formerDriver.connection.send(new ClientboundTeleportEntityPacket(this));
        }
        if (this.toldFormerDriver || !moved) {
            this.formerDriver = null;
        }
        this.toldFormerDriver = true;
    }

    /**
     * Living things it runs into are moved off to the side, unhurt. Blocks stop them, never the
     * vehicle's own boxes, so one against a wall stays inside a box, which it can walk out of.
     */
    private void shoveAside() {
        List<AABB> boxes = boxes();
        AABB around = boxes.get(0).minmax(boxes.get(1)).minmax(boxes.get(2));
        for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, around,
                RustbucketEntity::isShovable)) {
            AABB body = other.getBoundingBox();
            if (!touches(boxes, body)) {
                continue;
            }
            Shove shove = shoveFor(other, position(), getYRot(), boxes);
            if (spares(other, shove)) {
                continue;
            }
            if (other instanceof ServerPlayer player) {
                if (this.weapons.hasThrown(player)) {
                    continue;
                }
                // his own client moves him, so he is only given the speed
                double speed = Math.min(shove.distance(), MOST_PLAYER_SHOVE);
                player.setDeltaMovement(shove.aside().x * speed, player.getDeltaMovement().y,
                        shove.aside().z * speed);
                player.hurtMarked = true;
            } else {
                other.setPos(other.position()
                    .add(collideBoundingBox(other, shove.aside().scale(shove.distance()), body,
                            level(), List.of())));
            }
        }
    }

    /** Which way something in the way goes, and how far it takes to be clear. */
    private record Shove(Vec3 aside, double distance) {
    }

    private static boolean isShovable(LivingEntity living) {
        return living.isPushable() && !living.isPassenger() && !PowerTargets.unshakable(living);
    }

    private static Shove shoveFor(LivingEntity other, Vec3 position, float yRot, List<AABB> boxes) {
        Vec3 ahead = RustbucketBoxes.heading(yRot);
        Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
        Vec3 aside = other.position().subtract(position).dot(right) < 0.0 ? right.scale(-1) : right;
        AABB body = other.getBoundingBox();
        double distance = 0.1;
        while (distance < MOST_SHOVE && touches(boxes, body.move(aside.scale(distance)))) {
            distance += 0.1;
        }
        return new Shove(aside, distance);
    }

    /** With PvP off nobody is shoved over a drop, into lava or into fire. */
    private boolean spares(LivingEntity other, Shove shove) {
        return other instanceof ServerPlayer player && !player.server.isPvpAllowed()
                && !slidesSafely(player, shove);
    }

    /** Whether there is ground, and no lava or fire, everywhere the speed he is given takes him. */
    private boolean slidesSafely(ServerPlayer player, Shove shove) {
        double speed = Math.min(shove.distance(), MOST_PLAYER_SHOVE);
        BlockPos under =
                BlockPos.containing(player.getX(), player.getY() - 0.5000001, player.getZ());
        double drag =
                player.onGround() ? level().getBlockState(under).getBlock().getFriction() * 0.91
                        : 0.91;
        AABB body = player.getBoundingBox();
        Vec3 slide = shove.aside().scale(Math.max(shove.distance(), speed / (1.0 - drag)));
        double reach =
                collideBoundingBox(player, slide, body, level(), List.of()).horizontalDistance();
        for (double at = 0.0;; at = Math.min(at + 0.25, reach)) {
            AABB spot = body.move(shove.aside().scale(at));
            AABB ground = below(spot, RustbucketDrive.STEP_HEIGHT + SLACK);
            AABB swept = spot.minmax(ground);
            if (!level().getBlockCollisions(player, ground).iterator().hasNext()
                    || touches(swept, FluidTags.LAVA)
                    || level().getBlockStates(swept).anyMatch(state -> state.is(BlockTags.FIRE))) {
                return false;
            }
            if (at >= reach) {
                return true;
            }
        }
    }

    /**
     * A player who may not be shoved where the vehicle would take him up is as good as a wall. One
     * it is already in doesn't hold it, or it could never leave him.
     */
    boolean isBlockedByPlayer(Vec3 from, float fromYRot, Vec3 to, float toYRot) {
        List<AABB> before = RustbucketBoxes.all(from, fromYRot);
        List<AABB> after = RustbucketBoxes.all(to, toYRot);
        AABB around = after.get(0).minmax(after.get(1)).minmax(after.get(2));
        return !level()
            .getEntitiesOfClass(ServerPlayer.class, around,
                    player -> isShovable(player) && !touches(before, player.getBoundingBox())
                            && touches(after, player.getBoundingBox())
                            && spares(player, shoveFor(player, to, toYRot, after)))
            .isEmpty();
    }

    private static boolean touches(List<AABB> boxes, AABB body) {
        return boxes.stream().anyMatch(body::intersects);
    }

    private void checkRiders() {
        for (Entity rider : List.copyOf(getPassengers())) {
            if (!rider.isAlive() || rider.level() != level()) {
                // only let go: there is no spot here to put him on
                rider.removeVehicle();
            } else if (!RustbucketSeats.fits(rider.getBbWidth(), rider.getBbHeight())) {
                rider.stopRiding();
                if (rider instanceof Player player) {
                    tell(player, "message.bentenmod.rustbucket_too_big");
                }
            }
        }
        updateWheel();
    }

    /**
     * Standing still on the ground or afloat, which only needs a look now and then in case that was
     * dug or drained away.
     */
    private boolean isResting() {
        return (onGround() || this.afloat) && this.velocity.lengthSqr() == 0.0
                && this.tickCount % GROUND_CHECK_TICKS != 0;
    }

    private void tickPartPositions() {
        for (RustbucketPartEntity part : this.parts) {
            if (part != null) {
                part.follow(this);
            }
        }
    }

    private void tickParts() {
        for (int box : new int[] {RustbucketBoxes.FRONT, RustbucketBoxes.REAR}) {
            RustbucketPartEntity part = this.parts[slot(box)];
            if (part == null || part.isRemoved()) {
                part = new RustbucketPartEntity(EntityTypesInit.RUSTBUCKET_PART.get(), level());
                part.attach(this, box);
                this.parts[slot(box)] = level().addFreshEntity(part) ? part : null;
            } else {
                part.follow(this);
            }
        }
    }

    /** What the server does with nobody at the wheel: fall, and brake to a stop. */
    private void settle() {
        if (this.adrift && hasGroundBelow()) {
            this.adrift = false;
        }
        RustbucketLiquid liquid = liquid();
        if (liquid.submerges(getY())) {
            this.adrift = false;
        }
        double vertical =
                isNoGravity() || this.adrift ? 0.0 : liquid.vertical(this.velocity.y, getY());
        this.velocity = new Vec3(brake(this.velocity.x), vertical, brake(this.velocity.z));
        if (isBlockedByPlayer(position(), getYRot(),
                position().add(this.velocity.x, 0.0, this.velocity.z), getYRot())) {
            this.velocity = new Vec3(0.0, vertical, 0.0);
        }
        Vec3 from = position();
        move(MoverType.SELF, this.velocity);
        countFall(from);
        if (onGround() && hasBlockBelow()) {
            this.lastGround = position();
        }
        this.afloat = this.velocity.horizontalDistanceSqr() == 0.0 && liquid.restsAt(getY());
        if (this.afloat) {
            this.velocity = Vec3.ZERO;
        }
    }

    /**
     * After a move the server made or accepted, from {@code from}. Water and lava on the way break
     * a fall. Ground within a step below is a landing, so that staying just off it gains nothing.
     */
    private void countFall(Vec3 from) {
        this.fall.moved(from.y, getY());
        if (this.fall.fallen() == 0.0) {
            return;
        }
        double below = groundBelow();
        // down to the ground too, as shallow water under it breaks the fall before it is reached
        List<AABB> swept = boxes().stream()
            .map(box -> box.expandTowards(from.subtract(position()))
                .expandTowards(0.0, -Math.max(below, 0.0), 0.0))
            .toList();
        if (RustbucketLiquid.touches(level(), swept, FluidTags.WATER)
                || RustbucketLiquid.touches(level(), swept, FluidTags.LAVA)) {
            this.fall.set(0.0);
        } else if (below >= 0.0) {
            float damage = this.fall.land(below);
            if (damage > 0.0F && !isWreck() && !isInvulnerableTo(damageSources().fall())) {
                setHealth(health() - damage);
            }
        }
    }

    /** How far under a box the ground is, or -1 when there is none within a step. */
    private double groundBelow() {
        double reach = RustbucketDrive.STEP_HEIGHT + SLACK;
        double nearest = reach;
        for (AABB box : boxes()) {
            AABB inner = inner(box);
            Vec3 down = new Vec3(0.0, -reach, 0.0);
            nearest = Math.min(nearest, -clipBox(inner, down).y);
        }
        return nearest < reach ? nearest : -1.0;
    }

    private static double brake(double speed) {
        return Math.abs(speed) < STOPPED ? 0.0 : speed * BRAKE;
    }

    private boolean hasGroundBelow() {
        return isCarried(position(), getYRot(), 0.1);
    }

    /**
     * Whether something within {@code depth} under a box would hold it up there: blocks, another
     * vehicle, a shulker. Never its own parts or riders.
     */
    boolean isCarried(Vec3 position, float yRot, double depth) {
        return RustbucketBoxes.all(position, yRot)
            .stream()
            .anyMatch(box -> !level().noCollision(this, below(box, depth)));
    }

    /**
     * Whether a driver's client may claim to be higher than it was there, having something under it
     * within a step. A box let a little way into a wall must not stand on that wall.
     */
    boolean hasFooting(Vec3 position, float yRot) {
        return RustbucketBoxes.all(position, yRot)
            .stream()
            .anyMatch(box -> !level().noCollision(this,
                    below(inner(box), RustbucketDrive.STEP_HEIGHT + SLACK)));
    }

    /** A box without what it has let into a wall, which would otherwise count as ground. */
    private AABB inner(AABB box) {
        double in = level().noCollision(this, box.deflate(FACE)) ? 2 * FACE : TOUCHING;
        return box.deflate(in, 0.0, in);
    }

    /** Ground to go back to, which only blocks are, as anything else may be gone by then. */
    private boolean hasBlockBelow() {
        return boxes().stream()
            .anyMatch(
                    box -> level().getBlockCollisions(this, below(box, 0.1)).iterator().hasNext());
    }

    private static AABB below(AABB box, double depth) {
        return new AABB(box.minX, box.minY - depth, box.minZ, box.maxX, box.minY, box.maxZ);
    }

    /**
     * Vanilla only collides an entity's own box, so all three are tried before it moves. A
     * {@link MoverType#PLAYER} move is the server replaying the driver's packet.
     */
    @Override
    public void move(MoverType type, Vec3 movement) {
        if (this.noPhysics) {
            super.move(type, movement);
            return;
        }
        Vec3 wanted = movement;
        if (type == MoverType.PLAYER) {
            this.claim = new RustbucketJudge.Claim(position(), getYRot());
            wanted = this.judge.withinTravel(movement);
        }
        Vec3 loaded = withinLoaded(wanted);
        clearLiliesAlong(loaded);
        Vec3 allowed = collide(loaded);
        super.move(type, allowed);
        if (type == MoverType.PLAYER) {
            // what it carries on with, should he let go
            double speed = allowed.horizontalDistance();
            double kept = speed > RustbucketDrive.THRUST ? RustbucketDrive.THRUST / speed : 1.0;
            this.velocity = new Vec3(allowed.x * kept, 0.0, allowed.z * kept);
        } else {
            this.velocity = new Vec3(allowed.x == wanted.x ? this.velocity.x : 0.0,
                    allowed.y == wanted.y ? this.velocity.y : 0.0,
                    allowed.z == wanted.z ? this.velocity.z : 0.0);
            setGrounded(wanted.y < 0.0 && allowed.y != wanted.y);
        }
    }

    /** Down to a step below too when it is falling, or a pad would count as ground to land on. */
    private void clearLiliesAlong(Vec3 movement) {
        double below = movement.y < 0.0 && !onGround() ? -RustbucketDrive.STEP_HEIGHT : 0.0;
        RustbucketLilies.clear(this,
                boxes().stream()
                    .map(box -> box.expandTowards(movement).expandTowards(0.0, below, 0.0))
                    .toList());
    }

    /**
     * It holds still rather than take a box into a chunk that isn't here, and doesn't move at all
     * while a box is in one, as there is nothing to collide with there. It falls as usual
     * otherwise.
     */
    private Vec3 withinLoaded(Vec3 movement) {
        List<AABB> boxes = boxes();
        if (!RustbucketEdges.areLoaded(level(), boxes)) {
            return Vec3.ZERO;
        }
        List<AABB> moved =
                boxes.stream().map(box -> box.move(movement.x, 0.0, movement.z)).toList();
        return RustbucketEdges.areLoaded(level(), moved) ? movement
                : new Vec3(0.0, movement.y, 0.0);
    }

    /**
     * Vanilla's flying check only looks under the middle box, so the vehicle says for itself when
     * it is on the ground, or a driver bridging a gap would be kicked.
     */
    private void setGrounded(boolean grounded) {
        setOnGround(grounded);
        this.verticalCollisionBelow = grounded;
    }

    /** Where the allowances get the time from. */
    public void setClock(LongSupplier clock) {
        this.judge.clock = clock;
    }

    /**
     * After {@link #move}, the server's handling of a move packet puts the vehicle where the client
     * says, and only then turns it. Vanilla lets small overshoots and any height or yaw by, so what
     * the client claims is judged again here.
     */
    @Override
    public void absMoveTo(double x, double y, double z, float yRot, float xRot) {
        RustbucketJudge.Claim claim = this.claim;
        if (claim == null) {
            super.absMoveTo(x, y, z, yRot, xRot);
            return;
        }
        boolean dropped = false;
        if (claim.judged && claim.from.equals(new Vec3(x, y, z))) {
            super.absMoveTo(x, y, z, claim.yRot, xRot);
            this.fall.set(claim.fallen);
            this.entityData.set(HEALTH, claim.health);
            this.entityData.set(WRECK, claim.wreck);
        } else {
            judge(claim, new Vec3(x, y, z), yRot, xRot);
            dropped = claim.from.y - getY() > REAL_DROP;
        }
        setGrounded(hasGroundBelow());
        // or a driver would be kicked for flying while he falls, or afloat with his middle dry
        this.verticalCollisionBelow |= dropped || liquid().submerges(getY());
        tickPartPositions();
    }

    private void judge(RustbucketJudge.Claim claim, Vec3 to, float yRot, float xRot) {
        claim.judged = true;
        claim.fallen = this.fall.fallen();
        claim.health = health();
        claim.wreck = isWreck();
        RustbucketJudge.Verdict verdict = this.judge.judge(claim, to, yRot);
        if (verdict.refused()) {
            super.absMoveTo(claim.from.x, claim.from.y, claim.from.z, claim.yRot, xRot);
            this.velocity = Vec3.ZERO;
        } else {
            super.absMoveTo(to.x, to.y, to.z, verdict.heading(), xRot);
            RustbucketLilies.clear(this, boxes());
            countFall(claim.from);
        }
        if (verdict.correct() && getControllingPassenger() instanceof ServerPlayer driver) {
            driver.connection.send(new ClientboundMoveVehiclePacket(this));
        }
    }

    /** Flat first, and then up and over a ledge if that gets it further. */
    private Vec3 collide(Vec3 movement) {
        double reach = liquid().climb(getY());
        boolean afloat = reach > RustbucketDrive.STEP_HEIGHT;
        Vec3 flat = slide(Vec3.ZERO, movement);
        boolean blocked = flat.x != movement.x || flat.z != movement.z;
        boolean grounded = onGround() || movement.y < 0.0 && flat.y != movement.y;
        // falling just above the ground, it gets up a ledge as it would have from the ground
        if (!blocked || !grounded && !afloat
                && !isCarried(position(), getYRot(), RustbucketDrive.STEP_HEIGHT)) {
            return flat;
        }
        Vec3 up = clip(Vec3.ZERO, new Vec3(0.0, reach, 0.0));
        Vec3 across = slide(up, new Vec3(movement.x, 0.0, movement.z));
        Vec3 over = up.add(across);
        Vec3 down = clip(over, new Vec3(0.0, Math.min(movement.y, 0.0) - up.y, 0.0));
        return across.horizontalDistanceSqr() > flat.horizontalDistanceSqr() ? over.add(down)
                : flat;
    }

    /** One axis at a time, so the three boxes move as one rigid body. */
    private Vec3 slide(Vec3 offset, Vec3 movement) {
        double y = clip(offset, new Vec3(0.0, movement.y, 0.0)).y;
        Vec3 level = offset.add(0.0, y, 0.0);
        double x = clip(level, new Vec3(movement.x, 0.0, 0.0)).x;
        double z = clip(level.add(x, 0.0, 0.0), new Vec3(0.0, 0.0, movement.z)).z;
        return new Vec3(x, y, z);
    }

    private Vec3 clip(Vec3 offset, Vec3 step) {
        Vec3 allowed = step;
        for (AABB box : boxes()) {
            if (allowed.lengthSqr() > 0.0) {
                allowed = clipBox(box.move(offset), allowed);
            }
        }
        return allowed;
    }

    private Vec3 clipBox(AABB box, Vec3 step) {
        return collideBoundingBox(this, step, box, level(),
                level().getEntityCollisions(this, box.expandTowards(step)));
    }

    /** The server counts its own falls, see {@link #countFall}. */
    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        resetFallDistance();
    }

    /** Vanilla would hand a fall on to the riders, whom it never hurts. */
    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** A heavy van drives through cobwebs and the like, which the server would apply twice. */
    @Override
    public void makeStuckInBlock(BlockState state, Vec3 motionMultiplier) {}

    /** No footsteps as it rolls. */
    @Override
    protected Entity.MovementEmission getMovementEmission() {
        return Entity.MovementEmission.EVENTS;
    }

    /** Why he can't get in, as a message key, or null when he can. */
    @Nullable
    private String refusal(Player player) {
        if (isWreck()) {
            return "message.bentenmod.rustbucket_wreck";
        }
        if (!RustbucketSeats.fits(player.getBbWidth(), player.getBbHeight())) {
            return "message.bentenmod.rustbucket_too_big";
        }
        List<Entity> others = getPassengers().stream().filter(rider -> rider != player).toList();
        boolean noSeat = others.size() >= RustbucketSeats.COUNT
                && !(isOwnerOrBypasses(player) && lastGuest(player) != null);
        boolean onlyDriversSeat = !mayUse(player) && others.stream()
            .filter(rider -> rider instanceof Player other && !mayUse(other))
            .count() >= MOST_PASSENGERS;
        return noSeat || onlyDriversSeat ? "message.bentenmod.rustbucket_full" : null;
    }

    /** The latest aboard, other than the newcomer, who is neither the owner nor an operator. */
    @Nullable
    private Player lastGuest(Entity newcomer) {
        List<Entity> riders = getPassengers();
        for (int i = riders.size() - 1; i >= 0; i--) {
            if (riders.get(i) != newcomer && riders.get(i) instanceof Player rider
                    && !isOwnerOrBypasses(rider)) {
                return rider;
            }
        }
        return null;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Player player && refusal(player) == null;
    }

    /** {@code /ride} forces its way past {@link #canAddPassenger}, so the server asks again. */
    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (level().isClientSide) {
            return;
        }
        if (!canAddPassenger(passenger)) {
            passenger.removeVehicle();
            return;
        }
        // only an owner or operator gets this far with every seat taken
        Player guest = getPassengers().size() > RustbucketSeats.COUNT ? lastGuest(passenger) : null;
        if (guest != null) {
            guest.stopRiding();
        }
        this.cabin.riderFire.put(passenger.getUUID(), passenger.getRemainingFireTicks());
        if (passenger instanceof ServerPlayer player) {
            OmnitrixPowerService.cancelOngoing(player);
        }
        updateWheel();
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!level().isClientSide) {
            this.cabin.riderFire.remove(passenger.getUUID());
            updateWheel();
        }
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction callback) {
        if (!hasPassenger(passenger)) {
            return;
        }
        // on a client he goes with the body, or he would sit through its floor or roof
        Vec3 seat = level().isClientSide
                ? RustbucketStance.seat(position(), getYRot(), seatOf(passenger),
                        passenger.getEyeHeight(), this.stance.pose(1.0F))
                : RustbucketSeats.position(position(), getYRot(), seatOf(passenger),
                        passenger.getEyeHeight());
        callback.accept(passenger, seat.x, seat.y, seat.z);
        if (!isWreck()) {
            this.cabin.keepOutOfCabin(passenger);
        }
        if (!level().isClientSide) {
            this.cabin.riderFire.put(passenger.getUUID(), passenger.getRemainingFireTicks());
        }
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return RustbucketExits.find(this, passenger);
    }

    boolean touches(AABB area, TagKey<Fluid> fluid) {
        return RustbucketLiquid.touches(level(), List.of(area), fluid);
    }

    /**
     * A blow aimed at a rider from outside lands on the vehicle instead, under its own rules. A
     * wreck shields nobody, but whatever wrecks it in this tick still lands on it alone.
     *
     * @return true when the rider is not to be hurt by it
     */
    public static boolean shields(LivingEntity victim, DamageSource source, float amount) {
        return RustbucketCabin.shields(victim, source, amount);
    }

    boolean isThisTicksBlow(DamageSource source) {
        return (source == this.lastSource || isSameProjectile(source))
                && level().getGameTime() == this.lastHurtTick;
    }

    /** What a projectile deals may come as a new source for each thing that it reaches. */
    private boolean isSameProjectile(DamageSource source) {
        Entity direct = source.getDirectEntity();
        return direct instanceof Projectile && this.lastSource != null
                && direct == this.lastSource.getDirectEntity();
    }

    /** Out of the seat before the player is saved, so that he is saved beside the vehicle. */
    public static void leaveBeforeSaving(ServerPlayer player) {
        if (player.getVehicle() instanceof RustbucketEntity) {
            player.stopRiding();
        }
    }

    /** A stopping server saves every player before it logs any out, so all riders get out. */
    public static void leaveAllBeforeSaving(List<ServerPlayer> players) {
        players.forEach(RustbucketEntity::leaveBeforeSaving);
    }

    /** A lone rider's vehicle would otherwise be saved, and removed, along with him. */
    @Override
    public boolean hasExactlyOnePlayerPassenger() {
        return false;
    }

    @Override
    public boolean canCollideWith(Entity other) {
        return super.canCollideWith(other)
                && !(other instanceof RustbucketPartEntity part && part.vehicle() == this);
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isRemoved();
    }

    /** From a seat the crosshair starts inside the boxes, so a rider's passes through them. */
    @Override
    public boolean isPickable() {
        return !isRemoved() && !carriesLocalPlayer();
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    /**
     * Packing is handled before any damage is worked out, or an owner with Weakness, whose bare
     * hand does none, could never pack it.
     */
    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        // nobody strikes it from his own seat
        if (attacker.getVehicle() == this) {
            return true;
        }
        if (!(attacker instanceof Player player) || !isPackingHit(player)) {
            return false;
        }
        if (!level().isClientSide) {
            pack(player);
        }
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isRemoved() || isInvulnerableTo(source)) {
            return false;
        }
        if (level().isClientSide) {
            return true;
        }
        if (source.getEntity() instanceof Player attacker && !isOwnerOrBypasses(attacker)
                && !level().getServer().isPvpAllowed()) {
            return false;
        }
        if (!(amount > 0.0F)) {
            return false;
        }
        // one explosion that reaches several boxes, or one arrow through them, counts once, at its
        // hardest. An arrow makes a new source for each box, and may take two ticks
        long now = level().getGameTime();
        boolean sameProjectile = isSameProjectile(source);
        float dealt = 0.0F;
        if (sameProjectile || source == this.lastSource && now == this.lastHurtTick) {
            if (amount <= this.lastAmount) {
                // a piercing arrow that is refused would bounce off the next box
                return sameProjectile;
            }
            dealt = this.lastAmount;
        }
        this.lastSource = source;
        this.lastHurtTick = now;
        this.lastAmount = amount;
        setHealth(health() - (amount - dealt));
        return true;
    }

    /** The owner, sneaking, with an empty hand. */
    private boolean isPackingHit(Player attacker) {
        return !isRemoved() && attacker.isSecondaryUseActive()
                && attacker.getMainHandItem().isEmpty() && isOwnerOrBypasses(attacker)
                && !isInvulnerableTo(damageSources().playerAttack(attacker));
    }

    private void pack(Player player) {
        if (isVehicle()) {
            tell(player, "message.bentenmod.rustbucket_riders");
            return;
        }
        if (!this.storage.isEmpty()) {
            tell(player, "message.bentenmod.rustbucket_storage_full");
            return;
        }
        ItemStack stack = new ItemStack(ItemInit.RUSTBUCKET.get());
        saveState(stack.getOrCreateTagElement(ITEM_STATE));
        if (hasCustomName()) {
            stack.setHoverName(getCustomName());
        }
        discard();
        if (!player.getInventory().add(stack)) {
            player.spawnAtLocation(stack);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (isRemoved() || player.getVehicle() == this) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        boolean client = level().isClientSide;
        if (player.isSecondaryUseActive()) {
            if (!client) {
                openCustomInventoryScreen(player);
            }
        } else if (held.is(ItemInit.PLUMBER_BADGE.get())) {
            if (!client) {
                toggleSharing(player);
            }
        } else if (held.is(Items.IRON_INGOT) && health() < MAX_HEALTH) {
            if (!client) {
                repair(player, held);
            }
        } else if (held.is(ItemInit.MISSILE_POD.get())) {
            if (!client) {
                fitPod(player, held);
            }
        } else if (hand == InteractionHand.MAIN_HAND && boardsWith(player)) {
            if (!client) {
                board(player);
            }
        } else {
            return InteractionResult.PASS;
        }
        return InteractionResult.sidedSuccess(client);
    }

    @Override
    public void openCustomInventoryScreen(Player player) {
        if (!mayUse(player)) {
            tell(player, "message.bentenmod.rustbucket_locked");
            return;
        }
        player.openMenu(new SimpleMenuProvider(
                (id, inventory, opener) -> ChestMenu.sixRows(id, inventory, this.storage),
                getDisplayName()));
    }

    /** Neither hand holds something that does something else to it. */
    private boolean boardsWith(Player player) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        return !main.is(ItemInit.PLUMBER_BADGE.get()) && !main.is(Items.IRON_INGOT)
                && !main.is(Items.NAME_TAG) && !off.is(ItemInit.PLUMBER_BADGE.get())
                && !(off.is(Items.IRON_INGOT) && health() < MAX_HEALTH)
                && !(off.is(ItemInit.MISSILE_POD.get()) && !hasMissilePod()
                        && isOwnerOrBypasses(player));
    }

    private void board(Player player) {
        String refusal = refusal(player);
        if (refusal == null) {
            player.startRiding(this);
        } else {
            tell(player, refusal);
        }
    }

    private void toggleSharing(Player player) {
        if (!isOwnerOrBypasses(player)) {
            tell(player, "message.bentenmod.rustbucket_not_owner");
            return;
        }
        this.entityData.set(SHARED, !isShared());
        tell(player, isShared() ? "message.bentenmod.rustbucket_shared"
                : "message.bentenmod.rustbucket_private");
        for (Entity rider : List.copyOf(getPassengers())) {
            if (rider instanceof Player other && !mayUse(other)) {
                other.stopRiding();
            }
        }
    }

    private void repair(Player player, ItemStack ingot) {
        setHealth(health() + REPAIR_PER_INGOT);
        if (!player.getAbilities().instabuild) {
            ingot.shrink(1);
        }
        playSound(SoundEvents.IRON_GOLEM_REPAIR, 1.0F, 1.0F);
        player.displayClientMessage(Component.translatable("message.bentenmod.rustbucket_health",
                Mth.ceil(health()), (int) MAX_HEALTH), true);
    }

    private void fitPod(Player player, ItemStack pod) {
        if (!isOwnerOrBypasses(player)) {
            tell(player, "message.bentenmod.rustbucket_pod_not_owner");
        } else if (hasMissilePod()) {
            tell(player, "message.bentenmod.rustbucket_has_pod");
        } else {
            setMissilePod(true);
            if (!player.getAbilities().instabuild) {
                pod.shrink(1);
            }
            playSound(SoundEvents.IRON_GOLEM_REPAIR, 1.0F, 0.8F);
        }
    }

    static void tell(Player player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    /** Where it goes back to if it falls out of the world. */
    public void rememberGround(Vec3 position) {
        this.lastGround = position;
    }

    @Override
    protected void onBelowWorld() {
        // a driver's client gets here first, and has to send that on for the server to act
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        Vec3 back = this.lastGround != null ? this.lastGround
                : Vec3.atBottomCenterOf(level().getSharedSpawnPos());
        server.getChunkSource()
            .addRegionTicket(RETURN_TICKET, new ChunkPos(BlockPos.containing(back)), RETURN_RADIUS,
                    getId());
        setPos(back);
        this.velocity = Vec3.ZERO;
        resetFallDistance();
        this.fall.set(0.0);
        setHealth(0.0F);
        this.adrift = true;
        // or they stay where it was, their tickets with them, and it is never ticked again
        for (Entity rider : getPassengers()) {
            positionRider(rider);
            if (rider instanceof ServerPlayer player) {
                server.getChunkSource().move(player);
            }
        }
    }

    /** Also runs for {@code /kill}. A chunk unloading does not come through here. */
    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && reason.shouldDestroy()) {
            Containers.dropContents(level(), this, this.storage);
        }
        for (RustbucketPartEntity part : this.parts) {
            if (part != null) {
                part.discard();
            }
        }
        super.remove(reason);
    }

    @Override
    public void push(double x, double y, double z) {}

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    /** What stays with the vehicle when it is packed into an item. */
    private void saveState(CompoundTag tag) {
        tag.putFloat("Health", health());
        tag.putBoolean("Wreck", isWreck());
        tag.putFloat("Energy", energy());
        tag.putBoolean("MissilePod", hasMissilePod());
        // or packing and parking it would have the pod ready again
        tag.putInt("MissileWait", this.weapons.missileWait());
    }

    /** Anything missing or unreadable is as on a new vehicle. */
    public void readState(CompoundTag tag) {
        this.entityData.set(WRECK, tag.getBoolean("Wreck"));
        setHealth(number(tag, "Health", MAX_HEALTH));
        setEnergy(number(tag, "Energy", MAX_ENERGY));
        setMissilePod(tag.getBoolean("MissilePod"));
        this.weapons.setMissileWait(tag.getInt("MissileWait"));
    }

    private static float number(CompoundTag tag, String key, float fallback) {
        float value = tag.contains(key, Tag.TAG_ANY_NUMERIC) ? tag.getFloat(key) : fallback;
        return Float.isFinite(value) ? value : fallback;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        saveState(tag);
        if (owner() != null) {
            tag.putUUID("Owner", owner());
        }
        tag.putBoolean("Shared", isShared());
        NonNullList<ItemStack> items = NonNullList.withSize(STORAGE_SIZE, ItemStack.EMPTY);
        for (int slot = 0; slot < STORAGE_SIZE; slot++) {
            items.set(slot, this.storage.getItem(slot));
        }
        ContainerHelper.saveAllItems(tag, items);
        if (this.lastGround != null) {
            ListTag ground = new ListTag();
            ground.add(DoubleTag.valueOf(this.lastGround.x));
            ground.add(DoubleTag.valueOf(this.lastGround.y));
            ground.add(DoubleTag.valueOf(this.lastGround.z));
            tag.put("LastGround", ground);
        }
        tag.putBoolean("Adrift", this.adrift);
        tag.putDouble("Fallen", this.fall.fallen());
        tag.putInt("LavaWait", this.lavaWait);
        // restoreFrom drops "Dimension", so another key
        tag.putString("GroundDimension", level().dimension().location().toString());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        readState(tag);
        setOwner(tag.hasUUID("Owner") ? tag.getUUID("Owner") : null);
        this.entityData.set(SHARED, tag.getBoolean("Shared"));
        NonNullList<ItemStack> items = NonNullList.withSize(STORAGE_SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
        for (int slot = 0; slot < STORAGE_SIZE; slot++) {
            this.storage.setItem(slot, items.get(slot));
        }
        // a spot in the dimension it was left in means nothing in another
        boolean sameDimension =
                tag.getString("GroundDimension").equals(level().dimension().location().toString());
        ListTag ground = tag.getList("LastGround", Tag.TAG_DOUBLE);
        Vec3 spot = new Vec3(ground.getDouble(0), ground.getDouble(1), ground.getDouble(2));
        this.lastGround =
                sameDimension && ground.size() == 3 && Double.isFinite(spot.lengthSqr()) ? spot
                        : null;
        this.adrift = sameDimension && tag.getBoolean("Adrift");
        this.fall.set(tag.getDouble("Fallen"));
        this.lavaWait = Mth.clamp(tag.getInt("LavaWait"), 0, LAVA_PAUSE);
    }
}
