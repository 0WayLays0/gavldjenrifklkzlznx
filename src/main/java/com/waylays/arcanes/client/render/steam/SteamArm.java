package com.waylays.arcanes.client.render.steam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.steam.ArmForm;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The arcane prosthesis: an arm of violet enamel and chased gold, round violet stones at its shoulder and its elbow, gold
 * joints at its fingers; and what its hand turns into: a cannon, a blade, a pincer, a spring.
 *
 * <p>Drawn in the space of a player's arm (its pivot at the shoulder, Y down the arm, -X outward for a right arm, -Z
 * forward), in sixteenths of a block. INSPIRED by the picture the user gave; the shapes are its own.
 */
final class SteamArm {
    /** Where the elbow and the wrist are down the arm. */
    static final float ELBOW = 5.5f, WRIST = 5.1f;
    private static final float OUT = -1;

    /**
     * How it stands: the hand's form, the one it is changing from, how far into the change ({@code turn} 0 to 1); how much
     * of the arm has come together ({@code made} 0 to 1); how far the elbow is bent (radians); how closed the hand or the
     * claw is; how far the head is run out (sixteenths of a block); how much it glows; a clock.
     */
    record Stance(ArmForm form, ArmForm from, float turn, float made, float bend, float closed, float reach, float glow, float time) {}

    private SteamArm() {}

    // ---------------------------------------------------------------- the pieces, made once

    private static Piece shoulder, upper, elbow, cog, fore, cuff, palm, knuckle, bone, tip, collar, barrel, muzzle, hilt, sword, claw, clawBase, fist, seat;

    private static void make() {
        shoulder = Piece.of(p -> {
            p.ps.translate(OUT, 0, 0);
            // Three lames under the dome, each out from under the last
            for (int i = 0; i < 3; i++) {
                float y = -.3f + i * .95f, r = 3.0f - i * .28f;
                p.turned(Metal.LAME, 28, 1, r - .35f, y - .9f, r, y, r + .12f, y + .75f, r + .02f, y + 1.0f);
            }
            p.turned(Metal.CHASED, 32, 2, 0, -3.75f, .9f, -3.68f, 2.0f, -3.2f, 2.8f, -2.2f, 3.2f, -.9f, 3.3f, -.35f, 3.5f, -.05f);
            p.bead(Metal.GOLD, 3.42f, -.02f, .20f);
            p.bead(Metal.GOLD, 1.25f, -3.62f, .16f);
            p.ball(Metal.GOLD, 0, -3.8f, 0, .5f);
            // The stone on its outer face, a smaller one before and behind
            float[][] stones = {{Mth.HALF_PI, 1.12f}, {Mth.HALF_PI - 1.25f, .52f}, {Mth.HALF_PI + 1.25f, .52f}};
            for (float[] s : stones) {
                p.ps.pushPose();
                p.ps.translate(0, -1.35f, 0);
                p.ps.mulPose(Axis.YP.rotation(s[0] - Mth.HALF_PI));
                p.ps.mulPose(Axis.ZP.rotation(-Mth.HALF_PI + .22f));
                p.ps.translate(0, -2.95f, 0);
                p.stone(s[1]);
                p.ps.popPose();
            }
        });
        upper = Piece.of(p -> {
            p.ps.translate(OUT, 0, 0);
            p.oval(Metal.LIMB, 28, 1, 1, 1, 1.75f, .6f, 2.02f, 1.6f, 2.0f, 2.7f, 1.78f, 3.7f, 1.55f, 4.3f);
            p.bead(Metal.GOLD, 1.6f, 4.25f, .24f);
            p.turned(Metal.CHASED, 24, 1, 1.62f, 4.3f, 1.86f, 4.55f, 1.62f, 4.85f);
        });
        elbow = Piece.of(p -> {
            p.ball(Metal.GOLD, 0, 0, 0, 1.5f);
            p.ps.pushPose();
            p.ps.mulPose(Axis.ZP.rotation(-Mth.HALF_PI));
            p.turned(Metal.CHASED, 24, 1, 1.42f, -1.35f, 1.62f, -1.1f, 1.62f, -.5f, 1.4f, -.3f);
            p.ps.translate(0, -1.4f, 0);
            p.stone(.86f);
            p.ps.popPose();
            // The guard behind it, in three leaves
            for (int i = -1; i <= 1; i++) {
                float w = i == 0 ? .62f : .42f, l = i == 0 ? 2.3f : 1.7f;
                p.pipe(Metal.GOLD, .35f, new Vector3f(1, 0, 0), new float[]{w, w * 1.15f, w * .7f, .05f}, new Vector3f(i * .7f, .9f, 1.35f), new Vector3f(i * .85f, 0, 1.75f),
                        new Vector3f(i * 1.0f, -l * .55f, 1.95f), new Vector3f(i * 1.15f, -l, 2.35f));
            }
        });
        cog = Piece.of(p -> p.wheel(Metal.GOLD_DIAL, 1.25f, .28f, 14, .16f, .95f, .4f, 5));
        fore = Piece.of(p -> {
            p.turned(Metal.CHASED, 24, 1, 1.45f, .55f, 1.95f, .8f, 2.08f, 1.15f, 1.9f, 1.4f);
            p.oval(Metal.LIMB, 28, 1, 1, 1, 1.85f, 1.3f, 2.06f, 2.0f, 1.95f, 2.9f, 1.6f, 3.9f, 1.42f, 4.5f);
            // Two rams along it, a wheel let into its back
            for (int s = -1; s <= 1; s += 2) {
                p.rod(Metal.GOLD, s * .7f, 1.3f, -1.95f, s * .55f, 2.7f, -1.88f, .26f, .26f);
                p.rod(Metal.STEEL, s * .55f, 2.6f, -1.88f, s * .42f, 4.4f, -1.5f, .14f, .14f);
                p.ball(Metal.GOLD, s * .55f, 2.7f, -1.88f, .32f);
            }
        });
        cuff = Piece.of(p -> {
            p.turned(Metal.CHASED, 24, 2, 1.45f, -.75f, 1.62f, -.5f, 1.72f, .05f, 2.0f, .42f);
            p.bead(Metal.GOLD, 1.95f, .42f, .17f);
            p.bead(Metal.GOLD, 1.5f, -.78f, .17f);
            for (int k = 0; k < 4; k++) {
                float a = k * Mth.HALF_PI + .78f;
                p.ball(Metal.GEM, Mth.cos(a) * 1.72f, -.12f, Mth.sin(a) * 1.72f, .24f);
            }
        });
        palm = Piece.of(p -> {
            p.ball(Metal.STEEL, 0, .25f, 0, .85f);
            p.oval(Metal.LAME, 24, .48f, 1.2f, 1, .55f, .3f, 1.0f, .8f, 1.18f, 1.6f, 1.1f, 2.4f, .7f, 2.75f, 0, 2.85f);
            p.oval(Metal.GOLD, 24, .50f, 1.2f, 1, Works.bead(1.12f, 2.35f, .12f));
            p.ps.translate(-.55f, 1.35f, 0);
            p.ps.mulPose(Axis.ZP.rotation(Mth.HALF_PI));
            p.ps.scale(1, -1, 1);
            p.ps.mulPose(Axis.XP.rotation(Mth.PI));
            p.stone(.34f);
        });
        knuckle = Piece.of(p -> p.ball(Metal.GOLD, 0, 0, 0, .33f));
        bone = Piece.of(p -> {
            p.turned(Metal.LAME, 12, 1, .23f, .1f, .31f, .3f, .29f, .7f, .22f, .9f);
            p.bead(Metal.GOLD, .25f, .86f, .07f);
        });
        tip = Piece.of(p -> {
            p.turned(Metal.LAME, 12, 1, .22f, .08f, .27f, .28f, .24f, .5f);
            p.turned(Metal.GOLD, 12, 1, .27f, .46f, .22f, .75f, .12f, 1.05f, 0, 1.35f);
        });
        collar = Piece.of(p -> {
            p.turned(Metal.GOLD, 24, 1, 1.35f, .3f, 1.5f, .5f, 1.5f, .95f, 1.2f, 1.1f, 0, 1.1f);
            p.ps.translate(0, .7f, 0);
            p.ps.mulPose(Axis.XP.rotation(Mth.HALF_PI));
            p.wheel(Metal.GOLD_DIAL, 1.75f, .32f, 16, .17f, 1.4f, .5f, 0);
        });
        barrel = Piece.of(p -> {
            // The chamber: four rails round a stone, then the barrel in its hoops
            for (int k = 0; k < 4; k++) {
                float a = k * Mth.HALF_PI + .785f, x = Mth.cos(a), z = Mth.sin(a);
                p.pipe(Metal.GOLD, 1, null, new float[]{.2f, .24f, .24f, .2f}, new Vector3f(x * 1.2f, 1, z * 1.2f), new Vector3f(x * 1.5f, 1.5f, z * 1.5f),
                        new Vector3f(x * 1.5f, 2.5f, z * 1.5f), new Vector3f(x * 1.2f, 3.0f, z * 1.2f));
            }
            p.turned(Metal.CHASED, 24, 1, 0, 2.9f, 1.15f, 2.9f, 1.5f, 3.1f, 1.42f, 3.6f);
            p.turned(Metal.LIMB, 24, 1, 1.38f, 3.5f, 1.3f, 5, 1.12f, 6.6f);
            for (int k = 0; k < 3; k++) {
                p.bead(Metal.COPPER, 1.36f - k * .08f, 4.3f + k * .8f, .17f);
            }
            for (int s = -1; s <= 1; s += 2) {
                p.rod(Metal.GOLD, s * 1.55f, 3.3f, 0, s * 1.35f, 6.9f, 0, .15f, .15f);
            }
        });
        muzzle = Piece.of(p -> {
            p.turned(Metal.CHASED, 28, 1, 1.12f, 6.5f, 1.35f, 6.75f, 1.3f, 7.2f, 1.55f, 7.8f, 1.95f, 8.15f);
            p.turned(Metal.GOLD, 28, 1, 1.95f, 8.15f, 1.85f, 8.3f, 1.35f, 8.1f, 1.0f, 7.6f);
            p.turned(Metal.IRON, 20, 1, 1.0f, 7.6f, .82f, 6.6f, 0, 6.5f);
            for (int k = 0; k < 6; k++) {
                float a = k * Mth.TWO_PI / 6;
                p.ball(Metal.GEM, Mth.cos(a) * 1.72f, 7.72f, Mth.sin(a) * 1.72f, .22f);
            }
        });
        hilt = Piece.of(p -> {
            p.oval(Metal.CHASED, 24, .7f, 1.15f, 1, 1.3f, .3f, 1.55f, .8f, 1.3f, 1.5f, .75f, 1.9f, 0, 2.0f);
            // The guard: two volutes, before and behind
            for (int s = -1; s <= 1; s += 2) {
                Vector3f[] pts = new Vector3f[15];
                float[] w = new float[15];
                for (int i = 0; i < 15; i++) {
                    float t = i / 14f, a = -1.2f + t * 7.2f, r = 1.0f * (1 - t * .78f);
                    pts[i] = new Vector3f(0, 1.55f + Mth.sin(a) * r * -1, s * (2.1f - Mth.cos(a) * r * -1));
                    w[i] = .30f - .16f * t;
                }
                p.pipe(Metal.GOLD, 1, null, w, pts);
                p.ball(Metal.GEM, 0, 1.55f, s * 2.05f, .30f);
            }
            p.ps.translate(-.72f, 1.05f, 0);
            p.ps.mulPose(Axis.ZP.rotation(Mth.HALF_PI));
            p.ps.mulPose(Axis.XP.rotation(Mth.PI));
            p.stone(.5f);
        });
        sword = Piece.of(p -> {
            // Its edge forward (-Z), sweeping back to a long point
            float[] back = {1.05f, 1.0f, .9f, .85f, .9f, 1.05f, 1.35f, 1.75f}, ridge = {.45f, .38f, .25f, .2f, .28f, .5f, .95f, 1.75f},
                    edge = {-1.0f, -1.15f, -1.3f, -1.35f, -1.2f, -.75f, .15f, 1.75f};
            p.blade(Metal.STEEL, 1.7f, 16.5f, back, ridge, edge, .30f);
            // Enamel along its back, in a gold rim
            float[] b2 = {1.18f, 1.13f, 1.03f, .98f, 1.0f}, r2 = {.88f, .82f, .72f, .68f, .84f}, e2 = {.56f, .5f, .38f, .34f, .72f};
            p.blade(new Metal(Metal.LAME.texture(), 0xFFFFFFFF), 1.7f, 10.5f, b2, r2, e2, .44f);
            p.pipe(Metal.GOLD, 1, null, new float[]{.17f, .15f, .14f, .13f, .05f}, new Vector3f(0, 1.6f, 1.2f), new Vector3f(0, 4f, 1.13f), new Vector3f(0, 7, 1.02f),
                    new Vector3f(0, 10f, 1.0f), new Vector3f(0, 12f, 1.1f));
        });
        clawBase = Piece.of(p -> {
            p.turned(Metal.CHASED, 24, 1, 1.2f, .2f, 1.75f, .6f, 1.75f, 1.2f, 1.2f, 1.6f, 0, 1.7f);
            for (int k = 0; k < 3; k++) {
                float a = k * Mth.TWO_PI / 3;
                p.ps.pushPose();
                p.ps.mulPose(Axis.YP.rotation(a));
                p.ps.translate(1.5f, 1.15f, 0);
                p.wheel(Metal.GOLD_DIAL, .62f, .16f, 10, .3f, .4f, .3f, 0);
                p.ps.popPose();
            }
            p.ps.translate(0, 1.55f, 0);
            p.ps.mulPose(Axis.XP.rotation(Mth.PI));
            p.stone(.6f);
        });
        claw = Piece.of(p -> {
            // One finger of the claw, from its hinge: out, then hooked in; its segments shelled in violet
            Vector3f side = new Vector3f(0, 0, 1);
            p.pipe(Metal.GOLD, 1.5f, side, new float[]{.30f, .36f, .34f, .30f, .2f, .02f}, new Vector3f(0, 0, 0), new Vector3f(.75f, 1.0f, 0), new Vector3f(1.0f, 2.2f, 0),
                    new Vector3f(.7f, 3.4f, 0), new Vector3f(-.05f, 4.4f, 0), new Vector3f(-1.0f, 5.0f, 0));
            p.pipe(Metal.LAME, 1.7f, side, new float[]{.3f, .44f, .42f, .3f}, new Vector3f(.34f, .5f, 0), new Vector3f(.85f, 1.1f, 0), new Vector3f(1.1f, 2.0f, 0), new Vector3f(1.02f, 2.55f, 0));
            p.pipe(Metal.LAME, 1.7f, side, new float[]{.28f, .4f, .34f, .2f}, new Vector3f(1.0f, 2.75f, 0), new Vector3f(.78f, 3.3f, 0), new Vector3f(.35f, 4.0f, 0), new Vector3f(.0f, 4.35f, 0));
            p.ball(Metal.GOLD, .98f, 2.65f, 0, .46f);
            for (int i = 0; i < 3; i++) {
                p.pipe(Metal.STEEL, 1, null, new float[]{.18f, .02f}, new Vector3f(.75f - i * .16f, 2.3f + i * .62f, 0), new Vector3f(.1f - i * .25f, 2.4f + i * .55f, 0));
            }
        });
        seat = Piece.of(p -> {
            p.turned(Metal.GOLD, 24, 1, 1.2f, .3f, 1.95f, .45f, 1.95f, .8f, 1.0f, .95f, .55f, 1.5f, 0, 1.5f);
            p.rod(Metal.STEEL, 0, 1, 0, 0, 2.2f, 0, .5f, .5f);
        });
        fist = Piece.of(p -> {
            p.rod(Metal.STEEL, 0, -1.6f, 0, 0, .2f, 0, .36f, .36f);
            p.turned(Metal.GOLD, 28, 1, 0, -.1f, 1.9f, -.1f, 2.1f, .1f, 2.1f, .45f);
            p.turned(Metal.LAME, 28, 1, 2.1f, .4f, 2.35f, .7f, 2.35f, 1.35f, 2.05f, 1.75f);
            p.turned(Metal.CHASED, 28, 1, 2.1f, 1.7f, 1.7f, 2.05f, .8f, 2.25f, 0, 2.3f);
            for (int k = 0; k < 6; k++) {
                float a = k * Mth.TWO_PI / 6;
                p.pipe(Metal.GOLD, 1, null, new float[]{.34f, .30f, .02f}, new Vector3f(Mth.cos(a) * 1.55f, 1.9f, Mth.sin(a) * 1.55f),
                        new Vector3f(Mth.cos(a) * 1.55f, 2.3f, Mth.sin(a) * 1.55f), new Vector3f(Mth.cos(a) * 1.5f, 2.95f, Mth.sin(a) * 1.5f));
            }
            p.ps.translate(0, 2.2f, 0);
            p.ps.mulPose(Axis.XP.rotation(Mth.PI));
            p.stone(.62f);
        });
    }

    // ---------------------------------------------------------------- drawing it

    /** How much of a part that comes in at {@code at} (of the whole making, 0 to 1) is there. */
    private static float there(float made, float at) {
        float t = Mth.clamp((made * 1.35f - at) / .35f, 0, 1) - 1;
        return 1 + t * t * (2.2f * t + 1.2f);
    }

    /** The whole arm, in the pose of a player's (right) arm. */
    static void draw(PoseStack ps, MultiBufferSource buffer, Stance s, int light) {
        if (shoulder == null) {
            make();
        }
        int glow = Metal.lit(s.glow);
        ps.pushPose();
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        part(ps, buffer, shoulder, there(s.made, 0), OUT, -1, 0, glow, light);
        part(ps, buffer, upper, there(s.made, .22f), OUT, .6f, 0, glow, light);
        ps.translate(OUT, ELBOW, 0);
        ps.mulPose(Axis.XP.rotation(-s.bend));
        lower(ps, buffer, s, light);
        ps.popPose();
    }

    /**
     * The arm as its bearer sees it, in the space of the eye (X right, Y up, -Z ahead), on the right; {@code act} (0 to 1
     * and back) how far into a gesture it is.
     */
    static void firstPerson(PoseStack ps, MultiBufferSource buffer, Stance s, float act, int light) {
        ps.pushPose();
        float thrust = s.form == ArmForm.BLADE ? 0 : s.form == ArmForm.CANNON ? act * .10f : -act * .16f;
        ps.translate(s.form == ArmForm.BLADE ? .34f : .47f, -.45f + (s.form == ArmForm.BLADE ? .12f * Mth.sin(act * Mth.PI) : 0), -.02f + thrust);
        // Pointed ahead and a little in and up, rolled so that its stones and its scrolls are seen
        ps.mulPose(Axis.YP.rotation(.16f));
        ps.mulPose(Axis.XP.rotation(.13f));
        if (s.form == ArmForm.BLADE) {
            float t = Mth.sin(act * Mth.PI);
            ps.mulPose(Axis.YP.rotation(-.25f + 1.15f * t));
            ps.mulPose(Axis.XP.rotation(.22f - .12f * t));
            ps.mulPose(Axis.ZP.rotation(-.5f * t));
        } else if (s.form == ArmForm.CANNON) {
            ps.mulPose(Axis.XP.rotation(.10f * act));
        }
        ps.mulPose(Axis.ZP.rotation(s.form == ArmForm.BLADE ? 2.2f : 2.55f));
        ps.mulPose(Axis.XP.rotation(-Mth.HALF_PI));
        draw(ps, buffer, s, light);
        ps.popPose();
    }

    /** From the elbow down (the pivot): the forearm and the hand, whatever it has turned into. */
    static void lower(PoseStack ps, MultiBufferSource buffer, Stance s, int light) {
        if (shoulder == null) {
            make();
        }
        int glow = Metal.lit(s.glow);
        float k = there(s.made, .4f);
        part(ps, buffer, elbow, k, 0, 0, 0, glow, light);
        if (k > .02f) {
            // The wheel inside the elbow turns as it bends, and never quite stops
            ps.pushPose();
            ps.translate(1.5f, 0, 0);
            ps.scale(k, k, k);
            ps.mulPose(Axis.YP.rotation(Mth.HALF_PI));
            ps.mulPose(Axis.ZP.rotation(s.time * .06f + s.bend * 2));
            cog.draw(ps, buffer, light);
            ps.popPose();
        }
        k = there(s.made, .55f);
        part(ps, buffer, fore, k, 0, .6f, 0, glow, light);
        if (k > .02f) {
            ps.pushPose();
            ps.translate(0, 2.6f, 1.55f);
            ps.scale(.72f * k, .72f * k, .72f * k);
            ps.mulPose(Axis.YP.rotation(Mth.HALF_PI));
            ps.mulPose(Axis.ZP.rotation(-s.time * .09f - s.turn * 9));
            cog.draw(ps, buffer, light);
            ps.popPose();
        }
        ps.pushPose();
        ps.translate(0, WRIST, 0);
        part(ps, buffer, cuff, there(s.made, .7f), 0, 0, 0, glow, light);
        // What it was goes back into the wrist, turning; what it becomes comes out of it
        float gone = Mth.clamp(s.turn * 2, 0, 1), come = Mth.clamp(s.turn * 2 - 1, 0, 1);
        if (gone < 1 && s.from != s.form) {
            ps.pushPose();
            ps.translate(0, -1.2f * gone, 0);
            ps.mulPose(Axis.YP.rotation(gone * 3));
            head(ps, buffer, s, s.from, 1 - gone, light);
            ps.popPose();
        } else {
            float c = s.from == s.form ? there(s.made, .85f) : there(come / 1.35f + .26f * come, 0);
            ps.pushPose();
            ps.translate(0, -1.2f * (1 - Math.min(1, c)), 0);
            ps.mulPose(Axis.YP.rotation((1 - Math.min(1, c)) * -3));
            head(ps, buffer, s, s.form, c, light);
            ps.popPose();
        }
        ps.popPose();
    }

    private static void part(PoseStack ps, MultiBufferSource buffer, Piece piece, float k, float x, float y, float z, int tint, int light) {
        if (k < .02f) {
            return;
        }
        if (Math.abs(k - 1) < .001f) {
            piece.draw(ps, buffer, tint, light);
            return;
        }
        ps.pushPose();
        ps.translate(x, y, z);
        ps.mulPose(Axis.YP.rotation((1 - k) * 2.5f));
        ps.scale(k, k, k);
        ps.translate(-x, -y, -z);
        piece.draw(ps, buffer, tint, light);
        ps.popPose();
    }

    private static void head(PoseStack ps, MultiBufferSource buffer, Stance s, ArmForm form, float k, int light) {
        if (k < .03f) {
            return;
        }
        ps.scale(k, k, k);
        int glow = Metal.lit(s.glow);
        switch (form) {
            case HAND -> hand(ps, buffer, s.closed, s.time, glow, light);
            case CANNON -> {
                collar.draw(ps, buffer, light);
                ps.pushPose();
                ps.translate(0, -s.reach, 0);
                barrel.draw(ps, buffer, glow, light);
                muzzle.draw(ps, buffer, glow, light);
                // The stone in its chamber, and the light down its throat
                ps.translate(0, 2, 0);
                ps.mulPose(Axis.YP.rotation(s.time * .12f));
                float r = .95f + .05f * Mth.sin(s.time * .3f);
                Works.ball(SteamLook.of(buffer, Metal.GEM.texture()), ps.last(), new Vector3f(), r, 16, Metal.lit(.35f + .6f * s.glow), light);
                Works.ball(BossMesh.light(buffer, BossMesh.MOTE), ps.last(), new Vector3f(), r * 1.02f, 12, BossMesh.glow(Metal.POWER, .25f + .7f * s.glow), 0xF000F0);
                ps.popPose();
                throat(ps, buffer, 7.0f - s.reach, .92f, .3f + .7f * s.glow);
            }
            case BLADE -> {
                hilt.draw(ps, buffer, glow, light);
                sword.draw(ps, buffer, glow, light);
                runes(ps, buffer, .45f + .55f * s.glow, s.time);
            }
            case PINCER -> {
                if (s.reach < 0) {
                    // Its claw is away, at the end of its tubes: only what it runs out of is here
                    collar.draw(ps, buffer, light);
                    return;
                }
                if (s.reach > .2f) {
                    // Run out on tubes that slide out of one another
                    for (int i = 0; i < 4; i++) {
                        float a = s.reach * i / 4, b = s.reach * (i + 1) / 4;
                        Works.rod(SteamLook.of(buffer, Metal.GOLD.texture()), ps.last(), new Vector3f(0, a, 0), new Vector3f(0, b + .4f, 0), .85f - i * .12f, .85f - i * .12f, 12,
                                (i % 2 == 0 ? Metal.GOLD : Metal.STEEL).tint(), light);
                        ps.pushPose();
                        ps.translate(0, b, 0);
                        cuffLike(ps, buffer, .95f - i * .12f, light);
                        ps.popPose();
                    }
                }
                ps.translate(0, s.reach, 0);
                claws(ps, buffer, s.closed, glow, light);
            }
            case SPRING -> {
                seat.draw(ps, buffer, glow, light);
                float len = 2.6f + s.reach;
                Works.spring(SteamLook.of(buffer, Metal.GOLD.texture()), ps.last(), .8f, .8f + len, 1.45f, .24f, 6, Metal.GOLD.tint(), light);
                Works.spring(SteamLook.of(buffer, Metal.GOLD.texture()), ps.last(), .8f, .8f + len, .85f, .13f, 9, Metal.COPPER.tint(), light);
                ps.translate(0, .8f + len, 0);
                fist.draw(ps, buffer, glow, light);
            }
        }
    }

    /** The claw at the end of its tubes, {@code len} blocks up Y from where they come out. */
    static void runOut(PoseStack ps, MultiBufferSource buffer, float len, float closed, float scale, float glow, int light) {
        if (shoulder == null) {
            make();
        }
        ps.pushPose();
        ps.scale(scale / 16, scale / 16, scale / 16);
        len *= 16 / scale;
        int n = Mth.clamp((int) (len / 22) + 2, 2, 12);
        for (int i = 0; i < n; i++) {
            float a = len * i / n, b = len * (i + 1) / n, r = .95f - .5f * i / n;
            Works.rod(SteamLook.of(buffer, Metal.GOLD.texture()), ps.last(), new Vector3f(0, a, 0), new Vector3f(0, b, 0), r, r, 12, (i % 2 == 0 ? Metal.GOLD : Metal.STEEL).tint(), light);
            ps.pushPose();
            ps.translate(0, b, 0);
            cuffLike(ps, buffer, r + .08f, light);
            ps.popPose();
        }
        ps.translate(0, len - 4.5f, 0);
        claws(ps, buffer, closed, Metal.lit(glow), light);
        ps.popPose();
    }

    private static void claws(PoseStack ps, MultiBufferSource buffer, float closed, int glow, int light) {
        clawBase.draw(ps, buffer, glow, light);
        for (int i = 0; i < 3; i++) {
            ps.pushPose();
            ps.mulPose(Axis.YP.rotation(i * Mth.TWO_PI / 3));
            ps.translate(1.35f, 1.2f, 0);
            ps.mulPose(Axis.ZP.rotation(-.62f * (1 - closed) + .12f * closed));
            claw.draw(ps, buffer, glow, light);
            ps.popPose();
        }
    }

    private static void cuffLike(PoseStack ps, MultiBufferSource buffer, float r, int light) {
        Works.turned(SteamLook.of(buffer, Metal.GOLD.texture()), ps.last(), Works.bead(r, 0, .16f), 14, 1, 1, 1, Metal.GOLD.tint(), light);
    }

    /** The light at the bottom of the barrel. */
    private static void throat(PoseStack ps, MultiBufferSource buffer, float y, float r, float k) {
        BossMesh.annulus(BossMesh.light(buffer, BossMesh.GLOW), ps.last(), new Vector3f(0, y, 0), new Vector3f(1, 0, 0), new Vector3f(0, 0, 1), .01f, r, 16, 1, 0, 0,
                BossMesh.glow(Metal.BRIGHT, k), BossMesh.glow(Metal.POWER, k * .8f), 0xF000F0, true);
    }

    /** The runes down the flat of the blade. */
    private static void runes(PoseStack ps, MultiBufferSource buffer, float k, float time) {
        var c = BossMesh.light(buffer, Metal.SCRIPT);
        int argb = BossMesh.glow(Metal.POWER, k * (.85f + .15f * Mth.sin(time * .15f)));
        for (int s = -1; s <= 1; s += 2) {
            float x = s * .31f;
            BossMesh.quad2(c, ps.last(), new Vector3f(x, 2.4f, .30f), new Vector3f(x * .6f, 10.5f, .15f), new Vector3f(x * .5f, 10.5f, -.75f), new Vector3f(x * .8f, 2.4f, -.60f),
                    0, 0, 1, 0, 1, 1, 0, 1, argb, argb, 0xF000F0);
        }
    }

    // ---------------------------------------------------------------- the hand

    /** Four fingers and a thumb, {@code closed} (0 open and at ease, 1 a fist), each a little behind the one before it. */
    private static void hand(PoseStack ps, MultiBufferSource buffer, float closed, float time, int glow, int light) {
        palm.draw(ps, buffer, glow, light);
        for (int f = 0; f < 4; f++) {
            float z = -.93f + f * .62f, idle = .06f * Mth.sin(time * .05f + f * 1.3f), curl = Mth.lerp(closed, .16f + .05f * f + idle, 1.45f), len = f == 0 ? .95f : f == 3 ? .8f : 1.05f;
            ps.pushPose();
            ps.translate(.02f, 2.55f - Math.abs(f - 1.3f) * .1f, z);
            ps.mulPose(Axis.XP.rotation((f - 1.5f) * .09f * (1 - closed)));
            finger(ps, buffer, curl, len, glow, light);
            ps.popPose();
        }
        ps.pushPose();
        ps.translate(.25f, 1.15f, -1.15f);
        ps.mulPose(Axis.XP.rotation(-.62f + .35f * closed));
        ps.mulPose(Axis.YP.rotation(.5f + .5f * closed));
        finger(ps, buffer, Mth.lerp(closed, .22f, .8f), .88f, glow, light);
        ps.popPose();
    }

    private static void finger(PoseStack ps, MultiBufferSource buffer, float curl, float len, int glow, int light) {
        for (int i = 0; i < 3; i++) {
            ps.mulPose(Axis.ZP.rotation(-curl * (i == 0 ? .8f : 1)));
            knuckle.draw(ps, buffer, light);
            ps.pushPose();
            ps.scale(1, len, 1);
            (i == 2 ? tip : bone).draw(ps, buffer, glow, light);
            ps.popPose();
            ps.translate(0, .98f * len, 0);
        }
    }
}
