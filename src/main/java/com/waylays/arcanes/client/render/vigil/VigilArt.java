package com.waylays.arcanes.client.render.vigil;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.Blocky;
import com.waylays.arcanes.client.render.BoneArt;
import com.waylays.arcanes.client.render.Sculpt;
import com.waylays.arcanes.client.render.SpellRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The Order of the Vigil, built as the game builds: veiled figures of cloth one sees through, lanterns, flames of a few cubes, black stone, thin graves, polished bone. Blue
 * for a memory that is read, green for what is spent, violet for a law, white for one who is there. No cries, no blood. Everything is drawn here from plain
 * numbers, into buffers that keep each texture apart (see SceneBuffers).
 */
public final class VigilArt {
    private static final ResourceLocation TOMB = id("tomb"), SHROUD = id("shroud"), PLOT = id("plot"), SEAL = id("seal"), BONE = ArcanesOublies.id("textures/entity/bone/bone.png"),
            WHITE = ArcanesOublies.id("textures/entity/umbra/white.png");
    private static final Vector3f Y = new Vector3f(0, 1, 0), NONE = new Vector3f();
    private static final int FULL = 0xF000F0;
    static final int BLUE = 0xFF78A8FF, PALE = 0xFFE6F0FF, GREEN = 0xFF84E276, VIOLET = 0xFF9A62E8, IRON = 0xFF2A2A34;
    private static final float PX = Blocky.PX;

    private VigilArt() {}

    private static ResourceLocation id(String name) {
        return ArcanesOublies.id("textures/entity/vigil/" + name + ".png");
    }

    private static VertexConsumer solid(MultiBufferSource b, ResourceLocation t) {
        return b.getBuffer(RenderType.entityCutoutNoCull(t));
    }

    private static VertexConsumer veil(MultiBufferSource b, ResourceLocation t) {
        return b.getBuffer(SpellRenderTypes.veilInOrder(t));
    }

    private static float hash(int s) {
        return Blocky.hash(s);
    }

    private static float sin(float a) {
        return Mth.sin(a);
    }

    private static float cos(float a) {
        return Mth.cos(a);
    }

    static int seen(int rgb, float k) {
        return (int) (255 * Mth.clamp(k, 0, 1)) << 24 | rgb & 0xFFFFFF;
    }

    // ---------------------------------------------------------------- small things

    /** A flame of the dead, its foot on the origin, {@code h} high: cubes going up, pale at its heart. */
    static void flame(PoseStack ps, MultiBufferSource b, float h, int color, float k, float age, int seed) {
        VertexConsumer c = solid(b, WHITE);
        float s = h / 9;
        float sway = .6f * sin(age * .17f + seed);
        Blocky.box(c, ps.last(), 0, s * 1.6f, 0, s * 1.7f * k, s * 1.5f * k, s * 1.7f * k, FULL, color, 0);
        Blocky.box(c, ps.last(), sway * s * .5f, s * 3.6f, 0, s * 1.3f * k, s * 1.4f * k, s * 1.3f * k, FULL, color, 0);
        Blocky.box(c, ps.last(), sway * s, s * 5.6f, s * .3f * sin(age * .2f), s * .8f * k, s * 1.2f * k, s * .8f * k, FULL, color, 0);
        Blocky.box(c, ps.last(), sway * s * 1.5f, s * (7.4f + .6f * sin(age * .4f + seed)), 0, s * .4f * k, s * .9f * k, s * .4f * k, FULL, color, 0);
        Blocky.box(c, ps.last(), 0, s * 1.5f, 0, s * .9f * k, s * 1.8f * k, s * 1.75f * k, FULL, PALE, 0);
        Blocky.box(c, ps.last(), 0, s * 1.5f, 0, s * 1.75f * k, s * 1.8f * k, s * .9f * k, FULL, PALE, 0);
        for (int i = 0; i < 3; i++) {
            float t = (age * .03f + i / 3f + hash(seed)) % 1, q = s * .35f * (1 - t) * k;
            Blocky.box(c, ps.last(), s * 2.2f * sin(i * 2.1f + age * .05f), s * (3 + 11 * t), s * 2.2f * cos(i * 2.1f), q, q, q, FULL, color, i);
        }
    }

    /** A lantern hanging from the origin, {@code s} the size of its cage's side. */
    static void lantern(PoseStack ps, MultiBufferSource b, int light, float s, int color, float k) {
        VertexConsumer c = solid(b, WHITE);
        PoseStack.Pose p = ps.last();
        float h = s * .5f;
        Blocky.box(c, p, 0, -h * .5f, 0, h * .18f, h * .5f, h * .18f, light, IRON, 0);
        Blocky.box(c, p, 0, -h * 1.1f, 0, h * .8f, h * .16f, h * .8f, light, IRON, 0);
        Blocky.box(c, p, 0, -h * 3.2f, 0, h, h * .16f, h, light, IRON, 0);
        for (int i = 0; i < 4; i++) {
            Blocky.box(c, p, (i % 2 * 2 - 1) * h * .82f, -h * 2.15f, (i / 2 * 2 - 1) * h * .82f, h * .12f, h * 1.0f, h * .12f, light, IRON, 0);
        }
        Blocky.box(c, p, 0, -h * 2.2f, 0, h * .60f, h * .85f, h * .60f, FULL, color, 0);
        Blocky.box(c, p, 0, -h * 2.2f, 0, h * .32f, h * .60f, h * .64f, FULL, PALE, 0);
        if (k > .02f) {
            Blocky.box(veil(b, WHITE), p, 0, -h * 2.2f, 0, h * 1.7f, h * 1.8f, h * 1.7f, FULL, seen(color, .20f * k), 0);
        }
    }

    /**
     * One of the veiled, their feet on the origin, looking to +Z, {@code h} high: a long shroud in folds, a hood with no face in it, a lantern held out. {@code stride}: where they are in their
     * walk; {@code bow} (0 to 1): how low they bow; {@code k}: how much of them is seen.
     */
    static void veiled(PoseStack ps, MultiBufferSource b, int light, float h, float stride, float bow, int lamp, int cloth, float k, int seed) {
        ps.pushPose();
        float s = h / 1.9f;
        ps.scale(s, s, s);
        ps.translate(0, .03f * Math.abs(sin(stride)), 0);
        VertexConsumer c = veil(b, SHROUD);
        int argb = seen(cloth, .74f * k), dark = seen(0x8E9CC8, .60f * k);
        // The skirts of it in one fall of cloth, wider to the ground, swinging as they walk; mist at its hem
        float[][] fall = {{.02f, .37f, .29f}, {.34f, .32f, .24f}, {.70f, .275f, .20f}, {1.08f, .235f, .16f}};
        for (int i = 0; i < 3; i++) {
            float low = .06f * sin(stride + i * .5f) * (3 - i) / 3, high = .06f * sin(stride + (i + 1) * .5f) * (2 - i) / 3;
            Blocky.taper(c, ps.last(), low * .3f, fall[i][0], low, fall[i][1], fall[i][2], high * .3f, fall[i + 1][0], high, fall[i + 1][1], fall[i + 1][2], light, i == 0 ? seen(cloth, .56f * k) : argb, seed + i);
        }
        ps.translate(0, 1.10f, 0);
        ps.mulPose(Axis.XP.rotation(.06f + 1.0f * bow));
        ps.translate(0, -1.10f, 0);
        PoseStack.Pose p = ps.last();
        Blocky.taper(c, p, 0, 1.06f, 0, .235f, .16f, 0, 1.40f, 0, .285f, .175f, light, argb, seed + 5);
        Blocky.taper(c, p, 0, 1.40f, 0, .285f, .175f, 0, 1.53f, -.01f, .15f, .14f, light, argb, seed + 6);
        // The hood, and nothing in it
        Blocky.taper(c, p, 0, 1.49f, -.02f, .20f, .19f, 0, 1.78f, -.03f, .175f, .175f, light, argb, seed + 7);
        Blocky.taper(c, p, 0, 1.78f, -.03f, .175f, .175f, 0, 1.93f, -.10f, .05f, .06f, light, argb, seed + 8);
        Blocky.box(solid(b, WHITE), p, 0, 1.64f, .125f, .118f, .125f, .035f, light, 0xFF12121E, 0);
        // An arm hangs; the other holds out the light
        Blocky.box(c, p, -.31f, 1.16f, .02f + .06f * sin(stride), .07f, .30f, .085f, light, dark, seed + 9);
        Blocky.box(c, p, .31f, 1.36f, .16f, .075f, .085f, .27f, light, argb, seed + 10);
        ps.translate(.31f, 1.30f, .43f);
        ps.mulPose(Axis.XP.rotation(-.06f - 1.0f * bow + .10f * sin(stride * .9f)));
        lantern(ps, b, light, .22f, lamp, k);
        ps.popPose();
    }

    /** Mist along the ground, violet or white, in a disc {@code r} wide. */
    static void mist(PoseStack ps, MultiBufferSource b, int light, float r, int color, int n, float k, float age, int seed) {
        VertexConsumer c = veil(b, SHROUD);
        for (int i = 0; i < n; i++) {
            float a = hash(seed + i) * Mth.TWO_PI + age * .003f * (hash(seed + i * 3) - .3f), d = Mth.sqrt(hash(seed + i * 5)) * r, w = (.16f + .26f * hash(seed + i * 7)) * Math.min(4, r);
            Blocky.puff(c, ps.last(), cos(a) * d, .10f + .14f * hash(seed + i * 9), sin(a) * d, w, .09f, w * .8f, light, seen(color, .15f * k), i);
        }
    }

    /** The old seal, on the ground, {@code half} from its middle to its edge, turned by {@code turn}. */
    static void seal(PoseStack ps, MultiBufferSource b, float y, float half, float turn, float k) {
        if (k > .02f) {
            ps.pushPose();
            ps.mulPose(Axis.YP.rotation(turn));
            Blocky.ground(b.getBuffer(SpellRenderTypes.veil(SEAL)), ps.last(), 0, y, 0, half, 0, FULL, seen(-1, k));
            ps.popPose();
        }
    }

    private static void ground(PoseStack ps, MultiBufferSource b, float x, float y, float z, float half, int turn, int light) {
        if (half > .05f) {
            Blocky.ground(solid(b, PLOT), ps.last(), x, y + .015f, z, half, turn, light, -1);
        }
    }

    // ---------------------------------------------------------------- Traces

    /** A Trace on the ground: its flame, a breath of light under it; {@code answered}: it has just been read. */
    public static void trace(PoseStack ps, MultiBufferSource b, float h, float k, float read, float age, int seed) {
        ps.pushPose();
        ps.translate(0, .22f + .06f * sin(age * .07f + seed), 0);
        flame(ps, b, h, BLUE, k * (1 + .4f * read), age, seed);
        ps.popPose();
        for (int i = 0; i < 8; i++) {
            float a = i * Mth.TWO_PI / 8 + age * .01f, s = PX * (.5f + .3f * sin(age * .1f + i)) * k;
            Blocky.box(solid(b, WHITE), ps.last(), cos(a) * .34f, .02f, sin(a) * .34f, s, PX * .2f, s, FULL, 0xFF9CBCF4, i);
        }
        if (read > 0) {
            seal(ps, b, .03f, 1.2f + .8f * (1 - read), age * .02f, read);
        }
    }

    // ---------------------------------------------------------------- The Knell

    /** A bell of black bronze, 16 x 17 x 16, cut with names; hollow. */
    private static final Sculpt BELL = Sculpt.of(16, 18, 16, (x, y, z) -> {
        float dx = x - 7.5f, dz = z - 7.5f, d = Mth.sqrt(dx * dx + dz * dz);
        if (y > 15) {
            return d < 2.2f ? 0xFF544A60 : 0;
        }
        float r = y > 13 ? 7.2f - (y - 12) * 1.25f : y > 4 ? 5.1f + (13 - y) * .10f : 6.1f + (4 - y) * .50f;
        if (d > r || y < 13 && d < r - 1.7f) {
            return 0;
        }
        if (y == 1 || y == 12) {
            return 0xFFC09A50;
        }
        float a = (float) Mth.atan2(dz, dx);
        boolean name = y > 4 && y < 11 && y % 2 == 1 && hash((int) (a * 7 + 40) * 31 + y * 7) < .62f && d > r - 1;
        if (name) {
            return 0xFEA06CF0;
        }
        float h = hash(x * 13 + y * 7 + z * 31);
        return h < .3f ? 0xFF443B52 : h < .8f ? 0xFF5B5069 : 0xFF7F738C;
    });

    /** The bell, hung from the origin, swinging by {@code swing} (radians), {@code s} high. */
    public static void bell(PoseStack ps, MultiBufferSource b, int light, float s, float swing, float k) {
        ps.pushPose();
        ps.mulPose(Axis.ZP.rotation(swing));
        float q = s / 18 * k;
        ps.pushPose();
        ps.translate(0, -18 * q, 0);
        BELL.draw(solid(b, WHITE), ps.last(), q, light, -1);
        ps.popPose();
        ps.translate(0, -5 * q, 0);
        ps.mulPose(Axis.ZP.rotation(-swing * 1.7f));
        Blocky.box(solid(b, WHITE), ps.last(), 0, -6 * q, 0, q * .5f, q * 5, q * .5f, light, IRON, 0);
        Blocky.box(solid(b, WHITE), ps.last(), 0, -11.5f * q, 0, q * 1.5f, q * 1.5f, q * 1.5f, FULL, VIOLET, 0);
        ps.popPose();
    }

    /** The wave of a toll over the ground, {@code t} (0 to 1) of its way out to {@code far}. */
    static void toll(PoseStack ps, MultiBufferSource b, float t, float far) {
        VertexConsumer c = solid(b, WHITE);
        for (int k = 0; k < 2; k++) {
            float r = far * (t - .10f * k);
            if (r <= .1f) {
                continue;
            }
            int n = 20 + (int) (r * 8);
            for (int i = 0; i < n; i++) {
                float a = i * Mth.TWO_PI / n, s = PX * (1.5f - .5f * k) * (1 - t);
                Blocky.box(c, ps.last(), cos(a) * r, .04f + .10f * (1 - t) * Math.abs(sin(i * 1.3f)), sin(a) * r, s, s * .7f, s, FULL, i % 3 == 0 ? 0xFFD0B0FF : VIOLET, i);
            }
        }
    }

    // ---------------------------------------------------------------- The Guest

    /** A beast of mist, looking to +Z, {@code h} at the shoulder. */
    static void beast(PoseStack ps, MultiBufferSource b, int light, float h, float stride, float k, int seed) {
        ps.pushPose();
        float s = h / .9f;
        ps.scale(s, s, s);
        VertexConsumer c = veil(b, SHROUD);
        PoseStack.Pose p = ps.last();
        int body = seen(0xDCE8FF, .70f * k), edge = seen(0x86AEFF, .62f * k);
        Blocky.box(c, p, 0, .66f, -.05f, .20f, .19f, .42f, light, body, seed);
        Blocky.box(c, p, 0, .72f, .30f, .23f, .22f, .20f, light, body, seed + 1);
        Blocky.box(c, p, 0, .88f + .02f * sin(stride * .5f), .56f, .15f, .15f, .15f, light, body, seed + 2);
        Blocky.box(c, p, 0, .83f + .02f * sin(stride * .5f), .76f, .08f, .07f, .10f, light, edge, seed + 3);
        for (int side = -1; side <= 1; side += 2) {
            Blocky.box(c, p, side * .10f, 1.07f, .52f, .04f, .07f, .03f, light, edge, seed + 4);
            for (int e = -1; e <= 1; e += 2) {
                float swing = .16f * sin(stride + (side * e > 0 ? 0 : Mth.PI));
                Blocky.box(c, p, side * .13f, .25f, e * .30f + swing, .055f, .25f, .06f, light, edge, seed + 5);
            }
            Blocky.box(solid(b, WHITE), p, side * .075f, .92f, .71f, PX * .35f, PX * .35f, PX * .2f, FULL, BLUE, 0);
        }
        Blocky.box(c, p, .03f * sin(stride), .74f, -.60f, .05f, .05f, .20f, light, edge, seed + 6);
        ps.popPose();
    }

    /** What a guest of each kind does, over and over: 0 leads, 1 guards, 2 mends, 3 wards, 4 threatens. */
    public static void guest(PoseStack ps, MultiBufferSource b, int light, int role, float h, float k, float act, float age, int seed) {
        if (role == 0) {
            beast(ps, b, light, Mth.clamp(h * .75f, .5f, 1.3f), age * .35f, k, seed);
        } else {
            veiled(ps, b, light, Mth.clamp(h, 1.4f, 2.6f), role == 1 ? 0 : age * .06f, role == 2 ? .35f + .12f * sin(age * .3f) : 0, role == 4 ? GREEN : BLUE, role == 4 ? 0xC8E8D0 : 0xEAF2FF, k, seed);
        }
        PoseStack.Pose p = ps.last();
        VertexConsumer c = solid(b, WHITE);
        if (role == 1) {
            // A guard's halberd, planted
            Blocky.beam(solid(b, TOMB), p, new Vector3f(-.40f, 0, .16f), new Vector3f(-.40f, 2.3f, .16f), .07f, light, -1, 0);
            Blocky.box(veil(b, SHROUD), p, -.37f, 1.0f, .11f, .08f, .09f, .12f, light, seen(0xEAF2FF, .9f * k), seed);
            Blocky.box(c, p, -.40f, 2.18f, .28f, .02f, .16f, .11f, light, 0xFFB8C4E0, 0);
            Blocky.spike(c, p, new Vector3f(-.40f, 2.28f, .16f), new Vector3f(-.40f, 2.66f, .16f), .08f, NONE, light, 0xFFD8E2F6, 1);
            if (act < 14) {
                toll(ps, b, act / 14, 3);
            }
        } else if (role == 2) {
            // A hammer, and sparks
            float up = Math.abs(sin(age * .22f));
            Blocky.beam(c, p, new Vector3f(-.30f, 1.0f, .35f), new Vector3f(-.30f, 1.15f + .3f * up, .60f), .05f, light, 0xFF6A5A48, 0);
            Blocky.box(c, p, -.30f, 1.17f + .3f * up, .62f, .06f, .06f, .11f, light, 0xFFB8C4E0, 0);
            for (int i = 0; i < 7 && up < .35f; i++) {
                Blocky.box(c, p, -.30f + .3f * (hash(i + (int) age) - .5f), .95f + .4f * hash(i * 3 + (int) age), .7f + .3f * (hash(i * 5) - .5f), PX * .4f, PX * .4f, PX * .4f, FULL, i % 2 == 0 ? BLUE : PALE, i);
            }
        } else if (role == 3) {
            // Signs turning about it
            for (int i = 0; i < 3; i++) {
                ps.pushPose();
                ps.mulPose(Axis.YP.rotation(age * .04f + i * 2.094f));
                ps.translate(0, 1.1f + .15f * sin(age * .08f + i), .95f);
                Blocky.card(b.getBuffer(SpellRenderTypes.veil(SEAL)), ps.last(), 0, 0, 0, new Vector3f(1, 0, 0), Y, .24f, .24f, FULL, seen(0xBCD0FF, k));
                ps.popPose();
            }
        }
        mist(ps, b, light, .9f, 0xC8D8FF, 7, k, age, seed);
    }

    // ---------------------------------------------------------------- Last Step

    /** The steps of a dead one along {@code way} (points from here), {@code t} (0 to 1) of them walked again. */
    public static void steps(PoseStack ps, MultiBufferSource b, Vector3f[] way, float t, float k) {
        VertexConsumer c = solid(b, WHITE);
        int n = 0;
        float left = 0, whole = 0, gone = 0;
        for (int i = 1; i < way.length; i++) {
            whole += way[i].distance(way[i - 1]);
        }
        for (int i = 1; i < way.length; i++) {
            Vector3f a = way[i - 1], d = new Vector3f(way[i]).sub(a);
            float l = d.length();
            if (l < 1.0E-3f) {
                continue;
            }
            d.div(l);
            for (float at = left; at < l; at += .62f) {
                float u = (gone + at) / whole, side = n++ % 2 == 0 ? 1 : -1, on = Mth.clamp((t - u) * 14 + 1, .16f, 1) * Mth.clamp(1.3f - (t - u) * 2.2f, .3f, 1) * k;
                Vector3f p = new Vector3f(d).mul(at).add(a).add(-d.z * .14f * side, .03f, d.x * .14f * side);
                Vector3f x = new Vector3f(-d.z, 0, d.x).normalize(), z = new Vector3f(x).cross(Y);
                Blocky.box(c, ps.last(), p.x, p.y, p.z, x, Y, z, .055f, PX * .15f, .10f * on + .02f, 0, 0, true, true, FULL, on > .6f ? 0xFFBCD4FF : 0xFF5C80C8);
                Blocky.box(c, ps.last(), p.x - d.x * .17f, p.y, p.z - d.z * .17f, x, Y, z, .045f, PX * .15f, .045f * on + .01f, 0, 0, true, true, FULL, on > .6f ? BLUE : 0xFF44609C);
                left = at + .62f - l;
            }
            if (left < 0) {
                left = 0;
            }
            gone += l;
        }
    }

    // ---------------------------------------------------------------- Perpetual Plot

    /** The hallowed ground, {@code r} wide. */
    public static void plot(PoseStack ps, MultiBufferSource b, int light, float r, float k, float age, int seed) {
        ground(ps, b, 0, 0, 0, r * .52f * k, seed & 3, light);
        for (int i = 0; i < 9; i++) {
            float a = i * Mth.TWO_PI / 9;
            ground(ps, b, cos(a) * r * .66f, .004f * (i % 3 + 1), sin(a) * r * .66f, 2.6f * k, i, light);
        }
        seal(ps, b, .05f, r * k, age * .004f, .55f * k);
        mist(ps, b, light, r, 0xB48CF0, 46, k, age, seed);
        VertexConsumer c = solid(b, TOMB);
        // A low fence of iron at its edge, broken here and there
        for (int i = 0; i < 52; i++) {
            float a = i * Mth.TWO_PI / 52, h = (.34f + .16f * hash(seed + i)) * k;
            if (hash(seed + i * 7) < .22f) {
                continue;
            }
            Blocky.spike(c, ps.last(), new Vector3f(cos(a) * r, -.03f, sin(a) * r), new Vector3f(cos(a) * r, h, sin(a) * r), .08f, NONE, light, 0xFFC8C4DC, i);
        }
        for (int i = 0; i < 5; i++) {
            // Dead trees and candles would be too much: a few flames, low
            ps.pushPose();
            float a = i * Mth.TWO_PI / 5 + .4f;
            ps.translate(cos(a) * r * .9f, .05f, sin(a) * r * .9f);
            flame(ps, b, .42f, VIOLET, k, age, i);
            ps.popPose();
        }
    }

    /** A thin grave, 11 x 17 x 3, its head round, a border cut in it. */
    private static final Sculpt STONE = Sculpt.of(12, 18, 3, (x, y, z) -> {
        float dx = Math.abs(x - 5.5f);
        if (y > 12 && dx * dx + (y - 12) * (y - 12) > 33 || y == 17 && dx > 2) {
            return 0;
        }
        if (y < 2) {
            return hash(x * 3 + y) < .5f ? 0xFF3C3C4A : 0xFF484858;
        }
        boolean edge = dx > 4.4f || y > 12 && dx * dx + (y - 12) * (y - 12) > 21;
        if (z == 2 && !edge) {
            return y == 13 && dx < 1 || y == 14 && dx < 2 || y == 12 && dx < 1 ? 0xFE9A62E8 : 0;
        }
        float h = hash(x * 13 + y * 31 + z * 7);
        return h < .22f ? 0xFF5A5C70 : h < .8f ? 0xFF6C6E84 : 0xFF82849A;
    });

    /** A grave risen by {@code up} (0 to 1), its foot on the origin, its face to +Z. */
    public static void stone(PoseStack ps, MultiBufferSource b, int light, float up) {
        ps.pushPose();
        ps.translate(0, -1.1f * (1 - up), 0);
        STONE.draw(solid(b, WHITE), ps.last(), PX, light, -1);
        ps.popPose();
        for (int i = 0; i < 6; i++) {
            float a = i * 1.05f, s = PX * (1.2f + hash(i)) * Math.min(1, up * 3);
            Blocky.box(solid(b, PLOT), ps.last(), cos(a) * .42f, s * .5f, sin(a) * .16f, s, s * .6f, s, light, 0xFF8A8478, i);
        }
    }

    // ---------------------------------------------------------------- Ivory Graft

    /**
     * Bones lent to a body {@code w} wide and {@code h} tall, its feet on the origin, looking to +Z: 0 a runner's (greaves, a wolf's skull at the shoulder), 1 a bear's (a great breast, claws), 2 a bird's (folded wings),
     * 3 a serpent's (a spine wound round), 4 any other's (ribs). Threads of blue light in them; {@code k} how far they have closed.
     */
    public static void graft(PoseStack ps, MultiBufferSource b, int light, int kind, float w, float h, float k, float hit, float age, int seed) {
        VertexConsumer c = solid(b, BONE), glow = solid(b, WHITE);
        PoseStack.Pose p = ps.last();
        float open = 1 + .7f * (1 - k), x = w * .5f, beat = .7f + .3f * sin(age * .12f);
        int ivory = hit < 6 ? 0xFFBCD4FF : 0xFFFFFAEE, blue = hit < 6 ? PALE : Blocky.shade(BLUE, beat);
        // For all: a spine down the back, a thread of light in it
        for (int i = 0; i < 6; i++) {
            Blocky.vertebra(c, p, new Vector3f(0, h * (.44f + .065f * i), -x * .62f * open), Y, new Vector3f(0, 0, -1), .17f * k, light, ivory, seed + i);
        }
        Blocky.beam(glow, p, new Vector3f(0, h * .42f, -x * .66f * open), new Vector3f(0, h * .80f, -x * .66f * open), PX * .8f, FULL, blue, 0);
        switch (kind) {
            case 0 -> {
                for (int side = -1; side <= 1; side += 2) {
                    for (int i = 0; i < 3; i++) {
                        Blocky.box(c, p, side * x * .42f, h * (.09f + .085f * i), x * .36f * open, x * .34f, h * .036f, PX * .9f, light, ivory, i);
                    }
                    Blocky.beam(glow, p, new Vector3f(side * x * .42f, h * .06f, x * .40f * open), new Vector3f(side * x * .42f, h * .30f, x * .40f * open), PX * .5f, FULL, blue, 0);
                }
                ps.pushPose();
                ps.translate(x * 1.25f * open, h * .76f, 0);
                ps.mulPose(Axis.YP.rotation(.5f));
                BoneArt.skull(ps, b, light, .36f * k, .1f, 0, false, age, seed);
                ps.popPose();
            }
            case 1 -> {
                for (int i = 0; i < 4; i++) {
                    float y = h * (.48f + .075f * i), q = x * (1.04f + .05f * i);
                    for (int side = -1; side <= 1; side += 2) {
                        Blocky.limb(c, p, new Vector3f[]{new Vector3f(side * PX, y, x * .62f * open), new Vector3f(side * q * .8f, y + .02f, x * .56f * open), new Vector3f(side * q, y + .03f, 0), new Vector3f(side * q * .7f, y + .02f, -x * .55f)},
                                .11f, .08f, light, ivory, i);
                    }
                }
                for (int side = -1; side <= 1; side += 2) {
                    for (int j = -1; j <= 1; j++) {
                        Blocky.spike(c, p, new Vector3f(side * x * 1.48f, h * .42f, j * .07f + .08f), new Vector3f(side * x * 1.52f, h * .30f, j * .09f + .26f), .08f, NONE, light, ivory, j);
                    }
                    Blocky.box(c, p, side * x * 1.5f * open, h * .77f, 0, .15f * k, .10f * k, .16f * k, light, ivory, side);
                }
            }
            case 2 -> {
                for (int side = -1; side <= 1; side += 2) {
                    float flap = .12f * sin(age * .10f);
                    Vector3f root = new Vector3f(side * x * .3f, h * .74f, -x * .7f), elbow = new Vector3f(side * (x + .30f * k), h * (.90f + flap * .3f), -x * .7f - .30f * k), tip = new Vector3f(side * (x + .52f * k), h * .52f, -x * .7f - .46f * k);
                    Blocky.bone(c, p, root, elbow, .07f, light, ivory, side);
                    Blocky.bone(c, p, elbow, tip, .06f, light, ivory, side + 3);
                    for (int i = 0; i < 6; i++) {
                        Vector3f at = new Vector3f(elbow).lerp(tip, i / 5f);
                        Blocky.spike(c, p, at, new Vector3f(at).add(-side * .10f, -(.34f + .06f * i) * k, -.14f), .06f, NONE, light, ivory, i);
                        Blocky.box(glow, p, at.x, at.y, at.z, PX * .5f, PX * .5f, PX * .5f, FULL, blue, i);
                    }
                }
            }
            case 3 -> {
                int n = 22;
                Vector3f[] pts = new Vector3f[n];
                for (int i = 0; i < n; i++) {
                    float u = i / (n - 1f), a = u * 13 + 1.4f;
                    pts[i] = new Vector3f(cos(a) * (x + .16f) * open, h * (.30f + .50f * u), sin(a) * (x * .7f + .16f) * open);
                }
                for (int i = 1; i < n - 1; i++) {
                    Vector3f on = new Vector3f(pts[i + 1]).sub(pts[i - 1]).normalize(), out = new Vector3f(pts[i].x, 0, pts[i].z).normalize();
                    Blocky.vertebra(c, p, pts[i], on, out, .13f * k, light, ivory, i);
                }
                Blocky.limb(glow, p, pts, PX * .7f, PX * .5f, FULL, blue, 0);
            }
            default -> {
                for (int i = 0; i < 5; i++) {
                    float y = h * (.46f + .07f * i), q = x * 1.02f;
                    for (int side = -1; side <= 1; side += 2) {
                        Blocky.limb(c, p, new Vector3f[]{new Vector3f(0, y, -x * .66f), new Vector3f(side * q, y + .02f, -x * .3f), new Vector3f(side * q, y - .02f, x * .3f * open), new Vector3f(side * q * .35f, y - .05f, x * .62f * open)}, .07f, .05f,
                                light, ivory, i);
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- The Vigil

    /** Flames that show a way: five of them going off towards {@code way} (flat, a unit vector) from a body's breast. */
    public static void shows(PoseStack ps, MultiBufferSource b, Vector3f way, float high, float k, float age, int seed) {
        for (int i = 0; i < 5; i++) {
            float t = (i + age * .035f % 1) / 5, d = 1.0f + 1.7f * t;
            ps.pushPose();
            ps.translate(way.x * d + .05f * sin(age * .1f + i), high + .10f * sin(t * 6), way.z * d);
            flame(ps, b, .22f * sin(t * Mth.PI) + .04f, i == 4 ? PALE : BLUE, k, age, seed + i);
            ps.popPose();
        }
    }

    /** The edges of a block that hides something, its corner on the origin: thin beams of light. */
    public static void edges(PoseStack ps, VertexConsumer c, float k, float age) {
        float w = PX * .45f * k;
        int color = seen(BLUE, 1);
        PoseStack.Pose p = ps.last();
        for (int i = 0; i < 4; i++) {
            float u = i % 2, v = i / 2;
            Blocky.box(c, p, .5f, u, v, .5f + w, w, w, FULL, color, 0);
            Blocky.box(c, p, u, .5f, v, w, .5f + w, w, FULL, color, 0);
            Blocky.box(c, p, u, v, .5f, w, w, .5f + w, FULL, color, 0);
        }
    }

    // ---------------------------------------------------------------- The Grand Procession

    /** The gate, its sill on the origin, looking to +Z, fifteen blocks high, risen by {@code up}; its two leaves of light {@code open} (0 to 1). */
    public static void gate(PoseStack ps, MultiBufferSource b, int light, float up, float open, float age, int seed) {
        PoseStack.Pose p = ps.last();
        float drop = -15.5f * (1 - up);
        VertexConsumer c = solid(b, TOMB);
        for (int side = -1; side <= 1; side += 2) {
            // A pillar of three set back courses, a foot and a head to it
            Blocky.box(c, p, side * 5.2f, drop + 5.4f, 0, 1.0f, 5.6f, 1.0f, light, -1, side + 2);
            Blocky.box(c, p, side * 5.2f, drop + .6f, 0, 1.45f, .8f, 1.45f, light, 0xFFE4E0F4, side + 4);
            Blocky.box(c, p, side * 5.2f, drop + 1.7f, 0, 1.2f, .35f, 1.2f, light, 0xFFD0CCE4, side + 5);
            Blocky.box(c, p, side * 5.2f, drop + 10.6f, 0, 1.35f, .4f, 1.35f, light, 0xFFE4E0F4, side + 6);
            Blocky.box(c, p, side * 6.6f, drop + 3.6f, -.3f, .55f, 3.6f, .7f, light, 0xFFC8C4DC, side + 7);
            Blocky.spike(c, p, new Vector3f(side * 6.6f, drop + 7.1f, -.3f), new Vector3f(side * 6.6f, drop + 9.4f, -.3f), .9f, NONE, light, 0xFFD0CCE4, side + 8);
            for (int i = 0; i < 5; i++) {
                // Names cut in them, alight
                Blocky.box(solid(b, WHITE), p, side * 5.2f, drop + 3.2f + 1.45f * i, 1.01f, .30f + .26f * hash(seed + i + side), PX * .7f, PX * .4f, FULL, Blocky.shade(VIOLET, .6f + .4f * sin(age * .07f + i)), i);
            }
            ps.pushPose();
            ps.translate(side * 3.6f, drop + 9.9f, .9f);
            ps.mulPose(Axis.ZP.rotation(.05f * sin(age * .05f + side)));
            Blocky.box(c, ps.last(), 0, .4f, 0, PX, .5f, PX, light, -1, 0);
            lantern(ps, b, light, .95f, GREEN, 1);
            ps.popPose();
        }
        // The arch over them: stones set round, a keystone with the seal on it
        for (int i = 0; i <= 10; i++) {
            float a = Mth.PI * i / 10, r = 5.2f;
            Vector3f out = new Vector3f(cos(a), sin(a), 0), on = new Vector3f(-sin(a), cos(a), 0);
            Blocky.box(c, p, out.x * r, drop + 10.8f + out.y * r * .72f, 0, out, on, new Vector3f(out).cross(on), .75f + (i == 5 ? .35f : 0), .86f, .95f + (i == 5 ? .2f : 0), i * .3f, 0, true, true, light, i % 2 == 0 ? -1 : 0xFFD8D4EC);
        }
        for (int i = 0; i < 4; i++) {
            Blocky.box(c, p, 0, drop + .14f - .02f * i, .3f + .55f * i, 6.6f - .3f * i, .16f - .03f * i, .9f, light, i % 2 == 0 ? -1 : 0xFFD8D4EC, i);
        }
        if (open > .02f && up > .9f) {
            // What is behind it: pale light, two seals turning over one another
            VertexConsumer v = veil(b, SHROUD);
            for (int i = 0; i < 4; i++) {
                float w = 4.2f * open;
                Blocky.sheet(v, p, 0, 7.0f, -.4f + .22f * i, new Vector3f(1, 0, 0), w, Y, 7.0f, age * .004f * (i % 2 == 0 ? 1 : -1), age * .006f * (i + 1), FULL, seen(i % 2 == 0 ? 0xB8CCFF : 0xE8F0FF, .30f));
            }
            VertexConsumer s = b.getBuffer(SpellRenderTypes.veil(SEAL));
            for (int i = 0; i < 2; i++) {
                ps.pushPose();
                ps.translate(0, 7.6f, .5f + .15f * i);
                ps.mulPose(Axis.ZP.rotation(age * .008f * (i == 0 ? 1 : -1.6f)));
                Blocky.card(s, ps.last(), 0, 0, 0, new Vector3f(1, 0, 0), Y, (i == 0 ? 4.6f : 2.7f) * open, (i == 0 ? 4.6f : 2.7f) * open, FULL, seen(-1, .8f * open));
                ps.popPose();
            }
        }
        mist(ps, b, light, 7, 0xC4D4FF, 24, up, age, seed);
    }

    /** The crowd going by, out of the gate on the origin towards +Z: how far the first have {@code gone}, {@code wide} each side, {@code left} of them seen. */
    public static void crowd(PoseStack ps, MultiBufferSource b, int light, float gone, float far, float wide, float left, float age, int seed) {
        int n = 130;
        for (int i = 0; i < n; i++) {
            // In loose rows, each at their own pace within them, coming out as long as it stands
            float row = i / 6 * 1.95f, z = gone - row - 1.1f * hash(seed + i), x = (i % 6 - 2.5f) / 2.5f * (wide - .8f) + (hash(seed + i * 3) - .5f) * 1.1f;
            if (z < .5f) {
                continue;
            }
            // Through the gate two by two, then wider
            x *= Mth.clamp(.45f + z * .09f, 0, 1);
            float k = Math.min(1, z / 2.5f) * Mth.clamp((far - z) / 5, 0, 1) * left;
            if (k <= .03f) {
                continue;
            }
            ps.pushPose();
            ps.translate(x, 0, z);
            veiled(ps, b, light, 1.65f + .45f * hash(seed + i * 5), age * .16f + i, 0, i % 5 == 0 ? BLUE : GREEN, i % 3 == 0 ? 0xD4E2FF : 0xF2F6FF, k * .9f, seed + i);
            ps.popPose();
        }
        VertexConsumer c = veil(b, SHROUD);
        for (int i = 0; i < 70; i++) {
            float z = hash(seed + i * 7) * gone, x = (hash(seed + i * 11) - .5f) * 2 * wide, w = .8f + 1.2f * hash(seed + i);
            Blocky.box(c, ps.last(), x + .3f * sin(age * .02f + i), .16f, z, w, .12f, w, light, seen(0xC8D6FF, .15f * left), i);
        }
    }

    /** One the gate gave back, {@code w} wide and {@code h} tall: wisps going round them, a pale light over their head. */
    public static void spectre(PoseStack ps, MultiBufferSource b, float w, float h, float age, int seed) {
        VertexConsumer c = solid(b, WHITE);
        for (int i = 0; i < 18; i++) {
            float t = (age * .012f + i / 18f) % 1, a = t * 9 + i * 1.3f, r = w * .8f + .10f, s = PX * .7f * sin(t * Mth.PI);
            Blocky.box(c, ps.last(), cos(a) * r, t * h * 1.1f, sin(a) * r, s, s * 1.8f, s, FULL, i % 3 == 0 ? PALE : BLUE, i);
        }
        ps.pushPose();
        ps.translate(0, h + .32f, 0);
        flame(ps, b, .30f, PALE, 1, age, seed);
        ps.popPose();
    }

    /** What the procession has drawn out of a foe: threads of green going up. */
    public static void drained(PoseStack ps, MultiBufferSource b, float w, float h, float k, float age, int seed) {
        VertexConsumer c = solid(b, WHITE);
        for (int i = 0; i < 10; i++) {
            float t = (age * .018f + i / 10f) % 1, a = i * 2.4f, s = PX * .5f * sin(t * Mth.PI) * k;
            Blocky.box(c, ps.last(), cos(a) * w * .5f, h * (.3f + .9f * t), sin(a) * w * .5f, s, s * 3, s, FULL, GREEN, i);
        }
    }
}
