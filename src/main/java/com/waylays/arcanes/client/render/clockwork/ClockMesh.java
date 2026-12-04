package com.waylays.arcanes.client.render.clockwork;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.boss.Sculpt;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Shared pieces of drawing, once Clockwork Magic's, still used by other spells: a turned cylinder of metal (brushed brass,
 * blued steel or oiled canvas), a soft glow, sparks flung out and a ring of light lying flat. Each piece takes the
 * buffer source and fetches its own consumer, so pieces can be drawn one after the other in any order.
 */
public final class ClockMesh {
    public static final ResourceLocation BRASS = ArcanesOublies.id("textures/entity/clockwork/brass.png");
    public static final ResourceLocation STEEL = ArcanesOublies.id("textures/entity/clockwork/steel.png");
    public static final ResourceLocation CANVAS = ArcanesOublies.id("textures/entity/clockwork/canvas.png");

    public static final int EMBER = 0xFF963C;

    private ClockMesh() {}

    /** A cylinder along Y from {@code y0} to {@code y1}, closed at both ends. */
    public static void cylinder(PoseStack.Pose p, MultiBufferSource buffer, ResourceLocation metal, float r, float y0, float y1, int segs, int argb, int light) {
        Sculpt.lathe(BossMesh.solid(buffer, metal), p, new float[] {0, y0, r, y0, r, y1, 0, y1}, segs, 1, .5f, argb, argb, light);
    }

    /** A soft glow of {@code rgb} at {@code at}. */
    public static void glow(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f at, float size, int rgb, float alpha, int light) {
        if (alpha > .01f) {
            RitualMesh.billboard(BossMesh.light(buffer, BossMesh.GLOW), poseStack, view, at, size, 0, -1, BossMesh.glow(rgb, alpha), light);
        }
    }

    /** Sparks flung from {@code at}: {@code count} of them, each flying out and falling over its short life. */
    public static void sparks(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f at, float spread, int count, float time, float alpha,
                              int seed, int light) {
        if (alpha <= .01f) {
            return;
        }
        VertexConsumer c = BossMesh.light(buffer, BossMesh.EMBER);
        for (int k = 0; k < count; k++) {
            float t = RenderHelper.rem(time * .08f + BossMesh.hash(seed + k * 7), 1);
            float a = BossMesh.hash(seed + k * 13) * Mth.TWO_PI, up = .3f + BossMesh.hash(seed + k * 17);
            Vector3f s = new Vector3f(Mth.cos(a) * spread * t, (up * t - t * t) * spread, Mth.sin(a) * spread * t).add(at);
            RitualMesh.billboard(c, poseStack, view, s, .12f + .1f * (1 - t), k, -1, BossMesh.glow(k % 3 == 0 ? 0xFFE0A0 : EMBER, alpha * (1 - t)), light);
        }
    }

    /** A ring of light lying flat at height {@code y}, from {@code r0} to {@code r1}, bright at {@code r1}. */
    public static void ring(PoseStack.Pose p, MultiBufferSource buffer, float y, float r0, float r1, int rgb, float alpha, int light) {
        if (alpha <= .01f) {
            return;
        }
        BossMesh.annulus(BossMesh.light(buffer, BossMesh.GLOW), p, new Vector3f(0, y, 0), new Vector3f(1, 0, 0), new Vector3f(0, 0, -1), Math.max(.01f, r0), r1, 48, 1,
                0, 0, BossMesh.glow(rgb, 0), BossMesh.glow(rgb, alpha), light, true);
    }
}
