package com.waylays.arcanes.client.render.nexus;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * What becomes of the place while the Nexus is taken: copies of its own blocks that come off and turn about it, hang in the air while all comes apart, fall at the end; the signs that wake on the
 * ground; the crack overhead. Seen only: the place is as it was.
 */
final class Ruin {
    private static final ResourceLocation RUNE = Stage.tex("rune"), WHITE = Stage.tex("white"), INK = Stage.tex("ink");

    private Ruin() {}

    static void draw(Stage g) {
        Matrix4f m = new Matrix4f();
        Vector3f[] k = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
        Vector3f n = new Vector3f();
        for (Place.Stone q : g.place.stones) {
            if (!moves(g, q, m)) {
                continue;
            }
            // Never between the eye and what it looks at
            m.getTranslation(n).sub(g.eye);
            float along = n.dot(g.on), off = n.lengthSquared() - along * along;
            if (n.lengthSquared() < 5 || along > 0 && along < g.far && off < 1.3f + along * along * .02f) {
                continue;
            }
            VertexConsumer c = g.solid(q.picture);
            for (int f = 0; f < q.faces.size(); f++) {
                float[] w = q.faces.get(f);
                for (int i = 0; i < 4; i++) {
                    m.transformPosition(k[i].set(w[i * 5], w[i * 5 + 1], w[i * 5 + 2]));
                }
                m.transformDirection(n.set(w[20], w[21], w[22])).normalize();
                if (n.x * (g.eye.x - k[0].x) + n.y * (g.eye.y - k[0].y) + n.z * (g.eye.z - k[0].z) < 0) {
                    continue;
                }
                int tint = q.tints.get(f);
                for (int i = 0; i < 4; i++) {
                    g.corner(c, k[i], w[i * 5 + 3], w[i * 5 + 4], g.lit(tint, k[i].x, k[i].y, k[i].z, n.x, n.y, n.z));
                }
            }
        }
        signs(g);
        fissure(g);
    }

    /** Where one of them is at this moment; false while it is still in its wall. */
    private static boolean moves(Stage g, Place.Stone q, Matrix4f m) {
        float t = g.t, s = q.seed;
        Vector3f h = q.home;
        switch (q.role) {
            case Place.Stone.CIRCLES -> {
                float out = Film.CRACK + .45f + .9f * Film.hash(s);
                if (t < out || t > Film.FALLS + 2.2f) {
                    return false;
                }
                // They stop with all the rest, and drop when the one in the air does
                float now = Math.min(t, Film.DROP + 1), up = Film.on(now, out, out + 1.8f), r = 3.9f + 3.4f * Film.hash(s + 1), a = s + (now - out) * (.55f - .045f * r) * (1 + .8f * Film.on(now, Film.SPHERE, Film.SURGE)),
                        y = 1.2f + 5.6f * Film.hash(s + 2) + .25f * Film.drift(now * .7f, s), size = Mth.lerp(up, 1, .30f + .40f * Film.hash(s + 4));
                float x = Mth.lerp(up, h.x, Mth.sin(a) * r), z = Mth.lerp(up, h.z, Mth.cos(a) * r), d = Math.max(0, t - Film.FALLS - .12f * Film.hash(s + 3));
                y = Mth.lerp(up, h.y, y) - 5 * d * d;
                float low = g.place.ground(x, z) + size * .5f;
                if (y < low) {
                    // Back to dust
                    size *= 1 - Film.on(t, Film.FALLS + 1.2f, Film.FALLS + 2.1f);
                    y = low;
                }
                m.identity().translate(x, y, z).rotateXYZ((s + now * .5f) * up, (s * 2 + now * .7f) * up, s * 3 * up).scale(size);
                return size > .02f;
            }
            case Place.Stone.PARTS -> {
                // The place comes apart, block from block, and closes again with the wave
                float in = Film.on(t, Film.SPHERE + .3f + 1.3f * Film.hash(s), Film.SPHERE + 2.6f + .8f * Film.hash(s)), far = h.length(), shut = Film.on(t, Film.DROP + .05f + far * .018f, Film.DROP + .35f + far * .030f);
                float k = in * (.7f + .8f * Film.on(t, Film.SURGE, Film.SURGE + 1.2f)) * (1 - shut);
                if (k < .004f) {
                    return false;
                }
                // Towards the middle and up, each its own way
                Vector3f to = new Vector3f(0, 5, 4).sub(h);
                float way = (.10f + .30f * Film.hash(s + 1)) * k;
                m.identity().translate(h.x + to.x * way + .3f * k * Film.drift(t * .5f, s), h.y + to.y * way * .6f + (h.y < 2 ? 2.8f * k * Film.hash(s + 2) : -.4f * k) + .15f * k * Film.drift(t * .8f, s + 5),
                        h.z + to.z * way + .3f * k * Film.drift(t * .5f, s + 9)).rotateXYZ(k * 1.1f * (Film.hash(s + 3) - .5f), k * 1.3f * (Film.hash(s + 4) - .5f), k * 1.1f * (Film.hash(s + 5) - .5f)).scale(1.002f);
                return true;
            }
            default -> {
                float off = Film.FISSURE + .5f + 3.9f * Film.hash(s), u = t - off;
                if (u < 0) {
                    return false;
                }
                float size = .35f + .75f * Film.hash(s + 1), way = Film.hash(s + 6) * Mth.TWO_PI, x = h.x + Mth.sin(way) * u * .5f, z = h.z + Mth.cos(way) * u * .5f, low = g.place.ground(x, z) + size * .42f, y = h.y - 4.9f * u * u;
                if (y < low) {
                    float hits = Mth.sqrt(Math.max(0, (h.y - low) / 4.9f)), b = u - hits;
                    // One bound, then it lies
                    y = low + Math.max(0, 1.5f * b - 4.9f * b * b) * .8f;
                    x = h.x + Mth.sin(way) * (hits * .5f + Math.min(.3f, b) * 1.5f);
                    z = h.z + Mth.cos(way) * (hits * .5f + Math.min(.3f, b) * 1.5f);
                    u = hits + Math.min(.3f, b);
                }
                m.identity().translate(x, y, z).rotateXYZ(u * 2.1f * (Film.hash(s + 2) - .3f), s + u, u * 1.7f * (Film.hash(s + 3) - .5f)).scale(size);
                return true;
            }
        }
    }

    /** Signs on the ground round the Nexus: asleep, then awake with it. */
    private static void signs(Stage g) {
        float k = (.10f + .10f * Film.on(g.t, .3f, 2) + .55f * Film.on(g.t, Film.LIGHTS_OUT, Film.CRACK) * Math.min(1.2f, Film.nexus(g.t))) * Film.on(g.t, .2f, 1.4f);
        k *= 1 - .85f * Film.on(g.t, Film.DROP, Film.STILL);
        k *= 1 - Film.on(g.t, 57, 58.5f);
        if (k < .01f) {
            return;
        }
        VertexConsumer c = g.glow(RUNE);
        int n = 32, col = Stage.mix(0xFF000000, g.t < Film.CRACK ? 0xFFC8B8FF : 0xFFA060FF, k);
        for (int i = 0; i < n; i++) {
            float a = i * Mth.TWO_PI / n + g.t * .02f, w = .055f, u = (i * 5 % 8) / 8f;
            g.bare(c, on(g, a - w, 4.35f), on(g, a + w, 4.35f), on(g, a + w, 3.80f), on(g, a - w, 3.80f), u, 0, u + .125f, 1, col, col, col, col);
        }
    }

    private static Vector3f on(Stage g, float a, float r) {
        float x = Mth.sin(a) * r, z = Mth.cos(a) * r;
        return new Vector3f(x, g.place.ground(x, z) + .03f, z);
    }

    /** The crack that runs overhead, through the ceiling or through the sky, and what is behind it: nothing. */
    private static void fissure(Stage g) {
        float t = g.t, y = g.place.ceiling - .06f;
        if (t < Film.FISSURE) {
            return;
        }
        float runs = Film.on(t, Film.FISSURE, Film.FISSURE + 1.1f), wide = .10f + 1.3f * Film.on(t, Film.FISSURE + .4f, Film.FISSURE + 3.6f);
        VertexConsumer c = g.solid(WHITE), h = g.glow(WHITE);
        for (int b = 0; b < 7; b++) {
            // One great crack from side to side, and six that leave it
            int n = b == 0 ? 40 : 13;
            float start = .14f + b * .11f;
            Vector3f l0 = null, r0 = null;
            for (int i = 0; i <= n; i++) {
                float u = i / (float) n, along = b == 0 ? u : start, k = b == 0 ? Mth.clamp((runs - Math.abs(u - .5f) * 1.5f) * 4, 0, 1) : Mth.clamp((runs - .4f - u * .5f) * 4, 0, 1);
                float x = (along - .5f) * 34, z = 5 + 3.2f * Mth.sin(along * 9) + 1.2f * (Film.hash(Math.round(along * 40)) - .5f), jag = (Film.hash(i * 3 + b * 50) - .5f) * 1.1f;
                if (b > 0) {
                    x += u * 5 * (Film.hash(b) - .5f) + jag * u;
                    z += (b % 2 == 0 ? 1 : -1) * u * (5 + 5 * Film.hash(b + 9)) + jag * .4f;
                } else {
                    z += jag;
                }
                float w = wide * k * (b == 0 ? .30f + .70f * Mth.sin(u * Mth.PI) : .42f * (1 - u)) * (.7f + .6f * Film.hash(i * 7 + b));
                Vector3f l = b == 0 ? new Vector3f(x, y, z - w) : new Vector3f(x - w, y, z), r = b == 0 ? new Vector3f(x, y, z + w) : new Vector3f(x + w, y, z);
                if (l0 != null && k > 0) {
                    g.bare(c, l0, l, r, r0, 0, 0, 1, 1, 0xFF000000, 0xFF000000, 0xFF000000, 0xFF000000);
                    // Its lips, lit from the other side
                    int edge = Stage.mix(0xFF000000, 0xFF8A4CFF, .8f * k);
                    for (int s = 0; s < 2; s++) {
                        Vector3f p = s == 0 ? l0 : r0, q = s == 0 ? l : r, o = b == 0 ? new Vector3f(0, -.01f, s == 0 ? -.12f : .12f) : new Vector3f(s == 0 ? -.12f : .12f, -.01f, 0);
                        g.bare(h, p, q, new Vector3f(q).add(o), new Vector3f(p).add(o), 0, 0, 1, 1, edge, edge, 0xFF000000, 0xFF000000);
                    }
                    if (i % 4 == 0) {
                        // Black comes down out of it
                        float d = (Film.hash(i + b * 30) + t * .35f) % 1;
                        g.sprite(g.veil(INK), x, y - 5 * d * d, z, .35f + .5f * d, i + t, Stage.seen(0x06030C, .7f * k * (1 - d)));
                    }
                }
                l0 = l;
                r0 = r;
            }
        }
    }
}
