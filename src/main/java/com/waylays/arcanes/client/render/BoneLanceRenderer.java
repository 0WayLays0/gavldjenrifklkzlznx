package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.entity.bone.BoneLance;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * A flying bone: the lance, two long bones bound with sinew, a barbed blade at its end, cubes of crimson fire burning out behind it; or a
 * splinter, a small spike.
 */
public class BoneLanceRenderer extends EntityRenderer<BoneLance> {
    public BoneLanceRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BoneLance lance, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        Vec3 motion = lance.getDeltaMovement();
        if (motion.lengthSqr() < 1.0E-6) {
            return;
        }
        Vec3 dir = motion.normalize();
        boolean big = lance.getKind() == BoneLance.Kind.LANCE;
        float length = big ? 2.4f : .8f;
        float mid = lance.getBbHeight() * .5f;
        Vector3f f = new Vector3f((float) dir.x, (float) dir.y, (float) dir.z);
        poseStack.pushPose();
        poseStack.translate(0, mid, 0);
        BoneRender.alignUp(poseStack, f);
        // Turning about itself as it flies
        poseStack.mulPose(com.mojang.math.Axis.YP.rotation((lance.tickCount + partialTicks) * (big ? .35f : .7f)));
        BoneArt.lance(poseStack, buffer, packedLight, length, big, lance.tickCount + partialTicks, lance.getId() * 31);
        poseStack.popPose();
        super.render(lance, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(BoneLance lance) {
        return BoneRender.BONE;
    }
}
