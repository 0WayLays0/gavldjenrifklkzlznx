package com.waylays.arcanes.spells.mixin;

import com.waylays.arcanes.client.render.eclipse.EclipseClient;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What of a player is to be seen, worked out before each time they are drawn (Epic Fight asks it too): nothing that the Eclipse Frame covers. */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin {
    @Inject(method = "setModelProperties", at = @At("TAIL"))
    private void arcanes$covered(AbstractClientPlayer player, CallbackInfo ci) {
        EclipseClient.covered(((PlayerRenderer) (Object) this).getModel(), player);
    }
}
