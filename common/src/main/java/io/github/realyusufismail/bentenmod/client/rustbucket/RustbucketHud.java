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
package io.github.realyusufismail.bentenmod.client.rustbucket;

import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketEntity;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketReadout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The driver's gauges: health, energy, speed and, with a pod, the missile. In the colours of the
 * alien panel.
 */
public final class RustbucketHud {
    private static final int BACK = 0xB0101810;
    private static final int TRACK = 0xFF203020;
    private static final int GREEN = 0xFF55FF55;
    private static final int ORANGE = 0xFFFFAA00;
    private static final int RED = 0xFFFF5555;
    private static final int BEAM = 0xFF3BE6FF;
    private static final int TEXT = 0xFFE0E0E0;
    private static final int DIM = 0xFF9AA09A;
    private static final int LABEL_X = 4;
    private static final int VALUE_X = 24;
    private static final int BAR_WIDTH = 32;

    private RustbucketHud() {}

    public static void render(GuiGraphics graphics, Minecraft client) {
        if (client.player == null || client.options.hideGui || client.options.renderDebug
                || !(client.player.getVehicle() instanceof RustbucketEntity vehicle)
                || !RustbucketEntity.isAtWheel(client.player)) {
            return;
        }
        RustbucketReadout readout = RustbucketReadout.of(vehicle);
        RustbucketReadout.Place place = readout.place(client.getWindow().getGuiScaledWidth(),
                client.getWindow().getGuiScaledHeight());
        graphics.fill(place.x(), place.y(), place.x() + place.width(), place.y() + place.height(),
                BACK);
        graphics.fill(place.x(), place.y(), place.x() + 2, place.y() + place.height(), GREEN);

        Font font = client.font;
        int label = place.x() + LABEL_X;
        int value = place.x() + VALUE_X;
        int y = place.y() + 2;
        graphics.drawString(font, word("health"), label, y, DIM, false);
        if (readout.wreck()) {
            graphics.drawString(font, word("wreck"), value, y, RED, false);
        } else {
            bar(graphics, value, y, readout.health(),
                    readout.health() > 0.5F ? GREEN : readout.health() > 0.25F ? ORANGE : RED);
        }
        y += RustbucketReadout.ROW;
        graphics.drawString(font, word("energy"), label, y, DIM, false);
        bar(graphics, value, y, readout.energy(), readout.runDry() ? ORANGE : BEAM);
        y += RustbucketReadout.ROW;
        graphics.drawString(font, word("speed"), label, y, DIM, false);
        graphics.drawString(font, word("blocks_a_second", readout.speed()), value, y, TEXT, false);
        if (readout.missile() == RustbucketReadout.Missile.NOT_FITTED) {
            return;
        }
        y += RustbucketReadout.ROW;
        graphics.drawString(font, word("missile"), label, y, DIM, false);
        Component state = switch (readout.missile()) {
            case WAITING -> word("seconds", readout.missileSeconds());
            case NO_ENERGY -> word("low");
            default -> word("ready");
        };
        graphics.drawString(font, state, value, y,
                readout.missile() == RustbucketReadout.Missile.READY ? GREEN : ORANGE, false);
    }

    private static void bar(GuiGraphics graphics, int x, int y, float share, int colour) {
        graphics.fill(x, y + 1, x + BAR_WIDTH, y + 6, TRACK);
        graphics.fill(x, y + 1, x + (int) Math.ceil(BAR_WIDTH * share), y + 6, colour);
    }

    private static Component word(String key, Object... args) {
        return Component.translatable("hud.bentenmod.rustbucket." + key, args);
    }
}
