package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.alphard.AlphardScene;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Alphard's look, shared by its scene and its creatures: living flesh (dark, creased, veined in red), ridged bone,
 * veins that glow, and the shapes they are grown into: tentacles, bone spurs, swollen growths.
 */
public final class AlphardRender {
    public static final ResourceLocation FLESH = ArcanesOublies.id("textures/entity/alphard/flesh.png");
    public static final ResourceLocation BONE = ArcanesOublies.id("textures/entity/alphard/bone.png");
    public static final ResourceLocation VEIN = ArcanesOublies.id("textures/entity/alphard/vein.png");
    public static final ResourceLocation MAW = ArcanesOublies.id("textures/entity/alphard/maw.png");
    public static final int FULL = 0xF000F0;
    /** The tints: flesh as it is, flesh darker, flesh swollen and paler, bone, bone stained at its root, the veins' glow. */
    public static final int RAW = 0xFFFFFFFF, DARK = 0xFF9A7A80, SWOLLEN = 0xFFFFD8D8, IVORY = 0xFFFFFFFF, STAINED = 0xFFB07070, RED = 0xFF3048;

    private AlphardRender() {}

    public static VertexConsumer flesh(MultiBufferSource buffer) {
        return buffer.getBuffer(RenderType.entityCutoutNoCull(FLESH));
    }

    public static VertexConsumer bone(MultiBufferSource buffer) {
        return buffer.getBuffer(RenderType.entityCutoutNoCull(BONE));
    }

    public static VertexConsumer veins(MultiBufferSource buffer) {
        return BossMesh.light(buffer, VEIN);
    }

    public static VertexConsumer maw(MultiBufferSource buffer) {
        return buffer.getBuffer(RenderType.entityCutoutNoCull(MAW));
    }

    /** The veins' red glow, {@code k} strong (0 to 1). */
    public static int glow(float k) {
        return BossMesh.glow(RED, Mth.clamp(k, 0, 1));
    }

    public static float hash(int seed) {
        return AlphardScene.hash(seed);
    }

    /** Smooth 0 to 1 as {@code x} goes from {@code a} to {@code b}. */
    public static float ramp(float x, float a, float b) {
        return BossMesh.ramp(x, a, b);
    }

    /** A point on a quadratic curve from {@code a} through (towards) {@code c} to {@code b}. */
    public static Vector3f bezier(Vector3f a, Vector3f c, Vector3f b, float t) {
        float u = 1 - t;
        return new Vector3f(a).mul(u * u).add(new Vector3f(c).mul(2 * u * t)).add(new Vector3f(b).mul(t * t));
    }

    /**
     * A tentacle from {@code base} to {@code tip}, bowed through {@code mid}, {@code r0} thick at its root and
     * {@code r1} at its tip, writhing ({@code writhe} blocks, {@code time} the clock): flesh, with {@code spurs} bone
     * spurs along it. Returns its points.
     */
    public static Vector3f[] tentacle(VertexConsumer flesh, VertexConsumer bone, PoseStack.Pose p, Vector3f base, Vector3f mid, Vector3f tip, float r0, float r1,
                                      int segs, float writhe, float time, int spurs, int seed, int light) {
        Vector3f[] pts = new Vector3f[segs + 1];
        for (int k = 0; k <= segs; k++) {
            float t = (float) k / segs;
            Vector3f at = bezier(base, mid, tip, t);
            float w = writhe * t * (1 - t) * 4;
            at.add(Mth.sin(time * .15f + t * 5 + seed) * w, Mth.sin(time * .11f + t * 3 + seed * 2) * w * .3f, Mth.cos(time * .13f + t * 4 + seed * 3) * w);
            pts[k] = at;
        }
        BoneRender.curve(flesh, p, pts, r0, r1, 7, light, RAW);
        for (int s = 0; s < spurs; s++) {
            int k = Math.min(segs - 1, 1 + (int) ((s + .5f) / spurs * (segs - 1)));
            Vector3f along = new Vector3f(pts[k + 1]).sub(pts[k]).normalize();
            Vector3f out = BossMesh.across(along);
            float a = hash(seed * 31 + s) * Mth.TWO_PI;
            Vector3f side = new Vector3f(along).cross(out).normalize();
            Vector3f dir = new Vector3f(out).mul(Mth.cos(a)).add(side.mul(Mth.sin(a))).add(new Vector3f(along).mul(.5f)).normalize();
            float rr = Mth.lerp((float) k / segs, r0, r1);
            BossMesh.horn(bone, p, pts[k], dir, new Vector3f(along).mul(.3f), rr * 1.6f + .1f, rr * .45f, 5, 3, STAINED, IVORY, light);
        }
        return pts;
    }

    /** A bone spike from {@code base} along {@code dir} (unit), {@code len} long, {@code r} thick, its root stained red. */
    public static void spike(VertexConsumer bone, PoseStack.Pose p, Vector3f base, Vector3f dir, float len, float r, Vector3f bend, int light) {
        BossMesh.horn(bone, p, base, dir, bend, len, r, 7, 5, STAINED, IVORY, light);
    }

    /** A swollen growth of flesh round {@code c}: an ellipsoid {@code rx}, {@code ry}, {@code rz} wide, breathing by {@code beat}. */
    public static void growth(VertexConsumer flesh, PoseStack.Pose p, Vector3f c, float rx, float ry, float rz, float beat, int light, int argb) {
        float k = 1 + beat;
        BoneRender.blob(flesh, p, c, new Vector3f(rx * k, 0, 0), new Vector3f(0, ry * k, 0), new Vector3f(0, 0, rz * k), 10, 6, light, argb);
    }

    /** A glowing band of veins round {@code centre} in the plane u, v, from {@code r0} to {@code r1}. */
    public static void veinRing(VertexConsumer veins, PoseStack.Pose p, Vector3f centre, Vector3f u, Vector3f v, float r0, float r1, float turn, float k) {
        int argb = glow(k);
        BossMesh.annulus(veins, p, centre, u, v, r0, r1, Math.max(24, (int) (r1 * 12)), Math.max(2, r1 * 1.5f), turn, 0, argb, argb, FULL, true);
    }

    /** The beat of a heart: a sharp swell every {@code period} ticks, then a slow ebb (0 to 1). */
    public static float beat(float time, float period) {
        float t = RenderHelper.rem(time, period) / period;
        return t < .12f ? t / .12f : (float) Math.exp(-(t - .12f) * 6);
    }
}
