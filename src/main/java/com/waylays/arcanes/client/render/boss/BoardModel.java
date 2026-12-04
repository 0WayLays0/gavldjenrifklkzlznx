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
 * Infernal Checkerboard, in blocks: a board of five by five great squares rises out of the ground, slabs of black tile and
 * of bone-white marble, each with a pentacle of pixels on it, framed in gold, a black rook of stone and gold standing
 * guard at each corner. The pentacles of one colour kindle, then those squares burst in towers of crimson hellfire; then
 * the others' in towers of violet soul-fire; then the board sinks back into the ground.
 */
public final class BoardModel {
    private static final float TILE = .22f;
    private static final int STAR = 13;
    /** A pentacle in a circle, a line of pixels. */
    private static final VoxShape PENTACLE = VoxShape.of(STAR, 1, STAR, BoardModel::pentacle, STAR / 2f, 0, STAR / 2f);

    private BoardModel() {}

    private static VoxMat pentacle(int x, int y, int z) {
        float c = (STAR - 1) / 2f;
        float dx = x - c, dz = z - c;
        float r = c - .3f;
        if (Math.abs(Mth.sqrt(dx * dx + dz * dz) - r) < .55f) {
            return VoxMat.LIGHT;
        }
        for (int i = 0; i < 5; i++) {
            float a0 = -Mth.HALF_PI + i * Mth.TWO_PI / 5, a1 = -Mth.HALF_PI + ((i + 2) % 5) * Mth.TWO_PI / 5;
            float ax = Mth.cos(a0) * r, az = Mth.sin(a0) * r, bx = Mth.cos(a1) * r, bz = Mth.sin(a1) * r;
            float lx = bx - ax, lz = bz - az;
            float t = Mth.clamp(((dx - ax) * lx + (dz - az) * lz) / (lx * lx + lz * lz), 0, 1);
            float ex = ax + lx * t - dx, ez = az + lz * t - dz;
            if (ex * ex + ez * ez < .3f) {
                return VoxMat.LIGHT;
            }
        }
        return null;
    }

    /**
     * Round the board's middle (the pose's origin), turned {@code yaw} (degrees); {@code grid} squares of {@code cell}
     * a side; the first colour bursts {@code hit} ticks ago (negative before), the second {@code wave} ticks after it.
     */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float hit, float yaw, float cell, int grid, int wave,
                            int[] zones, int seed, int light) {
        float end = wave + 26;
        float sink = BossMesh.ramp(hit, end, end + 14);
        if (sink >= 1) {
            return;
        }
        int half = grid / 2;
        float yawRad = -yaw * Mth.DEG_TO_RAD;
        Quaternionf turn = new Quaternionf().rotationY(yawRad);
        float size = cell * grid;
        Vox.Batch b = new Vox.Batch(light);
        PoseStack.Pose root = poseStack.last();
        int white = 0xFFFFFFFF;

        // ---- the squares, rising in a wave from the middle, each a block of tile with its pentacle
        for (int gx = -half; gx <= half; gx++) {
            for (int gz = -half; gz <= half; gz++) {
                int colour = Math.floorMod(gx + gz, 2);
                float delay = Math.abs(gx) * 2 + Math.abs(gz) * 2;
                float rise = BossMesh.ramp(age, delay, delay + 8) * (1 - sink);
                // A square shakes as it bursts, cracked and sunk a little after
                float burst = hit - colour * wave;
                float shake = burst >= -6 && burst < 0 ? Mth.sin(age * 3 + gx * 5 + gz * 7) * .04f : 0;
                float drop = burst > 0 ? .08f * BossMesh.ramp(burst, 0, 4) : 0;
                float warm = BossMesh.ramp(burst, -30, 0) * (1 - BossMesh.ramp(burst, 14, 24)) * (1 - sink);
                float pulse = .6f + .4f * Mth.sin(age * (.3f + .5f * warm) + gx + gz);
                poseStack.pushPose();
                poseStack.mulPose(turn);
                poseStack.translate(gx * cell + shake, (rise - 1) * .6f - drop, gz * cell);
                PoseStack.Pose p = poseStack.last();
                float w = cell * .475f;
                b.box(p, -w, 0, -w, w, TILE, w, colour == 0 ? VoxMat.TILE_BLACK : VoxMat.MARBLE, w * 2 / 16, colour == 0 ? 0xFFB0A8C0 : white);
                poseStack.translate(0, TILE + .01f, 0);
                b.shapeGlow(poseStack.last(), PENTACLE, cell * .85f / STAR, Vox.lit(zones[colour], (.15f + .85f * warm) * pulse * rise));
                poseStack.popPose();
            }
        }
        // ---- the frame of gold and the rooks
        float frame = BossMesh.ramp(age, 6, 16) * (1 - sink);
        for (int s = 0; s < 4; s++) {
            poseStack.pushPose();
            poseStack.mulPose(turn);
            poseStack.translate(0, (frame - 1) * .8f, 0);
            poseStack.mulPose(new Quaternionf().rotationY(s * Mth.HALF_PI));
            b.box(poseStack.last(), -size * .5f - .5f, 0, size * .5f, size * .5f, .42f, size * .5f + .5f, VoxMat.GOLD, 1 / 8f, white);
            poseStack.popPose();
        }
        float rooks = BossMesh.ramp(age, 8, 22) * (1 - sink);
        if (rooks > 0) {
            for (int s = 0; s < 4; s++) {
                rook(b, poseStack, turn, s, size, rooks);
            }
        }

        // ---- light: the towers of fire, the light over the rooks
        for (int gx = -half; gx <= half; gx++) {
            for (int gz = -half; gz <= half; gz++) {
                int colour = Math.floorMod(gx + gz, 2);
                float burst = hit - colour * wave;
                if (burst < -14 || burst > 24) {
                    continue;
                }
                Vector3f at = turn.transform(new Vector3f(gx * cell, TILE, gz * cell));
                poseStack.pushPose();
                poseStack.translate(at.x, at.y, at.z);
                WaterMesh.View local = new WaterMesh.View(view.camera(), new Vector3f(view.eye()).sub(at));
                BossVox.fireTower(b, poseStack, local, 6.5f + BossMesh.hash(seed + gx * 5 + gz) * 2.5f, cell * .7f, BossMesh.ramp(burst, -14, 0),
                        BossMesh.ramp(burst, 0, 3), BossMesh.ramp(burst, 12, 24), age + gx * 3 + gz * 7, seed + gx * 31 + gz * 17, zones[colour]);
                poseStack.popPose();
            }
        }
        for (int s = 0; s < 4; s++) {
            Vector3f top = turn.transform(new Vector3f((s % 2 == 0 ? -1 : 1) * (size * .5f + .9f), 4.2f * rooks, (s < 2 ? -1 : 1) * (size * .5f + .9f)));
            BossVox.halo(b, root, view, top, 3.5f, zones[s % 2], .5f * rooks);
        }
        b.flush(buffer);
    }

    /** A rook of black stone at corner {@code s}: a stepped base, a tower banded in gold, a red gem, a crown of battlements. */
    private static void rook(Vox.Batch b, PoseStack poseStack, Quaternionf turn, int s, float size, float rooks) {
        Vector3f at = turn.transform(new Vector3f((s % 2 == 0 ? -1 : 1) * (size * .5f + .9f), (rooks - 1) * 4.5f, (s < 2 ? -1 : 1) * (size * .5f + .9f)));
        poseStack.pushPose();
        poseStack.translate(at.x, at.y, at.z);
        poseStack.mulPose(turn);
        poseStack.scale(1.2f, 1.2f, 1.2f);
        PoseStack.Pose p = poseStack.last();
        float px = 1 / 8f;
        int stone = 0xFFB0A8C0, white = 0xFFFFFFFF;
        b.box(p, -1.05f, 0, -1.05f, 1.05f, .3f, 1.05f, VoxMat.BLACKSTONE, px, stone);
        b.box(p, -1.1f, .12f, -1.1f, 1.1f, .2f, 1.1f, VoxMat.GOLD, px, white);
        b.box(p, -.85f, .3f, -.85f, .85f, .6f, .85f, VoxMat.BLACKSTONE, px, stone);
        b.box(p, -.65f, .6f, -.65f, .65f, 2.6f, .65f, VoxMat.BLACKSTONE, px, stone);
        b.box(p, -.68f, .88f, -.68f, .68f, .96f, .68f, VoxMat.GOLD, px, white);
        b.box(p, -.68f, 2.34f, -.68f, .68f, 2.42f, .68f, VoxMat.GOLD, px, white);
        b.box(p, -.85f, 2.6f, -.85f, .85f, 2.85f, .85f, VoxMat.BLACKSTONE, px, stone);
        b.box(p, -.98f, 2.85f, -.98f, .98f, 3.45f, .98f, VoxMat.BLACKSTONE, px, stone);
        b.box(p, -1.0f, 2.98f, -1.0f, 1.0f, 3.06f, 1.0f, VoxMat.GOLD, px, white);
        // The battlements: a merlon at each corner and in the middle of each side
        for (int mx = -1; mx <= 1; mx++) {
            for (int mz = -1; mz <= 1; mz++) {
                if (mx == 0 && mz == 0) {
                    continue;
                }
                if (mx != 0 && mz != 0 || (mx + mz) % 2 != 0) {
                    float x = mx * .74f, z = mz * .74f;
                    b.box(p, x - .24f, 3.45f, z - .24f, x + .24f, 3.85f, z + .24f, VoxMat.BLACKSTONE, px, stone);
                }
            }
        }
        b.box(p, -.14f, 1.55f, .65f, .14f, 1.85f, .72f, VoxMat.TILE_RED, px, white, 0xFF5060);
        poseStack.popPose();
    }
}
