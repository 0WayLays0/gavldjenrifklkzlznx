package com.waylays.arcanes.client.render.steam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.ElementFx;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.WaterViews;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.steam.LegScene;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** What the Galvanic Leg leaves in the air: the lightning it stepped along, the ring under a spring, the arc of a kick. The leg itself: {@link LegLayer}. */
public class LegSceneRenderer extends EntityRenderer<LegScene> {
    private static final int FULL = 0xF000F0;

    public LegSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(LegScene e) {
        return BossMesh.GLOW;
    }

    @Override
    public boolean shouldRender(LegScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(LegScene e, float entityYaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        SceneBuffers b = SceneBuffers.begin();
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, pt);
        Vec3 origin = e.getPosition(pt);
        float dash = e.sinceDash(pt), spring = e.sinceSpring(pt), kick = e.sinceKick(pt);
        if (dash >= 0 && dash < LegScene.DASH_SHOWN) {
            step(ps, b, view, e.from().subtract(origin).toVector3f(), e.to().subtract(origin).toVector3f(), dash, e.seed());
        }
        if (spring >= 0 && spring < LegScene.SPRING_SHOWN) {
            ring(ps, b, view, e.where().subtract(origin).toVector3f().add(0, .06f, 0), e.how() == LegScene.IN_AIR ? .9f : 1.6f + 3.2f * e.force(), spring / LegScene.SPRING_SHOWN, e.how() != LegScene.IN_AIR, e.seed());
        }
        LivingEntity bearer = e.bearer();
        if (bearer != null && kick >= 1 && kick < 11) {
            arc(ps, b, view, bearer, bearer.getPosition(pt).subtract(origin).toVector3f(), kick, e.dives(), e.seed(), pt);
        }
        b.flush(out);
        super.render(e, entityYaw, pt, ps, out, light);
    }

    /** Lightning along the step: struck three times, each another way, then what is left of it. */
    private static void step(PoseStack ps, SceneBuffers b, WaterMesh.View view, Vector3f from, Vector3f to, float t, int seed) {
        float left = 1 - BossMesh.ramp(t, 2, LegScene.DASH_SHOWN);
        int beat = (int) (Math.min(t, 6) / 1.6f), n = Math.max(6, (int) (from.distance(to) * 2.2f));
        LegRig.bolt(ps, b, view.eye(), from, to, seed + beat * 101, .060f, left, n);
        for (int i = 0; i < 3; i++) {
            float up = (i - 1) * .55f;
            LegRig.bolt(ps, b, view.eye(), new Vector3f(from).add(0, up, 0), new Vector3f(to).add(0, up * .6f, 0), seed + beat * 57 + i * 13 + 5, .026f, left * .75f, n + 3);
        }
        // Branches that go to ground
        for (int i = 0; i < 6; i++) {
            float k = (i + .5f) / 6;
            Vector3f p = new Vector3f(from).lerp(to, k), q = new Vector3f(p).add((BossMesh.hash(seed + beat * 7 + i) - .5f) * 2.4f, -.85f, (BossMesh.hash(seed + beat * 11 + i) - .5f) * 2.4f);
            LegRig.bolt(ps, b, view.eye(), p, q, seed + beat * 31 + i * 3, .018f, left * left * .8f, 5);
        }
        ElementFx.bloom(ps, b, view, from, 1.1f * (1 + t * .08f), LegRig.STORM, .8f * left * left);
        ElementFx.bloom(ps, b, view, to, 1.5f * (1 - .4f * t / LegScene.DASH_SHOWN), LegRig.STORM, left);
        ring(ps, b, view, new Vector3f(from).add(0, -.84f, 0), 1.5f, t / LegScene.DASH_SHOWN, true, seed + 3);
        ring(ps, b, view, new Vector3f(to).add(0, -.84f, 0), 2.0f, t / LegScene.DASH_SHOWN, true, seed + 4);
    }

    /** A ring that opens along the ground, small lightning running out in it. */
    private static void ring(PoseStack ps, SceneBuffers b, WaterMesh.View view, Vector3f at, float wide, float t, boolean arcs, int seed) {
        float r = wide * (1 - (1 - t) * (1 - t)), left = (1 - t) * (1 - t);
        BossMesh.annulus(BossMesh.light(b, BossMesh.DISC), ps.last(), at, new Vector3f(1, 0, 0), new Vector3f(0, 0, 1), Math.max(0, r - .10f - .25f * (1 - t)), r, 40, 1, 0, 0, BossMesh.glow(LegRig.STORM, .15f * left), BossMesh.glow(LegRig.PALE, .95f * left), FULL, true);
        if (arcs) {
            int beat = (int) (t * 6);
            for (int i = 0; i < 9; i++) {
                float a = i * Mth.TWO_PI / 9 + BossMesh.hash(seed + i + beat * 17) * .6f, in = r * .35f;
                LegRig.bolt(ps, b, view.eye(), new Vector3f(Mth.cos(a) * in, .02f, Mth.sin(a) * in).add(at), new Vector3f(Mth.cos(a + .2f) * r, .05f + .25f * left * BossMesh.hash(seed + i * 5 + beat), Mth.sin(a + .2f) * r).add(at), seed + i * 19 + beat * 7,
                        .018f, left, 6);
            }
        }
    }

    /** The arc the foot goes along as they turn over. */
    private static void arc(PoseStack ps, SceneBuffers b, WaterMesh.View view, LivingEntity bearer, Vector3f feet, float t, boolean dives, int seed, float pt) {
        float yaw = Mth.rotLerp(pt, bearer.yBodyRotO, bearer.yBodyRot) * Mth.DEG_TO_RAD, h = bearer.getBbHeight(), left = 1 - BossMesh.ramp(t, 5, 11);
        Vector3f ahead = new Vector3f(-Mth.sin(yaw), 0, Mth.cos(yaw)), up = new Vector3f(0, 1, 0), mid = new Vector3f(feet).add(0, h * .5f, 0);
        // From below, before them, and over (a dive: from over them, before them, and down)
        float from = dives ? 1.9f : -1.5f, to = dives ? -1.35f : 2.0f, head = Mth.lerp(BossMesh.ramp(t, 1, 5.5f), from, to), tail = Mth.lerp(BossMesh.ramp(t, 3, 11), from, to), r = h * 1.02f;
        int n = 16;
        var glow = BossMesh.light(b, BossMesh.BEAM);
        Vector3f side = new Vector3f(ahead).cross(up).normalize().mul(-.12f);
        Vector3f pi = null, po = null;
        for (int i = 0; i <= n; i++) {
            float k = (float) i / n, a = Mth.lerp(k, tail, head), w = .55f * k;
            Vector3f way = new Vector3f(ahead).mul(Mth.cos(a)).add(new Vector3f(up).mul(Mth.sin(a))), in = new Vector3f(way).mul(r - w).add(mid).add(side), o = new Vector3f(way).mul(r + .08f).add(mid).add(side);
            if (pi != null) {
                float q = left * (k - .5f / n);
                BossMesh.quad2(glow, ps.last(), pi, po, o, in, 0, .5f, 1, .5f, 1, .5f, 0, .5f, BossMesh.glow(LegRig.STORM, .55f * q), BossMesh.glow(LegRig.STORM, .55f * q), FULL);
                BossMesh.quad2(glow, ps.last(), new Vector3f(po).lerp(pi, .16f), po, o, new Vector3f(o).lerp(in, .16f), 0, .5f, 1, .5f, 1, .5f, 0, .5f, BossMesh.glow(LegRig.PALE, .95f * q), BossMesh.glow(LegRig.PALE, .95f * q), FULL);
            }
            pi = in;
            po = o;
        }
        int beat = (int) (t / 1.5f);
        for (int i = 0; i < 3; i++) {
            float a = Mth.lerp(.3f + .3f * i, tail, head), e = Mth.lerp(Math.min(1, .55f + .3f * i), tail, head);
            Vector3f p = new Vector3f(ahead).mul(Mth.cos(a)).add(new Vector3f(up).mul(Mth.sin(a))).mul(r).add(mid).add(side), q = new Vector3f(ahead).mul(Mth.cos(e)).add(new Vector3f(up).mul(Mth.sin(e))).mul(r * 1.12f).add(mid).add(side);
            LegRig.bolt(ps, b, view.eye(), p, q, seed + beat * 41 + i, .022f, left, 6);
        }
        Vector3f tip = new Vector3f(ahead).mul(Mth.cos(head)).add(new Vector3f(up).mul(Mth.sin(head))).mul(r).add(mid).add(side);
        ElementFx.bloom(ps, b, view, tip, .55f, LegRig.STORM, left);
    }
}
