package com.waylays.arcanes.client.render.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.vox.Vox;
import com.waylays.arcanes.client.render.vox.VoxMat;
import com.waylays.arcanes.client.render.vox.VoxShape;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Map;

/**
 * Crimson Lotus, in pixels: a lotus of crimson glass rises over the spot, three rings of pixel petals edged in gold,
 * floating on a ring of black obsidian leaves; in its heart a seed pod of gold, stamens round it, a light beating in it.
 * The heart bursts in a flash; then the six great outer petals break away and fling themselves out flat along their
 * wedges, their gilded edges burning as they slice; then the whole flower shatters into crimson motes.
 */
public final class LotusModel {
    /** The flower floats this high over the ground. */
    private static final float FLOAT = 1.1f;
    /** How much bigger than its rings say the whole flower is drawn. */
    private static final float SIZE = 1.4f;
    private static final float PX = 1 / 16f;
    /** A petal, its root at the bottom, its tip at the top: glass (C) edged with gold (G). */
    private static final String[] PETAL = {
            "...G...",
            "..GCG..",
            ".GCCCG.",
            ".GCCCG.",
            "GCCCCCG",
            "GCCCCCG",
            "GCCCCCG",
            ".GCCCG.",
            ".GCCCG.",
            "..GCG..",
            "..GGG..",
    };
    private static final VoxShape GLASS = VoxShape.art(PETAL, Map.of('C', VoxMat.CRIMSON), 1, false);
    private static final VoxShape RIM = VoxShape.art(PETAL, Map.of('G', VoxMat.GOLD), 1, false);
    private static final VoxShape LEAF = VoxShape.art(new String[] {
            ".X...X.",
            "XXX.XXX",
            "XXXXXXX",
            "XXXXXXX",
            "XXXXXXX",
            ".XXXXX.",
            ".XXXXX.",
            "..XXX..",
            "...X...",
    }, Map.of('X', VoxMat.OBSIDIAN), 1, false);
    private static final VoxShape POD = VoxShape.ball(4, (x, y, z) -> y >= 6 ? VoxMat.GOLD_ORNATE : VoxMat.GOLD);

    private LotusModel() {}

    /** One ring of petals: how many, turned how far, how long and wide, and how open (radians from upright) closed and open. */
    private record Ring(int count, float offset, float length, float width, float closed, float open, float cup) {}

    private static final Ring[] RINGS = {new Ring(6, 0, 3.1f, 1.45f, .42f, 1.32f, .45f), new Ring(6, .5f, 2.4f, 1.15f, .3f, 1.0f, .5f),
            new Ring(5, .25f, 1.6f, .8f, .16f, .55f, .55f)};

    /** On the ground (the pose's origin); its heart bursts {@code hit} ticks ago (negative before); its petals reach {@code radius}, turned {@code yaw} (degrees). */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float hit, float radius, float yaw, int zone, int seed,
                            int light) {
        float grow = BossMesh.ramp(age, 0, 18);
        float gone = BossMesh.ramp(hit, 22, 32);
        float scale = grow * (1 - gone) * SIZE;
        if (scale < .02f) {
            return;
        }
        // Opening as the warning runs; flung open when the heart bursts
        float bloom = .35f * BossMesh.ramp(age, 6, 40) + .65f * BossMesh.ramp(hit, -2, 4);
        float fling = BossMesh.ramp(hit, 8, 12);
        float base = -yaw * Mth.DEG_TO_RAD;
        float spin = age * .006f;
        float burst = hit >= 0 ? (float) Math.exp(-hit / 4) : 0;
        float heart = .55f + .25f * Mth.sin(age * .35f) + burst * 1.5f;
        Vox.Batch b = new Vox.Batch(light);
        PoseStack.Pose root = poseStack.last();
        int white = 0xFFFFFFFF;

        // ---- the leaves it floats on (obsidian)
        for (int k = 0; k < 7; k++) {
            float a = base + k * Mth.TWO_PI / 7 + .2f;
            poseStack.pushPose();
            poseStack.translate(0, .15f, 0);
            poseStack.scale(scale, scale, scale);
            poseStack.mulPose(new Quaternionf().rotationY(-a).rotateX(-Mth.HALF_PI + .12f));
            poseStack.scale(1, 1, .4f);
            b.shape(poseStack.last(), LEAF, 3.3f / 9, 0xFF8A7A96);
            poseStack.popPose();
        }

        // ---- the glass petals edged with gold, a line of light down each
        int vein = Vox.lit(zone, .35f + .25f * burst);
        float edge = fling > 0 ? fling * (1 - BossMesh.ramp(hit, 14, 22)) : 0;
        int seeThrough = Vox.argb(0xFFFFFF, Math.min(1, scale) * .8f);
        for (int r = RINGS.length - 1; r >= 0; r--) {
            Ring ring = RINGS[r];
            for (int k = 0; k < ring.count; k++) {
                float a = base + spin * (r % 2 == 0 ? 1 : -1) + (k + ring.offset) * Mth.TWO_PI / ring.count;
                float tilt = Mth.lerp(bloom, ring.closed, ring.open) + .2f;
                Vector3f at = new Vector3f(Mth.sin(a) * .2f * (3 - r) * SIZE, FLOAT + .1f * r, Mth.cos(a) * .2f * (3 - r) * SIZE);
                float slide = 0;
                if (r == 0) {
                    // The great petals break away and lie flat out along their wedges
                    tilt = Mth.lerp(fling, tilt, Mth.HALF_PI + .02f);
                    slide = fling * (radius * .55f);
                    at.y = Mth.lerp(fling, at.y, .25f);
                }
                float big = r == 0 ? 1 + .45f * fling : 1;
                float len = ring.length * scale * big;
                Vector3f out = new Vector3f(Mth.sin(a), 0, Mth.cos(a));
                at.add(new Vector3f(out).mul(slide));
                Vector3f dir = new Vector3f(out).mul(Mth.sin(tilt)).add(0, Mth.cos(tilt), 0);
                Vector3f side = new Vector3f(out.z, 0, -out.x);
                poseStack.pushPose();
                poseStack.translate(at.x, at.y, at.z);
                poseStack.mulPose(new Matrix3f(side, dir, new Vector3f(side).cross(dir).normalize()).getNormalizedRotation(new Quaternionf()));
                float cell = len / PETAL.length;
                poseStack.scale(ring.width / ring.length * PETAL.length / 7 * 1.15f, 1, .35f);
                PoseStack.Pose p = poseStack.last();
                b.shape(p, RIM, cell, white);
                b.shape(p, GLASS, cell, seeThrough);
                b.glowBox(p, -cell * .5f, cell, -cell * .7f, cell * .5f, len * .85f, cell * .7f, VoxMat.LIGHT, cell, vein);
                if (r == 0 && edge > .01f) {
                    int burn = Vox.lit(zone, edge);
                    for (int s = -1; s <= 1; s += 2) {
                        b.glowBox(p, s * cell * 3.6f - cell * .5f, cell * 2, -cell, s * cell * 3.6f + cell * .5f, cell * 9, cell, VoxMat.LIGHT, cell, burn);
                    }
                }
                poseStack.popPose();
            }
        }
        // The seed pod and its stamens, a spark of light on each
        poseStack.pushPose();
        poseStack.translate(0, FLOAT + .2f, 0);
        poseStack.scale(scale, scale * .75f, scale);
        b.shape(poseStack.last(), POD, .15f, white);
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.translate(0, FLOAT + .2f, 0);
        poseStack.scale(scale, scale, scale);
        for (int k = 0; k < 16; k++) {
            float a = k * Mth.TWO_PI / 16 + spin * 2;
            Vector3f from = new Vector3f(Mth.sin(a) * .5f, .3f, Mth.cos(a) * .5f);
            Vector3f to = new Vector3f(Mth.sin(a) * (.95f + .25f * bloom), .95f + .15f * (k % 3), Mth.cos(a) * (.95f + .25f * bloom));
            BossVox.rod(b, poseStack, from, to, .05f, VoxMat.GOLD, PX, white);
            b.cube(poseStack.last(), to.x, to.y, to.z, .1f, VoxMat.GOLD_ORNATE, PX, white);
        }
        poseStack.popPose();

        // ---- light: the heart, its burst, motes as it shatters
        Vector3f core = new Vector3f(0, FLOAT + .75f * scale, 0);
        BossVox.halo(b, root, view, core, (1.6f + 5 * burst) * scale + 1, 0xFFFFFF, Math.min(1, heart * .6f));
        BossVox.halo(b, root, view, core, (4 + 9 * burst) * scale, zone, Math.min(1, heart * .45f));
        BossVox.pool(b, root, 0, .06f, 0, radius * .8f * scale, zone, .12f + .3f * burst);
        if (gone > 0) {
            for (int k = 0; k < 40; k++) {
                float a = BossMesh.hash(seed + k) * Mth.TWO_PI;
                float r = BossMesh.hash(seed + k * 3) * radius * .8f * (.4f + gone);
                float y = FLOAT + BossMesh.hash(seed + k * 7) * 2 + gone * 2.5f;
                BossVox.mote(b, root, new Vector3f(Mth.sin(a) * r, y, Mth.cos(a) * r), .22f, Vox.lit(k % 4 == 0 ? 0xFFFFFF : zone, 1 - gone));
            }
        }
        b.flush(buffer);
    }
}
