package com.waylays.arcanes.rp.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The film of the Nexus takes the camera while it lasts (see NexusShow). */
@Mixin(Camera.class)
public abstract class CameraFilmMixin {
    @Inject(method = "setup", at = @At("TAIL"))
    private void arcanes$film(BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo ci) {
        com.waylays.arcanes.client.render.nexus.NexusShow.film((Camera) (Object) this, partialTick);
    }
}
