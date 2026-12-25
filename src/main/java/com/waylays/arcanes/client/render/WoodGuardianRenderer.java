package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.entity.wood.WoodGuardian;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;


/**
 * The Sylvan Guardian (its shape is {@link GuardianArt}'s): it walks with heavy, bent-kneed steps, turns its head to look, brings both arms
 * down on its foe, plunges its hands into the ground, and pulls itself out of the earth as it comes, clods and flowers round it.
 */
public class WoodGuardianRenderer extends EntityRenderer<WoodGuardian> {
    public WoodGuardianRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 1;
    }

    @Override
    public void render(WoodGuardian guardian, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int light) {
        float age = guardian.tickCount + partialTicks;
        float formed = Mth.clamp(age / WoodGuardian.FORM_TICKS, 0, 1);
        formed = 1 - (1 - formed) * (1 - formed);
        float bodyYaw = Mth.rotLerp(partialTicks, guardian.yBodyRotO, guardian.yBodyRot);
        float headYaw = Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(partialTicks, guardian.yHeadRotO, guardian.yHeadRot) - bodyYaw), -50, 50);
        float hurt = guardian.hurtTime > 0 ? guardian.hurtTime / 10f : 0;
        if (formed < 1) {
            // The ground it pulls itself out of
            WoodArt.glade(poseStack, buffer, 0, 0, 0, 2 * Math.min(1, formed * 3), guardian.getId() & 3, light);
            WoodArt.clods(WoodArt.solid(buffer, com.waylays.arcanes.ArcanesOublies.id("textures/entity/wood/soil.png")), poseStack.last(), 0, 0, 1.3f, 16, guardian.getId() * 53, light);
        }
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
        poseStack.translate(0, -4.8f * (1 - formed), 0);
        poseStack.mulPose(Axis.XP.rotation(-.1f * hurt));
        GuardianArt.draw(poseStack, buffer, light, new GuardianArt.Stance(guardian.walkAnimation.position(partialTicks), Math.min(1, guardian.walkAnimation.speed(partialTicks) * 1.4f), headYaw,
                age - guardian.getSlamTick(), WoodGuardian.SLAM_TICKS, age - guardian.getRootsTick(), age, formed), guardian.getId() * 53);
        poseStack.popPose();
        super.render(guardian, entityYaw, partialTicks, poseStack, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(WoodGuardian guardian) {
        return WoodRender.BARK;
    }
}
