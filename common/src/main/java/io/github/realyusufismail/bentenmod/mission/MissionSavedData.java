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

import io.github.realyusufismail.bentenmod.worldgen.PlumberOutposts;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Every player's missions, and the outposts that have had their Plumber. Kept in the overworld so
 * it survives death and dimension changes. Missions are stored by id whether or not a data pack
 * still defines them, so removing a pack loses nothing.
 */
public final class MissionSavedData extends SavedData {
    private static final String DATA_NAME = "bentenmod_missions";

    private final Map<UUID, PlayerMissions> players = new HashMap<>();
    private final Set<Long> outposts = new LinkedHashSet<>();

    /** A mission in progress. {@code progress} has one count for each objective. */
    public static final class Active {
        int[] progress;
        boolean announced;
        /** What each count was made against; empty until the mission is first looked at. */
        List<String> keys = List.of();

        Active(int[] progress, boolean announced) {
            this.progress = progress;
            this.announced = announced;
        }
    }

    /** How often a mission was finished, and the overworld game time of the last time. */
    public record Done(int count, long at) {
    }

    public static final class PlayerMissions {
        final Map<ResourceLocation, Active> active = new LinkedHashMap<>();
        final Map<ResourceLocation, Done> done = new LinkedHashMap<>();

        public boolean isActive(ResourceLocation mission) {
            return active.containsKey(mission);
        }

        /** Takes the mission on, with nothing done yet. */
        public void begin(ResourceLocation mission, int objectives) {
            active.put(mission, new Active(new int[objectives], false));
        }

        /** Records it as finished at the given overworld game time. */
        public void finish(ResourceLocation mission, long at) {
            active.remove(mission);
            done.put(mission, new Done(timesDone(mission) + 1, at));
        }

        public int timesDone(ResourceLocation mission) {
            Done record = done.get(mission);
            return record == null ? 0 : record.count();
        }
    }

    public static MissionSavedData get(ServerLevel level) {
        return level.getServer()
            .overworld()
            .getDataStorage()
            .computeIfAbsent(MissionSavedData::load, MissionSavedData::new, DATA_NAME);
    }

    public PlayerMissions of(ServerPlayer player) {
        return players.computeIfAbsent(player.getUUID(), ignored -> new PlayerMissions());
    }

    /**
     * The counts of a mission in progress, matched to its objectives, which a data pack may have
     * changed. A count made against a different objective starts again.
     */
    int[] progress(Active active, List<Objective> objectives) {
        List<String> keys = objectives.stream().map(Objective::key).toList();
        if (keys.equals(active.keys)) {
            return active.progress;
        }
        int[] counts = Arrays.copyOf(active.progress, keys.size());
        // a save from before the keys were written has none, and keeps its counts
        for (int i = 0; i < Math.min(active.keys.size(), counts.length); i++) {
            if (!active.keys.get(i).equals(keys.get(i))) {
                counts[i] = 0;
                active.announced = false;
            }
        }
        active.progress = counts;
        active.keys = keys;
        setDirty();
        return counts;
    }

    /** Whether an outpost already noted is so near that this position is part of it. */
    public boolean hasOutpost(BlockPos pos) {
        return outposts.stream()
            .anyMatch(post -> PlumberOutposts.sameOutpost(pos, BlockPos.of(post)));
    }

    public void addOutpost(BlockPos post) {
        if (outposts.add(post.asLong())) {
            setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag playerTags = new ListTag();
        players.forEach((uuid, state) -> {
            CompoundTag playerTag = new CompoundTag();
            playerTag.putUUID("player", uuid);
            ListTag active = new ListTag();
            state.active.forEach((id, mission) -> {
                CompoundTag entry = new CompoundTag();
                entry.putString("id", id.toString());
                entry.putIntArray("progress", mission.progress);
                entry.putBoolean("announced", mission.announced);
                if (!mission.keys.isEmpty()) {
                    ListTag keys = new ListTag();
                    mission.keys.forEach(key -> keys.add(StringTag.valueOf(key)));
                    entry.put("keys", keys);
                }
                active.add(entry);
            });
            playerTag.put("active", active);
            ListTag done = new ListTag();
            state.done.forEach((id, record) -> {
                CompoundTag entry = new CompoundTag();
                entry.putString("id", id.toString());
                entry.putInt("count", record.count());
                entry.putLong("at", record.at());
                done.add(entry);
            });
            playerTag.put("done", done);
            playerTags.add(playerTag);
        });
        tag.put("players", playerTags);
        tag.putLongArray("outposts", outposts.stream().mapToLong(Long::longValue).toArray());
        return tag;
    }

    public static MissionSavedData load(CompoundTag tag) {
        MissionSavedData data = new MissionSavedData();
        ListTag playerTags = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < playerTags.size(); i++) {
            CompoundTag playerTag = playerTags.getCompound(i);
            if (!playerTag.hasUUID("player")) {
                continue;
            }
            PlayerMissions state = new PlayerMissions();
            ListTag active = playerTag.getList("active", Tag.TAG_COMPOUND);
            for (int j = 0; j < active.size(); j++) {
                CompoundTag entry = active.getCompound(j);
                ResourceLocation id = ResourceLocation.tryParse(entry.getString("id"));
                if (id != null) {
                    Active mission = new Active(entry.getIntArray("progress"),
                            entry.getBoolean("announced"));
                    mission.keys = entry.getList("keys", Tag.TAG_STRING)
                        .stream()
                        .map(Tag::getAsString)
                        .toList();
                    state.active.put(id, mission);
                }
            }
            ListTag done = playerTag.getList("done", Tag.TAG_COMPOUND);
            for (int j = 0; j < done.size(); j++) {
                CompoundTag entry = done.getCompound(j);
                ResourceLocation id = ResourceLocation.tryParse(entry.getString("id"));
                if (id != null) {
                    state.done.put(id, new Done(entry.getInt("count"), entry.getLong("at")));
                }
            }
            data.players.put(playerTag.getUUID("player"), state);
        }
        for (long post : tag.getLongArray("outposts")) {
            data.outposts.add(post);
        }
        return data;
    }
}
