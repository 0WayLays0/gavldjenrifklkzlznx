package com.waylays.arcanes.compat.epicnpc.mixin;

import com.waylays.arcanes.compat.epicfight.EfDress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.LivingEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/** The armour Epic Fight draws leaves out what a machine has taken the place of (see {@link EfDress}). */
@Pseudo
@Mixin(targets = "yesman.epicfight.client.renderer.patched.layer.WearableItemLayer", remap = false)
public abstract class WearableItemLayerMixin {
    private static final String LAYER = "renderLayer(Lyesman/epicfight/world/capabilities/entitypatch/LivingEntityPatch;Lnet/minecraft/world/entity/LivingEntity;"
            + "Lnet/minecraft/client/renderer/entity/layers/HumanoidArmorLayer;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;"
            + "I[Lyesman/epicfight/api/utils/math/OpenMatrix4f;FFFF)V";

    @Inject(method = LAYER, at = @At("HEAD"), remap = false, require = 0)
    private void arcanes$whoseArmour(LivingEntityPatch<?> patch, LivingEntity entity, HumanoidArmorLayer<?, ?, ?> layer, PoseStack ps, MultiBufferSource buffer, int light, OpenMatrix4f[] poses,
                                     float bob, float yRot, float xRot, float partialTicks, CallbackInfo ci) {
        EfDress.begins(patch, entity);
    }

    @Inject(method = LAYER, at = @At("RETURN"), remap = false, require = 0)
    private void arcanes$armourDone(LivingEntityPatch<?> patch, LivingEntity entity, HumanoidArmorLayer<?, ?, ?> layer, PoseStack ps, MultiBufferSource buffer, int light, OpenMatrix4f[] poses,
                                    float bob, float yRot, float xRot, float partialTicks, CallbackInfo ci) {
        EfDress.ends();
    }

    @ModifyVariable(method = {"renderArmor", "renderGlint", "renderTrim"}, at = @At("HEAD"), argsOnly = true, remap = false, require = 0)
    private SkinnedMesh arcanes$openArmour(SkinnedMesh mesh) {
        return EfDress.opened(mesh);
    }

    @ModifyVariable(method = {"renderArmor", "renderGlint", "renderTrim"}, at = @At("HEAD"), argsOnly = true, remap = false, require = 0)
    private OpenMatrix4f[] arcanes$foldedArmour(OpenMatrix4f[] poses) {
        return EfDress.folded(poses);
    }

    /** From its 21.18 on, Epic Fight draws most armour as the game's own model drew it, pass by pass. */
    @ModifyVariable(method = "renderRecordedPasses", at = @At("HEAD"), argsOnly = true, remap = false, require = 0)
    private static OpenMatrix4f[] arcanes$foldedPasses(OpenMatrix4f[] poses) {
        return EfDress.folded(poses);
    }
}
