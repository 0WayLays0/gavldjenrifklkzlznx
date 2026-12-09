package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.blocks.boss.BossScenes;
import com.waylays.arcanes.entity.boss.RuneWall;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

/**
 * The Rune Prison's wall: purple glass between pillars of crying obsidian, rising and sinking ({@link BossScenes}).
 */
public class RuneWallRenderer extends EntityRenderer<RuneWall> {
    public RuneWallRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(RuneWall wall, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        BossScenes.wall(wall, partialTicks, poseStack, buffer, packedLight);
        super.render(wall, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public boolean shouldRender(RuneWall entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(RuneWall entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
