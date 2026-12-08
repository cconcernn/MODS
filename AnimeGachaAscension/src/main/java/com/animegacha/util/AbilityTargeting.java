package com.animegacha.util;

import com.animegacha.character.CompanionEntity;
import com.animegacha.config.AGConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/**
 * Central friend/foe rules. Owners, their companions, their tamed pets and (unless PvP is enabled) all players are
 * never hit by companions or abilities.
 */
public final class AbilityTargeting {
    private AbilityTargeting() {}

    /** The "team owner" of an entity: player itself, a companion's owner, a pet's owner. */
    public static UUID sideOf(Entity e) {
        if (e == null) return null;
        if (e instanceof Player p) return p.getUUID();
        if (e instanceof CompanionEntity c) return c.getOwnerUUID();
        if (e instanceof OwnableEntity o) return o.getOwnerUUID();
        return null;
    }

    public static boolean sameSide(Entity a, Entity b) {
        if (a == null || b == null) return false;
        if (a == b) return true;
        UUID sa = sideOf(a), sb = sideOf(b);
        if (sa != null && sa.equals(sb)) return true;
        if (!AGConfig.ALLOW_PVP.get()) {
            // with PvP off, player-aligned things never hurt each other
            if (sa != null && sb != null && (isPlayerAligned(a) && isPlayerAligned(b))) return true;
        }
        return teamAllied(a, b);
    }

    private static boolean teamAllied(Entity a, Entity b) {
        return a.getTeam() != null && a.getTeam().isAlliedTo(b.getTeam());
    }

    private static boolean isPlayerAligned(Entity e) {
        return e instanceof Player || e instanceof CompanionEntity || (e instanceof OwnableEntity o && o.getOwnerUUID() != null);
    }

    /** Whether {@code caster} may damage {@code target} with abilities or attacks. */
    public static boolean isEnemy(Entity caster, Entity target) {
        if (!(target instanceof LivingEntity le) || !le.isAlive() || target.isSpectator()) return false;
        if (target instanceof ArmorStand) return false;
        if (target instanceof Player p && (p.isCreative() || !AGConfig.ALLOW_PVP.get())) return false;
        if (target instanceof AbstractVillager) return false;
        if (target instanceof CompanionEntity c && c.isDisplayOnly()) return false;
        return !sameSide(caster, target);
    }

    public static boolean isAlly(Entity caster, Entity target) {
        return target instanceof LivingEntity && target.isAlive() && sameSide(caster, target);
    }

    public static List<LivingEntity> enemiesAround(Entity caster, Vec3 center, double radius) {
        AABB box = new AABB(center, center).inflate(radius);
        return caster.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != caster && isEnemy(caster, e) && e.position().distanceToSqr(center) <= radius * radius + e.getBbWidth());
    }

    public static List<LivingEntity> alliesAround(Entity caster, Vec3 center, double radius) {
        AABB box = new AABB(center, center).inflate(radius);
        return caster.level().getEntitiesOfClass(LivingEntity.class, box, e -> isAlly(caster, e));
    }
}
