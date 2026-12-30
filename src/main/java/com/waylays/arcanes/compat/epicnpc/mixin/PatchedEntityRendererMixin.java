package com.waylays.arcanes.compat.epicnpc.mixin;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.compat.epicfight.EfBody;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/** Once Epic Fight has posed its skeleton: a caster's arms cast (see {@link EfBody}). */
@Pseudo
@Mixin(targets = "yesman.epicfight.client.renderer.patched.entity.PatchedEntityRenderer", remap = false)
public abstract class PatchedEntityRendererMixin {
    @Unique
    private static boolean arcanes$failed;

    @Inject(method = "setArmaturePose", at = @At("TAIL"), remap = false, require = 0)
    private void arcanes$castingArms(LivingEntityPatch<?> patch, Armature armature, float partialTicks, CallbackInfo ci) {
        if (arcanes$failed) {
            return;
        }
        try {
            EfBody.pose(patch, armature, partialTicks);
        } catch (LinkageError | RuntimeException e) {
            // Another version of it: its bodies are drawn as it draws them
            arcanes$failed = true;
            ArcanesOublies.LOGGER.warn("Casting arms could not be given to Epic Fight's bodies: {}", e.toString());
        }
    }
}
