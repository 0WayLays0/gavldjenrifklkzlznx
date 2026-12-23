package com.waylays.arcanes.compat.epicfight;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.steam.LegLayer;
import com.waylays.arcanes.entity.steam.LegScene;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.renderer.patched.layer.PatchedLayer;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The Galvanic Leg on a player Epic Fight draws, on the bones it moves, in the place of client/render/steam/LegLayer (see {@link EfRingBracers}, which puts it
 * there): their own knee bends it. Client only; only loaded when Epic Fight is there.
 */
public final class EfLeg extends PatchedLayer<LivingEntity, LivingEntityPatch<LivingEntity>, HumanoidModel<LivingEntity>,
        RenderLayer<LivingEntity, HumanoidModel<LivingEntity>>> {
    @Override
    protected void renderLayer(LivingEntityPatch<LivingEntity> patch, LivingEntity entity, RenderLayer<LivingEntity, HumanoidModel<LivingEntity>> vanillaLayer,
            PoseStack poseStack, MultiBufferSource buffer, int packedLight, OpenMatrix4f[] poses, float bob, float yRot, float xRot, float partialTicks) {
        LegScene leg = entity == null || entity.isInvisible() || poses == null ? null : LegScene.worn(entity);
        Armature armature = patch.getArmature();
        if (leg == null || armature == null) {
            return;
        }
        SceneBuffers b = SceneBuffers.begin();
        for (int part = 0; part < 2; part++) {
            Joint joint = armature.searchJointByName(part == 0 ? "Thigh_R" : "Leg_R");
            int id = joint == null ? -1 : joint.getId();
            if (id >= 0 && id < poses.length && poses[id] != null) {
                poseStack.pushPose();
                MathUtils.mulStack(poseStack, poses[id]);
                LegLayer.half(poseStack, b, leg, entity, part == 0, partialTicks, packedLight);
                poseStack.popPose();
            }
        }
        b.flush(buffer);
    }
}
