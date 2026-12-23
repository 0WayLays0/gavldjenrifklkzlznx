package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import static com.waylays.arcanes.client.render.ElementFx.FULL;

/**
 * The Spirit Fists' pieces: a ghost's hand, clear as water ({@link SpiritHand}, {@link SpiritLook}), and the swirling
 * violet portals it comes out of.
 */
public final class FistMesh {
    public static final ResourceLocation CRYSTAL = ArcanesOublies.id("textures/entity/fists/crystal.png");
    public static final int SPIRIT = 0x28C8F0, PALE = 0xB0F6FF, VIOLET = 0x9A4DFF, MAGENTA = 0xE060FF;

    private FistMesh() {}

    /**
     * A ghostly hand, its wrist at {@code wrist}, its fingers pointing {@code forward}, the back of the hand toward
     * {@code back}; {@code size} blocks from the wrist to the last joints of the open fingers; {@code curl} 0 open to 1 a
     * fist; its forearm running {@code arm} blocks from the wrist along {@code armDir} (into its portal), in rags the
     * further it goes; a left hand if {@code left}; {@code glow} how strong its light (0 to 1).
     */
    public static void hand(PoseStack poseStack, Vector3f wrist, Vector3f forward, Vector3f back, Vector3f armDir, float size, float curl, float arm, boolean left, float glow) {
        if (size <= .01f) {
            return;
        }
        Vector3f f = new Vector3f(forward).normalize();
        Vector3f r = new Vector3f(f).cross(back);
        if (r.lengthSquared() < 1.0E-6f) {
            r = BossMesh.across(f);
        }
        r.normalize();
        Vector3f u = new Vector3f(r).cross(f).normalize();
        if (left) {
            r.negate();
        }
        SpiritLook.hand(poseStack.last(), wrist, r, u, f, armDir, size, curl, arm, glow);
    }

    /** What is seen through a portal, from either side: a round of its picture, turning. */
    private static void night(VertexConsumer c, PoseStack.Pose p, Vector3f centre, Vector3f a, Vector3f b, float r, float turn) {
        int segs = 32;
        for (int s = 0; s < segs * 2; s += 2) {
            int way = s < segs ? 1 : -1;
            // Its picture is round, in the middle of its square
            RenderHelper.vertex(c, p, centre.x, centre.y, centre.z, .5f, .5f, 0xFFFFFFFF, FULL, 0, 1, 0);
            for (int k = 0; k < 3; k++) {
                float o = way * (s + k) * Mth.TWO_PI / segs, cs = Mth.cos(o), sn = Mth.sin(o);
                RenderHelper.vertex(c, p, centre.x + (a.x * cs + b.x * sn) * r, centre.y + (a.y * cs + b.y * sn) * r, centre.z + (a.z * cs + b.z * sn) * r,
                        .5f + .45f * Mth.cos(o + turn), .5f + .45f * Mth.sin(o + turn), 0xFFFFFFFF, FULL, 0, 1, 0);
            }
        }
    }

    /**
     * A swirling violet portal round {@code centre}, facing {@code normal} (seen from both sides), {@code radius} across,
     * {@code shown} 0 to 1: a dark heart, a swirl turning round it, a soft light.
     */
    public static void portal(PoseStack poseStack, MultiBufferSource buffer, Vector3f centre, Vector3f normal, float radius, float age,
                              float shown) {
        if (shown <= .01f || radius <= .01f) {
            return;
        }
        Vector3f n = new Vector3f(normal).normalize();
        Vector3f a = BossMesh.across(n), b = new Vector3f(n).cross(a).normalize();
        float r = radius * shown;
        PoseStack.Pose p = poseStack.last();
        night(BossMesh.solid(buffer, BossMesh.VOID), p, centre, a, b, r * .78f, age * .02f);
        BossMesh.annulus(BossMesh.light(buffer, BossMesh.SWIRL), p, centre, a, b, r * .2f, r * 1.05f, 32, 2, age * .12f, age * .03f,
                BossMesh.glow(MAGENTA, .9f * shown), BossMesh.glow(VIOLET, .55f * shown), FULL, true);
        BossMesh.annulus(BossMesh.light(buffer, BossMesh.SWIRL), p, centre, a, b, r * .7f, r * 1.25f, 32, 3, -age * .08f, 0,
                BossMesh.glow(VIOLET, .6f * shown), BossMesh.glow(VIOLET, 0), FULL, true);
        // Its light, on either side of it (one turned to the eye was half hidden behind the portal itself)
        for (int side = -1; side <= 1; side += 2) {
            Vector3f at = new Vector3f(n).mul(side * .03f * r).add(centre);
            BossMesh.plate(BossMesh.light(buffer, BossMesh.GLOW), p, at, a, b, r * 3.2f, BossMesh.glow(VIOLET, .22f * shown), FULL);
        }
    }

    /** A ring of force running out over the ground from {@code centre}, {@code t} (0 to 1) of the way, out to {@code radius}. */
    public static void shock(PoseStack poseStack, MultiBufferSource buffer, Vector3f centre, float radius, float t) {
        if (t <= 0 || t >= 1) {
            return;
        }
        float r = radius * (.2f + .8f * t);
        float fade = 1 - t;
        BossMesh.annulus(BossMesh.light(buffer, BossMesh.RING), poseStack.last(), new Vector3f(centre).add(0, .12f, 0), new Vector3f(1, 0, 0),
                new Vector3f(0, 0, 1), r * .8f, r, 48, 1, 0, 0, BossMesh.glow(PALE, 0), BossMesh.glow(SPIRIT, .9f * fade), FULL, true);
    }
}
