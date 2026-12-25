package com.waylays.arcanes.client.render.nexus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.SpellRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Where a picture of the film is drawn: its place, its buffers, its eye, and its light, which is worked out here for each corner of each face: the light of the day while there is any, the Nexus, what
 * flashes. All is handed over as bright as can be, already lit. The place itself is lit alike, on the picture (shaders/post/nexus_dark, see {@link #uniforms}).
 */
final class Stage {
    static final int FULL = 0xF000F0;

    final PoseStack ps;
    final PoseStack.Pose p;
    final MultiBufferSource b;
    final Place place;
    final float t;
    /** The eye, and its right and up. */
    final Vector3f eye, right, up;
    /** Which way it looks, and how far off is what it looks at. */
    final Vector3f on;
    final float far;
    final float day, heart, flash, dusk;
    /** How high the middle of the Nexus is. */
    final float high;
    final float hr, hg, hb;
    /** A little more light, for whoever plays: one has to see them. */
    float fill;
    /** A light of its own, from before and above, for what is seen elsewhere (see Visions). */
    float noon;

    Stage(PoseStack ps, MultiBufferSource b, Place place, float t, Vector3f eye, Vector3f to) {
        this.ps = ps;
        this.p = ps.last();
        this.b = b;
        this.place = place;
        this.t = t;
        this.eye = eye;
        this.far = to.distance(eye);
        this.on = new Vector3f(to).sub(eye).normalize();
        this.right = new Vector3f(on).cross(0, 1, 0).normalize();
        this.up = new Vector3f(right).cross(on);
        this.day = Film.day(t);
        this.heart = Film.nexus(t);
        this.flash = Film.flash(t);
        this.high = Film.high(t);
        // Once all is dark the eye gets used to it a little; and more once they are black, for them to be seen on it
        this.dusk = Mth.lerp(Film.on(t, 30.6f, Film.CRACK), .05f, .24f) + .10f * Film.on(t, Film.THROWN, 36) + .22f * Film.on(t, 90, Film.HUSH) + .12f * Film.on(t, Film.DROP, Film.DROP + 1);
        // A cold light, next to white: what it gives has no colour of its own
        hr = .84f;
        hg = .88f;
        hb = 1;
    }

    static ResourceLocation tex(String name) {
        return ArcanesOublies.id("textures/entity/nexus/" + name + ".png");
    }

    VertexConsumer solid(ResourceLocation t) {
        return b.getBuffer(RenderType.entityCutoutNoCull(t));
    }

    VertexConsumer veil(ResourceLocation t) {
        return b.getBuffer(SpellRenderTypes.veil(t));
    }

    VertexConsumer glow(ResourceLocation t) {
        return b.getBuffer(SpellRenderTypes.glow(t));
    }

    /** {@code argb} as it is seen at (x, y, z) on a face turned to (nx, ny, nz). */
    int lit(int argb, float x, float y, float z, float nx, float ny, float nz) {
        float dx = -x, dy = high - y, dz = -z, d = Mth.sqrt(dx * dx + dy * dy + dz * dz) + .001f;
        float turned = Math.max(0, (nx * dx + ny * dy + nz * dz) / d) * .8f + .2f, k = heart * turned * 2.3f / (1 + d * d / 60);
        float low = dusk + fill, r = low * .86f + k * hr, g = low * .89f + k * hg, l = low + k * hb;
        float sun = day * place.day * (.72f + .28f * Math.max(0, ny) + .10f * nx * nx);
        r += sun;
        g += sun;
        l += sun;
        if (noon > 0) {
            float key = noon * (.40f + .60f * Math.max(0, nx * .37f + ny * .74f + nz * .56f));
            r += key;
            g += key;
            l += key;
        }
        float f = flash * (.5f + .5f * turned) / (1 + d / 26);
        r += f;
        g += f * .92f;
        l += f;
        return argb & 0xFF000000 | c((argb >> 16 & 255) * r) << 16 | c((argb >> 8 & 255) * g) << 8 | c((argb & 255) * l);
    }

    /** Past white it rolls over instead of being cut. */
    private static int c(float v) {
        return (int) (v < 190 ? v : 190 + 65 * (1 - (float) Math.exp((190 - v) / 65)));
    }

    /** A face of four corners in turn, each lit for itself. */
    void quad(VertexConsumer c, Vector3f a, Vector3f b, Vector3f d, Vector3f e, float ua, float va, float ub, float vb, float ud, float vd, float ue, float ve, int argb, float nx, float ny, float nz) {
        corner(c, a, ua, va, lit(argb, a.x, a.y, a.z, nx, ny, nz));
        corner(c, b, ub, vb, lit(argb, b.x, b.y, b.z, nx, ny, nz));
        corner(c, d, ud, vd, lit(argb, d.x, d.y, d.z, nx, ny, nz));
        corner(c, e, ue, ve, lit(argb, e.x, e.y, e.z, nx, ny, nz));
    }

    /** The same, its own light, with a place in the picture for each corner. */
    void flat(VertexConsumer c, Vector3f a, Vector3f b, Vector3f d, Vector3f e, float ua, float va, float ub, float vb, float ud, float vd, float ue, float ve, int ca, int cb, int cd, int ce) {
        corner(c, a, ua, va, ca);
        corner(c, b, ub, vb, cb);
        corner(c, d, ud, vd, cd);
        corner(c, e, ue, ve, ce);
    }

    /** The same, its own light: the colours as they are. */
    void bare(VertexConsumer c, Vector3f a, Vector3f b, Vector3f d, Vector3f e, float u0, float v0, float u1, float v1, int ca, int cb, int cd, int ce) {
        corner(c, a, u0, v1, ca);
        corner(c, b, u1, v1, cb);
        corner(c, d, u1, v0, cd);
        corner(c, e, u0, v0, ce);
    }

    void corner(VertexConsumer c, Vector3f a, float u, float v, int argb) {
        RenderHelper.vertex(c, p, a.x, a.y, a.z, u, v, argb, FULL, 0, 1, 0);
    }

    /** A picture that faces the eye, {@code half} to its sides, turned by {@code turn}. */
    void sprite(VertexConsumer c, float x, float y, float z, float half, float turn, int argb) {
        float s = Mth.sin(turn) * half, k = Mth.cos(turn) * half;
        float ax = right.x * k + up.x * s, ay = right.y * k + up.y * s, az = right.z * k + up.z * s, bx = up.x * k - right.x * s, by = up.y * k - right.y * s, bz = up.z * k - right.z * s;
        RenderHelper.vertex(c, p, x - ax - bx, y - ay - by, z - az - bz, 0, 1, argb, FULL, 0, 1, 0);
        RenderHelper.vertex(c, p, x + ax - bx, y + ay - by, z + az - bz, 1, 1, argb, FULL, 0, 1, 0);
        RenderHelper.vertex(c, p, x + ax + bx, y + ay + by, z + az + bz, 1, 0, argb, FULL, 0, 1, 0);
        RenderHelper.vertex(c, p, x - ax + bx, y - ay + by, z - az + bz, 0, 0, argb, FULL, 0, 1, 0);
    }

    static int seen(int rgb, float k) {
        return (int) (255 * Mth.clamp(k, 0, 1)) << 24 | rgb & 0xFFFFFF;
    }

    static int mix(int a, int b, float t) {
        t = Mth.clamp(t, 0, 1);
        int out = 0;
        for (int s = 0; s < 32; s += 8) {
            out |= (int) Mth.lerp(t, a >>> s & 255, b >>> s & 255) << s;
        }
        return out;
    }
}
