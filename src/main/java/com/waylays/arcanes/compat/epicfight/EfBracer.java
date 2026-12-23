package com.waylays.arcanes.compat.epicfight;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.rp.bracer.Bracer;
import com.waylays.arcanes.rp.holo.client.BracerLayer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.renderer.patched.layer.PatchedLayer;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/** The staff's bracer on a player Epic Fight draws, on the forearm it moves (see {@link EfRingBracers}, which puts it there). Client only; only loaded when Epic Fight is there. */
public final class EfBracer extends PatchedLayer<LivingEntity, LivingEntityPatch<LivingEntity>, HumanoidModel<LivingEntity>, RenderLayer<LivingEntity, HumanoidModel<LivingEntity>>> {
    @Override
    protected void renderLayer(LivingEntityPatch<LivingEntity> patch, LivingEntity entity, RenderLayer<LivingEntity, HumanoidModel<LivingEntity>> vanillaLayer,
            PoseStack poseStack, MultiBufferSource buffer, int packedLight, OpenMatrix4f[] poses, float bob, float yRot, float xRot, float partialTicks) {
        ItemStack bracer = entity == null || entity.isInvisible() || poses == null ? ItemStack.EMPTY : Bracer.worn(entity);
        Armature armature = patch.getArmature();
        Joint joint = bracer.isEmpty() || armature == null ? null : armature.searchJointByName("Hand_L");
        int id = joint == null ? -1 : joint.getId();
        if (id < 0 || id >= poses.length || poses[id] == null) {
            return;
        }
        poseStack.pushPose();
        MathUtils.mulStack(poseStack, poses[id]);
        // This bone begins at the elbow
        poseStack.translate(0, 2.6f / 16, 0);
        BracerLayer.hung(poseStack, buffer, entity, bracer, packedLight, partialTicks);
        poseStack.popPose();
    }
}
