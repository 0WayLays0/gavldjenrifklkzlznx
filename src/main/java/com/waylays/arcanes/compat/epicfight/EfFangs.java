package com.waylays.arcanes.compat.epicfight;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.nightmare.NightmareFangs;
import com.waylays.arcanes.entity.nightmare.NightmareScene;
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
 * The blades of blood of the Crimson Fang Dance on a player Epic Fight draws, on the bones it moves, in the place of
 * client/render/nightmare/FangLayer (see {@link EfRingBracers}, which puts it there). Client only; only loaded when Epic Fight is there.
 */
public final class EfFangs extends PatchedLayer<LivingEntity, LivingEntityPatch<LivingEntity>, HumanoidModel<LivingEntity>,
        RenderLayer<LivingEntity, HumanoidModel<LivingEntity>>> {
    private static final String[] FOREARMS = {"Hand_R", "Hand_L"};

    @Override
    protected void renderLayer(LivingEntityPatch<LivingEntity> patch, LivingEntity entity, RenderLayer<LivingEntity, HumanoidModel<LivingEntity>> vanillaLayer,
            PoseStack poseStack, MultiBufferSource buffer, int packedLight, OpenMatrix4f[] poses, float bob, float yRot, float xRot, float partialTicks) {
        if (entity == null || entity.isInvisible() || poses == null) {
            return;
        }
        NightmareScene s = NightmareScene.fangsOf(entity);
        Armature armature = patch.getArmature();
        if (s == null || armature == null) {
            return;
        }
        SceneBuffers b = SceneBuffers.begin();
        for (int side = 0; side < 2; side++) {
            Joint joint = armature.searchJointByName(FOREARMS[side]);
            int id = joint == null ? -1 : joint.getId();
            if (id >= 0 && id < poses.length && poses[id] != null) {
                poseStack.pushPose();
                MathUtils.mulStack(poseStack, poses[id]);
                // This bone begins at the elbow, an arm at the shoulder
                poseStack.translate(0, -.25f, 0);
                NightmareFangs.worn(poseStack, b, side == 0 ? -1 : 1, s, partialTicks);
                poseStack.popPose();
            }
        }
        b.flush(buffer);
    }
}
