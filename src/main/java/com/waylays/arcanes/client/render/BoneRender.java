package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Rounded shapes shared by several schools: tubes, tubes along a curve closed at their ends, blobs. Lit like any entity, u round and v along. Positions are in the
 * pose's units (blocks). (Bone Magic's own bones are square: see {@link Blocky} and {@link BoneArt}.)
 */
public final class BoneRender {
    public static final ResourceLocation BONE = ArcanesOublies.id("textures/entity/bone/bone.png");
    public static final int WHITE = 0xFFFFFFFF;
    private static final Vector3f UP = new Vector3f(0, 1, 0);

    private BoneRender() {}

    private static void vertex(VertexConsumer c, PoseStack.Pose p, Vector3f pos, float u, float v, Vector3f n, int light, int argb) {
        RenderHelper.vertex(c, p, pos.x, pos.y, pos.z, u, v, argb, light, n.x, n.y, n.z);
    }

    /** Two unit vectors at right angles to {@code d} (a unit vector) and to each other. */
    private static Vector3f[] basis(Vector3f d) {
        Vector3f ref = Math.abs(d.y) > .9f ? new Vector3f(1, 0, 0) : UP;
        Vector3f e1 = new Vector3f(d).cross(ref).normalize();
        Vector3f e2 = new Vector3f(d).cross(e1).normalize();
        return new Vector3f[]{e1, e2};
    }

    private static Vector3f add(Vector3f a, Vector3f b, float s) {
        return new Vector3f(b).mul(s).add(a);
    }

    /** A tube from {@code a} to {@code b}, {@code ra} wide at a and {@code rb} at b. */
    public static void tube(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, float ra, float rb, int sides, int light, int argb) {
        Vector3f d = new Vector3f(b).sub(a);
        float len = d.length();
        if (len < 1.0E-4f) {
            return;
        }
        d.div(len);
        Vector3f[] e = basis(d);
        float slope = (ra - rb) / len;
        for (int i = 0; i < sides; i++) {
            float t0 = i * Mth.TWO_PI / sides, t1 = (i + 1) * Mth.TWO_PI / sides;
            Vector3f r0 = add(new Vector3f(e[0]).mul(Mth.cos(t0)), e[1], Mth.sin(t0));
            Vector3f r1 = add(new Vector3f(e[0]).mul(Mth.cos(t1)), e[1], Mth.sin(t1));
            Vector3f n0 = add(r0, d, slope).normalize();
            Vector3f n1 = add(r1, d, slope).normalize();
            float u0 = (float) i / sides, u1 = (float) (i + 1) / sides;
            vertex(c, p, add(a, r0, ra), u0, 0, n0, light, argb);
            vertex(c, p, add(b, r0, rb), u0, 1, n0, light, argb);
            vertex(c, p, add(b, r1, rb), u1, 1, n1, light, argb);
            vertex(c, p, add(a, r1, ra), u1, 0, n1, light, argb);
        }
    }

    /** A closed ellipsoid round {@code center}, its half axes {@code ax}, {@code ay}, {@code az} (at right angles). */
    public static void blob(VertexConsumer c, PoseStack.Pose p, Vector3f center, Vector3f ax, Vector3f ay, Vector3f az, int segs, int rings,
                            int light, int argb) {
        Vector3f nx = new Vector3f(ax).div(Math.max(1.0E-6f, ax.lengthSquared()));
        Vector3f ny = new Vector3f(ay).div(Math.max(1.0E-6f, ay.lengthSquared()));
        Vector3f nz = new Vector3f(az).div(Math.max(1.0E-6f, az.lengthSquared()));
        for (int j = 0; j < rings; j++) {
            float f0 = j * Mth.PI / rings, f1 = (j + 1) * Mth.PI / rings;
            for (int i = 0; i < segs; i++) {
                float t0 = i * Mth.TWO_PI / segs, t1 = (i + 1) * Mth.TWO_PI / segs;
                corner(c, p, center, ax, ay, az, nx, ny, nz, f0, t0, light, argb);
                corner(c, p, center, ax, ay, az, nx, ny, nz, f1, t0, light, argb);
                corner(c, p, center, ax, ay, az, nx, ny, nz, f1, t1, light, argb);
                corner(c, p, center, ax, ay, az, nx, ny, nz, f0, t1, light, argb);
            }
        }
    }

    private static void corner(VertexConsumer c, PoseStack.Pose p, Vector3f center, Vector3f ax, Vector3f ay, Vector3f az,
                               Vector3f nx, Vector3f ny, Vector3f nz, float f, float t, int light, int argb) {
        float sx = Mth.sin(f) * Mth.cos(t), sy = Mth.cos(f), sz = Mth.sin(f) * Mth.sin(t);
        Vector3f pos = new Vector3f(center).add(new Vector3f(ax).mul(sx)).add(new Vector3f(ay).mul(sy)).add(new Vector3f(az).mul(sz));
        Vector3f n = new Vector3f(nx).mul(sx).add(new Vector3f(ny).mul(sy)).add(new Vector3f(nz).mul(sz));
        if (n.lengthSquared() < 1.0E-10f) {
            n.set(0, 1, 0);
        }
        vertex(c, p, pos, t / Mth.TWO_PI, f / Mth.PI, n.normalize(), light, argb);
    }

    /** A round blob {@code r} wide. */
    public static void ball(VertexConsumer c, PoseStack.Pose p, Vector3f center, float r, int light, int argb) {
        blob(c, p, center, new Vector3f(r, 0, 0), new Vector3f(0, r, 0), new Vector3f(0, 0, r), 8, 5, light, argb);
    }

    /**
     * A tube along {@code points}, {@code r0} thick at the first and {@code r1} at the last: one skin, its rings shared
     * from one stretch to the next (each stretch used to be a tube of its own, turned its own way, which opened a gap at
     * every bend, moving as the curve moved), closed at both ends; a loop (its last point on its first) closes on itself.
     */
    public static void curve(VertexConsumer c, PoseStack.Pose p, Vector3f[] points, float r0, float r1, int sides, int light, int argb) {
        int n = points.length;
        if (n < 2) {
            return;
        }
        float[] radii = new float[n];
        for (int i = 0; i < n; i++) {
            radii[i] = Mth.lerp((float) i / (n - 1), r0, r1);
        }
        sweep(c, p, points, radii, sides, light, argb);
    }

    /** A tube along {@code points}, {@code radii} thick at each: see {@link #curve}. */
    public static void sweep(VertexConsumer c, PoseStack.Pose p, Vector3f[] points, float[] radii, int sides, int light, int argb) {
        int n = points.length;
        if (n < 2) {
            return;
        }
        boolean loop = n > 3 && points[0].distanceSquared(points[n - 1]) < 1.0E-6f;
        // The way along at each point
        Vector3f[] along = new Vector3f[n];
        for (int i = 0; i < n; i++) {
            Vector3f a = i > 0 ? points[i - 1] : loop ? points[n - 2] : points[0];
            Vector3f b = i < n - 1 ? points[i + 1] : loop ? points[1] : points[n - 1];
            Vector3f d = new Vector3f(b).sub(a);
            if (d.lengthSquared() < 1.0E-10f) {
                d = i > 0 ? new Vector3f(along[i - 1]) : new Vector3f(0, 1, 0);
            }
            along[i] = d.normalize();
        }
        // A frame carried along without turning (each ring set the way the one before it was, bent only as the curve bends)
        Vector3f[] side1 = new Vector3f[n], side2 = new Vector3f[n];
        side1[0] = basis(along[0])[0];
        for (int i = 0; i < n; i++) {
            if (i > 0) {
                Vector3f prev = side1[i - 1];
                Vector3f s1 = new Vector3f(prev).sub(new Vector3f(along[i]).mul(prev.dot(along[i])));
                side1[i] = s1.lengthSquared() < 1.0E-8f ? basis(along[i])[0] : s1.normalize();
            }
            side2[i] = new Vector3f(along[i]).cross(side1[i]).normalize();
        }
        // The rings
        float[][] ring = new float[n][(sides + 1) * 6];
        float[] vAt = new float[n];
        float mean = 0;
        for (float r : radii) {
            mean += r;
        }
        mean = Math.max(.03f, mean / n);
        float perimeter = Mth.TWO_PI * mean;
        for (int i = 0; i < n; i++) {
            if (i > 0) {
                vAt[i] = vAt[i - 1] + points[i].distance(points[i - 1]) / perimeter;
            }
            int src = loop && i == n - 1 ? 0 : i;
            for (int k = 0; k <= sides; k++) {
                float t = k * Mth.TWO_PI / sides;
                float cx = Mth.cos(t), sx = Mth.sin(t);
                float nx = side1[src].x * cx + side2[src].x * sx, ny = side1[src].y * cx + side2[src].y * sx, nz = side1[src].z * cx + side2[src].z * sx;
                float r = radii[src];
                int o = k * 6;
                ring[i][o] = points[src].x + nx * r;
                ring[i][o + 1] = points[src].y + ny * r;
                ring[i][o + 2] = points[src].z + nz * r;
                ring[i][o + 3] = nx;
                ring[i][o + 4] = ny;
                ring[i][o + 5] = nz;
            }
        }
        for (int i = 0; i + 1 < n; i++) {
            for (int k = 0; k < sides; k++) {
                float u0 = (float) k / sides, u1 = (float) (k + 1) / sides;
                ringVertex(c, p, ring[i], k, u0, vAt[i], light, argb);
                ringVertex(c, p, ring[i + 1], k, u0, vAt[i + 1], light, argb);
                ringVertex(c, p, ring[i + 1], k + 1, u1, vAt[i + 1], light, argb);
                ringVertex(c, p, ring[i], k + 1, u1, vAt[i], light, argb);
            }
        }
        if (loop) {
            return;
        }
        // Its ends closed: flat at its root, a short rounded point at its tip (no hollow end to see into)
        cap(c, p, ring[0], points[0], new Vector3f(along[0]).negate(), sides, vAt[0], light, argb);
        cap(c, p, ring[n - 1], new Vector3f(along[n - 1]).mul(radii[n - 1] * .7f).add(points[n - 1]), along[n - 1], sides, vAt[n - 1], light, argb);
    }

    private static void ringVertex(VertexConsumer c, PoseStack.Pose p, float[] ring, int k, float u, float v, int light, int argb) {
        int o = k * 6;
        RenderHelper.vertex(c, p, ring[o], ring[o + 1], ring[o + 2], u, v, argb, light, ring[o + 3], ring[o + 4], ring[o + 5]);
    }

    /** A ring closed to the point {@code tip}: a fan of triangles (each a quad with a doubled corner). */
    private static void cap(VertexConsumer c, PoseStack.Pose p, float[] ring, Vector3f tip, Vector3f out, int sides, float v, int light, int argb) {
        for (int k = 0; k < sides; k++) {
            float u0 = (float) k / sides, u1 = (float) (k + 1) / sides;
            ringVertex(c, p, ring, k, u0, v, light, argb);
            ringVertex(c, p, ring, k + 1, u1, v, light, argb);
            RenderHelper.vertex(c, p, tip.x, tip.y, tip.z, (u0 + u1) * .5f, v + .05f, argb, light, out.x, out.y, out.z);
            RenderHelper.vertex(c, p, tip.x, tip.y, tip.z, (u0 + u1) * .5f, v + .05f, argb, light, out.x, out.y, out.z);
        }
    }

    /** Turns the pose so that +Y points along {@code dir}. */
    public static void alignUp(PoseStack poseStack, Vector3f dir) {
        if (dir.lengthSquared() < 1.0E-8f) {
            return;
        }
        poseStack.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), new Vector3f(dir).normalize()));
    }
}
