package com.waylays.arcanes.client.render.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.vox.Vox;
import com.waylays.arcanes.client.render.vox.VoxMat;
import com.waylays.arcanes.client.render.vox.VoxShape;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Map;

/**
 * Clock of Fate, in blocks: the ground round the caster becomes the face of a great clock. A rim of gold blocks rises
 * round it, twelve pixel numerals of gold stand at the hours, the minutes marked in the ground and a ring of light
 * burning in it; a gear of gold turns under the caster's feet. Its minute hand, a long pixel blade of gold, ticks back
 * and forth while the warning runs, then sweeps the whole face round, each hour of ground burning as it passes over
 * it; the hour hand follows behind.
 */
public final class ClockModel {
    private static final String[] NUMERALS = {"XII", "I", "II", "III", "IIII", "V", "VI", "VII", "VIII", "IX", "X", "XI"};
    private static final float PX = 1 / 16f;
    private static final VoxShape[] NUMERAL = new VoxShape[12];
    /** The minute hand, pointing along +X: a counterweight, a slim shaft, a pierced lozenge, a spear point. */
    private static final String[] MINUTE = {
            "............X...........",
            "X..........XXX.....X....",
            "XX........XX.XX....XXX..",
            "XXXXXXXXXXX...XXXXXXXXXX",
            "XX........XX.XX....XXX..",
            "X..........XXX.....X....",
            "............X...........",
    };
    /** The hour hand, broader and shorter. */
    private static final String[] HOUR = {
            ".........XX.....",
            "X.......XXXX....",
            "XX.....XX..XXX..",
            "XXXXXXXX....XXXX",
            "XX.....XX..XXX..",
            "X.......XXXX....",
            ".........XX.....",
    };
    private static final VoxShape MINUTE_HAND = VoxShape.art(MINUTE, Map.of('X', VoxMat.GOLD), 1, true);
    private static final VoxShape HOUR_HAND = VoxShape.art(HOUR, Map.of('X', VoxMat.GOLD_ORNATE), 1, true);
    static final int GEAR_R = 22;
    /** The gear underfoot: eighteen teeth round a pierced wheel, its axle along Y. */
    static final VoxShape GEAR = VoxShape.of(2 * GEAR_R + 1, 2, 2 * GEAR_R + 1, ClockModel::gearCell, GEAR_R + .5f, 1, GEAR_R + .5f);

    static {
        for (int h = 0; h < 12; h++) {
            NUMERAL[h] = VoxShape.art(numeral(NUMERALS[h]), Map.of('X', VoxMat.GOLD), 1, false);
        }
    }

    private ClockModel() {}

    /** A roman numeral in pixels, five tall, a serif bar along its top and its foot. */
    private static String[] numeral(String text) {
        StringBuilder[] rows = new StringBuilder[7];
        for (int i = 0; i < 7; i++) {
            rows[i] = new StringBuilder();
        }
        for (int c = 0; c < text.length(); c++) {
            String[] g = switch (text.charAt(c)) {
                case 'I' -> new String[] {"X", "X", "X", "X", "X"};
                case 'V' -> new String[] {"X.X", "X.X", "X.X", "X.X", ".X."};
                default -> new String[] {"X.X", "X.X", ".X.", "X.X", "X.X"};
            };
            for (int i = 0; i < 5; i++) {
                rows[i + 1].append(c > 0 ? "." : "").append(g[i]);
            }
        }
        int w = rows[1].length();
        rows[0].append("X".repeat(w));
        rows[6].append("X".repeat(w));
        String[] out = new String[7];
        for (int i = 0; i < 7; i++) {
            out[i] = rows[i].toString();
        }
        return out;
    }

    private static VoxMat gearCell(int x, int y, int z) {
        float dx = x - GEAR_R, dz = z - GEAR_R;
        float d = Mth.sqrt(dx * dx + dz * dz);
        float a = (float) Math.atan2(dz, dx);
        float tooth = (a / Mth.TWO_PI * 18 % 1 + 1) % 1;
        if (d < 18.5f && d >= 15) {
            return VoxMat.GOLD;
        }
        if (d >= 18.5f && d < 22 && tooth < .5f) {
            return VoxMat.GOLD;
        }
        if (d < 4) {
            return d < 2 ? VoxMat.GOLD_ORNATE : VoxMat.GOLD;
        }
        if (d < 15) {
            // Six spokes, the rest pierced
            float s = (a / Mth.TWO_PI * 6 % 1 + 1) % 1;
            return s < .12f || s > .88f ? VoxMat.GOLD : null;
        }
        return null;
    }

    /** The minute hand's direction as a Minecraft yaw (degrees) {@code hit} ticks after the first hour burns. */
    private static float hand(float yaw0, float hit, int slices, int step) {
        float per = 360f / slices;
        if (hit < 0) {
            // Ticking back and forth, an hour before the first
            float tick = Mth.floor(-hit / 5) % 2 == 0 ? 0 : 4;
            return yaw0 - per - tick;
        }
        // Over the middle of each hour as it burns
        return yaw0 + Math.min(hit / step, slices) * per;
    }

    private static Vector3f dir(float yaw) {
        float r = yaw * Mth.DEG_TO_RAD;
        return new Vector3f(-Mth.sin(r), 0, Mth.cos(r));
    }

    /** Round the caster (the pose's origin), its first hour toward {@code yaw0}; {@code hit} ticks since the first hour burned. */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float hit, float yaw0, int slices, int step, float radius,
                            int zone, int seed, int light) {
        float rise = BossMesh.ramp(age, 0, 16);
        float done = slices * step;
        float sink = BossMesh.ramp(hit, done + 6, done + 20);
        float k = rise * (1 - sink);
        if (k < .01f) {
            return;
        }
        float minute = hand(yaw0, hit, slices, step);
        float hour = yaw0 - 15 + (hit > 0 ? Math.min(hit, done) / done * 30 : 0);
        float lift = (k - 1) * 1.2f;
        Vox.Batch b = new Vox.Batch(light);
        PoseStack.Pose root = poseStack.last();
        int white = 0xFFFFFFFF;

        // ---- gold: the rim in blocks, the numerals, the minute marks
        int n = 64;
        for (int i = 0; i < n; i++) {
            float yaw = yaw0 + i * 360f / n;
            float half = (radius + .2f) * Mth.PI / n + .02f;
            poseStack.pushPose();
            poseStack.translate(0, lift, 0);
            poseStack.mulPose(new Quaternionf().rotationY(-yaw * Mth.DEG_TO_RAD));
            PoseStack.Pose p = poseStack.last();
            b.box(p, -half, 0, radius - .05f, half, .42f, radius + .45f, VoxMat.GOLD, PX * 2, white);
            b.box(p, -half * .9f, 0, radius - .65f, half * .9f, .14f, radius - .45f, VoxMat.GOLD, PX * 2, 0xFFE0C080);
            poseStack.popPose();
        }
        for (int h = 0; h < 12; h++) {
            float yaw = yaw0 + h * 30;
            Vector3f d = dir(yaw);
            float r = radius - 1.6f;
            poseStack.pushPose();
            poseStack.translate(d.x * r, lift, d.z * r);
            // Facing the middle, tilted back
            poseStack.mulPose(new Quaternionf().rotationY(-(yaw + 180) * Mth.DEG_TO_RAD).rotateX(-.55f));
            b.shape(poseStack.last(), NUMERAL[h], 1.4f / 7, white);
            poseStack.popPose();
        }
        for (int m = 0; m < 60; m++) {
            if (m % 5 == 0) {
                continue;
            }
            poseStack.pushPose();
            poseStack.translate(0, lift, 0);
            poseStack.mulPose(new Quaternionf().rotationY(-(yaw0 + m * 6) * Mth.DEG_TO_RAD));
            b.box(poseStack.last(), -.06f, 0, radius - 1.1f, .06f, .16f, radius - .65f, VoxMat.GOLD, PX, 0xFFE0C080);
            poseStack.popPose();
        }
        // The gear under the caster's feet, turning
        poseStack.pushPose();
        poseStack.translate(0, lift + .1f, 0);
        poseStack.mulPose(new Quaternionf().rotationY(age * .03f));
        b.shape(poseStack.last(), GEAR, .1f, white);
        poseStack.popPose();
        // The hands: the hour hand, broad and short; the minute hand, a long blade; the cap over the pivot
        hand(b, poseStack, HOUR_HAND, HOUR[0].length(), hour, lift + .75f, radius * .58f);
        hand(b, poseStack, MINUTE_HAND, MINUTE[0].length(), minute, lift + .5f, radius * .96f);
        b.box(root, -.5f, lift + .55f, -.5f, .5f, lift + .9f, .5f, VoxMat.GOLD, PX * 2, white);
        b.box(root, -.3f, lift + .9f, -.3f, .3f, lift + 1.06f, .3f, VoxMat.GOLD_ORNATE, PX * 2, white);

        // ---- light: rings burning in the ground, the edge of the blade, the hour burning under the hand
        BossVox.ring(b, root, 0, .06f, 0, radius - .3f, zone, .75f * k);
        BossVox.ring(b, root, 0, .07f, 0, radius - 2.6f, zone, .5f * k);
        BossVox.ring(b, root, 0, .08f, 0, 2.6f, BossMesh.mix(zone, 0xFFFFFF, .4f), .6f * k);
        Vector3f tip = dir(minute).mul(radius * .96f).add(0, lift + .55f, 0);
        b.beam(root, new Vector3f(0, lift + .55f, 0), tip, .3f + (hit >= 0 && hit <= done ? .25f : 0), age * .05f, Vox.lit(zone, .6f * k));
        if (hit >= 0 && hit <= done + 4) {
            // A wake of light behind the sweeping hand, in slabs
            for (int i = 0; i < 10; i++) {
                float a = minute - (i + .5f) * 4;
                float chord = radius * 4 * Mth.DEG_TO_RAD * .5f + .03f;
                poseStack.pushPose();
                poseStack.mulPose(new Quaternionf().rotationY(-a * Mth.DEG_TO_RAD));
                b.glowBox(poseStack.last(), -chord, .25f, 1.5f, chord, .33f, radius, VoxMat.LIGHT, .5f, Vox.lit(zone, .55f * (1 - i / 10f) * k));
                poseStack.popPose();
            }
        }
        b.flush(buffer);
    }

    /** A hand of the clock pointing toward {@code yaw}, {@code len} long from its counterweight to its point, {@code y} over the ground. */
    private static void hand(Vox.Batch b, PoseStack poseStack, VoxShape shape, int width, float yaw, float y, float len) {
        float cell = len / width;
        poseStack.pushPose();
        poseStack.translate(0, y, 0);
        // The art lies along +X; turn it to point along the hand's way, flat on the ground, its pivot two pixels from its end
        poseStack.mulPose(new Quaternionf().rotationY(-(yaw + 90) * Mth.DEG_TO_RAD).rotateX(-Mth.HALF_PI));
        poseStack.translate((width / 2f - 2.5f) * cell, 0, 0);
        poseStack.scale(1, 1, .4f);
        b.shape(poseStack.last(), shape, cell, 0xFFFFFFFF);
        poseStack.popPose();
    }
}
