package com.waylays.arcanes.client.render.pollution;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.water.WaterMesh.View;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.List;

import static com.waylays.arcanes.client.render.pollution.Smog.HOT;
import static com.waylays.arcanes.client.render.pollution.Smog.RED;
import static com.waylays.arcanes.client.render.pollution.Smog.h;
import static com.waylays.arcanes.client.render.pollution.Smog.ramp;

/**
 * Polluted Magic's four spells as clouds of blood-red smoke, thick as storm clouds, with red lightning striking through
 * them and lighting them from inside. Red Miasma: a heaped cloud over the ground. Contagion: smoke wound round each one
 * who has it, bolts from one to the next. Crimson Storm: three arms of cloud whirling round the caster, lightning
 * running along them. Scarlet Collapse: smoke spiralling into a core of red light, a bank of it on the ground where the burst will
 * reach, then the burst and the ring it flings out.
 */
public final class PollutedModels {
    private PollutedModels() {}

    /** One the scene holds: where their feet are from the scene, how tall and how wide they are. */
    public record Held(Vector3f feet, float tall, float wide) {
        Vector3f up(float share) {
            return new Vector3f(feet).add(0, tall * share, 0);
        }
    }

    private static Vector3f round(float a, float r, float y) {
        return new Vector3f(Mth.cos(a) * r, y, Mth.sin(a) * r);
    }

    // ---------------------------------------------------------------- Red Miasma

    /** {@code size} its radius, {@code spread} the ticks it takes to billow out, {@code end} 1 to 0 over its last second, {@code since} its last strike. */
    public static void miasma(PoseStack ps, MultiBufferSource buffer, View view, float size, float spread, float age, float since, List<Held> struck, int seed, float end) {
        Smog c = new Smog(ps, buffer, view);
        float grow = 1 - (1 - Math.min(1, age / spread)) * (1 - Math.min(1, age / spread));
        float r = size * (.25f + .75f * grow), top = size * .3f + 1.2f, there = end * Math.min(1, age / 4);
        // Lightning first: it lights the smoke
        for (int i = 0; i < 5; i++) {
            int s = Smog.beat(age, seed, i, 9 + i * 2);
            float k = Smog.strike(age, seed, i, 9 + i * 2) * end * grow;
            Vector3f from = round(h(s) * Mth.TWO_PI, r * .85f * Mth.sqrt(h(s + 1)), top * (.55f + .5f * h(s + 2)));
            Vector3f to = i < 3 ? round(h(s + 3) * Mth.TWO_PI, r * .9f * Mth.sqrt(h(s + 4)), top * h(s + 5) * .8f + .2f)
                    : new Vector3f(from.x + (h(s + 6) - .5f) * 2.4f, .05f, from.z + (h(s + 7) - .5f) * 2.4f);
            c.bolt(from, to, s, k, .75f + .4f * h(s + 8), 2 + (s & 1));
        }
        // Its strike: down out of the top of the cloud onto the one it chose
        if (since >= 0 && since < 8) {
            float k = since < 2 ? 1 : since < 3 ? .4f : 1 - (since - 3) / 5;
            for (Held t : struck) {
                Vector3f to = t.up(.6f);
                c.bolt(new Vector3f(to.x * .5f, top + 1.6f, to.z * .5f), to, seed + (int) (since / 2) * 3, k, 1.5f, 4);
                c.light(to, 1.2f * k, 4);
            }
        }
        // The light at its heart, that the smoke's middle takes
        c.light(new Vector3f(0, top * .45f, 0), .34f, r * 1.1f);
        // Smoke lying on the ground, out past the cloud
        for (int k = 0; k < 9; k++) {
            float a = k * 2.4f + age * .002f, o = k == 0 ? 0 : r * (.45f + .45f * h(seed + k));
            c.pool(Mth.cos(a) * o, .05f + k * .012f, Mth.sin(a) * o, r * (1.05f + .3f * h(seed + k * 3)), a * 3 + age * .003f, seed + k * 5, .22f, .85f * there);
        }
        // The cloud: billows heaped over the ground, higher in the middle, rising and turning over as they go
        int n = 18 + (int) (size * 3.6f);
        for (int k = 0; k < n; k++) {
            c.living(seed, k, age, 74, (s, f) -> {
                float rr = r * Mth.sqrt(h(s)), in = 1 - rr / r, a = h(s + 1) * Mth.TWO_PI + age * .0035f;
                float y = .5f + (h(s + 2) * .85f + .25f * f) * top * (.45f + .55f * in);
                return new Smog.Spot(round(a, rr * (1 + .06f * f), y), .16f + .42f * in + .30f * y / top, .8f + .35f * h(s + 4), h(s + 5) < .22f);
            }, 3.3f * (.6f + .4f * grow), .9f * there);
        }
        // Its edge, low and dusky, rolling out over the ground
        int m = 7 + (int) (r * 1.7f);
        for (int k = 0; k < m; k++) {
            int turn = k;
            c.living(seed + 7001, k, age, 58, (s, f) -> {
                float a = (turn + .8f * h(s)) * Mth.TWO_PI / m, rr = r * (.86f + .18f * f);
                return new Smog.Spot(round(a, rr, .55f + .35f * h(s + 1)), .12f + .24f * h(s + 2), .8f + .4f * h(s + 3), h(s + 4) < .4f);
            }, 2.6f * (.5f + .5f * grow), .82f * there);
        }
        c.glow(new Vector3f(0, top * .5f, 0), r * 2.1f, 0xB01024, .34f * end * grow);
        c.strikeAll();
    }

    // ---------------------------------------------------------------- Contagion

    /** {@code since} it last jumped; {@code sick}: those who have it, the first caught first. */
    public static void contagion(PoseStack ps, MultiBufferSource buffer, View view, float age, float since, List<Held> sick, int seed, float end) {
        Smog c = new Smog(ps, buffer, view);
        float flash = Mth.clamp(1 - since / 10, 0, 1);
        for (int i = 0; i < sick.size(); i++) {
            Held t = sick.get(i);
            // From the nearest of those who had it before
            Held from = null;
            for (int j = 0; j < i; j++) {
                if (from == null || sick.get(j).feet.distanceSquared(t.feet) < from.feet.distanceSquared(t.feet)) {
                    from = sick.get(j);
                }
            }
            if (from != null) {
                float k = Math.max(flash, Smog.strike(age, seed, i + 20, 11));
                c.bolt(from.up(.55f), t.up(.55f), Smog.beat(age, seed, i + 20, 11), k * end, .8f + .6f * flash, 2);
            }
            for (int j = 0; j < 2; j++) {
                int s = Smog.beat(age, seed, i * 3 + j + 40, 7 + j * 3);
                float w = t.wide * .8f + .35f, a = h(s) * Mth.TWO_PI;
                c.bolt(new Vector3f(t.feet).add(Mth.cos(a) * w, t.tall * (.35f + .75f * h(s + 1)), Mth.sin(a) * w),
                        new Vector3f(t.feet).add(-Mth.cos(a + h(s + 2)) * w, t.tall * h(s + 3) * .8f, -Mth.sin(a + h(s + 2)) * w), s,
                        Smog.strike(age, seed, i * 3 + j + 40, 7 + j * 3) * end, .42f, 1);
            }
            c.light(t.up(.5f), .3f, 1.2f + t.tall);
        }
        for (int i = 0; i < sick.size(); i++) {
            Held t = sick.get(i);
            float w = t.wide * .75f + .28f, big = .65f + .35f * t.tall / 1.9f;
            c.floor = t.feet.y - .25f;
            c.pool(t.feet.x, t.feet.y + .05f, t.feet.z, 2.6f * big + w, age * .01f + i, seed + i, .2f, .8f * end);
            // Smoke wound round them, climbing
            for (int k = 0; k < 8; k++) {
                int n = k;
                c.living(seed + i * 613, k, age, 34, (s, f) -> {
                    float a = n * 2.4f + age * .07f, y = t.tall * ((n % 5) / 5f + .28f * f);
                    return new Smog.Spot(new Vector3f(t.feet).add(Mth.cos(a) * w, .2f + y, Mth.sin(a) * w), .22f + .5f * y / t.tall, .8f + .4f * h(s), h(s + 1) < .3f);
                }, 1.1f * big, .85f * end);
            }
            // A plume off their head
            for (int k = 0; k < 3; k++) {
                c.living(seed + i * 613 + 400, k, age, 40, (s, f) -> {
                    float a = h(s) * Mth.TWO_PI;
                    return new Smog.Spot(new Vector3f(t.feet).add(Mth.cos(a) * .35f * f, t.tall + .1f + f * 1.3f * big, Mth.sin(a) * .35f * f), .5f - .25f * f, 1 + .5f * f, f > .5f);
                }, .95f * big, .7f * end);
            }
            c.glow(t.up(.5f), 1.6f + t.tall, 0xB01024, .32f * end);
        }
        c.strikeAll();
    }

    // ---------------------------------------------------------------- Crimson Storm

    /** {@code r} its radius; {@code since} it last struck, and those it struck. */
    public static void storm(PoseStack ps, MultiBufferSource buffer, View view, float r, float age, float since, List<Held> struck, int seed, float end) {
        Smog c = new Smog(ps, buffer, view);
        float grow = Math.min(1, age / 10), wide = .4f + .6f * grow, there = end * Math.min(1, age / 4);
        // Lightning running along the arms, some of it down to the ground
        for (int i = 0; i < 6; i++) {
            int s = Smog.beat(age, seed, i, 8 + i);
            float k = Smog.strike(age, seed, i, 8 + i) * end * grow, a = h(s) * Mth.TWO_PI, y = .7f + 1.5f * h(s + 1);
            if (i < 4) {
                // A crescent: three bolts end to end round the eye
                float span = .5f + .35f * h(s + 2), rad = r * (.72f + .1f * h(s + 3)) * wide;
                for (int j = 0; j < 3; j++) {
                    float a0 = a + j * span + age * .05f;
                    c.bolt(round(a0, rad, y + .5f * Mth.sin(j * 1.05f)), round(a0 + span, rad, y + .5f * Mth.sin((j + 1) * 1.05f)), s + j * 31, k, j == 1 ? 1.05f : .65f, 1);
                }
            } else {
                c.bolt(round(a, r * .85f * wide, 3.1f), round(a + .3f, r * .7f * wide, .05f), s, k, 1.1f, 3);
            }
        }
        if (since >= 0 && since < 6) {
            float k = since < 1.5f ? 1 : 1 - (since - 1.5f) / 4.5f;
            Vector3f eye = new Vector3f(0, 1.3f, 0);
            for (int i = 0; i < struck.size(); i++) {
                Held t = struck.get(i);
                // From beside the caster, not out of their own eyes
                Vector3f out = t.up(.5f).sub(eye);
                Vector3f hand = new Vector3f(eye).fma(Math.min(.9f, out.length() * .4f) / Math.max(.01f, out.length()), out);
                c.bolt(hand, t.up(.5f), seed + i * 19 + (int) since, k, 1.3f, 3);
                c.light(t.up(.5f), k, 3.5f);
            }
        }
        for (int k = 0; k < 9; k++) {
            float a = k * Mth.TWO_PI / 9 + age * .06f;
            c.pool(Mth.cos(a) * r * .8f * wide, .05f + k * .008f, Mth.sin(a) * r * .8f * wide, r * .75f, -a, seed + k, .2f, .8f * there);
        }
        // Three arms of cloud whirling round the eye, leaning back as they climb, dark at the foot and torn at the crest;
        // between them one sees out, and in
        for (int arm = 0; arm < 3; arm++) {
            for (int k = 0; k < 9; k++) {
                float along = k / 8f, lead = arm * Mth.TWO_PI / 3 + age * .075f - along * 1.45f, thin = Mth.sin((along * .8f + .15f) * Mth.PI);
                for (int up = 0; up < 3; up++) {
                    int s = seed + arm * 1009 + k * 71 + up * 13;
                    if (up == 2 && h(s + 5) < .4f) {
                        continue;
                    }
                    float o = r * (.97f - up * .04f) * (.95f + .1f * h(s)) * wide, y = .55f + up * (.75f + .45f * thin);
                    c.puff(round(lead - up * .16f, o, y + .2f * Mth.sin(age * .15f + k * 1.7f)), (2.1f + 1.1f * thin + .5f * h(s + 2)) * (up == 2 ? .8f : 1), (h(s + 3) - .5f) * .8f,
                            up == 2 || h(s + 4) < .2f ? 12 + (k & 3) : s & 11, .2f + .16f * up + .16f * h(s + 1), (up == 2 ? .6f : .92f) * Math.min(1, thin * 1.5f) * there);
                }
            }
        }
        // Rags of it drawn round the eye, thin enough to see through
        for (int k = 0; k < 7; k++) {
            int s = seed + 5000 + k * 11;
            float a = h(s) * Mth.TWO_PI + age * .11f, rad = 2.8f + 1.6f * h(s + 1), y = (age * .04f + h(s + 2) * 3) % 3;
            c.puff(round(a, rad * wide, y), 1.5f, a % .6f, 12 + (k & 3), .45f, .4f * Mth.sin(y / 3 * Mth.PI) * there);
        }
        c.glow(new Vector3f(0, 1.2f, 0), 5, RED, .22f * end * grow);
        c.strikeAll();
    }

    // ---------------------------------------------------------------- Scarlet Collapse

    /** {@code r} how far it will reach, {@code gather} the ticks before it bursts, {@code after} those its burst is seen. */
    public static void collapse(PoseStack ps, MultiBufferSource buffer, View view, float r, float gather, float after, float age, int seed) {
        Smog c = new Smog(ps, buffer, view);
        Vector3f core = new Vector3f(0, 1.4f, 0);
        if (age < gather) {
            gathering(c, core, r, age / gather, age, seed);
        } else {
            burst(c, core, r, (age - gather) / after, age - gather, seed);
        }
        c.strikeAll();
    }

    private static void gathering(Smog c, Vector3f core, float r, float g, float age, int seed) {
        float in = Math.min(1, age / 8);
        // Lightning out of the core, more and more of it
        for (int i = 0; i < 3 + (int) (g * 7); i++) {
            float every = 9 - 4 * g;
            int s = Smog.beat(age, seed, i, every);
            float a = h(s) * Mth.TWO_PI, len = 2 + r * .7f * h(s + 1);
            c.bolt(core, new Vector3f(core).add(Mth.cos(a) * len, (h(s + 2) * 1.5f - .5f) * len * .35f, Mth.sin(a) * len), s, Smog.strike(age, seed, i, every), .6f + .7f * g, 2);
        }
        c.light(core, .5f + .6f * g, 3 + r * .5f * g);
        // A bank of it on the ground, where the burst will reach
        int m = 12 + (int) (r * 1.6f);
        for (int k = 0; k < m; k++) {
            int s = seed + k * 7;
            float a = k * Mth.TWO_PI / m + age * .008f;
            if (k % 2 == 0) {
                c.pool(Mth.cos(a) * r * .97f, .05f + (k % 8) * .01f, Mth.sin(a) * r * .97f, 3.6f, -a, s, .25f, .85f * in);
            }
            c.puff(round(a, r * (.95f + .06f * h(s)), .6f + .3f * h(s + 1)), 2.5f + .7f * h(s + 2), (h(s + 3) - .5f) * .8f, k % 3 == 0 ? 4 + (k & 3) : s & 11, .22f + .16f * h(s + 4), .9f * in);
        }
        for (int k = 0; k < 6; k++) {
            float a = k * 2.4f - age * .03f, o = r * (.25f + .35f * h(seed + k * 3));
            c.pool(Mth.cos(a) * o, .11f + k * .01f, Mth.sin(a) * o, r * 1.05f, a * 2 - age * .02f, seed + k, .34f, .85f * in);
        }
        // Smoke drawn in, spiralling to the core
        for (int k = 0; k < 42; k++) {
            int s = seed + 900 + k * 5;
            float f = (h(s) + age * (.016f + .014f * g)) % 1, rad = r * .95f * (1 - f), a = h(s + 1) * Mth.TWO_PI + f * f * 5 + age * .01f;
            float y = Mth.lerp(f, .6f + 3.2f * h(s + 2), core.y);
            c.puff(round(a, rad, y), 3.2f - 1.7f * f, (h(s + 3) - .5f) * .8f, h(s + 4) < .3f ? 12 + (k & 3) : s & 11, .2f + .5f * f, .92f * in * Math.min(1, f * 6) * ramp(1 - f, 0, .12f));
        }
        // The core: a knot of cloud, tighter and brighter as it fills
        for (int k = 0; k < 12; k++) {
            int s = seed + 3000 + k * 13;
            float a = h(s) * Mth.TWO_PI + age * .15f, b = (h(s + 1) - .5f) * 2.4f, o = .35f + .5f * g;
            c.puff(new Vector3f(core).add(Mth.cos(a) * Mth.cos(b) * o, Mth.sin(b) * o, Mth.sin(a) * Mth.cos(b) * o), 1.2f + 1.5f * g, a % .8f, s & 11, .7f, .9f * in);
        }
        c.glow(core, 2.6f + 5 * g, RED, .6f);
        c.glow(core, .9f + 1.6f * g, HOT, .55f + .4f * g);
    }

    private static void burst(Smog c, Vector3f core, float r, float t, float since, int seed) {
        t = Math.min(1, t);
        float s2 = Math.min(1, since / 10), rad = r * (1 - (1 - s2) * (1 - s2)), left = 1 - ramp(t, .35f, 1);
        for (int i = 0; i < 12 && since < 10; i++) {
            float a = i * Mth.TWO_PI / 12 + h(seed + i) * .5f;
            c.bolt(core, round(a, r * (.7f + .3f * h(seed + i * 7)), .2f + 2.4f * h(seed + i * 3)), seed + i * 13 + (int) (since / 2) * 5, since < 3 ? 1 : 1 - (since - 3) / 7, 1.5f, 4);
        }
        c.light(core, 1.3f * (1 - t), r * 1.2f);
        for (int k = 0; k < 10; k++) {
            float a = k * 2.4f;
            c.pool(Mth.cos(a) * rad * .5f, .05f + k * .01f, Mth.sin(a) * rad * .5f, rad * 1.1f, a, seed + k, .3f, .85f * left);
        }
        // The ring flung out, a second one behind it
        for (int k = 0; k < 40; k++) {
            int s = seed + k * 7;
            boolean second = k >= 28;
            float a = (second ? k * Mth.TWO_PI / 12 : k * Mth.TWO_PI / 28) + h(s) * .2f, o = rad * (second ? .62f : 1) * (.94f + .1f * h(s + 1));
            c.puff(round(a, o, (second ? 1 : .8f) + h(s + 2) * (second ? 1.8f : 1.1f) + t), 3.2f + 2 * t, (h(s + 3) - .5f) * .8f, h(s + 4) < .3f + .5f * t ? 12 + (k & 3) : s & 11,
                    .3f + .3f * h(s + 5), .95f * left);
        }
        // What boils up where it burst
        for (int k = 0; k < 16; k++) {
            int s = seed + 2000 + k * 7;
            float a = h(s) * Mth.TWO_PI, o = r * .42f * Mth.sqrt(h(s + 1)) * (.4f + .6f * s2), y = .8f + h(s + 2) * (1.5f + 3.6f * s2) + 1.6f * t;
            c.puff(round(a, o, y), (2.6f + 1.8f * h(s + 3)) * (.6f + .4f * s2) + 1.2f * t, (h(s + 4) - .5f) * .8f, s & 11, .3f + .1f * y, .95f * left);
        }
        c.glow(core, r * 2.4f * (1 - t * .5f), RED, .9f * (1 - t) * (1 - t));
        c.glow(core, r * 1.1f * (1 - t), HOT, (1 - t) * (1 - t));
    }
}
