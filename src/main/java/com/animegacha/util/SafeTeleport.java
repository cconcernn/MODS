package com.animegacha.util;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;

/** Safe destination search: solid floor, no lava/fire/powder snow, free space. Only checks a handful of blocks. */
public final class SafeTeleport {
    private SafeTeleport() {}

    public static boolean nearOwner(PathfinderMob mob, Entity owner) {
        BlockPos base = owner.blockPosition();
        for (int i = 0; i < 12; i++) {
            int dx = mob.getRandom().nextIntBetweenInclusive(-3, 3);
            int dz = mob.getRandom().nextIntBetweenInclusive(-3, 3);
            if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
            for (int dy = 1; dy >= -1; dy--) {
                BlockPos p = base.offset(dx, dy, dz);
                if (isSafe(mob, p)) {
                    mob.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, mob.getYRot(), mob.getXRot());
                    mob.getNavigation().stop();
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isSafe(PathfinderMob mob, BlockPos pos) {
        Level level = mob.level();
        if (!level.isLoaded(pos)) return false;
        BlockPathTypes type = WalkNodeEvaluator.getBlockPathTypeStatic(level, pos.mutable());
        if (type != BlockPathTypes.WALKABLE) return false;
        BlockState below = level.getBlockState(pos.below());
        if (below.getBlock() instanceof LeavesBlock) return false;
        FluidState fluid = level.getFluidState(pos);
        if (!fluid.isEmpty()) return false;
        BlockPos delta = pos.subtract(mob.blockPosition());
        return level.noCollision(mob, mob.getBoundingBox().move(delta));
    }

    /** Finds a safe landing spot along a direction (for blink abilities); returns null if none. */
    public static Vec3 findAlong(PathfinderMob mob, Vec3 from, Vec3 dir, double maxDist) {
        for (double d = maxDist; d >= 1.0; d -= 0.75) {
            Vec3 t = from.add(dir.scale(d));
            BlockPos p = BlockPos.containing(t);
            for (int dy = 1; dy >= -1; dy--) {
                if (isSafe(mob, p.above(dy))) return Vec3.atBottomCenterOf(p.above(dy));
            }
        }
        return null;
    }
}
