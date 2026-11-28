package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import static com.waylays.arcanes.client.render.ElementFx.FULL;

/**
 * The rings of the Rings, modelled: a torus of dark bronze with its gold inlay and notches (its texture wrapped round
 * it), a sheath of crimson-gold light round its metal, and a soft rim of light just inside it.
 */
public final class RingMesh {
    public static final ResourceLocation METAL = ArcanesOublies.id("textures/entity/rings/metal.png");
    public static final ResourceLocation ENERGY = ArcanesOublies.id("textures/entity/rings/energy.png");
    public static final ResourceLocation WAVE = ArcanesOublies.id("textures/entity/rings/wave.png");
    public static final int CRIMSON = 0xFF4A34, EMBER = 0xFFA046, GOLD = 0xFFD27A, HOT = 0xFFF0D2;

    private RingMesh() {}

    /** Two unit vectors square to {@code axis} and to each other, {@code u x v = axis}. */
    public static Vector3f[] plane(Vector3f axis) {
        Vector3f n = new Vector3f(axis).normalize();
        Vector3f u = Math.abs(n.y) < .95f ? new Vector3f(n).cross(0, 1, 0).normalize() : new Vector3f(1, 0, 0).cross(n).normalize();
        Vector3f v = new Vector3f(n).cross(u).normalize();
        return new Vector3f[]{u, v, n};
    }

    /**
     * A torus round {@code centre}, its hole along {@code axis}: {@code big} from its middle to the middle of its tube,
     * {@code tube} the tube's radius; its texture wrapped {@code tiles} times round it, turned by {@code turn}. Its
     * faces turn outward (front faces, for the culled render types).
     */
    public static void torus(VertexConsumer c, PoseStack.Pose p, Vector3f centre, Vector3f axis, float big, float tube, int segs, int sides, float tiles,
                             float turn, int argb, int light) {
        Vector3f[] b = plane(axis);
        Vector3f u = b[0], v = b[1], n = b[2];
        for (int i = 0; i < segs; i++) {
            float t0 = i * Mth.TWO_PI / segs, t1 = (i + 1) * Mth.TWO_PI / segs;
            for (int j = 0; j < sides; j++) {
                float f0 = j * Mth.TWO_PI / sides, f1 = (j + 1) * Mth.TWO_PI / sides;
                put(c, p, centre, u, v, n, big, tube, t0, f0, (float) i / segs * tiles + turn, (float) j / sides, argb, light);
                put(c, p, centre, u, v, n, big, tube, t1, f0, (float) (i + 1) / segs * tiles + turn, (float) j / sides, argb, light);
                put(c, p, centre, u, v, n, big, tube, t1, f1, (float) (i + 1) / segs * tiles + turn, (float) (j + 1) / sides, argb, light);
                put(c, p, centre, u, v, n, big, tube, t0, f1, (float) i / segs * tiles + turn, (float) (j + 1) / sides, argb, light);
            }
        }
    }

    private static void put(VertexConsumer c, PoseStack.Pose p, Vector3f centre, Vector3f u, Vector3f v, Vector3f n, float big, float tube, float t, float f,
                            float tu, float tv, int argb, int light) {
        Vector3f radial = new Vector3f(u).mul(Mth.cos(t)).add(new Vector3f(v).mul(Mth.sin(t)));
        Vector3f normal = new Vector3f(radial).mul(Mth.cos(f)).add(new Vector3f(n).mul(Mth.sin(f)));
        Vector3f at = new Vector3f(radial).mul(big + tube * Mth.cos(f)).add(new Vector3f(n).mul(tube * Mth.sin(f))).add(centre);
        WaterMesh.put(c, p, at, tu, tv, argb, light, normal);
    }

    /**
     * One ring at {@code at}, its hole along {@code axis}, {@code size} across its middle: its bronze, lit by {@code light},
     * and its light, {@code glow} strong (0 to 1), running round it by {@code spin}.
     */
    public static void ring(PoseStack poseStack, MultiBufferSource buffer, Vector3f at, Vector3f axis, float size, float spin, float glow, int light) {
        PoseStack.Pose p = poseStack.last();
        float tube = size * .13f;
        torus(buffer.getBuffer(RenderType.entityCutoutNoCull(METAL)), p, at, axis, size, tube, 28, 8, 4, spin, 0xFFFFFFFF, light);
        if (glow > .01f) {
            torus(BossMesh.light(buffer, ENERGY), p, at, axis, size, tube * 1.7f, 28, 6, 3, -spin * 2, BossMesh.glow(0xFFFFFF, .75f * glow), FULL);
            Vector3f[] b = plane(axis);
            BossMesh.annulus(BossMesh.light(buffer, ENERGY), p, at, b[0], b[1], size * .62f, size * .86f, 28, 3, spin * 3, 0, BossMesh.glow(0xFFFFFF, 0),
                    BossMesh.glow(0xFFFFFF, .5f * glow), FULL, true);
        }
    }

    /** A thread of crimson-gold light through {@code pts}, turned to the eye, brightest midway. */
    public static void thread(MultiBufferSource buffer, PoseStack poseStack, WaterMesh.View view, Vector3f[] pts, float width, float alpha) {
        if (alpha <= .01f || pts.length < 2) {
            return;
        }
        int n = pts.length;
        int[] halo = new int[n], core = new int[n];
        for (int i = 0; i < n; i++) {
            float k = Mth.sin(Mth.PI * i / (n - 1));
            halo[i] = BossMesh.glow(CRIMSON, .55f * alpha * k);
            core[i] = BossMesh.glow(HOT, alpha * k);
        }
        VertexConsumer c = BossMesh.light(buffer, com.waylays.arcanes.client.render.wind.WindMesh.STREAK);
        com.waylays.arcanes.client.render.ritual.RitualMesh.thread(c, poseStack.last(), view.eye(), pts, width * 3.2f, halo, FULL);
        com.waylays.arcanes.client.render.ritual.RitualMesh.thread(c, poseStack.last(), view.eye(), pts, width, core, FULL);
    }
}
