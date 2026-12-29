package com.waylays.arcanes.client.render.lotus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Sacred Pond: clear jade water opens at the caster's feet, a net of light shifting on it; round notched leaves float there,
 * lotus open on some of them, buds stand on their stems; rings of ripples spread here and there, a mandala shimmers under the
 * surface, and stars of gold and rose twinkle over it all.
 */
public final class PondModel {
    private PondModel() {}

    /** On the ground at the pose's origin, {@code radius} round, {@code life} ticks long. */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int life, float radius, int seed, int light) {
        float spread = BossMesh.ramp(age, 0, 16), fade = 1 - BossMesh.ramp(age, life - 20, life), r = radius * spread;
        if (r < .05f || fade <= 0) {
            return;
        }
        PoseStack.Pose p = poseStack.last();

        // ---- the water, the mandala shimmering in it, rings of ripples
        LotusMesh.water(p, buffer, .05f, r, age, fade, 0xFFFFFF, light);
        LotusMesh.floor(p, buffer, LotusMesh.MANDALA, .07f, r * .86f, age * .004f, 0, (.20f + .08f * Mth.sin(age * .05f)) * fade, light);
        for (int k = 0; k < 5; k++) {
            float cycle = 46 + 10 * BossMesh.hash(seed + k), t = ((age + k * 17) % cycle) / cycle;
            int round = (int) ((age + k * 17) / cycle);
            float a = BossMesh.hash(seed + k * 31 + round * 7) * Mth.TWO_PI, d = r * .7f * (float) Math.sqrt(BossMesh.hash(seed + k * 13 + round * 3));
            LotusMesh.ring(p, buffer, Mth.cos(a) * d, .10f, Mth.sin(a) * d, .2f + 1.5f * t, 0xE8FFF8, .6f * (1 - t) * fade, light);
        }
        LotusMesh.ring(p, buffer, 0, .09f, 0, r * 1.03f, LotusMesh.PINK, .7f * fade, light);

        // ---- the leaves floating on it
        VertexConsumer leaf = BossMesh.solid(buffer, LotusMesh.LEAF);
        Vector3f[] spots = new Vector3f[9];
        for (int k = 0; k < spots.length; k++) {
            float a = k * 2.39996f + BossMesh.hash(seed + k) * .5f, d = radius * .8f * (float) Math.sqrt((k + .5f) / spots.length);
            spots[k] = new Vector3f(Mth.cos(a) * d * spread, .12f + .02f * Mth.sin(age * .08f + k * 1.7f), Mth.sin(a) * d * spread);
            float size = (.55f + .45f * BossMesh.hash(seed + k * 5)) * BossMesh.ramp(age, 4 + k, 14 + k) * fade;
            LotusMesh.leaf(leaf, p, spots[k], size, a + age * .003f * (k % 2 == 0 ? 1 : -1), .10f, seed + k, 0xFFFFFFFF, light);
        }
        // ---- buds standing on their stems out of the water
        VertexConsumer fibre = BossMesh.solid(buffer, LotusMesh.FIBRE);
        for (int k = 0; k < 2; k++) {
            float a = 1.1f + k * 3.4f + BossMesh.hash(seed + 90 + k), d = radius * (.45f + .25f * k) * spread, grown = BossMesh.ramp(age, 8 + 4 * k, 22 + 4 * k) * fade;
            Vector3f foot = new Vector3f(Mth.cos(a) * d, .05f, Mth.sin(a) * d);
            float h = (.9f + .3f * k) * grown, sway = .06f * Mth.sin(age * .05f + k * 2);
            Vector3f bud = new Vector3f(foot).add(sway, h, sway * .5f);
            LotusMesh.stem(fibre, p, LotusMesh.path(foot, new Vector3f(foot).add(0, h * .4f, 0), new Vector3f(bud).add(0, -h * .3f, 0), bud, 4), .035f, light);
            LotusMesh.bloom(poseStack, buffer, view, LotusMesh.LOTUS, bud, .55f * grown, .06f + .04f * Mth.sin(age * .03f + k), k * 1.3f, age, 0xFFFFFFFF, 0xFFFFFFFF, 0, 0, seed + k, light);
            fibre = BossMesh.solid(buffer, LotusMesh.FIBRE);
        }
        // ---- flowers open on some of the leaves
        int[] on = {0, 3, 5, 8};
        for (int i = 0; i < on.length; i++) {
            int k = on[i];
            float open = BossMesh.ramp(age, 14 + 5 * i, 40 + 5 * i), size = (.65f + .3f * BossMesh.hash(seed + k * 9)) * BossMesh.ramp(age, 6 + k, 16 + k) * fade;
            LotusMesh.bloom(poseStack, buffer, view, LotusMesh.LOTUS, new Vector3f(spots[k]).add(0, .03f, 0), size, .15f + .8f * open, k * .7f + age * .003f, age, 0xFFFFFFFF,
                    BossMesh.argb(i % 2 == 0 ? 0xFFFFFF : 0xFFE0A8, 1), .4f * open * fade, LotusMesh.PINK, seed + k, light);
        }
        LotusMesh.glints(poseStack, buffer, view, new Vector3f(0, .2f, 0), r * .95f, 2.4f, age, 24, fade, seed, light);
    }
}
