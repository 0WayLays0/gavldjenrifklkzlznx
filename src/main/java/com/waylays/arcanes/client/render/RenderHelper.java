package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Small vertex helpers for spell renderers (entity vertex format: position, color, uv, overlay, light, normal).
 */
public final class RenderHelper {
    private RenderHelper() {}

    public static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float u, float v,
                              int argb, int light, float nx, float ny, float nz) {
        // The position and normal Minecraft's addVertex(pose, ...) and setNormal(pose, ...) work out, handed over as one
        // whole vertex: the game's buffers write that in one go instead of element by element (the same bytes). Worked
        // out as plain numbers, JOML's sums in JOML's order (the same bits): the vector the game makes for each vertex
        // was, in game, a good quarter of the garbage made while spells are drawn (what makes the collector pause it)
        Matrix4f m = pose.pose();
        float px = fma(m.m00(), x, fma(m.m10(), y, fma(m.m20(), z, m.m30())));
        float py = fma(m.m01(), x, fma(m.m11(), y, fma(m.m21(), z, m.m31())));
        float pz = fma(m.m02(), x, fma(m.m12(), y, fma(m.m22(), z, m.m32())));
        Matrix3f n = pose.normal();
        float tx = fma(n.m00(), nx, fma(n.m10(), ny, n.m20() * nz));
        float ty = fma(n.m01(), nx, fma(n.m11(), ny, n.m21() * nz));
        float tz = fma(n.m02(), nx, fma(n.m12(), ny, n.m22() * nz));
        if (!pose.trustedNormals) {
            float s = org.joml.Math.invsqrt(fma(tx, tx, fma(ty, ty, tz * tz)));
            tx *= s;
            ty *= s;
            tz *= s;
        }
        consumer.addVertex(px, py, pz, argb, u, v, OverlayTexture.NO_OVERLAY, light, tx, ty, tz);
    }

    private static float fma(float a, float b, float c) {
        return org.joml.Math.fma(a, b, c);
    }

    /**
     * A flat face: corners {@code a}, {@code b} in {@code argbA}, {@code d}, {@code e} in {@code argbB}, sharing the
     * normal {@code (nx, ny, nz)}, carried through the pose once for all four (the same vertices as four {@link #vertex}
     * calls give, bit for bit, with no vector made for it).
     */
    public static void face(VertexConsumer consumer, PoseStack.Pose pose, Vector3f a, Vector3f b, Vector3f d, Vector3f e, float ua, float va, float ub,
                            float vb, float ud, float vd, float ue, float ve, int argbA, int argbB, int light, float nx, float ny, float nz) {
        Matrix3f n = pose.normal();
        float tx = fma(n.m00(), nx, fma(n.m10(), ny, n.m20() * nz));
        float ty = fma(n.m01(), nx, fma(n.m11(), ny, n.m21() * nz));
        float tz = fma(n.m02(), nx, fma(n.m12(), ny, n.m22() * nz));
        if (!pose.trustedNormals) {
            float s = org.joml.Math.invsqrt(fma(tx, tx, fma(ty, ty, tz * tz)));
            tx *= s;
            ty *= s;
            tz *= s;
        }
        Matrix4f m = pose.pose();
        corner(consumer, m, a.x, a.y, a.z, ua, va, argbA, light, tx, ty, tz);
        corner(consumer, m, b.x, b.y, b.z, ub, vb, argbA, light, tx, ty, tz);
        corner(consumer, m, d.x, d.y, d.z, ud, vd, argbB, light, tx, ty, tz);
        corner(consumer, m, e.x, e.y, e.z, ue, ve, argbB, light, tx, ty, tz);
    }

    /** One vertex at {@code (x, y, z)} carried through {@code m}, its normal {@code (tx, ty, tz)} already carried through. */
    private static void corner(VertexConsumer consumer, Matrix4f m, float x, float y, float z, float u, float v, int argb, int light, float tx, float ty,
                               float tz) {
        consumer.addVertex(fma(m.m00(), x, fma(m.m10(), y, fma(m.m20(), z, m.m30()))), fma(m.m01(), x, fma(m.m11(), y, fma(m.m21(), z, m.m31()))),
                fma(m.m02(), x, fma(m.m12(), y, fma(m.m22(), z, m.m32()))), argb, u, v, OverlayTexture.NO_OVERLAY, light, tx, ty, tz);
    }

    /** Normal {@code (nx, ny, nz)} carried through {@code pose}, as {@link #vertex} does it, for {@link #vertexTurned}. */
    public static Vector3f turned(PoseStack.Pose pose, float nx, float ny, float nz) {
        return pose.transformNormal(nx, ny, nz, new Vector3f());
    }

    /** {@link #turned} worked out in {@code dest} (one vector for all the faces of a shape, not one each). */
    public static Vector3f turned(PoseStack.Pose pose, float nx, float ny, float nz, Vector3f dest) {
        return pose.transformNormal(nx, ny, nz, dest);
    }

    /**
     * {@link #vertex} with its normal already carried through the pose by {@link #turned}: the corners of a flat face
     * share it, so it is worked out once for them all (the same vertex, bit for bit).
     */
    public static void vertexTurned(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float u, float v,
                                    int argb, int light, Vector3f turned) {
        corner(consumer, pose.pose(), x, y, z, u, v, argb, light, turned.x, turned.y, turned.z);
    }

    /**
     * {@code x % m}, bit for bit, without Java's slow float remainder: worked out in double (exact while {@code x} is
     * under 2^24 across, checked on every such float for several {@code m}), the plain remainder past that.
     */
    public static float rem(float x, float m) {
        if (Math.abs(x) < 16777216f) {
            double d = x;
            return (float) Math.copySign(d - m * (double) (long) (d / m), d);
        }
        return x % m;
    }

    /** Square in the XY plane centred on the origin, facing +Z. */
    public static void billboard(VertexConsumer consumer, PoseStack.Pose pose, float half, int argb, int light) {
        vertex(consumer, pose, -half, -half, 0, 0, 1, argb, light, 0, 0, 1);
        vertex(consumer, pose, half, -half, 0, 1, 1, argb, light, 0, 0, 1);
        vertex(consumer, pose, half, half, 0, 1, 0, argb, light, 0, 0, 1);
        vertex(consumer, pose, -half, half, 0, 0, 0, argb, light, 0, 0, 1);
    }

    /** Rectangle {@code width} x {@code height} in the XY plane centred on the origin, facing +Z (and -Z if {@code twoSided}). */
    public static void rect(VertexConsumer consumer, PoseStack.Pose pose, float width, float height, int argb, int light, boolean twoSided) {
        rectUv(consumer, pose, width, height, 0, 0, 1, 1, argb, light, twoSided);
    }

    /** Like {@link #rect} with a part of the texture: (u0, v0) top left to (u1, v1) bottom right. */
    public static void rectUv(VertexConsumer consumer, PoseStack.Pose pose, float width, float height, float u0, float v0, float u1, float v1,
                              int argb, int light, boolean twoSided) {
        float w = width * .5f;
        float h = height * .5f;
        vertex(consumer, pose, -w, -h, 0, u0, v1, argb, light, 0, 0, 1);
        vertex(consumer, pose, w, -h, 0, u1, v1, argb, light, 0, 0, 1);
        vertex(consumer, pose, w, h, 0, u1, v0, argb, light, 0, 0, 1);
        vertex(consumer, pose, -w, h, 0, u0, v0, argb, light, 0, 0, 1);
        if (twoSided) {
            vertex(consumer, pose, -w, h, 0, u0, v0, argb, light, 0, 0, -1);
            vertex(consumer, pose, w, h, 0, u1, v0, argb, light, 0, 0, -1);
            vertex(consumer, pose, w, -h, 0, u1, v1, argb, light, 0, 0, -1);
            vertex(consumer, pose, -w, -h, 0, u0, v1, argb, light, 0, 0, -1);
        }
    }

    /** Square in the XZ plane centred on the origin, facing up. */
    public static void groundQuad(VertexConsumer consumer, PoseStack.Pose pose, float half, int argb, int light) {
        vertex(consumer, pose, -half, 0, -half, 0, 0, argb, light, 0, 1, 0);
        vertex(consumer, pose, -half, 0, half, 0, 1, argb, light, 0, 1, 0);
        vertex(consumer, pose, half, 0, half, 1, 1, argb, light, 0, 1, 0);
        vertex(consumer, pose, half, 0, -half, 1, 0, argb, light, 0, 1, 0);
    }

    /**
     * A textured strand from {@code from} to {@code to}, drawn as two crossed quads so it reads from every angle.
     * The texture repeats every {@code tileLength} blocks along the strand (one tile = 0..1 in V).
     */
    public static void strand(VertexConsumer consumer, PoseStack.Pose pose, Vec3 from, Vec3 to, float width, float tileLength,
                              int argb, int light) {
        Vec3 delta = to.subtract(from);
        double length = delta.length();
        if (length < 1.0E-4) {
            return;
        }
        Vec3 dir = delta.scale(1 / length);
        Vec3 side = dir.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1.0E-6) {
            side = new Vec3(1, 0, 0);
        }
        side = side.normalize();
        Vec3 side2 = dir.cross(side).normalize();
        float half = width * .5f;
        for (double start = 0; start < length; start += tileLength) {
            double end = Math.min(length, start + tileLength);
            float vEnd = (float) ((end - start) / tileLength);
            Vec3 a = from.add(dir.scale(start));
            Vec3 b = from.add(dir.scale(end));
            crossQuad(consumer, pose, a, b, side.scale(half), side2, vEnd, argb, light);
            crossQuad(consumer, pose, a, b, side2.scale(half), side, vEnd, argb, light);
        }
    }

    private static void crossQuad(VertexConsumer consumer, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 offset, Vec3 normal,
                                  float vEnd, int argb, int light) {
        float nx = (float) normal.x;
        float ny = (float) normal.y;
        float nz = (float) normal.z;
        vertex(consumer, pose, (float) (a.x - offset.x), (float) (a.y - offset.y), (float) (a.z - offset.z), 0, 0, argb, light, nx, ny, nz);
        vertex(consumer, pose, (float) (a.x + offset.x), (float) (a.y + offset.y), (float) (a.z + offset.z), 1, 0, argb, light, nx, ny, nz);
        vertex(consumer, pose, (float) (b.x + offset.x), (float) (b.y + offset.y), (float) (b.z + offset.z), 1, vEnd, argb, light, nx, ny, nz);
        vertex(consumer, pose, (float) (b.x - offset.x), (float) (b.y - offset.y), (float) (b.z - offset.z), 0, vEnd, argb, light, nx, ny, nz);
    }
}
