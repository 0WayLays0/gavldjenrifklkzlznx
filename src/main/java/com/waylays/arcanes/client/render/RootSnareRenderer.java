package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.entity.wood.RootSnare;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Grasping Roots: square roots breaking out of the ground round the prisoner, moss on their backs, winding up round it, thinner as they
 * climb, thorned, in leaf and flower, the life in them showing green through their bark; the ground in flower at their feet.
 */
public class RootSnareRenderer extends EntityRenderer<RootSnare> {
    public RootSnareRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(RootSnare snare, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = snare.tickCount + partialTicks;
        float grown = snare.grown(age);
        if (grown <= .01f) {
            return;
        }
        WoodArt.snare(poseStack, buffer, packedLight, snare.getWidth(), snare.getHeight(), grown, age, snare.getId() * 37);
        super.render(snare, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(RootSnare snare) {
        return WoodRender.BARK;
    }
}
