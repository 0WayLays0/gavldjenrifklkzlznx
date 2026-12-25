package com.waylays.arcanes.spells.mixin;

import com.waylays.arcanes.entity.umbra.ShadeRules;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No one bumps into a shadow, nor is it pushed on by those it goes under, or by the body it is in (Shadow Pool, Possession). */
@Mixin(Entity.class)
public abstract class EntityPushMixin {
    @Inject(method = "push(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void arcanes$through(Entity other, CallbackInfo ci) {
        if (ShadeRules.through((Entity) (Object) this, other)) {
            ci.cancel();
        }
    }
}
