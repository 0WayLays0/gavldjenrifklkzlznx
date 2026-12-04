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

/**
 * Pendulum of Doom, in blocks: from a ring of light high over the strip hangs a pendulum: a gear of gold at its pivot, a
 * long rod of black iron bound with gold, and a great crescent blade of steel built of pixels, a skeleton's skull at its
 * hub, its edge burning. Drawn back to one end of the strip, trembling, it is let go: it swings through the strip, back
 * and forth, a sheet of light trailing its edge; then it rises back into the sky.
 */
public final class PendulumModel {
    /** The blade: an outer arc (its edge) and an inner arc (its back), round a point above its hub. */
    private static final float EDGE = 3.6f, BACK = 2.6f, ARC_Y = 2.2f;
    private static final float CELL = .2f;
    private static final int W = 37, H = 14;
    private static final VoxShape BLADE = VoxShape.of(W, H, 2, (x, y, z) -> crescent(x, y, false), W / 2f, (EDGE - ARC_Y) / CELL, 1);
    private static final VoxShape EDGE_LIGHT = VoxShape.of(W, H, 2, (x, y, z) -> crescent(x, y, true), W / 2f, (EDGE - ARC_Y) / CELL, 1);

    private PendulumModel() {}

    /** Whether cell (x, y) of the blade's grid (its bottom at the arc's lowest point) is steel, or the burning edge. */
    private static VoxMat crescent(int x, int y, boolean edge) {
        float px = (x - (W - 1) / 2f) * CELL, py = (y + .5f) * CELL + ARC_Y - EDGE;
        float dx = px, dy = py - ARC_Y;
        float d = Mth.sqrt(dx * dx + dy * dy);
        float a = (float) Math.toDegrees(Math.atan2(dy, dx));
        if (a < -150 || a > -30 || d < BACK || d > EDGE) {
            return null;
        }
        boolean rim = d > EDGE - CELL * 1.2f;
        if (edge) {
            return rim ? VoxMat.LIGHT : null;
        }
        return rim ? null : d < BACK + CELL ? VoxMat.IRON : VoxMat.STEEL;
    }

    /** Its angle from hanging straight down (radians, along the strip) {@code hit} ticks after its first pass. */
    private static float angle(float hit, int swing, int swings, float amp) {
        if (hit < -swing * .5f) {
            return -amp;
        }
        float last = (swings - 1) * swing + swing * .5f;
        return amp * Mth.sin(Mth.PI * Math.min(hit, last) / swing);
    }

    /**
     * Over the middle of its strip (the pose's origin), hung from {@code pivot}; the strip runs along {@code yaw}
     * (degrees); its first pass {@code hit} ticks ago (negative before), {@code swings} passes {@code swing} ticks apart;
     * the strip {@code length} long.
     */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f pivot, float age, float hit, int swing, int swings,
                            float yaw, float length, int zone, int seed, int light) {
        float form = BossMesh.ramp(age, 0, 18);
        float done = (swings - 1) * swing + swing * .5f;
        float rise = BossMesh.ramp(hit, done + 4, done + 24);
        if (rise >= 1) {
            return;
        }
        float rod = pivot.y - 1.3f;
        float amp = (float) Math.asin(Math.min(.95f, length * .5f / rod));
        float theta = angle(hit, swing, swings, amp);
        // Trembling before it is let go
        if (hit < -swing * .5f) {
            theta += Mth.sin(age * 1.7f) * .01f * BossMesh.ramp(hit, -40, -swing * .5f);
        }
        Vector3f top = new Vector3f(pivot).add(0, (1 - form) * 6 + rise * rise * 20, 0);
        Quaternionf frame = new Quaternionf().rotationY(-(yaw + 90) * Mth.DEG_TO_RAD).rotateZ(theta);
        float speed = Math.abs(Mth.cos(Mth.PI * Math.min(hit, done) / swing)) * (hit >= -swing * .5f && hit <= done ? 1 : 0);
        Vox.Batch b = new Vox.Batch(light);
        PoseStack.Pose root = poseStack.last();
        int white = 0xFFFFFFFF;

        poseStack.pushPose();
        poseStack.translate(top.x, top.y, top.z);
        poseStack.mulPose(frame);
        PoseStack.Pose p = poseStack.last();
        // The rod of iron, bound with gold
        b.box(p, -.16f, -rod + 2.2f, -.16f, .16f, 0, .16f, VoxMat.IRON, 1 / 16f, white);
        for (int k = 1; k <= 5; k++) {
            float y = -rod * k / 6.5f;
            b.box(p, -.24f, y - .08f, -.24f, .24f, y + .08f, .24f, VoxMat.GOLD, 1 / 16f, white);
        }
        // The gear at the pivot, turning
        poseStack.pushPose();
        poseStack.mulPose(new Quaternionf().rotationZ(age * .05f).rotateX(Mth.HALF_PI));
        b.shape(poseStack.last(), ClockModel.GEAR, 1.4f / ClockModel.GEAR_R, white);
        poseStack.popPose();
        // The crescent blade, its edge burning; the hub with a skull grinning out of each face
        poseStack.pushPose();
        poseStack.translate(0, -rod, 0);
        poseStack.scale(1, 1, .8f);
        b.shape(poseStack.last(), BLADE, CELL, white);
        int burn = Vox.lit(BossMesh.mix(zone, 0xFFFFFF, .3f), .6f + .4f * speed);
        b.shape(poseStack.last(), EDGE_LIGHT, CELL, 0xFF000000 | burn, burn);
        poseStack.popPose();
        float hub = -rod + ARC_Y;
        b.box(p, -.75f, hub - .75f, -.22f, .75f, hub + .75f, .22f, VoxMat.GOLD, 1 / 16f, white);
        b.box(p, -.5f, hub - .5f, -.3f, .5f, hub + .5f, .3f, VoxMat.GOLD_ORNATE, 1 / 16f, white);
        for (int side = -1; side <= 1; side += 2) {
            poseStack.pushPose();
            poseStack.translate(0, hub - .5f, side * .3f);
            poseStack.mulPose(new Quaternionf().rotationY(side < 0 ? Mth.PI : 0));
            poseStack.scale(.9f, .9f, .9f);
            BossVox.skull(b, poseStack, .25f, Vox.lit(zone, .9f));
            poseStack.popPose();
        }
        poseStack.popPose();

        // ---- light: the sheet it trails, the ring of light it hangs from
        if (speed > .2f) {
            float dir = Math.signum(Mth.cos(Mth.PI * Math.min(hit, done) / swing));
            for (int i = 0; i < 8; i++) {
                float back = theta - dir * (i + 1) * .05f;
                poseStack.pushPose();
                poseStack.translate(top.x, top.y, top.z);
                poseStack.mulPose(new Quaternionf().rotationY(-(yaw + 90) * Mth.DEG_TO_RAD).rotateZ(back));
                b.glowBox(poseStack.last(), -EDGE * .7f, -rod - 1.4f, -.05f, EDGE * .7f, -rod - .2f, .05f, VoxMat.LIGHT, .4f, Vox.lit(zone, .3f * speed * (1 - i / 8f)));
                poseStack.popPose();
            }
        }
        BossVox.ring(b, root, top.x, top.y + .5f, top.z, 5.5f, zone, .85f * (1 - rise));
        BossVox.ring(b, root, top.x, top.y + .45f, top.z, 3.6f, BossMesh.mix(zone, 0xFFFFFF, .4f), .6f * (1 - rise));
        BossVox.halo(b, root, view, new Vector3f(top).add(0, .5f, 0), 6, zone, .3f * (1 - rise));
        b.flush(buffer);
    }
}
