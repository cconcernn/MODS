package com.animegacha.quest;

import com.animegacha.util.JsonUtil;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.*;

/** Quest / trial loaded from {@code data/<ns>/gacha_quests/<id>.json}. */
public final class QuestDefinition {
    public record Objective(String type, String target, int count, int minHealth, boolean consume) {
        static Objective parse(JsonObject o) {
            return new Objective(JsonUtil.str(o, "type", "kill"), JsonUtil.str(o, "target", "any_hostile"),
                    Math.max(1, JsonUtil.integer(o, "count", 1)), JsonUtil.integer(o, "min_health", 0),
                    JsonUtil.bool(o, "consume", true));
        }
    }

    public record ItemReward(ResourceLocation item, int count) {}

    public final ResourceLocation id;
    public final String category;
    public final int order;
    // requirements
    public final int reqLevel;
    public final String reqRank;
    public final ResourceLocation reqQuest;
    public final ResourceLocation reqCharacter;
    public final int reqBond;
    public final String reqClass;
    // content
    public final List<Objective> objectives;
    // rewards
    public final long rewardExp;
    public final long rewardCrystals;
    public final int rewardSkillPoints;
    public final int rewardStatPoints;
    public final int rewardSeals;
    public final int rewardCharExp;
    public final Map<ResourceLocation, Integer> rewardShards;
    public final int rewardActiveShards;
    public final List<ItemReward> rewardItems;
    public final String rewardRank;
    public final int rewardBond;
    /** Rarities of a random starter character given as reward (e.g. [2, 3]); empty = none. */
    public final List<Integer> rewardRandomCharacter;
    public final boolean repeatable;
    public final int cooldownTicks;

    private QuestDefinition(ResourceLocation id, JsonObject o) {
        String ns = id.getNamespace();
        this.id = id;
        this.category = JsonUtil.str(o, "category", "story");
        this.order = JsonUtil.integer(o, "order", 100);
        JsonObject r = JsonUtil.obj(o, "requirements");
        this.reqLevel = JsonUtil.integer(r, "level", 0);
        this.reqRank = JsonUtil.str(r, "rank", "");
        this.reqQuest = JsonUtil.rl(r, "quest", ns);
        this.reqCharacter = JsonUtil.rl(r, "character", ns);
        this.reqBond = JsonUtil.integer(r, "bond", 0);
        this.reqClass = JsonUtil.str(r, "class", "");
        List<Objective> obj = new ArrayList<>();
        JsonUtil.arr(o, "objectives").forEach(e -> obj.add(Objective.parse(e.getAsJsonObject())));
        this.objectives = List.copyOf(obj);
        JsonObject w = JsonUtil.obj(o, "rewards");
        this.rewardExp = JsonUtil.lng(w, "exp", 0);
        this.rewardCrystals = JsonUtil.lng(w, "crystals", 0);
        this.rewardSkillPoints = JsonUtil.integer(w, "skill_points", 0);
        this.rewardStatPoints = JsonUtil.integer(w, "stat_points", 0);
        this.rewardSeals = JsonUtil.integer(w, "seals", 0);
        this.rewardCharExp = JsonUtil.integer(w, "character_exp", 0);
        Map<ResourceLocation, Integer> sh = new LinkedHashMap<>();
        JsonUtil.intMap(w, "shards").forEach((k, v) -> {
            ResourceLocation rl = JsonUtil.rl(k, ns);
            if (rl != null) sh.put(rl, v);
        });
        this.rewardShards = sh;
        this.rewardActiveShards = JsonUtil.integer(w, "active_shards", 0);
        List<ItemReward> items = new ArrayList<>();
        JsonUtil.arr(w, "items").forEach(e -> {
            JsonObject io = e.getAsJsonObject();
            ResourceLocation item = JsonUtil.rl(io, "item", "minecraft");
            if (item != null) items.add(new ItemReward(item, JsonUtil.integer(io, "count", 1)));
        });
        this.rewardItems = List.copyOf(items);
        this.rewardRank = JsonUtil.str(w, "rank", "");
        this.rewardBond = JsonUtil.integer(w, "bond", 0);
        List<Integer> rc = new ArrayList<>();
        JsonUtil.arr(w, "random_character").forEach(e -> rc.add(e.getAsInt()));
        this.rewardRandomCharacter = List.copyOf(rc);
        this.repeatable = JsonUtil.bool(o, "repeatable", false);
        this.cooldownTicks = JsonUtil.integer(o, "cooldown", 0);
    }

    public static QuestDefinition parse(ResourceLocation id, JsonObject o) {
        return new QuestDefinition(id, o);
    }

    public Component title() {
        return Component.translatable("quest." + id.getNamespace() + "." + id.getPath());
    }

    public Component description() {
        return Component.translatable("quest." + id.getNamespace() + "." + id.getPath() + ".desc");
    }
}
