package com.animegacha.player.attributes;

import com.animegacha.capability.PlayerData;
import com.animegacha.config.AGConfig;
import com.animegacha.player.level.LevelManager;
import com.animegacha.player.resources.PlayerResources;
import com.animegacha.player.skills.PlayerAbilities;
import com.animegacha.util.AGMath;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Computed values shown in the status screen; calculated on the server and sent with the sync packet. */
public final class DerivedStats {
    private DerivedStats() {}

    public static double critChance(PlayerData d) {
        if (!AGConfig.PLAYER_STATS_ENABLED.get()) return 0;
        return Math.min(AGConfig.MAX_CRIT_CHANCE.get(),
                AGMath.diminishing(d.stat(Stat.PER), AGConfig.CRIT_PER_PER.get(), AGConfig.MAX_CRIT_CHANCE.get()) + PlayerAbilities.bonus(d, "crit_chance"));
    }

    public static double critDamage(PlayerData d) {
        return 1.5 + PlayerAbilities.bonus(d, "crit_damage");
    }

    public static double dodge(PlayerData d) {
        if (!AGConfig.PLAYER_STATS_ENABLED.get()) return 0;
        return Math.min(AGConfig.MAX_DODGE_CHANCE.get(),
                AGMath.diminishing(d.stat(Stat.AGI), AGConfig.DODGE_PER_AGI.get(), AGConfig.MAX_DODGE_CHANCE.get()) + PlayerAbilities.bonus(d, "dodge"));
    }

    public static double magicBonus(PlayerData d) {
        if (!AGConfig.PLAYER_STATS_ENABLED.get()) return 0;
        return AGMath.diminishing(d.stat(Stat.INT), AGConfig.MAGIC_PER_INT.get(), AGConfig.MAX_MAGIC_BONUS.get()) + PlayerAbilities.bonus(d, "magic_damage");
    }

    public static double rangedBonus(PlayerData d) {
        if (!AGConfig.PLAYER_STATS_ENABLED.get()) return 0;
        return AGMath.diminishing(d.stat(Stat.PER), 0.01, 0.5) + PlayerAbilities.bonus(d, "ranged_damage");
    }

    public static CompoundTag compute(ServerPlayer player, PlayerData d) {
        CompoundTag t = new CompoundTag();
        t.putDouble("maxHealth", player.getMaxHealth());
        t.putDouble("health", player.getHealth());
        t.putDouble("attack", player.getAttributeValue(Attributes.ATTACK_DAMAGE));
        t.putDouble("armor", player.getAttributeValue(Attributes.ARMOR));
        t.putDouble("magic", magicBonus(d));
        t.putDouble("crit", critChance(d));
        t.putDouble("critDamage", critDamage(d));
        t.putDouble("dodge", dodge(d));
        t.putDouble("ranged", rangedBonus(d));
        t.putDouble("maxMana", PlayerResources.maxMana(d));
        t.putDouble("maxStamina", PlayerResources.maxStamina(d));
        t.putLong("expNeeded", LevelManager.needed(d.level));
        t.putDouble("luck", com.animegacha.quest.QuestManager.luckBonus(d));
        AttributeManager.Bonuses b = AttributeManager.compute(d);
        t.putDouble("bonusHealth", b.health());
        t.putDouble("bonusDamage", b.damage());
        t.putDouble("bonusMove", b.moveSpeed());
        t.putBoolean("statsEnabled", AGConfig.PLAYER_STATS_ENABLED.get());
        return t;
    }
}
