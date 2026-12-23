package com.waylays.arcanes.client.render.eclipse;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.steam.Metal;
import com.waylays.arcanes.client.render.steam.Piece;
import com.waylays.arcanes.entity.eclipse.EclipseTimes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The Eclipse Frame, piece by piece, in place of the body it is worn on: slender, cut in facets like a black stone, crimson
 * edged with platinum over a dark weave, a black sun ringed with light on the breast, a mask of black glass with one line of
 * light across it, two blades swept back from the brow like the horns of a crescent. An original design. Each piece lies in
 * the frame of a part of the body (a sixteenth of a block a unit, Y down, the front at -Z; the limbs about their own axis, from
 * their joint), flies in and locks at its own moment ({@link Plate#time}), and leaves the other way round.
 */
public final class EclipseSuit {
    /** The parts it is made of: the limbs in two, that bend at the elbow and the knee. */
    public enum Part { HEAD, BODY, RIGHT_ARM, LEFT_ARM, RIGHT_FOREARM, LEFT_FOREARM, RIGHT_THIGH, LEFT_THIGH, RIGHT_SHIN, LEFT_SHIN }

    /** A piece: its metal, its light, its middle (blocks), where it comes from, when (ticks), whether it is the mask. */
    private record Plate(Piece metal, Piece light, Vector3f mid, Vector3f out, float time, boolean mask) {}

    /** Ticks since it was called; since it was dismissed (less than 0: it is not); how far the helmet is folded away; how bright its light; its thrust; its heat;
     * how far each arm is raised to fire, its hand bent back; how full its palms are; how worn its plates. */
    public record State(float age, float ending, float open, float power, float thrust, float heat, float right, float left, float charge, float worn) {
        public State(float age, float ending, float open, float power, float thrust, float heat) {
            this(age, ending, open, power, thrust, heat, 0, 0, 0, 0);
        }

        public State(float age, float ending, float open, float power) {
            this(age, ending, open, power, 0, 0);
        }
    }

    /** When the sun lights, the mask shuts, its line lights, all is done (ticks). */
    private static final int SUN = EclipseTimes.SUN, SHUT = EclipseTimes.SHUT, EYES = EclipseTimes.EYES, WHOLE = EclipseTimes.WHOLE;
    private static final float FLY = 9, TURN = Mth.TWO_PI;
    private static final int FULL = 0xF000F0, COLD = 0x8CD8FF, WHITE = 0xE8F8FF;

    private static final Metal CRIMSON = metal("plate", 0xFFB01C28), DEEP = metal("plate", 0xFF23262D), SILVER = metal("plate", 0xFFE6ECF4), GLASS = metal("plate", 0xFF0E1015), WEAVE = metal("weave", 0xFFFFFFFF), LIGHT = metal("light", 0xFFFFFFFF);
    /** Sections: round; cut square; with a keel before; the front, the back and the outside of a limb (outside: +X). */
    private static final float[] ROUND = round(12), CUT = {.5f, -1, 1, -.45f, 1, .45f, .5f, 1, -.5f, 1, -1, .45f, -1, -.45f, -.5f, -1},
            KEEL = {-1, .35f, -.85f, -.45f, -.42f, -.9f, 0, -1.12f, .42f, -.9f, .85f, -.45f, 1, .35f}, BACK = {1, -.2f, .92f, .5f, .45f, 1, -.45f, 1, -.92f, .5f, -1, -.2f},
            OUT = {-.8f, -.8f, -.2f, -1, .45f, -.92f, .92f, -.45f, 1, .1f, .85f, .6f, .4f, .95f, -.2f, 1, -.8f, .8f};
    private static final List<List<Plate>> PLATES = new ArrayList<>();
    private static final Piece[] UNDER = new Piece[Part.values().length];
    private static final float SUN_Y = 3.15f, SUN_Z = -3.55f;
    private static final Piece SUN_RIM = Piece.of(p -> {
        p.ps.translate(0, SUN_Y / 16, SUN_Z / 16);
        p.ps.mulPose(new Quaternionf().rotationX(-Mth.HALF_PI));
        p.turned(SILVER, 6, 6, 1.75f / 16, -.6f / 16, 1.7f / 16, .1f / 16, 1.45f / 16, .32f / 16, 1.3f / 16, .15f / 16);
        p.turned(GLASS, 24, 1, .98f / 16, .05f / 16, .9f / 16, .24f / 16, .5f / 16, .36f / 16, .02f / 16, .40f / 16);
    }), SUN_LIGHT = Piece.of(p -> {
        p.ps.translate(0, SUN_Y / 16, SUN_Z / 16);
        p.ps.mulPose(new Quaternionf().rotationX(-Mth.HALF_PI));
        p.turned(LIGHT, 24, 1, 1.32f / 16, .14f / 16, .96f / 16, .14f / 16);
    });

    private static Metal metal(String name, int tint) {
        return new Metal(ArcanesOublies.id("textures/entity/eclipse/" + name + ".png"), tint);
    }

    private static float[] round(int n) {
        float[] out = new float[2 * n];
        for (int i = 0; i < n; i++) {
            out[2 * i] = Mth.cos(i * Mth.TWO_PI / n);
            out[2 * i + 1] = Mth.sin(i * Mth.TWO_PI / n);
        }
        return out;
    }

    /** {@code pts} (x, y, z, ...) on the side {@code s}. */
    private static float[] on(float s, float... pts) {
        float[] out = pts.clone();
        for (int i = 0; i < out.length; i += 3) {
            out[i] *= s;
        }
        return out;
    }

    /** A section on the side {@code s}. */
    private static float[] side(float s, float[] sec) {
        float[] out = sec.clone();
        for (int i = 0; i < out.length; i += 2) {
            out[i] *= s;
        }
        return out;
    }

    static {
        for (int i = 0; i < Part.values().length; i++) {
            PLATES.add(new ArrayList<>());
        }
        under(Part.HEAD, -8.5f, 1.2f, 1.9f, .5f, -7.3f, 2.7f, 3.4f, .3f, -5, 3.0f, 3.6f, .1f, -2.6f, 2.6f, 3.0f, 0, -.8f, 1.8f, 1.9f, .1f, .4f, 1.7f, 1.7f, .2f);
        under(Part.BODY, -.7f, 1.6f, 1.5f, .2f, .1f, 2.9f, 1.8f, .1f, 1.4f, 3.9f, 2.2f, 0, 4, 3.7f, 2.15f, 0, 6.6f, 2.9f, 1.75f, 0, 8.4f, 2.7f, 1.65f, 0, 10.4f, 3.2f, 1.9f, 0, 12.3f, 3.0f, 1.8f, 0);
        for (int s = -1; s <= 1; s += 2) {
            int l = s < 0 ? 0 : 1;
            under(Part.values()[2 + l], -2.2f, .5f, .5f, 0, -1.7f, 1.3f, 1.35f, 0, -.4f, 1.7f, 1.7f, 0, 1.8f, 1.5f, 1.55f, 0, 4.2f, 1.2f, 1.25f, 0);
            under(Part.values()[4 + l], -.3f, 1.15f, 1.2f, 0, 1.4f, 1.4f, 1.45f, 0, 5.0f, .95f, 1.05f, 0);
            under(Part.values()[6 + l], -.4f, 1.85f, 1.9f, 0, 2.4f, 1.75f, 1.85f, 0, 6.2f, 1.25f, 1.35f, 0);
            under(Part.values()[8 + l], -.3f, 1.25f, 1.35f, 0, 1.8f, 1.35f, 1.5f, .1f, 5.0f, .9f, 1.0f, .1f);
            thigh(PLATES.get(6 + l), s);
            shin(PLATES.get(8 + l), s);
            arm(PLATES.get(2 + l), s);
            forearm(PLATES.get(4 + l), s);
        }
        body(PLATES.get(Part.BODY.ordinal()));
        head(PLATES.get(Part.HEAD.ordinal()));
    }

    private EclipseSuit() {}

    private static void under(Part part, float... rows) {
        UNDER[part.ordinal()] = Piece.of(p -> p.sleeve(WEAVE, ROUND, rows));
    }

    private static void add(List<Plate> to, float time, float mx, float my, float mz, float ox, float oy, float oz, Consumer<Piece> metal, Consumer<Piece> light) {
        to.add(new Plate(Piece.of(metal), light == null ? null : Piece.of(light), new Vector3f(mx, my, mz).div(16), new Vector3f(ox, oy, oz).normalize(), time, false));
    }

    /** A line of light, a hair thick. */
    private static void line(Piece p, float r, float... pts) {
        Vector3f[] at = new Vector3f[pts.length / 3];
        float[] w = new float[at.length];
        for (int i = 0; i < at.length; i++) {
            at[i] = new Vector3f(pts[3 * i], pts[3 * i + 1], pts[3 * i + 2]).div(16);
            w[i] = (i == 0 || i == at.length - 1 ? .35f : 1) * r / 16;
        }
        p.wire(LIGHT, 6, 1, new Vector3f(0, 1, .01f).normalize(), w, at);
    }

    /** A hinge on the side of a joint, its pin across it. */
    private static void hinge(Piece p, float x, float y, float z, float r) {
        p.ps.pushPose();
        p.ps.translate(x / 16, y / 16, z / 16);
        p.ps.mulPose(new Quaternionf().rotationZ(x > 0 ? -Mth.HALF_PI : Mth.HALF_PI));
        p.turned(DEEP, 18, 2, r / 16, -.35f / 16, r / 16, .10f / 16, r * .82f / 16, .24f / 16, r * .55f / 16, .24f / 16);
        p.turned(SILVER, 6, 1, r * .5f / 16, .10f / 16, r * .5f / 16, .36f / 16, .01f / 16, .36f / 16);
        p.ps.popPose();
    }

    /** A piston: a dark sleeve, a bright rod out of it, a joint at each end. */
    private static void piston(Piece p, float ax, float ay, float az, float bx, float by, float bz, float r) {
        float mx = Mth.lerp(.55f, ax, bx) / 16, my = Mth.lerp(.55f, ay, by) / 16, mz = Mth.lerp(.55f, az, bz) / 16;
        p.rod(DEEP, ax / 16, ay / 16, az / 16, mx, my, mz, r / 16, r / 16);
        p.rod(SILVER, mx, my, mz, bx / 16, by / 16, bz / 16, r * .55f / 16, r * .55f / 16);
        p.ball(SILVER, ax / 16, ay / 16, az / 16, r * 1.25f / 16);
        p.ball(SILVER, bx / 16, by / 16, bz / 16, r * 1.1f / 16);
    }

    /** A seam between two sheets of a plate, and the heads of the bolts at its ends. */
    private static void seam(Piece p, float... pts) {
        Vector3f[] at = new Vector3f[pts.length / 3];
        float[] w = new float[at.length];
        for (int i = 0; i < at.length; i++) {
            at[i] = px(pts[3 * i], pts[3 * i + 1], pts[3 * i + 2]);
            w[i] = .055f / 16;
        }
        p.wire(GLASS, 5, 1, new Vector3f(0, 1, .01f).normalize(), w, at);
        p.ball(SILVER, at[0].x, at[0].y, at[0].z, .13f / 16);
        p.ball(SILVER, at[at.length - 1].x, at[at.length - 1].y, at[at.length - 1].z, .13f / 16);
    }

    // ---------------------------------------------------------------- the pieces ({@code s}: -1 on the right side of the body, 1 on its left)

    private static void shin(List<Plate> to, float s) {
        float late = s > 0 ? 1.5f : 0;
        // The boot: a heel, a long toe, a sole of light
        add(to, 14 + late, 0, 5, -.5f, s, .8f, -.4f, p -> p
                .sleeve(DEEP, CUT, 3.9f, 1.15f, 1.25f, .1f, 4.7f, 1.35f, 1.7f, -.1f, 5.4f, 1.55f, 2.4f, -.5f, 6.05f, 1.65f, 2.65f, -.65f)
                .shard(SILVER, .3f, .25f, .15f, 0, -.7f, -1, 0, 3.8f, -1.6f, 1.1f, 4.5f, -1.8f, 1.35f, 5.9f, -2.6f, .8f, 6.0f, -3.5f, -.8f, 6.0f, -3.5f, -1.35f, 5.9f, -2.6f, -1.1f, 4.5f, -1.8f)
                .shard(CRIMSON, .3f, .2f, .1f, 0, 0, 1, 0, 3.6f, 1.5f, .9f, 4.2f, 1.6f, .7f, 5.9f, 1.9f, -.7f, 5.9f, 1.9f, -.9f, 4.2f, 1.6f), p -> p
                .box(LIGHT, 0, 6.24f / 16, -.6f / 16, .55f / 16, .06f / 16, 1.7f / 16));
        // The greave, keeled; the calf behind it; a line of light where they meet
        add(to, 18 + late, 0, 2.6f, -1.5f, 0, .1f, -1, p -> p
                .lame(CRIMSON, KEEL, .35f, .7f, 1.5f, 1.75f, 0, 1.9f, 1.72f, 2.05f, 0, 4.4f, 1.1f, 1.4f, 0)
                .shard(SILVER, .22f, .16f, .05f, 0, 0, -1, 0, 1.3f, -2.2f, .42f, 2.0f, -2.1f, 0, 4.5f, -1.6f, -.42f, 2.0f, -2.1f), null);
        add(to, 20 + late, 0, 2.4f, 1.5f, s * .3f, .1f, 1, p -> p
                .lame(DEEP, BACK, .35f, .5f, 1.45f, 1.5f, .1f, 1.8f, 1.72f, 2.1f, .1f, 4.1f, 1.1f, 1.3f, .1f), p -> {
            line(p, .13f, s * 1.62f, .9f, .15f, s * 1.88f, 1.9f, .15f, s * 1.35f, 3.9f, .15f);
            line(p, .10f, 0, 1.0f, 1.95f, 0, 2.0f, 2.3f, 0, 3.2f, 1.95f);
        });
        add(to, 21 + late, 0, 1, 1, s, 0, .4f, p -> {
            hinge(p, 1.45f, 0, 0, .95f);
            hinge(p, -1.45f, 0, 0, .95f);
            for (int k = -1; k <= 1; k += 2) {
                piston(p, k * .75f, 3.1f, 1.45f, k * .85f, 5.1f, 1.55f, .22f);
                seam(p, k * 1.28f, 1.2f, -1.38f, k * 1.45f, 2.1f, -1.35f, k * .95f, 4.0f, -1.15f);
            }
        }, null);
        // The knee, like an arrowhead
        add(to, 23 + late, 0, 0, -1.6f, 0, -.2f, -1, p -> p
                .shard(SILVER, .35f, .25f, .45f, 0, 0, -1, 0, -1.7f, -1.45f, 1.0f, -.9f, -1.3f, 1.15f, .1f, -1.35f, 0, 1.3f, -1.75f, -1.15f, .1f, -1.35f, -1.0f, -.9f, -1.3f), null);
    }

    private static void thigh(List<Plate> to, float s) {
        float late = s > 0 ? 1.5f : 0;
        add(to, 26 + late, 0, 2.6f, 0, s * .3f, -.1f, -1, p -> p
                .lame(CRIMSON, KEEL, .4f, .7f, 1.95f, 1.95f, 0, 2.4f, 2.0f, 2.15f, 0, 4.9f, 1.5f, 1.65f, 0)
                .shard(SILVER, .25f, .2f, .1f, 0, 0, -1, 0, 2.6f, -2.35f, .75f, 3.4f, -2.0f, .5f, 4.6f, -1.75f, 0, 5.0f, -1.8f, -.5f, 4.6f, -1.75f, -.75f, 3.4f, -2.0f), null);
        add(to, 27 + late, 0, 2.6f, 1.8f, s * .3f, 0, 1, p -> p
                .lame(DEEP, BACK, .35f, 1.0f, 1.9f, 1.9f, 0, 2.6f, 1.85f, 1.95f, 0, 4.8f, 1.4f, 1.5f, 0), null);
        add(to, 29 + late, 0, 3.4f, 1, s, 0, .5f, p -> {
            for (int k = -1; k <= 1; k += 2) {
                piston(p, k * .8f, 3.0f, 1.95f, k * .8f, 6.2f, 1.55f, .26f);
                seam(p, k * 1.55f, 1.2f, -1.55f, k * 1.75f, 2.4f, -1.62f, k * 1.35f, 4.4f, -1.35f);
            }
        }, null);
        // The plate hung at the hip
        add(to, 31 + late, s * 2.2f, .7f, 0, s, -.2f, 0, p -> p
                .shard(CRIMSON, .4f, .3f, .3f, s, 0, 0, on(s, 1.95f, -1.1f, -1.5f, 2.15f, -1.2f, .2f, 1.95f, -.9f, 1.5f, 2.2f, 1.4f, 1.3f, 2.1f, 3.2f, .1f, 2.2f, 2.0f, -1.2f))
                .shard(SILVER, .2f, .15f, .05f, s, 0, 0, on(s, 2.75f, -.7f, -.3f, 2.75f, -.7f, .3f, 2.55f, 2.4f, .1f)), null);
    }

    private static void arm(List<Plate> to, float s) {
        float late = s > 0 ? 1.5f : 0;
        float[] out = side(s, OUT);
        // The shoulder: three lames, one from under the other, the last with a swept edge
        add(to, 50 + late, s * 1.5f, 1.4f, 0, s, .2f, 0, p -> p.lame(DEEP, out, .35f, .4f, 1.85f, 1.9f, 0, 1.6f, 2.0f, 2.0f, 0, 2.5f, 1.8f, 1.85f, 0), null);
        add(to, 48 + late, s * 1.8f, .2f, 0, s, -.2f, 0, p -> p.lame(SILVER, out, .35f, -.9f, 2.1f, 2.15f, 0, .3f, 2.35f, 2.3f, 0, 1.05f, 2.25f, 2.2f, 0), null);
        add(to, 46 + late, s * 1.5f, -1.5f, 0, s, -.8f, 0, p -> p
                .sleeve(CRIMSON, CUT, -2.8f, .9f, 1.0f, 0, -2.45f, 1.75f, 1.8f, 0, -1.4f, 2.3f, 2.35f, 0, -.35f, 2.45f, 2.45f, 0)
                .shard(SILVER, .28f, .2f, .15f, s * .6f, -1, 0, on(s, .3f, -2.75f, -1.7f, 1.6f, -2.35f, -1.6f, 2.6f, -1.7f, -.3f, 3.3f, -2.5f, 2.0f, 1.9f, -2.5f, 1.1f, .3f, -2.9f, .9f)), p ->
                line(p, .10f, s * 1.95f, -.75f, -2.0f, s * 2.5f, -.75f, 0, s * 1.95f, -.75f, 2.0f));
        // The outside of the arm
        add(to, 51 + late, s * 1.5f, 3, 0, s, .2f, .4f, p -> p.lame(CRIMSON, out, .3f, 2.3f, 1.6f, 1.65f, 0, 3.1f, 1.65f, 1.7f, 0, 3.8f, 1.4f, 1.45f, 0), null);
    }

    private static void forearm(List<Plate> to, float s) {
        float late = s > 0 ? 1.5f : 0;
        add(to, 53 + late, 0, 2, 0, s, .1f, -.3f, p -> p
                .sleeve(CRIMSON, CUT, .3f, 1.35f, 1.45f, 0, 1.2f, 1.75f, 1.85f, 0, 3.0f, 1.6f, 1.7f, 0, 4.7f, 1.15f, 1.25f, 0), null);
        add(to, 54 + late, 0, 1, 1, s, 0, .5f, p -> {
            hinge(p, 1.3f, 0, 0, .85f);
            hinge(p, -1.3f, 0, 0, .85f);
            piston(p, -s * .7f, -1.3f, 1.35f, -s * .8f, 1.5f, 1.75f, .20f);
            piston(p, s * .1f, -1.3f, 1.45f, s * .1f, 1.5f, 1.85f, .20f);
            seam(p, -s * 1.55f, .9f, -1.05f, -s * 1.72f, 2.0f, -1.0f, -s * 1.3f, 4.2f, -.8f);
        }, null);
        // A blade along it, past the elbow
        add(to, 55 + late, s * 1.8f, 2, 0, s, -.2f, 0, p -> p
                .shard(SILVER, .3f, .25f, .3f, s, 0, 0, on(s, 1.45f, -1.7f, 1.3f, 1.75f, .6f, -.7f, 1.7f, 2.6f, -.75f, 1.25f, 4.8f, -.2f, 1.3f, 4.6f, .45f, 1.75f, 1.7f, 1.0f))
                .shard(DEEP, .25f, .2f, .1f, 0, 0, -1, 0, .8f, -1.8f, .7f, 1.4f, -1.85f, .5f, 4.0f, -1.45f, -.5f, 4.0f, -1.45f, -.7f, 1.4f, -1.85f), p ->
                line(p, .11f, s * 2.12f, .6f, .1f, s * 2.12f, 2.4f, 0, s * 1.6f, 4.3f, .1f));
        // The hand: a cuff, a back of plates, four fingers and a thumb half closed, a light in the palm
        add(to, 58 + late, 0, 5, 0, 0, 1, -.2f, p -> {
            p.sleeve(SILVER, CUT, 4.5f, 1.25f, 1.35f, 0, 4.9f, 1.35f, 1.45f, 0, 5.2f, 1.15f, 1.25f, 0);
            p.sleeve(DEEP, CUT, 5.1f, .75f, 1.15f, 0, 5.7f, .85f, 1.35f, 0, 6.5f, .8f, 1.35f, 0);
            p.shard(CRIMSON, .2f, .15f, .15f, s, 0, 0, on(s, .75f, 5.2f, -1.0f, .75f, 5.2f, 1.0f, .8f, 6.5f, 1.2f, .8f, 6.5f, -1.2f));
        }, null);
        add(to, 60 + late, 0, 6.6f, 0, s * .5f, 1, 0, p -> {
            for (int f = 0; f < 4; f++) {
                float z = -1.02f + .68f * f, len = f == 0 || f == 3 ? .9f : 1;
                p.shard(CRIMSON, .18f, .10f, .05f, s, .2f, 0, on(s, .62f, 6.45f, z - .28f, .62f, 6.45f, z + .28f, .42f, 6.45f + 1.0f * len, z + .26f, .42f, 6.45f + 1.0f * len, z - .26f));
                p.box(DEEP, s * .38f / 16, (6.45f + .5f * len) / 16, z / 16, .26f / 16, .52f * len / 16, .24f / 16);
                p.box(DEEP, -s * .12f / 16, (6.45f + 1.05f * len) / 16, z / 16, .55f / 16, .20f / 16, .23f / 16);
            }
            p.box(DEEP, -s * .55f / 16, 6.2f / 16, -1.35f / 16, .28f / 16, .62f / 16, .27f / 16);
            p.ps.translate(-s * .82f / 16, 6.0f / 16, .1f / 16);
            p.ps.mulPose(new Quaternionf().rotationZ(s * Mth.HALF_PI));
            p.turned(SILVER, 16, 2, .72f / 16, -.05f / 16, .72f / 16, .12f / 16, .5f / 16, .12f / 16);
        }, p -> {
            p.ps.translate(-s * .82f / 16, 6.0f / 16, .1f / 16);
            p.ps.mulPose(new Quaternionf().rotationZ(s * Mth.HALF_PI));
            p.turned(LIGHT, 16, 1, .52f / 16, .10f / 16, .02f / 16, .14f / 16);
        });
    }

    private static void body(List<Plate> to) {
        add(to, 33, 0, 11, 0, 0, .6f, -1, p -> p
                .sleeve(DEEP, CUT, 10.1f, 3.15f, 1.95f, 0, 10.7f, 3.4f, 2.15f, 0, 11.6f, 3.3f, 2.1f, 0, 12.1f, 3.0f, 1.9f, 0)
                .shard(SILVER, .35f, .25f, .25f, 0, 0, -1, 0, 9.9f, -2.1f, 1.2f, 10.6f, -2.1f, .8f, 11.7f, -2.0f, 0, 12.9f, -1.9f, -.8f, 11.7f, -2.0f, -1.2f, 10.6f, -2.1f), null);
        // The belly: a column of arrowheads, plates that overlap on either side of it
        for (int i = 0; i < 3; i++) {
            float y = 5.6f + 1.5f * i, w = 1.15f - .12f * i, z = -2.35f + .22f * i;
            add(to, 39 - 2 * i, 0, y + 1, -2, 0, 0, -1, p -> p
                    .shard(SILVER, .25f, .2f, .15f, 0, 0, -1, -w, y, z, 0, y + .45f, z - .12f, w, y, z, w * .8f, y + 1.15f, z + .1f, 0, y + 1.7f, z, -w * .8f, y + 1.15f, z + .1f), null);
        }
        for (int k = -1; k <= 1; k += 2) {
            float s = k, late = k > 0 ? 1.5f : 0;
            for (int i = 0; i < 3; i++) {
                float y = 5.5f + 1.45f * i, w = 3.35f - .28f * i + (i == 2 ? .25f : 0);
                add(to, 38 - 2 * i + late, s * 2, y + 1, -1.5f, s, 0, -1, p -> p
                        .shard(CRIMSON, .28f, .22f, .12f, s * .5f, 0, -1, on(s, 1.3f, y + .1f, -2.15f, w, y + .5f, -.9f, w - .15f, y + 1.5f, -.8f, 1.1f, y + 1.55f, -1.95f)), null);
            }
            // The breast: a wing of facets on either side of the sun
            add(to, 41 + late, s * 2.7f, 3, -2.5f, s, 0, -1, p -> p
                    .shard(CRIMSON, .5f, .3f, .55f, s * .35f, 0, -1, on(s, .55f, .75f, -2.15f, 2.9f, .25f, -1.75f, 4.25f, 1.3f, -1.0f, 4.35f, 3.4f, -1.15f, 3.1f, 5.3f, -1.95f, 1.35f, 5.35f, -2.35f, 1.6f, 3.9f, -2.6f, 1.5f, 2.3f, -2.6f))
                    .shard(SILVER, .22f, .16f, .08f, s * .3f, -.5f, -1, on(s, 1.0f, .9f, -2.6f, 3.0f, .55f, -2.2f, 4.3f, 1.55f, -1.5f, 3.1f, 1.15f, -2.45f)), p ->
                    line(p, .10f, s * 1.5f, 5.15f, -2.8f, s * 3.05f, 5.05f, -2.4f, s * 4.2f, 3.5f, -1.6f));
            // From the neck to the shoulder
            add(to, 45 + late, s * 2.5f, 0, .3f, s * .3f, -1, 0, p -> p
                    .shard(DEEP, .35f, .25f, .2f, s * .3f, -1, 0, on(s, 1.3f, -.9f, -1.0f, 3.4f, -.1f, -1.7f, 4.6f, .3f, 0, 3.6f, 0, 1.8f, 1.4f, -1.0f, 1.6f)), null);
            // The flank
            add(to, 36 + late, s * 3.6f, 5, 0, s, 0, 0, p -> p
                    .shard(DEEP, .35f, .25f, .2f, s, 0, 0, on(s, 3.95f, 2.6f, -1.0f, 3.95f, 2.4f, 1.2f, 3.2f, 6.3f, 1.2f, 2.95f, 7.4f, .2f, 3.2f, 6.2f, -1.0f)), null);
            // The back: a blade over the shoulder blade, a vent of light under it
            add(to, 40 + late, s * 2.2f, 3.5f, 2.4f, s * .5f, 0, 1, p -> p
                    .shard(CRIMSON, .45f, .3f, .5f, s * .25f, 0, 1, on(s, .6f, .4f, 1.9f, 3.0f, .2f, 1.6f, 4.1f, 1.6f, 1.2f, 3.9f, 4.2f, 1.4f, 2.4f, 6.4f, 1.8f, .6f, 6.0f, 2.05f))
                    .shard(SILVER, .3f, .2f, .3f, s * .5f, -.2f, 1, on(s, 1.2f, 1.3f, 2.5f, 2.7f, .9f, 2.4f, 3.6f, 3.0f, 2.1f, 2.0f, 5.4f, 2.45f, 1.5f, 3.4f, 2.8f))
                    .shard(DEEP, .3f, .2f, .1f, s * .3f, 0, 1, on(s, .55f, 6.3f, 1.9f, 2.5f, 6.8f, 1.55f, 2.4f, 9.4f, 1.5f, .55f, 9.7f, 1.8f)), p ->
                    line(p, .17f, s * 1.35f, 3.7f, 3.0f, s * 1.95f, 5.0f, 2.95f, s * 2.6f, 4.9f, 2.55f));
        }
        add(to, 42, 0, 5, 2.3f, 0, 0, 1, p -> {
            for (int i = 0; i < 7; i++) {
                float y = .6f + 1.35f * i, w = .5f - .03f * i;
                p.shard(SILVER, .3f, .15f, .15f, 0, 0, 1, -w, y, 2.0f, 0, y - .3f, 2.1f, w, y, 2.0f, w * .7f, y + .95f, 1.95f, 0, y + 1.2f, 2.0f, -w * .7f, y + .95f, 1.95f);
            }
        }, null);
        add(to, 37, 0, 8, 0, 0, .3f, 1, p -> {
            for (int k = -1; k <= 1; k += 2) {
                piston(p, k * 3.15f, 6.4f, .9f, k * 2.95f, 10.2f, 1.0f, .30f);
                piston(p, k * 3.05f, 6.9f, -.4f, k * 3.0f, 10.1f, -.5f, .22f);
                piston(p, k * 1.05f, -1.2f, 1.75f, k * 1.7f, .7f, 2.05f, .22f);
            }
        }, null);
        add(to, 44, 0, 3, -2.6f, 0, 0, -1, p -> {
            for (int k = -1; k <= 1; k += 2) {
                seam(p, k * 2.35f, 1.35f, -3.0f, k * 2.75f, 2.8f, -3.15f, k * 2.55f, 4.7f, -2.95f);
                seam(p, k * 2.75f, 2.8f, -3.15f, k * 4.2f, 2.7f, -1.95f);
            }
        }, null);
        // The collar, open before
        add(to, 47, 0, -.6f, 0, 0, -1, .3f, p -> p
                .lame(CRIMSON, new float[]{.55f, -1, .95f, -.45f, 1, .4f, .5f, 1, -.5f, 1, -1, .4f, -.95f, -.45f, -.55f, -1}, .3f, -1.5f, 2.35f, 2.35f, .3f, -.2f, 2.15f, 2.1f, .2f, .6f, 2.7f, 2.2f, .1f), null);
    }

    private static void head(List<Plate> to) {
        // The skull, narrow, drawn back
        add(to, 63, 0, -5, 1.5f, 0, -.3f, 1, p -> p
                .lame(CRIMSON, new float[]{.62f, -.72f, .95f, -.25f, 1, .3f, .72f, .8f, .25f, 1, -.25f, 1, -.72f, .8f, -1, .3f, -.95f, -.25f, -.62f, -.72f}, .3f, -9.0f, .6f, 1.0f, .9f, -8.75f, 1.6f, 2.4f, .7f, -7.7f, 2.75f, 3.6f, .4f,
                        -5.6f, 3.15f, 3.9f, .2f, -3.6f, 2.95f, 3.3f, .1f, -2.0f, 2.35f, 2.3f, .1f)
                .shard(DEEP, .35f, .25f, .3f, 0, -.1f, 1, 0, -7.9f, 3.6f, 1.5f, -6.6f, 3.7f, 1.8f, -4.4f, 3.4f, 1.0f, -2.2f, 2.3f, 0, -1.7f, 2.2f, -1.0f, -2.2f, 2.3f, -1.8f, -4.4f, 3.4f, -1.5f, -6.6f, 3.7f), p -> {
            line(p, .10f, 1.75f, -6.4f, 3.95f, 2.0f, -4.4f, 3.6f, 1.2f, -2.4f, 2.65f);
            line(p, .10f, -1.75f, -6.4f, 3.95f, -2.0f, -4.4f, 3.6f, -1.2f, -2.4f, 2.65f);
        });
        // From the brow over the crown
        add(to, 66, 0, -8, -1, 0, -1, -.4f, p -> p
                .shard(SILVER, .3f, .2f, .2f, 0, -1, -.5f, 0, -6.5f, -4.15f, .75f, -7.5f, -3.35f, .85f, -8.75f, -1.2f, .5f, -9.2f, 1.6f, 0, -8.9f, 3.4f, -.5f, -9.2f, 1.6f, -.85f, -8.75f, -1.2f, -.75f, -7.5f, -3.35f), null);
        for (int k = -1; k <= 1; k += 2) {
            float s = k, late = k > 0 ? 1 : 0;
            // The brow, that runs back over the temple
            add(to, 67 + late, s * 2.5f, -7, -2.5f, s, -.6f, -.6f, p -> p
                    .shard(DEEP, .3f, .2f, .15f, s * .5f, -.8f, -.7f, on(s, .7f, -6.9f, -3.75f, 2.3f, -6.4f, -3.0f, 3.15f, -5.9f, -1.2f, 2.9f, -7.4f, -.6f, 1.6f, -8.5f, -1.4f, .85f, -7.9f, -2.9f)), null);
            // The horn: a blade swept back
            add(to, 69 + late, s * 3.4f, -7.5f, 1, s, -.4f, .6f, p -> p
                    .shard(SILVER, .32f, .22f, .1f, s, -.1f, 0, on(s, 2.95f, -5.7f, -2.3f, 3.15f, -6.9f, -1.0f, 3.4f, -8.3f, 2.0f, 3.7f, -10.0f, 5.2f, 3.45f, -7.0f, 2.8f, 3.2f, -5.2f, .6f)), null);
            // The cheek, down to the chin
            add(to, 70 + late, s * 2.4f, -2, -2, s, .4f, -.8f, p -> p
                    .shard(SILVER, .3f, .22f, .2f, s, 0, -.5f, on(s, 3.05f, -4.9f, -1.7f, 3.05f, -3.0f, -.6f, 2.2f, -1.1f, -1.2f, .75f, -.05f, -2.9f, .85f, -.75f, -3.25f, 2.2f, -2.5f, -2.75f)), null);
        }
        add(to, 72, 0, -.6f, -3, 0, 1, -.6f, p -> p
                .shard(DEEP, .3f, .2f, .25f, 0, .3f, -1, 0, -1.7f, -3.55f, .8f, -1.0f, -3.05f, .6f, .15f, -2.75f, 0, .3f, -2.85f, -.6f, .15f, -2.75f, -.8f, -1.0f, -3.05f), null);
        // The mask: black glass cut to a ridge, one line of light from temple to temple
        Piece mask = Piece.of(p -> {
            for (int k = -1; k <= 1; k += 2) {
                float s = k;
                p.shard(GLASS, .25f, .15f, .1f, s * .6f, 0, -1, on(s, 0, -6.8f, -3.75f, 1.7f, -6.7f, -3.1f, 2.95f, -5.7f, -1.9f, 2.55f, -4.3f, -2.45f, 0, -3.9f, -4.35f));
                p.shard(GLASS, .25f, .15f, .1f, s * .6f, .2f, -1, on(s, 0, -3.95f, -4.35f, 2.6f, -4.35f, -2.45f, 2.05f, -2.4f, -2.65f, .8f, -.95f, -3.2f, 0, -1.4f, -3.6f));
            }
        });
        Piece slit = Piece.of(p -> {
            p.wire(LIGHT, 8, 1, new Vector3f(0, 1, 0), new float[]{.02f / 16, .22f / 16, .30f / 16, .16f / 16, .30f / 16, .22f / 16, .02f / 16}, px(-2.95f, -5.35f, -2.2f), px(-2.2f, -4.85f, -3.0f), px(-1.2f, -4.45f, -3.85f), px(0, -4.0f, -4.72f),
                    px(1.2f, -4.45f, -3.85f), px(2.2f, -4.85f, -3.0f), px(2.95f, -5.35f, -2.2f));
        });
        to.add(new Plate(mask, slit, px(0, -4, -3.5f), new Vector3f(0, -.7f, -1).normalize(), SHUT - FLY, true));
    }

    private static Vector3f px(float x, float y, float z) {
        return new Vector3f(x, y, z).div(16);
    }

    // ---------------------------------------------------------------- drawing

    /** How far on a piece is (0: not yet come, 1: locked). */
    private static float on(Plate p, State st) {
        float k = Mth.clamp((st.age - p.time) / FLY, 0, 1);
        if (st.ending >= 0) {
            k = Math.min(k, 1 - Mth.clamp((st.ending - (WHOLE - p.time) / WHOLE * 14) / 8, 0, 1));
        }
        return k;
    }

    /** The light of it all, from its first glimmer to the blow of its waking, then steady. */
    private static float power(State st) {
        float wake = .25f + .6f * Mth.clamp((st.age - SUN) / (WHOLE - SUN), 0, 1), blow = st.age > WHOLE ? 1.6f * Math.max(0, 1 - (st.age - WHOLE) / 14) : 0;
        float gone = st.ending < 0 ? 1 : 1 - Mth.clamp((st.ending - 12) / 10, 0, 1);
        return (wake + blow + (st.age > WHOLE ? .1f * Mth.sin(st.age * .09f) : 0)) * st.power * gone;
    }

    /** What of it lies on {@code part}, in that part's own frame. */
    public static void draw(PoseStack ps, MultiBufferSource b, Part part, State st, int light) {
        ps.pushPose();
        if (part == Part.HEAD) {
            // A man's head, not a block's
            ps.scale(.88f, .88f, .88f);
        }
        pieces(ps, b, part, st, light);
        ps.popPose();
    }

    /** The hand bent back at the wrist, its palm to the foe, fingers up. */
    private static void wrist(PoseStack ps, float s, float k) {
        Quaternionf back = new Quaternionf().setFromNormalized(new Matrix3f(new Vector3f(0, -s, 0), new Vector3f(0, 0, -1), new Vector3f(s, 0, 0)));
        ps.translate(0, 5.0f / 16, 0);
        ps.mulPose(new Quaternionf().slerp(back, k));
        ps.translate(0, -5.0f / 16, 0);
    }

    private static void pieces(PoseStack ps, MultiBufferSource b, Part part, State st, int light) {
        under(ps, b, part, st, light);
        float power = power(st), bent = part == Part.RIGHT_FOREARM ? st.right : part == Part.LEFT_FOREARM ? st.left : 0, hand = part == Part.RIGHT_FOREARM ? -1 : 1;
        if (bent > .01f) {
            // What gathers in the palm, and what is left of its shot
            ps.pushPose();
            wrist(ps, hand, bent);
            float glow = bent * (.45f + 1.4f * st.charge) * (1 + .15f * Mth.sin(st.age * 3.1f));
            Vector3f palm = px(-hand * 1.0f, 6.0f, .1f);
            for (int i = 0; i < 2; i++) {
                float size = (i == 0 ? 6 + 9 * st.charge : 2.6f + 4 * st.charge) / 16 * bent;
                BossMesh.plate(BossMesh.light(b, BossMesh.GLOW), ps.last(), palm, new Vector3f(0, 1, 0), new Vector3f(0, 0, 1), size, BossMesh.glow(i == 0 ? COLD : WHITE, Math.min(1, glow)), FULL);
            }
            ps.popPose();
        }
        for (Plate p : PLATES.get(part.ordinal())) {
            float k = on(p, st);
            if (part == Part.HEAD && st.open > 0) {
                // The helmet folds away, the mask first, the skull last
                k = Math.min(k, 1 - Mth.clamp(st.open * 1.8f - (SHUT - p.time) * .035f, 0, 1));
            }
            if (k <= 0) {
                continue;
            }
            float t = st.age - p.time - FLY, fly = Math.max(0, 1 - k / .62f), wait = 1 - Mth.clamp((k - .62f) / .38f, 0, 1), far = fly * fly * .88f + .12f * wait * wait * wait, turn = fly * fly, knock = t > 0 && t < 6 ? .5f / 16 * (1 - t / 6) * Mth.sin(t * 2.2f) : 0;
            ps.pushPose();
            if (bent > .01f && p.time >= 58) {
                wrist(ps, hand, bent);
            }
            if (p.mask) {
                // It hangs from the brow, and comes down over the face
                float up = 1 - k * k * (3 - 2 * k);
                ps.translate(0, -6.9f / 16, -2.2f / 16);
                ps.mulPose(new Quaternionf().rotationX(-1.75f * up));
                ps.translate(0, 6.9f / 16, (2.2f - 1.1f * Mth.sin(up * Mth.PI)) / 16);
                far = 0;
                turn = 0;
            }
            ps.translate(p.mid.x + p.out.x * (far * 1.9f + knock) + p.out.z * Mth.sin(far * 3) * .5f, p.mid.y + p.out.y * (far * 1.9f + knock) + far * .25f,
                    p.mid.z + p.out.z * (far * 1.9f + knock) - p.out.x * Mth.sin(far * 3) * .5f);
            if (turn > 0) {
                ps.mulPose(new Quaternionf().rotateY(turn * 3.4f).rotateX(turn * 2.1f));
                float size = 1 - .7f * turn;
                ps.scale(size, size, size);
            }
            ps.translate(-p.mid.x, -p.mid.y, -p.mid.z);
            p.metal.draw(ps, b, light);
            if (st.worn > .45f && p.light != null && BossMesh.hash((int) (p.time * 31) + part.ordinal() * 7) < (st.worn - .45f) * 1.6f && Mth.sin(st.age * 1.7f + p.time) < .55f) {
                // Worn through: some of its lights are out, and stutter
                ps.popPose();
                continue;
            }
            if (p.light != null) {
                float lit = !p.mask ? power : st.age < EYES ? 0 : st.age < EYES + 4 && ((int) st.age & 1) == 0 ? .2f : power;
                p.light.draw(ps, b, Metal.lit(Mth.clamp(lit, 0, 1)), FULL);
            }
            // White-hot for an instant where it has just locked
            if (t > -1 && t < 6) {
                BossMesh.plate(BossMesh.light(b, BossMesh.GLOW), ps.last(), new Vector3f(p.mid).add(new Vector3f(p.out).mul(.03f)), BossMesh.across(p.out), new Vector3f(p.out).cross(BossMesh.across(p.out)).normalize(),
                        .55f, BossMesh.glow(COLD, .55f * (1 - Math.max(0, t) / 6)), FULL);
            }
            ps.popPose();
        }
        if (part == Part.BODY) {
            sun(ps, b, st, power, light);
        }
        if (st.thrust > .01f) {
            float d = st.thrust;
            switch (part) {
                case RIGHT_SHIN, LEFT_SHIN -> jet(ps, b, st, 0, 6.1f, -.4f, 0, 1, .12f, .34f + .52f * d, 1.35f + .45f * d, part.ordinal());
                case RIGHT_FOREARM, LEFT_FOREARM -> jet(ps, b, st, 0, 7.4f, 0, 0, 1, 0, .17f + .24f * d, .60f + .25f * d, part.ordinal());
                case BODY -> {
                    jet(ps, b, st, -1.95f, 5.0f, 2.8f, 0, .78f, .62f, .22f + .40f * d, .85f + .4f * d, 11);
                    jet(ps, b, st, 1.95f, 5.0f, 2.8f, 0, .78f, .62f, .22f + .40f * d, .85f + .4f * d, 12);
                }
                default -> {
                }
            }
        }
    }

    /**
     * What a thruster breathes, from (x, y, z) (pixels) along a way, {@code far} blocks long, {@code wide} pixels at its mouth: four
     * sheets crossed on its axis, on which {@link EclipseJet} burns, and the light of its mouth.
     */
    private static void jet(PoseStack ps, MultiBufferSource b, State st, float x, float y, float z, float dx, float dy, float dz, float far, float wide, int seed) {
        Vector3f way = new Vector3f(dx, dy, dz).normalize(), u = BossMesh.across(way), v = new Vector3f(way).cross(u).normalize(), at = px(x, y, z);
        float k = Mth.clamp(st.thrust, 0, 1), r = wide / 16 * 3.4f, t = st.age;
        int look = EclipseJet.look(k, st.heat, (seed * 37 % 100) / 100f, Math.min(1, st.thrust * 5));
        VertexConsumer c = EclipseJet.of(b);
        // It never goes straight: it sways, more and more the further it is from its mouth, each of them in its own time
        float su = far * (.16f * Mth.sin(t * .37f + seed * 2.1f) + .09f * Mth.sin(t * .91f + seed)), sv = far * (.14f * Mth.cos(t * .31f + seed * 1.7f) + .09f * Mth.sin(t * 1.13f + seed * 3));
        int n = 6;
        for (int i = 0; i < 4; i++) {
            float a = i * Mth.PI / 4 + seed;
            Vector3f side = new Vector3f(u).mul(Mth.cos(a) * r).add(new Vector3f(v).mul(Mth.sin(a) * r)), face = new Vector3f(way).cross(side).normalize();
            for (int q = 0; q < n; q++) {
                float e0 = q / (float) n, e1 = (q + 1) / (float) n;
                Vector3f p0 = along(at, way, u, v, far, su, sv, wide, t, seed, e0), p1 = along(at, way, u, v, far, su, sv, wide, t, seed, e1);
                corner(c, ps.last(), p0, side, -1, e0, look, face);
                corner(c, ps.last(), p1, side, -1, e1, look, face);
                corner(c, ps.last(), p1, side, 1, e1, look, face);
                corner(c, ps.last(), p0, side, 1, e0, look, face);
            }
        }
        float live = 1 + .12f * Mth.sin(st.age * 2.9f + seed) + .08f * Mth.sin(st.age * 5.3f + seed * 2);
        int cold = BossMesh.mix(COLD, 0xFFA64A, st.heat);
        BossMesh.plate(BossMesh.light(b, BossMesh.GLOW), ps.last(), new Vector3f(way).mul(.03f).add(at), u, v, wide / 16 * (4.5f + 3.5f * k) * live, BossMesh.glow(cold, .55f * Math.min(1, st.thrust * 3)), FULL);
        BossMesh.plate(BossMesh.light(b, BossMesh.GLOW), ps.last(), new Vector3f(way).mul(.035f).add(at), u, v, wide / 16 * 2.3f * live, BossMesh.glow(WHITE, .95f * Math.min(1, st.thrust * 4)), FULL);
    }

    private static final Piece SHAFT = Piece.of(p -> {
        p.turned(SILVER, 12, 2, .02f / 16, 2.6f / 16, .32f / 16, 1.7f / 16, .45f / 16, .9f / 16, .45f / 16, .7f / 16);
        p.turned(CRIMSON, 12, 2, .42f / 16, .7f / 16, .42f / 16, -1.4f / 16, .30f / 16, -1.9f / 16, .02f / 16, -1.9f / 16);
        for (int i = 0; i < 4; i++) {
            p.ps.pushPose();
            p.ps.mulPose(new Quaternionf().rotationY(i * Mth.HALF_PI));
            p.shard(SILVER, .10f, .08f, 0, 0, 0, 1, .38f, -.5f, 0, 1.15f, -1.9f, 0, .38f, -1.6f, 0);
            p.ps.popPose();
        }
    });

    /** A missile, its nose along Y, its own small thruster behind it. */
    static void missile(PoseStack ps, MultiBufferSource b, float age, int seed, int light) {
        SHAFT.draw(ps, b, light);
        jet(ps, b, new State(age, -1, 0, 1, .8f, .15f), 0, -1.8f, 0, 0, -1, 0, .62f, .62f, seed & 63);
    }

    private static Vector3f along(Vector3f at, Vector3f way, Vector3f u, Vector3f v, float far, float su, float sv, float wide, float t, int seed, float e) {
        float bend = e * e, ripple = far * .05f * e * Mth.sin(e * 7 - t * 1.6f + seed);
        return new Vector3f(way).mul(far * e - wide / 16 * .3f * (1 - e)).add(new Vector3f(u).mul(su * bend + ripple)).add(new Vector3f(v).mul(sv * bend - ripple)).add(at);
    }

    private static void corner(VertexConsumer c, PoseStack.Pose p, Vector3f at, Vector3f side, float s, float along, int look, Vector3f n) {
        RenderHelper.vertex(c, p, at.x + side.x * s, at.y + side.y * s, at.z + side.z * s, .5f + .5f * s, along, look, FULL, n.x, n.y, n.z);
    }

    /** Whether the body's own part is not to be seen any more: the weave is all over it. */
    public static boolean covers(Part part, State st) {
        float from = part == Part.BODY ? 11 : part == Part.HEAD ? 58 : part.ordinal() < 4 || part.ordinal() > 5 && part.ordinal() < 8 ? 13 : 17;
        return st.age > from && (st.ending < 0 || st.ending < 14) && (part != Part.HEAD || st.open < .45f);
    }

    /** The weave: it runs out from the sun over the body, a line of light at its edge. */
    private static void under(PoseStack ps, MultiBufferSource b, Part part, State st, int light) {
        float from = switch (part) {
            case BODY -> 5;
            case HEAD -> 54;
            case RIGHT_ARM, LEFT_ARM, RIGHT_THIGH, LEFT_THIGH -> 9;
            default -> 13;
        };
        float k = Mth.clamp((st.age - from) / (part == Part.BODY ? 7 : 5), 0, 1);
        if (part == Part.HEAD) {
            k = Math.min(k, 1 - Mth.clamp(st.open * 2 - 1, 0, 1));
        }
        if (st.ending >= 0) {
            k = Math.min(k, 1 - Mth.clamp((st.ending - 15) / 8, 0, 1));
        }
        if (k <= 0) {
            return;
        }
        // It runs out from the sun, down each limb, up over the head
        float at = part == Part.BODY ? SUN_Y : 0;
        ps.pushPose();
        ps.translate(0, at / 16, 0);
        ps.scale(1, Math.max(.01f, k), 1);
        ps.translate(0, -at / 16, 0);
        UNDER[part.ordinal()].draw(ps, b, light);
        ps.popPose();
        // A ring of light goes before it
        if (k < 1 || st.age - from < 9 && st.age > from) {
            float end = switch (part) {
                case HEAD -> -8.6f;
                case BODY -> 12;
                case RIGHT_ARM, LEFT_ARM -> 4;
                default -> 6;
            }, wide = part == Part.HEAD ? 6.6f : part == Part.BODY ? 6 : 3.6f, gone = 1 - Mth.clamp((st.age - from - 5) / 4, 0, 1);
            BossMesh.annulus(BossMesh.light(b, BossMesh.RING), ps.last(), new Vector3f(0, Mth.lerp(k, at, end) / 16, 0), new Vector3f(1, 0, 0), new Vector3f(0, 0, 1), wide * .55f / 16, wide / 16, 20, 1, 0, 0,
                    BossMesh.glow(WHITE, .9f * gone), BossMesh.glow(COLD, 0), FULL, true);
        }
    }

    /** The black sun: its rim, its ring of light, the rays that turn about it. */
    private static void sun(PoseStack ps, MultiBufferSource b, State st, float power, int light) {
        float come = Mth.clamp((st.age - SUN) / 6, 0, 1), left = st.ending < 0 ? 1 : 1 - Mth.clamp((st.ending - 14) / 8, 0, 1), k = come * left;
        if (k <= 0) {
            return;
        }
        Vector3f at = new Vector3f(0, SUN_Y / 16, (SUN_Z - .45f) / 16);
        ps.pushPose();
        ps.translate(at.x, at.y, at.z);
        ps.scale(k, k, k);
        ps.translate(-at.x, -at.y, -at.z);
        SUN_RIM.draw(ps, b, light);
        SUN_LIGHT.draw(ps, b, Metal.lit(Mth.clamp(.45f + power, 0, 1)), FULL);
        // The light it throws about it, from behind its rim: none falls on the sun itself, that stays black
        Vector3f x = new Vector3f(1, 0, 0), y = new Vector3f(0, 1, 0), behind = new Vector3f(0, SUN_Y / 16, (SUN_Z - .16f) / 16);
        BossMesh.plate(BossMesh.light(b, BossMesh.GLOW), ps.last(), behind, x, y, (6.5f + 9 * Math.max(0, power - .85f)) / 16, BossMesh.glow(COLD, .75f * Math.min(1.8f, power)), FULL);
        ps.popPose();
    }
}
