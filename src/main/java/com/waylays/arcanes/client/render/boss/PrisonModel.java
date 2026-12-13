package com.waylays.arcanes.client.render.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.RuneRender;
import com.waylays.arcanes.client.render.SpellRenderTypes;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Rune Prison: pillars of deepslate rise round the prison's ring (a polished plinth, a course of tiles, a shaft of
 * bricks with a chiseled block in its middle, a polished capital and a chiseled finial), violet runes burning on every
 * face of the shaft, their glow running round the ring; the wall of runes stretches between them (drawn by the wall's
 * renderer). The stone takes the light of the place; only the runes shine.
 */
public final class PrisonModel {
    private static final int VIOLET = 0xB57BFF;
    private static final int FULL = LightTexture.FULL_BRIGHT;
    private static final BlockState POLISHED = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    private static final BlockState TILES = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState BRICKS = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
    private static final BlockState CHISELED = Blocks.CHISELED_DEEPSLATE.defaultBlockState();
    /** The pillar's courses, bottom up: block, width, height (in blocks, before the pillar is scaled to its height). */
    private static final Object[][] COURSES = {
            {POLISHED, 1.5f, .5f}, {TILES, 1.25f, .6f}, {BRICKS, 1.0f, 1.0f}, {CHISELED, 1.0f, 1.0f}, {BRICKS, 1.0f, 1.0f},
            {POLISHED, 1.35f, .35f}, {TILES, 1.0f, .35f}, {CHISELED, .55f, .5f}};
    /** The courses whose four faces carry runes (the shaft). */
    private static final int SHAFT_FROM = 2, SHAFT_TO = 4;
    private static final float NATURAL = 5.3f;

    private PrisonModel() {}

    /**
     * Round the prison's middle (the pose's origin): its pillars on a ring {@code radius} across, {@code height} tall,
     * risen {@code standing} (0 to 1); {@code light} is the light of the place, for the stone.
     */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float radius, float height, float standing, float age, int light) {
        if (standing <= 0) {
            return;
        }
        int n = Math.max(6, Math.round(Mth.TWO_PI * radius / 4));
        float tall = height * 1.25f;
        float k = tall / NATURAL;
        float sunk = (1 - standing) * tall;
        // The stone, every pillar first (the runes are laid over it after)
        for (int p = 0; p < n; p++) {
            place(poseStack, p, n, radius, sunk);
            float y = 0;
            for (Object[] c : COURSES) {
                float wdt = (float) c[1], hgt = (float) c[2] * k;
                RuneRender.block((BlockState) c[0], poseStack, buffer, light, 0, y, 0, wdt, hgt, wdt, 0, 0);
                y += hgt;
            }
            poseStack.popPose();
        }
        // The runes on the four faces of each block of the shaft, their glow running round the ring
        VertexConsumer runes = buffer.getBuffer(SpellRenderTypes.glow(RuneRender.GLYPHS));
        for (int p = 0; p < n; p++) {
            place(poseStack, p, n, radius, sunk);
            float y = 0;
            for (int c = 0; c < COURSES.length; c++) {
                float wdt = (float) COURSES[c][1], hgt = (float) COURSES[c][2] * k;
                if (c >= SHAFT_FROM && c <= SHAFT_TO) {
                    float wave = .55f + .45f * Mth.sin(age * .18f - p * .7f - c * .9f);
                    int color = RuneRender.additive(VIOLET, wave * standing);
                    for (int side = 0; side < 4; side++) {
                        poseStack.pushPose();
                        poseStack.mulPose(Axis.YP.rotationDegrees(side * 90));
                        poseStack.translate(0, y + hgt * .5f, wdt * .5f + .012f);
                        RuneRender.glyph(runes, poseStack.last(), p * 5 + c * 3 + side, Math.min(wdt, hgt) * .72f, color, FULL);
                        poseStack.popPose();
                    }
                }
                y += hgt;
            }
            poseStack.popPose();
        }
        // A faint violet glow over each finial
        VertexConsumer glow = BossMesh.light(buffer, BossMesh.GLOW);
        for (int p = 0; p < n; p++) {
            float a = p * Mth.TWO_PI / n;
            RitualMesh.billboard(glow, poseStack, view, new Vector3f(Mth.cos(a) * radius, tall - sunk + .25f, Mth.sin(a) * radius), 1.3f, 0, -1,
                    BossMesh.glow(VIOLET, .45f * standing), FULL);
        }
    }

    /** Into the space of pillar {@code k}: standing on the ring, its face turned to the middle. */
    private static void place(PoseStack poseStack, int k, int n, float radius, float sunk) {
        float a = k * Mth.TWO_PI / n;
        poseStack.pushPose();
        poseStack.translate(Mth.cos(a) * radius, -sunk, Mth.sin(a) * radius);
        // Its +Z (its face) toward the middle
        poseStack.mulPose(new Quaternionf().rotationY(-a - Mth.HALF_PI));
    }
}
