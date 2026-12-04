package com.waylays.arcanes.client.render.vox;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.SpellRenderTypes;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Drawing spells the Minecraft way: in cubes textured 16 pixels to the tile ({@link VoxMat}), with light that falls
 * off in steps and pixel flames. Everything goes through a {@link Batch}, written to the game one layer after the other
 * when flushed (the game's buffers must not be written to in turns).
 */
public final class Vox {
    public static final ResourceLocation FIRE = ArcanesOublies.id("textures/entity/vox/fire.png");
    public static final ResourceLocation HALO = ArcanesOublies.id("textures/entity/vox/halo.png");
    public static final ResourceLocation BEAM = ArcanesOublies.id("textures/entity/vox/beam.png");
    public static final ResourceLocation RING = ArcanesOublies.id("textures/entity/vox/ring.png");
    public static final int FIRE_FRAMES = 8;
    public static final int FULL = LightTexture.FULL_BRIGHT;
    /** A texel of a material, in blocks, when a model is drawn at Minecraft's own scale. */
    public static final float PIXEL = 1 / 16f;

    private Vox() {}

    public static int argb(int rgb, float alpha) {
        return (int) (Mth.clamp(alpha, 0, 1) * 255) << 24 | rgb & 0xFFFFFF;
    }

    /** {@code rgb} scaled by {@code k} (0 to 1), opaque: how bright an additive layer is drawn. */
    public static int lit(int rgb, float k) {
        k = Mth.clamp(k, 0, 1);
        int r = (int) (((rgb >> 16) & 0xFF) * k), g = (int) (((rgb >> 8) & 0xFF) * k), b = (int) ((rgb & 0xFF) * k);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** {@code x} snapped down to a step of {@code step}: motion in whole pixels, as Minecraft's models move. */
    public static float snap(float x, float step) {
        return Mth.floor(x / step) * step;
    }

    /** Which of the pixel flames' frames shows at {@code age} ticks (a new one every two ticks), offset by {@code seed}. */
    public static int fireFrame(float age, int seed) {
        return Math.floorMod((int) (age / 2) + seed * 3, FIRE_FRAMES);
    }

    // ---------------------------------------------------------------- the batch

    /** What a layer is drawn with: solid cubes, see-through cubes, or light added to what is behind. */
    private enum Kind { SOLID, SEE, ADD }

    private record Layer(Kind kind, ResourceLocation texture) {}

    /** Vertices waiting to be written: position, uv, colour, light and normal, already placed. */
    private static final class Verts {
        float[] f = new float[11 * 64];
        int n;

        void add(float x, float y, float z, float u, float v, int argb, int light, float nx, float ny, float nz) {
            if (n + 11 > f.length) {
                f = Arrays.copyOf(f, f.length * 2);
            }
            f[n++] = x;
            f[n++] = y;
            f[n++] = z;
            f[n++] = u;
            f[n++] = v;
            f[n++] = Float.intBitsToFloat(argb);
            f[n++] = Float.intBitsToFloat(light);
            f[n++] = nx;
            f[n++] = ny;
            f[n++] = nz;
            n++;
        }
    }

    /**
     * Cubes, shapes, flames, halos and beams gathered while a model is drawn, then written to the game in order: the
     * solid layers, the see-through ones, the light. {@code light} is how they are lit (FULL for what shines).
     */
    public static final class Batch {
        private final Map<Layer, Verts> layers = new LinkedHashMap<>();
        private final int light;
        private final Vector3f tmp = new Vector3f();
        private final Vector3f nrm = new Vector3f();

        public Batch(int light) {
            this.light = light;
        }

        private Verts layer(Kind kind, ResourceLocation texture) {
            return layers.computeIfAbsent(new Layer(kind, texture), l -> new Verts());
        }

        private void put(Verts out, Matrix4f m, Matrix3f nm, float x, float y, float z, float u, float v, int argb, int light, float nx, float ny,
                         float nz) {
            m.transformPosition(x, y, z, tmp);
            nm.transform(nx, ny, nz, nrm);
            float len = nrm.length();
            if (len > 1e-6f) {
                nrm.div(len);
            }
            out.add(tmp.x, tmp.y, tmp.z, u, v, argb, light, nrm.x, nrm.y, nrm.z);
        }

        // ---- cubes

        /**
         * A box from (x0, y0, z0) to (x1, y1, z1) in the pose's units, of material {@code m}, each texel {@code px}
         * of those units (the material tiles across bigger faces, as blocks do), tinted by {@code argb}: drawn see-
         * through if its alpha is under 255.
         */
        public void box(PoseStack.Pose p, float x0, float y0, float z0, float x1, float y1, float z1, VoxMat m, float px, int argb) {
            box(p, x0, y0, z0, x1, y1, z1, m, px, argb, argb & 0xFFFFFF);
        }

        /** As {@link #box}, its glow (if its material glows) lit {@code glowRgb} rather than by its tint. */
        public void box(PoseStack.Pose p, float x0, float y0, float z0, float x1, float y1, float z1, VoxMat m, float px, int argb, int glowRgb) {
            boolean see = (argb >>> 24) < 255 || m == VoxMat.GLASS;
            Verts out = layer(see ? Kind.SEE : Kind.SOLID, VoxMat.SHEET);
            Verts glow = m.glows ? layer(Kind.ADD, VoxMat.GLOW) : null;
            Matrix4f mm = p.pose();
            Matrix3f nm = p.normal();
            float[] lo = {x0, y0, z0}, hi = {x1, y1, z1};
            int glowColor = 0xFF000000 | (glowRgb & 0xFFFFFF);
            if (see) {
                glowColor = lit(glowRgb, (argb >>> 24) / 255f);
            }
            for (int[] f : FACES) {
                face(out, mm, nm, f, lo, hi, m, px, argb, light);
                if (glow != null) {
                    face(glow, mm, nm, f, lo, hi, m, px, glowColor, FULL);
                }
            }
        }

        /** A cube {@code size} across centred on (x, y, z). */
        public void cube(PoseStack.Pose p, float x, float y, float z, float size, VoxMat m, float px, int argb) {
            float h = size / 2;
            box(p, x - h, y - h, z - h, x + h, y + h, z + h, m, px, argb);
        }

        /** Only the light of a box: drawn added to what is behind, from the glow sheet (nothing if it does not glow). */
        public void glowBox(PoseStack.Pose p, float x0, float y0, float z0, float x1, float y1, float z1, VoxMat m, float px, int rgb) {
            if (!m.glows) {
                return;
            }
            Verts glow = layer(Kind.ADD, VoxMat.GLOW);
            float[] lo = {x0, y0, z0}, hi = {x1, y1, z1};
            for (int[] f : FACES) {
                face(glow, p.pose(), p.normal(), f, lo, hi, m, px, 0xFF000000 | rgb, FULL);
            }
        }

        private void face(Verts out, Matrix4f m, Matrix3f nm, int[] f, float[] lo, float[] hi, VoxMat mat, float px, int argb, int light) {
            int d = f[0], sg = f[1], ua = f[2], us = f[3], va = f[4], vs = f[5];
            float plane = sg > 0 ? hi[d] : lo[d];
            // Along the face's axes, in texels: s right, t up
            float s0 = (us > 0 ? lo[ua] : -hi[ua]) / px, s1 = (us > 0 ? hi[ua] : -lo[ua]) / px;
            float t0 = (vs > 0 ? lo[va] : -hi[va]) / px, t1 = (vs > 0 ? hi[va] : -lo[va]) / px;
            if (s1 - s0 < 1e-4f || t1 - t0 < 1e-4f) {
                return;
            }
            float[] p = new float[3];
            float[] n = new float[3];
            n[d] = sg;
            // Split at every 16 texels, so the material tiles
            for (float sa = s0; sa < s1 - 1e-4f; ) {
                float tileS = (float) Math.floor(sa / 16 + 1e-4f);
                float sb = Math.min(s1, (tileS + 1) * 16);
                // Texture v runs down the face: tile along -t
                for (float wa = -t1; wa < -t0 - 1e-4f; ) {
                    float tileT = (float) Math.floor(wa / 16 + 1e-4f);
                    float wb = Math.min(-t0, (tileT + 1) * 16);
                    float[][] st = {{sa, -wb}, {sb, -wb}, {sb, -wa}, {sa, -wa}};
                    for (float[] c : st) {
                        p[d] = plane;
                        p[ua] = us * c[0] * px;
                        p[va] = vs * c[1] * px;
                        float u = mat.u0() + VoxMat.DU * (c[0] - tileS * 16) / 16;
                        float v = mat.v0() + VoxMat.DV * (-c[1] - tileT * 16) / 16;
                        put(out, m, nm, p[0], p[1], p[2], u, v, argb, light, n[0], n[1], n[2]);
                    }
                    wa = wb;
                }
                sa = sb;
            }
        }

        /** A shape of cubes, each cell {@code cell} of the pose's units, tinted by {@code argb}. */
        public void shape(PoseStack.Pose p, VoxShape shape, float cell, int argb) {
            shape(p, shape, cell, argb, argb & 0xFFFFFF);
        }

        /**
         * A shape of cubes, each cell {@code cell} of the pose's units, tinted by {@code argb} (see-through if its alpha
         * is under 255), its glowing cells lit {@code glowRgb}.
         */
        public void shape(PoseStack.Pose p, VoxShape shape, float cell, int argb, int glowRgb) {
            boolean see = (argb >>> 24) < 255;
            Verts out = layer(see ? Kind.SEE : Kind.SOLID, VoxMat.SHEET);
            Verts glow = null;
            Matrix4f m = p.pose();
            Matrix3f nm = p.normal();
            int glowColor = see ? lit(glowRgb, (argb >>> 24) / 255f) : 0xFF000000 | (glowRgb & 0xFFFFFF);
            float[] q = shape.quads;
            for (int i = 0; i < shape.count; i++) {
                int o = i * VoxShape.STRIDE;
                for (int k = 0; k < 4; k++) {
                    int c = o + k * 5;
                    put(out, m, nm, q[c] * cell, q[c + 1] * cell, q[c + 2] * cell, q[c + 3], q[c + 4], argb, light, q[o + 20], q[o + 21], q[o + 22]);
                }
                if (q[o + 23] > 0) {
                    if (glow == null) {
                        glow = layer(Kind.ADD, VoxMat.GLOW);
                    }
                    for (int k = 0; k < 4; k++) {
                        int c = o + k * 5;
                        put(glow, m, nm, q[c] * cell, q[c + 1] * cell, q[c + 2] * cell, q[c + 3], q[c + 4], glowColor, FULL, q[o + 20], q[o + 21],
                                q[o + 22]);
                    }
                }
            }
        }

        /** Only the light of a shape's glowing cells, scaled by {@code rgb}. */
        public void shapeGlow(PoseStack.Pose p, VoxShape shape, float cell, int rgb) {
            Verts glow = layer(Kind.ADD, VoxMat.GLOW);
            float[] q = shape.quads;
            for (int i = 0; i < shape.count; i++) {
                int o = i * VoxShape.STRIDE;
                if (q[o + 23] > 0) {
                    for (int k = 0; k < 4; k++) {
                        int c = o + k * 5;
                        put(glow, p.pose(), p.normal(), q[c] * cell, q[c + 1] * cell, q[c + 2] * cell, q[c + 3], q[c + 4], 0xFF000000 | rgb, FULL,
                                q[o + 20], q[o + 21], q[o + 22]);
                    }
                }
            }
        }

        // ---- light

        /** A flat quad of {@code texture} added to what is behind, its corners a, b, c, d (uv 0,1 1,1 1,0 0,0). */
        public void lightQuad(ResourceLocation texture, PoseStack.Pose p, Vector3f a, Vector3f b, Vector3f c, Vector3f d, float u0, float v0, float u1,
                              float v1, int rgb) {
            Verts out = layer(Kind.ADD, texture);
            int col = 0xFF000000 | rgb;
            put(out, p.pose(), p.normal(), a.x, a.y, a.z, u0, v1, col, FULL, 0, 1, 0);
            put(out, p.pose(), p.normal(), b.x, b.y, b.z, u1, v1, col, FULL, 0, 1, 0);
            put(out, p.pose(), p.normal(), c.x, c.y, c.z, u1, v0, col, FULL, 0, 1, 0);
            put(out, p.pose(), p.normal(), d.x, d.y, d.z, u0, v0, col, FULL, 0, 1, 0);
        }

        /** A stepped halo {@code size} across at {@code at}, facing the camera. */
        public void halo(PoseStack.Pose p, WaterMesh.View view, Vector3f at, float size, int rgb) {
            billboard(HALO, p, view, at, size, size, 0, 0, 1, 1, rgb);
        }

        /** A ring of light {@code size} across at {@code at}, lying in the plane of {@code u} and {@code v} (units). */
        public void ring(PoseStack.Pose p, Vector3f at, Vector3f u, Vector3f v, float size, int rgb) {
            float h = size / 2;
            Vector3f a = new Vector3f(at).sub(new Vector3f(u).mul(h)).sub(new Vector3f(v).mul(h));
            Vector3f b = new Vector3f(at).add(new Vector3f(u).mul(h)).sub(new Vector3f(v).mul(h));
            Vector3f c = new Vector3f(at).add(new Vector3f(u).mul(h)).add(new Vector3f(v).mul(h));
            Vector3f d = new Vector3f(at).sub(new Vector3f(u).mul(h)).add(new Vector3f(v).mul(h));
            lightQuad(RING, p, a, b, c, d, 0, 0, 1, 1, rgb);
            lightQuad(RING, p, d, c, b, a, 0, 1, 1, 0, rgb);
        }

        /**
         * A pixel flame standing at {@code base}, {@code w} wide and {@code h} tall, turned to face the eye about the
         * vertical (as Minecraft draws burning things); frame {@code frame} of the animation.
         */
        public void flame(PoseStack.Pose p, WaterMesh.View view, Vector3f base, float w, float h, int frame, int rgb) {
            Vector3f to = new Vector3f(view.eye()).sub(base);
            to.y = 0;
            if (to.lengthSquared() < 1e-6f) {
                to.set(0, 0, 1);
            }
            to.normalize();
            Vector3f side = new Vector3f(to.z, 0, -to.x).mul(w / 2);
            float v0 = frame / (float) FIRE_FRAMES, v1 = (frame + 1) / (float) FIRE_FRAMES;
            Vector3f a = new Vector3f(base).sub(side), b = new Vector3f(base).add(side);
            Vector3f c = new Vector3f(b).add(0, h, 0), d = new Vector3f(a).add(0, h, 0);
            lightQuad(FIRE, p, a, b, c, d, 0, v0, 1, v1, rgb);
        }

        /** A pixel flame streaming along {@code dir} (unit) from {@code base}, facing the eye about that direction. */
        public void flameAlong(PoseStack.Pose p, WaterMesh.View view, Vector3f base, Vector3f dir, float w, float h, int frame, int rgb) {
            Vector3f to = new Vector3f(view.eye()).sub(base);
            Vector3f side = new Vector3f(dir).cross(to);
            if (side.lengthSquared() < 1e-6f) {
                side.set(1, 0, 0);
            }
            side.normalize().mul(w / 2);
            float v0 = frame / (float) FIRE_FRAMES, v1 = (frame + 1) / (float) FIRE_FRAMES;
            Vector3f tip = new Vector3f(dir).mul(h);
            Vector3f a = new Vector3f(base).sub(side), b = new Vector3f(base).add(side);
            Vector3f c = new Vector3f(b).add(tip), d = new Vector3f(a).add(tip);
            lightQuad(FIRE, p, a, b, c, d, 0, v0, 1, v1, rgb);
        }

        /** A square beam of light from {@code a} to {@code b}, {@code width} across, its texture running {@code scroll} along. */
        public void beam(PoseStack.Pose p, Vector3f a, Vector3f b, float width, float scroll, int rgb) {
            Vector3f dir = new Vector3f(b).sub(a);
            float len = dir.length();
            if (len < 1e-4f) {
                return;
            }
            dir.div(len);
            Vector3f s = Math.abs(dir.y) < .9f ? new Vector3f(dir).cross(0, 1, 0) : new Vector3f(dir).cross(1, 0, 0);
            s.normalize().mul(width / 2);
            Vector3f t = new Vector3f(dir).cross(s).normalize().mul(width / 2);
            float v0 = scroll, v1 = scroll + len / Math.max(.1f, width);
            Vector3f[] side = {s, t, new Vector3f(s).negate(), new Vector3f(t).negate()};
            for (int k = 0; k < 4; k++) {
                Vector3f e0 = new Vector3f(side[k]).add(side[(k + 1) % 4]).mul(1);
                Vector3f e1 = new Vector3f(side[(k + 1) % 4]).add(side[(k + 2) % 4]);
                Vector3f p0 = new Vector3f(a).add(e0), p1 = new Vector3f(a).add(e1);
                Vector3f p2 = new Vector3f(b).add(e1), p3 = new Vector3f(b).add(e0);
                lightQuad(BEAM, p, p0, p1, p2, p3, 0, v1, 1, v0, rgb);
            }
        }

        private void billboard(ResourceLocation texture, PoseStack.Pose p, WaterMesh.View view, Vector3f at, float w, float h, float u0, float v0, float u1,
                               float v1, int rgb) {
            Vector3f right = view.camera().transform(new Vector3f(w / 2, 0, 0));
            Vector3f up = view.camera().transform(new Vector3f(0, h / 2, 0));
            Vector3f a = new Vector3f(at).sub(right).sub(up), b = new Vector3f(at).add(right).sub(up);
            Vector3f c = new Vector3f(at).add(right).add(up), d = new Vector3f(at).sub(right).add(up);
            lightQuad(texture, p, a, b, c, d, u0, v0, u1, v1, rgb);
        }

        /** Writes everything gathered to the game, one layer at a time: solid, then see-through, then light. */
        public void flush(MultiBufferSource buffer) {
            for (Kind kind : Kind.values()) {
                for (Map.Entry<Layer, Verts> e : layers.entrySet()) {
                    if (e.getKey().kind != kind || e.getValue().n == 0) {
                        continue;
                    }
                    ResourceLocation tex = e.getKey().texture;
                    VertexConsumer c = buffer.getBuffer(switch (kind) {
                        case SOLID -> RenderType.entityCutout(tex);
                        case SEE -> SpellRenderTypes.veilCull(tex);
                        case ADD -> RenderType.eyes(tex);
                    });
                    float[] f = e.getValue().f;
                    int n = e.getValue().n;
                    for (int i = 0; i < n; i += 11) {
                        int argb = Float.floatToRawIntBits(f[i + 5]);
                        c.addVertex(f[i], f[i + 1], f[i + 2])
                                .setColor((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, (argb >>> 24) & 0xFF)
                                .setUv(f[i + 3], f[i + 4])
                                .setOverlay(OverlayTexture.NO_OVERLAY)
                                .setLight(Float.floatToRawIntBits(f[i + 6]))
                                .setNormal(f[i + 7], f[i + 8], f[i + 9]);
                    }
                }
            }
            layers.clear();
        }
    }

    /** The six faces of a box: normal axis and sign, then the axes its texture runs along (u right, v up), with signs. */
    static final int[][] FACES = {
            {0, 1, 2, -1, 1, 1}, {0, -1, 2, 1, 1, 1},
            {2, 1, 0, 1, 1, 1}, {2, -1, 0, -1, 1, 1},
            {1, 1, 0, 1, 2, -1}, {1, -1, 0, 1, 2, 1},
    };
}
