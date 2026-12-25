package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.List;

/**
 * Wood Magic as Minecraft would build it: square roots and branches in the pixels of a log's bark, moss hanging over their backs, azalea leaves and blossoms, and the
 * life in the wood showing green through its cracks. Everything is drawn here from plain numbers (the renderers only say where and when), one texture after
 * the other: a buffer is not written to again once another has been asked for.
 */
public final class WoodArt {
    private static final ResourceLocation BARK = id("bark"), END = id("log_end"), GRAIN = id("grain"), VINE = id("vine"), LEAF = id("leaf"), BLOSSOM = id("blossom"), LEAVES = id("leaves"),
            BLOOM = id("leaves_bloom"), MOSS = id("moss"), FRINGE = id("moss_fringe"), SOIL = id("soil"), GLADE = id("glade"), SAP = id("sap"), RING = id("ring"), AMBER = id("amber"), GUST = id("gust"),
            WHITE = ArcanesOublies.id("textures/entity/umbra/white.png");
    private static final Vector3f X = new Vector3f(1, 0, 0), Y = new Vector3f(0, 1, 0), Z = new Vector3f(0, 0, 1);
    private static final int FULL = 0xF000F0;
    /** The life in the wood, and thorns. */
    public static final int LIFE = 0xFF8FE04A, THORN = 0xFF9A5A3C;
    private static final float PX = Blocky.PX;

    private WoodArt() {}

    private static ResourceLocation id(String name) {
        return ArcanesOublies.id("textures/entity/wood/" + name + ".png");
    }

    static VertexConsumer solid(MultiBufferSource b, ResourceLocation texture) {
        return b.getBuffer(RenderType.entityCutoutNoCull(texture));
    }

    static VertexConsumer bark(MultiBufferSource b) {
        return solid(b, BARK);
    }

    static VertexConsumer ends(MultiBufferSource b) {
        return solid(b, END);
    }

    static VertexConsumer grain(MultiBufferSource b) {
        return solid(b, GRAIN);
    }

    static VertexConsumer vine(MultiBufferSource b) {
        return solid(b, VINE);
    }

    static VertexConsumer leaf(MultiBufferSource b) {
        return solid(b, LEAF);
    }

    static VertexConsumer blossom(MultiBufferSource b) {
        return solid(b, BLOSSOM);
    }

    static VertexConsumer leaves(MultiBufferSource b, boolean flowers) {
        return solid(b, flowers ? BLOOM : LEAVES);
    }

    static VertexConsumer moss(MultiBufferSource b) {
        return solid(b, MOSS);
    }

    static VertexConsumer fringe(MultiBufferSource b) {
        return solid(b, FRINGE);
    }

    static VertexConsumer white(MultiBufferSource b) {
        return solid(b, WHITE);
    }

    static VertexConsumer sap(MultiBufferSource b) {
        return b.getBuffer(SpellRenderTypes.veil(SAP));
    }

    static float hash(int seed) {
        return Blocky.hash(seed);
    }

    private static float sin(float a) {
        return Mth.sin(a);
    }

    private static float cos(float a) {
        return Mth.cos(a);
    }

    /** The light of the sap, {@code k} strong. */
    static int glow(int rgb, float k) {
        return Blocky.shade(rgb | 0xFF000000, Mth.clamp(k, 0, 1));
    }

    /** A picture of light, drawn see-through at full light: {@code k} of it seen. */
    static int seen(float k) {
        return (int) (255 * Mth.clamp(k, 0, 1)) << 24 | 0xFFFFFF;
    }

    /** A leaf's green: two greens, a spring one now and then. */
    static int green(int seed) {
        float h = hash(seed * 13 + 5);
        return h < .15f ? 0xFFC4EE84 : h < .6f ? 0xFF7CC04A : 0xFF549A36;
    }

    // ---------------------------------------------------------------- small things

    /** A leaf growing out of {@code at}, its own way round, stirring a little. */
    static void leafAt(VertexConsumer leaf, PoseStack.Pose p, Vector3f at, float size, int seed, float age, int light) {
        float yaw = hash(seed) * Mth.TWO_PI, up = .15f + .9f * hash(seed + 1) + .12f * sin(age * .13f + seed);
        Vector3f along = new Vector3f(cos(yaw) * cos(up), sin(up), sin(yaw) * cos(up)), wide = new Vector3f(-sin(yaw), 0, cos(yaw));
        Blocky.card(leaf, p, at.x + along.x * size * .5f, at.y + along.y * size * .5f, at.z + along.z * size * .5f, wide, along, size / 2, size / 2, light, green(seed));
    }

    /** A blossom at {@code at}, turned to {@code out}. */
    static void blossomAt(VertexConsumer blossom, PoseStack.Pose p, Vector3f at, Vector3f out, float size, int seed, int light) {
        Vector3f n = new Vector3f(out).normalize();
        Vector3f[] f = Blocky.frame(n);
        Blocky.card(blossom, p, at.x + n.x * PX, at.y + n.y * PX, at.z + n.z * PX, f[0], f[1], size / 2, size / 2, light, hash(seed) < .25f ? 0xFFFFF6D8 : -1);
    }

    /** A tuft of leaves round (x, y, z): one block of them and two lesser ones off it, {@code half} from its middle to its sides. */
    static void tuft(VertexConsumer leaves, PoseStack.Pose p, float x, float y, float z, float half, int seed, int light) {
        float h = Blocky.px(half);
        Blocky.box(leaves, p, x, y, z, h, h * .8f, h, light, -1, seed);
        for (int k = 0; k < 2; k++) {
            float s = Blocky.px(h * (.55f + .2f * hash(seed + k))), a = hash(seed + 3 + k) * Mth.TWO_PI;
            Blocky.box(leaves, p, x + cos(a) * h * .9f, y + (hash(seed + 7 + k) - .4f) * h, z + sin(a) * h * .9f, s, s * .8f, s, light, 0xFFE8F4E0, seed + 11 + k);
        }
    }

    /** What grows where the magic comes out of the ground: moss, grass, flowers in a patch {@code half} wide. */
    static void glade(PoseStack ps, MultiBufferSource b, float x, float y, float z, float half, int turn, int light) {
        if (half > .05f) {
            Blocky.ground(solid(b, GLADE), ps.last(), x, y + .015f, z, half, turn, light, -1);
        }
    }

    /** A ring of light on the ground, small leaves round it. */
    static void ring(PoseStack ps, MultiBufferSource b, float y, float half, float turn, float k) {
        if (k > .01f) {
            ps.pushPose();
            ps.mulPose(com.mojang.math.Axis.YP.rotation(turn));
            Blocky.ground(b.getBuffer(SpellRenderTypes.veil(RING)), ps.last(), 0, y, 0, half, 0, FULL, seen(k));
            ps.popPose();
        }
    }

    /** Clods of earth lifted where a root breaks out, {@code n} of them round (x, z). */
    static void clods(VertexConsumer soil, PoseStack.Pose p, float x, float z, float spread, int n, int seed, int light) {
        for (int k = 0; k < n; k++) {
            float a = hash(seed + k * 3) * Mth.TWO_PI, r = spread * (.4f + .6f * hash(seed + k * 3 + 1)), s = Blocky.px(.07f + .09f * hash(seed + k * 3 + 2));
            Blocky.box(soil, p, x + cos(a) * r, s * .6f, z + sin(a) * r, s, s * .7f, s, light, -1, seed + k);
        }
    }

    /** The upper side of a piece of wood under moss: its middle, along {@code y}, {@code z} up, {@code hx} wide and {@code hz} high; the moss itself, or what of it hangs. */
    static void mossOver(VertexConsumer c, PoseStack.Pose p, Vector3f at, Vector3f x, Vector3f y, Vector3f z, float hx, float hy, float hz, boolean hangs, int seed, int light) {
        float u = (int) (hash(seed) * 16) * PX;
        if (!hangs) {
            float h = hz + PX * .5f;
            Blocky.box(c, p, at.x + z.x * h, at.y + z.y * h, at.z + z.z * h, x, y, z, hx + PX * .75f, hy, PX * .5f, u, u, true, true, light, -1);
            return;
        }
        for (int s = -1; s <= 1; s += 2) {
            float o = s * (hx + PX * .4f), h = hz + PX - .5f;
            Blocky.sheet(c, p, at.x + x.x * o + z.x * h, at.y + x.y * o + z.y * h, at.z + x.z * o + z.z * h, y, hy, z, .5f, u, 0, light, s > 0 ? -1 : 0xFFD8D8D8);
        }
        for (int s = -1; s <= 1; s += 2) {
            float o = s * (hy + PX * .1f), h = hz + PX - .5f;
            Blocky.sheet(c, p, at.x + y.x * o + z.x * h, at.y + y.y * o + z.y * h, at.z + y.z * o + z.z * h, x, hx + PX * .4f, z, .5f, u + .3f, 0, light, -1);
        }
    }

    // ---------------------------------------------------------------- Log Hurl

    /** A trunk torn out of the ground, lying along x, {@code length} long and {@code r} from its heart to its sides: moss on its back, broken branches in leaf, a shelf of mushrooms. */
    public static void trunk(PoseStack ps, MultiBufferSource b, int light, float length, float r, int seed, float age, boolean dressed) {
        PoseStack.Pose p = ps.last();
        float h = Math.round(r * 16) * PX, l = length / 2;
        VertexConsumer c = bark(b);
        Blocky.box(c, p, 0, 0, 0, Z, X, Y, h, l, h, hash(seed) > .5f ? .25f : 0, 0, true, false, light, -1);
        // Ridges of its bark
        for (int k = 0; k < (dressed ? 14 : 5); k++) {
            float a = hash(seed + k * 5) * 2 - 1, o = Math.round((hash(seed + k * 5 + 1) * 2 - 1) * (h * 16 - 2)) * PX, len = (2 + Math.round(6 * hash(seed + k * 5 + 2))) * PX;
            float x = a * (l - len);
            boolean flat = k % 2 == 0;
            float s = (k / 2 % 2 == 0 ? 1 : -1) * (h + PX * .3f);
            Blocky.box(c, p, x, flat ? s : o, flat ? o : s, Z, X, Y, flat ? PX : PX * .5f, len, flat ? PX * .5f : PX, k * PX * 3, k * PX, true, true, light, 0xFFE8DCD0);
        }
        if (dressed) {
            for (int k = 0; k < 3; k++) {
                Vector3f[] s = stub(k, seed, l, h);
                Blocky.beam(c, p, s[0], s[1], .25f, light, -1, seed + k);
                Blocky.beam(c, p, s[1], s[2], .125f, .02f, light, -1, seed + k + 9);
            }
        }
        Blocky.ends(ends(b), p, 0, 0, 0, Z, X, Y, h, l + .002f, h, light, -1);
        if (!dressed) {
            return;
        }
        Vector3f mid = new Vector3f(-.10f * length, 0, 0);
        mossOver(moss(b), p, mid, Z, X, Y, h, l * .62f, h, false, seed, light);
        mossOver(fringe(b), p, mid, Z, X, Y, h, l * .62f, h, true, seed, light);
        // Mushrooms, one above the other on its side
        VertexConsumer g = grain(b);
        for (int k = 0; k < 4; k++) {
            float x = length * .22f + (k % 2) * .19f, y = -.28f + k * .15f, w = (3 - k % 2) * PX;
            Blocky.box(g, p, x, y, h + w * .6f, w, PX * .5f, w * .7f, light, 0xFFC8743C, k);
            Blocky.box(g, p, x, y - PX * .9f, h + w * .5f, w * .75f, PX * .4f, w * .5f, light, 0xFFFFF0D4, k + 4);
        }
        VertexConsumer q = leaves(b, true);
        for (int k = 0; k < 3; k++) {
            Vector3f t = stub(k, seed, l, h)[2];
            tuft(q, p, t.x, t.y, t.z, .22f, seed + k * 31, light);
        }
        q = leaf(b);
        for (int k = 0; k < 14; k++) {
            float x = (hash(seed + k * 7) - .6f) * length * .7f, z = (hash(seed + k * 7 + 1) - .5f) * h * 1.6f;
            leafAt(q, p, new Vector3f(x, h + PX, z), .24f, seed + k * 11, age, light);
        }
        q = blossom(b);
        for (int k = 0; k < 5; k++) {
            blossomAt(q, p, new Vector3f((hash(seed + k * 17) - .6f) * length * .6f, h + PX * 1.5f, (hash(seed + k * 17 + 1) - .5f) * h * 1.5f), Y, .25f, seed + k, light);
        }
        float beat = .55f + .35f * sin(age * .4f);
        q = sap(b);
        Blocky.box(q, p, 0, 0, 0, Z, X, Y, h + .004f, l, h + .004f, 0, 0, true, false, FULL, seen(beat));
    }

    private static Vector3f[] stub(int k, int seed, float l, float h) {
        float x = (k - 1) * l * .62f + (hash(seed + k) - .5f) * .3f, a = k * 2.3f + .8f + hash(seed + k + 4) * .5f;
        Vector3f out = new Vector3f(.35f * (k - 1), cos(a), sin(a));
        float reach = h / Math.max(Math.abs(cos(a)), Math.abs(sin(a)));
        Vector3f from = new Vector3f(x, cos(a) * (reach - .1f), sin(a) * (reach - .1f)), mid = new Vector3f(out).mul(.32f).add(from), to = new Vector3f(out.x + .3f, out.y + .2f, out.z).mul(.26f).add(mid);
        return new Vector3f[]{from, mid, to};
    }

    // ---------------------------------------------------------------- Grasping Roots

    /** Roots broken out of the ground round someone {@code w} wide and {@code h} tall, winding up them as they grow. */
    public static void snare(PoseStack ps, MultiBufferSource b, int light, float w, float h, float grown, float age, int seed) {
        int roots = 6;
        Vector3f[][] all = new Vector3f[roots][];
        for (int k = 0; k < roots; k++) {
            float a0 = k * Mth.TWO_PI / roots + hash(seed + k) * .5f, climb = (.55f + .5f * hash(seed + k + 7)) * grown, way = k % 3 == 2 ? -1 : 1;
            Vector3f[] pts = new Vector3f[13];
            for (int i = 0; i < pts.length; i++) {
                float u = i / (pts.length - 1f);
                if (u < .34f) {
                    // Out of the ground in an arch, down, and in to the body
                    float t = u / .34f, r = Mth.lerp(t, w + 1.25f, w + .12f);
                    pts[i] = new Vector3f(cos(a0) * r, (-.25f + .62f * sin(t * Mth.PI) * (1 - .45f * t)) * Math.min(1, grown * 2) + .06f * t, sin(a0) * r);
                } else {
                    float t = (u - .34f) / .66f * climb, a = a0 + way * t * Mth.PI * 1.7f, r = w * (1 - .22f * t) + .10f;
                    pts[i] = new Vector3f(cos(a) * r, t * h + .04f, sin(a) * r);
                }
            }
            all[k] = pts;
        }
        PoseStack.Pose p = ps.last();
        glade(ps, b, 0, 0, 0, (w + 1.7f) * Math.min(1, grown * 1.5f), seed & 3, light);
        VertexConsumer c = solid(b, SOIL);
        for (int k = 0; k < roots; k++) {
            clods(c, p, all[k][0].x, all[k][0].z, .30f, 4, seed + k * 17, light);
        }
        c = bark(b);
        for (int k = 0; k < roots; k++) {
            Vector3f[] pts = all[k];
            Blocky.limb(c, p, pts, .25f, .07f, light, k % 2 == 0 ? -1 : 0xFFE4D6C8, seed + k * 3);
            for (int i = 3; i < pts.length - 1; i += 2) {
                Vector3f out = new Vector3f(pts[i].x, .10f, pts[i].z).normalize().mul(.24f).add(pts[i]);
                Blocky.thorn(c, p, pts[i], out, .08f, light, THORN, seed + i);
            }
            // A thinner root forking off, over the ground
            Vector3f f = pts[2];
            float a = (float) Mth.atan2(f.z, f.x) + (k % 2 == 0 ? .5f : -.5f);
            Blocky.limb(c, p, new Vector3f[]{f, new Vector3f(f.x + cos(a) * .3f, .10f, f.z + sin(a) * .3f), new Vector3f(f.x + cos(a) * .65f * grown, -.04f, f.z + sin(a) * .65f * grown)}, .125f, .06f, light, -1,
                    seed + k + 40);
        }
        if (grown > .3f) {
            for (int pass = 0; pass < 2; pass++) {
                c = pass == 0 ? moss(b) : fringe(b);
                for (int k = 0; k < roots; k++) {
                    Vector3f y = new Vector3f(all[k][2]).sub(all[k][1]);
                    float len = y.length();
                    y.div(len);
                    Vector3f x = new Vector3f(Y).cross(y).normalize().negate(), z = new Vector3f(x).cross(y);
                    mossOver(c, p, new Vector3f(all[k][1]).lerp(all[k][2], .5f), x, y, z, .11f, len * .5f, .11f, pass == 1, seed + k, light);
                }
            }
        }
        c = leaf(b);
        for (int k = 0; k < roots; k++) {
            for (int i = 4; i < all[k].length; i += 2) {
                leafAt(c, p, all[k][i], .26f * Math.min(1, grown * 1.3f), seed + k * 41 + i, age, light);
            }
        }
        if (grown > .6f) {
            c = blossom(b);
            for (int k = 0; k < roots; k += 2) {
                Vector3f at = all[k][9];
                blossomAt(c, p, new Vector3f(at.x * 1.18f, at.y, at.z * 1.18f), new Vector3f(at.x, .2f, at.z), .25f * (grown - .6f) * 2.5f, seed + k, light);
            }
        }
        c = sap(b);
        for (int k = 0; k < roots; k++) {
            Blocky.limb(c, p, all[k], .262f, .08f, FULL, seen((.4f + .3f * sin(age * .3f + k)) * grown), seed + k * 3);
        }
    }

    // ---------------------------------------------------------------- Seed Pods

    private static final Sculpt POD = Sculpt.of(9, 13, 9, (x, y, z) -> {
        float dx = x - 4, dz = z - 4, d = Mth.sqrt(dx * dx + dz * dz);
        if (y == 12 || y == 11) {
            return dx * dx + dz * dz < 1.2f ? 0xFF5A3E22 : 0;
        }
        if (y >= 7) {
            float r = y == 7 ? 4.6f : y == 8 ? 4.6f : y == 9 ? 3.9f : 2.6f;
            return d > r ? 0 : (x + z + y) % 2 == 0 ? 0xFF7A5630 : (x * 3 + y * 5 + z) % 4 == 0 ? 0xFF96703E : 0xFF644524;
        }
        float r = y == 0 ? 1.2f : y == 1 ? 2.4f : y == 2 ? 3.2f : 3.9f;
        if (d > r) {
            return 0;
        }
        // Its seams, where the life in it shows
        if ((Math.abs(dx) < .5f || Math.abs(dz) < .5f) && y > 0 && y < 7) {
            return y % 3 == 0 ? 0xFEE4FFB0 : 0xFE8FE04A;
        }
        return hash(x * 31 + y * 7 + z * 13) < .3f ? 0xFFE0A85E : dx + dz < -2 ? 0xFFD89A50 : 0xFFC08040;
    });

    /** A great acorn, its seams alight, two leaves at its cap; its middle on the origin. */
    public static void pod(PoseStack ps, MultiBufferSource b, int light, float age, int seed) {
        ps.pushPose();
        ps.translate(0, -6 * PX, 0);
        POD.draw(white(b), ps.last(), PX, light, -1);
        ps.popPose();
        VertexConsumer c = leaf(b);
        for (int s = -1; s <= 1; s += 2) {
            Vector3f along = new Vector3f(s * .8f, .45f + .1f * sin(age * .9f), .2f * s).normalize(), wide = new Vector3f(along).cross(Y).normalize();
            Blocky.card(c, ps.last(), along.x * .24f, .36f + along.y * .24f, along.z * .24f, wide, along, .2f, .24f, light, s > 0 ? 0xFF7CC04A : 0xFF9ADA5C);
        }
    }

    // ---------------------------------------------------------------- Bramble Hedge, Vine Lash

    /** One bramble: its points, how thick it is where it springs, its own seed. */
    public record Stem(Vector3f[] pts, float thick, int seed) {}

    /** Brambles: thorned stems in leaf, wild roses on them, the ground green at their feet ({@code feet}: x and z of each patch, and its half width). */
    public static void brambles(PoseStack ps, MultiBufferSource b, int light, List<Stem> stems, List<float[]> feet, float age) {
        for (int k = 0; k < feet.size(); k++) {
            glade(ps, b, feet.get(k)[0], .004f * (k % 3), feet.get(k)[1], feet.get(k)[2], k, light);
        }
        PoseStack.Pose p = ps.last();
        VertexConsumer c = solid(b, SOIL);
        for (Stem s : stems) {
            clods(c, p, s.pts[0].x, s.pts[0].z, .18f, 2, s.seed, light);
        }
        c = bark(b);
        for (Stem s : stems) {
            thorns(c, p, s.pts, s.thick, s.seed, light);
        }
        c = vine(b);
        for (Stem s : stems) {
            Blocky.limb(c, p, s.pts, s.thick * 2, .07f, light, hash(s.seed) < .4f ? 0xFFD8E4C0 : -1, s.seed);
        }
        // Low bushes among them
        c = leaves(b, true);
        for (Stem s : stems) {
            if (hash(s.seed + 21) < .45f && s.pts.length > 4) {
                float grown = Math.min(1, s.thick / .085f), h = (.20f + .16f * hash(s.seed + 22)) * grown;
                tuft(c, p, s.pts[0].x + .2f * (hash(s.seed + 23) - .5f), h * .7f, s.pts[0].z, h, s.seed, light);
            }
        }
        c = leaf(b);
        for (Stem s : stems) {
            for (int i = 1; i < s.pts.length; i++) {
                leafAt(c, p, s.pts[i], .30f, s.seed + i, age, light);
                if (i % 2 == 0) {
                    leafAt(c, p, s.pts[i], .26f, s.seed + i + 60, age, light);
                }
            }
        }
        c = blossom(b);
        for (Stem s : stems) {
            int i = 2 + (int) (hash(s.seed + 3) * 4);
            if (hash(s.seed + 9) < .55f && i < s.pts.length) {
                Vector3f out = new Vector3f(hash(s.seed + 1) - .5f, .5f, hash(s.seed + 2) < .5f ? -1 : 1);
                blossomAt(c, p, new Vector3f(out).normalize().mul(s.thick + .02f).add(s.pts[i]), out, .31f, s.seed, light);
            }
        }
    }

    private static void thorns(VertexConsumer c, PoseStack.Pose p, Vector3f[] pts, float r, int seed, int light) {
        for (int i = 1; i + 1 < pts.length; i++) {
            Vector3f along = new Vector3f(pts[i + 1]).sub(pts[i - 1]);
            if (along.lengthSquared() < 1.0E-6f) {
                continue;
            }
            along.normalize();
            Vector3f[] f = Blocky.frame(along);
            for (int k = 0; k < 2; k++) {
                float a = i * 2.4f + k * Mth.PI + seed;
                Vector3f out = new Vector3f(f[0]).mul(cos(a)).add(new Vector3f(f[1]).mul(sin(a))).mul(r + .15f).add(new Vector3f(along).mul(.06f)).add(pts[i]);
                Blocky.thorn(c, p, pts[i], out, .07f, light, THORN, seed + i);
            }
        }
    }

    /** A lash of vine along {@code pts}, {@code hooks} at its end (those it digs in with), {@code coil} what of it is wound round someone. */
    public static void lash(PoseStack ps, MultiBufferSource b, int light, Vector3f[] pts, @javax.annotation.Nullable Vector3f[] coil, @javax.annotation.Nullable Vector3f[][] hooks, float age, int seed) {
        PoseStack.Pose p = ps.last();
        VertexConsumer c = bark(b);
        thorns(c, p, pts, .08f, seed, light);
        if (coil != null) {
            thorns(c, p, coil, .07f, seed + 3, light);
        }
        if (hooks != null) {
            for (int k = 0; k < hooks.length; k++) {
                Blocky.limb(c, p, hooks[k], .16f, .05f, light, -1, seed + k);
            }
        }
        c = vine(b);
        // Two stems twisted round one another
        Vector3f[] one = new Vector3f[pts.length], two = new Vector3f[pts.length];
        for (int i = 0; i < pts.length; i++) {
            Vector3f along = new Vector3f(pts[Math.min(pts.length - 1, i + 1)]).sub(pts[Math.max(0, i - 1)]);
            Vector3f[] f = Blocky.frame(along.lengthSquared() < 1.0E-6f ? new Vector3f(0, 0, 1) : along.normalize());
            float a = i * 1.1f, r = .055f;
            Vector3f o = new Vector3f(f[0]).mul(cos(a) * r).add(new Vector3f(f[1]).mul(sin(a) * r));
            one[i] = new Vector3f(pts[i]).add(o);
            two[i] = new Vector3f(pts[i]).sub(o);
        }
        Blocky.limb(c, p, one, .125f, .09f, light, -1, seed);
        Blocky.limb(c, p, two, .11f, .06f, light, 0xFFC8E0A8, seed + 5);
        if (coil != null) {
            Blocky.limb(c, p, coil, .125f, .08f, light, -1, seed + 8);
        }
        c = leaf(b);
        for (int i = 1; i < pts.length - 1; i++) {
            leafAt(c, p, pts[i], .28f, seed + i * 3, age * 2, light);
        }
        if (coil != null) {
            for (int i = 1; i < coil.length; i += 3) {
                leafAt(c, p, coil[i], .26f, seed + i * 5, age, light);
            }
        }
        c = blossom(b);
        for (int i = 4; i < pts.length - 1; i += 5) {
            blossomAt(c, p, new Vector3f(pts[i]).add(0, .07f, 0), new Vector3f(hash(seed + i) - .5f, 1, hash(seed + i + 1) - .5f), .22f, seed + i, light);
        }
        c = sap(b);
        Blocky.limb(c, p, one, .135f, .10f, FULL, seen(.6f), seed);
    }

    // ---------------------------------------------------------------- Ring Saw

    private static final Sculpt SAW = Sculpt.of(40, 5, 40, (x, y, z) -> {
        float dx = x - 19.5f, dz = z - 19.5f, d = Mth.sqrt(dx * dx + dz * dz), a = (float) Mth.atan2(dz, dx);
        if (d < 14.4f) {
            if (y == 0 || y == 4) {
                // Its bark stands a pixel proud, all round
                return d > 13.2f ? 0xFF4A3420 : d < 2.2f ? 0xFEE4FFB0 : 0;
            }
            if (d > 12.6f) {
                return hash((int) (a * 9) * 7 + y) < .5f ? 0xFF50391F : 0xFF6A4E2C;
            }
            // Its rings, a crack or two in them, the runes of its heart
            boolean crack = Math.abs(Mth.sin(a * 1.5f + .6f)) < .05f && d > 4 && d < 11;
            boolean rune = d > 6.4f && d < 7.6f && (int) ((a + 4) * 5) % 3 != 0;
            if (rune) {
                return 0xFE8FE04A;
            }
            return crack ? 0xFF6E4E2A : d < 3 ? 0xFE8FE04A : (int) (d * .9f) % 2 == 0 ? 0xFFC49A60 : 0xFFA87E48;
        }
        // Its teeth, raked back against the spin
        if (y != 2 && y != 1 && y != 3) {
            return 0;
        }
        float t = (a / Mth.TWO_PI + 1) * 12 + (d - 14.4f) * .10f, in = (t % 1 + 1) % 1, reach = 14.4f + 5.2f * (1 - in);
        if (d > reach || in > .72f || y != 2 && d > reach - 1.6f) {
            return 0;
        }
        return d > 17 && in < .3f ? 0xFFF4E4C0 : in < .2f ? 0xFFD8A878 : d > 15.6f ? 0xFFB0683C : 0xFF8A4C2C;
    });

    /** The slice of a great trunk, toothed, its heart alight, flat on y = 0, {@code r} to its bark. */
    public static void saw(PoseStack ps, MultiBufferSource b, int light, float r, float age) {
        ps.pushPose();
        float s = r / 14.4f;
        ps.translate(0, -2.5f * s, 0);
        SAW.draw(white(b), ps.last(), s, light, -1);
        ps.popPose();
        // The air it cuts: pixels of green light trailing round it
        VertexConsumer c = b.getBuffer(SpellRenderTypes.glow(WHITE));
        PoseStack.Pose p = ps.last();
        for (int k = 0; k < 3; k++) {
            for (int i = 0; i < 9; i++) {
                float a = k * Mth.TWO_PI / 3 + i * .10f, d = r + .36f + .05f * (k % 2), w = PX * (.9f - i * .07f);
                Blocky.box(c, p, cos(a) * d, (k - 1) * PX, sin(a) * d, w, PX * .4f, w, FULL, glow(LIFE, .5f * (1 - i / 9f)), 0);
            }
        }
    }

    // ---------------------------------------------------------------- Amber Prison

    private static final Sculpt LUMP = Sculpt.of(8, 11, 8, (x, y, z) -> {
        float dx = (x - 3.5f) / 4.1f, dy = (y - 4.9f) / 6.1f, dz = (z - 3.5f) / 4.1f;
        return dx * dx + dy * dy + dz * dz + (hash(x * 7 + y * 31 + z * 3) - .5f) * .14f < 1 ? -1 : 0;
    });

    /**
     * The lump of amber round someone, {@code rx} from its middle to its sides and {@code tall} high, {@code risen} of it out of the ground, {@code set} hard; claws of root hold it.
     * {@code cracked}: how far its cracks have run.
     */
    public static void amber(PoseStack ps, MultiBufferSource b, int light, float rx, float tall, float risen, float set, float cracked, float age, int seed) {
        PoseStack.Pose p = ps.last();
        glade(ps, b, 0, 0, 0, (rx + 1.1f) * risen, seed & 3, light);
        VertexConsumer c = bark(b);
        Vector3f[][] claws = new Vector3f[5][];
        for (int k = 0; k < claws.length; k++) {
            float a = k * Mth.TWO_PI / claws.length + hash(seed + k) * .5f, up = tall * (.32f + .22f * hash(seed + k + 5)) * risen, bend = (k % 2 == 0 ? .4f : -.4f);
            claws[k] = new Vector3f[]{at(a, rx + .75f, -.2f), at(a, rx + .5f, .22f * risen), at(a + bend * .3f, rx + .16f, up * .35f), at(a + bend * .7f, rx + .10f, up * .7f), at(a + bend, rx - .02f, up)};
            Blocky.limb(c, p, claws[k], .22f, .08f, light, k % 2 == 0 ? -1 : 0xFFE4D6C8, seed + k);
        }
        // What it caught: leaves, a blossom, hanging still
        c = leaf(b);
        for (int k = 0; k < 6; k++) {
            float a = hash(seed + k * 3) * Mth.TWO_PI, r = rx * (.45f + .3f * hash(seed + k * 3 + 1));
            leafAt(c, p, new Vector3f(cos(a) * r, tall * (.2f + .65f * hash(seed + k * 3 + 2)) * risen, sin(a) * r), .2f, seed + k, 0, light);
        }
        c = blossom(b);
        blossomAt(c, p, new Vector3f(rx * .5f, tall * .66f * risen, rx * .45f), new Vector3f(1, .3f, 1), .22f, 1, light);
        // The amber, its near sides only: as clear as one layer; brighter pixels along its upper edges once it is hard
        float sx = rx / 4, sy = tall / 11 * Math.max(.05f, risen);
        LUMP.clad(b.getBuffer(SpellRenderTypes.veilCull(AMBER)), p, sx, sy, sx, light, (int) (255 * (.42f + .16f * set)) << 24 | 0xFFFFFF);
        LUMP.clad(b.getBuffer(SpellRenderTypes.glow(AMBER)), p, sx * 1.002f, sy * 1.001f, sx * 1.002f, FULL, glow(0xFFB040, .20f + .06f * sin(age * .1f)));
        c = b.getBuffer(SpellRenderTypes.veil(AMBER));
        for (int k = 0; k < 6; k++) {
            // Drops running down it, a pixel or two
            float a = k * 1.1f + hash(seed + k), t = (age * .02f + hash(seed + k * 11)) % 1, y = tall * risen * (.9f - .85f * t), q = (y / (tall * Math.max(.05f, risen)) - .47f) / .56f;
            float r = rx * 1.03f * Mth.sqrt(Math.max(0, 1 - q * q));
            Blocky.box(c, p, cos(a) * r, y, sin(a) * r, PX, PX * 1.5f, PX, light, 0xF0FFE08A, k);
        }
        c = b.getBuffer(SpellRenderTypes.glow(WHITE));
        for (int k = 0; k < 9; k++) {
            float a = hash(seed + k * 19) * Mth.TWO_PI, q = hash(seed + k * 19 + 1) * 1.5f - .6f, r = rx * 1.05f * Mth.sqrt(Math.max(0, 1 - q * q));
            float twinkle = Mth.clamp(sin(age * .15f + k * 1.7f), 0, 1) * set;
            sparkle(c, p, cos(a) * r, tall * risen * (.47f + .5f * q), sin(a) * r, PX * .6f, twinkle, 0xFFFFE8B0);
        }
        if (cracked > 0) {
            c = white(b);
            for (int k = 0; k < 7; k++) {
                float a = hash(seed + k * 13) * Mth.TWO_PI, q = hash(seed + k * 13 + 1) * 1.4f - .7f;
                Vector3f prev = null;
                for (int i = 0; i <= 6 * cracked; i++) {
                    float r = rx * 1.05f * Mth.sqrt(1 - q * q);
                    Vector3f now = new Vector3f(cos(a) * r, tall * (.47f + .53f * q), sin(a) * r);
                    if (prev != null) {
                        Blocky.beam(c, p, prev, now, PX * .7f, PX * .3f, FULL, 0xFFFFF4D0, k + i);
                    }
                    prev = now;
                    a += (hash(seed + k * 7 + i) - .35f) * .55f * (k % 2 == 0 ? 1 : -1);
                    q = Mth.clamp(q + (hash(seed + k * 5 + i) - .5f) * .55f, -.9f, .9f);
                }
            }
        }
    }

    private static Vector3f at(float a, float r, float y) {
        return new Vector3f(cos(a) * r, y, sin(a) * r);
    }

    /** A glint in pixels: a cross of light. */
    static void sparkle(VertexConsumer glow, PoseStack.Pose p, float x, float y, float z, float s, float k, int rgb) {
        if (k <= .02f) {
            return;
        }
        Blocky.box(glow, p, x, y, z, s, s * 3 * k, s, FULL, glow(rgb, k), 0);
        Blocky.box(glow, p, x, y, z, s * 3 * k, s, s, FULL, glow(rgb, k * .8f), 0);
        Blocky.box(glow, p, x, y, z, s, s, s * 3 * k, FULL, glow(rgb, k * .8f), 0);
    }

    /** The amber burst, {@code t} ticks ago: its cubes flying and falling. */
    public static void shards(PoseStack ps, MultiBufferSource b, int light, float t, float fade, float w, float h, int seed) {
        VertexConsumer c = b.getBuffer(SpellRenderTypes.veil(AMBER));
        for (int k = 0; k < 34; k++) {
            float a = hash(seed + k * 3) * Mth.TWO_PI, out = .12f + .26f * hash(seed + k * 3 + 1), up = .1f + .3f * hash(seed + k * 3 + 2), s = Blocky.px((.06f + .13f * hash(seed + k * 7)) * (.3f + .7f * fade));
            float y = Math.max(s, h * (.1f + .85f * hash(seed + k * 5)) + up * t - .04f * t * t);
            ps.pushPose();
            ps.translate(cos(a) * (w * .5f + out * t), y, sin(a) * (w * .5f + out * t));
            ps.mulPose(com.mojang.math.Axis.XP.rotation(t * .4f + k));
            ps.mulPose(com.mojang.math.Axis.YP.rotation(t * .3f));
            Blocky.box(c, ps.last(), 0, 0, 0, s, s * (1 + hash(seed + k)), s * .8f, light, (int) (230 * fade) << 24 | 0xFFFFFF, k);
            ps.popPose();
        }
    }

    // ---------------------------------------------------------------- Splinter Storm

    /** Woods: birch, oak, dark oak, spruce, cherry, jungle. */
    private static final int[] WOODS = {0xFFFFF4DC, 0xFFEBC890, 0xFF8A6440, 0xFFB47E4E, 0xFFF4BEB4, 0xFFD8A070};

    /**
     * Where a piece of the storm is (x, y, z, its angle round it): climbing the funnel at its own pace, whirling, flung out and falling once it bursts ({@code scatter}).
     */
    private static float[] whirl(int seed, float age, float climb, float low, float spread, float scatter, float radius, float height) {
        float t = low + (1 - low) * ((hash(seed) + age * climb) % 1), y = t * height;
        float r = funnel(t, radius) * (1 - spread * .5f + spread * hash(seed + 1)), a = hash(seed + 2) * Mth.TWO_PI + age * (.36f - .18f * t);
        if (scatter > 0) {
            r += scatter * (5 + 7 * hash(seed + 3));
            y = Math.max(.05f, y + scatter * 3 - scatter * scatter * (y + 5));
        }
        return new float[]{cos(a) * r, y, sin(a) * r, a};
    }

    private static float funnel(float t, float radius) {
        return .45f + radius * (float) Math.pow(t, 1.4);
    }

    /** The storm: planks, short logs, splinters, chips and leaves whirling up a funnel of wind; {@code shown} of it gathered, {@code strength} of its wind, {@code scatter} flung away. */
    public static void storm(PoseStack ps, MultiBufferSource b, int light, float radius, float height, float shown, float strength, float scatter, float age, int seed) {
        PoseStack.Pose p = ps.last();
        VertexConsumer c = grain(b);
        for (int i = 0; i < 150 * shown; i++) {
            // Chips, a few pixels each
            int s = seed + i * 13;
            float[] o = whirl(s, age, .005f + .004f * hash(s + 5), 0, .35f, scatter, radius, height);
            float k = (1 + (int) (3 * hash(s + 7))) * PX * .5f;
            tumble(ps, o, age * (.3f + .4f * hash(s + 6)) + i, age * .25f + i * 2);
            Blocky.box(c, ps.last(), 0, 0, 0, k * 1.5f, PX * .5f, k, light, WOODS[(int) (hash(s) * 6)], i);
            ps.popPose();
        }
        for (int i = 0; i < 26 * shown; i++) {
            // Planks, broken off short
            int s = seed + i * 23 + 9000;
            float[] o = whirl(s, age, .002f + .0015f * hash(s + 5), .25f, .35f, scatter, radius, height);
            tumble(ps, o, age * .08f + i, age * .05f + i * 2);
            Blocky.box(c, ps.last(), 0, 0, 0, PX * 2.5f, PX, (5 + (int) (4 * hash(s + 8))) * PX, light, WOODS[(int) (hash(s) * 6)], i);
            ps.popPose();
        }
        for (int i = 0; i < 60 * shown; i++) {
            // Splinters, point first along the whirl
            int s = seed + i * 17 + 5000;
            float[] o = whirl(s, age, .006f + .004f * hash(s + 5), .05f, .25f, scatter, radius, height);
            Vector3f along = new Vector3f(-sin(o[3]), .25f, cos(o[3])).normalize().mul(.16f + .16f * hash(s + 6)), mid = new Vector3f(o[0], o[1], o[2]);
            int wood = WOODS[(int) (hash(s) * 6)];
            Blocky.beam(c, p, new Vector3f(mid).sub(along), mid, PX, 0, light, wood, i);
            Blocky.beam(c, p, mid, new Vector3f(mid).add(along), PX * .5f, 0, light, Blocky.shade(wood, 1.15f), i);
        }
        for (int pass = 0; pass < 2; pass++) {
            // Short lengths of log, their rings at both ends
            c = pass == 0 ? bark(b) : ends(b);
            for (int i = 0; i < 12 * shown; i++) {
                int s = seed + i * 43 + 30000;
                float[] o = whirl(s, age, .0015f + .001f * hash(s + 5), .35f, .3f, scatter, radius, height);
                float h = (2 + (int) (2.5f * hash(s + 9))) * PX, l = h * (1.4f + hash(s + 8));
                tumble(ps, o, age * .07f + i, age * .06f + i * 3);
                if (pass == 0) {
                    Blocky.box(c, ps.last(), 0, 0, 0, X, Y, Z, h, l, h, i * PX, 0, true, false, light, -1);
                } else {
                    Blocky.ends(c, ps.last(), 0, 0, 0, X, Y, Z, h, l, h, light, -1);
                }
                ps.popPose();
            }
        }
        for (int pass = 0; pass < 2; pass++) {
            c = pass == 0 ? leaf(b) : blossom(b);
            for (int i = 0; i < (pass == 0 ? 120 : 26) * shown; i++) {
                int s = seed + i * 37 + 20000 + pass * 7000;
                float[] o = whirl(s, age, .004f + .004f * hash(s + 5), 0, .4f, scatter, radius, height);
                float q = age * (.2f + .25f * hash(s + 6)) + i, h = .11f + .05f * hash(s + 4);
                Vector3f wide = new Vector3f(cos(q), sin(q) * .5f, sin(q)).normalize(), up = new Vector3f(wide).cross(cos(q * .7f), .3f, sin(q * .7f) + .01f).normalize();
                Blocky.card(c, p, o[0], o[1], o[2], wide, up, h, h, light, pass == 0 ? i % 5 == 0 ? 0xFFE8B04A : green(s) : -1);
            }
        }
        // The wind itself, in pixels: two skins of it turning, and the dust it drags round its foot
        c = b.getBuffer(SpellRenderTypes.veil(GUST));
        wind(c, p, radius, height, age * .045f, 1, .62f * strength, 0xEADBC0, light, scatter);
        wind(c, p, radius, height, age * .03f + .37f, .72f, .5f * strength, 0xC8B48E, light, scatter);
        for (int k = 0; k < 2; k++) {
            float r = 1.6f + 1.5f * k;
            ps.pushPose();
            ps.translate(0, .05f + .06f * k, 0);
            ps.mulPose(com.mojang.math.Axis.YP.rotation(-age * (.22f - .07f * k)));
            annulus(c, ps.last(), r, r + 1.3f, argb(0xD8C4A0, .55f * strength), light);
            ps.popPose();
        }
    }

    private static int argb(int rgb, float a) {
        return (int) (255 * Mth.clamp(a, 0, 1)) << 24 | rgb;
    }

    private static void tumble(PoseStack ps, float[] o, float pitch, float roll) {
        ps.pushPose();
        ps.translate(o[0], o[1], o[2]);
        ps.mulPose(com.mojang.math.Axis.YP.rotation(-o[3]));
        ps.mulPose(com.mojang.math.Axis.XP.rotation(pitch));
        ps.mulPose(com.mojang.math.Axis.ZP.rotation(roll));
    }

    /** A flat ring on the ground, the wind's texture wound round it. */
    private static void annulus(VertexConsumer c, PoseStack.Pose p, float r0, float r1, int argb, int light) {
        for (int i = 0; i < 24; i++) {
            float a0 = i * Mth.TWO_PI / 24, a1 = (i + 1) * Mth.TWO_PI / 24, u0 = i / 8f, u1 = (i + 1) / 8f;
            RenderHelper.vertex(c, p, cos(a0) * r0, 0, sin(a0) * r0, u0, .3f, argb, light, 0, 1, 0);
            RenderHelper.vertex(c, p, cos(a0) * r1, 0, sin(a0) * r1, u0, 0, argb, light, 0, 1, 0);
            RenderHelper.vertex(c, p, cos(a1) * r1, 0, sin(a1) * r1, u1, 0, argb, light, 0, 1, 0);
            RenderHelper.vertex(c, p, cos(a1) * r0, 0, sin(a1) * r0, u1, .3f, argb, light, 0, 1, 0);
        }
    }

    /** The funnel's skin: sixteen flat sides, stepped every block as it widens, the wind's texture running round it. */
    private static void wind(VertexConsumer c, PoseStack.Pose p, float radius, float height, float turn, float scale, float alpha, int rgb, int light, float scatter) {
        if (alpha <= .01f) {
            return;
        }
        int rows = Math.round(height), sides = 16;
        for (int j = 0; j < rows; j++) {
            float t = (j + .5f) / rows, r = funnel(t, radius) * scale + scatter * 6, wave = .10f * sin(j * 1.9f), y0 = j * height / rows, y1 = (j + 1) * height / rows;
            int color = argb(rgb, alpha * Math.min(1, .35f + t * 2) * Math.min(1, (1 - t) * 3));
            float around = Math.max(1, Math.round(r * Mth.TWO_PI / 4));
            for (int i = 0; i < sides; i++) {
                float a0 = i * Mth.TWO_PI / sides + wave + turn * (1.4f - t), a1 = a0 + Mth.TWO_PI / sides, u0 = i * around / sides + turn * 2, u1 = (i + 1) * around / sides + turn * 2;
                float x0 = cos(a0) * r, z0 = sin(a0) * r, x1 = cos(a1) * r, z1 = sin(a1) * r, m = (a0 + a1) / 2, v = (rows - j) * .25f;
                RenderHelper.vertex(c, p, x0, y0, z0, u0, v, color, light, cos(m), 0, sin(m));
                RenderHelper.vertex(c, p, x0, y1, z0, u0, v - .25f, color, light, cos(m), 0, sin(m));
                RenderHelper.vertex(c, p, x1, y1, z1, u1, v - .25f, color, light, cos(m), 0, sin(m));
                RenderHelper.vertex(c, p, x1, y0, z1, u1, v, color, light, cos(m), 0, sin(m));
            }
        }
    }
}
