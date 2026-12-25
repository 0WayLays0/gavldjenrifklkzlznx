package com.waylays.arcanes.client.render.nexus;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.waylays.arcanes.client.render.nexus.Film.on;
import static com.waylays.arcanes.client.render.nexus.Stage.mix;
import static com.waylays.arcanes.client.render.nexus.Stage.seen;

/** All that is seen in the film, at any one moment of it: what becomes of the place (see {@link Ruin}), the Nexus and its rings, chains, five others, a black sun, and whoever takes it (see {@link Puppet}). */
final class NexusArt {
    private static final ResourceLocation FACET = Stage.tex("facet"), CRACK = Stage.tex("crack"), TRIM = Stage.tex("trim"), RUNE = Stage.tex("rune"), IRON = Stage.tex("iron"), GLOW = Stage.tex("glow"), INK = Stage.tex("ink"),
            HALO = Stage.tex("halo"), WHITE = Stage.tex("white"), MARKS = Stage.tex("marks"), BROKEN = Stage.tex("marks_broken");
    private static final int VIOLET = 0xFF9A50FF, PALE = 0xFFE6D8FF, BLACK = 0xFF000000;

    private NexusArt() {}

    private static Vector3f v(float x, float y, float z) {
        return new Vector3f(x, y, z);
    }

    /** The whole picture. {@code skin}: whoever plays; {@code slim}: whether their arms are three wide. */
    static void draw(Stage s, ResourceLocation skin, boolean slim) {
        Ruin.draw(s);
        nexus(s);
        rings(s);
        Puppet me = new Puppet(s, pose(s, s.t), slim);
        s.fill = .20f;
        body(s, me, skin);
        others(s, skin, slim);
        s.fill = .06f;
        chains(s, me);
        s.fill = 0;
        sun(s, me);
        waves(s, me);
        dust(s);
        wisp(s, me);
        leaves(s, me);
    }

    /** The body as it is at {@code t}, its feet on the ground of the place while they are on the ground. */
    static float[] pose(Stage s, float t) {
        float[] p = Film.body(t, s.place.start);
        float stands = 1 - on(t, 12, 13) * (1 - on(t, Film.FALLS + .2f, Film.LANDS));
        p[Film.Y] += s.place.ground(p[Film.X], p[Film.Z]) * stands;
        return p;
    }

    // ---------------------------------------------------------------- the Nexus

    /** A crystal of six sides, taller than two people, in eighteen plates; from the first cry they stand apart, light between them. */
    private static void nexus(Stage s) {
        float t = s.t, broken = on(t, Film.CRACK - .02f, Film.CRACK + .12f), empty = on(t, Film.DROP - .5f, Film.STILL), quake = .05f * on(t, Film.RUMBLE, Film.RUMBLE + .3f), y = Stage.HEART_Y + .10f * Mth.sin(t * .9f) * (1 - empty);
        float beat = Film.nexus(t), open = broken * (.10f + .05f * Film.drift(t * 3, 4)) * (1 - .4f * empty) + .25f * on(t, 56, 59);
        float x = quake * Film.drift(t * 31, 1), z = quake * Film.drift(t * 29, 2), turn = t * .18f * (1 - broken) + .9f * broken;
        float[][] rows = {{-2.35f, .02f}, {-1.15f, .92f}, {1.05f, 1.02f}, {2.65f, .02f}};
        VertexConsumer glass = s.solid(FACET), light = s.glow(WHITE), veil = s.veil(CRACK);
        for (int r = 0; r < 3; r++) {
            for (int k = 0; k < 6; k++) {
                float a = turn + k * Mth.TWO_PI / 6, b = a + Mth.TWO_PI / 6, m = (a + b) / 2, h = Film.hash(r * 7 + k + 1), out = open * (.4f + 1.6f * h), up = open * 1.2f * (Film.hash(r * 5 + k + 30) - .5f);
                float ox = x + Mth.sin(m) * out, oz = z + Mth.cos(m) * out, lit = (k % 2 == 0 ? 1 : .78f) * (r == 1 ? .92f : 1);
                float y0 = y + rows[r][0] + up, y1 = y + rows[r + 1][0] + up, r0 = rows[r][1], r1 = rows[r + 1][1];
                Vector3f p0 = v(ox + Mth.sin(a) * r0, y0, oz + Mth.cos(a) * r0), p1 = v(ox + Mth.sin(b) * r0, y0, oz + Mth.cos(b) * r0), p2 = v(ox + Mth.sin(b) * r1, y1, oz + Mth.cos(b) * r1), p3 = v(ox + Mth.sin(a) * r1, y1, oz + Mth.cos(a) * r1);
                // Its own light: brightest in its middle; black glass where that dies
                float k0 = Mth.clamp((r == 0 ? .30f : r == 1 ? .62f : .95f) * beat * lit, 0, 1.2f), k1 = Mth.clamp((r == 0 ? .62f : r == 1 ? .95f : .35f) * beat * lit, 0, 1.2f);
                int dark = mix(0xFF241A3A, 0xFF3A3746, empty), hue = mix(mix(0xFFDCD2FF, 0xFFA05CFF, broken), 0xFF9A98AA, empty), c0 = mix(dark, hue, k0 * .85f), c1 = mix(dark, hue, k1 * .85f);
                float u = k * .37f;
                s.bare(glass, p0, p1, p2, p3, u, (y0 - y) * .5f + 2, u + .5f, (y1 - y) * .5f + 2, c0, c0, c1, c1);
                // A hair of light along each edge
                int edge = mix(BLACK, mix(0xFFE8E0FF, 0xFF8890A8, empty), (.25f + .5f * beat) * (1 - .6f * empty));
                ribbon(s, light, p0, p3, .022f, edge, edge);
                ribbon(s, light, p3, p2, .016f, edge, edge);
                if (broken > 0) {
                    int crack = seen(mix(0xFFFFFFFF, 0xFFB8B8CC, empty), broken * (.9f - .45f * empty));
                    float w = .012f;
                    p0.add(Mth.sin(m) * w, 0, Mth.cos(m) * w);
                    p1.add(Mth.sin(m) * w, 0, Mth.cos(m) * w);
                    p2.add(Mth.sin(m) * w, 0, Mth.cos(m) * w);
                    p3.add(Mth.sin(m) * w, 0, Mth.cos(m) * w);
                    s.bare(veil, p0, p1, p2, p3, u, (y0 - y) * .5f + 2, u + .5f, (y1 - y) * .5f + 2, crack, crack, crack, crack);
                }
            }
        }
        // What is in it, seen between its plates
        float heart = (.35f + .65f * beat) * (1 - empty);
        if (heart > .02f) {
            int c = mix(PALE, 0xFFC8A0FF, broken);
            for (int k = 0; k < 6; k++) {
                float a = -t * .5f + k * Mth.TWO_PI / 6, b = a + Mth.TWO_PI / 6, r = .40f * heart;
                Vector3f p0 = v(x + Mth.sin(a) * r, y - .1f, z + Mth.cos(a) * r), p1 = v(x + Mth.sin(b) * r, y - .1f, z + Mth.cos(b) * r), hi = v(x, y + 1.6f * heart, z), lo = v(x, y - 1.5f * heart, z);
                s.bare(s.solid(WHITE), p0, p1, hi, hi, 0, 0, 1, 1, c, c, 0xFFFFFFFF, 0xFFFFFFFF);
                s.bare(s.solid(WHITE), p0, p1, lo, lo, 0, 0, 1, 1, c, c, 0xFFFFFFFF, 0xFFFFFFFF);
            }
        }
        VertexConsumer g = s.glow(GLOW);
        int aura = mix(0xFFB8A8FF, 0xFF8A3CFF, broken);
        s.sprite(g, x, y, z, 4.2f, 0, mix(BLACK, aura, Math.min(1, .42f * beat) * (1 - empty)));
        s.sprite(g, x, y, z, 1.9f, 0, mix(BLACK, 0xFFFFFFFF, Math.min(1, .30f * beat) * (1 - empty)));
        // Splinters of it that never leave it
        for (int i = 0; i < 9; i++) {
            float a = i * 2.4f + t * (.25f + .05f * i) * (1 - empty) + empty * 3, r = 1.55f + .5f * Film.hash(i + 60) + broken * .4f, h = y - 1.8f + 3.8f * Film.hash(i + 70), l = .14f + .22f * Film.hash(i + 80);
            float fall = 4.9f * sq(Math.max(0, t - Film.FALLS - .1f * i));
            Vector3f at = v(Mth.sin(a) * r, Math.max(s.place.ground(Mth.sin(a) * r, Mth.cos(a) * r) + .12f, h - fall), Mth.cos(a) * r);
            for (int k = 0; k < 4; k++) {
                float b = k * Mth.HALF_PI + i, e = b + Mth.HALF_PI, w = l * .32f;
                Vector3f p0 = new Vector3f(at).add(Mth.sin(b) * w, 0, Mth.cos(b) * w), p1 = new Vector3f(at).add(Mth.sin(e) * w, 0, Mth.cos(e) * w);
                int c = mix(0xFF2C2244, mix(0xFFC8B8FF, 0xFFA05CFF, broken), .7f * beat * (k % 2 == 0 ? 1 : .7f));
                s.bare(glass, p0, p1, new Vector3f(at).add(0, l, 0), new Vector3f(at).add(0, l, 0), 0, 0, .2f, .3f, c, c, c, c);
                s.bare(glass, p0, p1, new Vector3f(at).add(0, -l * 1.3f, 0), new Vector3f(at).add(0, -l * 1.3f, 0), 0, 0, .2f, .3f, c, c, c, c);
            }
        }
    }

    private static float sq(float x) {
        return x * x;
    }

    /** A line of light from {@code a} to {@code b}, {@code w} to each side, turned to the eye. */
    private static void ribbon(Stage s, VertexConsumer c, Vector3f a, Vector3f b, float w, int ca, int cb) {
        Vector3f o = new Vector3f(b).sub(a).cross(new Vector3f(a).add(b).mul(.5f).sub(s.eye));
        if (o.lengthSquared() < 1.0E-9f) {
            return;
        }
        o.normalize().mul(w);
        s.bare(c, new Vector3f(a).sub(o), new Vector3f(a).add(o), new Vector3f(b).add(o), new Vector3f(b).sub(o), 0, 0, 1, 1, ca, ca, cb, cb);
    }

    /** Three hoops of dark metal, one in the other, cut with signs; at the end they come off one by one, fall and roll. */
    private static void rings(Stage s) {
        float t = s.t, now = Math.min(t, Film.DROP + 1.2f), wild = on(t, Film.CRACK, Film.CRACK + 1) * 1.1f + on(t, Film.SPHERE, Film.SURGE) * 1.6f;
        for (int k = 0; k < 3; k++) {
            float r = 2.25f + .48f * k, off = Film.RINGS + k * .55f, u = Math.max(0, t - off), h = Stage.HEART_Y, turn = now * (.35f + .12f * k) + (now > Film.CRACK ? (now - Film.CRACK) * wild * .5f : 0);
            Matrix4f m = new Matrix4f();
            float quake = .06f * on(t, Film.RUMBLE, Film.RUMBLE + .4f) * (u > 0 ? 0 : 1);
            if (u <= 0) {
                m.translate(quake * Film.drift(t * 27, k), h + quake * Film.drift(t * 25, k + 4), 0).rotateY(turn * (k == 1 ? -1 : 1) + k).rotateX(1.15f - .38f * k + .25f * Mth.sin(now * .4f + k)).rotateY(turn * 1.4f);
            } else {
                // Down on its edge, then over on its side, rolling
                float d = 4.9f * u * u, edge = r + .1f, y = Math.max(edge * Math.max(.05f, 1 - u * .40f) + .9f * Math.max(0, 1 - u * .5f), h - d), way = 1.0f + k * 2.2f, far = Math.max(0, u - .7f) * 2.6f;
                m.translate(Mth.sin(way) * far, y, Mth.cos(way) * far).rotateY(way).rotateX(Mth.HALF_PI * Mth.clamp(1.15f - u * .38f, .05f, 1)).rotateY(u * 2.2f + k);
            }
            hoop(s, m, r, .10f + .02f * k, .20f, t < Film.CRACK ? 0xFFCBB8FF : VIOLET, Math.min(1.1f, .25f + .9f * Film.nexus(t)) * (1 - .8f * on(t, Film.DROP, Film.STILL)));
        }
    }

    private static void hoop(Stage s, Matrix4f m, float r, float thick, float high, int hue, float k) {
        VertexConsumer c = s.solid(TRIM), g = s.glow(RUNE);
        int n = 48, sign = mix(BLACK, hue, k);
        Vector3f mid = m.transformPosition(v(0, 0, 0));
        for (int i = 0; i < n; i++) {
            float a = i * Mth.TWO_PI / n, b = a + Mth.TWO_PI / n;
            Vector3f[] q = new Vector3f[8];
            for (int j = 0; j < 8; j++) {
                float e = (j & 1) == 0 ? a : b, w = (j & 2) == 0 ? r - thick : r + thick;
                q[j] = m.transformPosition(v(Mth.sin(e) * w, (j & 4) == 0 ? -high : high, Mth.cos(e) * w));
            }
            Vector3f out = new Vector3f(q[2]).add(q[7]).mul(.5f).sub(mid).normalize(), up = new Vector3f(q[4]).sub(q[0]).normalize();
            float u0 = i * .5f, u1 = u0 + .5f;
            s.quad(c, q[2], q[3], q[7], q[6], u0, 1, u1, 1, u1, 0, u0, 0, 0xFFB8B0CC, out.x, out.y, out.z);
            s.quad(c, q[1], q[0], q[4], q[5], u0, 1, u1, 1, u1, 0, u0, 0, 0xFF8E86A6, -out.x, -out.y, -out.z);
            s.quad(c, q[4], q[5], q[7], q[6], u0, 0, u1, 0, u1, .3f, u0, .3f, 0xFFD8D0EC, up.x, up.y, up.z);
            s.quad(c, q[0], q[1], q[3], q[2], u0, 0, u1, 0, u1, .3f, u0, .3f, 0xFF7A7290, -up.x, -up.y, -up.z);
            if (i % 2 == 0 && k > .02f) {
                float u = (i / 2 * 3 % 8) / 8f;
                Vector3f o = new Vector3f(out).mul(.012f);
                s.bare(g, new Vector3f(q[2]).lerp(q[6], .12f).add(o), new Vector3f(q[3]).lerp(q[7], .12f).add(o), new Vector3f(q[7]).lerp(q[3], .12f).add(o), new Vector3f(q[6]).lerp(q[2], .12f).add(o), u, 0, u + .125f, 1, sign, sign, sign, sign);
            }
        }
    }

    // ---------------------------------------------------------------- who takes it

    private static void body(Stage s, Puppet me, ResourceLocation skin) {
        float t = s.t;
        me.draw(s.solid(skin), 0xFFFFFFFF, false);
        // The marks on them: there from the start; alight, broken, then black
        float lit = on(t, Film.LIT, Film.LIT + .9f), broken = on(t, Film.BREAKS, Film.BREAKS + .15f), black = on(t, Film.BLACK, Film.DROP), beat = .85f + .15f * Mth.sin(t * 17);
        if (black < 1) {
            float k = Mth.lerp(lit, .20f + .10f * on(t, Film.CRACK, Film.CRACK + 1), 1.0f * beat) * (1 - black);
            me.draw(s.glow(broken > .5f ? BROKEN : MARKS), mix(BLACK, mix(VIOLET, 0xFFE0C8FF, .5f * lit), k), true);
            if (lit > 0) {
                Vector3f h = me.heart();
                s.sprite(s.glow(GLOW), h.x, h.y, h.z, .9f + .5f * lit, 0, mix(BLACK, VIOLET, .55f * lit * (1 - black)));
            }
        }
        if (black > 0) {
            // Black: they no longer give light, they take it
            me.draw(s.veil(BROKEN), seen(0x050308, black), true);
            float last = black * (.30f + .25f * Film.hit(t, Film.DROP, 1.2f) + .10f * Mth.sin(t * 2.4f));
            me.draw(s.glow(MARKS), mix(BLACK, 0xFF3A1470, last * .5f), true);
        }
        float close = Math.max(on(t, 26.6f, 26.9f) * (1 - on(t, 35.7f, 35.8f)), on(t, 48.9f, 49.1f) * (1 - on(t, 54, 54.2f)));
        if (close > 0) {
            // They smile; for one moment they do not
            float smiles = t < 30 ? 1 - on(t, 27.25f, 27.6f) : on(t, 31.6f, 32.3f);
            me.mouth(s.solid(WHITE), smiles, close);
        }
    }

    /** Five others, as they are, colder; pulled out of shape when all is; four gone at a blow, the last one in no hurry. */
    private static void others(Stage s, ResourceLocation skin, boolean slim) {
        float t = s.t;
        if (t < Film.DOUBLES || t > Film.GONE + 1.2f) {
            return;
        }
        float wild = on(t, Film.SPHERE + .3f, Film.SURGE + .4f) * (1 - on(t, Film.DROP, Film.DROP + .3f));
        for (int i = 0; i < 5; i++) {
            float k = Film.there(i, t);
            float[] p = Film.other(i, t, s.place.start);
            float begins = Film.DOUBLES + .25f + i * .55f, ends = i == 0 ? Film.GONE : Film.STILL + .35f + .05f * i;
            // They come out of black smoke, and go back to it
            for (int e = 0; e < 2; e++) {
                float u = t - (e == 0 ? begins : ends);
                if (u > -.15f && u < 1.1f) {
                    for (int j = 0; j < 16; j++) {
                        float a = Film.hash(j + i * 20) * Mth.TWO_PI, r = (.25f + .75f * Film.hash(j + 40)) * (.3f + u * (e == 0 ? .5f : 1.1f)), h = 1.9f * Film.hash(j + 60) + u * .5f;
                        s.sprite(s.veil(INK), p[Film.X] + Mth.sin(a) * r, p[Film.Y] + h, p[Film.Z] + Mth.cos(a) * r, .30f + .3f * u, a + u, seen(0x0A0612, .85f * (1 - u / 1.1f)));
                    }
                }
            }
            if (k <= .02f) {
                continue;
            }
            Puppet q = new Puppet(s, p, slim).torn(wild * (.55f + .3f * Film.hash(i + 9)), i * 11 + 3);
            int tint = mix(0xFF8E86B4, 0xFF5A4C88, wild);
            if (k < .98f) {
                q.draw(s.veil(skin), seen(tint, k), false);
            } else {
                q.draw(s.solid(skin), tint, false);
            }
            // Lit from within by what makes them
            q.draw(s.glow(MARKS), mix(BLACK, VIOLET, (.35f + .35f * wild + .15f * Film.drift(t * 5, i)) * k * (i == 0 ? 1 - .7f * on(t, Film.DROP, Film.STILL) : 1)), true);
            if (wild > .05f) {
                // A copy of the copy, beside where it should be
                for (int e = -1; e <= 1; e += 2) {
                    float[] o = p.clone();
                    o[Film.X] += e * .22f * wild * (1 + Film.drift(t * 11, i + e));
                    o[Film.Y] += .10f * wild * Film.drift(t * 13, i * 3 + e);
                    new Puppet(s, o, slim).torn(wild, i * 5 + e).draw(s.glow(skin), mix(BLACK, e < 0 ? 0xFF6A2CC8 : 0xFF2C3CC8, .45f * wild), true);
                }
            }
        }
    }

    // ---------------------------------------------------------------- chains

    /** How long a link is, from one to the next. */
    private static final float LINK = .40f;

    /** A chain along {@code way}, only from {@code from} to {@code to} (0 to 1) of it; {@code signs} (0 to 1): how far its signs are lit; {@code gone} (0 to 1): how far it is dust. */
    private static void chain(Stage s, List<Vector3f> way, float from, float to, float size, float signs, float gone, int seed) {
        if (to - from < .002f || gone >= 1) {
            return;
        }
        float len = 0;
        float[] upTo = new float[way.size()];
        for (int i = 1; i < way.size(); i++) {
            len += way.get(i).distance(way.get(i - 1));
            upTo[i] = len;
        }
        float step = LINK * size;
        int n = (int) (len / step), i = 1;
        VertexConsumer iron = s.solid(IRON), g = s.glow(RUNE), ink = s.veil(INK);
        Vector3f side = null;
        for (int k = 0; k < n; k++) {
            float d = (k + .5f) * step;
            while (i + 1 < way.size() && upTo[i] < d) {
                i++;
            }
            Vector3f a = way.get(i - 1), b = way.get(i);
            Vector3f at = new Vector3f(a).lerp(b, Mth.clamp((d - upTo[i - 1]) / Math.max(.001f, upTo[i] - upTo[i - 1]), 0, 1)), y = new Vector3f(b).sub(a);
            if (d / len < from || d / len > to || y.lengthSquared() < 1.0E-8f) {
                continue;
            }
            y.normalize();
            if (side == null || Math.abs(side.dot(y)) > .95f) {
                side = Math.abs(y.y) > .9f ? v(1, 0, 0) : v(0, 1, 0);
            }
            Vector3f x = new Vector3f(y).cross(side).normalize(), z = new Vector3f(x).cross(y);
            side = z;
            float h = Film.hash(seed + k * 1.7f), left = 1 - Mth.clamp((gone * 1.6f - h * .6f), 0, 1);
            if (gone > 0) {
                // Link by link, black dust
                float u = Mth.clamp(gone * 1.6f - h * .6f, 0, 1);
                if (u > 0) {
                    for (int j = 0; j < 2; j++) {
                        float e = seed + k * 3 + j * 17;
                        s.sprite(ink, at.x + u * .9f * Film.drift(s.t * .6f, e), at.y - u * u * .8f + u * .5f * Film.hash(e + 1), at.z + u * .9f * Film.drift(s.t * .5f, e + 7), .09f * (1 - u) + .02f, e, seen(0x08040E, .95f * (1 - u)));
                    }
                }
                if (left <= .02f) {
                    continue;
                }
            }
            if (at.distanceSquared(s.eye) < (t0(s) ? 3.4f : 1.2f)) {
                continue;
            }
            link(s, iron, at, k % 2 == 0 ? x : z, y, k % 2 == 0 ? z : x, step * .70f * left, step * .27f * left, .040f * size * left);
            if (signs > 0 && k % 5 == 2) {
                float shows = Mth.clamp(signs * 1.3f - d / len * .9f - .1f * h, 0, .35f) / .35f;
                if (shows > 0) {
                    float u = ((seed + k) * 3 % 8) / 8f, w = .19f * size;
                    Vector3f r = s.right, up = s.up, c = new Vector3f(s.eye).sub(at).normalize().mul(.10f * size).add(at);
                    int hue = mix(BLACK, mix(VIOLET, 0xFFFFFFFF, .35f + .5f * Film.hit(shows, 0, .2f)), shows * (.85f + .15f * Film.drift(s.t * 6, k)) * left);
                    s.bare(g, v(c.x - r.x * w - up.x * w, c.y - r.y * w - up.y * w, c.z - r.z * w - up.z * w), v(c.x + r.x * w - up.x * w, c.y + r.y * w - up.y * w, c.z + r.z * w - up.z * w),
                            v(c.x + r.x * w + up.x * w, c.y + r.y * w + up.y * w, c.z + r.z * w + up.z * w), v(c.x - r.x * w + up.x * w, c.y - r.y * w + up.y * w, c.z - r.z * w + up.z * w), u, 0, u + .125f, 1, hue, hue, hue, hue);
                    s.sprite(s.glow(GLOW), at.x, at.y, at.z, .42f * size, 0, mix(BLACK, VIOLET, .35f * shows * left));
                }
            }
        }
    }

    /** While a hand or a face fills the picture, nothing passes before it. */
    private static boolean t0(Stage s) {
        return s.t > Film.HUSH && s.t < Film.SURGE || s.t > 30 && s.t < 32.3f || s.t > 34.2f && s.t < Film.DROP;
    }

    /** One link: a long hoop round {@code at}, lying along {@code y}, open along {@code z}: two bars, two ends, and near the eye its four corners cut. */
    private static void link(Stage s, VertexConsumer c, Vector3f at, Vector3f x, Vector3f y, Vector3f z, float half, float wide, float w) {
        boolean near = at.distanceSquared(s.eye) < 90;
        float cut = near ? wide * .62f : 0;
        for (int e = -1; e <= 1; e += 2) {
            bar(s, c, v(at.x + x.x * wide * e, at.y + x.y * wide * e, at.z + x.z * wide * e), y, x, z, half - cut, w);
            bar(s, c, v(at.x + y.x * half * e, at.y + y.y * half * e, at.z + y.z * half * e), x, y, z, wide - cut + (near ? 0 : w), w);
            for (int f = -1; near && f <= 1; f += 2) {
                Vector3f along = new Vector3f(y).mul(e).sub(new Vector3f(x).mul(f)).normalize(), out = new Vector3f(along).cross(z);
                float dx = f * (wide - cut * .5f), dy = e * (half - cut * .5f);
                bar(s, c, v(at.x + x.x * dx + y.x * dy, at.y + x.y * dx + y.y * dy, at.z + x.z * dx + y.z * dy), along, out, z, cut * .78f, w);
            }
        }
    }

    private static void bar(Stage s, VertexConsumer c, Vector3f at, Vector3f y, Vector3f x, Vector3f z, float half, float w) {
        for (int k = 0; k < 4; k++) {
            Vector3f n = k < 2 ? x : z, o = k < 2 ? z : x;
            float e = k % 2 == 0 ? 1 : -1, cx = at.x + n.x * w * e, cy = at.y + n.y * w * e, cz = at.z + n.z * w * e;
            // (what looks away is not drawn: half of all there is)
            if ((s.eye.x - cx) * n.x * e + (s.eye.y - cy) * n.y * e + (s.eye.z - cz) * n.z * e < 0) {
                continue;
            }
            Vector3f p0 = v(cx - y.x * half - o.x * w, cy - y.y * half - o.y * w, cz - y.z * half - o.z * w), p1 = v(cx - y.x * half + o.x * w, cy - y.y * half + o.y * w, cz - y.z * half + o.z * w),
                    p2 = v(cx + y.x * half + o.x * w, cy + y.y * half + o.y * w, cz + y.z * half + o.z * w), p3 = v(cx + y.x * half - o.x * w, cy + y.y * half - o.y * w, cz + y.z * half - o.z * w);
            s.quad(c, p0, p1, p2, p3, 0, half * 2, .25f, half * 2, .25f, 0, 0, 0, 0xFFA49CBC, n.x * e, n.y * e, n.z * e);
        }
    }

    private static List<Vector3f> line(Vector3f a, Vector3f b, float sag, float wave, float t, int seed) {
        List<Vector3f> way = new ArrayList<>();
        Vector3f on = new Vector3f(b).sub(a), side = new Vector3f(on).cross(0, 1, 0);
        if (side.lengthSquared() < 1.0E-4f) {
            side.set(1, 0, 0);
        }
        side.normalize();
        for (int i = 0; i <= 14; i++) {
            float u = i / 14f, h = Mth.sin(u * Mth.PI);
            way.add(new Vector3f(on).mul(u).add(a).add(0, -sag * h, 0).add(new Vector3f(side).mul(wave * h * Mth.sin(t * 11 + u * 9 + seed))));
        }
        return way;
    }

    private static void chains(Stage s, Puppet me) {
        float t = s.t;
        if (t < Film.CHAINS || t > Film.STILL + 2.2f) {
            return;
        }
        float gone = Mth.clamp((t - Film.STILL - .1f) / 1.6f, 0, 1), signs = on(t, Film.GLYPHS, Film.GLYPHS + 3.4f), tight = on(t, Film.SPHERE, Film.SPHERE + 1.2f), back = on(t, Film.RETURN, Film.LIT + .3f);
        Vector3f heart = me.heart();
        // Out of the floor: six, that go up round them and hold them
        for (int i = 0; i < 6; i++) {
            float a = i * Mth.TWO_PI / 6 + .3f, born = Film.CHAINS + .06f * i, grown = on(t, born, born + .55f), r = 2.5f + .5f * (i % 2);
            Vector3f root = v(Mth.sin(a) * r, s.place.ground(Mth.sin(a) * r, 7.2f + Mth.cos(a) * r) - .05f, 7.2f + Mth.cos(a) * r), hold = me.round(i % 3 == 0 ? .25f : i % 3 == 1 ? .50f : .72f, a - me0(s), 4.5f);
            // They first shoot past, then are drawn in
            Vector3f high = v(root.x * .5f, 3.4f, 7.2f + (root.z - 7.2f) * .5f);
            float wraps = on(t, born + .35f, born + .9f);
            List<Vector3f> way = new ArrayList<>();
            for (int k = 0; k <= 16; k++) {
                float u = k / 16f, q = 1 - u;
                Vector3f knee = new Vector3f(high).lerp(new Vector3f(root).add(hold).mul(.5f).add(0, .5f - .5f * tight, 0), wraps), end = new Vector3f(high).add(0, .8f, 0).lerp(hold, wraps);
                way.add(new Vector3f(root).mul(q * q).add(new Vector3f(knee).mul(2 * q * u)).add(new Vector3f(end).mul(u * u)));
            }
            chain(s, way, back, grown, 1, signs, gone, i * 31);
            spurt(s, root, t - born);
        }
        // About their body, turn upon turn
        float winds = on(t, Film.CHAINS + .55f, Film.CHAINS + 1.3f);
        if (winds > 0) {
            for (int e = 0; e < 2; e++) {
                List<Vector3f> way = new ArrayList<>();
                for (int k = 0; k <= 60; k++) {
                    float u = k / 60f;
                    way.add(me.round(.22f + .62f * u, (e == 0 ? 1 : -1) * u * 3.4f * Mth.TWO_PI + e * 3, (4.0f + 1.6f * Math.abs(Mth.sin(u * 40)) * .2f) * (1 - .55f * on(t, Film.LIT, Film.DROP))));
                }
                chain(s, way, 0, winds, .62f, signs, Math.max(gone, on(t, Film.LIT + .4f, Film.DROP) * .9f), 400 + e * 50);
            }
        }
        // To the walls and the vault: eight
        for (int i = 0; i < 8; i++) {
            if (i > 3 && t > Film.HUSH && t < Film.SURGE) {
                // (nothing before their face)
                continue;
            }
            float born = Film.BOLTS + .13f * i, goes = on(t, born, born + .32f), a = (i + .5f) * Mth.TWO_PI / 8 + .2f;
            Vector3f hold = switch (i) {
                case 0, 4 -> me.wrist(1);
                case 1, 5 -> me.wrist(-1);
                case 2 -> me.ankle(1);
                case 3 -> me.ankle(-1);
                default -> me.round(.8f, a, 3.5f);
            };
            Vector3f far = s.place.holds[i];
            // They let go of the stone, and turn on their master
            Vector3f end = new Vector3f(far).lerp(heart, sq(back)).add(new Vector3f(Mth.sin(t * 5 + i), Mth.cos(t * 4 + i), 0).mul(3.4f * back * (1 - back)));
            float sag = (1.0f - .95f * tight) * (1 - back) * Mth.clamp((t - born - .3f) * 2, 0, 1), wave = .5f * Film.hit(t, born + .3f, .25f) + .05f * tight * (1 - back) + 1.2f * back * (1 - back);
            chain(s, line(new Vector3f(hold).lerp(heart, back), end, sag, wave, t, i), 0, goes * (1 - .02f), 1.25f, signs, back > .97f ? 1 : 0, 100 + i * 37);
            if (goes >= 1) {
                spurt(s, far, t - born - .32f);
                float hole = s.place.firm[i] ? 0 : on(t, born + .2f, born + .5f) * (1 - on(t, Film.RETURN, Film.RETURN + .5f));
                if (hole > .02f) {
                    // No wall there: a rift in the air, that holds as well as one
                    s.sprite(s.glow(HALO), far.x, far.y, far.z, .95f * hole, t * .4f + i, mix(BLACK, VIOLET, .8f * hole));
                    for (int j = 0; j < 5; j++) {
                        s.sprite(s.veil(INK), far.x + .15f * Film.drift(t, j), far.y + .15f * Film.drift(t, j + 5), far.z, .55f * hole, j * 1.3f + t * .3f, seen(0x030106, .95f * hole));
                    }
                }
            }
        }
    }

    private static float me0(Stage s) {
        return Film.body(s.t, s.place.start)[Film.YAW] + Mth.PI;
    }

    /** Dust and black light where a chain comes out of the stone, or goes into it, {@code u} seconds ago. */
    private static void spurt(Stage s, Vector3f at, float u) {
        if (u < 0 || u > 1.1f) {
            return;
        }
        for (int j = 0; j < 9; j++) {
            float a = j * 2.4f, r = (.2f + .8f * Film.hash(j + at.x * 9)) * u * 1.3f;
            s.sprite(s.veil(INK), at.x + Mth.sin(a) * r, at.y + .1f + .9f * u * Film.hash(j + 4) - .8f * u * u, at.z + Mth.cos(a) * r, .18f + .35f * u, a, s.lit(seen(j % 2 == 0 ? 0x8C86A0 : 0x181020, .7f * (1 - u / 1.1f)), at.x, at.y, at.z, 0, 1, 0));
        }
        s.sprite(s.glow(GLOW), at.x, at.y + .1f, at.z, 1.2f, 0, mix(BLACK, VIOLET, .9f * (float) Math.exp(-u * 7)));
    }

    // ---------------------------------------------------------------- a black sun

    /** Over them, a ball in which there is nothing, and a thin ring of what light it has not had; then all of it goes into them. */
    private static void sun(Stage s, Puppet me) {
        float t = s.t;
        if (t < Film.SPHERE || t > Film.DROP + .1f) {
            return;
        }
        float in = on(t, Film.SPHERE, Film.SPHERE + 1.6f), goes = on(t, Film.RETURN + .3f, Film.BLACK), r = (2.2f * in + .7f * on(t, Film.SURGE, Film.SURGE + .3f) + .06f * Film.drift(t * 6, 1)) * (1 - goes), x = 0, y = Mth.clamp(s.place.ceiling - 3.1f, 6.4f, 7.9f) + .1f * Mth.sin(t), z = Film.HANG_Z;
        if (r > .02f) {
            VertexConsumer c = s.solid(WHITE);
            int n = 20, m = 12;
            for (int i = 0; i < m; i++) {
                for (int k = 0; k < n; k++) {
                    float e0 = -Mth.HALF_PI + i * Mth.PI / m, e1 = e0 + Mth.PI / m, a0 = k * Mth.TWO_PI / n, a1 = a0 + Mth.TWO_PI / n;
                    s.bare(c, ball(x, y, z, r, a0, e0), ball(x, y, z, r, a1, e0), ball(x, y, z, r, a1, e1), ball(x, y, z, r, a0, e1), 0, 0, 1, 1, BLACK, BLACK, BLACK, BLACK);
                }
            }
            VertexConsumer g = s.glow(HALO);
            float beat = 1 + .10f * Film.drift(t * 8, 2);
            s.sprite(g, x, y, z, r * 1.62f, t * .2f, mix(BLACK, 0xFFFFFFFF, .85f * beat));
            s.sprite(g, x, y, z, r * 1.75f, -t * .3f, mix(BLACK, VIOLET, .9f * beat));
            s.sprite(s.glow(GLOW), x, y, z, r * 3.4f, 0, mix(BLACK, 0xFF5A1EC8, .5f * beat));
            // What it draws to it
            for (int i = 0; i < 60; i++) {
                float u = (Film.hash(i + 200) + t * (.25f + .3f * Film.hash(i + 210))) % 1, q = r * (1.05f + 2.6f * (1 - u)), a = i * 2.4f + u * 5 + t * .5f, e = (Film.hash(i + 220) - .5f) * 1.6f * (1 - .6f * u);
                Vector3f p = ball(x, y, z, q, a, e);
                if (i % 3 == 0) {
                    s.sprite(s.glow(WHITE), p.x, p.y, p.z, .03f + .03f * u, a, mix(BLACK, i % 2 == 0 ? VIOLET : 0xFFFFFFFF, .8f * u));
                } else {
                    s.sprite(s.veil(INK), p.x, p.y, p.z, (.42f - .22f * u) * Math.min(1, r), a, seen(0x06030C, .75f * Math.min(1, u * 3)));
                }
            }
        }
        // Into their chest, in one long fall
        float falls = on(t, Film.RETURN + .1f, Film.RETURN + .7f) * (1 - on(t, Film.BLACK + .2f, Film.DROP));
        if (falls > .01f) {
            Vector3f to = me.heart();
            for (int i = 0; i < 110; i++) {
                float u = (Film.hash(i + 300) + t * (.9f + .5f * Film.hash(i + 310))) % 1, a = i * 2.4f + u * 7 - t * 2, q = (.95f * (1 - u) * (1 - u) + .10f) * (.4f + .6f * Film.hash(i + 320)), w = u * u * (3 - 2 * u);
                float px = Mth.lerp(w, x, to.x) + Mth.sin(a) * q, py = Mth.lerp(u, y - r * .5f, to.y), pz = Mth.lerp(w, z, to.z) + Mth.cos(a) * q + .8f * Mth.sin(u * Mth.PI) * -1;
                if (i % 4 == 0) {
                    s.sprite(s.glow(WHITE), px, py, pz, .028f, a, mix(BLACK, i % 8 == 0 ? 0xFFFFFFFF : VIOLET, .9f * falls));
                } else {
                    s.sprite(s.veil(INK), px, py, pz, .30f - .16f * u, a, seen(0x05020A, .88f * falls * Math.min(1, u * 4)));
                }
            }
            s.sprite(s.glow(HALO), to.x, to.y, to.z, .55f + .1f * Film.drift(t * 12, 1), t * 3, mix(BLACK, VIOLET, falls));
        }
    }

    private static Vector3f ball(float x, float y, float z, float r, float a, float e) {
        return v(x + Mth.sin(a) * Mth.cos(e) * r, y + Mth.sin(e) * r, z + Mth.cos(a) * Mth.cos(e) * r);
    }

    // ---------------------------------------------------------------- waves, dust, a hand

    private static void waves(Stage s, Puppet me) {
        float t = s.t;
        // The first cry of the Nexus: black, along the ground and through the air
        ring(s, 0, 0, t - Film.CRACK - .15f, 14, 1.5f, 3.4f, 0x07030E, VIOLET, 1);
        ring(s, 0, 0, t - Film.CRACK - 1.0f, 11, 1.3f, 2.0f, 0x07030E, VIOLET, .6f);
        // What answers theirs
        ring(s, 0, Film.HANG_Z, t - Film.DROP, 26, .55f, 4.5f, 0x040208, 0xFFFFFFFF, 1);
        ring(s, 0, Film.HANG_Z, t - Film.DROP - .22f, 20, .6f, 2.2f, 0x040208, VIOLET, .8f);
        float u = t - Film.DROP;
        if (u >= 0 && u < 1.2f) {
            Vector3f h = me.middle();
            s.sprite(s.glow(HALO), h.x, h.y, h.z, .6f + 17 * u, u, mix(BLACK, 0xFFFFFFFF, .9f * (1 - u / 1.2f)));
            s.sprite(s.glow(GLOW), h.x, h.y, h.z, 3 + 6 * u, 0, mix(BLACK, 0xFFE0CCFF, (float) Math.exp(-u * 3)));
        }
        // Their weight on the floor
        ring(s, 0, Film.HANG_Z, t - Film.LANDS, 3.4f, .8f, .5f, 0x5A5468, 0xFF000000, .5f);
    }

    /** A wave from (x, z), {@code u} seconds old, that goes {@code far} at first; {@code high}: how tall. */
    private static void ring(Stage s, float x, float z, float u, float far, float life, float high, int ink, int hue, float k) {
        if (u < 0 || u > life * 2) {
            return;
        }
        float r = far * (1 - (float) Math.exp(-u * 1.9f / life)) * 1.15f + .3f, left = 1 - u / (life * 2);
        int n = 44, c0 = mix(BLACK, hue, k * left * left);
        VertexConsumer g = s.glow(WHITE), v = s.veil(INK);
        for (int i = 0; i < n; i++) {
            float a = i * Mth.TWO_PI / n, b = a + Mth.TWO_PI / n, w = .22f + .5f * u;
            Vector3f p0 = v(x + Mth.sin(a) * (r - w), .06f, z + Mth.cos(a) * (r - w)), p1 = v(x + Mth.sin(b) * (r - w), .06f, z + Mth.cos(b) * (r - w)), p2 = v(x + Mth.sin(b) * r, .06f, z + Mth.cos(b) * r), p3 = v(x + Mth.sin(a) * r, .06f, z + Mth.cos(a) * r);
            s.bare(g, p0, p1, p2, p3, 0, 0, 1, 1, BLACK, BLACK, c0, c0);
            if (hue != BLACK) {
                Vector3f q0 = new Vector3f(p3).add(0, high * left * (.7f + .5f * Film.hash(i + 5)), 0), q1 = new Vector3f(p2).add(0, high * left * (.7f + .5f * Film.hash((i + 1) % n + 5)), 0);
                int half = mix(BLACK, hue, .45f * k * left);
                s.bare(g, p3, p2, q1, q0, 0, 0, 1, 1, half, half, BLACK, BLACK);
            }
            for (int j = 0; j < 3; j++) {
                float h = Film.hash(i * 3 + j + 90), o = r - .2f - 1.3f * Film.hash(i * 5 + j) * Math.min(1, u * 2);
                float px = x + Mth.sin(a + h * .1f) * o, pz = z + Mth.cos(a + h * .1f) * o, py = .15f + high * h * left;
                s.sprite(v, px, py, pz, (.45f + .55f * h) * (.5f + u), h * 6 + u, hue == BLACK ? s.lit(seen(ink, .55f * left * k), px, py, pz, 0, 1, 0) : seen(ink, .85f * left * k));
            }
        }
    }

    /** What hangs in the air of an old hall; and what comes down when it falls. */
    private static void dust(Stage s) {
        float t = s.t, now = t < Film.STILL ? t : Film.STILL + (Math.min(t, Film.FALLS) - Film.STILL) * .06f + Math.max(0, t - Film.FALLS);
        VertexConsumer c = s.solid(WHITE);
        for (int i = 0; i < 150; i++) {
            float a = Film.hash(i + 500) * Mth.TWO_PI + now * .02f, r = 1.5f + 12 * Film.hash(i + 510), y = (Film.hash(i + 520) * 8 + now * (.10f - .16f * Film.hash(i + 530)) + 80) % 8;
            float x = Mth.sin(a) * r + .3f * Film.drift(now * .3f, i), z = Mth.cos(a) * r + .3f * Film.drift(now * .28f, i + 9);
            s.sprite(c, x, y, z, .012f + .012f * Film.hash(i + 540), i, s.lit(0xFFD8D0E8, x, y, z, 0, 0, 0));
        }
        float falls = on(t, Film.RUMBLE, Film.RUMBLE + 1.5f);
        if (falls > 0) {
            VertexConsumer v = s.veil(INK);
            for (int i = 0; i < 130; i++) {
                float a = Film.hash(i + 600) * Mth.TWO_PI, r = 15.5f * Mth.sqrt(Film.hash(i + 610)), u = (Film.hash(i + 620) + t * .42f) % 1, x = Mth.sin(a) * r, z = Mth.cos(a) * r, y = 14 * (1 - u * u);
                if (i < 70) {
                    s.sprite(c, x, y, z, .03f + .05f * Film.hash(i + 630), i + t * 3, s.lit(0xFF8E88A0, x, y, z, 0, 1, 0));
                } else {
                    // Clouds of it along the floor, higher and higher
                    float k = on(t, Film.TUMBLE, 58) * .55f, h = .4f + 3.6f * Film.hash(i + 640) * on(t, Film.TUMBLE + 1, 60);
                    s.sprite(v, x, h, z, 1.3f + 1.6f * Film.hash(i + 650), a + t * .15f, s.lit(seen(0x9A94AC, k), x, h, z, 0, 1, 0));
                }
            }
        }
    }

    /** Back on the ground: at the ends of their fingers, for a moment, a little of it. */
    private static void wisp(Stage s, Puppet me) {
        float u = s.t - Film.WISP, k = on(s.t, Film.WISP, Film.WISP + .35f) * (1 - on(s.t, 48.2f, 48.7f));
        if (k <= .01f) {
            return;
        }
        Vector3f f = me.fingers(-1);
        for (int i = 0; i < 26; i++) {
            float q = (Film.hash(i + 700) + u * (.8f + .5f * Film.hash(i + 710))) % 1, a = i * 2.4f + u * 3 + q * 3, r = .055f * (1 - q) + .02f;
            float x = f.x + Mth.sin(a) * r, y = f.y + .02f + .34f * q, z = f.z + Mth.cos(a) * r;
            if (i % 5 == 0) {
                s.sprite(s.glow(WHITE), x, y, z, .007f, a, mix(BLACK, VIOLET, k * (1 - q)));
            } else {
                s.sprite(s.veil(INK), x, y, z, .075f * (1 - q * .7f), a, seen(0x05020A, .92f * k * (1 - q)));
            }
        }
        s.sprite(s.glow(GLOW), f.x, f.y + .06f, f.z, .30f, 0, mix(BLACK, 0xFF5A1EC8, .45f * k));
    }

    /** They walk out of it with a little black still about them. */
    private static void leaves(Stage s, Puppet me) {
        float k = on(s.t, 49, 52);
        if (k <= 0) {
            return;
        }
        for (int i = 0; i < 22; i++) {
            float q = (Film.hash(i + 800) + s.t * (.30f + .2f * Film.hash(i + 810))) % 1;
            Vector3f p = me.round(.15f + .75f * Film.hash(i + 820), i * 2.4f, 3.2f).add(0, .5f * q, 0);
            s.sprite(s.veil(INK), p.x, p.y, p.z, .13f * (1 - .5f * q), i, seen(0x07040C, .55f * k * Math.min(1, q * 5) * (1 - q)));
        }
    }
}
