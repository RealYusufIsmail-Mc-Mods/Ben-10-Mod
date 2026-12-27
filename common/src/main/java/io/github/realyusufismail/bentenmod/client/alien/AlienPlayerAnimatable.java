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
package io.github.realyusufismail.bentenmod.client.alien;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import io.github.realyusufismail.bentenmod.omnitrix.PlayerAnimationStateCache;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Per-player animation state used by GeckoLib while the player's vanilla renderer is replaced. */
public final class AlienPlayerAnimatable implements GeoAnimatable {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final PlayerAnimationStateCache playerStates = new PlayerAnimationStateCache();
    private AbstractClientPlayer player;

    public void bind(AbstractClientPlayer player, ResourceLocation alienId, long expiresAt) {
        this.player = player;
        playerStates.bind(player.getUUID(), alienId, expiresAt, player.level().getGameTime());
    }

    public ResourceLocation alienId() {
        PlayerAnimationStateCache.State state = currentState();
        return state == null ? null : state.alienId();
    }

    public void forgetPlayer(java.util.UUID playerId) {
        playerStates.forget(playerId);
    }

    public void clearPlayerStates() {
        playerStates.clear();
    }

    private PlayerAnimationStateCache.State currentState() {
        return player == null ? null : playerStates.get(player.getUUID());
    }

    AbstractClientPlayer player() {
        return player;
    }

    boolean isTransforming() {
        PlayerAnimationStateCache.State state = currentState();
        return state != null && state.isTransforming(player.level().getGameTime());
    }

    /** Whether Cannonbolt is a ball right now, with no head to turn. */
    boolean isRolling() {
        var controller = cache.getManagerForId(player.getId())
            .getAnimationControllers()
            .get("alien_movement");
        var playing = controller == null ? null : controller.getCurrentAnimation();
        return playing != null && playing.animation().name().endsWith(".roll");
    }

    /** The overlay controller of the player being drawn. */
    AlienActionController action() {
        return cache.<AlienPlayerAnimatable>getManagerForId(player.getId())
            .getAnimationControllers()
            .get("alien_action") instanceof AlienActionController action ? action : null;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AlienMovementController movement = new AlienMovementController(this);
        controllers.add(movement);
        // Four Arms' guard sits below the punches, so a punch only takes the arms it uses and the
        // crossed lower arms stay up.
        controllers.add(new AnimationController<>(this, "alien_guard", 3, state -> {
            ResourceLocation alien = alienId();
            if (alien == null || !"fourarms".equals(alien.getPath()) || isTransforming()
                    || !player.isShiftKeyDown()) {
                return PlayState.STOP;
            }
            return state.setAndContinue(RawAnimation.begin().thenLoop("animation.fourarms.guard"));
        }));
        controllers.add(new AlienActionController(this, movement));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    /** With the partial tick: GeckoLib only adds it for entities, and without it poses stutter. */
    @Override
    public double getTick(Object instance) {
        return player == null ? 0
                : player.level().getGameTime() + (double) Minecraft.getInstance().getFrameTime();
    }
}
