package com.waylays.arcanes.client.render.frost;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.Blocky;
import com.waylays.arcanes.client.render.SpellRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.List;

import static com.waylays.arcanes.client.render.frost.Jewel.ABYSS;
import static com.waylays.arcanes.client.render.frost.Jewel.AQUA;
import static com.waylays.arcanes.client.render.frost.Jewel.GLACIER;
import static com.waylays.arcanes.client.render.frost.Jewel.LILAC;
import static com.waylays.arcanes.client.render.frost.Jewel.PALE;
import static com.waylays.arcanes.client.render.frost.Jewel.SAPPHIRE;
import static com.waylays.arcanes.client.render.frost.Jewel.SNOW;
import static com.waylays.arcanes.client.render.frost.Jewel.mix;
import static com.waylays.arcanes.client.render.frost.Jewel.seen;

/**
 * The White Silence, as a jeweller of the cold would make it: all of it on six, cut and set with {@link Jewel}. A sapphire heart, a glacier's body, white on every edge that catches the light, threads
 * of silver; one accent, lilac, seldom; and one warm thing only, the ember of a Heat Debt. Drawn into buffers that keep each texture apart (see SceneBuffers).
 */
public final class FrostArt {
    private static final ResourceLocation GLACIER_TEX = id("glacier"), FACET = id("facet"), RIME = id("rime"), SILVER = id("silver"), FERN = id("fern"), PANE = id("pane"), CURTAIN = id("curtain"),
            CRACK = id("crack"), MOTE = id("mote"), WHITE = ArcanesOublies.id("textures/entity/umbra/white.png");
    private static final ResourceLocation[] FLAKES = {id("dendrite"), id("plated"), id("starry")};
    private static final Vector3f X = new Vector3f(1, 0, 0), Y = new Vector3f(0, 1, 0), Z = new Vector3f(0, 0, 1);
    private static final int FULL = 0xF000F0;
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

    private static Vector3f at(float x, float y, float z) {
        return new Vector3f(x, y, z);
    }

    // ---------------------------------------------------------------- small things

    /** Frost left on the ground: a great flake laid flat, {@code half} from its middle to its points. */
    static void ferns(PoseStack ps, MultiBufferSource b, float x, float y, float z, float half, int turn, float k) {
        if (half > .05f && k > .02f) {
            Blocky.ground(veil(b, FERN), ps.last(), x, y + .02f, z, half, turn, FULL, seen(SNOW, k));
        }
    }

    /** One snowflake of silver thread, flat in the plane of {@code a} and {@code c}, {@code half} to its points; {@code kind}: which of its three designs. */
    static void flake(PoseStack ps, MultiBufferSource b, Vector3f at, Vector3f a, Vector3f c, float half, int kind, int argb) {
        Blocky.card(veil(b, FLAKES[Math.floorMod(kind, 3)]), ps.last(), at.x, at.y, at.z, a, c, half, half, FULL, argb);
    }

    /** Snow in the air: {@code n} flakes in a column {@code r} round and {@code h} high, going up or down by {@code pace}, each turning as it goes. */
    static void snow(PoseStack ps, MultiBufferSource b, float r, float h, int n, float pace, float age, int seed, int light) {
        VertexConsumer c = solid(b, MOTE);
        for (int i = 0; i < n; i++) {
            float t = ((hash(seed + i) + age * pace * (.6f + .8f * hash(seed + i * 3))) % 1 + 1) % 1, a = hash(seed + i * 5) * Mth.TWO_PI + age * .01f, d = Mth.sqrt(hash(seed + i * 7)) * r;
            float s = (.045f + .06f * hash(seed + i * 11)) * Math.min(1, Math.min(t, 1 - t) * 10), w = age * .05f * (hash(i) - .5f) * 3 + i, q = age * .04f * (hash(i * 5) - .5f) + i * 2;
            Vector3f u = at(cos(w), 0, sin(w)), v = at(-sin(w) * sin(q), cos(q), cos(w) * sin(q));
            Blocky.card(c, ps.last(), cos(a) * d + .3f * sin(age * .05f + i), t * h, sin(a) * d, u, v, s, s, light, i % 9 == 0 ? LILAC : i % 3 == 0 ? PALE : SNOW);
        }
    }

    /** A crystal set in light: a core of sapphire that shines, a shell one sees it through. */
    private static void crystal(MultiBufferSource b, PoseStack.Pose p, Vector3f base, Vector3f tip, float r, float k, int seed, int light) {
        Vector3f way = new Vector3f(tip).sub(base);
        Jewel.gem(solid(b, FACET), p, new Vector3f(way).mul(.06f).add(base), new Vector3f(way).mul(.80f).add(base), r * .52f, .34f, mix(ABYSS, SAPPHIRE, .4f), mix(GLACIER, SNOW, .55f), SNOW, FULL, seed + 9);
        Jewel.gem(veil(b, FACET), p, base, tip, r, .30f, seen(GLACIER, .62f * k), seen(seed % 5 == 0 ? LILAC : PALE, .66f * k), seen(SNOW, .95f * k), light, seed);
    }

    /** The same, small: one cut stone, not two. */
    private static void shard(MultiBufferSource b, PoseStack.Pose p, Vector3f base, Vector3f tip, float r, int seed, int light) {
        Jewel.gem(solid(b, FACET), p, base, tip, r, .36f, mix(SAPPHIRE, GLACIER, .5f + .3f * hash(seed)), seed % 6 == 0 ? LILAC : PALE, SNOW, light, seed);
    }

    /** Crystals grown together out of one place, along {@code up}: one great, {@code n} lesser leaning away from it. */
    private static void druse(MultiBufferSource b, PoseStack.Pose p, Vector3f at, Vector3f up, float size, int n, float k, int seed, int light) {
        if (size < .03f) {
            return;
        }
        Vector3f y = new Vector3f(up).normalize();
        Vector3f[] f = Blocky.frame(y);
        crystal(b, p, new Vector3f(y).mul(-.12f * size).add(at), new Vector3f(y).mul(size).add(new Vector3f(f[0]).mul(.14f * size * (hash(seed) - .5f))).add(at), size * .17f, k, seed, light);
        for (int i = 0; i < n; i++) {
            float a = i * Mth.TWO_PI / n + hash(seed + i) * .9f, lean = .35f + .55f * hash(seed + i * 3), l = size * (.38f + .34f * hash(seed + i * 5)), o = size * (.10f + .08f * hash(seed + i * 7));
            Vector3f out = new Vector3f(f[0]).mul(cos(a)).add(new Vector3f(f[1]).mul(sin(a)));
            Vector3f base = new Vector3f(out).mul(o).add(new Vector3f(y).mul(-.10f * size)).add(at);
            shard(b, p, base, new Vector3f(y).add(new Vector3f(out).mul(lean)).normalize().mul(l).add(base), size * (.075f + .045f * hash(seed + i * 9)), seed + i * 11, light);
        }
    }

    // ---------------------------------------------------------------- the steps of cold

    /** What the cold has done to a body {@code w} wide and {@code h} tall, standing on the origin and turned by {@code yaw}: its breath, flakes about it; stones on its shoulders; cracks of light. */
    public static void cold(PoseStack ps, MultiBufferSource b, int light, float w, float h, float yaw, int tier, float since, float age, int seed) {
        ps.pushPose();
        ps.mulPose(Axis.YP.rotation(-yaw));
        PoseStack.Pose p = ps.last();
        float in = Mth.clamp(since / 6, 0, 1);
        // Its breath, seen
        if (age % 60 <= 34) {
            for (int i = 0; i < 5; i++) {
                float t = (age * .035f + i * .11f) % 1, s = PX * (.7f + 1.6f * t);
                Blocky.puff(b.getBuffer(SpellRenderTypes.veilInOrder(RIME)), p, (hash(i) - .5f) * .2f * t, h * .84f + .15f * t, w * .5f + .1f + .7f * t, s, s * .8f, s, light, seen(SNOW, .5f * (1 - t)), i);
            }
        }
        for (int i = 0; i < 2 + tier; i++) {
            float a = age * .035f + i * Mth.TWO_PI / (2 + tier), r = w * .5f + .24f + .05f * sin(age * .05f + i), q = age * .03f + i;
            flake(ps, b, at(cos(a) * r, h * (.45f + .32f * hash(seed + i)) + .06f * sin(age * .06f + i * 2), sin(a) * r), at(cos(q), .3f, sin(q)).normalize(), at(-.3f * cos(q), 1, -.3f * sin(q)).normalize(), .085f + .02f * tier, i,
                    seen(SNOW, .9f));
        }
        if (tier >= 2) {
            // Stones grown on their shoulders and down their back
            for (int side = -1; side <= 1; side += 2) {
                druse(b, p, at(side * w * .54f, h * .765f, -.02f), at(side * .55f, 1, -.15f), .24f * in * (tier == 3 ? 1.35f : 1), 4, 1, seed + side * 7, light);
            }
            for (int i = 0; i < 7; i++) {
                float a = -.9f + 1.8f * hash(seed + i), up = .30f + .42f * hash(seed + i * 3), l = (.07f + .09f * hash(seed + i * 5)) * in;
                Vector3f on = at(sin(a) * w * .42f, h * up, -cos(a) * w * .28f);
                shard(b, p, on, at(sin(a) * l * .8f, l * .9f, -cos(a) * l).add(on), .028f, seed + i * 13, light);
            }
        }
        if (tier >= 3) {
            // Brittle: light in its cracks, a crown of six on its brow
            float beat = (.80f + .20f * sin(age * .35f)) * in;
            VertexConsumer c = veil(b, CRACK);
            Blocky.box(c, p, 0, h * .56f, 0, w * .47f, h * .20f, w * .27f, FULL, seen(SNOW, beat), seed);
            Blocky.box(c, p, 0, h * .20f, 0, w * .46f, h * .19f, w * .25f, FULL, seen(SNOW, beat), seed + 2);
            Blocky.box(c, p, 0, h * .885f, 0, w * .44f, h * .13f, w * .44f, FULL, seen(SNOW, beat), seed + 4);
            for (int i = 0; i < 6; i++) {
                float a = i * Mth.TWO_PI / 6 + .5f, r = w * .44f;
                shard(b, p, at(cos(a) * r, h * 1.0f, sin(a) * r), at(cos(a) * r * 1.22f, h * 1.0f + (i % 2 == 0 ? .20f : .13f) * in, sin(a) * r * 1.22f), .034f, seed + i, light);
            }
        }
        ps.popPose();
    }

    // ---------------------------------------------------------------- Heat Debt

    private static final int COAL = 0xFFD8402C, FLAME = 0xFFFF8A4A, GOLD = 0xFFFFD58C, HEARTH = 0xFFFFF6D8;

    /** The warmth drawn from {@code from} to {@code to}: two threads of light plaited, a flame's colour where it leaves, white gold where it comes in; {@code k} strong. */
    public static void debt(PoseStack ps, MultiBufferSource b, Vector3f from, Vector3f to, float k, float age, int seed) {
        Vector3f way = new Vector3f(to).sub(from);
        float len = Math.max(.1f, way.length());
        Vector3f[] f = Blocky.frame(new Vector3f(way).normalize());
        VertexConsumer c = solid(b, FACET);
        int n = Mth.clamp((int) (len * 5), 8, 60);
        for (int s = 0; s < 2; s++) {
            Vector3f last = null;
            for (int i = 0; i <= n; i++) {
                float t = i / (float) n, a = t * len * 1.5f - age * .22f + s * Mth.PI, w = (.13f + .04f * sin(age * .1f + t * 9)) * sin(t * Mth.PI);
                Vector3f q = new Vector3f(way).mul(t).add(from).add(new Vector3f(f[0]).mul(cos(a) * w)).add(new Vector3f(f[1]).mul(sin(a) * w));
                if (last != null) {
                    float run = .55f + .45f * sin(t * 14 - age * .8f);
                    Jewel.blade(c, ps.last(), last, q, f[0], .022f * k * (.6f + .7f * run), .022f * k * (.6f + .7f * run), .9f, mix(COAL, GOLD, t * .8f + .3f * run), mix(COAL, GOLD, t * .8f + .3f * run), FULL);
                }
                last = q;
            }
        }
        for (int i = 0; i < 9; i++) {
            // Sparks carried along it, and snow falling from where it has left
            float t = (i / 9f + age * .03f) % 1, a = i * 2.4f + age * .1f;
            Vector3f q = new Vector3f(way).mul(t).add(from).add(f[0].x * cos(a) * .22f, f[0].y * cos(a) * .22f, f[0].z * cos(a) * .22f).add(f[1].x * sin(a) * .22f, f[1].y * sin(a) * .22f, f[1].z * sin(a) * .22f);
            float s = PX * .5f * k * sin(t * Mth.PI);
            Blocky.box(solid(b, WHITE), ps.last(), q.x, q.y, q.z, s, s, s, FULL, i % 2 == 0 ? GOLD : FLAME, i);
        }
        for (int i = 0; i < 4; i++) {
            float a = age * .06f + i * 1.57f, r = .42f;
            flake(ps, b, at(from.x + cos(a) * r, from.y + .3f * sin(age * .05f + i), from.z + sin(a) * r), at(cos(a), 0, sin(a)), Y, .10f * k, i, seen(SNOW, .9f));
        }
    }

    /** The ember, {@code heat} (0 to 1) of it, its middle at the origin: a stone of fire set in a ring of frost. */
    public static void ember(PoseStack ps, MultiBufferSource b, float heat, float age) {
        ps.pushPose();
        ps.mulPose(Axis.YP.rotation(age * .07f));
        float s = .07f + .11f * heat, beat = 1 + .08f * sin(age * .4f);
        VertexConsumer c = solid(b, FACET);
        PoseStack.Pose p = ps.last();
        Jewel.gem(c, p, at(0, -.02f * s, 0), at(0, s * 1.55f * beat, 0), s * .80f, .55f, FLAME, GOLD, HEARTH, FULL, 3);
        Jewel.gem(c, p, at(0, .02f * s, 0), at(0, -s * 1.35f * beat, 0), s * .80f, .60f, FLAME, COAL, GOLD, FULL, 3);
        ps.mulPose(Axis.YP.rotation(-age * .15f));
        ps.mulPose(Axis.ZP.rotation(.35f));
        p = ps.last();
        // Its setting: a hoop of silver, six claws
        float r = s * 1.75f;
        for (int i = 0; i < 6; i++) {
            float a = i * Mth.TWO_PI / 6, e = a + Mth.TWO_PI / 6;
            Jewel.blade(solid(b, SILVER), p, at(cos(a) * r, 0, sin(a) * r), at(cos(e) * r, 0, sin(e) * r), Y, s * .13f, s * .13f, .5f, SNOW, SNOW, FULL);
            shard(b, p, at(cos(a) * r, 0, sin(a) * r), at(cos(a) * r * 1.35f, 0, sin(a) * r * 1.35f), s * .13f, i, FULL);
            shard(b, p, at(cos(a) * r * .98f, 0, sin(a) * r * .98f), at(cos(a) * s * .74f, (i % 2 == 0 ? .3f : -.3f) * s, sin(a) * s * .74f), s * .08f, i + 7, FULL);
        }
        ps.popPose();
        for (int i = 0; i < 6; i++) {
            float t = (age * .05f + i / 6f) % 1, a = i * 2.4f + t * 2, h = PX * .55f * (1 - t) * (.5f + heat);
            Blocky.box(solid(b, WHITE), ps.last(), cos(a) * s * 1.1f, s * .9f + t * .40f, sin(a) * s * 1.1f, h, h, h, FULL, t < .4f ? GOLD : FLAME, i);
        }
    }

    // ---------------------------------------------------------------- Hexagonal Seed

    /**
     * The seed, a jewel in the plane of x and y looking to -Z, its middle on the origin, {@code r} to its points: {@code facets} of its six petals grown, the last since {@code since} ticks. Whole, it
     * is a flower, and a snowflake of silver turns behind it.
     */
    public static void seed(PoseStack ps, MultiBufferSource b, int light, float r, int facets, float since, float k, float age) {
        if (k <= .02f) {
            return;
        }
        boolean whole = facets >= 6;
        float open = whole ? Mth.clamp(since / 10, 0, 1) : 0, beat = 1 + (whole ? .05f * sin(age * .25f) : 0);
        ps.pushPose();
        ps.scale(k * beat, k * beat, k * beat);
        ps.pushPose();
        ps.mulPose(Axis.ZP.rotation(age * .02f));
        flake(ps, b, at(0, 0, .05f), X, Y, r * (.75f + .10f * facets) * (1 + .25f * open), whole ? 1 : 2, seen(SNOW, .55f + .4f * open));
        ps.popPose();
        ps.mulPose(Axis.ZP.rotation(.12f * sin(age * .03f)));
        PoseStack.Pose p = ps.last();
        for (int i = 0; i < 6; i++) {
            float a = i * Mth.TWO_PI / 6 + Mth.HALF_PI, t = i < facets ? i == facets - 1 ? Mth.clamp(since / 7, 0, 1) : 1 : 0;
            Vector3f out = at(cos(a), sin(a), 0);
            t = t * t * (3 - 2 * t);
            float l = r * Mth.lerp(t, .26f, .98f);
            // A petal, cut like a stone, lifting off the back as it opens
            Vector3f base = new Vector3f(out).mul(r * .10f).add(0, 0, -.02f), tip = new Vector3f(out).mul(l).add(0, 0, -r * (.10f + .28f * open) * t);
            if (t > .02f) {
                crystal(b, p, base, tip, r * .155f * (.5f + .5f * t), 1, 40 + i, FULL);
            } else {
                shard(b, p, base, tip, r * .07f, 40 + i, light);
            }
            if (open > 0) {
                float e = a + Mth.TWO_PI / 12;
                Vector3f in = at(cos(e), sin(e), 0);
                shard(b, p, new Vector3f(in).mul(r * .08f).add(0, 0, -.05f), new Vector3f(in).mul(r * .56f * open).add(0, 0, -r * .42f * open), r * .085f, 60 + i, FULL);
            }
        }
        // Its heart, brighter with each
        Jewel.gem(solid(b, FACET), p, at(0, 0, .02f), at(0, 0, -r * (.22f + .035f * facets)), r * .16f, .7f, mix(SAPPHIRE, SNOW, facets / 6f), SNOW, SNOW, FULL, 5);
        ps.popPose();
    }

    /** A needle of it, or a splinter coming back ({@code home}): {@code t} (0 to 1) of its way along a bow from {@code a} to {@code e}. */
    public static void needle(PoseStack ps, MultiBufferSource b, Vector3f a, Vector3f e, float bow, float t, boolean home, int seed) {
        if (t <= 0 || t >= 1) {
            return;
        }
        Vector3f way = new Vector3f(e).sub(a);
        Vector3f[] f = Blocky.frame(new Vector3f(way).normalize());
        float turn = seed * 2.4f;
        Vector3f off = new Vector3f(f[0]).mul(cos(turn)).add(new Vector3f(f[1]).mul(sin(turn))).mul(bow);
        Vector3f last = null;
        for (int i = 0; i <= 5; i++) {
            float u = Math.max(0, t - (5 - i) * .045f);
            Vector3f q = new Vector3f(way).mul(u).add(new Vector3f(off).mul(sin(u * Mth.PI))).add(a);
            if (last != null) {
                Jewel.blade(veil(b, WHITE), ps.last(), last, q, f[0], .012f * i, .012f * (i + 1), 1, seen(home ? LILAC : AQUA, .13f * i), seen(home ? LILAC : AQUA, .13f * (i + 1)), FULL);
            }
            if (i == 5 && last != null && q.distance(last) > .001f) {
                Vector3f on = new Vector3f(q).sub(last).normalize();
                shard(b, ps.last(), new Vector3f(on).mul(-.22f).add(q), new Vector3f(on).mul(home ? .10f : .26f).add(q), home ? .05f : .06f, seed, FULL);
            }
            last = q;
        }
    }

    /** What those who sowed it see through walls: six cells round a hexagon, one lit for each facet. In the plane of x and y. */
    public static void mark(PoseStack ps, VertexConsumer c, float r, int facets, float k, float age) {
        PoseStack.Pose p = ps.last();
        for (int i = 0; i < 6; i++) {
            float a = i * Mth.TWO_PI / 6 + Mth.TWO_PI / 12 + Mth.TWO_PI / 6, e = a + Mth.TWO_PI / 6;
            boolean lit = i < facets;
            Vector3f u = at(cos(a), sin(a), 0), v = at(cos(e), sin(e), 0), from = at(0, 0, 1);
            int in = seen(lit ? facets >= 6 ? LILAC : AQUA : GLACIER, (lit ? .75f + .2f * sin(age * .2f) : .16f) * k), rim = seen(SNOW, .85f * k);
            Vector3f u0 = Jewel.way(u, v, .06f).mul(r * .34f), v0 = Jewel.way(v, u, .06f).mul(r * .34f), u1 = Jewel.way(u, v, .04f).mul(r * .80f), v1 = Jewel.way(v, u, .04f).mul(r * .80f);
            Jewel.quad(c, p, u0, v0, v1, u1, 0, 0, 1, 0, 1, 1, 0, 1, in, in, in, in, from, FULL);
            Jewel.quad(c, p, new Vector3f(u).mul(r * .90f), new Vector3f(v).mul(r * .90f), new Vector3f(v).mul(r), new Vector3f(u).mul(r), 0, 0, 1, 0, 1, 1, 0, 1, rim, rim, rim, rim, from, FULL);
        }
    }

    // ---------------------------------------------------------------- Blue Vault

    /**
     * The vault over the origin, {@code r} wide, {@code hard} (0 to 1): a dome of hexagonal panes set in silver, clear with frost at their edges, then blue as the deep. Light runs from {@code hit},
     * struck {@code since} ticks ago. {@code gone} (0 to 1): how far its panes have flown.
     */
    public static void vault(PoseStack ps, MultiBufferSource b, int light, float r, float shown, float hard, Vector3f hit, float since, float gone, float age, int seed) {
        ferns(ps, b, 0, 0, 0, r * 1.18f * shown, 0, .95f * (1 - gone));
        PoseStack.Pose p = ps.last();
        Jewel.Dome dome = Jewel.dome(3);
        VertexConsumer glass = veil(b, PANE), lead = solid(b, SILVER), ice = veil(b, GLACIER_TEX);
        Vector3f n = hit.lengthSquared() < 1.0E-4f ? new Vector3f(Y) : new Vector3f(hit).normalize(), none = at(0, 0, 0);
        int tone = mix(SNOW, 0xFF4E92EE, hard), deep = mix(PALE, SAPPHIRE, hard);
        for (int i = 0; i < dome.panes().size(); i++) {
            Vector3f m = dome.middles().get(i);
            Vector3f[] pane = dome.panes().get(i);
            // Set from the ground to the crown; the crown last
            float in = Mth.clamp(shown * 1.5f - m.y * .5f, 0, 1) * (1 - gone);
            if (in <= .02f) {
                continue;
            }
            float lit = since < 14 ? Mth.clamp(1 - Math.abs((float) Math.acos(Mth.clamp(m.dot(n), -1, 1)) - since * .16f) * 3.4f, 0, 1) * (1 - since / 14) : 0;
            Vector3f[] f = Blocky.frame(m);
            Vector3f c = new Vector3f(m).mul(r * (1.012f + gone * (.5f + .9f * hash(seed + i)))).sub(0, 4 * gone * gone, 0);
            float wild = gone * (2 + 6 * hash(seed + i * 3)), cw = cos(wild), sw = sin(wild);
            int col = seen(mix(tone, SNOW, lit), Math.min(1, (.55f + .35f * hard + .5f * lit) * in)), body = seen(mix(deep, SNOW, lit * .8f), (.10f + .46f * hard + .35f * lit) * in);
            Vector3f[] q = new Vector3f[pane.length];
            float[] us = new float[pane.length], vs = new float[pane.length];
            for (int j = 0; j < pane.length; j++) {
                Vector3f o = new Vector3f(pane[j]).sub(m);
                float x = o.dot(f[0]) * r * in * .985f, y = o.dot(f[1]) * r * in * .985f, h = o.dot(m) * r;
                q[j] = new Vector3f(f[0]).mul(x * cw).add(new Vector3f(f[1]).mul(y)).add(new Vector3f(m).mul(h + x * sw)).add(c);
                float a = (float) Mth.atan2(o.dot(f[1]), o.dot(f[0]));
                a = j * Mth.TWO_PI / pane.length + (a > 9 ? 0 : 0);
                us[j] = .5f + .485f * cos(a + Mth.TWO_PI / 12);
                vs[j] = .5f + .485f * sin(a + Mth.TWO_PI / 12);
            }
            Vector3f peak = new Vector3f(m).mul(.075f * in).add(c);
            for (int j = 0; j < pane.length; j++) {
                int e = (j + 1) % pane.length;
                Jewel.quad(glass, p, q[j], q[e], peak, peak, us[j], vs[j], us[e], vs[e], .5f, .5f, .5f, .5f, col, col, col, col, none, light);
                Jewel.quad(ice, p, q[j], q[e], peak, peak, q[j].x * .5f + q[j].z * .3f, q[j].y * .5f, q[e].x * .5f + q[e].z * .3f, q[e].y * .5f, peak.x * .5f + peak.z * .3f, peak.y * .5f, peak.x * .5f + peak.z * .3f, peak.y * .5f, body,
                        body, body, body, none, light);
            }
        }
        if (gone > 0) {
            return;
        }
        // Its leads: silver, a stone at each knot
        int band = mix(SNOW, 0xFFB4D6FF, hard);
        for (int i = 0; i < dome.leads().size(); i++) {
            Vector3f[] l = dome.leads().get(i);
            float in = Mth.clamp((shown * 1.5f - Math.max(l[0].y, l[1].y) * .5f) * 2 - .6f, 0, 1);
            if (in <= 0) {
                continue;
            }
            Vector3f a = new Vector3f(l[0]).mul(r * 1.015f), e = new Vector3f(l[1]).mul(r * 1.015f);
            Vector3f out = new Vector3f(a).add(e).normalize(), side = new Vector3f(out).cross(new Vector3f(e).sub(a)).normalize();
            Jewel.blade(lead, p, a, Jewel.way(a, e, in), side, .062f, .062f, .8f, band, band, light);
            if (i % 2 == 0) {
                Vector3f k = new Vector3f(l[0]).normalize();
                shard(b, p, new Vector3f(a).sub(new Vector3f(k).mul(.05f)), new Vector3f(k).mul(.17f * in).add(a), .065f, i, light);
            }
        }
        // Its foot: stones grown all round
        for (int k = 0; k < 18; k++) {
            float a = k * Mth.TWO_PI / 18 + .12f * hash(seed + k), big = k % 3 == 0 ? .95f : .42f + .25f * hash(seed + k * 3);
            druse(b, p, at(cos(a) * (r + .10f), -.05f, sin(a) * (r + .10f)), at(cos(a) * .55f, 1, sin(a) * .55f), big * shown * (1 + .3f * hard), k % 3 == 0 ? 4 : 2, 1, seed + k * 5, light);
        }
        // Its crown
        float up = Mth.clamp(shown * 3 - 2, 0, 1);
        ps.pushPose();
        ps.translate(0, r * 1.03f + .55f * up, 0);
        ps.mulPose(Axis.YP.rotation(age * .012f));
        ps.mulPose(Axis.XP.rotation(Mth.HALF_PI));
        flake(ps, b, none, X, Y, 1.15f * up, 1, seen(SNOW, .95f));
        ps.popPose();
        crystal(b, p, at(0, r * 1.0f, 0), at(0, r * 1.0f + 1.05f * up, 0), .15f, 1, seed, light);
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
        snow(ps, b, r, 5, 170, .006f, age, seed, light);
        // Dust of diamond: here and there one of its plates turns, and catches the light
        for (int i = 0; i < 26; i++) {
            float a = hash(seed + i * 13) * Mth.TWO_PI, d = Mth.sqrt(hash(seed + i * 17)) * r * .9f, t = Mth.clamp(sin(age * .09f + i * 2.3f) * 3 - 1.8f, 0, 1) * k;
            if (t > .02f) {
                float w = age * .06f + i;
                flake(ps, b, at(cos(a) * d, .5f + 3.4f * hash(seed + i * 19), sin(a) * d), at(cos(w), 0, sin(w)), Y, .20f * t, i, seen(i % 4 == 0 ? LILAC : SNOW, t));
            }
        }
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

    /** One place along the wave: its middle, the way across, its up; how wide it is and how high its lips curl; how much of it is there. */
    private record Rib(Vector3f at, Vector3f side, Vector3f up, float wide, float lip, float in) {
        Vector3f on(float s, float u) {
            return new Vector3f(at).add(new Vector3f(side).mul(s)).add(new Vector3f(up).mul(u));
        }

        /** Its outline, from one lip over its back to the other, then under it: thirteen points. */
        Vector3f[] outline(float swell) {
            float w = wide, l = lip;
            return new Vector3f[]{on(w + .62f * l, .20f * l), on(w + .40f * l, .58f * l), on(w + .02f, .40f * l), on(w - .36f, .05f), on(w * .42f, 0), on(-w * .42f, 0), on(-w + .36f, .05f), on(-w - .02f, .40f * l),
                    on(-w - .40f * l, .58f * l), on(-w - .62f * l, .20f * l), on(-w * .90f, -.40f), on(-w * .55f, -.95f * swell), on(w * .55f, -.95f * swell), on(w * .90f, -.40f)};
        }
    }

    private static final int[] WAVE = {SNOW, SNOW, PALE, AQUA, GLACIER, GLACIER, AQUA, PALE, SNOW, SNOW, GLACIER, SAPPHIRE, SAPPHIRE, GLACIER};
    private static final float[] ACROSS = {0, .25f, .55f, .85f, 1.6f, 2.5f, 3.1f, 3.4f, 3.7f, 3.95f, 4.4f, 5.0f, 5.9f, 6.4f};

    /**
     * The great wave, stopped, along {@code path} (x, y, z, when it is there, when it is gone): one sheet of old ice, sapphire beneath and pale on its back, its two lips curling over in claws of foam;
     * at its end it rears and turns on itself. Melting in its last ticks.
     */
    public static void tide(PoseStack ps, MultiBufferSource b, int light, float[][] path, float wide, float age, float melt, int seed) {
        int n = path.length;
        if (n < 2) {
            return;
        }
        PoseStack.Pose p = ps.last();
        java.util.ArrayList<Rib> ribs = new java.util.ArrayList<>();
        Vector3f on = at(0, 0, 1);
        for (int i = 0; i < n; i++) {
            float[] q = path[i], a = path[Math.max(0, i - 1)], e = path[Math.min(n - 1, i + 1)];
            float dx = e[0] - a[0], dz = e[2] - a[2], l = Mth.sqrt(dx * dx + dz * dz), u = i / (n - 1f), in = Mth.clamp((age - q[3] + 1.5f) / 3, 0, 1) * melt;
            if (l > .001f) {
                on = at(dx / l, 0, dz / l);
            }
            float lip = (.45f + .16f * sin(i * .55f) + .55f * u * u) * Mth.clamp(i / 3f, 0, 1);
            ribs.add(new Rib(at(q[0], q[1] - (1 - in) * 1.3f, q[2]), at(-on.z, 0, on.x), new Vector3f(Y), wide * Mth.clamp(.55f + i * .2f, 0, 1) * (.4f + .6f * in), lip * in, in));
        }
        // It rears: the way it was going turns up, and back over itself
        Rib last = ribs.get(n - 1);
        Vector3f at = new Vector3f(last.at());
        float end = path[n - 1][3];
        for (int i = 1; i <= 11; i++) {
            float a = i * .33f, in = Mth.clamp((age - end - i * .35f + 1.5f) / 3, 0, 1) * melt, s = .58f - .016f * i;
            at = new Vector3f(on).mul(cos(a) * s).add(0, sin(a) * s * 1.15f, 0).add(at);
            Vector3f up = new Vector3f(on).mul(-sin(a)).add(0, cos(a), 0);
            ribs.add(new Rib(new Vector3f(at), last.side(), up, wide * (1 - .045f * i) * (.4f + .6f * in), (1 - .05f * i) * in, in));
        }
        VertexConsumer c = solid(b, GLACIER_TEX);
        for (int i = 1; i < ribs.size(); i++) {
            Rib r0 = ribs.get(i - 1), r1 = ribs.get(i);
            float in = Math.min(r0.in(), r1.in());
            if (in <= .02f) {
                continue;
            }
            boolean rears = i >= n;
            float s0 = (.75f + .25f * sin((i - 1) * .5f)) * (rears ? .55f : 1), s1 = (.75f + .25f * sin(i * .5f)) * (rears ? .55f : 1), u0 = (i - 1) * .25f, u1 = i * .25f;
            Vector3f[] o0 = r0.outline(s0), o1 = r1.outline(s1);
            for (int j = 0; j < o0.length; j++) {
                int k = (j + 1) % o0.length;
                float v0 = ACROSS[j] * .5f, v1 = (k == 0 ? 6.8f : ACROSS[k]) * .5f;
                Jewel.skin(c, p, o0[j], o0[k], o1[k], o1[j], u0, u1, v0, v1, WAVE[j], WAVE[k], light);
            }
            // The long lines of its flank, as one draws a wave
            VertexConsumer line = solid(b, FACET);
            for (int side = -1; side <= 1; side += 2) {
                for (int m = 0; m < 3; m++) {
                    float w = .97f - .15f * m, d = -.30f - .26f * m;
                    Jewel.blade(line, p, r0.on(side * r0.wide() * w, d * s0 - .04f), r1.on(side * r1.wide() * w, d * s1 - .04f), new Vector3f(Y), .030f - .006f * m, .030f - .006f * m, .4f, m == 0 ? SNOW : AQUA, m == 0 ? SNOW : AQUA, light);
                }
                // Its claws: foam reaching over the edge
                int h = seed + i * 7 + side * 3;
                float l = r1.lip();
                int claws = rears ? 2 : hash(h) < .82f ? 1 : 0;
                for (int m = 0; m < claws; m++) {
                    float size = (.55f + .6f * hash(h + 1 + m)) * l;
                    Vector3f root = r1.on(side * (r1.wide() + .36f * l), .50f * l), bend = r1.on(side * (r1.wide() + .36f * l + .30f * size), .50f * l + .10f * size), tip = r1.on(side * (r1.wide() + .36f * l + .52f * size), .50f * l - .22f * size);
                    float along = (hash(h + 4 + m) - .5f) * .5f;
                    bend.add(new Vector3f(on).mul(along * .5f));
                    tip.add(new Vector3f(on).mul(along));
                    Jewel.blade(solid(b, RIME), p, root, bend, new Vector3f(on), .085f * size + .02f, .065f * size + .01f, .8f, PALE, SNOW, light);
                    shard(b, p, bend, tip, .06f * size + .008f, h, light);
                }
            }
            if (i % 2 == 0 && !rears) {
                // Drops of it, stopped in the air beside
                int h = seed + i * 13;
                float side = i % 4 == 0 ? 1 : -1, s = .05f + .05f * hash(h);
                Vector3f q = r1.on(side * (r1.wide() + .5f + .7f * hash(h + 1)), .4f + .8f * hash(h + 2));
                shard(b, p, new Vector3f(q).sub(0, s, 0), new Vector3f(q).add(0, s * 1.4f * in, 0), s * .7f, h, light);
            }
        }
        // The lip of the breaker, all claws
        Rib top = ribs.get(ribs.size() - 1), under = ribs.get(ribs.size() - 2);
        if (top.in() > .05f) {
            Vector3f go = new Vector3f(top.at()).sub(under.at()).normalize();
            for (int k = -5; k <= 5; k++) {
                int h = seed + 300 + k * 7;
                float l = (.55f + .55f * hash(h)) * top.in();
                Vector3f root = top.on(k / 5f * top.wide() * 1.05f, .02f), bend = new Vector3f(go).mul(l * .5f).add(root), tip = new Vector3f(go).mul(l * .75f).add(bend).sub(0, l * .35f, 0).add(new Vector3f(top.side()).mul((hash(h + 1) - .5f) * .3f));
                Jewel.blade(solid(b, RIME), p, root, bend, top.side(), .17f, .11f, .7f, PALE, SNOW, light);
                shard(b, p, bend, tip, .09f, h, light);
            }
        }
        ferns(ps, b, path[0][0], .0f, path[0][2], 1.9f, 0, .95f * melt);
    }

    /** The road under a skater, along {@code path} (x, y, z, when it is there, when it is gone): plates of six that fly together before them and let go behind; a curtain of light along its youngest reach. */
    public static void road(PoseStack ps, MultiBufferSource b, int light, float[][] path, float wide, float age, int seed) {
        PoseStack.Pose p = ps.last();
        int n = path.length;
        Vector3f[] sides = new Vector3f[n];
        for (int i = 0; i < n; i++) {
            float[] a = path[Math.max(0, i - 1)], e = path[Math.min(n - 1, i + 1)];
            float dx = e[0] - a[0], dz = e[2] - a[2], l = Math.max(.001f, Mth.sqrt(dx * dx + dz * dz));
            sides[i] = at(-dz / l, 0, dx / l);
        }
        float r = wide / 3.15f;
        for (int i = 0; i < n; i++) {
            float[] q = path[i];
            float in = Mth.clamp((age - q[3] + 2) / 5, 0, 1), out = Mth.clamp((q[4] - age) / 16, 0, 1);
            if (in <= .01f || out <= .01f) {
                continue;
            }
            Vector3f s = sides[i], on = new Vector3f(s).cross(Y);
            int many = i % 2 == 0 ? 4 : 3;
            for (int k = 0; k < many; k++) {
                int h = seed + i * 5 + k;
                // Each comes from below, turning, a little after the one beside it; and falls so
                float t = Mth.clamp(in * 1.6f - .6f * hash(h), 0, 1), f = Mth.clamp(out * 1.7f - .7f * hash(h + 1), 0, 1), z = t * f, o = (k - (many - 1) / 2f) * 1.732f * r, turn = (1 - z) * (hash(h + 2) - .5f) * 3;
                if (z <= .02f) {
                    continue;
                }
                float edge = Math.abs(o) / wide, drop = (1 - t) * .7f + (1 - f) * (1 - f) * 2.4f;
                Vector3f x = new Vector3f(on).mul(cos(turn)).add(0, sin(turn), 0), zz = new Vector3f(s);
                int top = mix(hash(h + 3) < .10f ? LILAC : SNOW, mix(AQUA, GLACIER, hash(h + 4)), .85f - .6f * edge);
                Jewel.plate(solid(b, GLACIER_TEX), p, at(q[0] + s.x * o, q[1] - drop, q[2] + s.z * o), x, zz, r * .985f * (.35f + .65f * z), .11f + .05f * hash(h + 5), top, SNOW, SAPPHIRE, light, h);
                if (edge > .5f && hash(h + 6) < .5f) {
                    // Icicles under its edges
                    Vector3f root = at(q[0] + s.x * o * 1.1f, q[1] - .10f - drop, q[2] + s.z * o * 1.1f);
                    shard(b, p, root, new Vector3f(root).sub(0, (.18f + .34f * hash(h + 7)) * z, 0), .045f, h, light);
                }
            }
            if (i == 0) {
                continue;
            }
            float[] w = path[i - 1];
            float young = Mth.clamp(1 - (age - q[3]) / 40, 0, 1), there = in * out;
            for (int side = -1; side <= 1; side += 2) {
                float o = side * (wide + .06f);
                Vector3f a = at(w[0] + sides[i - 1].x * o, w[1] + .03f, w[2] + sides[i - 1].z * o), e = at(q[0] + s.x * o, q[1] + .03f, q[2] + s.z * o);
                Jewel.blade(solid(b, SILVER), p, a, Jewel.way(a, e, there), new Vector3f(Y), .055f * there, .055f * there, .6f, SNOW, SNOW, light);
                if (young > 0) {
                    float h0 = (.75f + .30f * sin((i - 1) * .5f + age * .08f)) * young, h1 = (.75f + .30f * sin(i * .5f + age * .08f)) * young;
                    int hem = seen(SNOW, .75f * young);
                    Jewel.quad(veil(b, CURTAIN), p, a, e, new Vector3f(e).add(s.x * side * .12f, h1, s.z * side * .12f), new Vector3f(a).add(s.x * side * .12f, h0, s.z * side * .12f), (i - 1) * .11f + age * .002f, 1, i * .11f + age * .002f, 1,
                            i * .11f + age * .002f, 0, (i - 1) * .11f + age * .002f, 0, hem, hem, hem, hem, at(q[0], q[1], q[2]), FULL);
                }
            }
        }
    }

    // ---------------------------------------------------------------- Intimate Rime

    /** Two crescents of frost under someone's soles, turned by {@code yaw}, and the lines their feet have drawn behind them ({@code trail}: x, y, z from here). */
    public static void soles(PoseStack ps, MultiBufferSource b, int light, float yaw, float k, List<float[]> trail, float age, int seed) {
        PoseStack.Pose p = ps.last();
        VertexConsumer c = solid(b, SILVER);
        for (int i = 1; i < trail.size(); i++) {
            float[] a = trail.get(i - 1), e = trail.get(i);
            float dx = e[0] - a[0], dz = e[2] - a[2], l = Mth.sqrt(dx * dx + dz * dz), t = i / (float) trail.size();
            if (l < .02f || l > 2) {
                continue;
            }
            for (int side = -1; side <= 1; side += 2) {
                Vector3f o = at(-dz / l * .14f * side, .018f, dx / l * .14f * side), s = at(-dz / l, 0, dx / l);
                Jewel.blade(c, p, at(a[0], a[1], a[2]).add(o), at(e[0], e[1], e[2]).add(o), s, .05f * k * t, .05f * k * t, .12f, i % 7 == 0 ? LILAC : SNOW, SNOW, light);
            }
            if (i % 5 == 0) {
                flake(ps, b, at(e[0], e[1] + .022f, e[2]), X, Z, .26f * k * t, i / 5, seen(SNOW, .8f * t));
            }
        }
        ferns(ps, b, 0, 0, 0, .95f * k, 0, .9f * k);
        ps.pushPose();
        ps.mulPose(Axis.YP.rotation(-yaw));
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 9; i++) {
                float a = -1.9f + i * 3.8f / 8, big = 1 - .12f * Math.abs(i - 4);
                Vector3f on = at(side * .15f + sin(a) * .13f, 0, .02f + cos(a) * .20f);
                shard(b, ps.last(), on, at(sin(a) * .08f * side * side, .10f * big * k, cos(a) * .09f).add(on), .035f * big * k, seed + i + side, light);
            }
        }
        ps.popPose();
    }

    // ---------------------------------------------------------------- Supercooling

    /** Air too cold to be air, {@code r} wide: next to nothing: glints that come and go, and at its edge six threads of silver. */
    public static void clear(PoseStack ps, MultiBufferSource b, float r, float k, float age, int seed) {
        for (int i = 0; i < 40; i++) {
            float a = hash(seed + i) * Mth.TWO_PI, d = Mth.sqrt(hash(seed + i * 3)) * r, t = Mth.clamp(sin(age * .12f + i * 1.9f) * 3 - 2, 0, 1) * k, w = age * .04f + i;
            if (t > .02f) {
                flake(ps, b, at(cos(a) * d, .15f + 2.4f * hash(seed + i * 5), sin(a) * d), at(cos(w), 0, sin(w)), Y, .13f * t, i, seen(i % 4 == 0 ? LILAC : SNOW, .9f * t));
            }
        }
        for (int i = 0; i < 6; i++) {
            float a = i * Mth.TWO_PI / 6, e = a + Mth.TWO_PI / 6;
            Vector3f u = at(cos(a) * r, .02f, sin(a) * r), v = at(cos(e) * r, .02f, sin(e) * r);
            Jewel.blade(veil(b, WHITE), ps.last(), Jewel.way(u, v, .5f - .47f * k), Jewel.way(u, v, .5f + .47f * k), new Vector3f(u).normalize(), .014f, .014f, .3f, seen(PALE, .55f * k), seen(PALE, .55f * k), FULL);
            flake(ps, b, u, X, Z, .34f * k, 2, seen(SNOW, .6f * k));
        }
    }

    /** The frost running from {@code a} to {@code e}, {@code t} (0 to 1) of its way: stones breaking out one after the other, leaning the way it goes. */
    public static void leap(PoseStack ps, MultiBufferSource b, int light, Vector3f a, Vector3f e, float t, float k, int seed) {
        Vector3f way = new Vector3f(e).sub(a);
        float len = Math.max(.1f, way.length());
        Vector3f on = new Vector3f(way).div(len), side = at(-on.z, 0, on.x);
        int n = Math.max(3, (int) (len * 2.4f));
        for (int i = 0; i <= n * t; i++) {
            float u = i / (float) n, up = Mth.clamp((t - u) * 6, 0, 1) * k;
            Vector3f q = new Vector3f(way).mul(u).add(a).add(new Vector3f(side).mul((i % 2 == 0 ? 1 : -1) * .16f)).sub(0, .05f, 0);
            druse(b, ps.last(), q, new Vector3f(on).mul(.75f).add(new Vector3f(side).mul((i % 2 == 0 ? 1 : -1) * .35f)).add(0, 1, 0), (.42f + .40f * hash(seed + i * 7)) * up, 3, 1, seed + i * 3, light);
        }
        ferns(ps, b, a.x + way.x * .5f, Math.min(a.y, e.y), a.z + way.z * .5f, len * .5f * t + .4f, 0, k);
    }

    /** One great crystal grown round a body {@code w} wide and {@code h} tall, with others at its foot. */
    public static void taken(PoseStack ps, MultiBufferSource b, int light, float w, float h, float k, int seed) {
        PoseStack.Pose p = ps.last();
        float r = w * .74f + .20f;
        ferns(ps, b, 0, 0, 0, (r + 1.2f) * k, 0, k);
        Jewel.gem(veil(b, FACET), p, at(0, -.10f, 0), at(0, h * 1.42f * k, 0), r, .26f, seen(SAPPHIRE, .58f), seen(PALE, .42f), seen(SNOW, .96f), light, seed);
        Jewel.gem(veil(b, GLACIER_TEX), p, at(0, -.10f, 0), at(0, h * 1.38f * k, 0), r * .97f, .26f, seen(GLACIER, .40f), seen(AQUA, .16f), seen(SNOW, .5f), light, seed);
        for (int i = 0; i < 9; i++) {
            float a = i * Mth.TWO_PI / 9 + hash(seed + i) * .3f, big = (.40f + .55f * hash(seed + i * 3)) * h * .55f * k;
            druse(b, p, at(cos(a) * r * .98f, -.05f, sin(a) * r * .98f), at(cos(a) * .55f, 1, sin(a) * .55f), big, i % 2 == 0 ? 3 : 2, 1, seed + i * 5, light);
        }
        flake(ps, b, at(0, h * 1.42f * k + .30f, 0), X, Z, .55f * k, seed, seen(SNOW, .9f * k));
    }

    // ---------------------------------------------------------------- The Great Silence

    /** How far along an arm each pair of branches leaves it, and how long it is. */
    private static final float[][] BRANCHES = {{.20f, .16f}, {.34f, .30f}, {.50f, .27f}, {.66f, .20f}, {.80f, .12f}, {.91f, .06f}};

    /**
     * The snowflake, flat, its middle on the origin, {@code r} to its points: {@code grown} (0 to 1) of it: blades of ice with a thread of light down them, plates of six where they meet; {@code gone}
     * (0 to 1): how far its pieces have scattered.
     */
    public static void sky(PoseStack ps, MultiBufferSource b, float r, float grown, float gone, float age) {
        float left = 1 - gone;
        if (left <= .02f || grown <= .02f) {
            return;
        }
        VertexConsumer ice = veil(b, FACET), light = solid(b, WHITE);
        Jewel.alight(true);
        int root = seen(PALE, .96f * left), tip = seen(GLACIER, .92f * left);
        for (int k = 0; k < 6; k++) {
            ps.pushPose();
            ps.mulPose(Axis.YP.rotation(k * Mth.TWO_PI / 6));
            ps.translate(gone * r * .25f, -gone * 1.5f * hash(k), 0);
            PoseStack.Pose p = ps.last();
            float l = r * grown;
            Jewel.blade(ice, p, at(0, 0, 0), at(l * .55f, 0, 0), Z, .95f * left, .70f * left, .30f, root, root, FULL);
            Jewel.blade(ice, p, at(l * .55f, 0, 0), at(l, 0, 0), Z, .70f * left, .10f, .30f, root, tip, FULL);
            Jewel.blade(light, p, at(0, 0, 0), at(l * .97f, 0, 0), Y, .34f * left, .06f, .30f, SNOW, AQUA, FULL);
            for (int j = 0; j < BRANCHES.length; j++) {
                float x = r * BRANCHES[j][0], len = r * BRANCHES[j][1] * Mth.clamp(grown * 8 - j - 1.5f, 0, 1);
                if (len < .15f || x > l) {
                    continue;
                }
                float fall = gone * (hash(j * 3 + k) - .5f) * 6;
                for (int side = -1; side <= 1; side += 2) {
                    float a = side * (Mth.TWO_PI / 6 + gone * 2 * hash(j));
                    Vector3f on = at(cos(a), 0, sin(a)), from = at(x, fall, 0), to = new Vector3f(on).mul(len).add(from);
                    Jewel.blade(ice, p, from, to, at(-on.z, 0, on.x), .52f * left, .08f, .32f, root, tip, FULL);
                    Jewel.blade(light, p, from, Jewel.way(from, to, .94f), Y, .20f * left, .03f, .30f, SNOW, AQUA, FULL);
                    for (int m = 1; m < 4 && len > 2.5f; m++) {
                        Vector3f q = Jewel.way(from, to, m * .25f);
                        float w = len * .24f * (1.2f - m * .22f);
                        for (int s2 = -1; s2 <= 1; s2 += 2) {
                            float e = a + s2 * Mth.TWO_PI / 6;
                            Vector3f g = at(cos(e), 0, sin(e));
                            Jewel.blade(ice, p, q, new Vector3f(g).mul(w).add(q), at(-g.z, 0, g.x), .26f * left, .03f, .35f, root, tip, FULL);
                        }
                    }
                }
                Jewel.plate(ice, p, at(x, .16f + fall, 0), Z, X, 1.05f * left * Math.min(1, len), .32f, seen(j % 2 == 0 ? AQUA : LILAC, .95f * left), seen(SNOW, left), seen(GLACIER, left), FULL, j);
            }
            if (grown > .9f) {
                float w = (grown - .9f) * 10 * left;
                Jewel.gem(ice, p, at(l - .6f, 0, 0), at(l + 2.4f * w, 0, 0), .75f * w, .6f, tip, root, seen(SNOW, left), FULL, k);
            }
            // Between two arms, a leaf of clear ice
            float c30 = cos(Mth.TWO_PI / 12), s30 = sin(Mth.TWO_PI / 12), q = r * .19f * grown;
            Jewel.plate(ice, p, at(q * c30, .05f, q * s30), at(c30, 0, s30), at(-s30, 0, c30), r * .075f * grown * left, .25f, seen(PALE, .75f * left), seen(SNOW, left), seen(GLACIER, .9f * left), FULL, k);
            ps.popPose();
        }
        Jewel.plate(ice, ps.last(), at(0, .35f, 0), X, Z, r * .085f * grown * left, .7f, seen(SNOW, left), seen(SNOW, left), seen(AQUA, left), FULL, 3);
        for (int k = 0; k < 6; k++) {
            float a = k * Mth.TWO_PI / 6, e = a + Mth.TWO_PI / 6, q = r * .27f * grown;
            Jewel.blade(solid(b, SILVER), ps.last(), at(cos(a) * q, .1f, sin(a) * q), at(cos(e) * q, .1f, sin(e) * q), Y, .24f * left, .24f * left, .6f, SNOW, SNOW, FULL);
        }
        Jewel.alight(false);
    }

    /** Where it touches the ground, spires break out all over the field, {@code r} wide; {@code k} (0 to 1) of their height. */
    public static void spires(PoseStack ps, MultiBufferSource b, int light, float r, float k, int seed) {
        for (int i = 0; i < 34; i++) {
            float d = r * (.16f + .80f * Mth.sqrt(i / 34f)), a = i * 2.39996f, big = (1.6f + 4.2f * hash(seed + i) * hash(seed + i * 3) + (i % 6 == 0 ? 2.6f : 0)) * k;
            druse(b, ps.last(), at(cos(a) * d, -.1f, sin(a) * d), at(cos(a) * .22f, 1, sin(a) * .22f), big, 5, 1, seed + i * 7, light);
        }
    }

    /** The northern lights it turns under: four curtains hung in the sky, {@code y} up. */
    public static void aurora(PoseStack ps, MultiBufferSource b, float r, float y, float k, float age, int seed) {
        VertexConsumer v = b.getBuffer(SpellRenderTypes.veilInOrder(CURTAIN));
        Jewel.alight(true);
        for (int c = 0; c < 4; c++) {
            Vector3f last = null;
            float tall = 0;
            for (int i = 0; i <= 44; i++) {
                float a = c * 1.7f + i * .068f + age * .0022f * (c % 2 == 0 ? 1 : -1), d = r * (.60f + .12f * c) + 2.6f * sin(i * .35f + age * .02f + c), h = 8 + 3.4f * sin(i * .4f + age * .035f + c * 2), fade = Math.min(1, 1.6f * sin(i / 44f * Mth.PI));
                Vector3f q = at(cos(a) * d, y + 1.2f * sin(i * .3f + c), sin(a) * d);
                if (last != null) {
                    int hue = seen(SNOW, .85f * fade * k);
                    float u0 = (i - 1) * .06f + age * .0012f, u1 = i * .06f + age * .0012f;
                    Jewel.quad(v, ps.last(), last, q, new Vector3f(q).add(0, h, 0), new Vector3f(last).add(0, tall, 0), u0, 1, u1, 1, u1, 0, u0, 0, hue, hue, hue, hue, at(0, y, 0), FULL);
                }
                last = q;
                tall = h;
            }
        }
        Jewel.alight(false);
    }
}
