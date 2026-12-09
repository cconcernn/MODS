package com.animegacha.gacha.currency;

import com.animegacha.capability.PlayerData;
import com.animegacha.config.AGConfig;
import com.animegacha.player.level.ExpRewards;
import com.animegacha.registry.ModItems;
import com.animegacha.util.Lang;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Astral Crystals (and Ascension Stones) for kills, by tier: normal 1-3, elite 5-15, mini-boss 30-80, boss 100-300
 * (all configurable). Protection against farms:
 * <ul>
 *   <li>fake players never get anything (checked by the caller);</li>
 *   <li>mobs from spawners give no crystals by default;</li>
 *   <li>the per-area diminishing multiplier ({@link ExpRewards#farmMultiplier}) applies to normal, elite and mini-boss kills;</li>
 *   <li>normal + elite kills are capped per in-game day per player;</li>
 *   <li>the same boss type pays out once per cooldown per player (no wither / dragon farms).</li>
 * </ul>
 */
public final class KillRewards {
    private KillRewards() {}

    public static long dayIndex(long gameTime) {
        return Math.floorDiv(gameTime, 24000L);
    }

    /** Returns the crystals granted (before the server multiplier), for tests. */
    public static long onKill(ServerPlayer player, PlayerData d, LivingEntity victim, double farmMult) {
        ExpRewards.Tier tier = ExpRewards.tier(victim);
        if (tier == ExpRewards.Tier.NONE) return 0;
        if (victim.getPersistentData().getBoolean(ExpRewards.SPAWNER_TAG) && !AGConfig.SPAWNER_CRYSTALS.get()) return 0;
        long now = player.level().getGameTime();
        var random = player.getRandom();
        long amount;
        int stones = 0;
        String reason;
        switch (tier) {
            case BOSS -> {
                ResourceLocation type = ForgeRegistries.ENTITY_TYPES.getKey(victim.getType());
                String key = "boss_reward_at:" + type;
                long last = d.counters.getOrDefault(key, Long.MIN_VALUE / 2);
                if (now - last < AGConfig.BOSS_REWARD_COOLDOWN.get()) {
                    player.displayClientMessage(Lang.tr("msg.boss_reward_cooldown"), true);
                    return 0;
                }
                d.counters.put(key, now);
                amount = AGConfig.range(AGConfig.CRYSTALS_BOSS.get(), random);
                stones = 2 + random.nextInt(3);
                reason = "boss";
            }
            case MINIBOSS -> {
                amount = Math.round(AGConfig.range(AGConfig.CRYSTALS_MINIBOSS.get(), random) * farmMult);
                stones = farmMult >= 0.5 ? 1 + random.nextInt(2) : 0;
                reason = "miniboss";
            }
            default -> {
                if (random.nextDouble() >= AGConfig.CRYSTAL_KILL_CHANCE.get()) return 0;
                boolean elite = tier == ExpRewards.Tier.ELITE;
                amount = Math.round(AGConfig.range(elite ? AGConfig.CRYSTALS_ELITE.get() : AGConfig.CRYSTALS_KILL.get(), random) * farmMult);
                if (elite && farmMult >= 0.5 && random.nextInt(12) == 0) stones = 1;
                amount = applyDailyCap(d, now, amount);
                reason = "kill";
            }
        }
        if (amount > 0) CurrencyManager.add(player, amount, reason);
        if (stones > 0) {
            ItemStack st = new ItemStack(ModItems.ASCENSION_STONE.get(), stones);
            if (!player.getInventory().add(st)) player.drop(st, false);
        }
        d.markDirty();
        return amount;
    }

    /** Clamps normal/elite kill crystals to the remaining daily allowance and records them. */
    public static long applyDailyCap(PlayerData d, long now, long amount) {
        int cap = AGConfig.DAILY_KILL_CRYSTAL_CAP.get();
        if (cap <= 0 || amount <= 0) return Math.max(0, amount);
        long day = dayIndex(now);
        if (d.counter("kill_crystals_day") != day) {
            d.counters.put("kill_crystals_day", day);
            d.counters.put("kill_crystals_today", 0L);
        }
        long today = d.counter("kill_crystals_today");
        long granted = Math.max(0, Math.min(amount, cap - today));
        d.counters.put("kill_crystals_today", today + granted);
        return granted;
    }
}
