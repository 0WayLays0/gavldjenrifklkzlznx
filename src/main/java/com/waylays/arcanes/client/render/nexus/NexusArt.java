package com.waylays.arcanes.client.render.nexus;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.TokenRender;
import com.waylays.arcanes.client.render.umbra.Dark;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.waylays.arcanes.client.render.nexus.Film.hash;
import static com.waylays.arcanes.client.render.nexus.Film.hit;
import static com.waylays.arcanes.client.render.nexus.Film.on;
import static com.waylays.arcanes.client.render.nexus.Stage.mix;
import static com.waylays.arcanes.client.render.nexus.Stage.seen;

/**
 * All that is seen in the film, at any one moment of it: the Nexus and what is seen in it, its chains, the black that climbs whoever takes it, five others, a sphere, two walls, a coin (and what the
 * place does: see {@link Ruin}; and whoever plays: see {@link Puppet}). Little at a time, and all of it black, white, or grey: what colour there is, is theirs.
 */
final class NexusArt {
    private static final ResourceLocation FACET = Stage.tex("facet"), RUNE = Stage.tex("rune"), IRON = Stage.tex("iron"), GLOW = Stage.tex("glow"), INK = Stage.tex("ink"), HALO = Stage.tex("halo"), WHITE = Stage.tex("white"),
            GUARD = Stage.tex("guard");
    private static final int PALE = 0xFFE8ECF8, BLACK = 0xFF000000, SOOT = 0x050507;
    /** The crystal's rows: how high from its middle, how wide. */
    private static final float[][] ROWS = {{-2.35f, .02f}, {-1.5f, .88f}, {1.05f, 1.02f}, {2.65f, .02f}};
    /** How far its front is from its middle where a hand is laid on it. */
    private static final float FACE = .7806f;
    /** Where a hand is laid on it, then where each chain comes out: which way round, how high from its middle. */
    private static final float[] TOUCHED = {.42f, -1.11f};
    private static final float[][] WOUNDS = {{.66f, .30f}, {-.66f, .30f}, {.74f, -1.05f}, {-.62f, -1.05f}, {.10f, .98f}, {1.12f, .80f}, {1.08f, -.35f}};
    /** What the lines to them go by: round its front, not across it (someone is seen in there). */
    private static final float[][] BY = {{.56f, -.50f}, {-.60f, -1.0f}, {.60f, -1.15f}, {-.10f, -1.30f}, {.50f, .25f}, {.80f, -.30f}, {.80f, -.80f}};

    private NexusArt() {}

    private static Vector3f v(float x, float y, float z) {
        return new Vector3f(x, y, z);
    }

    /** The whole picture. {@code skin}: whoever plays; {@code slim}: whether their arms are three wide. */
    static void draw(Stage s, ResourceLocation skin, boolean slim) {
        Ruin.draw(s);
        Puppet me = new Puppet(s, pose(s, s.t), slim);
        nexus(s, skin, slim);
        ring(s);
        body(s, me, skin);
        others(s, skin, slim);
        chains(s, me);
        sphere(s, me);
        waves(s);
        walls(s);
        coin(s, slim);
        dust(s);
    }

    /** The body as it is at {@code t}, its feet on the ground of the place while they are on the ground. */
    static float[] pose(Stage s, float t) {
        float[] p = Film.body(t, s.place.start);
        float stands = 1 - on(t, Film.LOOSE, Film.LOOSE + 1.5f) * (1 - on(t, Film.FALLS + .2f, Film.LANDS));
        // (the ground is as it is under the Nexus where one stands to touch it: a hand has to meet it)
        p[Film.Y] += Mth.lerp(on(t, 19, 21) * (1 - on(t, Film.THROWN, Film.THROWN + .6f)), s.place.ground(p[Film.X], p[Film.Z]), 0) * stands;
        return p;
    }

    // ---------------------------------------------------------------- the Nexus

    /** A place on the crystal, from its middle: which way round, how high; {@code out} from its face. */
    private static Vector3f skin(Stage s, float a, float y, float out) {
        int r = y < ROWS[1][0] ? 0 : y < ROWS[2][0] ? 1 : 2;
        float wide = Mth.lerp(Mth.clamp((y - ROWS[r][0]) / (ROWS[r + 1][0] - ROWS[r][0]), 0, 1), ROWS[r][1], ROWS[r + 1][1]), sixth = Mth.TWO_PI / 6, off = a - Film.turn(s.t), mid = (Mth.floor(off / sixth) + .5f) * sixth;
        float d = wide * Mth.cos(sixth / 2) / Mth.cos(off - mid) + out;
        return v(Mth.sin(a) * d, s.high + y, Mth.cos(a) * d);
    }

    /** How far its front is a window: it is once it has stopped before them. */
    private static float window(float t) {
        return on(t, 20.4f, 21.2f) * (1 - on(t, Film.DROP - .4f, Film.DROP));
    }

    /** A crystal of six sides, black, that light runs along; whoever stands before it is in it; where it was touched it breaks. In the end it is only glass, and falls. */
    private static void nexus(Stage s, ResourceLocation skin, boolean slim) {
        float t = s.t, beat = Film.nexus(t), empty = on(t, Film.DROP - .3f, Film.DROP + .6f), turn = Film.turn(t), window = window(t), level = s.high + Mth.lerp(Film.emptied(t), 2.8f, -2.5f);
        VertexConsumer glass = s.solid(FACET), veil = s.veil(FACET), light = s.glow(WHITE);
        for (int r = 0; r < 3; r++) {
            for (int k = 0; k < 6; k++) {
                float a = turn + k * Mth.TWO_PI / 6, b = a + Mth.TWO_PI / 6, m = (a + b) / 2, side = k % 2 == 0 ? 1 : .72f;
                float r0 = ROWS[r][1], r1 = ROWS[r + 1][1], y0 = s.high + ROWS[r][0], y1 = s.high + ROWS[r + 1][0];
                Vector3f[] q = {v(Mth.sin(a) * r0, y0, Mth.cos(a) * r0), v(Mth.sin(b) * r0, y0, Mth.cos(b) * r0), v(Mth.sin(b) * r1, y1, Mth.cos(b) * r1), v(Mth.sin(a) * r1, y1, Mth.cos(a) * r1)};
                if (t > Film.FALLS) {
                    falls(s, q, m, r * 6 + k);
                }
                float k0 = Mth.clamp((r == 0 ? .25f : r == 1 ? .45f : .85f) * beat * side, 0, 1), k1 = Mth.clamp((r == 0 ? .45f : r == 1 ? .85f : .30f) * beat * side, 0, 1);
                int dark = mix(0xFF101014, 0xFF4A4A54, empty * side), c0 = mix(dark, 0xFFC4CADC, k0 * .42f), c1 = mix(dark, 0xFFC4CADC, k1 * .42f);
                // Its picture lies flat on each side, as wide below as above
                float u = k * .37f + .25f, v0 = 2 - ROWS[r][0] * .5f, v1 = 2 - ROWS[r + 1][0] * .5f;
                boolean front = r == 1 && k == 5 && window > 0;
                if (front) {
                    int clear = (int) (255 * Mth.lerp(window, 1, .16f)) << 24 | 0xFFFFFF;
                    c0 &= clear;
                    c1 &= clear;
                }
// What is in it goes down as it climbs whoever takes it: over that, it is only glass
                VertexConsumer c = front ? veil : glass;
                float f = Mth.clamp((level - y0) / (y1 - y0), 0, 1);
                if (f >= 1 || t > Film.FALLS) {
                    f = t > Film.FALLS ? 0 : 1;
                }
                int alpha = c0 & 0xFF000000, e0 = mix(0xFF4C505C, 0xFFD4DAEA, k0 * .5f) & 0xFFFFFF | alpha, e1 = mix(0xFF4C505C, 0xFFD4DAEA, k1 * .5f) & 0xFFFFFF | alpha;
                Vector3f m0 = new Vector3f(q[0]).lerp(q[3], f), m1 = new Vector3f(q[1]).lerp(q[2], f);
                float rf = Mth.lerp(f, r0, r1) * .25f, vf = Mth.lerp(f, v0, v1);
                if (f > 0) {
                    int top = mix(c0, c1, f);
                    s.flat(c, q[0], q[1], m1, m0, u - r0 * .25f, v0, u + r0 * .25f, v0, u + rf, vf, u - rf, vf, c0, c0, top, top);
                }
                if (f < 1) {
                    int low = mix(e0, e1, f);
                    s.flat(c, m0, m1, q[2], q[3], u - rf, vf, u + rf, vf, u + r1 * .25f, v1, u - r1 * .25f, v1, low, low, e1, e1);
                    if (f > 0) {
                        ribbon(s, light, m0, m1, .022f, PALE, PALE);
                    }
                }
                // A hair of light along each edge
                int edge = mix(BLACK, PALE, (.16f + .60f * Math.min(1, beat)) * (1 - .75f * empty));
                ribbon(s, light, q[0], q[3], .014f, edge, edge);
                ribbon(s, light, q[3], q[2], .011f, edge, edge);
            }
        }
        float aura = Math.min(.50f, .34f * beat) * (1 - empty), pulse = Film.beat(t);
        s.sprite(s.glow(GLOW), 0, s.high, 0, 3.4f + .9f * pulse, 0, mix(BLACK, PALE, aura));
        if (pulse > .02f && !Film.own(t)) {
            // It beats: a ring goes out of it each time
            s.sprite(s.glow(HALO), 0, s.high, 0, 1.6f + 1.9f * (1 - pulse), 0, mix(BLACK, PALE, .34f * pulse * on(t, 12, 20)));
        }
        // Whoever stands before it, in it
        if (window > .3f && (t < Film.CRACK + .5f || t > Film.THROWN + .3f && t < Film.DOUBLES + .7f)) {
            float[] p = Film.reflection(t, s.place.start, FACE, s.high - 2.0f);
            Puppet you = new Puppet(s, p, slim).straight();
            // Only what is behind the glass of it: not what would come out below
            float low = (s.high + ROWS[1][0] - p[Film.Y]) / Puppet.PX - .5f, left = 1 - on(t, Film.DOUBLES, Film.DOUBLES + .6f);
            s.fill = .16f + .10f * on(t, Film.THROWN, 36);
            you.draw(s.solid(skin), 0xFFB4B8C8, Puppet.LIT, Mth.lerp(left, 36, low), -1);
            s.fill = 0;
        }
        wounds(s, beat, empty);
    }

    /** One of its eighteen plates, once nothing holds them: down, out a little, flat on the ground. */
    private static void falls(Stage s, Vector3f[] q, float m, int i) {
        Vector3f mid = v(0, 0, 0);
        for (Vector3f c : q) {
            mid.add(c);
        }
        mid.mul(.25f);
        float u = Math.max(0, s.t - Film.FALLS - .15f - .25f * hash(i + 1)), way = .5f + 1.1f * hash(i + 20), x = Mth.sin(m) * way, z = Mth.cos(m) * way, low = s.place.ground(mid.x + x, mid.z + z) + .03f + .05f * hash(i + 40);
        float k = Mth.clamp(4.9f * u * u / Math.max(.1f, mid.y - low), 0, 1);
        Quaternionf over = new Quaternionf().rotationAxis(-Mth.HALF_PI * k, Mth.cos(m), 0, -Mth.sin(m));
        Vector3f to = v(mid.x + x * k, Mth.lerp(k, mid.y, low), mid.z + z * k);
        // It goes as they go, into the same smoke
        float left = 1 - on(s.t, Film.SMOKE, Film.SMOKE + .5f);
        smokes(s, to, i);
        for (Vector3f c : q) {
            over.transform(c.sub(mid)).mul(left).add(to);
        }
    }

    /** What is left of the Nexus goes in smoke at {@code at}, when they do. */
    private static void smokes(Stage s, Vector3f at, int seed) {
        float u = s.t - Film.SMOKE;
        if (u < 0 || u > 1.7f) {
            return;
        }
        for (int j = 0; j < 3; j++) {
            float h = hash(seed * 3 + j + 700), a = h * Mth.TWO_PI, q = Mth.clamp(u / (.8f + .8f * h), 0, 1);
            s.sprite(s.veil(INK), at.x + Mth.sin(a) * .5f * h * (1 + u), at.y + .1f + (.35f + .5f * h) * u, at.z + Mth.cos(a) * .5f * h * (1 + u), .24f + .26f * u, a + u, seen(SOOT, .85f * (1 - q) * Math.min(1, u * 8)));
        }
    }

    /** Where it is broken: lines of light from where it was touched to each place a chain comes out of, and there, a rift that opens before the chain does. */
    private static void wounds(Stage s, float beat, float empty) {
        float t = s.t, left = 1 - on(t, Film.HUSH, Film.DROP);
        if (t < Film.CRACK || left <= 0) {
            return;
        }
        VertexConsumer light = s.glow(WHITE);
        for (int i = 0; i < WOUNDS.length; i++) {
            float grown = on(t, Film.CRACK + .08f * i, Film.CRACK + .9f + .10f * i), sharp = .55f + .45f * Math.min(1, beat);
            int hue = mix(BLACK, PALE, sharp * left);
            Vector3f was = null;
            for (int k = 0; k <= 8; k++) {
                float u = Math.min(k / 8f, grown), h = Mth.sin(u * Mth.PI), q = u < .5f ? u * 2 : u * 2 - 1;
                float[] p0 = u < .5f ? TOUCHED : BY[i], p1 = u < .5f ? BY[i] : WOUNDS[i];
                Vector3f at = skin(s, Mth.lerp(q, p0[0], p1[0]) + .10f * h * (hash(i * 9 + k) - .5f), Mth.lerp(q, p0[1], p1[1]) + .26f * h * (hash(i * 9 + k + 50) - .5f), .012f);
                if (was != null) {
                    ribbon(s, light, was, at, .011f, hue, hue);
                }
                was = at;
                if (u >= grown) {
                    break;
                }
            }
            // The rift: it lights, it opens, and stays open for as long as something comes out of it
            float born = Film.CHAINS[i], opens = on(t, born - .75f, born - .05f) * left;
            if (opens > .01f) {
                Vector3f up = skin(s, WOUNDS[i][0], WOUNDS[i][1] + .30f * opens, .02f), low = skin(s, WOUNDS[i][0], WOUNDS[i][1] - .30f * opens, .02f), l = skin(s, WOUNDS[i][0] - .10f * opens, WOUNDS[i][1], .02f), r = skin(s, WOUNDS[i][0] + .10f * opens, WOUNDS[i][1], .02f);
                s.bare(s.solid(WHITE), low, r, up, l, 0, 0, 1, 1, BLACK, BLACK, BLACK, BLACK);
                int rim = mix(BLACK, 0xFFFFFFFF, opens);
                ribbon(s, light, low, r, .018f, rim, rim);
                ribbon(s, light, r, up, .018f, rim, rim);
                ribbon(s, light, up, l, .018f, rim, rim);
                ribbon(s, light, l, low, .018f, rim, rim);
                Vector3f at = skin(s, WOUNDS[i][0], WOUNDS[i][1], .10f);
                s.sprite(s.glow(GLOW), at.x, at.y, at.z, .75f, 0, mix(BLACK, PALE, (.75f * on(t, born - .75f, born - .1f) * (1 - on(t, born, born + .7f)) + .15f) * left));
            }
        }
    }

    /** A line of light from {@code a} to {@code b}, {@code w} to each side, turned to the eye. */
    static void ribbon(Stage s, VertexConsumer c, Vector3f a, Vector3f b, float w, int ca, int cb) {
        Vector3f o = new Vector3f(b).sub(a).cross(new Vector3f(a).add(b).mul(.5f).sub(s.eye));
        if (o.lengthSquared() < 1.0E-9f) {
            return;
        }
        o.normalize().mul(w);
        s.bare(c, new Vector3f(a).add(o), new Vector3f(a).sub(o), new Vector3f(b).sub(o), new Vector3f(b).add(o), 0, 0, 1, 1, ca, ca, cb, cb);
    }

    /** One hoop of dark metal over it, like a crown, cut with its signs; it falls when it does. */
    private static void ring(Stage s) {
        float t = s.t, now = Math.min(t, Film.DROP), r = 1.9f, u = Math.max(0, t - Film.FALLS - .1f), low = on(t, 15.6f, 20);
        Matrix4f m = new Matrix4f();
        if (u <= 0) {
            m.translate(0, s.high + .55f + .75f * low, 0).rotateY(now * .3f).rotateX(.24f - .16f * low).rotateY(now * .25f);
        } else {
            // On its edge, then over on its side
            float y = Math.max((r + .08f) * Mth.clamp(1.05f - u * .55f, .06f, 1), s.high + 1.3f - 4.9f * u * u) + s.place.ground(-1.6f, -1.2f);
            m.translate(-1.6f * Math.min(1, u * .8f), y, -1.2f * Math.min(1, u * .8f)).rotateY(.6f).rotateX(Mth.HALF_PI * Mth.clamp(1.05f - u * .55f, .03f, 1)).rotateY(u * 1.6f * (1 - .25f * Math.min(u, 2)));
        }
        float thin = 1 - on(t, Film.SMOKE, Film.SMOKE + .5f);
        for (int i = 0; i < 12; i++) {
            smokes(s, m.transformPosition(v(Mth.sin(i * Mth.TWO_PI / 12) * r, 0, Mth.cos(i * Mth.TWO_PI / 12) * r)), 40 + i);
        }
        if (thin <= .01f) {
            return;
        }
        VertexConsumer c = s.solid(IRON), g = s.glow(RUNE);
        int n = 40, sign = mix(BLACK, PALE, Math.min(.9f, .15f + .8f * Film.nexus(t)) * (1 - on(t, Film.HUSH, Film.DROP)));
        Vector3f mid = m.transformPosition(v(0, 0, 0));
        Vector3f[] q = new Vector3f[8];
        for (int i = 0; i < n; i++) {
            float a = i * Mth.TWO_PI / n, b = a + Mth.TWO_PI / n;
            for (int j = 0; j < 8; j++) {
                float e = (j & 1) == 0 ? a : b, w = (j & 2) == 0 ? r - .07f * thin : r + .07f * thin;
                q[j] = m.transformPosition(v(Mth.sin(e) * w, (j & 4) == 0 ? -.13f * thin : .13f * thin, Mth.cos(e) * w));
            }
            Vector3f out = new Vector3f(q[2]).add(q[7]).mul(.5f).sub(mid).normalize(), up = new Vector3f(q[4]).sub(q[0]).normalize();
            float u0 = i * .5f, u1 = u0 + .5f;
            s.quad(c, q[2], q[3], q[7], q[6], u0, .25f, u1, .25f, u1, 0, u0, 0, 0xFF8A8C98, out.x, out.y, out.z);
            s.quad(c, q[1], q[0], q[4], q[5], u0, .25f, u1, .25f, u1, 0, u0, 0, 0xFF74767F, -out.x, -out.y, -out.z);
            s.quad(c, q[4], q[5], q[7], q[6], u0, 0, u1, 0, u1, .15f, u0, .15f, 0xFF9C9EAC, up.x, up.y, up.z);
            s.quad(c, q[0], q[1], q[3], q[2], u0, 0, u1, 0, u1, .15f, u0, .15f, 0xFF60626C, -up.x, -up.y, -up.z);
            if (i % 2 == 0 && sign != BLACK) {
                float x = (i / 2 * 3 % 8) / 8f;
                Vector3f o = new Vector3f(out).mul(.010f);
                s.bare(g, new Vector3f(q[2]).add(o), new Vector3f(q[3]).add(o), new Vector3f(q[7]).add(o), new Vector3f(q[6]).add(o), x, 0, x + .125f, 1, sign, sign, sign, sign);
            }
        }
    }

    // ---------------------------------------------------------------- who takes it

    private static void body(Stage s, Puppet me, ResourceLocation skin) {
        float t = s.t, mask = Film.mask(t), ink = Film.ink(t);
        if (t > Film.SHUT) {
            return;
        }
        s.fill = .14f;
        if (Film.own(t)) {
            me.arms(s.solid(skin), 0xFFFFFFFF);
            s.fill = 0;
            return;
        }
        if (mask > -2.5f) {
            // Someone of the Bureau, down to a line; over it, who they are
            me.draw(s.solid(GUARD), 0xFFFFFFFF, Puppet.LIT, mask, 1);
            me.draw(s.solid(skin), 0xFFFFFFFF, Puppet.LIT, mask, -1);
            me.draw(s.glow(WHITE), 0xFF58F090, Puppet.BARE, mask, 2);
            s.fill = 0;
            return;
        }
        me.draw(s.solid(skin), 0xFFFFFFFF, Puppet.LIT, ink, -1);
        s.fill = 0;
        if (ink <= -2.5f) {
            return;
        }
        // The Void's own black: no light on it, no eyes in it
        me.draw(s.b.getBuffer(Dark.of(skin)), Dark.look(.42f, .60f, 0, 1), Puppet.DARK, ink, 1);
        VertexConsumer v = s.veil(INK);
        if (ink < 32) {
            for (int i = 0; i < 9; i++) {
                float q = (hash(i + 90) + t * (.5f + .3f * hash(i + 95))) % 1;
                Vector3f p = me.round(Mth.clamp(ink - 2 + 4 * q, 0, 31), i * 2.4f, 3.4f);
                s.sprite(v, p.x, p.y, p.z, .13f * (1 - .4f * q), i + t, seen(SOOT, .75f * Math.min(1, q * 4) * (1 - q)));
            }
        } else {
            // For one to see a black thing in the dark: a little grey behind it
            Vector3f m = me.middle(), back = new Vector3f(s.on).mul(1.1f).add(m);
            s.sprite(s.glow(GLOW), back.x, back.y + .1f, back.z, 1.7f, 0, mix(BLACK, 0xFF8A90A4, .34f * on(t, 90.6f, Film.HUSH)));
            for (int i = 0; i < 12; i++) {
                float q = (hash(i + 90) + t * (.22f + .15f * hash(i + 95))) % 1;
                Vector3f p = me.round(3 + 26 * hash(i + 97), i * 2.4f, 3.6f);
                s.sprite(v, p.x, p.y + .45f * q, p.z, .12f * (1 - .5f * q), i, seen(SOOT, .6f * Math.min(1, q * 5) * (1 - q)));
            }
        }
    }

    /** Five others. They come from the feet up, as they will go; one of them slips. */
    private static void others(Stage s, ResourceLocation skin, boolean slim) {
        float t = s.t;
        if (t < Film.DOUBLES || t > Film.ENTERS + 1.3f) {
            return;
        }
        Vector3f ball = ball(s, null);
        VertexConsumer c = s.solid(skin), v = s.veil(INK);
        for (int i = 0; i < 5; i++) {
            float line = Film.there(i, t);
            if (line <= 0) {
                continue;
            }
            float[] p = Film.other(i, t, ball);
            Puppet q = new Puppet(s, p, slim);
            s.fill = .22f;
            if (i == Film.FLAWED) {
                float slips = 1.6f * Film.helps(t) + .8f + 2.4f * Math.max(0, Film.drift(t * 2.3f, 3)) + 2.6f * on(t, 71.9f, 72.2f) * (1 - on(t, 73, 73.4f));
                q.flawed(slips);
            }
            if (t > Film.ENTERS) {
                // Into them, the head last
                q.draw(c, 0xFFC2C6D6, Puppet.LIT, 33 * on(t, Film.ENTERS + .15f, Film.ENTERS + 1), -1);
                s.fill = 0;
                continue;
            }
            q.draw(c, 0xFFC2C6D6, Puppet.LIT, line, 1);
            s.fill = 0;
            if (line < 32 && p[Film.SIZE] > .9f) {
                for (int j = 0; j < 7; j++) {
                    float h = hash(j + i * 11 + 300);
                    Vector3f o = q.round(Mth.clamp(line, 0, 31), j * 2.4f + t, 3.2f);
                    s.sprite(v, o.x, o.y + .1f * h, o.z, .14f + .06f * h, j + t, seen(SOOT, .7f));
                }
            }
        }
    }

    // ---------------------------------------------------------------- chains

    /** How long a link is, from one to the next. */
    private static final float LINK = .34f;

    private static void chains(Stage s, Puppet me) {
        float t = s.t;
        if (t < Film.CHAINS[0] || t > Film.DROP + 3) {
            return;
        }
        for (int i = 0; i < Film.CHAINS.length; i++) {
            float born = Film.CHAINS[i], clasps = born + Film.REACH;
            if (t < born) {
                continue;
            }
            float gone = i == 0 ? Mth.clamp((t - Film.SNAPS) / 1.1f, 0, 1) : Mth.clamp((t - Film.DROP - 1) / 1.7f, 0, 1);
            if (gone >= 1) {
                continue;
            }
            float u = Mth.clamp((t - born) / Film.REACH, 0, 1), tip = 1 - (1 - u) * (1 - u), firm = on(t, born + .22f, clasps + .35f), held = on(t, clasps, clasps + .22f);
            Vector3f from = skin(s, WOUNDS[i][0], WOUNDS[i][1], -.05f), to = switch (i) {
                case 0, 5 -> me.wrist(-1);
                case 1 -> me.wrist(1);
                case 2 -> me.ankle(-1);
                case 3 -> me.ankle(1);
                case 4 -> me.round(18.5f, 0, 2.6f);
                default -> me.elbow(-1);
            };
            // Out in an arc, feeling its way; caught, it hangs; once nothing weighs, it is all that holds them
            float slack = .32f * held * (1 - on(t, Film.LOOSE, Film.HUNG)) * (1 - .9f * hit(t, clasps, .5f)), strain = .02f * on(t, Film.HUNG, 53);
            List<Vector3f> way = new ArrayList<>(17);
            Vector3f along = new Vector3f(to).sub(from), side = new Vector3f(along).cross(0, 1, 0).normalize();
            for (int k = 0; k <= 16; k++) {
                float q = k / 16f, h = Mth.sin(q * Mth.PI), sway = (.30f * (1 - held) * Mth.sin(q * 8 - t * 13 + i) + .10f * hit(t, clasps, .25f) * Mth.sin(q * 9 + t * 40) + strain * Mth.sin(t * 23 + i * 2 + q * 5)) * h;
                way.add(new Vector3f(along).mul(q).add(from).add(side.x * sway, ((1 - held) * .55f - slack) * h, side.z * sway));
            }
            float writes = i > 4 ? on(t, clasps + .1f, clasps + 1.2f) : on(t, Film.WRITES + .1f * i, Film.WRITES + 1.5f + .1f * i);
            chain(s, way, firm, writes * (1 - on(t, Film.HUSH, Film.HUSH + 1.5f)), gone, i * 31);
            // What is in the Nexus goes down them, beat after beat, into whoever they hold
            float flows = Film.flows(t) * (1 - gone);
            if (flows > .02f && firm >= 1) {
                for (int k = 0; k < 2; k++) {
                    float q = (t * .85f + k * .5f + i * .13f) % 1, at = q * 16, w = Mth.sin(q * Mth.PI);
                    int j = Math.min(15, (int) at);
                    Vector3f p = new Vector3f(way.get(j)).lerp(way.get(j + 1), at - j);
                    if (p.distanceSquared(s.eye) > 3) {
                        s.sprite(s.glow(GLOW), p.x, p.y, p.z, .50f, 0, mix(BLACK, PALE, .75f * flows * (.35f + .65f * w)));
                        for (int e = 0; e < 3; e++) {
                            s.sprite(s.veil(INK), p.x + .05f * Film.drift(t * 6, e + i), p.y + .05f * Film.drift(t * 5, e + i + 9), p.z, .21f, e * 2 + t * 3, seen(0x000000, .95f * flows * Math.min(1, w * 4)));
                        }
                    }
                }
            }
            // What has not set yet: smoke, and at its end something like a head
            if (firm < 1) {
                smoke(s, way, firm, tip, i);
            }
            float shut = on(t, clasps - .05f, clasps + .15f);
            if (shut > 0 && gone < .6f) {
                me.cuff(s.solid(WHITE), i == 0 || i == 5 ? 0 : i == 1 ? 1 : i == 2 ? 2 : i == 3 ? 3 : i == 4 ? 4 : 5, 0xFF1C1C22, shut * (1 - gone));
                s.sprite(s.glow(GLOW), to.x, to.y, to.z, .7f, 0, mix(BLACK, PALE, .8f * hit(t, clasps, .16f)));
            }
        }
        // Someone pulls at them; they hold
        float helped = on(t, 80.7f, 81) * (1 - on(t, 81.9f, 82.1f));
        if (helped > 0) {
            Vector3f at = me.wrist(-1);
            s.sprite(s.glow(HALO), at.x, at.y, at.z, .34f + .10f * Mth.sin(t * 21), 0, mix(BLACK, PALE, .75f * helped));
        }
        // The one that gives
        float b = t - Film.SNAPS;
        if (b >= 0 && b < .7f) {
            Vector3f at = skin(s, WOUNDS[0][0], WOUNDS[0][1], 0).lerp(me.wrist(-1), .5f);
            s.sprite(s.glow(HALO), at.x, at.y, at.z, .3f + 2.2f * b, 0, mix(BLACK, PALE, 1 - b / .7f));
        }
    }

    private static void smoke(Stage s, List<Vector3f> way, float from, float to, int seed) {
        VertexConsumer v = s.veil(INK);
        for (int k = 0; k < 46; k++) {
            float q = (k + .5f) / 46;
            if (q < from - .04f || q > to) {
                continue;
            }
            float at = q * (way.size() - 1), end = Mth.clamp((to - q) * 6, 0, 1);
            int i = Math.min(way.size() - 2, (int) at);
            Vector3f p = new Vector3f(way.get(i)).lerp(way.get(i + 1), at - i);
            float w = .05f * (1 + to - q);
            s.sprite(v, p.x + w * Film.drift(s.t * 5, k + seed), p.y + w * Film.drift(s.t * 4, k + seed + 40) + .06f * (to - q), p.z, .17f + .06f * (1 - end), k * 1.7f + s.t * 2, seen(SOOT, .92f));
        }
        if (to < 1) {
            Vector3f p = way.get(Math.min(way.size() - 1, Math.round(to * (way.size() - 1))));
            s.sprite(s.glow(GLOW), p.x, p.y, p.z, .55f, 0, mix(BLACK, PALE, .5f));
        }
    }

    /** A chain along {@code way}, set as far as {@code to} (0 to 1); {@code signs} (0 to 1): how far its writing is lit; {@code gone} (0 to 1): how far it is dust. */
    private static void chain(Stage s, List<Vector3f> way, float to, float signs, float gone, int seed) {
        if (to <= .01f) {
            return;
        }
        float len = 0;
        float[] upTo = new float[way.size()];
        for (int i = 1; i < way.size(); i++) {
            len += way.get(i).distance(way.get(i - 1));
            upTo[i] = len;
        }
        int n = Math.round(len / LINK), i = 1;
        float step = len / Math.max(1, n);
        VertexConsumer iron = s.solid(IRON), g = s.glow(RUNE), ink = s.veil(INK);
        Vector3f side = null;
        for (int k = 0; k < n; k++) {
            float d = (k + .5f) * step;
            if (d / len > to) {
                break;
            }
            while (i + 1 < way.size() && upTo[i] < d) {
                i++;
            }
            Vector3f a = way.get(i - 1), b = way.get(i), y = new Vector3f(b).sub(a);
            if (y.lengthSquared() < 1.0E-8f) {
                continue;
            }
            Vector3f at = new Vector3f(a).lerp(b, Mth.clamp((d - upTo[i - 1]) / Math.max(.001f, upTo[i] - upTo[i - 1]), 0, 1));
            y.normalize();
            if (side == null || Math.abs(side.dot(y)) > .95f) {
                side = Math.abs(y.y) > .9f ? v(1, 0, 0) : v(0, 1, 0);
            }
            Vector3f x = new Vector3f(y).cross(side).normalize(), z = new Vector3f(x).cross(y);
            side = z;
            float h = hash(seed + k * 1.7f), left = 1;
            if (gone > 0) {
                // Link by link, dust
                float u = Mth.clamp(gone * 1.6f - h * .6f, 0, 1);
                left = 1 - u;
                if (u > 0) {
                    s.sprite(ink, at.x + u * .5f * Film.drift(s.t * .6f, k + seed), at.y + u * .35f * h, at.z + u * .5f * Film.drift(s.t * .5f, k + seed + 7), .10f * (1 - u) + .02f, k, seen(SOOT, .9f * (1 - u)));
                }
                if (left <= .02f) {
                    continue;
                }
            }
            // (nothing so near the eye that it hides the rest)
            float far = at.distanceSquared(s.eye);
            if (far < 2.2f) {
                continue;
            }
            link(s, iron, at, k % 2 == 0 ? x : z, y, k % 2 == 0 ? z : x, step * .69f * left, step * .29f * left, .036f * left, far < 26);
            if (signs > 0 && k % 3 == 1) {
                float shows = Mth.clamp((signs * 1.25f - d / len) / .25f, 0, 1);
                if (shows > 0) {
                    float u = ((seed + k) * 3 % 8) / 8f;
                    Vector3f c = new Vector3f(s.eye).sub(at).normalize().mul(.09f).add(at);
                    int hue = mix(BLACK, mix(PALE, 0xFFFFFFFF, 1 - shows), shows * left * .95f);
                    // (near the eye, a hint of it: it is not to be read, nor to hide anyone)
                    sign(s, g, c, .125f, u, far < 14 ? mix(BLACK, hue, .45f) : hue);
                }
            } else if (k % 4 == 0 && gone <= 0) {
                // It never quite stops smoking
                float q = (h + s.t * .6f) % 1;
                s.sprite(ink, at.x, at.y + .22f * q, at.z, .10f, k, seen(SOOT, .5f * (1 - q)));
            }
        }
    }

    private static void sign(Stage s, VertexConsumer g, Vector3f c, float w, float u, int hue) {
        Vector3f r = s.right, up = s.up;
        s.bare(g, v(c.x - r.x * w - up.x * w, c.y - r.y * w - up.y * w, c.z - r.z * w - up.z * w), v(c.x + r.x * w - up.x * w, c.y + r.y * w - up.y * w, c.z + r.z * w - up.z * w),
                v(c.x + r.x * w + up.x * w, c.y + r.y * w + up.y * w, c.z + r.z * w + up.z * w), v(c.x - r.x * w + up.x * w, c.y - r.y * w + up.y * w, c.z - r.z * w + up.z * w), u, 0, u + .125f, 1, hue, hue, hue, hue);
    }

    /** One link: a long hoop round {@code at}, lying along {@code y}, open along {@code z}: two bars, two ends, and near the eye its four corners cut. */
    private static void link(Stage s, VertexConsumer c, Vector3f at, Vector3f x, Vector3f y, Vector3f z, float half, float wide, float w, boolean near) {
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
            s.quad(c, p0, p1, p2, p3, 0, half * 2, .25f, half * 2, .25f, 0, 0, 0, k < 2 ? 0xFF6E707C : 0xFF585A64, n.x * e, n.y * e, n.z * e);
        }
    }

    // ---------------------------------------------------------------- the sphere

    /** Where the heart of the Nexus is: in it; out of it, in an arc, over them; at last down into the chest of {@code me}. */
    private static Vector3f ball(Stage s, Puppet me) {
        Vector3f over = v(0, Mth.clamp(s.place.ceiling - 2.2f, 5.9f, 7.0f) + .08f * Mth.sin(s.t), Film.HANG_Z);
        float out = on(s.t, Film.SPHERE, Film.SPHERE + 2.4f), falls = on(s.t, Film.FALLS_IN, Film.DROP - .1f);
        Vector3f at = arc(s, over, out);
        return me == null ? at : at.lerp(me.heart(), falls * falls);
    }

    private static Vector3f arc(Stage s, Vector3f over, float u) {
        return v(0, Mth.lerp(u, s.high, over.y) + 1.1f * Mth.sin(u * Mth.PI), over.z * u);
    }

    /**
     * The heart of the Nexus: a ball in which there is nothing, and a thin ring of light about it. It comes out of the crystal, grows of all that leaves it, hangs over them; in the end it is no bigger than a
     * fist, and theirs.
     */
    private static void sphere(Stage s, Puppet me) {
        float t = s.t;
        if (t < Film.SPHERE - 1 || t > Film.DROP + .05f) {
            return;
        }
        float in = .26f * on(t, Film.SPHERE - 1, Film.SPHERE) + .74f * on(t, Film.SPHERE + .4f, Film.SPHERE + 2.8f), falls = on(t, Film.FALLS_IN, Film.DROP - .1f), r = 1.45f * in * (1 - .90f * falls), quiet = 1 - .35f * on(t, Film.HUSH, Film.HUSH + .3f);
        for (int i = 0; i < 5; i++) {
            // One more in it, each time
            r *= 1 + .05f * hit(t, Film.TAKEN + .5f * i + .9f, .25f);
        }
        Vector3f at = ball(s, me);
        // What was in the crystal, that follows it out until there is none
        float drains = on(t, Film.SPHERE, Film.SPHERE + .5f) * (1 - on(t, 81, 81.8f));
        if (drains > .01f) {
            Vector3f over = v(0, Mth.clamp(s.place.ceiling - 2.2f, 5.9f, 7.0f), Film.HANG_Z);
            float out = on(t, Film.SPHERE, Film.SPHERE + 2.4f);
            for (int i = 0; i < 70; i++) {
                float q = (i / 70f + t * .45f) % 1, w = .10f * (1 + Mth.sin(q * Mth.PI));
                Vector3f p = arc(s, over, q * out);
                s.sprite(s.veil(INK), p.x + w * Film.drift(t * 2 + i, i), p.y + w * Film.drift(t * 1.7f + i, i + 30), p.z, .26f - .08f * q, i + t, seen(0x000000, .95f * drains * Math.min(1, q * 8)));
                if (i % 6 == 0) {
                    s.sprite(s.glow(GLOW), p.x, p.y, p.z, .42f, 0, mix(BLACK, PALE, .22f * drains));
                }
            }
        }
        VertexConsumer c = s.solid(WHITE);
        int n = 18, m = 10;
        for (int i = 0; i < m; i++) {
            for (int k = 0; k < n; k++) {
                float e0 = -Mth.HALF_PI + i * Mth.PI / m, e1 = e0 + Mth.PI / m, a0 = k * Mth.TWO_PI / n, a1 = a0 + Mth.TWO_PI / n;
                s.bare(c, ballAt(at, r, a0, e0), ballAt(at, r, a1, e0), ballAt(at, r, a1, e1), ballAt(at, r, a0, e1), 0, 0, 1, 1, BLACK, BLACK, BLACK, BLACK);
            }
        }
        s.sprite(s.glow(HALO), at.x, at.y, at.z, r * 1.66f, t * .15f, mix(BLACK, PALE, .9f * in * quiet));
        s.sprite(s.glow(GLOW), at.x, at.y, at.z, r * 2.9f, 0, mix(BLACK, 0xFF8A90A4, .45f * in * quiet));
        // A little of the air goes to it
        VertexConsumer g = s.glow(WHITE);
        for (int i = 0; i < 22 && t < Film.HUSH; i++) {
            float u = (hash(i + 200) + t * (.25f + .2f * hash(i + 210))) % 1;
            Vector3f p = ballAt(at, r * (1.05f + 2.2f * (1 - u)), i * 2.4f + u * 3, (hash(i + 220) - .5f) * 1.4f);
            s.sprite(g, p.x, p.y, p.z, .014f + .012f * u, i, mix(BLACK, PALE, .8f * u * in));
        }
    }

    private static Vector3f ballAt(Vector3f mid, float r, float a, float e) {
        return v(mid.x + Mth.sin(a) * Mth.cos(e) * r, mid.y + Mth.sin(e) * r, mid.z + Mth.cos(a) * Mth.cos(e) * r);
    }

    // ---------------------------------------------------------------- waves, dust

    private static void waves(Stage s) {
        wave(s, 0, s.t - Film.THROWN, 13, .9f, .75f);
        wave(s, Film.HANG_Z, s.t - Film.LOOSE, 9, 1.4f, .35f);
        wave(s, Film.HANG_Z, s.t - Film.DROP, 24, 1.1f, 1);
        wave(s, Film.HANG_Z, s.t - Film.LANDS, 3.2f, .5f, .30f);
    }

    /** One thin ring of light along the ground, {@code u} seconds old, that goes {@code far}. */
    private static void wave(Stage s, float z, float u, float far, float life, float k) {
        if (u < 0 || u > life * 1.6f) {
            return;
        }
        float r = far * (1 - (float) Math.exp(-u * 2 / life)) + .3f, left = 1 - u / (life * 1.6f), w = .10f + .9f * u;
        int n = 48, c = mix(BLACK, PALE, k * left * left);
        VertexConsumer g = s.glow(WHITE);
        for (int i = 0; i < n; i++) {
            float a = i * Mth.TWO_PI / n, b = a + Mth.TWO_PI / n, y0 = s.place.ground(Mth.sin(a) * r, z + Mth.cos(a) * r) + .05f, y1 = s.place.ground(Mth.sin(b) * r, z + Mth.cos(b) * r) + .05f;
            s.bare(g, v(Mth.sin(a) * r, y0, z + Mth.cos(a) * r), v(Mth.sin(b) * r, y1, z + Mth.cos(b) * r), v(Mth.sin(b) * (r - w), y1, z + Mth.cos(b) * (r - w)), v(Mth.sin(a) * (r - w), y0, z + Mth.cos(a) * (r - w)), 0, 0, 1, 1, c, c, BLACK, BLACK);
        }
    }

    /** What hangs in the air; it rises when nothing weighs, and stops when all does. */
    private static void dust(Stage s) {
        float t = s.t, still = Math.min(t, Film.HUSH), up = .06f * still + .55f * Math.max(0, still - Film.LOOSE);
        VertexConsumer c = s.solid(WHITE);
        for (int i = 0; i < 46; i++) {
            float a = hash(i + 500) * Mth.TWO_PI, r = 1.5f + 9 * hash(i + 510), y = (hash(i + 520) * 6 + up * (.5f + .7f * hash(i + 530))) % 6, x = Mth.sin(a) * r + .3f * Film.drift(still * .3f, i), z = 3 + Mth.cos(a) * r + .3f * Film.drift(still * .28f, i + 9);
            s.sprite(c, x, y, z, .010f + .010f * hash(i + 540), i, s.lit(0xFFDCDEE8, x, y, z, 0, 0, 0));
        }
    }

    // ---------------------------------------------------------------- the way out, a coin

    /** Two thin walls come up beside them, close on them until there is but a line, and are smoke; there is no one. */
    private static void walls(Stage s) {
        float t = s.t;
        if (t < Film.WALLS || t > Film.SMOKE + 2) {
            return;
        }
        float up = on(t, Film.WALLS, Film.WALLS + 1.2f), off = Film.walls(t), left = 1 - on(t, Film.SMOKE, Film.SMOKE + .7f), low = s.place.ground(0, Film.HANG_Z), h = 2.55f * up;
        if (left > .01f) {
            VertexConsumer c = Dark.plain(s.b), g = s.glow(WHITE);
            int look = Dark.look(.55f, 0, 0, left), hair = mix(BLACK, PALE, .55f * up * left * (1 - .7f * on(t, Film.SHUT - .1f, Film.SHUT)));
            for (int e = -1; e <= 1; e += 2) {
                block(s, c, e * off, low, Film.HANG_Z, Film.WALL, h, .80f, look);
                float x = (off - Film.WALL) * e, z = Film.HANG_Z + .805f;
                ribbon(s, g, v(x, low, z), v(x, low + h, z), .008f, hair, hair);
            }
        }
        VertexConsumer v = s.veil(INK);
        // At their feet as they rise; everywhere when they are gone
        for (int i = 0; i < 20; i++) {
            float e = i % 2 == 0 ? -1 : 1, q = (hash(i + 900) + t * .7f) % 1, k = up * (1 - on(t, Film.SHUT, Film.SMOKE)) * Math.min(1, q * 5) * (1 - q);
            s.sprite(v, e * off + (hash(i + 910) - .5f) * .35f, low + .05f + .5f * q, Film.HANG_Z + .85f * (2 * hash(i + 920) - 1), .20f + .10f * q, i, seen(SOOT, .7f * k));
        }
        float u = t - Film.SMOKE;
        if (u > 0) {
            for (int i = 0; i < 44; i++) {
                float a = i * 2.4f, r = (.15f + .85f * hash(i + 930)) * (.18f + 1.5f * (1 - (float) Math.exp(-u * 2.2f))), q = Mth.clamp(u / (.9f + 1.0f * hash(i + 940)), 0, 1);
                s.sprite(v, Mth.sin(a) * r, low + 2.4f * hash(i + 950) + .55f * u, Film.HANG_Z + Mth.cos(a) * r * .7f, .38f + .35f * u, a + u * .6f, seen(SOOT, .92f * (1 - q) * Math.min(1, u * 6)));
            }
        }
    }

    /** A block of the Void's black, from its middle's foot: half as wide, as high, half as deep. */
    private static void block(Stage s, VertexConsumer c, float x, float y, float z, float w, float h, float d, int look) {
        float x0 = x - w, x1 = x + w, y1 = y + h, z0 = z - d, z1 = z + d;
        side(s, c, look, 0, 0, 1, x0, y, z1, x1, y, z1, x1, y1, z1, x0, y1, z1);
        side(s, c, look, 0, 0, -1, x1, y, z0, x0, y, z0, x0, y1, z0, x1, y1, z0);
        side(s, c, look, 1, 0, 0, x1, y, z1, x1, y, z0, x1, y1, z0, x1, y1, z1);
        side(s, c, look, -1, 0, 0, x0, y, z0, x0, y, z1, x0, y1, z1, x0, y1, z0);
        side(s, c, look, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
    }

    private static void side(Stage s, VertexConsumer c, int look, float nx, float ny, float nz, float... q) {
        for (int i = 0; i < 4; i++) {
            RenderHelper.vertex(c, s.p, q[i * 3], q[i * 3 + 1], q[i * 3 + 2], i == 1 || i == 2 ? 1 : 0, i > 1 ? 0 : 1, look, Stage.FULL, nx, ny, nz);
        }
    }

    /** They had forgotten something: a void opens under it, just wide enough, and shuts over it. All begins to shake meanwhile; dust comes down. */
    private static void forgotten(Stage s, float x, float y, float z) {
        float t = s.t, wide = .40f * on(t, Film.OPENS, Film.OPENS + .5f) * (1 - on(t, Film.SHUTS, Film.SHUTS + .4f));
        if (wide > .004f) {
            VertexConsumer c = Dark.plain(s.b), g = s.glow(WHITE);
            int look = Dark.look(0, 0, 0, 1), rim = mix(BLACK, PALE, .55f);
            Vector3f was = null;
            for (int i = 0; i <= 28; i++) {
                float a = i * Mth.TWO_PI / 28, r = wide * (1 + .10f * Mth.sin(a * 3 + t * 5) + .06f * Mth.sin(a * 5 - t * 7));
                Vector3f p = v(x + Mth.sin(a) * r, y - .008f, z + Mth.cos(a) * r);
                if (was != null) {
                    side(s, c, look, 0, 1, 0, x, y - .008f, z, was.x, was.y, was.z, p.x, p.y, p.z, x, y - .008f, z);
                    ribbon(s, g, was, p, .006f, rim, rim);
                }
                was = p;
            }
            for (int i = 0; i < 14; i++) {
                float a = i * 2.4f, q = (hash(i + 980) + t * .8f) % 1;
                s.sprite(s.veil(INK), x + Mth.sin(a) * wide * 1.05f, y + .02f + .16f * q, z + Mth.cos(a) * wide * 1.05f, .06f + .05f * q, a + t, seen(SOOT, .8f * Math.min(1, q * 5) * (1 - q)));
            }
        }
        float falls = on(t, Film.QUAKES + .1f, Film.QUAKES + .9f);
        for (int i = 0; i < 40 && falls > 0; i++) {
            float q = (hash(i + 1000) + t * (.55f + .3f * hash(i + 1010))) % 1, a = hash(i + 1020) * Mth.TWO_PI, r = .15f + 2.4f * Mth.sqrt(hash(i + 1030)), px = x + Mth.sin(a) * r, pz = z + Mth.cos(a) * r, py = y + 2.4f * (1 - q * q);
            if (i % 4 != 0) {
                s.sprite(s.solid(WHITE), px, py, pz, .006f + .012f * hash(i + 1040), i + t * 4, s.lit(0xFF9A948C, px, py, pz, 0, 1, 0));
            } else {
                s.sprite(s.veil(INK), px, y + .10f + .25f * q, pz, .22f + .30f * q, a, s.lit(seen(0xB4AEA6, .30f * falls * Math.min(1, q * 4) * (1 - q)), px, y + .2f, pz, 0, 1, 0));
            }
        }
    }

    /** The coin of Gilgoroth, that of the Tokens: tossed on the way; it is in the air when all stops, and stays there; it only falls once they are gone; and they come back for it. */
    private static void coin(Stage s, boolean slim) {
        float t = s.t, now = Math.min(t, Film.TOUCH), toss = -1;
        for (float at : Film.TOSSES) {
            if (now >= at && now < at + Film.FLIGHT) {
                toss = (now - at) / Film.FLIGHT;
            }
        }
        Vector3f p = new Puppet(s, pose(s, now), slim).hand(1);
        float over = 0, spin = 0;
        p.y += .05f;
        if (toss >= 0) {
            p.y += 4 * .72f * toss * (1 - toss);
            over = toss * 14;
        }
        if (t > Film.COIN) {
            float low = s.place.ground(p.x, p.z) + .02f, first = Mth.sqrt((p.y - low) / 4.9f), u = t - Film.COIN;
            if (u < first) {
                p.y -= 4.9f * u * u;
                over += u * 11;
            } else {
                // Two small bounds, then it turns on its edge, slower and slower, and lies
                float b = u - first, up = b < .36f ? 4.9f * b * (.36f - b) : b < .56f ? 4.9f * (b - .36f) * (.56f - b) : 0, flat = on(b, .5f, 1.5f), shakes = on(t, Film.QUAKES + .2f, Film.QUAKES + .8f) * (1 - on(t, Film.SINKS, Film.SINKS + .2f));
                spin = 26 * (1 - (float) Math.exp(-b * 1.6f));
                up += .012f * shakes * Math.abs(Mth.sin(t * 43));
                over = Mth.lerp(flat, 1.25f, 0);
                p.y = low + up + .10f * Mth.sin(over);
                forgotten(s, p.x, low, p.z);
                // It tips, and goes into it as into water
                float sinks = on(t, Film.SINKS, Film.SINKS + .6f);
                over = Mth.lerp(on(t, Film.SINKS - .1f, Film.SINKS + .3f), over, 1.15f);
                p.y -= .42f * sinks * sinks;
                if (sinks >= 1) {
                    return;
                }
            }
        }
        int lit = s.lit(0xFFFFFFFF, p.x, p.y, p.z, 0, .6f, 0);
        float k = t > Film.TOUCH ? .34f : 0;
        s.ps.pushPose();
        s.ps.translate(p.x, p.y, p.z);
        s.ps.mulPose(Axis.YP.rotation(spin));
        s.ps.mulPose(Axis.XP.rotation(over));
        TokenRender.token(s.ps, s.b, .21f, LightTexture.FULL_BRIGHT, Math.min(1, (lit >> 16 & 255) / 255f + k), Math.min(1, (lit >> 8 & 255) / 255f + k), Math.min(1, (lit & 255) / 255f + k));
        s.ps.popPose();
        if (t > Film.TOUCH && t < Film.THROWN) {
            s.sprite(s.glow(GLOW), p.x, p.y, p.z, .30f, 0, mix(BLACK, PALE, .22f * on(t, 30.3f, 30.9f)));
        }
    }
}
