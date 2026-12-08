package com.animegacha.character.ai;

import com.animegacha.character.CompanionEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

public class CompanionMeleeGoal extends MeleeAttackGoal {
    private final CompanionEntity companion;

    public CompanionMeleeGoal(CompanionEntity mob, double speed, boolean followUnseen) {
        super(mob, speed, followUnseen);
        this.companion = mob;
    }

    @Override
    public boolean canUse() {
        return companion.getMode() != CompanionMode.WAIT && companion.getMode() != CompanionMode.PASSIVE && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return companion.getMode() != CompanionMode.WAIT && companion.getMode() != CompanionMode.PASSIVE && super.canContinueToUse();
    }
}
