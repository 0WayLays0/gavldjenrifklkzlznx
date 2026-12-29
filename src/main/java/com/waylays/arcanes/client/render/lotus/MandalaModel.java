package com.waylays.arcanes.client.render.lotus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Lotus Mandala: a vast mandala of lotus petals unfolds on the ground, rose edged in white, turning; a smaller one of gold
 * turns the other way at its heart, where a lotus floats and slowly rises. Its three rings flare one after another from the
 * heart outward: a crown of real petals springs up all round each, between pillars of light.
 */
public final class MandalaModel {
    /** As the scene does it: drawn by this tick, rings this many ticks apart, where each ring begins and ends. */
    private static final int DRAWN = 22, STEP = 10;
    private static final float[] BANDS = {0, .36f, .68f, 1};
    private static final int[] CROWN = {8, 14, 20};

    private MandalaModel() {}

    /** On the ground at the pose's origin, {@code radius} round, {@code life} ticks long. */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int life, float radius, int seed, int light) {
        float drawn = BossMesh.ramp(age, 0, DRAWN), fade = 1 - BossMesh.ramp(age, life - 15, life), unfold = 1 - (1 - drawn) * (1 - drawn);
        PoseStack.Pose p = poseStack.last();
        float most = 0;
        float[] flare = new float[3];
        for (int k = 0; k < 3; k++) {
            float local = age - (DRAWN + k * STEP);
            flare[k] = BossMesh.ramp(local, -4, 0) * (1 - BossMesh.ramp(local, 4, 20));
            most = Math.max(most, flare[k]);
        }
        // ---- the mandalas, unfolding as they turn
        LotusMesh.floor(p, buffer, LotusMesh.MANDALA, .04f, radius * 1.05f * unfold, age * .006f, .85f * fade, (.15f + .20f * most) * fade, light);
        LotusMesh.floor(p, buffer, LotusMesh.HEART_MANDALA, .08f, radius * .52f * unfold, -age * .012f + .3f, .95f * fade, (.30f + .30f * most) * fade, light);

        // ---- the rings flaring in turn: crowns of petals, pillars of light between them
        for (int k = 0; k < 3; k++) {
            if (flare[k] <= .01f) {
                continue;
            }
            float local = age - (DRAWN + k * STEP), rm = (BANDS[k] + BANDS[k + 1]) * .5f * radius, r1 = BANDS[k + 1] * radius, stand = BossMesh.ramp(local, -3, 3) * (1 - BossMesh.ramp(local, 12, 20));
            LotusMesh.ring(p, buffer, 0, .12f, 0, r1 * (.7f + .3f * BossMesh.ramp(local, -3, 4)), 0xFFF0C0, flare[k], light);
            VertexConsumer solid = BossMesh.solid(buffer, LotusMesh.PETAL), gleam = BossMesh.light(buffer, LotusMesh.PETAL);
            for (int i = 0; i < CROWN[k]; i++) {
                float a = (i + .5f * k) * Mth.TWO_PI / CROWN[k];
                Vector3f out = new Vector3f(Mth.cos(a), 0, Mth.sin(a));
                LotusMesh.Petal pt = LotusMesh.petal(1, .60f, 0, .5f, .45f).placed(LotusMesh.frame(new Vector3f(out).mul(.35f).add(0, 1, 0), out), new Vector3f(out).mul(rm).add(0, .02f, 0),
                        (1.1f + .45f * k) * stand);
                pt.draw(solid, p, 0xFFFFFFFF, i % 2 == 0 ? 0xFFFFFFFF : 0xFFFFE6C0, light);
                pt.gleam(gleam, p, LotusMesh.PINK, .45f * flare[k], (local + 3) / 9, light);
            }
            for (int i = 0; i < CROWN[k] / 2; i++) {
                float a = (i * 2 + 1 + .5f * k) * Mth.TWO_PI / CROWN[k] + Mth.PI / CROWN[k];
                float h = (3 + 1.5f * BossMesh.hash(seed + i * 3 + k)) * BossMesh.ramp(local, -3, 4), x = Mth.cos(a) * r1 * .97f, z = Mth.sin(a) * r1 * .97f;
                LotusMesh.pillar(p, buffer, x, .05f, z, h, .30f * flare[k], i % 2 == 0 ? LotusMesh.PINK : LotusMesh.GOLD, .9f * flare[k], light);
                LotusMesh.star(poseStack, buffer, view, new Vector3f(x, h * .8f, z), .6f, 0xFFF4C8, flare[k], light);
            }
        }

        // ---- the lotus at its heart, rising as the rings flare
        float lift = BossMesh.ramp(age, DRAWN - 4, DRAWN + 2 * STEP + 6), size = (1.4f + .8f * lift) * BossMesh.ramp(age, 4, 18) * fade;
        Vector3f heart = new Vector3f(0, .25f + 1.4f * lift + .08f * Mth.sin(age * .1f), 0);
        LotusMesh.pillar(p, buffer, 0, .05f, 0, heart.y + 5 * lift, .45f * lift * fade, LotusMesh.GOLD, .55f * fade, light);
        LotusMesh.bloom(poseStack, buffer, view, LotusMesh.LOTUS, heart, size, .3f + .7f * drawn, age * .01f, age, 0xFFFFFFFF, 0xFFFFFFFF, .6f + .4f * most, LotusMesh.PINK, seed, light);
        RitualMesh.billboard(BossMesh.light(buffer, BossMesh.GLOW), poseStack, view, new Vector3f(heart).add(0, .3f, 0), 2.6f * size, 0, -1, BossMesh.glow(LotusMesh.GOLD, .25f * fade), light);
        LotusMesh.glints(poseStack, buffer, view, new Vector3f(0, .1f, 0), radius * unfold, 3, age, 32, fade, seed, light);
    }
}
