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
package io.github.realyusufismail.bentenmod.entity.part;

import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import java.util.function.BiPredicate;
import javax.annotation.Nullable;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** The parts of one {@link PartedMob}. */
public final class MobParts {
    private final LivingEntity mob;
    private final PartedMob layout;
    private HitboxPartEntity[] parts = new HitboxPartEntity[0];

    private int swungPart = -1;
    private Player swinger;

    private DamageSource lastSource;
    private long lastTick;
    private float lastAmount;

    public <T extends LivingEntity & PartedMob> MobParts(T mob) {
        this.mob = mob;
        this.layout = mob;
    }

    /** Call every tick: on the server this creates, moves and removes the part entities. */
    public void tick() {
        if (this.mob.level().isClientSide) {
            return;
        }
        if (!this.mob.isAlive()) {
            discard();
            return;
        }
        if (this.parts.length != this.layout.partCount()) {
            discard();
            this.parts = new HitboxPartEntity[this.layout.partCount()];
        }
        for (int i = 0; i < this.parts.length; i++) {
            PartBox box = this.layout.partBox(i);
            HitboxPartEntity part = this.parts[i];
            if (part == null || part.isRemoved()) {
                part = new HitboxPartEntity(EntityTypesInit.HITBOX_PART.get(), this.mob.level());
                part.attach(this.mob, i);
                part.follow(box);
                this.parts[i] = this.mob.level().addFreshEntity(part) ? part : null;
            } else {
                part.follow(box);
            }
        }
    }

    public void discard() {
        for (HitboxPartEntity part : this.parts) {
            if (part != null) {
                part.discard();
            }
        }
        this.parts = new HitboxPartEntity[0];
    }

    /** The server's part entity, or null before the first tick and on clients. */
    @Nullable
    public HitboxPartEntity get(int index) {
        return index >= 0 && index < this.parts.length ? this.parts[index] : null;
    }

    /**
     * The mob's {@code hurt} goes through here: {@code return parts.hurt(source, amount,
     * super::hurt)}. It sends a melee swing on a part to {@link PartedMob#hurtPart}, and lets a
     * source that reaches several boxes, such as an explosion, count only once.
     */
    public boolean hurt(DamageSource source, float amount,
            BiPredicate<DamageSource, Float> hurtMob) {
        if (this.swungPart >= 0 && source.getDirectEntity() == this.swinger) {
            int part = this.swungPart;
            this.swungPart = -1;
            return this.layout.hurtPart(part, source, amount);
        }
        long now = this.mob.level().getGameTime();
        float dealt = 0.0F;
        if (source == this.lastSource && now == this.lastTick) {
            if (amount <= this.lastAmount) {
                return false;
            }
            // vanilla takes off what was already dealt, unless the source skips its hurt cooldown
            if (source.is(DamageTypeTags.BYPASSES_COOLDOWN)) {
                dealt = this.lastAmount;
            }
        }
        if (!hurtMob.test(source, amount - dealt)) {
            return false;
        }
        this.lastSource = source;
        this.lastTick = now;
        this.lastAmount = amount;
        return true;
    }

    /**
     * A player's swing at a part, run as a swing at the mob itself, so that attack strength, crits,
     * enchantments, item wear and statistics all work as on any living target.
     */
    void swing(Player player, int index) {
        this.swungPart = index;
        this.swinger = player;
        try {
            player.attack(this.mob);
        } finally {
            this.swungPart = -1;
            this.swinger = null;
        }
    }
}
