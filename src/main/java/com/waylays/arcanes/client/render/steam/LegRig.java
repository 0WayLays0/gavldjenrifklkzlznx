package com.waylays.arcanes.client.render.steam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The Galvanic Leg: a thigh of black lacquer in chased silver, a knee set with stones, a shin of clear glass round a rod of storm, a foot that stands on its claws.
 * Its parts are made in pixels: Y runs down it, its front is -Z. A thigh hangs from the hip, a shin from the knee, a foot from the ankle.
 */
public final class LegRig {
    /** Where the knee is under the hip, the ankle under the knee (pixels). */
    static final float KNEE = 4.3f, ANKLE = 4.9f;
    static final int STORM = 0x4FE3F2, PALE = 0xDDFDFF;
    private static final int FULL = 0xF000F0;
    /** How much stouter than it is made it is drawn. */
    private static final float WIDE = 1.30f;
    private static final Metal SILVER = own("silver"), LACQUER = own("lacquer"), GLASS = own("glass"), STEEL = Metal.plain(0xFFD3DBE8), DARK = Metal.plain(0xFF4A5060);
    private static final ResourceLocation SHELL = ArcanesOublies.id("textures/entity/leg/shell.png");
    private static final float[] CUT = {.5f, -1, 1, -.45f, 1, .45f, .5f, 1, -.5f, 1, -1, .45f, -1, -.45f, -.5f, -1};
    private static final Piece THIGH = Piece.of(LegRig::thigh), THIGH_GLASS = Piece.of(LegRig::thighGlass), SHIN = Piece.of(LegRig::shin), SHIN_GLASS = Piece.of(LegRig::shinGlass), FOOT = Piece.of(LegRig::foot),
            FOOT_GLASS = Piece.of(LegRig::footGlass);

    private LegRig() {}

    private static Metal own(String name) {
        return new Metal(ArcanesOublies.id("textures/entity/leg/" + name + ".png"), 0xFFFFFFFF);
    }

    // ---------------------------------------------------------------- its parts

    private static Vector3f px(float x, float y, float z) {
        return new Vector3f(x, y, z).div(16);
    }

    private static float[] px(float... all) {
        float[] out = all.clone();
        for (int i = 0; i < out.length; i++) {
            out[i] /= 16;
        }
        return out;
    }

    private static void turned(Piece p, Metal m, int segs, float tiles, float... prof) {
        p.turned(m, segs, tiles, px(prof));
    }

    private static void pipe(Piece p, Metal m, float flat, float[] r, float... pts) {
        Vector3f[] at = new Vector3f[pts.length / 3];
        for (int i = 0; i < at.length; i++) {
            at[i] = px(pts[3 * i], pts[3 * i + 1], pts[3 * i + 2]);
        }
        p.pipe(m, flat, new Vector3f(1, .01f, .02f).normalize(), px(r), at);
    }

    /** A scroll of silver wire: it winds in on itself, lying in the plane X = {@code x}. */
    private static void curl(Piece p, float x, float y, float z, float r, float from, float way, float thick) {
        int n = 13;
        float[] pts = new float[3 * n], w = new float[n];
        for (int i = 0; i < n; i++) {
            float t = (float) i / (n - 1), a = from + way * t * 5.6f, q = r * (1 - .82f * t);
            pts[3 * i] = x;
            pts[3 * i + 1] = y + Mth.sin(a) * q;
            pts[3 * i + 2] = z + Mth.cos(a) * q;
            w[i] = thick * (1 - .45f * t);
        }
        pipe(p, SILVER, 1, w, pts);
        p.ball(SILVER, x / 16, y / 16, z / 16, thick * 1.35f / 16);
    }

    private static void about(Piece p, float turn, Runnable make) {
        p.ps.pushPose();
        p.ps.mulPose(new Quaternionf().rotationY(turn));
        make.run();
        p.ps.popPose();
    }

    /** A drum lying across the leg. */
    private static void across(Piece p, float y, Runnable make) {
        p.ps.pushPose();
        p.ps.translate(0, y / 16, 0);
        p.ps.mulPose(new Quaternionf().rotationZ(Mth.HALF_PI));
        // As round once it is drawn wider
        p.ps.scale(1.22f, 1, 1);
        make.run();
        p.ps.popPose();
    }

    private static void thigh(Piece p) {
        p.ps.pushPose();
        // A little slighter than what it stands in for
        p.ps.scale(.62f, .84f, .62f);
        p.sleeve(LACQUER, CUT, -.2f, 1.85f, 1.85f, 0, .7f, 2.05f, 2.05f, 0, 2.6f, 1.72f, 1.72f, 0, 3.6f, 1.25f, 1.25f, 0);
        turned(p, SILVER, 24, 3, 1.6f, -.55f, 2.10f, -.42f, 2.30f, -.10f, 2.30f, .24f, 2.12f, .50f, 1.95f, .54f);
        turned(p, SILVER, 24, 3, 1.30f, 2.85f, 1.70f, 3.05f, 1.76f, 3.45f, 1.42f, 3.92f, .95f, 4.20f, .5f, 4.40f);
        turned(p, STEEL, 24, 3, 1.72f, 2.72f, 1.84f, 2.82f, 1.84f, 2.98f, 1.72f, 3.08f);
        for (int k = 0; k < 4; k++) {
            // Leaves of silver that climb out of the collar
            about(p, k * Mth.HALF_PI, () -> p.shard(SILVER, .22f, .15f, .26f, 0, 0, -1, 0, .45f, -2.18f, .34f, 1.35f, -2.14f, .92f, 1.80f, -2.04f, .72f, 2.35f, -1.92f, .95f, 2.95f, -1.74f, 0, 3.15f, -1.80f, -.95f, 2.95f, -1.74f, -.72f, 2.35f, -1.92f,
                    -.92f, 1.80f, -2.04f, -.34f, 1.35f, -2.14f));
        }
        p.ps.popPose();
        // The knee: a small drum of silver between two stones, its cap before it
        across(p, KNEE, () -> {
            turned(p, SILVER, 22, 4, .4f, -1.02f, .70f, -1.02f, .84f, -.86f, .85f, -.50f, .68f, -.40f, .68f, .40f, .85f, .50f, .84f, .86f, .70f, 1.02f, .4f, 1.02f);
            turned(p, STEEL, 22, 4, .80f, -.74f, .92f, -.70f, .92f, -.60f, .80f, -.56f);
            turned(p, STEEL, 22, 4, .80f, .56f, .92f, .60f, .92f, .70f, .80f, .74f);
        });
        p.shard(SILVER, .20f, .14f, .22f, 0, 0, -1, 0, 3.05f, -.88f, .46f, 3.70f, -.94f, .56f, 4.35f, -.92f, .32f, 5.0f, -.84f, 0, 5.55f, -.74f, -.32f, 5.0f, -.84f, -.56f, 4.35f, -.92f, -.46f, 3.70f, -.94f);
    }

    private static void thighGlass(Piece p) {
        for (int s = -1; s <= 1; s += 2) {
            p.ball(GLASS, s * 1.00f / 16, KNEE / 16, 0, .46f / 16);
        }
        p.ball(GLASS, 0, 4.25f / 16, -1.04f / 16, .33f / 16);
    }

    private static void shin(Piece p) {
        // A half-cuff of lacquer on a ring of beads
        p.sleeve(LACQUER, CUT, .55f, .58f, .58f, 0, .80f, .86f, .86f, 0, 1.25f, .92f, .92f, 0);
        turned(p, SILVER, 24, 4, .70f, 1.10f, .98f, 1.18f, 1.03f, 1.36f, .92f, 1.52f, .7f, 1.56f);
        for (int k = 0; k < 10; k++) {
            float a = k * Mth.TWO_PI / 10;
            p.ball(STEEL, Mth.cos(a) * 1.03f / 16, 1.34f / 16, Mth.sin(a) * 1.03f / 16, .10f / 16);
        }
        p.shard(SILVER, .15f, .10f, .16f, 0, 0, -1, 0, .15f, -.98f, .28f, .70f, -.98f, .50f, 1.12f, -.96f, 0, 1.36f, -1.0f, -.50f, 1.12f, -.96f, -.28f, .70f, -.98f);
        // The pipe that feeds it, bent round the glass
        pipe(p, STEEL, 1, new float[]{.10f, .10f, .10f, .09f}, .35f, 1.45f, .80f, .42f, 2.3f, .92f, .36f, 3.1f, .78f, .20f, 3.75f, .50f);
        // The ankle: two slim bands, a scroll hanging on either side
        turned(p, SILVER, 22, 3, .36f, 3.62f, .60f, 3.70f, .74f, 3.88f, .74f, 4.16f, .60f, 4.30f, .60f, 4.38f, .80f, 4.50f, .80f, 4.84f, .58f, 5.04f, .25f, 5.10f);
        turned(p, STEEL, 22, 3, .70f, 3.94f, .80f, 3.98f, .80f, 4.06f, .70f, 4.10f);
        for (int s = -1; s <= 1; s += 2) {
            curl(p, s * .72f, 3.42f, .12f, .36f, -1.2f, 1, .10f);
        }
    }

    private static void shinGlass(Piece p) {
        p.rod(GLASS, 0, .2f / 16, 0, 0, .9f / 16, 0, .38f / 16, .42f / 16);
        turned(p, GLASS, 14, 2, .20f, 1.2f, .34f, 1.4f, .34f, 2.5f, .28f, 2.95f, .14f, 3.0f);
        // A cut stone where rod and ankle meet
        turned(p, GLASS, 6, 1, .02f, 2.95f, .36f, 3.20f, .36f, 3.42f, .06f, 3.70f);
    }

    private static void foot(Piece p) {
        p.ps.pushPose();
        p.ps.scale(.66f, 1, .84f);
        // The heel: a hook of silver behind; the arch: dark steel that comes down forward onto the claws
        pipe(p, SILVER, .85f, new float[]{.62f, .60f, .46f, .30f, .05f}, 0, .15f, .35f, 0, .55f, 1.25f, 0, 1.25f, 1.85f, 0, 2.05f, 1.92f, 0, 2.62f, 1.55f);
        pipe(p, DARK, .95f, new float[]{.80f, .72f, .62f, .55f, .42f}, 0, .05f, -.05f, 0, .60f, -.70f, 0, 1.25f, -1.45f, 0, 1.85f, -2.20f, 0, 2.12f, -2.95f);
        for (int s = -1; s <= 1; s += 2) {
            // Silver that flows down both sides of the arch
            p.shard(SILVER, .24f, .17f, .22f, s, -.2f, -.2f, s * .80f, -.10f, .35f, s * .86f, .30f, -.75f, s * .78f, 1.00f, -1.65f, s * .66f, 1.70f, -2.60f, s * .68f, 1.95f, -1.90f, s * .80f, 1.35f, -1.00f, s * .88f, .85f, -.15f, s * .84f, .55f, .55f);
            curl(p, s * .72f, .95f, .72f, .46f, 2.4f, -1, .15f);
            pipe(p, STEEL, .8f, new float[]{.36f, .34f, .26f, .02f}, s * .30f, 1.95f, -2.35f, s * .80f, 1.90f, -2.95f, s * 1.10f, 2.10f, -3.55f, s * 1.22f, 2.62f, -4.05f);
        }
        pipe(p, STEEL, .85f, new float[]{.42f, .40f, .30f, .02f}, 0, 2.0f, -2.75f, 0, 1.88f, -3.45f, 0, 2.05f, -4.15f, 0, 2.62f, -4.80f);
        turned(p, SILVER, 20, 3, .5f, -.25f, .92f, -.12f, .95f, .18f, .7f, .38f);
        p.ps.popPose();
    }

    private static void footGlass(Piece p) {
        p.ps.pushPose();
        p.ps.scale(.66f, 1, .84f);
        pipe(p, GLASS, 1.2f, new float[]{.10f, .34f, .32f, .24f, .04f}, 0, -.05f, -.80f, 0, .42f, -1.28f, 0, 1.05f, -2.0f, 0, 1.55f, -2.65f, 0, 1.72f, -3.15f);
        // Thorns of glass at the heel
        for (int k = 0; k < 2; k++) {
            float y = .55f + .75f * k, z = 1.55f + .55f * k;
            p.shard(GLASS, .22f, .16f, 0, 1, 0, 0, 0, y - .16f, z - .15f, 0, y - .75f, z + 1.05f - .2f * k, 0, y + .26f, z + .10f);
        }
        p.ps.popPose();
    }

    // ---------------------------------------------------------------- drawing

    /**
     * How it stands: {@code there}: how much of it is put together, from the hip down (0 to 1); {@code bend}: its knee, {@code point}: its foot (radians); {@code squeezed}: how far
     * its shin is driven in, before a leap or after a fall; {@code power}: how bright its glass is.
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
        part(ps, b, THIGH, THIGH_GLASS, Mth.clamp(s.there * 3, 0, 1), Metal.lit(Mth.clamp(s.power, 0, 1)), light);
    }

    /** Its shin and its foot, from the knee. */
    public static void below(PoseStack ps, MultiBufferSource b, Stance s, Vector3f eye, int light) {
        int lit = Metal.lit(Mth.clamp(s.power, 0, 1));
        float t = s.there * 3;
        if (t <= 1) {
            return;
        }
        part(ps, b, SHIN, SHIN_GLASS, Mth.clamp(t - 1, 0, 1), lit, light);
        if (t > 2) {
            ps.pushPose();
            ps.translate(0, ANKLE / 16, 0);
            ps.mulPose(new Quaternionf().rotationX(s.point));
            part(ps, b, FOOT, FOOT_GLASS, Mth.clamp(t - 2, 0, 1), lit, light);
            ps.popPose();
        }
        if (t >= 2) {
            // The clear glass over it all, last: one sees through it
            ps.pushPose();
            ps.scale(WIDE, 1, WIDE);
            VertexConsumer c = BossMesh.see(b, SHELL);
            Works.turned(c, ps.last(), px(.68f, 1.46f, .90f, 1.60f, .92f, 2.20f, .82f, 2.90f, .68f, 3.40f, .56f, 3.72f), 22, 1, 1, 2, 0xFFFFFFFF, FULL);
            ps.popPose();
            if (s.power > .3f && eye != null) {
                sparks(ps, b, s, eye);
            }
        }
    }

    private static void part(PoseStack ps, MultiBufferSource b, Piece metal, Piece glass, float there, int lit, int light) {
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
        ps.scale(WIDE, 1, WIDE);
        metal.draw(ps, b, light);
        glass.draw(ps, b, lit, FULL);
        ps.popPose();
    }

    /** Small lightning that never leaves the glass. */
    private static void sparks(PoseStack ps, MultiBufferSource b, Stance s, Vector3f eye) {
        int beat = (int) (s.age / 2.5f);
        for (int i = 0; i < 2; i++) {
            int h = s.seed + beat * 31 + i * 977;
            if (BossMesh.hash(h) > .30f + .55f * s.power) {
                continue;
            }
            float a = BossMesh.hash(h + 1) * Mth.TWO_PI, e = a + 1.6f * (BossMesh.hash(h + 2) - .5f);
            bolt(ps, b, eye, px(Mth.cos(a) * .75f, 1.6f, Mth.sin(a) * .75f), px(Mth.cos(e) * .5f, 3.5f, Mth.sin(e) * .5f), h, .007f, .9f * s.power, 5);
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
