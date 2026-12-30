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

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * A status effect a power gives for a while. Taking it back removes only what was given: an earlier
 * effect of the same kind, and another player's use of the same power, stay as they were.
 */
final class LentEffect {
    private static final List<LentEffect> OUT = new ArrayList<>();

    private final LivingEntity target;
    private final MobEffect effect;
    private final int amplifier;
    private final int duration;
    /** The layers of this effect the target had before any power gave it, strongest first. */
    private final List<CompoundTag> before;
    private final int since;

    private LentEffect(LivingEntity target, MobEffectInstance given) {
        this.target = target;
        this.effect = given.getEffect();
        this.amplifier = given.getAmplifier();
        this.duration = given.getDuration();
        LentEffect open = open(target, effect);
        this.before = open != null ? open.before : layers(target.getEffect(effect));
        this.since = open != null ? open.since : target.tickCount;
    }

    static LentEffect give(LivingEntity target, MobEffectInstance given, Entity source) {
        LentEffect loan = new LentEffect(target, given);
        target.addEffect(given, source);
        OUT.add(loan);
        return loan;
    }

    void takeBack() {
        // while another use still has it on him, it stays
        if (!OUT.remove(this) || open(target, effect) != null) {
            return;
        }
        List<CompoundTag> now = layers(target.getEffect(effect));
        List<CompoundTag> others = now.stream().filter(layer -> !ours(layer)).toList();
        // nothing there, for one drunk away with milk, or nothing of ours to undo
        if (now.isEmpty() || others.size() == now.size() && before.isEmpty()) {
            return;
        }
        target.removeEffect(effect);
        others.forEach(this::add);
        // last, so that its own looks win over those a power's effect laid on it
        int elapsed = target.tickCount - since;
        for (CompoundTag layer : before) {
            int left = layer.getInt("Duration");
            if (left != MobEffectInstance.INFINITE_DURATION) {
                left -= elapsed;
                if (left <= 0) {
                    continue;
                }
            }
            CompoundTag earlier = layer.copy();
            earlier.putInt("Duration", left);
            add(earlier);
        }
    }

    private boolean ours(CompoundTag layer) {
        int left = layer.getInt("Duration");
        return layer.getBoolean("Ambient") && layer.getByte("Amplifier") == amplifier
                && left != MobEffectInstance.INFINITE_DURATION && left <= duration;
    }

    private void add(CompoundTag layer) {
        MobEffectInstance instance = MobEffectInstance.load(layer);
        if (instance != null) {
            target.addEffect(instance);
        }
    }

    @Nullable
    private static LentEffect open(LivingEntity target, MobEffect effect) {
        for (LentEffect loan : OUT) {
            if (loan.target == target && loan.effect == effect) {
                return loan;
            }
        }
        return null;
    }

    /** An effect and the weaker, longer ones hidden under it, each on its own. */
    private static List<CompoundTag> layers(MobEffectInstance instance) {
        List<CompoundTag> layers = new ArrayList<>();
        CompoundTag tag = instance == null ? null : instance.save(new CompoundTag());
        while (tag != null) {
            CompoundTag hidden =
                    tag.contains("HiddenEffect") ? tag.getCompound("HiddenEffect") : null;
            tag.remove("HiddenEffect");
            layers.add(tag);
            tag = hidden;
        }
        return layers;
    }
}
