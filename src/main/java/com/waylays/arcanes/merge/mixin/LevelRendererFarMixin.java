package com.waylays.arcanes.merge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import fr.eclipse.creatures.entity.Phalyndre;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Phalyndre is drawn over ground that is not (see {@link TrackedEntityMixin}): the game draws no creature where it has built no ground. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererFarMixin {
    @WrapOperation(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;isSectionCompiled(Lnet/minecraft/core/BlockPos;)Z"), require = 0)
    private boolean arcanes$farGiant(LevelRenderer self, BlockPos pos, Operation<Boolean> built, @Local Entity entity) {
        return entity instanceof Phalyndre || built.call(self, pos);
    }
}
