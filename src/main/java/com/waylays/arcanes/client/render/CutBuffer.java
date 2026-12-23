package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

import java.util.Arrays;

/**
 * Whatever is drawn into it (a body, with all it wears) comes to {@link #give} face by face, to be cut ({@link #cut}) and changed before it is drawn ({@link #fan}).
 * Places are from the eye, along the world's axes. What is not made of the faces of bodies (names, another mod's own meshes) goes on as it is.
 */
public abstract class CutBuffer implements MultiBufferSource {
    /** What a point is made of. */
    protected static final int X = 0, Y = 1, Z = 2, R = 3, G = 4, B = 5, A = 6, U = 7, V = 8, OU = 9, OV = 10, LU = 11, LV = 12, NX = 13, NY = 14, NZ = 15, SIZE = 16;

    private final MultiBufferSource out;

    protected CutBuffer(MultiBufferSource out) {
        this.out = out;
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        VertexConsumer to = out.getBuffer(type);
        return type.mode() == VertexFormat.Mode.QUADS && type.format() == DefaultVertexFormat.NEW_ENTITY ? new Faces(to) : to;
    }

    protected abstract void give(VertexConsumer to, float[][] face);

    protected static void point(VertexConsumer to, float[] q, float k, float dim) {
        to.addVertex(q[X] * k, q[Y] * k, q[Z] * k).setColor((int) (q[R] * dim), (int) (q[G] * dim), (int) (q[B] * dim), (int) q[A]).setUv(q[U], q[V]).setUv1((int) q[OU], (int) q[OV])
                .setUv2((int) q[LU], (int) q[LV]).setNormal(q[NX], q[NY], q[NZ]);
    }

    /** Draws what is left of a face, as many corners as it now has. */
    protected static void fan(VertexConsumer to, float[][] face) {
        for (int i = 1; i + 1 < face.length; i += 2) {
            point(to, face[0], 1, 1);
            point(to, face[i], 1, 1);
            point(to, face[i + 1], 1, 1);
            point(to, face[Math.min(i + 2, face.length - 1)], 1, 1);
        }
    }

    /** What of a face has {@code (a, b, c) . p + d <= 0}. */
    protected static float[][] cut(float[][] face, float a, float b, float c, float d) {
        float[][] left = new float[face.length + 1][];
        int n = 0;
        for (int i = 0; i < face.length; i++) {
            float[] p = face[i], q = face[(i + 1) % face.length];
            float s = a * p[X] + b * p[Y] + c * p[Z] + d, t = a * q[X] + b * q[Y] + c * q[Z] + d;
            if (s <= 0) {
                left[n++] = p;
            }
            if (s <= 0 != t <= 0 && n < left.length) {
                float f = s / (s - t);
                float[] m = new float[SIZE];
                for (int k = 0; k < SIZE; k++) {
                    m[k] = p[k] + (q[k] - p[k]) * f;
                }
                left[n++] = m;
            }
        }
        return Arrays.copyOf(left, n);
    }

    /** Gathers four points, then gives their face. */
    private final class Faces implements VertexConsumer {
        private final VertexConsumer to;
        private final float[][] face = new float[4][];
        private float[] p = new float[SIZE];
        private int n;

        private Faces(VertexConsumer to) {
            this.to = to;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            p = new float[SIZE];
            p[X] = x;
            p[Y] = y;
            p[Z] = z;
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            p[R] = r;
            p[G] = g;
            p[B] = b;
            p[A] = a;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            p[U] = u;
            p[V] = v;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            p[OU] = u;
            p[OV] = v;
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            p[LU] = u;
            p[LV] = v;
            return this;
        }

        /** The last thing a body's point is given. */
        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            p[NX] = x;
            p[NY] = y;
            p[NZ] = z;
            face[n++] = p;
            if (n == 4) {
                n = 0;
                give(to, face);
            }
            return this;
        }

    }
}
