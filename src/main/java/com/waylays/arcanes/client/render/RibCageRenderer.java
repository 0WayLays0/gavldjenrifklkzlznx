package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.entity.bone.RibCage;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * The Rib Cage: pairs of great ribs bursting out of a broken grave and curving over until they lock above, a spine along the top, a horned
 * skull at its front, the marrow burning through; at the end they snap tight, then sink and crumble away.
 */
public class RibCageRenderer extends EntityRenderer<RibCage> {
    public RibCageRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(RibCage cage, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = cage.tickCount + partialTicks;
        float closed = cage.closed(age);
        float snapped = cage.snapped(age);
        float crumbled = cage.crumbled(age);
        float w = cage.getWidth() * (1 - .22f * snapped * snapped);
        float h = cage.getHeight();
        poseStack.pushPose();
        poseStack.translate(0, -crumbled * crumbled * (h + .6f), 0);
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-cage.getYRot()));
        BoneArt.cage(poseStack, buffer, packedLight, w, h, Math.max(1.6f, w * 1.3f), RibCage.RIBS, closed, Math.max(closed * (1 - crumbled), snapped), age, cage.getId() * 19);
        poseStack.popPose();
        super.render(cage, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public boolean shouldRender(RibCage cage, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(cage.getBoundingBox().inflate(cage.getWidth() + 2, cage.getHeight() + 1, cage.getWidth() + 2));
    }

    @Override
    public ResourceLocation getTextureLocation(RibCage cage) {
        return BoneRender.BONE;
    }
}
