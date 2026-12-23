package com.waylays.arcanes.client.render.exo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.exo.ExoGait;
import com.waylays.arcanes.entity.exo.ExoScene;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Draws the exoskeleton at its bearer's hips: each tip where {@link ExoGait} set it down, hanging as they leap, or in a foe. */
public class ExoRenderer extends EntityRenderer<ExoScene> {
    /** Where the tips hang off the ground (aside, up, ahead of the hips). */
    private static final float[][] HANG = {{1.25f, -.95f, 1.45f}, {1.75f, -.80f, .0f}, {1.25f, -1.05f, -1.45f}};

    public ExoRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(ExoScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(ExoScene e, float entityYaw, float pt, PoseStack ps, MultiBufferSource out, int packedLight) {
        LivingEntity w = e.bearer();
        if (w == null || w.isInvisible() || w.getPose() == Pose.SWIMMING || w.getPose() == Pose.FALL_FLYING || w.getPose() == Pose.SLEEPING) {
            return;
        }
        float s = w.getScale(), yaw = Mth.rotLerp(pt, w.yBodyRotO, w.yBodyRot) * Mth.DEG_TO_RAD;
        Vec3 at = w.getPosition(pt), off = at.subtract(e.getPosition(pt)), v = w.getDeltaMovement();
        ExoRig.Frame f = new ExoRig.Frame(new Vector3f(0, ExoRig.UP - (w.isCrouching() ? .14f : 0), 0), new Vector3f(-Mth.cos(yaw), 0, -Mth.sin(yaw)), new Vector3f(0, 1, 0), new Vector3f(-Mth.sin(yaw), 0, Mth.cos(yaw)));
        long now = e.level().getGameTime();
        ExoRig.Leg[] legs = new ExoRig.Leg[ExoRig.LEGS];
        for (int i = 0; i < legs.length; i++) {
            ExoGait.Leg l = e.legs[i];
            float side = i % 2 == 0 ? 1 : -1, free = Mth.lerp(pt, l.freeO, l.free), t = (int) now - l.struck + pt;
            float[] h = HANG[i / 2];
            // They trail behind a leap, spread before a fall
            Vector3f hang = f.to(side * (h[0] + .25f * (float) Mth.clamp(-v.y, 0, 1)), h[1] + .45f * (float) Mth.clamp(-v.y, -1, 1), h[2]).sub(v.scale(.9).toVector3f());
            Vector3f foot = l.place(now, pt).subtract(at).toVector3f().div(s), normal = l.normal.toVector3f();
            foot.lerp(hang, free * free * (3 - 2 * free));
            normal.lerp(new Vector3f(0, 1, 0), free).normalize();
            if (t >= 0 && t < 12) {
                // Drawn up beside the shoulder, driven home, taken back
                float up = ramp(t, 0, 1.8f), in = ramp(t, 1.5f, 3.2f), back = ramp(t, 6, 12);
                Vector3f to = l.target.subtract(at).toVector3f().div(s), from = f.to(side * .55f, .9f, .6f), way = new Vector3f(from).sub(to).normalize();
                Vector3f p = new Vector3f(foot).lerp(f.to(side * .95f, 1.35f, .9f), up).lerp(to, in);
                foot = p.lerp(foot, back);
                normal.lerp(way, up * (1 - back)).normalize();
            }
            legs[i] = new ExoRig.Leg(foot, normal, e.open(i, pt));
        }
        int light = LevelRenderer.getLightColor(e.level(), BlockPos.containing(at.add(0, 1, 0)));
        boolean far = this.entityRenderDispatcher.distanceToSqr(w) > 26 * 26;
        float age = w.tickCount + pt, glow = .72f + .16f * Mth.sin(age * .11f) + (e.clings() ? .12f : 0);
        SceneBuffers b = SceneBuffers.begin();
        ps.pushPose();
        ps.translate(off.x, off.y, off.z);
        ps.scale(s, s, s);
        ExoRig.draw(ps, b, f, legs, age, glow, far, light);
        ps.popPose();
        b.flush(out);
    }

    private static float ramp(float t, float a, float b) {
        float k = BossMesh.ramp(t, a, b);
        return k * k * (3 - 2 * k);
    }

    @Override
    public ResourceLocation getTextureLocation(ExoScene e) {
        return BossMesh.GLOW;
    }
}
