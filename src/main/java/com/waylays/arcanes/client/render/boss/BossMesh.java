package com.waylays.arcanes.client.render.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.SpellRenderTypes;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * What the great Boss Magic attacks are drawn with: their textures, and the shapes they share (fangs and thorns that
 * curve to a point, spheres, flat rings of light, the triangles of a fan of light).
 *
 * <p>Additive light ({@link #light}) is culled like the game's: its quads face the eye or are drawn both ways round.
 */
public final class BossMesh {
    public static final ResourceLocation MOON = ArcanesOublies.id("textures/entity/boss/moon.png");
    public static final ResourceLocation MOON_CRACKS = ArcanesOublies.id("textures/entity/boss/moon_cracks.png");
    public static final ResourceLocation DISC = ArcanesOublies.id("textures/entity/boss/disc.png");
    public static final ResourceLocation SPIKE = ArcanesOublies.id("textures/entity/boss/spike.png");
    public static final ResourceLocation FEATHER = ArcanesOublies.id("textures/entity/boss/feather.png");
    public static final ResourceLocation CHAIN = ArcanesOublies.id("textures/entity/boss/chain.png");
    public static final ResourceLocation IRON = ArcanesOublies.id("textures/entity/boss/iron.png");
    public static final ResourceLocation SWORD = ArcanesOublies.id("textures/entity/boss/sword.png");
    public static final ResourceLocation PRISM = ArcanesOublies.id("textures/entity/boss/prism.png");
    public static final ResourceLocation RUNES = ArcanesOublies.id("textures/entity/boss/rune_circle_0.png");
    public static final ResourceLocation RUNES_VOID = ArcanesOublies.id("textures/entity/boss/rune_circle_2.png");
    public static final ResourceLocation EDGE = ArcanesOublies.id("textures/entity/boss/edge.png");
    public static final ResourceLocation GOLD_CHASED = ArcanesOublies.id("textures/entity/boss/m_gold_chased.png");
    public static final ResourceLocation IRON_PLATE = ArcanesOublies.id("textures/entity/boss/m_iron_plate.png");
    // Borrowed from the other schools
    public static final ResourceLocation GLOW = ArcanesOublies.id("textures/entity/ritual/glow.png");
    public static final ResourceLocation MOTE = ArcanesOublies.id("textures/entity/ritual/mote.png");
    public static final ResourceLocation BEAM = ArcanesOublies.id("textures/entity/ritual/beam.png");
    public static final ResourceLocation SWIRL = ArcanesOublies.id("textures/entity/ritual/portal_swirl.png");
    public static final ResourceLocation VOID = ArcanesOublies.id("textures/entity/ritual/portal_void.png");
    public static final ResourceLocation RING = ArcanesOublies.id("textures/entity/starfire/ring.png");
    public static final ResourceLocation NOISE = ArcanesOublies.id("textures/entity/starfire/flame_noise.png");
    public static final ResourceLocation SMOKE = ArcanesOublies.id("textures/entity/starfire/smoke.png");
    public static final ResourceLocation EMBER = ArcanesOublies.id("textures/entity/starfire/ember.png");
    public static final ResourceLocation CLOUD = ArcanesOublies.id("textures/entity/water/cloud.png");
    public static final ResourceLocation DUST = ArcanesOublies.id("textures/entity/wind/dust.png");
    public static final ResourceLocation SHEEN = ArcanesOublies.id("textures/entity/wind/sheen.png");

    public static final Vector3f UP = new Vector3f(0, 1, 0);

    private BossMesh() {}

    public static VertexConsumer light(MultiBufferSource buffer, ResourceLocation texture) {
        return buffer.getBuffer(SpellRenderTypes.glow(texture));
    }

    /** See-through, hiding nothing behind it (the game's own see-through type hid what lay behind its faint parts). */
    public static VertexConsumer see(MultiBufferSource buffer, ResourceLocation texture) {
        return buffer.getBuffer(com.waylays.arcanes.client.render.SpellRenderTypes.veil(texture));
    }

    /**
     * See-through like {@link #see}, but only from the side its faces turn to: for what lies on the ground, which a
     * third-person camera dipping to the floor would otherwise see from beneath, covering the whole view.
     */
    public static VertexConsumer ground(MultiBufferSource buffer, ResourceLocation texture) {
        return buffer.getBuffer(com.waylays.arcanes.client.render.SpellRenderTypes.veilCull(texture));
    }

    public static VertexConsumer solid(MultiBufferSource buffer, ResourceLocation texture) {
        return buffer.getBuffer(RenderType.entityCutout(texture));
    }

    public static int argb(int rgb, float alpha) {
        return WaterMesh.argb(rgb, alpha);
    }

    public static int glow(int rgb, float k) {
        return WaterMesh.glow(rgb, k);
    }

    public static int mix(int a, int b, float t) {
        return WaterMesh.mix(a, b, t);
    }

    public static float hash(int seed) {
        return WaterMesh.hash(seed);
    }

    /** Smooth 0 to 1 as {@code x} goes from {@code a} to {@code b}. */
    public static float ramp(float x, float a, float b) {
        float t = Mth.clamp((x - a) / (b - a), 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** A unit vector square to {@code d}. */
    public static Vector3f across(Vector3f d) {
        return across(d, new Vector3f());
    }

    /** {@link #across} worked out in {@code dest}. */
    public static Vector3f across(Vector3f d, Vector3f dest) {
        return (Math.abs(d.y) < .95f ? dest.set(d).cross(UP) : dest.set(d).cross(1, 0, 0)).normalize();
    }

    /**
     * A horn (a fang, a thorn) from {@code base} along {@code dir} (unit), {@code len} long, {@code r} thick at its root
     * and drawn to a point, bending toward {@code bend} as it goes (its point pushed {@code bend} times its length that
     * way); {@code sides} round and {@code segs} long. Its colour runs from {@code root} to {@code tip} (soon); the texture
     * wraps round it, its V from 1 at the root to 0 at the point.
     */
    public static void horn(VertexConsumer c, PoseStack.Pose p, Vector3f base, Vector3f dir, Vector3f bend, float len, float r, int sides, int segs, int root,
                            int tip, int light) {
        // Two rings at a time (the one drawn from and the next), kept as numbers, and seven vectors to work them out
        // in, all kept from one horn to the next (a horn used to make three vectors for every point of it, then its own
        // working space each time; horns are drawn by the hundred a frame, one at a time, on the thread that draws)
        HornWork w = HORN.fit(sides);
        Vector3f s1 = across(dir, w.s1);
        w.ring(0, segs, sides, s1, base, dir, bend, len, r, w.pts0, w.nrm0);
        for (int i = 0; i < segs; i++) {
            w.ring(i + 1, segs, sides, s1, base, dir, bend, len, r, w.pts1, w.nrm1);
            float t0 = (float) i / segs, t1 = (float) (i + 1) / segs;
            // The root's colour only near the root: most of a horn is the colour of its point
            int c0 = blend(root, tip, 1 - (1 - t0) * (1 - t0) * (1 - t0)), c1 = blend(root, tip, 1 - (1 - t1) * (1 - t1) * (1 - t1));
            for (int s = 0; s < sides; s++) {
                float u0 = (float) s / sides, u1 = (float) (s + 1) / sides;
                corner(c, p, w.pts0, w.nrm0, s, u0, 1 - t0, c0, light);
                corner(c, p, w.pts0, w.nrm0, s + 1, u1, 1 - t0, c0, light);
                corner(c, p, w.pts1, w.nrm1, s + 1, u1, 1 - t1, c1, light);
                corner(c, p, w.pts1, w.nrm1, s, u0, 1 - t1, c1, light);
            }
            w.swap();
        }
    }

    /**
     * The flat end closing the root of a {@link #horn} drawn with the same {@code base}, {@code dir} and {@code r}
     * (and {@code sides}): an opaque horn seen from behind (one flying, or thrown) is hollow without it.
     */
    public static void hornBase(VertexConsumer c, PoseStack.Pose p, Vector3f base, Vector3f dir, float r, int sides, int argb, int light) {
        HornWork w = HORN.fit(sides);
        Vector3f s1 = across(dir, w.s1);
        w.ring(0, 1, sides, s1, base, dir, STRAIGHT, 1, r, w.pts0, w.nrm0);
        float nx = -dir.x, ny = -dir.y, nz = -dir.z;
        for (int s = 0; s < sides; s++) {
            // Each wedge a quad with its last corner doubled, wound to face back along -dir
            int o0 = 3 * s, o1 = 3 * (s + 1);
            RenderHelper.vertex(c, p, base.x, base.y, base.z, .5f, 1, argb, light, nx, ny, nz);
            RenderHelper.vertex(c, p, w.pts0[o1], w.pts0[o1 + 1], w.pts0[o1 + 2], (float) (s + 1) / sides, 1, argb, light, nx, ny, nz);
            RenderHelper.vertex(c, p, w.pts0[o0], w.pts0[o0 + 1], w.pts0[o0 + 2], (float) s / sides, 1, argb, light, nx, ny, nz);
            RenderHelper.vertex(c, p, w.pts0[o0], w.pts0[o0 + 1], w.pts0[o0 + 2], (float) s / sides, 1, argb, light, nx, ny, nz);
        }
    }

    /** Point {@code s} of a ring kept as numbers, with its normal. */
    private static void corner(VertexConsumer c, PoseStack.Pose p, float[] pts, float[] nrm, int s, float u, float v, int argb, int light) {
        int o = 3 * s;
        RenderHelper.vertex(c, p, pts[o], pts[o + 1], pts[o + 2], u, v, argb, light, nrm[o], nrm[o + 1], nrm[o + 2]);
    }

    private static final HornWork HORN = new HornWork();
    /** No bend (read, never written). */
    private static final Vector3f STRAIGHT = new Vector3f();

    /** A horn's working space: two rings of points and normals, and the vectors each ring is worked out in. */
    private static final class HornWork {
        float[] pts0 = {}, nrm0 = {}, pts1 = {}, nrm1 = {};
        final Vector3f at = new Vector3f(), tan = new Vector3f(), a = new Vector3f(), b = new Vector3f(), out = new Vector3f(), pos = new Vector3f(),
                tmp = new Vector3f(), s1 = new Vector3f();

        /** Room for rings of {@code sides}. */
        HornWork fit(int sides) {
            int n = 3 * (sides + 1);
            if (pts0.length < n) {
                pts0 = new float[n];
                nrm0 = new float[n];
                pts1 = new float[n];
                nrm1 = new float[n];
            }
            return this;
        }

        /** Ring {@code i} of {@code segs}: its points into {@code pts}, their normals into {@code nrm}. */
        void ring(int i, int segs, int sides, Vector3f s1, Vector3f base, Vector3f dir, Vector3f bend, float len, float r, float[] pts, float[] nrm) {
            float t = (float) i / segs;
            at.set(dir).mul(len * t).add(tmp.set(bend).mul(len * t * t)).add(base);
            tan.set(dir).add(tmp.set(bend).mul(2 * t)).normalize();
            a.set(s1).sub(tmp.set(tan).mul(s1.dot(tan))).normalize();
            b.set(tan).cross(a).normalize();
            float rad = r * (float) Math.pow(1 - t, .85f);
            for (int s = 0; s <= sides; s++) {
                float ang = s * Mth.TWO_PI / sides;
                out.set(a).mul(Mth.cos(ang)).add(tmp.set(b).mul(Mth.sin(ang)));
                pos.set(out).mul(rad).add(at);
                int o = 3 * s;
                pts[o] = pos.x;
                pts[o + 1] = pos.y;
                pts[o + 2] = pos.z;
                nrm[o] = out.x;
                nrm[o + 1] = out.y;
                nrm[o + 2] = out.z;
            }
        }

        void swap() {
            float[] t = pts0;
            pts0 = pts1;
            pts1 = t;
            t = nrm0;
            nrm0 = nrm1;
            nrm1 = t;
        }
    }

    /** {@code a} to {@code b} (alpha too). */
    public static int blend(int a, int b, float t) {
        t = Mth.clamp(t, 0, 1);
        int al = (int) Mth.lerp(t, a >>> 24, b >>> 24);
        return al << 24 | mix(a, b, t);
    }

    /**
     * A sphere round {@code centre}, {@code r} across, its texture wrapped round it once (turned by {@code turn}, 0 to
     * 1), from {@code v0} at its top to {@code v1} at its bottom of the latitudes (0 to 1: the whole of it). Faces out.
     */
    public static void sphere(VertexConsumer c, PoseStack.Pose p, Vector3f centre, float r, int rings, int segs, float turn, float lat0, float lat1, int argb,
                              int light) {
        // Neighbouring quads share their corners: the sines and cosines of each latitude and longitude are worked out once,
        // in rows kept from one sphere to the next
        if (sLat.length < rings + 1) {
            sLat = new float[rings + 1];
            sSth = new float[rings + 1];
            sCth = new float[rings + 1];
        }
        if (sLon.length < segs + 1) {
            sLon = new float[segs + 1];
            sCph = new float[segs + 1];
            sSph = new float[segs + 1];
        }
        float[] lat = sLat, sth = sSth, cth = sCth, lon = sLon, cph = sCph, sph = sSph;
        for (int i = 0; i <= rings; i++) {
            lat[i] = Mth.lerp((float) i / rings, lat0, lat1);
            float th = lat[i] * Mth.PI;
            sth[i] = Mth.sin(th);
            cth[i] = Mth.cos(th);
        }
        for (int s = 0; s <= segs; s++) {
            lon[s] = (float) s / segs;
            float ph = lon[s] * Mth.TWO_PI;
            cph[s] = Mth.cos(ph);
            sph[s] = Mth.sin(ph);
        }
        for (int i = 0; i < rings; i++) {
            for (int s = 0; s < segs; s++) {
                corner(c, p, centre, r, lat, sth, cth, lon, cph, sph, i, s, turn, argb, light);
                corner(c, p, centre, r, lat, sth, cth, lon, cph, sph, i, s + 1, turn, argb, light);
                corner(c, p, centre, r, lat, sth, cth, lon, cph, sph, i + 1, s + 1, turn, argb, light);
                corner(c, p, centre, r, lat, sth, cth, lon, cph, sph, i + 1, s, turn, argb, light);
            }
        }
    }

    private static float[] sLat = new float[17], sSth = new float[17], sCth = new float[17], sLon = new float[33], sCph = new float[33], sSph = new float[33];

    private static void corner(VertexConsumer c, PoseStack.Pose p, Vector3f centre, float r, float[] lat, float[] sth, float[] cth, float[] lon, float[] cph,
                               float[] sph, int i, int s, float turn, int argb, int light) {
        float nx = sth[i] * cph[s], ny = cth[i], nz = sth[i] * sph[s];
        RenderHelper.vertex(c, p, nx * r + centre.x, ny * r + centre.y, nz * r + centre.z, lon[s] + turn, lat[i], argb, light, nx, ny, nz);
    }

    /**
     * A flat ring from {@code r0} to {@code r1} round {@code centre} in the plane of {@code u} and {@code v}, facing
     * {@code u x v} (and the other way too if {@code both}): its texture wrapped round it {@code tiles} times along U,
     * running out from the middle along V (shifted by {@code flow}); colour {@code in} at its inner edge, {@code out}
     * at its outer.
     */
    public static void annulus(VertexConsumer c, PoseStack.Pose p, Vector3f centre, Vector3f u, Vector3f v, float r0, float r1, int segs, float tiles,
                               float turn, float flow, int in, int out, int light, boolean both) {
        // Worked out as numbers (each corner used to be three new vectors, four corners a quad)
        float nx = u.y * v.z - u.z * v.y, ny = u.z * v.x - u.x * v.z, nz = u.x * v.y - u.y * v.x;
        float k = org.joml.Math.invsqrt(nx * nx + ny * ny + nz * nz);
        nx *= k;
        ny *= k;
        nz *= k;
        for (int s = 0; s < segs; s++) {
            float a0 = s * Mth.TWO_PI / segs + turn, a1 = (s + 1) * Mth.TWO_PI / segs + turn;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            float tu0 = (float) s / segs * tiles, tu1 = (float) (s + 1) / segs * tiles;
            ring(c, p, centre, u, v, r0, c0, s0, tu0, -flow, in, light, nx, ny, nz);
            ring(c, p, centre, u, v, r1, c0, s0, tu0, 1 - flow, out, light, nx, ny, nz);
            ring(c, p, centre, u, v, r1, c1, s1, tu1, 1 - flow, out, light, nx, ny, nz);
            ring(c, p, centre, u, v, r0, c1, s1, tu1, -flow, in, light, nx, ny, nz);
            if (both) {
                ring(c, p, centre, u, v, r0, c1, s1, tu1, -flow, in, light, -nx, -ny, -nz);
                ring(c, p, centre, u, v, r1, c1, s1, tu1, 1 - flow, out, light, -nx, -ny, -nz);
                ring(c, p, centre, u, v, r1, c0, s0, tu0, 1 - flow, out, light, -nx, -ny, -nz);
                ring(c, p, centre, u, v, r0, c0, s0, tu0, -flow, in, light, -nx, -ny, -nz);
            }
        }
    }

    /** A corner of an annulus: {@code r} out from {@code centre} at the angle whose cosine and sine are given, in the plane of {@code u} and {@code v}. */
    private static void ring(VertexConsumer c, PoseStack.Pose p, Vector3f centre, Vector3f u, Vector3f v, float r, float cos, float sin, float tu, float tv,
                             int argb, int light, float nx, float ny, float nz) {
        float a = cos * r, b = sin * r;
        RenderHelper.vertex(c, p, u.x * a + v.x * b + centre.x, u.y * a + v.y * b + centre.y, u.z * a + v.z * b + centre.z, tu, tv, argb, light, nx, ny, nz);
    }

    /** A square of the whole texture in the plane of {@code u} and {@code v} round {@code centre}, {@code size} across, both faces. */
    public static void plate(VertexConsumer c, PoseStack.Pose p, Vector3f centre, Vector3f u, Vector3f v, float size, int argb, int light) {
        float h = size * .5f;
        float ux = u.x * h, uy = u.y * h, uz = u.z * h, vx = v.x * h, vy = v.y * h, vz = v.z * h;
        float nx = u.y * v.z - u.z * v.y, ny = u.z * v.x - u.x * v.z, nz = u.x * v.y - u.y * v.x;
        float k = org.joml.Math.invsqrt(nx * nx + ny * ny + nz * nz);
        nx *= k;
        ny *= k;
        nz *= k;
        float ax = centre.x - ux - vx, ay = centre.y - uy - vy, az = centre.z - uz - vz;
        float bx = centre.x + ux - vx, by = centre.y + uy - vy, bz = centre.z + uz - vz;
        float dx = centre.x + ux + vx, dy = centre.y + uy + vy, dz = centre.z + uz + vz;
        float ex = centre.x - ux + vx, ey = centre.y - uy + vy, ez = centre.z - uz + vz;
        RenderHelper.vertex(c, p, ax, ay, az, 0, 1, argb, light, nx, ny, nz);
        RenderHelper.vertex(c, p, bx, by, bz, 1, 1, argb, light, nx, ny, nz);
        RenderHelper.vertex(c, p, dx, dy, dz, 1, 0, argb, light, nx, ny, nz);
        RenderHelper.vertex(c, p, ex, ey, ez, 0, 0, argb, light, nx, ny, nz);
        RenderHelper.vertex(c, p, ex, ey, ez, 0, 0, argb, light, -nx, -ny, -nz);
        RenderHelper.vertex(c, p, dx, dy, dz, 1, 0, argb, light, -nx, -ny, -nz);
        RenderHelper.vertex(c, p, bx, by, bz, 1, 1, argb, light, -nx, -ny, -nz);
        RenderHelper.vertex(c, p, ax, ay, az, 0, 1, argb, light, -nx, -ny, -nz);
    }

    /**
     * A quad through four points with their texture coordinates, its first two corners {@code argbA}, its last two
     * {@code argbB}.
     */
    public static void quad(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, Vector3f d, Vector3f e, float ua, float va, float ub, float vb, float ud,
                            float vd, float ue, float ve, int argbA, int argbB, int light, Vector3f n) {
        // A flat face: its normal is carried through the pose once for its four corners
        RenderHelper.face(c, p, a, b, d, e, ua, va, ub, vb, ud, vd, ue, ve, argbA, argbB, light, n.x, n.y, n.z);
    }

    /** A quad seen from both sides (for light, which is culled): once, then the other way round. */
    public static void quad2(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, Vector3f d, Vector3f e, float ua, float va, float ub, float vb, float ud,
                             float vd, float ue, float ve, int argbA, int argbB, int light) {
        quad2(c, p, a, b, d, e, ua, va, ub, vb, ud, vd, ue, ve, argbA, argbB, light, QUAD2);
    }

    private static final Vector3f QUAD2 = new Vector3f();

    /** {@link #quad2} working its normal out in {@code work} (one vector for a whole grid of quads, not one each). */
    public static void quad2(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, Vector3f d, Vector3f e, float ua, float va, float ub, float vb, float ud,
                             float vd, float ue, float ve, int argbA, int argbB, int light, Vector3f work) {
        Vector3f n = work.set(b).sub(a).cross(e.x - a.x, e.y - a.y, e.z - a.z);
        n = n.lengthSquared() < 1.0E-12f ? UP : n.normalize();
        quad(c, p, a, b, d, e, ua, va, ub, vb, ud, vd, ue, ve, argbA, argbB, light, n);
        RenderHelper.face(c, p, e, d, b, a, ue, ve, ud, vd, ub, vb, ua, va, argbB, argbA, light, -n.x, -n.y, -n.z);
    }

    /** A glow lying on the ground at {@code (x, y, z)}, {@code size} across, facing up (seen from above). */
    public static void pool(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, float size, float spin, int argb, int light) {
        float h = size * .5f;
        float cs = Mth.cos(spin) * h, sn = Mth.sin(spin) * h;
        RenderHelper.vertex(c, p, x - cs + sn, y, z - sn - cs, 0, 0, argb, light, 0, 1, 0);
        RenderHelper.vertex(c, p, x - cs - sn, y, z - sn + cs, 0, 1, argb, light, 0, 1, 0);
        RenderHelper.vertex(c, p, x + cs - sn, y, z + sn + cs, 1, 1, argb, light, 0, 1, 0);
        RenderHelper.vertex(c, p, x + cs + sn, y, z + sn - cs, 1, 0, argb, light, 0, 1, 0);
    }

    /** A jagged line from {@code a} to {@code b}: {@code n} points, each pushed aside up to {@code rough} of the length (none at the ends). */
    public static Vector3f[] jagged(Vector3f a, Vector3f b, int n, float rough, int seed) {
        Vector3f d = new Vector3f(b).sub(a);
        float len = d.length();
        Vector3f s1 = across(new Vector3f(d).normalize());
        Vector3f s2 = new Vector3f(d).normalize().cross(s1).normalize();
        Vector3f[] pts = new Vector3f[n];
        for (int i = 0; i < n; i++) {
            float t = (float) i / (n - 1);
            float k = i == 0 || i == n - 1 ? 0 : rough * len * Mth.sin(t * Mth.PI) * .5f;
            float ox = (hash(seed + i * 7) * 2 - 1) * k, oy = (hash(seed + i * 11) * 2 - 1) * k;
            pts[i] = new Vector3f(a).lerp(b, t).add(new Vector3f(s1).mul(ox)).add(new Vector3f(s2).mul(oy));
        }
        return pts;
    }

    /**
     * A quad through {@code a, b, d, e} (in order round it) wound to face {@code out} (light is culled: seen only from
     * the side it faces), its corners' texture coordinates and colours given in the same order.
     */
    public static void faced(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, Vector3f d, Vector3f e, float[] uv, int ca, int cb, int cd, int ce,
                             int light, Vector3f out) {
        // Its normal worked out in a vector kept for it (two new ones a quad, before)
        Vector3f n = FACED.set(b).sub(a).cross(d.x - a.x, d.y - a.y, d.z - a.z);
        if (n.lengthSquared() < 1.0E-14f) {
            n.set(d).sub(b).cross(e.x - b.x, e.y - b.y, e.z - b.z);
        }
        boolean flip = n.dot(out) < 0;
        if (n.lengthSquared() < 1.0E-14f) {
            n.set(out);
        } else {
            n.normalize();
        }
        if (flip) {
            n.negate();
            WaterMesh.put(c, p, a, uv[0], uv[1], ca, light, n);
            WaterMesh.put(c, p, e, uv[6], uv[7], ce, light, n);
            WaterMesh.put(c, p, d, uv[4], uv[5], cd, light, n);
            WaterMesh.put(c, p, b, uv[2], uv[3], cb, light, n);
        } else {
            WaterMesh.put(c, p, a, uv[0], uv[1], ca, light, n);
            WaterMesh.put(c, p, b, uv[2], uv[3], cb, light, n);
            WaterMesh.put(c, p, d, uv[4], uv[5], cd, light, n);
            WaterMesh.put(c, p, e, uv[6], uv[7], ce, light, n);
        }
    }


    private static final Vector3f FACED = new Vector3f();

    /** A box round {@code centre}, its half-extents along three axes. */
    public static void box(VertexConsumer c, PoseStack.Pose p, Vector3f centre, Vector3f hx, Vector3f hy, Vector3f hz, int argb, int light) {
        // Its corners and each face's middle worked out in vectors kept for them (fourteen new ones a box, before)
        Vector3f[] k = BOX;
        for (int i = 0; i < 8; i++) {
            float sx = (i & 1) == 0 ? -1 : 1, sy = (i & 2) == 0 ? -1 : 1, sz = (i & 4) == 0 ? -1 : 1;
            k[i].set(centre).add(hx.x * sx, hx.y * sx, hx.z * sx).add(hy.x * sy, hy.y * sy, hy.z * sy).add(hz.x * sz, hz.y * sz, hz.z * sz);
        }
        for (int[] q : BOX_FACES) {
            Vector3f mid = BOX_MID.set(k[q[0]]).add(k[q[1]]).add(k[q[2]]).add(k[q[3]]).mul(.25f);
            faced(c, p, k[q[0]], k[q[1]], k[q[2]], k[q[3]], BOX_UV, argb, argb, argb, argb, light, mid.sub(centre));
        }
    }

    private static final Vector3f[] BOX = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f(),
            new Vector3f()};
    private static final Vector3f BOX_MID = new Vector3f();
    private static final int[][] BOX_FACES = {{0, 4, 6, 2}, {5, 1, 3, 7}, {4, 5, 7, 6}, {1, 0, 2, 3}, {2, 6, 7, 3}, {0, 1, 5, 4}};
    private static final float[] BOX_UV = {0, 1, 1, 1, 1, 0, 0, 0};

}
