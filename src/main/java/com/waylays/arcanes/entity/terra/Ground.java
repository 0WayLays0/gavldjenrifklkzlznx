package com.waylays.arcanes.entity.terra;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * What Earth and Stone magic reads of the land, on both sides alike: where the ground lies, the way a wave runs over it,
 * how much rock and soil there is about, and what is too frail to stop a lance.
 */
public final class Ground {
    private Ground() {}

    /** The top of the ground nearest to {@code pos}, at most {@code up} blocks over it or {@code down} under it; null: none. */
    @Nullable
    public static Vec3 at(Level level, Vec3 pos, int up, int down) {
        BlockPos base = BlockPos.containing(pos.x, pos.y + .01, pos.z);
        for (int k = 0; k <= Math.max(up, down); k++) {
            for (int side = 0; side < (k == 0 ? 1 : 2); side++) {
                if (side == 0 ? k > down : k > up) {
                    continue;
                }
                BlockPos feet = base.above(side == 0 ? -k : k), below = feet.below();
                VoxelShape floor = level.getBlockState(below).getCollisionShape(level, below);
                if (!floor.isEmpty() && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()) {
                    return new Vec3(pos.x, below.getY() + floor.max(Direction.Axis.Y), pos.z);
                }
            }
        }
        return null;
    }

    /** As {@link #at}, {@code pos} itself where there is none. */
    public static Vec3 near(Level level, Vec3 pos, int up, int down) {
        Vec3 found = at(level, pos, up, down);
        return found == null ? pos : found;
    }

    /** The way a wave runs over the ground from {@code start} along {@code dir}, a point each block: a cliff or a wall ends it. */
    public static List<Vec3> path(Level level, Vec3 start, Vec3 dir, int length) {
        List<Vec3> out = new ArrayList<>();
        Vec3 at = near(level, start, 1, 2);
        Vec3 step = new Vec3(dir.x, 0, dir.z).normalize();
        for (int k = 0; k < length; k++) {
            Vec3 next = at(level, at.add(step), 1, 3);
            if (next == null) {
                break;
            }
            out.add(next);
            at = next;
        }
        return out;
    }

    /** Whether {@code s} is rock or soil: what this magic draws on. */
    public static boolean isEarth(BlockState s) {
        return isRock(s) || s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(Blocks.GRAVEL) || s.is(Blocks.CLAY) || s.is(Blocks.DIRT_PATH);
    }

    /** Whether {@code s} is stone, whatever its kind: known by its tags, else by what it sounds like and how hard it is. */
    public static boolean isRock(BlockState s) {
        if (s.isAir()) {
            return false;
        }
        if (s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.BASE_STONE_NETHER) || s.is(BlockTags.STONE_BRICKS) || s.is(BlockTags.TERRACOTTA)) {
            return true;
        }
        SoundType sound = s.getSoundType();
        return s.is(BlockTags.MINEABLE_WITH_PICKAXE) && (sound == SoundType.STONE || sound == SoundType.DEEPSLATE || sound == SoundType.TUFF
                || sound == SoundType.BASALT || sound == SoundType.CALCITE || sound == SoundType.AMETHYST || sound == SoundType.NETHERRACK
                || sound == SoundType.DRIPSTONE_BLOCK || sound == SoundType.POLISHED_DEEPSLATE || sound == SoundType.DEEPSLATE_BRICKS);
    }

    /** How many blocks of rock there are within {@code r} blocks of {@code at} (stops counting at {@code enough}). */
    public static int rocksNear(Level level, Vec3 at, int r, int enough) {
        int n = 0;
        BlockPos c = BlockPos.containing(at);
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, -3, -r), c.offset(r, 3, r))) {
            if (isRock(level.getBlockState(p)) && ++n >= enough) {
                break;
            }
        }
        return n;
    }

    /** How much of the ground under {@code at} is rock and soil: 0 (a void, a sea, planks) to 1 (solid earth all the way). */
    public static float matter(Level level, Vec3 at) {
        int n = 0, all = 0;
        BlockPos c = BlockPos.containing(at);
        for (int x = -6; x <= 6; x += 2) {
            for (int z = -6; z <= 6; z += 2) {
                if (x * x + z * z > 45) {
                    continue;
                }
                for (int y = -1; y >= -6; y--) {
                    all++;
                    if (isEarth(level.getBlockState(c.offset(x, y, z)))) {
                        n++;
                    }
                }
            }
        }
        return all == 0 ? 0 : n / (float) all;
    }

    /** Too frail to stop a lance of stone: glass, leaves, ice, what breaks at a touch. */
    public static boolean isFrail(Level level, BlockPos pos, BlockState s) {
        if (s.isAir() || s.hasBlockEntity()) {
            return false;
        }
        float hard = s.getDestroySpeed(level, pos);
        return hard >= 0 && (s.getBlock() instanceof LeavesBlock || s.getSoundType() == SoundType.GLASS && hard <= .5f || s.is(BlockTags.ICE) && hard <= .5f || hard <= .3f);
    }
}
