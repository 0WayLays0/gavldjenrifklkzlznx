package com.waylays.arcanes.spells.mixin;

import com.waylays.arcanes.client.render.exo.ExoClient;
import com.waylays.arcanes.client.render.steam.SteamArms;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A chestplate has no sleeve on the side of an arcane prosthesis: it is an armour of its own. Nor are there leggings where the exoskeleton's legs are out. */
@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin {
    @Inject(method = "setPartVisibility", at = @At("TAIL"))
    private void arcanes$noSleeve(HumanoidModel<?> model, EquipmentSlot slot, CallbackInfo ci) {
        SteamArms.noSleeve(model);
        ExoClient.noLeggings(model);
        com.waylays.arcanes.client.render.steam.LegClient.noLegging(model);
    }
}
