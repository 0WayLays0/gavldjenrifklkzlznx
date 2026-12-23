package com.waylays.arcanes.client.render.eclipse;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.eclipse.EclipseSuit.Part;
import com.waylays.arcanes.entity.eclipse.EclipseScene;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;

/** The Eclipse Frame on the body that wears it (any with arms and legs like a player's), whose own parts {@link EclipseClient} puts away. */
public class EclipseLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    public EclipseLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource out, int light, T entity, float limbSwing, float limbSwingAmount, float pt, float ageInTicks, float netHeadYaw, float headPitch) {
        EclipseScene worn = EclipseScene.worn(entity);
        if (worn == null || entity.isInvisible()) {
            return;
        }
        EclipseSuit.State st = EclipseClient.state(worn, pt);
        M m = getParentModel();
        SceneBuffers b = SceneBuffers.begin();
        one(ps, b, m.head, Part.HEAD, st, light);
        one(ps, b, m.body, Part.BODY, st, light);
        for (int i = 0; i < 2; i++) {
            boolean right = i == 0;
            ModelPart arm = right ? m.rightArm : m.leftArm, leg = right ? m.rightLeg : m.leftLeg;
            ps.pushPose();
            arm.translateAndRotate(ps);
            ps.translate((right ? -.35f : .35f) / 16, 0, 0);
            limb(ps, b, Part.values()[2 + i], Part.values()[4 + i], 4, -EclipsePose.elbow(entity, arm, right), st, light);
            ps.popPose();
            ps.pushPose();
            leg.translateAndRotate(ps);
            limb(ps, b, Part.values()[6 + i], Part.values()[8 + i], 6, EclipsePose.knee(entity, leg, limbSwing, limbSwingAmount, right), st, light);
            ps.popPose();
        }
        b.flush(out);
    }

    private static void one(PoseStack ps, MultiBufferSource b, ModelPart bone, Part part, EclipseSuit.State st, int light) {
        ps.pushPose();
        bone.translateAndRotate(ps);
        EclipseSuit.draw(ps, b, part, st, light);
        ps.popPose();
    }

    /** A limb in its two parts, the second bent by {@code bend} about its joint, {@code at} pixels down. */
    static void limb(PoseStack ps, MultiBufferSource b, Part upper, Part lower, float at, float bend, EclipseSuit.State st, int light) {
        EclipseSuit.draw(ps, b, upper, st, light);
        ps.translate(0, at / 16, 0);
        ps.mulPose(new Quaternionf().rotationX(bend));
        EclipseSuit.draw(ps, b, lower, st, light);
    }
}
