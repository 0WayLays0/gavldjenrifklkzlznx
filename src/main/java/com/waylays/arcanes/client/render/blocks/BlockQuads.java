package com.waylays.arcanes.client.render.blocks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * A block's model as the game bakes it (the very quads it draws the block with in the world, its textures from the
 * block atlas), read once into plain arrays so the boss spells can draw real Minecraft blocks hundreds of times a
 * frame, anywhere, at any size, without asking the model again and without making garbage.
 *
 * <p>Read on the thread that draws, and only there. Forgotten when the game reloads its models (a resource pack
 * changed): {@link #epoch()} moves on, and the meshes built from the old ones build themselves again.
 */
public final class BlockQuads {
    /** Bit of {@link #side} for the quads no neighbour hides (a lantern's, a chain's, a cross of fire). */
    public static final int LOOSE = 6;
    /** Every face. */
    public static final int ALL = 0x7F;
    private static final Direction[] SIDES = Direction.values();
    private static final Map<BlockState, BlockQuads> CACHE = new IdentityHashMap<>();
    private static Object models;
    private static int epoch;

    public final BlockState state;
    public final int count;
    /** Corners of each quad (4 x, y, z), in the block's own space (0 to 1 for a full block). */
    final float[] pos;
    /** Atlas coordinates of each corner (4 u, v). */
    final float[] uv;
    /** Each quad's normal. */
    final float[] normal;
    /** Each quad's colour (its tint, for grass or leaves; white for the rest). */
    final int[] tint;
    /** Whether each quad takes its colour from where the block stands (grass, leaves). */
    final boolean[] tinted;
    /** Which neighbour hides each quad ({@link Direction#ordinal()}), or {@link #LOOSE}. */
    final byte[] side;
    /** For cutting a face down (a slab of a block): 1 / the squared length of each quad's two edges from its first corner. */
    final float[] edge;
    /** Drawn with the see-through blocks (stained glass, ice). */
    public final boolean translucent;
    /** Gives light of its own (glowstone, a sea lantern, magma): drawn at full brightness. */
    public final boolean glows;
    /** A full opaque cube: hides the faces of whatever touches it. */
    public final boolean opaque;

    private BlockQuads(BlockState state, List<BakedQuad> quads, List<Integer> sides, boolean translucent) {
        this.state = state;
        this.count = quads.size();
        this.pos = new float[count * 12];
        this.uv = new float[count * 8];
        this.normal = new float[count * 3];
        this.tint = new int[count];
        this.side = new byte[count];
        this.tinted = new boolean[count];
        this.edge = new float[count * 2];
        this.translucent = translucent;
        this.glows = state.getLightEmission(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) > 0;
        this.opaque = state.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        BlockColors colors = Minecraft.getInstance().getBlockColors();
        for (int q = 0; q < count; q++) {
            BakedQuad quad = quads.get(q);
            int[] data = quad.getVertices();
            int stride = data.length / 4;
            for (int v = 0; v < 4; v++) {
                int at = v * stride;
                pos[q * 12 + v * 3] = Float.intBitsToFloat(data[at]);
                pos[q * 12 + v * 3 + 1] = Float.intBitsToFloat(data[at + 1]);
                pos[q * 12 + v * 3 + 2] = Float.intBitsToFloat(data[at + 2]);
                uv[q * 8 + v * 2] = Float.intBitsToFloat(data[at + 4]);
                uv[q * 8 + v * 2 + 1] = Float.intBitsToFloat(data[at + 5]);
            }
            // The normal from the corners (as NeoForge works it out), the face's own direction if they are degenerate
            int p = q * 12;
            float ax = pos[p + 6] - pos[p], ay = pos[p + 7] - pos[p + 1], az = pos[p + 8] - pos[p + 2];
            float bx = pos[p + 9] - pos[p + 3], by = pos[p + 10] - pos[p + 4], bz = pos[p + 11] - pos[p + 5];
            float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
            float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (len < 1.0E-6f) {
                Direction d = quad.getDirection();
                nx = d.getStepX();
                ny = d.getStepY();
                nz = d.getStepZ();
                len = 1;
            }
            normal[q * 3] = nx / len;
            normal[q * 3 + 1] = ny / len;
            normal[q * 3 + 2] = nz / len;
            int color = -1;
            if (quad.isTinted()) {
                tinted[q] = true;
                try {
                    // Its colour away from any world (a ground block's is read again where it stands)
                    color = colors.getColor(state, null, null, quad.getTintIndex());
                } catch (RuntimeException e) {
                    // A modded block whose colour needs a world and a position: drawn untinted
                    color = -1;
                }
            }
            tint[q] = color == -1 ? 0xFFFFFFFF : 0xFF000000 | color;
            side[q] = (byte) (int) sides.get(q);
            float e1 = sq(pos[p + 3] - pos[p], pos[p + 4] - pos[p + 1], pos[p + 5] - pos[p + 2]);
            float e3 = sq(pos[p + 9] - pos[p], pos[p + 10] - pos[p + 1], pos[p + 11] - pos[p + 2]);
            edge[q * 2] = e1 < 1.0E-8f ? 0 : 1 / e1;
            edge[q * 2 + 1] = e3 < 1.0E-8f ? 0 : 1 / e3;
        }
    }

    private static float sq(float x, float y, float z) {
        return x * x + y * y + z * z;
    }

    /** The quads of {@code state}, read from its model the first time. */
    public static BlockQuads of(BlockState state) {
        check();
        BlockQuads quads = CACHE.get(state);
        if (quads == null) {
            quads = read(state);
            CACHE.put(state, quads);
        }
        return quads;
    }

    /** Moves on each time the game reloads its models. */
    public static int epoch() {
        check();
        return epoch;
    }

    private static void check() {
        Object now = Minecraft.getInstance().getModelManager().getMissingModel();
        if (now != models) {
            models = now;
            CACHE.clear();
            epoch++;
        }
    }

    /** The quads asked for as the game asks for them when it draws the block: each side's, then the rest, the same random each time. */
    private static BlockQuads read(BlockState state) {
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        RandomSource random = RandomSource.create();
        List<BakedQuad> quads = new ArrayList<>();
        List<Integer> sides = new ArrayList<>();
        for (Direction d : SIDES) {
            random.setSeed(42L);
            for (BakedQuad quad : model.getQuads(state, d, random, ModelData.EMPTY, null)) {
                quads.add(quad);
                sides.add(d.ordinal());
            }
        }
        random.setSeed(42L);
        for (BakedQuad quad : model.getQuads(state, null, random, ModelData.EMPTY, null)) {
            quads.add(quad);
            sides.add(LOOSE);
        }
        random.setSeed(42L);
        boolean translucent = model.getRenderTypes(state, random, ModelData.EMPTY).contains(RenderType.translucent());
        return new BlockQuads(state, quads, sides, translucent);
    }
}
