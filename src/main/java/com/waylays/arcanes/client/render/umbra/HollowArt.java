package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.List;

/**
 * The hollow's shapes: hard edges, an absolute black, no smoke: a cloak, flecks, a slab, needles, a hole in the sky, a disc,
 * a ray, a cut. Nothing but geometry; what they do and when is HollowSceneRenderer's to say.
 */
final class HollowArt {
    static final int FULL = 0xF000F0, COLD = 0xDDE6F4;
    private static final Vector3f X = new Vector3f(1, 0, 0), Z = new Vector3f(0, 0, 1);

    private HollowArt() {}

    static float hash(int seed) {
        return BossMesh.hash(seed);
    }

    static float ramp(float x, float a, float b) {
        return BossMesh.ramp(x, a, b);
    }

    private static Vector3f v(double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z);
    }

    // ---------------------------------------------------------------- flecks

    /** Flecks of black going up round (0, y, 0), within {@code r}, up to {@code h} over it: splinters, each hard, none alike. */
    static void flecks(PoseStack ps, MultiBufferSource b, int n, float r, float y, float h, float size, float age, float speed, int seed, float k) {
        if (k <= .01f) {
            return;
        }
        VertexConsumer c = Dark.plain(b);
        for (int i = 0; i < n; i++) {
            int s = seed + i * 31;
            float t = (age * speed * (.6f + .8f * hash(s)) + hash(s + 1)) % 1, a = hash(s + 2) * Mth.TWO_PI + t * (hash(s + 3) - .3f) * 2, rr = r * (.35f + .75f * Mth.sqrt(hash(s + 4))) * (1 + .35f * t);
            splinter(c, ps.last(), v(Mth.cos(a) * rr, y + t * h, Mth.sin(a) * rr), size * (.20f + 1.0f * hash(s + 5) * hash(s + 5) * hash(s + 5)) * Mth.sin(t * Mth.PI) * k, age * .05f, s);
        }
    }

    /** One of them, about {@code size} long, tumbling. */
    static void splinter(VertexConsumer c, PoseStack.Pose p, Vector3f at, float size, float turn, int seed) {
        if (size < .004f) {
            return;
        }
        float a = hash(seed + 7) * 6.28f + turn * (hash(seed + 8) * 2 - 1) * 3, e = (hash(seed + 9) - .5f) * 2.4f + turn;
        Vector3f d = v(Mth.cos(a) * Mth.cos(e), Mth.sin(e), Mth.sin(a) * Mth.cos(e));
        BossMesh.horn(c, p, at, d, new Vector3f(), size, size * (.16f + .2f * hash(seed + 10)), 3, 1, Dark.BLACK, Dark.BLACK, FULL);
    }

    // ---------------------------------------------------------------- ink

    /**
     * The ink that comes off one who is hollow, as ink does in water: great thin sheets of it, slowly turning, rising from their
     * feet past their shoulders, on both sides and behind; {@code size} of a man, {@code k} (0 to 1) of it.
     */
    static void ink(PoseStack ps, MultiBufferSource b, WaterMesh.View view, float size, float age, float k, int seed) {
        if (k < .02f) {
            return;
        }
        VertexConsumer c = Dark.smoke(b);
        Vector3f to = new Vector3f(view.eye()).mul(1, 0, 1);
        to = to.lengthSquared() < 1.0E-4f ? new Vector3f(0, 0, 1) : to.normalize();
        Vector3f side = new Vector3f(to.z, 0, -to.x);
        for (int i = 0; i < 15; i++) {
            int s = seed * 31 + i * 17;
            float t = (age * .0045f * (.7f + .6f * hash(s)) + hash(s + 1)) % 1, way = i % 2 == 0 ? 1 : -1;
            // Out from behind them, as they are seen
            float out = way * (.34f + .36f * hash(s + 2) + .30f * Mth.sin(t * Mth.PI)), high = -.10f + 2.05f * t, near = -.28f - .25f * hash(s + 3);
            Vector3f at = new Vector3f(side).mul(out * size).add(new Vector3f(to).mul(near * size)).add(0, high * size, 0);
            float big = (1.05f + .75f * hash(s + 4)) * (.75f + .5f * t) * size;
            RitualMesh.billboard(c, ps, view, at, big, hash(s + 5) * 6.28f + way * t * .9f, -1, Dark.puff(s, k * .62f * Mth.sin(Math.min(1, t * 1.15f) * Mth.PI), 0), FULL);
        }
    }

    // ---------------------------------------------------------------- Monolith

    /** A line of light on an edge. */
    static void edge(PoseStack ps, MultiBufferSource lights, WaterMesh.View view, Vector3f a, Vector3f b, float wide, float k) {
        if (k > .01f) {
            RitualMesh.shaft(BossMesh.light(lights, VoidBody.WHITE), ps.last(), view.eye(), a, b, wide, BossMesh.glow(COLD, k), FULL);
        }
    }

    /**
     * The slab: {@code w}, {@code h}, {@code t} its measures, standing on the origin and facing +Z in the pose given; {@code lit}
     * the hairline of light down its edges.
     */
    static void slab(PoseStack ps, MultiBufferSource b, MultiBufferSource lights, WaterMesh.View view, float w, float h, float t, float lit) {
        float x = w * .5f, z = t * .5f;
        BossMesh.box(Dark.plain(b), ps.last(), v(0, h * .5f, 0), v(x, 0, 0), v(0, h * .5f, 0), v(0, 0, z), Dark.BLACK, FULL);
        float in = .012f;
        for (int s = 0; s < 4; s++) {
            float ex = ((s & 1) == 0 ? -1 : 1) * (x + in), ez = (s < 2 ? -1 : 1) * (z + in);
            edge(ps, lights, view, v(ex, 0, ez), v(ex, h, ez), .035f, lit * (s == 1 || s == 2 ? .8f : .35f));
        }
        for (int s = -1; s <= 1; s += 2) {
            edge(ps, lights, view, v(-x, h + in, s * (z + in)), v(x, h + in, s * (z + in)), .035f, lit * .7f);
            edge(ps, lights, view, v(s * (x + in), h + in, -z), v(s * (x + in), h + in, z), .035f, lit * .5f);
        }
    }

    /** A line on the ground, {@code wide} across, through {@code pts} (each lifted a hair along {@code up}), black. A point left out (null) breaks it. */
    static void line(PoseStack ps, MultiBufferSource b, List<Vector3f> pts, List<Vector3f> up, float wide, float k) {
        VertexConsumer c = Dark.plain(b);
        for (int i = 0; i + 1 < pts.size(); i++) {
            Vector3f p0 = pts.get(i), p1 = pts.get(i + 1);
            if (p0 == null || p1 == null || p0.distanceSquared(p1) > 3) {
                continue;
            }
            Vector3f n0 = up.get(i), d = new Vector3f(p1).sub(p0), s = new Vector3f(d).cross(n0);
            if (s.lengthSquared() < 1.0E-8f) {
                continue;
            }
            // As wide as chance would have it, never gone; thinner as it heals
            s.normalize(wide * .5f * k * (.6f + .8f * hash(i * 13 + pts.size())));
            Vector3f l0 = new Vector3f(n0).mul(.018f), l1 = new Vector3f(up.get(i + 1)).mul(.018f);
            BossMesh.quad2(c, ps.last(), new Vector3f(p0).add(s).add(l0), new Vector3f(p0).sub(s).add(l0), new Vector3f(p1).sub(s).add(l1), new Vector3f(p1).add(s).add(l1),
                    0, 0, 1, 0, 1, 1, 0, 1, Dark.BLACK, Dark.BLACK, FULL);
        }
    }

    // ---------------------------------------------------------------- Black Rain

    /** A round hole of nothing at {@code at}, in the plane of {@code u} and {@code w}, and the thin light at its rim. */
    static void hole(PoseStack ps, MultiBufferSource b, MultiBufferSource lights, Vector3f at, Vector3f u, Vector3f w, float r, float rim, float lit) {
        if (r < .01f) {
            return;
        }
        BossMesh.annulus(Dark.plain(b), ps.last(), at, u, w, 0, r, 72, 1, 0, 0, Dark.BLACK, Dark.BLACK, FULL, true);
        ring(ps, lights, at, u, w, r, rim, lit);
    }

    /** A ring of thin cold light, brighter to one side. */
    static void ring(PoseStack ps, MultiBufferSource lights, Vector3f at, Vector3f u, Vector3f w, float r, float wide, float k) {
        if (k > .01f) {
            int c = BossMesh.glow(COLD, k);
            BossMesh.annulus(BossMesh.light(lights, VoidBody.WHITE), ps.last(), at, u, w, r - wide * .3f, r + wide * .7f, 72, 5, 0, 0, c, c, FULL, true);
        }
    }

    /** A needle of black whose point is at {@code foot}, {@code tall}, leaning a little ({@code seed}), {@code thick}. */
    static void needle(PoseStack ps, MultiBufferSource b, Vector3f foot, float tall, float thick, int seed) {
        if (tall < .02f) {
            return;
        }
        VertexConsumer c = Dark.plain(b);
        Vector3f d = v((hash(seed) - .5f) * .16f, 1, (hash(seed + 1) - .5f) * .16f).normalize(), waist = new Vector3f(d).mul(tall * .3f).add(foot);
        BossMesh.horn(c, ps.last(), waist, d, new Vector3f(), tall * .7f, thick, 4, 1, Dark.TENDRIL, Dark.BLACK, FULL);
        BossMesh.horn(c, ps.last(), waist, new Vector3f(d).negate(), new Vector3f(), tall * .3f, thick, 4, 1, Dark.TENDRIL, Dark.BLACK, FULL);
    }

    // ---------------------------------------------------------------- Black Halo

    /**
     * A black sun round {@code at} in the plane of {@code u} and {@code w}: a disc {@code r} across its middle, a gap, a ring,
     * and its rays, long and short by turns, turned by {@code turn}; {@code out} (0 to 1): how far they are out.
     */
    static void sun(PoseStack ps, MultiBufferSource b, MultiBufferSource lights, Vector3f at, Vector3f u, Vector3f w, float r, float turn, float out, float lit) {
        if (r < .02f) {
            return;
        }
        VertexConsumer c = Dark.plain(b);
        hole(ps, b, lights, at, u, w, r * .80f, r * .022f, lit);
        BossMesh.annulus(c, ps.last(), at, u, w, r * .90f, r, 72, 1, 0, 0, Dark.BLACK, Dark.BLACK, FULL, true);
        Vector3f n = new Vector3f(u).cross(w).normalize();
        int rays = 24;
        for (int i = 0; i < rays; i++) {
            float a = i * Mth.TWO_PI / rays + turn, len = r * (i % 6 == 0 ? 1.05f : i % 2 == 0 ? .52f : .24f) * out, half = r * (i % 2 == 0 ? .060f : .040f);
            Vector3f d = new Vector3f(u).mul(Mth.cos(a)).add(new Vector3f(w).mul(Mth.sin(a))), s = new Vector3f(n).cross(d).mul(half);
            Vector3f root = new Vector3f(d).mul(r * .95f).add(at), waist = new Vector3f(d).mul(r + len * .22f).add(at), tip = new Vector3f(d).mul(r + len).add(at);
            BossMesh.quad2(c, ps.last(), root, new Vector3f(waist).add(s), tip, new Vector3f(waist).sub(s), 0, 0, 1, 0, 1, 1, 0, 1, Dark.BLACK, Dark.BLACK, FULL);
        }
        ring(ps, lights, new Vector3f(n).mul(.004f).add(at), u, w, r * 1.005f, r * .016f, lit * .55f);
    }

    // ---------------------------------------------------------------- Total Eclipse

    /**
     * The sun put out: round {@code at} in the plane of {@code u} and {@code w}, a disc of nothing {@code r} across its middle, a
     * thread of white all round it, and its crown: long thin veils of cold light, slowly turning. {@code k}: how bright.
     */
    static void eclipse(PoseStack ps, MultiBufferSource b, MultiBufferSource lights, Vector3f at, Vector3f u, Vector3f w, float r, float age, float k) {
        VertexConsumer c = BossMesh.light(lights, VoidBody.WHITE);
        int none = 0xFF000000;
        crown(c, ps, at, u, w, r * .97f, r * 1.75f, BossMesh.glow(0x9FB4D8, .30f * k), none);
        crown(c, ps, at, u, w, r * .97f, r * 1.22f, BossMesh.glow(0xC8D8F4, .55f * k), none);
        crown(c, ps, at, u, w, r * .985f, r * 1.045f, BossMesh.glow(0xFFFFFF, k), BossMesh.glow(0xE8F0FF, .4f * k));
        for (int i = 0; i < 46; i++) {
            float a = i * 2.39996f + age * .0011f * (i % 2 == 0 ? 1 : -1), h = hash(i * 7), len = r * (.35f + 2.1f * h * h * h + .25f * hash(i * 3)) * (1 + .10f * Mth.sin(age * .03f + i * 2)), half = r * (.05f + .11f * hash(i * 5));
            Vector3f d = new Vector3f(u).mul(Mth.cos(a)).add(new Vector3f(w).mul(Mth.sin(a))), s = new Vector3f(u).mul(-Mth.sin(a)).add(new Vector3f(w).mul(Mth.cos(a)));
            Vector3f root = new Vector3f(d).mul(r * .99f).add(at), tip = new Vector3f(d).mul(r + len).add(new Vector3f(s).mul(len * .16f * (hash(i * 11) - .5f))).add(at);
            int lit = BossMesh.glow(0xB8CCF0, k * (.13f + .20f * hash(i * 13)));
            BossMesh.quad2(c, ps.last(), new Vector3f(root).sub(new Vector3f(s).mul(half)), new Vector3f(root).add(new Vector3f(s).mul(half)), tip, tip, 0, 0, 1, 0, 1, 1, 0, 1, lit, none, FULL);
        }
        BossMesh.annulus(Dark.plain(b), ps.last(), at, u, w, 0, r, 96, 1, 0, 0, Dark.BLACK, Dark.BLACK, FULL, true);
    }

    /** Light from {@code r0} out to {@code r1}, one colour to the other. */
    private static void crown(VertexConsumer c, PoseStack ps, Vector3f at, Vector3f u, Vector3f w, float r0, float r1, int in, int out) {
        BossMesh.annulus(c, ps.last(), at, u, w, r0, r1, 96, 1, 0, 0, in, out, FULL, true);
    }

    // ---------------------------------------------------------------- Swallowed Light

    /** A straight line of black from {@code a} to {@code e}, {@code r} thick; rings of it run along it. */
    static void ray(PoseStack ps, MultiBufferSource b, MultiBufferSource lights, WaterMesh.View view, Vector3f a, Vector3f e, float r, float age, float lit) {
        Vector3f d = new Vector3f(e).sub(a);
        float len = d.length();
        if (len < .05f || r < .004f) {
            return;
        }
        d.div(len);
        Vector3f s1 = BossMesh.across(d), s2 = new Vector3f(d).cross(s1);
        VertexConsumer c = Dark.plain(b);
        int round = 20, look = Dark.BLACK;
        Vector3f p0 = new Vector3f(), p1 = new Vector3f();
        for (int i = 0; i < round; i++) {
            float a0 = i * Mth.TWO_PI / round, a1 = (i + 1) * Mth.TWO_PI / round;
            p0.set(s1).mul(Mth.cos(a0)).add(new Vector3f(s2).mul(Mth.sin(a0)));
            p1.set(s1).mul(Mth.cos(a1)).add(new Vector3f(s2).mul(Mth.sin(a1)));
            BossMesh.quad(c, ps.last(), new Vector3f(p0).mul(r).add(a), new Vector3f(p1).mul(r).add(a), new Vector3f(p1).mul(r).add(e), new Vector3f(p0).mul(r).add(e),
                    0, 0, 1, 0, 1, 1, 0, 1, look, look, FULL, new Vector3f(p0).add(p1).normalize());
        }
        for (int i = 0; i < 5; i++) {
            float t = (i + .4f) / 5, wide = r * (1.6f + age * .32f * (.6f + .5f * hash(i * 7)));
            Vector3f at = new Vector3f(d).mul(len * t * Math.min(1, .3f + age * .25f)).add(a);
            BossMesh.annulus(c, ps.last(), at, s1, s2, wide, wide + r * .5f * Math.max(0, 1 - age / 11), 40, 1, 0, 0, Dark.BLACK, Dark.BLACK, FULL, true);
        }
        // The light of the world, parted: a hairline each side of it
        Vector3f to = new Vector3f(view.eye()).sub(a), side = new Vector3f(d).cross(to);
        if (side.lengthSquared() > 1.0E-4f) {
            side.normalize(r * 1.06f);
            edge(ps, lights, view, new Vector3f(a).add(side), new Vector3f(e).add(side), .03f, lit);
            edge(ps, lights, view, new Vector3f(a).sub(side), new Vector3f(e).sub(side), .03f, lit);
        }
    }

    // ---------------------------------------------------------------- Severance

    /**
     * The cut itself, seen by those it is not drawn at: a crescent of black in the plane of {@code way} and {@code side}, round
     * the origin, {@code far} out, open {@code wide} each way, drawn from one end to the other by {@code drawn}, and closing
     * to nothing by {@code gone}.
     */
    static void crescent(PoseStack ps, MultiBufferSource b, MultiBufferSource lights, WaterMesh.View view, Vector3f way, Vector3f side, float far, float wide, float drawn, float gone) {
        int n = 48, on = Math.round(n * drawn);
        if (on < 1 || gone >= 1) {
            return;
        }
        VertexConsumer c = Dark.plain(b);
        Vector3f[] out = new Vector3f[on + 1], in = new Vector3f[on + 1];
        for (int i = 0; i <= on; i++) {
            float q = (float) i / n * 2 - 1, a = q * wide, body = 1 - q * q, r0 = Mth.lerp(gone, far * (1 - .62f * body), far * .995f);
            Vector3f d = new Vector3f(way).mul(Mth.cos(a)).add(new Vector3f(side).mul(Mth.sin(a)));
            out[i] = new Vector3f(d).mul(far);
            in[i] = new Vector3f(d).mul(r0);
        }
        for (int i = 0; i < on; i++) {
            BossMesh.quad2(c, ps.last(), in[i], in[i + 1], out[i + 1], out[i], 0, 0, 1, 0, 1, 1, 0, 1, Dark.BLACK, Dark.BLACK, FULL);
        }
        int[] lit = new int[on + 1];
        for (int i = 0; i <= on; i++) {
            lit[i] = BossMesh.glow(COLD, .8f * (1 - gone) * (.25f + .75f * i / on));
        }
        RitualMesh.thread(BossMesh.light(lights, VoidBody.WHITE), ps.last(), view.eye(), out, .05f, lit, FULL);
    }

    /** A disc lying in the plane that faces {@code n}: two directions in it. */
    static Vector3f[] plane(Vector3f n) {
        Vector3f u = BossMesh.across(new Vector3f(n));
        return new Vector3f[]{u, new Vector3f(n).cross(u)};
    }

    /** Flat on the ground: two directions in it. */
    static Vector3f[] flat() {
        return new Vector3f[]{new Vector3f(X), new Vector3f(Z)};
    }
}
