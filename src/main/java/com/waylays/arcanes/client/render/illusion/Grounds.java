package com.waylays.arcanes.client.render.illusion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.HashMap;
import java.util.Map;

/** How high the true ground is round a scene, block by block: what is laid over it follows it. */
final class Grounds {
    /** How far above and below the scene it is looked for, and how often anew, in ticks. */
    private static final int ABOVE = 3, BELOW = 7, EVERY = 40;
    private static final Map<Integer, Grounds> ALL = new HashMap<>();

    /** Its first corner, and how many blocks along. */
    final int x0, z0, n;
    private final float[] high;
    private final long at;

    private Grounds(Entity scene, int reach) {
        BlockGetter level = scene.level();
        n = reach * 2 + 1;
        x0 = Mth.floor(scene.getX()) - reach;
        z0 = Mth.floor(scene.getZ()) - reach;
        high = new float[n * n];
        at = scene.level().getGameTime();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int top = Mth.floor(scene.getY() + .01) + ABOVE;
        for (int i = 0; i < n * n; i++) {
            high[i] = Float.NaN;
            boolean open = false;
            for (int y = top; y >= top - ABOVE - BELOW; y--) {
                p.set(x0 + i % n, y, z0 + i / n);
                BlockState state = level.getBlockState(p);
                // One stands under trees, not on them
                VoxelShape shape = state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) ? Shapes.empty() : state.getCollisionShape(level, p);
                if (shape.isEmpty()) {
                    open = true;
                } else if (open) {
                    high[i] = (float) (y + shape.max(Direction.Axis.Y) - scene.getY());
                    break;
                }
            }
        }
    }

    /** That round {@code scene}, {@code reach} blocks each way. */
    static Grounds of(Entity scene, int reach) {
        long now = scene.level().getGameTime();
        Grounds g = ALL.get(scene.getId());
        if (g == null || g.n != reach * 2 + 1 || Math.abs(now - g.at) >= EVERY || g.x0 != Mth.floor(scene.getX()) - reach || g.z0 != Mth.floor(scene.getZ()) - reach) {
            g = new Grounds(scene, reach);
            ALL.put(scene.getId(), g);
        }
        return g;
    }

    /** How high over the scene's own feet the ground is in the column (i, j) from its first corner (not a number: none in sight). */
    float high(int i, int j) {
        return i < 0 || j < 0 || i >= n || j >= n ? Float.NaN : high[j * n + i];
    }

    static void prune(long now) {
        if (!ALL.isEmpty()) {
            ALL.values().removeIf(g -> Math.abs(now - g.at) > EVERY * 3);
        }
    }

    static void clear() {
        ALL.clear();
    }
}
