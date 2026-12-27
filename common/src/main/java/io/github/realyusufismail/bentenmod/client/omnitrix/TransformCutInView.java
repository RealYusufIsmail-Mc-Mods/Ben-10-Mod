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
package io.github.realyusufismail.bentenmod.client.omnitrix;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.realyusufismail.bentenmod.client.OmnitrixWristLayer;
import io.github.realyusufismail.bentenmod.omnitrix.ClientOmnitrixState;
import io.github.realyusufismail.bentenmod.omnitrix.TransformCutIn;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelPart;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Plays the local player's {@link TransformCutIn}: input, sounds and both views of the arms. */
public final class TransformCutInView {
    private static final TransformCutIn CUT_IN = new TransformCutIn();
    /** How far the raised dial stands out from the watch, in model pixels. */
    private static final float DIAL_LIFT = 2.2F;
    /** Where the wrist and the middle of the dial sit on the arm, in pixels from the shoulder. */
    private static final float WRIST_Y = 8.3F;
    private static final float DIAL_FACE = 1.6F;

    private static boolean skipWasDown;

    private TransformCutInView() {}

    /** Picked on the dial: from human form play the cut-in first, between aliens switch at once. */
    public static void select(Runnable request) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || isTransformed(player)) {
            request.run();
        } else if (CUT_IN.begin(request)) {
            skipWasDown = true; // only a fresh press skips
        }
    }

    public static void tick(Minecraft client) {
        if (!CUT_IN.isActive()) {
            return;
        }
        LocalPlayer player = client.player;
        if (player == null || !player.isAlive()) {
            CUT_IN.stop();
            return;
        }
        boolean skipDown = client.options.keyShift.isDown() || client.options.keyAttack.isDown();
        int before = CUT_IN.age();
        CUT_IN.tick(!(client.screen instanceof OmnitrixDialScreen),
                client.screen == null && skipDown && !skipWasDown);
        skipWasDown = skipDown;
        if (CUT_IN.age() != before && CUT_IN.age() == TransformCutIn.DIAL_UP_TICK) {
            play(player, SoundEvents.PISTON_EXTEND, 0.35F, 1.9F);
        } else if (CUT_IN.age() != before && CUT_IN.age() == TransformCutIn.SLAM_TICK) {
            play(player, SoundEvents.PISTON_CONTRACT, 0.6F, 1.5F);
            play(player, SoundEvents.PLAYER_ATTACK_STRONG, 0.6F, 1.2F);
        }
    }

    public static void stop() {
        CUT_IN.stop();
    }

    /** How far the dial of this player's watch stands out, in model pixels. */
    public static float dialLift(LivingEntity player, float partialTick) {
        return isPlayingFor(player) ? DIAL_LIFT * CUT_IN.dial(partialTick) : 0;
    }

    public static boolean isPlayingFor(LivingEntity entity) {
        return CUT_IN.isActive() && entity == Minecraft.getInstance().player
                && !isTransformed(entity);
    }

    private static boolean isTransformed(LivingEntity player) {
        var state = ClientOmnitrixState.get(player.getUUID());
        return state != null && state.currentAlien() != null;
    }

    private static void play(LocalPlayer player, SoundEvent sound, float volume, float pitch) {
        player.level()
            .playLocalSound(player.getX(), player.getY(), player.getZ(), sound,
                    player.getSoundSource(), volume, pitch, false);
    }

    /**
     * Draws both arms in place of whatever the player holds.
     *
     * @return false if the hands should be drawn as usual
     */
    public static boolean renderFirstPerson(AbstractClientPlayer player, PoseStack poseStack,
            MultiBufferSource buffer, int packedLight, float partialTick) {
        if (!isPlayingFor(player) || player.isInvisible() || player.isScoping()) {
            return false;
        }
        if (!(Minecraft.getInstance()
            .getEntityRenderDispatcher()
            .getRenderer(player) instanceof PlayerRenderer renderer)) {
            return false;
        }
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        boolean slim = "slim".equals(player.getModelName());
        float outerFace = slim ? 2 : 3;
        float raise = CUT_IN.raise(partialTick);
        float jolt = CUT_IN.jolt(partialTick);
        float lift = DIAL_LIFT * CUT_IN.dial(partialTick);

        // camera space, in blocks: x right, y up, -z away from the eye
        Vector3f wrist = new Vector3f(-0.02F - 0.25F * (1 - raise),
                -0.15F - 0.55F * (1 - raise) - 0.05F * jolt,
                -0.66F + 0.05F * (1 - raise) - 0.02F * jolt);
        Quaternionf watchTurn = aim(0.66F, 0.42F, -0.22F, -0.12F, 0.8F, 0.62F);
        poseStack.pushPose();
        place(poseStack, wrist, watchTurn, outerFace - 0.4F, WRIST_Y);
        drawArm(poseStack, buffer, packedLight, player, model.leftArm, model.leftSleeve,
                PlayerModelPart.LEFT_SLEEVE);
        OmnitrixWristLayer.renderWatch(poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY,
                slim, 1.0F, lift);
        poseStack.popPose();

        float windUp = CUT_IN.windUp(partialTick);
        if (windUp > 0) {
            float slam = CUT_IN.slam(partialTick);
            Vector3f dial = watchTurn
                .transform(new Vector3f((0.4F + DIAL_FACE + lift * (1 - slam)) / 16, 0, 0))
                .add(wrist);
            Vector3f palm = new Vector3f(0.8F, -0.45F - 0.55F * (1 - raise), -0.45F)
                .lerp(new Vector3f(dial).add(0.17F, 0.30F, 0.02F), windUp)
                .lerp(dial, slam * raise);
            poseStack.pushPose();
            place(poseStack, palm,
                    aim(-0.62F, 0.1F - 0.65F * windUp + 0.1F * slam, -0.5F, 0.2F, 0.9F, 0.2F), -1,
                    9.4F);
            drawArm(poseStack, buffer, packedLight, player, model.rightArm, model.rightSleeve,
                    PlayerModelPart.RIGHT_SLEEVE);
            poseStack.popPose();
        }
        return true;
    }

    /** Puts the point (x, y) pixels from the shoulder at a place, with the arm turned about it. */
    private static void place(PoseStack poseStack, Vector3f at, Quaternionf turn, float x,
            float y) {
        poseStack.translate(at.x(), at.y(), at.z());
        poseStack.mulPose(turn);
        poseStack.translate(-x / 16, -y / 16, 0);
    }

    private static void drawArm(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
            AbstractClientPlayer player, ModelPart arm, ModelPart sleeve, PlayerModelPart layer) {
        arm.setPos(0, 0, 0);
        arm.setRotation(0, 0, 0);
        arm.visible = true;
        sleeve.copyFrom(arm);
        sleeve.visible = player.isModelPartShown(layer);
        var skin = player.getSkinTextureLocation();
        arm.render(poseStack, buffer.getBuffer(RenderType.entitySolid(skin)), packedLight,
                OverlayTexture.NO_OVERLAY);
        sleeve.render(poseStack, buffer.getBuffer(RenderType.entityTranslucent(skin)), packedLight,
                OverlayTexture.NO_OVERLAY);
        arm.resetPose();
        sleeve.resetPose();
    }

    /** Third person: turns one arm of the finished model pose towards the cut-in's. */
    public static void poseArm(HumanoidModel<?> model, LivingEntity entity, HumanoidArm side) {
        if (!isPlayingFor(entity)) {
            return;
        }
        float partialTick = Minecraft.getInstance().getFrameTime();
        float raise = CUT_IN.raise(partialTick);
        // model space, in pixels: x to the player's left, y down, -z forward
        Quaternionf watchTurn =
                aim(-0.55F, 0.1F + 0.12F * CUT_IN.jolt(partialTick), -0.8F, 0, -1, -0.3F);
        if (side == HumanoidArm.LEFT) {
            turnTowards(model.leftArm, watchTurn, raise);
            return;
        }
        float slam = CUT_IN.slam(partialTick);
        Vector3f dial = watchTurn
            .transform(
                    new Vector3f(3 + DIAL_FACE + DIAL_LIFT * CUT_IN.dial(partialTick), WRIST_Y, 0))
            .add(model.leftArm.x, model.leftArm.y, model.leftArm.z);
        Vector3f reach = new Vector3f(dial).add(1, -9, 3)
            .lerp(dial, slam)
            .sub(model.rightArm.x, model.rightArm.y, model.rightArm.z);
        turnTowards(model.rightArm, aim(reach.x(), reach.y(), reach.z(), 0, -1, -0.5F),
                CUT_IN.windUp(partialTick) * raise);
    }

    private static void turnTowards(ModelPart arm, Quaternionf target, float amount) {
        Vector3f angles = new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot)
            .slerp(target, amount)
            .getEulerAnglesZYX(new Vector3f());
        arm.setRotation(angles.x(), angles.y(), angles.z());
    }

    /**
     * The rotation that points an arm's hand (its +y) one way and its outer side (+x), where the
     * watch face is, as near as it goes to another.
     */
    private static Quaternionf aim(float handX, float handY, float handZ, float faceX, float faceY,
            float faceZ) {
        Vector3f hand = new Vector3f(handX, handY, handZ).normalize();
        Vector3f face = new Vector3f(faceX, faceY, faceZ);
        face.sub(new Vector3f(hand).mul(hand.dot(face))).normalize();
        return new Matrix3f(face, hand, new Vector3f(face).cross(hand))
            .getNormalizedRotation(new Quaternionf());
    }
}
