package com.waylays.arcanes.client.render.lotus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Razor Petals: one great lotus petal flying point first, trimmed in gold, spinning on itself like a thrown blade; ghosts of
 * it fading behind, a ray of light and a wake of small petals and stars. Where it strikes it bursts as a flower does.
 */
public final class PetalModel {
    private PetalModel() {}

    /** At the pose's origin, flying along {@code dir}; once it has struck ({@code done}), {@code since} ticks ago. */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f dir, float age, boolean done, float since, int seed, int light) {
        Vector3f d = new Vector3f(dir);
        if (d.lengthSquared() < 1.0E-6f) {
            d.set(0, 0, 1);
        }
        d.normalize();
        if (done) {
            LotusMesh.burst(poseStack, buffer, view, new Vector3f(), since * 1.5f, 1.1f, 9, -.9f, seed, light);
            return;
        }
        float grow = BossMesh.ramp(age, 0, 3), spin = age * .9f + seed;
        Vector3f side = BossMesh.across(d);
        PoseStack.Pose p = poseStack.last();
        VertexConsumer solid = BossMesh.solid(buffer, LotusMesh.PETAL), ghost = BossMesh.light(buffer, LotusMesh.PETAL);
        for (int k = 0; k <= 3; k++) {
            Quaternionf q = LotusMesh.frame(d, new Vector3f(side).rotateAxis(spin - k * .45f, d.x, d.y, d.z));
            LotusMesh.Petal petal = LotusMesh.petal(1.15f, .70f, 0, .35f, -.12f).placed(q, new Vector3f(d).mul((-.6f - k * .46f) * grow), grow * (1 - k * .13f));
            if (k == 0) {
                petal.draw(solid, p, 0xFFFFFFFF, 0xFFFFFFFF, light);
                petal.gleam(ghost, p, LotusMesh.GOLD, .4f, RenderHelper.rem(age * .16f, 1), light);
                LotusMesh.star(poseStack, buffer, view, petal.tip(), .55f + .2f * Mth.sin(age * 1.7f), 0xFFF4C8, 1, light);
            } else {
                petal.gleam(ghost, p, LotusMesh.PINK, .85f / k, -1, light);
            }
        }
        LotusMesh.ray(p, buffer, new Vector3f(d).mul(-.4f), new Vector3f(d).mul(-2.8f * grow), .05f, 0xFFE9A0, .8f, light);
        // A wake of small petals and stars, twirling off behind
        Vector3f up = new Vector3f(side).cross(d).normalize();
        for (int k = 0; k < 5; k++) {
            float back = 1 + k * .5f + (age * .4f % .5f), a = age * .5f + k * 2.1f;
            Vector3f at = new Vector3f(d).mul(-back).add(new Vector3f(side).mul(Mth.cos(a) * .4f)).add(new Vector3f(up).mul(Mth.sin(a) * .4f));
            LotusMesh.loose(solid, p, at, .24f * (1 - k * .14f), a * 1.6f, 0xFFFFFF, light);
            LotusMesh.star(poseStack, buffer, view, at.add(new Vector3f(side).mul(Mth.sin(a * 1.3f) * .3f)), .3f, k % 2 == 0 ? 0xFFE9A0 : LotusMesh.PINK, .5f + .5f * Mth.sin(age + k), light);
        }
    }
}
