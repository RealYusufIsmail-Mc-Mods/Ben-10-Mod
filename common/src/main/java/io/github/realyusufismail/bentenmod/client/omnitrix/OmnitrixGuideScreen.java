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

import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.omnitrix.GuidePages;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public final class OmnitrixGuideScreen extends Screen {
    private static final ResourceLocation PAGE =
            new ResourceLocation(BenTenMod.MOD_ID, "textures/gui/omnitrix_guide.png");
    private static final int PAGE_SIZE = 192;
    private static final int BUTTON_WIDTH = 23;
    private static final int BUTTON_HEIGHT = 13;
    private static final List<String> CHAPTERS = List.of("getting_started", "finding_the_omnitrix",
            "equipping_the_dial", "aliens_and_dna", "more_aliens", "giants_and_monsters",
            "timeout_and_recharge", "ores_and_armour", "omnitrix_cow", "forever_knights",
            "techadon", "animos_mutants", "sixsix", "bosses", "null_void", "missions",
            "master_control", "rift", "diagon", "diagon_minions", "rustbucket",
            "rustbucket_driving", "rustbucket_sharing", "rustbucket_repairs");

    private final List<Page> pages = new ArrayList<>();
    private int page;

    public OmnitrixGuideScreen() {
        super(Component.translatable("screen.bentenmod.guide"));
    }

    @Override
    protected void init() {
        pages.clear();
        for (String chapter : CHAPTERS) {
            List<FormattedCharSequence> lines = font
                .split(Component.translatable("guide.bentenmod.chapter." + chapter + ".body"), 154);
            GuidePages.split(lines).forEach(part -> pages.add(new Page(chapter, part)));
        }
        page = Math.min(page, pages.size() - 1);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xB0000000);
        int x = (width - PAGE_SIZE) / 2;
        int y = (height - PAGE_SIZE) / 2;
        graphics.blit(PAGE, x, y, 0, 0, PAGE_SIZE, PAGE_SIZE, 256, 256);

        Page shown = pages.get(page);
        drawCentred(graphics,
                Component.translatable("guide.bentenmod.chapter." + shown.chapter() + ".title"),
                y + 17, 0x26322B);
        int lineY = y + 39;
        for (FormattedCharSequence line : shown.lines()) {
            graphics.drawString(font, line, x + 19, lineY, 0x393D36, false);
            lineY += 10;
        }
        drawCentred(graphics,
                Component.translatable("guide.bentenmod.page", page + 1, pages.size()),
                y + PAGE_SIZE - 31 + (BUTTON_HEIGHT - font.lineHeight) / 2 + 1, 0x4A5549);

        int buttonY = y + PAGE_SIZE - 31;
        int previousX = x + 13;
        int nextX = x + PAGE_SIZE - 13 - BUTTON_WIDTH;
        boolean previousHovered = contains(mouseX, mouseY, previousX, buttonY);
        boolean nextHovered = contains(mouseX, mouseY, nextX, buttonY);
        graphics.blit(PAGE, previousX, buttonY, previousHovered ? 23 : 0, 205, BUTTON_WIDTH,
                BUTTON_HEIGHT, 256, 256);
        graphics.blit(PAGE, nextX, buttonY, nextHovered ? 23 : 0, 192, BUTTON_WIDTH, BUTTON_HEIGHT,
                256, 256);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_A) {
            page = Math.max(0, page - 1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT || keyCode == GLFW.GLFW_KEY_D) {
            page = Math.min(pages.size() - 1, page + 1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        int x = (width - PAGE_SIZE) / 2;
        int y = (height - PAGE_SIZE) / 2 + PAGE_SIZE - 31;
        if (contains(mouseX, mouseY, x + 13, y)) {
            page = Math.max(0, page - 1);
            return true;
        }
        if (contains(mouseX, mouseY, x + PAGE_SIZE - 13 - BUTTON_WIDTH, y)) {
            page = Math.min(pages.size() - 1, page + 1);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static boolean contains(double mouseX, double mouseY, int x, int y) {
        return mouseX >= x && mouseX < x + BUTTON_WIDTH && mouseY >= y
                && mouseY < y + BUTTON_HEIGHT;
    }

    /** Without a shadow, which smudges dark text on the light page. */
    private void drawCentred(GuiGraphics graphics, Component text, int y, int color) {
        graphics.drawString(font, text, (width - font.width(text)) / 2, y, color, false);
    }

    private record Page(String chapter, List<FormattedCharSequence> lines) {
    }
}
