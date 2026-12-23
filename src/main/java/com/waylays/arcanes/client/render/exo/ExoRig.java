package com.waylays.arcanes.client.render.exo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.steam.Metal;
import com.waylays.arcanes.client.render.steam.Piece;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.function.Consumer;

/**
 * The Arachnid Exoskeleton: a girdle round the hips, a carapace behind it with a red slit in it, and six long legs, each of four parts
 * (hip, thigh, shin, talon) with its own hinges, pistons and cables; under the girdle, once they are out, the thorax that takes the
 * place of its bearer's legs. An original design. Each leg is told where its tip is and works out the rest; folded, its parts lie
 * one along the other behind the back.
 */
public final class ExoRig {
    public static final int LEGS = 6;
    /** Where the girdle is: how far up from the feet (blocks, on a player of the usual height). */
    public static final float UP = .80f;
    private static final float COXA = .30f, FEMUR = 1.35f, TIBIA = 1.45f, TARSUS = .85f;
    private static final int FULL = 0xF000F0, RED = 0xFF3A2C;

    /** A leg: where its tip is, the way out of what it stands on, how far it is unfolded (0 to 1). */
    public record Leg(Vector3f foot, Vector3f normal, float open) {}

    /** The pack's place and the way its bearer stands. */
    public record Frame(Vector3f at, Vector3f right, Vector3f up, Vector3f ahead) {
        Vector3f to(float x, float y, float z) {
            return way(x, y, z).add(at);
        }

        Vector3f way(float x, float y, float z) {
            return new Vector3f(right).mul(x).add(new Vector3f(up).mul(y)).add(new Vector3f(ahead).mul(z));
        }
    }

    private static final Metal HULL = metal("plate", 0xFF4A4F5B), DEEP = metal("plate", 0xFF20232A), STEEL = metal("plate", 0xFFA6ADBA), CABLE = metal("cable", 0xFFFFFFFF), LIGHT = metal("light", 0xFFFFFFFF);
    private static final float[] CUT = {.5f, -1, 1, -.45f, 1, .45f, .5f, 1, -.5f, 1, -1, .45f, -1, -.45f, -.5f, -1}, BLADE = {0, 1, .62f, .25f, .5f, -.55f, 0, -1, -.5f, -.55f, -.62f, .25f};
    /** The hips, right then left of each pair, from the front one back (blocks: aside, up, ahead). */
    private static final float[][] HIPS = {{.27f, -.04f, .17f}, {.36f, -.05f, -.03f}, {.27f, -.02f, -.24f}};

    /** A part in full, and as it is drawn from afar; its lights. */
    private record Part(Piece near, Piece far, Piece light) {
        static Part of(Maker maker, Consumer<Piece> light) {
            return new Part(Piece.of(p -> maker.make(p, true)), Piece.of(p -> maker.make(p, false)), Piece.of(light));
        }
    }

    private interface Maker {
        void make(Piece p, boolean fine);
    }

    private static final Part GIRDLE = Part.of(ExoRig::girdle, ExoRig::girdleLight), THORAX = Part.of(ExoRig::thorax, ExoRig::thoraxLight), HIP = Part.of(ExoRig::hip, p -> {}), THIGH = Part.of(ExoRig::thigh, ExoRig::thighLight), SHIN = Part.of(ExoRig::shin, ExoRig::shinLight),
            TALON = Part.of(ExoRig::talon, ExoRig::talonLight);

    private ExoRig() {}

    private static Metal metal(String name, int tint) {
        return new Metal(ArcanesOublies.id("textures/entity/exo/" + name + ".png"), tint);
    }

    // ---------------------------------------------------------------- what it is made of (pixels; a leg's parts run along Y, their back to Z)

    private static Vector3f px(float x, float y, float z) {
        return new Vector3f(x, y, z).div(16);
    }

    private static float[] on(float s, float... pts) {
        float[] out = pts.clone();
        for (int i = 0; i < out.length; i += 3) {
            out[i] *= s;
        }
        return out;
    }

    private static void line(Piece p, Metal m, int sides, float r, float... pts) {
        Vector3f[] at = new Vector3f[pts.length / 3];
        float[] w = new float[at.length];
        for (int i = 0; i < at.length; i++) {
            at[i] = px(pts[3 * i], pts[3 * i + 1], pts[3 * i + 2]);
            w[i] = r / 16;
        }
        p.wire(m, sides, 1, new Vector3f(.01f, .02f, 1).normalize(), w, at);
    }

    private static void piston(Piece p, float ax, float ay, float az, float bx, float by, float bz, float r) {
        float mx = Mth.lerp(.52f, ax, bx) / 16, my = Mth.lerp(.52f, ay, by) / 16, mz = Mth.lerp(.52f, az, bz) / 16;
        p.rod(DEEP, ax / 16, ay / 16, az / 16, mx, my, mz, r / 16, r / 16);
        p.rod(STEEL, mx, my, mz, bx / 16, by / 16, bz / 16, r * .52f / 16, r * .52f / 16);
        p.ball(HULL, ax / 16, ay / 16, az / 16, r * 1.4f / 16);
        p.ball(HULL, bx / 16, by / 16, bz / 16, r * 1.25f / 16);
    }

    /** A joint: a drum across the leg, its two faces bolted on, a hub in each. */
    private static void drum(Piece p, float y, float r, float w, boolean fine) {
        p.ps.pushPose();
        p.ps.translate(0, y / 16, 0);
        p.ps.mulPose(new Quaternionf().rotationZ(Mth.HALF_PI));
        float R = r / 16, W = w / 16;
        p.turned(HULL, fine ? 22 : 10, 5, R * .5f, -W, R * .92f, -W, R, -W * .86f, R, -W * .45f, R * .84f, -W * .36f, R * .84f, W * .36f, R, W * .45f, R, W * .86f, R * .92f, W, R * .5f, W);
        for (int s = -1; s <= 1; s += 2) {
            p.turned(DEEP, fine ? 16 : 8, 1, R * .56f, s * W, R * .5f, s * W * 1.12f, R * .3f, s * W * 1.12f);
        }
        p.ps.popPose();
    }

    private static void hub(Piece p, float y, float r, float w) {
        p.ps.pushPose();
        p.ps.translate(0, y / 16, 0);
        p.ps.mulPose(new Quaternionf().rotationZ(Mth.HALF_PI));
        for (int s = -1; s <= 1; s += 2) {
            p.turned(LIGHT, 14, 1, r * .32f / 16, s * w * 1.10f / 16, .01f / 16, s * w * 1.16f / 16);
        }
        p.ps.popPose();
    }

    private static void hip(Piece p, boolean fine) {
        p.sleeve(HULL, CUT, -.4f, 1.3f, 1.3f, 0, 1.0f, 1.75f, 1.75f, 0, 3.4f, 1.45f, 1.5f, 0, 4.8f, 1.0f, 1.1f, 0);
        if (fine) {
            p.sleeve(DEEP, CUT, 1.7f, 1.92f, 1.92f, 0, 2.3f, 1.92f, 1.92f, 0);
        }
    }

    private static void thigh(Piece p, boolean fine) {
        p.sleeve(DEEP, CUT, .5f, .95f, 1.0f, 0, 4, 1.25f, 1.3f, 0, 12, 1.05f, 1.15f, 0, 21, .8f, .85f, 0);
        drum(p, 0, 1.85f, 1.65f, fine);
        drum(p, 21.6f, 1.6f, 1.5f, fine);
        for (int k = -1; k <= 1; k += 2) {
            // The carapace: a long roof of two sheets, a shorter one from under it
            p.shard(HULL, .4f, .3f, .35f, k * .75f, 0, 1, on(k, 0, 2.0f, 2.6f, 1.6f, 1.5f, 1.7f, 2.7f, 5.2f, .7f, 2.45f, 10.8f, .6f, 1.35f, 14.4f, 1.5f, 0, 15.6f, 2.5f));
            p.shard(DEEP, .35f, .25f, .25f, k * .75f, 0, 1, on(k, 0, 14.0f, 2.0f, 1.35f, 13.4f, 1.2f, 1.85f, 16.4f, .6f, 1.2f, 19.6f, .9f, 0, 21.2f, 1.7f));
            piston(p, k * .62f, 2.6f, -1.55f, k * .55f, 18.6f, -1.25f, .36f);
            if (fine) {
                // Flanks, bolts, cables that hang
                p.shard(HULL, .22f, .16f, .1f, k, 0, -.3f, on(k, 1.25f, 5.0f, -.9f, 1.35f, 5.4f, .4f, 1.2f, 11.8f, .3f, 1.05f, 12.4f, -.8f));
                line(p, CABLE, 6, .19f, k * 1.25f, 1.6f, -1.0f, k * 1.9f, 6.0f, -2.2f, k * 1.7f, 11.5f, -2.5f, k * 1.05f, 19.4f, -1.1f);
                p.ball(STEEL, k * 2.25f / 16, 5.8f / 16, 1.45f / 16, .17f / 16);
                p.ball(STEEL, k * 2.05f / 16, 10.4f / 16, 1.35f / 16, .17f / 16);
            }
        }
        // Fins along its back
        for (int i = 0; i < 3; i++) {
            float y = 3.6f + 3.5f * i, h = 1.5f - .25f * i;
            p.shard(STEEL, .16f, .10f, 0, 1, 0, 0, 0, y, 2.7f, 0, y + 2.3f, 2.9f + h, 0, y + 2.9f, 2.7f);
        }
    }

    private static void thighLight(Piece p) {
        hub(p, 21.6f, 1.6f, 1.5f);
        hub(p, 0, 1.85f, 1.65f);
        for (int k = -1; k <= 1; k += 2) {
            line(p, LIGHT, 5, .11f, k * 1.05f, 15.0f, 1.85f, k * 1.35f, 17.0f, 1.35f, k * .95f, 19.2f, 1.45f);
        }
    }

    private static void shin(Piece p, boolean fine) {
        p.sleeve(DEEP, CUT, .6f, .8f, .85f, 0, 3.5f, 1.05f, 1.15f, 0, 14, .8f, .9f, 0, 22.6f, .62f, .65f, 0);
        drum(p, 23.2f, 1.25f, 1.2f, fine);
        for (int k = -1; k <= 1; k += 2) {
            p.shard(HULL, .38f, .28f, .3f, k * .8f, 0, 1, on(k, 0, 1.6f, 2.5f, 1.5f, 1.0f, 1.4f, 2.35f, 4.6f, .4f, 1.75f, 12.6f, .3f, .75f, 17.0f, .9f, 0, 18.4f, 1.6f));
            p.shard(DEEP, .3f, .2f, .15f, k * .6f, 0, -1, on(k, .1f, 3.6f, -1.6f, 1.3f, 5.0f, -.8f, 1.0f, 13.0f, -.7f, .1f, 15.6f, -1.2f));
            if (fine) {
                piston(p, k * 1.2f, 1.6f, -.9f, k * .95f, 20.4f, -.65f, .26f);
                line(p, CABLE, 6, .16f, k * .7f, .8f, -1.3f, k * 1.35f, 5.5f, -2.0f, k * 1.05f, 13.0f, -1.7f, k * .5f, 21.4f, -.9f);
                p.ball(STEEL, k * 1.95f / 16, 5.0f / 16, 1.1f / 16, .16f / 16);
            }
        }
        // Its collar, and the barbs over it
        p.sleeve(HULL, CUT, 19.6f, 1.05f, 1.1f, 0, 20.6f, 1.4f, 1.45f, 0, 21.8f, 1.15f, 1.2f, 0);
        p.shard(STEEL, .24f, .14f, 0, 1, 0, 0, 0, 14.6f, 1.6f, 0, 18.8f, 3.3f, 0, 18.2f, 1.3f);
        if (fine) {
            p.shard(STEEL, .20f, .12f, 0, 1, 0, 0, 0, 10.4f, 1.9f, 0, 13.6f, 3.0f, 0, 13.4f, 1.6f);
            p.shard(STEEL, .20f, .12f, 0, 1, 0, 0, 0, 19.8f, 1.3f, 0, 22.6f, 2.5f, 0, 21.8f, 1.1f);
        }
    }

    private static void shinLight(Piece p) {
        hub(p, 23.2f, 1.25f, 1.2f);
        for (int k = -1; k <= 1; k += 2) {
            line(p, LIGHT, 5, .10f, k * 1.55f, 7.4f, 1.25f, k * 1.35f, 11.6f, 1.05f);
        }
    }

    private static void talon(Piece p, boolean fine) {
        // The talon: a blade that hooks in
        p.sleeve(STEEL, BLADE, .2f, .8f, 1.1f, 0, 2.6f, .95f, 1.45f, .25f, 6.4f, .7f, 1.15f, .3f, 10.2f, .4f, .7f, -.1f, 13.3f, .06f, .10f, -.7f);
        for (int k = -1; k <= 1; k += 2) {
            p.shard(HULL, .32f, .22f, .2f, k * .8f, 0, 1, on(k, 0, -.6f, 1.6f, 1.3f, .2f, .8f, 1.35f, 3.4f, .5f, 0, 6.4f, 1.6f));
            // A finger on either side of it
            p.pipe(DEEP, .8f, new Vector3f(0, 0, 1), new float[]{.45f / 16, .58f / 16, .42f / 16, .30f / 16}, px(k * .7f, 1.0f, -.4f), px(k * 1.75f, 2.6f, -.8f), px(k * 2.35f, 4.8f, -.7f), px(k * 2.25f, 6.0f, -.6f));
            p.pipe(STEEL, .7f, new Vector3f(0, 0, 1), new float[]{.36f / 16, .30f / 16, .02f / 16}, px(k * 2.3f, 5.6f, -.6f), px(k * 1.95f, 7.6f, -.4f), px(k * 1.0f, 9.6f, -.2f));
            if (fine) {
                p.ball(HULL, k * 2.35f / 16, 5.2f / 16, -.65f / 16, .55f / 16);
                piston(p, k * .5f, .6f, -1.1f, k * 1.7f, 3.6f, -1.2f, .18f);
            }
        }
    }

    private static void talonLight(Piece p) {
        line(p, LIGHT, 5, .10f, 0, 1.2f, 2.15f, 0, 4.4f, 2.05f);
    }

    private static void girdle(Piece p, boolean fine) {
        // Round the hips: a dark band, two sheets over it on either side, a buckle before
        p.sleeve(DEEP, CUT, -2.2f, 4.5f, 2.7f, 0, -1.4f, 4.9f, 3.1f, 0, 1.2f, 4.8f, 3.0f, 0, 2.0f, 4.45f, 2.65f, 0);
        p.shard(HULL, .5f, .3f, .3f, 0, 0, 1, -1.5f, 1.5f, 3.0f, 0, 2.4f, 3.0f, 1.5f, 1.5f, 3.0f, 1.2f, -1.2f, 3.0f, 0, -3.2f, 2.9f, -1.2f, -1.2f, 3.0f);
        for (int k = -1; k <= 1; k += 2) {
            p.shard(HULL, .45f, .3f, .35f, k * .5f, 0, 1, on(k, 1.6f, 1.9f, 3.0f, 3.9f, 1.7f, 2.6f, 4.9f, .6f, 1.6f, 4.7f, -1.5f, 1.8f, 3.2f, -1.9f, 2.9f, 1.5f, -1.0f, 3.1f));
            p.shard(STEEL, .2f, .14f, 0, k * .4f, 0, 1, on(k, 1.9f, .5f, 3.6f, 4.0f, .5f, 2.9f, 3.9f, -.1f, 2.9f, 2.0f, -.3f, 3.6f));
            for (float[] h : HIPS) {
                // The sockets of the legs
                p.ps.pushPose();
                p.ps.translate(k * (h[0] - .06f), h[1], h[2]);
                p.ps.mulPose(new Quaternionf().rotationY(-(float) Math.atan2(h[2], k * h[0])));
                p.ps.mulPose(new Quaternionf().rotationZ(-Mth.HALF_PI));
                p.turned(DEEP, fine ? 20 : 10, 4, 2.1f / 16, -1.2f / 16, 2.25f / 16, 0, 2.0f / 16, .8f / 16, 1.3f / 16, .9f / 16);
                p.ps.popPose();
                if (fine) {
                    line(p, CABLE, 6, .20f, k * h[0] * 9, 1.6f, h[2] * 13, k * h[0] * 15, 2.5f, h[2] * 16, k * (h[0] * 16 + 1.2f), h[1] * 16 + 1.5f, h[2] * 17);
                }
            }
        }
        // Behind it: a carapace over what drives it, tilted up a little
        p.ps.pushPose();
        p.ps.translate(0, .6f / 16, -2.0f / 16);
        p.ps.mulPose(new Quaternionf().rotationX(-.28f));
        p.ps.scale(.86f, .74f, 1.15f);
        carapace(p, fine);
        p.ps.popPose();
    }

    private static void carapace(Piece p, boolean fine) {
        p.shard(DEEP, .9f, .4f, .2f, 0, 0, -1, -3.2f, 5.6f, -.1f, 3.2f, 5.6f, -.1f, 3.9f, 1.5f, -.1f, 2.6f, -5.6f, -.1f, -2.6f, -5.6f, -.1f, -3.9f, 1.5f, -.1f);
        for (int k = -1; k <= 1; k += 2) {
            // Three sheets on either side, one from under the next
            p.shard(HULL, .7f, .4f, .8f, k * .4f, .25f, -1, on(k, .55f, 7.6f, -1.2f, 2.6f, 6.9f, -.7f, 3.9f, 4.4f, -.7f, 2.7f, 2.7f, -1.6f, .55f, 3.4f, -2.2f));
            p.shard(HULL, .6f, .4f, .7f, k * .45f, 0, -1, on(k, .9f, 3.0f, -2.0f, 3.2f, 2.6f, -1.2f, 3.8f, .2f, -1.0f, 2.8f, -1.8f, -1.5f, .9f, -1.6f, -2.1f));
            p.shard(DEEP, .6f, .4f, .6f, k * .35f, -.3f, -1, on(k, .5f, -1.8f, -1.9f, 2.7f, -1.9f, -1.1f, 2.9f, -4.2f, -.8f, 1.2f, -6.8f, -.8f, .4f, -7.2f, -1.1f));
            if (fine) {
                for (int i = 0; i < 3; i++) {
                    p.box(DEEP, k * 1.9f / 16, (5.3f - .7f * i) / 16, -2.35f / 16, .6f / 16, .14f / 16, .25f / 16);
                }
                p.shard(STEEL, .22f, .14f, 0, 0, 0, -1, on(k, 2.6f, 6.6f, -1.2f, 4.6f, 9.4f, -2.2f, 3.6f, 5.4f, -1.2f));
            }
        }
        for (int i = 0; i < (fine ? 6 : 3); i++) {
            float y = 6.2f - (fine ? 2.5f : 5) * i, w = 1.05f - .09f * i;
            if (Math.abs(y - .9f) > 2.2f) {
                p.shard(STEEL, .35f, .2f, .25f, 0, 0, -1, -w, y, -2.3f, 0, y + 1.1f, -2.7f, w, y, -2.3f, w * .7f, y - 1.0f, -2.2f, 0, y - 1.5f, -2.6f, -w * .7f, y - 1.0f, -2.2f);
            }
        }
        // The setting of its eye
        p.shard(DEEP, .7f, .35f, 0, 0, 0, -1, -1.25f, .9f, -2.2f, 0, 3.6f, -2.2f, 1.25f, .9f, -2.2f, 0, -1.8f, -2.2f);
        for (int k = -1; k <= 1; k += 2) {
            p.shard(STEEL, .35f, .2f, .1f, k * .5f, 0, -1, on(k, .42f, 2.6f, -2.9f, 1.35f, .9f, -2.7f, .42f, -.8f, -2.9f));
        }
    }

    private static void girdleLight(Piece p) {
        line(p, LIGHT, 5, .16f, 0, 1.1f, 3.75f, 0, -.6f, 3.85f, 0, -1.9f, 3.6f);
        p.ps.pushPose();
        p.ps.translate(0, .6f / 16, -2.0f / 16);
        p.ps.mulPose(new Quaternionf().rotationX(-.28f));
        p.ps.scale(.86f, .74f, 1.15f);
        p.sleeve(LIGHT, BLADE, -.9f, .05f, .2f, -2.9f, .1f, .26f, .32f, -2.95f, .9f, .34f, .40f, -3.0f, 1.7f, .26f, .32f, -2.95f, 2.7f, .05f, .2f, -2.9f);
        for (int k = -1; k <= 1; k += 2) {
            line(p, LIGHT, 5, .10f, k * 3.3f, 1.9f, -1.95f, k * 3.5f, .4f, -1.8f, k * 2.8f, -1.2f, -2.15f);
        }
        p.ps.popPose();
    }

    /** What is under the girdle once its bearer's own legs are out of the way: ribbed, tapering down and back. */
    private static void thorax(Piece p, boolean fine) {
        p.sleeve(DEEP, CUT, -7.2f, .9f, 1.2f, -2.2f, -6.2f, 2.3f, 2.6f, -1.8f, -4.2f, 3.7f, 3.6f, -1.1f, -2.0f, 4.4f, 3.5f, -.5f, -.6f, 4.3f, 3.0f, -.2f);
        for (int k = -1; k <= 1; k += 2) {
            p.shard(HULL, .5f, .3f, .5f, k * .8f, -.2f, .8f, on(k, .3f, -2.4f, 3.0f, 2.6f, -2.0f, 2.8f, 4.2f, -2.6f, 1.2f, 3.4f, -4.8f, 1.2f, 1.6f, -6.4f, .9f, .3f, -5.6f, 2.0f));
            p.shard(HULL, .45f, .3f, .45f, k, -.2f, -.7f, on(k, 4.3f, -2.4f, -.4f, 2.8f, -2.4f, -3.4f, 1.8f, -4.8f, -4.2f, 2.0f, -6.2f, -3.4f, 3.5f, -4.8f, -1.2f));
            if (fine) {
                for (int i = 0; i < 3; i++) {
                    p.shard(STEEL, .16f, .10f, 0, k * .5f, 0, 1, on(k, .5f, -3.0f - 1.05f * i, 3.35f - .4f * i, 2.2f - .35f * i, -2.7f - 1.05f * i, 3.05f - .4f * i, 2.1f - .35f * i, -3.1f - 1.05f * i, 2.95f - .4f * i, .5f, -3.4f - 1.05f * i, 3.2f - .4f * i));
                }
                piston(p, k * 3.3f, -1.6f, 2.0f, k * 1.7f, -6.0f, .4f, .26f);
            }
        }
        p.shard(STEEL, .3f, .18f, .1f, 0, -1, -.4f, -.7f, -6.9f, -1.4f, .7f, -6.9f, -1.4f, .4f, -8.6f, -3.6f, 0, -9.6f, -4.6f, -.4f, -8.6f, -3.6f);
    }

    private static void thoraxLight(Piece p) {
        for (int k = -1; k <= 1; k += 2) {
            line(p, LIGHT, 5, .11f, k * 3.9f, -3.4f, 1.6f, k * 3.0f, -5.0f, 1.55f);
        }
    }

    // ---------------------------------------------------------------- how it stands

    /** The way each part of leg {@code i} lies when it is folded over the back. */
    private static Vector3f[] folded(Frame f, int i) {
        float s = i % 2 == 0 ? 1 : -1, row = i / 2;
        return new Vector3f[]{f.way(s * (.55f - .1f * row), .15f, -1 + .2f * row).normalize(), f.way(-s * (.04f - .16f * row), 1 - .10f * row, -.62f + .16f * row).normalize(), f.way(s * (.16f + .10f * row), -1, -.20f).normalize(),
                f.way(-s * .22f, .9f, -.30f).normalize()};
    }

    /** From its hip on: the ends of its parts. */
    private static Vector3f[] joints(Frame f, int i, Leg leg, float age) {
        float s = i % 2 == 0 ? 1 : -1, k = Mth.clamp(leg.open, 0, 1);
        k = k * k * (3 - 2 * k);
        float[] h = HIPS[i / 2];
        Vector3f hip = f.to(s * h[0], h[1], h[2]), flat = new Vector3f(leg.foot).sub(hip);
        flat.sub(new Vector3f(f.up).mul(flat.dot(f.up)));
        flat = flat.lengthSquared() < .01f ? f.way(s, 0, 0) : flat.normalize();
        Vector3f d0 = new Vector3f(flat).mul(.9f).add(f.way(s * .35f, .55f, 0)).normalize(), c = new Vector3f(d0).mul(COXA).add(hip);
        Vector3f d3 = new Vector3f(leg.normal).add(new Vector3f(flat).mul(.42f * (1 - Math.abs(leg.normal.dot(flat))))).normalize(), ankle = new Vector3f(d3).mul(TARSUS).add(leg.foot), dir = new Vector3f(ankle).sub(c);
        float d = Math.max(.35f, dir.length()), most = (FEMUR + TIBIA) * .965f, long_ = Math.max(1, d / most), l1 = FEMUR * long_, l2 = TIBIA * long_;
        dir.normalize();
        float a = Mth.clamp((d * d + l1 * l1 - l2 * l2) / (2 * d), -l1, l1), out = Mth.sqrt(Math.max(0, l1 * l1 - a * a));
        Vector3f pole = new Vector3f(f.up).add(new Vector3f(flat).mul(.30f)).add(f.way(.05f * Mth.sin(age * .05f + i * 1.9f), 0, .05f * Mth.sin(age * .037f + i * 2.7f)));
        pole.sub(new Vector3f(dir).mul(pole.dot(dir)));
        if (pole.lengthSquared() < 1.0E-4f) {
            pole.set(flat);
        }
        Vector3f knee = new Vector3f(dir).mul(a).add(pole.normalize().mul(out)).add(c);
        Vector3f[] open = {d0, new Vector3f(knee).sub(c).normalize(), new Vector3f(ankle).sub(knee).normalize(), new Vector3f(d3).negate()}, shut = folded(f, i), at = new Vector3f[5];
        float[] long4 = {COXA, l1, l2, TARSUS};
        at[0] = hip;
        for (int j = 0; j < 4; j++) {
            // Swung out aside as it opens: never through itself
            Vector3f way = new Vector3f(shut[j]).lerp(open[j], k).add(f.way(s * .7f, .1f, -.2f).mul(Mth.sin(k * Mth.PI) * (j > 1 ? 1 : .3f)));
            at[j + 1] = way.normalize().mul(Mth.lerp(k, long4[j] * (j == 0 ? 1 : .60f), long4[j])).add(at[j]);
        }
        return at;
    }

    // ---------------------------------------------------------------- drawing

    /** All of it; {@code power}: how bright its lights are; {@code far}: seen from too far for its small parts. */
    public static void draw(PoseStack ps, MultiBufferSource b, Frame f, Leg[] legs, float age, float power, boolean far, int light) {
        int lit = Metal.lit(Mth.clamp(power, 0, 1));
        float out = BossMesh.ramp(legs[2].open, .25f, .85f);
        ps.pushPose();
        ps.translate(f.at.x, f.at.y, f.at.z);
        // Its own frame has its right on -X, its bearer's front on Z
        ps.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(new Vector3f(f.right).negate(), f.up, f.ahead)));
        part(ps, b, GIRDLE, 1, 1, far, lit, light);
        BossMesh.plate(BossMesh.light(b, BossMesh.GLOW), ps.last(), px(0, 1.0f, -5.8f), new Vector3f(1, 0, 0), new Vector3f(0, 1, 0), 6 / 16f, BossMesh.glow(RED, .45f * power), FULL);
        if (out > 0) {
            part(ps, b, THORAX, .6f + .4f * out, out, far, lit, light);
        }
        ps.popPose();
        Part[] parts = {HIP, THIGH, SHIN, TALON};
        float[] base = {COXA, FEMUR, TIBIA, TARSUS};
        for (int i = 0; i < LEGS; i++) {
            Vector3f[] at = joints(f, i, legs[i], age);
            float thin = Mth.lerp(Mth.clamp(legs[i].open, 0, 1), .74f, 1);
            // The way its knee stands out: its back all along
            Vector3f over = new Vector3f(at[2]).sub(new Vector3f(at[1]).add(at[3]).mul(.5f));
            if (over.lengthSquared() < 1.0E-4f) {
                over.set(f.up);
            }
            for (int j = 0; j < 4; j++) {
                Vector3f y = new Vector3f(at[j + 1]).sub(at[j]);
                float l = y.length();
                y.normalize();
                Vector3f z = new Vector3f(over).sub(new Vector3f(y).mul(over.dot(y)));
                z = z.lengthSquared() < 1.0E-5f ? BossMesh.across(y) : z.normalize();
                ps.pushPose();
                ps.translate(at[j].x, at[j].y, at[j].z);
                ps.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(new Vector3f(y).cross(z), y, z)));
                part(ps, b, parts[j], thin, l / base[j], far, lit, light);
                ps.popPose();
            }
        }
    }

    private static void part(PoseStack ps, MultiBufferSource b, Part p, float wide, float tall, boolean far, int lit, int light) {
        ps.scale(wide, tall, wide);
        (far ? p.far : p.near).draw(ps, b, light);
        p.light.draw(ps, b, lit, FULL);
    }
}
