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
        int max = AGConfig.MAX_CHARACTER_LEVEL.get();
        if (p.level >= max) return;
        p.exp += amount;
        int before = p.level;
        while (p.level < max && p.exp >= needed(p.level)) {
            p.exp -= needed(p.level);
            p.level++;
            if (p.level % 10 == 0) p.shards += 5; // alternative shard source: milestones
        }
        if (p.level >= max) p.exp = 0;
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
        p.exp = 0;
        AGCapabilities.get(player).markDirty();
        refreshEntity(player, p);
    }

    public static void refreshEntity(ServerPlayer player, CharacterProgress p) {
        CompanionEntity e = PartyManager.findActive(player, p.id);
        if (e != null) e.applyProgress(p.level, p.awakening, p.bond, p.equipment);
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
