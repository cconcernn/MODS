package com.animegacha.player.resources;

import com.animegacha.capability.AGCapabilities;
import com.animegacha.capability.PlayerData;
import com.animegacha.config.AGConfig;
import com.animegacha.player.attributes.Stat;
import com.animegacha.player.skills.PlayerAbilities;
import com.animegacha.util.AGMath;
import net.minecraft.server.level.ServerPlayer;

/**
 * Mana and stamina. Purely additional resources: they never affect walking, sprinting or vanilla actions.
 */
public final class PlayerResources {
    private PlayerResources() {}

    public static double maxMana(PlayerData d) {
        double v = AGConfig.BASE_MANA.get() + d.stat(Stat.INT) * AGConfig.MANA_PER_INT.get() + d.level * 0.5;
        return v * (1 + PlayerAbilities.bonus(d, "mana_max"));
    }

    public static double maxStamina(PlayerData d) {
        double v = AGConfig.BASE_STAMINA.get() + d.stat(Stat.VIT) * AGConfig.STAMINA_PER_VIT.get() + d.level * 0.5;
        return v * (1 + PlayerAbilities.bonus(d, "stamina_max"));
    }

    public static double manaRegen(PlayerData d) {
        return (AGConfig.MANA_REGEN.get() + AGMath.diminishing(d.stat(Stat.INT), 0.05, 6)) * (1 + PlayerAbilities.bonus(d, "mana_regen"));
    }

    public static double staminaRegen(PlayerData d) {
        return (AGConfig.STAMINA_REGEN.get() + AGMath.diminishing(d.stat(Stat.VIT), 0.05, 6)) * (1 + PlayerAbilities.bonus(d, "stamina_regen"));
    }

    /** Called every 10 ticks on the server. */
    public static void regen(ServerPlayer player) {
        PlayerData d = AGCapabilities.get(player);
        float maxM = (float) maxMana(d), maxS = (float) maxStamina(d);
        float m = d.mana, s = d.stamina;
        d.mana = Math.min(maxM, d.mana + (float) (manaRegen(d) * 0.5));
        d.stamina = Math.min(maxS, d.stamina + (float) (staminaRegen(d) * 0.5));
        double hpRegen = PlayerAbilities.bonus(d, "regen");
        if (hpRegen > 0 && player.getHealth() < player.getMaxHealth() && player.tickCount % 40 == 0) player.heal((float) hpRegen);
        if (m != d.mana || s != d.stamina) d.resourcesDirty = true;
    }

    public static void restoreMana(ServerPlayer player, double amount) {
        PlayerData d = AGCapabilities.get(player);
        d.mana = (float) Math.min(maxMana(d), d.mana + amount);
        d.resourcesDirty = true;
    }

    public static void restoreStamina(ServerPlayer player, double amount) {
        PlayerData d = AGCapabilities.get(player);
        d.stamina = (float) Math.min(maxStamina(d), d.stamina + amount);
        d.resourcesDirty = true;
    }

    public static void fill(PlayerData d) {
        d.mana = (float) maxMana(d);
        d.stamina = (float) maxStamina(d);
        d.resourcesDirty = true;
    }
}
