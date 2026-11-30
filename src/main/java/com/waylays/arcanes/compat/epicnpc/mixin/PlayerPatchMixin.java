package com.waylays.arcanes.compat.epicnpc.mixin;

import com.waylays.arcanes.compat.epicfight.EfSize;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.api.utils.math.OpenMatrix4f;

/**
 * A player's Epic Fight body at the player's own size (/taille), where Epic Fight makes it for both sides: the server's
 * hitboxes are measured on it (see {@link EfSize}). Only applied when Epic Fight is installed (its target is optional).
 */
@Pseudo
@Mixin(targets = "yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch", remap = false)
public abstract class PlayerPatchMixin {
    @Inject(method = "getModelMatrix", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void arcanes$playerSize(float partialTicks, CallbackInfoReturnable<OpenMatrix4f> cir) {
        OpenMatrix4f m = cir.getReturnValue();
        OpenMatrix4f sized = EfSize.sized(this, m);
        if (sized != m) {
            cir.setReturnValue(sized);
        }
    }
}
