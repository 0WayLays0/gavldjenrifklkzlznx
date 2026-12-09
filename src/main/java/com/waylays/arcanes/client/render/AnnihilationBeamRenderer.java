package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.blocks.boss.BossScenes;
import com.waylays.arcanes.entity.boss.AnnihilationBeam;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

/**
 * The Annihilation Beam: its engine of blackstone hoops and its beam of red glass, in vanilla blocks ({@link BossScenes}).
 */
public class AnnihilationBeamRenderer extends EntityRenderer<AnnihilationBeam> {
    public AnnihilationBeamRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(AnnihilationBeam beam, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        BossScenes.cannon(beam, partialTicks, poseStack, buffer, packedLight);
        super.render(beam, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public boolean shouldRender(AnnihilationBeam entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(AnnihilationBeam entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
