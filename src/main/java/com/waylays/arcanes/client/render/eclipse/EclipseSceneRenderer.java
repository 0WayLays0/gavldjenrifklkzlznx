package com.waylays.arcanes.client.render.eclipse;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.ElementFx;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.WaterViews;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.eclipse.EclipseScene;
import com.waylays.arcanes.entity.eclipse.EclipseTimes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** What is seen round whoever calls the Eclipse Frame: rings of light on the ground, threads of it drawn in to the sun, the blow of its waking. */
public class EclipseSceneRenderer extends EntityRenderer<EclipseScene> {
    private static final int FULL = 0xF000F0, COLD = 0x8CD8FF, WHITE = 0xE8F8FF;
    private static final Vector3f X = new Vector3f(1, 0, 0), Z = new Vector3f(0, 0, 1);

    public EclipseSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(EclipseScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(EclipseScene e, float yaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        float age = e.age(pt);
        LivingEntity bearer = e.bearer();
        if (bearer == null) {
            return;
        }
        trail(e, bearer, pt, ps, out);
        arms(e, bearer, pt, ps, out);
        if (e.ending() || age > EclipseTimes.WHOLE + 16) {
            return;
        }
        SceneBuffers b = SceneBuffers.begin();
        Vec3 off = bearer.getPosition(pt).subtract(e.getPosition(pt));
        ps.pushPose();
        ps.translate(off.x, off.y + .03, off.z);
        PoseStack.Pose p = ps.last();
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, pt);
        float in = BossMesh.ramp(age, 0, 8) * (1 - BossMesh.ramp(age, EclipseTimes.WHOLE - 6, EclipseTimes.WHOLE)), high = bearer.getBbHeight();
        if (in > 0) {
            // A black disc ringed with light under their feet, a second ring that climbs as the pieces do
            ring(b, p, 0, 1.15f, 1.55f, age * .03f, COLD, .75f * in);
            ring(b, p, 0, 1.75f, 1.95f, -age * .02f, WHITE, .35f * in);
            ring(b, p, high * Mth.clamp((age - 12) / 62, 0, 1.05f), .95f, 1.2f, age * .08f, WHITE, .55f * in * BossMesh.ramp(age, 12, 18));
            Vector3f sun = new Vector3f(0, high * .68f, 0);
            for (int i = 0; i < 16; i++) {
                float t = (age * .045f + BossMesh.hash(i * 7 + 3)) % 1, a = i * 2.399f + BossMesh.hash(i) * .6f, r = 3.4f * (1 - t) * (1 - t) + .35f, h = (BossMesh.hash(i * 5 + 1) - .35f) * 2.4f * (1 - t);
                Vector3f head = new Vector3f(Mth.cos(a + t) * r, sun.y + h, Mth.sin(a + t) * r), way = new Vector3f(sun).sub(head).normalize();
                Vector3f tail = new Vector3f(head).sub(new Vector3f(way).mul(.35f + .5f * (1 - t))), wide = new Vector3f(way).cross(0, 1, 0).normalize().mul(.018f);
                BossMesh.quad2(BossMesh.light(b, BossMesh.GLOW), p, new Vector3f(tail).sub(wide), new Vector3f(head).sub(wide), new Vector3f(head).add(wide), new Vector3f(tail).add(wide), .5f, .5f, .5f, .5f, .5f, .5f, .5f, .5f,
                        BossMesh.glow(COLD, 0), BossMesh.glow(WHITE, .9f * in * Mth.sin(t * Mth.PI)), FULL, new Vector3f());
            }
        }
        float t = (age - EclipseTimes.WHOLE) / 14;
        if (t > 0 && t < 1) {
            float wide = 1 - (1 - t) * (1 - t), k = 1 - t;
            ring(b, p, .05f, 5.6f * wide, 6.4f * wide + .3f, 0, WHITE, k);
            ring(b, p, high * .68f, 3.2f * wide, 3.5f * wide + .2f, 0, COLD, .8f * k * k);
            ElementFx.bloom(ps, b, view, new Vector3f(0, high * .68f, 0), 5 * (.4f + wide), COLD, .7f * k * k);
        }
        ps.popPose();
        b.flush(out);
    }

    /** What its arms let loose: a line of light from a palm (or both), the burning of the sun, the shield. */
    private void arms(EclipseScene e, LivingEntity bearer, float pt, PoseStack ps, MultiBufferSource out) {
        float t = e.sinceFired(pt), sun = e.sun(pt), shield = e.shielded(pt);
        boolean shot = t >= 0 && t < 7;
        if (!shot && sun < 0 && shield <= 0) {
            return;
        }
        SceneBuffers b = SceneBuffers.begin();
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, pt);
        Vec3 from = e.getPosition(pt);
        Vector3f end = e.end().subtract(from).toVector3f();
        if (shot) {
            float k = 1 - t / 7, wide = (e.both() ? .16f : .075f) * (.4f + .6f * k);
            for (int i = 0; i < 2; i++) {
                if (e.fired(i == 0)) {
                    Vector3f palm = EclipseArms.palm(bearer, i == 0, pt).subtract(from).toVector3f();
                    beam(b, ps.last(), palm, end, wide * 2.6f, COLD, .55f * k * k);
                    beam(b, ps.last(), palm, end, wide, WHITE, k);
                    ElementFx.bloom(ps, b, view, palm, (e.both() ? 1.1f : .6f) * k, COLD, k);
                }
            }
            float big = e.both() ? 2.6f : .9f;
            ElementFx.bloom(ps, b, view, end, big * (1.2f - .5f * k), COLD, .9f * k);
            ElementFx.bloom(ps, b, view, end, big * .45f, WHITE, k);
        }
        if (sun >= 0) {
            Vector3f breast = EclipseArms.breast(bearer, pt).subtract(from).toVector3f();
            float gather = BossMesh.ramp(sun, 0, EclipseScene.SUN_GATHERS), on = BossMesh.ramp(sun, EclipseScene.SUN_GATHERS - 1, EclipseScene.SUN_GATHERS + 2) * (1 - BossMesh.ramp(sun, EclipseScene.SUN_GATHERS + EclipseScene.SUN_BURNS - 5, EclipseScene.SUN_GATHERS + EclipseScene.SUN_BURNS));
            float beat = 1 + .10f * Mth.sin(sun * 2.7f) + .06f * Mth.sin(sun * 6.1f);
            ElementFx.bloom(ps, b, view, breast, (2.4f - 1.5f * gather) * (1 - on) + 1.5f * on * beat, COLD, .25f + .75f * gather);
            if (on > 0) {
                beam(b, ps.last(), breast, end, .52f * on * beat, COLD, .45f);
                beam(b, ps.last(), breast, end, .24f * on * beat, 0xBDE8FF, .85f);
                beam(b, ps.last(), breast, end, .11f * on, WHITE, 1);
                coil(b, ps.last(), breast, end, .34f * on, sun);
                ElementFx.bloom(ps, b, view, end, 2.6f * on * beat, COLD, .9f);
                ElementFx.bloom(ps, b, view, end, 1.1f * on, WHITE, 1);
            }
        }
        if (shield > 0) {
            Vec3 at = bearer.getPosition(pt).subtract(from).add(0, bearer.getBbHeight() * .52, 0);
            float r = bearer.getBbHeight() * .78f * (.6f + .4f * shield), age = e.age(pt);
            boolean own = com.waylays.arcanes.client.render.steam.SteamArms.firstPerson(bearer);
            shell(b, ps.last(), at.toVector3f(), r, age, shield * (own ? .30f : 1));
        }
        b.flush(out);
    }

    /** A line of light from one place to another, soft at its sides: four sheets crossed on it. */
    private static void beam(MultiBufferSource b, PoseStack.Pose p, Vector3f from, Vector3f to, float wide, int rgb, float k) {
        Vector3f way = new Vector3f(to).sub(from);
        if (way.lengthSquared() < 1.0E-4f || k <= .01f) {
            return;
        }
        way.normalize();
        Vector3f u = BossMesh.across(way), v = new Vector3f(way).cross(u).normalize();
        for (int i = 0; i < 4; i++) {
            float a = i * Mth.PI / 4;
            Vector3f w = new Vector3f(u).mul(Mth.cos(a) * wide).add(new Vector3f(v).mul(Mth.sin(a) * wide));
            int c = BossMesh.glow(rgb, k * .6f);
            BossMesh.quad2(BossMesh.light(b, BossMesh.GLOW), p, new Vector3f(from).sub(w), new Vector3f(to).sub(w), new Vector3f(to).add(w), new Vector3f(from).add(w), 0, .5f, 0, .5f, 1, .5f, 1, .5f, c, c, FULL, new Vector3f());
        }
    }

    /** Two threads wound about the sun's light, that run along it. */
    private static void coil(MultiBufferSource b, PoseStack.Pose p, Vector3f from, Vector3f to, float r, float t) {
        Vector3f way = new Vector3f(to).sub(from);
        float l = way.length();
        way.normalize();
        Vector3f u = BossMesh.across(way), v = new Vector3f(way).cross(u).normalize();
        int n = Mth.clamp((int) (l * 2.5f), 4, 90);
        for (int s = 0; s < 2; s++) {
            Vector3f last = null;
            for (int i = 0; i <= n; i++) {
                float d = l * i / n, a = d * 1.5f - t * 1.1f + s * Mth.PI, w = r * Math.min(1, d * .8f) * (1 + .25f * Mth.sin(d * 2.1f + t));
                Vector3f at = new Vector3f(way).mul(d).add(new Vector3f(u).mul(Mth.cos(a) * w)).add(new Vector3f(v).mul(Mth.sin(a) * w)).add(from);
                if (last != null) {
                    beam(b, p, last, at, .035f, WHITE, .9f);
                }
                last = at;
            }
        }
    }

    /** The shield: a globe of six-sided cells, bright where it turns away from the eye, a wave of light that climbs over it. */
    private static void shell(MultiBufferSource b, PoseStack.Pose p, Vector3f at, float r, float t, float k) {
        int rows = 9;
        for (int i = 0; i < rows; i++) {
            float lat = Mth.PI * (i + .5f) / rows - Mth.HALF_PI, ring = Mth.cos(lat);
            int n = Math.max(3, Math.round(16 * ring));
            for (int j = 0; j < n; j++) {
                float lon = (j + (i % 2) * .5f) * Mth.TWO_PI / n + t * .006f, wave = .5f + .5f * Mth.sin(lat * 3 - t * .22f), size = r * Mth.PI / rows * .53f;
                Vector3f out = new Vector3f(ring * Mth.cos(lon), Mth.sin(lat), ring * Mth.sin(lon)), u = new Vector3f(-Mth.sin(lon), 0, Mth.cos(lon)), v = new Vector3f(out).cross(u).normalize(), mid = new Vector3f(out).mul(r).add(at);
                for (int s = 0; s < 6; s++) {
                    float a = s * Mth.PI / 3 + Mth.PI / 6, c = a + Mth.PI / 3;
                    Vector3f a1 = cell(mid, u, v, a, size), c1 = cell(mid, u, v, c, size), a0 = cell(mid, u, v, a, size * .80f), c0 = cell(mid, u, v, c, size * .80f);
                    BossMesh.quad2(BossMesh.light(b, BossMesh.GLOW), p, a0, a1, c1, c0, .5f, .5f, .5f, .5f, .5f, .5f, .5f, .5f, BossMesh.glow(COLD, .06f * k), BossMesh.glow(WHITE, (.16f + .34f * wave * wave) * k), FULL, new Vector3f());
                }
                BossMesh.plate(BossMesh.light(b, BossMesh.GLOW), p, mid, u, v, size * 2.2f, BossMesh.glow(COLD, (.05f + .12f * wave) * k), FULL);
            }
        }
    }

    private static Vector3f cell(Vector3f mid, Vector3f u, Vector3f v, float a, float r) {
        return new Vector3f(u).mul(Mth.cos(a) * r).add(new Vector3f(v).mul(Mth.sin(a) * r)).add(mid);
    }

    /** What its thrusters leave where it went: two streams, that widen, tear and fade as they are left behind. */
    private static void trail(EclipseScene e, LivingEntity bearer, float pt, PoseStack ps, MultiBufferSource out) {
        float fast = Math.max(e.fast(pt), Math.min(1, e.trail.size() / 40f)), there = BossMesh.ramp(e.fast(pt), .12f, .45f);
        if (e.trail.size() < 3 || there <= 0) {
            return;
        }
        Vec3 from = e.getPosition(pt), look = bearer.getViewVector(pt);
        List<Vector3f> at = new ArrayList<>();
        // From behind their boots, as they lie along their way
        at.add(bearer.getPosition(pt).add(0, .95, 0).subtract(look.scale(1.5)).subtract(from).toVector3f());
        int n = 0;
        for (Vec3 p : e.trail) {
            if (n++ > 1) {
                at.add(p.add(0, .95, 0).subtract(look.scale(.6)).subtract(from).toVector3f());
            }
        }
        SceneBuffers b = SceneBuffers.begin();
        VertexConsumer c = EclipseJet.of(b);
        for (int s = -1; s <= 1; s += 2) {
            int burn = EclipseJet.look(.30f + .15f * fast, e.heat() / 100, s < 0 ? .2f : .7f, .55f * there);
            for (int i = 0; i + 1 < at.size(); i++) {
                Vector3f a = at.get(i), d = at.get(i + 1), way = new Vector3f(d).sub(a);
                if (way.lengthSquared() < 1.0E-4f) {
                    continue;
                }
                way.normalize();
                Vector3f side = BossMesh.across(way), up = new Vector3f(way).cross(side).normalize();
                float v0 = .12f + .88f * i / (at.size() - 1), v1 = .12f + .88f * (i + 1) / (at.size() - 1), w0 = .20f + .45f * v0, w1 = .20f + .45f * v1;
                for (Vector3f wide : new Vector3f[]{side, up}) {
                    Vector3f face = new Vector3f(way).cross(wide).normalize();
                    corner(c, ps.last(), a, side, s, wide, -w0, 0, v0, burn, face);
                    corner(c, ps.last(), d, side, s, wide, -w1, 0, v1, burn, face);
                    corner(c, ps.last(), d, side, s, wide, w1, 1, v1, burn, face);
                    corner(c, ps.last(), a, side, s, wide, w0, 1, v0, burn, face);
                }
            }
        }
        b.flush(out);
    }

    private static void corner(VertexConsumer c, PoseStack.Pose p, Vector3f at, Vector3f side, int s, Vector3f wide, float w, float u, float v, int look, Vector3f n) {
        RenderHelper.vertex(c, p, at.x + side.x * s * .13f + wide.x * w, at.y + side.y * s * .13f + wide.y * w, at.z + side.z * s * .13f + wide.z * w, u, v, look, FULL, n.x, n.y, n.z);
    }

    private static void ring(MultiBufferSource b, PoseStack.Pose p, float y, float r0, float r1, float turn, int rgb, float k) {
        BossMesh.annulus(BossMesh.light(b, BossMesh.RING), p, new Vector3f(0, y, 0), X, Z, r0, r1, 40, 3, turn, 0, BossMesh.glow(rgb, k), BossMesh.glow(rgb, 0), FULL, true);
    }

    @Override
    public ResourceLocation getTextureLocation(EclipseScene e) {
        return BossMesh.GLOW;
    }
}
