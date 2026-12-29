package com.waylays.arcanes.client.render.lotus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The Thousand-Petal Lotus: a pond of light opens, mandalas burning on it, and out of it rises an immense bud that opens ring
 * after ring, fifty petals trimmed in gold round a heart that grows into a sun. In full bloom a pillar of light falls through
 * its heart to the ground, crowned by a halo, and rings of light run out over the field; then its petals rain down, each a
 * blade of light falling on a foe, while small lotus float round the pond. At last it closes, sinks and fades.
 */
public final class ThousandModel {
    /** As the scene does it: full bloom, the end of the rain of petals, how high it floats. */
    private static final int BLOOM = 50, RAIN_END = 110;
    private static final float HEIGHT = 3.5f;
    /** A petal falls on its foe in this many ticks. */
    private static final float FALL = 7;

    private ThousandModel() {}

    /** Over the pond at the pose's origin, {@code radius} round; its last petal fell {@code since} ticks ago on {@code target} (or null). */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int life, float radius, float since, Vector3f target, int seed, int light) {
        float spread = BossMesh.ramp(age, 0, 16), end = BossMesh.ramp(age, life - 40, life), fade = 1 - BossMesh.ramp(age, life - 15, life), rise = BossMesh.ramp(age, 6, 32), hit = age - BLOOM;
        float open = Mth.lerp(end, BossMesh.ramp(age, 26, BLOOM), .25f), size = radius * .6f * (.35f + .65f * rise) * (1 - .8f * end), r = radius * spread;
        float strength = hit < 0 ? 0 : (float) Math.exp(-hit / 10);
        Vector3f base = new Vector3f(0, Mth.lerp(rise, -2.5f, HEIGHT) - 2.5f * end, 0);
        PoseStack.Pose p = poseStack.last();

        // ---- the pond of light, mandalas burning on it
        LotusMesh.water(p, buffer, .04f, r, age, fade, 0xFFE0F0, light);
        LotusMesh.floor(p, buffer, LotusMesh.MANDALA, .07f, r * .98f, age * .004f, .7f * fade, (.25f + .6f * strength) * fade, light);
        LotusMesh.floor(p, buffer, LotusMesh.HEART_MANDALA, .11f, r * .55f, -age * .009f, .9f * fade, (.4f + .6f * strength) * fade, light);

        // ---- small lotus floating round its rim
        VertexConsumer leaf = BossMesh.solid(buffer, LotusMesh.LEAF);
        Vector3f[] small = new Vector3f[8];
        for (int k = 0; k < small.length; k++) {
            float a = k * Mth.TWO_PI / small.length + .3f + age * .003f;
            small[k] = new Vector3f(Mth.cos(a) * r * .84f, .16f + .02f * Mth.sin(age * .08f + k), Mth.sin(a) * r * .84f);
            LotusMesh.leaf(leaf, p, small[k], .8f * spread * fade, a, .10f, seed + k, 0xFFFFFFFF, light);
        }
        for (int k = 0; k < small.length; k++) {
            float s = BossMesh.ramp(age, 10 + k * 2, 24 + k * 2) * fade;
            LotusMesh.bloom(poseStack, buffer, view, LotusMesh.LOTUS, new Vector3f(small[k]).add(0, .03f, 0), .7f * s, .5f + .5f * open, k, age, 0xFFFFFFFF, 0xFFFFFFFF, 0, 0, seed + k, light);
        }

        // ---- the great lotus
        if (size > .05f) {
            LotusMesh.bloom(poseStack, buffer, view, LotusMesh.THOUSAND, base, size, open, age * .004f, age, 0xFFFFFFFF, 0xFFFFFFFF, (.4f + .3f * open + .8f * strength) * fade, LotusMesh.PINK, seed, light);
            // Its heart, growing into a sun, square rays turning round it
            float sun = BossMesh.ramp(age, 20, BLOOM) * (1 - end), burst = hit >= 0 ? (float) Math.exp(-hit / 6) : 0;
            Vector3f heart = new Vector3f(base).add(0, size * .34f, 0);
            VertexConsumer glow = BossMesh.light(buffer, BossMesh.GLOW);
            RitualMesh.billboard(glow, poseStack, view, heart, size * (1.1f + .9f * sun), 0, -1, BossMesh.glow(LotusMesh.GOLD, Math.min(1, .45f * sun + burst)), light);
            RitualMesh.billboard(glow, poseStack, view, heart, size * 4, 0, -1, BossMesh.glow(LotusMesh.PINK, .12f * (1 - end) * fade), light);
            LotusMesh.star(poseStack, buffer, view, heart, size * (.9f + 3 * burst) * sun, 0xFFFFFF, Math.min(1, .55f * sun + burst), light);
            for (int k = 0; k < 12; k++) {
                float a = k * Mth.TWO_PI / 12 + age * .01f, far = size * (k % 2 == 0 ? 1.45f : 1.15f) * (.6f + .4f * sun);
                Vector3f out = new Vector3f(Mth.cos(a), .32f, Mth.sin(a)).normalize();
                LotusMesh.ray(p, buffer, new Vector3f(heart).add(new Vector3f(out).mul(size * .3f)), new Vector3f(heart).add(new Vector3f(out).mul(far)), size * .012f, 0xFFE9A0, .75f * sun, light);
            }
            // The halo that lights over it when it is open
            float crown = BossMesh.ramp(hit, -2, 8) * (1 - end);
            if (crown > .01f) {
                poseStack.pushPose();
                poseStack.translate(0, heart.y + size * .75f + .1f * Mth.sin(age * .06f), 0);
                LotusMesh.floor(poseStack.last(), buffer, LotusMesh.HALO, 0, size * .8f * crown, age * .02f, crown, .7f * crown, light);
                poseStack.popPose();
                BossMesh.plate(BossMesh.light(buffer, LotusMesh.HALO), p, new Vector3f(0, heart.y + size * .75f + .1f * Mth.sin(age * .06f), 0), new Vector3f(Mth.cos(age * .02f), 0, Mth.sin(age * .02f)),
                        new Vector3f(-Mth.sin(age * .02f), 0, Mth.cos(age * .02f)), size * 1.6f * crown, BossMesh.glow(0xFFFFFF, .7f * crown), light);
            }
        }

        // ---- full bloom: the pillar of light, rings running out over the field
        if (hit >= 0 && hit < 40) {
            float w = (3.6f - 2.4f * hit / 40) * (radius / 10);
            LotusMesh.pillar(p, buffer, 0, .05f, 0, 42, w * 1.6f, LotusMesh.PINK, strength, light);
            LotusMesh.pillar(p, buffer, 0, .05f, 0, 42, w, LotusMesh.GOLD, strength, light);
            LotusMesh.pillar(p, buffer, 0, .05f, 0, 42, w * .45f, 0xFFFFFF, strength, light);
            for (int k = 0; k < 3; k++) {
                float rt = (hit - k * 4) / 22;
                if (rt > 0 && rt < 1) {
                    LotusMesh.ring(p, buffer, 0, .15f + .02f * k, 0, radius * (.2f + 1.3f * rt), k == 0 ? 0xFFF4D0 : LotusMesh.PINK, 1.1f * (1 - rt), light);
                }
            }
        }

        // ---- the rain of petals: one falling on its foe, others drifting down all round
        if (hit > 0 && age < RAIN_END + 20) {
            VertexConsumer solid = BossMesh.solid(buffer, LotusMesh.PETAL);
            float drift = BossMesh.ramp(age, BLOOM, BLOOM + 10) * (1 - BossMesh.ramp(age, RAIN_END, RAIN_END + 20));
            for (int k = 0; k < 60; k++) {
                float h = BossMesh.hash(seed + k * 7), t = RenderHelper.rem((age - BLOOM) * (.012f + .01f * h) + h, 1), a = BossMesh.hash(seed + k * 11) * Mth.TWO_PI + t * 3;
                float d = radius * (.25f + .7f * BossMesh.hash(seed + k * 3));
                LotusMesh.loose(solid, p, new Vector3f(Mth.cos(a) * d, HEIGHT + 3 - t * (HEIGHT + 3), Mth.sin(a) * d), .6f * drift * Math.min(1, (1 - t) * 5), age * .1f + k, k % 4 == 0 ? 0xFFE6B0 : 0xFFFFFF,
                        light);
            }
        }
        if (target != null && since >= 0 && since < FALL + 26 && hit > 0) {
            float t = since / FALL;
            if (t < 1) {
                Vector3f from = new Vector3f(target).mul(.3f).add(0, HEIGHT + 2.5f, 0), at = new Vector3f(from).lerp(target, t * t), d = new Vector3f(target).sub(from).normalize();
                LotusMesh.Petal pt = LotusMesh.petal(1, .58f, 0, .35f, -.1f).placed(LotusMesh.frame(d, BossMesh.across(d)), new Vector3f(at).sub(new Vector3f(d).mul(.8f)), 1.7f);
                pt.draw(BossMesh.solid(buffer, LotusMesh.PETAL), p, 0xFFFFFFFF, 0xFFFFFFFF, light);
                pt.gleam(BossMesh.light(buffer, LotusMesh.PETAL), p, LotusMesh.GOLD, .9f, t, light);
                LotusMesh.ray(p, buffer, at, new Vector3f(at).sub(new Vector3f(d).mul(3.5f)), .12f, LotusMesh.PINK, .9f, light);
                LotusMesh.star(poseStack, buffer, view, pt.tip(), 1.1f, 0xFFF4C8, 1, light);
            } else {
                LotusMesh.burst(poseStack, buffer, view, target, since - FALL, 1.4f, 10, target.y - .9f, seed, light);
            }
        }
        LotusMesh.glints(poseStack, buffer, view, new Vector3f(0, .2f, 0), r, 7, age, 46, fade, seed, light);
    }
}
