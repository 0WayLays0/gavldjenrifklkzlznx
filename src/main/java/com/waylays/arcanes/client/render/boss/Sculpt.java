package com.waylays.arcanes.client.render.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.util.Mth;
import org.joml.Vector3f;


/**
 * The sculptor's tools the Boss models are made with, each drawing in the pose's own space (place and turn a part with
 * the pose stack): shapes turned on a lathe, sections swept along a path (blades, tentacles, chains, horns), shapes cut
 * from a plank with bevelled edges (crowns, clock hands, armour plates), rings, cut gems, flat discs.
 *
 * <p>Their faces are wound counter-clockwise seen from outside, their normals smoothed over gentle turns and kept sharp
 * over hard ones, so that the game's light models them; textures are laid by length (so many repeats a block) so a
 * material looks the same on every part.
 */
public final class Sculpt {
    /** Over a turn sharper than this (cosine between the faces' normals), an edge is kept sharp rather than smoothed. */
    private static final float CREASE = .72f;
    private static final Vector3f FRONT = new Vector3f(0, 0, 1);
    private static final Vector3f BACK = new Vector3f(0, 0, -1);
    private static final Vector3f FACE_UP = new Vector3f(0, 1, 0);
    private static final Vector3f FACE_DOWN = new Vector3f(0, -1, 0);
    // Working space kept from one shape to the next (they are drawn by the hundred a frame, on the thread that draws,
    // one at a time): a shape used to make its arrays and vectors afresh each time, thrown away a moment later
    private static float[] latheSr = new float[16], latheSy = new float[16], latheLen = new float[16], ringCos = new float[33], ringSin = new float[33],
            tubeCos = new float[17], tubeSin = new float[17], insetWork = new float[64];
    private static int[] earLeft = new int[32], earTris = new int[96];
    private static final Vector3f OUT = new Vector3f(), O0 = new Vector3f(), O1 = new Vector3f(), I0 = new Vector3f(), I1 = new Vector3f(),
            NF = new Vector3f(), NK = new Vector3f(), AT = new Vector3f();
    private static final float[][] CIRCLES = new float[33][];

    private Sculpt() {}

    // ---------------------------------------------------------------- faces

    public static void put(VertexConsumer c, PoseStack.Pose p, Vector3f at, float u, float v, int argb, int light, Vector3f n) {
        WaterMesh.put(c, p, at, u, v, argb, light, n);
    }

    /** A triangle (counter-clockwise from its front), drawn as a quad with its last corner twice. */
    public static void tri(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, Vector3f d, float ua, float va, float ub, float vb, float ud, float vd,
                           int argb, int light) {
        tri(c, p, a.x, a.y, a.z, b.x, b.y, b.z, d.x, d.y, d.z, ua, va, ub, vb, ud, vd, argb, light);
    }

    /** {@link #tri} from its corners' coordinates: its normal worked out as numbers. */
    private static void tri(VertexConsumer c, PoseStack.Pose p, float ax, float ay, float az, float bx, float by, float bz, float dx, float dy, float dz,
                            float ua, float va, float ub, float vb, float ud, float vd, int argb, int light) {
        float ex = bx - ax, ey = by - ay, ez = bz - az, fx = dx - ax, fy = dy - ay, fz = dz - az;
        float nx = ey * fz - ez * fy, ny = ez * fx - ex * fz, nz = ex * fy - ey * fx;
        float l2 = nx * nx + ny * ny + nz * nz;
        if (l2 < 1.0E-14f) {
            nx = 0;
            ny = 1;
            nz = 0;
        } else {
            float k = org.joml.Math.invsqrt(l2);
            nx *= k;
            ny *= k;
            nz *= k;
        }
        RenderHelper.vertex(c, p, ax, ay, az, ua, va, argb, light, nx, ny, nz);
        RenderHelper.vertex(c, p, bx, by, bz, ub, vb, argb, light, nx, ny, nz);
        RenderHelper.vertex(c, p, dx, dy, dz, ud, vd, argb, light, nx, ny, nz);
        RenderHelper.vertex(c, p, dx, dy, dz, ud, vd, argb, light, nx, ny, nz);
    }

    /** A flat quad (counter-clockwise from its front), its texture square laid from its first corner. */
    public static void quad(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, Vector3f d, Vector3f e, int argb, int light) {
        float ex = b.x - a.x, ey = b.y - a.y, ez = b.z - a.z, fx = d.x - a.x, fy = d.y - a.y, fz = d.z - a.z;
        float nx = ey * fz - ez * fy, ny = ez * fx - ex * fz, nz = ex * fy - ey * fx;
        float l2 = nx * nx + ny * ny + nz * nz;
        if (l2 < 1.0E-14f) {
            nx = 0;
            ny = 1;
            nz = 0;
        } else {
            float k = org.joml.Math.invsqrt(l2);
            nx *= k;
            ny *= k;
            nz *= k;
        }
        RenderHelper.vertex(c, p, a.x, a.y, a.z, 0, 1, argb, light, nx, ny, nz);
        RenderHelper.vertex(c, p, b.x, b.y, b.z, 1, 1, argb, light, nx, ny, nz);
        RenderHelper.vertex(c, p, d.x, d.y, d.z, 1, 0, argb, light, nx, ny, nz);
        RenderHelper.vertex(c, p, e.x, e.y, e.z, 0, 0, argb, light, nx, ny, nz);
    }

    // ---------------------------------------------------------------- the lathe

    /**
     * Turned all the way round the Y axis. {@code prof} lists {r, y} pairs from one end to the other; it faces out where
     * it climbs on the outside (and in where it comes down: the inside of a bell). U goes round ({@code wrap} repeats), V
     * along the profile by length ({@code vScale} repeats a block); the colour runs from {@code from} to {@code to} along it.
     */
    public static void lathe(VertexConsumer c, PoseStack.Pose p, float[] prof, int segs, float wrap, float vScale, int from, int to, int light) {
        lathe(c, p, prof, segs, 0, Mth.TWO_PI, wrap, vScale, from, to, light);
    }

    /** {@link #lathe} over the angles {@code a0} to {@code a1} only (radians round from +X toward +Z). */
    public static void lathe(VertexConsumer c, PoseStack.Pose p, float[] prof, int segs, float a0, float a1, float wrap, float vScale, int from, int to,
                             int light) {
        int n = prof.length / 2;
        if (n < 2) {
            return;
        }
        // Each stretch's normal in the profile's plane (out along r, up along y), and the length along it so far
        float[] sr = latheSr = room(latheSr, n), sy = latheSy = room(latheSy, n);
        float[] len = latheLen = room(latheLen, n);
        len[0] = 0;
        for (int i = 0; i + 1 < n; i++) {
            float dr = prof[2 * i + 2] - prof[2 * i], dy = prof[2 * i + 3] - prof[2 * i + 1];
            float l = Mth.sqrt(dr * dr + dy * dy);
            sr[i] = l < 1.0E-6f ? 1 : dy / l;
            sy[i] = l < 1.0E-6f ? 0 : -dr / l;
            len[i + 1] = len[i] + l;
        }
        float total = Math.max(len[n - 1], 1.0E-4f);
        // The angles round are the same for every stretch: their sines and cosines are worked out once
        float[] cos = ringCos = room(ringCos, segs + 1), sin = ringSin = room(ringSin, segs + 1);
        for (int s = 0; s <= segs; s++) {
            float t = Mth.lerp((float) s / segs, a0, a1);
            cos[s] = Mth.cos(t);
            sin[s] = Mth.sin(t);
        }
        for (int i = 0; i + 1 < n; i++) {
            // The normal at each end of this stretch: shared with the next stretch over a gentle turn
            float nar = endR(sr, sy, n - 1, i, i - 1), nay = endY(sr, sy, n - 1, i, i - 1);
            float nbr = endR(sr, sy, n - 1, i, i + 1), nby = endY(sr, sy, n - 1, i, i + 1);
            int ca = BossMesh.blend(from, to, len[i] / total), cb = BossMesh.blend(from, to, len[i + 1] / total);
            float r0 = prof[2 * i], y0 = prof[2 * i + 1], r1 = prof[2 * i + 2], y1 = prof[2 * i + 3];
            float v0 = len[i] * vScale, v1 = len[i + 1] * vScale;
            for (int s = 0; s < segs; s++) {
                float u0 = (float) s / segs * wrap, u1 = (float) (s + 1) / segs * wrap;
                float c0 = cos[s], s0 = sin[s], c1 = cos[s + 1], s1 = sin[s + 1];
                RenderHelper.vertex(c, p, c0 * r0, y0, s0 * r0, u0, v0, ca, light, c0 * nar, nay, s0 * nar);
                RenderHelper.vertex(c, p, c0 * r1, y1, s0 * r1, u0, v1, cb, light, c0 * nbr, nby, s0 * nbr);
                RenderHelper.vertex(c, p, c1 * r1, y1, s1 * r1, u1, v1, cb, light, c1 * nbr, nby, s1 * nbr);
                RenderHelper.vertex(c, p, c1 * r0, y0, s1 * r0, u1, v0, ca, light, c1 * nar, nay, s1 * nar);
            }
        }
    }

    /** The r of the normal at stretch {@code i}'s end it shares with stretch {@code j} (of {@code count}): shared over a gentle turn. */
    private static float endR(float[] sr, float[] sy, int count, int i, int j) {
        if (j < 0 || j >= count || sr[i] * sr[j] + sy[i] * sy[j] < CREASE) {
            return sr[i];
        }
        float r = sr[i] + sr[j], y = sy[i] + sy[j];
        return r / Mth.sqrt(r * r + y * y);
    }

    /** The y of that normal. */
    private static float endY(float[] sr, float[] sy, int count, int i, int j) {
        if (j < 0 || j >= count || sr[i] * sr[j] + sy[i] * sy[j] < CREASE) {
            return sy[i];
        }
        float r = sr[i] + sr[j], y = sy[i] + sy[j];
        return y / Mth.sqrt(r * r + y * y);
    }

    private static float[] room(float[] a, int n) {
        return a.length >= n ? a : new float[Math.max(n, a.length * 2)];
    }

    private static int[] room(int[] a, int n) {
        return a.length >= n ? a : new int[Math.max(n, a.length * 2)];
    }

    // ---------------------------------------------------------------- the sweep

    /**
     * A loop of {x, y} pairs round a circle, {@code n} points, counter-clockwise. Up to 32 points it is made once and
     * shared: read it, never change it.
     */
    public static float[] circle(int n) {
        if (n >= 0 && n < CIRCLES.length) {
            float[] kept = CIRCLES[n];
            if (kept == null) {
                kept = CIRCLES[n] = makeCircle(n);
            }
            return kept;
        }
        return makeCircle(n);
    }

    private static float[] makeCircle(int n) {
        float[] s = new float[2 * n];
        for (int k = 0; k < n; k++) {
            float a = k * Mth.TWO_PI / n;
            s[2 * k] = Mth.cos(a);
            s[2 * k + 1] = Mth.sin(a);
        }
        return s;
    }

    /** A blade's section: a flat diamond, its edges at x = +-1 and its spine at y = +-1. */
    public static final float[] DIAMOND = {1, 0, 0, 1, -1, 0, 0, -1};
    /** A flat bar's section (a strap, a plank seen end on). */
    public static final float[] RECT = {1, -1, 1, 1, -1, 1, -1, -1};
    /** A single-edged blade's section: keen at x = 1, a flat back at x = -1. */
    public static final float[] WEDGE = {1, 0, -.6f, .9f, -1, .7f, -1, -.7f, -.6f, -.9f};

    /**
     * The section (a counter-clockwise loop of {x, y} pairs) swept along {@code path}: at each point laid square to the
     * path, x along a side carried down the path without twisting (first as near {@code hint} as it can be), y across both,
     * scaled by {@code sx[i]}, {@code sy[i]}. A sharp section keeps every corner's edge (blades); a smooth one is shaded
     * round (tentacles, cords). U goes round the section, V along the path by length ({@code vScale} repeats a block).
     * The ends are closed if {@code caps}.
     */
    public static void sweep(VertexConsumer c, PoseStack.Pose p, Vector3f[] path, float[] sx, float[] sy, float[] sec, boolean sharp, Vector3f hint, float vScale,
                             int[] argb, boolean caps, int light) {
        int n = path.length, m = sec.length / 2;
        if (n < 2 || m < 3) {
            return;
        }
        // Its working space is kept from one sweep to the next (it is thrown away at every sweep otherwise, and sweeps are
        // drawn by the hundred a frame); a sweep drawn while another is (none is) works in its own
        Work w = WORK.get();
        if (w.busy) {
            w = new Work();
        }
        w.busy = true;
        try {
            sweep(c, p, path, sx, sy, sec, sharp, hint, vScale, argb, caps, light, n, m, w.fit(n, m));
        } finally {
            w.busy = false;
        }
    }

    private static void sweep(VertexConsumer c, PoseStack.Pose p, Vector3f[] path, float[] sx, float[] sy, float[] sec, boolean sharp, Vector3f hint,
                              float vScale, int[] argb, boolean caps, int light, int n, int m, Work w) {
        Vector3f[] xs = w.xs, ys = w.ys, ts = w.ts;
        float[] v = w.v;
        Vector3f side = null;
        for (int i = 0; i < n; i++) {
            Vector3f t = ts[i].set(path[Math.min(n - 1, i + 1)]).sub(path[Math.max(0, i - 1)]);
            if (t.lengthSquared() < 1.0E-12f) {
                if (i > 0) {
                    t.set(ts[i - 1]);
                } else {
                    t.set(0, 1, 0);
                }
            }
            t.normalize();
            if (side == null) {
                side = hint != null ? w.side.set(hint) : BossMesh.across(t, w.side);
            }
            float along = side.dot(t);
            side.sub(t.x * along, t.y * along, t.z * along);
            if (side.lengthSquared() < 1.0E-8f) {
                BossMesh.across(t, side);
            }
            side.normalize();
            xs[i].set(side);
            ys[i].set(t).cross(side).normalize();
            v[i] = i == 0 ? 0 : v[i - 1] + path[i].distance(path[i - 1]) * vScale;
        }
        // The section's edge normals (out of each edge) and its corners' (smoothed)
        float[] ex = w.ex, ey = w.ey;
        for (int k = 0; k < m; k++) {
            int k1 = (k + 1) % m;
            float dx = sec[2 * k1] - sec[2 * k], dy = sec[2 * k1 + 1] - sec[2 * k + 1];
            float l = Mth.sqrt(dx * dx + dy * dy);
            ex[k] = l < 1.0E-6f ? 0 : dy / l;
            ey[k] = l < 1.0E-6f ? 1 : -dx / l;
        }
        // The normal of each edge (sharp) or corner (smooth, the two edges' meeting there), as numbers in pairs
        float[] nrm = w.nrm;
        for (int k = 0; k < m; k++) {
            float x = ex[k], y = ey[k];
            if (!sharp) {
                int j = (k + m - 1) % m;
                float cx = ex[k] + ex[j], cy = ey[k] + ey[j];
                float l = Mth.sqrt(cx * cx + cy * cy);
                if (!(l < 1.0E-6f)) {
                    x = cx / l;
                    y = cy / l;
                }
            }
            nrm[2 * k] = x;
            nrm[2 * k + 1] = y;
        }
        // Each ring of the swept section (its points, and the normals there) worked out once, as numbers three to a
        // point (neighbouring quads share them): only the ring being drawn from and the next are kept, not all of them
        float[] pts0 = w.pts0, dirs0 = w.dirs0, pts1 = w.pts1, dirs1 = w.dirs1;
        ring(path, xs, ys, sx, sy, sec, nrm, m, 0, pts0, dirs0, w.work);
        for (int i = 0; i + 1 < n; i++) {
            ring(path, xs, ys, sx, sy, sec, nrm, m, i + 1, pts1, dirs1, w.work);
            for (int k = 0; k < m; k++) {
                int k1 = (k + 1) % m;
                // A sharp section's quad takes its own edge's normal at both its sides; a smooth one each corner's
                int kb = sharp ? k : k1;
                float u0 = (float) k / m, u1 = (float) (k + 1) / m;
                put(c, p, pts0, 3 * k, dirs0, 3 * k, u0, v[i], argb[i], light);
                put(c, p, pts0, 3 * k1, dirs0, 3 * kb, u1, v[i], argb[i], light);
                put(c, p, pts1, 3 * k1, dirs1, 3 * kb, u1, v[i + 1], argb[i + 1], light);
                put(c, p, pts1, 3 * k, dirs1, 3 * k, u0, v[i + 1], argb[i + 1], light);
            }
            float[] swap = pts0;
            pts0 = pts1;
            pts1 = swap;
            swap = dirs0;
            dirs0 = dirs1;
            dirs1 = swap;
        }
        if (caps) {
            cap(c, p, path, xs, ys, sx, sy, sec, 0, w.end.set(ts[0]).negate(), argb[0], light, true, w);
            cap(c, p, path, xs, ys, sx, sy, sec, n - 1, ts[n - 1], argb[n - 1], light, false, w);
        }
    }

    private static final ThreadLocal<Work> WORK = ThreadLocal.withInitial(Work::new);

    /** A sweep's working space: its path's frames and lengths, its section's normals, two rings, a few points. */
    private static final class Work {
        boolean busy;
        Vector3f[] xs = {}, ys = {}, ts = {};
        float[] v = {}, ex = {}, ey = {}, nrm = {}, pts0 = {}, dirs0 = {}, pts1 = {}, dirs1 = {};
        final Vector3f side = new Vector3f(), work = new Vector3f(), end = new Vector3f(), a = new Vector3f(), b = new Vector3f(), d = new Vector3f();

        /** Room for a path of {@code n} points and a section of {@code m}. */
        Work fit(int n, int m) {
            if (xs.length < n) {
                xs = vectors(n);
                ys = vectors(n);
                ts = vectors(n);
                v = new float[n];
            }
            if (ex.length < m) {
                ex = new float[m];
                ey = new float[m];
                nrm = new float[2 * m];
                pts0 = new float[3 * m];
                dirs0 = new float[3 * m];
                pts1 = new float[3 * m];
                dirs1 = new float[3 * m];
            }
            return this;
        }

        private static Vector3f[] vectors(int n) {
            Vector3f[] out = new Vector3f[n];
            for (int i = 0; i < n; i++) {
                out[i] = new Vector3f();
            }
            return out;
        }
    }

    /** Ring {@code i} of a sweep: each point of the section there into {@code pts}, its normal into {@code dirs}. */
    private static void ring(Vector3f[] path, Vector3f[] xs, Vector3f[] ys, float[] sx, float[] sy, float[] sec, float[] nrm, int m, int i, float[] pts,
                             float[] dirs, Vector3f work) {
        for (int k = 0; k < m; k++) {
            keep(pts, 3 * k, at(path, xs, ys, sx, sy, sec, i, k, work));
            keep(dirs, 3 * k, dir(xs, ys, sx, sy, i, nrm[2 * k], nrm[2 * k + 1], work));
        }
    }

    /** {@code v} written into {@code into} from {@code o}. */
    private static void keep(float[] into, int o, Vector3f v) {
        into[o] = v.x;
        into[o + 1] = v.y;
        into[o + 2] = v.z;
    }

    /** A corner at {@code pts[o..o+2]}, its normal {@code dirs[d..d+2]}. */
    private static void put(VertexConsumer c, PoseStack.Pose p, float[] pts, int o, float[] dirs, int d, float u, float v, int argb, int light) {
        RenderHelper.vertex(c, p, pts[o], pts[o + 1], pts[o + 2], u, v, argb, light, dirs[d], dirs[d + 1], dirs[d + 2]);
    }

    /** Point {@code k} of the section at path point {@code i}, worked out in {@code dest}. */
    private static Vector3f at(Vector3f[] path, Vector3f[] xs, Vector3f[] ys, float[] sx, float[] sy, float[] sec, int i, int k, Vector3f dest) {
        float b = sec[2 * k + 1] * sy[i];
        Vector3f y = ys[i];
        return dest.set(xs[i]).mul(sec[2 * k] * sx[i]).add(y.x * b, y.y * b, y.z * b).add(path[i]);
    }

    /** The normal {@code (nx, ny)} of the section at path point {@code i}, worked out in {@code dest}. */
    private static Vector3f dir(Vector3f[] xs, Vector3f[] ys, float[] sx, float[] sy, int i, float nx, float ny, Vector3f dest) {
        // A section squashed one way has its normals pushed the other
        float x = nx / Math.max(sx[i], 1.0E-4f), y = ny / Math.max(sy[i], 1.0E-4f);
        Vector3f yi = ys[i];
        Vector3f d = dest.set(xs[i]).mul(x).add(yi.x * y, yi.y * y, yi.z * y);
        return d.lengthSquared() < 1.0E-12f ? d.set(xs[i]) : d.normalize();
    }

    private static void cap(VertexConsumer c, PoseStack.Pose p, Vector3f[] path, Vector3f[] xs, Vector3f[] ys, float[] sx, float[] sy, float[] sec, int i,
                            Vector3f n, int argb, int light, boolean reverse, Work w) {
        int m = sec.length / 2;
        if (sx[i] < 1.0E-4f && sy[i] < 1.0E-4f) {
            return;
        }
        for (int k = 1; k + 1 < m; k++) {
            int a = 0, b = reverse ? k + 1 : k, d = reverse ? k : k + 1;
            Vector3f pa = at(path, xs, ys, sx, sy, sec, i, a, w.a), pb = at(path, xs, ys, sx, sy, sec, i, b, w.b), pd = at(path, xs, ys, sx, sy, sec, i, d, w.d);
            put(c, p, pa, sec[2 * a] * .5f + .5f, sec[2 * a + 1] * .5f + .5f, argb, light, n);
            put(c, p, pb, sec[2 * b] * .5f + .5f, sec[2 * b + 1] * .5f + .5f, argb, light, n);
            put(c, p, pd, sec[2 * d] * .5f + .5f, sec[2 * d + 1] * .5f + .5f, argb, light, n);
            put(c, p, pd, sec[2 * d] * .5f + .5f, sec[2 * d + 1] * .5f + .5f, argb, light, n);
        }
    }

    /** The same colour {@code n} times. */
    public static int[] fill(int argb, int n) {
        int[] a = new int[n];
        java.util.Arrays.fill(a, argb);
        return a;
    }

    /** The same size {@code n} times. */
    public static float[] fill(float v, int n) {
        float[] a = new float[n];
        java.util.Arrays.fill(a, v);
        return a;
    }

    /** {@code n} colours from {@code from} to {@code to}. */
    public static int[] fade(int from, int to, int n) {
        int[] a = new int[n];
        for (int i = 0; i < n; i++) {
            a[i] = BossMesh.blend(from, to, n == 1 ? 0 : (float) i / (n - 1));
        }
        return a;
    }

    /** {@code n} points along a quadratic curve from {@code a} through (near) {@code mid} to {@code b}. */
    public static Vector3f[] curve(Vector3f a, Vector3f mid, Vector3f b, int n) {
        Vector3f[] pts = new Vector3f[n];
        for (int i = 0; i < n; i++) {
            float t = (float) i / (n - 1), s = 1 - t;
            float ka = s * s, km = 2 * s * t, kb = t * t;
            pts[i] = new Vector3f(a.x * ka + mid.x * km + b.x * kb, a.y * ka + mid.y * km + b.y * kb, a.z * ka + mid.z * km + b.z * kb);
        }
        return pts;
    }

    /** {@code n} points along a cubic curve from {@code a} to {@code b}, leaving {@code a} toward {@code c1} and coming to {@code b} from {@code c2}. */
    public static Vector3f[] bezier(Vector3f a, Vector3f c1, Vector3f c2, Vector3f b, int n) {
        Vector3f[] pts = new Vector3f[n];
        for (int i = 0; i < n; i++) {
            float t = (float) i / (n - 1), s = 1 - t;
            float ka = s * s * s, k1 = 3 * s * s * t, k2 = 3 * s * t * t, kb = t * t * t;
            pts[i] = new Vector3f(a.x * ka + c1.x * k1 + c2.x * k2 + b.x * kb, a.y * ka + c1.y * k1 + c2.y * k2 + b.y * kb,
                    a.z * ka + c1.z * k1 + c2.z * k2 + b.z * kb);
        }
        return pts;
    }

    /** {@code n} values from {@code a} to {@code b}, eased by the power {@code pow} (1 straight). */
    public static float[] taper(float a, float b, int n, float pow) {
        float[] r = new float[n];
        for (int i = 0; i < n; i++) {
            float t = n == 1 ? 0 : (float) i / (n - 1);
            r[i] = Mth.lerp((float) Math.pow(t, pow), a, b);
        }
        return r;
    }

    // ---------------------------------------------------------------- the plank

    /**
     * A shape cut from a plank: {@code outline} (a counter-clockwise loop of {x, y} pairs, need not be convex) in the XY
     * plane, {@code depth} thick along Z round 0, its edges bevelled {@code bevel} deep (0 for none). Its faces show the
     * texture flat ({@code uvScale} repeats a block, from the origin); its rim the colour {@code rim}.
     */
    public static void slab(VertexConsumer c, PoseStack.Pose p, float[] outline, float depth, float bevel, float uvScale, int argb, int rim, int light) {
        int m = outline.length / 2;
        if (m < 3) {
            return;
        }
        float h = depth * .5f;
        float b = Math.min(bevel, h * .9f);
        float[] inner = outline;
        if (b > 0) {
            inner = insetWork = room(insetWork, outline.length);
            inset(outline, b, inner);
        }
        int count = triangulate(inner, m);
        int[] tris = earTris;
        for (int t = 0; t + 2 < count; t += 3) {
            int i = tris[t], j = tris[t + 1], k = tris[t + 2];
            face(c, p, inner, i, j, k, h, uvScale, argb, light, FRONT, false);
            face(c, p, inner, i, k, j, -h, uvScale, argb, light, BACK, true);
        }
        float hb = h - b;
        // Its edges worked out in the same eight vectors, one after another (each edge used to make sixteen of its own)
        Vector3f out = OUT, o0 = O0, o1 = O1, i0 = I0, i1 = I1, nf = NF, nk = NK, at = AT;
        for (int k = 0; k < m; k++) {
            int k1 = (k + 1) % m;
            float dx = outline[2 * k1] - outline[2 * k], dy = outline[2 * k1 + 1] - outline[2 * k + 1];
            float l = Mth.sqrt(dx * dx + dy * dy);
            if (l < 1.0E-6f) {
                continue;
            }
            out.set(dy / l, -dx / l, 0);
            o0.set(outline[2 * k], outline[2 * k + 1], 0);
            o1.set(outline[2 * k1], outline[2 * k1 + 1], 0);
            float u0 = 0, u1 = l * uvScale;
            // The rim
            put(c, p, at.set(o0).add(0, 0, hb), u0, 0, rim, light, out);
            put(c, p, at.set(o0).add(0, 0, -hb), u0, depth * uvScale, rim, light, out);
            put(c, p, at.set(o1).add(0, 0, -hb), u1, depth * uvScale, rim, light, out);
            put(c, p, at.set(o1).add(0, 0, hb), u1, 0, rim, light, out);
            if (b > 0) {
                i0.set(inner[2 * k], inner[2 * k + 1], 0);
                i1.set(inner[2 * k1], inner[2 * k1 + 1], 0);
                nf.set(out).add(0, 0, 1).normalize();
                nk.set(out).add(0, 0, -1).normalize();
                // The bevel to the front face, then to the back
                put(c, p, at.set(i0).add(0, 0, h), u0, 0, argb, light, nf);
                put(c, p, at.set(o0).add(0, 0, hb), u0, b * uvScale, argb, light, nf);
                put(c, p, at.set(o1).add(0, 0, hb), u1, b * uvScale, argb, light, nf);
                put(c, p, at.set(i1).add(0, 0, h), u1, 0, argb, light, nf);
                put(c, p, at.set(o0).add(0, 0, -hb), u0, b * uvScale, argb, light, nk);
                put(c, p, at.set(i0).add(0, 0, -h), u0, 0, argb, light, nk);
                put(c, p, at.set(i1).add(0, 0, -h), u1, 0, argb, light, nk);
                put(c, p, at.set(o1).add(0, 0, -hb), u1, b * uvScale, argb, light, nk);
            }
        }
    }

    private static void face(VertexConsumer c, PoseStack.Pose p, float[] poly, int i, int j, int k, float z, float uv, int argb, int light, Vector3f n,
                             boolean mirror) {
        // Its corners i, j, k, and k again (a triangle drawn as a quad)
        corner(c, p, poly, i, z, uv, argb, light, n, mirror);
        corner(c, p, poly, j, z, uv, argb, light, n, mirror);
        corner(c, p, poly, k, z, uv, argb, light, n, mirror);
        corner(c, p, poly, k, z, uv, argb, light, n, mirror);
    }

    private static void corner(VertexConsumer c, PoseStack.Pose p, float[] poly, int q, float z, float uv, int argb, int light, Vector3f n, boolean mirror) {
        float x = poly[2 * q], y = poly[2 * q + 1];
        RenderHelper.vertex(c, p, x, y, z, (mirror ? -x : x) * uv, -y * uv, argb, light, n.x, n.y, n.z);
    }

    /** The outline moved in by {@code d} along its edges' normals (corners mitred, not too far). */
    public static float[] inset(float[] poly, float d) {
        float[] out = new float[poly.length];
        inset(poly, d, out);
        return out;
    }

    /** {@link #inset} into {@code out} (as long as the outline at least). */
    private static void inset(float[] poly, float d, float[] out) {
        int m = poly.length / 2;
        for (int k = 0; k < m; k++) {
            int j = (k + m - 1) % m, k1 = (k + 1) % m;
            // The two edges' inward normals at this corner (as numbers, not two arrays a corner)
            float n0x = edgeInX(poly, j, k), n0y = edgeInY(poly, j, k), n1x = edgeInX(poly, k, k1), n1y = edgeInY(poly, k, k1);
            float bx = n0x + n1x, by = n0y + n1y;
            float bl = Mth.sqrt(bx * bx + by * by);
            if (bl < 1.0E-5f) {
                bx = n1x;
                by = n1y;
                bl = 1;
            }
            bx /= bl;
            by /= bl;
            float cos = bx * n1x + by * n1y;
            float reach = d / Math.max(cos, .35f);
            out[2 * k] = poly[2 * k] + bx * reach;
            out[2 * k + 1] = poly[2 * k + 1] + by * reach;
        }
    }

    /** The inward normal of the edge from corner {@code a} to {@code b}: its x, then its y (0, 0 for an edge of no length). */
    private static float edgeInX(float[] poly, int a, int b) {
        float dx = poly[2 * b] - poly[2 * a], dy = poly[2 * b + 1] - poly[2 * a + 1];
        float l = Mth.sqrt(dx * dx + dy * dy);
        return l < 1.0E-6f ? 0 : -dy / l;
    }

    private static float edgeInY(float[] poly, int a, int b) {
        float dx = poly[2 * b] - poly[2 * a], dy = poly[2 * b + 1] - poly[2 * a + 1];
        float l = Mth.sqrt(dx * dx + dy * dy);
        return l < 1.0E-6f ? 0 : dx / l;
    }

    /** The outline (a counter-clockwise loop) cut into triangles by clipping ears; a list of corner indices, three by three. */
    public static int[] triangulate(float[] poly) {
        int count = triangulate(poly, poly.length / 2);
        return java.util.Arrays.copyOf(earTris, count);
    }

    /**
     * {@link #triangulate} of the first {@code m} corners of {@code poly}, into {@link #earTris}; how many indices it
     * holds. The corners left are kept as numbers in a row (they used to be a list of boxed numbers, made each time).
     */
    private static int triangulate(float[] poly, int m) {
        int[] left = earLeft = room(earLeft, m);
        int[] tris = earTris = room(earTris, 3 * Math.max(1, m));
        int size = m, count = 0;
        for (int k = 0; k < m; k++) {
            left[k] = k;
        }
        int guard = 0;
        while (size > 3 && guard++ < m * m) {
            boolean cut = false;
            for (int q = 0; q < size; q++) {
                int a = left[(q + size - 1) % size], b = left[q], d = left[(q + 1) % size];
                if (cross(poly, a, b, d) <= 1.0E-7f) {
                    continue;
                }
                boolean empty = true;
                for (int x = 0; x < size; x++) {
                    int r = left[x];
                    if (r != a && r != b && r != d && inside(poly, r, a, b, d)) {
                        empty = false;
                        break;
                    }
                }
                if (empty) {
                    tris[count++] = a;
                    tris[count++] = b;
                    tris[count++] = d;
                    System.arraycopy(left, q + 1, left, q, size - q - 1);
                    size--;
                    cut = true;
                    break;
                }
            }
            if (!cut) {
                break;
            }
        }
        if (size >= 3) {
            // What is left (if the outline was not quite simple), as a fan
            for (int q = 1; q + 1 < size; q++) {
                tris[count++] = left[0];
                tris[count++] = left[q];
                tris[count++] = left[q + 1];
            }
        }
        return count;
    }

    private static float cross(float[] poly, int a, int b, int d) {
        return (poly[2 * b] - poly[2 * a]) * (poly[2 * d + 1] - poly[2 * a + 1]) - (poly[2 * b + 1] - poly[2 * a + 1]) * (poly[2 * d] - poly[2 * a]);
    }

    private static boolean inside(float[] poly, int r, int a, int b, int d) {
        float px = poly[2 * r], py = poly[2 * r + 1];
        return side(px, py, poly, a, b) >= 0 && side(px, py, poly, b, d) >= 0 && side(px, py, poly, d, a) >= 0;
    }

    private static float side(float px, float py, float[] poly, int a, int b) {
        return (poly[2 * b] - poly[2 * a]) * (py - poly[2 * a + 1]) - (poly[2 * b + 1] - poly[2 * a + 1]) * (px - poly[2 * a]);
    }

    /** A rectangle {@code w} by {@code h} round the origin, its corners cut {@code cut} deep: an outline for {@link #slab}. */
    public static float[] rect(float w, float h, float cut) {
        float x = w * .5f, y = h * .5f;
        if (cut <= 0) {
            return new float[] {-x, -y, x, -y, x, y, -x, y};
        }
        return new float[] {-x + cut, -y, x - cut, -y, x, -y + cut, x, y - cut, x - cut, y, -x + cut, y, -x, y - cut, -x, -y + cut};
    }

    /** A plate {@code w} by {@code h} by {@code d} round the origin, every edge bevelled {@code bevel}: an armour plate, a brick, a tile. */
    public static void block(VertexConsumer c, PoseStack.Pose p, float w, float h, float d, float bevel, float uvScale, int argb, int light) {
        // Its outline worked out in a row kept for it (a plate is drawn by the dozen a frame)
        float x = w * .5f, y = h * .5f, cut = bevel;
        float[] o = cut <= 0 ? RECT4 : RECT8;
        if (cut <= 0) {
            o[0] = -x; o[1] = -y; o[2] = x; o[3] = -y; o[4] = x; o[5] = y; o[6] = -x; o[7] = y;
        } else {
            o[0] = -x + cut; o[1] = -y; o[2] = x - cut; o[3] = -y; o[4] = x; o[5] = -y + cut; o[6] = x; o[7] = y - cut;
            o[8] = x - cut; o[9] = y; o[10] = -x + cut; o[11] = y; o[12] = -x; o[13] = y - cut; o[14] = -x; o[15] = -y + cut;
        }
        slab(c, p, o, d, bevel, uvScale, argb, argb, light);
    }

    private static final float[] RECT4 = new float[8], RECT8 = new float[16];

    // ---------------------------------------------------------------- rings, gems, discs

    /**
     * A ring round the Y axis, {@code big} across to the middle of its tube, the tube {@code small} across; over the
     * angles {@code a0} to {@code a1}. U along the ring ({@code wrap} repeats), V round its tube.
     */
    public static void torus(VertexConsumer c, PoseStack.Pose p, float big, float small, int segs, int sides, float a0, float a1, float wrap, int argb,
                             int light) {
        // The angles round each way are shared by neighbouring quads: their sines and cosines are worked out once
        float[] ct = ringCos = room(ringCos, segs + 1), st = ringSin = room(ringSin, segs + 1);
        float[] cb = tubeCos = room(tubeCos, sides + 1), sb = tubeSin = room(tubeSin, sides + 1);
        for (int s = 0; s <= segs; s++) {
            float t = Mth.lerp((float) s / segs, a0, a1);
            ct[s] = Mth.cos(t);
            st[s] = Mth.sin(t);
        }
        for (int k = 0; k <= sides; k++) {
            float b = k * Mth.TWO_PI / sides;
            cb[k] = Mth.cos(b);
            sb[k] = Mth.sin(b);
        }
        for (int s = 0; s < segs; s++) {
            for (int k = 0; k < sides; k++) {
                float u0 = (float) s / segs * wrap, u1 = (float) (s + 1) / segs * wrap, v0 = (float) k / sides, v1 = (float) (k + 1) / sides;
                torusPut(c, p, big, small, ct[s], st[s], cb[k], sb[k], u0, v0, argb, light);
                torusPut(c, p, big, small, ct[s], st[s], cb[k + 1], sb[k + 1], u0, v1, argb, light);
                torusPut(c, p, big, small, ct[s + 1], st[s + 1], cb[k + 1], sb[k + 1], u1, v1, argb, light);
                torusPut(c, p, big, small, ct[s + 1], st[s + 1], cb[k], sb[k], u1, v0, argb, light);
            }
        }
    }

    private static void torusPut(VertexConsumer c, PoseStack.Pose p, float big, float small, float ct, float st, float cb, float sb, float u, float v, int argb,
                                 int light) {
        float ring = big + small * cb;
        RenderHelper.vertex(c, p, ct * ring, small * sb, st * ring, u, v, argb, light, ct * cb, sb, st * cb);
    }

    /**
     * A cut gem, its girdle {@code r} across round the Y axis: a flat table on top of a crown {@code crown} high, a
     * pavilion {@code pavilion} deep down to its point; {@code facets} round. Each facet catches the light on its own.
     */
    public static void gem(VertexConsumer c, PoseStack.Pose p, float r, float crown, float pavilion, int facets, int argb, int light) {
        float tr = r * .58f;
        for (int k = 0; k < facets; k++) {
            float a0 = k * Mth.TWO_PI / facets, a1 = (k + 1) * Mth.TWO_PI / facets, am = (a0 + a1) * .5f;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            // The girdle's corners (g), the table's (t), the crown's middle (m), as numbers
            float g0x = c0 * r, g0z = s0 * r, g1x = c1 * r, g1z = s1 * r;
            float t0x = c0 * tr, t0z = s0 * tr, t1x = c1 * tr, t1z = s1 * tr;
            float mx = Mth.cos(am) * r * .82f, my = crown * .45f, mz = Mth.sin(am) * r * .82f;
            // The crown in two facets, the table, the pavilion
            tri(c, p, g0x, 0, g0z, mx, my, mz, g1x, 0, g1z, 0, 1, .5f, .5f, 1, 1, argb, light);
            tri(c, p, g0x, 0, g0z, t0x, crown, t0z, mx, my, mz, 0, 1, 0, 0, .5f, .5f, argb, light);
            tri(c, p, mx, my, mz, t1x, crown, t1z, g1x, 0, g1z, .5f, .5f, 1, 0, 1, 1, argb, light);
            tri(c, p, mx, my, mz, t0x, crown, t0z, t1x, crown, t1z, .5f, .5f, 0, 0, 1, 0, argb, light);
            tri(c, p, 0, crown, 0, t1x, crown, t1z, t0x, crown, t0z, .5f, .5f, 1, 0, 0, 0, argb, light);
            tri(c, p, g0x, 0, g0z, g1x, 0, g1z, 0, -pavilion, 0, 0, 0, 1, 0, .5f, 1, argb, light);
        }
    }

    /**
     * A flat ring lying in the XZ plane facing up, from {@code r0} to {@code r1}: the texture laid flat over the disc of
     * radius {@code r1} (its middle at the texture's middle), turned {@code turn}; seen from both sides if {@code both}.
     */
    public static void disc(VertexConsumer c, PoseStack.Pose p, float r0, float r1, int segs, float turn, int argb, int light, boolean both) {
        float cs = Mth.cos(turn), sn = Mth.sin(turn);
        for (int s = 0; s < segs; s++) {
            float a0 = s * Mth.TWO_PI / segs, a1 = (s + 1) * Mth.TWO_PI / segs;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            float i0x = c0 * r0, i0z = s0 * r0, i1x = c1 * r0, i1z = s1 * r0;
            float o0x = c0 * r1, o0z = s0 * r1, o1x = c1 * r1, o1z = s1 * r1;
            // Wound to face up (round from +X toward +Z, which seen from above is counter-clockwise)
            flat(c, p, i0x, i0z, r1, cs, sn, argb, light, FACE_UP);
            flat(c, p, i1x, i1z, r1, cs, sn, argb, light, FACE_UP);
            flat(c, p, o1x, o1z, r1, cs, sn, argb, light, FACE_UP);
            flat(c, p, o0x, o0z, r1, cs, sn, argb, light, FACE_UP);
            if (both) {
                flat(c, p, o0x, o0z, r1, cs, sn, argb, light, FACE_DOWN);
                flat(c, p, o1x, o1z, r1, cs, sn, argb, light, FACE_DOWN);
                flat(c, p, i1x, i1z, r1, cs, sn, argb, light, FACE_DOWN);
                flat(c, p, i0x, i0z, r1, cs, sn, argb, light, FACE_DOWN);
            }
        }
    }

    /** A corner of a disc lying flat at ({@code x}, 0, {@code z}), its texture laid flat over the disc of radius {@code r}, turned. */
    private static void flat(VertexConsumer c, PoseStack.Pose p, float x, float z, float r, float cs, float sn, int argb, int light, Vector3f n) {
        float tx = x * cs - z * sn, tz = x * sn + z * cs;
        RenderHelper.vertex(c, p, x, 0, z, tx / (2 * r) + .5f, tz / (2 * r) + .5f, argb, light, n.x, n.y, n.z);
    }
}
