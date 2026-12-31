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
package io.github.realyusufismail.bentenmod.rift;

import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixSavedData.ReturnPoint;
import io.github.realyusufismail.bentenmod.worldgen.RiftWorldgen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** The state of the Diagon fight, kept in the overworld like the Omnitrix state. */
public final class RiftSavedData extends SavedData {
    private static final String DATA_NAME = "bentenmod_rift";

    private final Map<UUID, ReturnPoint> returnPoints = new HashMap<>();
    /** Players in the rift who carry a Rift Key, for {@link RiftFight#onRespawn}. */
    private final Set<UUID> keyCarriers = new HashSet<>();
    private int fightId;
    private State state = State.IDLE;
    private int unpaidLoot;
    private ResourceLocation arena = RiftWorldgen.DIMENSION.location();
    private long wonAt;
    private boolean putOff;
    // not saved: after a reload the watch for the boss starts again
    private long missingSince;
    private long lastMissing = Long.MIN_VALUE;

    public enum State {
        IDLE,
        ACTIVE,
        WON
    }

    public static RiftSavedData get(ServerLevel level) {
        return level.getServer()
            .overworld()
            .getDataStorage()
            .computeIfAbsent(RiftSavedData::load, RiftSavedData::new, DATA_NAME);
    }

    public int fightId() {
        return fightId;
    }

    public void setFightId(int fightId) {
        this.fightId = fightId;
        setDirty();
    }

    public State state() {
        return state;
    }

    public void setState(State state) {
        this.state = state;
        setDirty();
    }

    public ReturnPoint returnPoint(UUID playerId) {
        return returnPoints.get(playerId);
    }

    public void setReturnPoint(UUID playerId, ReturnPoint point) {
        returnPoints.put(playerId, point);
        setDirty();
    }

    public void removeReturnPoint(UUID playerId) {
        if (returnPoints.remove(playerId) != null) {
            setDirty();
        }
    }

    public boolean isKeyCarrier(UUID playerId) {
        return keyCarriers.contains(playerId);
    }

    public void setKeyCarrier(UUID playerId, boolean carrying) {
        if (carrying ? keyCarriers.add(playerId) : keyCarriers.remove(playerId)) {
            setDirty();
        }
    }

    /** A fight that was due on Peaceful, so Diagon was not brought in. */
    public boolean putOff() {
        return putOff;
    }

    public void setPutOff(boolean putOff) {
        this.putOff = putOff;
        setDirty();
    }

    public int unpaidLoot() {
        return unpaidLoot;
    }

    public void setUnpaidLoot(int unpaidLoot) {
        this.unpaidLoot = unpaidLoot;
        setDirty();
    }

    /** The dimension the current fight was set up in: always the rift, outside tests. */
    public ResourceLocation arena() {
        return arena;
    }

    public void setArena(ResourceLocation arena) {
        this.arena = arena;
        setDirty();
    }

    /** The game time the current fight was won at. */
    public long wonAt() {
        return wonAt;
    }

    public void setWonAt(long wonAt) {
        this.wonAt = wonAt;
        setDirty();
    }

    /**
     * Call on every look that finds no boss.
     *
     * @return for how long every look has found none; a tick without one starts the count again
     */
    long bossMissingFor(long now) {
        if (now - 1 > lastMissing) {
            missingSince = now;
        }
        lastMissing = now;
        return now - missingSince;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("fight_id", fightId);
        tag.putString("state", state.name());
        tag.putInt("unpaid_loot", unpaidLoot);
        tag.putString("arena", arena.toString());
        tag.putLong("won_at", wonAt);
        tag.putBoolean("put_off", putOff);
        ListTag returns = new ListTag();
        returnPoints.forEach((uuid, point) -> {
            CompoundTag returnTag = point.save();
            returnTag.putUUID("player", uuid);
            returns.add(returnTag);
        });
        tag.put("returns", returns);
        ListTag carriers = new ListTag();
        keyCarriers.forEach(uuid -> carriers.add(NbtUtils.createUUID(uuid)));
        tag.put("key_carriers", carriers);
        return tag;
    }

    public static RiftSavedData load(CompoundTag tag) {
        RiftSavedData data = new RiftSavedData();
        data.fightId = Math.max(0, tag.getInt("fight_id"));
        String state = tag.getString("state");
        data.state = Arrays.stream(State.values())
            .filter(value -> value.name().equals(state))
            .findFirst()
            .orElse(State.IDLE);
        data.unpaidLoot = Math.max(0, tag.getInt("unpaid_loot"));
        ResourceLocation arena = ResourceLocation.tryParse(tag.getString("arena"));
        if (arena != null && !arena.getPath().isEmpty()) {
            data.arena = arena;
        }
        data.wonAt = tag.getLong("won_at");
        data.putOff = tag.getBoolean("put_off");
        ListTag returns = tag.getList("returns", Tag.TAG_COMPOUND);
        for (int i = 0; i < returns.size(); i++) {
            CompoundTag returnTag = returns.getCompound(i);
            ReturnPoint point = ReturnPoint.load(returnTag);
            if (point != null && returnTag.hasUUID("player")) {
                data.returnPoints.put(returnTag.getUUID("player"), point);
            }
        }
        for (Tag carrier : tag.getList("key_carriers", Tag.TAG_INT_ARRAY)) {
            if (((IntArrayTag) carrier).size() == 4) {
                data.keyCarriers.add(NbtUtils.loadUUID(carrier));
            }
        }
        return data;
    }
}
