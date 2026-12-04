package com.waylays.arcanes.rp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.SpellCull;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Spells out of view are not drawn ({@link SpellCull}): what each one draws is measured, and checked against the view. */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    @Inject(method = "shouldRender", at = @At("RETURN"), cancellable = true)
    private void arcanes$cullSpells(Entity entity, Frustum frustum, double camX, double camY, double camZ, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && !SpellCull.shouldDraw(entity, frustum)) {
            cir.setReturnValue(false);
        }
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void arcanes$measureSpells(EntityRenderer<?> renderer, Entity entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer,
                                       int light, Operation<Void> original) {
        MultiBufferSource into = SpellCull.measuring(entity, poseStack, buffer);
        original.call(renderer, entity, yaw, partialTicks, poseStack, into, light);
        SpellCull.measured(entity, into);
    }
}
