package com.waylays.arcanes.client.render.teleport;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.ElementFx;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.WaterViews;
import com.waylays.arcanes.client.render.umbra.VoidBody;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.teleport.TeleportScene;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;

import static com.waylays.arcanes.client.render.teleport.RiftArt.ramp;

/** Draws Teleportation at work ({@link TeleportScene}); the bodies cut in two where they arrive are drawn by {@link Severed}. */
public class TeleportSceneRenderer extends EntityRenderer<TeleportScene> {
    public TeleportSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(TeleportScene e) {
        return VoidBody.WHITE;
    }

    @Override
    public boolean shouldRender(TeleportScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(TeleportScene e, float entityYaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        SceneBuffers b = SceneBuffers.begin();
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, pt);
        Vector3f way = e.aim().toVector3f(), other = e.end().subtract(e.getPosition(pt)).toVector3f();
        LivingEntity caster = e.caster(), target = e.target();
        float age = e.age(pt), split = e.split(pt);
        int seed = e.seed();
        switch (e.getKind()) {
            case STEP -> {
                half(e, caster, new Vector3f(), split, ps, b, out, view, light, pt, seed);
                parting(caster, other, split, ps, b, view, seed + 40);
            }
            case EXCHANGE -> {
                half(e, caster, new Vector3f(), split, ps, b, out, view, light, pt, seed);
                half(e, target, other, split, ps, b, out, view, light, pt, seed + 40);
            }
            case MARK -> {
                float lift = ElementFx.floorLift(e);
                if (e.acts() == 0) {
                    // Half of them stays
                    float k = ramp(age, 0, 6);
                    RiftArt.gate(ps, b, new Vector3f(0, .05f + lift, 0), new Vector3f(0, 1, 0), .85f, .85f, .12f, .8f, k * e.shown(pt, 1, 10), seed);
                    RiftArt.spill(ps, b, new Vector3f(0, .03f + lift, 0), 2.6f, RiftArt.VIOLET, .30f * k);
                    if (caster != null) {
                        body(caster, new Vector3f(), 0, -1, ps, out, view, light, pt);
                        RiftArt.bolts(ps, b, view, new Vector3f(0, caster.getBbHeight() / 2, 0), caster.getBbHeight() * .66f, .14f, (.75f + .25f * Mth.sin(age * .22f)) * k * e.shown(pt, 1, 10));
                    }
                } else {
                    RiftArt.gate(ps, b, new Vector3f(0, .05f + lift, 0), new Vector3f(0, 1, 0), .85f, .85f, .12f, 1, 1 - ramp(split, 0, 12), seed);
                    half(e, caster, other, split, ps, b, out, view, light, pt, seed);
                    parting(caster, new Vector3f(), split, ps, b, view, seed + 40);
                }
            }
            case RIFT -> {
                boolean leads = e.acts() > 0;
                float open = e.shown(pt, 11, 12), flare = leads ? 1 - ramp(e.sinceAct(pt), 0, 12) : 0, breath = 1 + .03f * Mth.sin(age * .11f + seed);
                RiftArt.gate(ps, b, new Vector3f(0, TeleportScene.RIFT_TALL + .02f, 0), way, TeleportScene.RIFT_WIDE * breath, TeleportScene.RIFT_TALL * breath, .62f, (leads ? .85f : .35f) + .6f * flare, ramp(open, 0, 1), seed);
                RiftArt.spill(ps, b, new Vector3f(0, .04f + ElementFx.floorLift(e), 0), 3.4f, seed % 2 == 0 ? RiftArt.VIOLET : RiftArt.BLUE, (leads ? .45f + .4f * flare : .18f) * open);
                if (flare > 0) {
                    RiftArt.motes(ps, b, view, new Vector3f(), .9f, 2.8f, e.sinceAct(pt), 16, 22, seed);
                }
            }
            case OUT -> {
                float open = ramp(age, 0, TeleportScene.OUT_OPENS) * (1 - ramp(age, TeleportScene.OUT_LIFE - 9, TeleportScene.OUT_LIFE)), blow = ramp(age, TeleportScene.OUT_OPENS - 1, TeleportScene.OUT_OPENS + 3) * (1 - ramp(age, TeleportScene.OUT_LIFE - 12, TeleportScene.OUT_LIFE - 2));
                Vector3f mid = new Vector3f(0, 1.55f, 0);
                RiftArt.gate(ps, b, mid, way, 1.0f, 1.6f, .10f, 1, open, seed);
                RiftArt.gate(ps, b, new Vector3f(way).mul(.06f).add(mid), way, 1.12f, 1.74f, .26f, .55f, open * .97f, seed + 3);
                RiftArt.gale(ps, b, view, mid, way, TeleportScene.GALE_FAR, blow, age, seed);
            }
            case HAND -> hand(e, caster, target, way, other, age, ps, b, out, view, light, pt, seed);
            case DROP -> {
                float open = ramp(age, 0, TeleportScene.DROP_OPENS) * e.shown(pt, 1, 12), r = TeleportScene.DROP_R * (target == null ? 1 : Math.max(1, target.getBbWidth()));
                RiftArt.gate(ps, b, new Vector3f(0, .06f + ElementFx.floorLift(e), 0), new Vector3f(0, 1, 0), r, r, .45f, 1, e.acts() > TeleportScene.DROPS ? 0 : open, seed);
                RiftArt.gate(ps, b, other, new Vector3f(0, -1, 0), r, r, .45f, 1, open, seed + 5);
                RiftArt.spill(ps, b, new Vector3f(0, .04f + ElementFx.floorLift(e), 0), r * 2.6f, RiftArt.VIOLET, .4f * open);
                if (e.acts() > TeleportScene.DROPS) {
                    RiftArt.motes(ps, b, view, new Vector3f(), 1.6f, .8f, e.sinceAct(pt), 14, 30, seed);
                }
            }
        }
        b.flush(out);
        super.render(e, entityYaw, pt, ps, out, light);
    }

    // ---------------------------------------------------------------- bodies

    /** Where {@code who} left from: the half that has not gone yet, and what cuts it off. */
    private void half(TeleportScene e, @Nullable LivingEntity who, Vector3f at, float t, PoseStack ps, SceneBuffers b, MultiBufferSource out, WaterMesh.View view, int light, float pt, int seed) {
        if (who != null && t >= 0 && t < TeleportScene.SPLIT) {
            body(who, at, -1.1f * who.getBbWidth() * ramp(t, 3, TeleportScene.SPLIT), -1, ps, out, view, light, pt);
        }
        parting(who, at, t, ps, b, view, seed);
    }

    private static void parting(@Nullable LivingEntity who, Vector3f at, float t, PoseStack ps, SceneBuffers b, WaterMesh.View view, int seed) {
        if (t >= 0 && t < TeleportScene.STEP_LIFE) {
            float tall = who == null ? 1.8f : who.getBbHeight();
            RiftArt.bolts(ps, b, view, new Vector3f(at).add(0, tall / 2, 0), tall * .72f, .13f + .02f * t, 1 - ramp(t, 4, 13));
            RiftArt.motes(ps, b, view, at, .5f, tall, t, TeleportScene.STEP_LIFE, 18, seed);
        }
    }

    /** Draws {@code who} at {@code at}, only one side ({@code side}) of the cut, moved {@code by} along it. */
    private void body(LivingEntity who, Vector3f at, float by, int side, PoseStack ps, MultiBufferSource out, WaterMesh.View view, int light, float pt) {
        if (who.isInvisible()) {
            return;
        }
        ps.pushPose();
        ps.translate(at.x, at.y, at.z);
        Severed.draw(who, this.entityRenderDispatcher.getRenderer(who), RiftArt.cutAcross(view), by, side, ps, out, light, pt);
        ps.popPose();
    }

    // ---------------------------------------------------------------- the hand

    private void hand(TeleportScene e, @Nullable LivingEntity caster, @Nullable LivingEntity foe, Vector3f way, Vector3f far, float age, PoseStack ps, SceneBuffers b, MultiBufferSource out, WaterMesh.View view, int light, float pt, int seed) {
        float open = ramp(age, 0, 5) * (1 - ramp(age, TeleportScene.HAND_LIFE - 8, TeleportScene.HAND_LIFE)), high = foe == null ? 1.2f : foe.getBbHeight() * .68f;
        if (caster != null) {
            // The one the arm goes in by, at the caster's shoulder
            Vec3 look = Vec3.directionFromRotation(0, caster.getViewYRot(pt));
            Vector3f near = caster.getPosition(pt).subtract(e.getPosition(pt)).add(look.scale(.85)).add(0, caster.getBbHeight() * .70, 0).toVector3f();
            RiftArt.gate(ps, b, near, look.scale(-1).toVector3f(), .42f, .52f, .35f, 1, open, seed + 2);
        }
        Vector3f mouth = new Vector3f(far).add(0, high, 0);
        RiftArt.gate(ps, b, mouth, way, .55f, .68f, .5f, 1, open, seed);
        if (foe != null) {
            parting(foe, new Vector3f(far).add(new Vector3f(way).mul(1.25f)), e.split(pt), ps, b, view, seed + 9);
        }
        float out_ = ramp(age, 3, TeleportScene.HAND_GRIPS) * (1 - ramp(age, TeleportScene.HAND_DRAWS - 2, TeleportScene.HAND_DRAWS + 3));
        if (out_ < .02f || !(caster instanceof AbstractClientPlayer player) || !(this.entityRenderDispatcher.getRenderer(player) instanceof PlayerRenderer renderer)) {
            return;
        }
        // Their own arm, their own sleeve, longer than an arm is
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        float long_ = 1.55f;
        ps.pushPose();
        ps.translate(mouth.x, mouth.y, mouth.z);
        ps.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), way));
        ps.translate(0, (out_ - 1) * long_ * .66f, 0);
        ps.scale(1.15f, long_, 1.15f);
        Vector3f eye = view.eye(), root = new Vector3f(mouth).sub(eye);
        MultiBufferSource cut = new Severed(out, new Vector3f(way).negate(), new Vector3f(way).dot(root), RiftArt.VIOLET);
        for (ModelPart part : new ModelPart[]{model.rightArm, model.rightSleeve}) {
            PartPose was = part.storePose();
            boolean seen = part.visible;
            part.loadPose(PartPose.ZERO);
            part.visible = true;
            part.render(ps, cut.getBuffer(RenderType.entityTranslucent(player.getSkin().texture())), light, OverlayTexture.NO_OVERLAY);
            part.loadPose(was);
            part.visible = seen;
        }
        ps.popPose();
    }
}
