package com.waylays.arcanes.client.render.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.vox.Vox;
import com.waylays.arcanes.client.render.vox.VoxMat;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Iron Maidens, in blocks: round each foe a tall casket of black iron plates rises out of the ground, built in steps,
 * banded and riveted with gold, a stern iron face crowned with spikes on its head. Its two doors stand open, rows of
 * spikes inside them and a red light burning in its hollow; they creak while the warning runs, then slam shut on whoever
 * is still inside. Red light leaks from its seams; then it sinks back into the ground.
 */
public final class MaidenModel {
    /** The casket's height (before scaling), and where its doors end and its head begins. */
    private static final float HEIGHT = 3.7f, SHOULDER = 2.75f;
    /** How tall each step of its plates is. */
    private static final float STEP = .25f;
    private static final float PX = 1 / 16f;
    private static final float WALL = .14f;
    private static final int LINING = 0xFF5A2020;

    private MaidenModel() {}

    /** Half the casket's width at height {@code y}. */
    private static float width(float y) {
        float[] ys = {0, .5f, 1.2f, 1.7f, 2.2f, 2.6f, 2.75f, 2.9f, 3.2f, 3.5f, 3.7f};
        float[] ws = {.55f, .6f, .66f, .62f, .74f, .86f, .84f, .45f, .47f, .36f, 0};
        for (int i = 0; i + 1 < ys.length; i++) {
            if (y <= ys[i + 1]) {
                return Mth.lerp((y - ys[i]) / (ys[i + 1] - ys[i]), ws[i], ws[i + 1]);
            }
        }
        return 0;
    }

    /** Its width snapped to the pixel, so its steps line up like blocks. */
    private static float w(float y) {
        return Math.max(PX * 2, Math.round(width(y) / PX) * PX);
    }

    /** Round the foe's spot (the pose's origin), facing {@code yaw} (degrees); it slams shut {@code hit} ticks ago (negative before); {@code radius} its circle. */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float hit, float yaw, float radius, int zone, int seed,
                            int light) {
        float rise = BossMesh.ramp(age, 0, 14);
        float sink = BossMesh.ramp(hit, 16, 30);
        if (sink >= 1 || rise <= 0) {
            return;
        }
        float scale = radius / 2 * 1.25f;
        // Open wide, creaking; slammed shut in three ticks
        float open = hit < 0 ? 1.95f + .08f * Mth.sin(age * .5f) * BossMesh.ramp(hit, -40, -5) : 1.95f * (1 - BossMesh.ramp(hit, 0, 3));
        float jolt = hit >= 0 && hit < 6 ? Mth.sin(hit * 3) * .03f * (1 - hit / 6) : 0;
        float y0 = (rise - 1) * HEIGHT * scale - sink * HEIGHT * scale;
        Quaternionf turn = new Quaternionf().rotationY(-yaw * Mth.DEG_TO_RAD);
        Vox.Batch b = new Vox.Batch(light);
        PoseStack.Pose root = poseStack.last();
        float burn = .7f + .3f * Mth.sin(age * .7f);
        int white = 0xFFFFFFFF;

        poseStack.pushPose();
        poseStack.translate(0, y0, 0);
        poseStack.mulPose(turn);
        poseStack.mulPose(new Quaternionf().rotationZ(jolt));
        poseStack.scale(scale, scale, scale);
        PoseStack.Pose p = poseStack.last();
        // The base it stands on
        b.box(p, -1.1f, -.1f, -.85f, 1.1f, .16f, .85f, VoxMat.IRON, PX, 0xFF8A8098);
        // The back half, lined in dark red, spikes standing out of it
        for (float y = 0; y < SHOULDER - .01f; y += STEP) {
            float hw = w(y + STEP / 2), hd = Math.round(hw * .72f / PX) * PX;
            float top = Math.min(SHOULDER, y + STEP);
            b.box(p, -hw, y, -hd, hw, top, -WALL * .5f, VoxMat.IRON, PX, white);
            b.box(p, -hw + WALL, y, -WALL * .5f, hw - WALL, top, 0, VoxMat.IRON, PX, LINING);
        }
        for (int r = 0; r < 6; r++) {
            for (int k = 0; k < 4; k++) {
                float y = .3f + r * .42f;
                float hw = w(y);
                spike(b, poseStack, Mth.lerp((k + .5f) / 4, -hw + .2f, hw - .2f), y, 0, Mth.PI * .5f, .26f);
            }
        }
        // The doors: the front half split down its middle, each hung on its side
        for (int side = -1; side <= 1; side += 2) {
            poseStack.pushPose();
            float hinge = w(1.3f) * side;
            poseStack.translate(hinge, 0, 0);
            poseStack.mulPose(new Quaternionf().rotationY(side * open));
            poseStack.translate(-hinge, 0, 0);
            door(b, poseStack, side);
            poseStack.popPose();
        }
        // The head over the doors: its front a stern face, a crown of spikes on it
        for (float y = SHOULDER; y < HEIGHT - .01f; y += STEP) {
            float hw = w(y + STEP / 2), hd = Math.round(hw * .72f / PX) * PX;
            b.box(p, -hw, y, -hd, hw, Math.min(HEIGHT, y + STEP), hd, VoxMat.IRON, PX, white);
        }
        b.box(p, -.86f, SHOULDER - .06f, -.66f, .86f, SHOULDER + .06f, .66f, VoxMat.GOLD, PX, white);
        face(b, p, Vox.lit(zone, burn));
        for (int k = 0; k < 8; k++) {
            float a = k * Mth.TWO_PI / 8 + Mth.PI / 8;
            float hw = w(3.3f);
            poseStack.pushPose();
            poseStack.translate(Mth.cos(a) * hw, 3.2f, Mth.sin(a) * hw * .72f);
            poseStack.mulPose(new Quaternionf().rotationTo(0, 1, 0, Mth.cos(a) * .45f, 1, Mth.sin(a) * .35f));
            BossVox.spike(b, poseStack.last(), .14f, k % 2 == 0 ? .6f : .4f, 3, VoxMat.GOLD, VoxMat.LIGHT, PX);
            poseStack.popPose();
        }
        poseStack.popPose();

        // ---- light: the red glow of its hollow, the light leaking from its seams once shut
        Vector3f heart = turn.transform(new Vector3f(0, 1.4f, .1f).mul(scale)).add(0, y0, 0);
        float inside = hit < 0 ? .6f * Mth.clamp(open / 1.95f, 0, 1) : 0;
        float leak = hit >= 0 ? (1 - BossMesh.ramp(hit, 4, 20)) : 0;
        BossVox.halo(b, root, view, heart, 3.2f * scale, zone, inside + .35f * leak);
        Vector3f eye = turn.transform(new Vector3f(0, 3.22f, .4f).mul(scale)).add(0, y0, 0);
        BossVox.halo(b, root, view, eye, .9f * scale, zone, .5f * burn);
        if (leak > 0) {
            Vector3f bottom = turn.transform(new Vector3f(0, .16f, .5f).mul(scale)).add(0, y0, 0);
            Vector3f top = turn.transform(new Vector3f(0, SHOULDER, .62f).mul(scale)).add(0, y0, 0);
            b.beam(root, bottom, top, .12f * scale, age * .1f, Vox.lit(zone, leak));
        }
        b.flush(buffer);
    }

    /** A gold spike standing out of the casket's wall at (x, y, z), turned {@code a} about X from pointing up ({@code PI/2} points it at +Z). */
    private static void spike(Vox.Batch b, PoseStack poseStack, float x, float y, float z, float a, float len) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(new Quaternionf().rotationX(a));
        BossVox.spike(b, poseStack.last(), .1f, len, 2, VoxMat.GOLD, VoxMat.LIGHT, PX);
        poseStack.popPose();
    }

    /** The door on {@code side} (+1 right, -1 left), closed: its front, its side, lined in red, spikes inside, gold bands and hinges. */
    private static void door(Vox.Batch b, PoseStack poseStack, int side) {
        PoseStack.Pose p = poseStack.last();
        int white = 0xFFFFFFFF;
        for (float y = 0; y < SHOULDER - .01f; y += STEP) {
            float hw = w(y + STEP / 2), hd = Math.round(hw * .72f / PX) * PX;
            float top = Math.min(SHOULDER, y + STEP);
            float x0 = side > 0 ? 0 : -hw, x1 = side > 0 ? hw : 0;
            b.box(p, x0, y, hd - WALL, x1, top, hd, VoxMat.IRON, PX, white);
            float s0 = side > 0 ? hw - WALL : -hw, s1 = side > 0 ? hw : -hw + WALL;
            b.box(p, s0, y, 0, s1, top, hd - WALL, VoxMat.IRON, PX, white);
            float l0 = side > 0 ? .005f : -hw + WALL, l1 = side > 0 ? hw - WALL : -.005f;
            b.box(p, l0, y, hd - WALL - .03f, l1, top, hd - WALL, VoxMat.IRON, PX, LINING);
        }
        for (float y : new float[] {.35f, 1.25f, 2.2f}) {
            float hw = w(y) + .02f, hd = Math.round(w(y) * .72f / PX) * PX + .02f;
            float x0 = side > 0 ? 0 : -hw, x1 = side > 0 ? hw : 0;
            b.box(p, x0, y - .05f, hd - .06f, x1, y + .05f, hd, VoxMat.GOLD, PX, white);
            b.box(p, side > 0 ? hw - .06f : -hw, y - .05f, 0, side > 0 ? hw : -hw + .06f, y + .05f, hd, VoxMat.GOLD, PX, white);
            // A rivet where the band meets the seam
            b.box(p, side > 0 ? .04f : -.12f, y - .04f, hd, side > 0 ? .12f : -.04f, y + .04f, hd + .04f, VoxMat.GOLD, PX, white);
        }
        // The hinges up its side
        for (float y : new float[] {.6f, 1.6f, 2.45f}) {
            float hw = w(y);
            b.box(p, side * hw - .06f, y - .15f, -.06f, side * hw + .06f, y + .15f, .06f, VoxMat.GOLD, PX, white);
        }
        // The spikes inside it, pointing in
        for (int r = 0; r < 6; r++) {
            for (int k = 0; k < 3; k++) {
                float y = .3f + r * .42f;
                float hw = w(y), hd = Math.round(hw * .72f / PX) * PX;
                float x = side * Mth.lerp((k + .5f) / 3, .12f, hw - WALL - .1f);
                spike(b, poseStack, x, y, hd - WALL - .03f, -Mth.PI * .5f, .34f);
            }
        }
    }

    /** The stern face on the front of its head: a brow, a long nose, closed lips, slits for eyes burning {@code eyes}. */
    private static void face(Vox.Batch b, PoseStack.Pose p, int eyes) {
        int iron = 0xFFC8C0D0;
        float z = Math.round(w(3.2f) * .72f / PX) * PX;
        b.box(p, -.25f, 3.29f, z, .25f, 3.36f, z + .1f, VoxMat.IRON, PX, iron);
        b.box(p, -.04f, 2.97f, z, .04f, 3.29f, z + .12f, VoxMat.IRON, PX, iron);
        b.box(p, -.1f, 2.92f, z, .1f, 2.97f, z + .07f, VoxMat.IRON, PX, iron);
        for (int side = -1; side <= 1; side += 2) {
            b.box(p, side * .13f - .07f, 3.2f, z - .01f, side * .13f + .07f, 3.24f, z + .02f, VoxMat.LIGHT, PX, 0xFF000000 | eyes, eyes);
            b.box(p, side * .2f - .05f, 2.99f, z, side * .2f + .05f, 3.13f, z + .06f, VoxMat.IRON, PX, iron);
        }
    }
}
