package com.animegacha.character.data;

import com.animegacha.util.JsonUtil;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Map;

/** A transformation / form of a character (e.g. Chainsaw Man hybrid form). */
public record FormDefinition(String id, ResourceLocation model, ResourceLocation texture, int durationTicks, int cooldownTicks,
                             Map<String, Double> statMultipliers, List<ResourceLocation> abilities, int requiredAwakening,
                             String particle, int auraColor, String animationSuffix, boolean finalForm) {

    public static FormDefinition parse(JsonObject o, String ns) {
        return new FormDefinition(
                JsonUtil.str(o, "id", "base"),
                JsonUtil.rl(o, "model", ns),
                JsonUtil.rl(o, "texture", ns),
                JsonUtil.integer(o, "duration", 0),
                JsonUtil.integer(o, "cooldown", 0),
                JsonUtil.doubleMap(o, "stat_multipliers"),
                JsonUtil.ids(o, "abilities", ns),
                JsonUtil.integer(o, "required_awakening", 0),
                JsonUtil.str(o, "particle", ""),
                JsonUtil.color(o, "aura_color", 0xFFFFFF),
                JsonUtil.str(o, "animation_suffix", ""),
                JsonUtil.bool(o, "final", false));
    }

    public double mult(String stat) {
        return statMultipliers.getOrDefault(stat, 1.0);
    }

    public boolean isBase() {
        return "base".equals(id);
    }
}
