package com.waylays.arcanes.compat.epicnpc.mixin;

import com.waylays.arcanes.compat.epicfight.EfBody;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Before Epic Fight sets the pose of the game's own model: the caster's animation is told how far into the tick it is (see {@link EfBody}). */
@Pseudo
@Mixin(targets = "yesman.epicfight.client.renderer.patched.entity.PatchedLivingEntityRenderer", remap = false)
public abstract class PatchedLivingEntityRendererMixin {
    @Inject(method = "prepareVanillaModel", at = @At("HEAD"), remap = false, require = 0)
    private void arcanes$smoothCasting(LivingEntity entity, EntityModel<?> model, LivingEntityRenderer<?, ?> renderer, float partialTicks, CallbackInfo ci) {
        EfBody.beforePose(entity, partialTicks);
    }
}
