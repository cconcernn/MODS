package com.animegacha.character.ai;

import com.animegacha.character.CompanionEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;

/**
 * AGGRESSIVE: hunts nearby hostile monsters (anything implementing {@link Enemy}, which includes most modded monsters).
 * Creepers are skipped to protect bases. Uses the vanilla throttled target search (not every tick).
 */
public class CompanionAggressiveTargetGoal extends NearestAttackableTargetGoal<Mob> {
    private final CompanionEntity companion;

    public CompanionAggressiveTargetGoal(CompanionEntity mob) {
        super(mob, Mob.class, 10, true, false, CompanionAggressiveTargetGoal::isHostile);
        this.companion = mob;
    }

    private static boolean isHostile(LivingEntity e) {
        return e instanceof Enemy && !(e instanceof Creeper);
    }

    @Override
    public boolean canUse() {
        CompanionMode m = companion.getMode();
        boolean hunts = m == CompanionMode.AGGRESSIVE || ((m == CompanionMode.WANDER || m == CompanionMode.SUPPORT || m == CompanionMode.DEFEND)
                && companion.getRandom().nextInt(4) == 0);
        if (m == CompanionMode.DEFEND || m == CompanionMode.SUPPORT) {
            // defend/support only engage monsters close to the owner
            if (!hunts) return false;
            if (!super.canUse()) return false;
            var owner = companion.getOwnerPlayer();
            return owner != null && target != null && target.distanceToSqr(owner) < 10 * 10;
        }
        return hunts && super.canUse();
    }

    @Override
    protected double getFollowDistance() {
        // called from the super constructor before 'companion' is assigned: use the mob field
        return this.mob instanceof CompanionEntity c && c.getMode() == CompanionMode.AGGRESSIVE ? 16.0 : 10.0;
    }
}
