package com.waylays.arcanes.client.render.steam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.steam.ArmForm;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The arcane prosthesis, built in blocks as the game's own creatures are: an arm of violet and pink enamel with a few thin
 * lines of gold, iron joints, square pink stones at its shoulder and its elbow; and what its hand turns into: a cannon, a
 * street lamp, a pincer, a spring.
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

    private static Piece shoulder, upper, elbow, cog, fore, cuff, palm, bone, tip, collar, barrel, muzzle, heart, post, stump, frame, roof, claw, clawBase, fist, seat, tubeWide, tubeNarrow, coilWide, coilNarrow, shaft;

    /** A piece in sixteenths of a block, two pixels to each. */
    private static Piece built(java.util.function.Consumer<Piece> maker) {
        return Piece.built(2, maker);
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

    /** Mostly violet and pink enamel, dark iron at its joints; gold only in thin lines and round its stones. */
    private static void make() {
        shoulder = built(p -> {
            p.ps.translate(OUT, 0, 0);
            // A square pauldron in two steps, a line of gold under it, two plates out from under each other
            p.slab(Skin.SHELL, 3, -3.2f, -1).slab(Skin.ROSE, 2.2f, -4, -3.2f).slab(Skin.GOLD, .6f, -4.5f, -4);
            p.slab(Skin.GOLD, 3.1f, -1, -.6f).slab(Skin.ROSE, 2.7f, -.6f, .7f).slab(Skin.SHELL, 2.35f, .7f, 1.9f);
            set(p, -3, -2.1f, 0, .8f);
            for (int s = -1; s <= 1; s += 2) {
                p.ps.pushPose();
                p.ps.mulPose(Axis.YP.rotation(s * Mth.HALF_PI));
                p.cube(Skin.ROSE_GEM, -3.3f, -2.6f, -.5f, -2.9f, -1.6f, .5f);
                p.ps.popPose();
            }
        });
        upper = built(p -> {
            p.ps.translate(OUT, 0, 0);
            p.slab(Skin.PANEL, 1.8f, 1.9f, 4.4f);
        });
        elbow = built(p -> {
            p.slab(Skin.IRON, 1.5f, -1.2f, 1.1f);
            set(p, -1.5f, 0, 0, .75f);
            // The guard behind it: a plate, and one that stands up out of it
            p.cube(Skin.SHELL, -1.2f, -1.6f, 1.4f, 1.2f, 1, 2.1f).cube(Skin.ROSE, -.6f, -2.7f, 1.6f, .6f, -1.6f, 2.3f);
        });
        cog = built(p -> p.blockWheel(Skin.DIAL, Skin.IRON, 1.4f, .3f));
        fore = built(p -> {
            p.slab(Skin.GOLD, 1.95f, .8f, 1.15f).slab(Skin.PANEL, 1.85f, 1.15f, 4.4f);
            // Two rams along it
            for (int s = -1; s <= 1; s += 2) {
                p.cube(Skin.IRON, s * 1.2f - .4f, 1.2f, -2.3f, s * 1.2f + .4f, 2.3f, -1.75f).cube(Skin.STEEL, s * 1.2f - .25f, 2.3f, -2.1f, s * 1.2f + .25f, 4.4f, -1.75f);
            }
        });
        cuff = built(p -> {
            p.slab(Skin.SHELL, 2, -.7f, .3f).slab(Skin.GOLD, 2.1f, .3f, .6f);
            setRound(p, 2, -.2f, .35f);
        });
        palm = built(p -> {
            p.cube(Skin.SHELL, -.8f, .5f, -1.5f, .8f, 2.2f, 1.5f).cube(Skin.IRON, -.9f, 2.1f, -1.55f, .9f, 2.6f, 1.55f);
            set(p, -.8f, 1.2f, 0, .4f);
        });
        bone = built(p -> p.cube(Skin.ROSE, -.42f, 0, -.45f, .42f, 1.35f, .45f));
        tip = built(p -> p.cube(Skin.IRON, -.46f, -.1f, -.47f, .46f, .2f, .47f).cube(Skin.SHELL, -.38f, .2f, -.4f, .38f, .9f, .4f).cube(Skin.GOLD, -.38f, .9f, -.4f, .38f, 1.3f, .4f));
        collar = built(p -> {
            p.slab(Skin.IRON, 1.6f, .3f, 1.1f);
            p.ps.translate(0, .7f, 0);
            p.ps.mulPose(Axis.XP.rotation(Mth.HALF_PI));
            p.blockWheel(Skin.DIAL, Skin.IRON, 2.2f, .3f);
        });
        barrel = built(p -> {
            // The chamber: four posts round a stone, then the barrel in its hoops
            for (int k = 0; k < 4; k++) {
                float x = k % 2 == 0 ? 1.25f : -1.25f, z = k < 2 ? 1.25f : -1.25f;
                p.cube(Skin.IRON, x - .3f, 1, z - .3f, x + .3f, 3, z + .3f);
            }
            p.slab(Skin.SHELL, 1.6f, 2.9f, 3.7f).slab(Skin.ROSE, 1.25f, 3.7f, 6.6f).slab(Skin.SHELL, 1.45f, 4.4f, 4.8f).slab(Skin.SHELL, 1.45f, 5.5f, 5.9f);
        });
        muzzle = built(p -> {
            // Square, wider at its mouth, hollow, a line of gold round it
            p.slab(Skin.IRON, 1.5f, 6.4f, 7);
            for (int k = 0; k < 4; k++) {
                p.ps.pushPose();
                p.ps.mulPose(Axis.YP.rotation(k * Mth.HALF_PI));
                p.cube(Skin.SHELL, -2, 6.9f, -2, 1.3f, 8, -1.3f).cube(Skin.GOLD, -2.1f, 8, -2.1f, 1.3f, 8.35f, -1.3f).cube(Skin.ROSE_GEM, -.35f, 7.1f, -2.25f, .35f, 7.8f, -1.9f);
                p.ps.popPose();
            }
        });
        heart = built(p -> p.slab(Skin.ROSE_GEM, .75f, -.75f, .75f));
        post = built(p -> {
            // Its foot in the wrist, a square post in its bands, and the brackets that carry the lantern
            p.slab(Skin.SHELL, 1.7f, .1f, 1).slab(Skin.ROSE, 1.2f, 1, 1.7f).slab(Skin.IRON, .6f, 1.7f, 8.4f);
            for (float y : new float[]{2.2f, 5, 7.6f}) {
                p.slab(Skin.SHELL, .85f, y, y + .5f);
            }
            p.slab(Skin.ROSE, 1.05f, 8.4f, 9.3f).slab(Skin.GOLD, 1.9f, 9.5f, 9.9f).slab(Skin.SHELL, 1.7f, 9.3f, 9.5f);
            for (int k = 0; k < 4; k++) {
                p.ps.pushPose();
                p.ps.mulPose(Axis.YP.rotation(k * Mth.HALF_PI));
                p.cube(Skin.IRON, .6f, 6.7f, -.25f, 1.7f, 7.2f, .25f).cube(Skin.IRON, 1.2f, 7.2f, -.25f, 1.7f, 8.4f, .25f).cube(Skin.IRON, 1, 8.4f, -.25f, 1.5f, 9.3f, .25f);
                p.ps.popPose();
            }
        });
        frame = built(p -> {
            // Four posts at the corners of its seat
            for (int k = 0; k < 4; k++) {
                float x = k % 2 == 0 ? 1.7f : -1.7f, z = k < 2 ? 1.7f : -1.7f;
                p.cube(Skin.IRON, x - .3f, 9.9f, z - .3f, x + .3f, 14, z + .3f);
            }
            p.slab(Skin.COPPER, .55f, 9.9f, 10.5f);
        });
        roof = built(p -> {
            p.slab(Skin.GOLD, 2.5f, 14, 14.35f).slab(Skin.SHELL, 2.4f, 14.35f, 14.9f).slab(Skin.ROSE, 1.9f, 14.9f, 15.6f).slab(Skin.SHELL, 1.25f, 15.6f, 16.3f).slab(Skin.ROSE, .8f, 16.3f, 17).slab(Skin.ROSE_GEM, .45f, 17, 17.9f);
        });
        stump = built(p -> {
            // What is left of the lantern: its posts broken off, each at its own height
            float[] high = {1.2f, 2.6f, .7f, 1.8f};
            for (int k = 0; k < 4; k++) {
                float x = k % 2 == 0 ? 1.7f : -1.7f, z = k < 2 ? 1.7f : -1.7f;
                p.cube(Skin.IRON, x - .3f, 9.9f, z - .3f, x + .3f, 9.9f + high[k], z + .3f);
            }
            p.slab(Skin.COPPER, .55f, 9.9f, 10.5f);
        });
        clawBase = built(p -> p.slab(Skin.SHELL, 1.75f, .2f, 1.1f).slab(Skin.GOLD, 1.85f, 1.1f, 1.4f).slab(Skin.IRON, 1.2f, 1.4f, 1.7f).slab(Skin.ROSE_GEM, .6f, 1.7f, 2.2f));
        claw = built(p -> {
            // One finger of the claw, from its hinge: out, then in, in three straight lengths
            p.cube(Skin.IRON, -.5f, -.5f, -.75f, .5f, .5f, .75f);
            p.bar(Skin.SHELL, .1f, .3f, 1.1f, 2.4f, 1, 1.3f);
            p.cube(Skin.IRON, .6f, 2.05f, -.72f, 1.6f, 2.95f, .72f);
            p.bar(Skin.ROSE, 1, 2.8f, .3f, 4.5f, .85f, 1.1f);
            p.bar(Skin.GOLD, .35f, 4.3f, .2f, 4.65f, .95f, 1.2f).bar(Skin.STEEL, .25f, 4.5f, -.6f, 5.35f, .65f, .8f).bar(Skin.STEEL, -.5f, 5.2f, -1.1f, 5.6f, .42f, .52f);
        });
        seat = built(p -> p.slab(Skin.SHELL, 1.95f, .3f, .9f).slab(Skin.IRON, 1.2f, .9f, 1.4f));
        fist = built(p -> {
            p.slab(Skin.IRON, 1.9f, 0, .5f).slab(Skin.SHELL, 2.4f, .5f, 1.9f).slab(Skin.GOLD, 2.1f, 1.9f, 2.2f).slab(Skin.ROSE, 1.9f, 2.2f, 2.5f).slab(Skin.ROSE_GEM, .65f, 2.5f, 2.9f);
            for (int k = 0; k < 4; k++) {
                float x = k % 2 == 0 ? 1.4f : -1.4f, z = k < 2 ? 1.4f : -1.4f;
                p.cube(Skin.IRON, x - .4f, 2.5f, z - .4f, x + .4f, 3.1f, z + .4f);
            }
        });
        // What runs out on a line: a link of its arm, wide then narrow; a plate of its spring, wide then narrow; its shaft. One unit long up Y
        tubeWide = built(p -> p.slab(Skin.PANEL, 1, 0, 1));
        tubeNarrow = built(p -> p.slab(Skin.IRON, .7f, 0, 1));
        coilWide = built(p -> p.slab(Skin.ROSE, 1.5f, -.25f, .25f));
        coilNarrow = built(p -> p.slab(Skin.IRON, 1.05f, -.25f, .25f));
        shaft = built(p -> p.slab(Skin.STEEL, .4f, 0, 1));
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
            ps.translate(1.7f, 0, 0);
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
            ps.translate(0, 2.9f, 1.75f);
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
                heart.draw(ps, buffer, Metal.lit(.35f + .6f * s.glow), light);
                ps.popPose();
                halo(ps, buffer, 2 - s.reach, 5.5f, BossMesh.glow(Metal.POWER, .15f + .6f * s.glow));
                throat(ps, buffer, 7.1f - s.reach, 1.25f, .3f + .7f * s.glow);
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
                    // Run out link after link
                    links(ps, buffer, s.reach + .3f, .85f, .6f, glow, light);
                }
                ps.translate(0, s.reach, 0);
                claws(ps, buffer, s.closed, glow, light);
            }
            case SPRING -> {
                seat.draw(ps, buffer, glow, light);
                float len = 2.6f + s.reach;
                ps.pushPose();
                ps.translate(0, .8f, 0);
                ps.scale(1, len, 1);
                shaft.draw(ps, buffer, light);
                ps.popPose();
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
    static void runOut(PoseStack ps, MultiBufferSource buffer, float len, float closed, float scale, float glow, int light) {
        if (shoulder == null) {
            make();
        }
        ps.pushPose();
        ps.scale(scale / 16, scale / 16, scale / 16);
        len *= 16 / scale;
        links(ps, buffer, len - 4.3f, .95f, .5f, Metal.lit(glow), light);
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

    /** Links wide and narrow in turn, {@code len} long up Y, {@code r0} to their side where they start and {@code r1} where they end. */
    private static void links(PoseStack ps, MultiBufferSource buffer, float len, float r0, float r1, int glow, int light) {
        int n = Mth.clamp(Math.round(len / 2.2f), 1, 72);
        for (int i = 0; i < n; i++) {
            float a = len * i / n, l = len / n, r = Mth.lerp((i + .5f) / n, r0, r1);
            ps.pushPose();
            ps.translate(0, a, 0);
            ps.scale(r, l * .4f, r);
            tubeNarrow.draw(ps, buffer, glow, light);
            ps.popPose();
            ps.pushPose();
            ps.translate(0, a + l * .4f, 0);
            ps.scale(r, l * .6f, r);
            tubeWide.draw(ps, buffer, glow, light);
            ps.popPose();
        }
    }

    /** The light at the bottom of the barrel. */
    private static void throat(PoseStack ps, MultiBufferSource buffer, float y, float r, float k) {
        // (of four sides, its corners in those of the mouth)
        BossMesh.annulus(BossMesh.light(buffer, BossMesh.GLOW), ps.last(), new Vector3f(0, y, 0), new Vector3f(.707f, 0, .707f), new Vector3f(-.707f, 0, .707f), .01f, r * 1.414f, 4, 1, 0, 0,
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
    private static void hand(PoseStack ps, MultiBufferSource buffer, float closed, float time, int glow, int light) {
        palm.draw(ps, buffer, glow, light);
        for (int f = 0; f < 3; f++) {
            float idle = .05f * Mth.sin(time * .05f + f * 1.3f), curl = Mth.lerp(closed, .18f + .05f * f + idle, 1.5f);
            ps.pushPose();
            ps.translate(0, 2.55f, -1.02f + f * 1.02f);
            finger(ps, buffer, curl, f == 1 ? 1.05f : .95f, glow, light);
            ps.popPose();
        }
        ps.pushPose();
        ps.translate(.35f, 1.1f, -1.45f);
        ps.mulPose(Axis.XP.rotation(-.62f + .35f * closed));
        ps.mulPose(Axis.YP.rotation(.5f + .5f * closed));
        finger(ps, buffer, Mth.lerp(closed, .22f, .9f), .85f, glow, light);
        ps.popPose();
    }

    private static void finger(PoseStack ps, MultiBufferSource buffer, float curl, float len, int glow, int light) {
        for (int i = 0; i < 2; i++) {
            ps.mulPose(Axis.ZP.rotation(-curl * (i == 0 ? .85f : 1.1f)));
            ps.pushPose();
            ps.scale(1, len, 1);
            (i == 1 ? tip : bone).draw(ps, buffer, glow, light);
            ps.popPose();
            ps.translate(0, 1.35f * len, 0);
        }
    }
}
