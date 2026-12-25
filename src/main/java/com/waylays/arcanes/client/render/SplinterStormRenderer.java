package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.entity.wood.SplinterStorm;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Splinter Cyclone: a funnel of wind in pixels, narrow at its foot and wide at its top, and all it carries climbing as it whirls: chips
 * and planks of every wood, short logs, splinters flying point first, leaves and petals. When it bursts everything flies outwards and falls.
 */
public class SplinterStormRenderer extends EntityRenderer<SplinterStorm> {
    public SplinterStormRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SplinterStorm storm, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int light) {
        float age = storm.tickCount + partialTicks;
        float strength = storm.strength(age);
        float scatter = Mth.clamp((age - storm.getLife()) / SplinterStorm.SCATTER, 0, 1);
        if (strength <= .01f && scatter >= 1) {
            return;
        }
        WoodArt.storm(poseStack, buffer, light, SplinterStorm.RADIUS, SplinterStorm.HEIGHT, Mth.clamp(age / SplinterStorm.GATHER, .12f, 1), strength, scatter, age, storm.getId() * 4241);
        super.render(storm, entityYaw, partialTicks, poseStack, buffer, light);
    }

    @Override
    public boolean shouldRender(SplinterStorm storm, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(storm.getBoundingBox().inflate(SplinterStorm.RADIUS + 10, SplinterStorm.HEIGHT + 2, SplinterStorm.RADIUS + 10));
    }

    @Override
    public ResourceLocation getTextureLocation(SplinterStorm storm) {
        return WoodRender.GRAIN;
    }
}
