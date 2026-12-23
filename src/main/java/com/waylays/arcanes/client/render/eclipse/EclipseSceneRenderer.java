package com.waylays.arcanes.client.render.eclipse;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.ElementFx;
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
        if (bearer == null || e.ending() || age > EclipseTimes.WHOLE + 16) {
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

    private static void ring(MultiBufferSource b, PoseStack.Pose p, float y, float r0, float r1, float turn, int rgb, float k) {
        BossMesh.annulus(BossMesh.light(b, BossMesh.RING), p, new Vector3f(0, y, 0), X, Z, r0, r1, 40, 3, turn, 0, BossMesh.glow(rgb, k), BossMesh.glow(rgb, 0), FULL, true);
    }

    @Override
    public ResourceLocation getTextureLocation(EclipseScene e) {
        return BossMesh.GLOW;
    }
}
