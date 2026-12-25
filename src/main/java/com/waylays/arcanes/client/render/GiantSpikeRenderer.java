package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.entity.bone.GiantSpike;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The Colossal Spike: the ground cracking and burning crimson where it will burst, then a spire of bone as tall as a tree, teeth at every
 * course, great ribs clasping its foot, skulls caught in it, a ring of lesser spikes round it.
 */
public class GiantSpikeRenderer extends EntityRenderer<GiantSpike> {
    public GiantSpikeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(GiantSpike spike, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = spike.tickCount + partialTicks;
        float risen = spike.risen(age);
        float h = spike.getHeight();
        int seed = spike.getId() * 131;
        // The ground cracks and burns before it bursts, then cools
        float glowing = age < GiantSpike.TELEGRAPH ? age / GiantSpike.TELEGRAPH : Mth.clamp(1.15f - (age - GiantSpike.TELEGRAPH) / 30, .12f, 1);
        float opened = Math.min(1, age / GiantSpike.TELEGRAPH) * (age > GiantSpike.TELEGRAPH + GiantSpike.STAND ? Math.min(1, risen * 2) : 1);
        BoneArt.colossus(poseStack, buffer, packedLight, h, risen, glowing, opened, age, seed);
        super.render(spike, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public boolean shouldRender(GiantSpike spike, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(spike.getBoundingBox().inflate(6, spike.getHeight() + 2, 6));
    }

    @Override
    public ResourceLocation getTextureLocation(GiantSpike spike) {
        return BoneRender.BONE;
    }
}
