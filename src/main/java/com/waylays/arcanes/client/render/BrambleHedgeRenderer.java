package com.waylays.arcanes.client.render;

import java.util.ArrayList;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.entity.wood.BrambleHedge;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.List;

/**
 * Brambles: thorny stems springing out of the ground and arching over one another (some curling up into the air), in leaf, wild roses on
 * them, low bushes among them, the ground green at their feet.
 */
public class BrambleHedgeRenderer extends EntityRenderer<BrambleHedge> {
    private static final int POINTS = 9;

    public BrambleHedgeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BrambleHedge hedge, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = hedge.tickCount + partialTicks;
        List<BrambleHedge.Stem> stems = hedge.stems();
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-hedge.getYRot()));
        List<WoodArt.Stem> shown = new ArrayList<>(stems.size());
        for (BrambleHedge.Stem s : stems) {
            float grown = hedge.grown(s, age);
            if (grown > .02f) {
                shown.add(new WoodArt.Stem(shape(s, grown, age), .085f * (.5f + .5f * grown), s.seed()));
            }
        }
        // The ground in flower under them, as long as they stand
        float ground = Math.min(Mth.clamp(age / 8, 0, 1), Mth.clamp(1 - (age - hedge.getDuration()) / BrambleHedge.WITHER, 0, 1));
        List<float[]> feet = new ArrayList<>();
        if (hedge.getMode() == BrambleHedge.Mode.LINE) {
            int spots = Math.max(2, (int) (hedge.getSize() / 2));
            for (int i = 0; i < spots; i++) {
                feet.add(new float[]{-hedge.getSize() * .5f + hedge.getSize() * (i + .5f) / spots, .2f * (i % 2 == 0 ? 1 : -1), 1.7f * ground});
            }
        } else {
            feet.add(new float[]{0, 0, 2 * ground});
            for (int i = 0; i < 6; i++) {
                float a = i * Mth.TWO_PI / 6, r = hedge.getSize() * .72f;
                feet.add(new float[]{Mth.cos(a) * r, Mth.sin(a) * r, 1.7f * ground});
            }
        }
        WoodArt.brambles(poseStack, buffer, packedLight, shown, feet, age);
        poseStack.popPose();
        super.render(hedge, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    /** A stem's points as it stands at {@code grown}: an arch from its root to where it comes down, or a curl. */
    private static Vector3f[] shape(BrambleHedge.Stem s, float grown, float age) {
        int n = Math.max(2, Math.round(POINTS * grown));
        Vector3f[] pts = new Vector3f[n];
        float sway = .06f * Mth.sin(age * .07f + s.seed());
        for (int i = 0; i < n; i++) {
            float u = (float) i / (POINTS - 1);
            if (s.curl()) {
                // Up into the air and curling over at the top
                float a = u * Mth.PI * 1.4f;
                float r = .35f * u;
                pts[i] = new Vector3f(s.x0() + Mth.sin(a) * r + sway * u, s.height() * 1.2f * Mth.sin(u * Mth.HALF_PI) - .1f, s.z0() + (1 - Mth.cos(a)) * r * .6f);
            } else {
                float x = Mth.lerp(u, s.x0(), s.x1()), z = Mth.lerp(u, s.z0(), s.z1());
                float y = s.height() * 4 * u * (1 - u) * (1 - .15f * u) - .15f + sway * Mth.sin(u * Mth.PI);
                pts[i] = new Vector3f(x, y, z);
            }
        }
        return pts;
    }

    @Override
    public boolean shouldRender(BrambleHedge hedge, Frustum frustum, double x, double y, double z) {
        float r = hedge.getSize() + 2;
        return frustum.isVisible(hedge.getBoundingBox().inflate(r, 3, r));
    }

    @Override
    public ResourceLocation getTextureLocation(BrambleHedge hedge) {
        return WoodRender.VINE;
    }
}
