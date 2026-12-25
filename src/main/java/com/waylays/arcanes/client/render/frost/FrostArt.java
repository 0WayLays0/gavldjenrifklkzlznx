package com.waylays.arcanes.client.render.frost;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.Blocky;
import com.waylays.arcanes.client.render.Sculpt;
import com.waylays.arcanes.client.render.SpellRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.List;

/**
 * The White Silence, built as the game builds: blocks of old ice one sees through, rime in white pixels, ferns of frost over the ground, snowflakes of beams and
 * barbs. White, silver and cyan; the only warm thing in it is the ember of a Heat Debt. Everything is drawn here from plain numbers, into buffers that keep each
 * texture apart (see SceneBuffers).
 */
public final class FrostArt {
    private static final ResourceLocation ICE = id("ice"), RIME = id("rime"), FLAKE = id("flake"), FERN = id("fern"), CRACK = id("crack"), WHITE = ArcanesOublies.id("textures/entity/umbra/white.png");
    private static final Vector3f X = new Vector3f(1, 0, 0), Y = new Vector3f(0, 1, 0), Z = new Vector3f(0, 0, 1), NONE = new Vector3f();
    private static final int FULL = 0xF000F0, SNOW = 0xFFF6FBFF, CYAN = 0xFF7CE0FF, DEEP = 0xFF2C6CC0, CORAL = 0xFFFF7A4C;
    private static final float PX = Blocky.PX;

    private FrostArt() {}

    private static ResourceLocation id(String name) {
        return ArcanesOublies.id("textures/entity/frost/" + name + ".png");
    }

    private static VertexConsumer solid(MultiBufferSource b, ResourceLocation t) {
        return b.getBuffer(RenderType.entityCutoutNoCull(t));
    }

    private static VertexConsumer veil(MultiBufferSource b, ResourceLocation t) {
        return b.getBuffer(SpellRenderTypes.veil(t));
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

    static int mix(int a, int b, float t) {
        t = Mth.clamp(t, 0, 1);
        int r = (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255), g = (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255), l = (int) Mth.lerp(t, a & 255, b & 255);
        return 0xFF000000 | r << 16 | g << 8 | l;
    }

    // ---------------------------------------------------------------- small things

    /** Frost grown over the ground, {@code half} from its middle to its sides. */
    static void ferns(PoseStack ps, MultiBufferSource b, float x, float y, float z, float half, int turn, float k) {
        if (half > .05f && k > .02f) {
            Blocky.ground(veil(b, FERN), ps.last(), x, y + .02f, z, half, turn, FULL, seen(-1, k));
        }
    }

    /** Snow in the air: {@code n} flakes in a column {@code r} round and {@code h} high, going up or down by {@code pace}. */
    static void snow(PoseStack ps, MultiBufferSource b, float r, float h, int n, float pace, float age, int seed, int light) {
        VertexConsumer c = solid(b, WHITE);
        for (int i = 0; i < n; i++) {
            float t = ((hash(seed + i) + age * pace * (.6f + .8f * hash(seed + i * 3))) % 1 + 1) % 1, a = hash(seed + i * 5) * Mth.TWO_PI + age * .01f, d = Mth.sqrt(hash(seed + i * 7)) * r;
            float s = PX * (.35f + .45f * hash(seed + i * 11)) * Math.min(1, Math.min(t, 1 - t) * 10);
            Blocky.box(c, ps.last(), cos(a) * d + .3f * sin(age * .05f + i), t * h, sin(a) * d, s, s, s, light, i % 4 == 0 ? 0xFFD4F0FF : SNOW, i);
        }
    }

    /** A crystal of ice from {@code base} to {@code tip}. */
    private static void crystal(MultiBufferSource b, PoseStack.Pose p, Vector3f base, Vector3f tip, float w, int seed, int light) {
        Blocky.spike(solid(b, ICE), p, base, tip, w, NONE, light, seed % 3 == 0 ? 0xFFFFFFFF : 0xFFD4ECFF, seed);
    }

    // ---------------------------------------------------------------- the steps of cold

    /** What the cold has done to a body {@code w} wide and {@code h} tall, standing on the origin and turned by {@code yaw}: its breath; rime on its shoulders; cracks of light. */
    public static void cold(PoseStack ps, MultiBufferSource b, int light, float w, float h, float yaw, int tier, float since, float age, int seed) {
        ps.pushPose();
        ps.mulPose(Axis.YP.rotation(-yaw));
        PoseStack.Pose p = ps.last();
        float in = Mth.clamp(since / 6, 0, 1);
        VertexConsumer c = solid(b, WHITE);
        // Its breath, seen
        for (int i = 0; i < 5; i++) {
            float t = (age * .035f + i * .11f) % 1;
            if (age % 60 > 34) {
                break;
            }
            float s = PX * (.7f + 1.4f * t) * (1 - t);
            Blocky.box(c, p, (hash(i) - .5f) * .2f * t, h * .84f + .15f * t, w * .5f + .1f + .7f * t, s, s, s, light, 0xFFEAF6FF, i);
        }
        if (tier >= 2) {
            // Rime on head and shoulders, and down the arms
            for (int i = 0; i < 12; i++) {
                float a = hash(seed + i) * Mth.TWO_PI, up = .55f + .42f * hash(seed + i * 3), r = w * (up > .82f ? .36f : .58f);
                Vector3f at = new Vector3f(cos(a) * r, h * up, sin(a) * r * .62f), tip = new Vector3f(cos(a) * r * 1.25f, h * up + (.10f + .10f * hash(seed + i * 5)) * in, sin(a) * r * .8f);
                crystal(b, p, at, tip, .10f, seed + i, light);
            }
            c = solid(b, RIME);
            for (int side = -1; side <= 1; side += 2) {
                Blocky.box(c, p, side * w * .62f, h * .775f, 0, w * .22f * in, PX, w * .24f, light, SNOW, seed + side);
            }
            Blocky.box(c, p, 0, h * 1.015f, 0, w * .38f * in, PX * .8f, w * .38f * in, light, SNOW, seed);
        }
        if (tier >= 3) {
            // Brittle: light in its cracks
            float beat = .65f + .35f * sin(age * .35f);
            c = veil(b, CRACK);
            Blocky.box(c, p, 0, h * .56f, 0, w * .47f, h * .20f, w * .27f, FULL, seen(-1, beat * in), seed);
            Blocky.box(c, p, 0, h * .20f, 0, w * .46f, h * .19f, w * .25f, FULL, seen(-1, beat * in), seed + 2);
            Blocky.box(c, p, 0, h * .885f, 0, w * .44f, h * .13f, w * .44f, FULL, seen(-1, beat * in), seed + 4);
        }
        ps.popPose();
    }

    // ---------------------------------------------------------------- Heat Debt

    /** The ribbon of warmth from {@code from} to {@code to}, coral where it leaves, blue where it comes in; {@code k} strong. */
    public static void debt(PoseStack ps, MultiBufferSource b, Vector3f from, Vector3f to, float k, float age, int seed) {
        VertexConsumer c = solid(b, WHITE);
        Vector3f way = new Vector3f(to).sub(from);
        float len = Math.max(.1f, way.length());
        Vector3f[] f = Blocky.frame(new Vector3f(way).normalize());
        int n = Math.min(90, (int) (len * 7));
        for (int i = 0; i < n; i++) {
            float t = ((i + age * .55f) / n) % 1, w = .16f * sin(t * Mth.PI) * (1 + .5f * sin(age * .3f + i)), a = t * 9 - age * .25f + i % 3 * 2.1f;
            float s = PX * (.5f + .6f * hash(seed + i)) * k;
            Blocky.box(c, ps.last(), from.x + way.x * t + (f[0].x * cos(a) + f[1].x * sin(a)) * w, from.y + way.y * t + (f[0].y * cos(a) + f[1].y * sin(a)) * w,
                    from.z + way.z * t + (f[0].z * cos(a) + f[1].z * sin(a)) * w, s, s, s, FULL, mix(CORAL, 0xFF8AD8FF, t), i);
        }
    }

    /** The ember, {@code heat} (0 to 1) of it, its middle at the origin. */
    public static void ember(PoseStack ps, MultiBufferSource b, float heat, float age) {
        ps.pushPose();
        ps.mulPose(Axis.YP.rotation(age * .08f));
        ps.mulPose(Axis.ZP.rotation(.6f));
        VertexConsumer c = solid(b, WHITE);
        float s = (1.1f + 1.7f * heat) * PX, beat = 1 + .10f * sin(age * .4f);
        Blocky.box(c, ps.last(), 0, 0, 0, s * beat, s * beat, s * beat, FULL, 0xFFFF8248, 0);
        Blocky.box(c, ps.last(), 0, 0, 0, s * 1.22f, s * .55f, s * .55f, FULL, 0xFFFFD48A, 0);
        Blocky.box(c, ps.last(), 0, 0, 0, s * .55f, s * 1.22f, s * .55f, FULL, 0xFFFFD48A, 0);
        Blocky.box(c, ps.last(), 0, 0, 0, s * .55f, s * .55f, s * 1.22f, FULL, 0xFFFFF2C8, 0);
        ps.popPose();
        for (int i = 0; i < 6; i++) {
            float t = (age * .06f + i / 6f) % 1, a = i * 2.4f, h = PX * .8f * (1 - t) * (.5f + heat);
            Blocky.box(c, ps.last(), cos(a) * s * 1.2f, s * .8f + t * .35f, sin(a) * s * 1.2f, h, h, h, FULL, t < .4f ? 0xFFFFC070 : 0xFFF0603C, i);
        }
    }

    // ---------------------------------------------------------------- Hexagonal Seed

    /**
     * The crystal, upright in the plane of x and y, its middle on the origin, {@code r} to its points: {@code facets} of its six arms grown; the last grown since {@code since} ticks. {@code gone}
     * (0 to 1): how far its pieces have flown.
     */
    public static void seed(PoseStack ps, MultiBufferSource b, int light, float r, int facets, float since, float gone, float age) {
        VertexConsumer ice = solid(b, ICE), c = solid(b, WHITE);
        ps.pushPose();
        ps.mulPose(Axis.ZP.rotation(age * .012f));
        for (int k = 0; k < 6; k++) {
            boolean grown = k < facets;
            float t = grown && k == facets - 1 ? Mth.clamp(since / 6, 0, 1) : 1, l = grown ? .35f + .65f * t : .30f;
            ps.pushPose();
            ps.mulPose(Axis.ZP.rotation(k * Mth.TWO_PI / 6));
            ps.translate(0, gone * (1.6f + hash(k)) * r * 3, gone * (hash(k + 9) - .5f) * 2);
            ps.mulPose(Axis.XP.rotation(gone * 7 * (hash(k + 3) - .5f)));
            PoseStack.Pose p = ps.last();
            float k1 = 1 - gone;
            Blocky.box(ice, p, 0, r * .55f * l, 0, PX * 1.2f * k1, r * .45f * l * k1, PX * .9f * k1, grown ? FULL : light, grown ? 0xFFFFFFFF : 0xFF9CC4EC, k);
            if (grown) {
                Blocky.box(c, p, 0, r * .55f * l, 0, PX * .5f * k1, r * .52f * l * k1, PX * 1.1f * k1, FULL, CYAN, 0);
                for (int side = -1; side <= 1; side += 2) {
                    for (int j = 0; j < 2; j++) {
                        float y = r * (.45f + .28f * j) * l, w = r * (.24f - .07f * j) * t * k1;
                        Blocky.beam(ice, p, new Vector3f(0, y, 0), new Vector3f(side * w, y + w * .8f, 0), PX * 1.3f, FULL, 0xFFE8F8FF, j);
                    }
                }
            }
            ps.popPose();
        }
        float core = PX * (1.3f + .2f * sin(age * .3f)) * (1 - gone);
        Blocky.box(c, ps.last(), 0, 0, 0, core, core, core * .8f, FULL, facets >= 4 ? 0xFFFFFFFF : CYAN, 0);
        ps.popPose();
    }

    // ---------------------------------------------------------------- Blue Vault

    /** The dome's cubes: half a block each. */
    private static final Sculpt DOME = Sculpt.of(17, 9, 17, (x, y, z) -> {
        float dx = x - 8, dz = z - 8, d = Mth.sqrt(dx * dx + y * y * 1.05f + dz * dz);
        return d > 7.1f && d <= 8.3f ? 0xFFFFFFFF : 0;
    });

    /**
     * The vault over the origin, {@code r} wide, {@code hard} (0 to 1): white, then blue as the deep. A ripple of silver from {@code hit}, struck {@code since} ticks ago. {@code gone} (0 to 1): how far it
     * has fallen apart.
     */
    public static void vault(PoseStack ps, MultiBufferSource b, int light, float r, float shown, float hard, Vector3f hit, float since, float gone, float age, int seed) {
        ferns(ps, b, 0, 0, 0, r * 1.25f * shown, seed & 3, .9f * (1 - gone));
        PoseStack.Pose p = ps.last();
        if (gone > 0) {
            VertexConsumer c = veil(b, ICE);
            for (int i = 0; i < 90; i++) {
                float a = hash(seed + i) * Mth.TWO_PI, u = hash(seed + i * 3) * Mth.HALF_PI, d = r * (1 + gone * .8f), s = (.12f + .20f * hash(seed + i * 5)) * (1 - gone);
                ps.pushPose();
                ps.translate(cos(a) * cos(u) * d, Math.max(s, sin(u) * d - 3 * gone * gone), sin(a) * cos(u) * d);
                ps.mulPose(Axis.XP.rotation(gone * 9 * hash(i)));
                ps.mulPose(Axis.YP.rotation(gone * 7 * hash(i + 7)));
                Blocky.box(c, ps.last(), 0, 0, 0, s, s * .8f, s * .3f, light, seen(mix(SNOW, 0xFF7CB4F4, hard), .9f), i);
                ps.popPose();
            }
            return;
        }
        float s = r / 8.2f;
        ps.pushPose();
        ps.scale(1, Math.max(.05f, shown), 1);
        DOME.clad(veil(b, ICE), ps.last(), s, s, s, light, seen(mix(0xFFFFFFFF, 0xFF4C8CF0, hard), .26f + .26f * hard));
        ps.popPose();
        // Its frame: ribs of rime up to the top, more of them the harder it is
        VertexConsumer c = solid(b, RIME);
        int ribs = 6 + Math.round(6 * hard);
        for (int k = 0; k < ribs; k++) {
            float a = k * Mth.TWO_PI / ribs;
            Vector3f[] pts = new Vector3f[8];
            for (int i = 0; i < pts.length; i++) {
                float u = i / 7f * Mth.HALF_PI * shown;
                pts[i] = new Vector3f(cos(a) * cos(u) * r * 1.01f, sin(u) * r * 1.02f, sin(a) * cos(u) * r * 1.01f);
            }
            Blocky.limb(c, p, pts, .16f, .08f, light, mix(SNOW, 0xFF9CC8FF, hard), k);
        }
        for (int k = 0; k < 28; k++) {
            float a = k * Mth.TWO_PI / 28;
            Blocky.spike(solid(b, ICE), p, new Vector3f(cos(a) * r, -.05f, sin(a) * r), new Vector3f(cos(a) * (r + .18f), (.30f + .45f * hash(seed + k)) * shown, sin(a) * (r + .18f)), .19f, NONE, light, 0xFFE8F6FF, k);
        }
        if (since < 12) {
            // The blow running out over it
            Vector3f n = new Vector3f(hit).normalize();
            Vector3f[] f = Blocky.frame(n);
            float w = since * .20f;
            c = solid(b, WHITE);
            for (int i = 0; i < 26; i++) {
                float a = i * Mth.TWO_PI / 26;
                Vector3f at = new Vector3f(n).mul(cos(w)).add(new Vector3f(f[0]).mul(cos(a) * sin(w))).add(new Vector3f(f[1]).mul(sin(a) * sin(w))).mul(r * 1.04f);
                if (at.y > 0) {
                    float q = PX * 1.6f * (1 - since / 12);
                    Blocky.box(c, p, at.x, at.y, at.z, q, q, q, FULL, i % 3 == 0 ? CYAN : 0xFFFFFFFF, i);
                }
            }
        }
    }

    // ---------------------------------------------------------------- Whiteout

    /** The mist over the origin, {@code r} wide; {@code k} thick; {@code within}: seen from inside by one it blinds (the rest is the fog's work). */
    public static void mist(PoseStack ps, MultiBufferSource b, int light, float r, float k, float age, int seed) {
        ferns(ps, b, 0, 0, 0, r * .62f, seed & 3, .8f * k);
        for (int i = 0; i < 6; i++) {
            float a = i * Mth.TWO_PI / 6;
            ferns(ps, b, cos(a) * r * .62f, .004f * (i % 3 + 1), sin(a) * r * .62f, 2.6f, i, .7f * k);
        }
        VertexConsumer c = b.getBuffer(SpellRenderTypes.veilInOrder(RIME));
        for (int i = 0; i < 150; i++) {
            // Thinner, lower and in smaller puffs to its edge
            float a = hash(seed + i) * Mth.TWO_PI + age * .004f * (hash(seed + i * 3) - .5f), u = Mth.sqrt(hash(seed + i * 5)), d = u * r * .95f, y = .25f + hash(seed + i * 7) * hash(seed + i * 9) * 3.8f * (1 - .5f * u * u);
            float w = (.55f + 1.15f * hash(seed + i * 11)) * (1 - .45f * u * u);
            Blocky.puff(c, ps.last(), cos(a) * d + .5f * sin(age * .02f + i), y + .15f * sin(age * .03f + i * 2), sin(a) * d, w, w * .40f, w, light, seen(0xFFFFFF, .25f * (1 - .5f * u * u) * k), i);
        }
        snow(ps, b, r, 5, 150, .006f, age, seed, light);
    }

    /** A body seen through the mist by one it does not blind: a shape of light. */
    public static void warmth(PoseStack ps, MultiBufferSource b, float w, float h, float k) {
        VertexConsumer c = b.getBuffer(SpellRenderTypes.veilInOrder(WHITE));
        PoseStack.Pose p = ps.last();
        int argb = seen(0x9CECFF, .55f * k);
        Blocky.box(c, p, 0, h * .88f, 0, w * .40f, h * .12f, w * .40f, FULL, argb, 0);
        Blocky.box(c, p, 0, h * .57f, 0, w * .62f, h * .19f, w * .26f, FULL, argb, 0);
        Blocky.box(c, p, 0, h * .19f, 0, w * .38f, h * .19f, w * .24f, FULL, argb, 0);
    }

    // ---------------------------------------------------------------- Arrested Tide, Silver Wake

    /** A slab across a way going (dx, dz), its top's middle at (x, y, z). */
    private static void slab(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, float dx, float dz, float wide, float along, float deep, int seed, int light, int argb) {
        float l = Math.max(.001f, Mth.sqrt(dx * dx + dz * dz));
        Vector3f side = new Vector3f(-dz / l, 0, dx / l), up = Y, on = new Vector3f(side).cross(up);
        Blocky.box(c, p, x, y - deep / 2, z, side, up, on, wide, deep / 2, along, (seed * 5 % 16) * PX, 0, true, true, light, argb);
    }

    /** The wave stopped, along {@code path} (x, y, z, when it is there, when it is gone): its belly of blue ice, its back to walk on, its crest of foam; melting in its last ticks. */
    public static void tide(PoseStack ps, MultiBufferSource b, int light, float[][] path, float wide, float age, float melt, int seed) {
        PoseStack.Pose p = ps.last();
        int n = path.length;
        for (int i = 0; i < n; i++) {
            float[] q = path[i];
            float in = Mth.clamp((age - q[3] + 1.5f) / 3, 0, 1) * melt;
            if (in <= .01f) {
                continue;
            }
            float[] a = path[Math.max(0, i - 1)], e = path[Math.min(n - 1, i + 1)];
            float dx = e[0] - a[0], dz = e[2] - a[2], y = q[1] - (1 - in) * 1.2f, u = i / (n - 1f), swell = .75f + .25f * sin(i * .5f);
            // Its belly, narrower and bluer the deeper
            slab(veil(b, ICE), p, q[0], y - .01f, q[2], dx, dz, wide, .27f, .30f, i, light, seen(0xDCF2FF, .92f));
            slab(veil(b, ICE), p, q[0], y - .30f, q[2], dx, dz, wide * .80f, .27f, .5f * swell, i + 3, light, seen(0x8CC4FF, .82f));
            slab(veil(b, ICE), p, q[0], y - .30f - .5f * swell, q[2], dx, dz, wide * .52f, .27f, .7f * swell, i + 5, light, seen(0x5A98F0, .74f));
            float l = Math.max(.001f, Mth.sqrt(dx * dx + dz * dz)), sx = -dz / l, sz = dx / l;
            VertexConsumer foam = solid(b, RIME);
            for (int side = -1; side <= 1; side += 2) {
                // The foam of its two edges, in lumps
                for (int k = 0; k < 2; k++) {
                    int h = seed + i * 7 + k * 3 + side;
                    float o = side * (wide + .06f + .10f * hash(h)), s = (.10f + .12f * hash(h + 1)) * in;
                    Blocky.box(foam, p, q[0] + sx * o + (hash(h + 2) - .5f) * .3f, y - .04f - .10f * k + .05f * hash(h + 3), q[2] + sz * o + (hash(h + 4) - .5f) * .3f, s, s * .8f, s, light, k == 0 ? SNOW : 0xFFDCEEFA, h);
                }
            }
            if (i % 3 == 0) {
                // Bubbles held in it
                Blocky.box(solid(b, WHITE), p, q[0] + sx * wide * .5f * (hash(i) - .5f), y - .5f - .4f * hash(i + 2), q[2] + sz * wide * .5f * (hash(i) - .5f), PX * .7f, PX * .7f, PX * .7f, FULL, 0xFFEAFBFF, i);
            }
            if (u > .80f) {
                // Its crest, curling over as it was when it stopped
                float c = (u - .80f) / .20f;
                for (int k = -3; k <= 3; k++) {
                    float o = k / 3f * wide * .94f, up = (.12f + .75f * c * c) * in * (.8f + .3f * hash(i * 9 + k));
                    if (i == n - 1 || hash(i * 5 + k) < .5f) {
                        float ux = dx / l, uz = dz / l;
                        Vector3f base = new Vector3f(q[0] + sx * o, y - .05f, q[2] + sz * o), tip = new Vector3f(base).add(ux * up * 1.3f, up * .8f, uz * up * 1.3f);
                        Blocky.spike(i == n - 1 ? foam : solid(b, ICE), p, base, tip, .30f, new Vector3f(0, .12f * c, 0), light, SNOW, i * 11 + k);
                    }
                }
            }
        }
        ferns(ps, b, 0, .1f, 0, 1.8f * melt, seed & 3, melt);
    }

    /** The road of ice along {@code path}: thin blades of it end to end, silver edges, an aurora over what is new. */
    public static void road(PoseStack ps, MultiBufferSource b, int light, float[][] path, float wide, float age, int seed) {
        PoseStack.Pose p = ps.last();
        for (int i = 0; i < path.length; i++) {
            float[] q = path[i];
            float in = Mth.clamp((age - q[3] + 1) / 3, 0, 1) * Mth.clamp((q[4] - age) / 14, 0, 1);
            if (in <= .01f) {
                continue;
            }
            float[] a = path[Math.max(0, i - 1)], e = path[Math.min(path.length - 1, i + 1)];
            float dx = e[0] - a[0], dz = e[2] - a[2], l = Math.max(.001f, Mth.sqrt(dx * dx + dz * dz)), sx = -dz / l, sz = dx / l, w = wide * in;
            slab(veil(b, ICE), p, q[0], q[1], q[2], dx, dz, w, .32f, .10f, i, light, seen(0xE4F6FF, .86f));
            VertexConsumer c = solid(b, RIME);
            for (int side = -1; side <= 1; side += 2) {
                Blocky.box(c, p, q[0] + sx * w * side, q[1] + .015f, q[2] + sz * w * side, new Vector3f(sx, 0, sz), Y, new Vector3f(sx, 0, sz).cross(Y), PX * .8f, PX * 1.1f, .32f, 0, 0, true, true, light, 0xFFF4FAFF);
                if (hash(seed + i * 3 + side) < .30f) {
                    crystal(b, p, new Vector3f(q[0] + sx * w * side, q[1] - .05f, q[2] + sz * w * side), new Vector3f(q[0] + sx * (w + .22f) * side, q[1] + .22f * in, q[2] + sz * (w + .22f) * side), .125f, i, light);
                }
            }
            float young = 1 - (age - q[3]) / 34;
            if (young > 0 && i > 0) {
                VertexConsumer v = veil(b, WHITE);
                for (int side = -1; side <= 1; side += 2) {
                    float h = (.55f + .35f * sin(i * .6f + age * .08f)) * young;
                    Blocky.sheet(v, p, q[0] + sx * w * side, q[1] + h / 2, q[2] + sz * w * side, new Vector3f(dx / l, 0, dz / l), .30f, Y, h / 2, 0, 0, FULL, seen(i % 2 == 0 ? 0x7CF0E4 : 0x8CC8FF, .30f * young));
                }
            }
        }
    }

    // ---------------------------------------------------------------- Intimate Rime

    /** Two moons of frost under someone's soles, turned by {@code yaw}, and the lines their feet have drawn behind them ({@code trail}: x, y, z from here). */
    public static void soles(PoseStack ps, MultiBufferSource b, int light, float yaw, float k, List<float[]> trail, float age, int seed) {
        PoseStack.Pose p = ps.last();
        VertexConsumer c = solid(b, WHITE);
        for (int i = 1; i < trail.size(); i++) {
            float[] a = trail.get(i - 1), e = trail.get(i);
            float dx = e[0] - a[0], dz = e[2] - a[2], l = Mth.sqrt(dx * dx + dz * dz);
            if (l < .02f || l > 2) {
                continue;
            }
            for (int side = -1; side <= 1; side += 2) {
                Vector3f o = new Vector3f(-dz / l * .14f * side, .02f, dx / l * .14f * side);
                Blocky.beam(c, p, new Vector3f(a[0], a[1], a[2]).add(o), new Vector3f(e[0], e[1], e[2]).add(o), PX * .55f * k * i / trail.size(), light, i % 3 == 0 ? CYAN : 0xFFE4F6FF, i);
            }
        }
        ferns(ps, b, 0, 0, 0, .95f * k, seed & 3, .9f * k);
        ps.pushPose();
        ps.mulPose(Axis.YP.rotation(-yaw));
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 9; i++) {
                float a = -1.9f + i * 3.8f / 8;
                Blocky.box(solid(b, ICE), ps.last(), side * .15f + sin(a) * .13f, .035f, .02f + cos(a) * .20f, PX * (1.5f - .11f * Math.abs(i - 4)) * k, PX * .6f, PX * 1.2f * k, FULL, i % 2 == 0 ? 0xFFFFFFFF : 0xFFBCE8FF, i);
            }
        }
        ps.popPose();
    }

    // ---------------------------------------------------------------- Preservation

    /** Time stopped about a body {@code w} wide and {@code h} tall: a clock of frost flat round their waist, its hands still, a bell of clear ice over them; {@code k} shown. */
    public static void keep(PoseStack ps, MultiBufferSource b, int light, float w, float h, float k, float age, int seed) {
        PoseStack.Pose p = ps.last();
        float r = w * .5f + .62f;
        VertexConsumer rime = solid(b, RIME), white = solid(b, WHITE);
        for (int i = 0; i < 12; i++) {
            float a = i * Mth.TWO_PI / 12, q = i % 3 == 0 ? 1.5f : .9f;
            Vector3f x = new Vector3f(cos(a), 0, sin(a));
            Blocky.box(rime, p, x.x * r, h * .55f, x.z * r, x, Y, new Vector3f(x).cross(Y), PX * 1.6f * q * k, PX * .6f, PX * q * k, 0, 0, true, true, light, SNOW);
            if (i % 3 == 0) {
                Blocky.box(white, p, x.x * r, h * .55f + PX, x.z * r, PX * .6f * k, PX * .4f, PX * .6f * k, FULL, CYAN, i);
            }
        }
        // The hands, stopped; they tremble, and do not go on
        for (int i = 0; i < 2; i++) {
            float a = 1.1f + i * 2.5f + .02f * sin(age * 1.7f), l = i == 0 ? r * .96f : r * .68f;
            Blocky.beam(white, p, new Vector3f(cos(a) * r * .42f, h * .55f + PX, sin(a) * r * .42f), new Vector3f(cos(a) * l, h * .55f + PX, sin(a) * l), PX * (1.2f - .3f * i), FULL, i == 0 ? 0xFFFFFFFF : CYAN, i);
        }
        // The bell: eight panes, a dome of flakes
        VertexConsumer v = veil(b, ICE);
        for (int i = 0; i < 8; i++) {
            float a = i * Mth.TWO_PI / 8 + .39f, d = r + .16f;
            Blocky.sheet(v, p, cos(a) * d, h * .56f * k, sin(a) * d, new Vector3f(-sin(a), 0, cos(a)), d * .415f, Y, h * .60f * k, i * .25f, 0, light, seen(0xDCF4FF, .20f));
            Blocky.beam(rime, p, new Vector3f(cos(a + .39f) * d * 1.08f, 0, sin(a + .39f) * d * 1.08f), new Vector3f(cos(a + .39f) * d * 1.08f, h * 1.16f * k, sin(a + .39f) * d * 1.08f), PX, light, SNOW, i);
            Blocky.beam(rime, p, new Vector3f(cos(a + .39f) * d * 1.08f, h * 1.16f * k, sin(a + .39f) * d * 1.08f), new Vector3f(0, h * 1.42f * k, 0), PX, light, SNOW, i);
        }
        ps.pushPose();
        ps.translate(0, h * 1.46f * k, 0);
        seed(ps, b, light, .26f * k, 6, 99, 0, 0);
        ps.popPose();
        ferns(ps, b, 0, 0, 0, r * 1.5f * k, seed & 3, .8f * k);
    }

    // ---------------------------------------------------------------- Supercooling

    /** Air too cold to be air, {@code r} wide: next to nothing, a few glints of silver, a thread of frost at its edge. */
    public static void clear(PoseStack ps, MultiBufferSource b, float r, float k, float age, int seed) {
        VertexConsumer c = solid(b, WHITE);
        for (int i = 0; i < 46; i++) {
            float a = hash(seed + i) * Mth.TWO_PI, d = Mth.sqrt(hash(seed + i * 3)) * r, y = .15f + 2.4f * hash(seed + i * 5), t = Mth.clamp(sin(age * .12f + i * 1.9f) * 3 - 2, 0, 1) * k, s = PX * .45f * t;
            if (t > .02f) {
                Blocky.box(c, ps.last(), cos(a) * d, y, sin(a) * d, s, s * 3, s, FULL, i % 3 == 0 ? 0xFFC8D8E4 : 0xFFFFFFFF, i);
                Blocky.box(c, ps.last(), cos(a) * d, y, sin(a) * d, s * 3, s, s, FULL, 0xFFE8F8FF, i);
            }
        }
        for (int i = 0; i < 40; i++) {
            float a = i * Mth.TWO_PI / 40, s = PX * (.4f + .5f * hash(seed + i));
            Blocky.box(c, ps.last(), cos(a) * r, .02f, sin(a) * r, s * 2, PX * .2f, s, FULL, 0xFFD8EEFA, i);
        }
    }

    /** The frost running from {@code a} to {@code e}, {@code t} (0 to 1) of its way. */
    public static void leap(PoseStack ps, MultiBufferSource b, int light, Vector3f a, Vector3f e, float t, float k, int seed) {
        Vector3f way = new Vector3f(e).sub(a);
        float len = way.length();
        int n = Math.max(3, (int) (len * 3));
        for (int i = 0; i <= n * t; i++) {
            float u = i / (float) n;
            Vector3f at = new Vector3f(way).mul(u).add(a);
            for (int side = -1; side <= 1; side++) {
                float w = (hash(seed + i * 5 + side) - .5f) * .6f, up = (.25f + .5f * hash(seed + i * 7 + side)) * k;
                crystal(b, ps.last(), new Vector3f(at).add(w, -.05f, side * .18f), new Vector3f(at).add(w * 1.6f, up, side * .42f), .16f, seed + i * 3 + side, light);
            }
        }
        ferns(ps, b, a.x + way.x * .5f, Math.min(a.y, e.y), a.z + way.z * .5f, len * .5f * t + .4f, seed & 3, k);
    }

    /** A block of ice round a body {@code w} wide and {@code h} tall. */
    public static void taken(PoseStack ps, MultiBufferSource b, int light, float w, float h, float k, int seed) {
        PoseStack.Pose p = ps.last();
        float x = w * .5f + .20f;
        ferns(ps, b, 0, 0, 0, (x + 1.1f) * k, seed & 3, k);
        Blocky.box(veil(b, ICE), p, 0, h * .54f * k, 0, x, h * .56f * k, x, light, seen(0xDCF4FF, .55f), seed);
        for (int i = 0; i < 14; i++) {
            float a = i * Mth.TWO_PI / 14 + hash(seed + i) * .3f, up = (.35f + .75f * hash(seed + i * 3)) * h * .6f * k;
            crystal(b, p, new Vector3f(cos(a) * (x + .12f), -.05f, sin(a) * (x + .12f)), new Vector3f(cos(a) * (x + .34f), up, sin(a) * (x + .34f)), .22f, seed + i, light);
        }
    }

    // ---------------------------------------------------------------- The Great Silence

    /**
     * The snowflake, flat, its middle on the origin, {@code r} to its points: {@code grown} (0 to 1) of it, thinner than a leaf; {@code gone} (0 to 1): how far its pieces have scattered.
     */
    public static void flake(PoseStack ps, MultiBufferSource b, float r, float grown, float gone, float age) {
        VertexConsumer ice = veil(b, ICE), c = solid(b, WHITE);
        float a0 = .95f * (1 - gone), left = 1 - gone;
        if (left <= .02f) {
            return;
        }
        for (int k = 0; k < 6; k++) {
            ps.pushPose();
            ps.mulPose(Axis.YP.rotation(k * Mth.TWO_PI / 6));
            ps.translate(gone * r * .25f, -gone * 1.5f * hash(k), 0);
            PoseStack.Pose p = ps.last();
            float l = r * grown;
            // The arm, in lengths, a line of light along it
            for (int i = 0; i < 10; i++) {
                float x0 = l * i / 10, x1 = l * (i + 1) / 10, w = (.62f - .045f * i) * (i % 2 == 0 ? 1 : .8f);
                Blocky.box(ice, p, (x0 + x1) / 2, 0, 0, (x1 - x0) / 2, .10f, w * left, FULL, seen(0xEAF8FF, a0), i);
            }
            Blocky.box(c, p, l / 2, 0, 0, l / 2, .13f, .09f * left, FULL, 0xFFFFFFFF, k);
            for (int j = 1; j < 7; j++) {
                float at = l * (.14f + .13f * j), len = r * (.30f - .032f * j) * Mth.clamp(grown * 7 - j, 0, 1);
                if (len < .2f) {
                    continue;
                }
                for (int side = -1; side <= 1; side += 2) {
                    ps.pushPose();
                    ps.translate(at, gone * (hash(j * 3 + k) - .5f) * 6, 0);
                    ps.mulPose(Axis.YP.rotation(side * (Mth.TWO_PI / 6 + gone * 2 * hash(j))));
                    PoseStack.Pose q = ps.last();
                    Blocky.box(ice, q, len / 2, 0, 0, len / 2, .08f, .34f * left, FULL, seen(0xD4EEFF, a0), j);
                    Blocky.box(c, q, len / 2, 0, 0, len / 2, .105f, .05f * left, FULL, CYAN, j);
                    for (int m = 1; m < 4; m++) {
                        for (int s2 = -1; s2 <= 1; s2 += 2) {
                            float x = len * m / 4, w = len * .20f;
                            Blocky.beam(ice, q, new Vector3f(x, 0, 0), new Vector3f(x + w, 0, s2 * w * 1.2f), .20f * left, FULL, seen(0xE4F6FF, a0), m);
                        }
                    }
                    ps.popPose();
                }
            }
            ps.popPose();
        }
        // Its heart: two hexagons one in the other
        for (int k = 0; k < 6; k++) {
            float a = k * Mth.TWO_PI / 6, e = a + Mth.TWO_PI / 6;
            for (float q : new float[]{.10f, .20f}) {
                Blocky.beam(c, ps.last(), new Vector3f(cos(a) * r * q * grown, .06f, sin(a) * r * q * grown), new Vector3f(cos(e) * r * q * grown, .06f, sin(e) * r * q * grown), .16f * left, FULL, q > .15f ? 0xFFFFFFFF : CYAN, k);
            }
        }
    }

    /** The aurora it turns under: curtains of silver light in the sky, {@code y} up. */
    public static void aurora(PoseStack ps, MultiBufferSource b, float r, float y, float k, float age, int seed) {
        VertexConsumer v = b.getBuffer(SpellRenderTypes.veilInOrder(WHITE));
        for (int c = 0; c < 4; c++) {
            for (int i = 0; i < 40; i++) {
                float a0 = c * 1.7f + i * .075f + age * .0022f * (c % 2 == 0 ? 1 : -1), d = r * (.62f + .11f * c) + 2.2f * sin(i * .35f + age * .02f + c), h = 3.5f + 2.6f * sin(i * .5f + age * .035f + c * 2);
                int rgb = i % 8 < 4 ? 0xA8F4FF : 0xDCE8F4;
                float fade = sin(i / 39f * Mth.PI);
                Vector3f on = new Vector3f(-sin(a0), 0, cos(a0));
                for (int s = 0; s < 3; s++) {
                    Blocky.sheet(v, ps.last(), cos(a0) * d, y + h * (.17f + .33f * s), sin(a0) * d, on, d * .040f, Y, h * .165f, 0, 0, FULL, seen(rgb, (.26f - .08f * s) * fade * k));
                }
            }
        }
    }
}
