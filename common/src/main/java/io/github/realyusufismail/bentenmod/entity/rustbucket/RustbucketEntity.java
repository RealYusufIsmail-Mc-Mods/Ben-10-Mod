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
import java.util.List;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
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
        if (isRemoved() || !chunksLoaded()) {
            return;
        }
        if (getControllingPassenger() == null && !isResting()) {
            settle();
        }
        setDeltaMovement(Vec3.ZERO);
        tickParts();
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

    @Override
    public boolean canCollideWith(Entity other) {
        return super.canCollideWith(other)
                && !(other instanceof RustbucketPartEntity part && part.vehicle() == this);
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isRemoved();
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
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
        if (isRemoved()) {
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

    private void toggleSharing(Player player) {
        if (!isOwnerOrBypasses(player)) {
            tell(player, "message.bentenmod.rustbucket_not_owner");
            return;
        }
        this.entityData.set(SHARED, !isShared());
        tell(player, isShared() ? "message.bentenmod.rustbucket_shared"
                : "message.bentenmod.rustbucket_private");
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
