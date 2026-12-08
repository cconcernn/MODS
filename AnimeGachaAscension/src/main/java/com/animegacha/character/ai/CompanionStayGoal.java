package com.animegacha.character.ai;

import com.animegacha.character.CompanionEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** WAIT mode: stay in place (still defends itself through melee if attacked adjacently). */
public class CompanionStayGoal extends Goal {
    private final CompanionEntity mob;

    public CompanionStayGoal(CompanionEntity mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return mob.getMode() == CompanionMode.WAIT && !mob.isInWater() && mob.onGround();
    }

    @Override
    public void start() {
        mob.getNavigation().stop();
    }
}
