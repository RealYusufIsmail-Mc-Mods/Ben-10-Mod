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

import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.core.init.ItemInit;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixPowerService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Grandpa Max's RV. A plain entity, not a living one, so that powers which search for living things
 * leave it alone. Its own box is the middle one of {@link RustbucketBoxes}; a
 * {@link RustbucketPartEntity} stands in for each of the other two.
 */
public class RustbucketEntity extends Entity implements HasCustomInventoryScreen {
    public static final float MAX_HEALTH = 200.0F;
    /** A wreck works again from here. */
    public static final float WORKING_HEALTH = 50.0F;
    public static final float REPAIR_PER_INGOT = 20.0F;
    public static final float MAX_ENERGY = 100.0F;
    public static final int STORAGE_SIZE = 54;
    /** Under this key on the item of a packed Rustbucket. */
    public static final String ITEM_STATE = "Rustbucket";

    private static final double STORAGE_REACH = 8.0;
    private static final double GRAVITY = 0.04;
    private static final double DRAG = 0.98;
    private static final double BRAKE = 0.6;
    private static final double STOPPED = 0.01;
    private static final int GROUND_CHECK_TICKS = 10;
    /** The most seats taken by riders who may not drive, so that someone who may has one. */
    private static final int MOST_PASSENGERS = RustbucketSeats.COUNT - 1;
    private static final double MAX_EXIT_DROP = 3.0;
    /** As long as a player is safe from a second blow no stronger than the last. */
    private static final int BLOW_PAUSE = 10;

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

    @Nullable
    private DamageSource lastSource;
    private long lastHurtTick;
    private float lastAmount;

    /** By attacker, what last landed here in place of on a rider. */
    private final Map<UUID, Blow> riderBlows = new HashMap<>();
    /** By rider, his fire ticks after his own last tick. */
    private final Map<UUID, Integer> riderFire = new HashMap<>();

    private record Blow(DamageSource source, long tick, float amount) {
    }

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

    /** Who is at the wheel. Nobody drives a wreck. */
    @Nullable
    public Player driver() {
        return isWreck() ? null : wheelHolder();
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
        if (level().isClientSide) {
            if (isWreck() && this.tickCount % 4 == 0) {
                level().addParticle(ParticleTypes.LARGE_SMOKE, getRandomX(0.5),
                        getY() + getBbHeight(), getRandomZ(0.5), 0.0, 0.05, 0.0);
            }
            return;
        }
        checkRiders();
        if (isRemoved() || !chunksLoaded()) {
            return;
        }
        if (getControllingPassenger() == null && !isResting()) {
            settle();
        }
        setDeltaMovement(Vec3.ZERO);
        tickParts();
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
     * Standing still on the ground, which only needs a look now and then in case it was dug away.
     */
    private boolean isResting() {
        return onGround() && this.velocity.lengthSqr() == 0.0
                && this.tickCount % GROUND_CHECK_TICKS != 0;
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

    /** By column: {@code hasChunksAt} also says no above and below the build height. */
    private boolean chunksLoaded() {
        return boxes().stream()
            .allMatch(box -> isColumnLoaded(box.minX, box.minZ)
                    && isColumnLoaded(box.minX, box.maxZ) && isColumnLoaded(box.maxX, box.minZ)
                    && isColumnLoaded(box.maxX, box.maxZ));
    }

    private boolean isColumnLoaded(double x, double z) {
        return level().hasChunk(SectionPos.blockToSectionCoord(x),
                SectionPos.blockToSectionCoord(z));
    }

    /** What the server does with nobody at the wheel: fall, and brake to a stop. */
    private void settle() {
        if (this.adrift && hasGroundBelow()) {
            this.adrift = false;
        }
        double fall = isNoGravity() || this.adrift ? 0.0 : (this.velocity.y - GRAVITY) * DRAG;
        this.velocity = new Vec3(brake(this.velocity.x), fall, brake(this.velocity.z));
        move(MoverType.SELF, this.velocity);
        if (onGround() && hasGroundBelow()) {
            this.lastGround = position();
            resetFallDistance();
        }
    }

    private static double brake(double speed) {
        return Math.abs(speed) < STOPPED ? 0.0 : speed * BRAKE;
    }

    private boolean hasGroundBelow() {
        return boxes().stream()
            .anyMatch(
                    box -> level()
                        .getBlockCollisions(this,
                                new AABB(box.minX, box.minY - 0.1, box.minZ, box.maxX, box.minY,
                                        box.maxZ))
                        .iterator()
                        .hasNext());
    }

    /** Vanilla only collides an entity's own box, so all three are tried before it moves. */
    @Override
    public void move(MoverType type, Vec3 movement) {
        if (this.noPhysics) {
            super.move(type, movement);
            return;
        }
        Vec3 allowed = collide(movement);
        super.move(type, allowed);
        this.velocity = new Vec3(allowed.x == movement.x ? this.velocity.x : 0.0,
                allowed.y == movement.y ? this.velocity.y : 0.0,
                allowed.z == movement.z ? this.velocity.z : 0.0);
        setOnGround(movement.y < 0.0 && allowed.y != movement.y);
    }

    /** One axis at a time, so the three boxes move as one rigid body. */
    private Vec3 collide(Vec3 movement) {
        double y = clip(Vec3.ZERO, new Vec3(0.0, movement.y, 0.0)).y;
        double x = clip(new Vec3(0.0, y, 0.0), new Vec3(movement.x, 0.0, 0.0)).x;
        double z = clip(new Vec3(x, y, 0.0), new Vec3(0.0, 0.0, movement.z)).z;
        return new Vec3(x, y, z);
    }

    private Vec3 clip(Vec3 offset, Vec3 step) {
        Vec3 allowed = step;
        for (AABB box : boxes()) {
            AABB moved = box.move(offset);
            if (allowed.lengthSqr() > 0.0) {
                allowed = collideBoundingBox(this, allowed, moved, level(),
                        level().getEntityCollisions(this, moved.expandTowards(allowed)));
            }
        }
        return allowed;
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
        this.riderFire.put(passenger.getUUID(), passenger.getRemainingFireTicks());
        if (passenger instanceof ServerPlayer player) {
            OmnitrixPowerService.cancelOngoing(player);
        }
        updateWheel();
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!level().isClientSide) {
            this.riderFire.remove(passenger.getUUID());
            updateWheel();
        }
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction callback) {
        if (!hasPassenger(passenger)) {
            return;
        }
        Vec3 seat = RustbucketSeats.position(position(), getYRot(), seatOf(passenger),
                passenger.getEyeHeight());
        callback.accept(passenger, seat.x, seat.y, seat.z);
        if (!level().isClientSide) {
            this.riderFire.put(passenger.getUUID(), passenger.getRemainingFireTicks());
        }
    }

    /**
     * The first side with something safe to stand on, then the roof. Failing both, the vehicle's
     * own floor: its boxes don't hold whoever starts inside them, so he can walk out. A spot beside
     * it over a drop is for when blocks fill that floor too.
     */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        int seat = RustbucketSeats.seatAt(position(), getYRot(), passenger.position());
        Vec3 drop = null;
        for (Vec3 exit : RustbucketSeats.exits(position(), getYRot(), seat, passenger.getBbWidth(),
                passenger.getBbHeight())) {
            Vec3 footing = footing(passenger, exit);
            if (footing != null) {
                return footing;
            }
            if (drop == null && isClear(passenger, exit)) {
                drop = exit;
            }
        }
        Vec3 roof = RustbucketSeats.roof(position(), getYRot(), seat);
        if (isClear(passenger, roof)) {
            return roof;
        }
        List<Vec3> inside = RustbucketSeats.inside(position(), getYRot(), seat);
        for (Vec3 spot : inside) {
            if (isFreeOfBlocks(passenger, spot)) {
                return spot;
            }
        }
        return drop != null ? drop : inside.get(0);
    }

    /**
     * Where he would stand after getting out there, up a block or down a few, or null when that is
     * into a block, into lava or over too long a drop.
     */
    @Nullable
    private Vec3 footing(LivingEntity passenger, Vec3 exit) {
        for (int up = 0; up <= 1; up++) {
            Vec3 from = exit.add(0, up, 0);
            if (!isClear(passenger, from)) {
                continue;
            }
            double fall = -(up + MAX_EXIT_DROP);
            AABB box = boxAt(passenger, from);
            Vec3 moved =
                    collideBoundingBox(passenger, new Vec3(0, fall, 0), box, level(), List.of());
            AABB swept = box.expandTowards(moved);
            if (holds(swept, FluidTags.LAVA)) {
                return null;
            }
            if (moved.y > fall) {
                return from.add(moved);
            }
            return holds(swept, FluidTags.WATER) ? from : null;
        }
        return null;
    }

    private boolean isClear(LivingEntity passenger, Vec3 feet) {
        AABB box = boxAt(passenger, feet);
        return level().noCollision(passenger, box) && !holds(box, FluidTags.LAVA);
    }

    private boolean isFreeOfBlocks(LivingEntity passenger, Vec3 feet) {
        AABB box = boxAt(passenger, feet);
        return !level().getBlockCollisions(passenger, box).iterator().hasNext()
                && !holds(box, FluidTags.LAVA);
    }

    private boolean holds(AABB area, TagKey<Fluid> fluid) {
        return level().getBlockStates(area).anyMatch(state -> state.getFluidState().is(fluid));
    }

    private static AABB boxAt(LivingEntity passenger, Vec3 feet) {
        return passenger.getBoundingBox().move(feet.subtract(passenger.position()));
    }

    /**
     * A blow aimed at a rider from outside lands on the vehicle instead, under its own rules. A
     * wreck shields nobody, but whatever wrecks it in this tick still lands on it alone.
     *
     * @return true when the rider is not to be hurt by it
     */
    public static boolean shields(LivingEntity victim, DamageSource source, float amount) {
        if (victim.level().isClientSide || !(victim instanceof Player rider) || !rider.isAlive()
                || !(rider.getVehicle() instanceof RustbucketEntity vehicle)
                || vehicle.isWreck() && !vehicle.isThisTicksBlow(source)
                || rider.getAbilities().invulnerable || rider.isInvulnerableTo(source)
                || !vehicle.isFromOutside(rider, source)) {
            return false;
        }
        vehicle.takeForRider(source, amount);
        vehicle.putOutNewFire(rider);
        return true;
    }

    private boolean isThisTicksBlow(DamageSource source) {
        return source == this.lastSource && level().getGameTime() == this.lastHurtTick;
    }

    /**
     * What touches a rider every tick, as a slime does, counts on the invulnerability a hit gives
     * him, which a shielded rider never gets. A shot already counts once.
     */
    private void takeForRider(DamageSource source, float amount) {
        Entity attacker = source.getDirectEntity();
        if (attacker == null || attacker instanceof Projectile) {
            hurt(source, amount);
            return;
        }
        long now = level().getGameTime();
        this.riderBlows.values().removeIf(blow -> now - blow.tick() >= BLOW_PAUSE);
        Blow last = this.riderBlows.get(attacker.getUUID());
        // one blast that reaches several riders is left to hurt, which counts it once
        if (last == null || last.source() == source && last.tick() == now) {
            if (hurt(source, amount)) {
                this.riderBlows.put(attacker.getUUID(), new Blow(source, now, amount));
            }
        } else if (amount > last.amount() && hurt(source, amount - last.amount())) {
            this.riderBlows.put(attacker.getUUID(), new Blow(last.source(), last.tick(), amount));
        }
    }

    /** Lightning and Fire Aspect light their target before the hit that is then turned away. */
    private void putOutNewFire(Player rider) {
        int now = rider.getRemainingFireTicks();
        rider.setRemainingFireTicks(
                Math.min(now, this.riderFire.getOrDefault(rider.getUUID(), now)));
    }

    /** Blows, shots and blasts. Not what is already inside him, nor what another rider does. */
    private boolean isFromOutside(Player rider, DamageSource source) {
        Entity cause = source.getEntity();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || cause != null && cause != rider && cause.getVehicle() == this) {
            return false;
        }
        Entity direct = source.getDirectEntity();
        return source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_PROJECTILE)
                || source.is(DamageTypeTags.IS_LIGHTNING) || direct != null && direct != rider;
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
        Entity direct = source.getDirectEntity();
        boolean sameProjectile = direct instanceof Projectile && this.lastSource != null
                && direct == this.lastSource.getDirectEntity();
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
                && !(off.is(Items.IRON_INGOT) && health() < MAX_HEALTH);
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

    private static void tell(Player player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    /** Where it goes back to if it falls out of the world. */
    public void rememberGround(Vec3 position) {
        this.lastGround = position;
    }

    @Override
    protected void onBelowWorld() {
        Vec3 back = this.lastGround != null ? this.lastGround
                : Vec3.atBottomCenterOf(level().getSharedSpawnPos());
        setPos(back);
        this.velocity = Vec3.ZERO;
        resetFallDistance();
        setHealth(0.0F);
        this.adrift = true;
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
    }

    /** Anything missing or unreadable is as on a new vehicle. */
    public void readState(CompoundTag tag) {
        this.entityData.set(WRECK, tag.getBoolean("Wreck"));
        setHealth(number(tag, "Health", MAX_HEALTH));
        setEnergy(number(tag, "Energy", MAX_ENERGY));
        setMissilePod(tag.getBoolean("MissilePod"));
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
    }
}
