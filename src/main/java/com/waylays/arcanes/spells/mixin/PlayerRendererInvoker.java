package com.waylays.arcanes.spells.mixin;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** What a player's renderer sets on the model before drawing it (crouching, how the arms hold what is in hand). */
@Mixin(PlayerRenderer.class)
public interface PlayerRendererInvoker {
    @Invoker("setModelProperties")
    void arcanes$setModelProperties(AbstractClientPlayer player);
}
