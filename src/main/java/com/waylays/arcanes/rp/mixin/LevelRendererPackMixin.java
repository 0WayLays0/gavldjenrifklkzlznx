package com.waylays.arcanes.rp.mixin;

import com.waylays.arcanes.client.render.pack.PackDraws;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells when the world begins to be drawn, and when it is (see PackDraws). */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererPackMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void arcanes$begins(CallbackInfo ci) {
        PackDraws.begins();
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void arcanes$ends(CallbackInfo ci) {
        PackDraws.ends();
    }
}
