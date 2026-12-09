package com.animegacha.character.ai;

import com.animegacha.character.CompanionEntity;
import com.animegacha.config.AGConfig;
import com.animegacha.util.SafeTeleport;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

/** Follows the owner, re-paths every 10 ticks and teleports safely when no route exists or the gap is too big. */
public class CompanionFollowOwnerGoal extends Goal {
    private final CompanionEntity mob;
    private final double speed;
    private final float startDist;
    private final float stopDist;
    private Player owner;
    private int timeToRecalcPath;
    private int stuckTicks;

    public CompanionFollowOwnerGoal(CompanionEntity mob, double speed, float startDist, float stopDist) {
        this.mob = mob;
        this.speed = speed;
        this.startDist = startDist;
        this.stopDist = stopDist;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!mob.getMode().follows()) return false;
        Player p = mob.getOwnerPlayer();
        if (p == null || p.isSpectator()) return false;
        double d = mob.distanceToSqr(p);
        if (mob.getTarget() != null && d < 16 * 16) return false;
        if (d < startDist * startDist) return false;
        this.owner = p;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (owner == null || !mob.getMode().follows() || owner.isRemoved()) return false;
        if (mob.getTarget() != null && mob.distanceToSqr(owner) < 16 * 16) return false;
        return mob.distanceToSqr(owner) > stopDist * stopDist;
    }

    @Override
    public void start() {
        timeToRecalcPath = 0;
        stuckTicks = 0;
    }

    @Override
    public void stop() {
        owner = null;
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (owner == null) return;
        // Look at the owner only when close; while running after them the head faces the path (LookControl
        // returns the head to the body direction by itself when no look target is set).
        if (mob.distanceToSqr(owner) < 7.0 * 7.0) mob.getLookControl().setLookAt(owner, 10.0F, mob.getMaxHeadXRot());
        if (--timeToRecalcPath > 0) return;
        timeToRecalcPath = adjustedTickDelay(10);
        double tp = AGConfig.TELEPORT_DISTANCE.get();
        PathNavigation nav = mob.getNavigation();
        if (mob.distanceToSqr(owner) >= tp * tp) {
            SafeTeleport.nearOwner(mob, owner);
            return;
        }
        boolean moving = nav.moveTo(owner, owner.isSprinting() ? speed * 1.3 : speed);
        if (!moving || nav.isStuck()) {
            if (++stuckTicks >= 4) {
                SafeTeleport.nearOwner(mob, owner);
                stuckTicks = 0;
            }
        } else {
            stuckTicks = 0;
        }
    }
}
