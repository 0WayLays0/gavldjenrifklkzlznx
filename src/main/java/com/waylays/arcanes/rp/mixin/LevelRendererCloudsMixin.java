package com.waylays.arcanes.rp.mixin;

import com.waylays.arcanes.rp.horror.client.DivineSky;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Under the sky of /arcanes créaturedivine the game's own small clouds are not drawn (see {@link DivineSky}). */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererCloudsMixin {
    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
    private void arcanes$noSmallClouds(CallbackInfo ci) {
        if (DivineSky.shown(1) > .35f) {
            ci.cancel();
        }
    }
}
