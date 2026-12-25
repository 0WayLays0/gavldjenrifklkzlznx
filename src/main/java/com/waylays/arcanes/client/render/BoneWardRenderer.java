package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.entity.bone.BoneWard;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The Bone Ward: shields of bone circling the caster, a skull carved on each, two spikes at their shoulders, bobbing as they go round.
 */
public class BoneWardRenderer extends EntityRenderer<BoneWard> {
    public BoneWardRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BoneWard ward, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = ward.tickCount + partialTicks;
        int plates = ward.getPlates();
        float grow = Mth.clamp(age / 8, 0, 1);
        float fade = Mth.clamp((ward.getDuration() - age) / 10, 0, 1);
        float scale = grow * fade;
        if (plates <= 0 || scale <= 0) {
            return;
        }
        for (int i = 0; i < plates; i++) {
            float a = age * .07f + i * Mth.TWO_PI / plates, y = 1.05f + .22f * Mth.sin(age * .1f + i * 1.7f), r = BoneWard.RADIUS * (.6f + .4f * grow);
            poseStack.pushPose();
            poseStack.translate(Mth.cos(a) * r, y, Mth.sin(a) * r);
            // Facing out, tilted a little back
            poseStack.mulPose(com.mojang.math.Axis.YP.rotation(-a + Mth.HALF_PI));
            poseStack.mulPose(com.mojang.math.Axis.XP.rotation(-.12f + .06f * Mth.sin(age * .13f + i)));
            BoneArt.shield(poseStack, buffer, packedLight, scale, i * 7);
            poseStack.popPose();
        }
        super.render(ward, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(BoneWard ward) {
        return BoneRender.BONE;
    }
}
