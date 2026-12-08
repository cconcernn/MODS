package com.animegacha.player.skills;

import com.animegacha.util.JsonUtil;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Map;

/** One node of a class skill tree. */
public record SkillNode(String id, String type, ResourceLocation ability, Map<String, Double> bonuses,
                        ResourceLocation upgradeTarget, Map<String, Double> upgrade, int x, int y, int cost,
                        List<String> requires, int level, String rank, Map<String, Integer> statRequirements,
                        ResourceLocation companion, ResourceLocation quest, String icon) {

    public static SkillNode parse(JsonObject o, String ns) {
        return new SkillNode(
                JsonUtil.str(o, "id", "node"),
                JsonUtil.str(o, "type", "stat"),
                JsonUtil.rl(o, "ability", ns),
                JsonUtil.doubleMap(o, "bonuses"),
                JsonUtil.rl(o, "upgrade_target", ns),
                JsonUtil.doubleMap(o, "upgrade"),
                JsonUtil.integer(o, "x", 0),
                JsonUtil.integer(o, "y", 0),
                JsonUtil.integer(o, "cost", 1),
                JsonUtil.strings(o, "requires"),
                JsonUtil.integer(o, "level", 1),
                JsonUtil.str(o, "rank", "E"),
                JsonUtil.intMap(o, "stats"),
                JsonUtil.rl(o, "companion", ns),
                JsonUtil.rl(o, "quest", ns),
                JsonUtil.str(o, "icon", ""));
    }
}
