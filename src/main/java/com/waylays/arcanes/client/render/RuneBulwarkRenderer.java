package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.entity.rune.RuneBulwark;
import com.waylays.arcanes.spells.rune.RuneFx;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A slab of the Runic Bulwark: an old broad stone, a serpent's band cut round it and runes down its middle, on both faces ({@link Menhir}). */
public class RuneBulwarkRenderer extends EntityRenderer<RuneBulwark> {

    public RuneBulwarkRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(RuneBulwark wall, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float standing = wall.standing(partialTicks);
        if (standing <= .001f) {
            return;
        }
        float age = wall.tickCount + partialTicks;
        boolean crumbling = age > wall.getLife();
        float shake = crumbling ? .05f * Mth.sin(age * 2.7f) : 0;
        SceneBuffers out = SceneBuffers.begin();
        poseStack.pushPose();
        poseStack.translate(shake, -(1 - standing) * 2.6f, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-wall.getYRot()));
        poseStack.mulPose(Axis.ZP.rotationDegrees((RuneRender.hash(wall.getId()) - .5f) * 3));
        float glow = (.65f + .35f * Mth.sin(age * .15f + wall.getId())) * Mth.clamp(age / RuneBulwark.RISE_TICKS, 0, 1) * (crumbling ? 1 - (age - wall.getLife()) / 6 : 1);
        Menhir.draw(poseStack, out, Menhir.Shape.WALL, .98f, packedLight, RuneFx.GLOW, glow, wall.getId());
        poseStack.popPose();
        Menhir.rubble(poseStack, out, .7f, 10, standing, packedLight, wall.getId());
        out.flush(buffer);
        super.render(wall, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(RuneBulwark entity) {
        return RuneRender.GLYPHS;
    }
}
