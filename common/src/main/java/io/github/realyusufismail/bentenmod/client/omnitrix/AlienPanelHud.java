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

import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketEntity;
import io.github.realyusufismail.bentenmod.omnitrix.AlienHud;
import io.github.realyusufismail.bentenmod.omnitrix.ClientOmnitrixState;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixHud;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixSnapshot;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * The top-right panel: how to open the dial, or once transformed what the alien can do. It reads
 * only the {@link OmnitrixSnapshot} (including its {@link AlienHud}), never {@code Aliens.DATA}, so
 * it works on a dedicated server. Client-only: reference it from {@code OmnitrixHud} and the loader
 * client entry points.
 */
public final class AlienPanelHud {
    /** How long the panel stays expanded after transforming. */
    private static final int AUTO_EXPAND_TICKS = 100;
    private static final int GREEN = 0xFF55FF55;
    private static final int ORANGE = 0xFFFFAA00;
    private static final int TEXT = 0xFFE0E0E0;
    private static final int DIM = 0xFF9AA09A;
    private static final int MAX_PASSIVES = 4;
    private static final int MAX_WIDTH = 170;
    private static final int BELOW_BOSS_BAR = 20;
    private static final int MARGIN = 4;
    private static final int PADDING = 4;
    private static final int LINE = 10;

    /** Display state. AUTO is the default: expanded for a few seconds, then collapsed. */
    public enum Mode {
        AUTO,
        EXPANDED,
        COLLAPSED,
        HIDDEN
    }

    private static KeyMapping openKey;
    /** Age of the player entity at the last frame; it drops when a respawn makes a new one. */
    private static int lastPlayerTicks = Integer.MAX_VALUE;
    private static KeyMapping powerKey;
    private static KeyMapping secondaryKey;
    private static Mode mode = Mode.AUTO;
    private static ResourceLocation lastAlien;
    private static long expandedUntil;

    private AlienPanelHud() {}

    /** Gives the panel the loaders' key mappings so it can show the live (rebindable) key names. */
    public static void install(KeyMapping open, KeyMapping power, KeyMapping secondary) {
        openKey = open;
        powerKey = power;
        secondaryKey = secondary;
    }

    /** Called by the toggle key: expanded, then collapsed, then hidden, then expanded again. */
    public static void cycle(Minecraft client) {
        if (client.level == null) {
            return;
        }
        mode = switch (effectiveMode(client.level.getGameTime())) {
            case EXPANDED -> Mode.COLLAPSED;
            case COLLAPSED -> Mode.HIDDEN;
            default -> Mode.EXPANDED;
        };
    }

    public static void reset() {
        mode = Mode.AUTO;
        lastAlien = null;
        expandedUntil = 0;
        lastPlayerTicks = Integer.MAX_VALUE;
    }

    /** What is actually drawn now: AUTO resolves to expanded or collapsed. */
    static Mode effectiveMode(long gameTime) {
        if (mode == Mode.AUTO) {
            return gameTime < expandedUntil ? Mode.EXPANDED : Mode.COLLAPSED;
        }
        return mode;
    }

    public static void render(GuiGraphics graphics, Minecraft client) {
        if (client.player == null || client.level == null || client.screen != null
                || client.options.hideGui || client.options.renderDebug) {
            return;
        }
        OmnitrixSnapshot state = ClientOmnitrixState.get(client.player.getUUID());
        if (state == null || !state.equipped()) {
            return;
        }
        long gameTime = client.level.getGameTime();
        // a new player entity (joined or respawned) shows the hint in full again
        boolean arrived = client.player.tickCount < lastPlayerTicks;
        lastPlayerTicks = client.player.tickCount;
        if (arrived || !Objects.equals(state.currentAlien(), lastAlien)) {
            lastAlien = state.currentAlien();
            expandedUntil = gameTime + AUTO_EXPAND_TICKS;
        }
        Mode shown = effectiveMode(gameTime);
        if (shown == Mode.HIDDEN) {
            return;
        }
        Font font = client.font;
        int screenWidth = client.getWindow().getGuiScaledWidth();
        List<Row> rows;
        if (state.currentAlien() == null) {
            rows = humanRows(client, state, gameTime, shown == Mode.EXPANDED);
        } else {
            // at a Rustbucket's wheel the power keys fire its weapons
            boolean powerKeys = !RustbucketEntity.isAtWheel(client.player);
            rows = shown == Mode.EXPANDED ? expandedRows(state, gameTime, powerKeys)
                    : collapsedRows(state, gameTime, powerKeys);
        }
        int contentWidth = 0;
        for (Row row : rows) {
            contentWidth = Math.max(contentWidth, row.width(font));
        }
        int width = Math.min(MAX_WIDTH, contentWidth + PADDING * 2 + 2); // 2: the green edge
        int height = rows.size() * LINE + PADDING * 2 - 2;
        int left = screenWidth - MARGIN - width;
        int top = topBelowEffects(client);
        // The boss bar is 182 wide, centred. A panel too wide for the room beside it goes below.
        if (left < screenWidth / 2 + 92) {
            top = Math.max(top, BELOW_BOSS_BAR);
        }
        graphics.fill(left, top, left + width, top + height, 0xB0101810);
        graphics.fill(left, top, left + 2, top + height, GREEN);
        int y = top + PADDING;
        for (Row row : rows) {
            row.draw(graphics, font, left + PADDING + 2, left + width - PADDING, y);
            y += LINE;
        }
    }

    /** Vanilla draws effect icons top right: beneficial in the first row, harmful in the second. */
    private static int topBelowEffects(Minecraft client) {
        boolean beneficial = false;
        boolean harmful = false;
        for (MobEffectInstance effect : client.player.getActiveEffects()) {
            if (effect.showIcon()) {
                if (effect.getEffect().isBeneficial()) {
                    beneficial = true;
                } else {
                    harmful = true;
                }
            }
        }
        return harmful ? 54 : beneficial ? 28 : MARGIN;
    }

    /** Not transformed: how to open the dial, and whether the watch is ready. */
    private static List<Row> humanRows(Minecraft client, OmnitrixSnapshot state, long gameTime,
            boolean expanded) {
        long recharge = state.rechargeUntil() - gameTime;
        Component status = recharge > 0 ? Component.literal(OmnitrixHud.formatTicks(recharge))
                : Component.translatable("hud.bentenmod.ready");
        int color = recharge > 0 ? ORANGE : GREEN;
        Component watch = Component.translatable("item.bentenmod.omnitrix_watch");
        if (!expanded) {
            return List.of(new Row(
                    Component.translatable("hud.bentenmod.power_line", keyName(openKey), watch),
                    TEXT, status, color));
        }
        return List.of(new Row(watch, GREEN, status, color),
                Row.text(Component.translatable("hud.bentenmod.power_line", keyName(openKey),
                        Component.translatable("hud.bentenmod.open_dial")), TEXT),
                Row.text(Component.translatable("hud.bentenmod.open_dial_use",
                        keyName(client.options.keyUse)), DIM),
                Row.text(Component.translatable("hud.bentenmod.open_dial_empty_hand"), DIM));
    }

    private static List<Row> collapsedRows(OmnitrixSnapshot state, long gameTime,
            boolean powerKeys) {
        List<Row> rows = new ArrayList<>();
        Component name = alienName(state.currentAlien());
        AlienHud hud = state.hud();
        if (!powerKeys || hud.power() == null) {
            rows.add(Row.text(name.copy(), GREEN));
            return rows;
        }
        Status status = status(state.powerCooldownUntil() - gameTime);
        rows.add(new Row(name.copy(), GREEN,
                Component.translatable("hud.bentenmod.power_short", keyName(powerKey), status.text),
                status.color));
        return rows;
    }

    private static List<Row> expandedRows(OmnitrixSnapshot state, long gameTime,
            boolean powerKeys) {
        List<Row> rows = new ArrayList<>();
        AlienHud hud = state.hud();
        rows.add(Row.text(alienName(state.currentAlien()).copy(), GREEN));
        int passives = 0;
        for (AlienHud.Line line : hud.abilities()) {
            if (passives++ == MAX_PASSIVES) {
                break;
            }
            rows.add(Row.text(passiveLine(line), TEXT));
        }
        if (powerKeys && hud.power() != null) {
            rows.add(
                    powerRow(powerKey, hud.power(), status(state.powerCooldownUntil() - gameTime)));
        }
        if (powerKeys && hud.secondaryPower() != null) {
            long running = state.secondPowerUntil() - gameTime;
            rows.add(powerRow(secondaryKey, hud.secondaryPower(), running > 0 ? active(running)
                    : status(state.secondaryCooldownUntil() - gameTime)));
        }
        for (String hint : hud.hints()) {
            rows.add(Row.text(Component.translatable(hint), DIM));
        }
        return rows;
    }

    private static Row powerRow(KeyMapping key, ResourceLocation power, Status status) {
        Component label = Component.translatable("hud.bentenmod.power_line", keyName(key),
                Component.translatable("power." + power.getNamespace() + "." + power.getPath()));
        return new Row(label, TEXT, status.text, status.color);
    }

    private static Status status(long remainingTicks) {
        if (remainingTicks <= 0) {
            return new Status(Component.translatable("hud.bentenmod.ready"), GREEN);
        }
        String seconds = String.format(Locale.ROOT, "%.1f", remainingTicks / 20.0);
        return new Status(Component.translatable("hud.bentenmod.cooldown", seconds), ORANGE);
    }

    /** A second power still going, with how long it has left. */
    private static Status active(long remainingTicks) {
        String seconds = String.format(Locale.ROOT, "%.1f", remainingTicks / 20.0);
        return new Status(Component.translatable("hud.bentenmod.active", seconds), GREEN);
    }

    private static Component keyName(KeyMapping key) {
        return key == null ? Component.literal("?") : key.getTranslatedKeyMessage();
    }

    private static Component alienName(ResourceLocation alien) {
        return Component.translatable("alien." + alien.getNamespace() + "." + alien.getPath());
    }

    private static MutableComponent passiveLine(AlienHud.Line line) {
        Object[] args = new Object[line.args().size()];
        for (int i = 0; i < args.length; i++) {
            String arg = line.args().get(i);
            args[i] = arg.startsWith(AlienHud.TRANSLATE_PREFIX)
                    ? Component.translatable(arg.substring(AlienHud.TRANSLATE_PREFIX.length()))
                    : arg;
        }
        return Component.translatable(line.key(), args);
    }

    private record Status(Component text, int color) {
    }

    /** One line: text on the left and an optional status on the right. */
    private record Row(Component left, int leftColor, Component right, int rightColor) {
        static Row text(Component left, int color) {
            return new Row(left, color, null, 0);
        }

        int width(Font font) {
            return font.width(left) + (right == null ? 0 : 8 + font.width(right));
        }

        void draw(GuiGraphics graphics, Font font, int x, int rightEdge, int y) {
            int rightWidth = right == null ? 0 : font.width(right);
            int leftRoom = rightEdge - x - (right == null ? 0 : rightWidth + 6);
            var clipped = Language.getInstance().getVisualOrder(font.substrByWidth(left, leftRoom));
            graphics.drawString(font, clipped, x, y, leftColor, false);
            if (right != null) {
                graphics.drawString(font, right, rightEdge - rightWidth, y, rightColor, false);
            }
        }
    }
}
