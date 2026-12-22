package com.waylays.arcanes.spells.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** How a creature's renderer turns and sizes it: a body taken by the void is drawn just where, and as, it stands. */
@Mixin(LivingEntityRenderer.class)
public interface LivingEntityRendererInvoker {
    @Invoker("setupRotations")
    void arcanes$setupRotations(LivingEntity entity, PoseStack poseStack, float bob, float yBodyRot, float partialTick, float scale);

    @Invoker("scale")
    void arcanes$scale(LivingEntity entity, PoseStack poseStack, float partialTick);
}
