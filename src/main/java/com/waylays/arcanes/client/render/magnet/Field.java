package com.waylays.arcanes.client.render.magnet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** The field itself: the lines a magnet's force runs along, crimson, with pulses going down them. */
final class Field {
    static final int FULL = 0xF000F0;
    /** The crimson of the lines, the ember of what is hot, the pale of what is brightest. */
    static final int RED = 0xE0304F, EMBER = 0xFF7A3C, PALE = 0xFFD2C4;

    private Field() {}

    static Vector3f v(double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z);
    }

    /** A line of force through {@code pts}, {@code k} strong, its pulses going from the first to the last (as {@code age} goes). */
    static void line(PoseStack ps, MultiBufferSource b, Vector3f eye, Vector3f[] pts, float width, float k, float age, float phase, int rgb, boolean ends) {
        if (k <= .01f) {
            return;
        }
        int n = pts.length;
        int[] wide = new int[n], core = new int[n];
        for (int i = 0; i < n; i++) {
            float t = i / (float) (n - 1);
            float beat = .5f + .5f * Mth.sin(t * 13 - age * .55f + phase), hot = beat * beat * beat * beat;
            float fade = ends ? Math.min(1, 5 * Math.min(t, 1 - t)) : 1;
            wide[i] = BossMesh.glow(rgb, k * fade * (.18f + .55f * hot));
            core[i] = BossMesh.glow(BossMesh.mix(rgb, PALE, .25f + .75f * hot), k * fade * (.3f + .7f * hot));
        }
        var c = BossMesh.light(b, BossMesh.BEAM);
        RitualMesh.thread(c, ps.last(), eye, pts, width * 5, wide, FULL);
        RitualMesh.thread(c, ps.last(), eye, pts, width, core, FULL);
    }

    /** The field of a magnet at {@code at} whose poles lie along {@code axis}, its widest loops {@code r} out. */
    static void dipole(PoseStack ps, MultiBufferSource b, Vector3f eye, Vector3f at, Vector3f axis, float r, int planes, int shells, float turn, float k, float age, int rgb) {
        if (k <= .01f) {
            return;
        }
        Vector3f u = BossMesh.across(axis), w = new Vector3f(axis).cross(u);
        int n = 20;
        for (int j = 0; j < planes; j++) {
            float a = turn + j * Mth.TWO_PI / planes;
            Vector3f out = new Vector3f(u).mul(Mth.cos(a)).add(new Vector3f(w).mul(Mth.sin(a)));
            for (int s = 0; s < shells; s++) {
                float far = r * (1 - .36f * s);
                Vector3f[] pts = new Vector3f[n + 1];
                for (int i = 0; i <= n; i++) {
                    float t = Mth.lerp(i / (float) n, .16f, Mth.PI - .16f), sin = Mth.sin(t), l = far * sin * sin;
                    pts[i] = new Vector3f(at).add(new Vector3f(axis).mul(Mth.cos(t) * l * 1.25f)).add(new Vector3f(out).mul(sin * l));
                }
                line(ps, b, eye, pts, .016f, k * (1 - .25f * s), age, j * 1.9f + s, rgb, true);
            }
        }
    }

    /** What holds a thing at {@code from}, drawn to {@code to}: a few lines swelling between the two. */
    static void hold(PoseStack ps, MultiBufferSource b, Vector3f eye, Vector3f from, Vector3f to, int strands, float swell, float k, float age, int seed) {
        Vector3f d = new Vector3f(to).sub(from);
        float len = d.length();
        if (len < .05f || k <= .01f) {
            return;
        }
        d.div(len);
        Vector3f u = BossMesh.across(d), w = new Vector3f(d).cross(u);
        int n = 14;
        for (int s = 0; s < strands; s++) {
            float a = s * Mth.TWO_PI / strands + seed + age * .05f, bulge = swell * Math.min(1, len * .25f) * (.6f + .4f * BossMesh.hash(seed + s));
            Vector3f out = new Vector3f(u).mul(Mth.cos(a)).add(new Vector3f(w).mul(Mth.sin(a)));
            Vector3f[] pts = new Vector3f[n + 1];
            for (int i = 0; i <= n; i++) {
                float t = i / (float) n;
                pts[i] = new Vector3f(from).lerp(to, t).add(new Vector3f(out).mul(Mth.sin(t * Mth.PI) * bulge));
            }
            line(ps, b, eye, pts, .014f, k, age, s * 2.1f + seed, RED, true);
        }
    }

    /** A ring of force round {@code at}, square to {@code way}, wavering. */
    static void ring(PoseStack ps, MultiBufferSource b, Vector3f eye, Vector3f at, Vector3f way, float r, float width, float k, float age, int rgb) {
        if (k <= .01f || r <= .01f) {
            return;
        }
        Vector3f u = BossMesh.across(way), w = new Vector3f(way).cross(u);
        int n = 40;
        Vector3f[] pts = new Vector3f[n + 1];
        for (int i = 0; i <= n; i++) {
            float a = i * Mth.TWO_PI / n, rr = r * (1 + .025f * Mth.sin(a * 7 + age * .8f));
            pts[i] = new Vector3f(at).add(new Vector3f(u).mul(Mth.cos(a) * rr)).add(new Vector3f(w).mul(Mth.sin(a) * rr));
        }
        line(ps, b, eye, pts, width, k, age, 0, rgb, false);
    }

    /** A trail of light through {@code pts}, brightest at the first. */
    static void trail(PoseStack ps, MultiBufferSource b, Vector3f eye, Vector3f[] pts, float width, float k, int rgb) {
        if (k <= .01f) {
            return;
        }
        int n = pts.length;
        int[] c = new int[n], h = new int[n];
        for (int i = 0; i < n; i++) {
            float t = 1 - i / (float) (n - 1);
            c[i] = BossMesh.glow(BossMesh.mix(rgb, PALE, t * .7f), k * t * t);
            h[i] = BossMesh.glow(rgb, k * t * .45f);
        }
        var out = BossMesh.light(b, BossMesh.BEAM);
        RitualMesh.thread(out, ps.last(), eye, pts, width * 3.5f, h, FULL);
        RitualMesh.thread(out, ps.last(), eye, pts, width, c, FULL);
    }

    static void mote(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f at, float size, int rgb, float k) {
        if (k > .01f && size > .005f) {
            RitualMesh.billboard(BossMesh.light(b, BossMesh.MOTE), ps, view, at, size, 0, -1, BossMesh.glow(rgb, k), FULL);
        }
    }

    /** Iron filings on the ground, lying along the lines of a field, {@code size} across. */
    static void filings(PoseStack ps, MultiBufferSource b, float y, float size, float spin, float k) {
        if (k > .01f) {
            BossMesh.pool(BossMesh.light(b, Iron.tex("filings")), ps.last(), 0, y, 0, size, spin, BossMesh.glow(RED, k), FULL);
        }
    }
}
