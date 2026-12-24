package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.BoneRender;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.boss.Baked;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.umbra.ForgedLook.Stuff;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

import static com.waylays.arcanes.client.render.umbra.ForgedShapes.atLeast;
import static com.waylays.arcanes.client.render.umbra.ForgedShapes.ball;
import static com.waylays.arcanes.client.render.umbra.ForgedShapes.put;
import static com.waylays.arcanes.client.render.umbra.ForgedShapes.v;

/**
 * The longsword of the void, whole: a long blade of the void, smoking, a violet pouring down it out of a guard of verdigrised
 * metal eaten full of hollows, two horns on it; a gnarled, twisted grip for two hands; a black crystal held in the claw of its
 * pommel. An original model, INSPIRED by the picture the user sent. Upright, flat to the front, the upper hand's place on its
 * grip on the origin, two blocks long. Worked out once and kept.
 */
public final class AbyssalBlade {
    private static final int FULL = VoidBodies.FULL, WHITE = 0xFFFFFFFF;
    /** How much of the metal's texture its horns and splinters take, that its grain be as fine on them as on the guard. */
    private static final float GRAIN = .16f;
    /** From where to where: the grip, the guard, the blade (which begins inside the guard). */
    private static final float GRIP = -.275f, GUARD = .118f, SHOULDER = .235f, POINT = 1.700f;
    /** The metal: where it is worn, as it mostly is, in its hollows; and what shows in the deepest of them. */
    private static final int WORN = 0xB4EEE4, GREEN = 0x569C98, DEEP = 0x14292E, VIOLET = 0x4A1F66;

    /** Half the blade's width, left and right of its middle line, along it. */
    private static final float[][] EDGE = {{0, 0.0541f, 0.052f}, {0.0258f, 0.0811f, 0.077f}, {0.0622f, 0.109f, 0.0998f}, {0.1236f, 0.098f, 0.0869f}, {0.204f, 0.0804f, 0.0721f}, {0.28f, 0.0583f, 0.065f},
            {0.3492f, 0.065f, 0.0668f}, {0.4414f, 0.0706f, 0.0631f}, {0.5365f, 0.0696f, 0.0724f}, {0.6234f, 0.0714f, 0.0696f}, {0.7234f, 0.0613f, 0.0631f}, {0.837f, 0.0436f, 0.0436f},
            {0.9296f, 0.0204f, 0.0214f}, {1, 0.0005f, 0.0005f}};
    /** The guard, up it: half its width, half its depth. */
    private static final float[][] MASS = {{0, .026f, .025f}, {.07f, .040f, .036f}, {.19f, .064f, .050f}, {.33f, .083f, .060f}, {.48f, .088f, .061f}, {.62f, .078f, .053f}, {.76f, .066f, .043f},
            {.90f, .060f, .034f}, {1, .054f, .024f}};
    private static final float MASS_HIGH = .205f;
    /** Its hollows on the front, then on the back: across, up (from the grip), how wide. */
    private static final float[][][] HOLLOWS = {
            {{.004f, .047f, .0225f}, {-.047f, .078f, .0260f}, {-.040f, .030f, .0130f}, {.052f, .097f, .0190f}, {.044f, .045f, .0125f}, {-.028f, .128f, .0120f}},
            {{-.012f, .060f, .0250f}, {.046f, .076f, .0215f}, {.030f, .029f, .0130f}, {-.055f, .100f, .0170f}, {-.046f, .038f, .0120f}, {.038f, .124f, .0120f}}};

    private static final class Parts {
        final Baked metal = new Baked(), stone = new Baked(), blade = new Baked(), smoke = new Baked(), glow = new Baked();
    }

    private static final Parts[] MADE = new Parts[2];

    private AbyssalBlade() {}

    // ---------------------------------------------------------------- how it is made

    /** {@code rows} (where, then values) read at {@code t}, smoothly. */
    private static float at(float[][] rows, float t, int column) {
        int k = 0;
        while (k < rows.length - 2 && rows[k + 1][0] < t) {
            k++;
        }
        float f = Mth.clamp((t - rows[k][0]) / (rows[k + 1][0] - rows[k][0]), 0, 1);
        float a = rows[Math.max(0, k - 1)][column], b = rows[k][column], c = rows[k + 1][column], d = rows[Math.min(rows.length - 1, k + 2)][column];
        return Math.max(0, .5f * (2 * b + (c - a) * f + (2 * a - 5 * b + 4 * c - d) * f * f + (3 * b - a - 3 * c + d) * f * f * f));
    }

    private static float bump(float x, float y, float z) {
        return WaterMesh.noise(x, y, z);
    }

    private interface Shape {
        /** The point at {@code a} (0 to 1) round it and {@code t} (0 to 1) up it. */
        Vector3f at(float a, float t);
    }

    private interface Paint {
        int of(Vector3f at, float a, float t);
    }

    /** A closed skin, {@code round} points round it and {@code rows} up it, as smooth as its shape is. */
    private static void skin(VertexConsumer c, PoseStack.Pose p, int round, int rows, Shape shape, Paint paint, float across, float along) {
        Vector3f[][] pts = new Vector3f[rows + 1][round];
        for (int i = 0; i <= rows; i++) {
            for (int j = 0; j < round; j++) {
                pts[i][j] = shape.at((float) j / round, (float) i / rows);
            }
        }
        Vector3f[][] n = new Vector3f[rows + 1][round];
        int[][] col = new int[rows + 1][round];
        for (int i = 0; i <= rows; i++) {
            for (int j = 0; j < round; j++) {
                Vector3f up = new Vector3f(pts[Math.min(rows, i + 1)][j]).sub(pts[Math.max(0, i - 1)][j]);
                Vector3f on = new Vector3f(pts[i][(j + 1) % round]).sub(pts[i][(j + round - 1) % round]);
                Vector3f m = up.cross(on);
                n[i][j] = m.lengthSquared() < 1.0E-16f ? v(0, i * 2 < rows ? -1 : 1, 0) : m.normalize();
                col[i][j] = paint.of(pts[i][j], (float) j / round, (float) i / rows);
            }
        }
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < round; j++) {
                int k = (j + 1) % round;
                float u0 = (float) j / round * across, u1 = (float) (j + 1) / round * across, v0 = (float) i / rows * along, v1 = (float) (i + 1) / rows * along;
                put(c, p, pts[i][j], u0, v0, col[i][j], FULL, n[i][j]);
                put(c, p, pts[i + 1][j], u0, v1, col[i + 1][j], FULL, n[i + 1][j]);
                put(c, p, pts[i + 1][k], u1, v1, col[i + 1][k], FULL, n[i + 1][k]);
                put(c, p, pts[i][k], u1, v0, col[i][k], FULL, n[i][k]);
            }
        }
    }

    private static int metal(int rgb, float worn) {
        return BossMesh.argb(rgb, Mth.clamp(worn, 0, 1));
    }

    /** The metal as its height over what is round it has worn it: from its hollows ({@code k} 0) to its ridges (1). */
    private static int worn(float k) {
        return k < .5f ? metal(BossMesh.mix(DEEP, GREEN, Mth.clamp(k * 2, 0, 1)), .25f + .5f * k) : metal(BossMesh.mix(GREEN, WORN, Mth.clamp(k * 2 - 1, 0, 1)), .3f + .6f * k);
    }

    private static Parts made(boolean plain) {
        int k = plain ? 1 : 0;
        if (MADE[k] == null) {
            Parts out = new Parts();
            // Its metal is modelled the other way round: the great horn is on the side it is swung from
            PoseStack turned = new PoseStack();
            turned.scale(-1, 1, 1);
            grip(out, turned.last(), plain);
            pommel(out, turned.last(), plain);
            guard(out, turned.last(), plain);
            blade(out, Baked.space(), plain);
            MADE[k] = out;
        }
        return MADE[k];
    }

    /** How much of the ridge that winds about the grip is at this point: 0 to 1. */
    private static float wound(float a, float y) {
        float turn = .5f + .5f * Mth.cos(a * Mth.TWO_PI * 2 - y * 74 + 1.6f * bump(y * 21, a * 3, 4));
        return turn * turn * (3 - 2 * turn);
    }

    private static void grip(Parts out, PoseStack.Pose p, boolean plain) {
        float high = GUARD + .02f - GRIP;
        skin(out.metal, p, plain ? 12 : 26, plain ? 32 : 104, (a, t) -> {
            float y = GRIP + high * t, turn = a * Mth.TWO_PI, r = .0185f + .0115f * wound(a, y) + .0030f * bump(Mth.cos(turn) * 3, y * 60, Mth.sin(turn) * 3);
            // Thicker in the middle, spreading out into the guard
            r *= 1 + .14f * Mth.sin(t * Mth.PI) + .35f * BossMesh.ramp(t, .90f, 1);
            return v(Mth.cos(turn) * r, y, Mth.sin(turn) * r * .92f);
        }, (at, a, t) -> {
            float w = wound(a, at.y);
            return w < .22f ? metal(BossMesh.mix(VIOLET, DEEP, w / .22f), .3f) : worn(.18f + .72f * w + .25f * bump(at.x * 90, at.y * 40, at.z * 90));
        }, .4f, .9f);
        // Splinters of it standing off the ridges
        int n = plain ? 9 : 18;
        for (int i = 0; i < n; i++) {
            float t = (i + .5f) / n, y = GRIP + .02f + (high - .05f) * t, a = i * 2.39996f + .4f, len = .014f + .012f * BossMesh.hash(i * 7 + 3), up = i % 3 == 0 ? -.4f : .75f;
            Vector3f way = v(Mth.cos(a), up, Mth.sin(a) * .8f).normalize(), from = v(Mth.cos(a) * .018f, y, Mth.sin(a) * .016f);
            spike(out.metal, p, from, way, len + .012f, .0085f, worn(.72f + .2f * BossMesh.hash(i)), plain);
        }
    }

    /** A flat splinter of metal, three-sided. */
    private static void spike(VertexConsumer c, PoseStack.Pose p, Vector3f from, Vector3f way, float len, float r, int argb, boolean plain) {
        Vector3f[] pts = new Vector3f[plain ? 3 : 5];
        float[] thick = new float[pts.length];
        Vector3f bend = v(way.y * .2f, .25f, -way.x * .2f);
        for (int i = 0; i < pts.length; i++) {
            float t = i / (pts.length - 1f);
            pts[i] = new Vector3f(way).mul(len * t).add(new Vector3f(bend).mul(len * .4f * t * t)).add(from);
            thick[i] = Math.max(.0003f, r * (1 - t) * (1 - .25f * t));
        }
        Baked own = new Baked();
        BoneRender.sweep(own, p, pts, thick, plain ? 4 : 5, FULL, argb);
        own.stretch(GRAIN).draw(c, Baked.space(), 1, WHITE, FULL);
    }

    /** A horn along {@code way}, thickest a third of the way out, ending in a point. */
    private static void horn(VertexConsumer c, PoseStack.Pose p, Vector3f[] way, float r, float fat, boolean plain) {
        int n = plain ? 8 : 22;
        Vector3f[] pts = new Vector3f[n + 1];
        float[] thick = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            float t = (float) i / n, s = t * (way.length - 1);
            int k = Math.min(way.length - 2, (int) s);
            float f = s - k;
            Vector3f a = way[Math.max(0, k - 1)], b = way[k], d = way[k + 1], e = way[Math.min(way.length - 1, k + 2)];
            pts[i] = new Vector3f(b).mul(2).add(new Vector3f(d).sub(a).mul(f)).add(new Vector3f(a).mul(2).sub(new Vector3f(b).mul(5)).add(new Vector3f(d).mul(4)).sub(e).mul(f * f))
                    .add(new Vector3f(b).mul(3).sub(a).sub(new Vector3f(d).mul(3)).add(e).mul(f * f * f)).mul(.5f);
            float swell = 1 + fat * Mth.sin(Math.min(1, t * 1.5f) * Mth.PI);
            thick[i] = Math.max(.0004f, r * swell * (float) Math.pow(1 - t, .62) * (1 + .10f * bump(t * 13, r * 900, 2)));
        }
        Baked round = new Baked();
        BoneRender.sweep(round, p, pts, thick, plain ? 6 : 12, FULL, worn(.80f));
        // Beaten flat: a horn, not a pipe
        PoseStack flat = new PoseStack();
        flat.scale(1, 1, .62f);
        round.stretch(GRAIN).draw(c, flat.last(), 1, WHITE, FULL);
    }

    private static void pommel(Parts out, PoseStack.Pose p, boolean plain) {
        // The socket the crystal stands in
        skin(out.metal, p, plain ? 10 : 22, plain ? 5 : 12, (a, t) -> {
            float turn = a * Mth.TWO_PI, r = .019f + .015f * Mth.sin(Math.min(1, t * 1.25f) * Mth.PI * .62f) + .0035f * bump(Mth.cos(turn) * 2.6f, t * 3, Mth.sin(turn) * 2.6f);
            return v(Mth.cos(turn) * r, GRIP - .032f + .042f * (1 - t) + (t > .9f ? -.004f * Mth.cos(turn * 3) : 0), Mth.sin(turn) * r);
        }, (at, a, t) -> worn(.30f + .55f * t + .4f * bump(at.x * 80, at.y * 80, at.z * 80)), .5f, .3f);
        // Its claw: a great crescent on one side, small prongs round the rest
        horn(out.metal, p, new Vector3f[]{v(-.018f, GRIP - .004f, 0), v(-.040f, GRIP - .018f, .002f), v(-.053f, GRIP - .043f, .002f), v(-.049f, GRIP - .070f, 0), v(-.030f, GRIP - .092f, 0)}, .0105f, .35f, plain);
        horn(out.metal, p, new Vector3f[]{v(.018f, GRIP - .008f, 0), v(.034f, GRIP - .024f, 0), v(.035f, GRIP - .044f, 0), v(.024f, GRIP - .062f, 0)}, .0080f, .2f, plain);
        for (int s = -1; s <= 1; s += 2) {
            spike(out.metal, p, v(.004f * s, GRIP - .020f, .024f * s), v(0, -1, .05f * s).normalize(), .040f, .0085f, worn(.75f), plain);
        }
        // The crystal: long, uneven, cut by no one; the violet of the blade at its root
        float[][] rows = {{GRIP - .018f, .012f}, {GRIP - .036f, .0255f}, {GRIP - .062f, .0275f}, {GRIP - .088f, .017f}, {GRIP - .116f, .0006f}};
        int sides = 6;
        for (int i = 0; i + 1 < rows.length; i++) {
            for (int s = 0; s < sides; s++) {
                Vector3f a = facet(rows, i, s), b = facet(rows, i + 1, s), d = facet(rows, i + 1, s + 1), e = facet(rows, i, s + 1);
                int low = BossMesh.mix(0x0A080E, 0x7A2CA8, i == 0 ? 1 : i == 1 ? .55f : .04f), high = BossMesh.mix(0x0A080E, 0x7A2CA8, i == 0 ? .55f : i == 1 ? .06f : 0);
                // Each facet broken in two, each half flat
                flat(out.stone, p, a, b, d, 0xFF000000 | low, 0xFF000000 | high, 0xFF000000 | high);
                flat(out.stone, p, a, d, e, 0xFF000000 | low, 0xFF000000 | high, 0xFF000000 | low);
            }
        }
        ball(out.glow, p, v(0, GRIP - .044f, 0), .034f, .026f, 10, 7, BossMesh.argb(0x8A30C0, .26f), FULL);
    }

    private static Vector3f facet(float[][] rows, int i, int s) {
        s %= 6;
        float a = (s + .5f * (i % 2)) * Mth.TWO_PI / 6 + .3f * (BossMesh.hash(i * 11 + s * 5) - .5f), r = rows[i][1] * (.80f + .4f * BossMesh.hash(i * 7 + s * 3 + 1));
        return v(Mth.cos(a) * r + .004f * (i - 1), rows[i][0] + (i > 0 && i < rows.length - 1 ? .010f * (BossMesh.hash(i * 5 + s * 13) - .5f) : 0), Mth.sin(a) * r * .8f);
    }

    private static void flat(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, Vector3f d, int ca, int cb, int cd) {
        Vector3f n = new Vector3f(b).sub(a).cross(new Vector3f(d).sub(a));
        if (n.lengthSquared() < 1.0E-16f) {
            return;
        }
        n.normalize();
        if (n.x * (a.x + b.x + d.x) + n.z * (a.z + b.z + d.z) < 0) {
            n.negate();
        }
        put(c, p, a, 0, 0, ca, FULL, n);
        put(c, p, b, 0, 1, cb, FULL, n);
        put(c, p, d, 1, 1, cd, FULL, n);
        put(c, p, d, 1, 1, cd, FULL, n);
    }

    /** How the guard's face lies at ({@code x}, {@code y}): how far out (or, under 0, in), and how deep in a hollow (0 to 1). */
    private static float[] face(float x, float y, boolean front) {
        float out = 0, deep = 0;
        for (float[] h : HOLLOWS[front ? 0 : 1]) {
            float d = Mth.sqrt((x - h[0]) * (x - h[0]) + (y - h[1]) * (y - h[1])) / h[2];
            float in = 1 - BossMesh.ramp(d, .50f, 1);
            out -= 1.25f * h[2] * in;
            float rim = (d - 1.16f) / .22f;
            out += .30f * h[2] * (float) Math.exp(-rim * rim);
            deep = Math.max(deep, in);
        }
        return new float[]{out, deep};
    }

    private static void guard(Parts out, PoseStack.Pose p, boolean plain) {
        skin(out.metal, p, plain ? 34 : 84, plain ? 18 : 52, (a, t) -> {
            float turn = a * Mth.TWO_PI, cx = Mth.cos(turn), cz = Mth.sin(turn), y = MASS_HIGH * t;
            float w = at(MASS, t, 1), d = at(MASS, t, 2), x = cx * w;
            float z = Math.abs(cz) * d + Math.min(1, Math.abs(cz) * 2) * face(x, y, cz > 0)[0];
            float lump = .0085f * bump(cx * 2.6f + 7, t * 6, cz * 2.6f) + .0040f * bump(cx * 7, t * 16, cz * 7 + 3);
            // Open down its middle, towards the blade: there the violet comes out
            float slit = (float) Math.exp(-x * x / (.017f * .017f)) * BossMesh.ramp(t, .47f, .62f);
            z = Mth.lerp(slit, z + lump, .004f);
            // Its lower lip in teeth
            float torn = BossMesh.ramp(t, .86f, 1) * .020f * (.5f + .5f * Mth.cos(turn * 7 + 1)) * (1 - slit);
            return v(x + cx * lump, GUARD + y + torn, Math.signum(cz) * Math.max(.003f, z));
        }, (at, a, t) -> {
            float x = at.x, y = MASS_HIGH * t;
            float[] f = face(x, y, at.z > 0);
            float slit = (float) Math.exp(-x * x / (.021f * .021f)) * BossMesh.ramp(t, .42f, .60f);
            if (f[1] > .45f) {
                return metal(BossMesh.mix(DEEP, 0x050308, Mth.clamp((f[1] - .45f) * 2.4f, 0, 1)), .1f);
            }
            float k = .52f + 26 * f[0] + .55f * bump(x * 46, y * 46, at.z * 46 + 5) - .75f * f[1];
            return slit > .35f ? metal(BossMesh.mix(GREEN, 0xB765E0, Mth.clamp(slit * 1.2f, 0, 1)), .8f) : worn(Mth.clamp(k, 0, 1));
        }, .9f, .5f);
        // Two horns: a great hook, and a small one across from it
        float y = GUARD;
        horn(out.metal, p, new Vector3f[]{v(-.066f, y + .092f, 0), v(-.104f, y + .106f, .004f), v(-.136f, y + .124f, .006f), v(-.150f, y + .152f, .003f), v(-.142f, y + .184f, 0), v(-.110f, y + .214f, -.002f)},
                .0205f, .28f, plain);
        horn(out.metal, p, new Vector3f[]{v(.066f, y + .078f, 0), v(.096f, y + .096f, -.004f), v(.122f, y + .116f, -.004f), v(.137f, y + .144f, 0), v(.142f, y + .176f, .002f)}, .0170f, .15f, plain);
        // Smaller ones where they come out of it, and along the great one's back
        float[][] small = {{-.080f, .080f, -1, -.35f, .040f, .012f}, {-.118f, .108f, -.8f, -.75f, .026f, .008f}, {.074f, .064f, 1, -.45f, .034f, .011f}, {.104f, .096f, .75f, -.7f, .020f, .007f},
                {-.052f, .020f, -.9f, -.5f, .024f, .010f}, {.046f, .018f, .9f, -.6f, .022f, .009f}, {-.048f, .186f, -.35f, 1, .038f, .012f}, {.046f, .182f, .30f, 1, .044f, .012f}, {-.030f, .192f, .1f, 1, .026f, .009f},
                {.030f, .190f, -.1f, 1, .030f, .010f}};
        for (int i = 0; i < small.length; i++) {
            float[] s = small[i];
            for (int side = -1; side <= 1; side += 2) {
                if (i < 6 && side > 0) {
                    continue;
                }
                spike(out.metal, p, v(s[0], y + s[1], i < 6 ? 0 : .020f * side), v(s[2], s[3], 0).normalize(), s[4], s[5], worn(.66f + .3f * BossMesh.hash(i * 3)), plain);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            ball(out.glow, p, v(0, GUARD + .170f, .018f * side), .025f, .058f, 10, 8, BossMesh.argb(0xA040D8, .30f), FULL);
        }
    }

    private static void blade(Parts out, PoseStack.Pose p, boolean plain) {
        int rows = plain ? 34 : 88, round = plain ? 12 : 24;
        for (int layer = 0; layer < 2; layer++) {
            boolean smoke = layer == 1;
            Vector3f[][] pts = new Vector3f[rows + 1][round];
            float[] u = new float[round];
            for (int j = 0; j < round; j++) {
                // Points closer together towards its edges
                u[j] = Mth.cos(j * Mth.TWO_PI / round);
            }
            for (int i = 0; i <= rows; i++) {
                float t = (float) i / rows, l = at(EDGE, t, 1), r = at(EDGE, t, 2), y = Mth.lerp(t, SHOULDER, POINT);
                float thick = .0155f * Math.min(1, (l + r) / .11f) * (1 - .35f * t);
                for (int j = 0; j < round; j++) {
                    float s = Mth.sin(j * Mth.TWO_PI / round), x = u[j] * (u[j] < 0 ? l : r);
                    // A lens, a ridge down its middle; round it, the smoke, wider and rounder
                    pts[i][j] = smoke ? v(x * 1.34f + Math.signum(u[j]) * .012f * (1 - t), Mth.lerp(t, SHOULDER + .03f, POINT + .035f), s * (.007f + 1.05f * thick))
                            : v(x, y, Math.signum(s) * thick * (float) Math.pow(Math.max(0, 1 - Math.abs(u[j])), .85));
                }
            }
            VertexConsumer c = smoke ? out.smoke : out.blade;
            int argb = smoke ? 0xF0FFFFFF : 0xFF00FFFF;
            Vector3f[][] n = new Vector3f[rows + 1][round];
            for (int i = 0; i <= rows; i++) {
                for (int j = 0; j < round; j++) {
                    Vector3f up = new Vector3f(pts[Math.min(rows, i + 1)][j]).sub(pts[Math.max(0, i - 1)][j]);
                    Vector3f m = up.cross(new Vector3f(pts[i][(j + 1) % round]).sub(pts[i][(j + round - 1) % round]));
                    n[i][j] = m.lengthSquared() < 1.0E-16f ? v(0, 1, 0) : m.normalize();
                }
            }
            for (int i = 0; i < rows; i++) {
                for (int j = 0; j < round; j++) {
                    int k = (j + 1) % round;
                    float v0 = (float) i / rows, v1 = (float) (i + 1) / rows, a = u[j] * .5f + .5f, b = u[k] * .5f + .5f;
                    put(c, p, pts[i][j], a, v0, argb, FULL, n[i][j]);
                    put(c, p, pts[i + 1][j], a, v1, argb, FULL, n[i + 1][j]);
                    put(c, p, pts[i + 1][k], b, v1, argb, FULL, n[i + 1][k]);
                    put(c, p, pts[i][k], b, v0, argb, FULL, n[i][k]);
                }
            }
        }
    }

    // ---------------------------------------------------------------- how it is drawn

    private static Item item;

    /** What draws it as an item. */
    public static BlockEntityWithoutLevelRenderer item() {
        if (item == null) {
            item = new Item();
        }
        return item;
    }

    /** In hand, in a slot, on the ground: along the diagonal, as every sword's picture is, so that it is held as they are. */
    private static final class Item extends BlockEntityWithoutLevelRenderer {
        private Item() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack ps, MultiBufferSource out, int light, int overlay) {
            boolean first = context.firstPerson(), held = first || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
            // Held: by its grip under the guard. Else: the whole of it within the slot
            float at = held ? .19f : .222f, size = held ? 1.10f : .60f;
            ps.pushPose();
            ps.translate(at, at, .5f);
            ps.mulPose(Axis.ZP.rotationDegrees(-45));
            ps.scale(size, size, size);
            SceneBuffers buffer = SceneBuffers.begin();
            draw(ps, buffer, light, (Util.getMillis() % 3_600_000L) / 50f, !first, !held);
            buffer.flush(out);
            ps.popPose();
        }
    }

    /** The whole of it. {@code plain}: seen from afar, or in another's hand. {@code still}: in a slot, nothing rises off it. */
    public static void draw(PoseStack ps, MultiBufferSource buffer, int light, float time, boolean plain, boolean still) {
        PoseStack.Pose p = ps.last();
        Parts m = made(plain);
        int lit = atLeast(light, 6);
        m.metal.draw(buffer.getBuffer(ForgedLook.of(Stuff.METAL)), p, 1, WHITE, lit);
        m.stone.draw(buffer.getBuffer(ForgedLook.of(Stuff.JET)), p, 1, WHITE, lit);
        m.blade.draw(AbyssalLook.blade(buffer), p, 1, WHITE, FULL);
        m.smoke.draw(AbyssalLook.smoke(buffer), p, 1, WHITE, FULL);
        VertexConsumer glow = buffer.getBuffer(ForgedLook.of(Stuff.GLOW));
        float beat = .82f + .18f * Mth.sin(time * .085f);
        m.glow.draw(glow, p, 1, 0xFF000000 | BossMesh.glow(0xFFFFFF, beat) & 0xFFFFFF, FULL);
        if (still) {
            return;
        }
        // Sparks of the violet drawn off its edges, towards the point
        for (int i = 0; i < (plain ? 7 : 16); i++) {
            float t = RenderHelper.rem(time * (.007f + .006f * BossMesh.hash(i * 3)) + BossMesh.hash(i), 1), y = Mth.lerp(BossMesh.hash(i * 5 + 1) * .55f + t * .42f, SHOULDER + .05f, POINT);
            float side = i % 2 == 0 ? 1 : -1, x = side * (.070f + .075f * t) + .012f * Mth.sin(time * .11f + i * 2), size = (.0026f + .0034f * BossMesh.hash(i * 7)) * Mth.sin(t * Mth.PI);
            ball(glow, p, v(x, y, .03f * Mth.sin(i * 1.9f + t * 2)), size, size * 1.7f, 6, 4, BossMesh.argb(0xC46CFF, .95f), FULL);
        }
    }
}
