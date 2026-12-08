package com.animegacha.player.skills;

import com.animegacha.ability.AbilityDefinition;
import com.animegacha.capability.PlayerData;
import com.animegacha.config.AGConfig;
import com.animegacha.data.AGData;
import com.animegacha.player.classes.ClassDefinition;
import net.minecraft.resources.ResourceLocation;

import java.util.*;

/** Which abilities a player can use, and the bonuses from skill trees / inherited passives. */
public final class PlayerAbilities {
    private PlayerAbilities() {}

    public static String nodeKey(ResourceLocation cls, String node) {
        return cls + "/" + node;
    }

    public static List<ClassDefinition> classes(PlayerData d) {
        List<ClassDefinition> l = new ArrayList<>();
        ClassDefinition a = AGData.CLASSES.get(d.primaryClass);
        ClassDefinition b = AGData.CLASSES.get(d.secondaryClass);
        if (a != null) l.add(a);
        if (b != null && b != a) l.add(b);
        return l;
    }

    /** All active abilities (skill tree + inherited) the player has learned. */
    public static Set<ResourceLocation> available(PlayerData d) {
        Set<ResourceLocation> out = new LinkedHashSet<>();
        for (ClassDefinition c : classes(d)) {
            for (SkillNode n : c.nodes) {
                if (n.ability() != null && d.unlockedNodes.contains(nodeKey(c.id, n.id()))) out.add(n.ability());
            }
        }
        out.addAll(d.learnedAbilities);
        out.removeIf(id -> {
            AbilityDefinition def = AGData.ABILITIES.get(id);
            return def == null || def.passive;
        });
        return out;
    }

    /** Sum of all numeric bonuses (class base, unlocked nodes, inherited passive abilities). Cached in player data. */
    public static Map<String, Double> bonuses(PlayerData d) {
        if (d.bonusCache != null) return d.bonusCache;
        Map<String, Double> out = new HashMap<>();
        if (AGConfig.PLAYER_STATS_ENABLED.get()) {
            for (ClassDefinition c : classes(d)) {
                c.baseBonuses.forEach((k, v) -> out.merge(k, v, Double::sum));
                for (SkillNode n : c.nodes) {
                    if (!d.unlockedNodes.contains(nodeKey(c.id, n.id()))) continue;
                    n.bonuses().forEach((k, v) -> out.merge(k, v, Double::sum));
                    if (n.ability() != null) {
                        AbilityDefinition def = AGData.ABILITIES.get(n.ability());
                        if (def != null && def.passive) def.bonuses.forEach((k, v) -> out.merge(k, v, Double::sum));
                    }
                }
            }
            for (ResourceLocation id : d.learnedAbilities) {
                AbilityDefinition def = AGData.ABILITIES.get(id);
                if (def != null && def.passive) def.bonuses.forEach((k, v) -> out.merge(k, v, Double::sum));
            }
        }
        d.bonusCache = out;
        return out;
    }

    public static double bonus(PlayerData d, String key) {
        return bonuses(d).getOrDefault(key, 0.0);
    }

    /** Product of upgrade multipliers from unlocked "upgrade" nodes for an ability (keys: damage, cooldown, cost, duration). */
    public static double upgrade(PlayerData d, ResourceLocation ability, String key) {
        double m = 1.0;
        for (ClassDefinition c : classes(d)) {
            for (SkillNode n : c.nodes) {
                if (ability.equals(n.upgradeTarget()) && d.unlockedNodes.contains(nodeKey(c.id, n.id()))) {
                    m *= n.upgrade().getOrDefault(key, 1.0);
                }
            }
        }
        return m;
    }
}
