package com.animegacha.character.data;

import com.animegacha.util.JsonUtil;
import com.google.gson.JsonObject;

/** Base stats or per-level growth of a character. */
public record CharacterStats(double health, double attack, double defense, double speed, double magic, double knockbackResistance) {
    public static final CharacterStats DEFAULT_BASE = new CharacterStats(30, 5, 2, 0.3, 3, 0);
    public static final CharacterStats DEFAULT_GROWTH = new CharacterStats(1.5, 0.25, 0.1, 0, 0.15, 0);

    public static CharacterStats parse(JsonObject o, CharacterStats def) {
        if (o == null || o.size() == 0) return def;
        return new CharacterStats(
                JsonUtil.dbl(o, "health", def.health),
                JsonUtil.dbl(o, "attack", def.attack),
                JsonUtil.dbl(o, "defense", def.defense),
                JsonUtil.dbl(o, "speed", def.speed),
                JsonUtil.dbl(o, "magic", def.magic),
                JsonUtil.dbl(o, "knockback_resistance", def.knockbackResistance));
    }

    /** Stat at given level and awakening using bounded linear growth. */
    public static CharacterStats at(CharacterStats base, CharacterStats growth, int level, int awakening) {
        double l = Math.max(0, level - 1);
        double a = 1.0 + 0.08 * awakening;
        return new CharacterStats(
                (base.health + growth.health * l) * a,
                (base.attack + growth.attack * l) * a,
                Math.min(30, (base.defense + growth.defense * l) * a),
                base.speed + growth.speed * l,
                (base.magic + growth.magic * l) * a,
                Math.min(1.0, base.knockbackResistance + growth.knockbackResistance * l));
    }
}
