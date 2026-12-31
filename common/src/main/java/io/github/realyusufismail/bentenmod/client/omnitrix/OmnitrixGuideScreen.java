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
import io.github.realyusufismail.bentenmod.alien.AlienDefinition;
import io.github.realyusufismail.bentenmod.alien.Aliens;
import io.github.realyusufismail.bentenmod.client.alien.AlienGeoModel;
import io.github.realyusufismail.bentenmod.client.alien.AlienHologram;
import io.github.realyusufismail.bentenmod.omnitrix.ClientOmnitrixState;
import io.github.realyusufismail.bentenmod.omnitrix.DialSections;
import io.github.realyusufismail.bentenmod.omnitrix.FieldGuide;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixSnapshot;
import net.minecraft.Util;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Draws the {@link FieldGuide} as an open book: tabs, the tab's entries and the chosen one. */
public final class OmnitrixGuideScreen extends Screen implements ClientAdvancements.Listener {
    private static final ResourceLocation SHEET =
            new ResourceLocation(BenTenMod.MOD_ID, "textures/gui/omnitrix_guide.png");
    private static final ResourceLocation PORTRAITS =
            new ResourceLocation(BenTenMod.MOD_ID, "textures/gui/omnitrix.png");

    private static final int BOOK_WIDTH = 288;
    private static final int BOOK_HEIGHT = 200;
    private static final int TAB_REACH = 22;
    private static final int TAB_STEP = 28;
    private static final int TAB_TOP = 14;
    private static final int LIST_LEFT = 8;
    private static final int LIST_WIDTH = 124;
    private static final int LIST_TOP = 29;
    private static final int ROW = 16;
    private static final int ROWS = 10;
    private static final int PAGE_LEFT = 147;
    private static final int PAGE_TOP = 12;
    private static final int PAGE_HEIGHT = 178;
    private static final int FOLD = 138;
    private static final int WINDOW_HEIGHT = 56;
    private static final int SCROLL_STEP = 10;
    private static final int GOAL_ROW = 11;

    private static final int TEXT = 0x1E241C;
    private static final int LABEL = 0x1B6830;
    private static final int SELECTED_TEXT = 0xF2F7EA;
    private static final int NAME = 0xB6FF4A;
    private static final int STATUS = 0x9DC8A5;

    /** Where the book was closed, kept until the game is. */
    private static int openCategory;
    private static final Map<String, Integer> OPEN_ENTRIES = new HashMap<>();

    private final AlienHologram hologram = new AlienHologram();
    private final List<Line> lines = new ArrayList<>();
    private final List<GoalRow> goalRows = new ArrayList<>();
    /** The advancements the server has said are done. */
    private final Set<ResourceLocation> done = new HashSet<>();
    private List<FieldGuide.Category> categories = List.of();
    private int left;
    private int top;
    private int listScroll;
    private int textScroll;
    private int textHeight;

    public OmnitrixGuideScreen() {
        super(Component.translatable("screen.bentenmod.guide"));
    }

    @Override
    protected void init() {
        categories = FieldGuide.categories(aliens());
        left = (width - BOOK_WIDTH - TAB_REACH) / 2 + TAB_REACH;
        // clear of the hotbar where the window is small
        top = Math.max(0, Math.min((height - BOOK_HEIGHT) / 2, height - BOOK_HEIGHT - 23));
        openCategory = Mth.clamp(openCategory, 0, categories.size() - 1);
        show();
        // replays what the client already knows, then reports each change
        minecraft.getConnection().getAdvancements().setListener(this);
    }

    @Override
    public void removed() {
        if (minecraft.getConnection() != null) {
            minecraft.getConnection().getAdvancements().setListener(null);
        }
    }

    @Override
    public void onUpdateAdvancementProgress(Advancement advancement,
            AdvancementProgress progress) {
        if (progress.isDone()) {
            done.add(advancement.getId());
        } else {
            done.remove(advancement.getId());
        }
    }

    @Override
    public void onRemoveAdvancementRoot(Advancement advancement) {
        done.remove(advancement.getId());
    }

    @Override
    public void onRemoveAdvancementTask(Advancement advancement) {
        done.remove(advancement.getId());
    }

    @Override
    public void onAdvancementsCleared() {
        done.clear();
    }

    @Override
    public void onAddAdvancementRoot(Advancement advancement) {}

    @Override
    public void onAddAdvancementTask(Advancement advancement) {}

    @Override
    public void onSelectedTabChanged(@Nullable Advancement advancement) {}

    /** Only a game that runs its own server has the aliens' data. */
    private Map<ResourceLocation, AlienDefinition> aliens() {
        return minecraft.hasSingleplayerServer() ? Aliens.DATA.all() : FieldGuide.shippedAliens();
    }

    private FieldGuide.Category category() {
        return categories.get(openCategory);
    }

    private int selected() {
        int last = Math.max(0, category().entries().size() - 1);
        return Mth.clamp(OPEN_ENTRIES.getOrDefault(category().id(), 0), 0, last);
    }

    private FieldGuide.Entry entry() {
        return category().entries().isEmpty() ? null : category().entries().get(selected());
    }

    /** Lays out the chosen entry from its top, with its row in view. */
    private void show() {
        int selected = selected();
        listScroll = Mth.clamp(listScroll, selected - ROWS + 1, selected);
        listScroll = Mth.clamp(listScroll, 0, maxListScroll());
        textScroll = 0;
        lines.clear();
        goalRows.clear();
        textHeight = 0;
        FieldGuide.Entry entry = entry();
        if (entry == null) {
            return;
        }
        int y = 0;
        if (entry.alien() == null) {
            lines.add(new Line(entry.title().getVisualOrderText(), 0, y + 1, TEXT, 9));
            y = wrap(entry.lead(), y + 15, TEXT) + 2;
        } else {
            lines.add(new Line(entry.title().getVisualOrderText(), 7, y + 8, NAME, 9));
            Component status = status(entry.alien());
            if (status != null) {
                int statusY = y + 21;
                for (FormattedCharSequence line : font.split(status, 74)) {
                    lines.add(new Line(line, 7, statusY, STATUS, 9));
                    statusY += 10;
                }
            }
            y = WINDOW_HEIGHT;
        }
        for (FieldGuide.Fact fact : entry.facts()) {
            y += entry.alien() == null ? 5 : 4;
            // a label is shown only where its first line of text fits under it
            lines.add(new Line(fact.label().getVisualOrderText(), 0, y, LABEL, 19));
            y = wrap(fact.text(), y + 10, TEXT);
        }
        if (!entry.goals().isEmpty()) {
            y += entry.alien() == null ? 5 : 4;
            Component label = Component.translatable(FieldGuide.GOALS_LABEL);
            lines.add(new Line(label.getVisualOrderText(), 0, y, LABEL, 19));
            y += 10;
            for (FieldGuide.Goal goal : entry.goals()) {
                goalRows.add(new GoalRow(goal, goal.title().getVisualOrderText(), y));
                y += GOAL_ROW;
            }
        }
        textHeight = y;
    }

    private int wrap(Component text, int y, int color) {
        for (FormattedCharSequence line : font.split(text, FieldGuide.TEXT_WIDTH)) {
            lines.add(new Line(line, 0, y, color, 9));
            y += 10;
        }
        return y;
    }

    /** Null for a player without a watch. */
    private Component status(ResourceLocation alien) {
        OmnitrixSnapshot state = ClientOmnitrixState.get(minecraft.player.getUUID());
        if (state == null || !state.equipped()) {
            return null;
        }
        return Component.translatable(
                state.unlockedAlienIds().contains(alien) ? FieldGuide.UNLOCKED : FieldGuide.LOCKED);
    }

    private int maxListScroll() {
        return Math.max(0, category().entries().size() - ROWS);
    }

    private int maxTextScroll() {
        return Math.max(0, textHeight - PAGE_HEIGHT);
    }

    private void openCategory(int category) {
        int next = Math.floorMod(category, categories.size());
        if (next != openCategory) {
            openCategory = next;
            listScroll = 0;
            turnedPage();
        }
    }

    private void select(int index) {
        int last = category().entries().size() - 1;
        int next = Mth.clamp(index, 0, Math.max(0, last));
        if (next != selected()) {
            OPEN_ENTRIES.put(category().id(), next);
            turnedPage();
        }
    }

    private void turnedPage() {
        show();
        minecraft.getSoundManager()
            .play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
        triggerImmediateNarration(false);
    }

    @Override
    public Component getNarrationMessage() {
        FieldGuide.Entry entry = categories.isEmpty() ? null : entry();
        if (entry == null) {
            return title;
        }
        List<Component> said = new ArrayList<>(List.of(title, category().title(), entry.title()));
        if (entry.lead() != null) {
            said.add(entry.lead());
        }
        entry.facts().forEach(fact -> said.addAll(List.of(fact.label(), fact.text())));
        entry.goals().forEach(goal -> said.addAll(List.of(goal.title(), goal.description())));
        return CommonComponents.joinForNarration(said.toArray(Component[]::new));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xB0000000);
        drawBook(graphics);
        drawList(graphics, mouseX, mouseY);
        drawEntry(graphics);
        int tab = tabAt(mouseX, mouseY);
        FieldGuide.Goal goal = goalAt(mouseX, mouseY);
        if (tab >= 0) {
            graphics.renderTooltip(font, categories.get(tab).title(), mouseX, mouseY);
        } else if (goal != null) {
            graphics.renderTooltip(font, font.split(goal.description(), 170), mouseX, mouseY);
        }
    }

    private void drawBook(GuiGraphics graphics) {
        RenderSystem.enableBlend();
        for (int i = 0; i < categories.size(); i++) {
            if (i != openCategory) {
                blit(graphics, left - TAB_REACH + 3, tabY(i), 292, 0, 28, 24);
            }
        }
        blit(graphics, left, top, 0, 0, BOOK_WIDTH, BOOK_HEIGHT);
        blit(graphics, left - TAB_REACH, tabY(openCategory), 324, 0, 32, 24);
        for (int i = 0; i < categories.size(); i++) {
            graphics.renderItem(categories.get(i).icon().get(), left - TAB_REACH + 6, tabY(i) + 4);
        }
        graphics.drawString(font, category().title(), left + LIST_LEFT + 1, top + 13, LABEL, false);
        graphics.fill(left + LIST_LEFT + 1, top + 24, left + LIST_LEFT + 19, top + 25, 0xFF35A050);
    }

    private void drawList(GuiGraphics graphics, int mouseX, int mouseY) {
        List<FieldGuide.Entry> entries = category().entries();
        int hovered = rowAt(mouseX, mouseY);
        int x = left + LIST_LEFT;
        for (int i = listScroll; i < Math.min(entries.size(), listScroll + ROWS); i++) {
            FieldGuide.Entry entry = entries.get(i);
            int y = top + LIST_TOP + (i - listScroll) * ROW;
            boolean chosen = i == selected();
            if (chosen) {
                graphics.fill(x, y, x + LIST_WIDTH, y + ROW, 0xFF1F4D2E);
                graphics.fill(x, y, x + 2, y + ROW, 0xFFB6FF4A);
            } else if (i == hovered) {
                graphics.fill(x, y, x + LIST_WIDTH, y + ROW, 0xFFD4DBCB);
            }
            if (entry.alien() == null) {
                graphics.renderItem(entry.icon().get(), x + 3, y);
            } else {
                drawPortrait(graphics, entry.alien(), x + 4, y + 1);
            }
            boolean finished = !entry.goals().isEmpty()
                    && entry.goals().stream().allMatch(goal -> done.contains(goal.id()));
            boolean marked = finished || entry.alien() != null;
            int room = FieldGuide.ROW_TEXT_WIDTH - (marked ? 12 : 0);
            graphics.drawString(font, font.plainSubstrByWidth(entry.title().getString(), room),
                    x + 21, y + 4, chosen ? SELECTED_TEXT : TEXT, false);
            // an alien's padlock has this place while it is locked
            if (finished && (entry.alien() == null || !locked(entry.alien()))) {
                RenderSystem.enableBlend();
                blit(graphics, x + LIST_WIDTH - 10, y + 4, chosen ? 362 : 354, 94, 7, 7);
            }
        }
        drawScrollbar(graphics, left + 133, top + LIST_TOP, ROWS * ROW, listScroll * ROW,
                entries.size() * ROW);
    }

    private void drawPortrait(GuiGraphics graphics, ResourceLocation alien, int x, int y) {
        int cell = alien.getNamespace().equals(BenTenMod.MOD_ID)
                ? DialSections.ORDER.indexOf(alien.getPath())
                : -1;
        RenderSystem.enableBlend();
        if (cell < 0) {
            blit(graphics, x, y, 310, 94, 14, 14);
        } else {
            blit(graphics, x, y, 292, 94, 14, 14);
            graphics.blit(PORTRAITS, x, y, 14, 14, cell % 8 * 32, 128 + cell / 8 * 32, 32, 32, 256,
                    256);
        }
        if (locked(alien)) {
            blit(graphics, left + LIST_LEFT + LIST_WIDTH - 10, y + 3, 328, 94, 7, 8);
        }
    }

    private boolean locked(ResourceLocation alien) {
        OmnitrixSnapshot state = ClientOmnitrixState.get(minecraft.player.getUUID());
        return state != null && state.equipped() && !state.unlockedAlienIds().contains(alien);
    }

    private void drawEntry(GuiGraphics graphics) {
        FieldGuide.Entry entry = entry();
        if (entry == null) {
            return;
        }
        int x = left + PAGE_LEFT;
        int y = top + PAGE_TOP;
        graphics.enableScissor(x, y, x + FieldGuide.TEXT_WIDTH, y + PAGE_HEIGHT);
        if (entry.alien() != null && textScroll < WINDOW_HEIGHT) {
            drawWindow(graphics, entry.alien(), x, y - textScroll);
        }
        for (Line line : lines) {
            int lineY = line.y() - textScroll;
            // whole lines only: none is cut through at the page's edge
            if (lineY >= 0 && lineY + line.needs() <= PAGE_HEIGHT) {
                graphics.drawString(font, line.text(), x + line.x(), y + lineY, line.color(),
                        false);
            }
        }
        for (GoalRow row : goalRows) {
            int rowY = row.y() - textScroll;
            if (shown(rowY)) {
                RenderSystem.enableBlend();
                blit(graphics, x, y + rowY, done.contains(row.goal().id()) ? 346 : 338, 94, 7, 7);
                graphics.drawString(font, row.title(), x + 11, y + rowY, TEXT, false);
            }
        }
        graphics.disableScissor();
        drawScrollbar(graphics, left + 278, y, PAGE_HEIGHT, textScroll, textHeight);
    }

    private void drawWindow(GuiGraphics graphics, ResourceLocation alien, int x, int y) {
        RenderSystem.enableBlend();
        blit(graphics, x, y, 292, 28, FieldGuide.TEXT_WIDTH, WINDOW_HEIGHT);
        // a data pack's alien may come without a model
        if (minecraft.getResourceManager().getResource(AlienGeoModel.modelOf(alien)).isEmpty()) {
            return;
        }
        float spin = Util.getMillis() % 14_400 / 40.0F;
        hologram.render(graphics, alien, x + 101, y + 50, AlienHologram.heightWithin(alien, 44, 48),
                spin, 1);
    }

    private static void blit(GuiGraphics graphics, int x, int y, int u, int v, int width,
            int height) {
        graphics.blit(SHEET, x, y, u, v, width, height, 512, 256);
    }

    private static void drawScrollbar(GuiGraphics graphics, int x, int y, int track, int scrolled,
            int content) {
        if (content <= track) {
            return;
        }
        int thumb = Math.max(8, track * track / content);
        int offset = (track - thumb) * scrolled / (content - track);
        graphics.fill(x, y, x + 2, y + track, 0xFFCED4C5);
        graphics.fill(x, y + offset, x + 2, y + offset + thumb, 0xFF357846);
    }

    private int tabY(int category) {
        return top + TAB_TOP + category * TAB_STEP;
    }

    /** The tab under the pointer, or -1. */
    private int tabAt(double mouseX, double mouseY) {
        for (int i = 0; i < categories.size(); i++) {
            if (mouseX >= left - TAB_REACH && mouseX < left && mouseY >= tabY(i)
                    && mouseY < tabY(i) + 24) {
                return i;
            }
        }
        return -1;
    }

    /** The entry whose row is under the pointer, or -1. */
    private int rowAt(double mouseX, double mouseY) {
        int x = left + LIST_LEFT;
        int y = top + LIST_TOP;
        if (mouseX < x || mouseX >= x + LIST_WIDTH || mouseY < y || mouseY >= y + ROWS * ROW) {
            return -1;
        }
        int row = listScroll + (int) (mouseY - y) / ROW;
        return row < category().entries().size() ? row : -1;
    }

    private static boolean shown(int rowY) {
        return rowY >= 0 && rowY + 9 <= PAGE_HEIGHT;
    }

    /** The goal whose row is under the pointer, or null. */
    private FieldGuide.Goal goalAt(double mouseX, double mouseY) {
        int x = left + PAGE_LEFT;
        for (GoalRow row : goalRows) {
            int rowY = row.y() - textScroll;
            double below = mouseY - (top + PAGE_TOP + rowY);
            if (shown(rowY) && mouseX >= x && mouseX < x + FieldGuide.TEXT_WIDTH && below >= 0
                    && below < GOAL_ROW) {
                return row.goal();
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            int tab = tabAt(mouseX, mouseY);
            if (tab >= 0) {
                openCategory(tab);
                return true;
            }
            int row = rowAt(mouseX, mouseY);
            if (row >= 0) {
                select(row);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int step = (int) Math.signum(delta);
        if (mouseX < left + FOLD) {
            listScroll = Mth.clamp(listScroll - step, 0, maxListScroll());
        } else {
            textScroll = Mth.clamp(textScroll - step * SCROLL_STEP, 0, maxTextScroll());
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        switch (keyCode) {
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> select(selected() - 1);
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> select(selected() + 1);
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> openCategory(openCategory - 1);
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> openCategory(openCategory + 1);
            case GLFW.GLFW_KEY_TAB -> openCategory(openCategory + (hasShiftDown() ? -1 : 1));
            default -> {
                return super.keyPressed(keyCode, scanCode, modifiers);
            }
        }
        return true;
    }

    private record GoalRow(FieldGuide.Goal goal, FormattedCharSequence title, int y) {
    }

    /**
     * @param needs the height from the line's top that must be on the page for it to show
     */
    private record Line(FormattedCharSequence text, int x, int y, int color, int needs) {
    }
}
