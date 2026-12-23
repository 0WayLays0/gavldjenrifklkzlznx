package com.waylays.arcanes.client.render.steam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** The shapes machines are made of: turned pieces, wheels, pipes, springs, claws. Draw them once into a {@link Piece} when they do not change. */
final class Works {
    private Works() {}

    private static void put(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, float u, float v, int argb, int light, float nx, float ny, float nz) {
        WaterMesh.put(c, p, new Vector3f(x, y, z), u, v, argb, light, new Vector3f(nx, ny, nz));
    }

    static void turned(VertexConsumer c, PoseStack.Pose p, float[] prof, int segs, float sx, float sz, float tiles, int argb, int light) {
        turned(c, p, prof, segs, sx, sz, tiles, 0, 1, 0, Mth.TWO_PI, argb, light);
    }

    /**
     * A piece turned on a lathe about Y: {@code prof} is its outline (radius, height, radius, height...), flattened to
     * {@code sx}, {@code sz} of itself across; the texture goes {@code tiles} times round it and from {@code v0} to
     * {@code v1} along it. From angle {@code a0} to {@code a1} only: a curved plate. Corners sharper than half a right
     * angle stay sharp.
     */
    static void turned(VertexConsumer c, PoseStack.Pose p, float[] prof, int segs, float sx, float sz, float tiles, float v0, float v1, float a0, float a1, int argb, int light) {
        int n = prof.length / 2;
        float[] v = new float[n], nr = new float[n - 1], ny = new float[n - 1];
        for (int i = 1; i < n; i++) {
            float dr = prof[2 * i] - prof[2 * i - 2], dy = prof[2 * i + 1] - prof[2 * i - 1], l = Math.max(1.0E-5f, Mth.sqrt(dr * dr + dy * dy));
            v[i] = v[i - 1] + l;
            nr[i - 1] = dy / l;
            ny[i - 1] = -dr / l;
        }
        for (int i = 1; i < n; i++) {
            int k = i - 1;
            float[] top = smooth(nr, ny, k, k - 1), end = smooth(nr, ny, k, k + 1);
            float va = Mth.lerp(v[k] / v[n - 1], v0, v1), vb = Mth.lerp(v[i] / v[n - 1], v0, v1);
            for (int s = 0; s < segs; s++) {
                float a = Mth.lerp(s / (float) segs, a0, a1), b = Mth.lerp((s + 1) / (float) segs, a0, a1), ua = tiles * s / segs, ub = tiles * (s + 1) / segs;
                float ca = Mth.cos(a), sa = Mth.sin(a), cb = Mth.cos(b), sb = Mth.sin(b);
                ring(c, p, prof[2 * k], prof[2 * k + 1], ca, sa, sx, sz, ua, va, top, argb, light);
                ring(c, p, prof[2 * i], prof[2 * i + 1], ca, sa, sx, sz, ua, vb, end, argb, light);
                ring(c, p, prof[2 * i], prof[2 * i + 1], cb, sb, sx, sz, ub, vb, end, argb, light);
                ring(c, p, prof[2 * k], prof[2 * k + 1], cb, sb, sx, sz, ub, va, top, argb, light);
            }
        }
    }

    private static float[] smooth(float[] nr, float[] ny, int k, int to) {
        if (to < 0 || to >= nr.length || nr[k] * nr[to] + ny[k] * ny[to] < .7f) {
            return new float[]{nr[k], ny[k]};
        }
        float r = nr[k] + nr[to], y = ny[k] + ny[to], l = Mth.sqrt(r * r + y * y);
        return new float[]{r / l, y / l};
    }

    private static void ring(VertexConsumer c, PoseStack.Pose p, float r, float y, float cos, float sin, float sx, float sz, float u, float v, float[] n, int argb, int light) {
        float nx = cos * n[0] / sx, nz = sin * n[0] / sz, l = Math.max(1.0E-5f, Mth.sqrt(nx * nx + n[1] * n[1] + nz * nz));
        put(c, p, cos * r * sx, y, sin * r * sz, u, v, argb, light, nx / l, n[1] / l, nz / l);
    }

    /** A ring about Y at height {@code y}: a round bead of radius {@code w}, {@code r} from the middle. */
    static float[] bead(float r, float y, float w) {
        float[] out = new float[14];
        for (int i = 0; i < 7; i++) {
            float a = Mth.lerp(i / 6f, -1.9f, 1.9f);
            out[2 * i] = r + Mth.cos(a) * w;
            out[2 * i + 1] = y + Mth.sin(a) * w;
        }
        return out;
    }

    /** The outline of a ball (or a dome of one: from {@code from} to {@code to}, -1 top to 1 bottom). */
    static float[] ball(float r, float y, float from, float to) {
        float[] out = new float[18];
        for (int i = 0; i < 9; i++) {
            float a = Mth.lerp(i / 8f, from, to) * Mth.HALF_PI;
            out[2 * i] = Mth.cos(a) * r;
            out[2 * i + 1] = y + Mth.sin(a) * r;
        }
        return out;
    }

    static void ball(VertexConsumer c, PoseStack.Pose p, Vector3f at, float r, int segs, int argb, int light) {
        BossMesh.sphere(c, p, at, r, Math.max(4, segs / 2), segs, 0, 0, 1, argb, light);
    }

    /**
     * A toothed wheel about Z, {@code half} thick to each side: its rim from {@code inner} to {@code r}, {@code teeth}
     * teeth of {@code depth} beyond that, a hub of radius {@code hub}, {@code spokes} between them (0: it is full).
     * Its faces show the whole of a dial's texture.
     */
    static void wheel(VertexConsumer c, PoseStack.Pose p, float r, float depth, int teeth, float half, float inner, float hub, int spokes, int argb, int light) {
        int n = teeth * 4;
        float[] ox = new float[n], oy = new float[n];
        for (int i = 0; i < teeth; i++) {
            float step = Mth.TWO_PI / teeth, a = i * step;
            // The foot of a tooth, its top (narrower), its other foot
            float[] at = {a - step * .30f, a - step * .17f, a + step * .17f, a + step * .30f};
            for (int k = 0; k < 4; k++) {
                float rr = k == 0 || k == 3 ? r : r + depth;
                ox[4 * i + k] = Mth.cos(at[k]) * rr;
                oy[4 * i + k] = Mth.sin(at[k]) * rr;
            }
        }
        float all = r + depth, in = spokes == 0 ? hub : inner;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            float la = Mth.sqrt(ox[i] * ox[i] + oy[i] * oy[i]), lb = Mth.sqrt(ox[j] * ox[j] + oy[j] * oy[j]);
            float ix = ox[i] / la * in, iy = oy[i] / la * in, jx = ox[j] / lb * in, jy = oy[j] / lb * in;
            for (int s = -1; s <= 1; s += 2) {
                float z = s * half;
                face(c, p, ox[i], oy[i], z, all, argb, light, s);
                face(c, p, ox[j], oy[j], z, all, argb, light, s);
                face(c, p, jx, jy, z, all, argb, light, s);
                face(c, p, ix, iy, z, all, argb, light, s);
            }
            edge(c, p, ox[i], oy[i], ox[j], oy[j], half, argb, light, 1);
            if (spokes > 0) {
                edge(c, p, ix, iy, jx, jy, half, argb, light, -1);
            }
        }
        if (spokes == 0) {
            return;
        }
        for (int k = 0; k < spokes; k++) {
            float a = (k + .5f) * Mth.TWO_PI / spokes, cos = Mth.cos(a), sin = Mth.sin(a), w0 = hub * .45f, w1 = Math.max(hub * .28f, r * .06f), z = half * .7f;
            float[][] q = {{cos * hub * .6f - sin * w0, sin * hub * .6f + cos * w0}, {cos * inner * 1.02f - sin * w1, sin * inner * 1.02f + cos * w1},
                    {cos * inner * 1.02f + sin * w1, sin * inner * 1.02f - cos * w1}, {cos * hub * .6f + sin * w0, sin * hub * .6f - cos * w0}};
            for (int s = -1; s <= 1; s += 2) {
                for (float[] at : q) {
                    face(c, p, at[0], at[1], s * z, all, argb, light, s);
                }
            }
            edge(c, p, q[0][0], q[0][1], q[1][0], q[1][1], z, argb, light, 1);
            edge(c, p, q[2][0], q[2][1], q[3][0], q[3][1], z, argb, light, 1);
        }
        int hs = 14;
        for (int i = 0; i < hs; i++) {
            float a = i * Mth.TWO_PI / hs, b = (i + 1) * Mth.TWO_PI / hs, z = half * 1.35f;
            float ax = Mth.cos(a) * hub, ay = Mth.sin(a) * hub, bx = Mth.cos(b) * hub, by = Mth.sin(b) * hub;
            for (int s = -1; s <= 1; s += 2) {
                face(c, p, ax, ay, s * z, all, argb, light, s);
                face(c, p, bx, by, s * z, all, argb, light, s);
                face(c, p, 0, 0, s * z, all, argb, light, s);
                face(c, p, 0, 0, s * z, all, argb, light, s);
            }
            edge(c, p, ax, ay, bx, by, z, argb, light, 1);
        }
    }

    private static void face(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, float all, int argb, int light, int s) {
        put(c, p, x, y, z, .5f + x / all * .49f, .5f + y / all * .49f, argb, light, 0, 0, s);
    }

    private static void edge(VertexConsumer c, PoseStack.Pose p, float ax, float ay, float bx, float by, float half, int argb, int light, int out) {
        float dx = bx - ax, dy = by - ay, l = Math.max(1.0E-5f, Mth.sqrt(dx * dx + dy * dy)), nx = dy / l * out, ny = -dx / l * out;
        // On the plain metal between two of the dial's rings
        put(c, p, ax, ay, -half, .5f, .02f, argb, light, nx, ny, 0);
        put(c, p, bx, by, -half, .53f, .02f, argb, light, nx, ny, 0);
        put(c, p, bx, by, half, .53f, .05f, argb, light, nx, ny, 0);
        put(c, p, ax, ay, half, .5f, .05f, argb, light, nx, ny, 0);
    }

    /** A pipe through {@code pts}, {@code r} thick at each of them (flattened to {@code flat} of that across {@code side}, if given). */
    static void pipe(VertexConsumer c, PoseStack.Pose p, Vector3f[] pts, float[] r, int sides, float flat, Vector3f side, int argb, int light) {
        Vector3f across = null;
        Vector3f[] prev = null, prevN = null;
        float v = 0;
        for (int i = 0; i < pts.length; i++) {
            Vector3f d = new Vector3f(pts[Math.min(i + 1, pts.length - 1)]).sub(pts[Math.max(i - 1, 0)]).normalize();
            if (across == null) {
                across = side == null ? BossMesh.across(d) : new Vector3f(side);
            }
            across.sub(new Vector3f(d).mul(d.dot(across))).normalize();
            Vector3f other = new Vector3f(d).cross(across);
            Vector3f[] now = new Vector3f[sides + 1], n = new Vector3f[sides + 1];
            for (int k = 0; k <= sides; k++) {
                float a = k * Mth.TWO_PI / sides, cos = Mth.cos(a), sin = Mth.sin(a);
                now[k] = new Vector3f(pts[i]).add(new Vector3f(across).mul(cos * r[i] * flat)).add(new Vector3f(other).mul(sin * r[i]));
                n[k] = new Vector3f(across).mul(cos / flat).add(new Vector3f(other).mul(sin)).normalize();
            }
            if (prev != null) {
                float v1 = v + pts[i].distance(pts[i - 1]) / Math.max(.05f, r[0] * 6);
                for (int k = 0; k < sides; k++) {
                    float ua = k / (float) sides, ub = (k + 1) / (float) sides;
                    WaterMesh.put(c, p, prev[k], ua, v, argb, light, prevN[k]);
                    WaterMesh.put(c, p, now[k], ua, v1, argb, light, n[k]);
                    WaterMesh.put(c, p, now[k + 1], ub, v1, argb, light, n[k + 1]);
                    WaterMesh.put(c, p, prev[k + 1], ub, v, argb, light, prevN[k + 1]);
                }
                v = v1;
            }
            prev = now;
            prevN = n;
        }
    }

    static void rod(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, float ra, float rb, int sides, int argb, int light) {
        if (a.distanceSquared(b) > 1.0E-8f) {
            pipe(c, p, new Vector3f[]{a, b}, new float[]{ra, rb}, sides, 1, null, argb, light);
        }
    }

    /** A spring down Y from {@code y0} to {@code y1}: {@code turns} turns of a wire {@code wire} thick, {@code r} from the middle. */
    static void spring(VertexConsumer c, PoseStack.Pose p, float y0, float y1, float r, float wire, float turns, int argb, int light) {
        int n = Math.round(turns * 14);
        Vector3f[] pts = new Vector3f[n + 1];
        float[] w = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            float t = i / (float) n, a = t * turns * Mth.TWO_PI;
            pts[i] = new Vector3f(Mth.cos(a) * r, Mth.lerp(t, y0, y1), Mth.sin(a) * r);
            w[i] = wire;
        }
        pipe(c, p, pts, w, 6, 1, null, argb, light);
    }

    /** A blade in the plane of Y and Z: from {@code y0} its back along {@code back}, its edge along {@code edge} (z at even steps down to {@code y1}), {@code thick} at its ridge. */
    static void blade(VertexConsumer c, PoseStack.Pose p, float y0, float y1, float[] back, float[] ridge, float[] edge, float thick, int argb, int light) {
        int n = back.length - 1;
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < n; i++) {
                float ya = Mth.lerp(i / (float) n, y0, y1), yb = Mth.lerp((i + 1) / (float) n, y0, y1), ta = thick * (1 - .75f * i / n), tb = thick * (1 - .75f * (i + 1) / n);
                strip(c, p, s, ya, yb, back[i], back[i + 1], ta * .55f, tb * .55f, ridge[i], ridge[i + 1], ta, tb, argb, light);
                strip(c, p, s, ya, yb, ridge[i], ridge[i + 1], ta, tb, edge[i], edge[i + 1], 0, 0, argb, light);
            }
        }
        for (int i = 0; i < n; i++) {
            float ya = Mth.lerp(i / (float) n, y0, y1), yb = Mth.lerp((i + 1) / (float) n, y0, y1), ta = thick * .55f * (1 - .75f * i / n), tb = thick * .55f * (1 - .75f * (i + 1) / n);
            put(c, p, -ta, ya, back[i], 0, ya * .1f, argb, light, 0, 0, 1);
            put(c, p, ta, ya, back[i], .1f, ya * .1f, argb, light, 0, 0, 1);
            put(c, p, tb, yb, back[i + 1], .1f, yb * .1f, argb, light, 0, 0, 1);
            put(c, p, -tb, yb, back[i + 1], 0, yb * .1f, argb, light, 0, 0, 1);
        }
    }

    private static void strip(VertexConsumer c, PoseStack.Pose p, int s, float ya, float yb, float za, float zb, float xa, float xb, float wa, float wb, float ta, float tb,
                              int argb, int light) {
        Vector3f a = new Vector3f(s * xa, ya, za), b = new Vector3f(s * xb, yb, zb), d = new Vector3f(s * tb, yb, wb), e = new Vector3f(s * ta, ya, wa);
        Vector3f n = new Vector3f(b).sub(e).cross(new Vector3f(d).sub(a));
        if (n.lengthSquared() < 1.0E-10f) {
            return;
        }
        n.normalize();
        // Drawn along the blade, as it was ground
        WaterMesh.put(c, p, a, ya * .06f, za * .25f, argb, light, n);
        WaterMesh.put(c, p, b, yb * .06f, zb * .25f, argb, light, n);
        WaterMesh.put(c, p, d, yb * .06f, wb * .25f, argb, light, n);
        WaterMesh.put(c, p, e, ya * .06f, wa * .25f, argb, light, n);
    }

    // ---------------------------------------------------------------- armour (in pixels: a sixteenth of a block), cut in facets

    private static void flat(VertexConsumer c, PoseStack.Pose p, float[] a, float[] b, float[] d, float[] e, float[] uv, float ox, float oy, float oz, int argb, int light) {
        float ux = d[0] - a[0], uy = d[1] - a[1], uz = d[2] - a[2], vx = e[0] - b[0], vy = e[1] - b[1], vz = e[2] - b[2];
        float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx, l = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1.0E-5f) {
            return;
        }
        l = nx * ox + ny * oy + nz * oz < 0 ? -l : l;
        float[][] at = {a, b, d, e};
        for (int i = 0; i < 4; i++) {
            put(c, p, at[i][0] / 16, at[i][1] / 16, at[i][2] / 16, uv[2 * i], uv[2 * i + 1], argb, light, nx / l, ny / l, nz / l);
        }
    }

    /**
     * A sleeve of flat facets: its section {@code sec} (x, z, ...: 1 at its sides) as wide and deep as each of {@code rows} says
     * (height, half its width, half its depth, how far back its middle is); closed round and at both ends if {@code whole},
     * else a plate {@code thick} at its edges.
     */
    static void facet(VertexConsumer c, PoseStack.Pose p, float[] sec, boolean whole, float thick, float[] rows, int argb, int light) {
        int n = sec.length / 2, m = rows.length / 4, sides = whole ? n : n - 1;
        float[][][] at = new float[m][n][], in = new float[m][n][];
        for (int i = 0; i < m; i++) {
            float hx = rows[4 * i + 1], hz = rows[4 * i + 2], cz = rows[4 * i + 3];
            for (int s = 0; s < n; s++) {
                float x = sec[2 * s] * hx, z = sec[2 * s + 1] * hz, l = Math.max(.01f, Mth.sqrt(x * x + z * z)), k = Math.max(0, 1 - thick / l);
                at[i][s] = new float[]{x, rows[4 * i], cz + z};
                in[i][s] = new float[]{x * k, rows[4 * i], cz + z * k};
            }
        }
        for (int i = 0; i < m - 1; i++) {
            float va = i / (m - 1f), vb = (i + 1) / (m - 1f);
            for (int s = 0; s < sides; s++) {
                int t = (s + 1) % n;
                float ua = s / (float) sides, ub = (s + 1) / (float) sides, ox = at[i][s][0] + at[i][t][0], oz = at[i][s][2] + at[i][t][2] - 2 * rows[4 * i + 3];
                flat(c, p, at[i][s], at[i + 1][s], at[i + 1][t], at[i][t], new float[]{ua, va, ua, vb, ub, vb, ub, va}, ox, 0, oz, argb, light);
            }
            if (!whole) {
                float ex = at[i][0][0] - at[i][1][0], ez = at[i][0][2] - at[i][1][2], fx = at[i][n - 1][0] - at[i][n - 2][0], fz = at[i][n - 1][2] - at[i][n - 2][2];
                flat(c, p, at[i][0], at[i + 1][0], in[i + 1][0], in[i][0], EDGE, ex, 0, ez, argb, light);
                flat(c, p, at[i][n - 1], at[i + 1][n - 1], in[i + 1][n - 1], in[i][n - 1], EDGE, fx, 0, fz, argb, light);
            }
        }
        for (int e = 0; e < 2; e++) {
            int i = e * (m - 1);
            float[] mid = {0, rows[4 * i], rows[4 * i + 3]};
            for (int s = 0; s < sides; s++) {
                int t = (s + 1) % n;
                flat(c, p, at[i][s], at[i][t], whole ? mid : in[i][t], whole ? mid : in[i][s], EDGE, 0, e == 0 ? -1 : 1, 0, argb, light);
            }
        }
    }

    private static final float[] EDGE = {.5f, .5f, .56f, .5f, .56f, .54f, .5f, .54f};

    /**
     * A plate cut to any outline in space ({@code pts}: x, y, z, ...), its middle raised by {@code peak} so that light breaks on
     * it, {@code thick}, chamfered by {@code bevel}; it faces the way ({@code ox}, {@code oy}, {@code oz}) does.
     */
    static void shard(VertexConsumer c, PoseStack.Pose p, float thick, float bevel, float peak, float ox, float oy, float oz, float[] pts, int argb, int light) {
        int n = pts.length / 3;
        float[] mid = new float[3], out = new float[3];
        for (int i = 0; i < pts.length; i++) {
            mid[i % 3] += pts[i] / n;
        }
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            float ax = pts[3 * i] - mid[0], ay = pts[3 * i + 1] - mid[1], az = pts[3 * i + 2] - mid[2], bx = pts[3 * j] - mid[0], by = pts[3 * j + 1] - mid[1], bz = pts[3 * j + 2] - mid[2];
            out[0] += ay * bz - az * by;
            out[1] += az * bx - ax * bz;
            out[2] += ax * by - ay * bx;
        }
        float l = Math.max(1.0E-5f, Mth.sqrt(out[0] * out[0] + out[1] * out[1] + out[2] * out[2])) * (out[0] * ox + out[1] * oy + out[2] * oz < 0 ? -1 : 1);
        float nx = out[0] / l, ny = out[1] / l, nz = out[2] / l;
        float[] top = {mid[0] + nx * (thick + peak), mid[1] + ny * (thick + peak), mid[2] + nz * (thick + peak)};
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            float[] a = {pts[3 * i], pts[3 * i + 1], pts[3 * i + 2]}, b = {pts[3 * j], pts[3 * j + 1], pts[3 * j + 2]};
            float[] ha = {a[0] + nx * thick * .4f, a[1] + ny * thick * .4f, a[2] + nz * thick * .4f}, hb = {b[0] + nx * thick * .4f, b[1] + ny * thick * .4f, b[2] + nz * thick * .4f};
            float[] ta = inner(a, mid, bevel, nx * thick, ny * thick, nz * thick), tb = inner(b, mid, bevel, nx * thick, ny * thick, nz * thick);
            float ua = .5f + .42f * Mth.cos(i * Mth.TWO_PI / n), va = .5f + .42f * Mth.sin(i * Mth.TWO_PI / n), ub = .5f + .42f * Mth.cos((i + 1) * Mth.TWO_PI / n), vb = .5f + .42f * Mth.sin((i + 1) * Mth.TWO_PI / n);
            float ex = (a[0] + b[0]) / 2 - mid[0], ey = (a[1] + b[1]) / 2 - mid[1], ez = (a[2] + b[2]) / 2 - mid[2];
            flat(c, p, top, ta, tb, top, new float[]{.5f, .5f, ua, va, ub, vb, .5f, .5f}, nx, ny, nz, argb, light);
            flat(c, p, ta, ha, hb, tb, new float[]{ua, va, .02f, .3f, .02f, .7f, ub, vb}, nx + ex, ny + ey, nz + ez, argb, light);
            flat(c, p, ha, a, b, hb, EDGE, ex, ey, ez, argb, light);
        }
    }

    private static float[] inner(float[] a, float[] mid, float by, float x, float y, float z) {
        float dx = mid[0] - a[0], dy = mid[1] - a[1], dz = mid[2] - a[2], k = Math.min(.85f, by / Math.max(.01f, Mth.sqrt(dx * dx + dy * dy + dz * dz)));
        return new float[]{a[0] + dx * k + x, a[1] + dy * k + y, a[2] + dz * k + z};
    }
}
