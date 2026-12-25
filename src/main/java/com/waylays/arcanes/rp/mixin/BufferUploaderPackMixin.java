package com.waylays.arcanes.rp.mixin;

import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.MeshData;
import com.waylays.arcanes.client.render.pack.PackDraws;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Under a shader pack, what the mod draws its own way waits for the end of the pack's picture (see PackDraws). */
@Mixin(BufferUploader.class)
public abstract class BufferUploaderPackMixin {
    @Inject(method = "drawWithShader", at = @At("HEAD"), cancellable = true)
    private static void arcanes$keeps(MeshData mesh, CallbackInfo ci) {
        if (PackDraws.keeps(mesh)) {
            ci.cancel();
        }
    }
}
