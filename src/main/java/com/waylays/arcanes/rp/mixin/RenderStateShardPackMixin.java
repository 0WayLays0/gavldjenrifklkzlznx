package com.waylays.arcanes.rp.mixin;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.pack.PackDraws;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells, under a shader pack, which render type is being drawn with (see PackDraws). */
@Mixin(RenderStateShard.class)
public abstract class RenderStateShardPackMixin {
    @Shadow
    @Final
    protected String name;

    @Inject(method = "setupRenderState", at = @At("HEAD"))
    private void arcanes$sets(CallbackInfo ci) {
        if (PackDraws.inside() && name.startsWith(ArcanesOublies.MODID) && (Object) this instanceof RenderType type) {
            PackDraws.sets(type);
        }
    }

    @Inject(method = "clearRenderState", at = @At("HEAD"))
    private void arcanes$clears(CallbackInfo ci) {
        if (PackDraws.inside() && name.startsWith(ArcanesOublies.MODID) && (Object) this instanceof RenderType type) {
            PackDraws.clears(type);
        }
    }
}
