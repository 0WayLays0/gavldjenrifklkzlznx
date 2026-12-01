package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.boss.Sculpt;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.waylays.arcanes.client.render.ElementFx.FULL;

/**
 * The Spirit Fists' pieces, modelled: a hand of jade spirit (a palm, four fingers of three joints that close into a
 * fist, a thumb, a forearm, crystals standing out of its back, linen wraps bound round its palm, wrist and forearm, a
 * soft jade glow round it all), the swirling violet portals it comes out of, and the jade rune circles on the ground.
 */
public final class FistMesh {
    public static final ResourceLocation SPIRIT = ArcanesOublies.id("textures/entity/fists/spirit.png");
    public static final ResourceLocation CRYSTAL = ArcanesOublies.id("textures/entity/fists/crystal.png");
    public static final ResourceLocation WRAP = ArcanesOublies.id("textures/entity/fists/wrap.png");
    public static final int JADE = 0x46E8A8, MINT = 0xB4FFE2, VIOLET = 0x9A4DFF, MAGENTA = 0xE060FF;

    /** The fingers across the hand (thumb side +x), their lengths, and how much each joint bends in a fist (degrees). */
    private static final float[] FINGER_X = {.225f, .075f, -.075f, -.225f};
    private static final float[] FINGER_LEN = {.92f, 1f, .95f, .8f};
    private static final float[] JOINT_LEN = {.22f, .16f, .13f};
    private static final float[] JOINT_BEND = {80, 95, 70};
    /** Crystals on the back of the hand and the forearm: x, height above it, z (the hand's own units). */
    private static final float[][] CRYSTALS = {{-.1f, .11f, .22f}, {.13f, .11f, .42f}, {0, .19f, -.3f}, {-.12f, .19f, -.62f}, {.1f, .19f, -.95f}};
    /** The linen wraps round the forearm: how far back from the wrist (the hand's own units), each turn a little aslant. */
    private static final float[] WRAP_AT = {.16f, .42f, .7f};
    private static final float WRAP_SLANT = .16f;
    /** The wraps round the palm (below the knuckles) and the wrist, in the hand's own space: they do not move as it closes. */
    private static final java.util.List<Box> HAND_WRAPS = java.util.List.of(
            new Box(new Vector3f(0, 0, .4f), new Vector3f(.318f, 0, 0), new Vector3f(0, .127f, .02f), new Vector3f(0, -.006f, .075f)),
            new Box(new Vector3f(0, 0, .18f), new Vector3f(.312f, 0, 0), new Vector3f(0, .124f, -.02f), new Vector3f(0, .006f, .06f)),
            new Box(new Vector3f(0, 0, -.03f), new Vector3f(.298f, 0, 0), new Vector3f(0, .168f, 0), new Vector3f(0, 0, .085f)));

    private FistMesh() {}

    /** One box of the hand, in its own space: its middle and its three half-axes. */
    private record Box(Vector3f centre, Vector3f hx, Vector3f hy, Vector3f hz) {}

    /**
     * A hand of jade spirit, its wrist at {@code wrist}, its fingers pointing {@code forward}, the back of the hand toward
     * {@code back}; {@code size} blocks from the wrist to the tips of the open fingers; {@code curl} 0 open to 1 a fist;
     * its forearm running {@code arm} blocks from the wrist along {@code armDir} (into its portal); a left hand if
     * {@code left}; {@code glow} how strong its light (0 to 1). Linen wraps are bound round its palm, its wrist and its
     * forearm, lit by {@code light} (the spirit itself shines).
     */
    public static void hand(PoseStack poseStack, MultiBufferSource buffer, Vector3f wrist, Vector3f forward, Vector3f back, Vector3f armDir, float size,
                            float curl, float arm, boolean left, float glow, int light) {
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
        PoseStack.Pose p = poseStack.last();
        VertexConsumer body = BossMesh.solid(buffer, SPIRIT);
        VertexConsumer halo = BossMesh.light(buffer, BossMesh.GLOW);
        int shine = BossMesh.glow(JADE, .4f * glow);
        for (Box b : handBoxes(curl)) {
            Vector3f c = toWorld(b.centre, wrist, r, u, f, size);
            Vector3f hx = axis(b.hx, r, u, f, size), hy = axis(b.hy, r, u, f, size), hz = axis(b.hz, r, u, f, size);
            BossMesh.box(body, p, c, hx, hy, hz, 0xFFFFFFFF, FULL);
            BossMesh.box(halo, p, c, new Vector3f(hx).mul(1.25f), new Vector3f(hy).mul(1.35f), new Vector3f(hz).mul(1.12f), shine, FULL);
        }
        VertexConsumer cloth = BossMesh.solid(buffer, WRAP);
        for (Box b : HAND_WRAPS) {
            BossMesh.box(cloth, p, toWorld(b.centre, wrist, r, u, f, size), axis(b.hx, r, u, f, size), axis(b.hy, r, u, f, size), axis(b.hz, r, u, f, size),
                    0xFFFFFFFF, light);
        }
        // The forearm, back along its own way into the portal
        if (arm > .05f) {
            Vector3f a = new Vector3f(armDir).normalize();
            Vector3f side = new Vector3f(r);
            Vector3f up = new Vector3f(a).cross(side);
            if (up.lengthSquared() < 1.0E-6f) {
                up = BossMesh.across(a);
            }
            up.normalize();
            Vector3f c = new Vector3f(a).mul(arm * .5f).add(wrist);
            Vector3f hx = new Vector3f(side).mul(.24f * size), hy = new Vector3f(up).mul(.19f * size), hz = new Vector3f(a).mul(arm * .5f);
            BossMesh.box(body, p, c, hx, hy, hz, 0xFFFFFFFF, FULL);
            BossMesh.box(halo, p, c, new Vector3f(hx).mul(1.3f), new Vector3f(hy).mul(1.4f), hz, shine, FULL);
            // Its wraps, turn after turn, each a little aslant
            for (int k = 0; k < WRAP_AT.length; k++) {
                float behind = WRAP_AT[k] * size, half = .075f * size;
                if (behind + half > arm) {
                    break;
                }
                float slant = (k % 2 == 0 ? 1 : -1) * WRAP_SLANT, cos = Mth.cos(slant), sin = Mth.sin(slant);
                Vector3f wc = new Vector3f(a).mul(behind).add(wrist);
                Vector3f wy = new Vector3f(up).mul(.208f * size * cos).add(new Vector3f(a).mul(.208f * size * sin));
                Vector3f wz = new Vector3f(a).mul(half * cos).sub(new Vector3f(up).mul(half * sin));
                BossMesh.box(cloth, p, wc, new Vector3f(side).mul(.257f * size), wy, wz, 0xFFFFFFFF, light);
            }
        }
        // Crystals standing out of the back of the hand and the forearm
        VertexConsumer crystal = BossMesh.solid(buffer, CRYSTAL);
        for (int k = 0; k < CRYSTALS.length; k++) {
            float[] cr = CRYSTALS[k];
            if (cr[2] < 0 && -cr[2] * size > arm) {
                continue;
            }
            Vector3f at = cr[2] < 0 ? new Vector3f(armDir).normalize().mul(-cr[2] * size).add(new Vector3f(u).mul(cr[1] * size)).add(new Vector3f(r).mul(cr[0] * size))
                    .add(wrist) : toWorld(new Vector3f(cr[0], cr[1], cr[2]), wrist, r, u, f, size);
            poseStack.pushPose();
            poseStack.translate(at.x, at.y, at.z);
            poseStack.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), u).rotateY(k * 1.3f));
            float s = (.09f + .03f * (k % 3)) * size;
            poseStack.scale(s, s * 1.6f, s);
            Sculpt.gem(crystal, poseStack.last(), 1, .4f, 1.2f, 6, 0xFFFFFFFF, FULL);
            poseStack.popPose();
        }
    }

    private static Vector3f toWorld(Vector3f local, Vector3f wrist, Vector3f r, Vector3f u, Vector3f f, float size) {
        return new Vector3f(r).mul(local.x * size).add(new Vector3f(u).mul(local.y * size)).add(new Vector3f(f).mul(local.z * size)).add(wrist);
    }

    private static Vector3f axis(Vector3f local, Vector3f r, Vector3f u, Vector3f f, float size) {
        return new Vector3f(r).mul(local.x * size).add(new Vector3f(u).mul(local.y * size)).add(new Vector3f(f).mul(local.z * size));
    }

    /** The boxes of a hand {@code curl} closed (0 open, 1 a fist), in its own space: +z its fingers, +y the back of the hand. */
    private static java.util.List<Box> handBoxes(float curl) {
        java.util.List<Box> out = new java.util.ArrayList<>();
        // The palm, and a cuff at the wrist
        out.add(new Box(new Vector3f(0, 0, .3f), new Vector3f(.3f, 0, 0), new Vector3f(0, .11f, 0), new Vector3f(0, 0, .3f)));
        out.add(new Box(new Vector3f(0, 0, -.04f), new Vector3f(.28f, 0, 0), new Vector3f(0, .15f, 0), new Vector3f(0, 0, .06f)));
        // The fingers: each joint bends towards the palm
        for (int i = 0; i < FINGER_X.length; i++) {
            Vector3f at = new Vector3f(FINGER_X[i], 0, .6f);
            float bent = 0;
            for (int j = 0; j < JOINT_LEN.length; j++) {
                bent += curl * JOINT_BEND[j] * Mth.DEG_TO_RAD;
                float len = JOINT_LEN[j] * FINGER_LEN[i];
                Vector3f d = new Vector3f(0, -Mth.sin(bent), Mth.cos(bent));
                Vector3f n = new Vector3f(0, Mth.cos(bent), Mth.sin(bent));
                out.add(new Box(new Vector3f(d).mul(len * .5f).add(at), new Vector3f(.07f, 0, 0), new Vector3f(n).mul(.075f), new Vector3f(d).mul(len * .5f)));
                at.add(new Vector3f(d).mul(len));
            }
        }
        // The thumb: out to the side when open, across the front of the fingers when closed
        Vector3f open0 = new Vector3f(.55f, -.05f, .8f).normalize(), shut0 = new Vector3f(-.6f, -.55f, .55f).normalize();
        Vector3f open1 = new Vector3f(.4f, -.05f, .9f).normalize(), shut1 = new Vector3f(-.85f, -.3f, .3f).normalize();
        Vector3f at = new Vector3f(.31f, -.04f, .14f);
        float[] lens = {.2f, .15f};
        Vector3f[] dirs = {new Vector3f(open0).lerp(shut0, curl).normalize(), new Vector3f(open1).lerp(shut1, curl).normalize()};
        for (int j = 0; j < 2; j++) {
            Vector3f d = dirs[j];
            Vector3f s = new Vector3f(d).cross(0, 1, 0);
            if (s.lengthSquared() < 1.0E-6f) {
                s.set(1, 0, 0);
            }
            s.normalize();
            Vector3f n = new Vector3f(s).cross(d).normalize();
            out.add(new Box(new Vector3f(d).mul(lens[j] * .5f).add(at), new Vector3f(s).mul(.075f), new Vector3f(n).mul(.07f), new Vector3f(d).mul(lens[j] * .5f)));
            at.add(new Vector3f(d).mul(lens[j]));
        }
        return out;
    }

    /**
     * A swirling violet portal round {@code centre}, facing {@code normal} (seen from both sides), {@code radius} across,
     * {@code shown} 0 to 1: a dark heart, a swirl turning round it, a soft light.
     */
    public static void portal(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f centre, Vector3f normal, float radius, float age,
                              float shown) {
        if (shown <= .01f || radius <= .01f) {
            return;
        }
        Vector3f n = new Vector3f(normal).normalize();
        Vector3f a = BossMesh.across(n), b = new Vector3f(n).cross(a).normalize();
        float r = radius * shown;
        PoseStack.Pose p = poseStack.last();
        BossMesh.annulus(BossMesh.solid(buffer, BossMesh.VOID), p, centre, a, b, 0, r * .78f, 32, 1, age * .02f, 0, 0xFFFFFFFF, 0xFFFFFFFF, FULL, true);
        BossMesh.annulus(BossMesh.light(buffer, BossMesh.SWIRL), p, centre, a, b, r * .2f, r * 1.05f, 32, 2, age * .12f, age * .03f,
                BossMesh.glow(MAGENTA, .9f * shown), BossMesh.glow(VIOLET, .55f * shown), FULL, true);
        BossMesh.annulus(BossMesh.light(buffer, BossMesh.SWIRL), p, centre, a, b, r * .7f, r * 1.25f, 32, 3, -age * .08f, 0,
                BossMesh.glow(VIOLET, .6f * shown), BossMesh.glow(VIOLET, 0), FULL, true);
        RitualMesh.billboard(BossMesh.light(buffer, BossMesh.GLOW), poseStack, view, centre, r * 3.2f, 0, -1, BossMesh.glow(VIOLET, .3f * shown), FULL);
    }

    /** A jade rune circle on the ground round {@code centre} (its feet), {@code radius} across, turning. */
    public static void runes(PoseStack poseStack, MultiBufferSource buffer, Vector3f centre, float radius, float age, float shown) {
        if (shown <= .01f) {
            return;
        }
        Vector3f at = new Vector3f(centre).add(0, .06f, 0);
        PoseStack.Pose p = poseStack.last();
        BossMesh.annulus(BossMesh.light(buffer, BossMesh.RUNES), p, at, new Vector3f(1, 0, 0), new Vector3f(0, 0, 1), radius * .35f, radius, 48, 3,
                age * .02f, 0, BossMesh.glow(JADE, .3f * shown), BossMesh.glow(JADE, .95f * shown), FULL, true);
        BossMesh.annulus(BossMesh.light(buffer, BossMesh.RUNES), p, new Vector3f(at).add(0, .01f, 0), new Vector3f(1, 0, 0), new Vector3f(0, 0, 1),
                radius * .12f, radius * .42f, 32, 2, -age * .04f, 0, BossMesh.glow(MINT, .8f * shown), BossMesh.glow(JADE, .3f * shown), FULL, true);
    }

    /** A ring of force running out over the ground from {@code centre}, {@code t} (0 to 1) of the way, out to {@code radius}. */
    public static void shock(PoseStack poseStack, MultiBufferSource buffer, Vector3f centre, float radius, float t) {
        if (t <= 0 || t >= 1) {
            return;
        }
        float r = radius * (.2f + .8f * t);
        float fade = 1 - t;
        BossMesh.annulus(BossMesh.light(buffer, BossMesh.RING), poseStack.last(), new Vector3f(centre).add(0, .12f, 0), new Vector3f(1, 0, 0),
                new Vector3f(0, 0, 1), r * .8f, r, 48, 1, 0, 0, BossMesh.glow(MINT, 0), BossMesh.glow(JADE, .9f * fade), FULL, true);
    }
}
