package com.animegacha.character.ai;

import com.animegacha.character.CompanionEntity;
import com.animegacha.config.AGConfig;
import com.animegacha.util.SafeTeleport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * Runs the job given from chat: walk to the nearest suitable block/item/animal, work on it, repeat, then come back
 * and hand everything over. Fighting has priority (the goal pauses while the companion has a target).
 */
public class CompanionWorkGoal extends net.minecraft.world.entity.ai.goal.Goal {
    private static final double REACH = 4.2;

    static final boolean DEBUG = Boolean.getBoolean("animegacha.debugWork");
    static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("AnimeGacha/Work");

    private final CompanionEntity mob;
    private BlockPos block;
    private Entity entity;
    private int breakTicks, breakNeeded, repath, searchCooldown, approachTicks, attackCooldown;
    private double bestDist;
    private final Set<Long> skipped = new HashSet<>();

    public CompanionWorkGoal(CompanionEntity mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return mob.getWork() != WorkTask.NONE && mob.getTarget() == null && mob.getOwnerPlayer() != null;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        clearTarget();
        searchCooldown = 0;
    }

    @Override
    public void stop() {
        abortBreaking();
        mob.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        Player owner = mob.getOwnerPlayer();
        if (owner == null || !(mob.level() instanceof ServerLevel level)) return;
        WorkTask task = mob.getWork();
        if (mob.workTicks == 0) skipped.clear();
        mob.workTicks++;
        if (owner.level() != mob.level()) {
            mob.finishWork(true);
            return;
        }
        if (task == WorkTask.COME || task == WorkTask.RETURN) {
            goToOwner(owner, task);
            return;
        }
        double far = Math.max(48, AGConfig.WORK_RADIUS.get() * 3);
        if (mob.workTicks > AGConfig.WORK_MAX_SECONDS.get() * 20 || mob.workDone >= AGConfig.WORK_MAX_ACTIONS.get()
                || mob.isCarryFull() || mob.distanceToSqr(owner) > far * far) {
            if (DEBUG) LOG.info("[work] {} {}: limit reached (ticks {}, done {})", mob.getName().getString(), task, mob.workTicks, mob.workDone);
            mob.finishWork(true);
            return;
        }
        if (block == null && entity == null) {
            if (--searchCooldown > 0) return;
            searchCooldown = 20;
            if (!WorkScanner.find(this, level, task)) {
                if (DEBUG) LOG.info("[work] {} {}: nothing left (done {})", mob.getName().getString(), task, mob.workDone);
                mob.finishWork(true);
            }
            return;
        }
        if (entity != null) workEntity(level);
        else workBlock(level, task);
    }

    // ------------------------------------------------------------------ targets (set by WorkScanner)

    CompanionEntity mob() {
        return mob;
    }

    boolean isSkipped(BlockPos p) {
        return skipped.contains(p.asLong());
    }

    boolean isSkipped(Entity e) {
        return skipped.contains((long) e.getId() ^ 0x5A5A_0000_0000L);
    }

    void targetBlock(BlockPos p) {
        clearTarget();
        block = p.immutable();
    }

    void targetEntity(Entity e) {
        clearTarget();
        entity = e;
    }

    private void skipCurrent() {
        if (DEBUG) LOG.info("[work] {} skips {} {} (no progress), at {}", mob.getName().getString(), block, entity, mob.blockPosition());
        if (block != null) skipped.add(block.asLong());
        if (entity != null) skipped.add((long) entity.getId() ^ 0x5A5A_0000_0000L);
        abortBreaking();
        clearTarget();
    }

    private void clearTarget() {
        block = null;
        entity = null;
        breakTicks = 0;
        breakNeeded = 0;
        repath = 0;
        approachTicks = 0;
        bestDist = Double.MAX_VALUE;
    }

    private void abortBreaking() {
        if (block != null && breakTicks > 0) mob.level().destroyBlockProgress(mob.getId(), block, -1);
    }

    // ------------------------------------------------------------------ movement helpers

    /** Walk towards {@code target}; returns false (and skips the target) when no progress is made for 8 seconds. */
    private boolean approach(Vec3 target) {
        double d = mob.position().distanceToSqr(target);
        if (d < bestDist - 0.5) {
            bestDist = d;
            approachTicks = 0;
        } else if (++approachTicks > 160) {
            skipCurrent();
            return false;
        }
        if (--repath <= 0) {
            repath = 15;
            mob.getNavigation().moveTo(target.x, target.y, target.z, 1.05);
        }
        return true;
    }

    private void goToOwner(Player owner, WorkTask task) {
        mob.getLookControl().setLookAt(owner, 10F, mob.getMaxHeadXRot());
        double d = mob.distanceToSqr(owner);
        if (d < 3.2 * 3.2) {
            mob.getNavigation().stop();
            mob.arriveAtOwner(task);
            return;
        }
        double tp = AGConfig.TELEPORT_DISTANCE.get();
        if (d > tp * tp || mob.workTicks > 20 * 40) {
            SafeTeleport.nearOwner(mob, owner);
            return;
        }
        if (--repath <= 0) {
            repath = 10;
            if (!mob.getNavigation().moveTo(owner, 1.15)) SafeTeleport.nearOwner(mob, owner);
        }
    }

    // ------------------------------------------------------------------ block work

    private void workBlock(ServerLevel level, WorkTask task) {
        BlockState st = level.getBlockState(block);
        if (!WorkScanner.stillValid(this, level, task, block, st)) {
            abortBreaking();
            clearTarget();
            return;
        }
        Vec3 center = Vec3.atCenterOf(block);
        double reach = mob.getEyePosition().distanceTo(center);
        if (reach > REACH || !canSee(level, center)) {
            breakTicks = 0;
            approach(standSpot(center));
            return;
        }
        mob.getNavigation().stop();
        mob.getLookControl().setLookAt(center.x, center.y, center.z);
        if (breakNeeded == 0) breakNeeded = WorkScanner.breakTicks(mob, level, block, st, task);
        breakTicks++;
        if (breakTicks % 5 == 1) mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        int stage = (int) (10F * breakTicks / Math.max(1, breakNeeded));
        if (breakNeeded > 4) level.destroyBlockProgress(mob.getId(), block, Math.min(9, stage));
        if (breakTicks >= breakNeeded) {
            level.destroyBlockProgress(mob.getId(), block, -1);
            boolean ok = WorkScanner.harvest(mob, level, task, block, st);
            if (DEBUG) LOG.info("[work] {} {} {} -> {}", mob.getName().getString(), task, block, ok);
            if (ok) mob.workDone++;
            else skipped.add(block.asLong());
            clearTarget();
            searchCooldown = 2;
        }
    }

    private Vec3 standSpot(Vec3 center) {
        // aim at the free neighbour closest to the companion so the path ends next to the block, not inside the wall
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (Direction dir : Direction.values()) {
            BlockPos n = block.relative(dir);
            if (!mob.level().getBlockState(n).isAir() && !mob.level().getBlockState(n).getCollisionShape(mob.level(), n).isEmpty()) continue;
            double d = n.distToCenterSqr(mob.position());
            if (d < bd) {
                bd = d;
                best = n;
            }
        }
        if (best == null) return center;
        // stand on the floor below a free neighbour
        BlockPos floor = best;
        for (int i = 0; i < 4 && mob.level().getBlockState(floor.below()).getCollisionShape(mob.level(), floor.below()).isEmpty(); i++) floor = floor.below();
        return Vec3.atBottomCenterOf(floor);
    }

    /** True when any face of the target block can be seen from the eyes (diagonal corners must not block it). */
    private boolean canSee(ServerLevel level, Vec3 center) {
        Vec3 eye = mob.getEyePosition();
        for (Direction d : Direction.values()) {
            Vec3 face = center.add(d.getStepX() * 0.5, d.getStepY() * 0.5, d.getStepZ() * 0.5);
            net.minecraft.world.phys.BlockHitResult hit = level.clip(new net.minecraft.world.level.ClipContext(eye, face,
                    net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, mob));
            if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS || hit.getBlockPos().equals(block)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ entity work (food items, game animals)

    private void workEntity(ServerLevel level) {
        if (!entity.isAlive() || entity.level() != level) {
            clearTarget();
            searchCooldown = 10; // let fresh drops settle
            return;
        }
        if (entity instanceof ItemEntity item) {
            if (mob.distanceToSqr(item) < 1.8 * 1.8) {
                ItemStack rest = mob.carry().addItem(item.getItem().copy());
                mob.take(item, item.getItem().getCount() - rest.getCount());
                if (rest.isEmpty()) item.discard();
                else item.setItem(rest);
                mob.workDone++;
                clearTarget();
                searchCooldown = 2;
            } else {
                approach(item.position());
            }
            return;
        }
        if (entity instanceof Animal animal) {
            if (!WorkScanner.huntable(this, animal)) {
                clearTarget();
                return;
            }
            mob.getLookControl().setLookAt(animal, 30F, 30F);
            double reach = mob.getBbWidth() * 2F * mob.getBbWidth() * 2F + animal.getBbWidth();
            if (mob.distanceToSqr(animal) <= Math.max(reach, 2.6 * 2.6)) {
                mob.getNavigation().stop();
                if (--attackCooldown <= 0) {
                    attackCooldown = 16;
                    mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    mob.doHurtTarget(animal);
                    if (!animal.isAlive()) {
                        mob.workDone++;
                        clearTarget();
                        searchCooldown = 15;
                    }
                }
            } else {
                approach(animal.position());
            }
        }
    }

    // used by the scanner for a cheap "is something still edible here" check
    static boolean edible(ItemStack s) {
        return s.isEdible() && !s.is(Items.ROTTEN_FLESH) && !s.is(Items.SPIDER_EYE) && !s.is(Items.POISONOUS_POTATO);
    }

    static AABB around(LivingEntity e, double r) {
        return e.getBoundingBox().inflate(r, r / 2, r);
    }

    static List<BlockPos> sortedByDistance(List<BlockPos> list, Vec3 from) {
        list.sort(Comparator.comparingDouble(p -> p.distToCenterSqr(from)));
        return list;
    }
}
