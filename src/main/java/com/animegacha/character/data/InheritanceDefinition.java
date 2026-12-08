package com.animegacha.character.data;

import com.animegacha.util.JsonUtil;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

/** An ability the player can learn from a character, plus conditions. */
public record InheritanceDefinition(ResourceLocation ability, int bond, int characterLevel, int playerLevel, String rank,
                                    ResourceLocation quest, int awakening, String stat, int statValue) {
    public static InheritanceDefinition parse(JsonObject o, String ns) {
        return new InheritanceDefinition(
                JsonUtil.rl(o, "ability", ns),
                JsonUtil.integer(o, "bond", 0),
                JsonUtil.integer(o, "character_level", 1),
                JsonUtil.integer(o, "player_level", 1),
                JsonUtil.str(o, "rank", "E"),
                JsonUtil.rl(o, "quest", ns),
                JsonUtil.integer(o, "awakening", 0),
                JsonUtil.str(o, "stat", ""),
                JsonUtil.integer(o, "stat_value", 0));
    }
}
