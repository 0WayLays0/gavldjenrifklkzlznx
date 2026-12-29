package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.entity.rune.RuneShard;
import com.waylays.arcanes.spells.rune.RuneFx;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A shard broken off an old rune stone, spinning point first along its flight, its rune shining. */
public class RuneShardRenderer extends EntityRenderer<RuneShard> {
    private static final int FULL = LightTexture.FULL_BRIGHT;

    public RuneShardRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(RuneShard shard, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = shard.tickCount + partialTicks;
        Vec3 v = shard.getDeltaMovement();
        float yaw = (float) (Mth.atan2(v.x, v.z) * Mth.RAD_TO_DEG);
        float pitch = (float) (Mth.atan2(v.y, v.horizontalDistance()) * Mth.RAD_TO_DEG);
        poseStack.pushPose();
        poseStack.translate(0, shard.getBbHeight() * .5f, 0);
        // The stone, along the flight, spinning (first: the glow over it writes no depth)
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
        poseStack.mulPose(Axis.ZP.rotationDegrees(age * 30));
        // Its point first
        poseStack.mulPose(Axis.XP.rotationDegrees(90));
        poseStack.translate(0, -.4f, 0);
        SceneBuffers out = SceneBuffers.begin();
        Menhir.draw(poseStack, out, Menhir.Shape.SHARD, 1, packedLight, RuneFx.SILVER, 1, 0);
        out.flush(buffer);
        poseStack.popPose();
        // Then its glow and rune, turned to the viewer
        poseStack.pushPose();
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        RenderHelper.billboard(buffer.getBuffer(SpellRenderTypes.glow(RuneRender.GLOW)), poseStack.last(), .45f, RuneRender.additive(RuneFx.GLOW, .7f), FULL);
        poseStack.popPose();
        poseStack.popPose();
        super.render(shard, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(RuneShard entity) {
        return RuneRender.GLYPHS;
    }
}
