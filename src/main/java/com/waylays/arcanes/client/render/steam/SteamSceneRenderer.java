package com.waylays.arcanes.client.render.steam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.WaterViews;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.steam.ArmForm;
import com.waylays.arcanes.entity.steam.SteamScene;
import com.waylays.arcanes.entity.steam.Stilts;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Draws the machines of Arcane Steampunk at work ({@link SteamScene}). The arm itself is drawn on its bearer: see {@link SteamArmLayer}. */
public class SteamSceneRenderer extends EntityRenderer<SteamScene> {
    public SteamSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(SteamScene e) {
        return Metal.GOLD.texture();
    }

    @Override
    public boolean shouldRender(SteamScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(SteamScene e, float entityYaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        SceneBuffers b = SceneBuffers.begin();
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, pt);
        float age = e.age(pt);
        Vec3 origin = e.getPosition(pt);
        LivingEntity caster = e.caster();
        switch (e.getKind()) {
            case ARM -> {
                if (caster != null) {
                    arm(e, caster, ps, b, view, origin, pt, light);
                }
            }
            case AEGIS -> {
                if (caster != null) {
                    aegis(e, caster, ps, b, origin, age, pt, light);
                }
            }
            case SAW -> Machines.saw(ps, b, view, e.aim().toVector3f(), (e.acts() - 1) * .5f, e.wound(), age, light);
            case CIRCUIT -> circuit(e, ps, b, view, origin, age, pt);
            case HARNESS -> {
                if (caster != null) {
                    harness(e, caster, ps, b, origin, age, pt, light);
                }
            }
            case COGWALK -> {
                for (SteamScene.Step s : e.steps) {
                    Vec3 at = s.at().subtract(origin);
                    ps.pushPose();
                    ps.translate(at.x, at.y, at.z);
                    Machines.step(ps, b, WaterViews.of(this.entityRenderDispatcher, e, pt, at, null), e.level().getGameTime() - s.born() + pt, s.turn(), light);
                    ps.popPose();
                }
            }
            case MACHINE -> {
                float[] since = new float[SteamScene.RAMS];
                for (int i = 0; i < since.length; i++) {
                    since[i] = e.sincePart(i, pt);
                }
                float run = e.sinceEnding(pt) < 0 ? 0 : Mth.clamp(e.sinceEnding(pt) / SteamScene.MACHINE_END, 0, 1);
                Machines.great(ps, b, view, Mth.clamp(age / SteamScene.MACHINE_RISING, 0, 1), since, run, age, LevelRenderer.getLightColor(e.level(), BlockPos.containing(origin).above()));
            }
        }
        b.flush(out);
        super.render(e, entityYaw, pt, ps, out, light);
    }

    /** What the prosthesis does, out of the hand: its light gathering and its laser, its lantern breaking, its claw run out, the blow of its spring. */
    private static void arm(SteamScene e, LivingEntity caster, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vec3 origin, float pt, int light) {
        float since = e.sinceAct(pt);
        Vec3 hand = SteamArms.hand(caster, pt).subtract(origin);
        ArmForm form = SteamArms.form(caster, e);
        float out = SteamArms.clawOut(caster, e, pt);
        if (out > .03f) {
            Entity held = e.target();
            Vec3 end = (held != null ? SteamArms.middle(held, pt) : e.end()).subtract(origin);
            Vec3 from = hand.subtract(caster.getViewVector(pt).scale(.35));
            Machines.claw(ps, b, from.toVector3f(), from.lerp(end, out).toVector3f(), held != null ? .75f : since < 3 ? 0 : .9f, held != null ? 1.5f : 1.1f, .4f, e.age(pt), light);
        }
        switch (form) {
            case CANNON -> {
                float charge = e.sinceCharge(pt), fired = e.sinceFired(pt);
                Vec3 look = caster.getViewVector(pt);
                if (charge >= 0) {
                    Machines.gather(ps, b, view, hand.add(look.scale(.12)).toVector3f(), look.toVector3f(), BossMesh.ramp(charge, 13, SteamScene.CANNON_CHARGE), e.age(pt));
                } else if (fired < 34) {
                    Machines.laser(ps, b, view, hand.toVector3f(), e.end().subtract(origin).toVector3f(), fired);
                    Machines.vent(ps, b, view, hand.subtract(look.scale(.45)).toVector3f(), look.toVector3f(), fired, light);
                }
            }
            case LAMP -> {
                float broken = e.sinceBroken(pt);
                if (broken < 22) {
                    Machines.shatter(ps, b, view, e.end().subtract(origin).toVector3f(), e.aim().toVector3f(), broken, light);
                }
            }
            case SPRING -> {
                if (since >= 0 && since <= 12) {
                    Machines.shove(ps, b, view, hand.toVector3f(), e.aim().toVector3f(), since, light);
                }
            }
            default -> {
            }
        }
    }

    private void aegis(SteamScene e, LivingEntity caster, PoseStack ps, SceneBuffers b, Vec3 origin, float age, float pt, int light) {
        boolean open = SteamArms.firstPerson(caster);
        Vec3 look = caster.getViewVector(pt), at = (open ? caster.getEyePosition(pt).add(look.scale(1.25))
                : caster.getPosition(pt).add(0, caster.getBbHeight() * .62, 0).add(look.scale(1.25))).subtract(origin);
        float since = e.sinceAct(pt), hit = since < 0 ? 0 : 1 - BossMesh.ramp(since, 0, 7), gone = e.sinceEnding(pt) < 0 ? 0 : Mth.clamp(e.sinceEnding(pt) / 5, 0, 1);
        // Each blow stopped turns the wheels a notch more
        float turn = age * .05f + (Math.max(0, e.acts() - 1) + (e.acts() > 0 ? Machines.settle(since / 8) : 0)) * .8f;
        Quaternionf frame = new Quaternionf().rotationY((float) Mth.atan2(look.x, look.z)).rotateX((float) -Math.asin(Mth.clamp(look.y, -1, 1)));
        ps.pushPose();
        ps.translate(at.x, at.y, at.z);
        ps.mulPose(frame);
        Machines.aegis(ps, b, WaterViews.of(this.entityRenderDispatcher, e, pt, at, frame), Mth.clamp(age / SteamScene.AEGIS_MAKING, 0, 1), turn, e.wound(), hit, gone, open, age, light);
        ps.popPose();
    }

    /** The pylons, each on its own, and the lightning of those that strike. */
    private void circuit(SteamScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vec3 origin, float age, float pt) {
        List<Vec3> pylons = e.pylons();
        float gone = e.sinceEnding(pt) < 0 ? 0 : Mth.clamp(e.sinceEnding(pt) / 12, 0, 1);
        for (int i = 0; i < pylons.size(); i++) {
            Vec3 at = pylons.get(i).subtract(origin);
            float strike = e.sinceStrike(i, pt);
            int light = LevelRenderer.getLightColor(e.level(), BlockPos.containing(pylons.get(i).add(0, 1, 0)));
            ps.pushPose();
            ps.translate(at.x, at.y, at.z);
            Machines.pylon(ps, b, WaterViews.of(this.entityRenderDispatcher, e, pt, at, null), e.sincePart(i, pt), gone, Math.max(.3f, 1 - BossMesh.ramp(strike, 2, 12)), age, i, light);
            ps.popPose();
            if (strike < 10) {
                List<Vector3f> hit = new ArrayList<>();
                for (int id : e.struckBy(i)) {
                    Entity foe = e.level().getEntity(id);
                    if (foe != null) {
                        hit.add(SteamArms.middle(foe, pt).subtract(origin).toVector3f());
                    }
                }
                Machines.strike(ps, b, view, at.add(0, SteamScene.PYLON_STONE, 0).toVector3f(), hit, strike, i * 31, age);
            }
        }
    }

    private void harness(SteamScene e, LivingEntity caster, PoseStack ps, SceneBuffers b, Vec3 origin, float age, float pt, int light) {
        // In the space of the body: X to their right, Y up, Z ahead
        float body = Mth.rotLerp(pt, caster.yBodyRotO, caster.yBodyRot) * Mth.DEG_TO_RAD, s = caster.getBbHeight() / 1.8f;
        Vec3 ahead = new Vec3(-Mth.sin(body), 0, Mth.cos(body)), right = new Vec3(-Mth.cos(body), 0, -Mth.sin(body));
        double lean = caster.isCrouching() ? .22 : 0;
        Vec3 back = caster.getPosition(pt).add(0, 1.18 * s - lean, 0).subtract(ahead.scale(.19 * s)), at = back.subtract(origin);
        float gone = e.sinceEnding(pt) < 0 ? 0 : Mth.clamp(e.sinceEnding(pt) / SteamScene.ARM_FOLDING, 0, 1);
        // Its tome, before their eyes: where they look, wholly as they see it themselves, halfway as others do
        float read = smooth(e.reading(pt));
        Machines.Tome tome = null;
        if (read > .02f) {
            boolean own = SteamArms.firstPerson(caster);
            Quaternionf view = new Quaternionf().rotationY(caster.getViewYRot(pt) * Mth.DEG_TO_RAD - body).rotateX(caster.getViewXRot(pt) * Mth.DEG_TO_RAD * (own ? 1 : .5f));
            Vector3f place = view.transform(new Vector3f(0, own ? -.26f : -.30f, own ? .68f : .60f)).lerp(new Vector3f(-.5f, -.7f, .5f), 1 - read).add(in(caster.getEyePosition(pt).subtract(back), right, ahead, s));
            tome = new Machines.Tome(place, view.rotateX(-1.12f - 1.4f * (1 - read)), read, e.acts(), e.acts() == 0 ? 1000 : e.sincePart(3, pt));
        }
        long now = e.level().getGameTime();
        float up = smooth(e.lifted(pt));
        Entity held = e.target();
        Machines.Limb[] arms = new Machines.Limb[4];
        for (int i = 0; i < 4; i++) {
            Vector3f hand = Machines.restAt(i, age), way = Machines.restWay(i, age);
            if (SteamArms.firstPerson(caster)) {
                // Out of the way of their own eyes
                hand.add(0, i < 2 ? .1f : -.1f, -.3f);
            }
            float closed = .5f + .06f * Mth.sin(age * .06f + i), glow = .15f + .1f * e.wound(), struck = 1000;
            Stilts.Foot foot = e.feet[i];
            if (foot.set() && up > 0) {
                // Set down on what it holds on to
                Vector3f out = in(foot.normal(), right, ahead, 1);
                hand.lerp(in(foot.place(now, pt).add(foot.normal().scale(.5 * s)).subtract(back), right, ahead, s), up);
                way.lerp(new Vector3f(out).negate(), up).normalize();
                closed = Mth.lerp(up, closed, foot.along(now, pt) < 1 ? .3f : .04f);
            }
            if (i == 3 && tome != null) {
                // From behind its boards, a finger over each edge: that hand is drawn with the tome itself
                Vector3f hold = tome.turn().transform(new Vector3f(0, 1, 0));
                hand.lerp(new Vector3f(tome.at()).sub(new Vector3f(hold).mul(Machines.HELD * tome.open())), read);
                way.lerp(hold, read).normalize();
            }
            if (i < 2) {
                float since = e.sincePart(i, pt);
                boolean seizes = e.seizing(i), keeps = i == 1 && held != null;
                float act = keeps ? Math.min(1, since / 4) : since < 3 ? since / 3 : 1 - BossMesh.ramp(since, 4, 11);
                act = smooth(Mth.clamp(act, 0, 1));
                if (act > .01f) {
                    Vector3f to = in((keeps ? SteamArms.middle(held, pt) : e.reached(i)).subtract(back), right, ahead, s), dir = new Vector3f(to).sub(hand);
                    dir = dir.lengthSquared() < 1.0E-4f ? new Vector3f(0, 0, 1) : dir.normalize();
                    // Its fingers reach further than its palm
                    to.sub(new Vector3f(dir).mul((keeps ? .30f + held.getBbWidth() * .45f : seizes ? .45f : .30f) / s));
                    hand.lerp(to, act);
                    way.lerp(dir, Math.min(1, act * 1.6f)).normalize();
                    closed = Mth.lerp(act, closed, keeps ? .38f : !seizes ? 1 : since < 3 ? -.05f : .8f);
                    glow = Math.max(glow, act);
                    struck = keeps ? 1000 : since;
                }
            }
            arms[i] = new Machines.Limb(hand, way, closed, glow, struck, i < 2 && e.seizing(i) ? Metal.POWER : Metal.SPARK);
        }
        // X mirrored: right of one facing Z is -X
        Quaternionf frame = new Quaternionf().rotationY(-body);
        WaterMesh.View seen = WaterViews.of(this.entityRenderDispatcher, e, pt, at, frame);
        ps.pushPose();
        ps.translate(at.x, at.y, at.z);
        ps.mulPose(Axis.YP.rotation(-body));
        ps.scale(-s, s, s);
        // The camera as that mirror shows it
        Quaternionf cam = new Quaternionf(seen.camera());
        cam.set(cam.x, -cam.y, -cam.z, cam.w);
        Machines.harness(ps, b, new WaterMesh.View(cam, new Vector3f(-seen.eye().x, seen.eye().y, seen.eye().z)), Mth.clamp(age / SteamScene.ARM_MAKING, 0, 1), gone, e.wound(), arms, tome, age,
                SteamArms.firstPerson(caster), seen.eye().length() > 24, light);
        ps.popPose();
    }

    private static float smooth(float t) {
        return t * t * (3 - 2 * t);
    }

    /** {@code v} in the space of a body that has {@code right} on its right and {@code ahead} before it, {@code s} times the usual size. */
    private static Vector3f in(Vec3 v, Vec3 right, Vec3 ahead, float s) {
        return new Vector3f((float) (v.dot(right) / s), (float) (v.y / s), (float) (v.dot(ahead) / s));
    }
}
