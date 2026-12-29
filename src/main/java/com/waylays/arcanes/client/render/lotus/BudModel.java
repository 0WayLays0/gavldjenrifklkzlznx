package com.waylays.arcanes.client.render.lotus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Lotus Bud: a mandala opens on the ground and a great bud pushes up round its prey, its broad leaves spreading about it;
 * closed, it trembles, gold light rising out of its tip. Then it bursts open all at once: a pillar of light, a great star,
 * rings, petals flung over the ground; and it stands open a moment before it sinks back.
 */
public final class BudModel {
    /** Rise, hold, burst (ticks), as the scene does them. */
    private static final int RISE = 8, BURST = 18;

    private BudModel() {}

    /** On the ground at the pose's origin, {@code radius} round; {@code life} ticks long. */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int life, float radius, int seed, int light) {
        float rise = BossMesh.ramp(age, 0, RISE), hit = age - BURST, sink = BossMesh.ramp(age, life - 10, life), held = BossMesh.ramp(age, RISE, BURST);
        // Closed while it holds; flung open (a little past open, then settling) when it bursts
        float open = .02f + .06f * held;
        if (hit >= 0) {
            open = Mth.lerp(1 - (float) Math.exp(-hit / 1.6f), .08f, 1.05f) + .18f * (float) Math.exp(-hit / 3) * Mth.sin(hit * .9f);
        }
        float size = radius * 2 * (.3f + .7f * rise) * (1 - .6f * sink);
        float tremble = hit < 0 && age > RISE ? .04f * Mth.sin(age * 2.7f) * held : 0;
        Vector3f at = new Vector3f(tremble, Mth.lerp(rise, -size * .9f, 0) - sink * 1.2f, tremble * .6f);
        PoseStack.Pose p = poseStack.last();

        // ---- the ground under it: a mandala, its leaves spreading round it
        float flash = hit < 0 ? 0 : (float) Math.exp(-hit / 6), there = rise * (1 - sink);
        LotusMesh.floor(p, buffer, LotusMesh.MANDALA, .03f, radius * 1.9f * there, age * .01f, .55f * there, .30f * held + .6f * flash, light);
        VertexConsumer leaf = BossMesh.solid(buffer, LotusMesh.LEAF);
        for (int k = 0; k < 5; k++) {
            float a = k * Mth.TWO_PI / 5 + BossMesh.hash(seed + k) * .5f, unroll = BossMesh.ramp(age, 2 + k, 10 + k) * (1 - sink), r = radius * (1.2f + .25f * BossMesh.hash(seed + k * 3));
            LotusMesh.leaf(leaf, p, new Vector3f(Mth.cos(a) * r, .07f + .015f * k, Mth.sin(a) * r), radius * .7f * unroll, a, .22f, seed + k, 0xFFFFFFFF, light);
        }

        // ---- the flower
        LotusMesh.bloom(poseStack, buffer, view, LotusMesh.LOTUS, at, size, open, seed * .3f + age * .004f, age, 0xFFFFFFFF, 0xFFFFFFFF, .35f + .6f * (hit < 0 ? held : flash), LotusMesh.PINK, seed,
                light);

        if (hit < 0 && age > RISE - 2) {
            // Gold light rising out of the closed tip, brighter and brighter
            float s = BossMesh.ramp(age, RISE - 2, BURST);
            LotusMesh.pillar(p, buffer, at.x, at.y + size * .9f, at.z, 4 * s, .28f * s, LotusMesh.GOLD, .9f * s, light);
            LotusMesh.star(poseStack, buffer, view, new Vector3f(at).add(0, size * .97f, 0), radius * (.5f + 1.2f * s) * (.9f + .1f * Mth.sin(age * 1.9f)), 0xFFF4C8, s, light);
        }
        if (hit >= 0) {
            LotusMesh.pillar(p, buffer, 0, 0, 0, 9 * (1 - .4f * flash), radius * 1.1f * flash, LotusMesh.PINK, .8f * flash, light);
            LotusMesh.pillar(p, buffer, 0, 0, 0, 10, radius * .5f * flash, 0xFFF4D0, flash, light);
            LotusMesh.burst(poseStack, buffer, view, new Vector3f(at).add(0, size * .4f, 0), hit, radius * 1.9f, 22, .05f, seed, light);
        }
        LotusMesh.glints(poseStack, buffer, view, new Vector3f(0, .2f, 0), radius * 1.7f, 2.4f, age, 9, .9f * there, seed, light);
    }
}
