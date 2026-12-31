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

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixFlash;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** The flash over the whole screen: green for a transformation, red when the watch times out. */
public final class OmnitrixFlashOverlay {
    private static final ResourceLocation BURST =
            BenTenMod.getModIdAndName("textures/misc/omnitrix_flash.png");
    private static final int BURST_SIZE = 256;

    private OmnitrixFlashOverlay() {}

    public static void render(GuiGraphics graphics, float partialTick) {
        float alpha = OmnitrixFlash.alpha(partialTick);
        if (alpha <= 0) {
            return;
        }
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        if (OmnitrixFlash.isTimeoutFlash()) {
            graphics.fill(0, 0, width, height, (int) (alpha * 92) << 24 | 0xC10C12);
            return;
        }
        // the middle of the picture in the window's shape, so the burst stays round
        int longest = Math.max(width, height);
        int shownWidth = BURST_SIZE * width / longest;
        int shownHeight = BURST_SIZE * height / longest;
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1, 1, 1, alpha);
        graphics.blit(BURST, 0, 0, width, height, (BURST_SIZE - shownWidth) / 2.0F,
                (BURST_SIZE - shownHeight) / 2.0F, shownWidth, shownHeight, BURST_SIZE, BURST_SIZE);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
    }
}
