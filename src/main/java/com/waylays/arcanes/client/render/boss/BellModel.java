package com.waylays.arcanes.client.render.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.vox.Vox;
import com.waylays.arcanes.client.render.vox.VoxMat;
import com.waylays.arcanes.client.render.vox.VoxShape;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Bell of Doom, in cubes: a great bronze bell, green with age, built ring of pixels on ring of pixels, lowered out of the
 * sky on two iron chains from a beam of riveted iron. A crown of gold spikes rings its shoulder, a band of runestone burns
 * round its waist, its lip is gold; an iron clapper hangs in its mouth. It swings and tolls three times: at each toll the
 * runes flare and a ring of sound bursts from its lip, falls to the ground and races out over it. Then it is drawn back up.
 */
public final class BellModel {
    public static final ResourceLocation BRONZE = ArcanesOublies.id("textures/entity/boss/m_bronze.png");
    public static final ResourceLocation IRON = ArcanesOublies.id("textures/entity/boss/m_iron_plate.png");
    public static final ResourceLocation GOLD = ArcanesOublies.id("textures/entity/boss/m_gold_chased.png");
    public static final ResourceLocation RUNE_BAND = ArcanesOublies.id("textures/entity/boss/m_rune_band.png");

    /** The bell's outside, lip to crown ({r, y}); one unit is SCALE blocks. */
    private static final float[] OUTSIDE = {2.02f, -3.0f, 2.16f, -2.96f, 2.2f, -2.86f, 2.14f, -2.72f, 2.0f, -2.52f, 1.78f, -2.3f, 1.55f, -2.0f, 1.38f, -1.62f,
            1.27f, -1.2f, 1.2f, -.8f, 1.17f, -.5f, 1.12f, -.28f, 1.0f, -.12f, .78f, -.03f, .45f, .01f, 0, .02f};
    private static final float SCALE = 1.6f;
    /** Cells to a unit of the bell. */
    private static final int K = 8;
    private static final float BAND_LOW = -1.75f, BAND_HIGH = -1.05f;
    private static final int R = 18;
    private static final VoxShape SHAPE = VoxShape.of(2 * R + 1, 3 * K + 5, 2 * R + 1, (x, y, z) -> rune(x, y, z) ? null : cell(x, y, z), R + .5f, 3 * K,
            R + .5f);
    private static final VoxShape GLYPHS = VoxShape.of(2 * R + 1, 3 * K + 5, 2 * R + 1, (x, y, z) -> rune(x, y, z) ? VoxMat.LIGHT : null, R + .5f, 3 * K,
            R + .5f);
    private static final VoxShape CLAPPER = VoxShape.ball(2.5f, (x, y, z) -> VoxMat.IRON);

    private BellModel() {}

    /** The bell's radius at height {@code y} on its outside (between profile points). */
    private static float radiusAt(float y) {
        for (int i = 0; i + 3 < OUTSIDE.length; i += 2) {
            float y0 = OUTSIDE[i + 1], y1 = OUTSIDE[i + 3];
            if (y >= y0 && y <= y1) {
                return Mth.lerp((y - y0) / Math.max(y1 - y0, 1.0E-4f), OUTSIDE[i], OUTSIDE[i + 2]);
            }
        }
        return y > 0 ? 0 : 1;
    }

    /** Whether (x, y, z) is a pixel of one of the runes round the band, on its skin. */
    private static boolean rune(int x, int y, int z) {
        int row = y - 11;
        if (row < 0 || row > 3) {
            return false;
        }
        float dx = x - R, dz = z - R;
        float d = Mth.sqrt(dx * dx + dz * dz);
        float uy = -3f + (y + .5f) / K;
        float out = radiusAt(uy) * K;
        if (d > out || d <= out - 1) {
            return false;
        }
        int col = Math.floorMod((int) Math.floor((Math.atan2(dz, dx) / Mth.TWO_PI + .5) * 64), 64);
        int cx = col % 4;
        if (cx == 3) {
            return false;
        }
        return BossVox.rune(col / 4, cx, row);
    }

    private static VoxMat cell(int x, int y, int z) {
        float uy = -3f + (y + .5f) / K;
        float dx = x - R, dz = z - R;
        float d = Mth.sqrt(dx * dx + dz * dz);
        if (uy <= .02f) {
            float out = radiusAt(uy) * K;
            float in = uy > -.3f ? 0 : out - 1.7f;
            if (d <= out && d >= in) {
                if (y == 0) {
                    return VoxMat.GOLD;
                }
                boolean skin = d > out - 1;
                if (skin && uy > BAND_LOW && uy < BAND_HIGH) {
                    return VoxMat.BLACKSTONE;
                }
                for (float bead : new float[] {-.4f, BAND_HIGH + .08f, BAND_LOW - .08f, -2.58f}) {
                    if (skin && Math.abs(uy - bead) < .07f) {
                        return VoxMat.GOLD;
                    }
                }
                return VoxMat.BRONZE;
            }
        }
        // The crown of spikes round the shoulder, leaning out, tall and short in turn
        float shoulder = radiusAt(-.36f) * K;
        for (int k = 0; k < 16; k++) {
            float ka = (k + .5f) * Mth.TWO_PI / 16;
            float len = k % 2 == 0 ? .62f : .36f;
            float rise = uy + .36f;
            if (rise < 0 || rise > len) {
                continue;
            }
            float rr = shoulder + rise * .35f * K;
            float ex = Mth.cos(ka) * rr - dx, ez = Mth.sin(ka) * rr - dz;
            float w = 1.1f * (1 - rise / len) + .35f;
            if (ex * ex + ez * ez < w * w) {
                return VoxMat.GOLD;
            }
        }
        // The loop that crowns it
        if (Math.abs(dz) < .5f && uy > .02f) {
            float ly = (uy - .3f) * K;
            float ring = Mth.sqrt(dx * dx + ly * ly);
            if (Math.abs(ring - 2.2f) < .8f && (uy > .1f || Math.abs(dx) > 1)) {
                return VoxMat.BRONZE;
            }
        }
        return null;
    }

    /**
     * Under it (the pose's origin), the bell hanging at {@code bell}; {@code hit} ticks since its first toll (negative
     * before), tolling every {@code every} ticks, three times; its rings reach {@code radius}.
     */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f bell, float age, float hit, int every, float radius,
                            int zone, int seed, int light) {
        float end = every * 2 + 12;
        // Lowered out of the sky, then drawn back up
        float down = BossMesh.ramp(age, 0, 18);
        float up = BossMesh.ramp(hit, end, end + 16);
        float lift = 14 * (1 - down) * (1 - down) + 16 * up * up;
        if (up >= 1) {
            return;
        }
        // Its swing: a kick at each toll, rocking on dying away; the clapper lags behind
        float swing = 0, clap = 0, flare = 0;
        for (int k = 0; k < 3; k++) {
            float s = hit - k * every + 4;
            if (s >= 0) {
                swing += .2f * (float) Math.exp(-s / 9) * Mth.sin(s * .42f);
                clap += .34f * (float) Math.exp(-s / 7) * Mth.sin(s * .42f - 1.1f);
            }
            float t = hit - k * every;
            if (t >= 0) {
                flare = Math.max(flare, (float) Math.exp(-t / 5));
            }
        }
        // Before the first toll it trembles, as if something stirred in it
        if (hit < 0) {
            swing += Mth.sin(age * 2.3f) * .02f * BossMesh.ramp(hit, -30, 0);
        }
        float glow = Mth.clamp((.45f + .2f * Mth.sin(age * .25f)) * down * (1 - up) + flare * .8f, 0, 1);
        Vector3f top = new Vector3f(bell).add(0, lift, 0);
        float yokeY = .9f * SCALE;
        Vox.Batch b = new Vox.Batch(light);
        PoseStack.Pose root = poseStack.last();

        // The bell, its runes lit by how it tolls
        poseStack.pushPose();
        hang(poseStack, top, yokeY, swing);
        b.shape(poseStack.last(), SHAPE, 1f / K, 0xFFFFFFFF);
        b.shape(poseStack.last(), GLYPHS, 1f / K, 0xFF000000 | BossMesh.mix(0x6A4A1E, 0xFFE8A0, glow), Vox.lit(BossMesh.mix(zone, 0xFFFFFF, .3f), .25f + .75f * glow));
        // The straps over the crown, up to the beam
        for (int side = -1; side <= 1; side += 2) {
            b.box(poseStack.last(), side * .62f - .1f, -.05f, -.08f, side * .62f + .1f, yokeY / SCALE - .1f, .08f, VoxMat.IRON, 1f / K, 0xFFFFFFFF);
        }
        // The clapper: a rod and a heavy ball, swinging behind the bell
        poseStack.translate(0, -.3f, 0);
        poseStack.mulPose(new Quaternionf().rotationX(clap));
        b.box(poseStack.last(), -.08f, -2.1f, -.08f, .08f, 0, .08f, VoxMat.IRON, 1f / K, 0xFFFFFFFF);
        poseStack.translate(0, -2.35f, 0);
        b.shape(poseStack.last(), CLAPPER, 1f / K, 0xFFFFFFFF);
        poseStack.popPose();

        // The beam it hangs from, riveted iron capped with gold, and the chains up into the sky
        poseStack.pushPose();
        poseStack.translate(top.x, top.y + yokeY, top.z);
        PoseStack.Pose p = poseStack.last();
        b.box(p, -3.05f, -.31f, -.35f, 3.05f, .31f, .35f, VoxMat.IRON, 1 / 16f, 0xFFFFFFFF);
        b.box(p, -3.35f, -.38f, -.42f, -3.05f, .38f, .42f, VoxMat.GOLD, 1 / 16f, 0xFFFFFFFF);
        b.box(p, 3.05f, -.38f, -.42f, 3.35f, .38f, .42f, VoxMat.GOLD, 1 / 16f, 0xFFFFFFFF);
        for (int side = -1; side <= 1; side += 2) {
            BossVox.chain(b, poseStack, new Vector3f(side * 2.7f, .3f, 0), new Vector3f(side * 3.6f, 15, 0), .5f, VoxMat.IRON);
        }
        poseStack.popPose();

        // A ring of light in the sky it came down from
        float sky = top.y + yokeY + 14;
        BossVox.ring(b, root, top.x, sky, top.z, 7, zone, .8f * (1 - up));
        BossVox.ring(b, root, top.x, sky - .2f, top.z, 4.5f, BossMesh.mix(zone, 0xFFFFFF, .4f), .6f * (1 - up));
        // Rings of sound: each toll a ring bursting from the lip, falling to the ground round the caster and racing out over it
        float lipY = top.y - 3.0f * SCALE;
        for (int k = 0; k < 3; k++) {
            float s = hit - k * every;
            if (s < 0 || s > 18) {
                continue;
            }
            float t = s / 18, f = 1 - t;
            for (int w = 0; w < 3; w++) {
                float tw = Math.max(0, t - w * .08f);
                float drop = Math.min(1, tw * 3);
                float y = Mth.lerp(drop, lipY, .15f + w * .05f);
                float x = Mth.lerp(drop, top.x, 0), z = Mth.lerp(drop, top.z, 0);
                float r = Mth.lerp(drop, 2.2f * SCALE, 1.5f) + radius * Math.max(0, tw * 1.25f - .25f);
                BossVox.ring(b, root, x, y, z, r * 1.07f, w == 0 ? 0xFFFFFF : zone, f * (1 - w * .3f));
            }
        }
        BossVox.halo(b, root, view, new Vector3f(top).add(0, -1.6f * SCALE, 0), 5 + 7 * flare, zone, (.1f + .4f * flare) * (1 - up));
        b.flush(buffer);
    }

    /** A ball's profile for the lathe, bottom to top. */
    static float[] sphere(float r, int n) {
        float[] s = new float[2 * (n + 1)];
        for (int i = 0; i <= n; i++) {
            float a = -Mth.HALF_PI + i * Mth.PI / n;
            s[2 * i] = Math.max(0, Mth.cos(a) * r);
            s[2 * i + 1] = Mth.sin(a) * r;
        }
        return s;
    }

    /** To the bell's own space: hung from the beam {@code yokeY} over {@code top}, swung {@code swing} about it. */
    private static void hang(PoseStack poseStack, Vector3f top, float yokeY, float swing) {
        poseStack.translate(top.x, top.y + yokeY, top.z);
        poseStack.mulPose(new Quaternionf().rotationX(swing));
        poseStack.translate(0, -yokeY, 0);
        poseStack.scale(SCALE, SCALE, SCALE);
    }
}
