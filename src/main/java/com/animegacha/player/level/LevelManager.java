package com.animegacha.player.level;

import com.animegacha.capability.AGCapabilities;
import com.animegacha.capability.PlayerData;
import com.animegacha.config.AGConfig;
import com.animegacha.gacha.currency.CurrencyManager;
import com.animegacha.player.attributes.AttributeManager;
import com.animegacha.player.attributes.Stat;
import com.animegacha.player.rank.Rank;
import com.animegacha.player.resources.PlayerResources;
import com.animegacha.player.skills.PlayerAbilities;
import com.animegacha.quest.QuestManager;
import com.animegacha.util.Lang;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.Arrays;

/** RPG level (independent from vanilla XP). */
public final class LevelManager {
    private LevelManager() {}

    public static long needed(int level) {
        return 70 + Math.round(AGConfig.EXP_CURVE_BASE.get() * Math.pow(level, AGConfig.EXP_CURVE_EXPONENT.get()));
    }

    /** First-join initialisation of stats (once per player, versioned flag). */
    public static void ensureInitialised(ServerPlayer player) {
        PlayerData d = AGCapabilities.get(player);
        if (d.statsInitialised) return;
        Arrays.fill(d.stats, AGConfig.STARTING_STAT_VALUE.get());
        d.statsInitialised = true;
        PlayerResources.fill(d);
        d.markDirty();
    }

    public static void addExp(ServerPlayer player, long amount) {
        if (!AGConfig.PLAYER_STATS_ENABLED.get() || amount <= 0) return;
        PlayerData d = AGCapabilities.get(player);
        amount = Math.round(amount * AGConfig.EXP_MULTIPLIER.get() * (1 + PlayerAbilities.bonus(d, "exp_bonus")));
        int max = AGConfig.MAX_PLAYER_LEVEL.get();
        if (d.level >= max) return;
        d.exp += amount;
        int before = d.level;
        while (d.level < max && d.exp >= needed(d.level)) {
            d.exp -= needed(d.level);
            d.level++;
            d.statPoints += AGConfig.STAT_POINTS_PER_LEVEL.get();
            d.skillPoints += AGConfig.SKILL_POINTS_PER_LEVEL.get();
            CurrencyManager.add(player, AGConfig.CRYSTALS_PER_LEVEL.get(), "level");
        }
        if (d.level >= max) d.exp = 0;
        d.markDirty();
        if (d.level != before) onLevelUp(player, d, before);
    }

    private static void onLevelUp(ServerPlayer player, PlayerData d, int before) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.3F);
        player.serverLevel().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 30, 0.4, 0.8, 0.4, 0.08);
        player.sendSystemMessage(Lang.tr("msg.level_up", d.level, d.statPoints).withStyle(s -> s.withColor(0xB9A3FF)));
        int clsLevel = AGConfig.CLASS_UNLOCK_LEVEL.get();
        if (before < clsLevel && d.level >= clsLevel && d.primaryClass == null) {
            player.sendSystemMessage(Lang.tr("msg.class_unlocked").withStyle(s -> s.withColor(0xF2C94C)));
        }
        Rank next = d.rank.next();
        if (next != null && d.level >= next.minLevel && before < next.minLevel) {
            player.sendSystemMessage(Lang.tr("msg.rank_trial_available", next.name()).withStyle(s -> s.withColor(next.color)));
        }
        PlayerResources.fill(d);
        AttributeManager.apply(player);
        QuestManager.refresh(player);
    }

    public static void setLevel(ServerPlayer player, int level) {
        PlayerData d = AGCapabilities.get(player);
        int max = AGConfig.MAX_PLAYER_LEVEL.get();
        level = Math.max(1, Math.min(max, level));
        int diff = level - d.level;
        if (diff > 0) {
            d.statPoints += diff * AGConfig.STAT_POINTS_PER_LEVEL.get();
            d.skillPoints += diff * AGConfig.SKILL_POINTS_PER_LEVEL.get();
        }
        d.level = level;
        d.exp = 0;
        d.markDirty();
        AttributeManager.apply(player);
        QuestManager.refresh(player);
    }

    public static boolean allocate(ServerPlayer player, Stat stat, int amount) {
        if (!AGConfig.PLAYER_STATS_ENABLED.get() || amount <= 0) return false;
        PlayerData d = AGCapabilities.get(player);
        amount = Math.min(amount, d.statPoints);
        int room = AGConfig.MAX_STAT_VALUE.get() - d.stat(stat);
        amount = Math.min(amount, room);
        if (amount <= 0) return false;
        d.stats[stat.ordinal()] += amount;
        d.statPoints -= amount;
        d.markDirty();
        AttributeManager.apply(player);
        return true;
    }

    public static void resetStats(ServerPlayer player) {
        PlayerData d = AGCapabilities.get(player);
        int base = AGConfig.STARTING_STAT_VALUE.get();
        int refund = 0;
        for (int i = 0; i < d.stats.length; i++) {
            refund += Math.max(0, d.stats[i] - base);
            d.stats[i] = base;
        }
        d.statPoints += refund;
        d.markDirty();
        AttributeManager.apply(player);
    }
}
