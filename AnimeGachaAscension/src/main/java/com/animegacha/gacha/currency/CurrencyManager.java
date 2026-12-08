package com.animegacha.gacha.currency;

import com.animegacha.capability.AGCapabilities;
import com.animegacha.capability.PlayerData;
import com.animegacha.config.AGConfig;
import com.animegacha.util.Lang;
import net.minecraft.server.level.ServerPlayer;

/** Astral Crystals wallet (stored in player data, never real money). */
public final class CurrencyManager {
    private CurrencyManager() {}

    /** Adds crystals scaled by the server multiplier. Returns the amount actually added. */
    public static long add(ServerPlayer player, long amount, String reason) {
        if (amount <= 0) return 0;
        long scaled = Math.max(1, Math.round(amount * AGConfig.CRYSTAL_MULTIPLIER.get()));
        PlayerData d = AGCapabilities.get(player);
        d.crystals = Math.min(Long.MAX_VALUE / 2, d.crystals + scaled);
        d.addCounter("crystals_earned", scaled);
        d.markDirty();
        if (!reason.equals("silent") && !reason.equals("kill")) {
            player.displayClientMessage(Lang.tr("msg.crystals_gained", scaled, Lang.tr("reason." + reason)), true);
        }
        return scaled;
    }

    /** Adds exactly the given amount (admin command, quest exact rewards). */
    public static void addRaw(ServerPlayer player, long amount) {
        PlayerData d = AGCapabilities.get(player);
        d.crystals = Math.max(0, Math.min(Long.MAX_VALUE / 2, d.crystals + amount));
        d.markDirty();
    }

    public static boolean spend(PlayerData d, long amount) {
        if (amount < 0 || d.crystals < amount) return false;
        d.crystals -= amount;
        d.markDirty();
        return true;
    }
}
