package com.waylays.arcanes.rp.holo.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.ElementFx;
import com.waylays.arcanes.client.render.umbra.VoidBody;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.rp.bracer.Bracer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The staff's bracer on the forearm that wears it, and, once open, its three small panes of light as others see them. */
public class BracerLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    static final int LIGHT = 0x7FD8FF;

    public BracerLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource out, int light, T entity, float limbSwing, float limbSwingAmount, float pt, float ageInTicks, float netHeadYaw, float headPitch) {
        ItemStack bracer = entity.isInvisible() ? ItemStack.EMPTY : Bracer.worn(entity);
        if (bracer.isEmpty()) {
            return;
        }
        ps.pushPose();
        getParentModel().leftArm.translateAndRotate(ps);
        ps.translate(1 / 16f, 6.6f / 16, 0);
        hung(ps, out, entity, bracer, light, pt);
        ps.popPose();
    }

    /** The bracer round a forearm that goes along Y to its hand, in the middle of it: its casing on the arm's front. */
    public static void hung(PoseStack ps, MultiBufferSource out, LivingEntity e, ItemStack bracer, int light, float pt) {
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(90));
        long since = Bracer.since(bracer);
        float open = since < 0 ? 0 : BracerClient.unfolded(e.level().getGameTime() - since + pt);
        casing(ps, out, e, bracer, light, open, pt, Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        panes(ps, out, open, e.tickCount + pt);
        ps.popPose();
    }

    /** {@code camera}: how the eye is turned, in what the poses are from. */
    static void casing(PoseStack ps, MultiBufferSource out, LivingEntity e, ItemStack bracer, int light, float open, float pt, Quaternionf camera) {
        ps.pushPose();
        ps.scale(1.04f, 1, 1.04f);
        Minecraft.getInstance().getItemRenderer().renderStatic(bracer, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, ps, out, e.level(), 0);
        ps.popPose();
        // Its crystal shines: slowly beating when it is shut, bright once it throws its light
        float beat = .5f + .5f * Mth.sin((e.tickCount + pt) * .11f), k = Mth.lerp(open, .62f + .23f * beat, 1);
        Matrix4f m = ps.last().pose();
        WaterMesh.View view = new WaterMesh.View(m.getNormalizedRotation(new Quaternionf()).conjugate().mul(camera), new Matrix4f(m).invert().transformPosition(new Vector3f()));
        Vector3f at = new Vector3f(4.15f / 16, -.15f / 16, 0);
        ElementFx.bloom(ps, out, view, at, Mth.lerp(open, .105f, .15f), LIGHT, k);
        ElementFx.bloom(ps, out, view, at, .045f, 0xE8FBFF, k);
    }

    /** Out of the lens (X), read from the elbow's side (-Y): one pane, and a wing on either side of it. */
    private static void panes(PoseStack ps, MultiBufferSource out, float open, float age) {
        if (open < .02f) {
            return;
        }
        VertexConsumer c = out.getBuffer(HoloLook.of(VoidBody.WHITE));
        Matrix4f m = ps.last().pose();
        // Small, and out towards the hand: with the arm as BracerClient.pose holds it, they stay before the chest, clear of the head however it turns
        float low = 4.6f / 16, high = low + 4.0f / 16 * open, half = 2.6f / 16, wing = 2.0f / 16, turn = Mth.lerp(open, 2.6f, .5f), on = 3f / 16;
        int argb = (int) (open * (215 + 30 * Mth.sin(age * .9f) * Mth.sin(age * .23f))) << 24 | LIGHT;
        for (int side = -1; side <= 1; side++) {
            float z0 = side == 0 ? -half : side * (half + .01f), z1 = side == 0 ? half : side * (half + .01f + wing * Mth.cos(turn)), y1 = side == 0 ? 0 : -wing * Mth.sin(turn), top = side == 0 ? high : high - .03f;
            Vector3f a = new Vector3f(low, on, z0), b = new Vector3f(low, on + y1, z1), d = new Vector3f(top, on + y1, z1), e = new Vector3f(top, on, z0);
            c.addVertex(m, a.x, a.y, a.z).setColor(argb).setUv(0, 0).setUv1(2, 0).setUv2(240, 240).setNormal(0, 1, 0);
            c.addVertex(m, b.x, b.y, b.z).setColor(argb).setUv(1, 0).setUv1(2, 0).setUv2(240, 240).setNormal(0, 1, 0);
            c.addVertex(m, d.x, d.y, d.z).setColor(argb).setUv(1, .1f).setUv1(2, 24).setUv2(240, 240).setNormal(0, 1, 0);
            c.addVertex(m, e.x, e.y, e.z).setColor(argb).setUv(0, .1f).setUv1(2, 24).setUv2(240, 240).setNormal(0, 1, 0);
            Vector3f[] edge = {a, b, d, e};
            for (int i = 0; i < 4; i++) {
                line(c, m, edge[i], edge[(i + 1) % 4], .006f, argb);
            }
            for (int i = 0; i < 4 && open > .7f; i++) {
                // Lines that could be words
                float f = .2f + .19f * i, long_ = .35f + .45f * Mth.abs(Mth.sin(i * 2.3f + side * 1.7f));
                Vector3f p = new Vector3f(a).lerp(e, 1 - f).lerp(new Vector3f(b).lerp(d, 1 - f), .1f), q = new Vector3f(a).lerp(e, 1 - f).lerp(new Vector3f(b).lerp(d, 1 - f), .1f + long_);
                line(c, m, p, q, .005f, argb);
            }
        }
        // What throws them
        Vector3f lens = new Vector3f(3.8f / 16, 0, 0);
        c.addVertex(m, lens.x, 0, 0).setColor(argb).setUv(0, 0).setUv1(2, 0).setUv2(240, 240).setNormal(0, 1, 0);
        c.addVertex(m, lens.x, 0, 0).setColor(argb).setUv(1, 0).setUv1(2, 0).setUv2(240, 240).setNormal(0, 1, 0);
        c.addVertex(m, low, on, half).setColor(argb).setUv(1, .6f).setUv1(2, 8).setUv2(240, 240).setNormal(0, 1, 0);
        c.addVertex(m, low, on, -half).setColor(argb).setUv(0, .6f).setUv1(2, 8).setUv2(240, 240).setNormal(0, 1, 0);
    }

    private static void line(VertexConsumer c, Matrix4f m, Vector3f a, Vector3f b, float half, int argb) {
        Vector3f w = new Vector3f(b).sub(a).cross(0, 1, 0);
        w = w.lengthSquared() < 1.0E-8f ? new Vector3f(half, 0, 0) : w.normalize(half);
        face(c, m, new Vector3f(a).sub(w), new Vector3f(b).sub(w), new Vector3f(b).add(w), new Vector3f(a).add(w), argb, 3);
    }

    private static void face(VertexConsumer c, Matrix4f m, Vector3f p, Vector3f q, Vector3f r, Vector3f s, int argb, int kind) {
        for (Vector3f v : new Vector3f[]{p, q, r, s}) {
            c.addVertex(m, v.x, v.y, v.z).setColor(argb).setUv(0, 0).setUv1(kind, 0).setUv2(240, 240).setNormal(0, 1, 0);
        }
    }
}
