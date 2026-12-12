package com.waylays.arcanes.client.render;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.model.OzmekMesh;
import com.waylays.arcanes.client.model.OzmekModel;
import com.waylays.arcanes.entity.ozmek.Ozmek;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Ozmek: its skin. It is not tipped over on its side when it dies: its death animation falls on its back by itself. */
public class OzmekRenderer extends MobRenderer<Ozmek, OzmekModel> {
    private static final ResourceLocation TEXTURE = ArcanesOublies.id("textures/entity/ozmek.png");

    public OzmekRenderer(EntityRendererProvider.Context context) {
        super(context, new OzmekModel(context.bakeLayer(OzmekMesh.LAYER)), .5f);
    }

    @Override
    public ResourceLocation getTextureLocation(Ozmek ozmek) {
        return TEXTURE;
    }

    @Override
    protected float getFlipDegrees(Ozmek ozmek) {
        return 0;
    }
}
