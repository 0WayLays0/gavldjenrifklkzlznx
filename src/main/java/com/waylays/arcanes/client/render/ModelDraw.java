package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

import javax.annotation.Nullable;
import java.util.List;
import java.util.RandomAccess;

/**
 * A baked model (a block's, an item's) drawn quad for quad as the game's own {@code ModelBlockRenderer#renderModel}
 * draws it: the same quads asked for in the same order (each side's, then the rest, a random source seeded 42 before
 * each), tinted the same way, each handed to the same {@code putBulkData} with the same numbers. Only without its
 * garbage: the game makes a new random source for every model drawn and three little arrays for every quad of it (the
 * shading, the light, the same four numbers each time). A spell raising a wall of bricks or a rain of tokens draws
 * hundreds of quads a frame, so here those are kept, one set per thread, and reused.
 */
public final class ModelDraw {
    private static final Direction[] SIDES = Direction.values();
    private static final ThreadLocal<Room> ROOM = ThreadLocal.withInitial(Room::new);

    private ModelDraw() {}

    /** {@code model} (of {@code state}, or an item's with none), its tinted faces coloured ({@code red}, {@code green}, {@code blue}). */
    public static void draw(PoseStack.Pose pose, VertexConsumer consumer, @Nullable BlockState state, BakedModel model, float red, float green, float blue,
                            int light, int overlay) {
        Room room = ROOM.get();
        if (room.busy) {
            // Drawn while another is being drawn on this thread (nothing does that): in a room of its own
            room = new Room();
        }
        room.busy = true;
        try {
            room.light[0] = room.light[1] = room.light[2] = room.light[3] = light;
            for (Direction side : SIDES) {
                room.random.setSeed(42L);
                quads(pose, consumer, model.getQuads(state, side, room.random, ModelData.EMPTY, null), red, green, blue, overlay, room);
            }
            room.random.setSeed(42L);
            quads(pose, consumer, model.getQuads(state, null, room.random, ModelData.EMPTY, null), red, green, blue, overlay, room);
        } finally {
            room.busy = false;
        }
    }

    private static void quads(PoseStack.Pose pose, VertexConsumer consumer, List<BakedQuad> quads, float red, float green, float blue, int overlay, Room room) {
        if (quads instanceof RandomAccess) {
            // Counted, not iterated (an iterator is garbage too)
            for (int i = 0; i < quads.size(); i++) {
                quad(pose, consumer, quads.get(i), red, green, blue, overlay, room);
            }
        } else {
            for (BakedQuad quad : quads) {
                quad(pose, consumer, quad, red, green, blue, overlay, room);
            }
        }
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer consumer, BakedQuad quad, float red, float green, float blue, int overlay, Room room) {
        float r = 1, g = 1, b = 1;
        if (quad.isTinted()) {
            r = Mth.clamp(red, 0, 1);
            g = Mth.clamp(green, 0, 1);
            b = Mth.clamp(blue, 0, 1);
        }
        consumer.putBulkData(pose, quad, room.shade, r, g, b, 1, room.light, overlay, false);
    }

    /** What a thread draws models with: its random source, the shading (always full) and the light of a quad's corners. */
    private static final class Room {
        final RandomSource random = RandomSource.create();
        final float[] shade = {1, 1, 1, 1};
        final int[] light = new int[4];
        boolean busy;
    }
}
