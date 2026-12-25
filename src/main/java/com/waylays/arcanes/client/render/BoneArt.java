package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.List;

/**
 * Bone Magic as Minecraft would build it: square bones in the pixels of a block of bone, spikes stacked like pointed dripstone, skulls and shields carved cube by
 * cube, the marrow burning crimson through their cracks, graves broken open under them. Everything is drawn here from plain numbers (the renderers only say
 * where and when), one texture after the other: a buffer is not written to again once another has been asked for.
 */
public final class BoneArt {
    private static final ResourceLocation BONE = id("bone"), MARROW = id("marrow"), GRAVE = id("grave"), RIFT = id("rift"), RING = id("ring"), WHITE = ArcanesOublies.id("textures/entity/umbra/white.png"),
            SOIL = ArcanesOublies.id("textures/entity/wood/soil.png");
    private static final Vector3f NONE = new Vector3f();
    private static final int FULL = 0xF000F0;
    /** The marrow's light, its core; bone grown old. */
    private static final int BLOOD = 0xFFE02838, HOT = 0xFFFFC88A, OLD = 0xFFD6C8A8;
    private static final float PX = Blocky.PX;

    private BoneArt() {}

    private static ResourceLocation id(String name) {
        return ArcanesOublies.id("textures/entity/bone/" + name + ".png");
    }

    private static VertexConsumer bone(MultiBufferSource b) {
        return b.getBuffer(RenderType.entityCutoutNoCull(BONE));
    }

    private static VertexConsumer white(MultiBufferSource b) {
        return b.getBuffer(RenderType.entityCutoutNoCull(WHITE));
    }

    private static VertexConsumer marrow(MultiBufferSource b) {
        return b.getBuffer(SpellRenderTypes.veil(MARROW));
    }

    private static float hash(int seed) {
        return Blocky.hash(seed);
    }

    private static float sin(float a) {
        return Mth.sin(a);
    }

    private static float cos(float a) {
        return Mth.cos(a);
    }

    private static int seen(float k) {
        return WoodArt.seen(k);
    }

    /** Fire, {@code t} (0 to 1) of its way to going out: from its hot heart to dark crimson. */
    static int ember(float t) {
        return t < .22f ? HOT : t < .5f ? 0xFFFF5A48 : t < .78f ? BLOOD : 0xFF8A1020;
    }

    // ---------------------------------------------------------------- the ground

    /** A grave broken open round (x, z), {@code half} wide, its cracks burning {@code hot}. */
    static void grave(PoseStack ps, MultiBufferSource b, float x, float y, float z, float half, float hot, int turn, int light) {
        if (half > .05f) {
            Blocky.ground(b.getBuffer(RenderType.entityCutoutNoCull(GRAVE)), ps.last(), x, y + .015f, z, half, turn, light, -1);
            if (hot > .02f) {
                Blocky.ground(b.getBuffer(SpellRenderTypes.veil(RIFT)), ps.last(), x, y + .02f, z, half, turn, FULL, seen(hot));
            }
        }
    }

    /** A ring of crimson on the ground, teeth round it. */
    static void ring(PoseStack ps, MultiBufferSource b, float y, float half, float turn, float k) {
        if (k > .01f) {
            ps.pushPose();
            ps.mulPose(Axis.YP.rotation(turn));
            Blocky.ground(b.getBuffer(SpellRenderTypes.veil(RING)), ps.last(), 0, y, 0, half, 0, FULL, seen(k));
            ps.popPose();
        }
    }

    private static void clods(MultiBufferSource b, PoseStack.Pose p, float x, float z, float spread, int n, int seed, int light) {
        WoodArt.clods(b.getBuffer(RenderType.entityCutoutNoCull(SOIL)), p, x, z, spread, n, seed, light);
    }

    // ---------------------------------------------------------------- the skull

    private static int ivory(int x, int y, int z, int seed) {
        float h = hash(x * 13 + z * 29 + Math.floorDiv(y + (int) (3 * hash(x + z * 5)), 3) * 7 + seed);
        return h < .14f ? 0xFFC4B890 : h < .42f ? 0xFFDCD2B2 : h < .82f ? 0xFFEAE3CB : 0xFFF6F2E2;
    }

    /** 16 x 17 x 17, looking to +Z: a high cranium cracked at the temple, a scowling brow, deep sockets, cheekbones, its upper teeth. */
    private static final Sculpt SKULL = Sculpt.of(16, 17, 18, (x, y, z) -> {
        float dx = Math.abs(x - 7.5f);
        // Teeth, every other one longer, two fangs
        if (y < 2) {
            boolean row = z == 14 && dx < 4 || dx > 3 && dx < 5 && z >= 10 && z < 15;
            boolean fang = dx > 2 && dx < 3 || dx > 3 && dx < 4 && z == 14;
            return row && (y == 1 || fang || (x + z) % 2 == 0) && !(y == 0 && !fang) ? y == 0 ? 0xFFD8CCA6 : 0xFFF6F2E2 : 0;
        }
        // Brow
        if (z == 16 && y >= 10 && y <= 11 && dx > .8f + (11 - y) && dx < 7) {
            return ivory(x, y, z, 3);
        }
        // Cheekbones
        if (y >= 5 && y <= 6 && dx > 5 && dx < 7.6f && z > 7 && z < 15) {
            return ivory(x, y, z, 4);
        }
        float half, back, front;
        if (y < 6) {
            half = 4.6f + (y > 3 ? 1 : 0);
            back = 6;
            front = 14;
        } else {
            half = y < 8 ? 6.6f : y < 14 ? 7.6f : 7.6f - (y - 13) * 1.35f;
            back = y < 8 ? 2 : y < 14 ? 0 : (y - 13) * 1.3f;
            front = y < 13 ? 15 : 15 - (y - 12) * 1.25f;
        }
        if (dx > half || z < back || z > front || dx > half - 1.6f && (z < back + 2 || z > front - 1.5f) || y < 8 && y > 5 && z < 4 && dx > 4) {
            return 0;
        }
        // Sockets: tall, slanting down to the nose; the dark at their back
        if (dx > 1.2f && dx < 5.8f && y >= 7 && y <= 10 - (dx < 2.4f ? 1 : 0) && !(y == 7 && dx > 4.8f)) {
            if (z > 11) {
                return 0;
            }
            return z == 11 ? 0xFF1C0C0E : ivory(x, y, z, 1);
        }
        // Nose
        if (dx < 1.6f && y >= 4 && y <= 6 && !(y == 6 && dx > .8f) && z > 12) {
            return z == 13 ? 0xFF1C0C0E : 0;
        }
        // A crack from the brow to the crown, a chip out of the temple
        boolean crack = z > 8 && (y == 12 && x == 11 || y == 13 && x == 12 || y == 14 && x == 11 || y == 15 && x == 11) || y > 13 && x == 10 + (z / 3) % 2 && z < 10;
        if (crack) {
            return 0xFF6A5A44;
        }
        if (x == 0 && y > 9 && y < 13 && z > 5 && z < 9) {
            return 0;
        }
        return ivory(x, y, z, 0);
    });
    /** Its lower jaw, 12 x 7 x 12, hinged at the top of its back. */
    private static final Sculpt JAW = Sculpt.of(12, 7, 12, (x, y, z) -> {
        float dx = Math.abs(x - 5.5f);
        if (z < 3) {
            return dx > 4 && y > 0 ? ivory(x, y, z, 8) : 0;
        }
        if (dx < 4 && z < 9) {
            return 0;
        }
        if (dx > 5 && z > 9) {
            return 0;
        }
        if (y == 3) {
            return z == 11 && x % 2 == 0 || dx > 4 && z > 8 && z < 11 && z % 2 == 0 ? 0xFFF6F2E2 : 0;
        }
        return y < 3 && !(y == 0 && dx > 4 && z > 8) ? ivory(x, y, z, 8) : 0;
    });

    /**
     * A skull standing on the origin, looking to +Z, {@code s} high, its jaw dropped by {@code jaw} (radians); {@code fire} (0 to 1) of crimson burning in its sockets.
     * {@code horns}: two great horns curling back.
     */
    public static void skull(PoseStack ps, MultiBufferSource b, int light, float s, float jaw, float fire, boolean horns, float age, int seed) {
        float k = s / 17;
        if (horns) {
            VertexConsumer c = bone(b);
            for (int side = -1; side <= 1; side += 2) {
                Vector3f[] pts = new Vector3f[8];
                for (int i = 0; i < pts.length; i++) {
                    float u = i / 7f, a = -.5f + u * 3.6f, r = (.30f + .16f * u) * s;
                    pts[i] = new Vector3f(side * (.42f + .34f * sin(u * 2.4f)) * s, .66f * s + r * cos(a) * .9f - .2f * s, -.12f * s - r * sin(a));
                }
                Blocky.limb(c, ps.last(), pts, .21f * s, .055f * s, light, 0xFFB8A280, seed + side);
            }
        }
        VertexConsumer c = white(b);
        SKULL.draw(c, ps.last(), k, light, -1);
        ps.pushPose();
        ps.translate(0, 3.5f * k, -.5f * k);
        ps.mulPose(Axis.XP.rotation(jaw));
        ps.translate(0, -5.5f * k, 5.5f * k);
        JAW.draw(c, ps.last(), k, light, -1);
        ps.popPose();
        if (fire <= .01f) {
            return;
        }
        c = white(b);
        for (int side = -1; side <= 1; side += 2) {
            Blocky.box(c, ps.last(), side * 3.5f * k, 8.4f * k, 3.4f * k, 1.1f * k, 1.1f * k, .6f * k, FULL, HOT, 0);
            Blocky.box(c, ps.last(), side * 3.5f * k, 8.4f * k, 3.2f * k, 1.7f * k, 1.6f * k, .5f * k, FULL, BLOOD, 0);
        }
        // Flames out of its sockets, a cube at a time
        c = white(b);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 6; i++) {
                float t = (age * .09f + i / 6f + side * .1f) % 1, h = (1.5f - 1.3f * t) * k * fire;
                Blocky.box(c, ps.last(), (side * (3.6f + 1.5f * t) + .5f * sin(age * .5f + i * 2)) * k, (8.6f + 8 * t) * k, (6.2f - 5 * t) * k, h, h, h, FULL, ember(t), 0);
            }
        }
    }

    // ---------------------------------------------------------------- Bone Lance, Bone Volley

    /** A spear flying along +Y, its middle on the origin, {@code length} long: a shaft of long bones bound with sinew, a barbed blade; {@code big} false: a mere splinter. */
    public static void lance(PoseStack ps, MultiBufferSource b, int light, float length, boolean big, float age, int seed) {
        PoseStack.Pose p = ps.last();
        float l = length / 2;
        VertexConsumer c = bone(b);
        if (!big) {
            Blocky.spike(c, p, new Vector3f(0, -l * .7f, 0), new Vector3f(0, l, 0), .19f, new Vector3f((hash(seed) - .5f) * .1f, 0, 0), light, -1, seed);
            Blocky.spike(c, p, new Vector3f(0, -l * .7f, 0), new Vector3f(.03f, -l, .02f), .16f, NONE, light, OLD, seed + 3);
        } else {
            // Two bones end to end, bound where they meet
            Blocky.bone(c, p, new Vector3f(0, -l, 0), new Vector3f(0, -l * .28f, 0), .16f, light, OLD, seed);
            Blocky.bone(c, p, new Vector3f(0, -l * .30f, 0), new Vector3f(0, l * .36f, 0), .17f, light, -1, seed + 1);
            // The blade, two pixels thick, stepping in to its point
            int[] wide = {3, 7, 9, 8, 7, 6, 5, 4, 3, 2, 1};
            for (int i = 0; i < wide.length; i++) {
                float y = l * .34f + (i + .5f) * PX * 1.35f;
                Blocky.box(c, p, 0, y, 0, wide[i] * PX * .5f, PX * .70f, PX, light, i % 2 == 0 ? -1 : 0xFFF4ECD8, seed + i);
                Blocky.box(c, p, 0, y, 0, PX * .75f, PX * .70f, PX * 1.6f, light, 0xFFE0D4B4, seed + i + 20);
            }
            for (int s = -1; s <= 1; s += 2) {
                Blocky.spike(c, p, new Vector3f(s * .22f, l * .46f, 0), new Vector3f(s * .42f, l * .20f, 0), .12f, NONE, light, OLD, seed + s);
                Blocky.spike(c, p, new Vector3f(0, l * .40f, s * .08f), new Vector3f(0, l * .16f, s * .30f), .10f, NONE, light, OLD, seed + s + 4);
            }
            c = white(b);
            for (int i = 0; i < 4; i++) {
                Blocky.box(c, p, 0, -l * .29f + (i - 1.5f) * PX * 1.3f, 0, .135f - .01f * (i % 2), PX * .5f, .135f - .01f * (i % 2), light, i % 2 == 0 ? 0xFF7A1822 : 0xFF56101A, 0);
            }
            c = marrow(b);
            Blocky.beam(c, p, new Vector3f(0, -l * .9f, 0), new Vector3f(0, l * .3f, 0), .18f, 0, FULL, seen(.7f + .3f * sin(age * .7f)), seed);
        }
        // Behind it, cubes of crimson light burning out
        c = white(b);
        int n = big ? 16 : 7;
        for (int i = 0; i < n; i++) {
            float t = (i + age * .8f % 1) / n, r = (big ? .22f : .08f) * (.3f + t), a = i * 2.4f + age * .2f, h = (big ? 2.2f : 1.4f) * PX * (1 - t * .8f) * .6f;
            Blocky.box(c, p, cos(a) * r, -l - t * (big ? 2.2f : 1f), sin(a) * r, h, h * 1.7f, h, FULL, ember(t), 0);
        }
    }

    // ---------------------------------------------------------------- Bone Spikes, Ossuary

    /** One spike of a field: where it stands, how tall, how much of it is out (0 to 1), how it leans, its cracks' heat, its seed. */
    public record Spike(float x, float z, float height, float up, float leanX, float leanZ, float hot, int seed) {}

    /** Clusters of spikes bursting out of broken earth: a tall one, three lesser ones leaning off it, chips at its foot. */
    public static void field(PoseStack ps, MultiBufferSource b, int light, List<Spike> spikes) {
        for (int i = 0; i < spikes.size(); i++) {
            Spike s = spikes.get(i);
            grave(ps, b, s.x, .003f * (i % 5), s.z, .95f * Math.min(1, s.up * 1.4f), s.hot, s.seed & 3, light);
        }
        PoseStack.Pose p = ps.last();
        VertexConsumer c = bone(b);
        for (Spike s : spikes) {
            for (int k = 0; k < 4; k++) {
                float h1 = hash(s.seed + k * 5), a = k * 2.1f + s.seed, height = s.height * (k == 0 ? 1 : .34f + .28f * h1), off = k == 0 ? 0 : .26f + .12f * h1;
                float ox = cos(a) * off, oz = sin(a) * off, lx = s.leanX + ox * 1.1f, lz = s.leanZ + oz * 1.1f, drop = height * (1 - s.up);
                if (height * s.up < .06f) {
                    continue;
                }
                Blocky.spike(c, p, new Vector3f(s.x + ox, -drop - .08f, s.z + oz), new Vector3f(s.x + ox + lx * height, height - drop, s.z + oz + lz * height), k == 0 ? .44f : .28f,
                        new Vector3f(-lx * .25f * height, 0, -lz * .25f * height), light, k == 0 ? -1 : 0xFFECE2CC, s.seed + k * 11);
            }
            // Splinters lying at its foot
            for (int k = 0; k < 4; k++) {
                float a = hash(s.seed + k * 9) * Mth.TWO_PI, r = .45f + .3f * hash(s.seed + k * 9 + 1);
                Blocky.box(c, p, s.x + cos(a) * r, PX * .6f, s.z + sin(a) * r, PX * (1 + k % 2), PX * .6f * s.up, PX * (2 - k % 2), light, OLD, k);
            }
        }
        c = marrow(b);
        for (Spike s : spikes) {
            float drop = s.height * (1 - s.up);
            if (s.hot > .05f && s.up > .2f) {
                Blocky.spike(c, p, new Vector3f(s.x, -drop - .08f, s.z), new Vector3f(s.x + s.leanX * s.height, s.height - drop, s.z + s.leanZ * s.height), .44f,
                        new Vector3f(-s.leanX * .25f * s.height, 0, -s.leanZ * .25f * s.height), FULL, seen(s.hot), s.seed);
            }
        }
    }

    // ---------------------------------------------------------------- Spine Whip

    /** A spine lashing along {@code pts}: a vertebra at each, ribs off the first ones, a barbed sting at its end, the marrow alight between them. */
    public static void whip(PoseStack ps, MultiBufferSource b, int light, Vector3f[] pts, float age, int seed) {
        PoseStack.Pose p = ps.last();
        int n = pts.length - 1;
        VertexConsumer c = bone(b);
        Vector3f up = new Vector3f(0, 1, 0);
        for (int i = 1; i < n; i++) {
            Vector3f along = new Vector3f(pts[i + 1]).sub(pts[i - 1]);
            if (along.lengthSquared() < 1.0E-6f) {
                continue;
            }
            along.normalize();
            float s = .56f - .30f * i / n;
            Blocky.vertebra(c, p, pts[i], along, up, s, light, i % 2 == 0 ? -1 : 0xFFF0E8D2, seed + i);
            if (i < n * .5f && i % 2 == 0) {
                // Broken ribs
                Vector3f x = new Vector3f(along).cross(up).normalize();
                for (int side = -1; side <= 1; side += 2) {
                    Vector3f a = new Vector3f(x).mul(side * s * .55f).add(pts[i]), m = new Vector3f(x).mul(side * s * .95f).add(pts[i]).add(0, -s * .35f, 0), e = new Vector3f(x).mul(side * s * .75f).add(pts[i]).add(0, -s * .85f, 0);
                    Blocky.limb(c, p, new Vector3f[]{a, m, e}, s * .20f, s * .12f, light, OLD, seed + i * 3 + side);
                }
            }
        }
        Vector3f tip = new Vector3f(pts[n]).sub(pts[n - 1]);
        if (tip.lengthSquared() > 1.0E-6f) {
            tip.normalize();
            Vector3f end = new Vector3f(tip).mul(1.1f).add(pts[n]);
            Blocky.spike(c, p, pts[n - 1], end, .25f, new Vector3f(0, .1f, 0), light, -1, seed);
            Vector3f x = new Vector3f(tip).cross(up).normalize();
            for (int side = -1; side <= 1; side += 2) {
                Vector3f at = new Vector3f(pts[n - 1]).lerp(end, .45f);
                Blocky.spike(c, p, at, new Vector3f(x).mul(side * .30f).add(new Vector3f(tip).mul(-.30f)).add(at), .11f, NONE, light, OLD, seed + side);
            }
        }
        c = white(b);
        Blocky.limb(c, p, pts, .13f, .06f, FULL, Blocky.shade(BLOOD, .8f + .2f * sin(age * .8f)), seed);
    }

    // ---------------------------------------------------------------- Rib Cage

    /** A cage of ribs, {@code w} from its middle to its sides, {@code h} high and {@code length} long, {@code closed} (0 to 1), its spine and skull locking over it once it is; {@code hot}: the ground's cracks. */
    public static void cage(PoseStack ps, MultiBufferSource b, int light, float w, float h, float length, int ribs, float closed, float hot, float age, int seed) {
        grave(ps, b, 0, 0, 0, w * 1.5f + .9f, hot, seed & 3, light);
        PoseStack.Pose p = ps.last();
        clods(b, p, -w, 0, length * .5f, 7, seed, light);
        clods(b, p, w, 0, length * .5f, 7, seed + 50, light);
        VertexConsumer c = bone(b);
        for (int k = 0; k < ribs; k++) {
            float z = -length * .5f + length * k / (ribs - 1f), rib = 1 + .14f * sin(k * Mth.PI / (ribs - 1f));
            for (int side = -1; side <= 1; side += 2) {
                Vector3f[] pts = new Vector3f[9];
                for (int i = 0; i < pts.length; i++) {
                    float u = i / 8f, a = u * Mth.HALF_PI * closed;
                    pts[i] = new Vector3f(side * (w * rib * cos(a) + .28f * sin(u * Mth.PI) * closed), -.3f + (h + .35f) * sin(a), z + .1f * side * sin(u * Mth.PI));
                }
                Blocky.limb(c, p, pts, .28f, .15f, light, (k + side) % 2 == 0 ? -1 : 0xFFEEE4CC, seed + k * 5 + side);
                Blocky.box(c, p, pts[0].x, .02f, pts[0].z, .19f, .12f, .19f, light, OLD, seed + k);
                // A spur off its outside
                Vector3f out = new Vector3f(side * .34f, .16f, 0).add(pts[4]);
                Blocky.spike(c, p, pts[4], out, .13f, NONE, light, OLD, seed + k + 30);
            }
        }
        float locked = Mth.clamp((closed - .8f) / .2f, 0, 1);
        if (locked > 0) {
            for (int k = 0; k < ribs + 3; k++) {
                float z = -length * .62f + length * 1.16f * k / (ribs + 2f);
                Blocky.vertebra(c, p, new Vector3f(0, h + .12f, z), new Vector3f(0, 0, 1), new Vector3f(0, 1, 0), .56f * locked, light, -1, seed + k);
            }
            Vector3f[] tail = {new Vector3f(0, h + .12f, -length * .62f), new Vector3f(0, h * .85f, -length * .62f - .35f * locked), new Vector3f(0, h * .55f, -length * .62f - .45f * locked)};
            Blocky.limb(c, p, tail, .2f, .1f, light, OLD, seed);
        }
        c = marrow(b);
        for (int k = 0; k < ribs; k++) {
            float z = -length * .5f + length * k / (ribs - 1f), rib = 1 + .14f * sin(k * Mth.PI / (ribs - 1f));
            for (int side = -1; side <= 1; side += 2) {
                float a = .5f * Mth.HALF_PI * closed;
                Blocky.beam(c, p, new Vector3f(side * w * rib, 0, z), new Vector3f(side * (w * rib * cos(a) + .2f * closed), (h + .35f) * sin(a) - .3f, z), .27f, 0, FULL, seen(hot * .8f), seed + k);
            }
        }
        if (locked > .3f) {
            ps.pushPose();
            ps.translate(0, h - .20f, length * .5f + .16f);
            ps.mulPose(Axis.XP.rotation(.35f));
            skull(ps, b, light, .62f * locked, .12f + .1f * sin(age * .2f), locked, true, age, seed);
            ps.popPose();
        }
    }

    // ---------------------------------------------------------------- Colossal Spike

    /** The spike as tall as a house, {@code h} high, {@code risen} (0 to 1): a spire of bone, buttresses clasping it, skulls caught in it, a ring of lesser spikes; {@code hot}: the ground's cracks. */
    public static void colossus(PoseStack ps, MultiBufferSource b, int light, float h, float risen, float hot, float size, float age, int seed) {
        grave(ps, b, 0, 0, 0, 4.2f * size, hot, seed & 3, light);
        for (int k = 0; k < 6; k++) {
            float a = k * Mth.TWO_PI / 6 + .4f;
            grave(ps, b, cos(a) * 3.1f, .004f * (k % 3 + 1), sin(a) * 3.1f, 1.7f * size, hot * .7f, k, light);
        }
        if (risen <= 0) {
            return;
        }
        PoseStack.Pose p = ps.last();
        clods(b, p, 0, 0, 3.2f, 22, seed, light);
        float a0 = hash(seed) * Mth.TWO_PI, lx = cos(a0) * .10f * h, lz = sin(a0) * .10f * h, drop = h * (1 - risen);
        VertexConsumer c = bone(b);
        // The spire: courses of bone, each turned a little on the one below, a rim of teeth where they step in
        int n = Math.round(h * 1.5f);
        for (int k = 0; k < n; k++) {
            float t = k / (float) n, t1 = (k + 1f) / n, w = 1.42f * (float) Math.pow(1 - t, .82) + .05f, y0 = t * h * 1.06f - .06f * h - drop, y1 = t1 * h * 1.06f - .06f * h - drop;
            if (y1 < -.3f) {
                continue;
            }
            float q = t * t, tw = k * .21f + seed;
            Vector3f x = new Vector3f(cos(tw), 0, sin(tw)), z = new Vector3f(-sin(tw), 0, cos(tw)).negate(), y = new Vector3f(0, 1, 0);
            z = new Vector3f(x).cross(y);
            Blocky.box(c, p, lx * q, (y0 + y1) / 2, lz * q, x, y, z, w, (y1 - y0) / 2 + .02f, w * .9f, hash(seed + k), k * .5f, true, true, light, Blocky.shade(-1, .84f + .16f * t + .06f * (k % 2)));
            if (k % 3 == 1 && t < .8f) {
                for (int i = 0; i < 4; i++) {
                    float b0 = tw + i * Mth.HALF_PI + .785f;
                    Vector3f from = new Vector3f(lx * q + cos(b0) * w * 1.15f, y0, lz * q + sin(b0) * w * 1.15f);
                    Blocky.spike(c, p, from, new Vector3f(cos(b0) * w * .55f, .55f + w * .5f, sin(b0) * w * .55f).add(from), .22f + .16f * w, NONE, light, OLD, seed + k * 7 + i);
                }
            }
        }
        // Great ribs clasping its foot
        for (int k = 0; k < 6; k++) {
            float a = a0 + k * Mth.TWO_PI / 6 + .3f, y = h * (.34f + .12f * hash(seed + k)) * risen;
            Vector3f[] pts = {new Vector3f(cos(a) * 3.0f, -.4f, sin(a) * 3.0f), new Vector3f(cos(a) * 3.1f, y * .3f, sin(a) * 3.1f), new Vector3f(cos(a) * 2.6f, y * .68f, sin(a) * 2.6f),
                    new Vector3f(cos(a + .12f) * 1.8f, y * .95f, sin(a + .12f) * 1.8f), new Vector3f(cos(a + .2f) * .95f, y * 1.12f, sin(a + .2f) * .95f)};
            Blocky.limb(c, p, pts, .46f, .20f, light, k % 2 == 0 ? -1 : 0xFFEEE4CC, seed + k);
        }
        // The ring of lesser spikes, leaning out
        for (int k = 0; k < 12; k++) {
            float a = a0 + k * Mth.TWO_PI / 12 + hash(seed + k) * .3f, r = 3.3f + hash(seed + k + 9), sh = (1.3f + 1.9f * hash(seed + k + 19)) * Mth.clamp(risen * 1.4f - .2f, 0, 1);
            if (sh > .1f) {
                Blocky.spike(c, p, new Vector3f(cos(a) * r, -.2f, sin(a) * r), new Vector3f(cos(a) * (r + .8f), sh, sin(a) * (r + .8f)), .50f, NONE, light, 0xFFECE2CC, seed + k * 3);
            }
        }
        c = marrow(b);
        for (int k = 0; k < Math.min(n, 7); k++) {
            float t = k / (float) n, t1 = (k + 1f) / n, w = 1.42f * (float) Math.pow(1 - t, .82) + .055f, y0 = t * h * 1.06f - .06f * h - drop, y1 = t1 * h * 1.06f - .06f * h - drop, tw = k * .21f + seed, q = t * t;
            if (y1 < 0) {
                continue;
            }
            Vector3f x = new Vector3f(cos(tw), 0, sin(tw)), y = new Vector3f(0, 1, 0);
            Blocky.box(c, p, lx * q, (y0 + y1) / 2, lz * q, x, y, new Vector3f(x).cross(y), w + .006f, (y1 - y0) / 2, w * .9f + .006f, hash(seed + k), k * .5f, true, false, FULL,
                    seen((.25f + .75f * hot) * (1 - k / 7f) * (.7f + .3f * sin(age * .3f - k))));
        }
        // Skulls caught in it
        for (int k = 0; k < 4; k++) {
            float t = .16f + k * .13f, y = t * h - drop, w = 1.42f * (float) Math.pow(1 - t, .82) + .05f, a = a0 + 1 + k * 1.9f;
            if (y < .1f) {
                continue;
            }
            ps.pushPose();
            ps.translate(lx * t * t + cos(a) * w * .95f, y, lz * t * t + sin(a) * w * .95f);
            ps.mulPose(Axis.YP.rotation(-a + Mth.HALF_PI));
            ps.mulPose(Axis.XP.rotation(-.15f));
            skull(ps, b, light, .95f - .13f * k, .35f, .4f + .6f * hot, k == 1, age, seed + k);
            ps.popPose();
        }
    }

    // ---------------------------------------------------------------- Skeletal Grasp

    /** A giant's hand out of the ground, its wrist {@code wrist} up, {@code s} from wrist to knuckles, closing by {@code curl}; a broken shackle on its forearm; {@code hot}: the ground's cracks, {@code open}: how wide. */
    public static void grasp(PoseStack ps, MultiBufferSource b, int light, float wrist, float s, float curl, float hot, float open, int seed) {
        grave(ps, b, 0, 0, -.35f, open, hot, seed & 3, light);
        PoseStack.Pose p = ps.last();
        clods(b, p, 0, -.5f, 1.1f * s * .6f, 14, seed, light);
        VertexConsumer c = bone(b);
        for (int side = -1; side <= 1; side += 2) {
            Blocky.bone(c, p, new Vector3f(side * .32f * s, wrist - 2.8f * s, -.9f), new Vector3f(side * .20f * s, wrist - .3f * s, -.05f), .19f * s, light, side < 0 ? -1 : 0xFFEEE4CC, seed + side);
        }
        ps.pushPose();
        ps.translate(0, wrist, 0);
        // Tilted back as it opens, upright as it closes
        ps.mulPose(Axis.XP.rotation(-.35f * (1 - curl)));
        Blocky.hand(c, ps.last(), s, curl, light, -1, seed);
        ps.popPose();
        // The shackle it broke, its chain hanging
        c = b.getBuffer(RenderType.entityCutoutNoCull(BONE));
        float y = wrist - .95f * s;
        if (y > -.4f) {
            float z = -.05f - .85f * (.65f * s) / (2.5f * s), r = .44f * s;
            for (int k = 0; k < 8; k++) {
                float a = k * Mth.TWO_PI / 8;
                if (k == 2) {
                    continue;
                }
                Vector3f x = new Vector3f(-sin(a), 0, cos(a)), up = new Vector3f(0, 1, 0);
                Blocky.box(c, p, cos(a) * r, y, z + sin(a) * r * .7f, x, up, new Vector3f(x).cross(up), r * .40f, .11f * s, .055f * s, .1f * k, 0, true, true, light, k % 2 == 0 ? 0xFF5A5C66 : 0xFF6C6E78);
            }
            for (int k = 0; k < 6; k++) {
                float ly = y - .12f * s - k * .20f * s;
                if (ly < .02f) {
                    break;
                }
                Blocky.box(c, p, r * .9f + .02f * sin(k), ly, z + .30f * s, k % 2 == 0 ? .075f * s : .03f * s, .11f * s, k % 2 == 0 ? .03f * s : .075f * s, light, 0xFF62646E, k);
            }
        }
    }

    // ---------------------------------------------------------------- Bone Tempest

    /** One piece whirling in the tempest: where it is, how it lies (a unit vector) and what it is (0 a bone, 1 a skull, 2 a rib, 3 a splinter). */
    public record Piece(Vector3f at, Vector3f along, int kind, int seed) {}

    /** Bones, ribs, splinters and skulls whirling round someone, {@code radius} of crimson at their feet, {@code k} strong. */
    public static void tempest(PoseStack ps, MultiBufferSource b, int light, List<Piece> pieces, float radius, float k, float age) {
        ring(ps, b, .05f, radius * 1.18f, -age * .1f, .8f * k);
        ring(ps, b, .055f, radius * .62f, age * .13f, .5f * k);
        PoseStack.Pose p = ps.last();
        VertexConsumer c = bone(b);
        for (Piece q : pieces) {
            Vector3f d = new Vector3f(q.along).mul(.30f + .14f * hash(q.seed + 3)), a = new Vector3f(q.at).sub(d), e = new Vector3f(q.at).add(d);
            if (q.kind == 0) {
                Blocky.bone(c, p, a, e, .11f + .04f * hash(q.seed), light, hash(q.seed + 1) < .3f ? OLD : -1, q.seed);
            } else if (q.kind == 2) {
                Vector3f bow = Blocky.frame(q.along)[0].mul(.16f);
                Blocky.limb(c, p, new Vector3f[]{a, new Vector3f(q.at).add(bow), e}, .10f, .06f, light, 0xFFEEE4CC, q.seed);
            } else if (q.kind == 3) {
                Blocky.spike(c, p, a, q.at, .10f, NONE, light, OLD, q.seed);
            }
        }
        for (Piece q : pieces) {
            if (q.kind == 1) {
                ps.pushPose();
                ps.translate(q.at.x, q.at.y - .24f, q.at.z);
                ps.mulPose(Axis.YP.rotation((float) Mth.atan2(q.along.x, q.along.z)));
                skull(ps, b, light, .52f, .25f + .25f * sin(age * .5f + q.seed), k, false, age + q.seed, q.seed);
                ps.popPose();
            }
        }
        c = white(b);
        for (int i = 0; i < pieces.size(); i += 2) {
            // Embers trailing off them
            Piece q = pieces.get(i);
            for (int j = 1; j < 4; j++) {
                float a = (float) Mth.atan2(q.at.z, q.at.x) - j * .09f, r = Mth.sqrt(q.at.x * q.at.x + q.at.z * q.at.z), h = PX * (.8f - .2f * j) * k;
                Blocky.box(c, p, cos(a) * r, q.at.y, sin(a) * r, h, h, h, FULL, ember(j * .26f), 0);
            }
        }
    }

    // ---------------------------------------------------------------- Bone Ward

    /** A shield of bone, 15 x 19 x 4, seen from its front: a rim of bone, a skull in relief, a drop of marrow at its foot. */
    private static final Sculpt SHIELD = Sculpt.of(15, 19, 4, (x, y, z) -> {
        float dx = Math.abs(x - 7), half = y > 15 ? 7 - (y - 15) * .3f - (dx < 2 ? 0 : 0) : y > 8 ? 7.2f : 7.2f - (8 - y) * (8 - y) * .11f;
        if (dx > half || y == 18 && dx > 1 && dx < 5) {
            return 0;
        }
        boolean rim = dx > half - 1.4f || y > 15 || y < 2;
        if (z == 0) {
            return rim || (x + y) % 5 != 0 ? ivory(x, y, z, 20) : 0xFF9A8C6C;
        }
        if (z == 1) {
            return rim ? 0xFFDCD2B2 : (x + y / 3) % 4 == 0 ? 0xFFAA9C78 : ivory(x, y, 0, 21);
        }
        if (rim) {
            return z == 2 ? 0xFFF2ECD8 : 0;
        }
        // The skull
        boolean head = y >= 7 && y <= 14 && dx < 4.5f - (y > 13 ? 1.5f : 0) || y >= 5 && y < 7 && dx < 2.6f;
        if (!head) {
            return y >= 2 && y <= 3 && dx < 1 ? 0xFEE02838 : 0;
        }
        boolean eye = dx > .8f && dx < 3.4f && y >= 9 && y <= 11 && !(y == 11 && dx < 2);
        if (eye) {
            return z == 2 && y == 10 ? 0xFEFF7A5A : z == 2 ? 0xFE96101E : 0;
        }
        if (dx < 1 && y == 8 || y < 7 && x % 2 == 0 && z == 3) {
            return z == 2 ? 0xFF3A2620 : 0;
        }
        return z == 2 || y > 11 || dx > 3 || y < 9 ? ivory(x, y, z, 22) : 0;
    });

    /** One shield of the ward, its middle on the origin, its front to +Z, two spikes at its shoulders. */
    public static void shield(PoseStack ps, MultiBufferSource b, int light, float s, int seed) {
        ps.pushPose();
        ps.scale(s, s, s);
        VertexConsumer c = bone(b);
        for (int side = -1; side <= 1; side += 2) {
            Blocky.spike(c, ps.last(), new Vector3f(side * .30f, .42f, 0), new Vector3f(side * .46f, .80f, .05f), .12f, NONE, light, OLD, seed + side);
            Blocky.spike(c, ps.last(), new Vector3f(side * .40f, .05f, 0), new Vector3f(side * .62f, -.06f, .04f), .10f, NONE, light, OLD, seed + side + 5);
        }
        ps.translate(0, -9.5f * PX * .82f, 0);
        SHIELD.draw(white(b), ps.last(), PX * .82f, light, -1);
        ps.popPose();
    }

    // ---------------------------------------------------------------- Bone Nova

    /** Spikes bursting out of someone every way: each its own way ({@code dirs}, unit vectors) and as long as its {@code lens}, from {@code h} up; {@code out} of them shown. */
    public static void nova(PoseStack ps, MultiBufferSource b, int light, Vector3f[] dirs, float[] lens, float h, float out, float age, int seed) {
        PoseStack.Pose p = ps.last();
        VertexConsumer c = bone(b);
        for (int i = 0; i < dirs.length; i++) {
            Vector3f from = new Vector3f(dirs[i]).mul(.28f).add(0, h, 0), tip = new Vector3f(dirs[i]).mul(.28f + lens[i]).add(0, h, 0);
            Blocky.spike(c, p, from, tip, .20f + .13f * hash(seed + i + 50), new Vector3f(0, .05f * lens[i], 0), light, i % 3 == 0 ? OLD : -1, seed + i);
            if (i % 2 == 0 && lens[i] > .5f) {
                Vector3f at = new Vector3f(from).lerp(tip, .45f), side = Blocky.frame(dirs[i])[0].mul(i % 4 == 0 ? .28f : -.28f).add(new Vector3f(dirs[i]).mul(.22f)).add(at);
                Blocky.spike(c, p, at, side, .11f, NONE, light, OLD, seed + i + 90);
            }
        }
        c = marrow(b);
        for (int i = 0; i < dirs.length; i += 2) {
            Vector3f from = new Vector3f(dirs[i]).mul(.28f).add(0, h, 0), tip = new Vector3f(dirs[i]).mul(.28f + lens[i]).add(0, h, 0);
            Blocky.spike(c, p, from, tip, .20f + .13f * hash(seed + i + 50), new Vector3f(0, .05f * lens[i], 0), FULL, seen(.8f * out), seed + i);
        }
        ring(ps, b, .05f, 1 + 2.4f * out, age * .05f, .9f * out);
    }
}
