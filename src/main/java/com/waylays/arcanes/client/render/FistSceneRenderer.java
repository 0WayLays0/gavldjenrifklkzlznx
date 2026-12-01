package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.boss.Sculpt;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.fists.FistScene;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.waylays.arcanes.client.render.ElementFx.FULL;
import static com.waylays.arcanes.client.render.FistMesh.JADE;
import static com.waylays.arcanes.client.render.FistMesh.MINT;
import static com.waylays.arcanes.client.render.FistMesh.VIOLET;

/**
 * The Spirit Fists' spells, drawn: hands of jade spirit studded with crystals, thrust out of swirling violet portals,
 * jade rune circles on the ground. A fist punching out of a portal at the shoulder; portals all round a spot, a fist
 * out of each in turn; a fist uppercutting out of the ground; an open hand slammed down out of a portal above; a hand
 * rising out of a rune circle that closes on its prey; two fists hovering at the shoulders, punching; a colossal fist
 * falling out of a portal in the sky, the ground bursting round it.
 */
public class FistSceneRenderer extends EntityRenderer<FistScene> {
    private static final Vector3f UP = new Vector3f(0, 1, 0), DOWN = new Vector3f(0, -1, 0);

    public FistSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(FistScene e, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource out, int packedLight) {
        SceneBuffers buffer = SceneBuffers.begin();
        float age = e.tickCount + partialTicks;
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, partialTicks);
        int light = ElementFx.light(e, 12);
        switch (e.getKind()) {
            case JAB -> jab(e, poseStack, buffer, view, age, partialTicks, light);
            case BARRAGE -> barrage(e, poseStack, buffer, view, age, light);
            case UPHEAVAL -> upheaval(e, poseStack, buffer, view, age, partialTicks, light);
            case PALM -> palm(e, poseStack, buffer, view, age, partialTicks, light);
            case GRASP -> grasp(e, poseStack, buffer, view, age, partialTicks, light);
            case GUARDIANS -> guardians(e, poseStack, buffer, view, age, partialTicks, light);
            case COLOSSUS -> colossus(e, poseStack, buffer, view, age, partialTicks, light);
        }
        buffer.flush(out);
        super.render(e, entityYaw, partialTicks, poseStack, out, packedLight);
    }

    /** The way the scene faces, flat on the ground (a unit vector). */
    private static Vector3f flat(FistScene e) {
        Vector3f f = new Vector3f((float) e.aim().x, 0, (float) e.aim().z);
        return f.lengthSquared() < 1.0E-4f ? new Vector3f(0, 0, 1) : f.normalize();
    }

    private static float fadeOut(FistScene e, float age, float over) {
        return 1 - BossMesh.ramp(age, e.getLife() - over, e.getLife());
    }

    // ---------------------------------------------------------------- Spirit Jab

    private void jab(FistScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int light) {
        Vector3f f = ElementFx.v(e.aim());
        if (f.lengthSquared() < .01f) {
            f.set(0, 0, 1);
        }
        f.normalize();
        float size = 1.1f;
        float reach = e.burst() ? e.reach() * (1 - Mth.clamp(e.sinceBurst(pt) / FistScene.JAB_BACK, 0, 1)) : Math.min(FistScene.JAB_REACH, age * FistScene.JAB_SPEED);
        float shown = Math.min(1, age / 2f) * fadeOut(e, age, 4);
        FistMesh.portal(poseStack, buffer, view, new Vector3f(), f, .62f, age, shown);
        // The knuckles lead: the wrist a fist's length behind them, the forearm back into the portal
        float wrist = Math.max(0, reach - .62f * size);
        Vector3f w = new Vector3f(f).mul(wrist);
        FistMesh.hand(poseStack, buffer, w, f, UP, new Vector3f(f).negate(), size * shown, 1, wrist, false, .9f, light);
        if (e.burst()) {
            float t = Mth.clamp(e.sinceBurst(pt) / 6, 0, 1);
            Vector3f tip = new Vector3f(f).mul(e.reach());
            ElementFx.bloom(poseStack, buffer, view, tip, 1.4f * (1 - t), JADE, .8f * (1 - t));
            Vector3f a = BossMesh.across(f), b = new Vector3f(f).cross(a).normalize();
            BossMesh.annulus(BossMesh.light(buffer, BossMesh.RING), poseStack.last(), tip, a, b, .3f + 1.6f * t, .5f + 2f * t, 32, 1, 0, 0,
                    BossMesh.glow(MINT, 0), BossMesh.glow(JADE, .9f * (1 - t)), FULL, true);
        }
    }

    // ---------------------------------------------------------------- Portal Barrage

    private void barrage(FistScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int light) {
        int seed = e.getId();
        float shown = Math.min(1, age / 4f) * fadeOut(e, age, 8);
        FistMesh.runes(poseStack, buffer, new Vector3f(), FistScene.BARRAGE_R + .6f, age, shown);
        Vector3f centre = new Vector3f(0, 1, 0);
        for (int k = 0; k < FistScene.BARRAGE_PUNCHES; k++) {
            float opens = 1 + k * FistScene.BARRAGE_EVERY;
            float local = age - opens;
            if (local < 0) {
                continue;
            }
            Vec3 o = FistScene.barragePortal(seed, k, Vec3.ZERO);
            Vector3f portal = new Vector3f((float) o.x, (float) o.y, (float) o.z);
            Vector3f in = new Vector3f(centre).sub(portal);
            float dist = in.length();
            in.normalize();
            float open = Math.min(1, local / 3f) * (1 - BossMesh.ramp(local, FistScene.BARRAGE_PUNCH + 6, FistScene.BARRAGE_PUNCH + 12));
            FistMesh.portal(poseStack, buffer, view, portal, in, .55f, age + k * 7, open);
            // Out fast, a moment against the foe, then back in
            float out = BossMesh.ramp(local, 2, FistScene.BARRAGE_PUNCH);
            out = out * out;
            float back = BossMesh.ramp(local, FistScene.BARRAGE_PUNCH + 3, FistScene.BARRAGE_PUNCH + 9);
            float reach = (dist - .2f) * out * (1 - back);
            if (reach <= .05f) {
                continue;
            }
            float size = .9f;
            float wrist = Math.max(0, reach - .62f * size);
            FistMesh.hand(poseStack, buffer, new Vector3f(in).mul(wrist).add(portal), in, UP, new Vector3f(in).negate(), size * open, 1, wrist, k % 2 == 1,
                    .9f, light);
            if (local >= FistScene.BARRAGE_PUNCH && local < FistScene.BARRAGE_PUNCH + 5) {
                ElementFx.bloom(poseStack, buffer, view, centre, 1.2f, JADE, .6f * (1 - (local - FistScene.BARRAGE_PUNCH) / 5));
            }
        }
    }

    // ---------------------------------------------------------------- Upheaval Gate

    private void upheaval(FistScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int light) {
        float shown = Math.min(1, age / 5f) * fadeOut(e, age, 8);
        FistMesh.runes(poseStack, buffer, new Vector3f(), FistScene.UPHEAVAL_R + .4f, age, shown);
        FistMesh.portal(poseStack, buffer, view, new Vector3f(0, .1f, 0), UP, 1.3f, age, shown);
        float size = 1.5f;
        // Out of the ground in a few ticks, held a moment, then down again
        float rise = BossMesh.ramp(age, FistScene.UPHEAVAL_AT - 2, FistScene.UPHEAVAL_AT + 2);
        float sink = BossMesh.ramp(age, FistScene.UPHEAVAL_AT + 12, FistScene.UPHEAVAL_TIME - 4);
        float tip = -1 + 3.8f * rise * (1 - sink);
        if (tip > -.9f) {
            float wrist = tip - .62f * size;
            Vector3f back = flat(e).negate();
            FistMesh.hand(poseStack, buffer, new Vector3f(0, wrist, 0), UP, back, DOWN, size, 1, Math.max(0, wrist + 1), false, 1, light);
        }
        if (e.burst()) {
            float t = e.sinceBurst(pt) / 12;
            FistMesh.shock(poseStack, buffer, new Vector3f(), FistScene.UPHEAVAL_R + 1.5f, t);
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, 1.5f, 0), 2.5f * (1 - Math.min(1, t)), JADE, .7f * (1 - Math.min(1, t)));
        }
    }

    // ---------------------------------------------------------------- Crushing Palm

    private void palm(FistScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int light) {
        float shown = Math.min(1, age / 4f) * fadeOut(e, age, 8);
        FistMesh.runes(poseStack, buffer, new Vector3f(), FistScene.PALM_R, age, shown);
        float high = FistScene.PALM_HEIGHT;
        FistMesh.portal(poseStack, buffer, view, new Vector3f(0, high, 0), DOWN, 2.2f, age, shown);
        float size = 2.4f;
        // Down out of the portal ever faster, palm flat, fingers spread; a moment on the ground; back up
        float fall = BossMesh.ramp(age, 2, FistScene.PALM_AT);
        fall = fall * fall * fall;
        float lift = BossMesh.ramp(age, FistScene.PALM_AT + 8, FistScene.PALM_TIME - 2);
        float y = Mth.lerp(fall, high - .3f, .35f);
        y = Mth.lerp(lift, y, high - .3f);
        Vector3f f = flat(e);
        // The wrist behind the palm's middle, so that the palm lands on the spot
        Vector3f wrist = new Vector3f(f).mul(-.3f * size).add(0, y, 0);
        FistMesh.hand(poseStack, buffer, wrist, f, UP, UP, size * shown, .08f, Math.max(0, high - y), false, 1, light);
        if (e.burst()) {
            float t = e.sinceBurst(pt) / 14;
            FistMesh.shock(poseStack, buffer, new Vector3f(), FistScene.PALM_R + 2, t);
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, .5f, 0), 3 * (1 - Math.min(1, t)), JADE, .6f * (1 - Math.min(1, t)));
        }
    }

    // ---------------------------------------------------------------- Jade Grasp

    private void grasp(FistScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int light) {
        float letGo = FistScene.GRASP_CLOSE + e.hold();
        float shown = Math.min(1, age / 4f) * fadeOut(e, age, 6);
        FistMesh.runes(poseStack, buffer, new Vector3f(), 1.8f, age, shown);
        FistMesh.portal(poseStack, buffer, view, new Vector3f(0, .08f, 0), UP, 1.4f, age, shown * (1 - BossMesh.ramp(age, FistScene.GRASP_CLOSE, FistScene.GRASP_CLOSE + 6)));
        float size = 2.3f;
        float rise = BossMesh.ramp(age, 0, FistScene.GRASP_CLOSE * .6f);
        float crush = e.burst() ? e.sinceBurst(pt) : -1;
        float curl = BossMesh.ramp(age, FistScene.GRASP_CLOSE * .55f, FistScene.GRASP_CLOSE) * .82f;
        if (age > FistScene.GRASP_CLOSE && age < letGo) {
            // Squeezing now and then
            float squeeze = ((age - FistScene.GRASP_CLOSE) % FistScene.GRASP_SQUEEZE) / FistScene.GRASP_SQUEEZE;
            curl += .08f * Mth.sin(squeeze * Mth.PI);
        }
        if (crush >= 0) {
            curl = Math.min(1, .9f + crush * .05f);
        }
        float sink = crush >= 0 ? BossMesh.ramp(crush, 4, FistScene.GRASP_AFTER) : 0;
        Vector3f f = flat(e);
        // The palm toward the caster's side of its prey, the wrist under the ground, the fingers closing over it
        Vector3f back = new Vector3f(f);
        Vector3f wrist = new Vector3f(back).mul(.55f).add(0, Mth.lerp(rise, -2.6f, -.35f) - 2.4f * sink, 0);
        float tremble = crush < 0 && age > FistScene.GRASP_CLOSE ? Mth.sin(age * 2.3f) * .03f : 0;
        wrist.add(tremble, 0, -tremble);
        FistMesh.hand(poseStack, buffer, wrist, UP, back, DOWN, size, curl, 1.2f, false, 1, light);
        if (crush >= 0 && crush < 8) {
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, 1, 0), 2.2f * (1 - crush / 8), MINT, .8f * (1 - crush / 8));
            VertexConsumer crystal = BossMesh.solid(buffer, FistMesh.CRYSTAL);
            for (int k = 0; k < 10; k++) {
                float a = k * Mth.TWO_PI / 10 + k;
                float r = .4f + crush * .18f;
                poseStack.pushPose();
                poseStack.translate(Mth.cos(a) * r, 1 + crush * .08f - k % 3 * .2f, Mth.sin(a) * r);
                poseStack.mulPose(new Quaternionf().rotationXYZ(crush * .4f + k, k * .7f, 0));
                float s = .12f * (1 - crush / 8);
                poseStack.scale(s, s * 1.6f, s);
                Sculpt.gem(crystal, poseStack.last(), 1, .4f, 1.2f, 6, 0xFFFFFFFF, FULL);
                poseStack.popPose();
            }
        }
    }

    // ---------------------------------------------------------------- Guardian Fists

    private void guardians(FistScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int light) {
        Entity bearer = e.caster();
        if (bearer == null) {
            return;
        }
        float shown = Math.min(1, age / 8f) * fadeOut(e, age, 10);
        if (shown <= .01f) {
            return;
        }
        // Follows its bearer between ticks
        Vec3 off = bearer.getPosition(pt).subtract(e.getPosition(pt));
        poseStack.pushPose();
        poseStack.translate(off.x, off.y, off.z);
        float yaw = bearer instanceof LivingEntity l ? Mth.rotLerp(pt, l.yBodyRotO, l.yBodyRot) : bearer.getYRot();
        Vector3f facing = new Vector3f(-Mth.sin(yaw * Mth.DEG_TO_RAD), 0, Mth.cos(yaw * Mth.DEG_TO_RAD));
        float since = e.burst() ? e.sinceBurst(pt) : 1000;
        Entity target = e.target();
        for (int side = 0; side < 2; side++) {
            Vec3 restV = FistScene.guardRest(bearer, side, yaw);
            Vector3f rest = new Vector3f((float) restV.x, (float) restV.y + .12f * Mth.sin(age * .12f + side * 2), (float) restV.z);
            Vector3f f = new Vector3f(facing);
            float reach = 0;
            if (side == e.side() && since < FistScene.GUARD_PUNCH) {
                // A punch at its foe: out and back
                Vector3f to = ElementFx.v(e.aim()).normalize();
                float dist = 3;
                if (target != null) {
                    Vec3 t = target.getPosition(pt).add(0, target.getBbHeight() * .5, 0).subtract(bearer.getPosition(pt));
                    dist = (float) new Vec3(t.x - rest.x, t.y - rest.y, t.z - rest.z).length();
                }
                float k = since < 3 ? since / 3 : 1 - (since - 3) / (FistScene.GUARD_PUNCH - 3);
                reach = Math.max(0, dist - .6f) * Mth.clamp(k, 0, 1);
                f = to;
            }
            Vector3f portal = new Vector3f(rest).sub(new Vector3f(facing).mul(.55f));
            FistMesh.portal(poseStack, buffer, view, portal, facing, .42f, age + side * 9, shown);
            Vector3f wrist = new Vector3f(rest).add(new Vector3f(f).mul(reach));
            Vector3f armDir = new Vector3f(portal).sub(wrist);
            float arm = armDir.length();
            if (arm < 1.0E-3f) {
                armDir.set(facing).negate();
            }
            FistMesh.hand(poseStack, buffer, wrist, f, UP, armDir.normalize(), .78f * shown, 1, arm, side == 1, .9f, light);
        }
        poseStack.popPose();
    }

    // ---------------------------------------------------------------- Colossus Descent

    private void colossus(FistScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int light) {
        float shown = Math.min(1, age / 6f) * fadeOut(e, age, 12);
        FistMesh.runes(poseStack, buffer, new Vector3f(), FistScene.COLOSSUS_R, age, shown);
        float high = FistScene.COLOSSUS_HEIGHT;
        FistMesh.portal(poseStack, buffer, view, new Vector3f(0, high, 0), DOWN, 5.5f, age, shown);
        float size = 5;
        float fall = BossMesh.ramp(age, 6, FistScene.COLOSSUS_AT);
        fall = fall * fall * fall;
        float lift = BossMesh.ramp(age, FistScene.COLOSSUS_AT + 14, FistScene.COLOSSUS_TIME - 4);
        float tip = Mth.lerp(fall, high - 1, 0);
        tip = Mth.lerp(lift, tip, high + 2);
        float wrist = tip + .62f * size;
        FistMesh.hand(poseStack, buffer, new Vector3f(0, wrist, 0), DOWN, flat(e), UP, size, 1, Math.max(0, high - wrist), false, 1, light);
        if (e.burst()) {
            float since = e.sinceBurst(pt);
            FistMesh.shock(poseStack, buffer, new Vector3f(), FistScene.COLOSSUS_R + 4, since / 16);
            FistMesh.shock(poseStack, buffer, new Vector3f(), FistScene.COLOSSUS_R + 1, since / 10);
            float glow = 1 - Math.min(1, since / 12);
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, 1, 0), 9 * glow, JADE, .8f * glow);
            // Crystals bursting out of the ground round the blow, then sinking back
            VertexConsumer crystal = BossMesh.solid(buffer, FistMesh.CRYSTAL);
            float out = BossMesh.ramp(since, 0, 5) * (1 - BossMesh.ramp(since, 24, 36));
            int seed = e.getId();
            for (int k = 0; k < 18; k++) {
                float a = k * Mth.TWO_PI / 18 + FistScene.hashOf(seed + k) * .3f;
                float r = 2.4f + FistScene.hashOf(seed + k * 3) * (FistScene.COLOSSUS_R - 2.6f);
                float h = (.8f + FistScene.hashOf(seed + k * 5) * 1.4f) * out;
                if (h <= .02f) {
                    continue;
                }
                poseStack.pushPose();
                poseStack.translate(Mth.cos(a) * r, 0, Mth.sin(a) * r);
                poseStack.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), new Vector3f(Mth.cos(a) * .35f, 1, Mth.sin(a) * .35f).normalize()));
                poseStack.scale(.35f * out, h, .35f * out);
                Sculpt.gem(crystal, poseStack.last(), 1, .3f, 1, 6, 0xFFFFFFFF, FULL);
                poseStack.popPose();
            }
        }
        // A glow of violet under the portal as it falls
        if (!e.burst()) {
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, tip + 1, 0), 4, VIOLET, .25f * shown * fall);
        }
    }

    @Override
    public boolean shouldRender(FistScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(FistScene e) {
        return FistMesh.SPIRIT;
    }
}
