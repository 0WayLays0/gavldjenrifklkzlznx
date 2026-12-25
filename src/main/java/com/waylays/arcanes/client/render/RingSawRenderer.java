package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.entity.wood.RingSaw;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Ring Saw: a slice of a great trunk spinning flat, a little tilted, carved pixel by pixel: its rings, runes and heart alight, its rim of
 * bark, twelve teeth raked back as it spins, pixels of green light trailing round it.
 */
public class RingSawRenderer extends EntityRenderer<RingSaw> {
    public RingSawRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(RingSaw saw, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int light) {
        float age = saw.tickCount + partialTicks;
        float r = RingSaw.RADIUS;
        float grow = Mth.clamp(age / 3, .3f, 1);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-saw.getYRot()));
        poseStack.mulPose(Axis.XP.rotation(.25f));
        poseStack.mulPose(Axis.ZP.rotation(.15f * Mth.sin(age * .2f)));
        poseStack.scale(grow, grow, grow);
        poseStack.mulPose(Axis.YP.rotation(-age * 1.4f));
        WoodArt.saw(poseStack, buffer, light, r, age);
        poseStack.popPose();
        super.render(saw, entityYaw, partialTicks, poseStack, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(RingSaw saw) {
        return WoodRender.LOG_END;
    }
}
