package com.animegacha.ability.registry;

import com.animegacha.AnimeGacha;
import com.animegacha.ability.AbilityType;
import com.animegacha.ability.effects.BuiltinAbilities;
import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registry of reusable ability behaviours. Addons can call {@link #register} during common setup to add new types;
 * abilities themselves are pure JSON data referencing a type id.
 */
public final class AbilityTypes {
    private static final Map<ResourceLocation, AbilityType> TYPES = new LinkedHashMap<>();

    private AbilityTypes() {}

    public static synchronized void register(ResourceLocation id, AbilityType type) {
        if (TYPES.containsKey(id)) throw new IllegalStateException("Duplicate ability type " + id);
        TYPES.put(id, type);
    }

    public static AbilityType get(ResourceLocation id) {
        return id == null ? null : TYPES.get(id);
    }

    public static Map<ResourceLocation, AbilityType> all() {
        return Collections.unmodifiableMap(TYPES);
    }

    public static void bootstrap() {
        if (!TYPES.isEmpty()) return;
        BuiltinAbilities.register((name, type) -> register(new ResourceLocation(AnimeGacha.MODID, name), type));
    }
}
