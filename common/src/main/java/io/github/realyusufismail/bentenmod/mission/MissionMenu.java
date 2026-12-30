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
package io.github.realyusufismail.bentenmod.mission;

import io.github.realyusufismail.bentenmod.core.init.MenuTypeInit;
import io.github.realyusufismail.bentenmod.entity.PlumberEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The mission screen's menu, opened from a Plumber or from the Plumber Badge. The list is sent as
 * one stand-in stack per mission in slots nobody can touch, so vanilla's slot syncing carries the
 * server's texts to a client that has no such data pack, without a packet of our own.
 */
public class MissionMenu extends AbstractContainerMenu {
    public static final int MAX_LISTED = 100;
    /** Buttons below {@link #MAX_LISTED} select that row; these act on the selected mission. */
    public static final int ACCEPT = 100;
    public static final int TURN_IN = 101;
    public static final int DROP = 102;
    private static final String TAG = "Mission";
    private static final int REFRESH_TICKS = 10;

    private final SimpleContainer listing = new SimpleContainer(MAX_LISTED);
    private final DataSlot atPlumber = DataSlot.standalone();
    @Nullable
    private final ServerPlayer viewer;
    @Nullable
    private final PlumberEntity plumber;
    private List<ResourceLocation> listed = List.of();
    @Nullable
    private ResourceLocation selected;
    private int age;

    /** One row, as the client reads it back from its stand-in stack. */
    public record Entry(int row, ResourceLocation id, ItemStack icon, Component title,
            Component description, MissionService.Status status, List<Component> objectives,
            List<Component> rewards, Component note) {
    }

    /** The client's copy. */
    public MissionMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, null);
    }

    public MissionMenu(int containerId, Inventory inventory, @Nullable PlumberEntity plumber) {
        super(MenuTypeInit.MISSIONS.get(), containerId);
        this.viewer = inventory.player instanceof ServerPlayer player ? player : null;
        this.plumber = plumber;
        atPlumber.set(plumber == null ? 0 : 1);
        for (int i = 0; i < MAX_LISTED; i++) {
            addSlot(new Slot(listing, i, 0, 0) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }

                @Override
                public boolean mayPickup(Player player) {
                    return false;
                }

                @Override
                public boolean isActive() {
                    return false;
                }
            });
        }
        addDataSlot(atPlumber);
        refresh();
    }

    /** False for the badge, which only shows progress. */
    public boolean atPlumber() {
        return atPlumber.get() != 0;
    }

    public List<Entry> entries() {
        List<Entry> entries = new ArrayList<>();
        for (int row = 0; row < MAX_LISTED; row++) {
            ItemStack stack = listing.getItem(row);
            CompoundTag tag = stack.getTagElement(TAG);
            if (tag != null) {
                entries.add(new Entry(row, new ResourceLocation(tag.getString("id")), stack,
                        text(tag.getString("title")), text(tag.getString("description")),
                        MissionService.Status.values()[tag.getInt("status")],
                        texts(tag, "objectives"), texts(tag, "rewards"),
                        text(tag.getString("note"))));
            }
        }
        return entries;
    }

    private void refresh() {
        if (viewer == null) {
            return;
        }
        List<Map.Entry<ResourceLocation, Mission>> missions =
                Missions.ordered().stream().limit(MAX_LISTED).toList();
        List<ResourceLocation> ids = missions.stream().map(Map.Entry::getKey).toList();
        if (!ids.equals(listed)) {
            // after a reload the client may be showing another mission where this one was
            selected = null;
            listed = ids;
        }
        for (int row = 0; row < MAX_LISTED; row++) {
            listing.setItem(row,
                    row < missions.size()
                            ? stack(missions.get(row).getKey(), missions.get(row).getValue())
                            : ItemStack.EMPTY);
        }
    }

    private ItemStack stack(ResourceLocation id, Mission mission) {
        MissionService.Status status = MissionService.status(viewer, id);
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id.toString());
        tag.putString("title", json(Component.translatable(mission.title())));
        tag.putString("description", json(Component.translatable(mission.description())));
        tag.putInt("status", status.ordinal());

        int[] progress = MissionService.progress(viewer, id);
        boolean active =
                status == MissionService.Status.ACTIVE || status == MissionService.Status.READY;
        ListTag objectives = new ListTag();
        for (int i = 0; i < mission.objectives().size(); i++) {
            Objective objective = mission.objectives().get(i);
            String count = active ? progress[i] + "/" + objective.count() : "x" + objective.count();
            objectives.add(StringTag
                .valueOf(json(Component.empty().append(objective.describe()).append(" " + count))));
        }
        tag.put("objectives", objectives);

        ListTag rewards = new ListTag();
        for (Mission.Reward reward : mission.rewards()) {
            rewards.add(StringTag.valueOf(json(Component.empty()
                .append(reward.item().getDescription())
                .append(" x" + reward.count()))));
        }
        if (mission.experience() > 0) {
            rewards.add(StringTag.valueOf(json(Component
                .translatable("screen.bentenmod.missions.experience", mission.experience()))));
        }
        tag.put("rewards", rewards);
        tag.putString("note", json(note(id, mission, status)));

        ItemStack stack = new ItemStack(mission.icon());
        stack.getOrCreateTag().put(TAG, tag);
        return stack;
    }

    /** Why it is locked or waiting, or that it can be done again. */
    private Component note(ResourceLocation id, Mission mission, MissionService.Status status) {
        if (status == MissionService.Status.LOCKED) {
            Component needed = mission.requires()
                .stream()
                .filter(required -> MissionSavedData.get(viewer.serverLevel())
                    .of(viewer)
                    .timesDone(required) == 0)
                .map(required -> Missions.get(required)
                    .<Component>map(other -> Component.translatable(other.title()))
                    .orElse(Component.literal(required.toString())))
                .findFirst()
                .orElse(Component.empty());
            return Component.translatable("screen.bentenmod.missions.requires", needed);
        }
        if (status == MissionService.Status.COOLDOWN) {
            long seconds = (MissionService.cooldownLeft(viewer, id) + 19) / 20;
            return Component.translatable("screen.bentenmod.missions.again_in",
                    seconds / 60 + ":" + String.format("%02d", seconds % 60));
        }
        return mission.repeatable() ? Component.translatable("screen.bentenmod.missions.repeatable")
                : Component.empty();
    }

    private static String json(Component component) {
        return Component.Serializer.toJson(component);
    }

    private static Component text(String json) {
        Component component = Component.Serializer.fromJson(json);
        return component == null ? Component.empty() : component;
    }

    private static List<Component> texts(CompoundTag tag, String key) {
        return tag.getList(key, Tag.TAG_STRING)
            .stream()
            .map(entry -> text(entry.getAsString()))
            .toList();
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (viewer == null || player != viewer) {
            return false;
        }
        if (button >= 0 && button < listed.size()) {
            selected = listed.get(button);
            return true;
        }
        if (selected == null) {
            return false;
        }
        MissionService.Result result = switch (button) {
            case ACCEPT -> plumber == null ? MissionService.Result.NO_PLUMBER
                    : MissionService.accept(viewer, selected);
            case TURN_IN -> plumber == null ? MissionService.Result.NO_PLUMBER
                    : MissionService.turnIn(viewer, selected);
            case DROP -> plumber == null ? MissionService.Result.NO_PLUMBER
                    : MissionService.drop(viewer, selected);
            default -> null;
        };
        if (result == null) {
            return false;
        }
        if (result == MissionService.Result.TOO_MANY) {
            viewer.displayClientMessage(Component.translatable("message.bentenmod.mission_limit",
                    MissionService.MAX_ACTIVE), true);
        }
        refresh();
        return result == MissionService.Result.OK;
    }

    @Override
    public void broadcastChanges() {
        if (++age % REFRESH_TICKS == 0) {
            refresh();
        }
        super.broadcastChanges();
    }

    /** The stand-ins are not items: no click of any kind may move or copy one. */
    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {}

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return plumber == null || plumber.isAlive() && player
            .distanceToSqr(plumber) <= MissionService.PLUMBER_RANGE * MissionService.PLUMBER_RANGE;
    }
}
