package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.entity.cosmos.TimeLoop;
import com.waylays.arcanes.spells.cosmos.Cosmos;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A time loop round its prisoner: a golden clock ring at its waist (sixty ticks, twelve hour marks) slowly turning, an
 * arc of orange light sweeping it once a loop, a bead of light for each loop still to come, and the prisoner itself
 * shimmering with the loop's light.
 */
public class TimeLoopRenderer extends EntityRenderer<TimeLoop> {
    public TimeLoopRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(TimeLoop loop, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        LivingEntity target = loop.getTarget();
        if (target == null) {
            return;
        }
        float age = loop.tickCount + partialTicks;
        float appear = Mth.clamp(age / 8, 0, 1);
        int done = (int) (age / TimeLoop.PERIOD);
        float sweep = (age % TimeLoop.PERIOD) / TimeLoop.PERIOD;
        Vec3 off = target.getPosition(partialTicks).subtract(loop.getPosition(partialTicks));
        poseStack.pushPose();
        poseStack.translate(off.x, off.y, off.z);
        // The prisoner, shimmering
        if (!CosmosRender.inEcho()) {
            CosmosRender.echo(target, poseStack, buffer, partialTicks, Cosmos.AMBER, .22f + .12f * Mth.sin(age * .4f), age * .03f);
        }
        // A clock dial behind its head: ticking on through the loop, its hands whirling back as the loop closes
        float since = age % TimeLoop.PERIOD;
        float back = since < 10 && done > 0 ? 1 - since / 10 : 0;
        float minute = since / TimeLoop.PERIOD - back * 2.5f;
        poseStack.pushPose();
        poseStack.translate(0, target.getBbHeight() + .75f, 0);
        poseStack.mulPose(net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        poseStack.mulPose(Axis.YP.rotationDegrees(180));
        CosmosRender.clock(poseStack, buffer, .55f + .1f * back, .9f * appear, minute / 12f + .3f, minute, -1);
        poseStack.popPose();
        float radius = target.getBbWidth() * .5f + .85f;
        poseStack.translate(0, target.getBbHeight() * .55f, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(age * 1.2f));
        poseStack.mulPose(Axis.XP.rotationDegrees(8 * Mth.sin(age * .05f)));
        SceneBuffers dial = SceneBuffers.begin();
        TimeArt.ring(poseStack, dial, radius, sweep, false, appear);
        dial.flush(buffer);
        // A bead for each loop still to come
        int left = Math.max(0, loop.getLoops() - done);
        for (int k = 0; k < left; k++) {
            float a = Mth.PI + (k - (left - 1) * .5f) * .28f;
            poseStack.pushPose();
            poseStack.translate(Mth.cos(a) * radius, .22f, Mth.sin(a) * radius);
            CosmosRender.star(poseStack, buffer, .3f, Cosmos.AMBER, appear, age * 4);
            poseStack.popPose();
        }
        poseStack.popPose();
        super.render(loop, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(TimeLoop loop) {
        return GlyphRender.STROKE;
    }
}
