package com.waylays.arcanes.client.render.lotus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.Blocky;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/**
 * Lotus Lanterns: a half-open lotus on its leaf, its petals thin as paper and lit from within by a small flame; it bobs as it
 * drifts, sparks falling from it. When it reaches its foe it bursts into a flower of fire: a crown of burning petals flung
 * out, a great star, rings.
 */
public final class LanternModel {
    private static final float SIZE = .66f;

    private LanternModel() {}

    /** At the pose's origin; once it has burst ({@code done}), {@code since} ticks ago. */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int life, boolean done, float since, int index, int seed, int light) {
        if (done) {
            burst(poseStack, buffer, view, since, seed, light);
            return;
        }
        float grow = BossMesh.ramp(age, 0, 8), s = SIZE * grow, flicker = .85f + .1f * Mth.sin(age * 1.9f + index) + .05f * Mth.sin(age * 4.3f + index * 2);
        Vector3f at = new Vector3f(0, -.35f + .08f * Mth.sin(age * .12f + index), 0);
        float sway = .12f * Mth.sin(age * .07f + index * 1.3f);

        poseStack.pushPose();
        poseStack.translate(at.x, at.y, at.z);
        poseStack.mulPose(new Quaternionf().rotationZ(sway).rotateX(sway * .6f));
        LotusMesh.leaf(BossMesh.solid(buffer, LotusMesh.LEAF), poseStack.last(), new Vector3f(0, -.02f, 0), .55f * grow, index, .28f, seed, 0xFFFFFFFF, light);
        // ---- its petals: solid outside, the inner ones paper with the flame showing through them
        poseStack.scale(s, s, s);
        PoseStack.Pose p = poseStack.last();
        List<LotusMesh.Petal> petals = LotusMesh.petals(LotusMesh.LOTUS, .5f, index * .7f + age * .004f, age, seed);
        VertexConsumer solid = BossMesh.solid(buffer, LotusMesh.PETAL);
        int warm = BossMesh.argb(0xFFE2A8, 1);
        for (LotusMesh.Petal pt : petals) {
            pt.draw(solid, p, warm, 0xFFFFFFFF, light);
        }
        VertexConsumer through = BossMesh.light(buffer, LotusMesh.PETAL);
        for (LotusMesh.Petal pt : petals) {
            pt.gleam(through, p, 0xFFA850, .75f * flicker, .1f, light);
        }
        poseStack.popPose();

        // ---- the flame in its heart, its warm halo, a chain of light it hangs by
        p = poseStack.last();
        Vector3f flame = new Vector3f(at).add(0, .55f * grow, 0);
        LotusMesh.flame(poseStack, buffer, view, flame, .62f * grow, age + index * 2, 1, light);
        RitualMesh.billboard(BossMesh.light(buffer, BossMesh.GLOW), poseStack, view, flame, 2.4f * grow * flicker, 0, -1, BossMesh.glow(0xFFA060, .42f), light);
        LotusMesh.star(poseStack, buffer, view, flame, .9f * grow * flicker, 0xFFC070, .35f, light);
        VertexConsumer spark = BossMesh.solid(buffer, LotusMesh.FIBRE);
        for (int k = 0; k < 6; k++) {
            float t = RenderHelper.rem(age * .05f + k / 6f, 1), h = .032f * (1 - t) * grow;
            Blocky.box(spark, p, at.x + .25f * Mth.sin(k * 2.3f + age * .1f), at.y - t * 1.2f, at.z + .25f * Mth.cos(k * 1.7f + age * .1f), h, h, h, light,
                    BossMesh.argb(k % 2 == 0 ? 0xFFC850 : LotusMesh.PINK, 1), k);
        }
    }

    private static void burst(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float since, int seed, int light) {
        float t = Mth.clamp(since / 12f, 0, 1);
        if (t >= 1) {
            return;
        }
        PoseStack.Pose p = poseStack.last();
        VertexConsumer fire = BossMesh.light(buffer, LotusMesh.PETAL);
        float out = 1 - (1 - t) * (1 - t);
        for (int k = 0; k < 14; k++) {
            float a = k * Mth.TWO_PI / 14 + BossMesh.hash(seed + k) * .3f;
            Vector3f dir = new Vector3f(Mth.cos(a), .35f + .5f * BossMesh.hash(seed + k * 5), Mth.sin(a)).normalize();
            LotusMesh.petal(1, .6f, 0, .4f, .2f).placed(LotusMesh.frame(dir, new Vector3f(0, 1, 0)), new Vector3f(dir).mul(.3f + 2.2f * out), .9f * (1 - t * .5f))
                    .gleam(fire, p, BossMesh.mix(0xFFC060, LotusMesh.PINK, t), 1.6f * (1 - t), out, light);
            if (k % 2 == 0) {
                LotusMesh.flame(poseStack, buffer, view, new Vector3f(dir).mul(.2f + 1.5f * out), .8f * (1 - t), since + k, 1 - t, light);
            }
        }
        LotusMesh.burst(poseStack, buffer, view, new Vector3f(), since, 1.7f, 8, -.6f, seed, light);
    }
}
