package com.waylays.arcanes.client.render.steam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.steam.ArmForm;
import com.waylays.arcanes.entity.steam.SteamForms;
import com.waylays.arcanes.entity.steam.SteamScene;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;

/** The arcane prosthesis on the body of whoever has it, in place of their own arm (which {@link SteamArms#hide} puts away). */
public class SteamArmLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    public SteamArmLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource out, int light, T entity, float limbSwing, float limbSwingAmount, float pt, float ageInTicks, float netHeadYaw, float headPitch) {
        SteamScene arm = SteamForms.arm(entity);
        if (arm == null || entity.isInvisible()) {
            return;
        }
        boolean right = entity.getMainArm() == HumanoidArm.RIGHT;
        ModelPart bone = right ? getParentModel().rightArm : getParentModel().leftArm;
        float up = SteamArms.raised(entity, arm, pt), x = bone.xRot, y = bone.yRot, z = bone.zRot;
        up = up * up * (3 - 2 * up);
        if (up > 0) {
            float tx = -Mth.HALF_PI + headPitch * Mth.DEG_TO_RAD, ty = netHeadYaw * Mth.DEG_TO_RAD, tz = 0, since = arm.sinceAct(pt);
            if (SteamArms.form(entity, arm) == ArmForm.BLADE && since < 12) {
                // The blade swept across, one way then the other
                float s = (arm.acts() % 2 == 0 ? 1 : -1) * (right ? 1 : -1);
                ty += s * (1.15f - 2.3f * BossMesh.ramp(since, 0, 5)) * (1 - BossMesh.ramp(since, 7, 12));
            }
            x = Mth.lerp(up, x, tx);
            y = Mth.lerp(up, y, ty);
            z = Mth.lerp(up, z, tz);
        }
        SceneBuffers b = SceneBuffers.begin();
        ps.pushPose();
        ps.translate(bone.x / 16, bone.y / 16, bone.z / 16);
        ps.mulPose(new Quaternionf().rotationZYX(z, y, x));
        if (!right) {
            ps.scale(-1, 1, 1);
        }
        SteamArm.draw(ps, b, SteamArms.stance(entity, arm, Mth.lerp(up, .38f, .08f), pt), light);
        ps.popPose();
        b.flush(out);
    }
}
