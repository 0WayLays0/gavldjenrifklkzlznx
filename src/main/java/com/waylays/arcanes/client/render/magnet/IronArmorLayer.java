package com.waylays.arcanes.client.render.magnet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.terra.StoneArmor;
import com.waylays.arcanes.entity.magnet.MagnetForms;
import com.waylays.arcanes.entity.magnet.MagnetScene;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;

/** The plates of Iron Assembly on the body that wears them (any with arms and legs like a player's). */
public class IronArmorLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    public IronArmorLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource out, int light, T entity, float limbSwing, float limbSwingAmount, float pt, float ageInTicks, float netHeadYaw, float headPitch) {
        MagnetScene armor = MagnetForms.armor(entity);
        if (armor == null || entity.isInvisible()) {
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
            IronArmor.worn(ps, b, part, armor, pt, light);
            ps.popPose();
        }
        b.flush(out);
    }
}
