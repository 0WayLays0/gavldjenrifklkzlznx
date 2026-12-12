package com.waylays.arcanes.client.render;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.model.GoblinMesh;
import com.waylays.arcanes.client.model.GoblinModel;
import com.waylays.arcanes.entity.goblin.Goblin;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * The goblin: its skin, and its amber eyes drawn again at full brightness so they shine in the dark, as a spider's do.
 * It is not tipped over on its side when it dies: its death animation falls on its back by itself.
 */
public class GoblinRenderer extends MobRenderer<Goblin, GoblinModel> {
    private static final ResourceLocation TEXTURE = ArcanesOublies.id("textures/entity/goblin.png");
    private static final RenderType EYES = RenderType.eyes(ArcanesOublies.id("textures/entity/goblin_eyes.png"));

    public GoblinRenderer(EntityRendererProvider.Context context) {
        super(context, new GoblinModel(context.bakeLayer(GoblinMesh.LAYER)), .45f);
        addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return EYES;
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(Goblin goblin) {
        return TEXTURE;
    }

    @Override
    protected float getFlipDegrees(Goblin goblin) {
        return 0;
    }
}
