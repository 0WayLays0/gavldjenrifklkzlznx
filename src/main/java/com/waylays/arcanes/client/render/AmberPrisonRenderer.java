package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.entity.wood.AmberPrison;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Amber Prison: golden sap welling up round the prisoner and setting into a lump of amber in steps, clear enough to see them through,
 * glints on it, leaves and a blossom caught in it, drops running down it, claws of root holding it; before the end pale cracks run over
 * it, then it bursts into cubes that fly and fall.
 */
public class AmberPrisonRenderer extends EntityRenderer<AmberPrison> {
    public AmberPrisonRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(AmberPrison prison, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int light) {
        float age = prison.tickCount + partialTicks;
        float w = prison.getWidth(), h = prison.getHeight();
        int seed = prison.getId() * 613;
        float since = age - prison.burstTick();
        if (since >= 0) {
            float fade = Mth.clamp(1 - since / AmberPrison.SHATTER, 0, 1);
            if (fade > 0) {
                WoodArt.shards(poseStack, buffer, light, since, fade, w, h, seed);
            }
            return;
        }
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(prison.getYRot()));
        // Wide enough for arms held out in front
        WoodArt.amber(poseStack, buffer, light, w * .5f + .55f, h + .44f, prison.risen(age), prison.hardened(age), prison.cracked(age), age, seed);
        poseStack.popPose();
        super.render(prison, entityYaw, partialTicks, poseStack, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(AmberPrison prison) {
        return WoodRender.AMBER;
    }
}
