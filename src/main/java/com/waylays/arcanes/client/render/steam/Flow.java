package com.waylays.arcanes.client.render.steam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

/**
 * The pink energy that runs in the grooves of the arcane prosthesis and of the Galvanic Leg, in little cells that shine by
 * themselves: surges of light go down the limb, one after another, quicker to the eye and brighter as it works.
 */
final class Flow {
    /** Its pink, dim and at its brightest. */
    static final int ENERGY = 0xD23A96, SURGE = 0xFFE6F6;
    /** The same, as light in the air. */
    static final int LIGHT = 0xFF62C4;
    private static final Piece CELL = Piece.built(2, p -> p.cube(Skin.ENERGY, 0, 0, 0, 1, 1, 1));

    private Flow() {}

    /** How it beats: a clock (ticks), how hard the limb works (0 to 1), how much of it is lit yet (0 to 1). */
    record Beat(float time, float glow, float on) {}

    /** Its colour {@code along} the limb (sixteenths of a block from its top). */
    static int colour(Beat b, float along) {
        float wave = .5f + .5f * Mth.cos(along * .62f - b.time * .30f), k = wave * wave * wave * wave;
        k = Mth.clamp(k * (.75f + .25f * b.glow) + .55f * Math.max(0, b.glow - .2f), 0, 1);
        int r = (int) (Mth.lerp(k, ENERGY >> 16 & 255, SURGE >> 16 & 255) * b.on), g = (int) (Mth.lerp(k, ENERGY >> 8 & 255, SURGE >> 8 & 255) * b.on), l = (int) (Mth.lerp(k, ENERGY & 255, SURGE & 255) * b.on);
        return 0xFF000000 | r << 16 | g << 8 | l;
    }

    /** One cell of it, from (x0, y0, z0), {@code w} by {@code h} by {@code d}. */
    static void cell(PoseStack ps, MultiBufferSource buffer, int colour, float x0, float y0, float z0, float w, float h, float d) {
        ps.pushPose();
        ps.translate(x0, y0, z0);
        ps.scale(w, h, d);
        CELL.drawIn(ps, buffer, colour);
        ps.popPose();
    }

    /** A line of it from (x0, y0, z0) to (x1, y1, z1), in cells along Y; {@code start}: how far down the limb its 0 is. */
    static void line(PoseStack ps, MultiBufferSource buffer, Beat b, float start, float x0, float y0, float z0, float x1, float y1, float z1) {
        if (b.on <= 0) {
            return;
        }
        int n = Math.max(1, Math.round((y1 - y0) / .55f));
        float h = (y1 - y0) / n;
        for (int i = 0; i < n; i++) {
            cell(ps, buffer, colour(b, start + y0 + (i + .5f) * h), x0, y0 + i * h, z0, x1 - x0, h, z1 - z0);
        }
    }

    /** Down the middle of each of the four sides, {@code out} from the middle, {@code w} wide. */
    static void round(PoseStack ps, MultiBufferSource buffer, Beat b, float start, float out, float w, float y0, float y1) {
        for (int k = 0; k < 4; k++) {
            ps.pushPose();
            ps.mulPose(Axis.YP.rotation(k * Mth.HALF_PI));
            line(ps, buffer, b, start, -w / 2, y0, -out, w / 2, y1, -out + .3f);
            ps.popPose();
        }
    }
}
