package com.waylays.arcanes.compat.epicnpc.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.compat.epicfight.EfSizeClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * The body Epic Fight draws in the first-person view, at the player's own size (/taille): the pose stack it is drawn
 * with, already set at the body's feet, is scaled as it is handed to the mesh (see {@link EfSizeClient}). Client only;
 * only applied when Epic Fight is installed (its target is optional).
 */
@Pseudo
@Mixin(targets = "yesman.epicfight.client.renderer.FirstPersonRenderer", remap = false)
public abstract class FirstPersonRendererMixin {
    @ModifyArg(method = "render", at = @At(value = "INVOKE", target = "Lyesman/epicfight/client/mesh/HumanoidMesh;draw", remap = false), index = 0,
            remap = false, require = 0)
    private PoseStack arcanes$playerSize(PoseStack poseStack) {
        return EfSizeClient.firstPerson(poseStack);
    }
}
