package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.entity.bone.HowlingSkull;
import com.waylays.arcanes.spells.bone.BoneFx;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The Howling Skull: a great horned skull carved in cubes, flying jaws first, snapping, its sockets on fire, embers streaming behind it.
 */
public class HowlingSkullRenderer extends EntityRenderer<HowlingSkull> {
    private static final float SIZE = 1.15f;

    public HowlingSkullRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(HowlingSkull skull, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = skull.tickCount + partialTicks;
        Vec3 motion = skull.getDeltaMovement();
        Vector3f dir = motion.lengthSqr() < 1.0E-6 ? new Vector3f(0, 0, 1) : new Vector3f((float) motion.x, (float) motion.y, (float) motion.z).normalize();
        float mid = skull.getBbHeight() * .5f;
        poseStack.pushPose();
        poseStack.translate(0, mid, 0);
        poseStack.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 0, 1), dir));
        // The fire it leaves behind, cube after cube going out
        VertexConsumer embers = WoodArt.white(buffer);
        for (int i = 0; i < 26; i++) {
            float t = (i + age * 1.3f % 1) / 26, a = i * 2.4f + age * .12f, r = (.42f - .30f * t) * (.4f + .6f * BoneFx.hash(i * 7)), h = Blocky.PX * (3.4f - 3 * t) * (.6f + .4f * BoneFx.hash(i));
            Blocky.box(embers, poseStack.last(), Mth.cos(a) * r, Mth.sin(a) * r + .1f, -.45f - 3.2f * t, h, h, h * 1.5f, GlyphRender.FULL, BoneArt.ember(t), 0);
        }
        poseStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(Mth.sin(age * .2f) * 12));
        poseStack.translate(0, -SIZE * .55f, 0);
        BoneArt.skull(poseStack, buffer, packedLight, SIZE, .15f + .55f * Math.abs(Mth.sin(age * .45f)), 1, true, age, skull.getId());
        poseStack.popPose();
        super.render(skull, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(HowlingSkull skull) {
        return BoneRender.BONE;
    }
}
