package com.waylays.arcanes.compat.epicfight;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.eclipse.EclipseClient;
import com.waylays.arcanes.client.render.eclipse.EclipseSuit;
import com.waylays.arcanes.entity.eclipse.EclipseScene;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.renderer.patched.layer.PatchedLayer;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import java.util.Map;

/**
 * The Eclipse Frame on a player Epic Fight draws, on the bones it moves, in the place of client/render/eclipse/EclipseLayer
 * (see {@link EfRingBracers}, which puts it there). Its parts are those of that skeleton: elbows and knees bend as Epic Fight's
 * animations have them. Client only; only loaded when Epic Fight is there.
 */
public final class EfEclipseSuit extends PatchedLayer<LivingEntity, LivingEntityPatch<LivingEntity>, HumanoidModel<LivingEntity>,
        RenderLayer<LivingEntity, HumanoidModel<LivingEntity>>> {
    private static final Map<String, EclipseSuit.Part> BONES = Map.of("Head", EclipseSuit.Part.HEAD, "Chest", EclipseSuit.Part.BODY, "Arm_R", EclipseSuit.Part.RIGHT_ARM, "Arm_L", EclipseSuit.Part.LEFT_ARM,
            "Hand_R", EclipseSuit.Part.RIGHT_FOREARM, "Hand_L", EclipseSuit.Part.LEFT_FOREARM, "Thigh_R", EclipseSuit.Part.RIGHT_THIGH, "Thigh_L", EclipseSuit.Part.LEFT_THIGH,
            "Leg_R", EclipseSuit.Part.RIGHT_SHIN, "Leg_L", EclipseSuit.Part.LEFT_SHIN);

    @Override
    protected void renderLayer(LivingEntityPatch<LivingEntity> patch, LivingEntity entity, RenderLayer<LivingEntity, HumanoidModel<LivingEntity>> vanillaLayer,
            PoseStack poseStack, MultiBufferSource buffer, int packedLight, OpenMatrix4f[] poses, float bob, float yRot, float xRot, float partialTicks) {
        if (entity == null || entity.isInvisible() || poses == null) {
            return;
        }
        EclipseScene worn = EclipseScene.worn(entity);
        Armature armature = patch.getArmature();
        if (worn == null || armature == null) {
            return;
        }
        EclipseSuit.State st = EclipseClient.state(worn, partialTicks);
        SceneBuffers b = SceneBuffers.begin();
        BONES.forEach((name, part) -> {
            Joint joint = armature.searchJointByName(name);
            int id = joint == null ? -1 : joint.getId();
            if (id >= 0 && id < poses.length && poses[id] != null) {
                poseStack.pushPose();
                MathUtils.mulStack(poseStack, poses[id]);
                if (part == EclipseSuit.Part.HEAD || part == EclipseSuit.Part.BODY) {
                    // These two bones run up, the suit's parts down from their top: the chest's bone starts at its middle
                    poseStack.translate(0, part == EclipseSuit.Part.BODY ? 6 / 16f : 0, 0);
                    poseStack.mulPose(new Quaternionf().rotationX(Mth.PI));
                }
                EclipseSuit.draw(poseStack, b, part, st, packedLight);
                poseStack.popPose();
            }
        });
        b.flush(buffer);
    }
}
