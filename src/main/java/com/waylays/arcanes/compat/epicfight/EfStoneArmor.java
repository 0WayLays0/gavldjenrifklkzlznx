package com.waylays.arcanes.compat.epicfight;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.terra.StoneArmor;
import com.waylays.arcanes.entity.terra.StoneForms;
import com.waylays.arcanes.entity.terra.TerraScene;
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

import java.util.Map;

/**
 * The granite of the Bastion and the basalt of the Colossus on a player Epic Fight draws, on the bones it moves, in the place
 * of client/render/terra/StoneArmorLayer (see {@link EfRingBracers}, which puts it there). The plates are the same on every
 * side of a bone. Client only; only loaded when Epic Fight is there.
 */
public final class EfStoneArmor extends PatchedLayer<LivingEntity, LivingEntityPatch<LivingEntity>, HumanoidModel<LivingEntity>,
        RenderLayer<LivingEntity, HumanoidModel<LivingEntity>>> {
    private static final Map<String, StoneArmor.Bone> BONES = Map.of("Arm_R", StoneArmor.Bone.UPPER_ARM, "Arm_L", StoneArmor.Bone.UPPER_ARM,
            "Hand_R", StoneArmor.Bone.FOREARM, "Hand_L", StoneArmor.Bone.FOREARM, "Thigh_R", StoneArmor.Bone.THIGH, "Thigh_L", StoneArmor.Bone.THIGH,
            "Leg_R", StoneArmor.Bone.SHIN, "Leg_L", StoneArmor.Bone.SHIN, "Chest", StoneArmor.Bone.CHEST);

    @Override
    protected void renderLayer(LivingEntityPatch<LivingEntity> patch, LivingEntity entity, RenderLayer<LivingEntity, HumanoidModel<LivingEntity>> vanillaLayer,
            PoseStack poseStack, MultiBufferSource buffer, int packedLight, OpenMatrix4f[] poses, float bob, float yRot, float xRot, float partialTicks) {
        if (entity == null || entity.isInvisible() || poses == null) {
            return;
        }
        TerraScene bastion = StoneForms.of(entity, TerraScene.Kind.BASTION), stride = StoneForms.of(entity, TerraScene.Kind.STRIDE);
        Armature armature = patch.getArmature();
        if (bastion == null && stride == null || armature == null) {
            return;
        }
        SceneBuffers b = SceneBuffers.begin();
        BONES.forEach((name, bone) -> {
            Joint joint = armature.searchJointByName(name);
            int id = joint == null ? -1 : joint.getId();
            if (id >= 0 && id < poses.length && poses[id] != null) {
                poseStack.pushPose();
                MathUtils.mulStack(poseStack, poses[id]);
                StoneArmor.worn(poseStack, b, bone, bastion, stride, partialTicks, packedLight);
                poseStack.popPose();
            }
        });
        b.flush(buffer);
    }
}
