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
package io.github.realyusufismail.bentenmod.client.screen;

import io.github.realyusufismail.bentenmod.mission.MissionMenu;
import io.github.realyusufismail.bentenmod.mission.MissionService;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The missions on the left, the chosen one on the right. Everything shown comes from the menu; the
 * buttons only send a request to the server.
 */
public class MissionScreen extends AbstractContainerScreen<MissionMenu> {
    private static final int LIST_WIDTH = 134;
    private static final int BUTTON_WIDTH = 54;
    private static final int ROW_HEIGHT = 24;
    private static final int VISIBLE_ROWS = 7;
    private static final int TOP = 20;
    private static final int LINE = 10;
    private static final int DETAIL_HEIGHT = ROW_HEIGHT * VISIBLE_ROWS;

    private Button accept;
    private Button turnIn;
    private Button drop;
    /** Kept by id: a reload can move a mission to another row. */
    private ResourceLocation selected;
    private List<ResourceLocation> listed = List.of();
    private int listScroll;
    private int detailScroll;
    private int detailLines;

    public MissionScreen(MissionMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 310;
        this.imageHeight = TOP + DETAIL_HEIGHT + 30;
    }

    @Override
    protected void init() {
        super.init();
        int y = topPos + imageHeight - 25;
        int x = leftPos + LIST_WIDTH + 6;
        accept = button("accept", MissionMenu.ACCEPT, x, y);
        turnIn = button("turn_in", MissionMenu.TURN_IN, x + BUTTON_WIDTH + 2, y);
        drop = button("drop", MissionMenu.DROP, x + 2 * (BUTTON_WIDTH + 2), y);
    }

    private Button button(String key, int id, int x, int y) {
        return addRenderableWidget(Button
            .builder(Component.translatable("screen.bentenmod.missions." + key),
                    pressed -> send(id))
            .bounds(x, y, BUTTON_WIDTH, 20)
            .build());
    }

    private void send(int button) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
    }

    private MissionMenu.Entry selectedEntry(List<MissionMenu.Entry> entries) {
        return entries.stream()
            .filter(entry -> entry.id().equals(selected))
            .findFirst()
            .orElse(null);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        List<MissionMenu.Entry> entries = menu.entries();
        keepSelection(entries);
        MissionMenu.Entry entry = selectedEntry(entries);
        MissionService.Status status = entry == null ? null : entry.status();
        boolean atPlumber = menu.atPlumber();
        accept.visible = atPlumber;
        turnIn.visible = atPlumber;
        accept.active = status == MissionService.Status.OPEN;
        turnIn.active = status == MissionService.Status.READY;
        drop.visible = atPlumber;
        drop.active =
                status == MissionService.Status.ACTIVE || status == MissionService.Status.READY;

        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderList(graphics, entries, mouseX, mouseY);
        if (entry != null) {
            renderDetails(graphics, entry);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos - 1, topPos - 1, leftPos + imageWidth + 1, topPos + imageHeight + 1,
                0xFF2FD05A);
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF17191E);
        graphics.fill(leftPos + 4, topPos + TOP, leftPos + LIST_WIDTH, topPos + TOP + DETAIL_HEIGHT,
                0xFF22252C);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 6, 6, 0xB8FFC8, false);
    }

    private void renderList(GuiGraphics graphics, List<MissionMenu.Entry> entries, int mouseX,
            int mouseY) {
        for (int i = 0; i < VISIBLE_ROWS && listScroll + i < entries.size(); i++) {
            MissionMenu.Entry entry = entries.get(listScroll + i);
            int x = leftPos + 4;
            int y = topPos + TOP + i * ROW_HEIGHT;
            boolean hovered = mouseX >= x && mouseX < leftPos + LIST_WIDTH && mouseY >= y
                    && mouseY < y + ROW_HEIGHT;
            boolean chosen = entry.id().equals(selected);
            if (chosen || hovered) {
                graphics.fill(x, y, leftPos + LIST_WIDTH, y + ROW_HEIGHT,
                        chosen ? 0xFF2F333C : 0xFF2A2D35);
            }
            graphics.renderItem(entry.icon(), x + 2, y + 4);
            graphics.drawString(font, shortened(entry.title().getString(), LIST_WIDTH - 29), x + 21,
                    y + 3, 0xFFFFFF, false);
            graphics.drawString(font, statusName(entry.status()), x + 21, y + 13,
                    colour(entry.status()), false);
        }
        renderScrollbar(graphics, leftPos + LIST_WIDTH - 2, listScroll, VISIBLE_ROWS,
                entries.size());
    }

    private String shortened(String text, int width) {
        if (font.width(text) <= width) {
            return text;
        }
        String dots = CommonComponents.ELLIPSIS.getString();
        return font.plainSubstrByWidth(text, width - font.width(dots)).stripTrailing() + dots;
    }

    private void renderScrollbar(GuiGraphics graphics, int x, int scroll, int visible, int total) {
        if (total <= visible) {
            return;
        }
        int height = DETAIL_HEIGHT * visible / total;
        int y = topPos + TOP + (DETAIL_HEIGHT - height) * scroll / (total - visible);
        graphics.fill(x, topPos + TOP, x + 2, topPos + TOP + DETAIL_HEIGHT, 0xFF17191E);
        graphics.fill(x, y, x + 2, y + height, 0xFF2FD05A);
    }

    private void renderDetails(GuiGraphics graphics, MissionMenu.Entry entry) {
        int x = leftPos + LIST_WIDTH + 6;
        int width = imageWidth - LIST_WIDTH - 12;
        List<Line> lines = new ArrayList<>();
        wrap(lines, entry.title(), 0xB8FFC8, width);
        wrap(lines, statusName(entry.status()), colour(entry.status()), width);
        wrap(lines, entry.note(), 0xE0A040, width);
        wrap(lines, entry.description(), 0xC4C8D0, width);
        heading(lines, "objectives", width);
        entry.objectives().forEach(text -> wrap(lines, text, 0xFFFFFF, width));
        heading(lines, "rewards", width);
        entry.rewards().forEach(text -> wrap(lines, text, 0xFFFFFF, width));

        detailLines = lines.size();
        int visible = DETAIL_HEIGHT / LINE;
        detailScroll = Mth.clamp(detailScroll, 0, Math.max(0, detailLines - visible));
        for (int i = 0; i < visible && detailScroll + i < lines.size(); i++) {
            Line line = lines.get(detailScroll + i);
            graphics.drawString(font, line.text(), x, topPos + TOP + i * LINE, line.colour(),
                    false);
        }
        renderScrollbar(graphics, leftPos + imageWidth - 3, detailScroll, visible, detailLines);
    }

    private record Line(FormattedCharSequence text, int colour) {
    }

    private void heading(List<Line> lines, String key, int width) {
        lines.add(new Line(FormattedCharSequence.EMPTY, 0));
        wrap(lines, Component.translatable("screen.bentenmod.missions." + key), 0x2FD05A, width);
    }

    private void wrap(List<Line> lines, Component text, int colour, int width) {
        if (!text.getString().isEmpty()) {
            font.split(text, width).forEach(line -> lines.add(new Line(line, colour)));
        }
    }

    private static Component statusName(MissionService.Status status) {
        return Component.translatable(
                "screen.bentenmod.missions.status." + status.name().toLowerCase(Locale.ROOT));
    }

    private static int colour(MissionService.Status status) {
        return switch (status) {
            case OPEN -> 0xFFFFFF;
            case ACTIVE -> 0x6AC8FF;
            case READY -> 0x2FD05A;
            case LOCKED -> 0x808590;
            case COOLDOWN -> 0xE0A040;
            case DONE -> 0x1D8A3C;
        };
    }

    /** The server forgets its choice when the list changes, so it has to be told again. */
    private void keepSelection(List<MissionMenu.Entry> entries) {
        List<ResourceLocation> ids = entries.stream().map(MissionMenu.Entry::id).toList();
        if (ids.equals(listed)) {
            return;
        }
        listed = ids;
        MissionMenu.Entry entry = selectedEntry(entries);
        if (entry != null) {
            send(entry.row());
        } else if (!entries.isEmpty()) {
            select(entries.get(0));
        }
    }

    private void select(MissionMenu.Entry entry) {
        selected = entry.id();
        detailScroll = 0;
        send(entry.row());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= leftPos + 4 && mouseX < leftPos + LIST_WIDTH
                && mouseY >= topPos + TOP && mouseY < topPos + TOP + DETAIL_HEIGHT) {
            List<MissionMenu.Entry> entries = menu.entries();
            int index = listScroll + (int) (mouseY - topPos - TOP) / ROW_HEIGHT;
            if (index < entries.size()) {
                select(entries.get(index));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int step = (int) -Math.signum(delta);
        if (mouseX < leftPos + LIST_WIDTH) {
            listScroll = Mth.clamp(listScroll + step, 0,
                    Math.max(0, menu.entries().size() - VISIBLE_ROWS));
        } else {
            // clamped to the text when it is next drawn
            detailScroll = Math.max(0, detailScroll + step);
        }
        return true;
    }
}
