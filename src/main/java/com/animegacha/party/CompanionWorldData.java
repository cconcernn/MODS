package com.animegacha.party;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/**
 * World-wide authority on which companion entity instance is "the real one". Every summon gets a fresh token; an entity
 * whose token does not match (e.g. loaded from an old chunk after a recall) removes itself. This prevents duplicated
 * NPCs on chunk reloads, crashes, dimension changes and server restarts. Also stores recovery requests for offline owners.
 */
public class CompanionWorldData extends SavedData {
    private static final String NAME = "animegacha_companions";
    private final Map<String, UUID> tokens = new HashMap<>();
    private final Map<UUID, Map<ResourceLocation, Long>> pendingRecovery = new HashMap<>();

    public static CompanionWorldData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(CompanionWorldData::load, CompanionWorldData::new, NAME);
    }

    private static String key(UUID owner, ResourceLocation character) {
        return owner + "|" + character;
    }

    public UUID newToken(UUID owner, ResourceLocation character) {
        UUID t = UUID.randomUUID();
        tokens.put(key(owner, character), t);
        setDirty();
        return t;
    }

    public void release(UUID owner, ResourceLocation character) {
        if (tokens.remove(key(owner, character)) != null) setDirty();
    }

    public boolean isValid(UUID owner, ResourceLocation character, UUID token) {
        return token != null && token.equals(tokens.get(key(owner, character)));
    }

    public void addPendingRecovery(UUID owner, ResourceLocation character, long until) {
        pendingRecovery.computeIfAbsent(owner, k -> new HashMap<>()).put(character, until);
        setDirty();
    }

    public Map<ResourceLocation, Long> takePendingRecovery(UUID owner) {
        Map<ResourceLocation, Long> m = pendingRecovery.remove(owner);
        if (m != null) setDirty();
        return m == null ? Map.of() : m;
    }

    public int tokenCount() {
        return tokens.size();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag t = new CompoundTag();
        tokens.forEach((k, v) -> t.putUUID(k, v));
        tag.put("tokens", t);
        ListTag rec = new ListTag();
        pendingRecovery.forEach((owner, map) -> map.forEach((c, until) -> {
            CompoundTag e = new CompoundTag();
            e.putUUID("owner", owner);
            e.putString("c", c.toString());
            e.putLong("until", until);
            rec.add(e);
        }));
        tag.put("recovery", rec);
        tag.putInt("version", 1);
        return tag;
    }

    public static CompanionWorldData load(CompoundTag tag) {
        CompanionWorldData d = new CompanionWorldData();
        CompoundTag t = tag.getCompound("tokens");
        for (String k : t.getAllKeys()) {
            if (t.hasUUID(k)) d.tokens.put(k, t.getUUID(k));
        }
        ListTag rec = tag.getList("recovery", Tag.TAG_COMPOUND);
        for (int i = 0; i < rec.size(); i++) {
            CompoundTag e = rec.getCompound(i);
            ResourceLocation c = ResourceLocation.tryParse(e.getString("c"));
            if (c != null && e.hasUUID("owner")) d.pendingRecovery.computeIfAbsent(e.getUUID("owner"), k -> new HashMap<>()).put(c, e.getLong("until"));
        }
        return d;
    }
}
