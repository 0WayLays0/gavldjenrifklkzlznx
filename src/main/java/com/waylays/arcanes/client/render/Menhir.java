package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Rune Magic's stones: old standing stones of worn granite, narrowing to a broken crown, moss at their foot, a serpent's band
 * and northern runes cut in them ({@code tools/rune_stones.py} draws their faces and gives the outlines below). Built sixteen
 * pixels to the block: a slab with a second, a pixel smaller, standing out of either face, so that its edges are worn down.
 * Splinters and rubble of the same rock. Drawing only.
 */
public final class Menhir {
    /** The stones: their width, height and thickness in pixels, and each one's outline (its first and last pixel, row by row from the top; A is 0). */
    public enum Shape {
        ELDER("elder", 24, 62, 12, "MOLQJRISHTHTGUFUFVEVDWDWDWCWCWCWCWCXBWBWBWBWBWBWBWBWBWAXAXAXAWAWAWAXAXAXBWBWBWAXAXAXAXAXAXAWAWAWBXBXBXAWAWAWBWBWBWBXBXBXAXAX", "KMINHPFPFQERDSDSCTCUCUCVBVBVBVBVBVBVBWBWBXAWAWAWAWAWAWAWAWAWAXAXAXAXAXAXAXAXAXBWBWBWAXAXAXAXAXAXAWAWAWAWAWAWBXBXBXBXBXBXAWAW", "JMINGPGQFQFRESDTDTCUCUCVCVBVBWBVBWAWBWBWBXBWBXBXBXBXBXBWBWBWAWAWAWBXBXBXAWAWAWAXAXAXBWBWBWAXAXAXAWAWAWAXAXAXBXBXBXAXAXAXAXAX"),
        MENDING("mending", 18, 40, 10, "HJGLFMENDODOCOCPCPBQBQBQBRARARARARARARARARARARARARARARARARARARARARARARARARARARAR"),
        ROUGH("rough", 16, 36, 10, "HJHJHJHJGKGKFLEMEMEMDMDMDNCNCNCNCNCNCOBOBOCOCOBOAOAOAOBOBOBOBOBOBOAOAOAO", "GIGIFHFIEIEJEJDKDKDLDMCMDLDLDMCNCOBOCNCNCOANANANBPBPBPBOBOBOBOBOBOBOBOBO", "GIGJGJGKFKFLELELDLDLCLCLDMCMCMCOCOCOBNBNBNBOBOBOAPAPAPBOBOBOBOBOBOBPBPBP"),
        WALL("wall", 23, 42, 8, "GODSCTBUBVBVBVBVBVBVBVBWAVAVAVAWAWAWAWAWAWAVAVAVAWAWAWAVAVAVAWAWAWAWAWAWBWBWBWAWAWAW", "IRFUDVCVCVBVBVBVBVBVBVBVBVBVBVBVBVBVAVAVAVBVBVBVBWBWBWBVBVBVAWAWAWBVBVBVAVAVAVBWBWBW"),
        SHARD("shard", 9, 13, 4, "CECEBFBGBHAHBHBHBIBHBHBHBI");

        final int w, h, d;
        final ResourceLocation[] face, lit;
        /** Each outline as runs of like rows: first row, row after the last, first pixel, pixel after the last. */
        final int[][][] runs;

        Shape(String name, int w, int h, int d, String... outlines) {
            this.w = w;
            this.h = h;
            this.d = d;
            int n = outlines.length;
            face = new ResourceLocation[n];
            lit = new ResourceLocation[n];
            runs = new int[n][][];
            for (int i = 0; i < n; i++) {
                face[i] = tex(name + "_" + i);
                lit[i] = tex(name + "_" + i + "_lit");
                java.util.List<int[]> out = new java.util.ArrayList<>();
                for (int y = 0; y < h; y++) {
                    int a = outlines[i].charAt(y * 2) - 'A', b = outlines[i].charAt(y * 2 + 1) - 'A' + 1;
                    int[] last = out.isEmpty() ? null : out.get(out.size() - 1);
                    if (last != null && last[2] == a && last[3] == b) {
                        last[1] = y + 1;
                    } else {
                        out.add(new int[] {y, y + 1, a, b});
                    }
                }
                runs[i] = out.toArray(new int[0][]);
            }
        }

        /** Its height in blocks. */
        public float height() {
            return h / 16f;
        }
    }

    private static final ResourceLocation ROCK = tex("rock"), MOSS = tex("moss");
    private static final float PX = 1 / 16f, ROCK_PX = 1 / 32f;
    private static final int FULL = 0xF000F0, W = 0xFFFFFFFF;

    private Menhir() {}

    private static ResourceLocation tex(String name) {
        return ArcanesOublies.id("textures/entity/rune/" + name + ".png");
    }

    static VertexConsumer rock(MultiBufferSource b) {
        return b.getBuffer(RenderType.entityCutoutNoCull(ROCK));
    }

    private static void quad(VertexConsumer c, PoseStack.Pose p, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3,
                             float u0, float v0, float u1, float v1, float nx, float ny, float nz, int light, int argb) {
        RenderHelper.vertex(c, p, x0, y0, z0, u0, v1, argb, light, nx, ny, nz);
        RenderHelper.vertex(c, p, x1, y1, z1, u1, v1, argb, light, nx, ny, nz);
        RenderHelper.vertex(c, p, x2, y2, z2, u1, v0, argb, light, nx, ny, nz);
        RenderHelper.vertex(c, p, x3, y3, z3, u0, v0, argb, light, nx, ny, nz);
    }

    /**
     * A stone standing on the origin, its carved faces to +Z and -Z: {@code scale} times its size, its runes shining {@code rgb} at {@code glow} (0 to 1).
     */
    public static void draw(PoseStack ps, MultiBufferSource b, Shape s, float scale, int light, int rgb, float glow, int seed) {
        int k = Math.floorMod(seed, s.face.length);
        ps.pushPose();
        ps.scale(scale, scale, scale);
        PoseStack.Pose p = ps.last();
        int[][] runs = s.runs[k];
        float half = s.d * PX / 2, plate = half + PX;
        // Its sides: the rock, of the thick slab and of the thinner one before each face
        VertexConsumer c = rock(b);
        for (int i = 0; i < runs.length; i++) {
            int[] r = runs[i];
            float y1 = (s.h - r[0]) * PX, y0 = (s.h - r[1]) * PX, x0 = (r[2] - s.w / 2f) * PX, x1 = (r[3] - s.w / 2f) * PX;
            float v0 = r[0] * ROCK_PX, v1 = r[1] * ROCK_PX;
            for (int side = -1; side <= 1; side += 2) {
                float x = side < 0 ? x0 : x1, in = x - side * PX;
                quad(c, p, x, y0, side * half, x, y0, -side * half, x, y1, -side * half, x, y1, side * half, 0, v0, s.d * ROCK_PX, v1, side, 0, 0, light, W);
                for (int f = -1; f <= 1; f += 2) {
                    quad(c, p, in, y0, f * plate, in, y0, f * half, in, y1, f * half, in, y1, f * plate, 0, v0, ROCK_PX, v1, side, 0, 0, light, 0xFFE4E8E6);
                }
            }
            // What shows of its top where the row above is narrower
            int a = i == 0 ? r[3] : runs[i - 1][2], z = i == 0 ? r[3] : runs[i - 1][3];
            top(c, p, s, r[2], Math.min(r[3], a), y1, half, light);
            top(c, p, s, Math.max(r[2], z), r[3], y1, half, light);
        }
        // Its two faces: the edge a pixel back, the rest standing out
        VertexConsumer f = b.getBuffer(RenderType.entityCutoutNoCull(s.face[k]));
        for (int i = 0; i < runs.length; i++) {
            int[] r = runs[i];
            float y1 = (s.h - r[0]) * PX, y0 = (s.h - r[1]) * PX;
            for (int side = -1; side <= 1; side += 2) {
                strip(f, p, s, r[2], r[3], r[0], r[1], y0, y1, side * half, side, light);
                boolean crown = i == 0;
                if (r[3] - r[2] > 2 && !crown) {
                    strip(f, p, s, r[2] + 1, r[3] - 1, r[0], r[1], y0, y1, side * plate, side, light);
                }
            }
        }
        if (glow > .01f) {
            VertexConsumer g = BossMesh.light(b, s.lit[k]);
            int argb = BossMesh.glow(rgb, glow);
            float hw = s.w * PX / 2, h = s.h * PX, z = plate + .004f;
            quad(g, p, -hw, 0, z, hw, 0, z, hw, h, z, -hw, h, z, 0, 0, 1, 1, 0, 0, 1, FULL, argb);
            quad(g, p, hw, 0, -z, -hw, 0, -z, -hw, h, -z, hw, h, -z, 1, 0, 0, 1, 0, 0, -1, FULL, argb);
        }
        ps.popPose();
    }

    private static void top(VertexConsumer c, PoseStack.Pose p, Shape s, int a, int b, float y, float half, int light) {
        if (b > a) {
            float x0 = (a - s.w / 2f) * PX, x1 = (b - s.w / 2f) * PX;
            quad(c, p, x0, y, half, x1, y, half, x1, y, -half, x0, y, -half, a * ROCK_PX, 0, b * ROCK_PX, s.d * ROCK_PX, 0, 1, 0, light, 0xFFF4F8F0);
        }
    }

    private static void strip(VertexConsumer c, PoseStack.Pose p, Shape s, int a, int b, int r0, int r1, float y0, float y1, float z, int side, int light) {
        float x0 = (a - s.w / 2f) * PX, x1 = (b - s.w / 2f) * PX, u0 = a / (float) s.w, u1 = b / (float) s.w, v0 = r0 / (float) s.h, v1 = r1 / (float) s.h;
        if (side > 0) {
            quad(c, p, x0, y0, z, x1, y0, z, x1, y1, z, x0, y1, z, u0, v0, u1, v1, 0, 0, 1, light, W);
        } else {
            quad(c, p, x1, y0, z, x0, y0, z, x0, y1, z, x1, y1, z, u1, v0, u0, v1, 0, 0, -1, light, W);
        }
    }

    /** Rubble and turned moss round a stone's foot, {@code reach} from its middle, {@code n} pieces, {@code show} (0 to 1) of them. */
    public static void rubble(PoseStack ps, MultiBufferSource b, float reach, int n, float show, int light, int seed) {
        if (show <= .02f) {
            return;
        }
        for (int pass = 0; pass < 2; pass++) {
            VertexConsumer c = pass == 0 ? rock(b) : b.getBuffer(RenderType.entityCutoutNoCull(MOSS));
            for (int i = pass; i < n; i += 2) {
                float a = i * Mth.TWO_PI / n + Blocky.hash(seed + i) * .7f, r = reach * (.8f + .45f * Blocky.hash(seed + i * 3));
                float s = PX * Math.round(1 + 2.2f * Blocky.hash(seed + i * 5)) * show, h = s * (pass == 0 ? .5f + .5f * Blocky.hash(seed + i * 7) : .35f);
                Blocky.box(c, ps.last(), Mth.cos(a) * r, h, Mth.sin(a) * r, s, h, s * (.7f + .5f * Blocky.hash(seed + i * 9)), light, W, seed + i);
            }
        }
    }

    /** A splinter of the rock from {@code base} along {@code dir}, {@code len} long and {@code r} thick at its root; a rune on it shining {@code rgb} at {@code glow}. */
    public static void splinter(PoseStack ps, MultiBufferSource b, Vector3f base, Vector3f dir, float len, float r, int light, int rgb, float glow, int seed) {
        if (len <= .03f) {
            return;
        }
        Vector3f tip = new Vector3f(dir).mul(len).add(base);
        Blocky.spike(rock(b), ps.last(), base, tip, r * 2, new Vector3f(), light, W, seed);
        if (glow > .02f) {
            // On each side of it, low, where it is widest
            Vector3f[] f = Blocky.frame(dir);
            VertexConsumer g = BossMesh.light(b, RuneRender.GLYPHS);
            int i = Math.floorMod(seed, 16);
            float u = i % 4 / 4f, v = i / 4 / 4f, s = Math.min(r * .85f, len * .2f);
            Vector3f mid = new Vector3f(dir).mul(len * .30f).add(base);
            for (int side = 0; side < 4; side++) {
                Vector3f n = new Vector3f(side % 2 == 0 ? f[0] : f[1]).mul(side < 2 ? 1 : -1), x = new Vector3f(dir).cross(n).normalize(), at = new Vector3f(n).mul(r * .93f).add(mid);
                Vector3f o = new Vector3f(at).sub(new Vector3f(x).mul(s)).sub(new Vector3f(dir).mul(s)), q = new Vector3f(at).add(new Vector3f(x).mul(s)).sub(new Vector3f(dir).mul(s)),
                        t = new Vector3f(at).add(new Vector3f(x).mul(s)).add(new Vector3f(dir).mul(s)), w = new Vector3f(at).sub(new Vector3f(x).mul(s)).add(new Vector3f(dir).mul(s));
                quad(g, ps.last(), o.x, o.y, o.z, q.x, q.y, q.z, t.x, t.y, t.z, w.x, w.y, w.z, u, v, u + .25f, v + .25f, n.x, n.y, n.z, FULL, BossMesh.glow(rgb, glow));
            }
        }
    }

    /** A plain slab of the rock, standing on (x, y, z), {@code w} by {@code h} by {@code d}. */
    public static void slab(PoseStack ps, MultiBufferSource b, float x, float y, float z, float w, float h, float d, int light, int seed) {
        Blocky.box(rock(b), ps.last(), x, y + h / 2, z, w / 2, h / 2, d / 2, light, W, seed);
        Blocky.box(rock(b), ps.last(), x, y + h / 2, z, w / 2 - PX, h / 2 - PX * .5f, d / 2 + PX * .7f, light, 0xFFE8ECE8, seed + 3);
    }
}
