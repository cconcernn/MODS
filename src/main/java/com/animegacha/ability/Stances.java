package com.animegacha.ability;

import net.minecraft.world.entity.Entity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Short-lived combat states (counter stance, magic reflection, rage...). Kept in memory only: they last seconds and
 * are intentionally not persisted. Cleared on logout / entity removal through expiry.
 */
public final class Stances {
    public static final String COUNTER = "counter";
    public static final String REFLECT = "reflect";
    public static final String RAGE = "rage";
    public static final String GUARD = "guard";

    private static final Map<UUID, Map<String, Long>> STATES = new ConcurrentHashMap<>();

    private static final Map<UUID, Map<String, Double>> VALUES = new ConcurrentHashMap<>();

    private Stances() {}

    public static void setValue(Entity e, String key, double v) {
        VALUES.computeIfAbsent(e.getUUID(), k -> new ConcurrentHashMap<>()).put(key, v);
    }

    public static double value(Entity e, String key, double def) {
        Map<String, Double> m = VALUES.get(e.getUUID());
        return m == null ? def : m.getOrDefault(key, def);
    }

    public static void set(Entity e, String stance, int ticks) {
        STATES.computeIfAbsent(e.getUUID(), k -> new ConcurrentHashMap<>()).put(stance, e.level().getGameTime() + ticks);
    }

    public static boolean has(Entity e, String stance) {
        Map<String, Long> m = STATES.get(e.getUUID());
        if (m == null) return false;
        Long until = m.get(stance);
        if (until == null) return false;
        if (until < e.level().getGameTime()) {
            m.remove(stance);
            return false;
        }
        return true;
    }

    public static void clear(Entity e, String stance) {
        Map<String, Long> m = STATES.get(e.getUUID());
        if (m != null) m.remove(stance);
    }

    public static void clearAll(UUID id) {
        STATES.remove(id);
        VALUES.remove(id);
    }

    /** Periodic cleanup of expired entries (called rarely from the server tick). */
    public static void purge(long gameTime) {
        STATES.values().forEach(m -> m.values().removeIf(t -> t < gameTime - 200));
        STATES.entrySet().removeIf(en -> {
            if (en.getValue().isEmpty()) {
                VALUES.remove(en.getKey());
                return true;
            }
            return false;
        });
    }

    public static int size() {
        return STATES.size();
    }
}
