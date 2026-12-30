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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Searches for living things that also find a {@link PartedMob} through its parts, so that a limb
 * is a target wherever its owner stands. Each living thing is found once. For anything without
 * parts they behave as the vanilla searches do.
 */
public final class PartSearch {
    /** A living thing and the box of it that was found: its own, or a part's. */
    public record Reached(LivingEntity target, AABB box) {
        /** Where it stands as far as this box goes: the mob's own position, or under a part. */
        public Vec3 position() {
            if (this.box.equals(this.target.getBoundingBox())) {
                return this.target.position();
            }
            Vec3 centre = this.box.getCenter();
            return new Vec3(centre.x, this.box.minY, centre.z);
        }

        public Vec3 centre() {
            return this.box.getCenter();
        }
    }

    /** What a ray met: the living thing, the box of it, and where on that box. */
    public record Struck(LivingEntity target, AABB box, Vec3 point) {
    }

    private PartSearch() {}

    public static List<Reached> living(Level level, AABB area, Predicate<LivingEntity> wanted) {
        return living(level, area, wanted, reached -> true);
    }

    /**
     * Those that {@code getEntitiesOfClass} would find, in its order, then any found only through a
     * part.
     *
     * @param fits asked of each box inside the area until one passes, for a range, cone or line of
     *        sight check
     */
    public static List<Reached> living(Level level, AABB area, Predicate<LivingEntity> wanted,
            Predicate<Reached> fits) {
        Map<LivingEntity, Reached> found = new LinkedHashMap<>();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, wanted)) {
            Reached reached = new Reached(target, target.getBoundingBox());
            if (fits.test(reached)) {
                found.put(target, reached);
            }
        }
        for (HitboxPartEntity part : level.getEntitiesOfClass(HitboxPartEntity.class, area)) {
            LivingEntity owner = part.owner();
            if (owner != null && !found.containsKey(owner) && wanted.test(owner)) {
                Reached reached = new Reached(owner, part.getBoundingBox());
                if (fits.test(reached)) {
                    found.put(owner, reached);
                }
            }
        }
        return List.copyOf(found.values());
    }

    /** The first living thing on the way from {@code from} to {@code to}, parts included. */
    @Nullable
    public static Struck ray(Entity shooter, Vec3 from, Vec3 to, Predicate<LivingEntity> wanted) {
        AABB bounds = shooter.getBoundingBox().expandTowards(to.subtract(from)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(shooter.level(), shooter, from, to,
                bounds, entity -> {
                    LivingEntity living = HitboxPartEntity.livingBehind(entity);
                    return living != null && living.isAlive() && entity.isPickable()
                            && wanted.test(living);
                });
        if (hit == null) {
            return null;
        }
        // vanilla reports the entity's feet as the place it was hit
        AABB box = hit.getEntity().getBoundingBox();
        return new Struck(HitboxPartEntity.livingBehind(hit.getEntity()), box,
                box.inflate(0.3).clip(from, to).orElse(box.getCenter()));
    }
}
