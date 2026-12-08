package com.animegacha.character.data;

import com.animegacha.util.JsonUtil;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

/** Cosmetic costume. Costs Soul Shards; may require bond / awakening. */
public record CostumeDefinition(String id, ResourceLocation texture, ResourceLocation model, int shardCost, int requiredBond, int requiredAwakening) {
    public static CostumeDefinition parse(JsonObject o, String ns) {
        return new CostumeDefinition(
                JsonUtil.str(o, "id", "default"),
                JsonUtil.rl(o, "texture", ns),
                JsonUtil.rl(o, "model", ns),
                JsonUtil.integer(o, "shard_cost", 0),
                JsonUtil.integer(o, "required_bond", 0),
                JsonUtil.integer(o, "required_awakening", 0));
    }
}
