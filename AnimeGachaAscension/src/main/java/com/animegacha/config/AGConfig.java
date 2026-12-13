package com.animegacha.config;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;
import java.util.Map;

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

    // ---- Companion work (jobs given from chat)
    public static final ForgeConfigSpec.BooleanValue WORK_ENABLED;
    public static final ForgeConfigSpec.BooleanValue WORK_BREAK_BLOCKS;
    public static final ForgeConfigSpec.BooleanValue WORK_HUNTING;
    public static final ForgeConfigSpec.IntValue WORK_RADIUS;
    public static final ForgeConfigSpec.IntValue WORK_MAX_ACTIONS;
    public static final ForgeConfigSpec.IntValue WORK_MAX_SECONDS;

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
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> TIER_REWARDS;
    public static final ForgeConfigSpec.IntValue CONFIG_VERSION;

    // ---- Crystal income
    public static final ForgeConfigSpec.DoubleValue CRYSTAL_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue CRYSTAL_KILL_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> CRYSTALS_KILL;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> CRYSTALS_ELITE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> CRYSTALS_MINIBOSS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> CRYSTALS_BOSS;
    public static final ForgeConfigSpec.DoubleValue ELITE_HEALTH;
    public static final ForgeConfigSpec.DoubleValue MINIBOSS_HEALTH;
    public static final ForgeConfigSpec.IntValue DAILY_KILL_CRYSTAL_CAP;
    public static final ForgeConfigSpec.IntValue BOSS_REWARD_COOLDOWN;
    public static final ForgeConfigSpec.BooleanValue SPAWNER_CRYSTALS;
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

    // ---- Progression gates (1.1.0)
    public static final ForgeConfigSpec.EnumValue<RankLockMode> RANK_LOCK_MODE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> RANK_FOR_RARITY;
    public static final ForgeConfigSpec.ConfigValue<String> FORM_RANK;
    public static final ForgeConfigSpec.ConfigValue<String> SUPREME_ABILITY_RANK;
    public static final ForgeConfigSpec.ConfigValue<String> FINAL_FORM_RANK;
    public static final ForgeConfigSpec.BooleanValue TEAM_COST_ENABLED;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> TEAM_COST;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> TEAM_CAPACITY;
    public static final ForgeConfigSpec.BooleanValue STAGES_ENABLED;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> STAGE_RANK;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> STAGE_TRIAL_KILLS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> STAGE_STONES;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Double>> RARITY_STAT_SCALE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Double>> RARITY_EXP_FACTOR;
    public static final ForgeConfigSpec.BooleanValue ABILITY_LEVEL_UNLOCKS;

    public enum RankLockMode { LOCK, SEAL, OFF }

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

        b.comment("Gacha. Rates are the real probabilities of each rarity on every banner (they are NOT shifted towards",
                "higher rarities when a banner has no characters of some rarity: such a result comes from the banner's fill pool",
                "(the standard banner) or, if no character of that rarity exists at all, from tierRewards).").push("gacha");
        SINGLE_PULL_COST = b.defineInRange("singlePullCost", 160, 0, 1000000);
        TEN_PULL_COST = b.defineInRange("tenPullCost", 1600, 0, 10000000);
        RATE_2 = b.comment("Percent chance per pull (all five are normalised to 100%)").defineInRange("rate2Star", 50.0, 0.0, 100.0);
        RATE_3 = b.defineInRange("rate3Star", 32.0, 0.0, 100.0);
        RATE_4 = b.defineInRange("rate4Star", 15.0, 0.0, 100.0);
        RATE_5 = b.defineInRange("rate5Star", 2.7, 0.0, 100.0);
        RATE_6 = b.defineInRange("rate6Star", 0.3, 0.0, 100.0);
        PITY_4 = b.comment("At the latest on this pull without a 4-star or better result, a 4-star or better is guaranteed").defineInRange("pity4Star", 10, 1, 10000);
        PITY_5 = b.comment("Same for 5-star or better").defineInRange("pity5Star", 80, 1, 10000);
        PITY_6 = b.comment("Same for 6-star. The three counters are independent; a higher result also resets the lower counters").defineInRange("pity6Star", 200, 1, 10000);
        SEALS_PER_PULL = b.comment("Astral Seals earned per pull; seals buy a chosen target character without randomness").defineInRange("sealsPerPull", 1, 0, 1000);
        TARGET_SEAL_COST = b.comment("Seal cost to obtain a chosen character of rarity 2..6 (1 seal per pull = a guaranteed specific character after this many pulls)")
                .defineList("targetSealCost", List.of(10, 25, 50, 120, 250), o -> o instanceof Integer);
        DUPLICATE_SHARDS = b.comment("Soul Shards for a duplicate of rarity 2..6").defineList("duplicateShards", List.of(5, 8, 10, 15, 20), o -> o instanceof Integer);
        HISTORY_SIZE = b.defineInRange("historySize", 60, 0, 1000);
        TIER_REWARDS = b.comment("Rewards for a rolled rarity when no character of that rarity exists in the banner or the standard pool.",
                        "Format 'rarity=item*count'; several entries per rarity are all given")
                .defineListAllowEmpty("tierRewards", List.of("2=animegacha:character_exp_book*2", "3=animegacha:character_exp_book*4", "3=animegacha:ascension_stone*1",
                        "4=animegacha:greater_character_exp_book*1", "4=animegacha:ascension_stone*3", "5=animegacha:greater_character_exp_book*3",
                        "5=animegacha:ascension_stone*8", "6=animegacha:greater_character_exp_book*6", "6=animegacha:ascension_stone*16"), o -> o instanceof String s && s.contains("="));
        CONFIG_VERSION = b.comment("Internal: used to update old default values when the mod is updated. Do not change.").defineInRange("configVersion", 1, 0, 1000);
        b.pop();

        b.comment("Astral Crystal income").push("crystals");
        CRYSTAL_MULTIPLIER = b.defineInRange("multiplier", 1.0, 0.0, 100.0);
        CRYSTAL_KILL_CHANCE = b.comment("Chance that a normal hostile kill gives crystals").defineInRange("killChance", 1.0, 0.0, 1.0);
        CRYSTALS_KILL = b.comment("[min, max] crystals for a normal hostile mob").defineList("normalMob", List.of(1, 3), o -> o instanceof Integer);
        CRYSTALS_ELITE = b.comment("[min, max] for an elite enemy (max health >= eliteHealth or tag animegacha:elites)").defineList("eliteMob", List.of(5, 15), o -> o instanceof Integer);
        CRYSTALS_MINIBOSS = b.comment("[min, max] for a mini-boss (max health >= miniBossHealth or tag animegacha:mini_bosses)").defineList("miniBoss", List.of(30, 80), o -> o instanceof Integer);
        CRYSTALS_BOSS = b.comment("[min, max] for a boss (forge:bosses / animegacha:bosses tag, Wither, Ender Dragon)").defineList("boss", List.of(100, 300), o -> o instanceof Integer);
        ELITE_HEALTH = b.defineInRange("eliteHealth", 40.0, 1.0, 100000.0);
        MINIBOSS_HEALTH = b.defineInRange("miniBossHealth", 150.0, 1.0, 100000.0);
        DAILY_KILL_CRYSTAL_CAP = b.comment("Max crystals per player per in-game day from normal and elite kills (0 = no cap). Protects against AFK farms")
                .defineInRange("dailyKillCap", 300, 0, 1000000);
        BOSS_REWARD_COOLDOWN = b.comment("Ticks before the same boss type gives crystals again to the same player (stops wither/dragon farms)")
                .defineInRange("bossRewardCooldown", 24000, 0, 10000000);
        SPAWNER_CRYSTALS = b.comment("Whether mobs from spawners give crystals at all").define("spawnerMobsGiveCrystals", false);
        CRYSTALS_PER_BOSS = b.comment("Unused since 1.1.0 (see 'boss'); kept so old config files stay valid").defineInRange("perBoss", 320, 0, 100000);
        CRYSTALS_PER_STRUCTURE = b.comment("First discovery of a structure type; repeated discoveries of known types give a quarter").defineInRange("perNewStructure", 30, 0, 100000);
        CRYSTALS_PER_DIMENSION = b.comment("First visit of each dimension (one time)").defineInRange("perNewDimension", 200, 0, 100000);
        CRYSTALS_PER_ADVANCEMENT = b.defineInRange("perAdvancement", 10, 0, 100000);
        CRYSTALS_PER_LEVEL = b.defineInRange("perPlayerLevel", 25, 0, 100000);
        CRYSTALS_PER_RANK = b.defineInRange("perRankUp", 300, 0, 100000);
        STRUCTURE_CHECK_INTERVAL = b.comment("Ticks between structure discovery checks per player").defineInRange("structureCheckInterval", 100, 20, 2400);
        b.pop();

        b.comment("Companions").push("companions");
        MAX_PARTY_SIZE = b.defineInRange("maxPartySize", 4, 1, 12);
        MAX_ACTIVE_COMPANIONS = b.comment("Hard limit of physically summoned companions per player (performance). Team capacity below applies too")
                .defineInRange("maxActiveCompanions", 3, 0, 8);
        MAX_CHARACTER_LEVEL = b.defineInRange("maxCharacterLevel", 100, 1, 1000);
        RECOVERY_TICKS = b.comment("Time a defeated companion needs to recover").defineInRange("recoveryTicks", 6000, 0, 1000000);
        AI_ABILITY_INTERVAL = b.comment("Minimum ticks between companion ability attempts").defineInRange("aiAbilityInterval", 30, 5, 1200);
        MAX_CLONES_PER_OWNER = b.defineInRange("maxClonesPerOwner", 2, 0, 8);
        TELEPORT_DISTANCE = b.defineInRange("teleportDistance", 16.0, 6.0, 128.0);
        COMPANION_DAMAGE_MULTIPLIER = b.defineInRange("damageMultiplier", 1.0, 0.0, 100.0);
        COMPANION_HEALTH_MULTIPLIER = b.defineInRange("healthMultiplier", 1.0, 0.01, 100.0);
        b.pop();

        b.comment("Jobs companions do when asked in chat (mine, harvest, find food, chop wood)").push("companion_work");
        WORK_ENABLED = b.define("enabled", true);
        WORK_BREAK_BLOCKS = b.comment("Allow companions to break blocks for jobs (ores, ripe crops, natural tree logs).",
                "Every break fires Forge's BlockEvent.BreakEvent with a fake player, so claim/protection mods can deny it.").define("breakBlocks", true);
        WORK_HUNTING = b.comment("Allow hunting adult, unnamed, unleashed cows/pigs/chickens/sheep/rabbits for food (always leaves at least 2 of a kind nearby)")
                .define("hunting", true);
        WORK_RADIUS = b.comment("Search radius around the companion (vertical range is half of it)").defineInRange("radius", 16, 4, 48);
        WORK_MAX_ACTIONS = b.comment("Blocks/animals/items handled per job before the companion comes back").defineInRange("maxActionsPerJob", 32, 1, 512);
        WORK_MAX_SECONDS = b.comment("A job ends after this time").defineInRange("maxSecondsPerJob", 300, 10, 3600);
        b.pop();

        b.comment("Progression gates: what the owner's rank allows, team capacity, character stages").push("progression");
        RANK_LOCK_MODE = b.comment("LOCK: characters above the owner's rank stay in the collection but cannot be summoned.",
                "SEAL: they can be summoned but fight with the stats of the highest rarity the rank allows and without forms/ultimate.",
                "OFF: no rank requirements.").defineEnum("rankLockMode", RankLockMode.LOCK);
        RANK_FOR_RARITY = b.comment("Owner rank needed to use characters of rarity 2..6").defineList("rankForRarity", List.of("E", "D", "C", "B", "A"), o -> o instanceof String);
        FORM_RANK = b.comment("Owner rank needed for transformations (advanced forms)").define("transformationRank", "S");
        SUPREME_ABILITY_RANK = b.comment("Owner rank needed for the ultimate abilities of 6-star characters (highest abilities)").define("supremeAbilityRank", "SS");
        FINAL_FORM_RANK = b.comment("Owner rank needed for forms marked as final (\"final\": true)").define("finalFormRank", "SSS");
        TEAM_COST_ENABLED = b.comment("Team capacity: each summoned character costs points by rarity, capacity grows with rank").define("teamCostEnabled", true);
        TEAM_COST = b.comment("Team cost of rarity 2..6").defineList("teamCost", List.of(1, 2, 3, 4, 6), o -> o instanceof Integer);
        TEAM_CAPACITY = b.comment("Team capacity for ranks E, D, C, B, A, S, SS, SSS").defineList("teamCapacity", List.of(3, 4, 5, 8, 10, 12, 14, 16), o -> o instanceof Integer);
        STAGES_ENABLED = b.comment("Character stages: level caps 20/40/60/80/100; breaking a cap needs Ascension Stones, owner rank and a trial").define("stagesEnabled", true);
        STAGE_RANK = b.comment("Owner rank needed to enter stage 2..5 (levels 21-40, 41-60, 61-80, 81-100)").defineList("stageRank", List.of("D", "C", "B", "A"), o -> o instanceof String);
        STAGE_TRIAL_KILLS = b.comment("Trial: enemies the character must defeat while at its level cap, for stage 2..5").defineList("stageTrialKills", List.of(10, 25, 45, 70), o -> o instanceof Integer);
        STAGE_STONES = b.comment("Ascension Stones per stage step for rarity 2..6 (multiplied by the stage number 1..4)").defineList("stageStones", List.of(1, 2, 3, 4, 6), o -> o instanceof Integer);
        RARITY_STAT_SCALE = b.comment("Extra multiplier on companion health and damage for rarity 2..6 (tuning; 1.0 = the values from the character files)")
                .defineList("rarityStatScale", List.of(1.0, 1.0, 1.0, 1.0, 1.0), o -> o instanceof Double);
        RARITY_EXP_FACTOR = b.comment("Character exp needed per level for rarity 2..6 (low rarities level up cheaper)").defineList("rarityExpFactor", List.of(0.6, 0.8, 1.0, 1.25, 1.5), o -> o instanceof Double);
        ABILITY_LEVEL_UNLOCKS = b.comment("Abilities unlock with character level (10: 1st active, 20: passive, 40: 2nd active, 60: ultimate, 80: form, ...)").define("abilityLevelUnlocks", true);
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

    public static int listIndexValue(List<? extends Integer> list, int index, int fallback) {
        if (list.isEmpty()) return fallback;
        return list.get(Math.max(0, Math.min(list.size() - 1, index)));
    }

    public static int teamCost(int rarity) {
        return listValue(TEAM_COST.get(), rarity, rarity);
    }

    public static int teamCapacity(com.animegacha.player.rank.Rank rank) {
        return listIndexValue(TEAM_CAPACITY.get(), rank.ordinal(), 4);
    }

    public static com.animegacha.player.rank.Rank rankForRarity(int rarity) {
        List<? extends String> l = RANK_FOR_RARITY.get();
        if (l.isEmpty()) return com.animegacha.player.rank.Rank.E;
        return com.animegacha.player.rank.Rank.byName(l.get(Math.max(0, Math.min(l.size() - 1, rarity - 2))));
    }

    public static com.animegacha.player.rank.Rank stageRank(int stage) {
        List<? extends String> l = STAGE_RANK.get();
        if (l.isEmpty() || stage <= 0) return com.animegacha.player.rank.Rank.E;
        return com.animegacha.player.rank.Rank.byName(l.get(Math.min(l.size() - 1, stage - 1)));
    }

    public static int stageTrialKills(int stage) {
        return stage <= 0 ? 0 : listIndexValue(STAGE_TRIAL_KILLS.get(), stage - 1, 10);
    }

    public static int stageStones(int rarity, int stage) {
        return listValue(STAGE_STONES.get(), rarity, 2) * Math.max(1, stage);
    }

    public static double rarityStatScale(int rarity) {
        List<? extends Double> l = RARITY_STAT_SCALE.get();
        return l.isEmpty() ? 1.0 : l.get(Math.max(0, Math.min(l.size() - 1, rarity - 2)));
    }

    public static double rarityExpFactor(int rarity) {
        List<? extends Double> l = RARITY_EXP_FACTOR.get();
        return l.isEmpty() ? 1.0 : l.get(Math.max(0, Math.min(l.size() - 1, rarity - 2)));
    }

    /** Random value in a [min, max] config pair. */
    public static int range(List<? extends Integer> l, net.minecraft.util.RandomSource r) {
        if (l.isEmpty()) return 0;
        int a = l.get(0), b = l.size() > 1 ? l.get(1) : a;
        if (b < a) { int t = a; a = b; b = t; }
        return a + r.nextInt(b - a + 1);
    }

    /**
     * Updates values that were still the OLD defaults in a world's config file created by 1.0.0 (only those: anything the
     * server owner changed is kept). Called when the server config loads.
     */
    /**
     * Config values whose 1.0.0 default changed in 1.1.0. Only entries that still hold the OLD default are updated, so
     * admin-customised values are kept. Paths are TOML paths in animegacha-server.toml.
     */
    private static Map<String, Object[]> migrations() {
        Map<String, Object[]> m = new java.util.LinkedHashMap<>();
        m.put("gacha.rate2Star", new Object[]{40.0, 50.0});
        m.put("gacha.rate3Star", new Object[]{35.0, 32.0});
        m.put("gacha.rate4Star", new Object[]{19.0, 15.0});
        m.put("gacha.rate5Star", new Object[]{5.0, 2.7});
        m.put("gacha.rate6Star", new Object[]{1.0, 0.3});
        m.put("gacha.pity6Star", new Object[]{160, 200});
        m.put("gacha.targetSealCost", new Object[]{List.of(20, 35, 60, 110, 180), List.of(10, 25, 50, 120, 250)});
        m.put("crystals.killChance", new Object[]{0.35, 1.0});
        m.put("crystals.perNewStructure", new Object[]{40, 30});
        m.put("crystals.perNewDimension", new Object[]{320, 200});
        m.put("crystals.perAdvancement", new Object[]{15, 10});
        m.put("crystals.perPlayerLevel", new Object[]{40, 25});
        m.put("crystals.perRankUp", new Object[]{800, 300});
        m.put("companions.maxActiveCompanions", new Object[]{2, 3});
        return m;
    }

    private static boolean sameValue(Object a, Object b) {
        if (a instanceof Number x && b instanceof Number y) return Math.abs(x.doubleValue() - y.doubleValue()) < 1e-9;
        if (a instanceof List<?> x && b instanceof List<?> y) {
            if (x.size() != y.size()) return false;
            for (int i = 0; i < x.size(); i++) if (!sameValue(x.get(i), y.get(i))) return false;
            return true;
        }
        return java.util.Objects.equals(a, b);
    }

    /**
     * Updates a 1.0.0 config file to the 1.1.0 defaults (only values still at their old default). The file is rewritten
     * once, atomically (temp file + atomic move), after the server has started: writing while Forge is still loading /
     * watching the file could let its file watcher read a half-written file and reset values. The watcher then reloads
     * the complete file. Returns the number of changed values, or -1 when nothing had to be done.
     */
    public static int migrateFile(java.nio.file.Path file) throws java.io.IOException {
        if (file == null || !java.nio.file.Files.isRegularFile(file)) return -1;
        com.electronwill.nightconfig.core.file.CommentedFileConfig cfg = com.electronwill.nightconfig.core.file.CommentedFileConfig
                .builder(file).sync().preserveInsertionOrder().build();
        cfg.load();
        try {
            Object ver = cfg.get("gacha.configVersion");
            if (ver instanceof Number n && n.intValue() >= 2) return -1;
            int changed = 0;
            for (Map.Entry<String, Object[]> e : migrations().entrySet()) {
                Object cur = cfg.get(e.getKey());
                if (cur != null && sameValue(cur, e.getValue()[0])) {
                    cfg.set(e.getKey(), e.getValue()[1]);
                    changed++;
                }
            }
            cfg.set("gacha.configVersion", 2);
            java.nio.file.Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            com.electronwill.nightconfig.toml.TomlFormat.instance().createWriter().write(cfg, tmp, com.electronwill.nightconfig.core.io.WritingMode.REPLACE);
            try {
                java.nio.file.Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException ex) {
                java.nio.file.Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            return changed;
        } finally {
            cfg.close();
        }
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
