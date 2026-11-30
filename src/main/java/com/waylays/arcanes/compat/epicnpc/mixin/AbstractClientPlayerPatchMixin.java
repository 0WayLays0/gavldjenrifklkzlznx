package com.waylays.arcanes.compat.epicnpc.mixin;

import com.waylays.arcanes.compat.epicfight.EfSize;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.api.utils.math.OpenMatrix4f;

/**
 * A player's Epic Fight body drawn at the player's own size (/taille): the client's players make their matrix here,
 * without the common one, so it is sized here too (see {@link EfSize}). Client only; only applied when Epic Fight is
 * installed (its target is optional).
 */
@Pseudo
@Mixin(targets = "yesman.epicfight.client.world.capabilites.entitypatch.player.AbstractClientPlayerPatch", remap = false)
public abstract class AbstractClientPlayerPatchMixin {
    @Inject(method = "getModelMatrix", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void arcanes$playerSize(float partialTicks, CallbackInfoReturnable<OpenMatrix4f> cir) {
        OpenMatrix4f m = cir.getReturnValue();
        OpenMatrix4f sized = EfSize.sized(this, m);
        if (sized != m) {
            cir.setReturnValue(sized);
        }
    }
}
