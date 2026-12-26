package com.waylays.arcanes.client.render.nexus;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The script of the Appropriation of the Nexus, two minutes of it: when each thing happens, where the eye is, what whoever plays it does with their body. One thing at a time. Only numbers: seconds,
 * blocks (the Nexus stands on the origin, one comes to it from +Z), radians. The soundtrack (tools/nexus_assets.py) is cut on the same instants.
 */
final class Film {
    static final float LONG = 122.5f;
    /** Someone of the Bureau comes; is not; says so; goes to it; sees themselves in it, who stirs first; puts a hand on it. */
    static final float WALKS = 3, UNMASKS = 9.4f, SAYS = 12.6f, COMES = 17.8f, MEETS = 21.2f, STIRS = 22.9f, INHALES = 25, LIFTS = 26, HOVERS = 27.4f, TOUCH = 30;
    /** It breaks from where they touch it; throws them; its chains; what they weigh; what they do about it. */
    static final float CRACK = 32.6f, THROWN = 34.2f, WRITES = 45.4f, LOOSE = 48, HUNG = 51.5f, NO = 54, SNAPS = 57, LET_GO = 60.2f;
    /** The black that climbs them, twice; their reflection, that speaks; five of them; the sphere. */
    static final float INK = 61.5f, USELESS = 62.8f, REFUSES = 66.4f, DOUBLES = 69.4f, LOST = 73.6f, INK_AGAIN = 74.8f, SPHERE = 78.4f, TAKEN = 81.2f, NEARS = 84.4f, ALL_BUT = 86.4f, ENTERS = 89.3f;
    /** Not a sound but a heart; it is theirs; what goes through them (see Visions); the ground; a few words; the way out; a coin; all begins to shake; what they forgot they take back. */
    static final float HUSH = 91.5f, REACHES = 92.5f, FALLS_IN = 93.1f, DROP = 94.9f, FALLS = 101, LANDS = 101.7f, BREATH = 104, SPEAKS = 107.8f, WALLS = 111.8f, SHUT = 114.4f, SMOKE = 115, COIN = 116.5f, QUAKES = 118, OPENS = 118.9f, SINKS = 119.45f, SHUTS = 120.2f, NIGHT = 120.8f;
    /** When each chain leaves the Nexus: two wrists, two ankles, the chest; and, once one is broken, two more. */
    static final float[] CHAINS = {37, 38.9f, 40.8f, 41.7f, 43.5f, 58.9f, 59.5f};
    /** How long it takes to reach them. */
    static final float REACH = .55f;
    /** Where they hang in their chains; where they stand to touch it, their arm straight. */
    static final float HANG_Y = 2.5f, HANG_Z = 6.2f, TOUCH_Z = 1.3665f;

    /** From when to when it is seen by their own eyes. */
    static final float EYES = 29.05f, NO_EYES = 30.25f;

    private Film() {}

    static boolean own(float t) {
        return t >= EYES && t < NO_EYES;
    }

    /** What moment is seen at {@code t}: that one; but as the chain gives, time drags, then catches up (what is heard does not). */
    static float seen(float t) {
        return t - .48f * on(t, 56.96f, 57.8f) * (1 - on(t, 57.95f, 58.7f));
    }

    /** How many times it has beaten: from when they step towards it, quicker and quicker, until they touch it. */
    private static float beats(float t) {
        float x = Mth.clamp(t - 12, 0, TOUCH - 12);
        return .55f * x + 1.75f * x * x * x / (3 * 324);
    }

    /** Each beat, dying away: from 1. */
    static float beat(float t) {
        if (t < 12 || t >= TOUCH) {
            return 0;
        }
        float x = t - 12, often = .55f + 1.75f * x * x / 324, b = beats(t);
        return (float) Math.exp(-(b - Mth.floor(b)) / often * 5.5f);
    }

    /** From 0 at {@code a} to 1 at {@code b}, without a jolt. */
    static float on(float t, float a, float b) {
        float k = Mth.clamp((t - a) / (b - a), 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** 0 before {@code a}, then dying away from 1, {@code s} seconds to a third. */
    static float hit(float t, float a, float s) {
        return t < a ? 0 : (float) Math.exp((a - t) / s);
    }

    static float hash(float n) {
        float s = Mth.sin(n * 12.9898f + 4.1414f) * 43758.547f;
        return s - Mth.floor(s);
    }

    /** A wandering number, -1 to 1. */
    static float drift(float t, float seed) {
        return .6f * Mth.sin(t * 1.7f + seed * 3.1f) + .4f * Mth.sin(t * 3.1f + seed * 7.7f);
    }

    // ---------------------------------------------------------------- the eye

    /** One take: from when, the eye's way, what it looks at on the way, how wide it sees (degrees), how it leans. */
    private record Take(float from, Vector3f eye0, Vector3f eye1, Vector3f at0, Vector3f at1, float fov0, float fov1, float roll0, float roll1) {}

    private static Vector3f v(float x, float y, float z) {
        return new Vector3f(x, y, z);
    }

    private static final Take[] TAKES = {
            // It, and someone who looks at it
            new Take(0, v(-2.3f, 1.0f, 13.4f), v(-1.7f, 1.2f, 12.0f), v(0, 3.3f, 0), v(0, 3.1f, 0), 60, 56, 0, 0),
            // They come, a coin in the air
            new Take(4.4f, v(2.7f, 1.5f, 3.4f), v(1.9f, 1.5f, 2.4f), v(0, 1.35f, 8.4f), v(0, 1.35f, 4.7f), 40, 44, 0, 0),
            // They are not who they were
            new Take(8.8f, v(.9f, 1.25f, 1.7f), v(.7f, 1.45f, 2.1f), v(0, 1.05f, 4.6f), v(0, 1.30f, 4.6f), 46, 40, 0, 0),
            new Take(12.3f, v(.60f, 1.62f, 2.9f), v(.48f, 1.62f, 3.0f), v(0, 1.60f, 4.6f), v(0, 1.60f, 4.6f), 38, 35, 0, 0),
            // It comes down to them
            new Take(15.2f, v(-1.4f, 1.2f, 7.4f), v(-1.2f, 1.3f, 7.0f), v(0, 2.9f, 0), v(0, 2.4f, 0), 58, 56, 0, 0),
            new Take(17.8f, v(6.4f, 1.6f, 3.2f), v(5.0f, 1.6f, 2.0f), v(0, 1.9f, 2.0f), v(0, 1.75f, .9f), 50, 46, 0, 0),
            // Someone in the crystal, who stirs first
            new Take(21.0f, v(-1.25f, 2.05f, 3.3f), v(-1.02f, 1.95f, 2.8f), v(.10f, 1.52f, .4f), v(-.02f, 1.60f, .3f), 42, 32, 0, 0),
            new Take(24.7f, v(1.02f, 1.64f, .92f), v(.96f, 1.64f, 1.0f), v(0, 1.62f, 1.8f), v(0, 1.62f, 1.7f), 46, 42, 0, 0),
            // A hand, a finger's breadth away
            new Take(26.6f, v(1.85f, 1.62f, 2.15f), v(1.45f, 1.50f, 1.85f), v(.28f, 1.29f, .95f), v(.34f, 1.29f, .84f), 40, 28, 0, 0),
            // By their own eyes: a hand, a hand that meets it; then nothing
            new Take(EYES, v(.02f, 1.66f, 1.44f), v(.02f, 1.655f, 1.40f), v(.20f, 1.42f, .2f), v(.22f, 1.40f, .2f), 74, 70, 0, 0),
            // All goes out
            new Take(NO_EYES, v(-2.7f, 1.6f, 4.7f), v(-2.4f, 1.6f, 4.3f), v(0, 1.9f, .8f), v(0, 1.8f, .8f), 52, 50, 0, 0),
            new Take(31.1f, v(-1.6f, 1.80f, 1.9f), v(-1.4f, 1.76f, 1.8f), v(-.30f, 1.56f, .95f), v(-.30f, 1.56f, .95f), 38, 34, 0, 0),
            // It breaks, from there
            new Take(32.4f, v(1.7f, 2.0f, 2.7f), v(2.1f, 2.1f, 3.2f), v(.10f, 1.7f, .7f), v(.05f, 2.2f, .5f), 50, 58, 0, 2),
            new Take(THROWN, v(7.4f, 1.7f, 4.4f), v(6.6f, 1.8f, 4.6f), v(0, 1.9f, 2.4f), v(0, 2.0f, 3.2f), 58, 58, 0, 0),
            // One chain, from it to them; then the next
            new Take(36.1f, v(5.9f, 2.0f, 4.7f), v(5.5f, 2.0f, 4.5f), v(0, 2.2f, 2.9f), v(0, 2.2f, 2.9f), 62, 60, 0, 0),
            new Take(38.4f, v(-1.7f, 1.8f, 8.7f), v(-1.5f, 1.8f, 8.3f), v(0, 2.3f, 1.5f), v(0, 2.1f, 1.5f), 56, 54, 0, 0),
            new Take(40.3f, v(2.0f, .50f, 7.6f), v(1.7f, .55f, 7.4f), v(0, 1.2f, 2.8f), v(0, .95f, 3.4f), 58, 54, 0, 0),
            new Take(43.0f, v(-6.3f, 2.0f, 4.6f), v(-5.0f, 2.2f, 4.0f), v(0, 2.1f, 3.0f), v(0, 2.2f, 3.0f), 60, 56, 0, 0),
            // Nothing weighs any more
            new Take(47.8f, v(4.2f, .5f, 9.8f), v(4.9f, 1.4f, 9.2f), v(0, 1.4f, 5.2f), v(0, 2.9f, 4.4f), 62, 64, 0, 0),
            // They pull; one gives
            new Take(53.0f, v(-3.1f, 4.7f, 4.1f), v(-2.7f, 4.6f, 4.4f), v(0, 3.7f, 6.0f), v(0, 3.8f, 6.0f), 46, 42, 0, 0),
            new Take(56.4f, v(3.7f, 3.4f, 8.0f), v(3.9f, 3.6f, 7.8f), v(.4f, 3.4f, 5.0f), v(.4f, 3.7f, 5.2f), 56, 54, 0, 0),
            new Take(58.6f, v(6.2f, 3.3f, 4.3f), v(5.7f, 3.4f, 4.2f), v(0, 3.3f, 3.1f), v(0, 3.4f, 3.4f), 60, 56, 0, 0),
            // It climbs them
            new Take(61.2f, v(-3.4f, 2.4f, 5.2f), v(-3.1f, 2.8f, 5.3f), v(0, 2.9f, 6.0f), v(0, 3.2f, 6.0f), 48, 46, 0, 0),
            new Take(62.7f, v(-.30f, 3.30f, 3.3f), v(-.16f, 3.22f, 2.7f), v(0, 2.98f, .3f), v(0, 3.0f, .3f), 40, 34, 0, 0),
            new Take(65.2f, v(-3.0f, 4.6f, 4.0f), v(-2.6f, 4.5f, 4.3f), v(0, 3.4f, 6.1f), v(0, 3.5f, 6.1f), 50, 46, 0, 0),
            // Five of them (see eye), and one that is not quite right
            new Take(69.2f, null, null, null, null, 60, 58, 0, 0),
            new Take(71.9f, v(.55f, 4.3f, 6.5f), v(.75f, 4.3f, 6.6f), v(3.14f, 3.65f, 7.22f), v(3.14f, 3.7f, 7.22f), 46, 42, 0, 0),
            new Take(73.4f, v(.20f, 4.55f, 8.6f), v(.05f, 4.5f, 8.2f), v(-1.2f, 3.9f, 4.6f), v(-1.3f, 3.95f, 4.4f), 42, 37, 0, 0),
            // They all say it
            new Take(74.7f, v(2.9f, 6.3f, 12.4f), v(2.3f, 6.1f, 12.0f), v(0, 3.5f, 5.8f), v(0, 3.5f, 5.8f), 52, 48, 0, 0),
            new Take(76.4f, v(3.0f, 4.6f, 4.0f), v(2.6f, 4.5f, 4.3f), v(0, 3.5f, 6.1f), v(0, 3.6f, 6.1f), 50, 46, 0, 0),
            // Its heart comes out of it, and over them
            new Take(77.9f, v(-6.4f, 6.1f, 5.4f), v(-5.9f, 6.3f, 5.0f), v(0, 3.9f, 1.8f), v(0, 5.0f, 3.2f), 60, 62, 0, 0),
            // One of them is not like the others
            new Take(80.5f, v(-1.9f, 4.7f, 8.7f), v(-1.6f, 4.6f, 8.4f), v(.55f, 3.75f, 6.3f), v(.55f, 3.8f, 6.3f), 50, 45, 0, 0),
            new Take(82.25f, v(7.2f, 4.0f, 10.2f), v(6.6f, 4.2f, 9.8f), v(0, 4.8f, 6.2f), v(0, 4.9f, 6.2f), 62, 60, 0, 0),
            // Forehead to forehead
            new Take(84.1f, v(4.6f, 4.3f, 7.4f), v(3.9f, 4.3f, 6.9f), v(0, 5.4f, 6.1f), v(0, 4.7f, 6.0f), 56, 48, 0, 0),
            new Take(86.2f, v(1.55f, 4.80f, 7.35f), v(1.30f, 4.70f, 7.15f), v(.04f, 4.18f, 5.8f), v(.03f, 4.16f, 5.8f), 40, 34, 0, 0),
            new Take(89.2f, v(-2.6f, 4.6f, 3.9f), v(-1.7f, 4.5f, 4.2f), v(0, 3.8f, 6.2f), v(0, 3.95f, 6.2f), 48, 40, 0, 0),
            // Not a sound
            new Take(HUSH, v(-.50f, 4.75f, 4.1f), v(-.35f, 4.7f, 4.4f), v(0, 4.05f, 6.2f), v(0, 4.08f, 6.2f), 34, 31, 0, 0),
            new Take(REACHES, v(4.6f, 3.0f, 10.6f), v(3.9f, 3.1f, 9.8f), v(0, 4.6f, 6.2f), v(0, 3.9f, 6.2f), 62, 56, 0, 0),
            new Take(DROP, v(-7.4f, 3.2f, 11.4f), v(-6.4f, 3.3f, 10.4f), v(0, 3.3f, 4.8f), v(0, 3.3f, 4.8f), 52, 48, 0, 0),
            // Themselves, between two memories
            new Take(95.4f, v(-.70f, 4.5f, 4.5f), v(-.30f, 4.3f, 4.9f), v(0, 3.95f, 6.2f), v(0, 4.05f, 6.2f), 40, 33, 0, 0),
            // The ground
            new Take(FALLS, v(3.0f, .6f, 10.0f), v(2.8f, .7f, 9.7f), v(0, 1.7f, 6.2f), v(0, 1.0f, 6.2f), 56, 50, 0, 0),
            new Take(103.6f, v(.95f, 1.72f, 8.3f), v(.80f, 1.70f, 8.1f), v(-.14f, 1.38f, 6.6f), v(-.14f, 1.40f, 6.6f), 42, 38, 0, 0),
            new Take(107.3f, v(.35f, 1.60f, 9.1f), v(.25f, 1.60f, 8.7f), v(0, 1.45f, 6.2f), v(0, 1.48f, 6.2f), 38, 35, 0, 0),
            // And they are gone
            new Take(111.6f, v(0, 1.5f, 13.0f), v(0, 1.45f, 12.0f), v(0, 1.35f, 6.2f), v(0, 1.35f, 6.2f), 46, 44, 0, 0),
            new Take(116.2f, v(-1.35f, 1.10f, 2.75f), v(-1.05f, .72f, 2.15f), v(-.34f, .75f, 1.1f), v(-.34f, .02f, 1.1f), 42, 34, 0, 0),
    };

    /** The eye at {@code t}: where it is, where it looks, how wide, how it leans. */
    static final class Eye {
        final Vector3f at = new Vector3f(), to = new Vector3f();
        float fov, roll;
    }

    /** (kept in the open by whoever knows the place: see NexusShow) */
    static Eye eye(float t) {
        int seen = Visions.at(t);
        if (seen >= 0) {
            return Visions.eye(seen, t);
        }
        int i = 0;
        while (i + 1 < TAKES.length && t >= TAKES[i + 1].from) {
            i++;
        }
        Take k = TAKES[i];
        float end = i + 1 < TAKES.length ? TAKES[i + 1].from : LONG, u = Mth.clamp((t - k.from) / (end - k.from), 0, 1), w = u * u * (3 - 2 * u) * .6f + u * .4f;
        Eye e = new Eye();
        if (k.eye0 == null) {
            // Round them
            float a = -2.4f + 1.4f * w, r = 7.2f - .5f * w;
            e.at.set(Mth.sin(a) * r, 4.1f, HANG_Z + Mth.cos(a) * r);
            e.to.set(0, 3.5f, HANG_Z);
        } else {
            e.at.set(k.eye0).lerp(k.eye1, w);
            e.to.set(k.at0).lerp(k.at1, w);
        }
        e.fov = Mth.lerp(w, k.fov0, k.fov1);
        e.roll = Mth.lerp(w, k.roll0, k.roll1) * Mth.DEG_TO_RAD;
        float s = shakes(t);
        if (s > .001f) {
            float n = t * 21;
            e.at.add(.07f * s * drift(n, 1), .06f * s * drift(n, 2), .04f * s * drift(n, 3));
            e.to.add(.10f * s * drift(n, 4), .10f * s * drift(n, 5), 0);
            e.roll += .012f * s * drift(n, 6);
        }
        return e;
    }

    /** How hard all shakes: only when something strikes. */
    static float shakes(float t) {
        float s = 1.0f * hit(t, CRACK, .3f) + 2.4f * hit(t, THROWN, .35f) + 1.0f * hit(t, LOOSE, .5f) + 1.5f * hit(t, SNAPS, .25f) + .35f * on(t, SPHERE, 81) * (1 - on(t, HUSH - .1f, HUSH)) + 1.8f * hit(t, DROP, .3f)
                + 1.0f * hit(t, LANDS, .18f) + .30f * on(t, QUAKES, QUAKES + 1.2f) + .12f * beat(t) * on(t, 20, 29);
        for (float c : CHAINS) {
            s += .8f * hit(t, c + REACH, .16f);
        }
        return s;
    }

    // ---------------------------------------------------------------- the body

    static final int X = 0, Y = 1, Z = 2, YAW = 3, LEAN = 4, TWIST = 5, TILT = 6, NOD = 7, LOOK = 8, CANT = 9, R_ARM = 10, R_OUT = 11, L_ARM = 12, L_OUT = 13, R_LEG = 14, R_WIDE = 15, L_LEG = 16, L_WIDE = 17,
            DROP_HIP = 18, SIZE = 19, WIDE = 20, PARTS = 21;

    /** A moment of the body: when, then what differs from standing still at the place named. */
    private static final class Key {
        final float at;
        final float[] p = new float[PARTS];

        Key(float at, float x, float y, float z, float yaw, float... more) {
            this.at = at;
            p[X] = x;
            p[Y] = y;
            p[Z] = z;
            p[YAW] = yaw;
            p[SIZE] = p[WIDE] = 1;
            for (int i = 0; i + 1 < more.length; i += 2) {
                p[(int) more[i]] = more[i + 1];
            }
        }
    }

    /** A pose, standing still but for what is said of it. */
    static float[] pose(float x, float y, float z, float yaw, float... more) {
        return new Key(0, x, y, z, yaw, more).p;
    }

    private static final float AHEAD = Mth.HALF_PI, AWAY = Mth.PI;

    private static final Key[] KEYS = {
            new Key(0, 0, 0, 10.6f, 0, NOD, -.12f, L_ARM, .75f),
            new Key(WALKS, 0, 0, 10.6f, 0, NOD, -.12f, L_ARM, .75f),
            new Key(8.2f, 0, 0, 4.6f, 0, NOD, -.10f, L_ARM, .75f),
            // They lift their head, and let go of who they were
            new Key(9.2f, 0, 0, 4.6f, 0, NOD, .22f, L_ARM, .75f, L_OUT, .04f),
            new Key(11.6f, 0, 0, 4.6f, 0, NOD, -.12f, CANT, .05f, L_ARM, .75f, R_OUT, .08f),
            new Key(12.6f, 0, 0, 4.6f, 0, NOD, -.08f, CANT, .10f, LOOK, -.10f, L_ARM, .75f, R_OUT, .06f),
            new Key(15.6f, 0, 0, 4.6f, 0, NOD, -.14f, CANT, .02f, L_ARM, .70f, R_OUT, .05f),
            new Key(COMES, 0, 0, 4.6f, 0, NOD, -.12f, L_ARM, .70f),
            new Key(MEETS, 0, 0, 1.85f, 0, NOD, .02f, L_ARM, .55f),
            new Key(24.6f, 0, 0, 1.85f, 0, NOD, .02f, L_ARM, .55f),
            new Key(25.4f, 0, 0, 1.80f, 0, NOD, -.05f, CANT, -.14f, L_ARM, .55f),
            new Key(LIFTS, 0, 0, 1.75f, 0, NOD, .02f, CANT, -.10f, L_ARM, .55f),
            // A straight arm; a finger's breadth; then nothing between
            new Key(HOVERS, 0, 0, TOUCH_Z + .075f, 0, NOD, .10f, LOOK, .10f, R_ARM, AHEAD, L_ARM, .55f),
            new Key(29.5f, 0, 0, TOUCH_Z + .070f, 0, NOD, .10f, LOOK, .10f, R_ARM, AHEAD, L_ARM, .75f),
            new Key(TOUCH, 0, 0, TOUCH_Z, 0, NOD, .08f, LOOK, .06f, R_ARM, AHEAD, L_ARM, .70f),
            new Key(CRACK, 0, 0, TOUCH_Z, 0, NOD, -.04f, R_ARM, AHEAD, L_ARM, .30f),
            // It holds their hand; it throws them
            new Key(33.4f, 0, 0, TOUCH_Z, 0, NOD, .30f, LEAN, -.02f, LOOK, .2f, R_ARM, AHEAD, L_ARM, 1.35f, L_OUT, .25f, L_LEG, -.25f),
            new Key(THROWN, 0, 0, TOUCH_Z, 0, NOD, -.05f, R_ARM, AHEAD, L_ARM, 1.45f, L_OUT, .25f, L_LEG, -.30f, R_LEG, .1f),
            new Key(34.5f, 0, .30f, 2.9f, 0, NOD, .30f, LEAN, .30f, R_ARM, 1.7f, R_OUT, .35f, L_ARM, 1.6f, L_OUT, .45f, R_LEG, .75f, L_LEG, .55f),
            new Key(35.3f, 0, 0, 5.8f, 0, NOD, .10f, LEAN, .34f, R_ARM, .5f, R_OUT, .55f, L_ARM, .4f, L_OUT, .55f, R_LEG, .62f, L_LEG, -.55f, DROP_HIP, .12f),
            new Key(36.6f, 0, 0, HANG_Z, 0, NOD, -.08f, LEAN, .10f, R_ARM, .15f, R_OUT, .14f, L_ARM, .1f, L_OUT, .14f, R_LEG, .22f, L_LEG, -.22f, DROP_HIP, .02f),
            new Key(37.5f, 0, 0, HANG_Z, 0, NOD, -.10f, LEAN, .02f, R_ARM, .3f, R_OUT, .16f, L_ARM, .1f, L_OUT, .14f, R_LEG, .22f, L_LEG, -.22f, DROP_HIP, .02f),
            // Held: a wrist, the other
            new Key(37.8f, 0, 0, HANG_Z - .10f, 0, NOD, .05f, LOOK, .35f, LEAN, .16f, TWIST, .18f, R_ARM, 1.40f, R_OUT, .10f, L_ARM, -.1f, L_OUT, .2f, R_LEG, .30f, L_LEG, -.30f, DROP_HIP, .04f),
            new Key(39.4f, 0, 0, HANG_Z, 0, NOD, .05f, LOOK, .30f, LEAN, -.10f, TWIST, .10f, R_ARM, 1.45f, R_OUT, .12f, L_ARM, .5f, L_OUT, .2f, R_LEG, .30f, L_LEG, -.30f, DROP_HIP, .04f),
            new Key(39.7f, 0, 0, HANG_Z - .08f, 0, NOD, .10f, LOOK, -.30f, LEAN, .14f, TWIST, -.10f, R_ARM, 1.40f, R_OUT, .10f, L_ARM, 1.45f, L_OUT, .10f, R_LEG, .28f, L_LEG, -.30f, DROP_HIP, .04f),
            // Their ankles
            new Key(41.2f, 0, 0, HANG_Z, 0, NOD, .35f, LEAN, -.12f, R_ARM, 1.40f, R_OUT, .14f, L_ARM, 1.40f, L_OUT, .14f, R_LEG, .20f, L_LEG, -.28f, DROP_HIP, .03f),
            new Key(41.55f, 0, 0, HANG_Z, 0, NOD, .45f, LEAN, .05f, R_ARM, 1.35f, R_OUT, .14f, L_ARM, 1.40f, L_OUT, .14f, R_LEG, .55f, R_WIDE, .10f, L_LEG, -.30f, DROP_HIP, .08f),
            new Key(42.45f, 0, 0, HANG_Z, 0, NOD, .40f, LEAN, -.05f, R_ARM, 1.40f, R_OUT, .16f, L_ARM, 1.35f, L_OUT, .16f, R_LEG, .42f, R_WIDE, .12f, L_LEG, .10f, L_WIDE, .12f, DROP_HIP, .05f),
            // Their chest
            new Key(44.0f, 0, 0, HANG_Z, 0, NOD, -.05f, LEAN, -.12f, R_ARM, 1.40f, R_OUT, .20f, L_ARM, 1.40f, L_OUT, .20f, R_LEG, .25f, R_WIDE, .12f, L_LEG, .05f, L_WIDE, .12f, DROP_HIP, .03f),
            new Key(44.25f, 0, 0, HANG_Z - .15f, 0, NOD, .45f, LEAN, .38f, R_ARM, 1.05f, R_OUT, .22f, L_ARM, 1.05f, L_OUT, .22f, R_LEG, .30f, R_WIDE, .12f, L_LEG, -.05f, L_WIDE, .12f, DROP_HIP, .05f),
            new Key(45.2f, 0, 0, HANG_Z, 0, NOD, -.06f, LEAN, -.10f, R_ARM, 1.35f, R_OUT, .22f, L_ARM, 1.35f, L_OUT, .22f, R_LEG, .16f, R_WIDE, .10f, L_LEG, -.06f, L_WIDE, .10f, DROP_HIP, .01f),
            new Key(LOOSE, 0, 0, HANG_Z, 0, NOD, .10f, LEAN, -.06f, R_ARM, 1.30f, R_OUT, .22f, L_ARM, 1.30f, L_OUT, .22f, R_LEG, .14f, R_WIDE, .10f, L_LEG, -.06f, L_WIDE, .10f, DROP_HIP, .01f),
            // Up; as far as the chains let them
            new Key(49.4f, 0, .7f, HANG_Z, 0, NOD, .42f, LEAN, .04f, R_ARM, 1.15f, R_OUT, .35f, L_ARM, 1.15f, L_OUT, .35f, R_LEG, .22f, R_WIDE, .08f, L_LEG, .05f, L_WIDE, .08f),
            new Key(HUNG, 0, HANG_Y + .15f, HANG_Z, 0, NOD, .10f, LEAN, -.10f, R_ARM, 1.10f, R_OUT, .48f, L_ARM, 1.10f, L_OUT, .48f, R_LEG, .25f, R_WIDE, .08f, L_LEG, .10f, L_WIDE, .08f),
            new Key(53.0f, 0, HANG_Y, HANG_Z, 0, NOD, -.04f, LEAN, -.06f, R_ARM, 1.15f, R_OUT, .45f, L_ARM, 1.15f, L_OUT, .45f, R_LEG, .22f, R_WIDE, .07f, L_LEG, .06f, L_WIDE, .07f),
            // No
            new Key(54.0f, 0, HANG_Y, HANG_Z, 0, NOD, .20f, LOOK, .35f, LEAN, -.05f, R_ARM, 1.15f, R_OUT, .40f, L_ARM, 1.15f, L_OUT, .45f, R_LEG, .22f, L_LEG, .06f),
            new Key(54.8f, 0, HANG_Y + .05f, HANG_Z + .12f, 0, NOD, -.10f, LOOK, .20f, LEAN, -.28f, TWIST, .25f, R_ARM, .75f, R_OUT, .65f, L_ARM, 1.35f, L_OUT, .30f, R_LEG, .45f, L_LEG, .20f),
            new Key(55.5f, 0, HANG_Y, HANG_Z, 0, NOD, .15f, LOOK, .30f, LEAN, .02f, R_ARM, 1.15f, R_OUT, .45f, L_ARM, 1.15f, L_OUT, .40f, R_LEG, .20f, L_LEG, .05f),
            new Key(SNAPS - .1f, 0, HANG_Y + .10f, HANG_Z + .20f, 0, NOD, -.30f, LOOK, .10f, LEAN, -.42f, TWIST, .40f, R_ARM, .45f, R_OUT, .85f, L_ARM, 1.45f, L_OUT, .25f, R_LEG, .60f, L_LEG, .35f),
            new Key(SNAPS + .25f, 0, HANG_Y + .10f, HANG_Z + .10f, 0, NOD, -.20f, LOOK, .35f, LEAN, -.25f, TWIST, .55f, R_ARM, 2.55f, R_OUT, .55f, L_ARM, 1.30f, L_OUT, .35f, R_LEG, .35f, L_LEG, .15f),
            new Key(58.7f, 0, HANG_Y, HANG_Z, 0, NOD, .05f, LOOK, .15f, LEAN, .05f, TWIST, .15f, R_ARM, 1.75f, R_OUT, .25f, L_ARM, 1.20f, L_OUT, .40f, R_LEG, .25f, L_LEG, .08f),
            // Two for one
            new Key(CHAINS[5] + REACH + .2f, 0, HANG_Y, HANG_Z - .15f, 0, NOD, .25f, LOOK, .20f, LEAN, .25f, TWIST, -.15f, R_ARM, 1.25f, R_OUT, .12f, L_ARM, 1.10f, L_OUT, .40f, R_LEG, .10f, L_LEG, -.05f),
            new Key(CHAINS[6] + REACH + .2f, 0, HANG_Y, HANG_Z - .10f, 0, NOD, -.15f, LEAN, .18f, R_ARM, 1.10f, R_OUT, .30f, L_ARM, 1.10f, L_OUT, .40f, R_LEG, .12f, L_LEG, .02f),
            // What is it, on their feet
            new Key(INK + .3f, 0, HANG_Y, HANG_Z, 0, NOD, .10f, LEAN, -.05f, R_ARM, 1.05f, R_OUT, .45f, L_ARM, 1.10f, L_OUT, .45f, R_LEG, .22f, L_LEG, .06f),
            new Key(62.6f, 0, HANG_Y, HANG_Z, 0, NOD, .62f, LEAN, .02f, R_ARM, 1.05f, R_OUT, .45f, L_ARM, 1.10f, L_OUT, .45f, R_LEG, .30f, L_LEG, .16f),
            new Key(65.4f, 0, HANG_Y, HANG_Z, 0, NOD, .15f, LEAN, -.12f, R_ARM, 1.00f, R_OUT, .55f, L_ARM, 1.05f, L_OUT, .55f, R_LEG, .20f, L_LEG, .02f),
            new Key(REFUSES, 0, HANG_Y + .10f, HANG_Z + .05f, 0, NOD, -.45f, LEAN, -.35f, R_ARM, .70f, R_OUT, .90f, L_ARM, .70f, L_OUT, .90f, R_LEG, -.05f, L_LEG, -.15f),
            new Key(67.6f, 0, HANG_Y + .10f, HANG_Z + .05f, 0, NOD, -.40f, LEAN, -.35f, R_ARM, .70f, R_OUT, .95f, L_ARM, .70f, L_OUT, .95f, R_LEG, -.05f, L_LEG, -.15f),
            // Out of breath
            new Key(69.2f, 0, HANG_Y, HANG_Z, 0, NOD, .38f, LEAN, .10f, R_ARM, 1.05f, R_OUT, .42f, L_ARM, 1.05f, L_OUT, .42f, R_LEG, .22f, L_LEG, .08f),
            new Key(70.6f, 0, HANG_Y, HANG_Z, 0, NOD, .05f, LOOK, .45f, R_ARM, 1.05f, R_OUT, .42f, L_ARM, 1.05f, L_OUT, .42f, R_LEG, .22f, L_LEG, .06f),
            new Key(72.4f, 0, HANG_Y, HANG_Z, 0, NOD, .05f, LOOK, -.85f, R_ARM, 1.05f, R_OUT, .42f, L_ARM, 1.05f, L_OUT, .42f, R_LEG, .20f, L_LEG, .06f),
            new Key(74.0f, 0, HANG_Y, HANG_Z, 0, NOD, .02f, LOOK, .60f, R_ARM, 1.05f, R_OUT, .42f, L_ARM, 1.05f, L_OUT, .42f, R_LEG, .20f, L_LEG, .06f),
            new Key(76.4f, 0, HANG_Y, HANG_Z, 0, NOD, .30f, LEAN, -.05f, R_ARM, 1.00f, R_OUT, .55f, L_ARM, 1.00f, L_OUT, .55f, R_LEG, .16f, L_LEG, .02f),
            new Key(79.4f, 0, HANG_Y, HANG_Z, 0, NOD, -.50f, LEAN, -.16f, R_ARM, .95f, R_OUT, .60f, L_ARM, .95f, L_OUT, .60f, R_LEG, .10f, L_LEG, -.05f),
            // Someone beside them
            new Key(80.7f, 0, HANG_Y, HANG_Z, 0, NOD, .06f, LOOK, -.95f, LEAN, -.05f, TWIST, -.10f, R_ARM, 1.05f, R_OUT, .55f, L_ARM, .95f, L_OUT, .55f, R_LEG, .14f, L_LEG, 0),
            new Key(81.9f, 0, HANG_Y, HANG_Z, 0, NOD, .02f, LOOK, -.90f, LEAN, -.05f, TWIST, -.10f, R_ARM, 1.05f, R_OUT, .55f, L_ARM, .95f, L_OUT, .55f, R_LEG, .14f, L_LEG, 0),
            new Key(82.6f, 0, HANG_Y, HANG_Z, 0, NOD, -.55f, LOOK, -.35f, LEAN, -.12f, R_ARM, 1.15f, R_OUT, .80f, L_ARM, .95f, L_OUT, .55f, R_LEG, .10f, L_LEG, -.02f),
            new Key(84.6f, 0, HANG_Y, HANG_Z, 0, NOD, -.55f, LEAN, -.12f, R_ARM, .95f, R_OUT, .55f, L_ARM, .95f, L_OUT, .55f, R_LEG, .10f, L_LEG, -.02f),
            new Key(86.2f, 0, HANG_Y, HANG_Z, 0, NOD, 0, R_ARM, .95f, R_OUT, .50f, L_ARM, .95f, L_OUT, .50f, R_LEG, .14f, L_LEG, .02f),
            new Key(ENTERS, 0, HANG_Y, HANG_Z, 0, NOD, .02f, R_ARM, .95f, R_OUT, .50f, L_ARM, .95f, L_OUT, .50f, R_LEG, .14f, L_LEG, .02f),
            new Key(89.8f, 0, HANG_Y + .05f, HANG_Z + .10f, 0, NOD, -.55f, LEAN, -.42f, R_ARM, .55f, R_OUT, .95f, L_ARM, .55f, L_OUT, .95f, R_LEG, -.05f, L_LEG, -.18f),
            new Key(91.3f, 0, HANG_Y, HANG_Z, 0, NOD, .45f, LEAN, .05f, R_ARM, .40f, R_OUT, .40f, L_ARM, .40f, L_OUT, .40f, R_LEG, .08f, L_LEG, 0),
            // They lift their head
            new Key(92.8f, 0, HANG_Y, HANG_Z, 0, NOD, -.02f, R_ARM, .30f, R_OUT, .30f, L_ARM, .30f, L_OUT, .30f, R_LEG, .06f, L_LEG, 0),
            new Key(FALLS_IN, 0, HANG_Y, HANG_Z, 0, NOD, -.45f, LEAN, -.08f, R_ARM, 2.75f, R_OUT, .06f, L_ARM, .15f, L_OUT, .30f, R_LEG, .06f, L_LEG, -.04f),
            new Key(DROP - .15f, 0, HANG_Y, HANG_Z, 0, NOD, .28f, LEAN, .06f, R_ARM, .85f, R_OUT, -.22f, L_ARM, .10f, L_OUT, .30f, R_LEG, .06f, L_LEG, 0),
            new Key(DROP + .25f, 0, HANG_Y, HANG_Z, 0, NOD, -.10f, LEAN, -.08f, R_ARM, .15f, R_OUT, .75f, L_ARM, .15f, L_OUT, .75f, R_LEG, .04f, L_LEG, -.04f),
            new Key(97.4f, 0, HANG_Y, HANG_Z, 0, NOD, .10f, R_OUT, .14f, L_OUT, .14f, R_LEG, .04f, L_LEG, -.03f),
            new Key(FALLS, 0, HANG_Y, HANG_Z, 0, NOD, .06f, R_OUT, .12f, L_OUT, .12f, R_LEG, .04f, L_LEG, -.03f),
            // Down, one foot before the other
            new Key(LANDS, 0, 0, HANG_Z, AWAY, NOD, .15f, LEAN, .55f, R_ARM, .15f, R_OUT, .55f, L_ARM, -.35f, L_OUT, .55f, R_LEG, .72f, L_LEG, -.66f, DROP_HIP, .17f),
            new Key(102.5f, 0, 0, HANG_Z, AWAY, NOD, .20f, LEAN, .42f, R_ARM, .30f, R_OUT, .22f, L_ARM, -.10f, L_OUT, .22f, R_LEG, .55f, L_LEG, -.50f, DROP_HIP, .10f),
            new Key(103.5f, 0, 0, HANG_Z, AWAY, NOD, .10f, LEAN, .04f, R_ARM, .10f, R_OUT, .06f, L_OUT, .06f),
            // A hand that is still theirs
            new Key(104.4f, 0, 0, HANG_Z, AWAY, NOD, .42f, LOOK, -.10f, R_ARM, 1.12f, R_OUT, -.20f, L_OUT, .05f),
            new Key(106.8f, 0, 0, HANG_Z, AWAY, NOD, .42f, LOOK, -.10f, R_ARM, 1.15f, R_OUT, -.20f, L_OUT, .05f),
            new Key(107.7f, 0, 0, HANG_Z, AWAY, NOD, -.05f, R_ARM, .08f, R_OUT, .05f, L_OUT, .05f),
            new Key(109.0f, 0, 0, HANG_Z, AWAY, NOD, -.04f, CANT, .10f, R_ARM, .10f, R_OUT, .06f, L_OUT, .05f),
            new Key(111.4f, 0, 0, HANG_Z, AWAY, NOD, .02f, CANT, .03f, R_OUT, .06f, L_OUT, .06f),
            // They take their bow
            new Key(112.6f, 0, 0, HANG_Z, AWAY, NOD, .04f, R_ARM, .15f, R_OUT, .95f, L_ARM, .15f, L_OUT, .95f),
            new Key(113.7f, 0, 0, HANG_Z, AWAY, NOD, .32f, LEAN, .42f, R_ARM, .85f, R_OUT, -.30f, L_ARM, -.30f, L_OUT, .45f, R_LEG, .08f, L_LEG, -.10f),
            new Key(LONG, 0, 0, HANG_Z, AWAY, NOD, .32f, LEAN, .42f, R_ARM, .85f, R_OUT, -.30f, L_ARM, -.30f, L_OUT, .45f, R_LEG, .08f, L_LEG, -.10f),
    };

    /** What the body does at {@code t}, if it stood at {@code start} at first. */
    static float[] body(float t, float start) {
        int i = 0;
        while (i + 2 < KEYS.length && t >= KEYS[i + 1].at) {
            i++;
        }
        Key a = KEYS[i], b = KEYS[i + 1];
        float u = Mth.clamp((t - a.at) / (b.at - a.at), 0, 1), w = u * u * (3 - 2 * u);
        float[] p = new float[PARTS];
        for (int k = 0; k < PARTS; k++) {
            p[k] = Mth.lerp(w, a.p[k], b.p[k]);
        }
        if (t < 8.2f) {
            // At one pace, from wherever they stood
            float far = Mth.clamp((t - WALKS) / 5.2f, 0, 1);
            p[Z] = Mth.lerp(far < .9f ? far * 1.05f : 1 - (1 - far) * .55f, start, 4.6f);
        } else if (t > THROWN && t < 34.5f) {
            p[Z] = Mth.lerp(u, a.p[Z], b.p[Z]);
        } else if (b.at == LANDS) {
            p[Y] = Mth.lerp(u * u, a.p[Y], b.p[Y]);
        }
        // Steps, as the game's own
        float walks = Math.max(on(t, WALKS, WALKS + .4f) * (1 - on(t, 7.7f, 8.3f)), on(t, COMES, COMES + .4f) * (1 - on(t, MEETS - .6f, MEETS))), step = p[Z] * 2.35f;
        if (walks > 0) {
            p[R_LEG] += .55f * Mth.sin(step) * walks;
            p[L_LEG] -= .55f * Mth.sin(step) * walks;
            p[R_ARM] -= .45f * Mth.sin(step) * walks;
            p[Y] += .03f * Math.abs(Mth.sin(step + .7f)) * walks;
        }
        // Between two walls that close there is less and less room for them
        p[WIDE] = Mth.clamp((walls(t) - WALL) / .60f, .02f, 1);
        // Breath; in the chains, a slow swing; a hand not quite sure
        float hangs = on(t, 48.5f, 51) * (1 - on(t, FALLS - .1f, FALLS)), still = on(t, HUSH - .4f, HUSH + .4f);
        p[LEAN] += .010f * Mth.sin(t * 2.0f) * (1 - still);
        p[Y] += .06f * Mth.sin(t * 1.3f) * hangs * (1 - .85f * still);
        p[TILT] += .03f * Mth.sin(t * .9f) * hangs * (1 - .85f * still);
        float strains = Math.max(Math.max(on(t, 54.2f, 54.7f) * (1 - on(t, 55, 55.4f)), on(t, 55.7f, 56.6f) * (1 - on(t, SNAPS, SNAPS + .2f))),
                Math.max(on(t, REFUSES - .1f, REFUSES + .1f) * (1 - on(t, 67.8f, 68.8f)), .5f * on(t, 77, 79) * (1 - on(t, 86, 86.4f))));
        strains = Math.max(strains, on(t, ENTERS + .2f, ENTERS + .5f) * (1 - on(t, 90.8f, 91.3f)));
        for (int k : new int[]{NOD, R_ARM, L_ARM, R_OUT, L_OUT, LEAN}) {
            p[k] += .045f * strains * drift(t * 19, k);
        }
        // Each memory is a blow
        float starts = Visions.starts(t);
        p[NOD] -= .34f * starts;
        p[CANT] += .16f * starts * (Mth.floor(t * 1.35f) % 2 == 0 ? 1 : -1);
        p[LEAN] -= .10f * starts;
        float unsure = .6f * on(t, HOVERS, HOVERS + .4f) * (1 - on(t, 29.5f, 29.8f)) + 1.3f * on(t, BREATH, BREATH + .6f) * (1 - on(t, 106.6f, 107.3f));
        p[R_ARM] += .022f * unsure * Mth.sin(t * 31) * (.6f + .4f * Mth.sin(t * 3.3f));
        p[R_OUT] += .016f * unsure * Mth.sin(t * 27 + 1);
        return p;
    }

    /** Their reflection in the crystal's front (which is {@code face} from its middle): it does as they do, but sooner; its feet at {@code foot}. Later it stands there and does as it likes. */
    static float[] reflection(float t, float start, float face, float foot) {
        float[] p = body(Math.min(t, CRACK), start), q = p.clone();
        q[Z] = 2 * face - p[Z];
        q[YAW] = AWAY;
        q[R_ARM] = p[L_ARM];
        q[L_ARM] = p[R_ARM];
        q[R_OUT] = p[L_OUT];
        q[L_OUT] = p[R_OUT];
        q[R_LEG] = p[L_LEG];
        q[L_LEG] = p[R_LEG];
        q[LOOK] = -p[LOOK];
        // It tilts its head when they do not, and holds out its hand a little before they do
        q[CANT] = -p[CANT] + .20f * on(t, STIRS, STIRS + .7f) * (1 - on(t, 24.8f, 25.6f));
        q[L_ARM] = Math.max(p[R_ARM], body(Math.min(t + .5f, TOUCH), start)[R_ARM]);
        if (t > THROWN) {
            q = new Key(t, 0, foot, face - .42f, AWAY, NOD, -.06f, CANT, .10f * on(t, USELESS + 1.2f, USELESS + 2.2f), R_OUT, .05f, L_OUT, .05f).p;
        }
        return q;
    }

    /**
     * One of the five others ({@code i}, 0 to 4) at {@code t}: they only stand there, on nothing, and look. The sphere takes them, one by one; the last it took comes back out of it, head down, as
     * one is in still water, until their foreheads meet; then in. {@code ball}: where the sphere is.
     */
    static float[] other(int i, float t, Vector3f ball) {
        float a = (i + .5f) * Mth.TWO_PI / 5 + Mth.PI, r = 3.3f;
        float[] p = new Key(t, Mth.sin(a) * r, HANG_Y + .08f * Mth.sin(t * 1.1f + i * 1.7f), HANG_Z + Mth.cos(a) * r, -a, R_OUT, .06f, L_OUT, .06f, NOD, .03f, CANT, .06f * Mth.sin(i * 2.3f)).p;
        // One tilts its head as it says it; then all do, as one
        p[CANT] += (i == 0 ? .16f : .22f) * on(t, i == 0 ? LOST + .3f : 74.9f, i == 0 ? LOST + 1.1f : 75.3f) * (1 - on(t, 78, 79));
        if (i == FLAWED) {
            // This one goes to them, and pulls at what holds them
            float u = helps(t), pulls = on(t, 80.5f, 80.9f);
            p[X] = Mth.lerp(u, p[X], .98f);
            p[Z] = Mth.lerp(u, p[Z], 6.45f);
            p[Y] = Mth.lerp(u, p[Y], HANG_Y);
            p[YAW] = Mth.lerp(u, p[YAW], -1.75f);
            p[R_ARM] = p[L_ARM] = 1.35f * on(t, 79.9f, 80.6f) + .10f * pulls * Mth.sin(t * 21);
            p[LEAN] = -.18f * pulls;
            p[CANT] *= 1 - u;
        }
        if (i == 0 && t > NEARS - .1f) {
            // (it hangs from its feet: they are up there)
            float down = on(t, NEARS, 86.2f), in = on(t, ENTERS, ENTERS + .9f);
            p = new Key(t, 0, Mth.lerp(down, ball.y + 1.0f, HANG_Y + 58 * .9375f / 16 + .06f * Mth.sin(t * 1.3f)), Mth.lerp(in, HANG_Z - .74f + .25f * on(t, 87.6f, 89), HANG_Z), AWAY, TILT, Mth.PI, R_OUT, .10f, L_OUT, .10f, NOD, .02f).p;
            return p;
        }
        float u = taken(i, t);
        if (u > 0) {
            p[X] = Mth.lerp(u, p[X], ball.x);
            p[Y] = Mth.lerp(u * u, p[Y], ball.y - .1f);
            p[Z] = Mth.lerp(u, p[Z], ball.z);
            p[TILT] = 2.6f * u * (i % 2 == 0 ? 1 : -1);
            p[R_OUT] = p[L_OUT] = .06f + 1.4f * u;
            p[SIZE] = 1 - .93f * u;
        }
        return p;
    }

    /** When the sphere takes each of them: first the one who should not have moved. */
    private static final float[] TAKES_AT = {83.55f, 82.6f, 82.92f, 81.9f, 83.24f};

    private static float taken(int i, float t) {
        return on(t, TAKES_AT[i], TAKES_AT[i] + .8f);
    }

    /** How near the one who is not like the others has come, to help. */
    static float helps(float t) {
        return on(t, 79.3f, 80.8f);
    }

    /** Which of the five is not quite right. */
    static final int FLAWED = 3;

    /** How far up one of the five there is any of it, in pixels of a body, 0 to 33: they come from the feet up. */
    static float there(int i, float t) {
        return i == 0 && t > NEARS - .1f ? 33 : taken(i, t) >= 1 ? 0 : 33 * on(t, DOUBLES + .45f * i, DOUBLES + .45f * i + .8f);
    }

    /** How far up themselves they are black, in pixels of a body (32 is the top of the head). */
    static float ink(float t) {
        float k = 22.5f * on(t, INK, 66.1f) + .8f * Mth.sin(t * 2.3f) * on(t, INK + 1, INK + 2);
        k -= 15.5f * on(t, REFUSES + .1f, 68.7f);
        k += 17.5f * on(t, INK_AGAIN, 80) + 10 * on(t, 90.1f, 91.4f);
        return t < INK ? -3 : k;
    }

    /** The two walls: half as thick as; how far from the middle each is. */
    static final float WALL = .065f;

    static float walls(float t) {
        float shut = Mth.clamp((t - WALLS - 1.4f) / (SHUT - WALLS - 1.4f), 0, 1);
        return Mth.lerp(shut * shut, 1.75f, WALL);
    }

    /** How far the Nexus is emptied, 0 to 1: what is in it goes down its chains, into them, by beats; then its heart itself leaves it. */
    static float emptied(float t) {
        return .30f * on(t, INK, 66.1f) + .30f * on(t, INK_AGAIN, 78) + .40f * on(t, SPHERE, 81);
    }

    /** How strongly it goes down the chains. */
    static float flows(float t) {
        return on(t, INK - .4f, INK + .3f) * (1 - on(t, REFUSES - .1f, REFUSES + .2f)) + on(t, INK_AGAIN - .4f, INK_AGAIN + .3f) * (1 - on(t, HUSH - .5f, HUSH));
    }

    /** How far down the one they pretended to be is still there: 35 all of it, below 0 none. */
    static float mask(float t) {
        return 35 - 38 * on(t, UNMASKS, UNMASKS + 2.3f);
    }

    // ---------------------------------------------------------------- the Nexus

    /** How high its middle is: it comes down to whoever comes to it; once broken it goes up again. */
    static float high(float t) {
        float calm = 1 - on(t, 18, 21) * (1 - on(t, THROWN, THROWN + 2.5f));
        return 4 - 1.6f * on(t, 15.6f, 21) + 1.0f * on(t, THROWN, THROWN + 2.2f) + .09f * Mth.sin(t * .9f) * calm * (1 - on(t, DROP, DROP + .8f));
    }

    /** Which way it is turned: it slows, and stops with one of its six sides to whoever comes. */
    static float turn(float t) {
        float d = Math.max(0, MEETS - .3f - t);
        return Mth.PI / 6 + (d < 6 ? d * d * .16f / 12 : .16f * (d - 3));
    }

    /** A coin: three times in the air on the way, once more as they touch it, and there it stays; when they are gone it falls. */
    static final float[] TOSSES = {1.3f, 4.9f, 6.5f, 29.45f};
    static final float FLIGHT = .85f;

    // ---------------------------------------------------------------- the light

    /** How much of the place's own light is left: none from the instant it is touched; it comes back on an empty place. */
    static float day(float t) {
        return t < TOUCH ? 1 : .85f * on(t, SMOKE + .4f, COIN + .8f);
    }

    /** How bright the Nexus is: calm; out; beating; broken; empty. */
    static float nexus(float t) {
        if (t < TOUCH) {
            return .50f + .85f * beat(t) * Mth.clamp((t - 11) / 8, .35f, 1);
        }
        if (t < CRACK) {
            return .02f + .9f * (hit(t, 30.9f, .22f) + hit(t, 31.55f, .22f) + hit(t, 32.1f, .22f));
        }
        if (t < DROP) {
            float k = .72f + .06f * drift(t * 2, 1) + 1.6f * hit(t, CRACK, .3f) + 1.3f * hit(t, THROWN, .4f) + .5f * hit(t, LOOSE, .6f);
            for (float c : CHAINS) {
                k += .35f * hit(t, c, .35f);
            }
            return k * (1 - .45f * emptied(t)) * (1 - .6f * on(t, FALLS_IN, DROP));
        }
        return .04f;
    }

    /** A flash that whitens all: how much. */
    static float flash(float t) {
        return .5f * hit(t, CRACK, .1f) + 1.4f * hit(t, THROWN, .14f) + 2.4f * hit(t, DROP, .22f);
    }
}
