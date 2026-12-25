package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.entity.bone.SpineWhip;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * The Spine Whip: a chain of square vertebrae, smaller towards the tip, broken ribs on the first ones, a barbed sting at its end, the marrow
 * running crimson through them.
 */
public class SpineWhipRenderer extends EntityRenderer<SpineWhip> {
    public SpineWhipRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SpineWhip whip, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = whip.tickCount + partialTicks;
        if (SpineWhip.extension(age) <= .02f) {
            return;
        }
        int n = SpineWhip.SEGMENTS;
        Vector3f[] p = new Vector3f[n + 1];
        p[0] = new Vector3f(0, (float) SpineWhip.HEIGHT, 0);
        for (int i = 0; i < n; i++) {
            Vec3 v = whip.point(i, age);
            p[i + 1] = new Vector3f((float) v.x, (float) v.y, (float) v.z);
        }
        BoneArt.whip(poseStack, buffer, packedLight, p, age, whip.getId() * 13);
        super.render(whip, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public boolean shouldRender(SpineWhip whip, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(whip.getBoundingBox().inflate(whip.getReach() + 2));
    }

    @Override
    public ResourceLocation getTextureLocation(SpineWhip whip) {
        return BoneRender.BONE;
    }
}
