package com.waylays.arcanes.client.render.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.Arrays;

/**
 * The corners of a part of a model, recorded in the part's own space and drawn again through a pose: once and kept,
 * for a part whose shape never changes (a sword's hilt: each frame its corners are only carried through the pose,
 * sized and tinted, instead of the whole part being worked out again, its rings, gems and curves), or recorded afresh
 * each frame into the same rows, for one that changes. Record by drawing into it (it is a vertex consumer) through
 * {@link #space()}; the shapes are drawn in quads, four corners each.
 *
 * <p>{@link #drawSorted} draws its quads far to near from the eye, as the game sorts see-through quads before drawing
 * them, but sorted here as numbers in rows kept for it: the game's sorting made objects for every quad, each frame. Draw
 * on the thread that draws, into a render type the game does not sort again.
 */
public final class Baked implements VertexConsumer {
    private float[] pos = new float[3 * 64];
    private float[] uv = new float[2 * 64];
    private float[] nrm = new float[3 * 64];
    private int[] col = new int[64];
    private int count;
    private static long[] order = new long[256];
    private static final PoseStack SPACE = new PoseStack();

    /** The pose to record through: none (the part's own space). */
    public static PoseStack.Pose space() {
        return SPACE.last();
    }

    /** Forgets the corners recorded, to record afresh. */
    public Baked clear() {
        count = 0;
        return this;
    }

    public int quads() {
        return count / 4;
    }

    /** Its texture stretched: every place on it times {@code k}. */
    public Baked stretch(float k) {
        for (int i = 0; i < 2 * count; i++) {
            uv[i] *= k;
        }
        return this;
    }

    // ---------------------------------------------------------------- recording

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        if (count == col.length) {
            int n = count * 2;
            pos = Arrays.copyOf(pos, 3 * n);
            uv = Arrays.copyOf(uv, 2 * n);
            nrm = Arrays.copyOf(nrm, 3 * n);
            col = Arrays.copyOf(col, n);
        }
        int i = count++;
        pos[3 * i] = x;
        pos[3 * i + 1] = y;
        pos[3 * i + 2] = z;
        uv[2 * i] = 0;
        uv[2 * i + 1] = 0;
        nrm[3 * i] = 0;
        nrm[3 * i + 1] = 1;
        nrm[3 * i + 2] = 0;
        col[i] = 0xFFFFFFFF;
        return this;
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) {
        if (count > 0) {
            col[count - 1] = (a & 0xFF) << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | (b & 0xFF);
        }
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        if (count > 0) {
            uv[2 * (count - 1)] = u;
            uv[2 * (count - 1) + 1] = v;
        }
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        // The overlay: always none for these parts
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        // The light: given when drawn
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        if (count > 0) {
            int i = 3 * (count - 1);
            nrm[i] = x;
            nrm[i + 1] = y;
            nrm[i + 2] = z;
        }
        return this;
    }

    // ---------------------------------------------------------------- drawing

    /** Draws its corners in the order recorded, through {@code pose}, {@code scale} times their size, coloured times {@code tint}. */
    public void draw(VertexConsumer c, PoseStack.Pose pose, float scale, int tint, int light) {
        for (int q = 0; q < count / 4; q++) {
            quad(c, pose, q, scale, tint, light);
        }
    }

    /** {@link #draw}, its quads far to near from the eye (the origin of the pose's space). */
    public void drawSorted(VertexConsumer c, PoseStack.Pose pose, float scale, int tint, int light) {
        int quads = count / 4;
        if (order.length < quads) {
            order = new long[Math.max(quads, order.length * 2)];
        }
        Matrix4f m = pose.pose();
        float m00 = m.m00(), m01 = m.m01(), m02 = m.m02(), m10 = m.m10(), m11 = m.m11(), m12 = m.m12();
        float m20 = m.m20(), m21 = m.m21(), m22 = m.m22(), m30 = m.m30(), m31 = m.m31(), m32 = m.m32();
        for (int q = 0; q < quads; q++) {
            // The quad's middle (the middle of its first diagonal, as the game takes it), and how far it lies from the eye (squared)
            int o = 12 * q;
            float x = (pos[o] + pos[o + 6]) * .5f * scale;
            float y = (pos[o + 1] + pos[o + 7]) * .5f * scale;
            float z = (pos[o + 2] + pos[o + 8]) * .5f * scale;
            float px = m00 * x + m10 * y + m20 * z + m30;
            float py = m01 * x + m11 * y + m21 * z + m31;
            float pz = m02 * x + m12 * y + m22 * z + m32;
            float far = -(px * px + py * py + pz * pz);
            // Sorted on the distance (nearest last), then the quad: one number, its float's bits made to sort as an int's
            int bits = Float.floatToIntBits(far);
            bits ^= (bits >> 31) & 0x7FFFFFFF;
            order[q] = (long) bits << 32 | q;
        }
        Arrays.sort(order, 0, quads);
        for (int k = 0; k < quads; k++) {
            quad(c, pose, (int) order[k], scale, tint, light);
        }
    }

    private void quad(VertexConsumer c, PoseStack.Pose pose, int q, float scale, int tint, int light) {
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        boolean renormalize = !pose.trustedNormals;
        for (int v = 4 * q; v < 4 * q + 4; v++) {
            float x = pos[3 * v] * scale, y = pos[3 * v + 1] * scale, z = pos[3 * v + 2] * scale;
            float px = m.m00() * x + m.m10() * y + m.m20() * z + m.m30();
            float py = m.m01() * x + m.m11() * y + m.m21() * z + m.m31();
            float pz = m.m02() * x + m.m12() * y + m.m22() * z + m.m32();
            float nx = nrm[3 * v], ny = nrm[3 * v + 1], nz = nrm[3 * v + 2];
            float tx = n.m00() * nx + n.m10() * ny + n.m20() * nz;
            float ty = n.m01() * nx + n.m11() * ny + n.m21() * nz;
            float tz = n.m02() * nx + n.m12() * ny + n.m22() * nz;
            if (renormalize) {
                float k = org.joml.Math.invsqrt(tx * tx + ty * ty + tz * tz);
                tx *= k;
                ty *= k;
                tz *= k;
            }
            c.addVertex(px, py, pz, times(col[v], tint), uv[2 * v], uv[2 * v + 1], OverlayTexture.NO_OVERLAY, light, tx, ty, tz);
        }
    }

    /** Two colours multiplied, channel by channel (alpha too). */
    static int times(int a, int b) {
        if (b == 0xFFFFFFFF) {
            return a;
        }
        if (a == 0xFFFFFFFF) {
            return b;
        }
        int al = ((a >>> 24) * (b >>> 24)) / 255;
        int r = (((a >> 16) & 0xFF) * ((b >> 16) & 0xFF)) / 255;
        int g = (((a >> 8) & 0xFF) * ((b >> 8) & 0xFF)) / 255;
        int bl = ((a & 0xFF) * (b & 0xFF)) / 255;
        return al << 24 | r << 16 | g << 8 | bl;
    }
}
