package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.WaterViews;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.umbra.DarkDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the caster's black doubles ({@link DarkDouble}): their own shape (their skin's, its hat and its sleeves), all of
 * it an absolute black that smokes at the edges, two white eyes in it. Those with a body and those without are drawn alike.
 */
public class DoubleRenderer extends LivingEntityRenderer<DarkDouble, PlayerModel<DarkDouble>> {
    private final PlayerModel<DarkDouble> wide, slim;

    public DoubleRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), .5f);
        this.wide = this.model;
        this.slim = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    @Override
    public ResourceLocation getTextureLocation(DarkDouble e) {
        return e.skin != null ? e.skin : DefaultPlayerSkin.getDefaultTexture();
    }

    /** In their caster's shape, as they were last seen. */
    private void dress(DarkDouble e) {
        if ((e.skin == null || e.tickCount % 40 == 0) && e.original() instanceof AbstractClientPlayer player) {
            PlayerSkin skin = player.getSkin();
            e.skin = skin.texture();
            e.slim = skin.model() == PlayerSkin.Model.SLIM;
        }
        this.model = e.slim ? slim : wide;
        this.model.crouching = e.isCrouching();
        boolean left = e.getMainArm() == HumanoidArm.LEFT;
        HumanoidModel.ArmPose main = e.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM,
                off = e.getOffhandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        this.model.rightArmPose = left ? off : main;
        this.model.leftArmPose = left ? main : off;
    }

    /** Laid down in the water, as a player is. */
    @Override
    protected void setupRotations(DarkDouble e, PoseStack ps, float bob, float yBodyRot, float pt, float scale) {
        super.setupRotations(e, ps, bob, yBodyRot, pt, scale);
        float swims = e.getSwimAmount(pt);
        if (swims > 0) {
            ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(swims, 0, e.isInWater() ? -90 - e.getXRot() : -90)));
            if (e.isVisuallySwimming()) {
                ps.translate(0, -1, .3f);
            }
        }
    }

    @Override
    protected void scale(DarkDouble e, PoseStack ps, float pt) {
        ps.scale(.9375f, .9375f, .9375f);
    }

    @Override
    protected boolean shouldShowName(DarkDouble e) {
        return false;
    }

    @Override
    public void render(DarkDouble e, float yaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        dress(e);
        float there = e.there(pt);
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, pt);
        // Stepping out of one's own body, they are not to be drawn over one's own eyes
        float beside = Mth.sqrt(view.eye().x * view.eye().x + view.eye().z * view.eye().z);
        if (there <= .01f || beside < .42f && view.eye().y > 0 && view.eye().y < 2.2f && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            return;
        }
        SceneBuffers buffer = SceneBuffers.begin();
        int seed = e.getId() * 11;
        float age = e.tickCount + pt, h = e.getBbHeight();
        boolean rises = e.role() == DarkDouble.Role.PRESENCE && !e.going();
        ps.pushPose();
        if (rises && there < 1) {
            // Up out of the ground, out of a pool of black
            float down = 1 - UmbraSceneRenderer.ramp(there, .1f, 1);
            ps.translate(0, -down * (h + .1f), 0);
        }
        body(e, pt, ps, buffer, rises ? 1 : e.going() ? there : Math.max(.45f, there));
        ps.popPose();
        float pool = rises ? 1 - UmbraSceneRenderer.ramp(age, 10, 26) : e.going() ? 1 - there : .35f;
        for (int i = 0; i < 3; i++) {
            float a = i * 2.1f + seed;
            UmbraSceneRenderer.blot(ps, buffer, UmbraSceneRenderer.v(Mth.cos(a) * .12 * i, .015 + i * .004, Mth.sin(a) * .12 * i), 1.1f + .7f * pool, a + age * .01f, seed + i, .8f * Math.max(.4f, pool));
        }
        UmbraSceneRenderer.rising(ps, buffer, view, e.going() ? 9 : 4, .3f, .1f, h * .95f, .55f, age, .022f, seed, e.going() ? .9f : .45f);
        if (e.role() == DarkDouble.Role.DOPPEL && !e.free() && !e.going() && e.original() != null) {
            shadowTo(e, e.original(), ps, buffer, pt, age, seed, there);
        }
        buffer.flush(out);
    }

    /** While it does as they do, their shadow and its own are one: a stain that runs along the ground from it to them. */
    private static void shadowTo(DarkDouble e, LivingEntity caster, PoseStack ps, SceneBuffers buffer, float pt, float age, int seed, float k) {
        Vec3 to = caster.getPosition(pt).subtract(e.getPosition(pt));
        double far = to.horizontalDistance();
        if (Math.abs(to.y) > .6 || far > 10 || far < .5) {
            return;
        }
        int n = Mth.clamp((int) (far * 1.6), 2, 14);
        for (int i = 1; i <= n; i++) {
            double t = (double) i / (n + 1), sway = .16 * Math.sin(t * 7 + age * .06);
            UmbraSceneRenderer.blot(ps, buffer, UmbraSceneRenderer.v(to.x * t - to.z / far * sway, .02 + to.y * t + i * .001, to.z * t + to.x / far * sway), 1.05f, i * 1.3f + age * .01f, seed + i * 7, .62f * k);
        }
    }

    /** {@code e}, {@code there} (0 to 1) of them, as black as a double is: the doubles themselves, and the caster among them. */
    static void body(LivingEntity e, float pt, PoseStack ps, MultiBufferSource buffer, float there) {
        float beat = (e.tickCount + pt + e.getId() * 37) % 90, blink = Mth.clamp(Math.abs(beat - 60) / 2, 0, 1);
        VoidBodies.draw(e, pt, ps, buffer, Dark.left(Dark.BODY, there), there * blink, null, true);
    }
}
