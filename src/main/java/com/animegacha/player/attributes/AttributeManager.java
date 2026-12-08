package com.animegacha.player.attributes;

import com.animegacha.AnimeGacha;
import com.animegacha.capability.AGCapabilities;
import com.animegacha.capability.PlayerData;
import com.animegacha.config.AGConfig;
import com.animegacha.player.skills.PlayerAbilities;
import com.animegacha.util.AGMath;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.UUID;

/**
 * The ONLY place where Anime Gacha touches player attributes.
 * <ul>
 *   <li>Never changes base values, never removes or reads-and-rewrites other mods' modifiers.</li>
 *   <li>Each attribute gets exactly one modifier with a fixed, mod-unique UUID; re-applying replaces it, so bonuses
 *       can never stack on relog, respawn, dimension change or restart.</li>
 *   <li>Modifiers are permanent (saved with the player) so health is not clamped while the player data loads
 *       (the classic "lost hearts on relog" bug). Their value is recomputed on every login anyway.</li>
 *   <li>All values are &gt;= 0: the mod never creates health or speed penalties.</li>
 *   <li>Each attribute can be disabled in config; disabled ones are removed (only ours).</li>
 * </ul>
 */
public final class AttributeManager {
    public static final UUID HEALTH = UUID.fromString("6f1c3d1e-6a2b-4c8e-9a51-a9e0c0a10001");
    public static final UUID DAMAGE = UUID.fromString("6f1c3d1e-6a2b-4c8e-9a51-a9e0c0a10002");
    public static final UUID ATTACK_SPEED = UUID.fromString("6f1c3d1e-6a2b-4c8e-9a51-a9e0c0a10003");
    public static final UUID MOVE_SPEED = UUID.fromString("6f1c3d1e-6a2b-4c8e-9a51-a9e0c0a10004");
    public static final UUID ARMOR = UUID.fromString("6f1c3d1e-6a2b-4c8e-9a51-a9e0c0a10005");
    public static final UUID KNOCKBACK = UUID.fromString("6f1c3d1e-6a2b-4c8e-9a51-a9e0c0a10006");

    private static final String NAME = AnimeGacha.MODID + ":stats";

    private AttributeManager() {}

    public record Bonuses(double health, double damage, double attackSpeed, double moveSpeed, double armor, double knockback) {}

    public static Bonuses compute(PlayerData d) {
        if (!AGConfig.PLAYER_STATS_ENABLED.get()) return new Bonuses(0, 0, 0, 0, 0, 0);
        double vit = d.stat(Stat.VIT), str = d.stat(Stat.STR), agi = d.stat(Stat.AGI);
        double health = AGMath.diminishing(vit, AGConfig.HEALTH_PER_VIT.get(), AGConfig.MAX_HEALTH_BONUS.get()) + PlayerAbilities.bonus(d, "max_health");
        double damage = AGMath.diminishing(str, AGConfig.DAMAGE_PER_STR.get(), AGConfig.MAX_DAMAGE_BONUS.get()) + PlayerAbilities.bonus(d, "attack_damage");
        double aspd = AGMath.diminishing(agi, AGConfig.ATTACK_SPEED_PER_AGI.get(), AGConfig.MAX_ATTACK_SPEED_BONUS.get()) + PlayerAbilities.bonus(d, "attack_speed");
        double mspd = AGMath.diminishing(agi, AGConfig.MOVE_SPEED_PER_AGI.get(), AGConfig.MAX_MOVE_SPEED_BONUS.get()) + PlayerAbilities.bonus(d, "move_speed");
        double armor = AGMath.diminishing(vit, AGConfig.ARMOR_PER_VIT.get(), AGConfig.MAX_ARMOR_BONUS.get()) + PlayerAbilities.bonus(d, "armor");
        double kb = AGMath.diminishing(vit, AGConfig.KNOCKBACK_PER_VIT.get(), AGConfig.MAX_KNOCKBACK_BONUS.get()) + PlayerAbilities.bonus(d, "knockback_resistance");
        // hard caps from config apply to the total, including skill bonuses
        return new Bonuses(
                AGMath.clamp(health, 0, AGConfig.MAX_HEALTH_BONUS.get()),
                AGMath.clamp(damage, 0, AGConfig.MAX_DAMAGE_BONUS.get()),
                AGMath.clamp(aspd, 0, AGConfig.MAX_ATTACK_SPEED_BONUS.get()),
                AGMath.clamp(mspd, 0, AGConfig.MAX_MOVE_SPEED_BONUS.get()),
                AGMath.clamp(armor, 0, AGConfig.MAX_ARMOR_BONUS.get()),
                AGMath.clamp(kb, 0, AGConfig.MAX_KNOCKBACK_BONUS.get()));
    }

    /** Idempotent: safe to call any number of times. */
    public static void apply(ServerPlayer player) {
        PlayerData d = AGCapabilities.get(player);
        Bonuses b = compute(d);
        float healthBefore = player.getHealth();
        set(player, Attributes.MAX_HEALTH, HEALTH, AGConfig.ATTR_HEALTH.get() ? b.health() : 0, AttributeModifier.Operation.ADDITION);
        set(player, Attributes.ATTACK_DAMAGE, DAMAGE, AGConfig.ATTR_DAMAGE.get() ? b.damage() : 0, AttributeModifier.Operation.ADDITION);
        set(player, Attributes.ATTACK_SPEED, ATTACK_SPEED, AGConfig.ATTR_ATTACK_SPEED.get() ? b.attackSpeed() : 0, AttributeModifier.Operation.ADDITION);
        set(player, Attributes.MOVEMENT_SPEED, MOVE_SPEED, AGConfig.ATTR_MOVE_SPEED.get() ? b.moveSpeed() : 0, AttributeModifier.Operation.MULTIPLY_BASE);
        set(player, Attributes.ARMOR, ARMOR, AGConfig.ATTR_ARMOR.get() ? b.armor() : 0, AttributeModifier.Operation.ADDITION);
        set(player, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK, AGConfig.ATTR_KNOCKBACK.get() ? b.knockback() : 0, AttributeModifier.Operation.ADDITION);
        // never reduce current health as a side effect of recomputation (only clamp to a lower max if it truly shrank)
        float max = player.getMaxHealth();
        if (player.getHealth() < Math.min(healthBefore, max)) player.setHealth(Math.min(healthBefore, max));
    }

    private static void set(ServerPlayer player, Attribute attr, UUID id, double value, AttributeModifier.Operation op) {
        AttributeInstance inst = player.getAttribute(attr);
        if (inst == null) return;
        AttributeModifier existing = inst.getModifier(id);
        if (value <= 1e-6) {
            if (existing != null) inst.removeModifier(id);
            return;
        }
        if (existing != null && Math.abs(existing.getAmount() - value) < 1e-6 && existing.getOperation() == op) return;
        if (existing != null) inst.removeModifier(id);
        inst.addPermanentModifier(new AttributeModifier(id, NAME, value, op));
    }

    /** Removes only Anime Gacha modifiers (used by the repair/uninstall command). */
    public static int removeAll(ServerPlayer player) {
        int n = 0;
        n += remove(player, Attributes.MAX_HEALTH, HEALTH);
        n += remove(player, Attributes.ATTACK_DAMAGE, DAMAGE);
        n += remove(player, Attributes.ATTACK_SPEED, ATTACK_SPEED);
        n += remove(player, Attributes.MOVEMENT_SPEED, MOVE_SPEED);
        n += remove(player, Attributes.ARMOR, ARMOR);
        n += remove(player, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
        return n;
    }

    private static int remove(ServerPlayer player, Attribute attr, UUID id) {
        AttributeInstance inst = player.getAttribute(attr);
        if (inst != null && inst.getModifier(id) != null) {
            inst.removeModifier(id);
            return 1;
        }
        return 0;
    }

    /** Count of our modifiers on the player (for tests / debug). Always 0..6. */
    public static int countOwn(ServerPlayer player) {
        int n = 0;
        for (var pair : new Object[][]{{Attributes.MAX_HEALTH, HEALTH}, {Attributes.ATTACK_DAMAGE, DAMAGE}, {Attributes.ATTACK_SPEED, ATTACK_SPEED},
                {Attributes.MOVEMENT_SPEED, MOVE_SPEED}, {Attributes.ARMOR, ARMOR}, {Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK}}) {
            AttributeInstance inst = player.getAttribute((Attribute) pair[0]);
            if (inst == null) continue;
            for (AttributeModifier m : inst.getModifiers()) if (m.getId().equals(pair[1]) || NAME.equals(m.getName())) n++;
        }
        return n;
    }
}
