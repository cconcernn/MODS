package com.animegacha.ability;

import com.animegacha.util.JsonUtil;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;

/**
 * Data-driven ability. Loaded from {@code data/<ns>/gacha_abilities/<id>.json}.
 * The {@code type} selects a reusable Java effect implementation from {@link com.animegacha.ability.registry.AbilityTypes};
 * every number here is tunable without code.
 */
public final class AbilityDefinition {
    public final ResourceLocation id;
    public final ResourceLocation type;
    public final String category; // physical | magic | support
    public final double manaCost;
    public final double staminaCost;
    public final int cooldown;
    public final int requiredLevel;
    public final double damage;
    public final double range;
    public final double radius;
    public final int duration;
    public final int amplifier;
    public final int count;
    public final double speed;
    public final String particle;
    public final int color;
    public final ResourceLocation sound;
    public final String animation;
    public final boolean affectsAllies;
    public final boolean ultimate;
    public final boolean passive;
    public final String icon;
    public final int iconColor;
    public final Map<String, Double> bonuses;
    public final JsonObject params;

    private AbilityDefinition(ResourceLocation id, JsonObject o) {
        String ns = id.getNamespace();
        this.id = id;
        this.type = JsonUtil.rl(o, "type", "animegacha");
        this.category = JsonUtil.str(o, "category", "physical");
        this.manaCost = JsonUtil.dbl(o, "mana", 0);
        this.staminaCost = JsonUtil.dbl(o, "stamina", 0);
        this.cooldown = JsonUtil.integer(o, "cooldown", 100);
        this.requiredLevel = JsonUtil.integer(o, "required_level", 1);
        this.damage = JsonUtil.dbl(o, "damage", 0);
        this.range = JsonUtil.dbl(o, "range", 4);
        this.radius = JsonUtil.dbl(o, "radius", 2);
        this.duration = JsonUtil.integer(o, "duration", 0);
        this.amplifier = JsonUtil.integer(o, "amplifier", 0);
        this.count = JsonUtil.integer(o, "count", 1);
        this.speed = JsonUtil.dbl(o, "speed", 1.2);
        this.particle = JsonUtil.str(o, "particle", "minecraft:crit");
        this.color = JsonUtil.color(o, "color", 0xB28CFF);
        this.sound = JsonUtil.rl(o, "sound", "minecraft");
        this.animation = JsonUtil.str(o, "animation", "ability");
        this.affectsAllies = JsonUtil.bool(o, "affects_allies", false);
        this.ultimate = JsonUtil.bool(o, "ultimate", false);
        this.passive = JsonUtil.bool(o, "passive", false) || "animegacha:passive".equals(type == null ? "" : type.toString());
        this.icon = JsonUtil.str(o, "icon", "?");
        this.iconColor = JsonUtil.color(o, "icon_color", color);
        this.bonuses = JsonUtil.doubleMap(o, "bonuses");
        this.params = JsonUtil.obj(o, "params");
    }

    public static AbilityDefinition parse(ResourceLocation id, JsonObject o) {
        return new AbilityDefinition(id, o);
    }

    public boolean isMagic() {
        return "magic".equals(category);
    }

    public Component name() {
        return Component.translatable("ability." + id.getNamespace() + "." + id.getPath());
    }

    public Component description() {
        return Component.translatable("ability." + id.getNamespace() + "." + id.getPath() + ".desc");
    }

    public double param(String key, double def) {
        return JsonUtil.dbl(params, key, def);
    }

    public String paramStr(String key, String def) {
        return JsonUtil.str(params, key, def);
    }
}
