package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.entity.bone.Grasp;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The Skeletal Grasp: a giant bony hand and its forearm bursting out of a grave, a broken shackle and its chain on it, fingers clawed; it
 * closes into a fist, rises, slams down (teeth of light running out over the ground) and sinks.
 */
public class GraspRenderer extends EntityRenderer<Grasp> {
    public GraspRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(Grasp grasp, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = grasp.tickCount + partialTicks;
        float wrist = Grasp.wrist(age);
        float s = Grasp.SIZE;
        poseStack.pushPose();
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-grasp.getYRot()));
        float curl = Grasp.curl(age);
        float broke = Mth.clamp(1 - age / 25, 0, 1), struck = age >= Grasp.IMPACT ? Mth.clamp(1 - (age - Grasp.IMPACT) / 18, 0, 1) : 0;
        float open = 2.6f * Mth.clamp(age / 6, 0, 1) * Mth.clamp((Grasp.END - age) / 6, 0, 1);
        BoneArt.grasp(poseStack, buffer, packedLight, wrist, s, curl, Math.max(.25f, Math.max(broke, struck)), open, grasp.getId() * 23);
        if (struck > 0) {
            // Where it struck: teeth of light running out over the ground
            poseStack.translate(0, 0, s * .3f);
            BoneArt.ring(poseStack, buffer, .05f, Grasp.SLAM_RADIUS * (1.5f - struck), 0, struck);
        }
        poseStack.popPose();
        super.render(grasp, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public boolean shouldRender(Grasp grasp, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(grasp.getBoundingBox().inflate(4, 7, 4));
    }

    @Override
    public ResourceLocation getTextureLocation(Grasp grasp) {
        return BoneRender.BONE;
    }
}
