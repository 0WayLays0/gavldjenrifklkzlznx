package com.waylays.arcanes.client.render;

import java.util.List;
import java.util.ArrayList;
import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.entity.bone.SpikeField;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Bone spikes bursting up, each a cluster: a tall one stacked like pointed dripstone, three lesser ones leaning off it, the marrow burning
 * through their cracks; they shoot up in a few ticks, stand, then sink back into the grave they broke open.
 */
public class SpikeFieldRenderer extends EntityRenderer<SpikeField> {
    public SpikeFieldRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SpikeField field, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = field.tickCount + partialTicks;
        List<BoneArt.Spike> shown = new ArrayList<>();
        for (SpikeField.Spike s : field.spikes()) {
            float since = age - s.start();
            if (since < 0 || since > SpikeField.SPIKE_LIFE) {
                continue;
            }
            float up = Math.min(1, since / SpikeField.RISE), sink = Mth.clamp((since - (SpikeField.SPIKE_LIFE - 7)) / 7, 0, 1);
            up = 1 - (1 - up) * (1 - up);
            shown.add(new BoneArt.Spike(s.x(), s.z(), s.height(), up * (1 - sink * sink), s.leanX(), s.leanZ(), Mth.clamp(1.1f - since / 14, 0, 1), s.seed()));
        }
        BoneArt.field(poseStack, buffer, packedLight, shown);
        super.render(field, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public boolean shouldRender(SpikeField field, Frustum frustum, double x, double y, double z) {
        float r = field.getSize() + 4;
        return frustum.isVisible(field.getBoundingBox().inflate(r, 4, r));
    }

    @Override
    public ResourceLocation getTextureLocation(SpikeField field) {
        return BoneRender.BONE;
    }
}
