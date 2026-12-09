package com.waylays.arcanes.client.render.blocks;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * A build of blocks, the way a player builds: blocks set one by one or by shapes on a grid, a later one replacing what
 * stood there. Each may glow (lit at full brightness), carry a tag (which part of the build it is) and a key (when it
 * shows, for builds that rise block by block). Made once, then compiled into a {@link BlockMesh}.
 */
public final class Voxels {
    /** Picks the block for a spot of a shape (null: leave it empty). */
    @FunctionalInterface
    public interface Fill {
        BlockState at(int x, int y, int z, RandomSource random);
    }

    final List<BlockState> states = new ArrayList<>();
    final List<int[]> spots = new ArrayList<>();
    final List<float[]> keys = new ArrayList<>();
    private final Long2IntOpenHashMap index = new Long2IntOpenHashMap();
    /** A seeded random source for the shapes' fills (the same build each time). */
    public final RandomSource random;
    private int last = -1;

    public Voxels(long seed) {
        this.random = RandomSource.create(seed);
        index.defaultReturnValue(-1);
    }

    public int size() {
        return states.size();
    }

    /** Sets a block (replacing what was there); null removes it. */
    public Voxels put(int x, int y, int z, BlockState state) {
        long at = BlockPos.asLong(x, y, z);
        int i = index.get(at);
        if (state == null) {
            if (i >= 0) {
                states.set(i, null);
            }
            last = -1;
            return this;
        }
        if (i < 0) {
            i = states.size();
            states.add(state);
            spots.add(new int[] {x, y, z, 0, 0});
            keys.add(new float[] {y});
            index.put(at, i);
        } else {
            states.set(i, state);
            int[] s = spots.get(i);
            s[3] = 0;
            s[4] = 0;
            keys.get(i)[0] = y;
        }
        last = i;
        return this;
    }

    /** The block set at a spot, or null. */
    public BlockState get(int x, int y, int z) {
        int i = index.get(BlockPos.asLong(x, y, z));
        return i < 0 ? null : states.get(i);
    }

    /** The last block set glows (drawn at full brightness, whatever it is). */
    public Voxels glow() {
        if (last >= 0) {
            spots.get(last)[3] = 1;
        }
        return this;
    }

    /** The last block set belongs to part {@code tag} of the build. */
    public Voxels tag(int tag) {
        if (last >= 0) {
            spots.get(last)[4] = tag;
        }
        return this;
    }

    /** The last block set shows at {@code key} (blocks show in the order of their keys; by default their height). */
    public Voxels key(float key) {
        if (last >= 0) {
            keys.get(last)[0] = key;
        }
        return this;
    }

    /** Every block shows at a key of its own, at random between 0 and 1 (a build gathering or thinning block by block). */
    public Voxels randomKeys() {
        for (float[] k : keys) {
            k[0] = random.nextFloat();
        }
        return this;
    }

    // ---------------------------------------------------------------- shapes

    /** Every block of a box, corners included. */
    public Voxels box(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                    put(x, y, z, state);
                }
            }
        }
        return this;
    }

    /** Every spot of a box, filled as {@code fill} says. */
    public Voxels box(int x0, int y0, int z0, int x1, int y1, int z1, Fill fill) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                    BlockState s = fill.at(x, y, z, random);
                    if (s != null) {
                        put(x, y, z, s);
                    }
                }
            }
        }
        return this;
    }

    /** A ball: every block whose middle is within {@code r} of ({@code cx}, {@code cy}, {@code cz}) (a block's middle is its corner plus a half). */
    public Voxels ball(float cx, float cy, float cz, float r, Fill fill) {
        return shell(cx, cy, cz, -1, r, fill);
    }

    /** A hollow ball: the blocks whose middle is between {@code r0} and {@code r1} from the centre. */
    public Voxels shell(float cx, float cy, float cz, float r0, float r1, Fill fill) {
        int x0 = Mth.floor(cx - r1), x1 = Mth.ceil(cx + r1);
        int y0 = Mth.floor(cy - r1), y1 = Mth.ceil(cy + r1);
        int z0 = Mth.floor(cz - r1), z1 = Mth.ceil(cz + r1);
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    float dx = x + .5f - cx, dy = y + .5f - cy, dz = z + .5f - cz;
                    float d2 = dx * dx + dy * dy + dz * dz;
                    if (d2 <= r1 * r1 && (r0 < 0 || d2 >= r0 * r0)) {
                        BlockState s = fill.at(x, y, z, random);
                        if (s != null) {
                            put(x, y, z, s);
                        }
                    }
                }
            }
        }
        return this;
    }

    /** A flat ring (or disc, with {@code r0} under 0) at height {@code y}, round ({@code cx}, {@code cz}). */
    public Voxels ring(float cx, int y, float cz, float r0, float r1, Fill fill) {
        int x0 = Mth.floor(cx - r1), x1 = Mth.ceil(cx + r1);
        int z0 = Mth.floor(cz - r1), z1 = Mth.ceil(cz + r1);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                float dx = x + .5f - cx, dz = z + .5f - cz;
                float d2 = dx * dx + dz * dz;
                if (d2 <= r1 * r1 && (r0 < 0 || d2 >= r0 * r0)) {
                    BlockState s = fill.at(x, y, z, random);
                    if (s != null) {
                        put(x, y, z, s);
                    }
                }
            }
        }
        return this;
    }

    /** A ring standing upright in the plane x = {@code x} (round the x axis). */
    public Voxels hoop(int x, float cy, float cz, float r0, float r1, Fill fill) {
        int y0 = Mth.floor(cy - r1), y1 = Mth.ceil(cy + r1);
        int z0 = Mth.floor(cz - r1), z1 = Mth.ceil(cz + r1);
        for (int y = y0; y <= y1; y++) {
            for (int z = z0; z <= z1; z++) {
                float dy = y + .5f - cy, dz = z + .5f - cz;
                float d2 = dy * dy + dz * dz;
                if (d2 <= r1 * r1 && (r0 < 0 || d2 >= r0 * r0)) {
                    BlockState s = fill.at(x, y, z, random);
                    if (s != null) {
                        put(x, y, z, s);
                    }
                }
            }
        }
        return this;
    }

    /** A line of blocks from one block to another (every block it passes through). */
    public Voxels line(int x0, int y0, int z0, int x1, int y1, int z1, Fill fill) {
        int n = Math.max(Math.abs(x1 - x0), Math.max(Math.abs(y1 - y0), Math.abs(z1 - z0)));
        for (int i = 0; i <= n; i++) {
            float f = n == 0 ? 0 : i / (float) n;
            int x = Math.round(Mth.lerp(f, x0, x1));
            int y = Math.round(Mth.lerp(f, y0, y1));
            int z = Math.round(Mth.lerp(f, z0, z1));
            BlockState s = fill.at(x, y, z, random);
            if (s != null) {
                put(x, y, z, s);
            }
        }
        return this;
    }

    /** One block for every spot of a fill (a shortcut for a single block kind). */
    public static Fill of(BlockState state) {
        return (x, y, z, r) -> state;
    }

    /** A mix: {@code a} mostly, {@code b} one time in {@code every}. */
    public static Fill mix(BlockState a, BlockState b, int every) {
        return (x, y, z, r) -> r.nextInt(every) == 0 ? b : a;
    }
}
