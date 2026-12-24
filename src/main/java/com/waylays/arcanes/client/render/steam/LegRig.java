package com.waylays.arcanes.client.render.steam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.boss.BossMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The Galvanic Leg, built in blocks like the arcane prosthesis and of the same matters: gold, copper and bronze, a pink energy
 * running down its grooves from the stone at its hip to its toes. A flared plate over the thigh, an axle with its wheels at the knee, a
 * shin in two storeys with a spring behind it, a foot that stands on three claws.
 * Its parts are in sixteenths of a block: Y runs down it, its front is -Z. A thigh hangs from the hip, a shin from the knee, a foot from
 * the ankle.
 */
public final class LegRig {
    /** Where the knee is under the hip, the ankle under the knee (sixteenths of a block). */
    static final float KNEE = 4.3f, ANKLE = 4.9f;
    /** The pink of its lightning, and of its brightest. */
    static final int STORM = Flow.LIGHT, PALE = Flow.SURGE;
    private static final int FULL = 0xF000F0;
    private static final Piece THIGH = built(LegRig::thigh), WHEEL = built(p -> p.blockWheel(Skin.DIAL, Skin.GOLD, 1.5f, .2f)), SHIN = built(LegRig::shin), FOOT = built(LegRig::foot);

    private LegRig() {}

    // ---------------------------------------------------------------- its parts

    private static Piece built(java.util.function.Consumer<Piece> maker) {
        return Piece.built(3, maker);
    }

    private static Vector3f px(float x, float y, float z) {
        return new Vector3f(x, y, z).div(16);
    }

    private static void thigh(Piece p) {
        // The hip: a square of bronze on a beaded edge; under it, four posts round a groove on each side
        p.slab(Skin.GOLD, 1.5f, -.5f, -.1f).slab(Skin.BRONZE, 1.75f, -.1f, .7f).slab(Skin.TRIM, 1.85f, .6f, .95f);
        p.slab(Skin.SHELL, 1.2f, .95f, 3.3f);
        SteamArm.posts(p, Skin.COPPER, .4f, 1.5f, .95f, 3.3f);
        // Two plates hung from the hip, flared: a great one over the outer side with a stone in it, a smaller one before it with a wheel
        p.ps.pushPose();
        p.ps.translate(-1.65f, .1f, 0);
        p.ps.mulPose(Axis.ZP.rotation(.13f));
        p.cube(Skin.BRONZE, -.45f, 0, -1.55f, 0, 2.7f, 1.55f).cube(Skin.TRIM, -.6f, 2.65f, -1.7f, .1f, 3.05f, 1.7f).cube(Skin.GOLD, -.6f, -.25f, -1.65f, .1f, .1f, 1.65f);
        SteamArm.set(p, -.45f, 1.4f, 0, .55f);
        p.ps.popPose();
        p.ps.pushPose();
        p.ps.mulPose(Axis.YP.rotation(-Mth.HALF_PI));
        p.ps.translate(-1.6f, .1f, 0);
        p.ps.mulPose(Axis.ZP.rotation(.10f));
        p.cube(Skin.COPPER, -.4f, 0, -1.25f, 0, 2.1f, 1.25f).cube(Skin.TRIM, -.55f, 2.05f, -1.4f, .1f, 2.4f, 1.4f);
        p.ps.translate(-.5f, 1.05f, 0);
        p.ps.mulPose(Axis.YP.rotation(Mth.HALF_PI));
        p.blockWheel(Skin.GOLD, Skin.GOLD, .8f, .18f).cube(Skin.ROSE_GEM, -.28f, -.28f, -.4f, .28f, .28f, .4f);
        p.ps.popPose();
        // The knee: an axle across it, eight-sided, a stone at each end; its cap before it, a point standing up out of it
        p.cube(Skin.GOLD, -1.3f, KNEE - 1, -1, 1.3f, KNEE + 1, 1);
        p.ps.pushPose();
        p.ps.translate(0, KNEE, 0);
        p.ps.mulPose(Axis.XP.rotation(Mth.PI / 4));
        p.cube(Skin.COPPER, -1.2f, -1, -1, 1.2f, 1, 1);
        p.ps.popPose();
        for (int s = -1; s <= 1; s += 2) {
            p.cube(Skin.ROSE_GEM, s * 1.65f - .4f, KNEE - .48f, -.48f, s * 1.65f + .4f, KNEE + .48f, .48f);
        }
        p.cube(Skin.BRONZE, -.85f, KNEE - 1, -1.75f, .85f, KNEE + .8f, -1.1f).cube(Skin.TRIM, -.95f, KNEE + .7f, -1.85f, .95f, KNEE + 1.05f, -1).cube(Skin.GOLD, -.5f, KNEE - 1.7f, -1.85f, .5f, KNEE - 1, -1.3f);
    }

    private static void shin(Piece p) {
        // Two storeys: broad under the knee, slimmer to the ankle
        p.slab(Skin.TRIM, 1.6f, .85f, 1.2f).slab(Skin.SHELL, 1.1f, 1.2f, 2.7f).slab(Skin.SHELL, .9f, 2.7f, 3.9f);
        SteamArm.posts(p, Skin.COPPER, .38f, 1.45f, 1.2f, 2.7f);
        SteamArm.posts(p, Skin.BRONZE, .38f, 1.2f, 2.7f, 3.9f);
        // The spring behind it: a ram of steel in a sleeve of gold, three turns of copper round it
        p.cube(Skin.GOLD, -.5f, .8f, 1.35f, .5f, 1.9f, 2.25f).cube(Skin.STEEL, -.25f, 1.9f, 1.55f, .25f, 4.5f, 2.05f);
        for (int i = 0; i < 3; i++) {
            p.cube(Skin.COPPER, -.5f, 2.2f + i * .65f, 1.3f, .5f, 2.5f + i * .65f, 2.3f);
        }
        // The ankle: a beaded edge, an axle with a stone at each end
        p.slab(Skin.TRIM, 1.35f, 3.85f, 4.2f).cube(Skin.GOLD, -1.15f, ANKLE - .65f, -.65f, 1.15f, ANKLE + .65f, .65f).cube(Skin.ROSE_GEM, -1.45f, ANKLE - .35f, -.35f, 1.45f, ANKLE + .35f, .35f);
        p.cube(Skin.BRONZE, -.5f, 4.1f, .6f, .5f, 4.7f, 2.15f);
    }

    private static void foot(Piece p) {
        // The heel, the instep in two steps, the sole of iron on its beaded edge
        p.cube(Skin.BRONZE, -1.1f, .45f, -.9f, 1.1f, 1.8f, 1.55f).cube(Skin.COPPER, -1, .95f, -2.1f, 1, 1.8f, -.9f);
        p.cube(Skin.TRIM, -1.25f, 1.75f, -2.2f, 1.25f, 2.05f, 1.7f).cube(Skin.IRON, -1.15f, 2.05f, -2.1f, 1.15f, 2.6f, 1.6f);
        // Three claws before it, a spur behind
        for (int i = -1; i <= 1; i++) {
            float x = i * .78f, far = i == 0 ? .45f : 0;
            p.cube(Skin.GOLD, x - .34f, 1.5f, -3.2f - far, x + .34f, 2.6f, -2).cube(Skin.STEEL, x - .22f, 1.95f, -4 - far, x + .22f, 2.6f, -3.2f - far);
        }
        p.cube(Skin.GOLD, -.35f, .9f, 1.5f, .35f, 1.7f, 2.2f).cube(Skin.STEEL, -.2f, 1.1f, 2.2f, .2f, 1.55f, 2.7f);
    }

    // ---------------------------------------------------------------- drawing

    /**
     * How it stands: {@code there}: how much of it is put together, from the hip down (0 to 1); {@code bend}: its knee, {@code point}: its foot (radians); {@code squeezed}: how far
     * its shin is driven in, before a leap or after a fall; {@code power}: how brightly its energy runs.
     */
    public record Stance(float there, float bend, float point, float squeezed, float power, float age, int seed) {}

    /** From the hip, in the frame of a leg (Y down it, its front -Z). {@code eye}: where it is looked at from, in that frame (null: no sparks). */
    public static void draw(PoseStack ps, MultiBufferSource b, Stance s, Vector3f eye, int light) {
        above(ps, b, s, light);
        ps.pushPose();
        ps.translate(0, KNEE / 16, 0);
        ps.mulPose(new Quaternionf().rotationX(s.bend));
        ps.translate(0, -s.squeezed * .8f / 16, 0);
        below(ps, b, s, eye, light);
        ps.popPose();
    }

    /** Its thigh and its knee, from the hip. */
    public static void above(PoseStack ps, MultiBufferSource b, Stance s, int light) {
        float there = Mth.clamp(s.there * 3, 0, 1);
        part(ps, b, THIGH, there, light);
        if (there < 1) {
            return;
        }
        Flow.Beat beat = beat(s);
        ps.pushPose();
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        // Its wheels, outside and in, turn as the knee bends, and never quite stop
        for (int i = -1; i <= 1; i += 2) {
            ps.pushPose();
            ps.translate(i * 1.5f, KNEE, 0);
            ps.mulPose(Axis.YP.rotation(Mth.HALF_PI));
            ps.mulPose(Axis.ZP.rotation(s.age * .05f + s.bend * 2));
            WHEEL.draw(ps, b, light);
            ps.popPose();
        }
        Flow.round(ps, b, beat, 0, 1.32f, .45f, .95f, 3.3f);
        // On the plate over its outer side, a line on either side of the stone
        ps.translate(-1.65f, .1f, 0);
        ps.mulPose(Axis.ZP.rotation(.13f));
        Flow.line(ps, b, beat, 0, -.52f, .25f, -1.3f, -.3f, 2.6f, -1.05f);
        Flow.line(ps, b, beat, 0, -.52f, .25f, 1.05f, -.3f, 2.6f, 1.3f);
        ps.popPose();
    }

    private static Flow.Beat beat(Stance s) {
        return new Flow.Beat(s.age, Mth.clamp(s.power - .55f, 0, 1), 1);
    }

    /** Its shin and its foot, from the knee. */
    public static void below(PoseStack ps, MultiBufferSource b, Stance s, Vector3f eye, int light) {
        float t = s.there * 3;
        if (t <= 1) {
            return;
        }
        Flow.Beat beat = beat(s);
        part(ps, b, SHIN, Mth.clamp(t - 1, 0, 1), light);
        if (t > 2) {
            ps.pushPose();
            ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
            Flow.round(ps, b, beat, KNEE, 1.26f, .45f, 1.2f, 2.7f);
            Flow.round(ps, b, beat, KNEE, 1.02f, .42f, 2.7f, 3.85f);
            ps.popPose();
            ps.pushPose();
            ps.translate(0, ANKLE / 16, 0);
            ps.mulPose(new Quaternionf().rotationX(s.point));
            part(ps, b, FOOT, Mth.clamp(t - 2, 0, 1), light);
            if (t >= 3) {
                // Forward along the instep, then out along each claw
                ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
                ps.mulPose(Axis.XP.rotation(-Mth.HALF_PI));
                Flow.line(ps, b, beat, KNEE + ANKLE, -.22f, .9f, .88f, .22f, 2.1f, 1.1f);
                for (int i = -1; i <= 1; i++) {
                    Flow.line(ps, b, beat, KNEE + ANKLE, i * .78f - .1f, 2.1f, 1.43f, i * .78f + .1f, i == 0 ? 3.6f : 3.15f, 1.65f);
                }
            }
            ps.popPose();
        }
        if (t >= 2 && s.power > .3f && eye != null) {
            sparks(ps, b, s, eye);
        }
    }

    private static void part(PoseStack ps, MultiBufferSource b, Piece piece, float there, int light) {
        if (there <= .01f) {
            return;
        }
        float k = there * there * (3 - 2 * there);
        ps.pushPose();
        if (k < 1) {
            // It grows out of the part above, turning into its place
            ps.mulPose(new Quaternionf().rotationY((1 - k) * 2.4f));
            ps.scale(.3f + .7f * k, k, .3f + .7f * k);
        }
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        piece.draw(ps, b, light);
        ps.popPose();
    }

    /** Small lightning that plays about the shin. */
    private static void sparks(PoseStack ps, MultiBufferSource b, Stance s, Vector3f eye) {
        int beat = (int) (s.age / 2.5f);
        for (int i = 0; i < 2; i++) {
            int h = s.seed + beat * 31 + i * 977;
            if (BossMesh.hash(h) > .10f + .45f * s.power) {
                continue;
            }
            float a = BossMesh.hash(h + 1) * Mth.TWO_PI, e = a + 1.6f * (BossMesh.hash(h + 2) - .5f);
            bolt(ps, b, eye, px(Mth.cos(a) * 1.8f, 1.4f, Mth.sin(a) * 1.8f), px(Mth.cos(e) * 1.5f, 3.6f, Mth.sin(e) * 1.5f), h, .007f, .9f * s.power, 5);
        }
    }

    /** Lightning from {@code from} to {@code to}, seen from {@code eye}: a halo, a body, a core that is nearly white. */
    static void bolt(PoseStack ps, MultiBufferSource b, Vector3f eye, Vector3f from, Vector3f to, int seed, float wide, float k, int n) {
        if (k < .01f) {
            return;
        }
        VertexConsumer glow = BossMesh.light(b, BossMesh.BEAM);
        Vector3f[] way = BossMesh.jagged(from, to, n, .16f, seed);
        for (int i = 0; i + 1 < way.length; i++) {
            float t = (i + .5f) / (way.length - 1), w = wide * (.55f + .9f * BossMesh.hash(seed + i * 7)) * (.5f + Mth.sin(t * Mth.PI));
            band(glow, ps, eye, way[i], way[i + 1], w * 5, BossMesh.glow(STORM, .30f * k));
            band(glow, ps, eye, way[i], way[i + 1], w * 1.9f, BossMesh.glow(STORM, .75f * k));
            band(glow, ps, eye, way[i], way[i + 1], w * .75f, BossMesh.glow(PALE, k));
        }
    }

    private static void band(VertexConsumer c, PoseStack ps, Vector3f eye, Vector3f a, Vector3f b, float w, int argb) {
        Vector3f s = new Vector3f(b).sub(a).cross(new Vector3f(eye).sub(a));
        if (s.lengthSquared() < 1.0E-10f) {
            return;
        }
        s.normalize(w);
        BossMesh.quad2(c, ps.last(), new Vector3f(a).sub(s), new Vector3f(a).add(s), new Vector3f(b).add(s), new Vector3f(b).sub(s), 0, .5f, 1, .5f, 1, .5f, 0, .5f, argb, argb, FULL);
    }
}
