package com.animegacha.character.progression;

import com.animegacha.ability.AbilityDefinition;
import com.animegacha.capability.PlayerData;
import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.character.data.FormDefinition;
import com.animegacha.config.AGConfig;
import com.animegacha.data.AGData;
import com.animegacha.player.rank.Rank;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.1.0 progression rules shared by server logic, AI and UI (pure functions of data + config):
 * <ul>
 *   <li>owner rank needed per rarity (E: 2★, D: 3★, C: 4★, B: 5★, A: 6★; S: transformations, SS: 6★ ultimates, SSS: final forms);</li>
 *   <li>team capacity (cost 1/2/3/4/6 per rarity, capacity grows with rank);</li>
 *   <li>character stages: level caps 20/40/60/80/100, each step needs Ascension Stones, owner rank and a trial;</li>
 *   <li>abilities unlock with character level: 10 first active, 20 passive, 40 second active, 60 ultimate, 80 forms, 100 final boost.</li>
 * </ul>
 */
public final class Progression {
    public static final int STAGES = 5;
    /** Level at which the n-th active ability (list order in the character file) unlocks. */
    public static final int[] ACTIVE_UNLOCK = {10, 40, 50, 70, 85, 95};
    public static final int[] PASSIVE_UNLOCK = {20, 50, 80};
    public static final int ULTIMATE_LEVEL = 60;
    public static final int FORM_LEVEL = 80;
    public static final int FINAL_LEVEL = 100;
    /** Reference level-1 health / damage per rarity 2..6 (also used to seal characters above the owner's rank). */
    public static final double[] HEALTH_BASE = {20, 30, 45, 65, 90};
    public static final double[] DAMAGE_BASE = {3, 5, 7, 10, 14};

    private Progression() {}

    private static int idx(int rarity) {
        return Math.max(0, Math.min(4, rarity - 2));
    }

    // ------------------------------------------------------------------ rank gate

    public static Rank requiredRank(CharacterDefinition def) {
        return AGConfig.rankForRarity(def.rarity);
    }

    public static boolean rankAllows(Rank owner, CharacterDefinition def) {
        return AGConfig.RANK_LOCK_MODE.get() == AGConfig.RankLockMode.OFF || owner.atLeast(requiredRank(def));
    }

    /** May the character be summoned at all? (LOCK mode blocks characters above the owner's rank.) */
    public static boolean canSummon(Rank owner, CharacterDefinition def) {
        return rankAllows(owner, def) || AGConfig.RANK_LOCK_MODE.get() == AGConfig.RankLockMode.SEAL;
    }

    /** SEAL mode: summoned above rank, fights with the strength of the best rarity the rank allows. */
    public static boolean sealed(Rank owner, CharacterDefinition def) {
        return !rankAllows(owner, def) && AGConfig.RANK_LOCK_MODE.get() == AGConfig.RankLockMode.SEAL;
    }

    public static int highestAllowedRarity(Rank owner) {
        int best = 2;
        for (int r = 2; r <= 6; r++) if (owner.atLeast(AGConfig.rankForRarity(r))) best = r;
        return best;
    }

    // ------------------------------------------------------------------ team capacity

    public static int teamCost(CharacterDefinition def) {
        return AGConfig.teamCost(def.rarity);
    }

    public static int capacity(Rank rank) {
        return AGConfig.teamCapacity(rank);
    }

    public static int usedCapacity(PlayerData d) {
        int used = 0;
        for (ResourceLocation id : d.active.keySet()) {
            CharacterDefinition def = AGData.CHARACTERS.get(id);
            if (def != null) used += teamCost(def);
        }
        return used;
    }

    /** Free capacity check for summoning one more character (always true when the system is disabled). */
    public static boolean fitsTeam(PlayerData d, CharacterDefinition def) {
        if (!AGConfig.TEAM_COST_ENABLED.get()) return true;
        return usedCapacity(d) + teamCost(def) <= capacity(d.rank);
    }

    // ------------------------------------------------------------------ stages

    /** Stage 0..4 = levels 1-20 (initial), 21-40 (awakening), 41-60 (growth), 61-80 (high), 81-100 (ascension). */
    public static int levelCap(int stage) {
        int max = AGConfig.MAX_CHARACTER_LEVEL.get();
        if (!AGConfig.STAGES_ENABLED.get()) return max;
        if (stage >= STAGES - 1) return max;
        return Math.min(max, 20 * (stage + 1));
    }

    /** Stage that a level belongs to (used by the 1.0.0 -> 1.1.0 migration so no level is ever lost). */
    public static int stageForLevel(int level) {
        return Math.max(0, Math.min(STAGES - 1, (level - 1) / 20));
    }

    public record Requirement(String key, Object[] args, boolean met) {}

    /** Conditions to enter the next stage, in display order. Empty when already at the last stage. */
    public static List<Requirement> nextStageRequirements(PlayerData d, CharacterProgress p, CharacterDefinition def, int stonesInInventory) {
        List<Requirement> out = new ArrayList<>();
        if (!AGConfig.STAGES_ENABLED.get() || p.stage >= STAGES - 1) return out;
        int next = p.stage + 1;
        int cap = levelCap(p.stage);
        out.add(new Requirement("stage.req.level", new Object[]{cap}, p.level >= cap));
        Rank rank = AGConfig.stageRank(next);
        out.add(new Requirement("stage.req.rank", new Object[]{rank.name()}, d.rank.atLeast(rank)));
        int stones = AGConfig.stageStones(def.rarity, next);
        out.add(new Requirement("stage.req.stones", new Object[]{stonesInInventory, stones}, stonesInInventory >= stones));
        int kills = AGConfig.stageTrialKills(next);
        out.add(new Requirement("stage.req.trial", new Object[]{Math.min(p.trialKills, kills), kills}, p.trialKills >= kills));
        return out;
    }

    // ------------------------------------------------------------------ abilities & forms

    public static int unlockLevel(CharacterDefinition def, ResourceLocation ability) {
        if (!AGConfig.ABILITY_LEVEL_UNLOCKS.get()) return 1;
        if (ability.equals(def.ultimate)) return ULTIMATE_LEVEL;
        int i = def.abilities.indexOf(ability);
        if (i >= 0) return ACTIVE_UNLOCK[Math.min(i, ACTIVE_UNLOCK.length - 1)];
        int j = def.passives.indexOf(ability);
        if (j >= 0) return PASSIVE_UNLOCK[Math.min(j, PASSIVE_UNLOCK.length - 1)];
        return 1;
    }

    /** Extra owner rank for an ability: the ultimates of 6-star characters are "highest abilities". */
    public static Rank abilityRank(CharacterDefinition def, ResourceLocation ability) {
        if (ability.equals(def.ultimate) && def.rarity >= 6) return Rank.byName(AGConfig.SUPREME_ABILITY_RANK.get());
        return Rank.E;
    }

    public static boolean abilityUnlocked(CharacterDefinition def, ResourceLocation ability, int level, Rank owner, boolean sealed) {
        if (sealed && ability.equals(def.ultimate)) return false;
        if (level < unlockLevel(def, ability)) return false;
        if (!owner.atLeast(abilityRank(def, ability))) return false;
        AbilityDefinition a = AGData.ABILITIES.get(ability);
        if (a != null && a.params != null && a.params.has("form")) {
            FormDefinition f = def.form(a.params.get("form").getAsString());
            if (f != null && !f.isBase() && !formAllowed(def, f, level, owner, sealed)) return false;
        }
        return true;
    }

    public static Rank formRank(FormDefinition f) {
        return Rank.byName(f.finalForm() ? AGConfig.FINAL_FORM_RANK.get() : AGConfig.FORM_RANK.get());
    }

    public static int formLevel(FormDefinition f) {
        return AGConfig.ABILITY_LEVEL_UNLOCKS.get() ? (f.finalForm() ? FINAL_LEVEL : FORM_LEVEL) : 1;
    }

    public static boolean formAllowed(CharacterDefinition def, FormDefinition f, int level, Rank owner, boolean sealed) {
        if (f.isBase()) return true;
        if (sealed) return false;
        return level >= formLevel(f) && owner.atLeast(formRank(f));
    }

    /**
     * Effective base-form stats as the companion entity gets them (see CompanionEntity#recalcStats): {health, damage, defense, magic}.
     * Used by the character card so the UI shows the same numbers the server applies.
     */
    public static double[] cardStats(CharacterDefinition def, int level, int awakening, Rank owner) {
        com.animegacha.character.data.CharacterStats s = com.animegacha.character.data.CharacterStats.at(def.baseStats, def.growth, level, awakening);
        double scale = AGConfig.rarityStatScale(def.rarity) * finalBoost(level);
        double hp = s.health() * scale * sealHealth(def, owner) * AGConfig.COMPANION_HEALTH_MULTIPLIER.get();
        double dmg = s.attack() * scale * sealDamage(def, owner) * AGConfig.COMPANION_DAMAGE_MULTIPLIER.get();
        double mag = s.magic() * scale * sealDamage(def, owner);
        return new double[]{Math.max(1, hp), Math.max(0, dmg), Math.min(30, s.defense()), mag};
    }

    /** Ability damage factor relative to a 5-star character. */
    public static double rarityDamageFactor(int rarity) {
        return DAMAGE_BASE[idx(rarity)] / DAMAGE_BASE[3];
    }

    /** "Final boost" of a fully raised character (level 100): +10% health, damage and defense. */
    public static double finalBoost(int level) {
        return level >= FINAL_LEVEL ? 1.10 : 1.0;
    }

    /** Multiplier applied to a sealed character so it fights like the best rarity the owner's rank allows. */
    public static double sealHealth(CharacterDefinition def, Rank owner) {
        if (!sealed(owner, def)) return 1.0;
        return HEALTH_BASE[idx(highestAllowedRarity(owner))] / HEALTH_BASE[idx(def.rarity)];
    }

    public static double sealDamage(CharacterDefinition def, Rank owner) {
        if (!sealed(owner, def)) return 1.0;
        return DAMAGE_BASE[idx(highestAllowedRarity(owner))] / DAMAGE_BASE[idx(def.rarity)];
    }

    /** Simple combat power number for the UI: effective health x damage, scaled. */
    public static int power(double health, double damage, double defense, double magic) {
        return (int) Math.round(Math.sqrt(Math.max(1, health) * (1 + defense / 20.0)) * (Math.max(0.5, damage) + magic * 0.5) * 4);
    }
}
