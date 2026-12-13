package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.model.CreatureModel;
import com.waylays.arcanes.client.model.UmbrelinFighterMesh;
import com.waylays.arcanes.client.model.UmbrelinFighterModel;
import com.waylays.arcanes.client.model.UmbrelinProtectorMesh;
import com.waylays.arcanes.client.model.UmbrelinProtectorModel;
import com.waylays.arcanes.entity.umbrelin.UmbrelinFighter;
import com.waylays.arcanes.entity.umbrelin.UmbrelinMob;
import com.waylays.arcanes.entity.umbrelin.UmbrelinProtector;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * An Umbrelin: its skin, and its violet flames, runes and blades drawn again at full brightness (only what burns is in
 * the glow texture) so they shine in the dark. It is not tipped over on its side when it dies: its death animation
 * brings it down by itself, then it slumps and melts away into smoke.
 */
public class UmbrelinRenderer<T extends UmbrelinMob, M extends CreatureModel<T>> extends MobRenderer<T, M> {
    private final ResourceLocation texture;

    public UmbrelinRenderer(EntityRendererProvider.Context context, M model, String name, float shadow) {
        super(context, model, shadow);
        this.texture = ArcanesOublies.id("textures/entity/" + name + ".png");
        RenderType glow = RenderType.eyes(ArcanesOublies.id("textures/entity/" + name + "_glow.png"));
        addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return glow;
            }
        });
    }

    public static UmbrelinRenderer<UmbrelinFighter, UmbrelinFighterModel> fighter(EntityRendererProvider.Context context) {
        return new UmbrelinRenderer<>(context, new UmbrelinFighterModel(context.bakeLayer(UmbrelinFighterMesh.LAYER)), "umbrelin_fighter", .6f);
    }

    public static UmbrelinRenderer<UmbrelinProtector, UmbrelinProtectorModel> protector(EntityRendererProvider.Context context) {
        return new UmbrelinRenderer<>(context, new UmbrelinProtectorModel(context.bakeLayer(UmbrelinProtectorMesh.LAYER)), "umbrelin_protector", .6f);
    }

    @Override
    public ResourceLocation getTextureLocation(T mob) {
        return texture;
    }

    @Override
    protected float getFlipDegrees(T mob) {
        return 0;
    }

    /** Dead and melting into smoke: it slumps down into a spreading shadow, gone with the last of the smoke. */
    @Override
    protected void scale(T mob, PoseStack poseStack, float partialTick) {
        float melt = mob.dissolved(partialTick);
        if (melt > 0) {
            poseStack.scale(1 + .3f * melt, Math.max(.02f, 1 - melt), 1 + .3f * melt);
        }
    }
}
