package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.spells.cosmos.Cosmos;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** What all of Chronomancy is drawn with, as Time Loop first was: a ring of sixty golden ticks, orange light sweeping it behind a cream hand, beads of amber. */
public final class TimeArt {
    private TimeArt() {}

    /**
     * The clock's ring lying flat round the pose, {@code radius} wide: a tick for each minute, longer at the hours; the hand at {@code sweep} (turns), an arc of
     * orange after it ({@code back}: before it, the hand running backwards).
     */
    public static void ring(PoseStack poseStack, MultiBufferSource buffer, float radius, float sweep, boolean back, float k) {
        if (k <= .01f || radius <= .05f) {
            return;
        }
        VertexConsumer stroke = buffer.getBuffer(SpellRenderTypes.glow(GlyphRender.STROKE));
        int gold = RuneRender.additive(Cosmos.GOLD, .9f * k), dim = RuneRender.additive(Cosmos.GOLD, .4f * k);
        // As fine on a large ring as on a small one, near enough
        float big = Mth.clamp(Mth.sqrt(radius), 1, 2.4f), at = sweep - Mth.floor(sweep);
        int n = 60;
        for (int i = 0; i < n; i++) {
            float a0 = i * Mth.TWO_PI / n, a1 = (i + 1) * Mth.TWO_PI / n;
            Vec3 p0 = new Vec3(Mth.cos(a0) * radius, 0, Mth.sin(a0) * radius), p1 = new Vec3(Mth.cos(a1) * radius, 0, Mth.sin(a1) * radius);
            GlyphRender.beam(stroke, poseStack.last(), p0, p1, .07f * big, gold);
            boolean hour = i % 5 == 0;
            float in = Math.min(.5f, (hour ? .2f : .09f) * big / radius);
            GlyphRender.beam(stroke, poseStack.last(), p0, p0.scale(1 - in), (hour ? .06f : .025f) * big, hour ? gold : dim);
            float t = (float) i / n, behind = back ? t - at : at - t;
            if (behind < 0) {
                behind += 1;
            }
            float trail = 1 - behind * 2.5f;
            if (trail > 0) {
                GlyphRender.beam(stroke, poseStack.last(), p0.scale(1.06), p1.scale(1.06), .22f * big * trail, RuneRender.additive(Cosmos.ORANGE, .8f * trail * k));
            }
        }
        float ha = at * Mth.TWO_PI;
        Vec3 hand = new Vec3(Mth.cos(ha) * radius * 1.12, 0, Mth.sin(ha) * radius * 1.12);
        GlyphRender.beam(stroke, poseStack.last(), hand.scale(radius > 2 ? .12 : .7), hand, .09f * big, RuneRender.additive(Cosmos.CREAM, k));
    }

    /** {@code n} beads of amber on the ring, turned by {@code turn}. */
    public static void beads(PoseStack poseStack, MultiBufferSource buffer, float radius, int n, float size, float turn, float spin, float k) {
        for (int i = 0; i < n; i++) {
            float a = turn + i * Mth.TWO_PI / n;
            poseStack.pushPose();
            poseStack.translate(Mth.cos(a) * radius, 0, Mth.sin(a) * radius);
            CosmosRender.star(poseStack, buffer, size, i % 2 == 0 ? Cosmos.AMBER : Cosmos.CREAM, k, spin);
            poseStack.popPose();
        }
    }
}
