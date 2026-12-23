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
 * joints at its fingers; and what its hand turns into: a cannon, a street lamp, a pincer, a spring.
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
     * claw is (the lamp: how whole its lantern); how far the head is run out (sixteenths of a block); how much it glows; a clock.
     */
    record Stance(ArmForm form, ArmForm from, float turn, float made, float bend, float closed, float reach, float glow, float time) {}

    private SteamArm() {}

    // ---------------------------------------------------------------- the pieces, made once

    private static Piece shoulder, upper, elbow, cog, fore, cuff, palm, knuckle, bone, tip, collar, barrel, muzzle, post, stump, frame, roof, claw, clawBase, fist, seat;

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
        post = Piece.of(p -> {
            // Its foot in the wrist, a fluted column, and the scrolls that carry the lantern
            p.turned(Metal.CHASED, 28, 1, 1.35f, .1f, 1.72f, .45f, 1.72f, .95f, 1.30f, 1.35f, .78f, 1.6f);
            p.bead(Metal.GOLD, .92f, 1.72f, .22f);
            p.turned(Metal.IRON, 16, 1, .74f, 1.7f, .60f, 2.3f, .54f, 5.0f, .50f, 8.6f);
            for (int k = 0; k < 6; k++) {
                float a = k * Mth.TWO_PI / 6, x = Mth.cos(a), z = Mth.sin(a);
                p.rod(Metal.IRON, x * .60f, 2.2f, z * .60f, x * .50f, 8.0f, z * .50f, .13f, .11f);
            }
            for (float y : new float[]{2.35f, 5.1f, 8.1f}) {
                p.bead(Metal.GOLD, .80f - y * .012f, y, .20f);
            }
            p.ball(Metal.GEM, 0, 5.1f, -.72f, .26f);
            p.turned(Metal.CHASED, 24, 1, .56f, 8.3f, .95f, 8.7f, .70f, 9.1f, 1.05f, 9.5f, 1.62f, 9.75f, 1.62f, 9.95f, 0, 10.0f);
            for (int k = 0; k < 3; k++) {
                p.ps.pushPose();
                p.ps.mulPose(Axis.YP.rotation(k * Mth.TWO_PI / 3 + .5f));
                Vector3f[] pts = new Vector3f[12];
                float[] w = new float[12];
                for (int i = 0; i < 12; i++) {
                    float t = i / 11f, a = -1.75f + t * 5.6f, l = .78f * (1 - t * .72f);
                    pts[i] = new Vector3f(1.18f + Mth.cos(a) * l, 8.1f + Mth.sin(a) * l, 0);
                    w[i] = .19f - .10f * t;
                }
                p.pipe(Metal.GOLD, 1, null, w, pts);
                p.pipe(Metal.GOLD, 1, null, new float[]{.12f, .17f, .19f}, new Vector3f(.5f, 6.4f, 0), new Vector3f(.66f, 7.0f, 0), pts[0]);
                p.ps.popPose();
            }
        });
        frame = Piece.of(p -> {
            // Six ribs that spread from its seat to its eaves
            for (int k = 0; k < 6; k++) {
                float a = k * Mth.TWO_PI / 6, x = Mth.cos(a), z = Mth.sin(a);
                p.rod(Metal.GOLD, x * 1.45f, 9.9f, z * 1.45f, x * 2.22f, 14.1f, z * 2.22f, .15f, .15f);
                p.ball(Metal.GOLD, x * 1.45f, 9.95f, z * 1.45f, .22f);
            }
            p.turned(Metal.BRASS, 12, 1, .5f, 9.9f, .42f, 10.4f, .24f, 10.7f, 0, 10.7f);
        });
        roof = Piece.of(p -> {
            p.turned(Metal.CHASED, 6, 1, 0, 13.95f, 2.2f, 13.95f, 2.62f, 14.0f, 2.62f, 14.3f, 1.75f, 15.0f, 1.02f, 16.0f, .92f, 16.4f);
            p.bead(Metal.GOLD, 1.0f, 16.35f, .16f);
            p.turned(Metal.LAME, 18, 1, .80f, 16.4f, .74f, 16.9f, 1.05f, 17.05f, .55f, 17.5f, .16f, 17.7f);
            p.ball(Metal.GEM, 0, 18.0f, 0, .42f);
            p.ball(Metal.GOLD, 0, 18.5f, 0, .16f);
            for (int k = 0; k < 6; k++) {
                float a = k * Mth.TWO_PI / 6, x = Mth.cos(a), z = Mth.sin(a);
                p.pipe(Metal.GOLD, 1, null, new float[]{.16f, .15f, .12f, .03f}, new Vector3f(x * 2.5f, 14.2f, z * 2.5f), new Vector3f(x * 2.85f, 14.35f, z * 2.85f), new Vector3f(x * 3.0f, 14.75f, z * 3.0f),
                        new Vector3f(x * 2.8f, 15.1f, z * 2.8f));
            }
        });
        stump = Piece.of(p -> {
            // What is left of the lantern: ribs wrenched out of true, teeth of glass in its seat
            for (int k = 0; k < 6; k++) {
                float a = k * Mth.TWO_PI / 6, x = Mth.cos(a), z = Mth.sin(a), l = k % 3 == 0 ? 1.2f : k % 3 == 1 ? 2.6f : .7f, o = k % 2 == 0 ? .9f : -.3f;
                p.pipe(Metal.GOLD, 1, null, new float[]{.15f, .14f, .12f}, new Vector3f(x * 1.45f, 9.9f, z * 1.45f), new Vector3f(x * (1.7f + o * .3f), 9.9f + l * .6f, z * (1.7f + o * .3f)),
                        new Vector3f(x * (1.75f + o), 9.9f + l, z * (1.75f + o) + .3f));
                p.ball(Metal.GOLD, x * 1.45f, 9.95f, z * 1.45f, .22f);
            }
            p.turned(Metal.BRASS, 12, 1, .5f, 9.9f, .42f, 10.4f, .24f, 10.7f, 0, 10.7f);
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
     * and back) how far into a gesture it is: the cannon's kick, the lamp brought down; {@code arming} (0 to 1) how far the
     * cannon is still held back to be armed.
     */
    static void firstPerson(PoseStack ps, MultiBufferSource buffer, Stance s, float act, float arming, int light) {
        ps.pushPose();
        if (s.form == ArmForm.LAMP) {
            // Upright on the right, its lantern in the corner of their eye; then swung over and down before them
            ps.translate(.56f - .30f * act, -.62f + .12f * act, -1.0f + .28f * act);
            ps.mulPose(Axis.XP.rotation(-.06f - 1.30f * act));
            ps.mulPose(Axis.ZP.rotation(-.05f + .26f * act));
            ps.mulPose(Axis.YP.rotation(-1.1f));
            ps.translate(0, -.70f, 0);
            draw(ps, buffer, s, light);
            ps.popPose();
            return;
        }
        boolean cannon = s.form == ArmForm.CANNON;
        float back = cannon ? arming : 0;
        ps.translate(.47f - .20f * back, -.45f - .03f * back + (cannon ? .05f * act : 0), -.02f + (cannon ? act * .26f + back * .05f : -act * .16f));
        // Pointed ahead and a little in and up, rolled so that its stones and its scrolls are seen
        ps.mulPose(Axis.YP.rotation(.16f + .52f * back));
        ps.mulPose(Axis.XP.rotation(.13f + (cannon ? .30f * act : 0) + .16f * back));
        ps.mulPose(Axis.ZP.rotation(2.55f - .55f * back));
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
            case LAMP -> {
                post.draw(ps, buffer, light);
                if (s.closed < .98f) {
                    stump.draw(ps, buffer, light);
                }
                if (s.closed > .02f) {
                    lantern(ps, buffer, s.closed, s.glow, s.time, light);
                }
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

    /** The lantern at the top of its post, {@code whole} (0 to 1) as it is put together, its flame's {@code glow}. */
    private static void lantern(PoseStack ps, MultiBufferSource buffer, float whole, float glow, float time, int light) {
        ps.pushPose();
        ps.translate(0, 9.9f, 0);
        ps.mulPose(Axis.YP.rotation((1 - whole) * 4));
        ps.scale(.4f + .6f * whole, whole, .4f + .6f * whole);
        ps.translate(0, -9.9f, 0);
        frame.draw(ps, buffer, light);
        ps.translate(0, (1 - whole) * 4, 0);
        roof.draw(ps, buffer, Metal.lit(.25f * glow), light);
        ps.popPose();
        if (glow <= .03f) {
            return;
        }
        var c = BossMesh.light(buffer, BossMesh.GLOW);
        // Its panes, lit from behind, brightest towards the flame
        for (int k = 0; k < 6; k++) {
            float a0 = k * Mth.TWO_PI / 6, a1 = (k + 1) * Mth.TWO_PI / 6;
            Vector3f a = new Vector3f(Mth.cos(a0) * 1.42f, 9.95f, Mth.sin(a0) * 1.42f), b = new Vector3f(Mth.cos(a1) * 1.42f, 9.95f, Mth.sin(a1) * 1.42f),
                    d = new Vector3f(Mth.cos(a1) * 2.18f, 14.0f, Mth.sin(a1) * 2.18f), e = new Vector3f(Mth.cos(a0) * 2.18f, 14.0f, Mth.sin(a0) * 2.18f);
            BossMesh.quad2(c, ps.last(), a, b, d, e, .30f, .30f, .70f, .30f, .70f, .70f, .30f, .70f, BossMesh.glow(0xFFC060, .55f * glow), BossMesh.glow(0xFF9A38, .32f * glow), 0xF000F0);
        }
        // The flame: a tongue of gold, white at its heart
        float lick = .06f * Mth.sin(time * .41f) + .04f * Mth.sin(time * 1.13f);
        ps.pushPose();
        ps.translate(0, 10.6f, 0);
        ps.scale(1 + lick * .6f, whole * (1 + lick * 1.6f), 1 - lick * .4f);
        Works.turned(c, ps.last(), new float[]{.06f, 0, .46f, .35f, .62f, .85f, .50f, 1.5f, .24f, 2.2f, 0, 2.9f}, 14, 1, 1, 1, BossMesh.glow(0xFF8E2A, .95f * glow), 0xF000F0);
        Works.turned(c, ps.last(), new float[]{.04f, .1f, .28f, .4f, .36f, .8f, .26f, 1.35f, 0, 2.0f}, 12, 1, 1, 1, BossMesh.glow(0xFFF2C8, glow), 0xF000F0);
        ps.popPose();
        halo(ps, buffer, 12.0f, 11.5f, BossMesh.glow(0xFF9C3C, .55f * glow));
        halo(ps, buffer, 12.0f, 5.2f, BossMesh.glow(0xFFD890, .75f * glow));
    }

    /** A glow facing whoever looks, about the point {@code y} up the pose, {@code size} across in its units. */
    private static void halo(PoseStack ps, MultiBufferSource buffer, float y, float size, int argb) {
        var m = ps.last().pose();
        Vector3f at = m.transformPosition(new Vector3f(0, y, 0)), up = m.transformDirection(new Vector3f(0, 1, 0));
        float h = up.length() * size * .5f;
        // The world is drawn about the eye; a screen (the inventory) is looked at along Z
        Vector3f to = at.lengthSquared() < 64 * 64 ? new Vector3f(at).negate() : new Vector3f(0, 0, 1);
        to = to.lengthSquared() < 1.0E-6f ? new Vector3f(0, 0, 1) : to.normalize();
        Vector3f u = BossMesh.across(to).mul(h), v = new Vector3f(to).cross(u);
        at.add(new Vector3f(to).mul(Math.min(h * .4f, .12f)));
        PoseStack flat = new PoseStack();
        BossMesh.quad2(BossMesh.light(buffer, Machines.FLARE), flat.last(), new Vector3f(at).sub(u).sub(v), new Vector3f(at).add(u).sub(v), new Vector3f(at).add(u).add(v), new Vector3f(at).sub(u).add(v),
                0, 0, 1, 0, 1, 1, 0, 1, argb, argb, 0xF000F0);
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
