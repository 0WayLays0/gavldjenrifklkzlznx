package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The rings of the Rings, built as Minecraft builds: hoops of square blocks of dark bronze, a rail of gold along either edge,
 * a line of fire inlaid round the middle, four gold clasps each with an ember set in it. And their fire: the toothed blade
 * of it round a ring that spins, beams, sparks that are small cubes, shockwaves and the spells' circles on the ground.
 */
public final class RingArt {
    public static final ResourceLocation BRONZE = tex("bronze"), GOLD_FACE = tex("gold"), EMBER_FACE = tex("ember");
    private static final ResourceLocation DISC = tex("disc"), SHOCK = tex("shock");
    private static final ResourceLocation[] SEALS = {tex("seal_1"), tex("seal_2"), tex("seal_3"), tex("seal_4"), tex("seal_5"), tex("seal_6"), tex("seal_7")};
    public static final int CRIMSON = 0xFF4A34, EMBER = 0xFFA046, GOLD = 0xFFD27A, HOT = 0xFFF0D2;
    private static final int FULL = LightTexture.FULL_BRIGHT, WHITE = 0xFFFFFFFF;

    private RingArt() {}

    private static ResourceLocation tex(String name) {
        return ArcanesOublies.id("textures/entity/rings/" + name + ".png");
    }

    private static VertexConsumer solid(MultiBufferSource b, ResourceLocation t) {
        return b.getBuffer(RenderType.entityCutoutNoCull(t));
    }

    /** Two unit vectors square to {@code axis} and to each other, {@code u x v = axis}, then the axis made unit. */
    public static Vector3f[] plane(Vector3f axis) {
        Vector3f n = new Vector3f(axis).normalize();
        Vector3f u = Math.abs(n.y) < .95f ? new Vector3f(n).cross(0, 1, 0).normalize() : new Vector3f(1, 0, 0).cross(n).normalize();
        return new Vector3f[]{u, new Vector3f(n).cross(u).normalize(), n};
    }

    /**
     * A ring at {@code at}, its hole along {@code axis}: {@code r} from its middle to its metal, the metal {@code w} wide along the axis, turned {@code spin}
     * (radians); its fire {@code heat} strong (0 to 1). Small ones (on the forearms) are plainer.
     */
    public static void ring(PoseStack ps, MultiBufferSource b, Vector3f at, Vector3f axis, float r, float w, float spin, float heat, int light) {
        if (r < .02f || w < .004f) {
            return;
        }
        PoseStack.Pose p = ps.last();
        boolean small = r < .24f;
        int segs = small ? 10 : r < 1 ? 16 : r < 2.5f ? 20 : 28;
        Vector3f[] f = plane(axis);
        Vector3f n = f[2];
        float thick = w * .30f, half = r * (float) Math.tan(Math.PI / segs) + thick * .30f;
        VertexConsumer bronze = solid(b, BRONZE);
        for (int i = 0; i < segs; i++) {
            Vector3f out = out(f, spin + i * Mth.TWO_PI / segs), along = new Vector3f(n).cross(out);
            // (every other block a hair thinner: two that overlap would fight for the same faces)
            float k = i % 2 == 0 ? 1 : .96f;
            Blocky.box(bronze, p, at.x + out.x * r, at.y + out.y * r, at.z + out.z * r, out, along, new Vector3f(out).cross(along), thick * k, half, w * .42f * k, i * .3125f % 1, i * .4375f % 1, true,
                    false, light, WHITE);
        }
        if (!small) {
            VertexConsumer gold = solid(b, GOLD_FACE);
            for (int i = 0; i < segs; i++) {
                Vector3f out = out(f, spin + i * Mth.TWO_PI / segs), along = new Vector3f(n).cross(out), z = new Vector3f(out).cross(along);
                float k = i % 2 == 0 ? 1 : .97f;
                for (int s = -1; s <= 1; s += 2) {
                    float o = s * w * .43f;
                    Blocky.box(gold, p, at.x + out.x * r + n.x * o, at.y + out.y * r + n.y * o, at.z + out.z * r + n.z * o, out, along, z, thick * 1.18f * k, half, w * .09f * k, i * .25f % 1, 0, true, false,
                            light, WHITE);
                }
                if (i % (segs / 4) == 0) {
                    Blocky.box(gold, p, at.x + out.x * r, at.y + out.y * r, at.z + out.z * r, out, along, z, thick * 1.55f, w * .36f, w * .60f, .1f, .2f, true, true, light, WHITE);
                }
            }
        }
        VertexConsumer fire = solid(b, EMBER_FACE);
        float flow = -spin * .7f;
        for (int i = 0; i < segs; i++) {
            Vector3f out = out(f, spin + i * Mth.TWO_PI / segs), along = new Vector3f(n).cross(out), z = new Vector3f(out).cross(along);
            boolean clasp = !small && i % (segs / 4) == 0;
            float k = i % 2 == 0 ? 1 : .98f;
            int col = Blocky.shade(WHITE, Mth.lerp(heat, .28f, 1));
            Blocky.box(fire, p, at.x + out.x * r, at.y + out.y * r, at.z + out.z * r, out, along, z, thick * (clasp ? 1.75f : 1.10f) * k, clasp ? w * .16f : half, w * (clasp ? .16f : .09f) * k, .3f, flow + i * .25f,
                    true, clasp, FULL, col);
        }
        if (heat > .05f && !small) {
            // The glow round it: the same hoop a little larger, in light
            VertexConsumer glow = BossMesh.light(b, EMBER_FACE);
            int col = BossMesh.glow(WHITE, .13f * heat);
            for (int i = 0; i < segs; i++) {
                Vector3f out = out(f, spin + i * Mth.TWO_PI / segs), along = new Vector3f(n).cross(out);
                Blocky.box(glow, p, at.x + out.x * r, at.y + out.y * r, at.z + out.z * r, out, along, new Vector3f(out).cross(along), thick * 1.9f, half, w * .72f, .3f, flow + i * .25f, true, false, FULL, col);
            }
        }
    }

    private static Vector3f out(Vector3f[] f, float a) {
        float c = Mth.cos(a), s = Mth.sin(a);
        return new Vector3f(f[0].x * c + f[1].x * s, f[0].y * c + f[1].y * s, f[0].z * c + f[1].z * s);
    }

    /** The same hoop in light alone, {@code k} strong: the trace a ring leaves behind it. */
    public static void ghost(PoseStack ps, MultiBufferSource b, Vector3f at, Vector3f axis, float r, float w, float spin, float k) {
        if (k <= .02f) {
            return;
        }
        Vector3f[] f = plane(axis);
        VertexConsumer c = BossMesh.light(b, EMBER_FACE);
        int col = BossMesh.glow(WHITE, k);
        float half = r * (float) Math.tan(Math.PI / 16);
        for (int i = 0; i < 16; i++) {
            Vector3f out = out(f, spin + i * Mth.TWO_PI / 16), along = new Vector3f(f[2]).cross(out);
            Blocky.box(c, ps.last(), at.x + out.x * r, at.y + out.y * r, at.z + out.z * r, out, along, new Vector3f(out).cross(along), w * .3f, half, w * .4f, .3f, i * .25f, true, false, FULL, col);
        }
    }

    /** The toothed blade of fire round a spinning ring, {@code r} from its middle to its teeth. */
    public static void blade(PoseStack ps, MultiBufferSource b, Vector3f at, Vector3f axis, float r, float spin, float k) {
        picture(ps, b, DISC, at, axis, r, spin, k, 0);
    }

    /** A picture across {@code axis}: in light {@code k} strong, and as it is ({@code see}, 0 to 1). */
    private static void picture(PoseStack ps, MultiBufferSource b, ResourceLocation t, Vector3f at, Vector3f axis, float r, float spin, float k, float see) {
        if (r < .02f) {
            return;
        }
        Vector3f[] f = plane(axis);
        Vector3f u = out(f, spin), v = out(f, spin + Mth.HALF_PI);
        if (see > .02f) {
            BossMesh.plate(BossMesh.see(b, t), ps.last(), at, u, v, r * 2, BossMesh.argb(0xFFFFFF, Math.min(1, see)), FULL);
        }
        if (k > .02f) {
            BossMesh.plate(BossMesh.light(b, t), ps.last(), at, u, v, r * 2, BossMesh.glow(0xFFFFFF, Math.min(1, k)), FULL);
        }
    }

    /** The circle of the spell that takes {@code n} rings, standing across {@code axis} at {@code at}. */
    public static void seal(PoseStack ps, MultiBufferSource b, int n, Vector3f at, Vector3f axis, float r, float spin, float there, float lit) {
        picture(ps, b, SEALS[Mth.clamp(n, 1, 7) - 1], at, axis, r, spin, lit, there);
    }

    /** That circle lying on the ground, {@code y} above the origin. */
    public static void floor(PoseStack ps, MultiBufferSource b, int n, float y, float r, float spin, float there, float lit) {
        ResourceLocation t = SEALS[Mth.clamp(n, 1, 7) - 1];
        if (r < .02f) {
            return;
        }
        if (there > .02f) {
            BossMesh.pool(BossMesh.ground(b, t), ps.last(), 0, y, 0, r * 2, spin, BossMesh.argb(0xFFFFFF, Math.min(1, there)), FULL);
        }
        if (lit > .02f) {
            BossMesh.pool(BossMesh.light(b, t), ps.last(), 0, y + .012f, 0, r * 2, spin, BossMesh.glow(0xFFFFFF, Math.min(1, lit)), FULL);
        }
    }

    /** A shockwave running out over the ground, {@code r} round. */
    public static void shock(PoseStack ps, MultiBufferSource b, float y, float r, float k) {
        if (k > .02f && r > .02f) {
            BossMesh.pool(BossMesh.light(b, SHOCK), ps.last(), 0, y, 0, r * 2, r * .1f, BossMesh.glow(0xFFFFFF, Math.min(1, k)), FULL);
        }
    }

    /** A shockwave in the air, across {@code axis}. */
    public static void shock(PoseStack ps, MultiBufferSource b, Vector3f at, Vector3f axis, float r, float k) {
        picture(ps, b, SHOCK, at, axis, r, r * .1f, k, 0);
    }

    /** A square beam of fire from {@code a} to {@code c}: a core and a sheath. */
    public static void ray(PoseStack ps, MultiBufferSource b, Vector3f a, Vector3f c, float w, float k) {
        if (k <= .02f || a.distanceSquared(c) < 1.0E-5f) {
            return;
        }
        Blocky.beam(solid(b, EMBER_FACE), ps.last(), a, c, w * Math.min(1, k * 1.3f), FULL, WHITE, 3);
        Blocky.beam(BossMesh.light(b, EMBER_FACE), ps.last(), a, c, w * 2.4f, FULL, BossMesh.glow(0xFFFFFF, .34f * k), 5);
    }

    /** Sparks: small cubes of fire round {@code at} within {@code r}, rising {@code h} as they burn out, {@code n} at a time. */
    public static void sparks(PoseStack ps, MultiBufferSource b, Vector3f at, float r, float h, float age, int n, float size, float k, int seed) {
        VertexConsumer c = solid(b, EMBER_FACE);
        for (int i = 0; i < n; i++) {
            float beat = age / (14 + 14 * Blocky.hash(seed + i)) + Blocky.hash(seed + i * 3);
            int s = seed + i * 13 + (int) beat * 71;
            float t = beat - (int) beat, a = Blocky.hash(s) * Mth.TWO_PI + t * .8f, d = r * (float) Math.sqrt(Blocky.hash(s + 1)), half = size * .5f * (1 - t) * k * (.5f + Blocky.hash(s + 2));
            if (half > .004f) {
                Blocky.box(c, ps.last(), at.x + Mth.cos(a) * d, at.y + t * h * (.5f + .7f * Blocky.hash(s + 4)), at.z + Mth.sin(a) * d, half, half, half, FULL, WHITE, s);
            }
        }
    }

    /** Sparks flung out from {@code at} at once, {@code t} (0 to 1) into their flight, falling as they go. */
    public static void fling(PoseStack ps, MultiBufferSource b, Vector3f at, float r, float up, float t, int n, float size, int seed) {
        if (t <= 0 || t >= 1) {
            return;
        }
        VertexConsumer c = solid(b, EMBER_FACE);
        float go = 1 - (1 - t) * (1 - t);
        for (int i = 0; i < n; i++) {
            float a = (i + Blocky.hash(seed + i)) * Mth.TWO_PI / n, d = r * go * (.4f + .8f * Blocky.hash(seed + i * 3)), y = up * (.4f + Blocky.hash(seed + i * 5)) * 4 * t * (1 - t);
            float half = size * .5f * (1 - t) * (.5f + Blocky.hash(seed + i * 7));
            Blocky.box(c, ps.last(), at.x + Mth.cos(a) * d, at.y + y, at.z + Mth.sin(a) * d, half, half, half, FULL, WHITE, seed + i);
        }
    }
}
