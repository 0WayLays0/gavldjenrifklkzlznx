package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.BoneRender;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.boss.Baked;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.umbra.FlaskLook.Stuff;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The two potions, modelled here; both stand on the origin, a little under a block high.
 * <ul>
 * <li>The Rootbound Flask: a blown bottle of green glass, fluted and twisted, its shoulder flared, its neck drawn out
 * crooked, a glowing brew in it with seeds of light; old furrowed roots grown up round it, moss on them, a few leaves and
 * small mushrooms that glow; smoke curling from its lip.</li>
 * <li>The Chained Phylactery: a long hexagonal crystal cut like a coffin, its edges bevelled, held by silver claws in a
 * footed stand; a heart of lightning shut in it, leaping at its walls; a chain wound about it link by link and padlocked; on its
 * stopper a medallion, a black sun and its rays.</li>
 * </ul>
 * All that keeps its shape is worked out once and kept ({@link Baked}), in two versions: whole, and lighter ({@code plain})
 * for a slot or from afar. Original models, on the idea of the pictures the user sent.
 */
public final class FlaskModels {
    private static final ResourceLocation BARK = VoidBodies.tex("bark"), LEAF = VoidBodies.tex("leaf"), MOSS = VoidBodies.tex("moss");
    private static final int FULL = VoidBodies.FULL, WHITE = 0xFFFFFFFF;
    /** The night in the crystal: few stars, much cloud. */
    private static final int DEPTHS = VoidBody.look(.45f, .15f, 1, 1);
    private static final Vector3f UP = new Vector3f(0, 1, 0);
    /** The metals (their alpha: how worn bright they are): silver, old iron, brass, gold. */
    private static final int SILVER = 0xD8D4D6E4, OLD_IRON = 0x50787C8A, BRASS = 0xB0C89A50, GOLD = 0xFFF2CC74;

    /** The bottle's outline: height, half width, from its foot to its lip and a little way back inside. */
    private static final float[][] BOTTLE = {{.070f, .001f}, {.066f, .10f}, {.075f, .150f}, {.105f, .188f}, {.16f, .218f}, {.24f, .238f}, {.32f, .240f}, {.39f, .230f}, {.44f, .212f},
            {.485f, .186f}, {.525f, .156f}, {.565f, .128f}, {.61f, .103f}, {.67f, .082f}, {.75f, .068f}, {.82f, .062f}, {.87f, .063f}, {.895f, .072f}, {.912f, .084f}, {.926f, .087f},
            {.938f, .080f}, {.940f, .066f}, {.925f, .056f}, {.88f, .050f}};
    /** The crystal's: a point, a long taper, a wide shoulder, a neck. */
    private static final float[][] COFFIN = {{.075f, .016f}, {.12f, .052f}, {.57f, .186f}, {.625f, .190f}, {.745f, .078f}, {.79f, .066f}};

    /** The parts of each potion that never change, whole and plain, by stuff: worked out the first time they are drawn. */
    private static final class Parts {
        final Baked bark = new Baked(), moss = new Baked(), leaves = new Baked(), caps = new Baked(), glow = new Baked(), brew = new Baked(), glass = new Baked(),
                metal = new Baked(), dark = new Baked(), plasma = new Baked();
    }

    private static final Parts[] ROOTED = new Parts[2], CHAINED = new Parts[2];

    private FlaskModels() {}

    private static Vector3f v(double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z);
    }

    private static float hash(int seed) {
        return BossMesh.hash(seed);
    }

    /** Asks for every stuff in the order they must be drawn in: what is inside, then the glass over it, then the smoke. */
    private static void inOrder(MultiBufferSource buffer) {
        for (Stuff s : Stuff.values()) {
            buffer.getBuffer(FlaskLook.of(s));
        }
    }

    /** Glass and metal in the dark still show a little: never less lit than this. */
    private static int atLeast(int light, int least) {
        return LightTexture.pack(Math.max(least, LightTexture.block(light)), LightTexture.sky(light));
    }

    // ---------------------------------------------------------------- shapes

    /** The half width of an outline at height {@code y} (going up). */
    private static float wide(float[][] outline, float y) {
        for (int i = 1; i + 1 < outline.length; i++) {
            if (outline[i + 1][0] >= outline[i][0] && y <= outline[i + 1][0]) {
                return Mth.lerp(Mth.clamp((y - outline[i][0]) / (outline[i + 1][0] - outline[i][0]), 0, 1), outline[i][1], outline[i + 1][1]);
            }
        }
        return outline[outline.length - 1][1];
    }

    /** A smooth curve through {@code p}, at {@code t} (0 to 1). */
    private static Vector3f through(Vector3f[] p, float t) {
        float f = t * (p.length - 1);
        int i = Math.min(p.length - 2, (int) f);
        f -= i;
        Vector3f a = p[Math.max(0, i - 1)], b = p[i], c = p[i + 1], d = p[Math.min(p.length - 1, i + 2)];
        float f2 = f * f, f3 = f2 * f;
        return new Vector3f(a).mul(-.5f * f3 + f2 - .5f * f).add(new Vector3f(b).mul(1.5f * f3 - 2.5f * f2 + 1)).add(new Vector3f(c).mul(-1.5f * f3 + 2 * f2 + .5f * f))
                .add(new Vector3f(d).mul(.5f * f3 - .5f * f2));
    }

    /**
     * A skin over a grid of points, {@code pts[i][j]}, closed round j (its last column is its first): smooth, its texture
     * {@code around} times round it and {@code along} per block up it; {@code argb} gives each row its colour.
     */
    private static void skin(VertexConsumer c, PoseStack.Pose p, Vector3f[][] pts, float around, float along, int[] argb, int light) {
        int ni = pts.length, nj = pts[0].length - 1;
        Vector3f[][] n = new Vector3f[ni][nj + 1];
        float[] v = new float[ni];
        for (int i = 0; i < ni; i++) {
            if (i > 0) {
                v[i] = v[i - 1] + pts[i][0].distance(pts[i - 1][0]) * along;
            }
            for (int j = 0; j <= nj; j++) {
                Vector3f up = new Vector3f(pts[Math.min(ni - 1, i + 1)][j]).sub(pts[Math.max(0, i - 1)][j]);
                Vector3f round = new Vector3f(pts[i][(j + 1) % nj]).sub(pts[i][(j + nj - 1) % nj]);
                Vector3f m = up.cross(round);
                n[i][j] = m.lengthSquared() < 1.0E-16f ? new Vector3f(0, i * 2 < ni ? -1 : 1, 0) : m.normalize();
            }
        }
        for (int i = 0; i + 1 < ni; i++) {
            for (int j = 0; j < nj; j++) {
                float u0 = (float) j / nj * around, u1 = (float) (j + 1) / nj * around;
                put(c, p, pts[i][j], u0, v[i], argb[i], light, n[i][j]);
                put(c, p, pts[i + 1][j], u0, v[i + 1], argb[i + 1], light, n[i + 1][j]);
                put(c, p, pts[i + 1][j + 1], u1, v[i + 1], argb[i + 1], light, n[i + 1][j + 1]);
                put(c, p, pts[i][j + 1], u1, v[i], argb[i], light, n[i][j + 1]);
            }
        }
    }

    private static void put(VertexConsumer c, PoseStack.Pose p, Vector3f at, float u, float v, int argb, int light, Vector3f n) {
        RenderHelper.vertex(c, p, at.x, at.y, at.z, u, v, argb, light, n.x, n.y, n.z);
    }

    private static int[] all(int n, int argb) {
        int[] out = new int[n];
        java.util.Arrays.fill(out, argb);
        return out;
    }

    /** A tube along a smooth curve through {@code way}, {@code thick} at each of its points, its section furrowed by {@code rough}. */
    private static void limb(VertexConsumer c, PoseStack.Pose p, Vector3f[] way, float[] thick, int segs, int sides, float rough, int seed, float around, float along, int argb,
                             int light) {
        Vector3f[] at = new Vector3f[segs + 1];
        for (int i = 0; i <= segs; i++) {
            at[i] = through(way, (float) i / segs);
        }
        Vector3f[][] pts = new Vector3f[segs + 1][sides + 1];
        Vector3f s1 = null;
        for (int i = 0; i <= segs; i++) {
            Vector3f d = new Vector3f(at[Math.min(segs, i + 1)]).sub(at[Math.max(0, i - 1)]).normalize();
            s1 = s1 == null ? BossMesh.across(d) : new Vector3f(s1).sub(new Vector3f(d).mul(s1.dot(d))).normalize();
            Vector3f s2 = new Vector3f(d).cross(s1);
            float t = (float) i / segs, f = t * (thick.length - 1);
            int k = Math.min(thick.length - 2, (int) f);
            float r = Mth.lerp(f - k, thick[k], thick[k + 1]);
            // Knots, where it swells
            r *= 1 + rough * (.9f * Math.max(0, Mth.sin(t * 17 + seed * 1.3f)) * Math.max(0, Mth.sin(t * 7.3f + seed)) + .25f * Mth.sin(t * 29 + seed * 2));
            for (int j = 0; j <= sides; j++) {
                float a = (j % sides) * Mth.TWO_PI / sides;
                float furrow = 1 + rough * (.42f * Mth.cos(a * 3 + t * 5 + seed) + .3f * Mth.cos(a * 5 - t * 7 + seed * 2));
                pts[i][j] = new Vector3f(at[i]).add(new Vector3f(s1).mul(Mth.cos(a) * r * furrow)).add(new Vector3f(s2).mul(Mth.sin(a) * r * furrow));
            }
        }
        skin(c, p, pts, around, along, all(segs + 1, argb), light);
    }

    private static void ball(VertexConsumer c, PoseStack.Pose p, Vector3f at, float rx, float ry, int segs, int rings, int argb, int light) {
        BoneRender.blob(c, p, at, v(rx, 0, 0), v(0, ry, 0), v(0, 0, rx), segs, rings, light, argb);
    }

    /** A closed ring round {@code centre} in the plane of u and w, {@code ru} by {@code rw}. */
    private static void loop(VertexConsumer c, PoseStack.Pose p, Vector3f centre, Vector3f u, Vector3f w, float ru, float rw, float thick, int n, int sides, int argb, int light) {
        Vector3f[] pts = new Vector3f[n + 1];
        float[] radii = new float[n + 1];
        for (int k = 0; k <= n; k++) {
            float a = (k % n) * Mth.TWO_PI / n;
            pts[k] = new Vector3f(centre).add(new Vector3f(u).mul(Mth.cos(a) * ru)).add(new Vector3f(w).mul(Mth.sin(a) * rw));
            radii[k] = thick;
        }
        BoneRender.sweep(c, p, pts, radii, sides, light, argb);
    }

    /** An outline (x, y; round, anticlockwise) cut out of metal, {@code deep} thick, its edges bevelled, its middle at {@code at}, facing +Z. */
    private static void cut(VertexConsumer c, PoseStack.Pose p, Vector3f at, float[][] shape, float size, float deep, int argb, int light) {
        int n = shape.length;
        float in = .86f, z = deep / 2, edge = deep * .32f;
        for (int i = 0; i < n; i++) {
            float[] a = shape[i], b = shape[(i + 1) % n];
            Vector3f ao = v(a[0] * size, a[1] * size, 0).add(at), bo = v(b[0] * size, b[1] * size, 0).add(at), ai = v(a[0] * size * in, a[1] * size * in, 0).add(at),
                    bi = v(b[0] * size * in, b[1] * size * in, 0).add(at);
            Vector3f out = v(b[1] - a[1], a[0] - b[0], 0).normalize();
            for (int s = -1; s <= 1; s += 2) {
                Vector3f face = v(0, 0, s), slope = new Vector3f(out).add(0, 0, s).normalize();
                Vector3f mid = new Vector3f(at).add(0, 0, s * z), a0 = new Vector3f(ai).add(0, 0, s * z), b0 = new Vector3f(bi).add(0, 0, s * z), a1 = new Vector3f(ao).add(0, 0, s * (z - edge)),
                        b1 = new Vector3f(bo).add(0, 0, s * (z - edge));
                BossMesh.quad(c, p, mid, a0, b0, b0, .5f, .5f, a[0], a[1], b[0], b[1], b[0], b[1], argb, argb, light, face);
                BossMesh.quad(c, p, a0, a1, b1, b0, a[0], a[1], a[0] * 1.1f, a[1], b[0] * 1.1f, b[1], b[0], b[1], argb, argb, light, slope);
            }
            BossMesh.quad(c, p, new Vector3f(ao).add(0, 0, z - edge), new Vector3f(ao).add(0, 0, edge - z), new Vector3f(bo).add(0, 0, edge - z), new Vector3f(bo).add(0, 0, z - edge),
                    a[0], a[1], a[0] + .2f, a[1], b[0] + .2f, b[1], b[0], b[1], argb, argb, light, out);
        }
    }

    // ---------------------------------------------------------------- the Rootbound Flask

    /** How far the bottle leans at height {@code y}: its neck was drawn out crooked. */
    private static Vector3f lean(float y) {
        float t = Math.max(0, y - .44f);
        return v(t * t * .36f - .02f * Mth.sin(t * 9), y, -t * t * .14f);
    }

    /** A point of the bottle: {@code r} its half width there, fluted, the flutes twisting up it and flaring at its shoulder. */
    private static Vector3f glassAt(float a, float y, float r, float k) {
        float body = Mth.clamp((y - .08f) / .1f, 0, 1) * Mth.clamp((.9f - y) / .25f, 0, 1);
        float turn = a * 7 + y * 7.5f, ridge = Mth.cos(turn);
        float flare = (float) Math.exp(-Math.pow((y - .462f) / .042f, 2)) * (float) Math.pow(Math.max(0, ridge), 2.5);
        float rr = r * (1 + body * (.040f * ridge + .012f * Mth.cos(turn * 2))) + .034f * flare;
        return lean(y + .020f * flare).add(Mth.cos(a) * rr * k, 0, Mth.sin(a) * rr * k);
    }

    private static Vector3f onGlass(float a, float y, float out) {
        return glassAt(a, y, wide(BOTTLE, y) + out, 1);
    }

    /** The outline sampled smoothly: {@code rows} points from {@code from} to {@code to} (0 to 1 along it). */
    private static Vector3f[] outline(float from, float to, int rows) {
        Vector3f[] o = new Vector3f[BOTTLE.length], out = new Vector3f[rows + 1];
        for (int i = 0; i < o.length; i++) {
            o[i] = v(BOTTLE[i][1], BOTTLE[i][0], 0);
        }
        for (int i = 0; i <= rows; i++) {
            out[i] = through(o, Mth.lerp((float) i / rows, from, to));
        }
        return out;
    }

    private static Parts rooted(boolean plain) {
        int k = plain ? 1 : 0;
        if (ROOTED[k] == null) {
            ROOTED[k] = growRoots(plain);
        }
        return ROOTED[k];
    }

    private static Parts growRoots(boolean plain) {
        Parts out = new Parts();
        PoseStack.Pose p = Baked.space();
        int sides = plain ? 5 : 9, fine = plain ? 1 : 2;
        // ---- the glass: the bottle, its wall seen again a little way in, a bead round its neck
        int rows = plain ? 20 : 50, segs = plain ? 21 : 56;
        Vector3f[] o = outline(0, 1, rows);
        Vector3f[][] pts = new Vector3f[rows + 1][segs + 1];
        int[] col = new int[rows + 1];
        for (int i = 0; i <= rows; i++) {
            for (int j = 0; j <= segs; j++) {
                pts[i][j] = glassAt((j % segs) * Mth.TWO_PI / segs, o[i].y, Math.max(.0005f, o[i].x), 1);
            }
            // Thicker at its foot and its lip, deeper in colour lower down
            float thick = .60f + .3f * (float) Math.exp(-o[i].y * 7) + .22f * Mth.clamp((o[i].y - .86f) / .05f, 0, 1);
            col[i] = BossMesh.argb(BossMesh.mix(0x4FB02E, 0xA6E84A, Mth.clamp(o[i].y * 1.2f, 0, 1)), Math.min(.98f, thick));
        }
        skin(out.glass, p, pts, 2, 1.6f, col, FULL);
        if (!plain) {
            Vector3f[][] in = new Vector3f[19][29];
            for (int i = 0; i < 19; i++) {
                float y = Mth.lerp(i / 18f, .1f, .9f);
                for (int j = 0; j <= 28; j++) {
                    in[i][j] = glassAt((j % 28) * Mth.TWO_PI / 28, y, wide(BOTTLE, y), .93f);
                }
            }
            skin(out.glass, p, in, 2, 1.6f, all(19, BossMesh.argb(0x8FD84A, .20f)), FULL);
        }
        for (float y : new float[]{.635f, .66f}) {
            Vector3f[] ring = new Vector3f[25];
            float[] r = new float[25];
            for (int j = 0; j <= 24; j++) {
                ring[j] = onGlass((j % 24) * Mth.TWO_PI / 24, y, .002f);
                r[j] = .0085f;
            }
            BoneRender.sweep(out.glass, p, ring, r, plain ? 4 : 8, FULL, BossMesh.argb(0xB4F060, .85f));
        }
        // ---- the brew: up to its level, its top a shade lower in the middle than at the glass
        float level = .435f;
        int br = plain ? 8 : 18, bs = plain ? 18 : 42;
        Vector3f[][] liquid = new Vector3f[br + 1][bs + 1];
        int[] shade = new int[br + 1];
        for (int i = 0; i <= br; i++) {
            float y = Mth.lerp((float) i / br, .088f, level), t = (float) i / br;
            for (int j = 0; j <= bs; j++) {
                liquid[i][j] = glassAt((j % bs) * Mth.TWO_PI / bs, y, wide(BOTTLE, y), .885f);
                if (i == br) {
                    liquid[i][j].y = level + .006f;
                }
            }
            shade[i] = 0xFF000000 | (int) (255 * t) << 16;
        }
        skin(out.brew, p, liquid, 1, 1, shade, FULL);
        float[] rings = {1, .97f, .9f, .6f, .02f}, dip = {.006f, .0015f, 0, 0, 0};
        Vector3f[][] top = new Vector3f[rings.length][bs + 1];
        for (int i = 0; i < rings.length; i++) {
            for (int j = 0; j <= bs; j++) {
                top[i][j] = glassAt((j % bs) * Mth.TWO_PI / bs, level, wide(BOTTLE, level), .885f * rings[i]);
                top[i][j].y = level + dip[i];
            }
        }
        for (int i = 0; i + 1 < rings.length; i++) {
            for (int j = 0; j < bs; j++) {
                Vector3f[] at = {top[i][j], top[i + 1][j], top[i + 1][j + 1], top[i][j + 1]};
                for (Vector3f t : at) {
                    put(out.brew, p, t, t.x * .75f, t.z * .75f, 0xFFE0FF00, FULL, UP);
                }
            }
        }
        // ---- the roots: a knot under it, some gripping it, some over the ground, each forking
        int mr = plain ? 5 : 9, ms = plain ? 12 : 30;
        Vector3f[][] knot = new Vector3f[mr + 1][ms + 1];
        for (int i = 0; i <= mr; i++) {
            float th = (float) i / mr * Mth.HALF_PI, flat = Mth.cos(th), high = Mth.sin(th);
            for (int j = 0; j <= ms; j++) {
                float a = (j % ms) * Mth.TWO_PI / ms, lump = 1 + .10f * Mth.sin(a * 5 + 1) + .05f * Mth.sin(a * 11 + i) + .04f * Mth.cos(a * 3 - i * .7f);
                knot[i][j] = v(Mth.cos(a) * Math.max(.002f, .205f * flat) * lump, .108f * high * (.94f + .06f * lump), Mth.sin(a) * Math.max(.002f, .205f * flat) * lump);
            }
        }
        skin(out.bark, p, knot, 9, 9, all(mr + 1, 0xFFB4AEA2), FULL);
        List<Vector3f[]> climbing = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            float h = hash(i * 7 + 3), a0 = i * Mth.TWO_PI / 9 + h * .4f, turn = (i % 2 == 0 ? 1 : -1) * (.55f + .75f * h), high = .27f + .23f * hash(i * 11 + 1);
            Vector3f[] way = new Vector3f[9];
            way[0] = v(Mth.cos(a0 - turn * .42f) * .425f, .008, Mth.sin(a0 - turn * .42f) * .425f);
            way[1] = v(Mth.cos(a0 - turn * .24f) * .345f, .030, Mth.sin(a0 - turn * .24f) * .345f);
            way[2] = v(Mth.cos(a0 - turn * .08f) * .265f, .060, Mth.sin(a0 - turn * .08f) * .265f);
            for (int q = 0; q < 5; q++) {
                float t = q / 4f, y = Mth.lerp(t, .13f, high);
                way[q + 3] = onGlass(a0 + turn * t * t * .5f + turn * t * .5f, y, .010f + .010f * Mth.sin(q * 2.1f + i));
            }
            Vector3f off = v(Mth.cos(a0 + turn * 1.15f), .75, Mth.sin(a0 + turn * 1.15f)).mul(.06f + .05f * hash(i * 13));
            way[8] = new Vector3f(way[7]).add(off);
            limb(out.bark, p, way, new float[]{.006f, .016f, .026f, .028f, .024f, .020f, .016f, .011f, .002f}, 14 * fine, sides, .42f, i, 2, 9, i % 3 == 0 ? 0xFFE6E0D4 : 0xFFC8C4BC, FULL);
            climbing.add(way);
            fork(out.bark, p, way[6], new Vector3f(way[6]).sub(way[5]).normalize(), .13f, .013f, i * 3, plain, .75f);
            fork(out.bark, p, way[7], new Vector3f(off).normalize(), .1f, .009f, i * 3 + 1, plain, .5f);
            fork(out.bark, p, way[1], v(Mth.cos(a0 + 1.4f), .02, Mth.sin(a0 + 1.4f)), .15f, .014f, i * 3 + 2, plain, .05f);
        }
        for (int i = 0; i < 12; i++) {
            float a = i * Mth.TWO_PI / 12 + .35f * hash(i * 5), len = .27f + .14f * hash(i * 3 + 2);
            Vector3f[] way = new Vector3f[7];
            for (int q = 0; q < 7; q++) {
                float t = q / 6f, w = a + (.45f * Mth.sin(t * 4.4f + i * 2) + .12f * Mth.sin(t * 11 + i)) * t;
                way[q] = v(Mth.cos(w) * (.09f + len * t), .058f * (1 - t) * (1 - t) + .020f * Math.max(0, Mth.sin(t * 7 + i)) * (1 - t) + .010f, Mth.sin(w) * (.09f + len * t));
            }
            limb(out.bark, p, way, new float[]{.032f, .027f, .022f, .017f, .012f, .007f, .0015f}, 11 * fine, sides, .4f, i + 30, 2, 9, 0xFFC0BCB4, FULL);
            fork(out.bark, p, way[3], v(Mth.cos(a + .95f), .06, Mth.sin(a + .95f)), .14f, .015f, i + 60, plain, .04f);
            fork(out.bark, p, way[4], v(Mth.cos(a - .8f), .05, Mth.sin(a - .8f)), .1f, .010f, i + 90, plain, .04f);
        }
        // One has climbed the neck, and holds it
        Vector3f[] coil = new Vector3f[17];
        float[] thin = new float[17];
        for (int q = 0; q < 17; q++) {
            float t = q / 16f;
            coil[q] = onGlass(2.0f + t * 8.4f, Mth.lerp(t, .47f, .83f), .009f);
            // It grows out of nothing under one of those gripping the shoulder
            thin[q] = .0150f * (1 - t * .62f) * Mth.clamp(q / 2f, .05f, 1);
        }
        limb(out.bark, p, coil, thin, 26 * fine, plain ? 5 : 8, .34f, 5, 1, 9, 0xFFDAD4C8, FULL);
        fork(out.bark, p, coil[16], v(.85, .5, .35), .12f, .008f, 77, plain, .6f);
        fork(out.bark, p, coil[9], v(-.7, .35, .6), .1f, .009f, 78, plain, .6f);
        // ---- what grows on them: moss, leaves, small mushrooms with light in their caps
        for (int i = 0; i < (plain ? 10 : 34); i++) {
            Vector3f[] way = climbing.get(i % climbing.size());
            Vector3f at = through(way, .12f + .5f * hash(i * 17 + 5));
            float r = .015f + .016f * hash(i * 19);
            BoneRender.blob(out.moss, p, new Vector3f(at).add(0, .021f, 0), v(r * 1.3, 0, 0), v(0, r * .55, 0), v(0, 0, r), plain ? 5 : 8, plain ? 3 : 5, FULL, i % 3 == 0 ? 0xFFFFFFFF : 0xFFD0E0C0);
        }
        for (int i = 0; i < (plain ? 6 : 15); i++) {
            Vector3f[] way = climbing.get((i * 4) % climbing.size());
            float t = .62f + .36f * hash(i * 23 + 1);
            Vector3f at = through(way, t), away = v(at.x - lean(at.y).x, .1, at.z).normalize();
            leaf(out.leaves, p, at, away.add((hash(i * 3) - .5f) * 1.2f, .35f + .5f * hash(i * 5), (hash(i * 7) - .5f) * 1.2f).normalize(), .055f + .035f * hash(i * 29), i);
        }
        for (int i = 0; i < 8; i++) {
            Vector3f[] way = climbing.get((i * 2 + 1) % climbing.size());
            Vector3f foot = through(way, .14f + .2f * hash(i * 31 + 2)).add(0, .02f, 0);
            float h = .028f + .03f * hash(i * 37), cap = .012f + .011f * hash(i * 41);
            Vector3f head = new Vector3f(foot).add((hash(i * 3 + 1) - .5f) * .03f, h, (hash(i * 5 + 1) - .5f) * .03f);
            BoneRender.sweep(out.caps, p, new Vector3f[]{foot, new Vector3f(foot).lerp(head, .5f).add(.003f, 0, 0), head}, new float[]{.0045f, .0032f, .003f}, 5, FULL, 0xFFE8E8D0);
            int n = plain ? 7 : 12;
            Vector3f[][] dome = new Vector3f[5][n + 1];
            for (int q = 0; q < 5; q++) {
                float th = q / 4f * Mth.HALF_PI * 1.12f;
                for (int j = 0; j <= n; j++) {
                    float a = (j % n) * Mth.TWO_PI / n;
                    dome[q][j] = v(Mth.cos(a) * Math.max(.0004f, Mth.sin(th)) * cap, Mth.cos(th) * cap * .85f, Mth.sin(a) * Math.max(.0004f, Mth.sin(th)) * cap).add(head);
                }
            }
            skin(out.caps, p, dome, 1, 1, new int[]{0xFFF4FFE8, 0xFFB8FFD8, 0xFF58E8B8, 0xFF24B496, 0xFF107868}, FULL);
            ball(out.glow, p, new Vector3f(head).add(0, .002f, 0), cap * 2.8f, cap * 2.5f, 10, 7, 0x6040F0B0, FULL);
        }
        return out;
    }

    /** A smaller root out of a bigger one: it goes its own way ({@code rise}: how much it climbs), and forks once more. */
    private static void fork(VertexConsumer c, PoseStack.Pose p, Vector3f from, Vector3f way, float len, float thick, int seed, boolean plain, float rise) {
        Vector3f d = new Vector3f(way).add(0, rise * .4f, 0).normalize(), side = BossMesh.across(d);
        float bend = (hash(seed + 5) - .5f) * 1.5f;
        Vector3f[] pts = new Vector3f[5];
        for (int k = 0; k < 5; k++) {
            float t = k / 4f;
            pts[k] = new Vector3f(from).add(new Vector3f(d).mul(len * t)).add(new Vector3f(side).mul(len * (bend * t * t + .10f * Mth.sin(t * 7 + seed))));
            pts[k].y = Math.max(.006f, pts[k].y + (rise < .1f ? -.02f * t : len * .15f * t * t));
        }
        limb(c, p, pts, new float[]{thick, thick * .8f, thick * .55f, thick * .3f, .0012f}, plain ? 3 : 7, plain ? 3 : 5, .36f, seed, 1, 9, 0xFFDCD6C8, FULL);
        if (!plain && len > .09f) {
            fork(c, p, pts[2], new Vector3f(d).add(new Vector3f(side).mul(bend > 0 ? -1 : 1)).normalize(), len * .5f, thick * .5f, seed + 200, false, rise);
        }
    }

    /** A leaf {@code len} long from {@code root} towards {@code way}, folded along its rib, its point drooping. */
    private static void leaf(VertexConsumer c, PoseStack.Pose p, Vector3f root, Vector3f way, float len, int seed) {
        Vector3f side = BossMesh.across(way), up = new Vector3f(side).cross(way);
        int n = 4;
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < n; i++) {
                float a = (float) i / n, b = (float) (i + 1) / n;
                Vector3f ra = rib(root, way, up, len, a), rb = rib(root, way, up, len, b);
                Vector3f ea = new Vector3f(ra).add(new Vector3f(side).mul(s * len * .34f)).add(new Vector3f(up).mul(len * .13f)), eb = new Vector3f(rb).add(new Vector3f(side).mul(s * len * .34f))
                        .add(new Vector3f(up).mul(len * .13f));
                Vector3f nn = new Vector3f(up).add(new Vector3f(side).mul(-s * .4f)).normalize();
                int col = seed % 3 == 0 ? 0xFFE8FFB0 : WHITE;
                BossMesh.quad(c, p, ra, ea, eb, rb, .5f, 1 - a, .5f + s * .5f, 1 - a, .5f + s * .5f, 1 - b, .5f, 1 - b, col, col, FULL, nn);
            }
        }
    }

    private static Vector3f rib(Vector3f root, Vector3f way, Vector3f up, float len, float t) {
        return new Vector3f(root).add(new Vector3f(way).mul(len * t)).add(new Vector3f(up).mul(len * (.22f * t - .42f * t * t)));
    }

    /** {@code smoking}: with its smoke; {@code plain}: in its lighter version. */
    public static void rootbound(PoseStack ps, MultiBufferSource buffer, int light, float time, boolean smoking, boolean plain) {
        inOrder(buffer);
        PoseStack.Pose p = ps.last();
        Parts m = rooted(plain);
        int lit = atLeast(light, 7);
        m.bark.draw(buffer.getBuffer(RenderType.entityCutoutNoCull(BARK)), p, 1, WHITE, light);
        m.moss.draw(buffer.getBuffer(RenderType.entityCutoutNoCull(MOSS)), p, 1, WHITE, light);
        m.leaves.draw(buffer.getBuffer(RenderType.entityCutoutNoCull(LEAF)), p, 1, WHITE, light);
        m.caps.draw(buffer.getBuffer(RenderType.entityCutoutNoCull(VoidBody.WHITE)), p, 1, WHITE, FULL);
        m.brew.draw(buffer.getBuffer(FlaskLook.of(Stuff.BREW)), p, 1, WHITE, lit);
        float breathe = .82f + .18f * Mth.sin(time * .06f);
        VertexConsumer glow = buffer.getBuffer(FlaskLook.of(Stuff.GLOW));
        m.glow.draw(glow, p, 1, 0xFF000000 | BossMesh.glow(0xFFFFFF, breathe) & 0xFFFFFF, FULL);
        // Bubbles going up through the brew, wobbling, gone at its top
        for (int i = 0; i < (plain ? 4 : 12); i++) {
            float t = (time * (.0055f + .005f * hash(i)) + hash(i * 3)) % 1, a = i * 2.4f + t * 2.5f + .3f * Mth.sin(time * .11f + i), y = Mth.lerp(t, .11f, .43f);
            float rr = .82f * wide(BOTTLE, y) * hash(i * 5 + 1), r = (.004f + .007f * hash(i * 7)) * Mth.sin(Mth.clamp(t * 1.04f, 0, 1) * Mth.PI);
            ball(buffer.getBuffer(FlaskLook.of(Stuff.GLOW)), p, v(Mth.cos(a) * rr, y, Mth.sin(a) * rr), r * 1.7f, r * 1.7f, 8, 6, 0xE0C8FFD8, FULL);
        }
        m.glass.draw(buffer.getBuffer(FlaskLook.of(Stuff.GLASS)), p, 1, WHITE, lit);
        if (smoking) {
            smoke(p, buffer.getBuffer(FlaskLook.of(Stuff.SMOKE)), time, atLeast(light, 6), plain);
        }
    }

    /** Smoke out of the neck: soft ropes of it twisting about one another, curling over, thinning to nothing. */
    private static void smoke(PoseStack.Pose p, VertexConsumer c, float time, int light, boolean plain) {
        int ropes = plain ? 2 : 4, rows = plain ? 14 : 34, sides = plain ? 6 : 10;
        for (int s = 0; s < ropes; s++) {
            Vector3f[] mid = new Vector3f[rows + 1];
            for (int i = 0; i <= rows; i++) {
                float t = (float) i / rows, ph = t * 8.5f - time * .04f + s * 1.7f, big = .13f * t * (.6f + .5f * hash(s * 5));
                mid[i] = lean(.90f).add(Mth.sin(ph) * big + .20f * t * t + .02f * Mth.sin(ph * 2.3f) * t, t * (.52f + .1f * hash(s * 3)) + .035f * Mth.sin(ph * 1.6f) * t, Mth.cos(ph * .83f) * big);
            }
            Vector3f[][] pts = new Vector3f[rows + 1][sides + 1];
            int[] col = new int[rows + 1];
            for (int i = 0; i <= rows; i++) {
                float t = (float) i / rows;
                Vector3f d = new Vector3f(mid[Math.min(rows, i + 1)]).sub(mid[Math.max(0, i - 1)]).normalize(), s1 = BossMesh.across(d), s2 = new Vector3f(d).cross(s1);
                float r = Mth.lerp((float) Math.pow(t, .7), .024f, .062f) * (1 + .25f * Mth.sin(t * 13 - time * .07f + s)) * (s == 0 ? 1.2f : .8f);
                for (int j = 0; j <= sides; j++) {
                    float a = (j % sides) * Mth.TWO_PI / sides;
                    pts[i][j] = new Vector3f(mid[i]).add(new Vector3f(s1).mul(Mth.cos(a) * r)).add(new Vector3f(s2).mul(Mth.sin(a) * r));
                }
                col[i] = BossMesh.argb(BossMesh.mix(0xA8E8B0, 0xB8C8C4, Mth.clamp(t * 3, 0, 1)), .62f * (float) Math.pow(1 - t, 1.3) * Mth.clamp(t * 14, .2f, 1));
            }
            skin(c, p, pts, 1, 1, col, light);
        }
    }

    // ---------------------------------------------------------------- the Chained Phylactery

    /** Corner {@code k} (of twelve: two to an edge, for its bevel) of the crystal {@code r} wide at height {@code y}. */
    private static Vector3f corner(int k, float y, float r) {
        float a = (k / 2) * Mth.TWO_PI / 6 + Mth.PI / 6 + ((k & 1) == 0 ? -.075f : .075f);
        return v(Mth.cos(a) * r, y, Mth.sin(a) * r);
    }

    /** The crystal's sides between two heights, {@code k} of its width, each cut flat. */
    private static void facets(VertexConsumer c, PoseStack.Pose p, float k, float y0, float y1, int argb, boolean ends) {
        for (int i = 0; i + 1 < COFFIN.length; i++) {
            float a = Math.max(y0, COFFIN[i][0]), b = Math.min(y1, COFFIN[i + 1][0]);
            if (b <= a) {
                continue;
            }
            float ra = wideCoffin(a) * k, rb = wideCoffin(b) * k;
            for (int s = 0; s < 12; s++) {
                Vector3f p0 = corner(s, a, ra), p1 = corner(s + 1, a, ra), p2 = corner(s + 1, b, rb), p3 = corner(s, b, rb);
                Vector3f n = new Vector3f(p3).sub(p0).cross(new Vector3f(p1).sub(p0)).normalize();
                float u0 = s / 12f * 2, u1 = (s + 1) / 12f * 2;
                BossMesh.quad(c, p, p0, p3, p2, p1, u0, a * 1.5f, u0, b * 1.5f, u1, b * 1.5f, u1, a * 1.5f, argb, argb, FULL, n);
            }
        }
        if (ends) {
            float r = wideCoffin(y1) * k;
            for (int s = 0; s < 12; s++) {
                BossMesh.quad(c, p, v(0, y1, 0), corner(s, y1, r), corner(s + 1, y1, r), corner(s + 1, y1, r), .5f, .5f, 0, 0, 1, 0, 1, 0, argb, argb, FULL, v(0, 1, 0));
            }
        }
    }

    /**
     * The far walls of the crystal, seen through it: a night with stars, so that what burns in it stands out by day too.
     * {@code flat}: drawn in a menu, seen from straight ahead.
     */
    private static void depths(VertexConsumer c, PoseStack.Pose p, float k, float y0, float y1, boolean flat) {
        Vector3f at = new Vector3f(), way = new Vector3f();
        for (int i = 0; i + 1 < COFFIN.length; i++) {
            float a = Math.max(y0, COFFIN[i][0]), b = Math.min(y1, COFFIN[i + 1][0]);
            if (b <= a) {
                continue;
            }
            float ra = wideCoffin(a) * k, rb = wideCoffin(b) * k;
            for (int s = 0; s < 12; s++) {
                Vector3f p0 = corner(s, a, ra), p1 = corner(s + 1, a, ra), p2 = corner(s + 1, b, rb), p3 = corner(s, b, rb);
                Vector3f n = new Vector3f(p3).sub(p0).cross(new Vector3f(p1).sub(p0)).normalize();
                p.pose().transformPosition(p0, at);
                p.normal().transform(n, way);
                if (flat ? way.z < 0 : way.dot(at) > 0) {
                    BossMesh.quad(c, p, p0, p3, p2, p1, 0, 0, 0, 1, 1, 1, 1, 0, DEPTHS, DEPTHS, FULL, n.negate());
                }
            }
        }
    }

    private static float wideCoffin(float y) {
        for (int i = 0; i + 1 < COFFIN.length; i++) {
            if (y <= COFFIN[i + 1][0]) {
                return Mth.lerp(Mth.clamp((y - COFFIN[i][0]) / (COFFIN[i + 1][0] - COFFIN[i][0]), 0, 1), COFFIN[i][1], COFFIN[i + 1][1]);
            }
        }
        return COFFIN[COFFIN.length - 1][1];
    }

    /** Where a chain lies on the crystal: on its flat sides, not on the circle round it. */
    private static Vector3f onCrystal(float a, float y, float out) {
        float side = Mth.PI / 3, off = RenderHelper.rem(a + 40 * Mth.PI, side) - side / 2;
        float d = wideCoffin(y) * .866f / Math.max(.875f, Mth.cos(off)) + out;
        return v(Mth.cos(a) * d, y, Mth.sin(a) * d);
    }

    private static Parts wound(boolean plain) {
        int k = plain ? 1 : 0;
        if (CHAINED[k] == null) {
            CHAINED[k] = forge(plain);
        }
        return CHAINED[k];
    }

    private static Parts forge(boolean plain) {
        Parts out = new Parts();
        PoseStack.Pose p = Baked.space();
        Vector3f X = v(1, 0, 0), Y = v(0, 1, 0), Z = v(0, 0, 1);
        int fine = plain ? 5 : 9;
        // ---- the crystal, hollow: its outer sides, its inner ones, and what fills it
        facets(out.glass, p, 1, 0, 1, BossMesh.argb(0xC4BCF4, .52f), false);
        facets(out.glass, p, .84f, .11f, .68f, BossMesh.argb(0x9C88F0, .20f), false);
        facets(out.plasma, p, .80f, .12f, .585f, 0xFFFFFFFF, true);
        // ---- the stand: a beaded ring, three scrolled legs on ball feet, a finial under the point
        Vector3f w = v(0, .248, 0);
        loop(out.metal, p, w, X, Z, .128f, .128f, .0105f, plain ? 18 : 40, fine, SILVER, FULL);
        for (int s = -1; s <= 1; s += 2) {
            loop(out.metal, p, v(0, .248 + s * .0125, 0), X, Z, .127f, .127f, .0045f, plain ? 18 : 40, plain ? 4 : 6, BRASS, FULL);
        }
        for (int i = 0; i < (plain ? 0 : 24); i++) {
            float a = i * Mth.TWO_PI / 24;
            ball(out.metal, p, v(Mth.cos(a) * .139, .248, Mth.sin(a) * .139), .0062f, .0062f, 7, 5, GOLD, FULL);
        }
        for (int i = 0; i < 3; i++) {
            float a = i * Mth.TWO_PI / 3 + .52f, ca = Mth.cos(a), sa = Mth.sin(a);
            float[][] s = {{.150f, .300f}, {.165f, .287f}, {.158f, .268f}, {.138f, .252f}, {.158f, .205f}, {.182f, .150f}, {.168f, .095f}, {.170f, .050f}, {.205f, .022f}, {.238f, .026f}, {.243f, .048f},
                    {.226f, .054f}};
            Vector3f[] leg = new Vector3f[s.length];
            for (int q = 0; q < s.length; q++) {
                leg[q] = v(ca * s[q][0], s[q][1], sa * s[q][0]);
            }
            limb(out.metal, p, leg, new float[]{.003f, .006f, .0085f, .0125f, .013f, .0118f, .0105f, .012f, .0125f, .009f, .006f, .0025f}, plain ? 14 : 44, fine, 0, i, 1, 4, SILVER, FULL);
            ball(out.metal, p, v(ca * .206, .011, sa * .206), .017f, .012f, plain ? 7 : 14, plain ? 5 : 9, BRASS, FULL);
            ball(out.metal, p, v(ca * .186, .150, sa * .186), .0125f, .0125f, plain ? 6 : 12, plain ? 4 : 8, GOLD, FULL);
            // A strut from the leg to the finial, so that it all holds
            limb(out.metal, p, new Vector3f[]{v(ca * .170, .098, sa * .170), v(ca * .11, .066, sa * .11), v(ca * .05, .052, sa * .05), v(0, .054, 0)}, new float[]{.006f, .0055f, .0055f, .006f},
                    plain ? 6 : 14, plain ? 4 : 7, 0, i, 1, 4, OLD_IRON, FULL);
        }
        turned(out.metal, p, new float[][]{{.018f, .0005f}, {.024f, .008f}, {.034f, .011f}, {.042f, .006f}, {.050f, .012f}, {.062f, .020f}, {.074f, .027f}, {.092f, .034f}, {.100f, .030f}, {.096f, .024f}},
                plain ? 9 : 22, BRASS);
        // ---- six claws from its collar down over its shoulders, a leaf at the end of each
        for (int i = 0; i < 6; i++) {
            float a = i * Mth.TWO_PI / 6 + Mth.PI / 6, ca = Mth.cos(a), sa = Mth.sin(a);
            Vector3f[] claw = new Vector3f[7];
            float[] ys = {.795f, .748f, .705f, .660f, .624f, .585f, .553f};
            for (int q = 0; q < 7; q++) {
                float r = wideCoffin(ys[q]) + (q == 6 ? .016f : .0058f);
                claw[q] = v(ca * r, ys[q], sa * r);
            }
            limb(out.metal, p, claw, new float[]{.012f, .0105f, .009f, .0085f, .0095f, .0055f, .0012f}, plain ? 7 : 22, plain ? 4 : 8, 0, i, 1, 4, SILVER, FULL);
            ball(out.metal, p, v(ca * (wideCoffin(.624f) + .011f), .624, sa * (wideCoffin(.624f) + .011f)), .0088f, .0088f, plain ? 5 : 11, plain ? 4 : 7, GOLD, FULL);
        }
        // ---- the collar and the stopper: turned brass, a rope round its middle
        turned(out.metal, p, new float[][]{{.770f, .072f}, {.775f, .080f}, {.785f, .082f}, {.792f, .075f}, {.798f, .068f}, {.806f, .070f}, {.812f, .064f}, {.818f, .046f}, {.826f, .036f}, {.833f, .041f},
                {.840f, .034f}, {.846f, .022f}, {.853f, .017f}, {.862f, .021f}, {.870f, .013f}, {.876f, .0005f}}, plain ? 12 : 40, BRASS);
        rope(out.metal, p, v(0, .7805, 0), X, Z, .0835f, .0040f, plain ? 0 : 64, SILVER);
        // ---- the medallion: a disc with a raised rim, its rays engraved, a black sun set in it
        Vector3f sun = v(0, .940, 0);
        float[][] round = new float[plain ? 16 : 36][];
        for (int i = 0; i < round.length; i++) {
            float a = i * Mth.TWO_PI / round.length;
            round[i] = new float[]{Mth.cos(a), Mth.sin(a) * 1.08f};
        }
        cut(out.metal, p, sun, round, .066f, .016f, BRASS, FULL);
        loop(out.metal, p, sun, X, Y, .066f, .0713f, .0068f, plain ? 18 : 44, plain ? 4 : 8, SILVER, FULL);
        for (int s = -1; s <= 1; s += 2) {
            rope(out.metal, p, v(0, .940, s * .0078), X, Y, .0555f, .0024f, plain ? 0 : 52, GOLD);
            loop(out.metal, p, v(0, .940, s * .0085), X, Y, .0285f, .0285f, .0034f, plain ? 12 : 30, plain ? 4 : 6, GOLD, FULL);
            for (int i = 0; i < (plain ? 8 : 24); i++) {
                float a = i * Mth.TWO_PI / (plain ? 8 : 24), len = i % 2 == 0 ? .0505f : .0425f, half = i % 2 == 0 ? .0034f : .0022f;
                Vector3f d = v(Mth.cos(a), Mth.sin(a), 0), e = v(-d.y, d.x, 0).mul(half), tip = new Vector3f(d).mul(len).add(0, .940f, s * .0083f), base = new Vector3f(d).mul(.031f).add(0, .940f, s * .0083f),
                        crest = new Vector3f(d).mul(.034f).add(0, .940f, s * .0112f);
                Vector3f b0 = new Vector3f(base).sub(e), b1 = new Vector3f(base).add(e);
                BossMesh.quad(out.metal, p, b0, tip, crest, crest, 0, 0, 1, 0, .5f, .5f, .5f, .5f, GOLD, GOLD, FULL, new Vector3f(e).normalize().negate().add(0, 0, s * 1.4f).normalize());
                BossMesh.quad(out.metal, p, b1, tip, crest, crest, 0, 0, 1, 0, .5f, .5f, .5f, .5f, GOLD, GOLD, FULL, new Vector3f(e).normalize().add(0, 0, s * 1.4f).normalize());
            }
            BoneRender.blob(out.dark, p, v(0, .940, s * .0075), v(.0265, 0, 0), v(0, .0265, 0), v(0, 0, .0062), plain ? 10 : 24, plain ? 5 : 10, FULL, 0xFF020104);
        }
        // ---- the chains: one wound down it from the collar, one tight round it, some slack to the padlock
        int n = plain ? 60 : 150;
        Vector3f[] down = new Vector3f[n];
        for (int q = 0; q < n; q++) {
            float t = q / (n - 1f), y = Mth.lerp(t, .765f, .325f);
            down[q] = onCrystal(1.0f + t * 8.3f, y, .0165f + .02f * Mth.clamp(1 - t * 14, 0, 1));
        }
        chain(out.metal, p, down, plain);
        Vector3f[] tight = new Vector3f[n / 2 + 1];
        for (int q = 0; q <= n / 2; q++) {
            float a = q / (n / 2f) * Mth.TWO_PI + Mth.HALF_PI;
            tight[q] = onCrystal(a, .325f - .016f * (float) Math.pow(.5f + .5f * Mth.cos(a - Mth.HALF_PI), 6), .0165f);
        }
        chain(out.metal, p, tight, plain);
        return out;
    }

    /** A shape turned on a lathe, {@code outline} (height, half width) from its foot up. */
    private static void turned(VertexConsumer c, PoseStack.Pose p, float[][] outline, int segs, int argb) {
        Vector3f[][] pts = new Vector3f[outline.length][segs + 1];
        for (int i = 0; i < outline.length; i++) {
            for (int j = 0; j <= segs; j++) {
                float a = (j % segs) * Mth.TWO_PI / segs;
                pts[i][j] = v(Mth.cos(a) * outline[i][1], outline[i][0], Mth.sin(a) * outline[i][1]);
            }
        }
        skin(c, p, pts, 3, 6, all(outline.length, argb), FULL);
    }

    /** Two wires twisted together round {@code centre} ({@code n} points round; none: not drawn). */
    private static void rope(VertexConsumer c, PoseStack.Pose p, Vector3f centre, Vector3f u, Vector3f w, float r, float thick, int n, int argb) {
        if (n == 0) {
            return;
        }
        Vector3f across = new Vector3f(u).cross(w);
        for (int s = 0; s < 2; s++) {
            Vector3f[] pts = new Vector3f[n + 1];
            float[] radii = new float[n + 1];
            for (int k = 0; k <= n; k++) {
                float a = (k % n) * Mth.TWO_PI / n, b = (k % n) * Mth.TWO_PI * 13 / n + s * Mth.PI;
                float rr = r + Mth.cos(b) * thick * .7f;
                pts[k] = new Vector3f(centre).add(new Vector3f(u).mul(Mth.cos(a) * rr)).add(new Vector3f(w).mul(Mth.sin(a) * rr)).add(new Vector3f(across).mul(Mth.sin(b) * thick * .7f));
                radii[k] = thick * .75f;
            }
            BoneRender.sweep(c, p, pts, radii, 5, FULL, argb);
        }
    }

    /** A chain along {@code way}: links of iron, long and pinched, each turned a quarter from the one before. */
    private static void chain(VertexConsumer c, PoseStack.Pose p, Vector3f[] way, boolean plain) {
        float pitch = .0325f, along = pitch / 2;
        int link = 0, n = plain ? 7 : 14;
        for (int i = 0; i + 1 < way.length; i++) {
            Vector3f a = way[i], b = way[i + 1];
            float len = a.distance(b);
            while (along <= len) {
                Vector3f at = new Vector3f(a).lerp(b, along / len), d = new Vector3f(way[Math.min(way.length - 1, i + 2)]).sub(way[Math.max(0, i - 1)]).normalize();
                Vector3f out = v(at.x, 0, at.z).normalize();
                out.sub(new Vector3f(d).mul(out.dot(d))).normalize();
                // Not quite square to one another: they hang as they fell
                float tilt = (link % 2 == 0 ? .35f : .35f + Mth.HALF_PI) + (hash(link * 7) - .5f) * .35f;
                Vector3f side = new Vector3f(d).cross(out).mul(Mth.cos(tilt)).add(new Vector3f(out).mul(Mth.sin(tilt)));
                Vector3f[] pts = new Vector3f[n + 1];
                float[] radii = new float[n + 1];
                for (int k = 0; k <= n; k++) {
                    float g = (k % n) * Mth.TWO_PI / n, x = Mth.cos(g), y = Mth.sin(g);
                    // Straight sides, round ends, a waist
                    float lx = Math.signum(x) * (float) Math.pow(Math.abs(x), .8) * .0232f, ly = Math.signum(y) * (float) Math.pow(Math.abs(y), .7) * (.0118f - .0022f * (1 - x * x) * (1 - x * x));
                    pts[k] = new Vector3f(at).add(new Vector3f(d).mul(lx)).add(new Vector3f(side).mul(ly));
                    radii[k] = .0044f;
                }
                BoneRender.sweep(c, p, pts, radii, plain ? 4 : 7, FULL, link % 5 == 3 ? OLD_IRON : 0xB0B4B6C4);
                link++;
                along += pitch;
            }
            along -= len;
        }
    }

    /** The padlock, its shackle's top at the origin: a heavy iron body, brass faced, riveted, its keyhole dark. */
    private static Baked lock;
    private static Baked keyhole;

    private static void lock() {
        if (lock != null) {
            return;
        }
        Baked m = new Baked(), k = new Baked();
        PoseStack.Pose p = Baked.space();
        float[][] body = {{.78f, .80f}, {.52f, 1}, {-.52f, 1}, {-.78f, .80f}, {-.90f, .30f}, {-.84f, -.40f}, {-.52f, -.86f}, {0, -1.08f}, {.52f, -.86f}, {.84f, -.40f}, {.90f, .30f}};
        Vector3f mid = v(0, -.088, 0);
        cut(m, p, mid, body, .042f, .030f, OLD_IRON, FULL);
        cut(m, p, mid, body, .034f, .0345f, BRASS, FULL);
        limb(m, p, new Vector3f[]{v(-.0215, -.058, 0), v(-.0222, -.030, 0), v(-.0190, -.0105, 0), v(-.0095, .0015, 0), v(0, .0045, 0), v(.0095, .0015, 0), v(.0190, -.0105, 0), v(.0222, -.030, 0), v(.0215, -.058, 0)},
                new float[]{.0068f, .0066f, .0064f, .0064f, .0064f, .0064f, .0064f, .0066f, .0068f}, 30, 10, 0, 1, 1, 4, SILVER, FULL);
        for (int s = -1; s <= 1; s += 2) {
            for (float[] r : new float[][]{{.66f, .66f}, {-.66f, .66f}, {.62f, -.42f}, {-.62f, -.42f}, {0, -.86f}}) {
                BoneRender.blob(m, p, v(r[0] * .042, -.088 + r[1] * .042, s * .0155), v(.0036, 0, 0), v(0, .0036, 0), v(0, 0, .0026), 10, 6, FULL, GOLD);
            }
            float[][] plate = new float[20][];
            for (int i = 0; i < 20; i++) {
                float a = i * Mth.TWO_PI / 20;
                plate[i] = new float[]{Mth.cos(a) * .8f, Mth.sin(a)};
            }
            cut(m, p, v(0, -.088, s * .0168), plate, .0165f, .0036f, SILVER, FULL);
            BoneRender.blob(k, p, v(0, -.0845, s * .0182), v(.0043, 0, 0), v(0, .0043, 0), v(0, 0, .0011), 12, 6, FULL, 0xFF050408);
            BossMesh.quad2(k, p, v(-.0017, -.0865, s * .0192), v(.0017, -.0865, s * .0192), v(.0032, -.0975, s * .0192), v(-.0032, -.0975, s * .0192), 0, 0, 1, 0, 1, 1, 0, 1, 0xFF050408, 0xFF050408, FULL);
        }
        lock = m;
        keyhole = k;
    }

    /** {@code flat}: in a menu, where all is seen from straight ahead. */
    public static void chained(PoseStack ps, MultiBufferSource buffer, int light, float time, boolean plain, boolean flat) {
        inOrder(buffer);
        PoseStack.Pose p = ps.last();
        Parts m = wound(plain);
        int lit = atLeast(light, 7);
        float beat = .82f + .18f * Mth.sin(time * .31f) * Mth.sin(time * .13f);
        m.metal.draw(buffer.getBuffer(FlaskLook.of(Stuff.METAL)), p, 1, WHITE, lit);
        m.dark.draw(buffer.getBuffer(RenderType.entityCutoutNoCull(VoidBody.WHITE)), p, 1, WHITE, FULL);
        VertexConsumer glow = buffer.getBuffer(FlaskLook.of(Stuff.GLOW));
        depths(VoidBody.plain(buffer), p, .82f, .085f, .74f, flat);
        // Its heart: a knot of lightning hung in the middle of it, beating
        Vector3f heart = v(.006 * Mth.sin(time * .05f), .455 + .010 * Mth.sin(time * .037f), .006 * Mth.cos(time * .043f));
        ball(glow, p, heart, .017f, .017f, plain ? 8 : 14, plain ? 6 : 10, BossMesh.argb(0xFFFAFF, .95f), FULL);
        ball(glow, p, heart, .040f + .006f * beat, .040f + .006f * beat, plain ? 8 : 14, plain ? 6 : 10, BossMesh.argb(0xA478FF, .62f * beat), FULL);
        ball(glow, p, heart, .095f, .105f, plain ? 8 : 14, plain ? 6 : 10, BossMesh.argb(0x5A30F0, .34f * beat), FULL);
        // The lightning: the glow that fills the crystal, and bolts leaping from its heart to its walls, forked, each in its halo
        m.plasma.draw(buffer.getBuffer(FlaskLook.of(Stuff.PLASMA)), p, 1, 0xFF000000 | BossMesh.glow(0xFFFFFF, beat) & 0xFFFFFF, FULL);
        for (int i = 0; i < (plain ? 3 : 7); i++) {
            int tick = (int) (time / (3 + i % 3)) * 7 + i * 131;
            float alive = 1 - .6f * RenderHelper.rem(time, 3 + i % 3) / (3 + i % 3);
            // Up to its shoulder, or down its long point
            float b = i * 2.4f + hash(tick) * 1.6f, yb = i % 2 == 0 ? .54f + .06f * hash(tick + 3) : .19f + .20f * hash(tick + 3);
            Vector3f to = v(Mth.cos(b) * wideCoffin(yb) * .74f, yb, Mth.sin(b) * wideCoffin(yb) * .74f);
            Vector3f[] main = inside(BossMesh.jagged(heart, to, plain ? 7 : 12, .42f, tick));
            bolt(glow, p, main, 1, alive * beat, plain);
            for (int f = 0; f < (plain ? 0 : 2); f++) {
                Vector3f root = main[3 + f * 3], end = new Vector3f(root).add((hash(tick + f * 5) - .5f) * .10f, (to.y - heart.y) * .3f + (hash(tick + f * 7) - .5f) * .07f, (hash(tick + f * 9) - .5f) * .10f);
                bolt(glow, p, inside(BossMesh.jagged(root, end, 6, .6f, tick + f * 31)), .55f, alive * beat, false);
            }
        }
        // Its breath about it, and the corona behind the black sun
        ball(glow, p, v(0, .43, 0), .30f, .42f, 16, 12, BossMesh.argb(0x4A2CD8, .13f * beat), FULL);
        for (int s = -1; s <= 1; s += 2) {
            loop(glow, p, v(0, .940, s * .013), v(1, 0, 0), UP, .0285f, .0285f, .0085f, plain ? 14 : 28, plain ? 5 : 8, BossMesh.argb(0xC4ACFF, .75f * beat), FULL);
        }
        m.glass.draw(buffer.getBuffer(FlaskLook.of(Stuff.GLASS)), p, 1, WHITE, lit);
        // The padlock, hung at its front, swinging a little
        lock();
        ps.pushPose();
        ps.translate(0, .305f, wideCoffin(.305f) * .866f + .026f);
        ps.mulPose(Axis.ZP.rotation(.10f + .045f * Mth.sin(time * .06f)));
        ps.mulPose(Axis.XP.rotation(.10f));
        lock.draw(buffer.getBuffer(FlaskLook.of(Stuff.METAL)), ps.last(), 1, WHITE, lit);
        keyhole.draw(buffer.getBuffer(RenderType.entityCutoutNoCull(VoidBody.WHITE)), ps.last(), 1, WHITE, light);
        ps.popPose();
    }

    /** {@code way} kept within the crystal's walls. */
    private static Vector3f[] inside(Vector3f[] way) {
        for (Vector3f at : way) {
            float r = Mth.sqrt(at.x * at.x + at.z * at.z), most = wideCoffin(at.y) * .80f;
            if (r > most) {
                at.x *= most / r;
                at.z *= most / r;
            }
        }
        return way;
    }

    /** A bolt along {@code way}: a white thread in a violet halo, both with no hard edge. */
    private static void bolt(VertexConsumer glow, PoseStack.Pose p, Vector3f[] way, float size, float k, boolean plain) {
        int n = way.length;
        float[] core = new float[n], halo = new float[n];
        for (int i = 0; i < n; i++) {
            float t = (float) i / (n - 1), w = size * (size < 1 ? 1 - t * .8f : 1);
            core[i] = .0040f * w;
            halo[i] = .0170f * w;
        }
        BoneRender.sweep(glow, p, way, halo, plain ? 5 : 8, FULL, BossMesh.argb(0x7444FF, .60f * k));
        BoneRender.sweep(glow, p, way, core, plain ? 4 : 6, FULL, BossMesh.argb(0xF6F0FF, Math.min(1, 1.1f * k)));
    }
}
