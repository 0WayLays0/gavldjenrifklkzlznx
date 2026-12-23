package com.waylays.arcanes.client.render.steam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.entity.steam.LegScene;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The Galvanic Leg on the body that stands on it. */
public class LegLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    public LegLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource out, int light, T entity, float limbSwing, float limbSwingAmount, float pt, float ageInTicks, float netHeadYaw, float headPitch) {
        LegScene s = LegScene.worn(entity);
        if (s == null || entity.isInvisible()) {
            return;
        }
        ModelPart hip = getParentModel().rightLeg;
        ps.pushPose();
        hip.translateAndRotate(ps);
        hung(ps, out, s, entity, hip.xRot, pt, light);
        ps.popPose();
    }

    /** The leg in the pose of a hip: Y down it, its front -Z. */
    public static void hung(PoseStack ps, MultiBufferSource out, LegScene s, LivingEntity e, float swing, float pt, int light) {
        SceneBuffers b = SceneBuffers.begin();
        // Positions are from the camera once posed: where it is, from the hip
        Vector3f eye = new Matrix4f(ps.last().pose()).invert().transformPosition(new Vector3f());
        LegRig.draw(ps, b, LegClient.stance(s, e, swing, pt), eye, light);
        b.flush(out);
    }

    /** One half of it on a skeleton whose thigh and shin are each half a leg long and bend by themselves: from the hip, or from the knee. */
    public static void half(PoseStack ps, SceneBuffers b, LegScene s, LivingEntity e, boolean above, float pt, int light) {
        LegRig.Stance stance = LegClient.stance(s, e, 0, pt);
        if (above) {
            ps.scale(1, 6 / LegRig.KNEE, 1);
            LegRig.above(ps, b, stance, light);
        } else {
            ps.scale(1, 6 / (LegRig.ANKLE + 2.7f), 1);
            LegRig.below(ps, b, stance, new Matrix4f(ps.last().pose()).invert().transformPosition(new Vector3f()), light);
        }
    }
}
