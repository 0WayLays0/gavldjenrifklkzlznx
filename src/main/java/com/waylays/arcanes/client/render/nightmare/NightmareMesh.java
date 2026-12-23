package com.waylays.arcanes.client.render.nightmare;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.nightmare.NightmareLook.Stuff;
import com.waylays.arcanes.client.render.umbra.Dark;
import com.waylays.arcanes.client.render.umbra.VoidBody;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import static com.waylays.arcanes.client.render.nightmare.NightmareLook.look;

/** The shapes Nightmare is made of: eyes, blades of blood and their ribbons, strokes of light, bells, dreamt walls. */
final class NightmareMesh {
    static final int FULL = 0xF000F0;
    /** The colours one draws with in the air. */
    static final int[] INKS = {0x5CE8FF, 0xFF6AD5, 0xFFD84A, 0x8CFF7A, 0xFF8F4A, 0xA58CFF};

    private NightmareMesh() {}

    static Vector3f v(float x, float y, float z) {
        return new Vector3f(x, y, z);
    }

    static float hash(int seed) {
        return BossMesh.hash(seed);
    }

    static float ramp(float x, float a, float b) {
        return BossMesh.ramp(x, a, b);
    }

    static void corner(VertexConsumer c, PoseStack.Pose p, Vector3f at, float u, float v, int look, Vector3f n) {
        RenderHelper.vertex(c, p, at.x, at.y, at.z, u, v, look, FULL, n.x, n.y, n.z);
    }

    // ---------------------------------------------------------------- eyes

    /** One of a crowd of eyes: how it is, by its number. {@code kind}: round, slit, bar, star; {@code hue}: gold, violet, pale, blood. */
    static int kind(int seed) {
        return (int) (hash(seed * 7 + 3) * 3.999f);
    }

    static float hue(int seed) {
        float h = hash(seed * 11 + 5);
        return h < .42f ? 0 : h < .74f ? .35f : h < .93f ? .65f : 1;
    }

    /** An eye at {@code at}, {@code size} wide, in the plane of {@code right} and {@code up}, looking at {@code to}, its lids {@code open} (0 to 1). */
    static void eye(VertexConsumer c, PoseStack.Pose p, Vector3f at, Vector3f right, Vector3f up, float size, float open, Vector3f to, int kind, float hue, int seed) {
        if (open < .01f) {
            return;
        }
        Vector3f way = new Vector3f(to).sub(at);
        float l = Math.max(1.0E-3f, way.length()), gx = way.dot(right) / l, gy = way.dot(up) / l;
        int look = look(gx * .5f + .5f, gy * .5f + .5f, hue, open);
        Vector3f r = new Vector3f(right).mul(size * .5f), u = new Vector3f(up).mul(size * .5f), n = new Vector3f(right).cross(up);
        float a = kind + .02f, b = kind + .98f, d = Math.floorMod(seed, 16) + .02f, e = Math.floorMod(seed, 16) + .98f;
        corner(c, p, new Vector3f(at).sub(r).sub(u), a, e, look, n);
        corner(c, p, new Vector3f(at).add(r).sub(u), b, e, look, n);
        corner(c, p, new Vector3f(at).add(r).add(u), b, d, look, n);
        corner(c, p, new Vector3f(at).sub(r).add(u), a, d, look, n);
    }

    /** {@link #eye} turned to whoever looks. */
    static void eye(VertexConsumer c, PoseStack.Pose p, WaterMesh.View view, Vector3f at, float size, float open, Vector3f to, int kind, float hue, int seed) {
        Vector3f right = view.camera().transform(new Vector3f(1, 0, 0)), up = view.camera().transform(new Vector3f(0, 1, 0));
        eye(c, p, at, right, up, size, open, to, kind, hue, seed);
    }

    // ---------------------------------------------------------------- blood

    /**
     * A two-edged blade along {@code spine}: {@code wide} (half its width) and {@code thick} at each point, its edges lying along {@code edge}.
     */
    static void blade(VertexConsumer c, PoseStack.Pose p, Vector3f[] spine, float[] wide, float[] thick, Vector3f edge, float lit, int seed) {
        int look = look(0, lit, hash(seed), 1);
        int n = spine.length;
        Vector3f[][] ring = new Vector3f[n][4];
        for (int i = 0; i < n; i++) {
            Vector3f along = new Vector3f(spine[Math.min(n - 1, i + 1)]).sub(spine[Math.max(0, i - 1)]).normalize();
            Vector3f e = new Vector3f(edge).sub(new Vector3f(along).mul(along.dot(edge))).normalize(), f = new Vector3f(along).cross(e);
            // One edge longer than the other: it has a front and a back
            ring[i][0] = new Vector3f(e).mul(wide[i] * 1.25f).add(spine[i]);
            ring[i][1] = new Vector3f(f).mul(thick[i]).add(spine[i]);
            ring[i][2] = new Vector3f(e).mul(-wide[i] * .75f).add(spine[i]);
            ring[i][3] = new Vector3f(f).mul(-thick[i]).add(spine[i]);
        }
        for (int i = 0; i < n - 1; i++) {
            float u0 = (float) i / (n - 1), u1 = (float) (i + 1) / (n - 1);
            for (int k = 0; k < 4; k++) {
                Vector3f a = ring[i][k], b = ring[i][(k + 1) % 4], d = ring[i + 1][(k + 1) % 4], e = ring[i + 1][k];
                Vector3f m = new Vector3f(d).sub(a).cross(new Vector3f(b).sub(e));
                m = m.lengthSquared() < 1.0E-10f ? v(0, 1, 0) : m.normalize();
                float va = k % 2 == 0 ? k / 2 : .5f, vb = k % 2 == 0 ? .5f : k == 1 ? 1 : 0;
                corner(c, p, a, u0, va, look, m);
                corner(c, p, b, u0, vb, look, m);
                corner(c, p, d, u1, vb, look, m);
                corner(c, p, e, u1, va, look, m);
            }
        }
    }

    /**
     * A forearm's blade of blood in the frame of an arm (Y down it, from its shoulder at 0 to its fist at .62; {@code side}: which way is out), {@code out}
     * of it (0 to 1) drawn from the elbow past the fist.
     */
    static void fang(PoseStack ps, MultiBufferSource b, float side, float out, float age, int seed) {
        if (out < .02f) {
            return;
        }
        VertexConsumer c = NightmareLook.of(b, Stuff.BLOOD);
        int n = 9;
        Vector3f[] spine = new Vector3f[n];
        float[] wide = new float[n], thick = new float[n];
        float throb = 1 + .05f * Mth.sin(age * .35f + seed);
        for (int i = 0; i < n; i++) {
            float t = (float) i / (n - 1), y = .14f + t * 1.12f * out;
            // Off the arm at the elbow, close along it, then bent out like a fang
            spine[i] = v(side * (.20f + .05f * Mth.sin(t * Mth.PI) - .10f * t * t), y, -.02f - .20f * t * t);
            wide[i] = .105f * throb * Mth.sqrt(Math.max(0, 1 - t)) * (.35f + .65f * ramp(t, 0, .22f));
            thick[i] = .034f * (1 - t) + .004f;
        }
        blade(c, ps.last(), spine, wide, thick, v(0, .25f, -1).normalize(), 1, seed);
        // Three bands of it hold it to the arm
        for (int k = 0; k < 3; k++) {
            float y = .24f + k * .15f, r = .165f;
            if (.14f + 1.12f * out < y) {
                continue;
            }
            Vector3f[] s = new Vector3f[9];
            float[] w = new float[9], t = new float[9];
            for (int i = 0; i < 9; i++) {
                float a = i / 8f * Mth.TWO_PI;
                float f = Math.max(Math.abs(Mth.cos(a)), Math.abs(Mth.sin(a)));
                s[i] = v(Mth.cos(a) / f * r + side * .06f, y + .03f * Mth.sin(a * 2 + k), Mth.sin(a) / f * r);
                w[i] = .018f;
                t[i] = .012f;
            }
            blade(c, ps.last(), s, w, t, v(0, 1, 0), 1, seed + k + 1);
        }
    }

    /** The scythe both blades become, from {@code hand} along {@code out} (unit, level), its blade bent the way {@code turn} goes. {@code k}: how far it is formed. */
    static void scythe(PoseStack ps, MultiBufferSource b, Vector3f hand, Vector3f out, Vector3f turn, float reach, float k, int seed) {
        if (k < .02f) {
            return;
        }
        VertexConsumer c = NightmareLook.of(b, Stuff.BLOOD);
        Vector3f up = v(0, 1, 0);
        // Two strands twisted into a haft
        int n = 17;
        for (int s = 0; s < 2; s++) {
            Vector3f[] spine = new Vector3f[n];
            float[] w = new float[n], t = new float[n];
            for (int i = 0; i < n; i++) {
                float f = (float) i / (n - 1), a = f * 9 + s * Mth.PI, r = .055f * (1 - .4f * f);
                spine[i] = new Vector3f(out).mul((f - .22f) * reach * .82f * k).add(hand).add(new Vector3f(up).mul(Mth.cos(a) * r)).add(new Vector3f(turn).mul(Mth.sin(a) * r));
                w[i] = .045f * (1 - .3f * f);
                t[i] = .038f;
            }
            blade(c, ps.last(), spine, w, t, up, 1, seed + s);
        }
        // Its blade: out of the haft's end, forward and back in
        int m = 15;
        Vector3f[] spine = new Vector3f[m];
        float[] w = new float[m], t = new float[m];
        Vector3f root = new Vector3f(out).mul(.78f * reach * .82f * k).add(hand);
        for (int i = 0; i < m; i++) {
            float f = (float) i / (m - 1), a = f * 1.75f;
            // Up, then over and down: a beak
            spine[i] = new Vector3f(root).add(new Vector3f(turn).mul(Mth.sin(a) * reach * .52f * k)).add(new Vector3f(out).mul((.30f * f - (1 - Mth.cos(a)) * .30f) * reach * k)).add(0, (.42f * Mth.sin(f * 2.2f) - .62f * f * f) * k, 0);
            w[i] = (.30f * Mth.sqrt(Math.max(0, 1 - f)) * (.55f + .45f * ramp(f, 0, .15f))) * k;
            t[i] = .045f * (1 - f) + .004f;
        }
        blade(c, ps.last(), spine, w, t, new Vector3f(out).mul(.55f).add(0, .84f, 0), 1, seed + 5);
        // Thorns at its root
        for (int s = -1; s <= 1; s += 2) {
            Vector3f[] th = {root, new Vector3f(root).add(new Vector3f(turn).mul(-.22f * k)).add(0, s * .14f * k, 0), new Vector3f(root).add(new Vector3f(turn).mul(-.46f * k)).add(0, s * .20f * k, 0)};
            blade(c, ps.last(), th, new float[]{.09f, .06f, .004f}, new float[]{.03f, .02f, .003f}, out, 1, seed + 8 + s);
        }
    }

    /** A weapon of blood standing in the ground at {@code foot}, along {@code up}, its flat across {@code side}: a sword (0), a spear (1), an axe (2), a torn standard (3). */
    static void weapon(PoseStack ps, MultiBufferSource b, Vector3f foot, Vector3f up, Vector3f side, int what, float k, float age, int seed) {
        if (k < .03f) {
            return;
        }
        VertexConsumer c = NightmareLook.of(b, Stuff.BLOOD);
        Vector3f flat = new Vector3f(up).cross(side).normalize(), wide = new Vector3f(flat).cross(up).normalize();
        if (what == 0) {
            // Point down: a long blade, its guard, a grip
            piece(c, ps, foot, up, 0, 1.35f, .105f, .125f, .030f, k, wide, seed);
            piece(c, ps, new Vector3f(foot).add(new Vector3f(up).mul(1.38f * k)).sub(new Vector3f(wide).mul(.34f * k)), wide, 0, .68f, .055f, .055f, .05f, k, up, seed + 1);
            piece(c, ps, foot, up, 1.38f, 1.78f, .035f, .035f, .035f, k, wide, seed + 2);
            ball(c, ps.last(), new Vector3f(up).mul(1.84f * k).add(foot), .075f * k, look(0, 1, hash(seed), 1));
            return;
        }
        float tall = what == 3 ? 2.9f : what == 1 ? 2.3f : 1.75f;
        piece(c, ps, foot, up, 0, tall, .034f, .030f, .032f, k, wide, seed);
        if (what == 2) {
            // Its head: a crescent on one side, a beak on the other
            Vector3f at = new Vector3f(up).mul(tall * .90f * k).add(foot);
            Vector3f[] edge = new Vector3f[7];
            float[] w = new float[7], h = new float[7];
            for (int i = 0; i < 7; i++) {
                float a = (i / 6f - .5f) * 2.1f;
                edge[i] = new Vector3f(at).add(new Vector3f(wide).mul((.10f + .30f * Mth.cos(a)) * k)).add(new Vector3f(up).mul(.44f * Mth.sin(a) * k));
                w[i] = .16f * Mth.sqrt(Math.max(0, 1 - Mth.abs(i / 3f - 1))) * k + .004f;
                h[i] = .035f * k;
            }
            blade(c, ps.last(), edge, w, h, wide, 1, seed + 3);
            Vector3f back = new Vector3f(wide).negate();
            piece(c, ps, at, back, 0, .36f, .07f, .003f, .03f, k, up, seed + 4);
            return;
        }
        // A leaf of a spearhead
        Vector3f[] spine = new Vector3f[5];
        float[] w = {.03f * k, .115f * k, .085f * k, .045f * k, .003f}, h = {.03f * k, .035f * k, .03f * k, .02f * k, .003f};
        for (int i = 0; i < 5; i++) {
            spine[i] = new Vector3f(up).mul((tall + .15f * i) * k).add(foot);
        }
        blade(c, ps.last(), spine, w, h, wide, 1, seed + 5);
        if (what == 3) {
            // The standard: a cloth of blood from a bar, that frays and stirs
            Vector3f bar = new Vector3f(up).mul((tall - .18f) * k).add(foot);
            piece(c, ps, new Vector3f(bar).sub(new Vector3f(wide).mul(.52f * k)), wide, 0, 1.04f, .028f, .028f, .028f, k, up, seed + 6);
            VertexConsumer cloth = NightmareLook.of(b, Stuff.RIBBON);
            int look = look(1, 1, hash(seed + 7), .95f), rows = 8;
            Vector3f[] last = null;
            for (int i = 0; i <= rows; i++) {
                float f = (float) i / rows, wave = (.05f + .20f * f) * Mth.sin(f * 5 - age * .22f + seed) * k;
                Vector3f mid = new Vector3f(bar).add(0, -1.45f * f * k, 0).add(new Vector3f(flat).mul(wave));
                Vector3f[] now = {new Vector3f(mid).sub(new Vector3f(wide).mul(.46f * k)), new Vector3f(mid).add(new Vector3f(wide).mul(.46f * k))};
                if (last != null) {
                    float f0 = (float) (i - 1) / rows * .85f, f1 = f * .85f;
                    corner(cloth, ps.last(), last[0], f0, .04f, look, flat);
                    corner(cloth, ps.last(), last[1], f0, .96f, look, flat);
                    corner(cloth, ps.last(), now[1], f1, .96f, look, flat);
                    corner(cloth, ps.last(), now[0], f1, .04f, look, flat);
                }
                last = now;
            }
        }
    }

    /** A straight piece of it from {@code from} to {@code to} along {@code way}, from {@code foot}. */
    private static void piece(VertexConsumer c, PoseStack ps, Vector3f foot, Vector3f way, float from, float to, float wide0, float wide1, float thick, float k, Vector3f edge, int seed) {
        Vector3f[] spine = new Vector3f[4];
        float[] w = new float[4], h = new float[4];
        for (int i = 0; i < 4; i++) {
            float f = i / 3f;
            spine[i] = new Vector3f(way).mul(Mth.lerp(f, from, to) * k).add(foot);
            w[i] = Mth.lerp(f, wide0, wide1) * k;
            h[i] = thick * k;
        }
        blade(c, ps.last(), spine, w, h, edge, 1, seed);
    }

    /**
     * A ribbon of blood hung in the air where a blade went: round {@code centre} in the plane of {@code u} and {@code w}, from the angle {@code from} (its end) to
     * {@code to} (the blade), {@code r} out, {@code wide}, {@code k} of it left; it waves as it hangs.
     */
    static void ribbon(PoseStack ps, MultiBufferSource b, Vector3f centre, Vector3f u, Vector3f w, float from, float to, float r, float wide, float age, float k, int seed) {
        if (k < .01f || Math.abs(to - from) < .01f) {
            return;
        }
        VertexConsumer c = NightmareLook.of(b, Stuff.RIBBON);
        int segs = Math.max(6, Math.round(Math.abs(to - from) * 9)), look = look(1, 1, hash(seed), k);
        Vector3f n = new Vector3f(u).cross(w).normalize(), pa = null, pb = null;
        for (int i = 0; i <= segs; i++) {
            float f = (float) i / segs, a = Mth.lerp(f, to, from), loose = f * f;
            float wave = Mth.sin(f * 7 + age * .28f + seed) * .16f * loose, lift = Mth.sin(f * 4.3f - age * .2f + seed * 2) * .22f * loose;
            Vector3f dir = new Vector3f(u).mul(Mth.cos(a)).add(new Vector3f(w).mul(Mth.sin(a)));
            float half = wide * .5f * (1 - .45f * f);
            Vector3f mid = new Vector3f(dir).mul(r + wave).add(centre).add(new Vector3f(n).mul(lift));
            // It turns on itself as silk does
            float twist = loose * 1.5f * Mth.sin(f * 5 + age * .16f + seed);
            Vector3f across = new Vector3f(dir).mul(Mth.cos(twist)).add(new Vector3f(n).mul(Mth.sin(twist))).mul(half);
            Vector3f qa = new Vector3f(mid).sub(across), qb = new Vector3f(mid).add(across);
            if (pa != null) {
                float f0 = (float) (i - 1) / segs;
                corner(c, ps.last(), pa, f0, 0, look, n);
                corner(c, ps.last(), pb, f0, 1, look, n);
                corner(c, ps.last(), qb, f, 1, look, n);
                corner(c, ps.last(), qa, f, 0, look, n);
            }
            pa = qa;
            pb = qb;
        }
    }

    // ---------------------------------------------------------------- strokes of light

    /** A soft-edged band from {@code a} to {@code b}, turned to whoever looks. */
    static void band(VertexConsumer c, PoseStack.Pose p, Vector3f eye, Vector3f a, Vector3f b, float wa, float wb, int ca, int cb) {
        Vector3f d = new Vector3f(b).sub(a), to = new Vector3f(eye).sub(a);
        Vector3f s = d.cross(to);
        if (s.lengthSquared() < 1.0E-9f) {
            return;
        }
        s.normalize();
        Vector3f a0 = new Vector3f(s).mul(-wa).add(a), a1 = new Vector3f(s).mul(wa).add(a), b0 = new Vector3f(s).mul(-wb).add(b), b1 = new Vector3f(s).mul(wb).add(b);
        BossMesh.quad2(c, p, a0, a1, b1, b0, 0, .5f, 1, .5f, 1, .5f, 0, .5f, ca, cb, FULL);
    }

    /**
     * A stroke by hand through {@code pts}, {@code drawn} of it (0 to 1): light with a core of white, never quite straight, redrawn several times a second as in
     * an animated sketch.
     */
    static void stroke(PoseStack ps, MultiBufferSource b, Vector3f eye, Vector3f[] pts, float drawn, float wide, int rgb, float k, float age, int seed) {
        if (drawn <= 0 || k < .01f) {
            return;
        }
        VertexConsumer glow = BossMesh.light(b, BossMesh.BEAM), ink = BossMesh.see(b, VoidBody.WHITE);
        int frame = (int) (age / 3.5f), total = pts.length - 1;
        float rough = wide * .9f, upto = drawn * total;
        Vector3f last = null;
        float lw = 0;
        for (int i = 0; i <= Math.min(total, Mth.ceil(upto)); i++) {
            Vector3f q = new Vector3f(pts[i]);
            if (i > upto) {
                q = new Vector3f(pts[i - 1]).lerp(pts[i], upto - (i - 1));
            }
            int h = seed * 131 + i * 17 + frame * 977;
            q.add((hash(h) - .5f) * rough, (hash(h + 1) - .5f) * rough, (hash(h + 2) - .5f) * rough);
            // Pressed harder in the middle of a stroke
            float t = (float) i / total, w = wide * (.45f + .75f * Mth.sin(Mth.PI * Mth.clamp(t, .06f, .94f))) * (.85f + .3f * hash(h + 3));
            if (last != null) {
                band(glow, ps.last(), eye, last, q, lw * 4.5f, w * 4.5f, BossMesh.glow(rgb, .55f * k), BossMesh.glow(rgb, .55f * k));
                int core = BossMesh.argb(BossMesh.mix(rgb, 0xFFFFFF, .55f), .95f * k);
                band(ink, ps.last(), eye, last, q, lw, w, core, core);
            }
            last = q;
            lw = w;
        }
        if (drawn < 1 && last != null) {
            // The point that draws
            com.waylays.arcanes.client.render.ElementFx.bloom(ps, b, new WaterMesh.View(new org.joml.Quaternionf().rotationTo(v(0, 0, 1), new Vector3f(eye).sub(last).normalize()), eye), last, wide * 9, rgb, .9f * k);
        }
    }

    /** The twelve edges of a box drawn by hand, one after another; {@code drawn} of them. */
    static void boxed(PoseStack ps, MultiBufferSource b, Vector3f eye, Vector3f lo, Vector3f hi, float drawn, float wide, int ink, float k, float age, int seed) {
        for (int e = 0; e < 12; e++) {
            int axis = e / 4, s = e % 4;
            float[] a = new float[3], d = new float[3];
            a[axis] = 0;
            d[axis] = 1;
            a[(axis + 1) % 3] = d[(axis + 1) % 3] = s & 1;
            a[(axis + 2) % 3] = d[(axis + 2) % 3] = s >> 1;
            Vector3f size = new Vector3f(hi).sub(lo), p = v(a[0], a[1], a[2]).mul(size).add(lo), q = v(d[0], d[1], d[2]).mul(size).add(lo);
            // Overshot at both ends, as a quick hand does
            Vector3f over = new Vector3f(q).sub(p).mul(.03f);
            p.sub(over);
            q.add(over);
            Vector3f[] line = new Vector3f[Math.max(3, Math.min(9, (int) (p.distance(q) * 1.5f) + 2))];
            for (int i = 0; i < line.length; i++) {
                line[i] = new Vector3f(p).lerp(q, (float) i / (line.length - 1));
            }
            stroke(ps, b, eye, line, Mth.clamp(drawn * 6 - e * .45f, 0, 1), wide, INKS[(ink + e / 2) % INKS.length], k, age, seed + e);
        }
    }

    // ---------------------------------------------------------------- smoke, ash, bells

    /** One puff of the mist (see {@link Dark#puff}) turned to whoever looks. */
    static void puff(VertexConsumer c, PoseStack.Pose p, WaterMesh.View view, Vector3f at, float size, int look) {
        Vector3f r = view.camera().transform(new Vector3f(size * .5f, 0, 0)), u = view.camera().transform(new Vector3f(0, size * .5f, 0));
        RenderHelper.vertex(c, p, at.x - r.x - u.x, at.y - r.y - u.y, at.z - r.z - u.z, 0, 1, look, FULL, 0, 1, 0);
        RenderHelper.vertex(c, p, at.x + r.x - u.x, at.y + r.y - u.y, at.z + r.z - u.z, 1, 1, look, FULL, 0, 1, 0);
        RenderHelper.vertex(c, p, at.x + r.x + u.x, at.y + r.y + u.y, at.z + r.z + u.z, 1, 0, look, FULL, 0, 1, 0);
        RenderHelper.vertex(c, p, at.x - r.x + u.x, at.y - r.y + u.y, at.z - r.z + u.z, 0, 0, look, FULL, 0, 1, 0);
    }

    /** Flakes of ash adrift within {@code radius}, turning as they go up (or down: {@code rise} less than 0). */
    static void ash(PoseStack ps, MultiBufferSource b, Vector3f at, float radius, float height, float size, int count, float age, float rise, int rgb, float k, int seed) {
        VertexConsumer c = BossMesh.see(b, VoidBody.WHITE);
        for (int i = 0; i < count; i++) {
            float life = 60 + 50 * hash(seed + i * 5), t = ((age + hash(seed + i) * life) % life) / life, a = hash(seed + i * 3) * Mth.TWO_PI + t * 1.4f, r = radius * Mth.sqrt(hash(seed + i * 7));
            float y = rise > 0 ? t * height : (1 - t) * height;
            Vector3f q = v(Mth.cos(a) * r + .2f * Mth.sin(t * 9 + i), y, Mth.sin(a) * r + .2f * Mth.cos(t * 8 + i)).add(at);
            float turn = age * .11f * (.5f + hash(seed + i * 9)) + i, s = size * (.5f + hash(seed + i * 11));
            BossMesh.plate(c, ps.last(), q, v(Mth.cos(turn), .3f * Mth.sin(turn * 1.3f), Mth.sin(turn)).normalize(), v(-Mth.sin(turn) * .4f, 1, Mth.cos(turn) * .4f).normalize(), s,
                    BossMesh.argb(rgb, k * Mth.sin(t * Mth.PI)), FULL);
        }
    }

    private static final float[][] BELL = {{0, 0}, {.16f, .02f}, {.29f, .08f}, {.36f, .20f}, {.385f, .40f}, {.42f, .62f}, {.50f, .80f}, {.62f, .93f}, {.68f, 1}, {.63f, 1.01f}, {.52f, .90f}};

    /** A bell of the dead hung at the pose's origin, {@code size} tall, its clapper {@code swung}. */
    static void bell(PoseStack ps, MultiBufferSource b, float size, float swung, int rgb, float k) {
        if (k < .01f) {
            return;
        }
        VertexConsumer c = NightmareLook.of(b, Stuff.SPECTRE);
        int look = BossMesh.argb(rgb, k), segs = 20;
        for (int i = 0; i < BELL.length - 1; i++) {
            float[] q = BELL[i], w = BELL[i + 1];
            float nr = w[1] - q[1], ny = w[0] - q[0], l = Math.max(1.0E-4f, Mth.sqrt(nr * nr + ny * ny));
            for (int s = 0; s < segs; s++) {
                float a = s * Mth.TWO_PI / segs, e = (s + 1) * Mth.TWO_PI / segs, ca = Mth.cos(a), sa = Mth.sin(a), ce = Mth.cos(e), se = Mth.sin(e);
                Vector3f na = v(ca * nr / l, ny / l, sa * nr / l), ne = v(ce * nr / l, ny / l, se * nr / l);
                corner(c, ps.last(), v(ca * q[0], -q[1], sa * q[0]).mul(size), (float) s / segs, q[1], look, na);
                corner(c, ps.last(), v(ca * w[0], -w[1], sa * w[0]).mul(size), (float) s / segs, w[1], look, na);
                corner(c, ps.last(), v(ce * w[0], -w[1], se * w[0]).mul(size), (float) (s + 1) / segs, w[1], look, ne);
                corner(c, ps.last(), v(ce * q[0], -q[1], se * q[0]).mul(size), (float) (s + 1) / segs, q[1], look, ne);
            }
        }
        // Its loop, its clapper
        loop(c, ps.last(), v(0, .10f * size, 0), v(1, 0, 0), v(0, 1, 0), .11f * size, .030f * size, look);
        Vector3f tip = v(Mth.sin(swung) * .8f, -1.06f + .12f * Math.abs(swung), 0).mul(size);
        rod(c, ps.last(), v(0, -.12f * size, 0), tip, .020f * size, .035f * size, look);
        ball(c, ps.last(), tip, .095f * size, look);
    }

    static void loop(VertexConsumer c, PoseStack.Pose p, Vector3f at, Vector3f u, Vector3f w, float r, float thick, int look) {
        for (int i = 0; i < 12; i++) {
            float a = i * Mth.TWO_PI / 12, e = (i + 1) * Mth.TWO_PI / 12;
            rod(c, p, new Vector3f(u).mul(Mth.cos(a) * r).add(new Vector3f(w).mul(Mth.sin(a) * r)).add(at), new Vector3f(u).mul(Mth.cos(e) * r).add(new Vector3f(w).mul(Mth.sin(e) * r)).add(at), thick, thick, look);
        }
    }

    static void rod(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, float ra, float rb, int look) {
        Vector3f d = new Vector3f(b).sub(a).normalize(), u = BossMesh.across(d), w = new Vector3f(d).cross(u);
        for (int s = 0; s < 6; s++) {
            float x = s * Mth.TWO_PI / 6, y = (s + 1) * Mth.TWO_PI / 6;
            Vector3f n = new Vector3f(u).mul(Mth.cos(x)).add(new Vector3f(w).mul(Mth.sin(x))), m = new Vector3f(u).mul(Mth.cos(y)).add(new Vector3f(w).mul(Mth.sin(y)));
            corner(c, p, new Vector3f(n).mul(ra).add(a), s / 6f, .5f, look, n);
            corner(c, p, new Vector3f(n).mul(rb).add(b), s / 6f, .6f, look, n);
            corner(c, p, new Vector3f(m).mul(rb).add(b), (s + 1) / 6f, .6f, look, m);
            corner(c, p, new Vector3f(m).mul(ra).add(a), (s + 1) / 6f, .5f, look, m);
        }
    }

    /** A ball whose points know which way they face. */
    static void ball(VertexConsumer c, PoseStack.Pose p, Vector3f at, float r, int look) {
        int rings = r > .4f ? 18 : 7, segs = r > .4f ? 32 : 12;
        for (int i = 0; i < rings; i++) {
            float a = i * Mth.PI / rings, e = (i + 1) * Mth.PI / rings;
            for (int s = 0; s < segs; s++) {
                float x = s * Mth.TWO_PI / segs, y = (s + 1) * Mth.TWO_PI / segs;
                Vector3f[] n = {v(Mth.sin(a) * Mth.cos(x), Mth.cos(a), Mth.sin(a) * Mth.sin(x)), v(Mth.sin(e) * Mth.cos(x), Mth.cos(e), Mth.sin(e) * Mth.sin(x)),
                        v(Mth.sin(e) * Mth.cos(y), Mth.cos(e), Mth.sin(e) * Mth.sin(y)), v(Mth.sin(a) * Mth.cos(y), Mth.cos(a), Mth.sin(a) * Mth.sin(y))};
                corner(c, p, new Vector3f(n[0]).mul(r).add(at), (float) s / segs, (float) i / rings, look, n[0]);
                corner(c, p, new Vector3f(n[1]).mul(r).add(at), (float) s / segs, (float) (i + 1) / rings, look, n[1]);
                corner(c, p, new Vector3f(n[2]).mul(r).add(at), (float) (s + 1) / segs, (float) (i + 1) / rings, look, n[2]);
                corner(c, p, new Vector3f(n[3]).mul(r).add(at), (float) (s + 1) / segs, (float) i / rings, look, n[3]);
            }
        }
    }

    // ---------------------------------------------------------------- grounds and walls

    /** A square of ground whose texture's coordinates are metres from its middle, times {@code scale}. */
    static void floor(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, float half, float scale, int look) {
        Vector3f n = v(0, 1, 0);
        float s = half * scale;
        corner(c, p, v(x - half, y, z - half), -s, -s, look, n);
        corner(c, p, v(x - half, y, z + half), -s, s, look, n);
        corner(c, p, v(x + half, y, z + half), s, s, look, n);
        corner(c, p, v(x + half, y, z - half), s, -s, look, n);
    }

    /** One face, its texture's coordinates in metres along {@code u} and {@code w}. */
    static void face(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f u, Vector3f w, float tu, float tv, int look) {
        Vector3f n = new Vector3f(u).cross(w).normalize();
        float lu = u.length(), lw = w.length();
        corner(c, p, a, tu, tv, look, n);
        corner(c, p, new Vector3f(a).add(u), tu + lu, tv, look, n);
        corner(c, p, new Vector3f(a).add(u).add(w), tu + lu, tv + lw, look, n);
        corner(c, p, new Vector3f(a).add(w), tu, tv + lw, look, n);
    }

    /** A box of the dreamt stuff. */
    static void block(VertexConsumer c, PoseStack.Pose p, Vector3f lo, Vector3f hi, int look) {
        Vector3f s = new Vector3f(hi).sub(lo), x = v(s.x, 0, 0), y = v(0, s.y, 0), z = v(0, 0, s.z);
        face(c, p, lo, y, x, lo.y, lo.x, look);
        face(c, p, new Vector3f(lo).add(z), x, y, lo.x, lo.y, look);
        face(c, p, lo, z, y, lo.z, lo.y, look);
        face(c, p, new Vector3f(lo).add(x), y, z, lo.y, lo.z, look);
        face(c, p, new Vector3f(lo).add(y), z, x, lo.z, lo.x, look);
        face(c, p, lo, x, z, lo.x, lo.z, look);
    }

    /** A three-beamed figure whose corners cannot be: each beam passes before one of the others and behind the next. */
    static void impossible(PoseStack ps, MultiBufferSource b, float size, float phase, float lit, float k) {
        VertexConsumer c = NightmareLook.of(b, Stuff.DREAM);
        for (int i = 0; i < 3; i++) {
            float a = i * Mth.TWO_PI / 3, e = a + Mth.TWO_PI / 3;
            Vector3f p = v(Mth.cos(a), Mth.sin(a), -.22f).mul(size), q = v(Mth.cos(e), Mth.sin(e), .22f).mul(size);
            Vector3f d = new Vector3f(q).sub(p), out = new Vector3f(p).add(q).mul(1, 1, 0).normalize();
            Vector3f o = new Vector3f(d).normalize().mul(size * .16f);
            beam(c, ps.last(), new Vector3f(p).sub(o), new Vector3f(q).add(o), out, size * .15f, look(phase + i * .33f, 1, lit, k));
        }
    }

    /** A square beam from {@code a} to {@code b}. */
    static void beam(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, Vector3f side, float r, int look) {
        Vector3f d = new Vector3f(b).sub(a), u = new Vector3f(side).sub(new Vector3f(d).mul(side.dot(d) / d.lengthSquared())).normalize().mul(r), w = new Vector3f(d).cross(u).normalize().mul(r);
        Vector3f o = new Vector3f(a).sub(u).sub(w), u2 = new Vector3f(u).mul(2), w2 = new Vector3f(w).mul(2);
        face(c, p, o, d, u2, 0, 0, look);
        face(c, p, new Vector3f(o).add(w2), u2, d, 0, 0, look);
        face(c, p, o, w2, d, 0, 0, look);
        face(c, p, new Vector3f(o).add(u2), d, w2, 0, 0, look);
        face(c, p, o, u2, w2, 0, 0, look);
        face(c, p, new Vector3f(o).add(d), w2, u2, 0, 0, look);
    }
}
