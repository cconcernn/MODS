package com.animegacha.config;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

/**
 * Server-side (per world, synced to clients) gameplay configuration.
 * Located in <world>/serverconfig/animegacha-server.toml
 */
public final class AGConfig {
    public static final ForgeConfigSpec SPEC;

    // ---- General
    public static final ForgeConfigSpec.BooleanValue PLAYER_STATS_ENABLED;
    public static final ForgeConfigSpec.BooleanValue ALLOW_PVP;
    public static final ForgeConfigSpec.BooleanValue BLOCK_DESTRUCTION;
    public static final ForgeConfigSpec.DoubleValue PARTICLE_MULTIPLIER;
    public static final ForgeConfigSpec.BooleanValue COMPANION_CHAT;

    // ---- Player levels
    public static final ForgeConfigSpec.IntValue MAX_PLAYER_LEVEL;
    public static final ForgeConfigSpec.DoubleValue EXP_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue EXP_CURVE_BASE;
    public static final ForgeConfigSpec.DoubleValue EXP_CURVE_EXPONENT;
    public static final ForgeConfigSpec.IntValue STAT_POINTS_PER_LEVEL;
    public static final ForgeConfigSpec.IntValue SKILL_POINTS_PER_LEVEL;
    public static final ForgeConfigSpec.IntValue SKILL_POINTS_PER_RANK;
    public static final ForgeConfigSpec.IntValue CLASS_UNLOCK_LEVEL;
    public static final ForgeConfigSpec.IntValue STARTING_STAT_VALUE;
    public static final ForgeConfigSpec.IntValue MAX_STAT_VALUE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> ENTITY_EXP_OVERRIDES;

    // ---- Anti farm
    public static final ForgeConfigSpec.BooleanValue ANTI_FARM_ENABLED;
    public static final ForgeConfigSpec.IntValue ANTI_FARM_WINDOW_TICKS;
    public static final ForgeConfigSpec.IntValue ANTI_FARM_KILLS_BEFORE_PENALTY;
    public static final ForgeConfigSpec.DoubleValue ANTI_FARM_MIN_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue SPAWNER_MOB_MULTIPLIER;

    // ---- Attributes (compat)
    public static final ForgeConfigSpec.BooleanValue ATTR_HEALTH;
    public static final ForgeConfigSpec.BooleanValue ATTR_DAMAGE;
    public static final ForgeConfigSpec.BooleanValue ATTR_ATTACK_SPEED;
    public static final ForgeConfigSpec.BooleanValue ATTR_MOVE_SPEED;
    public static final ForgeConfigSpec.BooleanValue ATTR_ARMOR;
    public static final ForgeConfigSpec.BooleanValue ATTR_KNOCKBACK;
    public static final ForgeConfigSpec.DoubleValue MAX_HEALTH_BONUS;
    public static final ForgeConfigSpec.DoubleValue MAX_DAMAGE_BONUS;
    public static final ForgeConfigSpec.DoubleValue MAX_ATTACK_SPEED_BONUS;
    public static final ForgeConfigSpec.DoubleValue MAX_MOVE_SPEED_BONUS;
    public static final ForgeConfigSpec.DoubleValue MAX_ARMOR_BONUS;
    public static final ForgeConfigSpec.DoubleValue MAX_KNOCKBACK_BONUS;
    public static final ForgeConfigSpec.DoubleValue HEALTH_PER_VIT;
    public static final ForgeConfigSpec.DoubleValue DAMAGE_PER_STR;
    public static final ForgeConfigSpec.DoubleValue ATTACK_SPEED_PER_AGI;
    public static final ForgeConfigSpec.DoubleValue MOVE_SPEED_PER_AGI;
    public static final ForgeConfigSpec.DoubleValue ARMOR_PER_VIT;
    public static final ForgeConfigSpec.DoubleValue KNOCKBACK_PER_VIT;
    public static final ForgeConfigSpec.DoubleValue CRIT_PER_PER;
    public static final ForgeConfigSpec.DoubleValue MAX_CRIT_CHANCE;
    public static final ForgeConfigSpec.DoubleValue DODGE_PER_AGI;
    public static final ForgeConfigSpec.DoubleValue MAX_DODGE_CHANCE;
    public static final ForgeConfigSpec.DoubleValue MAGIC_PER_INT;
    public static final ForgeConfigSpec.DoubleValue MAX_MAGIC_BONUS;
    public static final ForgeConfigSpec.DoubleValue PHYS_ABILITY_PER_STR;
    public static final ForgeConfigSpec.DoubleValue LUCK_BONUS_PER_LUK;
    public static final ForgeConfigSpec.DoubleValue MAX_LUCK_BONUS;

    // ---- Resources
    public static final ForgeConfigSpec.DoubleValue BASE_MANA;
    public static final ForgeConfigSpec.DoubleValue MANA_PER_INT;
    public static final ForgeConfigSpec.DoubleValue MANA_REGEN;
    public static final ForgeConfigSpec.DoubleValue BASE_STAMINA;
    public static final ForgeConfigSpec.DoubleValue STAMINA_PER_VIT;
    public static final ForgeConfigSpec.DoubleValue STAMINA_REGEN;
    public static final ForgeConfigSpec.IntValue BASE_ABILITY_SLOTS;
    public static final ForgeConfigSpec.IntValue MAX_ABILITY_SLOTS;

    // ---- Gacha
    public static final ForgeConfigSpec.IntValue SINGLE_PULL_COST;
    public static final ForgeConfigSpec.IntValue TEN_PULL_COST;
    public static final ForgeConfigSpec.DoubleValue RATE_2;
    public static final ForgeConfigSpec.DoubleValue RATE_3;
    public static final ForgeConfigSpec.DoubleValue RATE_4;
    public static final ForgeConfigSpec.DoubleValue RATE_5;
    public static final ForgeConfigSpec.DoubleValue RATE_6;
    public static final ForgeConfigSpec.IntValue PITY_4;
    public static final ForgeConfigSpec.IntValue PITY_5;
    public static final ForgeConfigSpec.IntValue PITY_6;
    public static final ForgeConfigSpec.IntValue SEALS_PER_PULL;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> TARGET_SEAL_COST;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> DUPLICATE_SHARDS;
    public static final ForgeConfigSpec.IntValue HISTORY_SIZE;

    // ---- Crystal income
    public static final ForgeConfigSpec.DoubleValue CRYSTAL_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue CRYSTAL_KILL_CHANCE;
    public static final ForgeConfigSpec.IntValue CRYSTALS_PER_BOSS;
    public static final ForgeConfigSpec.IntValue CRYSTALS_PER_STRUCTURE;
    public static final ForgeConfigSpec.IntValue CRYSTALS_PER_DIMENSION;
    public static final ForgeConfigSpec.IntValue CRYSTALS_PER_ADVANCEMENT;
    public static final ForgeConfigSpec.IntValue CRYSTALS_PER_LEVEL;
    public static final ForgeConfigSpec.IntValue CRYSTALS_PER_RANK;
    public static final ForgeConfigSpec.IntValue STRUCTURE_CHECK_INTERVAL;

    // ---- Companions
    public static final ForgeConfigSpec.IntValue MAX_PARTY_SIZE;
    public static final ForgeConfigSpec.IntValue MAX_ACTIVE_COMPANIONS;
    public static final ForgeConfigSpec.IntValue MAX_CHARACTER_LEVEL;
    public static final ForgeConfigSpec.IntValue RECOVERY_TICKS;
    public static final ForgeConfigSpec.IntValue AI_ABILITY_INTERVAL;
    public static final ForgeConfigSpec.IntValue MAX_CLONES_PER_OWNER;
    public static final ForgeConfigSpec.DoubleValue TELEPORT_DISTANCE;
    public static final ForgeConfigSpec.DoubleValue COMPANION_DAMAGE_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue COMPANION_HEALTH_MULTIPLIER;

    // ---- Relationship
    public static final ForgeConfigSpec.BooleanValue BOND_ENABLED;
    public static final ForgeConfigSpec.DoubleValue BOND_MULTIPLIER;
    public static final ForgeConfigSpec.IntValue TALK_COOLDOWN;
    public static final ForgeConfigSpec.IntValue GIFTS_PER_DAY;

    // ---- Abilities
    public static final ForgeConfigSpec.DoubleValue ABILITY_DAMAGE_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue ABILITY_COOLDOWN_MULTIPLIER;
    public static final ForgeConfigSpec.IntValue GENJUTSU_MAX_PLAYER_TICKS;
    public static final ForgeConfigSpec.IntValue SKILL_RESET_CRYSTAL_COST;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("General settings").push("general");
        PLAYER_STATS_ENABLED = b.comment("Enable the player RPG progression (levels, stats, classes, attribute bonuses). Disabling keeps gacha and companions.")
                .define("playerStatsEnabled", true);
        ALLOW_PVP = b.comment("Allow abilities and companions to damage other players. Disabled by default.").define("allowPvp", false);
        BLOCK_DESTRUCTION = b.comment("Allow explosive abilities to break blocks. Disabled by default to protect bases, Create machines and storage.")
                .define("blockDestruction", false);
        PARTICLE_MULTIPLIER = b.comment("Multiplier for server-spawned ability particles (0 disables).").defineInRange("particleMultiplier", 1.0, 0.0, 4.0);
        COMPANION_CHAT = b.comment("Companions send short personality lines to their owner's chat.").define("companionChat", true);
        b.pop();

        b.comment("Player level & experience").push("player_level");
        MAX_PLAYER_LEVEL = b.defineInRange("maxLevel", 100, 1, 1000);
        EXP_MULTIPLIER = b.defineInRange("expMultiplier", 1.0, 0.0, 100.0);
        EXP_CURVE_BASE = b.comment("Exp to next level = curveBase * level^curveExponent + 70").defineInRange("curveBase", 30.0, 1.0, 10000.0);
        EXP_CURVE_EXPONENT = b.defineInRange("curveExponent", 1.45, 0.5, 4.0);
        STAT_POINTS_PER_LEVEL = b.defineInRange("statPointsPerLevel", 5, 0, 100);
        SKILL_POINTS_PER_LEVEL = b.defineInRange("skillPointsPerLevel", 1, 0, 100);
        SKILL_POINTS_PER_RANK = b.defineInRange("skillPointsPerRank", 3, 0, 100);
        CLASS_UNLOCK_LEVEL = b.defineInRange("classUnlockLevel", 10, 1, 1000);
        STARTING_STAT_VALUE = b.defineInRange("startingStatValue", 5, 0, 1000);
        MAX_STAT_VALUE = b.defineInRange("maxStatValue", 999, 1, 100000);
        ENTITY_EXP_OVERRIDES = b.comment("Per-entity experience multipliers for creatures from any mod, format 'modid:entity=multiplier'. Example: 'minecraft:warden=8'")
                .defineListAllowEmpty("entityExpOverrides", List.of("minecraft:warden=6", "minecraft:elder_guardian=5"), o -> o instanceof String s && s.contains("="));
        b.pop();

        b.comment("Protection against automatic mob farms").push("anti_farm");
        ANTI_FARM_ENABLED = b.define("enabled", true);
        ANTI_FARM_WINDOW_TICKS = b.defineInRange("windowTicks", 6000, 200, 72000);
        ANTI_FARM_KILLS_BEFORE_PENALTY = b.comment("Kills in the same area inside the window before rewards start to decrease").defineInRange("killsBeforePenalty", 40, 1, 10000);
        ANTI_FARM_MIN_MULTIPLIER = b.defineInRange("minMultiplier", 0.05, 0.0, 1.0);
        SPAWNER_MOB_MULTIPLIER = b.comment("Reward multiplier for mobs created by spawners").defineInRange("spawnerMultiplier", 0.25, 0.0, 1.0);
        b.pop();

        b.comment("Attribute bonuses. Anime Gacha only adds its own modifiers with fixed UUIDs; it never changes base values",
                "or touches modifiers of other mods. Disable any attribute here for compatibility with other RPG mods.").push("attributes");
        ATTR_HEALTH = b.define("enableHealthBonus", true);
        ATTR_DAMAGE = b.define("enableDamageBonus", true);
        ATTR_ATTACK_SPEED = b.define("enableAttackSpeedBonus", true);
        ATTR_MOVE_SPEED = b.define("enableMoveSpeedBonus", true);
        ATTR_ARMOR = b.define("enableArmorBonus", true);
        ATTR_KNOCKBACK = b.define("enableKnockbackResistanceBonus", true);
        MAX_HEALTH_BONUS = b.defineInRange("maxHealthBonus", 40.0, 0.0, 1024.0);
        MAX_DAMAGE_BONUS = b.defineInRange("maxDamageBonus", 12.0, 0.0, 1024.0);
        MAX_ATTACK_SPEED_BONUS = b.defineInRange("maxAttackSpeedBonus", 0.8, 0.0, 10.0);
        MAX_MOVE_SPEED_BONUS = b.comment("Multiplicative, 0.1 = +10%").defineInRange("maxMoveSpeedBonus", 0.12, 0.0, 1.0);
        MAX_ARMOR_BONUS = b.defineInRange("maxArmorBonus", 10.0, 0.0, 30.0);
        MAX_KNOCKBACK_BONUS = b.defineInRange("maxKnockbackResistanceBonus", 0.4, 0.0, 1.0);
        HEALTH_PER_VIT = b.comment("Initial gain per point, bonuses use diminishing returns toward the max").defineInRange("healthPerVit", 0.5, 0.0, 100.0);
        DAMAGE_PER_STR = b.defineInRange("damagePerStr", 0.12, 0.0, 100.0);
        ATTACK_SPEED_PER_AGI = b.defineInRange("attackSpeedPerAgi", 0.01, 0.0, 10.0);
        MOVE_SPEED_PER_AGI = b.defineInRange("moveSpeedPerAgi", 0.0015, 0.0, 1.0);
        ARMOR_PER_VIT = b.defineInRange("armorPerVit", 0.1, 0.0, 10.0);
        KNOCKBACK_PER_VIT = b.defineInRange("knockbackPerVit", 0.004, 0.0, 1.0);
        CRIT_PER_PER = b.defineInRange("critChancePerPer", 0.004, 0.0, 1.0);
        MAX_CRIT_CHANCE = b.defineInRange("maxCritChance", 0.4, 0.0, 1.0);
        DODGE_PER_AGI = b.defineInRange("dodgePerAgi", 0.002, 0.0, 1.0);
        MAX_DODGE_CHANCE = b.defineInRange("maxDodgeChance", 0.2, 0.0, 0.9);
        MAGIC_PER_INT = b.defineInRange("magicDamagePerInt", 0.015, 0.0, 10.0);
        MAX_MAGIC_BONUS = b.defineInRange("maxMagicDamageBonus", 2.0, 0.0, 100.0);
        PHYS_ABILITY_PER_STR = b.defineInRange("physicalAbilityDamagePerStr", 0.012, 0.0, 10.0);
        LUCK_BONUS_PER_LUK = b.defineInRange("luckBonusPerLuk", 0.006, 0.0, 1.0);
        MAX_LUCK_BONUS = b.defineInRange("maxLuckBonus", 0.5, 0.0, 10.0);
        b.pop();

        b.comment("Mana & stamina. Stamina never affects normal movement.").push("resources");
        BASE_MANA = b.defineInRange("baseMana", 50.0, 0.0, 100000.0);
        MANA_PER_INT = b.defineInRange("manaPerInt", 3.0, 0.0, 1000.0);
        MANA_REGEN = b.comment("Mana per second").defineInRange("manaRegen", 1.5, 0.0, 1000.0);
        BASE_STAMINA = b.defineInRange("baseStamina", 100.0, 0.0, 100000.0);
        STAMINA_PER_VIT = b.defineInRange("staminaPerVit", 2.0, 0.0, 1000.0);
        STAMINA_REGEN = b.comment("Stamina per second").defineInRange("staminaRegen", 6.0, 0.0, 1000.0);
        BASE_ABILITY_SLOTS = b.defineInRange("baseAbilitySlots", 4, 1, 6);
        MAX_ABILITY_SLOTS = b.defineInRange("maxAbilitySlots", 6, 1, 6);
        b.pop();

        b.comment("Gacha. Rates are weights for a full pool; they are renormalised over rarities that exist in a banner.").push("gacha");
        SINGLE_PULL_COST = b.defineInRange("singlePullCost", 160, 0, 1000000);
        TEN_PULL_COST = b.defineInRange("tenPullCost", 1600, 0, 10000000);
        RATE_2 = b.defineInRange("rate2Star", 40.0, 0.0, 100.0);
        RATE_3 = b.defineInRange("rate3Star", 35.0, 0.0, 100.0);
        RATE_4 = b.defineInRange("rate4Star", 19.0, 0.0, 100.0);
        RATE_5 = b.defineInRange("rate5Star", 5.0, 0.0, 100.0);
        RATE_6 = b.defineInRange("rate6Star", 1.0, 0.0, 100.0);
        PITY_4 = b.comment("Guarantee at least 4 stars on this pull number").defineInRange("pity4Star", 10, 1, 10000);
        PITY_5 = b.defineInRange("pity5Star", 80, 1, 10000);
        PITY_6 = b.defineInRange("pity6Star", 160, 1, 10000);
        SEALS_PER_PULL = b.comment("Astral Seals earned per pull; seals buy a chosen target character without randomness").defineInRange("sealsPerPull", 1, 0, 1000);
        TARGET_SEAL_COST = b.comment("Seal cost for rarity 2..6").defineList("targetSealCost", List.of(20, 35, 60, 110, 180), o -> o instanceof Integer);
        DUPLICATE_SHARDS = b.comment("Soul Shards for a duplicate of rarity 2..6").defineList("duplicateShards", List.of(5, 8, 10, 15, 20), o -> o instanceof Integer);
        HISTORY_SIZE = b.defineInRange("historySize", 60, 0, 1000);
        b.pop();

        b.comment("Astral Crystal income").push("crystals");
        CRYSTAL_MULTIPLIER = b.defineInRange("multiplier", 1.0, 0.0, 100.0);
        CRYSTAL_KILL_CHANCE = b.comment("Chance that a hostile kill gives crystals").defineInRange("killChance", 0.35, 0.0, 1.0);
        CRYSTALS_PER_BOSS = b.defineInRange("perBoss", 320, 0, 100000);
        CRYSTALS_PER_STRUCTURE = b.defineInRange("perNewStructure", 40, 0, 100000);
        CRYSTALS_PER_DIMENSION = b.defineInRange("perNewDimension", 320, 0, 100000);
        CRYSTALS_PER_ADVANCEMENT = b.defineInRange("perAdvancement", 15, 0, 100000);
        CRYSTALS_PER_LEVEL = b.defineInRange("perPlayerLevel", 40, 0, 100000);
        CRYSTALS_PER_RANK = b.defineInRange("perRankUp", 800, 0, 100000);
        STRUCTURE_CHECK_INTERVAL = b.comment("Ticks between structure discovery checks per player").defineInRange("structureCheckInterval", 100, 20, 2400);
        b.pop();

        b.comment("Companions").push("companions");
        MAX_PARTY_SIZE = b.defineInRange("maxPartySize", 4, 1, 12);
        MAX_ACTIVE_COMPANIONS = b.defineInRange("maxActiveCompanions", 2, 0, 8);
        MAX_CHARACTER_LEVEL = b.defineInRange("maxCharacterLevel", 100, 1, 1000);
        RECOVERY_TICKS = b.comment("Time a defeated companion needs to recover").defineInRange("recoveryTicks", 6000, 0, 1000000);
        AI_ABILITY_INTERVAL = b.comment("Minimum ticks between companion ability attempts").defineInRange("aiAbilityInterval", 30, 5, 1200);
        MAX_CLONES_PER_OWNER = b.defineInRange("maxClonesPerOwner", 2, 0, 8);
        TELEPORT_DISTANCE = b.defineInRange("teleportDistance", 16.0, 6.0, 128.0);
        COMPANION_DAMAGE_MULTIPLIER = b.defineInRange("damageMultiplier", 1.0, 0.0, 100.0);
        COMPANION_HEALTH_MULTIPLIER = b.defineInRange("healthMultiplier", 1.0, 0.01, 100.0);
        b.pop();

        b.comment("Relationship system").push("bond");
        BOND_ENABLED = b.define("enabled", true);
        BOND_MULTIPLIER = b.defineInRange("multiplier", 1.0, 0.0, 100.0);
        TALK_COOLDOWN = b.defineInRange("talkCooldownTicks", 2400, 0, 1000000);
        GIFTS_PER_DAY = b.defineInRange("giftsPerDay", 3, 0, 100);
        b.pop();

        b.comment("Abilities").push("abilities");
        ABILITY_DAMAGE_MULTIPLIER = b.defineInRange("damageMultiplier", 1.0, 0.0, 100.0);
        ABILITY_COOLDOWN_MULTIPLIER = b.defineInRange("cooldownMultiplier", 1.0, 0.05, 100.0);
        GENJUTSU_MAX_PLAYER_TICKS = b.comment("Maximum genjutsu duration on players (only light slowness/nausea, never a full lock)").defineInRange("genjutsuMaxPlayerTicks", 40, 0, 200);
        SKILL_RESET_CRYSTAL_COST = b.comment("Crystal cost of a skill tree reset when no Reset Scroll is in inventory").defineInRange("skillResetCrystalCost", 480, 0, 1000000);
        b.pop();

        SPEC = b.build();
    }

    private AGConfig() {}

    public static int targetSealCost(int rarity) {
        return listValue(TARGET_SEAL_COST.get(), rarity, 180);
    }

    public static int duplicateShards(int rarity) {
        return listValue(DUPLICATE_SHARDS.get(), rarity, 10);
    }

    private static int listValue(List<? extends Integer> list, int rarity, int fallback) {
        int idx = rarity - 2;
        if (idx < 0) idx = 0;
        if (list.isEmpty()) return fallback;
        if (idx >= list.size()) idx = list.size() - 1;
        return list.get(idx);
    }

    public static double rateFor(int rarity) {
        return switch (rarity) {
            case 2 -> RATE_2.get();
            case 3 -> RATE_3.get();
            case 4 -> RATE_4.get();
            case 5 -> RATE_5.get();
            case 6 -> RATE_6.get();
            default -> 0;
        };
    }
}
