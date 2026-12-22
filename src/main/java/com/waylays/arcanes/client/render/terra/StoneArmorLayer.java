package com.waylays.arcanes.client.render.terra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.terra.StoneForms;
import com.waylays.arcanes.entity.terra.TerraScene;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;

/** The stone of Granite Bastion and Colossus Stride on the body that wears it (any with arms and legs like a player's). */
public class StoneArmorLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    public StoneArmorLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource out, int light, T entity, float limbSwing, float limbSwingAmount, float pt, float ageInTicks, float netHeadYaw, float headPitch) {
        TerraScene bastion = StoneForms.of(entity, TerraScene.Kind.BASTION), stride = StoneForms.of(entity, TerraScene.Kind.STRIDE);
        if (bastion == null && stride == null || entity.isInvisible()) {
            return;
        }
        M model = getParentModel();
        SceneBuffers b = SceneBuffers.begin();
        for (StoneArmor.Part part : StoneArmor.Part.values()) {
            ModelPart bone = switch (part) {
                case RIGHT_ARM -> model.rightArm;
                case LEFT_ARM -> model.leftArm;
                case RIGHT_LEG -> model.rightLeg;
                case LEFT_LEG -> model.leftLeg;
                case BODY -> model.body;
            };
            ps.pushPose();
            bone.translateAndRotate(ps);
            StoneArmor.worn(ps, b, part, bastion, stride, pt, light);
            ps.popPose();
        }
        if (stride != null) {
            // The veins over the skin itself
            float k = StoneArmor.glow(stride, pt);
            if (k > .02f) {
                model.renderToBuffer(ps, BossMesh.light(b, TerraLook.SKIN_VEINS), TerraKit.FULL, OverlayTexture.NO_OVERLAY, BossMesh.glow(TerraKit.GOLD, Math.min(1, k * 1.3f)));
            }
        }
        b.flush(out);
    }
}
