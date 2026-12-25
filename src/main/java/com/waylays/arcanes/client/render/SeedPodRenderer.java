package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.entity.wood.SeedPod;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * A seed pod: a great acorn carved in pixels, its seams alight with the green life in it, two leaves at its cap; it tumbles as it flies.
 */
public class SeedPodRenderer extends EntityRenderer<SeedPod> {
    public SeedPodRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SeedPod pod, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = pod.tickCount + partialTicks;
        poseStack.pushPose();
        poseStack.translate(0, pod.getBbHeight() * .5f, 0);
        poseStack.mulPose(Axis.YP.rotation(age * .3f + pod.getId()));
        poseStack.mulPose(Axis.XP.rotation(age * .45f));
        float pulse = 1 + .06f * Mth.sin(age * .8f);
        poseStack.scale(pulse, pulse, pulse);
        WoodArt.pod(poseStack, buffer, packedLight, age, pod.getId());
        poseStack.popPose();
        super.render(pod, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(SeedPod pod) {
        return WoodRender.BARK;
    }
}
