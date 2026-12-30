package com.waylays.arcanes.compat.epicnpc.mixin;

import com.waylays.arcanes.compat.epicfight.EfBody;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** In their own eyes, whoever casts sees the arms that cast, not Epic Fight's hanging over them (see {@link EfBody}). */
@Pseudo
@Mixin(targets = "yesman.epicfight.client.events.engine.RenderEngine", remap = false)
public abstract class RenderEngineMixin {
    @Inject(method = "epicfight$renderHand", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void arcanes$castingHands(RenderHandEvent event, CallbackInfo ci) {
        if (EfBody.castsInFirstPerson()) {
            ci.cancel();
        }
    }
}
