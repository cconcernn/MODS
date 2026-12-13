package com.animegacha.character.ai;

import com.animegacha.character.CompanionEntity;
import com.animegacha.config.AGConfig;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.level.BlockEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Finding and working job targets. All server side. */
public final class WorkScanner {
    private static final GameProfile PROFILE = new GameProfile(UUID.nameUUIDFromBytes("animegacha:companion".getBytes()), "[AnimeGacha Companion]");

    private WorkScanner() {}

    // ------------------------------------------------------------------ search

    /** Picks the next target for {@code task}; false when there is nothing left to do nearby. */
    static boolean find(CompanionWorkGoal goal, ServerLevel level, WorkTask task) {
        CompanionEntity mob = goal.mob();
        if (task == WorkTask.FIND_FOOD) {
            ItemEntity food = nearestFoodItem(goal, level);
            if (food != null) {
                goal.targetEntity(food);
                return true;
            }
            if (mob.carriedFood() >= 12) return false;
        }
        boolean blocksAllowed = AGConfig.WORK_BREAK_BLOCKS.get();
        if (blocksAllowed) {
            BlockPos p = nearestBlock(goal, level, task);
            if (p != null) {
                goal.targetBlock(p);
                return true;
            }
        }
        if (task == WorkTask.FIND_FOOD && AGConfig.WORK_HUNTING.get()) {
            int r = AGConfig.WORK_RADIUS.get();
            Animal best = null;
            double bd = Double.MAX_VALUE;
            for (Animal a : level.getEntitiesOfClass(Animal.class, CompanionWorkGoal.around(mob, r), a -> huntable(goal, a))) {
                double d = a.distanceToSqr(mob);
                if (d < bd) {
                    bd = d;
                    best = a;
                }
            }
            if (best != null) {
                goal.targetEntity(best);
                return true;
            }
        }
        return false;
    }

    private static ItemEntity nearestFoodItem(CompanionWorkGoal goal, ServerLevel level) {
        CompanionEntity mob = goal.mob();
        ItemEntity best = null;
        double bd = Double.MAX_VALUE;
        for (ItemEntity ie : level.getEntitiesOfClass(ItemEntity.class, CompanionWorkGoal.around(mob, AGConfig.WORK_RADIUS.get()),
                ie -> ie.isAlive() && !ie.hasPickUpDelay() && CompanionWorkGoal.edible(ie.getItem()) && !goal.isSkipped(ie))) {
            double d = ie.distanceToSqr(mob);
            if (d < bd) {
                bd = d;
                best = ie;
            }
        }
        return best;
    }

    private static BlockPos nearestBlock(CompanionWorkGoal goal, ServerLevel level, WorkTask task) {
        CompanionEntity mob = goal.mob();
        int r = AGConfig.WORK_RADIUS.get();
        int ry = Math.max(3, r / 2);
        BlockPos c = mob.blockPosition();
        Vec3 from = mob.position();
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = -ry; dy <= ry; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    m.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
                    double d = m.distToCenterSqr(from);
                    // vertical distance counts double: climbing is slower than walking
                    d += dy * dy;
                    if (d >= bd || !level.isLoaded(m)) continue;
                    BlockState st = level.getBlockState(m);
                    if (st.isAir() || goal.isSkipped(m)) continue;
                    if (matches(mob, level, task, m, st)) {
                        bd = d;
                        best = m.immutable();
                    }
                }
            }
        }
        return best;
    }

    static boolean stillValid(CompanionWorkGoal goal, ServerLevel level, WorkTask task, BlockPos p, BlockState st) {
        return !st.isAir() && !goal.isSkipped(p) && matches(goal.mob(), level, task, p, st);
    }

    public static boolean matches(CompanionEntity mob, ServerLevel level, WorkTask task, BlockPos p, BlockState st) {
        return switch (task) {
            case MINE -> st.is(Tags.Blocks.ORES) && exposed(level, p) && canDropWith(tool(mob, task), st);
            case HARVEST -> ripeCrop(st);
            case FIND_FOOD -> ripeCrop(st) && st.getBlock().asItem() != Items.AIR || ripeBerries(st);
            case CHOP_WOOD -> st.is(BlockTags.LOGS) && !level.getBlockState(p.below()).is(BlockTags.LOGS) && naturalTree(level, p);
            default -> false;
        };
    }

    private static boolean ripeCrop(BlockState st) {
        return st.getBlock() instanceof CropBlock crop && crop.isMaxAge(st);
    }

    private static boolean ripeBerries(BlockState st) {
        return st.getBlock() instanceof SweetBerryBushBlock && st.getValue(SweetBerryBushBlock.AGE) >= 2;
    }

    private static boolean exposed(ServerLevel level, BlockPos p) {
        for (Direction d : Direction.values()) {
            BlockState n = level.getBlockState(p.relative(d));
            if (n.isAir()) return true;
        }
        return false;
    }

    /** A log column topped by leaves that grew naturally (player-placed leaves are persistent): never a house wall. */
    private static boolean naturalTree(ServerLevel level, BlockPos base) {
        BlockPos top = base;
        for (int i = 0; i < 20 && level.getBlockState(top.above()).is(BlockTags.LOGS); i++) top = top.above();
        for (BlockPos q : BlockPos.betweenClosed(top.offset(-2, -1, -2), top.offset(2, 2, 2))) {
            BlockState s = level.getBlockState(q);
            if (s.getBlock() instanceof LeavesBlock && s.hasProperty(LeavesBlock.PERSISTENT) && !s.getValue(LeavesBlock.PERSISTENT)) return true;
        }
        return false;
    }

    static boolean huntable(CompanionWorkGoal goal, Animal a) {
        if (!a.isAlive() || a.isBaby() || a.hasCustomName() || a.isLeashed() || a.isVehicle() || goal.isSkipped(a)) return false;
        if (!GAME_TYPES.contains(a.getType()) && !a.getType().is(GAME_TAG)) return false;
        // leave a breeding pair of every kind
        int same = a.level().getEntitiesOfClass(Animal.class, a.getBoundingBox().inflate(24), o -> o.getType() == a.getType() && !o.isBaby() && o.isAlive()).size();
        return same > 2;
    }

    /** Datapacks can add more huntable animals with the tag animegacha:companion_game. */
    private static final net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> GAME_TAG =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, new net.minecraft.resources.ResourceLocation("animegacha", "companion_game"));

    private static final java.util.Set<net.minecraft.world.entity.EntityType<?>> GAME_TYPES = java.util.Set.of(
            net.minecraft.world.entity.EntityType.COW, net.minecraft.world.entity.EntityType.PIG, net.minecraft.world.entity.EntityType.CHICKEN,
            net.minecraft.world.entity.EntityType.SHEEP, net.minecraft.world.entity.EntityType.RABBIT, net.minecraft.world.entity.EntityType.MOOSHROOM);

    // ------------------------------------------------------------------ tools & breaking

    /** The companion's held tool if it fits the job; otherwise a stone-tier stand-in (no diamond ore with bare hands). */
    static ItemStack tool(CompanionEntity mob, WorkTask task) {
        ItemStack held = mob.getMainHandItem();
        if (task == WorkTask.MINE) {
            return held.getItem() instanceof DiggerItem && held.isCorrectToolForDrops(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState())
                    ? held : new ItemStack(Items.STONE_PICKAXE);
        }
        if (task == WorkTask.CHOP_WOOD) {
            return held.getItem() instanceof net.minecraft.world.item.AxeItem ? held : new ItemStack(Items.STONE_AXE);
        }
        return ItemStack.EMPTY;
    }

    private static boolean canDropWith(ItemStack tool, BlockState st) {
        return !st.requiresCorrectToolForDrops() || tool.isCorrectToolForDrops(st);
    }

    static int breakTicks(CompanionEntity mob, ServerLevel level, BlockPos p, BlockState st, WorkTask task) {
        float hardness = st.getDestroySpeed(level, p);
        if (hardness <= 0) return 4;
        ItemStack tool = tool(mob, task);
        float speed = tool.isEmpty() ? 1F : Math.max(1F, tool.getDestroySpeed(st));
        return Math.max(6, Math.round(hardness * 30F / speed));
    }

    private static FakePlayer fake(ServerLevel level, CompanionEntity mob) {
        FakePlayer fp = FakePlayerFactory.get(level, PROFILE);
        fp.setPos(mob.getX(), mob.getY(), mob.getZ());
        return fp;
    }

    /** Lets protection / claim mods veto the change. */
    private static boolean allowed(ServerLevel level, CompanionEntity mob, BlockPos p, BlockState st) {
        if (!AGConfig.WORK_BREAK_BLOCKS.get()) return false;
        BlockEvent.BreakEvent ev = new BlockEvent.BreakEvent(level, p, st, fake(level, mob));
        return !MinecraftForge.EVENT_BUS.post(ev);
    }

    /** Does the actual work on a reached block. Returns false when it was not allowed / nothing happened. */
    public static boolean harvest(CompanionEntity mob, ServerLevel level, WorkTask task, BlockPos p, BlockState st) {
        if (!allowed(level, mob, p, st)) {
            mob.reportBlocked();
            return false;
        }
        if (st.getBlock() instanceof SweetBerryBushBlock) {
            int age = st.getValue(SweetBerryBushBlock.AGE);
            int n = 1 + level.random.nextInt(2) + (age >= 3 ? 1 : 0);
            mob.store(new ItemStack(Items.SWEET_BERRIES, n), p);
            level.setBlock(p, st.setValue(SweetBerryBushBlock.AGE, 1), Block.UPDATE_CLIENTS);
            level.playSound(null, p, net.minecraft.sounds.SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, net.minecraft.sounds.SoundSource.BLOCKS, 1F, 0.9F + level.random.nextFloat() * 0.2F);
            return true;
        }
        breakOne(mob, level, task, p, st);
        if (st.getBlock() instanceof CropBlock crop) {
            mob.replant(level, p, crop);
        } else if (task == WorkTask.CHOP_WOOD) {
            // fell the rest of the trunk above (each log is checked by protection mods separately)
            BlockPos up = p.above();
            for (int i = 0; i < 24; i++, up = up.above()) {
                BlockState s = level.getBlockState(up);
                if (!s.is(BlockTags.LOGS) || !allowed(level, mob, up, s)) break;
                breakOne(mob, level, task, up, s);
            }
        }
        return true;
    }

    private static void breakOne(CompanionEntity mob, ServerLevel level, WorkTask task, BlockPos p, BlockState st) {
        ItemStack tool = tool(mob, task);
        BlockEntity be = level.getBlockEntity(p);
        List<ItemStack> drops = new ArrayList<>(Block.getDrops(st, level, p, be, mob, tool));
        level.destroyBlock(p, false, mob);
        if (task == WorkTask.MINE) {
            int xp = st.getExpDrop(level, level.random, p, tool.getEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.BLOCK_FORTUNE),
                    tool.getEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH));
            if (xp > 0) st.getBlock().popExperience(level, p, xp);
        }
        for (ItemStack d : drops) mob.store(d, p);
    }
}
