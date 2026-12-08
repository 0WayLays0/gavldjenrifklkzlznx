package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Drawing shared by the Glyph Magic renderers: glyphs written in light, stroke by stroke (ribbons of glow with a
 * white-hot core, the pen tip blazing where the writing has got to), and jagged arcs of lightning. Everything is
 * additive and full bright, and seen from both sides.
 */
public final class GlyphRender {
    public static final int FULL = LightTexture.FULL_BRIGHT;
    /** A stroke of light across its width (u), the same along it. */
    public static final ResourceLocation STROKE = ArcanesOublies.id("textures/entity/glyph/stroke.png");
    public static final ResourceLocation GLOW = ArcanesOublies.id("textures/entity/glyph/glow.png");
    public static final ResourceLocation RIPPLE = ArcanesOublies.id("textures/entity/glyph/ripple.png");
    public static final ResourceLocation SWIRL = ArcanesOublies.id("textures/entity/glyph/swirl.png");
    public static final ResourceLocation WAVE = ArcanesOublies.id("textures/entity/glyph/wave.png");

    /** Widths of the glow and of the core, for a glyph of size 1. */
    private static final float GLOW_WIDTH = .2f;
    private static final float CORE_WIDTH = .06f;

    private GlyphRender() {}

    /**
     * Writes {@code strokes} (glyph space, -1 to 1) in the XY plane, {@code size} from the centre to the edge, up to
     * {@code written} of their whole length (0 to 1), in {@code color} with a {@code core} centre, at {@code strength}
     * (0 to 1). {@code width} scales the strokes. Returns the pen tip (x, y in the plane) while it is writing, else null.
     */
    @Nullable
    public static float[] strokes(MultiBufferSource buffer, PoseStack.Pose pose, List<float[][]> strokes, float size, float written,
                                  int color, int core, float strength, float width) {
        if (written <= 0 || strength <= 0) {
            return null;
        }
        float total = 0;
        for (float[][] stroke : strokes) {
            total += length(stroke);
        }
        // Fully written: no pen tip left at the end of the last stroke from rounding
        float budget = written >= 1 ? Float.MAX_VALUE : total * written;
        float[] tip = null;
        int glow = RuneRender.additive(color, strength * .85f);
        int hot = RuneRender.additive(core, strength);
        VertexConsumer consumer = buffer.getBuffer(SpellRenderTypes.glow(STROKE));
        // Glow and core in one pass over the strokes: both use the stroke texture
        float left = budget;
        for (float[][] stroke : strokes) {
            if (left <= 0) {
                break;
            }
            for (int i = 1; i < stroke.length && left > 0; i++) {
                float ax = stroke[i - 1][0], ay = stroke[i - 1][1];
                float bx = stroke[i][0], by = stroke[i][1];
                float seg = Mth.sqrt((bx - ax) * (bx - ax) + (by - ay) * (by - ay));
                if (seg > left) {
                    float t = left / seg;
                    bx = ax + (bx - ax) * t;
                    by = ay + (by - ay) * t;
                    tip = new float[]{bx * size, by * size};
                }
                left -= seg;
                ribbon(consumer, pose, ax * size, ay * size, bx * size, by * size, GLOW_WIDTH * size * width, glow);
                ribbon(consumer, pose, ax * size, ay * size, bx * size, by * size, CORE_WIDTH * size * width, hot);
            }
        }
        // Round off the ends of the strokes, and light the pen tip
        consumer = buffer.getBuffer(SpellRenderTypes.glow(GLOW));
        left = budget;
        for (float[][] stroke : strokes) {
            if (left <= 0) {
                break;
            }
            dot(consumer, pose, stroke[0][0] * size, stroke[0][1] * size, GLOW_WIDTH * size * width * .7f, glow);
            float len = length(stroke);
            if (len <= left) {
                float[] end = stroke[stroke.length - 1];
                dot(consumer, pose, end[0] * size, end[1] * size, GLOW_WIDTH * size * width * .7f, glow);
            }
            left -= len;
        }
        if (tip != null) {
            dot(consumer, pose, tip[0], tip[1], .3f * size * width, RuneRender.additive(core, strength));
            dot(consumer, pose, tip[0], tip[1], .6f * size * width, RuneRender.additive(color, strength * .7f));
        }
        return tip;
    }

    public static float length(float[][] stroke) {
        float len = 0;
        for (int i = 1; i < stroke.length; i++) {
            float dx = stroke[i][0] - stroke[i - 1][0];
            float dy = stroke[i][1] - stroke[i - 1][1];
            len += Mth.sqrt(dx * dx + dy * dy);
        }
        return len;
    }

    /** A flat ribbon from a to b in the XY plane, {@code width} wide, seen from both sides. */
    public static void ribbon(VertexConsumer consumer, PoseStack.Pose pose, float ax, float ay, float bx, float by, float width, int argb) {
        float dx = bx - ax, dy = by - ay;
        float len = Mth.sqrt(dx * dx + dy * dy);
        if (len < 1.0E-5f) {
            return;
        }
        // Stretched a little at both ends, so neighbouring segments overlap at the joints
        float ex = dx / len * width * .25f, ey = dy / len * width * .25f;
        float nx = -dy / len * width * .5f, ny = dx / len * width * .5f;
        float x0 = ax - ex, y0 = ay - ey, x1 = bx + ex, y1 = by + ey;
        RenderHelper.vertex(consumer, pose, x0 - nx, y0 - ny, 0, 0, 0, argb, FULL, 0, 0, 1);
        RenderHelper.vertex(consumer, pose, x0 + nx, y0 + ny, 0, 1, 0, argb, FULL, 0, 0, 1);
        RenderHelper.vertex(consumer, pose, x1 + nx, y1 + ny, 0, 1, 1, argb, FULL, 0, 0, 1);
        RenderHelper.vertex(consumer, pose, x1 - nx, y1 - ny, 0, 0, 1, argb, FULL, 0, 0, 1);
        RenderHelper.vertex(consumer, pose, x1 - nx, y1 - ny, 0, 0, 1, argb, FULL, 0, 0, -1);
        RenderHelper.vertex(consumer, pose, x1 + nx, y1 + ny, 0, 1, 1, argb, FULL, 0, 0, -1);
        RenderHelper.vertex(consumer, pose, x0 + nx, y0 + ny, 0, 1, 0, argb, FULL, 0, 0, -1);
        RenderHelper.vertex(consumer, pose, x0 - nx, y0 - ny, 0, 0, 0, argb, FULL, 0, 0, -1);
    }

    /** A round glow of radius {@code r} at (x, y) in the XY plane, seen from both sides. */
    public static void dot(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float r, int argb) {
        RenderHelper.vertex(consumer, pose, x - r, y - r, 0, 0, 1, argb, FULL, 0, 0, 1);
        RenderHelper.vertex(consumer, pose, x + r, y - r, 0, 1, 1, argb, FULL, 0, 0, 1);
        RenderHelper.vertex(consumer, pose, x + r, y + r, 0, 1, 0, argb, FULL, 0, 0, 1);
        RenderHelper.vertex(consumer, pose, x - r, y + r, 0, 0, 0, argb, FULL, 0, 0, 1);
        RenderHelper.vertex(consumer, pose, x - r, y + r, 0, 0, 0, argb, FULL, 0, 0, -1);
        RenderHelper.vertex(consumer, pose, x + r, y + r, 0, 1, 0, argb, FULL, 0, 0, -1);
        RenderHelper.vertex(consumer, pose, x + r, y - r, 0, 1, 1, argb, FULL, 0, 0, -1);
        RenderHelper.vertex(consumer, pose, x - r, y - r, 0, 0, 1, argb, FULL, 0, 0, -1);
    }

    /** A round glow in the XY plane at the origin. */
    public static void halo(MultiBufferSource buffer, PoseStack.Pose pose, ResourceLocation texture, float r, int argb) {
        dot(buffer.getBuffer(SpellRenderTypes.glow(texture)), pose, 0, 0, r, argb);
    }

    /** A jagged bolt from {@code from} to {@code to}: a white core in a glow of {@code color}; its kinks follow {@code seed}. */
    public static void lightning(MultiBufferSource buffer, PoseStack poseStack, Vec3 from, Vec3 to, int seed, int color, int core,
                                 float strength, float width) {
        Vec3 d = to.subtract(from);
        double length = d.length();
        if (length < 1.0E-3) {
            return;
        }
        int segments = Mth.clamp((int) (length * 1.5), 3, 14);
        Vec3 side = d.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = d.cross(side).normalize();
        float jag = (float) Math.min(.7, length * .08 + .15);
        Vec3[] points = new Vec3[segments + 1];
        for (int i = 0; i <= segments; i++) {
            float t = i / (float) segments;
            float wobble = i == 0 || i == segments ? 0 : jag;
            points[i] = from.add(d.scale(t))
                    .add(side.scale((RuneRender.hash(seed + i * 7) - .5f) * 2 * wobble))
                    .add(up.scale((RuneRender.hash(seed + i * 13) - .5f) * 2 * wobble));
        }
        VertexConsumer consumer = buffer.getBuffer(SpellRenderTypes.glow(STROKE));
        int glow = RuneRender.additive(color, strength);
        int hot = RuneRender.additive(core, strength);
        for (int i = 0; i < segments; i++) {
            beam(consumer, poseStack.last(), points[i], points[i + 1], .45f * width, glow);
            beam(consumer, poseStack.last(), points[i], points[i + 1], .14f * width, hot);
        }
    }

    /**
     * A strand of light from {@code a} to {@code b}, {@code width} wide: two crossed ribbons of the stroke texture, each
     * seen from both sides, so it reads from every angle.
     */
    public static void beam(VertexConsumer consumer, PoseStack.Pose pose, Vec3 a, Vec3 b, float width, int argb) {
        // Vec3's sums (subtract, scale, cross, normalize, add) written out as plain numbers, in the same order (the same
        // bits): a strand is drawn for every stroke of every bolt, line of light and outline, every frame, and its
        // fifteen or so vectors were garbage the game had to stop and sweep
        double dx = b.x - a.x, dy = b.y - a.y, dz = b.z - a.z;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-4) {
            return;
        }
        double k = 1 / len;
        dx = dx * k;
        dy = dy * k;
        dz = dz * k;
        // Across it: dir x (0, 1, 0), or +X straight up or down; then square to both
        double sx = dy * 0 - dz * 1, sy = dz * 0 - dx * 0, sz = dx * 1 - dy * 0;
        if (sx * sx + sy * sy + sz * sz < 1.0E-6) {
            sx = 1;
            sy = 0;
            sz = 0;
        } else {
            double l = Math.sqrt(sx * sx + sy * sy + sz * sz);
            sx = sx / l;
            sy = sy / l;
            sz = sz / l;
        }
        // dir x side, both of length 1 and square to each other: of length 1 (Vec3.normalize keeps it whole)
        double tx = dy * sz - dz * sy, ty = dz * sx - dx * sz, tz = dx * sy - dy * sx;
        double l2 = Math.sqrt(tx * tx + ty * ty + tz * tz);
        tx = tx / l2;
        ty = ty / l2;
        tz = tz / l2;
        // Stretched a little at both ends, so the segments of a bolt overlap at their joints
        double ext = width * .25, half = width * .5;
        double ex = dx * ext, ey = dy * ext, ez = dz * ext;
        double ax = a.x - ex, ay = a.y - ey, az = a.z - ez, bx = b.x + ex, by = b.y + ey, bz = b.z + ez;
        ribbon(consumer, pose, ax, ay, az, bx, by, bz, sx * half, sy * half, sz * half, argb);
        ribbon(consumer, pose, ax, ay, az, bx, by, bz, tx * half, ty * half, tz * half, argb);
    }

    /** One ribbon of {@link #beam}, from {@code a} to {@code b}, {@code o} either side, seen from both sides. */
    private static void ribbon(VertexConsumer consumer, PoseStack.Pose pose, double ax, double ay, double az, double bx, double by, double bz,
                               double ox, double oy, double oz, int argb) {
        quad(consumer, pose, ax - ox, ay - oy, az - oz, ax + ox, ay + oy, az + oz, bx + ox, by + oy, bz + oz, bx - ox, by - oy, bz - oz, argb);
        quad(consumer, pose, bx - ox, by - oy, bz - oz, bx + ox, by + oy, bz + oz, ax + ox, ay + oy, az + oz, ax - ox, ay - oy, az - oz, argb);
    }

    private static void quad(VertexConsumer consumer, PoseStack.Pose pose, double x0, double y0, double z0, double x1, double y1, double z1,
                             double x2, double y2, double z2, double x3, double y3, double z3, int argb) {
        RenderHelper.vertex(consumer, pose, (float) x0, (float) y0, (float) z0, 0, 0, argb, FULL, 0, 1, 0);
        RenderHelper.vertex(consumer, pose, (float) x1, (float) y1, (float) z1, 1, 0, argb, FULL, 0, 1, 0);
        RenderHelper.vertex(consumer, pose, (float) x2, (float) y2, (float) z2, 1, 1, argb, FULL, 0, 1, 0);
        RenderHelper.vertex(consumer, pose, (float) x3, (float) y3, (float) z3, 0, 1, argb, FULL, 0, 1, 0);
    }

    /** A colour lifted towards white by {@code t} (0 to 1). */
    public static int whiten(int rgb, float t) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        r += (int) ((255 - r) * t);
        g += (int) ((255 - g) * t);
        b += (int) ((255 - b) * t);
        return r << 16 | g << 8 | b;
    }
}
