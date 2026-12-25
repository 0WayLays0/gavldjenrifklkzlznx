package com.waylays.arcanes.client.render.frost;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.Blocky;
import com.waylays.arcanes.client.render.RenderHelper;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What the White Silence is cut from. Ice is built on six, and so is all of this: crystals of six faces with a bevelled head, flat plates of six sides, blades of silver thread, and a dome of
 * hexagons. Each face is lit for itself, and each edge has a hair of white on it: it is by its edges that one sees ice.
 */
final class Jewel {
    static final int SNOW = 0xFFFFFFFF, PALE = 0xFFE2F3FF, AQUA = 0xFFA8DEF8, GLACIER = 0xFF68B2E8, SAPPHIRE = 0xFF306ECC, ABYSS = 0xFF183E8E, LILAC = 0xFFDED0FF;
    private static final float PX = Blocky.PX;

    /** While it is so, what is cut is light itself: as bright whichever way it turns. For what hangs in the sky and is seen from below. */
    private static boolean alight;

    private Jewel() {}

    static void alight(boolean yes) {
        alight = yes;
    }

    /** The same colour, seen through by {@code k}. */
    static int seen(int rgb, float k) {
        return (int) (255 * Mth.clamp(k, 0, 1)) << 24 | rgb & 0xFFFFFF;
    }

    /** From one colour to another, how much one sees of them too. */
    static int mix(int a, int b, float t) {
        t = Mth.clamp(t, 0, 1);
        int out = 0;
        for (int s = 0; s < 32; s += 8) {
            out |= (int) Mth.lerp(t, a >>> s & 255, b >>> s & 255) << s;
        }
        return out;
    }

    private static Vector3f v(Vector3f at, Vector3f a, float ka, Vector3f b, float kb) {
        return new Vector3f(at.x + a.x * ka + b.x * kb, at.y + a.y * ka + b.y * kb, at.z + a.z * ka + b.z * kb);
    }

    /** A point {@code t} of the way from {@code a} to {@code b}. */
    static Vector3f way(Vector3f a, Vector3f b, float t) {
        return new Vector3f(a).lerp(b, t);
    }

    /** Four corners in turn, their places in the texture, their colours; turned away from {@code from}. */
    static void quad(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, Vector3f d, Vector3f e, float ua, float va, float ub, float vb, float ud, float vd, float ue, float ve, int ca, int cb, int cd, int ce,
                     Vector3f from, int light) {
        // (from its two diagonals: a corner may be on another, and it is a triangle)
        Vector3f n = new Vector3f(d).sub(a).cross(new Vector3f(e).sub(b));
        if (n.lengthSquared() < 1.0E-10f) {
            return;
        }
        n.normalize();
        if (n.x * (a.x + d.x - 2 * from.x) + n.y * (a.y + d.y - 2 * from.y) + n.z * (a.z + d.z - 2 * from.z) < 0) {
            n.negate();
        }
        if (alight) {
            n.set(0, 1, 0);
        }
        RenderHelper.vertex(c, p, a.x, a.y, a.z, ua, va, ca, light, n.x, n.y, n.z);
        RenderHelper.vertex(c, p, b.x, b.y, b.z, ub, vb, cb, light, n.x, n.y, n.z);
        RenderHelper.vertex(c, p, d.x, d.y, d.z, ud, vd, cd, light, n.x, n.y, n.z);
        RenderHelper.vertex(c, p, e.x, e.y, e.z, ue, ve, ce, light, n.x, n.y, n.z);
    }

    /** A piece of a skin drawn over ribs: from {@code a} to {@code b} across one, from {@code e} to {@code d} across the next; its outside is always on the same side, hollow or not. */
    static void skin(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, Vector3f d, Vector3f e, float u0, float u1, float v0, float v1, int ca, int cb, int light) {
        Vector3f n = new Vector3f(e).add(d).sub(a).sub(b).cross(new Vector3f(b).add(d).sub(a).sub(e));
        if (n.lengthSquared() < 1.0E-10f) {
            return;
        }
        n.normalize();
        RenderHelper.vertex(c, p, a.x, a.y, a.z, u0, v0, ca, light, n.x, n.y, n.z);
        RenderHelper.vertex(c, p, b.x, b.y, b.z, u0, v1, cb, light, n.x, n.y, n.z);
        RenderHelper.vertex(c, p, d.x, d.y, d.z, u1, v1, cb, light, n.x, n.y, n.z);
        RenderHelper.vertex(c, p, e.x, e.y, e.z, u1, v0, ca, light, n.x, n.y, n.z);
    }

    /**
     * A crystal of six faces from {@code base} to {@code tip}, {@code r} from its middle to its edges, its bevelled head {@code head} (0 to 1) of its length: {@code foot} its colour below,
     * {@code top} above, {@code edge} along its edges (their own see-through each).
     */
    static void gem(VertexConsumer c, PoseStack.Pose p, Vector3f base, Vector3f tip, float r, float head, int foot, int top, int edge, int light, int seed) {
        Vector3f y = new Vector3f(tip).sub(base);
        float len = y.length();
        if (len < .01f || r < .002f) {
            return;
        }
        y.div(len);
        Vector3f[] f = Blocky.frame(y);
        float turn = Blocky.hash(seed) * Mth.TWO_PI, u = Blocky.hash(seed + 1), v0 = Blocky.hash(seed + 2), body = len * (1 - head), w = Math.min(PX * .55f, r * .22f) / r;
        Vector3f neck = v(base, y, body, y, 0), top0 = v(tip, f[0], r * .30f * (Blocky.hash(seed + 3) - .5f), f[1], r * .30f * (Blocky.hash(seed + 4) - .5f));
        Vector3f middle = v(base, y, body * .5f, y, 0);
        for (int k = 0; k < 6; k++) {
            float a = turn + k * Mth.TWO_PI / 6, b = a + Mth.TWO_PI / 6;
            // A cut stone: no two faces side by side are as bright
            float lit = k % 2 == 0 ? 1.0f : .84f + .10f * Blocky.hash(seed + k * 3);
            int cf = Blocky.shade(foot, lit), ct = Blocky.shade(top, lit);
            Vector3f a0 = v(base, f[0], Mth.cos(a) * r * .86f, f[1], Mth.sin(a) * r * .86f), b0 = v(base, f[0], Mth.cos(b) * r * .86f, f[1], Mth.sin(b) * r * .86f);
            // Its shoulder is not level: each face ends where it will
            float da = head * len * .35f * (Blocky.hash(seed + k * 7) - .5f), db = head * len * .35f * (Blocky.hash(seed + (k + 1) % 6 * 7) - .5f);
            Vector3f a1 = v(neck, f[0], Mth.cos(a) * r, f[1], Mth.sin(a) * r).add(y.x * da, y.y * da, y.z * da), b1 = v(neck, f[0], Mth.cos(b) * r, f[1], Mth.sin(b) * r).add(y.x * db, y.y * db, y.z * db);
            Vector3f m0 = way(a0, b0, w), m1 = way(a1, b1, w), mt = way(a1, b1, w * .7f);
            float ue = u + r * .5f, um = u + r * .5f * w, v1 = v0 + body * .5f, v2 = v1 + head * len * .5f;
            int e0 = mix(cf, edge, .55f), e1 = Blocky.shade(edge, .94f + .06f * lit);
            quad(c, p, a0, m0, m1, a1, u, v1, um, v1, um, v0, u, v0, e0, e0, e1, e1, middle, light);
            quad(c, p, m0, b0, b1, m1, um, v1, ue, v1, ue, v0, um, v0, cf, cf, ct, ct, middle, light);
            quad(c, p, a1, mt, top0, top0, u, v2, um, v2, um, v1, u, v1, e1, e1, edge, edge, middle, light);
            quad(c, p, mt, b1, top0, top0, um, v2, ue, v2, u, v1, u, v1, ct, ct, mix(ct, edge, .7f), mix(ct, edge, .7f), middle, light);
            u = ue;
        }
    }

    /** A blade from {@code a} to {@code b}: four long faces, {@code w0} wide at one end and {@code w1} at the other, {@code flat} (0 to 1) as thick as it is wide; its wide way along {@code side}. */
    static void blade(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, Vector3f side, float w0, float w1, float flat, int ca, int cb, int light) {
        Vector3f y = new Vector3f(b).sub(a);
        float len = y.length();
        if (len < .004f) {
            return;
        }
        y.div(len);
        Vector3f up = new Vector3f(side).cross(y);
        if (up.lengthSquared() < 1.0E-6f) {
            return;
        }
        up.normalize();
        Vector3f s = new Vector3f(y).cross(up).normalize(), mid = way(a, b, .5f);
        Vector3f[] lo = {v(a, s, w0, s, 0), v(a, up, w0 * flat, s, 0), v(a, s, -w0, s, 0), v(a, up, -w0 * flat, s, 0)}, hi = {v(b, s, w1, s, 0), v(b, up, w1 * flat, s, 0), v(b, s, -w1, s, 0), v(b, up, -w1 * flat, s, 0)};
        float v1 = len * .5f;
        for (int k = 0; k < 4; k++) {
            int n = (k + 1) % 4;
            float lit = k == 0 || k == 3 ? 1 : .86f;
            quad(c, p, lo[k], lo[n], hi[n], hi[k], 0, v1, w0 * .5f, v1, w0 * .5f, 0, 0, 0, Blocky.shade(ca, lit), Blocky.shade(ca, lit), Blocky.shade(cb, lit), Blocky.shade(cb, lit), mid, light);
        }
    }

    /**
     * A plate of six sides, {@code r} to its corners, its top's middle at {@code at}, lying in the plane of {@code x} and {@code z}, {@code thick}: its top's colour, its bevel's, its sides'. One corner
     * along {@code x}.
     */
    static void plate(VertexConsumer c, PoseStack.Pose p, Vector3f at, Vector3f x, Vector3f z, float r, float thick, int top, int bevel, int side, int light, int seed) {
        Vector3f up = new Vector3f(z).cross(x).normalize();
        if (up.y < 0) {
            up.negate();
        }
        Vector3f under = v(at, up, -thick, up, 0), low = v(at, up, -thick * 4 - 1, up, 0);
        Vector3f[] in = new Vector3f[6], out = new Vector3f[6], foot = new Vector3f[6];
        float b = Math.min(PX * 1.2f, r * .24f), u = Blocky.hash(seed), w = Blocky.hash(seed + 1);
        for (int k = 0; k < 6; k++) {
            float a = k * Mth.TWO_PI / 6, ca = Mth.cos(a), sa = Mth.sin(a);
            in[k] = v(at, x, ca * (r - b), z, sa * (r - b));
            out[k] = v(at, x, ca * r, z, sa * r).add(up.x * -b * .45f, up.y * -b * .45f, up.z * -b * .45f);
            foot[k] = v(under, x, ca * r * .94f, z, sa * r * .94f);
        }
        float[] cx = new float[6], cz = new float[6];
        for (int k = 0; k < 6; k++) {
            cx[k] = u + Mth.cos(k * Mth.TWO_PI / 6) * r * .5f;
            cz[k] = w + Mth.sin(k * Mth.TWO_PI / 6) * r * .5f;
        }
        quad(c, p, in[0], in[1], in[2], in[3], cx[0], cz[0], cx[1], cz[1], cx[2], cz[2], cx[3], cz[3], top, top, top, top, low, light);
        quad(c, p, in[3], in[4], in[5], in[0], cx[3], cz[3], cx[4], cz[4], cx[5], cz[5], cx[0], cz[0], top, top, top, top, low, light);
        for (int k = 0; k < 6; k++) {
            int n = (k + 1) % 6;
            quad(c, p, in[k], in[n], out[n], out[k], 0, 0, r * .5f, 0, r * .5f, b * .5f, 0, b * .5f, bevel, bevel, bevel, bevel, low, light);
            if (thick > .01f) {
                quad(c, p, out[k], out[n], foot[n], foot[k], 0, 0, r * .5f, 0, r * .5f, thick * .5f, 0, thick * .5f, side, side, Blocky.shade(side, .7f), Blocky.shade(side, .7f), under, light);
            }
        }
    }

    // ---------------------------------------------------------------- a dome of hexagons

    /** The upper half of a ball of radius 1 in hexagons (and the few pentagons that let them close): each its corners in turn; and the edges between them. */
    record Dome(List<Vector3f[]> panes, List<Vector3f> middles, List<Vector3f[]> leads) {}

    private static final Map<Integer, Dome> DOMES = new HashMap<>();

    static Dome dome(int fine) {
        return DOMES.computeIfAbsent(fine, Jewel::cut);
    }

    private static int point(Vector3f at, List<Vector3f> all, Map<Long, Integer> known) {
        at.normalize();
        long key = (long) Math.round(at.x * 4000 + 5000) * 100_000_000L + (long) Math.round(at.y * 4000 + 5000) * 10_000L + Math.round(at.z * 4000 + 5000);
        return known.computeIfAbsent(key, k -> {
            all.add(at);
            return all.size() - 1;
        });
    }

    /** Twenty triangles, each cut in {@code n} times {@code n}, blown up to the ball: around each of their corners, the middles of the triangles that meet there are the corners of a pane. */
    private static Dome cut(int n) {
        Vector3f[] ico = new Vector3f[12];
        ico[0] = new Vector3f(0, 1, 0);
        ico[11] = new Vector3f(0, -1, 0);
        float h = 1 / Mth.sqrt(5), w = 2 * h;
        for (int k = 0; k < 5; k++) {
            float a = k * Mth.TWO_PI / 5, b = a + Mth.TWO_PI / 10;
            ico[1 + k] = new Vector3f(Mth.cos(a) * w, h, Mth.sin(a) * w);
            ico[6 + k] = new Vector3f(Mth.cos(b) * w, -h, Mth.sin(b) * w);
        }
        List<int[]> faces = new ArrayList<>();
        for (int k = 0; k < 5; k++) {
            int m = (k + 1) % 5;
            faces.add(new int[]{0, 1 + k, 1 + m});
            faces.add(new int[]{1 + k, 6 + k, 1 + m});
            faces.add(new int[]{1 + m, 6 + k, 6 + m});
            faces.add(new int[]{11, 6 + m, 6 + k});
        }
        List<Vector3f> pts = new ArrayList<>();
        Map<Long, Integer> known = new HashMap<>();
        Map<Integer, List<Vector3f>> round = new HashMap<>();
        for (int[] f : faces) {
            int[][] at = new int[n + 1][];
            for (int i = 0; i <= n; i++) {
                at[i] = new int[n - i + 1];
                for (int j = 0; j <= n - i; j++) {
                    Vector3f q = new Vector3f(ico[f[0]]).mul(n - i - j).add(new Vector3f(ico[f[1]]).mul(i)).add(new Vector3f(ico[f[2]]).mul(j));
                    at[i][j] = point(q, pts, known);
                }
            }
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n - i; j++) {
                    corner(pts, round, at[i][j], at[i + 1][j], at[i][j + 1]);
                    if (j < n - i - 1) {
                        corner(pts, round, at[i + 1][j], at[i + 1][j + 1], at[i][j + 1]);
                    }
                }
            }
        }
        List<Vector3f[]> panes = new ArrayList<>(), leads = new ArrayList<>();
        List<Vector3f> middles = new ArrayList<>();
        for (Map.Entry<Integer, List<Vector3f>> e : round.entrySet()) {
            Vector3f m = pts.get(e.getKey());
            if (m.y < -.02f) {
                continue;
            }
            Vector3f[] f = Blocky.frame(m);
            List<Vector3f> c = e.getValue();
            c.sort(java.util.Comparator.comparingDouble(q -> Mth.atan2(q.dot(f[1]), q.dot(f[0]))));
            Vector3f[] pane = new Vector3f[c.size()];
            for (int i = 0; i < pane.length; i++) {
                pane[i] = grounded(c.get(i));
            }
            for (int i = 0; i < pane.length; i++) {
                Vector3f a = pane[i], b = pane[(i + 1) % pane.length];
                if (leads.stream().noneMatch(l -> l[0].distance(b) < .01f && l[1].distance(a) < .01f || l[0].distance(a) < .01f && l[1].distance(b) < .01f)) {
                    leads.add(new Vector3f[]{a, b});
                }
            }
            panes.add(pane);
            middles.add(grounded(m));
        }
        return new Dome(panes, middles, leads);
    }

    /** What is under the ground comes up to it. */
    private static Vector3f grounded(Vector3f q) {
        if (q.y >= 0) {
            return new Vector3f(q);
        }
        float l = Mth.sqrt(q.x * q.x + q.z * q.z);
        return new Vector3f(q.x / l, 0, q.z / l);
    }

    private static void corner(List<Vector3f> pts, Map<Integer, List<Vector3f>> round, int a, int b, int c) {
        Vector3f m = new Vector3f(pts.get(a)).add(pts.get(b)).add(pts.get(c)).normalize();
        for (int k : new int[]{a, b, c}) {
            round.computeIfAbsent(k, x -> new ArrayList<>()).add(m);
        }
    }
}
