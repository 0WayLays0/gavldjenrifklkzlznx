package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.blocks.boss.BossScenes;
import com.waylays.arcanes.entity.boss.BossProp;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

/**
 * Boss Magic scenery: each attack's set piece built of vanilla blocks ({@link BossScenes}), timed with the attack.
 */
public class BossPropRenderer extends EntityRenderer<BossProp> {
    public BossPropRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BossProp prop, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        BossScenes.prop(prop, partialTicks, poseStack, buffer, packedLight);
        super.render(prop, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public boolean shouldRender(BossProp entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(BossProp entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
