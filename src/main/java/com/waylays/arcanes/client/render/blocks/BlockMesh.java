package com.waylays.arcanes.client.render.blocks;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Arrays;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/**
 * A build of blocks ({@link Voxels}) made ready to draw: its blocks sorted by their keys, and for each the faces a
 * neighbour hides worked out once, as the game hides the faces between two blocks in the world. It is drawn whole,
 * still (only the faces that show); or up to a key (a build rising block by block); or each block moved on its own
 * by a {@link Motion} (a build bursting apart), the faces its moving neighbours uncover drawn again.
 */
public final class BlockMesh {
    private static final Direction[] SIDES = Direction.values();

    public final int count;
    final int epoch;
    final BlockQuads[] blocks;
    final float[] x;
    final float[] y;
    final float[] z;
    final byte[] faces;
    /** For each block and side, the block that hides that face (-1: none). */
    final int[] near;
    final boolean[] glow;
    final int[] tag;
    final float[] key;
    final float[] hash;
    private final boolean[] shown;
    private final boolean[] moved;

    private BlockMesh(Voxels v, float px, float py, float pz) {
        this.epoch = BlockQuads.epoch();
        int all = v.size();
        Integer[] order = new Integer[all];
        int n = 0;
        for (int i = 0; i < all; i++) {
            if (v.states.get(i) != null) {
                order[n++] = i;
            }
        }
        Integer[] kept = Arrays.copyOf(order, n);
        Arrays.sort(kept, (a, b) -> Float.compare(v.keys.get(a)[0], v.keys.get(b)[0]));
        this.count = n;
        blocks = new BlockQuads[n];
        x = new float[n];
        y = new float[n];
        z = new float[n];
        faces = new byte[n];
        near = new int[n * 6];
        glow = new boolean[n];
        tag = new int[n];
        key = new float[n];
        hash = new float[n];
        shown = new boolean[n];
        moved = new boolean[n];
        Long2IntOpenHashMap index = new Long2IntOpenHashMap();
        index.defaultReturnValue(-1);
        for (int i = 0; i < n; i++) {
            int[] s = v.spots.get(kept[i]);
            index.put(BlockPos.asLong(s[0], s[1], s[2]), i);
        }
        for (int i = 0; i < n; i++) {
            int[] s = v.spots.get(kept[i]);
            BlockState state = v.states.get(kept[i]);
            blocks[i] = BlockQuads.of(state);
            x[i] = s[0] - px;
            y[i] = s[1] - py;
            z[i] = s[2] - pz;
            glow[i] = s[3] != 0;
            tag[i] = s[4];
            key[i] = v.keys.get(kept[i])[0];
            // A number of its own, the same each time (from where it stands)
            int h = s[0] * 73856093 ^ s[1] * 19349663 ^ s[2] * 83492791;
            h ^= h >>> 13;
            h *= 0x5bd1e995;
            h ^= h >>> 15;
            hash[i] = (h & 0xFFFF) / 65536f;
            int mask = 1 << BlockQuads.LOOSE;
            for (Direction d : SIDES) {
                int j = index.get(BlockPos.asLong(s[0] + d.getStepX(), s[1] + d.getStepY(), s[2] + d.getStepZ()));
                boolean hidden = false;
                if (j >= 0) {
                    BlockState other = v.states.get(kept[j]);
                    hidden = BlockQuads.of(other).opaque || state.skipRendering(other, d);
                }
                near[i * 6 + d.ordinal()] = hidden ? j : -1;
                if (!hidden) {
                    mask |= 1 << d.ordinal();
                }
            }
            faces[i] = (byte) mask;
        }
    }

    /** Builds a mesh from {@code v}, its origin at ({@code px}, {@code py}, {@code pz}) of the build's grid. */
    public static BlockMesh compile(Voxels v, float px, float py, float pz) {
        return new BlockMesh(v, px, py, pz);
    }

    /** The whole build, standing still. */
    public void draw(Frame f) {
        draw(f, 1, false);
    }

    /** The whole build, seen through ({@code alpha} under 1), all of it glowing if {@code glowAll}. */
    public void draw(Frame f, float alpha, boolean glowAll) {
        int argb = Frame.white(alpha);
        for (int i = 0; i < count; i++) {
            BlockQuads q = blocks[i];
            f.quads(q, faces[i], x[i], y[i], z[i], 1, argb, f.lightOf(q, glow[i] || glowAll));
        }
    }

    /** The blocks whose key is at most {@code upTo} (a build rising block by block, the faces of its edge shown). */
    public void drawUpTo(Frame f, float upTo, float alpha, boolean glowAll) {
        drawRange(f, Float.NEGATIVE_INFINITY, upTo, alpha, glowAll);
    }

    /** The blocks whose key is over {@code from} and at most {@code to}, the faces where the range is cut shown. */
    public void drawRange(Frame f, float from, float to, float alpha, boolean glowAll) {
        int a = from == Float.NEGATIVE_INFINITY ? 0 : upper(from);
        int b = upper(to);
        int argb = Frame.white(alpha);
        for (int i = a; i < b; i++) {
            int mask = faces[i];
            for (int d = 0; d < 6; d++) {
                int j = near[i * 6 + d];
                if (j >= b || (j >= 0 && j < a)) {
                    mask |= 1 << d;
                }
            }
            BlockQuads q = blocks[i];
            f.quads(q, mask, x[i], y[i], z[i], 1, argb, f.lightOf(q, glow[i] || glowAll));
        }
    }

    /** Each block moved by {@code m} (the faces left bare by a moving neighbour drawn as well). */
    public void drawMoved(Frame f, Motion m) {
        for (int i = 0; i < count; i++) {
            m.reset();
            shown[i] = m.place(i, x[i] + .5f, y[i] + .5f, z[i] + .5f, tag[i], key[i], hash[i]);
            moved[i] = shown[i] && m.moved();
        }
        for (int i = 0; i < count; i++) {
            if (!shown[i]) {
                continue;
            }
            BlockQuads q = blocks[i];
            if (moved[i]) {
                m.reset();
                m.place(i, x[i] + .5f, y[i] + .5f, z[i] + .5f, tag[i], key[i], hash[i]);
                f.local(x[i] + .5f + m.dx, y[i] + .5f + m.dy, z[i] + .5f + m.dz, m.turned ? m.turn : null, m.scale);
                f.quads(q, BlockQuads.ALL, -.5f, -.5f, -.5f, 1, Frame.white(m.alpha), f.lightOf(q, glow[i] || m.glow));
                f.plain();
                continue;
            }
            m.reset();
            m.place(i, x[i] + .5f, y[i] + .5f, z[i] + .5f, tag[i], key[i], hash[i]);
            int mask = faces[i];
            for (int d = 0; d < 6; d++) {
                int j = near[i * 6 + d];
                if (j >= 0 && (!shown[j] || moved[j])) {
                    mask |= 1 << d;
                }
            }
            f.quads(q, mask, x[i], y[i], z[i], 1, Frame.white(m.alpha), f.lightOf(q, glow[i] || m.glow));
        }
    }

    /** How many blocks have a key at most {@code k}. */
    private int upper(float k) {
        int lo = 0, hi = count;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (key[mid] <= k) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    /** The highest key (when the last block of a rising build shows). */
    public float lastKey() {
        return count == 0 ? 0 : key[count - 1];
    }

    // ---------------------------------------------------------------- kept meshes

    /** A mesh built the first time it is drawn, and again when the game reloads its models. */
    public static Lazy lazy(Supplier<Voxels> build, float px, float py, float pz) {
        return new Lazy(build, px, py, pz);
    }

    /** Meshes of one kind in several sizes, each built the first time it is wanted. */
    public static Family family(IntFunction<Voxels> build, float px, float py, float pz) {
        return new Family(build, px, py, pz);
    }

    public static final class Lazy {
        private final Supplier<Voxels> build;
        private final float px, py, pz;
        private BlockMesh mesh;

        private Lazy(Supplier<Voxels> build, float px, float py, float pz) {
            this.build = build;
            this.px = px;
            this.py = py;
            this.pz = pz;
        }

        public BlockMesh get() {
            int epoch = BlockQuads.epoch();
            if (mesh == null || mesh.epoch != epoch) {
                mesh = compile(build.get(), px, py, pz);
            }
            return mesh;
        }
    }

    public static final class Family {
        private final IntFunction<Voxels> build;
        private final float px, py, pz;
        private final Int2ObjectOpenHashMap<BlockMesh> meshes = new Int2ObjectOpenHashMap<>();

        private Family(IntFunction<Voxels> build, float px, float py, float pz) {
            this.build = build;
            this.px = px;
            this.py = py;
            this.pz = pz;
        }

        /** The mesh for {@code size} (the builder gets it as is: round it to keep the family small). */
        public BlockMesh get(int size) {
            int epoch = BlockQuads.epoch();
            BlockMesh mesh = meshes.get(size);
            if (mesh == null || mesh.epoch != epoch) {
                if (meshes.size() > 32) {
                    meshes.clear();
                }
                mesh = compile(build.apply(size), px, py, pz);
                meshes.put(size, mesh);
            }
            return mesh;
        }
    }
}
