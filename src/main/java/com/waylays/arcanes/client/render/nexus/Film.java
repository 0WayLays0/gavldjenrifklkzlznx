package com.waylays.arcanes.client.render.nexus;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The script of the Appropriation of the Nexus, sixty seconds of it: when each thing happens, where the eye is, what whoever plays it does with their body. Only numbers: seconds, blocks (the Nexus
 * stands on the origin, one comes to it from +Z), radians. The soundtrack (tools/nexus_assets.py) is cut on the same instants.
 */
final class Film {
    static final float LONG = 60;
    static final float LIGHTS_OUT = 3.6f, CRACK = 5, CHAINS = 11, LIFT = 12, BOLTS = 14, GLYPHS = 14.7f, DOUBLES = 17, TURNS = 21.6f, SPHERE = 24, HUSH = 27, SURGE = 28.3f, CLOSES = 30.2f, RETURN = 31.4f,
            LIT = 33.2f, BREAKS = 34.4f, BLACK = 35.1f, DROP = 35.8f, STILL = 37, FACES = 38.2f, TILTS = 40.9f, GONE = 42.8f, FALLS = 44, LANDS = 44.7f, WISP = 46.9f, SPEAKS = 49.5f, RUMBLE = 52, RINGS = 52.7f,
            FISSURE = 54.3f, TUMBLE = 54.9f, NIGHT = 59.1f;
    /** Where they hang in their chains. */
    static final float HANG_Y = 2.5f, HANG_Z = 6.2f;

    private Film() {}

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

    /** One take: from when, the eye's way, what it looks at on the way, how wide it sees (degrees), how it leans, whether it gathers way and slows. */
    private record Take(float from, Vector3f eye0, Vector3f eye1, Vector3f at0, Vector3f at1, float fov0, float fov1, float roll0, float roll1, boolean eased) {}

    private static Vector3f v(float x, float y, float z) {
        return new Vector3f(x, y, z);
    }

    private static final Take[] TAKES = {
            // The hall, and someone who comes
            new Take(0, v(2.4f, .7f, 14.6f), v(1.5f, 1.1f, 11.2f), v(0, 4.4f, 0), v(0, 3.4f, 0), 66, 60, 0, 0, true),
            // A hand held out
            new Take(2.5f, v(3.4f, 1.55f, 6.6f), v(2.9f, 1.75f, 5.2f), v(.1f, 1.7f, 4.4f), v(.1f, 2.5f, 2.6f), 58, 58, 0, 0, true),
            // It breaks
            new Take(5, v(.7f, 2.6f, 5.0f), v(1.5f, 2.2f, 6.3f), v(0, 4.1f, 0), v(0, 4.0f, 0), 46, 60, 0, 4, false),
            // The wave through the hall
            new Take(6.0f, v(8.6f, 4.6f, 9.4f), v(7.0f, 3.5f, 10.6f), v(-.6f, 2.4f, 2.6f), v(-.2f, 1.9f, 4.6f), 66, 58, -3, 2, true),
            new Take(9.1f, v(-1.7f, 1.0f, 3.5f), v(-1.2f, 1.25f, 4.3f), v(.2f, 1.45f, 7.2f), v(.1f, 1.5f, 7.2f), 50, 46, 2, 0, true),
            // Out of the ground
            new Take(11, v(-2.6f, .45f, 11.5f), v(2.6f, .7f, 11.9f), v(0, 1.3f, 7.2f), v(0, 2.9f, 6.4f), 50, 56, -4, 3, true),
            // To the walls, to the vault
            new Take(13.9f, v(1.2f, .7f, 13.6f), v(-.8f, 1.3f, 12.2f), v(0, 6.6f, 5), v(0, 5.2f, 5.6f), 82, 74, 5, -2, true),
            new Take(15.7f, v(2.6f, 3.5f, 8.2f), v(3.9f, 3.9f, 7.7f), v(4.2f, 4.3f, 5.8f), v(5.6f, 4.6f, 5.5f), 46, 42, 6, 3, true),
            // Five more of them (see orbit)
            new Take(17, null, null, null, null, 62, 56, 0, 0, true),
            // One looks round
            new Take(21.1f, v(-.95f, 3.9f, 7.5f), v(-.6f, 4.05f, 7.15f), v(2.9f, 3.8f, 5.4f), v(3.1f, 3.95f, 5.2f), 44, 30, 0, -2, true),
            // Above them, a sun of nothing
            new Take(24, v(-1.4f, .5f, 13.6f), v(.6f, .4f, 12.6f), v(0, 5.0f, 6), v(0, 6.4f, 6), 74, 80, 3, -5, true),
            // They have stopped smiling
            new Take(27, v(.28f, 4.13f, 4.75f), v(.22f, 4.12f, 4.95f), v(0, 4.12f, 6.2f), v(0, 4.12f, 6.2f), 34, 30, 0, 0, false),
            new Take(28.3f, v(7.2f, 4.2f, 8.6f), v(4.0f, 1.6f, 9.9f), v(0, 4.3f, 6), v(0, 5.2f, 6), 78, 70, 8, -7, false),
            // The hand closes
            new Take(30, v(1.35f, 4.45f, 4.75f), v(1.05f, 4.30f, 4.65f), v(.38f, 3.95f, 5.55f), v(.40f, 3.98f, 5.50f), 38, 33, 0, 0, true),
            new Take(32.3f, v(3.1f, 2.6f, 2.6f), v(1.1f, 3.7f, 3.5f), v(0, 4.8f, 6.2f), v(0, 3.95f, 6.2f), 70, 50, -4, 0, true),
            new Take(34.2f, v(-.5f, 4.1f, 4.4f), v(-.15f, 4.05f, 4.75f), v(0, 3.95f, 6.2f), v(0, 3.98f, 6.2f), 40, 36, -2, 0, true),
            new Take(35.8f, v(7.6f, 4.2f, 12.6f), v(8.6f, 4.8f, 13.6f), v(0, 3.2f, 4.8f), v(0, 3.2f, 4.8f), 68, 74, 0, 0, false),
            // Nothing moves
            new Take(37.2f, v(-5.6f, 3.0f, 11.8f), v(-4.6f, 3.2f, 10.8f), v(0, 3.6f, 4.8f), v(0, 3.6f, 4.8f), 54, 50, 0, 0, true),
            new Take(39.9f, v(2.7f, 4.0f, 7.4f), v(2.35f, 4.02f, 7.0f), v(-.2f, 3.9f, 4.1f), v(-.1f, 3.95f, 3.9f), 46, 38, 0, 0, true),
            new Take(42.6f, v(-2.6f, 4.5f, 8.8f), v(-2.3f, 4.4f, 8.5f), v(0, 3.7f, 2.4f), v(0, 3.7f, 1.8f), 50, 48, 0, 0, true),
            // Back on the ground
            new Take(44, v(2.4f, .34f, 9.4f), v(2.2f, .42f, 9.1f), v(0, 1.5f, 6.2f), v(0, .8f, 6.2f), 54, 48, -3, 0, false),
            new Take(46.3f, v(.75f, 1.80f, 7.35f), v(.62f, 1.76f, 7.18f), v(-.12f, 1.42f, 6.62f), v(-.12f, 1.45f, 6.64f), 46, 40, 0, 0, true),
            new Take(49, v(-.5f, 1.55f, 8.35f), v(-.35f, 1.58f, 8.05f), v(.05f, 1.55f, 6.2f), v(.05f, 1.6f, 6.2f), 46, 42, 0, 0, true),
            // What it costs
            new Take(52, v(2.8f, .8f, 5.2f), v(3.2f, .7f, 5.9f), v(0, 3.7f, 0), v(0, 3.2f, 0), 60, 66, -3, 4, true),
            new Take(54.2f, v(.9f, 1.5f, 10.4f), v(.5f, 3.6f, 14.6f), v(0, 5.6f, 3), v(0, 4.4f, 3), 74, 82, 0, 3, true),
    };

    /** The eye at {@code t}: where it is, where it looks, how wide, how it leans. */
    static final class Eye {
        final Vector3f at = new Vector3f(), to = new Vector3f();
        float fov, roll;
    }

    /** (kept in the open by whoever knows the place: see NexusShow) */
    static Eye eye(float t) {
        int i = 0;
        while (i + 1 < TAKES.length && t >= TAKES[i + 1].from) {
            i++;
        }
        Take k = TAKES[i];
        float end = i + 1 < TAKES.length ? TAKES[i + 1].from : LONG, u = Mth.clamp((t - k.from) / (end - k.from), 0, 1), w = k.eased ? u * u * (3 - 2 * u) * .65f + u * .35f : 1 - (1 - u) * (1 - u);
        Eye e = new Eye();
        if (k.eye0 == null) {
            // All round them
            float a = -2.5f + 3.9f * w, r = 8.0f - 1.2f * w;
            e.at.set(Mth.sin(a) * r, 3.7f + 1.3f * Mth.sin(u * Mth.PI), HANG_Z + Mth.cos(a) * r);
            e.to.set(0, 3.5f, HANG_Z);
        } else {
            e.at.set(k.eye0).lerp(k.eye1, w);
            e.to.set(k.at0).lerp(k.at1, w);
        }
        e.fov = Mth.lerp(w, k.fov0, k.fov1);
        e.roll = Mth.lerp(w, k.roll0, k.roll1) * Mth.DEG_TO_RAD;
        float s = shakes(t);
        if (s > .001f) {
            float n = t * 23;
            e.at.add(.10f * s * drift(n, 1), .08f * s * drift(n, 2), .05f * s * drift(n, 3));
            e.to.add(.16f * s * drift(n, 4), .16f * s * drift(n, 5), 0);
            e.roll += .02f * s * drift(n, 6);
        }
        return e;
    }

    /** How hard all shakes. */
    static float shakes(float t) {
        return 2.2f * hit(t, CRACK, .5f) + .5f * on(t, 5.4f, 6) * (1 - on(t, 8.5f, 10.5f)) + .8f * hit(t, CHAINS + .1f, .4f) + .7f * hit(t, BOLTS, .5f) + .5f * on(t, SPHERE, 25.5f) * (1 - on(t, HUSH - .1f, HUSH))
                + 1.4f * on(t, SURGE - .05f, SURGE + .05f) * (1 - on(t, 29.6f, 30.1f)) + .35f * on(t, RETURN, LIT) * (1 - on(t, DROP - .02f, DROP)) + 3.2f * hit(t, DROP, .4f) + 1.1f * hit(t, LANDS, .18f)
                + .9f * on(t, RUMBLE, 53) + 1.0f * on(t, FISSURE, 56);
    }

    // ---------------------------------------------------------------- the body

    static final int X = 0, Y = 1, Z = 2, YAW = 3, LEAN = 4, TWIST = 5, TILT = 6, NOD = 7, LOOK = 8, CANT = 9, R_ARM = 10, R_OUT = 11, R_ELBOW = 12, L_ARM = 13, L_OUT = 14, L_ELBOW = 15, R_LEG = 16, R_WIDE = 17,
            R_KNEE = 18, L_LEG = 19, L_WIDE = 20, L_KNEE = 21, DROP_HIP = 22, R_CURL = 23, L_CURL = 24, R_TURN = 25, PARTS = 26;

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
            p[R_CURL] = p[L_CURL] = .35f;
            for (int i = 0; i + 1 < more.length; i += 2) {
                p[(int) more[i]] = more[i + 1];
            }
        }
    }

    private static final float AWAY = 2.85f;

    private static final Key[] KEYS = {
            new Key(0, 0, 0, 10.6f, 0, NOD, -.10f),
            new Key(2.3f, 0, 0, 5.4f, 0, NOD, -.18f),
            new Key(3.3f, 0, 0, 4.7f, 0, NOD, -.22f, R_ARM, .9f, R_OUT, .06f, R_ELBOW, .55f, R_CURL, .25f),
            new Key(4.4f, 0, 0, 4.6f, 0, NOD, -.25f, LEAN, .08f, R_ARM, 1.62f, R_OUT, .04f, R_ELBOW, .10f, R_CURL, .06f, L_ARM, -.12f),
            new Key(5.0f, 0, 0, 4.6f, 0, NOD, -.25f, LEAN, .09f, R_ARM, 1.66f, R_OUT, .04f, R_ELBOW, .06f, R_CURL, 0, L_ARM, -.12f),
            // Thrown back on their heels
            new Key(5.45f, 0, 0, 4.9f, 0, NOD, .25f, LEAN, -.42f, R_ARM, 2.0f, R_OUT, .30f, R_ELBOW, 1.3f, R_CURL, .1f, L_ARM, 1.9f, L_OUT, .35f, L_ELBOW, 1.5f, L_CURL, .1f, R_LEG, .55f, R_KNEE, .25f, L_LEG, -.25f, L_KNEE,
                    .3f, DROP_HIP, .10f),
            new Key(6.5f, 0, 0, 7.0f, 0, NOD, .20f, LEAN, -.20f, R_ARM, 1.75f, R_OUT, .15f, R_ELBOW, 1.5f, L_ARM, 1.6f, L_OUT, .2f, L_ELBOW, 1.6f, R_LEG, .60f, R_WIDE, .12f, R_KNEE, .75f, L_LEG, -.55f, L_WIDE, .12f, L_KNEE,
                    .35f, DROP_HIP, .20f),
            new Key(8.2f, 0, 0, 7.2f, 0, NOD, .05f, LEAN, .30f, R_ARM, .70f, R_OUT, .35f, R_ELBOW, 1.0f, L_ARM, .5f, L_OUT, .35f, L_ELBOW, .8f, R_LEG, .65f, R_WIDE, .14f, R_KNEE, .85f, L_LEG, -.45f, L_WIDE, .14f, L_KNEE,
                    .30f, DROP_HIP, .18f),
            new Key(10.6f, 0, 0, 7.2f, 0, NOD, -.18f, LEAN, .10f, R_ARM, .25f, R_OUT, .22f, R_ELBOW, .45f, L_ARM, .15f, L_OUT, .22f, L_ELBOW, .4f, R_LEG, .28f, R_WIDE, .10f, R_KNEE, .30f, L_LEG, -.24f, L_WIDE, .10f, L_KNEE,
                    .12f, DROP_HIP, .04f, R_CURL, .7f, L_CURL, .7f),
            // Caught
            new Key(11.5f, 0, 0, 7.2f, 0, NOD, .35f, LEAN, .25f, TILT, .06f, R_ARM, .1f, R_OUT, .75f, R_ELBOW, .7f, L_ARM, .5f, L_OUT, .55f, L_ELBOW, 1.0f, R_LEG, .3f, R_KNEE, .5f, L_LEG, -.2f, L_KNEE, .4f, DROP_HIP, .10f,
                    R_CURL, 1, L_CURL, 1),
            new Key(12.1f, 0, .1f, 7.1f, 0, NOD, -.35f, LEAN, -.15f, R_ARM, -.2f, R_OUT, .9f, R_ELBOW, .3f, L_ARM, -.2f, L_OUT, .9f, L_ELBOW, .3f, R_LEG, .1f, R_KNEE, .4f, L_LEG, .05f, L_KNEE, .5f, R_CURL, .9f, L_CURL, .9f),
            new Key(13.8f, 0, HANG_Y, HANG_Z, 0, NOD, .12f, LEAN, -.06f, R_ARM, -.1f, R_OUT, 1.25f, R_ELBOW, .15f, L_ARM, -.1f, L_OUT, 1.25f, L_ELBOW, .15f, R_LEG, .12f, R_KNEE, .35f, L_LEG, -.05f, L_KNEE, .30f),
            new Key(14.4f, 0, HANG_Y + .1f, HANG_Z, 0, NOD, -.40f, LEAN, -.18f, R_ARM, -.15f, R_OUT, 1.68f, R_ELBOW, 0, L_ARM, -.15f, L_OUT, 1.68f, L_ELBOW, 0, R_LEG, .05f, R_WIDE, .10f, R_KNEE, .2f, L_LEG, -.1f, L_WIDE, .10f,
                    L_KNEE, .25f, R_CURL, .9f, L_CURL, .9f),
            new Key(17, 0, HANG_Y, HANG_Z, 0, NOD, -.05f, LEAN, -.08f, R_ARM, 0, R_OUT, 1.45f, R_ELBOW, .15f, L_ARM, 0, L_OUT, 1.45f, L_ELBOW, .15f, R_LEG, .08f, R_KNEE, .25f, L_LEG, -.06f, L_KNEE, .32f),
            new Key(18.2f, 0, HANG_Y, HANG_Z, 0, NOD, .10f, LOOK, .55f, LEAN, .05f, TWIST, .15f, R_ARM, .3f, R_OUT, 1.15f, R_ELBOW, .75f, L_ARM, 0, L_OUT, 1.5f, L_ELBOW, .1f, R_LEG, .25f, R_KNEE, .45f, L_LEG, -.05f, L_KNEE, .3f),
            new Key(19.4f, 0, HANG_Y, HANG_Z, 0, NOD, .05f, LOOK, -.60f, LEAN, .02f, TWIST, -.18f, R_ARM, 0, R_OUT, 1.55f, R_ELBOW, .1f, L_ARM, .35f, L_OUT, 1.1f, L_ELBOW, .85f, R_LEG, .05f, R_KNEE, .3f, L_LEG, .25f, L_KNEE, .5f),
            new Key(20.6f, 0, HANG_Y, HANG_Z, 0, NOD, -.12f, LOOK, .1f, LEAN, -.10f, R_ARM, .1f, R_OUT, 1.35f, R_ELBOW, .4f, L_ARM, .1f, L_OUT, 1.35f, L_ELBOW, .4f, R_LEG, .1f, R_KNEE, .3f, L_LEG, -.05f, L_KNEE, .35f),
            new Key(21.4f, 0, HANG_Y, HANG_Z, 0, NOD, -.05f, LEAN, -.05f, R_OUT, 1.45f, R_ELBOW, .2f, L_OUT, 1.45f, L_ELBOW, .2f, R_LEG, .08f, R_KNEE, .25f, L_LEG, -.06f, L_KNEE, .32f),
            new Key(23.4f, 0, HANG_Y, HANG_Z, 0, NOD, .02f, LOOK, -.75f, LEAN, -.05f, TWIST, -.12f, R_OUT, 1.45f, R_ELBOW, .2f, L_OUT, 1.45f, L_ELBOW, .2f, R_LEG, .08f, R_KNEE, .25f, L_LEG, -.06f, L_KNEE, .32f),
            // It is too much
            new Key(24.6f, 0, HANG_Y + .1f, HANG_Z, 0, NOD, -.55f, LEAN, -.25f, R_ARM, -.2f, R_OUT, 1.75f, L_ARM, -.2f, L_OUT, 1.75f, R_LEG, -.1f, R_KNEE, .35f, L_LEG, -.2f, L_KNEE, .45f, R_CURL, 1, L_CURL, 1),
            new Key(26.8f, 0, HANG_Y + .15f, HANG_Z, 0, NOD, -.62f, LEAN, -.32f, R_ARM, -.25f, R_OUT, 1.85f, L_ARM, -.25f, L_OUT, 1.85f, R_LEG, -.15f, R_KNEE, .5f, L_LEG, -.25f, L_KNEE, .55f, R_CURL, 1, L_CURL, 1),
            new Key(27.05f, 0, HANG_Y, HANG_Z, 0, NOD, .06f, LEAN, -.02f, R_OUT, 1.5f, L_OUT, 1.5f, R_KNEE, .25f, L_KNEE, .3f, R_CURL, .8f, L_CURL, .8f),
            new Key(28.25f, 0, HANG_Y, HANG_Z, 0, NOD, .02f, LEAN, -.02f, R_OUT, 1.5f, L_OUT, 1.5f, R_KNEE, .25f, L_KNEE, .3f, R_CURL, .8f, L_CURL, .8f),
            new Key(28.6f, 0, HANG_Y + .2f, HANG_Z, 0, NOD, -.6f, LEAN, -.4f, TILT, .1f, R_ARM, -.3f, R_OUT, 1.9f, L_ARM, -.3f, L_OUT, 1.7f, R_LEG, -.2f, R_KNEE, .7f, L_LEG, .2f, L_KNEE, .6f, R_CURL, 0, L_CURL, 1),
            // Then they decide
            new Key(30, 0, HANG_Y, HANG_Z, 0, NOD, .05f, LEAN, 0, R_ARM, 1.15f, R_OUT, .12f, R_ELBOW, .75f, L_ARM, 0, L_OUT, 1.3f, L_ELBOW, .1f, R_KNEE, .25f, L_KNEE, .3f, R_CURL, .05f, L_CURL, .8f),
            new Key(30.5f, 0, HANG_Y, HANG_Z, 0, NOD, .10f, R_ARM, 1.18f, R_OUT, .10f, R_ELBOW, .80f, L_OUT, 1.2f, R_KNEE, .25f, L_KNEE, .3f, R_CURL, .05f, L_CURL, .8f),
            new Key(32.1f, 0, HANG_Y, HANG_Z, 0, NOD, .14f, R_ARM, 1.20f, R_OUT, .08f, R_ELBOW, .95f, L_OUT, .9f, R_KNEE, .25f, L_KNEE, .3f, R_CURL, 1, L_CURL, .9f),
            new Key(33.4f, 0, HANG_Y + .1f, HANG_Z, 0, NOD, -.12f, LEAN, -.16f, R_ARM, .55f, R_OUT, .55f, R_ELBOW, .9f, L_ARM, .1f, L_OUT, .8f, L_ELBOW, .6f, R_KNEE, .35f, L_LEG, -.15f, L_KNEE, .45f, R_CURL, 1, L_CURL, 1),
            new Key(35.2f, 0, HANG_Y + .2f, HANG_Z, 0, NOD, -.16f, LEAN, -.22f, R_ARM, -.1f, R_OUT, .85f, R_ELBOW, .5f, L_ARM, -.1f, L_OUT, .85f, L_ELBOW, .5f, R_LEG, -.1f, R_KNEE, .5f, L_LEG, -.25f, L_KNEE, .6f, R_CURL, 1, L_CURL,
                    1),
            new Key(35.95f, 0, HANG_Y, HANG_Z, 0, NOD, .22f, LEAN, .12f, R_ARM, -.35f, R_OUT, .70f, R_ELBOW, .15f, L_ARM, -.35f, L_OUT, .70f, L_ELBOW, .15f, R_LEG, .1f, R_KNEE, .3f, L_LEG, -.1f, L_KNEE, .35f, R_CURL, .1f, L_CURL,
                    .1f),
            new Key(37.4f, 0, HANG_Y, HANG_Z, 0, NOD, .16f, R_ARM, 0, R_OUT, .30f, R_ELBOW, .15f, L_ARM, 0, L_OUT, .30f, L_ELBOW, .15f, R_LEG, .06f, R_KNEE, .22f, L_LEG, -.05f, L_KNEE, .28f),
            new Key(43.9f, 0, HANG_Y, HANG_Z, 0, NOD, .02f, R_OUT, .26f, R_ELBOW, .15f, L_OUT, .26f, L_ELBOW, .15f, R_LEG, .06f, R_KNEE, .22f, L_LEG, -.05f, L_KNEE, .28f),
            // Down, on one knee
            new Key(44.35f, 0, HANG_Y - .6f, HANG_Z, .9f, NOD, .1f, R_OUT, .8f, R_ELBOW, .4f, L_OUT, .8f, L_ELBOW, .4f, R_LEG, .5f, R_KNEE, .7f, L_LEG, .1f, L_KNEE, .8f),
            new Key(44.72f, 0, 0, HANG_Z, 2.2f, NOD, .5f, LEAN, .55f, R_ARM, .55f, R_OUT, .25f, R_ELBOW, .1f, R_CURL, 0, L_ARM, -.5f, L_OUT, .4f, L_ELBOW, .3f, R_LEG, 1.45f, R_WIDE, .1f, R_KNEE, 1.60f, L_LEG, -.10f, L_KNEE, 1.55f,
                    DROP_HIP, .40f),
            new Key(45.5f, 0, 0, HANG_Z, AWAY, NOD, .35f, LEAN, .42f, R_ARM, .7f, R_OUT, .1f, R_ELBOW, .55f, L_ARM, -.1f, L_OUT, .2f, L_ELBOW, .3f, R_LEG, 1.52f, R_WIDE, .08f, R_KNEE, 1.52f, L_LEG, -.02f, L_KNEE, 1.52f, DROP_HIP,
                    .375f),
            new Key(46.3f, 0, 0, HANG_Z, AWAY, NOD, .20f, LEAN, .10f, R_ARM, .5f, R_OUT, .08f, R_ELBOW, .9f, L_OUT, .08f, L_ELBOW, .1f, R_LEG, .12f, R_KNEE, .12f, L_LEG, -.05f, DROP_HIP, .01f, R_TURN, 1.2f),
            new Key(46.9f, 0, 0, HANG_Z, AWAY, NOD, .42f, LOOK, -.12f, LEAN, .04f, R_ARM, .85f, R_OUT, -.12f, R_ELBOW, 1.10f, R_TURN, 3.0f, R_CURL, .22f, L_OUT, .06f, L_ELBOW, .1f),
            new Key(48.5f, 0, 0, HANG_Z, AWAY, NOD, .44f, LOOK, -.12f, LEAN, .04f, R_ARM, .86f, R_OUT, -.12f, R_ELBOW, 1.12f, R_TURN, 3.0f, R_CURL, .30f, L_OUT, .06f, L_ELBOW, .1f),
            new Key(49.0f, 0, 0, HANG_Z, AWAY, NOD, .25f, R_ARM, .6f, R_ELBOW, 1.0f, R_TURN, 2.6f, R_CURL, .9f, L_OUT, .06f, L_ELBOW, .1f),
            new Key(49.7f, 0, 0, HANG_Z, AWAY, NOD, -.06f, CANT, .08f, R_ARM, .05f, R_OUT, .08f, R_ELBOW, .15f, L_OUT, .06f, L_ELBOW, .1f),
            new Key(52, 0, 0, HANG_Z, AWAY + .08f, NOD, -.04f, CANT, .05f, R_ARM, .02f, R_OUT, .08f, R_ELBOW, .15f, L_OUT, .06f, L_ELBOW, .1f),
            // And leaves
            new Key(54.4f, 0, 0, HANG_Z, Mth.PI, NOD, .02f, R_ELBOW, .15f, L_ELBOW, .15f),
            new Key(60, 0, 0, 12.6f, Mth.PI, NOD, .04f, R_ELBOW, .15f, L_ELBOW, .15f),
    };

    /** What the body does at {@code t}, if it stood at {@code start} at first (and goes back there at the end). */
    static float[] body(float t, float start) {
        int i = 0;
        while (i + 2 < KEYS.length && t >= KEYS[i + 1].at) {
            i++;
        }
        Key a = KEYS[i], b = KEYS[i + 1];
        float u = Mth.clamp((t - a.at) / (b.at - a.at), 0, 1);
        // They walk at one pace: there is nothing to slow for between two steps
        float w = t < 2.3f || t > 54.4f ? u : b.at == 44.72f ? u * u : u * u * (3 - 2 * u);
        float[] p = new float[PARTS];
        for (int k = 0; k < PARTS; k++) {
            p[k] = Mth.lerp(w, a.p[k], b.p[k]);
        }
        if (t < 2.3f) {
            p[Z] = Mth.lerp(w, start, b.p[Z]);
        } else if (t > 54.4f) {
            p[Z] = Mth.lerp(w, a.p[Z], Math.max(start, 9));
        }
        // Steps
        float walks = Math.max(1 - on(t, 2.7f, 3.5f), on(t, 54.4f, 54.9f)), step = p[Z] * 2.35f;
        if (walks > 0) {
            p[R_LEG] += .55f * Mth.sin(step) * walks;
            p[L_LEG] -= .55f * Mth.sin(step) * walks;
            p[R_KNEE] += .55f * Math.max(0, Mth.cos(step)) * walks;
            p[L_KNEE] += .55f * Math.max(0, -Mth.cos(step)) * walks;
            p[R_ARM] -= .38f * Mth.sin(step) * walks * (1 - on(t, 2, 3));
            p[L_ARM] += .38f * Mth.sin(step) * walks;
            p[Y] += .035f * Math.abs(Mth.sin(step + .7f)) * walks;
        }
        // Breath; in the chains, a slow swing; held to breaking, a tremor
        float hangs = on(t, 12.3f, 14) * (1 - on(t, FALLS - .1f, FALLS)), still = on(t, DROP + .8f, STILL + .4f);
        p[LEAN] += .015f * Mth.sin(t * 2.1f);
        p[Y] += .06f * Mth.sin(t * 1.3f) * hangs * (1 - .7f * still);
        p[TILT] += .035f * Mth.sin(t * .9f) * hangs * (1 - .7f * still);
        float strains = Math.max(Math.max(on(t, 24.2f, 25.5f) * (1 - on(t, HUSH - .1f, HUSH)), on(t, SURGE, SURGE + .2f) * (1 - on(t, 29.5f, 30))), on(t, LIT, BREAKS) * (1 - on(t, DROP, DROP + .1f)));
        for (int k : new int[]{NOD, R_ARM, L_ARM, R_OUT, L_OUT, LEAN}) {
            p[k] += .05f * strains * drift(t * 19, k);
        }
        return p;
    }

    /** One of the five others ({@code i}, 0 to 4) at {@code t}: they do as they see done, less and less well. */
    static float[] other(int i, float t, float start) {
        float late = (.05f + .42f * hash(i + 1)) * on(t, DOUBLES + 1, TURNS) * (1 + i * .5f), stop = Math.min(t, TURNS - .3f + .08f * i);
        float[] p = body(t < SPHERE ? stop - late : TURNS, start);
        float loose = on(t, DOUBLES + 1.5f, TURNS);
        for (int k : new int[]{R_ARM, L_ARM, R_OUT, L_OUT, LOOK, TILT, R_LEG, L_LEG}) {
            p[k] += .16f * loose * drift(stop * (1 + .3f * i), i * 7 + k);
        }
        float a = i * Mth.TWO_PI / 5 + Mth.PI, r = i == 0 ? 2.5f : 3.3f;
        p[X] = Mth.sin(a) * r;
        p[Z] = HANG_Z + Mth.cos(a) * r;
        p[Y] = HANG_Y + .10f * Mth.sin(stop * 1.1f + i);
        p[YAW] = 0;
        // Only one of them looks round, at the true one
        if (i == 4) {
            p[LOOK] = Mth.lerp(on(t, TURNS + .3f, TURNS + 1.5f), p[LOOK], 1.5f);
            p[NOD] = Mth.lerp(on(t, TURNS + .3f, TURNS + 1.5f), p[NOD], .05f);
        }
        float wild = on(t, SPHERE + .5f, SURGE + .5f) * (1 - on(t, DROP, DROP + .3f));
        for (int k : new int[]{NOD, LOOK, CANT, TILT, LEAN, R_ARM, L_ARM, R_OUT, L_OUT, R_ELBOW, L_ELBOW}) {
            p[k] += .75f * wild * drift(t * (5 + i), i * 13 + k);
        }
        if (i == 0 && t > STILL) {
            // The last one, face to face
            p = body(STILL + .4f, start);
            p[X] = Mth.sin(a) * r;
            p[Z] = HANG_Z + Mth.cos(a) * r;
            p[Y] = HANG_Y;
            p[YAW] = Mth.PI * on(t, FACES, FACES + 1.4f);
            p[NOD] = .06f;
            p[CANT] = .42f * on(t, TILTS, TILTS + 1.1f);
        }
        return p;
    }

    /** How much of one of the five there is. */
    static float there(int i, float t) {
        float in = on(t, DOUBLES + .25f + i * .55f, DOUBLES + .6f + i * .55f);
        return i == 0 ? in * (1 - on(t, GONE, GONE + .5f)) : t < STILL + .35f + .05f * i ? in : 0;
    }

    // ---------------------------------------------------------------- the light

    /** How much of the place's own light is left: all of it goes at once, after a flicker. It never comes back while the film lasts. */
    static float day(float t) {
        return t < LIGHTS_OUT - .24f ? 1 : t < LIGHTS_OUT - .14f ? .45f : t < LIGHTS_OUT ? .85f : hit(t, LIGHTS_OUT, .05f);
    }

    /** How bright the Nexus is: calm, then beating, then broken; empty after. */
    static float nexus(float t) {
        float calm = .55f + .08f * Mth.sin(t * 2.2f);
        if (t < LIGHTS_OUT) {
            return calm;
        }
        if (t < CRACK) {
            // Its heart: one beat, two
            float b = (t - LIGHTS_OUT) % .72f;
            return .28f + 1.0f * (float) Math.exp(-b * 6);
        }
        if (t < DROP) {
            float raw = .75f + .30f * drift(t * 4, 1) + .5f * Math.max(0, drift(t * 9, 2)) + 2.5f * hit(t, CRACK, .3f) + .8f * hit(t, SPHERE, .8f) + 1.0f * hit(t, SURGE, .7f);
            return t > HUSH && t < SURGE ? .25f : raw * (1 - .75f * on(t, RETURN, BLACK));
        }
        float dies = .06f + .10f * hit(t, STILL + 6.4f, .3f);
        return t < RUMBLE ? dies : dies + .35f * on(t, RUMBLE, RUMBLE + .4f) * Math.max(0, drift(t * 13, 5)) * (1 - on(t, 55, 56));
    }

    /** A flash that whitens all: how much. */
    static float flash(float t) {
        return 1.6f * hit(t, CRACK, .12f) + 3.5f * hit(t, DROP, .22f) + .7f * hit(t, SURGE, .12f);
    }
}
