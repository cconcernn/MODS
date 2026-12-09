package com.animegacha.character.progression;

import com.animegacha.capability.AGCapabilities;
import com.animegacha.capability.PlayerData;
import com.animegacha.character.CompanionEntity;
import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.character.data.CostumeDefinition;
import com.animegacha.config.AGConfig;
import com.animegacha.data.AGData;
import com.animegacha.party.PartyManager;
import com.animegacha.quest.QuestManager;
import com.animegacha.util.Lang;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Character level (1..100), awakening (0..6) and costumes. */
public final class CharacterLeveling {
    public static final int MAX_AWAKENING = 6;
    private static final int[] AWAKEN_SHARDS = {10, 20, 30, 45, 60, 80};
    private static final int[] AWAKEN_LEVEL = {10, 20, 35, 50, 65, 80};

    private CharacterLeveling() {}

    public static long needed(int level) {
        return 60 + Math.round(20 * Math.pow(level, 1.4));
    }

    /** Exp to the next level for a character: low rarities level up cheaper (config rarityExpFactor). */
    public static long needed(int level, int rarity) {
        return Math.max(1, Math.round(needed(level) * AGConfig.rarityExpFactor(rarity)));
    }

    public static int cap(CharacterProgress p) {
        return Progression.levelCap(p.stage);
    }

    public static int awakenCost(int stage) {
        return stage < AWAKEN_SHARDS.length ? AWAKEN_SHARDS[stage] : Integer.MAX_VALUE;
    }

    public static int awakenLevel(int stage) {
        return stage < AWAKEN_LEVEL.length ? AWAKEN_LEVEL[stage] : Integer.MAX_VALUE;
    }

    public static void addExp(ServerPlayer player, ResourceLocation id, long amount) {
        PlayerData d = AGCapabilities.get(player);
        CharacterProgress p = d.character(id);
        if (p == null || amount <= 0) return;
        CharacterDefinition cdef = AGData.CHARACTERS.get(id);
        int rarity = cdef == null ? 3 : cdef.rarity;
        int max = cap(p);
        if (p.level >= max) {
            // at the stage cap exp is not stored (nothing is lost: leveling continues after the next stage)
            return;
        }
        p.exp += amount;
        int before = p.level;
        while (p.level < max && p.exp >= needed(p.level, rarity)) {
            p.exp -= needed(p.level, rarity);
            p.level++;
            if (p.level % 10 == 0) p.shards += 5; // alternative shard source: milestones
        }
        if (p.level >= max) {
            p.exp = 0;
            if (max < AGConfig.MAX_CHARACTER_LEVEL.get() && before < max && cdef != null)
                player.sendSystemMessage(Lang.tr("msg.stage_cap", cdef.name(), max).withStyle(st -> st.withColor(0xF2C94C)));
        }
        d.markDirty();
        if (p.level != before) {
            CharacterDefinition def = AGData.CHARACTERS.get(id);
            if (def != null) player.sendSystemMessage(Lang.tr("msg.character_level_up", def.name(), p.level).withStyle(s -> s.withColor(0xB9A3FF)));
            refreshEntity(player, p);
            QuestManager.refresh(player);
        }
    }

    public static void setLevel(ServerPlayer player, CharacterProgress p, int level) {
        p.level = Math.max(1, Math.min(AGConfig.MAX_CHARACTER_LEVEL.get(), level));
        // admin command: raise the stage if needed so the level is valid
        while (p.stage < Progression.STAGES - 1 && p.level > Progression.levelCap(p.stage)) p.stage++;
        p.exp = 0;
        AGCapabilities.get(player).markDirty();
        refreshEntity(player, p);
    }

    public static void refreshEntity(ServerPlayer player, CharacterProgress p) {
        CompanionEntity e = PartyManager.findActive(player, p.id);
        if (e != null) {
            e.applyOwner(AGCapabilities.get(player).rank, p.stage);
            e.applyProgress(p.level, p.awakening, p.bond, p.equipment);
        }
    }

    /** Counts a kill for the stage trial while the character is at its level cap. */
    public static void onTrialKill(ServerPlayer player, CharacterProgress p) {
        if (!AGConfig.STAGES_ENABLED.get() || p.stage >= Progression.STAGES - 1) return;
        if (p.level < cap(p)) return;
        int need = AGConfig.stageTrialKills(p.stage + 1);
        if (p.trialKills >= need) return;
        p.trialKills++;
        if (p.trialKills == need) {
            CharacterDefinition def = AGData.CHARACTERS.get(p.id);
            if (def != null) player.sendSystemMessage(Lang.tr("msg.stage_trial_done", def.name()).withStyle(st -> st.withColor(0xF2C94C)));
        }
    }

    /**
     * Raises a character to the next stage: level at the cap, owner rank, Ascension Stones (taken from the inventory)
     * and the stage trial. Nothing is consumed if any condition fails.
     */
    public static boolean ascend(ServerPlayer player, ResourceLocation id) {
        PlayerData d = AGCapabilities.get(player);
        CharacterProgress p = d.character(id);
        CharacterDefinition def = AGData.CHARACTERS.get(id);
        if (p == null || def == null || !AGConfig.STAGES_ENABLED.get() || p.stage >= Progression.STAGES - 1) return false;
        int stones = countStones(player);
        for (Progression.Requirement r : Progression.nextStageRequirements(d, p, def, stones)) {
            if (!r.met()) {
                player.displayClientMessage(Lang.tr("msg.stage_requirement").append(": ").append(Lang.tr(r.key(), r.args())), true);
                return false;
            }
        }
        int need = AGConfig.stageStones(def.rarity, p.stage + 1);
        for (int i = 0; i < player.getInventory().getContainerSize() && need > 0; i++) {
            net.minecraft.world.item.ItemStack st = player.getInventory().getItem(i);
            if (st.is(com.animegacha.registry.ModItems.ASCENSION_STONE.get())) {
                int take = Math.min(need, st.getCount());
                st.shrink(take);
                need -= take;
            }
        }
        p.stage++;
        p.trialKills = 0;
        d.markDirty();
        refreshEntity(player, p);
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1F, 1.3F);
        player.sendSystemMessage(Lang.tr("msg.stage_up", def.name(), Lang.tr("stage.name." + p.stage), Progression.levelCap(p.stage)).withStyle(st -> st.withColor(0xF2C94C)));
        return true;
    }

    public static int countStones(ServerPlayer player) {
        int n = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            net.minecraft.world.item.ItemStack st = player.getInventory().getItem(i);
            if (st.is(com.animegacha.registry.ModItems.ASCENSION_STONE.get())) n += st.getCount();
        }
        return n;
    }

    public static boolean awaken(ServerPlayer player, ResourceLocation id) {
        PlayerData d = AGCapabilities.get(player);
        CharacterProgress p = d.character(id);
        if (p == null || p.awakening >= MAX_AWAKENING) return false;
        int cost = awakenCost(p.awakening);
        if (p.shards < cost) {
            player.displayClientMessage(Lang.tr("msg.not_enough_shards", cost), true);
            return false;
        }
        if (p.level < awakenLevel(p.awakening)) {
            player.displayClientMessage(Lang.tr("msg.need_character_level", awakenLevel(p.awakening)), true);
            return false;
        }
        p.shards -= cost;
        p.awakening++;
        d.markDirty();
        refreshEntity(player, p);
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1F, 0.7F);
        CharacterDefinition def = AGData.CHARACTERS.get(id);
        if (def != null) player.sendSystemMessage(Lang.tr("msg.awakened", def.name(), p.awakening).withStyle(s -> s.withColor(0xF2C94C)));
        return true;
    }

    public static boolean selectCostume(ServerPlayer player, ResourceLocation id, String costume) {
        PlayerData d = AGCapabilities.get(player);
        CharacterProgress p = d.character(id);
        CharacterDefinition def = AGData.CHARACTERS.get(id);
        if (p == null || def == null) return false;
        CostumeDefinition c = def.costume(costume);
        if (!c.id().equals(costume)) return false;
        if (!p.unlockedCostumes.contains(costume)) {
            if (p.bond < c.requiredBond() || p.awakening < c.requiredAwakening()) {
                player.displayClientMessage(Lang.tr("msg.costume_locked"), true);
                return false;
            }
            if (p.shards < c.shardCost()) {
                player.displayClientMessage(Lang.tr("msg.not_enough_shards", c.shardCost()), true);
                return false;
            }
            p.shards -= c.shardCost();
            p.unlockedCostumes.add(costume);
        }
        p.costume = costume;
        d.markDirty();
        CompanionEntity e = PartyManager.findActive(player, id);
        if (e != null) e.setCostume(costume);
        return true;
    }
}
