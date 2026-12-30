package com.waylays.arcanes.compat.epicfight;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.steam.SteamArms;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.renderer.patched.layer.PatchedLayer;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The arcane prosthesis on a player Epic Fight draws, in the place of client/render/steam/SteamArmLayer (see {@link EfRingBracers}, which puts it there): it hangs
 * from the shoulder Epic Fight moves and bends where its elbow bends, strikes and all; their own arm is not drawn ({@link SteamArms#covered}). Client only; only
 * loaded when Epic Fight is there.
 */
public final class EfArm extends PatchedLayer<LivingEntity, LivingEntityPatch<LivingEntity>, HumanoidModel<LivingEntity>,
        RenderLayer<LivingEntity, HumanoidModel<LivingEntity>>> {
    /** How many times it was drawn (for the client test). */
    private static int drawn;

    @Override
    protected void renderLayer(LivingEntityPatch<LivingEntity> patch, LivingEntity entity, RenderLayer<LivingEntity, HumanoidModel<LivingEntity>> vanillaLayer,
            PoseStack poseStack, MultiBufferSource buffer, int packedLight, OpenMatrix4f[] poses, float bob, float yRot, float xRot, float partialTicks) {
        Armature armature = patch.getArmature();
        if (entity == null || entity.isInvisible() || poses == null || armature == null || !SteamArms.worn(entity)) {
            return;
        }
        boolean right = entity.getMainArm() == HumanoidArm.RIGHT;
        Joint arm = armature.searchJointByName(right ? "Arm_R" : "Arm_L"), fore = armature.searchJointByName(right ? "Hand_R" : "Hand_L");
        if (arm == null || fore == null || arm.getId() >= poses.length || fore.getId() >= poses.length || poses[arm.getId()] == null || poses[fore.getId()] == null) {
            return;
        }
        Matrix4f armRest = EfBody.rest(arm), foreRest = EfBody.rest(fore);
        Matrix4f upper = OpenMatrix4f.exportToMojangMatrix(poses[arm.getId()]).mul(new Matrix4f(armRest).invert());
        Matrix4f lower = OpenMatrix4f.exportToMojangMatrix(poses[fore.getId()]).mul(new Matrix4f(foreRest).invert());
        Vector3f shoulder = EfBody.shoulder(armRest, right);
        Quaternionf down = EfBody.hung(armRest, foreRest), up = new Quaternionf(down).invert();
        // The arm's own space as the game's model has it: from the shoulder, Y down it, its front -Z
        Matrix4f own = new Matrix4f(upper).translate(shoulder).rotate(up).scale(-1, -1, 1);
        // Which way the forearm goes, seen from there
        Vector3f way = lower.transformDirection(up.transform(new Vector3f(0, -1, 0)));
        new Matrix4f(own).invert().transformDirection(way).normalize();
        float side = right ? 1 : -1, bend = (float) Math.acos(Mth.clamp(way.y, -1, 1)), sure = Mth.clamp((bend - .12f) / .4f, 0, 1);
        float round = (float) Mth.atan2(-way.x * side, -way.z) * sure;
        poseStack.pushPose();
        MathUtils.mulStack(poseStack, OpenMatrix4f.importFromMojangMatrix(own));
        if (!right) {
            poseStack.scale(-1, 1, 1);
        }
        // Its elbow only bends one way: the whole arm turns a little so that it is that way
        poseStack.mulPose(new Quaternionf().rotationY(round));
        SceneBuffers b = SceneBuffers.begin();
        SteamArms.draw(poseStack, b, entity, Mth.clamp(bend, .04f, 2.4f), partialTicks, packedLight);
        b.flush(buffer);
        poseStack.popPose();
        drawn++;
    }

    public static int drawn() {
        return drawn;
    }
}
