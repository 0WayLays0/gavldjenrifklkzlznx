package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.entity.rings.RingBracers;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

/**
 * The eight rings worn on the forearms, four on each, while a spell of the Rings is at work and for a while after:
 * dark bronze, a line of fire running in them, turning slowly, each its own way; those a spell has taken are missing
 * until it gives them back. Under Epic Fight,
 * which draws the player's body from its own skeleton, compat/epicfight/EfRingBracers draws them in this layer's place,
 * on the forearms it moves.
 */
public class RingBracersLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    public RingBracersLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (entity.isInvisible()) {
            return;
        }
        float shown = RingBracers.shown(entity.getId(), entity.level().getGameTime());
        if (shown <= .01f) {
            return;
        }
        float u = 1 / 16f;
        for (int arm = 0; arm < 2; arm++) {
            ModelPart part = arm == 0 ? getParentModel().rightArm : getParentModel().leftArm;
            float side = arm == 0 ? -1 : 1;
            poseStack.pushPose();
            part.translateAndRotate(poseStack);
            // The arm's own space: sixteenths of a block, Y down along the arm from the shoulder
            forearm(poseStack, buffer, packedLight, shown, RingBracers.gone(entity.getId(), entity.level().getGameTime(), arm), ageInTicks, side * .8f * u, 5.4f * u, 1.25f * u, 2.7f * u);
            poseStack.popPose();
        }
    }

    /**
     * The four rings of one forearm, in the arm's own space (Y along it): the first {@code first} down it, the others
     * {@code step} apart, {@code side} off its middle, each {@code radius} round; the {@code gone} nearest the hand are not there (a
     * spell has them). Also used on Epic Fight's arms
     * (compat/epicfight/EfRingBracers).
     */
    public static void forearm(PoseStack poseStack, MultiBufferSource buffer, int packedLight, float shown, int gone, float ageInTicks, float side, float first,
                               float step, float radius) {
        for (int k = 0; k < 4 - gone; k++) {
            Vector3f at = new Vector3f(side, first + k * step, 0);
            float spin = ageInTicks * .04f * (k % 2 == 0 ? 1 : -1) + k;
            float glow = shown * (.55f + .3f * Mth.sin(ageInTicks * .15f + k));
            RingArt.ring(poseStack, buffer, at, new Vector3f(0, 1, 0), radius * (.92f + .2f * shown), step * .72f, spin, glow, packedLight);
        }
    }
}
