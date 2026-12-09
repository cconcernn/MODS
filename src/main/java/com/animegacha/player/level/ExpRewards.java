package com.animegacha.player.level;

import com.animegacha.config.AGConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Experience value of creatures from ANY mod, derived from their real stats (health, armor, damage), boss tags and
 * configurable overrides; plus anti-farm diminishing returns per area.
 */
public final class ExpRewards {
    public static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("animegacha", "bosses"));
    public static final TagKey<EntityType<?>> FORGE_BOSSES = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("forge", "bosses"));
    public static final TagKey<EntityType<?>> ELITES = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("animegacha", "elites"));
    public static final TagKey<EntityType<?>> MINI_BOSSES = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("animegacha", "mini_bosses"));
    public static final TagKey<EntityType<?>> NO_REWARD = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("animegacha", "no_rewards"));
    public static final String SPAWNER_TAG = "animegacha_spawner";

    private static Map<ResourceLocation, Double> overrides;
    private static Object overridesSource;

    private record AreaKills(long windowStart, int count) {}

    private static final Map<UUID, Map<Long, AreaKills>> AREA = new ConcurrentHashMap<>();

    private ExpRewards() {}

    public static boolean isBoss(LivingEntity e) {
        return e instanceof WitherBoss || e instanceof EnderDragon || e.getType().is(BOSSES) || e.getType().is(FORGE_BOSSES);
    }

    /** Reward tier of a creature (crystals). Hostile creatures only, except tagged ones. */
    public enum Tier { NONE, NORMAL, ELITE, MINIBOSS, BOSS }

    public static Tier tier(LivingEntity e) {
        if (e.getType().is(NO_REWARD)) return Tier.NONE;
        if (isBoss(e)) return Tier.BOSS;
        boolean hostile = e instanceof Enemy;
        if (e.getType().is(MINI_BOSSES) || hostile && e.getMaxHealth() >= com.animegacha.config.AGConfig.MINIBOSS_HEALTH.get()) return Tier.MINIBOSS;
        if (e.getType().is(ELITES) || hostile && e.getMaxHealth() >= com.animegacha.config.AGConfig.ELITE_HEALTH.get()) return Tier.ELITE;
        return hostile ? Tier.NORMAL : Tier.NONE;
    }

    public static boolean isElite(LivingEntity e) {
        return tier(e).ordinal() >= Tier.ELITE.ordinal();
    }

    public static double override(EntityType<?> type) {
        Object src = AGConfig.ENTITY_EXP_OVERRIDES.get();
        if (overrides == null || overridesSource != src) {
            Map<ResourceLocation, Double> m = new HashMap<>();
            for (String s : AGConfig.ENTITY_EXP_OVERRIDES.get()) {
                String[] p = s.split("=");
                if (p.length != 2) continue;
                ResourceLocation rl = ResourceLocation.tryParse(p[0].trim());
                try {
                    if (rl != null) m.put(rl, Double.parseDouble(p[1].trim()));
                } catch (NumberFormatException ignored) {
                }
            }
            overrides = m;
            overridesSource = src;
        }
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(type);
        return key == null ? 1.0 : overrides.getOrDefault(key, 1.0);
    }

    /** Difficulty score used both for RPG exp and crystals. */
    public static double difficulty(LivingEntity e) {
        double hp = Math.max(1, e.getMaxHealth());
        double armor = e.getAttribute(Attributes.ARMOR) != null ? e.getAttributeValue(Attributes.ARMOR) : 0;
        double dmg = e.getAttribute(Attributes.ATTACK_DAMAGE) != null ? e.getAttributeValue(Attributes.ATTACK_DAMAGE) : 1;
        double score = Math.pow(hp / 20.0, 0.85) * (1 + armor / 25.0) * (1 + Math.min(dmg, 40) / 15.0);
        if (!(e instanceof Enemy)) score *= 0.25; // passive animals give little
        if (isBoss(e)) score *= 4;
        return score * override(e.getType());
    }

    public static long baseExp(LivingEntity e) {
        if (e.getType().is(NO_REWARD)) return 0;
        return Math.max(1, Math.round(8 * difficulty(e)));
    }

    /** Multiplier in [min,1] that decays when one player kills too much in the same 32x32 area in a time window. */
    public static double farmMultiplier(UUID player, LivingEntity victim, long gameTime) {
        double mult = 1.0;
        if (victim.getPersistentData().getBoolean(SPAWNER_TAG)) mult *= AGConfig.SPAWNER_MOB_MULTIPLIER.get();
        if (!AGConfig.ANTI_FARM_ENABLED.get() || isBoss(victim)) return mult;
        long area = (((long) (victim.blockPosition().getX() >> 5)) << 32) ^ ((victim.blockPosition().getZ() >> 5) & 0xffffffffL);
        Map<Long, AreaKills> map = AREA.computeIfAbsent(player, k -> new ConcurrentHashMap<>());
        int window = AGConfig.ANTI_FARM_WINDOW_TICKS.get();
        AreaKills k = map.get(area);
        if (k == null || gameTime - k.windowStart() > window) k = new AreaKills(gameTime, 0);
        k = new AreaKills(k.windowStart(), k.count() + 1);
        map.put(area, k);
        if (map.size() > 64) map.entrySet().removeIf(en -> gameTime - en.getValue().windowStart() > window);
        int limit = AGConfig.ANTI_FARM_KILLS_BEFORE_PENALTY.get();
        if (k.count() > limit) {
            double over = k.count() - limit;
            mult *= Math.max(AGConfig.ANTI_FARM_MIN_MULTIPLIER.get(), 1.0 / (1.0 + over * 0.1));
        }
        return mult;
    }

    public static void forget(UUID player) {
        AREA.remove(player);
    }
}
