package com.waylays.arcanes.client.render.steam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.steam.ArmForm;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The arcane prosthesis, built in blocks as the game's own creatures are: an arm of gold, copper and bronze, a little violet
 * enamel in its grooves, and running down them, from the stone at its shoulder to the tips of its fingers, a pink energy
 * that surges as it goes; and what its hand turns into: a cannon, a street lamp, a pincer, a spring.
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

    private static Piece shoulder, upper, elbow, cog, fore, cuff, palm, bone, tip, collar, barrel, muzzle, heart, post, stump, frame, roof, claw, clawBase, fist, seat, tubeWide, tubeNarrow, coilWide, coilNarrow, cell;

    /** A piece in sixteenths of a block, three pixels to each. */
    private static Piece built(java.util.function.Consumer<Piece> maker) {
        return Piece.built(3, maker);
    }

    /** A pink stone in its thin gold setting on the face that looks along {@code -X} at {@code x}, about (y, z), {@code r} to its edge. */
    private static void set(Piece p, float x, float y, float z, float r) {
        p.cube(Skin.GOLD, x - .25f, y - r - .25f, z - r - .25f, x + .1f, y + r + .25f, z + r + .25f);
        p.cube(Skin.ROSE_GEM, x - .6f, y - r, z - r, x - .2f, y + r, z + r);
    }

    /** One on each of the four sides, without a setting. */
    private static void setRound(Piece p, float out, float y, float r) {
        for (int k = 0; k < 4; k++) {
            p.ps.pushPose();
            p.ps.mulPose(Axis.YP.rotation(k * Mth.HALF_PI));
            p.cube(Skin.ROSE_GEM, -out - .3f, y - r, -r, -out + .2f, y + r, r);
            p.ps.popPose();
        }
    }

    /** Four posts at the corners of a limb, from {@code in} to {@code out} from its middle: between them, on each side, a groove. */
    private static void posts(Piece p, Skin skin, float in, float out, float y0, float y1) {
        for (int k = 0; k < 4; k++) {
            float x = k % 2 == 0 ? in : -out, z = k < 2 ? in : -out;
            p.cube(skin, x, y0, z, x + out - in, y1, z + out - in);
        }
    }

    /** Gold, copper and bronze, a little violet enamel at the bottom of its grooves; what runs in them is drawn apart ({@link #flow}). */
    private static void make() {
        shoulder = built(p -> {
            p.ps.translate(OUT, 0, 0);
            // Its body, and on it a cap in two steps
            p.slab(Skin.BRONZE, 2.5f, -3, -.6f).slab(Skin.TRIM, 2.45f, -3.35f, -2.95f).slab(Skin.COPPER, 2, -3.8f, -3.35f).slab(Skin.GOLD, .9f, -4.2f, -3.8f);
            // Three great plates hung from it, flared outwards like a pauldron's: over the arm, before it and behind it
            for (int k = -1; k <= 1; k++) {
                float half = k == 0 ? 2.5f : 2.1f, tall = k == 0 ? 3.7f : 3;
                p.ps.pushPose();
                p.ps.mulPose(Axis.YP.rotation(k * Mth.HALF_PI));
                p.ps.translate(-2.45f, -3.1f, 0);
                p.ps.mulPose(Axis.ZP.rotation(k == 0 ? .21f : .15f));
                p.cube(k == 0 ? Skin.BRONZE : Skin.COPPER, -.55f, 0, -half, 0, tall, half);
                p.cube(Skin.TRIM, -.75f, tall - .05f, -half - .15f, .1f, tall + .4f, half + .15f).cube(Skin.GOLD, -.7f, -.25f, -half - .1f, .1f, .1f, half + .1f);
                if (k == 0) {
                    set(p, -.55f, 1.85f, 0, .85f);
                } else {
                    // A wheel standing out of it, a little stone at its hub
                    p.ps.translate(-.65f, 1.6f, 0);
                    p.ps.mulPose(Axis.YP.rotation(Mth.HALF_PI));
                    p.blockWheel(Skin.GOLD, Skin.GOLD, 1.05f, .22f).cube(Skin.ROSE_GEM, -.35f, -.35f, -.5f, .35f, .35f, .5f);
                }
                p.ps.popPose();
            }
            // What shows under them
            p.slab(Skin.BRONZE, 2.25f, -.6f, .9f).slab(Skin.GOLD, 2.35f, .8f, 1.1f).slab(Skin.SHELL, 2, 1.1f, 1.9f);
        });
        upper = built(p -> {
            p.ps.translate(OUT, 0, 0);
            p.slab(Skin.SHELL, 1.4f, 1.9f, 4.5f);
            posts(p, Skin.BRONZE, .5f, 1.75f, 1.9f, 4.5f);
        });
        elbow = built(p -> {
            // An axle across it, eight-sided, its wheel outside round a stone
            p.cube(Skin.GOLD, -1.55f, -1.2f, -1.2f, 1.55f, 1.2f, 1.2f);
            p.ps.pushPose();
            p.ps.mulPose(Axis.XP.rotation(Mth.PI / 4));
            p.cube(Skin.COPPER, -1.45f, -1.2f, -1.2f, 1.45f, 1.2f, 1.2f);
            p.ps.popPose();
            p.cube(Skin.ROSE_GEM, -2.45f, -.6f, -.6f, -1.5f, .6f, .6f);
            // The guard behind it, leaning away from the arm: a plate, and a point of gold that stands up out of it
            p.ps.translate(0, .9f, 1.5f);
            p.ps.mulPose(Axis.XP.rotation(-.22f));
            p.cube(Skin.BRONZE, -1.2f, -2.4f, 0, 1.2f, 0, .6f).cube(Skin.TRIM, -1.3f, -.2f, -.1f, 1.3f, .15f, .7f).cube(Skin.GOLD, -.7f, -3.2f, .1f, .7f, -2.4f, .65f);
        });
        cog = built(p -> p.blockWheel(Skin.DIAL, Skin.GOLD, 1.75f, .22f));
        fore = built(p -> {
            // Two storeys: broad by the elbow, slimmer to the wrist
            p.slab(Skin.TRIM, 2.15f, .85f, 1.2f).slab(Skin.SHELL, 1.55f, 1.2f, 3.1f).slab(Skin.SHELL, 1.35f, 3.1f, 4.45f);
            posts(p, Skin.COPPER, .5f, 2, 1.2f, 3.1f);
            posts(p, Skin.BRONZE, .5f, 1.7f, 3.1f, 4.45f);
            for (int s = -1; s <= 1; s += 2) {
                // Two pipes behind it, held by a clamp
                p.cube(Skin.COPPER, s * 1.1f - .28f, .4f, 1.9f, s * 1.1f + .28f, 4.5f, 2.4f);
            }
            p.cube(Skin.GOLD, -1.55f, 3.5f, 1.65f, 1.55f, 3.85f, 2.5f);
        });
        cuff = built(p -> {
            p.slab(Skin.COPPER, 1.9f, -.7f, .2f).slab(Skin.TRIM, 2.1f, .2f, .6f);
            setRound(p, 1.9f, -.25f, .28f);
        });
        palm = built(p -> {
            p.cube(Skin.BRONZE, -.75f, .5f, -1.45f, .75f, 2.2f, 1.45f).cube(Skin.TRIM, -.9f, 2.1f, -1.6f, .9f, 2.55f, 1.6f);
            // A plate on the back of the hand, a stone in it
            p.cube(Skin.GOLD, -1, .6f, -1.15f, -.7f, 2, 1.15f).cube(Skin.ROSE_GEM, -1.3f, .85f, -.45f, -.9f, 1.75f, .45f);
        });
        bone = built(p -> p.cube(Skin.COPPER, -.42f, 0, -.44f, .42f, 1.35f, .44f));
        tip = built(p -> p.cube(Skin.GOLD, -.48f, -.12f, -.48f, .48f, .25f, .48f).cube(Skin.BRONZE, -.37f, .25f, -.39f, .37f, 1.05f, .39f).cube(Skin.GOLD, -.26f, 1.05f, -.28f, .26f, 1.4f, .28f));
        collar = built(p -> {
            p.slab(Skin.BRONZE, 1.6f, .3f, 1.1f);
            p.ps.translate(0, .7f, 0);
            p.ps.mulPose(Axis.XP.rotation(Mth.HALF_PI));
            p.blockWheel(Skin.DIAL, Skin.GOLD, 2.2f, .3f);
        });
        barrel = built(p -> {
            // The chamber: four posts round a stone, then the barrel in its hoops
            posts(p, Skin.GOLD, .95f, 1.55f, 1, 3);
            p.slab(Skin.BRONZE, 1.5f, 2.9f, 3.4f).slab(Skin.TRIM, 1.65f, 3.3f, 3.65f).slab(Skin.SHELL, 1.05f, 3.6f, 6.5f);
            posts(p, Skin.COPPER, .45f, 1.35f, 3.6f, 6.5f);
            p.slab(Skin.TRIM, 1.5f, 4.9f, 5.25f);
        });
        muzzle = built(p -> {
            // Square, wider at its mouth, hollow, a line of gold round it
            p.slab(Skin.TRIM, 1.6f, 6.4f, 6.8f).slab(Skin.IRON, 1.5f, 6.8f, 7);
            for (int k = 0; k < 4; k++) {
                p.ps.pushPose();
                p.ps.mulPose(Axis.YP.rotation(k * Mth.HALF_PI));
                p.cube(Skin.BRONZE, -2, 6.9f, -2, 1.3f, 8, -1.3f).cube(Skin.TRIM, -2.15f, 8, -2.15f, 1.25f, 8.4f, -1.25f).cube(Skin.ROSE_GEM, -.35f, 7.1f, -2.25f, .35f, 7.8f, -1.9f);
                p.ps.popPose();
            }
        });
        heart = built(p -> p.slab(Skin.ROSE_GEM, .75f, -.75f, .75f));
        post = built(p -> {
            // Its foot in the wrist, a square post in its bands, and the brackets that carry the lantern
            p.slab(Skin.BRONZE, 1.65f, .1f, .8f).slab(Skin.TRIM, 1.75f, .75f, 1.1f).slab(Skin.COPPER, 1.15f, 1.1f, 1.7f).slab(Skin.SHELL, .45f, 1.7f, 8.4f);
            posts(p, Skin.BRONZE, .2f, .65f, 1.7f, 8.4f);
            for (float y : new float[]{2.2f, 5, 7.6f}) {
                p.slab(Skin.TRIM, .85f, y, y + .45f);
            }
            p.slab(Skin.COPPER, 1.05f, 8.4f, 9.3f).slab(Skin.BRONZE, 1.75f, 9.3f, 9.6f).slab(Skin.TRIM, 1.95f, 9.55f, 9.9f);
            for (int k = 0; k < 4; k++) {
                p.ps.pushPose();
                p.ps.mulPose(Axis.YP.rotation(k * Mth.HALF_PI));
                p.cube(Skin.GOLD, .6f, 6.7f, -.25f, 1.7f, 7.2f, .25f).cube(Skin.GOLD, 1.2f, 7.2f, -.25f, 1.7f, 8.4f, .25f).cube(Skin.GOLD, 1, 8.4f, -.25f, 1.5f, 9.3f, .25f);
                p.ps.popPose();
            }
        });
        frame = built(p -> {
            // Four posts at the corners of its seat
            posts(p, Skin.GOLD, 1.4f, 2, 9.9f, 14);
            p.slab(Skin.COPPER, .55f, 9.9f, 10.5f);
        });
        roof = built(p -> {
            p.slab(Skin.TRIM, 2.55f, 14, 14.4f).slab(Skin.BRONZE, 2.35f, 14.4f, 14.9f).slab(Skin.COPPER, 1.9f, 14.9f, 15.6f).slab(Skin.SHELL, 1.25f, 15.6f, 16.2f).slab(Skin.GOLD, .85f, 16.2f, 17).slab(Skin.ROSE_GEM, .45f, 17, 17.9f);
        });
        stump = built(p -> {
            // What is left of the lantern: its posts broken off, each at its own height
            float[] high = {1.2f, 2.6f, .7f, 1.8f};
            for (int k = 0; k < 4; k++) {
                float x = k % 2 == 0 ? 1.7f : -1.7f, z = k < 2 ? 1.7f : -1.7f;
                p.cube(Skin.GOLD, x - .3f, 9.9f, z - .3f, x + .3f, 9.9f + high[k], z + .3f);
            }
            p.slab(Skin.COPPER, .55f, 9.9f, 10.5f);
        });
        clawBase = built(p -> p.slab(Skin.BRONZE, 1.7f, .2f, 1.05f).slab(Skin.TRIM, 1.85f, 1.05f, 1.4f).slab(Skin.COPPER, 1.2f, 1.4f, 1.7f).slab(Skin.ROSE_GEM, .6f, 1.7f, 2.2f));
        claw = built(p -> {
            // One finger of the claw, from its hinge: out, then in, in three straight lengths
            p.cube(Skin.GOLD, -.5f, -.5f, -.75f, .5f, .5f, .75f);
            p.bar(Skin.COPPER, .1f, .3f, 1.1f, 2.4f, 1, 1.3f);
            p.cube(Skin.GOLD, .6f, 2.05f, -.72f, 1.6f, 2.95f, .72f);
            p.bar(Skin.BRONZE, 1, 2.8f, .3f, 4.5f, .85f, 1.1f);
            p.bar(Skin.GOLD, .35f, 4.3f, -.6f, 5.35f, .7f, .85f).bar(Skin.STEEL, -.5f, 5.2f, -1.1f, 5.6f, .42f, .52f);
        });
        seat = built(p -> p.slab(Skin.BRONZE, 1.85f, .2f, .65f).slab(Skin.TRIM, 2, .6f, .95f).slab(Skin.COPPER, 1.2f, .95f, 1.4f));
        fist = built(p -> {
            p.slab(Skin.COPPER, 1.8f, 0, .5f).slab(Skin.TRIM, 2.45f, .4f, .75f).slab(Skin.BRONZE, 2.35f, .75f, 1.75f).slab(Skin.TRIM, 2.45f, 1.7f, 2.05f).slab(Skin.COPPER, 1.9f, 2.2f, 2.5f).slab(Skin.ROSE_GEM, .65f, 2.5f, 2.9f);
            for (int k = 0; k < 4; k++) {
                float x = k % 2 == 0 ? 1.4f : -1.4f, z = k < 2 ? 1.4f : -1.4f;
                p.cube(Skin.GOLD, x - .4f, 2.5f, z - .4f, x + .4f, 3.1f, z + .4f);
            }
        });
        // What runs out on a line: a link of its arm; a plate of its spring, wide then narrow. One unit long up Y. And a cell of its energy
        tubeWide = built(p -> p.slab(Skin.COPPER, 1, 0, 1));
        tubeNarrow = built(p -> p.slab(Skin.GOLD, 1.12f, 0, 1));
        coilWide = built(p -> p.slab(Skin.GOLD, 1.5f, -.25f, .25f));
        coilNarrow = built(p -> p.slab(Skin.COPPER, 1.05f, -.25f, .25f));
        cell = built(p -> p.cube(Skin.ENERGY, 0, 0, 0, 1, 1, 1));
    }

    // ---------------------------------------------------------------- what runs through it

    /** The pink of its energy, dim and at its brightest. */
    private static final int ENERGY = 0xD23A96, SURGE = 0xFFE6F6;
    /** The same, as light in the air. */
    private static final int ENERGY_LIGHT = 0xFF62C4;

    /** How bright its energy is at {@code along} (from the shoulder, down the arm): surges run to the hand, quicker and brighter as it works. */
    private static int surge(Stance s, float along) {
        float wave = .5f + .5f * Mth.cos(along * .62f - s.time * .30f), k = wave * wave * wave * wave;
        k = Mth.clamp(k * (.75f + .25f * s.glow) + .55f * Math.max(0, s.glow - .2f), 0, 1);
        float on = Mth.clamp(s.made * 6 - 5, 0, 1);
        int r = (int) (Mth.lerp(k, ENERGY >> 16 & 255, SURGE >> 16 & 255) * on), g = (int) (Mth.lerp(k, ENERGY >> 8 & 255, SURGE >> 8 & 255) * on), b = (int) (Mth.lerp(k, ENERGY & 255, SURGE & 255) * on);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** A line of it from (x0, y0, z0) to (x1, y1, z1), in cells down Y; {@code start}: how far down the arm its 0 is. */
    private static void flow(PoseStack ps, MultiBufferSource buffer, Stance s, float start, float x0, float y0, float z0, float x1, float y1, float z1) {
        if (s.made < .84f) {
            return;
        }
        int n = Math.max(1, Math.round((y1 - y0) / .55f));
        float h = (y1 - y0) / n;
        for (int i = 0; i < n; i++) {
            ps.pushPose();
            ps.translate(x0, y0 + i * h, z0);
            ps.scale(x1 - x0, h, z1 - z0);
            cell.drawIn(ps, buffer, surge(s, start + y0 + (i + .5f) * h));
            ps.popPose();
        }
    }

    /** Down the middle of each of the four sides, {@code out} from the middle, {@code w} wide. */
    private static void flowRound(PoseStack ps, MultiBufferSource buffer, Stance s, float start, float out, float w, float y0, float y1) {
        for (int k = 0; k < 4; k++) {
            ps.pushPose();
            ps.mulPose(Axis.YP.rotation(k * Mth.HALF_PI));
            flow(ps, buffer, s, start, -w / 2, y0, -out, w / 2, y1, -out + .3f);
            ps.popPose();
        }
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
        ps.translate(OUT, 0, 0);
        // On the plate over the arm, two lines on either side of its stone; then down its grooves
        ps.pushPose();
        ps.translate(-2.45f, -3.1f, 0);
        ps.mulPose(Axis.ZP.rotation(.21f));
        flow(ps, buffer, s, 1, -.62f, .4f, -1.95f, -.4f, 3.4f, -1.65f);
        flow(ps, buffer, s, 1, -.62f, .4f, 1.65f, -.4f, 3.4f, 1.95f);
        ps.popPose();
        flowRound(ps, buffer, s, 4, 2.06f, .5f, 1.1f, 1.9f);
        flowRound(ps, buffer, s, 4, 1.58f, .5f, 1.95f, 4.5f);
        ps.translate(0, ELBOW, 0);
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
            ps.translate(-1.75f, 0, 0);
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
            ps.translate(0, 2.1f, 1.95f);
            ps.scale(.42f * k, .42f * k, .42f * k);
            ps.mulPose(Axis.YP.rotation(Mth.HALF_PI));
            ps.mulPose(Axis.ZP.rotation(-s.time * .09f - s.turn * 9));
            cog.draw(ps, buffer, light);
            ps.popPose();
        }
        flowRound(ps, buffer, s, 4 + ELBOW, 1.76f, .6f, 1.2f, 3.1f);
        flowRound(ps, buffer, s, 4 + ELBOW, 1.5f, .5f, 3.1f, 4.45f);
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
            case HAND -> hand(ps, buffer, s, glow, light);
            case CANNON -> {
                collar.draw(ps, buffer, light);
                ps.pushPose();
                ps.translate(0, -s.reach, 0);
                barrel.draw(ps, buffer, glow, light);
                muzzle.draw(ps, buffer, glow, light);
                flowRound(ps, buffer, s, 14.6f, 1.12f, .5f, 3.65f, 6.4f);
                // The stone in its chamber, and the light down its throat
                ps.translate(0, 2, 0);
                ps.mulPose(Axis.YP.rotation(s.time * .12f));
                heart.draw(ps, buffer, Metal.lit(.35f + .6f * s.glow), light);
                ps.popPose();
                halo(ps, buffer, 2 - s.reach, 5.5f, BossMesh.glow(ENERGY_LIGHT, .15f + .6f * s.glow));
                throat(ps, buffer, 7.1f - s.reach, 1.25f, .3f + .7f * s.glow);
            }
            case LAMP -> {
                post.draw(ps, buffer, light);
                flowRound(ps, buffer, s, 14.6f, .52f, .4f, 1.75f, 8.4f);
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
                    // Run out link after link
                    links(ps, buffer, s.reach + .3f, .85f, .6f, s.time, s.glow, light);
                }
                ps.translate(0, s.reach, 0);
                claws(ps, buffer, s, s.closed, glow, light);
            }
            case SPRING -> {
                seat.draw(ps, buffer, glow, light);
                float len = 2.6f + s.reach;
                // Its shaft is that same energy, bare between its plates
                flow(ps, buffer, s, 14.6f, -.45f, .8f, -.45f, .45f, .8f + len, .45f);
                // Its plates, wide and narrow in turn, spread as it runs out
                int n = 9;
                for (int i = 0; i < n; i++) {
                    ps.pushPose();
                    ps.translate(0, 1.1f + (len - .5f) * i / (n - 1), 0);
                    (i % 2 == 0 ? coilNarrow : coilWide).draw(ps, buffer, light);
                    ps.popPose();
                }
                ps.translate(0, .8f + len, 0);
                fist.draw(ps, buffer, glow, light);
            }
        }
    }

    /** The claw at the end of its tubes, {@code len} blocks up Y from where they come out. */
    static void runOut(PoseStack ps, MultiBufferSource buffer, float len, float closed, float scale, float glow, float time, int light) {
        if (shoulder == null) {
            make();
        }
        ps.pushPose();
        ps.scale(scale / 16, scale / 16, scale / 16);
        len *= 16 / scale;
        links(ps, buffer, len - 4.3f, .95f, .5f, time, glow, light);
        ps.translate(0, len - 4.5f, 0);
        claws(ps, buffer, new Stance(ArmForm.PINCER, ArmForm.PINCER, 1, 1, 0, closed, 0, glow, time), closed, Metal.lit(glow), light);
        ps.popPose();
    }

    private static void claws(PoseStack ps, MultiBufferSource buffer, Stance s, float closed, int glow, int light) {
        clawBase.draw(ps, buffer, glow, light);
        for (int i = 0; i < 3; i++) {
            ps.pushPose();
            ps.mulPose(Axis.YP.rotation(i * Mth.TWO_PI / 3));
            ps.translate(1.35f, 1.2f, 0);
            ps.mulPose(Axis.ZP.rotation(-.62f * (1 - closed) + .12f * closed));
            claw.draw(ps, buffer, glow, light);
            // Along the back of its two first lengths
            along(ps, buffer, s, 16, .1f, .3f, 1.1f, 2.1f, .5f);
            along(ps, buffer, s, 18.6f, 1, 2.95f, .3f, 4.4f, .43f);
            ps.popPose();
        }
    }

    /** A thread of it on a bar from (ax, ay) to (bx, by), {@code out} from the bar's middle, on its outer face. */
    private static void along(PoseStack ps, MultiBufferSource buffer, Stance s, float start, float ax, float ay, float bx, float by, float out) {
        float dx = bx - ax, dy = by - ay;
        ps.pushPose();
        ps.translate(ax, ay, 0);
        ps.mulPose(Axis.ZP.rotation((float) -Math.atan2(dx, dy)));
        flow(ps, buffer, s, start, out - .2f, .1f, -.17f, out + .06f, Mth.sqrt(dx * dx + dy * dy), .17f);
        ps.popPose();
    }

    /** Links of copper on necks of its energy, {@code len} long up Y, {@code r0} to their side where they start and {@code r1} where they end. */
    private static void links(PoseStack ps, MultiBufferSource buffer, float len, float r0, float r1, float time, float glow, int light) {
        Stance s = new Stance(ArmForm.PINCER, ArmForm.PINCER, 1, 1, 0, 0, 0, glow, time);
        int n = Mth.clamp(Math.round(len / 2.2f), 1, 72);
        for (int i = 0; i < n; i++) {
            float a = len * i / n, l = len / n, r = Mth.lerp((i + .5f) / n, r0, r1);
            ps.pushPose();
            ps.translate(-r * .55f, a, -r * .55f);
            ps.scale(r * 1.1f, l * .4f, r * 1.1f);
            cell.drawIn(ps, buffer, surge(s, 16 + a * .5f));
            ps.popPose();
            ps.pushPose();
            ps.translate(0, a + l * .3f, 0);
            ps.scale(r, l * .7f, r);
            (i % 3 == 1 ? tubeNarrow : tubeWide).draw(ps, buffer, light);
            ps.popPose();
        }
    }

    /** The light at the bottom of the barrel. */
    private static void throat(PoseStack ps, MultiBufferSource buffer, float y, float r, float k) {
        // (of four sides, its corners in those of the mouth)
        BossMesh.annulus(BossMesh.light(buffer, BossMesh.GLOW), ps.last(), new Vector3f(0, y, 0), new Vector3f(.707f, 0, .707f), new Vector3f(-.707f, 0, .707f), .01f, r * 1.414f, 4, 1, 0, 0,
                BossMesh.glow(SURGE, k), BossMesh.glow(ENERGY_LIGHT, k * .8f), 0xF000F0, true);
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
        for (int k = 0; k < 4; k++) {
            float a0 = (k + .5f) * Mth.HALF_PI, a1 = a0 + Mth.HALF_PI, r = 1.7f * 1.414f;
            Vector3f a = new Vector3f(Mth.cos(a0) * r, 9.95f, Mth.sin(a0) * r), b = new Vector3f(Mth.cos(a1) * r, 9.95f, Mth.sin(a1) * r), d = new Vector3f(b.x, 14, b.z), e = new Vector3f(a.x, 14, a.z);
            BossMesh.quad2(c, ps.last(), a, b, d, e, .30f, .30f, .70f, .30f, .70f, .70f, .30f, .70f, BossMesh.glow(0xFFC060, .55f * glow), BossMesh.glow(0xFF9A38, .32f * glow), 0xF000F0);
        }
        // The flame: a tongue of gold, white at its heart
        float lick = .06f * Mth.sin(time * .41f) + .04f * Mth.sin(time * 1.13f);
        ps.pushPose();
        ps.translate(0, 10.6f, 0);
        ps.scale(1 + lick * .6f, whole * (1 + lick * 1.6f), 1 - lick * .4f);
        Works.turned(c, ps.last(), new float[]{.06f, 0, .46f, .35f, .62f, .85f, .50f, 1.5f, .24f, 2.2f, 0, 2.9f}, 4, 1, 1, 1, BossMesh.glow(0xFF8E2A, .95f * glow), 0xF000F0);
        Works.turned(c, ps.last(), new float[]{.04f, .1f, .28f, .4f, .36f, .8f, .26f, 1.35f, 0, 2.0f}, 4, 1, 1, 1, BossMesh.glow(0xFFF2C8, glow), 0xF000F0);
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

    /** Three square fingers and a thumb, {@code closed} (0 open and at ease, 1 a fist), each a little behind the one before it. */
    private static void hand(PoseStack ps, MultiBufferSource buffer, Stance s, int glow, int light) {
        float closed = s.closed, time = s.time;
        palm.draw(ps, buffer, glow, light);
        for (int f = 0; f < 3; f++) {
            float idle = .05f * Mth.sin(time * .05f + f * 1.3f), curl = Mth.lerp(closed, .18f + .05f * f + idle, 1.5f);
            ps.pushPose();
            ps.translate(0, 2.55f, -1.02f + f * 1.02f);
            finger(ps, buffer, s, curl, f == 1 ? 1.05f : .95f, glow, light);
            ps.popPose();
        }
        ps.pushPose();
        ps.translate(.35f, 1.1f, -1.45f);
        ps.mulPose(Axis.XP.rotation(-.62f + .35f * closed));
        ps.mulPose(Axis.YP.rotation(.5f + .5f * closed));
        finger(ps, buffer, s, Mth.lerp(closed, .22f, .9f), .85f, glow, light);
        ps.popPose();
    }

    private static void finger(PoseStack ps, MultiBufferSource buffer, Stance s, float curl, float len, int glow, int light) {
        for (int i = 0; i < 2; i++) {
            ps.mulPose(Axis.ZP.rotation(-curl * (i == 0 ? .85f : 1.1f)));
            ps.pushPose();
            ps.scale(1, len, 1);
            (i == 1 ? tip : bone).draw(ps, buffer, glow, light);
            // A thread of it along the back of each finger
            flow(ps, buffer, s, 18 + i * 1.35f, i == 0 ? -.47f : -.43f, i == 0 ? .05f : .3f, -.13f, -.2f, i == 0 ? 1.25f : 1.1f, .13f);
            ps.popPose();
            ps.translate(0, 1.35f * len, 0);
        }
    }
}
