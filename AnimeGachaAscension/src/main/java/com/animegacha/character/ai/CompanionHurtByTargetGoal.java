package com.animegacha.character.ai;

import com.animegacha.character.CompanionEntity;
import com.animegacha.util.AbilityTargeting;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;

import java.util.EnumSet;

/** Retaliate against attackers (never against allies). */
public class CompanionHurtByTargetGoal extends TargetGoal {
    private final CompanionEntity companion;
    private int timestamp;

    public CompanionHurtByTargetGoal(CompanionEntity mob) {
        super(mob, true);
        this.companion = mob;
        this.setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (companion.getMode() == CompanionMode.PASSIVE) return false;
        LivingEntity attacker = mob.getLastHurtByMob();
        if (attacker == null || mob.getLastHurtByMobTimestamp() == timestamp) return false;
        if (!AbilityTargeting.isEnemy(companion, attacker)) return false;
        return canAttack(attacker, TargetingConditions.forCombat().ignoreLineOfSight().ignoreInvisibilityTesting());
    }

    @Override
    public void start() {
        mob.setTarget(mob.getLastHurtByMob());
        timestamp = mob.getLastHurtByMobTimestamp();
        unseenMemoryTicks = 300;
        super.start();
    }
}
