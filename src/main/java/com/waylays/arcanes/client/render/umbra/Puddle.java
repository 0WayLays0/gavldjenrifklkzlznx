package com.waylays.arcanes.client.render.umbra;

import com.waylays.arcanes.client.render.BoneRender;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.boss.BossMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** A shadow with no one to cast it, on the ground (Shadow Pool, Possession, Harrow's way): the spill itself, what comes up out of it, and what it leaves. */
final class Puddle {
    /** How many points the rim of a blot has. */
    static final int RIM = 11;
    private static final int FULL = HollowArt.FULL;

    private Puddle() {}

    /** Two directions in the plane that faces {@code up}. */
    static Vector3f[] plane(Vector3f up) {
        Vector3f u = Math.abs(up.y) > .9f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0).cross(up).normalize();
        return new Vector3f[]{u, new Vector3f(up).cross(u)};
    }

    /** How far out the rim of a blot is at each of its points, if nothing is in its way. */
    static float reach(int seed, int i) {
        return .30f + .34f * BossMesh.hash(seed * 3 + i * 7) + (i % 3 == 0 ? .16f * BossMesh.hash(seed + i) : 0);
    }

    /** One blot of what it left, on the plane that faces {@code up}, its rim {@code rim} out; {@code k} (0 to 1) of it still there. */
    static void blot(PoseStack ps, MultiBufferSource b, Vector3f at, Vector3f up, float[] rim, float k, int seed) {
        if (k < .03f) {
            return;
        }
        Vector3f[] flat = plane(up), p = new Vector3f[RIM];
        Vector3f mid = new Vector3f(up).mul(.016f + .010f * BossMesh.hash(seed)).add(at);
        for (int i = 0; i < RIM; i++) {
            float a = i * Mth.TWO_PI / RIM, r = rim[i] * k;
            p[i] = new Vector3f(flat[0]).mul(Mth.cos(a) * r).add(new Vector3f(flat[1]).mul(Mth.sin(a) * r)).add(mid);
        }
        VertexConsumer c = Dark.plain(b);
        for (int i = 0; i < RIM; i++) {
            BossMesh.quad2(c, ps.last(), mid, p[i], p[(i + 1) % RIM], mid, 0, 0, 1, 0, 1, 1, 0, 1, Dark.BLACK, Dark.BLACK, FULL);
        }
    }

    /**
     * The spill, {@code r} wide, going {@code way} (flat; how fast is its length, 0 to 1): round and slowly lapping when it is still,
     * drawn out behind it when it runs, long thin fingers of it reaching on ahead and to the sides.
     */
    static void spill(PoseStack ps, MultiBufferSource b, Vector3f at, Vector3f up, Vector3f way, float r, float age, int seed) {
        if (r < .03f) {
            return;
        }
        float fast = Math.min(1, way.length());
        Vector3f on = fast < .02f ? plane(up)[0] : new Vector3f(way).normalize(), side = new Vector3f(up).cross(on).normalize();
        Vector3f mid = new Vector3f(up).mul(.034f).add(at);
        int n = 64;
        Vector3f[] p = new Vector3f[n];
        for (int i = 0; i < n; i++) {
            float a = i * Mth.TWO_PI / n, c = Mth.cos(a), s = Mth.sin(a);
            float finger = (float) Math.pow(Math.max(0, Mth.sin(a * 4.5f + seed + .5f * Mth.sin(age * .05f))), 7) * (.55f + .35f * Mth.sin(age * .13f + i / 9 * 2.1f));
            float w = r * (.86f + .07f * Mth.sin(a * 3 + age * .11f + seed) + .05f * Mth.sin(a * 7 - age * .17f) + finger * (.55f + .5f * fast * Math.max(0, c)));
            // Behind, it is drawn out
            float back = c < 0 ? 1 + 1.9f * fast * -c : 1 + .25f * fast * c;
            p[i] = new Vector3f(on).mul(c * w * back).add(new Vector3f(side).mul(s * w * (1 - .28f * fast))).add(mid);
        }
        VertexConsumer v = Dark.plain(b);
        for (int i = 0; i < n; i++) {
            BossMesh.quad2(v, ps.last(), mid, p[i], p[(i + 1) % n], mid, 0, 0, 1, 0, 1, 1, 0, 1, Dark.BLACK, Dark.BLACK, FULL);
        }
    }

    /** Rings running out over it, thin and cold, as over still water: {@code since} the last. */
    static void ripple(PoseStack ps, MultiBufferSource lights, Vector3f at, Vector3f up, float r, float age, float k) {
        Vector3f[] flat = plane(up);
        for (int i = 0; i < 2; i++) {
            float t = (age * .022f + i * .5f) % 1;
            HollowArt.ring(ps, lights, new Vector3f(up).mul(.040f).add(at), flat[0], flat[1], r * (.15f + .70f * t), .018f, .34f * k * Mth.sin(t * Mth.PI));
        }
    }

    /** What it drags behind it as it runs, {@code flow} (0 to 1) fast: long thin tatters of it, swaying. */
    static void tatters(PoseStack ps, MultiBufferSource b, Vector3f at, Vector3f up, Vector3f way, float r, float flow, float age, int seed) {
        if (flow < .08f || r < .05f) {
            return;
        }
        Vector3f side = new Vector3f(up).cross(way).normalize();
        VertexConsumer c = Dark.plain(b);
        int n = 12;
        for (int k = 0; k < 7; k++) {
            float h = BossMesh.hash(seed + k * 13), root = (k - 3) * .21f * r, len = r * (1.5f + 1.7f * h) * flow, wide = r * (.10f + .07f * BossMesh.hash(seed + k * 7));
            Vector3f l0 = null, r0 = null;
            for (int i = 0; i <= n; i++) {
                float t = (float) i / n, sway = .24f * r * t * Mth.sin(t * 5 - age * .55f + k * 1.9f);
                Vector3f p = new Vector3f(way).mul(-.25f * r - len * t).add(new Vector3f(side).mul(root * (1 + .5f * t) + sway)).add(new Vector3f(up).mul(.030f)).add(at), s = new Vector3f(side).mul(wide * (1 - t) * (1 - .3f * t));
                Vector3f l1 = new Vector3f(p).add(s), r1 = new Vector3f(p).sub(s);
                if (l0 != null) {
                    BossMesh.quad2(c, ps.last(), l0, r0, r1, l1, 0, 0, 1, 0, 1, 1, 0, 1, Dark.BLACK, Dark.BLACK, FULL);
                }
                l0 = l1;
                r0 = r1;
            }
        }
    }

    /** It is never quite flat: at its rim, small points of it rise, lean over as if a wind blew from the front, and sink again. */
    static void licks(PoseStack ps, MultiBufferSource b, Vector3f at, Vector3f up, Vector3f way, float r, float flow, float age, int seed) {
        if (r < .1f) {
            return;
        }
        Vector3f side = new Vector3f(up).cross(way).normalize();
        VertexConsumer c = Dark.plain(b);
        for (int i = 0; i < 18; i++) {
            float t = (age * (.020f + .016f * BossMesh.hash(seed + i * 3)) + BossMesh.hash(seed + i * 7)) % 1, turn = i * 2.39996f + .6f * Mth.floor(age * .02f), high = r * (.14f + .34f * BossMesh.hash(seed + i * 11)) * Mth.sin(t * Mth.PI);
            float ca = Mth.cos(turn), sa = Mth.sin(turn), far = r * (.55f + .30f * BossMesh.hash(seed + i * 5));
            Vector3f d = new Vector3f(way).mul(ca).add(new Vector3f(side).mul(sa)), root = new Vector3f(d).mul(far).add(at);
            Vector3f lean = new Vector3f(d).mul(.35f).sub(new Vector3f(way).mul(1.1f * flow));
            BossMesh.horn(c, ps.last(), root, new Vector3f(up).add(new Vector3f(lean).mul(.4f)).normalize(), lean.mul(.8f), high, r * .055f, 5, 5, Dark.TENDRIL, Dark.BLACK, FULL);
        }
    }

    /**
     * Ribbons of black up round someone {@code wide} and {@code tall} whose feet are at {@code at}: {@code up} (0 to 1) how far they have
     * climbed, {@code gone} (0 to 1) how far they have let go again, from the ground up.
     */
    static void ribbons(PoseStack ps, MultiBufferSource b, Vector3f at, float wide, float tall, float up, float gone, float age, int seed) {
        if (up < .03f || gone > .97f) {
            return;
        }
        VertexConsumer c = Dark.plain(b);
        int n = 26;
        for (int k = 0; k < 9; k++) {
            float h = BossMesh.hash(seed + k * 17), from = k * Mth.TWO_PI / 9 + h, round = (k % 2 == 0 ? 1 : -1) * (3.6f + 2.4f * h), top = (.72f + .42f * BossMesh.hash(seed + k * 5)) * up;
            Vector3f[] pts = new Vector3f[n + 1];
            float[] thick = new float[n + 1];
            for (int i = 0; i <= n; i++) {
                float q = Mth.lerp((float) i / n, gone, 1), a = from + round * q + .10f * age * (k % 2 == 0 ? 1 : -1), low = (1 - q) * (1 - q);
                float r = wide * .5f + .10f + .75f * low + .05f * Mth.sin(age * .4f + k + q * 7);
                pts[i] = new Vector3f(Mth.cos(a) * r, tall * top * q, Mth.sin(a) * r).add(at);
                thick[i] = (.010f + .040f * (.6f + .7f * h) * Mth.sin(Math.min(1, (float) i / n * 1.1f + .08f) * Mth.PI)) * (1 - .4f * gone) * Math.min(1, tall / 1.6f);
            }
            BoneRender.sweep(c, ps.last(), pts, thick, 5, FULL, Dark.TENDRIL);
        }
    }

    /**
     * A crown of great splinters driven up out of the ground round {@code at}, {@code since} it was struck: a ring of them after another, leaning
     * out, {@code r} to {@code 1.7 r} from its middle and up to {@code tall}; they sink again before {@code end}. Whoever looks from among
     * them, from {@code eye}, has none before their eyes.
     */
    static void crown(PoseStack ps, MultiBufferSource b, Vector3f eye, Vector3f at, float since, float end, int n, float r, float tall, int seed) {
        VertexConsumer c = Dark.plain(b);
        for (int i = 0; i < n; i++) {
            float h = BossMesh.hash(seed + i * 7), a = i * Mth.TWO_PI / n + .35f * (BossMesh.hash(seed + i * 3) - .5f), far = r * (i % 2 == 0 ? 1 : 1.35f + .35f * h);
            float out = BossMesh.ramp(since, i % 2 == 0 ? 0 : 1.5f, i % 2 == 0 ? 2.5f : 4.5f) * (1 - BossMesh.ramp(since, end - 16 - 10 * h, end - 2)), high = tall * (i % 2 == 0 ? .55f + .3f * h : .75f + .5f * h) * out;
            Vector3f d = new Vector3f(Mth.cos(a), 0, Mth.sin(a)), up = new Vector3f(d).mul(.55f + .35f * h).add(0, 1, 0).normalize(), root = new Vector3f(d).mul(far).add(at).add(0, -.12f, 0);
            high *= BossMesh.ramp(new Vector3f(up).mul(high * .5f).add(root).distance(eye), 1.6f, 3.4f);
            if (high < .05f) {
                continue;
            }
            BossMesh.horn(c, ps.last(), root, up, new Vector3f(d).mul(-.22f), high, high * .085f + .03f, 5, 5, Dark.look(.45f, 0, 0, 1), Dark.BLACK, FULL);
            // Smaller ones at its foot
            for (int k = -1; k <= 1; k += 2) {
                Vector3f by = new Vector3f(-d.z, 0, d.x).mul(k * (.16f + .10f * h));
                BossMesh.horn(c, ps.last(), new Vector3f(root).add(by), new Vector3f(up).add(new Vector3f(by).mul(1.6f)).normalize(), new Vector3f(), high * (.30f + .22f * BossMesh.hash(seed + i * 11 + k)), high * .05f + .02f, 4, 2, Dark.BLACK, Dark.BLACK, FULL);
            }
        }
    }
}
