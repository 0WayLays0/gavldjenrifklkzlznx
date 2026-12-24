package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.BoneRender;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Devouring Tendrils' limbs: eight, thick as a man's body where they come out of the black behind the caster, each going its
 * own way over their shoulders: those that hold someone wound round them, the others rearing, then stabbing where one looks.
 */
final class Tentacles {
    static final int LIMBS = 8;
    private static final int FULL = HollowArt.FULL, ON = 30, ROUND = 26, LOOK = Dark.look(.42f, 0, 0, 1);

    private Tentacles() {}

    /** One they hold: where their feet are, how wide and how high they are. */
    record Held(Vector3f feet, float wide, float high) {}

    private static float hash(int seed) {
        return BossMesh.hash(seed);
    }

    /**
     * All of them, for a caster whose feet are at {@code foot}, {@code size} of a man, looking along {@code look}; {@code end}:
     * where they strike; {@code grown} (0 to 1): how far they are out; {@code own}: seen by the caster, who must see past them.
     */
    static void all(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f foot, Vector3f look, Vector3f end, List<Held> held, float size, float age, float grown, int seed, boolean own) {
        Vector3f on = new Vector3f(look).mul(1, 0, 1);
        on = on.lengthSquared() < 1.0E-4f ? new Vector3f(0, 0, 1) : on.normalize();
        Vector3f right = new Vector3f(-on.z, 0, on.x);
        float far = new Vector3f(end).sub(foot).length();
        for (int k = 0; k < LIMBS; k++) {
            int rank = k / 2, s = seed + k * 41;
            float way = k % 2 == 0 ? 1 : -1, out = grown * Mth.clamp(grown * 1.5f - rank * .12f, 0, 1);
            Vector3f root = new Vector3f(foot).add(new Vector3f(on).mul((-.75f - .35f * hash(s)) * size)).add(new Vector3f(right).mul(way * (.30f + .42f * rank) * size)).add(0, -.12f, 0);
            // Up behind them, out over their shoulders, then on
            Vector3f up = new Vector3f(root).add(new Vector3f(on).mul(-.9f * size)).add(new Vector3f(right).mul(way * (.8f + .45f * rank) * size)).add(0, (3.1f - .35f * rank) * size, 0);
            Vector3f over = new Vector3f(foot).add(new Vector3f(look).mul(Math.min(6, far * .42f))).add(new Vector3f(right).mul(way * (1.25f + .75f * rank) * size)).add(0, (3.0f - .62f * rank) * size, 0);
            if (own) {
                over.add(new Vector3f(right).mul(way * 1.5f)).add(new Vector3f(look).mul(2));
            }
            Held grip = k < held.size() ? held.get(k) : null;
            Vector3f to;
            if (grip != null) {
                Vector3f side = new Vector3f(right).mul(way * (grip.wide * .5f + .16f));
                to = new Vector3f(grip.feet).add(side).add(0, grip.high * .16f, 0);
            } else {
                // It rears back, then strikes, each in its own time
                float beat = (age * .036f * (.8f + .5f * hash(s + 1)) + hash(s + 2)) % 1, struck = beat < .14f ? beat / .14f : 1 - BossMesh.ramp(beat, .30f, .95f);
                float a = hash(s + 3) * Mth.TWO_PI, r = (.25f + 1.05f * hash(s + 4)) * Math.min(1, far * .15f);
                Vector3f at = new Vector3f(end).add(new Vector3f(right).mul(Mth.cos(a) * r)).add(0, Mth.sin(a) * r, 0);
                Vector3f reared = new Vector3f(over).lerp(at, .42f).add(new Vector3f(right).mul(way * .9f)).add(0, 1.0f + .4f * hash(s + 5), 0);
                to = reared.lerp(at, struck * struck * (3 - 2 * struck));
            }
            limb(ps, b, root, up, over, to, grip, way, (.27f - .030f * rank) * size * (own ? .62f : 1), out, age, s);
        }
        // Thin ones, that only taste the air
        for (int i = 0; i < 12; i++) {
            int s = seed + 700 + i * 13;
            float a = i * 2.39996f, r = (.5f + .9f * hash(s)) * size, t = age * .045f + hash(s + 1) * 6;
            Vector3f root = new Vector3f(on).mul(-.6f * size + Mth.cos(a) * r).add(new Vector3f(right).mul(Mth.sin(a) * r)).add(foot);
            Vector3f[] pts = new Vector3f[13];
            float[] thick = new float[13];
            float high = (1.0f + 1.3f * hash(s + 2)) * size * grown;
            for (int j = 0; j <= 12; j++) {
                float q = j / 12f, sway = q * q * .7f * size;
                pts[j] = new Vector3f(root).add(sway * Mth.sin(t + q * 4), q * high, sway * Mth.cos(t * .8f + q * 5));
                thick[j] = .035f * (1 - q) + .003f;
            }
            BoneRender.sweep(Dark.plain(b), ps.last(), pts, thick, 5, FULL, LOOK);
        }
    }

    private static void limb(PoseStack ps, MultiBufferSource b, Vector3f p0, Vector3f p1, Vector3f p2, Vector3f p3, @Nullable Held grip, float way, float thick, float out, float age, int seed) {
        if (out < .03f) {
            return;
        }
        VertexConsumer c = Dark.plain(b);
        int n = grip != null && out > .98f ? ON + ROUND : ON;
        Vector3f[] pts = new Vector3f[n + 1];
        float[] radii = new float[n + 1];
        float len = new Vector3f(p1).sub(p0).length() + new Vector3f(p2).sub(p1).length() + new Vector3f(p3).sub(p2).length();
        Vector3f along = new Vector3f(p3).sub(p1).normalize(), s1 = BossMesh.across(along), s2 = new Vector3f(along).cross(s1);
        for (int i = 0; i <= ON; i++) {
            float t = (float) i / ON * out, u = 1 - t, live = Mth.sin(t * Mth.PI) * Math.min(1, len * .12f);
            Vector3f p = new Vector3f(p0).mul(u * u * u).add(new Vector3f(p1).mul(3 * u * u * t)).add(new Vector3f(p2).mul(3 * u * t * t)).add(new Vector3f(p3).mul(t * t * t));
            float w1 = .34f * Mth.sin(t * 7.5f - age * .16f + seed) + .16f * Mth.sin(t * 17 - age * .29f + seed * 2.1f), w2 = .30f * Mth.cos(t * 6.5f - age * .13f + seed * 1.3f) + .14f * Mth.sin(t * 15 - age * .25f + seed);
            pts[i] = p.add(new Vector3f(s1).mul(w1 * live)).add(new Vector3f(s2).mul(w2 * live));
            float q = (float) i / ON, tip = grip != null ? .34f : 0;
            radii[i] = thick * Mth.lerp((float) Math.pow(q, .8f), 1.12f, tip) * (1 + .09f * Mth.sin(q * 34 - age * .22f + seed)) * (grip == null ? Mth.sqrt(Math.max(0, 1 - q * q * q * q)) : 1) + .006f;
        }
        if (n > ON) {
            // Round and round the one it holds, up to their chest
            float a0 = (float) Mth.atan2(p3.z - grip.feet.z, p3.x - grip.feet.x), squeeze = 1 - .05f * Mth.sin(age * .35f + seed);
            for (int i = 1; i <= ROUND; i++) {
                float q = (float) i / ROUND, a = a0 + way * q * 14.5f, r = (grip.wide * .5f + .10f) * squeeze;
                pts[ON + i] = new Vector3f(Mth.cos(a) * r, grip.high * (.16f + .66f * q), Mth.sin(a) * r).add(grip.feet);
                radii[ON + i] = radii[ON] * (1 - q * .88f) + .004f;
            }
        }
        BoneRender.sweep(c, ps.last(), pts, radii, 9, FULL, LOOK);
        // Hooks down its back
        for (int i = 6; i < ON - 1; i += 3) {
            Vector3f d = new Vector3f(pts[i + 1]).sub(pts[i - 1]).normalize(), back = new Vector3f(0, 1, 0).sub(new Vector3f(d).mul(d.y));
            if (back.lengthSquared() < .02f || radii[i] < .03f) {
                continue;
            }
            back.normalize();
            BossMesh.horn(c, ps.last(), new Vector3f(back).mul(radii[i] * .7f).add(pts[i]), new Vector3f(back).sub(new Vector3f(d).mul(.55f)).normalize(), new Vector3f(d).mul(-.35f), radii[i] * 1.9f, radii[i] * .42f, 5, 4, LOOK, Dark.BLACK, FULL);
        }
    }

    /** The black they come out of: a pool behind the caster, ragged, never still. */
    static void pool(PoseStack ps, MultiBufferSource b, Vector3f at, float r, float age, int seed) {
        if (r < .02f) {
            return;
        }
        int n = 56;
        Vector3f[] rim = new Vector3f[n + 1];
        for (int i = 0; i <= n; i++) {
            float a = i * Mth.TWO_PI / n, spike = (float) Math.pow(Math.abs(Mth.sin(a * 3.5f + seed + .1f * Mth.sin(age * .02f))), 5);
            float w = r * (.78f + .10f * Mth.sin(a * 5 + age * .035f + seed) + .06f * Mth.sin(a * 9 - age * .05f) + .42f * spike);
            rim[i] = new Vector3f(Mth.cos(a) * w, 0, Mth.sin(a) * w).add(at);
        }
        for (int i = 0; i < n; i++) {
            BossMesh.quad2(Dark.plain(b), ps.last(), at, rim[i], rim[i + 1], at, 0, 0, 1, 0, 1, 1, 0, 1, Dark.BLACK, Dark.BLACK, FULL);
        }
    }
}
