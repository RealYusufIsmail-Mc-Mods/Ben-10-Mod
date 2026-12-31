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

import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Rustbucket's shape: three square boxes along its heading, the middle one at its position.
 * Boxes are numbered {@link #REAR}, {@link #MIDDLE} and {@link #FRONT}.
 */
public final class RustbucketBoxes {
    public static final float WIDTH = 2.8F;
    public static final float HEIGHT = 3.1F;
    /** From the centre of one box to the next. */
    public static final double SPACING = 2.4;

    public static final int REAR = -1;
    public static final int MIDDLE = 0;
    public static final int FRONT = 1;

    private RustbucketBoxes() {}

    /**
     * Snapped to the steps of 1/256 turn that entity packets carry, so that server and client put
     * the boxes in the same place.
     */
    public static Vec3 heading(float yRot) {
        float sent = Mth.floor(yRot * 256.0F / 360.0F) * 360.0F / 256.0F;
        return Vec3.directionFromRotation(0.0F, sent);
    }

    /** The bottom centre of one box. */
    public static Vec3 centre(Vec3 position, float yRot, int box) {
        return position.add(heading(yRot).scale(box * SPACING));
    }

    public static AABB box(Vec3 position, float yRot, int box) {
        Vec3 bottom = centre(position, yRot, box);
        return AABB.ofSize(bottom.add(0, HEIGHT / 2, 0), WIDTH, HEIGHT, WIDTH);
    }

    public static List<AABB> all(Vec3 position, float yRot) {
        return List.of(box(position, yRot, MIDDLE), box(position, yRot, FRONT),
                box(position, yRot, REAR));
    }
}
