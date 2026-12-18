package com.waylays.arcanes.rp.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The chosen one's film takes the camera at its key moments (see EluCamera). */
@Mixin(Camera.class)
public abstract class CameraFilmMixin {
    @Inject(method = "setup", at = @At("TAIL"))
    private void arcanes$film(BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo ci) {
        com.waylays.arcanes.rp.incursion.elu.client.EluCamera.apply((Camera) (Object) this, partialTick);
    }
}
