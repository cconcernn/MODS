package com.animegacha.character.ai;

import com.animegacha.character.CompanionEntity;
import com.animegacha.util.AbilityTargeting;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

/**
 * defensive=true: attack whoever hurt the owner. defensive=false: attack what the owner attacks.
 * Never targets allies (owner, party, pets, other players unless PvP is enabled).
 */
public class CompanionOwnerTargetGoal extends TargetGoal {
    private final CompanionEntity companion;
    private final boolean defensive;
    private LivingEntity candidate;
    private int timestamp;

    public CompanionOwnerTargetGoal(CompanionEntity mob, boolean defensive) {
        super(mob, false);
        this.companion = mob;
        this.defensive = defensive;
        this.setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        CompanionMode mode = companion.getMode();
        if (mode == CompanionMode.PASSIVE || mode == CompanionMode.WAIT) return false;
        Player owner = companion.getOwnerPlayer();
        if (owner == null) return false;
        if (defensive) {
            candidate = owner.getLastHurtByMob();
            int ts = owner.getLastHurtByMobTimestamp();
            if (ts == timestamp) return false;
            if (candidate == null || !AbilityTargeting.isEnemy(companion, candidate)) return false;
            return canAttack(candidate, TargetingConditions.DEFAULT);
        } else {
            candidate = owner.getLastHurtMob();
            int ts = owner.getLastHurtMobTimestamp();
            if (ts == timestamp) return false;
            if (candidate == null || !AbilityTargeting.isEnemy(companion, candidate)) return false;
            return canAttack(candidate, TargetingConditions.DEFAULT);
        }
    }

    @Override
    public void start() {
        mob.setTarget(candidate);
        Player owner = companion.getOwnerPlayer();
        if (owner != null) timestamp = defensive ? owner.getLastHurtByMobTimestamp() : owner.getLastHurtMobTimestamp();
        super.start();
    }
}
