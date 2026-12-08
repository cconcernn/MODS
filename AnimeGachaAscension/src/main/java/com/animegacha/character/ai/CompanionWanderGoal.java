package com.animegacha.character.ai;

import com.animegacha.character.CompanionEntity;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;

/** WANDER mode: freely walks around its base (restricted to 12 blocks around the spot it was told to stay). */
public class CompanionWanderGoal extends WaterAvoidingRandomStrollGoal {
    private final CompanionEntity companion;

    public CompanionWanderGoal(CompanionEntity mob, double speed) {
        super(mob, speed);
        this.companion = mob;
    }

    @Override
    public boolean canUse() {
        return companion.getMode() == CompanionMode.WANDER && super.canUse();
    }
}
