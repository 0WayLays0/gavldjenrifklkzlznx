package com.waylays.arcanes.client.render.lotus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Petal Storm: a whirlwind of lotus petals round the caster in three bands (the inner ones faster), every petal tumbling as it
 * goes round and climbs, white, rose and gold; ribbons of light spiral up through them, stars glitter in it, and a mandala
 * turns on the ground beneath.
 */
public final class PetalStormModel {
    private static final int PETALS = 170;

    private PetalStormModel() {}

    /** Round the caster (the pose's origin), {@code radius} round, {@code life} ticks long. */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int life, float radius, int seed, int light) {
        float grow = BossMesh.ramp(age, 0, 12), k = grow * (1 - BossMesh.ramp(age, life - 15, life));
        if (k <= .01f) {
            return;
        }
        float scale = radius / 4.5f;
        PoseStack.Pose p = poseStack.last();
        LotusMesh.floor(p, buffer, LotusMesh.MANDALA, .04f, radius * k, -age * .02f, .65f * k, .30f * k, light);
        LotusMesh.ring(p, buffer, 0, .07f, 0, radius * 1.05f * k, LotusMesh.PINK, .8f * k, light);
        // ---- the petals
        VertexConsumer solid = BossMesh.solid(buffer, LotusMesh.PETAL);
        int[] tips = {0xFFFFFF, 0xFFC8E0, 0xFFE6B0};
        for (int i = 0; i < PETALS; i++) {
            float h = BossMesh.hash(seed + i * 7), h2 = BossMesh.hash(seed + i * 13), h3 = BossMesh.hash(seed + i * 29);
            int band = i % 3;
            float r = (1.5f + band + h * .6f + .25f * Mth.sin(age * .05f + i)) * scale * (.55f + .45f * grow);
            float a = h * Mth.TWO_PI + age * (.2f - band * .035f) * (1 + .3f * h2), climb = RenderHelper.rem(h2 + age * (.008f + .006f * h3), 1);
            // Thinned out where they climb out of the top and drop in at the bottom
            float size = (.38f + .26f * h3) * k * Math.min(1, Math.min(climb * 6, (1 - climb) * 6));
            if (size > .02f) {
                LotusMesh.loose(solid, p, new Vector3f(Mth.cos(a) * r, .1f + climb * 3.6f, Mth.sin(a) * r), size, age * (.12f + .16f * h) + i, tips[i % 3], light);
            }
        }
        // ---- ribbons of light spiralling up through them, a star at the head of each
        for (int s = 0; s < 6; s++) {
            float r = (1.7f + s % 3) * scale, a0 = s * 1.05f + age * (.2f - (s % 3) * .035f);
            Vector3f last = null;
            for (int j = 0; j <= 12; j++) {
                float t = j / 12f, a = a0 - t * 2.4f;
                Vector3f at = new Vector3f(Mth.cos(a) * r, (.5f + (s % 3) * .5f) + (1 - t) * 1.6f, Mth.sin(a) * r);
                if (last != null) {
                    LotusMesh.ray(p, buffer, last, at, .045f * (1 - t) + .012f, s % 2 == 0 ? LotusMesh.PINK : LotusMesh.GOLD, .8f * k * (1 - t), light);
                } else {
                    LotusMesh.star(poseStack, buffer, view, at, .7f, 0xFFF4C8, k, light);
                }
                last = at;
            }
        }
        LotusMesh.glints(poseStack, buffer, view, new Vector3f(0, .1f, 0), radius, 3.4f, age, 26, k, seed, light);
    }
}
