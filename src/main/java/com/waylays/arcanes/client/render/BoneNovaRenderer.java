package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.entity.bone.BoneNova;
import com.waylays.arcanes.spells.bone.BoneFx;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * The Bone Nova: barbed spikes of bone bursting out of the caster's body in every direction, the marrow burning in them, a ring of crimson
 * teeth running out on the ground; then drawing back in.
 */
public class BoneNovaRenderer extends EntityRenderer<BoneNova> {
    public BoneNovaRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BoneNova nova, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = nova.tickCount + partialTicks;
        float out = BoneNova.out(age);
        if (out <= .01f) {
            return;
        }
        Entity body = nova.body();
        float h = body == null ? 1 : body.getBbHeight() * .55f;
        float reach = nova.getReach();
        int seed = nova.getId() * 17;
        Vector3f[] dirs = new Vector3f[BoneNova.SPIKES];
        float[] lens = new float[dirs.length];
        for (int i = 0; i < dirs.length; i++) {
            Vec3 d = BoneNova.direction(i);
            dirs[i] = new Vector3f((float) d.x, (float) d.y, (float) d.z);
            lens[i] = reach * (.75f + .35f * BoneFx.hash(seed + i)) * out;
        }
        BoneArt.nova(poseStack, buffer, packedLight, dirs, lens, h, out, age, seed);
        super.render(nova, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(BoneNova nova) {
        return BoneRender.BONE;
    }
}
