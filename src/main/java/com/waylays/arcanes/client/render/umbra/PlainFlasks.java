package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.BoneRender;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.boss.Baked;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.umbra.FlaskLook.Stuff;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import static com.waylays.arcanes.client.render.umbra.FlaskModels.SILVER;
import static com.waylays.arcanes.client.render.umbra.FlaskModels.all;
import static com.waylays.arcanes.client.render.umbra.FlaskModels.atLeast;
import static com.waylays.arcanes.client.render.umbra.FlaskModels.ball;
import static com.waylays.arcanes.client.render.umbra.FlaskModels.cut;
import static com.waylays.arcanes.client.render.umbra.FlaskModels.inOrder;
import static com.waylays.arcanes.client.render.umbra.FlaskModels.rope;
import static com.waylays.arcanes.client.render.umbra.FlaskModels.skin;
import static com.waylays.arcanes.client.render.umbra.FlaskModels.turned;
import static com.waylays.arcanes.client.render.umbra.FlaskModels.v;

/**
 * The two simple potions, modelled as {@link FlaskModels} models the others: on the origin, a little under a block high,
 * worked out once and kept.
 * <ul>
 * <li>The Bloodglass Bottle: tall and square, its sides hollowed, its glass cracked, a red in it that burns white at its foot;
 * a cork, a cord round its neck, a paper label.</li>
 * <li>The Nightcut Flacon: eight-sided black glass, wide at the shoulder, on a silver foot, under a chased silver collar and a
 * pointed stopper.</li>
 * </ul>
 * Original models, on the idea of the pictures the user sent.
 */
public final class PlainFlasks {
    private static final int FULL = VoidBodies.FULL, WHITE = 0xFFFFFFFF;

    /** The cork is cut from the game's own wood. */
    private static final ResourceLocation CORK = ResourceLocation.withDefaultNamespace("textures/block/stripped_spruce_log.png");

    private static final class Parts {
        final Baked cork = new Baked(), cloth = new Baked(), metal = new Baked(), jet = new Baked(), brew = new Baked(), glow = new Baked(), glass = new Baked();
    }

    private static final Parts[] BLOOD = new Parts[2], NIGHT = new Parts[2];

    private PlainFlasks() {}

    // ---------------------------------------------------------------- the Bloodglass Bottle

    /** Its body: from the foot to the shoulder, and half as wide as this in the middle of a side. */
    private static final float FOOT = .035f, SHOULDER = .665f, LEVEL = .555f, NECK = .064f;

    private static float half(float y) {
        float t = Mth.clamp((y - FOOT) / (SHOULDER - FOOT), 0, 1);
        // Hollowed: narrowest a little below the middle, widest at the shoulder
        return Mth.lerp(t, .124f, .140f) - .024f * (float) Math.pow(Math.max(0, Mth.sin((float) Math.pow(t, .9) * Mth.PI)), 1.2);
    }

    /** How many points one turn of the square takes, on each of its four sides. */
    private static final int SIDE = 10;

    /** Point {@code j} of a square with rounded corners, {@code w} its half width; {@code round}: how near it is to a circle. */
    private static Vector3f square(int j, float w, float y, float round) {
        int side = Math.floorMod(j, 4 * SIDE) / SIDE, k = Math.floorMod(j, SIDE);
        // Along a side, from the middle of one corner to the middle of the next: three points for each half corner
        float r = .16f, x, z;
        if (k <= 2 || k >= SIDE - 2) {
            float a = k <= 2 ? k * Mth.HALF_PI / 5 : -(SIDE - k) * Mth.HALF_PI / 5, s = k <= 2 ? -1 : 1;
            float b = Mth.PI / 4 - Math.abs(a);
            x = s * (1 - r + r * Mth.sin(b));
            z = 1 - r + r * Mth.cos(b);
        } else {
            x = Mth.lerp((k - 3) / (SIDE - 6f), -(1 - r), 1 - r) * .98f;
            z = 1;
        }
        // The same angle on a circle
        float len = Mth.sqrt(x * x + z * z);
        x = Mth.lerp(round, x, x / len);
        z = Mth.lerp(round, z, z / len);
        float up = y + (y < FOOT + .02f ? .020f * (1 - x * x) * (1 - round) : 0);
        return switch (side) {
            case 0 -> v(x * w, up, z * w);
            case 1 -> v(z * w, up, -x * w);
            case 2 -> v(-x * w, up, -z * w);
            default -> v(-z * w, up, x * w);
        };
    }

    private static Vector3f[] ring(float w, float y, float round) {
        Vector3f[] out = new Vector3f[4 * SIDE + 1];
        for (int j = 0; j < out.length; j++) {
            // Anticlockwise from above, as a lathe turns: its faces look outwards
            out[j] = square(4 * SIDE - j, w, y, round);
        }
        return out;
    }

    private static Parts blood(boolean plain) {
        int k = plain ? 1 : 0;
        if (BLOOD[k] != null) {
            return BLOOD[k];
        }
        Parts out = new Parts();
        PoseStack.Pose p = Baked.space();
        // ---- the glass: hollow sides, a shoulder sloping up to a round neck, a lip
        int rows = plain ? 5 : 14;
        Vector3f[][] body = new Vector3f[rows + 1][], neck = new Vector3f[8][];
        int[] col = new int[rows + 1];
        for (int i = 0; i <= rows; i++) {
            float y = Mth.lerp((float) i / rows, FOOT, SHOULDER);
            body[i] = ring(half(y), y, 0);
            col[i] = BossMesh.argb(BossMesh.mix(0xD84848, 0xC9B4B8, Mth.clamp((y - .30f) / .30f, 0, 1)), .46f);
        }
        skin(out.glass, p, body, 2, 1.6f, col, FULL);
        skin(out.glass, p, new Vector3f[][]{ring(.002f, FOOT + .012f, 0), ring(half(FOOT), FOOT, 0)}, 1, 1, all(2, BossMesh.argb(0xD84848, .7f)), FULL);
        for (int i = 0; i < neck.length; i++) {
            float t = i / (neck.length - 1f), w = i == 7 ? NECK : NECK + (half(SHOULDER) - NECK) * (float) Math.pow(Math.max(0, 1 - t * 7 / 6), 1.35);
            neck[i] = ring(w, i == 7 ? SHOULDER + .160f : SHOULDER + .092f * (float) Math.pow(t * 7 / 6, 1.25), Mth.clamp(t * 1.5f, 0, 1));
        }
        skin(out.glass, p, neck, 2, 1.6f, all(neck.length, BossMesh.argb(0xC4A4A8, .52f)), FULL);
        turned(out.glass, p, new float[][]{{SHOULDER + .150f, NECK}, {SHOULDER + .152f, NECK + .018f}, {SHOULDER + .162f, NECK + .024f}, {SHOULDER + .174f, NECK + .019f},
                {SHOULDER + .178f, NECK + .004f}, {SHOULDER + .170f, NECK - .012f}}, plain ? 12 : 28, BossMesh.argb(0xD8A8A8, .85f));
        // Its edges catch the light: the four of the body, those of its shoulder and of its foot
        for (int c = 0; c < 4; c++) {
            int n = plain ? 6 : 12;
            Vector3f[] edge = new Vector3f[n + 1];
            float[] thick = new float[n + 1];
            for (int i = 0; i <= n; i++) {
                float y = Mth.lerp((float) i / n, FOOT + .006f, SHOULDER);
                edge[i] = square(c * SIDE, half(y) * 1.002f, y, 0);
                thick[i] = .0036f;
            }
            BoneRender.sweep(out.glass, p, edge, thick, plain ? 4 : 6, FULL, BossMesh.argb(0xFFDADA, .95f));
        }
        for (float y : new float[]{FOOT, SHOULDER + .002f}) {
            Vector3f[] edge = ring(half(y) * 1.002f, y, 0);
            float[] thick = new float[edge.length];
            java.util.Arrays.fill(thick, y == FOOT ? .0042f : .0034f);
            BoneRender.sweep(out.glass, p, edge, thick, plain ? 4 : 6, FULL, BossMesh.argb(0xFFE2E2, .95f));
        }
        // ---- the red in it, and its top
        int br = plain ? 8 : 16;
        Vector3f[][] red = new Vector3f[br + 1][];
        int[] shade = new int[br + 1];
        for (int i = 0; i <= br; i++) {
            float t = (float) i / br, y = Mth.lerp(t, FOOT + .014f, LEVEL);
            red[i] = ring(half(y) * .885f, y, 0);
            shade[i] = 0xFF0000FF | (int) (255 * t) << 16;
        }
        skin(out.brew, p, red, 2, 2, shade, FULL);
        for (int end = 0; end < 2; end++) {
            Vector3f[] rim = red[end * br];
            Vector3f middle = v(0, end == 0 ? FOOT + .034f : LEVEL, 0), n = v(0, end == 0 ? -1 : 1, 0);
            int c = end == 0 ? 0xFF0000FF : 0xFFFFFFFF;
            for (int j = 0; j + 1 < rim.length; j++) {
                BossMesh.quad(out.brew, p, middle, rim[j], rim[j + 1], rim[j + 1], .5f, .5f, rim[j].x * 3, rim[j].z * 3, rim[j + 1].x * 3, rim[j + 1].z * 3, rim[j + 1].x * 3, rim[j + 1].z * 3, c, c, FULL, n);
            }
        }
        // ---- cracks in the glass, on two of its sides
        crack(out.glow, p, 0, plain, new float[][]{{-.62f, .60f}, {-.55f, .53f}, {-.60f, .47f}, {-.28f, .41f}, {.02f, .37f}, {.30f, .33f}, {.55f, .345f}});
        crack(out.glow, p, 0, plain, new float[][]{{.02f, .37f}, {.10f, .29f}, {.36f, .22f}, {.86f, .155f}});
        crack(out.glow, p, 0, plain, new float[][]{{.30f, .33f}, {.62f, .29f}, {.88f, .30f}});
        crack(out.glow, p, 1, plain, new float[][]{{-.90f, .55f}, {-.52f, .575f}, {-.30f, .635f}, {-.12f, .60f}, {.24f, .645f}});
        crack(out.glow, p, 1, plain, new float[][]{{-.52f, .575f}, {-.44f, .60f}, {-.50f, .65f}});
        crack(out.glow, p, 2, plain, new float[][]{{.85f, .47f}, {.40f, .43f}, {.22f, .46f}, {-.15f, .38f}, {-.35f, .39f}});
        // ---- the cork, the cord wound round the neck, the label hung from it
        float lip = SHOULDER + .170f;
        turned(out.cork, p, new float[][]{{lip - .10f, .001f}, {lip - .10f, .046f}, {lip, .050f}, {lip + .066f, .054f}, {lip + .076f, .049f}, {lip + .070f, .001f}}, plain ? 9 : 18, 0xFFE6C6A4);
        for (int i = 0; i < 3; i++) {
            float tilt = .16f - .17f * i, y = SHOULDER + .100f + .017f * i;
            Vector3f u = v(Mth.cos(tilt), Mth.sin(tilt), 0), w = v(.12f * tilt, .3f * tilt, 1).normalize();
            rope(out.cloth, p, v(0, y, 0), u, w, NECK + .007f, .0085f, plain ? 26 : 78, 0xFF7A4A2C);
        }
        Vector3f knot = v(-.030f, SHOULDER + .096f, NECK + .012f), hole = v(-.052f, SHOULDER + .030f, .124f);
        BoneRender.sweep(out.cloth, p, new Vector3f[]{knot, new Vector3f(knot).lerp(hole, .5f).add(0, .012f, .012f), hole}, new float[]{.0045f, .0036f, .0036f}, 5, FULL, 0xFF7A4A2C);
        Baked label = new Baked();
        cut(label, p, v(0, 0, 0), new float[][]{{.50f, .72f}, {.30f, .92f}, {-.34f, .92f}, {-.52f, .70f}, {-.50f, .12f}, {-.42f, .05f}, {-.52f, -.04f}, {-.50f, -.80f}, {-.12f, -.92f}, {.16f, -.84f},
                {.52f, -.90f}, {.50f, -.22f}, {.56f, .1f}}, .062f, .006f, 0xFFE2BC8C, FULL);
        PoseStack hang = new PoseStack();
        hang.translate(-.054f, SHOULDER - .020f, .158f);
        hang.mulPose(com.mojang.math.Axis.ZP.rotation(.09f));
        hang.mulPose(com.mojang.math.Axis.XP.rotation(-.06f));
        label.draw(out.cloth, hang.last(), 1, WHITE, FULL);
        BLOOD[k] = out;
        return out;
    }

    /** A crack on side {@code side} of the bottle: its points across it (-1 to 1) and up it, a thread that thins out. */
    private static void crack(VertexConsumer c, PoseStack.Pose p, int side, boolean plain, float[][] way) {
        if (plain && way.length < 4) {
            return;
        }
        // Broken again between its points
        int cut = plain ? 1 : 3, n = (way.length - 1) * cut + 1;
        Vector3f[] pts = new Vector3f[n];
        float[] thick = new float[n];
        for (int i = 0; i < n; i++) {
            int k = Math.min(way.length - 2, i / cut), seed = side * 97 + i * 13 + (int) (way[0][0] * 50);
            float f = (float) (i - k * cut) / cut, jag = i % cut == 0 ? 0 : 1;
            float y = Mth.lerp(f, way[k][1], way[k + 1][1]) + jag * .016f * (BossMesh.hash(seed) - .5f), w = half(y) * 1.004f;
            float x = (Mth.lerp(f, way[k][0], way[k + 1][0]) + jag * .11f * (BossMesh.hash(seed + 5) - .5f)) * w * .9f;
            pts[i] = switch (side) {
                case 0 -> v(x, y, w);
                case 1 -> v(w, y, -x);
                default -> v(-x, y, -w);
            };
            thick[i] = Mth.lerp((float) i / (n - 1), .0030f, .0013f) * (.7f + .6f * BossMesh.hash(seed + 9));
        }
        BoneRender.sweep(c, p, pts, thick, 4, FULL, BossMesh.argb(0xFFB4AC, .85f));
    }

    public static void bloodglass(PoseStack ps, MultiBufferSource buffer, int light, float time, boolean plain) {
        inOrder(buffer);
        PoseStack.Pose p = ps.last();
        Parts m = blood(plain);
        int lit = atLeast(light, 7);
        m.cork.draw(buffer.getBuffer(RenderType.entityCutoutNoCull(CORK)), p, 1, WHITE, light);
        m.cloth.draw(buffer.getBuffer(RenderType.entityCutoutNoCull(VoidBody.WHITE)), p, 1, WHITE, light);
        m.brew.draw(buffer.getBuffer(FlaskLook.of(Stuff.BREW)), p, 1, WHITE, FULL);
        VertexConsumer glow = buffer.getBuffer(FlaskLook.of(Stuff.GLOW));
        m.glow.draw(glow, p, 1, 0xFF000000 | BossMesh.glow(0xFFFFFF, .80f + .2f * Mth.sin(time * .07f)) & 0xFFFFFF, FULL);
        // A few sparks going up about it
        for (int i = 0; i < (plain ? 4 : 9); i++) {
            float t = RenderHelper.rem(time * (.006f + .004f * BossMesh.hash(i)) + BossMesh.hash(i * 3), 1), a = i * 2.4f + t * .8f, r = .17f + .05f * BossMesh.hash(i * 5);
            float size = (.004f + .004f * BossMesh.hash(i * 7)) * Mth.sin(t * Mth.PI);
            ball(glow, p, v(Mth.cos(a) * r, .04f + .62f * t, Mth.sin(a) * r), size, size, 6, 4, BossMesh.argb(0xFF6A50, .9f), FULL);
        }
        m.glass.draw(buffer.getBuffer(FlaskLook.of(Stuff.GLASS)), p, 1, WHITE, lit);
    }

    // ---------------------------------------------------------------- the Nightcut Flacon

    /** Corner {@code s} of eight. */
    private static Vector3f corner(int s, float[] row) {
        float a = s * Mth.TWO_PI / 8 + Mth.PI / 8;
        return v(Mth.cos(a) * row[1], row[0], Mth.sin(a) * row[1]);
    }

    /** Eight sides between each two rows (height, half width), each cut flat, {@code bevel} taken off every edge so that it catches the light. */
    private static void gem(VertexConsumer c, PoseStack.Pose p, float[][] rows, float bevel, int argb) {
        int n = rows.length - 1;
        Vector3f[][][] at = new Vector3f[n][8][];
        Vector3f[][] face = new Vector3f[n][8];
        for (int i = 0; i < n; i++) {
            for (int s = 0; s < 8; s++) {
                Vector3f[] q = {corner(s, rows[i]), corner(s, rows[i + 1]), corner(s + 1, rows[i + 1]), corner(s + 1, rows[i])};
                Vector3f middle = new Vector3f(q[0]).add(q[1]).add(q[2]).add(q[3]).div(4);
                face[i][s] = new Vector3f(q[2]).sub(q[0]).cross(new Vector3f(q[1]).sub(q[3])).normalize();
                if (face[i][s].dot(middle.x, 0, middle.z) < 0) {
                    face[i][s].negate();
                }
                for (Vector3f v : q) {
                    Vector3f in = new Vector3f(middle).sub(v);
                    float len = in.length();
                    v.add(in.mul(Math.min(.45f, bevel / Math.max(len, 1.0E-4f))));
                }
                at[i][s] = q;
                BossMesh.quad(c, p, q[0], q[1], q[2], q[3], .02f * s, .1f * i, .02f * s, .1f * i + .03f, .02f * s + .02f, .1f * i + .03f, .02f * s + .02f, .1f * i, argb, argb, FULL, face[i][s]);
            }
        }
        for (int i = 0; i < n; i++) {
            for (int s = 0; s < 8; s++) {
                int s1 = (s + 1) % 8;
                Vector3f[] a = at[i][s], b = at[i][s1];
                strip(c, p, a[3], a[2], face[i][s], b[1], b[0], face[i][s1], argb);
                if (i + 1 < n) {
                    Vector3f[] up = at[i + 1][s], on = at[i + 1][s1];
                    strip(c, p, a[1], a[2], face[i][s], up[3], up[0], face[i + 1][s], argb);
                    // Where four of them meet
                    FlaskModels.put(c, p, a[2], 0, 0, argb, FULL, face[i][s]);
                    FlaskModels.put(c, p, up[3], 0, 0, argb, FULL, face[i + 1][s]);
                    FlaskModels.put(c, p, on[0], 0, 0, argb, FULL, face[i + 1][s1]);
                    FlaskModels.put(c, p, b[1], 0, 0, argb, FULL, face[i][s1]);
                }
            }
        }
    }

    /** From the edge a-b, facing {@code n0}, to the edge c-d, facing {@code n1}. */
    private static void strip(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, Vector3f n0, Vector3f d, Vector3f e, Vector3f n1, int argb) {
        FlaskModels.put(c, p, a, 0, 0, argb, FULL, n0);
        FlaskModels.put(c, p, b, 0, .03f, argb, FULL, n0);
        FlaskModels.put(c, p, d, .01f, .03f, argb, FULL, n1);
        FlaskModels.put(c, p, e, .01f, 0, argb, FULL, n1);
    }

    /** Polished silver turned on a lathe, {@code outline} (height, half width) from its foot up. */
    private static void lathe(VertexConsumer c, PoseStack.Pose p, float[][] outline, int segs, int argb) {
        Vector3f[][] pts = new Vector3f[outline.length][segs + 1];
        for (int i = 0; i < outline.length; i++) {
            for (int j = 0; j <= segs; j++) {
                float a = (j % segs) * Mth.TWO_PI / segs;
                pts[i][j] = v(Mth.cos(a) * outline[i][1], outline[i][0], Mth.sin(a) * outline[i][1]);
            }
        }
        skin(c, p, pts, .5f, 1, all(outline.length, argb), FULL);
    }

    private static Parts night(boolean plain) {
        int k = plain ? 1 : 0;
        if (NIGHT[k] != null) {
            return NIGHT[k];
        }
        Parts out = new Parts();
        PoseStack.Pose p = Baked.space();
        int black = 0xFF0B0B0E, segs = plain ? 14 : 32;
        // The body, on its foot; the stopper, a drop cut to a point
        gem(out.jet, p, new float[][]{{.050f, .088f}, {.375f, .212f}, {.392f, .206f}, {.520f, .070f}}, .006f, black);
        gem(out.jet, p, new float[][]{{.655f, .046f}, {.672f, .058f}, {.735f, .092f}, {.930f, .002f}}, .0035f, black);
        // The foot: a silver plinth with a scalloped edge
        gem(out.metal, p, new float[][]{{.000f, .112f}, {.016f, .122f}, {.030f, .114f}, {.040f, .098f}, {.064f, .097f}}, .003f, SILVER);
        for (int s = 0; s < 8; s++) {
            ball(out.metal, p, corner(s, new float[]{.020f, .118f}), .013f, .012f, plain ? 6 : 10, plain ? 4 : 7, SILVER, FULL);
        }
        // The collar: a rim below, a chased band, a wide rim above
        lathe(out.metal, p, new float[][]{{.508f, .070f}, {.508f, .083f}, {.517f, .088f}, {.527f, .083f}, {.533f, .074f}, {.540f, .069f}, {.612f, .069f}, {.620f, .076f}, {.628f, .092f}, {.640f, .097f},
                {.652f, .092f}, {.658f, .076f}, {.658f, .040f}}, segs, 0xC8B4B8C4);
        for (float y : new float[]{.541f, .611f}) {
            lathe(out.metal, p, new float[][]{{y - .004f, .068f}, {y - .003f, .0725f}, {y + .003f, .0725f}, {y + .004f, .068f}}, segs, SILVER);
        }
        if (!plain) {
            int n = 7;
            for (int i = 0; i < n; i++) {
                float a = i * Mth.TWO_PI / n;
                scroll(out.metal, p, a, .568f, .0205f, 1);
                scroll(out.metal, p, a + Mth.PI / n, .584f, .0205f, -1);
            }
        }
        NIGHT[k] = out;
        return out;
    }

    /** A scroll raised on the collar's band: a spiral, its tail running on to the next. */
    private static void scroll(VertexConsumer c, PoseStack.Pose p, float a0, float y0, float r, int hand) {
        int n = 22;
        Vector3f[] pts = new Vector3f[n + 1];
        float[] thick = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            float t = (float) i / n, turn = t * 8.4f, rr = r * (1 - .80f * t), x = Mth.cos(turn) * rr, y = Mth.sin(turn) * rr * hand;
            if (i == 0) {
                x += r * .5f;
                y -= r * .75f * hand;
            }
            float a = a0 + x / .070f;
            pts[i] = v(Mth.cos(a) * .0715f, y0 + y, Mth.sin(a) * .0715f);
            thick[i] = .0038f - .0010f * t;
        }
        BoneRender.sweep(c, p, pts, thick, 6, FULL, SILVER);
        ball(c, p, pts[n], .0055f, .0055f, 7, 5, SILVER, FULL);
    }

    public static void nightcut(PoseStack ps, MultiBufferSource buffer, int light, boolean plain) {
        inOrder(buffer);
        PoseStack.Pose p = ps.last();
        Parts m = night(plain);
        int lit = atLeast(light, 7);
        m.metal.draw(buffer.getBuffer(FlaskLook.of(Stuff.METAL)), p, 1, WHITE, lit);
        m.jet.draw(buffer.getBuffer(FlaskLook.of(Stuff.JET)), p, 1, WHITE, lit);
    }
}
