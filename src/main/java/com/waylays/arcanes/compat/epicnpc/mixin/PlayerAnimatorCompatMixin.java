package com.waylays.arcanes.compat.epicnpc.mixin;

import com.waylays.arcanes.compat.epicfight.EfBody;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yesman.epicfight.api.client.event.types.render.ValidatePlayerModelEvent;

/** Epic Fight leaves the body to the game as soon as an animation of the game's model plays: not when its own body can cast (see {@link EfBody}). */
@Pseudo
@Mixin(targets = "yesman.epicfight.compat.playeranimator.PlayerAnimatorCompat", remap = false)
public abstract class PlayerAnimatorCompatMixin {
    @Inject(method = "renderEvent", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void arcanes$keepsFighting(ValidatePlayerModelEvent event, CallbackInfo ci) {
        if (event.getPlayerPatch().getOriginal() instanceof AbstractClientPlayer player && EfBody.keeps(player)) {
            ci.cancel();
        }
    }
}
