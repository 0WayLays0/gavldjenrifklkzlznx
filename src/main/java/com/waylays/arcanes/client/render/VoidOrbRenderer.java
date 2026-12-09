package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.blocks.boss.BossScenes;
import com.waylays.arcanes.entity.boss.VoidOrb;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

/**
 * The Void Orb: a ball of dark blocks ringed with purple glass ({@link BossScenes}).
 */
public class VoidOrbRenderer extends EntityRenderer<VoidOrb> {
    public VoidOrbRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(VoidOrb orb, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        BossScenes.orb(orb, partialTicks, poseStack, buffer, packedLight);
        super.render(orb, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public boolean shouldRender(VoidOrb entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(VoidOrb entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
