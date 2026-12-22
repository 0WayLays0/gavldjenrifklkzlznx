package com.waylays.arcanes.spells.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

/**
 * How a creature's renderer turns and sizes it, and what it draws over the body (armour, what is in hand, a cape): a body
 * taken by the void, or an image of someone, is drawn just where, and as, it stands.
 */
@Mixin(LivingEntityRenderer.class)
public interface LivingEntityRendererInvoker {
    @Invoker("setupRotations")
    void arcanes$setupRotations(LivingEntity entity, PoseStack poseStack, float bob, float yBodyRot, float partialTick, float scale);

    @Invoker("scale")
    void arcanes$scale(LivingEntity entity, PoseStack poseStack, float partialTick);

    @Accessor("layers")
    List<RenderLayer<?, ?>> arcanes$layers();
}
