package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.boss.BossMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** A shadow with no one to cast it, on the ground (Shadow Pool, Possession, Harrow's way): the spill itself, and what it leaves. */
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
}
