package com.waylays.arcanes.rp.incursion.elu.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.registry.ModItems;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

/**
 * The horned crown's two great golden horns, on the head of whoever wears it (the crown an incursion's chosen one brings
 * back): rising from the brow, sweeping forward, up, then back to fine points, ridged gold, brighter at the tips.
 */
public class HornsLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final ResourceLocation GOLD = ArcanesOublies.id("textures/environment/elu/horns.png");
    private static final float U = 1 / 16f;
    /** A horn's curve in the head's own space (sixteenths of a block; Y up is negative, the face towards -Z), right side. */
    private static final float[][] CURVE = {{2.6f, -7.2f, -3.6f}, {4.6f, -11.5f, -7f}, {6.2f, -19f, -4.5f}, {5.2f, -24.5f, 2.5f}};
    private static final int ALONG = 14, ROUND = 8;

    public HornsLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (entity.isInvisible() || !entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.HORNED_CROWN.get())) {
            return;
        }
        poseStack.pushPose();
        getParentModel().head.translateAndRotate(poseStack);
        VertexConsumer v = buffer.getBuffer(RenderType.entityCutoutNoCull(GOLD));
        PoseStack.Pose pose = poseStack.last();
        for (int side = -1; side <= 1; side += 2) {
            horn(v, pose, side, packedLight);
        }
        poseStack.popPose();
    }

    private static Vector3f point(float t, int side) {
        float u = 1 - t;
        float w0 = u * u * u, w1 = 3 * u * u * t, w2 = 3 * u * t * t, w3 = t * t * t;
        float x = w0 * CURVE[0][0] + w1 * CURVE[1][0] + w2 * CURVE[2][0] + w3 * CURVE[3][0];
        float y = w0 * CURVE[0][1] + w1 * CURVE[1][1] + w2 * CURVE[2][1] + w3 * CURVE[3][1];
        float z = w0 * CURVE[0][2] + w1 * CURVE[1][2] + w2 * CURVE[2][2] + w3 * CURVE[3][2];
        return new Vector3f(x * side * U, y * U, z * U);
    }

    /** One horn: rings round its curve, thick at the root, a point at the tip. */
    private static void horn(VertexConsumer v, PoseStack.Pose pose, int side, int light) {
        Vector3f[][] ring = new Vector3f[ALONG + 1][ROUND + 1];
        Vector3f[][] normal = new Vector3f[ALONG + 1][ROUND + 1];
        for (int i = 0; i <= ALONG; i++) {
            float t = i / (float) ALONG;
            Vector3f c = point(t, side);
            Vector3f tan = point(Math.min(1, t + .02f), side).sub(point(Math.max(0, t - .02f), side)).normalize();
            Vector3f a = new Vector3f(tan).cross(0, 0, 1);
            if (a.lengthSquared() < 1e-6f) {
                a.set(1, 0, 0);
            }
            a.normalize();
            Vector3f b = new Vector3f(tan).cross(a).normalize();
            float r = Mth.lerp((float) Math.pow(t, .8), 1.05f, .08f) * U;
            for (int k = 0; k <= ROUND; k++) {
                float ang = Mth.TWO_PI * k / ROUND;
                Vector3f n = new Vector3f(a).mul(Mth.cos(ang)).add(new Vector3f(b).mul(Mth.sin(ang)));
                normal[i][k] = n;
                ring[i][k] = new Vector3f(n).mul(r).add(c);
            }
        }
        for (int i = 0; i < ALONG; i++) {
            for (int k = 0; k < ROUND; k++) {
                quadVertex(v, pose, ring[i][k], normal[i][k], k / (float) ROUND, i / (float) ALONG, light);
                quadVertex(v, pose, ring[i + 1][k], normal[i + 1][k], k / (float) ROUND, (i + 1) / (float) ALONG, light);
                quadVertex(v, pose, ring[i + 1][k + 1], normal[i + 1][k + 1], (k + 1) / (float) ROUND, (i + 1) / (float) ALONG, light);
                quadVertex(v, pose, ring[i][k + 1], normal[i][k + 1], (k + 1) / (float) ROUND, i / (float) ALONG, light);
            }
        }
    }

    private static void quadVertex(VertexConsumer v, PoseStack.Pose pose, Vector3f p, Vector3f n, float u, float t, int light) {
        RenderHelper.vertex(v, pose, p.x, p.y, p.z, u, t, 0xFFFFFFFF, light, n.x, n.y, n.z);
    }
}
